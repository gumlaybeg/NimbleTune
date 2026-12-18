package com.gumlaybeg.nimbletune.ui.theme

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.palette.graphics.Palette
import com.google.material.color.dynamiccolor.DynamicScheme
import com.google.material.color.hct.Hct
import com.google.material.color.scheme.SchemeContent
import com.google.material.color.scheme.SchemeExpressive
import com.google.material.color.scheme.SchemeFidelity
import com.google.material.color.scheme.SchemeFruitSalad
import com.google.material.color.scheme.SchemeMonochrome
import com.google.material.color.scheme.SchemeNeutral
import com.google.material.color.scheme.SchemeRainbow
import com.google.material.color.scheme.SchemeTonalSpot
import com.google.material.color.scheme.SchemeVibrant
import com.google.material.color.score.Score
import com.gumlaybeg.nimbletune.constants.AppTextSize
import com.gumlaybeg.nimbletune.constants.CustomThemeStyle

val DefaultThemeColor = Color(0xFFED5564)

data class CustomThemeConfig(
    val seedColor: Color = DefaultThemeColor,
    val style: CustomThemeStyle = CustomThemeStyle.TONAL_SPOT,
    val contrastLevel: Double = 0.0,
    val useSystemDynamic: Boolean = false,
    val primaryOverride: Color? = null,
    val secondaryOverride: Color? = null,
    val tertiaryOverride: Color? = null,
    val backgroundOverride: Color? = null,
    val surfaceOverride: Color? = null,
)

private fun buildDynamicScheme(
    seedColor: Color,
    style: CustomThemeStyle,
    darkTheme: Boolean,
    contrastLevel: Double,
): DynamicScheme {
    val hct = Hct.fromInt(seedColor.toArgb())
    val contrast = contrastLevel.coerceIn(-1.0, 1.0)
    return when (style) {
        CustomThemeStyle.TONAL_SPOT -> SchemeTonalSpot(hct, darkTheme, contrast)
        CustomThemeStyle.VIBRANT -> SchemeVibrant(hct, darkTheme, contrast)
        CustomThemeStyle.EXPRESSIVE -> SchemeExpressive(hct, darkTheme, contrast)
        CustomThemeStyle.FIDELITY -> SchemeFidelity(hct, darkTheme, contrast)
        CustomThemeStyle.CONTENT -> SchemeContent(hct, darkTheme, contrast)
        CustomThemeStyle.RAINBOW -> SchemeRainbow(hct, darkTheme, contrast)
        CustomThemeStyle.FRUIT_SALAD -> SchemeFruitSalad(hct, darkTheme, contrast)
        CustomThemeStyle.NEUTRAL -> SchemeNeutral(hct, darkTheme, contrast)
        CustomThemeStyle.MONOCHROME -> SchemeMonochrome(hct, darkTheme, contrast)
    }
}

private fun Color.contrastingForeground(): Color =
    if (luminance() > 0.45f) Color(0xFF141414) else Color(0xFFFAFAFA)

private fun Color.blendWith(other: Color, ratio: Float): Color {
    val t = ratio.coerceIn(0f, 1f)
    return Color(
        red = red * (1f - t) + other.red * t,
        green = green * (1f - t) + other.green * t,
        blue = blue * (1f - t) + other.blue * t,
        alpha = 1f,
    )
}

@Composable
fun NimbleTuneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    useSystemFont: Boolean = false,
    appTextSize: AppTextSize = AppTextSize.FOLLOW_SYSTEM,
    themeColor: Color = DefaultThemeColor,
    customThemeConfig: CustomThemeConfig? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseDensity = LocalDensity.current
    val effectiveDensity = remember(baseDensity, appTextSize) {
        val overrideScale = appTextSize.fontScale
        if (overrideScale == null) baseDensity
        else Density(density = baseDensity.density, fontScale = overrideScale)
    }
    val typography = remember(useSystemFont) { nimbleTuneTypography(useSystemFont) }
    val colorScheme = remember(darkTheme, pureBlack, themeColor, customThemeConfig) {
        if (customThemeConfig != null) {
            val baseScheme = if (customThemeConfig.useSystemDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                buildDynamicScheme(
                    seedColor = customThemeConfig.seedColor,
                    style = customThemeConfig.style,
                    darkTheme = darkTheme,
                    contrastLevel = customThemeConfig.contrastLevel,
                ).toColorScheme()
            }

            var customized = baseScheme
            customThemeConfig.primaryOverride?.let { p ->
                val container = if (darkTheme) p.blendWith(Color.Black, 0.55f) else p.blendWith(Color.White, 0.72f)
                customized = customized.copy(
                    primary = p,
                    onPrimary = p.contrastingForeground(),
                    primaryContainer = container,
                    onPrimaryContainer = container.contrastingForeground(),
                    surfaceTint = p,
                )
            }
            customThemeConfig.secondaryOverride?.let { s ->
                val container = if (darkTheme) s.blendWith(Color.Black, 0.55f) else s.blendWith(Color.White, 0.72f)
                customized = customized.copy(
                    secondary = s,
                    onSecondary = s.contrastingForeground(),
                    secondaryContainer = container,
                    onSecondaryContainer = container.contrastingForeground(),
                )
            }
            customThemeConfig.tertiaryOverride?.let { t ->
                val container = if (darkTheme) t.blendWith(Color.Black, 0.55f) else t.blendWith(Color.White, 0.72f)
                customized = customized.copy(
                    tertiary = t,
                    onTertiary = t.contrastingForeground(),
                    tertiaryContainer = container,
                    onTertiaryContainer = container.contrastingForeground(),
                )
            }
            customThemeConfig.backgroundOverride?.let { bg ->
                val onBg = bg.contrastingForeground()
                customized = customized.copy(
                    background = bg,
                    onBackground = onBg,
                )
            }
            customThemeConfig.surfaceOverride?.let { surf ->
                val onSurf = surf.contrastingForeground()
                val shiftTarget = if (darkTheme) Color.White else Color.Black
                customized = customized.copy(
                    surface = surf,
                    onSurface = onSurf,
                    surfaceVariant = surf.blendWith(shiftTarget, 0.08f),
                    onSurfaceVariant = onSurf.copy(alpha = 0.74f),
                    surfaceContainerLowest = surf.blendWith(Color.Black, if (darkTheme) 0.35f else 0.0f),
                    surfaceContainerLow = surf.blendWith(shiftTarget, 0.03f),
                    surfaceContainer = surf.blendWith(shiftTarget, 0.06f),
                    surfaceContainerHigh = surf.blendWith(shiftTarget, 0.10f),
                    surfaceContainerHighest = surf.blendWith(shiftTarget, 0.14f),
                )
            }
            customized.pureBlack(darkTheme && pureBlack)
        } else {
            if (themeColor == DefaultThemeColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context).pureBlack(pureBlack)
                else dynamicLightColorScheme(context)
            } else {
                SchemeTonalSpot(Hct.fromInt(themeColor.toArgb()), darkTheme, 0.0)
                    .toColorScheme()
                    .pureBlack(darkTheme && pureBlack)
            }
        }
    }

    CompositionLocalProvider(LocalDensity provides effectiveDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}

