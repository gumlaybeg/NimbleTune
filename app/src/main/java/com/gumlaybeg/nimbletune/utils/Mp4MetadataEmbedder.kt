package com.gumlaybeg.nimbletune.utils

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pure-JVM MP4/M4A metadata writer that embeds standard iTunes `moov/udta/meta/ilst` atoms
 * (title, artist, album artist, album, date/year, genre, and JPEG/PNG cover art).
 *
 * Updates `stco`/`co64` chunk offsets when `moov` precedes media data, and writes atomically
 * via a sibling temp file so the input file is never corrupted on failure.
 */
object Mp4MetadataEmbedder {

    data class TagData(
        val title: String? = null,
        val artist: String? = null,
        val albumArtist: String? = null,
        val album: String? = null,
        val date: String? = null,
        val genre: String? = null,
        val coverArt: ByteArray? = null,
        val coverMimeType: String? = null,
    )

    private data class BoxHeader(
        val offset: Long,
        val totalSize: Long,
        val headerSize: Int,
        val type: String,
    ) {
        val payloadOffset: Long get() = offset + headerSize
        val payloadSize: Long get() = totalSize - headerSize
    }

    private const val TYPE_DATA_UTF8 = 1
    private const val TYPE_DATA_JPEG = 13
    private const val TYPE_DATA_PNG = 14
    private const val MAX_MOOV_BYTES = 16 * 1024 * 1024

    private val TYPE_COPYRIGHT_NAM = byteArrayOf(0xA9.toByte(), 'n'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte())
    private val TYPE_COPYRIGHT_ART = byteArrayOf(0xA9.toByte(), 'A'.code.toByte(), 'R'.code.toByte(), 'T'.code.toByte())
    private val TYPE_ALBUM_ARTIST = "aART".toByteArray(Charsets.ISO_8859_1)
    private val TYPE_COPYRIGHT_ALB = byteArrayOf(0xA9.toByte(), 'a'.code.toByte(), 'l'.code.toByte(), 'b'.code.toByte())
    private val TYPE_COPYRIGHT_DAY = byteArrayOf(0xA9.toByte(), 'd'.code.toByte(), 'a'.code.toByte(), 'y'.code.toByte())
    private val TYPE_COPYRIGHT_GEN = byteArrayOf(0xA9.toByte(), 'g'.code.toByte(), 'e'.code.toByte(), 'n'.code.toByte())
    private val TYPE_COVR = "covr".toByteArray(Charsets.ISO_8859_1)

    private val STCO_CONTAINERS = setOf("trak", "mdia", "minf", "stbl")

