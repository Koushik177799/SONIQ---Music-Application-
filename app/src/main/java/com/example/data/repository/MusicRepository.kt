package com.example.data.repository

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.room.Room
import androidx.room.withTransaction
import com.example.data.audio.AlbumArtworkManager
import com.example.data.audio.AudioScanCandidate
import com.example.data.audio.DuplicateDetectionEngine
import com.example.data.audio.LocalLyricsParser
import com.example.data.audio.SmartAudioClassifier
import com.example.data.local.AppDatabase
import com.example.data.model.CustomEqualizerPreset
import com.example.data.model.DuplicateGroup
import com.example.data.model.ExcludedAudioEntity
import com.example.data.model.ExclusionCategory
import com.example.data.model.IgnoredDuplicateGroupEntity
import com.example.data.model.ListeningHistoryItem
import com.example.data.model.LocalAlbum
import com.example.data.model.LocalArtist
import com.example.data.model.LocalFolder
import com.example.data.model.LocalGenre
import com.example.data.model.Playlist
import com.example.data.model.ScanHistoryEntity
import com.example.data.model.ScanProgressState
import com.example.data.model.ScanReport
import com.example.data.model.SmartScannerSettings
import com.example.data.model.Track
import com.example.data.model.UserAudioOverrideEntity
import com.example.data.model.UserOverrideDecision
import com.example.util.SoniqPerformanceMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.json.JSONArray
import java.io.File
import java.util.Locale

sealed class FileDeleteResult {
    data object Deleted : FileDeleteResult()
    data class RequiresSystemConfirmation(val intentSender: IntentSender, val track: Track) : FileDeleteResult()
    data class Failed(val message: String) : FileDeleteResult()
}

class MusicRepository(private val context: Context) {

    private val db: AppDatabase = AppDatabase.getInstance(context)

    private val trackDao = db.trackDao()
    private val playlistDao = db.playlistDao()
    private val customPresetDao = db.customPresetDao()
    private val historyDao = db.historyDao()
    private val excludedAudioDao = db.excludedAudioDao()
    private val userAudioOverrideDao = db.userAudioOverrideDao()
    private val ignoredDuplicateDao = db.ignoredDuplicateDao()
    private val scanHistoryDao = db.scanHistoryDao()

    private val settingsRepository = SettingsRepository(context)
    private val scanMutex = Mutex()

    suspend fun initializeCatalogIfNeeded() = withContext(Dispatchers.IO) {
        val existingPresets = customPresetDao.getAllPresets().first()
        if (existingPresets.isEmpty()) {
            builtInPresets.forEach { customPresetDao.insertPreset(it) }
        }
        val isCatalogEmpty = SoniqPerformanceMonitor.measureDbQuery {
            trackDao.getTrackCount() == 0
        }
        if (isCatalogEmpty) {
            val currentSettings = settingsRepository.loadSettings().smartScannerSettings
            scanLocalDeviceAudio(settings = currentSettings)
        }
    }

    // Tracks Flows (deduplicated to avoid redundant downstream recomputations)
    fun getAllTracks(): Flow<List<Track>> = trackDao.getAllTracks().distinctUntilChanged()
    fun getFavoriteTracks(): Flow<List<Track>> = trackDao.getFavoriteTracks().distinctUntilChanged()
    fun getDownloadedTracks(): Flow<List<Track>> = trackDao.getDownloadedTracks().distinctUntilChanged()
    fun searchTracks(query: String): Flow<List<Track>> = trackDao.searchTracks(query).distinctUntilChanged()

    // Smart Scanner & Duplicate Flows
    fun getAllExcludedAudio(): Flow<List<ExcludedAudioEntity>> = excludedAudioDao.getAllExcludedAudio()
    fun getAllOverrides(): Flow<List<UserAudioOverrideEntity>> = userAudioOverrideDao.getAllOverrides()
    fun getIgnoredDuplicateSignatures(): Flow<Set<String>> =
        ignoredDuplicateDao.getAllIgnoredGroups().map { list -> list.map { it.groupSignature }.toSet() }

