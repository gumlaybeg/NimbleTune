package com.gumlaybeg.nimbletune.playback

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
import android.database.SQLException
import android.media.audiofx.AudioEffect
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.datastore.preferences.core.edit
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Player.EVENT_POSITION_DISCONTINUITY
import androidx.media3.common.Player.EVENT_TIMELINE_CHANGED
import androidx.media3.common.Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
import androidx.media3.common.Player.MEDIA_ITEM_TRANSITION_REASON_SEEK
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_IDLE
import androidx.media3.common.Timeline
import androidx.media3.common.VideoSize
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioOffloadSupportProvider
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaController
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionToken
import androidx.media3.ui.DefaultMediaDescriptionAdapter
import androidx.media3.ui.PlayerNotificationManager
import com.google.common.util.concurrent.MoreExecutors
import com.gumlaybeg.nimbletune.MainActivity
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AudioNormalizationKey
import com.gumlaybeg.nimbletune.constants.AudioOffload
import com.gumlaybeg.nimbletune.constants.AudioQuality
import com.gumlaybeg.nimbletune.constants.AudioQualityKey
import com.gumlaybeg.nimbletune.constants.AutoLoadMoreKey
import com.gumlaybeg.nimbletune.constants.AutoMixKey
import com.gumlaybeg.nimbletune.constants.CrossfadeDurationKey
import com.gumlaybeg.nimbletune.constants.CrossfadeDurationMsKey
import com.gumlaybeg.nimbletune.constants.GaplessPlaybackKey
import com.gumlaybeg.nimbletune.constants.KeepAliveKey
import com.gumlaybeg.nimbletune.constants.LastPosKey
import com.gumlaybeg.nimbletune.constants.MediaSessionConstants.CommandToggleLike
import com.gumlaybeg.nimbletune.constants.MediaSessionConstants.CommandToggleRepeatMode
import com.gumlaybeg.nimbletune.constants.MediaSessionConstants.CommandToggleShuffle
import com.gumlaybeg.nimbletune.constants.MediaSessionConstants.CommandToggleStartRadio
import com.gumlaybeg.nimbletune.constants.PauseListenHistoryKey
import com.gumlaybeg.nimbletune.constants.PauseRemoteListenHistoryKey
import com.gumlaybeg.nimbletune.constants.PersistentQueueKey
import com.gumlaybeg.nimbletune.constants.PlayerVolumeKey
import com.gumlaybeg.nimbletune.constants.RepeatModeKey
import com.gumlaybeg.nimbletune.constants.ShowLyricsKey
import com.gumlaybeg.nimbletune.constants.SkipOnErrorKey
import com.gumlaybeg.nimbletune.constants.SkipSilenceKey
import com.gumlaybeg.nimbletune.constants.StopMusicOnTaskClearKey
import com.gumlaybeg.nimbletune.constants.minPlaybackDurKey
import com.gumlaybeg.nimbletune.db.MusicDatabase
import com.gumlaybeg.nimbletune.db.entities.Event
import com.gumlaybeg.nimbletune.db.entities.FormatEntity
import com.gumlaybeg.nimbletune.db.entities.RelatedSongMap
import com.gumlaybeg.nimbletune.di.DownloadCache
import com.gumlaybeg.nimbletune.extensions.SilentHandler
import com.gumlaybeg.nimbletune.extensions.collect
import com.gumlaybeg.nimbletune.extensions.collectLatest
import com.gumlaybeg.nimbletune.extensions.currentMetadata
import com.gumlaybeg.nimbletune.extensions.findNextMediaItemById
import com.gumlaybeg.nimbletune.extensions.isVideoItem
import com.gumlaybeg.nimbletune.extensions.metadata
import com.gumlaybeg.nimbletune.extensions.setOffloadEnabled
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.lyrics.LyricsHelper
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.PlayerConnection.Companion.queueBoard
import com.gumlaybeg.nimbletune.playback.queues.ListQueue
import com.gumlaybeg.nimbletune.playback.queues.Queue
import com.gumlaybeg.nimbletune.playback.queues.YouTubeQueue
import com.gumlaybeg.nimbletune.utils.CoilBitmapLoader
import com.gumlaybeg.nimbletune.utils.CrashRecorder
import com.gumlaybeg.nimbletune.utils.DebugLogManager
import com.gumlaybeg.nimbletune.utils.NetworkConnectivityObserver
import com.gumlaybeg.nimbletune.utils.TubeXPlayer
import com.gumlaybeg.nimbletune.utils.YTPlayerUtils
import com.gumlaybeg.nimbletune.utils.dataStore
import com.gumlaybeg.nimbletune.utils.enumPreference
import com.gumlaybeg.nimbletune.utils.get
import com.gumlaybeg.nimbletune.utils.reportException
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

const val MAX_CONSECUTIVE_ERR = 3

data class PlaybackClientInfo(
    val clientName: String? = null,
    val clientVersion: String? = null,
    val friendlyName: String? = null,
    val isLocal: Boolean = false,
    val isCached: Boolean = false,
    val requestedClientName: String? = null,
    val fallbackReason: String? = null,
    val videoQualityLabel: String? = null,
)

