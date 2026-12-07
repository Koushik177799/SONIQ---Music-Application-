package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.AccentColorTheme
import com.example.ui.theme.BackgroundThemeMode
import com.example.ui.theme.CustomThemeConfig
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.ThemePaletteOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastAndDarkModeTest {

    @Test
    fun testExplicitLightModeForcesWhiteSurfaceAndDarkTextEvenOnDarkPalette() {
        val config = CustomThemeConfig(
            themePalette = ThemePaletteOption.MIDNIGHT_SYNTH,
            backgroundMode = BackgroundThemeMode.LIGHT
        )
        val resolved = SoniqThemeEngine.resolveNeoBrutalColors(config)

        assertFalse("Explicit Light mode must set isDark=false", resolved.isDark)
        assertTrue("Background must be bright in Light mode", resolved.background.luminance() > 0.80f)
        assertEquals(Color(0xFFFFFFFF), resolved.card)
        assertEquals(Color(0xFF111111), resolved.textPrimary)
        assertEquals(Color(0xFF555555), resolved.textSecondary)
    }

    @Test
    fun testAmoledDarkModeUsesPureBlackAndCrispWhiteSecondaryGrey() {
        val config = CustomThemeConfig(
            themePalette = ThemePaletteOption.CLASSIC_80S_VOX,
            backgroundMode = BackgroundThemeMode.AMOLED_BLACK
        )
        val resolved = SoniqThemeEngine.resolveNeoBrutalColors(config)

        assertTrue(resolved.isDark)
        assertEquals(Color(0xFF000000), resolved.background)
        assertEquals(Color(0xFF141418), resolved.card)
        assertEquals(Color(0xFFFFFFFF), resolved.textPrimary)
        assertEquals(Color(0xFFBDBDBD), resolved.textSecondary)
    }

    @Test
    fun testMonochromeDarkInvertsBlackInkAccentSoUiRemainsHighContrast() {
        val config = CustomThemeConfig(
            themePalette = ThemePaletteOption.MONOCHROME_INK,
            backgroundMode = BackgroundThemeMode.DARK,
            accent = AccentColorTheme.PINK
        )
        val resolved = SoniqThemeEngine.resolveNeoBrutalColors(config)

        assertTrue(resolved.isDark)
        assertTrue(
            "Dark ink accent must invert to bright contrast on dark surfaces",
            resolved.pink.luminance() > 0.65f
        )
        assertTrue(
            "onPink foreground must remain dark over inverted light accent",
            resolved.onPink.luminance() < 0.2f
        )
    }

    @Test
    fun testWhiteFrostAccentAdaptsInLightModeForLegibleContrast() {
        val config = CustomThemeConfig(
            themePalette = ThemePaletteOption.CLASSIC_80S_VOX,
            backgroundMode = BackgroundThemeMode.PURE_WHITE,
            accent = AccentColorTheme.WHITE
        )
        val resolved = SoniqThemeEngine.resolveNeoBrutalColors(config)

        assertFalse(resolved.isDark)
        assertEquals(Color(0xFFFFFFFF), resolved.background)
        assertTrue(
            "White frost accent must darken in Pure White mode to stay visible",
            resolved.pink.luminance() < 0.2f
        )
    }

    @Test
    fun testSystemAutoThemeFollowsDeviceDarkAndLightModes() {
        val config = CustomThemeConfig(
            themePalette = ThemePaletteOption.KOMI_INDUSTRIAL,
            backgroundMode = BackgroundThemeMode.SYSTEM_AUTO,
            accent = AccentColorTheme.KOMI_RED
        )

        val lightResolved = SoniqThemeEngine.resolveNeoBrutalColors(config, systemIsDark = false)
        assertFalse(lightResolved.isDark)
        assertEquals(Color(0xFFF5EFE2), lightResolved.background)
        assertEquals(Color(0xFF111111), lightResolved.textPrimary)
        assertEquals(Color(0xFFE12626), lightResolved.buttonBg)

        val darkResolved = SoniqThemeEngine.resolveNeoBrutalColors(config, systemIsDark = true)
        assertTrue(darkResolved.isDark)
        assertTrue(darkResolved.background.luminance() < 0.1f)
        assertEquals(Color(0xFFFFFFFF), darkResolved.textPrimary)
    }

    @Test
    fun testCustomButtonAndIconHexColorsOverrideDefaultsAndAdaptForSurface() {
        val config = CustomThemeConfig(
            themePalette = ThemePaletteOption.KOMI_INDUSTRIAL,
            backgroundMode = BackgroundThemeMode.LIGHT,
            customButtonHex = "#2B6E7D",
            customIconHex = "#1A1A1A"
        )
        val light = SoniqThemeEngine.resolveNeoBrutalColors(config, systemIsDark = false)
        assertEquals(Color(0xFF2B6E7D), light.buttonBg)
        assertEquals(Color(0xFF1A1A1A), light.iconPrimary)

        val dark = SoniqThemeEngine.resolveNeoBrutalColors(
            config.copy(backgroundMode = BackgroundThemeMode.DARK),
            systemIsDark = true
        )
        assertTrue(dark.isDark)
        assertTrue(
            "Dark icon override must lighten on dark background to preserve visibility",
            dark.iconPrimary.luminance() > 0.5f
        )
    }
}
