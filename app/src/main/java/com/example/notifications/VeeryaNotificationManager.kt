package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppCustomization
import com.example.data.Habit
import com.example.data.ModuleName
import com.example.data.SupplementItem
import com.example.widget.VeeryaWidgetSnapshot
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

@Serializable
private data class PersistedCharyaReminder(
    val id: String,
    val title: String,
    val hour: Int,
    val minute: Int,
    val focusMinutes: Int,
    val activeDay: Int,
    val requestCode: Int
)

@Serializable
private data class PersistedSupplementReminder(
    val id: String,
    val name: String,
    val dosageLabel: String,
    val hour: Int,
    val minute: Int,
    val requestCode: Int
)

data class PersistedRhythmConfig(
    val intervalHours: Int = 3,
    val activeStartHour: Int = 8,
    val activeEndHour: Int = 21,
    val foodRemindersEnabled: Boolean = false,
    val foodReminderHour: Int = 13,
    val stepAlertsEnabled: Boolean = false,
    val stepReminderHour: Int = 19
)

object VeeryaNotificationManager {

    const val EXTRA_START_MODULE = "extra_start_module"
    const val EXTRA_CHECKPOINT_HOUR = "extra_checkpoint_hour"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_HABIT_TITLE = "extra_habit_title"
    const val EXTRA_HABIT_FOCUS_MINUTES = "extra_habit_focus_minutes"
    const val EXTRA_HABIT_ACTIVE_DAY = "extra_habit_active_day"
    const val EXTRA_SUPPLEMENT_ID = "extra_supplement_id"
    const val EXTRA_SUPPLEMENT_NAME = "extra_supplement_name"
    const val EXTRA_SUPPLEMENT_DOSAGE = "extra_supplement_dosage"

    const val ACTION_THREE_HOUR_PLANNER = "com.example.action.THREE_HOUR_PLANNER"
    const val ACTION_FOOD_REMINDER = "com.example.action.FOOD_REMINDER"
    const val ACTION_STEP_REMINDER = "com.example.action.STEP_REMINDER"
    const val ACTION_TWO_HOUR_TODO_REMINDER = "com.example.action.TWO_HOUR_TODO_REMINDER"
    const val ACTION_CHARYA_REMINDER = "com.example.action.CHARYA_REMINDER"
    const val ACTION_SUPPLEMENT_REMINDER = "com.example.action.SUPPLEMENT_REMINDER"
    const val ACTION_QUICK_LOG_WATER_250ML = "com.example.notifications.ACTION_QUICK_LOG_WATER_250ML"
    const val ACTION_QUICK_LOG_STEPS_500 = "com.example.notifications.ACTION_QUICK_LOG_STEPS_500"
    const val ACTION_QUICK_TAKE_SUPPLEMENT = "com.example.notifications.ACTION_QUICK_TAKE_SUPPLEMENT"

    const val CHANNEL_PLANNER = "veerya_rhythm_planner"
    const val CHANNEL_FOOD = "veerya_food_alerts"
    const val CHANNEL_STEPS = "veerya_step_alerts"
    const val CHANNEL_TODO = "veerya_todo_reminders"
    const val CHANNEL_CHARYA = "veerya_charya_reminders"
    const val CHANNEL_SUPPLEMENTS = "veerya_supplement_reminders"

    val WAKING_THREE_HOUR_SLOTS = listOf(6, 9, 12, 15, 18, 21)

    private val reminderJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private const val TWO_HOURS_MS = 2L * 60L * 60L * 1000L
    private const val PREFS_TODO = "veerya_todo_reminder_prefs"
    private const val KEY_TODO_ENABLED = "todo_reminders_enabled"
    private const val KEY_TODO_PENDING_TITLES = "todo_pending_titles"
    private const val TITLE_DELIMITER = "\u001F"

    private const val PREFS_CUSTOM_REMINDERS = "veerya_custom_reminders_prefs"
    private const val KEY_CHARYA_REMINDERS_JSON = "charya_reminders_json"
    private const val KEY_SUPPLEMENT_REMINDERS_JSON = "supplement_reminders_json"

