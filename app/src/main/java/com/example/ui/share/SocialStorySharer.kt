package com.example.ui.share

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

const val VEERYA_STORY_ATTRIBUTION_URL = "https://vinaykumar-04.github.io/VeeryaAPP/"
const val INSTAGRAM_PACKAGE_NAME = "com.instagram.android"
const val SNAPCHAT_PACKAGE_NAME = "com.snapchat.android"
const val INSTAGRAM_ADD_TO_STORY_ACTION = "com.instagram.share.ADD_TO_STORY"
const val STORY_EXPORT_WIDTH = 1080
const val STORY_EXPORT_HEIGHT = 1920

enum class SocialTarget {
    INSTAGRAM,
    SNAPCHAT,
    GENERAL
}

sealed class StoryShareResult {
    data object OpenedInstagram : StoryShareResult()
    data object OpenedSnapchat : StoryShareResult()
    data object OpenedSystemShare : StoryShareResult()
    data class SavedToGallery(val uri: Uri) : StoryShareResult()
    data class Failed(val message: String) : StoryShareResult()
}

object SocialStorySharer {

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Permanently saves a crisp 1080x1920 PNG to the device Gallery (Pictures/VeeryaCharya)
     * via MediaStore (zero runtime storage permissions required on Android 10+).
     */
    suspend fun saveToGallery(
        context: Context,
        sourceBitmap: Bitmap
    ): StoryShareResult = withContext(Dispatchers.IO) {
        try {
            val rendered = renderExactStoryResolution(sourceBitmap, STORY_EXPORT_WIDTH, STORY_EXPORT_HEIGHT)
            val filename = "VeeryaCharya_${System.currentTimeMillis()}.png"

            val savedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VeeryaCharya")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        rendered.compress(Bitmap.CompressFormat.PNG, 100, out)
                        out.flush()
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                uri
            } else {
                @Suppress("DEPRECATION")
                val picturesDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "VeeryaCharya"
                ).apply { mkdirs() }
                val file = File(picturesDir, filename)
                FileOutputStream(file).use { out ->
                    rendered.compress(Bitmap.CompressFormat.PNG, 100, out)
                    out.flush()
                }
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/png"), null)
                Uri.fromFile(file)
            }

            if (rendered !== sourceBitmap) rendered.recycle()

