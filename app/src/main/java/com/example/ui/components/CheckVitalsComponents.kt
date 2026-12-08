package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BiometricTrendPoint
import com.example.data.WarriorRewardRank
import com.example.data.WellnessLog
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 60-Second Guided Vagal / HRV Recovery & Pulse Check.
 * Works on any phone with zero smartwatch dependency:
 * - Guided 4s Inhale • 4s Hold • 6s Exhale cadence ring
 * - Optional tap-to-measure pulse BPM counter (measures real intervals)
 * - Post-session Resting HR & Recovery Feel log awarding +15 XP
 */
@Composable
fun VagalPulseCheckCard(
    todayLog: WellnessLog?,
    todayKey: String,
    onCompleteCheckIn: (restingHrBpm: Int?, recoveryFeel: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    val totalSeconds = 60
    val cycleSeconds = 14 // 4s Inhale + 4s Hold + 6s Exhale

    var isRunning by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var showLogPanel by remember { mutableStateOf(false) }

    var pulseBpm by remember(todayLog?.restingHeartRateBpm) {
        mutableIntStateOf((todayLog?.restingHeartRateBpm ?: 64).coerceIn(38, 130))
    }
    var recoveryFeel by remember { mutableStateOf("Calm") }
    val tapTimestamps = remember { mutableStateListOf<Long>() }

    val doneToday = todayLog?.vagalCheckCompletedDate == todayKey

    // 1-second timer tick with subtle phase transition haptics
    LaunchedEffect(isRunning, elapsedSeconds) {
        if (!isRunning) return@LaunchedEffect
        if (elapsedSeconds >= totalSeconds) {
            isRunning = false
            showLogPanel = true
            haptics.milestone()
            return@LaunchedEffect
        }
        val phaseSec = elapsedSeconds % cycleSeconds
        if (phaseSec == 0 || phaseSec == 4 || phaseSec == 8) {
            haptics.select()
        }
        delay(1000L)
        elapsedSeconds += 1
    }

    val remainingSeconds = (totalSeconds - elapsedSeconds).coerceAtLeast(0)
    val cyclePos = elapsedSeconds % cycleSeconds
    val (phaseLabel, phaseRemaining, targetBreathScale, phaseColor) = when {
        !isRunning && elapsedSeconds == 0 -> Quad("Ready", 60, 0.56f, vc.cyan)
        !isRunning && elapsedSeconds >= totalSeconds -> Quad("Complete", 0, 0.72f, vc.green)
        cyclePos < 4 -> Quad("Inhale", 4 - cyclePos, 0.94f, vc.cyan)
        cyclePos < 8 -> Quad("Hold", 8 - cyclePos, 0.94f, vc.indigo)
        else -> Quad("Exhale", 14 - cyclePos, 0.54f, vc.green)
    }

    val animatedBreathScale by animateFloatAsState(
        targetValue = targetBreathScale,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "vagal_breath_scale"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (elapsedSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "vagal_ring_progress"
    )

    LumaBentoCard(
        modifier = modifier.testTag("wellness_vagal_pulse_card"),
        accentHighlight = isRunning || !doneToday,
        contentPadding = PaddingValues(18.dp)
    ) {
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
                Icon(
                    imageVector = Icons.Filled.SelfImprovement,
                    contentDescription = "Vagal Pulse Check",
                    tint = vc.cyan,
                    modifier = Modifier.size(19.dp)
                )
                Column {
                    Text(
                        text = "60s Vagal & Pulse Check",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Inhale 4s · Hold 4s · Exhale 6s",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }
            }

            PillBadge(
                text = if (doneToday) "Done ✓" else "+${WarriorRewardRank.XP_VAGAL_PULSE_CHECK} XP",
                accentColor = if (doneToday) vc.green else vc.accent
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Minimalist Breathing & Countdown Ring
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(158.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(148.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 7.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = (size.minDimension / 2f) - strokePx - 8.dp.toPx()

                    // Breathing aura circle
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                phaseColor.copy(alpha = if (vc.zenMode) 0.14f else 0.28f),
                                phaseColor.copy(alpha = 0.04f)
                            ),
                            center = center,
                            radius = (maxRadius * animatedBreathScale).coerceAtLeast(10f)
                        ),
                        radius = (maxRadius * animatedBreathScale).coerceAtLeast(10f),
                        center = center
                    )

                    // Base track
                    drawArc(
                        color = vc.surfaceField,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // 60s progress sweep
                    drawArc(
                        color = phaseColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = phaseLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = phaseColor,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = if (isRunning) "${phaseRemaining}s" else "${remainingSeconds}s",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
                    )
                    Text(
                        text = if (isRunning) "${remainingSeconds}s left" else "No watch needed",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Timer controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PrimaryAccentButton(
                text = when {
                    isRunning -> "Pause"
                    elapsedSeconds in 1 until totalSeconds -> "Resume"
                    elapsedSeconds >= totalSeconds -> "Restart 60s"
                    else -> "Start 60s Check"
                },
                icon = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                onClick = {
                    haptics.tap()
                    if (elapsedSeconds >= totalSeconds) {
                        elapsedSeconds = 0
                        showLogPanel = false
                        isRunning = true
                    } else {
                        isRunning = !isRunning
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("vagal_start_pause_button")
            )

            if (elapsedSeconds > 0 && !isRunning) {
                Surface(
                    onClick = {
                        haptics.tap()
                        elapsedSeconds = 0
                        showLogPanel = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = vc.surfaceField,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vagal_reset_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reset 60s timer",
                            tint = vc.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = {
                    haptics.select()
                    isRunning = false
                    showLogPanel = !showLogPanel
                },
                shape = RoundedCornerShape(14.dp),
                color = if (showLogPanel) vc.cyan.copy(alpha = 0.16f) else vc.surfaceField,
                border = BorderStroke(1.dp, if (showLogPanel) vc.cyan else vc.border),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("vagal_toggle_log_button")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (showLogPanel) "Hide" else "Log Pulse",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (showLogPanel) vc.cyan else vc.foreground
                    )
                }
            }
        }

        // Post-session Resting HR & Recovery Check-In Drawer
        AnimatedVisibility(visible = showLogPanel) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosHairlineDivider(insetStart = 0.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "RESTING PULSE (BPM)",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted
                        )
                        Text(
                            text = "Tap rhythmically with your wrist pulse or adjust",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                }

                // BPM stepper + real tap-to-measure pulse helper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            haptics.tap()
                            pulseBpm = (pulseBpm - 1).coerceAtLeast(38)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = vc.surfaceField,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("vagal_bpm_minus")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "−",
                                style = MaterialTheme.typography.titleLarge,
                                color = vc.foreground
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(vc.surfaceField)
                            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$pulseBpm bpm",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = vc.foreground
                        )
                    }

                    Surface(
                        onClick = {
                            haptics.tap()
                            pulseBpm = (pulseBpm + 1).coerceAtMost(130)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = vc.surfaceField,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("vagal_bpm_plus")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.titleLarge,
                                color = vc.foreground
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            haptics.tap()
                            val now = System.currentTimeMillis()
                            if (tapTimestamps.isNotEmpty() && now - tapTimestamps.last() > 2500L) {
                                tapTimestamps.clear()
                            }
                            tapTimestamps.add(now)
                            if (tapTimestamps.size > 8) {
                                tapTimestamps.removeAt(0)
                            }
                            if (tapTimestamps.size >= 4) {
                                val spanMs = tapTimestamps.last() - tapTimestamps.first()
                                val intervals = tapTimestamps.size - 1
                                if (spanMs > 0L) {
                                    val avgBeatMs = spanMs.toDouble() / intervals.toDouble()
                                    pulseBpm = (60000.0 / avgBeatMs).roundToInt().coerceIn(38, 130)
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = vc.rose.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, vc.rose.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vagal_tap_pulse_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = "Tap to measure pulse",
                                tint = vc.rose,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Tap Beat",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = vc.rose
                            )
                        }
                    }
                }

                // Post-session feel chips
                Text(
                    text = "HOW DOES YOUR NERVOUS SYSTEM FEEL?",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Calm", "Balanced", "Wired").forEach { feel ->
                        val selected = recoveryFeel == feel
                        val chipColor = when (feel) {
                            "Calm" -> vc.green
                            "Balanced" -> vc.cyan
                            else -> vc.amber
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) chipColor.copy(alpha = 0.18f) else vc.surfaceField)
                                .border(
                                    BorderStroke(1.dp, if (selected) chipColor else vc.border),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    haptics.select()
                                    recoveryFeel = feel
                                }
                                .testTag("vagal_feel_${feel.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = feel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) chipColor else vc.muted
                            )
                        }
                    }
                }

                PrimaryAccentButton(
                    text = if (doneToday) "Update Pulse Check" else "Save & Claim +${WarriorRewardRank.XP_VAGAL_PULSE_CHECK} XP",
                    icon = Icons.Filled.Check,
                    onClick = {
                        haptics.milestone()
                        onCompleteCheckIn(pulseBpm, recoveryFeel)
                        showLogPanel = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vagal_save_checkin_button")
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * 3-Tap Morning Recovery Check-In (Energy, Muscle Soreness, Stress).
 * Feeds directly into TrainingIntelligence.computeDailyReadiness(...) for phone-only and watch users.
 */
@Composable
fun MorningRecoveryCheckInCard(
    energy: Int?,
    soreness: Int?,
    stress: Int?,
    onSelect: (energy: Int?, soreness: Int?, stress: Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val answeredCount = listOf(energy, soreness, stress).count { it != null }

    LumaBentoCard(
        modifier = modifier.testTag("wellness_morning_checkin_card"),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Morning Recovery Check-In",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground
                )
                Text(
                    text = "3 taps · Feeds directly into your Readiness Score",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
            }
            PillBadge(
                text = "$answeredCount/3",
                accentColor = if (answeredCount == 3) vc.green else vc.accent
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        CheckInTriRow(
            label = "ENERGY",
            options = listOf(1 to "Low", 2 to "Steady", 3 to "High"),
            selectedValue = energy,
            activeColor = vc.green,
            testTagPrefix = "checkin_energy",
            onPick = { picked ->
                haptics.select()
                onSelect(picked, soreness, stress)
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        CheckInTriRow(
            label = "MUSCLE SORENESS",
            options = listOf(1 to "Fresh", 2 to "Moderate", 3 to "Sore"),
            selectedValue = soreness,
            activeColor = vc.cyan,
            testTagPrefix = "checkin_soreness",
            onPick = { picked ->
                haptics.select()
                onSelect(energy, picked, stress)
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        CheckInTriRow(
            label = "STRESS",
            options = listOf(1 to "Calm", 2 to "Normal", 3 to "High"),
            selectedValue = stress,
            activeColor = vc.amber,
            testTagPrefix = "checkin_stress",
            onPick = { picked ->
                haptics.select()
                onSelect(energy, soreness, picked)
            }
        )
    }
}

@Composable
private fun CheckInTriRow(
    label: String,
    options: List<Pair<Int, String>>,
    selectedValue: Int?,
    activeColor: Color,
    testTagPrefix: String,
    onPick: (Int) -> Unit
) {
    val vc = VeeryaTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (scoreVal, title) ->
                val selected = selectedValue == scoreVal
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) activeColor.copy(alpha = 0.18f) else vc.surfaceField)
                        .border(
                            BorderStroke(1.dp, if (selected) activeColor else vc.border),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onPick(scoreVal) }
                        .testTag("${testTagPrefix}_$scoreVal"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) activeColor else vc.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Biometric Vitals Overview Card (Resting HR, HRV, Sleep Duration, SpO2).
 * Supports Health Connect smartwatch sync AND graceful phone-only manual logging.
 */
@Composable
fun VitalsOverviewCard(
    todayLog: WellnessLog?,
    sleepHours: Double,
    isPro: Boolean,
    isSyncing: Boolean,
    onSyncWatch: () -> Unit,
    onOpenManualEdit: () -> Unit,
    onOpenBedtimePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    val sleepDisplay = if (sleepHours % 1.0 == 0.0) {
        sleepHours.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", sleepHours)
    }

    LumaBentoCard(
        modifier = modifier.testTag("wellness_vitals_overview_card"),
        accentHighlight = todayLog?.hasWatchBiometrics == true,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Biometric Vitals",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground
                )
                Text(
                    text = todayLog?.vitalsSource?.takeIf { it.isNotBlank() }?.let { "Source: $it" }
                        ?: "Sync watch or log manually on any phone",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = {
                        haptics.tap()
                        onOpenManualEdit()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("vitals_overview_manual_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Log vitals manually",
                            tint = vc.foreground,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Log",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.foreground
                        )
                    }
                }

                Surface(
                    onClick = {
                        if (!isSyncing) {
                            haptics.tap()
                            onSyncWatch()
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accentSoft,
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("vitals_overview_sync_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 2.dp,
                                color = vc.accent
                            )
                        } else {
                            Icon(
                                imageVector = if (isPro) Icons.Filled.Sync else Icons.Filled.Watch,
                                contentDescription = "Sync smartwatch via Health Connect",
                                tint = vc.accent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "Sync",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = vc.accent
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
            VitalsMetricTile(
                label = "RESTING HR",
                value = todayLog?.restingHeartRateBpm?.toString() ?: "--",
                unit = "bpm",
                icon = Icons.Filled.MonitorHeart,
                tint = vc.rose,
                onClick = onOpenManualEdit,
                modifier = Modifier
                    .weight(1f)
                    .testTag("vital_tile_rhr")
            )
            VitalsMetricTile(
                label = "HRV",
                value = todayLog?.hrvRmssdMs?.roundToInt()?.toString() ?: "--",
                unit = "ms",
                icon = Icons.Filled.Air,
                tint = vc.green,
                onClick = onOpenManualEdit,
                modifier = Modifier
                    .weight(1f)
                    .testTag("vital_tile_hrv")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VitalsMetricTile(
                label = "SLEEP",
                value = sleepDisplay,
                unit = "hrs",
                icon = Icons.Filled.Bedtime,
                tint = vc.indigo,
                onClick = onOpenBedtimePicker,
                modifier = Modifier
                    .weight(1f)
                    .testTag("vital_tile_sleep")
            )
            VitalsMetricTile(
                label = "SPO2",
                value = todayLog?.spo2Percent?.let {
                    if (it % 1.0 == 0.0) "${it.toInt()}" else String.format(Locale.US, "%.1f", it)
                } ?: "--",
                unit = "%",
                icon = Icons.Filled.WaterDrop,
                tint = vc.cyan,
                onClick = onOpenManualEdit,
                modifier = Modifier
                    .weight(1f)
                    .testTag("vital_tile_spo2")
            )
        }

        val deep = todayLog?.deepSleepMinutes ?: 0
        val rem = todayLog?.remSleepMinutes ?: 0
        val light = todayLog?.lightSleepMinutes ?: 0
        val totalStages = deep + rem + light
        val resp = todayLog?.respiratoryRateRpm
        if (totalStages > 0 || resp != null) {
            Spacer(modifier = Modifier.height(12.dp))
            if (totalStages > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(vc.surfaceField),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (deep > 0) Box(Modifier.weight(deep.toFloat()).height(6.dp).background(vc.indigo))
                    if (rem > 0) Box(Modifier.weight(rem.toFloat()).height(6.dp).background(vc.purple))
                    if (light > 0) Box(Modifier.weight(light.toFloat()).height(6.dp).background(vc.cyan.copy(alpha = 0.55f)))
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (totalStages > 0) {
                    Text(
                        text = "DEEP ${deep}m · REM ${rem}m · LIGHT ${light}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted
                    )
                }
                if (resp != null) {
                    Text(
                        text = "RESP ${String.format(Locale.US, "%.1f", resp)}/m",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.cyan
                    )
                }
            }
        }
    }
}

@Composable
private fun VitalsMetricTile(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    Column(
        modifier = modifier
            .heightIn(min = 82.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(vc.surfaceField)
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
            .clickable {
                haptics.tap()
                onClick()
            }
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = vc.foreground
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
    }
}

/**
 * Compact 7-Day Vitals Sparkline Card (Readiness, RHR, HRV, Sleep, SpO2).
 * Renders a smooth minimalist Canvas sparkline open to both phone-only and watch users.
 */
@Composable
fun VitalsSevenDaySparklineCard(
    trends: List<BiometricTrendPoint>,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    val metrics = listOf("Readiness", "RHR", "HRV", "Sleep", "SpO2")
    var selectedMetric by remember { mutableStateOf("Readiness") }

    val lineColor = when (selectedMetric) {
        "Readiness" -> vc.green
        "RHR" -> vc.rose
        "HRV" -> vc.cyan
        "Sleep" -> vc.indigo
        else -> vc.amber
    }

    val unitSuffix = when (selectedMetric) {
        "Readiness" -> ""
        "RHR" -> " bpm"
        "HRV" -> " ms"
        "Sleep" -> "h"
        else -> "%"
    }

    val rawValues: List<Double?> = remember(trends, selectedMetric) {
        trends.map { point ->
            when (selectedMetric) {
                "Readiness" -> point.readinessScore?.toDouble()
                "RHR" -> point.restingHrBpm?.toDouble()
                "HRV" -> point.hrvRmssdMs
                "Sleep" -> point.sleepHours
                else -> point.spo2Percent
            }
        }
    }
    val nonNullValues = rawValues.filterNotNull()
    val avgDisplay = if (nonNullValues.isNotEmpty()) {
        val avg = nonNullValues.average()
        if (selectedMetric == "Sleep") {
            String.format(Locale.US, "%.1f%s", avg, unitSuffix)
        } else {
            "${avg.roundToInt()}$unitSuffix"
        }
    } else {
        "--"
    }

    LumaBentoCard(
        modifier = modifier.testTag("wellness_7day_sparkline_card"),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "7-Day Vitals Trend",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground
                )
                Text(
                    text = "7-day avg: $avgDisplay",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
            }
            PillBadge(text = selectedMetric, accentColor = lineColor)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            metrics.forEach { metric ->
                val chosen = metric == selectedMetric
                Surface(
                    onClick = {
                        haptics.select()
                        selectedMetric = metric
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (chosen) lineColor.copy(alpha = 0.18f) else vc.surfaceField,
                    border = BorderStroke(1.dp, if (chosen) lineColor else vc.border),
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .testTag("sparkline_metric_${metric.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = metric,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                            color = if (chosen) lineColor else vc.muted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (nonNullValues.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(vc.surfaceField.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Log or sync $selectedMetric to see your 7-day trend curve.",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            val minVal = (nonNullValues.minOrNull() ?: 0.0)
            val maxVal = (nonNullValues.maxOrNull() ?: 100.0)
            val span = (maxVal - minVal).takeIf { it > 0.01 } ?: 10.0

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                val count = rawValues.size.coerceAtLeast(2)
                val stepX = size.width / (count - 1).toFloat()
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                // Subtle horizontal baseline
                drawLine(
                    color = vc.border.copy(alpha = 0.55f),
                    start = Offset(0f, size.height - bottomPad),
                    end = Offset(size.width, size.height - bottomPad),
                    strokeWidth = 1.dp.toPx()
                )

                val points = mutableListOf<Offset>()
                rawValues.forEachIndexed { idx, value ->
                    if (value != null) {
                        val norm = ((value - minVal) / span).toFloat().coerceIn(0f, 1f)
                        val x = idx * stepX
                        val y = topPad + (1f - norm) * usableHeight
                        points.add(Offset(x, y))
                    }
                }

                if (points.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            val prev = points[i - 1]
                            val curr = points[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, size.height - bottomPad)
                        lineTo(points.first().x, size.height - bottomPad)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.24f),
                                lineColor.copy(alpha = 0.01f)
                            )
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                points.forEachIndexed { idx, pt ->
                    val isLast = idx == points.lastIndex
                    drawCircle(
                        color = if (isLast) lineColor else vc.surfaceElevated,
                        radius = if (isLast) 4.5.dp.toPx() else 3.2.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = lineColor,
                        radius = if (isLast) 4.5.dp.toPx() else 3.2.dp.toPx(),
                        center = pt,
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                trends.forEach { pt ->
                    Text(
                        text = pt.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (pt.isToday) lineColor else vc.muted
                    )
                }
            }
        }
    }
}
