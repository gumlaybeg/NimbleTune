package com.gumlaybeg.nimbletune.ui.fresnel

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 1:1 Fresnel Switch: 63 x 28 dp track and 37 x 24 dp elastic liquid thumb.
 * Provides tap, drag, and lift spring physics compatible with Android 8+.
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
                        detectHorizontalDragGestures(
                            onDragStart = { animation.press() },
                            onDragEnd = {
                                animation.release()
                                fraction = if (didDrag) {
                                    if (fraction >= 0.5f) 1f else 0f
                                } else if (currentChecked) 0f else 1f
                                didDrag = false
                                animation.updateTarget(fraction)
                                currentOnCheckedChange(fraction == 1f)
                            },
                            onDragCancel = {
                                animation.release()
                                didDrag = false
                                fraction = if (currentChecked) 1f else 0f
                                animation.updateTarget(fraction)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                didDrag = true
                                val delta = dragAmount / travelPx
                                fraction = if (ltr) (fraction + delta).fastCoerceIn(0f, 1f)
                                else (fraction - delta).fastCoerceIn(0f, 1f)
                                animation.snapValue(fraction)
                            }
                        )
                    }
                } else Modifier
            )
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnCheckedChange(!currentChecked)
            },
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
                .clip(Capsule())
                .background(Color.White)
                .fresnelInteractiveSurface(
                    shape = Capsule(),
                    liftScale = 1.05f,
                    pressScale = 0.98f,
                ),
        )
    }
}

/**
 * 1:1 Fresnel continuous Slider with immediate local feedback and Apple rounded proportions.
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
    val colors = LocalGlassColors.current
    val accent = colors.accent
    val isLight = !colors.isDark
    val trackBg = if (isLight) Color(0xFF787878).copy(alpha = 0.20f) else Color(0xFF787880).copy(alpha = 0.36f)

    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val progress = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    var widthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .semantics(mergeDescendants = true) {
                if (!enabled) disabled()
                setProgress { target ->
                    val clamped = target.coerceIn(0f, 1f)
                    currentOnValueChange(valueRange.start + clamped * span)
                    currentOnValueChangeFinished?.invoke()
                    true
                }
            }
            .pointerInput(enabled, span, valueRange) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        if (widthPx > 0f) {
                            val nextProgress = (offset.x / widthPx).coerceIn(0f, 1f)
                            currentOnValueChange(valueRange.start + nextProgress * span)
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        currentOnValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (widthPx > 0f) {
                            val nextProgress = (change.position.x / widthPx).coerceIn(0f, 1f)
                            currentOnValueChange(valueRange.start + nextProgress * span)
                        }
                    }
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        widthPx = with(LocalDensity.current) { maxWidth.toPx() }

        // Track Background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(Capsule())
                .background(trackBg),
        )

        // Active Fill
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = progress)
                .height(6.dp)
                .clip(Capsule())
                .background(accent),
        )

        // Thumb
        val thumbRadius = if (isDragging) 14.dp else 12.dp
        val thumbOffset = with(LocalDensity.current) {
            val maxTravel = (maxWidth - thumbRadius * 2).toPx().coerceAtLeast(0f)
            (maxTravel * progress).toDp()
        }

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbRadius * 2)
                .clip(CircleShape)
                .background(Color.White)
                .fresnelInteractiveSurface(
                    shape = CircleShape,
                    liftScale = 1.08f,
                    pressScale = 0.94f,
                ),
        )
    }
}

@Composable
fun FresnelAdaptiveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    backdrop: Backdrop = emptyBackdrop(),
    onValueChangeFinished: (() -> Unit)? = null,
) = FresnelSlider(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier,
    valueRange = valueRange,
    enabled = enabled,
    backdrop = backdrop,
    onValueChangeFinished = onValueChangeFinished,
)

@Composable
fun FresnelVolumeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) = FresnelSlider(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier,
    valueRange = 0f..1f,
    enabled = enabled,
)

/**
 * 1:1 Fresnel Segmented Control matching iOS Cupertino segmented pill bar.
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
    val effectiveSelected = selectedKey ?: selected
    val colors = LocalGlassColors.current
    val selectedIndex = items.indexOfFirst { it.first == effectiveSelected }
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .clip(ContinuousRoundedRectangle(LocalGlassDimensions.current.compactCornerRadius))
            .background(colors.segmentedControlBackground)
            .padding(2.5.dp)
            .selectableGroup(),
    ) {
        val count = items.size
        val segmentWidth = maxWidth / count

        // Sliding indicator pill
        if (selectedIndex >= 0) {
            val pillOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                label = "fresnelSegmentedIndicator",
            )
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(ContinuousRoundedRectangle(12.dp))
                    .background(colors.elevatedBackground)
                    .fresnelInteractiveSurface(
                        shape = ContinuousRoundedRectangle(12.dp),
                        liftScale = 1.02f,
                    ),
            )
        }

        // Segments
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, (value, label) ->
                val isSelected = index == selectedIndex
                val extraModifier = itemModifier?.invoke(index, value) ?: Modifier
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(extraModifier)
                        .clickable(
                            enabled = enabled,
                            role = Role.Tab,
                            onClick = { onSelected(value) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (itemContent != null) {
                        itemContent(value, isSelected)
                    } else {
                        Text(
                            text = label,
                            style = IosTypography.subheadline,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) colors.content else colors.secondaryContent,
                        )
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
            .fresnelInteractiveSurface(
                shape = shape,
                enabled = onClick != null,
            )
            .then(
                if (onClick != null) Modifier.clickable(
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
