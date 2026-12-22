package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExerciseAnimationSpec
import com.example.data.ExerciseAnimationSpecs
import com.example.data.ExerciseGuidance
import com.example.data.ExerciseVariation
import com.example.data.WorkoutConstraints
import com.example.data.WorkoutExerciseGuide
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Rebuilt Full-Screen OLED 3D Exercise Detail Studio:
 * - Segmented 3D Mode Switcher:
 *   1. `3D Anatomy`: Interactive 360° rotatable sculpted 3D anatomical mannequin with glowing primary/secondary muscles.
 *   2. `3D Motion`: Orbitable 3D-projected volumetric exercise form player with Play/Pause + 1x/0.5x Slow-Mo controls.
 * - MET Burn Rate telemetry, strict Max 5 Sets stepper, concise Execution Cues, Mistake to Avoid, and Variation Swaps.
 */
@Composable
fun ExerciseDetailScreen(
    target: HowToDoTarget,
    bodyWeightKg: Double = WorkoutConstraints.DEFAULT_BODY_WEIGHT_KG,
    isPro: Boolean,
    backLabel: String = "Library",
    onBack: () -> Unit,
    onOpenPaywall: (String?) -> Unit,
    onSwapSplitExercise: ((dayNumber: Int, exerciseIndex: Int) -> Unit)? = null,
    onStartAndLog: (WorkoutExerciseGuide, ExerciseVariation, Int) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    BackHandler(onBack = onBack)

    var selectedVariation by remember(target) { mutableStateOf(target.initialVariation) }
    var studioMode by remember(target) { mutableStateOf("2D Tutorial") }
    var isPlaying by remember(target) { mutableStateOf(true) }
    var tempoMultiplier by remember(target) { mutableFloatStateOf(1f) }
    var selectedSets by remember(target, selectedVariation) {
        mutableIntStateOf(
            target.guide.defaultSets.coerceIn(
                WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                WorkoutConstraints.MAX_SETS_PER_EXERCISE
            )
        )
    }

    val isCustom = target.customExercise != null
    val spec: ExerciseAnimationSpec = remember(target, selectedVariation) {
        if (target.customExercise != null) {
            ExerciseAnimationSpecs.specForCustom(target.customExercise)
        } else {
            ExerciseAnimationSpecs.specFor(target.guide, selectedVariation)
        }
    }
    val metValue = remember(spec, selectedVariation.fullName, isCustom) {
        ExerciseAnimationSpecs.metFor(spec, selectedVariation.fullName, isCustom)
    }
    val safeBodyWeight = bodyWeightKg.coerceIn(
        WorkoutConstraints.MIN_BODY_WEIGHT_KG,
        WorkoutConstraints.MAX_BODY_WEIGHT_KG
    )
    val estimatedTenMinKcal = remember(metValue, safeBodyWeight) {
        (metValue * safeBodyWeight * (10.0 / 60.0)).roundToInt().coerceAtLeast(10)
    }

    val guidance: ExerciseGuidance = remember(target, selectedVariation) {
        val custom = target.customExercise
        if (custom != null) {
            val baseCues = custom.cues.filter { it.isNotBlank() }
            val fallback = ExerciseAnimationSpecs.guidanceFor(target.guide, selectedVariation)
            ExerciseGuidance(
                cues = (baseCues + fallback.cues).distinct().take(3),
                mistakeToAvoid = custom.mistakeToAvoid.ifBlank { fallback.mistakeToAvoid }
            )
        } else {
            ExerciseAnimationSpecs.guidanceFor(target.guide, selectedVariation)
        }
    }

    val activePrimary = selectedVariation.primaryOverride ?: target.guide.primaryMuscles
    val activeSecondary = selectedVariation.secondaryOverride ?: target.guide.secondaryMuscles
    val primaryRegions = remember(activePrimary) { muscleGroupsToRegions(activePrimary) }
    val secondaryRegions = remember(activeSecondary) { muscleGroupsToRegions(activeSecondary) }
    val defaultYaw = remember(activePrimary) { defaultYawForMuscles(activePrimary) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exercise_detail_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        IosLargeTitleHeader(
            title = selectedVariation.fullName,
            backLabel = backLabel,
            onBack = {
                haptics.tap()
                onBack()
            }
        )

        // 1. STUDIO MODE SWITCHER (2D Tutorial* <-> 3D Anatomy)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(com.example.ui.theme.StudioPalette.StageSurfaceAlt)
                .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderStage), RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("2D Tutorial", "3D Anatomy").forEach { mode ->
                val chosen = studioMode == mode
                Surface(
                    onClick = {
                        haptics.select()
                        studioMode = mode
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (chosen) AnatomicalCrimson else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("detail_mode_${mode.lowercase().replace(" ", "_")}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp)) {
                        Text(
                            text = mode,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (chosen) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextMutedCool
                        )
                    }
                }
            }
        }

        // 2. AUTO-PLAYING 1.85S 2D TUTORIAL STAGE OR 360° 3D ANATOMY STUDIO
        if (studioMode == "2D Tutorial") {
            Exercise2DAnimation(
                spec = spec,
                exerciseName = selectedVariation.fullName,
                isCustom = isCustom,
                isPlaying = isPlaying,
                tempoMultiplier = tempoMultiplier,
                compact = false,
                showPhaseBadge = true,
                showMuscleBadge = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(256.dp)
                    .testTag("detail_2d_animation_stage")
            )

            Exercise2DPlaybackControls(
                isPlaying = isPlaying,
                tempoMultiplier = tempoMultiplier,
                onTogglePlay = { isPlaying = !isPlaying },
                onSelectTempo = { tempoMultiplier = it },
                testTagPrefix = "detail_anim"
            )
        } else {
            Interactive3DAnatomyViewer(
                primaryRegions = primaryRegions,
                secondaryRegions = secondaryRegions,
                targetYawDegrees = defaultYaw,
                titleBadge = "3D Object · Drag 360°",
                secondaryLegend = "Secondary",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
                    .testTag("detail_3d_anatomy_stage")
            )
        }

        // 3. TARGET MUSCLE BREAKDOWN PILLS (Primary & Secondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            activePrimary.forEach { muscle ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AnatomicalCrimson.copy(alpha = 0.16f))
                        .border(BorderStroke(1.dp, AnatomicalCrimson.copy(alpha = 0.65f)), RoundedCornerShape(999.dp))
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Primary · ${muscle.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = com.example.ui.theme.StudioPalette.MannequinCrimsonSoft
                    )
                }
            }
            activeSecondary.forEach { muscle ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(com.example.ui.theme.StudioPalette.StageSlatePill)
                        .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderOutline), RoundedCornerShape(999.dp))
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Secondary · ${muscle.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = com.example.ui.theme.StudioPalette.TextMutedLight
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(vc.surfaceField)
                    .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(999.dp))
                    .padding(horizontal = 11.dp, vertical = 5.dp)
                    .testTag("detail_equipment_chip")
            ) {
                Text(
                    text = "Equipment · ${spec.equipmentType.label}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = vc.foreground
                )
            }
        }

        // 4. MET BURN RATE & EQUIPMENT TELEMETRY CARD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AnatomicalCardSurface)
                .border(BorderStroke(1.dp, AnatomicalCardBorder), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AnatomicalCrimson.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = "MET burn rate",
                        tint = AnatomicalCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", metValue)} MET BURN RATE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = com.example.ui.theme.ObsidianForeground,
                        modifier = Modifier.testTag("detail_met_burn_rate")
                    )
                    Text(
                        text = "~$estimatedTenMinKcal kcal / 10 min · ${spec.equipmentType.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = com.example.ui.theme.StudioPalette.TextMutedSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 5. MAX 5 SETS SELECTOR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AnatomicalCardSurface)
                .border(BorderStroke(1.dp, AnatomicalCardBorder), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            SetCountStepperRow(
                setsCount = selectedSets,
                minSets = WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                maxSets = WorkoutConstraints.MAX_SETS_PER_EXERCISE,
                onSetsChange = { selectedSets = it },
                label = "Planned Sets (Max ${WorkoutConstraints.MAX_SETS_PER_EXERCISE})",
                testTagPrefix = "detail_sets"
            )
        }

        // 6. CONCISE BULLETED EXECUTION CUES
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AnatomicalCardSurface)
                .border(BorderStroke(1.dp, AnatomicalCardBorder), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "EXECUTION CUES",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = com.example.ui.theme.StudioPalette.TextMutedSoft
            )

            guidance.cues.take(3).forEachIndexed { idx, cue ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(AnatomicalCrimson.copy(alpha = 0.16f))
                            .border(BorderStroke(0.75.dp, AnatomicalCrimson.copy(alpha = 0.45f)), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d", idx + 1),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = com.example.ui.theme.StudioPalette.MannequinCrimsonSoft
                        )
                    }
                    Text(
                        text = cue,
                        style = MaterialTheme.typography.bodyMedium,
                        color = com.example.ui.theme.ObsidianForeground,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(com.example.ui.theme.StudioPalette.StageCrimsonTint)
                    .border(BorderStroke(1.dp, AnatomicalCrimson.copy(alpha = 0.35f)), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = "Form caution",
                    tint = AnatomicalCrimson,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Avoid: ${guidance.mistakeToAvoid}",
                    style = MaterialTheme.typography.bodySmall,
                    color = com.example.ui.theme.StudioPalette.TextLight,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7. VARIATION SWAPS
        if (target.guide.variations.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "VARIATIONS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = vc.muted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    target.guide.variations.forEach { variant ->
                        val isAdvancedLocked = variant.difficulty.equals("Advanced", ignoreCase = true) && !isPro
                        val chosen = variant.id == selectedVariation.id
                        Surface(
                            onClick = {
                                if (isAdvancedLocked) {
                                    haptics.tap()
                                    onOpenPaywall("Advanced Exercise Variations")
                                } else {
                                    haptics.select()
                                    selectedVariation = variant
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (chosen) AnatomicalCrimson.copy(alpha = 0.18f) else AnatomicalCardSurface,
                            border = BorderStroke(1.dp, if (chosen) AnatomicalCrimson else AnatomicalCardBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("howto_var_${variant.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isAdvancedLocked) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Pro variation",
                                        tint = vc.amber,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = variant.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (chosen) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextMutedSoft,
                                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // 8. ACTION BAR: Swap (if from Split) + Start & Log
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (target.splitDayNumber != null && target.splitExerciseIndex != null && target.splitSwapOption.isNotBlank() && onSwapSplitExercise != null) {
                IosSecondaryButton(
                    text = "Swap",
                    icon = Icons.Filled.SwapHoriz,
                    onClick = {
                        haptics.select()
                        onSwapSplitExercise(target.splitDayNumber, target.splitExerciseIndex)
                        onBack()
                    },
                    modifier = Modifier
                        .weight(0.75f)
                        .heightIn(min = 52.dp)
                        .testTag("howto_swap_split_button")
                )
            }
            PrimaryAccentButton(
                text = "Start & Log ($selectedSets ${if (selectedSets == 1) "Set" else "Sets"})",
                icon = Icons.Filled.PlayArrow,
                onClick = {
                    haptics.select()
                    onStartAndLog(target.guide, selectedVariation, selectedSets)
                },
                modifier = Modifier
                    .weight(1.25f)
                    .testTag("howto_start_log_button")
            )
        }
    }
}
