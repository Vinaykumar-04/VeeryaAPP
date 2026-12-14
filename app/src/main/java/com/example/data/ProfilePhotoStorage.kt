package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object ProfilePhotoStorage {

    suspend fun saveProfilePhotoFromUri(
        context: Context,
        userId: String,
        sourceUri: Uri,
        previousPath: String? = null
    ): String? = withContext(Dispatchers.IO) {
        val resolver = context.applicationContext.contentResolver
        try {
            // Pass 1: Read dimensions safely without allocating full image
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

            val maxDim = 512
            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) > maxDim * 2 ||
                (boundsOpts.outHeight / sampleSize) > maxDim * 2
            ) {
                sampleSize *= 2
            }

            // Pass 2: Decode downsampled bitmap
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            // Center-crop square and scale neatly to <= 512x512
            val side = min(decoded.width, decoded.height)
            val xOffset = (decoded.width - side) / 2
            val yOffset = (decoded.height - side) / 2
            val square = Bitmap.createBitmap(decoded, xOffset, yOffset, side, side)
            if (square != decoded) decoded.recycle()

            val targetSize = min(side, maxDim)
            val finalBitmap = if (side > targetSize) {
                Bitmap.createScaledBitmap(square, targetSize, targetSize, true).also {
                    if (it != square) square.recycle()
                }
            } else {
                square
            }

            val safeUid = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "user" }
            val outFile = File(
                context.applicationContext.filesDir,
                "profile_avatar_${safeUid}_${System.currentTimeMillis()}.jpg"
            )
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            finalBitmap.recycle()

            // Remove old avatar file if it belonged to app internal storage
            deleteProfilePhoto(context, previousPath)
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadBitmapForCropping(
        context: Context,
        sourceUri: Uri,
        maxDim: Int = 1440
    ): Bitmap? = withContext(Dispatchers.IO) {
        val resolver = context.applicationContext.contentResolver
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) > maxDim * 2 ||
                (boundsOpts.outHeight / sampleSize) > maxDim * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Renders the user's exact circular crop framing (scale + normalized pan offsets relative to crop diameter)
     * into a crisp 512x512 square avatar JPEG stored in internal app storage.
     */
    suspend fun saveCroppedProfileBitmap(
        context: Context,
        userId: String,
        sourceBitmap: Bitmap,
        scale: Float,
        panXNormalized: Float,
        panYNormalized: Float,
        previousPath: String? = null
    ): String? = withContext(Dispatchers.IO) {
        try {
            val outSize = 512
            val output = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(output)
            val paint = android.graphics.Paint(
                android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG
            )

            val srcW = sourceBitmap.width.toFloat().coerceAtLeast(1f)
            val srcH = sourceBitmap.height.toFloat().coerceAtLeast(1f)
            // Base cover scale fills the 512x512 square before user zoom
            val baseCoverScale = maxOf(outSize / srcW, outSize / srcH)
            val totalScale = baseCoverScale * scale.coerceIn(1f, 4f)

            val drawW = srcW * totalScale
            val drawH = srcH * totalScale
            val maxPanX = ((drawW - outSize) / 2f).coerceAtLeast(0f)
            val extraH = (drawH - outSize).coerceAtLeast(0f)
            // Upper-center focal bias (-0.2f -> 40% from top) preserves faces, hair, and shoulders
            val minPanY = -(extraH * 0.60f)
            val maxPanY = extraH * 0.40f
            val tx = (panXNormalized * outSize).coerceIn(-maxPanX, maxPanX)
            val ty = (panYNormalized * outSize).coerceIn(minPanY, maxPanY)

            val left = (outSize - drawW) / 2f + tx
            val top = -(extraH * 0.40f) + ty

            val matrix = android.graphics.Matrix().apply {
                postScale(totalScale, totalScale)
                postTranslate(left, top)
            }
            canvas.drawBitmap(sourceBitmap, matrix, paint)

            val safeUid = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "user" }
            val outFile = File(
                context.applicationContext.filesDir,
                "profile_avatar_${safeUid}_${System.currentTimeMillis()}.jpg"
            )
            FileOutputStream(outFile).use { fos ->
                output.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            output.recycle()

            deleteProfilePhoto(context, previousPath)
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun deleteProfilePhoto(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            val filesDir = context.applicationContext.filesDir.canonicalPath
            if (file.exists() && file.canonicalPath.startsWith(filesDir)) {
                file.delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup errors
        }
    }
}
