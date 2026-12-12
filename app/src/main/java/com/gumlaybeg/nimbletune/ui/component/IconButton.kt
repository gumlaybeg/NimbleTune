@file:Suppress("INVISIBLE_MEMBER")

package com.gumlaybeg.nimbletune.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.Indication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

// IconButtonTokens.StateLayerSize
val stateLayerSize = 40.0.dp

@Composable
fun ResizableIconButton(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    indication: Indication? = null,
    onClick: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 8.dp else 20.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "resizableIconMorph"
    )
    val shape = RoundedCornerShape(cornerRadius)

    val useGlass = LocalLiquidGlassEnabled.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .glassLiftSquash(
                interactionSource = interactionSource,
                enabled = enabled && useGlass,
                liftScale = 1.07f,
                pressScale = 0.88f,
                squashStrength = 0.065f,
            )
            .clip(shape)
            .background(
                color = if (isPressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f) else Color.Transparent,
                shape = shape
            )
            .then(if (isPressed) Modifier.liquidGlassRim(shape) else Modifier)
            .clickable(
                indication = indication ?: ripple(bounded = false),
                interactionSource = interactionSource,
                enabled = enabled,
                onClick = onClick
            )
            .alpha(if (enabled) 1f else 0.5f)
            .then(modifier)
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(color),
        )
    }
}

@Composable
fun ResizableIconButton(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    indication: Indication? = null,
    onClick: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 8.dp else 20.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "resizableIconMorphVector"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val useGlass = LocalLiquidGlassEnabled.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .glassLiftSquash(
                interactionSource = interactionSource,
                enabled = enabled && useGlass,
                liftScale = 1.07f,
                pressScale = 0.88f,
                squashStrength = 0.065f,
            )
            .clip(shape)
            .background(
                color = if (isPressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f) else Color.Transparent,
                shape = shape
            )
            .then(if (isPressed) Modifier.liquidGlassRim(shape) else Modifier)
            .clickable(
                indication = indication ?: ripple(bounded = false),
                interactionSource = interactionSource,
                enabled = enabled,
                onClick = onClick
            )
            .alpha(if (enabled) 1f else 0.5f)
            .then(modifier)
    ) {
        Image(
            imageVector = icon,
            contentDescription = null,
            colorFilter = ColorFilter.tint(color),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IconButton(
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 10.dp else 20.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "iconButtonShapeMorph"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val useGlass = LocalLiquidGlassEnabled.current

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(stateLayerSize)
            .glassLiftSquash(
                interactionSource = interactionSource,
                enabled = enabled && useGlass,
                liftScale = 1.07f,
                pressScale = 0.88f,
                squashStrength = 0.065f,
            )
            .clip(shape)
            .background(
                color = when {
                    !enabled -> colors.disabledContainerColor
                    isPressed && colors.containerColor == Color.Transparent -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                    else -> colors.containerColor
                },
                shape = shape
            )
            .then(if (isPressed || colors.containerColor != Color.Transparent) Modifier.liquidGlassRim(shape) else Modifier)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(
                    bounded = false,
                    radius = stateLayerSize / 2
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        val contentColor = if (enabled) colors.contentColor else colors.disabledContentColor
        CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
    }
}
