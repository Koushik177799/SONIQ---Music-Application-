package com.example.data.audio

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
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
 * 1. User-customized track artwork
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
        val customTrackFile = getCustomTrackFile(context, cleanTrackId)
        if (customTrackFile.exists() && customTrackFile.length() > 0L) {
            val uriStr = Uri.fromFile(customTrackFile).toString()
            saveTrackIndex(context, cleanTrackId, signature, uriStr)
            return uriStr
        }

        // 2. User-customized album artwork (ONLY if album + artist are non-generic)
        if (verifiedAlbumKey != null) {
            val customAlbumFile = getCustomAlbumFile(context, verifiedAlbumKey)
            if (customAlbumFile.exists() && customAlbumFile.length() > 0L) {
                val uriStr = Uri.fromFile(customAlbumFile).toString()
                saveTrackIndex(context, cleanTrackId, signature, uriStr)
                return uriStr
            }
        }

        // 3. Validated cached artwork (re-checks metadata signature & disk existence)
        val memEntry = memoryTrackCache[cleanTrackId]
        if (memEntry != null && memEntry.first == signature) {
            if (memEntry.second.isEmpty() || isArtworkUriAccessible(memEntry.second, context)) {
                return memEntry.second
            }
        }

        val persistedEntry = loadTrackIndex(context, cleanTrackId)
        if (persistedEntry != null && persistedEntry.first == signature) {
            if (persistedEntry.second.isNotBlank() && isArtworkUriAccessible(persistedEntry.second, context)) {
                putMemoryTrack(cleanTrackId, persistedEntry)
                return persistedEntry.second
            }
        }

        // Backward check for legacy cached file only if metadata matches or filePath valid
        val legacyCachedFile = getLegacyCachedFile(context, cleanTrackId)
        if (persistedEntry == null && legacyCachedFile.exists() && legacyCachedFile.length() > 0L) {
            // Re-validate or keep only if metadata extract yields nothing; prefer fresh extract below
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

        // 8. Clean fallback: empty string (renders clean default music icon, never random cover)
        saveTrackIndex(context, cleanTrackId, signature, "")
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
        val customTrack = getCustomTrackFile(context, cleanTrackId)
        if (customTrack.exists() && customTrack.length() > 0L) {
            return storedCoverUrl == Uri.fromFile(customTrack).toString()
        }

        val effectiveArtist = albumArtist?.trim().takeIf { !it.isNullOrBlank() } ?: artistName
        val verifiedAlbumKey = createVerifiedAlbumKey(albumName, effectiveArtist)
        if (verifiedAlbumKey != null) {
            val customAlbum = getCustomAlbumFile(context, verifiedAlbumKey)
            if (customAlbum.exists() && customAlbum.length() > 0L) {
                return storedCoverUrl == Uri.fromFile(customAlbum).toString()
            }
        }

        if (storedCoverUrl.isNullOrBlank()) {
            // If signature is already known and recorded as "", no need to keep rescanning every time
            val sig = buildMetadataSignature(fileSizeBytes, albumId, albumName, effectiveArtist, title)
            val idx = loadTrackIndex(context, cleanTrackId)
            return idx != null && idx.first == sig && idx.second.isEmpty()
        }

        if (!isArtworkUriAccessible(storedCoverUrl, context)) return false

        val expectedSig = buildMetadataSignature(fileSizeBytes, albumId, albumName, effectiveArtist, title)
        val idx = loadTrackIndex(context, cleanTrackId)
        return idx != null && idx.first == expectedSig && idx.second == storedCoverUrl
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

        // Legacy / Universal MediaStore albumart URI fallback
        return try {
            val legacyAlbumArtUri = Uri.parse("content://media/external/audio/albumart/$albumId")
            val bytes = context.contentResolver.openInputStream(legacyAlbumArtUri)?.use { it.readBytes() }
            if (bytes != null && bytes.isNotEmpty()) {
                val bitmap = decodeSampledBitmapFromBytes(bytes, MAX_CACHE_DIMENSION)
                if (bitmap != null) {
                    return persistDeduplicatedBitmap(context, bitmap)
                }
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
     */
    fun saveCustomTrackArtwork(context: Context, trackId: String, sourceUri: Uri): String {
        val cleanId = sanitizeId(trackId)
        val targetFile = getCustomTrackFile(context, cleanId)
        copyImageUriToFile(context, sourceUri, targetFile, MAX_CUSTOM_DIMENSION)

        val resultUri = Uri.fromFile(targetFile).toString()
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
        val targetFile = getCustomAlbumFile(context, verifiedAlbumKey)
        copyImageUriToFile(context, sourceUri, targetFile, MAX_CUSTOM_DIMENSION)

        val resultUri = Uri.fromFile(targetFile).toString()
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
        val targetFile = getCustomTrackFile(context, cleanId)
        if (targetFile.exists()) {
            targetFile.delete()
        }
        memoryTrackCache.remove(cleanId)
        clearTrackIndex(context, cleanId)
    }

    /**
     * Clears user custom artwork for an entire verified album.
     */
    fun removeCustomAlbumArtwork(context: Context, albumName: String?, artistName: String?) {
        val verifiedAlbumKey = createVerifiedAlbumKey(albumName, artistName) ?: return
        val targetFile = getCustomAlbumFile(context, verifiedAlbumKey)
        if (targetFile.exists()) {
            targetFile.delete()
        }
        memoryAlbumCache.remove(verifiedAlbumKey)
        clearVerifiedAlbumArtwork(context, verifiedAlbumKey)
        memoryTrackCache.clear()
    }

    /**
     * Loads and scales album artwork bitmap safely for MediaStyle notifications & Lock Screen.
     */
    fun loadArtworkBitmap(context: Context, artworkUri: String?, targetSize: Int = MAX_CACHE_DIMENSION): Bitmap? {
        if (artworkUri.isNullOrBlank()) return null
        return try {
            val uri = Uri.parse(artworkUri)
            when (uri.scheme) {
                "content" -> {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val bytes = stream.readBytes()
                        decodeSampledBitmapFromBytes(bytes, targetSize)
                    }
                }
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

    /**
     * Returns deterministic key ONLY when album and artist represent a specific real album.
     * Prevents cross-contamination between unrelated tracks with "Local Audio" / "Unknown Album".
     */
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

    private fun copyImageUriToFile(
        context: Context,
        sourceUri: Uri,
        targetFile: File,
        maxDimension: Int
    ) {
        targetFile.parentFile?.mkdirs()
        val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() } ?: return
        val bitmap = decodeSampledBitmapFromBytes(rawBytes, maxDimension) ?: return
        try {
            FileOutputStream(targetFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                fos.flush()
            }
        } finally {
            bitmap.recycle()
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

    private fun getLegacyCachedFile(context: Context, cleanId: String): File {
        return File(getArtworkCacheDir(context), "$cleanId.jpg")
    }

    private fun getCustomTrackFile(context: Context, cleanId: String): File {
        return File(getCustomArtworkDir(context), "track_$cleanId.jpg")
    }

    private fun getCustomAlbumFile(context: Context, albumKey: String): File {
        return File(getCustomArtworkDir(context), "album_$albumKey.jpg")
    }
}
