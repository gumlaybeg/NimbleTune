package com.gumlaybeg.nimbletune.ui.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Earbuds
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.db.entities.FormatEntity
import com.gumlaybeg.nimbletune.playback.PlaybackClientInfo
import com.gumlaybeg.nimbletune.ui.component.LocalLiquidGlassEnabled
import com.gumlaybeg.nimbletune.ui.component.glassLiftSquash
import com.gumlaybeg.nimbletune.ui.component.liquidGlassRim
import com.gumlaybeg.nimbletune.ui.glasmio.glasmioInteractiveSurface
import com.gumlaybeg.nimbletune.ui.utils.fadingEdge
import com.gumlaybeg.nimbletune.utils.makeTimeString
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/** Whether glyphs/bars are blended into an artwork/mesh backdrop rather than drawn flat. */
internal val LocalPlayerChrome = compositionLocalOf { false }

/** Whether the Studio player uses white-based ink (false only on Light Default background). */
internal val LocalStudioLightInk = compositionLocalOf { true }

/** Whether Studio player is rendering over full-bleed Immersive Artwork. */
internal val LocalStudioImmersiveArtwork = compositionLocalOf { false }

internal const val CHROME_FULL_ALPHA = 0.78f
private const val CHROME_ALPHA_DROP = 0.14f
private val VibrantChromeInk = Color(0xFF9E9E9E).copy(alpha = 1f - CHROME_ALPHA_DROP)
private val BrightChromeInk = Color(0xFFAEAEAE)
private val SliderChromeInk = Color(0xFFB4B4B4)
private const val VIBRANT_CHROME_FLOOR = 0.12f

@Composable
@ReadOnlyComposable
internal fun studioInk(alpha: Float = 1f): Color {
    val lightInk = LocalStudioLightInk.current
    val chrome = LocalPlayerChrome.current
    val base = if (lightInk) Color.White else MaterialTheme.colorScheme.onSurface
    val adjusted = if (lightInk && chrome) (alpha - CHROME_ALPHA_DROP).coerceAtLeast(0.18f) else alpha
    return base.copy(alpha = adjusted)
}

internal fun Modifier.additiveChrome(enabled: Boolean): Modifier =
    if (!enabled) {
        this
    } else {
        drawWithCache {
            val layer = obtainGraphicsLayer().apply { blendMode = BlendMode.Plus }
            onDrawWithContent {
                layer.record { this@onDrawWithContent.drawContent() }
                drawLayer(layer)
            }
        }
    }

internal fun Modifier.vibrantChrome(enabled: Boolean): Modifier =
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        additiveChrome(enabled)
    } else {
        drawWithCache {
            val floor = obtainGraphicsLayer().apply {
                blendMode = BlendMode.Plus
                alpha = VIBRANT_CHROME_FLOOR
            }
            val dodge = obtainGraphicsLayer().apply { blendMode = BlendMode.ColorDodge }
            onDrawWithContent {
                floor.record { this@onDrawWithContent.drawContent() }
                dodge.record { this@onDrawWithContent.drawContent() }
                drawLayer(floor)
                drawLayer(dodge)
            }
        }
    }

/**
 * Capsule scrubber with zero thumb knob that expands smoothly on touch.
 */
@Composable
internal fun ThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    onValueChangeCancelled: (() -> Unit)? = null,
    loading: Boolean = false,
    idleHeight: Dp = 7.dp,
    activeHeight: Dp = 12.dp,
    activeColor: Color = Color.White.copy(alpha = 0.92f),
    inactiveColor: Color = Color.White.copy(alpha = 0.26f),
    vibrant: Boolean = false,
) {
    var dragging by remember { mutableStateOf(false) }
    val height by animateDpAsState(
        targetValue = if (dragging) activeHeight else idleHeight,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "thinSliderHeight",
    )

    var shownLoading by remember { mutableStateOf(loading) }
    var sheenStart by remember { mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(loading) {
        if (loading) {
            sheenStart = System.nanoTime()
            shownLoading = true
        } else {
            val remaining = 550L - (System.nanoTime() - sheenStart) / 1_000_000L
            if (remaining > 0) delay(remaining)
            shownLoading = false
        }
    }

    val fillFactor by animateFloatAsState(
        targetValue = if (shownLoading) 0f else 1f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "thinSliderFillFactor",
    )

    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    val latestOnValueChangeCancelled by rememberUpdatedState(onValueChangeCancelled)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(activeHeight + 22.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val width = size.width.toFloat()
                    if (width <= 0f) return@awaitEachGesture

                    dragging = true
                    var completedNormally = false
                    try {
                        latestOnValueChange((down.position.x / width).coerceIn(0f, 1f))

                        while (true) {
                            val event = awaitPointerEvent()
                            val pointer = event.changes.firstOrNull { it.id == down.id }
                            if (pointer == null) {
                                completedNormally = true
                                break
                            }
                            if (!pointer.pressed) {
                                latestOnValueChange((pointer.position.x / width).coerceIn(0f, 1f))
                                pointer.consume()
                                completedNormally = true
                                break
                            }
                            if (pointer.positionChanged()) {
                                latestOnValueChange((pointer.position.x / width).coerceIn(0f, 1f))
                                pointer.consume()
                            }
                        }
                    } finally {
                        dragging = false
                        if (!completedNormally) {
                            latestOnValueChangeCancelled?.invoke()
                        }
                    }

                    if (completedNormally) {
                        latestOnValueChangeFinished?.invoke()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .vibrantChrome(vibrant),
        ) {
            val radius = CornerRadius(size.height / 2f)
            drawRoundRect(color = inactiveColor, cornerRadius = radius)
            val fraction = value.coerceIn(0f, 1f)
            val filled = size.width * fraction * fillFactor
            if (filled > 0f) {
                drawRoundRect(
                    color = activeColor,
                    size = Size(
                        filled.coerceAtLeast(size.height * fillFactor).coerceAtMost(size.width),
                        size.height,
                    ),
                    cornerRadius = radius,
                )
            }
        }
        AnimatedVisibility(
            visible = shownLoading,
            enter = fadeIn(tween(durationMillis = 360, easing = FastOutSlowInEasing)) +
                scaleIn(
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                    initialScale = 0f,
                    transformOrigin = TransformOrigin(0f, 0.5f),
                ),
            exit = fadeOut(tween(durationMillis = 360, easing = FastOutSlowInEasing)),
        ) {
            MixSheen(
                height = height,
                color = if (vibrant) Color.White.copy(alpha = 0.92f) else activeColor,
            )
        }
    }
}

@Composable
private fun MixSheen(height: Dp, color: Color) {
    val transition = rememberInfiniteTransition(label = "studioMixSheen")
    val phase by transition.animateFloat(
        initialValue = -0.34f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "studioMixSheenPhase",
    )
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val band = size.width * 0.34f
        val x = phase * size.width
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    0.5f to color,
                    1f to Color.Transparent,
                ),
                startX = x,
                endX = x + band,
            ),
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(size.height / 2f),
        )
    }
}

