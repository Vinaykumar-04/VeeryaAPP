package com.example.ui.train

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AnatomicalMuscle
import com.example.data.TrainCatalog36
import com.example.data.WorkoutLog
import com.example.domain.DailyDisciplineDay
import com.example.domain.MuscleReadinessSnapshot
import com.example.domain.ProgressionEngine
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.share.ShareCardPalette
import com.example.ui.share.ShareCardPaletteExtractor
import com.example.ui.share.SocialStorySharer
import com.example.ui.share.SocialTarget
import com.example.ui.share.StoryShareResult
import com.example.ui.theme.VeeryaTheme
import com.example.viewmodel.SessionCompleteReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Snapshot of the 4 daily discipline rings (Charya, Train, Fuel, Steps) for the Share Story card.
 */
data class ShareDailyRingsSnapshot(
    val charyaProgress: Float = 0f,
    val trainProgress: Float = 0f,
    val fuelProgress: Float = 0f,
    val stepsProgress: Float = 0f,
    val charyaLabel: String = "0/0",
    val trainLabel: String = "0/1",
    val fuelLabel: String = "0 kcal",
    val stepsLabel: String = "0"
) {
    val averagePercent: Int
        get() = (((charyaProgress.coerceIn(0f, 1f) +
            trainProgress.coerceIn(0f, 1f) +
            fuelProgress.coerceIn(0f, 1f) +
            stepsProgress.coerceIn(0f, 1f)) / 4f) * 100f).roundToInt().coerceIn(0, 100)
}

/**
 * Selectable visual graphic embedded inside the Share to Story glass capsule.
 * Default is HEATMAP (2-row glowing matrix + streak) and switchable to DAILY_RINGS, MUSCLE_MAP, or NONE.
 */
enum class ShareCardVisualOption(val label: String) {
    HEATMAP("Heatmap"),
    DAILY_RINGS("Daily Rings"),
    MUSCLE_MAP("Muscle Map"),
    NONE("Minimal")
}

/**
 * Immutable data payload rendered onto the 9:16 Share to Story Workout Card.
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
    val highlightExercises: List<String> = emptyList(),
    val todaySteps: Int = 0,
    val stepGoal: Int = 10_000,
    val proteinGrams: Int = 0,
    val proteinTargetGrams: Int = 150,
    val foodCaloriesToday: Int = 0,
    val dailyRings: ShareDailyRingsSnapshot? = null,
    val disciplineDays: List<DailyDisciplineDay> = emptyList(),
    val muscleReadiness: Map<AnatomicalMuscle, MuscleReadinessSnapshot> = emptyMap(),
    val isAiCalorieEstimate: Boolean = false,
    val isManualCalorieOverride: Boolean = false,
    val aiCalorieNote: String = ""
) {
    companion object {
        fun fromSessionReport(
            report: SessionCompleteReport,
            weightUnit: String,
            streakDays: Int = 0,
            todaySteps: Int = 0,
            stepGoal: Int = 10_000,
            proteinGrams: Int = 0,
            proteinTargetGrams: Int = 150,
            foodCaloriesToday: Int = 0,
            dailyRings: ShareDailyRingsSnapshot? = null,
            disciplineDays: List<DailyDisciplineDay> = emptyList(),
            muscleReadiness: Map<AnatomicalMuscle, MuscleReadinessSnapshot> = emptyMap()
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
                streakDays = streakDays,
                todaySteps = todaySteps,
                stepGoal = stepGoal.coerceAtLeast(1000),
                proteinGrams = proteinGrams,
                proteinTargetGrams = proteinTargetGrams.coerceAtLeast(40),
                foodCaloriesToday = foodCaloriesToday,
                dailyRings = dailyRings,
                disciplineDays = disciplineDays,
                muscleReadiness = muscleReadiness,
                isAiCalorieEstimate = report.isAiCalorieEstimate,
                isManualCalorieOverride = report.isManualCalorieOverride,
                aiCalorieNote = report.aiCalorieBreakdown
            )
        }

        fun fromWorkoutDay(
            dateKey: String,
            logs: List<WorkoutLog>,
            weightUnit: String,
            streakDays: Int = 0,
            overrideCaloriesBurned: Int? = null,
            todaySteps: Int = 0,
            stepGoal: Int = 10_000,
            proteinGrams: Int = 0,
            proteinTargetGrams: Int = 150,
            foodCaloriesToday: Int = 0,
            dailyRings: ShareDailyRingsSnapshot? = null,
            disciplineDays: List<DailyDisciplineDay> = emptyList(),
            muscleReadiness: Map<AnatomicalMuscle, MuscleReadinessSnapshot> = emptyMap(),
            isAiCalorieEstimate: Boolean = false
        ): TrainShareCardData {
            val totalVolKg = logs.sumOf { it.weight * it.sets * it.reps }
            val totalSets = logs.sumOf { it.sets }
            val loggedMinutes = logs.sumOf { it.durationMinutes.coerceAtLeast(0) }
            val estMinutes = if (loggedMinutes > 0) loggedMinutes else (totalSets * 3).coerceIn(15, 120)
            val loggedCalories = logs.sumOf { it.caloriesBurned.coerceAtLeast(0) }
            val estCalories = when {
                overrideCaloriesBurned != null && overrideCaloriesBurned > 0 -> overrideCaloriesBurned
                loggedCalories > 0 -> loggedCalories
                logs.isEmpty() -> 0
                else -> (estMinutes * 6.0).toInt().coerceAtLeast(60)
            }
            val muscles = logs.mapNotNull { log ->
                TrainCatalog36.findByName(log.exercise)?.primaryMuscle?.label
            }.distinct()
            val primaryFocus = muscles.take(2).joinToString(" & ").ifBlank { "Daily Discipline" }
            return TrainShareCardData(
                title = if (logs.isEmpty()) "Today's Summary" else "$primaryFocus Session",
                splitType = if (logs.isEmpty()) "Active Recovery" else "${logs.size} Movements",
                dateLabel = dateKey,
                durationMinutes = if (logs.isEmpty()) 0 else estMinutes,
                totalWorkingSets = totalSets,
                totalVolumeDisplay = ProgressionEngine.formatWeight(totalVolKg, weightUnit),
                caloriesBurned = estCalories,
                workedMuscles = muscles,
                streakDays = streakDays,
                highlightExercises = logs.map { it.exercise }.distinct().take(3),
                todaySteps = todaySteps,
                stepGoal = stepGoal.coerceAtLeast(1000),
                proteinGrams = proteinGrams,
                proteinTargetGrams = proteinTargetGrams.coerceAtLeast(40),
                foodCaloriesToday = foodCaloriesToday,
                dailyRings = dailyRings,
                disciplineDays = disciplineDays,
                muscleReadiness = muscleReadiness,
                isAiCalorieEstimate = isAiCalorieEstimate
            )
        }
    }
}

/**
 * Full-screen 9:16 Share to Story Studio for Veerya Charya.
 * - Matches the editorial atmospheric dark-glow Story design using active VeeryaTheme.colors.accent
 *   with zero hardcoded hex colors.
 * - Captures ONLY the pure 9:16 story artwork via rememberGraphicsLayer() so studio chrome,
 *   Choose Photo / Default / Customize toggles, and Share CTAs never appear in exported PNGs.
 * - Supports selective metric toggles (Calories Burnt, Workout Time, Steps, Fuel/Protein, Streak)
 *   and visual imagery switching (Heatmap strip [default], Daily Rings, 3D Muscle Map, Minimal),
 *   plus AI-first / manual calorie override support.
 */
