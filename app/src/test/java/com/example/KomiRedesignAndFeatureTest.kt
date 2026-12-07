package com.example

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Track
import com.example.ui.screens.library.LibraryScreen
import com.example.ui.screens.player.FullPlayerScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.theme.AppTypographyOption
import com.example.ui.theme.BackgroundThemeMode
import com.example.ui.theme.CustomThemeConfig
import com.example.ui.theme.SoniqTheme
import com.example.ui.theme.buildSoniqTypography
import com.example.ui.viewmodel.SoniqViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class KomiRedesignAndFeatureTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class TestLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this).apply {
            currentState = Lifecycle.State.RESUMED
        }
        override val lifecycle: Lifecycle = registry
    }

    @Test
    fun testTypographyOptionsBuildDistinctFontFamilies() {
        val condensed = buildSoniqTypography(AppTypographyOption.INDUSTRIAL_CONDENSED)
        val mono = buildSoniqTypography(AppTypographyOption.TECH_MONO)
        val geometric = buildSoniqTypography(AppTypographyOption.GEOMETRIC_SANS)
        val system = buildSoniqTypography(AppTypographyOption.SYSTEM_DEFAULT)

        assertTrue(condensed.displayLarge.fontFamily != mono.displayLarge.fontFamily)
        assertTrue(geometric.bodyMedium.fontFamily != system.bodyMedium.fontFamily)
        assertEquals(4, AppTypographyOption.entries.size)
    }

    @Test
    fun testProportionalMultiBandEqMappingToFiveHardwareBands() {
        val gains10Band = listOf(6f, 6f, 3f, 3f, 0f, 0f, -2f, -2f, 4f, 4f)
        val hardwareBandCount = 5
        val totalUi = gains10Band.size

        val hwDb = (0 until hardwareBandCount).map { hwBand ->
            val mapped = gains10Band.indices
                .filter { idx -> ((idx * hardwareBandCount) / totalUi).coerceIn(0, hardwareBandCount - 1) == hwBand }
                .map { gains10Band[it] }
            mapped.average().toFloat()
        }

        assertEquals(listOf(6f, 3f, 0f, -2f, 4f), hwDb)
    }

    @Test
    fun testSettingsScreenRemovesOriginIslandAndExposesKomiControls() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SoniqViewModel(app)

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides TestLifecycleOwner()) {
                SoniqTheme(
                    themeConfig = CustomThemeConfig(
                        backgroundMode = BackgroundThemeMode.SYSTEM_AUTO
                    )
                ) {
                    SettingsScreen(viewModel = viewModel)
                }
            }
        }

        composeRule.onNodeWithTag("settings_title_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("appearance_system_chip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("typography_option_industrial_condensed").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("custom_button_color_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("custom_icon_color_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_live_theme_preview").performScrollTo().assertIsDisplayed()

        // Expand Lyrics card and verify Auto-Display Verified Lyrics switch exists
        composeRule.onNodeWithTag("settings_lyrics_card").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("lyrics_auto_display_switch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.mainClock.advanceTimeBy(1000L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lyrics_auto_display_switch").performScrollTo()
        composeRule.onNodeWithTag("lyrics_auto_display_switch").assertExists()

        // Verify Origin Island / Dynamic Island card is completely absent from Settings
        assertTrue(composeRule.onAllNodesWithTag("device_compatibility_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Origin Island", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun testFullPlayerShowsAlbumNameControlsAndGatesAutoDisplayLyrics() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SoniqViewModel(app)
        val track = Track(
            id = "test_track_album_1",
            title = "Retro Drive",
            artist = "Komi Waves",
            album = "Industrial Tapes LP",
            durationMs = 210_000L,
            audioUrl = "",
            coverUrl = ""
        )

        viewModel.updateLyricsSettings { it.copy(autoDisplayLyrics = true) }
        viewModel.playSingleTrack(track)

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides TestLifecycleOwner()) {
                SoniqTheme {
                    FullPlayerScreen(
                        viewModel = viewModel,
                        onClose = {},
                        onOpenQueue = {},
                        onOpenEqualizer = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()

        // Even with autoDisplayLyrics = true, empty lyrics must NOT auto-open lyrics mode
        assertTrue(composeRule.onAllNodesWithTag("lyrics_back_btn").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("full_player_album_name").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("full_player_like_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("full_player_queue_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("full_player_eq_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("full_player_sleep_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("full_player_local_mix_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("full_player_lyrics_btn").performScrollTo().assertIsDisplayed()

        // Once verified timed lyrics are loaded, autoDisplayLyrics opens the Lyrics view automatically
        viewModel.importManualLyrics(
            track.id,
            "[00:05.00] Verified industrial echoes\n[00:12.00] Crystal clean waveform"
        )
        composeRule.waitUntil(timeoutMillis = 5000L) {
            viewModel.parsedLyrics.value.isNotEmpty() &&
                composeRule.onAllNodesWithTag("lyrics_back_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("lyrics_back_btn").assertIsDisplayed()
    }

    @Test
    fun testLibraryScreenHasRecentTabAndAllSongsSortControls() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SoniqViewModel(app)

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides TestLifecycleOwner()) {
                SoniqTheme {
                    LibraryScreen(viewModel = viewModel)
                }
            }
        }

        composeRule.onNodeWithTag("library_title_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("library_tab_recent").assertIsDisplayed()

        // Navigate to All Songs to confirm sort direction + sort menu buttons render
        composeRule.onNodeWithTag("library_tab_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_sort_direction_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("sort_menu_btn").assertIsDisplayed()
    }
}
