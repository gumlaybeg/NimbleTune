@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
)

package com.gumlaybeg.nimbletune.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player.STATE_BUFFERING
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.ExoPlayer
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AutoLoadMoreKey
import com.gumlaybeg.nimbletune.constants.LyricsAnimationStyle
import com.gumlaybeg.nimbletune.constants.LyricsAnimationStyleKey
import com.gumlaybeg.nimbletune.constants.LyricsFont
import com.gumlaybeg.nimbletune.constants.LyricsFontKey
import com.gumlaybeg.nimbletune.constants.PlaylistEditLockKey
import com.gumlaybeg.nimbletune.db.entities.LyricsEntity
import com.gumlaybeg.nimbletune.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.gumlaybeg.nimbletune.db.entities.Song
import com.gumlaybeg.nimbletune.extensions.metadata
import com.gumlaybeg.nimbletune.extensions.move
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.extensions.toggleRepeatMode
import com.gumlaybeg.nimbletune.lyrics.LyricsEntry
import com.gumlaybeg.nimbletune.lyrics.LyricsUtils
import com.gumlaybeg.nimbletune.ui.screens.settings.LyricsPosition
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.playback.MusicVideoEngine
import com.gumlaybeg.nimbletune.playback.PlayerConnection.Companion.queueBoard
import com.gumlaybeg.nimbletune.ui.component.AsyncImageLocal
import com.gumlaybeg.nimbletune.ui.component.BottomSheetState
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.Lyrics
import com.gumlaybeg.nimbletune.ui.component.MediaMetadataListItem
import com.gumlaybeg.nimbletune.ui.component.MetroLyricsLine
import com.gumlaybeg.nimbletune.ui.fresnel.ContinuousRoundedRectangle
import com.gumlaybeg.nimbletune.ui.fresnel.fresnelInteractiveSurface
import com.gumlaybeg.nimbletune.ui.menu.LyricsMenu
import com.gumlaybeg.nimbletune.ui.menu.PlayerMenu
import com.gumlaybeg.nimbletune.ui.screens.settings.PlayerBackgroundStyle
import com.gumlaybeg.nimbletune.ui.utils.fadingEdge
import com.gumlaybeg.nimbletune.ui.utils.imageCache
import com.gumlaybeg.nimbletune.ui.utils.resize
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.abs
import kotlin.math.roundToInt

private val STUDIO_GUTTER = 28.dp
private val STUDIO_PLAYER_MAX_WIDTH = 560.dp
private val STUDIO_LANDSCAPE_MAX_WIDTH = 1240.dp
private val STUDIO_LANDSCAPE_MIN_WIDTH = 560.dp
private val STUDIO_ART_CORNER = 10.dp
private val ArtworkScaleEasing = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1f)

