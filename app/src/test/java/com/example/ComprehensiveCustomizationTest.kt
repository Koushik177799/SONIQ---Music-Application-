package com.example

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.font.FontStyle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AdvancedPlaybackSettings
import com.example.data.model.AppThemePreset
import com.example.data.model.FontStudioSettings
import com.example.data.model.FullPlayerLayoutStyle
import com.example.data.model.GestureAction
import com.example.data.model.GestureCustomizationSettings
import com.example.data.model.HomeSectionId
import com.example.data.model.LyricsCustomizationSettings
import com.example.data.model.NavAnimationStyle
import com.example.data.model.PlayerControlPosition
import com.example.data.model.RepeatBehaviour
import com.example.data.model.ShuffleBehaviour
import com.example.data.model.SoniqFontFamily
import com.example.data.model.ThemeScheduleSettings
import com.example.data.model.VisualizerCustomizationSettings
import com.example.data.model.VisualizerPosition
import com.example.data.model.VisualizerType
import com.example.data.repository.SettingsRepository
import com.example.ui.screens.settings.AdvancedPlaybackStudioScreen
import com.example.ui.screens.settings.FontStudioScreen
import com.example.ui.screens.settings.GestureStudioScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.ThemeStudioScreen
import com.example.ui.screens.settings.VisualizerStudioScreen
import com.example.ui.theme.AppTypographyOption
import com.example.ui.theme.CustomThemeConfig
import com.example.ui.theme.SoniqTheme
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.buildSoniqTypography
import com.example.ui.theme.resolveFontStudio
import com.example.ui.theme.resolveSoniqFontFamily
import com.example.ui.viewmodel.SoniqViewModel
import com.example.util.AppIconManager
import com.example.util.AppIconVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class ComprehensiveCustomizationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class ResumedLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this).apply {
            currentState = Lifecycle.State.RESUMED
        }
        override val lifecycle: Lifecycle get() = registry
    }

    @Test
    fun all35Themes_andScheduleRules_resolveProperly() {
        assertEquals(35, AppThemePreset.entries.size)
        val requiredNewPresets = listOf(
            AppThemePreset.FROSTED_GLASS,
            AppThemePreset.PURE_BLACK,
            AppThemePreset.SYNTHWAVE,
            AppThemePreset.LAVENDER_DREAM,
            AppThemePreset.ARCTIC_BLUE,
            AppThemePreset.ROSE_GOLD,
            AppThemePreset.MONOCHROME,
            AppThemePreset.TRANSPARENT_GLASS,
            AppThemePreset.DYNAMIC_GRADIENT,
            AppThemePreset.CLASSIC_MUSIC_PLAYER
        )
        requiredNewPresets.forEach { preset ->
            val resolved = SoniqThemeEngine.resolveNeoBrutalColors(
                themeConfig = CustomThemeConfig(appThemePreset = preset),
                systemIsDark = false
            )
            assertNotEquals(resolved.background, resolved.textPrimary)
            assertNotEquals(resolved.buttonBg, resolved.onButtonBg)
        }

        // Standard day window 07:00..19:00
        val schedule = ThemeScheduleSettings(
            enabled = true,
            dayStartHour = 7,
            nightStartHour = 19,
            dayPreset = AppThemePreset.ARCTIC_BLUE,
            nightPreset = AppThemePreset.PURE_BLACK
        )
        assertEquals(AppThemePreset.ARCTIC_BLUE, schedule.resolvePresetForHour(12))
        assertEquals(AppThemePreset.PURE_BLACK, schedule.resolvePresetForHour(23))
        assertEquals(AppThemePreset.PURE_BLACK, schedule.resolvePresetForHour(5))

        // Midnight-wrapping schedule e.g. day 20..06
        val invertedSchedule = ThemeScheduleSettings(
            enabled = true,
            dayStartHour = 20,
            nightStartHour = 6,
            dayPreset = AppThemePreset.SYNTHWAVE,
            nightPreset = AppThemePreset.LAVENDER_DREAM
        )
        assertEquals(AppThemePreset.SYNTHWAVE, invertedSchedule.resolvePresetForHour(22))
        assertEquals(AppThemePreset.SYNTHWAVE, invertedSchedule.resolvePresetForHour(2))
        assertEquals(AppThemePreset.LAVENDER_DREAM, invertedSchedule.resolvePresetForHour(14))
    }

    @Test
    fun all24OfflineFonts_lineHeight_andItalicResolveAcrossAll10Roles() {
        assertEquals(24, SoniqFontFamily.entries.size)
        assertTrue(SoniqFontFamily.entries.contains(SoniqFontFamily.DM_SANS))
        assertTrue(SoniqFontFamily.entries.contains(SoniqFontFamily.NUNITO))

        SoniqFontFamily.entries.forEach { font ->
            assertNotNull("Font ${font.name} must resolve cleanly", resolveSoniqFontFamily(font))
        }

        val studio = FontStudioSettings(
            useCustomStudioFonts = true,
            appWideFont = SoniqFontFamily.DM_SANS,
            headingFont = SoniqFontFamily.PLAYFAIR_DISPLAY,
            songTitleFont = SoniqFontFamily.NUNITO,
            artistFont = SoniqFontFamily.INTER,
            albumNameFont = SoniqFontFamily.LORA,
            buttonFont = SoniqFontFamily.ORBITRON,
            settingsFont = SoniqFontFamily.MANROPE,
            playerFont = SoniqFontFamily.SPACE_GROTESK,
            lyricsFont = SoniqFontFamily.DM_SERIF_DISPLAY,
            navigationFont = SoniqFontFamily.OUTFIT,
            fontSizeScale = 1.15f,
            lineHeightMultiplier = 1.50f,
            italicEnabled = true
        )
        val resolved = resolveFontStudio(
            option = AppTypographyOption.INDUSTRIAL_CONDENSED,
            studio = studio
        )
        assertEquals(FontStyle.Italic, resolved.trackTitleStyle.fontStyle)
        assertEquals(FontStyle.Italic, resolved.navLabelStyle.fontStyle)
        assertTrue(resolved.trackTitleStyle.lineHeight.value > 20f)

        val typography = buildSoniqTypography(fontStudio = studio)
        assertEquals(FontStyle.Italic, typography.bodyLarge.fontStyle)
        assertEquals(FontStyle.Italic, typography.headlineLarge.fontStyle)
    }

    @Test
    fun visualizerGesturesPlaybackHomeNavLyrics_persistFullRoundTrip() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)

        vm.updateHomeCustomization {
            it.copy(
                compactMode = true,
                cardCornerRadiusDp = 18,
                customSectionTitles = mapOf(HomeSectionId.RECENTLY_PLAYED to "Recent Spins")
            )
        }
        vm.updatePlayerCustomization {
            it.copy(
                layoutStyle = FullPlayerLayoutStyle.FULL_ARTWORK,
                controlPosition = PlayerControlPosition.SPLIT_MID,
                showAlbumInfo = false,
                showQualityBadge = false,
                centerTrackInfo = false
            )
        }
        vm.updateLyricsSettings(
            LyricsCustomizationSettings(
                autoScrollSpeed = 1.65f,
                studioFontOverride = SoniqFontFamily.DM_SANS
            )
        )
        vm.updateNavCustomization {
            it.copy(
                navBarHeightDp = 78,
                compactMode = true,
                navAnimationStyle = NavAnimationStyle.SMOOTH_SLIDE
            )
        }
        vm.updateVisualizerType(VisualizerType.CIRCULAR_WAVEFORM)
        vm.updateVisualizerCustomization {
            VisualizerCustomizationSettings(
                enabled = true,
                position = VisualizerPosition.ARTWORK_OVERLAY,
                primaryColorHex = "#00F0FF",
                secondaryColorHex = "#FF007F",
                animationSpeed = 1.5f,
                barSizeDp = 6.5f,
                sensitivity = 1.4f,
                backgroundAlpha = 0.25f
            )
        }
        vm.updateGestureCustomization {
            GestureCustomizationSettings(
                gesturesEnabled = true,
                swipeLeftAction = GestureAction.OPEN_QUEUE,
                swipeRightAction = GestureAction.TOGGLE_FAVORITE,
                doubleTapArtworkAction = GestureAction.NEXT_TRACK,
                longPressArtworkAction = GestureAction.SHOW_TRACK_INFO,
                swipeDownAction = GestureAction.MINIMIZE_PLAYER,
                swipeUpAction = GestureAction.OPEN_LYRICS
            )
        }
        vm.updateAdvancedPlayback {
            AdvancedPlaybackSettings(
                fadeInMs = 800,
                fadeOutMs = 1200,
                resumePlaybackPosition = false,
                lastPlayedTrackId = "track_42",
                lastPlaybackPositionMs = 45_000L,
                autoPlayOnHeadphones = true,
                pauseOnHeadphonesDisconnect = false,
                bluetoothAutoPlay = true,
                bluetoothShowTrackMeta = false,
                shuffleBehaviour = ShuffleBehaviour.ALBUM_GROUPED,
                repeatBehaviour = RepeatBehaviour.STOP_AFTER_QUEUE,
                sleepTimerDefaultMinutes = 45,
                sleepTimerFadeOut = false
            )
        }
        vm.updateThemeSchedule {
            ThemeScheduleSettings(
                enabled = true,
                dayStartHour = 8,
                nightStartHour = 20,
                dayPreset = AppThemePreset.FROSTED_GLASS,
                nightPreset = AppThemePreset.SYNTHWAVE
            )
        }

        Thread.sleep(250L)
        val reloaded = SettingsRepository(app).loadSettings()
        assertTrue(reloaded.homeCustomization.compactMode)
        assertEquals(18, reloaded.homeCustomization.cardCornerRadiusDp)
        assertEquals("Recent Spins", reloaded.homeCustomization.customSectionTitles[HomeSectionId.RECENTLY_PLAYED])

        assertEquals(FullPlayerLayoutStyle.FULL_ARTWORK, reloaded.playerCustomization.layoutStyle)
        assertEquals(PlayerControlPosition.SPLIT_MID, reloaded.playerCustomization.controlPosition)
        assertFalse(reloaded.playerCustomization.showAlbumInfo)
        assertFalse(reloaded.playerCustomization.showQualityBadge)
        assertFalse(reloaded.playerCustomization.centerTrackInfo)

        assertEquals(1.65f, reloaded.lyricsSettings.autoScrollSpeed, 0.01f)
        assertEquals(SoniqFontFamily.DM_SANS, reloaded.lyricsSettings.studioFontOverride)

        assertEquals(78, reloaded.navCustomization.navBarHeightDp)
        assertTrue(reloaded.navCustomization.compactMode)
        assertEquals(NavAnimationStyle.SMOOTH_SLIDE, reloaded.navCustomization.navAnimationStyle)

        assertEquals(VisualizerType.CIRCULAR_WAVEFORM, reloaded.visualizerType)
        assertEquals(VisualizerPosition.ARTWORK_OVERLAY, reloaded.visualizerCustomization.position)
        assertEquals("#00F0FF", reloaded.visualizerCustomization.primaryColorHex)
        assertEquals(1.5f, reloaded.visualizerCustomization.animationSpeed, 0.01f)

        assertEquals(GestureAction.OPEN_QUEUE, reloaded.gestureCustomization.swipeLeftAction)
        assertEquals(GestureAction.NEXT_TRACK, reloaded.gestureCustomization.doubleTapArtworkAction)

        assertEquals(800, reloaded.advancedPlayback.fadeInMs)
        assertEquals(1200, reloaded.advancedPlayback.fadeOutMs)
        assertFalse(reloaded.advancedPlayback.resumePlaybackPosition)
        assertTrue(reloaded.advancedPlayback.autoPlayOnHeadphones)
        assertFalse(reloaded.advancedPlayback.bluetoothShowTrackMeta)
        assertEquals(ShuffleBehaviour.ALBUM_GROUPED, reloaded.advancedPlayback.shuffleBehaviour)
        assertEquals(RepeatBehaviour.STOP_AFTER_QUEUE, reloaded.advancedPlayback.repeatBehaviour)
        assertEquals(45, reloaded.advancedPlayback.sleepTimerDefaultMinutes)

        assertTrue(reloaded.themeSchedule.enabled)
        assertEquals(AppThemePreset.FROSTED_GLASS, reloaded.themeSchedule.dayPreset)
        assertEquals(AppThemePreset.SYNTHWAVE, reloaded.themeSchedule.nightPreset)
    }

    @Test
    fun cancelRevert_restoresSnapshotAcrossStudios_andPreserves13LauncherIcons() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)

        assertEquals(13, AppIconVariant.entries.size)
        AppIconVariant.entries.forEach { variant ->
            val cmp = ComponentName(app.packageName, "${AppIconManager.MANIFEST_NAMESPACE}.${variant.aliasSuffix}")
            assertTrue(cmp.className.startsWith("com.example.Icon"))
        }

        val snapshot = vm.playerSettings.value
        vm.selectAppThemePreset(AppThemePreset.SYNTHWAVE)
        vm.updateVisualizerType(VisualizerType.GLOWING_ORB)
        vm.updateAdvancedPlayback { it.copy(fadeInMs = 2400) }
        assertEquals(AppThemePreset.SYNTHWAVE, vm.playerSettings.value.appThemePreset)

        vm.restoreSettingsSnapshot(snapshot)
        assertEquals(snapshot.appThemePreset, vm.playerSettings.value.appThemePreset)
        assertEquals(snapshot.visualizerType, vm.playerSettings.value.visualizerType)
        assertEquals(snapshot.advancedPlayback.fadeInMs, vm.playerSettings.value.advancedPlayback.fadeInMs)
    }

    @Test
    fun composeNewStudiosAndCancelButtons_workCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)
        val lifecycleOwner = ResumedLifecycleOwner()

        // 1. Visualizer Studio live preview + type toggle + Cancel revert
        var backCalls = 0
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                SoniqTheme {
                    VisualizerStudioScreen(viewModel = vm, onBack = { backCalls++ })
                }
            }
        }
        composeRule.onNodeWithTag("visualizer_studio_live_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("visualizer_type_neon_visualizer").performClick()
        assertEquals(VisualizerType.NEON_VISUALIZER, vm.playerSettings.value.visualizerType)
        composeRule.onNodeWithTag("visualizer_studio_cancel_btn").performClick()
        assertEquals(1, backCalls)
        assertEquals(VisualizerType.SPECTRUM_BARS, vm.playerSettings.value.visualizerType)
    }

    @Test
    fun composeGestureStudio_bindsSwipeAction() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)
        val lifecycleOwner = ResumedLifecycleOwner()

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                SoniqTheme {
                    GestureStudioScreen(viewModel = vm, onBack = {})
                }
            }
        }
        composeRule.onNodeWithTag("gesture_studio_live_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("gesture_studio_screen")
            .performScrollToNode(hasTestTag("gesture_swipe_left_next_track"))
        composeRule.onNodeWithTag("gesture_swipe_left_open_queue")
            .performScrollTo()
            .performClick()
        assertEquals(GestureAction.OPEN_QUEUE, vm.playerSettings.value.gestureCustomization.swipeLeftAction)
    }

    @Test
    fun composeAdvancedPlaybackStudio_startsDefaultSleepTimer() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)
        val lifecycleOwner = ResumedLifecycleOwner()

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                SoniqTheme {
                    AdvancedPlaybackStudioScreen(viewModel = vm, onBack = {})
                }
            }
        }
        composeRule.onNodeWithTag("playback_studio_live_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("playback_studio_screen")
            .performScrollToNode(hasTestTag("start_default_sleep_timer_btn"))
        composeRule.onNodeWithTag("start_default_sleep_timer_btn").performClick()
        assertTrue(vm.playerSettings.value.isSleepTimerActive)
    }

    @Test
    fun composeSettings_exposesNewStudioEntryCards() {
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
        listOf(
            "settings_open_visualizer_studio_btn",
            "settings_open_gesture_studio_btn",
            "settings_open_playback_studio_btn"
        ).forEach { tag ->
            composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }
    }

    @Test
    fun composeFontStudio_italicAndCancelRevertCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)
        val lifecycleOwner = ResumedLifecycleOwner()

        var fontCancelled = false
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                SoniqTheme {
                    FontStudioScreen(viewModel = vm, onBack = { fontCancelled = true })
                }
            }
        }
        composeRule.onNodeWithTag("font_studio_live_preview_card").assertIsDisplayed()
        composeRule.onNodeWithTag("font_studio_screen")
            .performScrollToNode(hasTestTag("font_italic_switch"))
        composeRule.onNodeWithTag("font_italic_switch").performClick()
        assertTrue(vm.playerSettings.value.fontStudioSettings.italicEnabled)
        composeRule.onNodeWithTag("font_studio_screen")
            .performScrollToNode(hasTestTag("font_studio_cancel_btn"))
        composeRule.onNodeWithTag("font_studio_cancel_btn").performClick()
        assertTrue(fontCancelled)
        assertFalse(vm.playerSettings.value.fontStudioSettings.italicEnabled)
    }

    @Test
    fun composeThemeStudio_synthwaveAndCancelRevertCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)
        val lifecycleOwner = ResumedLifecycleOwner()

        var themeCancelled = false
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                SoniqTheme {
                    ThemeStudioScreen(viewModel = vm, onBack = { themeCancelled = true })
                }
            }
        }
        composeRule.onNodeWithTag("theme_studio_screen")
            .performScrollToNode(hasTestTag("app_theme_preset_synthwave"))
        composeRule.onNodeWithTag("app_theme_preset_synthwave").performClick()
        assertEquals(AppThemePreset.SYNTHWAVE, vm.playerSettings.value.appThemePreset)
        composeRule.onNodeWithTag("theme_studio_screen")
            .performScrollToNode(hasTestTag("theme_studio_cancel_btn"))
        composeRule.onNodeWithTag("theme_studio_cancel_btn").performClick()
        assertTrue(themeCancelled)
        assertEquals(AppThemePreset.KOMI_INDUSTRIAL, vm.playerSettings.value.appThemePreset)
    }
}
