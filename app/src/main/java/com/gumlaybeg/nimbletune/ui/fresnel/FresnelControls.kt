package com.gumlaybeg.nimbletune.ui.fresnel

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import java.text.NumberFormat
import kotlin.math.roundToInt

/**
 * 1:1 Fresnel Switch: 63 x 28 dp track and 37 x 24 dp elastic liquid thumb.
 * Provides tap, drag, and lift spring physics with drop shadow and border.
 */
@Composable
fun FresnelSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backdrop: Backdrop = emptyBackdrop(),
    onTintColor: Color = Color.Unspecified,
) {
    val colors = LocalGlassColors.current
    val onColor = if (onTintColor != Color.Unspecified) onTintColor else colors.switchOnTrack
    val trackOffColor = colors.switchOffTrack
    val density = LocalDensity.current
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val travelPx = with(density) { 22.dp.toPx() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val currentEnabled by rememberUpdatedState(enabled)
    val currentChecked by rememberUpdatedState(checked)
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)

    var didDrag by remember { mutableStateOf(false) }
    var fraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }

    val animation = remember(scope, travelPx, ltr) {
        FresnelDampedDragState(
            animationScope = scope,
            initialValue = fraction,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 1.35f,
            onDragStarted = {},
            onDragStopped = {
                if (!currentEnabled) return@FresnelDampedDragState
                fraction = if (didDrag) {
                    if (fraction >= 0.5f) 1f else 0f
                } else if (currentChecked) 0f else 1f
                didDrag = false
                snapValue(fraction)
                currentOnCheckedChange(fraction == 1f)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDrag = { _, dragAmount ->
                if (!currentEnabled) return@FresnelDampedDragState
                didDrag = didDrag || dragAmount.x != 0f
                val delta = dragAmount.x / travelPx
                fraction = if (ltr) (fraction + delta).fastCoerceIn(0f, 1f)
                else (fraction - delta).fastCoerceIn(0f, 1f)
                snapValue(fraction)
            },
            consumeGestures = true,
        )
    }

    LaunchedEffect(checked, enabled) {
        didDrag = false
        val target = if (checked) 1f else 0f
        if (target != fraction || target != animation.targetValue) {
            fraction = target
            animation.updateTarget(target)
        }
    }

    val isLifted by remember(animation) { derivedStateOf { animation.pressProgress > 0.0001f } }
    val thumbScaleX = 1f + animation.pressProgress * 0.18f
    val thumbScaleY = 1f - animation.pressProgress * 0.05f

    Box(
        modifier = modifier
            .swipeBackExcluded(enabled)
            .alpha(if (enabled) 1f else 0.5f)
            .size(width = 63.dp, height = 28.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
                if (!enabled) disabled()
                onClick {
                    if (currentEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnCheckedChange(!currentChecked)
                    }
                    currentEnabled
                }
            }
            .then(
                if (enabled) {
                    Modifier.pointerInput(enabled, ltr) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            animation.press()
                            try {
                                awaitHorizontalControlGesture(
                                    down = down,
                                    onTap = {
                                        animation.release()
                                        val next = !currentChecked
                                        fraction = if (next) 1f else 0f
                                        didDrag = false
                                        animation.updateTarget(fraction)
                                        currentOnCheckedChange(next)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDrag = { _, _, dragAmount ->
                                        didDrag = true
                                        val delta = dragAmount / travelPx
                                        fraction = if (ltr) (fraction + delta).fastCoerceIn(0f, 1f)
                                        else (fraction - delta).fastCoerceIn(0f, 1f)
                                        animation.snapValue(fraction)
                                    },
                                    onDragEnd = { _, _ ->
                                        animation.release()
                                        fraction = if (didDrag) {
                                            if (fraction >= 0.5f) 1f else 0f
                                        } else if (currentChecked) 0f else 1f
                                        didDrag = false
                                        animation.updateTarget(fraction)
                                        currentOnCheckedChange(fraction == 1f)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                )
                            } finally {
                                animation.release()
                            }
                        }
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Track
        Box(
            Modifier
                .size(width = 63.dp, height = 28.dp)
                .clip(Capsule())
                .background(colorLerp(trackOffColor, onColor, animation.value)),
        )

        // Elastic liquid thumb
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .graphicsLayer {
                    val padding = 2.dp.toPx()
                    translationX = if (ltr) lerp(padding, padding + travelPx, animation.value)
                    else lerp(-padding, -(padding + travelPx), animation.value)
                    scaleX = thumbScaleX
                    scaleY = thumbScaleY
                }
                .size(width = 37.dp, height = 24.dp)
                .shadow(elevation = if (isLifted) 5.dp else 2.5.dp, shape = Capsule())
                .clip(Capsule())
                .background(Color.White)
                .border(0.5.dp, Color.Black.copy(alpha = 0.08f), Capsule()),
        )
    }
}

/**
 * 1:1 Fresnel continuous Slider with immediate local feedback, Apple capsule pill thumb,
 * and high-contrast drop shadow + border.
 */
@Composable
fun FresnelSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    backdrop: Backdrop = emptyBackdrop(),
    onValueChangeFinished: (() -> Unit)? = null,
) {
    require(value.isFinite()) { "Slider value must be finite." }
    require(valueRange.start.isFinite() && valueRange.endInclusive.isFinite() &&
        valueRange.start < valueRange.endInclusive &&
        (valueRange.endInclusive - valueRange.start).isFinite()) {
        "Slider range must have finite, increasing bounds and a finite span."
    }
    val colors = LocalGlassColors.current
    val appearance = LocalGlassAppearance.current
    val accent = colors.accent
    val isLight = !colors.isDark
    val trackBg = (if (isLight) Color(0xFF787878).copy(alpha = 0.20f) else Color(0xFF787880).copy(alpha = 0.36f)).let {
        if (appearance.reduceTransparency) it.compositeOver(colors.elevatedBackground) else it
    }

    val currentEnabled by rememberUpdatedState(enabled)
    val currentValue by rememberUpdatedState(value.coerceIn(valueRange))
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    var dragValue by remember(valueRange, enabled) { mutableFloatStateOf(value.coerceIn(valueRange)) }
    var dragging by remember(valueRange, enabled) { mutableStateOf(false) }
    val displayedValue = if (dragging) dragValue else currentValue

    val updateValue by rememberUpdatedState<(Float) -> Unit> { next ->
        val target = next.coerceIn(valueRange)
        val previous = if (dragging) dragValue else currentValue
        if (dragging) dragValue = target
        if (target != previous) currentOnValueChange(target)
    }

    val progress = ((displayedValue - valueRange.start) / span).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .swipeBackExcluded(enabled)
            .fillMaxWidth()
            .height(44.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .progressSemantics(displayedValue, valueRange)
            .semantics(mergeDescendants = true) {
                if (!enabled) disabled()
                setProgress { requested ->
                    if (!enabled || !requested.isFinite()) false
                    else {
                        val target = requested.coerceIn(valueRange)
                        if (target == displayedValue) false
                        else {
                            updateValue(target)
                            currentOnValueChangeFinished?.invoke()
                            true
                        }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackWidth = constraints.maxWidth
        val density = LocalDensity.current
        val thumbWidthPx = with(density) { 37.dp.roundToPx() }.coerceAtMost(trackWidth)
        val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr

        val currentTrackWidth by rememberUpdatedState(trackWidth)
        val currentThumbWidth by rememberUpdatedState(thumbWidthPx)
        val currentLtr by rememberUpdatedState(ltr)
        val scope = rememberCoroutineScope()

        val animation = remember(scope, valueRange, enabled) {
            FresnelDampedDragState(
                animationScope = scope,
                initialValue = value.fastCoerceIn(valueRange.start, valueRange.endInclusive),
                valueRange = valueRange,
                visibilityThreshold = span / 1000f,
                initialScale = 1f,
                pressedScale = 1.35f,
            )
        }

        val updateFromPosition by rememberUpdatedState<(Float) -> Unit> { x ->
            val fraction = ((x - currentThumbWidth / 2f) /
                (currentTrackWidth - currentThumbWidth).coerceAtLeast(1)).coerceIn(0f, 1f)
            updateValue(
                if (currentLtr) lerp(valueRange.start, valueRange.endInclusive, fraction)
                else lerp(valueRange.endInclusive, valueRange.start, fraction),
            )
        }

        val finishGesture by rememberUpdatedState {
            if (currentEnabled) currentOnValueChangeFinished?.invoke()
            dragging = false
            animation.release()
        }

        val maxTravelPx = (trackWidth - thumbWidthPx).coerceAtLeast(0)
        val thumbOffsetPx = (maxTravelPx * progress).fastRoundToInt()
        val activeWidthPx = if (progress <= 0.001f) {
            0
        } else {
            (thumbOffsetPx + thumbWidthPx / 2f).fastRoundToInt().coerceIn(0, trackWidth)
        }
        val isLifted = dragging || animation.pressProgress > 0f

        // Track Background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(Capsule())
                .background(trackBg),
        )

        // Active Track
        Box(
            modifier = Modifier
                .align(if (ltr) Alignment.CenterStart else Alignment.CenterEnd)
                .width(with(density) { activeWidthPx.toDp() })
                .height(6.dp)
                .clip(Capsule())
                .background(accent),
        )

        // Capsule Pill Thumb (37 x 24 dp)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset {
                    IntOffset(if (ltr) thumbOffsetPx else trackWidth - thumbWidthPx - thumbOffsetPx, 0)
                }
                .size(width = 37.dp, height = 24.dp)
                .shadow(elevation = if (isLifted) 8.dp else 2.5.dp, shape = Capsule())
                .clip(Capsule())
                .background(Color.White)
                .border(0.5.dp, Color.Black.copy(alpha = 0.12f), Capsule()),
        )

        // Stationary gesture surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(enabled, valueRange, animation) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        animation.press()
                        try {
                            awaitHorizontalControlGesture(
                                down = down,
                                onTap = { up ->
                                    updateFromPosition(up.position.x)
                                    currentOnValueChangeFinished?.invoke()
                                },
                                onDrag = { _, position, _ ->
                                    if (!dragging) {
                                        dragValue = currentValue
                                        dragging = true
                                    }
                                    updateFromPosition(position.x)
                                },
                            )
                        } finally {
                            if (dragging) finishGesture() else animation.release()
                        }
                    }
                },
        )
    }
}

