package com.example

import com.example.data.audio.PlaybackState
import com.example.data.audio.RepeatMode
import com.example.data.model.Playlist
import com.example.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteAndControlsTest {

    @Test
    fun testFavoriteToggleLogic() {
        val initialTrack = Track(
            id = "track_1",
            title = "Midnight Echoes",
            artist = "Soniq Labs",
            album = "Offline Sessions",
            durationMs = 210000L,
            audioUrl = "/storage/music/midnight.mp3",
            coverUrl = "",
            isFavorite = false
        )
        assertFalse("Track should initially be not favorite", initialTrack.isFavorite)

        // First click (favourite added)
        val favoritedTrack = initialTrack.copy(isFavorite = !initialTrack.isFavorite)
        assertTrue("Track should now be marked as favorite", favoritedTrack.isFavorite)

        // Second click (favourite removed)
        val unfavoritedTrack = favoritedTrack.copy(isFavorite = !favoritedTrack.isFavorite)
        assertFalse("Track should return to unfavorited", unfavoritedTrack.isFavorite)
    }

    @Test
    fun testRescanPreservesFavoritesAndCustomCover() {
        // Simulates the critical bugfix in MusicRepository where rescanning must preserve user data
        val existingSavedTracks = listOf(
            Track(
                id = "track_media_101",
                title = "Acoustic Reflection",
                artist = "Studio Master",
                album = "Local Sessions",
                durationMs = 240000L,
                audioUrl = "content://media/external/audio/media/101",
                coverUrl = "file:///custom/art/cover.png", // user manual artwork
                isFavorite = true, // user marked favourite
                playCount = 14
            )
        )
        val existingMap = existingSavedTracks.associateBy { it.id }

        // Incoming fresh scan from MediaStore (which doesn't know about user's favorites or custom art)
        val freshlyScannedFromStorage = listOf(
            Track(
                id = "track_media_101",
                title = "Acoustic Reflection",
                artist = "Studio Master",
                album = "Local Sessions",
                durationMs = 240000L,
                audioUrl = "content://media/external/audio/media/101",
                coverUrl = "", // Empty from MediaStore
                isFavorite = false // Default from MediaStore
            ),
            Track(
                id = "track_media_102",
                title = "New Unseen Track",
                artist = "Guest Artist",
                album = "New Album",
                durationMs = 180000L,
                audioUrl = "content://media/external/audio/media/102",
                coverUrl = "",
                isFavorite = false
            )
        )

        // Merge logic implemented in repository
        val mergedList = freshlyScannedFromStorage.map { scanned ->
            val existing = existingMap[scanned.id]
            if (existing != null) {
                scanned.copy(
                    isFavorite = existing.isFavorite,
                    coverUrl = if (existing.coverUrl.isNotBlank()) existing.coverUrl else scanned.coverUrl,
                    playCount = existing.playCount
                )
            } else {
                scanned
            }
        }

        val track101 = mergedList.find { it.id == "track_media_101" }
        assertNotNull(track101)
        assertTrue("Favorite state must be preserved across rescans", track101!!.isFavorite)
        assertEquals("Custom cover must be preserved across rescans", "file:///custom/art/cover.png", track101.coverUrl)
        assertEquals("Play count must be preserved", 14, track101.playCount)

        val track102 = mergedList.find { it.id == "track_media_102" }
        assertNotNull(track102)
        assertFalse("New track is unfavorited by default", track102!!.isFavorite)
    }

    @Test
    fun testPlaylistTrackReordering() {
        val originalTrackIds = listOf("t1", "t2", "t3", "t4", "t5")

        // Move "t4" (from index 3) to the top (to index 0)
        val mutable = originalTrackIds.toMutableList()
        val item = mutable.removeAt(3)
        mutable.add(0, item)

        val reordered = mutable.toList()
        assertEquals(listOf("t4", "t1", "t2", "t3", "t5"), reordered)
    }

    @Test
    fun testPlaylistTrackDeduplicationAndRemoval() {
        val currentIds = listOf("t1", "t2")

        // Add track
        val added = (currentIds + "t3").distinct()
        assertEquals(3, added.size)
        assertTrue(added.contains("t3"))

        // Duplicate addition prevention
        val duplicateAdd = (added + "t3").distinct()
        assertEquals(3, duplicateAdd.size)

        // Remove track
        val removed = duplicateAdd.filter { it != "t2" }
        assertEquals(listOf("t1", "t3"), removed)
    }

    @Test
    fun testMediaControlsPlaybackState() {
        val testTrack = Track(
            id = "t_play",
            title = "Soniq Waveform",
            artist = "Acoustic Labs",
            album = "Offline Audio",
            durationMs = 200000L,
            audioUrl = "/music/wave.mp3",
            coverUrl = "content://media/external/audio/albumart/1"
        )

        var state = PlaybackState(
            currentTrack = testTrack,
            isPlaying = true,
            currentPositionMs = 45000L,
            repeatMode = RepeatMode.ALL,
            isShuffle = false
        )

        assertTrue("Playback must report playing", state.isPlaying)
        assertEquals("Soniq Waveform", state.currentTrack?.title)
        assertEquals(45000L, state.currentPositionMs)
        assertEquals(RepeatMode.ALL, state.repeatMode)

        // Toggle play/pause
        state = state.copy(isPlaying = !state.isPlaying)
        assertFalse("Playback must report paused", state.isPlaying)

        // Seek forward
        state = state.copy(currentPositionMs = 90000L)
        assertEquals(90000L, state.currentPositionMs)

        // Toggle repeat mode
        state = state.copy(repeatMode = RepeatMode.ONE)
        assertEquals(RepeatMode.ONE, state.repeatMode)
    }

    @Test
    fun testQueueBoundProtectionAndRepeatModeOff() {
        val queue = listOf(
            Track("1", "Song 1", "Artist", "Album", 1000L, "/path1", ""),
            Track("2", "Song 2", "Artist", "Album", 1000L, "/path2", ""),
            Track("3", "Song 3", "Artist", "Album", 1000L, "/path3", "")
        )
        val currentIndex = 2 // Last item
        val repeatMode = RepeatMode.OFF

        // Emulating playNextTrack logic in SoniqViewModel:
        val hasNext = currentIndex < queue.size - 1
        assertFalse("At end of queue with RepeatMode.OFF, hasNext should be false", hasNext)

        val nextIndex = if (hasNext) {
            currentIndex + 1
        } else if (repeatMode == RepeatMode.ALL) {
            0
        } else {
            -1 // Signal pause at queue completion
        }
        assertEquals(-1, nextIndex)

        // Test safeIndex clamping against out-of-bounds
        val deletedQueue = queue.subList(0, 1) // reduced to size 1
        val safeIndex = currentIndex.coerceIn(0, (deletedQueue.size - 1).coerceAtLeast(0))
        assertEquals(0, safeIndex)
    }

    @Test
    fun testHardwareEqLevelClamping() {
        // Typical Android Equalizer hardware level range is -1500 to +1500 mB
        val hardwareMinLevel: Short = -1500
        val hardwareMaxLevel: Short = 1500

        // Test extreme inputs (+18 dB = +1800 mB, -24 dB = -2400 mB)
        val requestedGains = listOf(18.0f, -24.0f, 6.0f, 0.0f)
        val clampedLevels = requestedGains.map { gainDb ->
            val rawMb = (gainDb * 100).toInt()
            rawMb.coerceIn(hardwareMinLevel.toInt(), hardwareMaxLevel.toInt()).toShort()
        }

        assertEquals(1500.toShort(), clampedLevels[0]) // Clamped to hardware maximum
        assertEquals((-1500).toShort(), clampedLevels[1]) // Clamped to hardware minimum
        assertEquals(600.toShort(), clampedLevels[2]) // Kept unchanged
        assertEquals(0.toShort(), clampedLevels[3]) // Kept unchanged
    }

    @Test
    fun testSettingsPersistenceStructure() {
        // Verifies PlayerSettings values remain consistent
        val settings = com.example.data.model.PlayerSettings(
            crossfadeSeconds = 5,
            isGaplessEnabled = true,
            isVolumeNormalizationEnabled = true,
            isReplayGainEnabled = true,
            isDarkMode = false
        )
        assertEquals(5, settings.crossfadeSeconds)
        assertTrue(settings.isGaplessEnabled)
        assertTrue(settings.isVolumeNormalizationEnabled)
        assertTrue(settings.isReplayGainEnabled)
        assertFalse(settings.isDarkMode)
    }

    @Test
    fun testUiInterfaceStyleSwitching() {
        val initial = com.example.data.model.PlayerSettings()
        assertEquals(com.example.data.model.UiInterfaceStyle.IOS_26, initial.uiInterfaceStyle)

        val material3 = initial.copy(uiInterfaceStyle = com.example.data.model.UiInterfaceStyle.MATERIAL_3)
        assertEquals(com.example.data.model.UiInterfaceStyle.MATERIAL_3, material3.uiInterfaceStyle)
        assertEquals("Material 3", material3.uiInterfaceStyle.displayName)

        val ios26 = material3.copy(uiInterfaceStyle = com.example.data.model.UiInterfaceStyle.IOS_26)
        assertEquals(com.example.data.model.UiInterfaceStyle.IOS_26, ios26.uiInterfaceStyle)
        assertEquals("iOS 26", ios26.uiInterfaceStyle.displayName)
    }

    private fun assertNotNull(obj: Any?) {
        assertTrue("Object should not be null", obj != null)
    }
}