    private const val PREFS_RHYTHM = "veerya_rhythm_prefs"
    private const val KEY_RHYTHM_INTERVAL = "rhythm_interval_hours"
    private const val KEY_QUIET_START = "quiet_hours_start"
    private const val KEY_QUIET_END = "quiet_hours_end"
    private const val KEY_FOOD_ENABLED = "food_reminders_enabled"
    private const val KEY_FOOD_HOUR = "food_reminder_hour"
    private const val KEY_STEP_ENABLED = "step_alerts_enabled"
    private const val KEY_STEP_HOUR = "step_reminder_hour"
    private const val KEY_ROTATION_IDX = "rhythm_rotation_index"

    const val NOTIFICATION_ID_PLANNER = 2000
    private const val NOTIFICATION_ID_FOOD = 2001
    private const val NOTIFICATION_ID_STEPS = 2002
    private const val NOTIFICATION_ID_STEP_MILESTONE = 2003
    private const val NOTIFICATION_ID_TODO = 2004
    private const val NOTIFICATION_ID_CHARYA_BASE = 2200
    private const val NOTIFICATION_ID_SUPPLEMENT_BASE = 2600

    private const val REQUEST_CODE_PLANNER_BASE = 3100
    private const val REQUEST_CODE_FOOD_ALARM = 3001
    private const val REQUEST_CODE_STEP_ALARM = 3002
    private const val REQUEST_CODE_TODO_ALARM = 3004
    private const val REQUEST_CODE_QUICK_WATER = 4201
    private const val REQUEST_CODE_QUICK_STEPS = 4202
    private const val REQUEST_CODE_CHARYA_BASE = 6000
    private const val REQUEST_CODE_SUPPLEMENT_BASE = 7500
    private const val REQUEST_CODE_QUICK_SUPP_BASE = 9000

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val plannerChannel = NotificationChannel(
            CHANNEL_PLANNER,
            "Daily Rhythm Check-Ins",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Friendly 3–4h check-ins for hydration, steps, and meals during your active hours."
        }

        val foodChannel = NotificationChannel(
            CHANNEL_FOOD,
            "Meal & Fuel Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Daily reminders to log meals, calories, and macros in Veerya Charya."
        }

        val stepChannel = NotificationChannel(
            CHANNEL_STEPS,
            "Steps & Movement Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Daily step goal check-ins and milestone completion alerts."
        }

        val todoChannel = NotificationChannel(
            CHANNEL_TODO,
            "Checklist 2-Hour Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Reminds you every 2 hours about pending checklist tasks until completed."
        }

        val charyaChannel = NotificationChannel(
            CHANNEL_CHARYA,
            "Charya Daily Timers",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Custom daily focus timer reminders for your active Charya routines."
        }

        val supplementChannel = NotificationChannel(
            CHANNEL_SUPPLEMENTS,
            "Fuel Supplement Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Daily intake reminders for Creatine, Whey Protein, Electrolytes, and custom supplements."
        }

