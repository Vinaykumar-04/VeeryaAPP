package com.example.ui.components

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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = selectedVariation.fullName,
        subtitle = "${spec.equipmentType.label} · ${activePrimary.joinToString(" & ") { it.label }}"
    ) {
        // Live Equipment-Accurate Motion Canvas + Muscle Map
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1.65f)
                    .height(166.dp)
            ) {
                ExerciseMotionCanvas(
                    spec = spec,
                    isPlaying = isPlaying,
                    showPhaseBadge = true,
                    showEquipmentBadge = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(166.dp)
                        .testTag("howto_motion_canvas")
                )
                IconButton(
                    onClick = {
                        haptics.tap()
                        isPlaying = !isPlaying
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(vc.background.copy(alpha = 0.78f))
                        .border(BorderStroke(1.dp, vc.border), CircleShape)
                        .testTag("howto_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause demonstration" else "Play demonstration",
                        tint = vc.foreground,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            MuscleSilhouetteDiagram(
                primaryMuscles = activePrimary,
                secondaryMuscles = activeSecondary,
                showViewLabel = true,
                modifier = Modifier
                    .weight(0.85f)
                    .height(166.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3 Short Execution Cues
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
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(vc.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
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

        // 1 Mistake to Avoid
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

        // Variation Swap Chips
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

private data class LibraryListEntry(
    val id: String,
    val title: String,
    val equipmentLabel: String,
    val primaryMuscleLabel: String,
    val difficulty: String,
    val category: String,
    val disciplines: Set<String>,
    val isAdvanced: Boolean,
    val isCustom: Boolean,
    val animationSpec: ExerciseAnimationSpec,
    val metValue: Double,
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

    var searchQuery by remember { mutableStateOf("") }
    var selectedDiscipline by remember { mutableStateOf("All") }
    var selectedMuscle by remember { mutableStateOf("All") }
    var showAddCustomSheet by remember { mutableStateOf(false) }

    val disciplineFilters = remember {
        listOf("All", "Hypertrophy", "Strength", "Calisthenics", "Custom")
    }
    val muscleFilters = remember {
        listOf("All", "Chest", "Back", "Shoulders", "Legs", "Arms", "Core")
    }

    val allEntries = remember(customExercises) {
        val catalogItems = WorkoutCatalog.EXERCISES.flatMap { guide ->
            guide.variations.map { variation ->
                val spec = ExerciseAnimationSpecs.specFor(guide, variation)
                val primaryMuscles = variation.primaryOverride ?: guide.primaryMuscles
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
                LibraryListEntry(
                    id = variation.id,
                    title = variation.fullName,
                    equipmentLabel = spec.equipmentType.label,
                    primaryMuscleLabel = primaryMuscles.firstOrNull()?.label ?: guide.category,
                    difficulty = variation.difficulty,
                    category = guide.category,
                    disciplines = disciplines,
                    isAdvanced = variation.difficulty.equals("Advanced", ignoreCase = true),
                    isCustom = false,
                    animationSpec = spec,
                    metValue = ExerciseAnimationSpecs.metFor(spec, variation.fullName, isCustom = false),
                    guide = guide,
                    variation = variation
                )
            }
        }
        val customItems = customExercises.mapNotNull { item ->
            val guide = ExerciseAnimationSpecs.customToGuide(item)
            val variation = guide.variations.firstOrNull() ?: return@mapNotNull null
            val customSpec = ExerciseAnimationSpecs.specForCustom(item)
            val discTag = when (item.discipline) {
                TrainingDiscipline.STRENGTH -> "Strength"
                TrainingDiscipline.CALISTHENICS -> "Calisthenics"
                else -> "Hypertrophy"
            }
            LibraryListEntry(
                id = "custom_${item.id}",
                title = item.name,
                equipmentLabel = ExerciseAnimationSpecs.parseEquipment(item.equipmentType).label,
                primaryMuscleLabel = ExerciseAnimationSpecs.parseMuscle(item.primaryMuscle).label,
                difficulty = "Custom",
                category = guide.category,
                disciplines = setOf("Custom", discTag),
                isAdvanced = false,
                isCustom = true,
                animationSpec = customSpec,
                metValue = ExerciseAnimationSpecs.metFor(customSpec, item.name, isCustom = true),
                guide = guide,
                variation = variation,
                customItem = item
            )
        }
        customItems + catalogItems
    }

    val filteredEntries = remember(allEntries, searchQuery, selectedDiscipline, selectedMuscle) {
        val q = searchQuery.trim().lowercase()
        allEntries.filter { entry ->
            val matchesQuery = q.isEmpty() ||
                entry.title.lowercase().contains(q) ||
                entry.equipmentLabel.lowercase().contains(q) ||
                entry.primaryMuscleLabel.lowercase().contains(q)
            val matchesDiscipline = selectedDiscipline == "All" || selectedDiscipline in entry.disciplines
            val matchesMuscle = when (selectedMuscle) {
                "All" -> true
                "Chest" -> entry.primaryMuscleLabel == "Chest"
                "Back" -> entry.primaryMuscleLabel in setOf("Lats", "Upper Back")
                "Shoulders" -> entry.primaryMuscleLabel == "Shoulders"
                "Legs" -> entry.primaryMuscleLabel in setOf("Quads", "Hamstrings", "Glutes", "Calves")
                "Arms" -> entry.primaryMuscleLabel in setOf("Biceps", "Triceps")
                "Core" -> entry.primaryMuscleLabel == "Core"
                else -> true
            }
            matchesQuery && matchesDiscipline && matchesMuscle
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exercise_library_tab_content"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onBack != null) {
            IosLargeTitleHeader(
                title = "Exercise Library",
                backLabel = "Train",
                onBack = {
                    haptics.tap()
                    onBack()
                }
            )
        }
        // Compact Search Bar + Pro-Only "+ Custom Exercise" CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StyledTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Search movement or equipment",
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
                color = vc.accentSoft,
                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)),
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
                        tint = vc.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Custom",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = vc.accent
                    )
                }
            }
        }

        // Discipline Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            disciplineFilters.forEach { disc ->
                val chosen = selectedDiscipline == disc
                Surface(
                    onClick = {
                        haptics.select()
                        selectedDiscipline = disc
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (chosen) vc.accentSoft else vc.surfaceField,
                    border = BorderStroke(1.dp, if (chosen) vc.accent else vc.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("library_disc_${disc.lowercase()}")
                ) {
                    Text(
                        text = disc,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                        color = if (chosen) vc.accent else vc.muted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Muscle Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            muscleFilters.forEach { muscle ->
                val chosen = selectedMuscle == muscle
                Surface(
                    onClick = {
                        haptics.select()
                        selectedMuscle = muscle
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (chosen) vc.foreground else vc.surfaceElevated,
                    border = BorderStroke(1.dp, if (chosen) vc.foreground else vc.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("library_muscle_${muscle.lowercase()}")
                ) {
                    Text(
                        text = muscle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                        color = if (chosen) vc.background else vc.muted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        SectionHeading(
            title = "Movements",
            trailing = "${filteredEntries.size} exercises"
        )

        if (filteredEntries.isEmpty()) {
            MinimalEmptyStateCard(
                icon = Icons.Filled.FitnessCenter,
                title = "No matching exercises",
                subtitle = "Try clearing your filters or create a custom exercise.",
                actionLabel = if (searchQuery.isNotBlank() || selectedDiscipline != "All" || selectedMuscle != "All") "Reset Filters" else "+ Custom Exercise",
                onAction = {
                    if (searchQuery.isNotBlank() || selectedDiscipline != "All" || selectedMuscle != "All") {
                        searchQuery = ""
                        selectedDiscipline = "All"
                        selectedMuscle = "All"
                    } else if (isPro) {
                        showAddCustomSheet = true
                    } else {
                        onOpenPaywall("Custom Exercise Builder")
                    }
                }
            )
        } else {
            LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                filteredEntries.forEachIndexed { index, entry ->
                    key(entry.id) {
                        val locked = entry.isAdvanced && !isPro
                        val isDoneToday = TrainingIntelligence.normalizeExerciseKey(entry.title) in todayLoggedExerciseKeys
                        val tickMotion = rememberTactileTickMotion(
                            checked = isDoneToday,
                            dimmedAlpha = 0.68f,
                            label = "library_tick_${entry.id}"
                        )
                        val metText = "${String.format(Locale.US, "%.1f", entry.metValue)} MET"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = tickMotion.rowScale
                                    scaleY = tickMotion.rowScale
                                }
                                .clickable {
                                    haptics.select()
                                    if (locked) {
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
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("library_item_${entry.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 48x48dp Compact Live 2D Anatomical Preview Thumbnail
                            Exercise2DAnimation(
                                spec = entry.animationSpec,
                                exerciseName = entry.title,
                                isCustom = entry.isCustom,
                                isPlaying = !locked,
                                tempoMultiplier = 1f,
                                compact = true,
                                showPhaseBadge = false,
                                showMuscleBadge = false,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("library_thumb_${entry.id}")
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer { alpha = tickMotion.contentAlpha },
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (locked) vc.muted else vc.foreground,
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
                                    color = vc.muted.copy(alpha = 0.82f),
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
                                            .background(AnatomicalCrimson.copy(alpha = 0.14f))
                                            .border(BorderStroke(1.dp, AnatomicalCrimson.copy(alpha = 0.45f)), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = metText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFF4D58)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(AnatomicalCardSurface)
                                            .border(BorderStroke(1.dp, AnatomicalCardBorder), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Max ${WorkoutConstraints.MAX_SETS_PER_EXERCISE} sets",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFD4D4D8)
                                        )
                                    }
                                }
                            }

                            if (entry.customItem != null) {
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        onDeleteCustomExercise(entry.customItem.id)
                                    },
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

                            // Quick Done circle with Tactile Tick Animation (48dp touch target)
                            if (locked) {
                                Surface(
                                    onClick = {
                                        haptics.tap()
                                        onOpenPaywall("Advanced Exercise Library")
                                    },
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
                                    uncheckedContainerColor = vc.accentSoft,
                                    checkedBorderColor = vc.green,
                                    uncheckedBorderColor = vc.accent.copy(alpha = 0.45f),
                                    checkedIconTint = vc.onAccent,
                                    showCheckWhenUnchecked = true,
                                    uncheckedIconTint = vc.accent,
                                    badgeSize = 36.dp,
                                    haloContainerSize = 46.dp,
                                    iconSize = 17.dp,
                                    borderWidth = 1.dp,
                                    contentDescription = if (isDoneToday) "${entry.title} logged" else "Log ${entry.title}",
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            if (!isDoneToday) {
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
                                        }
                                        .testTag("library_done_${entry.id}")
                                )
                            }
                        }

                        if (index < filteredEntries.lastIndex) {
                            IosHairlineDivider(insetStart = 72.dp)
                        }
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

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "New Custom Exercise",
        subtitle = "Saved to your Exercise Library & cloud backup"
    ) {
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
                            com.example.data.WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                            com.example.data.WorkoutConstraints.MAX_SETS_PER_EXERCISE
                        ).toString()
                    }
                },
                label = "Default Sets (max 5)",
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
                        defaultSets = (setsText.toIntOrNull() ?: com.example.data.WorkoutConstraints.DEFAULT_RECOMMENDED_SETS)
                            .coerceIn(
                                com.example.data.WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                                com.example.data.WorkoutConstraints.MAX_SETS_PER_EXERCISE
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