@Composable
internal fun StudioPlaybackOriginCaption(
    text: String,
    onClick: (() -> Unit)?,
    textAlign: TextAlign,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalPlayerChrome.current
    val lightInk = LocalStudioLightInk.current
    val style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.Medium,
        shadow = if (lightInk) {
            Shadow(
                color = Color.Black.copy(alpha = 0.45f),
                offset = Offset(0f, 1f),
                blurRadius = 4f,
            )
        } else {
            Shadow.None
        },
    )
    val baseModifier = modifier
        .additiveChrome(chrome)
        .then(
            if (onClick != null) {
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onClick)
            } else {
                Modifier
            }
        )
        .padding(contentPadding)
    Text(
        text = text,
        style = style,
        color = if (lightInk) Color.White.copy(alpha = if (chrome) CHROME_FULL_ALPHA else 0.85f)
        else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        modifier = baseModifier,
    )
}

private val SCRUBBER_LABEL_LIFT = 9.dp

@Composable
internal fun StudioScrubber(
    currentPosMs: Long,
    durationMs: Long,
    isLoading: Boolean,
    activeAudioFormat: Format?,
    storedFormat: FormatEntity?,
    playbackClient: PlaybackClientInfo?,
    isVideoTrack: Boolean,
    onScrubFraction: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    modifier: Modifier = Modifier,
    onScrubCancelled: (() -> Unit)? = null,
) {
    val chrome = LocalPlayerChrome.current
    val lightInk = LocalStudioLightInk.current
    val immersiveArtwork = LocalStudioImmersiveArtwork.current
    val fraction = if (durationMs > 0L) (currentPosMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val dodged = chrome && lightInk && !immersiveArtwork

    val activeColor = when {
        dodged -> SliderChromeInk
        lightInk -> Color.White.copy(alpha = 0.94f)
        else -> MaterialTheme.colorScheme.primary
    }
    val inactiveColor = when {
        dodged -> SliderChromeInk.copy(alpha = 0.58f)
        immersiveArtwork -> Color.White.copy(alpha = 0.34f)
        lightInk -> Color.White.copy(alpha = 0.26f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val timeColor = when {
        dodged -> BrightChromeInk
        immersiveArtwork -> Color.White.copy(alpha = 0.84f)
        lightInk -> Color.White.copy(alpha = 0.62f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(modifier = modifier.fillMaxWidth()) {
        ThinSlider(
            value = fraction,
            onValueChange = onScrubFraction,
            onValueChangeFinished = onScrubFinished,
            onValueChangeCancelled = onScrubCancelled,
            loading = isLoading && durationMs <= 0L,
            vibrant = dodged,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            modifier = Modifier.testTag("studio_scrubber"),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = -SCRUBBER_LABEL_LIFT),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .vibrantChrome(dodged),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = makeTimeString(currentPosMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = timeColor,
                )
                Text(
                    text = "-" + makeTimeString(maxOf(0L, durationMs - currentPosMs)),
                    style = MaterialTheme.typography.labelMedium,
                    color = timeColor,
                )
            }
            StudioQualityBadge(
                activeAudioFormat = activeAudioFormat,
                storedFormat = storedFormat,
                playbackClient = playbackClient,
                isVideoTrack = isVideoTrack,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
internal fun StudioQualityBadge(
    activeAudioFormat: Format?,
    storedFormat: FormatEntity?,
    playbackClient: PlaybackClientInfo?,
    isVideoTrack: Boolean,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalPlayerChrome.current
    val lightInk = LocalStudioLightInk.current
    val immersiveArtwork = LocalStudioImmersiveArtwork.current
    val dodged = chrome && lightInk && !immersiveArtwork
    val label = remember(activeAudioFormat, storedFormat, playbackClient, isVideoTrack) {
        formatQualityBadgeText(
            activeAudioFormat = activeAudioFormat,
            storedFormat = storedFormat,
            playbackClient = playbackClient,
            isVideoTrack = isVideoTrack,
        )
    } ?: return

    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            shadow = if (immersiveArtwork) {
                Shadow(
                    color = Color.Black.copy(alpha = 0.55f),
                    offset = Offset(0f, 1f),
                    blurRadius = 4f,
                )
            } else {
                Shadow.None
            },
        ),
        color = when {
            dodged -> BrightChromeInk
            immersiveArtwork -> Color.White.copy(alpha = 0.84f)
            lightInk -> Color.White.copy(alpha = 0.62f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.vibrantChrome(dodged),
    )
}

private fun formatQualityBadgeText(
    activeAudioFormat: Format?,
    storedFormat: FormatEntity?,
    playbackClient: PlaybackClientInfo?,
    isVideoTrack: Boolean,
): String? {
    if (isVideoTrack && !playbackClient?.videoQualityLabel.isNullOrBlank()) {
        return playbackClient?.videoQualityLabel
    }
    val mime = activeAudioFormat?.sampleMimeType ?: storedFormat?.mimeType
    val codec = when {
        mime == null -> null
        mime.contains("opus", ignoreCase = true) -> "Opus"
        mime.contains("mp4a", ignoreCase = true) || mime.contains("aac", ignoreCase = true) -> "AAC"
        mime.contains("vorbis", ignoreCase = true) -> "Vorbis"
        mime.contains("flac", ignoreCase = true) -> "FLAC"
        mime.contains("alac", ignoreCase = true) -> "ALAC"
        mime.contains("mpeg", ignoreCase = true) -> "MP3"
        else -> mime.substringAfter('/').uppercase(Locale.ROOT)
    }
    val sampleRate = activeAudioFormat?.sampleRate?.takeIf { it > 0 } ?: storedFormat?.sampleRate
    val bitrateBps = activeAudioFormat?.bitrate?.takeIf { it > 0 } ?: storedFormat?.bitrate?.takeIf { it > 0 }
    val parts = buildList {
        codec?.let(::add)
        sampleRate?.let { add("%.1f kHz".format(Locale.ROOT, it / 1000f)) }
        bitrateBps?.let { add("${(it / 1000f).roundToInt()} kbps") }
    }
    return parts.joinToString(" · ").takeIf { it.isNotEmpty() }
}

@Composable
internal fun StudioTransportRow(
    isPlaying: Boolean,
    isBuffering: Boolean,
    isEnded: Boolean,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val lightInk = LocalStudioLightInk.current
    val primaryTint = if (lightInk) Color.White else MaterialTheme.colorScheme.onSurface
    val playSize = if (compact) 56.dp else 72.dp
    val playTouch = if (compact) 74.dp else 90.dp
    val skipSize = if (compact) 42.dp else 50.dp

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StudioTransportButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = stringResource(R.string.video_previous),
            iconSize = skipSize,
            touchSize = 56.dp,
            enabled = previousEnabled,
            tint = primaryTint,
            onClick = onPrevious,
            modifier = Modifier.testTag("studio_previous_button"),
        )

        if (isBuffering) {
            Box(
                modifier = Modifier
                    .size(playTouch)
                    .testTag("studio_buffering_indicator"),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = primaryTint,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(if (compact) 30.dp else 38.dp),
                )
            }
        } else {
            StudioTransportButton(
                icon = when {
                    isEnded -> Icons.Rounded.Replay
                    isPlaying -> Icons.Rounded.Pause
                    else -> Icons.Rounded.PlayArrow
                },
                contentDescription = stringResource(
                    when {
                        isEnded -> R.string.studio_replay
                        isPlaying -> R.string.video_pause
                        else -> R.string.play
                    }
                ),
                iconSize = playSize,
                touchSize = playTouch,
                enabled = true,
                tint = primaryTint,
                onClick = onPlayPause,
                modifier = Modifier.testTag("studio_play_pause_button"),
            )
        }

        StudioTransportButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = stringResource(R.string.video_next),
            iconSize = skipSize,
            touchSize = 56.dp,
            enabled = nextEnabled,
            tint = primaryTint,
            onClick = onNext,
            modifier = Modifier.testTag("studio_next_button"),
        )
    }
}

@Composable
private fun StudioTransportButton(
    icon: ImageVector,
    contentDescription: String,
    iconSize: Dp,
    touchSize: Dp,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.3f,
        label = "transportAlpha",
    )
    Box(
        modifier = modifier
            .size(touchSize)
            .glassLiftSquash(
                interactionSource = interactionSource,
                enabled = enabled,
                liftScale = 1.07f,
                pressScale = 0.87f,
                squashStrength = 0.06f,
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint.copy(alpha = alpha),
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
internal fun StudioVolumeRow(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    onMuteToggle: () -> Unit,
    onMaxVolume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalPlayerChrome.current
    val lightInk = LocalStudioLightInk.current
    val immersiveArtwork = LocalStudioImmersiveArtwork.current
    val dodged = chrome && lightInk && !immersiveArtwork
    val iconTint = when {
        dodged -> BrightChromeInk
        immersiveArtwork -> Color.White.copy(alpha = 0.86f)
        lightInk -> Color.White.copy(alpha = 0.62f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val activeColor = when {
        dodged -> SliderChromeInk
        lightInk -> Color.White.copy(alpha = 0.94f)
        else -> MaterialTheme.colorScheme.primary
    }
    val inactiveColor = when {
        dodged -> SliderChromeInk.copy(alpha = 0.58f)
        immersiveArtwork -> Color.White.copy(alpha = 0.34f)
        lightInk -> Color.White.copy(alpha = 0.26f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (volume <= 0.01f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeDown,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(22.dp)
                .vibrantChrome(dodged)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onMuteToggle,
                ),
        )
        Spacer(Modifier.width(10.dp))
        ThinSlider(
            value = volume.coerceIn(0f, 1f),
            onValueChange = onVolumeChange,
            idleHeight = 6.dp,
            activeHeight = 10.dp,
            modifier = Modifier
                .weight(1f)
                .testTag("studio_volume_slider"),
            vibrant = dodged,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
        )
        Spacer(Modifier.width(10.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(22.dp)
                .vibrantChrome(dodged)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onMaxVolume,
                ),
        )
    }
}

private val GlassDiscSize = 36.dp

@Composable
internal fun StudioCircleGlyph(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    activeTint: Color? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val chrome = LocalPlayerChrome.current
    val lightInk = LocalStudioLightInk.current
    val immersiveArtwork = LocalStudioImmersiveArtwork.current
    val useGlass = LocalLiquidGlassEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val discAlpha by animateFloatAsState(
        targetValue = if (active) 0.34f else if (immersiveArtwork) 0.26f else 0.18f,
        label = "studioDiscAlpha",
    )
    val dodged = chrome && lightInk && !immersiveArtwork
    val fill = when {
        dodged -> VibrantChromeInk.copy(alpha = (discAlpha * 2.4f).coerceAtMost(1f))
        immersiveArtwork -> Color.Black.copy(alpha = if (active) 0.42f else 0.30f)
        lightInk -> Color.White.copy(alpha = discAlpha)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (active) 0.9f else 0.6f)
    }
    val rimBrush = if (lightInk) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (useGlass) 0.48f else 0.40f),
            1f to Color.White.copy(alpha = 0.14f),
        )
    } else {
        Brush.verticalGradient(
            0f to MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            1f to MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
        )
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(GlassDiscSize)
            .glassLiftSquash(
                interactionSource = interactionSource,
                selected = active,
                liftScale = 1.07f,
                pressScale = 0.89f,
                squashStrength = 0.06f,
            )
            .clip(CircleShape)
            .then(if (useGlass) Modifier.liquidGlassRim(CircleShape) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .vibrantChrome(dodged)
                .background(fill),
        )
        Box(
            Modifier
                .matchParentSize()
                .border(1.dp, rimBrush, CircleShape),
        )
        Crossfade(
            targetState = icon,
            animationSpec = tween(durationMillis = 180),
            label = "circleGlyphIcon",
        ) { glyph ->
            Icon(
                imageVector = glyph,
                contentDescription = contentDescription,
                tint = activeTint ?: if (lightInk) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

private val BOTTOM_ACTION_SIZE = 44.dp
private val BOTTOM_ICON_SIZE = 24.dp
private val BOTTOM_ACTIVE_TILE_SIZE = 34.dp
private val BOTTOM_ACTIVE_TILE_CORNER = 7.dp
private val PILL_SEGMENT_WIDTH = 62.dp

@Composable
internal fun StudioBottomGlyph(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    vibrant: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val chrome = LocalPlayerChrome.current
    val lightInk = LocalStudioLightInk.current
    val immersiveArtwork = LocalStudioImmersiveArtwork.current
    val useGlass = LocalLiquidGlassEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val tileDodged = chrome && lightInk && vibrant && !immersiveArtwork
    val tileColor = when {
        tileDodged -> BrightChromeInk
        immersiveArtwork -> Color.White.copy(alpha = 0.88f)
        lightInk -> Color.White.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(BOTTOM_ACTION_SIZE)
            .glassLiftSquash(
                interactionSource = interactionSource,
                selected = highlighted,
                liftScale = 1.07f,
                pressScale = 0.88f,
                squashStrength = 0.06f,
            )
            .then(
                if (highlighted) {
                    (
                        if (tileDodged) {
                            Modifier.vibrantChrome(true)
                        } else if (chrome && lightInk && !immersiveArtwork) {
                            Modifier.additiveChrome(true)
                        } else {
                            Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        }
                    ).drawWithContent {
                        drawContent()
                        val side = BOTTOM_ACTIVE_TILE_SIZE.toPx()
                        val corner = BOTTOM_ACTIVE_TILE_CORNER.toPx()
                        drawRoundRect(
                            color = tileColor,
                            topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f),
                            size = Size(side, side),
                            cornerRadius = CornerRadius(corner, corner),
                            blendMode = BlendMode.SrcOut,
                        )
                    }
                } else if (useGlass) {
                    Modifier.liquidGlassRim(CircleShape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        val applyChrome = chrome && lightInk && !highlighted && !immersiveArtwork
        val tint = when {
            vibrant && applyChrome -> BrightChromeInk
            highlighted -> if (lightInk) Color.White else MaterialTheme.colorScheme.onPrimary
            immersiveArtwork -> Color.White.copy(alpha = 0.90f)
            lightInk -> Color.White.copy(alpha = 0.78f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(BOTTOM_ICON_SIZE)
                .then(if (vibrant) Modifier.vibrantChrome(applyChrome) else Modifier.additiveChrome(applyChrome)),
        )
    }
}

@Composable
private fun StudioPill(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val lightInk = LocalStudioLightInk.current
    val immersiveArtwork = LocalStudioImmersiveArtwork.current
    val pillTint = when {
        immersiveArtwork -> Color.Black.copy(alpha = 0.34f)
        lightInk -> Color.White.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    }
    Row(
        modifier = modifier
            .height(BOTTOM_ACTION_SIZE)
            .glasmioInteractiveSurface(
                shape = CircleShape,
                enabled = false,
                surfaceTint = pillTint,
                fallbackColor = pillTint,
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun StudioPillDivider() {
    val lightInk = LocalStudioLightInk.current
    Box(
        Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(
                if (lightInk) Color.White.copy(alpha = 0.20f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            ),
    )
}

@Composable
private fun StudioPillSegment(
    contentDescription: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    label: String? = null,
    highlighted: Boolean = false,
    tapWindowMs: Long = 0L,
    width: Dp = PILL_SEGMENT_WIDTH,
    vibrant: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val lastTap = remember { mutableLongStateOf(-tapWindowMs) }
    val interactionSource = remember { MutableInteractionSource() }
    val chrome = LocalPlayerChrome.current
    val lightInk = LocalStudioLightInk.current
    val immersiveArtwork = LocalStudioImmersiveArtwork.current

    Box(
        modifier = modifier
            .width(width)
            .height(BOTTOM_ACTION_SIZE)
            .glassLiftSquash(
                interactionSource = interactionSource,
                selected = highlighted,
                liftScale = 1.05f,
                pressScale = 0.90f,
                squashStrength = 0.055f,
            )
            .additiveChrome(chrome && lightInk && !vibrant && !immersiveArtwork)
            .background(
                when {
                    !highlighted -> Color.Transparent
                    immersiveArtwork -> Color.White.copy(alpha = 0.22f)
                    lightInk -> Color.White.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                val now = SystemClock.uptimeMillis()
                if (now - lastTap.longValue >= tapWindowMs) {
                    lastTap.longValue = now
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        val dodged = chrome && lightInk && vibrant && !immersiveArtwork
        val tint = when {
            dodged -> BrightChromeInk
            !highlighted -> when {
                immersiveArtwork -> Color.White.copy(alpha = 0.88f)
                lightInk -> Color.White.copy(alpha = 0.78f)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            lightInk -> Color.White
            else -> MaterialTheme.colorScheme.primary
        }
        val iconModifier = Modifier.vibrantChrome(dodged)
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = iconModifier.size(22.dp),
            )
        } else if (label != null) {
            Text(
                text = label,
                color = tint,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = iconModifier,
            )
        }
    }
}

@Composable
internal fun StudioActionRow(
    lyricsOpen: Boolean,
    queueOpen: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    autoLoadMore: Boolean,
    isVideoTrack: Boolean,
    showVideoControl: Boolean,
    activeOutput: StudioAudioOutputDevice?,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoLoadMore: () -> Unit,
    onOpenOutput: () -> Unit,
    onVideoAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showVideoSegment = showVideoControl && !queueOpen
    val pillCount = when {
        queueOpen -> 3
        showVideoSegment -> 2
        else -> 1
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val pillWidth3 = PILL_SEGMENT_WIDTH * 3 + 2.dp
        val pillWidth2 = PILL_SEGMENT_WIDTH * 2 + 1.dp
        val edgeInset = ((maxWidth - BOTTOM_ACTION_SIZE * 2 - pillWidth3) / 4).coerceAtLeast(0.dp)
        val compactInset = ((maxWidth - BOTTOM_ACTION_SIZE * 2 - if (pillCount == 2) pillWidth2 else BOTTOM_ACTION_SIZE) / 4).coerceAtLeast(0.dp)
        val closeIn = compactInset - edgeInset

        val compactness by animateFloatAsState(
            targetValue = if (queueOpen) 0f else 1f,
            animationSpec = tween(220),
            label = "studioActionRowCompact",
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = edgeInset),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((closeIn.toPx() * compactness).roundToInt(), 0) },
            ) {
                StudioBottomGlyph(
                    icon = Icons.Rounded.Lyrics,
                    contentDescription = stringResource(R.string.studio_lyrics_label),
                    onClick = onToggleLyrics,
                    highlighted = lyricsOpen,
                    vibrant = true,
                    modifier = Modifier.testTag("studio_lyrics_button"),
                )
            }

            AnimatedContent(
                targetState = queueOpen,
                transitionSpec = {
                    (fadeIn(tween(180, delayMillis = 120)) togetherWith fadeOut(tween(120)))
                        .using(SizeTransform(clip = false) { _, _ -> tween(220) })
                },
                label = "studioBottomPill",
            ) { showQueueModes ->
                if (showQueueModes) {
                    StudioPill {
                        StudioPillSegment(
                            icon = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.shuffle),
                            onClick = onToggleShuffle,
                            highlighted = shuffleEnabled,
                            tapWindowMs = 350L,
                            modifier = Modifier.testTag("studio_shuffle_button"),
                        )
                        StudioPillDivider()
                        StudioPillSegment(
                            icon = if (repeatMode == Player.REPEAT_MODE_ONE) null else Icons.Rounded.Repeat,
                            label = if (repeatMode == Player.REPEAT_MODE_ONE) "1" else null,
                            contentDescription = when (repeatMode) {
                                Player.REPEAT_MODE_ONE -> stringResource(R.string.studio_repeat_one)
                                Player.REPEAT_MODE_ALL -> stringResource(R.string.studio_repeat_all)
                                else -> stringResource(R.string.studio_repeat_off)
                            },
                            onClick = onCycleRepeat,
                            highlighted = repeatMode != Player.REPEAT_MODE_OFF,
                            modifier = Modifier.testTag("studio_repeat_button"),
                        )
                        StudioPillDivider()
                        StudioPillSegment(
                            icon = Icons.Rounded.AllInclusive,
                            contentDescription = stringResource(R.string.auto_load_more),
                            onClick = onToggleAutoLoadMore,
                            highlighted = autoLoadMore,
                            tapWindowMs = 450L,
                            modifier = Modifier.testTag("studio_autoload_button"),
                        )
                    }
                } else if (showVideoControl) {
                    StudioPill {
                        StudioPillSegment(
                            icon = outputIconFor(activeOutput),
                            contentDescription = stringResource(R.string.audio_output),
                            onClick = onOpenOutput,
                            vibrant = true,
                            modifier = Modifier.testTag("studio_output_button"),
                        )
                        StudioPillDivider()
                        StudioPillSegment(
                            icon = if (isVideoTrack) Icons.Rounded.Fullscreen else Icons.Rounded.OndemandVideo,
                            contentDescription = stringResource(
                                if (isVideoTrack) R.string.video_fullscreen else R.string.video_watch
                            ),
                            onClick = onVideoAction,
                            highlighted = isVideoTrack,
                            modifier = Modifier.testTag("studio_video_button"),
                        )
                    }
                } else {
                    StudioBottomGlyph(
                        icon = outputIconFor(activeOutput),
                        contentDescription = stringResource(R.string.audio_output),
                        onClick = onOpenOutput,
                        vibrant = true,
                        modifier = Modifier.testTag("studio_output_button"),
                    )
                }
            }

            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .offset { IntOffset(-(closeIn.toPx() * compactness).roundToInt(), 0) },
            ) {
                StudioBottomGlyph(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = stringResource(R.string.up_next),
                    onClick = onToggleQueue,
                    highlighted = queueOpen,
                    vibrant = true,
                    modifier = Modifier.testTag("studio_queue_button"),
                )
            }
        }
    }
}

@Composable
internal fun StudioAudioOutputCaption(
    activeOutput: StudioAudioOutputDevice?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = outputDeviceLabel(activeOutput)
    val chrome = LocalPlayerChrome.current
    val lightInk = LocalStudioLightInk.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
        color = if (lightInk) Color.White.copy(alpha = if (chrome) 0.65f else 0.58f)
        else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth(0.65f)
            .clip(RoundedCornerShape(6.dp))
            .additiveChrome(chrome && lightInk)
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
    )
}

@Composable
internal fun StudioMarqueeText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    startDelayMillis: Long = 0L,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val maxWidthPx = constraints.maxWidth
        val layout = remember(text, style, maxWidthPx) {
            textMeasurer.measure(text = text, style = style, maxLines = 1, softWrap = false)
        }
        val overflowing = layout.size.width > maxWidthPx
        val crawls = enabled && overflowing
        val gapPx = with(density) { 44.dp.roundToPx() }
        val travelPx = if (crawls) layout.size.width + gapPx else 0

        val offsetX = remember { Animatable(0f) }
        LaunchedEffect(text, travelPx, startDelayMillis) {
            offsetX.snapTo(0f)
            if (travelPx <= 0) return@LaunchedEffect
            val pxPerMs = with(density) { 26.dp.toPx() } / 1000f
            val scrollMs = (travelPx / pxPerMs).roundToInt().coerceAtLeast(400)
            delay(startDelayMillis)
            while (true) {
                offsetX.animateTo(-travelPx.toFloat(), tween(scrollMs, easing = LinearEasing))
                offsetX.snapTo(0f)
                delay(4500L)
            }
        }

        Row(
            modifier = Modifier
                .then(if (overflowing) Modifier.fadingEdge(right = 18.dp) else Modifier)
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .offset { IntOffset(offsetX.value.roundToInt(), 0) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = style,
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
            if (crawls) {
                Spacer(Modifier.width(44.dp))
                Text(
                    text = text,
                    style = style,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

// ==========================================
// AUDIO OUTPUT MANAGEMENT & BOTTOM DRAWER
// ==========================================

internal enum class StudioAudioOutputKind {
    PHONE, WIRED, USB, BLUETOOTH, HDMI, OTHER
}

internal enum class StudioBluetoothForm {
    BUDS, HEADPHONES, SPEAKER, CAR, UNKNOWN
}

internal data class StudioAudioOutputDevice(
    val id: Int,
    val name: String,
    val kind: StudioAudioOutputKind,
    val form: StudioBluetoothForm,
    val isActive: Boolean,
    val deviceInfo: AudioDeviceInfo,
)

@Composable
internal fun rememberStudioAudioOutputs(
    player: ExoPlayer?,
): Pair<List<StudioAudioOutputDevice>, (StudioAudioOutputDevice) -> Unit> {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    var preferredDeviceId by remember(player) {
        mutableStateOf<Int?>(null)
    }

    DisposableEffect(audioManager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                refreshTick++
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                refreshTick++
                if (preferredDeviceId != null &&
                    removedDevices?.any { it.id == preferredDeviceId } == true
                ) {
                    preferredDeviceId = null
                    player?.setPreferredAudioDevice(null)
                }
            }
        }
        audioManager.registerAudioDeviceCallback(callback, null)
        onDispose {
            audioManager.unregisterAudioDeviceCallback(callback)
        }
    }

    val devices = remember(refreshTick, preferredDeviceId) {
        queryAudioOutputDevices(audioManager, preferredDeviceId)
    }

    val onSelect: (StudioAudioOutputDevice) -> Unit = remember(player) {
        { device ->
            player?.setPreferredAudioDevice(device.deviceInfo)
            preferredDeviceId = device.id
            refreshTick++
        }
    }

    return devices to onSelect
}

private fun queryAudioOutputDevices(
    audioManager: AudioManager,
    preferredDeviceId: Int?,
): List<StudioAudioOutputDevice> {
    val raw = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        .filter { info ->
            when (info.type) {
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER,
                AudioDeviceInfo.TYPE_BLE_BROADCAST,
                AudioDeviceInfo.TYPE_USB_DEVICE,
                AudioDeviceInfo.TYPE_USB_ACCESSORY,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_HDMI,
                AudioDeviceInfo.TYPE_HDMI_ARC,
                AudioDeviceInfo.TYPE_HDMI_EARC,
                AudioDeviceInfo.TYPE_DOCK,
                AudioDeviceInfo.TYPE_HEARING_AID -> true
                else -> false
            }
        }

    // Deduplicate SCO vs A2DP with the same Bluetooth product name, preferring A2DP
    val deduped = mutableListOf<AudioDeviceInfo>()
    val btByName = mutableMapOf<String, AudioDeviceInfo>()
    for (info in raw) {
        val isBt = info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            info.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
            info.type == AudioDeviceInfo.TYPE_BLE_BROADCAST
        if (isBt) {
            val key = info.productName?.toString()?.trim().orEmpty()
            val existing = btByName[key]
            if (existing == null || info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) {
                btByName[key] = info
            }
        } else if (info.type != AudioDeviceInfo.TYPE_BUILTIN_EARPIECE) {
            deduped += info
        }
    }
    deduped += btByName.values

    val inferredActiveId = preferredDeviceId?.takeIf { id -> deduped.any { it.id == id } }
        ?: deduped.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }?.id
        ?: deduped.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }?.id
        ?: deduped.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
        }?.id
        ?: deduped.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_HDMI ||
                it.type == AudioDeviceInfo.TYPE_HDMI_ARC ||
                it.type == AudioDeviceInfo.TYPE_HDMI_EARC
        }?.id
        ?: deduped.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }?.id

    return deduped.map { info ->
        val kind = when (info.type) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> StudioAudioOutputKind.PHONE
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> StudioAudioOutputKind.WIRED
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_ACCESSORY,
            AudioDeviceInfo.TYPE_USB_HEADSET -> StudioAudioOutputKind.USB
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_BLE_BROADCAST -> StudioAudioOutputKind.BLUETOOTH
            AudioDeviceInfo.TYPE_HDMI,
            AudioDeviceInfo.TYPE_HDMI_ARC,
            AudioDeviceInfo.TYPE_HDMI_EARC -> StudioAudioOutputKind.HDMI
            else -> StudioAudioOutputKind.OTHER
        }
        val rawName = if (kind == StudioAudioOutputKind.PHONE || kind == StudioAudioOutputKind.WIRED) {
            ""
        } else {
            info.productName?.toString()?.trim().orEmpty()
        }
        val form = if (kind == StudioAudioOutputKind.BLUETOOTH) {
            classifyBluetoothForm(rawName, info.type)
        } else {
            StudioBluetoothForm.UNKNOWN
        }
        StudioAudioOutputDevice(
            id = info.id,
            name = rawName,
            kind = kind,
            form = form,
            isActive = info.id == inferredActiveId,
            deviceInfo = info,
        )
    }.sortedBy {
        when (it.kind) {
            StudioAudioOutputKind.BLUETOOTH -> 0
            StudioAudioOutputKind.USB -> 1
            StudioAudioOutputKind.WIRED -> 2
            StudioAudioOutputKind.HDMI -> 3
            StudioAudioOutputKind.OTHER -> 4
            StudioAudioOutputKind.PHONE -> 5
        }
    }
}

private fun classifyBluetoothForm(name: String, type: Int): StudioBluetoothForm {
    val lower = name.lowercase(Locale.ROOT)
    return when {
        "buds" in lower || "airpods" in lower || "pods" in lower || "earbud" in lower || "tws" in lower ->
            StudioBluetoothForm.BUDS
        "car" in lower || "auto" in lower || "handsfree" in lower || "sync" in lower || "uconnect" in lower ->
            StudioBluetoothForm.CAR
        type == AudioDeviceInfo.TYPE_BLE_SPEAKER || "speaker" in lower || "jbl" in lower || "bose" in lower || "boom" in lower || "soundbar" in lower ->
            StudioBluetoothForm.SPEAKER
        "headphone" in lower || "wh-" in lower || "xm" in lower || "beats" in lower || "studio" in lower ->
            StudioBluetoothForm.HEADPHONES
        else -> StudioBluetoothForm.UNKNOWN
    }
}

@Composable
internal fun outputDeviceLabel(device: StudioAudioOutputDevice?): String {
    if (device == null) return stringResource(R.string.this_phone)
    return when {
        device.name.isNotBlank() -> device.name
        device.kind == StudioAudioOutputKind.WIRED -> stringResource(R.string.wired_headphones)
        device.kind == StudioAudioOutputKind.USB -> stringResource(R.string.usb_audio)
        device.kind == StudioAudioOutputKind.HDMI -> stringResource(R.string.hdmi_output)
        else -> stringResource(R.string.this_phone)
    }
}

private fun outputIconFor(device: StudioAudioOutputDevice?): ImageVector = when (device?.kind) {
    null, StudioAudioOutputKind.PHONE -> Icons.Rounded.SpeakerGroup
    StudioAudioOutputKind.WIRED -> Icons.Rounded.Headphones
    StudioAudioOutputKind.USB -> Icons.Rounded.Usb
    StudioAudioOutputKind.HDMI -> Icons.Rounded.Tv
    StudioAudioOutputKind.OTHER -> Icons.Rounded.Speaker
    StudioAudioOutputKind.BLUETOOTH -> when (device.form) {
        StudioBluetoothForm.BUDS -> Icons.Rounded.Earbuds
        StudioBluetoothForm.SPEAKER -> Icons.Rounded.Speaker
        StudioBluetoothForm.CAR -> Icons.Rounded.DirectionsCar
        StudioBluetoothForm.HEADPHONES -> Icons.Rounded.Headphones
        StudioBluetoothForm.UNKNOWN -> Icons.Rounded.Bluetooth
    }
}

private val DRAWER_SHAPE = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
private val ROW_SHAPE = RoundedCornerShape(16.dp)

@Composable
internal fun StudioPlayerDrawer(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    titleGap: Dp = 14.dp,
    maxHeight: Dp = 560.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    var drag by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableIntStateOf(0) }
    val offset by animateFloatAsState(
        targetValue = drag,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "studioDrawerOffset",
    )
    val scrimAlpha = if (height > 0) (1f - offset / height).coerceIn(0f, 1f) else 1f
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    val dismissOnRelease: () -> Unit = {
        if (height > 0 && drag > height * 0.25f) onDismiss() else drag = 0f
    }

    val drawerScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (drag <= 0f || available.y >= 0f) return Offset.Zero
                val used = available.y.coerceAtLeast(-drag)
                drag += used
                return Offset(0f, used)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) drag += available.y
                if (drag > 0f && available.y < 0f) {
                    val used = available.y.coerceAtLeast(-drag)
                    drag += used
                    return Offset(0f, used)
                }
                return available
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (drag <= 0f) return Velocity.Zero
                dismissOnRelease()
                return available
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity) = available
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.54f * scrimAlpha))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = shown,
            enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it },
            exit = slideOutVertically(tween(180)) { it },
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = maxHeight)
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .onSizeChanged { height = it.height }
                    .offset { IntOffset(0, offset.roundToInt()) }
                    .glasmioInteractiveSurface(
                        shape = DRAWER_SHAPE,
                        enabled = false,
                        surfaceTint = Color(0xCC18181E),
                        fallbackColor = Color(0xEE18181E),
                    )
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {},
                    )
                    .nestedScroll(drawerScroll)
                    .pointerInput(height) {
                        detectVerticalDragGestures(
                            onDragEnd = dismissOnRelease,
                            onDragCancel = { drag = 0f },
                        ) { _, delta ->
                            drag = (drag + delta).coerceAtLeast(0f)
                        }
                    }
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .padding(bottom = 12.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f)),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, bottom = titleGap),
                )
                content()
            }
        }
    }
}

