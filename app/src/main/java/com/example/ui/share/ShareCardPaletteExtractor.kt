package com.example.ui.share

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Full dark-scrim-safe color palette extracted from a user-selected Share Card photo.
 */
@Immutable
data class ShareCardPalette(
    val scrimDark: Color,
    val surfaceTint: Color,
    val accent: Color,
    val accentHighlight: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val onScrim: Color,
    val onScrimMuted: Color
)

/**
 * Pure Kotlin off-UI bitmap palette extractor (no external dependencies).
 * Downscales the photo, buckets hues by saturation & luminance, and returns
 * a contrast-safe ShareCardPalette tuned for 9:16 dark story overlays.
 */
object ShareCardPaletteExtractor {

    suspend fun extract(
        bitmap: Bitmap,
        fallbackAccent: Color,
        fallbackScrim: Color,
        fallbackOnMedia: Color
    ): ShareCardPalette = withContext(Dispatchers.Default) {
        val sampleSize = 48
        val scaled = try {
            Bitmap.createScaledBitmap(bitmap, sampleSize, sampleSize, true)
        } catch (_: Throwable) {
            return@withContext fallbackPalette(fallbackAccent, fallbackScrim, fallbackOnMedia)
        }

        try {
            val width = scaled.width
            val height = scaled.height
            val pixels = IntArray(width * height)
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)

            val bucketCount = 12
            val hueWeights = FloatArray(bucketCount)
            val hueSinSum = FloatArray(bucketCount)
            val hueCosSum = FloatArray(bucketCount)
            val satSum = FloatArray(bucketCount)
            val valSum = FloatArray(bucketCount)

            var avgR = 0f
            var avgG = 0f
            var avgB = 0f
            var count = 0

            val hsv = FloatArray(3)
            for (px in pixels) {
                val a = AndroidColor.alpha(px)
                if (a < 180) continue
                val r = AndroidColor.red(px)
                val g = AndroidColor.green(px)
                val b = AndroidColor.blue(px)
                avgR += r
                avgG += g
                avgB += b
                count++

                AndroidColor.colorToHSV(px, hsv)
                val h = hsv[0]
                val s = hsv[1]
                val v = hsv[2]
                // Weight vibrant mid-to-bright pixels highest for lively accents
                val chromaWeight = s * s * (0.35f + 0.65f * v)
                if (s > 0.14f && v > 0.16f && v < 0.96f) {
                    val bucket = ((h / 30f).toInt()).coerceIn(0, bucketCount - 1)
                    val rad = Math.toRadians(h.toDouble())
                    hueWeights[bucket] += chromaWeight
                    hueSinSum[bucket] += kotlin.math.sin(rad).toFloat() * chromaWeight
                    hueCosSum[bucket] += kotlin.math.cos(rad).toFloat() * chromaWeight
                    satSum[bucket] += s * chromaWeight
                    valSum[bucket] += v * chromaWeight
                }
            }

            if (count == 0) {
                return@withContext fallbackPalette(fallbackAccent, fallbackScrim, fallbackOnMedia)
            }

            val meanR = (avgR / count).toInt().coerceIn(0, 255)
            val meanG = (avgG / count).toInt().coerceIn(0, 255)
            val meanB = (avgB / count).toInt().coerceIn(0, 255)
            val meanHsv = FloatArray(3)
            AndroidColor.RGBToHSV(meanR, meanG, meanB, meanHsv)

            var bestBucket = 0
            var bestWeight = 0f
            for (i in 0 until bucketCount) {
                if (hueWeights[i] > bestWeight) {
                    bestWeight = hueWeights[i]
                    bestBucket = i
                }
            }

            val dominantHue = if (bestWeight > 0.6f) {
                val angle = Math.toDegrees(
                    kotlin.math.atan2(hueSinSum[bestBucket].toDouble(), hueCosSum[bestBucket].toDouble())
                ).toFloat()
                if (angle < 0f) angle + 360f else angle
            } else {
                meanHsv[0]
            }

            val hasVibrantHue = bestWeight > 0.6f
            val accentSat = if (hasVibrantHue) {
                ((satSum[bestBucket] / bestWeight).coerceIn(0.55f, 0.92f))
            } else {
                0.28f
            }
            val accentVal = if (hasVibrantHue) {
                ((valSum[bestBucket] / bestWeight).coerceIn(0.76f, 0.96f))
            } else {
                0.90f
            }

            // Pick a secondary highlight hue shifted ~28 degrees for rich V emblem gradients
            var secondBucket = -1
            var secondWeight = 0f
            for (i in 0 until bucketCount) {
                if (i == bestBucket) continue
                val dist = minOf(abs(i - bestBucket), bucketCount - abs(i - bestBucket))
                if (dist >= 1 && hueWeights[i] > secondWeight) {
                    secondWeight = hueWeights[i]
                    secondBucket = i
                }
            }
            val highlightHue = if (secondBucket >= 0 && secondWeight > bestWeight * 0.25f) {
                val angle = Math.toDegrees(
                    kotlin.math.atan2(hueSinSum[secondBucket].toDouble(), hueCosSum[secondBucket].toDouble())
                ).toFloat()
                if (angle < 0f) angle + 360f else angle
            } else {
                (dominantHue + 28f) % 360f
            }

            val accent = Color(AndroidColor.HSVToColor(floatArrayOf(dominantHue, accentSat, accentVal)))
            val highlight = Color(
                AndroidColor.HSVToColor(
                    floatArrayOf(
                        highlightHue,
                        (accentSat * 0.68f).coerceIn(0.28f, 0.72f),
                        0.97f
                    )
                )
            )
            // Deepened scrim & glass surfaces tied harmoniously to the photo's hue
            val scrimDark = Color(
                AndroidColor.HSVToColor(
                    floatArrayOf(meanHsv[0], (meanHsv[1] * 0.42f).coerceIn(0.08f, 0.36f), 0.08f)
                )
            )
            val surfaceTint = Color(
                AndroidColor.HSVToColor(
                    floatArrayOf(dominantHue, (accentSat * 0.40f).coerceIn(0.10f, 0.34f), 0.16f)
                )
            )
            val glassSurface = surfaceTint.copy(alpha = 0.64f)
            val glassBorder = highlight.copy(alpha = 0.32f)

            ShareCardPalette(
                scrimDark = scrimDark,
                surfaceTint = surfaceTint,
                accent = accent,
                accentHighlight = highlight,
                glassSurface = glassSurface,
                glassBorder = glassBorder,
                onScrim = fallbackOnMedia,
                onScrimMuted = fallbackOnMedia.copy(alpha = 0.72f)
            )
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    private fun fallbackPalette(
        accent: Color,
        scrim: Color,
        onMedia: Color
    ) = ShareCardPalette(
        scrimDark = scrim,
        surfaceTint = scrim.copy(alpha = 0.85f),
        accent = accent,
        accentHighlight = accent.copy(alpha = 0.90f),
        glassSurface = scrim.copy(alpha = 0.60f),
        glassBorder = onMedia.copy(alpha = 0.24f),
        onScrim = onMedia,
        onScrimMuted = onMedia.copy(alpha = 0.72f)
    )
}
