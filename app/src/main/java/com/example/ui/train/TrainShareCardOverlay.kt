package com.example.ui.train

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TrainCatalog36
import com.example.data.WorkoutLog
import com.example.domain.ProgressionEngine
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.share.SocialStorySharer
import com.example.ui.share.SocialTarget
import com.example.ui.share.StoryShareResult
import com.example.ui.theme.VeeryaTheme
import com.example.viewmodel.SessionCompleteReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Immutable data payload rendered onto the 9:16 Instagram / Downloadable Workout Card.
 */
data class TrainShareCardData(
    val title: String,
    val splitType: String,
    val dateLabel: String,
    val durationMinutes: Int,
    val totalWorkingSets: Int,
    val totalWarmUpSets: Int = 0,
    val totalVolumeDisplay: String,
    val caloriesBurned: Int,
    val prCount: Int = 0,
    val prExerciseNames: List<String> = emptyList(),
    val workedMuscles: List<String> = emptyList(),
    val streakDays: Int = 0,
    val highlightExercises: List<String> = emptyList()
) {
    companion object {
        fun fromSessionReport(
            report: SessionCompleteReport,
            weightUnit: String,
            streakDays: Int = 0
        ): TrainShareCardData {
            val volDisplay = ProgressionEngine.formatWeight(report.totalVolumeKg, weightUnit)
            val dateFormatted = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
            return TrainShareCardData(
                title = report.title,
                splitType = report.splitType,
                dateLabel = dateFormatted,
                durationMinutes = report.durationMinutes.coerceAtLeast(1),
                totalWorkingSets = report.totalWorkingSets,
                totalWarmUpSets = report.totalWarmUpSets,
                totalVolumeDisplay = volDisplay,
                caloriesBurned = report.estimatedCaloriesBurned,
                prCount = report.prCount,
                prExerciseNames = report.prExerciseNames,
                workedMuscles = report.workedMuscles.map { it.label },
                streakDays = streakDays
            )
        }

        fun fromWorkoutDay(
            dateKey: String,
            logs: List<WorkoutLog>,
            weightUnit: String,
            streakDays: Int = 0
        ): TrainShareCardData {
            val totalVolKg = logs.sumOf { it.weight * it.sets * it.reps }
            val totalSets = logs.sumOf { it.sets }
            val estMinutes = (totalSets * 3).coerceIn(15, 120)
            val estCalories = (estMinutes * 6.0).toInt().coerceAtLeast(60)
            val muscles = logs.mapNotNull { log ->
                TrainCatalog36.findByName(log.exercise)?.primaryMuscle?.label
            }.distinct()
            val primaryFocus = muscles.take(2).joinToString(" & ").ifBlank { "Strength Session" }
            return TrainShareCardData(
                title = "$primaryFocus Session",
                splitType = "${logs.size} Movements",
                dateLabel = dateKey,
                durationMinutes = estMinutes,
                totalWorkingSets = totalSets,
                totalVolumeDisplay = ProgressionEngine.formatWeight(totalVolKg, weightUnit),
                caloriesBurned = estCalories,
                workedMuscles = muscles,
                streakDays = streakDays,
                highlightExercises = logs.map { it.exercise }.distinct().take(3)
            )
        }
    }
}

private enum class ShareCardBackdropStyle(val label: String) {
    AMBIENT("Glow"),
    CONTRAST("Bold")
}

/**
 * Full-screen 9:16 Shareable Workout Card Studio.
 * - Captures ONLY the pure 9:16 card via rememberGraphicsLayer() (zero buttons/chrome in export).
 * - Exports directly to Instagram Stories (ADD_TO_STORY), System Share Sheet, or Local Gallery
 *   Download (Pictures/VeeryaCharya via MediaStore with zero storage permissions).
 * - Optional custom gym photo backdrop via zero-permission Android Photo Picker (PickVisualMedia).
 * - Strictly bound to VeeryaTheme.colors (zero hardcoded hex colors).
 */
