package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.ui.graphics.Color
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Extracts a chroma-weighted seed color from Flash's active in-app wallpaper
 * so MaterialKolor generates a cohesive M3 Expressive palette on Android 7+.
 */
object WallpaperSeedExtractor {

    private val memoryCache = ConcurrentHashMap<String, Color>()

    suspend fun extractSeedColor(
        context: Context,
        urlOrPath: String,
        fallback: Color = FlashDefaultSeedColor
    ): Color {
        if (urlOrPath.isBlank()) return fallback
        memoryCache[urlOrPath]?.let { return it }

        val extracted = withContext(Dispatchers.IO) {
            val bitmap = decodeSmallBitmap(context, urlOrPath) ?: return@withContext null
            withContext(Dispatchers.Default) {
                computeSeedColor(bitmap)
            }
        } ?: fallback

        memoryCache[urlOrPath] = extracted
        return extracted
    }

    private suspend fun decodeSmallBitmap(context: Context, urlOrPath: String): Bitmap? {
        return try {
            if (urlOrPath.startsWith("/")) {
                val file = File(urlOrPath)
                if (file.exists()) {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    val decoded = BitmapFactory.decodeFile(file.absolutePath, opts)
                    if (decoded != null) return decoded
                }
            }
            val loader = SingletonImageLoader.get(context)
            val request = ImageRequest.Builder(context)
                .data(urlOrPath)
                .size(96, 96)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) result.image.toBitmap() else null
        } catch (_: Exception) {
            null
        }
    }

    private fun computeSeedColor(source: Bitmap): Color? {
        val softwareBitmap = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            source.config == Bitmap.Config.HARDWARE
        ) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            source
        }

        val scaled = if (softwareBitmap.width > 64 || softwareBitmap.height > 64) {
            Bitmap.createScaledBitmap(softwareBitmap, 64, 64, true)
        } else {
            softwareBitmap
        }

        val width = scaled.width
        val height = scaled.height
        if (width <= 0 || height <= 0) return null

        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)

        val bucketCount = 36 // 10-degree hue buckets
        val bucketWeight = DoubleArray(bucketCount)
        val bucketR = DoubleArray(bucketCount)
        val bucketG = DoubleArray(bucketCount)
        val bucketB = DoubleArray(bucketCount)
        val hsv = FloatArray(3)

        for (px in pixels) {
            val alpha = (px ushr 24) and 0xFF
            if (alpha < 128) continue

            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            android.graphics.Color.RGBToHSV(r, g, b, hsv)

            val hue = hsv[0]
            val sat = hsv[1]
            val value = hsv[2]

            // Skip near-black, near-white, and desaturated pixels
            if (sat < 0.14f || value < 0.12f || value > 0.96f) continue

            val bucket = ((hue / 10f).toInt()).coerceIn(0, bucketCount - 1)
            val lightnessScore = (1.0 - abs(value - 0.55) * 1.4).coerceAtLeast(0.15)
            val weight = (sat * sat).toDouble() * lightnessScore

            bucketWeight[bucket] += weight
            bucketR[bucket] += r * weight
            bucketG[bucket] += g * weight
            bucketB[bucket] += b * weight
        }

        // Smooth neighboring hue buckets (+/- 10 deg) so dominant atmospheric hues win cleanly
        var bestBucket = -1
        var bestScore = 0.0
        for (i in 0 until bucketCount) {
            val prev = (i + bucketCount - 1) % bucketCount
            val next = (i + 1) % bucketCount
            val score = bucketWeight[i] + 0.35 * (bucketWeight[prev] + bucketWeight[next])
            if (score > bestScore && bucketWeight[i] > 0.0) {
                bestScore = score
                bestBucket = i
            }
        }

        if (bestBucket == -1) return null

        val w = bucketWeight[bestBucket]
        val avgR = (bucketR[bestBucket] / w).toInt().coerceIn(0, 255)
        val avgG = (bucketG[bestBucket] / w).toInt().coerceIn(0, 255)
        val avgB = (bucketB[bestBucket] / w).toInt().coerceIn(0, 255)

        // Clamp seed saturation & value so MaterialKolor produces a vivid, balanced scheme
        android.graphics.Color.RGBToHSV(avgR, avgG, avgB, hsv)
        hsv[1] = hsv[1].coerceIn(0.36f, 0.86f)
        hsv[2] = hsv[2].coerceIn(0.36f, 0.78f)

        return Color(android.graphics.Color.HSVToColor(hsv))
    }
}
