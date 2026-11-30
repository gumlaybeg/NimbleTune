package com.gumlaybeg.nimbletune.recognition

import android.util.Base64
import com.gumlaybeg.nimbletune.utils.DebugLogManager
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin Shazam acoustic fingerprint (.sig) generator.
 * Converts 16 kHz mono 16-bit PCM audio into Shazam's frequency-band peak constellation binary format.
 */
object ShazamSignatureGenerator {
    const val SAMPLE_RATE = 16000
    private const val FFT_SIZE = 2048
    private const val HOP_SIZE = 128
    private const val HALF_FFT = FFT_SIZE / 2 + 1 // 1025 bins
    private const val RING_SIZE = 64

    private val hanningWindow = DoubleArray(FFT_SIZE) { i ->
        0.5 * (1.0 - cos(2.0 * PI * (i + 0.5) / FFT_SIZE))
    }

    private val bitRev = IntArray(FFT_SIZE).also { table ->
        val bits = 11 // log2(2048)
        for (i in 0 until FFT_SIZE) {
            var rev = 0
            var x = i
            for (b in 0 until bits) {
                rev = (rev shl 1) or (x and 1)
                x = x ushr 1
            }
            table[i] = rev
        }
    }

    private val cosTable = DoubleArray(FFT_SIZE / 2) { i -> cos(-2.0 * PI * i / FFT_SIZE) }
    private val sinTable = DoubleArray(FFT_SIZE / 2) { i -> sin(-2.0 * PI * i / FFT_SIZE) }

    private data class FrequencyPeak(
        val fftPassNumber: Int,
        val peakMagnitude: Int,
        val correctedPeakBin: Int,
    )

    private const val BAND_250_520 = 0x6003
    private const val BAND_520_1450 = 0x6004
    private const val BAND_1450_3500 = 0x6005
    private const val BAND_3500_5500 = 0x6006

    fun generateSignatureUri(samples: ShortArray): String? {
        val signatureBytes = generateSignatureBytes(samples) ?: return null
        val encoded = Base64.encodeToString(signatureBytes, Base64.NO_WRAP)
        return "data:audio/vnd.shazam.sig;base64,$encoded"
    }