data class CrossfadeTransitionState(
    val isActive: Boolean = false,
    val progress: Float = 0f,
    val outgoingMetadata: MediaMetadata? = null,
    val incomingMetadata: MediaMetadata? = null,
    val autoMixActive: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@AndroidEntryPoint
class MusicService : MediaLibraryService(),
    Player.Listener,
    PlaybackStatsListener.Callback {
    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var downloadUtil: DownloadUtil

    @Inject
    lateinit var lyricsHelper: LyricsHelper

    @Inject
    lateinit var mediaLibrarySessionCallback: MediaLibrarySessionCallback

    private val scope = CoroutineScope(Dispatchers.Main) + Job()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val binder = MusicBinder()

    private lateinit var connectivityManager: ConnectivityManager

    lateinit var connectivityObserver: NetworkConnectivityObserver
    val waitingForNetworkConnection = MutableStateFlow(false)
    private val isNetworkConnected = MutableStateFlow(true)

    private val audioQuality by enumPreference(this, AudioQualityKey, AudioQuality.AUTO)

    var queueTitle: String? = null
    var queuePlaylistId: String? = null
    private var lastMediaItemIndex = -1

    val currentMediaMetadata = MutableStateFlow<MediaMetadata?>(null)
    val playbackClients = MutableStateFlow<Map<String, PlaybackClientInfo>>(emptyMap())
    val videoSize = MutableStateFlow(VideoSize.UNKNOWN)
    val hasRenderedFirstVideoFrame = MutableStateFlow(false)
    val trackTitleArtistCache = java.util.concurrent.ConcurrentHashMap<String, Pair<String, String>>()

    private val currentSong = currentMediaMetadata.flatMapLatest { mediaMetadata ->
        database.song(mediaMetadata?.id)
    }.stateIn(scope, SharingStarted.Lazily, null)

    private val currentFormat = currentMediaMetadata.flatMapLatest { mediaMetadata ->
        database.format(mediaMetadata?.id)
    }

    private val normalizeFactor = MutableStateFlow(1f)
    val playerVolume = MutableStateFlow(dataStore.get(PlayerVolumeKey, 1f).coerceIn(0f, 1f))

    lateinit var sleepTimer: SleepTimer
    lateinit var equalizerManager: EqualizerManager

    @Inject
    @DownloadCache
    lateinit var downloadCache: SimpleCache

    lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaLibrarySession
    private lateinit var notificationManager: NotificationManagerCompat
    private lateinit var playerNotificationManager: PlayerNotificationManager

    private var isAudioEffectSessionOpened = false

    var consecutivePlaybackErr = 0
    private var lastTransitionMediaId: String? = null
    private var renderedVideoMediaId: String? = null
    private data class CachedStream(
        val url: String,
        val expiresAtMs: Long,
        val headers: Map<String, String> = emptyMap(),
    )

    private data class CachedVideoStream(
        val url: String,
        val expiresAtMs: Long,
        val headers: Map<String, String> = emptyMap(),
        val mimeType: String = "video/mp4",
        val itag: Int = 0,
    )

    private fun androidx.media3.datasource.DataSpec.withHeaders(
        url: String,
        headers: Map<String, String>,
    ): androidx.media3.datasource.DataSpec {
        val combined = if (headers.isNotEmpty()) httpRequestHeaders + headers else httpRequestHeaders
        return buildUpon()
            .setUri(url.toUri())
            .setHttpRequestHeaders(combined)
            .build()
    }

    private val songUrlCache = ConcurrentHashMap<String, CachedStream>()
    private val videoUrlCache = ConcurrentHashMap<String, CachedVideoStream>()
    private val failedVideoTrackIds = ConcurrentHashMap.newKeySet<String>()
    private val audioFirstVideoReadyIds = ConcurrentHashMap.newKeySet<String>()
    private val audioFirstAttachedVideoIds = ConcurrentHashMap.newKeySet<String>()

    private var gaplessPlaybackEnabled = true
    private var crossfadeMs = 0
    private var autoMixEnabled = false
    private var effectiveVolume = 1f
    private var prefetchJob: Job? = null
    private var prefetchedMediaId: String? = null
    private var videoUpgradeJob: Job? = null
    private var videoUpgradeMediaId: String? = null
    private var autoMixAnalysisJob: Job? = null
    private var autoMixRestoreJob: Job? = null
    private var crossfadeMonitorJob: Job? = null
    private var activeCrossfadeJob: Job? = null
    private var isCrossfading = false
    @Volatile
    var isCrossfadeHandoffInProgress = false
        private set
    private var crossfadeTargetIndex = C.INDEX_UNSET
    private var crossfadeInitiatedForIndex = -1
    private var crossfadeRetryIndex = -1
    private var crossfadeRetryCount = 0
    private var crossfadeNextRetryAtMs = 0L
    @Volatile
    private var crossfadeAuxError: PlaybackException? = null
    private var crossfadePlayer: ExoPlayer? = null
    val crossfadeState = MutableStateFlow(CrossfadeTransitionState())
    val autoMixState: StateFlow<AutoMixUiState> = AutoMixEngine.uiState

    @Volatile
    private var isApplyingAutoMixParams = false
    @Volatile
    private var autoMixUserBaseParams: PlaybackParameters? = null
    @Volatile
    private var lastAppliedParamsModified: Boolean? = null

    private fun isPlaybackParamsModified(params: PlaybackParameters): Boolean =
        kotlin.math.abs(params.speed - 1f) > 0.005f || kotlin.math.abs(params.pitch - 1f) > 0.005f

    private fun safePlaybackParams(speed: Float, pitch: Float): PlaybackParameters {
        val safeSpeed = if (speed.isFinite()) speed.coerceIn(0.25f, 2.0f) else 1f
        val safePitch = if (pitch.isFinite()) pitch.coerceIn(0.5f, 2.0f) else 1f
        return PlaybackParameters(safeSpeed, safePitch)
    }

    private fun updateAudioOffload() {
        if (!::player.isInitialized || player.isReleased) return
        val isVideo = currentMediaMetadata.value?.isVideo == true || player.currentMediaItem?.isVideoItem == true
        val wantOffload = dataStore.get(AudioOffload, false)
        val paramsModified = isPlaybackParamsModified(player.playbackParameters)
        player.setOffloadEnabled(wantOffload && !isVideo && crossfadeMs <= 0 && !autoMixEnabled && !paramsModified)
    }

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        if (!isApplyingAutoMixParams && autoMixRestoreJob?.isActive == true) {
            autoMixRestoreJob?.cancel()
            autoMixRestoreJob = null
            autoMixUserBaseParams = null
        }
        val paramsModified = isPlaybackParamsModified(playbackParameters)
        // Avoid toggling SkipSilence/AudioOffload mid-ramp or while dragging pitch/tempo sliders,
        // because reconfiguring the AudioSink pipeline causes audible stalls and dropouts.
        if (lastParamsModifiedStateChanged(paramsModified) && !isCrossfadeHandoffInProgress && !isApplyingAutoMixParams) {
            val isVideo = currentMediaMetadata.value?.isVideo == true || player.currentMediaItem?.isVideoItem == true
            mainHandler.post {
                if (!player.isReleased && !isCrossfadeHandoffInProgress && !isApplyingAutoMixParams) {
                    val stillModified = isPlaybackParamsModified(player.playbackParameters)
                    val wantSkip = !isVideo && !stillModified && dataStore.get(SkipSilenceKey, false)
                    if (player.skipSilenceEnabled != wantSkip) {
                        player.skipSilenceEnabled = wantSkip
                    }
                    updateAudioOffload()
                }
            }
        }
    }

    private fun lastParamsModifiedStateChanged(next: Boolean): Boolean {
        if (lastAppliedParamsModified == next) return false
        lastAppliedParamsModified = next
        return true
    }

    override fun onCreate() {
        super.onCreate()
        CrashRecorder.install(this)
        DebugLogManager.init(this)

        // network connectivity
        try {
            connectivityObserver.unregister()
        } catch (e: UninitializedPropertyAccessException) {
            // lol
        }
        connectivityObserver = NetworkConnectivityObserver(this)
        equalizerManager = EqualizerManager(this, scope)

        scope.launch {
            connectivityObserver.networkStatus.collect { isConnected ->
                isNetworkConnected.value = isConnected

                if (isConnected && waitingForNetworkConnection.value) {
                    waitingForNetworkConnection.value = false
                    player.prepare()
                    player.play()
                }
            }
        }

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(createMediaSourceFactory())
            .setRenderersFactory(createRenderersFactory())
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(30_000, 60_000, 1_500, 2_500)
                    .build()
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(), true
            )
            .setSeekBackIncrementMs(5000)
            .setSeekForwardIncrementMs(5000)
            .build()
            .apply {
                addListener(this@MusicService)

                setSeekParameters(SeekParameters.EXACT)
                setOffloadEnabled(
                    dataStore.get(AudioOffload, false) &&
                        currentMediaMetadata.value?.isVideo != true &&
                        crossfadeMs <= 0 &&
                        !autoMixEnabled
                )

                // skip on error
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        super.onPlayerError(error)

                        // wait for reconnection
                        val isConnectionError = (error.cause?.cause is PlaybackException)
                                && (error.cause?.cause as PlaybackException).errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                        if (!isNetworkConnected.value || isConnectionError) {
                            waitOnNetworkError()
                            return
                        }

                        var currentCause: Throwable? = error
                        var isHttp403 = false
                        var isCacheException = false
                        while (currentCause != null) {
                            if ((currentCause as? HttpDataSource.InvalidResponseCodeException)?.responseCode == 403 ||
                                currentCause.message?.contains("403") == true) {
                                isHttp403 = true
                            }
                            if (currentCause is Cache.CacheException ||
                                currentCause.message?.contains("cache", ignoreCase = true) == true ||
                                currentCause.message?.contains("corrupt", ignoreCase = true) == true) {
                                isCacheException = true
                            }
                            currentCause = currentCause.cause
                        }

                        val currentMediaItem = player.currentMediaItem
                        val mediaId = currentMediaItem?.mediaId
                        val hasCachedData = mediaId != null && try {
                            !downloadCache.getCachedSpans(mediaId).isNullOrEmpty()
                        } catch (_: Exception) {
                            false
                        }

                        val isCorruptionOrMalformedError = error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED
                                || error.errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED
                                || error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED
                                || error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED
                                || error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED
                                || error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE

                        val isCacheOrStreamError = isHttp403
                                || isCacheException
                                || isCorruptionOrMalformedError
                                || (hasCachedData && (error.errorCode == 2000 || error.errorCode == 2004))
                                || error.errorCode == 2004
                                || error.errorCode == 2000
                                || (currentMediaItem?.isVideoItem == true && (
                                    error.errorCode == PlaybackException.ERROR_CODE_REMOTE_ERROR ||
                                        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
                                ))

                        val isRecovering = isCacheOrStreamError && currentMediaItem != null && consecutivePlaybackErr < MAX_CONSECUTIVE_ERR
                        if (isRecovering) {
                            DebugLogManager.logWarn(
                                "MusicService",
                                "Recovering playback [${mediaId ?: "none"}] isVideo=${currentMediaItem?.isVideoItem} code=${error.errorCode} (${error.errorCodeName}): ${error.cause?.message ?: error.message}"
                            )
                        } else {
                            DebugLogManager.logError(
                                "MusicService",
                                "Playback error [${mediaId ?: "none"}] isVideo=${currentMediaItem?.isVideoItem} code=${error.errorCode} (${error.errorCodeName}): ${error.message}",
                                error
                            )
                        }

                        if (isCacheOrStreamError) {
                            if (mediaId != null) {
                                songUrlCache.remove(mediaId)
                                videoUrlCache.remove(mediaId)
                                audioFirstVideoReadyIds.remove(mediaId)
                                audioFirstAttachedVideoIds.remove(mediaId)
                                YTPlayerUtils.clearCachedVideoStream(mediaId)
                                // Purge corrupted or incomplete cache so it will be fetched cleanly from network
                                if (hasCachedData || isCacheException || isCorruptionOrMalformedError) {
                                    try {
                                        Log.w("MusicService", "[$mediaId] Purging corrupted or incomplete playback cache after error (${error.errorCode})")
                                        downloadCache.removeResource(mediaId)
                                        scope.launch(Dispatchers.IO) {
                                            database.updateDownloadStatus(mediaId, null)
                                        }
                                    } catch (e: Exception) {
                                        Log.e("MusicService", "[$mediaId] Failed to remove cache", e)
                                    }
                                }
                            }

                            // Retry with alternate video clients before falling back to audio-only
                            if (mediaId != null && currentMediaItem.isVideoItem && !failedVideoTrackIds.contains(mediaId)) {
                                val forceAudioFallback = consecutivePlaybackErr >= MAX_CONSECUTIVE_ERR ||
                                    error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                                    error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED
                                if (forceAudioFallback) {
                                    failedVideoTrackIds.add(mediaId)
                                    audioFirstVideoReadyIds.remove(mediaId)
                                    audioFirstAttachedVideoIds.remove(mediaId)
                                    if (renderedVideoMediaId == mediaId) {
                                        renderedVideoMediaId = null
                                    }
                                    consecutivePlaybackErr = 0
                                    DebugLogManager.logWarn("MusicService", "[$mediaId] Video stream failed, falling back to audio-only")
                                    val audioOnlyMeta = (currentMediaItem.metadata ?: currentMediaMetadata.value)?.copy(isVideo = false)
                                    val audioOnlyItem = audioOnlyMeta?.toMediaItem() ?: currentMediaItem
                                    hasRenderedFirstVideoFrame.value = false
                                    this@MusicService.videoSize.value = VideoSize.UNKNOWN
                                    if (audioOnlyMeta != null) {
                                        currentMediaMetadata.value = audioOnlyMeta
                                    }
                                    playbackClients.update { map ->
                                        val prev = map[mediaId] ?: PlaybackClientInfo()
                                        map + (mediaId to prev.copy(videoQualityLabel = "Audio fallback"))
                                    }
                                    val retryIndex = player.currentMediaItemIndex
                                    val currentPosition = player.currentPosition.coerceAtLeast(0L)
                                    val wasPlaying = player.playWhenReady || player.isPlaying
                                    mainHandler.post {
                                        if (player.isReleased) return@post
                                        player.skipSilenceEnabled = dataStore.get(SkipSilenceKey, false)
                                        updateAudioOffload()
                                        if (retryIndex in 0 until player.mediaItemCount) {
                                            player.replaceMediaItem(retryIndex, audioOnlyItem)
                                            player.seekTo(retryIndex, currentPosition)
                                            player.prepare()
                                            if (wasPlaying) {
                                                player.play()
                                            }
                                        }
                                    }
                                    return
                                } else {
                                    YTPlayerUtils.markLastVideoClientFailed(mediaId)
                                }
                            } else if (mediaId != null && !currentMediaItem.isVideoItem) {
                                YTPlayerUtils.markLastAudioClientFailed(mediaId)
                                scope.launch(Dispatchers.IO) {
                                    TubeXPlayer.refreshAfterStreamRejection()
                                }
                            }

                            if (currentMediaItem != null && consecutivePlaybackErr < MAX_CONSECUTIVE_ERR) {
                                consecutivePlaybackErr++

                                val message = if (hasCachedData || isCacheException || isCorruptionOrMalformedError) {
                                    "Cache corrupted/incomplete, re-fetching... ($consecutivePlaybackErr/$MAX_CONSECUTIVE_ERR)"
                                } else {
                                    "Stream error, refreshing... ($consecutivePlaybackErr/$MAX_CONSECUTIVE_ERR)"
                                }

                                Toast.makeText(
                                    this@MusicService,
                                    message,
                                    Toast.LENGTH_SHORT
                                ).show()

                                val retryIndex = player.currentMediaItemIndex
                                val currentPosition = player.currentPosition.coerceAtLeast(0L)
                                val wasPlaying = player.playWhenReady || player.isPlaying

                                mainHandler.post {
                                    if (player.isReleased) return@post
                                    if (retryIndex in 0 until player.mediaItemCount) {
                                        player.replaceMediaItem(retryIndex, currentMediaItem)
                                        player.seekTo(retryIndex, currentPosition)
                                        player.prepare()
                                        if (wasPlaying) {
                                            player.play()
                                        }
                                    } else if (dataStore.get(SkipOnErrorKey, true)) {
                                        skipOnError()
                                    } else {
                                        stopOnError()
                                    }
                                }
                                return
                            } else {
                                consecutivePlaybackErr = 0
                                mainHandler.post {
                                    if (player.isReleased) return@post
                                    if (dataStore.get(SkipOnErrorKey, true)) {
                                        skipOnError()
                                    } else {
                                        stopOnError()
                                    }
                                }
                                return
                            }
                        }

                        when (error.errorCode) {
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED -> {
                                waitOnNetworkError()
                                return
                            }
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> {
                                Toast.makeText(
                                    this@MusicService,
                                    "Connection timeout. Please check your internet connection.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            else -> {
                                mainHandler.post {
                                    if (player.isReleased) return@post
                                    if (dataStore.get(SkipOnErrorKey, true)) {
                                        skipOnError()
                                    } else {
                                        stopOnError()
                                    }
                                }

                                Toast.makeText(
                                    this@MusicService,
                                    "Error: ${error.message ?: "Playback failed"} (${error.errorCode})",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        super.onPlaybackStateChanged(playbackState)
                        if (playbackState == Player.STATE_READY) {
                            consecutivePlaybackErr = 0
                            val item = player.currentMediaItem
                            if (item?.isVideoItem == true) {
                                DebugLogManager.logInfo("MusicService", "[${item.mediaId}] Audio/Video player ready (videoAttached=${audioFirstAttachedVideoIds.contains(item.mediaId)})")
                                scheduleAudioFirstVideoUpgrade()
                            }
                            schedulePrefetchNextTrack()
                            scheduleAutoMixAnalysis()
                            updateCrossfadeMonitor()
                        } else if ((playbackState == Player.STATE_ENDED || playbackState == STATE_IDLE) &&
                            !isCrossfadeHandoffInProgress
                        ) {
                            cancelCrossfade()
                        }
                    }

                    override fun onPositionDiscontinuity(
                        oldPosition: Player.PositionInfo,
                        newPosition: Player.PositionInfo,
                        reason: Int
                    ) {
                        super.onPositionDiscontinuity(oldPosition, newPosition, reason)
                        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                            val matchesHandoffTarget =
                                crossfadeTargetIndex != C.INDEX_UNSET &&
                                    newPosition.mediaItemIndex == crossfadeTargetIndex
                            if (!matchesHandoffTarget) {
                                cancelCrossfade()
                                crossfadeInitiatedForIndex = -1
                                crossfadeRetryIndex = -1
                                crossfadeRetryCount = 0
                                crossfadeNextRetryAtMs = 0L
                            }
                        }
                    }

                    override fun onVideoSizeChanged(videoSize: VideoSize) {
                        this@MusicService.videoSize.value = videoSize
                    }

                    override fun onRenderedFirstFrame() {
                        renderedVideoMediaId = player.currentMediaItem?.mediaId
                        hasRenderedFirstVideoFrame.value = true
                        val size = this@MusicService.videoSize.value
                        player.currentMediaItem?.mediaId?.let { id ->
                            DebugLogManager.logInfo("MusicService", "[$id] First video frame rendered (${size.width}x${size.height})")
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        super.onMediaItemTransition(mediaItem, reason)
                        val isCrossfadeHandoff = (isCrossfadeHandoffInProgress || crossfadeTargetIndex != C.INDEX_UNSET) &&
                            crossfadeTargetIndex != C.INDEX_UNSET &&
                            player.currentMediaItemIndex == crossfadeTargetIndex &&
                            (reason == MEDIA_ITEM_TRANSITION_REASON_SEEK ||
                                reason == MEDIA_ITEM_TRANSITION_REASON_AUTO)
                        if (!isCrossfadeHandoff) {
                            cancelCrossfade()
                            crossfadeInitiatedForIndex = -1
                            crossfadeRetryIndex = -1
                            crossfadeRetryCount = 0
                            crossfadeNextRetryAtMs = 0L
                        } else if (!isCrossfadeHandoffInProgress) {
                            crossfadeTargetIndex = C.INDEX_UNSET
                        }
                        val newMediaId = mediaItem?.mediaId
                        if (newMediaId != null && mediaItem != null) {
                            val title = mediaItem.mediaMetadata.title?.toString()
                            val artist = mediaItem.mediaMetadata.artist?.toString()
                            if (!title.isNullOrBlank()) {
                                trackTitleArtistCache[newMediaId] = (title to artist.orEmpty())
                            }
                        }
                        val isVideoItem = mediaItem?.isVideoItem == true
                        val keepRenderedVideoState =
                            isVideoItem &&
                                newMediaId != null &&
                                newMediaId == renderedVideoMediaId &&
                                (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED ||
                                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
                        if (newMediaId != lastTransitionMediaId || reason != Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
                            consecutivePlaybackErr = 0
                        }
                        lastTransitionMediaId = newMediaId
                        if (!keepRenderedVideoState) {
                            if (newMediaId != renderedVideoMediaId || !isVideoItem) {
                                renderedVideoMediaId = null
                            }
                            hasRenderedFirstVideoFrame.value = false
                            this@MusicService.videoSize.value = VideoSize.UNKNOWN
                        }
                        player.setSeekParameters(if (isVideoItem) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT)
                        player.skipSilenceEnabled = !isVideoItem && dataStore.get(SkipSilenceKey, false)
                        updateAudioOffload()
                        if (isVideoItem && player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_VIDEO)) {
                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                                .build()
                        }

                        // Auto load more songs
                        val q = queueBoard.getCurrentQueue()
                        val songId = q?.playlistId
                        if (dataStore.get(AutoLoadMoreKey, true) &&
                            reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
                            player.mediaItemCount - player.currentMediaItemIndex <= 5 &&
                            songId != null // aka "hasNext"
                        ) {
                            scope.launch(SilentHandler) {
                                val mediaItems = YouTubeQueue(WatchEndpoint(songId)).nextPage()
                                if (!player.isReleased && player.playbackState != STATE_IDLE) {
                                    queueBoard.enqueueEnd(mediaItems.drop(1), this@MusicService, isRadio = true)
                                }
                            }
                        }

                        // Loop back to beginning of queue when shuffle AND repeat all
                        val shouldReshuffle = player.currentMediaItemIndex == 0 &&
                            lastMediaItemIndex == player.mediaItemCount - 1 &&
                            (reason == MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == MEDIA_ITEM_TRANSITION_REASON_SEEK) &&
                            isShuffleEnabled.value && player.repeatMode == REPEAT_MODE_ALL

                        if (shouldReshuffle) {
                            mainHandler.post {
                                if (!player.isReleased) {
                                    queueBoard.shuffleCurrent(this@MusicService, false) // reshuffle queue
                                    queueBoard.setCurrQueue(this@MusicService)
                                    updateNotification()
                                }
                            }
                        }
                        lastMediaItemIndex = player.currentMediaItemIndex

                        updateNotification() // also updates when queue changes

                        queueBoard.setCurrQueuePosIndex(player.currentMediaItemIndex)
                        queueTitle = q?.title

                        schedulePrefetchNextTrack()
                        scheduleAutoMixAnalysis()
                        scheduleAudioFirstVideoUpgrade()
                        updateCrossfadeMonitor()
                    }
                })
                sleepTimer = SleepTimer(scope, this)
                addListener(sleepTimer)
                addAnalyticsListener(PlaybackStatsListener(false, this@MusicService))
            }
        equalizerManager.attachToAudioSession(player.audioSessionId)

        mediaLibrarySessionCallback.apply {
            toggleLike = ::toggleLike
            toggleStartRadio = ::toggleStartRadio
            toggleLibrary = ::toggleLibrary
        }

        mediaSession = MediaLibrarySession.Builder(this, player, mediaLibrarySessionCallback)
            .setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setBitmapLoader(CoilBitmapLoader(this, scope))
            .build()

        player.repeatMode = dataStore.get(RepeatModeKey, REPEAT_MODE_OFF)

        // Keep a connected controller so that notification works
        val sessionToken = SessionToken(this, ComponentName(this, MusicService::class.java))
        val controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture.addListener({ controllerFuture.get() }, MoreExecutors.directExecutor())

        connectivityManager = getSystemService()!!

        combine(playerVolume, normalizeFactor) { playerVolume, normalizeFactor ->
            playerVolume * normalizeFactor
        }.collectLatest(scope) {
            effectiveVolume = it
            if (!isCrossfading) {
                player.volume = it
            }
        }

        playerVolume.debounce(1000).collect(scope) { volume ->
            dataStore.edit { settings ->
                settings[PlayerVolumeKey] = volume
            }
        }

        currentSong.collect(scope) {
            updateNotification()
        }

        combine(
            currentMediaMetadata.distinctUntilChangedBy { it?.id },
            dataStore.data.map { it[ShowLyricsKey] ?: false }.distinctUntilChanged()
        ) { mediaMetadata, showLyrics ->
            mediaMetadata to showLyrics
        }

        combine(
            dataStore.data.map { it[SkipSilenceKey] ?: false }.distinctUntilChanged(),
            currentMediaMetadata.map { it?.isVideo == true }.distinctUntilChanged()
        ) { skipSilence, isVideo ->
            skipSilence && !isVideo
        }.collectLatest(scope) { enabled ->
            player.skipSilenceEnabled = enabled
        }

        val crossfadeMsFlow = combine(
            dataStore.data.map { it[CrossfadeDurationMsKey] },
            dataStore.data.map { it[CrossfadeDurationKey] ?: 0 },
        ) { ms, seconds ->
            (ms ?: (seconds * 1000)).coerceIn(0, 12_000)
        }.distinctUntilChanged()

        val autoMixFlow = dataStore.data
            .map { it[AutoMixKey] ?: false }
            .distinctUntilChanged()

        combine(
            dataStore.data.map { it[AudioOffload] ?: false }.distinctUntilChanged(),
            currentMediaMetadata.map { it?.isVideo == true }.distinctUntilChanged(),
            crossfadeMsFlow,
            autoMixFlow,
        ) { offload, isVideo, fadeMs, mixEnabled ->
            offload && !isVideo && fadeMs <= 0 && !mixEnabled
        }.collectLatest(scope) { enabled ->
            player.setOffloadEnabled(enabled)
        }

        dataStore.data
            .map { it[GaplessPlaybackKey] ?: true }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                gaplessPlaybackEnabled = enabled
                if (enabled) {
                    schedulePrefetchNextTrack()
                }
            }

        crossfadeMsFlow.collectLatest(scope) { durationMs ->
            crossfadeMs = durationMs
            crossfadeInitiatedForIndex = -1
            crossfadeRetryIndex = -1
            crossfadeRetryCount = 0
            crossfadeNextRetryAtMs = 0L
            AutoMixEngine.updateUiState { it.copy(crossfadeMs = durationMs) }
            updateAudioOffload()
            if (crossfadeMs <= 0) {
                cancelCrossfade()
                crossfadeMonitorJob?.cancel()
                crossfadeMonitorJob = null
            } else {
                schedulePrefetchNextTrack()
                scheduleAutoMixAnalysis()
                updateCrossfadeMonitor()
            }
        }

        autoMixFlow.collectLatest(scope) { enabled ->
            autoMixEnabled = enabled
            updateAudioOffload()
            AutoMixEngine.updateUiState {
                it.copy(
                    enabled = enabled,
                    crossfadeMs = crossfadeMs,
                    isTransitionActive = if (enabled) it.isTransitionActive else false,
                    activeAppliedPlan = if (enabled) it.activeAppliedPlan else null,
                    plannedTransition = if (enabled) it.plannedTransition else null,
                    detailMessage = if (enabled) it.detailMessage else null,
                )
            }
            if (enabled) {
                scheduleAutoMixAnalysis()
            } else {
                autoMixAnalysisJob?.cancel()
                autoMixAnalysisJob = null
                autoMixRestoreJob?.cancel()
                autoMixRestoreJob = null
            }
        }

        combine(
            currentFormat,
            dataStore.data
                .map { it[AudioNormalizationKey] ?: true }
                .distinctUntilChanged()
        ) { format, normalizeAudio ->
            format to normalizeAudio
        }.collectLatest(scope) { (format, normalizeAudio) ->
            normalizeFactor.value = if (normalizeAudio && format?.loudnessDb != null) {
                min(10f.pow(-format.loudnessDb.toFloat() / 20), 1f)
            } else {
                1f
            }
        }

        initQueue()
        CoroutineScope(Dispatchers.Main).launch {
            val queuePos = queueBoard.setCurrQueue(this@MusicService, false)
            if (queuePos != null && !player.isReleased && queuePos in 0 until player.mediaItemCount) {
                player.seekTo(queuePos, dataStore.get(LastPosKey, C.TIME_UNSET))
                dataStore.edit { settings ->
                    settings[LastPosKey] = C.TIME_UNSET
                }
            }
        }

        notificationManager = NotificationManagerCompat.from(this)
        notificationManager.createNotificationChannel(
            NotificationChannelCompat.Builder(
                CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH
            ).apply {
                setName(CHANNEL_NAME)
                setLightsEnabled(false)
                setShowBadge(false)
                setSound(null, null)
            }.build()
        )

        playerNotificationManager = PlayerNotificationManager.Builder(this, NOTIFICATION_ID, CHANNEL_ID)
            .setNotificationListener(object : PlayerNotificationManager.NotificationListener {
                override fun onNotificationPosted(notificationId: Int, notification: Notification, ongoing: Boolean) {
                    fun startFg() {
                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                startForeground(notificationId, notification, FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
                            } else {
                                startForeground(notificationId, notification)
                            }
                        } catch (e: Exception) {
                            Timber.tag("MusicService").e(e, "Failed to start foreground")
                        }
                    }

                    // FG keep alive
                    if (dataStore.get(KeepAliveKey, false)) {
                        startFg()
                    } else {
                        // mimic media3 default behaviour
                        if (player.isPlaying) {
                            startFg()
                        } else {
                            try {
                                stopForeground(STOP_FOREGROUND_DETACH)
                            } catch (e: Exception) {
                                Timber.tag("MusicService").e(e, "Failed to stop foreground")
                            }
                        }
                    }
                }

                override fun onNotificationCancelled(notificationId: Int, dismissedByUser: Boolean) {
                    try {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                    } catch (e: Exception) {
                        Timber.tag("MusicService").e(e, "Failed to stop foreground on notification cancel")
                    }
                    if (dismissedByUser) {
                        stopSelf()
                    }
                }
            })
            .setMediaDescriptionAdapter(DefaultMediaDescriptionAdapter(mediaSession.sessionActivity))
            .build()

        playerNotificationManager.setPlayer(player)
        playerNotificationManager.setSmallIcon(R.drawable.music_small)
        playerNotificationManager.setMediaSessionToken(mediaSession.platformToken)
    }

    fun waitOnNetworkError() {
        waitingForNetworkConnection.value = true
        Toast.makeText(this@MusicService, getString(R.string.wait_to_reconnect), Toast.LENGTH_LONG).show()
    }

    fun skipOnError() {
        if (player.isReleased) return
        consecutivePlaybackErr++
        val nextWindowIndex = player.nextMediaItemIndex

        if (consecutivePlaybackErr <= MAX_CONSECUTIVE_ERR &&
            nextWindowIndex != C.INDEX_UNSET &&
            nextWindowIndex in 0 until player.mediaItemCount
        ) {
            player.seekTo(nextWindowIndex, C.TIME_UNSET)
            player.prepare()
            player.play()

            Toast.makeText(this@MusicService, getString(R.string.err_play_next_on_error), Toast.LENGTH_SHORT).show()
            return
        }

        player.pause()
        Toast.makeText(this@MusicService, getString(R.string.err_stop_on_too_many_errors), Toast.LENGTH_LONG).show()
        consecutivePlaybackErr = 0
    }

    fun stopOnError() {
        if (player.isReleased) return
        player.pause()
        Toast.makeText(this@MusicService, getString(R.string.err_stop_on_error), Toast.LENGTH_LONG).show()
    }

    fun initQueue() {
        if (dataStore.get(PersistentQueueKey, true)) {
            queueBoard = QueueBoard(database.readQueue().toMutableList())
            queueBoard.getCurrentQueue()?.let {
                isShuffleEnabled.value = it.shuffled
                queueBoard.initialized = true
            }
        } else {
            queueBoard = QueueBoard()
        }
    }

    fun deInitQueue() {
        queueBoard.shutdown()
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
        queueBoard.initialized = false
    }

    fun updateNotification() {
        mediaSession.setCustomLayout(
            listOf(
                CommandButton.Builder()
                    .setDisplayName(getString(if (queueBoard.getCurrentQueue()?.shuffled == true) R.string.action_shuffle_off else R.string.action_shuffle_on))
                    .setIconResId(if (queueBoard.getCurrentQueue()?.shuffled == true) R.drawable.shuffle_on else R.drawable.shuffle)
                    .setSessionCommand(CommandToggleShuffle)
                    .build(),
                CommandButton.Builder()
                    .setDisplayName(
                        getString(
                            when (player.repeatMode) {
                                REPEAT_MODE_OFF -> R.string.repeat_mode_off
                                REPEAT_MODE_ONE -> R.string.repeat_mode_one
                                REPEAT_MODE_ALL -> R.string.repeat_mode_all
                                else -> throw IllegalStateException()
                            }
                        )
                    )
                    .setIconResId(
                        when (player.repeatMode) {
                            REPEAT_MODE_OFF -> R.drawable.repeat
                            REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                            REPEAT_MODE_ALL -> R.drawable.repeat_on
                            else -> throw IllegalStateException()
                        }
                    )
                    .setSessionCommand(CommandToggleRepeatMode)
                    .build(),
                CommandButton.Builder()
                    .setDisplayName(getString(if (currentSong.value?.song?.liked == true) R.string.action_remove_like else R.string.action_like))
                    .setIconResId(if (currentSong.value?.song?.liked == true) R.drawable.favorite else R.drawable.favorite_border)
                    .setSessionCommand(CommandToggleLike)
                    .setEnabled(currentSong.value != null)
                    .build(),
                CommandButton.Builder()
                    .setDisplayName(getString(R.string.start_radio))
                    .setIconResId(R.drawable.radio)
                    .setSessionCommand(CommandToggleStartRadio)
                    .setEnabled(currentSong.value != null)
                    .build()
            )
        )
    }

    private suspend fun recoverSong(mediaId: String, playbackData: YTPlayerUtils.PlaybackData? = null) {
        val song = database.song(mediaId).first()
        val mediaMetadata = withContext(Dispatchers.Main) {
            player.findNextMediaItemById(mediaId)?.metadata
        } ?: return
        val duration = song?.song?.duration?.takeIf { it != -1 }
            ?: mediaMetadata.duration.takeIf { it != -1 }
            ?: (playbackData?.videoDetails ?: YTPlayerUtils.playerResponseForMetadata(mediaId)
                .getOrNull()?.videoDetails)?.lengthSeconds?.toInt()
            ?: -1
        database.query {
            if (song == null) {
                insert(mediaMetadata.copy(duration = duration))
            } else {
                val updatedDuration = if (song.song.duration == -1 && duration != -1) duration else song.song.duration
                val updatedIsVideo = song.song.isVideo || mediaMetadata.isVideo
                if (updatedDuration != song.song.duration || updatedIsVideo != song.song.isVideo) {
                    update(song.song.copy(duration = updatedDuration, isVideo = updatedIsVideo))
                }
            }
        }
        if (!database.hasRelatedSongs(mediaId)) {
            val relatedEndpoint = YouTube.next(WatchEndpoint(videoId = mediaId)).getOrNull()?.relatedEndpoint ?: return
            val relatedPage = YouTube.related(relatedEndpoint).getOrNull() ?: return
            database.query {
                relatedPage.songs
                    .map(SongItem::toMediaMetadata)
                    .onEach(::insert)
                    .map {
                        RelatedSongMap(
                            songId = mediaId,
                            relatedSongId = it.id
                        )
                    }
                    .forEach(::insert)
            }
        }
    }

    fun playQueue(
        queue: Queue,
        playWhenReady: Boolean = true,
        replace: Boolean = false,
        isRadio: Boolean = false,
        title: String? = null
    ) {
        if (!queueBoard.initialized) {
            initQueue()
            queueBoard.initialized = true
        }
        failedVideoTrackIds.clear()
        audioFirstVideoReadyIds.clear()
        audioFirstAttachedVideoIds.clear()
        videoUpgradeJob?.cancel()
        videoUpgradeJob = null
        videoUpgradeMediaId = null
        YTPlayerUtils.clearClientFailures()
        queueTitle = title
        queuePlaylistId = queue.playlistId

        val preloadItem = queue.preloadItem?.takeUnless { it.id.startsWith("ytp_") }
        if (preloadItem != null && !queue.startShuffled) {
            CoroutineScope(Dispatchers.Main).launch {
                trackTitleArtistCache[preloadItem.id] = (preloadItem.title to preloadItem.artists.joinToString { it.name })
                queueBoard.addQueue(
                    queueTitle ?: preloadItem.title,
                    listOf(preloadItem),
                    player = this@MusicService,
                    shuffled = false,
                    startIndex = 0,
                    replace = replace,
                    isRadio = isRadio
                )
                queueBoard.setCurrQueue(this@MusicService)
                player.prepare()
                player.playWhenReady = playWhenReady

                val initialStatus = runCatching {
                    withContext(Dispatchers.IO) { queue.getInitialStatus() }
                }.getOrNull() ?: return@launch
                if (player.isReleased || player.currentMediaItem?.mediaId != preloadItem.id) return@launch
                if (queueTitle == null && initialStatus.title != null) {
                    queueTitle = initialStatus.title
                }
                val upcomingItems = initialStatus.items
                    .drop(1)
                    .filterNot { it.id.startsWith("ytp_") || it.id == preloadItem.id }
                if (upcomingItems.isNotEmpty()) {
                    upcomingItems.forEach { meta ->
                        trackTitleArtistCache[meta.id] = (meta.title to meta.artists.joinToString { it.name })
                    }
                    queueBoard.enqueueEnd(upcomingItems, this@MusicService, isRadio = isRadio)
                }
            }
            return
        }

        CoroutineScope(Dispatchers.Main).launch {
            val initialStatus = withContext(Dispatchers.IO) { queue.getInitialStatus() }
            if (queueTitle == null && initialStatus.title != null) {
                queueTitle = initialStatus.title
            }
            val items = ArrayList<MediaMetadata>()
            val queuePreload = queue.preloadItem

            if (initialStatus.items.isEmpty()) return@launch
            if (queuePreload != null) {
                items.add(queuePreload)
                items.addAll(initialStatus.items.subList(1, initialStatus.items.size))
            } else {
                items.addAll(initialStatus.items)
            }
            val targetId = items.getOrNull(initialStatus.mediaItemIndex)?.id
            val playableItems = items.filterNot { it.id.startsWith("ytp_") }
            if (playableItems.isEmpty()) return@launch
            val adjustedStartIndex = targetId?.let { id ->
                playableItems.indexOfFirst { it.id == id }.takeIf { it >= 0 }
            } ?: 0

            playableItems.forEach { meta ->
                trackTitleArtistCache[meta.id] = (meta.title to meta.artists.joinToString { it.name })
            }
            queueBoard.addQueue(
                queueTitle ?: "Queue",
                playableItems,
                player = this@MusicService,
                shuffled = queue.startShuffled,
                startIndex = adjustedStartIndex,
                replace = replace,
                isRadio = isRadio
            )
            queueBoard.setCurrQueue(this@MusicService)

            player.prepare()
            player.playWhenReady = playWhenReady
        }
    }

    fun enqueueNext(items: List<MediaItem>) {
        val playable = items.filterNot { it.mediaId.startsWith("ytp_") }
        if (playable.isEmpty()) return
        if (!queueBoard.initialized) {
            CoroutineScope(Dispatchers.Main).launch {
                playQueue(
                    ListQueue(
                        title = playable.first().mediaMetadata.title.toString(),
                        items = playable.mapNotNull { it.metadata }
                    )
                )
            }
        } else {
            queueBoard.getCurrentQueue()?.let {
                queueBoard.addSongsToQueue(it, player.currentMediaItemIndex + 1, playable.mapNotNull { it.metadata }, this)
            }
        }
    }

    fun enqueueEnd(items: List<MediaItem>) {
        val playable = items.filterNot { it.mediaId.startsWith("ytp_") }
        if (playable.isEmpty()) return
        queueBoard.enqueueEnd(playable.mapNotNull { it.metadata }, this)
    }

    fun toggleLibrary() {
        database.query {
            currentSong.value?.let {
                update(it.song.toggleLibrary())
            }
        }
    }

    fun toggleLike() {
        database.query {
            currentSong.value?.let {
                val song = it.song.toggleLike()
                update(song)
                downloadUtil.autoDownloadIfLiked(song)
            }
        }
    }

    fun toggleStartRadio() {
        val mediaMetadata = player.currentMetadata ?: return
        playQueue(YouTubeQueue.radio(mediaMetadata), isRadio = true)
    }

    private fun openAudioEffectSession() {
        if (isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = true
        try {
            sendBroadcast(
                Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                    putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                    putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                }
            )
        } catch (e: Exception) {
            Timber.tag("MusicService").e(e, "Failed to open audio effect session")
        }
    }

    private fun closeAudioEffectSession() {
        if (!isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = false
        try {
            sendBroadcast(
                Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                    putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                }
            )
        } catch (e: Exception) {
            Timber.tag("MusicService").e(e, "Failed to close audio effect session")
        }
    }

    override fun onPlaybackStateChanged(@Player.State playbackState: Int) {
        if (playbackState == STATE_IDLE) {
            queuePlaylistId = null
            queueTitle = null
        }
    }

    private fun getOrCreateCrossfadePlayer(): ExoPlayer {
        crossfadePlayer?.let { if (!it.isReleased) return it }
        val built = ExoPlayer.Builder(this)
            .setMediaSourceFactory(createMediaSourceFactory())
            .setRenderersFactory(createRenderersFactory())
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(10_000, 30_000, 500, 1_500)
                    .build()
            )
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ false,
            )
            .build()
            .apply {
                setSeekParameters(SeekParameters.EXACT)
                setOffloadEnabled(false)
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        crossfadeAuxError = error
                        val failedId = currentMediaItem?.mediaId
                        if (!failedId.isNullOrBlank()) {
                            val isHttpStatus = error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                                error.message?.contains("403") == true ||
                                error.cause?.message?.contains("403") == true
                            if (isHttpStatus) {
                                songUrlCache.remove(failedId)
                                YTPlayerUtils.markLastAudioClientFailed(failedId)
                            }
                        }
                        DebugLogManager.logWarn(
                            "CrossfadeAux",
                            "Crossfade error [${failedId ?: "?"}] (${error.errorCodeName}): ${error.cause?.message ?: error.message}"
                        )
                    }
                })
            }
        crossfadePlayer = built
        return built
    }

    private fun cancelCrossfade() {
        val jobToCancel = activeCrossfadeJob
        activeCrossfadeJob = null
        jobToCancel?.cancel()
        val hadRestore = autoMixRestoreJob?.isActive == true
        autoMixRestoreJob?.cancel()
        autoMixRestoreJob = null
        val savedBase = autoMixUserBaseParams
        autoMixUserBaseParams = null
        isCrossfading = false
        isCrossfadeHandoffInProgress = false
        crossfadeTargetIndex = C.INDEX_UNSET
        crossfadeAuxError = null
        crossfadeState.value = CrossfadeTransitionState()
        AutoMixEngine.updateUiState {
            it.copy(
                isTransitionActive = false,
                activeAppliedPlan = null,
                livePhase = "Standby",
                liveProgress = 0f,
            )
        }
        crossfadePlayer?.let { aux ->
            if (!aux.isReleased) {
                aux.pause()
                aux.stop()
                aux.clearMediaItems()
            }
        }
        if (!player.isReleased) {
            player.volume = effectiveVolume
            if (hadRestore && savedBase != null) {
                isApplyingAutoMixParams = true
                try {
                    player.playbackParameters = safePlaybackParams(savedBase.speed, savedBase.pitch)
                } finally {
                    isApplyingAutoMixParams = false
                }
            }
        }
    }

    private fun scheduleAutoMixAnalysis() {
        if (player.isReleased) return
        if (!autoMixEnabled) {
            AutoMixEngine.updateUiState {
                it.copy(
                    enabled = false,
                    crossfadeMs = crossfadeMs,
                    plannedTransition = null,
                    isTransitionActive = false,
                    activeAppliedPlan = null,
                )
            }
            return
        }
        val currentItem = player.currentMediaItem ?: run {
            AutoMixEngine.updateUiState {
                it.copy(
                    enabled = true,
                    crossfadeMs = crossfadeMs,
                    currentTrackId = null,
                    currentTrackTitle = null,
                    currentAnalysis = null,
                    currentStage = AutoMixAnalysisStage.IDLE,
                    nextTrackId = null,
                    nextTrackTitle = null,
                    nextAnalysis = null,
                    nextStage = AutoMixAnalysisStage.IDLE,
                    plannedTransition = null,
                    detailMessage = "Play a track to analyze BPM & musical key",
                )
            }
            return
        }
        val nextIndex = player.nextMediaItemIndex
        val nextItem = if (nextIndex != C.INDEX_UNSET && nextIndex in 0 until player.mediaItemCount) {
            player.getMediaItemAt(nextIndex)
        } else null
        if (currentItem.isVideoItem) {
            AutoMixEngine.updateUiState {
                it.copy(
                    enabled = true,
                    crossfadeMs = crossfadeMs,
                    currentTrackId = currentItem.mediaId,
                    currentTrackTitle = currentItem.mediaMetadata.title?.toString(),
                    currentAnalysis = null,
                    currentStage = AutoMixAnalysisStage.UNAVAILABLE,
                    plannedTransition = null,
                    detailMessage = "Auto-Mix skips video tracks",
                )
            }
            return
        }

        val curMeta = currentItem.metadata
        val curId = currentItem.mediaId
        val curTitle = curMeta?.title?.takeIf { it.isNotBlank() }
            ?: currentItem.mediaMetadata.title?.toString()
            ?: trackTitleArtistCache[curId]?.first
        val curArtist = curMeta?.artists?.firstOrNull()?.name
            ?: currentItem.mediaMetadata.artist?.toString()
            ?: trackTitleArtistCache[curId]?.second
        val curDurationSec = curMeta?.duration?.takeIf { it > 0 }
        val curLocalPath = if (curMeta?.isLocal == true) curMeta.localPath else null
        val curStreamUrl = songUrlCache[curId]?.takeIf { it.expiresAtMs > System.currentTimeMillis() + 30_000L }?.url

        val validNext = nextItem?.takeIf { !it.isVideoItem }
        val nextId = validNext?.mediaId
        val nextMeta = validNext?.metadata
        val nextTitle = nextMeta?.title?.takeIf { it.isNotBlank() }
            ?: validNext?.mediaMetadata?.title?.toString()
            ?: nextId?.let { trackTitleArtistCache[it]?.first }
        val nextArtist = nextMeta?.artists?.firstOrNull()?.name
            ?: validNext?.mediaMetadata?.artist?.toString()
            ?: nextId?.let { trackTitleArtistCache[it]?.second }
        val nextDurationSec = nextMeta?.duration?.takeIf { it > 0 }
        val nextLocalPath = if (nextMeta?.isLocal == true) nextMeta.localPath else null
        val nextStreamUrl = nextId?.let { id ->
            songUrlCache[id]?.takeIf { it.expiresAtMs > System.currentTimeMillis() + 30_000L }?.url
        }

        val upcomingQueueMeta = buildList {
            fun addItem(item: MediaItem?) {
                if (item == null || item.isVideoItem) return
                val m = item.metadata
                val id = item.mediaId
                val title = m?.title?.takeIf { it.isNotBlank() }
                    ?: item.mediaMetadata.title?.toString()
                    ?: trackTitleArtistCache[id]?.first
                val artist = m?.artists?.firstOrNull()?.name
                    ?: item.mediaMetadata.artist?.toString()
                    ?: trackTitleArtistCache[id]?.second
                add(
                    QueueTrackMeta(
                        mediaId = id,
                        title = title,
                        artist = artist,
                        durationSec = m?.duration?.takeIf { it > 0 },
                    )
                )
            }
            addItem(currentItem)
            addItem(validNext)
            val totalCount = player.mediaItemCount
            val curIdx = player.currentMediaItemIndex
            if (totalCount > 0 && curIdx in 0 until totalCount) {
                for (offset in 1..12) {
                    val idx = curIdx + offset
                    if (idx < totalCount) {
                        addItem(player.getMediaItemAt(idx))
                    } else if (player.repeatMode == REPEAT_MODE_ALL) {
                        val wrapped = idx % totalCount
                        if (wrapped != curIdx) addItem(player.getMediaItemAt(wrapped))
                    }
                }
            }
        }.distinctBy { it.mediaId }

        val cachedCur = AutoMixEngine.getCached(curId)
        val cachedNext = nextId?.let { AutoMixEngine.getCached(it) }
        val initialPlan = if (cachedCur != null && nextId != null && cachedNext != null) {
            AutoMixEngine.computeTransitionPlan(curId, nextId)
        } else null

        AutoMixEngine.updateUiState {
            it.copy(
                enabled = true,
                crossfadeMs = crossfadeMs,
                currentTrackId = curId,
                currentTrackTitle = curTitle,
                currentAnalysis = cachedCur,
                currentStage = if (cachedCur != null) AutoMixAnalysisStage.READY else AutoMixAnalysisStage.ANALYZING,
                nextTrackId = nextId,
                nextTrackTitle = nextTitle,
                nextAnalysis = cachedNext,
                nextStage = when {
                    nextId == null -> AutoMixAnalysisStage.IDLE
                    cachedNext != null -> AutoMixAnalysisStage.READY
                    else -> AutoMixAnalysisStage.ANALYZING
                },
                plannedTransition = initialPlan,
                detailMessage = if (crossfadeMs <= 0) "Set Crossfade > 0s to blend tracks smoothly" else null,
            )
        }

        val onStreamRejected: (String) -> Unit = { rejectedId ->
            songUrlCache.remove(rejectedId)
            YTPlayerUtils.markLastAudioClientFailed(rejectedId)
        }

        autoMixAnalysisJob?.cancel()
        autoMixAnalysisJob = scope.launch(Dispatchers.IO) {
            if (upcomingQueueMeta.any { AutoMixEngine.getCached(it.mediaId) == null }) {
                AutoMixEngine.prefetchQueueMetadata(upcomingQueueMeta)
            }

            val curResult = cachedCur ?: AutoMixEngine.getCached(curId) ?: AutoMixEngine.analyzeIfNeeded(
                context = this@MusicService,
                mediaId = curId,
                title = curTitle,
                artist = curArtist,
                durationSec = curDurationSec,
                localPath = curLocalPath,
                streamUrl = curStreamUrl,
                downloadCache = downloadCache,
                onStreamUrlRejected = onStreamRejected,
            )
            AutoMixEngine.updateUiState { state ->
                if (state.currentTrackId != curId) state
                else state.copy(
                    currentAnalysis = curResult,
                    currentStage = if (curResult != null) AutoMixAnalysisStage.READY else AutoMixAnalysisStage.UNAVAILABLE,
                    detailMessage = when {
                        crossfadeMs <= 0 -> "Set Crossfade > 0s to blend tracks smoothly"
                        curResult == null -> AutoMixEngine.getLastFailureReason(curId)
                        else -> null
                    },
                )
            }

            val nextResult = if (nextId != null) {
                cachedNext ?: AutoMixEngine.getCached(nextId) ?: AutoMixEngine.analyzeIfNeeded(
                    context = this@MusicService,
                    mediaId = nextId,
                    title = nextTitle,
                    artist = nextArtist,
                    durationSec = nextDurationSec,
                    localPath = nextLocalPath,
                    streamUrl = nextStreamUrl,
                    downloadCache = downloadCache,
                    onStreamUrlRejected = onStreamRejected,
                )
            } else null

            val computedPlan = if (curResult != null && nextId != null && nextResult != null) {
                AutoMixEngine.computeTransitionPlan(curId, nextId)
            } else null

            AutoMixEngine.updateUiState { state ->
                if (state.currentTrackId != curId) state
                else state.copy(
                    nextAnalysis = nextResult,
                    nextStage = when {
                        nextId == null -> AutoMixAnalysisStage.IDLE
                        nextResult != null -> AutoMixAnalysisStage.READY
                        else -> AutoMixAnalysisStage.UNAVAILABLE
                    },
                    plannedTransition = computedPlan,
                    detailMessage = when {
                        crossfadeMs <= 0 -> "Set Crossfade > 0s to blend tracks smoothly"
                        nextId == null -> "Queue another song to compute beat & key match"
                        computedPlan != null -> computedPlan.formatCompactSummary()
                        curResult == null -> AutoMixEngine.getLastFailureReason(curId)
                        nextResult == null -> AutoMixEngine.getLastFailureReason(nextId)
                        else -> null
                    },
                )
            }
        }
    }

    private fun updateCrossfadeMonitor() {
        if (player.isReleased) return
        if (crossfadeMs <= 0 || !player.playWhenReady || player.playbackState != Player.STATE_READY) {
            crossfadeMonitorJob?.cancel()
            crossfadeMonitorJob = null
            return
        }
        if (crossfadeMonitorJob?.isActive == true) return
        crossfadeMonitorJob = scope.launch {
            while (isActive && !player.isReleased && crossfadeMs > 0 && player.playWhenReady) {
                if (!isCrossfading &&
                    activeCrossfadeJob?.isActive != true &&
                    player.playbackState == Player.STATE_READY &&
                    player.repeatMode != REPEAT_MODE_ONE
                ) {
                    val currentIndex = player.currentMediaItemIndex
                    val nextIndex = player.nextMediaItemIndex
                    val currentItem = player.currentMediaItem
                    if (
                        currentIndex != crossfadeInitiatedForIndex &&
                        nextIndex != C.INDEX_UNSET &&
                        nextIndex in 0 until player.mediaItemCount &&
                        currentItem != null &&
                        !currentItem.isVideoItem
                    ) {
                        val nextItem = player.getMediaItemAt(nextIndex)
                        val duration = player.duration
                        val position = player.currentPosition
                        if (!nextItem.isVideoItem &&
                            duration != C.TIME_UNSET &&
                            duration > 2_500L &&
                            position >= 0L
                        ) {
                            val fadeMs = crossfadeMs.toLong()
                                .coerceIn(100L, 12_000L)
                                .coerceAtMost((duration / 2L).coerceAtLeast(350L))
                            val remaining = duration - position
                            if (remaining <= maxOf(fadeMs + 15_000L, 18_000L)) {
                                schedulePrefetchNextTrack()
                            }
                            val preBufferWindow = maxOf(fadeMs + 9_000L, 10_000L).coerceAtMost((duration * 3L) / 4L)
                            val now = System.currentTimeMillis()
                            if (remaining in 350L..preBufferWindow && now >= crossfadeNextRetryAtMs) {
                                if (crossfadeRetryIndex != currentIndex) {
                                    crossfadeRetryIndex = currentIndex
                                    crossfadeRetryCount = 0
                                }
                                startCrossfadeTransition(currentIndex, nextIndex, nextItem, fadeMs)
                            }
                        }
                    }
                }
                delay(100L)
            }
        }
    }

    private fun startCrossfadeTransition(
        outgoingIndex: Int,
        nextIndex: Int,
        nextItem: MediaItem,
        fadeDurationMs: Long,
    ) {
        val previousJob = activeCrossfadeJob
        activeCrossfadeJob = null
        previousJob?.cancel()

        val launchedJob = scope.launch {
            val thisJob = coroutineContext[Job]
            var fadeActuallyStarted = false
            try {
                if (player.isReleased || !player.playWhenReady) return@launch

                val aux = getOrCreateCrossfadePlayer()
                crossfadeAuxError = null

                val baseParams = safePlaybackParams(
                    player.playbackParameters.speed,
                    player.playbackParameters.pitch,
                )
                val outgoingItem = player.currentMediaItem
                val outgoingMeta = outgoingItem?.metadata ?: currentMediaMetadata.value
                val incomingMeta = nextItem.metadata
                val autoMixPlan = if (autoMixEnabled && outgoingItem != null) {
                    AutoMixEngine.computeTransitionPlan(outgoingItem.mediaId, nextItem.mediaId)
                } else {
                    AutoMixPlan()
                }
                val entryParams = if (autoMixPlan.hasAdjustment) {
                    safePlaybackParams(
                        speed = (baseParams.speed * autoMixPlan.speedMultiplier).coerceIn(0.85f, 1.20f),
                        pitch = (baseParams.pitch * autoMixPlan.pitchMultiplier).coerceIn(0.80f, 1.25f),
                    )
                } else {
                    baseParams
                }

                // Pre-buffer incoming track silently on aux while outgoing track continues smoothly on main player.
                aux.playWhenReady = false
                aux.volume = 0f
                aux.playbackParameters = entryParams
                aux.setMediaItem(nextItem, 0L)
                aux.prepare()
                DebugLogManager.logInfo(
                    "Crossfade",
                    "Pre-buffering [${nextItem.mediaId}] for ${fadeDurationMs}ms fade (autoMix=${autoMixPlan.hasAdjustment})"
                )

                var bufferWaitMs = 0L
                while (isActive && !player.isReleased &&
                    aux.playbackState == Player.STATE_BUFFERING &&
                    crossfadeAuxError == null &&
                    bufferWaitMs < 7_500L
                ) {
                    val dur = player.duration
                    val remaining = dur - player.currentPosition
                    if (dur != C.TIME_UNSET && dur > 0L && remaining < 300L) {
                        return@launch
                    }
                    delay(20L)
                    bufferWaitMs += 20L
                }
                if (!isActive || player.isReleased || !player.playWhenReady ||
                    crossfadeAuxError != null || aux.playbackState != Player.STATE_READY
                ) {
                    if (crossfadeAuxError == null) {
                        DebugLogManager.logWarn(
                            "Crossfade",
                            "Aux not ready after ${bufferWaitMs}ms (state=${aux.playbackState}), retry=$crossfadeRetryCount"
                        )
                    }
                    return@launch
                }

                // Wait until we reach the exact configured fade window while aux stays pre-buffered at 0:00.
                while (isActive && !player.isReleased && player.playWhenReady && player.playbackState == Player.STATE_READY) {
                    val dur = player.duration
                    val pos = player.currentPosition
                    if (dur == C.TIME_UNSET || dur <= 0L) break
                    val remaining = dur - pos
                    if (remaining <= fadeDurationMs) break
                    delay(25L)
                }
                if (!isActive || player.isReleased || !player.playWhenReady) return@launch

                val remainingBeforeFade = if (player.duration != C.TIME_UNSET && player.duration > 0L) {
                    (player.duration - player.currentPosition - 480L).coerceAtLeast(180L)
                } else {
                    fadeDurationMs
                }
                val actualFadeMs = min(fadeDurationMs, remainingBeforeFade).coerceAtLeast(180L)

                // Start incoming track silently and confirm frames begin advancing before raising its gain.
                fadeActuallyStarted = true
                crossfadeInitiatedForIndex = outgoingIndex
                isCrossfading = true
                updateAudioOffload()
                crossfadeState.value = CrossfadeTransitionState(
                    isActive = true,
                    progress = 0f,
                    outgoingMetadata = outgoingMeta,
                    incomingMetadata = incomingMeta,
                    autoMixActive = autoMixPlan.hasAdjustment,
                )
                if (autoMixEnabled) {
                    autoMixUserBaseParams = baseParams
                    val appliedSummary = autoMixPlan.formatCompactSummary()
                    val entrySt = (12.0 * kotlin.math.ln(entryParams.pitch.toDouble().coerceAtLeast(0.01)) / kotlin.math.ln(2.0)).toFloat()
                    val entryBpm = autoMixPlan.targetBpm?.let { it * entryParams.speed } ?: autoMixPlan.sourceBpm
                    AutoMixEngine.updateUiState {
                        it.copy(
                            isTransitionActive = true,
                            activeAppliedPlan = autoMixPlan,
                            plannedTransition = autoMixPlan,
                            lastTransitionSummary = appliedSummary,
                            lastTransitionTimestampMs = System.currentTimeMillis(),
                            liveProgress = 0f,
                            livePhase = "Blend",
                            livePitchSemitones = entrySt,
                            liveSpeedMultiplier = entryParams.speed,
                            liveBpm = entryBpm,
                            detailMessage = appliedSummary,
                        )
                    }
                    AutoMixEngine.recordTransitionPoint(
                        AutoMixTransitionPoint(
                            progress = 0f,
                            bpm = entryBpm,
                            pitchSemitones = entrySt,
                            speedMultiplier = entryParams.speed,
                            phase = "Blend",
                        ),
                        reset = true,
                    )
                    DebugLogManager.logInfo("AutoMix", "Blending: $appliedSummary")
                }

                aux.volume = 0f
                aux.playWhenReady = true
                var startWait = 0L
                while (isActive && !player.isReleased && aux.playbackState == Player.STATE_READY &&
                    aux.currentPosition <= 0L && startWait < 120L
                ) {
                    delay(12L)
                    startWait += 12L
                }

                val entryStForGraph = (12.0 * kotlin.math.ln(entryParams.pitch.toDouble().coerceAtLeast(0.01)) / kotlin.math.ln(2.0)).toFloat()
                val baseStForGraph = (12.0 * kotlin.math.ln(baseParams.pitch.toDouble().coerceAtLeast(0.01)) / kotlin.math.ln(2.0)).toFloat()
                var lastGraphEmitMs = 0L
                val fadeStartTime = System.currentTimeMillis()
                while (isActive && !player.isReleased && isCrossfading) {
                    if (!player.playWhenReady) {
                        return@launch
                    }
                    val elapsed = System.currentTimeMillis() - fadeStartTime
                    val t = (elapsed.toFloat() / actualFadeMs.toFloat()).coerceIn(0f, 1f)
                    val angle = t * (PI / 2.0)
                    val outGain = cos(angle).toFloat()
                    val inGain = sin(angle).toFloat()

                    val targetVol = effectiveVolume
                    player.volume = (targetVol * outGain).coerceIn(0f, 1f)
                    aux.volume = (targetVol * inGain).coerceIn(0f, 1f)
                    crossfadeState.value = CrossfadeTransitionState(
                        isActive = true,
                        progress = t,
                        outgoingMetadata = outgoingMeta,
                        incomingMetadata = incomingMeta,
                        autoMixActive = autoMixPlan.hasAdjustment,
                    )

                    if (autoMixEnabled && (elapsed - lastGraphEmitMs >= 120L || t >= 1f)) {
                        lastGraphEmitMs = elapsed
                        val blendProgress = (t * 0.45f).coerceIn(0f, 0.45f)
                        val blendBpm = autoMixPlan.targetBpm?.let { it * entryParams.speed } ?: autoMixPlan.sourceBpm
                        AutoMixEngine.updateUiState {
                            it.copy(
                                liveProgress = blendProgress,
                                livePhase = "Blend",
                                livePitchSemitones = entryStForGraph,
                                liveSpeedMultiplier = entryParams.speed,
                                liveBpm = blendBpm,
                            )
                        }
                        AutoMixEngine.recordTransitionPoint(
                            AutoMixTransitionPoint(
                                progress = blendProgress,
                                bpm = blendBpm,
                                pitchSemitones = entryStForGraph,
                                speedMultiplier = entryParams.speed,
                                phase = "Blend",
                            ),
                            reset = false,
                        )
                    }

                    if (t >= 1f || player.playbackState == Player.STATE_ENDED ||
                        (player.duration != C.TIME_UNSET && player.duration > 0L && player.duration - player.currentPosition <= 450L)
                    ) {
                        break
                    }
                    delay(16L)
                }

                if (!isActive || player.isReleased || !player.playWhenReady) return@launch

                // Hand incoming track back from aux -> main player seamlessly while aux keeps playing at full volume.
                isCrossfadeHandoffInProgress = true
                crossfadeTargetIndex = nextIndex
                aux.volume = effectiveVolume

                // Quietly pause/mute outgoing main player before seek so it never hits STATE_ENDED mid-handoff.
                player.volume = 0f
                player.playWhenReady = false
                if (autoMixPlan.hasAdjustment) {
                    isApplyingAutoMixParams = true
                    try {
                        player.playbackParameters = entryParams
                    } finally {
                        isApplyingAutoMixParams = false
                    }
                }

                // Use a shorter lead when the next track is already local or cached in SimpleCache.
                val nextIsLocalOrCached = nextItem.metadata?.isLocal == true || runCatching {
                    downloadCache.getCachedBytes(nextItem.mediaId, 0, 262_144L) >= 131_072L
                }.getOrDefault(false)
                var handoffPos = aux.currentPosition.coerceAtLeast(0L) + if (nextIsLocalOrCached) 340L else 680L
                var aligned = false
                for (attempt in 0 until 2) {
                    if (!isActive || player.isReleased) break
                    player.volume = 0f
                    player.playWhenReady = false
                    player.seekTo(nextIndex, handoffPos)

                    var readyWait = 0L
                    while (isActive && !player.isReleased &&
                        (player.currentMediaItemIndex != nextIndex ||
                            player.playbackState != Player.STATE_READY) &&
                        readyWait < 3_000L
                    ) {
                        delay(10L)
                        readyWait += 10L
                    }
                    if (!isActive || player.isReleased || player.playbackState != Player.STATE_READY) {
                        break
                    }

                    val auxNow = aux.currentPosition.coerceAtLeast(0L)
                    if (auxNow <= handoffPos - 18L || attempt == 1) {
                        aligned = true
                        break
                    }
                    // Preparation took longer than the initial lead; snap tightly inside the now-warm buffer.
                    handoffPos = auxNow + 220L
                }

                if (!isActive || player.isReleased) return@launch

                if (aligned) {
                    while (isActive && !player.isReleased &&
                        aux.currentPosition < handoffPos - 28L
                    ) {
                        delay(8L)
                    }
                }

                if (!isActive || player.isReleased) return@launch

                // Start main player silently while aux continues carrying audio uninterrupted.
                player.volume = 0f
                player.playWhenReady = true
                if (!player.isPlaying) {
                    player.play()
                }

                // Wait briefly for main player to spin up its AudioTrack without falling behind aux.
                var frameWait = 0L
                while (isActive && !player.isReleased &&
                    (!player.isPlaying || player.playbackState != Player.STATE_READY) &&
                    frameWait < 280L
                ) {
                    delay(10L)
                    frameWait += 10L
                }

                // Equal-power cross-mix (~96ms) so main reaches full gain with zero dip or loading gap.
                val handoffSteps = 8
                for (step in 1..handoffSteps) {
                    if (!isActive || player.isReleased) break
                    val frac = step.toFloat() / handoffSteps.toFloat()
                    val mixAngle = frac * (PI / 2.0)
                    val vol = effectiveVolume
                    player.volume = (vol * sin(mixAngle).toFloat()).coerceIn(0f, 1f)
                    aux.volume = (vol * cos(mixAngle).toFloat()).coerceIn(0f, 1f)
                    delay(12L)
                }
                if (!player.isReleased) {
                    player.volume = effectiveVolume
                }
                delay(16L)
                DebugLogManager.logInfo("Crossfade", "Handoff completed to [${nextItem.mediaId}]")

                // Smoothly glide Auto-Mix speed/pitch back to the user's base parameters over ~3 seconds.
                // Visual telemetry updates every 120ms so Nerd Stats animates smoothly, while actual
                // SonicAudioProcessor parameter updates are throttled (~320ms / >=0.008 delta) to eliminate glitches.
                if (autoMixPlan.hasAdjustment && !player.isReleased) {
                    autoMixRestoreJob?.cancel()
                    autoMixRestoreJob = scope.launch {
                        val visualSteps = 24
                        val tickMs = 125L
                        var lastAppliedSpeed = entryParams.speed
                        var lastAppliedPitch = entryParams.pitch
                        var lastApplyTimeMs = System.currentTimeMillis()
                        try {
                            for (s in 1..visualSteps) {
                                if (player.isReleased || player.currentMediaItemIndex != nextIndex) break
                                val frac = s.toFloat() / visualSteps.toFloat()
                                val targetSpeed = (entryParams.speed + (baseParams.speed - entryParams.speed) * frac).coerceIn(0.5f, 2.0f)
                                val targetPitch = (entryParams.pitch + (baseParams.pitch - entryParams.pitch) * frac).coerceIn(0.5f, 2.0f)
                                val nowMs = System.currentTimeMillis()
                                val shouldApplyAudio = s == visualSteps ||
                                    (nowMs - lastApplyTimeMs >= 320L && (
                                        kotlin.math.abs(targetSpeed - lastAppliedSpeed) >= 0.008f ||
                                            kotlin.math.abs(targetPitch - lastAppliedPitch) >= 0.008f
                                        ))
                                if (shouldApplyAudio) {
                                    isApplyingAutoMixParams = true
                                    try {
                                        val nextParams = safePlaybackParams(targetSpeed, targetPitch)
                                        player.playbackParameters = nextParams
                                        lastAppliedSpeed = nextParams.speed
                                        lastAppliedPitch = nextParams.pitch
                                        lastApplyTimeMs = nowMs
                                    } finally {
                                        isApplyingAutoMixParams = false
                                    }
                                }
                                val interpSt = entryStForGraph + (baseStForGraph - entryStForGraph) * frac
                                val interpBpm = autoMixPlan.targetBpm?.let { it * targetSpeed }
                                    ?: autoMixPlan.sourceBpm?.let { it * targetSpeed }
                                val totalProgress = (0.45f + frac * 0.55f).coerceIn(0.45f, 1f)
                                AutoMixEngine.updateUiState {
                                    it.copy(
                                        isTransitionActive = s < visualSteps,
                                        liveProgress = totalProgress,
                                        livePhase = if (s < visualSteps) "Restore" else "Synced",
                                        livePitchSemitones = interpSt,
                                        liveSpeedMultiplier = targetSpeed,
                                        liveBpm = interpBpm,
                                    )
                                }
                                AutoMixEngine.recordTransitionPoint(
                                    AutoMixTransitionPoint(
                                        progress = totalProgress,
                                        bpm = interpBpm,
                                        pitchSemitones = interpSt,
                                        speedMultiplier = targetSpeed,
                                        phase = if (s < visualSteps) "Restore" else "Synced",
                                    ),
                                    reset = false,
                                )
                                delay(tickMs)
                            }
                        } finally {
                            autoMixUserBaseParams = null
                            AutoMixEngine.updateUiState {
                                it.copy(
                                    isTransitionActive = false,
                                    activeAppliedPlan = null,
                                    livePhase = "Synced",
                                    liveProgress = 1f,
                                )
                            }
                        }
                    }
                } else {
                    autoMixUserBaseParams = null
                }
            } finally {
                if (!fadeActuallyStarted && crossfadeRetryIndex == outgoingIndex) {
                    crossfadeRetryCount++
                    crossfadeNextRetryAtMs = System.currentTimeMillis() + 1_200L
                    if (crossfadeRetryCount >= 3) {
                        crossfadeInitiatedForIndex = outgoingIndex
                    }
                }
                if (activeCrossfadeJob === thisJob || activeCrossfadeJob == null) {
                    isCrossfading = false
                    isCrossfadeHandoffInProgress = false
                    crossfadeTargetIndex = C.INDEX_UNSET
                    crossfadeAuxError = null
                    crossfadeState.value = CrossfadeTransitionState()
                    if (autoMixRestoreJob?.isActive != true) {
                        AutoMixEngine.updateUiState {
                            it.copy(isTransitionActive = false, activeAppliedPlan = null)
                        }
                    }
                    if (!player.isReleased) {
                        player.volume = effectiveVolume
                    }
                    crossfadePlayer?.let { aux ->
                        if (!aux.isReleased) {
                            aux.volume = 0f
                            aux.pause()
                            aux.stop()
                            aux.clearMediaItems()
                        }
                    }
                    if (activeCrossfadeJob === thisJob) {
                        activeCrossfadeJob = null
                    }
                }
            }
        }
        activeCrossfadeJob = launchedJob
    }

    private fun schedulePrefetchNextTrack() {
        if (player.isReleased) return
        if (!gaplessPlaybackEnabled && crossfadeMs <= 0 && !autoMixEnabled) return
        if (player.repeatMode == REPEAT_MODE_ONE) return
        if (autoMixEnabled) {
            scheduleAutoMixAnalysis()
        }
        val nextIndex = player.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET || nextIndex !in 0 until player.mediaItemCount) return
        val nextItem = player.getMediaItemAt(nextIndex)
        val nextId = nextItem.mediaId
        if (nextItem.isVideoItem || nextId.startsWith("LA")) return

        val now = System.currentTimeMillis()
        val cachedUrl = songUrlCache[nextId]
        if (cachedUrl != null && cachedUrl.expiresAtMs > now + 60_000L) return
        if (prefetchedMediaId == nextId && prefetchJob?.isActive == true) return

        val fallbackTitle = nextItem.mediaMetadata.title?.toString() ?: trackTitleArtistCache[nextId]?.first
        val fallbackAuthor = nextItem.mediaMetadata.artist?.toString() ?: trackTitleArtistCache[nextId]?.second

        prefetchJob?.cancel()
        prefetchedMediaId = nextId
        prefetchJob = scope.launch(Dispatchers.IO) {
            val isAlreadyCached = try {
                val spans = downloadCache.getCachedSpans(nextId)
                if (spans.isNullOrEmpty()) false
                else {
                    val metaLen = ContentMetadata.getContentLength(downloadCache.getContentMetadata(nextId))
                    val fmtLen = database.format(nextId).firstOrNull()?.contentLength ?: -1L
                    val expectedLen = if (metaLen > 0) metaLen else fmtLen
                    expectedLen > 0 && downloadCache.isCached(nextId, 0, expectedLen)
                }
            } catch (_: Exception) {
                false
            }
            if (isAlreadyCached) {
                if (autoMixEnabled) {
                    withContext(Dispatchers.Main) { scheduleAutoMixAnalysis() }
                }
                return@launch
            }

            val playedFormat = database.format(nextId).firstOrNull()
            YTPlayerUtils.playerResponseForPlayback(
                videoId = nextId,
                playedFormat = playedFormat,
                audioQuality = audioQuality,
                connectivityManager = connectivityManager,
                fallbackTitle = fallbackTitle,
                fallbackAuthor = fallbackAuthor,
            ).onSuccess { playbackData ->
                val format = playbackData.format
                val usedClient = playbackData.client
                playbackClients.update { map ->
                    val prev = map[nextId]
                    map + (nextId to PlaybackClientInfo(
                        clientName = usedClient.clientName,
                        clientVersion = usedClient.clientVersion,
                        friendlyName = usedClient.friendlyName,
                        requestedClientName = playbackData.requestedClient?.let { it.friendlyName ?: it.clientName },
                        fallbackReason = playbackData.fallbackReason,
                        videoQualityLabel = prev?.videoQualityLabel,
                    ))
                }
                database.query {
                    upsert(
                        FormatEntity(
                            id = nextId,
                            itag = format.itag,
                            mimeType = format.mimeType.split(";")[0],
                            codecs = format.mimeType.substringAfter("codecs=", "").removeSurrounding("\"").ifEmpty { format.mimeType },
                            bitrate = format.bitrate,
                            sampleRate = format.audioSampleRate,
                            contentLength = format.contentLength ?: 0L,
                            loudnessDb = playbackData.audioConfig?.loudnessDb,
                            playbackTrackingUrl = playbackData.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                        )
                    )
                }
                val expiryTime = System.currentTimeMillis() + (playbackData.streamExpiresInSeconds * 1000L)
                songUrlCache[nextId] = CachedStream(
                    url = playbackData.streamUrl,
                    expiresAtMs = expiryTime,
                    headers = playbackData.streamHeaders,
                )
                Timber.tag("MusicService").d("[$nextId] Prefetched next track stream URL")
                if (autoMixEnabled) {
                    withContext(Dispatchers.Main) { scheduleAutoMixAnalysis() }
                }
            }
        }
    }

    private fun scheduleAudioFirstVideoUpgrade() {
        if (!::player.isInitialized || player.isReleased) return
        val currentItem = player.currentMediaItem
        if (currentItem == null || !currentItem.isVideoItem) {
            videoUpgradeJob?.cancel()
            videoUpgradeJob = null
            videoUpgradeMediaId = null
            return
        }
        val mediaId = currentItem.mediaId
        if (mediaId.startsWith("LA") || failedVideoTrackIds.contains(mediaId) || audioFirstAttachedVideoIds.contains(mediaId)) {
            return
        }
        if (videoUpgradeJob?.isActive == true && videoUpgradeMediaId == mediaId) {
            return
        }

        videoUpgradeJob?.cancel()
        videoUpgradeMediaId = mediaId
        videoUpgradeJob = scope.launch(Dispatchers.IO) {
            val currentTime = System.currentTimeMillis()
            val cachedValid = (videoUrlCache[mediaId]?.expiresAtMs ?: 0L) > currentTime + 30_000L
            if (!cachedValid) {
                val videoResult = YTPlayerUtils.videoStreamForPlayback(
                    videoId = mediaId,
                )
                val videoData = videoResult.getOrElse { throwable ->
                    if (throwable is kotlinx.coroutines.CancellationException) throw throwable
                    failedVideoTrackIds.add(mediaId)
                    audioFirstVideoReadyIds.remove(mediaId)
                    audioFirstAttachedVideoIds.remove(mediaId)
                    playbackClients.update { map ->
                        val prev = map[mediaId] ?: PlaybackClientInfo()
                        map + (mediaId to prev.copy(videoQualityLabel = "Audio fallback"))
                    }
                    DebugLogManager.logWarn(
                        "MusicService",
                        "[$mediaId] Audio-first video warm-up failed, staying audio-only: ${throwable.message}"
                    )
                    return@launch
                }

                val mime = videoData.format.mimeType.lowercase()
                val codecShort = when {
                    mime.contains("avc1") -> "H.264"
                    mime.contains("vp9") -> "VP9"
                    mime.contains("av01") -> "AV1"
                    else -> "Video"
                }
                val qualityLabel = buildString {
                    append("${videoData.format.height ?: 0}p")
                    videoData.format.fps?.let { fps -> if (fps > 30) append(fps) }
                    append(" · $codecShort")
                }
                playbackClients.update { map ->
                    val prev = map[mediaId] ?: PlaybackClientInfo()
                    map + (mediaId to prev.copy(videoQualityLabel = qualityLabel))
                }
                val expiryTime = System.currentTimeMillis() + (videoData.streamExpiresInSeconds * 1000L)
                val cleanMime = videoData.format.mimeType.substringBefore(';').trim().ifBlank { "video/mp4" }
                videoUrlCache[mediaId] = CachedVideoStream(
                    url = videoData.streamUrl,
                    expiresAtMs = expiryTime,
                    headers = videoData.streamHeaders,
                    mimeType = cleanMime,
                    itag = videoData.format.itag,
                )
            }

            audioFirstVideoReadyIds.add(mediaId)

            // Wait until audio has started/is ready before swapping to MergingMediaSource so audio starts first cleanly.
            var waitAttempts = 0
            while (isActive && waitAttempts < 150) {
                val shouldAttachNow = withContext(Dispatchers.Main) {
                    if (player.isReleased) return@withContext null
                    val activeItem = player.currentMediaItem
                    if (activeItem?.mediaId != mediaId || !activeItem.isVideoItem || failedVideoTrackIds.contains(mediaId)) {
                        return@withContext null
                    }
                    player.playbackState == Player.STATE_READY && !isCrossfading && !isCrossfadeHandoffInProgress
                }
                if (shouldAttachNow == null) return@launch
                if (shouldAttachNow) break
                delay(40L)
                waitAttempts++
            }

            mainHandler.post {
                if (player.isReleased) return@post
                val idx = player.currentMediaItemIndex
                if (idx !in 0 until player.mediaItemCount) return@post
                val item = player.getMediaItemAt(idx)
                if (item.mediaId != mediaId || !item.isVideoItem || failedVideoTrackIds.contains(mediaId)) return@post
                if (audioFirstAttachedVideoIds.contains(mediaId)) return@post
                if (isCrossfading || isCrossfadeHandoffInProgress) return@post

                val pos = player.currentPosition.coerceAtLeast(0L)
                val wasPlaying = player.playWhenReady || player.isPlaying
                DebugLogManager.logInfo("MusicService", "[$mediaId] Audio-first ready: attaching video stream at ${pos}ms")
                player.replaceMediaItem(idx, item)
                player.seekTo(idx, pos)
                player.prepare()
                if (wasPlaying) {
                    player.play()
                }
            }
        }
    }

    fun setCurrentTrackVideoEnabled(enabled: Boolean) {
        if (player.isReleased) return
        val index = player.currentMediaItemIndex
        if (index !in 0 until player.mediaItemCount) return
        val currentItem = player.getMediaItemAt(index)
        val currentMeta = currentItem.metadata ?: currentMediaMetadata.value ?: return
        if (currentMeta.isLocal || currentMeta.id.startsWith("LA")) return
        if (enabled && !currentMeta.isVideo) return
        if (currentMeta.isVideo == enabled) return

        val mediaId = currentMeta.id
        videoUpgradeJob?.cancel()
        videoUpgradeJob = null
        videoUpgradeMediaId = null
        audioFirstVideoReadyIds.remove(mediaId)
        audioFirstAttachedVideoIds.remove(mediaId)

        if (enabled) {
            failedVideoTrackIds.remove(mediaId)
            renderedVideoMediaId = null
            hasRenderedFirstVideoFrame.value = false
            this@MusicService.videoSize.value = VideoSize.UNKNOWN
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                .build()
        } else {
            renderedVideoMediaId = null
            hasRenderedFirstVideoFrame.value = false
            videoSize.value = VideoSize.UNKNOWN
            playbackClients.update { map ->
                val prev = map[mediaId] ?: return@update map
                map + (mediaId to prev.copy(videoQualityLabel = null))
            }
        }

        val updatedMeta = currentMeta.copy(isVideo = enabled)
        val updatedItem = updatedMeta.toMediaItem()
        val currentPos = player.currentPosition.coerceAtLeast(0L)
        val wasPlaying = player.playWhenReady || player.isPlaying

        cancelCrossfade()
        player.setSeekParameters(if (enabled) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT)
        player.skipSilenceEnabled = !enabled && dataStore.get(SkipSilenceKey, false)
        updateAudioOffload()
        currentMediaMetadata.value = updatedMeta
        player.replaceMediaItem(index, updatedItem)
        player.seekTo(index, currentPos)
        player.prepare()
        if (wasPlaying) {
            player.play()
        }
        if (enabled) {
            scheduleAudioFirstVideoUpgrade()
        }
    }

    fun refetchCurrentAudio() {
        if (player.isReleased) return
        val index = player.currentMediaItemIndex
        if (index !in 0 until player.mediaItemCount) return
        val currentItem = player.getMediaItemAt(index)
        val currentMeta = currentItem.metadata ?: currentMediaMetadata.value ?: return
        if (currentMeta.isLocal || currentMeta.id.startsWith("LA")) return

        val mediaId = currentMeta.id
        if (prefetchedMediaId == mediaId) {
            prefetchJob?.cancel()
            prefetchJob = null
            prefetchedMediaId = null
        }
        videoUpgradeJob?.cancel()
        videoUpgradeJob = null
        videoUpgradeMediaId = null

        songUrlCache.remove(mediaId)
        videoUrlCache.remove(mediaId)
        audioFirstVideoReadyIds.remove(mediaId)
        audioFirstAttachedVideoIds.remove(mediaId)
        YTPlayerUtils.clearCachedVideoStream(mediaId)
        YTPlayerUtils.clearClientFailures(mediaId)
        playbackClients.update { it - mediaId }

        try {
            downloadCache.removeResource(mediaId)
        } catch (e: Exception) {
            Log.w("MusicService", "[$mediaId] Failed to purge cached resource during refetch", e)
        }

        val currentPos = player.currentPosition.coerceAtLeast(0L)
        val wasPlaying = player.playWhenReady || player.isPlaying
        val refreshedItem = currentMeta.toMediaItem()

        cancelCrossfade()
        player.replaceMediaItem(index, refreshedItem)
        player.seekTo(index, currentPos)
        player.prepare()
        if (wasPlaying) {
            player.play()
        }

        scope.launch(Dispatchers.IO) {
            runCatching { database.updateDownloadStatus(mediaId, null) }
            runCatching {
                DownloadService.sendRemoveDownload(
                    this@MusicService,
                    ExoDownloadService::class.java,
                    mediaId,
                    false
                )
            }
        }
        DebugLogManager.logInfo("MusicService", "[$mediaId] Manually refetching fresh audio stream at ${currentPos}ms")
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.containsAny(Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_PLAY_WHEN_READY_CHANGED)) {
            val isBufferingOrReady =
                player.playbackState == Player.STATE_BUFFERING || player.playbackState == Player.STATE_READY
            if (isBufferingOrReady && player.playWhenReady) {
                openAudioEffectSession()
                updateCrossfadeMonitor()
            } else {
                closeAudioEffectSession()
                if (!player.playWhenReady) {
                    waitingForNetworkConnection.value = false
                    if (crossfadeTargetIndex == C.INDEX_UNSET) {
                        cancelCrossfade()
                    }
                    crossfadeMonitorJob?.cancel()
                    crossfadeMonitorJob = null
                }
            }
        }
        if (events.containsAny(EVENT_TIMELINE_CHANGED, EVENT_POSITION_DISCONTINUITY)) {
            currentMediaMetadata.value = player.currentMetadata
        }
        if (events.contains(EVENT_TIMELINE_CHANGED) && !this@MusicService.player.isReleased) {
            schedulePrefetchNextTrack()
            if (autoMixEnabled) {
                val curId = player.currentMediaItem?.mediaId
                val nextIdx = player.nextMediaItemIndex
                val nextId = if (nextIdx != C.INDEX_UNSET && nextIdx in 0 until player.mediaItemCount) {
                    player.getMediaItemAt(nextIdx).takeIf { !it.isVideoItem }?.mediaId
                } else null
                val ui = AutoMixEngine.uiState.value
                if (ui.currentTrackId != curId || ui.nextTrackId != nextId) {
                    scheduleAutoMixAnalysis()
                }
            }
        }
    }

    override fun onAudioSessionIdChanged(audioSessionId: Int) {
        equalizerManager.attachToAudioSession(audioSessionId)
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        updateNotification()
        scope.launch {
            dataStore.edit { settings ->
                settings[RepeatModeKey] = repeatMode
            }
        }
    }

    private fun createCacheDataSource(): CacheDataSource.Factory =
        CacheDataSource.Factory()
            .setCache(downloadCache)
            .setUpstreamDataSourceFactory(
                DefaultDataSource.Factory(
                    this,
                    ChunkedHttpDataSource.Factory(
                        upstreamFactory = OkHttpDataSource.Factory(YTPlayerUtils.createPlaybackOkHttpClient()),
                        chunkSize = AUDIO_CHUNK_LENGTH,
                    )
                )
            )
            .setCacheWriteDataSinkFactory(null)
            .setFlags(FLAG_IGNORE_CACHE_ON_ERROR)

    private fun createDataSourceFactory(): DataSource.Factory {
        return ResolvingDataSource.Factory(createCacheDataSource()) { dataSpec ->
            val mediaId = dataSpec.key ?: error("No media id")

            // Local files
            if (mediaId.startsWith("LA")) {
                val songPath = runBlocking(Dispatchers.IO) {
                    database.song(mediaId).firstOrNull()?.song?.localPath
                }
                if (songPath == null) {
                    throw PlaybackException(
                        getString(R.string.file_size),
                        Throwable(),
                        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND
                    )
                }

                playbackClients.update { it + (mediaId to PlaybackClientInfo(isLocal = true)) }
                return@Factory dataSpec.withUri(Uri.fromFile(File(songPath)))
            }

            // Verify playback cache completeness and integrity before serving from cache
            var isCacheValidAndComplete = false
            try {
                val cachedSpans = downloadCache.getCachedSpans(mediaId)
                if (!cachedSpans.isNullOrEmpty()) {
                    val contentMetadata = downloadCache.getContentMetadata(mediaId)
                    val metadataLength = ContentMetadata.getContentLength(contentMetadata)
                    val playedFormat = runBlocking(Dispatchers.IO) { database.format(mediaId).first() }
                    val expectedLength = if (metadataLength > 0) metadataLength else (playedFormat?.contentLength ?: -1L)
                    val totalCachedBytes = downloadCache.getCachedBytes(mediaId, 0, Long.MAX_VALUE)

                    // Check for corrupted span files (missing file, 0-byte file, etc.)
                    val hasCorruptSpan = cachedSpans.any { span ->
                        val file = span.file
                        file == null || !file.exists() || file.length() <= 0L
                    }

                    if (hasCorruptSpan || totalCachedBytes <= 0L) {
                        Log.w("MusicService", "[$mediaId] Corrupted playback cache detected (corrupted spans or $totalCachedBytes bytes). Purging cache and fetching again.")
                        downloadCache.removeResource(mediaId)
                        scope.launch(Dispatchers.IO) { database.updateDownloadStatus(mediaId, null) }
                    } else if (expectedLength > 0 && (totalCachedBytes < expectedLength || !downloadCache.isCached(mediaId, 0, expectedLength))) {
                        // Incomplete cache: Not all bytes are present, meaning raw dataSpec cannot be played without a valid upstream stream URL
                        Log.w("MusicService", "[$mediaId] Incomplete playback cache detected ($totalCachedBytes / $expectedLength bytes). Purging cache and fetching again.")
                        downloadCache.removeResource(mediaId)
                        scope.launch(Dispatchers.IO) { database.updateDownloadStatus(mediaId, null) }
                    } else if (expectedLength > 0 && downloadCache.isCached(mediaId, 0, expectedLength)) {
                        isCacheValidAndComplete = true
                    } else if (dataSpec.length > 0 && downloadCache.isCached(mediaId, dataSpec.position, dataSpec.length)) {
                        isCacheValidAndComplete = true
                    }
                }
            } catch (e: Exception) {
                Log.e("MusicService", "[$mediaId] Error checking playback cache integrity, purging cache", e)
                try {
                    downloadCache.removeResource(mediaId)
                    scope.launch(Dispatchers.IO) { database.updateDownloadStatus(mediaId, null) }
                } catch (_: Exception) {}
            }

            if (isCacheValidAndComplete) {
                playbackClients.update { map ->
                    val prev = map[mediaId]
                    map + (mediaId to (prev?.copy(isCached = true) ?: PlaybackClientInfo(isCached = true)))
                }
                scope.launch(Dispatchers.IO) { recoverSong(mediaId) }
                return@Factory dataSpec
            }

            // Check URL cache with buffer time (refresh 30 seconds before expiry to prevent 2004 errors)
            val currentTime = System.currentTimeMillis()
            val bufferTime = 30000L // 30 seconds buffer
            songUrlCache[mediaId]?.takeIf { it.expiresAtMs > currentTime + bufferTime }?.let { cached ->
                scope.launch(Dispatchers.IO) { recoverSong(mediaId) }
                return@Factory dataSpec.withHeaders(cached.url, cached.headers)
            }

            // Clear expired or soon-to-expire cache entry to force fresh fetch
            songUrlCache.remove(mediaId)

            val cachedMeta = trackTitleArtistCache[mediaId]
            val fallbackTitle = cachedMeta?.first
            val fallbackAuthor = cachedMeta?.second

            val playedFormat = runBlocking(Dispatchers.IO) { database.format(mediaId).first() }
            val playbackData = runBlocking(Dispatchers.IO) {
                YTPlayerUtils.playerResponseForPlayback(
                    mediaId,
                    playedFormat = playedFormat,
                    audioQuality = audioQuality,
                    connectivityManager = connectivityManager,
                    fallbackTitle = fallbackTitle,
                    fallbackAuthor = fallbackAuthor,
                )
            }.getOrElse { throwable ->
                when (throwable) {
                    is PlaybackException -> throw throwable

                    is ConnectException, is UnknownHostException -> {
                        throw PlaybackException(
                            getString(R.string.error_no_internet),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                        )
                    }

                    is SocketTimeoutException -> {
                        throw PlaybackException(
                            getString(R.string.error_timeout),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
                        )
                    }

                    else -> throw PlaybackException(
                        getString(R.string.error_unknown),
                        throwable,
                        PlaybackException.ERROR_CODE_REMOTE_ERROR
                    )
                }
            }
            val format = playbackData.format
            val usedClient = playbackData.client
            playbackClients.update { map ->
                val prev = map[mediaId]
                map + (mediaId to PlaybackClientInfo(
                    clientName = usedClient.clientName,
                    clientVersion = usedClient.clientVersion,
                    friendlyName = usedClient.friendlyName,
                    requestedClientName = playbackData.requestedClient?.let { it.friendlyName ?: it.clientName },
                    fallbackReason = playbackData.fallbackReason,
                    videoQualityLabel = prev?.videoQualityLabel,
                ))
            }

            database.query {
                upsert(
                    FormatEntity(
                        id = mediaId,
                        itag = format.itag,
                        mimeType = format.mimeType.split(";")[0],
                        codecs = format.mimeType.substringAfter("codecs=", "").removeSurrounding("\"").ifEmpty { format.mimeType },
                        bitrate = format.bitrate,
                        sampleRate = format.audioSampleRate,
                        contentLength = format.contentLength ?: 0L,
                        loudnessDb = playbackData.audioConfig?.loudnessDb,
                        playbackTrackingUrl = playbackData.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                    )
                )
            }
            scope.launch(Dispatchers.IO) { recoverSong(mediaId, playbackData) }

            val streamUrl = playbackData.streamUrl
            val expiryTime = System.currentTimeMillis() + (playbackData.streamExpiresInSeconds * 1000L)

            if (playbackData.streamExpiresInSeconds < 60) {
                Log.w("MusicService", "[$mediaId] Stream expires very soon: ${playbackData.streamExpiresInSeconds}s")
            }

            songUrlCache[mediaId] = CachedStream(
                url = streamUrl,
                expiresAtMs = expiryTime,
                headers = playbackData.streamHeaders,
            )
            Log.d("MusicService", "[$mediaId] Cached stream URL, expires in ${playbackData.streamExpiresInSeconds}s")
            if (autoMixEnabled) {
                mainHandler.post { scheduleAutoMixAnalysis() }
            }

            dataSpec.withHeaders(streamUrl, playbackData.streamHeaders)
        }
    }

    private fun createVideoDataSourceFactory(): DataSource.Factory {
        // Video streams bypass downloadCache and ChunkedHttpDataSource so ExoPlayer streams
        // directly over OkHttp with TubeX's exact request headers without chunk-boundary stalls.
        val upstream = DefaultDataSource.Factory(
            this,
            OkHttpDataSource.Factory(YTPlayerUtils.createVideoOkHttpClient()),
        )
        return ResolvingDataSource.Factory(upstream) { dataSpec ->
            val rawId = dataSpec.uri.toString().removePrefix("video://").ifEmpty {
                dataSpec.key?.removePrefix("video_") ?: error("No video id")
            }

            val currentTime = System.currentTimeMillis()
            val bufferTime = 30000L
            videoUrlCache[rawId]?.takeIf { it.expiresAtMs > currentTime + bufferTime }?.let { cached ->
                return@Factory dataSpec.withHeaders(cached.url, cached.headers)
            }
            videoUrlCache.remove(rawId)

            val videoData = runBlocking(Dispatchers.IO) {
                YTPlayerUtils.videoStreamForPlayback(
                    videoId = rawId,
                )
            }.getOrElse { throwable ->
                DebugLogManager.logError("MusicService", "[$rawId] Video stream resolution failed: ${throwable.message}", throwable)
                when (throwable) {
                    is PlaybackException -> throw throwable
                    is ConnectException, is UnknownHostException -> {
                        throw PlaybackException(
                            getString(R.string.error_no_internet),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                        )
                    }
                    is SocketTimeoutException -> {
                        throw PlaybackException(
                            getString(R.string.error_timeout),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
                        )
                    }
                    else -> throw PlaybackException(
                        throwable.message ?: getString(R.string.error_unknown),
                        throwable,
                        PlaybackException.ERROR_CODE_REMOTE_ERROR
                    )
                }
            }

            val mime = videoData.format.mimeType.lowercase()
            val codecShort = when {
                mime.contains("avc1") -> "H.264"
                mime.contains("vp9") -> "VP9"
                mime.contains("av01") -> "AV1"
                else -> "Video"
            }
            val qualityLabel = buildString {
                append("${videoData.format.height ?: 0}p")
                videoData.format.fps?.let { fps -> if (fps > 30) append(fps) }
                append(" · $codecShort")
            }
            playbackClients.update { map ->
                val prev = map[rawId] ?: PlaybackClientInfo()
                map + (rawId to prev.copy(videoQualityLabel = qualityLabel))
            }

            val expiryTime = System.currentTimeMillis() + (videoData.streamExpiresInSeconds * 1000L)
            val cleanMime = videoData.format.mimeType.substringBefore(';').trim().ifBlank { "video/mp4" }
            videoUrlCache[rawId] = CachedVideoStream(
                url = videoData.streamUrl,
                expiresAtMs = expiryTime,
                headers = videoData.streamHeaders,
                mimeType = cleanMime,
                itag = videoData.format.itag,
            )

            dataSpec.withHeaders(videoData.streamUrl, videoData.streamHeaders)
        }
    }

    private fun createMediaSourceFactory(): MediaSource.Factory {
        val audioFactory = ProgressiveMediaSource.Factory(createDataSourceFactory())
        // Use clean DefaultExtractorsFactory for video streams so tfdt fragment timestamps,
        // MP4 edit lists (elst), and keyframe seek tables remain aligned with audio.
        val videoExtractorsFactory = DefaultExtractorsFactory()
        val videoFactory = ProgressiveMediaSource.Factory(createVideoDataSourceFactory(), videoExtractorsFactory)
        return object : MediaSource.Factory {
            override fun setDrmSessionManagerProvider(drmSessionManagerProvider: DrmSessionManagerProvider): MediaSource.Factory {
                audioFactory.setDrmSessionManagerProvider(drmSessionManagerProvider)
                videoFactory.setDrmSessionManagerProvider(drmSessionManagerProvider)
                return this
            }

            override fun setLoadErrorHandlingPolicy(loadErrorHandlingPolicy: LoadErrorHandlingPolicy): MediaSource.Factory {
                audioFactory.setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
                videoFactory.setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
                return this
            }

            override fun getSupportedTypes(): IntArray = intArrayOf(C.CONTENT_TYPE_OTHER)

            override fun createMediaSource(mediaItem: MediaItem): MediaSource {
                val audioSource = audioFactory.createMediaSource(mediaItem)
                val mediaId = mediaItem.mediaId
                val cachedVideo = videoUrlCache[mediaId]?.takeIf { it.expiresAtMs > System.currentTimeMillis() + 30_000L }
                val hasWarmVideo = audioFirstVideoReadyIds.contains(mediaId) || cachedVideo != null
                if (mediaItem.isVideoItem && !mediaId.startsWith("LA") && !failedVideoTrackIds.contains(mediaId) && hasWarmVideo) {
                    audioFirstAttachedVideoIds.add(mediaId)
                    val videoMediaItem = mediaItem.buildUpon()
                        .setUri("video://$mediaId")
                        .setMimeType(cachedVideo?.mimeType ?: "video/mp4")
                        .setCustomCacheKey(null)
                        .build()
                    val videoSource = videoFactory.createMediaSource(videoMediaItem)
                    return MergingMediaSource(
                        /* adjustPeriodTimeOffsets = */ true,
                        /* clipDurations = */ true,
                        audioSource,
                        videoSource
                    )
                }
                audioFirstAttachedVideoIds.remove(mediaId)
                return audioSource
            }
        }
    }

    private fun createRenderersFactory() = object : DefaultRenderersFactory(this) {
        init {
            setEnableDecoderFallback(true)
        }

        override fun buildAudioSink(
            context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean
        ): AudioSink {
            // Force 16-bit PCM + software SonicAudioProcessor instead of PCM float / AudioTrack.setPlaybackParams,
            // avoiding Media3 1.5.1 Sonic stalls and dropouts during rapid pitch/tempo slider changes.
            return DefaultAudioSink.Builder(this@MusicService)
                .setEnableFloatOutput(false)
                .setEnableAudioTrackPlaybackParams(false)
                .setAudioProcessorChain(
                    DefaultAudioSink.DefaultAudioProcessorChain(
                        emptyArray(),
                        SilenceSkippingAudioProcessor(),
                        SonicAudioProcessor()
                    )
                )
                .setAudioOffloadSupportProvider(DefaultAudioOffloadSupportProvider(context))
                .build()
        }
    }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        if (shuffleModeEnabled) {
            mainHandler.post {
                if (!player.isReleased && player.shuffleModeEnabled) {
                    triggerShuffle()
                    player.shuffleModeEnabled = false
                }
            }
        }
    }

    fun triggerShuffle() {
        val oldIndex = player.currentMediaItemIndex
        queueBoard.setCurrQueuePosIndex(oldIndex)
        val currentQueue = queueBoard.getCurrentQueue() ?: return

        if (!currentQueue.shuffled) {
            queueBoard.shuffleCurrent(this)
        } else {
            queueBoard.unShuffleCurrent(this)
        }
        queueBoard.setCurrQueue(this)

        updateNotification()
    }

    override fun onPlaybackStatsReady(eventTime: AnalyticsListener.EventTime, playbackStats: PlaybackStats) {
        if (eventTime.timeline.isEmpty || eventTime.windowIndex < 0 || eventTime.windowIndex >= eventTime.timeline.windowCount) return
        val mediaItem = eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem ?: return
        var minPlaybackDur = (dataStore.get(minPlaybackDurKey, 30).toFloat() / 100)
        if (minPlaybackDur >= 1f) {
            minPlaybackDur = 0.99f
        } else if (minPlaybackDur < 0.01f) {
            minPlaybackDur = 0.01f
        }

        if (playbackStats.totalPlayTimeMs.toFloat() / ((mediaItem.metadata?.duration?.times(1000))
                ?: -1) >= minPlaybackDur
            && !dataStore.get(PauseListenHistoryKey, false)
        ) {
            database.query {
                incrementPlayCount(mediaItem.mediaId)
                incrementTotalPlayTime(mediaItem.mediaId, playbackStats.totalPlayTimeMs)
                try {
                    insert(
                        Event(
                            songId = mediaItem.mediaId,
                            timestamp = LocalDateTime.now(),
                            playTime = playbackStats.totalPlayTimeMs
                        )
                    )
                } catch (_: SQLException) {
                }
            }

            if (mediaItem.metadata?.isLocal != true && !dataStore.get(PauseRemoteListenHistoryKey, false)) {
                CoroutineScope(Dispatchers.IO).launch {
                    val playbackUrl = database.format(mediaItem.mediaId).first()?.playbackTrackingUrl
                        ?: YTPlayerUtils.playerResponseForMetadata(mediaItem.mediaId, null)
                            .getOrNull()?.playbackTracking?.videostatsPlaybackUrl?.baseUrl

                    playbackUrl?.let {
                        YouTube.registerPlayback(null, playbackUrl)
                            .onFailure {
                                reportException(it)
                            }
                    }
                }
            }
        }
    }

    fun saveQueueToDisk() {
        val data = queueBoard.getAllQueues()
        CoroutineScope(Dispatchers.IO).launch {
            database.rewriteAllQueues(data)
        }

        val pos = player.currentPosition

        runBlocking {
            dataStore.edit { settings ->
                settings[LastPosKey] = pos
            }
        }
    }

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        // Handled manually
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        if (player.isReleased) {
            Timber.tag("MusicService").e("Trying to stop an already dead service. Aborting.")
            return
        }

        Timber.tag("MusicService").e("Terminating MusicService.")
        mainHandler.removeCallbacksAndMessages(null)
        prefetchJob?.cancel()
        videoUpgradeJob?.cancel()
        videoUpgradeJob = null
        crossfadeMonitorJob?.cancel()
        cancelCrossfade()
        crossfadePlayer?.let { aux ->
            if (!aux.isReleased) aux.release()
        }
        crossfadePlayer = null
        deInitQueue()
        try {
            stopForeground(STOP_FOREGROUND_DETACH)
        } catch (e: Exception) {
            Timber.tag("MusicService").e(e, "Failed to stop foreground on destroy")
        }

        playerNotificationManager.setPlayer(null)
        equalizerManager.release()
        mediaSession.release()
        player.removeListener(this)
        player.removeListener(sleepTimer)
        player.release()
        stopSelf()
    }

    override fun onBind(intent: Intent?) = super.onBind(intent) ?: binder

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = mediaSession

    inner class MusicBinder : Binder() {
        val service: MusicService
            get() = this@MusicService
    }

    companion object {
        const val ROOT = "root"
        const val SONG = "song"
        const val ARTIST = "artist"
        const val ALBUM = "album"
        const val PLAYLIST = "playlist"

        const val CHANNEL_ID = "music_channel_01"
        const val CHANNEL_NAME = "fgs_workaround"
        const val NOTIFICATION_ID = 888
        const val ERROR_CODE_NO_STREAM = 1000001
        const val CHUNK_LENGTH = 512 * 1024L
        const val AUDIO_CHUNK_LENGTH = 1024 * 1024L
        const val VIDEO_CHUNK_LENGTH = 2 * 1024 * 1024L
    }
}