package com.example.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import com.example.domain.ProgressionEngine
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Dead-Center Ultra-Minimal Workout Sub-Module (Zero Chrome):
 * - Mounted outside HorizontalPager so bottom navigation is completely hidden.
 * - Zero top header bar, zero title text, zero elapsed stopwatch, zero KG/LBS switch.
 * - Top corners show ONLY:
 *     1. Top-left Back Arrow icon button.
 *     2. Top-right glossy accent "Finish" pill button.
 *     3. Floating compact REST (+15s / Skip) or HIIT interval pill ONLY while actively ticking.
 * - Exact vertical & horizontal dead center (`Alignment.Center`) displays:
 *     1. Swipeable Exercise Card:
 *        - Bold Exercise Name (left) + two compact square icon buttons (SwapHoriz & PlayArrow, right)
 *        - Targeted Muscles, concise 1-2 line description & optional "Last: ..." memory badge
 *        - Horizontal Set Pill Row (Set 1..Set 3..+ up to Set 6, min 3 locked, Set 1 optional W tag)
 *        - Side-by-side manual Weight (Settings unit) & Reps steppers + tap-to-type input
 *     2. Directly below card: Full-width glossy accent "Log Set X" CTA with spring scale + checkmark burst
 *     3. Directly below button: Subtle "← Swipe left for next variation" drag cue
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
    onClearFeedback: () -> Unit,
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
    onMinimizeSession: () -> Unit
) {
    BackHandler { onMinimizeSession() }
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    val safeExIndex = activeExerciseIndex.coerceIn(0, (draft.exercises.lastIndex).coerceAtLeast(0))
    val currentExercise = draft.exercises.getOrNull(safeExIndex) ?: return
    val safeSetIndex = selectedSetIndex.coerceIn(0, (currentExercise.sets.lastIndex).coerceAtLeast(0))
    val currentSet = currentExercise.sets.getOrNull(safeSetIndex) ?: return

    val catalog = remember(currentExercise.baseExerciseId, currentExercise.displayName) {
        TrainCatalog36.findByName(currentExercise.displayName) ?: TrainCatalog36.byId(currentExercise.baseExerciseId)
    }
    val primaryMuscle = remember(currentExercise.primaryMuscleKey) {
        runCatching { AnatomicalMuscle.valueOf(currentExercise.primaryMuscleKey) }
            .getOrDefault(AnatomicalMuscle.MID_CHEST)
    }

    val lastHistoryEntry = remember(workoutHistory, currentExercise.displayName) {
        workoutHistory
            .filter { it.exercise.equals(currentExercise.displayName, ignoreCase = true) }
            .withIndex()
            .sortedWith(compareByDescending<IndexedValue<WorkoutLog>> { it.value.date }.thenBy { it.index })
            .firstOrNull()
            ?.value
    }

    // Live 1-second tick for floating rest timer and HIIT rounds (no visible session stopwatch)
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hiitIsWorkPhase by remember { mutableStateOf(true) }
    var hiitSecondsLeft by remember(draft.sessionId) { mutableIntStateOf(draft.hiitWorkSeconds.coerceAtLeast(15)) }
    var hiitRound by remember(draft.sessionId) { mutableIntStateOf(1) }
    var hiitPaused by remember { mutableStateOf(false) }

    LaunchedEffect(draft.sessionId, draft.isHiitMode, hiitPaused) {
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

    // Auto-clear transient feedback toast
    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            delay(2600L)
            onClearFeedback()
        }
    }

    val remainingRestSec = draft.remainingRestSeconds(nowMs)

    var showAnimationSheet by remember { mutableStateOf(false) }
    var showVariationSheet by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showMinSetsPrompt by remember { mutableStateOf(false) }
    var showNumericDialog by remember { mutableStateOf<String?>(null) } // "WEIGHT" or "REPS"

    // Swipe-left state for >35% card-width gesture with Compose spring physics
    var rawDragX by remember(currentExercise.slotId) { mutableFloatStateOf(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(900f) }
    val animatedDragX by animateFloatAsState(
        targetValue = rawDragX,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "swipe_next_exercise"
    )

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
                completeButtonScale.animateTo(0.93f, tween(65, easing = FastOutSlowInEasing))
                completeButtonScale.animateTo(
                    targetValue = 1.045f,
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

    val glossyAccentSheen = Brush.verticalGradient(
        colors = listOf(
            vc.onAccent.copy(alpha = 0.22f),
            vc.accent.copy(alpha = 0f),
            vc.foreground.copy(alpha = 0.14f)
        )
    )
    val glossyAccentTopRim = Brush.horizontalGradient(
        colors = listOf(
            vc.onAccent.copy(alpha = 0.10f),
            vc.onAccent.copy(alpha = 0.45f),
            vc.onAccent.copy(alpha = 0.10f)
        )
    )

    // ═══ ZERO-CHROME ROOT CANVAS ═══
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // 1. TOP-LEFT: Single Back Arrow IconButton
        IconButton(
            onClick = onMinimizeSession,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 6.dp)
                .size(48.dp)
                .testTag("active_session_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Return to Train",
                tint = vc.foreground
            )
        }

        // 2. TOP-RIGHT: Single glossy accent "Finish" pill
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(vc.accent)
                .background(glossyAccentSheen)
                .clickable { showFinishDialog = true }
                .padding(horizontal = 18.dp)
                .testTag("active_session_finish_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Finish",
                color = vc.onAccent,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // 3. TOP-CENTER: Floating Rest / HIIT Pill ONLY while actively ticking + transient toast
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 62.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (draft.isHiitMode) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (hiitIsWorkPhase) vc.accent else vc.surfaceElevated,
                    border = BorderStroke(1.dp, if (hiitIsWorkPhase) vc.accent else vc.border),
                    modifier = Modifier.testTag("active_session_hiit_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "HIIT interval status",
                            tint = if (hiitIsWorkPhase) vc.onAccent else vc.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${if (hiitIsWorkPhase) "WORK" else "REST"} · R$hiitRound · ${formatClock(hiitSecondsLeft)}",
                            color = if (hiitIsWorkPhase) vc.onAccent else vc.foreground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = if (hiitPaused) "Resume" else "Pause",
                            color = if (hiitIsWorkPhase) vc.onAccent else vc.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { hiitPaused = !hiitPaused }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                        Text(
                            text = "Skip",
                            color = if (hiitIsWorkPhase) vc.onAccent else vc.foreground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    hiitIsWorkPhase = !hiitIsWorkPhase
                                    hiitSecondsLeft = if (hiitIsWorkPhase) draft.hiitWorkSeconds else draft.hiitRestSeconds
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            } else {
                AnimatedVisibility(
                    visible = remainingRestSec > 0,
                    enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.92f),
                    exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.92f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.50f)),
                        modifier = Modifier.testTag("active_session_rest_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "REST ${formatClock(remainingRestSec)}",
                                color = vc.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vc.surfaceElevated,
                                border = BorderStroke(1.dp, vc.border),
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onAdjustRestSeconds(15) }
                                    .testTag("rest_plus_15_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text("+15s", color = vc.foreground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vc.accent,
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onSkipRest)
                                    .testTag("rest_skip_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("Skip", color = vc.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Skip rest timer",
                                        tint = vc.onAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = feedbackMessage != null) {
                if (feedbackMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)),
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
        }

        // 4. DEAD CENTER: Exercise Card + Log Set X CTA + Swipe Cue
        AnimatedContent(
            targetState = safeExIndex,
            transitionSpec = {
                if (targetState >= initialState) {
                    (slideInHorizontally(spring(dampingRatio = 0.82f)) { it / 2 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(180)) { -it / 2 } + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally(spring(dampingRatio = 0.82f)) { -it / 2 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(180)) { it / 2 } + fadeOut(tween(140)))
                }
            },
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            label = "active_exercise_card_transition"
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { if (it.width > 0) cardWidthPx = it.width.toFloat() }
                    .offset { IntOffset(animatedDragX.roundToInt(), 0) }
                    .graphicsLayer {
                        val frac = (animatedDragX / cardWidthPx.coerceAtLeast(1f)).coerceIn(-0.6f, 0.2f)
                        rotationZ = frac * 3.2f
                    }
                    .pointerInput(currentExercise.slotId, workingDoneCount, hasNextExercise) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val threshold = cardWidthPx * 0.35f
                                if (rawDragX <= -threshold) {
                                    if (!hasNextExercise) {
                                        showFinishDialog = true
                                    } else if (workingDoneCount < ProgressionEngine.MIN_WORKING_SETS) {
                                        showMinSetsPrompt = true
                                    } else {
                                        haptics.select()
                                        onAdvanceNextExercise(false)
                                    }
                                } else if (rawDragX >= threshold && safeExIndex > 0) {
                                    haptics.select()
                                    onSelectExerciseIndex(safeExIndex - 1)
                                }
                                rawDragX = 0f
                            },
                            onDragCancel = { rawDragX = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                rawDragX = (rawDragX + dragAmount).coerceIn(-cardWidthPx * 0.52f, cardWidthPx * 0.30f)
                            }
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── CENTERED EXERCISE CARD ──
                Surface(
                    shape = RoundedCornerShape(vc.cardCornerRadius),
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("active_exercise_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // 1. Bold Exercise Name (left) + two compact square icon buttons (SwapHoriz & PlayArrow, right)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = currentExercise.displayName,
                                    color = vc.foreground,
                                    fontSize = 23.sp,
                                    lineHeight = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp)
                                        .testTag("active_exercise_name")
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = vc.surfaceField,
                                        border = BorderStroke(1.dp, vc.border),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { showVariationSheet = true }
                                            .testTag("active_change_variation_pill")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = "Swap exercise variation for today only",
                                                tint = vc.foreground,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = vc.accentSoft,
                                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { showAnimationSheet = true }
                                            .testTag("active_animation_pill")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Play exercise animation",
                                                tint = vc.accent,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. Targeted Muscles & Concise Execution Description + Last Session Memory Chip
                            val secondaryLabel = currentExercise.secondaryMuscleKeys
                                .mapNotNull { runCatching { AnatomicalMuscle.valueOf(it).label }.getOrNull() }
                                .take(2)
                                .joinToString(", ")
                            val executionLine = catalog?.formCues?.firstOrNull()
                                ?: "Control the eccentric, brace your core, and drive cleanly through peak contraction."

                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (secondaryLabel.isNotEmpty()) {
                                            "${primaryMuscle.label} · $secondaryLabel"
                                        } else {
                                            primaryMuscle.label
                                        },
                                        color = vc.accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    )

                                    if (lastHistoryEntry != null) {
                                        val lastWtText = ProgressionEngine.formatWeight(lastHistoryEntry.weight, weightUnit)
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = vc.surfaceField,
                                            border = BorderStroke(1.dp, vc.border),
                                            modifier = Modifier.testTag("active_last_session_chip")
                                        ) {
                                            Text(
                                                text = "Last: $lastWtText × ${lastHistoryEntry.reps}",
                                                color = vc.muted,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = executionLine,
                                    color = vc.muted,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // 3. Horizontal Set Pill Row (Set 1..Set 3..+ up to Set 6, min 3 locked, Set 1 optional W)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                        val setLabel = if (setItem.setNumber == 1 && setItem.isWarmUp) "W1" else "Set ${setItem.setNumber}"
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = pillBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected || setItem.completed) vc.accent else vc.border
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .graphicsLayer {
                                                    scaleX = pillScale
                                                    scaleY = pillScale
                                                }
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onSelectSetIndex(idx) }
                                                .testTag("set_pill_${setItem.setNumber}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = setLabel,
                                                    color = pillText,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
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

                                    // Add Set (+) up to Set 6
                                    if (currentExercise.sets.size < ProgressionEngine.MAX_WORKING_SETS) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = vc.surfaceField,
                                            border = BorderStroke(1.dp, vc.border),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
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

                                    // Remove Set (-) locked at 3 with stimulus message
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = vc.surfaceField,
                                        border = BorderStroke(1.dp, vc.border),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onRemoveLastSet(currentExercise.slotId) }
                                            .testTag("remove_set_pill")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Remove,
                                                contentDescription = "Remove last set",
                                                tint = if (currentExercise.sets.size > ProgressionEngine.MIN_WORKING_SETS) {
                                                    vc.foreground
                                                } else {
                                                    vc.muted.copy(alpha = 0.4f)
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // Optional Set 1 Warm-Up (W) toggle
                                if (currentSet.setNumber == 1) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (currentSet.isWarmUp) vc.accentSoft else vc.surfaceField,
                                        border = BorderStroke(1.dp, if (currentSet.isWarmUp) vc.accent else vc.border),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { onToggleSetOneWarmUp(currentExercise.slotId) }
                                            .testTag("set_one_warmup_toggle")
                                    ) {
                                        Text(
                                            text = if (currentSet.isWarmUp) "W · Warm-Up Set (excluded from PRs)" else "Tag Set 1 as Warm-Up (W)",
                                            color = if (currentSet.isWarmUp) vc.accent else vc.muted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            // 4. Side-by-Side Weight & Reps Manual Input Boxes
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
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

                                        Text(
                                            text = if (completionBurstWasPr) {
                                                "NEW PR · $completionBurstLabel!"
                                            } else {
                                                "$completionBurstLabel Logged"
                                            },
                                            color = if (completionBurstWasPr) vc.accent else vc.foreground,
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

                // ── DIRECTLY BELOW CARD: Full-Width Glossy "Log Set X" CTA ──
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
                        .clip(RoundedCornerShape(16.dp))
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
                                    // Delegate to ViewModel so inline feedback prompt appears cleanly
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

                // ── DIRECTLY BELOW CTA: Subtle Swipe-Left Cue ──
                Text(
                    text = if (hasNextExercise) {
                        "← Swipe left for next variation"
                    } else {
                        "← Swipe left to finish session"
                    },
                    color = vc.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (!hasNextExercise) {
                                showFinishDialog = true
                            } else if (workingDoneCount < ProgressionEngine.MIN_WORKING_SETS) {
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

    // 3-Set Minimum Check Prompt on Swipe-Left
    if (showMinSetsPrompt) {
        AlertDialog(
            onDismissRequest = { showMinSetsPrompt = false },
            containerColor = vc.surfaceElevated,
            titleContentColor = vc.foreground,
            textContentColor = vc.muted,
            title = { Text(ProgressionEngine.MIN_SETS_LOCK_MESSAGE, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "You've completed $workingDoneCount of 3 working sets on ${currentExercise.displayName}. Hit at least 3 working sets for optimal stimulus, or skip ahead if needed."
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

    // Finish Session Confirmation
    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            containerColor = vc.surfaceElevated,
            titleContentColor = vc.foreground,
            textContentColor = vc.muted,
            title = { Text("Complete Session?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Log ${draft.totalWorkingCompletedSets} working sets and sync MET calories to Fuel & your 3-in-1 Heatmap?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFinishDialog = false
                        onFinishSession()
                    }
                ) {
                    Text("Finish & Sync", color = vc.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) {
                    Text("Continue", color = vc.muted)
                }
            }
        )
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
        shape = RoundedCornerShape(16.dp),
        color = vc.surfaceField,
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                color = vc.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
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
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onTapValue)
                        .testTag("${testTagPrefix}_value_input")
                ) {
                    Text(
                        text = valueText,
                        color = if (isMutedPlaceholder) vc.muted else vc.foreground,
                        fontSize = 20.sp,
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
