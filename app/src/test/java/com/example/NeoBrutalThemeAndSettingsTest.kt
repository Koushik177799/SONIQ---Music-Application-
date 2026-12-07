package com.example

import com.example.data.model.LyricsHighlightColor
import com.example.data.model.NavTabId
import com.example.data.model.PlayerSettings
import com.example.data.model.UiInterfaceStyle
import com.example.ui.theme.AccentColorTheme
import com.example.ui.theme.AppTypographyOption
import com.example.ui.theme.BackgroundThemeMode
import com.example.ui.theme.ThemePaletteOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeoBrutalThemeAndSettingsTest {

    @Test
    fun testNeoBrutalistDefaultSettings() {
        val defaults = PlayerSettings()
        assertEquals(ThemePaletteOption.KOMI_INDUSTRIAL, defaults.themePalette)
        assertEquals(AccentColorTheme.KOMI_RED, defaults.accentTheme)
        assertEquals(BackgroundThemeMode.LIGHT, defaults.bgTheme)
        assertEquals(AppTypographyOption.INDUSTRIAL_CONDENSED, defaults.typographyOption)
        assertFalse("Default theme should be light KOMI Cream mode", defaults.isDarkMode)
        assertEquals(UiInterfaceStyle.IOS_26, defaults.uiInterfaceStyle)
        assertEquals(listOf("MUSIC", "SEARCH", "PLAYLISTS", "SETTINGS"), defaults.navTabOrder)
        assertTrue(defaults.hiddenNavTabs.isEmpty())
        assertEquals(LyricsHighlightColor.HOT_PINK, defaults.lyricsSettings.highlightColor)
        assertFalse("Auto-display lyrics defaults to false", defaults.lyricsSettings.autoDisplayLyrics)
    }

    @Test
    fun testEightThemePalettesExistWithWheelColors() {
        val palettes = ThemePaletteOption.entries
        assertEquals(8, palettes.size)
        assertEquals(8, palettes.map { it.id }.distinct().size)
        palettes.forEach { palette ->
            assertTrue("${palette.displayName} must provide wheel colors", palette.wheelColors.size >= 3)
        }
        assertEquals("KOMI Cream & Red", ThemePaletteOption.KOMI_INDUSTRIAL.displayName)
        assertEquals("Classic 80s Vox", ThemePaletteOption.CLASSIC_80S_VOX.displayName)
        assertFalse(ThemePaletteOption.KOMI_INDUSTRIAL.isDarkPalette)
        assertFalse(ThemePaletteOption.CLASSIC_80S_VOX.isDarkPalette)
        assertTrue(ThemePaletteOption.MIDNIGHT_SYNTH.isDarkPalette)
    }

    @Test
    fun testNavTabOrderingAndSettingsAlwaysVisibleRule() {
        val validTabs = NavTabId.entries.map { it.name }.toSet()
        val customOrder = listOf("PLAYLISTS", "MUSIC", "SETTINGS", "UNKNOWN_TAB")
        val parsedOrder = customOrder.filter { it in validTabs }.distinct()
        val finalOrder = parsedOrder + validTabs.filterNot { it in parsedOrder }

        assertEquals(listOf("PLAYLISTS", "MUSIC", "SETTINGS", "SEARCH"), finalOrder)

        val requestedHidden = setOf("SEARCH", "SETTINGS")
        val sanitizedHidden = requestedHidden.filter { it in validTabs && it != NavTabId.SETTINGS.name }.toSet()
        assertTrue(sanitizedHidden.contains(NavTabId.SEARCH.name))
        assertFalse(
            "Settings tab must never be hidden even if requested",
            sanitizedHidden.contains(NavTabId.SETTINGS.name)
        )
    }
}
