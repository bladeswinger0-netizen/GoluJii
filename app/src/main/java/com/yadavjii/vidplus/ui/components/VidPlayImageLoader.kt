package com.yadavjii.vidplus.ui.components

import android.content.Context
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache

object VidPlayImageLoader {

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        instance?.let { return it }

        return synchronized(this) {
            instance ?: create(context.applicationContext)
                .also { instance = it }
        }
    }

    private fun create(context: Context): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder(context)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(
                        context.cacheDir.resolve("vidplay_thumbnails")
                    )
                    .maxSizeBytes(100L * 1024L * 1024L)
                    .build()
            }
            .crossfade(200)
            .respectCacheHeaders(false)
            .build()
    }
}
