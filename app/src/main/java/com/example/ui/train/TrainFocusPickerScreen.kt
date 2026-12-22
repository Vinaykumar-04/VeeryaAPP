package com.example.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnatomicalMuscle
import com.example.data.TrainMuscleFilter
import com.example.data.core.CustomWorkoutPlanEntity
import com.example.data.core.ExerciseEntity
import com.example.domain.CustomPlanCodec
import com.example.domain.CustomPlanExerciseSpec
import com.example.domain.MuscleRecoverySnapshot
import com.example.domain.RecoveryBand
import com.example.domain.RecoveryCalculator
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme

/**
 * Guided "STEP 1 OF 2 — CHOOSE YOUR FOCUS" anatomy focus picker launched from Train Home.
 * Supports bilateral front/back muscle selection, recovery band readout, missed-workout rollover
 * cue, manual split chips, full custom workout plan builder with direct launch, and Warm-up / Cardio.
 */
@Composable
fun TrainFocusPickerScreen(
    muscleReadiness: Map<AnatomicalMuscle, Float>,
    rolloverLabel: String? = null,
    customPlans: List<CustomWorkoutPlanEntity> = emptyList(),
    allExercises: List<ExerciseEntity> = emptyList(),
    onContinueWithFocus: (splitName: String, selectedMuscle: AnatomicalMuscle) -> Unit,
    onStartWarmUp: () -> Unit,
    onStartCardio: () -> Unit,
    onSaveCustomPlan: (CustomWorkoutPlanEntity) -> Unit,
    onStartCustomPlan: (planName: String, splitType: String, specs: List<CustomPlanExerciseSpec>) -> Unit = { _, _, _ -> },
    onDeleteCustomPlan: (String) -> Unit = {},
    onClose: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var selectedMuscle by remember { mutableStateOf<AnatomicalMuscle?>(null) }
    var activeFilter by remember { mutableStateOf(TrainMuscleFilter.ALL) }
    var selectedSplit by remember { mutableStateOf("Push") }
    var showPlanBuilder by remember { mutableStateOf(false) }

    val activeSnapshot: MuscleRecoverySnapshot? = remember(selectedMuscle, muscleReadiness) {
        selectedMuscle?.let { m ->
            val pct = ((muscleReadiness[m] ?: 1f) * 100f).toInt().coerceIn(0, 100)
            MuscleRecoverySnapshot(
                muscle = m,
                recoveryPercent = pct,
                band = RecoveryCalculator.bandFor(pct),
                hoursSinceLastTrained = null,
                requiredRecoveryHours = RecoveryCalculator.baseRecoveryHours(m)
            )
        }
    }

    if (showPlanBuilder) {
        CustomWorkoutPlanBuilderOverlay(
            allExercises = allExercises,
            initialSplitType = selectedSplit,
            initialFocusMuscle = selectedMuscle?.name.orEmpty(),
            onSavePlan = { plan, launchNow, specs ->
                onSaveCustomPlan(plan)
                selectedSplit = plan.name
                showPlanBuilder = false
                if (launchNow && specs.isNotEmpty()) {
                    onStartCustomPlan(plan.name, plan.splitType, specs)
                }
            },
            onDismiss = { showPlanBuilder = false }
        )
        return
    }

    BackHandler {
        haptics.tap()
        onClose()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Top bar: close (x) + centered "Train"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        onClose()
                    },
                    modifier = Modifier.testTag("focus_picker_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close focus picker", tint = vc.foreground)
                }
                Text(
                    text = "Train",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "STEP 1 OF 2",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.accent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "CHOOSE YOUR FOCUS",
                        style = MaterialTheme.typography.headlineSmall,
                        color = vc.foreground,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                if (!rolloverLabel.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(vc.amber.copy(alpha = 0.14f))
                            .border(BorderStroke(1.dp, vc.amber.copy(alpha = 0.45f)), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Picked up from yesterday · $rolloverLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.amber,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Manual split switcher chips + full custom plan builder trigger
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val splitOptions = listOf("Push", "Pull", "Legs")
                    splitOptions.forEach { split ->
                        val selected = selectedSplit == split
                        Surface(
                            onClick = {
                                haptics.select()
                                selectedSplit = split
                                selectedMuscle = when (split) {
                                    "Push" -> AnatomicalMuscle.MID_CHEST
                                    "Pull" -> AnatomicalMuscle.LATS
                                    else -> AnatomicalMuscle.QUADS
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) vc.accentSoft else vc.surfaceElevated,
                            border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("focus_split_${split.lowercase().replace(" ", "_")}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = split,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) vc.accent else vc.foreground,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.tap()
                            showPlanBuilder = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("focus_custom_plan_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Build custom plan", tint = vc.accent, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Build Custom Plan",
                                style = MaterialTheme.typography.labelMedium,
                                color = vc.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Saved custom workout plans with direct 1-tap launch
                if (customPlans.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "MY CUSTOM PLANS",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        customPlans.forEach { plan ->
                            val specs = remember(plan.exerciseIdsCsv, allExercises) {
                                CustomPlanCodec.decode(plan.exerciseIdsCsv, allExercises)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(vc.surfaceElevated)
                                    .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = plan.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = vc.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (specs.isNotEmpty()) {
                                            "${specs.size} exercises · ${specs.sumOf { it.sets }} sets"
                                        } else {
                                            plan.notes.ifBlank { plan.splitType }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vc.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (specs.isNotEmpty()) {
                                    Surface(
                                        onClick = {
                                            haptics.success()
                                            onStartCustomPlan(plan.name, plan.splitType, specs)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = vc.accent,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .testTag("custom_plan_start_${plan.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Start ${plan.name}", tint = vc.onAccent, modifier = Modifier.size(16.dp))
                                            Text("Start", style = MaterialTheme.typography.labelMedium, color = vc.onAccent, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptics.warning()
                                        onDeleteCustomPlan(plan.id)
                                    },
                                    modifier = Modifier.testTag("custom_plan_delete_${plan.id}")
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${plan.name}", tint = vc.muted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // Interactive front/back anatomy dark card
                var anatomySide by remember { mutableStateOf(AnatomySide.FRONT) }
                val fatigueMap = remember(muscleReadiness) {
                    muscleReadiness.mapValues { (_, ready) -> (1f - ready).coerceIn(0f, 1f) }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(vc.surfaceElevated)
                        .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(24.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AnatomySide.entries.forEach { s ->
                            val selected = anatomySide == s
                            Surface(
                                onClick = {
                                    haptics.select()
                                    anatomySide = s
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) vc.accentSoft else vc.background,
                                border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("focus_anatomy_side_${s.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = s.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) vc.accent else vc.muted
                                    )
                                }
                            }
                        }
                    }

                    HumanAnatomyCanvas(
                        side = anatomySide,
                        highlightedMuscles = setOfNotNull(selectedMuscle),
                        fatigueMap = fatigueMap,
                        onTapMuscle = { muscle ->
                            haptics.select()
                            selectedMuscle = muscle
                            activeFilter = muscle.filterGroup
                        }
                    )
                }

                if (activeSnapshot != null) {
                    val bandColor = when (activeSnapshot.band) {
                        RecoveryBand.READY -> vc.green
                        RecoveryBand.RECOVERING -> vc.amber
                        RecoveryBand.FATIGUED -> vc.red
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(bandColor.copy(alpha = 0.12f))
                            .border(BorderStroke(1.dp, bandColor.copy(alpha = 0.4f)), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeSnapshot.muscle.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = vc.foreground
                        )
                        Text(
                            text = "${activeSnapshot.recoveryPercent}% · ${activeSnapshot.band.label}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = bandColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Continue pill (disabled until a muscle focus is selected)
            Button(
                onClick = {
                    val m = selectedMuscle ?: return@Button
                    haptics.success()
                    onContinueWithFocus(selectedSplit, m)
                },
                enabled = selectedMuscle != null,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = vc.accent,
                    contentColor = vc.onAccent,
                    disabledContainerColor = vc.surfaceElevated,
                    disabledContentColor = vc.muted
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("focus_picker_continue_button")
            ) {
                Text(
                    text = if (selectedMuscle != null) "Continue · ${selectedMuscle!!.label}" else "Continue",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "OR START WITH",
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        onStartWarmUp()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("focus_start_warmup_button")
                ) {
                    Icon(Icons.Filled.SelfImprovement, contentDescription = null, tint = vc.foreground, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Warm-up", color = vc.foreground, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        onStartCardio()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("focus_start_cardio_button")
                ) {
                    Icon(Icons.Filled.DirectionsRun, contentDescription = null, tint = vc.accent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Cardio", color = vc.foreground, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
