package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.FontStudioSettings
import com.example.data.model.FontWeightPreset
import com.example.data.model.SoniqFontFamily

private fun singleTtfFamily(resId: Int): FontFamily = FontFamily(
    Font(resId, FontWeight.Light),
    Font(resId, FontWeight.Normal),
    Font(resId, FontWeight.Medium),
    Font(resId, FontWeight.SemiBold),
    Font(resId, FontWeight.Bold),
    Font(resId, FontWeight.ExtraBold)
)

// ── Locally Bundled Google Fonts (23 offline .ttf assets + System Default) ──
val InterFontFamily = singleTtfFamily(R.font.inter)
val RobotoFontFamily = singleTtfFamily(R.font.roboto)
val PoppinsFontFamily = singleTtfFamily(R.font.poppins)
val MontserratFontFamily = singleTtfFamily(R.font.montserrat)
val NunitoSansFontFamily = singleTtfFamily(R.font.nunito_sans)
val ManropeFontFamily = singleTtfFamily(R.font.manrope)
val DmSansFontFamily = singleTtfFamily(R.font.dm_sans)

val PlayfairDisplayFontFamily = singleTtfFamily(R.font.playfair_display)
val LoraFontFamily = singleTtfFamily(R.font.lora)
val MerriweatherFontFamily = singleTtfFamily(R.font.merriweather)
val DmSerifDisplayFontFamily = singleTtfFamily(R.font.dm_serif_display)

val OutfitFontFamily = singleTtfFamily(R.font.outfit)
val UrbanistFontFamily = singleTtfFamily(R.font.urbanist)
val PlusJakartaSansFontFamily = singleTtfFamily(R.font.plus_jakarta_sans)
val RubikFontFamily = singleTtfFamily(R.font.rubik)
val NunitoFontFamily = singleTtfFamily(R.font.nunito)

val SpaceGroteskFontFamily = singleTtfFamily(R.font.space_grotesk)
val OrbitronFontFamily = singleTtfFamily(R.font.orbitron)
val RajdhaniFontFamily = singleTtfFamily(R.font.rajdhani)
val Exo2FontFamily = singleTtfFamily(R.font.exo_2)

val OswaldFontFamily = singleTtfFamily(R.font.oswald)
val RobotoCondensedFontFamily = singleTtfFamily(R.font.roboto_condensed)
val SpaceMonoFontFamily = singleTtfFamily(R.font.space_mono)

fun resolveSoniqFontFamily(font: SoniqFontFamily): FontFamily = when (font) {
    SoniqFontFamily.INTER -> InterFontFamily
    SoniqFontFamily.ROBOTO -> RobotoFontFamily
    SoniqFontFamily.POPPINS -> PoppinsFontFamily
    SoniqFontFamily.MONTSERRAT -> MontserratFontFamily
    SoniqFontFamily.NUNITO_SANS -> NunitoSansFontFamily
    SoniqFontFamily.MANROPE -> ManropeFontFamily
    SoniqFontFamily.DM_SANS -> DmSansFontFamily
    SoniqFontFamily.PLAYFAIR_DISPLAY -> PlayfairDisplayFontFamily
    SoniqFontFamily.LORA -> LoraFontFamily
    SoniqFontFamily.MERRIWEATHER -> MerriweatherFontFamily
    SoniqFontFamily.DM_SERIF_DISPLAY -> DmSerifDisplayFontFamily
    SoniqFontFamily.OUTFIT -> OutfitFontFamily
    SoniqFontFamily.URBANIST -> UrbanistFontFamily
    SoniqFontFamily.PLUS_JAKARTA_SANS -> PlusJakartaSansFontFamily
    SoniqFontFamily.RUBIK -> RubikFontFamily
    SoniqFontFamily.NUNITO -> NunitoFontFamily
    SoniqFontFamily.SPACE_GROTESK -> SpaceGroteskFontFamily
    SoniqFontFamily.ORBITRON -> OrbitronFontFamily
    SoniqFontFamily.RAJDHANI -> RajdhaniFontFamily
    SoniqFontFamily.EXO_2 -> Exo2FontFamily
    SoniqFontFamily.OSWALD -> OswaldFontFamily
    SoniqFontFamily.ROBOTO_CONDENSED -> RobotoCondensedFontFamily
    SoniqFontFamily.SPACE_MONO -> SpaceMonoFontFamily
    SoniqFontFamily.SYSTEM_DEFAULT -> FontFamily.SansSerif
}