/**
 * 1:1 Fresnel Volume Slider with dual-ink speaker icons and immediate feedback.
 */
@Composable
fun FresnelVolumeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    require(value.isFinite()) { "Slider value must be finite." }
    val colors = LocalGlassColors.current
    val appearance = LocalGlassAppearance.current
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val track = colors.segmentedControlBackground.let {
        if (appearance.reduceTransparency) it.compositeOver(colors.elevatedBackground) else it
    }
    val currentEnabled by rememberUpdatedState(enabled)
    val currentValue by rememberUpdatedState(value.coerceIn(0f, 1f))
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    var dragging by remember(enabled) { mutableStateOf(false) }
    var dragValue by remember(enabled) { mutableFloatStateOf(currentValue) }
    var focused by remember { mutableStateOf(false) }
    val displayedValue = if (dragging) dragValue else currentValue
    val updateValue by rememberUpdatedState<(Float) -> Boolean> { requested ->
        val next = requested.coerceIn(0f, 1f)
        val previous = if (dragging) dragValue else currentValue
        if (next == previous) {
            false
        } else {
            if (dragging) dragValue = next
            currentOnValueChange(next)
            true
        }
    }
    val finishGesture by rememberUpdatedState {
        if (dragging && currentEnabled) currentOnValueChangeFinished?.invoke()
        dragging = false
    }
    val symbol = when {
        displayedValue <= 0f -> "speaker.slash.fill"
        displayedValue < 1f / 3f -> "speaker.wave.1.fill"
        displayedValue < 2f / 3f -> "speaker.wave.2.fill"
        else -> "speaker.wave.3.fill"
    }

    Box(
        modifier
            .swipeBackExcluded(enabled)
            .fillMaxWidth()
            .height(52.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .progressSemantics(displayedValue, 0f..1f)
            .semantics {
                if (!enabled) disabled()
                setProgress { requested ->
                    if (!currentEnabled || !requested.isFinite() || !updateValue(requested)) {
                        false
                    } else {
                        currentOnValueChangeFinished?.invoke()
                        true
                    }
                }
            }
            .onKeyEvent { event ->
                if (!currentEnabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val next = when (event.key) {
                    Key.DirectionLeft -> displayedValue + if (ltr) -0.05f else 0.05f
                    Key.DirectionRight -> displayedValue + if (ltr) 0.05f else -0.05f
                    Key.DirectionUp -> displayedValue + 0.05f
                    Key.DirectionDown -> displayedValue - 0.05f
                    Key.MoveHome -> 0f
                    Key.MoveEnd -> 1f
                    else -> return@onKeyEvent false
                }
                if (updateValue(next)) currentOnValueChangeFinished?.invoke()
                true
            }
            .onFocusChanged { focused = it.isFocused }
            .focusable(enabled = enabled)
            .pointerInput(enabled, ltr) {
                if (!enabled) return@pointerInput
                fun updateFromPosition(x: Float) {
                    val fraction = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    updateValue(if (ltr) fraction else 1f - fraction)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    try {
                        awaitHorizontalControlGesture(
                            down,
                            onTap = { up ->
                                updateFromPosition(up.position.x)
                                currentOnValueChangeFinished?.invoke()
                            },
                            onDrag = { _, position, _ ->
                                if (!dragging) {
                                    dragValue = currentValue
                                    dragging = true
                                }
                                updateFromPosition(position.x)
                            },
                        )
                    } finally {
                        if (dragging) finishGesture()
                    }
                }
            }
            .clip(Capsule())
            .drawBehind {
                val unfilledColor = if (colors.isDark) track else Color.Black.copy(alpha = 0.08f)
                val filledColor = if (colors.isDark) Color.White else colors.accent
                drawRect(unfilledColor)
                val fillWidth = size.width * displayedValue
                drawRect(
                    color = filledColor,
                    topLeft = Offset(if (ltr) 0f else size.width - fillWidth, 0f),
                    size = Size(fillWidth, size.height),
                )
            }
            .then(if (enabled && focused) Modifier.border(2.dp, colors.accent, Capsule()) else Modifier),
    ) {
        SfIcon(
            symbol,
            contentDescription = null,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp),
            tint = if (colors.isDark) colors.content else colors.secondaryContent,
            size = 24.dp,
        )
        // Keep the speaker legible over the filled portion in both light and dark modes
        Box(
            Modifier.matchParentSize().drawWithContent {
                val fillWidth = size.width * displayedValue
                clipRect(
                    left = if (ltr) 0f else size.width - fillWidth,
                    right = if (ltr) fillWidth else size.width,
                ) { this@drawWithContent.drawContent() }
            },
        ) {
            SfIcon(
                symbol,
                contentDescription = null,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp),
                tint = if (colors.isDark) Color.Black else Color.White,
                size = 24.dp,
            )
        }
    }
}