            if (savedUri != null) {
                StoryShareResult.SavedToGallery(savedUri)
            } else {
                StoryShareResult.Failed("Could not save image to Gallery.")
            }
        } catch (e: Exception) {
            StoryShareResult.Failed(e.localizedMessage ?: "Failed to save image to Gallery.")
        }
    }

    /**
     * Scales the captured 9:16 bitmap cleanly to software ARGB_8888 1080x1920 PNG in cache/stories
     * and returns a FileProvider content:// URI safe to share to Instagram, Snapchat, or any app.
     */
    suspend fun exportStoryBitmapToUri(
        context: Context,
        sourceBitmap: Bitmap
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            val storiesDir = File(context.cacheDir, "stories").apply { mkdirs() }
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
     * Direct share dispatcher for Instagram Stories, Snapchat, or System Share sheet,
     * with explicit URI permissions, ClipData attachment, and graceful fallbacks.
     */
    fun shareToSocial(
        context: Context,
        imageUri: Uri,
        target: SocialTarget,
        attributionUrl: String = VEERYA_STORY_ATTRIBUTION_URL
    ): StoryShareResult {
        return when (target) {
            SocialTarget.INSTAGRAM -> shareToInstagramStoryOrFallback(context, imageUri, attributionUrl)
            SocialTarget.SNAPCHAT -> shareToSnapchatOrFallback(context, imageUri, attributionUrl)
            SocialTarget.GENERAL -> shareViaSystemSheet(context, imageUri, attributionUrl)
        }
    }

    fun shareToInstagramStoryOrFallback(
        context: Context,
        imageUri: Uri,
        attributionUrl: String = VEERYA_STORY_ATTRIBUTION_URL
    ): StoryShareResult {
        // 1. Primary: Direct Instagram Stories ADD_TO_STORY intent
        try {
            val storyIntent = Intent(INSTAGRAM_ADD_TO_STORY_ACTION).apply {
                setPackage(INSTAGRAM_PACKAGE_NAME)
                setDataAndType(imageUri, "image/png")
                clipData = ClipData.newRawUri("Veerya Story", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("source_application", context.packageName)
                putExtra("content_url", attributionUrl)
            }
            context.grantUriPermission(
                INSTAGRAM_PACKAGE_NAME,
                imageUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            if (storyIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(storyIntent)
                return StoryShareResult.OpenedInstagram
            }
        } catch (_: Exception) {
            // Fall through to direct Instagram ACTION_SEND
        }

        // 2. Secondary: Direct ACTION_SEND to Instagram app (Stories / Feed / DM picker)
        if (isPackageInstalled(context, INSTAGRAM_PACKAGE_NAME)) {
            try {
                val directSend = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    setPackage(INSTAGRAM_PACKAGE_NAME)
                    putExtra(Intent.EXTRA_STREAM, imageUri)
                    clipData = ClipData.newRawUri("Veerya Story", imageUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.grantUriPermission(
                    INSTAGRAM_PACKAGE_NAME,
                    imageUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                context.startActivity(directSend)
                return StoryShareResult.OpenedInstagram
            } catch (_: Exception) {
                // Fall through to system share sheet
            }
        }

        return shareViaSystemSheet(context, imageUri, attributionUrl)
    }

    fun shareToSnapchatOrFallback(
        context: Context,
        imageUri: Uri,
        attributionUrl: String = VEERYA_STORY_ATTRIBUTION_URL
    ): StoryShareResult {
        if (isPackageInstalled(context, SNAPCHAT_PACKAGE_NAME)) {
            try {
                val snapIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    setPackage(SNAPCHAT_PACKAGE_NAME)
                    putExtra(Intent.EXTRA_STREAM, imageUri)
                    clipData = ClipData.newRawUri("Veerya Story", imageUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.grantUriPermission(
                    SNAPCHAT_PACKAGE_NAME,
                    imageUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                context.startActivity(snapIntent)
                return StoryShareResult.OpenedSnapchat
            } catch (_: Exception) {
                // Fall through to system share sheet
            }
        }
        return shareViaSystemSheet(context, imageUri, attributionUrl)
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
            val chooser = Intent.createChooser(shareIntent, "Share Today's Summary").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            StoryShareResult.OpenedSystemShare
        } catch (e: Exception) {
            StoryShareResult.Failed(e.message ?: "Unable to open share sheet.")
        }
    }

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

    /**
     * Converts Hardware Bitmaps (returned by Compose GraphicsLayer.toImageBitmap on Android 10+)
     * safely to software ARGB_8888 before drawing onto the 1080x1920 export canvas.
     */
    private fun renderExactStoryResolution(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int
    ): Bitmap {
        val softwareSource = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false) ?: source
        } else {
            source
        }

        if (softwareSource.width == targetWidth &&
            softwareSource.height == targetHeight &&
            softwareSource.config == Bitmap.Config.ARGB_8888
        ) {
            return softwareSource
        }

        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val srcRatio = softwareSource.width.toFloat() / softwareSource.height.toFloat().coerceAtLeast(1f)
        val dstRatio = targetWidth.toFloat() / targetHeight.toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val croppedWidth = (softwareSource.height * dstRatio).toInt().coerceIn(1, softwareSource.width)
            val left = (softwareSource.width - croppedWidth) / 2
            Rect(left, 0, left + croppedWidth, softwareSource.height)
        } else {
            val croppedHeight = (softwareSource.width / dstRatio).toInt().coerceIn(1, softwareSource.height)
            val top = (softwareSource.height - croppedHeight) / 2
            Rect(0, top, softwareSource.width, top + croppedHeight)
        }
        val dstRect = Rect(0, 0, targetWidth, targetHeight)
        canvas.drawBitmap(softwareSource, srcRect, dstRect, paint)

        if (softwareSource !== source) {
            softwareSource.recycle()
        }
        return output
    }
}
