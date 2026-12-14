package com.gumlaybeg.nimbletune.ui.glasmio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.tanh

/**
 * 1:1 port of Glasmio's DampedDragAnimation + lift/stretch/overscroll physics,
 * compatible with Android 8+ (API 26+) with no external runtime shader requirements.
 */
@Stable
class GlasmioDampedDragState(
    private val animationScope: CoroutineScope,
    initialValue: Float,
    val valueRange: ClosedFloatingPointRange<Float>,
    visibilityThreshold: Float,
    private val initialScale: Float = 1f,
    private val pressedScale: Float = 1.42f,
    private val canStartDrag: (Offset) -> Boolean = { true },
    private val onDragStarted: GlasmioDampedDragState.(Offset) -> Unit = {},
    private val onDragStopped: GlasmioDampedDragState.() -> Unit = {},
    private val onDragCancelled: GlasmioDampedDragState.() -> Unit = {},
    private val onDrag: GlasmioDampedDragState.(size: IntSize, dragAmount: Offset) -> Unit = { _, _ -> },
    consumeGestures: Boolean = true,
) {
    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)
    private val velocityAnimation = Animatable(0f, 0.001f)

    private var requestedTarget = initialValue
    private var targetRequest = 0L
    private var releaseGeneration = 0L
    private var releaseJob: Job? = null
    private var liftStartedNs = 0L
    private var wantsLifted = false

    var isDragging by mutableStateOf(false)
        private set

    val targetValue: Float get() = requestedTarget
    val value: Float get() = valueAnimation.value
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    private var lastValueTimeMs = 0L
    private var lastSampledValue = initialValue

    val modifier: Modifier = Modifier.pointerInput(this, consumeGestures) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!canStartDrag(down.position)) return@awaitEachGesture
            var dragStarted = false
            var accumulatedDrag = Offset.Zero
            isDragging = true
            onDragStarted(down.position)
            press()

            var completedCleanly = false
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        completedCleanly = true
                        isDragging = false
                        onDragStopped()
                        release()
                        break
                    }
                    val delta = change.positionChange()
                    if (consumeGestures) change.consume()
                    accumulatedDrag += delta
                    if (dragStarted || accumulatedDrag.getDistance() >= touchSlop * 0.25f) {
                        dragStarted = true
                        onDrag(size, delta)
                    }
                }
            } finally {
                if (!completedCleanly && isDragging) {
                    isDragging = false
                    onDragCancelled()
                    release()
                }
            }
        }
    }

    fun press() {
        releaseGeneration++
        releaseJob?.cancel()
        releaseJob = null
        if (!wantsLifted) {
            liftStartedNs = System.nanoTime()
        }
        wantsLifted = true
        lastValueTimeMs = System.currentTimeMillis()
        lastSampledValue = value
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, GlasmioSprings.LiftSwitch) }
            launch { scaleXAnimation.animateTo(pressedScale, GlasmioSprings.LiftSwitch) }
            launch { scaleYAnimation.animateTo(pressedScale, GlasmioSprings.LiftSwitch) }
        }
    }

    fun release() {
        releaseGeneration++
        val generation = releaseGeneration
        releaseJob?.cancel()
        val startNs = liftStartedNs
        releaseJob = animationScope.launch {
            val minHangNs = 200_000_000L
            while (System.nanoTime() - startNs < minHangNs) {
                withFrameNanos { }
            }
            if (generation != releaseGeneration) return@launch
            wantsLifted = false

            if (abs(value - requestedTarget) > (valueRange.endInclusive - valueRange.start) * 0.025f) {
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - requestedTarget) <= (valueRange.endInclusive - valueRange.start) * 0.025f }
                    .first()
            }
            if (generation != releaseGeneration) return@launch

            coroutineScope {
                launch { pressProgressAnimation.animateTo(0f, GlasmioSprings.UnliftSwitch) }
                launch { scaleXAnimation.animateTo(initialScale, GlasmioSprings.UnliftSwitch) }
                launch { scaleYAnimation.animateTo(initialScale, GlasmioSprings.UnliftSwitch) }
            }
            if (generation == releaseGeneration) {
                velocityAnimation.animateTo(0f, GlasmioSprings.DampedVelocity)
                pressProgressAnimation.snapTo(0f)
                scaleXAnimation.snapTo(initialScale)
                scaleYAnimation.snapTo(initialScale)
                velocityAnimation.snapTo(0f)
            }
        }
    }

    fun updateValue(newValue: Float) {
        val targetValue = newValue.coerceIn(valueRange)
        requestedTarget = targetValue
        val request = ++targetRequest
        animationScope.launch {
            if (request != targetRequest) return@launch
            valueAnimation.animateTo(targetValue, GlasmioSprings.DampedValue) {
                updateVelocity(request)
            }
        }
    }

    fun snapValue(newValue: Float) {
        val targetValue = newValue.coerceIn(valueRange)
        requestedTarget = targetValue
        ++targetRequest
        animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            valueAnimation.snapTo(targetValue)
        }
    }

    fun animateToValue(newValue: Float, animatePress: Boolean = true) {
        val targetValue = newValue.coerceIn(valueRange)
        requestedTarget = targetValue
        val request = ++targetRequest
        animationScope.launch {
            if (request != targetRequest) return@launch
            if (animatePress) press()
            launch {
                if (request == targetRequest) {
                    valueAnimation.animateTo(targetValue, GlasmioSprings.DampedValue)
                    if (request == targetRequest) {
                        velocityAnimation.animateTo(0f, GlasmioSprings.DampedVelocity)
                    }
                }
            }
            if (animatePress || (!isDragging && (wantsLifted || pressProgressAnimation.targetValue > 0f))) {
                release()
            }
        }
    }

    private fun updateVelocity(request: Long) {
        if (request != targetRequest) return
        val now = System.currentTimeMillis()
        val dt = (now - lastValueTimeMs).coerceAtLeast(8L) / 1000f
        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
        val instantVelocity = ((valueAnimation.value - lastSampledValue) / dt) / span
        lastValueTimeMs = now
        lastSampledValue = valueAnimation.value
        animationScope.launch {
            velocityAnimation.animateTo(instantVelocity.coerceIn(-4f, 4f), GlasmioSprings.DampedVelocity)
        }
    }
}

