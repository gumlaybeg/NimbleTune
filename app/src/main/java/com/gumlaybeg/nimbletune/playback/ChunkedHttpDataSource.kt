package com.gumlaybeg.nimbletune.playback

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import com.gumlaybeg.nimbletune.utils.DebugLogManager
import com.gumlaybeg.nimbletune.utils.TubeXPlayer
import java.io.IOException
import java.io.InterruptedIOException
import java.nio.channels.ClosedByInterruptException
import java.util.concurrent.CancellationException

/**
 * Fetches progressive streams as a sequence of bounded byte-range requests instead of
 * one open-ended GET.
 *
 * googlevideo throttles unbounded GETs to roughly playback speed (~15 KB/s), which keeps
 * audio and video stuck buffering with no spare bandwidth to catch up. Bounded ranges are
 * served at line rate, and capping each range via [TubeXPlayer.rangeBytesFor] respects
 * stricter client limits (512 KiB for ANDROID_VR / TVHTML5_SIMPLY*, 1 MiB otherwise).
 */
@UnstableApi
class ChunkedHttpDataSource(
    private val upstream: DataSource,
    private val chunkSize: Long = DEFAULT_CHUNK_SIZE,
    private val onRefused: ((url: String, responseCode: Int) -> Unit)? = null,
) : DataSource {

    class Factory(
        private val upstreamFactory: DataSource.Factory,
        private val chunkSize: Long = DEFAULT_CHUNK_SIZE,
        private val onRefused: ((url: String, responseCode: Int) -> Unit)? = null,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            ChunkedHttpDataSource(
                upstream = upstreamFactory.createDataSource(),
                chunkSize = chunkSize,
                onRefused = onRefused,
            )
    }

    private var baseSpec: DataSpec? = null
    private var position = 0L
    private var bytesRemaining = 0L
    private var chunkRemaining = 0L
    private var chunkOpen = false
    private var rangeBytes = chunkSize
    private var passthrough = false

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        baseSpec = dataSpec
        position = dataSpec.position

        val total = dataSpec.uri.getQueryParameter("clen")?.toLongOrNull()
        if (total == null || dataSpec.httpMethod != DataSpec.HTTP_METHOD_GET) {
            passthrough = true
            chunkOpen = true
            return try {
                upstream.open(dataSpec)
            } catch (e: Exception) {
                chunkOpen = false
                if (!isCancellation(e)) {
                    val who = dataSpec.uri.host ?: dataSpec.uri.toString().take(120)
                    DebugLogManager.logWarn(TAG, "$who refused stream open: ${e.message}")
                    reportRefusal(dataSpec, e)
                }
                throw e
            }
        }

        passthrough = false
        val end = if (dataSpec.length == C.LENGTH_UNSET.toLong()) {
            total
        } else {
            minOf(total, position + dataSpec.length)
        }
        bytesRemaining = (end - position).coerceAtLeast(0L)
        rangeBytes = minOf(chunkSize, TubeXPlayer.rangeBytesFor(dataSpec.uri.toString()))
        if (bytesRemaining > 0L) {
            openChunk()
        }
        return bytesRemaining
    }

    private fun openChunk() {
        val length = minOf(rangeBytes, bytesRemaining)
        val spec = requireNotNull(baseSpec).buildUpon()
            .setPosition(position)
            .setLength(length)
            .build()
        try {
            upstream.open(spec)
        } catch (e: Exception) {
            chunkOpen = false
            if (!isCancellation(e)) {
                val clientParam = spec.uri.getQueryParameter("c")
                DebugLogManager.logWarn(
                    TAG,
                    "range $position-${position + length - 1} refused for $clientParam: ${e.message}",
                )
                reportRefusal(spec, e)
            }
            throw e
        }
        chunkRemaining = length
        chunkOpen = true
    }

    private fun isCancellation(error: Throwable): Boolean =
        generateSequence<Throwable>(error) { it.cause }.any { cause ->
            cause is InterruptedIOException ||
                cause is ClosedByInterruptException ||
                cause is CancellationException ||
                cause is kotlinx.coroutines.CancellationException ||
                (cause is IOException && (
                    cause.message?.contains("cancel", ignoreCase = true) == true ||
                        cause.message?.contains("socket closed", ignoreCase = true) == true
                    ))
        }

    private fun reportRefusal(spec: DataSpec, e: Exception) {
        val httpError = generateSequence<Throwable>(e) { it.cause }
            .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
            .firstOrNull() ?: return
        val code = httpError.responseCode
        if (code == 403 || code == 404 || code == 410) {
            onRefused?.invoke(spec.uri.toString(), code)
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (passthrough) return upstream.read(buffer, offset, length)
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT

        repeat(MAX_EMPTY_RANGES) {
            if (chunkRemaining == 0L) {
                closeChunk()
                openChunk()
            }
            val read = upstream.read(buffer, offset, minOf(length.toLong(), chunkRemaining).toInt())
            if (read != C.RESULT_END_OF_INPUT) {
                position += read
                chunkRemaining -= read
                bytesRemaining -= read
                return read
            }
            chunkRemaining = 0L
        }
        return C.RESULT_END_OF_INPUT
    }

    private fun closeChunk() {
        if (chunkOpen) {
            try {
                upstream.close()
            } catch (_: Exception) {
            }
            chunkOpen = false
        }
    }

    override fun getUri(): Uri? = upstream.uri ?: baseSpec?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        closeChunk()
        baseSpec = null
        bytesRemaining = 0L
        chunkRemaining = 0L
    }

    companion object {
        private const val TAG = "ChunkedHttpDataSource"
        const val DEFAULT_CHUNK_SIZE = 1024L * 1024L
        private const val MAX_EMPTY_RANGES = 3
    }
}
