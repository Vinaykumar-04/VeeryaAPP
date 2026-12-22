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

internal val AnatomicalCardSurface = com.example.ui.theme.StudioPalette.StageAnatomySurface
internal val AnatomicalCardBorder = com.example.ui.theme.StudioPalette.BorderDark
internal val AnatomicalMuscleGraphite = com.example.ui.theme.StudioPalette.StageGraphite
internal val AnatomicalMuscleVolume = com.example.ui.theme.StudioPalette.StageMuscleVolume
internal val AnatomicalShoeDark = com.example.ui.theme.StudioPalette.MannequinNeutralDark
internal val AnatomicalContourSlate = com.example.ui.theme.StudioPalette.StageContourSlate
internal val AnatomicalEquipmentSteel = com.example.ui.theme.StudioPalette.StageEquipmentSteel
internal val AnatomicalEquipmentHighlight = com.example.ui.theme.StudioPalette.StageEquipmentLit
internal val AnatomicalCrimson = com.example.ui.theme.CrimsonAccent
internal val AnatomicalCrimsonPeak = com.example.ui.theme.StudioPalette.EmberPeakBright

internal data class RepKinematics(
    val depth: Float,           // 0f = lockout/start, 1f = peak eccentric/bottom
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
 * Renders a sculpted, athletic 2D anatomical athlete silhouette (#2C2C2E muscles,
 * #3A3A40 muscular volume highlights, #52525B equipment) with dynamic #E50914
 * crimson muscle activation pulsing at peak contraction + directional arrows.
 *
 * All radii scale proportionally from `unit = minOf(w, h)` with NO tiny raw-pixel
 * upper caps so the athlete retains substantial, athletic body mass across all
 * screen densities (mdpi..xxxhdpi) and both 48dp thumbnails and 248dp detail stages.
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
    val floorY = h * (if (compact) 0.90f else 0.88f)
    val unit = minOf(w, h)
    val crimsonActive = lerp(AnatomicalCrimson, AnatomicalCrimsonPeak, kin.contractionGlow)
    val eqStroke = (unit * if (compact) 0.042f else 0.024f).coerceAtLeast(1.8f)
    val contourStroke = (unit * 0.0055f).coerceAtLeast(1.2f)

    // Subtle dark architectural calibration lines (full stage only)
    if (!compact) {
        val grid = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.032f)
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
                    AnatomicalCrimson.copy(alpha = 0.09f + 0.11f * kin.contractionGlow),
                    Color.Transparent
                ),
                center = Offset(w * 0.50f, h * 0.50f),
                radius = unit * 0.58f
            ),
            radius = unit * 0.58f,
            center = Offset(w * 0.50f, h * 0.50f)
        )
    }

    // Ground plane
    drawLine(
        color = AnatomicalEquipmentSteel.copy(alpha = if (compact) 0.52f else 0.45f),
        start = Offset(w * 0.08f, floorY),
        end = Offset(w * 0.92f, floorY),
        strokeWidth = (unit * 0.009f).coerceAtLeast(1.4f),
        cap = StrokeCap.Round
    )

    // Proportional athletic body radii (density-independent via `unit`)
    val rTorso = (unit * if (compact) 0.094f else 0.086f).coerceAtLeast(3.6f)
    val rThigh = (unit * if (compact) 0.070f else 0.064f).coerceAtLeast(3.0f)
    val rCalf = rThigh * 0.72f
    val rArm = (unit * if (compact) 0.052f else 0.047f).coerceAtLeast(2.4f)
    val rForearm = rArm * 0.76f
    val rDistal = rArm * 0.56f

    // Helper: sculpted tapered anatomical limb segment with internal volume highlight + crimson belly
    fun drawMuscleLimb(
        start: Offset,
        end: Offset,
        startRadius: Float,
        endRadius: Float,
        bellyBulge: Float = 0.18f * startRadius,
        activated: Boolean = false,
        muscleGlowSide: Float = 1f
    ) {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        // Muscle belly sits ~42% from proximal joint for realistic anatomical taper (quad/bicep/calf)
        val bellyX = start.x + dx * 0.42f
        val bellyY = start.y + dy * 0.42f
        val frontMidR = (startRadius * 0.62f + endRadius * 0.38f) + bellyBulge
        val backMidR = (startRadius * 0.56f + endRadius * 0.44f) + bellyBulge * 0.55f

        val path = Path().apply {
            moveTo(start.x + nx * startRadius, start.y + ny * startRadius)
            quadraticTo(
                bellyX + nx * frontMidR,
                bellyY + ny * frontMidR,
                end.x + nx * endRadius,
                end.y + ny * endRadius
            )
            lineTo(end.x - nx * endRadius, end.y - ny * endRadius)
            quadraticTo(
                bellyX - nx * backMidR,
                bellyY - ny * backMidR,
                start.x - nx * startRadius,
                start.y - ny * startRadius
            )
            close()
        }

        drawPath(path, color = AnatomicalMuscleGraphite)
        drawCircle(AnatomicalMuscleGraphite, startRadius, start)
        drawCircle(AnatomicalMuscleGraphite, endRadius, end)

        // Subtle anatomical muscle volume ridge for 3D body presence
        if (!compact && !activated) {
            val ridgeStart = Offset(start.x + dx * 0.16f + nx * startRadius * 0.24f, start.y + dy * 0.16f + ny * startRadius * 0.24f)
            val ridgeEnd = Offset(start.x + dx * 0.72f + nx * endRadius * 0.20f, start.y + dy * 0.72f + ny * endRadius * 0.20f)
            drawLine(
                color = AnatomicalMuscleVolume,
                start = ridgeStart,
                end = ridgeEnd,
                strokeWidth = ((startRadius + endRadius) * 0.34f).coerceAtLeast(2f),
                cap = StrokeCap.Round
            )
        }

        if (activated) {
            // Soft outer crimson activation aura at peak contraction
            if (!compact) {
                drawLine(
                    color = crimsonActive.copy(alpha = 0.20f + 0.24f * kin.contractionGlow),
                    start = Offset(start.x + dx * 0.16f, start.y + dy * 0.16f),
                    end = Offset(start.x + dx * 0.80f, start.y + dy * 0.80f),
                    strokeWidth = (startRadius + endRadius) * 1.42f,
                    cap = StrokeCap.Round
                )
            }
            // Sculpted crimson muscle belly along the active anatomical face
            val bStart = Offset(start.x + dx * 0.14f, start.y + dy * 0.14f)
            val bEnd = Offset(start.x + dx * 0.78f, start.y + dy * 0.78f)
            val bMid = Offset(
                start.x + dx * 0.44f + nx * muscleGlowSide * (startRadius * 0.24f),
                start.y + dy * 0.44f + ny * muscleGlowSide * (startRadius * 0.24f)
            )
            val musclePath = Path().apply {
                moveTo(bStart.x, bStart.y)
                quadraticTo(
                    bMid.x + nx * (frontMidR * 0.64f),
                    bMid.y + ny * (frontMidR * 0.64f),
                    bEnd.x,
                    bEnd.y
                )
                quadraticTo(
                    bMid.x - nx * (backMidR * 0.36f),
                    bMid.y - ny * (backMidR * 0.36f),
                    bStart.x,
                    bStart.y
                )
                close()
            }
            drawPath(
                path = musclePath,
                color = crimsonActive.copy(alpha = 0.78f + 0.22f * kin.contractionGlow)
            )
        }

        if (!compact) {
            drawPath(
                path = path,
                color = if (activated) crimsonActive.copy(alpha = 0.58f) else AnatomicalContourSlate,
                style = Stroke(width = contourStroke, join = StrokeJoin.Round)
            )
        }
    }

    // Helper: sculpted V-taper front-view athletic torso (traps, broad chest, lat flare, trim waist, pelvis)
    fun drawSculptedFrontTorso(
        hipCenter: Offset,
        shoulderY: Float,
        chestHalfW: Float = rTorso * 1.62f,
        waistHalfW: Float = rTorso * 1.02f,
        hipHalfW: Float = rTorso * 1.18f,
        activated: Boolean = false
    ) {
        val cx = hipCenter.x
        val torsoH = (hipCenter.y - shoulderY).coerceAtLeast(rTorso * 1.8f)
        val neckBaseY = shoulderY - torsoH * 0.13f
        val neckHalfW = chestHalfW * 0.34f
        val latY = shoulderY + torsoH * 0.32f
        val waistY = shoulderY + torsoH * 0.74f
        val pelvisBottomY = hipCenter.y + rThigh * 0.78f

        val torsoPath = Path().apply {
            // Start at left neck/trap slope
            moveTo(cx - neckHalfW, neckBaseY)
            // Left trapezius out to broad shoulder cap
            quadraticTo(cx - chestHalfW * 0.62f, shoulderY - torsoH * 0.04f, cx - chestHalfW, shoulderY + torsoH * 0.05f)
            // Left lat sweep down to athletic tapered waist
            cubicTo(
                cx - chestHalfW * 1.04f, latY,
                cx - waistHalfW * 1.08f, waistY - torsoH * 0.10f,
                cx - waistHalfW, waistY
            )
            // Left hip/pelvis flare
            quadraticTo(cx - hipHalfW, hipCenter.y, cx - hipHalfW * 0.92f, pelvisBottomY)
            // Athletic crotch/pelvis center
            lineTo(cx, pelvisBottomY + rThigh * 0.18f)
            lineTo(cx + hipHalfW * 0.92f, pelvisBottomY)
            // Right hip/pelvis flare
            quadraticTo(cx + hipHalfW, hipCenter.y, cx + waistHalfW, waistY)
            // Right lat sweep up to right shoulder
            cubicTo(
                cx + waistHalfW * 1.08f, waistY - torsoH * 0.10f,
                cx + chestHalfW * 1.04f, latY,
                cx + chestHalfW, shoulderY + torsoH * 0.05f
            )
            // Right trapezius into neck
            quadraticTo(cx + chestHalfW * 0.62f, shoulderY - torsoH * 0.04f, cx + neckHalfW, neckBaseY)
            close()
        }

        drawPath(torsoPath, color = AnatomicalMuscleGraphite)

        // Subtle anatomical chest / sternum / core volume contours
        if (!compact) {
            val pecY = shoulderY + torsoH * 0.26f
            // Upper chest shading plates
            drawOval(
                color = AnatomicalMuscleVolume,
                topLeft = Offset(cx - chestHalfW * 0.78f, shoulderY + torsoH * 0.09f),
                size = Size(chestHalfW * 0.70f, torsoH * 0.25f)
            )
            drawOval(
                color = AnatomicalMuscleVolume,
                topLeft = Offset(cx + chestHalfW * 0.08f, shoulderY + torsoH * 0.09f),
                size = Size(chestHalfW * 0.70f, torsoH * 0.25f)
            )
            // Core abdominal midline & waist taper contour
            drawRoundRect(
                color = AnatomicalMuscleVolume.copy(alpha = 0.78f),
                topLeft = Offset(cx - waistHalfW * 0.56f, pecY + torsoH * 0.13f),
                size = Size(waistHalfW * 1.12f, torsoH * 0.36f),
                cornerRadius = CornerRadius(rTorso * 0.35f, rTorso * 0.35f)
            )
            // Subtle pectoral underline
            drawLine(
                color = AnatomicalCardSurface.copy(alpha = 0.45f),
                start = Offset(cx - chestHalfW * 0.65f, pecY + torsoH * 0.07f),
                end = Offset(cx + chestHalfW * 0.65f, pecY + torsoH * 0.07f),
                strokeWidth = contourStroke * 0.9f,
                cap = StrokeCap.Round
            )
            drawPath(
                path = torsoPath,
                color = if (activated) crimsonActive.copy(alpha = 0.55f) else AnatomicalContourSlate,
                style = Stroke(width = contourStroke, join = StrokeJoin.Round)
            )
        }
    }

    // Helper: sculpted side-profile athletic torso (full chest/ribcage curve, lat back sweep, waist, rounded glute)
    // `chestNormalSign`: +1f or -1f selects which perpendicular side of (hip -> shoulder) is the anterior chest.
    fun drawSculptedSideTorso(
        hip: Offset,
        shoulder: Offset,
        chestThickness: Float = rTorso * 1.32f,
        backThickness: Float = rTorso * 1.05f,
        waistFront: Float = rTorso * 0.84f,
        waistBack: Float = rTorso * 0.78f,
        gluteBack: Float = rTorso * 1.18f,
        chestNormalSign: Float = 1f,
        activated: Boolean = false
    ) {
        val dx = shoulder.x - hip.x
        val dy = shoulder.y - hip.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val ux = dx / len
        val uy = dy / len
        // Perpendicular pointing toward anterior chest
        val cxN = (-dy / len) * chestNormalSign
        val cyN = (dx / len) * chestNormalSign

        fun pt(along: Float, frontOffset: Float): Offset = Offset(
            hip.x + ux * (len * along) + cxN * frontOffset,
            hip.y + uy * (len * along) + cyN * frontOffset
        )

        val torsoPath = Path().apply {
            // Start at top of shoulder / base of neck
            moveTo(pt(1.04f, chestThickness * 0.30f).x, pt(1.04f, chestThickness * 0.30f).y)
            // Front pectoral/ribcage swell
            cubicTo(
                pt(0.86f, chestThickness * 1.16f).x, pt(0.86f, chestThickness * 1.16f).y,
                pt(0.56f, chestThickness * 0.98f).x, pt(0.56f, chestThickness * 0.98f).y,
                pt(0.32f, waistFront).x, pt(0.32f, waistFront).y
            )
            // Lower abdomen into front hip
            quadraticTo(
                pt(0.06f, waistFront * 0.94f).x, pt(0.06f, waistFront * 0.94f).y,
                pt(-0.10f, waistFront * 0.40f).x, pt(-0.10f, waistFront * 0.40f).y
            )
            // Rounded glute mass at posterior hip
            cubicTo(
                pt(-0.14f, -gluteBack * 0.88f).x, pt(-0.14f, -gluteBack * 0.88f).y,
                pt(0.10f, -gluteBack * 1.14f).x, pt(0.10f, -gluteBack * 1.14f).y,
                pt(0.34f, -waistBack).x, pt(0.34f, -waistBack).y
            )
            // Lumbar curve sweeping out into upper-back lat & traps thickness
            cubicTo(
                pt(0.58f, -backThickness * 0.96f).x, pt(0.58f, -backThickness * 0.96f).y,
                pt(0.88f, -backThickness * 1.12f).x, pt(0.88f, -backThickness * 1.12f).y,
                pt(1.04f, -backThickness * 0.38f).x, pt(1.04f, -backThickness * 0.38f).y
            )
            close()
        }

        drawPath(torsoPath, color = AnatomicalMuscleGraphite)
        drawCircle(AnatomicalMuscleGraphite, rTorso * 0.92f, hip)
        drawCircle(AnatomicalMuscleGraphite, rTorso * 0.96f, shoulder)

        // Subtle volumetric ribcage/back highlight so side profile reads unmistakably muscular
        if (!compact) {
            val volStart = pt(0.24f, chestThickness * 0.24f)
            val volEnd = pt(0.80f, chestThickness * 0.48f)
            drawLine(
                color = AnatomicalMuscleVolume,
                start = volStart,
                end = volEnd,
                strokeWidth = rTorso * 0.56f,
                cap = StrokeCap.Round
            )
            drawPath(
                path = torsoPath,
                color = if (activated) crimsonActive.copy(alpha = 0.55f) else AnatomicalContourSlate,
                style = Stroke(width = contourStroke, join = StrokeJoin.Round)
            )
        }
    }

    // Helper: muscular neck + anatomically proportioned head with cranium/jaw presence
    fun drawNeckAndHead(shoulderAnchor: Offset, headCenter: Offset, rScale: Float = 0.072f) {
        val r = (unit * if (compact) rScale * 1.12f else rScale).coerceAtLeast(3.6f)
        val neckW = r * 0.96f
        // Muscular neck column + trapezius bridge
        drawLine(
            color = AnatomicalMuscleGraphite,
            start = shoulderAnchor,
            end = headCenter,
            strokeWidth = neckW,
            cap = StrokeCap.Round
        )
        // Head cranium
        drawCircle(AnatomicalMuscleGraphite, r, headCenter)
        if (!compact) {
            // Subtle temple/brow volume highlight
            drawCircle(
                color = AnatomicalMuscleVolume,
                radius = r * 0.48f,
                center = Offset(headCenter.x - r * 0.16f, headCenter.y - r * 0.18f)
            )
            drawCircle(AnatomicalContourSlate, r, headCenter, style = Stroke(contourStroke))
        }
    }

    // Helper: grounded athletic shoe/foot anchored to the ground plane
    fun drawShoeFoot(ankle: Offset, facingDir: Float = 1f, scale: Float = 1f) {
        val shoeLen = rThigh * 1.48f * scale
        val shoeH = rThigh * 0.54f * scale
        val heelX = ankle.x - facingDir * shoeLen * 0.28f
        val toeX = ankle.x + facingDir * shoeLen * 0.72f
        val soleY = (ankle.y + shoeH * 0.52f).coerceAtMost(floorY)
        val topY = soleY - shoeH

        val shoePath = Path().apply {
            moveTo(heelX, soleY)
            lineTo(toeX, soleY)
            quadraticTo(toeX + facingDir * shoeH * 0.25f, soleY - shoeH * 0.45f, ankle.x + facingDir * shoeLen * 0.28f, topY)
            lineTo(heelX, topY + shoeH * 0.15f)
            close()
        }
        drawPath(shoePath, color = AnatomicalShoeDark)
        if (!compact) {
            drawPath(shoePath, color = AnatomicalContourSlate, style = Stroke(contourStroke * 0.9f, join = StrokeJoin.Round))
        }
    }

    // Helper: clenched grip hand
    fun drawGripHand(hand: Offset, scale: Float = 1f) {
        val r = rDistal * 1.15f * scale
        drawCircle(AnatomicalMuscleGraphite, r, hand)
        if (!compact) {
            drawCircle(AnatomicalContourSlate, r, hand, style = Stroke(contourStroke * 0.85f))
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
            color = crimsonActive.copy(alpha = 0.82f + 0.18f * kin.contractionGlow),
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
        val headLen = (unit * 0.048f).coerceAtLeast(8f)
        val arrowStroke = (unit * 0.011f).coerceAtLeast(2.4f)
        val arrowAlpha = 0.68f + 0.32f * kin.contractionGlow
        val color = AnatomicalCrimson.copy(alpha = arrowAlpha)
        drawLine(color, from, to, strokeWidth = arrowStroke, cap = StrokeCap.Round)
        val wing1 = Offset(
            to.x - headLen * cos(angle - 0.52f),
            to.y - headLen * sin(angle - 0.52f)
        )
        val wing2 = Offset(
            to.x - headLen * cos(angle + 0.52f),
            to.y - headLen * sin(angle + 0.52f)
        )
        drawLine(color, to, wing1, strokeWidth = arrowStroke, cap = StrokeCap.Round)
        drawLine(color, to, wing2, strokeWidth = arrowStroke, cap = StrokeCap.Round)
    }

    // High-detail realistic studio gym equipment props (padded benches, Olympic plates, hex dumbbells, cable tower)
    fun drawFlatBench(leftX: Float, rightX: Float, benchY: Float) {
        val benchW = rightX - leftX
        val padH = (eqStroke * 2.4f).coerceAtLeast(5.5f)
        val beamY = benchY + padH * 0.65f
        val leftLegX = leftX + benchW * 0.14f
        val rightLegX = rightX - benchW * 0.14f

        // Steel support legs + rubber floor feet
        drawLine(AnatomicalEquipmentSteel, Offset(leftLegX, beamY), Offset(leftLegX - benchW * 0.03f, floorY), eqStroke * 1.15f, StrokeCap.Round)
        drawLine(AnatomicalEquipmentSteel, Offset(rightLegX, beamY), Offset(rightLegX + benchW * 0.03f, floorY), eqStroke * 1.15f, StrokeCap.Round)
        drawLine(com.example.ui.theme.StudioPalette.StageFootDark, Offset(leftLegX - benchW * 0.08f, floorY), Offset(leftLegX + benchW * 0.04f, floorY), eqStroke * 1.25f, StrokeCap.Round)
        drawLine(com.example.ui.theme.StudioPalette.StageFootDark, Offset(rightLegX - benchW * 0.04f, floorY), Offset(rightLegX + benchW * 0.08f, floorY), eqStroke * 1.25f, StrokeCap.Round)
        // Under-bench steel frame spine
        drawLine(AnatomicalEquipmentSteel, Offset(leftLegX, beamY), Offset(rightLegX, beamY), eqStroke * 1.1f, StrokeCap.Round)
        // Upholstered leather bench pad + specular top seam
        drawRoundRect(
            color = com.example.ui.theme.StudioPalette.StagePadDark,
            topLeft = Offset(leftX, benchY - padH * 0.45f),
            size = Size(benchW, padH),
            cornerRadius = CornerRadius(padH * 0.42f, padH * 0.42f)
        )
        drawRoundRect(
            color = AnatomicalEquipmentHighlight.copy(alpha = 0.55f),
            topLeft = Offset(leftX, benchY - padH * 0.45f),
            size = Size(benchW, padH),
            cornerRadius = CornerRadius(padH * 0.42f, padH * 0.42f),
            style = Stroke(width = (contourStroke * 0.9f).coerceAtLeast(1.1f))
        )
        if (!compact) {
            drawLine(
                color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.16f),
                start = Offset(leftX + padH * 0.6f, benchY - padH * 0.25f),
                end = Offset(rightX - padH * 0.6f, benchY - padH * 0.25f),
                strokeWidth = 1.2f,
                cap = StrokeCap.Round
            )
            // Subtle upright barbell rack post behind head end when barbell benching
            if (spec.equipmentType == ExerciseEquipmentType.FLAT_BENCH || spec.secondaryEquipment == ExerciseEquipmentType.BARBELL) {
                val rackX = leftX + benchW * 0.08f
                drawLine(AnatomicalEquipmentSteel.copy(alpha = 0.72f), Offset(rackX, floorY), Offset(rackX, benchY - h * 0.26f), eqStroke * 0.95f, StrokeCap.Round)
                drawLine(AnatomicalEquipmentHighlight, Offset(rackX - w * 0.015f, benchY - h * 0.26f), Offset(rackX + w * 0.015f, benchY - h * 0.26f), eqStroke * 0.9f, StrokeCap.Round)
            }
        }
    }

    fun drawInclineBench(seatX: Float, seatY: Float, backTopX: Float, backTopY: Float) {
        val padStroke = (eqStroke * 2.5f).coerceAtLeast(6f)
        val frontFootX = seatX + w * 0.12f
        val rearFootX = backTopX + w * 0.02f
        val midBackX = (seatX + backTopX) * 0.50f
        val midBackY = (seatY + backTopY) * 0.50f

        // Base steel frame + ladder adjustment strut
        drawLine(AnatomicalEquipmentSteel, Offset(rearFootX, floorY - eqStroke * 0.5f), Offset(frontFootX, floorY - eqStroke * 0.5f), eqStroke * 1.1f, StrokeCap.Round)
        drawLine(AnatomicalEquipmentSteel, Offset(seatX + w * 0.07f, seatY + eqStroke * 0.8f), Offset(frontFootX, floorY), eqStroke * 1.15f, StrokeCap.Round)
        drawLine(AnatomicalEquipmentSteel, Offset(midBackX, midBackY + eqStroke * 0.6f), Offset(rearFootX, floorY), eqStroke * 1.15f, StrokeCap.Round)
        // Chrome incline adjustment pin strut
        drawLine(AnatomicalEquipmentHighlight, Offset(midBackX - w * 0.02f, midBackY + eqStroke * 0.8f), Offset(seatX + w * 0.02f, floorY - eqStroke), eqStroke * 0.75f, StrokeCap.Round)
        // Upholstered seat & angled backrest pads
        drawLine(com.example.ui.theme.StudioPalette.StagePadDark, Offset(seatX, seatY), Offset(seatX + w * 0.16f, seatY - h * 0.015f), padStroke, StrokeCap.Round)
        drawLine(com.example.ui.theme.StudioPalette.StagePadDark, Offset(seatX - w * 0.01f, seatY), Offset(backTopX, backTopY), padStroke, StrokeCap.Round)
        // Top leather highlight edges
        drawLine(AnatomicalEquipmentHighlight.copy(alpha = 0.62f), Offset(seatX, seatY - padStroke * 0.35f), Offset(seatX + w * 0.15f, seatY - h * 0.015f - padStroke * 0.35f), 1.3f, StrokeCap.Round)
        drawLine(AnatomicalEquipmentHighlight.copy(alpha = 0.62f), Offset(seatX, seatY - padStroke * 0.25f), Offset(backTopX, backTopY - padStroke * 0.25f), 1.3f, StrokeCap.Round)
    }

    fun drawBarbellPlate(center: Offset, radiusScale: Float = 0.090f) {
        val r = (unit * if (compact) radiusScale * 1.10f else radiusScale).coerceAtLeast(6.0f)
        // Outer matte rubber Olympic bumper plate
        drawCircle(com.example.ui.theme.StudioPalette.StagePlateCore, r, center)
        drawCircle(AnatomicalEquipmentSteel, r, center, style = Stroke((unit * 0.009f).coerceAtLeast(1.4f)))
        // Metallic inner rim + signature crimson Olympic ring
        drawCircle(AnatomicalEquipmentHighlight, r * 0.78f, center, style = Stroke((unit * 0.008f).coerceAtLeast(1.2f)))
        if (!compact) {
            drawCircle(AnatomicalCrimson.copy(alpha = 0.85f), r * 0.56f, center, style = Stroke((unit * 0.007f).coerceAtLeast(1.2f)))
        }
        // Brushed steel barbell sleeve hub
        drawCircle(AnatomicalEquipmentHighlight, r * 0.28f, center)
        drawCircle(AnatomicalCardSurface, r * 0.13f, center)
    }

    fun drawDumbbell(center: Offset) {
        val pw = (unit * if (compact) 0.048f else 0.036f).coerceAtLeast(3.4f)
        val ph = (unit * if (compact) 0.100f else 0.080f).coerceAtLeast(6.0f)
        // Knurled chrome handle
        drawLine(
            AnatomicalEquipmentHighlight,
            Offset(center.x - pw * 1.20f, center.y),
            Offset(center.x + pw * 1.20f, center.y),
            eqStroke * 0.95f,
            StrokeCap.Round
        )
        // Left & right hexagonal matte-rubber dumbbell heads with bevel highlight
        val leftHead = Offset(center.x - pw * 1.75f, center.y - ph * 0.5f)
        val rightHead = Offset(center.x + pw * 0.75f, center.y - ph * 0.5f)
        val headSize = Size(pw * 1.0f, ph)
        val corner = CornerRadius(pw * 0.34f, pw * 0.34f)
        drawRoundRect(com.example.ui.theme.StudioPalette.StageDumbbellHead, leftHead, headSize, corner)
        drawRoundRect(com.example.ui.theme.StudioPalette.StageDumbbellHead, rightHead, headSize, corner)
        drawRoundRect(AnatomicalEquipmentHighlight.copy(alpha = 0.75f), leftHead, headSize, corner, style = Stroke((unit * 0.006f).coerceAtLeast(1.1f)))
        drawRoundRect(AnatomicalEquipmentHighlight.copy(alpha = 0.75f), rightHead, headSize, corner, style = Stroke((unit * 0.006f).coerceAtLeast(1.1f)))
    }

    fun drawCableRig(towerX: Float, pulleyY: Float) {
        // Upright dual-post steel cable tower
        drawLine(AnatomicalEquipmentSteel, Offset(towerX - w * 0.012f, h * 0.08f), Offset(towerX - w * 0.012f, floorY), eqStroke * 1.05f, StrokeCap.Round)
        drawLine(AnatomicalEquipmentSteel, Offset(towerX + w * 0.012f, h * 0.08f), Offset(towerX + w * 0.012f, floorY), eqStroke * 1.05f, StrokeCap.Round)
        // Stacked weight plates at base with horizontal plate slots
        val stackLeft = towerX - w * 0.044f
        val stackW = w * 0.088f
        val stackH = h * 0.26f
        val stackTop = floorY - stackH - h * 0.015f
        drawRoundRect(
            color = com.example.ui.theme.StudioPalette.StagePlateCore,
            topLeft = Offset(stackLeft, stackTop),
            size = Size(stackW, stackH),
            cornerRadius = CornerRadius(eqStroke * 0.55f, eqStroke * 0.55f)
        )
        drawRoundRect(
            color = AnatomicalEquipmentSteel,
            topLeft = Offset(stackLeft, stackTop),
            size = Size(stackW, stackH),
            cornerRadius = CornerRadius(eqStroke * 0.55f, eqStroke * 0.55f),
            style = Stroke(1.1f)
        )
        if (!compact) {
            for (slot in 1..4) {
                val sy = stackTop + (stackH / 5f) * slot
                drawLine(AnatomicalCardSurface, Offset(stackLeft + 2f, sy), Offset(stackLeft + stackW - 2f, sy), 1.1f)
            }
            // Selector pin crimson dot
            drawCircle(AnatomicalCrimson, (unit * 0.010f).coerceAtLeast(2f), Offset(towerX, stackTop + stackH * 0.40f))
        }
        // Pulley wheel carriage + chrome axle
        val pulleyR = (unit * 0.032f).coerceAtLeast(3f)
        drawCircle(com.example.ui.theme.StudioPalette.StagePulleyDark, pulleyR, Offset(towerX, pulleyY))
        drawCircle(AnatomicalEquipmentHighlight, pulleyR, Offset(towerX, pulleyY), style = Stroke(1.4f))
        drawCircle(AnatomicalEquipmentHighlight, pulleyR * 0.35f, Offset(towerX, pulleyY))
    }

    val depth = kin.depth // 0 = lockout/top, 1 = deep eccentric/bottom
    val usesDumbbells = spec.equipmentType == ExerciseEquipmentType.DUMBBELLS || spec.secondaryEquipment == ExerciseEquipmentType.DUMBBELLS

    when (archetype) {
        MovementArchetype.HORIZONTAL_PRESS -> {
            if (spec.limbTrajectory == LimbTrajectory.PUSH_UP) {
                val foot = Offset(w * 0.17f, floorY - rDistal * 0.6f)
                val hand = Offset(w * 0.72f, floorY - rDistal * 0.55f)
                val shoulderY = floorY - h * 0.32f + depth * h * 0.16f
                val shoulder = Offset(w * 0.69f, shoulderY)
                val hip = Offset(w * 0.43f, (foot.y + shoulderY) * 0.50f - h * 0.03f)
                val knee = Offset((foot.x + hip.x) * 0.52f, (foot.y + hip.y) * 0.52f + h * 0.01f)
                val elbow = Offset(shoulder.x - w * 0.09f * depth, (shoulder.y + hand.y) * 0.52f)
                val head = Offset(shoulder.x + w * 0.11f, shoulder.y - h * 0.03f)

                drawShoeFoot(foot, facingDir = -0.3f, scale = 0.85f)
                drawMuscleLimb(foot, knee, rDistal * 0.9f, rCalf * 0.95f)
                drawMuscleLimb(knee, hip, rCalf * 0.95f, rThigh)
                // Chest faces downward (positive y): from hip->shoulder (+dx, -dy), (-dy, dx) points (+y) -> chestNormalSign = +1f
                drawSculptedSideTorso(
                    hip = hip,
                    shoulder = shoulder,
                    chestThickness = rTorso * 1.15f,
                    backThickness = rTorso * 0.90f,
                    chestNormalSign = 1f,
                    activated = true
                )
                drawTargetMusclePatch(Offset(shoulder.x - w * 0.05f, shoulder.y + h * 0.055f), rTorso * 0.85f, rTorso * 0.52f)
                drawMuscleLimb(shoulder, elbow, rArm * 1.05f, rArm * 0.86f, activated = spec.primaryMuscleZone == MuscleGroup.TRICEPS)
                drawMuscleLimb(elbow, hand, rForearm, rDistal)
                drawGripHand(hand)
                drawNeckAndHead(shoulder, head, 0.068f)
                val arrowX = w * 0.87f
                if (kin.isConcentric) drawMotionArrow(Offset(arrowX, floorY - h * 0.14f), Offset(arrowX, floorY - h * 0.36f))
                else drawMotionArrow(Offset(arrowX, floorY - h * 0.36f), Offset(arrowX, floorY - h * 0.14f))
            } else if (spec.limbTrajectory == LimbTrajectory.CABLE_FLY) {
                val leftPulley = Offset(w * 0.12f, h * 0.34f)
                val rightPulley = Offset(w * 0.88f, h * 0.34f)
                drawCableRig(leftPulley.x, leftPulley.y)
                drawCableRig(rightPulley.x, rightPulley.y)
                val hip = Offset(w * 0.50f, floorY - h * 0.35f)
                val shY = floorY - h * 0.61f
                val lSh = Offset(w * 0.40f, shY + h * 0.02f)
                val rSh = Offset(w * 0.60f, shY + h * 0.02f)
                val squeeze = 1f - depth
                val leftHand = Offset(w * 0.22f + squeeze * w * 0.23f, shY + h * 0.09f)
                val rightHand = Offset(w * 0.78f - squeeze * w * 0.23f, shY + h * 0.09f)
                val lElb = Offset((lSh.x + leftHand.x) * 0.5f - w * 0.03f, (lSh.y + leftHand.y) * 0.5f + h * 0.04f)
                val rElb = Offset((rSh.x + rightHand.x) * 0.5f + w * 0.03f, (rSh.y + rightHand.y) * 0.5f + h * 0.04f)

                drawLine(AnatomicalEquipmentHighlight, leftPulley, leftHand, eqStroke * 0.75f)
                drawLine(AnatomicalEquipmentHighlight, rightPulley, rightHand, eqStroke * 0.75f)

                val lKnee = Offset(w * 0.44f, floorY - h * 0.17f)
                val rKnee = Offset(w * 0.56f, floorY - h * 0.17f)
                val lAnkle = Offset(w * 0.43f, floorY - rDistal * 0.5f)
                val rAnkle = Offset(w * 0.57f, floorY - rDistal * 0.5f)
                drawShoeFoot(lAnkle, facingDir = -1f, scale = 0.82f)
                drawShoeFoot(rAnkle, facingDir = 1f, scale = 0.82f)
                drawMuscleLimb(Offset(w * 0.45f, hip.y), lKnee, rThigh, rCalf)
                drawMuscleLimb(lKnee, lAnkle, rCalf, rDistal)
                drawMuscleLimb(Offset(w * 0.55f, hip.y), rKnee, rThigh, rCalf)
                drawMuscleLimb(rKnee, rAnkle, rCalf, rDistal)

                drawSculptedFrontTorso(hip, shY, activated = true)
                drawTargetMusclePatch(Offset(w * 0.452f, shY + h * 0.068f), rTorso * 0.62f, rTorso * 0.48f)
                drawTargetMusclePatch(Offset(w * 0.548f, shY + h * 0.068f), rTorso * 0.62f, rTorso * 0.48f)

                drawMuscleLimb(lSh, lElb, rArm, rArm * 0.84f)
                drawMuscleLimb(lElb, leftHand, rForearm, rDistal)
                drawMuscleLimb(rSh, rElb, rArm, rArm * 0.84f)
                drawMuscleLimb(rElb, rightHand, rForearm, rDistal)
                drawGripHand(leftHand)
                drawGripHand(rightHand)
                drawNeckAndHead(Offset(w * 0.50f, shY - h * 0.01f), Offset(w * 0.50f, shY - h * 0.12f), 0.070f)

                if (kin.isConcentric) {
                    drawMotionArrow(Offset(w * 0.25f, shY - h * 0.09f), Offset(w * 0.41f, shY - h * 0.09f))
                    drawMotionArrow(Offset(w * 0.75f, shY - h * 0.09f), Offset(w * 0.59f, shY - h * 0.09f))
                } else {
                    drawMotionArrow(Offset(w * 0.41f, shY - h * 0.09f), Offset(w * 0.25f, shY - h * 0.09f))
                    drawMotionArrow(Offset(w * 0.59f, shY - h * 0.09f), Offset(w * 0.75f, shY - h * 0.09f))
                }
            } else {
                // Barbell / DB Bench Press or Floor Press
                val isFloor = spec.limbTrajectory == LimbTrajectory.FLOOR_PRESS
                val benchY = if (isFloor) floorY - rArm * 0.7f else floorY - h * 0.22f
                if (!isFloor) drawFlatBench(w * 0.18f, w * 0.73f, benchY)
                val shoulder = Offset(w * 0.36f, benchY - h * 0.085f)
                val head = Offset(w * 0.23f, benchY - h * 0.095f)
                val hip = Offset(w * 0.62f, benchY - h * 0.075f)
                val knee = Offset(w * 0.76f, if (isFloor) floorY - h * 0.19f else benchY + h * 0.01f)
                val foot = Offset(w * 0.80f, floorY - rDistal * 0.45f)

                val pressExtension = 1f - depth
                val hand = Offset(shoulder.x + w * 0.05f, shoulder.y - h * 0.13f - pressExtension * h * 0.26f)
                val elbow = Offset(shoulder.x - depth * w * 0.03f, (shoulder.y + hand.y) * 0.56f + depth * h * 0.08f)

                drawShoeFoot(foot, facingDir = 1f, scale = 0.90f)
                drawMuscleLimb(foot, knee, rDistal * 0.9f, rCalf)
                drawMuscleLimb(knee, hip, rCalf * 1.05f, rThigh * 1.08f)
                // From hip->shoulder (-dx, ~0): (-dy, dx) points (-y) = UP toward ceiling -> chestNormalSign = +1f
                drawSculptedSideTorso(
                    hip = hip,
                    shoulder = shoulder,
                    chestThickness = rTorso * 1.24f,
                    backThickness = rTorso * 0.86f,
                    chestNormalSign = 1f,
                    activated = true
                )
                drawTargetMusclePatch(Offset(shoulder.x + w * 0.06f, shoulder.y - h * 0.048f), rTorso * 0.90f, rTorso * 0.56f)
                drawMuscleLimb(shoulder, elbow, rArm * 1.08f, rArm * 0.88f, activated = spec.primaryMuscleZone == MuscleGroup.TRICEPS)
                drawMuscleLimb(elbow, hand, rForearm, rDistal)
                drawGripHand(hand)
                drawNeckAndHead(shoulder, head, 0.068f)
                if (usesDumbbells) drawDumbbell(hand) else drawBarbellPlate(hand, 0.082f)
                val arrowX = shoulder.x + w * 0.21f
                if (kin.isConcentric) drawMotionArrow(Offset(arrowX, shoulder.y - h * 0.16f), Offset(arrowX, shoulder.y - h * 0.39f))
                else drawMotionArrow(Offset(arrowX, shoulder.y - h * 0.39f), Offset(arrowX, shoulder.y - h * 0.16f))
            }
        }

        MovementArchetype.INCLINE_PRESS -> {
            val seatX = w * 0.52f
            val seatY = floorY - h * 0.20f
            val backTopX = w * 0.23f
            val backTopY = floorY - h * 0.49f
            drawInclineBench(seatX, seatY, backTopX, backTopY)
            val hip = Offset(seatX + w * 0.02f, seatY - h * 0.065f)
            val shoulder = Offset(backTopX + w * 0.11f, backTopY + h * 0.06f)
            val head = Offset(backTopX + w * 0.02f, backTopY - h * 0.06f)
            val knee = Offset(seatX + w * 0.18f, seatY + h * 0.01f)
            val foot = Offset(seatX + w * 0.22f, floorY - rDistal * 0.45f)

            val ext = 1f - depth
            val hand = Offset(shoulder.x + w * 0.09f - ext * w * 0.02f, shoulder.y - h * 0.09f - ext * h * 0.26f)
            val elbow = Offset(shoulder.x - depth * w * 0.03f, (shoulder.y + hand.y) * 0.56f + depth * h * 0.07f)

            drawShoeFoot(foot, facingDir = 1f, scale = 0.88f)
            drawMuscleLimb(foot, knee, rDistal * 0.9f, rCalf)
            drawMuscleLimb(knee, hip, rCalf * 1.05f, rThigh * 1.08f)
            // hip->shoulder is (-dx, -dy); (-dy, dx) = (+x, -y) which is UP-RIGHT (anterior chest)!
            drawSculptedSideTorso(
                hip = hip,
                shoulder = shoulder,
                chestThickness = rTorso * 1.24f,
                backThickness = rTorso * 0.88f,
                chestNormalSign = 1f,
                activated = true
            )
            drawTargetMusclePatch(Offset(shoulder.x + w * 0.06f, shoulder.y + h * 0.015f), rTorso * 0.88f, rTorso * 0.58f)
            drawMuscleLimb(shoulder, elbow, rArm * 1.06f, rArm * 0.86f, activated = true)
            drawMuscleLimb(elbow, hand, rForearm, rDistal)
            drawGripHand(hand)
            drawNeckAndHead(shoulder, head, 0.066f)
            if (usesDumbbells) drawDumbbell(hand) else drawBarbellPlate(hand, 0.078f)
            val arrowX = shoulder.x + w * 0.24f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, shoulder.y - h * 0.09f), Offset(arrowX, shoulder.y - h * 0.33f))
            else drawMotionArrow(Offset(arrowX, shoulder.y - h * 0.33f), Offset(arrowX, shoulder.y - h * 0.09f))
        }

        MovementArchetype.VERTICAL_PRESS -> {
            val isSeated = spec.equipmentType == ExerciseEquipmentType.INCLINE_BENCH
            val hipY = if (isSeated) floorY - h * 0.28f else floorY - h * 0.37f
            if (isSeated) drawFlatBench(w * 0.34f, w * 0.66f, floorY - h * 0.21f)
            val hip = Offset(w * 0.50f, hipY)
            val shY = hipY - h * 0.25f
            val ext = 1f - depth
            val pressY = shY - h * 0.05f - ext * h * 0.22f
            val lSh = Offset(w * 0.39f, shY + h * 0.015f)
            val rSh = Offset(w * 0.61f, shY + h * 0.015f)
            val lHand = Offset(w * 0.31f + ext * w * 0.04f, pressY)
            val rHand = Offset(w * 0.69f - ext * w * 0.04f, pressY)
            val lElb = Offset(w * 0.29f + ext * w * 0.05f, (shY + pressY) * 0.56f + depth * h * 0.08f)
            val rElb = Offset(w * 0.71f - ext * w * 0.05f, (shY + pressY) * 0.56f + depth * h * 0.08f)

            if (usesDumbbells) {
                drawDumbbell(lHand); drawDumbbell(rHand)
            } else {
                drawLine(AnatomicalEquipmentHighlight, Offset(lHand.x - unit * 0.09f, pressY), Offset(rHand.x + unit * 0.09f, pressY), eqStroke, StrokeCap.Round)
                drawBarbellPlate(Offset(lHand.x - unit * 0.08f, pressY), 0.054f)
                drawBarbellPlate(Offset(rHand.x + unit * 0.08f, pressY), 0.054f)
            }

            val lKnee = Offset(w * 0.435f, (hipY + floorY) * 0.50f)
            val rKnee = Offset(w * 0.565f, (hipY + floorY) * 0.50f)
            val lFoot = Offset(w * 0.425f, floorY - rDistal * 0.4f)
            val rFoot = Offset(w * 0.575f, floorY - rDistal * 0.4f)
            drawShoeFoot(lFoot, facingDir = -1f, scale = 0.82f)
            drawShoeFoot(rFoot, facingDir = 1f, scale = 0.82f)
            drawMuscleLimb(Offset(w * 0.445f, hipY), lKnee, rThigh, rCalf)
            drawMuscleLimb(lKnee, lFoot, rCalf, rDistal)
            drawMuscleLimb(Offset(w * 0.555f, hipY), rKnee, rThigh, rCalf)
            drawMuscleLimb(rKnee, rFoot, rCalf, rDistal)

            drawSculptedFrontTorso(hip, shY)
            drawMuscleLimb(lSh, lElb, rArm * 1.05f, rArm * 0.86f, activated = true)
            drawMuscleLimb(lElb, lHand, rForearm, rDistal)
            drawMuscleLimb(rSh, rElb, rArm * 1.05f, rArm * 0.86f, activated = true)
            drawMuscleLimb(rElb, rHand, rForearm, rDistal)
            drawGripHand(lHand)
            drawGripHand(rHand)
            // Deltoid caps pulsing crimson
            drawTargetMusclePatch(lSh, rArm * 1.16f, rArm * 0.96f)
            drawTargetMusclePatch(rSh, rArm * 1.16f, rArm * 0.96f)
            drawNeckAndHead(Offset(w * 0.50f, shY - h * 0.01f), Offset(w * 0.50f, shY - h * 0.115f), 0.068f)
            val arrowX = w * 0.84f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, shY), Offset(arrowX, shY - h * 0.25f))
            else drawMotionArrow(Offset(arrowX, shY - h * 0.25f), Offset(arrowX, shY))
        }

        MovementArchetype.SQUAT -> {
            val drop = depth * h * 0.24f
            val foot = Offset(w * 0.48f, floorY - rDistal * 0.45f)
            val knee = Offset(w * 0.62f + depth * w * 0.06f, floorY - h * 0.22f + drop * 0.26f)
            val hip = Offset(w * 0.40f - depth * w * 0.11f, floorY - h * 0.43f + drop)
            val shoulder = Offset(hip.x + w * 0.06f + depth * w * 0.08f, hip.y - h * 0.25f + drop * 0.10f)
            val elbow = Offset(shoulder.x + w * 0.02f, shoulder.y + h * 0.10f)
            val hand = Offset(shoulder.x + w * 0.09f, shoulder.y + h * 0.04f)
            val head = Offset(shoulder.x + w * 0.03f, shoulder.y - h * 0.11f)

            drawShoeFoot(foot, facingDir = 1f, scale = 0.95f)
            drawMuscleLimb(foot, knee, rDistal * 0.92f, rCalf * 1.06f, activated = spec.primaryMuscleZone == MuscleGroup.CALVES)
            drawMuscleLimb(knee, hip, rThigh * 0.92f, rThigh * 1.24f, bellyBulge = rThigh * 0.30f, activated = true)
            // hip->shoulder goes (+dx, -dy); (-dy, dx) = (+x, +y) = anterior chest!
            drawSculptedSideTorso(
                hip = hip,
                shoulder = shoulder,
                chestThickness = rTorso * 1.22f,
                backThickness = rTorso * 1.02f,
                gluteBack = rThigh * 1.22f,
                chestNormalSign = 1f
            )
            drawTargetMusclePatch(Offset(hip.x - w * 0.025f, hip.y + h * 0.015f), rThigh * 1.02f, rThigh * 0.84f)
            drawMuscleLimb(shoulder, elbow, rArm * 0.95f, rArm * 0.82f)
            drawMuscleLimb(elbow, hand, rForearm, rDistal)
            drawGripHand(hand)
            drawNeckAndHead(shoulder, head, 0.068f)
            if (spec.equipmentType == ExerciseEquipmentType.BARBELL || spec.equipmentType == ExerciseEquipmentType.KETTLEBELL) {
                drawBarbellPlate(Offset(shoulder.x - w * 0.025f, shoulder.y - h * 0.02f), 0.074f)
            }
            val arrowX = w * 0.84f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, floorY - h * 0.24f), Offset(arrowX, floorY - h * 0.52f))
            else drawMotionArrow(Offset(arrowX, floorY - h * 0.52f), Offset(arrowX, floorY - h * 0.24f))
        }

        MovementArchetype.HINGE -> {
            if (spec.limbTrajectory == LimbTrajectory.HIP_THRUST) {
                val benchY = floorY - h * 0.26f
                drawFlatBench(w * 0.13f, w * 0.36f, benchY)
                val shoulder = Offset(w * 0.34f, benchY - h * 0.045f)
                val foot = Offset(w * 0.78f, floorY - rDistal * 0.45f)
                val knee = Offset(w * 0.73f, floorY - h * 0.25f)
                val hip = Offset(w * 0.53f, floorY - h * 0.29f + depth * h * 0.17f)
                val head = Offset(shoulder.x - w * 0.10f, shoulder.y - h * 0.06f)

                drawShoeFoot(foot, facingDir = 1f, scale = 0.90f)
                drawMuscleLimb(foot, knee, rDistal * 0.9f, rCalf * 1.04f)
                drawMuscleLimb(knee, hip, rThigh * 0.92f, rThigh * 1.22f, activated = true)
                drawSculptedSideTorso(
                    hip = hip,
                    shoulder = shoulder,
                    chestThickness = rTorso * 1.15f,
                    backThickness = rTorso * 0.95f,
                    gluteBack = rThigh * 1.24f,
                    chestNormalSign = 1f
                )
                drawTargetMusclePatch(hip, rThigh * 1.12f, rThigh * 0.90f)
                drawBarbellPlate(Offset(hip.x, hip.y - h * 0.045f), 0.072f)
                drawNeckAndHead(shoulder, head, 0.066f)
                val arrowX = w * 0.53f
                if (kin.isConcentric) drawMotionArrow(Offset(arrowX, hip.y - h * 0.14f), Offset(arrowX, hip.y - h * 0.32f))
                else drawMotionArrow(Offset(arrowX, hip.y - h * 0.32f), Offset(arrowX, hip.y - h * 0.14f))
            } else {
                // Barbell Deadlift / RDL Hinge
                val foot = Offset(w * 0.45f, floorY - rDistal * 0.45f)
                val knee = Offset(w * 0.52f + depth * w * 0.02f, floorY - h * 0.22f + depth * h * 0.03f)
                val hip = Offset(w * 0.43f - depth * w * 0.14f, floorY - h * 0.45f + depth * h * 0.09f)
                val shoulder = Offset(hip.x + w * 0.05f + depth * w * 0.24f, hip.y - h * 0.24f + depth * h * 0.17f)
                val hand = Offset(shoulder.x + w * 0.01f, shoulder.y + h * 0.27f)
                val head = Offset(shoulder.x + w * 0.04f + w * 0.06f * depth, shoulder.y - h * 0.105f + depth * h * 0.035f)

                drawShoeFoot(foot, facingDir = 1f, scale = 0.95f)
                drawMuscleLimb(foot, knee, rDistal * 0.9f, rCalf * 1.04f)
                drawMuscleLimb(knee, hip, rThigh * 0.94f, rThigh * 1.22f, bellyBulge = rThigh * 0.26f, activated = true, muscleGlowSide = -1f)
                drawSculptedSideTorso(
                    hip = hip,
                    shoulder = shoulder,
                    chestThickness = rTorso * 1.18f,
                    backThickness = rTorso * 1.12f,
                    gluteBack = rThigh * 1.24f,
                    chestNormalSign = 1f,
                    activated = true
                )
                drawTargetMusclePatch(Offset((hip.x + shoulder.x) * 0.45f - w * 0.02f, (hip.y + shoulder.y) * 0.48f), rTorso * 0.85f, rTorso * 0.65f)
                drawTargetMusclePatch(hip, rThigh * 1.04f, rThigh * 0.84f)
                drawMuscleLimb(shoulder, hand, rArm * 0.96f, rDistal)
                drawGripHand(hand)
                drawBarbellPlate(hand, 0.086f)
                drawNeckAndHead(shoulder, head, 0.066f)
                val arrowX = w * 0.85f
                if (kin.isConcentric) drawMotionArrow(Offset(arrowX, floorY - h * 0.22f), Offset(arrowX, floorY - h * 0.50f))
                else drawMotionArrow(Offset(arrowX, floorY - h * 0.50f), Offset(arrowX, floorY - h * 0.22f))
            }
        }

        MovementArchetype.VERTICAL_PULL -> {
            val pull = 1f - depth
            val barY = h * 0.13f
            drawLine(AnatomicalEquipmentSteel, Offset(w * 0.13f, barY), Offset(w * 0.87f, barY), eqStroke * 1.7f, StrokeCap.Round)
            val lHand = Offset(w * 0.29f, barY)
            val rHand = Offset(w * 0.71f, barY)
            val shY = h * 0.44f - pull * h * 0.21f
            val lSh = Offset(w * 0.39f, shY + h * 0.015f)
            val rSh = Offset(w * 0.61f, shY + h * 0.015f)
            val lElb = Offset(w * 0.27f - pull * w * 0.04f, (barY + shY) * 0.56f + pull * h * 0.06f)
            val rElb = Offset(w * 0.73f + pull * w * 0.04f, (barY + shY) * 0.56f + pull * h * 0.06f)
            val hip = Offset(w * 0.50f, shY + h * 0.25f)
            val lKnee = Offset(w * 0.46f, (hip.y + h * 0.14f).coerceAtMost(floorY - h * 0.08f))
            val rKnee = Offset(w * 0.54f, (hip.y + h * 0.14f).coerceAtMost(floorY - h * 0.08f))
            val lFoot = Offset(w * 0.46f, (hip.y + h * 0.25f).coerceAtMost(floorY - rDistal))
            val rFoot = Offset(w * 0.54f, (hip.y + h * 0.25f).coerceAtMost(floorY - rDistal))

            drawMuscleLimb(Offset(w * 0.45f, hip.y), lKnee, rThigh * 0.96f, rCalf)
            drawMuscleLimb(lKnee, lFoot, rCalf, rDistal)
            drawMuscleLimb(Offset(w * 0.55f, hip.y), rKnee, rThigh * 0.96f, rCalf)
            drawMuscleLimb(rKnee, rFoot, rCalf, rDistal)
            drawShoeFoot(lFoot, facingDir = -0.6f, scale = 0.75f)
            drawShoeFoot(rFoot, facingDir = 0.6f, scale = 0.75f)

            drawSculptedFrontTorso(hip, shY, chestHalfW = rTorso * 1.72f, activated = true)
            // Sculpted Lat Wings flaring in crimson
            drawTargetMusclePatch(Offset(w * 0.415f, shY + h * 0.105f), rTorso * 0.66f, rTorso * 1.05f)
            drawTargetMusclePatch(Offset(w * 0.585f, shY + h * 0.105f), rTorso * 0.66f, rTorso * 1.05f)
            drawMuscleLimb(lHand, lElb, rDistal, rForearm)
            drawMuscleLimb(lElb, lSh, rArm * 0.92f, rArm * 1.06f, activated = spec.primaryMuscleZone == MuscleGroup.BICEPS)
            drawMuscleLimb(rHand, rElb, rDistal, rForearm)
            drawMuscleLimb(rElb, rSh, rArm * 0.92f, rArm * 1.06f, activated = spec.primaryMuscleZone == MuscleGroup.BICEPS)
            drawGripHand(lHand)
            drawGripHand(rHand)
            drawNeckAndHead(Offset(w * 0.50f, shY - h * 0.01f), Offset(w * 0.50f, shY - h * 0.105f), 0.066f)
            val arrowX = w * 0.87f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, h * 0.56f), Offset(arrowX, h * 0.28f))
            else drawMotionArrow(Offset(arrowX, h * 0.28f), Offset(arrowX, h * 0.56f))
        }

        MovementArchetype.HORIZONTAL_ROW -> {
            val pull = 1f - depth
            val foot = Offset(w * 0.35f, floorY - rDistal * 0.45f)
            val knee = Offset(w * 0.42f, floorY - h * 0.22f)
            val hip = Offset(w * 0.32f, floorY - h * 0.43f)
            val shoulder = Offset(w * 0.62f, hip.y - h * 0.12f)
            val hand = Offset(shoulder.x - pull * w * 0.11f, shoulder.y + h * 0.29f - pull * h * 0.18f)
            val elbow = Offset(shoulder.x - w * 0.06f - pull * w * 0.12f, shoulder.y + h * 0.11f - pull * h * 0.14f)
            val head = Offset(shoulder.x + w * 0.11f, shoulder.y - h * 0.045f)

            drawShoeFoot(foot, facingDir = 1f, scale = 0.92f)
            drawMuscleLimb(foot, knee, rDistal * 0.9f, rCalf * 1.05f)
            drawMuscleLimb(knee, hip, rThigh * 0.92f, rThigh * 1.12f)
            // hip->shoulder (+dx, -dy); (-dy, dx) = (+x, +y) = downward anterior chest
            drawSculptedSideTorso(
                hip = hip,
                shoulder = shoulder,
                chestThickness = rTorso * 1.15f,
                backThickness = rTorso * 1.16f,
                gluteBack = rThigh * 1.15f,
                chestNormalSign = 1f,
                activated = true
            )
            // Upper back & lat contraction patch
            drawTargetMusclePatch(Offset(shoulder.x - w * 0.09f, shoulder.y - h * 0.01f), rTorso * 0.95f, rTorso * 0.68f)
            drawMuscleLimb(shoulder, elbow, rArm * 1.06f, rArm * 0.88f, activated = true)
            drawMuscleLimb(elbow, hand, rForearm, rDistal)
            drawGripHand(hand)
            if (usesDumbbells) drawDumbbell(hand) else drawBarbellPlate(hand, 0.076f)
            drawNeckAndHead(shoulder, head, 0.066f)
            val arrowX = w * 0.84f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, floorY - h * 0.18f), Offset(arrowX, floorY - h * 0.44f))
            else drawMotionArrow(Offset(arrowX, floorY - h * 0.44f), Offset(arrowX, floorY - h * 0.18f))
        }

        MovementArchetype.ARM_CURL -> {
            val curl = 1f - depth
            val foot = Offset(w * 0.46f, floorY - rDistal * 0.45f)
            val knee = Offset(w * 0.475f, floorY - h * 0.20f)
            val hip = Offset(w * 0.46f, floorY - h * 0.39f)
            val shoulder = Offset(w * 0.46f, hip.y - h * 0.26f)
            val elbow = Offset(w * 0.49f, shoulder.y + h * 0.175f)
            val forearmLen = h * 0.195f
            val angle = (1.35f - curl * 2.15f)
            val hand = Offset(elbow.x + cos(angle) * forearmLen, elbow.y + sin(angle) * forearmLen)
            val head = Offset(shoulder.x + w * 0.015f, shoulder.y - h * 0.115f)

            drawShoeFoot(foot, facingDir = 1f, scale = 0.92f)
            drawMuscleLimb(foot, knee, rDistal * 0.9f, rCalf * 1.05f)
            drawMuscleLimb(knee, hip, rThigh * 0.92f, rThigh * 1.12f)
            drawSculptedSideTorso(
                hip = hip,
                shoulder = shoulder,
                chestThickness = rTorso * 1.24f,
                backThickness = rTorso * 1.02f,
                gluteBack = rThigh * 1.16f,
                chestNormalSign = 1f
            )
            drawMuscleLimb(shoulder, elbow, rArm * 1.14f, rArm * 0.94f, bellyBulge = rArm * 0.40f, activated = true)
            drawTargetMusclePatch(Offset(shoulder.x + w * 0.032f, (shoulder.y + elbow.y) * 0.50f), rArm * 0.94f, rArm * 1.22f)
            drawMuscleLimb(elbow, hand, rForearm * 1.04f, rDistal)
            drawGripHand(hand)
            if (usesDumbbells) drawDumbbell(hand) else drawBarbellPlate(hand, 0.062f)
            drawNeckAndHead(shoulder, head, 0.068f)
            val arrowX = w * 0.80f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, elbow.y + h * 0.09f), Offset(arrowX, shoulder.y + h * 0.02f))
            else drawMotionArrow(Offset(arrowX, shoulder.y + h * 0.02f), Offset(arrowX, elbow.y + h * 0.09f))
        }

        MovementArchetype.TRICEP_EXTENSION -> {
            val ext = 1f - depth
            val pulley = Offset(w * 0.20f, h * 0.15f)
            drawCableRig(pulley.x, pulley.y)
            val foot = Offset(w * 0.60f, floorY - rDistal * 0.45f)
            val knee = Offset(w * 0.585f, floorY - h * 0.20f)
            val hip = Offset(w * 0.60f, floorY - h * 0.39f)
            val shoulder = Offset(w * 0.57f, hip.y - h * 0.26f)
            val elbow = Offset(w * 0.54f, shoulder.y + h * 0.17f)
            val forearmLen = h * 0.195f
            val angle = -0.85f + ext * 1.95f
            val hand = Offset(elbow.x - cos(angle) * forearmLen, elbow.y + sin(angle) * forearmLen)
            val head = Offset(shoulder.x - w * 0.015f, shoulder.y - h * 0.115f)

            drawLine(AnatomicalEquipmentHighlight, pulley, hand, eqStroke * 0.80f)
            drawShoeFoot(foot, facingDir = -1f, scale = 0.92f)
            drawMuscleLimb(foot, knee, rDistal * 0.9f, rCalf * 1.05f)
            drawMuscleLimb(knee, hip, rThigh * 0.92f, rThigh * 1.12f)
            // Facing left: hip->shoulder (-dx, -dy); anterior chest is LEFT (-x) -> chestNormalSign = -1f
            drawSculptedSideTorso(
                hip = hip,
                shoulder = shoulder,
                chestThickness = rTorso * 1.22f,
                backThickness = rTorso * 1.02f,
                gluteBack = rThigh * 1.16f,
                chestNormalSign = -1f
            )
            drawMuscleLimb(shoulder, elbow, rArm * 1.12f, rArm * 0.92f, bellyBulge = rArm * 0.34f, activated = true, muscleGlowSide = -1f)
            drawTargetMusclePatch(Offset(shoulder.x + w * 0.022f, (shoulder.y + elbow.y) * 0.50f), rArm * 0.88f, rArm * 1.24f)
            drawMuscleLimb(elbow, hand, rForearm * 1.02f, rDistal)
            drawGripHand(hand)
            drawNeckAndHead(shoulder, head, 0.068f)
            val arrowX = w * 0.33f
            if (kin.isConcentric) drawMotionArrow(Offset(arrowX, elbow.y - h * 0.06f), Offset(arrowX, elbow.y + h * 0.17f))
            else drawMotionArrow(Offset(arrowX, elbow.y + h * 0.17f), Offset(arrowX, elbow.y - h * 0.06f))
        }

        MovementArchetype.LATERAL_RAISE -> {
            val lift = 1f - depth
            val hip = Offset(w * 0.50f, floorY - h * 0.37f)
            val shY = hip.y - h * 0.26f
            val lSh = Offset(w * 0.39f, shY + h * 0.015f)
            val rSh = Offset(w * 0.61f, shY + h * 0.015f)
            val armLen = h * 0.28f
            val angle = 0.18f + lift * 1.32f
            val lHand = Offset(lSh.x - sin(angle) * armLen, lSh.y + cos(angle) * armLen)
            val rHand = Offset(rSh.x + sin(angle) * armLen, rSh.y + cos(angle) * armLen)
            val lElb = Offset((lSh.x + lHand.x) * 0.5f, (lSh.y + lHand.y) * 0.5f + h * 0.015f)
            val rElb = Offset((rSh.x + rHand.x) * 0.5f, (rSh.y + rHand.y) * 0.5f + h * 0.015f)

            val lKnee = Offset(w * 0.44f, floorY - h * 0.18f)
            val rKnee = Offset(w * 0.56f, floorY - h * 0.18f)
            val lFoot = Offset(w * 0.43f, floorY - rDistal * 0.45f)
            val rFoot = Offset(w * 0.57f, floorY - rDistal * 0.45f)
            drawShoeFoot(lFoot, facingDir = -1f, scale = 0.84f)
            drawShoeFoot(rFoot, facingDir = 1f, scale = 0.84f)
            drawMuscleLimb(Offset(w * 0.445f, hip.y), lKnee, rThigh, rCalf)
            drawMuscleLimb(lKnee, lFoot, rCalf, rDistal)
            drawMuscleLimb(Offset(w * 0.555f, hip.y), rKnee, rThigh, rCalf)
            drawMuscleLimb(rKnee, rFoot, rCalf, rDistal)

            drawSculptedFrontTorso(hip, shY)
            drawMuscleLimb(lSh, lElb, rArm * 1.04f, rArm * 0.86f, activated = true)
            drawMuscleLimb(lElb, lHand, rForearm, rDistal)
            drawMuscleLimb(rSh, rElb, rArm * 1.04f, rArm * 0.86f, activated = true)
            drawMuscleLimb(rElb, rHand, rForearm, rDistal)
            drawTargetMusclePatch(lSh, rArm * 1.20f, rArm * 1.02f)
            drawTargetMusclePatch(rSh, rArm * 1.20f, rArm * 1.02f)
            drawGripHand(lHand); drawGripHand(rHand)
            drawDumbbell(lHand); drawDumbbell(rHand)
            drawNeckAndHead(Offset(w * 0.50f, shY - h * 0.01f), Offset(w * 0.50f, shY - h * 0.115f), 0.068f)
            if (kin.isConcentric) {
                drawMotionArrow(Offset(w * 0.16f, shY + h * 0.17f), Offset(w * 0.16f, shY - h * 0.02f))
                drawMotionArrow(Offset(w * 0.84f, shY + h * 0.17f), Offset(w * 0.84f, shY - h * 0.02f))
            } else {
                drawMotionArrow(Offset(w * 0.16f, shY - h * 0.02f), Offset(w * 0.16f, shY + h * 0.17f))
                drawMotionArrow(Offset(w * 0.84f, shY - h * 0.02f), Offset(w * 0.84f, shY + h * 0.17f))
            }
        }

        MovementArchetype.CORE_FLEXION -> {
            if (spec.isIsometric) {
                val foot = Offset(w * 0.17f, floorY - rDistal * 0.5f)
                val elbow = Offset(w * 0.72f, floorY - rDistal * 0.7f)
                val hand = Offset(w * 0.81f, floorY - rDistal * 0.65f)
                val breathe = sin(rawPhase * 2f * PI.toFloat()) * h * 0.012f
                val shoulder = Offset(w * 0.70f, floorY - h * 0.24f + breathe)
                val hip = Offset(w * 0.44f, floorY - h * 0.20f + breathe)
                val knee = Offset((foot.x + hip.x) * 0.52f, (foot.y + hip.y) * 0.50f)
                val head = Offset(shoulder.x + w * 0.11f, shoulder.y - h * 0.03f)

                drawShoeFoot(foot, facingDir = -0.3f, scale = 0.85f)
                drawMuscleLimb(foot, knee, rDistal * 0.9f, rCalf * 0.95f)
                drawMuscleLimb(knee, hip, rCalf, rThigh)
                drawSculptedSideTorso(
                    hip = hip,
                    shoulder = shoulder,
                    chestThickness = rTorso * 1.12f,
                    backThickness = rTorso * 0.92f,
                    chestNormalSign = 1f,
                    activated = true
                )
                drawTargetMusclePatch(Offset((hip.x + shoulder.x) * 0.50f, (hip.y + shoulder.y) * 0.55f), rTorso * 1.24f, rTorso * 0.62f)
                drawMuscleLimb(shoulder, elbow, rArm * 1.02f, rArm * 0.84f)
                drawMuscleLimb(elbow, hand, rForearm, rDistal)
                drawGripHand(hand)
                drawNeckAndHead(shoulder, head, 0.066f)
            } else {
                // Hanging Leg Raise / Cable Crunch flexion
                val flex = 1f - depth
                val barY = h * 0.13f
                drawLine(AnatomicalEquipmentSteel, Offset(w * 0.26f, barY), Offset(w * 0.74f, barY), eqStroke * 1.65f, StrokeCap.Round)
                val hand = Offset(w * 0.45f, barY)
                val shoulder = Offset(w * 0.45f, barY + h * 0.20f)
                val hip = Offset(w * 0.45f, shoulder.y + h * 0.23f)
                val thighLen = h * 0.17f
                val shinLen = h * 0.15f
                val legAngle = 0.08f + flex * 1.48f
                val knee = Offset(hip.x + sin(legAngle) * thighLen, hip.y + cos(legAngle) * thighLen)
                val shinAngle = (legAngle - flex * 0.18f).coerceAtLeast(0.06f)
                val foot = Offset(knee.x + sin(shinAngle) * shinLen, knee.y + cos(shinAngle) * shinLen)
                val head = Offset(shoulder.x + w * 0.02f, shoulder.y - h * 0.095f)

                drawMuscleLimb(hand, shoulder, rDistal, rArm * 1.02f)
                drawGripHand(hand)
                drawSculptedSideTorso(
                    hip = hip,
                    shoulder = shoulder,
                    chestThickness = rTorso * 1.18f,
                    backThickness = rTorso * 0.98f,
                    chestNormalSign = 1f,
                    activated = true
                )
                drawTargetMusclePatch(Offset(hip.x + w * 0.032f, (shoulder.y + hip.y) * 0.54f), rTorso * 0.78f, rTorso * 1.15f)
                drawMuscleLimb(hip, knee, rThigh * 1.10f, rThigh * 0.90f)
                drawMuscleLimb(knee, foot, rCalf, rDistal)
                drawShoeFoot(foot, facingDir = 1f, scale = 0.80f)
                drawNeckAndHead(shoulder, head, 0.064f)
                val arrowX = w * 0.80f
                if (kin.isConcentric) drawMotionArrow(Offset(arrowX, hip.y + h * 0.17f), Offset(arrowX, hip.y - h * 0.06f))
                else drawMotionArrow(Offset(arrowX, hip.y - h * 0.06f), Offset(arrowX, hip.y + h * 0.17f))
            }
        }

        MovementArchetype.CARDIO_STRIDE -> {
            val stride = sin(rawPhase * 2f * PI.toFloat())
            val bounce = kotlin.math.abs(cos(rawPhase * 2f * PI.toFloat())) * h * 0.035f
            val hip = Offset(w * 0.47f, floorY - h * 0.40f - bounce)
            val shoulder = Offset(w * 0.54f, hip.y - h * 0.24f)
            val fKnee = Offset(hip.x + stride * w * 0.17f, hip.y + h * 0.18f - (stride.coerceAtLeast(0f)) * h * 0.06f)
            val fFoot = Offset(fKnee.x - (1f - stride) * w * 0.09f, (fKnee.y + h * 0.19f).coerceAtMost(floorY - rDistal * 0.4f))
            val bKnee = Offset(hip.x - stride * w * 0.17f, hip.y + h * 0.18f - ((-stride).coerceAtLeast(0f)) * h * 0.06f)
            val bFoot = Offset(bKnee.x - (1f + stride) * w * 0.09f, (bKnee.y + h * 0.19f).coerceAtMost(floorY - rDistal * 0.4f))
            val fElb = Offset(shoulder.x - stride * w * 0.11f, shoulder.y + h * 0.11f)
            val fHand = Offset(fElb.x + w * 0.08f, fElb.y - h * 0.03f + stride * h * 0.04f)
            val bElb = Offset(shoulder.x + stride * w * 0.11f, shoulder.y + h * 0.11f)
            val bHand = Offset(bElb.x + w * 0.08f, bElb.y - h * 0.03f - stride * h * 0.04f)
            val head = Offset(shoulder.x + w * 0.035f, shoulder.y - h * 0.105f)

            drawMuscleLimb(hip, bKnee, rThigh * 1.08f, rThigh * 0.86f, activated = true)
            drawMuscleLimb(bKnee, bFoot, rCalf, rDistal, activated = true)
            drawShoeFoot(bFoot, facingDir = 1f, scale = 0.84f)
            drawMuscleLimb(shoulder, bElb, rArm * 0.96f, rArm * 0.82f)
            drawMuscleLimb(bElb, bHand, rForearm, rDistal)
            drawSculptedSideTorso(
                hip = hip,
                shoulder = shoulder,
                chestThickness = rTorso * 1.18f,
                backThickness = rTorso * 1.00f,
                gluteBack = rThigh * 1.14f,
                chestNormalSign = 1f
            )
            drawMuscleLimb(hip, fKnee, rThigh * 1.10f, rThigh * 0.88f, activated = true)
            drawMuscleLimb(fKnee, fFoot, rCalf, rDistal, activated = true)
            drawShoeFoot(fFoot, facingDir = 1f, scale = 0.88f)
            drawMuscleLimb(shoulder, fElb, rArm * 0.98f, rArm * 0.84f)
            drawMuscleLimb(fElb, fHand, rForearm, rDistal)
            drawGripHand(fHand, 0.9f)
            drawNeckAndHead(shoulder, head, 0.066f)
            drawMotionArrow(Offset(w * 0.72f, h * 0.25f), Offset(w * 0.89f, h * 0.25f))
        }

        MovementArchetype.CUSTOM_MUSCLE_PULSE -> {
            // Clean sculpted athletic silhouette with pulsing target muscle for user-created exercises
            val cx = w * 0.50f
            val u = minOf(w / 100f, (floorY - h * 0.06f) / 148f)
            val topY = h * 0.07f
            fun pt(dx: Float, dy: Float) = Offset(cx + dx * u, topY + dy * u)

            // Concentric pulse ring around target muscle
            if (!compact) {
                val ringScale = 1f + 0.35f * sin(rawPhase * 2f * PI.toFloat()).coerceAtLeast(0f)
                drawCircle(
                    color = AnatomicalCrimson.copy(alpha = 0.28f * (1.35f - ringScale).coerceIn(0.05f, 0.35f)),
                    radius = 29f * u * ringScale,
                    center = pt(0f, 64f),
                    style = Stroke((unit * 0.007f).coerceAtLeast(1.6f))
                )
            }

            val hipCenter = pt(0f, 88f)
            val shY = pt(0f, 34f).y

            // Legs + shoes
            listOf(-1f, 1f).forEach { dir ->
                val hipSide = pt(dir * 10.5f, 88f)
                val knee = pt(dir * 12f, 118f)
                val ankle = pt(dir * 11f, 143f)
                drawShoeFoot(ankle, facingDir = dir, scale = 0.85f)
                drawMuscleLimb(hipSide, knee, 8.8f * u, 6.6f * u, bellyBulge = 2.0f * u)
                drawMuscleLimb(knee, ankle, 6.4f * u, 4.4f * u, bellyBulge = 1.6f * u)
            }

            // Sculpted V-taper front torso
            drawSculptedFrontTorso(
                hipCenter = hipCenter,
                shoulderY = shY,
                chestHalfW = 21.5f * u,
                waistHalfW = 13.5f * u,
                hipHalfW = 15.5f * u
            )

            // Sculpted arms + grip fists
            listOf(-1f, 1f).forEach { dir ->
                val sh = pt(dir * 21.5f, 37f)
                val elb = pt(dir * 28.5f, 64f)
                val wrist = pt(dir * 31.5f, 89f)
                drawMuscleLimb(sh, elb, 6.8f * u, 5.4f * u, bellyBulge = 1.6f * u)
                drawMuscleLimb(elb, wrist, 5.2f * u, 3.8f * u, bellyBulge = 1.0f * u)
                drawGripHand(wrist, 0.95f)
            }

            drawNeckAndHead(pt(0f, 33f), pt(0f, 15f), 0.072f)

            when (spec.primaryMuscleZone) {
                MuscleGroup.CHEST -> {
                    drawTargetMusclePatch(pt(-9.2f, 45f), 8.6f * u, 6.6f * u)
                    drawTargetMusclePatch(pt(9.2f, 45f), 8.6f * u, 6.6f * u)
                }
                MuscleGroup.SHOULDERS -> {
                    drawTargetMusclePatch(pt(-21.5f, 37f), 7.0f * u, 6.8f * u)
                    drawTargetMusclePatch(pt(21.5f, 37f), 7.0f * u, 6.8f * u)
                }
                MuscleGroup.BICEPS, MuscleGroup.TRICEPS -> {
                    drawTargetMusclePatch(pt(-25.5f, 52f), 5.8f * u, 9.5f * u)
                    drawTargetMusclePatch(pt(25.5f, 52f), 5.8f * u, 9.5f * u)
                }
                MuscleGroup.UPPER_BACK, MuscleGroup.LATS -> {
                    drawTargetMusclePatch(pt(-12.5f, 54f), 8.0f * u, 11.8f * u)
                    drawTargetMusclePatch(pt(12.5f, 54f), 8.0f * u, 11.8f * u)
                }
                MuscleGroup.CORE -> {
                    drawTargetMusclePatch(pt(0f, 65f), 9.0f * u, 13.8f * u)
                }
                MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS -> {
                    drawTargetMusclePatch(pt(-11.2f, 104f), 7.4f * u, 14.2f * u)
                    drawTargetMusclePatch(pt(11.2f, 104f), 7.4f * u, 14.2f * u)
                }
                MuscleGroup.GLUTES -> {
                    drawTargetMusclePatch(pt(-9.5f, 87f), 8.4f * u, 8.2f * u)
                    drawTargetMusclePatch(pt(9.5f, 87f), 8.4f * u, 8.2f * u)
                }
                MuscleGroup.CALVES -> {
                    drawTargetMusclePatch(pt(-11.4f, 130f), 5.5f * u, 9.6f * u)
                    drawTargetMusclePatch(pt(11.4f, 130f), 5.5f * u, 9.6f * u)
                }
            }
        }
    }
}
