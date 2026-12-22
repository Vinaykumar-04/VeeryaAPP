package com.example.ui.train

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.data.AnatomicalMuscle
import com.example.data.CustomWorkoutSplit
import com.example.domain.DailyDisciplineDay
import com.example.domain.MuscleReadinessSnapshot
import com.example.domain.ProgressionEngine
import com.example.ui.components.LumaBentoCard
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.share.SocialStorySharer
import com.example.ui.theme.VeeryaTheme
import com.example.viewmodel.SessionCompleteReport
import java.util.Locale
import java.util.UUID

/**
 * Post-session completion screen displaying total volume, working sets (3-6/exercise),
 * NEW PR badges (excluding warm-up W sets), AI-first calorie burn estimation with manual
 * override fallback synced to Fuel, and 3-in-1 Unified Heatmap update + Share Story Studio trigger.
 * Strictly bound to VeeryaTheme.colors, MaterialTheme.typography, and LumaBentoCard glass optics.
 */
@Composable
fun SessionCompleteScreen(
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
    muscleReadiness: Map<AnatomicalMuscle, MuscleReadinessSnapshot> = emptyMap(),
    onRetryAiCalories: () -> Unit = {},
    onManualCaloriesOverride: (Int) -> Unit = {},
    onStatusMessage: (String) -> Unit = {},
    initialSleepHours: Double? = null,
    onSaveCheckIn: ((sleepHours: Double, energyLabel: String) -> Unit)? = null,
    onSaveAsRoutine: ((CustomWorkoutSplit) -> Unit)? = null,
    onShareStory: () -> Unit = {},
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalVeeryaHaptics.current
    var showShareCardOverlay by remember { mutableStateOf(false) }
    var shareInitialVisual by remember { mutableStateOf(ShareCardVisualOption.HEATMAP) }
    var shareWithAttachedPhoto by remember { mutableStateOf(false) }
    var showManualCalorieDialog by remember { mutableStateOf(false) }
    var showSaveRoutineDialog by remember { mutableStateOf(false) }
    var routineSaved by remember(report.sessionId) { mutableStateOf(false) }

    var attachedPhotoUri by remember(report.sessionId) { mutableStateOf<Uri?>(null) }
    var attachedPhotoBitmap by remember(report.sessionId) { mutableStateOf<Bitmap?>(null) }

    val summaryPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedPhotoUri = uri
            haptics.select()
        }
    }

    LaunchedEffect(attachedPhotoUri) {
        val uri = attachedPhotoUri
        attachedPhotoBitmap = if (uri == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                SocialStorySharer.decodePickedPhotoBitmap(context, uri)
            }
        }
    }

    var sleepDraftHours by remember(report.sessionId, initialSleepHours) {
        mutableDoubleStateOf(initialSleepHours?.coerceIn(3.0, 12.0) ?: 7.5)
    }
    var energyDraft by remember(report.sessionId) { mutableStateOf("Steady") }
    var checkInSaved by remember(report.sessionId) { mutableStateOf(false) }

    BackHandler {
        if (showShareCardOverlay) {
            showShareCardOverlay = false
        } else {
            onDone()
        }
    }
    val vc = VeeryaTheme.colors
    val volumeDisplay = ProgressionEngine.kgToDisplayWeight(report.totalVolumeKg, weightUnit).toInt()
    val unitUpper = weightUnit.uppercase(Locale.US)
    val shareCardData = remember(
        report,
        weightUnit,
        streakDays,
        todaySteps,
        stepGoal,
        proteinGrams,
        proteinTargetGrams,
        foodCaloriesToday,
        dailyRings,
        disciplineDays,
        muscleReadiness
    ) {
        TrainShareCardData.fromSessionReport(
            report = report,
            weightUnit = weightUnit,
            streakDays = streakDays,
            todaySteps = todaySteps,
            stepGoal = stepGoal,
            proteinGrams = proteinGrams,
            proteinTargetGrams = proteinTargetGrams,
            foodCaloriesToday = foodCaloriesToday,
            dailyRings = dailyRings,
            disciplineDays = disciplineDays,
            muscleReadiness = muscleReadiness
        )
    }

    val calorieCardLabel = when {
        report.aiCalorieLoading -> "AI CALORIES..."
        report.isAiCalorieEstimate -> "AI CALORIES"
        report.isManualCalorieOverride -> "MANUAL CALORIES"
        else -> "MET CALORIES"
    }
    val calorieSubLabel = when {
        report.aiCalorieLoading -> "Estimating burn with Gemini..."
        report.isAiCalorieEstimate -> {
            val intensity = report.aiCalorieIntensity.ifBlank { "AI" }
            "$intensity intensity · Synced to Fuel"
        }
        report.isManualCalorieOverride -> "Custom entry · Synced to Fuel"
        else -> "MET fallback · Tap Edit to adjust"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = CircleShape,
                color = vc.accentSoft,
                border = BorderStroke(1.5.dp, vc.accent),
                modifier = Modifier.size(74.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Session complete trophy",
                        tint = vc.accent,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "SESSION COMPLETE",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.accent,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = report.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = vc.foreground,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${report.durationMinutes} ${if (report.durationMinutes == 1) "min" else "mins"} · ${report.splitType}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = vc.muted
                )
                if (report.prCount > 0 || report.prExerciseNames.isNotEmpty()) {
                    val primaryPrName = report.prExerciseNames.firstOrNull()
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .testTag("session_complete_milestone_pill")
                    ) {
                        Text(
                            text = if (report.prCount == 1) "1 NEW PR" else "${report.prCount} NEW PRs",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.accent,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    if (!primaryPrName.isNullOrBlank()) {
                        Text(
                            text = "New personal record on $primaryPrName. Earned, not wished.",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.foreground.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            // Core Metrics Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompleteStatCard(
                    label = "VOLUME",
                    value = "$volumeDisplay $unitUpper",
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                CompleteStatCard(
                    label = "WORKING SETS",
                    value = "${report.totalWorkingSets}",
                    subLabel = if (report.totalWarmUpSets > 0) "+${report.totalWarmUpSets} warm-up" else null,
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // AI-First Calorie Card with inline loading + manual edit trigger
                LumaBentoCard(
                    cornerRadius = 16.dp,
                    accentHighlight = true,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("session_complete_ai_calorie_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (report.aiCalorieLoading) {
                                    CircularProgressIndicator(
                                        color = vc.accent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(12.dp)
                                    )
                                } else if (report.isAiCalorieEstimate) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "AI estimated",
                                        tint = vc.accent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = calorieCardLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = vc.muted,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vc.surfaceField,
                                border = BorderStroke(1.dp, vc.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { showManualCalorieDialog = true }
                                    .testTag("session_complete_edit_calories_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit calories manually",
                                        tint = vc.foreground,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Edit",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vc.foreground,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${report.estimatedCaloriesBurned} kcal",
                            style = MaterialTheme.typography.headlineSmall,
                            color = vc.accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = calorieSubLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                }

                CompleteStatCard(
                    label = "NEW PRs",
                    value = "${report.prCount}",
                    subLabel = if (report.prCount > 0) "New 1RM milestone" else "Solid stimulus",
                    highlight = report.prCount > 0,
                    modifier = Modifier.weight(1f)
                )
            }

            // AI Calorie Insight / Offline Retry Strip
            if (report.aiCalorieBreakdown.isNotBlank() || report.aiCalorieError != null) {
                LumaBentoCard(
                    cornerRadius = 16.dp,
                    accentHighlight = report.isAiCalorieEstimate,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "AI calorie estimate info",
                            tint = vc.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = report.aiCalorieBreakdown.ifBlank { report.aiCalorieError.orEmpty() },
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.foreground,
                            modifier = Modifier.weight(1f)
                        )
                        if (report.aiCalorieError != null && !report.aiCalorieLoading) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vc.accentSoft,
                                border = BorderStroke(1.dp, vc.accent),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onRetryAiCalories)
                                    .testTag("session_complete_retry_ai_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Retry AI calorie estimate",
                                        tint = vc.accent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Retry AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vc.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // NEW PR Badges list
            if (report.prExerciseNames.isNotEmpty()) {
                LumaBentoCard(
                    cornerRadius = 18.dp,
                    accentHighlight = true,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_complete_pr_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "NEW PR BADGES",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.accent,
                            fontWeight = FontWeight.ExtraBold
                        )
                        report.prExerciseNames.forEach { prName ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = "Personal record achieved",
                                    tint = vc.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = prName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = vc.foreground,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Story Recap Deck -> 9:16 Share Canvas Handoff
            SessionStoryRecapDeck(
                report = report,
                volumeDisplay = volumeDisplay,
                unitUpper = unitUpper,
                streakDays = streakDays,
                disciplineDays = disciplineDays,
                muscleReadiness = muscleReadiness,
                onOpenShareCanvas = { visual ->
                    shareInitialVisual = visual
                    showShareCardOverlay = true
                }
            )

            // Cross-Module Sync Verification (Fuel + 3-in-1 Unified Heatmap)
            LumaBentoCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "3-IN-1 ECOSYSTEM SYNC",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.muted,
                        fontWeight = FontWeight.Bold
                    )
                    val burnSource = when {
                        report.isAiCalorieEstimate -> "AI"
                        report.isManualCalorieOverride -> "manual"
                        else -> "MET"
                    }
                    SyncConfirmationRow(
                        icon = Icons.Rounded.LocalFireDepartment,
                        title = "Fuel Calorie Burn Updated",
                        subtitle = "+${report.estimatedCaloriesBurned} $burnSource kcal added to today's Fuel ledger"
                    )
                    SyncConfirmationRow(
                        icon = Icons.Rounded.GridView,
                        title = "3-in-1 Unified Heatmap Lit Up",
                        subtitle = "Train pillar logged for today's discipline streak"
                    )
                    if (report.workedMuscles.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            report.workedMuscles.forEach { muscle ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = vc.surfaceField.copy(alpha = if (vc.isDark) 0.72f else 0.85f),
                                    border = BorderStroke(1.dp, vc.border)
                                ) {
                                    Text(
                                        text = muscle.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vc.foreground,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Optional Quick Check-In (Sleep & Energy bars) + Photo Attach
            LumaBentoCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_complete_checkin_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "OPTIONAL CHECK-IN",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.muted,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (checkInSaved) {
                            Text(
                                text = "Saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = vc.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Sleep quick bars
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Sleep · ${String.format(Locale.US, "%.1f", sleepDraftHours)}h",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.foreground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(5.5, 6.5, 7.5, 8.5, 9.0).forEach { hrs ->
                                val selected = kotlin.math.abs(sleepDraftHours - hrs) < 0.1
                                Surface(
                                    onClick = {
                                        sleepDraftHours = hrs
                                        checkInSaved = true
                                        haptics.select()
                                        onSaveCheckIn?.invoke(hrs, energyDraft)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) vc.accentSoft else vc.surfaceField,
                                    border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("summary_sleep_${hrs}_chip")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (hrs % 1.0 == 0.0) "${hrs.toInt()}h" else "${hrs}h",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) vc.accent else vc.foreground,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Energy quick bars
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Energy · $energyDraft",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.foreground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Low", "Steady", "High", "Peak").forEach { level ->
                                val selected = energyDraft == level
                                Surface(
                                    onClick = {
                                        energyDraft = level
                                        checkInSaved = true
                                        haptics.select()
                                        onSaveCheckIn?.invoke(sleepDraftHours, level)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) vc.accentSoft else vc.surfaceField,
                                    border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("summary_energy_${level.lowercase(Locale.US)}_chip")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = level,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) vc.accent else vc.foreground,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Photo Attach + Direct Share on Photo Card
            LumaBentoCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_complete_photo_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SESSION PHOTO",
                                style = MaterialTheme.typography.labelMedium,
                                color = vc.muted,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (attachedPhotoBitmap != null) "Ready for direct 9:16 photo share" else "Attach a gym photo to overlay your stats",
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                        }
                        if (attachedPhotoUri != null) {
                            Surface(
                                onClick = {
                                    attachedPhotoUri = null
                                    attachedPhotoBitmap = null
                                    haptics.tap()
                                },
                                shape = CircleShape,
                                color = vc.surfaceField,
                                border = BorderStroke(1.dp, vc.border),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("session_complete_remove_photo_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove attached photo",
                                        tint = vc.foreground,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    val previewBmp = attachedPhotoBitmap
                    if (previewBmp != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
                        ) {
                            Image(
                                bitmap = previewBmp.asImageBitmap(),
                                contentDescription = "Attached workout photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                summaryPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("session_complete_attach_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Attach workout photo",
                                tint = vc.foreground,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (attachedPhotoUri != null) "Change" else "Attach Photo",
                                style = MaterialTheme.typography.labelLarge,
                                color = vc.foreground,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (attachedPhotoUri != null) {
                            Button(
                                onClick = {
                                    shareWithAttachedPhoto = true
                                    shareInitialVisual = ShareCardVisualOption.NONE
                                    showShareCardOverlay = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = vc.accent,
                                    contentColor = vc.onAccent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("session_complete_share_on_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share stats on attached photo",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Share on Photo",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Action CTAs
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onSaveAsRoutine != null && report.savedRoutineExercises.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { if (!routineSaved) showSaveRoutineDialog = true },
                        enabled = !routineSaved,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (routineSaved) vc.border else vc.accent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("session_complete_save_routine_button")
                    ) {
                        Icon(
                            imageVector = if (routineSaved) Icons.Rounded.CheckCircle else Icons.Rounded.BookmarkAdd,
                            contentDescription = "Save workout as a routine",
                            tint = if (routineSaved) vc.muted else vc.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (routineSaved) "Saved as Routine" else "Save as a Routine",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (routineSaved) vc.muted else vc.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        shareWithAttachedPhoto = attachedPhotoUri != null
                        showShareCardOverlay = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, vc.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("session_complete_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share to Instagram or download workout card",
                        tint = vc.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = vc.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Share to Story / Save Card",
                        style = MaterialTheme.typography.titleSmall,
                        color = vc.accent,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onDone,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = vc.accent,
                        contentColor = vc.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("session_complete_done_button")
                ) {
                    Text(
                        text = "Back to Train",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showShareCardOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            TrainShareCardOverlay(
                data = shareCardData,
                initialVisualOption = shareInitialVisual,
                initialPhotoUri = if (shareWithAttachedPhoto) attachedPhotoUri else null,
                onDismiss = { showShareCardOverlay = false },
                onStatusMessage = onStatusMessage,
                isEstimatingAiCalories = report.aiCalorieLoading,
                onRequestAiCalories = onRetryAiCalories,
                onManualCaloriesOverride = onManualCaloriesOverride
            )
        }
    }

    if (showSaveRoutineDialog && onSaveAsRoutine != null) {
        var routineName by remember(report.sessionId) { mutableStateOf(report.title) }
        AlertDialog(
            onDismissRequest = { showSaveRoutineDialog = false },
            containerColor = vc.surfaceElevated,
            titleContentColor = vc.foreground,
            textContentColor = vc.muted,
            title = {
                Text(
                    text = "Save as Routine",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Saves ${report.savedRoutineExercises.size} exercises into your custom splits for quick repeat sessions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                    OutlinedTextField(
                        value = routineName,
                        onValueChange = { routineName = it.take(48) },
                        label = { Text("Routine name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("session_complete_routine_name_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = routineName.trim().ifBlank { report.title }
                        val split = CustomWorkoutSplit(
                            id = UUID.randomUUID().toString(),
                            name = clean,
                            focusLabel = report.splitType.ifBlank { "Custom" },
                            exercises = report.savedRoutineExercises
                        )
                        onSaveAsRoutine(split)
                        routineSaved = true
                        haptics.success()
                        onStatusMessage("Saved \"$clean\" as a routine")
                        showSaveRoutineDialog = false
                    },
                    modifier = Modifier.testTag("session_complete_save_routine_confirm")
                ) {
                    Text("Save", color = vc.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveRoutineDialog = false }) {
                    Text("Cancel", color = vc.foreground)
                }
            }
        )
    }

    if (showManualCalorieDialog) {
        var manualDraft by remember(report.estimatedCaloriesBurned) {
            mutableStateOf(report.estimatedCaloriesBurned.toString())
        }
        AlertDialog(
            onDismissRequest = { showManualCalorieDialog = false },
            containerColor = vc.surfaceElevated,
            titleContentColor = vc.foreground,
            textContentColor = vc.muted,
            title = {
                Text(
                    text = "Manual Calorie Override",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "AI estimates your burn automatically. Enter a manual value if you want to override it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                    OutlinedTextField(
                        value = manualDraft,
                        onValueChange = { input -> manualDraft = input.filter { it.isDigit() }.take(4) },
                        label = { Text("Calories burned (kcal)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("session_complete_manual_kcal_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = manualDraft.toIntOrNull()?.coerceIn(10, 5000)
                        if (parsed != null) {
                            onManualCaloriesOverride(parsed)
                            onStatusMessage("Updated session burn to $parsed kcal")
                        }
                        showManualCalorieDialog = false
                    },
                    modifier = Modifier.testTag("session_complete_manual_kcal_save")
                ) {
                    Text("Save", color = vc.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualCalorieDialog = false }) {
                    Text("Cancel", color = vc.foreground)
                }
            }
        )
    }
}

@Composable
private fun CompleteStatCard(
    label: String,
    value: String,
    subLabel: String? = null,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    LumaBentoCard(
        cornerRadius = 16.dp,
        accentHighlight = highlight,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = if (highlight) vc.accent else vc.foreground,
                fontWeight = FontWeight.Bold
            )
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
            }
        }
    }
}

@Composable
private fun SyncConfirmationRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val vc = VeeryaTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = vc.accent,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = vc.foreground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = vc.muted
            )
        }
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Synced",
            tint = vc.accent,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SessionStoryRecapDeck(
    report: SessionCompleteReport,
    volumeDisplay: Int,
    unitUpper: String,
    streakDays: Int,
    disciplineDays: List<DailyDisciplineDay>,
    muscleReadiness: Map<AnatomicalMuscle, MuscleReadinessSnapshot>,
    onOpenShareCanvas: (ShareCardVisualOption) -> Unit
) {
    val vc = VeeryaTheme.colors
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val titles = listOf("CONSISTENCY", "VOLUME & LOAD", "MUSCLE MAP")
    val visualPresets = listOf(
        ShareCardVisualOption.HEATMAP,
        ShareCardVisualOption.DAILY_RINGS,
        ShareCardVisualOption.MUSCLE_MAP
    )

    LumaBentoCard(
        cornerRadius = 18.dp,
        accentHighlight = true,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("session_recap_deck_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "RECAP · ${titles[pagerState.currentPage]}",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.accent,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${pagerState.currentPage + 1}/3",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Segmented deck progress pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(3) { idx ->
                    val filled = idx <= pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(if (filled) vc.accent else vc.border)
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 128.dp)
            ) { page ->
                when (page) {
                    0 -> {
                        val recentDays = remember(disciplineDays, streakDays) {
                            if (disciplineDays.isNotEmpty()) {
                                disciplineDays.takeLast(14).map { it.completionFraction.coerceIn(0f, 1f) }
                            } else {
                                val active = streakDays.coerceIn(1, 14)
                                List(14) { i -> if (i >= 14 - active) 0.9f else 0.1f }
                            }
                        }
                        val safeStreak = streakDays.coerceAtLeast(1)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (safeStreak == 1) "1 day streak locked in." else "$safeStreak days streak locked in.",
                                style = MaterialTheme.typography.titleMedium,
                                color = vc.foreground,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                recentDays.forEach { lvl ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(22.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                when {
                                                    lvl >= 0.8f -> vc.accent
                                                    lvl >= 0.4f -> vc.accent.copy(alpha = 0.55f)
                                                    lvl > 0.12f -> vc.accent.copy(alpha = 0.28f)
                                                    else -> vc.surfaceField
                                                }
                                            )
                                    )
                                }
                            }
                            Text(
                                text = "Last ${recentDays.size} days of Charya, Train, Fuel & Steps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "$volumeDisplay $unitUpper moved",
                                style = MaterialTheme.typography.headlineSmall,
                                color = vc.foreground,
                                fontWeight = FontWeight.ExtraBold
                            )
                            val workingText = "${report.totalWorkingSets} ${if (report.totalWorkingSets == 1) "working set" else "working sets"}"
                            val minText = "${report.durationMinutes} ${if (report.durationMinutes == 1) "min" else "mins"}"
                            val prText = if (report.prCount > 0) {
                                " · ${report.prCount} ${if (report.prCount == 1) "PR" else "PRs"}"
                            } else {
                                ""
                            }
                            Text(
                                text = "$workingText · $minText$prText",
                                style = MaterialTheme.typography.bodyMedium,
                                color = vc.accent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${report.estimatedCaloriesBurned} kcal estimated and synced into today's Fuel ledger.",
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                        }
                    }

                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(104.dp)
                            ) {
                                AnatomyFigureCanvas(
                                    isBackView = false,
                                    muscleReadiness = muscleReadiness,
                                    selectedMuscle = report.workedMuscles.firstOrNull() ?: AnatomicalMuscle.MID_CHEST,
                                    onSelectMuscle = {},
                                    interactive = false,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(104.dp)
                            ) {
                                AnatomyFigureCanvas(
                                    isBackView = true,
                                    muscleReadiness = muscleReadiness,
                                    selectedMuscle = report.workedMuscles.lastOrNull() ?: AnatomicalMuscle.LATS,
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
                                    text = if (report.workedMuscles.isEmpty()) "Full body stimulus" else "${report.workedMuscles.size} ${if (report.workedMuscles.size == 1) "muscle" else "muscles"} worked",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = vc.foreground,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = report.workedMuscles.take(4).joinToString(" · ") { it.label }.ifBlank { "Updated on your readiness map" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.muted
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    enabled = pagerState.currentPage > 0,
                    shape = CircleShape,
                    color = vc.surfaceField,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("session_recap_prev_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous recap slide",
                            tint = if (pagerState.currentPage > 0) vc.foreground else vc.muted
                        )
                    }
                }

                Button(
                    onClick = { onOpenShareCanvas(visualPresets[pagerState.currentPage]) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = vc.accentSoft,
                        contentColor = vc.accent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("session_recap_share_slide_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open 9:16 Share",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    onClick = {
                        if (pagerState.currentPage < 2) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    enabled = pagerState.currentPage < 2,
                    shape = CircleShape,
                    color = vc.surfaceField,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("session_recap_next_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next recap slide",
                            tint = if (pagerState.currentPage < 2) vc.foreground else vc.muted
                        )
                    }
                }
            }
        }
    }
}

