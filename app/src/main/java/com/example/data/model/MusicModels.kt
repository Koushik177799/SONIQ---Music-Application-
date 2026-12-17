package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "tracks",
    indices = [
        Index(value = ["dateAdded"]),
        Index(value = ["title"]),
        Index(value = ["artist"]),
        Index(value = ["album"]),
        Index(value = ["folderPath"]),
        Index(value = ["genre"]),
        Index(value = ["isFavorite", "dateAdded"]),
        Index(value = ["isDownloaded", "dateAdded"])
    ]
)
data class Track(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val audioUrl: String,
    val coverUrl: String,
    val qualityBadge: String = "Hi-Res FLAC",
    val genre: String = "Local Audio",
    val lyrics: String = "",
    val isDownloaded: Boolean = true,
    val localFilePath: String? = null,
    val playCount: Int = 0,
    val dateAdded: Long = System.currentTimeMillis(),
    val bitrateKbps: Int = 320,
    val isFavorite: Boolean = false,
    val releaseYear: Int = 2024,
    val fileFormat: String = "MP3",
    val fileSizeBytes: Long = 0L,
    val sampleRateHz: Int = 44100,
    val bitDepth: Int = 16,
    val folderPath: String = "",
    val folderName: String = "",
    val fileChecksum: String = "",
    val audioFingerprint: String = "",
    val mimeType: String = "",
    val isMusicFlag: Boolean = true,
    val albumArtist: String = "",
    val albumId: Long = -1L
)

@Immutable
data class LyricWord(
    val word: String,
    val startOffsetMs: Long,
    val durationMs: Long
)

@Immutable
data class LyricsLine(
    val timestampMs: Long,
    val text: String,
    val translation: String? = null,
    val words: List<LyricWord>? = null
)

@Immutable
@Entity(
    tableName = "playlists",
    indices = [Index(value = ["createdAt"])]
)
data class Playlist(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val coverUrl: String = "",
    val isSmart: Boolean = false,
    val isCollaborative: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val trackIdsJson: String = "[]" // Store track IDs as JSON string
)

@Immutable
@Entity(tableName = "custom_presets")
data class CustomEqualizerPreset(
    @PrimaryKey val id: String,
    val name: String,
    val bandGainsJson: String, // float values as CSV
    val bassBoost: Int = 0,
    val virtualizer: Int = 0,
    val isBuiltIn: Boolean = false
)

@Immutable
@Entity(
    tableName = "listening_history",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["trackId"])
    ]
)
data class ListeningHistoryItem(
    @PrimaryKey(autoGenerate = true) val historyId: Long = 0,
    val trackId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val completedPercentage: Float = 1.0f
)

enum class ExclusionCategory(val displayName: String) {
    NONE("Music"),
    RINGTONE("Ringtone"),
    NOTIFICATION("Notification Sound"),
    ALARM("Alarm Sound"),
    SYSTEM_SOUND("System Sound"),
    VOICE_RECORDING("Voice Recording"),
    PODCAST("Podcast"),
    AUDIOBOOK("Audiobook"),
    SHORT_CLIP("Short Audio Clip"),
    LONG_CLIP("Exceeds Max Duration"),
    EXCLUDED_FOLDER("Excluded Folder"),
    DUPLICATE_TRACK("Duplicate Song"),
    UNSUPPORTED_FORMAT("Unsupported Format"),
    USER_EXCLUDED("Excluded by User")
}

enum class UserOverrideDecision(val displayName: String) {
    INCLUDE_MUSIC("Included as Music"),
    MARK_RINGTONE("Marked as Ringtone"),
    MARK_NOTIFICATION("Marked as Notification"),
    MARK_ALARM("Marked as Alarm"),
    EXCLUDE_MANUAL("Excluded from Library")
}

@Immutable
@Entity(
    tableName = "excluded_audio",
    indices = [
        Index(value = ["dateDetected"]),
        Index(value = ["categoryName"])
    ]
)
data class ExcludedAudioEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val audioUrl: String,
    val localFilePath: String,
    val folderPath: String,
    val folderName: String,
    val fileFormat: String,
    val fileSizeBytes: Long,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val bitDepth: Int,
    val categoryName: String,
    val exclusionReason: String,
    val mediaStoreFlagsSummary: String = "",
    val isAutoExcluded: Boolean = true,
    val dateDetected: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_audio_overrides")
data class UserAudioOverrideEntity(
    @PrimaryKey val trackId: String,
    val audioUrl: String,
    val filePath: String,
    val decision: String, // UserOverrideDecision.name
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ignored_duplicate_groups")
data class IgnoredDuplicateGroupEntity(
    @PrimaryKey val groupSignature: String,
    val ignoredAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val scanId: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val totalFilesScanned: Int = 0,
    val genuineMusicFound: Int = 0,
    val ringtonesExcluded: Int = 0,
    val notificationsExcluded: Int = 0,
    val alarmsExcluded: Int = 0,
    val systemSoundsExcluded: Int = 0,
    val voiceRecordingsExcluded: Int = 0,
    val shortClipsExcluded: Int = 0,
    val folderExcluded: Int = 0,
    val duplicatesDetected: Int = 0,
    val unsupportedFiles: Int = 0,
    val missingMetadataFiles: Int = 0,
    val scanDurationMs: Long = 0L
)

enum class DuplicateMatchType(val displayName: String) {
    EXACT_FILE("Exact File Match"),
    AUDIO_CROSS_FORMAT("Cross-Format Audio Match"),
    METADATA_MATCH("Same Song Metadata"),
    NEAR_DUPLICATE("Near Duplicate")
}

@Immutable
data class DuplicateGroup(
    val groupId: String,
    val groupSignature: String,
    val matchType: DuplicateMatchType,
    val confidencePercent: Int,
    val matchDescription: String,
    val tracks: List<Track>,
    val recommendedTrackId: String,
    val recommendationReasons: List<String>
)

@Immutable
data class ScanProgressState(
    val isScanning: Boolean = false,
    val phase: String = "Idle",
    val currentFileName: String = "",
    val processedCount: Int = 0,
    val totalCount: Int = 0
)

@Immutable
data class ScanReport(
    val totalFilesScanned: Int = 0,
    val genuineMusicFound: Int = 0,
    val ringtonesExcluded: Int = 0,
    val notificationsExcluded: Int = 0,
    val alarmsExcluded: Int = 0,
    val systemSoundsExcluded: Int = 0,
    val voiceRecordingsExcluded: Int = 0,
    val shortClipsExcluded: Int = 0,
    val folderExcluded: Int = 0,
    val duplicatesDetected: Int = 0,
    val unsupportedFiles: Int = 0,
    val missingMetadataFiles: Int = 0,
    val scanDurationMs: Long = 0L,
    val timestamp: Long = 0L
)

// Summary Models for Local Library Grouping
@Immutable
data class LocalAlbum(
    val title: String,
    val artist: String,
    val trackCount: Int,
    val coverUrl: String,
    val year: Int
)

@Immutable
data class LocalArtist(
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val coverUrl: String
)

@Immutable
data class LocalFolder(
    val path: String,
    val name: String,
    val trackCount: Int
)

@Immutable
data class LocalGenre(
    val name: String,
    val trackCount: Int
)