fun Bitmap.extractThemeColor(): Color {
    val colorsToPopulation = Palette.from(this)
        .maximumColorCount(8)
        .generate()
        .swatches
        .associate { it.rgb to it.population }
    val rankedColors = Score.score(colorsToPopulation)
    return Color(rankedColors.first())
}

fun Bitmap.extractGradientColors(): List<Color> {
    val palette = Palette.from(this)
        .maximumColorCount(24)
        .generate()

    val extractedColors = palette.swatches
        .associate { it.rgb to it.population }

    val scored = if (extractedColors.isNotEmpty()) {
        Score.score(extractedColors, 4, 0xff4285f4.toInt(), true)
            .map { Color(it) }
    } else {
        emptyList()
    }

    val swatches = buildList {
        addAll(scored)
        palette.vibrantSwatch?.rgb?.let { add(Color(it)) }
        palette.darkVibrantSwatch?.rgb?.let { add(Color(it)) }
        palette.mutedSwatch?.rgb?.let { add(Color(it)) }
        palette.dominantSwatch?.rgb?.let { add(Color(it)) }
    }.distinct()

    if (swatches.isEmpty()) {
        return listOf(Color(0xFF4A4E69), Color(0xFF22223B), Color(0xFF6C5B7B), Color(0xFF1A1A2E))
    }

    val primary = swatches.first()
    val secondary = swatches.getOrElse(1) {
        androidx.compose.ui.graphics.lerp(primary, Color(0xFF12121A), 0.48f)
    }
    val tertiary = swatches.getOrElse(2) {
        androidx.compose.ui.graphics.lerp(primary, Color(0xFFFFFFFF), 0.14f)
    }
    val quaternary = swatches.getOrElse(3) {
        androidx.compose.ui.graphics.lerp(secondary, Color(0xFF0A0A12), 0.45f)
    }

    return listOf(primary, secondary, tertiary, quaternary)
        .sortedByDescending { it.luminance() }
}

fun DynamicScheme.toColorScheme() = ColorScheme(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    inversePrimary = Color(inversePrimary),
    secondary = Color(secondary),
    onSecondary = Color(onSecondary),
    secondaryContainer = Color(secondaryContainer),
    onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(tertiary),
    onTertiary = Color(onTertiary),
    tertiaryContainer = Color(tertiaryContainer),
    onTertiaryContainer = Color(onTertiaryContainer),
    background = Color(background),
    onBackground = Color(onBackground),
    surface = Color(surface),
    onSurface = Color(onSurface),
    surfaceVariant = Color(surfaceVariant),
    onSurfaceVariant = Color(onSurfaceVariant),
    surfaceTint = Color(primary),
    inverseSurface = Color(inverseSurface),
    inverseOnSurface = Color(inverseOnSurface),
    error = Color(error),
    onError = Color(onError),
    errorContainer = Color(errorContainer),
    onErrorContainer = Color(onErrorContainer),
    outline = Color(outline),
    outlineVariant = Color(outlineVariant),
    scrim = Color(scrim),
    surfaceBright = Color(surfaceBright),
    surfaceDim = Color(surfaceDim),
    surfaceContainer = Color(surfaceContainer),
    surfaceContainerHigh = Color(surfaceContainerHigh),
    surfaceContainerHighest = Color(surfaceContainerHighest),
    surfaceContainerLow = Color(surfaceContainerLow),
    surfaceContainerLowest = Color(surfaceContainerLowest)
)

fun ColorScheme.pureBlack(apply: Boolean) =
    if (apply) copy(
        surface = Color.Black,
        background = Color.Black
    ) else this

val ColorSaver = object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)
    override fun SaverScope.save(value: Color): Int = value.toArgb()
}