@Composable
fun TrainShareCardOverlay(
    data: TrainShareCardData,
    onDismiss: () -> Unit,
    onStatusMessage: (String) -> Unit = {}
) {
    BackHandler { onDismiss() }
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardGraphicsLayer = rememberGraphicsLayer()

    var styleIndex by remember { mutableIntStateOf(0) }
    val activeStyle = ShareCardBackdropStyle.entries[styleIndex % ShareCardBackdropStyle.entries.size]
    var customPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var inlineStatus by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(inlineStatus) {
        if (inlineStatus != null) {
            delay(2800L)
            inlineStatus = null
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    SocialStorySharer.decodePickedPhotoBitmap(context, uri)
                }
                if (decoded != null) {
                    customPhotoBitmap = decoded
                    haptics.select()
                } else {
                    inlineStatus = "Could not load selected photo"
                }
            }
        }
    }

    fun executeExport(action: String) {
        if (isExporting) return
        scope.launch {
            isExporting = true
            try {
                val capturedBitmap = cardGraphicsLayer.toImageBitmap().asAndroidBitmap()
                when (action) {
                    "DOWNLOAD" -> {
                        val result = withContext(Dispatchers.IO) {
                            SocialStorySharer.saveToGallery(context, capturedBitmap)
                        }
                        when (result) {
                            is StoryShareResult.SavedToGallery -> {
                                haptics.success()
                                val msg = "Saved to Gallery (Pictures/VeeryaCharya)"
                                inlineStatus = msg
                                onStatusMessage(msg)
                            }
                            is StoryShareResult.Failed -> {
                                inlineStatus = result.message
                                onStatusMessage(result.message)
                            }
                            else -> Unit
                        }
                    }
                    "INSTAGRAM", "GENERAL" -> {
                        val target = if (action == "INSTAGRAM") SocialTarget.INSTAGRAM else SocialTarget.GENERAL
                        val uri = withContext(Dispatchers.IO) {
                            SocialStorySharer.exportStoryBitmapToUri(context, capturedBitmap)
                        }
                        if (uri == null) {
                            inlineStatus = "Failed to render share card"
                        } else {
                            haptics.success()
                            val result = SocialStorySharer.shareToSocial(context, uri, target)
                            when (result) {
                                is StoryShareResult.OpenedInstagram -> {
                                    val msg = "Opening Instagram Stories..."
                                    inlineStatus = msg
                                    onStatusMessage(msg)
                                }
                                is StoryShareResult.OpenedSystemShare,
                                is StoryShareResult.OpenedSnapchat -> {
                                    val msg = "Opening Share Sheet..."
                                    inlineStatus = msg
                                    onStatusMessage(msg)
                                }
                                is StoryShareResult.Failed -> {
                                    inlineStatus = result.message
                                    onStatusMessage(result.message)
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                inlineStatus = e.localizedMessage ?: "Export failed"
            } finally {
                isExporting = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("train_share_card_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Studio Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("train_share_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close share card studio",
                        tint = vc.foreground
                    )
                }

                Text(
                    text = "Share Workout Card",
                    color = vc.foreground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.select()
                                if (customPhotoBitmap != null) {
                                    customPhotoBitmap = null
                                } else {
                                    styleIndex += 1
                                }
                            }
                            .testTag("train_share_style_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Switch card style",
                                tint = vc.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (customPhotoBitmap != null) "Theme" else activeStyle.label,
                                color = vc.foreground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (customPhotoBitmap != null) vc.accentSoft else vc.surfaceElevated,
                        border = BorderStroke(1.dp, if (customPhotoBitmap != null) vc.accent else vc.border),
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("train_share_photo_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Add custom gym photo background",
                                tint = vc.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Photo",
                                color = if (customPhotoBitmap != null) vc.accent else vc.foreground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Inline confirmation pill
            AnimatedVisibility(
                visible = inlineStatus != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accentSoft,
                    border = BorderStroke(1.dp, vc.accent)
                ) {
                    Text(
                        text = inlineStatus.orEmpty(),
                        color = vc.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // 9:16 Captured Card Preview
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(24.dp))
                        .drawWithContent {
                            cardGraphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(cardGraphicsLayer)
                        }
                        .testTag("train_share_card_canvas")
                ) {
                    TrainShareCardContent(
                        data = data,
                        style = activeStyle,
                        customPhotoBitmap = customPhotoBitmap
                    )
                }
            }

            // Bottom Export Actions (Instagram Story, Download PNG, System Share)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { executeExport("INSTAGRAM") },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = vc.accent,
                        contentColor = vc.onAccent
                    ),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(52.dp)
                        .testTag("train_share_instagram_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            color = vc.onAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share card to Instagram Story",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Instagram",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                OutlinedButton(
                    onClick = { executeExport("DOWNLOAD") },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, vc.accent),
                    modifier = Modifier
                        .weight(1.15f)
                        .height(52.dp)
                        .testTag("train_share_download_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download workout card to gallery",
                        tint = vc.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Download",
                        color = vc.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isExporting) { executeExport("GENERAL") }
                        .testTag("train_share_more_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "More share options",
                            tint = vc.foreground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrainShareCardContent(
    data: TrainShareCardData,
    style: ShareCardBackdropStyle,
    customPhotoBitmap: Bitmap?
) {
    val vc = VeeryaTheme.colors
    val accent = vc.accent
    val baseBg = if (style == ShareCardBackdropStyle.AMBIENT) vc.background else vc.surfaceElevated
    val subtleGridColor = accent.copy(alpha = 0.08f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        if (customPhotoBitmap != null) {
            Image(
                bitmap = customPhotoBitmap.asImageBitmap(),
                contentDescription = "Custom workout photo background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Legible theme-bound vertical scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                vc.background.copy(alpha = 0.55f),
                                vc.background.copy(alpha = 0.35f),
                                vc.background.copy(alpha = 0.88f),
                                vc.background.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
        } else {
            // Layered radial theme-accent glow + geometric training grid
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Top-right accent aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (style == ShareCardBackdropStyle.CONTRAST) 0.30f else 0.22f),
                            accent.copy(alpha = 0f)
                        ),
                        center = Offset(w * 0.85f, h * 0.14f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.85f, h * 0.14f)
                )

                // Bottom-left secondary aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.16f),
                            accent.copy(alpha = 0f)
                        ),
                        center = Offset(w * 0.15f, h * 0.86f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.15f, h * 0.86f)
                )

                // Crisp subtle architectural grid lines
                val step = w / 6f
                var x = step
                while (x < w) {
                    drawLine(
                        color = subtleGridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f
                    )
                    x += step
                }
                var y = step
                while (y < h) {
                    drawLine(
                        color = subtleGridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                    y += step
                }
            }
        }

        // Crisp inner frame border
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = vc.background.copy(alpha = 0f),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header: Brand Pill + Date + Streak
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accent,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.FitnessCenter,
                                        contentDescription = null,
                                        tint = vc.onAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "VEERYA CHARYA",
                                    color = vc.foreground,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp
                                )
                                Text(
                                    text = data.dateLabel.uppercase(Locale.US),
                                    color = vc.muted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }

                        if (data.streakDays > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vc.accentSoft,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${data.streakDays}D STREAK",
                                        color = accent,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp
                                    )
                                }
                            }
                        }
                    }

                    // Split Tag + Session Title
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vc.surfaceGlass.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, vc.border)
                        ) {
                            Text(
                                text = data.splitType.uppercase(Locale.US),
                                color = accent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = data.title,
                            color = vc.foreground,
                            fontSize = 23.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Middle Hero Volume + PR Banner + 3-Tile Stats Strip
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = vc.surfaceElevated.copy(alpha = if (customPhotoBitmap != null) 0.82f else 0.92f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "TOTAL VOLUME MOVED",
                                color = vc.muted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = data.totalVolumeDisplay,
                                color = accent,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (data.prCount > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${data.prCount} NEW PR${if (data.prCount > 1) "s" else ""}" +
                                            if (data.prExerciseNames.isNotEmpty()) {
                                                " · ${data.prExerciseNames.first()}"
                                            } else "",
                                        color = vc.foreground,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 3 Core Metric Tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShareCardMiniMetric(
                            label = "SETS",
                            value = "${data.totalWorkingSets}",
                            modifier = Modifier.weight(1f),
                            hasPhoto = customPhotoBitmap != null
                        )
                        ShareCardMiniMetric(
                            label = "TIME",
                            value = "${data.durationMinutes}m",
                            modifier = Modifier.weight(1f),
                            hasPhoto = customPhotoBitmap != null
                        )
                        ShareCardMiniMetric(
                            label = "BURN",
                            value = "${data.caloriesBurned}",
                            suffix = "kcal",
                            modifier = Modifier.weight(1f),
                            hasPhoto = customPhotoBitmap != null
                        )
                    }

                    // Worked Muscles / Highlights Chips
                    val chips = if (data.workedMuscles.isNotEmpty()) {
                        data.workedMuscles.take(4)
                    } else {
                        data.highlightExercises.take(3)
                    }
                    if (chips.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            chips.forEach { label ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = vc.surfaceField.copy(alpha = if (customPhotoBitmap != null) 0.80f else 0.95f),
                                    border = BorderStroke(1.dp, vc.border)
                                ) {
                                    Text(
                                        text = label,
                                        color = vc.foreground,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Footer Signature
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(vc.border)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TRAIN · FUEL · CHARYA",
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "SESSION LOGGED",
                            color = vc.muted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareCardMiniMetric(
    label: String,
    value: String,
    suffix: String = "",
    hasPhoto: Boolean,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = vc.surfaceElevated.copy(alpha = if (hasPhoto) 0.80f else 0.90f),
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = vc.muted,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.9.sp
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = value,
                    color = vc.foreground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                if (suffix.isNotEmpty()) {
                    Text(
                        text = suffix,
                        color = vc.muted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
        }
    }
}
