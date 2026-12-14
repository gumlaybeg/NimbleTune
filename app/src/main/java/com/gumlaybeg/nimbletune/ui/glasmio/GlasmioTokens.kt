package com.gumlaybeg.nimbletune.ui.glasmio

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
fun supportsGlasmioBlur(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
fun supportsGlasmioRefraction(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.TIRAMISU

enum class GlassEmphasis {
    Regular,
    Prominent,
}

enum class GlassSurfaceStyle {
    Tinted,
    Clear,
}

@Immutable
data class GlassAppearance(
    val liquidGlassEnabled: Boolean = true,
    val reduceTransparency: Boolean = false,
    val reduceMotion: Boolean = false,
    val performanceMode: Boolean = false,
    val glassDiffusion: Float = 0.5f,
) {
    val usesRefraction: Boolean
        get() = liquidGlassEnabled && !reduceTransparency && !performanceMode && supportsGlasmioRefraction()

    val usesBackdrop: Boolean
        get() = liquidGlassEnabled && !reduceTransparency && supportsGlasmioBlur()
}

@Immutable
data class GlassColors(
    val isDark: Boolean,
    val accent: Color,
    val content: Color,
    val secondaryContent: Color,
    val container: Color,
    val prominentContainer: Color,
    val subtleStroke: Color,
    val groupedBackground: Color,
    val elevatedBackground: Color,
    val separator: Color,
    val tertiaryContent: Color,
    val destructive: Color,
) {
    val segmentedControlBackground: Color
        get() = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0x1F767680)

    val systemGray4: Color
        get() = if (isDark) Color(0xFF3A3A3C) else Color(0xFFD1D1D6)

    val systemGray5: Color
        get() = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)

    val switchOnTrack: Color
        get() = if (isDark) Color(0xFF30D158) else Color(0xFF34C759)

    val switchOffTrack: Color
        get() = if (isDark) Color(0xFF59595E) else Color(0xFFC5C5C7)

    companion object {
        fun fromMaterial(colorScheme: ColorScheme, isDark: Boolean): GlassColors = GlassColors(
            isDark = isDark,
            accent = colorScheme.primary,
            content = colorScheme.onSurface,
            secondaryContent = colorScheme.onSurfaceVariant,
            container = if (isDark) {
                Color(0xFF1C1C1E).copy(alpha = 0.62f)
            } else {
                Color(0xFFF8F8FA).copy(alpha = 0.72f)
            },
            prominentContainer = colorScheme.primary.copy(alpha = if (isDark) 0.84f else 0.90f),
            subtleStroke = if (isDark) {
                Color.White.copy(alpha = 0.17f)
            } else {
                Color.White.copy(alpha = 0.72f)
            },
            groupedBackground = if (isDark) colorScheme.background else colorScheme.surfaceContainerLow,
            elevatedBackground = if (isDark) colorScheme.surfaceContainer else colorScheme.surfaceContainerLowest,
            separator = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.55f),
            tertiaryContent = colorScheme.onSurfaceVariant.copy(alpha = 0.50f),
            destructive = colorScheme.error,
        )
    }
}

@Immutable
data class GlassDimensions(
    val compactCornerRadius: Dp = 16.dp,
    val regularCornerRadius: Dp = 26.dp,
    val sheetCornerRadius: Dp = 34.dp,
    val controlHeight: Dp = 48.dp,
    val iconButtonSize: Dp = 44.dp,
    val bottomBarHeight: Dp = 64.dp,
)

@Immutable
data class GlasmioShapes(
    val extraSmall: CornerBasedShape = RoundedCornerShape(8.dp),
    val small: CornerBasedShape = RoundedCornerShape(16.dp),
    val medium: CornerBasedShape = RoundedCornerShape(26.dp),
    val large: CornerBasedShape = RoundedCornerShape(34.dp),
    val capsule: CornerBasedShape = CircleShape,
)

object GlasmioSprings {
    val Default = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)
    val PressHighlight = spring<Float>(dampingRatio = 0.5f, stiffness = 300f, visibilityThreshold = 0.001f)
    val GlowIn = spring<Float>(dampingRatio = 1f, stiffness = 3947.8418f, visibilityThreshold = 0.001f)
    val GlowOut = spring<Float>(dampingRatio = 1f, stiffness = 157.91367f, visibilityThreshold = 0.001f)
    val LiftSwitch = spring<Float>(dampingRatio = 0.625f, stiffness = 541.54f, visibilityThreshold = 0.001f)
    val UnliftSwitch = spring<Float>(dampingRatio = 0.7f, stiffness = 157.91f, visibilityThreshold = 0.001f)
    val LiftTab = spring<Float>(dampingRatio = 1f, stiffness = 631.65f, visibilityThreshold = 0.001f)
    val SheetReveal = spring<Float>(dampingRatio = 0.88f, stiffness = 380f, visibilityThreshold = 0.001f)
    val SheetDismiss = spring<Float>(dampingRatio = 1f, stiffness = 460f, visibilityThreshold = 0.001f)
    val DampedValue = spring<Float>(dampingRatio = 1f, stiffness = 1000f)
    val DampedVelocity = spring<Float>(dampingRatio = 1f, stiffness = 200f)
}

val LocalGlassColors = staticCompositionLocalOf<GlassColors?> { null }
val LocalGlassAppearance = staticCompositionLocalOf { GlassAppearance() }
val LocalGlassDimensions = staticCompositionLocalOf { GlassDimensions() }
val LocalGlasmioShapes = staticCompositionLocalOf { GlasmioShapes() }

object GlasmioTheme {
    val colors: GlassColors
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassColors.current ?: GlassColors.fromMaterial(
            colorScheme = MaterialTheme.colorScheme,
            isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
        )

    val appearance: GlassAppearance
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassAppearance.current

    val dimensions: GlassDimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassDimensions.current

    val shapes: GlasmioShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalGlasmioShapes.current
}

@Composable
fun ProvideGlasmioEnvironment(
    liquidGlassEnabled: Boolean,
    reduceTransparency: Boolean,
    reduceMotion: Boolean,
    performanceMode: Boolean,
    isDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val colors = GlassColors.fromMaterial(colorScheme, isDark)
    val appearance = GlassAppearance(
        liquidGlassEnabled = liquidGlassEnabled,
        reduceTransparency = reduceTransparency,
        reduceMotion = reduceMotion,
        performanceMode = performanceMode,
    )
    CompositionLocalProvider(
        LocalGlassColors provides colors,
        LocalGlassAppearance provides appearance,
        content = content,
    )
}
