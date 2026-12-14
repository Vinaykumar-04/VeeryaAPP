package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import com.example.data.StepLog
import com.example.sensor.StepSensorStatus
import com.example.ui.components.IosIconTile
import com.example.ui.components.IosLargeTitleHeader
import com.example.ui.components.LinearAccentProgress
import com.example.ui.components.LumaArcGauge
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.PillBadge
import com.example.ui.components.PrimaryAccentButton
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.components.SectionHeading
import com.example.ui.components.StyledTextField
import com.example.ui.components.rememberDebouncedAction
import com.example.ui.components.sanitizeBoundedDigits
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun StepsScreen(
    stepLog: StepLog,
    sensorStatus: StepSensorStatus,
    onRefreshStepPermission: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onSaveSteps: (steps: Int, target: Int) -> Unit,
    backLabel: String = "Back",
    onBack: (() -> Unit)? = null,
    customization: com.example.data.AppCustomization = com.example.data.AppCustomization(),
    isPro: Boolean = false
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var stepsInput by remember { mutableStateOf(stepLog.steps.toString()) }
    var targetInput by remember { mutableStateOf(stepLog.target.toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionDeniedOnce = !granted
        onRefreshStepPermission()
    }

    LaunchedEffect(stepLog.steps, stepLog.target) {
        stepsInput = stepLog.steps.toString()
        targetInput = stepLog.target.toString()
    }

    val safeTarget = stepLog.target.coerceAtLeast(1)
    val progressFraction = min(stepLog.steps.toFloat() / safeTarget.toFloat(), 1f)
    val progressPct = (progressFraction * 100f).roundToInt()
    val remainingSteps = max(stepLog.target - stepLog.steps, 0)
    val estimatedKm = String.format(Locale.US, "%.1f", stepLog.steps * 0.00076)
    val estimatedKcal = (stepLog.steps * 0.04).roundToInt()
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosLargeTitleHeader(
            title = "Steps",
            backLabel = backLabel,
            onBack = onBack?.let { back ->
                {
                    haptics.tap()
                    back()
                }
            },
            trailing = {
                PillBadge(
                    text = if (sensorStatus.isTracking) "Live" else "Steps",
                    accentColor = if (sensorStatus.isTracking) vc.green else vc.accent
                )
            }
        )

        com.example.ui.components.ScheduleQuoteWhisper(
            context = com.example.data.QuoteScreenContext.STEPS,
            customization = customization,
            isPro = isPro
        )

        // LUMINOUS MOVEMENT HERO BENTO CARD
        LumaBentoCard(
            accentHighlight = true,
            cornerRadius = 28.dp,
            modifier = Modifier.testTag("steps_summary_card"),
            contentPadding = PaddingValues(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STEPS",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted
                )
                PillBadge(
                    text = "$progressPct%",
                    accentColor = if (progressPct >= 100) vc.green else vc.accent
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                LumaArcGauge(
                    progressFraction = progressFraction,
                    scoreText = numberFmt.format(stepLog.steps),
                    caption = "Steps",
                    accentColor = if (progressPct >= 100) vc.green else vc.accent,
                    size = 188.dp
                )
            }

            Text(
                text = if (remainingSteps == 0) {
                    "Goal hit"
                } else {
                    "${numberFmt.format(remainingSteps)} left"
                },
                style = MaterialTheme.typography.bodySmall,
                color = vc.muted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))
            LinearAccentProgress(
                progressFraction = progressFraction,
                color = if (progressPct >= 100) vc.green else vc.accent,
                height = 6.dp
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StepMetricPill(
                    icon = Icons.Filled.Route,
                    label = "Dist",
                    value = "$estimatedKm km",
                    tint = vc.cyan,
                    modifier = Modifier.weight(1f)
                )
                StepMetricPill(
                    icon = Icons.Filled.LocalFireDepartment,
                    label = "Burn",
                    value = "$estimatedKcal kcal",
                    tint = vc.orange,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val readableQuickAccent = readableAccentText(vc.accent, vc.isDark)
                listOf(250, 500, 1000).forEach { delta ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.94f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "step_quick_$delta"
                    )
                    val debouncedQuickAdd = rememberDebouncedAction(300L) {
                        val prevSteps = stepLog.steps
                        val nextSteps = (prevSteps + delta).coerceAtMost(200_000)
                        val halfTarget = safeTarget / 2
                        val crossedMilestone = (prevSteps < halfTarget && nextSteps >= halfTarget) ||
                            (prevSteps < safeTarget && nextSteps >= safeTarget)
                        if (crossedMilestone) haptics.milestone() else haptics.select()
                        validationError = null
                        onSaveSteps(nextSteps, stepLog.target)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(vc.surfaceField)
                            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = debouncedQuickAdd
                            )
                            .minimumInteractiveComponentSize()
                            .testTag("steps_quick_add_$delta")
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+${numberFmt.format(delta)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = readableQuickAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // DEVICE HARDWARE STEP SENSOR CARD
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading(
                title = "Device Step Sensor",
                trailing = if (sensorStatus.isTracking) "Active" else if (sensorStatus.isHardwareAvailable) "Ready" else "Unavailable"
            )
            LumaBentoCard(
                modifier = Modifier.testTag("steps_sensor_card"),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IosIconTile(
                        icon = if (sensorStatus.isHardwareAvailable) Icons.Filled.Sensors else Icons.Filled.SensorsOff,
                        backgroundColor = if (sensorStatus.isTracking) vc.green else vc.accent,
                        size = 42.dp,
                        iconSize = 20.dp
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sensorStatus.sensorType.displayLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = vc.foreground
                        )
                        Text(
                            text = if (sensorStatus.isTracking) "Streaming live steps" else if (sensorStatus.isHardwareAvailable) "Hardware detected" else "No hardware pedometer",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (sensorStatus.isTracking) vc.green else vc.muted
                        )
                    }

                    if (sensorStatus.isHardwareAvailable && sensorStatus.hasPermission) {
                        Switch(
                            checked = sensorStatus.autoSyncEnabled,
                            onCheckedChange = { enabled ->
                                haptics.select()
                                onToggleAutoSync(enabled)
                            },
                            modifier = Modifier.testTag("steps_sensor_toggle"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = vc.green,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = vc.surfaceField,
                                uncheckedBorderColor = vc.border
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when {
                    !sensorStatus.isHardwareAvailable -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(vc.surfaceField.copy(alpha = 0.65f))
                                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "This device does not expose a hardware step counter or step detector sensor. You can continue logging steps manually below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                        }
                    }

                    !sensorStatus.hasPermission -> {
                        Text(
                            text = "Grant Physical Activity access so Veerya Charya can automatically read your device's built-in step counter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                        if (permissionDeniedOnce) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(vc.dangerBg)
                                    .border(BorderStroke(1.dp, vc.dangerBorder), RoundedCornerShape(16.dp))
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "Physical Activity permission was denied. Tap below to try again or allow it in Android App Settings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.dangerText
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        PrimaryAccentButton(
                            text = "Enable Device Step Sensor",
                            icon = Icons.Filled.Sensors,
                            onClick = {
                                haptics.tap()
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                } else {
                                    onRefreshStepPermission()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("steps_enable_sensor_button")
                        )
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(vc.surfaceField.copy(alpha = 0.65f))
                                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = if (sensorStatus.isTracking) {
                                    "Listening to ${sensorStatus.sensorName}. Steps update automatically as you walk and sync to your cloud log."
                                } else {
                                    "Auto-sync is paused. Turn the switch back on to resume reading ${sensorStatus.sensorName}."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.foreground
                            )
                        }
                    }
                }
            }
        }

        // MANUAL ADJUSTMENT & DAILY GOAL
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading(title = "Manual Adjustment & Goal")
            LumaBentoCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StyledTextField(
                        value = stepsInput,
                        onValueChange = {
                            stepsInput = sanitizeBoundedDigits(it, maxDigits = 6)
                            validationError = null
                        },
                        label = "Steps",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("steps_completed_input")
                    )
                    StyledTextField(
                        value = targetInput,
                        onValueChange = {
                            targetInput = sanitizeBoundedDigits(it, maxDigits = 6)
                            validationError = null
                        },
                        label = "Daily Target",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("steps_target_input")
                    )
                }

                validationError?.let { err ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.dangerText,
                        modifier = Modifier.testTag("steps_validation_error")
                    )
                }

                val debouncedSaveSteps = rememberDebouncedAction(350L) {
                    val stepsVal = stepsInput.toIntOrNull()
                    val targetVal = targetInput.toIntOrNull()
                    when {
                        stepsVal == null || stepsVal !in 0..200_000 -> {
                            validationError = "Enter today's steps between 0 and 200,000."
                            haptics.warning()
                        }
                        targetVal == null || targetVal !in 1_000..100_000 -> {
                            validationError = "Daily step target must be between 1,000 and 100,000."
                            haptics.warning()
                        }
                        else -> {
                            validationError = null
                            val crossedGoal = stepLog.steps < targetVal && stepsVal >= targetVal
                            if (crossedGoal) haptics.milestone() else haptics.success()
                            onSaveSteps(stepsVal, targetVal)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                PrimaryAccentButton(
                    text = "Save Steps & Target",
                    onClick = debouncedSaveSteps,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("steps_save_button")
                )
            }
        }
    }
}

@Composable
private fun StepMetricPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(vc.surfaceField.copy(alpha = 0.55f))
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IosIconTile(icon = icon, backgroundColor = tint, size = 32.dp, iconSize = 16.dp)
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = vc.foreground,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
