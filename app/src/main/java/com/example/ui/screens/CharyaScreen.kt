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
    onAddHabit: (title: String, category: String, schedule: HabitSchedule) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onToggleHabit: (String) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Daily Discipline") }
    var scheduleType by remember { mutableStateOf(HabitSchedule.TYPE_DAILY) }
    var weeklyTarget by remember { mutableIntStateOf(3) }
    var selectedDays by remember { mutableStateOf(listOf(1, 2, 3, 4, 5)) }
    var showAddSheet by remember { mutableStateOf(false) }
    var lastToggleAtMs by remember { mutableLongStateOf(0L) }
    var lastDeleteAtMs by remember { mutableLongStateOf(0L) }
    var lastSaveAtMs by remember { mutableLongStateOf(0L) }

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
                        showAddSheet = true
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
                            text = "New",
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
                        text = "$completedToday of ${todayHabits.size} rituals",
                        style = MaterialTheme.typography.titleLarge,
                        color = vc.foreground
                    )
                    Text(
                        text = if (todayHabits.isEmpty()) "Create a daily or weekly ritual to start your streak."
                        else if (completedToday == todayHabits.size) "All scheduled rituals completed today."
                        else "${todayHabits.size - completedToday} remaining on today's schedule.",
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
                        text = "Weekly targets achieved",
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

        // ROUTINE BENTO LIST
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialSectionHeader(
                title = "Your Routines",
                kicker = "DAILY CHARYA",
                accentColor = vc.accent,
                trailing = "${habits.size} active"
            )

            if (habits.isEmpty()) {
                MinimalEmptyStateCard(
                    icon = Icons.Filled.TrackChanges,
                    title = "Forge Your Daily Charya",
                    subtitle = "Anchor your day with one non-negotiable ritual—streaks, gold milestones, and XP begin on tap 1.",
                    actionLabel = "Create First Routine",
                    onAction = { showAddSheet = true },
                    actionTestTag = "charya_empty_add_button"
                )
            } else {
                LumaBentoCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    habits.forEachIndexed { index, habit ->
                        key(habit.id) {
                        val isWeekly = habit.schedule.isWeekly
                        val isDoneToday = todayKey in habit.completions
                        val weeklyCount = DomainLogic.getWeeklyCount(habit, todayCal)
                        val isTodayScheduled = DomainLogic.isScheduledToday(habit.schedule, todayDayJs, includeWeekly = false)
                        val isComplete = if (isWeekly) weeklyCount >= habit.schedule.safeTarget else isDoneToday
                        val streak = if (isWeekly) DomainLogic.getWeeklyStreak(habit, todayCal) else DomainLogic.getDailyStreak(habit, todayCal)
                        val streakLabel = if (isWeekly) "wk" else "d"

                        val status = when {
                            isWeekly -> "$weeklyCount/${habit.schedule.safeTarget} this week"
                            isTodayScheduled && isDoneToday -> "Completed today"
                            isTodayScheduled -> "Scheduled today"
                            else -> "Rest day"
                        }

                        val disableToggle = if (isWeekly) {
                            weeklyCount >= habit.schedule.safeTarget && !isDoneToday
                        } else {
                            !isTodayScheduled
                        }

                        val tickMotion = rememberTactileTickMotion(
                            checked = isDoneToday,
                            dimmedAlpha = 0.64f,
                            label = "charya_habit_${habit.id}"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .graphicsLayer {
                                    scaleX = tickMotion.rowScale
                                    scaleY = tickMotion.rowScale
                                }
                                .testTag("habit_card_${habit.id}")
                                .clickable(enabled = !disableToggle) {
                                    val nowMs = SystemClock.elapsedRealtime()
                                    if (nowMs - lastToggleAtMs < 300L) return@clickable
                                    lastToggleAtMs = nowMs
                                    val completesAllToday = !isDoneToday && !isWeekly &&
                                        todayHabits.isNotEmpty() &&
                                        (completedToday + 1) >= todayHabits.size
                                    triggerTactileTickHaptic(
                                        haptics = haptics,
                                        platformHaptics = platformHaptics,
                                        nowChecked = !isDoneToday,
                                        isMilestone = completesAllToday
                                    )
                                    onToggleHabit(habit.id)
                                }
                                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TactileTickBadge(
                                checked = isDoneToday,
                                motion = tickMotion,
                                checkedContainerColor = vc.accent,
                                uncheckedContainerColor = vc.surfaceField,
                                checkedBorderColor = vc.accent,
                                uncheckedBorderColor = vc.border,
                                checkedIconTint = Color.White,
                                uncheckedIcon = categoryIcon(habit.category),
                                uncheckedIconTint = vc.muted,
                                badgeSize = 38.dp,
                                haloContainerSize = 48.dp,
                                iconSize = 18.dp,
                                borderWidth = 1.dp,
                                contentDescription = if (isDoneToday) "Completed" else "Toggle ${habit.title}"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer { alpha = tickMotion.contentAlpha }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = habit.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isComplete) vc.muted else vc.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (streak > 0) {
                                        PillBadge(text = "${streak}$streakLabel", accentColor = vc.accent)
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${habit.category} · ${DomainLogic.getScheduleLabel(habit)} · $status",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = {
                                    val nowMs = SystemClock.elapsedRealtime()
                                    if (nowMs - lastDeleteAtMs < 350L) return@IconButton
                                    lastDeleteAtMs = nowMs
                                    haptics.warning()
                                    onDeleteHabit(habit.id)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_habit_${habit.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete ${habit.title}",
                                    tint = vc.muted
                                )
                            }
                        }

                        if (index < habits.lastIndex) {
                            IosHairlineDivider(insetStart = 66.dp)
                        }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        IosBottomSheet(
            onDismissRequest = { showAddSheet = false },
            title = "New Ritual",
            subtitle = "Choose a cadence that fits your rhythm"
        ) {
            StyledTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = "Routine Name",
                placeholder = "e.g. Morning meditation, 5km run",
                modifier = Modifier.testTag("charya_title_input")
            )

            Spacer(modifier = Modifier.height(16.dp))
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

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "SCHEDULE",
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            val scheduleLabels = listOf("Daily", "Weekly", "Specific Days")
            val currentScheduleLabel = when (scheduleType) {
                HabitSchedule.TYPE_WEEKLY -> "Weekly"
                HabitSchedule.TYPE_SELECTED_DAYS -> "Specific Days"
                else -> "Daily"
            }
            IosSegmentedControl(
                options = scheduleLabels,
                selectedOption = currentScheduleLabel,
                onSelect = { label ->
                    haptics.select()
                    scheduleType = when (label) {
                        "Weekly" -> HabitSchedule.TYPE_WEEKLY
                        "Specific Days" -> HabitSchedule.TYPE_SELECTED_DAYS
                        else -> HabitSchedule.TYPE_DAILY
                    }
                },
                testTagPrefix = "charya_schedule"
            )

            if (scheduleType == HabitSchedule.TYPE_WEEKLY) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Completions per week", style = MaterialTheme.typography.bodyLarge, color = vc.foreground)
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

            if (scheduleType == HabitSchedule.TYPE_SELECTED_DAYS) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "CHOOSE DAYS",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppConstants.WEEKDAYS.forEachIndexed { index, dayLabel ->
                        val active = index in selectedDays
                        SelectableChip(
                            label = dayLabel,
                            selected = active,
                            onClick = {
                                haptics.select()
                                selectedDays = if (active) {
                                    selectedDays.filterNot { it == index }
                                } else {
                                    (selectedDays + index).sorted()
                                }
                            }
                        )
                    }
                }
                if (selectedDays.isEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Select at least one day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.dangerText
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            val canSubmit = title.trim().isNotEmpty() &&
                (scheduleType != HabitSchedule.TYPE_SELECTED_DAYS || selectedDays.isNotEmpty())

            PrimaryAccentButton(
                text = "Save Routine",
                enabled = canSubmit,
                onClick = {
                    val nowMs = SystemClock.elapsedRealtime()
                    if (nowMs - lastSaveAtMs < 350L) return@PrimaryAccentButton
                    lastSaveAtMs = nowMs
                    val schedule = when (scheduleType) {
                        HabitSchedule.TYPE_WEEKLY -> HabitSchedule.weekly(weeklyTarget)
                        HabitSchedule.TYPE_SELECTED_DAYS -> HabitSchedule.selectedDays(selectedDays)
                        else -> HabitSchedule.daily()
                    }
                    haptics.success()
                    onAddHabit(title.trim(), category, schedule)
                    title = ""
                    category = "Daily Discipline"
                    scheduleType = HabitSchedule.TYPE_DAILY
                    weeklyTarget = 3
                    selectedDays = listOf(1, 2, 3, 4, 5)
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
