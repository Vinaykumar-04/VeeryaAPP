package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppCustomization
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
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
    val calorieDelta: Int,
    val proteinPerKg: Double
)

private val AWAKENING_GOALS = listOf(
    AwakeningGoalOption(
        key = "Build Muscle",
        label = "Build Muscle",
        subtitle = "Lean surplus, high protein, progressive overload.",
        calorieDelta = 250,
        proteinPerKg = 2.0
    ),
    AwakeningGoalOption(
        key = "Lean Out",
        label = "Lean Out",
        subtitle = "Controlled deficit preserving strength and muscle.",
        calorieDelta = -350,
        proteinPerKg = 2.2
    ),
    AwakeningGoalOption(
        key = "Build Discipline",
        label = "Build Discipline",
        subtitle = "Maintenance fuel, consistent training, daily Charya.",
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

/**
 * 4-screen "Awakening" onboarding (< 45 seconds, zero login wall).
 * Uses strictly VeeryaTheme.colors tokens with 48dp minimum touch targets.
 */
@Composable
fun AwakeningOnboardingScreen(
    onEnterAppAsGuest: (AwakeningResult) -> Unit,
    onOpenBackupAuth: (AwakeningResult) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var step by remember { mutableIntStateOf(0) }
    var startingLevel by remember { mutableStateOf("starting_out") }
    var weightText by remember { mutableStateOf("70") }
    var heightText by remember { mutableStateOf("175") }
    var primaryGoal by remember { mutableStateOf("Build Discipline") }
    var selectedTone by remember { mutableStateOf(AppCustomization.QUOTE_TONE_POLITE) }

    val parsedWeightKg = (weightText.toDoubleOrNull() ?: 70.0).coerceIn(35.0, 220.0)
    val parsedHeightCm = (heightText.toDoubleOrNull() ?: 175.0).coerceIn(120.0, 230.0)
    val goalSpec = AWAKENING_GOALS.firstOrNull { it.key == primaryGoal } ?: AWAKENING_GOALS.last()

    // Calm Mifflin-inspired maintenance baseline assuming moderate young-adult activity
    val baseBmr = (10.0 * parsedWeightKg) + (6.25 * parsedHeightCm) - (5.0 * 25.0) + 5.0
    val activityMult = if (startingLevel == "consistent") 1.55 else 1.42
    val targetCalories = ((baseBmr * activityMult) + goalSpec.calorieDelta)
        .roundToInt()
        .coerceIn(1400, 4200)
    val targetProteinG = (parsedWeightKg * goalSpec.proteinPerKg)
        .roundToInt()
        .coerceIn(70, 280)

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
            .background(
                Brush.verticalGradient(
                    listOf(
                        vc.background,
                        vc.accent.copy(alpha = 0.08f),
                        vc.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp)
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
                    repeat(4) { idx ->
                        val filled = idx <= step
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(if (filled) vc.accent else vc.border)
                        )
                    }
                }

                Text(
                    text = "${step + 1}/4",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState >= initialState
                    if (forward) {
                        (slideInHorizontally(tween(160)) { it / 6 } + fadeIn(tween(140))) togetherWith
                            (slideOutHorizontally(tween(130)) { -it / 6 } + fadeOut(tween(110)))
                    } else {
                        (slideInHorizontally(tween(160)) { -it / 6 } + fadeIn(tween(140))) togetherWith
                            (slideOutHorizontally(tween(130)) { it / 6 } + fadeOut(tween(110)))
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
                            onWeightChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            heightText = heightText,
                            onHeightChange = { heightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            selectedGoal = primaryGoal,
                            onSelectGoal = {
                                haptics.select()
                                primaryGoal = it
                            },
                            onSkip = {
                                haptics.tap()
                                step = 3
                            }
                        )
                        3 -> AwakeningPledgeStep(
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

            Spacer(modifier = Modifier.height(14.dp))

            val primaryLabel = when (step) {
                0 -> "Begin Day 1"
                1 -> "Continue"
                2 -> "See My Plan"
                else -> "Enter VeeryaCharya"
            }

            Button(
                onClick = {
                    if (step < 3) {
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
        }
    }
}

@Composable
private fun AwakeningHeroStep() {
    val vc = VeeryaTheme.colors
    Spacer(modifier = Modifier.height(18.dp))
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(vc.accentSoft)
            .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.4f)), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "V",
            color = vc.accent,
            fontSize = 28.sp,
            fontWeight = FontWeight.Black
        )
    }

    Text(
        text = "Your first step back into control.",
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = vc.foreground,
        lineHeight = 38.sp
    )

    Text(
        text = "One quiet command center built for the moment a distracted man decides to take his days seriously. No login wall. Works offline from Day 1.",
        style = MaterialTheme.typography.bodyLarge,
        color = vc.muted,
        lineHeight = 24.sp
    )

    Spacer(modifier = Modifier.height(8.dp))

    PillarCard(
        icon = Icons.Filled.FitnessCenter,
        title = "Train",
        subtitle = "Body — guided muscle focus, progressive overload, and ACSM cardio."
    )
    PillarCard(
        icon = Icons.Filled.LocalFireDepartment,
        title = "Fuel",
        subtitle = "Energy — instant offline meal parsing tuned for real daily staples."
    )
    PillarCard(
        icon = Icons.Filled.SelfImprovement,
        title = "Charya",
        subtitle = "Daily discipline — non-negotiable habits kept honest day by day."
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
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(vc.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = vc.accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = vc.foreground)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = vc.muted)
        }
    }
}

