package com.gumlaybeg.nimbletune.playback

import android.content.Context
import android.content.SharedPreferences
import android.view.TextureView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.gumlaybeg.nimbletune.constants.VideoQuality
import com.gumlaybeg.nimbletune.extensions.isVideoItem
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.utils.DebugLogManager
import com.gumlaybeg.nimbletune.utils.TubeXPlayer
import com.gumlaybeg.nimbletune.utils.YTPlayerUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class MusicVideoQualityState(
    val options: List<VideoQuality> = listOf(
        VideoQuality.AUTO,
        VideoQuality.HIGHEST,
        VideoQuality.Q2160P,
        VideoQuality.Q1440P,
        VideoQuality.Q1080P,
        VideoQuality.Q720P,
        VideoQuality.Q480P,
        VideoQuality.Q360P,
    ),
    val selected: VideoQuality = VideoQuality.AUTO,
    val heldHeight: Int? = null,
    val activeHeight: Int? = null,
    val label: String? = null,
)

/**
 * Dual-player music video engine: runs a second silent, video-only ExoPlayer
 * synchronized to the main audio Player's clock.
 *
 * The main audio player stays completely untouched (cache, EQ, crossfade, Auto-Mix),
 * and video failures never interrupt audio or trigger audio "Stream error" recovery.
 * Streams only while a visible TextureView surface claims the engine.
 */
@androidx.annotation.OptIn(UnstableApi::class)
object MusicVideoEngine {

    private const val TAG = "MusicVideoEngine"

    /** Past this drift the picture seeks; below it, playback speed nudges smoothly up to +/-22%. */
    private const val SEEK_DRIFT_MS = 950L
    private const val IGNORE_DRIFT_MS = 25L
    private const val SYNC_EVERY_MS = 200L
    private const val SEEK_COOLDOWN_MS = 2_200L

    /** Keep decoder alive briefly across rotation / fullscreen transitions. */
    private const val RELEASE_GRACE_MS = 4_000L

    /** Bounded byte-range size; capped to 512 KiB for ANDROID_VR/TVHTML5_SIMPLY* inside ChunkedHttpDataSource. */
    private const val CHUNK_BYTES = 1024L * 1024L

    /** Safety margin before URL expiration when reusing a resolved video stream. */
    private const val STREAM_EXPIRY_BUFFER_MS = 60_000L

    private const val PREFS_NAME = "music_video"
    private const val KEY_QUALITY = "quality_height"
    private const val KEY_QUALITY_ENUM = "quality_mode"
    private const val MAX_REFUSED_ATTEMPTS = 3
    private val REFUSAL_CODES = setOf(403, 404, 410)
    private val HEIGHT_LADDER = listOf(2160, 1440, 1080, 720, 480, 360)

    private data class CachedVideo(
        val url: String,
        val headers: Map<String, String>,
        val mimeType: String,
        val height: Int?,
        val width: Int?,
        val fps: Int?,
        val label: String,
        val requestedCap: Int,
        val expiresAtMs: Long,
        val clientName: String,
    )

    private class SurfaceClaim(val view: TextureView, val priority: Int)

    private val scope = MainScope()
    private val surfaces = ArrayList<SurfaceClaim>()
    private val streams = LinkedHashMap<String, CachedVideo>()
    private val noPicture = HashSet<String>()
    private val refusedAttempts = HashMap<String, Int>()
    private val stepDownCaps = HashMap<String, Int>()
    private val chunkRefusedClients = ConcurrentHashMap<String, String>()
    private val inFlightPrewarms = HashMap<String, Job>()

    private var controller: Player? = null
    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null
    private var videoPlayer: ExoPlayer? = null
    private var loadedId: String? = null
    private var loadedCap = 720
    private var loadedClientName: String? = null
    private var lastLoggedFrameKey: String? = null
    private var loadJob: Job? = null
    private var syncJob: Job? = null
    private var releaseJob: Job? = null
    private var lastSeekAt = 0L
    private var seekStartedAt = 0L
    private var seekLeadMs = 140L

    var onQualityLabelChanged: ((videoId: String, label: String?) -> Unit)? = null

    private val _disabledTrackIds = MutableStateFlow<Set<String>>(emptySet())
    val disabledTrackIds: StateFlow<Set<String>> = _disabledTrackIds.asStateFlow()

