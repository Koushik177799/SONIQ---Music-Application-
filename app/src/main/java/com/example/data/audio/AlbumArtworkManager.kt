package com.example.data.audio

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import coil.imageLoader
import coil.memory.MemoryCache
import com.example.data.model.Track
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Advanced Offline Album Artwork Engine for SONIQ.
 *
 * Strictly offline (zero online searches). Resolves authentic artwork using deterministic
 * metadata matching & deduplicated local caching in strict priority order:
 * 1. User-customized track artwork (versioned files in filesDir for instant cache-busting)
 * 2. User-customized album artwork (verified album + artist, never generic placeholders)
 * 3. Validated cached artwork (invalidated automatically if file size or metadata changes)
 * 4. Embedded audio metadata artwork (MP3, FLAC, WAV, AAC, M4A, OGG, OPUS)
 * 5. Android MediaStore album artwork (via ALBUM_ID thumbnail / albumart URI)
 * 6. Local folder artwork (cover.*, folder.*, album.*, front.*, artwork.* in album folders)
 * 7. Verified same-album + same-artist artwork
 * 8. Clean default fallback ("") -> rendered as clean music note icon in UI
 */
object AlbumArtworkManager {

    private const val PREFS_NAME = "soniq_artwork_engine_prefs"
    private const val KEY_TRACK_INDEX_PREFIX = "track_idx_"
    private const val KEY_ALBUM_INDEX_PREFIX = "album_idx_"
    private const val KEY_CUSTOM_TRACK_PATH_PREFIX = "custom_track_path_"
    private const val KEY_CUSTOM_ALBUM_PATH_PREFIX = "custom_album_path_"

    private const val MAX_CACHE_DIMENSION = 512
    private const val MAX_CUSTOM_DIMENSION = 1024

    private val FOLDER_ARTWORK_CANDIDATES = listOf(
        "cover.jpg", "cover.jpeg", "cover.png", "cover.webp",
        "folder.jpg", "folder.jpeg", "folder.png", "folder.webp",
        "album.jpg", "album.jpeg", "album.png", "album.webp",
        "front.jpg", "front.jpeg", "front.png", "front.webp",
        "artwork.jpg", "artwork.jpeg", "artwork.png", "artwork.webp"
    )

    private val GENERIC_ALBUM_TOKENS = setOf(
        "", "<unknown>", "unknown", "unknown album", "local audio",
        "imported audio", "music", "audio", "recordings", "downloads",
        "download", "ringtones", "notifications", "alarms", "misc"
    )

    private val GENERIC_ARTIST_TOKENS = setOf(
        "", "<unknown>", "unknown", "unknown artist", "various artists",
        "various", "device storage", "local artist", "audio"
    )

    private val SHARED_DUMP_FOLDERS = setOf(
        "download", "downloads", "music", "audio", "recordings",
        "sound_recorder", "voicerecorder", "whatsapp audio",
        "telegram audio", "bluetooth", "documents", "dcim", "0"
    )

    // Thread-safe bounded in-memory hot lookup caches
    private const val MAX_MEMORY_CACHE_ENTRIES = 2000
    private val memoryTrackCache = ConcurrentHashMap<String, Pair<String, String>>() // trackId -> (signature, uri)
    private val memoryAlbumCache = ConcurrentHashMap<String, String>() // verifiedAlbumKey -> uri

    private fun putMemoryTrack(key: String, value: Pair<String, String>) {
        if (memoryTrackCache.size >= MAX_MEMORY_CACHE_ENTRIES) {
            memoryTrackCache.clear()
        }
        memoryTrackCache[key] = value
    }

    private fun putMemoryAlbum(key: String, value: String) {
        if (memoryAlbumCache.size >= MAX_MEMORY_CACHE_ENTRIES) {
            memoryAlbumCache.clear()
        }
        memoryAlbumCache[key] = value
    }

