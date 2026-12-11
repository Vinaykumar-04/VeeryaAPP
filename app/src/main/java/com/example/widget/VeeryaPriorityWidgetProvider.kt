package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.data.AppCustomization
import com.example.data.ModuleName
import com.example.data.VeeryaRepository
import com.example.notifications.VeeryaNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class VeeryaPriorityWidgetProvider : AppWidgetProvider() {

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

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appCtx = context.applicationContext
        when (intent.action) {
            VeeryaHydrationWidgetProvider.ACTION_ADD_250ML_WATER -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        VeeryaWidgetStore.incrementWaterFromWidget(appCtx, deltaLiters = 0.25)
                        val uid = VeeryaWidgetStore.readActiveUserId(appCtx)
                        VeeryaRepository(appCtx, uid).applyBackgroundQuickLog(waterDeltaLiters = 0.25)
                    } catch (_: Exception) {
                        // Prevent background receiver coroutine crashes
                    } finally {
                        pending.finish()
                    }
                }
            }
            VeeryaStepsWidgetProvider.ACTION_ADD_500_STEPS -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        VeeryaWidgetStore.incrementStepsFromWidget(appCtx, delta = 500)
                        val uid = VeeryaWidgetStore.readActiveUserId(appCtx)
                        VeeryaRepository(appCtx, uid).applyBackgroundQuickLog(stepsDelta = 500)
                    } catch (_: Exception) {
                        // Prevent background receiver coroutine crashes
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val snapshot = VeeryaWidgetStore.readSnapshot(context)
            val fmt = NumberFormat.getIntegerInstance(Locale.US)
            val waterAction = VeeryaHydrationWidgetProvider.addWaterPendingIntent(context)
            val stepsAction = VeeryaStepsWidgetProvider.addStepsPendingIntent(context)
            val openNutrition = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Nutrition, 5051)
            val openWellness = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Wellness, 5052)
            val openSteps = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Steps, 5053)
            val openHome = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Home, 5054)

            appWidgetIds.forEach { widgetId ->
                val bucket = VeeryaWidgetStore.resolveSizeBucket(
                    appWidgetManager.getAppWidgetOptions(widgetId),
                    defaultBucket = WidgetSizeBucket.LARGE
                )
                val views = when (bucket) {
                    WidgetSizeBucket.COMPACT -> when (snapshot.topPriority) {
                        AppCustomization.WIDGET_PRIORITY_STEPS -> VeeryaWidgetStore.buildCompactViews(
                            context, snapshot, "STEPS", fmt.format(snapshot.steps), "+500", openSteps, stepsAction
                        )
                        AppCustomization.WIDGET_PRIORITY_FUEL -> VeeryaWidgetStore.buildCompactViews(
                            context, snapshot, "FUEL", "${fmt.format(snapshot.calories)} kcal", "+ Meal", openNutrition, openNutrition
                        )
                        else -> VeeryaWidgetStore.buildCompactViews(
                            context, snapshot, "WATER", String.format(Locale.US, "%.2f L", snapshot.waterLiters), "+250ml", openWellness, waterAction
                        )
                    }
                    WidgetSizeBucket.MEDIUM, WidgetSizeBucket.LARGE -> VeeryaWidgetStore.buildPriorityLargeViews(
                        context = context,
                        snapshot = snapshot,
                        waterActionIntent = waterAction,
                        stepsActionIntent = stepsAction,
                        mealActionIntent = openNutrition,
                        openHomeIntent = openHome
                    )
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