/**
 * 1:1 Fresnel Adaptive Slider expanding into a 3-cell segmented slider.
 */
@Composable
fun FresnelAdaptiveSlider(
    value: Float?,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    deferSelection: Boolean = false,
    onValueChangeFinished: (() -> Unit)? = null,
    backdrop: Backdrop = emptyBackdrop(),
    showLabels: Boolean = false,
    labels: List<String> = listOf("0%", "50%", "100%"),
    captionOverride: String? = null,
    discrete: Boolean = false,
    thumbContent: (@Composable () -> Unit)? = null,
) = AdaptiveSegmentedRenderer(
    items = listOf(Unit to ""), selected = Unit, onSelected = {}, adaptiveItem = Unit,
    adaptiveValue = value, onAdaptiveValueChange = onValueChange, modifier = modifier,
    enabled = enabled, adaptiveEnabled = enabled, deferSelection = deferSelection,
    hiddenItems = emptySet(), onAdaptiveValueChangeFinished = onValueChangeFinished,
    backdrop = backdrop, showLabels = showLabels, captionOverride = captionOverride,
    adaptiveLabels = labels, itemContent = null, thumbContent = thumbContent, standalone = true,
    discrete = discrete,
)

/**
 * Segmented control whose confirmed adaptive item expands into an adaptive slider.
 */
@Composable
fun <T> FresnelSegmentedControl(
    items: List<Pair<T, String>>,
    selected: T?,
    onSelected: (T) -> Unit,
    adaptiveItem: T,
    adaptiveValue: Float?,
    onAdaptiveValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    adaptiveEnabled: Boolean = enabled,
    deferSelection: Boolean = false,
    hiddenItems: Set<T> = emptySet(),
    onAdaptiveValueChangeFinished: (() -> Unit)? = null,
    backdrop: Backdrop = emptyBackdrop(),
    showLabels: Boolean = false,
    captionOverride: String? = null,
    adaptiveLabels: List<String> = listOf("0%", "50%", "100%"),
    itemContent: (@Composable BoxScope.(value: T, selected: Boolean) -> Unit)? = null,
    adaptiveDiscrete: Boolean = false,
    thumbContent: (@Composable () -> Unit)? = null,
) = AdaptiveSegmentedRenderer(
    items, selected, onSelected, adaptiveItem, adaptiveValue, onAdaptiveValueChange, modifier,
    enabled, adaptiveEnabled, deferSelection, hiddenItems, onAdaptiveValueChangeFinished,
    backdrop, showLabels, captionOverride, adaptiveLabels, itemContent, thumbContent, false, adaptiveDiscrete,
)

private fun adaptiveInteractionValue(value: Float, discrete: Boolean): Float = when {
    !discrete -> value
    value < 0.31f -> 0f
    value > 0.7f -> 1f
    else -> 0.5f
}

private val AdaptiveExpansionSpring = FresnelSpringSpec(0.7f, 0.5f)
private val AdaptiveVisibilitySpring = FresnelSpringSpec(0.7f, 0.7f)
private val AdaptiveSnapSpring = FresnelSpringSpec(0.7f, 0.3f)
private val AdaptiveScaleSpring = FresnelSpringSpec(0.5f, 0.2f)
private val AdaptiveReleaseSpring = FresnelSpringSpec(0.86f, 0.15f)

private class AdaptiveSpring(initial: Float, private val defaultSpec: FresnelSpringSpec) {
    private val oscillator = FresnelSpringOscillator(0.0005f, 0.005f).apply { reset(initial) }
    var value by mutableFloatStateOf(initial)
        private set
    var target by mutableFloatStateOf(initial)
        private set
    val running: Boolean get() = value != target || !oscillator.isSettled
    fun target(next: Float, spec: FresnelSpringSpec = defaultSpec) {
        if (target == next) return
        target = next
        oscillator.target(next, spec)
    }
    fun snap(next: Float) {
        target = next
        oscillator.reset(next)
        value = next
    }
    fun advance(seconds: Float) { oscillator.advance(seconds); value = oscillator.value }
}

private data class AdaptiveCell(val left: Float, val width: Float) { val center get() = left + width / 2f }
private data class AdaptiveGeometry(val width: Float, val unit: Float, val cells: List<AdaptiveCell>)

private fun adaptiveGeometry(width: Float, weights: FloatArray): AdaptiveGeometry {
    val unit = width / weights.sum().coerceAtLeast(0.001f)
    var left = 0f
    return AdaptiveGeometry(width, unit, weights.map { weight ->
        AdaptiveCell(left, unit * weight).also { left += it.width }
    })
}

private fun <T> AdaptiveGeometry.ordinaryCenter(
    position: Float,
    items: List<Pair<T, String>>,
    adaptiveIndex: Int,
    hiddenItems: Set<T>,
): Float {
    var before = -1
    var after = -1
    for (index in cells.indices) {
        if (index == adaptiveIndex || items[index].first in hiddenItems) continue
        if (before < 0 || index <= position) before = index
        after = index
        if (index >= position) break
    }
    if (before < 0) return cells[adaptiveIndex].center
    if (before == after) return cells[before].center
    return lerp(cells[before].center, cells[after].center, ((position - before) / (after - before)).coerceIn(0f, 1f))
}

