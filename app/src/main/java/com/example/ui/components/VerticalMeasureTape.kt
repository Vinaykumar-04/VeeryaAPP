package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Tactile vertical measuring-tape ruler pinned along the left side of the screen.
 * Supports smooth drag + fling inertia, magnetic tick snapping, subtle tick haptics,
 * and integer or decimal step scales (Age, Height, Weight, Target Weight).
 */
@Composable
fun VerticalMeasureTape(
    value: Float,
    minValue: Float,
    maxValue: Float,
    step: Float,
    majorStepInterval: Int,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    tickSpacingDp: Dp = 14.dp,
    accentColor: Color = VeeryaTheme.colors.accent,
    labelFormatter: (Float) -> String = { v ->
        if (abs(v - v.roundToInt()) < 0.01f) v.roundToInt().toString() else String.format(Locale.US, "%.1f", v)
    },
    accessibilityLabel: String = "Vertical measuring tape"
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val safeStep = step.coerceAtLeast(0.1f)
    val totalSteps = ((maxValue - minValue) / safeStep).roundToInt().coerceAtLeast(1)
    val tickSpacingPx = with(density) { tickSpacingDp.toPx() }
    val clampedIndex = ((value - minValue) / safeStep).roundToInt().coerceIn(0, totalSteps)

    val scrollIndexAnim = remember(minValue, maxValue, safeStep) {
        Animatable(clampedIndex.toFloat())
    }
    val currentOnValueChange = rememberUpdatedState(onValueChange)
    val currentLabelFormatter = rememberUpdatedState(labelFormatter)
    val lastHapticIndex = remember(minValue, maxValue, safeStep) {
        intArrayOf(clampedIndex)
    }

    // Keep tape synced when value changes externally (e.g., unit switch or +/- button)
    LaunchedEffect(clampedIndex, minValue, maxValue, safeStep) {
        if (!scrollIndexAnim.isRunning && abs(scrollIndexAnim.value - clampedIndex.toFloat()) > 0.45f) {
            lastHapticIndex[0] = clampedIndex
            scrollIndexAnim.animateTo(
                targetValue = clampedIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    val emitTickIfChanged: (Float) -> Unit = { rawIdx ->
        val snapped = rawIdx.roundToInt().coerceIn(0, totalSteps)
        if (snapped != lastHapticIndex[0]) {
            lastHapticIndex[0] = snapped
            val fraction = snapped.toFloat() / totalSteps.toFloat()
            haptics.sliderStep(fraction)
            val newValue = (minValue + snapped * safeStep).coerceIn(minValue, maxValue)
            currentOnValueChange.value(newValue)
        }
    }

    val labelStyle = remember(vc.muted) {
        TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = vc.muted
        )
    }
    val activeLabelStyle = remember(vc.foreground) {
        TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = vc.foreground
        )
    }
    val fadeBg = if (vc.isDark) com.example.ui.theme.PureOledBlack else vc.background

    Box(
        modifier = modifier
            .width(106.dp)
            .fillMaxHeight()
            .semantics {
                contentDescription = accessibilityLabel
                stateDescription = currentLabelFormatter.value(value)
            }
            .pointerInput(minValue, maxValue, safeStep, tickSpacingPx) {
                val velocityTracker = VelocityTracker()
                val decay = exponentialDecay<Float>(frictionMultiplier = 1.65f)
                detectVerticalDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        scope.launch { scrollIndexAnim.stop() }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        // Dragging finger DOWN moves ruler downward -> decreases value (higher numbers up)
                        // Dragging finger UP moves ruler upward -> increases value
                        val deltaIndex = -dragAmount / tickSpacingPx
                        val next = (scrollIndexAnim.value + deltaIndex).coerceIn(0f, totalSteps.toFloat())
                        scope.launch {
                            scrollIndexAnim.snapTo(next)
                            emitTickIfChanged(next)
                        }
                    },
                    onDragEnd = {
                        val velY = velocityTracker.calculateVelocity().y
                        val indexVelocity = (-velY / tickSpacingPx).coerceIn(-45f, 45f)
                        scope.launch {
                            scrollIndexAnim.updateBounds(0f, totalSteps.toFloat())
                            scrollIndexAnim.animateDecay(
                                initialVelocity = indexVelocity,
                                animationSpec = decay
                            ) {
                                emitTickIfChanged(this.value)
                            }
                            val targetIdx = scrollIndexAnim.value.roundToInt().coerceIn(0, totalSteps)
                            scrollIndexAnim.animateTo(
                                targetValue = targetIdx.toFloat(),
                                animationSpec = spring(
                                    dampingRatio = 0.82f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                            emitTickIfChanged(targetIdx.toFloat())
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            val targetIdx = scrollIndexAnim.value.roundToInt().coerceIn(0, totalSteps)
                            scrollIndexAnim.animateTo(
                                targetValue = targetIdx.toFloat(),
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
                            )
                            emitTickIfChanged(targetIdx.toFloat())
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val currentIdx = scrollIndexAnim.value
            val halfVisibleSteps = (size.height / (2f * tickSpacingPx)).toInt() + 2
            val startIdx = (currentIdx.toInt() - halfVisibleSteps).coerceAtLeast(0)
            val endIdx = (currentIdx.toInt() + halfVisibleSteps).coerceAtMost(totalSteps)

            // Subtle tape spine line on left
            drawLine(
                color = vc.border.copy(alpha = 0.72f),
                start = Offset(10.dp.toPx(), 0f),
                end = Offset(10.dp.toPx(), size.height),
                strokeWidth = 1.dp.toPx()
            )

            val majorLen = 36.dp.toPx()
            val midLen = 22.dp.toPx()
            val minorLen = 13.dp.toPx()
            val railLeft = 10.dp.toPx()
            val midInterval = if (majorStepInterval % 2 == 0) majorStepInterval / 2 else -1

            for (i in startIdx..endIdx) {
                val y = centerY + (i - currentIdx) * tickSpacingPx
                if (y < -20f || y > size.height + 20f) continue

                val distFromCenter = abs(y - centerY) / (size.height * 0.5f)
                val edgeAlpha = (1f - distFromCenter * distFromCenter).coerceIn(0.10f, 1f)
                val isSelected = abs(i - currentIdx) < 0.45f
                val isMajor = i % majorStepInterval == 0
                val isMid = midInterval > 0 && !isMajor && i % midInterval == 0

                val tickLen = when {
                    isSelected -> majorLen + 8.dp.toPx()
                    isMajor -> majorLen
                    isMid -> midLen
                    else -> minorLen
                }
                val tickColor = when {
                    isSelected -> accentColor
                    isMajor -> vc.foreground.copy(alpha = 0.78f * edgeAlpha)
                    isMid -> vc.muted.copy(alpha = 0.65f * edgeAlpha)
                    else -> vc.muted.copy(alpha = 0.36f * edgeAlpha)
                }
                val strokeW = when {
                    isSelected -> 2.8.dp.toPx()
                    isMajor -> 2.dp.toPx()
                    else -> 1.2.dp.toPx()
                }

                drawLine(
                    color = tickColor,
                    start = Offset(railLeft, y),
                    end = Offset(railLeft + tickLen, y),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )

                if (isMajor) {
                    val v = (minValue + i * safeStep).coerceIn(minValue, maxValue)
                    val label = currentLabelFormatter.value(v)
                    val style = (if (isSelected) activeLabelStyle else labelStyle)
                        .copy(
                            color = (if (isSelected) vc.foreground else vc.muted)
                                .copy(alpha = (if (isSelected) 1f else 0.78f) * edgeAlpha)
                        )
                    val measured = textMeasurer.measure(label, style)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = railLeft + majorLen + 10.dp.toPx(),
                            y = y - measured.size.height / 2f
                        )
                    )
                }
            }

            // Ambient accent glow at fixed center indicator needle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.32f),
                        Color.Transparent
                    ),
                    center = Offset(railLeft + majorLen * 0.55f, centerY),
                    radius = 38.dp.toPx()
                ),
                radius = 38.dp.toPx(),
                center = Offset(railLeft + majorLen * 0.55f, centerY)
            )

            // Fixed glowing indicator needle + triangle pointer
            val needleEndX = railLeft + majorLen + 18.dp.toPx()
            drawLine(
                color = accentColor,
                start = Offset(0f, centerY),
                end = Offset(needleEndX, centerY),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            val tri = Path().apply {
                moveTo(0f, centerY - 6.dp.toPx())
                lineTo(10.dp.toPx(), centerY)
                lineTo(0f, centerY + 6.dp.toPx())
                close()
            }
            drawPath(path = tri, color = accentColor)
        }

        // Top and bottom soft edge fade gradients
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to fadeBg,
                        0.16f to Color.Transparent,
                        0.84f to Color.Transparent,
                        1.0f to fadeBg
                    )
                )
        )
    }
}
