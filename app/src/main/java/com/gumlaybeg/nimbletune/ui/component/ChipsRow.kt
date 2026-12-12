package com.gumlaybeg.nimbletune.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

@Composable
fun <E> ChipsRow(
    chips: List<Pair<E, String>>,
    currentValue: E,
    onValueUpdate: (E) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: (E) -> Boolean = { false }
) {
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.width(12.dp))

        chips.forEach { (value, label) ->
            val isSelected = currentValue == value
            val interactionSource = remember { MutableInteractionSource() }
            FilterChip(
                label = { Text(label) },
                selected = isSelected,
                interactionSource = interactionSource,
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = if (useGlass) {
                        if (isLight) Color(0xFFFAFAFA).copy(alpha = 0.55f)
                        else Color(0xFF1F1F24).copy(alpha = 0.52f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    selectedContainerColor = if (useGlass) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                ),
                border = if (useGlass) {
                    BorderStroke(
                        width = 0.5.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else if (isLight) {
                            Color.White.copy(alpha = 0.65f)
                        } else {
                            Color.White.copy(alpha = 0.16f)
                        }
                    )
                } else {
                    FilterChipDefaults.filterChipBorder(enabled = true, selected = isSelected)
                },
                modifier = Modifier
                    .glassLiftSquash(
                        interactionSource = interactionSource,
                        selected = isSelected,
                        enabled = LocalLiquidGlassEnabled.current,
                        liftScale = 1.055f,
                        pressScale = 0.925f,
                        squashStrength = 0.06f,
                    ),
                onClick = { onValueUpdate(value) },
                trailingIcon = {
                    if (isLoading(value)) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            )

            Spacer(Modifier.width(8.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <E> ChipsLazyRow(
    chips: List<Pair<E, String>>,
    currentValue: E,
    onValueUpdate: (E) -> Unit,
    modifier: Modifier = Modifier,
    selected: ((E) -> Boolean)? = null,
    isLoading: (E) -> Boolean = { false }
) {
    val haptic = LocalHapticFeedback.current
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val tween: FiniteAnimationSpec<Float> = tween(
        durationMillis = 300,
        easing = FastOutSlowInEasing
    )

    val placementTween: FiniteAnimationSpec<IntOffset> = tween(
        durationMillis = 300,
        easing = LinearOutSlowInEasing
    )

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
    ) {
        item(
            key = "spacer"
        ) {
            Spacer(Modifier.width(12.dp))
        }

        items(
            items = chips,
            key = { it.second }
        ) { (value, label) ->
            val isSelected = selected?.let { it(value) } ?: (currentValue == value)
            val interactionSource = remember { MutableInteractionSource() }
            FilterChip(
                label = { Text(label) },
                selected = isSelected,
                interactionSource = interactionSource,
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = if (useGlass) {
                        if (isLight) Color(0xFFFAFAFA).copy(alpha = 0.55f)
                        else Color(0xFF1F1F24).copy(alpha = 0.52f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    selectedContainerColor = if (useGlass) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                ),
                border = if (useGlass) {
                    BorderStroke(
                        width = 0.5.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else if (isLight) {
                            Color.White.copy(alpha = 0.65f)
                        } else {
                            Color.White.copy(alpha = 0.16f)
                        }
                    )
                } else {
                    FilterChipDefaults.filterChipBorder(enabled = true, selected = isSelected)
                },
                onClick = {
                    onValueUpdate(value)
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                },
                modifier = Modifier
                    .animateItem(
                        fadeInSpec = tween,
                        placementSpec = placementTween,
                        fadeOutSpec = tween
                    )
                    .glassLiftSquash(
                        interactionSource = interactionSource,
                        selected = isSelected,
                        enabled = LocalLiquidGlassEnabled.current,
                        liftScale = 1.055f,
                        pressScale = 0.925f,
                        squashStrength = 0.06f,
                    ),
                trailingIcon = {
                    if (isLoading(value)) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            )

            Spacer(Modifier.width(8.dp))
        }
    }
}