@Composable
private fun <T> AdaptiveSegmentedRenderer(
    items: List<Pair<T, String>>, selected: T?, onSelected: (T) -> Unit,
    adaptiveItem: T, adaptiveValue: Float?, onAdaptiveValueChange: (Float) -> Unit,
    modifier: Modifier, enabled: Boolean, adaptiveEnabled: Boolean, deferSelection: Boolean,
    hiddenItems: Set<T>, onAdaptiveValueChangeFinished: (() -> Unit)?, backdrop: Backdrop,
    showLabels: Boolean, captionOverride: String?, adaptiveLabels: List<String>,
    itemContent: (@Composable BoxScope.(T, Boolean) -> Unit)?, thumbContent: (@Composable () -> Unit)?,
    standalone: Boolean, discrete: Boolean,
) {
    require(items.isNotEmpty() && items.map { it.first }.distinct().size == items.size)
    require(items.any { it.first == adaptiveItem } && items.any { it.first !in hiddenItems })
    require(adaptiveValue == null || adaptiveValue.isFinite()) { "Adaptive value must be finite or null." }
    require(adaptiveLabels.size == 3) { "Adaptive labels must name all three detents." }
    val actualValue = adaptiveValue?.coerceIn(0f, 1f)
    val adaptiveIndex = items.indexOfFirst { it.first == adaptiveItem }
    val selectedIndex = if (selected == null || selected in hiddenItems) -1 else items.indexOfFirst { it.first == selected }
    val expanded = standalone || selectedIndex == adaptiveIndex
    val colors = LocalGlassColors.current
    val density = LocalDensity.current
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val expansion = remember { AdaptiveSpring(if (expanded) 1f else 0f, AdaptiveExpansionSpring) }
    val position = remember { AdaptiveSpring(selectedIndex.coerceAtLeast(0).toFloat(), AdaptiveSnapSpring) }
    val ordinaryOpacity = remember { AdaptiveSpring(if (selectedIndex >= 0 && !expanded) 1f else 0f, AdaptiveExpansionSpring) }
    var lastOrdinaryIndex by remember { mutableIntStateOf(if (selectedIndex >= 0 && !expanded) selectedIndex else -1) }
    val child = remember { AdaptiveSpring(actualValue ?: 0.5f, AdaptiveSnapSpring) }
    val scale = remember { AdaptiveSpring(1f, AdaptiveScaleSpring) }
    val restingFill = remember { AdaptiveSpring(0.8f, AdaptiveSnapSpring) }
    val visibility = remember { mutableMapOf<T, AdaptiveSpring>() }
    items.forEach { (key, _) -> visibility.getOrPut(key) { AdaptiveSpring(if (key in hiddenItems) 0f else 1f, AdaptiveVisibilitySpring) } }
    var dragKind by remember { mutableIntStateOf(0) }
    var draft by remember { mutableFloatStateOf(actualValue ?: 0.5f) }
    var childPreview by remember { mutableStateOf<Float?>(null) }
    var lastPreview by remember { mutableStateOf<Float?>(null) }
    val childVisible = actualValue != null || dragKind == 1 || childPreview != null
    val displayedValue = if (dragKind == 1) draft else childPreview ?: actualValue
    val currentValue by rememberUpdatedState(actualValue)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentAdaptiveEnabled by rememberUpdatedState(enabled && adaptiveEnabled)
    val currentExpanded by rememberUpdatedState(expanded)
    val currentDefer by rememberUpdatedState(deferSelection)
    val currentDiscrete by rememberUpdatedState(discrete)
    val currentOnSelected by rememberUpdatedState(onSelected)
    val currentOnAdaptive by rememberUpdatedState(onAdaptiveValueChange)
    val currentOnFinished by rememberUpdatedState(onAdaptiveValueChangeFinished)
    val currentItems by rememberUpdatedState(items)
    val currentHidden by rememberUpdatedState(hiddenItems)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    var previousValue by remember { mutableStateOf(actualValue) }

    LaunchedEffect(actualValue) {
        childPreview = null
        lastPreview = null
        if (dragKind != 1 && actualValue != null) {
            if (previousValue == null) child.snap(actualValue) else child.target(actualValue)
        }
        previousValue = actualValue
    }
    LaunchedEffect(selectedIndex, enabled, hiddenItems) {
        if (!enabled) { childPreview = null; dragKind = 0; scale.target(1f) }
        if (selectedIndex >= 0 && selectedIndex != adaptiveIndex) {
            if (ordinaryOpacity.value < 0.001f) position.snap(selectedIndex.toFloat())
            else position.target(selectedIndex.toFloat())
        }
    }
    SideEffect {
        expansion.target(if (expanded) 1f else 0f)
        items.forEach { (key, _) -> visibility.getValue(key).target(if (key in hiddenItems) 0f else 1f) }
        if (selectedIndex >= 0 && selectedIndex != adaptiveIndex) {
            lastOrdinaryIndex = selectedIndex
        }
        ordinaryOpacity.target(if (selectedIndex >= 0 && selectedIndex != adaptiveIndex) 1f else 0f)
        if (dragKind != 1) (childPreview ?: actualValue)?.let { child.target(it) }
        restingFill.target(if (dragKind != 0) 0f else 0.8f)
    }

    val trackColor = colors.systemGray5
    BoxWithConstraints(modifier.swipeBackExcluded(enabled).fillMaxWidth().then(if (standalone) Modifier.semantics(mergeDescendants = true) { } else Modifier)) {
        val weights = FloatArray(items.size) { index ->
            val key = items[index].first
            if (key in hiddenItems) 0f else if (key == adaptiveItem && expanded) 3f else 1f
        }
        val targetGeometry = adaptiveGeometry(constraints.maxWidth.toFloat(), weights)
        val unit = remember { AdaptiveSpring(targetGeometry.unit, AdaptiveExpansionSpring) }
        val bounds = remember { mutableMapOf<T, Pair<AdaptiveSpring, AdaptiveSpring>>() }
        items.forEachIndexed { index, (key, _) -> bounds.getOrPut(key) {
            AdaptiveSpring(targetGeometry.cells[index].left, AdaptiveVisibilitySpring) to
                AdaptiveSpring(targetGeometry.cells[index].width, if (key == adaptiveItem) AdaptiveExpansionSpring else AdaptiveVisibilitySpring)
        } }
        SideEffect {
            unit.target(targetGeometry.unit)
            items.forEachIndexed { index, (key, _) ->
                bounds.getValue(key).first.target(targetGeometry.cells[index].left)
                bounds.getValue(key).second.target(targetGeometry.cells[index].width)
            }
        }
        val tracks = ArrayList<AdaptiveSpring>(7 + items.size * 3).apply {
            add(expansion)
            add(ordinaryOpacity)
            add(position)
            add(child)
            add(scale)
            add(restingFill)
            add(unit)
            items.forEach { (key, _) ->
                val (left, width) = bounds.getValue(key)
                add(visibility.getValue(key))
                add(left)
                add(width)
            }
        }
        val running = tracks.any { it.running }
        LaunchedEffect(running, tracks) {
            if (!running) return@LaunchedEffect
            var previous = withFrameNanos { it }
            while (tracks.any { it.running }) {
                val frame = withFrameNanos { it }
                val seconds = (frame - previous) / 1_000_000_000f
                tracks.forEach { it.advance(seconds) }
                previous = frame
            }
        }
        val geometry = AdaptiveGeometry(targetGeometry.width, unit.value,
            items.map { (key, _) -> bounds.getValue(key).let { AdaptiveCell(it.first.value, it.second.value.coerceAtLeast(0f)) } })
        val currentGeometry by rememberUpdatedState(geometry)
        val currentAdaptiveIndex by rememberUpdatedState(adaptiveIndex)
        val currentLtr by rememberUpdatedState(ltr)
        fun childCenter(): Float = geometry.cells[adaptiveIndex].left + geometry.unit * (0.5f + 2f * child.value)
        val center = geometry.ordinaryCenter(position.value, items, adaptiveIndex, hiddenItems)
        val thumbWidth = (geometry.unit - with(density) { 4.dp.toPx() }).coerceAtLeast(1f)
        val ordinaryLeft = center - thumbWidth / 2f
        val childLeft = childCenter() - thumbWidth / 2f
        val physicalLeft = if (ltr) childLeft else geometry.width - childLeft - thumbWidth
        val ordinaryPhysicalLeft = if (ltr) ordinaryLeft else geometry.width - ordinaryLeft - thumbWidth
        val showChildThumb = expansion.value > 0.0001f && childVisible && adaptiveItem !in hiddenItems
        val submitChild by rememberUpdatedState<(Float) -> Boolean> { requested ->
            if (!currentAdaptiveEnabled || !currentExpanded || !requested.isFinite()) false else {
                val next = adaptiveInteractionValue(requested.coerceIn(0f, 1f), currentDiscrete)
                childPreview = if (currentDefer) null else next
                val previous = if (currentDiscrete) lastPreview ?: currentValue else lastPreview
                lastPreview = next
                if (next != previous) currentOnAdaptive(next)
                currentOnFinished?.invoke()
                val resting = if (currentDefer) currentValue else next
                resting?.let { child.target(it, if (currentDefer) AdaptiveReleaseSpring else AdaptiveSnapSpring) }
                true
            }
        }
        fun submitMode(index: Int) {
            val item = currentItems.getOrNull(index) ?: return
            if (currentEnabled && item.first !in currentHidden) currentOnSelected(item.first)
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                Modifier.fillMaxWidth().height(56.dp).alpha(if (enabled) 1f else 0.45f)
                    .pointerInput(enabled, adaptiveEnabled, ltr, adaptiveItem, discrete) {
                        if (!enabled) return@pointerInput
                        fun logical(x: Float) = if (currentLtr) x else size.width - x
                        fun indexAt(x: Float): Int {
                            val visible = currentItems.indices.filter { currentItems[it].first !in currentHidden }
                            return visible.firstOrNull { index ->
                                val cell = currentGeometry.cells[index]
                                x >= cell.left && x < cell.left + cell.width
                            } ?: if (x <= currentGeometry.cells[visible.first()].left) visible.first() else visible.last()
                        }
                        fun updateChild(x: Float, emit: Boolean = true) {
                            val g = currentGeometry
                            val cell = g.cells[currentAdaptiveIndex]
                            draft = adaptiveInteractionValue((logical(x) - cell.left) / cell.width.coerceAtLeast(1f), currentDiscrete)
                            if (dragKind == 1 && emit) {
                                child.snap(draft)
                            } else {
                                child.target(draft, if (currentDiscrete) AdaptiveSnapSpring else AdaptiveReleaseSpring)
                            }
                            val bounded = draft.coerceIn(0f, 1f)
                            if (emit) {
                                val previous = if (currentDiscrete) lastPreview ?: currentValue else lastPreview
                                lastPreview = bounded
                                if (bounded != previous) currentOnAdaptive(bounded)
                            }
                        }
                        fun neighborAt(x: Float): Int? = when {
                            standalone -> null
                            x < with(density) { 20.dp.toPx() } -> currentItems.indices.lastOrNull { it < currentAdaptiveIndex && currentItems[it].first !in currentHidden }
                            x > currentGeometry.width - with(density) { 20.dp.toPx() } -> currentItems.indices.firstOrNull { it > currentAdaptiveIndex && currentItems[it].first !in currentHidden }
                            else -> null
                        }
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val initialIndex = indexAt(logical(down.position.x))
                            val childGesture = initialIndex == currentAdaptiveIndex && currentExpanded
                            val modeGesture = !standalone && !currentExpanded && initialIndex == currentSelectedIndex
                            if (childGesture && !currentAdaptiveEnabled) return@awaitEachGesture
                            if (!childGesture && !modeGesture) {
                                awaitHorizontalControlGesture(down, onTap = { submitMode(indexAt(logical(it.position.x))) })
                                return@awaitEachGesture
                            }
                            val modeStartCenter = currentGeometry.cells[initialIndex].center
                            var modeTarget = initialIndex
                            fun updateMode(x: Float) {
                                val center = modeStartCenter + logical(x) - logical(down.position.x)
                                val visible = currentItems.indices.filter { currentItems[it].first !in currentHidden }
                                val before = visible.lastOrNull { currentGeometry.cells[it].center <= center } ?: visible.first()
                                val after = visible.firstOrNull { currentGeometry.cells[it].center >= center } ?: visible.last()
                                val startCenter = currentGeometry.cells[before].center
                                val endCenter = currentGeometry.cells[after].center
                                val progress = if (before == after) 0f else ((center - startCenter) / (endCenter - startCenter)).coerceIn(0f, 1f)
                                position.snap(lerp(before.toFloat(), after.toFloat(), progress))
                                modeTarget = indexAt(center)
                            }
                            var completed = false
                            var routedMode: Int? = null
                            lastPreview = null
                            try {
                                awaitHorizontalControlGesture(
                                    down,
                                    onTap = { up ->
                                        if (childGesture) {
                                            updateChild(up.position.x, emit = false)
                                            submitChild(draft)
                                        } else submitMode(indexAt(logical(up.position.x)))
                                        completed = true
                                    },
                                    onDrag = { _, pointerPosition, _ ->
                                        if (modeGesture) {
                                            dragKind = 2
                                            updateMode(pointerPosition.x)
                                        } else if (routedMode == null && currentExpanded && currentAdaptiveEnabled) {
                                            if (dragKind == 0) {
                                                dragKind = 1
                                                scale.target(1.3f)
                                            }
                                            val target = neighborAt(logical(pointerPosition.x))
                                            if (target == null) {
                                                updateChild(pointerPosition.x)
                                            } else {
                                                routedMode = target
                                                submitMode(target)
                                            }
                                        }
                                    },
                                    onDragEnd = { _, pointerPosition ->
                                        if (modeGesture) {
                                            updateMode(pointerPosition.x)
                                            submitMode(modeTarget)
                                        } else if (routedMode == null && currentExpanded && currentAdaptiveEnabled) {
                                            updateChild(pointerPosition.x)
                                            submitChild(draft.coerceIn(0f, 1f))
                                        }
                                        completed = true
                                    },
                                )
                            } finally {
                                val modeDrag = dragKind == 2
                                dragKind = 0
                                scale.target(1f)
                                if (modeDrag) {
                                    val resting = if (completed && !currentDefer) modeTarget else currentSelectedIndex
                                    if (resting >= 0) position.target(resting.toFloat(), AdaptiveReleaseSpring)
                                }
                                if (!currentDefer && completed && childGesture && routedMode == null && currentAdaptiveEnabled)
                                    child.target(draft.coerceIn(0f, 1f), AdaptiveReleaseSpring)
                                if (!completed && childGesture && routedMode == null && lastPreview != null && currentAdaptiveEnabled) currentValue?.let {
                                    if (it != lastPreview && (!currentDiscrete || it in listOf(0f, 0.5f, 1f))) currentOnAdaptive(it)
                                }
                                if (currentDefer || !completed || !currentAdaptiveEnabled) {
                                    currentValue?.let { child.target(it, AdaptiveReleaseSpring) }
                                    if (!modeDrag && currentSelectedIndex >= 0 && currentSelectedIndex != currentAdaptiveIndex)
                                        position.target(currentSelectedIndex.toFloat())
                                }
                            }
                        }
                    },
            ) {
                Box(Modifier.fillMaxSize().background(trackColor, Capsule()))
                if (lastOrdinaryIndex >= 0 && items.getOrNull(lastOrdinaryIndex)?.first !in hiddenItems && ordinaryOpacity.value > 0.0001f) {
                    Box(Modifier.align(AbsoluteAlignment.TopLeft)
                        .absoluteOffset { IntOffset(ordinaryPhysicalLeft.roundToInt(), with(density) { 2.dp.roundToPx() }) }
                        .width(with(density) { thumbWidth.toDp() }).height(52.dp)
                        .alpha(ordinaryOpacity.value.coerceIn(0f, 1f))
                        .shadow(elevation = 2.dp, shape = Capsule())
                        .background(colors.elevatedBackground, Capsule())
                        .border(0.5.dp, colors.separator.copy(alpha = 0.45f), Capsule()))
                }
                AdaptiveContents(items, selectedIndex, adaptiveIndex, geometry, expansion.value,
                    itemContent, thumbContent, Modifier.fillMaxSize().clearAndSetSemantics { })
                AdaptiveCells(geometry, Modifier.fillMaxSize().clearAndSetSemantics { }) { index ->
                    if (index == selectedIndex && index != adaptiveIndex) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (itemContent != null) itemContent(items[index].first, true)
                        else Text(items[index].second, style = IosTypography.caption1, color = colors.content)
                    }
                }
                if (expanded) AdaptiveCells(geometry, Modifier.fillMaxSize().clearAndSetSemantics { }) { index ->
                    if (index == adaptiveIndex) Box(Modifier.fillMaxSize().alpha((1f - expansion.value).coerceIn(0f, 1f)),
                        contentAlignment = Alignment.Center) { AdaptiveThumbGlyph(thumbContent) }
                }
                if (showChildThumb) {
                    val thumbModifier = Modifier.align(AbsoluteAlignment.TopLeft)
                        .absoluteOffset { IntOffset(physicalLeft.roundToInt(), with(density) { 2.dp.roundToPx() }) }
                        .width(with(density) { thumbWidth.toDp() }).height(52.dp)
                        .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                        .clearAndSetSemantics { }
                        .alpha(expansion.value.coerceIn(0f, 1f))
                        .shadow(elevation = if (dragKind == 1) 6.dp else 2.5.dp, shape = Capsule())
                        .background(Color.White, Capsule())
                        .border(0.5.dp, Color.Black.copy(alpha = 0.12f), Capsule())
                    Box(modifier = thumbModifier, contentAlignment = Alignment.Center) {
                        AdaptiveThumbGlyph(thumbContent, Color.Black)
                    }
                }
                AdaptiveCells(geometry, Modifier.fillMaxSize()) { index ->
                    val item = items[index]
                    if (item.first !in hiddenItems) {
                        val isAdaptive = index == adaptiveIndex && expanded
                        Box(Modifier.fillMaxSize()
                            .semantics(mergeDescendants = true) {
                                if (!standalone) { role = Role.Tab; this.selected = index == selectedIndex }
                                if (item.second.isNotBlank()) contentDescription = item.second
                                if (!enabled || isAdaptive && !adaptiveEnabled) disabled()
                                if (isAdaptive) {
                                    progressBarRangeInfo = if (displayedValue == null) ProgressBarRangeInfo.Indeterminate
                                        else ProgressBarRangeInfo(displayedValue.coerceIn(0f, 1f), 0f..1f, if (discrete) 1 else 0)
                                    displayedValue?.let { stateDescription = NumberFormat.getPercentInstance().format(it.coerceIn(0f, 1f).toDouble()) }
                                    setProgress { submitChild(it) }
                                } else onClick { if (enabled) { submitMode(index); true } else false }
                            }
                            .onKeyEvent { event ->
                                if (!enabled || event.type != KeyEventType.KeyDown) false
                                else if (isAdaptive && adaptiveEnabled) {
                                    val current = displayedValue ?: 0.5f
                                    fun adjusted(increase: Boolean): Float = if (discrete) {
                                        if (increase) { if (current < 0.5f) 0.5f else 1f }
                                        else if (current > 0.5f) 0.5f else 0f
                                    } else current + if (increase) 0.1f else -0.1f
                                    val next = when (event.key) {
                                        Key.DirectionLeft -> adjusted(!ltr)
                                        Key.DirectionRight -> adjusted(ltr)
                                        Key.DirectionUp -> adjusted(true)
                                        Key.DirectionDown -> adjusted(false)
                                        Key.MoveHome -> 0f
                                        Key.MoveEnd -> 1f
                                        else -> return@onKeyEvent false
                                    }
                                    submitChild(next)
                                } else if (event.key == Key.Enter || event.key == Key.Spacebar) {
                                    submitMode(index); true
                                } else false
                            }
                            .focusable(enabled && (!isAdaptive || adaptiveEnabled)))
                    }
                }
            }
            if (!captionOverride.isNullOrBlank()) {
                Text(captionOverride, style = IosTypography.footnote,
                    color = colors.content, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().semantics { })
            } else if (showLabels) {
                if (standalone) Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
                    adaptiveLabels.forEach { Text(it, style = IosTypography.caption1, color = colors.content,
                        textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
                } else AdaptiveCaptions(geometry, targetGeometry, Modifier.fillMaxWidth().clearAndSetSemantics { }) { index ->
                    Text(items[index].second, style = IosTypography.caption1, color = colors.content,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().alpha(visibility.getValue(items[index].first).value.coerceIn(0f, 1f)))
                }
            }
        }
    }
}