@Composable
fun TrainShareCardOverlay(
    data: TrainShareCardData,
    onDismiss: () -> Unit,
    onStatusMessage: (String) -> Unit = {},
    isEstimatingAiCalories: Boolean = false,
    onRequestAiCalories: (() -> Unit)? = null,
    onManualCaloriesOverride: ((Int) -> Unit)? = null,
    initialVisualOption: ShareCardVisualOption = ShareCardVisualOption.HEATMAP,
    initialPhotoUri: android.net.Uri? = null
) {
    BackHandler { onDismiss() }
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardGraphicsLayer = rememberGraphicsLayer()

    var customPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var extractedPalette by remember { mutableStateOf<ShareCardPalette?>(null) }
    var photoScale by remember { mutableFloatStateOf(1f) }
    var photoOffsetX by remember { mutableFloatStateOf(0f) }
    var photoOffsetY by remember { mutableFloatStateOf(0f) }
    var isPhotoGesturing by remember { mutableStateOf(false) }
    var cardFrameSize by remember { mutableStateOf(IntSize.Zero) }

    var isExporting by remember { mutableStateOf(false) }
    var inlineStatus by remember { mutableStateOf<String?>(null) }
    var showCustomizeDrawer by remember { mutableStateOf(false) }
    var showManualKcalDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialPhotoUri) {
        if (initialPhotoUri != null) {
            val decoded = withContext(Dispatchers.IO) {
                SocialStorySharer.decodePickedPhotoBitmap(context, initialPhotoUri)
            }
            if (decoded != null) {
                photoScale = 1f
                photoOffsetX = 0f
                photoOffsetY = 0f
                customPhotoBitmap = decoded
            }
        }
    }

    // Auto-extract cohesive dark-scrim palette whenever a gallery photo is selected
    LaunchedEffect(customPhotoBitmap, vc.accent, vc.mediaScrim, vc.onMedia) {
        val bmp = customPhotoBitmap
        if (bmp == null) {
            extractedPalette = null
        } else {
            extractedPalette = ShareCardPaletteExtractor.extract(
                bitmap = bmp,
                fallbackAccent = vc.accent,
                fallbackScrim = vc.mediaScrim,
                fallbackOnMedia = vc.onMedia
            )
        }
    }

    val activeAccent by animateColorAsState(
        targetValue = extractedPalette?.accent ?: vc.accent,
        animationSpec = tween(360),
        label = "share_palette_accent"
    )
    val activeHighlight by animateColorAsState(
        targetValue = extractedPalette?.accentHighlight ?: vc.accent.copy(alpha = 0.90f),
        animationSpec = tween(360),
        label = "share_palette_highlight"
    )
    val activeScrim by animateColorAsState(
        targetValue = extractedPalette?.scrimDark ?: vc.mediaScrim,
        animationSpec = tween(360),
        label = "share_palette_scrim"
    )
    val activeGlassFill by animateColorAsState(
        targetValue = extractedPalette?.glassSurface ?: vc.onMedia.copy(alpha = 0.08f),
        animationSpec = tween(360),
        label = "share_palette_glass_fill"
    )
    val activeGlassBorder by animateColorAsState(
        targetValue = extractedPalette?.glassBorder ?: vc.onMedia.copy(alpha = 0.15f),
        animationSpec = tween(360),
        label = "share_palette_glass_border"
    )

    val clampPhotoOffsets: (Float, Float, Float) -> Pair<Float, Float> = { rawX, rawY, scale ->
        val bmp = customPhotoBitmap
        val fw = cardFrameSize.width.toFloat()
        val fh = cardFrameSize.height.toFloat()
        if (bmp == null || fw <= 0f || fh <= 0f || bmp.width <= 0 || bmp.height <= 0) {
            0f to 0f
        } else {
            val imgAspect = bmp.width.toFloat() / bmp.height.toFloat()
            val frameAspect = fw / fh
            val baseW = if (imgAspect > frameAspect) fh * imgAspect else fw
            val baseH = if (imgAspect > frameAspect) fh else fw / imgAspect
            val maxX = ((baseW * scale - fw) / 2f).coerceAtLeast(0f)
            val maxY = ((baseH * scale - fh) / 2f).coerceAtLeast(0f)
            rawX.coerceIn(-maxX, maxX) to rawY.coerceIn(-maxY, maxY)
        }
    }

    val resetPhotoFrame: () -> Unit = {
        photoScale = 1f
        photoOffsetX = 0f
        photoOffsetY = 0f
    }

    // Selective Input Toggles
    var showCalories by remember { mutableStateOf(true) }
    var showTime by remember { mutableStateOf(true) }
    var showSteps by remember { mutableStateOf(data.todaySteps > 0) }
    var showFuelPill by remember { mutableStateOf(data.proteinGrams > 0 || data.foodCaloriesToday > 0) }
    var showStreak by remember { mutableStateOf(true) }
    var visualOption by remember(initialVisualOption) { mutableStateOf(initialVisualOption) }
    var localManualCalories by remember(data.caloriesBurned) { mutableStateOf<Int?>(null) }

    val effectiveCalories = localManualCalories ?: data.caloriesBurned
    val effectiveData = remember(data, effectiveCalories, localManualCalories) {
        data.copy(
            caloriesBurned = effectiveCalories,
            isManualCalorieOverride = data.isManualCalorieOverride || localManualCalories != null,
            isAiCalorieEstimate = if (localManualCalories != null) false else data.isAiCalorieEstimate
        )
    }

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
                    resetPhotoFrame()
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
                            inlineStatus = "Failed to render story card"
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

    val stageObsidian = lerp(vc.background, vc.mediaScrim, if (vc.isDark) 0.92f else 0.96f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(stageObsidian)
            .testTag("train_share_card_overlay")
    ) {
        // ═══ FULL-BLEED 9:16 CAPTURED STORY CANVAS (Bounded to viewport width & height) ═══
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            val targetAspect = 9f / 16f
            val containerAspect = if (maxHeight > 0.dp) maxWidth / maxHeight else targetAspect
            val isWidthLimited = containerAspect <= targetAspect
            val cardSizeModifier = if (isWidthLimited) {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(targetAspect, matchHeightConstraintsFirst = false)
            } else {
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(targetAspect, matchHeightConstraintsFirst = true)
            }
            val topInsetDp = if (isWidthLimited) 22 else 64
            val bottomInsetDp = when {
                isWidthLimited && showCustomizeDrawer -> 168
                isWidthLimited -> 72
                showCustomizeDrawer -> 248
                else -> 168
            }

            Box(
                modifier = cardSizeModifier
                    .then(
                        if (isWidthLimited) Modifier.clip(RoundedCornerShape(20.dp))
                        else Modifier
                    )
                    .onSizeChanged { cardFrameSize = it }
                    .then(
                        if (customPhotoBitmap != null) {
                            Modifier
                                .pointerInput(customPhotoBitmap) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            haptics.select()
                                            if (photoScale > 1.05f || photoOffsetX != 0f || photoOffsetY != 0f) {
                                                resetPhotoFrame()
                                            } else {
                                                photoScale = 1.9f
                                            }
                                        }
                                    )
                                }
                                .pointerInput(customPhotoBitmap, cardFrameSize) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        isPhotoGesturing = true
                                        val nextScale = (photoScale * zoom).coerceIn(1f, 4f)
                                        val (cx, cy) = clampPhotoOffsets(
                                            photoOffsetX + pan.x,
                                            photoOffsetY + pan.y,
                                            nextScale
                                        )
                                        photoScale = nextScale
                                        photoOffsetX = cx
                                        photoOffsetY = cy
                                    }
                                }
                        } else {
                            Modifier
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            cardGraphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(cardGraphicsLayer)
                        }
                        .testTag("train_share_card_canvas")
                ) {
                    EditorialStoryCardCanvas(
                        data = effectiveData,
                        customPhotoBitmap = customPhotoBitmap,
                        photoScale = photoScale,
                        photoOffsetX = photoOffsetX,
                        photoOffsetY = photoOffsetY,
                        activeAccent = activeAccent,
                        activeHighlight = activeHighlight,
                        activeScrim = activeScrim,
                        activeGlassFill = activeGlassFill,
                        activeGlassBorder = activeGlassBorder,
                        showCalories = showCalories,
                        showTime = showTime,
                        showSteps = showSteps,
                        showFuelPill = showFuelPill,
                        showStreak = showStreak,
                        visualOption = visualOption,
                        applyStatusBarTopInset = !isWidthLimited,
                        topSafePaddingDp = topInsetDp,
                        bottomSafePaddingDp = bottomInsetDp
                    )
                }

                // Subtle rule-of-thirds crop guide shown ONLY while actively panning/zooming (excluded from export!)
                if (customPhotoBitmap != null && isPhotoGesturing) {
                    LaunchedEffect(photoScale, photoOffsetX, photoOffsetY) {
                        delay(700L)
                        isPhotoGesturing = false
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineColor = vc.onMedia.copy(alpha = 0.28f)
                        val strokeW = 1.dp.toPx()
                        drawLine(lineColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), strokeW)
                        drawLine(lineColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), strokeW)
                        drawLine(lineColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), strokeW)
                        drawLine(lineColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), strokeW)
                    }
                }
            }
        }

        // ═══ TOP STUDIO CHROME (NOT CAPTURED IN EXPORT) ═══
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = CircleShape,
                color = vc.onMedia.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.16f)),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .testTag("train_share_back_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = vc.onMedia,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Text(
                text = "SHARE TO STORY",
                color = vc.onMedia.copy(alpha = 0.88f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.8.sp
            )

            Surface(
                shape = CircleShape,
                color = vc.onMedia.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.16f)),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .testTag("train_share_close_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close share studio",
                        tint = vc.onMedia,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Inline toast/status pill
        AnimatedVisibility(
            visible = inlineStatus != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = stageObsidian.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, vc.accent)
            ) {
                Text(
                    text = inlineStatus.orEmpty(),
                    color = vc.onMedia,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }

        // ═══ BOTTOM FLOATING STUDIO CONTROLS (NOT CAPTURED IN EXPORT) ═══
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Expandable Selective Inputs & Visual Graphic Customizer Drawer
            AnimatedVisibility(
                visible = showCustomizeDrawer,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = stageObsidian.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("train_share_customize_drawer")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Imagery Graphic Selector Row (Heatmap default <-> Daily Rings <-> Muscle Map <-> Minimal)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "GRAPHIC",
                                color = vc.onMedia.copy(alpha = 0.56f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            ShareCardVisualOption.entries.forEach { option ->
                                val selected = visualOption == option
                                ShareCustomizerPill(
                                    label = option.label,
                                    selected = selected,
                                    accent = vc.accent,
                                    onAccent = vc.onAccent,
                                    onClick = {
                                        haptics.select()
                                        visualOption = option
                                    },
                                    modifier = Modifier.testTag("train_share_visual_${option.name.lowercase()}")
                                )
                            }
                        }

                        // Selective Input Toggles Row + AI / Manual Kcal
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STATS",
                                color = vc.onMedia.copy(alpha = 0.56f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            ShareCustomizerPill(
                                label = "Calories",
                                selected = showCalories,
                                accent = vc.accent,
                                onAccent = vc.onAccent,
                                onClick = {
                                    haptics.select()
                                    showCalories = !showCalories
                                },
                                modifier = Modifier.testTag("train_share_toggle_calories")
                            )
                            ShareCustomizerPill(
                                label = "Time",
                                selected = showTime,
                                accent = vc.accent,
                                onAccent = vc.onAccent,
                                onClick = {
                                    haptics.select()
                                    showTime = !showTime
                                },
                                modifier = Modifier.testTag("train_share_toggle_time")
                            )
                            ShareCustomizerPill(
                                label = "Steps",
                                selected = showSteps,
                                accent = vc.accent,
                                onAccent = vc.onAccent,
                                onClick = {
                                    haptics.select()
                                    showSteps = !showSteps
                                },
                                modifier = Modifier.testTag("train_share_toggle_steps")
                            )
                            ShareCustomizerPill(
                                label = "Fuel",
                                selected = showFuelPill,
                                accent = vc.accent,
                                onAccent = vc.onAccent,
                                onClick = {
                                    haptics.select()
                                    showFuelPill = !showFuelPill
                                },
                                modifier = Modifier.testTag("train_share_toggle_fuel")
                            )
                            ShareCustomizerPill(
                                label = "Streak",
                                selected = showStreak,
                                accent = vc.accent,
                                onAccent = vc.onAccent,
                                onClick = {
                                    haptics.select()
                                    showStreak = !showStreak
                                },
                                modifier = Modifier.testTag("train_share_toggle_streak")
                            )
                            if (onRequestAiCalories != null) {
                                ShareCustomizerActionPill(
                                    label = if (isEstimatingAiCalories) "AI..." else "AI Kcal",
                                    icon = Icons.Rounded.AutoAwesome,
                                    accent = vc.accent,
                                    enabled = !isEstimatingAiCalories,
                                    onClick = {
                                        haptics.tap()
                                        localManualCalories = null
                                        onRequestAiCalories()
                                    },
                                    modifier = Modifier.testTag("train_share_ai_kcal_button")
                                )
                            }
                            ShareCustomizerActionPill(
                                label = "Edit Kcal",
                                icon = Icons.Rounded.Edit,
                                accent = vc.accent,
                                enabled = true,
                                onClick = {
                                    haptics.tap()
                                    showManualKcalDialog = true
                                },
                                modifier = Modifier.testTag("train_share_edit_kcal_button")
                            )
                        }
                    }
                }
            }

            // Mockup-matched Floating Pill Segmented Control: [ Choose Photo | Default | Customize ]
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = stageObsidian.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.16f)),
                modifier = Modifier.testTag("train_share_backdrop_bar")
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isPhotoActive = customPhotoBitmap != null
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isPhotoActive) activeAccent else Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.tap()
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("train_share_photo_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = "Choose custom photo backdrop",
                                tint = if (isPhotoActive) vc.onAccent else vc.onMedia.copy(alpha = 0.90f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isPhotoActive) "Change" else "Choose Photo",
                                color = if (isPhotoActive) vc.onAccent else vc.onMedia.copy(alpha = 0.92f),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (isPhotoActive && (photoScale > 1.04f || photoOffsetX != 0f || photoOffsetY != 0f)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vc.onMedia.copy(alpha = 0.14f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptics.select()
                                    resetPhotoFrame()
                                }
                                .testTag("train_share_reset_crop_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = "Reset photo crop",
                                    tint = vc.onMedia,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Reset",
                                    color = vc.onMedia,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (!isPhotoActive) activeAccent else Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.select()
                                customPhotoBitmap = null
                                resetPhotoFrame()
                            }
                            .testTag("train_share_style_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 15.dp)
                        ) {
                            Text(
                                text = "Default",
                                color = if (!isPhotoActive) vc.onAccent else vc.onMedia.copy(alpha = 0.84f),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (showCustomizeDrawer) vc.onMedia.copy(alpha = 0.18f) else Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.select()
                                showCustomizeDrawer = !showCustomizeDrawer
                            }
                            .testTag("train_share_customize_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Customize story stats and visuals",
                                tint = vc.onMedia,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Edit",
                                color = vc.onMedia,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Bottom Primary CTA Row: Vibrant "Share to Instagram Stories" + Small Share + Download
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { executeExport("INSTAGRAM") },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeAccent,
                        contentColor = vc.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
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
                            imageVector = Icons.Rounded.IosShare,
                            contentDescription = "Share to Instagram Stories",
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Share to Instagram Stories",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact Small Share Button (System Share Sheet)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = vc.onMedia.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isExporting) { executeExport("GENERAL") }
                        .testTag("train_share_general_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share story card to other apps",
                            tint = vc.onMedia,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                // Compact Download Button (Gallery)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = vc.onMedia.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isExporting) { executeExport("DOWNLOAD") }
                        .testTag("train_share_download_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Save story card to gallery",
                            tint = vc.onMedia,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }

    if (showManualKcalDialog) {
        ManualCalorieEditDialog(
            initialCalories = effectiveCalories,
            onConfirm = { manualVal ->
                localManualCalories = manualVal
                onManualCaloriesOverride?.invoke(manualVal)
                showManualKcalDialog = false
                inlineStatus = "Updated to $manualVal kcal"
            },
            onDismiss = { showManualKcalDialog = false }
        )
    }
}

@Composable
private fun EditorialStoryCardCanvas(
    data: TrainShareCardData,
    customPhotoBitmap: Bitmap?,
    photoScale: Float,
    photoOffsetX: Float,
    photoOffsetY: Float,
    activeAccent: Color,
    activeHighlight: Color,
    activeScrim: Color,
    activeGlassFill: Color,
    activeGlassBorder: Color,
    showCalories: Boolean,
    showTime: Boolean,
    showSteps: Boolean,
    showFuelPill: Boolean,
    showStreak: Boolean,
    visualOption: ShareCardVisualOption,
    applyStatusBarTopInset: Boolean = true,
    topSafePaddingDp: Int = 64,
    bottomSafePaddingDp: Int
) {
    val vc = VeeryaTheme.colors
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val obsidian = activeScrim
    val cardGlassFill = activeGlassFill
    val cardGlassBorder = activeGlassBorder

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(obsidian)
    ) {
        // ═══ 1. DYNAMIC ATMOSPHERIC BACKDROP OR DRAGGABLE/ZOOMABLE PHOTO ═══
        if (customPhotoBitmap != null) {
            val img = remember(customPhotoBitmap) { customPhotoBitmap.asImageBitmap() }
            Image(
                bitmap = img,
                contentDescription = "Custom story background photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = photoScale
                        scaleY = photoScale
                        translationX = photoOffsetX
                        translationY = photoOffsetY
                    }
            )
            // Legibility gradient scrim tinted by the photo's extracted dark hue
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to obsidian.copy(alpha = 0.28f),
                                0.38f to obsidian.copy(alpha = 0.16f),
                                0.62f to obsidian.copy(alpha = 0.72f),
                                1.0f to obsidian.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
            // Soft ambient bloom matching the photo's extracted highlight hue
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeAccent.copy(alpha = 0.26f),
                            activeHighlight.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.12f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.88f, size.height * 0.12f)
                )
            }
        } else {
            // Dynamic Active Theme Accent Spotlight Glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = obsidian)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeAccent.copy(alpha = 0.54f),
                            activeAccent.copy(alpha = 0.28f),
                            activeAccent.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.08f),
                        radius = size.width * 1.15f
                    ),
                    radius = size.width * 1.15f,
                    center = Offset(size.width * 0.12f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeAccent.copy(alpha = 0.24f),
                            activeAccent.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.08f, size.height * 0.40f),
                        radius = size.width * 0.82f
                    ),
                    radius = size.width * 0.82f,
                    center = Offset(size.width * 0.08f, size.height * 0.40f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeAccent.copy(alpha = 0.18f),
                            activeAccent.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.96f, size.height * 0.48f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.96f, size.height * 0.48f)
                )
            }
        }

        // ═══ 2. TOP-RIGHT ORIGINAL VEERYA V APP SYMBOL ═══
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .then(if (applyStatusBarTopInset) Modifier.statusBarsPadding() else Modifier)
                .padding(top = topSafePaddingDp.dp, end = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            VeeryaStoryMonogramV(
                accent = activeAccent,
                highlight = activeHighlight,
                onMedia = vc.onMedia,
                modifier = Modifier.size(54.dp)
            )
            Text(
                text = "VEERYACHARYA",
                color = activeHighlight.copy(alpha = 0.86f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.0.sp
            )
        }

        // ═══ 3. LOWER EDITORIAL SUMMARY STACK ═══
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = bottomSafePaddingDp.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Headline
            Text(
                text = "TODAY'S SUMMARY",
                color = vc.onMedia,
                fontSize = 27.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Primary 2-Column Hero Metric Row with vertical accent divider
            val heroItems = buildList {
                if (showCalories) {
                    val calLabel = when {
                        data.isAiCalorieEstimate -> "CALORIES BURNT · AI"
                        data.isManualCalorieOverride -> "CALORIES BURNT"
                        else -> "CALORIES BURNT"
                    }
                    add(Triple("${numberFmt.format(data.caloriesBurned)}", "KCAL", calLabel))
                }
                if (showTime) {
                    add(Triple("${data.durationMinutes}", if (data.durationMinutes == 1) "MIN" else "MINS", "TIME"))
                }
                if (showSteps && size < 2) {
                    add(Triple(numberFmt.format(data.todaySteps), if (data.todaySteps == 1) "STEP" else "STEPS", "DAILY STEPS"))
                }
            }

            if (heroItems.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    heroItems.forEachIndexed { idx, (value, unit, caption) ->
                        if (idx > 0) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(44.dp)
                                    .background(activeAccent.copy(alpha = 0.65f))
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = value,
                                    color = vc.onMedia,
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 36.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = unit,
                                    color = vc.onMedia,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = caption,
                                color = vc.onMedia.copy(alpha = 0.62f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 1.0.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Glass Pill #1: Fuel / Protein &/or Steps Ring Capsule (matches mockup's ring pill!)
            val showStepsInPill = showSteps && (showCalories && showTime)
            if (showFuelPill || showStepsInPill) {
                val pillProgress = when {
                    showFuelPill && data.proteinTargetGrams > 0 ->
                        (data.proteinGrams.toFloat() / data.proteinTargetGrams.toFloat()).coerceIn(0.08f, 1f)
                    showStepsInPill && data.stepGoal > 0 ->
                        (data.todaySteps.toFloat() / data.stepGoal.toFloat()).coerceIn(0.08f, 1f)
                    else -> 0.72f
                }
                val pillText = buildList {
                    if (showFuelPill) {
                        add("${data.proteinGrams}G PROTEIN · ${numberFmt.format(data.foodCaloriesToday)} KCAL")
                    }
                    if (showStepsInPill) {
                        add("${numberFmt.format(data.todaySteps)} ${if (data.todaySteps == 1) "STEP" else "STEPS"}")
                    }
                }.joinToString("  •  ")

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardGlassFill,
                    border = BorderStroke(1.dp, cardGlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val stroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(
                                color = vc.onMedia.copy(alpha = 0.16f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                            drawArc(
                                color = activeAccent,
                                startAngle = -90f,
                                sweepAngle = 360f * pillProgress,
                                useCenter = false,
                                style = stroke
                            )
                        }
                        Text(
                            text = pillText,
                            color = vc.onMedia,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Glass Pill #2: Switchable Visual Imagery Capsule (Heatmap default / Daily Rings / Muscle Map)
            when (visualOption) {
                ShareCardVisualOption.HEATMAP -> {
                    StoryHeatmapCapsule(
                        disciplineDays = data.disciplineDays,
                        streakDays = data.streakDays,
                        showStreak = showStreak,
                        accent = activeAccent,
                        glassFill = cardGlassFill,
                        glassBorder = cardGlassBorder
                    )
                }
                ShareCardVisualOption.DAILY_RINGS -> {
                    StoryDailyRingsCapsule(
                        rings = data.dailyRings ?: ShareDailyRingsSnapshot(
                            trainProgress = if (data.caloriesBurned > 0) 1f else 0f,
                            stepsProgress = (data.todaySteps.toFloat() / data.stepGoal.coerceAtLeast(1)).coerceIn(0f, 1f),
                            fuelProgress = if (data.proteinTargetGrams > 0) {
                                (data.proteinGrams.toFloat() / data.proteinTargetGrams).coerceIn(0f, 1f)
                            } else 0f
                        ),
                        streakDays = data.streakDays,
                        showStreak = showStreak,
                        accent = activeAccent,
                        glassFill = cardGlassFill,
                        glassBorder = cardGlassBorder
                    )
                }
                ShareCardVisualOption.MUSCLE_MAP -> {
                    StoryMuscleHeatmapCapsule(
                        muscleReadiness = data.muscleReadiness,
                        streakDays = data.streakDays,
                        showStreak = showStreak,
                        accent = activeAccent,
                        glassFill = cardGlassFill,
                        glassBorder = cardGlassBorder
                    )
                }
                ShareCardVisualOption.NONE -> {
                    if (showStreak && data.streakDays > 0) {
                        Text(
                            text = if (data.streakDays == 1) "1 DAY STREAK" else "${data.streakDays}-DAY STREAK",
                            color = activeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                    }
                }
            }

            // Editorial Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "TRAIN  ·  FUEL  ·  CHARYA",
                    color = vc.onMedia.copy(alpha = 0.90f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.8.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "ONE SYSTEM. ZERO EXCUSES.",
                    color = vc.onMedia.copy(alpha = 0.52f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Original Veerya Charya app V emblem tinted dynamically using the photo-extracted palette.
 */
@Composable
private fun VeeryaStoryMonogramV(
    accent: Color,
    highlight: Color,
    onMedia: Color,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.veerya_brand_app_icon_transparent),
        contentDescription = "Veerya Charya V Emblem",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithCache {
                val gradient = Brush.linearGradient(
                    colors = listOf(onMedia, highlight, accent)
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(brush = gradient, blendMode = BlendMode.SrcIn)
                }
            }
    )
}

/**
 * Exact 2-row horizontal glowing contribution matrix + streak label matching the mockup.
 */
@Composable
private fun StoryHeatmapCapsule(
    disciplineDays: List<DailyDisciplineDay>,
    streakDays: Int,
    showStreak: Boolean,
    accent: Color,
    glassFill: Color,
    glassBorder: Color
) {
    val totalCells = 36 // 18 columns x 2 rows
    val intensities = remember(disciplineDays, streakDays) {
        if (disciplineDays.isNotEmpty()) {
            val tail = disciplineDays.takeLast(totalCells)
            val pad = List((totalCells - tail.size).coerceAtLeast(0)) { 0f }
            pad + tail.map { it.completionFraction.coerceIn(0f, 1f) }
        } else {
            val activeCount = streakDays.coerceIn(1, totalCells)
            List(totalCells) { idx ->
                if (idx >= totalCells - activeCount) {
                    when ((idx * 7) % 3) {
                        0 -> 1.0f
                        1 -> 0.65f
                        else -> 0.42f
                    }
                } else {
                    0.08f
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = glassFill,
        border = BorderStroke(1.dp, glassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            ) {
                val cols = 18
                val rows = 2
                val gap = 3.5.dp.toPx()
                val cellW = (size.width - gap * (cols - 1)) / cols
                val cellH = (size.height - gap * (rows - 1)) / rows
                val cellSize = minOf(cellW, cellH)
                val totalGridWidth = cols * cellSize + (cols - 1) * gap
                val startX = ((size.width - totalGridWidth) / 2f).coerceAtLeast(0f)
                val radius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())

                for (col in 0 until cols) {
                    for (row in 0 until rows) {
                        val idx = col * rows + row
                        val level = intensities.getOrElse(idx) { 0f }
                        val tileColor = when {
                            level >= 0.85f -> accent
                            level >= 0.45f -> accent.copy(alpha = 0.64f)
                            level > 0.12f -> accent.copy(alpha = 0.34f)
                            else -> accent.copy(alpha = 0.15f)
                        }
                        val x = startX + col * (cellSize + gap)
                        val y = row * (cellSize + gap)
                        drawRoundRect(
                            color = tileColor,
                            topLeft = Offset(x, y),
                            size = Size(cellSize, cellSize),
                            cornerRadius = radius
                        )
                    }
                }
            }

            if (showStreak) {
                val safeStreak = streakDays.coerceAtLeast(1)
                Text(
                    text = if (safeStreak == 1) "1 DAY STREAK" else "$safeStreak-DAY STREAK",
                    color = VeeryaTheme.colors.onMedia.copy(alpha = 0.62f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp
                )
            }
        }
    }
}

/**
 * 4-Pillar Concentric Daily Rings capsule (Charya, Train, Fuel, Steps) selectable inside Share Studio.
 */
@Composable
private fun StoryDailyRingsCapsule(
    rings: ShareDailyRingsSnapshot,
    streakDays: Int,
    showStreak: Boolean,
    accent: Color,
    glassFill: Color,
    glassBorder: Color
) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = glassFill,
        border = BorderStroke(1.dp, glassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Concentric 4-Ring Canvas
            Canvas(modifier = Modifier.size(64.dp)) {
                val strokeW = 4.6.dp.toPx()
                val ringGap = 2.4.dp.toPx()
                val specs = listOf(
                    accent to rings.charyaProgress.coerceIn(0.05f, 1f),
                    vc.orange to rings.trainProgress.coerceIn(0.05f, 1f),
                    vc.green to rings.fuelProgress.coerceIn(0.05f, 1f),
                    vc.cyan to rings.stepsProgress.coerceIn(0.05f, 1f)
                )
                specs.forEachIndexed { idx, (color, prog) ->
                    val inset = idx * (strokeW + ringGap) + strokeW / 2f
                    val d = (size.minDimension - inset * 2f).coerceAtLeast(6f)
                    val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                    val arcSize = Size(d, d)
                    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)
                    drawArc(
                        color = color.copy(alpha = 0.18f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke
                    )
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 360f * prog,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DAILY RINGS · ${rings.averagePercent}%",
                        color = vc.onMedia,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.0.sp
                    )
                    if (showStreak && streakDays > 0) {
                        Text(
                            text = "${streakDays}D",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    RingLegendDot("Charya", accent)
                    RingLegendDot("Train", vc.orange)
                    RingLegendDot("Fuel", vc.green)
                    RingLegendDot("Steps", vc.cyan)
                }
            }
        }
    }
}

@Composable
private fun RingLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = VeeryaTheme.colors.onMedia.copy(alpha = 0.72f),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Compact 3D Front & Back Muscle Readiness Heatmap capsule selectable inside Share Studio.
 */
@Composable
private fun StoryMuscleHeatmapCapsule(
    muscleReadiness: Map<AnatomicalMuscle, MuscleReadinessSnapshot>,
    streakDays: Int,
    showStreak: Boolean,
    accent: Color,
    glassFill: Color,
    glassBorder: Color
) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = glassFill,
        border = BorderStroke(1.dp, glassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(84.dp)
            ) {
                AnatomyFigureCanvas(
                    isBackView = false,
                    muscleReadiness = muscleReadiness,
                    selectedMuscle = AnatomicalMuscle.MID_CHEST,
                    onSelectMuscle = {},
                    interactive = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(84.dp)
            ) {
                AnatomyFigureCanvas(
                    isBackView = true,
                    muscleReadiness = muscleReadiness,
                    selectedMuscle = AnatomicalMuscle.LATS,
                    onSelectMuscle = {},
                    interactive = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "MUSCLE HEATMAP",
                    color = vc.onMedia,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp
                )
                Text(
                    text = "Red: Trained · Green: Ready",
                    color = vc.onMedia.copy(alpha = 0.65f),
                    fontSize = 10.sp
                )
                if (showStreak && streakDays > 0) {
                    Text(
                        text = if (streakDays == 1) "1 DAY STREAK" else "$streakDays-DAY STREAK",
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareCustomizerPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent else VeeryaTheme.colors.onMedia.copy(alpha = 0.10f),
        border = BorderStroke(
            1.dp,
            if (selected) accent else VeeryaTheme.colors.onMedia.copy(alpha = 0.16f)
        ),
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 11.dp)
        ) {
            Text(
                text = label,
                color = if (selected) onAccent else VeeryaTheme.colors.onMedia.copy(alpha = 0.86f),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ShareCustomizerActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = VeeryaTheme.colors.onMedia,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                color = VeeryaTheme.colors.onMedia,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ManualCalorieEditDialog(
    initialCalories: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    var draft by remember(initialCalories) { mutableStateOf(initialCalories.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = vc.surfaceElevated,
        titleContentColor = vc.foreground,
        textContentColor = vc.muted,
        title = {
            Text(
                text = "Edit Calories Burnt",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "AI estimates calories automatically. Enter a custom value if you prefer a manual override.",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { input -> draft = input.filter { it.isDigit() }.take(4) },
                    label = { Text("Calories (kcal)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_calories_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = draft.toIntOrNull()?.coerceIn(10, 5000)
                    if (parsed != null) onConfirm(parsed) else onDismiss()
                },
                modifier = Modifier.testTag("manual_calories_confirm_button")
            ) {
                Text("Save", color = vc.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = vc.foreground)
            }
        }
    )
}
