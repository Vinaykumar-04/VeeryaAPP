package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExerciseRecordInfo
import com.example.data.SplitDayPlan
import com.example.data.SplitExerciseItem
import com.example.data.TrainingDiscipline
import com.example.data.TrainingIntelligence
import com.example.data.TrainingProfile
import com.example.data.WorkoutLog
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import kotlin.math.roundToInt

/**
 * Minimal Tap-to-Expand collapsible card shared across Train Hub and Home Tab.
 * Keeps screens uncluttered at rest while expanding smoothly on tap.
 */
@Composable
fun TapToExpandCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null,
    accentHighlight: Boolean = false,
    headerTestTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "tap_expand_chevron"
    )

    LumaBentoCard(
        accentHighlight = accentHighlight,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clickable {
                    haptics.tap()
                    onToggleExpand()
                }
                .then(if (headerTestTag != null) Modifier.testTag(headerTestTag) else Modifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IosIconTile(
                icon = icon,
                backgroundColor = iconTint,
                size = 36.dp,
                iconSize = 18.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!trailingBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = vc.surfaceField,
                    border = BorderStroke(1.dp, vc.border)
                ) {
                    Text(
                        text = trailingBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = vc.foreground,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = vc.muted,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(chevronRotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                IosHairlineDivider(insetStart = 0.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    content = content
                )
            }
        }
    }
}

/**
 * Single minimized bar shown once today's workout is complete.
 * Tapping expands today's completed summary with a "Bonus Session" button that asks
 * confirmation via a Frosted Glass pop-up before starting the next split day early.
 */
@Composable
fun CompletedWorkoutCollapsedBar(
    completedDayTitle: String,
    todayLogs: List<WorkoutLog>,
    todayTotalSets: Int,
    todayCaloriesBurned: Int,
    nextDayNumber: Int,
    nextDayTitle: String,
    onRequestBonusSession: () -> Unit,
    onShareCompletedWorkout: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "completed_bar_chevron"
    )

    LumaBentoCard(
        accentHighlight = false,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.testTag("train_workout_complete_collapsed_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable {
                    haptics.tap()
                    expanded = !expanded
                }
                .testTag("train_workout_complete_bar_toggle")
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(vc.green.copy(alpha = 0.18f))
                    .border(BorderStroke(1.dp, vc.green.copy(alpha = 0.55f)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Workout complete",
                    tint = vc.green,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Your workout is complete",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$completedDayTitle · $todayTotalSets sets · ~$todayCaloriesBurned kcal",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.green,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse summary" else "Expand summary",
                tint = vc.muted,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(chevronRotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosHairlineDivider(insetStart = 0.dp)

                // Compact Summary Metrics Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(vc.surfaceField)
                        .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CompactSummaryMetric(value = "${todayLogs.size}", label = "EXERCISES", modifier = Modifier.weight(1f))
                    CompactSummaryMetric(value = "$todayTotalSets", label = "SETS", modifier = Modifier.weight(1f))
                    CompactSummaryMetric(value = "$todayCaloriesBurned", label = "KCAL", modifier = Modifier.weight(1f))
                }

                if (todayLogs.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        todayLogs.take(5).forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = vc.green,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = log.exercise,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vc.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${log.sets}×${log.reps}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = vc.muted
                                )
                            }
                        }
                    }
                }

                if (onShareCompletedWorkout != null) {
                    PrimaryAccentButton(
                        text = "Share Today's Workout Story",
                        icon = Icons.Filled.Share,
                        onClick = {
                            haptics.select()
                            onShareCompletedWorkout()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("train_completed_share_story_button")
                    )
                }

                // Bonus Session Button (Opens Frosted Glass confirmation pop-up)
                IosSecondaryButton(
                    text = "Bonus Session · Unlock Day $nextDayNumber",
                    icon = Icons.Filled.Bolt,
                    onClick = {
                        haptics.select()
                        onRequestBonusSession()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("train_bonus_session_button")
                )

                Text(
                    text = "Next up tomorrow: Day $nextDayNumber · $nextDayTitle",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted
                )
            }
        }
    }
}

@Composable
private fun CompactSummaryMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = vc.foreground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted
        )
    }
}

