package com.gumlaybeg.nimbletune.ui.glasmio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 1:1 Glasmio Switch (63 x 28 dp pill track, 37 x 24 dp elastic liquid thumb)
 * supporting tap + drag + press lift/lens effect on Android 8+.
 */
@Composable
fun GlasmioSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onTintColor: Color = Color.Unspecified,
) {
    val colors = GlasmioTheme.colors
    val appearance = GlasmioTheme.appearance
    val haptic = LocalHapticFeedback.current
    val onColor = if (onTintColor == Color.Unspecified) colors.switchOnTrack else onTintColor
    val offColor = colors.switchOffTrack

    val density = LocalDensity.current
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val travelPx = with(density) { 22.dp.toPx() }
    val scope = rememberCoroutineScope()
    val currentEnabled by rememberUpdatedState(enabled)
    val currentChecked by rememberUpdatedState(checked)
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)

    var didDrag by remember { mutableStateOf(false) }
    var fraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }

    val dragState = remember(scope, travelPx, ltr) {
        GlasmioDampedDragState(
            animationScope = scope,
            initialValue = if (checked) 1f else 0f,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = if (appearance.reduceMotion) 1f else 1.32f,
            onDragStopped = {
                if (!currentEnabled) return@GlasmioDampedDragState
                val nextChecked = if (didDrag) fraction >= 0.5f else !currentChecked
                fraction = if (nextChecked) 1f else 0f
                didDrag = false
                updateValue(fraction)
                if (nextChecked != currentChecked) {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                }
                currentOnCheckedChange(nextChecked)
            },
            onDrag = { _, dragAmount ->
                if (!currentEnabled) return@GlasmioDampedDragState
                if (abs(dragAmount.x) > 0.5f) didDrag = true
                val delta = dragAmount.x / travelPx
                fraction = if (ltr) {
                    (fraction + delta).coerceIn(0f, 1f)
                } else {
                    (fraction - delta).coerceIn(0f, 1f)
                }
                updateValue(fraction)
            },
            consumeGestures = true,
        )
    }

    LaunchedEffect(checked) {
        val target = if (checked) 1f else 0f
        if (!dragState.isDragging && abs(dragState.targetValue - target) > 0.001f) {
            fraction = target
            dragState.animateToValue(target, animatePress = false)
        }
    }

    val trackColor = colorLerp(offColor, onColor, dragState.value.coerceIn(0f, 1f))
    val lifted = dragState.pressProgress > 0.02f && !appearance.reduceMotion
    val thumbElevation by animateDpAsState(
        targetValue = if (lifted) 6.dp else 2.dp,
        animationSpec = tween(140),
        label = "switchThumbElevation",
    )

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .size(width = 63.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor, CircleShape)
            .then(
                if (enabled) {
                    dragState.modifier
                } else {
                    Modifier
                }
            )
            .semantics {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val paddingPx = with(density) { 2.dp.toPx() }
        val liftScaleX = lerp(1f, 1.24f, dragState.pressProgress)
        val liftScaleY = lerp(1f, 1.20f, dragState.pressProgress)
        val thumbGlassTint = Color.White.copy(alpha = lerp(1f, if (colors.isDark) 0.88f else 0.94f, dragState.pressProgress))

        Box(
            modifier = Modifier
                .graphicsLayer {
                    val x = lerp(paddingPx, paddingPx + travelPx, dragState.value.coerceIn(0f, 1f))
                    translationX = if (ltr) x else -x
                    scaleX = liftScaleX
                    scaleY = liftScaleY
                }
                .size(width = 37.dp, height = 24.dp)
                .shadow(elevation = thumbElevation, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(thumbGlassTint, CircleShape)
                .then(
                    if (lifted) {
                        Modifier.border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.95f),
                                    Color.White.copy(alpha = 0.25f),
                                )
                            ),
                            shape = CircleShape,
                        )
                    } else {
                        Modifier.border(0.5.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
                    }
                )
        )
    }
}

/**
 * 1:1 Glasmio Liquid Slider with immediate drag feedback, lifting glass thumb,
 * and end-of-track elasticity on Android 8+.
 */
