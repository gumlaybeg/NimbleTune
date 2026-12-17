package com.gumlaybeg.nimbletune.ui.fresnel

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    content = if (isDark) Color(0xFF404040) else Color(0xFFBFBFBF),
)

/** Liquid Glass text button, with caller-owned interaction state. */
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
        FresnelButtonSize.Small -> 10.dp
        FresnelButtonSize.Medium -> 12.dp
        FresnelButtonSize.Large -> 20.dp
        null -> 16.dp
    }
    val explicitTextStyle = size?.let {
        MaterialTheme.typography.labelLarge.copy(
            fontSize = if (it == FresnelButtonSize.Small) 15.sp else 17.sp,
            lineHeight = 18.sp,
            letterSpacing = FresnelTheme.letterSpacing(0.sp),
            fontWeight = FontWeight(510),
        )
    }
    val resolvedContentColor = when {
        !enabled -> colors.disabledButtonColors().content
        destructive && emphasis == FresnelEmphasis.Prominent -> if (colors.destructive.luminance() > 0.65f) Color.Black else Color.White
        emphasis == FresnelEmphasis.Prominent -> if (colors.prominentContainer.luminance() > 0.65f) Color.Black else Color.White
        destructive -> colors.destructive
        else -> colors.content
    }

    CompositionLocalProvider(
        LocalGlassColors provides buttonColors,
        LocalContentColor provides resolvedContentColor,
    ) {
        GlassSurface(
            modifier = modifier
                .height(height)
                .clip(Capsule())
                .fresnelInteractiveSurface(
                    shape = Capsule(),
                    enabled = enabled,
                    surfaceTint = if (emphasis == FresnelEmphasis.Prominent) {
                        if (destructive) colors.destructive else colors.prominentContainer
                    } else null,
                )
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                ),
            backdrop = backdrop,
            style = style,
            shape = Capsule(),
            material = if (emphasis == FresnelEmphasis.Prominent) NavigationGlassMaterial.Prominent else NavigationGlassMaterial.Regular,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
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
    val resolvedTint = surfaceTint ?: if (emphasis == FresnelEmphasis.Prominent) colors.prominentContainer else null

    val surfaceModifier = modifier
        .size(buttonSize)
        .clip(shape)
        .fresnelInteractiveSurface(
            shape = shape,
            enabled = enabled,
            surfaceTint = resolvedTint,
        )
        .then(
            if (onLongClick != null) {
                Modifier.combinedClickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
            } else {
                Modifier.clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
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
    val contentColor = if (selected) Color.White else colors.content

    Box(
        modifier = modifier
            .height(34.dp)
            .clip(shape)
            .fresnelInteractiveSurface(
                shape = shape,
                selected = selected,
                enabled = enabled,
                surfaceTint = if (selected) colors.prominentContainer else null,
            )
            .clickable(
                enabled = enabled,
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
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
    icon: ImageVector? = null,
    contentDescription: String? = null,
    emphasis: FresnelEmphasis = FresnelEmphasis.Prominent,
    prominent: Boolean = (emphasis == FresnelEmphasis.Prominent),
    content: (@Composable () -> Unit)? = null,
) {
    val colors = LocalGlassColors.current
    val shape = CircleShape
    val tint = if (prominent) colors.prominentContainer else colors.container
    val contentColor = if (prominent) Color.White else colors.content

    Box(
        modifier = modifier
            .size(56.dp)
            .clip(shape)
            .fresnelInteractiveSurface(
                shape = shape,
                surfaceTint = tint,
            )
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            if (content != null) {
                content()
            } else if (icon != null) {
                androidx.compose.material3.Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