    fun getLatestScanReport(): Flow<ScanReport?> = scanHistoryDao.getLatestScanHistory().map { entity ->
        entity?.let {
            ScanReport(
                totalFilesScanned = it.totalFilesScanned,
                genuineMusicFound = it.genuineMusicFound,
                ringtonesExcluded = it.ringtonesExcluded,
                notificationsExcluded = it.notificationsExcluded,
                alarmsExcluded = it.alarmsExcluded,
                systemSoundsExcluded = it.systemSoundsExcluded,
                voiceRecordingsExcluded = it.voiceRecordingsExcluded,
                shortClipsExcluded = it.shortClipsExcluded,
                folderExcluded = it.folderExcluded,
                duplicatesDetected = it.duplicatesDetected,
                unsupportedFiles = it.unsupportedFiles,
                missingMetadataFiles = it.missingMetadataFiles,
                scanDurationMs = it.scanDurationMs,
                timestamp = it.timestamp
            )
        }
    }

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
        // Only write to listening_history so playing a track NEVER invalidates Room's `tracks` table
        // (avoids triggering full-library re-query, re-sort, album/artist re-grouping & search index rebuilds).
        historyDao.insertHistory(ListeningHistoryItem(trackId = trackId))
    }

    fun getRecentHistory(): Flow<List<ListeningHistoryItem>> = historyDao.getRecentHistory().distinctUntilChanged()

    // Library Groupings (computed off the Main thread with zero-allocation case-insensitive sorting)
    fun getLocalAlbums(): Flow<List<LocalAlbum>> = getAllTracks().map { tracks ->
        tracks.groupBy { track ->
            val cleanAlbumName = track.album.ifBlank { "Local Audio" }
            val resolvedArtist = track.albumArtist.ifBlank { track.artist.ifBlank { "Unknown Artist" } }
            if (AlbumArtworkManager.isGenericAlbum(cleanAlbumName)) {
                cleanAlbumName
            } else {
                "$cleanAlbumName||${resolvedArtist.lowercase(Locale.US)}"
            }
        }
            .map { (_, albumTracks) ->
                val first = albumTracks.first()
                val albumName = first.album.ifBlank { "Local Audio" }
                val artistName = first.albumArtist.ifBlank { first.artist.ifBlank { "Various Artists" } }
                LocalAlbum(
                    title = albumName,
                    artist = artistName,
                    trackCount = albumTracks.size,
                    coverUrl = albumTracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl ?: first.coverUrl,
                    year = first.releaseYear
                )
            }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    fun getLocalArtists(): Flow<List<LocalArtist>> = getAllTracks().map { tracks ->
        tracks.groupBy { it.artist.ifBlank { "Unknown Artist" } }
            .map { (artistName, artistTracks) ->
                val albumsCount = artistTracks.mapTo(HashSet()) { it.album }.size
                LocalArtist(
                    name = artistName,
                    trackCount = artistTracks.size,
                    albumCount = albumsCount,
                    coverUrl = artistTracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl
                        ?: artistTracks.first().coverUrl
                )
            }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    fun getLocalFolders(): Flow<List<LocalFolder>> = getAllTracks().map { tracks ->
        tracks.groupBy { it.folderPath.ifBlank { "Root Storage" } }
            .map { (path, folderTracks) ->
                val name = folderTracks.first().folderName.ifBlank { File(path).name.ifBlank { "Music" } }
                LocalFolder(
                    path = path,
                    name = name,
                    trackCount = folderTracks.size
                )
            }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    fun getLocalGenres(): Flow<List<LocalGenre>> = getAllTracks().map { tracks ->
        tracks.groupBy { it.genre.ifBlank { "General" } }
            .map { (genreName, genreTracks) ->
                LocalGenre(
                    name = genreName,
                    trackCount = genreTracks.size
                )
            }.sortedByDescending { it.trackCount }
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    // Playlists
    fun getAllPlaylists(): Flow<List<Playlist>> = playlistDao.getAllPlaylists().distinctUntilChanged()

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

    /**
     * Full Smart Music Scanner over MediaStore + preserved SAF tracks.
     * Classifies every audio item cleanly, records excluded files with reasons,
     * detects duplicates, and stores a permanent ScanReport.
     */
    suspend fun scanLocalDeviceAudio(
        settings: SmartScannerSettings = settingsRepository.loadSettings().smartScannerSettings,
        onProgress: (ScanProgressState) -> Unit = {}
    ): ScanReport = withContext(Dispatchers.IO) {
        scanMutex.withLock {
        val startTime = System.currentTimeMillis()
        onProgress(ScanProgressState(isScanning = true, phase = "Querying device audio...", processedCount = 0, totalCount = 0))

        val existingTracksMap = try {
            SoniqPerformanceMonitor.measureDbQuery {
                trackDao.getAllTracksList().associateBy { it.id }
            }
        } catch (_: Exception) {
            emptyMap()
        }

        val overridesMap = try {
            userAudioOverrideDao.getAllOverridesList().associateBy { it.trackId }
        } catch (_: Exception) {
            emptyMap()
        }

        val ignoredSignatures = try {
            ignoredDuplicateDao.getAllIgnoredGroupsList().map { it.groupSignature }.toSet()
        } catch (_: Exception) {
            emptySet()
        }

        val projectionList = mutableListOf(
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
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.IS_MUSIC,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_NOTIFICATION,
            MediaStore.Audio.Media.IS_ALARM,
            MediaStore.Audio.Media.IS_PODCAST
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projectionList += "relative_path"
            projectionList += "is_audiobook"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            projectionList += "bitrate"
            projectionList += "genre"
            projectionList += "album_artist"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            projectionList += "is_recording"
        }

        val includedTracks = mutableListOf<Track>()
        val excludedItems = mutableListOf<ExcludedAudioEntity>()

        var totalFilesScanned = 0
        var ringtonesExcluded = 0
        var notificationsExcluded = 0
        var alarmsExcluded = 0
        var systemSoundsExcluded = 0
        var voiceRecordingsExcluded = 0
        var shortClipsExcluded = 0
        var folderExcluded = 0
        var unsupportedFiles = 0
        var missingMetadataFiles = 0

        try {
            val cursor = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projectionList.toTypedArray(),
                null,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )

            cursor?.use { c ->
                val totalCount = c.count
                val idCol = c.getColumnIndex(MediaStore.Audio.Media._ID)
                val titleCol = c.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = c.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = c.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = c.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = c.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val dataCol = c.getColumnIndex(MediaStore.Audio.Media.DATA)
                val sizeCol = c.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val mimeCol = c.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val yearCol = c.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val dateCol = c.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val displayNameCol = c.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val isMusicCol = c.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC)
                val isRingtoneCol = c.getColumnIndex(MediaStore.Audio.Media.IS_RINGTONE)
                val isNotifCol = c.getColumnIndex(MediaStore.Audio.Media.IS_NOTIFICATION)
                val isAlarmCol = c.getColumnIndex(MediaStore.Audio.Media.IS_ALARM)
                val isPodcastCol = c.getColumnIndex(MediaStore.Audio.Media.IS_PODCAST)
                val relPathCol = c.getColumnIndex("relative_path")
                val isAudiobookCol = c.getColumnIndex("is_audiobook")
                val bitrateCol = c.getColumnIndex("bitrate")
                val genreCol = c.getColumnIndex("genre")
                val albumArtistCol = c.getColumnIndex("album_artist")
                val isRecordingCol = c.getColumnIndex("is_recording")

                while (c.moveToNext()) {
                    totalFilesScanned++
                    if (totalFilesScanned % 25 == 0) {
                        yield()
                    }
                    val id = if (idCol != -1) c.getLong(idCol) else totalFilesScanned.toLong()
                    val trackId = "local_$id"
                    val existing = existingTracksMap[trackId]

                    val rawTitle = c.getSafeString(titleCol).ifBlank { "Unknown Track" }
                    val rawArtist = c.getSafeString(artistCol)
                    val rawAlbum = c.getSafeString(albumCol)
                    val albumId = if (albumIdCol != -1) c.getLong(albumIdCol) else -1L
                    val rawDuration = if (durCol != -1) c.getLong(durCol) else 0L
                    val path = c.getSafeString(dataCol)
                    val relPath = c.getSafeString(relPathCol)
                    val displayName = c.getSafeString(displayNameCol)
                    val fileName = displayName.ifBlank { File(path).name }
                    val size = if (sizeCol != -1) c.getLong(sizeCol) else 0L
                    val mime = c.getSafeString(mimeCol)
                    val year = if (yearCol != -1) c.getInt(yearCol) else 2024
                    val dateAdded = if (dateCol != -1) c.getLong(dateCol) * 1000L else System.currentTimeMillis()
                    val rawBitrateBps = if (bitrateCol != -1) c.getInt(bitrateCol) else 0
                    val rawGenre = c.getSafeString(genreCol)
                    val rawAlbumArtist = c.getSafeString(albumArtistCol)

                    val isMusic = isMusicCol != -1 && c.getInt(isMusicCol) != 0
                    val isRingtone = isRingtoneCol != -1 && c.getInt(isRingtoneCol) != 0
                    val isNotification = isNotifCol != -1 && c.getInt(isNotifCol) != 0
                    val isAlarm = isAlarmCol != -1 && c.getInt(isAlarmCol) != 0
                    val isPodcast = isPodcastCol != -1 && c.getInt(isPodcastCol) != 0
                    val isAudiobook = isAudiobookCol != -1 && c.getInt(isAudiobookCol) != 0
                    val isRecording = isRecordingCol != -1 && c.getInt(isRecordingCol) != 0

                    val contentUri: Uri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )

                    val duration = when {
                        rawDuration > 0L -> rawDuration
                        existing != null && existing.durationMs > 0L -> existing.durationMs
                        else -> resolveMissingDuration(contentUri, path)
                    }

                    val format = resolveFormat(path.ifBlank { fileName }, mime)
                    val parentFile = if (path.isNotBlank()) File(path).parentFile else null
                    val folderPath = parentFile?.absolutePath ?: relPath.trimEnd('/')
                    val folderName = parentFile?.name
                        ?: relPath.trim('/').substringAfterLast('/', "Internal Storage")

                    if (totalFilesScanned % 25 == 0 || totalFilesScanned == totalCount) {
                        onProgress(
                            ScanProgressState(
                                isScanning = true,
                                phase = "Analyzing audio files",
                                currentFileName = fileName.ifBlank { rawTitle },
                                processedCount = totalFilesScanned,
                                totalCount = totalCount
                            )
                        )
                    }

                    val estimatedBitrateKbps = resolveBitrateKbps(
                        rawBitrateBps = rawBitrateBps,
                        format = format,
                        sizeBytes = size,
                        durationMs = duration,
                        existing = existing
                    )
                    val sampleRateHz = existing?.sampleRateHz?.takeIf { it > 0 }
                        ?: resolveSampleRate(format, contentUri, path)
                    val bitDepth = existing?.bitDepth?.takeIf { it > 0 }
                        ?: resolveBitDepth(format, sampleRateHz)

                    val candidate = AudioScanCandidate(
                        id = trackId,
                        title = rawTitle,
                        artist = rawArtist,
                        album = rawAlbum,
                        albumArtist = rawAlbumArtist,
                        genre = rawGenre,
                        durationMs = duration,
                        audioUrl = contentUri.toString(),
                        filePath = path,
                        relativePath = relPath,
                        fileName = fileName,
                        folderPath = folderPath,
                        folderName = folderName,
                        mimeType = mime,
                        fileFormat = format,
                        fileSizeBytes = size,
                        bitrateKbps = estimatedBitrateKbps,
                        sampleRateHz = sampleRateHz,
                        bitDepth = bitDepth,
                        isMusic = isMusic,
                        isRingtone = isRingtone,
                        isNotification = isNotification,
                        isAlarm = isAlarm,
                        isPodcast = isPodcast,
                        isAudiobook = isAudiobook,
                        isRecording = isRecording
                    )

                    val result = SmartAudioClassifier.classify(
                        candidate = candidate,
                        settings = settings,
                        overridesByTrackId = overridesMap
                    )

                    if (result.hasMissingMetadata) {
                        missingMetadataFiles++
                    }

                    if (!result.isIncluded) {
                        when (result.category) {
                            ExclusionCategory.RINGTONE -> ringtonesExcluded++
                            ExclusionCategory.NOTIFICATION -> notificationsExcluded++
                            ExclusionCategory.ALARM -> alarmsExcluded++
                            ExclusionCategory.SYSTEM_SOUND -> systemSoundsExcluded++
                            ExclusionCategory.VOICE_RECORDING -> voiceRecordingsExcluded++
                            ExclusionCategory.SHORT_CLIP, ExclusionCategory.LONG_CLIP -> shortClipsExcluded++
                            ExclusionCategory.EXCLUDED_FOLDER -> folderExcluded++
                            ExclusionCategory.UNSUPPORTED_FORMAT -> unsupportedFiles++
                            else -> Unit
                        }

                        excludedItems += ExcludedAudioEntity(
                            id = trackId,
                            title = cleanDisplayTitle(rawTitle, fileName),
                            artist = cleanArtist(rawArtist),
                            album = cleanAlbum(rawAlbum),
                            durationMs = duration,
                            audioUrl = contentUri.toString(),
                            localFilePath = path,
                            folderPath = folderPath,
                            folderName = folderName,
                            fileFormat = format,
                            fileSizeBytes = size,
                            bitrateKbps = estimatedBitrateKbps,
                            sampleRateHz = sampleRateHz,
                            bitDepth = bitDepth,
                            categoryName = result.category.name,
                            exclusionReason = result.reason,
                            mediaStoreFlagsSummary = result.flagsSummary,
                            isAutoExcluded = overridesMap[trackId] == null
                        )
                        continue
                    }

                    // Resolve Artwork & Lyrics for genuine music tracks
                    val cleanArtist = cleanArtist(rawArtist)
                    val cleanAlbum = cleanAlbum(rawAlbum)
                    val cleanTitle = cleanDisplayTitle(rawTitle, fileName)
                    val reuseExistingArtwork = existing != null && AlbumArtworkManager.isStoredArtworkValid(
                        context = context,
                        trackId = trackId,
                        storedCoverUrl = existing.coverUrl,
                        albumName = cleanAlbum,
                        artistName = cleanArtist,
                        albumArtist = rawAlbumArtist,
                        albumId = albumId,
                        title = cleanTitle,
                        fileSizeBytes = size
                    )
                    val artworkUri = if (reuseExistingArtwork) {
                        existing!!.coverUrl
                    } else {
                        AlbumArtworkManager.resolveArtwork(
                            context = context,
                            trackId = trackId,
                            audioUri = contentUri,
                            filePath = path,
                            albumName = cleanAlbum,
                            artistName = cleanArtist,
                            albumArtist = rawAlbumArtist,
                            albumId = albumId,
                            title = cleanTitle,
                            fileSizeBytes = size
                        )
                    }

                    // Reuse cached lyrics (even empty) when file size is unchanged so scans never
                    // re-open MediaMetadataRetriever for every track without embedded lyrics.
                    val finalLyrics = if (existing != null && existing.fileSizeBytes == size) {
                        existing.lyrics
                    } else if (!existing?.lyrics.isNullOrBlank()) {
                        existing!!.lyrics
                    } else {
                        LocalLyricsParser.findCompanionLrcFile(path)
                            ?: LocalLyricsParser.extractEmbeddedLyrics(context, contentUri, path)
                            ?: ""
                    }

                    // Reuse cached hashes when unchanged on disk
                    val hashes = if (existing != null && existing.fileSizeBytes == size && existing.fileChecksum.isNotBlank()) {
                        DuplicateDetectionEngine.FileHashes(existing.fileChecksum, existing.audioFingerprint)
                    } else {
                        DuplicateDetectionEngine.computeHashes(context, contentUri, path)
                    }

                    val qualityBadge = buildQualityBadge(format, estimatedBitrateKbps, sampleRateHz, bitDepth)

                    includedTracks += Track(
                        id = trackId,
                        title = cleanDisplayTitle(rawTitle, fileName),
                        artist = cleanArtist,
                        album = cleanAlbum,
                        durationMs = if (duration > 0L) duration else 180_000L,
                        audioUrl = contentUri.toString(),
                        coverUrl = artworkUri,
                        qualityBadge = qualityBadge,
                        genre = rawGenre.ifBlank { existing?.genre ?: "Device Storage" },
                        lyrics = finalLyrics,
                        isFavorite = existing?.isFavorite ?: false,
                        isDownloaded = true,
                        localFilePath = path,
                        dateAdded = existing?.dateAdded ?: dateAdded,
                        bitrateKbps = estimatedBitrateKbps,
                        releaseYear = if (year > 1900) year else (existing?.releaseYear ?: 2024),
                        fileFormat = format,
                        fileSizeBytes = size,
                        playCount = existing?.playCount ?: 0,
                        sampleRateHz = sampleRateHz,
                        bitDepth = bitDepth,
                        folderPath = folderPath,
                        folderName = folderName,
                        fileChecksum = hashes.fileChecksum,
                        audioFingerprint = hashes.audioFingerprint,
                        mimeType = mime,
                        isMusicFlag = isMusic,
                        albumArtist = rawAlbumArtist,
                        albumId = albumId
                    )
                }
            }
        } catch (_: Exception) {}

        // Also retain and evaluate existing SAF tracks so custom folders aren't wiped,
        // while pruning SAF tracks whose document URIs are no longer readable on storage.
        val safTracks = existingTracksMap.values.filter { it.id.startsWith("saf_") }
        for (safTrack in safTracks) {
            val isReadable = try {
                context.contentResolver.openFileDescriptor(Uri.parse(safTrack.audioUrl), "r")?.use { true } ?: false
            } catch (_: Exception) {
                false
            }
            if (!isReadable) continue

            totalFilesScanned++
            val safCandidate = AudioScanCandidate(
                id = safTrack.id,
                title = safTrack.title,
                artist = safTrack.artist,
                album = safTrack.album,
                genre = safTrack.genre,
                durationMs = safTrack.durationMs,
                audioUrl = safTrack.audioUrl,
                filePath = safTrack.localFilePath ?: "",
                fileName = safTrack.title,
                folderPath = safTrack.folderPath,
                folderName = safTrack.folderName,
                mimeType = safTrack.mimeType,
                fileFormat = safTrack.fileFormat,
                fileSizeBytes = safTrack.fileSizeBytes,
                bitrateKbps = safTrack.bitrateKbps,
                sampleRateHz = safTrack.sampleRateHz,
                bitDepth = safTrack.bitDepth,
                isMusic = true,
                isFromSafIncludedFolder = true
            )
            val res = SmartAudioClassifier.classify(safCandidate, settings, overridesMap)
            if (res.isIncluded) {
                val validSafCover = AlbumArtworkManager.isStoredArtworkValid(
                    context = context,
                    trackId = safTrack.id,
                    storedCoverUrl = safTrack.coverUrl,
                    albumName = safTrack.album,
                    artistName = safTrack.artist,
                    albumArtist = safTrack.albumArtist,
                    albumId = safTrack.albumId,
                    title = safTrack.title,
                    fileSizeBytes = safTrack.fileSizeBytes
                )
                val resolvedSafCover = if (validSafCover) {
                    safTrack.coverUrl
                } else {
                    AlbumArtworkManager.resolveArtwork(
                        context = context,
                        trackId = safTrack.id,
                        audioUri = Uri.parse(safTrack.audioUrl),
                        filePath = safTrack.localFilePath,
                        albumName = safTrack.album,
                        artistName = safTrack.artist,
                        albumArtist = safTrack.albumArtist,
                        albumId = safTrack.albumId,
                        title = safTrack.title,
                        fileSizeBytes = safTrack.fileSizeBytes
                    )
                }
                includedTracks += if (resolvedSafCover != safTrack.coverUrl) {
                    safTrack.copy(coverUrl = resolvedSafCover)
                } else safTrack
            } else {
                excludedItems += ExcludedAudioEntity(
                    id = safTrack.id,
                    title = safTrack.title,
                    artist = safTrack.artist,
                    album = safTrack.album,
                    durationMs = safTrack.durationMs,
                    audioUrl = safTrack.audioUrl,
                    localFilePath = safTrack.localFilePath ?: "",
                    folderPath = safTrack.folderPath,
                    folderName = safTrack.folderName,
                    fileFormat = safTrack.fileFormat,
                    fileSizeBytes = safTrack.fileSizeBytes,
                    bitrateKbps = safTrack.bitrateKbps,
                    sampleRateHz = safTrack.sampleRateHz,
                    bitDepth = safTrack.bitDepth,
                    categoryName = res.category.name,
                    exclusionReason = res.reason,
                    mediaStoreFlagsSummary = "SAF",
                    isAutoExcluded = overridesMap[safTrack.id] == null
                )
            }
        }

        // Duplicate Audio Detection Pass
        onProgress(
            ScanProgressState(
                isScanning = true,
                phase = "Checking for duplicate audio...",
                currentFileName = "",
                processedCount = totalFilesScanned,
                totalCount = totalFilesScanned
            )
        )

        val dedupedIncluded = includedTracks.distinctBy { it.id }
        val duplicateGroups = DuplicateDetectionEngine.detectDuplicates(dedupedIncluded, ignoredSignatures)
        val duplicateTracksCount = duplicateGroups.sumOf { (it.tracks.size - 1).coerceAtLeast(0) }

        val finalLibraryTracks: List<Track>
        if (settings.isSmartScannerEnabled && settings.excludeDuplicates && duplicateGroups.isNotEmpty()) {
            val secondaryDuplicateIds = duplicateGroups
                .flatMap { group -> group.tracks.filter { it.id != group.recommendedTrackId }.map { it.id } }
                .toSet()

            finalLibraryTracks = dedupedIncluded.filter { it.id !in secondaryDuplicateIds }
            dedupedIncluded.filter { it.id in secondaryDuplicateIds }.forEach { dup ->
                excludedItems += ExcludedAudioEntity(
                    id = dup.id,
                    title = dup.title,
                    artist = dup.artist,
                    album = dup.album,
                    durationMs = dup.durationMs,
                    audioUrl = dup.audioUrl,
                    localFilePath = dup.localFilePath ?: "",
                    folderPath = dup.folderPath,
                    folderName = dup.folderName,
                    fileFormat = dup.fileFormat,
                    fileSizeBytes = dup.fileSizeBytes,
                    bitrateKbps = dup.bitrateKbps,
                    sampleRateHz = dup.sampleRateHz,
                    bitDepth = dup.bitDepth,
                    categoryName = ExclusionCategory.DUPLICATE_TRACK.name,
                    exclusionReason = "Lower-quality duplicate (${dup.fileFormat} ${dup.bitrateKbps} kbps)",
                    mediaStoreFlagsSummary = "DUPLICATE",
                    isAutoExcluded = true
                )
            }
        } else {
            finalLibraryTracks = dedupedIncluded
        }

        val dedupedExcluded = excludedItems.distinctBy { it.id }

        // Synchronize Room database inside ONE atomic transaction so InvalidationTracker
        // fires ONCE at completion instead of 40+ times mid-scan.
        SoniqPerformanceMonitor.measureDbQuery {
            val finalIds = finalLibraryTracks.mapTo(HashSet(finalLibraryTracks.size)) { it.id }
            val staleIds = existingTracksMap.keys.filter { it !in finalIds }
            db.withTransaction {
                if (staleIds.isNotEmpty()) {
                    staleIds.chunked(400).forEach { batch ->
                        trackDao.deleteTracksByIds(batch)
                    }
                }
                if (finalLibraryTracks.isNotEmpty()) {
                    finalLibraryTracks.chunked(250).forEach { batch ->
                        trackDao.insertTracks(batch)
                    }
                }

                excludedAudioDao.clearAll()
                if (dedupedExcluded.isNotEmpty()) {
                    dedupedExcluded.chunked(250).forEach { batch ->
                        excludedAudioDao.insertExcludedAudio(batch)
                    }
                }
            }
        }

        val durationMs = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
        val report = ScanReport(
            totalFilesScanned = totalFilesScanned,
            genuineMusicFound = finalLibraryTracks.size,
            ringtonesExcluded = ringtonesExcluded,
            notificationsExcluded = notificationsExcluded,
            alarmsExcluded = alarmsExcluded,
            systemSoundsExcluded = systemSoundsExcluded,
            voiceRecordingsExcluded = voiceRecordingsExcluded,
            shortClipsExcluded = shortClipsExcluded,
            folderExcluded = folderExcluded,
            duplicatesDetected = duplicateTracksCount,
            unsupportedFiles = unsupportedFiles,
            missingMetadataFiles = missingMetadataFiles,
            scanDurationMs = durationMs,
            timestamp = System.currentTimeMillis()
        )

        scanHistoryDao.insertScanHistory(
            ScanHistoryEntity(
                timestamp = report.timestamp,
                totalFilesScanned = report.totalFilesScanned,
                genuineMusicFound = report.genuineMusicFound,
                ringtonesExcluded = report.ringtonesExcluded,
                notificationsExcluded = report.notificationsExcluded,
                alarmsExcluded = report.alarmsExcluded,
                systemSoundsExcluded = report.systemSoundsExcluded,
                voiceRecordingsExcluded = report.voiceRecordingsExcluded,
                shortClipsExcluded = report.shortClipsExcluded,
                folderExcluded = report.folderExcluded,
                duplicatesDetected = report.duplicatesDetected,
                unsupportedFiles = report.unsupportedFiles,
                missingMetadataFiles = report.missingMetadataFiles,
                scanDurationMs = report.scanDurationMs
            )
        )

        onProgress(
            ScanProgressState(
                isScanning = false,
                phase = "Completed",
                currentFileName = "",
                processedCount = totalFilesScanned,
                totalCount = totalFilesScanned
            )
        )

        report
        }
    }

    // Manual Recursive Folder Scanning via SAF
    suspend fun scanCustomFolder(
        folderUri: Uri,
        settings: SmartScannerSettings = settingsRepository.loadSettings().smartScannerSettings
    ): Int = withContext(Dispatchers.IO) {
        var addedCount = 0
        try {
            val rootDocId = DocumentsContract.getTreeDocumentId(folderUri)
            val folderQueue = ArrayDeque<String>()
            val visitedDocIds = HashSet<String>()
            folderQueue.addLast(rootDocId)

            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )

            val overridesMap = userAudioOverrideDao.getAllOverridesList().associateBy { it.trackId }
            val tracksToInsert = mutableListOf<Track>()
            val folderDisplayName = Uri.decode(rootDocId).substringAfterLast('/').substringAfterLast(':').ifBlank { "Selected Folder" }

            while (folderQueue.isNotEmpty() && visitedDocIds.size < 500) {
                val currentFolderDocId = folderQueue.removeFirst()
                if (!visitedDocIds.add(currentFolderDocId)) continue

                val docUri = DocumentsContract.buildChildDocumentsUriUsingTree(folderUri, currentFolderDocId)
                val cursor = try {
                    context.contentResolver.query(docUri, projection, null, null, null)
                } catch (_: Exception) {
                    null
                }

                cursor?.use {
                    val idCol = it.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = it.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = it.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeCol = it.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    if (idCol == -1) return@use

                    while (it.moveToNext()) {
                        val docId = it.getString(idCol) ?: continue
                        val name = if (nameCol != -1) (it.getString(nameCol) ?: "Track") else "Track"
                        val mime = if (mimeCol != -1) (it.getString(mimeCol) ?: "") else ""
                        val size = if (sizeCol != -1) it.getLong(sizeCol) else 0L

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            folderQueue.addLast(docId)
                            continue
                        }

                        val isAudio = mime.startsWith("audio/") ||
                            listOf(".mp3", ".flac", ".wav", ".m4a", ".aac", ".ogg", ".opus", ".wma")
                                .any { ext -> name.endsWith(ext, ignoreCase = true) }

                        if (isAudio) {
                            val fileUri = DocumentsContract.buildDocumentUriUsingTree(folderUri, docId)
                            val trackId = "saf_${docId.hashCode()}"
                            val existing = trackDao.getTrackById(trackId)
                            val format = resolveFormat(name, mime)

                            var title = existing?.title?.takeIf { t -> t.isNotBlank() } ?: name.substringBeforeLast(".")
                            var artist = existing?.artist?.takeIf { a -> a.isNotBlank() } ?: "Local Folder"
                            var album = existing?.album?.takeIf { al -> al.isNotBlank() } ?: "Imported Audio"
                            var albumArtist = existing?.albumArtist.orEmpty()
                            var duration = existing?.durationMs ?: 0L
                            var bitrateKbps = existing?.bitrateKbps ?: if (format == "FLAC") 1024 else 320

                            val needsTagRead = existing == null || existing.durationMs <= 0L || existing.fileSizeBytes != size
                            if (needsTagRead) {
                                val retriever = MediaMetadataRetriever()
                                try {
                                    retriever.setDataSource(context, fileUri)
                                    title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                                        ?.takeIf { t -> t.isNotBlank() } ?: name.substringBeforeLast(".")
                                    artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                                        ?.takeIf { a -> a.isNotBlank() } ?: "Local Folder"
                                    album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                                        ?.takeIf { al -> al.isNotBlank() } ?: "Imported Audio"
                                    albumArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                                        ?.trim().orEmpty()
                                    duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                                        ?.toLongOrNull() ?: 210_000L
                                    val br = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                                        ?.toIntOrNull()
                                    if (br != null && br > 0) bitrateKbps = (br / 1000).coerceAtLeast(64)
                                } catch (_: Exception) {
                                    if (duration <= 0L) duration = 210_000L
                                } finally {
                                    try { retriever.release() } catch (_: Exception) {}
                                }
                            }

                            val candidate = AudioScanCandidate(
                                id = trackId,
                                title = title,
                                artist = artist,
                                album = album,
                                albumArtist = albumArtist,
                                durationMs = duration,
                                audioUrl = fileUri.toString(),
                                filePath = fileUri.toString(),
                                fileName = name,
                                folderPath = folderUri.toString(),
                                folderName = folderDisplayName,
                                mimeType = mime,
                                fileFormat = format,
                                fileSizeBytes = size,
                                bitrateKbps = bitrateKbps,
                                isMusic = true,
                                isFromSafIncludedFolder = true
                            )

                            val classification = SmartAudioClassifier.classify(candidate, settings, overridesMap)
                            if (!classification.isIncluded) {
                                excludedAudioDao.insertSingleExcludedAudio(
                                    ExcludedAudioEntity(
                                        id = trackId,
                                        title = title,
                                        artist = artist,
                                        album = album,
                                        durationMs = duration,
                                        audioUrl = fileUri.toString(),
                                        localFilePath = fileUri.toString(),
                                        folderPath = folderUri.toString(),
                                        folderName = folderDisplayName,
                                        fileFormat = format,
                                        fileSizeBytes = size,
                                        bitrateKbps = bitrateKbps,
                                        sampleRateHz = if (format == "FLAC") 48000 else 44100,
                                        bitDepth = if (format == "FLAC") 24 else 16,
                                        categoryName = classification.category.name,
                                        exclusionReason = classification.reason,
                                        mediaStoreFlagsSummary = "SAF",
                                        isAutoExcluded = true
                                    )
                                )
                                continue
                            }

                            val reuseSafArtwork = existing != null && AlbumArtworkManager.isStoredArtworkValid(
                                context = context,
                                trackId = trackId,
                                storedCoverUrl = existing.coverUrl,
                                albumName = album,
                                artistName = artist,
                                albumArtist = albumArtist,
                                title = title,
                                fileSizeBytes = size
                            )
                            val artworkUri = if (reuseSafArtwork) {
                                existing!!.coverUrl
                            } else {
                                AlbumArtworkManager.resolveArtwork(
                                    context = context,
                                    trackId = trackId,
                                    audioUri = fileUri,
                                    filePath = null,
                                    albumName = album,
                                    artistName = artist,
                                    albumArtist = albumArtist,
                                    title = title,
                                    fileSizeBytes = size
                                )
                            }

                            val hashes = if (existing != null && existing.fileSizeBytes == size && existing.fileChecksum.isNotBlank()) {
                                DuplicateDetectionEngine.FileHashes(existing.fileChecksum, existing.audioFingerprint)
                            } else {
                                DuplicateDetectionEngine.computeHashes(context, fileUri, null)
                            }

                            val sampleRate = if (format == "FLAC") 48000 else 44100
                            val bitDepth = if (format == "FLAC") 24 else 16

                            tracksToInsert += Track(
                                id = trackId,
                                title = title,
                                artist = artist,
                                album = album,
                                durationMs = duration,
                                audioUrl = fileUri.toString(),
                                coverUrl = artworkUri,
                                qualityBadge = buildQualityBadge(format, bitrateKbps, sampleRate, bitDepth),
                                genre = "Custom Folder",
                                lyrics = existing?.lyrics ?: "",
                                isFavorite = existing?.isFavorite ?: false,
                                isDownloaded = true,
                                localFilePath = fileUri.toString(),
                                bitrateKbps = bitrateKbps,
                                fileFormat = format,
                                fileSizeBytes = size,
                                sampleRateHz = sampleRate,
                                bitDepth = bitDepth,
                                playCount = existing?.playCount ?: 0,
                                dateAdded = existing?.dateAdded ?: System.currentTimeMillis(),
                                folderPath = folderUri.toString(),
                                folderName = folderDisplayName,
                                fileChecksum = hashes.fileChecksum,
                                audioFingerprint = hashes.audioFingerprint,
                                mimeType = mime,
                                isMusicFlag = true,
                                albumArtist = albumArtist
                            )
                        }
                    }
                }
            }

            if (tracksToInsert.isNotEmpty()) {
                tracksToInsert.chunked(250).forEach { batch ->
                    trackDao.insertTracks(batch)
                }
                addedCount = tracksToInsert.size
            }
        } catch (_: Exception) {}
        addedCount
    }

    /**
     * Manual override (Include excluded file as Music, or exclude a library track as Ringtone/Alarm/etc.)
     */
    suspend fun applyUserAudioDecision(
        trackId: String,
        audioUrl: String,
        filePath: String,
        decision: UserOverrideDecision
    ) = withContext(Dispatchers.IO) {
        userAudioOverrideDao.upsertOverride(
            UserAudioOverrideEntity(
                trackId = trackId,
                audioUrl = audioUrl,
                filePath = filePath,
                decision = decision.name
            )
        )

        if (decision == UserOverrideDecision.INCLUDE_MUSIC) {
            val excluded = excludedAudioDao.getAllExcludedAudioList().find { it.id == trackId }
            if (excluded != null) {
                val uri = try { Uri.parse(excluded.audioUrl) } catch (_: Exception) { null }
                val artwork = AlbumArtworkManager.resolveArtwork(
                    context = context,
                    trackId = excluded.id,
                    audioUri = uri,
                    filePath = excluded.localFilePath.ifBlank { null },
                    albumName = excluded.album,
                    artistName = excluded.artist
                )
                val hashes = DuplicateDetectionEngine.computeHashes(
                    context = context,
                    uri = uri,
                    filePath = excluded.localFilePath.ifBlank { null }
                )
                val promotedTrack = Track(
                    id = excluded.id,
                    title = excluded.title,
                    artist = excluded.artist,
                    album = excluded.album,
                    durationMs = excluded.durationMs.coerceAtLeast(1000L),
                    audioUrl = excluded.audioUrl,
                    coverUrl = artwork,
                    qualityBadge = buildQualityBadge(
                        excluded.fileFormat,
                        excluded.bitrateKbps,
                        excluded.sampleRateHz,
                        excluded.bitDepth
                    ),
                    genre = "Device Storage",
                    isDownloaded = true,
                    localFilePath = excluded.localFilePath.ifBlank { null },
                    bitrateKbps = excluded.bitrateKbps,
                    fileFormat = excluded.fileFormat,
                    fileSizeBytes = excluded.fileSizeBytes,
                    sampleRateHz = excluded.sampleRateHz,
                    bitDepth = excluded.bitDepth,
                    folderPath = excluded.folderPath,
                    folderName = excluded.folderName,
                    fileChecksum = hashes.fileChecksum,
                    audioFingerprint = hashes.audioFingerprint
                )
                trackDao.insertTrack(promotedTrack)
                excludedAudioDao.deleteById(trackId)
            }
        } else {
            val existingTrack = trackDao.getTrackById(trackId)
            if (existingTrack != null) {
                val category = when (decision) {
                    UserOverrideDecision.MARK_RINGTONE -> ExclusionCategory.RINGTONE
                    UserOverrideDecision.MARK_NOTIFICATION -> ExclusionCategory.NOTIFICATION
                    UserOverrideDecision.MARK_ALARM -> ExclusionCategory.ALARM
                    UserOverrideDecision.EXCLUDE_MANUAL -> ExclusionCategory.USER_EXCLUDED
                    UserOverrideDecision.INCLUDE_MUSIC -> ExclusionCategory.NONE
                }
                excludedAudioDao.insertSingleExcludedAudio(
                    ExcludedAudioEntity(
                        id = existingTrack.id,
                        title = existingTrack.title,
                        artist = existingTrack.artist,
                        album = existingTrack.album,
                        durationMs = existingTrack.durationMs,
                        audioUrl = existingTrack.audioUrl,
                        localFilePath = existingTrack.localFilePath ?: "",
                        folderPath = existingTrack.folderPath,
                        folderName = existingTrack.folderName,
                        fileFormat = existingTrack.fileFormat,
                        fileSizeBytes = existingTrack.fileSizeBytes,
                        bitrateKbps = existingTrack.bitrateKbps,
                        sampleRateHz = existingTrack.sampleRateHz,
                        bitDepth = existingTrack.bitDepth,
                        categoryName = category.name,
                        exclusionReason = decision.displayName,
                        mediaStoreFlagsSummary = "USER_OVERRIDE",
                        isAutoExcluded = false
                    )
                )
                trackDao.deleteTrackById(trackId)
            }
        }
    }

    suspend fun clearUserOverride(trackId: String) = withContext(Dispatchers.IO) {
        userAudioOverrideDao.deleteOverride(trackId)
    }

    suspend fun ignoreDuplicateGroup(groupSignature: String) = withContext(Dispatchers.IO) {
        ignoredDuplicateDao.ignoreGroup(IgnoredDuplicateGroupEntity(groupSignature = groupSignature))
    }

    suspend fun mergeDuplicateMetadata(group: DuplicateGroup, chosenTrack: Track) = withContext(Dispatchers.IO) {
        val richTrack = group.tracks
            .sortedByDescending {
                var metaScore = 0
                if (!it.artist.equals("Unknown Artist", true)) metaScore += 2
                if (!it.album.equals("Local Audio", true) && !it.album.equals("Unknown Album", true)) metaScore += 2
                if (it.coverUrl.isNotBlank()) metaScore += 3
                if (it.genre.isNotBlank() && !it.genre.equals("Device Storage", true)) metaScore += 1
                if (it.releaseYear > 1900) metaScore += 1
                metaScore
            }
            .firstOrNull() ?: chosenTrack

        val mergedTitle = if (chosenTrack.title.startsWith("Unknown", true)) richTrack.title else chosenTrack.title
        val mergedArtist = if (chosenTrack.artist.equals("Unknown Artist", true)) richTrack.artist else chosenTrack.artist
        val mergedAlbum = if (chosenTrack.album.equals("Local Audio", true) || chosenTrack.album.equals("Unknown Album", true)) {
            richTrack.album
        } else chosenTrack.album
        val mergedCover = chosenTrack.coverUrl.ifBlank { richTrack.coverUrl }
        val mergedGenre = if (chosenTrack.genre.equals("Device Storage", true)) richTrack.genre else chosenTrack.genre
        val mergedYear = if (chosenTrack.releaseYear <= 1900) richTrack.releaseYear else chosenTrack.releaseYear

        trackDao.updateTrackMetadata(
            trackId = chosenTrack.id,
            title = mergedTitle,
            artist = mergedArtist,
            album = mergedAlbum,
            genre = mergedGenre,
            year = mergedYear,
            coverUrl = mergedCover
        )
    }

    /**
     * Safely deletes a physical audio file from storage after explicit user confirmation.
     * Supports Android 10 RecoverableSecurityException and Android 11+ MediaStore.createDeleteRequest.
     */
    suspend fun deleteTrackFile(track: Track): FileDeleteResult = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(track.audioUrl)
            if (track.audioUrl.startsWith("content://media/")) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    try {
                        val rows = context.contentResolver.delete(uri, null, null)
                        if (rows > 0) {
                            finalizeTrackDeleted(track.id)
                            return@withContext FileDeleteResult.Deleted
                        }
                    } catch (_: SecurityException) {
                        // Scoped storage requires system MediaStore confirmation
                    }
                    val pendingIntent = MediaStore.createDeleteRequest(
                        context.contentResolver,
                        listOf(uri)
                    )
                    return@withContext FileDeleteResult.RequiresSystemConfirmation(pendingIntent.intentSender, track)
                } else {
                    try {
                        val rows = context.contentResolver.delete(uri, null, null)
                        if (rows > 0) {
                            finalizeTrackDeleted(track.id)
                            return@withContext FileDeleteResult.Deleted
                        }
                    } catch (e: SecurityException) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                            return@withContext FileDeleteResult.RequiresSystemConfirmation(
                                e.userAction.actionIntent.intentSender,
                                track
                            )
                        }
                    }
                }
            } else if (track.audioUrl.startsWith("content://")) {
                if (DocumentsContract.deleteDocument(context.contentResolver, uri)) {
                    finalizeTrackDeleted(track.id)
                    return@withContext FileDeleteResult.Deleted
                }
            }

            val path = track.localFilePath
            if (!path.isNullOrBlank()) {
                val file = File(path)
                if (file.exists() && file.delete()) {
                    finalizeTrackDeleted(track.id)
                    return@withContext FileDeleteResult.Deleted
                }
            }

            FileDeleteResult.Failed("Android storage permission prevented deleting ${track.title}")
        } catch (e: Exception) {
            FileDeleteResult.Failed(e.localizedMessage ?: "Failed to delete file")
        }
    }

    suspend fun finalizeTrackDeleted(trackId: String) = withContext(Dispatchers.IO) {
        trackDao.deleteTrackById(trackId)
        excludedAudioDao.deleteById(trackId)
    }

    suspend fun updateTrackArtwork(trackId: String, imageUri: Uri): String = withContext(Dispatchers.IO) {
        val savedPath = AlbumArtworkManager.saveCustomTrackArtwork(context, trackId, imageUri)
        if (!savedPath.isNullOrBlank()) {
            trackDao.updateTrackCoverUrl(trackId, savedPath)
            savedPath
        } else {
            ""
        }
    }

    suspend fun updateAlbumArtwork(album: String, artist: String?, imageUri: Uri): String = withContext(Dispatchers.IO) {
        val savedPath = AlbumArtworkManager.saveCustomAlbumArtwork(context, album, artist, imageUri)
        if (!savedPath.isNullOrBlank()) {
            val cleanArtistName = artist?.trim().orEmpty()
            if (cleanArtistName.isNotBlank() && !AlbumArtworkManager.isGenericArtist(cleanArtistName)) {
                trackDao.updateAlbumCoverUrlByArtist(album, cleanArtistName, savedPath)
            } else {
                trackDao.updateAlbumCoverUrl(album, savedPath)
            }
            savedPath
        } else {
            ""
        }
    }

    suspend fun removeCustomArtwork(trackId: String, album: String? = null, artist: String? = null): String = withContext(Dispatchers.IO) {
        AlbumArtworkManager.removeCustomTrackArtwork(context, trackId)
        if (!album.isNullOrBlank()) {
            AlbumArtworkManager.removeCustomAlbumArtwork(context, album, artist)
        }
        val targetTrack = trackDao.getTrackById(trackId)
        var restoredTrackCover = ""
        if (targetTrack != null) {
            val audioUri = runCatching { Uri.parse(targetTrack.audioUrl) }.getOrNull()
            restoredTrackCover = AlbumArtworkManager.resolveArtwork(
                context = context,
                trackId = targetTrack.id,
                audioUri = audioUri,
                filePath = targetTrack.localFilePath,
                albumName = targetTrack.album,
                artistName = targetTrack.artist,
                albumArtist = targetTrack.albumArtist,
                albumId = targetTrack.albumId,
                title = targetTrack.title,
                fileSizeBytes = targetTrack.fileSizeBytes
            )
            trackDao.updateTrackCoverUrl(targetTrack.id, restoredTrackCover)
        } else {
            trackDao.updateTrackCoverUrl(trackId, "")
        }

        if (!album.isNullOrBlank() && AlbumArtworkManager.isValidAlbumArtist(album, artist)) {
            val albumTracks = trackDao.getTracksByAlbum(album).filter {
                it.id != trackId && (artist.isNullOrBlank() || it.artist.equals(artist, ignoreCase = true) || it.albumArtist.equals(artist, ignoreCase = true))
            }
            for (other in albumTracks) {
                val otherUri = runCatching { Uri.parse(other.audioUrl) }.getOrNull()
                val restored = AlbumArtworkManager.resolveArtwork(
                    context = context,
                    trackId = other.id,
                    audioUri = otherUri,
                    filePath = other.localFilePath,
                    albumName = other.album,
                    artistName = other.artist,
                    albumArtist = other.albumArtist,
                    albumId = other.albumId,
                    title = other.title,
                    fileSizeBytes = other.fileSizeBytes
                )
                trackDao.updateTrackCoverUrl(other.id, restored)
            }
        }
        restoredTrackCover
    }

    /**
     * Repairs any tracks whose artwork cache files were removed by OS storage cleaners.
     */
    suspend fun healMissingCachedArtwork(): Int = withContext(Dispatchers.IO) {
        var healedCount = 0
        try {
            val tracks = trackDao.getAllTracksList()
            for (track in tracks) {
                if (track.coverUrl.isNotBlank() &&
                    AlbumArtworkManager.isArtworkCacheUri(track.coverUrl) &&
                    !AlbumArtworkManager.isArtworkUriAccessible(track.coverUrl, context)
                ) {
                    val repaired = AlbumArtworkManager.rehydrateTrackArtwork(context, track)
                    if (repaired != track.coverUrl) {
                        trackDao.updateTrackCoverUrl(track.id, repaired)
                        healedCount++
                    }
                }
            }
        } catch (_: Exception) {}
        healedCount
    }

    suspend fun clearAndRescanLibrary(
        settings: SmartScannerSettings = settingsRepository.loadSettings().smartScannerSettings,
        onProgress: (ScanProgressState) -> Unit = {}
    ): ScanReport = withContext(Dispatchers.IO) {
        scanLocalDeviceAudio(settings = settings, onProgress = onProgress)
    }

    private fun Cursor.getSafeString(colIndex: Int): String {
        if (colIndex == -1) return ""
        return try { getString(colIndex) ?: "" } catch (_: Exception) { "" }
    }

    private fun cleanDisplayTitle(rawTitle: String, fileName: String): String {
        val trimmed = rawTitle.trim()
        if (trimmed.isNotEmpty() && !trimmed.equals("<unknown>", ignoreCase = true)) {
            return trimmed
        }
        return fileName.substringBeforeLast(".").ifBlank { "Unknown Track" }
    }

    private fun cleanArtist(rawArtist: String): String {
        val trimmed = rawArtist.trim()
        return if (trimmed.isEmpty() || trimmed.equals("<unknown>", ignoreCase = true)) {
            "Unknown Artist"
        } else trimmed
    }

    private fun cleanAlbum(rawAlbum: String): String {
        val trimmed = rawAlbum.trim()
        return if (trimmed.isEmpty() || trimmed.equals("<unknown>", ignoreCase = true)) {
            "Local Audio"
        } else trimmed
    }

    private fun resolveFormat(path: String, mime: String): String {
        val ext = if (path.contains(".")) path.substringAfterLast(".").uppercase(Locale.US) else ""
        if (ext in listOf("MP3", "FLAC", "WAV", "AAC", "M4A", "OGG", "OPUS", "WMA", "ALAC", "AIFF", "AMR", "3GP")) {
            return ext
        }
        return when {
            mime.contains("flac", ignoreCase = true) -> "FLAC"
            mime.contains("wav", ignoreCase = true) -> "WAV"
            mime.contains("mp4", ignoreCase = true) || mime.contains("m4a", ignoreCase = true) -> "M4A"
            mime.contains("aac", ignoreCase = true) -> "AAC"
            mime.contains("ogg", ignoreCase = true) -> "OGG"
            mime.contains("opus", ignoreCase = true) -> "OPUS"
            mime.contains("wma", ignoreCase = true) -> "WMA"
            mime.contains("amr", ignoreCase = true) -> "AMR"
            mime.contains("mpeg", ignoreCase = true) -> "MP3"
            else -> ext.ifBlank { "MP3" }
        }
    }

    private fun resolveBitrateKbps(
        rawBitrateBps: Int,
        format: String,
        sizeBytes: Long,
        durationMs: Long,
        existing: Track?
    ): Int {
        if (rawBitrateBps > 0) return (rawBitrateBps / 1000).coerceAtLeast(32)
        if (existing != null && existing.bitrateKbps > 0) return existing.bitrateKbps
        if (sizeBytes > 0 && durationMs > 1000) {
            val calculated = ((sizeBytes * 8L) / durationMs).toInt()
            if (calculated in 32..9600) return calculated
        }
        return when (format.uppercase(Locale.US)) {
            "FLAC" -> 1024
            "WAV", "AIFF" -> 1411
            "OPUS", "OGG", "AAC", "M4A" -> 256
            else -> 320
        }
    }

    private fun resolveMissingDuration(uri: Uri, path: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            if (path.isNotBlank() && File(path).exists()) {
                retriever.setDataSource(path)
            } else {
                retriever.setDataSource(context, uri)
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
    }

    private fun resolveSampleRate(format: String, uri: Uri, path: String): Int {
        return if (format.equals("FLAC", true) || format.equals("WAV", true)) 48000 else 44100
    }

    private fun resolveBitDepth(format: String, sampleRateHz: Int): Int {
        return when {
            format.equals("FLAC", true) || format.equals("ALAC", true) -> if (sampleRateHz >= 48000) 24 else 16
            format.equals("WAV", true) -> 24
            else -> 16
        }
    }

    private fun buildQualityBadge(format: String, bitrateKbps: Int, sampleRateHz: Int, bitDepth: Int): String {
        val upper = format.uppercase(Locale.US)
        return when {
            upper in setOf("FLAC", "WAV", "ALAC", "AIFF") && (bitDepth >= 24 || sampleRateHz >= 48000) -> "$upper HI-RES"
            upper in setOf("FLAC", "WAV", "ALAC", "AIFF") -> "$upper LOSSLESS"
            else -> "$upper ${bitrateKbps}K"
        }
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
