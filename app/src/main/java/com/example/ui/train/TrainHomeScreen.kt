package com.example.ui.train

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewAgenda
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
 * Minimal, zero-scroll single-screen Train Cockpit for Veerya Charya.
 * Designed to fit cleanly in a single viewport with zero vertical scrolling:
 * 1. Compact top bar: TRAIN title + KG/LBS pill + tap-to-open Library trigger
 * 2. Resume strip (only when a workout is paused mid-session)
 * 3. Today's Split Hero Card (movement overview + tap-to-inspect recovery pill + primary Start CTA)
 * 4. Compact bottom utility bar (Splits · History) opening clean bottom sheets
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
    val todayTargetMuscles = remember(autoSplit) {
        autoSplit.exercises.map { it.primaryMuscle }.toSet()
    }
    val avgReadinessPct = remember(fatigueMap, todayTargetMuscles) {
        val sample = if (todayTargetMuscles.isNotEmpty()) todayTargetMuscles.toList() else AnatomicalMuscle.entries
        val avgFatigue = sample.map { (fatigueMap[it] ?: 0f).coerceIn(0f, 1f) }.average().toFloat()
        ((1f - avgFatigue) * 100f).toInt().coerceIn(0, 100)
    }

    // Tap-to-open bottom sheets (zero clutter on main screen)
    var showLibrarySheet by remember { mutableStateOf(false) }
    var libraryFilter by remember { mutableStateOf(TrainMuscleFilter.ALL) }
    var libraryMuscle by remember { mutableStateOf<AnatomicalMuscle?>(null) }
    var showReadinessSheet by remember { mutableStateOf(false) }
    var showSplitsSheet by remember { mutableStateOf(false) }
    var showSplitBuilderSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var guideExercise by remember { mutableStateOf<CuratedExercise?>(null) }

    // Truly zero-scroll single-screen cockpit (no verticalScroll)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp)
            .testTag("train_home_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Minimal Header: TRAIN + KG/LBS pill + Compact Library bottom-sheet trigger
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
                    text = "Today's Split",
                    color = vc.foreground,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Compact KG / LBS segmented pill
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
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = unitOption.uppercase(Locale.US),
                                color = if (active) vc.onAccent else vc.muted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Compact Library bottom sheet trigger
                Row(
                    modifier = Modifier
                        .testTag("open_exercise_library_btn")
                        .clip(RoundedCornerShape(10.dp))
                        .background(cardBg)
                        .border(1.dp, hairline, RoundedCornerShape(10.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            libraryMuscle = null
                            libraryFilter = TrainMuscleFilter.ALL
                            showLibrarySheet = true
                        }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = "Open Exercise Library",
                        tint = vc.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Library",
                        color = vc.foreground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. Crash-safe Active Session Resume Strip (only shown if mid-workout)
        if (activeSessionDraft != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("resume_active_session_banner")
                    .clip(RoundedCornerShape(14.dp))
                    .background(vc.accent.copy(alpha = if (vc.isDark) 0.18f else 0.11f))
                    .border(1.25.dp, vc.accent, RoundedCornerShape(14.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onResumeActiveSession()
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "IN PROGRESS",
                        color = vc.accent,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    )
                    Text(
                        text = "${activeSessionDraft.title} · ${activeSessionDraft.totalCompletedSets} sets",
                        color = vc.foreground,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(vc.accent)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Resume",
                        color = vc.onAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // 3. Single Focal Hero Card — Today's Split (or Completed State)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (workoutCompletedToday && activeSessionDraft == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workout_completed_collapsed_bar")
                        .clip(RoundedCornerShape(22.dp))
                        .background(cardBg)
                        .border(1.dp, vc.accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Workout complete",
                                tint = vc.accent,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "TODAY COMPLETE",
                                    color = vc.accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "$todaySetsCount sets · $todayCaloriesBurned kcal burned",
                                    color = vc.foreground,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .testTag("open_readiness_map_btn")
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (vc.isDark) Color(0xFF151519) else Color(0xFFF3F3F8))
                                .border(1.dp, hairline, RoundedCornerShape(9.dp))
                                .clickable { showReadinessSheet = true }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Body Map",
                                color = vc.muted,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.75.dp, color = hairline)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        todayWorkouts.take(4).forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = log.exercise,
                                    color = vc.foreground,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${log.sets}×${log.reps} · ${ProgressionEngine.formatWeight(log.weight, weightUnit)}",
                                    color = vc.muted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                .height(48.dp)
                                .testTag("bonus_session_button"),
                            shape = RoundedCornerShape(13.dp)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = vc.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bonus", color = vc.foreground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onOpenStoryShare,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = vc.accent,
                                contentColor = vc.onAccent
                            ),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp)
                                .testTag("completed_bar_share_story_button"),
                            shape = RoundedCornerShape(13.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Share Story", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auto_split_recommendation_card")
                        .clip(RoundedCornerShape(22.dp))
                        .background(cardBg)
                        .border(1.dp, hairline, RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Split tag + tap-to-open Readiness Body Map pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${autoSplit.splitType.uppercase(Locale.US)} · ~${autoSplit.estimatedMinutes} MIN",
                            color = vc.accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Row(
                            modifier = Modifier
                                .testTag("open_readiness_map_btn")
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    (if (avgReadinessPct >= 80) vc.green else vc.accent)
                                        .copy(alpha = if (vc.isDark) 0.16f else 0.10f)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showReadinessSheet = true
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "$avgReadinessPct% Ready",
                                color = if (avgReadinessPct >= 80) vc.green else vc.accent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open Muscle Readiness Map",
                                tint = if (avgReadinessPct >= 80) vc.green else vc.accent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // Split Title & Focus Summary
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = autoSplit.title,
                            color = vc.foreground,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = autoSplit.subtitle,
                            color = vc.muted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    HorizontalDivider(thickness = 0.75.dp, color = hairline)

                    // Crisp, compact 5-exercise overview (zero scroll, tap any row for form guide)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        autoSplit.exercises.take(5).forEachIndexed { idx, ex ->
                            val target = ProgressionEngine.computeDoubleProgressionTarget(
                                exercise = ex,
                                displayName = ex.name,
                                history = workouts,
                                unit = weightUnit
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { guideExercise = ex }
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        color = vc.accent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.width(14.dp)
                                    )
                                    Text(
                                        text = ex.name,
                                        color = vc.foreground,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = target.chipLabel,
                                    color = vc.muted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Primary Start CTA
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
                            .height(52.dp)
                            .testTag("start_auto_split_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Start Today's Session",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // 4. Compact Bottom Utility Row: Splits + History (each opens a crisp bottom sheet)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_splits_sheet_btn")
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardBg)
                    .border(1.dp, hairline, RoundedCornerShape(14.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showSplitsSheet = true
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewAgenda,
                        contentDescription = null,
                        tint = vc.accent,
                        modifier = Modifier.size(17.dp)
                    )
                    Column {
                        Text(
                            text = "Splits",
                            color = vc.foreground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (customSplits.isEmpty()) "Custom" else "${customSplits.size} saved",
                            color = vc.muted,
                            fontSize = 10.5.sp
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = vc.muted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_history_sheet_btn")
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardBg)
                    .border(1.dp, hairline, RoundedCornerShape(14.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showHistorySheet = true
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = vc.accent,
                        modifier = Modifier.size(17.dp)
                    )
                    Column {
                        Text(
                            text = "History",
                            color = vc.foreground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${workouts.size} logged",
                            color = vc.muted,
                            fontSize = 10.5.sp
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = vc.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    // ─── TAP-TO-OPEN MUSCLE READINESS BODY MAP SHEET ───────────────────────────
    if (showReadinessSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var side by remember { mutableStateOf(AnatomySide.FRONT) }
        var tappedMuscle by remember { mutableStateOf<AnatomicalMuscle?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showReadinessSheet = false },
            sheetState = sheetState,
            containerColor = cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
                    .testTag("muscle_readiness_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "72H MUSCLE READINESS",
                            color = vc.accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = tappedMuscle?.label ?: "Tap any muscle to explore",
                            color = vc.foreground,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (vc.isDark) Color(0xFF151519) else Color(0xFFF0F0F5))
                            .border(1.dp, hairline, RoundedCornerShape(9.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AnatomySide.entries.forEach { s ->
                            val active = side == s
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (active) vc.accent else Color.Transparent)
                                    .clickable { side = s }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = s.label,
                                    color = if (active) vc.onAccent else vc.muted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (vc.isDark) Color(0xFF070709) else Color(0xFFF5F5F9))
                        .border(1.dp, hairline, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    HumanAnatomyCanvas(
                        side = side,
                        highlightedMuscles = tappedMuscle?.let { setOf(it) } ?: todayTargetMuscles,
                        fatigueMap = fatigueMap,
                        onTapMuscle = { tapped ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            tappedMuscle = if (tappedMuscle == tapped) null else tapped
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 8.dp)
                    )
                }

                tappedMuscle?.let { muscle ->
                    val fatigue = (fatigueMap[muscle] ?: 0f).coerceIn(0f, 1f)
                    val readiness = ((1f - fatigue) * 100f).toInt().coerceIn(0, 100)
                    Button(
                        onClick = {
                            showReadinessSheet = false
                            libraryMuscle = muscle
                            libraryFilter = muscle.filterGroup
                            showLibrarySheet = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = vc.accent,
                            contentColor = vc.onAccent
                        ),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text(
                            text = "${muscle.label} ($readiness% Ready) · Browse Exercises",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }

    // ─── TAP-TO-OPEN EXERCISE LIBRARY BOTTOM SHEET ─────────────────────────────
    if (showLibrarySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var searchQuery by remember { mutableStateOf("") }

        val filteredCatalog = remember(libraryFilter, libraryMuscle, searchQuery) {
            val base = when {
                libraryMuscle != null -> TrainCatalog36.forAnatomicalMuscle(libraryMuscle!!)
                else -> TrainCatalog36.forFilter(libraryFilter)
            }
            val q = searchQuery.trim().lowercase(Locale.US)
            if (q.isEmpty()) base
            else base.filter {
                it.name.lowercase(Locale.US).contains(q) ||
                    it.primaryMuscle.label.lowercase(Locale.US).contains(q) ||
                    it.filterGroup.label.lowercase(Locale.US).contains(q)
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showLibrarySheet = false },
            sheetState = sheetState,
            containerColor = cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.84f)
                    .padding(horizontal = 16.dp)
                    .testTag("exercise_library_sheet"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "EXERCISE LIBRARY",
                            color = vc.accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${filteredCatalog.size} movements${libraryMuscle?.let { " · ${it.label}" } ?: ""}",
                            color = vc.foreground,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (filteredCatalog.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .testTag("start_filtered_session_btn")
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(vc.accent)
                                    .clickable {
                                        val label = libraryMuscle?.label ?: libraryFilter.label
                                        showLibrarySheet = false
                                        onStartAutoSplit(
                                            "$label Focus Session",
                                            label,
                                            filteredCatalog.take(5)
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Train Top ${filteredCatalog.take(5).size}",
                                    color = vc.onAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        IconButton(
                            onClick = { showLibrarySheet = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close library", tint = vc.muted)
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(40) },
                    placeholder = { Text("Search 36 movements or muscle...", fontSize = 12.5.sp) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = vc.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("train_library_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TrainMuscleFilter.entries.forEach { filter ->
                        val active = libraryMuscle == null && libraryFilter == filter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (active) vc.accent
                                    else if (vc.isDark) Color(0xFF16161B) else Color(0xFFF1F1F6)
                                )
                                .border(1.dp, if (active) vc.accent else hairline, RoundedCornerShape(9.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    libraryMuscle = null
                                    libraryFilter = filter
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = filter.label,
                                color = if (active) vc.onAccent else vc.foreground,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (vc.isDark) Color(0xFF131317) else Color(0xFFF6F6FA))
                                .border(1.dp, hairline, RoundedCornerShape(14.dp))
                                .clickable { guideExercise = ex }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                Text(
                                    text = "${ex.primaryMuscle.label} · ${target.chipLabel}",
                                    color = vc.muted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { guideExercise = ex },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "Form guide",
                                        tint = vc.muted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(vc.accent.copy(alpha = 0.15f))
                                        .clickable {
                                            showLibrarySheet = false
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
                }
            }
        }
    }

    // ─── CUSTOM SPLITS BOTTOM SHEET ────────────────────────────────────────────
    if (showSplitsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSplitsSheet = false },
            sheetState = sheetState,
            containerColor = cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
                    .testTag("custom_splits_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CUSTOM SPLITS",
                            color = vc.accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Your Saved Blueprints",
                            color = vc.foreground,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Button(
                        onClick = {
                            showSplitsSheet = false
                            showSplitBuilderSheet = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = vc.accent,
                            contentColor = vc.onAccent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        modifier = Modifier.testTag("open_custom_split_builder_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Split", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                if (customSplits.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (vc.isDark) Color(0xFF141418) else Color(0xFFF6F6FA))
                            .border(1.dp, hairline, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "No custom splits yet. Tap New Split to create a Push, Pull, Legs, or Upper/Lower plan.",
                            color = vc.muted,
                            fontSize = 12.5.sp
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        customSplits.forEach { split ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (vc.isDark) Color(0xFF141418) else Color(0xFFF6F6FA))
                                    .border(1.dp, hairline, RoundedCornerShape(14.dp))
                                    .clickable {
                                        showSplitsSheet = false
                                        onStartCustomSplit(split)
                                    }
                                    .padding(horizontal = 13.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = split.name,
                                        color = vc.foreground,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${split.focusLabel} · ${split.exercises.size} movements",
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
                                            .clip(RoundedCornerShape(8.dp))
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
        }
    }

    // ─── WORKOUT HISTORY BOTTOM SHEET ──────────────────────────────────────────
    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
                    .testTag("workout_history_sheet"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "TRAINING LOG",
                            color = vc.accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Recent Sessions",
                            color = vc.foreground,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(onClick = { showHistorySheet = false }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close history", tint = vc.muted)
                    }
                }

                VeeryaDataTable(
                    columns = listOf(
                        VeeryaTableColumn("Exercise", weight = 1.65f),
                        VeeryaTableColumn("Sets", weight = 0.65f, alignment = TextAlign.Center),
                        VeeryaTableColumn("Load", weight = 0.90f, alignment = TextAlign.End),
                        VeeryaTableColumn("Burn", weight = 0.70f, alignment = TextAlign.End)
                    ),
                    rows = workouts.take(15).map { log ->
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

    // ─── EXERCISE FORM GUIDE SHEET ─────────────────────────────────────────────
    guideExercise?.let { ex ->
        ExerciseGuideBottomSheet(
            exercise = ex,
            onDismiss = { guideExercise = null }
        )
    }

    // ─── CUSTOM SPLIT BUILDER SHEET ────────────────────────────────────────────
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
                                    exercises = exercises,
                                    createdAtEpochMs = System.currentTimeMillis()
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
                    Text(
                        text = "Save Split (${selectedIds.size} Exercises)",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
