package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import com.example.ai.GeneratedExercise
import com.example.data.CustomExerciseItem
import com.example.data.DailyReadiness
import com.example.data.DateUtils
import com.example.data.MuscleGroup
import com.example.data.TrainingDiscipline
import com.example.data.TrainingIntelligence
import com.example.data.TrainingProfile
import com.example.data.WorkoutCatalog
import com.example.data.WorkoutLog
import com.example.ui.components.ActiveTrySession
import com.example.ui.components.ExerciseLibraryTabContent
import com.example.ui.components.ExerciseMotionCanvas
import com.example.ui.components.HowToDoExerciseSheet
import com.example.ui.components.HowToDoTarget
import com.example.ui.components.IosBottomSheet
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosIconTile
import com.example.ui.components.IosLargeTitleHeader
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
import com.example.ui.components.SmartQuotaChip
import com.example.ui.components.SmartTodaySplitCard
import com.example.ui.components.StyledTextField
import com.example.ui.components.TrainOnboardingWizard
import com.example.ui.components.TryAndLogExerciseSheet
import com.example.ui.components.WeeklyMuscleHeatMapCard
import com.example.ui.components.WorkoutHistoryDrillDownContent
import com.example.ui.components.WorkoutHistoryMenuRow
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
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
    weightUnit: String = "kg",
    dailyReadiness: DailyReadiness? = null,
    onOpenWellness: () -> Unit = {},
    onCompleteOnboarding: (TrainingProfile) -> Unit,
    onSwitchDiscipline: (String) -> Unit,
    onUpdateVariationsPerSession: (Int) -> Unit = {},
    onAdvanceSplitDay: () -> Unit,
    onSwapSplitExercise: (dayNumber: Int, exerciseIndex: Int) -> Unit,
    onGenerateWorkout: (focus: String, equipment: String, level: String, customNotes: String, discipline: String) -> Unit,
    onLogGeneratedExercises: (List<GeneratedExercise>, String) -> Unit,
    onAddWorkout: (exercise: String, sets: Int, reps: Int, weight: Double, discipline: String, holdSeconds: Int, completedAllSets: Boolean) -> Boolean,
    onDeleteWorkout: (String) -> Unit,
    customExercises: List<CustomExerciseItem> = emptyList(),
    onAddCustomExercise: (CustomExerciseItem) -> Unit = {},
    onDeleteCustomExercise: (String) -> Unit = {},
    isPro: Boolean = false,
    remainingSmartUsesToday: Int = 3,
    dailySmartAllowanceToday: Int = 3,
    onOpenPaywall: (String?) -> Unit = {}
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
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
    var setsText by remember { mutableStateOf("3") }
    var repsText by remember { mutableStateOf(if (activeDiscipline == TrainingDiscipline.STRENGTH) "5" else "10") }
    var weightText by remember { mutableStateOf("0") }
    var holdText by remember { mutableStateOf("0") }
    var logDiscipline by remember(activeDiscipline) { mutableStateOf(activeDiscipline) }
    var showLogSheet by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }

    var selectedTrainTab by remember { mutableStateOf(0) } // 0 = Today's Split, 1 = Exercise Library
    var showWorkoutHistory by remember { mutableStateOf(false) }
    var activeTrySession by remember { mutableStateOf<ActiveTrySession?>(null) }
    var howToDoTarget by remember { mutableStateOf<HowToDoTarget?>(null) }

    BackHandler(enabled = showWorkoutHistory) {
        showWorkoutHistory = false
    }

    val workoutSessions = remember(workouts, trainingProfile) {
        TrainingIntelligence.groupWorkoutsIntoSessions(workouts, trainingProfile)
    }

    val todayKey = remember { DateUtils.localDateKey() }
    val todayLoggedExerciseKeys = remember(workouts, todayKey) {
        workouts
            .filter { it.date == todayKey }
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
    val weeklyHeatMap = remember(workouts) {
        TrainingIntelligence.buildWeeklyMuscleHeatMap(workouts)
    }

    // 48-hour anatomical glow paired with weekly heat map
    val (recentPrimaryMuscles, recentSecondaryMuscles) = remember(workouts) {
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

    if (showWorkoutHistory) {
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
    } else {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosLargeTitleHeader(
            title = "Train",
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                                text = "Edit Plan",
                                style = MaterialTheme.typography.labelMedium,
                                color = vc.foreground
                            )
                        }
                    }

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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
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
            }
        )

        IosSegmentedControl(
            options = listOf("Today's Split", "Exercise Library"),
            selectedOption = if (selectedTrainTab == 1) "Exercise Library" else "Today's Split",
            onSelect = { chosen ->
                haptics.select()
                selectedTrainTab = if (chosen == "Exercise Library") 1 else 0
            },
            testTagPrefix = "train_top_tab"
        )

        if (selectedTrainTab == 1) {
            ExerciseLibraryTabContent(
                customExercises = customExercises,
                todayLoggedExerciseKeys = todayLoggedExerciseKeys,
                isPro = isPro,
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
        } else {
        // LIVE READINESS PILL (Links smartwatch recovery straight into today's session intensity)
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
                shape = RoundedCornerShape(999.dp),
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, if (isPro) readinessTint.copy(alpha = 0.45f) else vc.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag("train_readiness_pill")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isPro) readinessTint else vc.accent)
                        )
                        Text(
                            text = if (isPro) "${dailyReadiness.band} · ${dailyReadiness.score}" else "Readiness",
                            style = MaterialTheme.typography.titleSmall,
                            color = vc.foreground
                        )
                    }
                    if (isPro) {
                        Text(
                            text = dailyReadiness.guidance,
                            style = MaterialTheme.typography.labelMedium,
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

        // 1. SESSION BUILDER AT THE TOP (WITH CALISTHENICS · HYPERTROPHY · STRENGTH MODE SWITCHER)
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
                    size = 42.dp,
                    iconSize = 20.dp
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

        // BUILT SESSION RESULT (IF GENERATED)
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialSectionHeader(
                        title = "Built Session",
                        kicker = "SMART PROGRAMMING",
                        accentColor = vc.accent,
                        trailing = "${plan.estimatedMinutes} min"
                    )
                    LumaBentoCard(
                        modifier = Modifier.testTag("train_suggested_plan_card"),
                        accentHighlight = true,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            PillBadge(
                                text = activeDiscipline.uppercase(),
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
                        }

                        IosHairlineDivider(insetStart = 0.dp)

                        plan.exercises.forEachIndexed { idx, ex ->
                            val matched = remember(ex.name) {
                                WorkoutCatalog.resolveMatch(ex.name)
                            }
                            val activePrimary = matched.variation.primaryOverride ?: matched.guide.primaryMuscles
                            val activeSecondary = matched.variation.secondaryOverride ?: matched.guide.secondaryMuscles
                            val isDoneToday = TrainingIntelligence.normalizeExerciseKey(ex.name) in todayLoggedExerciseKeys ||
                                TrainingIntelligence.normalizeExerciseKey(matched.variation.fullName) in todayLoggedExerciseKeys

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 70.dp)
                                    .clickable {
                                        haptics.select()
                                        activeTrySession = ActiveTrySession(
                                            guide = matched.guide,
                                            initialVariation = matched.variation,
                                            customTitle = if (matched.exactMatch) null else ex.name,
                                            initialSets = ex.sets.coerceAtLeast(1),
                                            initialReps = ex.reps.coerceAtLeast(1),
                                            initialWeightKg = ex.suggestedWeightKg.coerceAtLeast(0.0),
                                            initialRestSeconds = ex.restSeconds.coerceIn(20, 240),
                                            discipline = activeDiscipline,
                                            initialHoldSeconds = ex.holdSeconds.coerceAtLeast(matched.variation.defaultHoldSeconds)
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MuscleSilhouetteDiagram(
                                    primaryMuscles = activePrimary,
                                    secondaryMuscles = activeSecondary,
                                    showViewLabel = false,
                                    modifier = Modifier.size(width = 44.dp, height = 60.dp)
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${ex.name}",
                                        style = MaterialTheme.typography.titleMedium,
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
                                        color = if (isDoneToday) vc.green else vc.accent
                                    )
                                    if (ex.notes.isNotBlank()) {
                                        Text(
                                            text = ex.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = vc.muted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        if (!isDoneToday) {
                                            haptics.success()
                                            onLogGeneratedExercises(listOf(ex), activeDiscipline)
                                        } else {
                                            haptics.tap()
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(44.dp)
                                        .testTag("train_log_ai_exercise_$idx"),
                                    shape = CircleShape,
                                    color = if (isDoneToday) vc.green else vc.accentSoft,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDoneToday) vc.green else vc.accent.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = if (isDoneToday) "${ex.name} done" else "Mark ${ex.name} done",
                                            tint = if (isDoneToday) vc.onAccent else vc.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            if (idx < plan.exercises.lastIndex) {
                                IosHairlineDivider(insetStart = 66.dp)
                            }
                        }

                        if (plan.exercises.isNotEmpty()) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                PrimaryAccentButton(
                                    text = "Complete All (${plan.exercises.size})",
                                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                                    onClick = {
                                        haptics.success()
                                        onLogGeneratedExercises(plan.exercises, activeDiscipline)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("train_log_all_ai_button")
                                )
                            }
                        }
                    }
                }
            }
            else -> Unit
        }

        // 2. SMART TODAY CARD (PERSONALIZED SPLIT — VEERYA PRO)
        if (isPro) {
            SmartTodaySplitCard(
                profile = trainingProfile,
                isRefiningPlan = isGeneratingSplitPlan,
                recordIndex = recordIndex,
                weightUnit = weightUnit,
                todayLoggedExerciseKeys = todayLoggedExerciseKeys,
                onStartExercise = { splitEx, dayDiscipline ->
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

                        val splitDays = trainingProfile.weeklySplit
                        val todaySplit = if (splitDays.isNotEmpty()) {
                            splitDays[trainingProfile.lastCompletedSplitDay % splitDays.size]
                        } else null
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
                onSwapExercise = onSwapSplitExercise,
                onCompleteDay = onAdvanceSplitDay,
                modifier = Modifier.testTag("train_smart_today_card")
            )
        } else {
            ProLockedFeatureCard(
                title = "Personalized Weekly Splits",
                subtitle = "Unlock 10-question Calisthenics, Hypertrophy & Strength split plans with PR auto-fill and smart exercise swaps.",
                icon = Icons.Filled.FitnessCenter,
                ctaLabel = "Unlock Split Plans",
                onUnlockClick = { onOpenPaywall("Calisthenics, Hypertrophy & Strength Splits") },
                modifier = Modifier.testTag("train_split_locked_card")
            )
        }

        // 3. WEEKLY MUSCLE HEAT MAP (VEERYA PRO) + 48H ANATOMICAL GLOW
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

        LumaBentoCard(
            accentHighlight = recentPrimaryMuscles.isNotEmpty(),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.testTag("train_muscle_recovery_card")
        ) {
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
                        text = "48H ANATOMY HEAT-GLOW",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted
                    )
                    Text(
                        text = if (recentPrimaryMuscles.isEmpty()) "All Muscles Fresh" else "${recentPrimaryMuscles.size} Groups Active",
                        style = MaterialTheme.typography.titleMedium,
                        color = vc.foreground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (recentPrimaryMuscles.isEmpty()) {
                            "Start a session above to light up real-time anatomical tracking."
                        } else {
                            "Trained: ${recentPrimaryMuscles.take(3).joinToString { it.label }}"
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
        }

        // 4. COMPACT WORKOUT HISTORY DRILL-DOWN ROW
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorialSectionHeader(
                title = "Workout History",
                kicker = "TRAINING LOG",
                accentColor = vc.accent,
                trailing = "${workoutSessions.size} sessions"
            )
            WorkoutHistoryMenuRow(
                sessionCount = workoutSessions.size,
                totalLoggedExercises = workouts.size,
                latestSessionSummary = workoutSessions.firstOrNull(),
                onClick = { showWorkoutHistory = true }
            )
        }
        }
    }
    }

    // HOW TO DO MODAL SHEET (Live Equipment Animation + 3 Cues + 1 Mistake + Variation Swaps)
    howToDoTarget?.let { target ->
        HowToDoExerciseSheet(
            target = target,
            isPro = isPro,
            onDismiss = { howToDoTarget = null },
            onOpenPaywall = onOpenPaywall,
            onSwapSplitExercise = onSwapSplitExercise,
            onStartAndLog = { guide, variation ->
                howToDoTarget = null
                activeTrySession = ActiveTrySession(
                    guide = guide,
                    initialVariation = variation,
                    discipline = activeDiscipline
                )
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
                        setsText = matchedPrior.lastSets.toString()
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
                    border = BorderStroke(1.dp, vc.amber.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StyledTextField(
                    value = setsText,
                    onValueChange = { setsText = it.filter { ch -> ch.isDigit() } },
                    label = "Sets",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.9f)
                )
                StyledTextField(
                    value = repsText,
                    onValueChange = { repsText = it.filter { ch -> ch.isDigit() } },
                    label = "Reps",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.9f)
                )
                StyledTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = "Weight ($weightUnit)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.2f)
                )
            }

            if (logDiscipline == TrainingDiscipline.CALISTHENICS) {
                Spacer(modifier = Modifier.height(10.dp))
                StyledTextField(
                    value = holdText,
                    onValueChange = { holdText = it.filter { ch -> ch.isDigit() } },
                    label = "Isometric Hold Seconds (optional, e.g. 30 for L-Sit)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            PrimaryAccentButton(
                text = "Save Workout",
                enabled = exercise.trim().isNotEmpty(),
                onClick = {
                    val rawWeight = weightText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val weightKg = if (isLbs) kotlin.math.round((rawWeight / 2.20462) * 10.0) / 10.0 else rawWeight
                    val beatPr = onAddWorkout(
                        exercise.trim(),
                        setsText.toIntOrNull()?.coerceAtLeast(1) ?: 3,
                        repsText.toIntOrNull()?.coerceAtLeast(1) ?: 10,
                        weightKg,
                        logDiscipline,
                        holdText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        false
                    )
                    if (beatPr) haptics.milestone() else haptics.success()
                    exercise = ""
                    setsText = "3"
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
}

@Composable
private fun TrainSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) vc.accentSoft else vc.surfaceField,
        border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) vc.accent else vc.muted,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
