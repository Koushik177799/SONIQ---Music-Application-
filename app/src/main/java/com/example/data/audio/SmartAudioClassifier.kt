package com.example.data.audio

import com.example.data.model.ExclusionCategory
import com.example.data.model.SmartScannerSettings
import com.example.data.model.UserAudioOverrideEntity
import com.example.data.model.UserOverrideDecision
import java.util.Locale

data class AudioScanCandidate(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String = "",
    val genre: String = "",
    val durationMs: Long,
    val audioUrl: String,
    val filePath: String = "",
    val relativePath: String = "",
    val fileName: String = "",
    val folderPath: String = "",
    val folderName: String = "",
    val mimeType: String = "",
    val fileFormat: String = "",
    val fileSizeBytes: Long = 0L,
    val bitrateKbps: Int = 320,
    val sampleRateHz: Int = 44100,
    val bitDepth: Int = 16,
    val isMusic: Boolean = true,
    val isRingtone: Boolean = false,
    val isNotification: Boolean = false,
    val isAlarm: Boolean = false,
    val isPodcast: Boolean = false,
    val isAudiobook: Boolean = false,
    val isRecording: Boolean = false,
    val isFromSafIncludedFolder: Boolean = false
)

data class AudioClassificationResult(
    val isIncluded: Boolean,
    val category: ExclusionCategory,
    val reason: String,
    val hasMissingMetadata: Boolean,
    val flagsSummary: String
)

/**
 * Multi-method local audio classification engine for SONIQ Smart Music Scanner.
 *
 * Combines:
 * 1. User manual overrides (always win)
 * 2. Included / excluded folder rules
 * 3. Supported music format checks
 * 4. MediaStore category flags (IS_MUSIC, IS_RINGTONE, IS_NOTIFICATION, IS_ALARM, IS_AUDIOBOOK, IS_RECORDING, IS_PODCAST)
 * 5. Path / folder segment analysis (Ringtones/, Notifications/, Alarms/, Recordings/, System/, etc.)
 * 6. Duration bounds (strictly < minDurationSeconds excluded; exact == minDurationSeconds kept!)
 * 7. Cautious filename & metadata heuristics that NEVER exclude genuine songs in music folders
 *    solely because a title contains words like "Alarm" or "Ringtone".
 */
object SmartAudioClassifier {

    val SUPPORTED_MUSIC_FORMATS = setOf(
        "MP3", "FLAC", "WAV", "AAC", "M4A", "OGG", "OPUS", "WMA", "ALAC", "AIFF", "APE"
    )

    private val VOICE_ONLY_FORMATS = setOf("AMR", "AWB", "3GP", "3GA", "QCP", "SPX")

    private val RINGTONE_FOLDERS = setOf("ringtone", "ringtones", "my ringtones")
    private val NOTIFICATION_FOLDERS = setOf("notification", "notifications", "message tones", "alerts")
    private val ALARM_FOLDERS = setOf("alarm", "alarms", "wakeups")
    private val SYSTEM_FOLDERS = setOf(
        "system", "ui", "bootanimation", "camera", "media/audio", "system/media", "sound_effects", "sfx"
    )
    private val RECORDING_FOLDERS = setOf(
        "recording", "recordings", "voice recorder", "voicerecorder", "sound_recorder",
        "soundrecorder", "voicememos", "voice memos", "voice notes", "whatsapp voice notes",
        "whatsapp audio", "call", "calls", "callrecordings", "call recordings", "miui/sound_recorder"
    )
    private val AUDIOBOOK_FOLDERS = setOf("audiobook", "audiobooks", "audio books")
    private val PODCAST_FOLDERS = setOf("podcast", "podcasts")
    private val TRUSTED_MUSIC_FOLDERS = setOf(
        "music", "my music", "songs", "albums", "flac", "hires", "hi-res", "lossless", "audio"
    )

    // Strict filename prefixes/patterns typical of device-generated tones or recordings
    private val RECORDING_FILENAME_REGEX = Regex(
        "^(rec[_-]?\\d+.*|ptt[-_]\\d+.*|aud[-_]\\d{6,8}[-_]wa\\d*.*|wa\\d{4,}[-_].*|voice[_-]?note.*|call[_-]rec.*|recording[_-]?\\d+.*)$",
        RegexOption.IGNORE_CASE
    )
    private val TONE_KEYWORD_REGEX = Regex(
        "(^|[_\\-.\\s])(ringtone|notification[_\\s-]?tone|message[_\\s-]?tone|alarm[_\\s-]?tone|system[_\\s-]?sound)([_\\-.\\s]|$)",
        RegexOption.IGNORE_CASE
    )
    private val SYSTEM_SFX_FILENAME_REGEX = Regex(
        "^(ui[_-].*|shutter.*|camera[_-]?click.*|key[_-]?press.*|lock.*|unlock.*|charging.*|tick|toc|drip|ping|ding|chime[_-]?\\d*)$",
        RegexOption.IGNORE_CASE
    )