@Composable
internal fun StudioNowPlayingScreen(
    state: BottomSheetState,
    navController: NavController,
    mediaMetadata: MediaMetadata?,
    currentSong: Song?,
    currentLyrics: LyricsEntity?,
    isPlaying: Boolean,
    playbackState: Int,
    position: Long,
    duration: Long,
    sliderPosition: Long?,
    onSliderPositionChange: (Long?) -> Unit,
    onSeekTo: (Long) -> Unit,
    playerState: PlayerInternalState,
    onPlayerStateChange: (PlayerInternalState) -> Unit,
    controlsVisible: Boolean,
    onToggleControlsVisible: () -> Unit,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    playerVolume: Float,
    repeatMode: Int,
    shuffleModeEnabled: Boolean,
    playerBackground: PlayerBackgroundStyle,
    useDarkTheme: Boolean,
    coverResolution: CoverResolution,
    isFullscreenVideo: Boolean,
    onEnterFullscreenVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val activeAudioFormat by playerConnection.activeAudioFormat.collectAsState()
    val storedFormat by playerConnection.currentFormat.collectAsState(initial = null)
    val playbackClient by playerConnection.currentPlaybackClient.collectAsState()
    val queueTitle by playerConnection.queueTitle.collectAsState()
    val isLoading by playerConnection.isLoading.collectAsState()
    val (autoLoadMore, onAutoLoadMoreChange) = rememberPreference(AutoLoadMoreKey, defaultValue = true)
    val lyricsFont by rememberEnumPreference(LyricsFontKey, defaultValue = LyricsFont.INTER)
    val lyricsAnimationStyle by rememberEnumPreference(LyricsAnimationStyleKey, defaultValue = LyricsAnimationStyle.METRO_LYRICS)

    val (audioOutputs, onSelectAudioOutput) = rememberStudioAudioOutputs(playerConnection.player as? ExoPlayer)
    val activeOutput = remember(audioOutputs) { audioOutputs.firstOrNull { it.isActive } }
    var showAudioOutputSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = showAudioOutputSheet) {
        showAudioOutputSheet = false
    }

    val isImmersiveArtwork = playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK
    val useLightInk = playerBackground != PlayerBackgroundStyle.DEFAULT || useDarkTheme
    val useChrome = playerBackground != PlayerBackgroundStyle.DEFAULT && !isImmersiveArtwork

    val currentPos = sliderPosition ?: position
    val isLiked = currentSong?.song?.liked == true
    val disabledVideoIds by MusicVideoEngine.disabledTrackIds.collectAsState()
    val isVideoTrack = mediaMetadata?.isVideo == true && !mediaMetadata.isLocal
    val supportsVideo = mediaMetadata != null && !mediaMetadata.isLocal &&
        (isVideoTrack || disabledVideoIds.contains(mediaMetadata.id))
    val isBuffering = playbackState == STATE_BUFFERING
    val isEnded = playbackState == STATE_ENDED

    val parsedSyncedLines = remember(currentLyrics?.lyrics) {
        val raw = currentLyrics?.lyrics?.trim()
        if (raw.isNullOrBlank() || raw == LYRICS_NOT_FOUND || LyricsUtils.getSyncType(raw) == LyricsUtils.SyncType.NONE) {
            emptyList()
        } else {
            LyricsUtils.parseLyrics(raw).filter { it.text.isNotBlank() }
        }
    }

    // Track lyric line transitions lazily inside the isolated StudioLiveLyricStrip so playback ticks don't recompose the whole player
    val currentLyricEntry: LyricsEntry? = null
    val nextLyricEntryTime: Long? = null
    val currentLyricLine: String? = null

    val originLabel = remember(queueTitle, mediaMetadata?.album?.title) {
        queueTitle?.takeIf { it.isNotBlank() }
            ?: mediaMetadata?.album?.title?.takeIf { it.isNotBlank() }
    }

    val onPlayPauseAction: () -> Unit = {
        if (playbackState == STATE_ENDED) {
            playerConnection.player.seekTo(0, 0)
            playerConnection.player.playWhenReady = true
        } else {
            playerConnection.player.togglePlayPause()
        }
    }

    val onPreviousAction: () -> Unit = {
        if (canSkipPrevious) playerConnection.seekToPrevious()
    }

    val onNextAction: () -> Unit = {
        if (canSkipNext) playerConnection.seekToNext()
    }

    val onVideoAction: () -> Unit = {
        if (isVideoTrack) {
            onEnterFullscreenVideo()
        } else if (supportsVideo) {
            playerConnection.setVideoEnabled(true)
        }
    }

    var previousVolume by remember { mutableFloatStateOf(1f) }
    val onMuteToggle: () -> Unit = {
        if (playerVolume > 0.01f) {
            previousVolume = playerVolume
            playerConnection.service.playerVolume.value = 0f
        } else {
            playerConnection.service.playerVolume.value = previousVolume.coerceAtLeast(0.3f)
        }
    }

    val latestDuration by rememberUpdatedState(duration)
    val latestSliderPosition by rememberUpdatedState(sliderPosition)
    val latestOnSliderPositionChange by rememberUpdatedState(onSliderPositionChange)
    val latestOnSeekTo by rememberUpdatedState(onSeekTo)
    var pendingScrubPos by remember(mediaMetadata?.id) { mutableStateOf<Long?>(null) }

    val handleScrubFraction: (Float) -> Unit = { fraction ->
        val d = latestDuration
        if (d > 0L) {
            val target = (fraction.coerceIn(0f, 1f) * d).toLong()
            pendingScrubPos = target
            latestOnSliderPositionChange(target)
        }
    }
    val handleScrubFinished: () -> Unit = {
        val target = pendingScrubPos ?: latestSliderPosition
        pendingScrubPos = null
        if (target != null) {
            latestOnSeekTo(target)
        } else {
            latestOnSliderPositionChange(null)
        }
    }
    val handleScrubCancelled: () -> Unit = {
        pendingScrubPos = null
        latestOnSliderPositionChange(null)
    }

    CompositionLocalProvider(
        LocalStudioLightInk provides useLightInk,
        LocalPlayerChrome provides useChrome,
        LocalStudioImmersiveArtwork provides isImmersiveArtwork,
    ) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val landscape = maxWidth > maxHeight && maxWidth >= STUDIO_LANDSCAPE_MIN_WIDTH
            if (landscape) {
                StudioLandscapePlayer(
                    state = state,
                    navController = navController,
                    mediaMetadata = mediaMetadata,
                    currentLyrics = currentLyrics,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    isEnded = isEnded,
                    isLiked = isLiked,
                    isScrubbing = sliderPosition != null,
                    currentPos = currentPos,
                    duration = duration,
                    sliderPosition = sliderPosition,
                    onScrubFraction = handleScrubFraction,
                    onScrubFinished = handleScrubFinished,
                    onScrubCancelled = handleScrubCancelled,
                    playerState = playerState,
                    onPlayerStateChange = onPlayerStateChange,
                    canSkipPrevious = canSkipPrevious,
                    canSkipNext = canSkipNext,
                    playerVolume = playerVolume,
                    onVolumeChange = { playerConnection.service.playerVolume.value = it },
                    onMuteToggle = onMuteToggle,
                    onMaxVolume = { playerConnection.service.playerVolume.value = 1f },
                    repeatMode = repeatMode,
                    shuffleModeEnabled = shuffleModeEnabled,
                    autoLoadMore = autoLoadMore,
                    onToggleAutoLoadMore = { onAutoLoadMoreChange(!autoLoadMore) },
                    isVideoTrack = isVideoTrack,
                    supportsVideo = supportsVideo,
                    activeOutput = activeOutput,
                    activeAudioFormat = activeAudioFormat,
                    storedFormat = storedFormat,
                    playbackClient = playbackClient,
                    isLoading = isLoading,
                    originLabel = originLabel,
                    currentLyricLine = currentLyricLine,
                    currentLyricEntry = currentLyricEntry,
                    nextLyricEntryTime = nextLyricEntryTime,
                    parsedSyncedLines = parsedSyncedLines,
                    lyricsFont = lyricsFont,
                    lyricsAnimationStyle = lyricsAnimationStyle,
                    playerBackground = playerBackground,
                    coverResolution = coverResolution,
                    isFullscreenVideo = isFullscreenVideo,
                    onEnterFullscreenVideo = onEnterFullscreenVideo,
                    onPlayPause = onPlayPauseAction,
                    onPrevious = onPreviousAction,
                    onNext = onNextAction,
                    onOpenOutputSheet = { showAudioOutputSheet = true },
                    onVideoAction = onVideoAction,
                )
            } else {
                StudioPortraitPlayer(
                    state = state,
                    navController = navController,
                    mediaMetadata = mediaMetadata,
                    currentLyrics = currentLyrics,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    isEnded = isEnded,
                    isLiked = isLiked,
                    isScrubbing = sliderPosition != null,
                    currentPos = currentPos,
                    duration = duration,
                    sliderPosition = sliderPosition,
                    onScrubFraction = handleScrubFraction,
                    onScrubFinished = handleScrubFinished,
                    onScrubCancelled = handleScrubCancelled,
                    playerState = playerState,
                    onPlayerStateChange = onPlayerStateChange,
                    controlsVisible = controlsVisible,
                    onToggleControlsVisible = onToggleControlsVisible,
                    canSkipPrevious = canSkipPrevious,
                    canSkipNext = canSkipNext,
                    playerVolume = playerVolume,
                    onVolumeChange = { playerConnection.service.playerVolume.value = it },
                    onMuteToggle = onMuteToggle,
                    onMaxVolume = { playerConnection.service.playerVolume.value = 1f },
                    repeatMode = repeatMode,
                    shuffleModeEnabled = shuffleModeEnabled,
                    autoLoadMore = autoLoadMore,
                    onToggleAutoLoadMore = { onAutoLoadMoreChange(!autoLoadMore) },
                    isVideoTrack = isVideoTrack,
                    supportsVideo = supportsVideo,
                    activeOutput = activeOutput,
                    activeAudioFormat = activeAudioFormat,
                    storedFormat = storedFormat,
                    playbackClient = playbackClient,
                    isLoading = isLoading,
                    originLabel = originLabel,
                    currentLyricLine = currentLyricLine,
                    currentLyricEntry = currentLyricEntry,
                    nextLyricEntryTime = nextLyricEntryTime,
                    parsedSyncedLines = parsedSyncedLines,
                    lyricsFont = lyricsFont,
                    lyricsAnimationStyle = lyricsAnimationStyle,
                    playerBackground = playerBackground,
                    coverResolution = coverResolution,
                    isFullscreenVideo = isFullscreenVideo,
                    onEnterFullscreenVideo = onEnterFullscreenVideo,
                    onPlayPause = onPlayPauseAction,
                    onPrevious = onPreviousAction,
                    onNext = onNextAction,
                    onOpenOutputSheet = { showAudioOutputSheet = true },
                    onVideoAction = onVideoAction,
                )
            }

            AnimatedVisibility(
                visible = showAudioOutputSheet,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
            ) {
                StudioAudioOutputSheet(
                    devices = audioOutputs,
                    onSelectDevice = onSelectAudioOutput,
                    onDismiss = { showAudioOutputSheet = false },
                )
            }
        }
    }
}