    fun generateSignatureBytes(samples: ShortArray): ByteArray? {
        if (samples.size < FFT_SIZE + HOP_SIZE * 16) return null

        // Remove DC offset and gently normalize quiet ambient recordings so room-level music
        // lands comfortably in Shazam's log-magnitude peak threshold without clipping loud peaks.
        var sum = 0.0
        for (s in samples) {
            sum += s.toDouble()
        }
        val mean = sum / samples.size

        var sumSq = 0.0
        var maxAbs = 1.0
        for (s in samples) {
            val centered = s.toDouble() - mean
            sumSq += centered * centered
            val absVal = kotlin.math.abs(centered)
            if (absVal > maxAbs) maxAbs = absVal
        }
        val rms = sqrt(sumSq / samples.size)
        if (rms < 8.0) {
            DebugLogManager.logWarn("ShazamSig", "Captured audio too quiet (rms=${"%.1f".format(rms)}, samples=${samples.size})")
            return null
        }

        val targetRms = 4200.0
        val desiredGain = if (rms < targetRms) (targetRms / rms).coerceIn(1.0, 12.0) else 1.0
        val gain = kotlin.math.min(desiredGain, 32000.0 / maxAbs)
        val normalized = DoubleArray(samples.size) { idx ->
            ((samples[idx].toDouble() - mean) * gain).coerceIn(-32767.0, 32767.0)
        }

        val fftRing = Array(RING_SIZE) { DoubleArray(HALF_FFT) }
        val re = DoubleArray(FFT_SIZE)
        val im = DoubleArray(FFT_SIZE)

        val bandPeaks = linkedMapOf(
            BAND_250_520 to ArrayList<FrequencyPeak>(128),
            BAND_520_1450 to ArrayList<FrequencyPeak>(256),
            BAND_1450_3500 to ArrayList<FrequencyPeak>(256),
            BAND_3500_5500 to ArrayList<FrequencyPeak>(128),
        )

        val totalPasses = (normalized.size - FFT_SIZE) / HOP_SIZE + 1
        var ringWriteIdx = 0

        for (pass in 0 until totalPasses) {
            val offset = pass * HOP_SIZE
            for (i in 0 until FFT_SIZE) {
                re[i] = normalized[offset + i] * hanningWindow[i]
                im[i] = 0.0
            }

            fft2048(re, im)

            val slot = fftRing[ringWriteIdx % RING_SIZE]
            for (k in 0 until HALF_FFT) {
                val pwr = (re[k] * re[k] + im[k] * im[k]) / 131072.0
                slot[k] = max(pwr, 1e-10)
            }
            ringWriteIdx++

            // Once enough context frames are buffered, evaluate peak at pass - 10.
            if (pass >= 20) {
                val targetPass = pass - 10
                val targetSlot = fftRing[targetPass % RING_SIZE]

                for (bin in 32..704) {
                    val peakVal = targetSlot[bin]
                    if (peakVal < 1.0 / 64.0) continue

                    // Local 2D maximum over time [-6..+6] and frequency [-2..+2].
                    var isLocalMax = true
                    for (db in -2..2) {
                        val nbBin = bin + db
                        if (nbBin < 10 || nbBin >= HALF_FFT - 2) continue
                        if (db != 0 && targetSlot[nbBin] >= peakVal) {
                            isLocalMax = false
                            break
                        }
                    }
                    if (!isLocalMax) continue

                    for (dt in -6..6) {
                        if (dt == 0) continue
                        val neighborSlot = fftRing[(targetPass + dt) % RING_SIZE]
                        for (db in -1..1) {
                            if (neighborSlot[bin + db] > peakVal) {
                                isLocalMax = false
                                break
                            }
                        }
                        if (!isLocalMax) break
                    }
                    if (!isLocalMax) continue

                    // Log magnitude & quadratic bin interpolation matching Shazam's 64x fixed-point bin format.
                    val magBefore = ln(max(1.0 / 64.0, targetSlot[bin - 1])) * 1477.3 + 6144.0
                    val magPeak = ln(max(1.0 / 64.0, peakVal)) * 1477.3 + 6144.0
                    val magAfter = ln(max(1.0 / 64.0, targetSlot[bin + 1])) * 1477.3 + 6144.0

                    if (magPeak < 1200.0) continue

                    val peakVar1 = magPeak * 2.0 - magBefore - magAfter
                    if (peakVar1 <= 0.0) continue
                    val peakVar2 = ((magAfter - magBefore) * 32.0 / peakVar1).toInt()
                    val correctedBin = (bin * 64 + peakVar2).coerceIn(0, 65535)

                    val bandId = when (bin) {
                        in 32..66 -> BAND_250_520
                        in 67..185 -> BAND_520_1450
                        in 186..448 -> BAND_1450_3500
                        in 449..704 -> BAND_3500_5500
                        else -> continue
                    }

                    bandPeaks[bandId]?.add(
                        FrequencyPeak(
                            fftPassNumber = targetPass,
                            peakMagnitude = magPeak.toInt().coerceIn(0, 65535),
                            correctedPeakBin = correctedBin,
                        )
                    )
                }
            }
        }

        val totalPeaks = bandPeaks.values.sumOf { it.size }
        DebugLogManager.logInfo(
            "ShazamSig",
            "Generated sig: samples=${samples.size}, rms=${"%.1f".format(rms)}, gain=${"%.2f".format(gain)}x, peaks=$totalPeaks"
        )
        if (totalPeaks < 8) return null

        val contentsStream = ByteArrayOutputStream(2048)
        for ((bandId, peaks) in bandPeaks) {
            if (peaks.isEmpty()) continue
            val bandBuf = ByteArrayOutputStream(peaks.size * 6)
            var lastPass = 0
            for (peak in peaks) {
                val delta = peak.fftPassNumber - lastPass
                if (delta >= 255) {
                    bandBuf.write(0xFF)
                    writeIntLE(bandBuf, peak.fftPassNumber)
                    lastPass = peak.fftPassNumber
                } else if (delta >= 0) {
                    bandBuf.write(delta and 0xFF)
                    lastPass = peak.fftPassNumber
                }
                writeShortLE(bandBuf, peak.peakMagnitude)
                writeShortLE(bandBuf, peak.correctedPeakBin)
            }
            val rawBandBytes = bandBuf.toByteArray()
            writeIntLE(contentsStream, bandId)
            writeIntLE(contentsStream, rawBandBytes.size)
            contentsStream.write(rawBandBytes)
            val pad = (4 - (rawBandBytes.size % 4)) % 4
            repeat(pad) { contentsStream.write(0) }
        }

        val bodyBytes = contentsStream.toByteArray()
        val totalSize = 48 + 8 + bodyBytes.size
        val result = ByteArray(totalSize)

        // 48-byte RawSignatureHeader (Little-Endian)
        putIntLE(result, 0, 0xCAFE2580.toInt())
        // bytes 4..7 filled with CRC32 after writing payload
        putIntLE(result, 8, totalSize - 48)
        putIntLE(result, 12, 0x94119C00.toInt())
        // void1[3] at 16, 20, 24 stay 0
        putIntLE(result, 28, 3 shl 27) // 16000 Hz sample rate ID
        // void2[2] at 32, 36 stay 0
        putIntLE(result, 40, samples.size + (SAMPLE_RATE * 0.24).toInt())
        putIntLE(result, 44, (15 shl 19) + 0x40000)

        // Chunk container header
        putIntLE(result, 48, 0x40000000)
        putIntLE(result, 52, bodyBytes.size)
        System.arraycopy(bodyBytes, 0, result, 56, bodyBytes.size)

        val crc = CRC32()
        crc.update(result, 8, result.size - 8)
        putIntLE(result, 4, crc.value.toInt())

        return result
    }

    private fun fft2048(re: DoubleArray, im: DoubleArray) {
        for (i in 0 until FFT_SIZE) {
            val j = bitRev[i]
            if (i < j) {
                val tr = re[i]
                val ti = im[i]
                re[i] = re[j]
                im[i] = im[j]
                re[j] = tr
                im[j] = ti
            }
        }

        var len = 2
        while (len <= FFT_SIZE) {
            val halfLen = len ushr 1
            val tableStep = FFT_SIZE / len
            var i = 0
            while (i < FFT_SIZE) {
                var k = 0
                var tableIdx = 0
                while (k < halfLen) {
                    val wr = cosTable[tableIdx]
                    val wi = sinTable[tableIdx]
                    val evenIdx = i + k
                    val oddIdx = evenIdx + halfLen
                    val tRe = wr * re[oddIdx] - wi * im[oddIdx]
                    val tIm = wr * im[oddIdx] + wi * re[oddIdx]
                    re[oddIdx] = re[evenIdx] - tRe
                    im[oddIdx] = im[evenIdx] - tIm
                    re[evenIdx] += tRe
                    im[evenIdx] += tIm
                    k++
                    tableIdx += tableStep
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun writeIntLE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 24) and 0xFF)
    }

    private fun writeShortLE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    private fun putIntLE(dst: ByteArray, offset: Int, value: Int) {
        dst[offset] = (value and 0xFF).toByte()
        dst[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        dst[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        dst[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }
}
