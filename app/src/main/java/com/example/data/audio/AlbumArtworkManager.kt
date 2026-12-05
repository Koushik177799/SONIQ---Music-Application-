package com.example.data.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest

/**
 * Intelligent and Accurate Album Artwork Management System for SONIQ.
 *
 * Implements strict artwork priority:
 * 1. User-customized manual artwork (saved permanently in app files).
 * 2. Embedded album artwork extracted from audio file metadata (MP3, FLAC, M4A, AAC, OGG, WAV).
 * 3. Matching folder artwork (cover.jpg, folder.jpg, album.jpg, front.jpg, artwork.png).
 * 4. Same-album shared artwork across identical album & artist entries.
 * 5. Safe fallback (empty string -> SONIQ stylized placeholder). NEVER assigns random artwork.
 */
object AlbumArtworkManager {

    // Common standard folder artwork filenames (case-insensitive)
    private val FOLDER_ARTWORK_CANDIDATES = listOf(
        "cover.jpg", "cover.jpeg", "cover.png",
        "folder.jpg", "folder.jpeg", "folder.png",
        "album.jpg", "album.jpeg", "album.png",
        "front.jpg", "front.jpeg", "front.png",
        "artwork.jpg", "artwork.jpeg", "artwork.png"
    )

    // Memory cache for quick path lookups
    private val memoryCache = mutableMapOf<String, String>()

    /**
     * Resolves the most accurate album artwork for an audio track according to strict priority.
     */
    fun resolveArtwork(
        context: Context,
        trackId: String,
        audioUri: Uri?,
        filePath: String?,
        albumName: String?,
        artistName: String?
    ): String {
        val cleanTrackId = sanitizeId(trackId)
        val albumKey = createAlbumKey(albumName, artistName)

        // Priority 1: Check user custom artwork for track
        val customTrackFile = getCustomTrackFile(context, cleanTrackId)
        if (customTrackFile.exists() && customTrackFile.length() > 0) {
            val uriStr = Uri.fromFile(customTrackFile).toString()
            memoryCache[cleanTrackId] = uriStr
            return uriStr
        }

        // Priority 1b: Check user custom artwork for entire album
        val customAlbumFile = getCustomAlbumFile(context, albumKey)
        if (customAlbumFile.exists() && customAlbumFile.length() > 0) {
            val uriStr = Uri.fromFile(customAlbumFile).toString()
            memoryCache[cleanTrackId] = uriStr
            return uriStr
        }

        // Check in-memory cache
        memoryCache[cleanTrackId]?.let { return it }

        // Priority 2: Check if cached embedded artwork already extracted to disk
        val cachedEmbeddedFile = getCachedEmbeddedFile(context, cleanTrackId)
        if (cachedEmbeddedFile.exists() && cachedEmbeddedFile.length() > 0) {
            val uriStr = Uri.fromFile(cachedEmbeddedFile).toString()
            memoryCache[cleanTrackId] = uriStr
            return uriStr
        }

        // Priority 3: Extract embedded artwork from audio file (ID3 APIC, FLAC, M4A covr, etc.)
        val extractedUri = extractAndCacheEmbeddedArtwork(context, cleanTrackId, audioUri, filePath)
        if (!extractedUri.isNullOrBlank()) {
            memoryCache[cleanTrackId] = extractedUri
            // Also cache for this album if not set
            if (!memoryCache.containsKey("album_$albumKey")) {
                memoryCache["album_$albumKey"] = extractedUri
            }
            return extractedUri
        }

        // Priority 4: Search for folder artwork in track's directory
        val folderArtUri = searchFolderArtwork(filePath)
        if (!folderArtUri.isNullOrBlank()) {
            memoryCache[cleanTrackId] = folderArtUri
            return folderArtUri
        }

        // Priority 5: Inherit same-album shared artwork if extracted from another track of same album
        val sharedAlbumArt = memoryCache["album_$albumKey"]
        if (!sharedAlbumArt.isNullOrBlank()) {
            memoryCache[cleanTrackId] = sharedAlbumArt
            return sharedAlbumArt
        }

        // Fallback: Empty string represents reliable SONIQ placeholder (No fake artwork)
        return ""
    }

    /**
     * Extracts embedded picture metadata from MP3, FLAC, M4A, AAC, OGG, WAV audio files.
     */
    private fun extractAndCacheEmbeddedArtwork(
        context: Context,
        cleanId: String,
        audioUri: Uri?,
        filePath: String?
    ): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            if (!filePath.isNullOrBlank() && File(filePath).exists()) {
                retriever.setDataSource(filePath)
            } else if (audioUri != null) {
                retriever.setDataSource(context, audioUri)
            } else {
                return null
            }

