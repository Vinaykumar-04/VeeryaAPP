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
