package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BodyWeightEntry
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.VeeryaTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Compact obsidian Body Weight & Target Progress card with a live Canvas trend curve.
 * Tapping "Weigh In" opens QuickWeighInSheet powered by VerticalMeasureTape.
 */
@Composable
fun BodyWeightProgressCard(
    currentWeightKg: Double,
    targetWeightKg: Double,
    weightHistory: List<BodyWeightEntry>,
    weightUnit: String,
    onOpenWeighIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val isLbs = weightUnit == "lbs"
    val unitLabel = if (isLbs) "lbs" else "kg"
    val toDisplay: (Double) -> Double = { kg -> if (isLbs) kg * 2.20462 else kg }

    val safeCurrent = currentWeightKg.coerceIn(30.0, 220.0)
    val hasTarget = targetWeightKg in 30.0..220.0
    val effectiveTarget = if (hasTarget) targetWeightKg else safeCurrent

    val diffDisplay = toDisplay(effectiveTarget - safeCurrent)
    val deltaText = when {
        !hasTarget -> "Set a target"
        abs(diffDisplay) < 0.2 -> "On target"
        diffDisplay < 0 -> String.format(Locale.US, "-%.1f %s left", abs(diffDisplay), unitLabel)
        else -> String.format(Locale.US, "+%.1f %s to build", diffDisplay, unitLabel)
    }

    val progressFraction = remember(weightHistory, safeCurrent, effectiveTarget, hasTarget) {
        if (!hasTarget) return@remember 0f
        val startWeight = weightHistory.firstOrNull()?.weightKg ?: safeCurrent
        val totalSpan = abs(effectiveTarget - startWeight)
        if (totalSpan < 0.2) {
            if (abs(effectiveTarget - safeCurrent) < 0.2) 1f else 0.5f
        } else {
            val done = totalSpan - abs(effectiveTarget - safeCurrent)
            (done / totalSpan).toFloat().coerceIn(0.05f, 1f)
        }
    }
    val animProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "weight_goal_progress"
    )

    val seriesPoints = remember(weightHistory, safeCurrent) {
        val sorted = weightHistory.sortedBy { it.dateKey }.takeLast(24)
        if (sorted.isEmpty()) listOf(BodyWeightEntry("Today", safeCurrent)) else sorted
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = vc.surfaceElevated,
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("body_weight_progress_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(vc.accent.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(size.width * 0.88f, 0f),
                            radius = size.width * 0.65f
                        ),
                        radius = size.width * 0.65f,
                        center = Offset(size.width * 0.88f, 0f)
                    )
                }
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Label + Live Delta + Weigh In button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(vc.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonitorWeight,
                            contentDescription = "Body weight progress",
                            tint = vc.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "BODY WEIGHT",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasTarget && abs(diffDisplay) < 0.2) vc.green else vc.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    onClick = {
                        haptics.tap()
                        onOpenWeighIn()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accent,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_weigh_in_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Log weight",
                            tint = vc.onAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Weigh In",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = vc.onAccent
                        )
                    }
                }
            }

            // Big Display Numerals: Current vs Target
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = formatWeightValue(toDisplay(safeCurrent)),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 36.sp,
                        letterSpacing = (-1.2).sp,
                        color = vc.foreground,
                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = unitLabel,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = vc.accent,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                if (hasTarget) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "TARGET",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "${formatWeightValue(toDisplay(effectiveTarget))} $unitLabel",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = vc.foreground
                        )
                    }
                }
            }

            // Live Cubic Trend Curve with Dashed Target Line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(vc.surfaceField)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                val accent = vc.accent
                val green = vc.green
                val muted = vc.muted
                val fg = vc.foreground
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val values = seriesPoints.map { toDisplay(it.weightKg) }
                    val targetVal = toDisplay(effectiveTarget)
                    val allVals = if (hasTarget) values + targetVal else values
                    val rawMin = allVals.minOrNull() ?: 60.0
                    val rawMax = allVals.maxOrNull() ?: 80.0
                    val span = (rawMax - rawMin).coerceAtLeast(3.0)
                    val padMin = rawMin - span * 0.20
                    val padMax = rawMax + span * 0.20
                    val range = (padMax - padMin).coerceAtLeast(1.0)

                    fun yFor(v: Double): Float {
                        val norm = ((v - padMin) / range).toFloat().coerceIn(0f, 1f)
                        return size.height * (1f - norm)
                    }

                    // Dashed Target Weight line
                    if (hasTarget) {
                        val ty = yFor(targetVal)
                        drawLine(
                            color = green.copy(alpha = 0.65f),
                            start = Offset(0f, ty),
                            end = Offset(size.width, ty),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }

                    if (values.size == 1) {
                        val py = yFor(values.first())
                        drawLine(
                            color = accent.copy(alpha = 0.35f),
                            start = Offset(0f, py),
                            end = Offset(size.width, py),
                            strokeWidth = 2.dp.toPx()
                        )
                        drawCircle(
                            color = accent.copy(alpha = 0.28f),
                            radius = 9.dp.toPx(),
                            center = Offset(size.width * 0.5f, py)
                        )
                        drawCircle(
                            color = accent,
                            radius = 4.5.dp.toPx(),
                            center = Offset(size.width * 0.5f, py)
                        )
                    } else {
                        val stepX = size.width / (values.size - 1).coerceAtLeast(1)
                        val pts = values.mapIndexed { idx, v -> Offset(idx * stepX, yFor(v)) }

                        val linePath = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                val prev = pts[i - 1]
                                val curr = pts[i]
                                val midX = (prev.x + curr.x) / 2f
                                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                            }
                        }

                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(pts.last().x, size.height)
                            lineTo(pts.first().x, size.height)
                            close()
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent)
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = accent,
                            style = Stroke(
                                width = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        pts.forEachIndexed { idx, pt ->
                            val isLast = idx == pts.lastIndex
                            if (isLast) {
                                drawCircle(accent.copy(alpha = 0.30f), radius = 8.dp.toPx(), center = pt)
                                drawCircle(fg, radius = 4.2.dp.toPx(), center = pt)
                            } else {
                                drawCircle(accent.copy(alpha = 0.85f), radius = 2.8.dp.toPx(), center = pt)
                            }
                        }
                    }
                }
            }

            if (hasTarget) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(vc.surfaceField)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animProgress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(vc.accent, vc.green)
                                )
                            )
                    )
                }
            } else {
                Text(
                    text = "Tap Weigh In to log daily progress and set a target.",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
            }

            if (seriesPoints.size >= 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = seriesPoints.first().dateKey.takeLast(5),
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "${seriesPoints.size} logs · Latest ${seriesPoints.last().dateKey.takeLast(5)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

/**
 * Slide-up Quick Weigh-In Sheet powered by the reusable left-side VerticalMeasureTape.
 * Lets users log today's weight or adjust their target weight with tactile fling physics.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickWeighInSheet(
    initialWeightKg: Double,
    initialTargetWeightKg: Double,
    weightUnit: String,
    onSave: (weightKg: Double, targetWeightKg: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var editingTarget by remember { mutableStateOf(false) }
    var unit by remember(weightUnit) { mutableStateOf(if (weightUnit == "lbs") "lbs" else "kg") }
    var draftWeightKg by remember(initialWeightKg) {
        mutableDoubleStateOf(initialWeightKg.coerceIn(35.0, 180.0))
    }
    var draftTargetKg by remember(initialTargetWeightKg, initialWeightKg) {
        val seed = if (initialTargetWeightKg in 35.0..180.0) initialTargetWeightKg else initialWeightKg.coerceIn(35.0, 180.0)
        mutableDoubleStateOf(seed)
    }

    val isLbs = unit == "lbs"
    val activeKg = if (editingTarget) draftTargetKg else draftWeightKg
    val shownVal = if (isLbs) (activeKg * 2.20462).roundToInt().toFloat() else activeKg.toFloat()
    val diffKg = draftTargetKg - draftWeightKg
    val deltaText = when {
        abs(diffKg) < 0.25 -> "Maintain current weight"
        diffKg < 0 -> {
            val d = if (isLbs) "${(-diffKg * 2.20462).roundToInt()} lbs" else "${formatWeightValue(-diffKg)} kg"
            "-$d to goal"
        }
        else -> {
            val d = if (isLbs) "${(diffKg * 2.20462).roundToInt()} lbs" else "${formatWeightValue(diffKg)} kg"
            "+$d build target"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = vc.surfaceElevated,
        contentColor = vc.foreground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode toggle: Today vs Target
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(vc.surfaceField)
                    .border(1.dp, vc.border, RoundedCornerShape(999.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(false to "Today's Weight", true to "Target Weight").forEach { (isTarget, label) ->
                    val selected = editingTarget == isTarget
                    Surface(
                        onClick = {
                            haptics.select()
                            editingTarget = isTarget
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) vc.accent else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) vc.onAccent else vc.muted
                            )
                        }
                    }
                }
            }

            // Left-side vertical measuring tape + big readout stage
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(vc.background)
                    .border(1.dp, vc.border, RoundedCornerShape(22.dp))
                    .padding(end = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VerticalMeasureTape(
                    value = shownVal,
                    minValue = if (isLbs) 77f else 35f,
                    maxValue = if (isLbs) 397f else 180f,
                    step = if (isLbs) 1f else 0.5f,
                    majorStepInterval = 10,
                    labelFormatter = { v -> v.roundToInt().toString() },
                    onValueChange = { v ->
                        val nextKg = (((if (isLbs) v / 2.20462 else v.toDouble()) * 2.0).roundToInt() / 2.0)
                            .coerceIn(35.0, 180.0)
                        if (editingTarget) draftTargetKg = nextKg else draftWeightKg = nextKg
                    },
                    accessibilityLabel = if (editingTarget) "Target weight tape" else "Current weight tape",
                    modifier = Modifier.fillMaxHeight()
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (editingTarget) "Target" else "Today",
                        fontFamily = ClaudeSerifFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = vc.foreground
                    )

                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isLbs) "${shownVal.roundToInt()}" else formatWeightValue(activeKg),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 52.sp,
                            letterSpacing = (-1.6).sp,
                            color = vc.foreground
                        )
                        Text(
                            text = unit,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = vc.accent,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                haptics.sliderStep(0.3f)
                                val delta = if (isLbs) 1.0 / 2.20462 else 0.5
                                val next = (((activeKg - delta) * 2.0).roundToInt() / 2.0).coerceAtLeast(35.0)
                                if (editingTarget) draftTargetKg = next else draftWeightKg = next
                            },
                            shape = CircleShape,
                            color = vc.surfaceElevated,
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease weight", tint = vc.foreground)
                            }
                        }
                        Surface(
                            onClick = {
                                haptics.sliderStep(0.7f)
                                val delta = if (isLbs) 1.0 / 2.20462 else 0.5
                                val next = (((activeKg + delta) * 2.0).roundToInt() / 2.0).coerceAtMost(180.0)
                                if (editingTarget) draftTargetKg = next else draftWeightKg = next
                            },
                            shape = CircleShape,
                            color = vc.surfaceElevated,
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase weight", tint = vc.foreground)
                            }
                        }
                        Surface(
                            onClick = {
                                haptics.select()
                                unit = if (isLbs) "kg" else "lbs"
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = vc.surfaceField,
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(unit.uppercase(Locale.US), fontWeight = FontWeight.Bold, color = vc.foreground)
                            }
                        }
                    }
                }
            }

            PrimaryAccentButton(
                text = "Save Weigh-In",
                icon = Icons.Rounded.Check,
                onClick = {
                    haptics.success()
                    onSave(draftWeightKg, draftTargetKg)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_weigh_in_button")
            )
        }
    }
}

private fun formatWeightValue(v: Double): String {
    return if (abs(v - v.roundToInt()) < 0.05) {
        v.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", v)
    }
}
