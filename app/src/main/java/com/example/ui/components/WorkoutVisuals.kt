package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExerciseAnimationSpec
import com.example.data.ExerciseAnimationSpecs
import com.example.data.ExerciseEquipmentType
import com.example.data.ExerciseMotionType
import com.example.data.LimbTrajectory
import com.example.data.MuscleGroup
import com.example.ui.theme.VeeryaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Equipment-accurate 60fps biomechanical motion renderer.
 * Every LimbTrajectory + ExerciseEquipmentType has its own explicit kinematic solver —
 * zero generic Push-Up fallback. Dynamically tints active muscles and equipment with the user's
 * active #HEX accent and respects Zen Mode / theme surface settings.
 */
@Composable
fun ExerciseMotionCanvas(
    spec: ExerciseAnimationSpec,
    isPlaying: Boolean = true,
    showPhaseBadge: Boolean = true,
    showEquipmentBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val zenMode = vc.zenMode
    val infinite = rememberInfiniteTransition(label = "exercise_motion_spec")
    val rawPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "motion_phase"
    )
    val rep = if (isPlaying) {
        ((1f - cos(rawPhase * 2f * PI.toFloat())) / 2f).coerceIn(0f, 1f)
    } else {
        0.52f
    }

    val phaseLabel = when {
        spec.isIsometric -> "HOLD"
        rawPhase < 0.44f -> "ECCENTRIC"
        rawPhase < 0.56f -> "PEAK"
        else -> "CONCENTRIC"
    }

    val shape = RoundedCornerShape(vc.cardCornerRadius.coerceAtMost(20.dp))
    val bgBrush = if (zenMode) {
        Brush.verticalGradient(listOf(vc.surfaceElevated, vc.surfaceElevated))
    } else {
        Brush.verticalGradient(
            colors = listOf(
                if (vc.isDark) com.example.ui.theme.StudioPalette.StageSurfaceSoft else com.example.ui.theme.StudioPalette.StageLightTop,
                if (vc.isDark) com.example.ui.theme.StudioPalette.StageDarkBg else com.example.ui.theme.StudioPalette.StageLightBottom
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(1.dp, vc.border), shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val floorY = h * 0.84f
            val bodyColor = if (vc.isDark) com.example.ui.theme.StudioPalette.TextBone else com.example.ui.theme.SwatchInkDark
            val equipmentColor = if (zenMode) vc.muted.copy(alpha = 0.65f) else vc.muted.copy(alpha = 0.78f)
            val accent = vc.accent
            val limbStroke = (w * 0.040f).coerceIn(4.2f, 8.0f)
            val eqStroke = (w * 0.024f).coerceIn(2.6f, 5.2f)
            val jointRadius = limbStroke * 0.58f

            // Subtle architectural grid (minimal in Zen Mode)
            if (!zenMode) {
                val gridColor = (if (vc.isDark) vc.onMedia else vc.mediaScrim).copy(alpha = 0.055f)
                val step = w / 6f
                for (i in 1..5) drawLine(gridColor, Offset(step * i, 0f), Offset(step * i, h), 1f)
                for (j in 1..4) {
                    val y = (h / 5f) * j
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), 1f)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.54f),
                        radius = w * 0.46f
                    ),
                    radius = w * 0.46f,
                    center = Offset(w * 0.5f, h * 0.54f)
                )
            }

            // Floor plane
            drawLine(
                color = vc.muted.copy(alpha = 0.38f),
                start = Offset(w * 0.10f, floorY),
                end = Offset(w * 0.90f, floorY),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )

            fun drawLimb(a: Offset, b: Offset, highlighted: Boolean = false) {
                if (highlighted && !zenMode) {
                    drawLine(accent.copy(alpha = 0.30f), a, b, strokeWidth = limbStroke * 2.0f, cap = StrokeCap.Round)
                }
                drawLine(if (highlighted) accent else bodyColor, a, b, strokeWidth = limbStroke, cap = StrokeCap.Round)
            }

            fun drawJoint(p: Offset, highlighted: Boolean = false) {
                drawCircle(if (highlighted) accent else bodyColor, radius = jointRadius, center = p)
            }

            fun drawHead(p: Offset) {
                val r = (w * 0.064f).coerceIn(6.5f, 12.5f)
                drawCircle(color = bodyColor, radius = r, center = p)
                if (!zenMode) {
                    drawCircle(color = accent.copy(alpha = 0.42f), radius = r + 2f, center = p, style = Stroke(1.4f))
                }
            }

            fun drawDumbbell(center: Offset) {
                val plateW = (w * 0.032f).coerceIn(4f, 8f)
                val plateH = (h * 0.060f).coerceIn(7f, 14f)
                drawLine(accent, Offset(center.x - plateW * 1.1f, center.y), Offset(center.x + plateW * 1.1f, center.y), eqStroke, StrokeCap.Round)
                drawRoundRect(accent, Offset(center.x - plateW * 1.45f, center.y - plateH * 0.5f), Size(plateW * 0.7f, plateH), CornerRadius(3f, 3f))
                drawRoundRect(accent, Offset(center.x + plateW * 0.75f, center.y - plateH * 0.5f), Size(plateW * 0.7f, plateH), CornerRadius(3f, 3f))
            }

            fun drawBarbellPlate(center: Offset, radiusScale: Float = 0.062f) {
                val r = (w * radiusScale).coerceIn(8f, 17f)
                drawCircle(accent.copy(alpha = if (zenMode) 0.14f else 0.24f), r, center)
                drawCircle(accent, r * 0.72f, center, style = Stroke(eqStroke))
                drawCircle(bodyColor, r * 0.18f, center)
            }

            fun drawKettlebell(center: Offset) {
                val r = (w * 0.052f).coerceIn(6f, 12f)
                drawCircle(accent.copy(alpha = 0.28f), r, Offset(center.x, center.y + r * 0.4f))
                drawCircle(accent, r, Offset(center.x, center.y + r * 0.4f), style = Stroke(eqStroke))
                drawArc(
                    color = accent,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.65f, center.y - r * 0.9f),
                    size = Size(r * 1.3f, r * 1.1f),
                    style = Stroke(eqStroke * 0.85f)
                )
            }

            fun drawFlatBench(leftX: Float, rightX: Float, benchY: Float) {
                drawLine(equipmentColor, Offset(leftX, benchY), Offset(rightX, benchY), eqStroke * 1.8f, StrokeCap.Round)
                drawLine(equipmentColor.copy(alpha = 0.7f), Offset(leftX + w * 0.06f, benchY), Offset(leftX + w * 0.06f, floorY), eqStroke)
                drawLine(equipmentColor.copy(alpha = 0.7f), Offset(rightX - w * 0.06f, benchY), Offset(rightX - w * 0.06f, floorY), eqStroke)
            }

            fun drawInclineBench(seatX: Float, seatY: Float, backTopX: Float, backTopY: Float) {
                // Seat pad
                drawLine(equipmentColor, Offset(seatX, seatY), Offset(seatX + w * 0.16f, seatY), eqStroke * 1.8f, StrokeCap.Round)
                // Angled backrest
                drawLine(equipmentColor, Offset(seatX, seatY), Offset(backTopX, backTopY), eqStroke * 1.9f, StrokeCap.Round)
                // Support struts
                drawLine(equipmentColor.copy(alpha = 0.7f), Offset(seatX + w * 0.10f, seatY), Offset(seatX + w * 0.10f, floorY), eqStroke)
                drawLine(equipmentColor.copy(alpha = 0.7f), Offset((seatX + backTopX) * 0.5f, (seatY + backTopY) * 0.5f), Offset(backTopX + w * 0.02f, floorY), eqStroke)
            }

            fun drawFloorMat() {
                drawRoundRect(
                    color = equipmentColor.copy(alpha = 0.25f),
                    topLeft = Offset(w * 0.12f, floorY - 5f),
                    size = Size(w * 0.76f, 6f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            fun drawStepBox(leftX: Float, width: Float, topY: Float) {
                drawRoundRect(
                    color = equipmentColor.copy(alpha = 0.22f),
                    topLeft = Offset(leftX, topY),
                    size = Size(width, floorY - topY),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = equipmentColor.copy(alpha = 0.75f),
                    topLeft = Offset(leftX, topY),
                    size = Size(width, floorY - topY),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(eqStroke * 0.75f)
                )
            }

            fun drawCableTower(towerX: Float, pulleyY: Float) {
                drawLine(equipmentColor, Offset(towerX, h * 0.12f), Offset(towerX, floorY), eqStroke * 1.4f, StrokeCap.Round)
                drawCircle(accent, (w * 0.026f).coerceIn(3.5f, 6.5f), Offset(towerX, pulleyY))
                // Weight stack blocks
                drawRoundRect(
                    color = equipmentColor.copy(alpha = 0.32f),
                    topLeft = Offset(towerX - w * 0.045f, floorY - h * 0.28f),
                    size = Size(w * 0.09f, h * 0.26f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            val usesDumbbells = spec.equipmentType == ExerciseEquipmentType.DUMBBELLS || spec.secondaryEquipment == ExerciseEquipmentType.DUMBBELLS
            val usesKettlebell = spec.equipmentType == ExerciseEquipmentType.KETTLEBELL || spec.secondaryEquipment == ExerciseEquipmentType.KETTLEBELL

            when (spec.limbTrajectory) {
                LimbTrajectory.BENCH_PRESS -> {
                    val benchY = floorY - h * 0.21f
                    drawFlatBench(w * 0.22f, w * 0.76f, benchY)
                    // Supine athlete lying on flat bench
                    val head = Offset(w * 0.27f, benchY - h * 0.055f)
                    val shoulder = Offset(w * 0.37f, benchY - h * 0.045f)
                    val hip = Offset(w * 0.62f, benchY - h * 0.045f)
                    val knee = Offset(w * 0.76f, benchY + h * 0.01f)
                    val foot = Offset(w * 0.78f, floorY)

                    val pressLift = rep * h * 0.24f
                    val hand = Offset(shoulder.x + w * 0.05f, shoulder.y - h * 0.08f - pressLift)
                    val elbow = Offset(shoulder.x + w * 0.02f - (1f - rep) * w * 0.03f, (shoulder.y + hand.y) * 0.56f + (1f - rep) * h * 0.07f)

                    drawLimb(foot, knee)
                    drawLimb(knee, hip)
                    drawLimb(hip, shoulder, highlighted = spec.primaryMuscleZone == MuscleGroup.CHEST)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(shoulder, true)
                    drawJoint(elbow, true)
                    drawHead(head)
                    if (usesDumbbells) drawDumbbell(hand) else drawBarbellPlate(hand, 0.058f)
                }

                LimbTrajectory.INCLINE_BENCH_PRESS -> {
                    val seatX = w * 0.52f
                    val seatY = floorY - h * 0.19f
                    val backTopX = w * 0.26f
                    val backTopY = floorY - h * 0.44f
                    drawInclineBench(seatX, seatY, backTopX, backTopY)

                    val hip = Offset(seatX + w * 0.02f, seatY - h * 0.04f)
                    val shoulder = Offset(backTopX + w * 0.09f, backTopY + h * 0.06f)
                    val head = Offset(backTopX + w * 0.02f, backTopY - h * 0.04f)
                    val knee = Offset(seatX + w * 0.17f, seatY + h * 0.01f)
                    val foot = Offset(seatX + w * 0.20f, floorY)

                    val pressLift = rep * h * 0.23f
                    val hand = Offset(shoulder.x + w * 0.08f - rep * w * 0.02f, shoulder.y - h * 0.05f - pressLift)
                    val elbow = Offset(shoulder.x + w * 0.02f - (1f - rep) * w * 0.03f, (shoulder.y + hand.y) * 0.55f + (1f - rep) * h * 0.06f)

                    drawLimb(foot, knee)
                    drawLimb(knee, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(shoulder, true)
                    drawJoint(elbow, true)
                    drawHead(head)
                    if (usesDumbbells) drawDumbbell(hand) else drawBarbellPlate(hand, 0.056f)
                }

                LimbTrajectory.FLOOR_PRESS -> {
                    drawFloorMat()
                    val head = Offset(w * 0.23f, floorY - h * 0.065f)
                    val shoulder = Offset(w * 0.34f, floorY - h * 0.055f)
                    val hip = Offset(w * 0.58f, floorY - h * 0.055f)
                    val knee = Offset(w * 0.70f, floorY - h * 0.18f)
                    val foot = Offset(w * 0.79f, floorY)
                    val pressLift = rep * h * 0.22f
                    val hand = Offset(shoulder.x + w * 0.04f, shoulder.y - h * 0.09f - pressLift)
                    val elbow = Offset(shoulder.x + w * 0.02f, (shoulder.y + hand.y) * 0.55f + (1f - rep) * h * 0.04f)

                    drawLimb(foot, knee)
                    drawLimb(knee, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(elbow, true)
                    drawHead(head)
                    drawBarbellPlate(hand, 0.056f)
                }

                LimbTrajectory.CABLE_FLY -> {
                    val leftPulley = Offset(w * 0.14f, h * 0.34f)
                    val rightPulley = Offset(w * 0.86f, h * 0.34f)
                    drawCableTower(leftPulley.x, leftPulley.y)
                    drawCableTower(rightPulley.x, rightPulley.y)

                    val hip = Offset(w * 0.50f, floorY - h * 0.36f)
                    val shoulderY = floorY - h * 0.60f
                    val leftSh = Offset(w * 0.43f, shoulderY)
                    val rightSh = Offset(w * 0.57f, shoulderY)
                    val sweep = rep // 0 = wide stretch, 1 = hands together
                    val leftHand = Offset(w * 0.22f + sweep * w * 0.24f, shoulderY + h * 0.06f + sweep * h * 0.04f)
                    val rightHand = Offset(w * 0.78f - sweep * w * 0.24f, shoulderY + h * 0.06f + sweep * h * 0.04f)

                    drawLine(accent.copy(alpha = 0.65f), leftPulley, leftHand, eqStroke * 0.75f)
                    drawLine(accent.copy(alpha = 0.65f), rightPulley, rightHand, eqStroke * 0.75f)
                    drawLimb(Offset(w * 0.45f, floorY), hip)
                    drawLimb(Offset(w * 0.55f, floorY), hip)
                    drawLimb(hip, Offset(w * 0.50f, shoulderY))
                    drawLimb(leftSh, rightSh, highlighted = true)
                    drawLimb(leftSh, leftHand, highlighted = true)
                    drawLimb(rightSh, rightHand, highlighted = true)
                    drawJoint(leftHand, true)
                    drawJoint(rightHand, true)
                    drawHead(Offset(w * 0.50f, shoulderY - h * 0.09f))
                }

                LimbTrajectory.PUSH_UP -> {
                    val inclineLift = (-spec.angleModifier).coerceAtLeast(0f) * h * 0.18f
                    val declineLift = spec.angleModifier.coerceAtLeast(0f) * h * 0.16f
                    val foot = Offset(w * 0.20f, floorY - declineLift)
                    val hand = Offset(w * 0.72f + spec.stanceModifier * w * 0.07f, floorY - inclineLift)
                    val drop = rep * h * 0.16f
                    val shoulder = Offset(hand.x - w * 0.03f, hand.y - h * 0.23f + drop)
                    val hip = Offset((foot.x + shoulder.x) * 0.48f, (foot.y + shoulder.y) * 0.50f - h * 0.02f)
                    val elbow = Offset(shoulder.x - w * 0.07f * rep, (shoulder.y + hand.y) * 0.52f)
                    val head = Offset(shoulder.x + w * 0.09f, shoulder.y - h * 0.03f)

                    if (inclineLift > 2f) drawStepBox(hand.x - w * 0.08f, w * 0.16f, hand.y)
                    if (declineLift > 2f) drawStepBox(foot.x - w * 0.07f, w * 0.14f, foot.y)
                    drawLimb(foot, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(shoulder, true)
                    drawJoint(elbow, true)
                    drawHead(head)
                }

                LimbTrajectory.OVERHEAD_PRESS -> {
                    val isSeated = spec.equipmentType == ExerciseEquipmentType.INCLINE_BENCH
                    val hipY = if (isSeated) floorY - h * 0.26f else floorY - h * 0.36f
                    if (isSeated) {
                        drawFlatBench(w * 0.36f, w * 0.64f, floorY - h * 0.21f)
                    }
                    val hip = Offset(w * 0.50f, hipY)
                    val shoulderY = hipY - h * 0.25f
                    val pressY = shoulderY - h * 0.04f - rep * h * 0.21f
                    val leftHand = Offset(w * 0.35f + rep * w * 0.03f, pressY)
                    val rightHand = Offset(w * 0.65f - rep * w * 0.03f, pressY)
                    val leftElbow = Offset(w * 0.32f + rep * w * 0.06f, (shoulderY + pressY) * 0.55f + (1f - rep) * h * 0.07f)
                    val rightElbow = Offset(w * 0.68f - rep * w * 0.06f, (shoulderY + pressY) * 0.55f + (1f - rep) * h * 0.07f)

                    if (usesDumbbells) {
                        drawDumbbell(leftHand)
                        drawDumbbell(rightHand)
                    } else {
                        drawLine(accent, Offset(leftHand.x - 14f, pressY), Offset(rightHand.x + 14f, pressY), eqStroke, StrokeCap.Round)
                        drawBarbellPlate(Offset(leftHand.x - 12f, pressY), 0.036f)
                        drawBarbellPlate(Offset(rightHand.x + 12f, pressY), 0.036f)
                    }
                    drawLimb(Offset(w * 0.43f, floorY), hip)
                    drawLimb(Offset(w * 0.57f, floorY), hip)
                    drawLimb(hip, Offset(w * 0.50f, shoulderY))
                    drawLimb(Offset(w * 0.42f, shoulderY), leftElbow, highlighted = true)
                    drawLimb(leftElbow, leftHand, highlighted = true)
                    drawLimb(Offset(w * 0.58f, shoulderY), rightElbow, highlighted = true)
                    drawLimb(rightElbow, rightHand, highlighted = true)
                    drawHead(Offset(w * 0.50f, shoulderY - h * 0.09f))
                }

                LimbTrajectory.PIKE_PRESS -> {
                    val foot = Offset(w * 0.24f, floorY)
                    val hand = Offset(w * 0.72f, floorY)
                    val drop = rep * h * 0.14f
                    val hip = Offset(w * 0.46f, floorY - h * 0.46f + drop * 0.3f)
                    val shoulder = Offset(w * 0.66f + rep * w * 0.03f, floorY - h * 0.24f + drop)
                    val elbow = Offset(shoulder.x - w * 0.05f * rep, (shoulder.y + hand.y) * 0.50f)
                    val head = Offset(shoulder.x + w * 0.05f, shoulder.y + h * 0.07f)

                    drawLimb(foot, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(shoulder, true)
                    drawJoint(elbow, true)
                    drawHead(head)
                }

                LimbTrajectory.LANDMINE_PRESS -> {
                    val pivot = Offset(w * 0.18f, floorY)
                    val hip = Offset(w * 0.58f, floorY - h * 0.36f)
                    val shoulder = Offset(w * 0.58f, floorY - h * 0.60f)
                    val hand = Offset(w * 0.46f - rep * w * 0.08f, shoulder.y + h * 0.04f - rep * h * 0.22f)
                    val elbow = Offset(shoulder.x - w * 0.07f, (shoulder.y + hand.y) * 0.55f + (1f - rep) * h * 0.07f)

                    drawLine(accent, pivot, hand, eqStroke * 1.15f, StrokeCap.Round)
                    drawBarbellPlate(Offset(hand.x - w * 0.03f, hand.y + h * 0.02f), 0.045f)
                    drawLimb(Offset(w * 0.54f, floorY), hip)
                    drawLimb(Offset(w * 0.64f, floorY), hip)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawHead(Offset(shoulder.x, shoulder.y - h * 0.09f))
                }

                LimbTrajectory.PARALLEL_DIP -> {
                    val barY = h * 0.50f
                    drawLine(equipmentColor, Offset(w * 0.28f, barY), Offset(w * 0.72f, barY), eqStroke * 1.5f, StrokeCap.Round)
                    drawLine(equipmentColor.copy(alpha = 0.65f), Offset(w * 0.32f, barY), Offset(w * 0.32f, floorY), eqStroke)
                    drawLine(equipmentColor.copy(alpha = 0.65f), Offset(w * 0.68f, barY), Offset(w * 0.68f, floorY), eqStroke)

                    val drop = rep * h * 0.16f
                    val hand = Offset(w * 0.48f, barY)
                    val lean = spec.angleModifier * w * 0.14f
                    val shoulder = Offset(w * 0.52f + lean, barY - h * 0.22f + drop)
                    val elbow = Offset(w * 0.40f - rep * w * 0.05f, (shoulder.y + hand.y) * 0.52f - rep * h * 0.05f)
                    val hip = Offset(w * 0.49f, shoulder.y + h * 0.24f)
                    val foot = Offset(w * 0.45f, (hip.y + h * 0.19f).coerceAtMost(floorY - 6f))

                    if (usesKettlebell) drawKettlebell(Offset(hip.x, hip.y + h * 0.08f))
                    drawLimb(foot, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(shoulder, true)
                    drawJoint(elbow, true)
                    drawHead(Offset(shoulder.x + w * 0.03f, shoulder.y - h * 0.09f))
                }

                LimbTrajectory.BENCH_DIP -> {
                    val benchY = floorY - h * 0.24f
                    drawFlatBench(w * 0.16f, w * 0.42f, benchY)
                    val drop = rep * h * 0.15f
                    val hand = Offset(w * 0.39f, benchY)
                    val shoulder = Offset(w * 0.47f, benchY - h * 0.12f + drop)
                    val elbow = Offset(w * 0.36f, (hand.y + shoulder.y) * 0.50f - rep * h * 0.05f)
                    val hip = Offset(w * 0.51f, shoulder.y + h * 0.19f)
                    val foot = Offset(w * 0.78f, floorY)

                    drawLimb(foot, hip)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(elbow, true)
                    drawHead(Offset(shoulder.x + w * 0.02f, shoulder.y - h * 0.09f))
                }

                LimbTrajectory.PULL_UP -> {
                    val barY = h * 0.16f
                    drawLine(equipmentColor, Offset(w * 0.14f, barY), Offset(w * 0.86f, barY), eqStroke * 1.6f, StrokeCap.Round)
                    val gripHalf = w * (0.16f + spec.stanceModifier * 0.07f).coerceIn(0.10f, 0.24f)
                    val leftHand = Offset(w * 0.5f - gripHalf, barY)
                    val rightHand = Offset(w * 0.5f + gripHalf, barY)
                    val pullUp = rep * h * 0.22f
                    val shoulderY = h * 0.42f - pullUp
                    val leftShoulder = Offset(w * 0.42f, shoulderY)
                    val rightShoulder = Offset(w * 0.58f, shoulderY)
                    val leftElbow = Offset(w * 0.30f - rep * w * 0.04f, (barY + shoulderY) * 0.55f + rep * h * 0.04f)
                    val rightElbow = Offset(w * 0.70f + rep * w * 0.04f, (barY + shoulderY) * 0.55f + rep * h * 0.04f)
                    val hip = Offset(w * 0.5f, shoulderY + h * 0.22f)
                    val feet = Offset(w * 0.5f, (hip.y + h * 0.20f).coerceAtMost(floorY - 4f))

                    if (usesKettlebell) drawKettlebell(Offset(hip.x, hip.y + h * 0.07f))
                    drawLimb(leftHand, leftElbow, highlighted = true)
                    drawLimb(leftElbow, leftShoulder, highlighted = true)
                    drawLimb(rightHand, rightElbow, highlighted = true)
                    drawLimb(rightElbow, rightShoulder, highlighted = true)
                    drawLimb(leftShoulder, rightShoulder, highlighted = true)
                    drawLimb(Offset(w * 0.5f, shoulderY), hip, highlighted = true)
                    drawLimb(hip, feet)
                    drawHead(Offset(w * 0.5f, shoulderY - h * 0.09f))
                }

                LimbTrajectory.LAT_PULLDOWN -> {
                    val pulleyTop = Offset(w * 0.50f, h * 0.12f)
                    drawLine(equipmentColor, Offset(w * 0.20f, h * 0.12f), Offset(w * 0.80f, h * 0.12f), eqStroke * 1.4f, StrokeCap.Round)
                    drawFlatBench(w * 0.36f, w * 0.64f, floorY - h * 0.20f)

                    val hip = Offset(w * 0.50f, floorY - h * 0.24f)
                    val shoulderY = hip.y - h * 0.24f
                    val gripHalf = w * (0.19f + spec.stanceModifier * 0.08f).coerceIn(0.08f, 0.26f)
                    val barY = h * 0.24f + rep * h * 0.22f
                    val leftHand = Offset(w * 0.5f - gripHalf, barY)
                    val rightHand = Offset(w * 0.5f + gripHalf, barY)
                    val leftElbow = Offset(w * 0.34f - rep * w * 0.05f, (shoulderY + barY) * 0.55f + rep * h * 0.06f)
                    val rightElbow = Offset(w * 0.66f + rep * w * 0.05f, (shoulderY + barY) * 0.55f + rep * h * 0.06f)

                    drawLine(accent.copy(alpha = 0.7f), pulleyTop, Offset(w * 0.50f, barY), eqStroke * 0.8f)
                    drawLine(accent, Offset(leftHand.x - 8f, barY), Offset(rightHand.x + 8f, barY), eqStroke * 1.2f, StrokeCap.Round)
                    drawLimb(Offset(w * 0.43f, floorY), hip)
                    drawLimb(Offset(w * 0.57f, floorY), hip)
                    drawLimb(hip, Offset(w * 0.50f, shoulderY), highlighted = true)
                    drawLimb(Offset(w * 0.42f, shoulderY), leftElbow, highlighted = true)
                    drawLimb(leftElbow, leftHand, highlighted = true)
                    drawLimb(Offset(w * 0.58f, shoulderY), rightElbow, highlighted = true)
                    drawLimb(rightElbow, rightHand, highlighted = true)
                    drawHead(Offset(w * 0.50f, shoulderY - h * 0.09f))
                }

                LimbTrajectory.STRAIGHT_ARM_PULLDOWN -> {
                    val pulley = Offset(w * 0.20f, h * 0.20f)
                    drawCableTower(pulley.x, pulley.y)
                    val foot = Offset(w * 0.66f, floorY)
                    val hip = Offset(w * 0.68f, floorY - h * 0.36f)
                    val shoulder = Offset(w * 0.56f, floorY - h * 0.58f)
                    val sweepAngle = 0.25f + rep * 1.25f
                    val armLen = h * 0.28f
                    val hand = Offset(shoulder.x - cos(sweepAngle) * armLen, shoulder.y + sin(sweepAngle) * armLen)

                    drawLine(accent.copy(alpha = 0.7f), pulley, hand, eqStroke * 0.8f)
                    drawLimb(foot, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, hand, highlighted = true)
                    drawJoint(hand, true)
                    drawHead(Offset(shoulder.x - w * 0.04f, shoulder.y - h * 0.08f))
                }

                LimbTrajectory.BENT_OVER_ROW -> {
                    val foot = Offset(w * 0.38f, floorY)
                    val knee = Offset(w * 0.43f, floorY - h * 0.21f)
                    val hip = Offset(w * 0.34f, floorY - h * 0.40f)
                    val torsoDrop = (0.04f + spec.angleModifier * 0.08f) * h
                    val shoulder = Offset(w * 0.63f, hip.y - h * 0.12f + torsoDrop)
                    val hand = Offset(shoulder.x - rep * w * 0.10f, shoulder.y + h * 0.26f - rep * h * 0.16f)
                    val elbow = Offset(shoulder.x - w * 0.06f - rep * w * 0.10f, shoulder.y + h * 0.11f - rep * h * 0.13f)

                    drawBarbellPlate(hand, 0.056f)
                    drawLimb(foot, knee)
                    drawLimb(knee, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(shoulder, true)
                    drawJoint(elbow, true)
                    drawHead(Offset(shoulder.x + w * 0.09f, shoulder.y - h * 0.03f))
                }

                LimbTrajectory.SINGLE_ARM_DB_ROW -> {
                    val benchY = floorY - h * 0.23f
                    drawFlatBench(w * 0.26f, w * 0.72f, benchY)
                    val supportFoot = Offset(w * 0.24f, floorY)
                    val hip = Offset(w * 0.34f, benchY - h * 0.18f)
                    val shoulder = Offset(w * 0.64f, benchY - h * 0.20f)
                    val supportHand = Offset(w * 0.66f, benchY)
                    val pullHand = Offset(w * 0.56f - rep * w * 0.08f, floorY - h * 0.10f - rep * h * 0.18f)
                    val pullElbow = Offset(w * 0.56f - rep * w * 0.10f, shoulder.y + h * 0.09f - rep * h * 0.14f)

                    drawLimb(supportFoot, hip)
                    drawLimb(hip, Offset(w * 0.40f, benchY))
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, supportHand)
                    drawLimb(shoulder, pullElbow, highlighted = true)
                    drawLimb(pullElbow, pullHand, highlighted = true)
                    drawDumbbell(pullHand)
                    drawJoint(pullElbow, true)
                    drawHead(Offset(shoulder.x + w * 0.09f, shoulder.y - h * 0.02f))
                }

                LimbTrajectory.SEATED_CABLE_ROW -> {
                    val pulley = Offset(w * 0.18f, floorY - h * 0.24f)
                    drawCableTower(pulley.x, pulley.y)
                    val benchY = floorY - h * 0.14f
                    drawFlatBench(w * 0.42f, w * 0.78f, benchY)

                    val hip = Offset(w * 0.64f, benchY - h * 0.05f)
                    val foot = Offset(w * 0.34f, benchY - h * 0.02f)
                    val shoulder = Offset(w * 0.64f + rep * w * 0.03f, hip.y - h * 0.26f)
                    val hand = Offset(w * 0.38f + rep * w * 0.20f, hip.y - h * 0.12f)
                    val elbow = Offset(hand.x + w * 0.14f + rep * w * 0.10f, hand.y - h * 0.02f)

                    drawLine(accent.copy(alpha = 0.75f), pulley, hand, eqStroke * 0.85f)
                    drawLimb(foot, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(hand, true)
                    drawHead(Offset(shoulder.x, shoulder.y - h * 0.09f))
                }

                LimbTrajectory.CHEST_SUPPORTED_ROW -> {
                    val seatX = w * 0.36f
                    val seatY = floorY - h * 0.19f
                    val backTopX = w * 0.62f
                    val backTopY = floorY - h * 0.44f
                    drawInclineBench(seatX, seatY, backTopX, backTopY)

                    val foot = Offset(w * 0.22f, floorY)
                    val hip = Offset(seatX + w * 0.04f, seatY - h * 0.05f)
                    val shoulder = Offset(backTopX - w * 0.04f, backTopY - h * 0.01f)
                    val hand = Offset(shoulder.x + w * 0.02f - rep * w * 0.08f, floorY - h * 0.12f - rep * h * 0.17f)
                    val elbow = Offset(shoulder.x - rep * w * 0.10f, shoulder.y + h * 0.11f - rep * h * 0.14f)

                    drawLimb(foot, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawDumbbell(hand)
                    drawHead(Offset(shoulder.x + w * 0.08f, shoulder.y - h * 0.05f))
                }

                LimbTrajectory.INVERTED_ROW -> {
                    val barY = h * 0.34f
                    drawLine(equipmentColor, Offset(w * 0.48f, barY), Offset(w * 0.74f, barY), eqStroke * 1.5f, StrokeCap.Round)
                    drawLine(equipmentColor.copy(alpha = 0.6f), Offset(w * 0.61f, barY), Offset(w * 0.61f, floorY), eqStroke)

                    val foot = Offset(w * 0.20f, floorY)
                    val lift = rep * h * 0.18f
                    val hand = Offset(w * 0.61f, barY)
                    val shoulder = Offset(w * 0.61f, barY + h * 0.24f - lift)
                    val hip = Offset((foot.x + shoulder.x) * 0.50f, (foot.y + shoulder.y) * 0.52f)
                    val elbow = Offset(shoulder.x + w * 0.06f * rep, (shoulder.y + hand.y) * 0.52f)

                    drawLimb(foot, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(shoulder, true)
                    drawHead(Offset(shoulder.x + w * 0.09f, shoulder.y - h * 0.02f))
                }

                LimbTrajectory.DEADLIFT -> {
                    val foot = Offset(w * 0.46f, floorY)
                    val hinge = rep
                    val knee = Offset(w * 0.52f + hinge * w * 0.02f, floorY - h * 0.21f + hinge * h * 0.03f)
                    val hip = Offset(w * 0.45f - hinge * w * 0.14f, floorY - h * 0.43f + hinge * h * 0.08f)
                    val shoulder = Offset(hip.x + w * 0.04f + hinge * w * 0.22f, hip.y - h * 0.23f + hinge * h * 0.16f)
                    val hand = Offset(shoulder.x, shoulder.y + h * 0.24f)

                    drawBarbellPlate(hand, 0.068f)
                    drawLimb(foot, knee)
                    drawLimb(knee, hip, highlighted = true)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, hand)
                    drawJoint(hip, true)
                    drawHead(Offset(shoulder.x + w * 0.07f * hinge, shoulder.y - h * 0.08f + hinge * h * 0.04f))
                }

                LimbTrajectory.HIP_THRUST -> {
                    val benchY = floorY - h * 0.25f
                    drawFlatBench(w * 0.14f, w * 0.36f, benchY)
                    val shoulder = Offset(w * 0.34f, benchY - h * 0.04f)
                    val foot = Offset(w * 0.76f, floorY)
                    val knee = Offset(w * 0.72f, floorY - h * 0.24f)
                    val hip = Offset(w * 0.53f, floorY - h * 0.09f - rep * h * 0.18f)

                    drawBarbellPlate(Offset(hip.x, hip.y - h * 0.03f), 0.056f)
                    drawLimb(foot, knee)
                    drawLimb(knee, hip, highlighted = true)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawJoint(hip, true)
                    drawHead(Offset(shoulder.x - w * 0.07f, shoulder.y - h * 0.05f))
                }

                LimbTrajectory.SQUAT -> {
                    val jumpLift = if (spec.angleModifier > 0.25f && rep < 0.2f) (0.2f - rep) * h * 0.35f else 0f
                    val foot = Offset(w * 0.48f, floorY - jumpLift)
                    val depth = rep * h * 0.24f
                    val knee = Offset(w * 0.60f + rep * w * 0.05f, floorY - h * 0.20f + depth * 0.28f - jumpLift)
                    val hip = Offset(w * 0.42f - rep * w * 0.10f, floorY - h * 0.40f + depth - jumpLift)
                    val torsoLean = (0.06f - spec.angleModifier * 0.05f) * w * rep
                    val shoulder = Offset(hip.x + w * 0.05f + torsoLean, hip.y - h * 0.24f + depth * 0.12f)
                    val hand = Offset(shoulder.x + w * 0.10f, shoulder.y + h * 0.04f)

                    if (spec.equipmentType == ExerciseEquipmentType.BARBELL) {
                        val barPos = if (spec.angleModifier < -0.1f) Offset(shoulder.x + w * 0.05f, shoulder.y) else Offset(shoulder.x - w * 0.02f, shoulder.y - h * 0.02f)
                        drawBarbellPlate(barPos, 0.052f)
                    }
                    drawLimb(foot, knee, highlighted = true)
                    drawLimb(knee, hip, highlighted = true)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, hand)
                    drawJoint(knee, true)
                    drawJoint(hip, true)
                    drawHead(Offset(shoulder.x + w * 0.02f, shoulder.y - h * 0.09f))
                }

                LimbTrajectory.GOBLET_SQUAT -> {
                    val foot = Offset(w * 0.48f, floorY)
                    val depth = rep * h * 0.24f
                    val knee = Offset(w * 0.59f + rep * w * 0.04f, floorY - h * 0.20f + depth * 0.28f)
                    val hip = Offset(w * 0.43f - rep * w * 0.08f, floorY - h * 0.40f + depth)
                    val shoulder = Offset(hip.x + w * 0.04f, hip.y - h * 0.25f + depth * 0.08f)
                    val hand = Offset(shoulder.x + w * 0.11f, shoulder.y + h * 0.09f)

                    drawKettlebell(hand)
                    drawLimb(foot, knee, highlighted = true)
                    drawLimb(knee, hip, highlighted = true)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, hand)
                    drawJoint(knee, true)
                    drawHead(Offset(shoulder.x + w * 0.02f, shoulder.y - h * 0.09f))
                }

                LimbTrajectory.SPLIT_LUNGE -> {
                    val drop = rep * h * 0.18f
                    val rearBenchLift = if (spec.equipmentType == ExerciseEquipmentType.FLAT_BENCH) h * 0.17f else 0f
                    val frontFoot = Offset(w * 0.66f, floorY)
                    val backFoot = Offset(w * 0.25f, floorY - rearBenchLift)
                    if (rearBenchLift > 2f) drawFlatBench(w * 0.14f, w * 0.34f, floorY - rearBenchLift)
                    val frontKnee = Offset(w * 0.66f, floorY - h * 0.21f + drop * 0.15f)
                    val hip = Offset(w * 0.46f, floorY - h * 0.40f + drop)
                    val backKnee = Offset(w * 0.37f, floorY - h * 0.18f + drop * 0.80f)
                    val shoulder = Offset(w * 0.47f, hip.y - h * 0.24f)
                    val hand = Offset(shoulder.x, shoulder.y + h * 0.22f)

                    if (usesDumbbells) drawDumbbell(hand)
                    drawLimb(backFoot, backKnee)
                    drawLimb(backKnee, hip, highlighted = true)
                    drawLimb(frontFoot, frontKnee, highlighted = true)
                    drawLimb(frontKnee, hip, highlighted = true)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, hand)
                    drawJoint(frontKnee, true)
                    drawHead(Offset(shoulder.x, shoulder.y - h * 0.09f))
                }

                LimbTrajectory.STEP_UP -> {
                    val boxTopY = floorY - h * 0.20f
                    drawStepBox(w * 0.54f, w * 0.26f, boxTopY)
                    val lift = rep * h * 0.18f
                    val frontFoot = Offset(w * 0.64f, boxTopY)
                    val backFoot = Offset(w * 0.36f + rep * w * 0.22f, floorY - lift)
                    val hip = Offset(w * 0.48f + rep * w * 0.14f, floorY - h * 0.40f - lift)
                    val frontKnee = Offset(w * 0.62f, (frontFoot.y + hip.y) * 0.52f)
                    val shoulder = Offset(hip.x + w * 0.02f, hip.y - h * 0.24f)
                    val hand = Offset(shoulder.x, shoulder.y + h * 0.22f)

                    if (usesDumbbells) drawDumbbell(hand)
                    drawLimb(backFoot, hip)
                    drawLimb(frontFoot, frontKnee, highlighted = true)
                    drawLimb(frontKnee, hip, highlighted = true)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, hand)
                    drawHead(Offset(shoulder.x, shoulder.y - h * 0.09f))
                }

                LimbTrajectory.NORDIC_CURL -> {
                    drawFloorMat()
                    val anchor = Offset(w * 0.24f, floorY - 4f)
                    val knee = Offset(w * 0.40f, floorY - 4f)
                    val leanAngle = 0.15f + rep * 0.85f
                    val thighLen = h * 0.26f
                    val torsoLen = h * 0.24f
                    val hip = Offset(knee.x + sin(leanAngle) * thighLen, knee.y - cos(leanAngle) * thighLen)
                    val shoulder = Offset(hip.x + sin(leanAngle) * torsoLen, hip.y - cos(leanAngle) * torsoLen)

                    drawLimb(anchor, knee)
                    drawLimb(knee, hip, highlighted = true)
                    drawLimb(hip, shoulder)
                    drawJoint(knee, true)
                    drawHead(Offset(shoulder.x + sin(leanAngle) * h * 0.08f, shoulder.y - cos(leanAngle) * h * 0.08f))
                }

                LimbTrajectory.LYING_LEG_CURL -> {
                    val benchY = floorY - h * 0.22f
                    drawFlatBench(w * 0.18f, w * 0.72f, benchY)
                    val shoulder = Offset(w * 0.28f, benchY - h * 0.05f)
                    val hip = Offset(w * 0.50f, benchY - h * 0.05f)
                    val knee = Offset(w * 0.70f, benchY - h * 0.03f)
                    val curlAngle = rep * 1.95f
                    val shinLen = w * 0.19f
                    val ankle = Offset(knee.x + cos(curlAngle) * shinLen, knee.y - sin(curlAngle) * shinLen)

                    drawCircle(accent, (w * 0.032f).coerceIn(4f, 8f), ankle)
                    drawLimb(shoulder, hip)
                    drawLimb(hip, knee, highlighted = true)
                    drawLimb(knee, ankle, highlighted = true)
                    drawJoint(knee, true)
                    drawHead(Offset(w * 0.19f, benchY - h * 0.07f))
                }

                LimbTrajectory.CALF_RAISE -> {
                    val stepTop = floorY - h * 0.11f
                    drawStepBox(w * 0.36f, w * 0.28f, stepTop)
                    val rise = rep * h * 0.09f
                    val toe = Offset(w * 0.52f, stepTop)
                    val heel = Offset(w * 0.44f, stepTop + h * 0.03f - rise)
                    val knee = Offset(w * 0.50f, stepTop - h * 0.22f - rise)
                    val hip = Offset(w * 0.49f, knee.y - h * 0.22f)
                    val shoulder = Offset(w * 0.49f, hip.y - h * 0.22f)

                    if (usesDumbbells) drawDumbbell(Offset(shoulder.x + w * 0.07f, hip.y + h * 0.04f))
                    drawLimb(toe, heel, highlighted = true)
                    drawLimb(heel, knee, highlighted = true)
                    drawLimb(knee, hip)
                    drawLimb(hip, shoulder)
                    drawJoint(heel, true)
                    drawHead(Offset(shoulder.x, shoulder.y - h * 0.08f))
                }

                LimbTrajectory.PLANK_HOLD -> {
                    drawFloorMat()
                    val pulse = sin(rawPhase * 2f * PI.toFloat()) * h * 0.012f
                    val isTap = !spec.isIsometric
                    val foot = Offset(w * 0.18f, floorY)
                    val elbow = Offset(w * 0.72f, floorY - h * 0.03f)
                    val shoulder = Offset(w * 0.70f, floorY - (if (isTap) h * 0.25f else h * 0.19f) + pulse)
                    val hip = Offset(w * 0.45f, floorY - (if (isTap) h * 0.19f else h * 0.15f) + pulse)

                    if (spec.secondaryEquipment == ExerciseEquipmentType.BARBELL) {
                        drawRoundRect(accent, Offset(w * 0.48f, hip.y - h * 0.07f), Size(w * 0.14f, h * 0.035f), CornerRadius(4f, 4f))
                    }
                    drawLimb(foot, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, elbow, highlighted = true)
                    if (!isTap) drawLimb(elbow, Offset(elbow.x + w * 0.08f, floorY))
                    drawJoint(hip, true)
                    drawHead(Offset(shoulder.x + w * 0.10f, shoulder.y - h * 0.01f))
                }

                LimbTrajectory.HOLLOW_HOLD -> {
                    drawFloorMat()
                    val pulse = sin(rawPhase * 2f * PI.toFloat()) * h * 0.015f
                    val lowerBack = Offset(w * 0.50f, floorY - h * 0.04f)
                    val shoulder = Offset(w * 0.34f, floorY - h * 0.14f + pulse)
                    val hand = Offset(w * 0.18f, floorY - h * 0.24f + pulse)
                    val foot = Offset(w * 0.82f, floorY - h * 0.17f + pulse)

                    drawLimb(hand, shoulder)
                    drawLimb(shoulder, lowerBack, highlighted = true)
                    drawLimb(lowerBack, foot, highlighted = true)
                    drawJoint(lowerBack, true)
                    drawHead(Offset(shoulder.x - w * 0.05f, shoulder.y - h * 0.06f))
                }

                LimbTrajectory.L_SIT_HOLD -> {
                    val barY = floorY - h * 0.10f
                    drawLine(equipmentColor, Offset(w * 0.34f, barY), Offset(w * 0.62f, barY), eqStroke * 1.4f, StrokeCap.Round)
                    val pulse = sin(rawPhase * 2f * PI.toFloat()) * h * 0.012f
                    val hand = Offset(w * 0.48f, barY)
                    val hip = Offset(w * 0.44f, barY - h * 0.12f + pulse)
                    val shoulder = Offset(w * 0.46f, hip.y - h * 0.22f)
                    val foot = Offset(w * 0.76f, hip.y - h * 0.02f)

                    drawLimb(shoulder, hand)
                    drawLimb(shoulder, hip, highlighted = true)
                    drawLimb(hip, foot, highlighted = true)
                    drawJoint(hip, true)
                    drawHead(Offset(shoulder.x, shoulder.y - h * 0.09f))
                }

                LimbTrajectory.SIDE_PLANK -> {
                    drawFloorMat()
                    val pulse = sin(rawPhase * 2f * PI.toFloat()) * h * 0.014f
                    val foot = Offset(w * 0.20f, floorY)
                    val elbow = Offset(w * 0.72f, floorY - h * 0.03f)
                    val shoulder = Offset(w * 0.70f, floorY - h * 0.24f + pulse)
                    val hip = Offset(w * 0.45f, floorY - h * 0.15f + pulse)
                    val topHand = Offset(shoulder.x, shoulder.y - h * 0.20f)

                    drawLimb(foot, hip, highlighted = true)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, elbow)
                    drawLimb(shoulder, topHand)
                    drawJoint(hip, true)
                    drawHead(Offset(shoulder.x + w * 0.09f, shoulder.y - h * 0.02f))
                }

                LimbTrajectory.HANGING_LEG_RAISE -> {
                    val barY = h * 0.14f
                    drawLine(equipmentColor, Offset(w * 0.22f, barY), Offset(w * 0.78f, barY), eqStroke * 1.5f, StrokeCap.Round)
                    val hand = Offset(w * 0.46f, barY)
                    val shoulder = Offset(w * 0.46f, barY + h * 0.20f)
                    val hip = Offset(w * 0.46f, shoulder.y + h * 0.22f)
                    val raiseAngle = rep * 1.75f
                    val legLen = h * 0.26f
                    val foot = Offset(hip.x + sin(raiseAngle) * legLen, hip.y + cos(raiseAngle) * legLen)

                    drawLimb(hand, shoulder)
                    drawLimb(shoulder, hip, highlighted = true)
                    drawLimb(hip, foot, highlighted = true)
                    drawJoint(hip, true)
                    drawHead(Offset(shoulder.x + w * 0.05f, shoulder.y - h * 0.05f))
                }

                LimbTrajectory.DRAGON_FLAG -> {
                    val benchY = floorY - h * 0.20f
                    drawFlatBench(w * 0.18f, w * 0.72f, benchY)
                    val shoulder = Offset(w * 0.30f, benchY - h * 0.04f)
                    val hand = Offset(w * 0.20f, benchY)
                    val angle = 0.20f + rep * 1.10f
                    val bodyLen = w * 0.44f
                    val foot = Offset(shoulder.x + cos(angle) * bodyLen, shoulder.y - sin(angle) * bodyLen)

                    drawLimb(hand, shoulder)
                    drawLimb(shoulder, foot, highlighted = true)
                    drawJoint(Offset((shoulder.x + foot.x) * 0.5f, (shoulder.y + foot.y) * 0.5f), true)
                    drawHead(Offset(w * 0.24f, benchY - h * 0.08f))
                }

                LimbTrajectory.CABLE_CRUNCH -> {
                    val pulley = Offset(w * 0.26f, h * 0.16f)
                    drawCableTower(pulley.x, pulley.y)
                    val knee = Offset(w * 0.60f, floorY)
                    val hip = Offset(w * 0.64f, floorY - h * 0.22f)
                    val flex = rep * 0.95f
                    val torsoLen = h * 0.25f
                    val shoulder = Offset(hip.x - sin(flex) * torsoLen, hip.y - cos(flex) * torsoLen)
                    val hand = Offset(shoulder.x - w * 0.05f, shoulder.y + h * 0.03f)

                    drawLine(accent.copy(alpha = 0.75f), pulley, hand, eqStroke * 0.8f)
                    drawLimb(Offset(w * 0.74f, floorY), knee)
                    drawLimb(knee, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, hand)
                    drawHead(Offset(shoulder.x - w * 0.05f, shoulder.y - h * 0.06f))
                }

                LimbTrajectory.AB_WHEEL_ROLLOUT -> {
                    drawFloorMat()
                    val knee = Offset(w * 0.28f, floorY - 3f)
                    val wheelX = w * 0.52f + rep * w * 0.28f
                    val wheelCenter = Offset(wheelX, floorY - h * 0.055f)
                    val shoulder = Offset(wheelX - w * 0.08f, floorY - h * 0.30f + rep * h * 0.15f)
                    val hip = Offset(knee.x + w * 0.06f + rep * w * 0.16f, floorY - h * 0.24f + rep * h * 0.09f)

                    drawCircle(accent, (w * 0.044f).coerceIn(5.5f, 11f), wheelCenter, style = Stroke(eqStroke))
                    drawLimb(knee, hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, wheelCenter, highlighted = true)
                    drawHead(Offset(shoulder.x + w * 0.07f, shoulder.y - h * 0.04f))
                }

                LimbTrajectory.STANDING_CURL -> {
                    val hip = Offset(w * 0.46f, floorY - h * 0.36f)
                    val shoulder = Offset(w * 0.46f, floorY - h * 0.62f)
                    val elbow = Offset(shoulder.x + w * 0.04f, shoulder.y + h * 0.18f)
                    val angle = (-0.30f + rep * 2.15f)
                    val forearmLen = h * 0.19f
                    val hand = Offset(elbow.x + sin(angle) * forearmLen, elbow.y + cos(angle) * forearmLen)

                    drawLimb(Offset(w * 0.44f, floorY), hip)
                    drawLimb(Offset(w * 0.50f, floorY), hip)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    if (spec.equipmentType == ExerciseEquipmentType.BARBELL) drawBarbellPlate(hand, 0.046f) else drawDumbbell(hand)
                    drawJoint(elbow, true)
                    drawHead(Offset(shoulder.x, shoulder.y - h * 0.09f))
                }

                LimbTrajectory.INCLINE_CURL -> {
                    val seatX = w * 0.50f
                    val seatY = floorY - h * 0.19f
                    val backTopX = w * 0.28f
                    val backTopY = floorY - h * 0.48f
                    drawInclineBench(seatX, seatY, backTopX, backTopY)

                    val hip = Offset(seatX + w * 0.02f, seatY - h * 0.04f)
                    val shoulder = Offset(backTopX + w * 0.07f, backTopY + h * 0.05f)
                    val elbow = Offset(shoulder.x - w * 0.02f, shoulder.y + h * 0.18f)
                    val angle = (-0.15f + rep * 2.05f)
                    val forearmLen = h * 0.18f
                    val hand = Offset(elbow.x + sin(angle) * forearmLen, elbow.y + cos(angle) * forearmLen)

                    drawLimb(Offset(seatX + w * 0.20f, floorY), Offset(seatX + w * 0.16f, seatY))
                    drawLimb(Offset(seatX + w * 0.16f, seatY), hip)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawDumbbell(hand)
                    drawJoint(elbow, true)
                    drawHead(Offset(backTopX + w * 0.02f, backTopY - h * 0.04f))
                }

                LimbTrajectory.ROPE_PUSHDOWN -> {
                    val pulley = Offset(w * 0.24f, h * 0.16f)
                    drawCableTower(pulley.x, pulley.y)
                    val hip = Offset(w * 0.62f, floorY - h * 0.36f)
                    val shoulder = Offset(w * 0.60f, floorY - h * 0.60f)
                    val elbow = Offset(w * 0.57f, shoulder.y + h * 0.16f)
                    val extAngle = 2.05f - rep * 1.85f
                    val forearmLen = h * 0.18f
                    val hand = Offset(elbow.x - sin(extAngle) * forearmLen, elbow.y + cos(extAngle) * forearmLen)

                    drawLine(accent.copy(alpha = 0.75f), pulley, hand, eqStroke * 0.8f)
                    drawLimb(Offset(w * 0.60f, floorY), hip)
                    drawLimb(Offset(w * 0.66f, floorY), hip)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(elbow, true)
                    drawHead(Offset(shoulder.x, shoulder.y - h * 0.09f))
                }

                LimbTrajectory.OVERHEAD_TRICEP_EXT -> {
                    val hip = Offset(w * 0.50f, floorY - h * 0.36f)
                    val shoulder = Offset(w * 0.50f, floorY - h * 0.60f)
                    val elbow = Offset(w * 0.50f, shoulder.y - h * 0.17f)
                    val angle = 0.35f + rep * 2.40f
                    val forearmLen = h * 0.17f
                    val hand = Offset(elbow.x - sin(angle) * forearmLen, elbow.y + cos(angle) * forearmLen)

                    drawDumbbell(hand)
                    drawLimb(Offset(w * 0.45f, floorY), hip)
                    drawLimb(Offset(w * 0.55f, floorY), hip)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(elbow, true)
                    drawHead(Offset(shoulder.x + w * 0.04f, shoulder.y - h * 0.08f))
                }

                LimbTrajectory.SKULL_CRUSHER -> {
                    val benchY = floorY - h * 0.21f
                    drawFlatBench(w * 0.22f, w * 0.76f, benchY)
                    val head = Offset(w * 0.28f, benchY - h * 0.055f)
                    val shoulder = Offset(w * 0.38f, benchY - h * 0.045f)
                    val hip = Offset(w * 0.62f, benchY - h * 0.045f)
                    val foot = Offset(w * 0.78f, floorY)
                    val elbow = Offset(shoulder.x - w * 0.02f, shoulder.y - h * 0.18f)
                    val angle = 0.30f + rep * 1.95f
                    val forearmLen = h * 0.18f
                    val hand = Offset(elbow.x - cos(angle) * forearmLen, elbow.y - sin(angle) * forearmLen)

                    drawLimb(foot, Offset(w * 0.75f, benchY))
                    drawLimb(Offset(w * 0.75f, benchY), hip)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawBarbellPlate(hand, 0.044f)
                    drawJoint(elbow, true)
                    drawHead(head)
                }

                LimbTrajectory.BODYWEIGHT_TRICEP_EXT -> {
                    val benchY = floorY - h * 0.22f
                    drawFlatBench(w * 0.60f, w * 0.84f, benchY)
                    val foot = Offset(w * 0.20f, floorY)
                    val hand = Offset(w * 0.68f, benchY)
                    val dip = rep * h * 0.13f
                    val elbow = Offset(w * 0.64f, benchY + h * 0.02f - (1f - rep) * h * 0.06f)
                    val shoulder = Offset(w * 0.54f, benchY - h * 0.14f + dip)
                    val hip = Offset((foot.x + shoulder.x) * 0.50f, (foot.y + shoulder.y) * 0.50f)

                    drawLimb(foot, hip)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(elbow, true)
                    drawHead(Offset(shoulder.x + w * 0.06f, shoulder.y + h * 0.03f))
                }

                LimbTrajectory.LATERAL_RAISE -> {
                    val isCable = spec.equipmentType == ExerciseEquipmentType.CABLE_MACHINE
                    if (isCable) drawCableTower(w * 0.15f, floorY - h * 0.12f)
                    val hip = Offset(w * 0.50f, floorY - h * 0.36f)
                    val shoulderY = floorY - h * 0.60f
                    val leftShoulder = Offset(w * 0.42f, shoulderY)
                    val rightShoulder = Offset(w * 0.58f, shoulderY)
                    val armLen = w * 0.26f
                    val theta = 0.18f + rep * 1.32f
                    val leftHand = Offset(leftShoulder.x - sin(theta) * armLen, leftShoulder.y + cos(theta) * armLen)
                    val rightHand = Offset(rightShoulder.x + sin(theta) * armLen, rightShoulder.y + cos(theta) * armLen)

                    if (isCable) {
                        drawLine(accent.copy(alpha = 0.7f), Offset(w * 0.15f, floorY - h * 0.12f), rightHand, eqStroke * 0.8f)
                    } else {
                        drawDumbbell(leftHand)
                        drawDumbbell(rightHand)
                    }
                    drawLimb(Offset(w * 0.44f, floorY), hip)
                    drawLimb(Offset(w * 0.56f, floorY), hip)
                    drawLimb(hip, Offset(w * 0.50f, shoulderY))
                    drawLimb(leftShoulder, rightShoulder)
                    drawLimb(leftShoulder, leftHand, highlighted = !isCable)
                    drawLimb(rightShoulder, rightHand, highlighted = true)
                    drawHead(Offset(w * 0.50f, shoulderY - h * 0.09f))
                }

                LimbTrajectory.REAR_DELT_FLY -> {
                    val foot = Offset(w * 0.40f, floorY)
                    val hip = Offset(w * 0.36f, floorY - h * 0.40f)
                    val shoulder = Offset(w * 0.62f, hip.y - h * 0.11f)
                    val armLen = h * 0.23f
                    val sweep = rep * 1.38f
                    val hand = Offset(shoulder.x - sin(sweep) * armLen * 0.85f, shoulder.y + cos(sweep) * armLen)

                    drawDumbbell(hand)
                    drawLimb(foot, Offset(w * 0.44f, floorY - h * 0.20f))
                    drawLimb(Offset(w * 0.44f, floorY - h * 0.20f), hip)
                    drawLimb(hip, shoulder, highlighted = true)
                    drawLimb(shoulder, hand, highlighted = true)
                    drawJoint(shoulder, true)
                    drawHead(Offset(shoulder.x + w * 0.09f, shoulder.y - h * 0.02f))
                }

                LimbTrajectory.FACE_PULL -> {
                    val pulley = Offset(w * 0.18f, floorY - h * 0.60f)
                    drawCableTower(pulley.x, pulley.y)
                    val hip = Offset(w * 0.64f, floorY - h * 0.36f)
                    val shoulder = Offset(w * 0.64f, floorY - h * 0.60f)
                    val hand = Offset(w * 0.36f + rep * w * 0.22f, shoulder.y - h * 0.03f)
                    val elbow = Offset(hand.x + w * 0.12f + rep * w * 0.08f, shoulder.y - h * 0.07f)

                    drawLine(accent.copy(alpha = 0.78f), pulley, hand, eqStroke * 0.85f)
                    drawLimb(Offset(w * 0.60f, floorY), hip)
                    drawLimb(Offset(w * 0.70f, floorY), hip)
                    drawLimb(hip, shoulder)
                    drawLimb(shoulder, elbow, highlighted = true)
                    drawLimb(elbow, hand, highlighted = true)
                    drawJoint(elbow, true)
                    drawHead(Offset(shoulder.x, shoulder.y - h * 0.09f))
                }
            }
        }

        if (showPhaseBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(vc.background.copy(alpha = 0.76f))
                    .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = phaseLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = vc.accent
                )
            }
        }

        if (showEquipmentBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(vc.background.copy(alpha = 0.76f))
                    .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = spec.equipmentType.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = vc.muted
                )
            }
        }
    }
}

/**
 * Backward-compatible overload that maps ExerciseMotionType -> explicit ExerciseAnimationSpec.
 */
@Composable
fun ExerciseMotionCanvas(
    motionType: ExerciseMotionType,
    angleModifier: Float = 0f,
    stanceModifier: Float = 0f,
    isPlaying: Boolean = true,
    showPhaseBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val resolvedSpec = ExerciseAnimationSpecs.specForMotionAndMuscle(
        motionType = motionType,
        angleModifier = angleModifier,
        stanceModifier = stanceModifier
    )
    ExerciseMotionCanvas(
        spec = resolvedSpec,
        isPlaying = isPlaying,
        showPhaseBadge = showPhaseBadge,
        showEquipmentBadge = false,
        modifier = modifier
    )
}

/**
 * Compact anatomical muscle silhouette diagram highlighting primary muscles in active accent
 * and secondary stabilizer muscles in a warm muted glow. Automatically shows Front or Back side.
 */
@Composable
fun MuscleSilhouetteDiagram(
    primaryMuscles: List<MuscleGroup>,
    secondaryMuscles: List<MuscleGroup> = emptyList(),
    forceBackView: Boolean? = null,
    showViewLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val backCount = primaryMuscles.count { it.isBackSide }
    val showBack = forceBackView ?: (backCount > primaryMuscles.size / 2)
    val primarySet = primaryMuscles.toSet()
    val secondarySet = secondaryMuscles.toSet() - primarySet

    val shape = RoundedCornerShape(vc.cardCornerRadius.coerceAtMost(20.dp))
    val bgBrush = if (vc.zenMode) {
        Brush.verticalGradient(listOf(vc.surfaceElevated, vc.surfaceElevated))
    } else {
        Brush.verticalGradient(
            colors = listOf(
                if (vc.isDark) com.example.ui.theme.StudioPalette.StageSurfaceSoft else com.example.ui.theme.StudioPalette.StageLightTop,
                if (vc.isDark) com.example.ui.theme.StudioPalette.StageDarkBg else com.example.ui.theme.StudioPalette.StageLightBottom
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(1.dp, vc.border), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = if (showViewLabel) 18.dp else 6.dp, start = 6.dp, end = 6.dp)
        ) {
            val baseSilhouette = if (vc.isDark) com.example.ui.theme.StudioPalette.SilhouetteDark else com.example.ui.theme.StudioPalette.SilhouetteLight
            val outlineColor = if (vc.isDark) com.example.ui.theme.StudioPalette.SilhouetteDarkOutline else com.example.ui.theme.StudioPalette.SilhouetteLightOutline
            val primaryColor = vc.accent
            val secondaryColor = vc.amber.copy(alpha = 0.72f)

            fun muscleColor(group: MuscleGroup): Color? = when {
                group in primarySet -> primaryColor
                group in secondarySet -> secondaryColor
                else -> null
            }

            drawAnatomicalBody(
                baseColor = baseSilhouette,
                outlineColor = outlineColor,
                showBack = showBack,
                zenMode = vc.zenMode,
                colorFor = ::muscleColor
            )
        }

        if (showViewLabel) {
            Text(
                text = if (showBack) "BACK" else "FRONT",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = vc.muted,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
            )
        }
    }
}

private fun DrawScope.drawAnatomicalBody(
    baseColor: Color,
    outlineColor: Color,
    showBack: Boolean,
    zenMode: Boolean,
    colorFor: (MuscleGroup) -> Color?
) {
    val cx = size.width / 2f
    val h = size.height
    val w = size.width
    val u = minOf(w / 100f, h / 160f)
    val topY = (h - 150f * u) / 2f

    fun pt(dx: Float, dy: Float) = Offset(cx + dx * u, topY + dy * u)

    drawCircle(color = baseColor, radius = 11f * u, center = pt(0f, 13f))
    drawRoundRect(
        color = baseColor,
        topLeft = pt(-5f, 22f),
        size = Size(10f * u, 8f * u),
        cornerRadius = CornerRadius(3f * u, 3f * u)
    )

    val torsoPath = Path().apply {
        moveTo(pt(-22f, 30f).x, pt(-22f, 30f).y)
        lineTo(pt(22f, 30f).x, pt(22f, 30f).y)
        lineTo(pt(16f, 76f).x, pt(16f, 76f).y)
        lineTo(pt(19f, 92f).x, pt(19f, 92f).y)
        lineTo(pt(-19f, 92f).x, pt(-19f, 92f).y)
        lineTo(pt(-16f, 76f).x, pt(-16f, 76f).y)
        close()
    }
    drawPath(torsoPath, color = baseColor)
    drawPath(torsoPath, color = outlineColor, style = Stroke(width = 1.2f * u, join = StrokeJoin.Round))

    listOf(-1f, 1f).forEach { dir ->
        drawLine(baseColor, pt(dir * 23f, 34f), pt(dir * 30f, 62f), strokeWidth = 10f * u, cap = StrokeCap.Round)
        drawLine(baseColor, pt(dir * 30f, 62f), pt(dir * 33f, 88f), strokeWidth = 8f * u, cap = StrokeCap.Round)
    }

    listOf(-1f, 1f).forEach { dir ->
        drawLine(baseColor, pt(dir * 11f, 92f), pt(dir * 12f, 122f), strokeWidth = 13f * u, cap = StrokeCap.Round)
        drawLine(baseColor, pt(dir * 12f, 124f), pt(dir * 11f, 148f), strokeWidth = 9.5f * u, cap = StrokeCap.Round)
    }

    fun highlightOval(centerDx: Float, centerDy: Float, rw: Float, rh: Float, color: Color) {
        if (!zenMode) {
            drawOval(
                color = color.copy(alpha = 0.28f),
                topLeft = pt(centerDx - rw * 1.25f, centerDy - rh * 1.25f),
                size = Size(rw * 2.5f * u, rh * 2.5f * u)
            )
        }
        drawOval(
            color = color,
            topLeft = pt(centerDx - rw, centerDy - rh),
            size = Size(rw * 2f * u, rh * 2f * u)
        )
    }

    colorFor(MuscleGroup.SHOULDERS)?.let { c ->
        highlightOval(-22f, 35f, 6.5f, 6.5f, c)
        highlightOval(22f, 35f, 6.5f, 6.5f, c)
    }

    if (!showBack) {
        colorFor(MuscleGroup.CHEST)?.let { c ->
            highlightOval(-9f, 43f, 8.5f, 7f, c)
            highlightOval(9f, 43f, 8.5f, 7f, c)
        }
        colorFor(MuscleGroup.CORE)?.let { c -> highlightOval(0f, 63f, 9f, 13f, c) }
        colorFor(MuscleGroup.BICEPS)?.let { c ->
            highlightOval(-27f, 51f, 5f, 9f, c)
            highlightOval(27f, 51f, 5f, 9f, c)
        }
        colorFor(MuscleGroup.QUADS)?.let { c ->
            highlightOval(-11f, 108f, 6.5f, 14f, c)
            highlightOval(11f, 108f, 6.5f, 14f, c)
        }
    } else {
        colorFor(MuscleGroup.UPPER_BACK)?.let { c -> highlightOval(0f, 41f, 13f, 8f, c) }
        colorFor(MuscleGroup.LATS)?.let { c ->
            highlightOval(-12f, 56f, 7f, 11f, c)
            highlightOval(12f, 56f, 7f, 11f, c)
        }
        colorFor(MuscleGroup.TRICEPS)?.let { c ->
            highlightOval(-27f, 51f, 5f, 9f, c)
            highlightOval(27f, 51f, 5f, 9f, c)
        }
        colorFor(MuscleGroup.GLUTES)?.let { c ->
            highlightOval(-9f, 88f, 8f, 8f, c)
            highlightOval(9f, 88f, 8f, 8f, c)
        }
        colorFor(MuscleGroup.HAMSTRINGS)?.let { c ->
            highlightOval(-11f, 110f, 6f, 13f, c)
            highlightOval(11f, 110f, 6f, 13f, c)
        }
        colorFor(MuscleGroup.CALVES)?.let { c ->
            highlightOval(-11f, 135f, 4.8f, 9.5f, c)
            highlightOval(11f, 135f, 4.8f, 9.5f, c)
        }
    }
}
