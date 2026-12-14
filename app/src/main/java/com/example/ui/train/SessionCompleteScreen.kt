package com.example.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AnatomicalMuscle
import com.example.domain.DailyDisciplineDay
import com.example.domain.MuscleReadinessSnapshot
import com.example.domain.ProgressionEngine
import com.example.ui.components.LumaBentoCard
import com.example.ui.theme.VeeryaTheme
import com.example.viewmodel.SessionCompleteReport
import java.util.Locale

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
    onShareStory: () -> Unit = {},
    onDone: () -> Unit
) {
    var showShareCardOverlay by remember { mutableStateOf(false) }
    var showManualCalorieDialog by remember { mutableStateOf(false) }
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
                    text = "${report.durationMinutes} min · ${report.splitType}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = vc.muted
                )
                val (milestonePillLabel, fallbackCongratulatoryLine) = remember(
                    report.prCount,
                    report.prExerciseNames,
                    report.milestoneWeightsKg,
                    report.totalWorkingSets,
                    report.totalVolumeKg
                ) {
                    ProgressionEngine.buildSessionCongratulatorySummary(
                        prCount = report.prCount,
                        prExerciseNames = report.prExerciseNames,
                        milestoneWeightsKg = report.milestoneWeightsKg,
                        totalWorkingSets = report.totalWorkingSets,
                        totalVolumeKg = report.totalVolumeKg
                    )
                }
                val earnedLine = report.congratulatoryLine.ifBlank { fallbackCongratulatoryLine }
                if (milestonePillLabel != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.58f)),
                        modifier = Modifier.testTag("session_complete_milestone_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "Session milestone",
                                tint = vc.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = milestonePillLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = vc.accent,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                if (earnedLine.isNotBlank()) {
                    Text(
                        text = earnedLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (milestonePillLabel != null) vc.foreground.copy(alpha = 0.88f) else vc.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("session_complete_congratulatory_line")
                    )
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

            Spacer(modifier = Modifier.weight(1f))

            // Action CTAs
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showShareCardOverlay = true },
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
                onDismiss = { showShareCardOverlay = false },
                onStatusMessage = onStatusMessage,
                isEstimatingAiCalories = report.aiCalorieLoading,
                onRequestAiCalories = onRetryAiCalories,
                onManualCaloriesOverride = onManualCaloriesOverride
            )
        }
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
