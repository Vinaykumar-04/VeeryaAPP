package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppCustomization
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.VeeryaTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class AwakeningResult(
    val startingLevel: String,
    val weightKg: Double,
    val heightCm: Double,
    val primaryGoal: String,
    val quoteTone: String,
    val targetCalories: Int,
    val targetProteinG: Int
)

private data class AwakeningGoalOption(
    val key: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val calorieDelta: Int,
    val proteinPerKg: Double
)

private val AWAKENING_GOALS = listOf(
    AwakeningGoalOption(
        key = "Bulk",
        label = "Build Muscle",
        subtitle = "Lean surplus, high protein, progressive overload.",
        icon = Icons.Filled.FitnessCenter,
        calorieDelta = 250,
        proteinPerKg = 2.0
    ),
    AwakeningGoalOption(
        key = "Cut",
        label = "Lean Out",
        subtitle = "Controlled deficit preserving strength and muscle.",
        icon = Icons.Filled.LocalFireDepartment,
        calorieDelta = -350,
        proteinPerKg = 2.2
    ),
    AwakeningGoalOption(
        key = "Discipline",
        label = "Build Discipline",
        subtitle = "Maintenance fuel, consistent training, daily Charya.",
        icon = Icons.Filled.SelfImprovement,
        calorieDelta = 0,
        proteinPerKg = 1.8
    )
)

private data class ToneChoice(
    val key: String,
    val label: String,
    val sample: String
)

private val ONBOARDING_TONES = listOf(
    ToneChoice(AppCustomization.QUOTE_TONE_POLITE, "Polite", "Quiet, respectful nudges when you drift."),
    ToneChoice(AppCustomization.QUOTE_TONE_FRIENDLY, "Friendly", "Warm accountability that backs your effort."),
    ToneChoice(AppCustomization.QUOTE_TONE_ROAST, "Complete Roast", "Unfiltered truth. Zero room for excuses.")
)

private const val AWAKENING_TOTAL_STEPS = 5

/**
 * 5-step streamlined "Awakening" onboarding — one focused question per step,
 * zero duplicate questions, zero login wall, and offline-ready from Day 1.
 * Uses strictly VeeryaTheme.colors tokens with 48dp minimum touch targets.
 */