@Composable
private fun AdaptiveCaptions(
    geometry: AdaptiveGeometry,
    targetGeometry: AdaptiveGeometry,
    modifier: Modifier,
    content: @Composable (Int) -> Unit,
) {
    Layout(modifier = modifier, content = { geometry.cells.indices.forEach { Box { content(it) } } }) { measurables, constraints ->
        var visibleHeight = -1
        val children = Array(measurables.size) { index ->
            val targetWidth = targetGeometry.cells[index].width
            val width = (if (targetWidth > 0f) targetWidth else targetGeometry.unit).roundToInt().coerceAtLeast(0)
            measurables[index].measure(constraints.copy(minWidth = width, maxWidth = width)).also {
                if (targetWidth > 0f) visibleHeight = maxOf(visibleHeight, it.height)
            }
        }
        val height = if (visibleHeight < 0) constraints.minHeight else visibleHeight
        layout(constraints.maxWidth, height) {
            children.forEachIndexed { index, child ->
                child.placeRelative((geometry.cells[index].center - child.width / 2f).roundToInt(), 0)
            }
        }
    }
}

@Composable
private fun AdaptiveCells(geometry: AdaptiveGeometry, modifier: Modifier, content: @Composable (Int) -> Unit) {
    Layout(modifier = modifier, content = { geometry.cells.indices.forEach { Box { content(it) } } }) { measurables, constraints ->
        val children = Array(measurables.size) { index ->
            val width = geometry.cells[index].width.roundToInt().coerceAtLeast(0)
            measurables[index].measure(constraints.copy(minWidth = width, maxWidth = width))
        }
        val height = children.maxOfOrNull { it.height } ?: constraints.minHeight
        layout(constraints.maxWidth, height) {
            children.forEachIndexed { index, child -> child.placeRelative(geometry.cells[index].left.roundToInt(), 0) }
        }
    }
}

