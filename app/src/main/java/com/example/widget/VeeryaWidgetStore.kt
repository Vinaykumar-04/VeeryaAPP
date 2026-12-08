package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.data.AppCustomization
import com.example.data.DateUtils
import com.example.data.ModuleName
import com.example.data.TodoTask
import com.example.data.WarriorRewardRank
import com.example.notifications.RhythmCategory
import com.example.notifications.VeeryaNotificationManager
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

enum class WidgetSizeBucket {
    COMPACT, // ~2x1
    MEDIUM,  // ~4x1 or 2x2
    LARGE    // ~4x2 unified priority dashboard
}

data class WidgetTodoItem(
    val id: String,
    val title: String
)

data class VeeryaWidgetSnapshot(
    val dateKey: String,
    val steps: Int,
    val stepTarget: Int,
    val calories: Int,
    val calorieTarget: Int,
    val protein: Int,
    val carbs: Int,
    val fats: Int,
    val waterLiters: Double = 0.0,
    val waterTargetLiters: Double = 3.0,
    val surfaceStyle: String = AppCustomization.WIDGET_SURFACE_GLASS,
    val accentKey: String = AppCustomization.ACCENT_CRIMSON,
    val customAccentHex: String = "#E81C25",
    val opacity: Float = 0.94f,
    val customLabel: String = "",
    val zenMode: Boolean = false,
    val topPriority: String = AppCustomization.WIDGET_PRIORITY_HYDRATION,
    val showMacros: Boolean = true,
    val showQuickActions: Boolean = true,
    val showProgressBar: Boolean = true,
    val showRankBadge: Boolean = true,
    val pendingTodos: List<WidgetTodoItem> = emptyList(),
    val todoXp: Int = 0,
    val todoRemindersEnabled: Boolean = true
)

object VeeryaWidgetStore {
    private const val PREFS_NAME = "veerya_widget_prefs"
    private const val KEY_DATE = "date_key"
    private const val KEY_STEPS = "steps"
    private const val KEY_STEP_TARGET = "step_target"
    private const val KEY_CALORIES = "calories"
    private const val KEY_CALORIE_TARGET = "calorie_target"
    private const val KEY_PROTEIN = "protein"
    private const val KEY_CARBS = "carbs"
    private const val KEY_FATS = "fats"
    private const val KEY_WATER_LITERS = "water_liters"
    private const val KEY_WATER_TARGET = "water_target_liters"
    private const val KEY_SURFACE_STYLE = "surface_style"
    private const val KEY_ACCENT_KEY = "accent_key"
    private const val KEY_CUSTOM_ACCENT_HEX = "custom_accent_hex"
    private const val KEY_OPACITY = "opacity"
    private const val KEY_CUSTOM_LABEL = "custom_label"
    private const val KEY_ZEN_MODE = "zen_mode"
    private const val KEY_TOP_PRIORITY = "top_priority"
    private const val KEY_ACTIVE_USER_ID = "active_user_id"
    private const val KEY_SHOW_MACROS = "show_macros"
    private const val KEY_SHOW_QUICK_ACTIONS = "show_quick_actions"
    private const val KEY_SHOW_PROGRESS_BAR = "show_progress_bar"
    private const val KEY_SHOW_RANK_BADGE = "show_rank_badge"
    private const val KEY_TODO_ITEMS = "todo_pending_items"
    private const val KEY_TODO_XP = "todo_xp"
    private const val KEY_TODO_REMINDERS = "todo_reminders_enabled"
    private const val KEY_COMPLETED_FROM_WIDGET = "todo_completed_from_widget"
    private const val KEY_LAST_LOG_HYDRATION = "last_log_hydration_ms"
    private const val KEY_LAST_LOG_STEPS = "last_log_steps_ms"
    private const val KEY_LAST_LOG_MEAL = "last_log_meal_ms"

    private const val ITEM_DELIMITER = "\u001E"
    private const val FIELD_DELIMITER = "\u001F"

