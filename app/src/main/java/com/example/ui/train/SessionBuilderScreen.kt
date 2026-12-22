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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TrainCatalog36
import com.example.domain.BlueprintExerciseSpec
import com.example.domain.ProgramBlueprint
import com.example.domain.ProgressionEngine
import com.example.domain.SessionProgramBuilder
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
import com.example.ui.components.LumaBentoCard
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import java.util.Locale
import kotlin.math.roundToInt

private const val TOTAL_WIZARD_QUESTIONS = 11

private data class WizardOptionItem(
    val key: String,
    val title: String,
    val subtitle: String? = null
)

/**
 * Full-screen 11-question witty Program Wizard + Customizable Blueprint Summary.
 * Includes dedicated Step 6 (index 5): Variations Per Session (4-8), Primary vs. Lighter
 * muscle movement ratio (smart split presets + custom steppers), and Primary (3-6) vs.
 * Secondary (2-6) working set allocation.
 * Strictly bound to VeeryaTheme.colors (zero hardcoded hex colors).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionBuilderScreen(
    answers: SessionWizardAnswers,
    stepIndex: Int, // 0..10 = 11 questions, 11 = blueprint summary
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

    val progressTarget = if (stepIndex >= TOTAL_WIZARD_QUESTIONS) {
        1f
    } else {
        ((stepIndex + 1) / TOTAL_WIZARD_QUESTIONS.toFloat()).coerceIn(0.08f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(260),
        label = "wizard_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp)
    ) {
        // Top Bar with Back Arrow + 01 / 11 Counter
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
                color = vc.surfaceGlass,
                border = BorderStroke(1.dp, vc.border)
            ) {
                Text(
                    text = if (stepIndex < TOTAL_WIZARD_QUESTIONS) {
                        String.format(Locale.US, "%02d / %02d", stepIndex + 1, TOTAL_WIZARD_QUESTIONS)
                    } else {
                        "BLUEPRINT READY"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.accent,
                    fontWeight = FontWeight.Bold,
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
            when {
                currentStep == 5 -> {
                    WizardVariationsAllocationPage(
                        answers = answers,
                        onUpdateAnswers = onUpdateAnswers
                    )
                }
                currentStep < TOTAL_WIZARD_QUESTIONS -> {
                    WizardQuestionPage(
                        stepIndex = currentStep,
                        answers = answers,
                        onSelectOption = { selectedKey ->
                            onUpdateAnswers { prev ->
                                when (currentStep) {
                                    0 -> prev.copy(goalKey = selectedKey)
                                    1 -> {
                                        val split = WizardSplit.fromKey(selectedKey)
                                        val (recPriSets, recSecSets) = SessionProgramBuilder.recommendedSetSplit(split)
                                        if (prev.variationAllocationMode == "custom") {
                                            prev.copy(splitKey = selectedKey)
                                        } else {
                                            prev.copy(
                                                splitKey = selectedKey,
                                                primarySetCount = recPriSets,
                                                secondarySetCount = recSecSets
                                            )
                                        }
                                    }
                                    2 -> prev.copy(activityLevelKey = selectedKey)
                                    3 -> prev.copy(daysPerWeek = selectedKey.toIntOrNull() ?: 4)
                                    4 -> prev.copy(equipmentKey = selectedKey)
                                    6 -> prev.copy(timeBudgetKey = selectedKey)
                                    7 -> prev.copy(trainingAgeKey = selectedKey)
                                    8 -> prev.copy(priorityFocusKey = selectedKey)
                                    9 -> prev.copy(jointGuardrailKey = selectedKey)
                                    10 -> prev.copy(warmUpRestStyleKey = selectedKey)
                                    else -> prev
                                }
                            }
                            onNextStep()
                        }
                    )
                }
                draftBlueprint != null -> {
                    BlueprintSummaryPage(
                        blueprint = draftBlueprint,
                        onUpdateName = onUpdateBlueprintName,
                        onUpdateExercise = onUpdateBlueprintExercise,
                        onOpenVariationSwap = { variationSwapTarget = it }
                    )
                }
            }
        }

        // Bottom CTA
        if (stepIndex < TOTAL_WIZARD_QUESTIONS) {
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
                    text = if (stepIndex == TOTAL_WIZARD_QUESTIONS - 1) "Build My Blueprint" else "Continue",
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

/**
 * Interactive Step 6 (index 5):
 * Lets the user pick how many variations they want in one session (4-8, e.g., 6 or 7),
 * how variations divide between Main (Primary) vs. Lighter (Secondary) muscles via split-aware
 * presets or full Custom steppers, and how sets allocate to Primary (3-6) vs. Secondary (2-6).
 */
