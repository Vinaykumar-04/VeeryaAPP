package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomExerciseItem
import com.example.data.ExerciseAnimationSpec
import com.example.data.ExerciseAnimationSpecs
import com.example.data.ExerciseEquipmentType
import com.example.data.ExerciseGuidance
import com.example.data.ExerciseVariation
import com.example.data.MuscleGroup
import com.example.data.TrainingDiscipline
import com.example.data.TrainingIntelligence
import com.example.data.WorkoutCatalog
import com.example.data.WorkoutConstraints
import com.example.data.WorkoutExerciseGuide
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import java.util.Locale
import java.util.UUID

// ═══════════════════════════════════════════════════════════════════════════
// VEERYA 3D EXERCISE LIBRARY (REBUILT FROM SCRATCH)
// Powered by Anatomical3DMeshEngine & Exercise3DMotionStage
// ═══════════════════════════════════════════════════════════════════════════

data class HowToDoTarget(
    val guide: WorkoutExerciseGuide,
    val initialVariation: ExerciseVariation,
    val customExercise: CustomExerciseItem? = null,
    val splitDayNumber: Int? = null,
    val splitExerciseIndex: Int? = null,
    val splitSwapOption: String = ""
)

@Composable
fun HowToDoExerciseSheet(
    target: HowToDoTarget,
    isPro: Boolean,
    onDismiss: () -> Unit,
    onOpenPaywall: (String?) -> Unit,
    onSwapSplitExercise: ((dayNumber: Int, exerciseIndex: Int) -> Unit)? = null,
    onStartAndLog: (WorkoutExerciseGuide, ExerciseVariation) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var selectedVariation by remember(target) { mutableStateOf(target.initialVariation) }
    var isPlaying by remember { mutableStateOf(true) }
    var tempoMultiplier by remember { mutableFloatStateOf(1f) }
    var studioMode by remember { mutableStateOf("2D Tutorial") }

    val spec: ExerciseAnimationSpec = remember(target, selectedVariation) {
        if (target.customExercise != null) {
            ExerciseAnimationSpecs.specForCustom(target.customExercise)
        } else {
            ExerciseAnimationSpecs.specFor(target.guide, selectedVariation)
        }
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
    val targetYaw = remember(activePrimary) { defaultYawForMuscles(activePrimary) }

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = selectedVariation.fullName,
        subtitle = "${spec.equipmentType.label} · ${activePrimary.joinToString(" & ") { it.label }}"
    ) {
        // Mode Switcher (2D Tutorial* vs 3D Anatomy)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(com.example.ui.theme.StudioPalette.StageSurfaceAlt)
                .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderStage), RoundedCornerShape(12.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("2D Tutorial", "3D Anatomy").forEach { mode ->
                val chosen = studioMode == mode
                Surface(
                    onClick = {
                        haptics.select()
                        studioMode = mode
                    },
                    shape = RoundedCornerShape(9.dp),
                    color = if (chosen) com.example.ui.theme.CrimsonAccent else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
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

        Spacer(modifier = Modifier.height(10.dp))

        if (studioMode == "2D Tutorial") {
            Exercise2DAnimation(
                spec = spec,
                exerciseName = selectedVariation.fullName,
                isCustom = target.customExercise != null,
                isPlaying = isPlaying,
                tempoMultiplier = tempoMultiplier,
                compact = false,
                showPhaseBadge = true,
                showMuscleBadge = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .testTag("howto_motion_canvas")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Exercise2DPlaybackControls(
                isPlaying = isPlaying,
                tempoMultiplier = tempoMultiplier,
                onTogglePlay = { isPlaying = !isPlaying },
                onSelectTempo = { tempoMultiplier = it },
                testTagPrefix = "howto_anim"
            )
        } else {
            Interactive3DAnatomyViewer(
                primaryRegions = primaryRegions,
                secondaryRegions = secondaryRegions,
                targetYawDegrees = targetYaw,
                secondaryLegend = "Secondary",
                compactControls = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(234.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            activePrimary.forEach { muscle ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(vc.accentSoft)
                        .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Primary · ${muscle.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.accent
                    )
                }
            }
            activeSecondary.forEach { muscle ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(vc.surfaceField)
                        .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Secondary · ${muscle.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = vc.muted
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(vc.surfaceField)
                    .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Equipment · ${spec.equipmentType.label}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = vc.foreground
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "EXECUTION CUES",
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            guidance.cues.take(3).forEachIndexed { idx, cue ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(vc.surfaceField)
                        .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(vc.accentSoft)
                            .border(BorderStroke(0.75.dp, vc.accent.copy(alpha = 0.35f)), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format(java.util.Locale.US, "%02d", idx + 1),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = vc.accent
                        )
                    }
                    Text(
                        text = cue,
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.foreground,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(vc.amber.copy(alpha = 0.12f))
                .border(BorderStroke(1.dp, vc.amber.copy(alpha = 0.35f)), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = "Mistake to avoid",
                tint = vc.amber,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MISTAKE TO AVOID",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = vc.amber
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = guidance.mistakeToAvoid,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.foreground
                )
            }
        }

        if (target.guide.variations.size > 1) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "VARIATION SWAPS",
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted
            )
            Spacer(modifier = Modifier.height(8.dp))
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
                        color = if (chosen) vc.accentSoft else vc.surfaceField,
                        border = BorderStroke(1.dp, if (chosen) vc.accent else vc.border),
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
                                color = if (chosen) vc.accent else vc.muted,
                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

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
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(0.75f)
                        .heightIn(min = 52.dp)
                        .testTag("howto_swap_split_button")
                )
            }
            PrimaryAccentButton(
                text = "Start & Log",
                icon = Icons.Filled.PlayArrow,
                onClick = {
                    haptics.select()
                    onStartAndLog(target.guide, selectedVariation)
                },
                modifier = Modifier
                    .weight(1.25f)
                    .testTag("howto_start_log_button")
            )
        }
    }
}

private data class Library3DEntry(
    val id: String,
    val title: String,
    val equipmentLabel: String,
    val equipmentType: ExerciseEquipmentType,
    val primaryMuscles: List<MuscleGroup>,
    val secondaryMuscles: List<MuscleGroup>,
    val primaryMuscleLabel: String,
    val difficulty: String,
    val category: String,
    val disciplines: Set<String>,
    val isAdvanced: Boolean,
    val isCustom: Boolean,
    val animationSpec: ExerciseAnimationSpec,
    val metValue: Double,
    val defaultSets: Int,
    val guide: WorkoutExerciseGuide,
    val variation: ExerciseVariation,
    val customItem: CustomExerciseItem? = null
)

@Composable
fun ExerciseLibraryTabContent(
    customExercises: List<CustomExerciseItem>,
    todayLoggedExerciseKeys: Set<String>,
    isPro: Boolean,
    onBack: (() -> Unit)? = null,
    onOpenHowToDo: (HowToDoTarget) -> Unit,
    onQuickMarkDone: (WorkoutExerciseGuide, ExerciseVariation) -> Unit,
    onAddCustomExercise: (CustomExerciseItem) -> Unit,
    onDeleteCustomExercise: (String) -> Unit,
    onOpenPaywall: (String?) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current

    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf("All") }
    var selectedSubMuscle by remember { mutableStateOf<AnatomyRegion?>(null) }
    var studioTargetYaw by remember { mutableFloatStateOf(0f) }
    var show3DStudio by remember { mutableStateOf(true) }
    var selectedFilterChip by remember { mutableStateOf("All") }
    var showAddCustomSheet by remember { mutableStateOf(false) }

    val muscleFilters = remember {
        listOf("All", "Chest", "Back", "Shoulders", "Arms", "Legs", "Core")
    }
    val subFilters = remember {
        listOf("All", "Barbell", "Dumbbells", "Bodyweight", "Cable", "Hypertrophy", "Strength", "Calisthenics", "Custom")
    }

    val allEntries = remember(customExercises) {
        val catalogItems = WorkoutCatalog.EXERCISES.flatMap { guide ->
            guide.variations.map { variation ->
                val spec = ExerciseAnimationSpecs.specFor(guide, variation)
                val primaryMuscles = variation.primaryOverride ?: guide.primaryMuscles
                val secondaryMuscles = variation.secondaryOverride ?: guide.secondaryMuscles
                val disciplines = buildSet {
                    if (spec.equipmentType in setOf(
                            ExerciseEquipmentType.BODYWEIGHT,
                            ExerciseEquipmentType.PULL_UP_BAR,
                            ExerciseEquipmentType.DIP_BARS,
                            ExerciseEquipmentType.FLOOR_MAT
                        )
                    ) add("Calisthenics")
                    if (spec.equipmentType in setOf(
                            ExerciseEquipmentType.BARBELL,
                            ExerciseEquipmentType.FLAT_BENCH,
                            ExerciseEquipmentType.KETTLEBELL
                        )
                    ) add("Strength")
                    add("Hypertrophy")
                }
                Library3DEntry(
                    id = variation.id,
                    title = variation.fullName,
                    equipmentLabel = spec.equipmentType.label,
                    equipmentType = spec.equipmentType,
                    primaryMuscles = primaryMuscles,
                    secondaryMuscles = secondaryMuscles,
                    primaryMuscleLabel = primaryMuscles.firstOrNull()?.label ?: guide.category,
                    difficulty = variation.difficulty,
                    category = guide.category,
                    disciplines = disciplines,
                    isAdvanced = variation.difficulty.equals("Advanced", ignoreCase = true),
                    isCustom = false,
                    animationSpec = spec,
                    metValue = ExerciseAnimationSpecs.metFor(spec, variation.fullName, isCustom = false),
                    defaultSets = guide.defaultSets.coerceIn(
                        WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                        WorkoutConstraints.MAX_SETS_PER_EXERCISE
                    ),
                    guide = guide,
                    variation = variation
                )
            }
        }
        val customItems = customExercises.mapNotNull { item ->
            val guide = ExerciseAnimationSpecs.customToGuide(item)
            val variation = guide.variations.firstOrNull() ?: return@mapNotNull null
            val customSpec = ExerciseAnimationSpecs.specForCustom(item)
            val parsedPrimary = ExerciseAnimationSpecs.parseMuscle(item.primaryMuscle)
            val parsedEquipment = ExerciseAnimationSpecs.parseEquipment(item.equipmentType)
            val discTag = when (item.discipline) {
                TrainingDiscipline.STRENGTH -> "Strength"
                TrainingDiscipline.CALISTHENICS -> "Calisthenics"
                else -> "Hypertrophy"
            }
            Library3DEntry(
                id = "custom_${item.id}",
                title = item.name,
                equipmentLabel = parsedEquipment.label,
                equipmentType = parsedEquipment,
                primaryMuscles = listOf(parsedPrimary),
                secondaryMuscles = emptyList(),
                primaryMuscleLabel = parsedPrimary.label,
                difficulty = "Custom",
                category = guide.category,
                disciplines = setOf("Custom", discTag),
                isAdvanced = false,
                isCustom = true,
                animationSpec = customSpec,
                metValue = ExerciseAnimationSpecs.metFor(customSpec, item.name, isCustom = true),
                defaultSets = item.defaultSets.coerceIn(
                    WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                    WorkoutConstraints.MAX_SETS_PER_EXERCISE
                ),
                guide = guide,
                variation = variation,
                customItem = item
            )
        }
        customItems + catalogItems
    }

    val filteredEntries = remember(allEntries, searchQuery, selectedMuscle, selectedSubMuscle, selectedFilterChip) {
        val q = searchQuery.trim().lowercase()
        allEntries.filter { entry ->
            val matchesQuery = q.isEmpty() ||
                entry.title.lowercase().contains(q) ||
                entry.equipmentLabel.lowercase().contains(q) ||
                entry.primaryMuscleLabel.lowercase().contains(q)

            val matchesMuscle = if (selectedSubMuscle != null) {
                matchesSubMuscleRegion(entry, selectedSubMuscle!!)
            } else {
                when (selectedMuscle) {
                    "All" -> true
                    "Chest" -> entry.primaryMuscleLabel == "Chest"
                    "Back" -> entry.primaryMuscleLabel in setOf("Lats", "Upper Back")
                    "Shoulders" -> entry.primaryMuscleLabel == "Shoulders"
                    "Legs" -> entry.primaryMuscleLabel in setOf("Quads", "Hamstrings", "Glutes", "Calves")
                    "Arms" -> entry.primaryMuscleLabel in setOf("Biceps", "Triceps")
                    "Core" -> entry.primaryMuscleLabel == "Core"
                    else -> true
                }
            }

            val matchesSub = when (selectedFilterChip) {
                "All" -> true
                "Barbell" -> entry.equipmentType == ExerciseEquipmentType.BARBELL || entry.equipmentType == ExerciseEquipmentType.FLAT_BENCH
                "Dumbbells" -> entry.equipmentType == ExerciseEquipmentType.DUMBBELLS || entry.equipmentType == ExerciseEquipmentType.KETTLEBELL
                "Bodyweight" -> entry.equipmentType in setOf(
                    ExerciseEquipmentType.BODYWEIGHT,
                    ExerciseEquipmentType.PULL_UP_BAR,
                    ExerciseEquipmentType.DIP_BARS,
                    ExerciseEquipmentType.FLOOR_MAT
                )
                "Cable" -> entry.equipmentType == ExerciseEquipmentType.CABLE_MACHINE
                else -> selectedFilterChip in entry.disciplines
            }
            matchesQuery && matchesMuscle && matchesSub
        }
    }

    val activeSubRegionsList = remember(selectedMuscle) { subRegionsForCategory(selectedMuscle) }
    val selectedStudioPrimaryRegions = remember(selectedMuscle, selectedSubMuscle) {
        selectedSubMuscle?.let { setOf(it) } ?: filterCategoryToRegions(selectedMuscle)
    }
    val selectedStudioSecondaryRegions = remember(selectedMuscle, selectedSubMuscle) {
        val activeSub = selectedSubMuscle ?: return@remember emptySet()
        filterCategoryToRegions(selectedMuscle) - activeSub
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exercise_library_tab_content"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header with Top-Left Back Button + 360° 3D Studio Toggle
        if (onBack != null) {
            IosLargeTitleHeader(
                title = "Exercise Library",
                backLabel = "Train",
                onBack = {
                    haptics.tap()
                    onBack()
                },
                trailing = {
                    Surface(
                        onClick = {
                            haptics.select()
                            show3DStudio = !show3DStudio
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (show3DStudio) com.example.ui.theme.CrimsonAccent else com.example.ui.theme.StudioPalette.StageSlatePill,
                        border = BorderStroke(
                            1.dp,
                            if (show3DStudio) com.example.ui.theme.StudioPalette.MannequinCrimsonBright else com.example.ui.theme.StudioPalette.StageFootDark
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("library_toggle_3d_studio")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Toggle interactive 3D anatomy viewer",
                                tint = com.example.ui.theme.ObsidianForeground,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "3D View",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = com.example.ui.theme.ObsidianForeground
                            )
                        }
                    }
                }
            )
        }

        // 2. REFERENCE-FAITHFUL 3D ANATOMICAL MUSCLE SELECTOR STRIP
        AnatomicalMuscleFilterRow(
            muscles = muscleFilters,
            selectedMuscle = selectedMuscle,
            onSelectMuscle = { picked ->
                selectedMuscle = picked
                selectedSubMuscle = null
                studioTargetYaw = defaultYawForCategory(picked)
            }
        )

        // 2b. GRANULAR SUB-MUSCLE CHIP BAR (Chest, Back, Shoulders, Arms, Legs)
        AnimatedVisibility(
            visible = activeSubRegionsList.size > 1,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("library_submuscle_chip_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val allGroupSelected = selectedSubMuscle == null
                Surface(
                    onClick = {
                        haptics.select()
                        selectedSubMuscle = null
                        studioTargetYaw = defaultYawForCategory(selectedMuscle)
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (allGroupSelected) com.example.ui.theme.CrimsonAccent else com.example.ui.theme.StudioPalette.StageSurfaceChip,
                    border = BorderStroke(
                        1.dp,
                        if (allGroupSelected) com.example.ui.theme.StudioPalette.MannequinCrimsonSoft else com.example.ui.theme.StudioPalette.BorderPill
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("library_submuscle_all")
                ) {
                    Text(
                        text = "All $selectedMuscle",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (allGroupSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (allGroupSelected) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextMutedSoft,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                    )
                }

                activeSubRegionsList.forEach { subRegion ->
                    val chosen = selectedSubMuscle == subRegion
                    Surface(
                        onClick = {
                            haptics.select()
                            if (chosen) {
                                selectedSubMuscle = null
                            } else {
                                selectedSubMuscle = subRegion
                                studioTargetYaw = subRegion.preferredYawDegrees()
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (chosen) com.example.ui.theme.CrimsonAccent else com.example.ui.theme.StudioPalette.StageSurfaceChip,
                        border = BorderStroke(
                            1.dp,
                            if (chosen) com.example.ui.theme.StudioPalette.MannequinCrimsonSoft else com.example.ui.theme.StudioPalette.BorderPill
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("library_submuscle_${subRegion.name.lowercase()}")
                    ) {
                        Text(
                            text = subRegion.displayLabel(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                            color = if (chosen) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextSilver,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // 3. INTERACTIVE 360° 3D ANATOMY STUDIO WITH DIRECT SUB-MUSCLE TAP-TO-FILTER
        AnimatedVisibility(
            visible = show3DStudio,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Interactive3DAnatomyViewer(
                primaryRegions = selectedStudioPrimaryRegions,
                secondaryRegions = selectedStudioSecondaryRegions,
                targetYawDegrees = studioTargetYaw,
                titleBadge = when {
                    selectedSubMuscle != null -> "${selectedSubMuscle!!.displayLabel()} · ${filteredEntries.size} lifts"
                    selectedMuscle != "All" -> "$selectedMuscle · Tap sub-muscle"
                    else -> "Tap any muscle · Drag to spin"
                },
                onRegionTapped = { tappedRegion ->
                    val normalized = if (tappedRegion == AnatomyRegion.CHEST) AnatomyRegion.MID_LOWER_CHEST else tappedRegion
                    if (selectedSubMuscle == normalized) {
                        selectedSubMuscle = null
                    } else {
                        selectedSubMuscle = normalized
                        val parentCat = normalized.parentCategoryLabel()
                        if (parentCat != "All") {
                            selectedMuscle = parentCat
                        }
                    }
                },
                activeSelectionLabel = selectedSubMuscle?.displayLabel(),
                onClearSelection = if (selectedSubMuscle != null) {
                    { selectedSubMuscle = null }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(258.dp)
            )
        }

        // 4. Search Input + "+ Custom" CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StyledTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Search exercises, muscles or gear",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = vc.muted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (searchQuery.isNotBlank()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = vc.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("library_search_input")
            )

            Surface(
                onClick = {
                    haptics.tap()
                    if (isPro) showAddCustomSheet = true else onOpenPaywall("Custom Exercise Builder")
                },
                shape = RoundedCornerShape(14.dp),
                color = com.example.ui.theme.StudioPalette.StageCardEmber,
                border = BorderStroke(1.dp, com.example.ui.theme.CrimsonAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .testTag("library_add_custom_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isPro) Icons.Filled.Add else Icons.Filled.Lock,
                        contentDescription = "Add custom exercise",
                        tint = com.example.ui.theme.CrimsonAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Custom",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = com.example.ui.theme.CrimsonAccent
                    )
                }
            }
        }

        // 5. Equipment & Training Style Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            subFilters.forEach { chip ->
                val chosen = selectedFilterChip == chip
                Surface(
                    onClick = {
                        haptics.select()
                        selectedFilterChip = chip
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (chosen) com.example.ui.theme.CrimsonAccent.copy(alpha = 0.18f) else com.example.ui.theme.StudioPalette.StageSurfaceLight,
                    border = BorderStroke(
                        1.dp,
                        if (chosen) com.example.ui.theme.CrimsonAccent else com.example.ui.theme.StudioPalette.BorderStage
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("library_disc_${chip.lowercase()}")
                ) {
                    Text(
                        text = chip,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                        color = if (chosen) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextMutedCool,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // 6. Exercise Count Heading + Quick 3D Studio Prompt
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    selectedSubMuscle != null -> "${selectedSubMuscle!!.displayLabel().uppercase()} MOVEMENTS"
                    selectedMuscle != "All" -> "${selectedMuscle.uppercase()} MOVEMENTS"
                    else -> "ALL MOVEMENTS"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = com.example.ui.theme.StudioPalette.TextMutedSlate,
                letterSpacing = 0.8.sp
            )
            Text(
                text = "${filteredEntries.size} exercises",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = com.example.ui.theme.StudioPalette.TextSilver
            )
        }

        // 7. Rebuilt 3D Exercise Cards List
        if (filteredEntries.isEmpty()) {
            MinimalEmptyStateCard(
                icon = Icons.Filled.FitnessCenter,
                title = "No matching exercises",
                subtitle = "Reset your muscle or equipment filter, or add a custom exercise.",
                actionLabel = if (searchQuery.isNotBlank() || selectedMuscle != "All" || selectedSubMuscle != null || selectedFilterChip != "All") "Reset Filters" else "+ Custom Exercise",
                onAction = {
                    if (searchQuery.isNotBlank() || selectedMuscle != "All" || selectedSubMuscle != null || selectedFilterChip != "All") {
                        searchQuery = ""
                        selectedMuscle = "All"
                        selectedSubMuscle = null
                        selectedFilterChip = "All"
                    } else if (isPro) {
                        showAddCustomSheet = true
                    } else {
                        onOpenPaywall("Custom Exercise Builder")
                    }
                }
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredEntries.forEach { entry ->
                    key(entry.id) {
                        Exercise3DLibraryCard(
                            entry = entry,
                            locked = entry.isAdvanced && !isPro,
                            isDoneToday = TrainingIntelligence.normalizeExerciseKey(entry.title) in todayLoggedExerciseKeys,
                            onOpenDetail = {
                                haptics.select()
                                if (entry.isAdvanced && !isPro) {
                                    onOpenPaywall("Advanced Exercise Library")
                                } else {
                                    onOpenHowToDo(
                                        HowToDoTarget(
                                            guide = entry.guide,
                                            initialVariation = entry.variation,
                                            customExercise = entry.customItem
                                        )
                                    )
                                }
                            },
                            onQuickLog = { isDone ->
                                if (entry.isAdvanced && !isPro) {
                                    haptics.tap()
                                    onOpenPaywall("Advanced Exercise Library")
                                } else if (!isDone) {
                                    triggerTactileTickHaptic(
                                        haptics = haptics,
                                        platformHaptics = platformHaptics,
                                        nowChecked = true
                                    )
                                    onQuickMarkDone(entry.guide, entry.variation)
                                } else {
                                    triggerTactileTickHaptic(
                                        haptics = haptics,
                                        platformHaptics = platformHaptics,
                                        nowChecked = false
                                    )
                                }
                            },
                            onDeleteCustom = entry.customItem?.let { item ->
                                {
                                    haptics.tap()
                                    onDeleteCustomExercise(item.id)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddCustomSheet) {
        AddCustomExerciseSheet(
            onDismiss = { showAddCustomSheet = false },
            onSave = { item ->
                onAddCustomExercise(item)
                showAddCustomSheet = false
            }
        )
    }
}

@Composable
private fun Exercise3DLibraryCard(
    entry: Library3DEntry,
    locked: Boolean,
    isDoneToday: Boolean,
    onOpenDetail: () -> Unit,
    onQuickLog: (Boolean) -> Unit,
    onDeleteCustom: (() -> Unit)?
) {
    val vc = VeeryaTheme.colors
    val tickMotion = rememberTactileTickMotion(
        checked = isDoneToday,
        dimmedAlpha = 0.72f,
        label = "library_3d_tick_${entry.id}"
    )

    val primaryRegions = remember(entry.primaryMuscles) { muscleGroupsToRegions(entry.primaryMuscles) }
    val secondaryRegions = remember(entry.secondaryMuscles) { muscleGroupsToRegions(entry.secondaryMuscles) }
    // Subtle 3/4 yaw so every thumbnail displays real 3D sculptural depth
    val cardYaw = remember(entry.primaryMuscles) {
        val base = defaultYawForMuscles(entry.primaryMuscles)
        if (base == 0f) 16f else 164f
    }
    val metText = "${String.format(Locale.US, "%.1f", entry.metValue)} MET"

    val cardShape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = tickMotion.rowScale
                scaleY = tickMotion.rowScale
            }
            .clip(cardShape)
            .background(com.example.ui.theme.StudioPalette.StagePillBase)
            .border(
                BorderStroke(
                    1.dp,
                    if (isDoneToday) vc.green.copy(alpha = 0.45f) else com.example.ui.theme.StudioPalette.StageCardBorderDark
                ),
                cardShape
            )
            .clickable(onClick = onOpenDetail)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag("library_item_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 3D Sculpted Anatomical Thumbnail Tile
        val thumbShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 68.dp)
                .clip(thumbShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(com.example.ui.theme.StudioPalette.StageCardSlate, com.example.ui.theme.StudioPalette.StageSurfaceAlt)
                    )
                )
                .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderRaised), thumbShape)
                .testTag("library_thumb_${entry.id}"),
            contentAlignment = Alignment.Center
        ) {
            Anatomical3DMannequinCanvas(
                primaryRegions = primaryRegions,
                secondaryRegions = secondaryRegions,
                yawDegrees = cardYaw,
                pitchDegrees = 4f,
                activeGlowIntensity = if (locked) 0.45f else 1f,
                showStudioBackdropGlow = !locked,
                modifier = Modifier
                    .size(width = 50.dp, height = 62.dp)
            )
        }

        // Exercise Metadata Column
        Column(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer { alpha = tickMotion.contentAlpha },
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (locked) vc.muted else com.example.ui.theme.ObsidianForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (locked) {
                    ProBadgeChip(text = "PRO")
                } else if (entry.isCustom) {
                    PillBadge(text = "CUSTOM", accentColor = vc.cyan)
                }
            }

            Text(
                text = "${entry.primaryMuscleLabel} · ${entry.equipmentLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = com.example.ui.theme.StudioPalette.TextMutedCool,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(com.example.ui.theme.CrimsonAccent.copy(alpha = 0.14f))
                        .border(
                            BorderStroke(1.dp, com.example.ui.theme.CrimsonAccent.copy(alpha = 0.45f)),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = metText,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = com.example.ui.theme.StudioPalette.MannequinCrimsonBright
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(com.example.ui.theme.StudioPalette.StageSlatePill)
                        .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderRaised), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${entry.defaultSets} sets · Max ${WorkoutConstraints.MAX_SETS_PER_EXERCISE}",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = com.example.ui.theme.StudioPalette.TextSilver
                    )
                }
            }
        }

        if (onDeleteCustom != null) {
            IconButton(
                onClick = onDeleteCustom,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete ${entry.title}",
                    tint = vc.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (locked) {
            Surface(
                onClick = { onQuickLog(false) },
                shape = CircleShape,
                color = vc.accentSoft,
                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(38.dp)
                    .testTag("library_done_${entry.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Unlock ${entry.title}",
                        tint = vc.amber,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        } else {
            TactileTickBadge(
                checked = isDoneToday,
                motion = tickMotion,
                checkedContainerColor = vc.green,
                uncheckedContainerColor = com.example.ui.theme.StudioPalette.StageCardEmber,
                checkedBorderColor = vc.green,
                uncheckedBorderColor = com.example.ui.theme.CrimsonAccent.copy(alpha = 0.55f),
                checkedIconTint = vc.onAccent,
                showCheckWhenUnchecked = true,
                uncheckedIconTint = com.example.ui.theme.CrimsonAccent,
                badgeSize = 36.dp,
                haloContainerSize = 46.dp,
                iconSize = 17.dp,
                borderWidth = 1.dp,
                contentDescription = if (isDoneToday) "${entry.title} logged" else "Log ${entry.title}",
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onQuickLog(isDoneToday) }
                    .testTag("library_done_${entry.id}")
            )
        }
    }
}

@Composable
private fun AddCustomExerciseSheet(
    onDismiss: () -> Unit,
    onSave: (CustomExerciseItem) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    var name by remember { mutableStateOf("") }
    var discipline by remember { mutableStateOf(TrainingDiscipline.HYPERTROPHY) }
    var primaryMuscle by remember { mutableStateOf(MuscleGroup.CHEST.label) }
    var equipment by remember { mutableStateOf(ExerciseEquipmentType.DUMBBELLS.label) }
    var setsText by remember { mutableStateOf("3") }
    var repsText by remember { mutableStateOf("10") }
    var cueText by remember { mutableStateOf("") }
    var avoidText by remember { mutableStateOf("") }

    val muscleOptions = remember { MuscleGroup.entries.map { it.label } }
    val equipmentOptions = remember { ExerciseEquipmentType.entries.map { it.label } }

    // Live 3D preview of the custom exercise's targeted muscle!
    val previewMuscleGroup = remember(primaryMuscle) { ExerciseAnimationSpecs.parseMuscle(primaryMuscle) }
    val previewRegions = remember(previewMuscleGroup) { muscleGroupsToRegions(listOf(previewMuscleGroup)) }
    val previewYaw = remember(previewMuscleGroup) { defaultYawForMuscles(listOf(previewMuscleGroup)) }

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "New Custom Exercise",
        subtitle = "Saved to your 3D Exercise Library & cloud backup"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(com.example.ui.theme.StudioPalette.StageSurfaceAlt)
                .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderStage), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Anatomical3DMannequinCanvas(
                primaryRegions = previewRegions,
                yawDegrees = if (previewYaw == 0f) 14f else 166f,
                pitchDegrees = 4f,
                showStudioBackdropGlow = true,
                modifier = Modifier.size(width = 56.dp, height = 74.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = name.ifBlank { "Custom 3D Movement" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = com.example.ui.theme.ObsidianForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$primaryMuscle · $equipment",
                    style = MaterialTheme.typography.bodySmall,
                    color = com.example.ui.theme.StudioPalette.TextMutedCool
                )
                Text(
                    text = "${setsText.ifBlank { "3" }} sets × ${repsText.ifBlank { "10" }} reps · $discipline",
                    style = MaterialTheme.typography.labelSmall,
                    color = com.example.ui.theme.StudioPalette.MannequinCrimsonBright
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        StyledTextField(
            value = name,
            onValueChange = { name = it },
            label = "Exercise Name (e.g., Kettlebell Clean & Press)",
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_ex_name_input")
        )
        Spacer(modifier = Modifier.height(12.dp))

        Text("DISCIPLINE", style = MaterialTheme.typography.labelSmall, color = vc.muted)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrainingDiscipline.MODES.forEach { mode ->
                val chosen = discipline == mode
                Surface(
                    onClick = { haptics.select(); discipline = mode },
                    shape = RoundedCornerShape(999.dp),
                    color = if (chosen) vc.accentSoft else vc.surfaceField,
                    border = BorderStroke(1.dp, if (chosen) vc.accent else vc.border)
                ) {
                    Text(
                        text = mode,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (chosen) vc.accent else vc.muted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("PRIMARY MUSCLE", style = MaterialTheme.typography.labelSmall, color = vc.muted)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            muscleOptions.forEach { muscle ->
                val chosen = primaryMuscle == muscle
                Surface(
                    onClick = { haptics.select(); primaryMuscle = muscle },
                    shape = RoundedCornerShape(999.dp),
                    color = if (chosen) vc.accentSoft else vc.surfaceField,
                    border = BorderStroke(1.dp, if (chosen) vc.accent else vc.border)
                ) {
                    Text(
                        text = muscle,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (chosen) vc.accent else vc.muted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("EQUIPMENT", style = MaterialTheme.typography.labelSmall, color = vc.muted)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            equipmentOptions.forEach { eq ->
                val chosen = equipment == eq
                Surface(
                    onClick = { haptics.select(); equipment = eq },
                    shape = RoundedCornerShape(999.dp),
                    color = if (chosen) vc.accentSoft else vc.surfaceField,
                    border = BorderStroke(1.dp, if (chosen) vc.accent else vc.border)
                ) {
                    Text(
                        text = eq,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (chosen) vc.accent else vc.muted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StyledTextField(
                value = setsText,
                onValueChange = { raw ->
                    val cleaned = raw.filter { ch -> ch.isDigit() }.take(1)
                    val parsed = cleaned.toIntOrNull()
                    setsText = when {
                        cleaned.isEmpty() -> ""
                        parsed == null -> setsText
                        else -> parsed.coerceIn(
                            WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                            WorkoutConstraints.MAX_SETS_PER_EXERCISE
                        ).toString()
                    }
                },
                label = "Default Sets (max ${WorkoutConstraints.MAX_SETS_PER_EXERCISE})",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            StyledTextField(
                value = repsText,
                onValueChange = { repsText = it.filter { ch -> ch.isDigit() }.take(3) },
                label = "Default Reps",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        StyledTextField(
            value = cueText,
            onValueChange = { cueText = it },
            label = "Key Form Cue (optional)",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        StyledTextField(
            value = avoidText,
            onValueChange = { avoidText = it },
            label = "Mistake to Avoid (optional)",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))
        PrimaryAccentButton(
            text = "Save Custom Exercise",
            icon = Icons.Filled.Check,
            enabled = name.isNotBlank(),
            onClick = {
                haptics.success()
                onSave(
                    CustomExerciseItem(
                        id = UUID.randomUUID().toString(),
                        name = name.trim(),
                        discipline = discipline,
                        primaryMuscle = primaryMuscle,
                        equipmentType = equipment,
                        defaultSets = (setsText.toIntOrNull() ?: WorkoutConstraints.DEFAULT_RECOMMENDED_SETS)
                            .coerceIn(
                                WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                                WorkoutConstraints.MAX_SETS_PER_EXERCISE
                            ),
                        defaultReps = (repsText.toIntOrNull() ?: 10).coerceIn(1, 100),
                        cues = listOfNotNull(cueText.trim().takeIf { it.isNotBlank() }),
                        mistakeToAvoid = avoidText.trim()
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_ex_save_button")
        )
    }
}

private fun matchesSubMuscleRegion(
    entry: Library3DEntry,
    subRegion: AnatomyRegion
): Boolean {
    val id = entry.id.lowercase()
    val title = entry.title.lowercase()
    val cue = entry.variation.cue.lowercase()
    val primaries = entry.primaryMuscles
    val secondaries = entry.secondaryMuscles

    return when (subRegion) {
        AnatomyRegion.UPPER_CHEST -> {
            id in setOf("bench_incline_db", "push_decline", "push_pseudo", "ohp_landmine") ||
                (MuscleGroup.CHEST in primaries && (
                    title.contains("incline") ||
                        title.contains("upper") ||
                        title.contains("decline push") ||
                        cue.contains("upper chest") ||
                        cue.contains("upper-chest")
                    ))
        }
        AnatomyRegion.MID_LOWER_CHEST, AnatomyRegion.CHEST -> {
            val isUpperOnly = id in setOf("bench_incline_db", "push_decline", "push_pseudo", "ohp_landmine")
            !isUpperOnly && (
                id in setOf(
                    "bench_barbell", "bench_flat_db", "bench_floor", "bench_cable_fly",
                    "push_std", "push_diamond", "push_incline", "push_archer",
                    "dip_chest", "dip_parallel", "dip_weighted"
                ) || MuscleGroup.CHEST in primaries
                )
        }
        AnatomyRegion.UPPER_BACK -> {
            id in setOf(
                "row_std", "row_chest_supported", "row_pendlay", "row_inverted",
                "row_seated_cable", "lat_face_pull", "lat_rear", "dl_conv", "dl_trap"
            ) || MuscleGroup.UPPER_BACK in primaries ||
                title.contains("trap") || title.contains("shrug") || title.contains("face pull")
        }
        AnatomyRegion.LATS -> {
            id in setOf(
                "pull_strict", "pull_wide", "pull_chin", "pull_neutral", "pull_weighted",
                "pull_explosive", "pulldown_wide", "pulldown_close", "pulldown_straight_arm",
                "row_single", "row_seated_cable"
            ) || MuscleGroup.LATS in primaries
        }
        AnatomyRegion.LOWER_BACK -> {
            id in setOf(
                "dl_conv", "dl_rdl", "dl_sumo", "dl_trap",
                "row_std", "row_pendlay", "squat_std"
            ) || title.contains("deadlift") || title.contains("lower back") ||
                title.contains("back extension") || cue.contains("hinge")
        }
        AnatomyRegion.SHOULDERS -> {
            val isRearOnly = id in setOf("lat_rear", "lat_face_pull")
            !isRearOnly && (
                id in setOf(
                    "ohp_std", "ohp_seated_db", "ohp_arnold", "ohp_pike", "ohp_push",
                    "ohp_landmine", "lat_std", "lat_cable", "push_pseudo"
                ) || MuscleGroup.SHOULDERS in primaries
                )
        }
        AnatomyRegion.REAR_DELTS -> {
            id in setOf(
                "lat_rear", "lat_face_pull", "row_chest_supported",
                "row_inverted", "pull_wide"
            ) || title.contains("rear delt") || title.contains("face pull") || title.contains("reverse fly")
        }
        AnatomyRegion.BICEPS -> {
            id in setOf(
                "curl_std", "curl_hammer", "curl_incline", "curl_barbell", "curl_ez",
                "pull_chin", "pull_neutral"
            ) || MuscleGroup.BICEPS in primaries
        }
        AnatomyRegion.TRICEPS -> {
            id in setOf(
                "tri_pushdown", "tri_overhead", "tri_skull", "tri_bw",
                "dip_parallel", "dip_weighted", "dip_bench", "bench_close_grip", "push_diamond"
            ) || MuscleGroup.TRICEPS in primaries
        }
        AnatomyRegion.FOREARMS -> {
            id in setOf(
                "curl_hammer", "curl_barbell", "curl_ez",
                "pull_strict", "pull_wide", "pull_weighted",
                "dl_conv", "dl_trap", "core_hanging_leg"
            ) || title.contains("forearm") || title.contains("wrist") ||
                title.contains("hammer") || title.contains("farmer") || title.contains("grip")
        }
        AnatomyRegion.QUADS -> {
            id in setOf(
                "squat_std", "squat_front", "squat_goblet", "squat_pause", "squat_pistol",
                "squat_jump", "lunge_bulgarian", "lunge_rev", "lunge_walk", "lunge_stepup", "dl_trap"
            ) || MuscleGroup.QUADS in primaries
        }
        AnatomyRegion.HAMSTRINGS -> {
            id in setOf(
                "dl_rdl", "dl_conv", "dl_sumo", "leg_nordic", "leg_lying_curl", "lunge_rev"
            ) || MuscleGroup.HAMSTRINGS in primaries
        }
        AnatomyRegion.GLUTES -> {
            id in setOf(
                "dl_hip_thrust", "dl_sumo", "dl_rdl", "squat_sumo", "squat_std",
                "lunge_bulgarian", "lunge_walk", "lunge_stepup"
            ) || MuscleGroup.GLUTES in primaries ||
                (MuscleGroup.GLUTES in secondaries && (title.contains("lunge") || title.contains("squat") || title.contains("thrust")))
        }
        AnatomyRegion.CALVES -> {
            id in setOf("leg_calf_stand", "leg_calf_single", "squat_jump") ||
                MuscleGroup.CALVES in primaries || title.contains("calf") || title.contains("calves")
        }
        AnatomyRegion.CORE -> {
            MuscleGroup.CORE in primaries
        }
        AnatomyRegion.NEUTRAL -> true
    }
}

