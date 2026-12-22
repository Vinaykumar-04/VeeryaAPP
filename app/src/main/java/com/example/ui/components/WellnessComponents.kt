package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.DailyReadiness
import com.example.data.TrainingIntelligence
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DailyReadinessCard(
    readiness: DailyReadiness,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val bandColor = when (readiness.band) {
        "Peak" -> vc.green
        "Primed" -> vc.cyan
        "Steady" -> vc.amber
        else -> vc.rose
    }
    val animatedProgress by animateFloatAsState(
        targetValue = (readiness.score / 100f).coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "readiness_ring"
    )

    LumaBentoCard(
        modifier = modifier,
        accentHighlight = true,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(88.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 9.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    drawArc(
                        color = vc.surfaceField,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(bandColor.copy(alpha = 0.7f), bandColor, bandColor)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${readiness.score}",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
                    )
                    Text(
                        text = "${readiness.signalCount}/${readiness.maxSignals}",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.muted
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Readiness",
                        style = MaterialTheme.typography.headlineSmall,
                        color = vc.foreground
                    )
                    PillBadge(text = readiness.band, accentColor = bandColor)
                }
                Text(
                    text = readiness.guidance,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReadinessDriverChip(
                label = "SLEEP",
                value = "${readiness.sleepScore}%",
                tint = vc.indigo,
                modifier = Modifier.weight(1f)
            )
            ReadinessDriverChip(
                label = "HRV",
                value = readiness.hrvScore?.let { "$it%" } ?: "--",
                tint = vc.green,
                modifier = Modifier.weight(1f)
            )
            ReadinessDriverChip(
                label = "RHR",
                value = readiness.rhrScore?.let { "$it%" } ?: "--",
                tint = vc.amber,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReadinessDriverChip(
                label = "SPO2",
                value = readiness.spo2Score?.let { "$it%" } ?: "--",
                tint = vc.cyan,
                modifier = Modifier.weight(1f)
            )
            ReadinessDriverChip(
                label = "WATER",
                value = "${readiness.hydrationScore}%",
                tint = vc.blue,
                modifier = Modifier.weight(1f)
            )
            ReadinessDriverChip(
                label = "LOAD",
                value = "${readiness.recoveryScore}%",
                tint = vc.accent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ReadinessDriverChip(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(vc.surfaceField)
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = vc.muted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

/**
 * Animated liquid-fill hydration wave tank with surge pulse on each pour.
 */
@Composable
fun HydrationWaveTank(
    currentLiters: Double,
    targetLiters: Double,
    pourPulseKey: Int,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val targetFraction = (currentLiters / targetLiters.coerceAtLeast(0.5)).toFloat().coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "hydration_level"
    )

    val surgeAnim = remember { Animatable(0f) }
    LaunchedEffect(pourPulseKey) {
        if (pourPulseKey > 0) {
            surgeAnim.snapTo(1f)
            surgeAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "water_wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "water_wave_phase"
    )

    val litersFormatted = String.format(Locale.US, "%.2f", currentLiters)
    val targetFormatted = String.format(Locale.US, "%.1f", targetLiters)
    val percent = (targetFraction * 100f).roundToInt()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(vc.surfaceField)
            .border(BorderStroke(1.dp, vc.cyan.copy(alpha = 0.28f)), RoundedCornerShape(20.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val baseLevelY = h * (1f - animatedFill.coerceIn(0.06f, 0.96f))
            val amplitude = (6.dp.toPx() + 9.dp.toPx() * surgeAnim.value) *
                (if (animatedFill > 0.02f) 1f else 0.35f)

            // Back secondary wave
            val backPath = Path().apply {
                moveTo(0f, h)
                var x = 0f
                val step = (w / 48f).coerceAtLeast(6f)
                while (x <= w + step) {
                    val norm = x / w
                    val y = baseLevelY + sin(norm * 2.2 * PI + wavePhase + 1.4).toFloat() * (amplitude * 0.75f)
                    lineTo(x, y)
                    x += step
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                path = backPath,
                color = vc.cyan.copy(alpha = 0.22f)
            )

            // Front primary wave
            val frontPath = Path().apply {
                moveTo(0f, h)
                var x = 0f
                val step = (w / 48f).coerceAtLeast(6f)
                while (x <= w + step) {
                    val norm = x / w
                    val y = baseLevelY + sin(norm * 2.0 * PI + wavePhase).toFloat() * amplitude
                    lineTo(x, y)
                    x += step
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                path = frontPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        vc.cyan.copy(alpha = 0.62f),
                        vc.cyan.copy(alpha = 0.32f)
                    ),
                    startY = baseLevelY,
                    endY = h
                )
            )

            // Subtle rising bubbles during pour surge
            if (surgeAnim.value > 0.05f) {
                val p = 1f - surgeAnim.value
                val bubbleColor = vc.onMedia.copy(alpha = (surgeAnim.value * 0.65f).coerceIn(0f, 0.65f))
                drawCircle(
                    color = bubbleColor,
                    radius = 4.dp.toPx(),
                    center = Offset(w * 0.28f, h - p * (h - baseLevelY))
                )
                drawCircle(
                    color = bubbleColor,
                    radius = 6.dp.toPx(),
                    center = Offset(w * 0.54f, h - (p * 0.85f) * (h - baseLevelY))
                )
                drawCircle(
                    color = bubbleColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(w * 0.74f, h - (p * 1.05f) * (h - baseLevelY))
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DAILY HYDRATION",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.foreground.copy(alpha = 0.8f)
                )
                PillBadge(text = "$percent%", accentColor = vc.cyan)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = litersFormatted,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "L",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = vc.cyan,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Text(
                    text = "Goal ${targetFormatted} L",
                    style = MaterialTheme.typography.labelLarge,
                    color = vc.foreground.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
        }
    }
}

/**
 * Tactile spring-animated water logging button with expanding ripple ring on tap.
 */
@Composable
fun AnimatedWaterPourButton(
    pourLabel: String,
    onPour: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val ripple = remember { Animatable(0f) }

    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(vc.cyan, vc.cyan.copy(alpha = 0.82f))
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onPour()
                scope.launch {
                    scale.snapTo(0.92f)
                    scale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                scope.launch {
                    ripple.snapTo(0f)
                    ripple.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                    )
                }
            }
            .testTag("wellness_log_water_button"),
        contentAlignment = Alignment.Center
    ) {
        if (ripple.value in 0.01f..0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.maxDimension * 0.65f * ripple.value
                drawCircle(
                    color = vc.onMedia.copy(alpha = (1f - ripple.value) * 0.42f),
                    radius = radius,
                    center = center
                )
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.WaterDrop,
                contentDescription = null,
                tint = vc.onBrightSemantic,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Log $pourLabel",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = vc.onBrightSemantic
            )
        }
    }
}

/**
 * Clean Bedtime & Wake Time dialog that auto-calculates sleep duration.
 */
@Composable
fun ManualBedtimePickerDialog(
    initialBedtimeMinutes: Int,
    initialWakeMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (bedtimeMinutes: Int, wakeMinutes: Int, durationHours: Double) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var bedtime by remember { mutableIntStateOf(initialBedtimeMinutes) }
    var wakeTime by remember { mutableIntStateOf(initialWakeMinutes) }
    val computedHours = TrainingIntelligence.calculateSleepHours(bedtime, wakeTime)

    fun shift(value: Int, delta: Int): Int = ((value + delta) % 1440 + 1440) % 1440

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = vc.surfaceElevated,
            border = BorderStroke(1.dp, vc.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Log Sleep Window",
                        style = MaterialTheme.typography.titleLarge,
                        color = vc.foreground
                    )
                    PillBadge(text = "${computedHours}h", accentColor = vc.indigo)
                }

                // BEDTIME STEPPER
                TimeStepperRow(
                    label = "Bedtime",
                    timeText = TrainingIntelligence.formatMinutesOfDay(bedtime),
                    icon = Icons.Filled.Bedtime,
                    tint = vc.indigo,
                    onMinus = {
                        haptics.tap()
                        bedtime = shift(bedtime, -15)
                    },
                    onPlus = {
                        haptics.tap()
                        bedtime = shift(bedtime, 15)
                    }
                )

                // WAKE TIME STEPPER
                TimeStepperRow(
                    label = "Wake Time",
                    timeText = TrainingIntelligence.formatMinutesOfDay(wakeTime),
                    icon = Icons.Filled.WbSunny,
                    tint = vc.amber,
                    onMinus = {
                        haptics.tap()
                        wakeTime = shift(wakeTime, -15)
                    },
                    onPlus = {
                        haptics.tap()
                        wakeTime = shift(wakeTime, 15)
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IosSecondaryButton(
                        text = "Cancel",
                        onClick = {
                            haptics.tap()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryAccentButton(
                        text = "Save ${computedHours}h",
                        onClick = {
                            haptics.success()
                            onConfirm(bedtime, wakeTime, computedHours)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bedtime_picker_save_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeStepperRow(
    label: String,
    timeText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(vc.surfaceField)
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IosIconTile(icon = icon, backgroundColor = tint, size = 34.dp, iconSize = 16.dp)
            Column {
                Text(text = label, style = MaterialTheme.typography.labelMedium, color = vc.muted)
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(
                onClick = onMinus,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(vc.surfaceElevated)
                    .border(BorderStroke(1.dp, vc.border), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Subtract 15 minutes from $label",
                    tint = vc.foreground,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onPlus,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(vc.surfaceElevated)
                    .border(BorderStroke(1.dp, vc.border), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add 15 minutes to $label",
                    tint = vc.foreground,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
