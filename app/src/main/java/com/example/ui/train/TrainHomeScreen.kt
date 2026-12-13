package com.example.ui.train

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveSessionDraft
import com.example.data.AnatomicalMuscle
import com.example.data.CuratedExercise
import com.example.data.CustomSplitExercise
import com.example.data.CustomWorkoutSplit
import com.example.data.DateUtils
import com.example.data.TrainCatalog36
import com.example.data.TrainMuscleFilter
import com.example.data.WorkoutLog
import com.example.domain.ProgressionEngine
import com.example.ui.components.VeeryaDataTable
import com.example.ui.components.VeeryaTableCell
import com.example.ui.components.VeeryaTableColumn
import com.example.ui.components.VeeryaTableRowData
import com.example.ui.theme.VeeryaTheme
import java.util.Locale
import java.util.UUID

/**
 * Clean Greenfield Train Hub Screen for Veerya Charya.
 * Features:
 * - Header with crisp KG / LBS toggle & + Custom Split Builder CTA
 * - Auto-Resume Banner if an ActiveSessionDraft is in progress
 * - Collapsed "Your workout is complete" bar once today's session is finished (tap to expand + Bonus Session + Share Story)
 * - Real Human Anatomy Canvas (FRONT/BACK) synchronized bidirectionally with Quick-Filter Pills
 * - Recovery-Aware Auto-Split Generator & Custom Splits rendered in Theme-Reactive VeeryaDataTables
 * - Offline 36-Exercise Curated Library with Guide sheets + Workout History Table
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainHomeScreen(
    workouts: List<WorkoutLog>,
    customSplits: List<CustomWorkoutSplit>,
    activeSessionDraft: ActiveSessionDraft?,
    weightUnit: String,
    todayCaloriesBurned: Int,
    onToggleWeightUnit: (String) -> Unit,
    onStartAutoSplit: (title: String, splitType: String, exercises: List<CuratedExercise>) -> Unit,
    onStartCustomSplit: (CustomWorkoutSplit) -> Unit,
    onResumeActiveSession: () -> Unit,
    onSaveCustomSplit: (CustomWorkoutSplit) -> Unit,
    onDeleteCustomSplit: (String) -> Unit,
    onOpenStoryShare: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptic = LocalHapticFeedback.current
    val todayKey = remember { DateUtils.localDateKey() }

    val canvasBg = if (vc.isDark) Color(0xFF000000) else Color(0xFFF8F8FA)
    val cardBg = if (vc.isDark) Color(0xFF0D0D0D) else Color(0xFFFFFFFF)
    val hairline = if (vc.isDark) Color(0xFF1F1F24) else Color(0xFFE2E2E6)

    val todayWorkouts = remember(workouts, todayKey) { workouts.filter { it.date == todayKey } }
    val workoutCompletedToday = todayWorkouts.isNotEmpty()
    val todaySetsCount = remember(todayWorkouts) { todayWorkouts.sumOf { it.sets.coerceAtLeast(1) } }

    val fatigueMap = remember(workouts) { ProgressionEngine.compute72HourMuscleFatigue(workouts) }
    val autoSplit = remember(workouts, fatigueMap) {
        ProgressionEngine.generateRecoveryAwareAutoSplit(workouts, fatigueMap)
    }

    var selectedFilter by remember { mutableStateOf(TrainMuscleFilter.ALL) }
    var selectedMuscle by remember { mutableStateOf<AnatomicalMuscle?>(null) }
    var libraryQuery by remember { mutableStateOf("") }
    var completedSummaryExpanded by remember { mutableStateOf(false) }
    var showSplitBuilderSheet by remember { mutableStateOf(false) }
    var guideExercise by remember { mutableStateOf<CuratedExercise?>(null) }

    val filteredCatalog = remember(selectedFilter, selectedMuscle, libraryQuery) {
        val base = when {
            selectedMuscle != null -> TrainCatalog36.forAnatomicalMuscle(selectedMuscle!!)
            else -> TrainCatalog36.forFilter(selectedFilter)
        }
        val q = libraryQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) base
        else base.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.primaryMuscle.label.lowercase(Locale.US).contains(q) ||
                it.filterGroup.label.lowercase(Locale.US).contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .testTag("train_home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header + KG/LBS Toggle + Custom Split Builder button
        item(key = "train_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TRAIN",
                        color = vc.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "Strength Engine",
                        color = vc.foreground,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Crisp KG / LBS Segmented Header Toggle
                    Row(
                        modifier = Modifier
                            .testTag("train_unit_segmented_toggle")
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (vc.isDark) Color(0xFF151519) else Color(0xFFEEEEF3))
                            .border(1.dp, hairline, RoundedCornerShape(10.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("kg", "lbs").forEach { unitOption ->
                            val active = weightUnit.equals(unitOption, ignoreCase = true)
                            val pillBg by animateColorAsState(
                                targetValue = if (active) vc.accent else Color.Transparent,
                                label = "unit_toggle_bg"
                            )
                            Box(
                                modifier = Modifier
                                    .testTag("unit_toggle_$unitOption")
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(pillBg)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleWeightUnit(unitOption)
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = unitOption.uppercase(Locale.US),
                                    color = if (active) vc.onAccent else vc.muted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // + Split Builder pill
                    Box(
                        modifier = Modifier
                            .testTag("open_custom_split_builder_btn")
                            .clip(RoundedCornerShape(10.dp))
                            .background(vc.accent)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showSplitBuilderSheet = true
                            }
                            .padding(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Create custom split",
                                tint = vc.onAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Split",
                                color = vc.onAccent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // 2. Crash-Safe Active Session Auto-Resume Banner
        if (activeSessionDraft != null) {
            item(key = "active_session_resume_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_active_session_banner")
                        .clip(RoundedCornerShape(16.dp))
                        .background(vc.accent.copy(alpha = if (vc.isDark) 0.18f else 0.11f))
                        .border(1.25.dp, vc.accent, RoundedCornerShape(16.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onResumeActiveSession()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SESSION IN PROGRESS",
                            color = vc.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp
                        )
                        Text(
                            text = "${activeSessionDraft.title} · ${activeSessionDraft.totalCompletedSets} sets done",
                            color = vc.foreground,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(vc.accent)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Resume",
                            color = vc.onAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // 3. Collapsed "Your workout is complete" Bar once today's workout is logged
        if (workoutCompletedToday && activeSessionDraft == null) {
            item(key = "today_completed_bar") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workout_completed_collapsed_bar")
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(1.dp, vc.accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { completedSummaryExpanded = !completedSummaryExpanded }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Workout complete",
                                tint = vc.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Your workout is complete",
                                    color = vc.foreground,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "$todaySetsCount sets · $todayCaloriesBurned kcal burned today",
                                    color = vc.muted,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        Icon(
                            imageVector = if (completedSummaryExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Expand today's workout summary",
                            tint = vc.muted
                        )
                    }

                    AnimatedVisibility(
                        visible = completedSummaryExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(thickness = 0.75.dp, color = hairline)
                            VeeryaDataTable(
                                columns = listOf(
                                    VeeryaTableColumn("Logged Today", weight = 1.6f),
                                    VeeryaTableColumn("Sets", weight = 0.55f, alignment = TextAlign.Center),
                                    VeeryaTableColumn("Top Load", weight = 0.95f, alignment = TextAlign.End)
                                ),
                                rows = todayWorkouts.take(6).map { log ->
                                    VeeryaTableRowData(
                                        id = log.id,
                                        cells = listOf(
                                            VeeryaTableCell(log.exercise, isPrimary = true),
                                            VeeryaTableCell("${log.sets}×${log.reps}", isMonospace = true),
                                            VeeryaTableCell(ProgressionEngine.formatWeight(log.weight, weightUnit), isMonospace = true)
                                        )
                                    )
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onStartAutoSplit(
                                            "Bonus ${autoSplit.splitType} Session",
                                            autoSplit.splitType,
                                            autoSplit.exercises
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bonus_session_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Bolt, contentDescription = null, tint = vc.accent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Bonus Session", color = vc.foreground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onOpenStoryShare,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = vc.accent,
                                        contentColor = vc.onAccent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("completed_bar_share_story_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Share Story", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Interactive Real Human Anatomy Selector + Bidirectional Quick-Filter Pills
        item(key = "anatomy_selector") {
            HumanAnatomySelectorCard(
                selectedFilter = selectedFilter,
                selectedMuscle = selectedMuscle,
                fatigueMap = fatigueMap,
                onSelectFilter = { filter ->
                    selectedFilter = filter
                    selectedMuscle = null
                },
                onSelectMuscle = { muscle ->
                    if (selectedMuscle == muscle) {
                        selectedMuscle = null
                    } else {
                        selectedMuscle = muscle
                        selectedFilter = muscle.filterGroup
                    }
                }
            )
        }

        // 5. Recovery-Aware Auto-Split Card (hidden into collapsed bar if done unless user expands/wants Bonus)
        if (!workoutCompletedToday) {
            item(key = "auto_split_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auto_split_recommendation_card")
                        .clip(RoundedCornerShape(20.dp))
                        .background(cardBg)
                        .border(1.dp, hairline, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "RECOVERY-MATCHED AUTO SPLIT",
                                color = vc.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = autoSplit.title,
                                color = vc.foreground,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = autoSplit.subtitle,
                                color = vc.muted,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    // Theme-Reactive Auto-Split Preview Table
                    VeeryaDataTable(
                        columns = listOf(
                            VeeryaTableColumn("Movement", weight = 1.7f),
                            VeeryaTableColumn("Target", weight = 1.1f, alignment = TextAlign.End)
                        ),
                        rows = autoSplit.exercises.map { ex ->
                            val target = ProgressionEngine.computeDoubleProgressionTarget(
                                exercise = ex,
                                displayName = ex.name,
                                history = workouts,
                                unit = weightUnit
                            )
                            VeeryaTableRowData(
                                id = ex.id,
                                onClick = { guideExercise = ex },
                                cells = listOf(
                                    VeeryaTableCell(
                                        text = ex.name,
                                        subtext = "${ex.primaryMuscle.label} · 3–5 × ${ex.repRangeLabel}",
                                        isPrimary = true
                                    ),
                                    VeeryaTableCell(
                                        text = "",
                                        badgeText = target.chipLabel,
                                        badgeIsAccent = target.isWeightBump
                                    )
                                )
                            )
                        },
                        testTag = "auto_split_table"
                    )

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onStartAutoSplit(autoSplit.title, autoSplit.splitType, autoSplit.exercises)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = vc.accent,
                            contentColor = vc.onAccent
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_auto_split_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Start ${autoSplit.splitType} Session (~${autoSplit.estimatedMinutes}m)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // 6. Custom Splits Table
        item(key = "custom_splits_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CUSTOM SPLITS",
                        color = vc.accent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = "+ Build New",
                        color = vc.accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { showSplitBuilderSheet = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                if (customSplits.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardBg)
                            .border(1.dp, hairline, RoundedCornerShape(16.dp))
                            .clickable { showSplitBuilderSheet = true }
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "No custom splits yet. Tap + Split to craft your own Push, Pull, Legs, or Upper/Lower blueprint.",
                            color = vc.muted,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    customSplits.forEach { split ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(cardBg)
                                .border(1.dp, hairline, RoundedCornerShape(16.dp))
                                .clickable { onStartCustomSplit(split) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = split.name,
                                    color = vc.foreground,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${split.focusLabel} · ${split.exercises.size} movements · Tap to launch",
                                    color = vc.muted,
                                    fontSize = 11.5.sp
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onDeleteCustomSplit(split.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete split",
                                        tint = vc.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(vc.accent.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Start",
                                        color = vc.accent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Curated 36-Exercise Library filtered live by Anatomy Canvas & Pills
        item(key = "exercise_library_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EXERCISE LIBRARY (${filteredCatalog.size})",
                        color = vc.accent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp
                    )
                    if (filteredCatalog.isNotEmpty()) {
                        Text(
                            text = "Start Filtered (${filteredCatalog.take(5).size})",
                            color = vc.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .testTag("start_filtered_session_btn")
                                .clickable {
                                    val label = selectedMuscle?.label ?: selectedFilter.label
                                    onStartAutoSplit(
                                        "$label Focus Session",
                                        label,
                                        filteredCatalog.take(5)
                                    )
                                }
                        )
                    }
                }

                OutlinedTextField(
                    value = libraryQuery,
                    onValueChange = { libraryQuery = it.take(40) },
                    placeholder = { Text("Search 36 movements or target muscle...", fontSize = 12.5.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = vc.muted, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("train_library_search_input")
                )
            }
        }

        items(filteredCatalog, key = { it.id }) { ex ->
            val target = ProgressionEngine.computeDoubleProgressionTarget(
                exercise = ex,
                displayName = ex.name,
                history = workouts,
                unit = weightUnit
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(cardBg)
                    .border(1.dp, hairline, RoundedCornerShape(15.dp))
                    .clickable { guideExercise = ex }
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ex.name,
                        color = vc.foreground,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${ex.primaryMuscle.label} · ${if (ex.isCompound) "Compound" else "Isolation"}",
                            color = vc.muted,
                            fontSize = 11.sp
                        )
                        Text(
                            text = target.chipLabel,
                            color = vc.accent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { guideExercise = ex },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Exercise Guide",
                            tint = vc.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(vc.accent.copy(alpha = 0.14f))
                            .clickable {
                                onStartAutoSplit(ex.name, ex.filterGroup.label, listOf(ex))
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Train",
                            color = vc.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // 8. Theme-Reactive Recent Workout History Table
        item(key = "recent_workout_history_table") {
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "RECENT TRAINING LOG",
                    color = vc.accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp
                )
                VeeryaDataTable(
                    columns = listOf(
                        VeeryaTableColumn("Exercise", weight = 1.65f),
                        VeeryaTableColumn("Sets", weight = 0.65f, alignment = TextAlign.Center),
                        VeeryaTableColumn("Load", weight = 0.90f, alignment = TextAlign.End),
                        VeeryaTableColumn("Burn", weight = 0.70f, alignment = TextAlign.End)
                    ),
                    rows = workouts.take(10).map { log ->
                        VeeryaTableRowData(
                            id = log.id,
                            cells = listOf(
                                VeeryaTableCell(log.exercise, subtext = log.date, isPrimary = true),
                                VeeryaTableCell("${log.sets}×${log.reps}", isMonospace = true),
                                VeeryaTableCell(ProgressionEngine.formatWeight(log.weight, weightUnit), isMonospace = true),
                                VeeryaTableCell("${log.caloriesBurned}k", isMonospace = true)
                            )
                        )
                    },
                    emptyMessage = "Complete your first session to populate history.",
                    testTag = "train_history_data_table"
                )
            }
        }
    }

    // Exercise Guide Modal Sheet
    guideExercise?.let { ex ->
        ExerciseGuideBottomSheet(
            exercise = ex,
            onDismiss = { guideExercise = null }
        )
    }

    // Offline Custom Split Builder Modal Sheet
    if (showSplitBuilderSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var splitName by remember { mutableStateOf("") }
        var focusLabel by remember { mutableStateOf("Push") }
        val selectedIds = remember { mutableStateListOf<String>() }

        ModalBottomSheet(
            onDismissRequest = { showSplitBuilderSheet = false },
            sheetState = sheetState,
            containerColor = cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
                    .testTag("custom_split_builder_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "CUSTOM SPLIT BUILDER",
                    color = vc.accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp
                )
                Text(
                    text = "Craft your offline blueprint",
                    color = vc.foreground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                OutlinedTextField(
                    value = splitName,
                    onValueChange = { splitName = it.take(44) },
                    label = { Text("Split Name (e.g., Heavy Upper A)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_split_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Push", "Pull", "Legs", "Upper", "Lower", "Full").forEach { tag ->
                        val active = focusLabel == tag
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) vc.accent else if (vc.isDark) Color(0xFF17171C) else Color(0xFFF0F0F5))
                                .clickable { focusLabel = tag }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = tag,
                                color = if (active) vc.onAccent else vc.foreground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text(
                    text = "SELECT MOVEMENTS (${selectedIds.size} SELECTED)",
                    color = vc.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TrainCatalog36.ALL.forEach { ex ->
                        val picked = ex.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (picked) vc.accent.copy(alpha = 0.16f)
                                    else if (vc.isDark) Color(0xFF141418) else Color(0xFFF6F6FA)
                                )
                                .border(1.dp, if (picked) vc.accent else hairline, RoundedCornerShape(11.dp))
                                .clickable {
                                    if (picked) selectedIds.remove(ex.id)
                                    else if (selectedIds.size < 10) selectedIds.add(ex.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.name,
                                    color = if (picked) vc.accent else vc.foreground,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${ex.filterGroup.label} · ${ex.primaryMuscle.label}",
                                    color = vc.muted,
                                    fontSize = 10.5.sp
                                )
                            }
                            Text(
                                text = if (picked) "ADDED ✓" else "+ ADD",
                                color = if (picked) vc.accent else vc.muted,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val exercises = selectedIds.mapNotNull { id ->
                            TrainCatalog36.byId(id)?.let { ex ->
                                CustomSplitExercise(
                                    exerciseId = ex.id,
                                    name = ex.name,
                                    primaryMuscleKey = ex.primaryMuscle.name,
                                    sets = 5,
                                    minReps = ex.minReps,
                                    maxReps = ex.maxReps,
                                    restSeconds = 90
                                )
                            }
                        }
                        if (splitName.isNotBlank() && exercises.isNotEmpty()) {
                            onSaveCustomSplit(
                                CustomWorkoutSplit(
                                    id = UUID.randomUUID().toString(),
                                    name = splitName.trim(),
                                    focusLabel = focusLabel,
                                    exercises = exercises
                                )
                            )
                            showSplitBuilderSheet = false
                        }
                    },
                    enabled = splitName.isNotBlank() && selectedIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = vc.accent,
                        contentColor = vc.onAccent
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_custom_split_button")
                ) {
                    Text("Save Custom Split", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