    fun saveAndRefresh(
        context: Context,
        steps: Int,
        stepTarget: Int,
        calories: Int,
        calorieTarget: Int,
        protein: Int,
        carbs: Int,
        fats: Int,
        waterLiters: Double = 0.0,
        waterTargetLiters: Double = 3.0,
        surfaceStyle: String = AppCustomization.WIDGET_SURFACE_GLASS,
        accentKey: String = AppCustomization.ACCENT_CRIMSON,
        customAccentHex: String = "#E81C25",
        opacity: Float = 0.94f,
        customLabel: String = "",
        zenMode: Boolean = false,
        topPriority: String = AppCustomization.WIDGET_PRIORITY_HYDRATION,
        activeUserId: String? = null,
        showMacros: Boolean = true,
        showQuickActions: Boolean = true,
        showProgressBar: Boolean = true,
        showRankBadge: Boolean = true,
        todoTasks: List<TodoTask> = emptyList(),
        todoXp: Int = 0,
        todoRemindersEnabled: Boolean = true
    ) {
        val pendingEncoded = todoTasks
            .filter { !it.completed && it.title.isNotBlank() }
            .take(12)
            .joinToString(ITEM_DELIMITER) { task ->
                val cleanId = task.id.replace(ITEM_DELIMITER, "").replace(FIELD_DELIMITER, "")
                val cleanTitle = task.title.trim().replace(ITEM_DELIMITER, " ").replace(FIELD_DELIMITER, " ")
                "$cleanId$FIELD_DELIMITER$cleanTitle"
            }

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DATE, DateUtils.localDateKey())
            .putInt(KEY_STEPS, steps.coerceAtLeast(0))
            .putInt(KEY_STEP_TARGET, stepTarget.coerceAtLeast(1000))
            .putInt(KEY_CALORIES, calories.coerceAtLeast(0))
            .putInt(KEY_CALORIE_TARGET, calorieTarget.coerceAtLeast(500))
            .putInt(KEY_PROTEIN, protein.coerceAtLeast(0))
            .putInt(KEY_CARBS, carbs.coerceAtLeast(0))
            .putInt(KEY_FATS, fats.coerceAtLeast(0))
            .putFloat(KEY_WATER_LITERS, waterLiters.toFloat().coerceIn(0f, 12f))
            .putFloat(KEY_WATER_TARGET, waterTargetLiters.toFloat().coerceIn(1f, 10f))
            .putString(KEY_SURFACE_STYLE, surfaceStyle)
            .putString(KEY_ACCENT_KEY, accentKey)
            .putString(KEY_CUSTOM_ACCENT_HEX, AppCustomization.normalizeHexOrDefault(customAccentHex))
            .putFloat(KEY_OPACITY, opacity.coerceIn(0.45f, 1.0f))
            .putString(KEY_CUSTOM_LABEL, customLabel.trim().take(16))
            .putBoolean(KEY_ZEN_MODE, zenMode)
            .putString(KEY_TOP_PRIORITY, topPriority)
            .apply {
                if (!activeUserId.isNullOrBlank()) {
                    putString(KEY_ACTIVE_USER_ID, activeUserId)
                }
            }
            .putBoolean(KEY_SHOW_MACROS, showMacros)
            .putBoolean(KEY_SHOW_QUICK_ACTIONS, showQuickActions)
            .putBoolean(KEY_SHOW_PROGRESS_BAR, showProgressBar)
            .putBoolean(KEY_SHOW_RANK_BADGE, showRankBadge)
            .putString(KEY_TODO_ITEMS, pendingEncoded)
            .putInt(KEY_TODO_XP, todoXp.coerceAtLeast(0))
            .putBoolean(KEY_TODO_REMINDERS, todoRemindersEnabled)
            .apply()

