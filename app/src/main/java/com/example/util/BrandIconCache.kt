package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Decodes raster brand artwork off the main thread at the exact downsampled size needed
 * by the UI and caches the resulting ImageBitmap in memory, preventing full-resolution
 * JPEG decoding and large GPU texture uploads from stalling Frame #0 (SurfaceSyncGroup).
 */
object BrandIconCache {
    private val cache = ConcurrentHashMap<Long, ImageBitmap>()

    private fun cacheKey(resId: Int, targetPx: Int): Long {
        return (resId.toLong() shl 32) or (targetPx.toLong() and 0xFFFFFFFFL)
    }

    fun getCached(@DrawableRes resId: Int, targetPx: Int): ImageBitmap? {
        return cache[cacheKey(resId, targetPx)]
    }

    suspend fun loadSampled(
        context: Context,
        @DrawableRes resId: Int,
        targetPx: Int
    ): ImageBitmap? {
        val key = cacheKey(resId, targetPx)
        cache[key]?.let { return it }

        return withContext(Dispatchers.IO) {
            cache[key]?.let { return@withContext it }
            val resources = context.applicationContext.resources
            val boundsOpts = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeResource(resources, resId, boundsOpts)

            val rawWidth = boundsOpts.outWidth
            val rawHeight = boundsOpts.outHeight
            if (rawWidth <= 0 || rawHeight <= 0) return@withContext null

            var sampleSize = 1
            while ((rawWidth / (sampleSize * 2)) >= targetPx && (rawHeight / (sampleSize * 2)) >= targetPx) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bitmap = BitmapFactory.decodeResource(resources, resId, decodeOpts) ?: return@withContext null
            val imageBitmap = bitmap.asImageBitmap()
            cache[key] = imageBitmap
            imageBitmap
        }
    }
}

@Composable
fun rememberSampledDrawableBitmap(
    @DrawableRes resId: Int,
    targetSizeDp: Dp
): ImageBitmap? {
    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { targetSizeDp.roundToPx().coerceAtLeast(64) }
    val cached = BrandIconCache.getCached(resId, targetPx)
    if (cached != null) return cached

    val loaded by produceState<ImageBitmap?>(initialValue = null, resId, targetPx) {
        value = BrandIconCache.loadSampled(context, resId, targetPx)
    }
    return loaded
}