@Composable
fun GlasmioSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    accentColor: Color = Color.Unspecified,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val colors = GlasmioTheme.colors
    val appearance = GlasmioTheme.appearance
    val accent = if (accentColor == Color.Unspecified) colors.accent else accentColor
    val trackColor = if (colors.isDark) {
        Color(0xFF787880).copy(alpha = 0.36f)
    } else {
        Color(0xFF787878).copy(alpha = 0.20f)
    }

    val safeValue = value.takeIf { it.isFinite() }?.coerceIn(valueRange) ?: valueRange.start
    val currentEnabled by rememberUpdatedState(enabled)
    val currentValue by rememberUpdatedState(safeValue)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    var dragValue by remember(valueRange, enabled) { mutableFloatStateOf(safeValue) }
    var dragging by remember(valueRange, enabled) { mutableStateOf(false) }

    val snapValue: (Float) -> Float = { raw ->
        val clamped = raw.coerceIn(valueRange)
        if (steps > 0) {
            val span = valueRange.endInclusive - valueRange.start
            val stepCount = steps + 1
            val index = (((clamped - valueRange.start) / span) * stepCount).roundToInt().coerceIn(0, stepCount)
            valueRange.start + (span / stepCount) * index
        } else {
            clamped
        }
    }

    val displayedValue = if (dragging) dragValue else currentValue
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val progress = ((displayedValue - valueRange.start) / span).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .progressSemantics(displayedValue, valueRange, steps)
            .semantics {
                if (!enabled) disabled()
                setProgress { requested ->
                    if (!enabled || !requested.isFinite()) {
                        false
                    } else {
                        val snapped = snapValue(requested)
                        currentOnValueChange(snapped)
                        currentOnFinished?.invoke()
                        true
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val trackWidthPx = constraints.maxWidth.toFloat()
        val thumbWidthPx = with(density) { 36.dp.toPx() }.coerceAtMost(trackWidthPx)
        val travelPx = (trackWidthPx - thumbWidthPx).coerceAtLeast(1f)
        val scope = rememberCoroutineScope()

        val dragState = remember(scope, valueRange, enabled, travelPx) {
            GlasmioDampedDragState(
                animationScope = scope,
                initialValue = safeValue,
                valueRange = valueRange,
                visibilityThreshold = span / 1000f,
                initialScale = 1f,
                pressedScale = if (appearance.reduceMotion) 1f else 1.28f,
                onDragStarted = { startOffset ->
                    if (!currentEnabled) return@GlasmioDampedDragState
                    dragging = true
                    val rawFrac = ((startOffset.x - thumbWidthPx / 2f) / travelPx).coerceIn(0f, 1f)
                    val directedFrac = if (ltr) rawFrac else 1f - rawFrac
                    val next = snapValue(lerp(valueRange.start, valueRange.endInclusive, directedFrac))
                    dragValue = next
                    snapValue(next)
                    if (next != currentValue) currentOnValueChange(next)
                },
                onDragStopped = {
                    dragging = false
                    if (currentEnabled) currentOnFinished?.invoke()
                },
                onDragCancelled = {
                    dragging = false
                },
                onDrag = { _, dragAmount ->
                    if (!currentEnabled) return@GlasmioDampedDragState
                    val fracDelta = (dragAmount.x / travelPx) * if (ltr) 1f else -1f
                    val next = snapValue(dragValue + fracDelta * span)
                    if (next != dragValue) {
                        dragValue = next
                        updateValue(next)
                        currentOnValueChange(next)
                    }
                },
                consumeGestures = true,
            )
        }

        LaunchedEffect(safeValue) {
            if (!dragging && abs(dragState.targetValue - safeValue) > span / 1000f) {
                dragState.updateValue(safeValue)
            }
        }

        // Capsule track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(trackColor, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .layout { measurable, constraints ->
                        val w = (constraints.maxWidth * progress).fastRoundToInt().coerceIn(0, constraints.maxWidth)
                        val placeable = measurable.measure(Constraints.fixed(w, constraints.maxHeight))
                        layout(w, placeable.height) {
                            placeable.place(0, 0)
                        }
                    }
                    .clip(CircleShape)
                    .background(accent, CircleShape)
            )
        }

        // Glasmio lifting pill thumb
        val lifted = (dragging || dragState.pressProgress > 0.02f) && !appearance.reduceMotion
        val liftProgress = dragState.pressProgress.coerceIn(0f, 1f)
        val thumbElevation by animateDpAsState(
            targetValue = if (lifted) 8.dp else 2.5.dp,
            animationSpec = tween(130),
            label = "sliderThumbElevation",
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .graphicsLayer {
                    val x = lerp(0f, travelPx, progress)
                    translationX = if (ltr) x else -x
                    scaleX = lerp(1f, 1.24f, liftProgress)
                    scaleY = lerp(1f, 1.28f, liftProgress)
                }
                .size(width = 36.dp, height = 22.dp)
                .shadow(thumbElevation, CircleShape, clip = false)
                .clip(CircleShape)
                .background(
                    Color.White.copy(alpha = lerp(1f, if (colors.isDark) 0.85f else 0.92f, liftProgress)),
                    CircleShape
                )
                .border(
                    width = if (lifted) 1.dp else 0.5.dp,
                    color = if (lifted) Color.White.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.10f),
                    shape = CircleShape,
                )
        )

        if (enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(dragState.modifier)
            )
        }
    }
}

