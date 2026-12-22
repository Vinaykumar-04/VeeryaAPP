package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppConstants
import com.example.data.DateUtils
import com.example.data.DomainLogic
import com.example.data.Habit
import com.example.data.HabitSchedule
import com.example.data.QuoteScreenContext
import com.example.ui.components.IosBottomSheet
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosLargeTitleHeader
import com.example.ui.components.IosSegmentedControl
import com.example.ui.components.LinearAccentProgress
import com.example.ui.components.LumaArcGauge
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.LumaWeekDayItem
import com.example.ui.components.LumaWeekStrip
import com.example.ui.components.MinimalEmptyStateCard
import com.example.ui.components.PillBadge
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.components.ScheduleQuoteWhisper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.domain.DailyDisciplineDay
import com.example.ui.components.CharyaContributionHabitCard
import com.example.ui.components.CharyaDayWorkspaceSheet
import com.example.ui.components.CharyaStreakMilestone
import com.example.ui.components.CharyaStreakMilestoneBanner
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.GuidedCharyaSetupSheet
import com.example.ui.components.SectionHeading
import com.example.ui.components.StyledTextField
import com.example.ui.components.TactileTickBadge
import com.example.ui.components.UnifiedDisciplineHeatmap
import com.example.ui.components.rememberMultiTapTrigger
import com.example.ui.components.rememberTactileTickMotion
import com.example.ui.components.triggerTactileTickHaptic
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.PureOledBlack
import com.example.ui.theme.TapasyaGold
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private fun categoryIcon(category: String): ImageVector = when (category) {
    "Daily Discipline", "Fitness" -> Icons.Filled.LocalFireDepartment
    "Wellness" -> Icons.Filled.Favorite
    "Learning" -> Icons.AutoMirrored.Filled.MenuBook
    else -> Icons.Filled.TrackChanges
}