fun resolveFontWeightPreset(preset: FontWeightPreset): FontWeight = when (preset) {
    FontWeightPreset.LIGHT -> FontWeight.Light
    FontWeightPreset.REGULAR -> FontWeight.Normal
    FontWeightPreset.MEDIUM -> FontWeight.Medium
    FontWeightPreset.SEMI_BOLD -> FontWeight.SemiBold
    FontWeightPreset.BOLD -> FontWeight.Bold
    FontWeightPreset.EXTRA_BOLD -> FontWeight.ExtraBold
}

fun resolveLyricsFontFamily(family: com.example.data.model.LyricsFontFamily): FontFamily = when (family) {
    com.example.data.model.LyricsFontFamily.SYSTEM_SANS -> FontFamily.SansSerif
    com.example.data.model.LyricsFontFamily.OSWALD -> OswaldFontFamily
    com.example.data.model.LyricsFontFamily.ROBOTO_CONDENSED -> RobotoCondensedFontFamily
    com.example.data.model.LyricsFontFamily.SPACE_GROTESK -> SpaceGroteskFontFamily
    com.example.data.model.LyricsFontFamily.SPACE_MONO -> SpaceMonoFontFamily
    com.example.data.model.LyricsFontFamily.PLAYFAIR_SERIF -> PlayfairDisplayFontFamily
    com.example.data.model.LyricsFontFamily.PLUS_JAKARTA -> PlusJakartaSansFontFamily
}

/**
 * Pre-computed, @Immutable typography styles hoisted ONCE at SoniqTheme level so high-frequency
 * LazyColumn rows (TrackItemRow), Navigation bars, Player controls, and Lyrics views perform
 * ZERO per-row TextStyle.copy() allocations during 90/120Hz scrolling.
 */
