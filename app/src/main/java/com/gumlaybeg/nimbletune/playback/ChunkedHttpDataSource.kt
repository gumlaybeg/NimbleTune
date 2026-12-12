package com.gumlaybeg.nimbletune.playback

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.HttpUtil
import kotlin.math.min

/**
 * Splits large HTTP GET transfers into bounded byte-range requests (e.g. 2 MB chunks)
 * while presenting the true full content length to ExoPlayer extractors.
 *
 * This avoids YouTube CDN un-ranged stream throttling without causing premature EOF
 * or malformed container errors in ProgressiveMediaPeriod.
 */
@UnstableApi
class ChunkedHttpDataSource(
    private val upstreamFactory: HttpDataSource.Factory,
    private val chunkSize: Long = DEFAULT_CHUNK_SIZE,
) : BaseDataSource(/* isNetwork = */ true) {

    class Factory(
        private val upstreamFactory: HttpDataSource.Factory,
        private val chunkSize: Long = DEFAULT_CHUNK_SIZE,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            ChunkedHttpDataSource(upstreamFactory, chunkSize)
    }

    private var upstream: HttpDataSource? = null
    private var baseDataSpec: DataSpec? = null
    private var opened = false
    private var chunkedTransfer = false
    private var currentPosition = 0L
    private var currentChunkRead = 0L
    private var currentChunkTarget = C.LENGTH_UNSET.toLong()
    private var totalBytesRemaining = C.LENGTH_UNSET.toLong()

    override fun open(dataSpec: DataSpec): Long {
        baseDataSpec = dataSpec
        currentPosition = dataSpec.position
        currentChunkRead = 0L
        currentChunkTarget = C.LENGTH_UNSET.toLong()
        totalBytesRemaining = dataSpec.length

        transferInitializing(dataSpec)

        if (dataSpec.httpMethod != DataSpec.HTTP_METHOD_GET) {
            val ds = upstreamFactory.createDataSource()
            upstream = ds
            chunkedTransfer = false
            val len = try {
                ds.open(dataSpec)
            } catch (t: Throwable) {
                closeUpstreamQuietly()
                throw t
            }
            totalBytesRemaining = len
            opened = true
            transferStarted(dataSpec)
            return len
        }

        val requestedTotal = dataSpec.length
        val firstChunkLength = if (requestedTotal != C.LENGTH_UNSET.toLong()) {
            min(requestedTotal, chunkSize)
        } else {
            chunkSize
        }

        val openedChunkLen = try {
            openChunk(dataSpec, currentPosition, firstChunkLength)
        } catch (t: Throwable) {
            closeUpstreamQuietly()
            throw t
        }

        val headers = upstream?.responseHeaders.orEmpty()
        val contentRange = headers.entries
            .firstOrNull { it.key.equals("Content-Range", ignoreCase = true) }
            ?.value
            ?.firstOrNull()
        val contentLengthHeader = headers.entries
            .firstOrNull { it.key.equals("Content-Length", ignoreCase = true) }
            ?.value
            ?.firstOrNull()

        if (!contentRange.isNullOrBlank()) {
            chunkedTransfer = true
            val documentSize = HttpUtil.getDocumentSize(contentRange)
            totalBytesRemaining = when {
                documentSize != C.LENGTH_UNSET.toLong() -> {
                    val availableFromPos = (documentSize - dataSpec.position).coerceAtLeast(0L)
                    if (requestedTotal != C.LENGTH_UNSET.toLong()) {
                        min(requestedTotal, availableFromPos)
                    } else {
                        availableFromPos
                    }
                }
                openedChunkLen != C.LENGTH_UNSET.toLong() && openedChunkLen < firstChunkLength -> {
                    openedChunkLen
                }
                else -> requestedTotal
            }
        } else {
            // Server ignored Range and returned a single full response; stream without re-opening chunks.
            chunkedTransfer = false
            currentChunkTarget = C.LENGTH_UNSET.toLong()
            val fullLen = HttpUtil.getContentLength(contentLengthHeader, contentRange)
            totalBytesRemaining = when {
                openedChunkLen != C.LENGTH_UNSET.toLong() -> openedChunkLen
                fullLen != C.LENGTH_UNSET.toLong() -> fullLen
                else -> requestedTotal
            }
        }

        opened = true
        transferStarted(dataSpec)
        return totalBytesRemaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (totalBytesRemaining == 0L) return C.RESULT_END_OF_INPUT

        while (true) {
            val ds = upstream ?: return C.RESULT_END_OF_INPUT
            val maxRead = if (totalBytesRemaining != C.LENGTH_UNSET.toLong()) {
                min(length.toLong(), totalBytesRemaining).toInt()
            } else {
                length
            }
            if (maxRead <= 0) {
                totalBytesRemaining = 0L
                return C.RESULT_END_OF_INPUT
            }

            val bytesRead = ds.read(buffer, offset, maxRead)
            if (bytesRead > 0) {
                currentPosition += bytesRead
                currentChunkRead += bytesRead
                if (totalBytesRemaining != C.LENGTH_UNSET.toLong()) {
                    totalBytesRemaining -= bytesRead
                }
                bytesTransferred(bytesRead)
                return bytesRead
            }

            // Reached end of current upstream stream
            if (!chunkedTransfer ||
                totalBytesRemaining == 0L ||
                currentChunkTarget == C.LENGTH_UNSET.toLong() ||
                currentChunkRead < currentChunkTarget
            ) {
                totalBytesRemaining = 0L
                return C.RESULT_END_OF_INPUT
            }

            // Current chunk finished cleanly; open next bounded range chunk
            val spec = baseDataSpec ?: return C.RESULT_END_OF_INPUT
            closeUpstreamQuietly()
            val nextChunkLength = if (totalBytesRemaining != C.LENGTH_UNSET.toLong()) {
                min(totalBytesRemaining, chunkSize)
            } else {
                chunkSize
            }
            if (nextChunkLength <= 0L) {
                totalBytesRemaining = 0L
                return C.RESULT_END_OF_INPUT
            }

            val nextOpened = try {
                openChunk(spec, currentPosition, nextChunkLength)
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                if (e.responseCode == 416) {
                    closeUpstreamQuietly()
                    totalBytesRemaining = 0L
                    return C.RESULT_END_OF_INPUT
                }
                throw e
            }
            if (nextOpened == 0L) {
                closeUpstreamQuietly()
                totalBytesRemaining = 0L
                return C.RESULT_END_OF_INPUT
            }
        }
    }

    private fun openChunk(baseSpec: DataSpec, position: Long, length: Long): Long {
        val ds = upstreamFactory.createDataSource()
        upstream = ds
        currentChunkRead = 0L
        val chunkSpec = baseSpec.buildUpon()
            .setPosition(position)
            .setLength(length)
            .build()
        val openedLen = ds.open(chunkSpec)
        currentChunkTarget = if (openedLen != C.LENGTH_UNSET.toLong() && openedLen > 0L) openedLen else length
        return openedLen
    }

    private fun closeUpstreamQuietly() {
        val ds = upstream
        upstream = null
        if (ds != null) {
            try {
                ds.close()
            } catch (_: Throwable) {
            }
        }
    }

    override fun getUri(): Uri? = upstream?.uri ?: baseDataSpec?.uri

    override fun getResponseHeaders(): Map<String, List<String>> =
        upstream?.responseHeaders.orEmpty()

    override fun close() {
        baseDataSpec = null
        closeUpstreamQuietly()
        if (opened) {
            opened = false
            transferEnded()
        }
    }

    companion object {
        const val DEFAULT_CHUNK_SIZE = 2 * 1024 * 1024L
    }
}
