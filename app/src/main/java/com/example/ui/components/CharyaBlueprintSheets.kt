package com.example.ui.components

import android.Manifest
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConstants
import com.example.data.CharyaStarterTemplates
import com.example.data.DateUtils
import com.example.data.Habit
import com.example.data.HabitSchedule
import com.example.notifications.VeeryaNotificationManager
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.screens.SelectableChip
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Formats an hour/minute pair into a concise 12-hour string like "9:00 AM" or "7:30 PM".
 */
fun formatReminderTime12h(hour: Int, minute: Int): String {
    val safeH = hour.coerceIn(0, 23)
    val safeM = minute.coerceIn(0, 59)
    val amPm = if (safeH < 12) "AM" else "PM"
    val h12 = when {
        safeH == 0 -> 12
        safeH > 12 -> safeH - 12
        else -> safeH
    }
    return String.format(Locale.US, "%d:%02d %s", h12, safeM, amPm)
}

/**
 * Guided 5-step questionnaire for creating a new Charya (and direct edit sheet for existing Charyas).
 * Walks the user through:
 *  1. What is this Charya about?
 *  2. How much time are you taking to complete it? (total days + daily focus minutes)
 *  3. How do you want to complete it by that time? (strategy + schedule)
 *  4. Custom daily timer & notification reminder
 *  5. Day 1 checklist (manual entry + smart starter templates)
 */