@Composable
fun AwakeningOnboardingScreen(
    onEnterAppAsGuest: (AwakeningResult) -> Unit,
    onOpenBackupAuth: (AwakeningResult) -> Unit,
    onOpenExistingSignIn: () -> Unit = {}
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var step by remember { mutableIntStateOf(0) }
    var startingLevel by remember { mutableStateOf("starting_out") }
    var weightText by remember { mutableStateOf("70") }
    var heightText by remember { mutableStateOf("175") }
    var primaryGoal by remember { mutableStateOf("Discipline") }
    var selectedTone by remember { mutableStateOf(AppCustomization.QUOTE_TONE_POLITE) }

    val parsedWeightKg = (weightText.toDoubleOrNull() ?: 70.0).coerceIn(35.0, 220.0)
    val parsedHeightCm = (heightText.toDoubleOrNull() ?: 175.0).coerceIn(120.0, 230.0)
    val baseBmr = (10.0 * parsedWeightKg) + (6.25 * parsedHeightCm) - (5.0 * 25.0) + 5.0
    val activityMult = if (startingLevel == "consistent") 1.55 else 1.42

    fun caloriesFor(goal: AwakeningGoalOption): Int =
        ((baseBmr * activityMult) + goal.calorieDelta).roundToInt().coerceIn(1400, 4200)

    fun proteinFor(goal: AwakeningGoalOption): Int =
        (parsedWeightKg * goal.proteinPerKg).roundToInt().coerceIn(70, 280)

    val goalSpec = AWAKENING_GOALS.firstOrNull { it.key == primaryGoal } ?: AWAKENING_GOALS.last()
    val targetCalories = caloriesFor(goalSpec)
    val targetProteinG = proteinFor(goalSpec)

    fun buildResult() = AwakeningResult(
        startingLevel = startingLevel,
        weightKg = parsedWeightKg,
        heightCm = parsedHeightCm,
        primaryGoal = primaryGoal,
        quoteTone = selectedTone,
        targetCalories = targetCalories,
        targetProteinG = targetProteinG
    )

    BackHandler(enabled = step > 0) {
        haptics.tap()
        step -= 1
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .drawBehind {
                val glowCenterY = if (step == 0) size.height * 0.22f else size.height * 0.08f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(vc.accent.copy(alpha = 0.11f), Color.Transparent),
                        center = Offset(size.width * 0.5f, glowCenterY),
                        radius = size.width * 0.9f
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width * 0.5f, glowCenterY)
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            // Top progress & back bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            step -= 1
                        },
                        modifier = Modifier.testTag("awakening_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = vc.foreground
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(AWAKENING_TOTAL_STEPS) { idx ->
                        val filled = idx <= step
                        val segColor by animateColorAsState(
                            targetValue = if (filled) vc.accent else vc.border,
                            animationSpec = tween(220),
                            label = "awakening_prog_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(segColor)
                        )
                    }
                }

                Text(
                    text = "${step + 1}/$AWAKENING_TOTAL_STEPS",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState >= initialState
                    if (forward) {
                        (slideInHorizontally(tween(220)) { it / 5 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(180)) { -it / 5 } + fadeOut(tween(140)))
                    } else {
                        (slideInHorizontally(tween(220)) { -it / 5 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(180)) { it / 5 } + fadeOut(tween(140)))
                    }
                },
                label = "awakening_step",
                modifier = Modifier.weight(1f)
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (currentStep) {
                        0 -> AwakeningHeroStep()
                        1 -> AwakeningLevelStep(
                            selectedLevel = startingLevel,
                            onSelect = {
                                haptics.select()
                                startingLevel = it
                            }
                        )
                        2 -> AwakeningMetricsStep(
                            weightText = weightText,
                            heightText = heightText,
                            parsedWeightKg = parsedWeightKg,
                            parsedHeightCm = parsedHeightCm,
                            previewCalories = targetCalories,
                            previewProteinG = targetProteinG,
                            onWeightChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            onHeightChange = { heightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            onStepWeight = { delta ->
                                haptics.sliderStep(0.5f)
                                val next = (parsedWeightKg + delta).coerceIn(35.0, 220.0)
                                weightText = formatCompactNum(next)
                            },
                            onStepHeight = { delta ->
                                haptics.sliderStep(0.5f)
                                val next = (parsedHeightCm + delta).coerceIn(120.0, 230.0)
                                heightText = formatCompactNum(next)
                            },
                            onSkip = {
                                haptics.tap()
                                step = 3
                            }
                        )
                        3 -> AwakeningGoalStep(
                            selectedGoal = primaryGoal,
                            caloriesFor = ::caloriesFor,
                            proteinFor = ::proteinFor,
                            onSelectGoal = {
                                haptics.select()
                                primaryGoal = it
                            },
                            onSkip = {
                                haptics.tap()
                                step = 4
                            }
                        )
                        4 -> AwakeningPledgeStep(
                            goalLabel = goalSpec.label,
                            targetCalories = targetCalories,
                            targetProteinG = targetProteinG,
                            selectedTone = selectedTone,
                            onSelectTone = {
                                haptics.select()
                                selectedTone = it
                            },
                            onBackupAuth = {
                                haptics.tap()
                                onOpenBackupAuth(buildResult())
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val primaryLabel = when (step) {
                0 -> "Begin Day 1"
                1 -> "Continue"
                2 -> "Next: Choose Goal"
                3 -> "See My Plan"
                else -> "Enter VeeryaCharya"
            }

            Button(
                onClick = {
                    if (step < AWAKENING_TOTAL_STEPS - 1) {
                        haptics.select()
                        step += 1
                    } else {
                        haptics.success()
                        onEnterAppAsGuest(buildResult())
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = vc.accent,
                    contentColor = vc.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("awakening_primary_cta")
            ) {
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                )
            }

            if (step == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = {
                            haptics.tap()
                            onOpenExistingSignIn()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("awakening_existing_signin_button")
                    ) {
                        Text(
                            text = "Already have an account? Sign in",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.muted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AwakeningHeroStep() {
    val vc = VeeryaTheme.colors
    Spacer(modifier = Modifier.height(12.dp))
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(vc.accentSoft)
            .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)), RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.veerya_brand_app_icon_transparent),
            contentDescription = "Veerya Charya Emblem",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(56.dp)
        )
    }

    Text(
        text = "VEERYA CHARYA",
        style = MaterialTheme.typography.labelSmall,
        color = vc.accent,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.8.sp
    )

    Text(
        text = "Discipline,\nmade visible.",
        fontFamily = ClaudeSerifFontFamily,
        fontSize = 38.sp,
        lineHeight = 42.sp,
        fontWeight = FontWeight.Bold,
        color = vc.foreground
    )

    Text(
        text = "One calm command center built for anyone ready to take their days seriously. No login wall. Works offline from Day 1.",
        style = MaterialTheme.typography.bodyLarge,
        color = vc.muted,
        lineHeight = 24.sp
    )

    Spacer(modifier = Modifier.height(4.dp))

    PillarCard(
        icon = Icons.Filled.FitnessCenter,
        title = "Train",
        subtitle = "Guided muscle focus, progressive overload, plate math, and cardio."
    )
    PillarCard(
        icon = Icons.Filled.LocalFireDepartment,
        title = "Fuel",
        subtitle = "Instant offline meal parsing tuned for real daily staples."
    )
    PillarCard(
        icon = Icons.Filled.SelfImprovement,
        title = "Charya",
        subtitle = "Non-negotiable daily habits kept honest day by day."
    )
}

@Composable
private fun PillarCard(icon: ImageVector, title: String, subtitle: String) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(vc.surfaceElevated)
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(vc.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = vc.accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = vc.foreground)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = vc.muted, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun AwakeningLevelStep(selectedLevel: String, onSelect: (String) -> Unit) {
    val vc = VeeryaTheme.colors
    Text(
        text = "STEP 01",
        style = MaterialTheme.typography.labelSmall,
        color = vc.accent,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp
    )
    Text(
        text = "Where are you\nstarting today?",
        fontFamily = ClaudeSerifFontFamily,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        color = vc.foreground
    )
    Text(
        text = "Pick your lane so Train and Fuel match your rhythm immediately. You can adjust anytime.",
        style = MaterialTheme.typography.bodyMedium,
        color = vc.muted
    )

    Spacer(modifier = Modifier.height(6.dp))

    SelectableEditorialCard(
        selected = selectedLevel == "starting_out",
        icon = Icons.Filled.Bolt,
        title = "Starting Out",
        subtitle = "Guided presets, simple splits, and clear daily targets to build momentum fast.",
        testTag = "awakening_level_starting_out",
        onClick = { onSelect("starting_out") }
    )
    SelectableEditorialCard(
        selected = selectedLevel == "consistent",
        icon = Icons.Filled.FitnessCenter,
        title = "Already Consistent",
        subtitle = "Fast overrides, custom workout plans, and direct macro adjustments.",
        testTag = "awakening_level_consistent",
        onClick = { onSelect("consistent") }
    )
}

@Composable
private fun AwakeningMetricsStep(
    weightText: String,
    heightText: String,
    parsedWeightKg: Double,
    parsedHeightCm: Double,
    previewCalories: Int,
    previewProteinG: Int,
    onWeightChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onStepWeight: (Double) -> Unit,
    onStepHeight: (Double) -> Unit,
    onSkip: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val heightM = (parsedHeightCm / 100.0).coerceAtLeast(1.0)
    val bmi = parsedWeightKg / (heightM * heightM)
    val bmiLabel = when {
        bmi < 18.5 -> "Lean"
        bmi < 25.0 -> "Balanced"
        bmi < 30.0 -> "Above baseline"
        else -> "Recomp focus"
    }

    Text(
        text = "STEP 02",
        style = MaterialTheme.typography.labelSmall,
        color = vc.accent,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp
    )
    Text(
        text = "Baseline\nmetrics",
        fontFamily = ClaudeSerifFontFamily,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        color = vc.foreground
    )
    Text(
        text = "Used locally for accurate calorie burn, protein targets, and muscle recovery.",
        style = MaterialTheme.typography.bodyMedium,
        color = vc.muted
    )

    AwakeningLiveCalorieRing(
        targetCalories = previewCalories,
        targetProteinG = previewProteinG,
        caption = String.format(Locale.US, "BMI %.1f · %s", bmi, bmiLabel)
    )

    MetricStepperCard(
        label = "BODY WEIGHT",
        unit = "kg",
        valueText = weightText,
        onValueChange = onWeightChange,
        onDecrement = { onStepWeight(-0.5) },
        onIncrement = { onStepWeight(0.5) },
        inputTestTag = "awakening_weight_input"
    )

    MetricStepperCard(
        label = "HEIGHT",
        unit = "cm",
        valueText = heightText,
        onValueChange = onHeightChange,
        onDecrement = { onStepHeight(-1.0) },
        onIncrement = { onStepHeight(1.0) },
        inputTestTag = "awakening_height_input"
    )

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("awakening_skip_metrics_button")
        ) {
            Text(
                text = "Skip for now — set in Settings",
                style = MaterialTheme.typography.bodyMedium,
                color = vc.muted
            )
        }
    }
}

@Composable
private fun MetricStepperCard(
    label: String,
    unit: String,
    valueText: String,
    onValueChange: (String) -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    inputTestTag: String
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(vc.surfaceElevated)
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = vc.muted,
            letterSpacing = 1.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onDecrement,
                shape = CircleShape,
                color = vc.surfaceField,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Decrease $label",
                        tint = vc.foreground,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            OutlinedTextField(
                value = valueText,
                onValueChange = onValueChange,
                suffix = {
                    Text(
                        text = unit,
                        color = vc.accent,
                        fontWeight = FontWeight.Bold
                    )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = vc.accent,
                    unfocusedBorderColor = vc.border,
                    focusedTextColor = vc.foreground,
                    unfocusedTextColor = vc.foreground
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag(inputTestTag)
            )

            Surface(
                onClick = onIncrement,
                shape = CircleShape,
                color = vc.surfaceField,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Increase $label",
                        tint = vc.foreground,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AwakeningGoalStep(
    selectedGoal: String,
    caloriesFor: (AwakeningGoalOption) -> Int,
    proteinFor: (AwakeningGoalOption) -> Int,
    onSelectGoal: (String) -> Unit,
    onSkip: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val activeSpec = AWAKENING_GOALS.firstOrNull { it.key == selectedGoal } ?: AWAKENING_GOALS.last()

    Text(
        text = "STEP 03",
        style = MaterialTheme.typography.labelSmall,
        color = vc.accent,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp
    )
    Text(
        text = "What is your\nprimary goal?",
        fontFamily = ClaudeSerifFontFamily,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        color = vc.foreground
    )
    Text(
        text = "Each option previews your calibrated daily fuel and protein floor.",
        style = MaterialTheme.typography.bodyMedium,
        color = vc.muted
    )

    AwakeningLiveCalorieRing(
        targetCalories = caloriesFor(activeSpec),
        targetProteinG = proteinFor(activeSpec),
        caption = activeSpec.label
    )

    AWAKENING_GOALS.forEach { goal ->
        val kcal = caloriesFor(goal)
        val protein = proteinFor(goal)
        SelectableEditorialCard(
            selected = selectedGoal == goal.key,
            icon = goal.icon,
            title = goal.label,
            subtitle = goal.subtitle,
            badgeText = "$kcal kcal · ${protein}g protein",
            testTag = "awakening_goal_${goal.key.lowercase().replace(" ", "_")}",
            onClick = { onSelectGoal(goal.key) }
        )
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("awakening_skip_goal_button")
        ) {
            Text(
                text = "Skip for now — keep Discipline",
                style = MaterialTheme.typography.bodyMedium,
                color = vc.muted
            )
        }
    }
}

@Composable
private fun AwakeningLiveCalorieRing(
    targetCalories: Int,
    targetProteinG: Int,
    caption: String
) {
    val vc = VeeryaTheme.colors
    val targetFraction = ((targetCalories - 1200f) / 2600f).coerceIn(0.18f, 0.96f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 360),
        label = "awakening_live_ring"
    )
    val proteinRatio = ((targetProteinG * 4f) / targetCalories.coerceAtLeast(1000)).coerceIn(0.16f, 0.45f)
    val animatedProtein by animateFloatAsState(
        targetValue = proteinRatio,
        animationSpec = tween(durationMillis = 360),
        label = "awakening_protein_ring"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(vc.surfaceElevated)
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.size(60.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 5.5.dp.toPx()
                val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)
                drawArc(
                    color = vc.border,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = vc.accent,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = vc.green,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProtein,
                    useCenter = false,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(strokeW + 4.dp.toPx(), strokeW + 4.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(
                        size.width - (strokeW + 4.dp.toPx()) * 2f,
                        size.height - (strokeW + 4.dp.toPx()) * 2f
                    )
                )
            }
            Text(
                text = "${(animatedProtein * 100).roundToInt()}%",
                fontFamily = PlusJakartaSansFontFamily,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = vc.foreground
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "LIVE TARGET PREVIEW",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = vc.muted,
                letterSpacing = 0.9.sp
            )
            Text(
                text = "$targetCalories kcal · ${targetProteinG}g protein",
                fontFamily = PlusJakartaSansFontFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = vc.foreground
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = vc.accent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AwakeningPledgeStep(
    goalLabel: String,
    targetCalories: Int,
    targetProteinG: Int,
    selectedTone: String,
    onSelectTone: (String) -> Unit,
    onBackupAuth: () -> Unit
) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = vc.accentSoft,
        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.4f)),
        modifier = Modifier.testTag("awakening_first_step_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "First step unlocked",
                tint = vc.accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "FIRST STEP UNLOCKED",
                style = MaterialTheme.typography.labelSmall,
                color = vc.accent,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
        }
    }
    Text(
        text = "Your Day 1\nblueprint",
        fontFamily = ClaudeSerifFontFamily,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        color = vc.foreground
    )
    Text(
        text = "Tailored for $goalLabel — adjust anytime inside Fuel or Settings.",
        style = MaterialTheme.typography.bodyMedium,
        color = vc.muted
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MetricTargetTile(
            label = "DAILY FUEL",
            value = "$targetCalories kcal",
            modifier = Modifier.weight(1f)
        )
        MetricTargetTile(
            label = "DAILY PROTEIN",
            value = "${targetProteinG} g",
            modifier = Modifier.weight(1f)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(vc.surfaceElevated)
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "3 DAY-1 NON-NEGOTIABLES",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = vc.muted,
            letterSpacing = 1.sp
        )
        NonNegotiableRow("Log one honest session — weights or brisk cardio")
        NonNegotiableRow("Hit your protein floor before nightfall")
        NonNegotiableRow("Close one Charya habit without negotiation")
    }

    Text(
        text = "COACHING TONE",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = vc.muted,
        letterSpacing = 1.sp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ONBOARDING_TONES.forEach { tone ->
            val selected = selectedTone == tone.key
            Surface(
                onClick = { onSelectTone(tone.key) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) vc.accentSoft else vc.surfaceElevated,
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) vc.accent else vc.border),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("awakening_tone_${tone.key}")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                    Text(
                        text = tone.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) vc.accent else vc.foreground,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }
    }

    val chosenToneSample = ONBOARDING_TONES.firstOrNull { it.key == selectedTone }?.sample.orEmpty()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = vc.surfaceElevated,
        border = BorderStroke(1.dp, vc.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "“$chosenToneSample”",
            style = MaterialTheme.typography.bodySmall,
            fontStyle = FontStyle.Italic,
            color = vc.muted,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(
            onClick = onBackupAuth,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("awakening_backup_auth_button")
        ) {
            Text(
                text = "Back up with Google / Email",
                style = MaterialTheme.typography.labelLarge,
                color = vc.muted
            )
        }
    }
}

@Composable
private fun MetricTargetTile(label: String, value: String, modifier: Modifier = Modifier) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(vc.surfaceElevated)
            .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.25f)), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Text(
            text = value,
            fontFamily = PlusJakartaSansFontFamily,
            style = MaterialTheme.typography.headlineSmall,
            color = vc.foreground,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun NonNegotiableRow(text: String) {
    val vc = VeeryaTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = vc.accent,
            modifier = Modifier.size(18.dp)
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = vc.foreground)
    }
}

@Composable
private fun SelectableEditorialCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    testTag: String,
    icon: ImageVector? = null,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) vc.accentSoft else vc.surfaceElevated)
            .border(
                BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) vc.accent else vc.border
                ),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) vc.accent else vc.surfaceField),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) vc.onAccent else vc.foreground,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = vc.foreground)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = vc.muted, lineHeight = 18.sp)
            if (!badgeText.isNullOrBlank()) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) vc.accent else vc.foreground.copy(alpha = 0.78f),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) vc.accent else Color.Transparent)
                .border(BorderStroke(1.5.dp, if (selected) vc.accent else vc.border), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(imageVector = Icons.Filled.Check, contentDescription = "Selected", tint = vc.onAccent, modifier = Modifier.size(14.dp))
            }
        }
    }
}

private fun formatCompactNum(value: Double): String {
    return if (abs(value - value.roundToInt()) < 0.05) {
        value.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