            val pictureBytes = retriever.embeddedPicture
            if (pictureBytes != null && pictureBytes.isNotEmpty()) {
                val cacheDir = getArtworkCacheDir(context)
                val targetFile = File(cacheDir, "$cleanId.jpg")

                // Decode and verify valid image
                val bitmap = BitmapFactory.decodeByteArray(pictureBytes, 0, pictureBytes.size)
                if (bitmap != null) {
                    FileOutputStream(targetFile).use { fos ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                        fos.flush()
                    }
                    bitmap.recycle()
                    return Uri.fromFile(targetFile).toString()
                }
            }
            null
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
    }

    /**
     * Searches parent directory of an audio file for standard cover art images.
     */
    fun searchFolderArtwork(filePath: String?): String? {
        if (filePath.isNullOrBlank()) return null
        return try {
            val audioFile = File(filePath)
            val parentDir = audioFile.parentFile ?: return null
            if (!parentDir.exists() || !parentDir.isDirectory) return null

            val files = parentDir.listFiles() ?: return null
            for (candidate in FOLDER_ARTWORK_CANDIDATES) {
                val matched = files.firstOrNull { it.isFile && it.name.equals(candidate, ignoreCase = true) }
                if (matched != null && matched.length() > 0) {
                    return Uri.fromFile(matched).toString()
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Saves user-picked image as permanent custom artwork for an individual track.
     */
    fun saveCustomTrackArtwork(context: Context, trackId: String, sourceUri: Uri): String {
        val cleanId = sanitizeId(trackId)
        val targetFile = getCustomTrackFile(context, cleanId)
        copyImageUriToFile(context, sourceUri, targetFile)

        val resultUri = Uri.fromFile(targetFile).toString()
        memoryCache[cleanId] = resultUri
        return resultUri
    }

    /**
     * Saves user-picked image as permanent custom artwork for an entire album.
     */
    fun saveCustomAlbumArtwork(context: Context, albumName: String?, artistName: String?, sourceUri: Uri): String {
        val albumKey = createAlbumKey(albumName, artistName)
        val targetFile = getCustomAlbumFile(context, albumKey)
        copyImageUriToFile(context, sourceUri, targetFile)

        val resultUri = Uri.fromFile(targetFile).toString()
        memoryCache["album_$albumKey"] = resultUri
        return resultUri
    }

    /**
     * Clears user custom artwork for a track.
     */
    fun removeCustomTrackArtwork(context: Context, trackId: String) {
        val cleanId = sanitizeId(trackId)
        val targetFile = getCustomTrackFile(context, cleanId)
        if (targetFile.exists()) {
            targetFile.delete()
        }
        memoryCache.remove(cleanId)
    }

    /**
     * Clears user custom artwork for an entire album.
     */
    fun removeCustomAlbumArtwork(context: Context, albumName: String?, artistName: String?) {
        val albumKey = createAlbumKey(albumName, artistName)
        val targetFile = getCustomAlbumFile(context, albumKey)
        if (targetFile.exists()) {
            targetFile.delete()
        }
        memoryCache.remove("album_$albumKey")
    }

    private fun copyImageUriToFile(context: Context, sourceUri: Uri, targetFile: File) {
        targetFile.parentFile?.mkdirs()
        var inputStream: InputStream? = null
        try {
            inputStream = context.contentResolver.openInputStream(sourceUri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            if (bitmap != null) {
                FileOutputStream(targetFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                    fos.flush()
                }
                bitmap.recycle()
            }
        } finally {
            inputStream?.close()
        }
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

    private fun getCachedEmbeddedFile(context: Context, cleanId: String): File {
        return File(getArtworkCacheDir(context), "$cleanId.jpg")
    }

    private fun getCustomTrackFile(context: Context, cleanId: String): File {
        return File(getCustomArtworkDir(context), "track_$cleanId.jpg")
    }

    private fun getCustomAlbumFile(context: Context, albumKey: String): File {
        return File(getCustomArtworkDir(context), "album_$albumKey.jpg")
    }

    fun sanitizeId(id: String): String {
        return id.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
    }

    fun createAlbumKey(album: String?, artist: String?): String {
        val raw = "${album?.trim()?.lowercase().orEmpty()}__${artist?.trim()?.lowercase().orEmpty()}"
        return try {
            val md = MessageDigest.getInstance("MD5")
            val digest = md.digest(raw.toByteArray())
            digest.joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            raw.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        }
    }

    /**
     * Decodes and scales album artwork bitmap for Android MediaStyle notification and Quick Settings player.
     */
    fun loadArtworkBitmap(context: Context, artworkUri: String?, targetSize: Int = 512): Bitmap? {
        if (artworkUri.isNullOrBlank()) return null
        return try {
            val uri = Uri.parse(artworkUri)
            val scheme = uri.scheme
            if (scheme == "content") {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bytes = stream.readBytes()
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    var sample = 1
                    while (opts.outWidth / (sample * 2) >= targetSize && opts.outHeight / (sample * 2) >= targetSize) {
                        sample *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                }
            } else {
                val file = if (scheme == "file") File(uri.path ?: return null) else File(artworkUri)
                if (file.exists() && file.length() > 0) {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                    var sample = 1
                    while (opts.outWidth / (sample * 2) >= targetSize && opts.outHeight / (sample * 2) >= targetSize) {
                        sample *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                } else null
            }
        } catch (_: Throwable) {
            null
        }
    }
}
