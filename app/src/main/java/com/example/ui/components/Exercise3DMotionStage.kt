package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExerciseAnimationSpec
import com.example.data.ExerciseEquipmentType
import com.example.data.ExerciseMotionType
import com.example.data.LimbTrajectory
import com.example.data.MuscleGroup
import com.example.ui.haptics.LocalVeeryaHaptics
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// ═══════════════════════════════════════════════════════════════════════════
// VEERYA 3D ARTICULATED VOLUMETRIC EXERCISE MOTION STAGE
// True 3D perspective articulated athlete performing all ExerciseMotionTypes
// with volumetric cylindrical shading, glowing active muscles, 3D equipment,
// studio floor grid, and drag-to-orbit 3D camera.
// ═══════════════════════════════════════════════════════════════════════════

private data class Rig3D(
    val head: Vec3,
    val neck: Vec3,
    val chest: Vec3,
    val pelvis: Vec3,
    val shoulderL: Vec3,
    val shoulderR: Vec3,
    val elbowL: Vec3,
    val elbowR: Vec3,
    val handL: Vec3,
    val handR: Vec3,
    val hipL: Vec3,
    val hipR: Vec3,
    val kneeL: Vec3,
    val kneeR: Vec3,
    val footL: Vec3,
    val footR: Vec3,
    val phaseLabel: String,
    val contraction: Float // 0..1 peak activation
)

private sealed interface Primitive3D {
    val depth: Float

    data class Capsule(
        val a: Offset,
        val b: Offset,
        val radiusPx: Float,
        val baseDark: Color,
        val baseMid: Color,
        val baseLit: Color,
        val isGlowing: Boolean,
        override val depth: Float
    ) : Primitive3D

    data class Sphere(
        val center: Offset,
        val radiusPx: Float,
        val baseDark: Color,
        val baseMid: Color,
        val baseLit: Color,
        val isGlowing: Boolean,
        override val depth: Float
    ) : Primitive3D

    data class Bar(
        val a: Offset,
        val b: Offset,
        val widthPx: Float,
        val color: Color,
        val highlightColor: Color,
        override val depth: Float
    ) : Primitive3D
}

