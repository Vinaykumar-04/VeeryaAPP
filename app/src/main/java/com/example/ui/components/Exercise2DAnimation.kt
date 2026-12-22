package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExerciseAnimationSpec
import com.example.data.ExerciseAnimationSpecs
import com.example.data.MovementArchetype
import com.example.ui.haptics.LocalVeeryaHaptics

/**
 * Modular, 100% offline 60fps 2D anatomical form animation component for Veerya Charya.
 *
 * Strictly renders on a solid #080808 OLED card with a 1dp #1F1F1F border, featuring a
 * minimalist dark-graphite athlete silhouette (#2C2C2E), steel equipment (#52525B),
 * dynamically pulsing #E50914 primary muscle activation, and directional motion arrows.
 *
 * Uses [withFrameNanos] so toggling [isPlaying] or switching [tempoMultiplier]
 * (1.0x Normal vs. 0.5x Slow-Mo Form Check) happens smoothly in-place without jumping frames.
 */
@Composable
fun Exercise2DAnimation(
    spec: ExerciseAnimationSpec,
    exerciseName: String = "",
    isCustom: Boolean = false,
    isPlaying: Boolean = true,
    tempoMultiplier: Float = 1f,
    compact: Boolean = false,
    showPhaseBadge: Boolean = !compact,
    showMuscleBadge: Boolean = !compact,
    modifier: Modifier = Modifier
) {
    val archetype: MovementArchetype = remember(spec, isCustom, exerciseName) {
        ExerciseAnimationSpecs.archetypeFor(
            spec = spec,
            isCustom = isCustom,
            exerciseName = exerciseName
        )
    }

    var rawPhase by remember(archetype, spec.limbTrajectory) { mutableFloatStateOf(0.18f) }

    LaunchedEffect(isPlaying, tempoMultiplier, archetype) {
        if (!isPlaying) return@LaunchedEffect
        val safeTempo = tempoMultiplier.coerceIn(0.25f, 2.0f)
        val cycleDurationSec = if (archetype == MovementArchetype.CARDIO_STRIDE) {
            1.10f / safeTempo
        } else {
            1.85f / safeTempo
        }
        var lastFrameNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastFrameNs != 0L) {
                    val deltaSec = ((frameNs - lastFrameNs).coerceIn(0L, 64_000_000L)) / 1_000_000_000f
                    rawPhase = (rawPhase + deltaSec / cycleDurationSec) % 1f
                }
                lastFrameNs = frameNs
            }
        }
    }

    val kinematics = evaluateRepKinematics(
        phase = rawPhase,
        isIsometric = spec.isIsometric && archetype == MovementArchetype.CORE_FLEXION
    )

    val cornerShape = RoundedCornerShape(if (compact) 12.dp else 18.dp)

    Box(
        modifier = modifier
            .clip(cornerShape)
            .background(AnatomicalCardSurface)
            .border(BorderStroke(1.dp, AnatomicalCardBorder), cornerShape)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compact) 3.dp else 8.dp)
        ) {
            drawAnatomicalArchetype(
                archetype = archetype,
                spec = spec,
                kin = kinematics,
                rawPhase = rawPhase,
                compact = compact
            )
        }

        if (showPhaseBadge) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(com.example.ui.theme.StudioPalette.StageObsidian.copy(alpha = 0.84f))
                    .border(BorderStroke(1.dp, AnatomicalCardBorder), RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (!isPlaying) com.example.ui.theme.StudioPalette.TextMutedZinc
                            else if (kinematics.isConcentric) AnatomicalCrimsonPeak
                            else AnatomicalCrimson
                        )
                )
                Text(
                    text = if (isPlaying) kinematics.phaseLabel else "PAUSED",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.example.ui.theme.ObsidianForeground
                )
            }
        }

        if (showMuscleBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(AnatomicalCrimson.copy(alpha = 0.16f))
                    .border(BorderStroke(1.dp, AnatomicalCrimson.copy(alpha = 0.65f)), RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = spec.primaryMuscleZone.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.example.ui.theme.StudioPalette.MannequinCrimsonBright
                )
            }
        }

        if (!compact) {
            val eqLabel = buildString {
                append(spec.equipmentType.label)
                spec.secondaryEquipment?.let { sec ->
                    if (sec != spec.equipmentType) {
                        append(" · ")
                        append(sec.label)
                    }
                }
            }.uppercase()
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(com.example.ui.theme.StudioPalette.StageObsidian.copy(alpha = 0.84f))
                    .border(BorderStroke(1.dp, AnatomicalCardBorder), RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = eqLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.example.ui.theme.StudioPalette.TextSilver
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(com.example.ui.theme.StudioPalette.StageObsidian.copy(alpha = 0.84f))
                    .border(BorderStroke(1.dp, AnatomicalCardBorder), RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (tempoMultiplier < 0.75f) "0.5× SLOW-MO" else "1× · 1.8S LOOP",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = com.example.ui.theme.StudioPalette.TextMutedSoft
                )
            }
        }
    }
}

/**
 * Minimal, distraction-free Play/Pause + Tempo Selector (1x Normal / 0.5x Slow-Mo Form Check)
 * control strip positioned directly beneath the Exercise2DAnimation stage.
 */
@Composable
fun Exercise2DPlaybackControls(
    isPlaying: Boolean,
    tempoMultiplier: Float,
    onTogglePlay: () -> Unit,
    onSelectTempo: (Float) -> Unit,
    testTagPrefix: String = "exercise_anim",
    modifier: Modifier = Modifier
) {
    val haptics = LocalVeeryaHaptics.current
    val isSlowMo = tempoMultiplier < 0.75f

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Play / Pause Toggle
        Surface(
            onClick = {
                haptics.tap()
                onTogglePlay()
            },
            shape = RoundedCornerShape(12.dp),
            color = AnatomicalCardSurface,
            border = BorderStroke(1.dp, if (isPlaying) AnatomicalCardBorder else AnatomicalCrimson),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .testTag("${testTagPrefix}_play_pause")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pause demonstration" else "Play demonstration",
                    tint = if (isPlaying) com.example.ui.theme.ObsidianForeground else AnatomicalCrimson,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isPlaying) "Pause" else "Play",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = com.example.ui.theme.ObsidianForeground
                )
            }
        }

        // Tempo Selector: 1x Normal vs 0.5x Slow-Mo Form Check
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(AnatomicalCardSurface)
                .border(BorderStroke(1.dp, AnatomicalCardBorder), RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    if (isSlowMo) {
                        haptics.select()
                        onSelectTempo(1f)
                    }
                },
                shape = RoundedCornerShape(9.dp),
                color = if (!isSlowMo) AnatomicalCrimson else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .testTag("${testTagPrefix}_tempo_1x")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                    Text(
                        text = "1x Normal",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (!isSlowMo) FontWeight.Bold else FontWeight.Medium,
                        color = if (!isSlowMo) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextMutedSoft
                    )
                }
            }

            Surface(
                onClick = {
                    if (!isSlowMo) {
                        haptics.select()
                        onSelectTempo(0.5f)
                    }
                },
                shape = RoundedCornerShape(9.dp),
                color = if (isSlowMo) AnatomicalCrimson else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .testTag("${testTagPrefix}_tempo_05x")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        tint = if (isSlowMo) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextMutedSoft,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = " 0.5x Slow-Mo",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSlowMo) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSlowMo) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextMutedSoft
                    )
                }
            }
        }
    }
}
