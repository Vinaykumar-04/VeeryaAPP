package com.example.ui.train

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnatomicalMuscle
import com.example.data.TrainCatalog36
import com.example.ui.theme.VeeryaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class MovementKinematic {
    BARBELL_BENCH_PRESS,
    INCLINE_DB_PRESS,
    CABLE_FLY,
    CHEST_DIPS,
    PUSH_UP,
    PULL_UP,
    LAT_PULLDOWN,
    ROW,
    OVERHEAD_PRESS,
    LATERAL_RAISE,
    FACE_PULL,
    BICEP_CURL,
    TRICEP_PUSHDOWN,
    BARBELL_SQUAT,
    ROMANIAN_DEADLIFT,
    SPLIT_SQUAT,
    HIP_THRUST,
    LEG_CURL,
    CALF_RAISE,
    HANGING_LEG_RAISE,
    BURPEE,
    KETTLEBELL_SWING,
    CORE_PLANK_CRUNCH
}

fun resolveMovementKinematic(exerciseId: String, displayName: String): MovementKinematic {
    val name = displayName.lowercase()
    val id = exerciseId.lowercase()
    return when {
        name.contains("burpee") || id == "hiit_burpee" || name.contains("mountain climber") -> MovementKinematic.BURPEE
        name.contains("kettlebell") || name.contains("swing") || id == "hiit_kettlebell_swing" -> MovementKinematic.KETTLEBELL_SWING
        name.contains("incline") && (name.contains("press") || name.contains("dumbbell") || name.contains("smith")) -> MovementKinematic.INCLINE_DB_PRESS
        name.contains("bench") || name.contains("floor press") || id == "chest_barbell_bench" -> MovementKinematic.BARBELL_BENCH_PRESS
        name.contains("fly") || name.contains("pec deck") || id.contains("fly") -> MovementKinematic.CABLE_FLY
        name.contains("dip") || id == "chest_weighted_dips" -> MovementKinematic.CHEST_DIPS
        name.contains("push-up") || name.contains("pushup") || id == "chest_weighted_pushup" -> MovementKinematic.PUSH_UP
        name.contains("pull-up") || name.contains("pullup") || name.contains("chin-up") || id == "back_weighted_pullup" -> MovementKinematic.PULL_UP
        name.contains("pulldown") || name.contains("pullover") || id == "back_lat_pulldown" || id == "back_straight_arm_pulldown" -> MovementKinematic.LAT_PULLDOWN
        name.contains("row") || name.contains("shrug") || id == "back_barbell_row" || id == "back_seated_cable_row" || id == "back_db_shrug" -> MovementKinematic.ROW
        name.contains("overhead") || name.contains("shoulder press") || name.contains("arnold") || name.contains("seated dumbbell press") || id == "sh_overhead_press" || id == "sh_seated_db_press" -> MovementKinematic.OVERHEAD_PRESS
        name.contains("lateral") || name.contains("y-raise") || id.contains("lateral") -> MovementKinematic.LATERAL_RAISE
        name.contains("face pull") || name.contains("reverse pec") || name.contains("rear") || id == "sh_face_pull" || id == "sh_reverse_pec_deck" -> MovementKinematic.FACE_PULL
        name.contains("pushdown") || name.contains("tricep") || name.contains("skull") || id == "arms_tricep_pushdown" || id == "arms_overhead_tricep_ext" -> MovementKinematic.TRICEP_PUSHDOWN
        name.contains("curl") || name.contains("wrist") || id.contains("curl") -> MovementKinematic.BICEP_CURL
        name.contains("bulgarian") || name.contains("split squat") || name.contains("lunge") || name.contains("step-up") || id == "legs_bulgarian_split_squat" -> MovementKinematic.SPLIT_SQUAT
        name.contains("squat") || name.contains("leg press") || id == "legs_barbell_squat" -> MovementKinematic.BARBELL_SQUAT
        name.contains("deadlift") || name.contains("rdl") || id == "legs_romanian_deadlift" -> MovementKinematic.ROMANIAN_DEADLIFT
        name.contains("hip thrust") || name.contains("glute bridge") || id == "legs_hip_thrust" -> MovementKinematic.HIP_THRUST
        name.contains("leg curl") || name.contains("nordic") || id == "legs_seated_leg_curl" -> MovementKinematic.LEG_CURL
        name.contains("calf") || id == "legs_standing_calf_raise" -> MovementKinematic.CALF_RAISE
        name.contains("hanging") || name.contains("toes-to-bar") || id == "core_hanging_leg_raise" -> MovementKinematic.HANGING_LEG_RAISE
        else -> MovementKinematic.CORE_PLANK_CRUNCH
    }
}

/**
 * Procedural Jetpack Compose Canvas exercise animation player keyed by exact exercise variation.
 * Strictly colored using active VeeryaTheme.colors tokens with zero hardcoded hex colors.
 */
