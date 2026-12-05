package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.room.Room
import com.example.data.audio.AlbumArtworkManager
import com.example.data.audio.LocalLyricsParser
import com.example.data.local.AppDatabase
import com.example.data.model.CustomEqualizerPreset
import com.example.data.model.ListeningHistoryItem
import com.example.data.model.LocalAlbum
import com.example.data.model.LocalArtist
import com.example.data.model.LocalFolder
import com.example.data.model.LocalGenre
import com.example.data.model.Playlist
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

class MusicRepository(private val context: Context) {

    private val db: AppDatabase = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "soniq_local_database.db"
    ).build()

    private val trackDao = db.trackDao()
    private val playlistDao = db.playlistDao()
    private val customPresetDao = db.customPresetDao()
    private val historyDao = db.historyDao()

    suspend fun initializeCatalogIfNeeded() = withContext(Dispatchers.IO) {
        // Seed built-in presets if empty
        val existingPresets = customPresetDao.getAllPresets().first()
        if (existingPresets.isEmpty()) {
            builtInPresets.forEach { customPresetDao.insertPreset(it) }
        }

        // Automatic initial scan of device local storage
        scanLocalDeviceAudio()
    }

    // Tracks Flows
    fun getAllTracks(): Flow<List<Track>> = trackDao.getAllTracks()
    fun getFavoriteTracks(): Flow<List<Track>> = trackDao.getFavoriteTracks()
    fun getDownloadedTracks(): Flow<List<Track>> = trackDao.getDownloadedTracks()
    fun searchTracks(query: String): Flow<List<Track>> = trackDao.searchTracks(query)

    suspend fun toggleFavorite(trackId: String, currentStatus: Boolean): Boolean = withContext(Dispatchers.IO) {
        val newStatus = !currentStatus
        trackDao.setFavorite(trackId, newStatus)
        newStatus
    }

    suspend fun setFavorite(trackId: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        trackDao.setFavorite(trackId, isFavorite)
    }

    suspend fun setTrackDownloaded(trackId: String, isDownloaded: Boolean, filePath: String? = null) = withContext(Dispatchers.IO) {
        trackDao.setDownloaded(trackId, isDownloaded, filePath)
    }

    suspend fun recordListening(trackId: String) = withContext(Dispatchers.IO) {
        trackDao.incrementPlayCount(trackId)
        historyDao.insertHistory(ListeningHistoryItem(trackId = trackId))
    }

    fun getRecentHistory(): Flow<List<ListeningHistoryItem>> = historyDao.getRecentHistory()

    // Library Groupings
    fun getLocalAlbums(): Flow<List<LocalAlbum>> = getAllTracks().map { tracks ->
        tracks.groupBy { it.album.ifBlank { "Unknown Album" } }
            .map { (albumName, albumTracks) ->
                val first = albumTracks.first()
                LocalAlbum(
                    title = albumName,
                    artist = first.artist.ifBlank { "Various Artists" },
                    trackCount = albumTracks.size,
                    coverUrl = first.coverUrl,
                    year = first.releaseYear
                )
            }.sortedBy { it.title.lowercase() }
    }

    fun getLocalArtists(): Flow<List<LocalArtist>> = getAllTracks().map { tracks ->
        tracks.groupBy { it.artist.ifBlank { "Unknown Artist" } }
            .map { (artistName, artistTracks) ->
                val albumsCount = artistTracks.map { it.album }.distinct().size
                LocalArtist(
                    name = artistName,
                    trackCount = artistTracks.size,
                    albumCount = albumsCount,
                    coverUrl = artistTracks.first().coverUrl
                )
            }.sortedBy { it.name.lowercase() }
    }

    fun getLocalFolders(): Flow<List<LocalFolder>> = getAllTracks().map { tracks ->
        tracks.groupBy { it.folderPath.ifBlank { "Root Storage" } }
            .map { (path, folderTracks) ->
                val name = folderTracks.first().folderName.ifBlank { File(path).name.ifBlank { "Music" } }
                LocalFolder(
                    path = path,
                    name = name,
                    trackCount = folderTracks.size
                )
            }.sortedBy { it.name.lowercase() }
    }

    fun getLocalGenres(): Flow<List<LocalGenre>> = getAllTracks().map { tracks ->
        tracks.groupBy { it.genre.ifBlank { "General" } }
            .map { (genreName, genreTracks) ->
                LocalGenre(
                    name = genreName,
                    trackCount = genreTracks.size
                )
            }.sortedByDescending { it.trackCount }
    }

    // Playlists
    fun getAllPlaylists(): Flow<List<Playlist>> = playlistDao.getAllPlaylists()

    suspend fun createPlaylist(name: String, description: String = "", coverUrl: String = "") = withContext(Dispatchers.IO) {
        val newPl = Playlist(
            id = "pl_" + System.currentTimeMillis(),
            name = name.ifBlank { "My Local Playlist" },
            description = description,
            coverUrl = coverUrl,
            isSmart = false,
            createdAt = System.currentTimeMillis(),
            trackIdsJson = "[]"
        )
        playlistDao.insertPlaylist(newPl)
        newPl
    }

    suspend fun updatePlaylist(playlist: Playlist) = withContext(Dispatchers.IO) {
        playlistDao.updatePlaylist(playlist)
    }

    suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylistById(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: String, trackId: String) = withContext(Dispatchers.IO) {
        val pl = playlistDao.getPlaylistById(playlistId) ?: return@withContext
        val list = parseTrackIds(pl.trackIdsJson).toMutableList()
        if (!list.contains(trackId)) {
            list.add(trackId)
            playlistDao.updatePlaylist(pl.copy(trackIdsJson = JSONArray(list).toString()))
        }
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) = withContext(Dispatchers.IO) {
        val pl = playlistDao.getPlaylistById(playlistId) ?: return@withContext
        val list = parseTrackIds(pl.trackIdsJson).toMutableList()
        list.remove(trackId)
        playlistDao.updatePlaylist(pl.copy(trackIdsJson = JSONArray(list).toString()))
    }

    fun parseTrackIds(json: String): List<String> {
        return try {
            val array = JSONArray(json)
            List(array.length()) { array.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    // Equalizer Presets
    fun getAllPresets(): Flow<List<CustomEqualizerPreset>> = customPresetDao.getAllPresets()

    suspend fun saveCustomPreset(name: String, bandGains: List<Float>, bass: Int, virt: Int) = withContext(Dispatchers.IO) {
        val preset = CustomEqualizerPreset(
            id = "preset_" + System.currentTimeMillis(),
            name = name.ifBlank { "Custom Preset" },
            bandGainsJson = bandGains.joinToString(","),
            bassBoost = bass,
            virtualizer = virt,
            isBuiltIn = false
        )
        customPresetDao.insertPreset(preset)
    }

    suspend fun deletePreset(presetId: String) = withContext(Dispatchers.IO) {
        customPresetDao.deletePresetById(presetId)
    }

    suspend fun renamePreset(presetId: String, newName: String) = withContext(Dispatchers.IO) {
        customPresetDao.updatePresetName(presetId, newName)
    }

    suspend fun updateTrackLyrics(trackId: String, newLyrics: String) = withContext(Dispatchers.IO) {
        val track = trackDao.getTrackById(trackId) ?: return@withContext
        trackDao.updateTrack(track.copy(lyrics = newLyrics))
    }

    // MediaStore Device Scanning
    suspend fun scanLocalDeviceAudio(): List<Track> = withContext(Dispatchers.IO) {
        val localTracks = mutableListOf<Track>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DATE_ADDED
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        try {
            val existingTracksMap = try {
                trackDao.getAllTracksList().associateBy { it.id }
            } catch (_: Exception) {
                emptyMap()
            }

            val cursor = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )
            cursor?.use {
                val idCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = it.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val sizeCol = it.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val mimeCol = it.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val yearCol = it.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val dateCol = it.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)

                while (it.moveToNext()) {
                    val id = it.getLong(idCol)
                    val trackId = "local_$id"
                    val existing = existingTracksMap[trackId]

                    val title = it.getString(titleCol) ?: "Unknown Track"
                    val artist = it.getString(artistCol) ?: "Unknown Artist"
                    val album = it.getString(albumCol) ?: "Local Music"
                    val albumId = if (albumIdCol != -1) it.getLong(albumIdCol) else -1L
                    val duration = it.getLong(durCol)
                    val path = it.getString(dataCol) ?: ""
                    val size = if (sizeCol != -1) it.getLong(sizeCol) else 0L
                    val mime = if (mimeCol != -1) it.getString(mimeCol) ?: "" else ""
                    val year = if (yearCol != -1) it.getInt(yearCol) else 2024
                    val dateAdded = if (dateCol != -1) it.getLong(dateCol) * 1000L else System.currentTimeMillis()

                    val contentUri: Uri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )

                    val artworkUri = if (!existing?.coverUrl.isNullOrBlank()) {
                        existing!!.coverUrl
                    } else {
                        AlbumArtworkManager.resolveArtwork(
                            context = context,
                            trackId = trackId,
                            audioUri = contentUri,
                            filePath = path,
                            albumName = album,
                            artistName = artist
                        )
                    }

                    val format = resolveFormat(path, mime)
                    val parentFile = if (path.isNotBlank()) File(path).parentFile else null
                    val folderPath = parentFile?.absolutePath ?: ""
                    val folderName = parentFile?.name ?: "Internal Storage"

                    // Look for companion .lrc file in folder or embedded lyrics
                    val companionLyrics = LocalLyricsParser.findCompanionLrcFile(path)
                    val embeddedLyrics = if (companionLyrics == null) {
                        LocalLyricsParser.extractEmbeddedLyrics(context, contentUri, path)
                    } else null

                    val finalLyrics = companionLyrics ?: embeddedLyrics ?: existing?.lyrics ?: ""

                    val qualityBadge = when (format.uppercase()) {
                        "FLAC" -> "FLAC LOSSLESS"
                        "WAV" -> "PCM HI-RES"
                        "AAC", "M4A" -> "AAC HQ"
                        "OGG", "OPUS" -> "OGG HI-FI"
                        else -> "MP3 320K"
                    }

                    val track = Track(
                        id = trackId,
                        title = title,
                        artist = if (artist.equals("<unknown>", ignoreCase = true)) "Unknown Artist" else artist,
                        album = if (album.equals("<unknown>", ignoreCase = true)) "Local Audio" else album,
                        durationMs = if (duration > 0) duration else 180000L,
                        audioUrl = contentUri.toString(),
                        coverUrl = artworkUri,
                        qualityBadge = qualityBadge,
                        genre = "Device Storage",
                        lyrics = finalLyrics,
                        isFavorite = existing?.isFavorite ?: false,
                        isDownloaded = true,
                        localFilePath = path,
                        dateAdded = existing?.dateAdded ?: dateAdded,
                        bitrateKbps = if (format.equals("FLAC", ignoreCase = true)) 1024 else 320,
                        releaseYear = if (year > 1900) year else 2024,
                        fileFormat = format,
                        fileSizeBytes = size,
                        playCount = existing?.playCount ?: 0,
                        sampleRateHz = if (format.equals("FLAC", ignoreCase = true)) 96000 else 44100,
                        bitDepth = if (format.equals("FLAC", ignoreCase = true)) 24 else 16,
                        folderPath = folderPath,
                        folderName = folderName
                    )
                    localTracks.add(track)
                }
            }
            if (localTracks.isNotEmpty()) {
                trackDao.insertTracks(localTracks)
            }
        } catch (_: Exception) {}
        localTracks
    }

    // Manual Folder Scanning via SAF
    suspend fun scanCustomFolder(folderUri: Uri): Int = withContext(Dispatchers.IO) {
        var addedCount = 0
        try {
            val docUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                folderUri,
                DocumentsContract.getTreeDocumentId(folderUri)
            )

            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )

            val cursor = context.contentResolver.query(docUri, projection, null, null, null)
            val tracksToInsert = mutableListOf<Track>()

            cursor?.use {
                val idCol = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeCol = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)

                while (it.moveToNext()) {
                    val docId = it.getString(idCol)
                    val name = it.getString(nameCol) ?: "Track"
                    val mime = it.getString(mimeCol) ?: ""
                    val size = it.getLong(sizeCol)

                    val isAudio = mime.startsWith("audio/") ||
                            name.endsWith(".mp3", true) ||
                            name.endsWith(".flac", true) ||
                            name.endsWith(".wav", true) ||
                            name.endsWith(".m4a", true) ||
                            name.endsWith(".aac", true) ||
                            name.endsWith(".ogg", true) ||
                            name.endsWith(".opus", true)

                    if (isAudio) {
                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(folderUri, docId)
                        val title = name.substringBeforeLast(".")
                        val format = name.substringAfterLast(".", "MP3").uppercase()
                        val trackId = "saf_${docId.hashCode()}"
                        val existing = trackDao.getTrackById(trackId)

                        val artworkUri = if (!existing?.coverUrl.isNullOrBlank()) {
                            existing!!.coverUrl
                        } else {
                            AlbumArtworkManager.resolveArtwork(
                                context = context,
                                trackId = trackId,
                                audioUri = fileUri,
                                filePath = null,
                                albumName = "Imported Audio",
                                artistName = "Local Folder"
                            )
                        }

                        val track = Track(
                            id = trackId,
                            title = title,
                            artist = "Local Folder",
                            album = "Imported Audio",
                            durationMs = existing?.durationMs ?: 210000L,
                            audioUrl = fileUri.toString(),
                            coverUrl = artworkUri,
                            qualityBadge = "$format LOCAL",
                            genre = "Custom Folder",
                            lyrics = existing?.lyrics ?: "",
                            isFavorite = existing?.isFavorite ?: false,
                            isDownloaded = true,
                            localFilePath = fileUri.toString(),
                            fileFormat = format,
                            fileSizeBytes = size,
                            playCount = existing?.playCount ?: 0,
                            dateAdded = existing?.dateAdded ?: System.currentTimeMillis(),
                            folderPath = folderUri.toString(),
                            folderName = "SAF Folder"
                        )
                        tracksToInsert.add(track)
                    }
                }
            }

            if (tracksToInsert.isNotEmpty()) {
                trackDao.insertTracks(tracksToInsert)
                addedCount = tracksToInsert.size
            }
        } catch (_: Exception) {}
        addedCount
    }

    suspend fun updateTrackArtwork(trackId: String, imageUri: Uri): String = withContext(Dispatchers.IO) {
        val savedPath = AlbumArtworkManager.saveCustomTrackArtwork(context, trackId, imageUri)
        trackDao.updateTrackCoverUrl(trackId, savedPath)
        savedPath
    }

    suspend fun updateAlbumArtwork(album: String, artist: String?, imageUri: Uri): String = withContext(Dispatchers.IO) {
        val savedPath = AlbumArtworkManager.saveCustomAlbumArtwork(context, album, artist, imageUri)
        trackDao.updateAlbumCoverUrl(album, savedPath)
        savedPath
    }

    suspend fun removeCustomArtwork(trackId: String, album: String? = null, artist: String? = null) = withContext(Dispatchers.IO) {
        AlbumArtworkManager.removeCustomTrackArtwork(context, trackId)
        if (!album.isNullOrBlank()) {
            AlbumArtworkManager.removeCustomAlbumArtwork(context, album, artist)
        }
        trackDao.updateTrackCoverUrl(trackId, "")
        if (!album.isNullOrBlank()) {
            trackDao.updateAlbumCoverUrl(album, "")
        }
    }

    private fun resolveFormat(path: String, mime: String): String {
        val ext = if (path.contains(".")) path.substringAfterLast(".").uppercase() else ""
        if (ext in listOf("MP3", "FLAC", "WAV", "AAC", "M4A", "OGG", "OPUS", "WMA")) {
            return ext
        }
        return when {
            mime.contains("flac", ignoreCase = true) -> "FLAC"
            mime.contains("wav", ignoreCase = true) -> "WAV"
            mime.contains("mp4", ignoreCase = true) || mime.contains("m4a", ignoreCase = true) -> "M4A"
            mime.contains("aac", ignoreCase = true) -> "AAC"
            mime.contains("ogg", ignoreCase = true) -> "OGG"
            mime.contains("opus", ignoreCase = true) -> "OPUS"
            else -> "MP3"
        }
    }

    suspend fun clearAndRescanLibrary() = withContext(Dispatchers.IO) {
        scanLocalDeviceAudio()
    }

    companion object {
        val builtInPresets = listOf(
            CustomEqualizerPreset("p_flat", "Flat", "0,0,0,0,0,0,0,0,0,0", 150, 100, true),
            CustomEqualizerPreset("p_rock", "Rock", "5,4,3,1,-1,-1,2,4,6,7", 500, 400, true),
            CustomEqualizerPreset("p_pop", "Pop", "-1,1,3,4,4,2,0,2,4,5", 400, 300, true),
            CustomEqualizerPreset("p_jazz", "Jazz", "4,3,1,2,-1,-1,0,2,4,5", 350, 450, true),
            CustomEqualizerPreset("p_classical", "Classical", "5,4,3,2,-1,-1,0,2,4,4", 200, 500, true),
            CustomEqualizerPreset("p_hiphop", "Hip Hop", "9,8,6,3,0,1,3,5,4,3", 850, 450, true),
            CustomEqualizerPreset("p_electronic", "Electronic", "7,6,3,0,-2,2,1,3,6,7", 700, 600, true),
            CustomEqualizerPreset("p_dance", "Dance", "8,6,4,2,0,-1,1,4,6,7", 800, 500, true),
            CustomEqualizerPreset("p_acoustic", "Acoustic", "3,3,2,1,2,3,4,3,2,2", 250, 300, true),
            CustomEqualizerPreset("p_bass_boost", "Bass Boost", "12,11,9,5,2,-1,-1,0,0,0", 1000, 400, true),
            CustomEqualizerPreset("p_vocal", "Vocal", "-2,-1,0,2,5,5,4,2,0,-1", 100, 200, true),
            CustomEqualizerPreset("p_custom", "Custom", "0,0,0,0,0,0,0,0,0,0", 300, 250, true)
        )
    }
}
