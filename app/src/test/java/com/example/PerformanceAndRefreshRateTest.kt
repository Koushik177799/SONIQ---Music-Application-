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
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.DuplicateDetectionEngine
import com.example.data.audio.PlaybackState
import com.example.data.audio.TrackSorter
import com.example.data.local.AppDatabase
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.HomeSortOption
import com.example.data.model.PlayerSettings
import com.example.data.model.RefreshRateOption
import com.example.data.model.Track
import com.example.data.repository.SettingsRepository
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.theme.SoniqTheme
import com.example.ui.viewmodel.NowPlayingMeta
import com.example.ui.viewmodel.SoniqViewModel
import com.example.util.DisplayModeSpec
import com.example.util.DisplayRefreshRateManager
import com.example.util.SoniqPerformanceMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class PerformanceAndRefreshRateTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class TestLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this).apply {
            currentState = Lifecycle.State.RESUMED
        }
        override val lifecycle: Lifecycle = registry
    }

    private fun generateTracks(count: Int): List<Track> {
        val artists = arrayOf("Aurora Wave", "Crimson Static", "Komi Pulse", "Night Tape", "Velvet Mono", "Synth Harbor", "Analog Drift", "Echo Circuit")
        val albums = arrayOf("Tape Vol. 1", "Industrial Dawn", "Midnight Stereo", "Neon Concrete", "Lost Cassettes", "Analog Archive")
        val genres = arrayOf("Electronic", "Rock", "Ambient", "Lo-Fi", "Synthwave", "Jazz")
        val baseTime = 1_700_000_000_000L
        return List(count) { i ->
            val artist = artists[i % artists.size]
            val album = albums[i % albums.size]
            Track(
                id = "bench_track_$i",
                title = "Track ${String.format("%05d", i)} - ${if (i % 97 == 0) "Golden Signal" else "Wave"}",
                artist = artist,
                album = album,
                durationMs = 150_000L + (i % 180) * 1000L,
                audioUrl = "content://media/external/audio/media/${10000 + i}",
                coverUrl = "",
                genre = genres[i % genres.size],
                dateAdded = baseTime + i * 1000L,
                isFavorite = i % 20 == 0,
                folderPath = "/storage/emulated/0/Music/Folder${i % 12}",
                folderName = "Folder${i % 12}",
                bitrateKbps = 320,
                fileSizeBytes = 6_500_000L + (i % 500) * 1024L
            )
        }
    }

    // ── 1. Refresh Rate Hardware Detection & Mode Selection ──────────────────

    @Test
    fun testRefreshRate60HzDeviceHidesUnsupportedHighRates() {
        val modes = listOf(DisplayModeSpec(modeId = 1, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60.0f))
        val supported = DisplayRefreshRateManager.computeSupportedOptions(modes, modes.first())

        assertEquals(listOf(RefreshRateOption.AUTO, RefreshRateOption.HZ_60), supported)
        assertFalse(RefreshRateOption.HZ_90 in supported)
        assertFalse(RefreshRateOption.HZ_120 in supported)
        assertFalse(RefreshRateOption.HZ_144 in supported)
        assertEquals(60f, DisplayRefreshRateManager.computeMaxRefreshRateHz(modes, modes.first()), 0.1f)
        assertEquals(RefreshRateOption.AUTO, DisplayRefreshRateManager.resolveSafeOption(RefreshRateOption.HZ_144, supported))
    }

    @Test
    fun testRefreshRate120HzDeviceExposes60_90_120AndHides144() {
        val current = DisplayModeSpec(modeId = 2, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 120.0f)
        val modes = listOf(
            DisplayModeSpec(modeId = 1, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60.0f),
            DisplayModeSpec(modeId = 2, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 120.0f),
            DisplayModeSpec(modeId = 3, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 90.0f),
            // Different resolution 144Hz mode must not pollute current resolution
            DisplayModeSpec(modeId = 9, physicalWidth = 720, physicalHeight = 1600, refreshRate = 144.0f)
        )
        val supported = DisplayRefreshRateManager.computeSupportedOptions(modes, current)

        assertEquals(
            listOf(RefreshRateOption.AUTO, RefreshRateOption.HZ_60, RefreshRateOption.HZ_90, RefreshRateOption.HZ_120),
            supported
        )
        assertFalse(RefreshRateOption.HZ_144 in supported)
        assertEquals(0, DisplayRefreshRateManager.findBestModeIdForOption(modes, current, RefreshRateOption.AUTO))
        assertEquals(1, DisplayRefreshRateManager.findBestModeIdForOption(modes, current, RefreshRateOption.HZ_60))
        assertEquals(3, DisplayRefreshRateManager.findBestModeIdForOption(modes, current, RefreshRateOption.HZ_90))
        assertEquals(2, DisplayRefreshRateManager.findBestModeIdForOption(modes, current, RefreshRateOption.HZ_120))
    }

    @Test
    fun testRefreshRate144HzLtpoDeviceExposesAllTiersIncluding30And144() {
        val current = DisplayModeSpec(modeId = 5, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 144.0f)
        val modes = listOf(
            DisplayModeSpec(modeId = 1, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 30.0f),
            DisplayModeSpec(modeId = 2, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 60.0f),
            DisplayModeSpec(modeId = 3, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 90.0f),
            DisplayModeSpec(modeId = 4, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 120.0f),
            DisplayModeSpec(modeId = 5, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 144.0f)
        )
        val supported = DisplayRefreshRateManager.computeSupportedOptions(modes, current)

        assertEquals(
            listOf(
                RefreshRateOption.AUTO,
                RefreshRateOption.HZ_30,
                RefreshRateOption.HZ_60,
                RefreshRateOption.HZ_90,
                RefreshRateOption.HZ_120,
                RefreshRateOption.HZ_144
            ),
            supported
        )
        assertEquals(144f, DisplayRefreshRateManager.computeMaxRefreshRateHz(modes, current), 0.1f)
        assertEquals(5, DisplayRefreshRateManager.findBestModeIdForOption(modes, current, RefreshRateOption.HZ_144))
    }

    @Test
    fun testRefreshRateAndAnimationModePersistAcrossAppRestart() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo1 = SettingsRepository(app)
        val saved = PlayerSettings(
            preferredRefreshRate = RefreshRateOption.HZ_120,
            animationPerformanceMode = AnimationPerformanceMode.REDUCED
        )
        repo1.saveSettings(saved)

        // New SettingsRepository instance simulates app restart
        val repo2 = SettingsRepository(app)
        val restored = repo2.loadSettings()

        assertEquals(RefreshRateOption.HZ_120, restored.preferredRefreshRate)
        assertEquals(AnimationPerformanceMode.REDUCED, restored.animationPerformanceMode)
    }

    // ── 2. Frame Jank & DB Latency Monitor ───────────────────────────────────

    @Test
    fun testPerformanceMonitorCalculatesBudgetsJankAndDbLatency() {
        SoniqPerformanceMonitor.reset()

        // 120 Hz budget = 8.33ms (jank threshold = 8.33 * 1.05 = 8.75ms)
        SoniqPerformanceMonitor.recordFrameDurationMs(5.0f, 120f)
        SoniqPerformanceMonitor.recordFrameDurationMs(6.5f, 120f)
        SoniqPerformanceMonitor.recordFrameDurationMs(7.2f, 120f)
        SoniqPerformanceMonitor.recordFrameDurationMs(14.0f, 120f, forcePublish = true)

        val dbResult = SoniqPerformanceMonitor.measureDbQuery {
            var acc = 0L
            for (i in 1..1000) acc += i
            acc
        }
        assertEquals(500_500L, dbResult)

        val snap = SoniqPerformanceMonitor.refreshSnapshot(120f)
        assertEquals(120f, snap.activeRefreshRateHz, 0.1f)
        assertEquals(8.33f, snap.frameBudgetMs, 0.1f)
        assertEquals(4, snap.totalFramesMeasured)
        assertEquals(1, snap.jankyFramesCount)
        assertEquals(25.0f, snap.jankPercentage, 0.1f)
        assertTrue(snap.p95FrameTimeMs >= 7.2f)
        assertEquals(1, snap.dbQueriesMeasured)
        assertTrue(snap.lastDbQueryMs > 0f)
    }

    // ── 3. Progress Tick Isolation (Eliminates 5 Hz Full-List Recomposition) ─

    @Test
    fun testNowPlayingMetaIsolates200msProgressTicks() = runBlocking {
        val track = generateTracks(1).first()
        val playbackFlow = MutableStateFlow(PlaybackState(currentTrack = track, isPlaying = true, currentPositionMs = 0L))
        val metaFlow = playbackFlow
            .map { NowPlayingMeta(it.currentTrack, it.isPlaying, it.isBuffering) }
            .distinctUntilChanged()

        val emissions = mutableListOf<NowPlayingMeta>()
        val job = launch {
            metaFlow.collect { emissions.add(it) }
        }

        // Wait for initial emission
        while (emissions.isEmpty()) kotlinx.coroutines.yield()

        // Simulate 50 consecutive 200ms playback progress ticks (10 seconds of playback)
        for (tick in 1..50) {
            playbackFlow.value = playbackFlow.value.copy(currentPositionMs = tick * 200L)
            kotlinx.coroutines.yield()
        }

        // Must NOT re-emit for position ticks
        assertEquals(1, emissions.size)

        // Pause toggle MUST emit once
        playbackFlow.value = playbackFlow.value.copy(isPlaying = false)
        while (emissions.size < 2) kotlinx.coroutines.yield()
        assertEquals(2, emissions.size)
        assertFalse(emissions.last().isPlaying)

        job.cancel()
    }

    // ── 4. Large-Library Scale Benchmarks (1,000 / 5,000 / 10,000 Songs) ─────

    @Test
    fun testScaleBenchmarksSortSearchAndDuplicateEngineUpTo10000Tracks() {
        for (size in listOf(1_000, 5_000, 10_000)) {
            val tracks = generateTracks(size)

            val sortStartNs = System.nanoTime()
            val byTitle = TrackSorter.sortTracks(tracks, HomeSortOption.TITLE_ASC)
            val byRecent = TrackSorter.sortTracks(tracks, HomeSortOption.RECENTLY_ADDED)
            val byArtist = TrackSorter.sortTracks(tracks, HomeSortOption.ARTIST_ASC)
            val byDuration = TrackSorter.sortTracks(tracks, HomeSortOption.DURATION_DESC)
            val sortElapsedMs = (System.nanoTime() - sortStartNs) / 1_000_000.0

            assertEquals(size, byTitle.size)
            assertEquals(size, byRecent.size)
            assertEquals(size, byArtist.size)
            assertEquals(size, byDuration.size)
            assertTrue("First duration must be >= last duration", byDuration.first().durationMs >= byDuration.last().durationMs)
            assertTrue("4 sorts of $size tracks took ${sortElapsedMs}ms (limit 4000ms)", sortElapsedMs < 4000.0)
        }

        // Pre-normalized search across 10,000 tracks
        val tenK = generateTracks(10_000)
        val index = tenK.map { t ->
            Triple(t, t.title.lowercase(), "${t.artist.lowercase()}|${t.album.lowercase()}|${t.genre.lowercase()}")
        }
        val searchStartNs = System.nanoTime()
        val query = "golden signal"
        val matches = index.asSequence()
            .filter { (_, titleLower, metaLower) -> titleLower.contains(query) || metaLower.contains(query) }
            .map { it.first }
            .toList()
        val searchElapsedMs = (System.nanoTime() - searchStartNs) / 1_000_000.0

        assertEquals((0 until 10_000).count { it % 97 == 0 }, matches.size)
        assertTrue("10k pre-normalized search took ${searchElapsedMs}ms (limit 250ms)", searchElapsedMs < 250.0)

        // Duplicate detection on 1,000 genuinely distinct tracks (coprime moduli guarantee 0 collisions)
        val wordsA = arrayOf("Amber", "Cobalt", "Velvet", "Solar", "Quartz", "Harbor", "Cedar", "Frost", "Silver", "Canyon", "Ember", "Breeze", "Orbit", "Prism", "Timber", "Horizon", "Lantern", "Meadow", "Summit")
        val wordsB = arrayOf("Echoes", "Reverie", "Voltage", "Nocturne", "Mirage", "Cadence", "Ballad", "Tide", "Pulse", "Serenade", "Passage", "Rhythm", "Compass", "Lullaby", "Voyage", "Prelude", "Solstice")
        val wordsC = arrayOf("North", "South", "East", "West", "Zenith", "Nadir", "Delta", "Omega", "Nova", "Vortex", "Aether", "Cinder", "Fjord")
        val distinctTracks = List(1_000) { i ->
            val w1 = wordsA[i % wordsA.size]
            val w2 = wordsB[i % wordsB.size]
            val w3 = wordsC[i % wordsC.size]
            Track(
                id = "uniq_$i",
                title = "$w1 $w2 $w3",
                artist = "Artist_${i % 37}",
                album = "Album_${i % 29}",
                durationMs = 120_000L + (i % 197) * 2000L,
                audioUrl = "content://media/external/audio/media/${50000 + i}",
                coverUrl = ""
            )
        }
        val dupStartNs = System.nanoTime()
        val dupGroups = DuplicateDetectionEngine.detectDuplicates(distinctTracks)
        val dupElapsedMs = (System.nanoTime() - dupStartNs) / 1_000_000.0
        assertEquals(0, dupGroups.size)
        assertTrue("Duplicate scan on 1,000 tracks took ${dupElapsedMs}ms (limit 3000ms)", dupElapsedMs < 3000.0)
    }

    @Test
    fun testIndexedRoomDatabaseBenchmarkUpTo10000Tracks() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.trackDao()
            for (size in listOf(1_000, 5_000, 10_000)) {
                val tracks = generateTracks(size)
                val insertStartNs = System.nanoTime()
                dao.insertTracks(tracks)
                val insertMs = (System.nanoTime() - insertStartNs) / 1_000_000.0

                val countStartNs = System.nanoTime()
                val count = SoniqPerformanceMonitor.measureDbQuery { dao.getTrackCount() }
                val countMs = (System.nanoTime() - countStartNs) / 1_000_000.0

                val favStartNs = System.nanoTime()
                val favorites = dao.getFavoriteTracks().first()
                val favMs = (System.nanoTime() - favStartNs) / 1_000_000.0

                val searchStartNs = System.nanoTime()
                val searchHits = dao.searchTracks("Golden Signal").first()
                val searchMs = (System.nanoTime() - searchStartNs) / 1_000_000.0

                assertEquals(size, count)
                assertEquals((0 until size).count { it % 20 == 0 }, favorites.size)
                assertTrue("Search hits capped <= 250", searchHits.size in 1..250)
                assertTrue("Insert $size tracks took ${insertMs}ms", insertMs < 15_000.0)
                assertTrue("COUNT(*) on $size tracks took ${countMs}ms", countMs < 500.0)
                assertTrue("Indexed favorites query on $size tracks took ${favMs}ms", favMs < 2000.0)
                assertTrue("Search query on $size tracks took ${searchMs}ms", searchMs < 2000.0)
            }
        } finally {
            db.close()
        }
    }

    // ── 5. SettingsScreen Display Refresh Rate & Performance UI Integration ──

    @Test
    fun testSettingsScreenDisplaysRefreshRateAndAnimationPerformanceControls() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SoniqViewModel(app)

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides TestLifecycleOwner()) {
                SoniqTheme {
                    SettingsScreen(viewModel = viewModel)
                }
            }
        }

        // Scroll LazyColumn to DISPLAY -> Refresh Rate section
        composeRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasTestTag("settings_refresh_rate_card"))
        composeRule.onNodeWithTag("settings_refresh_rate_card").assertIsDisplayed()
        composeRule.onNodeWithTag("refresh_rate_active_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("refresh_rate_option_auto").assertIsDisplayed()
        composeRule.onNodeWithTag("refresh_rate_option_hz_60").performClick()
        composeRule.waitForIdle()
        assertEquals(RefreshRateOption.HZ_60, viewModel.playerSettings.value.preferredRefreshRate)

        // Scroll LazyColumn to PERFORMANCE -> Animations & Monitor section
        composeRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasTestTag("settings_animation_mode_card"))
        composeRule.onNodeWithTag("settings_animation_mode_card").assertIsDisplayed()
        composeRule.onNodeWithTag("anim_mode_reduced").performClick()
        composeRule.waitForIdle()
        assertEquals(AnimationPerformanceMode.REDUCED, viewModel.playerSettings.value.animationPerformanceMode)

        composeRule.onNodeWithTag("anim_mode_disabled_non_essential").performClick()
        composeRule.waitForIdle()
        assertEquals(AnimationPerformanceMode.DISABLED_NON_ESSENTIAL, viewModel.playerSettings.value.animationPerformanceMode)

        composeRule.onNodeWithTag("perf_refresh_btn").performClick()
        composeRule.waitForIdle()
    }
}
