package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val OswaldFontFamily = FontFamily(
    Font(R.font.oswald, FontWeight.Normal),
    Font(R.font.oswald, FontWeight.Medium),
    Font(R.font.oswald, FontWeight.SemiBold),
    Font(R.font.oswald, FontWeight.Bold),
    Font(R.font.oswald, FontWeight.ExtraBold)
)

val RobotoCondensedFontFamily = FontFamily(
    Font(R.font.roboto_condensed, FontWeight.Light),
    Font(R.font.roboto_condensed, FontWeight.Normal),
    Font(R.font.roboto_condensed, FontWeight.Medium),
    Font(R.font.roboto_condensed, FontWeight.SemiBold),
    Font(R.font.roboto_condensed, FontWeight.Bold),
    Font(R.font.roboto_condensed, FontWeight.ExtraBold)
)

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold),
    Font(R.font.space_grotesk, FontWeight.ExtraBold)
)

val SpaceMonoFontFamily = FontFamily(
    Font(R.font.space_mono, FontWeight.Normal),
    Font(R.font.space_mono, FontWeight.Bold),
    Font(R.font.space_mono, FontWeight.ExtraBold)
)

val PlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold),
    Font(R.font.playfair_display, FontWeight.ExtraBold)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Light),
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold)
)

fun resolveLyricsFontFamily(family: com.example.data.model.LyricsFontFamily): FontFamily = when (family) {
    com.example.data.model.LyricsFontFamily.SYSTEM_SANS -> FontFamily.SansSerif
    com.example.data.model.LyricsFontFamily.OSWALD -> OswaldFontFamily
    com.example.data.model.LyricsFontFamily.ROBOTO_CONDENSED -> RobotoCondensedFontFamily
    com.example.data.model.LyricsFontFamily.SPACE_GROTESK -> SpaceGroteskFontFamily
    com.example.data.model.LyricsFontFamily.SPACE_MONO -> SpaceMonoFontFamily
    com.example.data.model.LyricsFontFamily.PLAYFAIR_SERIF -> PlayfairDisplayFontFamily
    com.example.data.model.LyricsFontFamily.PLUS_JAKARTA -> PlusJakartaSansFontFamily
}

fun buildSoniqTypography(option: AppTypographyOption = AppTypographyOption.INDUSTRIAL_CONDENSED): Typography {
    val displayFamily = when (option) {
        AppTypographyOption.INDUSTRIAL_CONDENSED -> OswaldFontFamily
        AppTypographyOption.GEOMETRIC_SANS -> SpaceGroteskFontFamily
        AppTypographyOption.TECH_MONO -> SpaceMonoFontFamily
        AppTypographyOption.SYSTEM_DEFAULT -> FontFamily.SansSerif
    }
    val bodyFamily = when (option) {
        AppTypographyOption.INDUSTRIAL_CONDENSED -> RobotoCondensedFontFamily
        AppTypographyOption.GEOMETRIC_SANS -> SpaceGroteskFontFamily
        AppTypographyOption.TECH_MONO -> SpaceMonoFontFamily
        AppTypographyOption.SYSTEM_DEFAULT -> FontFamily.SansSerif
    }

    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 36.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.5).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 28.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.2).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.2.sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.2.sp
        ),
        titleMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.2.sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.15.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            letterSpacing = 0.15.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.2.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.35.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.45.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.45.sp
        )
    )
}

val Typography = buildSoniqTypography(AppTypographyOption.INDUSTRIAL_CONDENSED)
