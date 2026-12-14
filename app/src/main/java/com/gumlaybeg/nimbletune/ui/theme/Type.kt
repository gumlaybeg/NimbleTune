package com.gumlaybeg.nimbletune.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gumlaybeg.nimbletune.R

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
    Font(R.font.inter_black, FontWeight.Black),
)

fun nimbleTuneTypography(useSystemFont: Boolean = false): Typography {
    val family = if (useSystemFont) FontFamily.Default else InterFontFamily
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
        ),
        displayMedium = base.displayMedium.copy(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.35).sp,
        ),
        displaySmall = base.displaySmall.copy(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.25).sp,
        ),
        headlineLarge = base.headlineLarge.copy(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.25).sp,
        ),
        headlineMedium = base.headlineMedium.copy(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.15).sp,
        ),
        titleLarge = base.titleLarge.copy(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.15).sp,
        ),
        titleMedium = base.titleMedium.copy(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp,
        ),
        titleSmall = base.titleSmall.copy(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.05).sp,
        ),
        bodyLarge = base.bodyLarge.copy(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
        ),
        bodyMedium = base.bodyMedium.copy(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
        ),
        bodySmall = base.bodySmall.copy(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
        ),
        labelLarge = base.labelLarge.copy(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
        ),
        labelMedium = base.labelMedium.copy(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
        ),
        labelSmall = base.labelSmall.copy(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
        ),
    )
}