@Composable
fun ExerciseAnimationPlayer(
    exerciseId: String,
    displayName: String,
    primaryMuscle: AnatomicalMuscle,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val vc = VeeryaTheme.colors
    val kinematic = remember(exerciseId, displayName) {
        resolveMovementKinematic(exerciseId, displayName)
    }

    var isPlaying by remember { mutableStateOf(true) }
    var slowMotion by remember { mutableStateOf(false) }

    val durationMs = if (slowMotion) 3600 else 2100
    val infiniteTransition = rememberInfiniteTransition(label = "exercise_kinematic")
    val rawCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cycle"
    )

    val phase = if (isPlaying) rawCycle else 0.35f
    // Smooth cosine wave 0 -> 1 -> 0 representing eccentric -> peak contraction -> return
    val repProgress = ((1f - cos(phase * 2f * PI.toFloat())) / 2f).coerceIn(0f, 1f)
    val phaseLabel = when {
        !isPlaying -> "Paused"
        phase < 0.42f -> "Concentric"
        phase < 0.58f -> "Peak Squeeze"
        else -> "Controlled Eccentric"
    }

    val figureStroke = vc.foreground
    val subtleGuide = vc.muted.copy(alpha = 0.25f)
    val apparatusColor = vc.foreground.copy(alpha = 0.65f)
    val muscleGlow = vc.accent
    val muscleGlowSoft = vc.accentSoft

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(vc.cardCornerRadius),
            color = vc.surfaceElevated,
            border = BorderStroke(1.dp, vc.border),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (compact) 1.55f else 1.32f)
                .testTag("exercise_animation_canvas")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawGridBackdrop(subtleGuide)
                    drawMovementKinematic(
                        kinematic = kinematic,
                        t = repProgress,
                        phase = phase,
                        figureColor = figureStroke,
                        apparatusColor = apparatusColor,
                        accentColor = muscleGlow,
                        accentSoft = muscleGlowSoft
                    )
                }

                // Target muscle & movement phase badges (theme-bound)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = primaryMuscle.label,
                            color = vc.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vc.surfaceGlass,
                        border = BorderStroke(1.dp, vc.border)
                    ) {
                        Text(
                            text = phaseLabel,
                            color = vc.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Playback controls (48dp touch targets)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vc.surfaceGlass,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { slowMotion = !slowMotion }
                            .testTag("animation_speed_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Toggle animation speed",
                                tint = if (slowMotion) vc.accent else vc.foreground,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (slowMotion) "0.5x" else "1.0x",
                                color = if (slowMotion) vc.accent else vc.foreground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = vc.accent,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { isPlaying = !isPlaying }
                            .testTag("animation_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause exercise animation" else "Play exercise animation",
                                tint = vc.onAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseAnimationSheet(
    exerciseId: String,
    displayName: String,
    primaryMuscle: AnatomicalMuscle,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val catalog = remember(exerciseId, displayName) {
        TrainCatalog36.findByName(displayName) ?: TrainCatalog36.byId(exerciseId)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = vc.surfaceElevated,
        contentColor = vc.foreground,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(vc.border)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        color = vc.foreground,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Primary: ${primaryMuscle.label}" +
                            (catalog?.secondaryMuscles?.takeIf { it.isNotEmpty() }?.let { secs ->
                                " · Secondary: ${secs.joinToString(", ") { it.label }}"
                            }.orEmpty()),
                        color = vc.muted,
                        fontSize = 12.sp
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_animation_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close animation sheet",
                        tint = vc.foreground
                    )
                }
            }

            ExerciseAnimationPlayer(
                exerciseId = exerciseId,
                displayName = displayName,
                primaryMuscle = primaryMuscle
            )

            val cues = catalog?.formCues.orEmpty()
            if (cues.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = vc.surfaceField,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "EXECUTION CUES",
                            color = vc.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        cues.forEachIndexed { idx, cue ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "${idx + 1}.",
                                    color = vc.accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = cue,
                                    color = vc.foreground,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════ CANVAS PROCEDURAL KINEMATICS ═══════════════════════

private fun DrawScope.drawGridBackdrop(guideColor: Color) {
    val floorY = size.height * 0.84f
    drawLine(
        color = guideColor,
        start = Offset(size.width * 0.10f, floorY),
        end = Offset(size.width * 0.90f, floorY),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Subtle studio floor shadow gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(guideColor.copy(alpha = 0.08f), Color.Transparent),
            startY = floorY,
            endY = size.height
        ),
        topLeft = Offset(0f, floorY),
        size = Size(size.width, size.height - floorY)
    )
}

private fun DrawScope.drawJointSegment(
    a: Offset,
    b: Offset,
    color: Color,
    strokePx: Float
) {
    drawLine(color = color, start = a, end = b, strokeWidth = strokePx, cap = StrokeCap.Round)
    drawCircle(color = color, radius = strokePx * 0.42f, center = a)
    drawCircle(color = color, radius = strokePx * 0.42f, center = b)
}

private fun DrawScope.drawMuscleGlowNode(
    center: Offset,
    radius: Float,
    accent: Color,
    intensity: Float
) {
    val glowRadius = radius * (1.2f + intensity * 0.55f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = (0.45f + intensity * 0.40f).coerceIn(0f, 1f)),
                accent.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = center,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = center
    )
    drawCircle(
        color = accent,
        radius = radius * 0.42f,
        center = center
    )
}

private fun DrawScope.drawMovementKinematic(
    kinematic: MovementKinematic,
    t: Float,
    phase: Float,
    figureColor: Color,
    apparatusColor: Color,
    accentColor: Color,
    accentSoft: Color
) {
    val cx = size.width * 0.5f
    val floorY = size.height * 0.84f
    val unit = minOf(size.width, size.height)
    val limb = unit * 0.036f
    val torsoStroke = unit * 0.056f
    val headR = unit * 0.062f

    when (kinematic) {
        MovementKinematic.BARBELL_BENCH_PRESS -> {
            val benchY = floorY - unit * 0.22f
            // Bench deck & legs
            drawRoundRect(
                color = apparatusColor.copy(alpha = 0.35f),
                topLeft = Offset(cx - unit * 0.34f, benchY),
                size = Size(unit * 0.64f, unit * 0.055f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawLine(apparatusColor, Offset(cx - unit * 0.26f, benchY + unit * 0.05f), Offset(cx - unit * 0.26f, floorY), limb * 0.8f, StrokeCap.Round)
            drawLine(apparatusColor, Offset(cx + unit * 0.22f, benchY + unit * 0.05f), Offset(cx + unit * 0.22f, floorY), limb * 0.8f, StrokeCap.Round)

            // Supine body
            val head = Offset(cx - unit * 0.28f, benchY - headR * 0.85f)
            val shoulder = Offset(cx - unit * 0.12f, benchY - unit * 0.03f)
            val hip = Offset(cx + unit * 0.18f, benchY - unit * 0.02f)
            val knee = Offset(cx + unit * 0.30f, benchY + unit * 0.06f)
            val foot = Offset(cx + unit * 0.30f, floorY - limb * 0.4f)

            drawCircle(figureColor, headR, head)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            drawJointSegment(hip, knee, figureColor, limb)
            drawJointSegment(knee, foot, figureColor, limb)

            // Animated bar press
            val barY = benchY - unit * 0.11f - t * unit * 0.26f
            val hand = Offset(cx - unit * 0.08f, barY)
            val elbow = Offset(cx - unit * 0.13f, (shoulder.y + hand.y) * 0.5f + (1f - t) * unit * 0.06f)
            drawJointSegment(shoulder, elbow, figureColor, limb)
            drawJointSegment(elbow, hand, figureColor, limb)

            // Barbell plate & bar
            drawCircle(accentColor, unit * 0.075f, hand)
            drawCircle(apparatusColor, unit * 0.032f, hand)
            drawMuscleGlowNode(Offset(shoulder.x + unit * 0.06f, shoulder.y - unit * 0.03f), unit * 0.07f, accentColor, t)
        }

        MovementKinematic.INCLINE_DB_PRESS -> {
            val seatY = floorY - unit * 0.18f
            val backTop = Offset(cx - unit * 0.24f, floorY - unit * 0.44f)
            val seatJoint = Offset(cx + unit * 0.02f, seatY)
            drawLine(apparatusColor, backTop, seatJoint, limb * 1.1f, StrokeCap.Round)
            drawLine(apparatusColor, seatJoint, Offset(cx + unit * 0.22f, seatY), limb * 1.1f, StrokeCap.Round)
            drawLine(apparatusColor, Offset(cx - unit * 0.14f, floorY - unit * 0.32f), Offset(cx - unit * 0.14f, floorY), limb * 0.7f, StrokeCap.Round)
            drawLine(apparatusColor, Offset(cx + unit * 0.14f, seatY), Offset(cx + unit * 0.14f, floorY), limb * 0.7f, StrokeCap.Round)

            val shoulder = Offset(cx - unit * 0.13f, floorY - unit * 0.38f)
            val head = Offset(cx - unit * 0.22f, floorY - unit * 0.49f)
            val hip = Offset(cx + unit * 0.04f, seatY - unit * 0.03f)
            val knee = Offset(cx + unit * 0.22f, seatY + unit * 0.02f)
            val foot = Offset(cx + unit * 0.25f, floorY)

            drawCircle(figureColor, headR, head)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            drawJointSegment(hip, knee, figureColor, limb)
            drawJointSegment(knee, foot, figureColor, limb)

            val hand = Offset(cx - unit * 0.06f + t * unit * 0.03f, shoulder.y - unit * 0.06f - t * unit * 0.25f)
            val elbow = Offset(cx - unit * 0.15f, (shoulder.y + hand.y) * 0.52f + (1f - t) * unit * 0.05f)
            drawJointSegment(shoulder, elbow, figureColor, limb)
            drawJointSegment(elbow, hand, figureColor, limb)
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(hand.x - unit * 0.06f, hand.y - unit * 0.03f),
                size = Size(unit * 0.12f, unit * 0.06f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawMuscleGlowNode(Offset(shoulder.x + unit * 0.04f, shoulder.y + unit * 0.03f), unit * 0.07f, accentColor, t)
        }

        MovementKinematic.CABLE_FLY -> {
            // Twin cable towers
            val leftTower = cx - unit * 0.42f
            val rightTower = cx + unit * 0.42f
            drawLine(apparatusColor, Offset(leftTower, floorY - unit * 0.72f), Offset(leftTower, floorY), limb * 0.7f, StrokeCap.Round)
            drawLine(apparatusColor, Offset(rightTower, floorY - unit * 0.72f), Offset(rightTower, floorY), limb * 0.7f, StrokeCap.Round)

            val head = Offset(cx, floorY - unit * 0.64f)
            val chest = Offset(cx, floorY - unit * 0.50f)
            val hip = Offset(cx, floorY - unit * 0.30f)
            drawCircle(figureColor, headR, head)
            drawJointSegment(chest, hip, figureColor, torsoStroke)
            drawJointSegment(hip, Offset(cx - unit * 0.10f, floorY), figureColor, limb)
            drawJointSegment(hip, Offset(cx + unit * 0.10f, floorY), figureColor, limb)

            val spread = (1f - t) * unit * 0.28f + unit * 0.04f
            val handY = chest.y + unit * 0.02f + t * unit * 0.06f
            val leftHand = Offset(cx - spread, handY)
            val rightHand = Offset(cx + spread, handY)
            drawLine(accentColor.copy(alpha = 0.7f), Offset(leftTower, floorY - unit * 0.65f), leftHand, 2.dp.toPx())
            drawLine(accentColor.copy(alpha = 0.7f), Offset(rightTower, floorY - unit * 0.65f), rightHand, 2.dp.toPx())
            drawJointSegment(Offset(cx - unit * 0.08f, chest.y), leftHand, figureColor, limb)
            drawJointSegment(Offset(cx + unit * 0.08f, chest.y), rightHand, figureColor, limb)
            drawMuscleGlowNode(chest, unit * 0.085f, accentColor, t)
        }

        MovementKinematic.CHEST_DIPS -> {
            val barY = floorY - unit * 0.42f
            drawLine(apparatusColor, Offset(cx - unit * 0.22f, barY), Offset(cx + unit * 0.22f, barY), limb * 0.8f, StrokeCap.Round)
            drawLine(apparatusColor, Offset(cx - unit * 0.22f, barY), Offset(cx - unit * 0.22f, floorY), limb * 0.7f, StrokeCap.Round)
            drawLine(apparatusColor, Offset(cx + unit * 0.22f, barY), Offset(cx + unit * 0.22f, floorY), limb * 0.7f, StrokeCap.Round)

            val drop = (1f - t) * unit * 0.18f
            val shoulder = Offset(cx + unit * 0.04f, barY - unit * 0.16f + drop)
            val head = Offset(shoulder.x + unit * 0.06f, shoulder.y - headR * 1.6f)
            val hip = Offset(cx - unit * 0.05f, shoulder.y + unit * 0.22f)
            val knee = Offset(hip.x - unit * 0.03f, hip.y + unit * 0.18f)
            val hand = Offset(cx, barY)
            val elbow = Offset(cx - unit * 0.10f, (shoulder.y + hand.y) * 0.52f + drop * 0.25f)

            drawCircle(figureColor, headR, head)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            drawJointSegment(hip, knee, figureColor, limb)
            drawJointSegment(shoulder, elbow, figureColor, limb)
            drawJointSegment(elbow, hand, figureColor, limb)
            drawMuscleGlowNode(Offset(shoulder.x, shoulder.y + unit * 0.06f), unit * 0.075f, accentColor, t)
        }

        MovementKinematic.PUSH_UP -> {
            val lift = t * unit * 0.17f
            val foot = Offset(cx - unit * 0.34f, floorY - limb * 0.4f)
            val hand = Offset(cx + unit * 0.22f, floorY - limb * 0.4f)
            val shoulder = Offset(cx + unit * 0.20f, floorY - unit * 0.08f - lift)
            val hip = Offset(cx - unit * 0.08f, floorY - unit * 0.06f - lift * 0.55f)
            val head = Offset(shoulder.x + unit * 0.10f, shoulder.y - unit * 0.04f)
            val elbow = Offset(shoulder.x - unit * 0.07f, (shoulder.y + hand.y) * 0.5f)

            drawCircle(figureColor, headR * 0.9f, head)
            drawJointSegment(foot, hip, figureColor, limb)
            drawJointSegment(hip, shoulder, figureColor, torsoStroke)
            drawJointSegment(shoulder, elbow, figureColor, limb)
            drawJointSegment(elbow, hand, figureColor, limb)
            drawMuscleGlowNode(shoulder, unit * 0.07f, accentColor, t)
        }

        MovementKinematic.PULL_UP -> {
            val barY = floorY - unit * 0.72f
            drawLine(apparatusColor, Offset(cx - unit * 0.34f, barY), Offset(cx + unit * 0.34f, barY), limb * 0.85f, StrokeCap.Round)
            val pull = t * unit * 0.22f
            val head = Offset(cx, barY + unit * 0.22f - pull)
            val shoulderL = Offset(cx - unit * 0.11f, head.y + headR * 1.45f)
            val shoulderR = Offset(cx + unit * 0.11f, head.y + headR * 1.45f)
            val hip = Offset(cx, shoulderL.y + unit * 0.23f)
            val handL = Offset(cx - unit * 0.20f, barY)
            val handR = Offset(cx + unit * 0.20f, barY)
            val elbowL = Offset(cx - unit * 0.22f - t * unit * 0.03f, (handL.y + shoulderL.y) * 0.52f + t * unit * 0.05f)
            val elbowR = Offset(cx + unit * 0.22f + t * unit * 0.03f, (handR.y + shoulderR.y) * 0.52f + t * unit * 0.05f)

            drawCircle(figureColor, headR, head)
            drawJointSegment(Offset(cx, shoulderL.y), hip, figureColor, torsoStroke)
            drawJointSegment(hip, Offset(cx - unit * 0.05f, hip.y + unit * 0.22f), figureColor, limb)
            drawJointSegment(hip, Offset(cx + unit * 0.05f, hip.y + unit * 0.22f), figureColor, limb)
            drawJointSegment(shoulderL, elbowL, figureColor, limb)
            drawJointSegment(elbowL, handL, figureColor, limb)
            drawJointSegment(shoulderR, elbowR, figureColor, limb)
            drawJointSegment(elbowR, handR, figureColor, limb)
            drawMuscleGlowNode(Offset(cx - unit * 0.07f, shoulderL.y + unit * 0.09f), unit * 0.065f, accentColor, t)
            drawMuscleGlowNode(Offset(cx + unit * 0.07f, shoulderR.y + unit * 0.09f), unit * 0.065f, accentColor, t)
        }

        MovementKinematic.LAT_PULLDOWN -> {
            val topPulley = Offset(cx, floorY - unit * 0.76f)
            val seatY = floorY - unit * 0.22f
            drawLine(apparatusColor, Offset(cx - unit * 0.16f, seatY), Offset(cx + unit * 0.16f, seatY), limb, StrokeCap.Round)
            drawLine(apparatusColor, Offset(cx, seatY), Offset(cx, floorY), limb * 0.7f, StrokeCap.Round)

            val head = Offset(cx, floorY - unit * 0.56f)
            val shoulder = Offset(cx, floorY - unit * 0.46f)
            val hip = Offset(cx, seatY - unit * 0.03f)
            val barY = floorY - unit * 0.68f + t * unit * 0.22f

            drawLine(accentColor.copy(alpha = 0.7f), topPulley, Offset(cx, barY), 2.dp.toPx())
            drawLine(accentColor, Offset(cx - unit * 0.24f, barY), Offset(cx + unit * 0.24f, barY), limb * 0.75f, StrokeCap.Round)

            drawCircle(figureColor, headR, head)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            val elbowL = Offset(cx - unit * 0.20f, (barY + shoulder.y) * 0.55f + t * unit * 0.06f)
            val elbowR = Offset(cx + unit * 0.20f, (barY + shoulder.y) * 0.55f + t * unit * 0.06f)
            drawJointSegment(Offset(cx - unit * 0.09f, shoulder.y), elbowL, figureColor, limb)
            drawJointSegment(elbowL, Offset(cx - unit * 0.21f, barY), figureColor, limb)
            drawJointSegment(Offset(cx + unit * 0.09f, shoulder.y), elbowR, figureColor, limb)
            drawJointSegment(elbowR, Offset(cx + unit * 0.21f, barY), figureColor, limb)
            drawMuscleGlowNode(Offset(cx, shoulder.y + unit * 0.08f), unit * 0.085f, accentColor, t)
        }

        MovementKinematic.ROW -> {
            val foot = Offset(cx - unit * 0.12f, floorY)
            val knee = Offset(cx - unit * 0.08f, floorY - unit * 0.20f)
            val hip = Offset(cx - unit * 0.16f, floorY - unit * 0.36f)
            val shoulder = Offset(cx + unit * 0.10f, floorY - unit * 0.50f)
            val head = Offset(shoulder.x + unit * 0.10f, shoulder.y - unit * 0.06f)

            drawCircle(figureColor, headR, head)
            drawJointSegment(foot, knee, figureColor, limb)
            drawJointSegment(knee, hip, figureColor, limb)
            drawJointSegment(hip, shoulder, figureColor, torsoStroke)

            val hand = Offset(cx + unit * 0.12f - t * unit * 0.14f, floorY - unit * 0.24f - t * unit * 0.12f)
            val elbow = Offset(shoulder.x - t * unit * 0.14f, shoulder.y + unit * 0.10f - t * unit * 0.12f)
            drawJointSegment(shoulder, elbow, figureColor, limb)
            drawJointSegment(elbow, hand, figureColor, limb)
            drawCircle(accentColor, unit * 0.065f, hand)
            drawMuscleGlowNode(Offset((shoulder.x + hip.x) * 0.5f, (shoulder.y + hip.y) * 0.5f), unit * 0.075f, accentColor, t)
        }

        MovementKinematic.OVERHEAD_PRESS -> {
            val foot = Offset(cx, floorY)
            val hip = Offset(cx, floorY - unit * 0.32f)
            val shoulder = Offset(cx, floorY - unit * 0.56f)
            val head = Offset(cx, floorY - unit * 0.67f)
            val barY = shoulder.y - unit * 0.03f - t * unit * 0.20f

            drawCircle(figureColor, headR, head)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            drawJointSegment(hip, Offset(cx - unit * 0.08f, floorY), figureColor, limb)
            drawJointSegment(hip, Offset(cx + unit * 0.08f, floorY), figureColor, limb)

            val handL = Offset(cx - unit * 0.16f, barY)
            val handR = Offset(cx + unit * 0.16f, barY)
            val elbowL = Offset(cx - unit * 0.18f, (shoulder.y + barY) * 0.55f + (1f - t) * unit * 0.07f)
            val elbowR = Offset(cx + unit * 0.18f, (shoulder.y + barY) * 0.55f + (1f - t) * unit * 0.07f)
            drawJointSegment(Offset(cx - unit * 0.09f, shoulder.y), elbowL, figureColor, limb)
            drawJointSegment(elbowL, handL, figureColor, limb)
            drawJointSegment(Offset(cx + unit * 0.09f, shoulder.y), elbowR, figureColor, limb)
            drawJointSegment(elbowR, handR, figureColor, limb)
            drawLine(accentColor, Offset(cx - unit * 0.30f, barY), Offset(cx + unit * 0.30f, barY), limb * 0.7f, StrokeCap.Round)
            drawMuscleGlowNode(Offset(cx - unit * 0.10f, shoulder.y), unit * 0.055f, accentColor, t)
            drawMuscleGlowNode(Offset(cx + unit * 0.10f, shoulder.y), unit * 0.055f, accentColor, t)
        }

        MovementKinematic.LATERAL_RAISE -> {
            val head = Offset(cx, floorY - unit * 0.66f)
            val shoulder = Offset(cx, floorY - unit * 0.54f)
            val hip = Offset(cx, floorY - unit * 0.30f)
            drawCircle(figureColor, headR, head)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            drawJointSegment(hip, Offset(cx - unit * 0.08f, floorY), figureColor, limb)
            drawJointSegment(hip, Offset(cx + unit * 0.08f, floorY), figureColor, limb)

            val angle = (1f - t) * (PI.toFloat() * 0.42f) + 0.08f
            val armLen = unit * 0.27f
            val leftHand = Offset(cx - unit * 0.09f - cos(angle) * armLen, shoulder.y + sin(angle) * armLen)
            val rightHand = Offset(cx + unit * 0.09f + cos(angle) * armLen, shoulder.y + sin(angle) * armLen)
            drawJointSegment(Offset(cx - unit * 0.09f, shoulder.y), leftHand, figureColor, limb)
            drawJointSegment(Offset(cx + unit * 0.09f, shoulder.y), rightHand, figureColor, limb)
            drawCircle(accentColor, unit * 0.042f, leftHand)
            drawCircle(accentColor, unit * 0.042f, rightHand)
            drawMuscleGlowNode(Offset(cx - unit * 0.11f, shoulder.y), unit * 0.06f, accentColor, t)
            drawMuscleGlowNode(Offset(cx + unit * 0.11f, shoulder.y), unit * 0.06f, accentColor, t)
        }

        MovementKinematic.FACE_PULL -> {
            val pulley = Offset(cx - unit * 0.38f, floorY - unit * 0.58f)
            drawLine(apparatusColor, Offset(pulley.x, floorY - unit * 0.72f), Offset(pulley.x, floorY), limb * 0.7f, StrokeCap.Round)
            val shoulder = Offset(cx + unit * 0.12f, floorY - unit * 0.54f)
            val head = Offset(cx + unit * 0.12f, floorY - unit * 0.65f)
            val hip = Offset(cx + unit * 0.16f, floorY - unit * 0.30f)
            drawCircle(figureColor, headR, head)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            drawJointSegment(hip, Offset(cx + unit * 0.06f, floorY), figureColor, limb)
            drawJointSegment(hip, Offset(cx + unit * 0.24f, floorY), figureColor, limb)

            val hand = Offset(cx - unit * 0.16f + t * unit * 0.22f, floorY - unit * 0.58f)
            val elbow = Offset(shoulder.x - unit * 0.04f + t * unit * 0.10f, shoulder.y - t * unit * 0.04f)
            drawLine(accentColor.copy(alpha = 0.7f), pulley, hand, 2.dp.toPx())
            drawJointSegment(shoulder, elbow, figureColor, limb)
            drawJointSegment(elbow, hand, figureColor, limb)
            drawMuscleGlowNode(shoulder, unit * 0.07f, accentColor, t)
        }

        MovementKinematic.BICEP_CURL -> {
            val shoulder = Offset(cx - unit * 0.03f, floorY - unit * 0.54f)
            val head = Offset(shoulder.x, floorY - unit * 0.66f)
            val hip = Offset(shoulder.x, floorY - unit * 0.30f)
            drawCircle(figureColor, headR, head)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            drawJointSegment(hip, Offset(cx - unit * 0.08f, floorY), figureColor, limb)
            drawJointSegment(hip, Offset(cx + unit * 0.05f, floorY), figureColor, limb)

            val elbow = Offset(shoulder.x + unit * 0.03f, shoulder.y + unit * 0.18f)
            val curlAngle = (PI.toFloat() * 0.45f) - t * (PI.toFloat() * 0.78f)
            val foreLen = unit * 0.19f
            val hand = Offset(elbow.x + cos(curlAngle) * foreLen, elbow.y + sin(curlAngle) * foreLen)
            drawJointSegment(shoulder, elbow, figureColor, limb)
            drawJointSegment(elbow, hand, figureColor, limb)
            drawCircle(accentColor, unit * 0.05f, hand)
            drawMuscleGlowNode(Offset((shoulder.x + elbow.x) * 0.5f + unit * 0.02f, (shoulder.y + elbow.y) * 0.5f), unit * 0.065f, accentColor, t)
        }

        MovementKinematic.TRICEP_PUSHDOWN -> {
            val pulley = Offset(cx - unit * 0.24f, floorY - unit * 0.74f)
            drawLine(apparatusColor, Offset(pulley.x, floorY - unit * 0.76f), Offset(pulley.x, floorY), limb * 0.7f, StrokeCap.Round)
            val shoulder = Offset(cx + unit * 0.08f, floorY - unit * 0.54f)
            val head = Offset(shoulder.x - unit * 0.02f, floorY - unit * 0.65f)
            val hip = Offset(cx + unit * 0.12f, floorY - unit * 0.30f)
            drawCircle(figureColor, headR, head)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            drawJointSegment(hip, Offset(cx + unit * 0.04f, floorY), figureColor, limb)
            drawJointSegment(hip, Offset(cx + unit * 0.18f, floorY), figureColor, limb)

            val elbow = Offset(shoulder.x - unit * 0.05f, shoulder.y + unit * 0.17f)
            val extAngle = (-PI.toFloat() * 0.75f) - t * (PI.toFloat() * 0.60f)
            val hand = Offset(elbow.x + cos(extAngle) * unit * 0.18f, elbow.y - sin(extAngle) * unit * 0.18f)
            drawLine(accentColor.copy(alpha = 0.75f), pulley, hand, 2.dp.toPx())
            drawJointSegment(shoulder, elbow, figureColor, limb)
            drawJointSegment(elbow, hand, figureColor, limb)
            drawMuscleGlowNode(Offset((shoulder.x + elbow.x) * 0.5f + unit * 0.03f, (shoulder.y + elbow.y) * 0.5f), unit * 0.065f, accentColor, t)
        }

        MovementKinematic.BARBELL_SQUAT -> {
            val drop = t * unit * 0.21f
            val foot = Offset(cx, floorY)
            val knee = Offset(cx + unit * 0.05f + t * unit * 0.12f, floorY - unit * 0.20f + drop * 0.25f)
            val hip = Offset(cx - unit * 0.04f - t * unit * 0.11f, floorY - unit * 0.37f + drop)
            val shoulder = Offset(cx + unit * 0.01f + t * unit * 0.04f, floorY - unit * 0.61f + drop * 0.96f)
            val head = Offset(shoulder.x + unit * 0.02f, shoulder.y - headR * 1.55f)

            drawCircle(figureColor, headR, head)
            drawJointSegment(foot, knee, figureColor, limb)
            drawJointSegment(knee, hip, figureColor, limb)
            drawJointSegment(hip, shoulder, figureColor, torsoStroke)
            // Barbell across upper back
            drawCircle(accentColor, unit * 0.07f, Offset(shoulder.x - unit * 0.02f, shoulder.y - unit * 0.02f))
            drawMuscleGlowNode(Offset((knee.x + hip.x) * 0.5f, (knee.y + hip.y) * 0.5f), unit * 0.08f, accentColor, t)
        }

        MovementKinematic.ROMANIAN_DEADLIFT -> {
            val foot = Offset(cx, floorY)
            val knee = Offset(cx + unit * 0.02f, floorY - unit * 0.20f)
            val hip = Offset(cx - unit * 0.03f - t * unit * 0.14f, floorY - unit * 0.38f + t * unit * 0.03f)
            val shoulder = Offset(cx + t * unit * 0.18f, floorY - unit * 0.62f + t * unit * 0.21f)
            val head = Offset(shoulder.x + unit * 0.07f, shoulder.y - unit * 0.06f)
            val bar = Offset(cx + unit * 0.08f + t * unit * 0.06f, shoulder.y + unit * 0.24f)

            drawCircle(figureColor, headR, head)
            drawJointSegment(foot, knee, figureColor, limb)
            drawJointSegment(knee, hip, figureColor, limb)
            drawJointSegment(hip, shoulder, figureColor, torsoStroke)
            drawJointSegment(shoulder, bar, figureColor, limb)
            drawCircle(accentColor, unit * 0.068f, bar)
            drawMuscleGlowNode(Offset((hip.x + knee.x) * 0.5f - unit * 0.03f, (hip.y + knee.y) * 0.5f), unit * 0.08f, accentColor, t)
        }

        MovementKinematic.SPLIT_SQUAT -> {
            val benchX = cx - unit * 0.26f
            val benchY = floorY - unit * 0.16f
            drawRoundRect(
                color = apparatusColor.copy(alpha = 0.35f),
                topLeft = Offset(benchX - unit * 0.08f, benchY),
                size = Size(unit * 0.16f, unit * 0.16f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            val drop = t * unit * 0.16f
            val frontFoot = Offset(cx + unit * 0.14f, floorY)
            val frontKnee = Offset(cx + unit * 0.18f + t * unit * 0.05f, floorY - unit * 0.18f + drop * 0.35f)
            val hip = Offset(cx - unit * 0.02f, floorY - unit * 0.35f + drop)
            val backKnee = Offset(cx - unit * 0.10f, floorY - unit * 0.18f + drop * 0.85f)
            val shoulder = Offset(cx + unit * 0.04f, hip.y - unit * 0.23f)
            val head = Offset(shoulder.x, shoulder.y - headR * 1.55f)

            drawCircle(figureColor, headR, head)
            drawJointSegment(frontFoot, frontKnee, figureColor, limb)
            drawJointSegment(frontKnee, hip, figureColor, limb)
            drawJointSegment(hip, backKnee, figureColor, limb)
            drawJointSegment(backKnee, Offset(benchX, benchY), figureColor, limb)
            drawJointSegment(hip, shoulder, figureColor, torsoStroke)
            drawMuscleGlowNode(Offset((frontKnee.x + hip.x) * 0.5f, (frontKnee.y + hip.y) * 0.5f), unit * 0.075f, accentColor, t)
        }

        MovementKinematic.HIP_THRUST -> {
            val benchTop = Offset(cx - unit * 0.24f, floorY - unit * 0.22f)
            drawRoundRect(
                color = apparatusColor.copy(alpha = 0.35f),
                topLeft = Offset(benchTop.x - unit * 0.10f, benchTop.y),
                size = Size(unit * 0.16f, unit * 0.22f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            val shoulder = Offset(benchTop.x + unit * 0.04f, benchTop.y + unit * 0.02f)
            val head = Offset(shoulder.x - unit * 0.08f, shoulder.y - unit * 0.06f)
            val hip = Offset(cx + unit * 0.03f, floorY - unit * 0.09f - t * unit * 0.14f)
            val knee = Offset(cx + unit * 0.24f, floorY - unit * 0.22f)
            val foot = Offset(cx + unit * 0.26f, floorY)

            drawCircle(figureColor, headR * 0.92f, head)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            drawJointSegment(hip, knee, figureColor, limb)
            drawJointSegment(knee, foot, figureColor, limb)
            drawCircle(accentColor, unit * 0.065f, Offset(hip.x, hip.y - unit * 0.04f))
            drawMuscleGlowNode(hip, unit * 0.08f, accentColor, t)
        }

        MovementKinematic.LEG_CURL -> {
            val seatY = floorY - unit * 0.26f
            drawLine(apparatusColor, Offset(cx - unit * 0.16f, seatY), Offset(cx + unit * 0.10f, seatY), limb, StrokeCap.Round)
            val hip = Offset(cx - unit * 0.08f, seatY - unit * 0.02f)
            val shoulder = Offset(cx - unit * 0.12f, seatY - unit * 0.26f)
            val head = Offset(shoulder.x, shoulder.y - headR * 1.55f)
            val knee = Offset(cx + unit * 0.12f, seatY - unit * 0.01f)
            val curlAngle = 0.20f + t * 1.35f
            val ankle = Offset(knee.x + cos(curlAngle) * unit * 0.22f, knee.y + sin(curlAngle) * unit * 0.22f)

            drawCircle(figureColor, headR, head)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            drawJointSegment(hip, knee, figureColor, limb)
            drawJointSegment(knee, ankle, figureColor, limb)
            drawCircle(accentColor, unit * 0.045f, ankle)
            drawMuscleGlowNode(Offset((hip.x + knee.x) * 0.5f, seatY + unit * 0.03f), unit * 0.07f, accentColor, t)
        }

        MovementKinematic.CALF_RAISE -> {
            val lift = t * unit * 0.09f
            val toe = Offset(cx + unit * 0.04f, floorY)
            val ankle = Offset(cx - unit * 0.02f, floorY - unit * 0.04f - lift)
            val knee = Offset(cx, floorY - unit * 0.24f - lift)
            val hip = Offset(cx, floorY - unit * 0.42f - lift)
            val shoulder = Offset(cx, floorY - unit * 0.64f - lift)
            val head = Offset(cx, shoulder.y - headR * 1.55f)

            drawCircle(figureColor, headR, head)
            drawJointSegment(toe, ankle, figureColor, limb * 0.9f)
            drawJointSegment(ankle, knee, figureColor, limb)
            drawJointSegment(knee, hip, figureColor, limb)
            drawJointSegment(hip, shoulder, figureColor, torsoStroke)
            drawMuscleGlowNode(Offset(cx - unit * 0.03f, (ankle.y + knee.y) * 0.5f), unit * 0.07f, accentColor, t)
        }

        MovementKinematic.HANGING_LEG_RAISE -> {
            val barY = floorY - unit * 0.76f
            drawLine(apparatusColor, Offset(cx - unit * 0.28f, barY), Offset(cx + unit * 0.28f, barY), limb * 0.8f, StrokeCap.Round)
            val shoulder = Offset(cx, barY + unit * 0.16f)
            val head = Offset(cx + unit * 0.04f, shoulder.y - unit * 0.03f)
            val hip = Offset(cx, shoulder.y + unit * 0.22f)
            val legAngle = (PI.toFloat() * 0.50f) - t * (PI.toFloat() * 0.52f)
            val foot = Offset(hip.x + cos(legAngle) * unit * 0.30f, hip.y + sin(legAngle) * unit * 0.30f)

            drawCircle(figureColor, headR * 0.9f, head)
            drawJointSegment(Offset(cx, barY), shoulder, figureColor, limb)
            drawJointSegment(shoulder, hip, figureColor, torsoStroke)
            drawJointSegment(hip, foot, figureColor, limb)
            drawMuscleGlowNode(Offset(cx + unit * 0.03f, (shoulder.y + hip.y) * 0.55f), unit * 0.075f, accentColor, t)
        }

        MovementKinematic.BURPEE -> {
            // 4-phase dynamic athletic sequence: drop -> plank -> squat -> explosive vertical jump
            when {
                phase < 0.28f -> {
                    val p = phase / 0.28f
                    val hip = Offset(cx - unit * 0.06f * p, floorY - unit * 0.34f + p * unit * 0.18f)
                    val shoulder = Offset(cx + unit * 0.06f * p, hip.y - unit * 0.22f * (1f - p * 0.4f))
                    drawCircle(figureColor, headR, Offset(shoulder.x + unit * 0.04f, shoulder.y - headR * 1.4f))
                    drawJointSegment(Offset(cx, floorY), hip, figureColor, limb)
                    drawJointSegment(hip, shoulder, figureColor, torsoStroke)
                    drawMuscleGlowNode(hip, unit * 0.08f, accentColor, p)
                }
                phase < 0.62f -> {
                    val p = ((phase - 0.28f) / 0.34f).coerceIn(0f, 1f)
                    val dip = sin(p * PI.toFloat()) * unit * 0.08f
                    val foot = Offset(cx - unit * 0.32f, floorY - limb * 0.4f)
                    val shoulder = Offset(cx + unit * 0.20f, floorY - unit * 0.15f + dip)
                    drawCircle(figureColor, headR * 0.9f, Offset(shoulder.x + unit * 0.09f, shoulder.y - unit * 0.04f))
                    drawJointSegment(foot, shoulder, figureColor, torsoStroke)
                    drawJointSegment(shoulder, Offset(cx + unit * 0.20f, floorY), figureColor, limb)
                    drawMuscleGlowNode(Offset(cx, shoulder.y), unit * 0.085f, accentColor, 1f)
                }
                else -> {
                    val p = ((phase - 0.62f) / 0.38f).coerceIn(0f, 1f)
                    val jump = sin(p * PI.toFloat()) * unit * 0.20f
                    val hip = Offset(cx, floorY - unit * 0.32f - jump)
                    val shoulder = Offset(cx, hip.y - unit * 0.22f)
                    val head = Offset(cx, shoulder.y - headR * 1.5f)
                    drawCircle(figureColor, headR, head)
                    drawJointSegment(shoulder, hip, figureColor, torsoStroke)
                    drawJointSegment(hip, Offset(cx - unit * 0.07f, floorY - jump), figureColor, limb)
                    drawJointSegment(hip, Offset(cx + unit * 0.07f, floorY - jump), figureColor, limb)
                    drawJointSegment(shoulder, Offset(cx - unit * 0.10f, shoulder.y - unit * 0.18f), figureColor, limb)
                    drawJointSegment(shoulder, Offset(cx + unit * 0.10f, shoulder.y - unit * 0.18f), figureColor, limb)
                    drawMuscleGlowNode(Offset(cx, (shoulder.y + hip.y) * 0.5f), unit * 0.09f, accentColor, sin(p * PI.toFloat()))
                }
            }
        }

        MovementKinematic.KETTLEBELL_SWING -> {
            val hinge = 1f - t
            val foot = Offset(cx, floorY)
            val knee = Offset(cx + unit * 0.03f, floorY - unit * 0.20f)
            val hip = Offset(cx - unit * 0.02f - hinge * unit * 0.14f, floorY - unit * 0.38f + hinge * unit * 0.04f)
            val shoulder = Offset(cx + hinge * unit * 0.14f, floorY - unit * 0.62f + hinge * unit * 0.16f)
            val head = Offset(shoulder.x + unit * 0.04f, shoulder.y - headR * 1.5f)

            val swingAngle = (PI.toFloat() * 0.68f) - t * (PI.toFloat() * 0.72f)
            val bell = Offset(shoulder.x + cos(swingAngle) * unit * 0.30f, shoulder.y + sin(swingAngle) * unit * 0.30f)

            drawCircle(figureColor, headR, head)
            drawJointSegment(foot, knee, figureColor, limb)
            drawJointSegment(knee, hip, figureColor, limb)
            drawJointSegment(hip, shoulder, figureColor, torsoStroke)
            drawJointSegment(shoulder, bell, figureColor, limb)
            // Kettlebell silhouette in active theme accent
            drawCircle(accentColor, unit * 0.068f, bell)
            drawCircle(accentSoft, unit * 0.03f, Offset(bell.x, bell.y - unit * 0.05f))
            drawMuscleGlowNode(hip, unit * 0.085f, accentColor, t)
        }

        MovementKinematic.CORE_PLANK_CRUNCH -> {
            val knee = Offset(cx - unit * 0.22f, floorY - limb * 0.4f)
            val hip = Offset(cx - unit * 0.18f + t * unit * 0.16f, floorY - unit * 0.22f + t * unit * 0.08f)
            val shoulder = Offset(cx + unit * 0.02f + t * unit * 0.20f, floorY - unit * 0.22f + t * unit * 0.10f)
            val head = Offset(shoulder.x + unit * 0.08f, shoulder.y - unit * 0.05f)
            val hand = Offset(shoulder.x + unit * 0.06f, floorY - limb * 0.4f)

            drawCircle(figureColor, headR * 0.9f, head)
            drawJointSegment(knee, hip, figureColor, limb)
            drawJointSegment(hip, shoulder, figureColor, torsoStroke)
            drawJointSegment(shoulder, hand, figureColor, limb)
            drawCircle(accentColor, unit * 0.052f, hand)
            drawMuscleGlowNode(Offset((hip.x + shoulder.x) * 0.5f, (hip.y + shoulder.y) * 0.5f), unit * 0.08f, accentColor, t)
        }
    }
}
