package com.example.ui.components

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
import androidx.compose.ui.graphics.lerp
import com.example.data.ExerciseAnimationSpec
import com.example.data.ExerciseEquipmentType
import com.example.data.LimbTrajectory
import com.example.data.MovementArchetype
import com.example.data.MuscleGroup
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal val AnatomicalCardSurface = Color(0xFF080808)
internal val AnatomicalCardBorder = Color(0xFF1F1F1F)
internal val AnatomicalMuscleGraphite = Color(0xFF2C2C2E)
internal val AnatomicalContourSlate = Color(0xFF424246)
internal val AnatomicalEquipmentSteel = Color(0xFF52525B)
internal val AnatomicalEquipmentHighlight = Color(0xFF71717A)
internal val AnatomicalCrimson = Color(0xFFE50914)
internal val AnatomicalCrimsonPeak = Color(0xFFFF2432)

internal data class RepKinematics(
    val depth: Float,         // 0f = lockout/start, 1f = peak eccentric/bottom
    val contractionGlow: Float, // 0f..1f peaks bright during concentric contraction & lockout
    val isConcentric: Boolean,
    val phaseLabel: String
)

/**
 * Evaluates a realistic tempo curve:
 * - 0.00..0.42: Eccentric (smooth controlled descent / stretch, depth 0 -> 1)
 * - 0.42..0.56: Bottom Pause (controlled isometric pause at depth = 1)
 * - 0.56..0.90: Concentric (decisive contraction drive, depth 1 -> 0, crimson pulse peaks)
 * - 0.90..1.00: Peak Lockout (brief contraction squeeze at depth = 0)
 */
internal fun evaluateRepKinematics(phase: Float, isIsometric: Boolean): RepKinematics {
    val p = ((phase % 1f) + 1f) % 1f
    if (isIsometric) {
        val pulse = (0.5f + 0.5f * sin(p * 2f * PI.toFloat())).coerceIn(0f, 1f)
        return RepKinematics(
            depth = pulse * 0.25f,
            contractionGlow = 0.45f + 0.55f * pulse,
            isConcentric = pulse > 0.5f,
            phaseLabel = "HOLD · BRACE"
        )
    }

    return when {
        p < 0.42f -> {
            val t = p / 0.42f
            val eased = (1f - cos(t * PI.toFloat())) * 0.5f
            RepKinematics(
                depth = eased,
                contractionGlow = 0.18f + 0.18f * eased,
                isConcentric = false,
                phaseLabel = "ECCENTRIC"
            )
        }
        p < 0.56f -> {
            val t = (p - 0.42f) / 0.14f
            RepKinematics(
                depth = 1f,
                contractionGlow = 0.36f + 0.22f * sin(t * PI.toFloat()),
                isConcentric = false,
                phaseLabel = "BOTTOM PAUSE"
            )
        }
        p < 0.90f -> {
            val t = (p - 0.56f) / 0.34f
            val eased = (1f - cos(t * PI.toFloat())) * 0.5f
            RepKinematics(
                depth = 1f - eased,
                contractionGlow = (0.52f + 0.48f * eased).coerceIn(0f, 1f),
                isConcentric = true,
                phaseLabel = "CONCENTRIC"
            )
        }
        else -> {
            val t = (p - 0.90f) / 0.10f
            RepKinematics(
                depth = 0f,
                contractionGlow = (1f - 0.28f * t).coerceIn(0.65f, 1f),
                isConcentric = true,
                phaseLabel = "PEAK LOCKOUT"
            )
        }
    }
}

/**
 * Renders a sculpted 2D anatomical athlete silhouette (#2C2C2E muscles, #52525B equipment)
 * with dynamic #E50914 crimson muscle activation pulsing at peak contraction + directional arrows.
 */
