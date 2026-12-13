package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import com.example.ai.GeneratedExercise
import com.example.data.CustomExerciseItem
import com.example.data.DailyReadiness
import com.example.data.DateUtils
import com.example.data.MuscleGroup
import com.example.data.SplitDayPlan
import com.example.data.SplitExerciseItem
import com.example.data.TrainingDiscipline
import com.example.data.TrainingIntelligence
import com.example.data.TrainingProfile
import com.example.data.WorkoutCatalog
import com.example.data.WorkoutConstraints
import com.example.data.WorkoutLog
import com.example.ui.components.ActiveTrySession
import com.example.ui.components.ActiveWorkoutMinimizedBar
import com.example.ui.components.BodyMetricsQuestionsSheet
import com.example.ui.components.BodyWeightEditorSheet
import com.example.ui.components.CompletedWorkoutCollapsedBar
import com.example.ui.components.CustomWorkoutActivitySheet
import com.example.ui.components.ExerciseDetailScreen
import com.example.ui.components.ExerciseLibraryTabContent
import com.example.ui.components.FrostedBonusSessionDialog
import com.example.ui.components.HowToDoTarget
import com.example.ui.components.LivelyGuidedWorkoutSheet
import com.example.ui.components.MinimalTodaySplitHubCard
import com.example.ui.components.PlannerWeeklyScheduleSection
import com.example.ui.components.TapToExpandCard
import com.example.ui.components.TrainHubQuickPagesRow
import com.example.ui.components.formatCompactBodyChip
import com.example.ui.components.IosBottomSheet
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosIconTile
import com.example.ui.components.IosLargeTitleHeader
import com.example.ui.components.IosSecondaryButton
import com.example.ui.components.IosSegmentedControl
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.MinimalEmptyStateCard
import com.example.ui.components.MuscleSilhouetteDiagram
import com.example.ui.components.PillBadge
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProLockedFeatureCard
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.SectionHeading
import com.example.ui.components.SetCountStepperRow
import com.example.ui.components.SmartQuotaChip
import com.example.ui.components.SmartTodaySplitCard
import com.example.ui.components.StyledTextField
import com.example.ui.components.TactileTickBadge
import com.example.ui.components.TrainOnboardingWizard
import com.example.ui.components.TryAndLogExerciseSheet
import com.example.ui.components.WeeklyMuscleHeatMapCard
import com.example.ui.components.WorkoutHistoryDrillDownContent
import com.example.ui.components.WorkoutHistoryMenuRow
import com.example.ui.components.rememberTactileTickMotion
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.components.sanitizeIntInput
import com.example.ui.components.triggerTactileTickHaptic
import com.example.ui.theme.readableAccentText
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.viewmodel.ActiveGuidedWorkoutState
import com.example.viewmodel.AiWorkoutState
import java.util.Calendar
import kotlin.math.roundToInt

private val workoutEquipmentOptions = listOf("Bodyweight", "Dumbbells", "Full Gym")
private val workoutLevelOptions = listOf("Beginner", "Intermediate", "Advanced")

