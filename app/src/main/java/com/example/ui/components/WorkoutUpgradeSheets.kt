package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.TrainingIntelligence
import com.example.data.WorkoutActivityCategory
import com.example.data.WorkoutConstraints
import com.example.data.WorkoutSessionSummaryData
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Reusable strict 1..5 set stepper with disabled "+ Add Set" at cap and subtle "MAX 5 SETS" indicator.
 */
@Composable
fun SetCountStepperRow(
    setsCount: Int,
    minSets: Int = WorkoutConstraints.MIN_SETS_PER_EXERCISE,
    maxSets: Int = WorkoutConstraints.MAX_SETS_PER_EXERCISE,
    onSetsChange: (Int) -> Unit,
    label: String = "Sets (Recommended 3–4)",
    testTagPrefix: String = "sets_stepper",
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val clamped = setsCount.coerceIn(minSets, maxSets)
    val isAtMax = clamped >= maxSets
    val isAtMin = clamped <= minSets
    val accentReadable = readableAccentText(vc.accent, vc.isDark)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted
            )
            AnimatedVisibility(
                visible = isAtMax,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(vc.accentSoft)
                        .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.65f)), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("${testTagPrefix}_max_badge")
                ) {
                    Text(
                        text = "MAX $maxSets SETS",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentReadable,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(vc.surfaceField)
                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    if (!isAtMin) {
                        haptics.tap()
                        onSetsChange(clamped - 1)
                    }
                },
                enabled = !isAtMin,
                shape = RoundedCornerShape(12.dp),
                color = if (!isAtMin) vc.surfaceElevated else vc.surfaceField,
                border = BorderStroke(1.dp, if (!isAtMin) vc.border else vc.border.copy(alpha = 0.35f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .testTag("${testTagPrefix}_minus")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Decrease sets",
                        tint = if (!isAtMin) vc.foreground else vc.muted.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$clamped / $maxSets",
                    style = MaterialTheme.typography.titleMedium,
                    color = vc.foreground,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("${testTagPrefix}_value")
                )
                Text(
                    text = if (clamped == 1) "1 set" else "$clamped sets",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted
                )
            }

            Surface(
                onClick = {
                    if (!isAtMax) {
                        haptics.select()
                        onSetsChange(clamped + 1)
                    }
                },
                enabled = !isAtMax,
                shape = RoundedCornerShape(12.dp),
                color = if (!isAtMax) vc.accentSoft else vc.surfaceField,
                border = BorderStroke(
                    1.dp,
                    if (!isAtMax) vc.accent.copy(alpha = 0.65f) else vc.border.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 44.dp)
                    .testTag("${testTagPrefix}_add")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add set",
                        tint = if (!isAtMax) accentReadable else vc.muted.copy(alpha = 0.45f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isAtMax) "Max 5" else "Add Set",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (!isAtMax) accentReadable else vc.muted.copy(alpha = 0.45f),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * "+ Add Custom Workout" distraction-free OLED sheet supporting Strength, Cardio / HIIT, and Sports / Custom.
 */
@Composable
fun CustomWorkoutActivitySheet(
    bodyWeightKg: Double,
    weightUnit: String,
    onDismiss: () -> Unit,
    onSaveCustomWorkout: (
        name: String,
        category: String,
        sets: Int,
        reps: Int,
        weightKg: Double,
        durationMinutes: Int,
        saveForReuse: Boolean
    ) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val isLbs = weightUnit == "lbs"
    val accentReadable = readableAccentText(vc.accent, vc.isDark)

    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(WorkoutActivityCategory.STRENGTH) }
    var includeSets by remember { mutableStateOf(true) }
    var setsCount by remember { mutableIntStateOf(WorkoutConstraints.DEFAULT_RECOMMENDED_SETS) }
    var repsText by remember { mutableStateOf("10") }
    var weightText by remember { mutableStateOf("0") }
    var durationText by remember { mutableStateOf("20") }
    var saveForReuse by remember { mutableStateOf(true) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val isCardioOrSports = category != WorkoutActivityCategory.STRENGTH
    val effectiveSets = if (!isCardioOrSports || includeSets) {
        setsCount.coerceIn(WorkoutConstraints.MIN_SETS_PER_EXERCISE, WorkoutConstraints.MAX_SETS_PER_EXERCISE)
    } else 0
    val parsedDuration = durationText.toIntOrNull()?.coerceIn(0, 360) ?: 0
    val missingRequiredCardioDuration = isCardioOrSports && !includeSets && parsedDuration <= 0
    val previewDuration = if (missingRequiredCardioDuration) {
        0
    } else {
        TrainingIntelligence.estimateWorkoutDurationMinutes(
            sets = effectiveSets.coerceAtLeast(1),
            explicitDurationMinutes = parsedDuration,
            activityCategory = category
        )
    }
    val previewMet = WorkoutActivityCategory.metFor(category)
    val previewBurn = if (missingRequiredCardioDuration) {
        0
    } else {
        TrainingIntelligence.calculateWorkoutCaloriesBurned(
            bodyWeightKg = bodyWeightKg,
            durationMinutes = previewDuration,
            sets = effectiveSets,
            activityCategory = category
        )
    }

    val parsedReps = repsText.toIntOrNull()
    val parsedWeight = if (weightText.isBlank()) 0.0 else weightText.toDoubleOrNull()
    val validationError = when {
        name.trim().isNotEmpty() && isCardioOrSports && !includeSets && parsedDuration <= 0 ->
            "Enter duration in minutes (e.g. 20)."
        name.trim().isNotEmpty() && (!isCardioOrSports || includeSets) && (parsedReps == null || parsedReps <= 0) ->
            "Enter at least 1 rep."
        name.trim().isNotEmpty() && (parsedWeight == null || !parsedWeight.isFinite() || parsedWeight < 0.0) ->
            "Enter a valid weight (0 for bodyweight)."
        else -> null
    }

    val weightDisplay = if (isLbs) {
        "${(bodyWeightKg * 2.20462).roundToInt()} lbs"
    } else {
        if (bodyWeightKg % 1.0 == 0.0) "${bodyWeightKg.toInt()} kg" else "${String.format(Locale.US, "%.1f", bodyWeightKg)} kg"
    }

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "Add Custom Workout",
        subtitle = "Log any exercise, cardio, or sport into today's session"
    ) {
        StyledTextField(
            value = name,
            onValueChange = { name = it.take(60) },
            label = "Activity / Exercise Name",
            placeholder = "e.g. Sprints, Cable Flyes, Swimming, Mobility",
            modifier = Modifier.testTag("custom_workout_name_input")
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "CATEGORY & INTENSITY",
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val categoryItems = listOf(
                Triple(WorkoutActivityCategory.STRENGTH, "Strength", "5.5 MET"),
                Triple(WorkoutActivityCategory.CARDIO_HIIT, "Cardio / HIIT", "8.5 MET"),
                Triple(WorkoutActivityCategory.SPORTS_CUSTOM, "Sports", "6.5 MET")
            )
            categoryItems.forEach { (catKey, shortLabel, metLabel) ->
                val selected = category == catKey
                Surface(
                    onClick = {
                        haptics.select()
                        category = catKey
                        if (catKey == WorkoutActivityCategory.STRENGTH) {
                            includeSets = true
                            if (durationText == "20") durationText = ""
                        } else {
                            includeSets = false
                            if (durationText.isBlank()) durationText = "25"
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) vc.accentSoft else vc.surfaceField,
                    border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("custom_workout_cat_${shortLabel.lowercase().replace(" ", "_")}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) accentReadable else vc.foreground,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = metLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Duration (always editable, highlighted for Cardio/Sports)
        StyledTextField(
            value = durationText,
            onValueChange = { durationText = sanitizeIntInput(it, maxDigits = 3) },
            label = if (isCardioOrSports) "Duration (minutes)" else "Duration (minutes · optional auto-calc)",
            placeholder = if (isCardioOrSports) "e.g. 25" else "Auto (~${previewDuration} min)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.testTag("custom_workout_duration_input")
        )

        if (isCardioOrSports) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(vc.surfaceField)
                    .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Track Sets & Reps (max 5 sets)",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.foreground
                )
                Switch(
                    checked = includeSets,
                    onCheckedChange = {
                        haptics.select()
                        includeSets = it
                    },
                    modifier = Modifier.testTag("custom_workout_track_sets_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = vc.onMedia,
                        checkedTrackColor = vc.accent,
                        uncheckedThumbColor = vc.onMedia,
                        uncheckedTrackColor = vc.surfaceElevated,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
        }

        if (!isCardioOrSports || includeSets) {
            Spacer(modifier = Modifier.height(12.dp))
            SetCountStepperRow(
                setsCount = setsCount,
                minSets = WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                maxSets = WorkoutConstraints.MAX_SETS_PER_EXERCISE,
                onSetsChange = { setsCount = it },
                testTagPrefix = "custom_workout_sets_stepper"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StyledTextField(
                    value = repsText,
                    onValueChange = { repsText = sanitizeIntInput(it, maxDigits = 3) },
                    label = "Reps",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_workout_reps_input")
                )
                StyledTextField(
                    value = weightText,
                    onValueChange = { weightText = sanitizeDecimalInput(it, maxWholeDigits = 4, maxFractionDigits = 1) },
                    label = "Weight ($weightUnit)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("custom_workout_weight_input")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live MET calorie preview pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(vc.accentSoft)
                .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Estimated burn",
                    tint = vc.accent,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Est. Active Burn",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.foreground,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (missingRequiredCardioDuration) {
                            "${String.format(Locale.US, "%.1f", previewMet)} MET × $weightDisplay × 0m"
                        } else {
                            "${String.format(Locale.US, "%.1f", previewMet)} MET × $weightDisplay × ${previewDuration}m"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted
                    )
                }
            }
            Text(
                text = if (missingRequiredCardioDuration) "— kcal" else "~$previewBurn kcal",
                style = MaterialTheme.typography.titleMedium,
                color = accentReadable,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("custom_workout_burn_preview")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Save for quick reuse toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(vc.surfaceField)
                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Save for quick reuse",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.foreground,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Adds to your Custom Exercises library",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted
                )
            }
            Switch(
                checked = saveForReuse,
                onCheckedChange = {
                    haptics.select()
                    saveForReuse = it
                },
                modifier = Modifier.testTag("custom_workout_save_reuse_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = vc.onMedia,
                    checkedTrackColor = vc.accent,
                    uncheckedThumbColor = vc.onMedia,
                    uncheckedTrackColor = vc.surfaceElevated,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }

        if (validationError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = validationError,
                style = MaterialTheme.typography.bodySmall,
                color = vc.dangerText,
                modifier = Modifier.testTag("custom_workout_validation_error")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        PrimaryAccentButton(
            text = "Log Custom Workout",
            icon = Icons.Filled.Check,
            enabled = name.trim().isNotEmpty() && validationError == null,
            onClick = {
                val now = SystemClock.elapsedRealtime()
                if (now - lastTapMs < 350L) return@PrimaryAccentButton
                lastTapMs = now
                haptics.success()
                val rawWeight = (parsedWeight ?: 0.0).coerceIn(0.0, 2000.0)
                val weightKg = if (isLbs) kotlin.math.round((rawWeight / 2.20462) * 10.0) / 10.0 else rawWeight
                onSaveCustomWorkout(
                    name.trim(),
                    category,
                    effectiveSets,
                    if (effectiveSets > 0) (parsedReps ?: 10).coerceIn(1, 500) else 0,
                    weightKg,
                    parsedDuration,
                    saveForReuse
                )
                onDismiss()
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_workout_submit_button")
        )
    }
}

/**
 * Shared Body Profile questions sheet (Gender, Age, Height, Weight) synced across Fuel, Train & Profile.
 */
@Composable
fun BodyMetricsQuestionsSheet(
    currentGender: String,
    currentAgeYears: Int,
    currentHeightCm: Double,
    currentWeightKg: Double,
    weightUnit: String,
    onDismiss: () -> Unit,
    onSaveBodyMetrics: (gender: String, ageYears: Int, heightCm: Double, weightKg: Double) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val isLbs = weightUnit == "lbs"

    val initialWeightDisplay = remember(currentWeightKg, isLbs) {
        val v = if (isLbs) kotlin.math.round(currentWeightKg * 2.20462 * 10.0) / 10.0 else currentWeightKg
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
    }
    var selectedGender by remember(currentGender) { mutableStateOf(currentGender.ifBlank { "Male" }) }
    var ageInput by remember(currentAgeYears) {
        mutableStateOf(if (currentAgeYears in 13..100) currentAgeYears.toString() else "")
    }
    var heightInput by remember(currentHeightCm) {
        mutableStateOf(
            if (currentHeightCm in 100.0..250.0) {
                if (currentHeightCm % 1.0 == 0.0) currentHeightCm.toInt().toString()
                else String.format(Locale.US, "%.1f", currentHeightCm)
            } else {
                ""
            }
        )
    }
    var weightInput by remember(initialWeightDisplay) { mutableStateOf(initialWeightDisplay) }

    val parsedAge = ageInput.toIntOrNull()
    val parsedHeight = heightInput.toDoubleOrNull()
    val parsedDisplayWeight = weightInput.toDoubleOrNull()
    val parsedKg = parsedDisplayWeight?.let { if (isLbs) it / 2.20462 else it }

    val ageValid = parsedAge != null && parsedAge in 13..100
    val heightValid = parsedHeight != null && parsedHeight.isFinite() && parsedHeight in 100.0..250.0
    val weightValid = parsedKg != null && parsedKg.isFinite() &&
        parsedKg in WorkoutConstraints.MIN_BODY_WEIGHT_KG..WorkoutConstraints.MAX_BODY_WEIGHT_KG
    val allValid = ageValid && heightValid && weightValid

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "Body Profile"
    ) {
        Text(
            text = "GENDER",
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Male", "Female", "Other").forEach { option ->
                val active = selectedGender == option
                Surface(
                    onClick = {
                        haptics.select()
                        selectedGender = option
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) vc.accentSoft else vc.surfaceField,
                    border = BorderStroke(1.dp, if (active) vc.accent else vc.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp)
                        .testTag("body_gender_${option.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) readableAccentText(vc.accent, vc.isDark) else vc.muted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StyledTextField(
                value = ageInput,
                onValueChange = { ageInput = sanitizeIntInput(it, maxDigits = 3) },
                label = "Age",
                placeholder = "25",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("body_age_input")
            )
            StyledTextField(
                value = heightInput,
                onValueChange = { heightInput = sanitizeDecimalInput(it, maxWholeDigits = 3, maxFractionDigits = 1) },
                label = "Height (cm)",
                placeholder = "175",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .weight(1f)
                    .testTag("body_height_input")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        StyledTextField(
            value = weightInput,
            onValueChange = { weightInput = sanitizeDecimalInput(it, maxWholeDigits = 3, maxFractionDigits = 1) },
            label = "Weight ($weightUnit)",
            placeholder = if (isLbs) "155" else "70",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("body_weight_input")
        )

        val validationMessage = when {
            ageInput.isNotBlank() && !ageValid -> "Age: 13–100"
            heightInput.isNotBlank() && !heightValid -> "Height: 100–250 cm"
            weightInput.isNotBlank() && !weightValid -> if (isLbs) "Weight: 66–550 lbs" else "Weight: 30–250 kg"
            else -> null
        }
        if (validationMessage != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = validationMessage,
                style = MaterialTheme.typography.bodySmall,
                color = vc.dangerText
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        PrimaryAccentButton(
            text = "Save",
            icon = Icons.Filled.MonitorWeight,
            enabled = allValid,
            onClick = {
                if (allValid) {
                    haptics.success()
                    onSaveBodyMetrics(
                        selectedGender,
                        parsedAge,
                        kotlin.math.round(parsedHeight * 10.0) / 10.0,
                        kotlin.math.round(parsedKg * 10.0) / 10.0
                    )
                    onDismiss()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("body_metrics_save_button")
        )
    }
}

/**
 * Compact formatting helper for body metrics pill (e.g. "M · 25y · 175cm · 70kg" or "70 kg").
 */
internal fun formatCompactBodyChip(
    gender: String,
    ageYears: Int,
    heightCm: Double,
    weightKg: Double,
    weightUnit: String
): String {
    val isLbs = weightUnit == "lbs"
    val wVal = if (isLbs) kotlin.math.round(weightKg * 2.20462 * 10.0) / 10.0 else weightKg
    val wStr = (if (wVal % 1.0 == 0.0) wVal.toInt().toString() else String.format(Locale.US, "%.1f", wVal)) + " $weightUnit"
    val parts = buildList {
        if (gender.isNotBlank()) add(gender.first().uppercase())
        if (ageYears in 13..100) add("${ageYears}y")
        if (heightCm in 100.0..250.0) add("${heightCm.toInt()}cm")
        add(wStr)
    }
    return parts.joinToString(" · ")
}

/**
 * Editable Body Weight sheet shared between Profile and Train screens.
 */
@Composable
fun BodyWeightEditorSheet(
    currentWeightKg: Double,
    weightUnit: String,
    onDismiss: () -> Unit,
    onSaveBodyWeightKg: (Double) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val isLbs = weightUnit == "lbs"

    val initialDisplay = remember(currentWeightKg, isLbs) {
        val v = if (isLbs) kotlin.math.round(currentWeightKg * 2.20462 * 10.0) / 10.0 else currentWeightKg
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
    }
    var weightInput by remember(initialDisplay) { mutableStateOf(initialDisplay) }

    val parsedDisplay = weightInput.toDoubleOrNull()
    val parsedKg = parsedDisplay?.let { if (isLbs) it / 2.20462 else it }
    val isValid = parsedKg != null && parsedKg.isFinite() &&
        parsedKg in WorkoutConstraints.MIN_BODY_WEIGHT_KG..WorkoutConstraints.MAX_BODY_WEIGHT_KG

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "Body Weight"
    ) {
        StyledTextField(
            value = weightInput,
            onValueChange = { weightInput = sanitizeDecimalInput(it, maxWholeDigits = 3, maxFractionDigits = 1) },
            label = "Weight ($weightUnit)",
            placeholder = if (isLbs) "134.5" else "61",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.testTag("body_weight_input")
        )

        if (!isValid) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isLbs) "66–550 lbs" else "30–250 kg",
                style = MaterialTheme.typography.bodySmall,
                color = vc.dangerText
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        PrimaryAccentButton(
            text = "Save",
            icon = Icons.Filled.MonitorWeight,
            enabled = isValid,
            onClick = {
                if (parsedKg != null && isValid) {
                    haptics.success()
                    onSaveBodyWeightKg(kotlin.math.round(parsedKg * 10.0) / 10.0)
                    onDismiss()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("body_weight_save_button")
        )
    }
}

/**
 * Pure #000000 OLED Post-Workout Calories Burned Summary modal.
 */
@Composable
fun PostWorkoutSummaryModal(
    summary: WorkoutSessionSummaryData,
    weightUnit: String,
    onDismiss: () -> Unit,
    onShareStory: (() -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val isLbs = weightUnit == "lbs"
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    var animateTarget by remember(summary) { mutableStateOf(false) }
    LaunchedEffect(summary) {
        haptics.milestone()
        animateTarget = true
    }

    val animatedKcal by animateIntAsState(
        targetValue = if (animateTarget) summary.totalCaloriesBurned else 0,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "post_workout_kcal_anim"
    )

    val formattedVolume = remember(summary.totalVolumeKg, isLbs) {
        if (summary.totalVolumeKg <= 0.0) {
            "—"
        } else {
            val v = if (isLbs) (summary.totalVolumeKg * 2.20462).roundToInt() else summary.totalVolumeKg.roundToInt()
            "${numberFmt.format(v)} $weightUnit"
        }
    }

    val bwDisplay = remember(summary.bodyWeightKgUsed, isLbs) {
        if (isLbs) {
            "${(summary.bodyWeightKgUsed * 2.20462).roundToInt()} lbs"
        } else {
            if (summary.bodyWeightKgUsed % 1.0 == 0.0) {
                "${summary.bodyWeightKgUsed.toInt()} kg"
            } else {
                "${String.format(Locale.US, "%.1f", summary.bodyWeightKgUsed)} kg"
            }
        }
    }

    val brightCrimson = readableAccentText(vc.accent, isDark = true)
    val crispBorder = vc.onMedia.copy(alpha = 0.24f)
    val subtleDivider = vc.onMedia.copy(alpha = 0.16f)
    val silverLabel = vc.onMedia.copy(alpha = 0.78f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        FrostedGlassPopupSurface(
            accentColor = vc.accent,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .testTag("post_workout_summary_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Session Complete frosted badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(vc.accent.copy(alpha = 0.22f))
                        .border(BorderStroke(1.dp, brightCrimson.copy(alpha = 0.72f)), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = "Workout Complete",
                        tint = brightCrimson,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "WORKOUT COMPLETE",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.onMedia,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "You have completed your workout",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = vc.onMedia,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = summary.sessionTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = silverLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Hero Calories Burned Number (tabular numerals prevent count-up jitter)
                Text(
                    text = numberFmt.format(animatedKcal),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 58.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1.5).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = vc.onMedia,
                    modifier = Modifier.testTag("post_workout_calories_value")
                )
                Text(
                    text = "KCAL BURNED",
                    style = MaterialTheme.typography.labelMedium,
                    color = brightCrimson,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Transparent MET formula caption
                Text(
                    text = "MET × $bwDisplay × ${summary.totalDurationMinutes} min · Synced to Fuel",
                    style = MaterialTheme.typography.labelSmall,
                    color = silverLabel,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 3-Column Metrics Strip — Translucent frosted glass sub-panel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(vc.onMedia.copy(alpha = 0.08f))
                        .border(BorderStroke(1.dp, crispBorder), RoundedCornerShape(18.dp))
                        .padding(vertical = 15.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SummaryStatCell(
                        value = "${summary.totalDurationMinutes} min",
                        label = "DURATION",
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.width(1.dp).height(32.dp).background(subtleDivider))
                    SummaryStatCell(
                        value = "${summary.totalSetsCompleted}",
                        label = "SETS",
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.width(1.dp).height(32.dp).background(subtleDivider))
                    SummaryStatCell(
                        value = formattedVolume,
                        label = "VOLUME",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (summary.entries.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(vc.mediaScrim)
                            .border(BorderStroke(1.dp, crispBorder), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text(
                            text = "SESSION BREAKDOWN (${summary.entries.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = silverLabel,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.9.sp
                        )
                        summary.entries.take(6).forEach { entry ->
                            val itemKcal = TrainingIntelligence.effectiveCaloriesForLog(entry, summary.bodyWeightKgUsed)
                            val metaText = when {
                                entry.sets > 0 && entry.reps > 0 -> "${entry.sets}×${entry.reps}"
                                entry.durationMinutes > 0 -> "${entry.durationMinutes} min"
                                else -> entry.activityCategory
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(brightCrimson)
                                    )
                                    Text(
                                        text = entry.exercise,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vc.onMedia,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$metaText · $itemKcal kcal",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = silverLabel
                                )
                            }
                        }
                        if (summary.entries.size > 6) {
                            Text(
                                text = "+${summary.entries.size - 6} more logged today",
                                style = MaterialTheme.typography.labelSmall,
                                color = silverLabel
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (onShareStory != null) {
                    PrimaryAccentButton(
                        text = "Share to Instagram Story",
                        icon = Icons.Filled.Share,
                        onClick = {
                            haptics.select()
                            onDismiss()
                            onShareStory()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_workout_share_story_button")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    IosSecondaryButton(
                        text = "Done & Sync to Fuel",
                        icon = Icons.Filled.Check,
                        onClick = {
                            haptics.success()
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_workout_summary_done_button")
                    )
                } else {
                    PrimaryAccentButton(
                        text = "Done & Sync to Fuel",
                        icon = Icons.Filled.Check,
                        onClick = {
                            haptics.success()
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_workout_summary_done_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = vc.onMedia,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = vc.onMedia.copy(alpha = 0.78f),
            letterSpacing = 0.7.sp
        )
    }
}