internal fun DrawScope.drawAnatomicalArchetype(
    archetype: MovementArchetype,
    spec: ExerciseAnimationSpec,
    kin: RepKinematics,
    rawPhase: Float,
    compact: Boolean
) {
    val w = size.width
    val h = size.height
    val floorY = h * (if (compact) 0.88f else 0.86f)
    val unit = minOf(w, h)
    val crimsonActive = lerp(AnatomicalCrimson, AnatomicalCrimsonPeak, kin.contractionGlow)
    val eqStroke = (unit * if (compact) 0.048f else 0.022f).coerceIn(1.8f, 5.2f)

    // Subtle dark architectural calibration lines (full stage only)
    if (!compact) {
        val grid = Color.White.copy(alpha = 0.032f)
        for (i in 1..5) {
            val x = (w / 6f) * i
            drawLine(grid, Offset(x, h * 0.06f), Offset(x, floorY), strokeWidth = 1f)
        }
        for (j in 1..3) {
            val y = (floorY / 4f) * j
            drawLine(grid, Offset(w * 0.06f, y), Offset(w * 0.94f, y), strokeWidth = 1f)
        }
        // Subtle crimson ambient underglow pulsing with contraction
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AnatomicalCrimson.copy(alpha = 0.08f + 0.10f * kin.contractionGlow),
                    Color.Transparent
                ),
                center = Offset(w * 0.50f, h * 0.50f),
                radius = unit * 0.56f
            ),
            radius = unit * 0.56f,
            center = Offset(w * 0.50f, h * 0.50f)
        )
    }

    // Ground plane
    drawLine(
        color = AnatomicalEquipmentSteel.copy(alpha = if (compact) 0.50f else 0.42f),
        start = Offset(w * 0.10f, floorY),
        end = Offset(w * 0.90f, floorY),
        strokeWidth = if (compact) 1.4f else 2f,
        cap = StrokeCap.Round
    )

    // Helper: sculpted tapered anatomical limb segment
    fun drawMuscleLimb(
        start: Offset,
        end: Offset,
        startRadius: Float,
        endRadius: Float,
        bellyBulge: Float = 0f,
        activated: Boolean = false,
        muscleGlowSide: Float = 1f
    ) {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val midX = (start.x + end.x) * 0.5f
        val midY = (start.y + end.y) * 0.5f
        val midR = (startRadius + endRadius) * 0.5f + bellyBulge

        val path = Path().apply {
            moveTo(start.x + nx * startRadius, start.y + ny * startRadius)
            quadraticTo(
                midX + nx * midR,
                midY + ny * midR,
                end.x + nx * endRadius,
                end.y + ny * endRadius
            )
            lineTo(end.x - nx * endRadius, end.y - ny * endRadius)
            quadraticTo(
                midX - nx * (midR * 0.85f),
                midY - ny * (midR * 0.85f),
                start.x - nx * startRadius,
                start.y - ny * startRadius
            )
            close()
        }

        drawPath(path, color = AnatomicalMuscleGraphite)
        drawCircle(AnatomicalMuscleGraphite, startRadius, start)
        drawCircle(AnatomicalMuscleGraphite, endRadius, end)

        if (activated) {
            // Soft outer crimson activation aura at peak contraction
            if (!compact) {
                drawLine(
                    color = crimsonActive.copy(alpha = 0.22f + 0.24f * kin.contractionGlow),
                    start = Offset(start.x + dx * 0.18f, start.y + dy * 0.18f),
                    end = Offset(start.x + dx * 0.82f, start.y + dy * 0.82f),
                    strokeWidth = (startRadius + endRadius) * 1.45f,
                    cap = StrokeCap.Round
                )
            }
            // Sculpted crimson muscle belly inset along active muscle face
            val bellyStart = Offset(start.x + dx * 0.16f, start.y + dy * 0.16f)
            val bellyEnd = Offset(start.x + dx * 0.78f, start.y + dy * 0.78f)
            val bellyMid = Offset(
                (bellyStart.x + bellyEnd.x) * 0.5f + nx * muscleGlowSide * (startRadius * 0.26f),
                (bellyStart.y + bellyEnd.y) * 0.5f + ny * muscleGlowSide * (startRadius * 0.26f)
            )
            val musclePath = Path().apply {
                moveTo(bellyStart.x, bellyStart.y)
                quadraticTo(
                    bellyMid.x + nx * (midR * 0.62f),
                    bellyMid.y + ny * (midR * 0.62f),
                    bellyEnd.x,
                    bellyEnd.y
                )
                quadraticTo(
                    bellyMid.x - nx * (midR * 0.34f),
                    bellyMid.y - ny * (midR * 0.34f),
                    bellyStart.x,
                    bellyStart.y
                )
                close()
            }
            drawPath(
                path = musclePath,
                color = crimsonActive.copy(alpha = 0.76f + 0.24f * kin.contractionGlow)
            )
        }

        if (!compact) {
            drawPath(
                path = path,
                color = if (activated) crimsonActive.copy(alpha = 0.55f) else AnatomicalContourSlate,
                style = Stroke(width = 1.2f, join = StrokeJoin.Round)
            )
        }
    }

    fun drawHead(center: Offset, rScale: Float = 0.068f) {
        val r = (unit * if (compact) rScale * 1.22f else rScale).coerceIn(3.5f, 16f)
        drawCircle(AnatomicalMuscleGraphite, r, center)
        if (!compact) {
            drawCircle(AnatomicalContourSlate, r, center, style = Stroke(1.3f))
        }
    }

    fun drawTargetMusclePatch(center: Offset, rx: Float, ry: Float) {
        if (!compact) {
            drawOval(
                color = crimsonActive.copy(alpha = 0.24f + 0.24f * kin.contractionGlow),
                topLeft = Offset(center.x - rx * 1.45f, center.y - ry * 1.45f),
                size = Size(rx * 2.9f, ry * 2.9f)
            )
        }
        drawOval(
            color = crimsonActive.copy(alpha = 0.80f + 0.20f * kin.contractionGlow),
            topLeft = Offset(center.x - rx, center.y - ry),
            size = Size(rx * 2f, ry * 2f)
        )
    }

    fun drawMotionArrow(from: Offset, to: Offset) {
        if (compact) return
        val dx = to.x - from.x
        val dy = to.y - from.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (len < 6f) return
        val angle = atan2(dy.toDouble(), dx.toDouble()).toFloat()
        val headLen = (unit * 0.048f).coerceIn(7f, 12f)
        val arrowAlpha = 0.65f + 0.35f * kin.contractionGlow
        val color = AnatomicalCrimson.copy(alpha = arrowAlpha)
        drawLine(color, from, to, strokeWidth = 2.4f, cap = StrokeCap.Round)
        val wing1 = Offset(
            to.x - headLen * cos(angle - 0.52f),
            to.y - headLen * sin(angle - 0.52f)
        )
        val wing2 = Offset(
            to.x - headLen * cos(angle + 0.52f),
            to.y - headLen * sin(angle + 0.52f)
        )
        drawLine(color, to, wing1, strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawLine(color, to, wing2, strokeWidth = 2.4f, cap = StrokeCap.Round)
    }

    // Equipment helpers in crisp #52525B graphite steel
    fun drawFlatBench(leftX: Float, rightX: Float, benchY: Float) {
        drawRoundRect(
            color = AnatomicalEquipmentSteel,
            topLeft = Offset(leftX, benchY - eqStroke),
            size = Size(rightX - leftX, eqStroke * 2.2f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawLine(AnatomicalEquipmentSteel, Offset(leftX + (rightX - leftX) * 0.14f, benchY), Offset(leftX + (rightX - leftX) * 0.14f, floorY), eqStroke)
        drawLine(AnatomicalEquipmentSteel, Offset(rightX - (rightX - leftX) * 0.14f, benchY), Offset(rightX - (rightX - leftX) * 0.14f, floorY), eqStroke)
    }

    fun drawInclineBench(seatX: Float, seatY: Float, backTopX: Float, backTopY: Float) {
        drawLine(AnatomicalEquipmentSteel, Offset(seatX, seatY), Offset(seatX + w * 0.16f, seatY), eqStroke * 2.1f, StrokeCap.Round)
        drawLine(AnatomicalEquipmentSteel, Offset(seatX, seatY), Offset(backTopX, backTopY), eqStroke * 2.2f, StrokeCap.Round)
        drawLine(AnatomicalEquipmentSteel, Offset(seatX + w * 0.08f, seatY), Offset(seatX + w * 0.08f, floorY), eqStroke)
        drawLine(AnatomicalEquipmentSteel, Offset((seatX + backTopX) * 0.5f, (seatY + backTopY) * 0.5f), Offset(backTopX + w * 0.02f, floorY), eqStroke)
    }

    fun drawBarbellPlate(center: Offset, radiusScale: Float = 0.082f) {
        val r = (unit * if (compact) radiusScale * 1.15f else radiusScale).coerceIn(5.5f, 20f)
        drawCircle(AnatomicalEquipmentSteel, r, center)
        drawCircle(AnatomicalEquipmentHighlight, r * 0.84f, center, style = Stroke(if (compact) 1.2f else 2f))
        drawCircle(AnatomicalCardSurface, r * 0.24f, center)
    }

    fun drawDumbbell(center: Offset) {
        val pw = (unit * if (compact) 0.048f else 0.032f).coerceIn(3f, 8f)
        val ph = (unit * if (compact) 0.092f else 0.064f).coerceIn(5.5f, 15f)
        drawLine(AnatomicalEquipmentHighlight, Offset(center.x - pw * 1.15f, center.y), Offset(center.x + pw * 1.15f, center.y), eqStroke * 0.9f, StrokeCap.Round)
        drawRoundRect(AnatomicalEquipmentSteel, Offset(center.x - pw * 1.55f, center.y - ph * 0.5f), Size(pw * 0.85f, ph), CornerRadius(3f, 3f))
        drawRoundRect(AnatomicalEquipmentSteel, Offset(center.x + pw * 0.70f, center.y - ph * 0.5f), Size(pw * 0.85f, ph), CornerRadius(3f, 3f))
    }

    fun drawCableRig(towerX: Float, pulleyY: Float) {
        drawLine(AnatomicalEquipmentSteel, Offset(towerX, h * 0.12f), Offset(towerX, floorY), eqStroke * 1.5f, StrokeCap.Round)
        drawCircle(AnatomicalEquipmentHighlight, (unit * 0.028f).coerceIn(2.5f, 6.5f), Offset(towerX, pulleyY))
        drawRoundRect(
            color = AnatomicalEquipmentSteel.copy(alpha = 0.55f),
            topLeft = Offset(towerX - w * 0.04f, floorY - h * 0.26f),
            size = Size(w * 0.08f, h * 0.24f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }

    val rTorso = (unit * if (compact) 0.072f else 0.056f).coerceIn(3.5f, 15f)
    val rThigh = (unit * if (compact) 0.058f else 0.045f).coerceIn(3f, 12.5f)
    val rArm = (unit * if (compact) 0.044f else 0.034f).coerceIn(2.4f, 9.5f)
    val rDistal = rArm * 0.68f
    val depth = kin.depth // 0 = lockout/top, 1 = deep eccentric/bottom
    val usesDumbbells = spec.equipmentType == ExerciseEquipmentType.DUMBBELLS || spec.secondaryEquipment == ExerciseEquipmentType.DUMBBELLS

    when (archetype) {
        MovementArchetype.HORIZONTAL_PRESS -> {
            if (spec.limbTrajectory == LimbTrajectory.PUSH_UP) {
                val foot = Offset(w * 0.18f, floorY - rDistal)
                val hand = Offset(w * 0.74f, floorY - rDistal)
                val shoulderY = floorY - h * 0.29f + depth * h * 0.16f
                val shoulder = Offset(w * 0.71f, shoulderY)
                val hip = Offset(w * 0.44f, (foot.y + shoulderY) * 0.50f - h * 0.02f)
                val elbow = Offset(shoulder.x - w * 0.08f * depth, (shoulder.y + hand.y) * 0.52f)
                val head = Offset(shoulder.x + w * 0.10f, shoulder.y - h * 0.03f)

                drawMuscleLimb(foot, hip, rDistal, rThigh)
                drawMuscleLimb(hip, shoulder, rTorso * 0.85f, rTorso, bellyBulge = rTorso * 0.25f, activated = true)
                drawMuscleLimb(shoulder, elbow, rArm, rArm * 0.82f, activated = spec.primaryMuscleZone == MuscleGroup.TRICEPS)
                drawMuscleLimb(elbow, hand, rArm * 0.78f, rDistal)
                drawTargetMusclePatch(Offset(shoulder.x - w * 0.04f, shoulder.y + h * 0.04f), rTorso * 0.85f, rTorso * 0.55f)
                drawHead(head, 0.062f)
                val arrowX = w * 0.86f
                if (kin.isConcentric) drawMotionArrow(Offset(arrowX, floorY - h * 0.14f), Offset(arrowX, floorY - h * 0.34f))
                else drawMotionArrow(Offset(arrowX, floorY - h * 0.34f), Offset(arrowX, floorY - h * 0.14f))
            } else if (spec.limbTrajectory == LimbTrajectory.CABLE_FLY) {
                val leftPulley = Offset(w * 0.13f, h * 0.34f)
                val rightPulley = Offset(w * 0.87f, h * 0.34f)
                drawCableRig(leftPulley.x, leftPulley.y)
                drawCableRig(rightPulley.x, rightPulley.y)
                val hip = Offset(w * 0.50f, floorY - h * 0.34f)
                val shY = floorY - h * 0.60f
                val squeeze = 1f - depth
                val leftHand = Offset(w * 0.22f + squeeze * w * 0.24f, shY + h * 0.08f)
                val rightHand = Offset(w * 0.78f - squeeze * w * 0.24f, shY + h * 0.08f)
                drawLine(AnatomicalEquipmentHighlight, leftPulley, leftHand, eqStroke * 0.75f)
                drawLine(AnatomicalEquipmentHighlight, rightPulley, rightHand, eqStroke * 0.75f)
                drawMuscleLimb(Offset(w * 0.44f, floorY), hip, rDistal, rThigh)
                drawMuscleLimb(Offset(w * 0.56f, floorY), hip, rDistal, rThigh)
                drawMuscleLimb(hip, Offset(w * 0.50f, shY), rTorso * 0.9f, rTorso * 1.15f)
                drawTargetMusclePatch(Offset(w * 0.455f, shY + h * 0.06f), rTorso * 0.65f, rTorso * 0.55f)
                drawTargetMusclePatch(Offset(w * 0.545f, shY + h * 0.06f), rTorso * 0.65f, rTorso * 0.55f)
                drawMuscleLimb(Offset(w * 0.40f, shY), leftHand, rArm, rDistal, activated = false)
                drawMuscleLimb(Offset(w * 0.60f, shY), rightHand, rArm, rDistal, activated = false)
                drawHead(Offset(w * 0.50f, shY - h * 0.11f))
                if (kin.isConcentric) {
                    drawMotionArrow(Offset(w * 0.26f, shY - h * 0.08f), Offset(w * 0.42f, shY - h * 0.08f))
                    drawMotionArrow(Offset(w * 0.74f, shY - h * 0.08f), Offset(w * 0.58f, shY - h * 0.08f))
                } else {
                    drawMotionArrow(Offset(w * 0.42f, shY - h * 0.08f), Offset(w * 0.26f, shY - h * 0.08f))
                    drawMotionArrow(Offset(w * 0.58f, shY - h * 0.08f), Offset(w * 0.74f, shY - h * 0.08f))
                }
            } else {
                // Barbell / DB Bench Press or Floor Press
                val isFloor = spec.limbTrajectory == LimbTrajectory.FLOOR_PRESS
                val benchY = if (isFloor) floorY - rArm else floorY - h * 0.22f
                if (!isFloor) drawFlatBench(w * 0.20f, w * 0.74f, benchY)
                val head = Offset(w * 0.25f, benchY - h * 0.085f)
                val shoulder = Offset(w * 0.37f, benchY - h * 0.075f)
                val hip = Offset(w * 0.62f, benchY - h * 0.070f)
                val knee = Offset(w * 0.76f, if (isFloor) floorY - h * 0.18f else benchY + h * 0.01f)
                val foot = Offset(w * 0.80f, floorY - rDistal * 0.5f)

                val pressExtension = 1f - depth
                val hand = Offset(shoulder.x + w * 0.05f, shoulder.y - h * 0.10f - pressExtension * h * 0.26f)
                val elbow = Offset(shoulder.x - depth * w * 0.03f, (shoulder.y + hand.y) * 0.55f + depth * h * 0.08f)

                drawMuscleLimb(foot, knee, rDistal, rThigh * 0.85f)
                drawMuscleLimb(knee, hip, rThigh * 0.85f, rThigh)
                drawMuscleLimb(hip, shoulder, rTorso * 0.85f, rTorso * 1.1f)
                drawTargetMusclePatch(Offset(shoulder.x + w * 0.05f, shoulder.y - h * 0.035f), rTorso * 0.95f, rTorso * 0.58f)
                drawMuscleLimb(shoulder, elbow, rArm, rArm * 0.85f, activated = spec.primaryMuscleZone == MuscleGroup.TRICEPS)
                drawMuscleLimb(elbow, hand, rArm * 0.82f, rDistal)
                drawHead(head, 0.062f)
                if (usesDumbbells) drawDumbbell(hand) else drawBarbellPlate(hand, 0.076f)
                val arrowX = shoulder.x + w * 0.19f
                if (kin.isConcentric) drawMotionArrow(Offset(arrowX, shoulder.y - h * 0.14f), Offset(arrowX, shoulder.y - h * 0.36f))
                else drawMotionArrow(Offset(arrowX, shoulder.y - h * 0.36f), Offset(arrowX, shoulder.y - h * 0.14f))
            }
        }

        MovementArchetype.INCLINE_PRESS -> {
            val seatX = w * 0.52f
            val seatY = floorY - h * 0.20f
            val backTopX = w * 0.25f
            val backTopY = floorY - h * 0.48f
            drawInclineBench(seatX, seatY, backTopX, backTopY)
            val hip = Offset(seatX + w * 0.02f, seatY - h * 0.055f)
            val shoulder = Offset(backTopX + w * 0.10f, backTopY + h * 0.06f)
            val head = Offset(backTopX + w * 0.03f, backTopY - h * 0.05f)
            val knee = Offset(seatX + w * 0.18f, seatY + h * 0.01f)
            val foot = Offset(seatX + w * 0.22f, floorY - rDistal * 0.5f)

            val ext = 1f - depth
            val hand = Offset(shoulder.x + w * 0.08f - ext * w * 0.02f, shoulder.y - h * 0.06f - ext * h * 0.25f)
            val elbow = Offset(shoulder.x - depth * w * 0.03f, (shoulder.y + hand.y) * 0.56f + depth * h * 0.07f)

            drawMuscleLimb(foot, knee, rDistal, rThigh * 0.85f)
            drawMuscleLimb(knee, hip, rThigh * 0.85f, rThigh)
            drawMuscleLimb(hip, shoulder, rTorso * 0.85f, rTorso * 1.12f)
            drawTargetMusclePatch(Offset(shoulder.x + w * 0.05f, shoulder.y + h * 0.01f), rTorso * 0.92f, rTorso * 0.62f)
            drawMuscleLimb(shoulder, elbow, rArm, rArm * 0.84f, activated = true)
            drawMuscleLimb(elbow, hand, rArm * 0.80f, rDistal)
            drawHead(head, 0.060f)
            if (usesDumbbells) drawDumbbell(hand) else drawBarbellPlate(hand, 0.072f)
            val arrowX = shoulder.x + w * 0.22f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, shoulder.y - h * 0.08f), Offset(arrowX, shoulder.y - h * 0.30f))
            else drawMotionArrow(Offset(arrowX, shoulder.y - h * 0.30f), Offset(arrowX, shoulder.y - h * 0.08f))
        }

        MovementArchetype.VERTICAL_PRESS -> {
            val isSeated = spec.equipmentType == ExerciseEquipmentType.INCLINE_BENCH
            val hipY = if (isSeated) floorY - h * 0.27f else floorY - h * 0.36f
            if (isSeated) drawFlatBench(w * 0.35f, w * 0.65f, floorY - h * 0.21f)
            val hip = Offset(w * 0.50f, hipY)
            val shY = hipY - h * 0.24f
            val ext = 1f - depth
            val pressY = shY - h * 0.04f - ext * h * 0.22f
            val lSh = Offset(w * 0.41f, shY)
            val rSh = Offset(w * 0.59f, shY)
            val lHand = Offset(w * 0.33f + ext * w * 0.04f, pressY)
            val rHand = Offset(w * 0.67f - ext * w * 0.04f, pressY)
            val lElb = Offset(w * 0.31f + ext * w * 0.05f, (shY + pressY) * 0.55f + depth * h * 0.08f)
            val rElb = Offset(w * 0.69f - ext * w * 0.05f, (shY + pressY) * 0.55f + depth * h * 0.08f)

            if (usesDumbbells) {
                drawDumbbell(lHand); drawDumbbell(rHand)
            } else {
                drawLine(AnatomicalEquipmentHighlight, Offset(lHand.x - unit * 0.08f, pressY), Offset(rHand.x + unit * 0.08f, pressY), eqStroke, StrokeCap.Round)
                drawBarbellPlate(Offset(lHand.x - unit * 0.07f, pressY), 0.048f)
                drawBarbellPlate(Offset(rHand.x + unit * 0.07f, pressY), 0.048f)
            }
            drawMuscleLimb(Offset(w * 0.43f, floorY), hip, rDistal, rThigh)
            drawMuscleLimb(Offset(w * 0.57f, floorY), hip, rDistal, rThigh)
            drawMuscleLimb(hip, Offset(w * 0.50f, shY), rTorso * 0.9f, rTorso * 1.15f)
            drawMuscleLimb(lSh, lElb, rArm, rArm * 0.85f, activated = true)
            drawMuscleLimb(lElb, lHand, rArm * 0.82f, rDistal)
            drawMuscleLimb(rSh, rElb, rArm, rArm * 0.85f, activated = true)
            drawMuscleLimb(rElb, rHand, rArm * 0.82f, rDistal)
            // Deltoid caps pulsing crimson
            drawTargetMusclePatch(lSh, rArm * 1.12f, rArm * 0.95f)
            drawTargetMusclePatch(rSh, rArm * 1.12f, rArm * 0.95f)
            drawHead(Offset(w * 0.50f, shY - h * 0.095f))
            val arrowX = w * 0.82f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, shY), Offset(arrowX, shY - h * 0.24f))
            else drawMotionArrow(Offset(arrowX, shY - h * 0.24f), Offset(arrowX, shY))
        }

        MovementArchetype.SQUAT -> {
            val drop = depth * h * 0.24f
            val foot = Offset(w * 0.48f, floorY - rDistal * 0.5f)
            val knee = Offset(w * 0.61f + depth * w * 0.06f, floorY - h * 0.21f + drop * 0.26f)
            val hip = Offset(w * 0.41f - depth * w * 0.11f, floorY - h * 0.42f + drop)
            val shoulder = Offset(hip.x + w * 0.06f + depth * w * 0.07f, hip.y - h * 0.24f + drop * 0.10f)
            val hand = Offset(shoulder.x + w * 0.08f, shoulder.y + h * 0.04f)

            drawMuscleLimb(foot, knee, rDistal, rThigh * 0.82f, activated = spec.primaryMuscleZone == MuscleGroup.CALVES)
            drawMuscleLimb(knee, hip, rThigh * 0.88f, rThigh * 1.18f, bellyBulge = rThigh * 0.28f, activated = true)
            drawTargetMusclePatch(Offset(hip.x - w * 0.02f, hip.y + h * 0.01f), rThigh * 1.05f, rThigh * 0.85f)
            drawMuscleLimb(hip, shoulder, rTorso * 0.92f, rTorso * 1.05f)
            drawMuscleLimb(shoulder, hand, rArm * 0.9f, rDistal)
            drawHead(Offset(shoulder.x + w * 0.03f, shoulder.y - h * 0.095f))
            if (spec.equipmentType == ExerciseEquipmentType.BARBELL || spec.equipmentType == ExerciseEquipmentType.KETTLEBELL) {
                drawBarbellPlate(Offset(shoulder.x - w * 0.02f, shoulder.y - h * 0.02f), 0.068f)
            }
            val arrowX = w * 0.82f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, floorY - h * 0.24f), Offset(arrowX, floorY - h * 0.50f))
            else drawMotionArrow(Offset(arrowX, floorY - h * 0.50f), Offset(arrowX, floorY - h * 0.24f))
        }

        MovementArchetype.HINGE -> {
            if (spec.limbTrajectory == LimbTrajectory.HIP_THRUST) {
                val benchY = floorY - h * 0.25f
                drawFlatBench(w * 0.14f, w * 0.36f, benchY)
                val shoulder = Offset(w * 0.34f, benchY - h * 0.04f)
                val foot = Offset(w * 0.78f, floorY - rDistal * 0.4f)
                val knee = Offset(w * 0.73f, floorY - h * 0.24f)
                val hip = Offset(w * 0.53f, floorY - h * 0.28f + depth * h * 0.18f)
                drawMuscleLimb(foot, knee, rDistal, rThigh * 0.85f)
                drawMuscleLimb(knee, hip, rThigh * 0.9f, rThigh * 1.15f, activated = true)
                drawMuscleLimb(hip, shoulder, rTorso, rTorso)
                drawTargetMusclePatch(hip, rThigh * 1.1f, rThigh * 0.9f)
                drawBarbellPlate(Offset(hip.x, hip.y - h * 0.04f), 0.066f)
                drawHead(Offset(shoulder.x - w * 0.08f, shoulder.y - h * 0.05f), 0.060f)
                val arrowX = w * 0.53f
                if (kin.isConcentric) drawMotionArrow(Offset(arrowX, hip.y - h * 0.12f), Offset(arrowX, hip.y - h * 0.30f))
                else drawMotionArrow(Offset(arrowX, hip.y - h * 0.30f), Offset(arrowX, hip.y - h * 0.12f))
            } else {
                // Barbell Deadlift / RDL Hinge
                val foot = Offset(w * 0.46f, floorY - rDistal * 0.5f)
                val knee = Offset(w * 0.52f + depth * w * 0.02f, floorY - h * 0.21f + depth * h * 0.03f)
                val hip = Offset(w * 0.44f - depth * w * 0.14f, floorY - h * 0.44f + depth * h * 0.09f)
                val shoulder = Offset(hip.x + w * 0.04f + depth * w * 0.23f, hip.y - h * 0.23f + depth * h * 0.17f)
                val hand = Offset(shoulder.x, shoulder.y + h * 0.26f)

                drawMuscleLimb(foot, knee, rDistal, rThigh * 0.84f)
                drawMuscleLimb(knee, hip, rThigh * 0.92f, rThigh * 1.15f, bellyBulge = rThigh * 0.24f, activated = true, muscleGlowSide = -1f)
                drawMuscleLimb(hip, shoulder, rTorso * 0.95f, rTorso * 1.05f, activated = true, muscleGlowSide = -1f)
                drawTargetMusclePatch(hip, rThigh * 1.05f, rThigh * 0.82f)
                drawMuscleLimb(shoulder, hand, rArm * 0.9f, rDistal)
                drawBarbellPlate(hand, 0.080f)
                drawHead(Offset(shoulder.x + w * 0.07f * depth, shoulder.y - h * 0.09f + depth * h * 0.03f), 0.060f)
                val arrowX = w * 0.84f
                if (kin.isConcentric) drawMotionArrow(Offset(arrowX, floorY - h * 0.22f), Offset(arrowX, floorY - h * 0.48f))
                else drawMotionArrow(Offset(arrowX, floorY - h * 0.48f), Offset(arrowX, floorY - h * 0.22f))
            }
        }

        MovementArchetype.VERTICAL_PULL -> {
            val pull = 1f - depth
            val barY = h * 0.14f
            drawLine(AnatomicalEquipmentSteel, Offset(w * 0.14f, barY), Offset(w * 0.86f, barY), eqStroke * 1.8f, StrokeCap.Round)
            val lHand = Offset(w * 0.31f, barY)
            val rHand = Offset(w * 0.69f, barY)
            val shY = h * 0.44f - pull * h * 0.21f
            val lSh = Offset(w * 0.41f, shY)
            val rSh = Offset(w * 0.59f, shY)
            val lElb = Offset(w * 0.29f - pull * w * 0.04f, (barY + shY) * 0.56f + pull * h * 0.06f)
            val rElb = Offset(w * 0.71f + pull * w * 0.04f, (barY + shY) * 0.56f + pull * h * 0.06f)
            val hip = Offset(w * 0.50f, shY + h * 0.24f)
            val feet = Offset(w * 0.50f, (hip.y + h * 0.22f).coerceAtMost(floorY - 4f))

            drawMuscleLimb(hip, feet, rThigh, rDistal)
            drawMuscleLimb(hip, Offset(w * 0.50f, shY), rTorso * 0.88f, rTorso * 1.24f, activated = true)
            // Sculpted Lat Wings flaring in crimson
            drawTargetMusclePatch(Offset(w * 0.42f, shY + h * 0.10f), rTorso * 0.68f, rTorso * 1.05f)
            drawTargetMusclePatch(Offset(w * 0.58f, shY + h * 0.10f), rTorso * 0.68f, rTorso * 1.05f)
            drawMuscleLimb(lHand, lElb, rDistal, rArm * 0.85f)
            drawMuscleLimb(lElb, lSh, rArm * 0.9f, rArm, activated = spec.primaryMuscleZone == MuscleGroup.BICEPS)
            drawMuscleLimb(rHand, rElb, rDistal, rArm * 0.85f)
            drawMuscleLimb(rElb, rSh, rArm * 0.9f, rArm, activated = spec.primaryMuscleZone == MuscleGroup.BICEPS)
            drawHead(Offset(w * 0.50f, shY - h * 0.09f), 0.062f)
            val arrowX = w * 0.86f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, h * 0.54f), Offset(arrowX, h * 0.28f))
            else drawMotionArrow(Offset(arrowX, h * 0.28f), Offset(arrowX, h * 0.54f))
        }

        MovementArchetype.HORIZONTAL_ROW -> {
            val pull = 1f - depth
            val foot = Offset(w * 0.36f, floorY - rDistal * 0.5f)
            val knee = Offset(w * 0.42f, floorY - h * 0.21f)
            val hip = Offset(w * 0.33f, floorY - h * 0.42f)
            val shoulder = Offset(w * 0.62f, hip.y - h * 0.11f)
            val hand = Offset(shoulder.x - pull * w * 0.11f, shoulder.y + h * 0.28f - pull * h * 0.17f)
            val elbow = Offset(shoulder.x - w * 0.05f - pull * w * 0.12f, shoulder.y + h * 0.11f - pull * h * 0.13f)

            drawMuscleLimb(foot, knee, rDistal, rThigh * 0.85f)
            drawMuscleLimb(knee, hip, rThigh * 0.88f, rThigh)
            drawMuscleLimb(hip, shoulder, rTorso * 0.92f, rTorso * 1.12f, activated = true, muscleGlowSide = -1f)
            drawTargetMusclePatch(Offset(shoulder.x - w * 0.08f, shoulder.y + h * 0.01f), rTorso * 0.95f, rTorso * 0.68f)
            drawMuscleLimb(shoulder, elbow, rArm, rArm * 0.85f, activated = true)
            drawMuscleLimb(elbow, hand, rArm * 0.82f, rDistal)
            if (usesDumbbells) drawDumbbell(hand) else drawBarbellPlate(hand, 0.070f)
            drawHead(Offset(shoulder.x + w * 0.09f, shoulder.y - h * 0.04f), 0.060f)
            val arrowX = w * 0.82f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, floorY - h * 0.18f), Offset(arrowX, floorY - h * 0.42f))
            else drawMotionArrow(Offset(arrowX, floorY - h * 0.42f), Offset(arrowX, floorY - h * 0.18f))
        }

        MovementArchetype.ARM_CURL -> {
            val curl = 1f - depth
            val foot = Offset(w * 0.48f, floorY - rDistal * 0.5f)
            val hip = Offset(w * 0.48f, floorY - h * 0.37f)
            val shoulder = Offset(w * 0.48f, hip.y - h * 0.26f)
            val elbow = Offset(w * 0.50f, shoulder.y + h * 0.17f)
            val forearmLen = h * 0.19f
            val angle = (1.35f - curl * 2.15f)
            val hand = Offset(elbow.x + cos(angle) * forearmLen, elbow.y + sin(angle) * forearmLen)

            drawMuscleLimb(foot, hip, rDistal, rThigh)
            drawMuscleLimb(hip, shoulder, rTorso * 0.92f, rTorso * 1.08f)
            drawMuscleLimb(shoulder, elbow, rArm * 1.05f, rArm * 0.92f, bellyBulge = rArm * 0.35f, activated = true)
            drawTargetMusclePatch(Offset(shoulder.x + w * 0.025f, (shoulder.y + elbow.y) * 0.50f), rArm * 0.95f, rArm * 1.25f)
            drawMuscleLimb(elbow, hand, rArm * 0.84f, rDistal)
            if (usesDumbbells) drawDumbbell(hand) else drawBarbellPlate(hand, 0.056f)
            drawHead(Offset(shoulder.x, shoulder.y - h * 0.095f))
            val arrowX = w * 0.78f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, elbow.y + h * 0.08f), Offset(arrowX, shoulder.y + h * 0.02f))
            else drawMotionArrow(Offset(arrowX, shoulder.y + h * 0.02f), Offset(arrowX, elbow.y + h * 0.08f))
        }

        MovementArchetype.TRICEP_EXTENSION -> {
            val ext = 1f - depth
            val pulley = Offset(w * 0.22f, h * 0.16f)
            drawCableRig(pulley.x, pulley.y)
            val foot = Offset(w * 0.58f, floorY - rDistal * 0.5f)
            val hip = Offset(w * 0.58f, floorY - h * 0.37f)
            val shoulder = Offset(w * 0.56f, hip.y - h * 0.25f)
            val elbow = Offset(w * 0.54f, shoulder.y + h * 0.16f)
            val forearmLen = h * 0.19f
            val angle = -0.85f + ext * 1.95f
            val hand = Offset(elbow.x - cos(angle) * forearmLen, elbow.y + sin(angle) * forearmLen)

            drawLine(AnatomicalEquipmentHighlight, pulley, hand, eqStroke * 0.8f)
            drawMuscleLimb(foot, hip, rDistal, rThigh)
            drawMuscleLimb(hip, shoulder, rTorso * 0.92f, rTorso * 1.05f)
            drawMuscleLimb(shoulder, elbow, rArm * 1.05f, rArm * 0.90f, bellyBulge = rArm * 0.30f, activated = true, muscleGlowSide = -1f)
            drawTargetMusclePatch(Offset(shoulder.x + w * 0.02f, (shoulder.y + elbow.y) * 0.50f), rArm * 0.88f, rArm * 1.25f)
            drawMuscleLimb(elbow, hand, rArm * 0.82f, rDistal)
            drawHead(Offset(shoulder.x, shoulder.y - h * 0.095f))
            val arrowX = w * 0.34f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, elbow.y - h * 0.06f), Offset(arrowX, elbow.y + h * 0.16f))
            else drawMotionArrow(Offset(arrowX, elbow.y + h * 0.16f), Offset(arrowX, elbow.y - h * 0.06f))
        }

        MovementArchetype.LATERAL_RAISE -> {
            val lift = 1f - depth
            val hip = Offset(w * 0.50f, floorY - h * 0.36f)
            val shY = hip.y - h * 0.25f
            val lSh = Offset(w * 0.41f, shY)
            val rSh = Offset(w * 0.59f, shY)
            val armLen = h * 0.27f
            val angle = 0.20f + lift * 1.32f
            val lHand = Offset(lSh.x - sin(angle) * armLen, lSh.y + cos(angle) * armLen)
            val rHand = Offset(rSh.x + sin(angle) * armLen, rSh.y + cos(angle) * armLen)

            drawMuscleLimb(Offset(w * 0.44f, floorY), hip, rDistal, rThigh)
            drawMuscleLimb(Offset(w * 0.56f, floorY), hip, rDistal, rThigh)
            drawMuscleLimb(hip, Offset(w * 0.50f, shY), rTorso * 0.9f, rTorso * 1.15f)
            drawMuscleLimb(lSh, lHand, rArm, rDistal, activated = true)
            drawMuscleLimb(rSh, rHand, rArm, rDistal, activated = true)
            drawTargetMusclePatch(lSh, rArm * 1.18f, rArm * 1.0f)
            drawTargetMusclePatch(rSh, rArm * 1.18f, rArm * 1.0f)
            drawDumbbell(lHand); drawDumbbell(rHand)
            drawHead(Offset(w * 0.50f, shY - h * 0.095f))
            if (kin.isConcentric) {
                drawMotionArrow(Offset(w * 0.18f, shY + h * 0.16f), Offset(w * 0.18f, shY - h * 0.02f))
                drawMotionArrow(Offset(w * 0.82f, shY + h * 0.16f), Offset(w * 0.82f, shY - h * 0.02f))
            } else {
                drawMotionArrow(Offset(w * 0.18f, shY - h * 0.02f), Offset(w * 0.18f, shY + h * 0.16f))
                drawMotionArrow(Offset(w * 0.82f, shY - h * 0.02f), Offset(w * 0.82f, shY + h * 0.16f))
            }
        }

        MovementArchetype.CORE_FLEXION -> {
            if (spec.isIsometric) {
                val foot = Offset(w * 0.18f, floorY - rDistal * 0.5f)
                val elbow = Offset(w * 0.74f, floorY - rDistal)
                val breathe = sin(rawPhase * 2f * PI.toFloat()) * h * 0.012f
                val shoulder = Offset(w * 0.71f, floorY - h * 0.22f + breathe)
                val hip = Offset(w * 0.45f, floorY - h * 0.18f + breathe)
                drawMuscleLimb(foot, hip, rDistal, rThigh)
                drawMuscleLimb(hip, shoulder, rTorso * 0.95f, rTorso, activated = true)
                drawTargetMusclePatch(Offset((hip.x + shoulder.x) * 0.50f, (hip.y + shoulder.y) * 0.54f), rTorso * 1.25f, rTorso * 0.65f)
                drawMuscleLimb(shoulder, elbow, rArm, rDistal)
                drawHead(Offset(shoulder.x + w * 0.10f, shoulder.y - h * 0.02f), 0.060f)
            } else {
                // Hanging Leg Raise / Cable Crunch flexion
                val flex = 1f - depth
                val barY = h * 0.14f
                drawLine(AnatomicalEquipmentSteel, Offset(w * 0.28f, barY), Offset(w * 0.72f, barY), eqStroke * 1.7f, StrokeCap.Round)
                val hand = Offset(w * 0.46f, barY)
                val shoulder = Offset(w * 0.46f, barY + h * 0.20f)
                val hip = Offset(w * 0.46f, shoulder.y + h * 0.22f)
                val legLen = h * 0.28f
                val legAngle = 0.08f + flex * 1.48f
                val foot = Offset(hip.x + sin(legAngle) * legLen, hip.y + cos(legAngle) * legLen)

                drawMuscleLimb(hand, shoulder, rDistal, rArm)
                drawMuscleLimb(shoulder, hip, rTorso, rTorso * 0.95f, activated = true)
                drawTargetMusclePatch(Offset(hip.x + w * 0.02f, (shoulder.y + hip.y) * 0.54f), rTorso * 0.75f, rTorso * 1.15f)
                drawMuscleLimb(hip, foot, rThigh, rDistal, activated = false)
                drawHead(Offset(shoulder.x, shoulder.y - h * 0.085f), 0.058f)
                val arrowX = w * 0.78f
                if (kin.isConcentric) drawMotionArrow(Offset(arrowX, hip.y + h * 0.16f), Offset(arrowX, hip.y - h * 0.06f))
                else drawMotionArrow(Offset(arrowX, hip.y - h * 0.06f), Offset(arrowX, hip.y + h * 0.16f))
            }
        }

        MovementArchetype.CARDIO_STRIDE -> {
            val stride = sin(rawPhase * 2f * PI.toFloat())
            val bounce = kotlin.math.abs(cos(rawPhase * 2f * PI.toFloat())) * h * 0.035f
            val hip = Offset(w * 0.48f, floorY - h * 0.39f - bounce)
            val shoulder = Offset(w * 0.54f, hip.y - h * 0.23f)
            val fKnee = Offset(hip.x + stride * w * 0.16f, hip.y + h * 0.18f - (stride.coerceAtLeast(0f)) * h * 0.06f)
            val fFoot = Offset(fKnee.x - (1f - stride) * w * 0.08f, (fKnee.y + h * 0.19f).coerceAtMost(floorY))
            val bKnee = Offset(hip.x - stride * w * 0.16f, hip.y + h * 0.18f - ((-stride).coerceAtLeast(0f)) * h * 0.06f)
            val bFoot = Offset(bKnee.x - (1f + stride) * w * 0.08f, (bKnee.y + h * 0.19f).coerceAtMost(floorY))
            val fHand = Offset(shoulder.x - stride * w * 0.15f, shoulder.y + h * 0.13f)
            val bHand = Offset(shoulder.x + stride * w * 0.15f, shoulder.y + h * 0.13f)

            drawMuscleLimb(hip, bKnee, rThigh, rThigh * 0.8f, activated = true)
            drawMuscleLimb(bKnee, bFoot, rThigh * 0.78f, rDistal, activated = true)
            drawMuscleLimb(shoulder, bHand, rArm, rDistal)
            drawMuscleLimb(hip, shoulder, rTorso * 0.9f, rTorso)
            drawMuscleLimb(hip, fKnee, rThigh, rThigh * 0.82f, activated = true)
            drawMuscleLimb(fKnee, fFoot, rThigh * 0.78f, rDistal, activated = true)
            drawMuscleLimb(shoulder, fHand, rArm, rDistal)
            drawHead(Offset(shoulder.x + w * 0.03f, shoulder.y - h * 0.09f), 0.060f)
            drawMotionArrow(Offset(w * 0.72f, h * 0.26f), Offset(w * 0.88f, h * 0.26f))
        }

        MovementArchetype.CUSTOM_MUSCLE_PULSE -> {
            // Clean anatomical target-muscle pulse loop for user-created custom exercises
            val cx = w * 0.50f
            val u = minOf(w / 100f, (floorY - h * 0.06f) / 145f)
            val topY = h * 0.08f
            fun pt(dx: Float, dy: Float) = Offset(cx + dx * u, topY + dy * u)

            // Concentric pulse ring around target muscle
            if (!compact) {
                val ringScale = 1f + 0.35f * sin(rawPhase * 2f * PI.toFloat()).coerceAtLeast(0f)
                drawCircle(
                    color = AnatomicalCrimson.copy(alpha = 0.26f * (1.35f - ringScale).coerceIn(0.05f, 0.35f)),
                    radius = 28f * u * ringScale,
                    center = pt(0f, 64f),
                    style = Stroke(1.6f)
                )
            }

            drawCircle(AnatomicalMuscleGraphite, 10.5f * u, pt(0f, 13f))
            drawMuscleLimb(pt(0f, 88f), pt(0f, 31f), 14f * u, 19f * u)
            listOf(-1f, 1f).forEach { dir ->
                drawMuscleLimb(pt(dir * 20f, 35f), pt(dir * 27f, 62f), 5.8f * u, 4.6f * u)
                drawMuscleLimb(pt(dir * 27f, 62f), pt(dir * 30f, 86f), 4.5f * u, 3.6f * u)
                drawMuscleLimb(pt(dir * 10f, 88f), pt(dir * 11f, 118f), 7.5f * u, 5.8f * u)
                drawMuscleLimb(pt(dir * 11f, 118f), pt(dir * 10f, 142f), 5.6f * u, 4.0f * u)
            }

            when (spec.primaryMuscleZone) {
                MuscleGroup.CHEST -> {
                    drawTargetMusclePatch(pt(-8.5f, 43f), 7.8f * u, 6.2f * u)
                    drawTargetMusclePatch(pt(8.5f, 43f), 7.8f * u, 6.2f * u)
                }
                MuscleGroup.SHOULDERS -> {
                    drawTargetMusclePatch(pt(-20f, 35f), 6.2f * u, 6.2f * u)
                    drawTargetMusclePatch(pt(20f, 35f), 6.2f * u, 6.2f * u)
                }
                MuscleGroup.BICEPS, MuscleGroup.TRICEPS -> {
                    drawTargetMusclePatch(pt(-24f, 50f), 5.0f * u, 8.8f * u)
                    drawTargetMusclePatch(pt(24f, 50f), 5.0f * u, 8.8f * u)
                }
                MuscleGroup.UPPER_BACK, MuscleGroup.LATS -> {
                    drawTargetMusclePatch(pt(-11f, 52f), 7.2f * u, 11f * u)
                    drawTargetMusclePatch(pt(11f, 52f), 7.2f * u, 11f * u)
                }
                MuscleGroup.CORE -> {
                    drawTargetMusclePatch(pt(0f, 64f), 8.2f * u, 13f * u)
                }
                MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS -> {
                    drawTargetMusclePatch(pt(-10.5f, 104f), 6.5f * u, 13.5f * u)
                    drawTargetMusclePatch(pt(10.5f, 104f), 6.5f * u, 13.5f * u)
                }
                MuscleGroup.GLUTES -> {
                    drawTargetMusclePatch(pt(-9f, 86f), 7.8f * u, 7.8f * u)
                    drawTargetMusclePatch(pt(9f, 86f), 7.8f * u, 7.8f * u)
                }
                MuscleGroup.CALVES -> {
                    drawTargetMusclePatch(pt(-10.5f, 130f), 4.8f * u, 9.2f * u)
                    drawTargetMusclePatch(pt(10.5f, 130f), 4.8f * u, 9.2f * u)
                }
            }
        }
    }
}
