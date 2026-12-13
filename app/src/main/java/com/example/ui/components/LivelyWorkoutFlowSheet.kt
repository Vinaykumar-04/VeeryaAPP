package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExerciseAnimationSpecs
import com.example.data.ExerciseRecordInfo
import com.example.data.TrainingDiscipline
import com.example.data.TrainingIntelligence
import com.example.data.WorkoutCatalog
import com.example.data.WorkoutConstraints
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import com.example.viewmodel.ActiveGuidedWorkoutState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Persistent compact live workout banner shown when a guided workout is minimized,
 * keeping elapsed time and rest countdown ticking smoothly across tabs & app switches.
 */
@Composable
fun ActiveWorkoutMinimizedBar(
    session: ActiveGuidedWorkoutState,
    onResume: () -> Unit,
    onFinishEarly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(session.startedAtEpochMs, session.restEndEpochMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
    }

    val elapsedSec = ((nowMs - session.startedAtEpochMs).coerceAtLeast(0L) / 1000L).toInt()
    val restLeft = session.remainingRestSeconds(nowMs)
    val pulseTransition = rememberInfiniteTransition(label = "live_workout_dot")
    val dotScale by pulseTransition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "live_workout_dot_scale"
    )

    LumaBentoCard(
        accentHighlight = true,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = {
            haptics.select()
            onResume()
        },
        modifier = modifier.testTag("active_workout_minimized_bar")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(vc.accentSoft)
                    .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.6f)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .graphicsLayer {
                            scaleX = dotScale
                            scaleY = dotScale
                        }
                        .clip(CircleShape)
                        .background(vc.accent)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (restLeft > 0) "Resting · ${formatClock(restLeft)} left" else "${session.dayTitle} · Live",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val currentExName = session.currentExercise?.name ?: "Workout"
                Text(
                    text = "$currentExName · ${session.totalSetsCompleted}/${session.totalSetsPlanned} sets · ${formatClock(elapsedSec)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                onClick = {
                    haptics.select()
                    onResume()
                },
                shape = RoundedCornerShape(999.dp),
                color = vc.accent,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("active_workout_resume_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Resume workout",
                        tint = vc.onAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Resume",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = vc.onAccent
                    )
                }
            }
        }
    }
}

/**
 * Lively ViewModel-backed continuous workout flow sheet.
 * Completing a set triggers haptic/animated feedback, auto-starts a wall-clock rest timer
 * (surviving background app switches), and automatically advances to the next set or exercise.
 */