    private val _shownVideoId = MutableStateFlow<String?>(null)
    val shownVideoId: StateFlow<String?> = _shownVideoId.asStateFlow()

    private val _frameOn = MutableStateFlow<TextureView?>(null)
    internal val frameOn: StateFlow<TextureView?> = _frameOn.asStateFlow()

    private val _aspect = MutableStateFlow(16f / 9f)
    val aspect: StateFlow<Float> = _aspect.asStateFlow()

    private val _videoSize = MutableStateFlow(VideoSize.UNKNOWN)
    val videoSize: StateFlow<VideoSize> = _videoSize.asStateFlow()

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _quality = MutableStateFlow(MusicVideoQualityState())
    val quality: StateFlow<MusicVideoQualityState> = _quality.asStateFlow()

    private fun topSurface(): TextureView? =
        surfaces.lastOrNull { s -> surfaces.none { it.priority > s.priority } }?.view

    fun isTrackDisabled(videoId: String): Boolean = _disabledTrackIds.value.contains(videoId)

    fun applyVideoPreference(metadata: MediaMetadata?): MediaMetadata? {
        if (metadata == null) return null
        return if (metadata.isVideo && isTrackDisabled(metadata.id)) {
            metadata.copy(isVideo = false)
        } else {
            metadata
        }
    }

    fun setTrackVideoEnabled(videoId: String, enabled: Boolean) {
        val current = _disabledTrackIds.value
        val updated = if (enabled) current - videoId else current + videoId
        if (updated != current) {
            _disabledTrackIds.value = updated
        }
        if (enabled) {
            noPicture.remove(videoId)
            refusedAttempts.remove(videoId)
            stepDownCaps.remove(videoId)
            chunkRefusedClients.remove(videoId)
        } else if (loadedId == videoId) {
            unload()
            onQualityLabelChanged?.invoke(videoId, null)
        }
        refresh()
    }

    fun clearSessionCaches() {
        noPicture.clear()
        streams.clear()
        refusedAttempts.clear()
        stepDownCaps.clear()
        chunkRefusedClients.clear()
        refresh()
    }

    fun resetForNewQueue() {
        noPicture.clear()
        refusedAttempts.clear()
        stepDownCaps.clear()
        chunkRefusedClients.clear()
        if (_disabledTrackIds.value.isNotEmpty()) {
            _disabledTrackIds.value = emptySet()
        }
        refresh()
    }

    /**
     * Resolves and probes the stream URL in the background when a music-video track becomes active
     * so claiming the visible video surface prepares ExoPlayer without waiting on extraction.
     */
    fun prewarm(videoId: String) {
        val ctx = appContext ?: return
        val resolvedTargetId = YTPlayerUtils.resolveTargetVideoId(videoId)
        if (videoId.isBlank() || videoId.startsWith("LA") || !YTPlayerUtils.isLikelyYouTubeVideoId(resolvedTargetId) || isTrackDisabled(videoId) || videoId in noPicture) return
        val cap = capFor(videoId)
        if (cachedStream(videoId, cap) != null) return
        if (loadedId == videoId && loadJob?.isActive == true) return
        if (inFlightPrewarms[videoId]?.isActive == true) return

        inFlightPrewarms[videoId] = scope.launch {
            try {
                val resolved = withContext(Dispatchers.IO) {
                    resolveCachedVideo(videoId, cap)
                }
                streams[videoId] = resolved
                while (streams.size > 8) streams.remove(streams.keys.first())
                // Populate video aspect and label metadata early for smoother UI transitions
                if (wantedVideoId() == videoId && _quality.value.label == null) {
                    _quality.value = _quality.value.copy(
                        activeHeight = resolved.height ?: cap,
                        label = resolved.label,
                    )
                    onQualityLabelChanged?.invoke(videoId, resolved.label)
                }
            } catch (_: CancellationException) {
                // Ignore prewarm cancellation
            } catch (_: Exception) {
                // Ignore prewarm failure; load() will handle retries and fallback if claimed.
            } finally {
                inFlightPrewarms.remove(videoId)
            }
        }
    }

