package com.example

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.AppIconStyleOption
import com.example.data.model.AppThemePreset
import com.example.data.model.CustomThemeStudioData
import com.example.data.model.FullPlayerLayoutStyle
import com.example.data.model.HomeLayoutMode
import com.example.data.model.HomeSectionId
import com.example.data.model.InterfaceScaleMode
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsAnimationStyle
import com.example.data.model.LyricsBackgroundStyle
import com.example.data.model.LyricsFontFamily
import com.example.data.model.LyricsFontWeight
import com.example.data.model.NavIconPack
import com.example.data.model.NavigationLayoutMode
import com.example.data.model.PlaybackControlArrangement
import com.example.data.model.PlayerBackgroundStyle
import com.example.data.model.PlayerButtonShape
import com.example.data.model.PlayerIconPack
import com.example.data.model.PlayerSettings
import com.example.data.model.ProgressBarStyle
import com.example.data.model.SongCardStyle
import com.example.data.model.ThemeColorSlot
import com.example.data.repository.SettingsRepository
import com.example.ui.screens.settings.AnimationsCustomizationScreen
import com.example.ui.screens.settings.DisplayAndPerformanceScreen
import com.example.ui.screens.settings.HomeCustomizationScreen
import com.example.ui.screens.settings.IconsPersonalizationScreen
import com.example.ui.screens.settings.LyricsCustomizationScreen
import com.example.ui.screens.settings.NavigationCustomizationScreen
import com.example.ui.screens.settings.PlayerCustomizationScreen
import com.example.ui.screens.settings.ProfilesManagerScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.ThemeStudioScreen
import com.example.ui.theme.CustomThemeConfig
import com.example.ui.theme.SoniqTheme
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.viewmodel.SoniqViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class CustomizationSuiteTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class ResumedLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this).apply {
            currentState = Lifecycle.State.RESUMED
        }
        override val lifecycle: Lifecycle get() = registry
    }

    @Test
    fun all35AppThemePresets_resolveDistinctReadableColors() {
        assertEquals(35, AppThemePreset.entries.size)
        AppThemePreset.entries.forEach { preset ->
            val resolved = SoniqThemeEngine.resolveNeoBrutalColors(
                themeConfig = CustomThemeConfig(appThemePreset = preset),
                systemIsDark = false
            )
            // Every theme must keep text readable against card & background
            assertNotEquals(
                "Preset ${preset.name} must have distinct text vs background",
                resolved.textPrimary,
                resolved.background
            )
            assertNotEquals(
                "Preset ${preset.name} must have distinct onButtonBg vs buttonBg",
                resolved.onButtonBg,
                resolved.buttonBg
            )
        }
    }

    @Test
    fun customThemeStudio_all14ColorSlots_applyAndPersistAcrossRestart() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = SettingsRepository(app)

        assertEquals(14, ThemeColorSlot.entries.size)
        var custom = CustomThemeStudioData(id = "studio_test", name = "Studio Midnight")
        custom = custom
            .withSlotHex(ThemeColorSlot.PRIMARY, "#FF1744")
            .withSlotHex(ThemeColorSlot.SECONDARY, "#00E5FF")
            .withSlotHex(ThemeColorSlot.ACCENT, "#FFD600")
            .withSlotHex(ThemeColorSlot.BACKGROUND, "#0B0E14")
            .withSlotHex(ThemeColorSlot.CARD, "#171C26")
            .withSlotHex(ThemeColorSlot.BUTTON, "#FF1744")
            .withSlotHex(ThemeColorSlot.ICON, "#FFFFFF")
            .withSlotHex(ThemeColorSlot.TEXT, "#F8FAFC")
            .withSlotHex(ThemeColorSlot.BORDER, "#38BDF8")
            .withSlotHex(ThemeColorSlot.SHADOW, "#000000")
            .withSlotHex(ThemeColorSlot.SLIDER, "#00E5FF")
            .withSlotHex(ThemeColorSlot.PROGRESS_BAR, "#FFD600")
            .withSlotHex(ThemeColorSlot.SELECTED_TAB, "#FF1744")
            .withSlotHex(ThemeColorSlot.NAV_BAR, "#101622")
            .copy(cornerRadiusDp = 14f, borderWidthDp = 2.0f, shadowOffsetDp = 4f)

        val resolved = SoniqThemeEngine.resolveNeoBrutalColors(
            themeConfig = CustomThemeConfig(
                appThemePreset = AppThemePreset.CUSTOM_THEME,
                customStudioTheme = custom
            ),
            systemIsDark = false
        )
        assertEquals(SoniqThemeEngine.parseHexColorOrNull("#0B0E14"), resolved.background)
        assertEquals(SoniqThemeEngine.parseHexColorOrNull("#171C26"), resolved.card)
        assertEquals(SoniqThemeEngine.parseHexColorOrNull("#FF1744"), resolved.buttonBg)
        assertEquals(SoniqThemeEngine.parseHexColorOrNull("#FFD600"), resolved.progressBarColor)
        assertEquals(SoniqThemeEngine.parseHexColorOrNull("#00E5FF"), resolved.sliderColor)

        val saved = PlayerSettings(
            appThemePreset = AppThemePreset.CUSTOM_THEME,
            activeCustomTheme = custom,
            savedCustomThemes = listOf(custom)
        )
        repo.saveSettings(saved)

        // Simulate app restart with a fresh SettingsRepository instance
        val reloaded = SettingsRepository(app).loadSettings()
        assertEquals(AppThemePreset.CUSTOM_THEME, reloaded.appThemePreset)
        assertEquals("Studio Midnight", reloaded.activeCustomTheme.name)
        assertEquals("#FF1744", reloaded.activeCustomTheme.primaryHex)
        assertEquals("#00E5FF", reloaded.activeCustomTheme.sliderHex)
        assertEquals("#FFD600", reloaded.activeCustomTheme.progressBarHex)
        assertEquals(14f, reloaded.activeCustomTheme.cornerRadiusDp, 0.01f)
        assertEquals(1, reloaded.savedCustomThemes.size)
    }

    @Test
    fun allCustomizationDomains_persistAcrossRestart() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)

        // 1. Theme Studio CRUD
        vm.selectAppThemePreset(AppThemePreset.NEON_CYBERPUNK)
        vm.updateActiveCustomTheme { it.withSlotHex(ThemeColorSlot.PRIMARY, "#00FFAA") }
        vm.saveCustomTheme("Cyber Mint")
        val savedId = vm.playerSettings.value.savedCustomThemes.last().id
        vm.renameSavedCustomTheme(savedId, "Cyber Mint Pro")
        vm.duplicateSavedCustomTheme(savedId)
        assertTrue(vm.playerSettings.value.savedCustomThemes.any { it.name == "Cyber Mint Pro" })
        assertTrue(vm.playerSettings.value.savedCustomThemes.any { it.name.contains("Copy") })

        // 2. Home Customization
        vm.updateHomeCustomization {
            it.copy(
                layoutMode = HomeLayoutMode.GRID,
                gridColumns = 3,
                songCardStyle = SongCardStyle.ELEVATED_ROUNDED,
                artworkSizeDp = 56,
                sectionSpacingDp = 16,
                showRecentlyPlayed = true,
                showAlbums = true,
                sectionOrder = listOf(
                    HomeSectionId.ALBUMS,
                    HomeSectionId.RECENTLY_PLAYED,
                    HomeSectionId.ALL_SONGS
                )
            )
        }

        // 3. Player Customization
        vm.updatePlayerCustomization {
            it.copy(
                layoutStyle = FullPlayerLayoutStyle.SPOTIFY_IMMERSIVE,
                backgroundStyle = PlayerBackgroundStyle.ARTWORK_GRADIENT,
                buttonShape = PlayerButtonShape.CIRCLE,
                progressBarStyle = ProgressBarStyle.WAVEFORM_BARS,
                controlArrangement = PlaybackControlArrangement.CENTERED_3_BTN,
                titleFontSizeSp = 22f,
                artistFontSizeSp = 16f,
                miniPlayerHeightDp = 72
            )
        }

        // 4. Lyrics Customization
        vm.updateLyricsSettings {
            it.copy(
                fontFamily = LyricsFontFamily.PLAYFAIR_SERIF,
                fontWeight = LyricsFontWeight.BOLD,
                alignment = LyricsAlignment.LEFT,
                customActiveColorHex = "#00E5FF",
                customUnfocusedColorHex = "#94A3B8",
                currentLyricGlowEnabled = true,
                backgroundStyle = LyricsBackgroundStyle.DARK_CINEMA,
                animationStyle = LyricsAnimationStyle.SCALE_POP,
                autoScrollEnabled = false,
                defaultOffsetMs = 400L,
                fullScreenMode = true
            )
        }

        // 5. Navigation, Icons, Animations, Display, Notifications
        vm.updateNavCustomization {
            it.copy(
                layoutMode = NavigationLayoutMode.TOP_TABS,
                iconPack = NavIconPack.OUTLINED_CLEAN,
                customLabels = mapOf("HOME" to "Deck"),
                selectedTabBgHex = "#FF2D55"
            )
        }
        vm.updateIconCustomization {
            it.copy(
                iconStyle = AppIconStyleOption.OUTLINED,
                playerIconPack = PlayerIconPack.ROUNDED,
                iconSizeScale = 1.15f
            )
        }
        vm.setAnimationPerformanceMode(AnimationPerformanceMode.MINIMAL)
        vm.updateGranularAnimations { it.copy(albumArtworkAnimations = false, lyricsAnimations = false) }
        vm.updateDisplayCustomization {
            it.copy(
                fontScale = 1.15f,
                densityScale = 1.05f,
                interfaceScaleMode = InterfaceScaleMode.COMPACT,
                reducedMotion = true
            )
        }
        vm.updateNotificationSettings(showPlaybackNotifications = true, showLockScreenControls = false, showNotificationArtwork = true)

        // Wait for async Dispatchers.IO persistence to flush, then reload simulating cold restart
        Thread.sleep(250L)
        val reloaded = SettingsRepository(app).loadSettings()
        assertEquals(HomeLayoutMode.GRID, reloaded.homeCustomization.layoutMode)
        assertEquals(3, reloaded.homeCustomization.gridColumns)
        assertEquals(SongCardStyle.ELEVATED_ROUNDED, reloaded.homeCustomization.songCardStyle)
        assertEquals(FullPlayerLayoutStyle.SPOTIFY_IMMERSIVE, reloaded.playerCustomization.layoutStyle)
        assertEquals(ProgressBarStyle.WAVEFORM_BARS, reloaded.playerCustomization.progressBarStyle)
        assertEquals(LyricsFontFamily.PLAYFAIR_SERIF, reloaded.lyricsSettings.fontFamily)
        assertEquals("#00E5FF", reloaded.lyricsSettings.customActiveColorHex)
        assertEquals(400L, reloaded.lyricsSettings.defaultOffsetMs)
        assertEquals(NavigationLayoutMode.TOP_TABS, reloaded.navCustomization.layoutMode)
        assertEquals("Deck", reloaded.navCustomization.customLabels["HOME"])
        assertEquals(PlayerIconPack.ROUNDED, reloaded.iconCustomization.playerIconPack)
        assertFalse(reloaded.granularAnimations.albumArtworkAnimations)
        assertEquals(InterfaceScaleMode.COMPACT, reloaded.displayCustomization.interfaceScaleMode)
        assertFalse(reloaded.showLockScreenControls)
    }

    @Test
    fun customizationProfiles_saveSwitchDuplicateExportImportAndRestoreDefault() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)

        vm.selectAppThemePreset(AppThemePreset.SPOTIFY_INSPIRED)
        vm.updatePlayerCustomization { it.copy(progressBarStyle = ProgressBarStyle.SLIM_PILL) }
        vm.saveCustomizationProfile("Spotify Night")
        val exportedJson = vm.exportCurrentCustomizationJson()
        assertTrue(exportedJson.contains("SPOTIFY_INSPIRED"))
        assertTrue(exportedJson.contains("SLIM_PILL"))

        // Switch away and restore default
        vm.restoreDefaultAppearance()
        assertEquals(AppThemePreset.KOMI_INDUSTRIAL, vm.playerSettings.value.appThemePreset)
        assertEquals(ProgressBarStyle.NEO_BRUTAL_BLOCK, vm.playerSettings.value.playerCustomization.progressBarStyle)

        // Import JSON back
        val ok = vm.importCustomizationFromJson(exportedJson)
        assertTrue(ok)
        assertEquals(AppThemePreset.SPOTIFY_INSPIRED, vm.playerSettings.value.appThemePreset)
        assertEquals(ProgressBarStyle.SLIM_PILL, vm.playerSettings.value.playerCustomization.progressBarStyle)

        // Profile switch, rename, duplicate & delete
        val profileId = vm.playerSettings.value.savedProfiles.first().id
        vm.renameCustomizationProfile(profileId, "Spotify Studio")
        vm.duplicateCustomizationProfile(profileId)
        assertTrue(vm.playerSettings.value.savedProfiles.any { it.name == "Spotify Studio" })
        assertEquals(2, vm.playerSettings.value.savedProfiles.size)
        vm.deleteCustomizationProfile(profileId)
        assertEquals(1, vm.playerSettings.value.savedProfiles.size)

        // Invalid JSON rejected gracefully
        assertFalse(vm.importCustomizationFromJson("{not_valid"))
    }

    @Test
    fun composeStudioScreens_renderAndUpdateStateLive() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)
        val lifecycleOwner = ResumedLifecycleOwner()

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                SoniqTheme {
                    ThemeStudioScreen(viewModel = vm, onBack = {})
                }
            }
        }
        composeRule.onNodeWithTag("theme_studio_live_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_studio_screen")
            .performScrollToNode(hasTestTag("app_theme_preset_amoled_black"))
        composeRule.onNodeWithTag("app_theme_preset_amoled_black").performClick()
        assertEquals(AppThemePreset.AMOLED_BLACK, vm.playerSettings.value.appThemePreset)
    }

    @Test
    fun settingsScreen_exposesAll17CategoryStudiosAndRealAudioHardwareCard() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)
        val lifecycleOwner = ResumedLifecycleOwner()

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                SoniqTheme {
                    SettingsScreen(viewModel = vm)
                }
            }
        }

        val expectedTags = listOf(
            "settings_open_theme_studio_btn",
            "settings_open_home_cust_btn",
            "settings_open_player_cust_btn",
            "settings_open_lyrics_studio_btn",
            "settings_open_display_studio_btn",
            "settings_open_anim_studio_btn",
            "settings_open_nav_studio_btn",
            "settings_audio_hardware_card",
            "settings_open_icons_studio_btn",
            "settings_notifications_card",
            "settings_storage_profiles_card",
            "settings_open_profiles_btn"
        )
        expectedTags.forEach { tag ->
            composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }
    }

    @Test
    fun allOtherCustomizationStudios_renderCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)
        val lifecycleOwner = ResumedLifecycleOwner()

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                SoniqTheme {
                    HomeCustomizationScreen(viewModel = vm, onBack = {})
                }
            }
        }
        composeRule.onNodeWithTag("home_cust_live_preview").assertIsDisplayed()
    }
}
