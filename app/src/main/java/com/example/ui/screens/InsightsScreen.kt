package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.DomainLogic
import com.example.data.Habit
import com.example.data.LearningGoal
import com.example.data.StepLog
import com.example.data.WellnessLog
import com.example.data.WorkoutLog
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosIconTile
import com.example.ui.components.IosLargeTitleHeader
import com.example.ui.components.IosSegmentedControl
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.LumaSmoothAreaChart
import com.example.ui.components.MinimalEmptyStateCard
import com.example.ui.components.PillBadge
import com.example.ui.components.ProLockedFeatureCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.rememberActiveDateKey
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class InsightStat(
    val label: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color
)

private data class ActivityEntry(
    val date: String,
    val type: String,
    val title: String,
    val icon: ImageVector,
    val color: Color
)

private data class DayRhythmPoint(
    val dayLabel: String,
    val count: Int,
    val isToday: Boolean
)

@Composable
fun InsightsScreen(
    habits: List<Habit>,
    workouts: List<WorkoutLog>,
    wellnessLogs: List<WellnessLog>,
    goals: List<LearningGoal>,
    stepLog: StepLog,
    isWideLayout: Boolean,
    isPro: Boolean = false,
    onOpenPaywall: (String?) -> Unit = {},
    backLabel: String = "Back",
    onBack: (() -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val todayKey = rememberActiveDateKey()
    val todayCal = remember(todayKey) { DateUtils.todayCalendar() }
    val todayDayJs = remember(todayKey) { DateUtils.dayOfWeekJs(todayCal) }
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    val scheduledToday = habits.filter { DomainLogic.isScheduledToday(it.schedule, todayDayJs, includeWeekly = true) }
    val completedHabits = scheduledToday.count { h ->
        if (h.schedule.isWeekly) DomainLogic.getWeeklyCount(h, todayCal) >= h.schedule.safeTarget
        else todayKey in h.completions
    }
    val habitRate = if (scheduledToday.isNotEmpty()) ((completedHabits.toFloat() / scheduledToday.size) * 100f).roundToInt() else 0

    val totalSets = workouts.sumOf { it.sets }
    val totalReps = workouts.sumOf { it.sets * it.reps }
    val totalVolume = workouts.sumOf { it.sets * it.reps * it.weight }.roundToInt()

    val avgSleep = if (wellnessLogs.isNotEmpty()) {
        String.format(Locale.US, "%.1f", wellnessLogs.sumOf { it.sleepHours } / wellnessLogs.size)
    } else "0"
    val avgWaterLiters = if (wellnessLogs.isNotEmpty()) {
        String.format(Locale.US, "%.1f", wellnessLogs.sumOf { it.effectiveWaterLiters } / wellnessLogs.size)
    } else "0.0"

    val completedGoals = goals.count { it.completed }
    val avgGoalProgress = if (goals.isNotEmpty()) (goals.sumOf { it.progress }.toFloat() / goals.size).roundToInt() else 0

    val streak = remember(habits, workouts, wellnessLogs, goals, stepLog, todayCal) {
        DomainLogic.calculateOverallStreak(habits, workouts, wellnessLogs, goals, stepLog, todayCal)
    }
    val stepPct = min((stepLog.steps.toFloat() / stepLog.target.coerceAtLeast(1).toFloat()) * 100f, 100f).roundToInt()

    val weeklyRhythm = remember(habits, workouts, wellnessLogs, stepLog, todayCal) {
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        (6 downTo 0).map { daysAgo ->
            val cal = (todayCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }
            val key = DateUtils.localDateKey(cal)
            val habitHits = habits.count { key in it.completions }
            val workoutHits = workouts.count { it.date == key }
            val wellnessHits = wellnessLogs.count { it.date == key }
            val stepHit = if (stepLog.date == key && stepLog.steps > 0) 1 else 0
            DayRhythmPoint(
                dayLabel = dayFmt.format(cal.time).take(3),
                count = habitHits + workoutHits + wellnessHits + stepHit,
                isToday = daysAgo == 0
            )
        }
    }
    val weeklyTotalEvents = weeklyRhythm.sumOf { it.count }

    val stats = listOf(
        InsightStat("Routines", "$habitRate%", "$completedHabits of ${scheduledToday.size} due", Icons.Filled.TrackChanges, vc.red),
        InsightStat("Active Streak", "$streak d", "${workouts.size} sessions logged", Icons.Filled.LocalFireDepartment, vc.orange),
        InsightStat("Volume", numberFmt.format(totalVolume), "$totalSets sets · $totalReps reps", Icons.Filled.FitnessCenter, vc.blue),
        InsightStat("Avg Sleep", "${avgSleep}h", "$avgWaterLiters L avg water", Icons.Filled.Favorite, vc.indigo),
        InsightStat("Growth", "$avgGoalProgress%", "$completedGoals of ${goals.size} done", Icons.AutoMirrored.Filled.MenuBook, vc.green),
        InsightStat("Consistency", "$streak days", "Current streak", Icons.Filled.EmojiEvents, vc.purple),
        InsightStat("Steps", numberFmt.format(stepLog.steps), "$stepPct% of goal", Icons.AutoMirrored.Filled.DirectionsWalk, vc.cyan)
    )

    val activities = remember(habits, workouts, wellnessLogs, goals, stepLog, todayKey, vc) {
        buildList {
            workouts.forEach { w ->
                val weightPart = if (w.weight > 0.0) " · ${if (w.weight % 1.0 == 0.0) w.weight.toInt() else w.weight} kg" else ""
                add(ActivityEntry(w.date, "Workout", "${w.exercise} (${w.sets}×${w.reps}$weightPart)", Icons.Filled.FitnessCenter, vc.orange))
            }
            wellnessLogs.forEach { l ->
                val litersStr = String.format(Locale.US, "%.2fL", l.effectiveWaterLiters)
                add(ActivityEntry(l.date, "Wellness", "Sleep ${l.sleepHours}h · Water $litersStr · ${l.mood}", Icons.Filled.Favorite, vc.rose))
            }
            habits.forEach { h ->
                h.completions.forEach { d ->
                    add(ActivityEntry(d, "Habit", h.title, Icons.Filled.TrackChanges, vc.red))
                }
            }
            goals.filter { it.completed }.forEach { g ->
                add(ActivityEntry(todayKey, "Goal", "Completed: ${g.title}", Icons.AutoMirrored.Filled.MenuBook, vc.purple))
            }
            if (stepLog.steps > 0) {
                add(ActivityEntry(stepLog.date, "Steps", "${numberFmt.format(stepLog.steps)} steps logged", Icons.AutoMirrored.Filled.DirectionsWalk, vc.cyan))
            }
        }.sortedByDescending { it.date }.take(10)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosLargeTitleHeader(
            title = "Insights",
            backLabel = backLabel,
            onBack = onBack?.let { back ->
                {
                    haptics.tap()
                    back()
                }
            },
            trailing = {
                PillBadge(text = "$streak d", accentColor = vc.accent)
            }
        )

        // 7-DAY ACTIVITY RHYTHM HERO CARD (VEERYA PRO)
        if (!isPro) {
            ProLockedFeatureCard(
                title = "Full Insights & 7-Day Trends",
                subtitle = "Unlock live 7-day rhythm curves, sparkbars, training volume totals, and cross-module consistency analytics.",
                icon = Icons.Filled.BarChart,
                ctaLabel = "Unlock Full Insights",
                onUnlockClick = { onOpenPaywall("Full Insights & Trends") },
                modifier = Modifier.testTag("insights_pro_locked_card")
            )
        } else {
            var chartMode by remember { mutableStateOf("Curve") }
            LumaBentoCard(
                accentHighlight = true,
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "7-DAY RHYTHM",
                            style = MaterialTheme.typography.labelMedium,
                            color = readableAccentText(vc.accent, vc.isDark)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$weeklyTotalEvents Check-Ins",
                            style = MaterialTheme.typography.headlineSmall,
                            color = vc.foreground,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    PillBadge(text = "Live", accentColor = vc.green)
                }

                Spacer(modifier = Modifier.height(14.dp))
                IosSegmentedControl(
                    options = listOf("Curve", "Bars"),
                    selectedOption = chartMode,
                    onSelect = {
                        haptics.select()
                        chartMode = it
                    },
                    testTagPrefix = "insights_chart_mode"
                )

                Spacer(modifier = Modifier.height(16.dp))
                if (chartMode == "Curve") {
                    LumaSmoothAreaChart(
                        values = weeklyRhythm.map { it.count.toFloat().coerceAtLeast(0.15f) },
                        labels = weeklyRhythm.map { it.dayLabel },
                        lineColor = vc.accent,
                        height = 124.dp
                    )
                } else {
                    WeeklySparkbarChart(points = weeklyRhythm)
                }
            }
        }

        val columns = if (isWideLayout) 3 else 2
        if (isPro) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading(title = "Performance Summary")
            stats.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { stat ->
                        LumaBentoCard(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stat.label.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = vc.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IosIconTile(
                                    icon = stat.icon,
                                    backgroundColor = stat.color,
                                    size = 30.dp,
                                    iconSize = 15.dp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stat.value,
                                style = MaterialTheme.typography.headlineSmall,
                                color = vc.foreground,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stat.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading(title = "Recent Activity", trailing = "${activities.size} latest")
            if (activities.isEmpty()) {
                MinimalEmptyStateCard(
                    icon = Icons.Filled.BarChart,
                    title = "No Activity Yet",
                    subtitle = "Log a ritual, workout, or wellness check-in to see your live timeline.",
                    actionLabel = if (onBack != null) "Return to Home" else null,
                    onAction = onBack,
                    actionTestTag = "insights_empty_back_button"
                )
            } else {
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    activities.forEachIndexed { index, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IosIconTile(
                                icon = entry.icon,
                                backgroundColor = entry.color
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = vc.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.type,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.muted
                                )
                            }
                            Text(
                                text = entry.date,
                                style = MaterialTheme.typography.labelSmall,
                                color = vc.muted
                            )
                        }
                        if (index < activities.lastIndex) {
                            IosHairlineDivider(insetStart = 66.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklySparkbarChart(points: List<DayRhythmPoint>) {
    val vc = VeeryaTheme.colors
    val maxVal = max(points.maxOfOrNull { it.count } ?: 1, 1)

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
        ) {
            val count = points.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.44f).coerceIn(14.dp.toPx(), 28.dp.toPx())
            val chartHeight = size.height - 8.dp.toPx()
            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

            // Subtle horizontal reference grid lines
            for (step in 1..2) {
                val y = chartHeight * (step / 3f)
                drawLine(
                    color = vc.border,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            points.forEachIndexed { index, pt ->
                val centerX = slotWidth * index + slotWidth / 2f
                val left = centerX - barWidth / 2f

                // Track background pill
                drawRoundRect(
                    color = vc.surfaceField.copy(alpha = if (vc.isDark) 0.65f else 0.75f),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = radius
                )

                val fraction = if (pt.count == 0) 0.08f else (pt.count.toFloat() / maxVal.toFloat()).coerceIn(0.16f, 1f)
                val filledHeight = chartHeight * fraction
                val topY = chartHeight - filledHeight

                val barBrush = if (pt.count == 0) {
                    Brush.verticalGradient(listOf(vc.muted.copy(alpha = 0.25f), vc.muted.copy(alpha = 0.14f)))
                } else if (pt.isToday) {
                    Brush.verticalGradient(listOf(vc.accent, vc.accent.copy(alpha = 0.72f)))
                } else {
                    Brush.verticalGradient(listOf(vc.accent.copy(alpha = 0.78f), vc.accent.copy(alpha = 0.36f)))
                }

                drawRoundRect(
                    brush = barBrush,
                    topLeft = Offset(left, topY),
                    size = Size(barWidth, filledHeight),
                    cornerRadius = radius
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = pt.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pt.isToday) readableAccentText(vc.accent, vc.isDark) else vc.muted,
                        fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Medium
                    )
                    Text(
                        text = pt.count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pt.count > 0) vc.foreground else vc.muted.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
