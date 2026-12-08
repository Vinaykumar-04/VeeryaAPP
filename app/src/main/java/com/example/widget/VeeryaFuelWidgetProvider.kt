package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.data.ModuleName
import com.example.notifications.VeeryaNotificationManager
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

class VeeryaFuelWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    companion object {
        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val snapshot = VeeryaWidgetStore.readSnapshot(context)
            val fmt = NumberFormat.getIntegerInstance(Locale.US)

            val openNutritionIntent = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Nutrition, 5002)
            val openStepsIntent = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Steps, 5003)
            val openHomeIntent = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Home, 5004)
            val addWaterPendingIntent = VeeryaHydrationWidgetProvider.addWaterPendingIntent(context)
            val add500PendingIntent = VeeryaStepsWidgetProvider.addStepsPendingIntent(context)

            val surfaceRes = VeeryaWidgetStore.effectiveSurfaceDrawable(snapshot)
            val accentPillRes = VeeryaWidgetStore.accentPillDrawableFor(snapshot.accentKey)
            val accentColorInt = VeeryaWidgetStore.accentColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
            val accentOnColorInt = VeeryaWidgetStore.accentOnColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
            val bgAlpha = (snapshot.opacity.coerceIn(0.45f, 1.0f) * 255f).roundToInt().coerceIn(115, 255)
            val headerTitle = VeeryaWidgetStore.formatWidgetHeader(snapshot.customLabel, "FUEL & STEPS")

            appWidgetIds.forEach { widgetId ->
                val bucket = VeeryaWidgetStore.resolveSizeBucket(
                    appWidgetManager.getAppWidgetOptions(widgetId),
                    defaultBucket = WidgetSizeBucket.MEDIUM
                )
                val views = when (bucket) {
                    WidgetSizeBucket.COMPACT -> VeeryaWidgetStore.buildCompactViews(
                        context = context,
                        snapshot = snapshot,
                        label = "FUEL",
                        heroValue = "${fmt.format(snapshot.calories)} kcal",
                        actionLabel = "+ Meal",
                        rootIntent = openNutritionIntent,
                        actionIntent = openNutritionIntent
                    )
                    WidgetSizeBucket.LARGE -> VeeryaWidgetStore.buildPriorityLargeViews(
                        context = context,
                        snapshot = snapshot,
                        waterActionIntent = addWaterPendingIntent,
                        stepsActionIntent = add500PendingIntent,
                        mealActionIntent = openNutritionIntent,
                        openHomeIntent = openHomeIntent
                    )
                    WidgetSizeBucket.MEDIUM -> RemoteViews(context.packageName, R.layout.widget_veerya_fuel).apply {
                        setImageViewResource(R.id.widget_fuel_bg, surfaceRes)
                        setInt(R.id.widget_fuel_bg, "setImageAlpha", bgAlpha)
                        setTextViewText(R.id.widget_fuel_title, headerTitle)
                        setTextViewText(R.id.widget_fuel_date, snapshot.dateKey)
                        setTextViewText(R.id.widget_fuel_calories, fmt.format(snapshot.calories))
                        setTextViewText(R.id.widget_fuel_cal_target, "/ ${fmt.format(snapshot.calorieTarget)} kcal")
                        setTextViewText(R.id.widget_fuel_steps, fmt.format(snapshot.steps))
                        setTextViewText(R.id.widget_fuel_steps_target, "/ ${fmt.format(snapshot.stepTarget)} steps")
                        setTextViewText(
                            R.id.widget_fuel_macros,
                            "P ${snapshot.protein}g · C ${snapshot.carbs}g · F ${snapshot.fats}g"
                        )
                        setViewVisibility(R.id.widget_fuel_macros, if (snapshot.showMacros) View.VISIBLE else View.GONE)
                        setViewVisibility(R.id.widget_fuel_actions_row, if (snapshot.showQuickActions) View.VISIBLE else View.GONE)
                        setInt(R.id.widget_fuel_log_meal_btn, "setBackgroundResource", accentPillRes)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            setColorStateList(R.id.widget_fuel_log_meal_btn, "setBackgroundTintList", ColorStateList.valueOf(accentColorInt))
                        }
                        setTextColor(R.id.widget_fuel_log_meal_btn, accentOnColorInt)
                        setOnClickPendingIntent(R.id.widget_fuel_root, openHomeIntent)
                        setOnClickPendingIntent(R.id.widget_fuel_log_meal_btn, openNutritionIntent)
                        setOnClickPendingIntent(R.id.widget_fuel_open_steps_btn, openStepsIntent)
                    }
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
