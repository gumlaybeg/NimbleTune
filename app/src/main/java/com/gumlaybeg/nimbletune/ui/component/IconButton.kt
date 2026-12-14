@file:Suppress("INVISIBLE_MEMBER")

package com.gumlaybeg.nimbletune.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.Indication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.gumlaybeg.nimbletune.ui.glasmio.glasmioInteractiveSurface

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
        targetValue = if (isPressed) 10.dp else 20.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "resizableIconMorph"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .glasmioInteractiveSurface(
                shape = shape,
                interactionSource = interactionSource,
                enabled = enabled,
                surfaceTint = if (isPressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f) else Color.Transparent,
                fallbackColor = Color.Transparent,
                liftScale = 1.07f,
                pressScale = 0.90f,
                squashStrength = 0.06f,
                drawBorder = isPressed,
            )
            .clickable(
                indication = indication ?: ripple(bounded = false),
                interactionSource = interactionSource,
                enabled = enabled,
                onClick = onClick
            )
            .alpha(if (enabled) 1f else 0.45f)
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
        targetValue = if (isPressed) 10.dp else 20.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "resizableIconMorphVector"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .glasmioInteractiveSurface(
                shape = shape,
                interactionSource = interactionSource,
                enabled = enabled,
                surfaceTint = if (isPressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f) else Color.Transparent,
                fallbackColor = Color.Transparent,
                liftScale = 1.07f,
                pressScale = 0.90f,
                squashStrength = 0.06f,
                drawBorder = isPressed,
            )
            .clickable(
                indication = indication ?: ripple(bounded = false),
                interactionSource = interactionSource,
                enabled = enabled,
                onClick = onClick
            )
            .alpha(if (enabled) 1f else 0.45f)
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
    val hasContainer = colors.containerColor != Color.Transparent

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(stateLayerSize)
            .glasmioInteractiveSurface(
                shape = shape,
                interactionSource = interactionSource,
                enabled = enabled,
                surfaceTint = when {
                    !enabled -> colors.disabledContainerColor
                    hasContainer -> colors.containerColor
                    isPressed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                    else -> Color.Transparent
                },
                fallbackColor = if (hasContainer) colors.containerColor else Color.Transparent,
                liftScale = 1.07f,
                pressScale = 0.90f,
                squashStrength = 0.06f,
                drawBorder = hasContainer || isPressed,
            )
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
