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
import com.example.ui.components.CharyaContributionHabitCard
import com.example.ui.components.CharyaStreakMilestone
import com.example.ui.components.CharyaStreakMilestoneBanner
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.SectionHeading
import com.example.ui.components.StyledTextField
import com.example.ui.components.TactileTickBadge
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
        reminderMinute: Int
    ) -> Unit,
    onUpdateHabit: (
        id: String,
        title: String,
        category: String,
        schedule: HabitSchedule,
        windowMonths: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onMoveHabit: (id: String, direction: Int) -> Unit = { _, _ -> },
    onDeleteHabit: (String) -> Unit,
    onToggleHabit: (String) -> Unit,
    onToggleHabitDate: (id: String, dateKey: String) -> Unit = { id, _ -> onToggleHabit(id) }
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    var editingHabitId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Daily Discipline") }
    var schedulePreset by remember { mutableStateOf("Daily") } // Daily, Weekdays, Custom, Weekly
    var weeklyTarget by remember { mutableIntStateOf(3) }
    var selectedDays by remember { mutableStateOf(listOf(1, 2, 3, 4, 5)) }
    var windowMonths by remember { mutableIntStateOf(4) }
    var reminderEnabled by remember { mutableStateOf(false) }
    var reminderHour by remember { mutableIntStateOf(9) }
    var showAddSheet by remember { mutableStateOf(false) }
    var lastSaveAtMs by remember { mutableLongStateOf(0L) }

    val openCreateHabitSheet: () -> Unit = {
        editingHabitId = null
        title = ""
        category = "Daily Discipline"
        schedulePreset = "Daily"
        weeklyTarget = 3
        selectedDays = listOf(1, 2, 3, 4, 5)
        windowMonths = 4
        reminderEnabled = false
        reminderHour = 9
        showAddSheet = true
    }

    val openEditHabitSheet: (Habit) -> Unit = { habit ->
        editingHabitId = habit.id
        title = habit.title
        category = habit.category
        schedulePreset = when {
            habit.schedule.isWeekly -> "Weekly"
            habit.schedule.isSelectedDays && habit.schedule.safeDays == listOf(1, 2, 3, 4, 5) -> "Weekdays"
            habit.schedule.isSelectedDays -> "Custom"
            else -> "Daily"
        }
        weeklyTarget = habit.schedule.safeTarget
        selectedDays = habit.schedule.safeDays.ifEmpty { listOf(1, 2, 3, 4, 5) }
        windowMonths = habit.safeWindowMonths
        reminderEnabled = habit.reminderEnabled
        reminderHour = habit.reminderHour
        showAddSheet = true
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var dayEpoch by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dayEpoch++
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
        modifier = Modifier.fillMaxWidth(),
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
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Create Habit",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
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
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (streakMilestone != null) {
                        Surface(
                            onClick = {
                                platformHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                haptics.milestone()
                                showMilestoneBanner = !showMilestoneBanner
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
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        val isEditing = editingHabitId != null
        val editingIndex = remember(habits, editingHabitId) {
            habits.indexOfFirst { it.id == editingHabitId }
        }
        IosBottomSheet(
            onDismissRequest = { showAddSheet = false },
            title = if (isEditing) "Edit Habit" else "Create Habit"
        ) {
            StyledTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = "Habit Name",
                placeholder = "e.g. Morning meditation, 10k steps",
                modifier = Modifier.testTag("charya_title_input")
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "SCHEDULE",
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            IosSegmentedControl(
                options = listOf("Daily", "Weekdays", "Custom", "Weekly"),
                selectedOption = schedulePreset,
                onSelect = { label ->
                    haptics.select()
                    schedulePreset = label
                    if (label == "Weekdays") {
                        selectedDays = listOf(1, 2, 3, 4, 5)
                    }
                },
                testTagPrefix = "charya_schedule"
            )

            if (schedulePreset == "Weekly") {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Days / week", style = MaterialTheme.typography.bodyLarge, color = vc.foreground)
                    Text("$weeklyTarget×", style = MaterialTheme.typography.titleMedium, color = readableAccentText(vc.accent, vc.isDark))
                }
                Slider(
                    value = weeklyTarget.toFloat(),
                    onValueChange = { raw ->
                        val next = raw.roundToInt().coerceIn(1, 7)
                        if (next != weeklyTarget) {
                            weeklyTarget = next
                            haptics.sliderStep((next - 1) / 6f)
                        }
                    },
                    valueRange = 1f..7f,
                    steps = 5,
                    colors = SliderDefaults.colors(
                        thumbColor = vc.accent,
                        activeTrackColor = vc.accent,
                        inactiveTrackColor = vc.surfaceField
                    )
                )
            }

            if (schedulePreset == "Custom") {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEachIndexed { index, dayLetter ->
                        val active = index in selectedDays
                        Surface(
                            onClick = {
                                haptics.select()
                                selectedDays = if (active) {
                                    selectedDays.filterNot { it == index }
                                } else {
                                    (selectedDays + index).sorted()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) vc.accent else vc.surfaceField,
                            border = BorderStroke(1.dp, if (active) vc.accent else vc.border),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("charya_day_$index")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = dayLetter,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else vc.muted
                                )
                            }
                        }
                    }
                }
                if (selectedDays.isEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Pick at least 1 day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.dangerText
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "HEATMAP WINDOW",
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            val windowOptions = listOf(4 to "Last 4 months", 2 to "Last 2 months", 1 to "Current month")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                windowOptions.forEach { (months, label) ->
                    SelectableChip(
                        label = label,
                        selected = windowMonths == months,
                        onClick = {
                            haptics.select()
                            windowMonths = months
                        },
                        modifier = Modifier.testTag("charya_window_${months}m")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "REMINDER",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted
                )
                SelectableChip(
                    label = if (reminderEnabled) "On · %02d:00".format(reminderHour) else "Off",
                    selected = reminderEnabled,
                    onClick = {
                        haptics.select()
                        reminderEnabled = !reminderEnabled
                    },
                    modifier = Modifier.testTag("charya_reminder_toggle")
                )
            }
            if (reminderEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(7, 9, 13, 18, 21).forEach { hr ->
                        SelectableChip(
                            label = "%02d:00".format(hr),
                            selected = reminderHour == hr,
                            onClick = {
                                haptics.select()
                                reminderHour = hr
                            },
                            modifier = Modifier.testTag("charya_reminder_hr_$hr")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "CATEGORY",
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppConstants.HABIT_CATEGORIES.forEach { option ->
                    SelectableChip(
                        label = option,
                        selected = category == option,
                        onClick = {
                            haptics.select()
                            category = option
                        }
                    )
                }
            }

            if (isEditing && editingHabitId != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectableChip(
                        label = "Move Up",
                        selected = false,
                        onClick = {
                            if (editingIndex > 0) {
                                haptics.select()
                                onMoveHabit(editingHabitId!!, -1)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("charya_move_up_button")
                    )
                    SelectableChip(
                        label = "Move Down",
                        selected = false,
                        onClick = {
                            if (editingIndex in 0 until habits.lastIndex) {
                                haptics.select()
                                onMoveHabit(editingHabitId!!, 1)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("charya_move_down_button")
                    )
                    Surface(
                        onClick = {
                            haptics.warning()
                            onDeleteHabit(editingHabitId!!)
                            showAddSheet = false
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_habit_${editingHabitId}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Delete",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = vc.accent
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            val canSubmit = title.trim().isNotEmpty() &&
                (schedulePreset != "Custom" || selectedDays.isNotEmpty())

            PrimaryAccentButton(
                text = if (isEditing) "Save Changes" else "Create Habit",
                enabled = canSubmit,
                onClick = {
                    val nowMs = SystemClock.elapsedRealtime()
                    if (nowMs - lastSaveAtMs < 300L) return@PrimaryAccentButton
                    lastSaveAtMs = nowMs
                    val schedule = when (schedulePreset) {
                        "Weekly" -> HabitSchedule.weekly(weeklyTarget)
                        "Weekdays" -> HabitSchedule.selectedDays(listOf(1, 2, 3, 4, 5))
                        "Custom" -> HabitSchedule.selectedDays(selectedDays)
                        else -> HabitSchedule.daily()
                    }
                    haptics.success()
                    val targetId = editingHabitId
                    if (targetId != null) {
                        onUpdateHabit(
                            targetId,
                            title.trim(),
                            category,
                            schedule,
                            windowMonths,
                            reminderEnabled,
                            reminderHour,
                            0
                        )
                    } else {
                        onAddHabit(
                            title.trim(),
                            category,
                            schedule,
                            windowMonths,
                            reminderEnabled,
                            reminderHour,
                            0
                        )
                    }
                    showAddSheet = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("charya_save_routine_button")
            )
        }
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
                color = if (selected) Color.White else vc.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