@Composable
private fun WizardVariationsAllocationPage(
    answers: SessionWizardAnswers,
    onUpdateAnswers: ((SessionWizardAnswers) -> SessionWizardAnswers) -> Unit
) {
    val vc = VeeryaTheme.colors
    val split = remember(answers.splitKey) { WizardSplit.fromKey(answers.splitKey) }
    val (primaryRoleLabel, secondaryRoleLabel) = remember(split) {
        SessionProgramBuilder.splitRoleLabels(split)
    }

    val total = answers.variationsPerSession.coerceIn(
        SessionProgramBuilder.MIN_VARIATIONS,
        SessionProgramBuilder.MAX_VARIATIONS
    )
    val safePrimary = answers.primaryVariationCount.coerceIn(1, total - 1)
    val safeSecondary = (total - safePrimary).coerceAtLeast(1)

    val presets = remember(total) {
        val (recP, recS) = SessionProgramBuilder.recommendedVariationSplit(total)
        val altP = if (recP > 2 && recP - 1 >= 1) recP - 1 else (recP + 1).coerceAtMost(total - 1)
        val altS = total - altP
        listOf(
            Triple("smart_balanced", "$recP Main + $recS Lighter", "Recommended ${split.label} base"),
            Triple("smart_even", "$altP Main + $altS Lighter", "More lighter-muscle / accessory focus")
        ).distinctBy { it.second }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "SESSION VARIATIONS & SPLIT",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "How many variations per session, and how should they split?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = vc.foreground,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 1. Total Variations Selector (4..8)
        item {
            LumaBentoCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Variations Per Session",
                            style = MaterialTheme.typography.titleMedium,
                            color = vc.foreground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$total movements",
                            style = MaterialTheme.typography.titleSmall,
                            color = vc.accent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (SessionProgramBuilder.MIN_VARIATIONS..SessionProgramBuilder.MAX_VARIATIONS).forEach { count ->
                            val selected = count == total
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) vc.accent else vc.surfaceField,
                                border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        val (recP, recS) = SessionProgramBuilder.recommendedVariationSplit(count)
                                        onUpdateAnswers { prev ->
                                            prev.copy(
                                                variationsPerSession = count,
                                                primaryVariationCount = recP,
                                                secondaryVariationCount = recS
                                            )
                                        }
                                    }
                                    .testTag("wizard_variation_count_$count")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$count",
                                        color = if (selected) vc.onAccent else vc.foreground,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Main vs. Lighter Muscle Movement Split (Smart Presets + Custom Steppers)
        item {
            LumaBentoCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Main vs. Lighter Muscle Allocation",
                        style = MaterialTheme.typography.titleMedium,
                        color = vc.foreground,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEachIndexed { idx, (_, title, _) ->
                            val (presetP, presetS) = if (idx == 0) {
                                SessionProgramBuilder.recommendedVariationSplit(total)
                            } else {
                                val (recP, _) = SessionProgramBuilder.recommendedVariationSplit(total)
                                val altP = if (recP > 2 && recP - 1 >= 1) recP - 1 else (recP + 1).coerceAtMost(total - 1)
                                altP to (total - altP)
                            }
                            val isSelected = answers.variationAllocationMode != "custom" &&
                                safePrimary == presetP && safeSecondary == presetS
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) vc.accentSoft else vc.surfaceField,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) vc.accent else vc.border
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onUpdateAnswers { prev ->
                                            prev.copy(
                                                variationAllocationMode = "smart",
                                                primaryVariationCount = presetP,
                                                secondaryVariationCount = presetS
                                            )
                                        }
                                    }
                                    .testTag("wizard_ratio_preset_$idx")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = title,
                                        color = if (isSelected) vc.accent else vc.foreground,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        val isCustom = answers.variationAllocationMode == "custom"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCustom) vc.accentSoft else vc.surfaceField,
                            border = BorderStroke(
                                width = if (isCustom) 1.5.dp else 1.dp,
                                color = if (isCustom) vc.accent else vc.border
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onUpdateAnswers { prev -> prev.copy(variationAllocationMode = "custom") }
                                }
                                .testTag("wizard_ratio_custom")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = "Custom",
                                    color = if (isCustom) vc.accent else vc.foreground,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Live Steppers for Main vs. Lighter Variation Count
                    AllocationStepperRow(
                        title = primaryRoleLabel,
                        subtitle = "Primary heavy focus",
                        valueLabel = "$safePrimary moves",
                        canDecrement = safePrimary > 1,
                        canIncrement = safePrimary < total - 1,
                        onDecrement = {
                            val nextP = (safePrimary - 1).coerceAtLeast(1)
                            onUpdateAnswers { prev ->
                                prev.copy(
                                    variationAllocationMode = "custom",
                                    primaryVariationCount = nextP,
                                    secondaryVariationCount = total - nextP
                                )
                            }
                        },
                        onIncrement = {
                            val nextP = (safePrimary + 1).coerceAtMost(total - 1)
                            onUpdateAnswers { prev ->
                                prev.copy(
                                    variationAllocationMode = "custom",
                                    primaryVariationCount = nextP,
                                    secondaryVariationCount = total - nextP
                                )
                            }
                        },
                        testTagPrefix = "wizard_primary_moves"
                    )

                    AllocationStepperRow(
                        title = secondaryRoleLabel,
                        subtitle = "Secondary / lighter muscle focus",
                        valueLabel = "$safeSecondary moves",
                        canDecrement = safeSecondary > 1,
                        canIncrement = safeSecondary < total - 1,
                        onDecrement = {
                            val nextS = (safeSecondary - 1).coerceAtLeast(1)
                            onUpdateAnswers { prev ->
                                prev.copy(
                                    variationAllocationMode = "custom",
                                    primaryVariationCount = total - nextS,
                                    secondaryVariationCount = nextS
                                )
                            }
                        },
                        onIncrement = {
                            val nextS = (safeSecondary + 1).coerceAtMost(total - 1)
                            onUpdateAnswers { prev ->
                                prev.copy(
                                    variationAllocationMode = "custom",
                                    primaryVariationCount = total - nextS,
                                    secondaryVariationCount = nextS
                                )
                            }
                        },
                        testTagPrefix = "wizard_secondary_moves"
                    )
                }
            }
        }

        // 3. Sets Per Muscle Role (Primary 3-6, Secondary 2-6)
        item {
            LumaBentoCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Working Sets Per Muscle Role",
                        style = MaterialTheme.typography.titleMedium,
                        color = vc.foreground,
                        fontWeight = FontWeight.Bold
                    )

                    AllocationStepperRow(
                        title = "Primary Muscle Sets",
                        subtitle = "Main lifts (3–6 sets)",
                        valueLabel = "${answers.primarySetCount} sets",
                        canDecrement = answers.primarySetCount > ProgressionEngine.MIN_WORKING_SETS,
                        canIncrement = answers.primarySetCount < ProgressionEngine.MAX_WORKING_SETS,
                        onDecrement = {
                            onUpdateAnswers { prev ->
                                prev.copy(
                                    primarySetCount = ProgressionEngine.clampSetCountForRole(
                                        prev.primarySetCount - 1,
                                        isPrimaryMuscle = true
                                    )
                                )
                            }
                        },
                        onIncrement = {
                            onUpdateAnswers { prev ->
                                prev.copy(
                                    primarySetCount = ProgressionEngine.clampSetCountForRole(
                                        prev.primarySetCount + 1,
                                        isPrimaryMuscle = true
                                    )
                                )
                            }
                        },
                        testTagPrefix = "wizard_primary_sets"
                    )

                    AllocationStepperRow(
                        title = "Secondary / Lighter Sets",
                        subtitle = "Accessories & lighter muscles (2–6 sets)",
                        valueLabel = "${answers.secondarySetCount} sets",
                        canDecrement = answers.secondarySetCount > ProgressionEngine.MIN_SECONDARY_SETS,
                        canIncrement = answers.secondarySetCount < ProgressionEngine.MAX_WORKING_SETS,
                        onDecrement = {
                            onUpdateAnswers { prev ->
                                prev.copy(
                                    secondarySetCount = ProgressionEngine.clampSetCountForRole(
                                        prev.secondarySetCount - 1,
                                        isPrimaryMuscle = false
                                    )
                                )
                            }
                        },
                        onIncrement = {
                            onUpdateAnswers { prev ->
                                prev.copy(
                                    secondarySetCount = ProgressionEngine.clampSetCountForRole(
                                        prev.secondarySetCount + 1,
                                        isPrimaryMuscle = false
                                    )
                                )
                            }
                        },
                        testTagPrefix = "wizard_secondary_sets"
                    )

                    // Live Split Summary Preview + Animated Proportion Bar
                    val primaryVolume = (safePrimary * answers.primarySetCount).coerceAtLeast(1)
                    val secondaryVolume = (safeSecondary * answers.secondarySetCount).coerceAtLeast(0)
                    val totalSetsPlanned = primaryVolume + secondaryVolume
                    val primaryShare by animateFloatAsState(
                        targetValue = (primaryVolume.toFloat() / totalSetsPlanned.toFloat()).coerceIn(0.15f, 0.85f),
                        animationSpec = tween(durationMillis = 320),
                        label = "wizard_primary_volume_share"
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.38f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wizard_allocation_live_summary")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${split.label}: $safePrimary Main × ${answers.primarySetCount} · $safeSecondary Lighter × ${answers.secondarySetCount}",
                                    color = vc.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$totalSetsPlanned sets",
                                    color = vc.foreground,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(vc.surfaceElevated),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(primaryShare)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(vc.accent)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight((1f - primaryShare).coerceAtLeast(0.05f))
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(vc.muted.copy(alpha = 0.45f))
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
private fun AllocationStepperRow(
    title: String,
    subtitle: String,
    valueLabel: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(vc.surfaceField)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(
                text = title,
                color = vc.foreground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = vc.muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            MiniStepButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Decrease $title",
                enabled = canDecrement,
                onClick = {
                    haptics.select()
                    onDecrement()
                },
                modifier = Modifier.testTag("${testTagPrefix}_dec")
            )
            Text(
                text = valueLabel,
                color = vc.foreground,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            MiniStepButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Increase $title",
                enabled = canIncrement,
                onClick = {
                    haptics.select()
                    onIncrement()
                },
                modifier = Modifier.testTag("${testTagPrefix}_inc")
            )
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
    val haptics = LocalVeeryaHaptics.current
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
                    WizardOptionItem("4", "4 Days", "Optimal Upper / Lower recovery rhythm"),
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
            6 -> Quad(
                "SESSION TIME BUDGET",
                "How long before life calls you back?",
                answers.timeBudgetKey,
                WizardTimeBudget.entries.map {
                    WizardOptionItem(it.key, it.label, "Calibrates session pacing & rest rhythm")
                }
            )
            7 -> Quad(
                "TRAINING AGE",
                "Be honest—how long have you been moving weight?",
                answers.trainingAgeKey,
                WizardTrainingAge.entries.map { WizardOptionItem(it.key, it.label, it.subtitle) }
            )
            8 -> Quad(
                "PRIORITY FOCUS AREA",
                "Any muscle group begging for extra attention?",
                answers.priorityFocusKey,
                WizardPriorityFocus.entries.map { WizardOptionItem(it.key, it.label) }
            )
            9 -> Quad(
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
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.headlineMedium,
                    color = vc.foreground,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        items(options, key = { it.key }) { option ->
            val isSelected = option.key == selectedKey
            LumaBentoCard(
                cornerRadius = 18.dp,
                accentHighlight = isSelected,
                onClick = {
                    haptics.select()
                    onSelectOption(option.key)
                },
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wizard_option_${option.key}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isSelected) vc.accent else vc.foreground,
                            fontWeight = FontWeight.Bold
                        )
                        if (!option.subtitle.isNullOrBlank()) {
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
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
    val haptics = LocalVeeryaHaptics.current
    val primaryCount = blueprint.exercises.count { it.isPrimaryMuscle }
    val secondaryCount = blueprint.exercises.size - primaryCount
    val totalWorkingSets = blueprint.exercises.sumOf { it.setCount }
    val estMinutes = ((blueprint.exercises.sumOf { it.setCount * (40 + it.restSeconds) }) / 60f)
        .roundToInt()
        .coerceAtLeast(10)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "CUSTOMIZABLE BLUEPRINT",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tune Your Program",
                    style = MaterialTheme.typography.headlineMedium,
                    color = vc.foreground,
                    fontWeight = FontWeight.Bold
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
                        focusedContainerColor = vc.surfaceGlass,
                        unfocusedContainerColor = vc.surfaceGlass,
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
                        label = "${blueprint.daysPerWeek}d/wk · ${primaryCount}M/${secondaryCount}L",
                        modifier = Modifier.weight(1.25f)
                    )
                    BlueprintStatPill(
                        label = "$totalWorkingSets sets",
                        modifier = Modifier.weight(0.85f)
                    )
                    BlueprintStatPill(
                        label = "~${estMinutes}m",
                        modifier = Modifier.weight(0.75f)
                    )
                }
            }
        }

        items(blueprint.exercises, key = { it.slotId }) { spec ->
            val minRoleSets = ProgressionEngine.minSetsForRole(spec.isPrimaryMuscle)
            LumaBentoCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (spec.isPrimaryMuscle) vc.accentSoft else vc.surfaceField,
                                    border = BorderStroke(
                                        1.dp,
                                        if (spec.isPrimaryMuscle) vc.accent.copy(alpha = 0.4f) else vc.border
                                    )
                                ) {
                                    Text(
                                        text = if (spec.isPrimaryMuscle) "PRIMARY" else "LIGHTER",
                                        color = if (spec.isPrimaryMuscle) vc.accent else vc.muted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${spec.minReps}–${spec.maxReps} reps · ${spec.restSeconds}s",
                                    color = vc.muted,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = spec.displayName,
                                color = vc.foreground,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vc.surfaceField,
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptics.tap()
                                    onOpenVariationSwap(spec)
                                }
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

                    // Set count stepper (Primary 3..6, Secondary 2..6) + Rest timer stepper + Set 1 Warm-Up toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MiniStepButton(
                                icon = Icons.Rounded.Remove,
                                contentDescription = "Decrease sets",
                                enabled = spec.setCount > minRoleSets,
                                onClick = {
                                    haptics.select()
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
                                    haptics.select()
                                    onUpdateExercise(spec.slotId, null, spec.setCount + 1, null, null, null, null)
                                }
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MiniStepButton(
                                icon = Icons.Rounded.Remove,
                                contentDescription = "Decrease rest timer",
                                enabled = spec.restSeconds > 20,
                                onClick = {
                                    haptics.select()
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
                                    haptics.select()
                                    onUpdateExercise(spec.slotId, null, null, null, null, spec.restSeconds + 15, null)
                                }
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (spec.includeSetOneWarmUp) vc.accentSoft else vc.surfaceField,
                            border = BorderStroke(1.dp, if (spec.includeSetOneWarmUp) vc.accent else vc.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptics.select()
                                    onUpdateExercise(spec.slotId, null, null, null, null, null, !spec.includeSetOneWarmUp)
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = CircleShape,
        color = vc.surfaceField,
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier
            .minimumInteractiveComponentSize()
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
