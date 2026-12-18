package com.gumlaybeg.nimbletune.ui.fresnel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gumlaybeg.nimbletune.ui.component.glassLiftSquash
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.isGlassSupported
import com.kyant.backdrop.Backdrop

/** Text-button sizes from Apple's Liquid Glass button component. */
enum class FresnelButtonSize { Small, Medium, Large }

object FresnelButtonDefaults {
    val SmallHeight = 28.dp
    val MediumHeight = 34.dp
    val LargeHeight = 50.dp

    fun height(size: FresnelButtonSize?, dimensions: GlassDimensions): Dp = when (size) {
        FresnelButtonSize.Small -> SmallHeight
        FresnelButtonSize.Medium -> MediumHeight
        FresnelButtonSize.Large -> LargeHeight
        null -> dimensions.controlHeight
    }
}

private fun GlassColors.disabledButtonColors(): GlassColors = copy(
    content = if (isDark) Color(0xFF636366) else Color(0xFFAEAEB2),
)

/** Crisp pill button without double-stacked translucent gradient layers. */
@Composable
fun FresnelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    style: FresnelGlassSurfaceStyle = LocalGlassSurfaceStyle.current,
    navigationSurfaceColor: Color? = null,
    enabled: Boolean = true,
    emphasis: FresnelEmphasis = FresnelEmphasis.Regular,
    navigationSurfaceAlphaMultiplier: Float = 1.25f,
    sampleBackdrop: Boolean = true,
    detailAction: Boolean = false,
    size: FresnelButtonSize? = null,
    destructive: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = LocalGlassColors.current
    val buttonColors = when {
        !enabled -> colors.disabledButtonColors()
        destructive -> colors.copy(
            content = colors.destructive,
            prominentContainer = colors.destructive,
        )
        else -> colors
    }
    val height = FresnelButtonDefaults.height(size, LocalGlassDimensions.current)
    val horizontalPadding = when (size) {
        FresnelButtonSize.Small -> 12.dp
        FresnelButtonSize.Medium -> 14.dp
        FresnelButtonSize.Large -> 20.dp
        null -> 16.dp
    }
    val explicitTextStyle = size?.let {
        MaterialTheme.typography.labelLarge.copy(
            fontSize = if (it == FresnelButtonSize.Small) 15.sp else 17.sp,
            lineHeight = 18.sp,
            letterSpacing = FresnelTheme.letterSpacing(0.sp),
            fontWeight = FontWeight(590),
        )
    }

    val containerColor = when {
        emphasis == FresnelEmphasis.Prominent && !enabled ->
            (if (destructive) colors.destructive else colors.accent).copy(alpha = 0.38f)
        emphasis == FresnelEmphasis.Prominent && destructive -> colors.destructive
        emphasis == FresnelEmphasis.Prominent -> colors.accent
        navigationSurfaceColor != null -> navigationSurfaceColor
        style == FresnelGlassSurfaceStyle.Clear -> Color.Transparent
        style == FresnelGlassSurfaceStyle.Navigation -> colors.container
        else -> colors.systemGray5
    }
    val resolvedContentColor = when {
        !enabled -> colors.disabledButtonColors().content
        emphasis == FresnelEmphasis.Prominent ->
            if (containerColor.luminance() > 0.65f) Color.Black else Color.White
        destructive -> colors.destructive
        else -> colors.content
    }
    val needsHairline = emphasis == FresnelEmphasis.Regular &&
        navigationSurfaceColor == null &&
        style == FresnelGlassSurfaceStyle.Default
    val shape = Capsule()
    val interactionSource = remember { MutableInteractionSource() }

    CompositionLocalProvider(
        LocalGlassColors provides buttonColors,
        LocalContentColor provides resolvedContentColor,
    ) {
        Box(
            modifier = modifier
                .height(height)
                .glassLiftSquash(
                    interactionSource = interactionSource,
                    enabled = enabled,
                    liftScale = 1.025f,
                    pressScale = 0.96f,
                    squashStrength = 0.032f,
                )
                .clip(shape)
                .then(
                    if (containerColor != Color.Transparent) {
                        Modifier.background(containerColor, shape)
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (needsHairline) {
                        Modifier.border(0.5.dp, colors.separator.copy(alpha = 0.5f), shape)
                    } else {
                        Modifier
                    }
                )
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
                    if (explicitTextStyle != null) ProvideTextStyle(explicitTextStyle) { content() }
                    else content()
                }
            }
        }
    }
}