@Composable
private fun StudioPortraitPlayer(
    state: BottomSheetState,
    navController: NavController,
    mediaMetadata: MediaMetadata?,
    currentLyrics: LyricsEntity?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isEnded: Boolean,
    isLiked: Boolean,
    isScrubbing: Boolean,
    currentPos: Long,
    duration: Long,
    sliderPosition: Long?,
    onScrubFraction: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    onScrubCancelled: () -> Unit,
    playerState: PlayerInternalState,
    onPlayerStateChange: (PlayerInternalState) -> Unit,
    controlsVisible: Boolean,
    onToggleControlsVisible: () -> Unit,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    playerVolume: Float,
    onVolumeChange: (Float) -> Unit,
    onMuteToggle: () -> Unit,
    onMaxVolume: () -> Unit,
    repeatMode: Int,
    shuffleModeEnabled: Boolean,
    autoLoadMore: Boolean,
    onToggleAutoLoadMore: () -> Unit,
    isVideoTrack: Boolean,
    supportsVideo: Boolean,
    activeOutput: StudioAudioOutputDevice?,
    activeAudioFormat: androidx.media3.common.Format?,
    storedFormat: com.gumlaybeg.nimbletune.db.entities.FormatEntity?,
    playbackClient: com.gumlaybeg.nimbletune.playback.PlaybackClientInfo?,
    isLoading: Boolean,
    originLabel: String?,
    currentLyricLine: String?,
    currentLyricEntry: LyricsEntry?,
    nextLyricEntryTime: Long?,
    parsedSyncedLines: List<LyricsEntry>,
    lyricsFont: LyricsFont,
    lyricsAnimationStyle: LyricsAnimationStyle,
    playerBackground: PlayerBackgroundStyle,
    coverResolution: CoverResolution,
    isFullscreenVideo: Boolean,
    onEnterFullscreenVideo: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenOutputSheet: () -> Unit,
    onVideoAction: () -> Unit,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val lightInk = LocalStudioLightInk.current
    val isImmersiveArtwork = playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK
    val insets = WindowInsets.systemBars.asPaddingValues()

    val deckReveal = remember { Animatable(1f) }
    val showDeck = playerState != PlayerInternalState.LYRICS || controlsVisible

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isImmersiveArtwork && playerState == PlayerInternalState.COVER) {
                    Modifier.background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.42f),
                            0.20f to Color.Transparent,
                            0.50f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.60f),
                        )
                    )
                } else {
                    Modifier
                }
            )
            .padding(top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = STUDIO_PLAYER_MAX_WIDTH)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Drag handle + origin caption strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 38.dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(
                            if (lightInk) Color.White.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                        )
                        .clickable { state.collapseSoft() }
                        .testTag("studio_drag_handle"),
                )
                if (originLabel != null) {
                    Spacer(Modifier.height(6.dp))
                    StudioPlaybackOriginCaption(
                        text = stringResource(R.string.playing_from, originLabel),
                        onClick = {
                            val albumId = mediaMetadata?.album?.id
                            if (albumId != null) {
                                state.collapseSoft()
                                navController.navigate("album/$albumId")
                            } else {
                                onPlayerStateChange(
                                    if (playerState == PlayerInternalState.QUEUE) PlayerInternalState.COVER
                                    else PlayerInternalState.QUEUE
                                )
                            }
                        },
                        textAlign = TextAlign.Center,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("studio_origin_caption"),
                    )
                }
            }

            // Main adaptive middle stage: Cover / Inline Lyrics / Inline Queue
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = playerState,
                    transitionSpec = {
                        fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(180, easing = FastOutSlowInEasing))
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "studioPortraitState",
                ) { activePane ->
                    if (activePane == PlayerInternalState.COVER) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = STUDIO_GUTTER),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Spacer(Modifier.weight(1f))

                            if (isImmersiveArtwork && !isVideoTrack) {
                                StudioImmersiveGestureStage(
                                    canSkipPrevious = canSkipPrevious,
                                    canSkipNext = canSkipNext,
                                    onPrevious = onPrevious,
                                    onNext = onNext,
                                    onSwipeUpQueue = { onPlayerStateChange(PlayerInternalState.QUEUE) },
                                    onSwipeDownCollapse = { state.collapseSoft() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                )
                            } else {
                                StudioSleeveArtwork(
                                    mediaMetadata = mediaMetadata,
                                    coverResolution = coverResolution,
                                    isPlaying = isPlaying,
                                    isScrubbing = isScrubbing,
                                    isVideoTrack = isVideoTrack,
                                    isSheetVisible = !state.isCollapsed && !state.isDismissed && !isFullscreenVideo,
                                    canSkipPrevious = canSkipPrevious,
                                    canSkipNext = canSkipNext,
                                    onPrevious = onPrevious,
                                    onNext = onNext,
                                    onSwipeUpQueue = { onPlayerStateChange(PlayerInternalState.QUEUE) },
                                    onSwipeDownCollapse = { state.collapseSoft() },
                                    onEnterFullscreenVideo = onEnterFullscreenVideo,
                                    showSwitchToVideoPill = supportsVideo && !isVideoTrack,
                                    onSwitchToVideo = { playerConnection.setVideoEnabled(true) },
                                    bouncy = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Spacer(Modifier.weight(1f))

                            StudioTrackHeaderRow(
                                mediaMetadata = mediaMetadata,
                                isLiked = isLiked,
                                onToggleLike = playerConnection::toggleLike,
                                onOpenAlbum = { albumId ->
                                    state.collapseSoft()
                                    navController.navigate("album/$albumId")
                                },
                                onOpenArtist = { artistId ->
                                    state.collapseSoft()
                                    navController.navigate("artist/$artistId")
                                },
                                onOpenMenu = {
                                    menuState.show {
                                        PlayerMenu(
                                            mediaMetadata = mediaMetadata,
                                            navController = navController,
                                            playerBottomSheetState = state,
                                            onDismiss = menuState::dismiss,
                                            onOpenFullscreenVideo = onVideoAction,
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            // Smooth isolated 60/120fps inline synced lyric preview directly under title & artist
                            StudioLiveLyricStrip(
                                parsedSyncedLines = parsedSyncedLines,
                                sliderPositionProvider = { sliderPosition },
                                isPlaying = isPlaying,
                                textColor = studioInk(0.96f),
                                isLightBackground = !lightInk,
                                lyricsTextSize = 14.5f,
                                lyricsFont = lyricsFont,
                                animationStyle = lyricsAnimationStyle,
                                onOpenLyrics = { onPlayerStateChange(PlayerInternalState.LYRICS) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .testTag("studio_lyric_strip"),
                            )

                            Spacer(Modifier.height(6.dp))
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            StudioCollapsedTrackHeader(
                                mediaMetadata = mediaMetadata,
                                coverResolution = coverResolution,
                                isLiked = isLiked,
                                isLyricsMode = activePane == PlayerInternalState.LYRICS,
                                onTapCover = { onPlayerStateChange(PlayerInternalState.COVER) },
                                onToggleLike = playerConnection::toggleLike,
                                onOpenMenu = {
                                    if (activePane == PlayerInternalState.LYRICS) {
                                        mediaMetadata?.let { meta ->
                                            menuState.show {
                                                LyricsMenu(
                                                    lyricsProvider = { currentLyrics },
                                                    mediaMetadataProvider = { meta },
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        }
                                    } else {
                                        menuState.show {
                                            PlayerMenu(
                                                mediaMetadata = mediaMetadata,
                                                navController = navController,
                                                playerBottomSheetState = state,
                                                onDismiss = menuState::dismiss,
                                                onOpenFullscreenVideo = onVideoAction,
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = STUDIO_GUTTER, vertical = 10.dp),
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                            ) {
                                if (activePane == PlayerInternalState.LYRICS) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Lyrics(
                                            sliderPositionProvider = { sliderPosition },
                                            onClose = { onPlayerStateChange(PlayerInternalState.COVER) },
                                            showBottomActions = false,
                                            bottomEndReservedPadding = 0.dp,
                                            modifier = Modifier.fillMaxSize(),
                                        )

                                        val deckToggleInteraction = remember { MutableInteractionSource() }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(14.dp)
                                                .size(44.dp)
                                                .fresnelInteractiveSurface(
                                                    shape = CircleShape,
                                                    interactionSource = deckToggleInteraction,
                                                    surfaceTint = if (lightInk) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
                                                    fallbackColor = if (lightInk) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                                                )
                                                .clickable(interactionSource = deckToggleInteraction, indication = null, onClick = onToggleControlsVisible)
                                                .testTag("studio_lyrics_toggle_deck_button"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                painter = painterResource(if (controlsVisible) R.drawable.solar_chevron_down else R.drawable.solar_chevron_up),
                                                contentDescription = stringResource(
                                                    if (controlsVisible) R.string.studio_lyrics_hide_controls
                                                    else R.string.studio_lyrics_show_controls
                                                ),
                                                tint = if (lightInk) Color.White else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                } else {
                                    StudioInlineQueuePanel(
                                        navController = navController,
                                        playerBottomSheetState = state,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = STUDIO_GUTTER - 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sliding Lower Deck (Scrubber + Transport + Volume + Capsule Action Row)
            StudioSlidingDeck(
                visible = showDeck,
                reveal = deckReveal,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = STUDIO_GUTTER),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    StudioScrubber(
                        currentPosMs = currentPos,
                        durationMs = duration,
                        isLoading = isLoading,
                        activeAudioFormat = activeAudioFormat,
                        storedFormat = storedFormat,
                        playbackClient = playbackClient,
                        isVideoTrack = isVideoTrack,
                        onScrubFraction = onScrubFraction,
                        onScrubFinished = onScrubFinished,
                        onScrubCancelled = onScrubCancelled,
                    )

                    Spacer(Modifier.height(4.dp))

                    StudioTransportRow(
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        isEnded = isEnded,
                        previousEnabled = canSkipPrevious,
                        nextEnabled = canSkipNext,
                        onPrevious = onPrevious,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                    )

                    Spacer(Modifier.height(10.dp))

                    StudioVolumeRow(
                        volume = playerVolume,
                        onVolumeChange = onVolumeChange,
                        onMuteToggle = onMuteToggle,
                        onMaxVolume = onMaxVolume,
                    )

                    Spacer(Modifier.height(14.dp))

                    StudioActionRow(
                        lyricsOpen = playerState == PlayerInternalState.LYRICS,
                        queueOpen = playerState == PlayerInternalState.QUEUE,
                        shuffleEnabled = shuffleModeEnabled,
                        repeatMode = repeatMode,
                        autoLoadMore = autoLoadMore,
                        isVideoTrack = isVideoTrack,
                        showVideoControl = supportsVideo,
                        activeOutput = activeOutput,
                        onToggleLyrics = {
                            onPlayerStateChange(
                                if (playerState == PlayerInternalState.LYRICS) PlayerInternalState.COVER
                                else PlayerInternalState.LYRICS
                            )
                        },
                        onToggleQueue = {
                            onPlayerStateChange(
                                if (playerState == PlayerInternalState.QUEUE) PlayerInternalState.COVER
                                else PlayerInternalState.QUEUE
                            )
                        },
                        onToggleShuffle = playerConnection::triggerShuffle,
                        onCycleRepeat = playerConnection.player::toggleRepeatMode,
                        onToggleAutoLoadMore = onToggleAutoLoadMore,
                        onOpenOutput = onOpenOutputSheet,
                        onVideoAction = onVideoAction,
                    )

                    Spacer(Modifier.height(6.dp))

                    StudioAudioOutputCaption(
                        activeOutput = activeOutput,
                        onClick = onOpenOutputSheet,
                    )

                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun StudioLandscapePlayer(
    state: BottomSheetState,
    navController: NavController,
    mediaMetadata: MediaMetadata?,
    currentLyrics: LyricsEntity?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isEnded: Boolean,
    isLiked: Boolean,
    isScrubbing: Boolean,
    currentPos: Long,
    duration: Long,
    sliderPosition: Long?,
    onScrubFraction: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    onScrubCancelled: () -> Unit,
    playerState: PlayerInternalState,
    onPlayerStateChange: (PlayerInternalState) -> Unit,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    playerVolume: Float,
    onVolumeChange: (Float) -> Unit,
    onMuteToggle: () -> Unit,
    onMaxVolume: () -> Unit,
    repeatMode: Int,
    shuffleModeEnabled: Boolean,
    autoLoadMore: Boolean,
    onToggleAutoLoadMore: () -> Unit,
    isVideoTrack: Boolean,
    supportsVideo: Boolean,
    activeOutput: StudioAudioOutputDevice?,
    activeAudioFormat: androidx.media3.common.Format?,
    storedFormat: com.gumlaybeg.nimbletune.db.entities.FormatEntity?,
    playbackClient: com.gumlaybeg.nimbletune.playback.PlaybackClientInfo?,
    isLoading: Boolean,
    originLabel: String?,
    currentLyricLine: String?,
    currentLyricEntry: LyricsEntry?,
    nextLyricEntryTime: Long?,
    parsedSyncedLines: List<LyricsEntry>,
    lyricsFont: LyricsFont,
    lyricsAnimationStyle: LyricsAnimationStyle,
    playerBackground: PlayerBackgroundStyle,
    coverResolution: CoverResolution,
    isFullscreenVideo: Boolean,
    onEnterFullscreenVideo: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenOutputSheet: () -> Unit,
    onVideoAction: () -> Unit,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val lightInk = LocalStudioLightInk.current
    val isImmersiveArtwork = playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK
    val layoutDirection = LocalLayoutDirection.current
    // phones in landscape are basically tiny mail slots with a punch-hole taped to one side so we respect displayCutout too
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    val isSplitMode = playerState != PlayerInternalState.COVER

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isImmersiveArtwork && !isSplitMode) {
                    Modifier.background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.36f),
                            0.25f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.52f),
                        )
                    )
                } else {
                    Modifier
                }
            )
            .padding(
                top = insets.calculateTopPadding(),
                bottom = insets.calculateBottomPadding(),
                start = insets.calculateLeftPadding(layoutDirection),
                end = insets.calculateRightPadding(layoutDirection),
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = STUDIO_LANDSCAPE_MAX_WIDTH)
                .fillMaxSize(),
        ) {
            val compactHeight = maxHeight < 440.dp
            val ultraCompactHeight = maxHeight < 375.dp
            val gutter = when {
                ultraCompactHeight -> 16.dp
                compactHeight -> 20.dp
                else -> STUDIO_GUTTER
            }
            val topChromeSpace = if (compactHeight) 22.dp else 30.dp
            val bottomSpace = when {
                ultraCompactHeight -> 4.dp
                compactHeight -> 8.dp
                else -> 18.dp
            }

            // Centered Apple Music style collapse pill at top
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (compactHeight) 6.dp else 10.dp)
                    .size(width = 42.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(
                        if (lightInk) Color.White.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                    )
                    .clickable { state.collapseSoft() }
                    .testTag("studio_landscape_drag_handle"),
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topChromeSpace, bottom = bottomSpace),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left column: full square artwork in COVER mode, or Apple Music docked mini-cover + full controls in LYRICS/QUEUE split-pane
                AnimatedContent(
                    targetState = isSplitMode,
                    transitionSpec = {
                        fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(180, easing = FastOutSlowInEasing))
                    },
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(if (isSplitMode) 0.44f else 0.48f)
                        .fillMaxHeight()
                        .padding(start = gutter, end = gutter / 2),
                    label = "studioLandscapeLeftDeck",
                ) { splitActive ->
                    if (!splitActive) {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val sizeCap = minOf(maxWidth, maxHeight) * if (compactHeight) 0.96f else 0.92f
                            if (isImmersiveArtwork && !isVideoTrack) {
                                StudioImmersiveGestureStage(
                                    canSkipPrevious = canSkipPrevious,
                                    canSkipNext = canSkipNext,
                                    onPrevious = onPrevious,
                                    onNext = onNext,
                                    onSwipeUpQueue = { onPlayerStateChange(PlayerInternalState.QUEUE) },
                                    onSwipeDownCollapse = { state.collapseSoft() },
                                    modifier = Modifier.size(sizeCap),
                                )
                            } else {
                                StudioSleeveArtwork(
                                    mediaMetadata = mediaMetadata,
                                    coverResolution = coverResolution,
                                    isPlaying = isPlaying,
                                    isScrubbing = isScrubbing,
                                    isVideoTrack = isVideoTrack,
                                    isSheetVisible = !state.isCollapsed && !state.isDismissed && !isFullscreenVideo,
                                    canSkipPrevious = canSkipPrevious,
                                    canSkipNext = canSkipNext,
                                    onPrevious = onPrevious,
                                    onNext = onNext,
                                    onSwipeUpQueue = { onPlayerStateChange(PlayerInternalState.QUEUE) },
                                    onSwipeDownCollapse = { state.collapseSoft() },
                                    onEnterFullscreenVideo = onEnterFullscreenVideo,
                                    showSwitchToVideoPill = supportsVideo && !isVideoTrack,
                                    onSwitchToVideo = { playerConnection.setVideoEnabled(true) },
                                    bouncy = true,
                                    modifier = Modifier.size(sizeCap),
                                )
                            }
                        }
                    } else {
                        // Apple Music split-pane keeps track header + scrubber + transport + volume + toggles alive on the left
                        Column(
                            modifier = Modifier
                                .widthIn(max = STUDIO_PLAYER_MAX_WIDTH)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Spacer(Modifier.weight(1f))

                            StudioCollapsedTrackHeader(
                                mediaMetadata = mediaMetadata,
                                coverResolution = coverResolution,
                                isLiked = isLiked,
                                isLyricsMode = playerState == PlayerInternalState.LYRICS,
                                onTapCover = { onPlayerStateChange(PlayerInternalState.COVER) },
                                onToggleLike = playerConnection::toggleLike,
                                onOpenMenu = {
                                    menuState.show {
                                        PlayerMenu(
                                            mediaMetadata = mediaMetadata,
                                            navController = navController,
                                            playerBottomSheetState = state,
                                            onDismiss = menuState::dismiss,
                                            onOpenFullscreenVideo = onVideoAction,
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Spacer(Modifier.height(if (ultraCompactHeight) 6.dp else if (compactHeight) 10.dp else 18.dp))

                            StudioScrubber(
                                currentPosMs = currentPos,
                                durationMs = duration,
                                isLoading = isLoading,
                                activeAudioFormat = activeAudioFormat,
                                storedFormat = storedFormat,
                                playbackClient = playbackClient,
                                isVideoTrack = isVideoTrack,
                                onScrubFraction = onScrubFraction,
                                onScrubFinished = onScrubFinished,
                                onScrubCancelled = onScrubCancelled,
                            )

                            Spacer(Modifier.height(if (ultraCompactHeight) 0.dp else if (compactHeight) 2.dp else 8.dp))

                            StudioTransportRow(
                                isPlaying = isPlaying,
                                isBuffering = isBuffering,
                                isEnded = isEnded,
                                previousEnabled = canSkipPrevious,
                                nextEnabled = canSkipNext,
                                onPrevious = onPrevious,
                                onPlayPause = onPlayPause,
                                onNext = onNext,
                                compact = compactHeight,
                            )

                            Spacer(Modifier.height(if (ultraCompactHeight) 0.dp else if (compactHeight) 2.dp else 10.dp))

                            StudioVolumeRow(
                                volume = playerVolume,
                                onVolumeChange = onVolumeChange,
                                onMuteToggle = onMuteToggle,
                                onMaxVolume = onMaxVolume,
                            )

                            Spacer(Modifier.weight(1f))

                            StudioActionRow(
                                lyricsOpen = playerState == PlayerInternalState.LYRICS,
                                queueOpen = playerState == PlayerInternalState.QUEUE,
                                shuffleEnabled = shuffleModeEnabled,
                                repeatMode = repeatMode,
                                autoLoadMore = autoLoadMore,
                                isVideoTrack = isVideoTrack,
                                showVideoControl = supportsVideo,
                                activeOutput = activeOutput,
                                onToggleLyrics = {
                                    onPlayerStateChange(
                                        if (playerState == PlayerInternalState.LYRICS) PlayerInternalState.COVER
                                        else PlayerInternalState.LYRICS
                                    )
                                },
                                onToggleQueue = {
                                    onPlayerStateChange(
                                        if (playerState == PlayerInternalState.QUEUE) PlayerInternalState.COVER
                                        else PlayerInternalState.QUEUE
                                    )
                                },
                                onToggleShuffle = playerConnection::triggerShuffle,
                                onCycleRepeat = playerConnection.player::toggleRepeatMode,
                                onToggleAutoLoadMore = onToggleAutoLoadMore,
                                onOpenOutput = onOpenOutputSheet,
                                onVideoAction = onVideoAction,
                            )

                            if (!ultraCompactHeight) {
                                Spacer(Modifier.height(2.dp))
                                StudioAudioOutputCaption(
                                    activeOutput = activeOutput,
                                    onClick = onOpenOutputSheet,
                                )
                            }
                        }
                    }
                }

                // Right column: Main Apple Music controls deck (COVER), full-height Lyrics, or Up Next Queue
                AnimatedContent(
                    targetState = playerState,
                    transitionSpec = {
                        fadeIn(tween(240, delayMillis = 60, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(150, easing = FastOutSlowInEasing))
                    },
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(if (isSplitMode) 0.56f else 0.52f)
                        .fillMaxHeight(),
                    label = "studioLandscapePane",
                ) { pane ->
                    when (pane) {
                        PlayerInternalState.COVER -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = gutter / 2, end = gutter),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = STUDIO_PLAYER_MAX_WIDTH)
                                        .fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    if (originLabel != null && !ultraCompactHeight) {
                                        StudioPlaybackOriginCaption(
                                            text = stringResource(R.string.playing_from, originLabel),
                                            onClick = {
                                                val albumId = mediaMetadata?.album?.id
                                                if (albumId != null) {
                                                    state.collapseSoft()
                                                    navController.navigate("album/$albumId")
                                                } else {
                                                    onPlayerStateChange(PlayerInternalState.QUEUE)
                                                }
                                            },
                                            textAlign = TextAlign.Start,
                                            contentPadding = PaddingValues(vertical = 2.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Spacer(Modifier.height(if (compactHeight) 4.dp else 8.dp))
                                    }

                                    StudioTrackHeaderRow(
                                        mediaMetadata = mediaMetadata,
                                        isLiked = isLiked,
                                        onToggleLike = playerConnection::toggleLike,
                                        onOpenAlbum = { albumId ->
                                            state.collapseSoft()
                                            navController.navigate("album/$albumId")
                                        },
                                        onOpenArtist = { artistId ->
                                            state.collapseSoft()
                                            navController.navigate("artist/$artistId")
                                        },
                                        onOpenMenu = {
                                            menuState.show {
                                                PlayerMenu(
                                                    mediaMetadata = mediaMetadata,
                                                    navController = navController,
                                                    playerBottomSheetState = state,
                                                    onDismiss = menuState::dismiss,
                                                    onOpenFullscreenVideo = onVideoAction,
                                                )
                                            }
                                        },
                                    )

                                    if (parsedSyncedLines.isNotEmpty() && !ultraCompactHeight) {
                                        StudioLiveLyricStrip(
                                            parsedSyncedLines = parsedSyncedLines,
                                            sliderPositionProvider = { sliderPosition },
                                            isPlaying = isPlaying,
                                            textColor = studioInk(0.96f),
                                            isLightBackground = !lightInk,
                                            lyricsTextSize = 14f,
                                            lyricsFont = lyricsFont,
                                            animationStyle = lyricsAnimationStyle,
                                            onOpenLyrics = { onPlayerStateChange(PlayerInternalState.LYRICS) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = if (compactHeight) 4.dp else 6.dp)
                                                .testTag("studio_lyric_strip"),
                                        )
                                    }

                                    Spacer(Modifier.height(if (ultraCompactHeight) 4.dp else if (compactHeight) 6.dp else 12.dp))

                                    StudioScrubber(
                                        currentPosMs = currentPos,
                                        durationMs = duration,
                                        isLoading = isLoading,
                                        activeAudioFormat = activeAudioFormat,
                                        storedFormat = storedFormat,
                                        playbackClient = playbackClient,
                                        isVideoTrack = isVideoTrack,
                                        onScrubFraction = onScrubFraction,
                                        onScrubFinished = onScrubFinished,
                                        onScrubCancelled = onScrubCancelled,
                                    )

                                    Spacer(Modifier.height(if (ultraCompactHeight) 0.dp else if (compactHeight) 2.dp else 8.dp))

                                    StudioTransportRow(
                                        isPlaying = isPlaying,
                                        isBuffering = isBuffering,
                                        isEnded = isEnded,
                                        previousEnabled = canSkipPrevious,
                                        nextEnabled = canSkipNext,
                                        onPrevious = onPrevious,
                                        onPlayPause = onPlayPause,
                                        onNext = onNext,
                                        compact = compactHeight,
                                    )

                                    Spacer(Modifier.height(if (ultraCompactHeight) 0.dp else if (compactHeight) 2.dp else 12.dp))

                                    StudioVolumeRow(
                                        volume = playerVolume,
                                        onVolumeChange = onVolumeChange,
                                        onMuteToggle = onMuteToggle,
                                        onMaxVolume = onMaxVolume,
                                    )

                                    Spacer(Modifier.height(if (ultraCompactHeight) 4.dp else if (compactHeight) 8.dp else 16.dp))

                                    StudioActionRow(
                                        lyricsOpen = false,
                                        queueOpen = false,
                                        shuffleEnabled = shuffleModeEnabled,
                                        repeatMode = repeatMode,
                                        autoLoadMore = autoLoadMore,
                                        isVideoTrack = isVideoTrack,
                                        showVideoControl = supportsVideo,
                                        activeOutput = activeOutput,
                                        onToggleLyrics = { onPlayerStateChange(PlayerInternalState.LYRICS) },
                                        onToggleQueue = { onPlayerStateChange(PlayerInternalState.QUEUE) },
                                        onToggleShuffle = playerConnection::triggerShuffle,
                                        onCycleRepeat = playerConnection.player::toggleRepeatMode,
                                        onToggleAutoLoadMore = onToggleAutoLoadMore,
                                        onOpenOutput = onOpenOutputSheet,
                                        onVideoAction = onVideoAction,
                                    )

                                    if (!ultraCompactHeight) {
                                        Spacer(Modifier.height(2.dp))
                                        StudioAudioOutputCaption(
                                            activeOutput = activeOutput,
                                            onClick = onOpenOutputSheet,
                                        )
                                    }
                                }
                            }
                        }

                        PlayerInternalState.LYRICS -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = gutter / 2, end = gutter),
                            ) {
                                Lyrics(
                                    sliderPositionProvider = { sliderPosition },
                                    onClose = { onPlayerStateChange(PlayerInternalState.COVER) },
                                    showBottomActions = false,
                                    bottomEndReservedPadding = 0.dp,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                StudioCircleGlyph(
                                    iconRes = R.drawable.solar_more_horiz,
                                    contentDescription = stringResource(R.string.studio_lyrics_menu),
                                    onClick = {
                                        mediaMetadata?.let { meta ->
                                            menuState.show {
                                                LyricsMenu(
                                                    lyricsProvider = { currentLyrics },
                                                    mediaMetadataProvider = { meta },
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 2.dp),
                                )
                            }
                        }

                        PlayerInternalState.QUEUE -> {
                            StudioInlineQueuePanel(
                                navController = navController,
                                playerBottomSheetState = state,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = gutter / 2, end = gutter),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSleeveArtwork(
    mediaMetadata: MediaMetadata?,
    coverResolution: CoverResolution,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    isVideoTrack: Boolean,
    isSheetVisible: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSwipeUpQueue: () -> Unit,
    onSwipeDownCollapse: () -> Unit,
    onEnterFullscreenVideo: () -> Unit,
    showSwitchToVideoPill: Boolean = false,
    onSwitchToVideo: () -> Unit = {},
    bouncy: Boolean,
    modifier: Modifier = Modifier,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val videoSize by playerConnection.videoSize.collectAsState()
    val hasRenderedVideoFrame by playerConnection.hasRenderedVideoFrame.collectAsState()
    val crossfadeState by playerConnection.crossfadeState.collectAsState()

    val targetScale = when {
        isVideoTrack -> 1f
        !isPlaying -> 0.86f
        isScrubbing -> 0.94f
        else -> 1f
    }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (bouncy) {
            spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow,
            )
        } else {
            tween(durationMillis = 480, easing = ArtworkScaleEasing)
        },
        label = "studioArtworkScale",
    )

    val videoAspect = if (videoSize.width > 0 && videoSize.height > 0) {
        (videoSize.width.toFloat() / videoSize.height.toFloat()).coerceIn(0.56f, 2.39f)
    } else {
        16f / 9f
    }

    val aspect = if (isVideoTrack) videoAspect else 1f
    val shape = if (isVideoTrack) ContinuousRoundedRectangle(14.dp) else RoundedCornerShape(STUDIO_ART_CORNER)

    var horizDrag by remember { mutableFloatStateOf(0f) }
    var vertDrag by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .aspectRatio(aspect)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(elevation = 16.dp, shape = shape, clip = false)
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.22f))
            .pointerInput(canSkipPrevious, canSkipNext) {
                detectHorizontalDragGestures(
                    onDragStart = { horizDrag = 0f },
                    onDragEnd = {
                        if (horizDrag < -110f && canSkipNext) {
                            onNext()
                        } else if (horizDrag > 110f && canSkipPrevious) {
                            onPrevious()
                        }
                        horizDrag = 0f
                    },
                    onDragCancel = { horizDrag = 0f },
                ) { _, dragAmount ->
                    horizDrag += dragAmount
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { vertDrag = 0f },
                    onDragEnd = {
                        if (vertDrag < -120f) {
                            onSwipeUpQueue()
                        } else if (vertDrag > 140f) {
                            onSwipeDownCollapse()
                        }
                        vertDrag = 0f
                    },
                    onDragCancel = { vertDrag = 0f },
                ) { _, dragAmount ->
                    vertDrag += dragAmount
                }
            }
            .testTag("studio_artwork_stage"),
        contentAlignment = Alignment.Center,
    ) {
        val incomingCrossfadeMeta = if (crossfadeState.isActive) crossfadeState.incomingMetadata else null
        val fadeProgress = crossfadeState.progress.coerceIn(0f, 1f)
        val outAlpha = if (incomingCrossfadeMeta != null) (1f - fadeProgress * 0.92f).coerceIn(0f, 1f) else 1f
        val outScale = if (incomingCrossfadeMeta != null) 1f - fadeProgress * 0.05f else 1f

        if (isVideoTrack) {
            PlayerVideoStage(
                playerConnection = playerConnection,
                mediaMetadata = mediaMetadata,
                coverResolution = coverResolution,
                isSheetExpandedOrVisible = isSheetVisible,
                hasRenderedVideoFrame = hasRenderedVideoFrame,
                onEnterFullscreenVideo = onEnterFullscreenVideo,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (mediaMetadata?.isLocal == true) {
            AsyncImageLocal(
                image = { imageCache.getLocalThumbnail(mediaMetadata.localPath, false) },
                contentDescription = mediaMetadata.title,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = outAlpha
                        scaleX = outScale
                        scaleY = outScale
                    },
                contentScale = ContentScale.Crop,
            )
        } else {
            AsyncImage(
                model = mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                contentDescription = mediaMetadata?.title,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = outAlpha
                        scaleX = outScale
                        scaleY = outScale
                    },
                contentScale = ContentScale.Crop,
            )
        }

        if (incomingCrossfadeMeta != null && !isVideoTrack) {
            val inScale = 1.05f - fadeProgress * 0.05f
            if (incomingCrossfadeMeta.isLocal) {
                AsyncImageLocal(
                    image = { imageCache.getLocalThumbnail(incomingCrossfadeMeta.localPath, false) },
                    contentDescription = incomingCrossfadeMeta.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = fadeProgress
                            scaleX = inScale
                            scaleY = inScale
                        },
                    contentScale = ContentScale.Crop,
                )
            } else {
                AsyncImage(
                    model = incomingCrossfadeMeta.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                    contentDescription = incomingCrossfadeMeta.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = fadeProgress
                            scaleX = inScale
                            scaleY = inScale
                        },
                    contentScale = ContentScale.Crop,
                )
            }
            // Subtle bottom progress bar sweeping across the artwork edge during active crossfade
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.22f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fadeProgress)
                        .background(Color.White.copy(alpha = 0.92f)),
                )
            }
        }

        if (showSwitchToVideoPill && !isVideoTrack) {
            // user hit Song and lost the Video button like a vanished sock, keep the exact pill right here
            Surface(
                color = Color.Black.copy(alpha = 0.52f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.video_mode_song),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onSwitchToVideo)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("artwork_switch_to_video_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.video_mode_video),
                            color = Color.White.copy(alpha = 0.80f),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioImmersiveGestureStage(
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSwipeUpQueue: () -> Unit,
    onSwipeDownCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var horizDrag by remember { mutableFloatStateOf(0f) }
    var vertDrag by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .pointerInput(canSkipPrevious, canSkipNext) {
                detectHorizontalDragGestures(
                    onDragStart = { horizDrag = 0f },
                    onDragEnd = {
                        if (horizDrag < -110f && canSkipNext) {
                            onNext()
                        } else if (horizDrag > 110f && canSkipPrevious) {
                            onPrevious()
                        }
                        horizDrag = 0f
                    },
                    onDragCancel = { horizDrag = 0f },
                ) { _, dragAmount ->
                    horizDrag += dragAmount
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { vertDrag = 0f },
                    onDragEnd = {
                        if (vertDrag < -120f) {
                            onSwipeUpQueue()
                        } else if (vertDrag > 140f) {
                            onSwipeDownCollapse()
                        }
                        vertDrag = 0f
                    },
                    onDragCancel = { vertDrag = 0f },
                ) { _, dragAmount ->
                    vertDrag += dragAmount
                }
            }
            .testTag("studio_immersive_gesture_stage"),
    )
}

@Composable
private fun StudioTrackHeaderRow(
    mediaMetadata: MediaMetadata?,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lightInk = LocalStudioLightInk.current
    val chrome = LocalPlayerChrome.current
    val immersiveArtwork = LocalStudioImmersiveArtwork.current
    val titleColor = if (lightInk) Color.White else MaterialTheme.colorScheme.onSurface
    val artistColor = if (immersiveArtwork) Color.White.copy(alpha = 0.84f) else studioInk(0.68f)
    val inkShadow = if (immersiveArtwork) {
        Shadow(
            color = Color.Black.copy(alpha = 0.55f),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f,
        )
    } else {
        Shadow.None
    }
    val playerConnection = LocalPlayerConnection.current
    val crossfadeState = playerConnection?.crossfadeState?.collectAsState()?.value
    val displayMetadata = if (crossfadeState?.isActive == true && crossfadeState.progress >= 0.5f && crossfadeState.incomingMetadata != null) {
        crossfadeState.incomingMetadata
    } else {
        mediaMetadata
    }
    val artistsText = remember(displayMetadata?.artists) {
        displayMetadata?.artists?.joinToString(", ") { it.name }.orEmpty()
    }.ifBlank { stringResource(R.string.unknown) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .additiveChrome(chrome && lightInk && !immersiveArtwork),
        ) {
            AnimatedContent(
                targetState = displayMetadata?.title ?: stringResource(R.string.unknown),
                transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(240)) },
                label = "studioTitleCrossfade",
            ) { titleText ->
                StudioMarqueeText(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        shadow = inkShadow,
                    ),
                    color = titleColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            displayMetadata?.album?.id?.let { albumId ->
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onOpenAlbum(albumId) }
                            } ?: Modifier
                        ),
                )
            }
            Spacer(Modifier.height(2.dp))
            AnimatedContent(
                targetState = artistsText,
                transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(240)) },
                label = "studioArtistCrossfade",
            ) { artistLine ->
                StudioMarqueeText(
                    text = artistLine,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        shadow = inkShadow,
                    ),
                    color = artistColor,
                    startDelayMillis = 2800L,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            displayMetadata?.artists?.firstOrNull()?.id?.let { artistId ->
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onOpenArtist(artistId) }
                            } ?: Modifier
                        ),
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioCircleGlyph(
                iconRes = if (isLiked) R.drawable.solar_heart_bold else R.drawable.solar_heart_linear,
                contentDescription = stringResource(
                    if (isLiked) R.string.studio_remove_like else R.string.video_like
                ),
                active = isLiked,
                activeTint = if (isLiked) Color(0xFFFF4D67) else null,
                onClick = onToggleLike,
                modifier = Modifier.testTag("studio_favorite_button"),
            )
            StudioCircleGlyph(
                iconRes = R.drawable.solar_more_horiz,
                contentDescription = stringResource(R.string.video_more_options),
                onClick = onOpenMenu,
                modifier = Modifier.testTag("studio_more_button"),
            )
        }
    }
}