@Composable
private fun <T> AdaptiveContents(
    items: List<Pair<T, String>>, selectedIndex: Int, adaptiveIndex: Int, geometry: AdaptiveGeometry,
    expansion: Float,
    itemContent: (@Composable BoxScope.(T, Boolean) -> Unit)?, thumbContent: (@Composable () -> Unit)?,
    modifier: Modifier,
) = AdaptiveCells(geometry, modifier) { index ->
    val colors = LocalGlassColors.current
    Box(Modifier.fillMaxSize().alpha(if (geometry.cells[index].width > 0f) 1f else 0f), contentAlignment = Alignment.Center) {
        if (index == adaptiveIndex) {
            val alpha = expansion.coerceIn(0f, 1f)
            Box(Modifier.fillMaxSize().alpha(alpha).background(colors.systemGray4, Capsule()))
            if (index != selectedIndex) Box(Modifier.alpha((1f - expansion).coerceIn(0f, 1f))) { AdaptiveThumbGlyph(thumbContent) }
            AdaptiveGlyphAt(geometry.unit / 2f, Modifier.alpha(alpha)) { SfIcon("waveform", null, size = 22.dp, tint = Color(0xFF8E8E93)) }
            AdaptiveGlyphAt(geometry.cells[index].width - geometry.unit / 2f, Modifier.alpha(alpha)) { SfIcon("waveform", null, size = 22.dp, tint = Color(0xFF8E8E93)) }
        } else if (index != selectedIndex) {
            if (itemContent != null) itemContent(items[index].first, false)
            else Text(items[index].second, style = IosTypography.caption1, color = colors.content, maxLines = 1)
        }
    }
}

