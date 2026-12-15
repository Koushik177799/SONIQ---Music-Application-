package com.example

import android.app.Application
import android.content.pm.PackageManager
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
import com.example.data.model.AppThemePreset
import com.example.data.model.CustomAppIcon
import com.example.data.model.CustomThemeStudioData
import com.example.data.model.FontRoleTarget
import com.example.data.model.FontStudioSettings
import com.example.data.model.FontWeightPreset
import com.example.data.model.PlayerSettings
import com.example.data.model.SoniqFontFamily
import com.example.data.model.ThemeCategory
import com.example.data.model.ThemeColorSlot
import com.example.data.model.Track
import com.example.data.repository.SettingsRepository
import com.example.ui.screens.settings.FontStudioScreen
import com.example.ui.screens.settings.IconsPersonalizationScreen
import com.example.ui.theme.AppTypographyOption
import com.example.ui.theme.CustomThemeConfig
import com.example.ui.theme.SoniqTheme
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.resolveFontStudio
import com.example.ui.theme.resolveSoniqFontFamily
import com.example.ui.viewmodel.SoniqViewModel
import com.example.util.AppIconManager
import com.example.util.AppIconVariant
import com.example.util.SoniqPerformanceMonitor
import org.junit.Assert.assertEquals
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
class AppIconFontAndBenchmarkTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class ResumedLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this).apply {
            currentState = Lifecycle.State.RESUMED
        }
        override val lifecycle: Lifecycle get() = registry
    }

    @Test
    fun appIconManager_switchesAll13AliasesSafelyAndKeepsMainActivityEnabled() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val pm = context.packageManager

        assertEquals(13, AppIconVariant.entries.size)
        assertEquals(13, CustomAppIcon.entries.size)

        // Verify bidirectional mapping across all 13 icon variants
        AppIconVariant.entries.forEach { variant ->
            val model = variant.toCustomAppIcon()
            assertEquals(variant, AppIconVariant.fromCustomAppIcon(model))
        }

        val mainComp = AppIconManager.mainActivityComponent(context)
        assertEquals("com.example.MainActivity", mainComp.className)

        // Switch sequentially through every single one of the 13 launcher icons
        AppIconVariant.entries.forEach { target ->
            val result = AppIconManager.applyIcon(context, target)
            assertTrue("Expected icon switch success for ${target.name}: ${result.message}", result.success)
            assertEquals(target, result.appliedVariant)
            assertEquals("com.example.${target.aliasSuffix}", result.verifiedComponentClass)

            // MainActivity MUST never be disabled
            val mainState = pm.getComponentEnabledSetting(mainComp)
            assertNotEquals(
                "MainActivity must stay enabled after switching to ${target.name}",
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                mainState
            )

            // ONLY the target alias is ENABLED; all 12 other aliases are DISABLED
            AppIconVariant.entries.forEach { candidate ->
                val state = pm.getComponentEnabledSetting(AppIconManager.componentNameFor(context, candidate))
                if (candidate == target) {
                    assertEquals(
                        "Target alias ${candidate.aliasSuffix} must be ENABLED",
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        state
                    )
                } else {
                    assertEquals(
                        "Non-target alias ${candidate.aliasSuffix} must be DISABLED when ${target.name} is active",
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        state
                    )
                }
            }

            assertEquals(target, AppIconManager.getActiveIconVariant(context))
        }

        // Restore Original SONIQ
        val restored = AppIconManager.applyIcon(context, AppIconVariant.ORIGINAL_SONIQ)
        assertTrue(restored.success)
        assertEquals(AppIconVariant.ORIGINAL_SONIQ, AppIconManager.getActiveIconVariant(context))
    }

    @Test
    fun all22OfflineFonts_resolvePersistAndRoundTripViaProfiles() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = SettingsRepository(app)

        assertEquals(22, SoniqFontFamily.entries.size)
        SoniqFontFamily.entries.forEach { font ->
            assertNotNull("Font ${font.name} must resolve a Compose FontFamily", resolveSoniqFontFamily(font))
        }

        val customStudio = FontStudioSettings(
            useCustomStudioFonts = true,
            appWideFont = SoniqFontFamily.INTER,
            headingFont = SoniqFontFamily.PLAYFAIR_DISPLAY,
            songTitleFont = SoniqFontFamily.POPPINS,
            artistFont = SoniqFontFamily.MANROPE,
            playerFont = SoniqFontFamily.ORBITRON,
            lyricsFont = SoniqFontFamily.LORA,
            navigationFont = SoniqFontFamily.SPACE_GROTESK,
            fontWeight = FontWeightPreset.SEMI_BOLD,
            fontSizeScale = 1.12f,
            letterSpacingSp = 0.6f
        )

        val resolved = resolveFontStudio(AppTypographyOption.INDUSTRIAL_CONDENSED, customStudio)
        assertEquals(resolveSoniqFontFamily(SoniqFontFamily.INTER), resolved.appWideFamily)
        assertEquals(resolveSoniqFontFamily(SoniqFontFamily.PLAYFAIR_DISPLAY), resolved.headingFamily)
        assertEquals(resolveSoniqFontFamily(SoniqFontFamily.POPPINS), resolved.songTitleFamily)
        assertEquals(resolveSoniqFontFamily(SoniqFontFamily.MANROPE), resolved.artistFamily)
        assertEquals(resolveSoniqFontFamily(SoniqFontFamily.ORBITRON), resolved.playerFamily)
        assertEquals(resolveSoniqFontFamily(SoniqFontFamily.LORA), resolved.lyricsFamily)
        assertEquals(resolveSoniqFontFamily(SoniqFontFamily.SPACE_GROTESK), resolved.navigationFamily)

        // Verify per-role helper and applyFontToAll
        val updatedRole = customStudio.withFontForRole(FontRoleTarget.LYRICS, SoniqFontFamily.MERRIWEATHER)
        assertEquals(SoniqFontFamily.MERRIWEATHER, updatedRole.getFontForRole(FontRoleTarget.LYRICS))
        val uniform = customStudio.applyFontToAll(SoniqFontFamily.OUTFIT)
        FontRoleTarget.entries.forEach { role ->
            assertEquals(SoniqFontFamily.OUTFIT, uniform.getFontForRole(role))
        }

        // Persist across cold SettingsRepository restart
        repo.saveSettings(PlayerSettings(fontStudioSettings = customStudio))
        val reloaded = SettingsRepository(app).loadSettings().fontStudioSettings
        assertTrue(reloaded.useCustomStudioFonts)
        assertEquals(SoniqFontFamily.INTER, reloaded.appWideFont)
        assertEquals(SoniqFontFamily.PLAYFAIR_DISPLAY, reloaded.headingFont)
        assertEquals(SoniqFontFamily.POPPINS, reloaded.songTitleFont)
        assertEquals(SoniqFontFamily.MANROPE, reloaded.artistFont)
        assertEquals(SoniqFontFamily.ORBITRON, reloaded.playerFont)
        assertEquals(SoniqFontFamily.LORA, reloaded.lyricsFont)
        assertEquals(SoniqFontFamily.SPACE_GROTESK, reloaded.navigationFont)
        assertEquals(FontWeightPreset.SEMI_BOLD, reloaded.fontWeight)
        assertEquals(1.12f, reloaded.fontSizeScale, 0.01f)
        assertEquals(0.6f, reloaded.letterSpacingSp, 0.01f)

        // Verify ViewModel export/import JSON round-trip preserves FontStudioSettings
        val vm = SoniqViewModel(app)
        vm.updateFontStudioSettings { customStudio }
        val json = vm.exportCurrentCustomizationJson()
        vm.resetFontStudio()
        assertEquals(SoniqFontFamily.OSWALD, vm.playerSettings.value.fontStudioSettings.headingFont)
        assertTrue(vm.importCustomizationFromJson(json))
        assertEquals(SoniqFontFamily.PLAYFAIR_DISPLAY, vm.playerSettings.value.fontStudioSettings.headingFont)
        assertEquals(SoniqFontFamily.ORBITRON, vm.playerSettings.value.fontStudioSettings.playerFont)
    }

    @Test
    fun all25ThemesAndNavBarColorSlot_resolveAndPersistCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        assertEquals(25, AppThemePreset.entries.size)
        assertEquals(14, ThemeColorSlot.entries.size)

        // Ensure every category has at least one theme preset
        ThemeCategory.entries.forEach { cat ->
            assertTrue(
                "Category ${cat.name} must contain at least one AppThemePreset",
                AppThemePreset.entries.any { it.category == cat }
            )
        }

        val custom = CustomThemeStudioData(id = "nav_test", name = "Nav Bar Test")
            .withSlotHex(ThemeColorSlot.NAV_BAR, "#121826")
        val resolved = SoniqThemeEngine.resolveNeoBrutalColors(
            themeConfig = CustomThemeConfig(
                appThemePreset = AppThemePreset.CUSTOM_THEME,
                customStudioTheme = custom
            ),
            systemIsDark = true
        )
        assertEquals(SoniqThemeEngine.parseHexColorOrNull("#121826"), resolved.navBarBg)

        val repo = SettingsRepository(app)
        repo.saveSettings(
            PlayerSettings(
                appThemePreset = AppThemePreset.CUSTOM_THEME,
                activeCustomTheme = custom
            )
        )
        assertEquals("#121826", SettingsRepository(app).loadSettings().activeCustomTheme.navBarHex)
    }

    @Test
    fun fontStudioAndAppIconScreens_renderPreviewAndApply() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)
        val lifecycleOwner = ResumedLifecycleOwner()

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                SoniqTheme {
                    FontStudioScreen(viewModel = vm, onBack = {})
                }
            }
        }
        composeRule.onNodeWithTag("font_studio_live_preview_card").assertIsDisplayed()
        composeRule.onNodeWithTag("font_studio_screen")
            .performScrollToNode(hasTestTag("font_card_orbitron"))
        composeRule.onNodeWithTag("font_card_orbitron").performClick()
        assertTrue(vm.playerSettings.value.fontStudioSettings.useCustomStudioFonts)
        assertEquals(SoniqFontFamily.ORBITRON, vm.playerSettings.value.fontStudioSettings.appWideFont)
    }

    @Test
    fun iconsPersonalizationScreen_previewsBeforeApplyAndSwitchesRealAlias() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SoniqViewModel(app)
        val lifecycleOwner = ResumedLifecycleOwner()

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                SoniqTheme {
                    IconsPersonalizationScreen(viewModel = vm, onBack = {})
                }
            }
        }

        // Selecting a card previews it WITHOUT immediately switching PackageManager
        composeRule.onNodeWithTag("icons_personalization_screen")
            .performScrollToNode(hasTestTag("launcher_icon_neon_cyber"))
        composeRule.onNodeWithTag("launcher_icon_neon_cyber").performClick()
        assertEquals(CustomAppIcon.ORIGINAL_SONIQ, vm.playerSettings.value.appIcon)

        // Clicking explicit Apply switches the real alias & persists
        composeRule.onNodeWithTag("icons_personalization_screen")
            .performScrollToNode(hasTestTag("apply_launcher_icon_btn"))
        composeRule.onNodeWithTag("apply_launcher_icon_btn").performClick()
        assertEquals(CustomAppIcon.NEON_CYBER, vm.playerSettings.value.appIcon)
        assertEquals(AppIconVariant.NEON_CYBER, AppIconManager.getActiveIconVariant(app))

        // Restore Original button resets cleanly
        composeRule.onNodeWithTag("icons_personalization_screen")
            .performScrollToNode(hasTestTag("restore_original_icon_btn"))
        composeRule.onNodeWithTag("restore_original_icon_btn").performClick()
        assertEquals(CustomAppIcon.ORIGINAL_SONIQ, vm.playerSettings.value.appIcon)
        assertEquals(AppIconVariant.ORIGINAL_SONIQ, AppIconManager.getActiveIconVariant(app))
    }

    @Test
    fun performanceMonitor_skipsPeriodicEmissionWhenNoSubscribers() {
        SoniqPerformanceMonitor.reset()
        assertEquals(0, SoniqPerformanceMonitor.metrics.value.totalFramesMeasured)

        // With 0 collectors subscribed, recording 200 frames must NOT publish snapshots
        repeat(200) {
            SoniqPerformanceMonitor.recordFrameDurationMs(durationMs = 7.5f, activeRefreshRateHz = 120f, forcePublish = false)
        }
        assertEquals(
            "Zero-subscriber monitor must skip StateFlow snapshot emissions while scrolling",
            0,
            SoniqPerformanceMonitor.metrics.value.totalFramesMeasured
        )

        // Explicit refreshSnapshot publishes accumulated telemetry immediately on demand
        val snap = SoniqPerformanceMonitor.refreshSnapshot(120f)
        assertEquals(200, snap.totalFramesMeasured)
        assertEquals(0, snap.jankyFramesCount)
        assertTrue(snap.maxHeapMb >= 1)
    }

    @Test
    fun benchmark10000Tracks_indexSortFilterSearchAndGroupingTimings() {
        val genres = arrayOf("Rock", "Romance", "Relax", "Feel Good", "Party", "Jazz", "Electronic", "Lo-Fi")
        val tracks = ArrayList<Track>(10_000)
        for (i in 0 until 10_000) {
            val artistIdx = i % 200
            val albumIdx = i % 500
            val folderIdx = i % 50
            val genre = genres[i % genres.size]
            tracks.add(
                Track(
                    id = "track_$i",
                    title = "Signal Track ${9999 - i} ($genre Mix)",
                    artist = "Artist_${artistIdx.toString().padStart(3, '0')}",
                    album = "Album_${albumIdx.toString().padStart(3, '0')}",
                    durationMs = 150_000L + (i % 180) * 1000L,
                    audioUrl = "content://media/external/audio/media/$i",
                    coverUrl = "content://media/external/audio/albumart/$albumIdx",
                    genre = genre,
                    dateAdded = 1_700_000_000_000L + i * 1000L,
                    folderPath = "/storage/emulated/0/Music/Folder_$folderIdx",
                    folderName = "Folder_$folderIdx"
                )
            )
        }

        // 1. O(1) trackByIdMap build (off-Main in SoniqViewModel)
        val t0 = System.nanoTime()
        val idMap = tracks.associateBy { it.id }
        val mapMs = (System.nanoTime() - t0) / 1_000_000.0

        // 2. Case-insensitive Title sort (off-Main in SoniqViewModel.sortedLibraryAllTracks)
        val t1 = System.nanoTime()
        val sortedByTitle = tracks.sortedWith(compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.title })
        val titleSortMs = (System.nanoTime() - t1) / 1_000_000.0

        // 3. Mood category filter (off-Main in SoniqViewModel.filteredHomeTracks)
        val t2 = System.nanoTime()
        val rockTracks = tracks.filter {
            it.genre.contains("rock", ignoreCase = true) ||
                it.title.contains("rock", ignoreCase = true)
        }
        val filterMs = (System.nanoTime() - t2) / 1_000_000.0

        // 4. Full-library substring search
        val t3 = System.nanoTime()
        val query = "artist_042"
        val searchHits = tracks.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
        }
        val searchMs = (System.nanoTime() - t3) / 1_000_000.0

        // 5. Album grouping
        val t4 = System.nanoTime()
        val albums = tracks.groupBy { it.album }
        val groupMs = (System.nanoTime() - t4) / 1_000_000.0

        println(
            "SONIQ_10K_BENCHMARK: count=${tracks.size}, " +
                "trackByIdMap=${"%.2f".format(mapMs)}ms, " +
                "titleSort=${"%.2f".format(titleSortMs)}ms, " +
                "moodFilter=${"%.2f".format(filterMs)}ms, " +
                "search=${"%.2f".format(searchMs)}ms, " +
                "albumGroup=${"%.2f".format(groupMs)}ms"
        )

        assertEquals(10_000, idMap.size)
        assertEquals(10_000, sortedByTitle.size)
        assertEquals(1250, rockTracks.size)
        assertEquals(50, searchHits.size)
        assertEquals(500, albums.size)
        // Guard against severe regressions while allowing JVM cold-JIT variance
        assertTrue("10k map build took too long: ${mapMs}ms", mapMs < 1000.0)
        assertTrue("10k title sort took too long: ${titleSortMs}ms", titleSortMs < 1500.0)
        assertTrue("10k filter took too long: ${filterMs}ms", filterMs < 1000.0)
        assertTrue("10k search took too long: ${searchMs}ms", searchMs < 1000.0)
        assertTrue("10k album group took too long: ${groupMs}ms", groupMs < 1000.0)
    }
}
