package com.example.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveSessionDraft
import com.example.data.AnatomicalMuscle
import com.example.data.TrainCatalog36
import com.example.data.WorkoutLog
import com.example.domain.MuscleReadinessSnapshot
import com.example.domain.ProgressionEngine
import com.example.domain.SetMilestoneCelebration
import com.example.ui.components.LumaBentoCard
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Dead-Center, Ultra-Minimal, Premium Active Workout Stage:
 * - Mounted outside HorizontalPager so bottom navigation is completely hidden.
 * - Top bar holds ONLY:
 *     - Left: sleek circular Back button
 *     - Center (inline on same row, zero shift): floating REST / HIIT countdown pill ONLY when ticking
 *     - Right: compact glossy accent "Finish" pill
 * - Exact viewport dead center (`Alignment.Center`, `widthIn(max = 460.dp)`) frames the floating
 *   premium Exercise Card with generous breathing space above and below, a single glossy
 *   "Log Set X" button directly beneath, and a whisper-quiet swipe-left cue.
 * - Strictly bound to VeeryaTheme.colors (zero hardcoded colors).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveSessionScreen(
    draft: ActiveSessionDraft,
    activeExerciseIndex: Int,
    selectedSetIndex: Int,
    weightUnit: String,
    workoutHistory: List<WorkoutLog>,
    feedbackMessage: String?,
    milestoneCelebration: SetMilestoneCelebration? = null,
    onClearFeedback: () -> Unit,
    onClearMilestoneCelebration: () -> Unit = {},
    onSelectExerciseIndex: (Int) -> Unit,
    onSelectSetIndex: (Int) -> Unit,
    onUpdateSetValues: (slotId: String, setNumber: Int, weightKg: Double, reps: Int) -> Unit,
    onToggleSetOneWarmUp: (slotId: String) -> Unit,
    onCompleteSet: (slotId: String, setNumber: Int) -> Boolean,
    onUncompleteSet: (slotId: String, setNumber: Int) -> Unit,
    onAddSet: (slotId: String) -> Boolean,
    onRemoveLastSet: (slotId: String) -> Boolean,
    onSwapVariation: (slotId: String, newVariationName: String) -> Unit,
    onAdvanceNextExercise: (forceUnderMinimum: Boolean) -> Boolean,
    onAdjustRestSeconds: (Int) -> Unit,
    onSkipRest: () -> Unit,
    onFinishSession: () -> Unit,
    onMinimizeSession: () -> Unit,
    onDiscardSession: (() -> Unit)? = null
) {
    BackHandler { onMinimizeSession() }
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    val safeExIndex = activeExerciseIndex.coerceIn(0, (draft.exercises.lastIndex).coerceAtLeast(0))
    val currentExercise = draft.exercises.getOrNull(safeExIndex) ?: return
    val safeSetIndex = selectedSetIndex.coerceIn(0, (currentExercise.sets.lastIndex).coerceAtLeast(0))
    val currentSet = currentExercise.sets.getOrNull(safeSetIndex) ?: return

    val primaryMuscle = remember(currentExercise.primaryMuscleKey) {
        runCatching { AnatomicalMuscle.valueOf(currentExercise.primaryMuscleKey) }
            .getOrDefault(AnatomicalMuscle.MID_CHEST)
    }
    val minRoleSets = ProgressionEngine.minSetsForRole(currentExercise.isPrimaryMuscle)

    val lastHistoryEntry = remember(workoutHistory, currentExercise.displayName) {
        workoutHistory
            .filter { it.exercise.equals(currentExercise.displayName, ignoreCase = true) }
            .withIndex()
            .sortedWith(compareByDescending<IndexedValue<WorkoutLog>> { it.value.date }.thenBy { it.index })
            .firstOrNull()
            ?.value
    }

    // Live 1-second tick for compact live session header (elapsed timer), rest tick-bar & HIIT rounds
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hiitIsWorkPhase by remember { mutableStateOf(true) }
    var hiitSecondsLeft by remember(draft.sessionId) { mutableIntStateOf(draft.hiitWorkSeconds.coerceAtLeast(15)) }
    var hiitRound by remember(draft.sessionId) { mutableIntStateOf(1) }
    var hiitPaused by remember { mutableStateOf(false) }

    LaunchedEffect(draft.sessionId, draft.isHiitMode, hiitPaused, draft.restEndEpochMs) {
        nowMs = System.currentTimeMillis()
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
            if (draft.isHiitMode && !hiitPaused) {
                if (hiitSecondsLeft > 1) {
                    hiitSecondsLeft -= 1
                } else {
                    if (hiitIsWorkPhase) {
                        hiitIsWorkPhase = false
                        hiitSecondsLeft = draft.hiitRestSeconds.coerceAtLeast(10)
                    } else {
                        hiitIsWorkPhase = true
                        hiitRound += 1
                        hiitSecondsLeft = draft.hiitWorkSeconds.coerceAtLeast(15)
                    }
                    haptics.select()
                }
            }
        }
    }

    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            delay(2600L)
            onClearFeedback()
        }
    }

    LaunchedEffect(milestoneCelebration) {
        if (milestoneCelebration != null) {
            delay(3200L)
            onClearMilestoneCelebration()
        }
    }

    val remainingRestSec = draft.remainingRestSeconds(nowMs)
    var maxRestWindowSec by remember(draft.restEndEpochMs) {
        mutableIntStateOf(remainingRestSec.coerceAtLeast(60))
    }
    if (remainingRestSec > maxRestWindowSec) maxRestWindowSec = remainingRestSec

    val ambientInfinite = rememberInfiniteTransition(label = "active_stage_ambient")
    val ambientGlowAlpha by ambientInfinite.animateFloat(
        initialValue = if (vc.isDark) 0.14f else 0.06f,
        targetValue = if (vc.isDark) 0.26f else 0.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_glow_alpha"
    )
    val restUrgentPulse by ambientInfinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 460, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rest_urgent_pulse"
    )

    val miniMuscleReadiness = remember(primaryMuscle) {
        mapOf(
            primaryMuscle to MuscleReadinessSnapshot(
                muscle = primaryMuscle,
                freshnessPercent = 100,
                fatigue = 0.9f,
                recoveryHoursRemaining = 0,
                weeklyWorkingSets = 0,
                trainedToday = true,
                primaryToday = true,
                involvementPercent = 100
            )
        )
    }

    var showAnimationSheet by remember { mutableStateOf(false) }
    var showVariationSheet by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var confirmDropArmed by remember { mutableStateOf(false) }
    var showMinSetsPrompt by remember { mutableStateOf(false) }
    var showNumericDialog by remember { mutableStateOf<String?>(null) } // "WEIGHT" or "REPS"
    var showPlateCalcSheet by remember { mutableStateOf(false) }

    val elapsedSeconds = ((nowMs - draft.startedAtEpochMs).coerceAtLeast(0L) / 1000L).toInt()
    val liveCompletedSets = draft.totalCompletedSets
    val livePlannedSets = draft.exercises.sumOf { it.sets.size }.coerceAtLeast(liveCompletedSets)
    val liveTotalVolumeKg = draft.exercises.sumOf { ex ->
        ex.sets.filter { it.completed && !it.isWarmUp }.sumOf { it.weightKg.coerceAtLeast(0.0) * it.reps.coerceAtLeast(0) }
    }
    val liveVolumeDisplay = ProgressionEngine.kgToDisplayWeight(liveTotalVolumeKg, weightUnit).toInt()

    // Lively 3D card-deck swipe physics state (>35% card-width commit threshold with haptic detent)
    val swipeScope = rememberCoroutineScope()
    val dragOffsetX = remember(currentExercise.slotId) { Animatable(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(900f) }
    var crossedCommitThreshold by remember(currentExercise.slotId) { mutableStateOf(false) }
    val nextExercise = draft.exercises.getOrNull(safeExIndex + 1)
    val prevExercise = draft.exercises.getOrNull(safeExIndex - 1)

    // Smooth scaling & checkmark confirmation animation state on set completion
    var completionBurstId by remember { mutableIntStateOf(0) }
    var completionBurstLabel by remember { mutableStateOf("") }
    var completionBurstWasPr by remember { mutableStateOf(false) }
    var recentlyPoppedSetNumber by remember(currentExercise.slotId) { mutableIntStateOf(-1) }

    val completeButtonScale = remember { Animatable(1f) }
    val confirmationOverlayAlpha = remember { Animatable(0f) }
    val confirmationBadgeScale = remember { Animatable(0.5f) }
    val confirmationCheckProgress = remember { Animatable(0f) }
    val confirmationRingProgress = remember { Animatable(0f) }

    LaunchedEffect(completionBurstId) {
        if (completionBurstId > 0) {
            haptics.success()
            launch {
                completeButtonScale.snapTo(1f)
                completeButtonScale.animateTo(0.94f, tween(65, easing = FastOutSlowInEasing))
                completeButtonScale.animateTo(
                    targetValue = 1.04f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                completeButtonScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                delay(420L)
                recentlyPoppedSetNumber = -1
            }
            confirmationOverlayAlpha.snapTo(1f)
            confirmationBadgeScale.snapTo(0.45f)
            confirmationCheckProgress.snapTo(0f)
            confirmationRingProgress.snapTo(0f)

            val badgeJob = launch {
                confirmationBadgeScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            val checkJob = launch {
                delay(70L)
                confirmationCheckProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                )
            }
            val ringJob = launch {
                confirmationRingProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }
            badgeJob.join()
            checkJob.join()
            ringJob.join()
            delay(280L)
            launch {
                confirmationBadgeScale.animateTo(0.90f, tween(200, easing = FastOutSlowInEasing))
            }
            confirmationOverlayAlpha.animateTo(0f, tween(210, easing = FastOutSlowInEasing))
        }
    }

    val unitUpper = weightUnit.uppercase(Locale.US)
    val weightStepDisplay = ProgressionEngine.progressionStepDisplay(currentExercise.isCompound, weightUnit)
    val displayWeightNum = ProgressionEngine.formatWeightNumber(currentSet.weightKg, weightUnit)
    val workingDoneCount = currentExercise.sets.count { it.completed && !it.isWarmUp }
    val hasNextExercise = safeExIndex < draft.exercises.lastIndex

    // Theme-bound premium glossy brushes (memoized for zero per-recomposition allocation)
    val cardTopSpecularRim = remember(vc.foreground) {
        Brush.horizontalGradient(
            colors = listOf(
                vc.foreground.copy(alpha = 0.04f),
                vc.foreground.copy(alpha = 0.20f),
                vc.foreground.copy(alpha = 0.04f)
            )
        )
    }
    val cardSubtleSheen = remember(vc.foreground, vc.surfaceElevated, vc.background) {
        Brush.verticalGradient(
            colors = listOf(
                vc.foreground.copy(alpha = 0.045f),
                vc.surfaceElevated.copy(alpha = 0f),
                vc.background.copy(alpha = 0.06f)
            )
        )
    }
    val glossyAccentSheen = remember(vc.onAccent, vc.accent, vc.foreground) {
        Brush.verticalGradient(
            colors = listOf(
                vc.onAccent.copy(alpha = 0.22f),
                vc.accent.copy(alpha = 0f),
                vc.foreground.copy(alpha = 0.14f)
            )
        )
    }
    val glossyAccentTopRim = remember(vc.onAccent) {
        Brush.horizontalGradient(
            colors = listOf(
                vc.onAccent.copy(alpha = 0.10f),
                vc.onAccent.copy(alpha = 0.45f),
                vc.onAccent.copy(alpha = 0.10f)
            )
        )
    }

    // ═══ LIVELY OBSIDIAN FULL-SCREEN STAGE ═══
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .drawBehind {
                val glowBoost = if (confirmationOverlayAlpha.value > 0.05f) 0.08f else 0f
                val alpha = (ambientGlowAlpha + glowBoost).coerceAtMost(0.26f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(vc.accent.copy(alpha = alpha), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.36f),
                        radius = size.width * 0.92f
                    ),
                    radius = size.width * 0.92f,
                    center = Offset(size.width * 0.5f, size.height * 0.36f)
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp)
    ) {
        // 1. ULTRA-MINIMAL TOP EDGE: Back (Left) · Conditional Inline Rest/HIIT Pill (Center) · Finish (Right)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            // Left: Circular minimal Back button
            Surface(
                shape = CircleShape,
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMinimizeSession)
                    .testTag("active_session_back_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Return to Train",
                        tint = vc.foreground,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Center: Exercise progress dots + HIIT badge when in HIIT mode
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 64.dp),
                contentAlignment = Alignment.Center
            ) {
                if (draft.isHiitMode) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (hiitIsWorkPhase) vc.accent else vc.surfaceElevated,
                        border = BorderStroke(1.dp, if (hiitIsWorkPhase) vc.accent else vc.border),
                        modifier = Modifier.testTag("active_session_hiit_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "HIIT interval status",
                                tint = if (hiitIsWorkPhase) vc.onAccent else vc.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${if (hiitIsWorkPhase) "WORK" else "REST"} ${formatClock(hiitSecondsLeft)}",
                                color = if (hiitIsWorkPhase) vc.onAccent else vc.foreground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (hiitPaused) "Go" else "Pause",
                                color = if (hiitIsWorkPhase) vc.onAccent else vc.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { hiitPaused = !hiitPaused }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val dotCount = draft.exercises.size.coerceAtMost(8)
                        repeat(dotCount) { idx ->
                            val isActiveDot = idx == safeExIndex
                            val isDoneDot = idx < safeExIndex
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (isActiveDot) 20.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isActiveDot -> vc.accent
                                            isDoneDot -> vc.accent.copy(alpha = 0.55f)
                                            else -> vc.border
                                        }
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${safeExIndex + 1} / ${draft.exercises.size}",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = vc.muted
                        )
                    }
                }
            }

            // Right: Sleek high-gloss Finish pill
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(vc.accent)
                    .background(glossyAccentSheen)
                    .clickable { showFinishDialog = true }
                    .padding(horizontal = 18.dp)
                    .testTag("active_session_finish_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(glossyAccentTopRim)
                )
                Text(
                    text = "Finish",
                    color = vc.onAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Compact Live Session Telemetry Header (Elapsed Timer · Completed Sets · Total Volume)
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = vc.surfaceElevated.copy(alpha = if (vc.isDark) 0.88f else 0.94f),
            border = BorderStroke(1.dp, vc.border),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp)
                .testTag("active_session_live_header")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = formatClock(elapsedSeconds),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = vc.accent,
                    modifier = Modifier.testTag("active_session_elapsed_timer")
                )
                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 12.dp)
                        .background(vc.border)
                )
                Text(
                    text = "$liveCompletedSets/$livePlannedSets sets",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground,
                    modifier = Modifier.testTag("active_session_sets_counter")
                )
                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 12.dp)
                        .background(vc.border)
                )
                Text(
                    text = "$liveVolumeDisplay ${weightUnit.uppercase(Locale.US)}",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground,
                    modifier = Modifier.testTag("active_session_volume_counter")
                )
            }
        }

        // Transient minimal toast near top (does not affect center alignment)
        AnimatedVisibility(
            visible = feedbackMessage != null,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 104.dp)
        ) {
            if (feedbackMessage != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.50f)),
                    modifier = Modifier.testTag("active_session_feedback_banner")
                ) {
                    Text(
                        text = feedbackMessage,
                        color = vc.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Clean, non-blocking theme-accented milestone / PR celebration pill
        AnimatedVisibility(
            visible = milestoneCelebration != null && feedbackMessage == null,
            enter = fadeIn(tween(180)) + scaleIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                initialScale = 0.90f
            ),
            exit = fadeOut(tween(160)) + scaleOut(tween(150), targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 104.dp)
        ) {
            if (milestoneCelebration != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accentSoft,
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onClearMilestoneCelebration() }
                        .testTag("active_session_milestone_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Milestone or personal record",
                            tint = vc.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = milestoneCelebration.badgeLabel,
                            color = vc.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. DEAD CENTER: Lively 3D Depth-Stacked Premium Floating Workout Stage
        val thresholdPx = (cardWidthPx * 0.35f).coerceAtLeast(1f)
        val swipeFraction = (dragOffsetX.value / thresholdPx).coerceIn(-1.4f, 1.4f)
        val swipeProgress = abs(swipeFraction).coerceIn(0f, 1f)
        val swipingLeft = dragOffsetX.value < -8f
        val swipingRight = dragOffsetX.value > 8f
        val peekingExercise = when {
            swipingLeft -> nextExercise
            swipingRight -> prevExercise
            else -> null
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            contentAlignment = Alignment.Center
        ) {
            // Depth-stacked peeking card rising smoothly behind active card during swipe
            if (peekingExercise != null && swipeProgress > 0.04f) {
                val peekMuscle = remember(peekingExercise.primaryMuscleKey) {
                    runCatching { AnatomicalMuscle.valueOf(peekingExercise.primaryMuscleKey) }
                        .getOrDefault(AnatomicalMuscle.MID_CHEST)
                }
                LumaBentoCard(
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 84.dp)
                        .graphicsLayer {
                            val scale = 0.90f + (swipeProgress * 0.09f)
                            scaleX = scale
                            scaleY = scale
                            alpha = (0.32f + swipeProgress * 0.62f).coerceIn(0f, 0.94f)
                            translationY = (1f - swipeProgress) * 26f
                        }
                        .testTag("active_swipe_peek_card")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (swipingLeft) "UP NEXT" else "PREVIOUS",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.accent,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.0.sp
                        )
                        Text(
                            text = peekingExercise.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = vc.foreground,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${peekMuscle.label} · ${peekingExercise.sets.size} sets",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Floating directional commit indicator pill above card while swiping
            if (swipeProgress > 0.14f) {
                val isCommitReady = swipeProgress >= 0.98f
                val pillLabel = when {
                    swipingLeft && nextExercise != null -> "Next: ${nextExercise.displayName} →"
                    swipingLeft -> "Finish Session ✓"
                    swipingRight && prevExercise != null -> "← ${prevExercise.displayName}"
                    else -> ""
                }
                if (pillLabel.isNotEmpty()) {
                    val pillColor = when {
                        swipingLeft && nextExercise == null && isCommitReady -> vc.green
                        isCommitReady -> vc.accent
                        else -> vc.surfaceElevated
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = pillColor,
                        border = BorderStroke(1.dp, if (isCommitReady) pillColor else vc.accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-44).dp)
                            .graphicsLayer {
                                alpha = ((swipeProgress - 0.14f) / 0.35f).coerceIn(0f, 1f)
                                val pop = if (isCommitReady) 1.06f else 0.94f + swipeProgress * 0.06f
                                scaleX = pop
                                scaleY = pop
                            }
                            .testTag("active_swipe_direction_pill")
                    ) {
                        Text(
                            text = pillLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCommitReady) vc.onAccent else vc.foreground,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = safeExIndex,
                transitionSpec = {
                    if (targetState >= initialState) {
                        (slideInHorizontally(
                            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                        ) { (it * 0.72f).roundToInt() } +
                            scaleIn(spring(dampingRatio = 0.78f), initialScale = 0.92f) +
                            fadeIn(tween(190))) togetherWith
                            (slideOutHorizontally(tween(170)) { (-it * 0.65f).roundToInt() } +
                                scaleOut(tween(170), targetScale = 0.92f) +
                                fadeOut(tween(140)))
                    } else {
                        (slideInHorizontally(
                            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                        ) { (-it * 0.72f).roundToInt() } +
                            scaleIn(spring(dampingRatio = 0.78f), initialScale = 0.92f) +
                            fadeIn(tween(190))) togetherWith
                            (slideOutHorizontally(tween(170)) { (it * 0.65f).roundToInt() } +
                                scaleOut(tween(170), targetScale = 0.92f) +
                                fadeOut(tween(140)))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = "active_exercise_card_transition"
            ) { _ ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { if (it.width > 0) cardWidthPx = it.width.toFloat() }
                        .graphicsLayer {
                            val dx = dragOffsetX.value
                            val norm = (dx / cardWidthPx.coerceAtLeast(1f)).coerceIn(-0.85f, 0.85f)
                            translationX = dx
                            translationY = -abs(norm) * 18f
                            rotationZ = norm * 6.5f
                            rotationY = -norm * 14f
                            cameraDistance = 14f * density
                            val sc = 1f - abs(norm) * 0.035f
                            scaleX = sc
                            scaleY = sc
                        }
                        .pointerInput(currentExercise.slotId, workingDoneCount, hasNextExercise, minRoleSets, safeExIndex) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    val minBound = -cardWidthPx * 0.62f
                                    val maxBound = if (safeExIndex > 0) cardWidthPx * 0.56f else cardWidthPx * 0.14f
                                    val nextVal = (dragOffsetX.value + dragAmount).coerceIn(minBound, maxBound)
                                    val threshold = cardWidthPx * 0.35f
                                    val nowCrossed = nextVal <= -threshold || (safeExIndex > 0 && nextVal >= threshold)
                                    if (nowCrossed && !crossedCommitThreshold) {
                                        crossedCommitThreshold = true
                                        haptics.select()
                                    } else if (!nowCrossed && crossedCommitThreshold) {
                                        crossedCommitThreshold = false
                                    }
                                    swipeScope.launch { dragOffsetX.snapTo(nextVal) }
                                },
                                onDragEnd = {
                                    val threshold = cardWidthPx * 0.35f
                                    val currentX = dragOffsetX.value
                                    crossedCommitThreshold = false
                                    if (currentX <= -threshold) {
                                        if (!hasNextExercise) {
                                            swipeScope.launch {
                                                dragOffsetX.animateTo(
                                                    0f,
                                                    spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                )
                                            }
                                            showFinishDialog = true
                                        } else if (workingDoneCount < minRoleSets) {
                                            swipeScope.launch {
                                                dragOffsetX.animateTo(
                                                    0f,
                                                    spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                )
                                            }
                                            showMinSetsPrompt = true
                                        } else {
                                            swipeScope.launch {
                                                dragOffsetX.animateTo(
                                                    targetValue = -cardWidthPx * 1.05f,
                                                    animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing)
                                                )
                                                onAdvanceNextExercise(false)
                                                dragOffsetX.snapTo(0f)
                                            }
                                        }
                                    } else if (currentX >= threshold && safeExIndex > 0) {
                                        swipeScope.launch {
                                            dragOffsetX.animateTo(
                                                targetValue = cardWidthPx * 1.05f,
                                                animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing)
                                            )
                                            onSelectExerciseIndex(safeExIndex - 1)
                                            dragOffsetX.snapTo(0f)
                                        }
                                    } else {
                                        swipeScope.launch {
                                            dragOffsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    crossedCommitThreshold = false
                                    swipeScope.launch {
                                        dragOffsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                }
                            )
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // ── PREMIUM CENTERPIECE EXERCISE CARD (Live Glass LumaBentoCard) ──
                    LumaBentoCard(
                        cornerRadius = 26.dp,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_exercise_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cardSubtleSheen)
                        ) {
                            // Subtle top specular reflection hairline
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(cardTopSpecularRim)
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 22.dp, vertical = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                // 1. Header: Inline mini muscle silhouette + Exercise Name + Swap & Play
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Live compact muscle focus silhouette
                                    Box(
                                        modifier = Modifier
                                            .size(width = 44.dp, height = 68.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(vc.surfaceField)
                                            .padding(2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AnatomyFigureCanvas(
                                            isBackView = primaryMuscle.isPosterior,
                                            muscleReadiness = miniMuscleReadiness,
                                            selectedMuscle = primaryMuscle,
                                            onSelectMuscle = {},
                                            interactive = false,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = currentExercise.displayName,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = (-0.5).sp
                                            ),
                                            color = vc.foreground,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("active_exercise_name")
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = primaryMuscle.label,
                                                color = vc.accent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (lastHistoryEntry != null) {
                                                val lastWtText = ProgressionEngine.formatWeight(lastHistoryEntry.weight, weightUnit)
                                                Text(
                                                    text = "· Last $lastWtText × ${lastHistoryEntry.reps}",
                                                    color = vc.muted,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.testTag("active_last_session_chip")
                                                )
                                            }
                                        }
                                    }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = vc.surfaceField,
                                        border = BorderStroke(1.dp, vc.border),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { showVariationSheet = true }
                                            .testTag("active_change_variation_pill")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = "Swap variation for today only",
                                                tint = vc.foreground,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = vc.accentSoft,
                                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.40f)),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { showAnimationSheet = true }
                                            .testTag("active_animation_pill")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Play exercise animation",
                                                tint = vc.accent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. Minimal Set Selector Strip (1, 2, 3... + / -) + subtle Set 1 Warm-up chip
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    currentExercise.sets.forEachIndexed { idx, setItem ->
                                        val selected = idx == safeSetIndex
                                        val isPopping = recentlyPoppedSetNumber == setItem.setNumber
                                        val pillScale by animateFloatAsState(
                                            targetValue = if (isPopping) 1.13f else 1f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            ),
                                            label = "set_pill_scale_${setItem.setNumber}"
                                        )
                                        val pillBg = when {
                                            selected -> vc.accent
                                            setItem.completed -> vc.accentSoft
                                            else -> vc.surfaceField
                                        }
                                        val pillText = when {
                                            selected -> vc.onAccent
                                            setItem.completed -> vc.accent
                                            else -> vc.foreground
                                        }
                                        val setLabel = if (setItem.setNumber == 1 && setItem.isWarmUp) "W1" else "${setItem.setNumber}"
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = pillBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected || setItem.completed) vc.accent else vc.border
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .widthIn(min = 48.dp)
                                                .graphicsLayer {
                                                    scaleX = pillScale
                                                    scaleY = pillScale
                                                }
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onSelectSetIndex(idx) }
                                                .testTag("set_pill_${setItem.setNumber}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = setLabel,
                                                    color = pillText,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                AnimatedVisibility(
                                                    visible = setItem.completed,
                                                    enter = scaleIn(
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMedium
                                                        )
                                                    ) + fadeIn(tween(140)),
                                                    exit = scaleOut(tween(120)) + fadeOut(tween(120))
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Set completed",
                                                        tint = pillText,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (currentExercise.sets.size < ProgressionEngine.MAX_WORKING_SETS) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = vc.surfaceField,
                                            border = BorderStroke(1.dp, vc.border),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onAddSet(currentExercise.slotId) }
                                                .testTag("add_set_pill")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = "Add set",
                                                    tint = vc.foreground,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = vc.surfaceField,
                                        border = BorderStroke(1.dp, vc.border),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onRemoveLastSet(currentExercise.slotId) }
                                            .testTag("remove_set_pill")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Remove,
                                                contentDescription = "Remove last set",
                                                tint = if (currentExercise.sets.size > minRoleSets) {
                                                    vc.foreground
                                                } else {
                                                    vc.muted.copy(alpha = 0.35f)
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                if (currentSet.setNumber == 1) {
                                    Text(
                                        text = if (currentSet.isWarmUp) "W · Warm-Up Set (excluded from PRs)" else "Tap to tag Set 1 as Warm-Up (W)",
                                        color = if (currentSet.isWarmUp) vc.accent else vc.muted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptics.select()
                                                onToggleSetOneWarmUp(currentExercise.slotId)
                                            }
                                            .padding(horizontal = 4.dp, vertical = 6.dp)
                                            .testTag("set_one_warmup_toggle")
                                    )
                                }
                            }

                            // 3. Calm Side-by-Side Weight & Reps Manual Input Tiles
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FocusedMetricStepper(
                                    label = "WEIGHT ($unitUpper)",
                                    valueText = if (currentSet.weightKg <= 0.0) "0" else displayWeightNum,
                                    isMutedPlaceholder = currentSet.weightKg <= 0.0,
                                    onDecrement = {
                                        val curDisplay = ProgressionEngine.kgToDisplayWeight(currentSet.weightKg, weightUnit)
                                        val nextKg = ProgressionEngine.displayWeightToKg(
                                            (curDisplay - weightStepDisplay).coerceAtLeast(0.0),
                                            weightUnit
                                        )
                                        onUpdateSetValues(currentExercise.slotId, currentSet.setNumber, nextKg, currentSet.reps)
                                    },
                                    onIncrement = {
                                        val curDisplay = ProgressionEngine.kgToDisplayWeight(currentSet.weightKg, weightUnit)
                                        val nextKg = ProgressionEngine.displayWeightToKg(
                                            curDisplay + weightStepDisplay,
                                            weightUnit
                                        )
                                        onUpdateSetValues(currentExercise.slotId, currentSet.setNumber, nextKg, currentSet.reps)
                                    },
                                    onTapValue = { showNumericDialog = "WEIGHT" },
                                    testTagPrefix = "weight",
                                    modifier = Modifier.weight(1f)
                                )

                                FocusedMetricStepper(
                                    label = "REPS",
                                    valueText = "${currentSet.reps}",
                                    isMutedPlaceholder = currentSet.reps <= 0,
                                    onDecrement = {
                                        onUpdateSetValues(
                                            currentExercise.slotId,
                                            currentSet.setNumber,
                                            currentSet.weightKg,
                                            (currentSet.reps - 1).coerceAtLeast(0)
                                        )
                                    },
                                    onIncrement = {
                                        onUpdateSetValues(
                                            currentExercise.slotId,
                                            currentSet.setNumber,
                                            currentSet.weightKg,
                                            (currentSet.reps + 1).coerceAtMost(200)
                                        )
                                    },
                                    onTapValue = { showNumericDialog = "REPS" },
                                    testTagPrefix = "reps",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Live Barbell Plate Calculator trigger pill with mini symmetric plate preview
                            val isLbsUnit = weightUnit.equals("lbs", ignoreCase = true)
                            val unitLbl = if (isLbsUnit) "lbs" else "kg"
                            val currentDisplayWt = ProgressionEngine.kgToDisplayWeight(currentSet.weightKg, weightUnit)
                            val defaultBar = defaultBarWeightForUnit(isLbsUnit)
                            val previewCalc = remember(currentDisplayWt, isLbsUnit) {
                                calculateBarbellPlates(
                                    targetWeightDisplay = currentDisplayWt,
                                    barWeightDisplay = defaultBar,
                                    availablePlates = defaultPlateSizesForUnit(isLbsUnit)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Surface(
                                    onClick = {
                                        haptics.tap()
                                        showPlateCalcSheet = true
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (previewCalc.perSide.isNotEmpty()) vc.accentSoft else vc.surfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (previewCalc.perSide.isNotEmpty()) vc.accent.copy(alpha = 0.45f) else vc.border
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("plate_calc_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (previewCalc.perSide.isEmpty()) {
                                            Icon(
                                                imageVector = Icons.Rounded.FitnessCenter,
                                                contentDescription = "Open plate calculator",
                                                tint = vc.accent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Plates",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = vc.foreground
                                            )
                                        } else {
                                            val miniPlates = remember(previewCalc.perSide) {
                                                previewCalc.perSide.flatMap { (p, q) -> List(q) { p } }.take(4)
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                                            ) {
                                                miniPlates.reversed().forEach { p ->
                                                    val h = when {
                                                        p >= (if (isLbsUnit) 45.0 else 20.0) -> 16.dp
                                                        p >= (if (isLbsUnit) 25.0 else 10.0) -> 12.dp
                                                        else -> 9.dp
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .width(3.5.dp)
                                                            .height(h)
                                                            .clip(RoundedCornerShape(1.dp))
                                                            .background(plateColorFor(p, isLbsUnit, vc))
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .width(12.dp)
                                                        .height(2.5.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(vc.muted.copy(alpha = 0.75f))
                                                )
                                                miniPlates.forEach { p ->
                                                    val h = when {
                                                        p >= (if (isLbsUnit) 45.0 else 20.0) -> 16.dp
                                                        p >= (if (isLbsUnit) 25.0 else 10.0) -> 12.dp
                                                        else -> 9.dp
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .width(3.5.dp)
                                                            .height(h)
                                                            .clip(RoundedCornerShape(1.dp))
                                                            .background(plateColorFor(p, isLbsUnit, vc))
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "Plates · ${formatPlateNum(previewCalc.perSideWeightDisplay)} $unitLbl / side",
                                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.SemiBold,
                                                color = vc.foreground,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // 4. Inline Tick-Bar Rest Countdown Timer with -15s / +15s / Skip controls (only when resting)
                            AnimatedVisibility(
                                visible = !draft.isHiitMode && remainingRestSec > 0,
                                enter = expandVertically(tween(220)) + fadeIn(tween(200)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(160))
                            ) {
                                val targetProgress = (remainingRestSec.toFloat() / maxRestWindowSec.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                                val animSweep by animateFloatAsState(
                                    targetValue = targetProgress,
                                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                                    label = "rest_tick_bar_progress"
                                )
                                val isFinalFive = remainingRestSec in 1..5
                                val ringAccent = if (isFinalFive) vc.red else vc.accent
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = vc.accentSoft,
                                    border = BorderStroke(1.dp, ringAccent.copy(alpha = 0.42f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("active_session_rest_pill")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = if (isFinalFive) "GET READY" else "REST TIMER",
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.9.sp,
                                                    color = ringAccent
                                                )
                                                Text(
                                                    text = if (isFinalFive) "Next set coming up" else "Recover before next set",
                                                    fontSize = 11.sp,
                                                    color = vc.muted
                                                )
                                            }
                                            Text(
                                                text = formatClock(remainingRestSec),
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = ringAccent,
                                                modifier = Modifier.graphicsLayer {
                                                    val s = if (isFinalFive) restUrgentPulse else 1f
                                                    scaleX = s
                                                    scaleY = s
                                                }
                                            )
                                        }

                                        // Horizontal tick-bar countdown graphic
                                        val tickCount = 24
                                        val activeTickCount = (animSweep * tickCount).roundToInt().coerceIn(0, tickCount)
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(18.dp)
                                                .testTag("active_session_rest_tick_bar")
                                        ) {
                                            val gapPx = 3.dp.toPx()
                                            val totalGap = gapPx * (tickCount - 1)
                                            val barWidth = ((size.width - totalGap) / tickCount).coerceAtLeast(2f)
                                            repeat(tickCount) { idx ->
                                                val isActive = idx < activeTickCount
                                                val isMajor = idx % 6 == 0 || idx == tickCount - 1
                                                val barHeight = if (isMajor) size.height else size.height * 0.68f
                                                val top = (size.height - barHeight) / 2f
                                                drawRoundRect(
                                                    color = if (isActive) ringAccent else vc.surfaceElevated.copy(alpha = 0.68f),
                                                    topLeft = Offset(idx * (barWidth + gapPx), top),
                                                    size = Size(barWidth, barHeight),
                                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f, barWidth / 2f)
                                                )
                                            }
                                        }

                                        // -15s · +15s · Skip controls (48dp touch targets)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                onClick = {
                                                    haptics.select()
                                                    onAdjustRestSeconds(-15)
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = vc.surfaceElevated,
                                                border = BorderStroke(1.dp, vc.border),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("rest_minus_15_button")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "−15s",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = vc.foreground
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = {
                                                    haptics.select()
                                                    onAdjustRestSeconds(15)
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = vc.surfaceElevated,
                                                border = BorderStroke(1.dp, vc.border),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("rest_plus_15_button")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "+15s",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = vc.foreground
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = {
                                                    haptics.tap()
                                                    onSkipRest()
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = vc.accent,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("rest_skip_button")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.SkipNext,
                                                        contentDescription = "Skip rest timer",
                                                        tint = vc.onAccent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "Skip",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = vc.onAccent
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Non-blocking animated checkmark confirmation burst overlay
                        if (confirmationOverlayAlpha.value > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer { alpha = confirmationOverlayAlpha.value }
                                    .testTag("set_completed_confirmation_overlay"),
                                contentAlignment = Alignment.Center
                            ) {
                                val badgeScale = confirmationBadgeScale.value
                                val ringProg = confirmationRingProgress.value
                                val checkProg = confirmationCheckProgress.value
                                val accentColor = vc.accent
                                val onAccentColor = vc.onAccent
                                val cardSurface = vc.surfaceElevated
                                val borderColor = vc.accent.copy(alpha = 0.55f)

                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = cardSurface.copy(alpha = 0.96f),
                                    border = BorderStroke(1.5.dp, borderColor),
                                    shadowElevation = 10.dp,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = badgeScale
                                        scaleY = badgeScale
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 26.dp, vertical = 20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(72.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val center = Offset(size.width / 2f, size.height / 2f)
                                                val baseRadius = size.minDimension * 0.34f
                                                val ringRadius = baseRadius + (size.minDimension * 0.22f * ringProg)
                                                val ringAlpha = (1f - ringProg).coerceIn(0f, 1f) * 0.55f
                                                if (ringAlpha > 0.01f) {
                                                    drawCircle(
                                                        color = accentColor.copy(alpha = ringAlpha),
                                                        radius = ringRadius,
                                                        center = center,
                                                        style = Stroke(width = 3.dp.toPx())
                                                    )
                                                }
                                                drawCircle(
                                                    color = accentColor,
                                                    radius = baseRadius,
                                                    center = center
                                                )
                                                if (checkProg > 0f) {
                                                    val start = Offset(center.x - baseRadius * 0.42f, center.y + baseRadius * 0.02f)
                                                    val mid = Offset(center.x - baseRadius * 0.10f, center.y + baseRadius * 0.34f)
                                                    val end = Offset(center.x + baseRadius * 0.46f, center.y - baseRadius * 0.30f)
                                                    val firstSegFraction = (checkProg / 0.40f).coerceIn(0f, 1f)
                                                    val secondSegFraction = ((checkProg - 0.40f) / 0.60f).coerceIn(0f, 1f)

                                                    val checkPath = Path().apply {
                                                        moveTo(start.x, start.y)
                                                        lineTo(
                                                            start.x + (mid.x - start.x) * firstSegFraction,
                                                            start.y + (mid.y - start.y) * firstSegFraction
                                                        )
                                                        if (secondSegFraction > 0f) {
                                                            lineTo(
                                                                mid.x + (end.x - mid.x) * secondSegFraction,
                                                                mid.y + (end.y - mid.y) * secondSegFraction
                                                            )
                                                        }
                                                    }
                                                    drawPath(
                                                        path = checkPath,
                                                        color = onAccentColor,
                                                        style = Stroke(
                                                            width = 4.dp.toPx(),
                                                            cap = StrokeCap.Round,
                                                            join = StrokeJoin.Round
                                                        )
                                                    )
                                                }
                                            }
                                        }

                                        val burstText = when {
                                            milestoneCelebration?.milestoneKg != null && completionBurstWasPr ->
                                                "${milestoneCelebration.milestoneKg} KG · NEW PR!"
                                            completionBurstWasPr -> "NEW PR · $completionBurstLabel!"
                                            milestoneCelebration?.milestoneKg != null ->
                                                "${milestoneCelebration.milestoneKg} KG MILESTONE!"
                                            else -> "$completionBurstLabel Logged"
                                        }
                                        val isCelebrationBurst = completionBurstWasPr || milestoneCelebration?.milestoneKg != null
                                        Text(
                                            text = burstText,
                                            color = if (isCelebrationBurst) vc.accent else vc.foreground,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.4.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── FULL-WIDTH GLOSSY "LOG SET X" CTA ──
                val buttonCheckScale by animateFloatAsState(
                    targetValue = if (currentSet.completed) 1.15f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "complete_button_check_scale"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .graphicsLayer {
                            scaleX = completeButtonScale.value
                            scaleY = completeButtonScale.value
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (currentSet.completed) vc.accentSoft else vc.accent)
                        .then(
                            if (!currentSet.completed) Modifier.background(glossyAccentSheen)
                            else Modifier
                        )
                        .clickable {
                            if (currentSet.completed) {
                                haptics.select()
                                onUncompleteSet(currentExercise.slotId, currentSet.setNumber)
                            } else {
                                val completedNum = currentSet.setNumber
                                val completedLabel = if (completedNum == 1 && currentSet.isWarmUp) "W1" else "Set $completedNum"
                                if (currentSet.reps <= 0) {
                                    onCompleteSet(currentExercise.slotId, completedNum)
                                } else {
                                    val isPr = onCompleteSet(currentExercise.slotId, completedNum)
                                    completionBurstLabel = completedLabel
                                    completionBurstWasPr = isPr
                                    recentlyPoppedSetNumber = completedNum
                                    completionBurstId += 1
                                }
                            }
                        }
                        .testTag("complete_set_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (!currentSet.completed) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(glossyAccentTopRim)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Log set",
                            tint = if (currentSet.completed) vc.accent else vc.onAccent,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = buttonCheckScale
                                    scaleY = buttonCheckScale
                                }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (currentSet.completed) {
                                "Set ${currentSet.setNumber} Logged · Tap to Edit"
                            } else {
                                "Log Set ${currentSet.setNumber}"
                            },
                            color = if (currentSet.completed) vc.accent else vc.onAccent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // ── WHISPER-QUIET SWIPE CUE ──
                Text(
                    text = if (hasNextExercise) {
                        "← Swipe left for next"
                    } else {
                        "← Swipe left to finish"
                    },
                    color = vc.muted.copy(alpha = 0.80f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (!hasNextExercise) {
                                showFinishDialog = true
                            } else if (workingDoneCount < minRoleSets) {
                                showMinSetsPrompt = true
                            } else {
                                haptics.select()
                                onAdvanceNextExercise(false)
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("swipe_next_variation_cue")
                )
            }
            }
        }
    }

    // Variation-matched Animation Sheet
    if (showAnimationSheet) {
        ExerciseAnimationSheet(
            exerciseId = currentExercise.baseExerciseId,
            displayName = currentExercise.displayName,
            primaryMuscle = primaryMuscle,
            onDismiss = { showAnimationSheet = false }
        )
    }

    // Change Variation Sheet (TODAY'S SESSION ONLY — never mutates saved split template)
    if (showVariationSheet) {
        val variations = remember(currentExercise.baseExerciseId, currentExercise.displayName) {
            val base = TrainCatalog36.byId(currentExercise.baseExerciseId)
                ?: TrainCatalog36.findByName(currentExercise.displayName)
            val list = base?.let { TrainCatalog36.sameMuscleVariations(it) }.orEmpty()
            (listOfNotNull(base?.name) + list).distinct()
        }
        ModalBottomSheet(
            onDismissRequest = { showVariationSheet = false },
            containerColor = vc.surfaceElevated,
            contentColor = vc.foreground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Swap Variation (Today Only)",
                    color = vc.foreground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Swaps this movement for today's active session without altering your saved program.",
                    color = vc.muted,
                    fontSize = 12.sp
                )
                variations.forEach { variant ->
                    val isCurrent = variant.equals(currentExercise.displayName, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) vc.accentSoft else vc.surfaceField,
                        border = BorderStroke(1.dp, if (isCurrent) vc.accent else vc.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSwapVariation(currentExercise.slotId, variant)
                                showVariationSheet = false
                            }
                            .testTag("variation_option_${variant.lowercase().replace(" ", "_")}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = variant,
                                color = if (isCurrent) vc.accent else vc.foreground,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (isCurrent) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Current variation",
                                    tint = vc.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Tap-to-type numeric entry dialog for WEIGHT / REPS
    val numericMode = showNumericDialog
    if (numericMode != null) {
        var inputText by remember(numericMode, currentSet.setNumber) {
            mutableStateOf(
                if (numericMode == "WEIGHT") {
                    if (currentSet.weightKg <= 0.0) "" else displayWeightNum
                } else {
                    if (currentSet.reps <= 0) "" else "${currentSet.reps}"
                }
            )
        }
        AlertDialog(
            onDismissRequest = { showNumericDialog = null },
            containerColor = vc.surfaceElevated,
            titleContentColor = vc.foreground,
            textContentColor = vc.foreground,
            title = {
                Text(
                    text = if (numericMode == "WEIGHT") "Enter Weight ($unitUpper)" else "Enter Reps",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || (numericMode == "WEIGHT" && it == '.') }
                        if (cleaned.length <= 6) inputText = cleaned
                    },
                    placeholder = {
                        Text(
                            text = if (numericMode == "WEIGHT") "e.g. 60" else "e.g. 12",
                            color = vc.muted
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (numericMode == "WEIGHT") KeyboardType.Decimal else KeyboardType.Number
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = vc.accent,
                        unfocusedBorderColor = vc.border,
                        focusedTextColor = vc.foreground,
                        unfocusedTextColor = vc.foreground,
                        cursorColor = vc.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (numericMode == "WEIGHT") {
                            val parsed = inputText.toDoubleOrNull() ?: 0.0
                            val kg = ProgressionEngine.displayWeightToKg(parsed, weightUnit)
                            onUpdateSetValues(currentExercise.slotId, currentSet.setNumber, kg, currentSet.reps)
                        } else {
                            val parsed = inputText.toIntOrNull()?.coerceIn(0, 200) ?: currentSet.reps
                            onUpdateSetValues(currentExercise.slotId, currentSet.setNumber, currentSet.weightKg, parsed)
                        }
                        showNumericDialog = null
                    }
                ) {
                    Text("Save", color = vc.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNumericDialog = null }) {
                    Text("Cancel", color = vc.muted)
                }
            }
        )
    }

    // Role-Aware Minimum Sets Check Prompt on Swipe-Left
    if (showMinSetsPrompt) {
        val lockTitle = if (currentExercise.isPrimaryMuscle) {
            ProgressionEngine.MIN_SETS_LOCK_MESSAGE
        } else {
            ProgressionEngine.MIN_SECONDARY_SETS_LOCK_MESSAGE
        }
        AlertDialog(
            onDismissRequest = { showMinSetsPrompt = false },
            containerColor = vc.surfaceElevated,
            titleContentColor = vc.foreground,
            textContentColor = vc.muted,
            title = { Text(lockTitle, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "You've completed $workingDoneCount of $minRoleSets working sets on ${currentExercise.displayName}. Hit at least $minRoleSets working sets, or skip ahead if needed."
                )
            },
            confirmButton = {
                TextButton(onClick = { showMinSetsPrompt = false }) {
                    Text("Keep Lifting", color = vc.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showMinSetsPrompt = false
                        onAdvanceNextExercise(true)
                    }
                ) {
                    Text("Move Anyway", color = vc.muted)
                }
            }
        )
    }

    // Barbell Plate Calculator Sheet
    if (showPlateCalcSheet) {
        PlateCalculatorSheet(
            initialWeightKg = currentSet.weightKg,
            weightUnit = weightUnit,
            onApplyWeightKg = { nextKg ->
                onUpdateSetValues(
                    currentExercise.slotId,
                    currentSet.setNumber,
                    nextKg,
                    currentSet.reps
                )
            },
            onDismiss = { showPlateCalcSheet = false }
        )
    }

    // Finish / Drop Session Bottom Sheet
    if (showFinishDialog) {
        ModalBottomSheet(
            onDismissRequest = {
                confirmDropArmed = false
                showFinishDialog = false
            },
            containerColor = vc.surfaceElevated,
            contentColor = vc.foreground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
                    .testTag("active_session_finish_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Wrap Up Session?",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = vc.foreground
                )
                Text(
                    text = "Log ${draft.totalWorkingCompletedSets} working sets and sync burn calories into Fuel & your 3-in-1 Heatmap.",
                    fontSize = 13.sp,
                    color = vc.muted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = vc.surfaceField,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = formatClock(elapsedSeconds),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = vc.accent
                            )
                            Text(text = "Time", fontSize = 11.sp, color = vc.muted)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = vc.surfaceField,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${draft.totalWorkingCompletedSets}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = vc.foreground
                            )
                            Text(text = "Working Sets", fontSize = 11.sp, color = vc.muted)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = vc.surfaceField,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$liveVolumeDisplay",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = vc.foreground
                            )
                            Text(text = weightUnit.uppercase(Locale.US), fontSize = 11.sp, color = vc.muted)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Surface(
                    onClick = {
                        confirmDropArmed = false
                        showFinishDialog = false
                        haptics.success()
                        onFinishSession()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = vc.accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("finish_sheet_confirm_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Finish & Sync",
                            color = vc.onAccent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Surface(
                    onClick = {
                        confirmDropArmed = false
                        showFinishDialog = false
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = vc.surfaceField,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("finish_sheet_continue_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Keep Training",
                            color = vc.foreground,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (onDiscardSession != null) {
                    Surface(
                        onClick = {
                            if (confirmDropArmed) {
                                confirmDropArmed = false
                                showFinishDialog = false
                                haptics.tap()
                                onDiscardSession()
                            } else {
                                confirmDropArmed = true
                                haptics.select()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = vc.dangerBg,
                        border = BorderStroke(1.dp, vc.dangerBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("finish_sheet_drop_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (confirmDropArmed) "Tap again to drop session" else "Drop Session",
                                color = vc.dangerText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusedMetricStepper(
    label: String,
    valueText: String,
    isMutedPlaceholder: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onTapValue: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = vc.surfaceField,
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                color = vc.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDecrement)
                        .testTag("${testTagPrefix}_decrement_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease $label",
                            tint = vc.foreground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onTapValue)
                        .testTag("${testTagPrefix}_value_input")
                ) {
                    Text(
                        text = valueText,
                        fontFamily = PlusJakartaSansFontFamily,
                        color = if (isMutedPlaceholder) vc.muted else vc.foreground,
                        fontSize = 32.sp,
                        letterSpacing = (-1.0).sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onIncrement)
                        .testTag("${testTagPrefix}_increment_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase $label",
                            tint = vc.foreground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