enum class GlasmioButtonSize {
    Small,
    Medium,
    Large,
}

@Composable
fun GlasmioButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    emphasis: GlassEmphasis = GlassEmphasis.Regular,
    size: GlasmioButtonSize = GlasmioButtonSize.Medium,
    destructive: Boolean = false,
    accentColor: Color = Color.Unspecified,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = GlasmioTheme.colors
    val height = when (size) {
        GlasmioButtonSize.Small -> 30.dp
        GlasmioButtonSize.Medium -> 38.dp
        GlasmioButtonSize.Large -> 50.dp
    }
    val horizontalPadding = when (size) {
        GlasmioButtonSize.Small -> 12.dp
        GlasmioButtonSize.Medium -> 16.dp
        GlasmioButtonSize.Large -> 22.dp
    }

    val effectiveAccent = when {
        destructive -> colors.destructive
        accentColor != Color.Unspecified -> accentColor
        else -> colors.accent
    }
    val surfaceTint = when {
        !enabled -> colors.container.copy(alpha = 0.45f)
        emphasis == GlassEmphasis.Prominent -> effectiveAccent
        else -> null
    }
    val contentColor = when {
        !enabled -> colors.tertiaryContent
        emphasis == GlassEmphasis.Prominent -> if (effectiveAccent.luminance() > 0.50f) Color(0xFF121216) else Color.White
        destructive -> colors.destructive
        else -> colors.content
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .height(height)
            .glasmioInteractiveSurface(
                shape = CircleShape,
                interactionSource = interactionSource,
                enabled = enabled,
                surfaceTint = surfaceTint,
                fallbackColor = if (emphasis == GlassEmphasis.Prominent) effectiveAccent else colors.systemGray5,
                liftScale = 1.042f,
                pressScale = 0.945f,
                squashStrength = 0.05f,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(
                MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (size == GlasmioButtonSize.Small) 13.sp else 15.sp,
                )
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

@Composable
fun GlasmioIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    surfaceTint: Color? = null,
    contentColor: Color = Color.Unspecified,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = GlasmioTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val resolvedContentColor = when {
        !enabled -> colors.tertiaryContent
        contentColor != Color.Unspecified -> contentColor
        else -> colors.content
    }

    Box(
        modifier = modifier
            .size(size)
            .glasmioInteractiveSurface(
                shape = CircleShape,
                interactionSource = interactionSource,
                enabled = enabled,
                surfaceTint = surfaceTint,
                fallbackColor = colors.container,
                liftScale = 1.06f,
                pressScale = 0.93f,
                squashStrength = 0.055f,
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
            content()
        }
    }
}

/**
 * Floating Glasmio capsule filter chip for Home / Browse / Search chrome.
 */
@Composable
fun GlasmioChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = GlasmioTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val tint = if (selected) {
        colors.accent.copy(alpha = if (colors.isDark) 0.88f else 0.92f)
    } else {
        null
    }
    val textColor = when {
        !enabled -> colors.tertiaryContent
        selected -> if (colors.accent.luminance() > 0.50f) Color(0xFF121216) else Color.White
        else -> colors.content
    }

    Box(
        modifier = modifier
            .height(34.dp)
            .glasmioInteractiveSurface(
                shape = CircleShape,
                interactionSource = interactionSource,
                selected = selected,
                enabled = enabled,
                surfaceTint = tint,
                fallbackColor = if (selected) colors.accent else colors.systemGray5,
                liftScale = 1.05f,
                pressScale = 0.94f,
                squashStrength = 0.055f,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            trailingContent?.invoke()
        }
    }
}

/**
 * Floating Glasmio liquid glass circular/squircle FAB.
 */
