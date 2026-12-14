package com.gumlaybeg.nimbletune.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.LyricsFont

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
    Font(R.font.inter_black, FontWeight.Black),
)

fun lyricsFontFamily(lyricsFont: LyricsFont): FontFamily = when (lyricsFont) {
    LyricsFont.SYSTEM -> FontFamily.Default
    LyricsFont.ROBOTO -> FontFamily.SansSerif
    LyricsFont.INTER -> InterFontFamily
}

/**
 * Optical letter spacing matching Apple SF Pro Display / SF Pro Text tracking metrics.
 */
fun sfProLetterSpacing(sizeSp: Float): TextUnit = when {
    sizeSp >= 34f -> (-0.72).sp
    sizeSp >= 28f -> (-0.56).sp
    sizeSp >= 24f -> (-0.48).sp
    sizeSp >= 20f -> (-0.42).sp
    sizeSp >= 17f -> (-0.41).sp
    sizeSp >= 15f -> (-0.24).sp
    sizeSp >= 13f -> (-0.08).sp
    sizeSp >= 12f -> 0.0.sp
    else -> 0.06.sp
}

fun nimbleTuneTypography(useSystemFont: Boolean = false): Typography {
    val base = Typography()
    if (useSystemFont) {
        return Typography(
            displayLarge = base.displayLarge.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold),
            displayMedium = base.displayMedium.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold),
            displaySmall = base.displaySmall.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold),
            headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold),
            headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold),
            headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold),
            titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold),
            titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold),
            titleSmall = base.titleSmall.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium),
            bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal),
            bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal),
            bodySmall = base.bodySmall.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal),
            labelLarge = base.labelLarge.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold),
            labelMedium = base.labelMedium.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium),
            labelSmall = base.labelSmall.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium),
        )
    }

    // Inter tuned to SF Pro Display (>=20sp) & SF Pro Text (<=19sp) optical tracking & line heights
    val family = InterFontFamily
    return Typography(
        displayLarge = base.displayLarge.copy(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
            lineHeight = 41.sp,
            letterSpacing = (-0.72).sp,
        ),
        displayMedium = base.displayMedium.copy(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 37.sp,
            letterSpacing = (-0.64).sp,
        ),
        displaySmall = base.displaySmall.copy(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = 33.sp,
            letterSpacing = (-0.56).sp,
        ),
        headlineLarge = base.headlineLarge.copy(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 31.sp,
            letterSpacing = (-0.52).sp,
        ),
        headlineMedium = base.headlineMedium.copy(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 27.sp,
            letterSpacing = (-0.44).sp,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 25.sp,
            letterSpacing = (-0.42).sp,
        ),
        titleLarge = base.titleLarge.copy(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.42).sp,
        ),
        titleMedium = base.titleMedium.copy(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            letterSpacing = (-0.41).sp,
        ),
        titleSmall = base.titleSmall.copy(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = (-0.24).sp,
        ),
        bodyLarge = base.bodyLarge.copy(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            letterSpacing = (-0.41).sp,
        ),
        bodyMedium = base.bodyMedium.copy(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = (-0.24).sp,
        ),
        bodySmall = base.bodySmall.copy(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = (-0.08).sp,
        ),
        labelLarge = base.labelLarge.copy(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = (-0.24).sp,
        ),
        labelMedium = base.labelMedium.copy(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.0.sp,
        ),
        labelSmall = base.labelSmall.copy(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.06.sp,
        ),
    )
}
