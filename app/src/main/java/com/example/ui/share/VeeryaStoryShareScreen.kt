package com.example.ui.share

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DateUtils
import com.example.data.DomainLogic
import com.example.data.FoodLog
import com.example.data.Habit
import com.example.data.NutritionGoal
import com.example.data.TrainingIntelligence
import com.example.data.WorkoutLog
import com.example.domain.DailyDisciplineDay
import com.example.domain.UnifiedHeatmapAggregator
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Live daily summary payload rendered on the 9:16 Veerya Story Share card.
 */
data class VeeryaStoryData(
    val milestoneLabel: String,
    val dateLabel: String,
    val caloriesBurned: Int,
    val workoutMinutes: Int,
    val proteinGrams: Int,
    val proteinTargetGrams: Int,
    val streakDays: Int,
    /** 28 values (4 rows x 7 columns), each normalized 0f..1f for the last 28 days. */
    val heatmapLevels: List<Float>
)

fun buildVeeryaStoryData(
    milestoneLabel: String,
    workouts: List<WorkoutLog>,
    foodLogs: List<FoodLog>,
    nutritionGoal: NutritionGoal?,
    habits: List<Habit>,
    bodyWeightKg: Double,
    overrideSessionMinutes: Int? = null,
    overrideCaloriesBurned: Int? = null,
    unifiedDisciplineDays: List<DailyDisciplineDay> = emptyList()
): VeeryaStoryData {
    val todayCal = DateUtils.todayCalendar()
    val todayKey = DateUtils.localDateKey(todayCal)
    val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.US)

    val todayWorkouts = workouts.filter { it.date == todayKey }
    val liveBurn = todayWorkouts.sumOf {
        TrainingIntelligence.effectiveCaloriesForLog(it, bodyWeightKg)
    }
    val liveMinutes = todayWorkouts.sumOf { it.durationMinutes.coerceAtLeast(0) }
        .let { mins ->
            if (mins > 0) mins
            else todayWorkouts.sumOf { (it.sets.coerceAtLeast(1) * 3) }
        }

    val proteinToday = foodLogs
        .filter { it.date == todayKey }
        .sumOf { it.protein }
        .coerceAtLeast(0)
    val proteinTarget = (nutritionGoal?.targetProtein ?: 150).coerceAtLeast(40)

    val topStreak = if (unifiedDisciplineDays.isNotEmpty()) {
        UnifiedHeatmapAggregator.activeDisciplineStreak(unifiedDisciplineDays)
    } else {
        habits
            .filter { !it.schedule.isWeekly }
            .maxOfOrNull { DomainLogic.getDailyStreak(it, todayCal) }
            ?: habits.count { todayKey in it.completions }
    }

    val heatmap28 = if (unifiedDisciplineDays.isNotEmpty()) {
        UnifiedHeatmapAggregator.last28DayIntensityLevels(unifiedDisciplineDays)
    } else {
        val totalHabits = habits.size.coerceAtLeast(1)
        (27 downTo 0).map { daysAgo ->
            val c = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val key = DateUtils.localDateKey(c)
            val habitHits = habits.count { key in it.completions }
            val workoutHit = workouts.any { it.date == key }
            val raw = (habitHits.toFloat() / totalHabits.toFloat()) + (if (workoutHit) 0.25f else 0f)
            raw.coerceIn(0f, 1f)
        }
    }

    return VeeryaStoryData(
        milestoneLabel = milestoneLabel,
        dateLabel = dateFmt.format(todayCal.time).uppercase(Locale.US),
        caloriesBurned = (overrideCaloriesBurned ?: liveBurn).coerceAtLeast(liveBurn),
        workoutMinutes = (overrideSessionMinutes ?: liveMinutes).coerceAtLeast(liveMinutes),
        proteinGrams = proteinToday,
        proteinTargetGrams = proteinTarget,
        streakDays = topStreak,
        heatmapLevels = heatmap28
    )
}

/**
 * Full-screen Strava-style 9:16 Instagram Story Share Studio for Veerya Charya.
 * - Captures ONLY the pure 9:16 story artwork via GraphicsLayer.toImageBitmap()
 *   so the Choose Photo / Default toggle and Share CTAs never appear in the exported PNG.
 * - Adapts 100% dynamically to VeeryaTheme.colors (zero hardcoded accent colors).
 */
