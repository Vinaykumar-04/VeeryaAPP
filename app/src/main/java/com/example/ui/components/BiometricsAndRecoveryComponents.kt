package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.BiometricTrendPoint
import com.example.data.WellnessLog
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WatchVitalsDeckCard(
    todayLog: WellnessLog?,
    isPro: Boolean,
    isSyncing: Boolean,
    onSyncWatch: () -> Unit,
    onOpenManualEdit: () -> Unit,
    onOpenPaywall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    LumaBentoCard(
        modifier = modifier.testTag("watch_vitals_card"),
        accentHighlight = isPro && todayLog?.hasWatchBiometrics == true,
        contentPadding = PaddingValues(16.dp)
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
                Icon(
                    imageVector = Icons.Filled.Watch,
                    contentDescription = "Watch Vitals",
                    tint = vc.accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Watch Vitals",
                    style = MaterialTheme.typography.titleMedium,
                    color = vc.foreground
                )
                if (!isPro) {
                    ProBadgeChip()
                } else if (!todayLog?.vitalsSource.isNullOrBlank()) {
                    PillBadge(
                        text = todayLog?.vitalsSource ?: "Watch",
                        accentColor = vc.cyan
                    )
                }
            }

            if (isPro) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = {
                            haptics.tap()
                            onOpenManualEdit()
                        },
                        shape = CircleShape,
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("vitals_manual_edit_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit vitals",
                                tint = vc.muted,
                                modifier = Modifier.size(15.dp)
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
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("vitals_sync_watch_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = vc.accent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Sync,
                                    contentDescription = "Sync watch",
                                    tint = vc.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = if (isSyncing) "Sync" else "Sync",
                                style = MaterialTheme.typography.labelLarge,
                                color = vc.foreground
                            )
                        }
                    }
                }
            } else {
                Surface(
                    onClick = {
                        haptics.tap()
                        onOpenPaywall()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accent,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .testTag("vitals_unlock_pro_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Unlock Pro",
                            tint = vc.onAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Unlock",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.onAccent
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2x2 Glossy Vitals KPI Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VitalMiniTile(
                label = "HEART RATE",
                value = if (isPro) todayLog?.heartRateBpm?.toString() ?: "--" else "••",
                unit = "bpm",
                icon = Icons.Filled.Favorite,
                tint = vc.rose,
                locked = !isPro,
                onClick = if (isPro) onOpenManualEdit else onOpenPaywall,
                modifier = Modifier.weight(1f)
            )
            VitalMiniTile(
                label = "RESTING HR",
                value = if (isPro) todayLog?.restingHeartRateBpm?.toString() ?: "--" else "••",
                unit = "bpm",
                icon = Icons.Filled.MonitorHeart,
                tint = vc.amber,
                locked = !isPro,
                onClick = if (isPro) onOpenManualEdit else onOpenPaywall,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VitalMiniTile(
                label = "SPO2",
                value = if (isPro) todayLog?.spo2Percent?.let {
                    if (it % 1.0 == 0.0) "${it.toInt()}" else String.format(Locale.US, "%.1f", it)
                } ?: "--" else "••",
                unit = "%",
                icon = Icons.Filled.WaterDrop,
                tint = vc.cyan,
                locked = !isPro,
                onClick = if (isPro) onOpenManualEdit else onOpenPaywall,
                modifier = Modifier.weight(1f)
            )
            VitalMiniTile(
                label = "HRV",
                value = if (isPro) todayLog?.hrvRmssdMs?.roundToInt()?.toString() ?: "--" else "••",
                unit = "ms",
                icon = Icons.Filled.Air,
                tint = vc.green,
                locked = !isPro,
                onClick = if (isPro) onOpenManualEdit else onOpenPaywall,
                modifier = Modifier.weight(1f)
            )
        }

        // Optional Sleep Stages + Respiratory Strip (when synced on Pro)
        if (isPro) {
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
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(vc.surfaceField),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (deep > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(deep.toFloat())
                                    .height(7.dp)
                                    .background(vc.indigo)
                            )
                        }
                        if (rem > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(rem.toFloat())
                                    .height(7.dp)
                                    .background(vc.purple)
                            )
                        }
                        if (light > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(light.toFloat())
                                    .height(7.dp)
                                    .background(vc.cyan.copy(alpha = 0.55f))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (totalStages > 0) {
                        Text(
                            text = "DEEP ${deep}m · REM ${rem}m · LIGHT ${light}m",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.muted
                        )
                    }
                    if (resp != null) {
                        Text(
                            text = "RESP ${String.format(Locale.US, "%.1f", resp)}/m",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.cyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VitalMiniTile(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    tint: Color,
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(vc.surfaceElevated.copy(alpha = if (vc.isDark) 0.52f else 0.78f))
            .border(BorderStroke(1.dp, vc.border.copy(alpha = 0.7f)), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = if (locked) Icons.Filled.Lock else icon,
                contentDescription = label,
                tint = if (locked) vc.muted else tint,
                modifier = Modifier.size(14.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = if (locked) vc.muted else vc.foreground,
                maxLines = 1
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

@Composable
fun SevenDayBiometricsCard(
    trends: List<BiometricTrendPoint>,
    isPro: Boolean,
    onOpenPaywall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var selectedTab by remember { mutableStateOf("Score") }
    val tabs = listOf("Score", "Sleep", "HRV", "RHR")

    val values: List<Float?> = remember(trends, selectedTab) {
        trends.map { pt ->
            when (selectedTab) {
                "Sleep" -> pt.sleepHours?.toFloat()
                "HRV" -> pt.hrvRmssdMs?.toFloat()
                "RHR" -> pt.restingHrBpm?.toFloat()
                else -> pt.readinessScore?.toFloat()
            }
        }
    }
    val nonNull = values.filterNotNull()
    val maxVal = when (selectedTab) {
        "Sleep" -> 10f
        "HRV" -> (nonNull.maxOrNull() ?: 90f).coerceAtLeast(80f)
        "RHR" -> (nonNull.maxOrNull() ?: 85f).coerceAtLeast(85f)
        else -> 100f
    }
    val avgLabel = if (nonNull.isEmpty()) {
        "--"
    } else {
        val avg = nonNull.average()
        when (selectedTab) {
            "Sleep" -> String.format(Locale.US, "%.1fh", avg)
            "HRV" -> "${avg.roundToInt()} ms"
            "RHR" -> "${avg.roundToInt()} bpm"
            else -> "${avg.roundToInt()}"
        }
    }
    val barTint = when (selectedTab) {
        "Sleep" -> vc.indigo
        "HRV" -> vc.green
        "RHR" -> vc.amber
        else -> vc.accent
    }

    LumaBentoCard(
        modifier = modifier.testTag("seven_day_biometrics_card"),
        contentPadding = PaddingValues(16.dp)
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
                Text(
                    text = "7D Trend",
                    style = MaterialTheme.typography.titleMedium,
                    color = vc.foreground
                )
                if (!isPro) ProBadgeChip()
            }
            Text(
                text = if (isPro) "AVG $avgLabel" else "PRO",
                style = MaterialTheme.typography.labelMedium,
                color = if (isPro) barTint else vc.muted
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        IosSegmentedControl(
            options = tabs,
            selectedOption = selectedTab,
            onSelect = { tab ->
                haptics.select()
                if (!isPro && (tab == "HRV" || tab == "RHR")) {
                    onOpenPaywall()
                } else {
                    selectedTab = tab
                }
            },
            testTagPrefix = "biometric_trend_tab"
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            trends.forEachIndexed { idx, point ->
                val raw = values.getOrNull(idx)
                val fraction = if (raw != null && maxVal > 0f) {
                    (raw / maxVal).coerceIn(0.12f, 1f)
                } else {
                    0.08f
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height((56f * fraction).dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (raw == null) vc.surfaceField
                                else if (point.isToday) barTint
                                else barTint.copy(alpha = 0.55f)
                            )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = point.dayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (point.isToday) vc.foreground else vc.muted
                    )
                }
            }
        }
    }
}

@Composable
fun BreathingRecoveryCard(
    onOpenBreathing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    LumaBentoCard(
        modifier = modifier.testTag("breathing_recovery_card"),
        onClick = {
            haptics.tap()
            onOpenBreathing()
        },
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(vc.cyan.copy(alpha = 0.16f))
                        .border(BorderStroke(1.dp, vc.cyan.copy(alpha = 0.45f)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Spa,
                        contentDescription = "Breathing Orb",
                        tint = vc.cyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Breathe",
                        style = MaterialTheme.typography.titleMedium,
                        color = vc.foreground
                    )
                    Text(
                        text = "4-4-4-4 · 4-7-8",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted
                    )
                }
            }

            PillBadge(
                text = "Start",
                accentColor = vc.cyan,
                leadingIcon = Icons.Filled.PlayArrow
            )
        }
    }
}

@Composable
fun BreathingRecoveryDialog(
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var pattern by remember { mutableStateOf("Box") } // Box (4-4-4-4) or Calm (4-7-8)
    var running by remember { mutableStateOf(true) }
    var phaseLabel by remember { mutableStateOf("Inhale") }
    var countdown by remember { mutableIntStateOf(4) }
    var targetScale by remember { mutableStateOf(1.0f) }
    var phaseDurationMs by remember { mutableIntStateOf(4000) }
    var cyclesCompleted by remember { mutableIntStateOf(0) }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = phaseDurationMs, easing = FastOutSlowInEasing),
        label = "breath_orb_scale"
    )

    LaunchedEffect(running, pattern) {
        if (!running) {
            phaseLabel = "Ready"
            targetScale = 0.62f
            phaseDurationMs = 500
            return@LaunchedEffect
        }
        val phases = if (pattern == "Box") {
            listOf(
                Triple("Inhale", 4, 1.0f),
                Triple("Hold", 4, 1.0f),
                Triple("Exhale", 4, 0.56f),
                Triple("Hold", 4, 0.56f)
            )
        } else {
            listOf(
                Triple("Inhale", 4, 1.0f),
                Triple("Hold", 7, 1.0f),
                Triple("Exhale", 8, 0.54f)
            )
        }
        while (running) {
            for ((label, seconds, scale) in phases) {
                phaseLabel = label
                phaseDurationMs = seconds * 1000
                targetScale = scale
                haptics.select()
                for (sec in seconds downTo 1) {
                    countdown = sec
                    delay(1000L)
                }
            }
            cyclesCompleted += 1
            haptics.success()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        LumaBentoCard(
            accentHighlight = true,
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Breathe",
                    style = MaterialTheme.typography.headlineSmall,
                    color = vc.foreground
                )
                IconButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = vc.muted
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            IosSegmentedControl(
                options = listOf("Box", "Calm"),
                selectedOption = pattern,
                onSelect = {
                    haptics.select()
                    pattern = it
                },
                testTagPrefix = "breath_pattern"
            )

            Spacer(modifier = Modifier.height(22.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(200.dp)) {
                    val maxRadius = size.minDimension * 0.48f
                    val currentRadius = maxRadius * animatedScale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                vc.accent.copy(alpha = 0.34f),
                                vc.cyan.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = currentRadius * 1.15f
                        ),
                        radius = currentRadius * 1.15f,
                        center = center
                    )
                    drawCircle(
                        color = vc.border.copy(alpha = 0.45f),
                        radius = maxRadius,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(vc.cyan, vc.accent, vc.cyan)
                        ),
                        radius = currentRadius,
                        center = center,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (running) "$countdown" else "•",
                        style = MaterialTheme.typography.displaySmall,
                        color = vc.foreground
                    )
                    Text(
                        text = phaseLabel.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.cyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CYCLES · $cyclesCompleted",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted
                )
                Surface(
                    onClick = {
                        haptics.tap()
                        running = !running
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accent,
                    modifier = Modifier.heightIn(min = 42.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (running) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = if (running) "Pause" else "Start",
                            tint = vc.onAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (running) "Pause" else "Start",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.onAccent
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ManualVitalsSheetDialog(
    initialLog: WellnessLog?,
    onSave: (hr: Int?, rhr: Int?, spo2: Double?, hrv: Double?, resp: Double?) -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var hrText by remember { mutableStateOf(initialLog?.heartRateBpm?.toString().orEmpty()) }
    var rhrText by remember { mutableStateOf(initialLog?.restingHeartRateBpm?.toString().orEmpty()) }
    var spo2Text by remember { mutableStateOf(initialLog?.spo2Percent?.toString().orEmpty()) }
    var hrvText by remember { mutableStateOf(initialLog?.hrvRmssdMs?.roundToInt()?.toString().orEmpty()) }
    var respText by remember { mutableStateOf(initialLog?.respiratoryRateRpm?.toString().orEmpty()) }

    Dialog(onDismissRequest = onDismiss) {
        LumaBentoCard(
            accentHighlight = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Vitals",
                    style = MaterialTheme.typography.headlineSmall,
                    color = vc.foreground
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = vc.muted)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StyledTextField(
                    value = hrText,
                    onValueChange = { hrText = it.filter(Char::isDigit).take(3) },
                    label = "HR (bpm)",
                    placeholder = "72",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                StyledTextField(
                    value = rhrText,
                    onValueChange = { rhrText = it.filter(Char::isDigit).take(3) },
                    label = "RHR (bpm)",
                    placeholder = "58",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StyledTextField(
                    value = spo2Text,
                    onValueChange = { spo2Text = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = "SpO2 (%)",
                    placeholder = "98",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                StyledTextField(
                    value = hrvText,
                    onValueChange = { hrvText = it.filter(Char::isDigit).take(3) },
                    label = "HRV (ms)",
                    placeholder = "64",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            StyledTextField(
                value = respText,
                onValueChange = { respText = it.filter { c -> c.isDigit() || c == '.' }.take(4) },
                label = "Resp (/min)",
                placeholder = "14.5",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Spacer(modifier = Modifier.height(14.dp))

            PrimaryAccentButton(
                text = "Save Vitals",
                onClick = {
                    haptics.success()
                    onSave(
                        hrText.toIntOrNull(),
                        rhrText.toIntOrNull(),
                        spo2Text.toDoubleOrNull(),
                        hrvText.toDoubleOrNull(),
                        respText.toDoubleOrNull()
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_manual_vitals_button")
            )
        }
    }
}
