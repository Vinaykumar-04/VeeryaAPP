package com.example.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.core.CustomWorkoutPlanEntity
import com.example.data.core.ExerciseEntity
import com.example.domain.CustomPlanCodec
import com.example.domain.CustomPlanExerciseSpec
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import java.util.UUID
import kotlin.math.roundToInt

private val PLAN_FILTER_GROUPS = listOf("All", "Chest", "Back", "Legs", "Shoulders", "Arms", "Core")

/**
 * Full-screen Custom Workout Plan Builder using the offline ExerciseEntity catalog.
 * Supports search with clear action, muscle-group filtering, spacious sets/reps/rest steppers
 * (48dp touch targets), move up/down reordering, live volume & duration summary,
 * saving to VeeryaCoreDatabase, and direct launch into ActiveSessionScreen.
 */
@Composable
fun CustomWorkoutPlanBuilderOverlay(
    allExercises: List<ExerciseEntity>,
    initialSplitType: String,
    initialFocusMuscle: String,
    onSavePlan: (plan: CustomWorkoutPlanEntity, launchNow: Boolean, specs: List<CustomPlanExerciseSpec>) -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    var planName by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    val selectedSpecs = remember { mutableStateListOf<CustomPlanExerciseSpec>() }

    val filteredExercises = remember(allExercises, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        allExercises.filter { ex ->
            val groupMatch = selectedFilter == "All" ||
                ex.filterGroup.equals(selectedFilter, ignoreCase = true) ||
                ex.primaryMuscle.contains(selectedFilter, ignoreCase = true)
            val queryMatch = q.isEmpty() ||
                ex.name.lowercase().contains(q) ||
                ex.primaryMuscle.lowercase().contains(q) ||
                ex.equipment.lowercase().contains(q)
            groupMatch && queryMatch
        }
    }

    val selectedIds by remember {
        derivedStateOf { selectedSpecs.map { it.exerciseId }.toSet() }
    }
    val totalSets by remember {
        derivedStateOf { selectedSpecs.sumOf { it.sets } }
    }
    val estimatedMinutes by remember {
        derivedStateOf {
            if (selectedSpecs.isEmpty()) 0
            else {
                val totalSeconds = selectedSpecs.sumOf { spec ->
                    // ~40s active work + rest between sets per working set
                    spec.sets * (40 + spec.restSeconds)
                }
                (totalSeconds / 60f).roundToInt().coerceAtLeast(5)
            }
        }
    }
    val canSubmit = planName.trim().isNotEmpty() && selectedSpecs.isNotEmpty()

    fun buildAndSubmit(launchNow: Boolean) {
        val trimmedName = planName.trim()
        if (trimmedName.isEmpty() || selectedSpecs.isEmpty()) return
        val specsList = selectedSpecs.toList()
        val plan = CustomWorkoutPlanEntity(
            id = UUID.randomUUID().toString(),
            name = trimmedName,
            splitType = initialSplitType.ifBlank { "Custom" },
            focusMusclesCsv = initialFocusMuscle.ifBlank { specsList.first().primaryMuscleKey },
            exerciseIdsCsv = CustomPlanCodec.encode(specsList),
            notes = "${specsList.size} exercises · ${specsList.sumOf { it.sets }} sets"
        )
        haptics.success()
        onSavePlan(plan, launchNow, specsList)
    }

    BackHandler {
        haptics.tap()
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("plan_builder_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close plan builder", tint = vc.foreground)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Build Custom Plan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
                    )
                    if (initialSplitType.isNotBlank()) {
                        Text(
                            text = initialSplitType,
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.accent
                        )
                    }
                }
                Spacer(modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = planName,
                onValueChange = { planName = it.take(40) },
                label = { Text("Plan name (e.g. Upper Power)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = vc.accent,
                    unfocusedBorderColor = vc.border,
                    focusedTextColor = vc.foreground,
                    unfocusedTextColor = vc.foreground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_builder_name_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(60) },
                placeholder = { Text("Search ${allExercises.size} exercises...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = vc.muted) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                haptics.tap()
                                searchQuery = ""
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = vc.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = vc.accent,
                    unfocusedBorderColor = vc.border,
                    focusedTextColor = vc.foreground,
                    unfocusedTextColor = vc.foreground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_builder_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PLAN_FILTER_GROUPS.forEach { group ->
                    val selected = selectedFilter == group
                    Surface(
                        onClick = {
                            haptics.select()
                            selectedFilter = group
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) vc.accentSoft else vc.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("plan_builder_filter_${group.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = group,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) vc.accent else vc.foreground,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedSpecs.isNotEmpty()) {
                    item(key = "selected_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SELECTED (${selectedSpecs.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = vc.accent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "$totalSets sets · ~$estimatedMinutes min",
                                style = MaterialTheme.typography.labelSmall,
                                color = vc.muted,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    itemsIndexed(selectedSpecs, key = { _, item -> "sel_${item.exerciseId}" }) { index, spec ->
                        SelectedPlanExerciseCard(
                            orderIndex = index + 1,
                            spec = spec,
                            canMoveUp = index > 0,
                            canMoveDown = index < selectedSpecs.lastIndex,
                            onMoveUp = {
                                if (index > 0) {
                                    haptics.select()
                                    val moved = selectedSpecs.removeAt(index)
                                    selectedSpecs.add(index - 1, moved)
                                }
                            },
                            onMoveDown = {
                                if (index < selectedSpecs.lastIndex) {
                                    haptics.select()
                                    val moved = selectedSpecs.removeAt(index)
                                    selectedSpecs.add(index + 1, moved)
                                }
                            },
                            onChangeSets = { delta ->
                                val idx = selectedSpecs.indexOfFirst { it.exerciseId == spec.exerciseId }
                                if (idx >= 0) {
                                    haptics.select()
                                    val cur = selectedSpecs[idx]
                                    selectedSpecs[idx] = cur.copy(sets = (cur.sets + delta).coerceIn(1, 10))
                                }
                            },
                            onChangeReps = { delta ->
                                val idx = selectedSpecs.indexOfFirst { it.exerciseId == spec.exerciseId }
                                if (idx >= 0) {
                                    haptics.select()
                                    val cur = selectedSpecs[idx]
                                    val nextMin = (cur.minReps + delta).coerceIn(1, 30)
                                    val nextMax = (cur.maxReps + delta).coerceIn(nextMin, 40)
                                    selectedSpecs[idx] = cur.copy(minReps = nextMin, maxReps = nextMax)
                                }
                            },
                            onChangeRest = { delta ->
                                val idx = selectedSpecs.indexOfFirst { it.exerciseId == spec.exerciseId }
                                if (idx >= 0) {
                                    haptics.select()
                                    val cur = selectedSpecs[idx]
                                    selectedSpecs[idx] = cur.copy(restSeconds = (cur.restSeconds + delta).coerceIn(30, 300))
                                }
                            },
                            onRemove = {
                                haptics.tap()
                                selectedSpecs.removeAll { it.exerciseId == spec.exerciseId }
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                item(key = "catalog_header") {
                    Text(
                        text = "EXERCISE CATALOG (${filteredExercises.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }

                if (filteredExercises.isEmpty()) {
                    item(key = "catalog_empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(vc.surfaceElevated)
                                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SearchOff,
                                contentDescription = "No exercises found",
                                tint = vc.muted,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = "No matching exercises",
                                style = MaterialTheme.typography.titleSmall,
                                color = vc.foreground,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Try a different keyword or switch back to All muscles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted,
                                textAlign = TextAlign.Center
                            )
                            TextButton(
                                onClick = {
                                    haptics.tap()
                                    searchQuery = ""
                                    selectedFilter = "All"
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Reset Filters", color = vc.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    items(filteredExercises, key = { "cat_${it.id}" }) { ex ->
                        val alreadyAdded = ex.id in selectedIds
                        Surface(
                            onClick = {
                                haptics.select()
                                if (alreadyAdded) {
                                    selectedSpecs.removeAll { it.exerciseId == ex.id }
                                } else {
                                    selectedSpecs.add(
                                        CustomPlanExerciseSpec(
                                            exerciseId = ex.id,
                                            name = ex.name,
                                            primaryMuscleKey = ex.primaryMuscle,
                                            sets = ex.defaultSets.coerceIn(1, 10),
                                            minReps = ex.minReps.coerceIn(1, 30),
                                            maxReps = ex.maxReps.coerceIn(ex.minReps.coerceIn(1, 30), 40),
                                            restSeconds = ex.restSeconds.coerceIn(30, 300)
                                        )
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (alreadyAdded) vc.accentSoft else vc.surfaceElevated,
                            border = BorderStroke(1.dp, if (alreadyAdded) vc.accent else vc.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .minimumInteractiveComponentSize()
                                .testTag("plan_builder_exercise_${ex.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = ex.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = vc.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${ex.filterGroup} · ${ex.equipment} · ${ex.defaultSets}×${ex.minReps}-${ex.maxReps}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vc.muted
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (alreadyAdded) vc.accent else vc.surfaceField,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (alreadyAdded) Icons.Filled.Check else Icons.Filled.Add,
                                            contentDescription = if (alreadyAdded) "Remove ${ex.name}" else "Add ${ex.name}",
                                            tint = if (alreadyAdded) vc.onAccent else vc.foreground,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedSpecs.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = vc.accentSoft,
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("plan_builder_summary_strip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedSpecs.size} ${if (selectedSpecs.size == 1) "exercise" else "exercises"} · $totalSets working sets",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = vc.accent
                        )
                        Text(
                            text = "~$estimatedMinutes min",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = vc.foreground
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { buildAndSubmit(launchNow = false) },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (canSubmit) vc.accent.copy(alpha = 0.6f) else vc.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("plan_builder_save_button")
                ) {
                    Text("Save Plan", color = if (canSubmit) vc.accent else vc.muted, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { buildAndSubmit(launchNow = true) },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = vc.accent,
                        contentColor = vc.onAccent,
                        disabledContainerColor = vc.surfaceElevated,
                        disabledContentColor = vc.muted
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("plan_builder_start_now_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Save & Start", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SelectedPlanExerciseCard(
    orderIndex: Int,
    spec: CustomPlanExerciseSpec,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onChangeSets: (Int) -> Unit,
    onChangeReps: (Int) -> Unit,
    onChangeRest: (Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(vc.surfaceElevated)
            .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.4f)), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(vc.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$orderIndex",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = vc.accent
                )
            }
            Text(
                text = spec.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = vc.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                modifier = Modifier.testTag("plan_builder_up_${spec.exerciseId}")
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowUpward,
                    contentDescription = "Move ${spec.name} up",
                    tint = if (canMoveUp) vc.foreground else vc.muted.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                modifier = Modifier.testTag("plan_builder_down_${spec.exerciseId}")
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowDownward,
                    contentDescription = "Move ${spec.name} down",
                    tint = if (canMoveDown) vc.foreground else vc.muted.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("plan_builder_remove_${spec.exerciseId}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Remove ${spec.name}",
                    tint = vc.dangerText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PlanStepperRow(
                label = "SETS",
                valueText = "${spec.sets} sets",
                onMinus = { onChangeSets(-1) },
                onPlus = { onChangeSets(1) },
                minusEnabled = spec.sets > 1,
                plusEnabled = spec.sets < 10
            )
            PlanStepperRow(
                label = "REPS",
                valueText = "${spec.minReps}–${spec.maxReps} reps",
                onMinus = { onChangeReps(-1) },
                onPlus = { onChangeReps(1) },
                minusEnabled = spec.minReps > 1,
                plusEnabled = spec.maxReps < 40
            )
            PlanStepperRow(
                label = "REST",
                valueText = "${spec.restSeconds}s rest",
                onMinus = { onChangeRest(-15) },
                onPlus = { onChangeRest(15) },
                minusEnabled = spec.restSeconds > 30,
                plusEnabled = spec.restSeconds < 300
            )
        }
    }
}

@Composable
private fun PlanStepperRow(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusEnabled: Boolean,
    plusEnabled: Boolean
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(vc.background)
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = vc.muted
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onMinus,
                enabled = minusEnabled,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Decrease $label",
                    tint = if (minusEnabled) vc.foreground else vc.muted.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = vc.foreground,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 84.dp)
            )
            IconButton(
                onClick = onPlus,
                enabled = plusEnabled,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Increase $label",
                    tint = if (plusEnabled) vc.accent else vc.muted.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
