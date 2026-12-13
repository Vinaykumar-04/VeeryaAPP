package com.example.ui.train

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveSessionDraft
import com.example.data.ActiveSessionExerciseDraft
import com.example.data.ActiveSetLogDraft
import com.example.data.AnatomicalMuscle
import com.example.data.CuratedExercise
import com.example.data.TrainCatalog36
import com.example.data.WorkoutLog
import com.example.domain.ProgressionEngine
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full-Screen Distraction-Free Active Session View.
 * - Hides the bottom floating sliding menubar while open.
 * - Sticky top bar with live HH:MM:SS stopwatch, KG/LBS toggle, Finish button, and auto-launched REST 01:30 pill (+15s / Skip / 3-pulse haptic buzz at 0:00).
 * - Swipe-to-Complete set rows (plus accessible tap fallback), Optional 5-Set Execution Zone (OPTIMAL ZONE: 3-5 SETS + Add Extra Set),
 *   Double-Progression Auto-Target chips, Estimated 1RM NEW PR badges, In-Session Only Variation Swapper, and compact Guide sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveSessionScreen(
    draft: ActiveSessionDraft,
    weightUnit: String,
    workoutHistory: List<WorkoutLog>,
    onToggleWeightUnit: (String) -> Unit,
    onUpdateSetValues: (slotId: String, setNumber: Int, weightKg: Double, reps: Int) -> Unit,
    onCompleteSet: (slotId: String, setNumber: Int) -> Unit,
    onUncompleteSet: (slotId: String, setNumber: Int) -> Unit,
    onAddExtraSet: (slotId: String) -> Unit,
    onSwapVariation: (slotId: String, newVariationName: String) -> Unit,
    onAdjustRestSeconds: (Int) -> Unit,
    onSkipRest: () -> Unit,
    onFinishSession: () -> Unit,
    onMinimizeSession: () -> Unit,
    onDiscardSession: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val canvasBg = if (vc.isDark) Color(0xFF000000) else Color(0xFFF8F8FA)
    val cardBg = if (vc.isDark) Color(0xFF0D0D0D) else Color(0xFFFFFFFF)
    val hairline = if (vc.isDark) Color(0xFF1F1F24) else Color(0xFFE2E2E6)

    // Live 1-second ticker for stopwatch & rest countdown
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var previousRestRemaining by remember { mutableIntStateOf(0) }

    LaunchedEffect(draft.sessionId, draft.restEndEpochMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val rem = draft.remainingRestSeconds(nowMs)
            if (previousRestRemaining > 0 && rem == 0) {
                triggerThreePulseRestCompleteVibration(context)
            }
            previousRestRemaining = rem
            delay(500L)
        }
    }

    val elapsedSeconds = ((nowMs - draft.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
    val restRemaining = draft.remainingRestSeconds(nowMs)
    val restProgress = if (restRemaining > 0 && draft.restDurationSec > 0) {
        (restRemaining.toFloat() / draft.restDurationSec.toFloat()).coerceIn(0f, 1f)
    } else 0f

    var showExitDialog by remember { mutableStateOf(false) }
    var swapTargetExercise by remember { mutableStateOf<ActiveSessionExerciseDraft?>(null) }
    var guideTargetExercise by remember { mutableStateOf<CuratedExercise?>(null) }
    var editSetTarget by remember { mutableStateOf<Triple<ActiveSessionExerciseDraft, ActiveSetLogDraft, String>?>(null) }

    BackHandler {
        showExitDialog = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("active_session_screen")
    ) {
        // Sticky Top Session Control Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBg)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = { showExitDialog = true },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("active_session_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Minimize or exit session",
                            tint = vc.foreground
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            text = draft.title,
                            color = vc.foreground,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatStopwatch(elapsedSeconds),
                                color = vc.accent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "${draft.totalCompletedSets} sets",
                                color = vc.muted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (draft.totalPrCount > 0) {
                                Text(
                                    text = "${draft.totalPrCount} PR",
                                    color = vc.accent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(vc.accent.copy(alpha = 0.16f))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                // Inline KG/LBS pill + Finish CTA
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .testTag("active_session_unit_toggle")
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (vc.isDark) Color(0xFF18181D) else Color(0xFFF0F0F5))
                            .border(1.dp, hairline, RoundedCornerShape(9.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleWeightUnit(if (weightUnit.equals("kg", true)) "lbs" else "kg")
                            }
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = weightUnit.uppercase(Locale.US),
                            color = vc.foreground,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onFinishSession()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = vc.accent,
                            contentColor = vc.onAccent
                        ),
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("active_session_finish_button")
                    ) {
                        Text(
                            text = "Finish",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Floating Auto-Rest Pill (REST 01:30 | +15s | Skip)
            AnimatedVisibility(
                visible = restRemaining > 0,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("active_session_rest_pill")
                        .clip(RoundedCornerShape(14.dp))
                        .background(vc.accent.copy(alpha = if (vc.isDark) 0.16f else 0.10f))
                        .border(1.dp, vc.accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "Rest countdown",
                                tint = vc.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "REST  ${formatRestTime(restRemaining)}",
                                color = vc.accent,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .testTag("rest_plus_15s_button")
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cardBg)
                                    .border(1.dp, hairline, RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAdjustRestSeconds(15)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "+15s",
                                    color = vc.foreground,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .testTag("rest_skip_button")
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(vc.accent)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSkipRest()
                                    }
                                    .padding(horizontal = 11.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Skip",
                                    color = vc.onAccent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(7.dp))
                    LinearProgressIndicator(
                        progress = { restProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = vc.accent,
                        trackColor = vc.accent.copy(alpha = 0.20f)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = hairline)

        // Active Exercise Focus Index (zero-scroll single-exercise execution)
        val totalExercises = draft.exercises.size
        var activeIndex by remember(draft.sessionId, totalExercises) {
            val firstIncomplete = draft.exercises.indexOfFirst { ex -> ex.sets.any { !it.completed } }
            mutableIntStateOf(if (firstIncomplete >= 0) firstIncomplete else 0)
        }
        val safeIndex = activeIndex.coerceIn(0, (totalExercises - 1).coerceAtLeast(0))

        // Compact Horizontal Exercise Stepper (1/5, 2/5, 3/5...)
        if (totalExercises > 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EXERCISE ${safeIndex + 1} OF $totalExercises",
                        color = vc.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Swipe row or tap circle · 90s rest",
                        color = vc.muted,
                        fontSize = 10.5.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    draft.exercises.forEachIndexed { idx, ex ->
                        val isSelected = idx == safeIndex
                        val doneSets = ex.sets.count { it.completed }
                        val isCompleted = doneSets >= 3 && ex.sets.all { it.completed }
                        val pillBg = when {
                            isSelected -> vc.accent
                            isCompleted -> vc.accent.copy(alpha = if (vc.isDark) 0.22f else 0.14f)
                            else -> if (vc.isDark) Color(0xFF17171C) else Color(0xFFF1F1F6)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("exercise_stepper_pill_${idx + 1}")
                                .clip(RoundedCornerShape(9.dp))
                                .background(pillBg)
                                .border(
                                    1.dp,
                                    if (isSelected || isCompleted) vc.accent else hairline,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeIndex = idx
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCompleted && !isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Exercise ${idx + 1} done",
                                    tint = vc.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else {
                                Text(
                                    text = "${idx + 1}",
                                    color = if (isSelected) vc.onAccent else vc.foreground,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = hairline)
        }

        // Single Focused Exercise Card (zero vertical scrolling across multiple cards)
        val currentExercise = draft.exercises.getOrNull(safeIndex)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (currentExercise != null) {
                ActiveExerciseExecutionCard(
                    exercise = currentExercise,
                    weightUnit = weightUnit,
                    workoutHistory = workoutHistory,
                    onUpdateSetValues = { setNum, weightKg, reps ->
                        onUpdateSetValues(currentExercise.slotId, setNum, weightKg, reps)
                    },
                    onCompleteSet = { setNum ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCompleteSet(currentExercise.slotId, setNum)
                    },
                    onUncompleteSet = { setNum ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUncompleteSet(currentExercise.slotId, setNum)
                    },
                    onTapEditSet = { set ->
                        editSetTarget = Triple(currentExercise, set, weightUnit)
                    },
                    onAddExtraSet = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAddExtraSet(currentExercise.slotId)
                    },
                    onOpenSwap = { swapTargetExercise = currentExercise },
                    onOpenGuide = {
                        val curated = TrainCatalog36.byId(currentExercise.baseExerciseId)
                            ?: TrainCatalog36.findByName(currentExercise.displayName)
                        if (curated != null) guideTargetExercise = curated
                    }
                )
            }
        }

        // Fixed Bottom Prev / Next Exercise / Complete Bar
        HorizontalDivider(thickness = 1.dp, color = hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    if (safeIndex > 0) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeIndex = safeIndex - 1
                    }
                },
                enabled = safeIndex > 0,
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier
                    .weight(0.9f)
                    .height(48.dp)
                    .testTag("active_session_prev_exercise_btn")
            ) {
                Text(
                    text = "← Prev",
                    color = if (safeIndex > 0) vc.foreground else vc.muted.copy(alpha = 0.45f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val isLastExercise = safeIndex >= totalExercises - 1
            Button(
                onClick = {
                    if (isLastExercise) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onFinishSession()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeIndex = (safeIndex + 1).coerceAtMost(totalExercises - 1)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = vc.accent,
                    contentColor = vc.onAccent
                ),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier
                    .weight(1.5f)
                    .height(48.dp)
                    .testTag(if (isLastExercise) "active_session_bottom_finish_button" else "active_session_next_exercise_btn")
            ) {
                Text(
                    text = if (isLastExercise) "Complete Workout (${draft.totalCompletedSets} Sets)" else "Next Exercise →",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }

    // In-Session Only Variation Swapper Bottom Sheet
    swapTargetExercise?.let { targetEx ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val curated = remember(targetEx.baseExerciseId) { TrainCatalog36.byId(targetEx.baseExerciseId) }
        val primaryMuscle = remember(targetEx.primaryMuscleKey) {
            AnatomicalMuscle.entries.firstOrNull { it.name == targetEx.primaryMuscleKey }
                ?: curated?.primaryMuscle
        }
        val sameMuscleOptions = remember(primaryMuscle, curated) {
            buildList {
                if (curated != null) {
                    add(curated.name)
                    addAll(curated.variations)
                }
                if (primaryMuscle != null) {
                    TrainCatalog36.ALL
                        .filter { it.primaryMuscle == primaryMuscle }
                        .forEach { add(it.name) }
                }
            }.distinct()
        }
        var customName by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { swapTargetExercise = null },
            sheetState = sheetState,
            containerColor = cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
                    .testTag("variation_swapper_sheet")
            ) {
                Text(
                    text = "IN-SESSION VARIATION SWAP",
                    color = vc.accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Same target: ${primaryMuscle?.label ?: "Muscle"}",
                    color = vc.foreground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Applies only to today's active session — your saved split stays untouched.",
                    color = vc.muted,
                    fontSize = 11.5.sp
                )
                Spacer(Modifier.height(14.dp))

                sameMuscleOptions.take(8).forEach { option ->
                    val isCurrent = option.equals(targetEx.displayName, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isCurrent) vc.accent.copy(alpha = 0.16f)
                                else if (vc.isDark) Color(0xFF151519) else Color(0xFFF4F4F8)
                            )
                            .border(
                                1.dp,
                                if (isCurrent) vc.accent else hairline,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                onSwapVariation(targetEx.slotId, option)
                                swapTargetExercise = null
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = option,
                            color = if (isCurrent) vc.accent else vc.foreground,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (isCurrent) {
                            Text(
                                text = "ACTIVE",
                                color = vc.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "+ CREATE CUSTOM VARIATION",
                    color = vc.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it.take(56) },
                        placeholder = { Text("e.g., Smith Machine Incline Press", fontSize = 12.5.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_variation_input")
                    )
                    Button(
                        onClick = {
                            if (customName.isNotBlank()) {
                                onSwapVariation(targetEx.slotId, customName.trim())
                                swapTargetExercise = null
                            }
                        },
                        enabled = customName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = vc.accent,
                            contentColor = vc.onAccent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("custom_variation_apply_button")
                    ) {
                        Text("Use", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Compact Exercise Guide Bottom Sheet
    guideTargetExercise?.let { guide ->
        ExerciseGuideBottomSheet(
            exercise = guide,
            onDismiss = { guideTargetExercise = null }
        )
    }

    // Direct Weight/Rep Edit Dialog
    editSetTarget?.let { (ex, set, unit) ->
        var weightInput by remember(set) {
            mutableStateOf(ProgressionEngine.formatWeightNumber(set.weightKg, unit))
        }
        var repsInput by remember(set) { mutableStateOf(set.reps.toString()) }

        AlertDialog(
            onDismissRequest = { editSetTarget = null },
            containerColor = cardBg,
            title = {
                Text(
                    text = "${ex.displayName} · Set ${set.setNumber}",
                    color = vc.foreground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                        label = { Text("Weight (${unit.uppercase(Locale.US)})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repsInput,
                        onValueChange = { repsInput = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Reps") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val dispW = weightInput.toDoubleOrNull() ?: 0.0
                        val kg = ProgressionEngine.displayWeightToKg(dispW, unit)
                        val reps = (repsInput.toIntOrNull() ?: set.reps).coerceIn(1, 200)
                        onUpdateSetValues(ex.slotId, set.setNumber, kg, reps)
                        editSetTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = vc.accent, contentColor = vc.onAccent)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editSetTarget = null }) {
                    Text("Cancel", color = vc.muted)
                }
            }
        )
    }

    // Back / Minimize / Discard confirmation dialog
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = cardBg,
            title = {
                Text(
                    text = "Pause or End Session?",
                    color = vc.foreground,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Your active workout and live stopwatch are saved automatically so you can return anytime.",
                    color = vc.muted,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onMinimizeSession()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = vc.accent, contentColor = vc.onAccent)
                ) {
                    Text("Keep Running & Back", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            showExitDialog = false
                            onDiscardSession()
                        }
                    ) {
                        Text("Discard", color = vc.rose, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { showExitDialog = false }) {
                        Text("Stay", color = vc.muted)
                    }
                }
            }
        )
    }
}

@Composable
private fun ActiveExerciseExecutionCard(
    exercise: ActiveSessionExerciseDraft,
    weightUnit: String,
    workoutHistory: List<WorkoutLog>,
    onUpdateSetValues: (setNumber: Int, weightKg: Double, reps: Int) -> Unit,
    onCompleteSet: (setNumber: Int) -> Unit,
    onUncompleteSet: (setNumber: Int) -> Unit,
    onTapEditSet: (ActiveSetLogDraft) -> Unit,
    onAddExtraSet: () -> Unit,
    onOpenSwap: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val cardBg = if (vc.isDark) Color(0xFF0D0D0D) else Color(0xFFFFFFFF)
    val hairline = if (vc.isDark) Color(0xFF1F1F24) else Color(0xFFE2E2E6)

    val curated = remember(exercise.baseExerciseId) { TrainCatalog36.byId(exercise.baseExerciseId) }
    val primaryMuscle = remember(exercise.primaryMuscleKey) {
        AnatomicalMuscle.entries.firstOrNull { it.name == exercise.primaryMuscleKey }
    }
    val progressionTarget = remember(exercise.displayName, workoutHistory, weightUnit) {
        curated?.let {
            ProgressionEngine.computeDoubleProgressionTarget(
                exercise = it,
                displayName = exercise.displayName,
                history = workoutHistory,
                unit = weightUnit
            )
        }
    }
    val completedCount = exercise.sets.count { it.completed }
    val stepDisplay = ProgressionEngine.progressionStepDisplay(exercise.isCompound, weightUnit)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, hairline, RoundedCornerShape(18.dp))
    ) {
        // Exercise Card Header
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.displayName,
                        color = vc.foreground,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (primaryMuscle != null) {
                            Text(
                                text = primaryMuscle.label.uppercase(Locale.US),
                                color = vc.muted,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                        }
                        if (progressionTarget != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(vc.accent.copy(alpha = if (vc.isDark) 0.18f else 0.12f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = progressionTarget.chipLabel,
                                    color = vc.accent,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // Compact Swap & Guide Action Pills
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .testTag("swap_variation_btn_${exercise.baseExerciseId}")
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (vc.isDark) Color(0xFF17171C) else Color(0xFFF2F2F7))
                            .border(1.dp, hairline, RoundedCornerShape(9.dp))
                            .clickable(onClick = onOpenSwap)
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = "Swap variation",
                                tint = vc.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Swap",
                                color = vc.foreground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .testTag("guide_btn_${exercise.baseExerciseId}")
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (vc.isDark) Color(0xFF17171C) else Color(0xFFF2F2F7))
                            .border(1.dp, hairline, RoundedCornerShape(9.dp))
                            .clickable(onClick = onOpenGuide)
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Exercise form guide",
                                tint = vc.muted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Guide",
                                color = vc.foreground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            // Optional 5-Set Execution Zone indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OPTIMAL ZONE: 3–5 SETS · ${exercise.minReps}–${exercise.maxReps} REPS",
                    color = vc.muted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = "$completedCount / ${exercise.sets.size} DONE",
                    color = if (completedCount >= 3) vc.accent else vc.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Theme-Reactive Set Table Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(vc.accent.copy(alpha = if (vc.isDark) 0.12f else 0.08f))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SET", color = vc.accent, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(34.dp))
            Text(
                text = "WEIGHT (${weightUnit.uppercase(Locale.US)})",
                color = vc.accent,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1.2f)
            )
            Text(
                text = "REPS",
                color = vc.accent,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.95f)
            )
            Text(
                text = "DONE",
                color = vc.accent,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.End,
                modifier = Modifier.width(52.dp)
            )
        }
        HorizontalDivider(thickness = 1.dp, color = hairline)

        // Swipe-to-Complete Set Rows
        exercise.sets.forEachIndexed { idx, set ->
            SwipeableSetRow(
                set = set,
                isAlternate = idx % 2 == 1,
                weightUnit = weightUnit,
                stepDisplay = stepDisplay,
                onStepWeight = { deltaDisplay ->
                    val currentDisplay = ProgressionEngine.kgToDisplayWeight(set.weightKg, weightUnit)
                    val nextDisplay = (currentDisplay + deltaDisplay).coerceAtLeast(0.0)
                    val nextKg = ProgressionEngine.displayWeightToKg(nextDisplay, weightUnit)
                    onUpdateSetValues(set.setNumber, nextKg, set.reps)
                },
                onStepReps = { deltaReps ->
                    onUpdateSetValues(set.setNumber, set.weightKg, (set.reps + deltaReps).coerceIn(1, 200))
                },
                onTapEdit = { onTapEditSet(set) },
                onComplete = { onCompleteSet(set.setNumber) },
                onUncomplete = { onUncompleteSet(set.setNumber) }
            )
            if (idx < exercise.sets.lastIndex) {
                HorizontalDivider(thickness = 0.75.dp, color = hairline)
            }
        }

        // Minimal "+ Add Extra Set" below Set 5
        if (exercise.sets.size < 8) {
            HorizontalDivider(thickness = 0.75.dp, color = hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_extra_set_${exercise.baseExerciseId}")
                    .clickable(onClick = onAddExtraSet)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add extra set",
                    tint = vc.accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Add Extra Set",
                    color = vc.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SwipeableSetRow(
    set: ActiveSetLogDraft,
    isAlternate: Boolean,
    weightUnit: String,
    stepDisplay: Double,
    onStepWeight: (Double) -> Unit,
    onStepReps: (Int) -> Unit,
    onTapEdit: () -> Unit,
    onComplete: () -> Unit,
    onUncomplete: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val swipeThresholdPx = with(LocalDensity.current) { 74.dp.toPx() }

    val baseBg = when {
        set.completed -> vc.accent.copy(alpha = if (vc.isDark) 0.14f else 0.08f)
        isAlternate -> if (vc.isDark) Color(0xFF131317) else Color(0xFFF7F7FA)
        else -> if (vc.isDark) Color(0xFF0D0D0D) else Color(0xFFFFFFFF)
    }
    val rowBg by animateColorAsState(targetValue = baseBg, label = "set_row_bg")
    val hairline = if (vc.isDark) Color(0xFF222229) else Color(0xFFE0E0E6)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(vc.accent.copy(alpha = 0.24f))
    ) {
        // Revealed right-swipe completion track
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = vc.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "COMPLETE SET ${set.setNumber}",
                color = vc.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Foreground draggable set row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .background(rowBg)
                .pointerInput(set.setNumber, set.completed) {
                    if (!set.completed) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (offsetX.value >= swipeThresholdPx) {
                                        onComplete()
                                    }
                                    offsetX.animateTo(0f, spring(stiffness = 420f))
                                }
                            },
                            onDragCancel = {
                                scope.launch { offsetX.animateTo(0f, spring()) }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                scope.launch {
                                    val next = (offsetX.value + dragAmount).coerceIn(0f, swipeThresholdPx * 1.4f)
                                    offsetX.snapTo(next)
                                }
                            }
                        )
                    }
                }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Set number + optional NEW PR badge
            Column(modifier = Modifier.width(34.dp)) {
                Text(
                    text = "${set.setNumber}",
                    color = if (set.completed) vc.accent else vc.foreground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
                if (set.isPr) {
                    Text(
                        text = "PR",
                        color = vc.onAccent,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(vc.accent)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            // Weight stepper (- | value | +)
            Row(
                modifier = Modifier.weight(1.2f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniStepButton("−", hairline) { onStepWeight(-stepDisplay) }
                Text(
                    text = ProgressionEngine.formatWeightNumber(set.weightKg, weightUnit),
                    color = vc.foreground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .width(46.dp)
                        .clickable(onClick = onTapEdit)
                )
                MiniStepButton("+", hairline) { onStepWeight(stepDisplay) }
            }

            // Reps stepper (- | reps | +)
            Row(
                modifier = Modifier.weight(0.95f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniStepButton("−", hairline) { onStepReps(-1) }
                Text(
                    text = "${set.reps}",
                    color = vc.foreground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .width(30.dp)
                        .clickable(onClick = onTapEdit)
                )
                MiniStepButton("+", hairline) { onStepReps(1) }
            }

            // Accessible one-tap complete / undo checkmark circle
            Box(
                modifier = Modifier.width(52.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("complete_set_btn_${set.setNumber}")
                        .clip(CircleShape)
                        .background(if (set.completed) vc.accent else Color.Transparent)
                        .border(
                            1.5.dp,
                            if (set.completed) vc.accent else hairline,
                            CircleShape
                        )
                        .clickable {
                            if (set.completed) onUncomplete() else onComplete()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = if (set.completed) "Completed set" else "Mark set complete",
                        tint = if (set.completed) vc.onAccent else vc.muted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStepButton(
    symbol: String,
    borderColor: Color,
    onClick: () -> Unit
) {
    val vc = VeeryaTheme.colors
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (vc.isDark) Color(0xFF19191F) else Color(0xFFF0F0F5))
            .border(0.75.dp, borderColor, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = vc.foreground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseGuideBottomSheet(
    exercise: CuratedExercise,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val sheetBg = if (vc.isDark) Color(0xFF0E0E12) else Color(0xFFFFFFFF)
    val hairline = if (vc.isDark) Color(0xFF23232B) else Color(0xFFE2E2E6)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("exercise_guide_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FORM GUIDE · ${exercise.filterGroup.label.uppercase(Locale.US)}",
                    color = vc.accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close guide", tint = vc.muted)
                }
            }
            Text(
                text = exercise.name,
                color = vc.foreground,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(8.dp))

            // Primary & Secondary Muscles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(vc.accent.copy(alpha = 0.16f))
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Primary: ${exercise.primaryMuscle.label}",
                        color = vc.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (exercise.secondaryMuscles.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (vc.isDark) Color(0xFF1A1A20) else Color(0xFFF2F2F7))
                            .border(0.75.dp, hairline, RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "Secondary: ${exercise.secondaryMuscles.joinToString { it.label }}",
                            color = vc.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "3-STEP EXECUTION CUES",
                color = vc.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(8.dp))

            exercise.formCues.forEachIndexed { idx, cue ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(vc.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            color = vc.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = cue,
                        color = vc.foreground,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Got It", color = vc.foreground, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatStopwatch(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

private fun formatRestTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

@Suppress("DEPRECATION")
private fun triggerThreePulseRestCompleteVibration(context: Context) {
    runCatching {
        val pattern = longArrayOf(0L, 110L, 85L, 110L, 85L, 160L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                vib?.vibrate(pattern, -1)
            }
        }
    }
}
