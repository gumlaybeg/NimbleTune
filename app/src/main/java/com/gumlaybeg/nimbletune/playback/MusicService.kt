package com.gumlaybeg.nimbletune.playback

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
import android.database.SQLException
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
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
import androidx.media3.exoplayer.source.ProgressiveMediaSource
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
import com.gumlaybeg.nimbletune.constants.CrossfadeCurveKey
import com.gumlaybeg.nimbletune.constants.CrossfadeDurationKey
import com.gumlaybeg.nimbletune.constants.CrossfadeDurationMsKey
import com.gumlaybeg.nimbletune.constants.CrossfadeGaplessKey
import com.gumlaybeg.nimbletune.constants.CrossfadeManualSkipKey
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
import com.gumlaybeg.nimbletune.constants.VideoQuality
import com.gumlaybeg.nimbletune.constants.VideoQualityKey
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
import com.gumlaybeg.nimbletune.extensions.toEnum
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
import kotlinx.coroutines.flow.asStateFlow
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
import kotlinx.coroutines.sync.withLock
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
import kotlin.math.min
import kotlin.math.pow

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
        private set
    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val playerFlow: StateFlow<ExoPlayer?> = _playerFlow.asStateFlow()
    private lateinit var playbackStatsListener: PlaybackStatsListener
    private lateinit var mediaSession: MediaLibrarySession
    private lateinit var notificationManager: NotificationManagerCompat
    private lateinit var playerNotificationManager: PlayerNotificationManager

    private var isAudioEffectSessionOpened = false

    var consecutivePlaybackErr = 0
    private var lastTransitionMediaId: String? = null
    private data class CachedStream(
        val url: String,
        val expiresAtMs: Long,
        val headers: Map<String, String> = emptyMap(),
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

    private var gaplessPlaybackEnabled = true
    private var audioNormalizationEnabled = true
    private var crossfadeMs = 0
    private var crossfadeGapless = true
    private var crossfadeManualSkipEnabled = false
    @Volatile
    private var crossfadeCurve = CrossfadeCurve.EQUAL_POWER
    private var autoMixEnabled = false
    private val trackLoudnessCache = ConcurrentHashMap<String, Float>()
    @Volatile
    private var effectiveVolume = 1f
    @Volatile
    private var audioFocusDuckFactor = 1f
    @Volatile
    private var primaryNormalizationFactor = 1f
    @Volatile
    private var secondaryNormalizationFactor = 1f
    @Volatile
    private var primaryCrossfadeFactor = 1f
    @Volatile
    private var secondaryCrossfadeFactor = 0f
    private var prefetchJob: Job? = null
    private var prefetchedMediaId: String? = null
    private var autoMixAnalysisJob: Job? = null
    private var autoMixRestoreJob: Job? = null
    private var autoMixPositionWatchdogJob: Job? = null
    private var crossfadeTriggerJob: Job? = null
    private var crossfadePrefetchJob: Job? = null
    private var crossfadeJob: Job? = null
    private var secondaryNormalizationJob: Job? = null
    @Volatile
    private var isCrossfading = false
    private val _isCrossfadingFlow = MutableStateFlow(false)
    val isCrossfadingFlow: StateFlow<Boolean> = _isCrossfadingFlow.asStateFlow()
    private var secondaryPlayer: ExoPlayer? = null
    private var fadingPlayer: ExoPlayer? = null
    val crossfadeState = MutableStateFlow(CrossfadeTransitionState())
    val autoMixState: StateFlow<AutoMixUiState> = AutoMixEngine.uiState

    private lateinit var audioManager: AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var resumeOnAudioFocusGain = false
    private var isPausingForAudioFocus = false

    private enum class CrossfadeTrigger {
        AUTO,
        MANUAL_NEXT,
    }

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        handleAudioFocusChange(focusChange)
    }

    private fun setupAudioFocusRequest() {
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .setAcceptsDelayedFocusGain(true)
                .build()
        }
    }

    private fun requestAudioFocus(): Boolean {
        if (hasAudioFocus) return true
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.requestAudioFocus(it) } ?: AudioManager.AUDIOFOCUS_REQUEST_FAILED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            )
        }
        hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasAudioFocus
    }

    private fun abandonAudioFocus() {
        if (!hasAudioFocus) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusChangeListener)
        }
        hasAudioFocus = false
        resumeOnAudioFocusGain = false
    }

    private fun handleAudioFocusChange(focusChange: Int) {
        if (!::player.isInitialized || player.isReleased) return
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                audioFocusDuckFactor = 1f
                applyPrimaryVolume()
                applySecondaryVolume()
                if (resumeOnAudioFocusGain) {
                    resumeOnAudioFocusGain = false
                    player.playWhenReady = true
                }
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                resumeOnAudioFocusGain = false
                audioFocusDuckFactor = 1f
                cancelCrossfade()
                isPausingForAudioFocus = true
                try {
                    player.playWhenReady = false
                } finally {
                    isPausingForAudioFocus = false
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                resumeOnAudioFocusGain = player.playWhenReady || isCrossfading
                isPausingForAudioFocus = true
                try {
                    player.playWhenReady = false
                    secondaryPlayer?.playWhenReady = false
                } finally {
                    isPausingForAudioFocus = false
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                audioFocusDuckFactor = 0.25f
                applyPrimaryVolume()
                applySecondaryVolume()
            }
        }
    }

    private fun applyPrimaryVolume() {
        if (::player.isInitialized && !player.isReleased) {
            player.volume = (effectiveVolume * audioFocusDuckFactor * primaryNormalizationFactor * primaryCrossfadeFactor)
                .coerceIn(0f, 1f)
        }
    }

    private fun applySecondaryVolume() {
        val sec = secondaryPlayer ?: return
        if (!sec.isReleased) {
            sec.volume = (effectiveVolume * audioFocusDuckFactor * secondaryNormalizationFactor * secondaryCrossfadeFactor)
                .coerceIn(0f, 1f)
        }
    }

    private val secondaryPlayerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            secondaryPlayer?.let { resolveSecondaryNormalization(it) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val failedId = secondaryPlayer?.currentMediaItem?.mediaId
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
                "Crossfade",
                "Secondary player error [${failedId ?: "?"}] (${error.errorCodeName}): ${error.cause?.message ?: error.message}"
            )
            cancelCrossfade()
        }
    }

    @Volatile
    private var isApplyingAutoMixParams = false
    @Volatile
    private var lastAutoMixAppliedParams: PlaybackParameters? = null
    @Volatile
    private var lastAutoMixAppliedAtMs: Long = 0L
    @Volatile
    private var autoMixUserBaseParams: PlaybackParameters? = null
    @Volatile
    private var lastAppliedParamsModified: Boolean? = null

    private fun isPlaybackParamsModified(params: PlaybackParameters): Boolean =
        kotlin.math.abs(params.speed - 1f) > 0.005f || kotlin.math.abs(params.pitch - 1f) > 0.005f

    private fun safePlaybackParams(speed: Float, pitch: Float): PlaybackParameters {
        val safeSpeed = if (speed.isFinite()) speed.coerceIn(0.25f, 2.0f) else 1f
        val safePitch = if (pitch.isFinite()) pitch.coerceIn(0.5f, 2.0f) else 1f
        // snap tiny floating point dust back to default so sonic stops pretending it needs to run
        if (kotlin.math.abs(safeSpeed - 1f) <= 0.005f && kotlin.math.abs(safePitch - 1f) <= 0.005f) {
            return PlaybackParameters.DEFAULT
        }
        return PlaybackParameters(safeSpeed, safePitch)
    }

    private fun playerStateName(state: Int): String = when (state) {
        Player.STATE_IDLE -> "IDLE"
        Player.STATE_BUFFERING -> "BUFFERING"
        Player.STATE_READY -> "READY"
        Player.STATE_ENDED -> "ENDED"
        else -> "UNKNOWN($state)"
    }

    private fun applyAutoMixPlaybackParams(
        targetPlayer: ExoPlayer,
        params: PlaybackParameters,
        label: String = "apply",
    ) {
        if (targetPlayer.isReleased) {
            DebugLogManager.logWarn("AutoMix", "Skipped param write ($label): player already released")
            return
        }
        val current = targetPlayer.playbackParameters
        if (kotlin.math.abs(current.speed - params.speed) <= 0.002f &&
            kotlin.math.abs(current.pitch - params.pitch) <= 0.002f
        ) {
            return
        }
        lastAutoMixAppliedParams = params
        lastAutoMixAppliedAtMs = SystemClock.elapsedRealtime()
        isApplyingAutoMixParams = true
        try {
            targetPlayer.playbackParameters = params
            DebugLogManager.logInfo(
                "AutoMix",
                "Applied params ($label) [${targetPlayer.currentMediaItem?.mediaId ?: "?"}] " +
                    "speed=${"%.3f".format(current.speed)}->${"%.3f".format(params.speed)} " +
                    "pitch=${"%.3f".format(current.pitch)}->${"%.3f".format(params.pitch)} " +
                    "pos=${targetPlayer.currentPosition}ms state=${playerStateName(targetPlayer.playbackState)} " +
                    "playing=${targetPlayer.isPlaying}"
            )
        } catch (e: Exception) {
            DebugLogManager.logError(
                "AutoMix",
                "Failed setting playbackParameters ($label) on [${targetPlayer.currentMediaItem?.mediaId ?: "?"}]: ${e.message}",
                e
            )
        } finally {
            isApplyingAutoMixParams = false
        }
    }

    private fun isFromAutoMixApply(params: PlaybackParameters): Boolean {
        if (isApplyingAutoMixParams) return true
        val last = lastAutoMixAppliedParams ?: return false
        val elapsed = SystemClock.elapsedRealtime() - lastAutoMixAppliedAtMs
        return elapsed in 0L..2_000L &&
            kotlin.math.abs(last.speed - params.speed) <= 0.005f &&
            kotlin.math.abs(last.pitch - params.pitch) <= 0.005f
    }

    // media3 1.5.1 + sonic on android 12 loves silently bricking the audio clock right when you stop touching it
    // so we poke the timeline gently, flush if it freezes, and rebuild the item if it still refuses to breathe
    private suspend fun recoverStalledAutoMixPlayer(
        targetPlayer: ExoPlayer,
        mediaId: String?,
        stuckPos: Long,
        reason: String,
        baseParams: PlaybackParameters = PlaybackParameters.DEFAULT,
    ): Boolean {
        if (this@MusicService.player !== targetPlayer ||
            targetPlayer.isReleased ||
            targetPlayer.currentMediaItem?.mediaId != mediaId
        ) {
            return false
        }
        val stateBefore = playerStateName(targetPlayer.playbackState)
        val params = targetPlayer.playbackParameters
        val resumePos = (stuckPos + 20L).coerceAtLeast(0L)
        DebugLogManager.logWarn(
            "AutoMix",
            "Stall detected ($reason) on [${mediaId ?: "?"}] at ${stuckPos}ms " +
                "(state=$stateBefore, playWhenReady=${targetPlayer.playWhenReady}, " +
                "isPlaying=${targetPlayer.isPlaying}, buf=${targetPlayer.bufferedPosition}ms, " +
                "speed=${"%.3f".format(params.speed)}, pitch=${"%.3f".format(params.pitch)}); running tier-1 flush"
        )
        try {
            // drop sonic back to neutral before flushing or this cursed android 12 sink just stays frozen forever
            applyAutoMixPlaybackParams(targetPlayer, baseParams, label = "tier1-reset")
            targetPlayer.pause()
            targetPlayer.seekTo(resumePos)
            targetPlayer.prepare()
            targetPlayer.playWhenReady = true
            targetPlayer.play()
        } catch (e: Exception) {
            DebugLogManager.logError("AutoMix", "Tier-1 stall recovery threw on [${mediaId ?: "?"}]", e)
        }

        delay(800L)
        if (this@MusicService.player !== targetPlayer ||
            targetPlayer.isReleased ||
            targetPlayer.currentMediaItem?.mediaId != mediaId ||
            !targetPlayer.playWhenReady
        ) {
            return false
        }
        val posAfterTier1 = targetPlayer.currentPosition
        if (kotlin.math.abs(posAfterTier1 - stuckPos) >= 20L && targetPlayer.playbackState == Player.STATE_READY) {
            DebugLogManager.logInfo(
                "AutoMix",
                "Tier-1 recovery unstuck [${mediaId ?: "?"}] (${stuckPos}ms -> ${posAfterTier1}ms)"
            )
            return true
        }

        // if sonic is truly possessed, nuke and replace the current media item at the same timestamp
        val idx = targetPlayer.currentMediaItemIndex
        val item = targetPlayer.currentMediaItem
        DebugLogManager.logError(
            "AutoMix",
            "Tier-1 recovery failed on [${mediaId ?: "?"}] (still at ${posAfterTier1}ms, " +
                "state=${playerStateName(targetPlayer.playbackState)}, isPlaying=${targetPlayer.isPlaying}, " +
                "buf=${targetPlayer.bufferedPosition}ms, speed=${"%.3f".format(targetPlayer.playbackParameters.speed)}, " +
                "pitch=${"%.3f".format(targetPlayer.playbackParameters.pitch)}); running tier-2 item reload"
        )
        if (item != null && idx in 0 until targetPlayer.mediaItemCount) {
            try {
                applyAutoMixPlaybackParams(targetPlayer, baseParams, label = "tier2-reset")
                targetPlayer.replaceMediaItem(idx, item)
                targetPlayer.seekTo(idx, resumePos)
                targetPlayer.prepare()
                targetPlayer.playWhenReady = true
                targetPlayer.play()
            } catch (e: Exception) {
                DebugLogManager.logError("AutoMix", "Tier-2 stall recovery threw on [${mediaId ?: "?"}]", e)
            }
            delay(1_000L)
            if (this@MusicService.player === targetPlayer &&
                !targetPlayer.isReleased &&
                targetPlayer.currentMediaItem?.mediaId == mediaId
            ) {
                val posAfterTier2 = targetPlayer.currentPosition
                if (kotlin.math.abs(posAfterTier2 - stuckPos) >= 20L) {
                    DebugLogManager.logInfo(
                        "AutoMix",
                        "Tier-2 recovery unstuck [${mediaId ?: "?"}] (${stuckPos}ms -> ${posAfterTier2}ms)"
                    )
                    return true
                }
                DebugLogManager.logError(
                    "AutoMix",
                    "Tier-2 recovery STILL stalled on [${mediaId ?: "?"}] at ${posAfterTier2}ms " +
                        "(state=${playerStateName(targetPlayer.playbackState)}, isPlaying=${targetPlayer.isPlaying}, " +
                        "buf=${targetPlayer.bufferedPosition}ms); running tier-3 player rebuild"
                )
            }
        }
        return rebuildStalledPrimaryPlayer(targetPlayer, mediaId, resumePos, baseParams)
    }

    private fun rebuildStalledPrimaryPlayer(
        oldPlayer: ExoPlayer,
        mediaId: String?,
        resumePosMs: Long,
        baseParams: PlaybackParameters,
    ): Boolean {
        if (this@MusicService.player !== oldPlayer || oldPlayer.isReleased) return false
        return try {
            val items = (0 until oldPlayer.mediaItemCount).map { oldPlayer.getMediaItemAt(it) }
            if (items.isEmpty()) return false
            val currentIdx = oldPlayer.currentMediaItemIndex.coerceIn(0, items.lastIndex)
            val repeatMode = oldPlayer.repeatMode
            val shuffleEnabled = oldPlayer.shuffleModeEnabled
            val shouldPlay = oldPlayer.playWhenReady

            val newPlayer = createExoPlayer()
            player = newPlayer

            oldPlayer.removeListener(this)
            oldPlayer.removeListener(primaryPlayerListener)
            oldPlayer.removeListener(sleepTimer)
            oldPlayer.removeAnalyticsListener(playbackStatsListener)

            newPlayer.addListener(this)
            newPlayer.addListener(primaryPlayerListener)
            newPlayer.addListener(sleepTimer)
            newPlayer.addAnalyticsListener(playbackStatsListener)

            sleepTimer.player = newPlayer
            try {
                (mediaSession as MediaSession).player = newPlayer
            } catch (e: Exception) {
                Timber.tag("AutoMix").e(e, "Tier-3 failed updating MediaSession player")
            }
            try {
                playerNotificationManager.setPlayer(newPlayer)
            } catch (e: Exception) {
                Timber.tag("AutoMix").e(e, "Tier-3 failed updating PlayerNotificationManager")
            }

            MusicVideoEngine.attach(newPlayer, this)
            equalizerManager.attachToAudioSession(newPlayer.audioSessionId)

            newPlayer.repeatMode = repeatMode
            newPlayer.shuffleModeEnabled = shuffleEnabled
            newPlayer.playbackParameters = baseParams
            newPlayer.setMediaItems(items, currentIdx, resumePosMs.coerceAtLeast(0L))
            newPlayer.pauseAtEndOfMediaItems = false
            applyPrimaryVolume()
            updateAudioOffload()
            newPlayer.prepare()
            if (shouldPlay) {
                newPlayer.playWhenReady = true
                newPlayer.play()
            }

            _playerFlow.value = null
            _playerFlow.value = newPlayer
            releaseExoPlayer(oldPlayer)
            updateNotification()
            DebugLogManager.logWarn(
                "AutoMix",
                "Tier-3 rebuilt primary ExoPlayer for [${mediaId ?: "?"}] at ${resumePosMs}ms " +
                    "(speed=${"%.3f".format(baseParams.speed)}, pitch=${"%.3f".format(baseParams.pitch)})"
            )
            true
        } catch (e: Exception) {
            DebugLogManager.logError("AutoMix", "Tier-3 player rebuild failed for [${mediaId ?: "?"}]", e)
            false
        }
    }

    private fun scheduleAutoMixStallWatchdog(targetPlayer: ExoPlayer, mediaId: String?) {
        autoMixPositionWatchdogJob?.cancel()
        autoMixPositionWatchdogJob = scope.launch {
            DebugLogManager.logInfo("AutoMix", "Post-restore watchdog armed for [${mediaId ?: "?"}]")
            val checkWindowsMs = listOf(350L, 850L, 1_100L)
            var recoveredOnce = false
            for (windowMs in checkWindowsMs) {
                delay(windowMs)
                if (this@MusicService.player !== targetPlayer ||
                    targetPlayer.isReleased ||
                    targetPlayer.currentMediaItem?.mediaId != mediaId ||
                    isCrossfading
                ) {
                    DebugLogManager.logInfo(
                        "AutoMix",
                        "Watchdog exiting for [${mediaId ?: "?"}] (playerChanged=${this@MusicService.player !== targetPlayer}, " +
                            "released=${targetPlayer.isReleased}, mediaId=${targetPlayer.currentMediaItem?.mediaId}, crossfading=$isCrossfading)"
                    )
                    return@launch
                }
                if (!targetPlayer.playWhenReady) {
                    DebugLogManager.logInfo("AutoMix", "Watchdog stopped for [${mediaId ?: "?"}]: paused by user/focus")
                    return@launch
                }
                val duration = targetPlayer.duration
                val posBefore = targetPlayer.currentPosition
                if (duration != C.TIME_UNSET && posBefore >= (duration - 350L).coerceAtLeast(0L)) {
                    return@launch
                }
                if (targetPlayer.playbackState != Player.STATE_READY) {
                    DebugLogManager.logWarn(
                        "AutoMix",
                        "Watchdog saw non-READY state=${playerStateName(targetPlayer.playbackState)} " +
                            "on [${mediaId ?: "?"}] at ${posBefore}ms (buf=${targetPlayer.bufferedPosition}ms)"
                    )
                    continue
                }
                delay(550L)
                if (this@MusicService.player !== targetPlayer ||
                    targetPlayer.isReleased ||
                    targetPlayer.currentMediaItem?.mediaId != mediaId ||
                    !targetPlayer.playWhenReady ||
                    isCrossfading
                ) {
                    return@launch
                }
                val posAfter = targetPlayer.currentPosition
                if (kotlin.math.abs(posAfter - posBefore) < 20L) {
                    if (!recoveredOnce) {
                        recoveredOnce = true
                        recoverStalledAutoMixPlayer(
                            targetPlayer = targetPlayer,
                            mediaId = mediaId,
                            stuckPos = posAfter,
                            reason = "post-restore clock frozen (${posBefore}ms -> ${posAfter}ms)",
                        )
                    } else {
                        DebugLogManager.logError(
                            "AutoMix",
                            "Post-restore clock froze again on [${mediaId ?: "?"}] at ${posAfter}ms after prior recovery"
                        )
                        return@launch
                    }
                }
            }
            DebugLogManager.logInfo(
                "AutoMix",
                "Post-restore watchdog finished cleanly for [${mediaId ?: "?"}] at ${targetPlayer.currentPosition}ms"
            )
        }
    }

    private fun updateAudioOffload() {
        if (!::player.isInitialized || player.isReleased) return
        val isVideo = currentMediaMetadata.value?.isVideo == true
        val wantOffload = dataStore.get(AudioOffload, false)
        val paramsModified = isPlaybackParamsModified(player.playbackParameters)
        player.setOffloadEnabled(wantOffload && !isVideo && crossfadeMs <= 0 && !autoMixEnabled && !paramsModified)
        secondaryPlayer?.let { sec ->
            if (!sec.isReleased) sec.setOffloadEnabled(false)
        }
    }

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        val fromAutoMix = isFromAutoMixApply(playbackParameters)
        if (!fromAutoMix && autoMixRestoreJob?.isActive == true) {
            DebugLogManager.logWarn(
                "AutoMix",
                "Restore cancelled by external playbackParameters change " +
                    "(speed=${"%.3f".format(playbackParameters.speed)}, pitch=${"%.3f".format(playbackParameters.pitch)}, " +
                    "lastApplied=${lastAutoMixAppliedParams?.let { "${"%.3f".format(it.speed)}/${"%.3f".format(it.pitch)}" } ?: "none"})"
            )
            autoMixRestoreJob?.cancel()
            autoMixRestoreJob = null
            autoMixPositionWatchdogJob?.cancel()
            autoMixPositionWatchdogJob = null
            autoMixUserBaseParams = null
        }
        val paramsModified = isPlaybackParamsModified(playbackParameters)
        // ExoPlayer delivers onPlaybackParametersChanged asynchronously after AutoMix writes.
        // Never toggle SkipSilence/AudioOffload on AutoMix callbacks (or mid-ramp/mid-crossfade),
        // because reconfiguring the AudioSink pipeline on the 1.0x boundary stalls playback.
        if (fromAutoMix || isCrossfading || autoMixRestoreJob?.isActive == true) {
            lastAppliedParamsModified = paramsModified
            return
        }
        if (lastParamsModifiedStateChanged(paramsModified)) {
            val isVideo = currentMediaMetadata.value?.isVideo == true
            mainHandler.post {
                if (!player.isReleased && !isCrossfading && autoMixRestoreJob?.isActive != true) {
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

        setupAudioFocusRequest()
        playbackStatsListener = PlaybackStatsListener(false, this@MusicService)
        player = createExoPlayer().apply {
            addListener(this@MusicService)
            addListener(primaryPlayerListener)
            sleepTimer = SleepTimer(scope, this)
            addListener(sleepTimer)
            addAnalyticsListener(playbackStatsListener)
        }
        _playerFlow.value = player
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

        playerVolume.collectLatest(scope) { vol ->
            effectiveVolume = vol.coerceIn(0f, 1f)
            applyPrimaryVolume()
            if (isCrossfading) {
                applySecondaryVolume()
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
            if (!isCrossfading && autoMixRestoreJob?.isActive != true && player.skipSilenceEnabled != enabled) {
                player.skipSilenceEnabled = enabled
            }
        }

        val crossfadeMsFlow = combine(
            dataStore.data.map { it[CrossfadeDurationMsKey] },
            dataStore.data.map { it[CrossfadeDurationKey] ?: 0 },
        ) { ms, seconds ->
            (ms ?: (seconds * 1000)).coerceIn(0, 12_000)
        }.distinctUntilChanged()

        dataStore.data
            .map { CrossfadeCurve.fromName(it[CrossfadeCurveKey]) }
            .distinctUntilChanged()
            .collectLatest(scope) { curve ->
                crossfadeCurve = curve
            }

        dataStore.data
            .map { it[CrossfadeGaplessKey] ?: true }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                crossfadeGapless = enabled
                scheduleCrossfade()
            }

        dataStore.data
            .map { it[CrossfadeManualSkipKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                crossfadeManualSkipEnabled = enabled
            }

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
            AutoMixEngine.updateUiState { it.copy(crossfadeMs = durationMs) }
            updateAudioOffload()
            if (crossfadeMs <= 0) {
                crossfadeTriggerJob?.cancel()
                crossfadeTriggerJob = null
                crossfadePrefetchJob?.cancel()
                crossfadePrefetchJob = null
                cancelCrossfade()
            } else {
                schedulePrefetchNextTrack()
                scheduleAutoMixAnalysis()
                scheduleCrossfade()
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
                autoMixPositionWatchdogJob?.cancel()
                autoMixPositionWatchdogJob = null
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
            audioNormalizationEnabled = normalizeAudio
            val loudness = format?.loudnessDb?.toFloat()
            val mediaId = currentMediaMetadata.value?.id
            if (mediaId != null && loudness != null) {
                trackLoudnessCache[mediaId] = loudness
            }
            val factor = if (normalizeAudio && loudness != null) {
                min(10f.pow(-loudness / 20f), 1f)
            } else {
                1f
            }
            normalizeFactor.value = factor
            primaryNormalizationFactor = factor
            applyPrimaryVolume()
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

        MusicVideoEngine.onQualityLabelChanged = { videoId, label ->
            playbackClients.update { map ->
                val prev = map[videoId] ?: PlaybackClientInfo()
                map + (videoId to prev.copy(videoQualityLabel = label))
            }
        }
        MusicVideoEngine.attach(player, this)
        var initialVideoQualityApplied = false
        dataStore.data
            .map { it[VideoQualityKey].toEnum(defaultValue = VideoQuality.AUTO) }
            .distinctUntilChanged()
            .collectLatest(scope) { quality ->
                MusicVideoEngine.setVideoQuality(quality, reload = initialVideoQualityApplied)
                initialVideoQualityApplied = true
            }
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
        val fallbackArtists = mediaMetadata.artists.ifEmpty {
            val details = playbackData?.videoDetails
            val author = details?.author?.trim()?.takeIf { it.isNotBlank() }
            if (details != null && author != null) {
                listOf(MediaMetadata.Artist(id = details.channelId.takeIf { it.isNotBlank() }, name = author))
            } else {
                emptyList()
            }
        }
        val effectiveMetadata = if (fallbackArtists.isNotEmpty() && mediaMetadata.artists.isEmpty()) {
            mediaMetadata.copy(artists = fallbackArtists)
        } else {
            mediaMetadata
        }
        val duration = song?.song?.duration?.takeIf { it != -1 }
            ?: effectiveMetadata.duration.takeIf { it != -1 }
            ?: (playbackData?.videoDetails ?: YTPlayerUtils.playerResponseForMetadata(mediaId)
                .getOrNull()?.videoDetails)?.lengthSeconds?.toInt()
            ?: -1
        database.query {
            if (song == null) {
                insert(effectiveMetadata.copy(duration = duration))
            } else {
                val updatedDuration = if (song.song.duration == -1 && duration != -1) duration else song.song.duration
                val updatedIsVideo = song.song.isVideo || effectiveMetadata.isVideo
                if (updatedDuration != song.song.duration || updatedIsVideo != song.song.isVideo) {
                    update(song.song.copy(duration = updatedDuration, isVideo = updatedIsVideo))
                }
                if (song.artists.isEmpty() && effectiveMetadata.artists.isNotEmpty()) {
                    insert(effectiveMetadata.copy(duration = updatedDuration))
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
        cancelCrossfade()
        MusicVideoEngine.resetForNewQueue()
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
                items.addAll(initialStatus.items.drop(1))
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

    private fun createExoPlayer(): ExoPlayer {
        val wantOffload = dataStore.get(AudioOffload, false) &&
            currentMediaMetadata.value?.isVideo != true &&
            crossfadeMs <= 0 &&
            !autoMixEnabled
        return ExoPlayer.Builder(this)
            .setMediaSourceFactory(createMediaSourceFactory())
            .setRenderersFactory(createRenderersFactory())
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(25_000, 50_000, 350, 1_000)
                    .setPrioritizeTimeOverSizeThresholds(true)
                    .build()
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            // Service owns AudioManager focus centrally so a secondary crossfade player
            // never steals focus from (or pauses) the outgoing player mid-fade.
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ false,
            )
            .setSeekBackIncrementMs(5000)
            .setSeekForwardIncrementMs(5000)
            .build()
            .apply {
                setSeekParameters(SeekParameters.EXACT)
                setOffloadEnabled(wantOffload)
                skipSilenceEnabled = currentMediaMetadata.value?.isVideo != true &&
                    dataStore.get(SkipSilenceKey, false)
            }
    }

    private fun releaseExoPlayer(targetPlayer: ExoPlayer) {
        if (!targetPlayer.isReleased) {
            targetPlayer.release()
        }
    }

    private fun resolveSecondaryNormalization(targetPlayer: ExoPlayer) {
        val currentMediaId = targetPlayer.currentMediaItem?.mediaId
        secondaryNormalizationJob?.cancel()
        secondaryNormalizationJob = null

        if (!audioNormalizationEnabled || currentMediaId == null) {
            secondaryNormalizationFactor = 1f
            applySecondaryVolume()
            return
        }

        val cachedLoudness = trackLoudnessCache[currentMediaId]
        if (cachedLoudness != null) {
            secondaryNormalizationFactor = min(10f.pow(-cachedLoudness / 20f), 1f)
            applySecondaryVolume()
            return
        }

        secondaryNormalizationFactor = 1f
        applySecondaryVolume()

        secondaryNormalizationJob = scope.launch {
            try {
                val format = withContext(Dispatchers.IO) {
                    database.format(currentMediaId).firstOrNull()
                }
                val resolvedLoudness = format?.loudnessDb?.toFloat()
                if (resolvedLoudness != null) {
                    trackLoudnessCache[currentMediaId] = resolvedLoudness
                }
                if (secondaryPlayer !== targetPlayer || targetPlayer.currentMediaItem?.mediaId != currentMediaId) {
                    return@launch
                }
                secondaryNormalizationFactor = if (audioNormalizationEnabled && resolvedLoudness != null) {
                    min(10f.pow(-resolvedLoudness / 20f), 1f)
                } else {
                    1f
                }
                applySecondaryVolume()
            } catch (e: Exception) {
                if (e !is kotlinx.coroutines.CancellationException) {
                    Timber.tag("Crossfade").w(e, "Failed resolving normalization for $currentMediaId")
                }
            }
        }
    }

    private fun maybeLoadMore(reason: Int) {
        val q = queueBoard.getCurrentQueue()
        val songId = q?.playlistId
        if (dataStore.get(AutoLoadMoreKey, true) &&
            reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
            player.mediaItemCount - player.currentMediaItemIndex <= 5 &&
            songId != null
        ) {
            scope.launch(SilentHandler) {
                val mediaItems = YouTubeQueue(WatchEndpoint(songId)).nextPage()
                if (!player.isReleased && player.playbackState != STATE_IDLE) {
                    queueBoard.enqueueEnd(mediaItems.drop(1), this@MusicService, isRadio = true)
                }
            }
        }
    }

    private val primaryPlayerListener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            super.onPlayerError(error)

            // Wait for reconnection on network errors
            val isConnectionError = (error.cause?.cause is PlaybackException)
                && (error.cause?.cause as PlaybackException).errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
            if (!isNetworkConnected.value || isConnectionError) {
                waitOnNetworkError()
                return
            }

            var currentCause: Throwable? = error
            var isHttp403 = false
            var isCacheException = false
            var isStreamResolveFailure = false
            while (currentCause != null) {
                val msg = currentCause.message
                if ((currentCause as? HttpDataSource.InvalidResponseCodeException)?.responseCode == 403 ||
                    msg?.contains("403") == true) {
                    isHttp403 = true
                }
                if (currentCause is Cache.CacheException ||
                    msg?.contains("cache", ignoreCase = true) == true ||
                    msg?.contains("corrupt", ignoreCase = true) == true) {
                    isCacheException = true
                }
                if (currentCause is com.metrolist.innertubex.extraction.StreamResolveException ||
                    msg?.contains("UNPLAYABLE", ignoreCase = true) == true ||
                    msg?.contains("The page needs to be reloaded", ignoreCase = true) == true ||
                    msg?.contains("LOGIN_REQUIRED", ignoreCase = true) == true ||
                    msg?.contains("no playable stream", ignoreCase = true) == true) {
                    isStreamResolveFailure = true
                }
                currentCause = currentCause.cause
            }

            val currentMediaItem = player.currentMediaItem
            val mediaId = currentMediaItem?.mediaId
            if (isStreamResolveFailure && !isHttp403) {
                DebugLogManager.logWarn(
                    "MusicService",
                    "Unplayable track [${mediaId ?: "none"}], skipping without retry loop: ${error.cause?.message ?: error.message}"
                )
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

            val isRecovering = isCacheOrStreamError && currentMediaItem != null && consecutivePlaybackErr < MAX_CONSECUTIVE_ERR
            if (isRecovering) {
                DebugLogManager.logWarn(
                    "MusicService",
                    "Recovering audio playback [${mediaId ?: "none"}] code=${error.errorCode} (${error.errorCodeName}): ${error.cause?.message ?: error.message}"
                )
            } else {
                DebugLogManager.logError(
                    "MusicService",
                    "Playback error [${mediaId ?: "none"}] code=${error.errorCode} (${error.errorCodeName}): ${error.message}",
                    error
                )
            }

            if (isCacheOrStreamError) {
                if (mediaId != null) {
                    songUrlCache.remove(mediaId)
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
                    YTPlayerUtils.markLastAudioClientFailed(mediaId)
                    scope.launch(Dispatchers.IO) {
                        TubeXPlayer.refreshAfterStreamRejection()
                    }
                }

                if (currentMediaItem != null && consecutivePlaybackErr < MAX_CONSECUTIVE_ERR) {
                    consecutivePlaybackErr++

                    if (hasCachedData || isCacheException || isCorruptionOrMalformedError) {
                        Toast.makeText(
                            this@MusicService,
                            "Cache corrupted/incomplete, re-fetching... ($consecutivePlaybackErr/$MAX_CONSECUTIVE_ERR)",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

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
                schedulePrefetchNextTrack()
                scheduleAutoMixAnalysis()
                scheduleCrossfade()
            } else if (playbackState == STATE_IDLE && !isCrossfading) {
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
                if (isCrossfading) {
                    cancelCrossfade()
                }
                scheduleCrossfade()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            super.onMediaItemTransition(mediaItem, reason)
            // Any transition on the primary player is a non-swap jump (user skip, natural end
            // when crossfade didn't run, or repeat), so clear any stray crossfade state.
            if (isCrossfading || secondaryPlayer != null) {
                cancelCrossfade()
            }
            val newMediaId = mediaItem?.mediaId
            if (newMediaId != null && mediaItem != null) {
                val title = mediaItem.mediaMetadata.title?.toString()
                val artist = mediaItem.mediaMetadata.artist?.toString()
                if (!title.isNullOrBlank()) {
                    trackTitleArtistCache[newMediaId] = (title to artist.orEmpty())
                }
            }
            val isVideoEnabled = MusicVideoEngine.applyVideoPreference(mediaItem?.metadata)?.isVideo == true
            if (isVideoEnabled && newMediaId != null && !newMediaId.startsWith("LA")) {
                MusicVideoEngine.prewarm(newMediaId)
            }
            if (newMediaId != lastTransitionMediaId || reason != Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
                consecutivePlaybackErr = 0
            }
            lastTransitionMediaId = newMediaId
            player.setSeekParameters(SeekParameters.EXACT)
            val wantSkip = !isVideoEnabled && dataStore.get(SkipSilenceKey, false)
            if (player.skipSilenceEnabled != wantSkip) {
                player.skipSilenceEnabled = wantSkip
            }
            updateAudioOffload()

            maybeLoadMore(reason)

            // Loop back to beginning of queue when shuffle AND repeat all
            val shouldReshuffle = player.currentMediaItemIndex == 0 &&
                lastMediaItemIndex == player.mediaItemCount - 1 &&
                (reason == MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == MEDIA_ITEM_TRANSITION_REASON_SEEK) &&
                isShuffleEnabled.value && player.repeatMode == REPEAT_MODE_ALL

            if (shouldReshuffle) {
                mainHandler.post {
                    if (!player.isReleased) {
                        queueBoard.shuffleCurrent(this@MusicService, false)
                        queueBoard.setCurrQueue(this@MusicService)
                        updateNotification()
                    }
                }
            }
            lastMediaItemIndex = player.currentMediaItemIndex

            updateNotification()
            queueBoard.setCurrQueuePosIndex(player.currentMediaItemIndex)
            queueTitle = queueBoard.getCurrentQueue()?.title

            schedulePrefetchNextTrack()
            scheduleAutoMixAnalysis()
            scheduleCrossfade()
        }
    }

    fun cancelCrossfadeIfActive() = cancelCrossfade()

    private fun cancelCrossfade() {
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        crossfadePrefetchJob?.cancel()
        crossfadePrefetchJob = null
        val jobToCancel = crossfadeJob
        crossfadeJob = null
        jobToCancel?.cancel()
        secondaryNormalizationJob?.cancel()
        secondaryNormalizationJob = null

        val hadRestore = autoMixRestoreJob?.isActive == true
        if (hadRestore) {
            DebugLogManager.logInfo("AutoMix", "cancelCrossfade cancelled active restore job")
        }
        autoMixRestoreJob?.cancel()
        autoMixRestoreJob = null
        autoMixPositionWatchdogJob?.cancel()
        autoMixPositionWatchdogJob = null
        val savedBase = autoMixUserBaseParams
        autoMixUserBaseParams = null

        val secToRelease = secondaryPlayer
        secondaryPlayer = null
        if (secToRelease != null) {
            try {
                secToRelease.removeListener(secondaryPlayerListener)
                secToRelease.stop()
                secToRelease.clearMediaItems()
                releaseExoPlayer(secToRelease)
            } catch (_: Exception) {}
        }

        val fadingToRelease = fadingPlayer
        fadingPlayer = null
        if (fadingToRelease != null) {
            try {
                fadingToRelease.stop()
                fadingToRelease.clearMediaItems()
                releaseExoPlayer(fadingToRelease)
            } catch (_: Exception) {}
        }

        isCrossfading = false
        _isCrossfadingFlow.value = false
        primaryCrossfadeFactor = 1f
        secondaryCrossfadeFactor = 0f
        secondaryNormalizationFactor = 1f
        crossfadeState.value = CrossfadeTransitionState()
        AutoMixEngine.updateUiState {
            it.copy(
                isTransitionActive = false,
                activeAppliedPlan = null,
                livePhase = "Standby",
                liveProgress = 0f,
            )
        }
        if (::player.isInitialized && !player.isReleased) {
            player.pauseAtEndOfMediaItems = false
            applyPrimaryVolume()
            if (hadRestore && savedBase != null) {
                applyAutoMixPlaybackParams(player, safePlaybackParams(savedBase.speed, savedBase.pitch))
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

    private fun scheduleCrossfade() {
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        crossfadePrefetchJob?.cancel()
        crossfadePrefetchJob = null
        if (!::player.isInitialized || player.isReleased) return
        if (isCrossfading) return
        if (crossfadeMs <= 0) return
        val duration = player.duration
        if (duration == C.TIME_UNSET || duration <= crossfadeMs.toLong()) return
        val currentItem = player.currentMediaItem ?: return
        if (currentItem.isVideoItem) return
        val hasNext = player.nextMediaItemIndex != C.INDEX_UNSET || player.repeatMode == REPEAT_MODE_ONE
        if (!hasNext) return
        if (crossfadeGapless && player.repeatMode != REPEAT_MODE_ONE && isNextItemGapless()) return
        if (sleepTimer.pauseWhenSongEnd) return

        val nextIdx = if (player.repeatMode == REPEAT_MODE_ONE) player.currentMediaItemIndex else player.nextMediaItemIndex
        if (nextIdx != C.INDEX_UNSET && nextIdx in 0 until player.mediaItemCount) {
            if (player.getMediaItemAt(nextIdx).isVideoItem) return
        }

        val fadeMs = crossfadeMs.toLong().coerceIn(300L, 12_000L)
        val triggerTime = duration - fadeMs
        val currentPos = player.currentPosition.coerceAtLeast(0L)
        val delayMs = triggerTime - currentPos
        val prefetchDelayMs = (triggerTime - 15_000L) - currentPos
        val targetMediaId = currentItem.mediaId

        if (prefetchDelayMs > 0L) {
            crossfadePrefetchJob = scope.launch {
                delay(prefetchDelayMs)
                if (isActive && !player.isReleased && player.currentMediaItem?.mediaId == targetMediaId) {
                    schedulePrefetchNextTrack()
                }
            }
        } else {
            schedulePrefetchNextTrack()
        }

        if (delayMs <= 0L) {
            if (player.isPlaying && currentPos < duration - 400L && !sleepTimer.pauseWhenSongEnd) {
                startCrossfade(CrossfadeTrigger.AUTO)
            }
            return
        }

        crossfadeTriggerJob = scope.launch {
            delay(delayMs)
            if (isActive &&
                !player.isReleased &&
                player.isPlaying &&
                player.currentMediaItem?.mediaId == targetMediaId &&
                !sleepTimer.pauseWhenSongEnd
            ) {
                startCrossfade(CrossfadeTrigger.AUTO)
            }
        }
    }

    private fun isNextItemGapless(): Boolean {
        val current = player.currentMediaItem?.mediaMetadata ?: return false
        val nextIndex = player.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET || nextIndex !in 0 until player.mediaItemCount) return false
        val next = player.getMediaItemAt(nextIndex).mediaMetadata
        return !current.albumTitle.isNullOrBlank() && current.albumTitle == next.albumTitle
    }

    private fun startCrossfade(trigger: CrossfadeTrigger = CrossfadeTrigger.AUTO) {
        if (isCrossfading || secondaryPlayer != null) return
        if (player.isReleased) return

        val savedRepeatMode = player.repeatMode
        val targetIndex = when {
            trigger == CrossfadeTrigger.AUTO && savedRepeatMode == REPEAT_MODE_ONE -> player.currentMediaItemIndex
            else -> player.nextMediaItemIndex
        }
        if (targetIndex == C.INDEX_UNSET || targetIndex !in 0 until player.mediaItemCount) return

        val outgoingItem = player.currentMediaItem ?: return
        val nextItem = player.getMediaItemAt(targetIndex)
        if (outgoingItem.isVideoItem || nextItem.isVideoItem) return

        val baseParams = safePlaybackParams(
            player.playbackParameters.speed,
            player.playbackParameters.pitch,
        )
        val autoMixPlan = if (autoMixEnabled) {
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

        val secPlayer = createExoPlayer()
        secondaryPlayer = secPlayer
        secPlayer.addListener(secondaryPlayerListener)

        val itemCount = player.mediaItemCount
        val items = ArrayList<MediaItem>(itemCount)
        for (i in 0 until itemCount) {
            items.add(player.getMediaItemAt(i))
        }

        secPlayer.setMediaItems(items, targetIndex, 0L)
        secPlayer.volume = 0f
        secPlayer.repeatMode = savedRepeatMode
        if (autoMixPlan.hasAdjustment) {
            secPlayer.skipSilenceEnabled = false
        }
        applyAutoMixPlaybackParams(secPlayer, entryParams, label = "auto-entry")
        secPlayer.prepare()
        secPlayer.playWhenReady = true

        performCrossfadeSwap(
            trigger = trigger,
            autoMixPlan = autoMixPlan,
            baseParams = baseParams,
            entryParams = entryParams,
        )
    }

    fun manualSkipToNextWithCrossfade(): Boolean {
        if (crossfadeMs <= 0 || !crossfadeManualSkipEnabled) return false
        if (isCrossfading || secondaryPlayer != null) return false
        if (player.isReleased) return false
        if (player.nextMediaItemIndex == C.INDEX_UNSET) return false
        if (player.duration == C.TIME_UNSET) return false
        if (crossfadeGapless && isNextItemGapless()) return false
        if (!player.isPlaying) return false

        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        crossfadePrefetchJob?.cancel()
        crossfadePrefetchJob = null
        startCrossfade(CrossfadeTrigger.MANUAL_NEXT)
        return isCrossfading
    }

    fun manualSkipToPreviousWithCrossfade(): Boolean {
        cancelCrossfade()
        return false
    }

    fun manualSeekToIndexWithCrossfade(targetIndex: Int): Boolean {
        if (crossfadeMs <= 0 || !crossfadeManualSkipEnabled) return false
        if (isCrossfading || secondaryPlayer != null) return false
        if (player.isReleased) return false
        if (targetIndex !in 0 until player.mediaItemCount) return false
        if (targetIndex == player.currentMediaItemIndex) return false
        if (player.duration == C.TIME_UNSET) return false
        if (!player.isPlaying) return false

        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        crossfadePrefetchJob?.cancel()
        crossfadePrefetchJob = null
        startCrossfadeToIndex(targetIndex)
        return isCrossfading
    }

    private fun startCrossfadeToIndex(targetIndex: Int) {
        if (isCrossfading || secondaryPlayer != null) return
        if (targetIndex !in 0 until player.mediaItemCount) return
        val outgoingItem = player.currentMediaItem ?: return
        val nextItem = player.getMediaItemAt(targetIndex)
        if (outgoingItem.isVideoItem || nextItem.isVideoItem) return

        val savedRepeatMode = player.repeatMode
        val baseParams = safePlaybackParams(
            player.playbackParameters.speed,
            player.playbackParameters.pitch,
        )
        val autoMixPlan = if (autoMixEnabled) {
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

        val secPlayer = createExoPlayer()
        secondaryPlayer = secPlayer
        secPlayer.addListener(secondaryPlayerListener)

        val itemCount = player.mediaItemCount
        val items = ArrayList<MediaItem>(itemCount)
        for (i in 0 until itemCount) {
            items.add(player.getMediaItemAt(i))
        }

        secPlayer.setMediaItems(items, targetIndex, 0L)
        secPlayer.volume = 0f
        secPlayer.repeatMode = savedRepeatMode
        if (autoMixPlan.hasAdjustment) {
            secPlayer.skipSilenceEnabled = false
        }
        applyAutoMixPlaybackParams(secPlayer, entryParams, label = "entry")
        secPlayer.prepare()
        secPlayer.playWhenReady = true

        performCrossfadeSwap(
            trigger = CrossfadeTrigger.MANUAL_NEXT,
            autoMixPlan = autoMixPlan,
            baseParams = baseParams,
            entryParams = entryParams,
        )
    }

    private fun performCrossfadeSwap(
        trigger: CrossfadeTrigger = CrossfadeTrigger.AUTO,
        autoMixPlan: AutoMixPlan = AutoMixPlan(),
        baseParams: PlaybackParameters = PlaybackParameters.DEFAULT,
        entryParams: PlaybackParameters = PlaybackParameters.DEFAULT,
    ) {
        val nextPlayer = secondaryPlayer ?: return
        val currentPlayer = player
        val outgoingMeta = currentPlayer.currentMetadata ?: currentMediaMetadata.value
        val incomingMeta = nextPlayer.currentMetadata

        // Start incoming player silently and resolve its loudness normalization before fade-in
        primaryCrossfadeFactor = 1f
        secondaryCrossfadeFactor = 0f
        applyPrimaryVolume()
        applySecondaryVolume()
        resolveSecondaryNormalization(nextPlayer)

        isCrossfading = true
        _isCrossfadingFlow.value = true
        crossfadeState.value = CrossfadeTransitionState(
            isActive = true,
            progress = 0f,
            outgoingMetadata = outgoingMeta,
            incomingMetadata = incomingMeta,
            autoMixActive = autoMixPlan.hasAdjustment,
        )

        currentPlayer.pauseAtEndOfMediaItems = true

        // Mirror user-initiated play/pause from outgoing player onto incoming player
        val playPauseListener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (isCrossfading && secondaryPlayer === nextPlayer &&
                    reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST
                ) {
                    nextPlayer.playWhenReady = playWhenReady
                }
            }
        }
        currentPlayer.addListener(playPauseListener)

        val entryStForGraph = (12.0 * kotlin.math.ln(entryParams.pitch.toDouble().coerceAtLeast(0.01)) / kotlin.math.ln(2.0)).toFloat()
        if (autoMixEnabled) {
            autoMixUserBaseParams = baseParams
            val appliedSummary = autoMixPlan.formatCompactSummary()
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
                    livePitchSemitones = entryStForGraph,
                    liveSpeedMultiplier = entryParams.speed,
                    liveBpm = entryBpm,
                    detailMessage = appliedSummary,
                )
            }
            AutoMixEngine.recordTransitionPoint(
                AutoMixTransitionPoint(
                    progress = 0f,
                    bpm = entryBpm,
                    pitchSemitones = entryStForGraph,
                    speedMultiplier = entryParams.speed,
                    phase = "Blend",
                ),
                reset = true,
            )
        }

        crossfadeJob?.cancel()
        crossfadeJob = scope.launch {
            val configuredDurationMs = crossfadeMs.toLong().coerceIn(300L, 12_000L)
            try {
                // Wait until incoming player is buffered and ready before fading out outgoing,
                // preventing Song A from fading into silence or Song B bursting in mid-curve.
                val waitStartMs = SystemClock.elapsedRealtime()
                val maxWaitMs = if (trigger == CrossfadeTrigger.AUTO && currentPlayer.duration != C.TIME_UNSET) {
                    (currentPlayer.duration - currentPlayer.currentPosition - 400L).coerceIn(0L, 4_000L)
                } else {
                    4_000L
                }
                while (
                    isActive &&
                    secondaryPlayer === nextPlayer &&
                    nextPlayer.playbackState != Player.STATE_READY &&
                    nextPlayer.playbackState != STATE_IDLE &&
                    currentPlayer.playbackState != Player.STATE_ENDED
                ) {
                    if (SystemClock.elapsedRealtime() - waitStartMs >= maxWaitMs) {
                        break
                    }
                    if (trigger == CrossfadeTrigger.AUTO &&
                        currentPlayer.duration != C.TIME_UNSET &&
                        currentPlayer.currentPosition >= (currentPlayer.duration - 350L).coerceAtLeast(0L)
                    ) {
                        break
                    }
                    delay(25L)
                }

                if (!isActive || secondaryPlayer !== nextPlayer) {
                    return@launch
                }

                if (nextPlayer.playbackState != Player.STATE_READY) {
                    DebugLogManager.logWarn(
                        "Crossfade",
                        "Incoming track not ready after wait (state=${nextPlayer.playbackState}); aborting fade"
                    )
                    cancelCrossfade()
                    return@launch
                }

                // Re-sync fade duration to the remaining tail after buffering on AUTO transitions
                val effectiveDurationMs = if (trigger == CrossfadeTrigger.AUTO && currentPlayer.duration != C.TIME_UNSET) {
                    val remaining = currentPlayer.duration - currentPlayer.currentPosition
                    remaining.coerceIn(300L, configuredDurationMs)
                } else {
                    configuredDurationMs
                }

                val activeCurve = crossfadeCurve
                var activeElapsedMs = 0L
                var lastTickAtMs = SystemClock.elapsedRealtime()
                var lastGraphEmitMs = 0L

                while (isActive && secondaryPlayer === nextPlayer) {
                    while (!currentPlayer.playWhenReady && !nextPlayer.playWhenReady &&
                        isActive &&
                        secondaryPlayer === nextPlayer &&
                        currentPlayer.playbackState != Player.STATE_ENDED
                    ) {
                        delay(80L)
                        lastTickAtMs = SystemClock.elapsedRealtime()
                    }

                    if (!isActive || secondaryPlayer !== nextPlayer) {
                        return@launch
                    }

                    // If outgoing track reached the end, finalize cleanly onto the incoming player
                    if (currentPlayer.playbackState == Player.STATE_ENDED ||
                        (!currentPlayer.isPlaying && currentPlayer.duration != C.TIME_UNSET &&
                            currentPlayer.currentPosition >= (currentPlayer.duration - 250L).coerceAtLeast(0L))
                    ) {
                        DebugLogManager.logInfo(
                            "Crossfade",
                            "Outgoing track finished at ${activeElapsedMs}ms, promoting incoming player"
                        )
                        break
                    }

                    val nowMs = SystemClock.elapsedRealtime()
                    activeElapsedMs += (nowMs - lastTickAtMs).coerceAtLeast(0L)
                    lastTickAtMs = nowMs

                    val progress = (activeElapsedMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
                    primaryCrossfadeFactor = activeCurve.fadeOut(progress)
                    secondaryCrossfadeFactor = activeCurve.fadeIn(progress)
                    applyPrimaryVolume()
                    applySecondaryVolume()
                    crossfadeState.value = CrossfadeTransitionState(
                        isActive = true,
                        progress = progress,
                        outgoingMetadata = outgoingMeta,
                        incomingMetadata = incomingMeta,
                        autoMixActive = autoMixPlan.hasAdjustment,
                    )

                    if (autoMixEnabled && (activeElapsedMs - lastGraphEmitMs >= 120L || progress >= 1f)) {
                        lastGraphEmitMs = activeElapsedMs
                        val blendProgress = (progress * 0.45f).coerceIn(0f, 0.45f)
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

                    if (progress >= 1f) {
                        break
                    }
                    delay(33L)
                }

                if (secondaryPlayer === nextPlayer) {
                    currentPlayer.removeListener(playPauseListener)
                    finalizeCrossfadeSwap(
                        oldPlayer = currentPlayer,
                        newPlayer = nextPlayer,
                        autoMixPlan = autoMixPlan,
                        baseParams = baseParams,
                        entryParams = entryParams,
                    )
                }
            } catch (e: Exception) {
                if (e !is kotlinx.coroutines.CancellationException) {
                    Timber.tag("Crossfade").e(e, "Error during crossfade swap")
                    cancelCrossfade()
                }
            } finally {
                if (!currentPlayer.isReleased) {
                    currentPlayer.removeListener(playPauseListener)
                }
            }
        }
    }

    private fun finalizeCrossfadeSwap(
        oldPlayer: ExoPlayer,
        newPlayer: ExoPlayer,
        autoMixPlan: AutoMixPlan,
        baseParams: PlaybackParameters,
        entryParams: PlaybackParameters,
    ) {
        val incomingMeta = newPlayer.currentMetadata
        val incomingId = newPlayer.currentMediaItem?.mediaId
        val shouldKeepPlaying = oldPlayer.playWhenReady || newPlayer.playWhenReady
        DebugLogManager.logInfo(
            "Crossfade",
            "Swapping primary player to [${incomingId ?: "?"}] (${incomingMeta?.title})"
        )

        fadingPlayer = oldPlayer
        player = newPlayer
        secondaryPlayer = null
        crossfadeJob = null

        primaryNormalizationFactor = secondaryNormalizationFactor
        normalizeFactor.value = primaryNormalizationFactor
        secondaryNormalizationFactor = 1f
        primaryCrossfadeFactor = 1f
        secondaryCrossfadeFactor = 0f

        oldPlayer.removeListener(this)
        oldPlayer.removeListener(primaryPlayerListener)
        oldPlayer.removeListener(sleepTimer)
        oldPlayer.removeAnalyticsListener(playbackStatsListener)

        newPlayer.removeListener(secondaryPlayerListener)
        newPlayer.addListener(this)
        newPlayer.addListener(primaryPlayerListener)
        newPlayer.addListener(sleepTimer)
        newPlayer.addAnalyticsListener(playbackStatsListener)

        sleepTimer.player = player

        try {
            (mediaSession as MediaSession).player = player
        } catch (e: Exception) {
            Timber.tag("Crossfade").e(e, "Failed to swap player in MediaSession")
        }
        try {
            playerNotificationManager.setPlayer(player)
        } catch (e: Exception) {
            Timber.tag("Crossfade").e(e, "Failed to swap player in PlayerNotificationManager")
        }

        MusicVideoEngine.attach(player, this)
        equalizerManager.attachToAudioSession(player.audioSessionId)

        lastMediaItemIndex = player.currentMediaItemIndex
        lastTransitionMediaId = incomingId
        queueBoard.setCurrQueuePosIndex(player.currentMediaItemIndex)
        queueTitle = queueBoard.getCurrentQueue()?.title
        currentMediaMetadata.value = MusicVideoEngine.applyVideoPreference(incomingMeta)

        try {
            applyPrimaryVolume()
            player.pauseAtEndOfMediaItems = false
            val isVideoEnabled = currentMediaMetadata.value?.isVideo == true
            val wantSkip = !isVideoEnabled && !autoMixPlan.hasAdjustment && dataStore.get(SkipSilenceKey, false)
            if (player.skipSilenceEnabled != wantSkip) {
                player.skipSilenceEnabled = wantSkip
            }
            updateAudioOffload()
            if (shouldKeepPlaying) {
                player.playWhenReady = true
                player.play()
            }
        } catch (_: Exception) {}

        // Emit new player BEFORE releasing oldPlayer so PlayerConnection re-attaches seamlessly
        _playerFlow.value = null
        _playerFlow.value = player

        cleanupCrossfade()

        updateNotification()
        scheduleCrossfade()
        maybeLoadMore(MEDIA_ITEM_TRANSITION_REASON_AUTO)
        schedulePrefetchNextTrack()
        scheduleAutoMixAnalysis()
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }

        // Gradually glide Auto-Mix speed/pitch back to the user's base parameters on the promoted player.
        // Instead of slamming SonicAudioProcessor with 2-3 huge jumps over 3s, scale the ramp duration
        // to the actual delta (7-14s) with a smooth cosine ease-in-out curve and tiny capped micro-steps.
        autoMixPositionWatchdogJob?.cancel()
        autoMixPositionWatchdogJob = null
        if (autoMixPlan.hasAdjustment && !player.isReleased) {
            val promotedPlayer = player
            val finalBaseParams = safePlaybackParams(baseParams.speed, baseParams.pitch)
            val totalSpeedDelta = kotlin.math.abs(finalBaseParams.speed - entryParams.speed)
            val totalPitchDelta = kotlin.math.abs(finalBaseParams.pitch - entryParams.pitch)
            val maxDelta = maxOf(totalSpeedDelta, totalPitchDelta)
            // scale ramp length to how big the shift actually is so steep shifts stop choking sonic
            val restoreDurationMs = ((maxDelta / 0.010f) * 800f).toLong().coerceIn(7_000L, 14_000L)
            val tickMs = 200L
            val visualSteps = (restoreDurationMs / tickMs).toInt().coerceIn(35, 70)
            DebugLogManager.logInfo(
                "AutoMix",
                "Starting gradual restore on [${incomingId ?: "?"}] (${incomingMeta?.title ?: "?"}): " +
                    "entry=${"%.3f".format(entryParams.speed)}/${"%.3f".format(entryParams.pitch)} -> " +
                    "base=${"%.3f".format(finalBaseParams.speed)}/${"%.3f".format(finalBaseParams.pitch)} " +
                    "duration=${restoreDurationMs}ms steps=$visualSteps " +
                    "pos=${promotedPlayer.currentPosition}ms state=${playerStateName(promotedPlayer.playbackState)} " +
                    "playWhenReady=${promotedPlayer.playWhenReady}"
            )
            autoMixRestoreJob?.cancel()
            autoMixRestoreJob = scope.launch {
                // brief breath after player swap, then feather gently every ~900ms so sonic stops wedging on android 12
                val settleDelayMs = 600L
                val minAudioWriteGapMs = 900L
                val maxSpeedStep = 0.015f
                val maxPitchStep = 0.015f
                val minAudioWriteDelta = 0.012f
                var lastAppliedSpeed = entryParams.speed
                var lastAppliedPitch = entryParams.pitch
                var lastApplyTimeMs = SystemClock.elapsedRealtime() + settleDelayMs
                var restoredFinalParams = false
                var audioWritesCount = 0
                var lastObservedPosMs = promotedPlayer.currentPosition
                var lastProgressAtMs = SystemClock.elapsedRealtime()
                var midRampRecoveryAttempted = false
                var exitReason = "completed"
                try {
                    for (s in 1..visualSteps) {
                        while (
                            isActive &&
                            this@MusicService.player === promotedPlayer &&
                            !promotedPlayer.isReleased &&
                            promotedPlayer.currentMediaItem?.mediaId == incomingId &&
                            promotedPlayer.playbackState != STATE_IDLE &&
                            promotedPlayer.playbackState != Player.STATE_ENDED &&
                            (!promotedPlayer.playWhenReady || promotedPlayer.playbackState == Player.STATE_BUFFERING)
                        ) {
                            lastProgressAtMs = SystemClock.elapsedRealtime()
                            delay(80L)
                        }
                        if (!isActive) {
                            exitReason = "coroutine cancelled"
                            break
                        }
                        if (this@MusicService.player !== promotedPlayer) {
                            exitReason = "primary player swapped away"
                            break
                        }
                        if (promotedPlayer.isReleased) {
                            exitReason = "player released"
                            break
                        }
                        if (promotedPlayer.currentMediaItem?.mediaId != incomingId) {
                            exitReason = "mediaId changed to ${promotedPlayer.currentMediaItem?.mediaId ?: "null"}"
                            break
                        }
                        if (promotedPlayer.playbackState == STATE_IDLE || promotedPlayer.playbackState == Player.STATE_ENDED) {
                            exitReason = "unexpected state=${playerStateName(promotedPlayer.playbackState)} at ${promotedPlayer.currentPosition}ms"
                            DebugLogManager.logWarn(
                                "AutoMix",
                                "Restore aborted mid-ramp on [${incomingId ?: "?"}]: $exitReason " +
                                    "(step=$s/$visualSteps, isPlaying=${promotedPlayer.isPlaying}, buf=${promotedPlayer.bufferedPosition}ms)"
                            )
                            break
                        }

                        // catch a silent audio clock freeze during the ramp itself, not just after nearBase
                        val nowMs = SystemClock.elapsedRealtime()
                        val curPosMs = promotedPlayer.currentPosition
                        if (curPosMs > lastObservedPosMs + 15L || curPosMs < lastObservedPosMs - 15L) {
                            lastObservedPosMs = curPosMs
                            lastProgressAtMs = nowMs
                        } else if (
                            promotedPlayer.playbackState == Player.STATE_READY &&
                            promotedPlayer.playWhenReady &&
                            nowMs - lastProgressAtMs >= 950L &&
                            !midRampRecoveryAttempted
                        ) {
                            midRampRecoveryAttempted = true
                            val duration = promotedPlayer.duration
                            if (duration == C.TIME_UNSET || curPosMs < (duration - 350L).coerceAtLeast(0L)) {
                                recoverStalledAutoMixPlayer(
                                    targetPlayer = promotedPlayer,
                                    mediaId = incomingId,
                                    stuckPos = curPosMs,
                                    reason = "mid-ramp step $s/$visualSteps frozen for ${nowMs - lastProgressAtMs}ms",
                                    baseParams = finalBaseParams,
                                )
                                // stop poking sonic with stepped pitch right after rescuing a dead clock
                                restoredFinalParams = true
                                lastAppliedSpeed = finalBaseParams.speed
                                lastAppliedPitch = finalBaseParams.pitch
                                exitReason = "recovered mid-ramp"
                                val finalSt = (12.0 * kotlin.math.ln(finalBaseParams.pitch.toDouble().coerceAtLeast(0.01)) / kotlin.math.ln(2.0)).toFloat()
                                val finalBpm = autoMixPlan.targetBpm?.let { it * finalBaseParams.speed }
                                    ?: autoMixPlan.sourceBpm?.let { it * finalBaseParams.speed }
                                AutoMixEngine.updateUiState {
                                    it.copy(
                                        isTransitionActive = false,
                                        liveProgress = 1f,
                                        livePhase = "Synced",
                                        livePitchSemitones = finalSt,
                                        liveSpeedMultiplier = finalBaseParams.speed,
                                        liveBpm = finalBpm,
                                    )
                                }
                                break
                            }
                        }

                        val linearFrac = s.toFloat() / visualSteps.toFloat()
                        // cosine ease-in-out so the glide starts soft and feathers gently into 1.0x
                        val frac = (0.5 - 0.5 * kotlin.math.cos(Math.PI * linearFrac.toDouble())).toFloat()
                        val desiredSpeed = (entryParams.speed + (finalBaseParams.speed - entryParams.speed) * frac).coerceIn(0.5f, 2.0f)
                        val desiredPitch = (entryParams.pitch + (finalBaseParams.pitch - entryParams.pitch) * frac).coerceIn(0.5f, 2.0f)
                        // clamp each individual sonic jump so even steep shifts step gently
                        val steppedSpeed = lastAppliedSpeed + (desiredSpeed - lastAppliedSpeed).coerceIn(-maxSpeedStep, maxSpeedStep)
                        val steppedPitch = lastAppliedPitch + (desiredPitch - lastAppliedPitch).coerceIn(-maxPitchStep, maxPitchStep)
                        val remainingSpeedAfterStep = kotlin.math.abs(steppedSpeed - finalBaseParams.speed)
                        val remainingPitchAfterStep = kotlin.math.abs(steppedPitch - finalBaseParams.pitch)
                        val nearBase = s == visualSteps && remainingSpeedAfterStep <= maxSpeedStep && remainingPitchAfterStep <= maxPitchStep ||
                            (remainingSpeedAfterStep <= 0.004f && remainingPitchAfterStep <= 0.004f)
                        val targetSpeed = if (nearBase) finalBaseParams.speed else steppedSpeed
                        val targetPitch = if (nearBase) finalBaseParams.pitch else steppedPitch
                        val deltaFromApplied = maxOf(
                            kotlin.math.abs(targetSpeed - lastAppliedSpeed),
                            kotlin.math.abs(targetPitch - lastAppliedPitch),
                        )
                        val shouldApplyAudio = !restoredFinalParams &&
                            nowMs - lastApplyTimeMs >= minAudioWriteGapMs &&
                            (nearBase || deltaFromApplied >= minAudioWriteDelta)
                        if (shouldApplyAudio) {
                            val nextParams = if (nearBase) {
                                finalBaseParams
                            } else {
                                safePlaybackParams(targetSpeed, targetPitch)
                            }
                            applyAutoMixPlaybackParams(
                                promotedPlayer,
                                nextParams,
                                label = if (nearBase) "final-step-$s" else "step-$s/$visualSteps",
                            )
                            audioWritesCount++
                            lastAppliedSpeed = nextParams.speed
                            lastAppliedPitch = nextParams.pitch
                            lastApplyTimeMs = nowMs
                            if (nearBase) {
                                restoredFinalParams = true
                                scheduleAutoMixStallWatchdog(promotedPlayer, incomingId)
                            }
                        }
                        val graphSpeed = if (restoredFinalParams) finalBaseParams.speed else lastAppliedSpeed
                        val graphPitch = if (restoredFinalParams) finalBaseParams.pitch else lastAppliedPitch
                        val interpSt = (12.0 * kotlin.math.ln(graphPitch.toDouble().coerceAtLeast(0.01)) / kotlin.math.ln(2.0)).toFloat()
                        val interpBpm = autoMixPlan.targetBpm?.let { it * graphSpeed }
                            ?: autoMixPlan.sourceBpm?.let { it * graphSpeed }
                        val totalProgress = (0.45f + linearFrac * 0.55f).coerceIn(0.45f, 1f)
                        AutoMixEngine.updateUiState {
                            it.copy(
                                isTransitionActive = s < visualSteps || !restoredFinalParams,
                                liveProgress = totalProgress,
                                livePhase = if (!restoredFinalParams) "Restore" else "Synced",
                                livePitchSemitones = interpSt,
                                liveSpeedMultiplier = graphSpeed,
                                liveBpm = interpBpm,
                            )
                        }
                        AutoMixEngine.recordTransitionPoint(
                            AutoMixTransitionPoint(
                                progress = totalProgress,
                                bpm = interpBpm,
                                pitchSemitones = interpSt,
                                speedMultiplier = graphSpeed,
                                phase = if (!restoredFinalParams) "Restore" else "Synced",
                            ),
                            reset = false,
                        )
                        if (s < visualSteps) {
                            delay(tickMs)
                        }
                    }
                    // if the capped micro-step loop still hasn't quite kissed 1.0x, finish gently with small steps
                    var tailStep = 0
                    while (
                        !restoredFinalParams &&
                        exitReason == "completed" &&
                        isActive &&
                        this@MusicService.player === promotedPlayer &&
                        !promotedPlayer.isReleased &&
                        promotedPlayer.currentMediaItem?.mediaId == incomingId &&
                        promotedPlayer.playbackState != STATE_IDLE &&
                        promotedPlayer.playbackState != Player.STATE_ENDED &&
                        tailStep < 16
                    ) {
                        tailStep++
                        val nextSpeed = lastAppliedSpeed + (finalBaseParams.speed - lastAppliedSpeed).coerceIn(-maxSpeedStep, maxSpeedStep)
                        val nextPitch = lastAppliedPitch + (finalBaseParams.pitch - lastAppliedPitch).coerceIn(-maxPitchStep, maxPitchStep)
                        val atBase = kotlin.math.abs(nextSpeed - finalBaseParams.speed) <= 0.004f &&
                            kotlin.math.abs(nextPitch - finalBaseParams.pitch) <= 0.004f
                        val nextParams = if (atBase) finalBaseParams else safePlaybackParams(nextSpeed, nextPitch)
                        applyAutoMixPlaybackParams(
                            promotedPlayer,
                            nextParams,
                            label = if (atBase) "tail-final-$tailStep" else "tail-$tailStep",
                        )
                        audioWritesCount++
                        lastAppliedSpeed = nextParams.speed
                        lastAppliedPitch = nextParams.pitch
                        if (atBase) {
                            restoredFinalParams = true
                            scheduleAutoMixStallWatchdog(promotedPlayer, incomingId)
                            break
                        }
                        delay(minAudioWriteGapMs)
                    }
                    if (!restoredFinalParams && exitReason == "completed") {
                        DebugLogManager.logWarn(
                            "AutoMix",
                            "Restore tail ended on [${incomingId ?: "?"}] without reaching base params; forcing snap"
                        )
                        applyAutoMixPlaybackParams(promotedPlayer, finalBaseParams, label = "fallback-final")
                        restoredFinalParams = true
                        scheduleAutoMixStallWatchdog(promotedPlayer, incomingId)
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    exitReason = "cancelled"
                    throw e
                } catch (e: Exception) {
                    exitReason = "exception: ${e.message}"
                    DebugLogManager.logError("AutoMix", "Exception during restore on [${incomingId ?: "?"}]", e)
                } finally {
                    DebugLogManager.logInfo(
                        "AutoMix",
                        "Restore finished for [${incomingId ?: "?"}] reason=$exitReason writes=$audioWritesCount " +
                            "restoredFinal=$restoredFinalParams " +
                            "pos=${if (!promotedPlayer.isReleased) promotedPlayer.currentPosition else -1L}ms " +
                            "state=${if (!promotedPlayer.isReleased) playerStateName(promotedPlayer.playbackState) else "RELEASED"}"
                    )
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
    }

    private fun cleanupCrossfade() {
        fadingPlayer?.let { old ->
            try {
                old.stop()
                old.clearMediaItems()
                releaseExoPlayer(old)
            } catch (_: Exception) {}
        }
        fadingPlayer = null
        secondaryNormalizationJob?.cancel()
        secondaryNormalizationJob = null
        primaryCrossfadeFactor = 1f
        secondaryCrossfadeFactor = 0f
        secondaryNormalizationFactor = 1f
        isCrossfading = false
        _isCrossfadingFlow.value = false
        crossfadeState.value = CrossfadeTransitionState()
        sleepTimer.notifySongTransition()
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

    fun setCurrentTrackVideoEnabled(enabled: Boolean) {
        if (player.isReleased) return
        val index = player.currentMediaItemIndex
        if (index !in 0 until player.mediaItemCount) return
        val currentItem = player.getMediaItemAt(index)
        val rawMeta = currentItem.metadata ?: currentMediaMetadata.value ?: return
        if (rawMeta.isLocal || rawMeta.id.startsWith("LA")) return
        if (enabled && !currentItem.isVideoItem) return

        val mediaId = rawMeta.id
        MusicVideoEngine.setTrackVideoEnabled(mediaId, enabled)
        if (!enabled) {
            playbackClients.update { map ->
                val prev = map[mediaId] ?: return@update map
                map + (mediaId to prev.copy(videoQualityLabel = null))
            }
        }
        currentMediaMetadata.value = rawMeta.copy(isVideo = enabled)
        player.skipSilenceEnabled = !enabled && dataStore.get(SkipSilenceKey, false)
        if (enabled && isCrossfading) {
            cancelCrossfade()
        } else if (!enabled) {
            scheduleCrossfade()
        }
        updateAudioOffload()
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

        songUrlCache.remove(mediaId)
        MusicVideoEngine.clearSessionCaches()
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
        if (player !== this@MusicService.player) return
        if (events.containsAny(Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_PLAY_WHEN_READY_CHANGED)) {
            val isBufferingOrReady =
                player.playbackState == Player.STATE_BUFFERING || player.playbackState == Player.STATE_READY
            if (isBufferingOrReady && player.playWhenReady) {
                requestAudioFocus()
                openAudioEffectSession()
                scheduleCrossfade()
            } else {
                closeAudioEffectSession()
                if (!player.playWhenReady) {
                    waitingForNetworkConnection.value = false
                    crossfadeTriggerJob?.cancel()
                    crossfadeTriggerJob = null
                    if (!isPausingForAudioFocus && !isCrossfading) {
                        abandonAudioFocus()
                    }
                }
            }
        }
        if (events.containsAny(EVENT_TIMELINE_CHANGED, EVENT_POSITION_DISCONTINUITY)) {
            currentMediaMetadata.value = MusicVideoEngine.applyVideoPreference(player.currentMetadata)
        }
        if (events.contains(EVENT_TIMELINE_CHANGED) && !this@MusicService.player.isReleased) {
            schedulePrefetchNextTrack()
            scheduleCrossfade()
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
        scheduleCrossfade()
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
                        onRefused = { url, responseCode ->
                            YTPlayerUtils.onAudioPlaybackRefused(url, responseCode)
                            songUrlCache.entries.toList().forEach { (key, cached) ->
                                if (cached.url == url) {
                                    songUrlCache.remove(key, cached)
                                }
                            }
                        },
                    )
                )
            )
            .setCacheWriteDataSinkFactory(null)
            .setFlags(FLAG_IGNORE_CACHE_ON_ERROR)

    private fun createDataSourceFactory(): DataSource.Factory {
        return ResolvingDataSource.Factory(createCacheDataSource()) { dataSpec ->
            val mediaId = dataSpec.key ?: error("No media id")

            // Local files (both standard "LA..." IDs and any DB entry marked isLocal with a localPath)
            val isNonYtId = !YTPlayerUtils.isLikelyYouTubeVideoId(mediaId)
            val localSongEntity = if (mediaId.startsWith("LA") || isNonYtId) {
                runBlocking(Dispatchers.IO) {
                    database.song(mediaId).firstOrNull()?.song
                }
            } else {
                null
            }
            if (mediaId.startsWith("LA") || (localSongEntity?.isLocal == true && !localSongEntity.localPath.isNullOrBlank())) {
                val songPath = localSongEntity?.localPath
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

    private fun createMediaSourceFactory(): MediaSource.Factory =
        ProgressiveMediaSource.Factory(createDataSourceFactory())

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
        val data = queueBoard.getAllQueuesSnapshot()
        CoroutineScope(Dispatchers.IO).launch {
            QueueBoard.mutex.withLock {
                database.rewriteAllQueues(data)
            }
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
        MusicVideoEngine.onQualityLabelChanged = null
        MusicVideoEngine.attach(null)
        crossfadeTriggerJob?.cancel()
        crossfadePrefetchJob?.cancel()
        cancelCrossfade()
        abandonAudioFocus()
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
        player.removeListener(primaryPlayerListener)
        player.removeListener(sleepTimer)
        player.removeAnalyticsListener(playbackStatsListener)
        releaseExoPlayer(player)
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