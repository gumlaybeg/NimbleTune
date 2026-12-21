@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.gumlaybeg.nimbletune.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.VideoQuality
import com.gumlaybeg.nimbletune.db.entities.LyricsEntity
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.lyrics.LyricsUtils
import com.gumlaybeg.nimbletune.playback.MusicVideoEngine
import com.gumlaybeg.nimbletune.playback.PlayerConnection
import com.gumlaybeg.nimbletune.ui.component.AsyncImageLocal
import com.gumlaybeg.nimbletune.ui.component.BottomSheetState
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.fresnel.ContinuousRoundedRectangle
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet
import com.gumlaybeg.nimbletune.ui.fresnel.IosTypography
import com.gumlaybeg.nimbletune.ui.menu.PitchTempoDialog
import com.gumlaybeg.nimbletune.ui.menu.PlayerMenu
import com.gumlaybeg.nimbletune.ui.utils.imageCache
import com.gumlaybeg.nimbletune.ui.utils.resize
import com.gumlaybeg.nimbletune.utils.makeTimeString
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs

enum class VideoScaleMode {
    FIT,
    FILL,
    ZOOM,
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun FullscreenVideoScreen(
    playerConnection: PlayerConnection,
    navController: NavController,
    playerBottomSheetState: BottomSheetState,
    onExit: () -> Unit,
    isFullscreenActive: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val menuState = LocalMenuState.current

    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val videoSize by playerConnection.videoSize.collectAsState()
    val hasRenderedVideoFrame by playerConnection.hasRenderedVideoFrame.collectAsState()
    val playbackClient by playerConnection.currentPlaybackClient.collectAsState()
    val playbackParameters by playerConnection.playbackParameters.collectAsState()
    val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)
    val videoQualityState by MusicVideoEngine.quality.collectAsState()

    val videoIsBuffering by playerConnection.videoIsBuffering.collectAsState()
    val isLiked = currentSong?.song?.liked == true
    val isBuffering = playbackState == Player.STATE_BUFFERING || videoIsBuffering

    var position by remember { mutableLongStateOf(playerConnection.player.currentPosition.coerceAtLeast(0L)) }
    var duration by remember {
        val raw = playerConnection.player.duration
        mutableLongStateOf(if (raw == C.TIME_UNSET || raw < 0L) 0L else raw)
    }
    var sliderPosition by remember { mutableStateOf<Long?>(null) }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by rememberSaveable { mutableStateOf(false) }
    var scaleMode by rememberSaveable { mutableStateOf(VideoScaleMode.FIT) }
    var captionsEnabled by rememberSaveable { mutableStateOf(true) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }

    var seekFeedbackForward by remember { mutableStateOf<Boolean?>(null) }
    var seekFeedbackSeconds by remember { mutableIntStateOf(0) }
    var seekPulseKey by remember { mutableIntStateOf(0) }

    val parsedLyrics = remember(currentLyrics?.lyrics) {
        val raw = currentLyrics?.lyrics
        if (raw.isNullOrBlank() || raw == LyricsEntity.LYRICS_NOT_FOUND) {
            emptyList()
        } else {
            LyricsUtils.parseLyrics(raw)
        }
    }

    val exitFullscreen: () -> Unit = remember(activity, onExit) {
        {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            onExit()
        }
    }

    BackHandler {
        when {
            showQualitySheet -> showQualitySheet = false
            showQueueSheet -> showQueueSheet = false
            showSpeedDialog -> showSpeedDialog = false
            isLocked -> {
                isLocked = false
                controlsVisible = true
            }
            else -> exitFullscreen()
        }
    }

