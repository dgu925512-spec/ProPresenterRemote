package com.propresenter.remote.data.cache

import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap

class SessionImageCache(
    maxMemoryBytes: Int = (Runtime.getRuntime().maxMemory() / 6L).toInt().coerceAtLeast(32 * 1024 * 1024)
) {
    private val cache = object : LruCache<String, ImageBitmap>(maxMemoryBytes) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return (value.width * value.height * 4).coerceAtLeast(1)
        }
    }

    fun buildKey(sessionTokenId: String, presentationUuid: String, slideIndex: Int): String {
        return "$sessionTokenId|$presentationUuid|$slideIndex|720"
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    fun clear() {
        cache.evictAll()
    }
}