    /**
     * Resolves accurate album artwork offline using full metadata validation.
     */
    fun resolveArtwork(
        context: Context,
        trackId: String,
        audioUri: Uri?,
        filePath: String?,
        albumName: String?,
        artistName: String?,
        albumArtist: String? = null,
        albumId: Long = -1L,
        title: String? = null,
        fileSizeBytes: Long = 0L
    ): String {
        val cleanTrackId = sanitizeId(trackId)
        val effectiveArtist = albumArtist?.trim().takeIf { !it.isNullOrBlank() } ?: artistName
        val verifiedAlbumKey = createVerifiedAlbumKey(albumName, effectiveArtist)
        val signature = buildMetadataSignature(
            fileSizeBytes = fileSizeBytes,
            albumId = albumId,
            album = albumName,
            artist = effectiveArtist,
            title = title
        )

        // 1. User-customized individual track artwork (highest priority)
        val customTrackFile = resolveExistingCustomTrackFile(context, cleanTrackId)
        if (customTrackFile != null) {
            val uriStr = Uri.fromFile(customTrackFile).toString()
            saveTrackIndex(context, cleanTrackId, signature, uriStr)
            return uriStr
        }

        // 2. User-customized album artwork (ONLY if album + artist are non-generic)
        if (verifiedAlbumKey != null) {
            val customAlbumFile = resolveExistingCustomAlbumFile(context, verifiedAlbumKey)
            if (customAlbumFile != null) {
                val uriStr = Uri.fromFile(customAlbumFile).toString()
                saveTrackIndex(context, cleanTrackId, signature, uriStr)
                return uriStr
            }
        }

        // 3. Validated cached artwork (never short-circuit on empty string so folder/album art can recover)
        val memEntry = memoryTrackCache[cleanTrackId]
        if (memEntry != null && memEntry.first == signature && memEntry.second.isNotBlank()) {
            if (isArtworkUriAccessible(memEntry.second, context)) {
                return memEntry.second
            } else {
                memoryTrackCache.remove(cleanTrackId)
            }
        }

        val persistedEntry = loadTrackIndex(context, cleanTrackId)
        if (persistedEntry != null && persistedEntry.first == signature && persistedEntry.second.isNotBlank()) {
            if (isArtworkUriAccessible(persistedEntry.second, context)) {
                putMemoryTrack(cleanTrackId, persistedEntry)
                return persistedEntry.second
            }
        }

        // 4. Embedded artwork inside audio file (MP3, FLAC, WAV, AAC, M4A, OGG, OPUS)
        val embeddedUri = extractAndCacheEmbeddedArtwork(context, audioUri, filePath)
        if (!embeddedUri.isNullOrBlank()) {
            saveTrackIndex(context, cleanTrackId, signature, embeddedUri)
            if (verifiedAlbumKey != null) {
                saveVerifiedAlbumArtwork(context, verifiedAlbumKey, embeddedUri)
            }
            return embeddedUri
        }

        // 5. Android MediaStore album artwork (via ALBUM_ID)
        if (albumId > 0L) {
            val mediaStoreArtUri = extractAndCacheMediaStoreArtwork(context, albumId)
            if (!mediaStoreArtUri.isNullOrBlank()) {
                saveTrackIndex(context, cleanTrackId, signature, mediaStoreArtUri)
                if (verifiedAlbumKey != null) {
                    saveVerifiedAlbumArtwork(context, verifiedAlbumKey, mediaStoreArtUri)
                }
                return mediaStoreArtUri
            }
        }

        // 6. Local album artwork files in directory
        val folderArtUri = searchFolderArtwork(
            filePath = filePath,
            albumName = albumName,
            trackTitle = title
        )
        if (!folderArtUri.isNullOrBlank()) {
            saveTrackIndex(context, cleanTrackId, signature, folderArtUri)
            if (verifiedAlbumKey != null) {
                saveVerifiedAlbumArtwork(context, verifiedAlbumKey, folderArtUri)
            }
            return folderArtUri
        }

        // 7. Verified same-album + same-artist artwork
        if (verifiedAlbumKey != null) {
            val sharedUri = loadVerifiedAlbumArtwork(context, verifiedAlbumKey)
            if (!sharedUri.isNullOrBlank() && isArtworkUriAccessible(sharedUri, context)) {
                saveTrackIndex(context, cleanTrackId, signature, sharedUri)
                return sharedUri
            }
        }

        // 8. Clean fallback: empty string (renders clean default music icon, never poisoned permanently)
        clearTrackIndex(context, cleanTrackId)
        memoryTrackCache.remove(cleanTrackId)
        return ""
    }