@Composable
fun GuidedCharyaSetupSheet(
    editingHabit: Habit?,
    editingIndex: Int,
    totalHabitsCount: Int,
    onDismiss: () -> Unit,
    onCreateHabit: (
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
    ) -> Unit,
    onMoveHabit: (id: String, direction: Int) -> Unit,
    onDeleteHabit: (String) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val context = LocalContext.current
    val isEditing = editingHabit != null

    var step by remember(editingHabit?.id) { mutableIntStateOf(1) }
    var title by remember(editingHabit?.id) { mutableStateOf(editingHabit?.title ?: "") }
    var category by remember(editingHabit?.id) { mutableStateOf(editingHabit?.category ?: "Learning") }
    var targetDays by remember(editingHabit?.id) { mutableIntStateOf(editingHabit?.safeTargetDays ?: 30) }
    var dailyFocusMinutes by remember(editingHabit?.id) { mutableIntStateOf(editingHabit?.safeDailyFocusMinutes ?: 30) }
    var completionPlan by remember(editingHabit?.id) { mutableStateOf(editingHabit?.completionPlan ?: "") }

    var schedulePreset by remember(editingHabit?.id) {
        mutableStateOf(
            when {
                editingHabit == null -> "Daily"
                editingHabit.schedule.isWeekly -> "Weekly"
                editingHabit.schedule.isSelectedDays && editingHabit.schedule.safeDays == listOf(1, 2, 3, 4, 5) -> "Weekdays"
                editingHabit.schedule.isSelectedDays -> "Custom"
                else -> "Daily"
            }
        )
    }
    var weeklyTarget by remember(editingHabit?.id) { mutableIntStateOf(editingHabit?.schedule?.safeTarget ?: 3) }
    var selectedDays by remember(editingHabit?.id) {
        mutableStateOf(editingHabit?.schedule?.safeDays?.ifEmpty { listOf(1, 2, 3, 4, 5) } ?: listOf(1, 2, 3, 4, 5))
    }
    var windowMonths by remember(editingHabit?.id) { mutableIntStateOf(editingHabit?.safeWindowMonths ?: 4) }

    var reminderEnabled by remember(editingHabit?.id) { mutableStateOf(editingHabit?.reminderEnabled ?: false) }
    var reminderHour by remember(editingHabit?.id) { mutableIntStateOf(editingHabit?.reminderHour ?: 9) }
    var reminderMinute by remember(editingHabit?.id) { mutableIntStateOf(editingHabit?.reminderMinute ?: 0) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    var day1DraftTasks by remember(editingHabit?.id) { mutableStateOf(listOf<String>()) }
    var newDay1TaskText by remember { mutableStateOf("") }
    var lastSaveAtMs by remember { mutableLongStateOf(0L) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            reminderEnabled = true
        } else {
            permissionDeniedNote = true
            reminderEnabled = false
        }
    }

    val totalSteps = if (isEditing) 4 else 5
    val stepTitle = when (step) {
        1 -> if (isEditing) "Edit Charya" else "What is this Charya about?"
        2 -> "Time & Focus Commitment"
        3 -> "How will you complete it?"
        4 -> "Daily Timer & Reminder"
        else -> "Your Day 1 Checklist"
    }
    val stepSubtitle = when (step) {
        1 -> "Step 1 of $totalSteps · Name your discipline or skill goal"
        2 -> "Step 2 of $totalSteps · Target days & daily focus block"
        3 -> "Step 3 of $totalSteps · Strategy & weekly cadence"
        4 -> "Step 4 of $totalSteps · Schedule your custom daily nudge"
        else -> "Step 5 of $totalSteps · Enter Day 1 tasks or use a smart starter"
    }

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = stepTitle,
        subtitle = stepSubtitle
    ) {
        // 5-Step Progress Indicator Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (s in 1..totalSteps) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            when {
                                s < step -> vc.green
                                s == step -> vc.accent
                                else -> vc.surfaceField
                            }
                        )
                )
            }
        }

        when (step) {
            1 -> {
                Text(
                    text = "WHAT IS THIS CHARYA ABOUT?",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                )
                StyledTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = "Goal or Skill Name",
                    placeholder = "e.g. Learn UI Design, Morning DSA, Mobility",
                    modifier = Modifier.testTag("charya_title_input")
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "FOCUS CATEGORY",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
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
                            },
                            modifier = Modifier.testTag("charya_cat_${option.lowercase().replace(" ", "_")}")
                        )
                    }
                }

                if (editingHabit != null) {
                    Spacer(modifier = Modifier.height(16.dp))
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
                                    onMoveHabit(editingHabit.id, -1)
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
                                if (editingIndex in 0 until (totalHabitsCount - 1)) {
                                    haptics.select()
                                    onMoveHabit(editingHabit.id, 1)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("charya_move_down_button")
                        )
                        Surface(
                            onClick = {
                                haptics.warning()
                                onDeleteHabit(editingHabit.id)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = vc.accentSoft,
                            border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_habit_${editingHabit.id}")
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
            }

            2 -> {
                Text(
                    text = "HOW LONG TO COMPLETE THIS CHARYA?",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(7, 14, 21, 30, 60, 90).forEach { days ->
                        SelectableChip(
                            label = "$days Days",
                            selected = targetDays == days,
                            onClick = {
                                haptics.select()
                                targetDays = days
                            },
                            modifier = Modifier.testTag("charya_target_days_$days")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Custom duration", style = MaterialTheme.typography.bodySmall, color = vc.muted)
                    Text(
                        text = "$targetDays days",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.accent
                    )
                }
                Slider(
                    value = targetDays.toFloat().coerceIn(7f, 120f),
                    onValueChange = { raw ->
                        val next = raw.roundToInt().coerceIn(7, 120)
                        if (next != targetDays) targetDays = next
                    },
                    valueRange = 7f..120f,
                    colors = SliderDefaults.colors(
                        thumbColor = vc.accent,
                        activeTrackColor = vc.accent,
                        inactiveTrackColor = vc.surfaceField
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "DAILY FOCUS TIMER LENGTH",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 25, 30, 45, 60, 90).forEach { mins ->
                        SelectableChip(
                            label = "${mins}m / day",
                            selected = dailyFocusMinutes == mins,
                            onClick = {
                                haptics.select()
                                dailyFocusMinutes = mins
                            },
                            modifier = Modifier.testTag("charya_focus_mins_$mins")
                        )
                    }
                }
            }

            3 -> {
                Text(
                    text = "HOW DO YOU WANT TO COMPLETE IT BY DAY $targetDays?",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                )
                StyledTextField(
                    value = completionPlan,
                    onValueChange = { if (it.length <= 240) completionPlan = it },
                    label = "Your Execution Strategy",
                    placeholder = "e.g. Study 15m of principles + design 1 mobile screen daily",
                    modifier = Modifier.testTag("charya_completion_plan_input")
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "CADENCE",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                )
                IosSegmentedControl(
                    options = listOf("Daily", "Weekdays", "Custom", "Weekly"),
                    selectedOption = schedulePreset,
                    onSelect = { label ->
                        haptics.select()
                        schedulePreset = label
                        if (label == "Weekdays") selectedDays = listOf(1, 2, 3, 4, 5)
                    },
                    testTagPrefix = "charya_schedule"
                )

                if (schedulePreset == "Weekly") {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Days / week", style = MaterialTheme.typography.bodyLarge, color = vc.foreground)
                        Text("$weeklyTarget×", style = MaterialTheme.typography.titleMedium, color = vc.accent)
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
                    Spacer(modifier = Modifier.height(12.dp))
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
                                        color = if (active) vc.onAccent else vc.muted
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "HEATMAP WINDOW",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(4 to "Last 4 months", 2 to "Last 2 months", 1 to "Current month").forEach { (months, label) ->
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
            }

            4 -> {
                // Built-in Focus Countdown summary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(vc.surfaceField)
                        .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(vc.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = "Built-in focus timer",
                            tint = vc.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Built-in Focus Countdown Ready",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = vc.foreground
                        )
                        Text(
                            text = "${dailyFocusMinutes}-minute live session timer included inside this Charya.",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Daily Reminder Notification Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(vc.surfaceField)
                        .border(
                            BorderStroke(1.dp, if (reminderEnabled) vc.accent.copy(alpha = 0.55f) else vc.border),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            contentDescription = "Daily reminder",
                            tint = if (reminderEnabled) vc.accent else vc.muted,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Daily Reminder Alert",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = vc.foreground
                            )
                            Text(
                                text = if (reminderEnabled) {
                                    "Reminds you daily at ${formatReminderTime12h(reminderHour, reminderMinute)}"
                                } else {
                                    "Notify me daily to start my focus timer"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                        }
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { wantsOn ->
                            haptics.select()
                            if (wantsOn) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !VeeryaNotificationManager.hasNotificationPermission(context)
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    permissionDeniedNote = false
                                    reminderEnabled = true
                                }
                            } else {
                                reminderEnabled = false
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = vc.onAccent,
                            checkedTrackColor = vc.accent
                        ),
                        modifier = Modifier.testTag("charya_reminder_toggle")
                    )
                }

                if (permissionDeniedNote) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Enable Notifications in Android Settings to receive daily Charya alerts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.amber
                    )
                }

                AnimatedVisibility(
                    visible = reminderEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReminderTimePickerControls(
                            hour = reminderHour,
                            minute = reminderMinute,
                            onTimeChange = { h, m ->
                                reminderHour = h
                                reminderMinute = m
                            },
                            testTagPrefix = "charya_reminder"
                        )
                    }
                }
            }

            else -> {
                // Step 5: Day 1 Checklist + Smart Starter Templates
                Text(
                    text = "SMART STARTER TEMPLATES",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            haptics.select()
                            val suggested = CharyaStarterTemplates.suggestFor(title, category, dayNumber = 1)
                            day1DraftTasks = (day1DraftTasks + suggested).distinct().take(12)
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("charya_day1_smart_suggest")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Auto-suggest Day 1 tasks",
                                tint = vc.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Match \"${title.trim().take(14).ifBlank { "Goal" }}\"",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = vc.accent
                            )
                        }
                    }

                    CharyaStarterTemplates.PRESETS.forEach { preset ->
                        SelectableChip(
                            label = preset.label,
                            selected = false,
                            onClick = {
                                haptics.select()
                                day1DraftTasks = (day1DraftTasks + preset.day1Tasks).distinct().take(12)
                            },
                            modifier = Modifier.testTag("charya_template_${preset.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "DAY 1 CHECKLIST ITEMS (${day1DraftTasks.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StyledTextField(
                        value = newDay1TaskText,
                        onValueChange = { if (it.length <= 120) newDay1TaskText = it },
                        label = "Add Day 1 task",
                        placeholder = "e.g. Learn UI basics & practice",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("charya_day1_task_input")
                    )
                    Surface(
                        onClick = {
                            val clean = newDay1TaskText.trim()
                            if (clean.isNotEmpty() && day1DraftTasks.size < 15) {
                                haptics.select()
                                day1DraftTasks = day1DraftTasks + clean
                                newDay1TaskText = ""
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = vc.accent,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("charya_day1_add_task_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add Day 1 task",
                                tint = vc.onAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                if (day1DraftTasks.isEmpty()) {
                    Text(
                        text = "Add your own Day 1 checklist steps above or tap a starter template to pre-fill editable items.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        day1DraftTasks.forEachIndexed { idx, task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(vc.surfaceField)
                                    .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(12.dp))
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    text = task,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.foreground,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        day1DraftTasks = day1DraftTasks.filterIndexed { i, _ -> i != idx }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove task",
                                        tint = vc.muted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        val canAdvanceStep1 = title.trim().isNotEmpty()
        val canAdvanceStep3 = schedulePreset != "Custom" || selectedDays.isNotEmpty()
        val canProceed = when (step) {
            1 -> canAdvanceStep1
            3 -> canAdvanceStep3
            else -> true
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 1) {
                IosSecondaryButton(
                    text = "Back",
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    onClick = {
                        haptics.tap()
                        step = (step - 1).coerceAtLeast(1)
                    },
                    modifier = Modifier
                        .weight(0.42f)
                        .testTag("charya_wizard_back_button")
                )
            }

            if (step < totalSteps) {
                PrimaryAccentButton(
                    text = "Next",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    enabled = canProceed,
                    onClick = {
                        haptics.select()
                        step = (step + 1).coerceAtMost(totalSteps)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("charya_wizard_next_button")
                )
            } else {
                PrimaryAccentButton(
                    text = if (isEditing) "Save Changes" else "Create Charya",
                    icon = Icons.Filled.Check,
                    enabled = canAdvanceStep1 && canAdvanceStep3,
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
                        val pendingText = newDay1TaskText.trim()
                        val finalDay1Tasks = if (pendingText.isNotEmpty()) {
                            day1DraftTasks + pendingText
                        } else {
                            day1DraftTasks
                        }
                        haptics.success()
                        if (editingHabit != null) {
                            onUpdateHabit(
                                editingHabit.id,
                                title.trim(),
                                category,
                                schedule,
                                windowMonths,
                                reminderEnabled,
                                reminderHour,
                                reminderMinute,
                                targetDays,
                                dailyFocusMinutes,
                                completionPlan.trim()
                            )
                        } else {
                            onCreateHabit(
                                title.trim(),
                                category,
                                schedule,
                                windowMonths,
                                reminderEnabled,
                                reminderHour,
                                reminderMinute,
                                targetDays,
                                dailyFocusMinutes,
                                completionPlan.trim(),
                                finalDay1Tasks
                            )
                        }
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("charya_save_routine_button")
                )
            }
        }
    }
}

/**
 * Interactive Day-by-Day Charya Workspace Sheet:
 * - Built-in Focus Countdown Timer (Start / Pause / Reset / +5m)
 * - Horizontal Day Pill Switcher (Completed ✓ / Active ● / Next Locked 🔒)
 * - Editable tick-box checklist for every unlocked day + Smart Starter Templates
 * - Completing Day N immediately unlocks Day N+1 so the user can plan tomorrow right away
 */
@Composable
fun CharyaDayWorkspaceSheet(
    habit: Habit,
    onDismiss: () -> Unit,
    onEditHabit: () -> Unit,
    onToggleChecklistItem: (dayNumber: Int, itemId: String) -> Unit,
    onAddDayTask: (dayNumber: Int, text: String) -> Unit,
    onDeleteDayTask: (dayNumber: Int, itemId: String) -> Unit,
    onApplyDayTemplate: (dayNumber: Int, tasks: List<String>) -> Unit,
    onCompleteDay: (dayNumber: Int) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    val todayKey = DateUtils.localDateKey()
    val unlockedDay = habit.effectiveUnlockedDay(todayKey)
    val targetDays = habit.safeTargetDays
    var selectedDay by remember(habit.id) { mutableIntStateOf(unlockedDay) }
    var justCompletedDay by remember(habit.id) { mutableStateOf<Int?>(null) }
    var newTaskInput by remember(habit.id, selectedDay) { mutableStateOf("") }

    // Built-in Focus Countdown Timer state
    val defaultTotalSeconds = habit.safeDailyFocusMinutes * 60
    var totalSeconds by remember(habit.id) { mutableIntStateOf(defaultTotalSeconds) }
    var remainingSeconds by remember(habit.id) { mutableIntStateOf(defaultTotalSeconds) }
    var timerRunning by remember(habit.id) { mutableStateOf(false) }

    LaunchedEffect(timerRunning, remainingSeconds) {
        if (timerRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
            if (remainingSeconds == 0) {
                timerRunning = false
                haptics.success()
            }
        }
    }

    val activePlan = habit.planForDay(selectedDay)
    val doneItemsCount = activePlan.items.count { it.isDone }
    val totalItemsCount = activePlan.items.size
    val allItemsChecked = totalItemsCount > 0 && doneItemsCount == totalItemsCount
    val isSelectedDayTomorrowPreview = habit.isDayLockedUntilTomorrow(selectedDay, todayKey)
    val isSelectedDayStrictlyLocked = selectedDay > unlockedDay
    val canCompleteSelectedDay = habit.canCompleteDay(selectedDay, todayKey)

    val timerProgress = if (totalSeconds > 0) {
        (1f - remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val formattedCountdown = remember(remainingSeconds) {
        val m = remainingSeconds / 60
        val s = remainingSeconds % 60
        String.format(Locale.US, "%02d:%02d", m, s)
    }

    val visibleMaxDay = (unlockedDay + 1).coerceAtMost(targetDays)

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = habit.title,
        subtitle = "Day $unlockedDay of $targetDays · ${habit.safeDailyFocusMinutes}m Focus" +
            if (habit.reminderEnabled) " · ${formatReminderTime12h(habit.reminderHour, habit.reminderMinute)}" else ""
    ) {
        // Optional Strategy Quote + Edit Shortcut
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (habit.completionPlan.isNotBlank()) {
                Text(
                    text = habit.completionPlan,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Text(
                    text = "${habit.completedBlueprintDaysCount}/$targetDays days completed",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted,
                    modifier = Modifier.weight(1f)
                )
            }
            Surface(
                onClick = {
                    haptics.tap()
                    onDismiss()
                    onEditHabit()
                },
                shape = RoundedCornerShape(999.dp),
                color = vc.surfaceField,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("charya_workspace_edit_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit Charya settings",
                        tint = vc.foreground,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = vc.foreground
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 1. BUILT-IN LIVE FOCUS COUNTDOWN TIMER CARD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(vc.surfaceField)
                .border(
                    BorderStroke(1.dp, if (timerRunning) vc.accent.copy(alpha = 0.65f) else vc.border),
                    RoundedCornerShape(16.dp)
                )
                .padding(14.dp)
                .testTag("charya_focus_timer_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = "Focus countdown timer",
                        tint = if (remainingSeconds == 0) vc.green else vc.accent,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (remainingSeconds == 0) "FOCUS BLOCK COMPLETE" else "DAILY FOCUS TIMER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (remainingSeconds == 0) vc.green else vc.muted
                    )
                }
                Text(
                    text = formattedCountdown,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = if (remainingSeconds == 0) vc.green else vc.foreground,
                    modifier = Modifier.testTag("charya_focus_timer_readout")
                )
            }

            LinearAccentProgress(
                progressFraction = timerProgress,
                color = if (remainingSeconds == 0) vc.green else vc.accent,
                height = 5.dp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        haptics.select()
                        if (remainingSeconds == 0) {
                            remainingSeconds = totalSeconds
                            timerRunning = true
                        } else {
                            timerRunning = !timerRunning
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (timerRunning) vc.surfaceElevated else vc.accent,
                    border = BorderStroke(1.dp, if (timerRunning) vc.border else vc.accent),
                    modifier = Modifier
                        .weight(1.3f)
                        .minimumInteractiveComponentSize()
                        .testTag("charya_timer_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (timerRunning) "Pause timer" else "Start timer",
                            tint = if (timerRunning) vc.foreground else vc.onAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when {
                                timerRunning -> "Pause"
                                remainingSeconds == 0 -> "Restart"
                                remainingSeconds < totalSeconds -> "Resume"
                                else -> "Start Focus"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (timerRunning) vc.foreground else vc.onAccent
                        )
                    }
                }

                Surface(
                    onClick = {
                        haptics.tap()
                        totalSeconds += 300
                        remainingSeconds += 300
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("charya_timer_plus5m")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+5m",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = vc.foreground
                        )
                    }
                }

                Surface(
                    onClick = {
                        haptics.tap()
                        timerRunning = false
                        totalSeconds = defaultTotalSeconds
                        remainingSeconds = defaultTotalSeconds
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("charya_timer_reset")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reset focus timer",
                            tint = vc.muted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. HORIZONTAL DAY PILL SWITCHER (Day 1 ✓ · Day 2 🔒 Tomorrow · strict daily cadence)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("charya_day_switcher_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (dayNum in 1..visibleMaxDay) {
                val plan = habit.planForDay(dayNum)
                val isTomorrowLocked = habit.isDayLockedUntilTomorrow(dayNum, todayKey)
                val isHardLocked = dayNum > unlockedDay && !isTomorrowLocked
                val isSelected = dayNum == selectedDay
                val isDone = plan.isCompleted

                Surface(
                    onClick = {
                        if (!isHardLocked) {
                            haptics.select()
                            selectedDay = dayNum
                        } else {
                            haptics.tap()
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        isSelected && isTomorrowLocked -> vc.amber.copy(alpha = 0.22f)
                        isSelected -> vc.accent
                        isDone -> vc.green.copy(alpha = 0.16f)
                        isTomorrowLocked -> vc.amber.copy(alpha = 0.10f)
                        else -> vc.surfaceField
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isSelected && isTomorrowLocked -> vc.amber
                            isSelected -> vc.accent
                            isDone -> vc.green.copy(alpha = 0.55f)
                            isTomorrowLocked -> vc.amber.copy(alpha = 0.45f)
                            else -> vc.border
                        }
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("charya_day_pill_$dayNum")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isHardLocked || isTomorrowLocked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = if (isTomorrowLocked) "Day $dayNum unlocks tomorrow" else "Locked day $dayNum",
                                tint = if (isTomorrowLocked) vc.amber else vc.muted,
                                modifier = Modifier.size(12.dp)
                            )
                        } else if (isDone) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Completed day $dayNum",
                                tint = if (isSelected) vc.onAccent else vc.green,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = if (isTomorrowLocked) "Day $dayNum · Tomorrow" else "Day $dayNum",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected || isDone) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                isSelected && isTomorrowLocked -> vc.foreground
                                isSelected -> vc.onAccent
                                isDone -> vc.green
                                isTomorrowLocked -> vc.amber
                                isHardLocked -> vc.muted.copy(alpha = 0.65f)
                                else -> vc.foreground
                            }
                        )
                    }
                }
            }
        }

        // Banner celebrating today's completion or explaining strict daily lock on tomorrow's preview day
        AnimatedVisibility(
            visible = isSelectedDayTomorrowPreview || justCompletedDay == selectedDay,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val bannerTint = if (isSelectedDayTomorrowPreview) vc.amber else vc.green
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bannerTint.copy(alpha = 0.14f))
                    .border(BorderStroke(1.dp, bannerTint.copy(alpha = 0.45f)), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("charya_timeline_lock_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isSelectedDayTomorrowPreview) Icons.Filled.Lock else Icons.Filled.AutoAwesome,
                    contentDescription = if (isSelectedDayTomorrowPreview) "Unlocks tomorrow" else "Day completed",
                    tint = bannerTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isSelectedDayTomorrowPreview) {
                        "Day $selectedDay unlocks tomorrow. You can plan tasks ahead now, and check them off tomorrow."
                    } else if (selectedDay < targetDays) {
                        "Day $selectedDay logged for today! Day ${selectedDay + 1} unlocks tomorrow on schedule."
                    } else {
                        "Final Day $selectedDay completed! Full Charya blueprint achieved."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = vc.foreground,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. DAY CHECKLIST HEADER + SMART TEMPLATE BUTTON
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DAY $selectedDay CHECKLIST" + if (totalItemsCount > 0) " · $doneItemsCount/$totalItemsCount" else "",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = vc.muted
            )
            Surface(
                onClick = {
                    haptics.select()
                    val suggestions = CharyaStarterTemplates.suggestFor(habit.title, habit.category, dayNumber = selectedDay)
                    onApplyDayTemplate(selectedDay, suggestions)
                },
                shape = RoundedCornerShape(999.dp),
                color = vc.accentSoft,
                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.5f)),
                modifier = Modifier.testTag("charya_day_template_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Add starter checklist",
                        tint = vc.accent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Starter Ideas",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.accent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Checklist items list
        if (activePlan.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(vc.surfaceField)
                    .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = if (isSelectedDayTomorrowPreview) {
                        "Plan tomorrow's Day $selectedDay tasks below or tap Starter Ideas. Checking off unlocks tomorrow."
                    } else {
                        "No tasks entered for Day $selectedDay yet. Type your tasks below or tap Starter Ideas."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activePlan.items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (item.isDone) vc.green.copy(alpha = 0.10f) else vc.surfaceField)
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (item.isDone) vc.green.copy(alpha = 0.40f) else vc.border
                                ),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = !isSelectedDayStrictlyLocked) {
                                haptics.select()
                                onToggleChecklistItem(selectedDay, item.id)
                            }
                            .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                            .testTag("charya_checklist_item_${item.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (item.isDone) vc.green else Color.Transparent)
                                .border(
                                    BorderStroke(
                                        1.5.dp,
                                        when {
                                            item.isDone -> vc.green
                                            isSelectedDayStrictlyLocked -> vc.muted.copy(alpha = 0.40f)
                                            else -> vc.muted
                                        }
                                    ),
                                    RoundedCornerShape(7.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.isDone) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Checked",
                                    tint = vc.onBrightSemantic,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else if (isSelectedDayStrictlyLocked) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Unlocks tomorrow",
                                    tint = vc.muted.copy(alpha = 0.55f),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                item.isDone -> vc.muted
                                isSelectedDayStrictlyLocked -> vc.foreground.copy(alpha = 0.78f)
                                else -> vc.foreground
                            },
                            textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onDeleteDayTask(selectedDay, item.id)
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete checklist task",
                                tint = vc.muted,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Add New Task Input for the Selected Day (allowed for both today and planning tomorrow)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StyledTextField(
                value = newTaskInput,
                onValueChange = { if (it.length <= 120) newTaskInput = it },
                label = if (isSelectedDayTomorrowPreview) "Plan task for Day $selectedDay (Tomorrow)" else "Add task for Day $selectedDay",
                placeholder = "Enter checklist step...",
                modifier = Modifier
                    .weight(1f)
                    .testTag("charya_workspace_add_task_input")
            )
            Surface(
                onClick = {
                    val clean = newTaskInput.trim()
                    if (clean.isNotEmpty()) {
                        haptics.select()
                        onAddDayTask(selectedDay, clean)
                        newTaskInput = ""
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = vc.accent,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("charya_workspace_add_task_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add task",
                        tint = vc.onAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. COMPLETE DAY CTA -> STRICT DAILY TIMELINE (1 DAY PER CALENDAR DAY)
        if (activePlan.isCompleted) {
            val nextDayUnlockedNow = selectedDay < unlockedDay
            val hasTomorrowPreview = !nextDayUnlockedNow && selectedDay < targetDays
            if (nextDayUnlockedNow) {
                PrimaryAccentButton(
                    text = "Open Day ${selectedDay + 1} Checklist",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = {
                        haptics.select()
                        selectedDay += 1
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("charya_workspace_open_next_day")
                )
            } else if (hasTomorrowPreview) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(vc.green.copy(alpha = 0.16f))
                            .border(BorderStroke(1.dp, vc.green.copy(alpha = 0.5f)), RoundedCornerShape(14.dp))
                            .padding(vertical = 12.dp, horizontal = 14.dp)
                            .testTag("charya_day_completed_today_badge"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Day completed",
                            tint = vc.green,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Day $selectedDay Complete · Day ${selectedDay + 1} unlocks tomorrow",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = vc.green
                        )
                    }
                    Surface(
                        onClick = {
                            haptics.tap()
                            selectedDay = selectedDay + 1
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = vc.surfaceField,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("charya_plan_tomorrow_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp, horizontal = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Plan tomorrow",
                                tint = vc.foreground,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Plan Tomorrow's Tasks (Day ${selectedDay + 1})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = vc.foreground
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(vc.green.copy(alpha = 0.16f))
                        .border(BorderStroke(1.dp, vc.green.copy(alpha = 0.5f)), RoundedCornerShape(14.dp))
                        .padding(vertical = 13.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Day completed",
                        tint = vc.green,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Day $selectedDay Completed · Goal Reached",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.green
                    )
                }
            }
        } else if (!canCompleteSelectedDay) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(vc.amber.copy(alpha = 0.14f))
                    .border(BorderStroke(1.dp, vc.amber.copy(alpha = 0.45f)), RoundedCornerShape(14.dp))
                    .padding(vertical = 13.dp, horizontal = 14.dp)
                    .testTag("charya_locked_until_tomorrow_cta"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Unlocks tomorrow",
                    tint = vc.amber,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = if (isSelectedDayTomorrowPreview) {
                        "Day $selectedDay Unlocks Tomorrow"
                    } else {
                        "Complete Day $unlockedDay First"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = vc.amber
                )
            }
        } else {
            val completeLabel = if (selectedDay < targetDays) {
                "Complete Day $selectedDay"
            } else {
                "Complete Final Day $selectedDay"
            }
            PrimaryAccentButton(
                text = if (allItemsChecked) "Done! $completeLabel" else completeLabel,
                icon = Icons.Filled.Check,
                onClick = {
                    haptics.success()
                    val finishingDay = selectedDay
                    onCompleteDay(finishingDay)
                    justCompletedDay = finishingDay
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("charya_complete_day_button")
            )
        }
    }
}

/**
 * Reusable compact time picker row with quick presets + hour/minute steppers for both Charya & Supplement reminders.
 */
@Composable
fun ReminderTimePickerControls(
    hour: Int,
    minute: Int,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    testTagPrefix: String
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Quick Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple("Morning", 8, 0),
                Triple("9:00 AM", 9, 0),
                Triple("Midday", 13, 0),
                Triple("Pre-Work", 17, 0),
                Triple("Evening", 19, 30),
                Triple("Night", 21, 0)
            ).forEach { (label, h, m) ->
                val chosen = hour == h && minute == m
                SelectableChip(
                    label = "$label · ${formatReminderTime12h(h, m)}",
                    selected = chosen,
                    onClick = {
                        haptics.select()
                        onTimeChange(h, m)
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_preset_${h}_${m}")
                )
            }
        }

        // Fine Hour & Minute Steppers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(vc.surfaceField)
                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "REMINDER TIME",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted
                )
                Text(
                    text = formatReminderTime12h(hour, minute),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground,
                    modifier = Modifier.testTag("${testTagPrefix}_time_readout")
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        haptics.tap()
                        val totalMins = ((hour * 60 + minute) - 15 + 1440) % 1440
                        onTimeChange(totalMins / 60, totalMins % 60)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_minus_15m")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "-15m",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = vc.foreground
                        )
                    }
                }
                Surface(
                    onClick = {
                        haptics.tap()
                        val totalMins = (hour * 60 + minute + 15) % 1440
                        onTimeChange(totalMins / 60, totalMins % 60)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = vc.accentSoft,
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_plus_15m")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+15m",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = vc.accent
                        )
                    }
                }
            }
        }
    }
}
