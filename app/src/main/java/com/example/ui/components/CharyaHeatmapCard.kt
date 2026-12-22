package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.DomainLogic
import com.example.data.Habit
import com.example.ui.haptics.LocalVeeryaHaptics
import java.util.Calendar

private val HeatmapCardBg = com.example.ui.theme.StudioPalette.StageSurface
private val HeatmapCardBorder = com.example.ui.theme.StudioPalette.BorderDark
private val HeatmapEmptyTile = com.example.ui.theme.StudioPalette.StageCrimsonEmpty
private val HeatmapFutureTile = com.example.ui.theme.StudioPalette.StageCrimsonFuture
private val HeatmapCrimson = com.example.ui.theme.CrimsonAccent
private val HeatmapMutedLabel = com.example.ui.theme.StudioPalette.TextMutedIos

private val DayAxisLabels = listOf("S", "M", "T", "W", "T", "F", "S")

private data class HeatmapCellData(
    val dateKey: String,
    val isToday: Boolean,
    val isFuture: Boolean
)

/**
 * Red 4-Month (or customizable 2-Month / 1-Month) GitHub-style Contribution Heatmap Habit Card.
 *
 * Strictly styled to Veerya Charya OLED tokens:
 * - `#0D0D0D` obsidian card with `1.dp #1F1F1F` border & `16.dp` radius
 * - Left circular check button (`32.dp` visual, `48.dp` touch target) filling solid `#E50914`
 *   with `#FFFFFF` checkmark and spring animation
 * - Bold `#FFFFFF` title + `#8E8E93` time window subtitle
 * - Right-aligned `X DAYS` streak counter + `#E50914` flame icon + edit button
 * - 7-row (`S M T W T F S`) contribution grid where tapping any day square toggles that day's log
 */