    /**
     * Checks whether an already stored artwork URI is valid and matches current metadata.
     */
    fun isStoredArtworkValid(
        context: Context,
        trackId: String,
        storedCoverUrl: String?,
        albumName: String?,
        artistName: String?,
        albumArtist: String? = null,
        albumId: Long = -1L,
        title: String? = null,
        fileSizeBytes: Long = 0L
    ): Boolean {
        val cleanTrackId = sanitizeId(trackId)
        val customTrack = resolveExistingCustomTrackFile(context, cleanTrackId)
        if (customTrack != null) {
            return storedCoverUrl == Uri.fromFile(customTrack).toString()
        }

        val effectiveArtist = albumArtist?.trim().takeIf { !it.isNullOrBlank() } ?: artistName
        val verifiedAlbumKey = createVerifiedAlbumKey(albumName, effectiveArtist)
        if (verifiedAlbumKey != null) {
            val customAlbum = resolveExistingCustomAlbumFile(context, verifiedAlbumKey)
            if (customAlbum != null) {
                return storedCoverUrl == Uri.fromFile(customAlbum).toString()
            }
        }

        if (storedCoverUrl.isNullOrBlank()) {
            // Re-evaluate blank artwork whenever metadata indicates possible artwork (or album art shared later),
            // instead of poisoning empty artwork permanently.
            val sig = buildMetadataSignature(fileSizeBytes, albumId, albumName, effectiveArtist, title)
            val idx = loadTrackIndex(context, cleanTrackId)
            return idx != null && idx.first == sig && idx.second.isNotBlank() && isArtworkUriAccessible(idx.second, context)
        }

        if (!isArtworkUriAccessible(storedCoverUrl, context)) return false

        val expectedSig = buildMetadataSignature(fileSizeBytes, albumId, albumName, effectiveArtist, title)
        val idx = loadTrackIndex(context, cleanTrackId)
        return idx != null && idx.first == expectedSig && idx.second == storedCoverUrl
    }

    /**
     * Self-healing helper used when cacheDir/artwork_cache has been wiped by Android or the user.
     * Re-extracts authentic artwork off the main thread for the given track.
     */
    fun rehydrateTrackArtwork(context: Context, track: Track): String {
        val cleanTrackId = sanitizeId(track.id)
        memoryTrackCache.remove(cleanTrackId)
        clearTrackIndex(context, cleanTrackId)
        val audioUri = runCatching { Uri.parse(track.audioUrl) }.getOrNull()
        return resolveArtwork(
            context = context,
            trackId = track.id,
            audioUri = audioUri,
            filePath = track.localFilePath,
            albumName = track.album,
            artistName = track.artist,
            albumArtist = track.albumArtist,
            albumId = track.albumId,
            title = track.title,
            fileSizeBytes = track.fileSizeBytes
        )
    }

    fun isArtworkCacheUri(artworkUri: String?): Boolean {
        if (artworkUri.isNullOrBlank()) return false
        return artworkUri.contains("/artwork_cache/") || artworkUri.contains("\\artwork_cache\\")
    }