@Composable
private fun StudioCollapsedTrackHeader(
    mediaMetadata: MediaMetadata?,
    coverResolution: CoverResolution,
    isLiked: Boolean,
    isLyricsMode: Boolean,
    onTapCover: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lightInk = LocalStudioLightInk.current
    val titleColor = if (lightInk) Color.White else MaterialTheme.colorScheme.onSurface
    val artistColor = studioInk(0.68f)
    val artistsText = remember(mediaMetadata?.artists) {
        mediaMetadata?.artists?.joinToString(", ") { it.name }.orEmpty()
    }.ifBlank { stringResource(R.string.unknown) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .shadow(6.dp, RoundedCornerShape(8.dp), clip = false)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(onClick = onTapCover)
                .testTag("studio_collapsed_cover"),
        ) {
            if (mediaMetadata?.isLocal == true) {
                AsyncImageLocal(
                    image = { imageCache.getLocalThumbnail(mediaMetadata.localPath, true) },
                    contentDescription = stringResource(R.string.action_back),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                AsyncImage(
                    model = mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                    contentDescription = stringResource(R.string.action_back),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onTapCover),
        ) {
            StudioMarqueeText(
                text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                ),
                color = titleColor,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(2.dp))
            StudioMarqueeText(
                text = artistsText,
                style = MaterialTheme.typography.bodyMedium,
                color = artistColor,
                startDelayMillis = 2500L,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.width(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioCircleGlyph(
                iconRes = if (isLiked) R.drawable.solar_heart_bold else R.drawable.solar_heart_linear,
                contentDescription = stringResource(
                    if (isLiked) R.string.studio_remove_like else R.string.video_like
                ),
                active = isLiked,
                activeTint = if (isLiked) Color(0xFFFF4D67) else null,
                onClick = onToggleLike,
            )
            StudioCircleGlyph(
                iconRes = R.drawable.solar_more_horiz,
                contentDescription = stringResource(
                    if (isLyricsMode) R.string.studio_lyrics_menu else R.string.video_more_options
                ),
                onClick = onOpenMenu,
            )
        }
    }
}

@Composable
private fun StudioSlidingDeck(
    visible: Boolean,
    reveal: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var mounted by remember { mutableStateOf(visible) }
    val alpha = remember { Animatable(1f) }

    LaunchedEffect(visible) {
        if (visible) {
            alpha.snapTo(1f)
            mounted = true
            reveal.animateTo(
                1f,
                tween(durationMillis = 360, easing = FastOutSlowInEasing),
            )
        } else {
            reveal.animateTo(
                0f,
                tween(durationMillis = 360, easing = FastOutSlowInEasing),
            )
            mounted = false
        }
    }

    if (mounted) {
        Box(
            modifier = modifier
                .graphicsLayer {
                    this.alpha = alpha.value
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0))
                    val animatedHeight = (placeable.height * reveal.value)
                        .roundToInt()
                        .coerceIn(constraints.minHeight, constraints.maxHeight)
                    layout(placeable.width, animatedHeight) {
                        placeable.placeRelative(0, 0)
                    }
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent()
                    }
                },
        ) {
            content()
        }
    }
}