    fun classify(
        candidate: AudioScanCandidate,
        settings: SmartScannerSettings,
        overridesByTrackId: Map<String, UserAudioOverrideEntity> = emptyMap(),
        restrictToIncludedFolders: Boolean = false
    ): AudioClassificationResult {
        val normalizedFormat = candidate.fileFormat.uppercase(Locale.US).trim()
        val hasMissingMetadata = isUnknownMeta(candidate.title) || isUnknownMeta(candidate.artist)
        val flagsSummary = buildFlagsSummary(candidate)

        // 1. User manual overrides always take highest priority
        val overrideDecision = overridesByTrackId[candidate.id]?.decision?.let {
            try { UserOverrideDecision.valueOf(it) } catch (_: Exception) { null }
        }
        when (overrideDecision) {
            UserOverrideDecision.INCLUDE_MUSIC -> {
                return AudioClassificationResult(
                    isIncluded = true,
                    category = ExclusionCategory.NONE,
                    reason = "Manually included as music by user",
                    hasMissingMetadata = hasMissingMetadata,
                    flagsSummary = flagsSummary
                )
            }
            UserOverrideDecision.MARK_RINGTONE -> {
                return AudioClassificationResult(
                    isIncluded = false,
                    category = ExclusionCategory.RINGTONE,
                    reason = "Manually marked as ringtone by user",
                    hasMissingMetadata = hasMissingMetadata,
                    flagsSummary = flagsSummary
                )
            }
            UserOverrideDecision.MARK_NOTIFICATION -> {
                return AudioClassificationResult(
                    isIncluded = false,
                    category = ExclusionCategory.NOTIFICATION,
                    reason = "Manually marked as notification sound by user",
                    hasMissingMetadata = hasMissingMetadata,
                    flagsSummary = flagsSummary
                )
            }
            UserOverrideDecision.MARK_ALARM -> {
                return AudioClassificationResult(
                    isIncluded = false,
                    category = ExclusionCategory.ALARM,
                    reason = "Manually marked as alarm sound by user",
                    hasMissingMetadata = hasMissingMetadata,
                    flagsSummary = flagsSummary
                )
            }
            UserOverrideDecision.EXCLUDE_MANUAL -> {
                return AudioClassificationResult(
                    isIncluded = false,
                    category = ExclusionCategory.USER_EXCLUDED,
                    reason = "Manually excluded from library by user",
                    hasMissingMetadata = hasMissingMetadata,
                    flagsSummary = flagsSummary
                )
            }
            null -> Unit
        }

        // 2. Folder exclusion rules (always honored)
        val pathForChecks = "${candidate.folderPath}|${candidate.relativePath}|${candidate.filePath}".lowercase(Locale.US)
        val isExcludedFolder = settings.excludedFolderPaths.any { excluded ->
            val normExcluded = excluded.trim().trimEnd('/').lowercase(Locale.US)
            normExcluded.isNotEmpty() && (
                candidate.folderPath.trimEnd('/').equals(normExcluded, ignoreCase = true) ||
                    candidate.folderPath.lowercase(Locale.US).startsWith("$normExcluded/") ||
                    candidate.filePath.lowercase(Locale.US).startsWith("$normExcluded/") ||
                    candidate.relativePath.lowercase(Locale.US).trimEnd('/').contains(normExcluded)
            )
        }
        if (isExcludedFolder) {
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.EXCLUDED_FOLDER,
                reason = "Located in excluded folder: ${candidate.folderName.ifBlank { candidate.folderPath }}",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        // Optional strict included-folder restriction if enabled and folders exist
        val isInIncludedFolder = candidate.isFromSafIncludedFolder || settings.includedFolderPaths.any { inc ->
            val normInc = inc.trim().trimEnd('/').lowercase(Locale.US)
            normInc.isNotEmpty() && (
                candidate.folderPath.trimEnd('/').equals(normInc, ignoreCase = true) ||
                    candidate.folderPath.lowercase(Locale.US).startsWith("$normInc/") ||
                    candidate.filePath.lowercase(Locale.US).startsWith("$normInc/") ||
                    candidate.audioUrl.lowercase(Locale.US).startsWith(normInc)
            )
        }
        if (restrictToIncludedFolders && settings.includedFolderPaths.isNotEmpty() && !isInIncludedFolder) {
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.EXCLUDED_FOLDER,
                reason = "Outside selected music folders",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        // 3. Supported format check
        val isVoiceOnlyExt = normalizedFormat in VOICE_ONLY_FORMATS
        val isSupportedMusicExt = normalizedFormat in SUPPORTED_MUSIC_FORMATS ||
            candidate.mimeType.startsWith("audio/mpeg", true) ||
            candidate.mimeType.startsWith("audio/flac", true) ||
            candidate.mimeType.startsWith("audio/x-flac", true) ||
            candidate.mimeType.startsWith("audio/wav", true) ||
            candidate.mimeType.startsWith("audio/x-wav", true) ||
            candidate.mimeType.startsWith("audio/mp4", true) ||
            candidate.mimeType.startsWith("audio/aac", true) ||
            candidate.mimeType.startsWith("audio/ogg", true) ||
            candidate.mimeType.startsWith("audio/opus", true) ||
            candidate.mimeType.startsWith("audio/x-ms-wma", true)

        if (isVoiceOnlyExt) {
            if (!settings.isSmartScannerEnabled || settings.excludeVoiceRecordings) {
                return AudioClassificationResult(
                    isIncluded = false,
                    category = ExclusionCategory.VOICE_RECORDING,
                    reason = "Voice recording format ($normalizedFormat)",
                    hasMissingMetadata = hasMissingMetadata,
                    flagsSummary = flagsSummary
                )
            }
        } else if (!isSupportedMusicExt && normalizedFormat.isNotBlank()) {
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.UNSUPPORTED_FORMAT,
                reason = "Unsupported audio format ($normalizedFormat)",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        // If Smart Scanner master switch is OFF, allow all remaining supported files
        if (!settings.isSmartScannerEnabled) {
            return AudioClassificationResult(
                isIncluded = true,
                category = ExclusionCategory.NONE,
                reason = "Smart Scanner disabled (all supported audio included)",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        // Compute path segments cleanly
        val pathSegments = extractPathSegments(candidate.folderPath, candidate.relativePath, candidate.filePath)
        val inTrustedMusicFolder = isInIncludedFolder || pathSegments.any { it in TRUSTED_MUSIC_FOLDERS }

        // 4. Explicit MediaStore flags & Folder classification
        if (settings.excludeRingtones && (candidate.isRingtone || pathSegments.any { it in RINGTONE_FOLDERS })) {
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.RINGTONE,
                reason = if (candidate.isRingtone) "Identified as Ringtone by MediaStore" else "Located in Ringtones folder",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        if (settings.excludeNotifications && (candidate.isNotification || pathSegments.any { it in NOTIFICATION_FOLDERS })) {
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.NOTIFICATION,
                reason = if (candidate.isNotification) "Identified as Notification tone by MediaStore" else "Located in Notifications folder",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        if (settings.excludeAlarms && (candidate.isAlarm || pathSegments.any { it in ALARM_FOLDERS })) {
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.ALARM,
                reason = if (candidate.isAlarm) "Identified as Alarm sound by MediaStore" else "Located in Alarms folder",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        if (settings.excludeSystemSounds && (
                pathForChecks.contains("/system/media/audio") ||
                    pathForChecks.contains("/media/audio/ui") ||
                    pathSegments.any { it in SYSTEM_FOLDERS }
                )
        ) {
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.SYSTEM_SOUND,
                reason = "Located in Android System Audio directory",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        if (settings.excludeVoiceRecordings && (
                candidate.isRecording ||
                    pathSegments.any { it in RECORDING_FOLDERS } ||
                    pathForChecks.contains("whatsapp voice notes") ||
                    pathForChecks.contains("sound_recorder") ||
                    pathForChecks.contains("voice recorder")
                )
        ) {
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.VOICE_RECORDING,
                reason = if (candidate.isRecording) "Identified as Voice Recording by MediaStore" else "Located in Recordings / Voice folder",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        if (settings.excludeAudiobooks && (candidate.isAudiobook || pathSegments.any { it in AUDIOBOOK_FOLDERS })) {
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.AUDIOBOOK,
                reason = if (candidate.isAudiobook) "Identified as Audiobook by MediaStore" else "Located in Audiobooks folder",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        if (settings.excludePodcasts && (candidate.isPodcast || pathSegments.any { it in PODCAST_FOLDERS })) {
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.PODCAST,
                reason = if (candidate.isPodcast) "Identified as Podcast by MediaStore" else "Located in Podcasts folder",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        // 5. Duration checks (DEFAULT minimum is 20s; STRICTLY < minDurationMs excluded; == 20s KEPT!)
        val minDurationMs = settings.minDurationSeconds * 1000L
        if (settings.excludeShortClips && minDurationMs > 0L) {
            if (candidate.durationMs in 0L until minDurationMs) {
                val secs = (candidate.durationMs / 1000L).coerceAtLeast(0L)
                return AudioClassificationResult(
                    isIncluded = false,
                    category = ExclusionCategory.SHORT_CLIP,
                    reason = "Short clip (${secs}s < ${settings.minDurationSeconds}s minimum)",
                    hasMissingMetadata = hasMissingMetadata,
                    flagsSummary = flagsSummary
                )
            }
        }

        val maxDurationMs = settings.maxDurationSeconds * 1000L
        if (maxDurationMs > 0L && candidate.durationMs > maxDurationMs) {
            val mins = candidate.durationMs / 60_000L
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.LONG_CLIP,
                reason = "Duration (${mins}m) exceeds maximum ${settings.maxDurationSeconds / 60}m limit",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        // 6. Cautious non-music / voice / ringtone / SFX checks (MUST NOT falsely exclude genuine songs!)
        val baseName = candidate.fileName.substringBeforeLast(".").ifBlank { candidate.title }
        val rawCombinedName = "${candidate.fileName} ${candidate.title}"

        // Exclude unmistakable device/WhatsApp voice recordings (e.g. AUD-20261113-WA0015, PTT-..., REC_...)
        if (settings.excludeVoiceRecordings && !isInIncludedFolder &&
            RECORDING_FILENAME_REGEX.matches(baseName) &&
            (!inTrustedMusicFolder || isUnknownMeta(candidate.artist))
        ) {
            return AudioClassificationResult(
                isIncluded = false,
                category = ExclusionCategory.VOICE_RECORDING,
                reason = "Matches voice/WhatsApp recording naming pattern",
                hasMissingMetadata = hasMissingMetadata,
                flagsSummary = flagsSummary
            )
        }

        // Exclude files explicitly named as ringtone/notification/alarm tone when artist metadata is missing/unknown
        if (!isInIncludedFolder && isUnknownMeta(candidate.artist) &&
            (!inTrustedMusicFolder || candidate.durationMs < 75_000L)
        ) {
            if (settings.excludeRingtones &&
                (TONE_KEYWORD_REGEX.containsMatchIn(rawCombinedName) || candidate.album.equals("Ringtones", ignoreCase = true))
            ) {
                return AudioClassificationResult(
                    isIncluded = false,
                    category = ExclusionCategory.RINGTONE,
                    reason = "Tone filename with missing artist metadata",
                    hasMissingMetadata = hasMissingMetadata,
                    flagsSummary = flagsSummary
                )
            }
        }

        if (!inTrustedMusicFolder && !candidate.isMusic) {
            if (settings.excludeSystemSounds && SYSTEM_SFX_FILENAME_REGEX.matches(baseName) && candidate.durationMs < 35_000L) {
                return AudioClassificationResult(
                    isIncluded = false,
                    category = ExclusionCategory.SYSTEM_SOUND,
                    reason = "Short non-music system sound effect",
                    hasMissingMetadata = hasMissingMetadata,
                    flagsSummary = flagsSummary
                )
            }
            if (settings.scanMusicOnly && !isInIncludedFolder) {
                val hasMusicalSignals = candidate.durationMs >= 45_000L && !isUnknownMeta(candidate.artist)
                if (!hasMusicalSignals) {
                    return AudioClassificationResult(
                        isIncluded = false,
                        category = ExclusionCategory.SYSTEM_SOUND,
                        reason = "MediaStore IS_MUSIC is false and lacks music signals",
                        hasMissingMetadata = hasMissingMetadata,
                        flagsSummary = flagsSummary
                    )
                }
            }
        }

        // Passed all checks -> genuine offline music track!
        return AudioClassificationResult(
            isIncluded = true,
            category = ExclusionCategory.NONE,
            reason = "Genuine music track",
            hasMissingMetadata = hasMissingMetadata,
            flagsSummary = flagsSummary
        )
    }

    private fun extractPathSegments(folderPath: String, relativePath: String, filePath: String): List<String> {
        val raw = listOf(folderPath, relativePath, filePath.substringBeforeLast("/", ""))
            .filter { it.isNotBlank() }
            .joinToString("/")
        return raw.split("/", "\\")
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotBlank() }
    }

    private fun isUnknownMeta(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isEmpty() ||
            trimmed.equals("<unknown>", ignoreCase = true) ||
            trimmed.equals("unknown", ignoreCase = true) ||
            trimmed.equals("unknown artist", ignoreCase = true) ||
            trimmed.equals("unknown track", ignoreCase = true) ||
            trimmed.equals("unknown album", ignoreCase = true)
    }

    private fun buildFlagsSummary(candidate: AudioScanCandidate): String {
        val flags = mutableListOf<String>()
        if (candidate.isMusic) flags += "MUSIC"
        if (candidate.isRingtone) flags += "RINGTONE"
        if (candidate.isNotification) flags += "NOTIFICATION"
        if (candidate.isAlarm) flags += "ALARM"
        if (candidate.isRecording) flags += "RECORDING"
        if (candidate.isPodcast) flags += "PODCAST"
        if (candidate.isAudiobook) flags += "AUDIOBOOK"
        return if (flags.isEmpty()) "NONE" else flags.joinToString(",")
    }
}