@Composable
fun TrainScreen(
    workouts: List<WorkoutLog>,
    trainingProfile: TrainingProfile,
    isGeneratingSplitPlan: Boolean,
    aiWorkoutState: AiWorkoutState,
    activeGuidedWorkout: ActiveGuidedWorkoutState? = null,
    weightUnit: String = "kg",
    gender: String = "",
    ageYears: Int = 0,
    heightCm: Double = 0.0,
    bodyWeightKg: Double = WorkoutConstraints.DEFAULT_BODY_WEIGHT_KG,
    todayCaloriesBurned: Int = 0,
    dailyReadiness: DailyReadiness? = null,
    onOpenWellness: () -> Unit = {},
    onUpdateBodyWeightKg: (Double) -> Unit = {},
    onUpdateBodyMetrics: (gender: String, ageYears: Int, heightCm: Double, weightKg: Double) -> Unit = { _, _, _, w -> onUpdateBodyWeightKg(w) },
    onCompleteOnboarding: (TrainingProfile) -> Unit,
    onSwitchDiscipline: (String) -> Unit,
    onUpdateVariationsPerSession: (Int) -> Unit = {},
    onAdvanceSplitDay: () -> Unit,
    onUnlockBonusSession: (startImmediately: Boolean) -> Unit = {},
    onStartGuidedWorkout: (dayTitle: String, dayNumber: Int, discipline: String, exercises: List<SplitExerciseItem>, startIndex: Int, isSplitDaySession: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onCompleteGuidedSet: (reps: Int, weightKg: Double, holdSeconds: Int) -> Unit = { _, _, _ -> },
    onGuidedRestFinished: () -> Unit = {},
    onSkipGuidedRest: () -> Unit = {},
    onExtendGuidedRest: (Int) -> Unit = {},
    onJumpGuidedExercise: (Int) -> Unit = {},
    onMinimizeGuidedWorkout: (Boolean) -> Unit = {},
    onFinishGuidedWorkoutEarly: () -> Unit = {},
    onCancelGuidedWorkout: () -> Unit = {},
    onSwapSplitExercise: (dayNumber: Int, exerciseIndex: Int) -> Unit,
    onGenerateWorkout: (focus: String, equipment: String, level: String, customNotes: String, discipline: String) -> Unit,
    onLogGeneratedExercises: (List<GeneratedExercise>, String) -> Unit,
    onAddWorkout: (exercise: String, sets: Int, reps: Int, weight: Double, discipline: String, holdSeconds: Int, completedAllSets: Boolean) -> Boolean,
    onLogCustomWorkoutActivity: (name: String, category: String, sets: Int, reps: Int, weightKg: Double, durationMinutes: Int, saveForReuse: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onFinishWorkoutSession: (sessionTitle: String?) -> Unit = {},
    onDeleteWorkout: (String) -> Unit,
    customExercises: List<CustomExerciseItem> = emptyList(),
    onAddCustomExercise: (CustomExerciseItem) -> Unit = {},
    onDeleteCustomExercise: (String) -> Unit = {},
    isPro: Boolean = false,
    remainingSmartUsesToday: Int = 3,
    dailySmartAllowanceToday: Int = 3,
    onOpenPaywall: (String?) -> Unit = {},
    onHideBottomBarChanged: (Boolean) -> Unit = {},
    onResetScroll: () -> Unit = {},
    onShareCompletedWorkout: () -> Unit = {}
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    val isLbs = weightUnit == "lbs"

    var showOnboardingWizard by remember { mutableStateOf(false) }

    // 10-question personalized split setup (Pro feature, or when Pro user opens Train first time)
    if ((isPro && !trainingProfile.onboardingCompleted) || showOnboardingWizard) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IosLargeTitleHeader(title = "Train Setup")
            TrainOnboardingWizard(
                initialProfile = trainingProfile,
                canCancel = trainingProfile.onboardingCompleted || !isPro,
                onCancel = { showOnboardingWizard = false },
                onComplete = { completedDraft ->
                    showOnboardingWizard = false
                    onCompleteOnboarding(completedDraft)
                }
            )
        }
        return
    }

    fun formatWeightFromKg(kg: Double): String {
        val display = if (isLbs) kotlin.math.round(kg * 2.20462 * 10.0) / 10.0 else kg
        val txt = if (display % 1.0 == 0.0) display.toInt().toString() else display.toString()
        return "$txt $weightUnit"
    }

    val activeDiscipline = if (trainingProfile.discipline in TrainingDiscipline.MODES) {
        trainingProfile.discipline
    } else {
        TrainingDiscipline.HYPERTROPHY
    }

    val modeFocusOptions = remember(activeDiscipline) {
        when (activeDiscipline) {
            TrainingDiscipline.CALISTHENICS -> listOf("Push Skills", "Pull Skills", "Handstand & Core", "Lower Power", "Full Body")
            TrainingDiscipline.STRENGTH -> listOf("Squat & Lower", "Bench & Press", "Deadlift & Hinge", "Upper Heavy", "Full Body")
            else -> listOf("Push", "Pull", "Legs", "Upper Body", "Arms & Delts", "Full Body")
        }
    }

    var selectedFocus by remember(activeDiscipline) { mutableStateOf(modeFocusOptions.first()) }
    var selectedEquipment by remember(trainingProfile.equipment) {
        mutableStateOf(
            when {
                trainingProfile.equipment.contains("Bodyweight", ignoreCase = true) ||
                    trainingProfile.equipment.contains("Rings", ignoreCase = true) -> "Bodyweight"
                trainingProfile.equipment.contains("Dumbbell", ignoreCase = true) -> "Dumbbells"
                else -> "Full Gym"
            }
        )
    }
    var selectedLevel by remember(trainingProfile.experienceLevel) {
        mutableStateOf(
            if (trainingProfile.experienceLevel in workoutLevelOptions) trainingProfile.experienceLevel else "Intermediate"
        )
    }
    var customNotes by remember(trainingProfile.jointSensitivity, trainingProfile.priorityFocus) {
        mutableStateOf(
            buildString {
                if (trainingProfile.priorityFocus != "Balanced") append("Priority: ${trainingProfile.priorityFocus}. ")
                if (trainingProfile.jointSensitivity != "None") append("Protect ${trainingProfile.jointSensitivity}.")
            }.trim()
        )
    }

    var exercise by remember { mutableStateOf("") }
    var manualSetsCount by remember { mutableIntStateOf(WorkoutConstraints.DEFAULT_RECOMMENDED_SETS) }
    var repsText by remember { mutableStateOf(if (activeDiscipline == TrainingDiscipline.STRENGTH) "5" else "10") }
    var weightText by remember { mutableStateOf("0") }
    var holdText by remember { mutableStateOf("0") }
    var logDiscipline by remember(activeDiscipline) { mutableStateOf(activeDiscipline) }
    var showLogSheet by remember { mutableStateOf(false) }
    var showCustomWorkoutSheet by remember { mutableStateOf(false) }
    var showBodyWeightSheet by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }

    var selectedTrainTab by remember { mutableStateOf(0) } // 0 = Minimal Hub, 1 = Exercise Library
    var showWorkoutPlanner by remember { mutableStateOf(false) }
    var showWorkoutHistory by remember { mutableStateOf(false) }
    var showBonusSessionDialog by remember { mutableStateOf(false) }
    var recoveryExpanded by remember { mutableStateOf(false) }
    var historyToolsExpanded by remember { mutableStateOf(false) }
    var activeTrySession by remember { mutableStateOf<ActiveTrySession?>(null) }
    var howToDoTarget by remember { mutableStateOf<HowToDoTarget?>(null) }

    val hideBottomBar = selectedTrainTab == 1 || showWorkoutPlanner || howToDoTarget != null || showWorkoutHistory || showOnboardingWizard
    LaunchedEffect(hideBottomBar) {
        onHideBottomBarChanged(hideBottomBar)
    }
    LaunchedEffect(selectedTrainTab, showWorkoutPlanner, howToDoTarget, showWorkoutHistory) {
        onResetScroll()
    }
    DisposableEffect(Unit) {
        onDispose { onHideBottomBarChanged(false) }
    }

    BackHandler(enabled = howToDoTarget != null) {
        howToDoTarget = null
    }
    BackHandler(enabled = selectedTrainTab == 1 && howToDoTarget == null) {
        selectedTrainTab = 0
    }
    BackHandler(enabled = showWorkoutPlanner && howToDoTarget == null) {
        showWorkoutPlanner = false
    }
    BackHandler(enabled = showWorkoutHistory && howToDoTarget == null) {
        showWorkoutHistory = false
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var dayEpoch by remember { mutableIntStateOf(0) }
    var lastObservedDateKey by remember { mutableStateOf(DateUtils.localDateKey()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val latestKey = DateUtils.localDateKey()
                if (latestKey != lastObservedDateKey) {
                    lastObservedDateKey = latestKey
                    dayEpoch++
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var lastSaveWorkoutAtMs by remember { mutableLongStateOf(0L) }

    val workoutSessions = remember(workouts, trainingProfile, dayEpoch) {
        TrainingIntelligence.groupWorkoutsIntoSessions(workouts, trainingProfile)
    }

    val todayKey = remember(dayEpoch) { DateUtils.localDateKey() }
    val todayLoggedWorkouts = remember(workouts, todayKey) {
        workouts.filter { it.date == todayKey }
    }
    val todayTotalSets = remember(todayLoggedWorkouts) {
        todayLoggedWorkouts.sumOf { it.sets.coerceIn(0, WorkoutConstraints.MAX_SETS_PER_EXERCISE) }
    }
    val todayLoggedExerciseKeys = remember(todayLoggedWorkouts) {
        todayLoggedWorkouts
            .flatMap { log ->
                val matched = WorkoutCatalog.resolveMatch(log.exercise)
                listOf(
                    TrainingIntelligence.normalizeExerciseKey(log.exercise),
                    TrainingIntelligence.normalizeExerciseKey(matched.variation.fullName)
                )
            }
            .toSet()
    }
    val recordIndex = remember(workouts) {
        TrainingIntelligence.buildExerciseRecordIndex(workouts)
    }
    val weeklyHeatMap = remember(workouts, dayEpoch) {
        TrainingIntelligence.buildWeeklyMuscleHeatMap(workouts)
    }

    // 48-hour anatomical glow paired with weekly heat map
    val (recentPrimaryMuscles, recentSecondaryMuscles) = remember(workouts, dayEpoch) {
        val todayCal = DateUtils.todayCalendar()
        val recentDates = buildSet {
            add(DateUtils.localDateKey(todayCal))
            val yesterday = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
            add(DateUtils.localDateKey(yesterday))
        }
        val primary = mutableSetOf<MuscleGroup>()
        val secondary = mutableSetOf<MuscleGroup>()
        workouts.filter { it.date in recentDates }.forEach { log ->
            val matched = WorkoutCatalog.resolveMatch(log.exercise)
            primary.addAll(matched.variation.primaryOverride ?: matched.guide.primaryMuscles)
            secondary.addAll(matched.variation.secondaryOverride ?: matched.guide.secondaryMuscles)
        }
        primary.toList() to (secondary - primary).toList()
    }

    val isGenerating = aiWorkoutState is AiWorkoutState.Loading

    val trainViewStage = when {
        howToDoTarget != null -> 3
        showWorkoutHistory -> 2
        showWorkoutPlanner -> 4
        selectedTrainTab == 1 -> 1
        else -> 0
    }

    AnimatedContent(
        targetState = trainViewStage,
        transitionSpec = {
            if (targetState >= initialState) {
                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { (it * 0.28f).toInt() } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -(it * 0.16f).toInt() } + fadeOut(tween(160)))
            } else {
                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -(it * 0.28f).toInt() } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { (it * 0.16f).toInt() } + fadeOut(tween(160)))
            }
        },
        label = "train_navigation_slide"
    ) { stage ->
    if (stage == 3 && howToDoTarget != null) {
        val detailTarget = howToDoTarget!!
        ExerciseDetailScreen(
            target = detailTarget,
            bodyWeightKg = bodyWeightKg,
            isPro = isPro,
            backLabel = when {
                selectedTrainTab == 1 -> "Library"
                showWorkoutPlanner -> "Planner"
                else -> "Train"
            },
            onBack = { howToDoTarget = null },
            onOpenPaywall = onOpenPaywall,
            onSwapSplitExercise = onSwapSplitExercise,
            onStartAndLog = { guide, variation, chosenSets ->
                howToDoTarget = null
                activeTrySession = ActiveTrySession(
                    guide = guide,
                    initialVariation = variation,
                    initialSets = chosenSets.coerceIn(
                        WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                        WorkoutConstraints.MAX_SETS_PER_EXERCISE
                    ),
                    discipline = activeDiscipline
                )
            }
        )
    } else if (stage == 2) {
        WorkoutHistoryDrillDownContent(
            sessions = workoutSessions,
            weightUnit = weightUnit,
            onBack = { showWorkoutHistory = false },
            onLogFirstWorkout = { showLogSheet = true },
            onTryExercise = { workout ->
                val matched = WorkoutCatalog.resolveMatch(workout.exercise)
                activeTrySession = ActiveTrySession(
                    guide = matched.guide,
                    initialVariation = matched.variation,
                    customTitle = if (matched.exactMatch) null else workout.exercise,
                    initialSets = workout.sets,
                    initialReps = workout.reps,
                    initialWeightKg = workout.weight,
                    discipline = workout.discipline.ifBlank { activeDiscipline },
                    initialHoldSeconds = workout.holdSeconds
                )
            },
            onDeleteWorkout = onDeleteWorkout
        )
    } else if (stage == 1) {
        ExerciseLibraryTabContent(
            customExercises = customExercises,
            todayLoggedExerciseKeys = todayLoggedExerciseKeys,
            isPro = isPro,
            onBack = { selectedTrainTab = 0 },
            onOpenHowToDo = { target -> howToDoTarget = target },
            onQuickMarkDone = { guide, variation ->
                val key = TrainingIntelligence.normalizeExerciseKey(variation.fullName)
                val prior = recordIndex[key]
                val beatPr = onAddWorkout(
                    variation.fullName,
                    prior?.lastSets ?: guide.defaultSets,
                    prior?.lastReps ?: guide.defaultReps,
                    prior?.lastWeightKg ?: guide.defaultWeightKg,
                    activeDiscipline,
                    prior?.lastHoldSeconds?.takeIf { it > 0 } ?: variation.defaultHoldSeconds,
                    false
                )
                if (beatPr) haptics.milestone() else haptics.success()
            },
            onAddCustomExercise = onAddCustomExercise,
            onDeleteCustomExercise = onDeleteCustomExercise,
            onOpenPaywall = onOpenPaywall
        )
    } else if (stage == 4) {
        // DEDICATED WORKOUT PLANNER PAGE
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("train_planner_page"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            IosLargeTitleHeader(
                title = "Planner",
                backLabel = "Train",
                onBack = { showWorkoutPlanner = false },
                trailing = {
                    Surface(
                        onClick = {
                            haptics.tap()
                            if (isPro) {
                                showOnboardingWizard = true
                            } else {
                                onOpenPaywall("Personalized Weekly Split Builder")
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("train_edit_plan_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPro) Icons.Filled.Edit else Icons.Filled.Lock,
                                contentDescription = "Edit split plan",
                                tint = if (isPro) vc.muted else vc.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Setup",
                                style = MaterialTheme.typography.labelMedium,
                                color = vc.foreground
                            )
                        }
                    }
                }
            )

            // Weekly Split Schedule & Day-by-Day Variation Swapper
            PlannerWeeklyScheduleSection(
                profile = trainingProfile,
                todayKey = todayKey,
                isPro = isPro,
                onEditSplitPlan = { showOnboardingWizard = true },
                onSwapExercise = onSwapSplitExercise,
                onOpenHowToDo = { splitEx, dayNum, exIdx ->
                    val matched = WorkoutCatalog.resolveMatch(splitEx.name)
                    howToDoTarget = HowToDoTarget(
                        guide = matched.guide,
                        initialVariation = matched.variation,
                        splitDayNumber = dayNum,
                        splitExerciseIndex = exIdx,
                        splitSwapOption = splitEx.swapOption
                    )
                },
                onStartGuidedDay = { splitDay ->
                    onStartGuidedWorkout(
                        splitDay.dayTitle,
                        splitDay.dayNumber,
                        splitDay.discipline,
                        splitDay.exercises,
                        0,
                        true
                    )
                },
                onOpenPaywall = onOpenPaywall
            )

            // SESSION BUILDER (CALISTHENICS · HYPERTROPHY · STRENGTH)
            LumaBentoCard(
                accentHighlight = true,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.testTag("train_session_builder_top")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IosIconTile(
                        icon = Icons.Filled.AutoAwesome,
                        backgroundColor = vc.accent,
                        size = 40.dp,
                        iconSize = 19.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Session Builder",
                            style = MaterialTheme.typography.titleLarge,
                            color = vc.foreground
                        )
                        Text(
                            text = "${trainingProfile.preferredSplit} · ${trainingProfile.daysPerWeek}d/wk · ${trainingProfile.variationsPerSession} variations",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.tap()
                            showAiSheet = true
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("train_ai_options_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Customize session builder",
                            tint = vc.foreground
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TRAINING MODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted
                    )
                    SmartQuotaChip(
                        isPro = isPro,
                        remainingToday = remainingSmartUsesToday,
                        dailyAllowance = dailySmartAllowanceToday,
                        onUpgradeClick = { onOpenPaywall("Unlimited Session Builder") }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        TrainingDiscipline.CALISTHENICS to "Calisthenics",
                        TrainingDiscipline.HYPERTROPHY to "Hypertrophy",
                        TrainingDiscipline.STRENGTH to "Strength"
                    )
                    modes.forEach { (modeKey, modeLabel) ->
                        val chosen = activeDiscipline == modeKey
                        val modeColor = when (modeKey) {
                            TrainingDiscipline.CALISTHENICS -> vc.cyan
                            TrainingDiscipline.STRENGTH -> vc.accent
                            else -> vc.amber
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (chosen) modeColor.copy(alpha = 0.18f) else vc.surfaceField)
                                .border(
                                    BorderStroke(1.dp, if (chosen) modeColor else vc.border),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    haptics.select()
                                    if (isPro || chosen) {
                                        onSwitchDiscipline(modeKey)
                                    } else {
                                        onOpenPaywall("Calisthenics, Hypertrophy & Strength Modes")
                                    }
                                }
                                .testTag("train_mode_${modeLabel.lowercase()}")
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (!isPro && !chosen) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Pro mode",
                                        tint = vc.muted,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                                Text(
                                    text = modeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                    color = if (chosen) modeColor else vc.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    modeFocusOptions.forEach { option ->
                        TrainSelectableChip(
                            label = option,
                            selected = selectedFocus == option,
                            onClick = {
                                haptics.select()
                                selectedFocus = option
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "VARIATIONS / SESSION",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (3..8).forEach { count ->
                            val chosen = trainingProfile.variationsPerSession == count
                            Surface(
                                onClick = {
                                    haptics.select()
                                    onUpdateVariationsPerSession(count)
                                },
                                shape = CircleShape,
                                color = if (chosen) vc.accent else vc.surfaceField,
                                border = BorderStroke(1.dp, if (chosen) vc.accent else vc.border),
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("train_variations_$count")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                        color = if (chosen) vc.onAccent else vc.muted
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                PrimaryAccentButton(
                    text = if (isGenerating) "Building Session…" else "Build $selectedFocus Session",
                    icon = if (isGenerating) null else Icons.Filled.AutoAwesome,
                    enabled = !isGenerating,
                    onClick = {
                        haptics.select()
                        onGenerateWorkout(selectedFocus, selectedEquipment, selectedLevel, customNotes, activeDiscipline)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("train_generate_workout_button")
                )

                if (isGenerating) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = vc.accent
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Crafting $activeDiscipline session for your profile…",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                }
            }

            // BUILT SESSION RESULT WITH 1-TAP LIVELY FLOW LAUNCHER
            when (aiWorkoutState) {
                is AiWorkoutState.Error -> {
                    LumaBentoCard(
                        modifier = Modifier.testTag("train_ai_error_card"),
                        accentHighlight = true,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = vc.red,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Could Not Build Session",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = vc.dangerText
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = aiWorkoutState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.muted
                                )
                            }
                        }
                    }
                }
                is AiWorkoutState.Success -> {
                    val plan = aiWorkoutState.plan
                    val flowExercises = remember(plan) {
                        plan.exercises.map { ex ->
                            SplitExerciseItem(
                                name = ex.name,
                                sets = ex.sets.coerceIn(
                                    WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                                    WorkoutConstraints.MAX_SETS_PER_EXERCISE
                                ),
                                reps = ex.reps.coerceAtLeast(1),
                                holdSeconds = ex.holdSeconds.coerceAtLeast(0),
                                restSeconds = ex.restSeconds.coerceIn(20, 240),
                                cue = ex.notes
                            )
                        }
                    }
                    LumaBentoCard(
                        modifier = Modifier.testTag("train_suggested_plan_card"),
                        accentHighlight = true,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            PillBadge(
                                text = "${activeDiscipline.uppercase()} · ${plan.estimatedMinutes} MIN",
                                accentColor = vc.accent,
                                leadingIcon = Icons.Filled.AutoAwesome
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = plan.planTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = vc.foreground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = plan.focusSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            PrimaryAccentButton(
                                text = "Start Lively Flow (${plan.exercises.size} moves)",
                                icon = Icons.Filled.PlayArrow,
                                onClick = {
                                    haptics.select()
                                    onStartGuidedWorkout(
                                        plan.planTitle,
                                        1,
                                        activeDiscipline,
                                        flowExercises,
                                        0,
                                        false
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("train_start_ai_flow_button")
                            )
                        }

                        IosHairlineDivider(insetStart = 0.dp)

                        plan.exercises.forEachIndexed { idx, ex ->
                            key(ex.name, idx) {
                                val matched = remember(ex.name) { WorkoutCatalog.resolveMatch(ex.name) }
                                val isDoneToday = TrainingIntelligence.normalizeExerciseKey(ex.name) in todayLoggedExerciseKeys ||
                                    TrainingIntelligence.normalizeExerciseKey(matched.variation.fullName) in todayLoggedExerciseKeys
                                val tickMotion = rememberTactileTickMotion(
                                    checked = isDoneToday,
                                    dimmedAlpha = 0.65f,
                                    label = "train_ai_ex_$idx"
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics.select()
                                            onStartGuidedWorkout(
                                                plan.planTitle,
                                                1,
                                                activeDiscipline,
                                                flowExercises,
                                                idx,
                                                false
                                            )
                                        }
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${idx + 1}. ${ex.name}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDoneToday) vc.muted else vc.foreground
                                        )
                                        val detailPart = when {
                                            ex.holdSeconds > 0 -> "${ex.sets} × ${ex.holdSeconds}s hold"
                                            ex.suggestedWeightKg > 0.0 -> "${ex.sets} × ${ex.reps} · ${formatWeightFromKg(ex.suggestedWeightKg)}"
                                            else -> "${ex.sets} × ${ex.reps} · Bodyweight"
                                        }
                                        Text(
                                            text = "$detailPart · ${ex.restSeconds}s rest",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDoneToday) vc.green else vc.muted
                                        )
                                    }

                                    TactileTickBadge(
                                        checked = isDoneToday,
                                        motion = tickMotion,
                                        checkedContainerColor = vc.green,
                                        uncheckedContainerColor = vc.accentSoft,
                                        checkedBorderColor = vc.green,
                                        uncheckedBorderColor = vc.accent.copy(alpha = 0.45f),
                                        checkedIconTint = vc.onAccent,
                                        showCheckWhenUnchecked = true,
                                        uncheckedIconTint = vc.accent,
                                        badgeSize = 36.dp,
                                        haloContainerSize = 48.dp,
                                        iconSize = 18.dp,
                                        borderWidth = 1.dp,
                                        contentDescription = if (isDoneToday) "${ex.name} done" else "Mark ${ex.name} done",
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable {
                                                if (!isDoneToday) {
                                                    triggerTactileTickHaptic(
                                                        haptics = haptics,
                                                        platformHaptics = platformHaptics,
                                                        nowChecked = true
                                                    )
                                                    onLogGeneratedExercises(listOf(ex), activeDiscipline)
                                                }
                                            }
                                            .testTag("train_log_ai_exercise_$idx")
                                    )
                                }
                                if (idx < plan.exercises.lastIndex) {
                                    IosHairlineDivider(insetStart = 16.dp)
                                }
                            }
                        }

                        if (plan.exercises.isNotEmpty()) {
                            val debouncedCompleteAll = com.example.ui.components.rememberDebouncedAction(350L) {
                                haptics.success()
                                onLogGeneratedExercises(plan.exercises, activeDiscipline)
                            }
                            Box(modifier = Modifier.padding(14.dp)) {
                                IosSecondaryButton(
                                    text = "Mark All Done (${plan.exercises.size})",
                                    onClick = debouncedCompleteAll,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("train_log_all_ai_button")
                                )
                            }
                        }
                    }
                }
                else -> Unit
            }

            // Custom Workout & Body Profile quick controls inside Planner
            val hasFullBody = gender.isNotBlank() && ageYears in 13..100 && heightCm in 100.0..250.0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        haptics.select()
                        showCustomWorkoutSheet = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = vc.accentSoft,
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("planner_add_custom_workout_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Custom workout",
                            tint = readableAccentText(vc.accent, vc.isDark),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Custom",
                            style = MaterialTheme.typography.labelLarge,
                            color = readableAccentText(vc.accent, vc.isDark),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = {
                        haptics.tap()
                        showBodyWeightSheet = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (hasFullBody) vc.surfaceElevated else vc.surfaceField,
                    border = BorderStroke(1.dp, if (hasFullBody) vc.border else vc.accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("planner_body_weight_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonitorWeight,
                            contentDescription = "Body profile",
                            tint = if (hasFullBody) vc.accent else readableAccentText(vc.accent, vc.isDark),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (hasFullBody) {
                                formatCompactBodyChip(gender, ageYears, heightCm, bodyWeightKg, weightUnit)
                            } else {
                                "Gender · Age · Height · Weight"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.foreground,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    } else {
        // STAGE 0: MINIMAL TRAIN HUB
        val isSplitCompletedToday = isPro && trainingProfile.isTodaySplitCompleted(todayKey)
        val completedDayPlan = remember(trainingProfile, todayKey) {
            TrainingIntelligence.nextScheduledSplitDay(trainingProfile, todayKey)
        }
        val upcomingBonusDay = remember(trainingProfile) {
            TrainingIntelligence.upcomingBonusSplitDay(trainingProfile)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("train_minimal_hub"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IosLargeTitleHeader(
                title = "Train",
                trailing = {
                    Surface(
                        onClick = {
                            haptics.tap()
                            showLogSheet = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("train_toggle_form_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Quick Log",
                                tint = vc.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Log",
                                style = MaterialTheme.typography.labelLarge,
                                color = vc.foreground
                            )
                        }
                    }
                }
            )

            // LIVE MINIMIZED WORKOUT BAR (Keeps active session running intact across screens/apps)
            if (activeGuidedWorkout != null && activeGuidedWorkout.isMinimized) {
                ActiveWorkoutMinimizedBar(
                    session = activeGuidedWorkout,
                    onResume = { onMinimizeGuidedWorkout(false) },
                    onFinishEarly = onFinishGuidedWorkoutEarly
                )
            }

            // 1. TODAY'S WORKOUT — COLLAPSED COMPLETE BAR OR MINIMAL TAP-TO-EXPAND CARD
            if (isSplitCompletedToday) {
                CompletedWorkoutCollapsedBar(
                    completedDayTitle = completedDayPlan?.dayTitle ?: "Today's Workout",
                    todayLogs = todayLoggedWorkouts,
                    todayTotalSets = todayTotalSets,
                    todayCaloriesBurned = todayCaloriesBurned,
                    nextDayNumber = upcomingBonusDay?.dayNumber ?: 2,
                    nextDayTitle = upcomingBonusDay?.dayTitle ?: "Next Split Day",
                    onRequestBonusSession = { showBonusSessionDialog = true },
                    onShareCompletedWorkout = onShareCompletedWorkout
                )
            } else if (isPro && trainingProfile.weeklySplit.isNotEmpty()) {
                MinimalTodaySplitHubCard(
                    profile = trainingProfile,
                    todayKey = todayKey,
                    isRefiningPlan = isGeneratingSplitPlan,
                    recordIndex = recordIndex,
                    weightUnit = weightUnit,
                    todayLoggedExerciseKeys = todayLoggedExerciseKeys,
                    onStartGuidedDay = { dayPlan, startIdx ->
                        onStartGuidedWorkout(
                            dayPlan.dayTitle,
                            dayPlan.dayNumber,
                            dayPlan.discipline,
                            dayPlan.exercises,
                            startIdx,
                            true
                        )
                    },
                    onStartSingleExercise = { splitEx, dayDiscipline ->
                        val matched = WorkoutCatalog.resolveMatch(splitEx.name)
                        activeTrySession = ActiveTrySession(
                            guide = matched.guide,
                            initialVariation = matched.variation,
                            customTitle = if (matched.exactMatch) null else splitEx.name,
                            initialSets = splitEx.sets,
                            initialReps = splitEx.reps,
                            initialWeightKg = matched.guide.defaultWeightKg,
                            initialRestSeconds = splitEx.restSeconds,
                            discipline = dayDiscipline,
                            initialHoldSeconds = splitEx.holdSeconds.takeIf { it > 0 } ?: matched.variation.defaultHoldSeconds
                        )
                    },
                    onOpenHowToDo = { splitEx, dayNum, exIdx ->
                        val matched = WorkoutCatalog.resolveMatch(splitEx.name)
                        howToDoTarget = HowToDoTarget(
                            guide = matched.guide,
                            initialVariation = matched.variation,
                            splitDayNumber = dayNum,
                            splitExerciseIndex = exIdx,
                            splitSwapOption = splitEx.swapOption
                        )
                    },
                    onMarkExerciseDone = { splitEx, dayDiscipline ->
                        val matched = WorkoutCatalog.resolveMatch(splitEx.name)
                        val key = TrainingIntelligence.normalizeExerciseKey(splitEx.name)
                        if (key !in todayLoggedExerciseKeys) {
                            val prior = recordIndex[key]
                            val weightKg = prior?.lastWeightKg ?: matched.guide.defaultWeightKg
                            val holdSec = splitEx.holdSeconds.takeIf { it > 0 } ?: matched.variation.defaultHoldSeconds
                            val beatPr = onAddWorkout(
                                splitEx.name,
                                splitEx.sets,
                                splitEx.reps,
                                weightKg,
                                dayDiscipline,
                                holdSec,
                                false
                            )
                            if (beatPr) haptics.milestone() else haptics.success()

                            val todaySplit = TrainingIntelligence.nextScheduledSplitDay(trainingProfile, todayKey)
                            if (todaySplit != null && todaySplit.exercises.isNotEmpty()) {
                                val updatedKeys = todayLoggedExerciseKeys + key +
                                    TrainingIntelligence.normalizeExerciseKey(matched.variation.fullName)
                                val allDone = todaySplit.exercises.all { exItem ->
                                    TrainingIntelligence.normalizeExerciseKey(exItem.name) in updatedKeys
                                }
                                if (allDone) {
                                    onAdvanceSplitDay()
                                }
                            }
                        }
                    },
                    onSwapExercise = onSwapSplitExercise,
                    onCompleteDay = com.example.ui.components.rememberDebouncedAction(350L) {
                        onAdvanceSplitDay()
                    },
                    onOpenPlanner = { showWorkoutPlanner = true }
                )
            } else {
                // Non-Pro / Quick Builder Launch Card (Clean & Minimal)
                val builtPlan = (aiWorkoutState as? AiWorkoutState.Success)?.plan
                LumaBentoCard(
                    accentHighlight = true,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.testTag("train_quick_start_card")
                ) {
                    Text(
                        text = if (builtPlan != null) "READY TO TRAIN" else "TODAY'S WORKOUT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = readableAccentText(vc.accent, vc.isDark)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = builtPlan?.planTitle ?: "Build & Start Today's Session",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = builtPlan?.focusSummary
                            ?: "Open Planner to craft a $activeDiscipline workout or launch a guided set-by-set flow.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    if (builtPlan != null && builtPlan.exercises.isNotEmpty()) {
                        PrimaryAccentButton(
                            text = "Start Lively Flow (${builtPlan.exercises.size} moves)",
                            icon = Icons.Filled.PlayArrow,
                            onClick = {
                                haptics.select()
                                val items = builtPlan.exercises.map { ex ->
                                    SplitExerciseItem(
                                        name = ex.name,
                                        sets = ex.sets.coerceIn(
                                            WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                                            WorkoutConstraints.MAX_SETS_PER_EXERCISE
                                        ),
                                        reps = ex.reps.coerceAtLeast(1),
                                        holdSeconds = ex.holdSeconds.coerceAtLeast(0),
                                        restSeconds = ex.restSeconds.coerceIn(20, 240),
                                        cue = ex.notes
                                    )
                                }
                                onStartGuidedWorkout(builtPlan.planTitle, 1, activeDiscipline, items, 0, false)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        PrimaryAccentButton(
                            text = "Open Workout Planner",
                            icon = Icons.Filled.AutoAwesome,
                            onClick = {
                                haptics.select()
                                showWorkoutPlanner = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 2. DEDICATED PAGES GATEWAY: PLANNER & EXERCISE LIBRARY
            TrainHubQuickPagesRow(
                splitLabel = trainingProfile.preferredSplit,
                daysPerWeek = trainingProfile.daysPerWeek,
                onOpenPlanner = { showWorkoutPlanner = true },
                onOpenLibrary = { selectedTrainTab = 1 }
            )

            // 3. ACTIVE AD-HOC SESSION FINISH BAR (only when logged today & split not already collapsed complete)
            if (todayLoggedWorkouts.isNotEmpty() && !isSplitCompletedToday) {
                val activeSplitTitle = completedDayPlan?.dayTitle
                LumaBentoCard(
                    accentHighlight = false,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.testTag("train_active_session_bar")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IosIconTile(
                                icon = Icons.Filled.LocalFireDepartment,
                                backgroundColor = vc.accent,
                                size = 36.dp,
                                iconSize = 18.dp
                            )
                            Column {
                                Text(
                                    text = "Today · ~$todayCaloriesBurned kcal",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = vc.foreground,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${todayLoggedWorkouts.size} exercises · $todayTotalSets sets",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            onClick = {
                                haptics.milestone()
                                if (isPro && trainingProfile.weeklySplit.isNotEmpty()) {
                                    onAdvanceSplitDay()
                                } else {
                                    onFinishWorkoutSession(activeSplitTitle)
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = vc.accent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 44.dp)
                                .testTag("train_finish_workout_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = "Finish Workout",
                                    tint = vc.onAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Finish",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = vc.onAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 4. TAP-TO-EXPAND: RECOVERY & 48H MUSCLE HEAT
            val recoverySubtitle = if (recentPrimaryMuscles.isEmpty()) {
                "All muscles fresh · Tap to expand"
            } else {
                recentPrimaryMuscles.take(3).joinToString(" · ") { it.label }
            }
            TapToExpandCard(
                title = "Recovery & Muscle Heat",
                subtitle = recoverySubtitle,
                icon = Icons.Filled.SelfImprovement,
                iconTint = vc.green,
                trailingBadge = if (dailyReadiness != null && isPro) "${dailyReadiness.score}" else "${recentPrimaryMuscles.size} active",
                expanded = recoveryExpanded,
                onToggleExpand = { recoveryExpanded = !recoveryExpanded },
                headerTestTag = "train_recovery_expand_toggle",
                modifier = Modifier.testTag("train_muscle_recovery_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (dailyReadiness != null) {
                        val readinessTint = when {
                            dailyReadiness.score >= 84 -> vc.green
                            dailyReadiness.score >= 68 -> vc.cyan
                            dailyReadiness.score >= 52 -> vc.amber
                            else -> vc.rose
                        }
                        Surface(
                            onClick = {
                                haptics.select()
                                if (isPro) onOpenWellness() else onOpenPaywall("Smartwatch Biometric Readiness")
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = vc.surfaceField,
                            border = BorderStroke(1.dp, if (isPro) readinessTint.copy(alpha = 0.45f) else vc.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("train_readiness_pill")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isPro) "${dailyReadiness.band} · ${dailyReadiness.score}" else "Biometric Readiness",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = vc.foreground
                                )
                                if (isPro) {
                                    Text(
                                        text = dailyReadiness.guidance,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = readinessTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    ProBadgeChip()
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MuscleSilhouetteDiagram(
                                primaryMuscles = recentPrimaryMuscles,
                                secondaryMuscles = recentSecondaryMuscles,
                                forceBackView = false,
                                showViewLabel = true,
                                modifier = Modifier.size(width = 62.dp, height = 98.dp)
                            )
                            MuscleSilhouetteDiagram(
                                primaryMuscles = recentPrimaryMuscles,
                                secondaryMuscles = recentSecondaryMuscles,
                                forceBackView = true,
                                showViewLabel = true,
                                modifier = Modifier.size(width = 62.dp, height = 98.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "48H HEAT",
                                style = MaterialTheme.typography.labelSmall,
                                color = vc.muted
                            )
                            Text(
                                text = if (recentPrimaryMuscles.isEmpty()) "All Fresh" else "${recentPrimaryMuscles.size} Active",
                                style = MaterialTheme.typography.titleMedium,
                                color = vc.foreground,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (recentPrimaryMuscles.isEmpty()) {
                                    "Log a set to light muscles"
                                } else {
                                    recentPrimaryMuscles.take(3).joinToString(" · ") { it.label }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            PillBadge(
                                text = trainingProfile.preferredSplit.uppercase(),
                                accentColor = vc.green
                            )
                        }
                    }

                    if (isPro) {
                        WeeklyMuscleHeatMapCard(
                            heatMap = weeklyHeatMap,
                            modifier = Modifier.testTag("train_weekly_heat_map")
                        )
                    } else {
                        ProLockedFeatureCard(
                            title = "Weekly Muscle Heat Map",
                            subtitle = "Track 7-day muscle group volume and recovery balance across Push, Pull, Legs, Arms & Core.",
                            icon = Icons.Filled.AutoAwesome,
                            ctaLabel = "Unlock Weekly Heat Map",
                            onUnlockClick = { onOpenPaywall("Weekly Muscle Heat Map") },
                            modifier = Modifier.testTag("train_heat_map_locked_card")
                        )
                    }
                }
            }

            // 5. TAP-TO-EXPAND: HISTORY & TOOLS
            TapToExpandCard(
                title = "History & Tools",
                subtitle = "${workoutSessions.size} sessions · Custom log & body metrics",
                icon = Icons.Filled.History,
                iconTint = vc.amber,
                trailingBadge = "${workoutSessions.size}",
                expanded = historyToolsExpanded,
                onToggleExpand = { historyToolsExpanded = !historyToolsExpanded },
                headerTestTag = "train_history_tools_expand_toggle"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WorkoutHistoryMenuRow(
                        sessionCount = workoutSessions.size,
                        totalLoggedExercises = workouts.size,
                        latestSessionSummary = workoutSessions.firstOrNull(),
                        onClick = { showWorkoutHistory = true }
                    )

                    val hasFullBody = gender.isNotBlank() && ageYears in 13..100 && heightCm in 100.0..250.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                haptics.select()
                                showCustomWorkoutSheet = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = vc.accentSoft,
                            border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("train_add_custom_workout_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Custom workout",
                                    tint = readableAccentText(vc.accent, vc.isDark),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Custom",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = readableAccentText(vc.accent, vc.isDark),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                haptics.tap()
                                showBodyWeightSheet = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = vc.surfaceField,
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("train_body_weight_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonitorWeight,
                                    contentDescription = "Body profile",
                                    tint = vc.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (hasFullBody) {
                                        formatCompactBodyChip(gender, ageYears, heightCm, bodyWeightKg, weightUnit)
                                    } else {
                                        "Body Profile"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = vc.foreground,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    // LIVELY VIEWMODEL-BACKED GUIDED WORKOUT RUNNER SHEET
    if (activeGuidedWorkout != null && !activeGuidedWorkout.isMinimized) {
        LivelyGuidedWorkoutSheet(
            session = activeGuidedWorkout,
            recordIndex = recordIndex,
            weightUnit = weightUnit,
            onCompleteSet = onCompleteGuidedSet,
            onRestFinished = onGuidedRestFinished,
            onSkipRest = onSkipGuidedRest,
            onExtendRest = onExtendGuidedRest,
            onJumpToExercise = onJumpGuidedExercise,
            onMinimize = { onMinimizeGuidedWorkout(true) },
            onFinishEarly = onFinishGuidedWorkoutEarly,
            onCancelSession = onCancelGuidedWorkout
        )
    }

    // FROSTED GLASS BONUS SESSION CONFIRMATION POP-UP
    if (showBonusSessionDialog) {
        val completedPlan = TrainingIntelligence.nextScheduledSplitDay(trainingProfile, todayKey)
        val nextPlan = TrainingIntelligence.upcomingBonusSplitDay(trainingProfile)
        FrostedBonusSessionDialog(
            completedDayTitle = completedPlan?.dayTitle ?: "Today's Workout",
            nextDayNumber = nextPlan?.dayNumber ?: 2,
            nextDayTitle = nextPlan?.dayTitle ?: "Next Split Day",
            onStayRested = { showBonusSessionDialog = false },
            onConfirmBonusSession = {
                showBonusSessionDialog = false
                onUnlockBonusSession(true)
            }
        )
    }

    // GUIDED TRY & LOG SHEET WITH PR AUTO-FILL
    activeTrySession?.let { session ->
        TryAndLogExerciseSheet(
            session = session,
            recordIndex = recordIndex,
            weightUnit = weightUnit,
            onDismiss = { activeTrySession = null },
            onFinishAndLog = { loggedTitle, sets, reps, weightKg, discipline, holdSec, completedAllSets ->
                val beatPr = onAddWorkout(loggedTitle, sets, reps, weightKg, discipline, holdSec, completedAllSets)
                if (beatPr || completedAllSets) haptics.milestone() else haptics.success()
                activeTrySession = null
            }
        )
    }

    // CUSTOMIZE SESSION BUILDER SHEET
    if (showAiSheet) {
        IosBottomSheet(
            onDismissRequest = { showAiSheet = false },
            title = "Customize Session",
            subtitle = "Tailor equipment, level, and constraints"
        ) {
            Text(
                text = "EQUIPMENT",
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            IosSegmentedControl(
                options = workoutEquipmentOptions,
                selectedOption = selectedEquipment,
                onSelect = {
                    haptics.select()
                    selectedEquipment = it
                },
                testTagPrefix = "train_equip"
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "EXPERIENCE LEVEL",
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            IosSegmentedControl(
                options = workoutLevelOptions,
                selectedOption = selectedLevel,
                onSelect = {
                    haptics.select()
                    selectedLevel = it
                },
                testTagPrefix = "train_level"
            )

            Spacer(modifier = Modifier.height(16.dp))
            StyledTextField(
                value = customNotes,
                onValueChange = { customNotes = it },
                label = "Preferences or Constraints (Optional)",
                placeholder = "e.g. 30 min, rings, knee friendly",
                modifier = Modifier.testTag("train_ai_notes_input")
            )

            Spacer(modifier = Modifier.height(20.dp))
            PrimaryAccentButton(
                text = if (isGenerating) "Building…" else "Build $selectedFocus Session",
                icon = Icons.Filled.AutoAwesome,
                enabled = !isGenerating,
                onClick = {
                    haptics.select()
                    onGenerateWorkout(selectedFocus, selectedEquipment, selectedLevel, customNotes, activeDiscipline)
                    showAiSheet = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("train_generate_custom_button")
            )
        }
    }

    // MANUAL QUICK LOG SHEET WITH PR AUTO-FILL & DISCIPLINE SELECTOR
    if (showLogSheet) {
        val matchedPrior = recordIndex[TrainingIntelligence.normalizeExerciseKey(exercise)]
        IosBottomSheet(
            onDismissRequest = { showLogSheet = false },
            title = "Log Workout",
            subtitle = "Record sets, reps, weight or isometric hold"
        ) {
            IosSegmentedControl(
                options = listOf("Calisthenics", "Hypertrophy", "Strength"),
                selectedOption = when (logDiscipline) {
                    TrainingDiscipline.CALISTHENICS -> "Calisthenics"
                    TrainingDiscipline.STRENGTH -> "Strength"
                    else -> "Hypertrophy"
                },
                onSelect = { chosen ->
                    haptics.select()
                    logDiscipline = when (chosen) {
                        "Calisthenics" -> TrainingDiscipline.CALISTHENICS
                        "Strength" -> TrainingDiscipline.STRENGTH
                        else -> TrainingDiscipline.HYPERTROPHY
                    }
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
            StyledTextField(
                value = exercise,
                onValueChange = { exercise = it },
                label = "Exercise Name",
                placeholder = "e.g. Bench Press, Strict Pull-Up, L-Sit",
                modifier = Modifier.testTag("train_exercise_input")
            )

            if (matchedPrior != null) {
                Spacer(modifier = Modifier.height(8.dp))
                val fillLabel = when {
                    matchedPrior.lastHoldSeconds > 0 -> "Auto-fill last: ${matchedPrior.lastSets}×${matchedPrior.lastHoldSeconds}s"
                    matchedPrior.lastWeightKg > 0.0 -> "Auto-fill last: ${formatWeightFromKg(matchedPrior.lastWeightKg)} × ${matchedPrior.lastReps}"
                    else -> "Auto-fill last: ${matchedPrior.lastSets}×${matchedPrior.lastReps} reps"
                }
                Surface(
                    onClick = {
                        haptics.select()
                        manualSetsCount = matchedPrior.lastSets.coerceIn(
                            WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                            WorkoutConstraints.MAX_SETS_PER_EXERCISE
                        )
                        repsText = matchedPrior.lastReps.toString()
                        holdText = matchedPrior.lastHoldSeconds.toString()
                        val displayW = if (isLbs) {
                            kotlin.math.round(matchedPrior.lastWeightKg * 2.20462 * 10.0) / 10.0
                        } else {
                            matchedPrior.lastWeightKg
                        }
                        weightText = if (displayW % 1.0 == 0.0) displayW.toInt().toString() else displayW.toString()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.amber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, vc.amber.copy(alpha = 0.5f)),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = vc.amber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = fillLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.amber,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            SetCountStepperRow(
                setsCount = manualSetsCount,
                minSets = WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                maxSets = WorkoutConstraints.MAX_SETS_PER_EXERCISE,
                onSetsChange = { manualSetsCount = it },
                testTagPrefix = "train_manual_sets_stepper"
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StyledTextField(
                    value = repsText,
                    onValueChange = { repsText = sanitizeIntInput(it, maxDigits = 3) },
                    label = "Reps",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.95f)
                )
                StyledTextField(
                    value = weightText,
                    onValueChange = { weightText = sanitizeDecimalInput(it, maxWholeDigits = 4, maxFractionDigits = 1) },
                    label = "Weight ($weightUnit)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.15f)
                )
            }

            if (logDiscipline == TrainingDiscipline.CALISTHENICS) {
                Spacer(modifier = Modifier.height(10.dp))
                StyledTextField(
                    value = holdText,
                    onValueChange = { holdText = sanitizeIntInput(it, maxDigits = 4) },
                    label = "Isometric Hold Seconds (optional, e.g. 30 for L-Sit)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val parsedReps = repsText.toIntOrNull()
            val parsedWeight = if (weightText.isBlank()) 0.0 else weightText.toDoubleOrNull()
            val workoutValidationError = when {
                exercise.trim().isNotEmpty() && (parsedReps == null || parsedReps <= 0) ->
                    "Enter at least 1 rep."
                exercise.trim().isNotEmpty() && (parsedWeight == null || !parsedWeight.isFinite() || parsedWeight < 0.0) ->
                    "Enter a valid weight (0 for bodyweight)."
                else -> null
            }

            if (workoutValidationError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = workoutValidationError,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.dangerText,
                    modifier = Modifier.testTag("train_validation_error")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            PrimaryAccentButton(
                text = "Save Workout",
                enabled = exercise.trim().isNotEmpty() && workoutValidationError == null,
                onClick = {
                    val nowMs = SystemClock.elapsedRealtime()
                    if (nowMs - lastSaveWorkoutAtMs < 350L) return@PrimaryAccentButton
                    lastSaveWorkoutAtMs = nowMs
                    val rawWeight = (parsedWeight ?: 0.0).coerceIn(0.0, 2000.0)
                    val weightKg = if (isLbs) kotlin.math.round((rawWeight / 2.20462) * 10.0) / 10.0 else rawWeight
                    val beatPr = onAddWorkout(
                        exercise.trim(),
                        manualSetsCount.coerceIn(
                            WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                            WorkoutConstraints.MAX_SETS_PER_EXERCISE
                        ),
                        (parsedReps ?: 10).coerceIn(1, 500),
                        weightKg,
                        logDiscipline,
                        (holdText.toIntOrNull() ?: 0).coerceIn(0, 7200),
                        false
                    )
                    if (beatPr) haptics.milestone() else haptics.success()
                    exercise = ""
                    manualSetsCount = WorkoutConstraints.DEFAULT_RECOMMENDED_SETS
                    repsText = if (logDiscipline == TrainingDiscipline.STRENGTH) "5" else "10"
                    weightText = "0"
                    holdText = "0"
                    showLogSheet = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("train_save_button")
            )
        }
    }

    if (showCustomWorkoutSheet) {
        CustomWorkoutActivitySheet(
            bodyWeightKg = bodyWeightKg,
            weightUnit = weightUnit,
            onDismiss = { showCustomWorkoutSheet = false },
            onSaveCustomWorkout = { name, category, sets, reps, weightKg, durationMinutes, saveForReuse ->
                onLogCustomWorkoutActivity(name, category, sets, reps, weightKg, durationMinutes, saveForReuse)
            }
        )
    }

    if (showBodyWeightSheet) {
        BodyMetricsQuestionsSheet(
            currentGender = gender,
            currentAgeYears = ageYears,
            currentHeightCm = heightCm,
            currentWeightKg = bodyWeightKg,
            weightUnit = weightUnit,
            onDismiss = { showBodyWeightSheet = false },
            onSaveBodyMetrics = onUpdateBodyMetrics
        )
    }
}

@Composable
private fun TrainSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val selectedLabelColor = readableAccentText(vc.accent, vc.isDark)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) vc.accentSoft else vc.surfaceField,
        border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 44.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) selectedLabelColor else vc.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
