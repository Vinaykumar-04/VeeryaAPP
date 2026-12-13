package com.example.ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

const val VEERYA_STORY_ATTRIBUTION_URL = "https://vinaykumar-04.github.io/VeeryaAPP/"
const val INSTAGRAM_PACKAGE_NAME = "com.instagram.android"
const val INSTAGRAM_ADD_TO_STORY_ACTION = "com.instagram.share.ADD_TO_STORY"
const val STORY_EXPORT_WIDTH = 1080
const val STORY_EXPORT_HEIGHT = 1920

sealed class StoryShareResult {
    data object OpenedInstagram : StoryShareResult()
    data object OpenedSystemShare : StoryShareResult()
    data class Failed(val message: String) : StoryShareResult()
}

object SocialStorySharer {

    fun isInstagramInstalled(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    INSTAGRAM_PACKAGE_NAME,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(INSTAGRAM_PACKAGE_NAME, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Scales the captured 9:16 bitmap cleanly to 1080x1920 PNG in cache/stories and returns
     * a FileProvider content:// URI safe to share externally.
     */
    suspend fun exportStoryBitmapToUri(
        context: Context,
        sourceBitmap: Bitmap
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            val storiesDir = File(context.cacheDir, "stories").apply { mkdirs() }
            // Prune older story exports so cache stays lightweight
            storiesDir.listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(4)
                ?.forEach { runCatching { it.delete() } }

            val targetBitmap = renderExactStoryResolution(
                source = sourceBitmap,
                targetWidth = STORY_EXPORT_WIDTH,
                targetHeight = STORY_EXPORT_HEIGHT
            )

            val outputFile = File(storiesDir, "veerya_story_${System.currentTimeMillis()}.png")
            FileOutputStream(outputFile).use { out ->
                targetBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            if (targetBitmap !== sourceBitmap) {
                targetBitmap.recycle()
            }

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outputFile
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Shares a full-bleed 1080x1920 PNG directly into Instagram Stories via ADD_TO_STORY
     * with Veerya attribution URL, falling back gracefully to Android's system share sheet
     * if Instagram is not installed or cannot resolve the intent.
     */
    fun shareToInstagramStoryOrFallback(
        context: Context,
        imageUri: Uri,
        attributionUrl: String = VEERYA_STORY_ATTRIBUTION_URL
    ): StoryShareResult {
        return try {
            val instagramIntent = Intent(INSTAGRAM_ADD_TO_STORY_ACTION).apply {
                setDataAndType(imageUri, "image/png")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("source_application", context.packageName)
                putExtra("content_url", attributionUrl)
            }

            val resolved = instagramIntent.resolveActivity(context.packageManager)
            if (resolved != null) {
                context.grantUriPermission(
                    INSTAGRAM_PACKAGE_NAME,
                    imageUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                context.startActivity(instagramIntent)
                StoryShareResult.OpenedInstagram
            } else {
                shareViaSystemSheet(context, imageUri, attributionUrl)
            }
        } catch (_: Exception) {
            shareViaSystemSheet(context, imageUri, attributionUrl)
        }
    }

    fun shareViaSystemSheet(
        context: Context,
        imageUri: Uri,
        attributionUrl: String = VEERYA_STORY_ATTRIBUTION_URL
    ): StoryShareResult {
        return try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Train · Fuel · Charya — One System. Zero Excuses.\n$attributionUrl"
                )
                clipData = ClipData.newRawUri("Veerya Story", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Veerya Story").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            StoryShareResult.OpenedSystemShare
        } catch (e: Exception) {
            StoryShareResult.Failed(e.message ?: "Unable to open share sheet.")
        }
    }

    /**
     * Safely decodes a photo picked via Android Photo Picker (PickVisualMedia) with bounded
     * dimensions to prevent OOM while keeping crisp 9:16 story quality.
     */
    suspend fun decodePickedPhotoBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1920
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width.coerceAtLeast(1)
                    val h = info.size.height.coerceAtLeast(1)
                    val maxSide = max(w, h)
                    if (maxSide > maxDimension) {
                        val scale = maxDimension.toFloat() / maxSide.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
                val rawW = boundsOpts.outWidth.coerceAtLeast(1)
                val rawH = boundsOpts.outHeight.coerceAtLeast(1)
                var sample = 1
                while (max(rawW / sample, rawH / sample) > maxDimension) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun renderExactStoryResolution(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int
    ): Bitmap {
        if (source.width == targetWidth && source.height == targetHeight && source.config == Bitmap.Config.ARGB_8888) {
            return source
        }
        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val srcRatio = source.width.toFloat() / source.height.toFloat().coerceAtLeast(1f)
        val dstRatio = targetWidth.toFloat() / targetHeight.toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val croppedWidth = (source.height * dstRatio).toInt().coerceIn(1, source.width)
            val left = (source.width - croppedWidth) / 2
            Rect(left, 0, left + croppedWidth, source.height)
        } else {
            val croppedHeight = (source.width / dstRatio).toInt().coerceIn(1, source.height)
            val top = (source.height - croppedHeight) / 2
            Rect(0, top, source.width, top + croppedHeight)
        }
        val dstRect = Rect(0, 0, targetWidth, targetHeight)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return output
    }
}