        nm.createNotificationChannel(plannerChannel)
        nm.createNotificationChannel(foodChannel)
        nm.createNotificationChannel(stepChannel)
        nm.createNotificationChannel(todoChannel)
        nm.createNotificationChannel(charyaChannel)
        nm.createNotificationChannel(supplementChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun syncSchedules(context: Context, customization: AppCustomization) {
        val appCtx = context.applicationContext
        ensureChannels(appCtx)

        val intervalHours = customization.rhythmIntervalHours.let {
            if (it in AppCustomization.ALLOWED_RHYTHM_INTERVALS) it
            else if (customization.everyThreeHourAlertsEnabled) 3 else 0
        }
        val activeStart = customization.quietHoursStartHour.coerceIn(5, 14)
        val activeEnd = customization.quietHoursEndHour.coerceIn(16, 23).coerceAtLeast(activeStart + 2)

        appCtx.getSharedPreferences(PREFS_RHYTHM, Context.MODE_PRIVATE).edit()
            .putInt(KEY_RHYTHM_INTERVAL, intervalHours)
            .putInt(KEY_QUIET_START, activeStart)
            .putInt(KEY_QUIET_END, activeEnd)
            .putBoolean(KEY_FOOD_ENABLED, customization.foodRemindersEnabled)
            .putInt(KEY_FOOD_HOUR, customization.foodReminderHour.coerceIn(6, 22))
            .putBoolean(KEY_STEP_ENABLED, customization.stepAlertsEnabled)
            .putInt(KEY_STEP_HOUR, customization.stepReminderHour.coerceIn(6, 22))
            .apply()

        // Cancel legacy AlarmManager 3-hour planner alarms so WorkManager owns smart check-ins cleanly
        WAKING_THREE_HOUR_SLOTS.forEach { hour ->
            cancelDailyAlarm(appCtx, ACTION_THREE_HOUR_PLANNER, REQUEST_CODE_PLANNER_BASE + hour)
        }

        // Schedule context-aware WorkManager periodic check-in (Off / Every 3h / Every 4h)
        RhythmCheckInWorker.schedule(appCtx, intervalHours)

        if (customization.foodRemindersEnabled) {
            scheduleDailyAlarm(
                context = appCtx,
                action = ACTION_FOOD_REMINDER,
                requestCode = REQUEST_CODE_FOOD_ALARM,
                hourOfDay = customization.foodReminderHour.coerceIn(6, 22)
            )
        } else {
            cancelDailyAlarm(appCtx, ACTION_FOOD_REMINDER, REQUEST_CODE_FOOD_ALARM)
        }

        if (customization.stepAlertsEnabled) {
            scheduleDailyAlarm(
                context = appCtx,
                action = ACTION_STEP_REMINDER,
                requestCode = REQUEST_CODE_STEP_ALARM,
                hourOfDay = customization.stepReminderHour.coerceIn(6, 22)
            )
        } else {
            cancelDailyAlarm(appCtx, ACTION_STEP_REMINDER, REQUEST_CODE_STEP_ALARM)
        }
    }

    fun readPersistedRhythmConfig(context: Context): PersistedRhythmConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_RHYTHM, Context.MODE_PRIVATE)
        return PersistedRhythmConfig(
            intervalHours = prefs.getInt(KEY_RHYTHM_INTERVAL, 3),
            activeStartHour = prefs.getInt(KEY_QUIET_START, 8).coerceIn(5, 14),
            activeEndHour = prefs.getInt(KEY_QUIET_END, 21).coerceIn(16, 23),
            foodRemindersEnabled = prefs.getBoolean(KEY_FOOD_ENABLED, false),
            foodReminderHour = prefs.getInt(KEY_FOOD_HOUR, 13).coerceIn(6, 22),
            stepAlertsEnabled = prefs.getBoolean(KEY_STEP_ENABLED, false),
            stepReminderHour = prefs.getInt(KEY_STEP_HOUR, 19).coerceIn(6, 22)
        )
    }

    fun readRhythmRotationIndex(context: Context): Int {
        return context.applicationContext
            .getSharedPreferences(PREFS_RHYTHM, Context.MODE_PRIVATE)
            .getInt(KEY_ROTATION_IDX, 0)
            .coerceAtLeast(0)
    }

    fun saveRhythmRotationIndex(context: Context, index: Int) {
        context.applicationContext
            .getSharedPreferences(PREFS_RHYTHM, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_ROTATION_IDX, index.coerceAtLeast(0))
            .apply()
    }

    fun rescheduleFromPersistedPrefs(context: Context) {
        val appCtx = context.applicationContext
        ensureChannels(appCtx)
        val cfg = readPersistedRhythmConfig(appCtx)
        RhythmCheckInWorker.schedule(appCtx, cfg.intervalHours)
        if (cfg.foodRemindersEnabled) {
            scheduleDailyAlarm(appCtx, ACTION_FOOD_REMINDER, REQUEST_CODE_FOOD_ALARM, cfg.foodReminderHour)
        }
        if (cfg.stepAlertsEnabled) {
            scheduleDailyAlarm(appCtx, ACTION_STEP_REMINDER, REQUEST_CODE_STEP_ALARM, cfg.stepReminderHour)
        }
        val (todoEnabled, pendingTitles) = readPendingTodoSnapshot(appCtx)
        if (todoEnabled && pendingTitles.isNotEmpty()) {
            syncTwoHourTodoReminders(appCtx, pendingTitles, enabled = true)
        }
        reschedulePersistedCharyaReminders(appCtx)
        reschedulePersistedSupplementReminders(appCtx)
    }

    fun syncCharyaReminders(context: Context, habits: List<Habit>) {
        val appCtx = context.applicationContext
        ensureChannels(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS_CUSTOM_REMINDERS, Context.MODE_PRIVATE)
        val previous = readPersistedCharyaReminders(prefs)
        val next = habits
            .filter { it.reminderEnabled }
            .map { h ->
                PersistedCharyaReminder(
                    id = h.id,
                    title = h.title.trim().ifBlank { "Charya Focus" }.take(60),
                    hour = h.reminderHour.coerceIn(0, 23),
                    minute = h.reminderMinute.coerceIn(0, 59),
                    focusMinutes = h.safeDailyFocusMinutes,
                    activeDay = h.safeUnlockedDay,
                    requestCode = REQUEST_CODE_CHARYA_BASE + (h.id.hashCode() and 0x03FF)
                )
            }
        val nextCodes = next.map { it.requestCode }.toSet()
        previous.forEach { old ->
            if (old.requestCode !in nextCodes) {
                cancelDailyAlarm(appCtx, ACTION_CHARYA_REMINDER, old.requestCode)
            }
        }
        prefs.edit()
            .putString(KEY_CHARYA_REMINDERS_JSON, reminderJson.encodeToString(next))
            .apply()
        next.forEach { entry ->
            scheduleCharyaAlarm(appCtx, entry)
        }
    }

    fun syncSupplementReminders(context: Context, supplements: List<SupplementItem>) {
        val appCtx = context.applicationContext
        ensureChannels(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS_CUSTOM_REMINDERS, Context.MODE_PRIVATE)
        val previous = readPersistedSupplementReminders(prefs)
        val next = supplements
            .filter { it.reminderEnabled }
            .map { s ->
                PersistedSupplementReminder(
                    id = s.id,
                    name = s.name.trim().ifBlank { "Supplement" }.take(60),
                    dosageLabel = s.dosageLabel.trim().ifBlank { "1 serving" }.take(50),
                    hour = s.reminderHour.coerceIn(0, 23),
                    minute = s.reminderMinute.coerceIn(0, 59),
                    requestCode = REQUEST_CODE_SUPPLEMENT_BASE + (s.id.hashCode() and 0x03FF)
                )
            }
        val nextCodes = next.map { it.requestCode }.toSet()
        previous.forEach { old ->
            if (old.requestCode !in nextCodes) {
                cancelDailyAlarm(appCtx, ACTION_SUPPLEMENT_REMINDER, old.requestCode)
            }
        }
        prefs.edit()
            .putString(KEY_SUPPLEMENT_REMINDERS_JSON, reminderJson.encodeToString(next))
            .apply()
        next.forEach { entry ->
            scheduleSupplementAlarm(appCtx, entry)
        }
    }

    private fun reschedulePersistedCharyaReminders(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_CUSTOM_REMINDERS, Context.MODE_PRIVATE)
        readPersistedCharyaReminders(prefs).forEach { scheduleCharyaAlarm(context, it) }
    }

    private fun reschedulePersistedSupplementReminders(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_CUSTOM_REMINDERS, Context.MODE_PRIVATE)
        readPersistedSupplementReminders(prefs).forEach { scheduleSupplementAlarm(context, it) }
    }

    private fun readPersistedCharyaReminders(prefs: android.content.SharedPreferences): List<PersistedCharyaReminder> {
        val raw = prefs.getString(KEY_CHARYA_REMINDERS_JSON, null) ?: return emptyList()
        return runCatching { reminderJson.decodeFromString<List<PersistedCharyaReminder>>(raw) }
            .getOrDefault(emptyList())
    }

    private fun readPersistedSupplementReminders(prefs: android.content.SharedPreferences): List<PersistedSupplementReminder> {
        val raw = prefs.getString(KEY_SUPPLEMENT_REMINDERS_JSON, null) ?: return emptyList()
        return runCatching { reminderJson.decodeFromString<List<PersistedSupplementReminder>>(raw) }
            .getOrDefault(emptyList())
    }

    private fun scheduleCharyaAlarm(context: Context, entry: PersistedCharyaReminder) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, VeeryaAlertReceiver::class.java).apply {
            action = ACTION_CHARYA_REMINDER
            putExtra(EXTRA_HABIT_ID, entry.id)
            putExtra(EXTRA_HABIT_TITLE, entry.title)
            putExtra(EXTRA_HABIT_FOCUS_MINUTES, entry.focusMinutes)
            putExtra(EXTRA_HABIT_ACTIVE_DAY, entry.activeDay)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            entry.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, entry.hour)
            set(Calendar.MINUTE, entry.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }

    private fun scheduleSupplementAlarm(context: Context, entry: PersistedSupplementReminder) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, VeeryaAlertReceiver::class.java).apply {
            action = ACTION_SUPPLEMENT_REMINDER
            putExtra(EXTRA_SUPPLEMENT_ID, entry.id)
            putExtra(EXTRA_SUPPLEMENT_NAME, entry.name)
            putExtra(EXTRA_SUPPLEMENT_DOSAGE, entry.dosageLabel)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            entry.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, entry.hour)
            set(Calendar.MINUTE, entry.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }

    @SuppressLint("MissingPermission")
    fun showSmartRhythmCheckIn(
        context: Context,
        category: RhythmCategory,
        snapshot: VeeryaWidgetSnapshot
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val fmt = NumberFormat.getIntegerInstance(Locale.US)

        val waterPendingIntent = buildQuickActionBroadcast(
            context = context,
            action = ACTION_QUICK_LOG_WATER_250ML,
            requestCode = REQUEST_CODE_QUICK_WATER,
            notificationId = NOTIFICATION_ID_PLANNER
        )
        val stepsPendingIntent = buildQuickActionBroadcast(
            context = context,
            action = ACTION_QUICK_LOG_STEPS_500,
            requestCode = REQUEST_CODE_QUICK_STEPS,
            notificationId = NOTIFICATION_ID_PLANNER
        )
        val mealTap = buildModulePendingIntent(context, ModuleName.Nutrition, 4011)

        val builder = NotificationCompat.Builder(context, CHANNEL_PLANNER)
            .setSmallIcon(R.drawable.ic_stat_veerya)
            .setColor(0xFFE50914.toInt())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        when (category) {
            RhythmCategory.HYDRATION -> {
                val litersTxt = String.format(Locale.US, "%.2fL", snapshot.waterLiters)
                val targetTxt = String.format(Locale.US, "%.1fL", snapshot.waterTargetLiters)
                val title = "Hydration Check-In"
                val body = "You're at $litersTxt / $targetTxt today. A quick glass keeps energy steady."
                val mainTap = buildModulePendingIntent(context, ModuleName.Wellness, 4013)
                builder
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setContentIntent(mainTap)
                    .addAction(0, "+250ml Water", waterPendingIntent)
                    .addAction(0, "+500 Steps", stepsPendingIntent)
            }
            RhythmCategory.STEPS -> {
                val remaining = (snapshot.stepTarget - snapshot.steps).coerceAtLeast(0)
                val title = "Movement Check-In"
                val body = if (remaining > 0) {
                    "${fmt.format(snapshot.steps)} steps so far · ${fmt.format(remaining)} to go. Ready for a quick walk?"
                } else {
                    "${fmt.format(snapshot.steps)} steps logged — daily target hit! Keep the momentum gentle."
                }
                val mainTap = buildModulePendingIntent(context, ModuleName.Steps, 4012)
                builder
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setContentIntent(mainTap)
                    .addAction(0, "+500 Steps", stepsPendingIntent)
                    .addAction(0, "+250ml Water", waterPendingIntent)
            }
            RhythmCategory.MEAL -> {
                val kcalLeft = (snapshot.calorieTarget - snapshot.calories).coerceAtLeast(0)
                val title = "Fuel Check-In"
                val body = if (snapshot.calories == 0) {
                    "Ready to log your next meal? Target today is ${fmt.format(snapshot.calorieTarget)} kcal."
                } else {
                    "${fmt.format(snapshot.calories)} / ${fmt.format(snapshot.calorieTarget)} kcal (${fmt.format(kcalLeft)} left). Tap to log a meal."
                }
                builder
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setContentIntent(mealTap)
                    .addAction(0, "Log Meal", mealTap)
                    .addAction(0, "+250ml Water", waterPendingIntent)
            }
        }

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_PLANNER, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun buildQuickActionBroadcast(
        context: Context,
        action: String,
        requestCode: Int,
        notificationId: Int
    ): PendingIntent {
        val intent = Intent(context, VeeryaAlertReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleDailyAlarm(
        context: Context,
        action: String,
        requestCode: Int,
        hourOfDay: Int,
        checkpointHour: Int? = null
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, VeeryaAlertReceiver::class.java).apply {
            this.action = action
            if (checkpointHour != null) {
                putExtra(EXTRA_CHECKPOINT_HOUR, checkpointHour)
            }
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }

    private fun cancelDailyAlarm(context: Context, action: String, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, VeeryaAlertReceiver::class.java).apply {
            this.action = action
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    fun syncTwoHourTodoReminders(
        context: Context,
        pendingTaskTitles: List<String>,
        enabled: Boolean
    ) {
        ensureChannels(context)
        val cleaned = pendingTaskTitles.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_TODO, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_TODO_ENABLED, enabled)
            .putString(KEY_TODO_PENDING_TITLES, cleaned.joinToString(TITLE_DELIMITER))
            .apply()

        if (enabled && cleaned.isNotEmpty()) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, VeeryaAlertReceiver::class.java).apply {
                action = ACTION_TWO_HOUR_TODO_REMINDER
            }
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_TODO_ALARM,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + TWO_HOURS_MS,
                TWO_HOURS_MS,
                pending
            )
        } else {
            cancelTwoHourTodoReminders(context)
        }
    }

    fun cancelTwoHourTodoReminders(context: Context) {
        cancelDailyAlarm(context, ACTION_TWO_HOUR_TODO_REMINDER, REQUEST_CODE_TODO_ALARM)
    }

    fun readPendingTodoSnapshot(context: Context): Pair<Boolean, List<String>> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_TODO, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_TODO_ENABLED, true)
        val raw = prefs.getString(KEY_TODO_PENDING_TITLES, "").orEmpty()
        val titles = if (raw.isBlank()) emptyList() else raw.split(TITLE_DELIMITER).filter { it.isNotBlank() }
        return enabled to titles
    }

    @SuppressLint("MissingPermission")
    fun showTwoHourTodoReminder(
        context: Context,
        pendingTitles: List<String>
    ): Boolean {
        if (!hasNotificationPermission(context) || pendingTitles.isEmpty()) return false
        ensureChannels(context)
        val count = pendingTitles.size
        val firstTask = pendingTitles.first()
        val title = if (count == 1) "Task Reminder · 1 Pending" else "Checklist Reminder · $count Tasks Pending"
        val body = if (count == 1) {
            "$firstTask — complete it now to earn +25 XP."
        } else {
            "$firstTask (+${count - 1} more). Complete tasks to claim your XP reward."
        }

        val tapIntent = buildModulePendingIntent(context, ModuleName.Home, 4004)
        val notification = NotificationCompat.Builder(context, CHANNEL_TODO)
            .setSmallIcon(R.drawable.ic_stat_veerya)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(0xFFE50914.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .addAction(0, "Open Checklist", tapIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_TODO, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun showThreeHourPlannerCheckIn(
        context: Context,
        checkpointHour: Int,
        currentSteps: Int,
        stepTarget: Int,
        caloriesLogged: Int,
        calorieTarget: Int
    ): Boolean {
        val snapshot = VeeryaWidgetSnapshot(
            dateKey = "",
            steps = currentSteps,
            stepTarget = stepTarget,
            calories = caloriesLogged,
            calorieTarget = calorieTarget,
            protein = 0,
            carbs = 0,
            fats = 0
        )
        val category = when (checkpointHour % 3) {
            0 -> RhythmCategory.HYDRATION
            1 -> RhythmCategory.STEPS
            else -> RhythmCategory.MEAL
        }
        return showSmartRhythmCheckIn(context, category, snapshot)
    }

    @SuppressLint("MissingPermission")
    fun showFoodReminder(
        context: Context,
        caloriesLogged: Int,
        calorieTarget: Int
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val fmt = NumberFormat.getIntegerInstance(Locale.US)
        val remaining = (calorieTarget - caloriesLogged).coerceAtLeast(0)
        val body = if (caloriesLogged == 0) {
            "No meals logged yet today. Tap to log your meal and track your ${fmt.format(calorieTarget)} kcal target."
        } else {
            "${fmt.format(caloriesLogged)} of ${fmt.format(calorieTarget)} kcal logged (${fmt.format(remaining)} kcal left)."
        }

        val tapIntent = buildModulePendingIntent(context, ModuleName.Nutrition, 4001)
        val notification = NotificationCompat.Builder(context, CHANNEL_FOOD)
            .setSmallIcon(R.drawable.ic_stat_veerya)
            .setContentTitle("Fuel Check-In · Log Your Meal")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(0xFFE50914.toInt())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .addAction(0, "Log Food", tapIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_FOOD, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun showStepReminder(
        context: Context,
        currentSteps: Int,
        stepTarget: Int
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val fmt = NumberFormat.getIntegerInstance(Locale.US)
        val remaining = (stepTarget - currentSteps).coerceAtLeast(0)
        val body = if (remaining == 0) {
            "You already hit ${fmt.format(currentSteps)} steps today — daily goal crushed!"
        } else {
            "You're at ${fmt.format(currentSteps)} / ${fmt.format(stepTarget)} steps. Only ${fmt.format(remaining)} more to close today's ring."
        }

        val tapIntent = buildModulePendingIntent(context, ModuleName.Steps, 4002)
        val stepsAction = buildQuickActionBroadcast(
            context = context,
            action = ACTION_QUICK_LOG_STEPS_500,
            requestCode = REQUEST_CODE_QUICK_STEPS + 10,
            notificationId = NOTIFICATION_ID_STEPS
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_STEPS)
            .setSmallIcon(R.drawable.ic_stat_veerya)
            .setContentTitle("Daily Steps Alert")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(0xFFE50914.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .addAction(0, "+500 Steps", stepsAction)
            .addAction(0, "Open Steps", tapIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_STEPS, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun showStepGoalReached(
        context: Context,
        currentSteps: Int,
        stepTarget: Int
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val fmt = NumberFormat.getIntegerInstance(Locale.US)
        val body = "Daily step target reached: ${fmt.format(currentSteps)} / ${fmt.format(stepTarget)} steps logged today!"
        val tapIntent = buildModulePendingIntent(context, ModuleName.Steps, 4003)
        val notification = NotificationCompat.Builder(context, CHANNEL_STEPS)
            .setSmallIcon(R.drawable.ic_stat_veerya)
            .setContentTitle("Step Milestone Unlocked")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(0xFFE50914.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_STEP_MILESTONE, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun showCharyaReminder(
        context: Context,
        habitId: String,
        title: String,
        focusMinutes: Int,
        activeDay: Int
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val notifId = NOTIFICATION_ID_CHARYA_BASE + (habitId.hashCode() and 0x01FF)
        val tapIntent = buildModulePendingIntent(context, ModuleName.Charya, notifId)
        val body = "Day $activeDay checklist is ready (${focusMinutes}m focus block). Open Charya to start your session."
        val notification = NotificationCompat.Builder(context, CHANNEL_CHARYA)
            .setSmallIcon(R.drawable.ic_stat_veerya)
            .setContentTitle("Charya Timer · $title")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(0xFFE50914.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .addAction(0, "Open Charya", tapIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun showSupplementReminder(
        context: Context,
        supplementId: String,
        name: String,
        dosageLabel: String
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val slot = supplementId.hashCode() and 0x01FF
        val notifId = NOTIFICATION_ID_SUPPLEMENT_BASE + slot
        val tapIntent = buildModulePendingIntent(context, ModuleName.Nutrition, notifId)
        val markTakenIntent = Intent(context, VeeryaAlertReceiver::class.java).apply {
            action = ACTION_QUICK_TAKE_SUPPLEMENT
            putExtra(EXTRA_SUPPLEMENT_ID, supplementId)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val markTakenPending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_QUICK_SUPP_BASE + slot,
            markTakenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = "$dosageLabel · Tap Mark Taken to check off today's stack and keep your streak alive."
        val notification = NotificationCompat.Builder(context, CHANNEL_SUPPLEMENTS)
            .setSmallIcon(R.drawable.ic_stat_veerya)
            .setContentTitle("Fuel Stack · Time for $name")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(0xFFE50914.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .addAction(0, "Mark Taken", markTakenPending)
            .addAction(0, "Open Fuel", tapIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun buildModulePendingIntent(
        context: Context,
        module: ModuleName,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_START_MODULE, module.name)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
