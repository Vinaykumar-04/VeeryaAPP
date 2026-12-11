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
import java.util.Locale
import kotlin.math.roundToInt

class VeeryaHydrationWidgetProvider : AppWidgetProvider() {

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
        if (intent.action == ACTION_ADD_250ML_WATER) {
            val appCtx = context.applicationContext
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
    }

    companion object {
        const val ACTION_ADD_250ML_WATER = "com.example.widget.ACTION_ADD_250ML_WATER"

        fun addWaterPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, VeeryaHydrationWidgetProvider::class.java).apply {
                action = ACTION_ADD_250ML_WATER
            }
            return PendingIntent.getBroadcast(
                context,
                5040,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val snapshot = VeeryaWidgetStore.readSnapshot(context)
            val pct = ((snapshot.waterLiters / snapshot.waterTargetLiters.coerceAtLeast(0.5)) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
            val remaining = (snapshot.waterTargetLiters - snapshot.waterLiters).coerceAtLeast(0.0)
            val valueTxt = String.format(Locale.US, "%.2f L", snapshot.waterLiters)
            val targetTxt = String.format(Locale.US, "/ %.1f L daily goal", snapshot.waterTargetLiters)
            val statusTxt = if (remaining <= 0.01) "Hydrated" else String.format(Locale.US, "%.2f L left", remaining)

            val openWellnessIntent = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Wellness, 5041)
            val openNutritionIntent = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Nutrition, 5042)
            val openHomeIntent = VeeryaNotificationManager.buildModulePendingIntent(context, ModuleName.Home, 5043)
            val waterAction = addWaterPendingIntent(context)
            val stepsAction = VeeryaStepsWidgetProvider.addStepsPendingIntent(context)

            val surfaceRes = VeeryaWidgetStore.effectiveSurfaceDrawable(snapshot)
            val accentPillRes = VeeryaWidgetStore.accentPillDrawableFor(snapshot.accentKey)
            val accentColorInt = VeeryaWidgetStore.accentColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
            val accentOnColorInt = VeeryaWidgetStore.accentOnColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
            val bgAlpha = (snapshot.opacity.coerceIn(0.45f, 1.0f) * 255f).roundToInt().coerceIn(115, 255)
            val headerTitle = VeeryaWidgetStore.formatWidgetHeader(snapshot.customLabel, "HYDRATION")

            appWidgetIds.forEach { widgetId ->
                val bucket = VeeryaWidgetStore.resolveSizeBucket(
                    appWidgetManager.getAppWidgetOptions(widgetId),
                    defaultBucket = WidgetSizeBucket.MEDIUM
                )
                val views = when (bucket) {
                    WidgetSizeBucket.COMPACT -> VeeryaWidgetStore.buildCompactViews(
                        context = context,
                        snapshot = snapshot,
                        label = "WATER",
                        heroValue = valueTxt,
                        actionLabel = "+250ml",
                        rootIntent = openWellnessIntent,
                        actionIntent = waterAction
                    )
                    WidgetSizeBucket.LARGE -> VeeryaWidgetStore.buildPriorityLargeViews(
                        context = context,
                        snapshot = snapshot,
                        waterActionIntent = waterAction,
                        stepsActionIntent = stepsAction,
                        mealActionIntent = openNutritionIntent,
                        openHomeIntent = openHomeIntent
                    )
                    WidgetSizeBucket.MEDIUM -> RemoteViews(context.packageName, R.layout.widget_veerya_hydration).apply {
                        setImageViewResource(R.id.widget_hydration_bg, surfaceRes)
                        setInt(R.id.widget_hydration_bg, "setImageAlpha", bgAlpha)
                        setTextViewText(R.id.widget_hydration_title, headerTitle)
                        setTextViewText(R.id.widget_hydration_value, valueTxt)
                        setTextViewText(R.id.widget_hydration_target, targetTxt)
                        setTextViewText(R.id.widget_hydration_percent, "$pct%")
                        setTextColor(R.id.widget_hydration_percent, accentColorInt)
                        setProgressBar(R.id.widget_hydration_progress, 100, pct, false)
                        setViewVisibility(R.id.widget_hydration_progress, if (snapshot.showProgressBar) View.VISIBLE else View.GONE)
                        setTextViewText(R.id.widget_hydration_status, statusTxt)
                        setInt(R.id.widget_hydration_add_btn, "setBackgroundResource", accentPillRes)
                        setTextColor(R.id.widget_hydration_add_btn, accentOnColorInt)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            setColorStateList(R.id.widget_hydration_progress, "setProgressTintList", ColorStateList.valueOf(accentColorInt))
                            setColorStateList(R.id.widget_hydration_add_btn, "setBackgroundTintList", ColorStateList.valueOf(accentColorInt))
                        }
                        setViewVisibility(R.id.widget_hydration_add_btn, if (snapshot.showQuickActions) View.VISIBLE else View.GONE)
                        setOnClickPendingIntent(R.id.widget_hydration_root, openWellnessIntent)
                        setOnClickPendingIntent(R.id.widget_hydration_add_btn, waterAction)
                    }
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