@Composable
fun VeeryaStoryShareScreen(
    data: VeeryaStoryData,
    onDismiss: () -> Unit,
    onStatusMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val vc = VeeryaTheme.colors
    val context = LocalContext.current
    val haptics = LocalVeeryaHaptics.current
    val coroutineScope = rememberCoroutineScope()

    val storyGraphicsLayer = rememberGraphicsLayer()
    var useCustomPhoto by remember { mutableStateOf(false) }
    var pickedPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val decoded = SocialStorySharer.decodePickedPhotoBitmap(context, uri)
                if (decoded != null) {
                    pickedPhotoBitmap = decoded
                    useCustomPhoto = true
                } else {
                    onStatusMessage("Could not load that photo. Using default backdrop.")
                }
            }
        }
    }

    val handleDownloadToGallery: () -> Unit = {
        if (!isExporting) {
            isExporting = true
            haptics.select()
            coroutineScope.launch {
                try {
                    val captured = storyGraphicsLayer.toImageBitmap().asAndroidBitmap()
                    when (val res = SocialStorySharer.saveToGallery(context, captured)) {
                        is StoryShareResult.SavedToGallery -> {
                            haptics.success()
                            onStatusMessage("Saved to Gallery (Pictures/VeeryaCharya)")
                        }
                        is StoryShareResult.Failed -> {
                            onStatusMessage(res.message)
                        }
                        else -> Unit
                    }
                } catch (_: Exception) {
                    onStatusMessage("Could not save Story image. Please try again.")
                } finally {
                    isExporting = false
                }
            }
        }
    }

    val handleExportAndShare: (SocialTarget) -> Unit = { target ->
        if (!isExporting) {
            isExporting = true
            haptics.select()
            coroutineScope.launch {
                try {
                    val captured = storyGraphicsLayer.toImageBitmap().asAndroidBitmap()
                    val uri = SocialStorySharer.exportStoryBitmapToUri(context, captured)
                    if (uri == null) {
                        onStatusMessage("Unable to prepare Story image. Try again.")
                    } else {
                        when (val result = SocialStorySharer.shareToSocial(
                            context = context,
                            imageUri = uri,
                            target = target,
                            attributionUrl = VEERYA_STORY_ATTRIBUTION_URL
                        )) {
                            StoryShareResult.OpenedInstagram,
                            StoryShareResult.OpenedSnapchat -> haptics.success()
                            StoryShareResult.OpenedSystemShare -> haptics.tap()
                            is StoryShareResult.Failed -> onStatusMessage(result.message)
                            else -> Unit
                        }
                    }
                } catch (_: Exception) {
                    onStatusMessage("Could not render Story card. Please try again.")
                } finally {
                    isExporting = false
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(vc.mediaCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("veerya_story_share_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. TOP CONTROL BAR (Outside capture canvas)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(vc.onMedia.copy(alpha = 0.08f))
                        .testTag("story_share_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Story Share",
                        tint = vc.onMedia
                    )
                }

                // Segmented Backdrop Toggle: Default vs Choose Photo
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = vc.onMedia.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.14f))
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        BackdropTogglePill(
                            label = "Default",
                            icon = Icons.Filled.Palette,
                            selected = !useCustomPhoto,
                            accentColor = vc.accent,
                            onAccentColor = vc.onAccent,
                            onClick = {
                                haptics.tap()
                                useCustomPhoto = false
                            },
                            testTag = "story_backdrop_default_toggle"
                        )
                        BackdropTogglePill(
                            label = "Choose Photo",
                            icon = Icons.Filled.Image,
                            selected = useCustomPhoto && pickedPhotoBitmap != null,
                            accentColor = vc.accent,
                            onAccentColor = vc.onAccent,
                            onClick = {
                                haptics.tap()
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            testTag = "story_backdrop_photo_toggle"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. LIVE 9:16 STORY PREVIEW STAGE (Inner box captured cleanly via GraphicsLayer)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val frameModifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(9f / 16f, matchHeightConstraintsFirst = true)
                    .widthIn(max = maxWidth)

                Box(
                    modifier = frameModifier
                        .clip(RoundedCornerShape(24.dp))
                        .border(
                            BorderStroke(1.dp, vc.accent.copy(alpha = 0.36f)),
                            RoundedCornerShape(24.dp)
                        )
                ) {
                    // PURE 9:16 CAPTURE TARGET — zero outer controls, full-bleed sharp corners
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                storyGraphicsLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(storyGraphicsLayer)
                            }
                            .testTag("story_share_9_16_canvas")
                    ) {
                        StoryCardArtwork(
                            data = data,
                            photoBitmap = if (useCustomPhoto) pickedPhotoBitmap else null
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. BOTTOM SHARE & DOWNLOAD ACTION BAR (Instagram + Snapchat + Download PNG + More)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Primary Instagram CTA
                Surface(
                    onClick = { handleExportAndShare(SocialTarget.INSTAGRAM) },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accent,
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 52.dp)
                        .testTag("story_share_instagram_cta")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                color = vc.onAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Saving…",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = vc.onAccent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = vc.onAccent,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Instagram",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = vc.onAccent,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Direct Snapchat CTA
                Surface(
                    onClick = { handleExportAndShare(SocialTarget.SNAPCHAT) },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(999.dp),
                    color = vc.onMedia.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.20f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("story_share_snapchat_cta")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = null,
                            tint = vc.onMedia,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Snapchat",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = vc.onMedia,
                            maxLines = 1
                        )
                    }
                }

                // Permanent Save to Gallery (Download PNG) button
                Surface(
                    onClick = handleDownloadToGallery,
                    enabled = !isExporting,
                    shape = CircleShape,
                    color = vc.onMedia.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.20f)),
                    modifier = Modifier
                        .size(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("story_share_download_png_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Download PNG to Gallery",
                            tint = vc.onMedia,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // General System Share Sheet button
                Surface(
                    onClick = { handleExportAndShare(SocialTarget.GENERAL) },
                    enabled = !isExporting,
                    shape = CircleShape,
                    color = vc.onMedia.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .size(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("story_share_system_sheet_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share via other apps",
                            tint = vc.onMedia,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackdropTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: Color,
    onAccentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val vc = VeeryaTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accentColor else Color.Transparent,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) onAccentColor else vc.onMedia.copy(alpha = 0.78f),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) onAccentColor else vc.onMedia.copy(alpha = 0.82f),
                maxLines = 1
            )
        }
    }
}

/**
 * Pure 9:16 Strava-style Story Canvas.
 * Dynamically adapts every glow, ring, heatmap tile, gradient backdrop, and top-right V emblem
 * to the active VeeryaTheme.colors accent.
 */
@Composable
private fun StoryCardArtwork(
    data: VeeryaStoryData,
    photoBitmap: Bitmap?
) {
    val vc = VeeryaTheme.colors
    val accentGlow = remember(vc.accent, vc.onMedia) { lerp(vc.accent, vc.onMedia, 0.34f) }
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    val formattedTime = remember(data.workoutMinutes) {
        val mins = data.workoutMinutes.coerceAtLeast(0)
        when {
            mins >= 60 -> {
                val h = mins / 60
                val m = mins % 60
                if (m == 0) "${h}h" else "${h}h ${m}m"
            }
            mins > 0 -> "${mins}m"
            else -> "0m"
        }
    }

    val proteinFraction = (data.proteinGrams.toFloat() / data.proteinTargetGrams.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)
    val proteinPercent = (proteinFraction * 100f).roundToInt()

    Box(modifier = Modifier.fillMaxSize()) {
        // LAYER 1: BACKDROP (Theme-accent-to-OLED-black gradient OR user gallery photo)
        AnimatedContent(
            targetState = photoBitmap,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "story_backdrop_transition",
            modifier = Modifier.fillMaxSize()
        ) { bmp ->
            if (bmp != null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected Story background photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Strava-grade subtle top & bottom legibility scrim
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to vc.mediaScrim.copy(alpha = 0.54f),
                                        0.32f to vc.mediaScrim.copy(alpha = 0.18f),
                                        0.62f to vc.mediaScrim.copy(alpha = 0.36f),
                                        1.0f to vc.mediaScrim.copy(alpha = 0.84f)
                                    )
                                )
                            )
                    )
                }
            } else {
                // Default Theme-Accent-to-Black Atmospheric Gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to vc.accent.copy(alpha = 0.52f),
                                    0.28f to vc.accent.copy(alpha = 0.22f),
                                    0.64f to com.example.ui.theme.StudioPalette.StageCharcoal,
                                    1.0f to vc.mediaScrim
                                )
                            )
                        )
                ) {
                    // Radial spotlight bloom behind the top-right V emblem
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accentGlow.copy(alpha = 0.42f),
                                    vc.accent.copy(alpha = 0.14f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.86f, size.height * 0.10f),
                                radius = size.width * 0.68f
                            ),
                            radius = size.width * 0.68f,
                            center = Offset(size.width * 0.86f, size.height * 0.10f)
                        )
                        // Subtle bottom ambient rim
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    vc.accent.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.18f, size.height * 0.88f),
                                radius = size.width * 0.62f
                            ),
                            radius = size.width * 0.62f,
                            center = Offset(size.width * 0.18f, size.height * 0.88f)
                        )
                    }
                }
            }
        }

        // LAYER 2: COMPACT GRADIENT V EMBLEM (TOP-RIGHT CORNER)
        CompactGradientVEmblem(
            accentColor = vc.accent,
            accentGlow = accentGlow,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 18.dp, end = 18.dp)
        )

        // LAYER 3: TRANSPARENT STRAVA-STYLE DATA OVERLAY
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top-Left Editorial Header
            Column(
                modifier = Modifier.padding(end = 56.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${data.dateLabel} · ${data.milestoneLabel.uppercase(Locale.US)}",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    color = vc.onMedia.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "TODAY'S SUMMARY",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp,
                    color = vc.onMedia
                )
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(vc.accent, accentGlow)
                            )
                        )
                )
            }

            // Center-Bottom Strava Telemetry Block
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Hero Metrics: CALORIES BURNED + TIME
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "CALORIES BURNED",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.3.sp,
                            color = accentGlow
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = numberFmt.format(data.caloriesBurned),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-1.2).sp,
                                color = vc.onMedia,
                                lineHeight = 42.sp
                            )
                            Text(
                                text = "KCAL",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = vc.onMedia.copy(alpha = 0.72f),
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "TIME",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.3.sp,
                            color = vc.onMedia.copy(alpha = 0.68f)
                        )
                        Text(
                            text = formattedTime,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                            color = vc.onMedia
                        )
                    }
                }

                // Subtle translucent separator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    vc.accent.copy(alpha = 0.55f),
                                    vc.onMedia.copy(alpha = 0.16f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Middle Row: PROTEIN Ring (left) + DAY STREAK & 4-Row Mini Heatmap (right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Protein Progress Ring
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "PROTEIN",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = vc.onMedia.copy(alpha = 0.74f)
                        )
                        Box(
                            modifier = Modifier.size(86.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 7.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(
                                    color = vc.onMedia.copy(alpha = 0.14f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(vc.accent, accentGlow, vc.onMedia, vc.accent)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = (360f * proteinFraction).coerceAtLeast(if (data.proteinGrams > 0) 14f else 0f),
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${data.proteinGrams}g",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = vc.onMedia
                                )
                                Text(
                                    text = "$proteinPercent%",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentGlow
                                )
                            }
                        }
                    }

                    // Day Streak + 4-Row Mini Heatmap (4 rows x 7 columns = 28 days)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = accentGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${data.streakDays}",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = vc.onMedia
                            )
                            Text(
                                text = "DAY STREAK",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                                color = vc.onMedia.copy(alpha = 0.74f)
                            )
                        }

                        // 4-Row x 7-Column Charya Intensity Heatmap
                        val normalized = remember(data.heatmapLevels) {
                            if (data.heatmapLevels.size >= 28) data.heatmapLevels.takeLast(28)
                            else List(28 - data.heatmapLevels.size) { 0f } + data.heatmapLevels
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (row in 0 until 4) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (col in 0 until 7) {
                                        val intensity = normalized[row * 7 + col].coerceIn(0f, 1f)
                                        val tileColor = when {
                                            intensity >= 0.85f -> vc.accent
                                            intensity >= 0.55f -> vc.accent.copy(alpha = 0.72f)
                                            intensity >= 0.20f -> vc.accent.copy(alpha = 0.40f)
                                            else -> vc.onMedia.copy(alpha = 0.12f)
                                        }
                                        val tileBorder = if (intensity >= 0.85f) {
                                            vc.onMedia.copy(alpha = 0.32f)
                                        } else {
                                            vc.onMedia.copy(alpha = 0.06f)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(tileColor)
                                                .border(0.5.dp, tileBorder, RoundedCornerShape(4.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Signature Lockup
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "TRAIN · FUEL · CHARYA",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.2.sp,
                        color = accentGlow
                    )
                    Text(
                        text = "ONE SYSTEM. ZERO EXCUSES.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                        color = vc.onMedia.copy(alpha = 0.84f)
                    )
                }
            }
        }
    }
}

/**
 * Compact top-right gradient V emblem using Veerya's exact brand logo masked
 * with the active theme accent gradient.
 */
@Composable
private fun CompactGradientVEmblem(
    accentColor: Color,
    accentGlow: Color,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(vc.mediaScrim.copy(alpha = 0.42f))
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            vc.onMedia.copy(alpha = 0.34f),
                            accentColor.copy(alpha = 0.80f)
                        )
                    )
                ),
                RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.veerya_brand_app_icon_transparent),
            contentDescription = "Veerya V Emblem",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithCache {
                    val gradient = Brush.linearGradient(
                        colors = listOf(vc.onMedia, accentGlow, accentColor)
                    )
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush = gradient, blendMode = BlendMode.SrcIn)
                    }
                }
        )
    }
}
