package com.example.ui.components

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExerciseRecordInfo
import com.example.data.SplitDayPlan
import com.example.data.SplitExerciseItem
import com.example.data.TrainingDiscipline
import com.example.data.TrainingIntelligence
import com.example.data.TrainingProfile
import com.example.data.WeeklyMuscleHeatMap
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.VeeryaTheme
import kotlin.math.roundToInt

private data class OnboardingOption(
    val value: String,
    val title: String,
    val subtitle: String
)

private data class OnboardingStepSpec(
    val number: Int,
    val question: String,
    val subtitle: String,
    val options: List<OnboardingOption>
)

@Composable
fun TrainOnboardingWizard(
    initialProfile: TrainingProfile,
    canCancel: Boolean,
    onCancel: () -> Unit,
    onComplete: (TrainingProfile) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    var stepIndex by remember { mutableIntStateOf(0) }
    var draft by remember(initialProfile) { mutableStateOf(initialProfile) }

    val steps = remember {
        listOf(
            OnboardingStepSpec(
                number = 1,
                question = "What is your main training style?",
                subtitle = "We tune reps, holds, rest timers, and PR metrics to match.",
                options = listOf(
                    OnboardingOption(TrainingDiscipline.CALISTHENICS, "Calisthenics", "Bodyweight skills, pull-ups, dips, isometric holds"),
                    OnboardingOption(TrainingDiscipline.HYPERTROPHY, "Hypertrophy", "Muscle growth, 8–15 rep volume & sculpted balance"),
                    OnboardingOption(TrainingDiscipline.STRENGTH, "Strength Training", "Heavy compounds, 3–6 reps & estimated 1RM PRs"),
                    OnboardingOption(TrainingDiscipline.HYBRID, "Hybrid", "Mix of barbell strength, hypertrophy & bodyweight")
                )
            ),
            OnboardingStepSpec(
                number = 2,
                question = "Which weekly split do you prefer?",
                subtitle = "Train remembers your split and arranges every session around it.",
                options = listOf(
                    OnboardingOption("Push / Pull / Legs", "Push / Pull / Legs", "Classic 3–6 day balanced movement split"),
                    OnboardingOption("Upper / Lower", "Upper / Lower", "High-frequency upper and lower body rotation"),
                    OnboardingOption("Full Body", "Full Body", "Hit all major muscle groups each session"),
                    OnboardingOption("Bro Split", "Body Part Split", "Dedicated focus days for chest, back, legs & arms"),
                    OnboardingOption("Skill + Strength", "Skill + Strength", "Calisthenics skill practice paired with strength work")
                )
            ),
            OnboardingStepSpec(
                number = 3,
                question = "How many days per week will you train?",
                subtitle = "Determines total weekly split days and muscle recovery rhythm.",
                options = listOf(
                    OnboardingOption("3", "3 Days / Week", "Efficient recovery with high-impact sessions"),
                    OnboardingOption("4", "4 Days / Week", "Sweet spot for strength, growth & recovery"),
                    OnboardingOption("5", "5 Days / Week", "High weekly volume with dedicated focus days"),
                    OnboardingOption("6", "6 Days / Week", "Athlete frequency with tight split rotation")
                )
            ),
            OnboardingStepSpec(
                number = 4,
                question = "What is your primary goal right now?",
                subtitle = "Guides exercise selection and progression targets.",
                options = listOf(
                    OnboardingOption("Build Strength", "Build Strength", "Increase top-end force and compound PRs"),
                    OnboardingOption("Muscle Hypertrophy", "Muscle Hypertrophy", "Maximize lean muscle size and symmetry"),
                    OnboardingOption("Bodyweight Mastery", "Bodyweight Mastery", "Unlock handstands, strict pull-ups & levers"),
                    OnboardingOption("Fat Loss & Recomp", "Fat Loss & Recomp", "High-density training to preserve lean mass")
                )
            ),
            OnboardingStepSpec(
                number = 5,
                question = "What is your current experience level?",
                subtitle = "Calibrates set volume and movement complexity.",
                options = listOf(
                    OnboardingOption("Beginner", "Beginner", "Building foundational form & consistent rhythm"),
                    OnboardingOption("Intermediate", "Intermediate", "Comfortable with core lifts & structured splits"),
                    OnboardingOption("Advanced", "Advanced", "Dialed-in technique, high volume & heavy loads")
                )
            ),
            OnboardingStepSpec(
                number = 6,
                question = "What equipment do you have access to?",
                subtitle = "Every prescribed movement will match your setup.",
                options = listOf(
                    OnboardingOption("Full Gym", "Full Gym", "Barbells, racks, cables, machines & dumbbells"),
                    OnboardingOption("Pull-Up Bar & Rings", "Calisthenics Bar & Rings", "Pull-up bar, dip bars, gymnastic rings & floor"),
                    OnboardingOption("Dumbbells Only", "Dumbbells Only", "Home or hotel adjustable dumbbells & bench"),
                    OnboardingOption("Bodyweight Only", "Bodyweight Only", "Zero equipment — pure floor & bodyweight mastery")
                )
            ),
            OnboardingStepSpec(
                number = 7,
                question = "How long is your ideal workout session?",
                subtitle = "Controls exercise count and rest pacing.",
                options = listOf(
                    OnboardingOption("30", "30 Minutes", "Fast, focused high-efficiency training"),
                    OnboardingOption("45", "45 Minutes", "Balanced core lifts plus targeted accessories"),
                    OnboardingOption("60", "60 Minutes", "Full working volume with solid rest intervals"),
                    OnboardingOption("75", "75+ Minutes", "Extended strength blocks & skill work")
                )
            ),
            OnboardingStepSpec(
                number = 8,
                question = "How many variations per session?",
                subtitle = "Sets the exact number of exercises built into every workout.",
                options = listOf(
                    OnboardingOption("3", "3 Variations", "Minimalist · heavy compound focus"),
                    OnboardingOption("4", "4 Variations", "Focused · core lifts + key accessory"),
                    OnboardingOption("5", "5 Variations", "Balanced · compounds + targeted isolation"),
                    OnboardingOption("6", "6 Variations", "High volume · complete muscle coverage"),
                    OnboardingOption("7", "7 Variations", "Extended · deep specialization & core"),
                    OnboardingOption("8", "8 Variations", "Full spectrum · maximum exercise variety")
                )
            ),
            OnboardingStepSpec(
                number = 9,
                question = "Any muscle group or skill you want prioritized?",
                subtitle = "Adds extra weekly emphasis where you want progress fastest.",
                options = listOf(
                    OnboardingOption("Balanced", "Balanced Physique", "Even emphasis across upper, lower & core"),
                    OnboardingOption("Chest & Arms", "Chest & Arms", "Extra pressing & arm hypertrophy volume"),
                    OnboardingOption("Back & Shoulders", "Back & Shoulders", "V-taper pull strength & boulder delts"),
                    OnboardingOption("Legs & Glutes", "Legs & Glutes", "Squat, hinge, and lower-body power"),
                    OnboardingOption("Core & Skills", "Core & Skills", "Hollow body, L-sit, handstand & trunk control")
                )
            ),
            OnboardingStepSpec(
                number = 10,
                question = "Any joint sensitivity we should protect?",
                subtitle = "Automatically swaps aggravating lifts for joint-friendly options.",
                options = listOf(
                    OnboardingOption("None", "No Restrictions", "All standard compound and skill movements open"),
                    OnboardingOption("Knees", "Knee Sensitive", "Prioritize hip-dominant & controlled lower-body moves"),
                    OnboardingOption("Lower Back", "Lower Back Sensitive", "Favor chest-supported pulls & braced variations"),
                    OnboardingOption("Shoulders / Wrists", "Shoulders / Wrists", "Neutral grips, landmine/floor presses & parallettes")
                )
            ),
            OnboardingStepSpec(
                number = 11,
                question = "How do you like to progress week to week?",
                subtitle = "Final step — powers your overload nudges during workouts.",
                options = listOf(
                    OnboardingOption("Add Weight Steadily", "Add Weight Steadily", "Small +2.5 kg jumps once target reps feel solid"),
                    OnboardingOption("Add Reps / Hold Time", "Add Reps or Hold Time", "Push extra reps or +5s holds before harder variations"),
                    OnboardingOption("Controlled Tempo", "Controlled Tempo", "Slower eccentrics, crisp pauses & strict form")
                )
            )
        )
    }

    val totalSteps = steps.size
    val currentStep = steps[stepIndex]
    val selectedValue = when (stepIndex) {
        0 -> draft.discipline
        1 -> draft.preferredSplit
        2 -> draft.daysPerWeek.toString()
        3 -> draft.primaryGoal
        4 -> draft.experienceLevel
        5 -> draft.equipment
        6 -> draft.sessionLengthMinutes.toString()
        7 -> draft.variationsPerSession.toString()
        8 -> draft.priorityFocus
        9 -> draft.jointSensitivity
        else -> draft.progressionStyle
    }

    fun applySelection(value: String) {
        draft = when (stepIndex) {
            0 -> draft.copy(discipline = value)
            1 -> draft.copy(preferredSplit = value)
            2 -> draft.copy(daysPerWeek = value.toIntOrNull() ?: 4)
            3 -> draft.copy(primaryGoal = value)
            4 -> draft.copy(experienceLevel = value)
            5 -> draft.copy(equipment = value)
            6 -> draft.copy(sessionLengthMinutes = value.toIntOrNull() ?: 45)
            7 -> draft.copy(variationsPerSession = (value.toIntOrNull() ?: 5).coerceIn(3, 8))
            8 -> draft.copy(priorityFocus = value)
            9 -> draft.copy(jointSensitivity = value)
            else -> draft.copy(progressionStyle = value)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("train_onboarding_wizard"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (stepIndex > 0) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            stepIndex -= 1
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(vc.surfaceField)
                            .border(BorderStroke(1.dp, vc.border), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous question",
                            tint = vc.foreground,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                PillBadge(
                    text = String.format("%02d / %02d", currentStep.number, totalSteps),
                    accentColor = vc.accent
                )
            }
            if (canCancel) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelLarge,
                    color = vc.muted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            haptics.tap()
                            onCancel()
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }

        LinearAccentProgress(
            progressFraction = (stepIndex + 1) / totalSteps.toFloat(),
            color = vc.accent,
            height = 6.dp
        )

        AnimatedContent(
            targetState = stepIndex,
            transitionSpec = {
                if (targetState >= initialState) {
                    (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 4 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 4 } + fadeOut())
                }
            },
            label = "train_onboarding_step"
        ) { idx ->
            val spec = steps[idx]
            LumaBentoCard(
                accentHighlight = true,
                contentPadding = PaddingValues(20.dp)
            ) {
                Text(
                    text = spec.question,
                    fontFamily = ClaudeSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    color = vc.foreground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
                Spacer(modifier = Modifier.height(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    spec.options.forEach { option ->
                        val isChosen = selectedValue == option.value
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isChosen) vc.accentSoft else vc.surfaceField)
                                .border(
                                    BorderStroke(1.2.dp, if (isChosen) vc.accent else vc.border),
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    haptics.select()
                                    applySelection(option.value)
                                }
                                .testTag("onboarding_q${spec.number}_${option.value.lowercase().replace(" ", "_")}")
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isChosen) vc.accent else vc.foreground
                                )
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.muted
                                )
                            }
                            if (isChosen) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(vc.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = vc.onAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        PrimaryAccentButton(
            text = if (stepIndex < totalSteps - 1) "Continue (${stepIndex + 1}/$totalSteps)" else "Build My Split Plan",
            icon = if (stepIndex == totalSteps - 1) Icons.Filled.AutoAwesome else null,
            onClick = {
                if (stepIndex < totalSteps - 1) {
                    haptics.tap()
                    stepIndex += 1
                } else {
                    haptics.milestone()
                    onComplete(draft)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("train_onboarding_next_button")
        )
    }
}

@Composable
fun SmartTodaySplitCard(
    profile: TrainingProfile,
    isRefiningPlan: Boolean,
    recordIndex: Map<String, ExerciseRecordInfo>,
    weightUnit: String,
    todayLoggedExerciseKeys: Set<String> = emptySet(),
    onStartExercise: (SplitExerciseItem, String) -> Unit,
    onOpenHowToDo: (SplitExerciseItem, Int, Int) -> Unit = { _, _, _ -> },
    onMarkExerciseDone: (SplitExerciseItem, String) -> Unit = { _, _ -> },
    onSwapExercise: (dayNumber: Int, exerciseIndex: Int) -> Unit,
    onCompleteDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    val days = profile.weeklySplit
    if (days.isEmpty()) return

    val defaultDayIndex = profile.lastCompletedSplitDay % days.size
    var selectedDayIndex by remember(profile.lastCompletedSplitDay, days.size) {
        mutableIntStateOf(defaultDayIndex)
    }
    val activeDay: SplitDayPlan = days.getOrElse(selectedDayIndex) { days.first() }
    val isLbs = weightUnit == "lbs"
    val completedTodayCount = activeDay.exercises.count { ex ->
        TrainingIntelligence.normalizeExerciseKey(ex.name) in todayLoggedExerciseKeys
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeading(
            title = "Smart Today",
            trailing = "Day ${activeDay.dayNumber} · $completedTodayCount/${activeDay.exercises.size}"
        )

        // Split Day Selector Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            days.forEachIndexed { idx, day ->
                val isSelected = idx == selectedDayIndex
                val isNextUp = idx == defaultDayIndex
                Box(
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isSelected) vc.accentSoft else vc.surfaceField)
                        .border(
                            BorderStroke(1.dp, if (isSelected) vc.accent else vc.border),
                            RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            haptics.select()
                            selectedDayIndex = idx
                        }
                        .testTag("split_day_pill_${day.dayNumber}")
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isNextUp) "Day ${day.dayNumber} · Up Next" else "Day ${day.dayNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) vc.accent else vc.muted
                    )
                }
            }
        }

        LumaBentoCard(
            accentHighlight = true,
            contentPadding = PaddingValues(0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillBadge(
                        text = activeDay.discipline.uppercase(),
                        accentColor = when (activeDay.discipline) {
                            TrainingDiscipline.CALISTHENICS -> vc.cyan
                            TrainingDiscipline.STRENGTH -> vc.accent
                            else -> vc.amber
                        }
                    )
                    Text(
                        text = "${activeDay.estimatedMinutes} min",
                        style = MaterialTheme.typography.labelLarge,
                        color = vc.muted
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = activeDay.dayTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground
                )
                if (activeDay.focusMuscles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = activeDay.focusMuscles.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }
                if (isRefiningPlan) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = vc.accent
                        )
                        Text(
                            text = "Fine-tuning personalized split details…",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.accent
                        )
                    }
                }
            }

            IosHairlineDivider(insetStart = 0.dp)

            activeDay.exercises.forEachIndexed { idx, ex ->
                key(activeDay.dayNumber, ex.name, idx) {
                    val normalizedKey = TrainingIntelligence.normalizeExerciseKey(ex.name)
                    val isDoneToday = normalizedKey in todayLoggedExerciseKeys
                    val tickMotion = rememberTactileTickMotion(
                        checked = isDoneToday,
                        dimmedAlpha = 0.65f,
                        label = "split_ex_${activeDay.dayNumber}_$idx"
                    )
                    val history = recordIndex[normalizedKey]
                    val prescription = if (ex.holdSeconds > 0) {
                        "${ex.sets} × ${ex.holdSeconds}s hold"
                    } else {
                        "${ex.sets} × ${ex.reps} reps"
                    }
                    val prCompact = history?.let {
                        when {
                            it.bestHoldSeconds > 0 -> "PR ${it.bestHoldSeconds}s"
                            it.bestWeightKg > 0.0 -> {
                                val prVal = if (isLbs) (it.bestWeightKg * 2.20462).roundToInt() else it.bestWeightKg.roundToInt()
                                "PR $prVal $weightUnit"
                            }
                            else -> "PR ${it.bestBodyweightReps} reps"
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = tickMotion.rowScale
                                scaleY = tickMotion.rowScale
                            }
                            .clickable {
                                haptics.select()
                                onStartExercise(ex, activeDay.discipline)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer { alpha = tickMotion.contentAlpha },
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = ex.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDoneToday) vc.muted else vc.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (prCompact != null) "$prescription · $prCompact" else prescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDoneToday) vc.green else vc.muted.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = {
                                    haptics.select()
                                    onOpenHowToDo(ex, activeDay.dayNumber, idx)
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = vc.surfaceField,
                                border = BorderStroke(1.dp, vc.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("split_howto_ex_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = "How to do ${ex.name}",
                                        tint = vc.muted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "How to do",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vc.foreground
                                    )
                                }
                            }

                            TactileTickBadge(
                                checked = isDoneToday,
                                motion = tickMotion,
                                checkedContainerColor = vc.green,
                                uncheckedContainerColor = vc.accentSoft,
                                checkedBorderColor = vc.green,
                                uncheckedBorderColor = vc.accent.copy(alpha = 0.55f),
                                checkedIconTint = Color.White,
                                showCheckWhenUnchecked = true,
                                uncheckedIconTint = vc.accent,
                                badgeSize = 38.dp,
                                haloContainerSize = 48.dp,
                                iconSize = 18.dp,
                                borderWidth = 1.2.dp,
                                contentDescription = if (isDoneToday) "${ex.name} done" else "Mark ${ex.name} done",
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        if (!isDoneToday) {
                                            triggerTactileTickHaptic(
                                                haptics = haptics,
                                                platformHaptics = platformHaptics,
                                                nowChecked = true,
                                                isMilestone = (completedTodayCount + 1) >= activeDay.exercises.size
                                            )
                                            onMarkExerciseDone(ex, activeDay.discipline)
                                        } else {
                                            haptics.select()
                                            onStartExercise(ex, activeDay.discipline)
                                        }
                                    }
                                    .testTag("split_done_ex_$idx")
                            )
                        }
                    }
                    if (idx < activeDay.exercises.lastIndex) {
                        IosHairlineDivider(insetStart = 16.dp)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrimaryAccentButton(
                    text = "Start Today's Session",
                    icon = Icons.Filled.PlayArrow,
                    onClick = {
                        haptics.select()
                        activeDay.exercises.firstOrNull()?.let { firstEx ->
                            onStartExercise(firstEx, activeDay.discipline)
                        }
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("smart_today_start_button")
                )
                IosSecondaryButton(
                    text = "Done Day",
                    onClick = {
                        haptics.milestone()
                        onCompleteDay()
                    },
                    modifier = Modifier
                        .weight(0.8f)
                        .heightIn(min = 52.dp)
                        .testTag("smart_today_complete_day_button")
                )
            }
        }
    }
}

