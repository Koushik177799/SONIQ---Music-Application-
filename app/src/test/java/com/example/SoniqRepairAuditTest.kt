package com.example

import android.app.Application
import android.content.ClipDescription
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.AlbumArtworkManager
import com.example.data.local.AppDatabase
import com.example.data.model.AppUpdateInfo
import com.example.data.model.Playlist
import com.example.data.model.PlayerSettings
import com.example.data.model.RepeatBehaviour
import com.example.data.model.Track
import com.example.data.model.UpdateCheckState
import com.example.data.repository.SettingsRepository
import com.example.data.repository.UpdateRepository
import com.example.data.service.MusicPlaybackService
import com.example.ui.screens.library.PlaylistDetailScreen
import com.example.ui.theme.SoniqTheme
import com.example.ui.viewmodel.SoniqViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class SoniqRepairAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class TestLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this).apply {
            currentState = Lifecycle.State.RESUMED
        }
        override val lifecycle: Lifecycle = registry
    }

    @Test
    fun testAppDatabaseSingletonAndMigration4To5() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val dbA = AppDatabase.getInstance(context)
        val dbB = AppDatabase.getInstance(context)
        assertSame("AppDatabase.getInstance must return singleton instance", dbA, dbB)

        val dbName = "soniq_migration_4_5_test.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(4) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tracks (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        artist TEXT NOT NULL,
                        albumArtist TEXT NOT NULL,
                        album TEXT NOT NULL,
                        durationMs INTEGER NOT NULL,
                        audioUrl TEXT NOT NULL,
                        coverUrl TEXT NOT NULL,
                        genre TEXT NOT NULL,
                        releaseYear INTEGER NOT NULL,
                        trackNumber INTEGER NOT NULL,
                        bitrateKbps INTEGER NOT NULL,
                        sampleRateHz INTEGER NOT NULL,
                        bitDepth INTEGER NOT NULL,
                        fileFormat TEXT NOT NULL,
                        fileSizeBytes INTEGER NOT NULL,
                        folderPath TEXT NOT NULL,
                        dateAddedSeconds INTEGER NOT NULL,
                        isFavorite INTEGER NOT NULL,
                        isDownloaded INTEGER NOT NULL,
                        localFilePath TEXT,
                        playCount INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        try {
            val db = helper.writableDatabase
            db.execSQL(
                """
                INSERT INTO tracks (
                    id, title, artist, albumArtist, album, durationMs, audioUrl, coverUrl,
                    genre, releaseYear, trackNumber, bitrateKbps, sampleRateHz, bitDepth,
                    fileFormat, fileSizeBytes, folderPath, dateAddedSeconds, isFavorite,
                    isDownloaded, localFilePath, playCount
                ) VALUES (
                    'legacy_1', 'Test Track', 'Test Artist', 'Test Artist', 'Test Album',
                    180000, '/music/test.mp3', '', 'Rock', 2024, 1, 320, 44100, 16,
                    'MP3', 4096000, 'Music', 1700000000, 1, 1, '/music/test.mp3', 5
                )
                """.trimIndent()
            )

            AppDatabase.MIGRATION_4_5.migrate(db)

            val cursor = db.query("SELECT id, title, albumId, playCount FROM tracks WHERE id = 'legacy_1'")
            cursor.use {
                assertTrue("Legacy track row must survive migration 4->5", it.moveToFirst())
                assertEquals("Test Track", it.getString(it.getColumnIndexOrThrow("title")))
                assertEquals(-1L, it.getLong(it.getColumnIndexOrThrow("albumId")))
                assertEquals(5, it.getInt(it.getColumnIndexOrThrow("playCount")))
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun testSettingsRepositoryPersistsEqualizerAndSurroundState() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val repo = SettingsRepository(context)
        val customGains = listOf(5.5f, 4.0f, 2.0f, 0f, -1.5f, -2.0f, 1.0f, 3.5f, 4.5f, 6.0f)

        val saved = PlayerSettings(
            isEqEnabled = false,
            eqBandGains = customGains,
            activePresetName = "Studio Warm",
            isVirtualSurroundEnabled = false
        )
        repo.saveSettings(saved)

        val loaded = repo.loadSettings()
        assertFalse(loaded.isEqEnabled)
        assertEquals("Studio Warm", loaded.activePresetName)
        assertFalse(loaded.isVirtualSurroundEnabled)
        assertEquals(customGains.size, loaded.eqBandGains.size)
        customGains.forEachIndexed { idx, expected ->
            assertEquals("Band $idx gain mismatch", expected, loaded.eqBandGains[idx], 0.001f)
        }
    }

    @Test
    fun testArtworkCacheClearSelfHealingAndValidation() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val cacheDir = File(context.cacheDir, "artwork_cache").apply { mkdirs() }
        val deletedCacheFile = File(cacheDir, "track_heal_1.jpg")
        deletedCacheFile.writeBytes(byteArrayOf(10, 20, 30, 40))
        val cachedUri = Uri.fromFile(deletedCacheFile).toString()

        assertTrue(AlbumArtworkManager.isArtworkCacheUri(cachedUri))
        assertTrue(AlbumArtworkManager.isArtworkUriAccessible(cachedUri))

        // Simulate OS clearing cacheDir
        assertTrue(deletedCacheFile.delete())
        assertFalse(AlbumArtworkManager.isArtworkUriAccessible(cachedUri))

        // Create a valid local cover.jpg in the same folder to verify folder-based recovery
        val albumFolder = File(context.filesDir, "test_heal_album").apply { mkdirs() }
        val audioFile = File(albumFolder, "song.mp3").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val folderCover = File(albumFolder, "cover.jpg").apply {
            val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
            outputStream().use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 90, out) }
            bmp.recycle()
        }

        try {
            val staleTrack = Track(
                id = "heal_track_1",
                title = "Healed Song",
                artist = "Artist",
                album = "Healed Album",
                albumId = -1L,
                durationMs = 120_000L,
                audioUrl = audioFile.absolutePath,
                coverUrl = cachedUri,
                localFilePath = audioFile.absolutePath
            )
            val rehydrated = AlbumArtworkManager.rehydrateTrackArtwork(context, staleTrack)
            assertTrue("Rehydrated artwork must resolve local folder cover when cache was deleted", rehydrated.isNotBlank())
            assertTrue(AlbumArtworkManager.isArtworkUriAccessible(rehydrated))

            // Unreadable image URI must return null cleanly without throwing or returning stale file URI
            val invalidSave = AlbumArtworkManager.saveCustomTrackArtwork(
                context = context,
                trackId = "heal_track_1",
                sourceUri = Uri.fromFile(File(albumFolder, "missing_image.png"))
            )
            assertNull(invalidSave)
        } finally {
            audioFile.delete()
            folderCover.delete()
            albumFolder.deleteRecursively()
        }
    }

    @Test
    fun testUpdateRepositoryReportsHonestOfflineStateWithoutFakeApk() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val updatesDir = File(context.cacheDir, "updates")
        updatesDir.deleteRecursively()

        val repo = UpdateRepository(context)
        repo.checkForUpdates(forceAvailable = false)
        assertEquals(UpdateCheckState.UpToDate, repo.updateState.value)

        repo.downloadUpdate(
            AppUpdateInfo(
                currentVersion = "2.0",
                latestVersion = "2.0",
                versionCode = 2,
                isUpdateAvailable = false
            )
        )
        assertTrue(
            "Download attempt in offline build must emit Error instead of fake APK",
            repo.updateState.value is UpdateCheckState.Error
        )
        assertFalse(
            "No fake APK files should be created in cacheDir/updates",
            updatesDir.exists() && (updatesDir.listFiles()?.isNotEmpty() == true)
        )
    }

    @Test
    fun testEndOfTrackSleepTimerAndStopAfterQueueBehaviour() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SoniqViewModel(context)

        val track = Track(
            id = "vm_track_1",
            title = "Timer Track",
            artist = "SONIQ",
            album = "Test",
            durationMs = 150_000L,
            audioUrl = "/music/timer.mp3",
            coverUrl = ""
        )
        viewModel.playSingleTrack(track)
        viewModel.startSleepTimerEndOfTrack()

        assertTrue(viewModel.playbackState.value.isSleepTimerEndOfTrack)
        assertTrue(MusicPlaybackService.sleepTimerEndOfTrack)

        viewModel.cancelSleepTimer()
        assertFalse(viewModel.playbackState.value.isSleepTimerEndOfTrack)
        assertFalse(MusicPlaybackService.sleepTimerEndOfTrack)

        viewModel.updateAdvancedPlayback { it.copy(repeatBehaviour = RepeatBehaviour.STOP_AFTER_QUEUE) }
        assertEquals(RepeatBehaviour.STOP_AFTER_QUEUE, viewModel.playerSettings.value.advancedPlayback.repeatBehaviour)
    }

    @Test
    fun testPlaylistDetailExportCopyButtonWorksAndUsesLivePlaylist() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SoniqViewModel(context)
        val playlist = Playlist(
            id = "pl_audit_1",
            name = "Audit Playlist",
            description = "Offline audit test",
            coverUrl = "",
            trackIdsJson = "[]",
            isSmart = false
        )

        val lifecycleOwner = TestLifecycleOwner()
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                SoniqTheme {
                    PlaylistDetailScreen(
                        playlist = playlist,
                        viewModel = viewModel,
                        onBack = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("playlist_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("export_playlist_btn").performClick()
        composeRule.onNodeWithTag("copy_export_json_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Copied!").assertIsDisplayed()

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        assertNotNull(clipboard.primaryClip)
        assertTrue(clipboard.primaryClip!!.itemCount > 0)
        val copiedText = clipboard.primaryClip!!.getItemAt(0).text.toString()
        assertTrue(copiedText.contains("Audit Playlist"))
        assertTrue(clipboard.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true)
    }
}
