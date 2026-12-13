package com.example.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TrainCatalog36
import com.example.domain.BlueprintExerciseSpec
import com.example.domain.ProgramBlueprint
import com.example.domain.ProgressionEngine
import com.example.domain.SessionWizardAnswers
import com.example.domain.WizardActivityLevel
import com.example.domain.WizardEquipment
import com.example.domain.WizardGoal
import com.example.domain.WizardJointGuardrail
import com.example.domain.WizardPriorityFocus
import com.example.domain.WizardSplit
import com.example.domain.WizardTimeBudget
import com.example.domain.WizardTrainingAge
import com.example.domain.WizardWarmUpRestStyle
import com.example.ui.theme.VeeryaTheme
import java.util.Locale

private data class WizardOptionItem(
    val key: String,
    val title: String,
    val subtitle: String? = null
)

/**
 * Full-screen 10-question witty Program Wizard + Customizable Blueprint Summary.
 * Strictly bound to VeeryaTheme.colors (zero hardcoded hex colors).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionBuilderScreen(
    answers: SessionWizardAnswers,
    stepIndex: Int, // 0..9 = 10 questions, 10 = blueprint summary
    draftBlueprint: ProgramBlueprint?,
    onUpdateAnswers: ((SessionWizardAnswers) -> SessionWizardAnswers) -> Unit,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onUpdateBlueprintName: (String) -> Unit,
    onUpdateBlueprintExercise: (
        slotId: String,
        displayName: String?,
        setCount: Int?,
        minReps: Int?,
        maxReps: Int?,
        restSeconds: Int?,
        includeSetOneWarmUp: Boolean?
    ) -> Unit,
    onActivateProgram: () -> Unit
) {
    BackHandler { onPreviousStep() }
    val vc = VeeryaTheme.colors
    var variationSwapTarget by remember { mutableStateOf<BlueprintExerciseSpec?>(null) }

    val progressTarget = if (stepIndex >= 10) 1f else ((stepIndex + 1) / 10f).coerceIn(0.1f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(260),
        label = "wizard_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        // Top Bar with Back Arrow + 01 / 10 Counter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousStep,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("wizard_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Previous wizard step",
                    tint = vc.foreground
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border)
            ) {
                Text(
                    text = if (stepIndex < 10) {
                        String.format(Locale.US, "%02d / 10", stepIndex + 1)
                    } else {
                        "BLUEPRINT READY"
                    },
                    color = vc.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.width(48.dp))
        }

        // Animated Progress Bar
        LinearProgressIndicator(
            progress = { animatedProgress },
            color = vc.accent,
            trackColor = vc.surfaceField,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .testTag("wizard_progress_bar")
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Slide-transitioning full-screen question or Blueprint Summary
        AnimatedContent(
            targetState = stepIndex,
            transitionSpec = {
                if (targetState >= initialState) {
                    (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(220)) { -it / 3 } + fadeOut(tween(160)))
                } else {
                    (slideInHorizontally(tween(260)) { -it / 3 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(160)))
                }
            },
            modifier = Modifier.weight(1f),
            label = "wizard_step_content"
        ) { currentStep ->
            if (currentStep < 10) {
                WizardQuestionPage(
                    stepIndex = currentStep,
                    answers = answers,
                    onSelectOption = { selectedKey ->
                        onUpdateAnswers { prev ->
                            when (currentStep) {
                                0 -> prev.copy(goalKey = selectedKey)
                                1 -> prev.copy(splitKey = selectedKey)
                                2 -> prev.copy(activityLevelKey = selectedKey)
                                3 -> prev.copy(daysPerWeek = selectedKey.toIntOrNull() ?: 4)
                                4 -> prev.copy(equipmentKey = selectedKey)
                                5 -> prev.copy(timeBudgetKey = selectedKey)
                                6 -> prev.copy(trainingAgeKey = selectedKey)
                                7 -> prev.copy(priorityFocusKey = selectedKey)
                                8 -> prev.copy(jointGuardrailKey = selectedKey)
                                9 -> prev.copy(warmUpRestStyleKey = selectedKey)
                                else -> prev
                            }
                        }
                        onNextStep()
                    }
                )
            } else if (draftBlueprint != null) {
                BlueprintSummaryPage(
                    blueprint = draftBlueprint,
                    onUpdateName = onUpdateBlueprintName,
                    onUpdateExercise = onUpdateBlueprintExercise,
                    onOpenVariationSwap = { variationSwapTarget = it }
                )
            }
        }

        // Bottom CTA
        if (stepIndex < 10) {
            Button(
                onClick = onNextStep,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = vc.accent,
                    contentColor = vc.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .height(54.dp)
                    .testTag("wizard_continue_button")
            ) {
                Text(
                    text = if (stepIndex == 9) "Build My Blueprint" else "Continue",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Next step",
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            Button(
                onClick = onActivateProgram,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = vc.accent,
                    contentColor = vc.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .height(54.dp)
                    .testTag("wizard_activate_program_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Activate training program",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Activate Program",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    val swapSpec = variationSwapTarget
    if (swapSpec != null) {
        val catalog = TrainCatalog36.byId(swapSpec.baseExerciseId) ?: TrainCatalog36.findByName(swapSpec.displayName)
        val options = remember(swapSpec.slotId, swapSpec.displayName) {
            val sameMuscle = catalog?.let { TrainCatalog36.sameMuscleVariations(it) }.orEmpty()
            (listOfNotNull(catalog?.name) + sameMuscle).distinct()
        }
        ModalBottomSheet(
            onDismissRequest = { variationSwapTarget = null },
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
                    text = "Customize Variation",
                    color = vc.foreground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Updates this movement in your new program blueprint.",
                    color = vc.muted,
                    fontSize = 12.sp
                )
                options.forEach { variant ->
                    val selected = variant.equals(swapSpec.displayName, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) vc.accentSoft else vc.surfaceField,
                        border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onUpdateBlueprintExercise(swapSpec.slotId, variant, null, null, null, null, null)
                                variationSwapTarget = null
                            }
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
                                color = if (selected) vc.accent else vc.foreground,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected variation",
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
}

@Composable
private fun WizardQuestionPage(
    stepIndex: Int,
    answers: SessionWizardAnswers,
    onSelectOption: (String) -> Unit
) {
    val vc = VeeryaTheme.colors
    val (eyebrow, prompt, selectedKey, options) = remember(stepIndex, answers) {
        when (stepIndex) {
            0 -> Quad(
                "PRIMARY GOAL",
                "What are we sculpting today?",
                answers.goalKey,
                WizardGoal.entries.map { WizardOptionItem(it.key, it.label, it.subtitle) }
            )
            1 -> Quad(
                "SPLIT & TRAINING STYLE",
                "Pick your battle formation.",
                answers.splitKey,
                WizardSplit.entries.map { WizardOptionItem(it.key, it.label, it.subtitle) }
            )
            2 -> Quad(
                "DAILY ACTIVITY LEVEL",
                "Outside the gym, how much do you actually move?",
                answers.activityLevelKey,
                WizardActivityLevel.entries.map { WizardOptionItem(it.key, it.label, it.subtitle) }
            )
            3 -> Quad(
                "WEEKLY COMMITMENT",
                "How many days a week will you actually show up?",
                answers.daysPerWeek.toString(),
                listOf(
                    WizardOptionItem("3", "3 Days", "High-impact full-body / PPL rotation"),
                    WizardOptionItem("4", "4 Days", "Optimal stimulus & recovery rhythm"),
                    WizardOptionItem("5", "5 Days", "Upper / Lower / PPL hypertrophy drive"),
                    WizardOptionItem("6", "6 Days", "Twice-weekly high-frequency mastery")
                )
            )
            4 -> Quad(
                "EQUIPMENT ARSENAL",
                "What iron do you have access to?",
                answers.equipmentKey,
                WizardEquipment.entries.map { WizardOptionItem(it.key, it.label, it.subtitle) }
            )
            5 -> Quad(
                "SESSION TIME BUDGET",
                "How long before life calls you back?",
                answers.timeBudgetKey,
                WizardTimeBudget.entries.map {
                    WizardOptionItem(it.key, it.label, "${it.movementCount} focused movements")
                }
            )
            6 -> Quad(
                "TRAINING AGE",
                "Be honest—how long have you been moving weight?",
                answers.trainingAgeKey,
                WizardTrainingAge.entries.map { WizardOptionItem(it.key, it.label, it.subtitle) }
            )
            7 -> Quad(
                "PRIORITY FOCUS AREA",
                "Any muscle group begging for extra attention?",
                answers.priorityFocusKey,
                WizardPriorityFocus.entries.map { WizardOptionItem(it.key, it.label) }
            )
            8 -> Quad(
                "JOINT GUARDRAILS",
                "Any cranky joints we should respect?",
                answers.jointGuardrailKey,
                WizardJointGuardrail.entries.map { WizardOptionItem(it.key, it.label) }
            )
            else -> Quad(
                "WARM-UP & REST STYLE",
                "How do you like to pace your sets?",
                answers.warmUpRestStyleKey,
                WizardWarmUpRestStyle.entries.map { WizardOptionItem(it.key, it.label, it.subtitle) }
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Column(
                modifier = Modifier.padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = eyebrow,
                    color = vc.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = prompt,
                    color = vc.foreground,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 32.sp
                )
            }
        }

        items(options, key = { it.key }) { option ->
            val isSelected = option.key == selectedKey
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) vc.accentSoft else vc.surfaceElevated,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) vc.accent else vc.border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectOption(option.key) }
                    .testTag("wizard_option_${option.key}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = option.title,
                            color = if (isSelected) vc.accent else vc.foreground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!option.subtitle.isNullOrBlank()) {
                            Text(
                                text = option.subtitle,
                                color = vc.muted,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) vc.accent else vc.surfaceField,
                        border = BorderStroke(1.dp, if (isSelected) vc.accent else vc.border),
                        modifier = Modifier.size(28.dp)
                    ) {
                        if (isSelected) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected option",
                                    tint = vc.onAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlueprintSummaryPage(
    blueprint: ProgramBlueprint,
    onUpdateName: (String) -> Unit,
    onUpdateExercise: (
        slotId: String,
        displayName: String?,
        setCount: Int?,
        minReps: Int?,
        maxReps: Int?,
        restSeconds: Int?,
        includeSetOneWarmUp: Boolean?
    ) -> Unit,
    onOpenVariationSwap: (BlueprintExerciseSpec) -> Unit
) {
    val vc = VeeryaTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "CUSTOMIZABLE BLUEPRINT",
                    color = vc.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Tune Your Program",
                    color = vc.foreground,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedTextField(
                    value = blueprint.name,
                    onValueChange = onUpdateName,
                    label = { Text("Program Name", color = vc.muted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = vc.accent,
                        unfocusedBorderColor = vc.border,
                        focusedTextColor = vc.foreground,
                        unfocusedTextColor = vc.foreground,
                        focusedContainerColor = vc.surfaceField,
                        unfocusedContainerColor = vc.surfaceField,
                        cursorColor = vc.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("blueprint_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlueprintStatPill(
                        label = "${blueprint.daysPerWeek}d / wk",
                        modifier = Modifier.weight(1f)
                    )
                    BlueprintStatPill(
                        label = if (blueprint.isHiitMode) "${blueprint.hiitWorkSeconds}s/${blueprint.hiitRestSeconds}s HIIT"
                        else "${blueprint.sessionMinutes} mins",
                        modifier = Modifier.weight(1f)
                    )
                    BlueprintStatPill(
                        label = "${blueprint.exercises.size} moves",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        items(blueprint.exercises, key = { it.slotId }) { spec ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.displayName,
                                color = vc.foreground,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${spec.minReps}–${spec.maxReps} reps · Rest ${spec.restSeconds}s",
                                color = vc.muted,
                                fontSize = 12.sp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vc.surfaceField,
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onOpenVariationSwap(spec) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Change variation",
                                    tint = vc.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Swap",
                                    color = vc.foreground,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Set count stepper (strictly 3..6) + Rest timer stepper + Set 1 Warm-Up toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Sets (3-6)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MiniStepButton(
                                icon = Icons.Rounded.Remove,
                                contentDescription = "Decrease sets",
                                enabled = spec.setCount > ProgressionEngine.MIN_WORKING_SETS,
                                onClick = {
                                    onUpdateExercise(spec.slotId, null, spec.setCount - 1, null, null, null, null)
                                }
                            )
                            Text(
                                text = "${spec.setCount} sets",
                                color = vc.foreground,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            MiniStepButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "Increase sets",
                                enabled = spec.setCount < ProgressionEngine.MAX_WORKING_SETS,
                                onClick = {
                                    onUpdateExercise(spec.slotId, null, spec.setCount + 1, null, null, null, null)
                                }
                            )
                        }

                        // Rest timer stepper
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MiniStepButton(
                                icon = Icons.Rounded.Remove,
                                contentDescription = "Decrease rest timer",
                                enabled = spec.restSeconds > 20,
                                onClick = {
                                    onUpdateExercise(spec.slotId, null, null, null, null, spec.restSeconds - 15, null)
                                }
                            )
                            Text(
                                text = "${spec.restSeconds}s",
                                color = vc.muted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            MiniStepButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "Increase rest timer",
                                enabled = spec.restSeconds < 210,
                                onClick = {
                                    onUpdateExercise(spec.slotId, null, null, null, null, spec.restSeconds + 15, null)
                                }
                            )
                        }

                        // Set 1 Warm-Up (W) badge toggle
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (spec.includeSetOneWarmUp) vc.accentSoft else vc.surfaceField,
                            border = BorderStroke(1.dp, if (spec.includeSetOneWarmUp) vc.accent else vc.border),
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    onUpdateExercise(spec.slotId, null, null, null, null, null, !spec.includeSetOneWarmUp)
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = "W",
                                    color = if (spec.includeSetOneWarmUp) vc.accent else vc.muted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlueprintStatPill(label: String, modifier: Modifier = Modifier) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = vc.surfaceField,
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)
        ) {
            Text(
                text = label,
                color = vc.foreground,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniStepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = CircleShape,
        color = vc.surfaceField,
        border = BorderStroke(1.dp, vc.border),
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) vc.foreground else vc.muted.copy(alpha = 0.35f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
