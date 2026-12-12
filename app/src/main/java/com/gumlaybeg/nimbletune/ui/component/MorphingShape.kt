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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Creates a shape that morphs its corner radius when a button is pressed or held.
 */
@Composable
fun rememberMorphingShape(
    interactionSource: InteractionSource,
    defaultCorner: Dp = 24.dp,
    pressedCorner: Dp = 8.dp,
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

/**
 * Creates a shape that morphs its corner percentage (e.g. from 50% circle to 20% squircle)
 * when a button is held down.
 */
@Composable
fun rememberMorphingPercentageShape(
    interactionSource: InteractionSource,
    defaultPercent: Int = 50,
    pressedPercent: Int = 22,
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

/**
 * Modifier that applies an expressive shape morph on press/hold to any clickable or icon button.
 */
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

/**
 * Material 3 Button with expressive corner shape morphing on hold.
 */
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
    pressedCorner: Dp = 10.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val shape = rememberMorphingShape(
        interactionSource = interactionSource,
        defaultCorner = defaultCorner,
        pressedCorner = pressedCorner
    )
    Button(
        onClick = onClick,
        modifier = modifier
            .glassLiftSquash(interactionSource = interactionSource, enabled = enabled && LocalLiquidGlassEnabled.current)
            .liquidGlassRim(shape),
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

/**
 * Material 3 TextButton with expressive corner shape morphing on hold.
 */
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
    pressedCorner: Dp = 8.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val shape = rememberMorphingShape(
        interactionSource = interactionSource,
        defaultCorner = defaultCorner,
        pressedCorner = pressedCorner
    )
    TextButton(
        onClick = onClick,
        modifier = modifier.glassLiftSquash(
            interactionSource = interactionSource,
            enabled = enabled && LocalLiquidGlassEnabled.current,
            liftScale = 1.03f,
            pressScale = 0.94f,
            squashStrength = 0.045f,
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

/**
 * Material 3 OutlinedButton with expressive corner shape morphing on hold.
 */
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
    pressedCorner: Dp = 10.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val shape = rememberMorphingShape(
        interactionSource = interactionSource,
        defaultCorner = defaultCorner,
        pressedCorner = pressedCorner
    )
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .glassLiftSquash(interactionSource = interactionSource, enabled = enabled && LocalLiquidGlassEnabled.current)
            .liquidGlassRim(shape),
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

/**
 * Drop-in replacement for Material 3 Button that automatically morphs shape on hold/press.
 */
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
    val morphingShape = shape ?: rememberMorphingShape(
        interactionSource = interactionSource,
        defaultCorner = 24.dp,
        pressedCorner = 10.dp
    )
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier
            .glassLiftSquash(interactionSource = interactionSource, enabled = enabled && LocalLiquidGlassEnabled.current)
            .then(if (morphingShape is CornerBasedShape) Modifier.liquidGlassRim(morphingShape) else Modifier),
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

/**
 * Drop-in replacement for Material 3 TextButton that automatically morphs shape on hold/press.
 */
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
    val morphingShape = shape ?: rememberMorphingShape(
        interactionSource = interactionSource,
        defaultCorner = 20.dp,
        pressedCorner = 8.dp
    )
    androidx.compose.material3.TextButton(
        onClick = onClick,
        modifier = modifier.glassLiftSquash(
            interactionSource = interactionSource,
            enabled = enabled && LocalLiquidGlassEnabled.current,
            liftScale = 1.03f,
            pressScale = 0.94f,
            squashStrength = 0.045f,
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

/**
 * Drop-in replacement for Material 3 OutlinedButton that automatically morphs shape on hold/press.
 */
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
    val morphingShape = shape ?: rememberMorphingShape(
        interactionSource = interactionSource,
        defaultCorner = 24.dp,
        pressedCorner = 10.dp
    )
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .glassLiftSquash(interactionSource = interactionSource, enabled = enabled && LocalLiquidGlassEnabled.current)
            .then(if (morphingShape is CornerBasedShape) Modifier.liquidGlassRim(morphingShape) else Modifier),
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

/**
 * Drop-in replacement for Material 3 FilledTonalButton that automatically morphs shape on hold/press.
 */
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
    val morphingShape = shape ?: rememberMorphingShape(
        interactionSource = interactionSource,
        defaultCorner = 24.dp,
        pressedCorner = 10.dp
    )
    androidx.compose.material3.FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .glassLiftSquash(interactionSource = interactionSource, enabled = enabled && LocalLiquidGlassEnabled.current)
            .then(if (morphingShape is CornerBasedShape) Modifier.liquidGlassRim(morphingShape) else Modifier),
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