@Immutable
data class ResolvedFontStudio(
    val settings: FontStudioSettings = FontStudioSettings(),
    val appWideFamily: FontFamily = RobotoCondensedFontFamily,
    val headingFamily: FontFamily = OswaldFontFamily,
    val songTitleFamily: FontFamily = RobotoCondensedFontFamily,
    val artistFamily: FontFamily = RobotoCondensedFontFamily,
    val albumNameFamily: FontFamily = RobotoCondensedFontFamily,
    val buttonFamily: FontFamily = OswaldFontFamily,
    val settingsFamily: FontFamily = RobotoCondensedFontFamily,
    val playerFamily: FontFamily = OswaldFontFamily,
    val lyricsFamily: FontFamily = RobotoCondensedFontFamily,
    val navigationFamily: FontFamily = RobotoCondensedFontFamily,
    val trackTitleStyle: TextStyle = TextStyle(
        fontFamily = RobotoCondensedFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 14.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp
    ),
    val trackSubtitleStyle: TextStyle = TextStyle(
        fontFamily = RobotoCondensedFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    val navLabelStyle: TextStyle = TextStyle(
        fontFamily = RobotoCondensedFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.45.sp
    )
)

val LocalFontStudio = staticCompositionLocalOf { ResolvedFontStudio() }

fun resolveFontStudio(
    option: AppTypographyOption,
    studio: FontStudioSettings
): ResolvedFontStudio {
    val baseDisplay = when (option) {
        AppTypographyOption.INDUSTRIAL_CONDENSED -> OswaldFontFamily
        AppTypographyOption.GEOMETRIC_SANS -> SpaceGroteskFontFamily
        AppTypographyOption.TECH_MONO -> SpaceMonoFontFamily
        AppTypographyOption.SYSTEM_DEFAULT -> FontFamily.SansSerif
    }
    val baseBody = when (option) {
        AppTypographyOption.INDUSTRIAL_CONDENSED -> RobotoCondensedFontFamily
        AppTypographyOption.GEOMETRIC_SANS -> SpaceGroteskFontFamily
        AppTypographyOption.TECH_MONO -> SpaceMonoFontFamily
        AppTypographyOption.SYSTEM_DEFAULT -> FontFamily.SansSerif
    }

    val scale = studio.fontSizeScale.coerceIn(0.85f, 1.30f)
    val extraSpacing = studio.letterSpacingSp.coerceIn(-0.5f, 2.5f)
    val lineMult = studio.lineHeightMultiplier.coerceIn(1.0f, 1.8f)
    val fontStyle = if (studio.useCustomStudioFonts && studio.italicEnabled) FontStyle.Italic else FontStyle.Normal
    val baseWeight = resolveFontWeightPreset(studio.fontWeight)

    val appWide = if (studio.useCustomStudioFonts) resolveSoniqFontFamily(studio.appWideFont) else baseBody
    val heading = if (studio.useCustomStudioFonts) resolveSoniqFontFamily(studio.headingFont) else baseDisplay
    val songTitle = if (studio.useCustomStudioFonts) resolveSoniqFontFamily(studio.songTitleFont) else baseBody
    val artist = if (studio.useCustomStudioFonts) resolveSoniqFontFamily(studio.artistFont) else baseBody
    val albumName = if (studio.useCustomStudioFonts) resolveSoniqFontFamily(studio.albumNameFont) else baseBody
    val button = if (studio.useCustomStudioFonts) resolveSoniqFontFamily(studio.buttonFont) else baseDisplay
    val settingsFam = if (studio.useCustomStudioFonts) resolveSoniqFontFamily(studio.settingsFont) else baseBody
    val player = if (studio.useCustomStudioFonts) resolveSoniqFontFamily(studio.playerFont) else baseDisplay
    val lyrics = if (studio.useCustomStudioFonts) resolveSoniqFontFamily(studio.lyricsFont) else baseBody
    val nav = if (studio.useCustomStudioFonts) resolveSoniqFontFamily(studio.navigationFont) else baseBody

    val titleWeight = if (studio.useCustomStudioFonts) baseWeight else FontWeight.ExtraBold
    val artistWeight = if (studio.useCustomStudioFonts && baseWeight.weight >= 600) FontWeight.Medium else FontWeight.Normal

    return ResolvedFontStudio(
        settings = studio,
        appWideFamily = appWide,
        headingFamily = heading,
        songTitleFamily = songTitle,
        artistFamily = artist,
        albumNameFamily = albumName,
        buttonFamily = button,
        settingsFamily = settingsFam,
        playerFamily = player,
        lyricsFamily = lyrics,
        navigationFamily = nav,
        trackTitleStyle = TextStyle(
            fontFamily = songTitle,
            fontWeight = titleWeight,
            fontStyle = fontStyle,
            fontSize = (14.5f * scale).sp,
            lineHeight = (14.5f * scale * lineMult).sp,
            letterSpacing = (0.15f + extraSpacing).sp
        ),
        trackSubtitleStyle = TextStyle(
            fontFamily = artist,
            fontWeight = artistWeight,
            fontStyle = fontStyle,
            fontSize = (12f * scale).sp,
            lineHeight = (12f * scale * lineMult).sp,
            letterSpacing = (0.2f + extraSpacing * 0.5f).sp
        ),
        navLabelStyle = TextStyle(
            fontFamily = nav,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = fontStyle,
            fontSize = (11f * scale.coerceAtMost(1.12f)).sp,
            lineHeight = (14f * scale.coerceAtMost(1.12f)).sp,
            letterSpacing = (0.45f + extraSpacing * 0.5f).sp
        )
    )
}

fun buildSoniqTypography(
    option: AppTypographyOption = AppTypographyOption.INDUSTRIAL_CONDENSED,
    fontStudio: FontStudioSettings = FontStudioSettings()
): Typography {
    val resolved = resolveFontStudio(option, fontStudio)
    val displayFamily = resolved.headingFamily
    val bodyFamily = resolved.appWideFamily
    val scale = fontStudio.fontSizeScale.coerceIn(0.85f, 1.30f)
    val extraSpacing = fontStudio.letterSpacingSp.coerceIn(-0.5f, 2.5f)
    val lineMult = fontStudio.lineHeightMultiplier.coerceIn(1.0f, 1.8f)
    val fontStyle = if (fontStudio.useCustomStudioFonts && fontStudio.italicEnabled) FontStyle.Italic else FontStyle.Normal
    val boldWeight = if (fontStudio.useCustomStudioFonts) {
        resolveFontWeightPreset(fontStudio.fontWeight)
    } else {
        FontWeight.Bold
    }
    val extraBoldWeight = if (fontStudio.useCustomStudioFonts) {
        if (boldWeight.weight <= 400) FontWeight.SemiBold else boldWeight
    } else {
        FontWeight.ExtraBold
    }

    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = extraBoldWeight,
            fontStyle = fontStyle,
            fontSize = (36f * scale).sp,
            lineHeight = (36f * scale * (lineMult * 0.92f).coerceAtLeast(1.05f)).sp,
            letterSpacing = (-0.5f + extraSpacing).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = extraBoldWeight,
            fontStyle = fontStyle,
            fontSize = (28f * scale).sp,
            lineHeight = (28f * scale * (lineMult * 0.94f).coerceAtLeast(1.08f)).sp,
            letterSpacing = (-0.2f + extraSpacing).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = boldWeight,
            fontStyle = fontStyle,
            fontSize = (24f * scale).sp,
            lineHeight = (24f * scale * (lineMult * 0.95f).coerceAtLeast(1.1f)).sp,
            letterSpacing = extraSpacing.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = boldWeight,
            fontStyle = fontStyle,
            fontSize = (20f * scale).sp,
            lineHeight = (20f * scale * lineMult).sp,
            letterSpacing = (0.2f + extraSpacing).sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = boldWeight,
            fontStyle = fontStyle,
            fontSize = (20f * scale).sp,
            lineHeight = (20f * scale * lineMult).sp,
            letterSpacing = (0.2f + extraSpacing).sp
        ),
        titleMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = boldWeight,
            fontStyle = fontStyle,
            fontSize = (16f * scale).sp,
            lineHeight = (16f * scale * lineMult).sp,
            letterSpacing = (0.2f + extraSpacing).sp
        ),
        titleSmall = TextStyle(
            fontFamily = resolved.songTitleFamily,
            fontWeight = boldWeight,
            fontStyle = fontStyle,
            fontSize = (14f * scale).sp,
            lineHeight = (14f * scale * lineMult).sp,
            letterSpacing = (0.15f + extraSpacing).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontStyle = fontStyle,
            fontSize = (15f * scale).sp,
            lineHeight = (15f * scale * lineMult).sp,
            letterSpacing = (0.1f + extraSpacing * 0.5f).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontStyle = fontStyle,
            fontSize = (14f * scale).sp,
            lineHeight = (14f * scale * lineMult).sp,
            letterSpacing = (0.15f + extraSpacing * 0.5f).sp
        ),
        bodySmall = TextStyle(
            fontFamily = resolved.artistFamily,
            fontWeight = FontWeight.Normal,
            fontStyle = fontStyle,
            fontSize = (12f * scale).sp,
            lineHeight = (12f * scale * lineMult).sp,
            letterSpacing = (0.2f + extraSpacing * 0.5f).sp
        ),
        labelLarge = TextStyle(
            fontFamily = resolved.buttonFamily,
            fontWeight = boldWeight,
            fontStyle = fontStyle,
            fontSize = (13f * scale).sp,
            lineHeight = (13f * scale * lineMult).sp,
            letterSpacing = (0.35f + extraSpacing * 0.5f).sp
        ),
        labelMedium = TextStyle(
            fontFamily = resolved.settingsFamily,
            fontWeight = boldWeight,
            fontStyle = fontStyle,
            fontSize = (11.5f * scale).sp,
            lineHeight = (11.5f * scale * lineMult).sp,
            letterSpacing = (0.45f + extraSpacing * 0.5f).sp
        ),
        labelSmall = TextStyle(
            fontFamily = resolved.albumNameFamily,
            fontWeight = boldWeight,
            fontStyle = fontStyle,
            fontSize = (10f * scale).sp,
            lineHeight = (10f * scale * lineMult).sp,
            letterSpacing = (0.45f + extraSpacing * 0.5f).sp
        )
    )
}

val Typography = buildSoniqTypography(AppTypographyOption.INDUSTRIAL_CONDENSED)