@Composable
fun FresnelIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    style: FresnelGlassSurfaceStyle = LocalGlassSurfaceStyle.current,
    navigationSurfaceColor: Color? = null,
    navigationSurfaceAlphaMultiplier: Float = 1.25f,
    enabled: Boolean = true,
    emphasis: FresnelEmphasis = FresnelEmphasis.Regular,
    sampleBackdrop: Boolean = true,
    morphProgress: androidx.compose.runtime.State<Float>? = null,
    morphCaptureWidth: Dp? = null,
    nativeNavigationFlex: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    detailAction: Boolean = false,
    size: Dp? = null,
    surfaceTint: Color? = null,
    contentColor: Color = Color.Unspecified,
    content: @Composable () -> Unit,
) {
    val dimensions = LocalGlassDimensions.current
    val buttonSize = size ?: dimensions.iconButtonSize
    val shape = CircleShape
    val colors = LocalGlassColors.current
    val appearance = LocalGlassAppearance.current
    val useGlass = appearance.liquidGlassEnabled && !appearance.reduceTransparency && isGlassSupported()
    val interactionSource = remember { MutableInteractionSource() }

    val resolvedTint = surfaceTint ?: if (emphasis == FresnelEmphasis.Prominent) colors.accent else null
    val resolvedBg = when {
        resolvedTint != null -> resolvedTint
        navigationSurfaceColor != null -> navigationSurfaceColor
        style == FresnelGlassSurfaceStyle.Clear -> Color.Transparent
        useGlass -> null
        else -> colors.elevatedBackground
    }

    val surfaceModifier = modifier
        .size(buttonSize)
        .glassLiftSquash(
            interactionSource = interactionSource,
            enabled = enabled,
            liftScale = 1.045f,
            pressScale = 0.94f,
            squashStrength = 0.045f,
        )
        .clip(shape)
        .then(
            when {
                resolvedBg == Color.Transparent -> Modifier
                resolvedBg != null && resolvedBg.alpha >= 0.85f -> Modifier.background(resolvedBg, shape)
                resolvedBg != null && !useGlass -> Modifier.background(resolvedBg, shape)
                useGlass -> Modifier.interactiveGlassSurface(
                    shape = shape,
                    surfaceTint = resolvedBg,
                    fallbackColor = colors.elevatedBackground,
                    backdropOverride = backdrop.takeUnless { it === emptyBackdrop() },
                )
                else -> Modifier
                    .background(colors.elevatedBackground, shape)
                    .border(0.5.dp, colors.separator.copy(alpha = 0.55f), shape)
            }
        )
        .then(
            if (onLongClick != null) {
                Modifier.combinedClickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
            } else {
                Modifier.clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                )
            }
        )

    Box(
        modifier = surfaceModifier,
        contentAlignment = Alignment.Center,
    ) {
        val tint = when {
            contentColor != Color.Unspecified -> contentColor
            !enabled -> colors.disabledButtonColors().content
            emphasis == FresnelEmphasis.Prominent -> Color.White
            else -> colors.content
        }
        CompositionLocalProvider(LocalContentColor provides tint) {
            content()
        }
    }
}

@Composable
fun FresnelChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = LocalGlassColors.current
    val shape = ContinuousRoundedRectangle(16.dp)
    val backgroundColor = if (selected) colors.accent else colors.elevatedBackground
    val contentColor = if (selected) {
        if (backgroundColor.luminance() > 0.65f) Color.Black else Color.White
    } else {
        colors.content
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .height(34.dp)
            .glassLiftSquash(
                interactionSource = interactionSource,
                selected = selected,
                enabled = enabled,
                liftScale = 1.03f,
                pressScale = 0.955f,
                squashStrength = 0.035f,
            )
            .clip(shape)
            .background(backgroundColor, shape)
            .then(
                if (!selected) {
                    Modifier.border(0.5.dp, colors.separator.copy(alpha = 0.55f), shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = enabled,
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                icon?.invoke()
                Text(
                    text = label,
                    style = IosTypography.subheadline,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = contentColor,
                )
                trailingContent?.invoke()
            }
        }
    }
}

@Composable
fun FresnelFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    contentDescription: String? = null,
    emphasis: FresnelEmphasis = FresnelEmphasis.Prominent,
    prominent: Boolean = (emphasis == FresnelEmphasis.Prominent),
    content: (@Composable () -> Unit)? = null,
) {
    val colors = LocalGlassColors.current
    val shape = CircleShape
    val fill = if (prominent) colors.accent else colors.elevatedBackground
    val contentColor = if (prominent) {
        if (fill.luminance() > 0.65f) Color.Black else Color.White
    } else {
        colors.content
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(56.dp)
            .glassLiftSquash(
                interactionSource = interactionSource,
                liftScale = 1.045f,
                pressScale = 0.94f,
                squashStrength = 0.045f,
            )
            .shadow(elevation = 6.dp, shape = shape)
            .clip(shape)
            .background(fill, shape)
            .then(
                if (!prominent) {
                    Modifier.border(0.5.dp, colors.separator.copy(alpha = 0.55f), shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            if (content != null) {
                content()
            } else if (iconRes != null) {
                androidx.compose.material3.Icon(
                    painter = painterResource(iconRes),
                    contentDescription = contentDescription,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

