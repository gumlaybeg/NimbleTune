@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.gumlaybeg.nimbletune.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionDisabled
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.db.entities.LyricsEntity
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.lyrics.LyricsUtils
import com.gumlaybeg.nimbletune.playback.PlayerConnection
import com.gumlaybeg.nimbletune.ui.component.AsyncImageLocal
import com.gumlaybeg.nimbletune.ui.component.BottomSheetState
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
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

    val isLiked = currentSong?.song?.liked == true
    val isBuffering = playbackState == Player.STATE_BUFFERING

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
                delay(if (captionsEnabled && parsedLyrics.isNotEmpty()) 120L else 200L)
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
    ) {
        if (controlsVisible &&
            isPlaying &&
            sliderPosition == null &&
            !menuState.isVisible &&
            !showSpeedDialog &&
            !showQueueSheet
        ) {
            delay(if (isLocked) 2200L else 3500L)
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

    val textureView = remember { TextureView(context) }
    var localSurfaceHasFrame by remember(mediaMetadata?.id, mediaMetadata?.isVideo) { mutableStateOf(false) }
    val effectiveHasVideoFrame = hasRenderedVideoFrame || localSurfaceHasFrame
    DisposableEffect(
        playerConnection.player,
        textureView,
        isFullscreenActive,
        mediaMetadata?.id,
        mediaMetadata?.isVideo,
    ) {
        var attached = textureView.isAttachedToWindow
        fun syncBinding() {
            if (isFullscreenActive && attached && mediaMetadata?.isVideo == true) {
                playerConnection.player.setVideoTextureView(textureView)
                if (!playerConnection.isPlaying.value &&
                    playerConnection.playbackState.value == Player.STATE_READY &&
                    videoSize.width > 0 &&
                    !effectiveHasVideoFrame
                ) {
                    playerConnection.player.seekTo(playerConnection.player.currentPosition)
                }
            } else {
                playerConnection.player.clearVideoTextureView(textureView)
            }
        }
        val surfaceListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: android.graphics.SurfaceTexture, width: Int, height: Int) {
                syncBinding()
            }

            override fun onSurfaceTextureSizeChanged(surface: android.graphics.SurfaceTexture, width: Int, height: Int) {}

            override fun onSurfaceTextureDestroyed(surface: android.graphics.SurfaceTexture): Boolean {
                localSurfaceHasFrame = false
                return true
            }

            override fun onSurfaceTextureUpdated(surface: android.graphics.SurfaceTexture) {
                if (!localSurfaceHasFrame) {
                    localSurfaceHasFrame = true
                }
            }
        }
        val attachListener = object : android.view.View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: android.view.View) {
                attached = true
                syncBinding()
            }

            override fun onViewDetachedFromWindow(v: android.view.View) {
                attached = false
                playerConnection.player.clearVideoTextureView(textureView)
            }
        }
        textureView.surfaceTextureListener = surfaceListener
        textureView.addOnAttachStateChangeListener(attachListener)
        syncBinding()
        onDispose {
            textureView.removeOnAttachStateChangeListener(attachListener)
            if (textureView.surfaceTextureListener === surfaceListener) {
                textureView.surfaceTextureListener = null
            }
            playerConnection.player.clearVideoTextureView(textureView)
        }
    }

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
            AndroidView(
                factory = { textureView },
                modifier = Modifier.fillMaxSize(),
            )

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
        }

        // Buffering spinner when HUD is hidden or loading initial video frames
        if (isBuffering && (!controlsVisible || !effectiveHasVideoFrame)) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(32.dp),
                )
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
                icon = Icons.Rounded.Replay10,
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
                icon = Icons.Rounded.Forward10,
                label = "+${seekFeedbackSeconds}s",
            )
        }

        // Synced lyrics captions overlay
        val captionBottomPadding by animateDpAsState(
            targetValue = when {
                controlsVisible && !isLocked -> if (isLandscape) 120.dp else 156.dp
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
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    AnimatedContent(
                        targetState = caption,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                        label = "captionLine",
                    ) { line ->
                        Text(
                            text = line,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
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
                color = Color.Black.copy(alpha = 0.78f),
                shape = CircleShape,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("fullscreen_unlock_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = stringResource(R.string.video_unlock_controls),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.video_unlock_controls),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Full Theater HUD (Top Bar, Center Transport, Bottom Seek + Actions)
        AnimatedVisibility(
            visible = controlsVisible && !isLocked,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Subtle top scrim + bar
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.82f),
                                    Color.Black.copy(alpha = 0.42f),
                                    Color.Transparent,
                                )
                            )
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = exitFullscreen,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fullscreen_exit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = stringResource(R.string.video_exit_fullscreen),
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .basicMarquee(iterations = 1, initialDelayMillis = 2000),
                                )
                                playbackClient?.videoQualityLabel?.let { quality ->
                                    Surface(
                                        color = Color.White.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = quality,
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = mediaMetadata?.artists?.joinToString { it.name }
                                    ?.takeIf { it.isNotBlank() } ?: stringResource(R.string.unknown),
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (parsedLyrics.isNotEmpty()) {
                            IconButton(
                                onClick = { captionsEnabled = !captionsEnabled },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("fullscreen_captions_button"),
                            ) {
                                Icon(
                                    imageVector = if (captionsEnabled) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionDisabled,
                                    contentDescription = stringResource(R.string.video_captions),
                                    tint = if (captionsEnabled) MaterialTheme.colorScheme.primary else Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }

                        IconButton(
                            onClick = { isLocked = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fullscreen_lock_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.video_lock_controls),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        IconButton(
                            onClick = playerConnection::toggleLike,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fullscreen_like_button"),
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.video_like),
                                tint = if (isLiked) MaterialTheme.colorScheme.error else Color.White,
                                modifier = Modifier.size(22.dp),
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
                                .size(48.dp)
                                .testTag("fullscreen_more_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.video_more_options),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // Center Transport Controls
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 28.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TheaterTransportButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.video_previous),
                        enabled = canSkipPrevious,
                        sizeDp = 48,
                        iconSizeDp = 28,
                        onClick = { playerConnection.player.seekToPrevious() },
                        modifier = Modifier.testTag("fullscreen_prev_button"),
                    )

                    TheaterTransportButton(
                        icon = Icons.Rounded.Replay10,
                        contentDescription = stringResource(R.string.video_seek_back_10),
                        enabled = true,
                        sizeDp = 48,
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
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("fullscreen_play_pause_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            if (isBuffering) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(32.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = when {
                                        playbackState == Player.STATE_ENDED -> Icons.Rounded.Replay
                                        isPlaying -> Icons.Rounded.Pause
                                        else -> Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = if (isPlaying) stringResource(R.string.video_pause) else stringResource(R.string.play),
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }
                    }

                    TheaterTransportButton(
                        icon = Icons.Rounded.Forward10,
                        contentDescription = stringResource(R.string.video_seek_forward_10),
                        enabled = true,
                        sizeDp = 48,
                        iconSizeDp = 26,
                        onClick = { triggerRelativeSeek(true) },
                        modifier = Modifier.testTag("fullscreen_forward10_button"),
                    )

                    TheaterTransportButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.video_next),
                        enabled = canSkipNext,
                        sizeDp = 48,
                        iconSizeDp = 28,
                        onClick = { playerConnection.player.seekToNext() },
                        modifier = Modifier.testTag("fullscreen_next_button"),
                    )
                }

                // Bottom Scrim + Seek Bar + Action Pills
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.52f),
                                    Color.Black.copy(alpha = 0.88f),
                                )
                            )
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = makeTimeString(currentPos),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )

                        val safeDuration = duration.coerceAtLeast(1L)
                        Slider(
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
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fullscreen_seek_slider"),
                        )

                        Text(
                            text = makeTimeString(duration),
                            color = Color.White.copy(alpha = 0.82f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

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
                            icon = Icons.Rounded.Speed,
                            label = speedText,
                            onClick = { showSpeedDialog = true },
                            modifier = Modifier.testTag("fullscreen_speed_button"),
                        )

                        TheaterActionChip(
                            icon = Icons.Rounded.MusicNote,
                            label = stringResource(R.string.video_audio_only),
                            onClick = {
                                playerConnection.setVideoEnabled(false)
                                exitFullscreen()
                            },
                            modifier = Modifier.testTag("fullscreen_audio_only_button"),
                        )

                        TheaterActionChip(
                            icon = Icons.Rounded.AspectRatio,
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
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            label = stringResource(R.string.queue),
                            onClick = { showQueueSheet = true },
                            modifier = Modifier.testTag("fullscreen_queue_button"),
                        )

                        TheaterActionChip(
                            icon = Icons.Rounded.ScreenRotation,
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

    if (showQueueSheet) {
        com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet(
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
private fun TheaterTransportButton(
    icon: ImageVector,
    contentDescription: String?,
    enabled: Boolean,
    sizeDp: Int,
    iconSizeDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = Color.Black.copy(alpha = if (enabled) 0.45f else 0.22f),
        modifier = modifier.size(sizeDp.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = if (enabled) 1f else 0.38f),
                modifier = Modifier.size(iconSizeDp.dp),
            )
        }
    }
}

@Composable
private fun TheaterActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SeekFeedbackPill(
    icon: ImageVector,
    label: String,
) {
    Surface(
        color = Color.Black.copy(alpha = 0.72f),
        shape = CircleShape,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
