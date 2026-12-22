package com.example.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.core.CardioSessionEntity
import com.example.domain.CardioCalorieCalculator
import com.example.domain.CardioIntensity
import com.example.domain.CardioModality
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.max

/**
 * Full-screen ACSM + MET Cardio Session Logger with live stopwatch, manual presets (15/20/30/45 min),
 * Active vs Total calorie toggle, optional distance and machine calorie override.
 */
@Composable
fun CardioSessionScreen(
    bodyWeightKg: Double,
    recentSessions: List<CardioSessionEntity> = emptyList(),
    onSaveSession: (CardioSessionEntity) -> Unit,
    onClose: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var modality by remember { mutableStateOf(CardioModality.TREADMILL) }
    var intensity by remember { mutableStateOf(CardioIntensity.MODERATE) }
    var durationMinutesText by remember { mutableStateOf("30") }
    var speedKmhText by remember { mutableStateOf("9.0") }
    var inclineText by remember { mutableStateOf("6.0") }
    var distanceKmText by remember { mutableStateOf("") }
    var machineOverrideText by remember { mutableStateOf("") }
    var activeOnlyMode by remember { mutableStateOf(true) }

    var timerRunning by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(timerRunning) {
        while (timerRunning) {
            delay(1000L)
            elapsedSeconds += 1
            val mins = max(1, (elapsedSeconds + 30) / 60)
            if (elapsedSeconds % 60 == 0) {
                durationMinutesText = mins.toString()
            }
        }
    }

    val effectiveMinutes = (durationMinutesText.toDoubleOrNull() ?: 0.0).coerceAtLeast(
        if (elapsedSeconds >= 30) elapsedSeconds / 60.0 else 0.0
    )
    val speedKmh = (speedKmhText.toDoubleOrNull() ?: 6.0).coerceIn(1.0, 28.0)
    val inclinePct = (inclineText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 25.0)
    val overrideKcal = machineOverrideText.toIntOrNull()?.takeIf { it > 0 }
    val distanceKm = distanceKmText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val estimate = remember(modality, intensity, effectiveMinutes, speedKmh, inclinePct, bodyWeightKg, activeOnlyMode, overrideKcal) {
        if (modality == CardioModality.TREADMILL) {
            CardioCalorieCalculator.calculateTreadmill(
                speedKmh = speedKmh,
                inclinePercent = inclinePct,
                durationMinutes = effectiveMinutes,
                bodyWeightKg = bodyWeightKg,
                activeOnly = activeOnlyMode,
                machineOverrideKcal = overrideKcal
            )
        } else {
            CardioCalorieCalculator.calculateNonTreadmill(
                modality = modality,
                intensity = intensity,
                durationMinutes = effectiveMinutes,
                bodyWeightKg = bodyWeightKg,
                activeOnly = activeOnlyMode,
                machineOverrideKcal = overrideKcal
            )
        }
    }

    val timerDisplay = remember(elapsedSeconds) {
        val m = elapsedSeconds / 60
        val s = elapsedSeconds % 60
        String.format("%02d:%02d", m, s)
    }

    BackHandler {
        haptics.tap()
        onClose()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        onClose()
                    },
                    modifier = Modifier.testTag("cardio_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close cardio logger", tint = vc.foreground)
                }
                Text(
                    text = "Cardio",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live calorie readout card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(vc.surfaceElevated)
                        .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(22.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (estimate.isOverrideApplied) "MACHINE OVERRIDE" else if (activeOnlyMode) "ACTIVE BURN" else "TOTAL BURN",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.accent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = String.format("%.1f MET", estimate.metValue),
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "${estimate.displayedCalories} kcal",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
                    )
                    Text(
                        text = if (modality == CardioModality.TREADMILL) {
                            val modeLabel = if (speedKmh < 7.0) "ACSM Walk" else "ACSM Run"
                            "$modeLabel · ${String.format("%.1f", speedKmh)} km/h @ ${String.format("%.1f", inclinePct)}%"
                        } else {
                            "${modality.label} · ${intensity.label}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }

                // Live timer control strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(vc.surfaceElevated)
                        .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "LIVE TIMER",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = timerDisplay,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = vc.foreground
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                haptics.tap()
                                timerRunning = false
                                elapsedSeconds = 0
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cardio_timer_reset")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Reset timer", tint = vc.muted, modifier = Modifier.size(18.dp))
                        }
                        Button(
                            onClick = {
                                haptics.select()
                                timerRunning = !timerRunning
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = vc.accent, contentColor = vc.onAccent),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cardio_timer_toggle")
                        ) {
                            Icon(
                                imageVector = if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (timerRunning) "Pause timer" else "Start timer",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Modality selector
                Text(
                    text = "Activity",
                    style = MaterialTheme.typography.labelLarge,
                    color = vc.muted,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardioModality.entries.forEach { item ->
                        val selected = modality == item
                        Surface(
                            onClick = {
                                haptics.select()
                                modality = item
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) vc.accentSoft else vc.surfaceElevated,
                            border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("cardio_modality_${item.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) vc.accent else vc.foreground,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Manual duration presets
                Text(
                    text = "Duration",
                    style = MaterialTheme.typography.labelLarge,
                    color = vc.muted,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 20, 30, 45).forEach { preset ->
                        val selected = durationMinutesText == preset.toString()
                        Surface(
                            onClick = {
                                haptics.select()
                                durationMinutesText = preset.toString()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) vc.accentSoft else vc.surfaceElevated,
                            border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("cardio_preset_$preset")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$preset min",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) vc.accent else vc.foreground,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = durationMinutesText,
                    onValueChange = { durationMinutesText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = { Text("Minutes") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = vc.accent,
                        unfocusedBorderColor = vc.border,
                        focusedTextColor = vc.foreground,
                        unfocusedTextColor = vc.foreground
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("cardio_duration_input")
                )

                if (modality == CardioModality.TREADMILL) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = speedKmhText,
                            onValueChange = { speedKmhText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            label = { Text("Speed (km/h)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = vc.accent,
                                unfocusedBorderColor = vc.border,
                                focusedTextColor = vc.foreground,
                                unfocusedTextColor = vc.foreground
                            ),
                            modifier = Modifier.weight(1f).testTag("cardio_speed_input")
                        )
                        OutlinedTextField(
                            value = inclineText,
                            onValueChange = { inclineText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            label = { Text("Incline (%)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = vc.accent,
                                unfocusedBorderColor = vc.border,
                                focusedTextColor = vc.foreground,
                                unfocusedTextColor = vc.foreground
                            ),
                            modifier = Modifier.weight(1f).testTag("cardio_incline_input")
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CardioIntensity.entries.forEach { lvl ->
                            val selected = intensity == lvl
                            Surface(
                                onClick = {
                                    haptics.select()
                                    intensity = lvl
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) vc.accentSoft else vc.surfaceElevated,
                                border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("cardio_intensity_${lvl.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = lvl.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) vc.accent else vc.foreground,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Active vs Total toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(vc.surfaceElevated)
                        .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Active calories only",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = vc.foreground
                        )
                        Text(
                            text = "Subtracts resting burn (MET − 1.0)",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                    Switch(
                        checked = activeOnlyMode,
                        onCheckedChange = {
                            haptics.select()
                            activeOnlyMode = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = vc.onAccent,
                            checkedTrackColor = vc.accent
                        ),
                        modifier = Modifier.testTag("cardio_active_mode_switch")
                    )
                }

                // Optional Distance & Machine Override
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = distanceKmText,
                        onValueChange = { distanceKmText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Distance km (opt)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = vc.accent,
                            unfocusedBorderColor = vc.border,
                            focusedTextColor = vc.foreground,
                            unfocusedTextColor = vc.foreground
                        ),
                        modifier = Modifier.weight(1f).testTag("cardio_distance_input")
                    )
                    OutlinedTextField(
                        value = machineOverrideText,
                        onValueChange = { machineOverrideText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Machine kcal (opt)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = vc.accent,
                            unfocusedBorderColor = vc.border,
                            focusedTextColor = vc.foreground,
                            unfocusedTextColor = vc.foreground
                        ),
                        modifier = Modifier.weight(1f).testTag("cardio_override_input")
                    )
                }

                if (recentSessions.isNotEmpty()) {
                    Text(
                        text = "RECENT CARDIO",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    recentSessions.take(4).forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(vc.surfaceElevated)
                                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${s.modality.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }} · ${s.durationMinutes} min",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = vc.foreground
                                )
                                Text(text = s.dateKey, style = MaterialTheme.typography.bodySmall, color = vc.muted)
                            }
                            Text(
                                text = "${s.caloriesBurned} kcal",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = vc.accent
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    val mins = max(1, effectiveMinutes.toInt())
                    val entity = CardioSessionEntity(
                        id = UUID.randomUUID().toString(),
                        dateKey = DateUtils.localDateKey(),
                        modality = modality.name,
                        intensity = intensity.name,
                        durationMinutes = mins,
                        speedKmh = if (modality == CardioModality.TREADMILL) speedKmh else 0.0,
                        inclinePercent = if (modality == CardioModality.TREADMILL) inclinePct else 0.0,
                        distanceKm = distanceKm,
                        isActiveCaloriesMode = activeOnlyMode,
                        caloriesBurned = estimate.displayedCalories,
                        machineCalorieOverride = overrideKcal
                    )
                    haptics.success()
                    onSaveSession(entity)
                },
                enabled = effectiveMinutes >= 1.0,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = vc.accent, contentColor = vc.onAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("cardio_save_button")
            ) {
                Icon(Icons.Filled.DirectionsRun, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Log Cardio · ${estimate.displayedCalories} kcal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