@Composable
fun WeeklyMuscleHeatMapCard(
    heatMap: WeeklyMuscleHeatMap,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val trainedDaysCount = heatMap.days.count { it.trained }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeading(
            title = "Weekly Muscle Heat Map",
            trailing = "$trainedDaysCount/7 days"
        )
        LumaBentoCard(contentPadding = PaddingValues(16.dp)) {
            // Monday - Sunday Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                heatMap.days.forEach { day ->
                    val bgColor = when {
                        day.trained -> vc.accent
                        day.isToday -> vc.accentSoft
                        else -> vc.surfaceField
                    }
                    val borderColor = when {
                        day.isToday -> vc.accent
                        day.trained -> vc.accent
                        else -> vc.border
                    }
                    val textColor = when {
                        day.trained -> vc.onAccent
                        day.isToday -> vc.accent
                        else -> vc.muted
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(12.dp))
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = day.dayLabel.take(3).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Text(
                            text = if (day.trained) "${day.sessionCount}" else "·",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "MUSCLE RECOVERY STATUS",
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted
            )
            Spacer(modifier = Modifier.height(8.dp))

            // 6-Muscle Recovery Grid (3x2)
            heatMap.muscles.chunked(3).forEachIndexed { rowIdx, rowMuscles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowMuscles.forEach { item ->
                        val statusColor: Color = when (item.status) {
                            "Trained Today" -> vc.accent
                            "Recovering" -> vc.amber
                            "Primed" -> vc.cyan
                            else -> vc.green
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(statusColor.copy(alpha = 0.12f))
                                .border(BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = item.muscle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = vc.foreground,
                                maxLines = 1
                            )
                            Text(
                                text = item.status,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.sessionsThisWeek}× wk",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = vc.muted
                            )
                        }
                    }
                }
                if (rowIdx == 0) Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
