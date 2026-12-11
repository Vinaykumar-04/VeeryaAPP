package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExerciseAnimationSpecs
import com.example.data.ExerciseRecordInfo
import com.example.data.ExerciseVariation
import com.example.data.TrainingDiscipline
import com.example.data.TrainingIntelligence
import com.example.data.WorkoutConstraints
import com.example.data.WorkoutExerciseGuide
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

data class ActiveTrySession(
    val guide: WorkoutExerciseGuide,
    val initialVariation: ExerciseVariation,
    val customTitle: String? = null,
    val initialSets: Int = guide.defaultSets,
    val initialReps: Int = guide.defaultReps,
    val initialWeightKg: Double = guide.defaultWeightKg,
    val initialRestSeconds: Int = guide.restSeconds,
    val discipline: String = TrainingDiscipline.HYPERTROPHY,
    val initialHoldSeconds: Int = initialVariation.defaultHoldSeconds
)

@Composable
fun TryAndLogExerciseSheet(
    session: ActiveTrySession,
    recordIndex: Map<String, ExerciseRecordInfo>,
    weightUnit: String,
    onDismiss: () -> Unit,
    onFinishAndLog: (title: String, sets: Int, reps: Int, weightKg: Double, discipline: String, holdSeconds: Int, completedAllSets: Boolean) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val isLbs = weightUnit == "lbs"

    var selectedVariation by remember(session) { mutableStateOf(session.initialVariation) }
    val activeTitle = session.customTitle ?: selectedVariation.fullName
    val priorRecord = remember(activeTitle, recordIndex) {
        recordIndex[TrainingIntelligence.normalizeExerciseKey(activeTitle)]
    }

    // Auto-fill from previous history when available
    val autoSets = priorRecord?.lastSets ?: session.initialSets
    val autoReps = priorRecord?.lastReps ?: session.initialReps
    val autoWeightKg = if (priorRecord != null && priorRecord.lastWeightKg > 0.0) {
        priorRecord.lastWeightKg
    } else {
        session.initialWeightKg
    }
    val autoHoldSec = when {
        priorRecord != null && priorRecord.lastHoldSeconds > 0 -> priorRecord.lastHoldSeconds
        selectedVariation.defaultHoldSeconds > 0 -> selectedVariation.defaultHoldSeconds
        else -> session.initialHoldSeconds
    }

    var isPlaying by remember { mutableStateOf(true) }
    var setsCount by remember(activeTitle) {
        mutableIntStateOf(
            autoSets.coerceIn(
                WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                WorkoutConstraints.MAX_SETS_PER_EXERCISE
            )
        )
    }
    var repsText by remember(activeTitle) { mutableStateOf(autoReps.toString()) }
    var holdSecondsText by remember(activeTitle) { mutableStateOf(autoHoldSec.toString()) }
    var weightText by remember(activeTitle, weightUnit) {
        val display = if (isLbs) kotlin.math.round(autoWeightKg * 2.20462 * 10.0) / 10.0 else autoWeightKg
        mutableStateOf(if (display == 0.0) "0" else if (display % 1.0 == 0.0) display.toInt().toString() else display.toString())
    }
    var completedSetIndices by remember(session) { mutableStateOf(emptySet<Int>()) }

    val isHoldExercise = autoHoldSec > 0 || (session.discipline == TrainingDiscipline.CALISTHENICS && (holdSecondsText.toIntOrNull() ?: 0) > 0)
    val totalRest = session.initialRestSeconds.coerceIn(15, 240)
    var restRemaining by remember { mutableIntStateOf(0) }

    LaunchedEffect(restRemaining) {
        if (restRemaining > 0) {
            delay(1000L)
            val next = restRemaining - 1
            restRemaining = next
            if (next == 0) {
                haptics.restComplete()
            } else if (next <= 3) {
                haptics.countdownTick()
            }
        }
    }

    val currentReps = repsText.toIntOrNull()?.coerceAtLeast(1) ?: session.initialReps
    val currentHold = holdSecondsText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val rawWeight = weightText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val currentWeightKg = if (isLbs) kotlin.math.round((rawWeight / 2.20462) * 10.0) / 10.0 else rawWeight

    val liveE1rm = remember(currentWeightKg, currentReps, isLbs) {
        val kg1rm = TrainingIntelligence.epleyOneRepMax(currentWeightKg, currentReps)
        if (isLbs) (kg1rm * 2.20462).roundToInt() else kg1rm.roundToInt()
    }
    val willBeatPr = remember(activeTitle, currentWeightKg, currentReps, currentHold, recordIndex) {
        TrainingIntelligence.isNewPr(activeTitle, currentWeightKg, currentReps, currentHold, recordIndex)
    }

    val activePrimary = selectedVariation.primaryOverride ?: session.guide.primaryMuscles
    val activeSecondary = selectedVariation.secondaryOverride ?: session.guide.secondaryMuscles

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = activeTitle,
        subtitle = "${session.discipline} · ${activePrimary.joinToString(" & ") { it.label }}"
    ) {
        // PREVIOUS WEIGHT & PR AUTO-FILL BANNER
        if (priorRecord != null || willBeatPr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (willBeatPr) vc.amber.copy(alpha = 0.16f) else vc.surfaceField)
                    .border(
                        BorderStroke(1.dp, if (willBeatPr) vc.amber else vc.border),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = vc.amber,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        if (priorRecord != null) {
                            val prSummary = when {
                                priorRecord.bestHoldSeconds > 0 ->
                                    "Auto-filled last ${priorRecord.lastHoldSeconds}s · PR ${priorRecord.bestHoldSeconds}s"
                                priorRecord.bestWeightKg > 0.0 -> {
                                    val wVal = if (isLbs) (priorRecord.lastWeightKg * 2.20462).roundToInt() else priorRecord.lastWeightKg.roundToInt()
                                    val prVal = if (isLbs) (priorRecord.bestWeightKg * 2.20462).roundToInt() else priorRecord.bestWeightKg.roundToInt()
                                    "Auto-filled $wVal $weightUnit × ${priorRecord.lastReps} · PR $prVal $weightUnit"
                                }
                                else ->
                                    "Auto-filled ${priorRecord.lastReps} reps · PR ${priorRecord.bestBodyweightReps} reps"
                            }
                            Text(
                                text = prSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = vc.foreground,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (priorRecord.overloadNudge != null) {
                                Text(
                                    text = "Overload ready: ${priorRecord.overloadNudge}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = vc.green
                                )
                            }
                        }
                    }
                }
                if (willBeatPr) {
                    PillBadge(text = "NEW PR!", accentColor = vc.amber)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Live Motion Demo + Muscle Silhouette side-by-side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1.6f)
                    .height(150.dp)
            ) {
                val resolvedSpec = remember(session.guide, selectedVariation) {
                    ExerciseAnimationSpecs.specFor(session.guide, selectedVariation)
                }
                ExerciseMotionCanvas(
                    spec = resolvedSpec,
                    isPlaying = isPlaying,
                    showPhaseBadge = true,
                    showEquipmentBadge = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
                IconButton(
                    onClick = {
                        haptics.tap()
                        isPlaying = !isPlaying
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(vc.background.copy(alpha = 0.78f))
                        .border(BorderStroke(1.dp, vc.border), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause animation" else "Play animation",
                        tint = vc.foreground,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            MuscleSilhouetteDiagram(
                primaryMuscles = activePrimary,
                secondaryMuscles = activeSecondary,
                showViewLabel = true,
                modifier = Modifier
                    .weight(0.9f)
                    .height(150.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = selectedVariation.cue,
            style = MaterialTheme.typography.bodySmall,
            color = vc.muted
        )

        if (session.customTitle == null && session.guide.variations.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                session.guide.variations.forEach { variant ->
                    val chosen = variant.id == selectedVariation.id
                    Surface(
                        onClick = {
                            haptics.select()
                            selectedVariation = variant
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (chosen) vc.accentSoft else vc.surfaceElevated,
                        border = BorderStroke(1.dp, if (chosen) vc.accent else vc.border)
                    ) {
                        Text(
                            text = variant.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (chosen) readableAccentText(vc.accent, vc.isDark) else vc.muted,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Compact Rest Countdown Pill
        if (restRemaining > 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(vc.accentSoft)
                    .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressRing(
                            progressFraction = restRemaining.toFloat() / totalRest.coerceAtLeast(1).toFloat(),
                            ringColor = vc.accent,
                            size = 40.dp,
                            strokeWidth = 4.dp
                        ) {
                            Text(
                                text = "${restRemaining}s",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = vc.foreground
                            )
                        }
                        Column {
                            Text(
                                text = "Rest Timer",
                                style = MaterialTheme.typography.titleSmall,
                                color = vc.foreground,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Chime & pulse when ready",
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = {
                                haptics.tap()
                                restRemaining += 15
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = vc.surfaceElevated
                        ) {
                            Text(
                                text = "+15s",
                                style = MaterialTheme.typography.labelSmall,
                                color = vc.foreground,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            onClick = {
                                haptics.tap()
                                restRemaining = 0
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = vc.surfaceElevated
                        ) {
                            Text(
                                text = "Skip",
                                style = MaterialTheme.typography.labelSmall,
                                color = readableAccentText(vc.accent, vc.isDark),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Set Tracker Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TAP SETS (${completedSetIndices.size}/$setsCount)",
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (liveE1rm > 0) {
                    Text(
                        text = "e1RM: $liveE1rm $weightUnit",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.amber
                    )
                }
                if (restRemaining == 0) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.tap()
                                restRemaining = totalRest
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = "Start rest timer",
                            tint = vc.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${totalRest}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = readableAccentText(vc.accent, vc.isDark)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (idx in 0 until setsCount) {
                val done = idx in completedSetIndices
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (done) vc.accent else vc.surfaceElevated)
                        .border(
                            BorderStroke(1.dp, if (done) vc.accent else vc.border),
                            RoundedCornerShape(14.dp)
                        )
                        .testTag("try_set_pill_$idx")
                        .clickable {
                            if (done) {
                                haptics.tap()
                                completedSetIndices = completedSetIndices - idx
                            } else {
                                haptics.select()
                                completedSetIndices = completedSetIndices + idx
                                if (completedSetIndices.size < setsCount) {
                                    restRemaining = totalRest
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (done) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Set ${idx + 1} done",
                            tint = vc.onAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = "S${idx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.foreground,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Hard-capped 1..5 Set Stepper with MAX 5 SETS badge
        SetCountStepperRow(
            setsCount = setsCount,
            minSets = WorkoutConstraints.MIN_SETS_PER_EXERCISE,
            maxSets = WorkoutConstraints.MAX_SETS_PER_EXERCISE,
            onSetsChange = { updated ->
                val clamped = updated.coerceIn(
                    WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                    WorkoutConstraints.MAX_SETS_PER_EXERCISE
                )
                setsCount = clamped
                completedSetIndices = completedSetIndices.filter { it < clamped }.toSet()
            },
            testTagPrefix = "try_sets_stepper"
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Editable Reps (or Hold sec) / Weight Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isHoldExercise) {
                StyledTextField(
                    value = holdSecondsText,
                    onValueChange = { holdSecondsText = sanitizeIntInput(it, maxDigits = 4) },
                    label = "Hold (s)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            } else {
                StyledTextField(
                    value = repsText,
                    onValueChange = { repsText = sanitizeIntInput(it, maxDigits = 3) },
                    label = "Reps",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            StyledTextField(
                value = weightText,
                onValueChange = { weightText = sanitizeDecimalInput(it, maxWholeDigits = 4, maxFractionDigits = 1) },
                label = "Weight ($weightUnit)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1.15f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        val debouncedFinishAndLog = rememberDebouncedAction(350L) {
            val finalSets = (completedSetIndices.size.takeIf { it > 0 } ?: setsCount).coerceIn(
                WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                WorkoutConstraints.MAX_SETS_PER_EXERCISE
            )
            val completedAll = completedSetIndices.size >= setsCount
            onFinishAndLog(
                activeTitle,
                finalSets,
                currentReps,
                currentWeightKg,
                session.discipline,
                currentHold,
                completedAll
            )
        }

        PrimaryAccentButton(
            text = when {
                willBeatPr -> "Finish & Lock New PR"
                completedSetIndices.size == setsCount -> "Finish & Log All $setsCount Sets"
                else -> "Finish & Log Workout"
            },
            icon = if (willBeatPr) Icons.Filled.EmojiEvents else Icons.Filled.Check,
            onClick = debouncedFinishAndLog,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("try_finish_log_button")
        )
    }
}