@Composable
fun Exercise3DMotionStage(
    spec: ExerciseAnimationSpec,
    primaryMuscles: List<MuscleGroup>,
    isPlaying: Boolean,
    tempoMultiplier: Float,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var phase by remember(spec) { mutableFloatStateOf(0f) }

    val motionType = remember(spec.limbTrajectory) { trajectoryToMotionType(spec.limbTrajectory) }

    // Default 3/4 studio camera angle tuned per movement plane
    val defaultYaw = remember(motionType) {
        when (motionType) {
            ExerciseMotionType.PULL_UP, ExerciseMotionType.LATERAL_RAISE -> 24f
            ExerciseMotionType.CURL -> -34f
            ExerciseMotionType.PUSH_UP, ExerciseMotionType.PLANK -> -46f
            ExerciseMotionType.SQUAT, ExerciseMotionType.DEADLIFT, ExerciseMotionType.ROW, ExerciseMotionType.LUNGE -> -42f
            else -> -36f
        }
    }
    val yawAnim = remember(motionType) { Animatable(defaultYaw) }
    val pitchAnim = remember { Animatable(12f) }

    LaunchedEffect(isPlaying, tempoMultiplier, spec) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        val cycleSeconds = 2.6f
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    phase = (phase + (dt * tempoMultiplier) / cycleSeconds) % 1f
                }
                lastNanos = frameNanos
            }
        }
    }

    val activeRegions = remember(primaryMuscles) { muscleGroupsToRegions(primaryMuscles) }
    val rig = remember(spec, phase) { evaluateRig3D(spec, phase) }

    val stageShape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .clip(stageShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        com.example.ui.theme.StudioPalette.StageSurfaceAlt,
                        com.example.ui.theme.StudioPalette.StageBackdrop,
                        com.example.ui.theme.StudioPalette.StageElevated
                    )
                )
            )
            .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderStage), stageShape)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    scope.launch {
                        yawAnim.snapTo((yawAnim.value + dragAmount.x * 0.65f) % 360f)
                        pitchAnim.snapTo((pitchAnim.value - dragAmount.y * 0.22f).coerceIn(-12f, 34f))
                    }
                }
            }
            .testTag("exercise_3d_motion_stage")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            draw3DMotionScene(
                rig = rig,
                spec = spec,
                activeRegions = activeRegions,
                yawDegrees = yawAnim.value,
                pitchDegrees = pitchAnim.value
            )
        }

        // Top-Left 3D Orbit Badge
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(com.example.ui.theme.StudioPalette.StageOverlayPill)
                .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderPill), RoundedCornerShape(999.dp))
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "Drag to orbit 3D exercise view",
                tint = com.example.ui.theme.CrimsonAccent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "3D Form · Orbit",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = com.example.ui.theme.StudioPalette.TextSilver
            )
        }

        // Top-Right Live Phase Pill
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(com.example.ui.theme.CrimsonAccent.copy(alpha = 0.16f + 0.12f * rig.contraction))
                .border(
                    BorderStroke(1.dp, com.example.ui.theme.CrimsonAccent.copy(alpha = 0.55f)),
                    RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isPlaying) com.example.ui.theme.StudioPalette.MannequinCrimsonPeak else com.example.ui.theme.StudioPalette.TextMutedIos)
            )
            Text(
                text = if (isPlaying) rig.phaseLabel else "PAUSED",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = com.example.ui.theme.ObsidianForeground
            )
        }

        // Bottom-Left Equipment Tag + Bottom-Right Reset Angle Pill
        Text(
            text = spec.equipmentType.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = com.example.ui.theme.StudioPalette.TextMutedSlate,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )

        Surface(
            onClick = {
                scope.launch {
                    yawAnim.animateTo(defaultYaw, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    pitchAnim.animateTo(12f, spring(stiffness = Spring.StiffnessLow))
                }
            },
            shape = RoundedCornerShape(999.dp),
            color = com.example.ui.theme.StudioPalette.StageOverlayRaised,
            border = BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderRaised),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .testTag("motion_3d_reset_cam")
        ) {
            Text(
                text = "Reset View",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = com.example.ui.theme.StudioPalette.TextMutedLight,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun Exercise3DPlaybackBar(
    isPlaying: Boolean,
    tempoMultiplier: Float,
    onTogglePlay: () -> Unit,
    onSelectTempo: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalVeeryaHaptics.current
    val isSlowMo = tempoMultiplier < 0.75f

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = {
                haptics.tap()
                onTogglePlay()
            },
            shape = RoundedCornerShape(12.dp),
            color = com.example.ui.theme.StudioPalette.StageSurfaceLight,
            border = BorderStroke(
                1.dp,
                if (isPlaying) com.example.ui.theme.StudioPalette.BorderStage else com.example.ui.theme.CrimsonAccent
            ),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("detail_3d_play_pause")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pause 3D motion" else "Play 3D motion",
                    tint = if (isPlaying) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.CrimsonAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isPlaying) "  Pause" else "  Play",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = com.example.ui.theme.ObsidianForeground
                )
            }
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(com.example.ui.theme.StudioPalette.StageSurfaceLight)
                .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderStage), RoundedCornerShape(12.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = {
                    haptics.select()
                    onSelectTempo(1f)
                },
                shape = RoundedCornerShape(9.dp),
                color = if (!isSlowMo) com.example.ui.theme.CrimsonAccent else Color.Transparent,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("detail_3d_tempo_1x")
            ) {
                Text(
                    text = "1x",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (!isSlowMo) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextMutedCool,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            Surface(
                onClick = {
                    haptics.select()
                    onSelectTempo(0.5f)
                },
                shape = RoundedCornerShape(9.dp),
                color = if (isSlowMo) com.example.ui.theme.CrimsonAccent else Color.Transparent,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("detail_3d_tempo_05x")
            ) {
                Text(
                    text = "0.5x Form",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSlowMo) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextMutedCool,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// 3D KINEMATICS & PROJECTION
// ═══════════════════════════════════════════════════════════════════════════

private fun trajectoryToMotionType(trajectory: LimbTrajectory): ExerciseMotionType = when (trajectory) {
    LimbTrajectory.BENCH_PRESS,
    LimbTrajectory.INCLINE_BENCH_PRESS,
    LimbTrajectory.FLOOR_PRESS,
    LimbTrajectory.CABLE_FLY,
    LimbTrajectory.PUSH_UP -> ExerciseMotionType.PUSH_UP

    LimbTrajectory.OVERHEAD_PRESS,
    LimbTrajectory.PIKE_PRESS,
    LimbTrajectory.LANDMINE_PRESS -> ExerciseMotionType.OVERHEAD_PRESS

    LimbTrajectory.PARALLEL_DIP,
    LimbTrajectory.BENCH_DIP,
    LimbTrajectory.ROPE_PUSHDOWN,
    LimbTrajectory.OVERHEAD_TRICEP_EXT,
    LimbTrajectory.SKULL_CRUSHER,
    LimbTrajectory.BODYWEIGHT_TRICEP_EXT -> ExerciseMotionType.DIP

    LimbTrajectory.PULL_UP,
    LimbTrajectory.LAT_PULLDOWN,
    LimbTrajectory.STRAIGHT_ARM_PULLDOWN,
    LimbTrajectory.HANGING_LEG_RAISE -> ExerciseMotionType.PULL_UP

    LimbTrajectory.BENT_OVER_ROW,
    LimbTrajectory.SINGLE_ARM_DB_ROW,
    LimbTrajectory.SEATED_CABLE_ROW,
    LimbTrajectory.CHEST_SUPPORTED_ROW,
    LimbTrajectory.INVERTED_ROW,
    LimbTrajectory.FACE_PULL -> ExerciseMotionType.ROW

    LimbTrajectory.DEADLIFT,
    LimbTrajectory.HIP_THRUST -> ExerciseMotionType.DEADLIFT

    LimbTrajectory.SQUAT,
    LimbTrajectory.GOBLET_SQUAT,
    LimbTrajectory.CALF_RAISE -> ExerciseMotionType.SQUAT

    LimbTrajectory.SPLIT_LUNGE,
    LimbTrajectory.STEP_UP,
    LimbTrajectory.NORDIC_CURL,
    LimbTrajectory.LYING_LEG_CURL -> ExerciseMotionType.LUNGE

    LimbTrajectory.PLANK_HOLD,
    LimbTrajectory.HOLLOW_HOLD,
    LimbTrajectory.L_SIT_HOLD,
    LimbTrajectory.SIDE_PLANK,
    LimbTrajectory.DRAGON_FLAG,
    LimbTrajectory.CABLE_CRUNCH,
    LimbTrajectory.AB_WHEEL_ROLLOUT -> ExerciseMotionType.PLANK

    LimbTrajectory.STANDING_CURL,
    LimbTrajectory.INCLINE_CURL -> ExerciseMotionType.CURL

    LimbTrajectory.LATERAL_RAISE,
    LimbTrajectory.REAR_DELT_FLY -> ExerciseMotionType.LATERAL_RAISE
}

private fun evaluateRig3D(spec: ExerciseAnimationSpec, phase: Float): Rig3D {
    // Smooth sinusoidal wave 0 -> 1 -> 0
    val wave = (1f - cos(phase * 2f * PI.toFloat())) * 0.5f
    val isConcentric = phase >= 0.5f
    val halfW = 0.21f
    val hipW = 0.12f

    return when (trajectoryToMotionType(spec.limbTrajectory)) {
        ExerciseMotionType.SQUAT -> {
            val d = wave
            val pelvisY = 0.04f + d * 0.44f
            val pelvisZ = -d * 0.28f
            val leanZ = d * 0.16f
            val chest = Vec3(0f, pelvisY - 0.50f + d * 0.06f, pelvisZ + leanZ)
            val neck = Vec3(0f, chest.y - 0.14f, chest.z + 0.02f)
            val head = Vec3(0f, neck.y - 0.16f, neck.z + 0.02f)
            val kneeY = 0.46f + d * 0.06f
            val kneeZ = 0.04f + d * 0.28f
            Rig3D(
                head = head, neck = neck, chest = chest, pelvis = Vec3(0f, pelvisY, pelvisZ),
                shoulderL = Vec3(-halfW, chest.y - 0.04f, chest.z),
                shoulderR = Vec3(halfW, chest.y - 0.04f, chest.z),
                elbowL = Vec3(-halfW - 0.12f, chest.y + 0.18f, chest.z - 0.08f),
                elbowR = Vec3(halfW + 0.12f, chest.y + 0.18f, chest.z - 0.08f),
                handL = Vec3(-halfW - 0.14f, chest.y - 0.06f, chest.z - 0.08f),
                handR = Vec3(halfW + 0.14f, chest.y - 0.06f, chest.z - 0.08f),
                hipL = Vec3(-hipW, pelvisY, pelvisZ),
                hipR = Vec3(hipW, pelvisY, pelvisZ),
                kneeL = Vec3(-hipW - 0.04f, kneeY, kneeZ),
                kneeR = Vec3(hipW + 0.04f, kneeY, kneeZ),
                footL = Vec3(-hipW - 0.05f, 0.90f, 0.02f),
                footR = Vec3(hipW + 0.05f, 0.90f, 0.02f),
                phaseLabel = if (isConcentric) "DRIVE UP" else "DESCEND",
                contraction = if (isConcentric) 0.55f + 0.45f * (1f - d) else 0.35f + 0.45f * d
            )
        }

        ExerciseMotionType.DEADLIFT -> {
            val d = wave
            val pelvisY = 0.04f + d * 0.16f
            val pelvisZ = -d * 0.34f
            val torsoAngle = d * 1.12f // hinge forward
            val chestY = pelvisY - cos(torsoAngle) * 0.54f
            val chestZ = pelvisZ + sin(torsoAngle) * 0.54f
            val neck = Vec3(0f, chestY - cos(torsoAngle) * 0.14f, chestZ + sin(torsoAngle) * 0.14f)
            val head = Vec3(0f, neck.y - cos(torsoAngle * 0.8f) * 0.15f, neck.z + sin(torsoAngle * 0.8f) * 0.15f)
            val barY = 0.24f + d * 0.44f
            val barZ = 0.22f
            Rig3D(
                head = head, neck = neck, chest = Vec3(0f, chestY, chestZ), pelvis = Vec3(0f, pelvisY, pelvisZ),
                shoulderL = Vec3(-halfW, chestY, chestZ),
                shoulderR = Vec3(halfW, chestY, chestZ),
                elbowL = Vec3(-halfW, (chestY + barY) * 0.52f, (chestZ + barZ) * 0.52f),
                elbowR = Vec3(halfW, (chestY + barY) * 0.52f, (chestZ + barZ) * 0.52f),
                handL = Vec3(-halfW, barY, barZ),
                handR = Vec3(halfW, barY, barZ),
                hipL = Vec3(-hipW, pelvisY, pelvisZ),
                hipR = Vec3(hipW, pelvisY, pelvisZ),
                kneeL = Vec3(-hipW, 0.47f + d * 0.04f, 0.06f + d * 0.08f),
                kneeR = Vec3(hipW, 0.47f + d * 0.04f, 0.06f + d * 0.08f),
                footL = Vec3(-hipW, 0.90f, 0.02f),
                footR = Vec3(hipW, 0.90f, 0.02f),
                phaseLabel = if (isConcentric) "LOCKOUT" else "HINGE",
                contraction = if (isConcentric) 1f - d * 0.5f else 0.4f + d * 0.5f
            )
        }

        ExerciseMotionType.PUSH_UP -> {
            // Flat bench press if barbell/bench, else athletic floor push-up
            val isBench = spec.equipmentType == ExerciseEquipmentType.FLAT_BENCH ||
                spec.equipmentType == ExerciseEquipmentType.BARBELL
            val d = wave
            if (isBench) {
                val benchY = 0.34f
                val chest = Vec3(0f, benchY, 0.12f)
                val pelvis = Vec3(0f, benchY + 0.02f, -0.36f)
                val head = Vec3(0f, benchY - 0.02f, 0.44f)
                val pressH = 0.12f + (1f - d) * 0.36f
                Rig3D(
                    head = head, neck = Vec3(0f, benchY, 0.28f), chest = chest, pelvis = pelvis,
                    shoulderL = Vec3(-halfW, benchY, 0.14f),
                    shoulderR = Vec3(halfW, benchY, 0.14f),
                    elbowL = Vec3(-halfW - 0.14f - d * 0.08f, benchY - pressH * 0.42f + d * 0.12f, 0.06f),
                    elbowR = Vec3(halfW + 0.14f + d * 0.08f, benchY - pressH * 0.42f + d * 0.12f, 0.06f),
                    handL = Vec3(-halfW - 0.12f, benchY - pressH, 0.12f),
                    handR = Vec3(halfW + 0.12f, benchY - pressH, 0.12f),
                    hipL = Vec3(-hipW, pelvis.y, pelvis.z),
                    hipR = Vec3(hipW, pelvis.y, pelvis.z),
                    kneeL = Vec3(-hipW - 0.04f, benchY + 0.16f, -0.68f),
                    kneeR = Vec3(hipW + 0.04f, benchY + 0.16f, -0.68f),
                    footL = Vec3(-hipW - 0.05f, 0.88f, -0.66f),
                    footR = Vec3(hipW + 0.05f, 0.88f, -0.66f),
                    phaseLabel = if (isConcentric) "PRESS" else "LOWER",
                    contraction = 1f - d * 0.45f
                )
            } else {
                val drop = d * 0.30f
                val chestY = 0.38f + drop
                val pelvisY = 0.48f + drop * 0.65f
                Rig3D(
                    head = Vec3(0f, chestY - 0.08f, 0.66f),
                    neck = Vec3(0f, chestY - 0.04f, 0.48f),
                    chest = Vec3(0f, chestY, 0.32f),
                    pelvis = Vec3(0f, pelvisY, -0.18f),
                    shoulderL = Vec3(-halfW, chestY, 0.34f),
                    shoulderR = Vec3(halfW, chestY, 0.34f),
                    elbowL = Vec3(-halfW - 0.10f - d * 0.10f, (chestY + 0.86f) * 0.5f - d * 0.06f, 0.22f - d * 0.08f),
                    elbowR = Vec3(halfW + 0.10f + d * 0.10f, (chestY + 0.86f) * 0.5f - d * 0.06f, 0.22f - d * 0.08f),
                    handL = Vec3(-halfW - 0.06f, 0.88f, 0.34f),
                    handR = Vec3(halfW + 0.06f, 0.88f, 0.34f),
                    hipL = Vec3(-hipW, pelvisY, -0.18f),
                    hipR = Vec3(hipW, pelvisY, -0.18f),
                    kneeL = Vec3(-hipW, 0.68f + drop * 0.3f, -0.52f),
                    kneeR = Vec3(hipW, 0.68f + drop * 0.3f, -0.52f),
                    footL = Vec3(-hipW, 0.88f, -0.84f),
                    footR = Vec3(hipW, 0.88f, -0.84f),
                    phaseLabel = if (isConcentric) "PRESS UP" else "LOWER",
                    contraction = 1f - d * 0.5f
                )
            }
        }

        ExerciseMotionType.PULL_UP -> {
            val lift = wave * 0.38f
            val baseY = 0.08f - lift
            val barY = -0.84f
            Rig3D(
                head = Vec3(0f, baseY - 0.68f, 0.02f),
                neck = Vec3(0f, baseY - 0.52f, 0f),
                chest = Vec3(0f, baseY - 0.36f, 0f),
                pelvis = Vec3(0f, baseY + 0.14f, 0f),
                shoulderL = Vec3(-halfW, baseY - 0.42f, 0f),
                shoulderR = Vec3(halfW, baseY - 0.42f, 0f),
                elbowL = Vec3(-halfW - 0.16f - wave * 0.08f, baseY - 0.62f + wave * 0.32f, 0.04f),
                elbowR = Vec3(halfW + 0.16f + wave * 0.08f, baseY - 0.62f + wave * 0.32f, 0.04f),
                handL = Vec3(-halfW - 0.14f, barY, 0.02f),
                handR = Vec3(halfW + 0.14f, barY, 0.02f),
                hipL = Vec3(-hipW, baseY + 0.16f, 0f),
                hipR = Vec3(hipW, baseY + 0.16f, 0f),
                kneeL = Vec3(-hipW, baseY + 0.54f, 0.08f),
                kneeR = Vec3(hipW, baseY + 0.54f, 0.08f),
                footL = Vec3(-hipW * 0.6f, baseY + 0.82f, -0.14f),
                footR = Vec3(hipW * 0.6f, baseY + 0.82f, -0.14f),
                phaseLabel = if (wave > 0.5f) "PULL PEAK" else "HANG",
                contraction = wave
            )
        }

        ExerciseMotionType.ROW -> {
            val pull = wave
            val pelvis = Vec3(0f, 0.08f, -0.22f)
            val chest = Vec3(0f, -0.24f, 0.20f)
            val neck = Vec3(0f, -0.34f, 0.32f)
            val head = Vec3(0f, -0.44f, 0.42f)
            val handY = 0.28f - pull * 0.24f
            val handZ = 0.26f - pull * 0.22f
            Rig3D(
                head = head, neck = neck, chest = chest, pelvis = pelvis,
                shoulderL = Vec3(-halfW, chest.y, chest.z),
                shoulderR = Vec3(halfW, chest.y, chest.z),
                elbowL = Vec3(-halfW - 0.06f, chest.y + 0.24f - pull * 0.22f, chest.z - pull * 0.28f),
                elbowR = Vec3(halfW + 0.06f, chest.y + 0.24f - pull * 0.22f, chest.z - pull * 0.28f),
                handL = Vec3(-halfW - 0.04f, handY, handZ),
                handR = Vec3(halfW + 0.04f, handY, handZ),
                hipL = Vec3(-hipW, pelvis.y, pelvis.z),
                hipR = Vec3(hipW, pelvis.y, pelvis.z),
                kneeL = Vec3(-hipW, 0.48f, 0.04f),
                kneeR = Vec3(hipW, 0.48f, 0.04f),
                footL = Vec3(-hipW, 0.90f, 0.0f),
                footR = Vec3(hipW, 0.90f, 0.0f),
                phaseLabel = if (pull > 0.5f) "SQUEEZE" else "STRETCH",
                contraction = pull
            )
        }

        ExerciseMotionType.OVERHEAD_PRESS -> {
            val press = wave
            val handY = -0.44f - press * 0.42f
            Rig3D(
                head = Vec3(0f, -0.78f, 0f),
                neck = Vec3(0f, -0.62f, 0f),
                chest = Vec3(0f, -0.42f, 0f),
                pelvis = Vec3(0f, 0.04f, 0f),
                shoulderL = Vec3(-halfW, -0.46f, 0f),
                shoulderR = Vec3(halfW, -0.46f, 0f),
                elbowL = Vec3(-halfW - 0.14f + press * 0.06f, -0.26f - press * 0.34f, 0.10f - press * 0.08f),
                elbowR = Vec3(halfW + 0.14f - press * 0.06f, -0.26f - press * 0.34f, 0.10f - press * 0.08f),
                handL = Vec3(-halfW - 0.08f, handY, 0.06f),
                handR = Vec3(halfW + 0.08f, handY, 0.06f),
                hipL = Vec3(-hipW, 0.06f, 0f),
                hipR = Vec3(hipW, 0.06f, 0f),
                kneeL = Vec3(-hipW, 0.48f, 0.02f),
                kneeR = Vec3(hipW, 0.48f, 0.02f),
                footL = Vec3(-hipW, 0.90f, 0f),
                footR = Vec3(hipW, 0.90f, 0f),
                phaseLabel = if (press > 0.5f) "LOCKOUT" else "RACK",
                contraction = press
            )
        }

        ExerciseMotionType.CURL -> {
            val curl = wave
            val ang = 0.18f + curl * 2.18f
            val forearmLen = 0.28f
            val elbowY = -0.18f
            val handY = elbowY + cos(ang) * forearmLen
            val handZ = 0.04f + sin(ang) * forearmLen
            Rig3D(
                head = Vec3(0f, -0.78f, 0f),
                neck = Vec3(0f, -0.62f, 0f),
                chest = Vec3(0f, -0.42f, 0f),
                pelvis = Vec3(0f, 0.04f, 0f),
                shoulderL = Vec3(-halfW, -0.46f, 0f),
                shoulderR = Vec3(halfW, -0.46f, 0f),
                elbowL = Vec3(-halfW - 0.05f, elbowY, 0.04f),
                elbowR = Vec3(halfW + 0.05f, elbowY, 0.04f),
                handL = Vec3(-halfW - 0.03f, handY, handZ),
                handR = Vec3(halfW + 0.03f, handY, handZ),
                hipL = Vec3(-hipW, 0.06f, 0f),
                hipR = Vec3(hipW, 0.06f, 0f),
                kneeL = Vec3(-hipW, 0.48f, 0.02f),
                kneeR = Vec3(hipW, 0.48f, 0.02f),
                footL = Vec3(-hipW, 0.90f, 0f),
                footR = Vec3(hipW, 0.90f, 0f),
                phaseLabel = if (curl > 0.5f) "PEAK CURL" else "EXTEND",
                contraction = curl
            )
        }

        ExerciseMotionType.LATERAL_RAISE -> {
            val raise = wave
            val ang = 0.16f + raise * 1.38f
            val armL = 0.54f
            Rig3D(
                head = Vec3(0f, -0.78f, 0f),
                neck = Vec3(0f, -0.62f, 0f),
                chest = Vec3(0f, -0.42f, 0f),
                pelvis = Vec3(0f, 0.04f, 0f),
                shoulderL = Vec3(-halfW, -0.46f, 0f),
                shoulderR = Vec3(halfW, -0.46f, 0f),
                elbowL = Vec3(-halfW - sin(ang) * armL * 0.52f, -0.46f + cos(ang) * armL * 0.52f, 0.05f),
                elbowR = Vec3(halfW + sin(ang) * armL * 0.52f, -0.46f + cos(ang) * armL * 0.52f, 0.05f),
                handL = Vec3(-halfW - sin(ang) * armL, -0.46f + cos(ang) * armL, 0.10f),
                handR = Vec3(halfW + sin(ang) * armL, -0.46f + cos(ang) * armL, 0.10f),
                hipL = Vec3(-hipW, 0.06f, 0f),
                hipR = Vec3(hipW, 0.06f, 0f),
                kneeL = Vec3(-hipW, 0.48f, 0.02f),
                kneeR = Vec3(hipW, 0.48f, 0.02f),
                footL = Vec3(-hipW, 0.90f, 0f),
                footR = Vec3(hipW, 0.90f, 0f),
                phaseLabel = if (raise > 0.5f) "TOP HOLD" else "LOWER",
                contraction = raise
            )
        }

        ExerciseMotionType.LUNGE -> {
            val d = wave
            val pelvisY = 0.08f + d * 0.34f
            val chest = Vec3(0f, pelvisY - 0.48f, 0.02f)
            Rig3D(
                head = Vec3(0f, chest.y - 0.30f, 0.03f),
                neck = Vec3(0f, chest.y - 0.15f, 0.02f),
                chest = chest,
                pelvis = Vec3(0f, pelvisY, 0f),
                shoulderL = Vec3(-halfW, chest.y - 0.03f, 0.02f),
                shoulderR = Vec3(halfW, chest.y - 0.03f, 0.02f),
                elbowL = Vec3(-halfW - 0.04f, chest.y + 0.24f, 0f),
                elbowR = Vec3(halfW + 0.04f, chest.y + 0.24f, 0f),
                handL = Vec3(-halfW - 0.04f, chest.y + 0.48f, 0.02f),
                handR = Vec3(halfW + 0.04f, chest.y + 0.48f, 0.02f),
                hipL = Vec3(-hipW, pelvisY, 0.04f),
                hipR = Vec3(hipW, pelvisY, -0.04f),
                kneeL = Vec3(-hipW, 0.46f + d * 0.04f, 0.34f + d * 0.06f),
                kneeR = Vec3(hipW, 0.48f + d * 0.34f, -0.18f),
                footL = Vec3(-hipW, 0.90f, 0.38f),
                footR = Vec3(hipW, 0.90f, -0.48f),
                phaseLabel = if (isConcentric) "DRIVE UP" else "SPLIT DROP",
                contraction = 0.35f + d * 0.65f
            )
        }

        ExerciseMotionType.DIP -> {
            val drop = wave * 0.28f
            val baseY = -0.14f + drop
            val barY = 0.08f
            Rig3D(
                head = Vec3(0f, baseY - 0.62f, 0.08f),
                neck = Vec3(0f, baseY - 0.48f, 0.05f),
                chest = Vec3(0f, baseY - 0.30f, 0.04f),
                pelvis = Vec3(0f, baseY + 0.16f, -0.02f),
                shoulderL = Vec3(-halfW, baseY - 0.34f, 0.04f),
                shoulderR = Vec3(halfW, baseY - 0.34f, 0.04f),
                elbowL = Vec3(-halfW - 0.08f, baseY - 0.16f - drop * 0.35f, -0.18f - drop * 0.25f),
                elbowR = Vec3(halfW + 0.08f, baseY - 0.16f - drop * 0.35f, -0.18f - drop * 0.25f),
                handL = Vec3(-halfW - 0.08f, barY, 0f),
                handR = Vec3(halfW + 0.08f, barY, 0f),
                hipL = Vec3(-hipW, baseY + 0.18f, -0.02f),
                hipR = Vec3(hipW, baseY + 0.18f, -0.02f),
                kneeL = Vec3(-hipW, baseY + 0.56f, 0.06f),
                kneeR = Vec3(hipW, baseY + 0.56f, 0.06f),
                footL = Vec3(-hipW * 0.7f, baseY + 0.80f, -0.18f),
                footR = Vec3(hipW * 0.7f, baseY + 0.80f, -0.18f),
                phaseLabel = if (isConcentric) "LOCKOUT" else "DIP",
                contraction = 1f - wave * 0.45f
            )
        }

        ExerciseMotionType.PLANK -> {
            // Subtle breathing brace pulse
            val pulse = 0.5f + 0.5f * sin(phase * 2f * PI.toFloat())
            val chestY = 0.56f - pulse * 0.018f
            val pelvisY = 0.58f - pulse * 0.015f
            Rig3D(
                head = Vec3(0f, chestY - 0.06f, 0.66f),
                neck = Vec3(0f, chestY - 0.03f, 0.48f),
                chest = Vec3(0f, chestY, 0.32f),
                pelvis = Vec3(0f, pelvisY, -0.18f),
                shoulderL = Vec3(-halfW, chestY, 0.34f),
                shoulderR = Vec3(halfW, chestY, 0.34f),
                elbowL = Vec3(-halfW, 0.86f, 0.32f),
                elbowR = Vec3(halfW, 0.86f, 0.32f),
                handL = Vec3(-halfW * 0.65f, 0.88f, 0.56f),
                handR = Vec3(halfW * 0.65f, 0.88f, 0.56f),
                hipL = Vec3(-hipW, pelvisY, -0.18f),
                hipR = Vec3(hipW, pelvisY, -0.18f),
                kneeL = Vec3(-hipW, 0.72f, -0.52f),
                kneeR = Vec3(hipW, 0.72f, -0.52f),
                footL = Vec3(-hipW, 0.88f, -0.84f),
                footR = Vec3(hipW, 0.88f, -0.84f),
                phaseLabel = "ISOMETRIC BRACE",
                contraction = 0.65f + 0.35f * pulse
            )
        }
    }
}

private fun DrawScope.draw3DMotionScene(
    rig: Rig3D,
    spec: ExerciseAnimationSpec,
    activeRegions: Set<AnatomyRegion>,
    yawDegrees: Float,
    pitchDegrees: Float
) {
    val w = size.width
    val h = size.height
    if (w <= 2f || h <= 2f) return

    val cx = w * 0.5f
    val cy = h * 0.52f
    val camDist = 4.2f
    val scale = min(h * 0.44f, w * 0.48f) * (camDist / 2.2f)

    val yawRad = (yawDegrees * PI / 180.0).toFloat()
    val pitchRad = (pitchDegrees * PI / 180.0).toFloat()
    val cosY = cos(yawRad)
    val sinY = sin(yawRad)
    val cosP = cos(pitchRad)
    val sinP = sin(pitchRad)

    fun transform(v: Vec3): Vec3 {
        val x1 = v.x * cosY + v.z * sinY
        val z1 = -v.x * sinY + v.z * cosY
        val y2 = v.y * cosP - z1 * sinP
        val z2 = v.y * sinP + z1 * cosP
        return Vec3(x1, y2, z2)
    }

    fun project(v: Vec3): Pair<Offset, Float> {
        val r = transform(v)
        val factor = scale / (camDist - r.z).coerceAtLeast(0.8f)
        return Offset(cx + r.x * factor, cy + r.y * factor) to r.z
    }

    fun radiusAt(worldR: Float, z: Float): Float =
        worldR * (scale / (camDist - z).coerceAtLeast(0.8f))

    // 1. 3D Perspective Studio Floor Grid at y = 0.92
    val floorY = 0.92f
    val gridColor = com.example.ui.theme.StudioPalette.BorderGrid.copy(alpha = 0.45f)
    for (i in -3..3) {
        val t = i * 0.34f
        val (a1, _) = project(Vec3(t, floorY, -1.0f))
        val (b1, _) = project(Vec3(t, floorY, 1.0f))
        drawLine(gridColor, a1, b1, strokeWidth = 1f)

        val (a2, _) = project(Vec3(-1.02f, floorY, t))
        val (b2, _) = project(Vec3(1.02f, floorY, t))
        drawLine(gridColor, a2, b2, strokeWidth = 1f)
    }

    // Ground drop shadow under pelvis
    val (shadowCenter, _) = project(Vec3(rig.pelvis.x, floorY, rig.pelvis.z))
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(com.example.ui.theme.PureOledBlack.copy(alpha = 0.72f), Color.Transparent),
            center = shadowCenter,
            radius = w * 0.24f
        ),
        topLeft = Offset(shadowCenter.x - w * 0.22f, shadowCenter.y - h * 0.04f),
        size = Size(w * 0.44f, h * 0.08f)
    )

    // 2. Build depth-sorted 3D volumetric primitives (body + equipment)
    val primitives = ArrayList<Primitive3D>(36)

    val neutralDark = com.example.ui.theme.StudioPalette.MannequinNeutralDark
    val neutralMid = com.example.ui.theme.StudioPalette.MannequinNeutralMid
    val neutralLit = com.example.ui.theme.StudioPalette.StageNeutralLit

    val activeDark = com.example.ui.theme.StudioPalette.EmberActiveDark
    val activeMid = lerp(com.example.ui.theme.StudioPalette.EmberActiveMid, com.example.ui.theme.StudioPalette.EmberPeakHot, rig.contraction)
    val activeLit = com.example.ui.theme.StudioPalette.EmberActiveLit

    fun addLimb(a: Vec3, b: Vec3, worldR: Float, region: AnatomyRegion) {
        val (pa, za) = project(a)
        val (pb, zb) = project(b)
        val avgZ = (za + zb) * 0.5f
        val glow = region != AnatomyRegion.NEUTRAL && region in activeRegions
        primitives.add(
            Primitive3D.Capsule(
                a = pa,
                b = pb,
                radiusPx = radiusAt(worldR, avgZ),
                baseDark = if (glow) activeDark else neutralDark,
                baseMid = if (glow) activeMid else neutralMid,
                baseLit = if (glow) activeLit else neutralLit,
                isGlowing = glow,
                depth = avgZ
            )
        )
    }

    fun addJoint(c: Vec3, worldR: Float, region: AnatomyRegion) {
        val (pc, zc) = project(c)
        val glow = region != AnatomyRegion.NEUTRAL && region in activeRegions
        primitives.add(
            Primitive3D.Sphere(
                center = pc,
                radiusPx = radiusAt(worldR, zc),
                baseDark = if (glow) activeDark else neutralDark,
                baseMid = if (glow) activeMid else neutralMid,
                baseLit = if (glow) activeLit else neutralLit,
                isGlowing = glow,
                depth = zc
            )
        )
    }

    fun addBar(a: Vec3, b: Vec3, widthR: Float, color: Color, hi: Color) {
        val (pa, za) = project(a)
        val (pb, zb) = project(b)
        val avgZ = (za + zb) * 0.5f
        primitives.add(
            Primitive3D.Bar(pa, pb, radiusAt(widthR, avgZ), color, hi, avgZ)
        )
    }

    // Torso core & chest / back
    val upperTorsoRegion = when {
        AnatomyRegion.CHEST in activeRegions -> AnatomyRegion.CHEST
        AnatomyRegion.LATS in activeRegions -> AnatomyRegion.LATS
        AnatomyRegion.UPPER_BACK in activeRegions -> AnatomyRegion.UPPER_BACK
        else -> AnatomyRegion.NEUTRAL
    }
    val lowerTorsoRegion = if (AnatomyRegion.CORE in activeRegions) AnatomyRegion.CORE else AnatomyRegion.NEUTRAL
    val upperArmRegion = when {
        AnatomyRegion.BICEPS in activeRegions -> AnatomyRegion.BICEPS
        AnatomyRegion.TRICEPS in activeRegions -> AnatomyRegion.TRICEPS
        else -> AnatomyRegion.NEUTRAL
    }
    val thighRegion = when {
        AnatomyRegion.QUADS in activeRegions -> AnatomyRegion.QUADS
        AnatomyRegion.HAMSTRINGS in activeRegions -> AnatomyRegion.HAMSTRINGS
        else -> AnatomyRegion.NEUTRAL
    }

    // Pelvis & Glutes
    addJoint(rig.pelvis, 0.145f, if (AnatomyRegion.GLUTES in activeRegions) AnatomyRegion.GLUTES else AnatomyRegion.NEUTRAL)
    // Lower & Upper Torso
    val midTorso = (rig.chest + rig.pelvis) * 0.5f
    addLimb(rig.pelvis, midTorso, 0.135f, lowerTorsoRegion)
    addLimb(midTorso, rig.chest, 0.165f, upperTorsoRegion)
    // Neck & Head
    addLimb(rig.chest, rig.neck, 0.062f, AnatomyRegion.NEUTRAL)
    addJoint(rig.head, 0.105f, AnatomyRegion.NEUTRAL)
    // Deltoid shoulders
    addJoint(rig.shoulderL, 0.082f, AnatomyRegion.SHOULDERS)
    addJoint(rig.shoulderR, 0.082f, AnatomyRegion.SHOULDERS)
    // Upper arms + Forearms
    addLimb(rig.shoulderL, rig.elbowL, 0.056f, upperArmRegion)
    addLimb(rig.shoulderR, rig.elbowR, 0.056f, upperArmRegion)
    addLimb(rig.elbowL, rig.handL, 0.044f, AnatomyRegion.FOREARMS)
    addLimb(rig.elbowR, rig.handR, 0.044f, AnatomyRegion.FOREARMS)
    // Legs
    addLimb(rig.hipL, rig.kneeL, 0.082f, thighRegion)
    addLimb(rig.hipR, rig.kneeR, 0.082f, thighRegion)
    addJoint(rig.kneeL, 0.056f, AnatomyRegion.NEUTRAL)
    addJoint(rig.kneeR, 0.056f, AnatomyRegion.NEUTRAL)
    addLimb(rig.kneeL, rig.footL, 0.055f, AnatomyRegion.CALVES)
    addLimb(rig.kneeR, rig.footR, 0.055f, AnatomyRegion.CALVES)

    // 3D Equipment Props synced to hands / frame
    val steelColor = com.example.ui.theme.StudioPalette.StageSteelCore
    val steelHi = com.example.ui.theme.StudioPalette.StageSteelHi
    val plateDark = com.example.ui.theme.StudioPalette.StagePlateDark
    val plateMid = com.example.ui.theme.StudioPalette.MannequinRim
    val plateLit = com.example.ui.theme.StudioPalette.StagePlateLit

    when (spec.equipmentType) {
        ExerciseEquipmentType.BARBELL, ExerciseEquipmentType.FLAT_BENCH -> {
            val barDir = (rig.handR - rig.handL).normalized()
            val barLeft = rig.handL - barDir * 0.34f
            val barRight = rig.handR + barDir * 0.34f
            addBar(barLeft, barRight, 0.022f, steelColor, steelHi)
            // 3D weight plates on ends
            val (pl, zl) = project(barLeft + barDir * 0.06f)
            val (pr, zr) = project(barRight - barDir * 0.06f)
            primitives.add(Primitive3D.Sphere(pl, radiusAt(0.11f, zl), plateDark, plateMid, plateLit, false, zl))
            primitives.add(Primitive3D.Sphere(pr, radiusAt(0.11f, zr), plateDark, plateMid, plateLit, false, zr))
            if (spec.equipmentType == ExerciseEquipmentType.FLAT_BENCH) {
                addBar(
                    Vec3(0f, 0.44f, -0.52f),
                    Vec3(0f, 0.44f, 0.48f),
                    0.09f,
                    com.example.ui.theme.StudioPalette.StageBenchDark,
                    com.example.ui.theme.StudioPalette.StageBenchLit
                )
            }
        }
        ExerciseEquipmentType.DUMBBELLS, ExerciseEquipmentType.KETTLEBELL -> {
            for (hand in listOf(rig.handL, rig.handR)) {
                val (ph, zh) = project(hand)
                primitives.add(
                    Primitive3D.Sphere(
                        ph,
                        radiusAt(0.068f, zh),
                        plateDark,
                        plateMid,
                        com.example.ui.theme.StudioPalette.StageDumbbellLit,
                        false,
                        zh
                    )
                )
            }
        }
        ExerciseEquipmentType.PULL_UP_BAR -> {
            val barY = -0.84f
            addBar(Vec3(-0.62f, barY, 0.02f), Vec3(0.62f, barY, 0.02f), 0.024f, steelColor, steelHi)
        }
        ExerciseEquipmentType.DIP_BARS -> {
            addBar(Vec3(-0.30f, 0.08f, -0.35f), Vec3(-0.30f, 0.08f, 0.35f), 0.024f, steelColor, steelHi)
            addBar(Vec3(0.30f, 0.08f, -0.35f), Vec3(0.30f, 0.08f, 0.35f), 0.024f, steelColor, steelHi)
        }
        ExerciseEquipmentType.CABLE_MACHINE -> {
            val anchor = Vec3(0f, -0.92f, 0.25f)
            addBar(anchor, rig.handL, 0.010f, com.example.ui.theme.StudioPalette.MannequinSteel, com.example.ui.theme.StudioPalette.StageCableLit)
            addBar(anchor, rig.handR, 0.010f, com.example.ui.theme.StudioPalette.MannequinSteel, com.example.ui.theme.StudioPalette.StageCableLit)
        }
        else -> Unit
    }

    // Painter's algorithm Z-sort
    primitives.sortBy { it.depth }

    for (p in primitives) {
        when (p) {
            is Primitive3D.Bar -> {
                drawLine(p.color, p.a, p.b, strokeWidth = p.widthPx * 2f, cap = StrokeCap.Round)
                drawLine(
                    p.highlightColor.copy(alpha = 0.55f),
                    p.a - Offset(0f, p.widthPx * 0.28f),
                    p.b - Offset(0f, p.widthPx * 0.28f),
                    strokeWidth = max(1.2f, p.widthPx * 0.55f),
                    cap = StrokeCap.Round
                )
            }
            is Primitive3D.Capsule -> {
                if (p.isGlowing) {
                    drawLine(
                        color = com.example.ui.theme.CrimsonAccent.copy(alpha = 0.20f),
                        start = p.a,
                        end = p.b,
                        strokeWidth = p.radiusPx * 2.8f,
                        cap = StrokeCap.Round
                    )
                }
                // Cylindrical 3D shading via perpendicular gradient
                val dx = p.b.x - p.a.x
                val dy = p.b.y - p.a.y
                val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                val nx = -dy / len
                val ny = dx / len
                val mid = Offset((p.a.x + p.b.x) * 0.5f, (p.a.y + p.b.y) * 0.5f)
                val brush = Brush.linearGradient(
                    colors = listOf(p.baseLit, p.baseMid, p.baseDark),
                    start = Offset(mid.x - nx * p.radiusPx, mid.y - ny * p.radiusPx),
                    end = Offset(mid.x + nx * p.radiusPx, mid.y + ny * p.radiusPx)
                )
                drawLine(brush = brush, start = p.a, end = p.b, strokeWidth = p.radiusPx * 2f, cap = StrokeCap.Round)
            }
            is Primitive3D.Sphere -> {
                if (p.isGlowing) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(com.example.ui.theme.CrimsonAccent.copy(alpha = 0.26f), Color.Transparent),
                            center = p.center,
                            radius = p.radiusPx * 1.9f
                        ),
                        radius = p.radiusPx * 1.9f,
                        center = p.center
                    )
                }
                val lightCenter = Offset(p.center.x - p.radiusPx * 0.34f, p.center.y - p.radiusPx * 0.34f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(p.baseLit, p.baseMid, p.baseDark),
                        center = lightCenter,
                        radius = p.radiusPx * 1.45f
                    ),
                    radius = p.radiusPx,
                    center = p.center
                )
            }
        }
    }
}
