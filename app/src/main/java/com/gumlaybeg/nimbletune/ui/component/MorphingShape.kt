package com.gumlaybeg.nimbletune.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gumlaybeg.nimbletune.ui.glasmio.glasmioInteractiveSurface

@Composable
fun rememberMorphingShape(
    interactionSource: InteractionSource,
    defaultCorner: Dp = 24.dp,
    pressedCorner: Dp = 10.dp,
): CornerBasedShape {
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) pressedCorner else defaultCorner,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "morphingCornerRadius"
    )
    return RoundedCornerShape(cornerRadius)
}

@Composable
fun rememberMorphingPercentageShape(
    interactionSource: InteractionSource,
    defaultPercent: Int = 50,
    pressedPercent: Int = 24,
): CornerBasedShape {
    val isPressed by interactionSource.collectIsPressedAsState()
    val percent by animateIntAsState(
        targetValue = if (isPressed) pressedPercent else defaultPercent,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "morphingCornerPercent"
    )
    return RoundedCornerShape(percent)
}

@Composable
fun Modifier.pressMorphShape(
    interactionSource: MutableInteractionSource,
    defaultPercent: Int = 50,
    pressedPercent: Int = 24,
    highlightOnPress: Boolean = true,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val percent by animateIntAsState(
        targetValue = if (isPressed) pressedPercent else defaultPercent,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pressMorphPercent"
    )
    val shape = RoundedCornerShape(percent)
    return this
        .clip(shape)
        .then(
            if (highlightOnPress && isPressed) {
                Modifier.background(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    shape = shape
                )
            } else Modifier
        )
}

@Composable
fun MorphingButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    defaultCorner: Dp = 24.dp,
    pressedCorner: Dp = 12.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val shape = rememberMorphingShape(interactionSource, defaultCorner, pressedCorner)
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier.glasmioInteractiveSurface(
            shape = shape,
            interactionSource = interactionSource,
            enabled = enabled,
            surfaceTint = if (enabled) colors.containerColor else colors.disabledContainerColor,
            fallbackColor = colors.containerColor,
            liftScale = 1.042f,
            pressScale = 0.945f,
            squashStrength = 0.05f,
            drawBorder = false,
        ),
        enabled = enabled,
        shape = shape,
        colors = colors.copy(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent),
        elevation = null,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun MorphingTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    defaultCorner: Dp = 20.dp,
    pressedCorner: Dp = 10.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val shape = rememberMorphingShape(interactionSource, defaultCorner, pressedCorner)
    androidx.compose.material3.TextButton(
        onClick = onClick,
        modifier = modifier.glasmioInteractiveSurface(
            shape = shape,
            interactionSource = interactionSource,
            enabled = enabled,
            surfaceTint = Color.Transparent,
            fallbackColor = Color.Transparent,
            liftScale = 1.035f,
            pressScale = 0.945f,
            squashStrength = 0.045f,
            drawBorder = false,
        ),
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun MorphingOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    defaultCorner: Dp = 24.dp,
    pressedCorner: Dp = 12.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val shape = rememberMorphingShape(interactionSource, defaultCorner, pressedCorner)
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = modifier.glasmioInteractiveSurface(
            shape = shape,
            interactionSource = interactionSource,
            enabled = enabled,
            surfaceTint = null,
            fallbackColor = Color.Transparent,
            liftScale = 1.042f,
            pressScale = 0.945f,
            squashStrength = 0.05f,
            drawBorder = true,
        ),
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val morphingShape = (shape as? CornerBasedShape) ?: rememberMorphingShape(
        interactionSource = interactionSource,
        defaultCorner = 24.dp,
        pressedCorner = 12.dp
    )
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier.glasmioInteractiveSurface(
            shape = morphingShape,
            interactionSource = interactionSource,
            enabled = enabled,
            surfaceTint = if (enabled) colors.containerColor else colors.disabledContainerColor,
            fallbackColor = colors.containerColor,
            liftScale = 1.042f,
            pressScale = 0.945f,
            squashStrength = 0.05f,
            drawBorder = false,
        ),
        enabled = enabled,
        shape = morphingShape,
        colors = colors.copy(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent),
        elevation = null,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val morphingShape = (shape as? CornerBasedShape) ?: rememberMorphingShape(
        interactionSource = interactionSource,
        defaultCorner = 20.dp,
        pressedCorner = 10.dp
    )
    androidx.compose.material3.TextButton(
        onClick = onClick,
        modifier = modifier.glasmioInteractiveSurface(
            shape = morphingShape,
            interactionSource = interactionSource,
            enabled = enabled,
            surfaceTint = Color.Transparent,
            fallbackColor = Color.Transparent,
            liftScale = 1.035f,
            pressScale = 0.945f,
            squashStrength = 0.045f,
            drawBorder = false,
        ),
        enabled = enabled,
        shape = morphingShape,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val morphingShape = (shape as? CornerBasedShape) ?: rememberMorphingShape(
        interactionSource = interactionSource,
        defaultCorner = 24.dp,
        pressedCorner = 12.dp
    )
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = modifier.glasmioInteractiveSurface(
            shape = morphingShape,
            interactionSource = interactionSource,
            enabled = enabled,
            surfaceTint = null,
            fallbackColor = Color.Transparent,
            liftScale = 1.042f,
            pressScale = 0.945f,
            squashStrength = 0.05f,
            drawBorder = true,
        ),
        enabled = enabled,
        shape = morphingShape,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val morphingShape = (shape as? CornerBasedShape) ?: rememberMorphingShape(
        interactionSource = interactionSource,
        defaultCorner = 24.dp,
        pressedCorner = 12.dp
    )
    androidx.compose.material3.FilledTonalButton(
        onClick = onClick,
        modifier = modifier.glasmioInteractiveSurface(
            shape = morphingShape,
            interactionSource = interactionSource,
            enabled = enabled,
            surfaceTint = null,
            fallbackColor = colors.containerColor,
            liftScale = 1.042f,
            pressScale = 0.945f,
            squashStrength = 0.05f,
            drawBorder = true,
        ),
        enabled = enabled,
        shape = morphingShape,
        colors = colors.copy(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent),
        elevation = null,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}