@Composable
fun CharyaContributionHabitCard(
    habit: Habit,
    todayCal: Calendar,
    todayKey: String,
    isMilestoneOnComplete: Boolean,
    onToggleDate: (dateKey: String) -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenWorkspace: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val completionSet = remember(habit.completions) { habit.completions.toHashSet() }
    val isDoneToday = todayKey in completionSet
    val dailyStreak = remember(habit, todayCal) {
        DomainLogic.getDailyStreak(habit, todayCal)
    }

    val weekCount = remember(habit.safeWindowMonths) {
        when (habit.safeWindowMonths) {
            1 -> 5
            2 -> 9
            else -> 16
        }
    }

    // Build weekCount columns x 7 rows (row 0 = Sunday .. row 6 = Saturday) ending on current week
    val weekColumns = remember(todayKey, weekCount) {
        val currentDow = todayCal.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun..6=Sat
        val currentWeekSunday = (todayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -currentDow)
        }
        val firstWeekSunday = (currentWeekSunday.clone() as Calendar).apply {
            add(Calendar.WEEK_OF_YEAR, -(weekCount - 1))
        }
        (0 until weekCount).map { wIdx ->
            (0..6).map { dIdx ->
                val cellCal = (firstWeekSunday.clone() as Calendar).apply {
                    add(Calendar.WEEK_OF_YEAR, wIdx)
                    add(Calendar.DAY_OF_YEAR, dIdx)
                }
                val key = DateUtils.localDateKey(cellCal)
                HeatmapCellData(
                    dateKey = key,
                    isToday = key == todayKey,
                    isFuture = key > todayKey
                )
            }
        }
    }

    val checkScale by animateFloatAsState(
        targetValue = if (isDoneToday) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = 0.45f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "habit_check_scale_${habit.id}"
    )
    val checkBg by animateColorAsState(
        targetValue = if (isDoneToday) HeatmapCrimson else com.example.ui.theme.StudioPalette.StageSlateTile,
        animationSpec = tween(200),
        label = "habit_check_bg_${habit.id}"
    )
    val checkBorder by animateColorAsState(
        targetValue = if (isDoneToday) HeatmapCrimson else com.example.ui.theme.StudioPalette.BorderSubtle,
        animationSpec = tween(200),
        label = "habit_check_border_${habit.id}"
    )

    val cardShape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(HeatmapCardBg)
            .border(BorderStroke(1.dp, HeatmapCardBorder), cardShape)
            .testTag("habit_card_${habit.id}")
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // HEADER ROW
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left circular check button (32dp visual circle inside 48dp touch target)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .testTag("habit_check_today_${habit.id}")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val nowMs = SystemClock.elapsedRealtime()
                        if (nowMs - lastTapMs < 220L) return@clickable
                        lastTapMs = nowMs
                        triggerTactileTickHaptic(
                            haptics = haptics,
                            platformHaptics = platformHaptics,
                            nowChecked = !isDoneToday,
                            isMilestone = !isDoneToday && isMilestoneOnComplete
                        )
                        onToggleDate(todayKey)
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        }
                        .clip(CircleShape)
                        .background(checkBg)
                        .border(BorderStroke(1.5.dp, checkBorder), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDoneToday) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Completed ${habit.title} today",
                            tint = com.example.ui.theme.ObsidianForeground,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Center title & time window subtitle (opens Day Workspace if provided)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            haptics.tap()
                            if (onOpenWorkspace != null) onOpenWorkspace() else onOpenCustomize()
                        }
                    ),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = com.example.ui.theme.ObsidianForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = habit.windowSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = HeatmapMutedLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (habit.reminderEnabled) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Reminder active",
                            tint = HeatmapCrimson.copy(alpha = 0.85f),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            // Right-aligned streak counter + crimson flame icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.testTag("habit_streak_${habit.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Streak flame",
                    tint = HeatmapCrimson,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$dailyStreak ${if (dailyStreak == 1) "DAY" else "DAYS"}",
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.example.ui.theme.ObsidianForeground,
                    maxLines = 1
                )
            }

            // Compact customize / edit / reorder trigger
            IconButton(
                onClick = {
                    haptics.tap()
                    onOpenCustomize()
                },
                modifier = Modifier
                    .size(36.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("habit_customize_${habit.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Customize ${habit.title}",
                    tint = HeatmapMutedLabel,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // INTERACTIVE DAY-BY-DAY CHECKLIST & FOCUS TIMER LAUNCHER STRIP
        if (onOpenWorkspace != null) {
            val todayKey = com.example.data.DateUtils.localDateKey()
            val activeDay = habit.effectiveUnlockedDay(todayKey)
            val activePlan = habit.planForDay(activeDay)
            val checkedCount = activePlan.items.count { it.isDone }
            val totalTasks = activePlan.items.size
            val completedToday = habit.hasCompletedAnyDayToday(todayKey)
            val taskSummary = when {
                completedToday && activeDay < habit.safeTargetDays -> "Done · Day ${activeDay + 1} tomorrow"
                completedToday -> "Goal complete"
                totalTasks > 0 -> "$checkedCount/$totalTasks tasks"
                else -> "Add Day $activeDay tasks"
            }

            Surface(
                onClick = {
                    haptics.select()
                    onOpenWorkspace()
                },
                shape = RoundedCornerShape(12.dp),
                color = com.example.ui.theme.StudioPalette.StageSurfaceChip,
                border = BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderChip),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_open_workspace_${habit.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Checklist,
                        contentDescription = "Open Day $activeDay checklist",
                        tint = HeatmapCrimson,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Day $activeDay/${habit.safeTargetDays} · $taskSummary",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = com.example.ui.theme.ObsidianForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = "Focus timer",
                            tint = HeatmapMutedLabel,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${habit.safeDailyFocusMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = HeatmapMutedLabel
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Open Charya workspace",
                        tint = HeatmapMutedLabel,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // 7-ROW CONTRIBUTION HEATMAP GRID (S M T W T F S)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            val axisWidth = 14.dp
            val axisGap = 6.dp
            val cellGap = 3.dp
            val availableGridWidth = (maxWidth - axisWidth - axisGap).coerceAtLeast(120.dp)
            val rawCellSize = (availableGridWidth - cellGap * (weekCount - 1)) / weekCount
            val cellSize = rawCellSize.coerceIn(10.dp, 20.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left S M T W T F S day-of-week axis
                Column(
                    modifier = Modifier.width(axisWidth),
                    verticalArrangement = Arrangement.spacedBy(cellGap),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DayAxisLabels.forEach { dayLetter ->
                        Box(
                            modifier = Modifier.height(cellSize),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayLetter,
                                fontSize = 9.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HeatmapMutedLabel,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(axisGap))

                // Week columns
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(cellGap)
                ) {
                    weekColumns.forEach { weekDays ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(cellGap)
                        ) {
                            weekDays.forEach { cell ->
                                val completed = cell.dateKey in completionSet
                                val tileColor by animateColorAsState(
                                    targetValue = when {
                                        cell.isFuture -> HeatmapFutureTile
                                        completed -> HeatmapCrimson
                                        else -> HeatmapEmptyTile
                                    },
                                    animationSpec = tween(160),
                                    label = "tile_${habit.id}_${cell.dateKey}"
                                )
                                val tileShape = RoundedCornerShape(3.dp)
                                Box(
                                    modifier = Modifier
                                        .size(cellSize)
                                        .clip(tileShape)
                                        .background(tileColor)
                                        .then(
                                            if (cell.isToday) {
                                                Modifier.border(
                                                    BorderStroke(1.dp, com.example.ui.theme.ObsidianForeground),
                                                    tileShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .then(
                                            if (!cell.isFuture) {
                                                Modifier
                                                    .testTag("habit_tile_${habit.id}_${cell.dateKey}")
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null
                                                    ) {
                                                        haptics.select()
                                                        onToggleDate(cell.dateKey)
                                                    }
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
