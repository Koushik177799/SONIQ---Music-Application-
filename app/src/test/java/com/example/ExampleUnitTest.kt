package com.example

import com.example.data.audio.LocalLyricsParser
import com.example.data.audio.PlaybackState
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AudioTelemetry
import com.example.data.model.Track
import com.example.data.repository.MusicRepository
import com.example.util.AppIconVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testParseLrcLyrics() {
        val lrc = """
            [00:14.00] Speeding through the glowing rain on neon avenue
            [00:22.50] Reflections of the skyline painted electric blue
        """.trimIndent()

        val parsed = LocalLyricsParser.parseLrc(lrc)
        assertEquals(2, parsed.size)
        assertEquals(14000L, parsed[0].timestampMs)
        assertEquals("Speeding through the glowing rain on neon avenue", parsed[0].text)
        assertEquals(22500L, parsed[1].timestampMs)
        assertEquals("Reflections of the skyline painted electric blue", parsed[1].text)
    }

    @Test
    fun testParseWordLevelKaraokeLyrics() {
        val lrc = """
            [00:10.00] <00:10.00> Neon <00:10.80> pulse <00:11.40> rising
        """.trimIndent()

        val parsed = LocalLyricsParser.parseLrc(lrc)
        assertEquals(1, parsed.size)
        assertEquals(10000L, parsed[0].timestampMs)
        assertNotNull(parsed[0].words)
        assertEquals(3, parsed[0].words!!.size)
        assertEquals("Neon", parsed[0].words!![0].word)
        assertEquals("pulse", parsed[0].words!![1].word)
    }

    @Test
    fun testBuiltInPresets() {
        val presets = MusicRepository.builtInPresets
        assertTrue(presets.isNotEmpty())
        assertTrue("Presets should contain at least 10 equalizer presets", presets.size >= 10)

        val flatPreset = presets.find { it.name == "Flat" }
        assertNotNull("Flat preset must exist", flatPreset)

        val bassPreset = presets.find { it.name == "Bass Boost" }
        assertNotNull("Bass Boost preset must exist", bassPreset)
        val gains = bassPreset!!.bandGainsJson.split(",").map { it.trim().toFloat() }
        assertEquals(10, gains.size)
        assertTrue(gains[0] > 0)
    }

    @Test
    fun testThirteenAppIconVariants() {
        val icons = AppIconVariant.entries
        assertEquals("Must support exactly 13 distinct app icon variations", 13, icons.size)

        val original = icons.find { it.id == "original_soniq" }
        assertNotNull(original)

        val amoled = icons.find { it.id == "amoled_black" }
        assertNotNull(amoled)

        val pureWhite = icons.find { it.id == "pure_white" }
        assertNotNull(pureWhite)

        val brutalist = icons.find { it.id == "brutalist_edition" }
        assertNotNull(brutalist)

        assertNotNull(icons.find { it.id == "neon_cyber" })
        assertNotNull(icons.find { it.id == "premium_dark" })
        assertNotNull(icons.find { it.id == "retro_soniq" })
    }

    @Test
    fun testAudioTelemetryModel() {
        val telemetry = AudioTelemetry(
            sampleRateHz = 96000,
            bitDepth = 24,
            format = "FLAC",
            bitrateKbps = 1411,
            channels = "Stereo (2.0)"
        )
        assertEquals(96000, telemetry.sampleRateHz)
        assertEquals(24, telemetry.bitDepth)
        assertEquals("FLAC", telemetry.format)
        assertEquals(1411, telemetry.bitrateKbps)
    }

    @Test
    fun testDeveloperUpdateInfoModel() {
        val update = AppUpdateInfo(
            currentVersion = "1.0.0",
            latestVersion = "1.1.0",
            isUpdateAvailable = true
        )
        assertEquals("1.0.0", update.currentVersion)
        assertEquals("1.1.0", update.latestVersion)
        assertTrue(update.isUpdateAvailable)
        assertTrue(update.downloadUrl.startsWith("https://"))
        assertTrue(update.releaseNotes.isNotEmpty())
    }

    @Test
    fun testSleepTimerPlaybackState() {
        val state = PlaybackState(
            sleepTimerRemainingSeconds = 1200,
            isSleepTimerEndOfTrack = false
        )
        assertTrue(state.sleepTimerRemainingSeconds > 0)
        assertEquals(1200, state.sleepTimerRemainingSeconds)

        val endOfTrackState = state.copy(
            sleepTimerRemainingSeconds = 0,
            isSleepTimerEndOfTrack = true
        )
        assertTrue(endOfTrackState.isSleepTimerEndOfTrack)
    }

    @Test
    fun testLocalTrackMetadataModel() {
        val track = Track(
            id = "local_101",
            title = "Acoustic Reflection",
            artist = "Studio Master",
            album = "Local Sessions",
            durationMs = 240000L,
            audioUrl = "content://media/external/audio/media/101",
            coverUrl = "",
            fileFormat = "FLAC",
            bitrateKbps = 1024,
            sampleRateHz = 48000,
            bitDepth = 24,
            isDownloaded = true,
            folderPath = "/storage/emulated/0/Music"
        )
        assertEquals("FLAC", track.fileFormat)
        assertEquals(1024, track.bitrateKbps)
        assertEquals(48000, track.sampleRateHz)
        assertEquals(24, track.bitDepth)
        assertTrue(track.isDownloaded)
    }
}