    private val controllerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            refresh()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playing.value = isPlaying
            sync()
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            sync()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            lastSeekAt = 0L
            sync()
        }
    }

    private val videoPlayerListener = object : Player.Listener {
        override fun onRenderedFirstFrame() {
            val activeSurface = topSurface()
            _frameOn.value = activeSurface
            _shownVideoId.value = loadedId
            _isBuffering.value = false
            loadedId?.let { id ->
                val frameKey = "$id:${activeSurface?.hashCode() ?: 0}"
                if (lastLoggedFrameKey != frameKey) {
                    lastLoggedFrameKey = frameKey
                    val sz = _videoSize.value
                    DebugLogManager.logInfo(TAG, "[$id] First video frame rendered (${sz.width}x${sz.height})")
                }
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            val width = videoSize.width * videoSize.pixelWidthHeightRatio
            if (width > 0f && videoSize.height > 0) {
                _videoSize.value = videoSize
                _aspect.value = width / videoSize.height
                _quality.value = _quality.value.copy(activeHeight = videoSize.height)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    if (loadedId != null) _isBuffering.value = true
                }
                Player.STATE_READY -> {
                    _isBuffering.value = false
                    if (seekStartedAt > 0L) {
                        val took = System.currentTimeMillis() - seekStartedAt
                        seekLeadMs = ((seekLeadMs + took) / 2L).coerceIn(0L, 650L)
                        seekStartedAt = 0L
                    }
                }
                Player.STATE_ENDED, Player.STATE_IDLE -> {
                    _isBuffering.value = false
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val id = loadedId ?: return
            val failedClient = chunkRefusedClients.remove(id) ?: loadedClientName
            DebugLogManager.logWarn(
                TAG,
                "[$id] Video playback failed at ${loadedCap}p via $failedClient (${error.errorCodeName}): ${error.cause?.message ?: error.message}",
            )
            streams.remove(id)

            val isContainerOrParserError =
                error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE

            val wasRefused = isRefusal(error) || failedClient != null || isContainerOrParserError
            if (wasRefused) {
                val targetVideoId = YTPlayerUtils.resolveTargetVideoId(id)
                failedClient?.let { TubeXPlayer.markStreamClientFailed(targetVideoId, it) }
                val attempts = (refusedAttempts[id] ?: 0) + 1
                if (attempts <= MAX_REFUSED_ATTEMPTS) {
                    refusedAttempts[id] = attempts
                    DebugLogManager.logWarn(
                        TAG,
                        "[$id] Video stream refused/corrupted on $failedClient; rotating client and retrying ($attempts/$MAX_REFUSED_ATTEMPTS)",
                    )
                    loadJob?.cancel()
                    loadJob = scope.launch {
                        withContext(Dispatchers.IO) {
                            TubeXPlayer.refreshAfterStreamRejection()
                        }
                        if (loadedId == id || wantedVideoId() == id) {
                            load(id)
                        }
                    }
                    return
                }
            }

            val nextLower = HEIGHT_LADDER.firstOrNull { it < loadedCap }
            if (nextLower != null && (stepDownCaps[id] ?: Int.MAX_VALUE) > nextLower) {
                stepDownCaps[id] = nextLower
                refusedAttempts[id] = 0
                DebugLogManager.logWarn(TAG, "[$id] Stepping video quality down from ${loadedCap}p to ${nextLower}p")
                load(id)
                return
            }

            DebugLogManager.logWarn(TAG, "[$id] Giving up on video; keeping audio-only playback")
            noPicture += id
            onQualityLabelChanged?.invoke(id, "Audio fallback")
            unload()
        }
    }

    /** Attach to the main audio Player (or null on service destroy). Call on main thread. */
    fun attach(player: Player?, context: Context? = null) {
        if (context != null) {
            appContext = context.applicationContext
            ensurePrefs(appContext!!)
        }
        if (controller === player) return
        controller?.removeListener(controllerListener)
        controller = player
        player?.addListener(controllerListener)
        _playing.value = player?.isPlaying == true
        if (player == null) {
            releaseJob?.cancel()
            inFlightPrewarms.values.forEach { it.cancel() }
            inFlightPrewarms.clear()
            unload()
            videoPlayer?.release()
            videoPlayer = null
        } else {
            refresh()
        }
    }

    /** Claim the single decoder for [view] while mounted and foregrounded. Main thread. */
    internal fun claim(view: TextureView, priority: Int): () -> Unit {
        releaseJob?.cancel()
        surfaces.removeAll { it.view === view }
        surfaces += SurfaceClaim(view, priority)
        val app = view.context.applicationContext
        appContext = app
        ensurePrefs(app)
        val exo = ensurePlayer(app)
        if (topSurface() === view) {
            _frameOn.value = null
            lastLoggedFrameKey = null
            exo.setVideoTextureView(view)
            repaint()
        }
        refresh()
        return release@{
            val wasTop = topSurface() === view
            surfaces.removeAll { it.view === view }
            if (!wasTop) return@release
            if (_frameOn.value === view) _frameOn.value = null
            val next = topSurface()
            if (next != null) {
                lastLoggedFrameKey = null
                exo.setVideoTextureView(next)
                repaint()
            } else {
                exo.clearVideoTextureView(view)
                releaseJob = scope.launch {
                    delay(RELEASE_GRACE_MS)
                    if (surfaces.isEmpty()) unload()
                }
            }
        }
    }

    private fun ensurePrefs(context: Context) {
        if (prefs != null) return
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).also { stored ->
            val savedEnum = stored.getString(KEY_QUALITY_ENUM, null)
                ?.let { name -> VideoQuality.entries.firstOrNull { it.name == name } }
            val resolved = if (savedEnum != null) {
                savedEnum
            } else {
                val held = stored.getInt(KEY_QUALITY, 0).takeIf { it > 0 }
                when (held) {
                    null -> VideoQuality.AUTO
                    else -> VideoQuality.entries.firstOrNull { it.maxHeight == held } ?: VideoQuality.AUTO
                }
            }
            _quality.value = _quality.value.copy(
                selected = resolved,
                heldHeight = resolved.maxHeight,
            )
        }
    }

    private fun ensurePlayer(context: Context): ExoPlayer = videoPlayer ?: ExoPlayer.Builder(
        context,
        DefaultRenderersFactory(context).setEnableDecoderFallback(true),
    )
        .setLoadControl(
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(12_000, 30_000, 200, 500)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
        )
        .build()
        .apply {
            volume = 0f
            setSeekParameters(SeekParameters.CLOSEST_SYNC)
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                .build()
            addListener(videoPlayerListener)
        }
        .also { videoPlayer = it }

    private fun repaint() {
        val exo = videoPlayer ?: return
        if (!exo.playWhenReady && exo.playbackState != Player.STATE_IDLE && exo.currentPosition > 50L) {
            exo.seekTo(exo.currentPosition)
        }
    }

    private fun wantedVideoId(): String? {
        val item = controller?.currentMediaItem ?: return null
        val id = item.mediaId
        val targetId = YTPlayerUtils.resolveTargetVideoId(id)
        if (!item.isVideoItem || id.startsWith("LA") || !YTPlayerUtils.isLikelyYouTubeVideoId(targetId)) return null
        if (isTrackDisabled(id) || id in noPicture) return null
        return id
    }

    fun refresh() {
        val videoId = if (surfaces.isEmpty()) null else wantedVideoId()
        if (videoId == null) {
            if (surfaces.isNotEmpty() || wantedVideoId() != loadedId) {
                unload()
            }
            return
        }
        if (videoId == loadedId) {
            startSync()
            return
        }
        load(videoId)
    }

    fun setVideoQuality(quality: VideoQuality, reload: Boolean = true) {
        if (_quality.value.selected == quality && _quality.value.heldHeight == quality.maxHeight) {
            return
        }
        prefs?.edit()?.apply {
            putString(KEY_QUALITY_ENUM, quality.name)
            val h = quality.maxHeight
            if (h == null) remove(KEY_QUALITY) else putInt(KEY_QUALITY, h)
        }?.apply()
        _quality.value = _quality.value.copy(
            selected = quality,
            heldHeight = quality.maxHeight,
        )
        if (!reload) return
        val id = loadedId ?: wantedVideoId() ?: return
        streams.remove(id)
        stepDownCaps.remove(id)
        noPicture.remove(id)
        refusedAttempts.remove(id)
        if (surfaces.isNotEmpty()) {
            load(id)
        }
    }

    /** Hold video resolution at [height] (e.g. 1080/720/480/360) or null for Auto. */
    fun setQuality(height: Int?) {
        val mapped = when (height) {
            null -> VideoQuality.AUTO
            else -> VideoQuality.entries.firstOrNull { it.maxHeight == height } ?: VideoQuality.AUTO
        }
        setVideoQuality(mapped, reload = true)
    }

    private fun capFor(videoId: String): Int {
        val auto = appContext?.let { TubeXPlayer.resolveAdaptiveVideoMaxHeight(it) } ?: 720
        val desired = _quality.value.selected.maxHeight ?: auto
        val stepDown = stepDownCaps[videoId]
        return if (stepDown != null) minOf(desired, stepDown) else desired
    }

    private fun isRefusal(error: PlaybackException): Boolean =
        generateSequence<Throwable>(error) { it.cause }
            .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
            .any { it.responseCode in REFUSAL_CODES }

    private fun cachedStream(videoId: String, cap: Int): CachedVideo? {
        val entry = streams[videoId] ?: return null
        val now = System.currentTimeMillis()
        if (entry.requestedCap != cap || entry.expiresAtMs <= now + STREAM_EXPIRY_BUFFER_MS) {
            streams.remove(videoId)
            return null
        }
        return entry
    }

    private suspend fun resolveCachedVideo(videoId: String, cap: Int): CachedVideo {
        val targetVideoId = YTPlayerUtils.resolveTargetVideoId(videoId)
        val data = TubeXPlayer.resolveVideoStream(
            videoId = targetVideoId,
            maxHeight = cap,
        ).getOrThrow()

        val rawMime = data.format.mimeType
        val cleanMime = rawMime.substringBefore(';').trim().ifBlank { "video/mp4" }
        if (!cleanMime.startsWith("video/")) {
            throw IllegalStateException("Non-video mime type returned: $cleanMime")
        }
        val mimeLower = rawMime.lowercase()
        val codecShort = when {
            mimeLower.contains("avc1") -> "H.264"
            mimeLower.contains("vp9") -> "VP9"
            mimeLower.contains("av01") -> "AV1"
            else -> "Video"
        }
        val resolvedHeight = data.format.height
        val fps = data.format.fps
        val label = buildString {
            append("${resolvedHeight ?: cap}p")
            if (fps != null && fps > 30) append(fps)
            append(" · $codecShort")
        }
        return CachedVideo(
            url = data.streamUrl,
            headers = data.streamHeaders,
            mimeType = cleanMime,
            height = resolvedHeight,
            width = data.format.width,
            fps = fps,
            label = label,
            requestedCap = cap,
            expiresAtMs = System.currentTimeMillis() + (data.streamExpiresInSeconds * 1000L),
            clientName = data.streamClient,
        )
    }

    private fun load(videoId: String) {
        val ctx = appContext ?: return
        unload()
        loadedId = videoId
        val cap = capFor(videoId)
        loadedCap = cap
        _isBuffering.value = true

        loadJob = scope.launch {
            val stream = try {
                cachedStream(videoId, cap) ?: withContext(Dispatchers.IO) {
                    resolveCachedVideo(videoId, cap)
                }.also { resolved ->
                    streams[videoId] = resolved
                    while (streams.size > 8) streams.remove(streams.keys.first())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DebugLogManager.logWarn(TAG, "[$videoId] Failed to resolve video (${cap}p): ${e.message}")
                if (loadedId == videoId) {
                    loadedId = null
                    _isBuffering.value = false
                    noPicture += videoId
                    onQualityLabelChanged?.invoke(videoId, "Audio fallback")
                }
                return@launch
            }

            if (loadedId != videoId || surfaces.isEmpty()) return@launch
            loadedClientName = stream.clientName
            val exo = ensurePlayer(ctx)
            topSurface()?.let { view ->
                exo.setVideoTextureView(view)
            }

            val upstreamFactory = OkHttpDataSource.Factory(YTPlayerUtils.createVideoOkHttpClient())
                .setDefaultRequestProperties(stream.headers)
            val chunkedFactory = ChunkedHttpDataSource.Factory(
                upstreamFactory = upstreamFactory,
                chunkSize = CHUNK_BYTES,
                onRefused = { _, _ ->
                    chunkRefusedClients[videoId] = stream.clientName
                    TubeXPlayer.markStreamClientFailed(YTPlayerUtils.resolveTargetVideoId(videoId), stream.clientName)
                },
            )
            val mediaItem = MediaItem.Builder()
                .setUri(stream.url)
                .setMimeType(stream.mimeType)
                .build()
            val source = ProgressiveMediaSource.Factory(chunkedFactory)
                .createMediaSource(mediaItem)

            if ((stream.width ?: 0) > 0 && (stream.height ?: 0) > 0) {
                val w = stream.width!!
                val h = stream.height!!
                _aspect.value = w.toFloat() / h.toFloat()
                _videoSize.value = VideoSize(w, h)
            }
            _quality.value = _quality.value.copy(
                activeHeight = stream.height ?: cap,
                label = stream.label,
            )
            onQualityLabelChanged?.invoke(videoId, stream.label)
            DebugLogManager.logInfo(
                TAG,
                "[$videoId] Starting dual-player video (${stream.label}, mime=${stream.mimeType}) via innertubex/${stream.clientName}",
            )

            val audio = controller
            val audioPlaying = audio?.isPlaying == true
            val startPos = audio?.currentPosition?.coerceAtLeast(0L) ?: 0L
            val initialPos = if (audioPlaying && startPos > 500L) startPos + seekLeadMs else startPos

            exo.setMediaSource(source, initialPos)
            exo.playWhenReady = audioPlaying
            exo.prepare()
            lastSeekAt = System.currentTimeMillis()
            seekStartedAt = if (audioPlaying && initialPos > 0L) lastSeekAt else 0L
            startSync()
        }
    }

    private fun unload() {
        loadJob?.cancel()
        loadJob = null
        syncJob?.cancel()
        syncJob = null
        loadedId = null
        loadedClientName = null
        lastLoggedFrameKey = null
        _shownVideoId.value = null
        _frameOn.value = null
        _videoSize.value = VideoSize.UNKNOWN
        _isBuffering.value = false
        _quality.value = _quality.value.copy(activeHeight = null, label = null)
        videoPlayer?.let {
            it.stop()
            it.clearMediaItems()
        }
    }

    private fun startSync() {
        if (syncJob?.isActive == true) return
        syncJob = scope.launch {
            while (isActive) {
                sync()
                delay(SYNC_EVERY_MS)
            }
        }
    }

    private fun sync() {
        val audio = controller ?: return
        val exo = videoPlayer ?: return
        if (loadedId == null || exo.playbackState == Player.STATE_IDLE || exo.playbackState == Player.STATE_ENDED) return

        val speed = audio.playbackParameters.speed
        val audioPos = audio.currentPosition.coerceAtLeast(0L)
        val now = System.currentTimeMillis()

        if (!audio.isPlaying) {
            exo.playWhenReady = false
            setSpeed(exo, speed)
            if (abs(exo.currentPosition - audioPos) > 60L && now - lastSeekAt > 180L) {
                seek(exo, audioPos, trackLead = false)
            }
            return
        }

        exo.playWhenReady = true
        if (exo.playbackState == Player.STATE_BUFFERING) return

        val drift = exo.currentPosition - audioPos
        if (abs(drift) > SEEK_DRIFT_MS) {
            if (now - lastSeekAt > SEEK_COOLDOWN_MS) {
                seek(exo, audioPos + seekLeadMs, trackLead = true)
            }
            return
        }

        val nudge = if (abs(drift) > IGNORE_DRIFT_MS) (-drift / 900f).coerceIn(-0.22f, 0.22f) else 0f
        setSpeed(exo, speed * (1f + nudge))
    }

    private fun seek(exo: ExoPlayer, positionMs: Long, trackLead: Boolean) {
        lastSeekAt = System.currentTimeMillis()
        seekStartedAt = if (trackLead) lastSeekAt else 0L
        exo.seekTo(positionMs.coerceAtLeast(0L))
    }

    private fun setSpeed(exo: ExoPlayer, speed: Float) {
        if (abs(exo.playbackParameters.speed - speed) > 0.005f) {
            exo.playbackParameters = PlaybackParameters(speed)
        }
    }
}