/**
 * 1:1 port of Glasmio's InteractiveHighlight.
 * Draws the touch-originated radial specular bloom + dissipating edge wash across API 26+.
 */
@Stable
class GlasmioInteractiveHighlight(
    private val animationScope: CoroutineScope,
) {
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val glowProgressAnimation = Animatable(0f, 0.001f)
    private val dissipationAnimation = Animatable(0f, 0.001f)
    private val positionAnimation = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)

    private var startPosition = Offset.Zero
    private var pressCancelled by mutableStateOf(false)
    var isPressed by mutableStateOf(false)
        private set

    val pressProgress: Float get() = if (pressCancelled) 0f else pressProgressAnimation.value
    val glowProgress: Float get() = if (pressCancelled) 0f else glowProgressAnimation.value
    val dissipationProgress: Float get() = if (pressCancelled) 0f else dissipationAnimation.value
    val pointerPosition: Offset get() = positionAnimation.value

    fun startPress(position: Offset) {
        isPressed = true
        pressCancelled = false
        startPosition = position
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, GlasmioSprings.PressHighlight) }
            launch { glowProgressAnimation.animateTo(1f, GlasmioSprings.GlowIn) }
            launch { dissipationAnimation.snapTo(0f) }
            launch { positionAnimation.snapTo(position) }
        }
    }

    fun movePress(position: Offset) {
        if (!pressCancelled) {
            animationScope.launch {
                positionAnimation.snapTo(position)
            }
        }
    }

    fun endPress() {
        if (!isPressed) return
        isPressed = false
        if (!pressCancelled) {
            animationScope.launch {
                launch { pressProgressAnimation.animateTo(0f, GlasmioSprings.PressHighlight) }
                launch { glowProgressAnimation.animateTo(0f, GlasmioSprings.GlowOut) }
                launch { dissipationAnimation.animateTo(1f, GlasmioSprings.GlowOut) }
            }
        }
    }

    fun cancelPress() {
        isPressed = false
        pressCancelled = true
        animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            pressProgressAnimation.snapTo(0f)
            glowProgressAnimation.snapTo(0f)
            dissipationAnimation.snapTo(0f)
        }
    }
}