/**
 * Two sleek gateway tiles on the Minimal Train Hub launching the dedicated Planner and Library pages.
 */
@Composable
fun TrainHubQuickPagesRow(
    splitLabel: String,
    daysPerWeek: Int,
    onOpenPlanner: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LumaBentoCard(
            onClick = {
                haptics.select()
                onOpenPlanner()
            },
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("train_open_planner_page_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosIconTile(
                    icon = Icons.Filled.CalendarMonth,
                    backgroundColor = vc.accent,
                    size = 34.dp,
                    iconSize = 17.dp
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open Workout Planner",
                    tint = vc.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Planner",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = vc.foreground,
                maxLines = 1
            )
            Text(
                text = "$splitLabel · ${daysPerWeek}d",
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        LumaBentoCard(
            onClick = {
                haptics.select()
                onOpenLibrary()
            },
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("train_open_library_page_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosIconTile(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    backgroundColor = vc.cyan,
                    size = 34.dp,
                    iconSize = 17.dp
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open Exercise Library",
                    tint = vc.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Library",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = vc.foreground,
                maxLines = 1
            )
            Text(
                text = "3D Muscles & Form",
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Minimal Tap-to-Expand Today's Split Card on the Train Hub.
 * Collapsed shows Day title, focus muscles, progress, and a 1-tap "Start Flow" button.
 * Tapping the header expands the full exercise list with Swap, How-to-do, and quick check-offs.
 */
@Composable
fun MinimalTodaySplitHubCard(
    profile: TrainingProfile,
    todayKey: String,
    isRefiningPlan: Boolean,
    recordIndex: Map<String, ExerciseRecordInfo>,
    weightUnit: String,
    todayLoggedExerciseKeys: Set<String>,
    onStartGuidedDay: (SplitDayPlan, Int) -> Unit,
    onStartSingleExercise: (SplitExerciseItem, String) -> Unit,
    onOpenHowToDo: (SplitExerciseItem, Int, Int) -> Unit,
    onMarkExerciseDone: (SplitExerciseItem, String) -> Unit,
    onSwapExercise: (dayNumber: Int, exerciseIndex: Int) -> Unit,
    onCompleteDay: () -> Unit,
    onOpenPlanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    val days = profile.weeklySplit
    if (days.isEmpty()) return

    val activeDayIdx = profile.displayedSplitDayIndex(todayKey)
    val activeDay = days.getOrElse(activeDayIdx) { days.first() }
    val isLbs = weightUnit == "lbs"
    val completedTodayCount = activeDay.exercises.count { ex ->
        TrainingIntelligence.normalizeExerciseKey(ex.name) in todayLoggedExerciseKeys
    }

    var exercisesExpanded by remember(activeDay.dayNumber) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (exercisesExpanded) 180f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "today_split_chevron"
    )

    LumaBentoCard(
        accentHighlight = true,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.testTag("train_minimal_today_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillBadge(
                    text = "DAY ${activeDay.dayNumber} · ${activeDay.discipline.uppercase()}",
                    accentColor = when (activeDay.discipline) {
                        TrainingDiscipline.CALISTHENICS -> vc.cyan
                        TrainingDiscipline.STRENGTH -> vc.accent
                        else -> vc.amber
                    }
                )
                Text(
                    text = "${activeDay.estimatedMinutes} min · $completedTodayCount/${activeDay.exercises.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = activeDay.dayTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = vc.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (activeDay.focusMuscles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = activeDay.focusMuscles.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isRefiningPlan) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = vc.accent
                    )
                    Text(
                        text = "Refining personalized split…",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrimaryAccentButton(
                    text = if (completedTodayCount > 0) "Continue Flow" else "Start Workout",
                    icon = Icons.Filled.PlayArrow,
                    onClick = {
                        haptics.select()
                        onStartGuidedDay(activeDay, 0)
                    },
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("smart_today_start_button")
                )
                IosSecondaryButton(
                    text = "Done Day",
                    onClick = {
                        haptics.milestone()
                        onCompleteDay()
                    },
                    modifier = Modifier
                        .weight(0.85f)
                        .heightIn(min = 52.dp)
                        .testTag("smart_today_complete_day_button")
                )
            }
        }

        IosHairlineDivider(insetStart = 0.dp)

        // Tap-to-Expand Exercise List Toggle Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable {
                    haptics.tap()
                    exercisesExpanded = !exercisesExpanded
                }
                .testTag("train_today_exercises_expand_toggle")
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (exercisesExpanded) {
                    "Hide ${activeDay.exercises.size} exercises"
                } else {
                    "Tap to expand ${activeDay.exercises.size} exercises"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = readableAccentText(vc.accent, vc.isDark)
            )
            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = if (exercisesExpanded) "Collapse exercises" else "Expand exercises",
                tint = vc.muted,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(chevronRotation)
            )
        }

        AnimatedVisibility(
            visible = exercisesExpanded,
            enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                IosHairlineDivider(insetStart = 0.dp)
                activeDay.exercises.forEachIndexed { idx, ex ->
                    key(activeDay.dayNumber, ex.name, idx) {
                        val normalizedKey = TrainingIntelligence.normalizeExerciseKey(ex.name)
                        val isDoneToday = normalizedKey in todayLoggedExerciseKeys
                        val tickMotion = rememberTactileTickMotion(
                            checked = isDoneToday,
                            dimmedAlpha = 0.65f,
                            label = "minimal_split_ex_${activeDay.dayNumber}_$idx"
                        )
                        val history = recordIndex[normalizedKey]
                        val prescription = if (ex.holdSeconds > 0) {
                            "${ex.sets} × ${ex.holdSeconds}s hold"
                        } else {
                            "${ex.sets} × ${ex.reps} reps"
                        }
                        val prCompact = history?.let {
                            when {
                                it.bestHoldSeconds > 0 -> "PR ${it.bestHoldSeconds}s"
                                it.bestWeightKg > 0.0 -> {
                                    val prVal = if (isLbs) (it.bestWeightKg * 2.20462).roundToInt() else it.bestWeightKg.roundToInt()
                                    "PR $prVal $weightUnit"
                                }
                                else -> "PR ${it.bestBodyweightReps} reps"
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = tickMotion.rowScale
                                    scaleY = tickMotion.rowScale
                                }
                                .clickable {
                                    haptics.select()
                                    onStartGuidedDay(activeDay, idx)
                                }
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer { alpha = tickMotion.contentAlpha },
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDoneToday) vc.muted else vc.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (prCompact != null) "$prescription · $prCompact" else prescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDoneToday) vc.green else vc.muted.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (ex.swapOption.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            haptics.select()
                                            onSwapExercise(activeDay.dayNumber, idx)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("split_swap_ex_$idx")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = "Swap ${ex.name}",
                                            tint = vc.muted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        haptics.select()
                                        onOpenHowToDo(ex, activeDay.dayNumber, idx)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("split_howto_ex_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = "How to do ${ex.name}",
                                        tint = vc.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                TactileTickBadge(
                                    checked = isDoneToday,
                                    motion = tickMotion,
                                    checkedContainerColor = vc.green,
                                    uncheckedContainerColor = vc.accentSoft,
                                    checkedBorderColor = vc.green,
                                    uncheckedBorderColor = vc.accent.copy(alpha = 0.55f),
                                    checkedIconTint = Color.White,
                                    showCheckWhenUnchecked = true,
                                    uncheckedIconTint = vc.accent,
                                    badgeSize = 36.dp,
                                    haloContainerSize = 48.dp,
                                    iconSize = 17.dp,
                                    borderWidth = 1.2.dp,
                                    contentDescription = if (isDoneToday) "${ex.name} done" else "Mark ${ex.name} done",
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            if (!isDoneToday) {
                                                triggerTactileTickHaptic(
                                                    haptics = haptics,
                                                    platformHaptics = platformHaptics,
                                                    nowChecked = true,
                                                    isMilestone = (completedTodayCount + 1) >= activeDay.exercises.size
                                                )
                                                onMarkExerciseDone(ex, activeDay.discipline)
                                            } else {
                                                haptics.select()
                                                onStartSingleExercise(ex, activeDay.discipline)
                                            }
                                        }
                                        .testTag("split_done_ex_$idx")
                                )
                            }
                        }
                        if (idx < activeDay.exercises.lastIndex) {
                            IosHairlineDivider(insetStart = 16.dp)
                        }
                    }
                }

                IosHairlineDivider(insetStart = 0.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            onOpenPlanner()
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Browse all split days & variations in Planner",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.muted
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Planner",
                        tint = vc.muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Full-screen Weekly Split Day Browser & Swapper rendered inside the dedicated Workout Planner page.
 */
@Composable
fun PlannerWeeklyScheduleSection(
    profile: TrainingProfile,
    todayKey: String,
    isPro: Boolean,
    onEditSplitPlan: () -> Unit,
    onSwapExercise: (dayNumber: Int, exerciseIndex: Int) -> Unit,
    onOpenHowToDo: (SplitExerciseItem, Int, Int) -> Unit,
    onStartGuidedDay: (SplitDayPlan) -> Unit,
    onOpenPaywall: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val days = profile.weeklySplit

    if (!isPro) {
        ProLockedFeatureCard(
            title = "Personalized Weekly Splits",
            subtitle = "Unlock custom Calisthenics, Hypertrophy & Strength split schedules with day-by-day variations and smart exercise swaps.",
            icon = Icons.Filled.FitnessCenter,
            ctaLabel = "Unlock Split Planner",
            onUnlockClick = { onOpenPaywall("Personalized Weekly Split Planner") },
            modifier = modifier
        )
        return
    }

    if (days.isEmpty()) return

    val defaultDayIdx = profile.displayedSplitDayIndex(todayKey)
    var selectedIdx by remember(days.size, defaultDayIdx) { mutableIntStateOf(defaultDayIdx) }
    val selectedDay = days.getOrElse(selectedIdx) { days.first() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeading(
                title = "Weekly Split Schedule",
                trailing = "${days.size} days"
            )
        }

        // Day Selector Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            days.forEachIndexed { idx, day ->
                val isSelected = idx == selectedIdx
                val isTodaySlot = idx == defaultDayIdx
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isSelected) vc.accentSoft else vc.surfaceField)
                        .border(
                            BorderStroke(1.dp, if (isSelected) vc.accent else vc.border),
                            RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            haptics.select()
                            selectedIdx = idx
                        }
                        .testTag("planner_day_pill_${day.dayNumber}")
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isTodaySlot) "Day ${day.dayNumber} · Active" else "Day ${day.dayNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) readableAccentText(vc.accent, vc.isDark) else vc.muted
                    )
                }
            }
        }

        LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedDay.dayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = vc.foreground
                        )
                        if (selectedDay.focusMuscles.isNotEmpty()) {
                            Text(
                                text = selectedDay.focusMuscles.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.tap()
                            onEditSplitPlan()
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = vc.surfaceField,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("planner_edit_split_button")
                    ) {
                        Text(
                            text = "Edit Split",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = vc.foreground,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            IosHairlineDivider(insetStart = 0.dp)

            selectedDay.exercises.forEachIndexed { idx, ex ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.select()
                            onOpenHowToDo(ex, selectedDay.dayNumber, idx)
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${idx + 1}. ${ex.name}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = vc.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detail = if (ex.holdSeconds > 0) {
                            "${ex.sets} × ${ex.holdSeconds}s hold · ${ex.restSeconds}s rest"
                        } else {
                            "${ex.sets} × ${ex.reps} reps · ${ex.restSeconds}s rest"
                        }
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }

                    if (ex.swapOption.isNotBlank()) {
                        Surface(
                            onClick = {
                                haptics.select()
                                onSwapExercise(selectedDay.dayNumber, idx)
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = vc.surfaceField,
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("planner_swap_ex_${selectedDay.dayNumber}_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = "Swap variation",
                                    tint = vc.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Swap",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = vc.foreground
                                )
                            }
                        }
                    }
                }
                if (idx < selectedDay.exercises.lastIndex) {
                    IosHairlineDivider(insetStart = 16.dp)
                }
            }

            Box(modifier = Modifier.padding(16.dp)) {
                PrimaryAccentButton(
                    text = "Launch Day ${selectedDay.dayNumber} Flow",
                    icon = Icons.Filled.PlayArrow,
                    onClick = {
                        haptics.select()
                        onStartGuidedDay(selectedDay)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("planner_launch_day_flow_button")
                )
            }
        }
    }
}