@Composable
private fun AwakeningLevelStep(selectedLevel: String, onSelect: (String) -> Unit) {
    val vc = VeeryaTheme.colors
    Text(
        text = "Where are you starting today?",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = vc.foreground
    )
    Text(
        text = "Pick your lane so Train and Fuel match your rhythm immediately. You can override everything later.",
        style = MaterialTheme.typography.bodyMedium,
        color = vc.muted
    )

    Spacer(modifier = Modifier.height(8.dp))

    SelectableEditorialCard(
        selected = selectedLevel == "starting_out",
        title = "Starting Out",
        subtitle = "Guided presets, simple splits, and clear daily targets to build momentum fast.",
        testTag = "awakening_level_starting_out",
        onClick = { onSelect("starting_out") }
    )
    SelectableEditorialCard(
        selected = selectedLevel == "consistent",
        title = "Already Consistent",
        subtitle = "Fast overrides, custom workout plans, and direct macro adjustments.",
        testTag = "awakening_level_consistent",
        onClick = { onSelect("consistent") }
    )
}

@Composable
private fun AwakeningMetricsStep(
    weightText: String,
    onWeightChange: (String) -> Unit,
    heightText: String,
    onHeightChange: (String) -> Unit,
    selectedGoal: String,
    onSelectGoal: (String) -> Unit,
    onSkip: () -> Unit
) {
    val vc = VeeryaTheme.colors
    Text(
        text = "Baseline metrics",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = vc.foreground
    )
    Text(
        text = "Used locally for accurate calorie burn, protein targets, and muscle recovery.",
        style = MaterialTheme.typography.bodyMedium,
        color = vc.muted
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = weightText,
            onValueChange = onWeightChange,
            label = { Text("Weight (kg)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = vc.accent,
                unfocusedBorderColor = vc.border,
                focusedTextColor = vc.foreground,
                unfocusedTextColor = vc.foreground,
                focusedLabelColor = vc.accent,
                unfocusedLabelColor = vc.muted
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("awakening_weight_input")
        )
        OutlinedTextField(
            value = heightText,
            onValueChange = onHeightChange,
            label = { Text("Height (cm)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = vc.accent,
                unfocusedBorderColor = vc.border,
                focusedTextColor = vc.foreground,
                unfocusedTextColor = vc.foreground,
                focusedLabelColor = vc.accent,
                unfocusedLabelColor = vc.muted
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("awakening_height_input")
        )
    }

    Text(
        text = "Primary goal",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = vc.muted,
        modifier = Modifier.padding(top = 6.dp)
    )

    AWAKENING_GOALS.forEach { goal ->
        SelectableEditorialCard(
            selected = selectedGoal == goal.key,
            title = goal.label,
            subtitle = goal.subtitle,
            testTag = "awakening_goal_${goal.key.lowercase().replace(" ", "_")}",
            onClick = { onSelectGoal(goal.key) }
        )
    }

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
private fun AwakeningPledgeStep(
    targetCalories: Int,
    targetProteinG: Int,
    selectedTone: String,
    onSelectTone: (String) -> Unit,
    onBackupAuth: () -> Unit
) {
    val vc = VeeryaTheme.colors
    Text(
        text = "Your Day 1 blueprint",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = vc.foreground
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
        text = "Coaching tone",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = vc.muted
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
                border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("awakening_tone_${tone.key}")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                    Text(
                        text = tone.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) vc.accent else vc.foreground,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }

    val chosenToneSample = ONBOARDING_TONES.firstOrNull { it.key == selectedTone }?.sample.orEmpty()
    Text(
        text = chosenToneSample,
        style = MaterialTheme.typography.bodySmall,
        color = vc.muted
    )

    Text(
        text = "\"Order returns the moment you stop negotiating with tomorrow.\"",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = vc.foreground.copy(alpha = 0.85f),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    )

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
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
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
            style = MaterialTheme.typography.headlineSmall,
            color = vc.foreground,
            fontWeight = FontWeight.Bold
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
    onClick: () -> Unit
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) vc.accentSoft else vc.surfaceElevated)
            .border(BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) vc.accent else vc.border), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = vc.foreground)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = vc.muted)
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
