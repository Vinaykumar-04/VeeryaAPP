package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.data.ModuleName
import com.example.data.VeeryaRepository
import com.example.notifications.VeeryaNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

class VeeryaStepsWidgetProvider : AppWidgetProvider() {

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
        if (intent.action == ACTION_ADD_500_STEPS) {
            val appCtx = context.applicationContext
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

    companion object {
        const val ACTION_ADD_500_STEPS = "com.example.widget.ACTION_ADD_500_STEPS"

        fun addStepsPendingIntent(context: Context): PendingIntent {
            val add500Intent = Intent(context, VeeryaStepsWidgetProvider::class.java).apply {
                action = ACTION_ADD_500_STEPS
            }
            return PendingIntent.getBroadcast(
                context,
                5010,
                add500Intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val snapshot = VeeryaWidgetStore.readSnapshot(context)
            val fmt = NumberFormat.getIntegerInstance(Locale.US)
            val pct = ((snapshot.steps.toFloat() / snapshot.stepTarget.coerceAtLeast(1).toFloat()) * 100f)
                .roundToInt()
                .coerceIn(0, 100)
            val remaining = (snapshot.stepTarget - snapshot.steps).coerceAtLeast(0)
            val statusText = if (remaining == 0) "Goal reached" else "${fmt.format(remaining)} left"

            val openStepsIntent = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Steps, 5001)
            val openNutritionIntent = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Nutrition, 5002)
            val openHomeIntent = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Home, 5004)
            val add500PendingIntent = addStepsPendingIntent(context)
            val addWaterPendingIntent = VeeryaHydrationWidgetProvider.addWaterPendingIntent(context)

            val surfaceRes = VeeryaWidgetStore.effectiveSurfaceDrawable(snapshot)
            val accentPillRes = VeeryaWidgetStore.accentPillDrawableFor(snapshot.accentKey)
            val accentColorInt = VeeryaWidgetStore.accentColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
            val accentOnColorInt = VeeryaWidgetStore.accentOnColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
            val bgAlpha = (snapshot.opacity.coerceIn(0.45f, 1.0f) * 255f).roundToInt().coerceIn(115, 255)
            val headerTitle = VeeryaWidgetStore.formatWidgetHeader(snapshot.customLabel, "STEPS")

            appWidgetIds.forEach { widgetId ->
                val bucket = VeeryaWidgetStore.resolveSizeBucket(
                    appWidgetManager.getAppWidgetOptions(widgetId),
                    defaultBucket = WidgetSizeBucket.MEDIUM
                )
                val views = when (bucket) {
                    WidgetSizeBucket.COMPACT -> VeeryaWidgetStore.buildCompactViews(
                        context = context,
                        snapshot = snapshot,
                        label = "STEPS",
                        heroValue = fmt.format(snapshot.steps),
                        actionLabel = "+500",
                        rootIntent = openStepsIntent,
                        actionIntent = add500PendingIntent
                    )
                    WidgetSizeBucket.LARGE -> VeeryaWidgetStore.buildPriorityLargeViews(
                        context = context,
                        snapshot = snapshot,
                        waterActionIntent = addWaterPendingIntent,
                        stepsActionIntent = add500PendingIntent,
                        mealActionIntent = openNutritionIntent,
                        openHomeIntent = openHomeIntent
                    )
                    WidgetSizeBucket.MEDIUM -> RemoteViews(context.packageName, R.layout.widget_veerya_steps).apply {
                        setImageViewResource(R.id.widget_steps_bg, surfaceRes)
                        setInt(R.id.widget_steps_bg, "setImageAlpha", bgAlpha)
                        setTextViewText(R.id.widget_steps_title, headerTitle)
                        setTextViewText(R.id.widget_steps_count, fmt.format(snapshot.steps))
                        setTextViewText(R.id.widget_steps_target, "/ ${fmt.format(snapshot.stepTarget)}")
                        setTextViewText(R.id.widget_steps_percent, "$pct%")
                        setTextColor(R.id.widget_steps_percent, accentColorInt)
                        setProgressBar(R.id.widget_steps_progress, 100, pct, false)
                        setViewVisibility(R.id.widget_steps_progress, if (snapshot.showProgressBar) View.VISIBLE else View.GONE)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            setColorStateList(R.id.widget_steps_progress, "setProgressTintList", ColorStateList.valueOf(accentColorInt))
                            setColorStateList(R.id.widget_steps_action, "setBackgroundTintList", ColorStateList.valueOf(accentColorInt))
                        }
                        setTextViewText(R.id.widget_steps_status, statusText)
                        setInt(R.id.widget_steps_action, "setBackgroundResource", accentPillRes)
                        setTextColor(R.id.widget_steps_action, accentOnColorInt)
                        setViewVisibility(R.id.widget_steps_add_500, if (snapshot.showQuickActions) View.VISIBLE else View.GONE)
                        setViewVisibility(R.id.widget_steps_action, if (snapshot.showQuickActions) View.VISIBLE else View.GONE)
                        setOnClickPendingIntent(R.id.widget_steps_root, openStepsIntent)
                        setOnClickPendingIntent(R.id.widget_steps_action, openStepsIntent)
                        setOnClickPendingIntent(R.id.widget_steps_add_500, add500PendingIntent)
                    }
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