/**
 * Applies Glasmio's signature interactive press highlight + lift + velocity/release squash-and-stretch.
 * Safe for API 26–36 and works cleanly alongside caller `clickable` modifiers via Initial pass.
 */
fun Modifier.glasmioInteractiveSurface(
    shape: CornerBasedShape,
    interactionSource: InteractionSource? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    surfaceTint: Color? = null,
    fallbackColor: Color = Color.Unspecified,
    liftScale: Float = 1.032f,
    pressScale: Float = 0.962f,
    squashStrength: Float = 0.042f,
    liftOffsetDp: Dp = 2.5.dp,
    drawBorder: Boolean = true,
): Modifier = composed {
    val colors = GlasmioTheme.colors
    val appearance = GlasmioTheme.appearance
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { GlasmioInteractiveHighlight(scope) }

    val useGlass = appearance.liquidGlassEnabled && !appearance.reduceTransparency
    val reduceMotion = appearance.reduceMotion

    val isSourcePressed by (interactionSource?.collectIsPressedAsState() ?: remember { mutableStateOf(false) })
    val isSourceHovered by (interactionSource?.collectIsHoveredAsState() ?: remember { mutableStateOf(false) })

    var pointerPressed by remember { mutableStateOf(false) }
    var releasePulse by remember { mutableIntStateOf(0) }
    var wasPressed by remember { mutableStateOf(false) }
    var initializedSelected by remember { mutableIntStateOf(if (selected) 1 else 0) }
    val activePressed = enabled && (isSourcePressed || pointerPressed)

    LaunchedEffect(activePressed) {
        if (activePressed) {
            wasPressed = true
            releasePulse = 0
        } else if (wasPressed) {
            wasPressed = false
            releasePulse = 1
            delay(115L)
            releasePulse = 0
        }
    }

    LaunchedEffect(selected) {
        val next = if (selected) 1 else 0
        if (initializedSelected != next) {
            initializedSelected = next
            if (!activePressed) {
                releasePulse = 2
                delay(125L)
                releasePulse = 0
            }
        }
    }

    val effectiveLift = liftScale.coerceAtLeast(1.015f)
    val squashDip = pressScale.coerceIn(0.89f, 0.985f)
    val hoverLift = (1f + effectiveLift) * 0.5f

    val targetScaleX = when {
        !enabled || reduceMotion -> 1f
        activePressed -> (effectiveLift + squashStrength * 0.25f).coerceAtMost(1.10f)
        releasePulse == 1 -> (1f + squashStrength * 0.85f).coerceAtMost(1.09f)
        releasePulse == 2 -> effectiveLift
        isSourceHovered -> hoverLift
        else -> 1f
    }
    val targetScaleY = when {
        !enabled || reduceMotion -> 1f
        activePressed -> effectiveLift
        releasePulse == 1 -> (squashDip - squashStrength * 0.35f).coerceAtLeast(0.88f)
        releasePulse == 2 -> (1f - squashStrength * 0.45f).coerceAtLeast(0.91f)
        isSourceHovered -> hoverLift
        else -> 1f
    }
    val targetLiftYPx = with(density) {
        when {
            !enabled || reduceMotion -> 0f
            activePressed -> (-liftOffsetDp.toPx())
            isSourceHovered -> (-liftOffsetDp.toPx() * 0.4f)
            releasePulse == 1 -> 0.5.dp.toPx()
            else -> 0f
        }
    }

    val animScaleX by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetScaleX,
        animationSpec = spring(dampingRatio = 0.54f, stiffness = 310f),
        label = "glasmioScaleX",
    )
    val animScaleY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetScaleY,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 340f),
        label = "glasmioScaleY",
    )
    val animTranslateY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetLiftYPx,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 320f),
        label = "glasmioLiftY",
    )

    val resolvedFallback = if (fallbackColor != Color.Unspecified) fallbackColor else colors.elevatedBackground
    val baseFill = surfaceTint ?: if (useGlass) {
        if (colors.isDark) {
            Color(0xFF1E1E22).copy(alpha = if (selected) 0.72f else 0.52f)
        } else {
            Color(0xFFFAFAFC).copy(alpha = if (selected) 0.82f else 0.64f)
        }
    } else {
        resolvedFallback
    }
    val sheenBrush = Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.02f), Color.Transparent)
        } else {
            listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.02f))
        }
    )
    val borderColor = if (selected) {
        colors.accent.copy(alpha = 0.52f)
    } else {
        colors.subtleStroke
    }

    val currentEnabled by rememberUpdatedState(enabled)

    this
        .then(
            if (enabled && !reduceMotion) {
                Modifier.pointerInput(highlight) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        if (!currentEnabled) return@awaitEachGesture
                        pointerPressed = true
                        highlight.startPress(down.position)
                        var movedPastSlop = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val active = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!active.pressed) break
                                highlight.movePress(active.position)
                                if ((active.position - down.position).getDistance() > slop * 1.4f) {
                                    movedPastSlop = true
                                    break
                                }
                            }
                        } finally {
                            pointerPressed = false
                            if (movedPastSlop) {
                                highlight.cancelPress()
                            } else {
                                highlight.endPress()
                            }
                        }
                    }
                }
            } else {
                Modifier
            }
        )
        .graphicsLayer {
            scaleX = animScaleX
            scaleY = animScaleY
            translationY = animTranslateY
        }
        .clip(shape)
        .background(baseFill, shape)
        .then(if (useGlass) Modifier.background(sheenBrush, shape) else Modifier)
        .drawWithContent {
            drawContent()
            val glow = highlight.glowProgress
            if (glow > 0.005f) {
                val center = highlight.pointerPosition
                val radius = (minOf(size.width, size.height) * 0.9f).coerceAtLeast(48.dp.toPx()) *
                    (1f + 1.6f * highlight.dissipationProgress)
                val alpha = glow * (1f - highlight.dissipationProgress * 0.7f)
                val highlightColor = if (colors.isDark) Color.White else Color.White
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            highlightColor.copy(alpha = (0.22f * alpha).coerceIn(0f, 0.35f)),
                            highlightColor.copy(alpha = (0.08f * alpha).coerceIn(0f, 0.2f)),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius,
                    )
                )
            }
        }
        .then(
            if (drawBorder && useGlass) {
                Modifier.border(0.75.dp, borderColor, shape)
            } else if (drawBorder && !colors.isDark) {
                Modifier.border(0.5.dp, colors.separator, shape)
            } else {
                Modifier
            }
        )
}

/**
 * Velocity-coupled rubberband drag deformation helper ported from Glasmio's ControlStretch.
 */
fun Modifier.glasmioVelocityDeform(
    velocityProvider: () -> Float,
    pressProgressProvider: () -> Float,
): Modifier = graphicsLayer {
    val v = velocityProvider().coerceIn(-3f, 3f)
    val stretch = (abs(v) * 0.045f * (0.4f + 0.6f * pressProgressProvider())).coerceAtMost(0.14f)
    val sX = 1f + stretch + pressProgressProvider() * 0.03f
    val sY = (1f - stretch * 0.6f + pressProgressProvider() * 0.02f).coerceAtLeast(0.86f)
    scaleX = sX
    scaleY = sY
}

fun tanhFloat(x: Float): Float = tanh(x.toDouble()).toFloat()