@Composable
private fun StudioInlineQueuePanel(
    navController: NavController,
    playerBottomSheetState: BottomSheetState,
    modifier: Modifier = Modifier,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val lightInk = LocalStudioLightInk.current

    val queueWindows by playerConnection.queueWindows.collectAsState()
    val currentWindowIndex by playerConnection.currentWindowIndex.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val locked by rememberPreference(PlaylistEditLockKey, defaultValue = false)

    val lazyListState = rememberLazyListState()
    val mutableQueueWindows = remember { mutableStateListOf<Timeline.Window>() }
    var dragInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(queueWindows) {
        mutableQueueWindows.apply {
            clear()
            addAll(queueWindows)
        }
    }

    LaunchedEffect(currentWindowIndex) {
        if (currentWindowIndex in mutableQueueWindows.indices) {
            lazyListState.animateScrollToItem(currentWindowIndex)
        }
    }

    val reorderableState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
    ) { from, to ->
        dragInfo = (dragInfo?.first ?: from.index) to to.index
        mutableQueueWindows.move(from.index, to.index)
    }

    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            dragInfo?.let { (from, to) ->
                queueBoard.moveSong(from, to, playerConnection.service)
                playerConnection.player.moveMediaItem(from, to)
                dragInfo = null
            }
        }
    }

    val keepScrollInsideList = remember(lazyListState) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) = available
            override suspend fun onPreFling(available: Velocity) =
                if (available.y > 0f && !lazyListState.canScrollBackward) available else Velocity.Zero
            override suspend fun onPostFling(consumed: Velocity, available: Velocity) = available
        }
    }

    val primaryText = if (lightInk) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = studioInk(0.62f)

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.up_next),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = primaryText,
                )
                Text(
                    text = pluralStringResource(R.plurals.n_song, mutableQueueWindows.size, mutableQueueWindows.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = secondaryText,
                )
            }

            if (mutableQueueWindows.isNotEmpty()) {
                TextButton(
                    onClick = {
                        playerConnection.player.stop()
                        playerConnection.player.clearMediaItems()
                        playerConnection.service.deInitQueue()
                    },
                    modifier = Modifier.testTag("studio_clear_queue_button"),
                ) {
                    Text(
                        text = stringResource(R.string.studio_clear_queue),
                        color = primaryText.copy(alpha = 0.85f),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .nestedScroll(keepScrollInsideList)
                .fadingEdge(top = 12.dp, bottom = 24.dp),
        ) {
            itemsIndexed(
                items = mutableQueueWindows,
                key = { _, item -> item.uid.hashCode() },
            ) { index, window ->
                ReorderableItem(
                    state = reorderableState,
                    key = window.uid.hashCode(),
                ) {
                    val isActive = index == currentWindowIndex
                    val currentItem by rememberUpdatedState(window)
                    val metadata = window.mediaItem.metadata

                    if (metadata != null) {
                        val rowContent: @Composable () -> Unit = {
                            val rowSurface = when {
                                isActive && lightInk -> Color.White.copy(alpha = 0.16f)
                                isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                lightInk -> Color.White.copy(alpha = 0.05f)
                                else -> Color.Transparent
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(rowSurface),
                            ) {
                                MediaMetadataListItem(
                                    mediaMetadata = metadata,
                                    isSelected = false,
                                    isActive = isActive,
                                    isPlaying = isPlaying && isActive,
                                    titleColor = primaryText,
                                    subtitleColor = secondaryText,
                                    activeContainerColor = Color.Transparent,
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    menuState.show {
                                                        PlayerMenu(
                                                            mediaMetadata = metadata,
                                                            navController = navController,
                                                            playerBottomSheetState = playerBottomSheetState,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.solar_more_vert),
                                                    contentDescription = stringResource(R.string.video_more_options),
                                                    tint = primaryText.copy(alpha = 0.78f),
                                                )
                                            }

                                            if (!locked) {
                                                IconButton(
                                                    onClick = {},
                                                    modifier = Modifier.draggableHandle(),
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.solar_drag_handle),
                                                        contentDescription = stringResource(R.string.studio_reorder),
                                                        tint = primaryText.copy(alpha = 0.65f),
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (index == currentWindowIndex) {
                                                playerConnection.player.togglePlayPause()
                                            } else {
                                                val targetIdx = window.firstPeriodIndex
                                                playerConnection.seekToQueueIndex(targetIdx)
                                            }
                                        },
                                )
                            }
                        }

                        if (locked) {
                            rowContent()
                        } else {
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { dismissValue ->
                                    if (dismissValue != SwipeToDismissBoxValue.Settled) {
                                        val idx = currentItem.firstPeriodIndex
                                        if (idx in 0 until playerConnection.player.mediaItemCount &&
                                            queueBoard.removeCurrentQueueSong(idx, playerConnection.service)
                                        ) {
                                            playerConnection.player.removeMediaItem(idx)
                                        }
                                        true
                                    } else {
                                        false
                                    }
                                },
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                enableDismissFromStartToEnd = false,
                                backgroundContent = {
                                    if (dismissState.dismissDirection != SwipeToDismissBoxValue.Settled) {
                                        val bgColor by animateColorAsState(
                                            targetValue = if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                            },
                                            label = "studioQueueDismissColor",
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(vertical = 4.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(bgColor),
                                            contentAlignment = Alignment.CenterEnd,
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.solar_trash),
                                                contentDescription = stringResource(R.string.studio_remove_from_queue),
                                                tint = if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
                                                    MaterialTheme.colorScheme.onError
                                                } else {
                                                    MaterialTheme.colorScheme.onErrorContainer
                                                },
                                                modifier = Modifier.padding(end = 16.dp),
                                            )
                                        }
                                    }
                                },
                                content = { rowContent() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioLiveLyricStrip(
    parsedSyncedLines: List<LyricsEntry>,
    sliderPositionProvider: () -> Long?,
    isPlaying: Boolean,
    textColor: Color,
    isLightBackground: Boolean,
    lyricsTextSize: Float,
    lyricsFont: LyricsFont,
    animationStyle: LyricsAnimationStyle,
    onOpenLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    if (parsedSyncedLines.isEmpty()) return

    val livePosState = remember(parsedSyncedLines) {
        mutableLongStateOf(playerConnection.player.currentPosition.coerceAtLeast(0L))
    }

    LaunchedEffect(parsedSyncedLines, playerConnection, isPlaying) {
        var lastPlayerPos = playerConnection.player.currentPosition.coerceAtLeast(0L)
        var lastUpdateMs = System.nanoTime() / 1_000_000L
        while (isActive) {
            val scrubPos = sliderPositionProvider()
            val playingNow = playerConnection.player.isPlaying
            if (playingNow || scrubPos != null) {
                withFrameNanos { }
            } else {
                delay(80L)
            }
            val nowMs = System.nanoTime() / 1_000_000L
            val playerPos = playerConnection.player.currentPosition.coerceAtLeast(0L)
            val resolved = if (scrubPos != null) {
                lastPlayerPos = scrubPos
                lastUpdateMs = nowMs
                scrubPos
            } else {
                if (playerPos != lastPlayerPos || !playingNow) {
                    lastPlayerPos = playerPos
                    lastUpdateMs = nowMs
                }
                val elapsed = (nowMs - lastUpdateMs).coerceAtLeast(0L)
                lastPlayerPos + (if (playingNow) elapsed else 0L)
            }
            if (livePosState.longValue != resolved) {
                livePosState.longValue = resolved
            }
        }
    }

    val activeIndex by remember(parsedSyncedLines) {
        derivedStateOf {
            LyricsUtils.findCurrentLineIndex(parsedSyncedLines, livePosState.longValue)
        }
    }

    val activeEntry = parsedSyncedLines.getOrNull(activeIndex)?.takeIf { it.text.isNotBlank() }
    val nextEntryTime = parsedSyncedLines.getOrNull(activeIndex + 1)?.time

    AnimatedContent(
        targetState = activeEntry,
        transitionSpec = {
            if (animationStyle == LyricsAnimationStyle.NONE) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (fadeIn(tween(190, easing = FastOutSlowInEasing)) + slideInVertically(tween(190, easing = FastOutSlowInEasing)) { it / 4 }) togetherWith
                    (fadeOut(tween(130, easing = FastOutSlowInEasing)) + slideOutVertically(tween(130, easing = FastOutSlowInEasing)) { -it / 4 })
            }
        },
        label = "studioLiveLyricStrip",
        modifier = modifier,
    ) { entry ->
        if (entry != null) {
            MetroLyricsLine(
                entry = entry,
                nextEntryTime = nextEntryTime,
                playbackPositionProvider = { livePosState.longValue },
                isSynced = true,
                isActive = true,
                distanceFromCurrent = 0,
                lyricsTextPosition = LyricsPosition.LEFT,
                textColor = textColor,
                showRomanized = false,
                showTranslated = false,
                onClick = onOpenLyrics,
                onLongClick = onOpenLyrics,
                isSelected = false,
                isSelectionModeActive = false,
                isAutoScrollActive = true,
                expressiveAccent = textColor,
                bgVisible = false,
                isLightBackground = isLightBackground,
                lyricsTextSize = lyricsTextSize,
                compactMode = true,
                lyricsFont = lyricsFont,
                animationStyle = animationStyle,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
