package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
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
    val folderName: String = ""
)

data class LyricWord(
    val word: String,
    val startOffsetMs: Long,
    val durationMs: Long
)

data class LyricsLine(
    val timestampMs: Long,
    val text: String,
    val translation: String? = null,
    val words: List<LyricWord>? = null
)

@Entity(tableName = "playlists")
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

@Entity(tableName = "custom_presets")
data class CustomEqualizerPreset(
    @PrimaryKey val id: String,
    val name: String,
    val bandGainsJson: String, // float values as CSV
    val bassBoost: Int = 0,
    val virtualizer: Int = 0,
    val isBuiltIn: Boolean = false
)

@Entity(tableName = "listening_history")
data class ListeningHistoryItem(
    @PrimaryKey(autoGenerate = true) val historyId: Long = 0,
    val trackId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val completedPercentage: Float = 1.0f
)

// Summary Models for Local Library Grouping
data class LocalAlbum(
    val title: String,
    val artist: String,
    val trackCount: Int,
    val coverUrl: String,
    val year: Int
)

data class LocalArtist(
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val coverUrl: String
)

data class LocalFolder(
    val path: String,
    val name: String,
    val trackCount: Int
)

data class LocalGenre(
    val name: String,
    val trackCount: Int
)