@Composable
fun CharyaScreen(
    habits: List<Habit>,
    onAddHabit: (
        title: String,
        category: String,
        schedule: HabitSchedule,
        windowMonths: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        targetDays: Int,
        dailyFocusMinutes: Int,
        completionPlan: String,
        day1Tasks: List<String>
    ) -> Unit,
    onUpdateHabit: (
        id: String,
        title: String,
        category: String,
        schedule: HabitSchedule,
        windowMonths: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        targetDays: Int,
        dailyFocusMinutes: Int,
        completionPlan: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
    onMoveHabit: (id: String, direction: Int) -> Unit = { _, _ -> },
    onDeleteHabit: (String) -> Unit,
    onToggleHabit: (String) -> Unit,
    onToggleHabitDate: (id: String, dateKey: String) -> Unit = { id, _ -> onToggleHabit(id) },
    onToggleChecklistItem: (habitId: String, dayNumber: Int, itemId: String) -> Unit = { _, _, _ -> },
    onAddDayTask: (habitId: String, dayNumber: Int, text: String) -> Unit = { _, _, _ -> },
    onDeleteDayTask: (habitId: String, dayNumber: Int, itemId: String) -> Unit = { _, _, _ -> },
    onApplyDayTemplate: (habitId: String, dayNumber: Int, tasks: List<String>) -> Unit = { _, _, _ -> },
    onCompleteCharyaDay: (habitId: String, dayNumber: Int) -> Unit = { _, _ -> },
    unifiedDisciplineDays: List<DailyDisciplineDay> = emptyList(),
    customization: com.example.data.AppCustomization = com.example.data.AppCustomization(),
    isPro: Boolean = false,
    onDiscoverCharyaEasterEgg: () -> Unit = {}
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    var editingHabitId by remember { mutableStateOf<String?>(null) }
    var workspaceHabitId by remember { mutableStateOf<String?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    val openCreateHabitSheet: () -> Unit = {
        editingHabitId = null
        showAddSheet = true
    }

    val openEditHabitSheet: (Habit) -> Unit = { habit ->
        editingHabitId = habit.id
        showAddSheet = true
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var dayEpoch by remember { mutableIntStateOf(0) }
    var lastObservedDateKey by remember { mutableStateOf(DateUtils.localDateKey()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val latestKey = DateUtils.localDateKey()
                if (latestKey != lastObservedDateKey) {
                    lastObservedDateKey = latestKey
                    dayEpoch++
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val todayCal = remember(dayEpoch) { DateUtils.todayCalendar() }
    val todayKey = remember(dayEpoch) { DateUtils.localDateKey(todayCal) }
    val todayDayJs = remember(dayEpoch) { DateUtils.dayOfWeekJs(todayCal) }

    val todayHabits = habits.filter { DomainLogic.isScheduledToday(it.schedule, todayDayJs, includeWeekly = false) }
    val weeklyHabits = habits.filter { it.schedule.isWeekly }
    val completedToday = todayHabits.count { todayKey in it.completions }
    val progressPct = if (todayHabits.isNotEmpty()) ((completedToday.toFloat() / todayHabits.size) * 100f).roundToInt() else 0
    val completedWeeklyGoals = weeklyHabits.count { DomainLogic.getWeeklyCount(it, todayCal) >= it.schedule.safeTarget }

    val activeDailyStreak = remember(habits, todayCal) {
        habits
            .filter { !it.schedule.isWeekly }
            .maxOfOrNull { DomainLogic.getDailyStreak(it, todayCal) }
            ?: 0
    }
    val streakMilestone = remember(activeDailyStreak) {
        CharyaStreakMilestone.fromStreakDays(activeDailyStreak)
    }
    var showMilestoneBanner by remember(streakMilestone) { mutableStateOf(false) }

    val weekDays = remember(habits, todayCal, todayKey) {
        val dayShortFmt = SimpleDateFormat("EEE", Locale.US)
        val dayNumFmt = SimpleDateFormat("d", Locale.US)
        val mondayStart = (todayCal.clone() as Calendar).apply {
            val dow = get(Calendar.DAY_OF_WEEK)
            val daysSinceMonday = (dow - Calendar.MONDAY + 7) % 7
            add(Calendar.DAY_OF_YEAR, -daysSinceMonday)
        }
        (0..6).map { offset ->
            val cal = (mondayStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val key = DateUtils.localDateKey(cal)
            val hits = habits.count { key in it.completions }
            val frac = if (habits.isNotEmpty()) hits.toFloat() / habits.size.toFloat() else 0f
            LumaWeekDayItem(
                dateKey = key,
                dayShort = dayShortFmt.format(cal.time),
                dayNumber = dayNumFmt.format(cal.time),
                isToday = key == todayKey,
                hasActivity = hits > 0,
                completionFraction = frac
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(vc.accent.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.85f, 28.dp.toPx()),
                        radius = size.width * 0.62f
                    ),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 0.85f, 28.dp.toPx())
                )
            },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosLargeTitleHeader(
            title = "Charya",
            trailing = {
                Surface(
                    onClick = {
                        haptics.tap()
                        openCreateHabitSheet()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("charya_toggle_form_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = vc.onAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Create Habit",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.onAccent
                        )
                    }
                }
            }
        )

        ScheduleQuoteWhisper(
            context = QuoteScreenContext.CHARYA,
            customization = customization,
            isPro = isPro,
            modifier = Modifier.fillMaxWidth()
        )

        LumaWeekStrip(days = weekDays)

        // LUMA CONSISTENCY & STREAK ARC GAUGE HERO CARD (with breathing #D4AF37 gold aura at 7/21/108 days)
        val auraTransition = rememberInfiniteTransition(label = "charya_streak_gold_aura")
        val breathingGoldAlpha by auraTransition.animateFloat(
            initialValue = 0.34f,
            targetValue = 0.96f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "charya_streak_gold_alpha"
        )
        val streakCardModifier = if (streakMilestone != null) {
            Modifier
                .fillMaxWidth()
                .border(
                    BorderStroke(1.25.dp, TapasyaGold.copy(alpha = breathingGoldAlpha)),
                    RoundedCornerShape(28.dp)
                )
                .testTag("charya_streak_hero_card")
        } else {
            Modifier
                .fillMaxWidth()
                .testTag("charya_streak_hero_card")
        }

        val charyaStreakEggTrigger = rememberMultiTapTrigger(requiredTaps = 5) {
            onDiscoverCharyaEasterEgg()
        }
        LumaBentoCard(
            modifier = streakCardModifier,
            accentHighlight = true,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LumaArcGauge(
                    progressFraction = progressPct / 100f,
                    scoreText = "$progressPct%",
                    caption = if (activeDailyStreak > 0) "${activeDailyStreak}d streak" else "Today",
                    accentColor = if (streakMilestone != null) TapasyaGold else vc.accent,
                    size = 146.dp
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = charyaStreakEggTrigger.onTap)
                        .testTag("charya_streak_header_trigger"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (streakMilestone != null) {
                        Surface(
                            onClick = {
                                platformHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                haptics.milestone()
                                showMilestoneBanner = !showMilestoneBanner
                                charyaStreakEggTrigger.onTap()
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = PureOledBlack,
                            border = BorderStroke(1.dp, TapasyaGold.copy(alpha = breathingGoldAlpha)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("charya_streak_milestone_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = TapasyaGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = streakMilestone.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = TapasyaGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        PillBadge(
                            text = if (todayHabits.isNotEmpty() && completedToday == todayHabits.size) "Complete" else "Active",
                            accentColor = if (todayHabits.isNotEmpty() && completedToday == todayHabits.size) vc.green else vc.accent
                        )
                    }
                    Text(
                        text = "$completedToday / ${todayHabits.size} today",
                        style = MaterialTheme.typography.titleLarge,
                        color = vc.foreground
                    )
                    Text(
                        text = if (todayHabits.isEmpty()) "Add a routine"
                        else if (completedToday == todayHabits.size) "All done"
                        else "${todayHabits.size - completedToday} left",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }
            }

            if (streakMilestone != null) {
                AnimatedVisibility(
                    visible = showMilestoneBanner,
                    enter = fadeIn(tween(180)) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(14.dp))
                        CharyaStreakMilestoneBanner(
                            milestone = streakMilestone,
                            onDismiss = {
                                haptics.tap()
                                showMilestoneBanner = false
                            }
                        )
                    }
                }
            }

            if (weeklyHabits.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                IosHairlineDivider(insetStart = 0.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Weekly",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                    Text(
                        text = "$completedWeeklyGoals / ${weeklyHabits.size}",
                        style = MaterialTheme.typography.titleSmall,
                        color = vc.foreground
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearAccentProgress(
                    progressFraction = completedWeeklyGoals.toFloat() / weeklyHabits.size.toFloat(),
                    color = vc.green,
                    height = 6.dp
                )
            }
        }

        // UNIFIED 3-IN-1 DISCIPLINE HEATMAP (Train + Fuel + Charya)
        if (unifiedDisciplineDays.isNotEmpty()) {
            UnifiedDisciplineHeatmap(
                days = unifiedDisciplineDays,
                compact = false,
                testTag = "charya_unified_discipline_heatmap"
            )
        }

        // CONTRIBUTION HEATMAP HABIT CARDS
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EditorialSectionHeader(
                title = "Habits",
                accentColor = vc.accent,
                trailing = "${habits.size}"
            )

            if (habits.isEmpty()) {
                MinimalEmptyStateCard(
                    icon = Icons.Filled.TrackChanges,
                    title = "No Habits",
                    subtitle = "Create a habit to start your red 4-month heatmap.",
                    actionLabel = "+ Create Habit",
                    onAction = openCreateHabitSheet,
                    actionTestTag = "charya_empty_add_button"
                )
            } else {
                habits.forEach { habit ->
                    key(habit.id) {
                        val isDoneToday = todayKey in habit.completions
                        val completesAllToday = !isDoneToday &&
                            !habit.schedule.isWeekly &&
                            todayHabits.isNotEmpty() &&
                            (completedToday + 1) >= todayHabits.size

                        CharyaContributionHabitCard(
                            habit = habit,
                            todayCal = todayCal,
                            todayKey = todayKey,
                            isMilestoneOnComplete = completesAllToday,
                            onToggleDate = { dateKey ->
                                onToggleHabitDate(habit.id, dateKey)
                            },
                            onOpenCustomize = {
                                openEditHabitSheet(habit)
                            },
                            onOpenWorkspace = {
                                workspaceHabitId = habit.id
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        val editingHabit = remember(habits, editingHabitId) {
            habits.firstOrNull { it.id == editingHabitId }
        }
        val editingIndex = remember(habits, editingHabitId) {
            habits.indexOfFirst { it.id == editingHabitId }
        }
        GuidedCharyaSetupSheet(
            editingHabit = editingHabit,
            editingIndex = editingIndex,
            totalHabitsCount = habits.size,
            onDismiss = { showAddSheet = false },
            onCreateHabit = onAddHabit,
            onUpdateHabit = onUpdateHabit,
            onMoveHabit = onMoveHabit,
            onDeleteHabit = onDeleteHabit
        )
    }

    val activeWorkspaceHabit = remember(habits, workspaceHabitId) {
        habits.firstOrNull { it.id == workspaceHabitId }
    }
    if (activeWorkspaceHabit != null) {
        CharyaDayWorkspaceSheet(
            habit = activeWorkspaceHabit,
            onDismiss = { workspaceHabitId = null },
            onEditHabit = { openEditHabitSheet(activeWorkspaceHabit) },
            onToggleChecklistItem = { dayNum, itemId ->
                onToggleChecklistItem(activeWorkspaceHabit.id, dayNum, itemId)
            },
            onAddDayTask = { dayNum, taskText ->
                onAddDayTask(activeWorkspaceHabit.id, dayNum, taskText)
            },
            onDeleteDayTask = { dayNum, itemId ->
                onDeleteDayTask(activeWorkspaceHabit.id, dayNum, itemId)
            },
            onApplyDayTemplate = { dayNum, tasks ->
                onApplyDayTemplate(activeWorkspaceHabit.id, dayNum, tasks)
            },
            onCompleteDay = { dayNum ->
                onCompleteCharyaDay(activeWorkspaceHabit.id, dayNum)
            }
        )
    }
}

@Composable
fun SelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) vc.accent else vc.surfaceField.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) vc.onAccent else vc.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
