package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AssetBitmapCache {
    // Scale bitmap cache to 10% of app max heap (clamped 8 MB - 24 MB) for low-RAM phone safety
    private val cacheBudgetKb: Int = run {
        val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        (maxMemoryKb / 10).coerceIn(8 * 1024, 24 * 1024)
    }

    private val cache = object : LruCache<String, ImageBitmap>(cacheBudgetKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return ((value.width * value.height * 4) / 1024).coerceAtLeast(1)
        }
    }

    suspend fun load(context: Context, assetPath: String, maxDimPx: Int): ImageBitmap? {
        val key = "$assetPath@$maxDimPx"
        cache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, bounds) }

                var sampleSize = 1
                val largest = maxOf(bounds.outWidth, bounds.outHeight)
                while (largest / (sampleSize * 2) >= maxDimPx) {
                    sampleSize *= 2
                }

                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bmp = context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, opts) }
                bmp?.asImageBitmap()?.also { cache.put(key, it) }
            } catch (_: Exception) {
                null
            }
        }
    }
}

@Composable
fun rememberAssetImage(assetPath: String, maxDimPx: Int = 512): ImageBitmap? {
    val context = LocalContext.current
    var bitmap by remember(assetPath, maxDimPx) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(assetPath, maxDimPx) {
        bitmap = AssetBitmapCache.load(context, assetPath, maxDimPx)
    }
    return bitmap
}