@Composable
private fun AdaptiveGlyphAt(center: Float, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(modifier = modifier.fillMaxSize(), content = { Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) { content() } }) { measurables, constraints ->
        val frame = 58.dp.roundToPx()
        val child = measurables.single().measure(Constraints.fixed(frame, frame))
        layout(constraints.maxWidth, constraints.maxHeight) { child.placeRelative((center - frame / 2f).roundToInt(), (constraints.maxHeight - frame) / 2) }
    }
}

@Composable
private fun AdaptiveThumbGlyph(content: (@Composable () -> Unit)?, tint: Color = LocalGlassColors.current.content) {
    if (content != null) content()
    else SfIcon("waveform", null, size = 26.dp, tint = tint)
}

/**
 * 1:1 Fresnel Segmented Control matching iOS Cupertino segmented pill bar.
 * Supports real-time horizontal drag-to-scrub via [FresnelNavigationTabMotion],
 * subtle lift/flex physics, Capsule() track & thumb, and smooth spring settlement.
 */
@Composable
fun <T> FresnelSegmentedControl(
    items: List<Pair<T, String>>,
    selected: T? = null,
    selectedKey: T? = selected,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = emptyBackdrop(),
    positionAnimation: Animatable<Float, AnimationVector1D>? = null,
    height: Dp = 34.dp,
    enabled: Boolean = true,
    deferSelection: Boolean = false,
    itemModifier: ((Int, T) -> Modifier)? = null,
    itemContent: (@Composable BoxScope.(value: T, selected: Boolean) -> Unit)? = null,
) {
    require(items.isNotEmpty())
    require(height.value.isFinite() && height > 4.dp) { "Segment height must be finite and greater than 4 dp." }
    val effectiveSelected = selectedKey ?: selected
    val colors = LocalGlassColors.current
    val appearance = LocalGlassAppearance.current
    val isLight = !colors.isDark
    val selectedIndex = if (effectiveSelected == null) -1 else items.indexOfFirst { it.first == effectiveSelected }
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentDeferSelection by rememberUpdatedState(deferSelection)
    val currentItems by rememberUpdatedState(items)
    val currentOnSelected by rememberUpdatedState(onSelected)
    val scope = rememberCoroutineScope()
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val trackColor = colors.segmentedControlBackground.let {
        if (appearance.reduceTransparency) it.compositeOver(colors.elevatedBackground) else it
    }
    val indicatorHeight = height - 4.dp
    val indicatorColor = if (isLight) Color.White else Color(0xFF636366)
    val dragCoordinateSpace = remember { mutableStateOf<LayoutCoordinates?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .swipeBackExcluded(enabled)
            .height(height)
            .selectableGroup()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(Capsule())
            .onGloballyPositioned { dragCoordinateSpace.value = it },
    ) {
        val density = LocalDensity.current
        val contentWidthPx = constraints.maxWidth.coerceAtLeast(items.size).toFloat()
        val tabWidthPx = contentWidthPx / items.size
        val insetPx = with(density) { 2.dp.toPx() }
        val indicatorWidthPx = (tabWidthPx - 2f * insetPx).coerceAtLeast(1f)
        val indicatorHeightPx = with(density) { indicatorHeight.toPx() }
        fun positionOf(index: Int): Float = index.coerceAtLeast(0) * tabWidthPx
        fun logicalX(position: Offset): Float = if (isLtr) position.x else contentWidthPx - position.x
        fun indexAt(x: Float): Int = (x / tabWidthPx).toInt().coerceIn(0, items.lastIndex)

        val motion = remember(scope, tabWidthPx, indicatorWidthPx, indicatorHeightPx, density, items.size, isLtr, positionAnimation) {
            var touchAnchor = 0f
            FresnelNavigationTabMotion(
                animationScope = scope,
                isTopBar = false,
                density = density.density,
                initialCenterPx = positionAnimation?.value?.times(tabWidthPx) ?: positionOf(selectedIndex),
                initialWidthPx = indicatorWidthPx,
                heightPx = indicatorHeightPx,
                dragCoordinateSpace = { dragCoordinateSpace.value },
                onDragStarted = { position ->
                    val x = logicalX(position)
                    val startedOnSelected = indexAt(x) == currentSelectedIndex
                    touchAnchor = if (startedOnSelected) {
                        (x - centerPx - tabWidthPx / 2f).coerceIn(-indicatorWidthPx / 2f, indicatorWidthPx / 2f)
                    } else {
                        0f
                    }
                },
                onDragStopped = { position, _ ->
                    val target = indexAt(logicalX(position))
                    val restingIndex = if (currentDeferSelection) currentSelectedIndex else target
                    moveTo(positionOf(if (restingIndex >= 0) restingIndex else target), indicatorWidthPx)
                    if (currentEnabled) currentOnSelected(currentItems[target].first)
                },
                onDragCancelled = {
                    val resting = currentSelectedIndex.coerceAtLeast(0)
                    moveTo(positionOf(resting), indicatorWidthPx)
                },
                onDrag = { position, _ ->
                    val center = (logicalX(position) - tabWidthPx / 2f - touchAnchor)
                        .coerceIn(0f, positionOf(items.lastIndex))
                    moveTo(center, indicatorWidthPx, tracking = true)
                },
                sharedPositionAnimation = positionAnimation,
                positionStepPx = tabWidthPx,
            )
        }
        var pressedIndex by remember(motion) { mutableIntStateOf(-1) }
        LaunchedEffect(selectedIndex, enabled, motion) {
            if (!enabled) motion.cancelPress()
            if (selectedIndex >= 0 && !motion.isDragging) motion.moveTo(positionOf(selectedIndex), indicatorWidthPx)
        }
        val onUserSelected: (T) -> Unit = remember(motion) {
            { value ->
                if (currentEnabled) {
                    motion.press()
                    currentOnSelected(value)
                    motion.release()
                }
            }
        }
        val isLifted by remember(motion) { derivedStateOf { motion.pressProgress > 0.0001f } }

        // Outer Capsule track
        Box(
            Modifier
                .fillMaxSize()
                .background(trackColor, Capsule()),
        )

        // Sliding Capsule indicator pill with shadow, hairline border, lift & flex
        if (selectedIndex >= 0 || isLifted) {
            Box(
                Modifier
                    .align(AbsoluteAlignment.TopLeft)
                    .graphicsLayer {
                        val center = tabWidthPx / 2f + motion.centerPx
                        val physicalCenter = if (isLtr) center else contentWidthPx - center
                        translationX = physicalCenter - size.width / 2f + (if (isLtr) motion.flexOffsetPx else -motion.flexOffsetPx)
                        translationY = insetPx
                        val liftScale = 1f + 0.03f * motion.pressProgress
                        scaleX = motion.scaleX * liftScale
                        scaleY = motion.scaleY * liftScale
                    }
                    .height(indicatorHeight)
                    .layout { measurable, constraints ->
                        val width = indicatorWidthPx.fastRoundToInt()
                        val child = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                        layout(width, child.height) { child.place(0, 0) }
                    }
                    .shadow(elevation = (2f + motion.pressProgress).dp, shape = Capsule())
                    .clip(Capsule())
                    .background(indicatorColor, Capsule())
                    .border(0.5.dp, Color.Black.copy(alpha = 0.08f), Capsule()),
            )
        }

        // Segment labels / custom tab content
        Row(
            Modifier
                .fillMaxSize()
                .clip(Capsule())
                .padding(vertical = 2.dp),
        ) {
            SegmentedTabContent(
                items = items,
                selectedIndex = selectedIndex,
                onSelected = onUserSelected,
                enabled = enabled,
                itemModifier = itemModifier,
                itemContent = itemContent,
                pressedIndex = pressedIndex,
            )
        }

        // Touch/drag scrub overlay (allows scrubbing from anywhere across the control + clean taps)
        if (enabled) {
            val onPressChange: (Offset?) -> Unit = remember(motion) {
                { position ->
                    pressedIndex = position?.let { indexAt(logicalX(it)) }
                        ?.takeUnless { it == currentSelectedIndex } ?: -1
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .then(
                        motion.gestureModifier(
                            canTrackFrom = null,
                            onPressChange = onPressChange,
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun <T> RowScope.SegmentedTabContent(
    items: List<Pair<T, String>>,
    selectedIndex: Int,
    onSelected: (T) -> Unit,
    enabled: Boolean,
    itemModifier: ((Int, T) -> Modifier)?,
    itemContent: (@Composable BoxScope.(value: T, selected: Boolean) -> Unit)?,
    interactive: Boolean = true,
    pressedIndex: Int = -1,
) {
    val colors = LocalGlassColors.current
    items.forEachIndexed { index, (key, label) ->
        val isSelected = index == selectedIndex
        val pressed = index == pressedIndex
        val contentColor by animateColorAsState(
            targetValue = when {
                isSelected -> colors.content
                pressed -> colors.secondaryContent
                else -> colors.secondaryContent
            },
            animationSpec = tween(if (pressed) 60 else 140),
            label = "SegmentPressColor",
        )
        val extraModifier = itemModifier?.invoke(index, key) ?: Modifier
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(Capsule())
                .then(extraModifier)
                .then(
                    if (interactive) {
                        Modifier.selectable(
                            selected = isSelected,
                            enabled = enabled,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { if (enabled) onSelected(key) },
                        )
                    } else Modifier,
                )
                .then(if (itemContent != null) Modifier.semantics { contentDescription = label } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (itemContent == null) {
                Text(
                    text = label,
                    style = IosTypography.subheadline.copy(fontSize = 13.5.sp),
                    color = if (isSelected) colors.content else contentColor,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                )
            } else {
                CompositionLocalProvider(
                    LocalContentColor provides contentColor,
                    LocalGlassContentColor provides contentColor,
                ) {
                    Box(Modifier.clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
                        itemContent(key, isSelected)
                    }
                }
            }
        }
    }
}

@Composable
fun FresnelCard(
    modifier: Modifier = Modifier,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalGlassColors.current
    val shape = ContinuousRoundedRectangle(LocalGlassDimensions.current.regularCornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.elevatedBackground, shape)
            .border(0.5.dp, colors.separator.copy(alpha = 0.45f), shape)
            .fresnelInteractiveSurface(
                shape = shape,
                enabled = onClick != null,
                fallbackColor = colors.elevatedBackground,
            )
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ) else Modifier
            ),
        content = {
            CompositionLocalProvider(
                LocalContentColor provides colors.content,
                LocalGlassContentColor provides colors.content,
            ) {
                content()
            }
        },
    )
}