@Composable
fun LivelyGuidedWorkoutSheet(
    session: ActiveGuidedWorkoutState,
    recordIndex: Map<String, ExerciseRecordInfo>,
    weightUnit: String,
    onCompleteSet: (reps: Int, weightKg: Double, holdSeconds: Int) -> Unit,
    onRestFinished: () -> Unit,
    onSkipRest: () -> Unit,
    onExtendRest: (Int) -> Unit,
    onJumpToExercise: (Int) -> Unit,
    onMinimize: () -> Unit,
    onFinishEarly: () -> Unit,
    onCancelSession: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val isLbs = weightUnit == "lbs"

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastChimeSec by remember(session.restEndEpochMs) { mutableLongStateOf(-1L) }

    // Wall-clock tick loop: stays 100% accurate even when returning from another app in the background
    LaunchedEffect(session.startedAtEpochMs, session.restEndEpochMs) {
        while (true) {
            val currentNow = System.currentTimeMillis()
            nowMs = currentNow
            if (session.restEndEpochMs > 0L) {
                val remaining = session.remainingRestSeconds(currentNow)
                if (remaining <= 0) {
                    haptics.restComplete()
                    onRestFinished()
                    break
                } else if (remaining in 1..3 && lastChimeSec != remaining.toLong()) {
                    lastChimeSec = remaining.toLong()
                    haptics.countdownTick()
                }
            }
            delay(250L)
        }
    }

    val elapsedSec = ((nowMs - session.startedAtEpochMs).coerceAtLeast(0L) / 1000L).toInt()
    val restRemaining = session.remainingRestSeconds(nowMs)
    val isResting = session.restEndEpochMs > 0L && restRemaining > 0

    val activeEx = session.currentExercise ?: return
    val totalSetsForEx = activeEx.sets.coerceIn(
        WorkoutConstraints.MIN_SETS_PER_EXERCISE,
        WorkoutConstraints.MAX_SETS_PER_EXERCISE
    )
    val doneSetsForEx = session.completedSetsByExercise[session.currentExerciseIndex].orEmpty()
    val matched = remember(activeEx.name) { WorkoutCatalog.resolveMatch(activeEx.name) }
    val priorRecord = remember(activeEx.name, recordIndex) {
        recordIndex[TrainingIntelligence.normalizeExerciseKey(activeEx.name)]
    }

    val autoReps = priorRecord?.lastReps ?: activeEx.reps.coerceAtLeast(1)
    val autoWeightKg = priorRecord?.lastWeightKg?.takeIf { it > 0.0 } ?: matched.guide.defaultWeightKg
    val autoHoldSec = when {
        priorRecord != null && priorRecord.lastHoldSeconds > 0 -> priorRecord.lastHoldSeconds
        activeEx.holdSeconds > 0 -> activeEx.holdSeconds
        else -> matched.variation.defaultHoldSeconds
    }

    var repsText by remember(session.currentExerciseIndex, activeEx.name) { mutableStateOf(autoReps.toString()) }
    var holdText by remember(session.currentExerciseIndex, activeEx.name) { mutableStateOf(autoHoldSec.toString()) }
    var weightText by remember(session.currentExerciseIndex, activeEx.name, weightUnit) {
        val display = if (isLbs) kotlin.math.round(autoWeightKg * 2.20462 * 10.0) / 10.0 else autoWeightKg
        mutableStateOf(
            if (display == 0.0) "0"
            else if (display % 1.0 == 0.0) display.toInt().toString()
            else display.toString()
        )
    }

    val isHoldExercise = autoHoldSec > 0 || (session.discipline == TrainingDiscipline.CALISTHENICS && (holdText.toIntOrNull() ?: 0) > 0)
    val currentReps = repsText.toIntOrNull()?.coerceAtLeast(1) ?: autoReps
    val currentHold = holdText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val rawWeight = weightText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val currentWeightKg = if (isLbs) kotlin.math.round((rawWeight / 2.20462) * 10.0) / 10.0 else rawWeight

    val overallProgress by animateFloatAsState(
        targetValue = (session.totalSetsCompleted.toFloat() / session.totalSetsPlanned.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "guided_workout_progress"
    )

    val willBeatPr = remember(activeEx.name, currentWeightKg, currentReps, currentHold, recordIndex) {
        TrainingIntelligence.isNewPr(activeEx.name, currentWeightKg, currentReps, currentHold, recordIndex)
    }

    IosBottomSheet(
        onDismissRequest = onMinimize,
        title = session.dayTitle,
        subtitle = "Day ${session.dayNumber} · ${formatClock(elapsedSec)} elapsed · ${session.totalSetsCompleted}/${session.totalSetsPlanned} sets"
    ) {
        // Top Utility Strip: Progress + Minimize / End
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LinearProgressIndicator(
                progress = { overallProgress },
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = vc.accent,
                trackColor = vc.surfaceField,
                strokeCap = StrokeCap.Round
            )
            Text(
                text = "${(overallProgress * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = readableAccentText(vc.accent, vc.isDark)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Exercise Queue Stepper Pills (Tap to jump between exercises)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            session.exercises.forEachIndexed { idx, exItem ->
                val isCurrent = idx == session.currentExerciseIndex
                val isExDone = idx in session.loggedExerciseIndices
                Surface(
                    onClick = {
                        haptics.select()
                        onJumpToExercise(idx)
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        isCurrent -> vc.accentSoft
                        isExDone -> vc.green.copy(alpha = 0.16f)
                        else -> vc.surfaceField
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isCurrent -> vc.accent
                            isExDone -> vc.green.copy(alpha = 0.65f)
                            else -> vc.border
                        }
                    ),
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .testTag("guided_exercise_pill_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isExDone) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Done",
                                tint = vc.green,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = "${idx + 1}. ${exItem.name.take(18)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                isCurrent -> readableAccentText(vc.accent, vc.isDark)
                                isExDone -> vc.green
                                else -> vc.muted
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // LIVELY STAGE: Switches smoothly between Auto-Started Rest Timer and Active Set Runner
        AnimatedContent(
            targetState = Triple(isResting, session.currentExerciseIndex, session.currentSetIndex),
            transitionSpec = {
                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { (it * 0.20f).toInt() } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -(it * 0.14f).toInt() } + fadeOut(tween(150)))
            },
            label = "lively_workout_stage"
        ) { (restingNow, _, _) ->
            if (restingNow) {
                // AUTO-STARTED REST COUNTDOWN PANEL
                val nextEx = session.exercises.getOrNull(session.pendingNextExerciseIndex)
                val nextLabel = if (nextEx != null) {
                    if (session.pendingNextExerciseIndex == session.currentExerciseIndex) {
                        "Next up: Set ${session.pendingNextSetIndex + 1} of $totalSetsForEx · ${nextEx.name}"
                    } else {
                        "Next exercise: ${nextEx.name} · Set 1"
                    }
                } else {
                    "Get ready for your next set"
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(vc.surfaceElevated)
                        .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)), RoundedCornerShape(22.dp))
                        .padding(20.dp)
                        .testTag("guided_rest_timer_panel"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "AUTO REST · BREATHE & RECOVER",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        fontWeight = FontWeight.Bold,
                        color = readableAccentText(vc.accent, vc.isDark)
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    CircularProgressRing(
                        progressFraction = (restRemaining.toFloat() / session.restTotalSeconds.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                        ringColor = vc.accent,
                        size = 112.dp,
                        strokeWidth = 7.dp
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatClock(restRemaining),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = vc.foreground
                            )
                            Text(
                                text = "REST",
                                style = MaterialTheme.typography.labelSmall,
                                color = vc.muted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = nextLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = vc.foreground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IosSecondaryButton(
                            text = "+15s",
                            onClick = {
                                haptics.tap()
                                onExtendRest(15)
                            },
                            modifier = Modifier
                                .weight(0.75f)
                                .heightIn(min = 48.dp)
                                .testTag("guided_rest_extend_button")
                        )
                        PrimaryAccentButton(
                            text = "Skip Rest",
                            icon = Icons.Filled.SkipNext,
                            onClick = {
                                haptics.select()
                                onSkipRest()
                            },
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("guided_rest_skip_button")
                        )
                    }
                }
            } else {
                // ACTIVE EXERCISE & SET STAGE
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EXERCISE ${session.currentExerciseIndex + 1} OF ${session.exercises.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = readableAccentText(vc.accent, vc.isDark),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeEx.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = vc.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (willBeatPr) {
                            PillBadge(text = "NEW PR", accentColor = vc.amber, leadingIcon = Icons.Filled.EmojiEvents)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val spec = remember(matched.guide, matched.variation) {
                        ExerciseAnimationSpecs.specFor(matched.guide, matched.variation)
                    }
                    Exercise2DAnimation(
                        spec = spec,
                        exerciseName = activeEx.name,
                        isCustom = !matched.exactMatch,
                        isPlaying = true,
                        tempoMultiplier = 1f,
                        compact = true,
                        showPhaseBadge = true,
                        showMuscleBadge = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    )

                    if (activeEx.cue.isNotBlank() || matched.variation.cue.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = activeEx.cue.ifBlank { matched.variation.cue },
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Animated Set Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (setIdx in 0 until totalSetsForEx) {
                            val isDone = setIdx in doneSetsForEx
                            val isActiveSet = setIdx == session.currentSetIndex && !isDone
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            isDone -> vc.green
                                            isActiveSet -> vc.accentSoft
                                            else -> vc.surfaceField
                                        }
                                    )
                                    .border(
                                        BorderStroke(
                                            width = if (isActiveSet) 1.6.dp else 1.dp,
                                            color = when {
                                                isDone -> vc.green
                                                isActiveSet -> vc.accent
                                                else -> vc.border
                                            }
                                        ),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .testTag("guided_set_pill_$setIdx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDone) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Set ${setIdx + 1} complete",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = "S${setIdx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isActiveSet) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActiveSet) readableAccentText(vc.accent, vc.isDark) else vc.muted
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Quick Weight + Reps/Hold Fields
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isHoldExercise) {
                            StyledTextField(
                                value = holdText,
                                onValueChange = { holdText = sanitizeIntInput(it, maxDigits = 4) },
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

                    Spacer(modifier = Modifier.height(14.dp))

                    val isVeryLastSetOfWorkout = (doneSetsForEx.size + 1 >= totalSetsForEx) &&
                        session.exercises.indices.all { idx ->
                            idx == session.currentExerciseIndex || idx in session.loggedExerciseIndices
                        }

                    val debouncedCompleteSet = rememberDebouncedAction(260L) {
                        if (isVeryLastSetOfWorkout) {
                            haptics.milestone()
                        } else {
                            haptics.success()
                        }
                        onCompleteSet(currentReps, currentWeightKg, currentHold)
                    }

                    PrimaryAccentButton(
                        text = if (isVeryLastSetOfWorkout) {
                            "Complete Final Set & Finish"
                        } else {
                            "Complete Set ${session.currentSetIndex + 1} of $totalSetsForEx"
                        },
                        icon = if (isVeryLastSetOfWorkout) Icons.Filled.Flag else Icons.Filled.Check,
                        onClick = debouncedCompleteSet,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guided_complete_set_button")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Footer Controls: Keep Running in Background (Minimize) & End Workout Early
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IosSecondaryButton(
                text = "Minimize",
                onClick = {
                    haptics.tap()
                    onMinimize()
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag("guided_minimize_button")
            )
            IosSecondaryButton(
                text = "Finish Day",
                onClick = {
                    haptics.milestone()
                    onFinishEarly()
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag("guided_finish_early_button")
            )
            IconButton(
                onClick = {
                    haptics.tap()
                    onCancelSession()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("guided_cancel_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cancel session",
                    tint = vc.muted
                )
            }
        }
    }
}

private fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}
