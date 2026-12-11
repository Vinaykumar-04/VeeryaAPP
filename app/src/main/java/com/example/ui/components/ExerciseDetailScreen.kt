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
 * Full-screen, distraction-free OLED Exercise Detail view with top-left Back navigation,
 * large interactive 2D anatomical form animation stage, Play/Pause + 1x/0.5x Slow-Mo controls,
 * MET Burn Rate telemetry, Max 5 Sets selector, and concise bulleted Execution Cues.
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

        // 1. LARGE INTERACTIVE 2D ANATOMICAL ANIMATION STAGE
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
                .height(248.dp)
                .testTag("detail_2d_animation_stage")
        )

        // 2. MINIMAL PLAY/PAUSE + TEMPO CONTROLS (1x Normal / 0.5x Slow-Mo Form Check)
        Exercise2DPlaybackControls(
            isPlaying = isPlaying,
            tempoMultiplier = tempoMultiplier,
            onTogglePlay = { isPlaying = !isPlaying },
            onSelectTempo = { tempoMultiplier = it },
            testTagPrefix = "detail_anim"
        )

        // 3. MET BURN RATE & TARGET TELEMETRY CARD (#080808 + 1dp #1F1F1F)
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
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
                        color = Color.White,
                        modifier = Modifier.testTag("detail_met_burn_rate")
                    )
                    Text(
                        text = "~$estimatedTenMinKcal kcal / 10 min · ${spec.equipmentType.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFA1A1AA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(AnatomicalCrimson.copy(alpha = 0.14f))
                    .border(BorderStroke(1.dp, AnatomicalCrimson.copy(alpha = 0.55f)), RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = activePrimary.firstOrNull()?.label ?: target.guide.category,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF4D58)
                )
            }
        }

        // 4. MAX 5 SETS SELECTOR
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

        // 5. CONCISE BULLETED EXECUTION CUES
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
                color = Color(0xFFA1A1AA)
            )

            guidance.cues.take(3).forEach { cue ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(AnatomicalCrimson)
                    )
                    Text(
                        text = cue,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Concise Mistake to Avoid note
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF140B0C))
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
                    color = Color(0xFFE4E4E7),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 6. VARIATION SWAPS (when multiple variations exist)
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
                                    color = if (chosen) Color.White else Color(0xFFA1A1AA),
                                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // 7. ACTION BAR: Swap (if from Split) + Start & Log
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