        refreshAllWidgets(context.applicationContext)
    }

    fun readActiveUserId(context: Context): String? {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVE_USER_ID, null)
            ?.takeIf { it.isNotBlank() }
    }

    fun recordCategoryLogged(context: Context, category: String) {
        val key = when (category.uppercase()) {
            RhythmCategory.HYDRATION.name -> KEY_LAST_LOG_HYDRATION
            RhythmCategory.STEPS.name -> KEY_LAST_LOG_STEPS
            RhythmCategory.MEAL.name -> KEY_LAST_LOG_MEAL
            else -> return
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(key, System.currentTimeMillis())
            .apply()
    }

    fun wasCategoryLoggedWithin(context: Context, category: String, windowMs: Long): Boolean {
        val key = when (category.uppercase()) {
            RhythmCategory.HYDRATION.name -> KEY_LAST_LOG_HYDRATION
            RhythmCategory.STEPS.name -> KEY_LAST_LOG_STEPS
            RhythmCategory.MEAL.name -> KEY_LAST_LOG_MEAL
            else -> return false
        }
        val lastMs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(key, 0L)
        if (lastMs <= 0L) return false
        return (System.currentTimeMillis() - lastMs) in 0L..windowMs
    }

    fun incrementStepsFromWidget(context: Context, delta: Int = 500): Int {
        val appCtx = context.applicationContext
        val snapshot = readSnapshot(appCtx)
        val updatedSteps = (snapshot.steps + delta).coerceIn(0, 200_000)
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DATE, DateUtils.localDateKey())
            .putInt(KEY_STEPS, updatedSteps)
            .putLong(KEY_LAST_LOG_STEPS, System.currentTimeMillis())
            .apply()
        refreshAllWidgets(appCtx)
        return updatedSteps
    }

    fun incrementWaterFromWidget(context: Context, deltaLiters: Double = 0.25): Double {
        val appCtx = context.applicationContext
        val snapshot = readSnapshot(appCtx)
        val next = (snapshot.waterLiters + deltaLiters).coerceIn(0.0, 12.0)
        val rounded = kotlin.math.round(next * 100.0) / 100.0
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DATE, DateUtils.localDateKey())
            .putFloat(KEY_WATER_LITERS, rounded.toFloat())
            .putLong(KEY_LAST_LOG_HYDRATION, System.currentTimeMillis())
            .apply()
        refreshAllWidgets(appCtx)
        return rounded
    }

    fun completeChecklistTaskFromWidget(context: Context, taskId: String) {
        if (taskId.isBlank()) return
        val appCtx = context.applicationContext
        val snapshot = readSnapshot(appCtx)
        val matched = snapshot.pendingTodos.firstOrNull { it.id == taskId } ?: return
        val remaining = snapshot.pendingTodos.filterNot { it.id == matched.id }
        val clearedAll = remaining.isEmpty()
        val earned = WarriorRewardRank.XP_PER_TASK +
            if (clearedAll) WarriorRewardRank.XP_CLEAR_ALL_BONUS else 0
        val nextXp = snapshot.todoXp + earned

        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existingCompleted = prefs.getStringSet(KEY_COMPLETED_FROM_WIDGET, emptySet())
            ?.toMutableSet() ?: mutableSetOf()
        existingCompleted.add(taskId)

        val reEncoded = remaining.joinToString(ITEM_DELIMITER) { "${it.id}$FIELD_DELIMITER${it.title}" }
        prefs.edit()
            .putString(KEY_TODO_ITEMS, reEncoded)
            .putInt(KEY_TODO_XP, nextXp)
            .putStringSet(KEY_COMPLETED_FROM_WIDGET, existingCompleted)
            .apply()

        VeeryaNotificationManager.syncTwoHourTodoReminders(
            context = appCtx,
            pendingTaskTitles = remaining.map { it.title },
            enabled = snapshot.todoRemindersEnabled
        )
        refreshAllWidgets(appCtx)
    }

    fun consumeWidgetCompletedTaskIds(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ids = prefs.getStringSet(KEY_COMPLETED_FROM_WIDGET, emptySet())?.toSet() ?: emptySet()
        if (ids.isNotEmpty()) {
            prefs.edit().remove(KEY_COMPLETED_FROM_WIDGET).apply()
        }
        return ids
    }

    fun readSnapshot(context: Context): VeeryaWidgetSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = DateUtils.localDateKey()
        val storedDate = prefs.getString(KEY_DATE, today) ?: today
        val isToday = storedDate == today
        val rawTodos = prefs.getString(KEY_TODO_ITEMS, "").orEmpty()
        val parsedTodos = if (rawTodos.isBlank()) {
            emptyList()
        } else {
            rawTodos.split(ITEM_DELIMITER).mapNotNull { entry ->
                val parts = entry.split(FIELD_DELIMITER, limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    WidgetTodoItem(id = parts[0], title = parts[1])
                } else null
            }
        }
        return VeeryaWidgetSnapshot(
            dateKey = today,
            steps = if (isToday) prefs.getInt(KEY_STEPS, 0) else 0,
            stepTarget = prefs.getInt(KEY_STEP_TARGET, 10000).coerceAtLeast(1000),
            calories = if (isToday) prefs.getInt(KEY_CALORIES, 0) else 0,
            calorieTarget = prefs.getInt(KEY_CALORIE_TARGET, 2200).coerceAtLeast(500),
            protein = if (isToday) prefs.getInt(KEY_PROTEIN, 0) else 0,
            carbs = if (isToday) prefs.getInt(KEY_CARBS, 0) else 0,
            fats = if (isToday) prefs.getInt(KEY_FATS, 0) else 0,
            waterLiters = if (isToday) prefs.getFloat(KEY_WATER_LITERS, 0f).toDouble().coerceIn(0.0, 12.0) else 0.0,
            waterTargetLiters = prefs.getFloat(KEY_WATER_TARGET, 3.0f).toDouble().coerceIn(1.0, 10.0),
            surfaceStyle = prefs.getString(KEY_SURFACE_STYLE, AppCustomization.WIDGET_SURFACE_GLASS)
                ?: AppCustomization.WIDGET_SURFACE_GLASS,
            accentKey = prefs.getString(KEY_ACCENT_KEY, AppCustomization.ACCENT_CRIMSON)
                ?: AppCustomization.ACCENT_CRIMSON,
            customAccentHex = AppCustomization.normalizeHexOrDefault(
                prefs.getString(KEY_CUSTOM_ACCENT_HEX, "#E81C25")
            ),
            opacity = prefs.getFloat(KEY_OPACITY, 0.94f).coerceIn(0.45f, 1.0f),
            customLabel = prefs.getString(KEY_CUSTOM_LABEL, "").orEmpty().trim().take(16),
            zenMode = prefs.getBoolean(KEY_ZEN_MODE, false),
            topPriority = prefs.getString(KEY_TOP_PRIORITY, AppCustomization.WIDGET_PRIORITY_HYDRATION)
                ?: AppCustomization.WIDGET_PRIORITY_HYDRATION,
            showMacros = prefs.getBoolean(KEY_SHOW_MACROS, true),
            showQuickActions = prefs.getBoolean(KEY_SHOW_QUICK_ACTIONS, true),
            showProgressBar = prefs.getBoolean(KEY_SHOW_PROGRESS_BAR, true),
            showRankBadge = prefs.getBoolean(KEY_SHOW_RANK_BADGE, true),
            pendingTodos = parsedTodos,
            todoXp = prefs.getInt(KEY_TODO_XP, 0).coerceAtLeast(0),
            todoRemindersEnabled = prefs.getBoolean(KEY_TODO_REMINDERS, true)
        )
    }

    fun resolveSizeBucket(options: Bundle?, defaultBucket: WidgetSizeBucket = WidgetSizeBucket.MEDIUM): WidgetSizeBucket {
        if (options == null) return defaultBucket
        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        if (minW == 0 && minH == 0) return defaultBucket
        return when {
            minH < 95 && minW < 230 -> WidgetSizeBucket.COMPACT
            minW >= 240 && minH >= 120 -> WidgetSizeBucket.LARGE
            else -> WidgetSizeBucket.MEDIUM
        }
    }

    fun effectiveSurfaceDrawable(snapshot: VeeryaWidgetSnapshot): Int {
        if (snapshot.zenMode) return R.drawable.bg_widget_obsidian
        return surfaceDrawableFor(snapshot.surfaceStyle)
    }

    fun surfaceDrawableFor(surfaceStyle: String): Int {
        return when (surfaceStyle) {
            AppCustomization.WIDGET_SURFACE_OBSIDIAN -> R.drawable.bg_widget_obsidian
            AppCustomization.WIDGET_SURFACE_CRIMSON -> R.drawable.bg_widget_crimson_rim
            AppCustomization.WIDGET_SURFACE_MINIMAL -> R.drawable.bg_widget_minimal_clear
            else -> R.drawable.bg_widget_glass
        }
    }

    fun accentPillDrawableFor(accentKey: String): Int {
        return when (accentKey) {
            AppCustomization.ACCENT_AMBER -> R.drawable.bg_widget_amber_pill
            AppCustomization.ACCENT_CYAN -> R.drawable.bg_widget_cyan_pill
            AppCustomization.ACCENT_EMERALD -> R.drawable.bg_widget_emerald_pill
            AppCustomization.ACCENT_PLATINUM -> R.drawable.bg_widget_platinum_pill
            else -> R.drawable.bg_widget_accent_pill
        }
    }

    fun accentColorIntFor(accentKey: String, customHex: String = "#E81C25"): Int {
        return when (accentKey) {
            AppCustomization.ACCENT_AMBER -> Color.parseColor("#FFF59E0B")
            AppCustomization.ACCENT_CYAN -> Color.parseColor("#FF06B6D4")
            AppCustomization.ACCENT_EMERALD -> Color.parseColor("#FF10B981")
            AppCustomization.ACCENT_PLATINUM -> Color.parseColor("#FFE4E4EC")
            AppCustomization.ACCENT_CUSTOM -> try {
                Color.parseColor(AppCustomization.normalizeHexOrDefault(customHex))
            } catch (_: Exception) {
                Color.parseColor("#FFE81C25")
            }
            else -> Color.parseColor("#FFE81C25")
        }
    }

    fun accentOnColorIntFor(accentKey: String, customHex: String = "#E81C25"): Int {
        val colorInt = accentColorIntFor(accentKey, customHex)
        val r = Color.red(colorInt) / 255f
        val g = Color.green(colorInt) / 255f
        val b = Color.blue(colorInt) / 255f
        val luminance = 0.299f * r + 0.587f * g + 0.114f * b
        return if (luminance > 0.58f) Color.BLACK else Color.WHITE
    }

    fun formatWidgetHeader(customLabel: String, defaultHeader: String): String {
        val clean = customLabel.trim().uppercase()
        return if (clean.isNotEmpty()) "$clean · $defaultHeader" else defaultHeader
    }

    fun buildCompactViews(
        context: Context,
        snapshot: VeeryaWidgetSnapshot,
        label: String,
        heroValue: String,
        actionLabel: String,
        rootIntent: PendingIntent,
        actionIntent: PendingIntent
    ): RemoteViews {
        val surfaceRes = effectiveSurfaceDrawable(snapshot)
        val accentPillRes = accentPillDrawableFor(snapshot.accentKey)
        val accentColorInt = accentColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
        val accentOnColorInt = accentOnColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
        val bgAlpha = (snapshot.opacity.coerceIn(0.45f, 1.0f) * 255f).roundToInt().coerceIn(115, 255)

        val views = RemoteViews(context.packageName, R.layout.widget_veerya_compact)
        views.setImageViewResource(R.id.widget_compact_bg, surfaceRes)
        views.setInt(R.id.widget_compact_bg, "setImageAlpha", bgAlpha)
        views.setTextViewText(R.id.widget_compact_label, label.uppercase())
        views.setTextViewText(R.id.widget_compact_value, heroValue)
        views.setTextViewText(R.id.widget_compact_action, actionLabel)
        views.setInt(R.id.widget_compact_action, "setBackgroundResource", accentPillRes)
        views.setTextColor(R.id.widget_compact_action, accentOnColorInt)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(
                R.id.widget_compact_action,
                "setBackgroundTintList",
                ColorStateList.valueOf(accentColorInt)
            )
        }
        views.setViewVisibility(
            R.id.widget_compact_action,
            if (snapshot.showQuickActions) View.VISIBLE else View.GONE
        )
        views.setOnClickPendingIntent(R.id.widget_compact_root, rootIntent)
        views.setOnClickPendingIntent(R.id.widget_compact_action, actionIntent)
        return views
    }

    private data class PrioritySlotSpec(
        val key: String,
        val label: String,
        val heroValue: String,
        val compactRowText: String,
        val progressPct: Int,
        val actionText: String,
        val actionPendingIntent: PendingIntent
    )

    fun buildPriorityLargeViews(
        context: Context,
        snapshot: VeeryaWidgetSnapshot,
        waterActionIntent: PendingIntent,
        stepsActionIntent: PendingIntent,
        mealActionIntent: PendingIntent,
        openHomeIntent: PendingIntent
    ): RemoteViews {
        val fmt = NumberFormat.getIntegerInstance(Locale.US)
        val surfaceRes = effectiveSurfaceDrawable(snapshot)
        val accentPillRes = accentPillDrawableFor(snapshot.accentKey)
        val accentColorInt = accentColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
        val accentOnColorInt = accentOnColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
        val bgAlpha = (snapshot.opacity.coerceIn(0.45f, 1.0f) * 255f).roundToInt().coerceIn(115, 255)

        val waterPct = ((snapshot.waterLiters / snapshot.waterTargetLiters.coerceAtLeast(0.5)) * 100.0)
            .roundToInt().coerceIn(0, 100)
        val stepsPct = ((snapshot.steps.toFloat() / snapshot.stepTarget.coerceAtLeast(1).toFloat()) * 100f)
            .roundToInt().coerceIn(0, 100)
        val fuelPct = ((snapshot.calories.toFloat() / snapshot.calorieTarget.coerceAtLeast(1).toFloat()) * 100f)
            .roundToInt().coerceIn(0, 100)

        val waterL = String.format(Locale.US, "%.2f", snapshot.waterLiters)
        val waterTargetL = String.format(Locale.US, "%.1f", snapshot.waterTargetLiters)

        val slotsByKey = mapOf(
            AppCustomization.WIDGET_PRIORITY_HYDRATION to PrioritySlotSpec(
                key = AppCustomization.WIDGET_PRIORITY_HYDRATION,
                label = "HYDRATION · PRIORITY",
                heroValue = "$waterL / $waterTargetL L",
                compactRowText = "Water · $waterL / $waterTargetL L",
                progressPct = waterPct,
                actionText = "+250ml",
                actionPendingIntent = waterActionIntent
            ),
            AppCustomization.WIDGET_PRIORITY_STEPS to PrioritySlotSpec(
                key = AppCustomization.WIDGET_PRIORITY_STEPS,
                label = "STEPS · PRIORITY",
                heroValue = "${fmt.format(snapshot.steps)} / ${fmt.format(snapshot.stepTarget)}",
                compactRowText = "Steps · ${fmt.format(snapshot.steps)} / ${fmt.format(snapshot.stepTarget)}",
                progressPct = stepsPct,
                actionText = "+500",
                actionPendingIntent = stepsActionIntent
            ),
            AppCustomization.WIDGET_PRIORITY_FUEL to PrioritySlotSpec(
                key = AppCustomization.WIDGET_PRIORITY_FUEL,
                label = "FUEL · PRIORITY",
                heroValue = "${fmt.format(snapshot.calories)} / ${fmt.format(snapshot.calorieTarget)} kcal",
                compactRowText = "Fuel · ${fmt.format(snapshot.calories)} kcal · P ${snapshot.protein}g",
                progressPct = fuelPct,
                actionText = "+ Meal",
                actionPendingIntent = mealActionIntent
            )
        )

        val orderedKeys = listOf(
            snapshot.topPriority,
            AppCustomization.WIDGET_PRIORITY_HYDRATION,
            AppCustomization.WIDGET_PRIORITY_STEPS,
            AppCustomization.WIDGET_PRIORITY_FUEL
        ).distinct()
        val ordered = orderedKeys.mapNotNull { slotsByKey[it] }
        val r1 = ordered[0]
        val r2 = ordered[1]
        val r3 = ordered[2]

        val views = RemoteViews(context.packageName, R.layout.widget_veerya_priority_large)
        views.setImageViewResource(R.id.widget_priority_bg, surfaceRes)
        views.setInt(R.id.widget_priority_bg, "setImageAlpha", bgAlpha)
        views.setTextViewText(
            R.id.widget_priority_header,
            formatWidgetHeader(snapshot.customLabel, if (snapshot.zenMode) "ZEN HUB" else "PRIORITY HUB")
        )
        views.setTextViewText(R.id.widget_priority_badge, snapshot.dateKey)

        views.setTextViewText(R.id.widget_priority_r1_label, r1.label)
        views.setTextViewText(R.id.widget_priority_r1_value, r1.heroValue)
        views.setTextViewText(R.id.widget_priority_r1_btn, r1.actionText)
        views.setInt(R.id.widget_priority_r1_btn, "setBackgroundResource", accentPillRes)
        views.setTextColor(R.id.widget_priority_r1_btn, accentOnColorInt)
        views.setProgressBar(R.id.widget_priority_r1_progress, 100, r1.progressPct, false)
        views.setViewVisibility(
            R.id.widget_priority_r1_progress,
            if (snapshot.showProgressBar) View.VISIBLE else View.GONE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(R.id.widget_priority_r1_progress, "setProgressTintList", ColorStateList.valueOf(accentColorInt))
            views.setColorStateList(R.id.widget_priority_r1_btn, "setBackgroundTintList", ColorStateList.valueOf(accentColorInt))
        }

        views.setTextViewText(R.id.widget_priority_r2_text, r2.compactRowText)
        views.setTextViewText(R.id.widget_priority_r2_btn, r2.actionText)
        views.setTextViewText(R.id.widget_priority_r3_text, r3.compactRowText)
        views.setTextViewText(R.id.widget_priority_r3_btn, r3.actionText)

        val btnVis = if (snapshot.showQuickActions) View.VISIBLE else View.GONE
        views.setViewVisibility(R.id.widget_priority_r1_btn, btnVis)
        views.setViewVisibility(R.id.widget_priority_r2_btn, btnVis)
        views.setViewVisibility(R.id.widget_priority_r3_btn, btnVis)

        views.setOnClickPendingIntent(R.id.widget_priority_root, openHomeIntent)
        views.setOnClickPendingIntent(R.id.widget_priority_r1_btn, r1.actionPendingIntent)
        views.setOnClickPendingIntent(R.id.widget_priority_r2_btn, r2.actionPendingIntent)
        views.setOnClickPendingIntent(R.id.widget_priority_r3_btn, r3.actionPendingIntent)
        return views
    }

    fun refreshAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)

        val stepsIds = manager.getAppWidgetIds(ComponentName(context, VeeryaStepsWidgetProvider::class.java))
        if (stepsIds.isNotEmpty()) {
            VeeryaStepsWidgetProvider.updateWidgets(context, manager, stepsIds)
        }

        val fuelIds = manager.getAppWidgetIds(ComponentName(context, VeeryaFuelWidgetProvider::class.java))
        if (fuelIds.isNotEmpty()) {
            VeeryaFuelWidgetProvider.updateWidgets(context, manager, fuelIds)
        }

        val checklistIds = manager.getAppWidgetIds(ComponentName(context, VeeryaChecklistWidgetProvider::class.java))
        if (checklistIds.isNotEmpty()) {
            VeeryaChecklistWidgetProvider.updateWidgets(context, manager, checklistIds)
        }

        val hydrationIds = manager.getAppWidgetIds(ComponentName(context, VeeryaHydrationWidgetProvider::class.java))
        if (hydrationIds.isNotEmpty()) {
            VeeryaHydrationWidgetProvider.updateWidgets(context, manager, hydrationIds)
        }

        val priorityIds = manager.getAppWidgetIds(ComponentName(context, VeeryaPriorityWidgetProvider::class.java))
        if (priorityIds.isNotEmpty()) {
            VeeryaPriorityWidgetProvider.updateWidgets(context, manager, priorityIds)
        }
    }

    fun requestPinStepsWidget(context: Context): Boolean =
        requestPin(context, ComponentName(context, VeeryaStepsWidgetProvider::class.java))

    fun requestPinFuelWidget(context: Context): Boolean =
        requestPin(context, ComponentName(context, VeeryaFuelWidgetProvider::class.java))

    fun requestPinChecklistWidget(context: Context): Boolean =
        requestPin(context, ComponentName(context, VeeryaChecklistWidgetProvider::class.java))

    fun requestPinHydrationWidget(context: Context): Boolean =
        requestPin(context, ComponentName(context, VeeryaHydrationWidgetProvider::class.java))

    fun requestPinPriorityWidget(context: Context): Boolean =
        requestPin(context, ComponentName(context, VeeryaPriorityWidgetProvider::class.java))

    private fun requestPin(context: Context, provider: ComponentName): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        return try {
            manager.requestPinAppWidget(provider, null, null)
        } catch (_: Exception) {
            false
        }
    }
}