    /**
     * Detects whether [bytes] is a valid JPEG or PNG payload and returns its MP4 `data` type flag,
     * or null if unsupported.
     */
    internal fun detectCoverDataType(bytes: ByteArray?, hintMimeType: String? = null): Int? {
        if (bytes == null || bytes.size < 8) return null
        if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()) {
            return TYPE_DATA_JPEG
        }
        if (
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() &&
            bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() &&
            bytes[7] == 0x0A.toByte()
        ) {
            return TYPE_DATA_PNG
        }
        return when (hintMimeType?.lowercase()) {
            "image/jpeg", "image/jpg" -> TYPE_DATA_JPEG
            "image/png" -> TYPE_DATA_PNG
            else -> null
        }
    }

    /**
     * Embeds [tags] into [file] in place (via atomic temp-file swap).
     * Returns `true` if the file was updated, or `false` if skipped or not a supported MP4 file.
     */
    fun embed(file: File, tags: TagData): Boolean {
        if (!file.exists() || !file.isFile || file.length() < 16L) return false
        val hasAnyTag = !tags.title.isNullOrBlank() ||
            !tags.artist.isNullOrBlank() ||
            !tags.albumArtist.isNullOrBlank() ||
            !tags.album.isNullOrBlank() ||
            !tags.date.isNullOrBlank() ||
            !tags.genre.isNullOrBlank() ||
            (tags.coverArt != null && detectCoverDataType(tags.coverArt, tags.coverMimeType) != null)
        if (!hasAnyTag) return false

        val tempOut = File(file.parentFile, "${file.name}.tagged.tmp")
        try {
            val fileLength = file.length()
            val topBoxes = ArrayList<BoxHeader>()
            RandomAccessFile(file, "r").use { raf ->
                var offset = 0L
                while (offset + 8L <= fileLength) {
                    val header = readBoxHeader(raf, offset, fileLength) ?: return false
                    topBoxes.add(header)
                    offset += header.totalSize
                }
                if (offset != fileLength) return false
            }

            if (topBoxes.none { it.type == "ftyp" }) return false
            val moovBox = topBoxes.firstOrNull { it.type == "moov" } ?: return false
            if (moovBox.payloadSize <= 0L || moovBox.payloadSize > MAX_MOOV_BYTES) return false

            val moovIndex = topBoxes.indexOf(moovBox)
            val oldMoovPayload = ByteArray(moovBox.payloadSize.toInt())
            RandomAccessFile(file, "r").use { raf ->
                raf.seek(moovBox.payloadOffset)
                raf.readFully(oldMoovPayload)
            }

            val ilstBox = buildIlstBox(tags) ?: return false
            val newMoovPayload = rebuildMoovPayload(oldMoovPayload, ilstBox) ?: return false
            val newMoovSize = 8L + newMoovPayload.size.toLong()
            val delta = newMoovSize - moovBox.totalSize

            // If moov precedes any mdat box, shift stco/co64 chunk offsets so sample pointers remain exact.
            val moovBeforeMdat = topBoxes.drop(moovIndex + 1).any { it.type == "mdat" }
            if (moovBeforeMdat && delta != 0L) {
                val updated = patchChunkOffsets(newMoovPayload, 0, newMoovPayload.size, delta)
                if (!updated) return false
            }

            val newMoovBytes = buildBox("moov".toByteArray(Charsets.ISO_8859_1), newMoovPayload)
            RandomAccessFile(file, "r").use { raf ->
                FileOutputStream(tempOut).use { out ->
                    val copyBuf = ByteArray(64 * 1024)
                    for ((idx, box) in topBoxes.withIndex()) {
                        if (idx == moovIndex) {
                            out.write(newMoovBytes)
                        } else {
                            copyRange(raf, box.offset, box.totalSize, out, copyBuf)
                        }
                    }
                }
            }

            if (!tempOut.exists() || tempOut.length() <= 0L) return false
            if (!tempOut.renameTo(file)) {
                tempOut.copyTo(file, overwrite = true)
                tempOut.delete()
            }
            return true
        } catch (_: Exception) {
            return false
        } finally {
            if (tempOut.exists()) {
                tempOut.delete()
            }
        }
    }

    private fun readBoxHeader(raf: RandomAccessFile, offset: Long, limit: Long): BoxHeader? {
        if (offset + 8L > limit) return null
        raf.seek(offset)
        val size32 = raf.readInt().toLong() and 0xFFFF_FFFFL
        val typeBytes = ByteArray(4)
        raf.readFully(typeBytes)
        val type = String(typeBytes, Charsets.ISO_8859_1)

        return when (size32) {
            0L -> BoxHeader(offset, limit - offset, 8, type)
            1L -> {
                if (offset + 16L > limit) return null
                val largeSize = raf.readLong()
                if (largeSize < 16L || offset + largeSize > limit) return null
                BoxHeader(offset, largeSize, 16, type)
            }
            else -> {
                if (size32 < 8L || offset + size32 > limit) return null
                BoxHeader(offset, size32, 8, type)
            }
        }
    }

    private fun copyRange(
        raf: RandomAccessFile,
        offset: Long,
        length: Long,
        out: FileOutputStream,
        buf: ByteArray,
    ) {
        raf.seek(offset)
        var remaining = length
        while (remaining > 0L) {
            val toRead = minOf(remaining, buf.size.toLong()).toInt()
            val read = raf.read(buf, 0, toRead)
            if (read <= 0) throw IllegalStateException("Unexpected EOF while copying MP4 box")
            out.write(buf, 0, read)
            remaining -= read
        }
    }

    private fun rebuildMoovPayload(oldMoovPayload: ByteArray, ilstBox: ByteArray): ByteArray? {
        val out = ByteArrayOutputStream(oldMoovPayload.size + ilstBox.size + 128)
        var existingUdtaPayload: ByteArray? = null
        var offset = 0
        while (offset + 8 <= oldMoovPayload.size) {
            val size = readUInt32(oldMoovPayload, offset).toInt()
            val headerSize: Int
            val totalSize: Int
            if (size == 0) {
                headerSize = 8
                totalSize = oldMoovPayload.size - offset
            } else if (size == 1) {
                if (offset + 16 > oldMoovPayload.size) return null
                val large = readInt64(oldMoovPayload, offset + 8)
                if (large < 16L || offset + large > oldMoovPayload.size) return null
                headerSize = 16
                totalSize = large.toInt()
            } else {
                headerSize = 8
                totalSize = size
            }
            if (totalSize < headerSize || offset + totalSize > oldMoovPayload.size) return null
            val type = String(oldMoovPayload, offset + 4, 4, Charsets.ISO_8859_1)
            if (type == "udta") {
                existingUdtaPayload = oldMoovPayload.copyOfRange(offset + headerSize, offset + totalSize)
            } else {
                out.write(oldMoovPayload, offset, totalSize)
            }
            offset += totalSize
        }
        val metaBox = buildMetaBox(ilstBox)
        val udtaPayload = rebuildUdtaPayload(existingUdtaPayload, metaBox)
        out.write(buildBox("udta".toByteArray(Charsets.ISO_8859_1), udtaPayload))
        return out.toByteArray()
    }

    private fun rebuildUdtaPayload(existingUdtaPayload: ByteArray?, metaBox: ByteArray): ByteArray {
        val out = ByteArrayOutputStream((existingUdtaPayload?.size ?: 0) + metaBox.size)
        if (existingUdtaPayload != null) {
            var offset = 0
            while (offset + 8 <= existingUdtaPayload.size) {
                val size = readUInt32(existingUdtaPayload, offset).toInt()
                val totalSize = if (size == 0) existingUdtaPayload.size - offset else size
                if (totalSize < 8 || offset + totalSize > existingUdtaPayload.size) break
                val type = String(existingUdtaPayload, offset + 4, 4, Charsets.ISO_8859_1)
                if (type != "meta") {
                    out.write(existingUdtaPayload, offset, totalSize)
                }
                offset += totalSize
            }
        }
        out.write(metaBox)
        return out.toByteArray()
    }

    private fun buildMetaBox(ilstBox: ByteArray): ByteArray {
        val hdlrPayload = ByteArrayOutputStream(25).apply {
            writeInt32(0) // version + flags
            writeInt32(0) // pre_defined
            write("mdir".toByteArray(Charsets.ISO_8859_1)) // handler_type
            write("appl".toByteArray(Charsets.ISO_8859_1)) // reserved[0]
            writeInt32(0) // reserved[1]
            writeInt32(0) // reserved[2]
            write(0) // empty null-terminated name
        }.toByteArray()
        val hdlrBox = buildBox("hdlr".toByteArray(Charsets.ISO_8859_1), hdlrPayload)

        val metaPayload = ByteArrayOutputStream(4 + hdlrBox.size + ilstBox.size).apply {
            writeInt32(0) // FullBox version + flags
            write(hdlrBox)
            write(ilstBox)
        }.toByteArray()
        return buildBox("meta".toByteArray(Charsets.ISO_8859_1), metaPayload)
    }

    private fun buildIlstBox(tags: TagData): ByteArray? {
        val items = ByteArrayOutputStream()
        tags.title?.trim()?.takeIf { it.isNotEmpty() }?.let {
            items.write(buildTextIlstItem(TYPE_COPYRIGHT_NAM, it))
        }
        tags.artist?.trim()?.takeIf { it.isNotEmpty() }?.let {
            items.write(buildTextIlstItem(TYPE_COPYRIGHT_ART, it))
        }
        tags.albumArtist?.trim()?.takeIf { it.isNotEmpty() }?.let {
            items.write(buildTextIlstItem(TYPE_ALBUM_ARTIST, it))
        }
        tags.album?.trim()?.takeIf { it.isNotEmpty() }?.let {
            items.write(buildTextIlstItem(TYPE_COPYRIGHT_ALB, it))
        }
        tags.date?.trim()?.takeIf { it.isNotEmpty() }?.let {
            items.write(buildTextIlstItem(TYPE_COPYRIGHT_DAY, it))
        }
        tags.genre?.trim()?.takeIf { it.isNotEmpty() }?.let {
            items.write(buildTextIlstItem(TYPE_COPYRIGHT_GEN, it))
        }
        val coverType = detectCoverDataType(tags.coverArt, tags.coverMimeType)
        if (coverType != null && tags.coverArt != null) {
            items.write(buildDataIlstItem(TYPE_COVR, coverType, tags.coverArt))
        }
        if (items.size() == 0) return null
        return buildBox("ilst".toByteArray(Charsets.ISO_8859_1), items.toByteArray())
    }

    private fun buildTextIlstItem(atomType: ByteArray, value: String): ByteArray =
        buildDataIlstItem(atomType, TYPE_DATA_UTF8, value.toByteArray(Charsets.UTF_8))

    private fun buildDataIlstItem(atomType: ByteArray, dataType: Int, valueBytes: ByteArray): ByteArray {
        val dataPayload = ByteArrayOutputStream(8 + valueBytes.size).apply {
            writeInt32(dataType) // 1 = UTF-8, 13 = JPEG, 14 = PNG
            writeInt32(0) // locale = default
            write(valueBytes)
        }.toByteArray()
        val dataBox = buildBox("data".toByteArray(Charsets.ISO_8859_1), dataPayload)
        return buildBox(atomType, dataBox)
    }

    private fun buildBox(type: ByteArray, payload: ByteArray): ByteArray {
        require(type.size == 4) { "MP4 box type must be 4 bytes" }
        val totalSize = 8 + payload.size
        return ByteBuffer.allocate(totalSize).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(totalSize)
            put(type)
            put(payload)
        }.array()
    }

    private fun patchChunkOffsets(bytes: ByteArray, start: Int, end: Int, delta: Long): Boolean {
        var offset = start
        while (offset + 8 <= end) {
            val size32 = readUInt32(bytes, offset)
            val headerSize: Int
            val totalSize: Long
            if (size32 == 0L) {
                headerSize = 8
                totalSize = (end - offset).toLong()
            } else if (size32 == 1L) {
                if (offset + 16 > end) return false
                headerSize = 16
                totalSize = readInt64(bytes, offset + 8)
            } else {
                headerSize = 8
                totalSize = size32
            }
            if (totalSize < headerSize || offset + totalSize > end) return false
            val boxEnd = offset + totalSize.toInt()
            val payloadStart = offset + headerSize
            val type = String(bytes, offset + 4, 4, Charsets.ISO_8859_1)

            when (type) {
                in STCO_CONTAINERS -> {
                    if (!patchChunkOffsets(bytes, payloadStart, boxEnd, delta)) return false
                }
                "stco" -> {
                    if (payloadStart + 8 > boxEnd) return false
                    val entryCount = readUInt32(bytes, payloadStart + 4).toInt()
                    var entryPos = payloadStart + 8
                    if (entryPos.toLong() + entryCount.toLong() * 4L > boxEnd) return false
                    repeat(entryCount) {
                        val oldChunkOffset = readUInt32(bytes, entryPos)
                        val newChunkOffset = oldChunkOffset + delta
                        if (newChunkOffset < 0L || newChunkOffset > 0xFFFF_FFFFL) return false
                        writeUInt32(bytes, entryPos, newChunkOffset)
                        entryPos += 4
                    }
                }
                "co64" -> {
                    if (payloadStart + 8 > boxEnd) return false
                    val entryCount = readUInt32(bytes, payloadStart + 4).toInt()
                    var entryPos = payloadStart + 8
                    if (entryPos.toLong() + entryCount.toLong() * 8L > boxEnd) return false
                    repeat(entryCount) {
                        val oldChunkOffset = readInt64(bytes, entryPos)
                        val newChunkOffset = oldChunkOffset + delta
                        if (newChunkOffset < 0L) return false
                        writeInt64(bytes, entryPos, newChunkOffset)
                        entryPos += 8
                    }
                }
            }
            offset = boxEnd
        }
        return true
    }

    private fun readUInt32(bytes: ByteArray, offset: Int): Long =
        ((bytes[offset].toLong() and 0xFF) shl 24) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 8) or
            (bytes[offset + 3].toLong() and 0xFF)

    private fun readInt64(bytes: ByteArray, offset: Int): Long =
        (readUInt32(bytes, offset) shl 32) or readUInt32(bytes, offset + 4)

    private fun writeUInt32(bytes: ByteArray, offset: Int, value: Long) {
        bytes[offset] = ((value ushr 24) and 0xFF).toByte()
        bytes[offset + 1] = ((value ushr 16) and 0xFF).toByte()
        bytes[offset + 2] = ((value ushr 8) and 0xFF).toByte()
        bytes[offset + 3] = (value and 0xFF).toByte()
    }

    private fun writeInt64(bytes: ByteArray, offset: Int, value: Long) {
        writeUInt32(bytes, offset, value ushr 32)
        writeUInt32(bytes, offset + 4, value and 0xFFFF_FFFFL)
    }

    private fun ByteArrayOutputStream.writeInt32(value: Int) {
        write((value ushr 24) and 0xFF)
        write((value ushr 16) and 0xFF)
        write((value ushr 8) and 0xFF)
        write(value and 0xFF)
    }
}