@Composable
fun GlasmioFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    prominent: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = GlasmioTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val tint = if (prominent) colors.accent.copy(alpha = 0.92f) else colors.container
    val iconColor = if (prominent) {
        if (colors.accent.luminance() > 0.50f) Color(0xFF121216) else Color.White
    } else {
        colors.content
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 8.dp, shape = CircleShape, clip = false)
            .glasmioInteractiveSurface(
                shape = CircleShape,
                interactionSource = interactionSource,
                surfaceTint = tint,
                fallbackColor = if (prominent) colors.accent else colors.elevatedBackground,
                liftScale = 1.07f,
                pressScale = 0.91f,
                squashStrength = 0.07f,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides iconColor) {
            content()
        }
    }
}

/**
 * 1:1 Glasmio Segmented Control with spring-animated selection capsule and touch lift.
 */
@Composable
fun <T> GlasmioSegmentedControl(
    items: List<Pair<T, String>>,
    selectedKey: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    itemModifier: (Int, T) -> Modifier = { _, _ -> Modifier },
) {
    if (items.isEmpty()) return
    val colors = GlasmioTheme.colors
    val appearance = GlasmioTheme.appearance
    val selectedIndex = items.indexOfFirst { it.first == selectedKey }.coerceAtLeast(0)
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr

    val indicatorColor = if (colors.isDark) {
        Color(0xFF3A3A3E)
    } else {
        Color.White
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(CircleShape)
            .background(colors.segmentedControlBackground, CircleShape)
            .border(0.5.dp, colors.subtleStroke.copy(alpha = 0.45f), CircleShape)
            .padding(3.dp)
            .selectableGroup(),
    ) {
        val segmentWidth = maxWidth / items.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = if (appearance.reduceMotion) tween(0) else androidx.compose.animation.core.spring(
                dampingRatio = 0.78f,
                stiffness = 440f,
            ),
            label = "glasmioSegmentedOffset",
        )
        val indicatorX = if (ltr) indicatorOffset else (maxWidth - segmentWidth - indicatorOffset)

        Box(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val w = segmentWidth.roundToPx().coerceAtLeast(1)
                    val placeable = measurable.measure(Constraints.fixed(w, constraints.maxHeight))
                    layout(w, placeable.height) {
                        placeable.place(indicatorX.roundToPx(), 0)
                    }
                }
                .fillMaxHeight()
                .shadow(2.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(indicatorColor, CircleShape)
                .border(0.5.dp, colors.subtleStroke, CircleShape)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { index, (key, label) ->
                val isSelected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.content else colors.secondaryContent,
                    animationSpec = tween(140),
                    label = "glasmioSegmentText",
                )
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = itemModifier(index, key)
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(
                            selected = isSelected,
                            enabled = enabled,
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelected(key) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Clean Apple Music / iOS Inset Grouped Section container with solid elevated backing
 * (no frosted glass blur on content containers) and crisp hairline borders.
 */
@Composable
fun GlasmioGroupedSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    cornerRadius: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = GlasmioTheme.colors
    val shape: CornerBasedShape = RoundedCornerShape(cornerRadius)
    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                ),
                color = colors.secondaryContent,
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp, top = 6.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.elevatedBackground, shape)
                .border(0.5.dp, colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f), shape),
            content = content,
        )
    }
}

@Composable
fun GlasmioHairlineDivider(
    modifier: Modifier = Modifier,
    insetStart: Dp = 54.dp,
) {
    HorizontalDivider(
        modifier = modifier.padding(start = insetStart),
        thickness = 0.5.dp,
        color = GlasmioTheme.colors.separator.copy(alpha = 0.65f),
    )
}

/**
 * Floating Apple Music / iOS 26 Glasmio top navigation chrome with pill back button,
 * collapsible floating title pill, and optional trailing floating action pills.
 */
@Composable
fun GlasmioTopBar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backButtonModifier: Modifier = Modifier,
    onBackLongClick: (() -> Unit)? = null,
    title: String? = null,
    titleAlpha: Float = 1f,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = GlasmioTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        GlasmioIconButton(
            onClick = onBack,
            onLongClick = onBackLongClick,
            size = 40.dp,
            modifier = backButtonModifier,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }

        if (!title.isNullOrBlank() && titleAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 12.dp)
                    .graphicsLayer { alpha = titleAlpha.coerceIn(0f, 1f) }
                    .glasmioInteractiveSurface(
                        shape = CircleShape,
                        enabled = false,
                        fallbackColor = colors.container,
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    ),
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        if (trailingContent != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = trailingContent,
            )
        } else {
            Spacer(Modifier.size(40.dp))
        }
    }
}
