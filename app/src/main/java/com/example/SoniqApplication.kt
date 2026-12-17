package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.intercept.Interceptor
import coil.memory.MemoryCache
import coil.request.ImageResult
import com.example.data.audio.AlbumArtworkManager
import com.example.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI

/**
 * SONIQ Application configuring a high-performance Coil ImageLoader with bounded
 * memory & disk caches, RGB_565 decoding, and transparent self-healing recovery
 * when OS storage cleaners remove files inside cacheDir/artwork_cache.
 */
class SoniqApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(SoniqSelfHealingArtworkInterceptor(applicationContext))
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .strongReferencesEnabled(true)
                    .weakReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "soniq_artwork_disk_cache"))
                    .maxSizeBytes(80L * 1024L * 1024L) // 80 MB dedicated artwork disk cache
                    .build()
            }
            .bitmapConfig(Bitmap.Config.RGB_565)
            .allowRgb565(true)
            .allowHardware(true)
            .respectCacheHeaders(false)
            .crossfade(false)
            .build()
    }
}

private class SoniqSelfHealingArtworkInterceptor(
    private val appContext: Context
) : Interceptor {

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val rawData = chain.request.data as? String
        if (rawData != null && rawData.startsWith("file:", ignoreCase = true) &&
            AlbumArtworkManager.isArtworkCacheUri(rawData)
        ) {
            val path = runCatching { URI(rawData).path }.getOrNull()
                ?: Uri.parse(rawData).path
            if (!path.isNullOrBlank()) {
                val cachedFile = File(path)
                if (!cachedFile.exists() || cachedFile.length() == 0L) {
                    val healedUri = withContext(Dispatchers.IO) {
                        runCatching {
                            val db = AppDatabase.getInstance(appContext)
                            val trackDao = db.trackDao()
                            val matchingTracks = trackDao.getTracksByCoverUrl(rawData)
                            var newUri = ""
                            for (track in matchingTracks) {
                                val resolved = AlbumArtworkManager.rehydrateTrackArtwork(appContext, track)
                                if (resolved != track.coverUrl) {
                                    trackDao.updateTrackCoverUrl(track.id, resolved)
                                }
                                if (newUri.isBlank() && resolved.isNotBlank()) {
                                    newUri = resolved
                                }
                            }
                            newUri
                        }.getOrNull()
                    }
                    if (!healedUri.isNullOrBlank()) {
                        val size = chain.size
                        val healedRequest = chain.request.newBuilder()
                            .data(healedUri)
                            .memoryCacheKey("${healedUri}_${size.width}_${size.height}")
                            .diskCacheKey(healedUri)
                            .build()
                        return chain.proceed(healedRequest)
                    }
                }
            }
        }
        return chain.proceed(chain.request)
    }
}