@Composable
internal fun StudioAudioOutputSheet(
    devices: List<StudioAudioOutputDevice>,
    onSelectDevice: (StudioAudioOutputDevice) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxStreamVol = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var systemVolume by remember(audioManager) {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxStreamVol)
    }
    var draggingVolume by remember { mutableStateOf(false) }

    DisposableEffect(context, audioManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (!draggingVolume) {
                    systemVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxStreamVol
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(devices) {
        repeat(3) {
            if (!draggingVolume) {
                systemVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxStreamVol
            }
            delay(220L)
        }
    }

    StudioPlayerDrawer(
        title = stringResource(R.string.audio_output),
        onDismiss = onDismiss,
        modifier = modifier.testTag("studio_audio_output_sheet"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            devices.forEach { device ->
                val active = device.isActive
                val rowInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ROW_SHAPE)
                        .background(Color.White.copy(alpha = if (active) 0.14f else 0.06f), ROW_SHAPE)
                        .then(
                            if (active) {
                                Modifier.border(0.75.dp, Color.White.copy(alpha = 0.28f), ROW_SHAPE)
                            } else {
                                Modifier
                            }
                        )
                        .clickable(interactionSource = rowInteraction, indication = null) {
                            onSelectDevice(device)
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (active) 0.18f else 0.08f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when (device.kind) {
                                StudioAudioOutputKind.PHONE -> Icons.Rounded.PhoneAndroid
                                StudioAudioOutputKind.WIRED -> Icons.Rounded.Headphones
                                StudioAudioOutputKind.USB -> Icons.Rounded.Usb
                                StudioAudioOutputKind.HDMI -> Icons.Rounded.Tv
                                StudioAudioOutputKind.OTHER -> Icons.Rounded.Speaker
                                StudioAudioOutputKind.BLUETOOTH -> when (device.form) {
                                    StudioBluetoothForm.BUDS -> Icons.Rounded.Earbuds
                                    StudioBluetoothForm.SPEAKER -> Icons.Rounded.Speaker
                                    StudioBluetoothForm.CAR -> Icons.Rounded.DirectionsCar
                                    StudioBluetoothForm.HEADPHONES -> Icons.Rounded.Headphones
                                    StudioBluetoothForm.UNKNOWN -> Icons.Rounded.Bluetooth
                                }
                            },
                            contentDescription = null,
                            tint = Color.White.copy(alpha = if (active) 1f else 0.72f),
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = outputDeviceLabel(device),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = Color.White.copy(alpha = if (active) 1f else 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (active) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.audio_output_playing),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.56f),
                            )
                        }
                    }
                    if (active) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ROW_SHAPE)
                .background(Color.White.copy(alpha = 0.05f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (systemVolume > 0f) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(R.string.studio_audio_device_system_volume),
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            ThinSlider(
                value = systemVolume,
                onValueChange = { fraction ->
                    draggingVolume = true
                    systemVolume = fraction
                    val targetIndex = (fraction * maxStreamVol).roundToInt().coerceIn(0, maxStreamVol)
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
                },
                onValueChangeFinished = { draggingVolume = false },
                idleHeight = 6.dp,
                activeHeight = 10.dp,
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_system_volume_slider"),
            )
        }
    }
}