    private fun extractAndCacheEmbeddedArtwork(
        context: Context,
        audioUri: Uri?,
        filePath: String?
    ): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            val fileExists = !filePath.isNullOrBlank() && File(filePath).let { it.exists() && it.canRead() }
            when {
                fileExists -> retriever.setDataSource(filePath)
                audioUri != null -> retriever.setDataSource(context, audioUri)
                else -> return null
            }

            val pictureBytes = retriever.embeddedPicture
            if (pictureBytes != null && pictureBytes.isNotEmpty()) {
                val bitmap = decodeSampledBitmapFromBytes(pictureBytes, MAX_CACHE_DIMENSION) ?: return null
                return persistDeduplicatedBitmap(context, bitmap)
            }
            null
        } catch (_: Throwable) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {}
        }
    }

    private fun extractAndCacheMediaStoreArtwork(
        context: Context,
        albumId: Long
    ): String? {
        if (albumId <= 0L) return null

        // Modern API 29+ thumbnail loader
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val albumUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI,
                    albumId
                )
                val bitmap = context.contentResolver.loadThumbnail(
                    albumUri,
                    Size(MAX_CACHE_DIMENSION, MAX_CACHE_DIMENSION),
                    null
                )
                if (bitmap.width > 0 && bitmap.height > 0) {
                    return persistDeduplicatedBitmap(context, bitmap)
                }
            } catch (_: Throwable) {}
        }

        // Legacy / Universal MediaStore albumart URI fallback (bounded stream decode)
        return try {
            val legacyAlbumArtUri = Uri.parse("content://media/external/audio/albumart/$albumId")
            val bitmap = decodeSampledBitmapFromContentUri(context, legacyAlbumArtUri, MAX_CACHE_DIMENSION)
            if (bitmap != null) {
                return persistDeduplicatedBitmap(context, bitmap)
            }
            null
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Searches parent directory of an audio file for local cover artwork while preventing
     * accidental cross-contamination inside shared dump folders (Download/, Music/, etc.).
     */
    fun searchFolderArtwork(
        filePath: String?,
        albumName: String? = null,
        trackTitle: String? = null
    ): String? {
        if (filePath.isNullOrBlank()) return null
        return try {
            val audioFile = File(filePath)
            val parentDir = audioFile.parentFile ?: return null
            if (!parentDir.exists() || !parentDir.isDirectory) return null

            val files = parentDir.listFiles() ?: return null
            val imageFiles = files.filter { it.isFile && it.length() > 0L }
            val audioBaseName = audioFile.nameWithoutExtension.trim()
            val cleanAlbum = albumName?.trim()?.takeIf { !isGenericAlbum(it) }
            val cleanTitle = trackTitle?.trim()?.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }

            // Exact filename/album/title matched image always allowed even in shared folders
            val specificCandidates = buildList {
                if (audioBaseName.isNotBlank()) {
                    add("$audioBaseName.jpg")
                    add("$audioBaseName.jpeg")
                    add("$audioBaseName.png")
                    add("$audioBaseName.webp")
                }
                if (!cleanAlbum.isNullOrBlank()) {
                    add("$cleanAlbum.jpg")
                    add("$cleanAlbum.jpeg")
                    add("$cleanAlbum.png")
                    add("$cleanAlbum.webp")
                }
                if (!cleanTitle.isNullOrBlank()) {
                    add("$cleanTitle.jpg")
                    add("$cleanTitle.jpeg")
                    add("$cleanTitle.png")
                    add("$cleanTitle.webp")
                }
            }
            for (candidate in specificCandidates) {
                val matched = imageFiles.firstOrNull { it.name.equals(candidate, ignoreCase = true) }
                if (matched != null && isValidImageHeader(matched)) {
                    return Uri.fromFile(matched).toString()
                }
            }

            // Generic cover.*/folder.* files only allowed in dedicated album folders
            if (!isSharedDumpFolder(parentDir.name)) {
                for (candidate in FOLDER_ARTWORK_CANDIDATES) {
                    val matched = imageFiles.firstOrNull { it.name.equals(candidate, ignoreCase = true) }
                    if (matched != null && isValidImageHeader(matched)) {
                        return Uri.fromFile(matched).toString()
                    }
                }
            }
            null
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Saves user-picked image as permanent custom artwork for an individual track.
     * Uses versioned filenames + EXIF rotation + bounded sampling, returning null if decode fails.
     */
    fun saveCustomTrackArtwork(context: Context, trackId: String, sourceUri: Uri): String? {
        val cleanId = sanitizeId(trackId)
        val previousFile = resolveExistingCustomTrackFile(context, cleanId)
        val versionedFile = File(
            getCustomArtworkDir(context),
            "track_${cleanId}_${System.currentTimeMillis()}.jpg"
        )
        if (!copyImageUriToFile(context, sourceUri, versionedFile, MAX_CUSTOM_DIMENSION)) {
            if (versionedFile.exists()) versionedFile.delete()
            return null
        }

        val resultUri = Uri.fromFile(versionedFile).toString()
        saveCustomFilePathPref(context, KEY_CUSTOM_TRACK_PATH_PREFIX + cleanId, versionedFile.absolutePath)
        cleanupOldCustomFiles(getCustomArtworkDir(context), "track_${cleanId}", versionedFile.name)
        previousFile?.let { evictCoilCachesForUri(context, Uri.fromFile(it).toString()) }
        memoryTrackCache.remove(cleanId)
        clearTrackIndex(context, cleanId)
        return resultUri
    }

    /**
     * Saves user-picked image as permanent custom artwork for an entire album.
     * Guards against generic album names so unrelated tracks are not affected.
     */
    fun saveCustomAlbumArtwork(context: Context, albumName: String?, artistName: String?, sourceUri: Uri): String? {
        val verifiedAlbumKey = createVerifiedAlbumKey(albumName, artistName) ?: return null
        val previousFile = resolveExistingCustomAlbumFile(context, verifiedAlbumKey)
        val versionedFile = File(
            getCustomArtworkDir(context),
            "album_${verifiedAlbumKey}_${System.currentTimeMillis()}.jpg"
        )
        if (!copyImageUriToFile(context, sourceUri, versionedFile, MAX_CUSTOM_DIMENSION)) {
            if (versionedFile.exists()) versionedFile.delete()
            return null
        }

        val resultUri = Uri.fromFile(versionedFile).toString()
        saveCustomFilePathPref(context, KEY_CUSTOM_ALBUM_PATH_PREFIX + verifiedAlbumKey, versionedFile.absolutePath)
        cleanupOldCustomFiles(getCustomArtworkDir(context), "album_${verifiedAlbumKey}", versionedFile.name)
        previousFile?.let { evictCoilCachesForUri(context, Uri.fromFile(it).toString()) }
        putMemoryAlbum(verifiedAlbumKey, resultUri)
        saveVerifiedAlbumArtwork(context, verifiedAlbumKey, resultUri)
        memoryTrackCache.clear()
        return resultUri
    }

    /**
     * Clears user custom artwork for a track and invalidates its cached resolution index.
     */
    fun removeCustomTrackArtwork(context: Context, trackId: String) {
        val cleanId = sanitizeId(trackId)
        resolveExistingCustomTrackFile(context, cleanId)?.let { file ->
            evictCoilCachesForUri(context, Uri.fromFile(file).toString())
            file.delete()
        }
        cleanupOldCustomFiles(getCustomArtworkDir(context), "track_${cleanId}", keepFileName = null)
        clearCustomFilePathPref(context, KEY_CUSTOM_TRACK_PATH_PREFIX + cleanId)
        memoryTrackCache.remove(cleanId)
        clearTrackIndex(context, cleanId)
    }

    /**
     * Clears user custom artwork for an entire verified album.
     */
    fun removeCustomAlbumArtwork(context: Context, albumName: String?, artistName: String?) {
        val verifiedAlbumKey = createVerifiedAlbumKey(albumName, artistName) ?: return
        resolveExistingCustomAlbumFile(context, verifiedAlbumKey)?.let { file ->
            evictCoilCachesForUri(context, Uri.fromFile(file).toString())
            file.delete()
        }
        cleanupOldCustomFiles(getCustomArtworkDir(context), "album_${verifiedAlbumKey}", keepFileName = null)
        clearCustomFilePathPref(context, KEY_CUSTOM_ALBUM_PATH_PREFIX + verifiedAlbumKey)
        memoryAlbumCache.remove(verifiedAlbumKey)
        clearVerifiedAlbumArtwork(context, verifiedAlbumKey)
        memoryTrackCache.clear()
    }

    /**
     * Evicts stale Coil memory & disk cache entries for a replaced or removed artwork URI.
     */
    @Suppress("OPT_IN_USAGE")
    fun evictCoilCachesForUri(context: Context, artworkUri: String?) {
        if (artworkUri.isNullOrBlank()) return
        try {
            val loader = context.imageLoader
            loader.memoryCache?.let { mem ->
                val keysToRemove = mem.keys.filter { it.key.startsWith(artworkUri) }
                keysToRemove.forEach { mem.remove(it) }
                mem.remove(MemoryCache.Key(artworkUri))
            }
            loader.diskCache?.remove(artworkUri)
        } catch (_: Throwable) {}
    }

    /**
     * Loads and scales album artwork bitmap safely for MediaStyle notifications & Lock Screen.
     */
    fun loadArtworkBitmap(context: Context, artworkUri: String?, targetSize: Int = MAX_CACHE_DIMENSION): Bitmap? {
        if (artworkUri.isNullOrBlank()) return null
        return try {
            val uri = Uri.parse(artworkUri)
            when (uri.scheme) {
                "content" -> decodeSampledBitmapFromContentUri(context, uri, targetSize)
                else -> {
                    val file = if (uri.scheme == "file") File(uri.path ?: return null) else File(artworkUri)
                    if (file.exists() && file.length() > 0L) {
                        decodeSampledBitmapFromFile(file.absolutePath, targetSize)
                    } else null
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    // -------------------------------------------------------------------------
    // Pure Metadata & Cache Verification Helpers (JVM Testable)
    // -------------------------------------------------------------------------

    fun isGenericAlbum(album: String?): Boolean {
        val normalized = album?.trim()?.lowercase(Locale.US).orEmpty()
        return normalized in GENERIC_ALBUM_TOKENS
    }

    fun isGenericArtist(artist: String?): Boolean {
        val normalized = artist?.trim()?.lowercase(Locale.US).orEmpty()
        return normalized in GENERIC_ARTIST_TOKENS
    }

    fun isValidAlbumArtist(album: String?, artist: String?): Boolean {
        return !isGenericAlbum(album) && !isGenericArtist(artist)
    }

    fun isSharedDumpFolder(folderName: String?): Boolean {
        val normalized = folderName?.trim()?.lowercase(Locale.US).orEmpty()
        return normalized in SHARED_DUMP_FOLDERS
    }

    fun createVerifiedAlbumKey(album: String?, artist: String?): String? {
        if (!isValidAlbumArtist(album, artist)) return null
        return createAlbumKey(album, artist)
    }

    fun createAlbumKey(album: String?, artist: String?): String {
        val raw = "${album?.trim()?.lowercase(Locale.US).orEmpty()}__${artist?.trim()?.lowercase(Locale.US).orEmpty()}"
        return sha256Short(raw.toByteArray())
    }

    fun buildMetadataSignature(
        fileSizeBytes: Long,
        albumId: Long,
        album: String?,
        artist: String?,
        title: String?
    ): String {
        val normAlbum = album?.trim()?.lowercase(Locale.US).orEmpty()
        val normArtist = artist?.trim()?.lowercase(Locale.US).orEmpty()
        val normTitle = title?.trim()?.lowercase(Locale.US).orEmpty()
        val raw = "$fileSizeBytes|$albumId|$normAlbum|$normArtist|$normTitle"
        return sha256Short(raw.toByteArray())
    }

    fun sha256Short(bytes: ByteArray): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            digest.take(16).joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            bytes.size.toString()
        }
    }

    fun sanitizeId(id: String): String {
        return id.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
    }

    fun isArtworkUriAccessible(artworkUri: String?, context: Context? = null): Boolean {
        if (artworkUri.isNullOrBlank()) return false
        return try {
            val trimmed = artworkUri.trim()
            if (trimmed.startsWith("content://", ignoreCase = true)) {
                if (context == null) true
                else {
                    val parsed = Uri.parse(trimmed)
                    context.contentResolver.openFileDescriptor(parsed, "r")?.use { true } ?: false
                }
            } else {
                val path = if (trimmed.startsWith("file:", ignoreCase = true)) {
                    runCatching { URI(trimmed).path }.getOrNull() ?: trimmed.removePrefix("file://").removePrefix("file:")
                } else {
                    trimmed
                }
                val f = File(path)
                f.exists() && f.isFile && f.length() > 0L
            }
        } catch (_: Throwable) {
            false
        }
    }

    // -------------------------------------------------------------------------
    // Internal Storage & Deduplication Helpers
    // -------------------------------------------------------------------------

    private fun persistDeduplicatedBitmap(context: Context, bitmap: Bitmap): String? {
        return try {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            bitmap.recycle()
            val jpegBytes = out.toByteArray()
            if (jpegBytes.isEmpty()) return null

            val hash = sha256Short(jpegBytes)
            val targetFile = File(getArtworkCacheDir(context), "hash_$hash.jpg")
            if (!targetFile.exists() || targetFile.length() == 0L) {
                FileOutputStream(targetFile).use { fos ->
                    fos.write(jpegBytes)
                    fos.flush()
                }
            }
            Uri.fromFile(targetFile).toString()
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Memory-bounded streaming image copy with automatic EXIF orientation normalization.
     * Avoids allocating entire uncompressed/raw gallery files in heap at once.
     */
    private fun copyImageUriToFile(
        context: Context,
        sourceUri: Uri,
        targetFile: File,
        maxDimension: Int
    ): Boolean {
        return try {
            targetFile.parentFile?.mkdirs()
            val decoded = decodeSampledBitmapFromContentUri(context, sourceUri, maxDimension)
                ?: return false
            val exifOrientation = readExifOrientation(context, sourceUri)
            val oriented = applyExifOrientation(decoded, exifOrientation)
            try {
                FileOutputStream(targetFile).use { fos ->
                    val ok = oriented.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                    fos.flush()
                    ok && targetFile.exists() && targetFile.length() > 0L
                }
            } finally {
                if (oriented !== decoded) {
                    decoded.recycle()
                }
                oriented.recycle()
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun decodeSampledBitmapFromContentUri(
        context: Context,
        uri: Uri,
        targetSize: Int
    ): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return null
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= targetSize &&
                bounds.outHeight / (sampleSize * 2) >= targetSize
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun readExifOrientation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Throwable) {
            bitmap
        }
    }

    private fun decodeSampledBitmapFromBytes(bytes: ByteArray, targetSize: Int): Bitmap? {
        if (bytes.isEmpty()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= targetSize &&
                bounds.outHeight / (sampleSize * 2) >= targetSize
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodeSampledBitmapFromFile(path: String, targetSize: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= targetSize &&
                bounds.outHeight / (sampleSize * 2) >= targetSize
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(path, decodeOpts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun isValidImageHeader(file: File): Boolean {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            bounds.outWidth > 0 && bounds.outHeight > 0
        } catch (_: Throwable) {
            false
        }
    }

    private fun saveTrackIndex(context: Context, cleanTrackId: String, signature: String, uri: String) {
        putMemoryTrack(cleanTrackId, signature to uri)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_TRACK_INDEX_PREFIX$cleanTrackId", "$signature\n$uri")
            .apply()
    }

    private fun loadTrackIndex(context: Context, cleanTrackId: String): Pair<String, String>? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_TRACK_INDEX_PREFIX$cleanTrackId", null) ?: return null
        val splitIdx = raw.indexOf('\n')
        if (splitIdx <= 0) return null
        val sig = raw.substring(0, splitIdx)
        val uri = raw.substring(splitIdx + 1)
        return sig to uri
    }

    private fun clearTrackIndex(context: Context, cleanTrackId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("$KEY_TRACK_INDEX_PREFIX$cleanTrackId")
            .apply()
    }

    private fun saveVerifiedAlbumArtwork(context: Context, verifiedAlbumKey: String, uri: String) {
        putMemoryAlbum(verifiedAlbumKey, uri)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_ALBUM_INDEX_PREFIX$verifiedAlbumKey", uri)
            .apply()
    }

    private fun loadVerifiedAlbumArtwork(context: Context, verifiedAlbumKey: String): String? {
        memoryAlbumCache[verifiedAlbumKey]?.let { return it }
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_ALBUM_INDEX_PREFIX$verifiedAlbumKey", null)
    }

    private fun clearVerifiedAlbumArtwork(context: Context, verifiedAlbumKey: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("$KEY_ALBUM_INDEX_PREFIX$verifiedAlbumKey")
            .apply()
    }

    private fun saveCustomFilePathPref(context: Context, key: String, path: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key, path)
            .apply()
    }

    private fun clearCustomFilePathPref(context: Context, key: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(key)
            .apply()
    }

    private fun resolveExistingCustomTrackFile(context: Context, cleanTrackId: String): File? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val recordedPath = prefs.getString(KEY_CUSTOM_TRACK_PATH_PREFIX + cleanTrackId, null)
        if (!recordedPath.isNullOrBlank()) {
            val f = File(recordedPath)
            if (f.exists() && f.length() > 0L) return f
        }
        val legacy = getLegacyCustomTrackFile(context, cleanTrackId)
        if (legacy.exists() && legacy.length() > 0L) return legacy
        return null
    }

    private fun resolveExistingCustomAlbumFile(context: Context, verifiedAlbumKey: String): File? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val recordedPath = prefs.getString(KEY_CUSTOM_ALBUM_PATH_PREFIX + verifiedAlbumKey, null)
        if (!recordedPath.isNullOrBlank()) {
            val f = File(recordedPath)
            if (f.exists() && f.length() > 0L) return f
        }
        val legacy = getLegacyCustomAlbumFile(context, verifiedAlbumKey)
        if (legacy.exists() && legacy.length() > 0L) return legacy
        return null
    }

    private fun cleanupOldCustomFiles(dir: File, prefix: String, keepFileName: String?) {
        try {
            dir.listFiles()?.forEach { file ->
                if ((file.name == "$prefix.jpg" || file.name.startsWith("${prefix}_")) &&
                    file.name != keepFileName
                ) {
                    file.delete()
                }
            }
        } catch (_: Throwable) {}
    }

    private fun getArtworkCacheDir(context: Context): File {
        val dir = File(context.cacheDir, "artwork_cache")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getCustomArtworkDir(context: Context): File {
        val dir = File(context.filesDir, "custom_artwork")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getLegacyCustomTrackFile(context: Context, cleanId: String): File {
        return File(getCustomArtworkDir(context), "track_$cleanId.jpg")
    }

    private fun getLegacyCustomAlbumFile(context: Context, albumKey: String): File {
        return File(getCustomArtworkDir(context), "album_$albumKey.jpg")
    }
}