    // Keep screen awake and immerse system bars while fullscreen video is mounted.
    DisposableEffect(view, activity) {
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLightStatus = insetsController?.isAppearanceLightStatusBars
        val prevLightNav = insetsController?.isAppearanceLightNavigationBars

        view.keepScreenOn = true
        insetsController?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
            hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            view.keepScreenOn = false
            insetsController?.apply {
                show(WindowInsetsCompat.Type.systemBars())
                if (prevLightStatus != null) isAppearanceLightStatusBars = prevLightStatus
                if (prevLightNav != null) isAppearanceLightNavigationBars = prevLightNav
            }
            if (activity != null && !activity.isChangingConfigurations) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Poll playback position smoothly.
    LaunchedEffect(playbackState, isPlaying, mediaMetadata?.id, captionsEnabled) {
        val rawDuration = playerConnection.player.duration
        if (sliderPosition == null) {
            position = playerConnection.player.currentPosition.coerceAtLeast(0L)
            duration = if (rawDuration == C.TIME_UNSET || rawDuration < 0L) 0L else rawDuration
        }
        if (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING) {
            while (isActive) {
                delay(if (captionsEnabled && parsedLyrics.isNotEmpty()) 120L else 180L)
                if (sliderPosition == null) {
                    val d = playerConnection.player.duration
                    position = playerConnection.player.currentPosition.coerceAtLeast(0L)
                    duration = if (d == C.TIME_UNSET || d < 0L) 0L else d
                }
            }
        }
    }

    // Auto-hide HUD while video is playing.
    LaunchedEffect(
        controlsVisible,
        isPlaying,
        isLocked,
        sliderPosition,
        menuState.isVisible,
        showSpeedDialog,
        showQueueSheet,
        showQualitySheet,
    ) {
        if (controlsVisible &&
            isPlaying &&
            sliderPosition == null &&
            !menuState.isVisible &&
            !showSpeedDialog &&
            !showQueueSheet &&
            !showQualitySheet
        ) {
            delay(if (isLocked) 2200L else 3200L)
            controlsVisible = false
        }
    }

    // Auto-clear double-tap seek feedback.
    LaunchedEffect(seekPulseKey) {
        if (seekPulseKey > 0) {
            delay(750L)
            seekFeedbackForward = null
            seekFeedbackSeconds = 0
        }
    }

    var localSurfaceHasFrame by remember(mediaMetadata?.id, mediaMetadata?.isVideo) { mutableStateOf(false) }
    val effectiveHasVideoFrame = hasRenderedVideoFrame || localSurfaceHasFrame
    val activeVideoId = mediaMetadata?.id

    val currentPos = sliderPosition ?: position
    val currentCaptionText = remember(parsedLyrics, currentPos, captionsEnabled) {
        if (!captionsEnabled || parsedLyrics.isEmpty()) null
        else {
            val idx = LyricsUtils.findCurrentLineIndex(parsedLyrics, currentPos)
            parsedLyrics.getOrNull(idx)?.text?.takeIf { it.isNotBlank() }
        }
    }

    val triggerRelativeSeek: (Boolean) -> Unit = { forward ->
        val delta = if (forward) 10_000L else -10_000L
        val maxDur = if (duration > 0L) duration else Long.MAX_VALUE
        val target = (playerConnection.player.currentPosition + delta).coerceIn(0L, maxDur)
        playerConnection.player.seekTo(target)
        position = target
        seekFeedbackSeconds = if (seekFeedbackForward == forward) seekFeedbackSeconds + 10 else 10
        seekFeedbackForward = forward
        seekPulseKey++
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clipToBounds()
            .testTag("fullscreen_video_screen")
            .pointerInput(isLocked, duration) {
                detectTapGestures(
                    onTap = {
                        controlsVisible = !controlsVisible
                    },
                    onDoubleTap = { offset ->
                        if (isLocked) {
                            controlsVisible = true
                        } else {
                            val forward = offset.x >= size.width / 2f
                            triggerRelativeSeek(forward)
                        }
                    }
                )
            }
            .pointerInput(isLocked) {
                var totalVerticalDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalVerticalDrag = 0f },
                    onDragCancel = { totalVerticalDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (!isLocked) {
                            totalVerticalDrag += dragAmount
                        }
                    },
                    onDragEnd = {
                        if (!isLocked && totalVerticalDrag > 160.dp.toPx() && abs(totalVerticalDrag) > 160.dp.toPx()) {
                            exitFullscreen()
                        }
                        totalVerticalDrag = 0f
                    }
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val containerAspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 16f / 9f
        val videoAspect = if (videoSize.width > 0 && videoSize.height > 0) {
            (videoSize.width.toFloat() / videoSize.height.toFloat()).coerceIn(0.45f, 2.6f)
        } else {
            16f / 9f
        }

        val stageModifier = when (scaleMode) {
            VideoScaleMode.FIT -> {
                if (containerAspect > videoAspect) {
                    Modifier.fillMaxHeight().aspectRatio(videoAspect)
                } else {
                    Modifier.fillMaxWidth().aspectRatio(videoAspect)
                }
            }
            VideoScaleMode.FILL -> {
                if (containerAspect > videoAspect) {
                    Modifier.fillMaxWidth().aspectRatio(videoAspect)
                } else {
                    Modifier.fillMaxHeight().aspectRatio(videoAspect)
                }
            }
            VideoScaleMode.ZOOM -> {
                val base = if (containerAspect > videoAspect) {
                    Modifier.fillMaxWidth().aspectRatio(videoAspect)
                } else {
                    Modifier.fillMaxHeight().aspectRatio(videoAspect)
                }
                base.graphicsLayer {
                    scaleX = 1.18f
                    scaleY = 1.18f
                }
            }
        }

        Box(
            modifier = stageModifier,
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = !effectiveHasVideoFrame || mediaMetadata?.isVideo != true,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(240)),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (mediaMetadata?.isLocal == true) {
                    AsyncImageLocal(
                        image = { imageCache.getLocalThumbnail(mediaMetadata?.localPath, false) },
                        contentDescription = mediaMetadata?.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AsyncImage(
                        model = mediaMetadata?.thumbnailUrl?.resize(1080, 1080),
                        contentDescription = mediaMetadata?.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            if (isFullscreenActive && mediaMetadata?.isVideo == true && !activeVideoId.isNullOrBlank()) {
                MusicVideoSurface(
                    videoId = activeVideoId,
                    fit = scaleMode == VideoScaleMode.FIT,
                    priority = 2,
                    onRenderedChanged = { localSurfaceHasFrame = it },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Delayed subtle iOS spinner only if buffering >280ms
        var showDelayedSpinner by remember { mutableStateOf(false) }
        val shouldSpin = isBuffering && (!controlsVisible || !effectiveHasVideoFrame) &&
            playbackClient?.videoQualityLabel != "Audio fallback"
        LaunchedEffect(shouldSpin) {
            if (shouldSpin) {
                delay(280L)
                showDelayedSpinner = true
            } else {
                showDelayedSpinner = false
            }
        }
        AnimatedVisibility(
            visible = showDelayedSpinner,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF1C1C1E).copy(alpha = 0.72f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.4.dp,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        // Double-tap seek feedback indicators
        AnimatedVisibility(
            visible = seekFeedbackForward == false,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 36.dp),
        ) {
            SeekFeedbackPill(
                iconRes = R.drawable.solar_replay_10,
                label = "-${seekFeedbackSeconds}s",
            )
        }

        AnimatedVisibility(
            visible = seekFeedbackForward == true,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 36.dp),
        ) {
            SeekFeedbackPill(
                iconRes = R.drawable.solar_forward_10,
                label = "+${seekFeedbackSeconds}s",
            )
        }

        // Synced lyrics captions overlay
        val captionBottomPadding by animateDpAsState(
            targetValue = when {
                controlsVisible && !isLocked -> if (isLandscape) 136.dp else 196.dp
                else -> if (isLandscape) 24.dp else 36.dp
            },
            animationSpec = tween(220),
            label = "captionBottomPadding",
        )

        AnimatedVisibility(
            visible = currentCaptionText != null,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(horizontal = 24.dp)
                .padding(bottom = captionBottomPadding),
        ) {
            currentCaptionText?.let { caption ->
                Surface(
                    color = Color(0xFF141416).copy(alpha = 0.78f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                    shape = ContinuousRoundedRectangle(12.dp),
                ) {
                    AnimatedContent(
                        targetState = caption,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                        label = "captionLine",
                    ) { line ->
                        Text(
                            text = line,
                            color = Color.White,
                            style = IosTypography.body.copy(fontWeight = FontWeight.Medium),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // Locked overlay unlock pill
        AnimatedVisibility(
            visible = isLocked && controlsVisible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(bottom = 28.dp),
        ) {
            Surface(
                onClick = {
                    isLocked = false
                    controlsVisible = true
                },
                color = Color(0xFF1C1C1E).copy(alpha = 0.76f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f)),
                shape = CircleShape,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("fullscreen_unlock_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.solar_unlock),
                        contentDescription = stringResource(R.string.video_unlock_controls),
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = stringResource(R.string.video_unlock_controls),
                        color = Color.White,
                        style = IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }

        // Authentic Apple Music / iOS AVPlayer Fullscreen HUD
        AnimatedVisibility(
            visible = controlsVisible && !isLocked,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            val iosGlassFill = Color(0xFF1C1C1E).copy(alpha = 0.64f)
            val iosGlassBorder = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f))
            val remainingMs = (duration - currentPos).coerceAtLeast(0L)
            val qualityPillLabel = when (videoQualityState.selected) {
                VideoQuality.AUTO -> videoQualityState.activeHeight?.let { "${it}p" } ?: stringResource(R.string.video_quality_auto)
                VideoQuality.HIGHEST -> videoQualityState.activeHeight?.let { "${it}p Max" } ?: stringResource(R.string.video_quality_highest)
                VideoQuality.Q2160P -> "4K"
                VideoQuality.Q1440P -> "1440p"
                VideoQuality.Q1080P -> "1080p"
                VideoQuality.Q720P -> "720p"
                VideoQuality.Q480P -> "480p"
                VideoQuality.Q360P -> "360p"
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.62f),
                            0.24f to Color.Black.copy(alpha = 0.16f),
                            0.62f to Color.Black.copy(alpha = 0.18f),
                            1f to Color.Black.copy(alpha = 0.86f),
                        )
                    ),
            ) {
                // Top iOS AVPlayer Header Row
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Dismiss pill (×)
                    Surface(
                        onClick = exitFullscreen,
                        shape = CircleShape,
                        color = iosGlassFill,
                        border = iosGlassBorder,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("fullscreen_exit_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                painter = painterResource(R.drawable.solar_close),
                                contentDescription = stringResource(R.string.video_exit_fullscreen),
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    // Grouped utility glass capsule (CC, Quality, Lock, Heart, More)
                    Surface(
                        shape = CircleShape,
                        color = iosGlassFill,
                        border = iosGlassBorder,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            if (parsedLyrics.isNotEmpty()) {
                                IconButton(
                                    onClick = { captionsEnabled = !captionsEnabled },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("fullscreen_captions_button"),
                                ) {
                                    Icon(
                                        painter = painterResource(if (captionsEnabled) R.drawable.solar_lyrics else R.drawable.solar_lyrics_off),
                                        contentDescription = stringResource(R.string.video_captions),
                                        tint = if (captionsEnabled) Color.White else Color.White.copy(alpha = 0.5f),
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        if (playbackClient?.videoQualityLabel != "Audio fallback") {
                                            showQualitySheet = true
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("fullscreen_quality_button"),
                            ) {
                                Text(
                                    text = qualityPillLabel,
                                    color = Color.White,
                                    style = IosTypography.caption1.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }

                            IconButton(
                                onClick = { isLocked = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("fullscreen_lock_button"),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.solar_lock),
                                    contentDescription = stringResource(R.string.video_lock_controls),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            IconButton(
                                onClick = playerConnection::toggleLike,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("fullscreen_like_button"),
                            ) {
                                Icon(
                                    painter = painterResource(if (isLiked) R.drawable.solar_heart_bold else R.drawable.solar_heart_linear),
                                    contentDescription = stringResource(R.string.video_like),
                                    tint = if (isLiked) Color(0xFFFA2D48) else Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            IconButton(
                                onClick = {
                                    menuState.show {
                                        PlayerMenu(
                                            mediaMetadata = mediaMetadata,
                                            navController = navController,
                                            playerBottomSheetState = playerBottomSheetState,
                                            onDismiss = menuState::dismiss,
                                            onOpenFullscreenVideo = null,
                                            onSwitchToAudioOnly = exitFullscreen,
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("fullscreen_more_button"),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.solar_more_vert),
                                    contentDescription = stringResource(R.string.video_more_options),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Center Apple Music / AVPlayer Transport Row (clean glyphs + frosted centerpiece)
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 28.dp else 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TheaterTransportGlyph(
                        iconRes = R.drawable.solar_skip_prev,
                        contentDescription = stringResource(R.string.video_previous),
                        enabled = canSkipPrevious,
                        sizeDp = 44,
                        iconSizeDp = 24,
                        onClick = { playerConnection.player.seekToPrevious() },
                        modifier = Modifier.testTag("fullscreen_prev_button"),
                    )

                    TheaterTransportGlyph(
                        iconRes = R.drawable.solar_replay_10,
                        contentDescription = stringResource(R.string.video_seek_back_10),
                        enabled = true,
                        sizeDp = 46,
                        iconSizeDp = 26,
                        onClick = { triggerRelativeSeek(false) },
                        modifier = Modifier.testTag("fullscreen_replay10_button"),
                    )

                    Surface(
                        onClick = {
                            if (playbackState == Player.STATE_ENDED) {
                                playerConnection.player.seekTo(0, 0)
                                playerConnection.player.playWhenReady = true
                            } else {
                                playerConnection.player.togglePlayPause()
                            }
                        },
                        shape = CircleShape,
                        color = iosGlassFill,
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("fullscreen_play_pause_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            if (isBuffering) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.4.dp,
                                    modifier = Modifier.size(26.dp),
                                )
                            } else {
                                Icon(
                                    painter = painterResource(
                                        when {
                                            playbackState == Player.STATE_ENDED -> R.drawable.solar_replay
                                            isPlaying -> R.drawable.solar_pause
                                            else -> R.drawable.solar_play
                                        }
                                    ),
                                    contentDescription = if (isPlaying) stringResource(R.string.video_pause) else stringResource(R.string.play),
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                    }

                    TheaterTransportGlyph(
                        iconRes = R.drawable.solar_forward_10,
                        contentDescription = stringResource(R.string.video_seek_forward_10),
                        enabled = true,
                        sizeDp = 46,
                        iconSizeDp = 26,
                        onClick = { triggerRelativeSeek(true) },
                        modifier = Modifier.testTag("fullscreen_forward10_button"),
                    )

                    TheaterTransportGlyph(
                        iconRes = R.drawable.solar_skip_next,
                        contentDescription = stringResource(R.string.video_next),
                        enabled = canSkipNext,
                        sizeDp = 44,
                        iconSizeDp = 24,
                        onClick = { playerConnection.player.seekToNext() },
                        modifier = Modifier.testTag("fullscreen_next_button"),
                    )
                }

                // Bottom Edge-to-Edge Apple Music Video Scrubber & Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                        .padding(horizontal = if (isLandscape) 28.dp else 20.dp)
                        .padding(bottom = if (isLandscape) 14.dp else 18.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 12.dp),
                ) {
                    // Song Title + Artist + Quality Tag
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                                color = Color.White,
                                style = IosTypography.title3.copy(
                                    fontSize = if (isLandscape) 18.sp else 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.basicMarquee(iterations = 1, initialDelayMillis = 2000),
                            )
                            Text(
                                text = mediaMetadata?.artists?.joinToString { it.name }
                                    ?.takeIf { it.isNotBlank() } ?: stringResource(R.string.unknown),
                                color = Color.White.copy(alpha = 0.72f),
                                style = IosTypography.subheadline.copy(fontSize = 14.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        playbackClient?.videoQualityLabel?.let { quality ->
                            Surface(
                                onClick = { if (quality != "Audio fallback") showQualitySheet = true },
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                                shape = ContinuousRoundedRectangle(7.dp),
                            ) {
                                Text(
                                    text = quality,
                                    color = Color.White.copy(alpha = 0.94f),
                                    style = IosTypography.caption2.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    // Apple Music iOS expanding capsule scrubber
                    val safeDuration = duration.coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ThinSlider(
                            value = (currentPos.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { fraction ->
                                sliderPosition = (fraction * safeDuration).toLong()
                            },
                            onValueChangeFinished = {
                                sliderPosition?.let { target ->
                                    playerConnection.player.seekTo(target)
                                    position = target
                                }
                                sliderPosition = null
                            },
                            onValueChangeCancelled = {
                                sliderPosition = null
                            },
                            loading = isBuffering && duration <= 0L,
                            idleHeight = 6.dp,
                            activeHeight = 11.dp,
                            activeColor = Color.White.copy(alpha = 0.95f),
                            inactiveColor = Color.White.copy(alpha = 0.26f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fullscreen_seek_slider"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = makeTimeString(currentPos),
                                color = Color.White.copy(alpha = 0.78f),
                                style = IosTypography.caption2.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                            Text(
                                text = if (duration > 0L) "-${makeTimeString(remainingMs)}" else makeTimeString(duration),
                                color = Color.White.copy(alpha = 0.62f),
                                style = IosTypography.caption2.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }

                    // Clean iOS bottom actions row
                    val scaleLabel = when (scaleMode) {
                        VideoScaleMode.FIT -> stringResource(R.string.video_fit_screen)
                        VideoScaleMode.FILL -> stringResource(R.string.video_fill_screen)
                        VideoScaleMode.ZOOM -> stringResource(R.string.video_zoom_crop)
                    }
                    val speedText = if (playbackParameters.speed == 1f) {
                        stringResource(R.string.video_speed)
                    } else {
                        "${((playbackParameters.speed * 100).toInt() / 100f)}x"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TheaterActionChip(
                            iconRes = R.drawable.solar_speed,
                            label = speedText,
                            onClick = { showSpeedDialog = true },
                            modifier = Modifier.testTag("fullscreen_speed_button"),
                        )

                        TheaterActionChip(
                            iconRes = R.drawable.music_note_2_linear,
                            label = stringResource(R.string.video_audio_only),
                            onClick = {
                                playerConnection.setVideoEnabled(false)
                                exitFullscreen()
                            },
                            modifier = Modifier.testTag("fullscreen_audio_only_button"),
                        )

                        TheaterActionChip(
                            iconRes = R.drawable.solar_fullscreen,
                            label = scaleLabel,
                            onClick = {
                                scaleMode = when (scaleMode) {
                                    VideoScaleMode.FIT -> VideoScaleMode.FILL
                                    VideoScaleMode.FILL -> VideoScaleMode.ZOOM
                                    VideoScaleMode.ZOOM -> VideoScaleMode.FIT
                                }
                            },
                            modifier = Modifier.testTag("fullscreen_aspect_button"),
                        )

                        TheaterActionChip(
                            iconRes = R.drawable.playlist_2_linear,
                            label = stringResource(R.string.queue),
                            onClick = { showQueueSheet = true },
                            modifier = Modifier.testTag("fullscreen_queue_button"),
                        )

                        TheaterActionChip(
                            iconRes = R.drawable.solar_refresh,
                            label = stringResource(R.string.video_rotate),
                            onClick = {
                                activity?.requestedOrientation = if (isLandscape) {
                                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                }
                            },
                            modifier = Modifier.testTag("fullscreen_rotate_button"),
                        )
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        PitchTempoDialog(
            onDismiss = { showSpeedDialog = false },
        )
    }

    if (showQualitySheet) {
        MusicVideoQualitySheet(onDismiss = { showQualitySheet = false })
    }

    if (showQueueSheet) {
        FresnelModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.testTag("fullscreen_queue_sheet"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
            ) {
                QueueV2(
                    navController = navController,
                    playerBottomSheetState = playerBottomSheetState,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun TheaterTransportGlyph(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    enabled: Boolean,
    sizeDp: Int,
    iconSizeDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = Color.White.copy(alpha = if (enabled) 0.96f else 0.34f),
            modifier = Modifier.size(iconSizeDp.dp),
        )
    }
}

@Composable
private fun TheaterActionChip(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0xFF1C1C1E).copy(alpha = 0.62f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.94f),
                style = IosTypography.caption1.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SeekFeedbackPill(
    @DrawableRes iconRes: Int,
    label: String,
) {
    Surface(
        color = Color(0xFF1C1C1E).copy(alpha = 0.72f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f)),
        shape = CircleShape,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
