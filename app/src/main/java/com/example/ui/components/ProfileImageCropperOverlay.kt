package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProfilePhotoStorage
import com.example.ui.theme.VeeryaTheme

/**
 * Interactive square (1:1) profile photo cropper (12dp rounded frame) supporting pinch-to-zoom,
 * drag-to-pan, upper-center portrait focal alignment (BiasAlignment(0f, -0.2f)), precision zoom
 * slider, and one-tap reset. Strictly bound to VeeryaTheme.colors.
 */
@Composable
fun ProfileImageCropperOverlay(
    sourceUri: Uri,
    onConfirmCrop: (bitmap: Bitmap, scale: Float, panXNormalized: Float, panYNormalized: Float) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val vc = VeeryaTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current

    var loadedBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember(sourceUri) { mutableStateOf(false) }

    var scale by remember(sourceUri) { mutableFloatStateOf(1f) }
    var offsetX by remember(sourceUri) { mutableFloatStateOf(0f) }
    var offsetY by remember(sourceUri) { mutableFloatStateOf(0f) }
    var cropViewportPx by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(sourceUri) {
        val bmp = ProfilePhotoStorage.loadBitmapForCropping(context, sourceUri)
        if (bmp != null) {
            loadedBitmap = bmp
            loadFailed = false
        } else {
            loadFailed = true
        }
    }

    // Clamp offsets accounting for upper-center vertical focal anchor (-0.2f bias = 40% from top)
    fun clampOffsets(rawX: Float, rawY: Float, currentScale: Float, bmp: Bitmap?, viewportPx: Float): Pair<Float, Float> {
        if (bmp == null || viewportPx <= 1f) return 0f to 0f
        val srcW = bmp.width.toFloat().coerceAtLeast(1f)
        val srcH = bmp.height.toFloat().coerceAtLeast(1f)
        val baseCover = maxOf(viewportPx / srcW, viewportPx / srcH)
        val drawW = srcW * baseCover * currentScale
        val drawH = srcH * baseCover * currentScale
        val maxX = ((drawW - viewportPx) / 2f).coerceAtLeast(0f)
        val extraH = (drawH - viewportPx).coerceAtLeast(0f)
        // Base upper-center anchor places top at -extraH * 0.40f, leaving 0.40*extraH down and 0.60*extraH up
        val minY = -(extraH * 0.60f)
        val maxY = extraH * 0.40f
        return rawX.coerceIn(-maxX, maxX) to rawY.coerceIn(minY, maxY)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("profile_image_cropper_overlay"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("cropper_cancel_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cancel photo crop",
                    tint = vc.foreground
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Crop Profile Photo",
                    color = vc.foreground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Pinch to zoom · Drag to center",
                    color = vc.muted,
                    fontSize = 12.sp
                )
            }

            IconButton(
                onClick = {
                    scale = 1f
                    offsetX = 0f
                    offsetY = 0f
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("cropper_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Reset crop position",
                    tint = vc.accent
                )
            }
        }

        // Interactive Circular Crop Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when {
                loadFailed -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Could not load selected image. Please pick another photo.",
                            color = vc.foreground,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
                loadedBitmap == null -> {
                    CircularProgressIndicator(color = vc.accent)
                }
                else -> {
                    val bmp = loadedBitmap!!
                    val imageBitmap = remember(bmp) { bmp.asImageBitmap() }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(vc.surfaceField)
                            .clipToBounds()
                            .pointerInput(bmp) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                    val (cx, cy) = clampOffsets(
                                        rawX = offsetX + pan.x,
                                        rawY = offsetY + pan.y,
                                        currentScale = nextScale,
                                        bmp = bmp,
                                        viewportPx = cropViewportPx
                                    )
                                    scale = nextScale
                                    offsetX = cx
                                    offsetY = cy
                                }
                            }
                            .testTag("cropper_viewport")
                    ) {
                        val sizePx = with(density) { maxWidth.toPx() }
                        cropViewportPx = sizePx.coerceAtLeast(1f)

                        Image(
                            bitmap = imageBitmap,
                            contentDescription = "Square 1:1 profile photo crop preview",
                            contentScale = ContentScale.Crop,
                            alignment = BiasAlignment(0f, -0.2f),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offsetX
                                    translationY = offsetY
                                }
                        )

                        // Square 1:1 Crop Frame (12dp corners) + Rule-of-Thirds Alignment Guides
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val pad = 4.dp.toPx()
                            val cornerPx = 12.dp.toPx()
                            val frameRect = Rect(
                                left = pad,
                                top = pad,
                                right = size.width - pad,
                                bottom = size.height - pad
                            )
                            val squarePath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = frameRect,
                                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                                    )
                                )
                            }

                            clipPath(path = squarePath, clipOp = ClipOp.Difference) {
                                drawRect(color = vc.background.copy(alpha = 0.65f))
                            }

                            // Crisp 1:1 rounded-square border in active theme accent
                            drawRoundRect(
                                color = vc.accent,
                                topLeft = Offset(frameRect.left, frameRect.top),
                                size = Size(frameRect.width, frameRect.height),
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                style = Stroke(width = 2.5.dp.toPx())
                            )

                            // Subtle rule-of-thirds alignment grid inside the 1:1 square
                            val guideColor = vc.foreground.copy(alpha = 0.24f)
                            val strokeW = 1.dp.toPx()
                            val thirdW = frameRect.width / 3f
                            val thirdH = frameRect.height / 3f
                            for (i in 1..2) {
                                val gx = frameRect.left + thirdW * i
                                drawLine(
                                    color = guideColor,
                                    start = Offset(gx, frameRect.top),
                                    end = Offset(gx, frameRect.bottom),
                                    strokeWidth = strokeW
                                )
                                val gy = frameRect.top + thirdH * i
                                drawLine(
                                    color = guideColor,
                                    start = Offset(frameRect.left, gy),
                                    end = Offset(frameRect.right, gy),
                                    strokeWidth = strokeW
                                )
                            }
                        }
                    }
                }
            }
        }

        // Precision Zoom Slider + Save CTA
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (scale - 0.25f).coerceIn(1f, 4f)
                            val (cx, cy) = clampOffsets(offsetX, offsetY, next, loadedBitmap, cropViewportPx)
                            scale = next
                            offsetX = cx
                            offsetY = cy
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = "Zoom out",
                            tint = vc.foreground
                        )
                    }

                    Slider(
                        value = scale,
                        onValueChange = { next ->
                            val clamped = next.coerceIn(1f, 4f)
                            val (cx, cy) = clampOffsets(offsetX, offsetY, clamped, loadedBitmap, cropViewportPx)
                            scale = clamped
                            offsetX = cx
                            offsetY = cy
                        },
                        valueRange = 1f..4f,
                        colors = SliderDefaults.colors(
                            thumbColor = vc.accent,
                            activeTrackColor = vc.accent,
                            inactiveTrackColor = vc.surfaceField
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cropper_zoom_slider")
                    )

                    IconButton(
                        onClick = {
                            val next = (scale + 0.25f).coerceIn(1f, 4f)
                            val (cx, cy) = clampOffsets(offsetX, offsetY, next, loadedBitmap, cropViewportPx)
                            scale = next
                            offsetX = cx
                            offsetY = cy
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Zoom in",
                            tint = vc.foreground
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val bmp = loadedBitmap ?: return@Button
                    val safeViewport = cropViewportPx.coerceAtLeast(1f)
                    onConfirmCrop(
                        bmp,
                        scale,
                        offsetX / safeViewport,
                        offsetY / safeViewport
                    )
                },
                enabled = loadedBitmap != null,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = vc.accent,
                    contentColor = vc.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("cropper_save_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Save cropped profile photo",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save Cropped Photo",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
