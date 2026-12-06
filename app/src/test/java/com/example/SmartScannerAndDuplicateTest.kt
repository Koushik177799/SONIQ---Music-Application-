package com.example

import com.example.data.audio.AudioScanCandidate
import com.example.data.audio.DuplicateDetectionEngine
import com.example.data.audio.SmartAudioClassifier
import com.example.data.model.DuplicateMatchType
import com.example.data.model.ExclusionCategory
import com.example.data.model.SmartScannerSettings
import com.example.data.model.Track
import com.example.data.model.UserAudioOverrideEntity
import com.example.data.model.UserOverrideDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartScannerAndDuplicateTest {

    private val defaultSettings = SmartScannerSettings()

    @Test
    fun testDefaultMinimumDurationIs20Seconds() {
        assertEquals(20, defaultSettings.minDurationSeconds)
        assertTrue(defaultSettings.isSmartScannerEnabled)
        assertTrue(defaultSettings.excludeRingtones)
        assertTrue(defaultSettings.excludeNotifications)
        assertTrue(defaultSettings.excludeAlarms)
        assertTrue(defaultSettings.excludeShortClips)
    }

    @Test
    fun testExact20SecondSongIsKeptAnd19SecondClipIsExcluded() {
        val exact20sSong = AudioScanCandidate(
            id = "local_20s",
            title = "Interlude (20s)",
            artist = "Ambient Collective",
            album = "Short Works",
            durationMs = 20_000L,
            audioUrl = "content://media/external/audio/media/20",
            filePath = "/storage/emulated/0/Music/Interlude.mp3",
            folderPath = "/storage/emulated/0/Music",
            folderName = "Music",
            fileFormat = "MP3",
            isMusic = true
        )
        val res20s = SmartAudioClassifier.classify(exact20sSong, defaultSettings)
        assertTrue("Exact 20-second song MUST NOT be excluded", res20s.isIncluded)
        assertEquals(ExclusionCategory.NONE, res20s.category)

        val clip19s = exact20sSong.copy(
            id = "local_19s",
            title = "Tiny Effect",
            durationMs = 19_000L
        )
        val res19s = SmartAudioClassifier.classify(clip19s, defaultSettings)
        assertFalse("Clip strictly shorter than 20s MUST be excluded", res19s.isIncluded)
        assertEquals(ExclusionCategory.SHORT_CLIP, res19s.category)
    }

    @Test
    fun testGenuineSongWithToneKeywordInTitleIsNotFalselyExcluded() {
        val songTitledAlarm = AudioScanCandidate(
            id = "local_alarm_song",
            title = "Alarm",
            artist = "Indie Band",
            album = "Midnight LP",
            durationMs = 215_000L,
            audioUrl = "content://media/external/audio/media/501",
            filePath = "/storage/emulated/0/Music/Indie Band/Alarm.flac",
            folderPath = "/storage/emulated/0/Music/Indie Band",
            folderName = "Indie Band",
            fileFormat = "FLAC",
            isMusic = true
        )
        val result = SmartAudioClassifier.classify(songTitledAlarm, defaultSettings)
        assertTrue("Genuine song titled 'Alarm' in Music folder MUST NOT be excluded", result.isIncluded)

        val songTitledRingtone = songTitledAlarm.copy(
            id = "local_ringtone_song",
            title = "Ringtone Blues",
            filePath = "/storage/emulated/0/Music/Ringtone Blues.mp3",
            fileFormat = "MP3",
            durationMs = 20_000L
        )
        val result2 = SmartAudioClassifier.classify(songTitledRingtone, defaultSettings)
        assertTrue("Genuine 20s song titled 'Ringtone Blues' MUST NOT be excluded", result2.isIncluded)
    }

    @Test
    fun testRingtonesNotificationsAlarmsAndVoiceRecordingsAreExcluded() {
        val ringtone = AudioScanCandidate(
            id = "r1",
            title = "Galaxy Bells",
            artist = "Samsung",
            album = "Ringtones",
            durationMs = 28_000L,
            audioUrl = "content://media/external/audio/media/1",
            filePath = "/storage/emulated/0/Ringtones/GalaxyBells.ogg",
            folderPath = "/storage/emulated/0/Ringtones",
            folderName = "Ringtones",
            fileFormat = "OGG",
            isMusic = false,
            isRingtone = true
        )
        val notif = ringtone.copy(
            id = "n1",
            title = "Ding",
            durationMs = 2_000L,
            filePath = "/storage/emulated/0/Notifications/Ding.ogg",
            folderPath = "/storage/emulated/0/Notifications",
            isRingtone = false,
            isNotification = true
        )
        val alarm = ringtone.copy(
            id = "a1",
            title = "Morning Rooster",
            durationMs = 30_000L,
            filePath = "/storage/emulated/0/Alarms/Morning.mp3",
            folderPath = "/storage/emulated/0/Alarms",
            fileFormat = "MP3",
            isRingtone = false,
            isAlarm = true
        )
        val voiceMemo = ringtone.copy(
            id = "v1",
            title = "REC_20250101",
            durationMs = 45_000L,
            filePath = "/storage/emulated/0/Recordings/REC_20250101.m4a",
            folderPath = "/storage/emulated/0/Recordings",
            fileFormat = "M4A",
            isRingtone = false,
            isRecording = true
        )

        assertEquals(ExclusionCategory.RINGTONE, SmartAudioClassifier.classify(ringtone, defaultSettings).category)
        assertEquals(ExclusionCategory.NOTIFICATION, SmartAudioClassifier.classify(notif, defaultSettings).category)
        assertEquals(ExclusionCategory.ALARM, SmartAudioClassifier.classify(alarm, defaultSettings).category)
        assertEquals(ExclusionCategory.VOICE_RECORDING, SmartAudioClassifier.classify(voiceMemo, defaultSettings).category)
    }

    @Test
    fun testManualOverridesTakePriorityOverAutoRules() {
        val excludedRingtone = AudioScanCandidate(
            id = "override_1",
            title = "Custom Guitar Riff",
            artist = "Self",
            album = "Ringtones",
            durationMs = 15_000L,
            audioUrl = "content://media/external/audio/media/77",
            filePath = "/storage/emulated/0/Ringtones/GuitarRiff.mp3",
            folderPath = "/storage/emulated/0/Ringtones",
            fileFormat = "MP3",
            isMusic = false,
            isRingtone = true
        )

        val overrides = mapOf(
            "override_1" to UserAudioOverrideEntity(
                trackId = "override_1",
                audioUrl = excludedRingtone.audioUrl,
                filePath = excludedRingtone.filePath,
                decision = UserOverrideDecision.INCLUDE_MUSIC.name
            )
        )
        val result = SmartAudioClassifier.classify(excludedRingtone, defaultSettings, overrides)
        assertTrue("User override INCLUDE_MUSIC must include file even if in Ringtones & <20s", result.isIncluded)
    }

    @Test
    fun testExcludedFoldersBlockTracks() {
        val trackInWhatsApp = AudioScanCandidate(
            id = "wa_1",
            title = "Audio Clip",
            artist = "Contact",
            album = "WhatsApp",
            durationMs = 120_000L,
            audioUrl = "content://media/external/audio/media/88",
            filePath = "/storage/emulated/0/WhatsApp/Media/WhatsApp Audio/AUD-01.mp3",
            folderPath = "/storage/emulated/0/WhatsApp/Media/WhatsApp Audio",
            folderName = "WhatsApp Audio",
            fileFormat = "MP3",
            isMusic = true
        )
        val settingsWithExclusion = defaultSettings.copy(
            excludedFolderPaths = listOf("/storage/emulated/0/WhatsApp/Media/WhatsApp Audio")
        )
        val res = SmartAudioClassifier.classify(trackInWhatsApp, settingsWithExclusion)
        assertFalse(res.isIncluded)
        assertEquals(ExclusionCategory.EXCLUDED_FOLDER, res.category)
    }

    @Test
    fun testDuplicateDetectionExactCrossFormatAndQualityRecommendation() {
        val exactCopy1 = Track(
            id = "t1",
            title = "Midnight Horizon",
            artist = "Synthwave Labs",
            album = "Night Drive",
            durationMs = 210_000L,
            audioUrl = "/music/a/midnight.mp3",
            coverUrl = "cover1",
            fileFormat = "MP3",
            bitrateKbps = 320,
            fileSizeBytes = 8_400_000L,
            fileChecksum = "abc123sha256"
        )
        val exactCopy2 = exactCopy1.copy(
            id = "t2",
            audioUrl = "/downloads/midnight_copy.mp3",
            coverUrl = ""
        )

        val mp3Low = Track(
            id = "t3",
            title = "Ocean Echoes",
            artist = "Deep Blue",
            album = "Waves",
            durationMs = 240_000L,
            audioUrl = "/music/ocean.mp3",
            coverUrl = "",
            fileFormat = "MP3",
            bitrateKbps = 192,
            sampleRateHz = 44100,
            bitDepth = 16,
            fileSizeBytes = 5_800_000L,
            fileChecksum = "hash_mp3"
        )
        val flacHiRes = Track(
            id = "t4",
            title = "Ocean Echoes",
            artist = "Deep Blue",
            album = "Waves",
            durationMs = 240_200L,
            audioUrl = "/music/ocean.flac",
            coverUrl = "file:///cover.jpg",
            fileFormat = "FLAC",
            bitrateKbps = 1411,
            sampleRateHz = 96000,
            bitDepth = 24,
            fileSizeBytes = 42_000_000L,
            fileChecksum = "hash_flac"
        )

        val groups = DuplicateDetectionEngine.detectDuplicates(
            listOf(exactCopy1, exactCopy2, mp3Low, flacHiRes)
        )

        assertEquals(2, groups.size)

        val exactGroup = groups.first { it.matchType == DuplicateMatchType.EXACT_FILE }
        assertEquals(100, exactGroup.confidencePercent)
        assertEquals("t1", exactGroup.recommendedTrackId)

        val crossFormatGroup = groups.first { it.matchType == DuplicateMatchType.AUDIO_CROSS_FORMAT }
        assertEquals("t4", crossFormatGroup.recommendedTrackId)
        assertTrue(crossFormatGroup.recommendationReasons.any { it.contains("FLAC") })
    }

    @Test
    fun testUnrelatedSongsWithSameDurationAreNeverFlaggedAsDuplicates() {
        val songA = Track(
            id = "u1",
            title = "Sunset Boulevard",
            artist = "The Horizon",
            album = "Summer",
            durationMs = 180_000L,
            audioUrl = "/music/sunset.mp3",
            coverUrl = "",
            fileFormat = "MP3",
            fileChecksum = "hash_u1",
            audioFingerprint = "fp_u1"
        )
        val songB = Track(
            id = "u2",
            title = "Neon Rain",
            artist = "Cyber Dreams",
            album = "Night",
            durationMs = 180_000L,
            audioUrl = "/music/neon.mp3",
            coverUrl = "",
            fileFormat = "MP3",
            fileChecksum = "hash_u2",
            audioFingerprint = "fp_u2"
        )

        val groups = DuplicateDetectionEngine.detectDuplicates(listOf(songA, songB))
        assertTrue(
            "Different songs sharing identical 3:00 duration MUST NOT be flagged as duplicates",
            groups.isEmpty()
        )
    }

    @Test
    fun testIgnoredDuplicateGroupsAreExcluded() {
        val a = Track("i1", "Echo", "Solo", "EP", 180_000L, "/a.mp3", "", fileChecksum = "same")
        val b = Track("i2", "Echo", "Solo", "EP", 180_000L, "/b.mp3", "", fileChecksum = "same")
        val sig = DuplicateDetectionEngine.buildGroupSignature(listOf(a, b))

        val unignored = DuplicateDetectionEngine.detectDuplicates(listOf(a, b))
        assertEquals(1, unignored.size)

        val ignored = DuplicateDetectionEngine.detectDuplicates(listOf(a, b), setOf(sig))
        assertTrue(ignored.isEmpty())
    }

    @Test
    fun testWhatsAppRecordingAndUnknownArtistRingtoneAreExcluded() {
        val whatsappClip = AudioScanCandidate(
            id = "wa_clip_1",
            title = "AUD-20261113-WA0015_20261113163340",
            artist = "Unknown Artist",
            album = "Downloads",
            durationMs = 42_000L,
            audioUrl = "content://media/external/audio/media/901",
            filePath = "/storage/emulated/0/Download/AUD-20261113-WA0015_20261113163340.mp3",
            fileName = "AUD-20261113-WA0015_20261113163340.mp3",
            folderPath = "/storage/emulated/0/Download",
            folderName = "Download",
            fileFormat = "MP3",
            isMusic = true
        )
        val waRes = SmartAudioClassifier.classify(whatsappClip, defaultSettings)
        assertFalse("WhatsApp audio filename must be excluded", waRes.isIncluded)
        assertEquals(ExclusionCategory.VOICE_RECORDING, waRes.category)

        val unknownArtistRingtone = AudioScanCandidate(
            id = "rt_unknown_1",
            title = "True_Detective_Ringtone_Full",
            artist = "Unknown Artist",
            album = "Download",
            durationMs = 34_000L,
            audioUrl = "content://media/external/audio/media/902",
            filePath = "/storage/emulated/0/Download/True_Detective_Ringtone_Full.mp3",
            fileName = "True_Detective_Ringtone_Full.mp3",
            folderPath = "/storage/emulated/0/Download",
            folderName = "Download",
            fileFormat = "MP3",
            isMusic = true
        )
        val rtRes = SmartAudioClassifier.classify(unknownArtistRingtone, defaultSettings)
        assertFalse("Ringtone file with Unknown Artist must be excluded", rtRes.isIncluded)
        assertEquals(ExclusionCategory.RINGTONE, rtRes.category)
    }
}
