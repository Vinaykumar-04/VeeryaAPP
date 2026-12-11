package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.data.ModuleName
import com.example.data.WarriorRewardRank
import com.example.notifications.VeeryaNotificationManager
import kotlin.math.roundToInt

class VeeryaChecklistWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_COMPLETE_CHECKLIST_TASK) {
            val taskId = intent.getStringExtra(EXTRA_TASK_ID).orEmpty().trim()
            if (taskId.isNotBlank() && taskId.length <= 128) {
                runCatching {
                    VeeryaWidgetStore.completeChecklistTaskFromWidget(context.applicationContext, taskId)
                }
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE_CHECKLIST_TASK = "com.example.widget.ACTION_COMPLETE_CHECKLIST_TASK"
        private const val EXTRA_TASK_ID = "extra_task_id"

        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val snapshot = VeeryaWidgetStore.readSnapshot(context)
            val openHomeIntent = VeeryaNotificationManager.buildModulePendingIntent(
                context = context,
                module = ModuleName.Home,
                requestCode = 5020
            )

            val surfaceRes = VeeryaWidgetStore.effectiveSurfaceDrawable(snapshot)
            val accentPillRes = VeeryaWidgetStore.accentPillDrawableFor(snapshot.accentKey)
            val accentColorInt = VeeryaWidgetStore.accentColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
            val accentOnColorInt = VeeryaWidgetStore.accentOnColorIntFor(snapshot.accentKey, snapshot.customAccentHex)
            val bgAlpha = (snapshot.opacity.coerceIn(0.45f, 1.0f) * 255f).roundToInt().coerceIn(115, 255)
            val headerTitle = VeeryaWidgetStore.formatWidgetHeader(snapshot.customLabel, "CHECKLIST")
            val rank = WarriorRewardRank.rankForXp(snapshot.todoXp)
            val pending = snapshot.pendingTodos

            val rowIds = listOf(
                R.id.widget_checklist_task_1,
                R.id.widget_checklist_task_2,
                R.id.widget_checklist_task_3
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_veerya_checklist)
                views.setImageViewResource(R.id.widget_checklist_bg, surfaceRes)
                views.setInt(R.id.widget_checklist_bg, "setImageAlpha", bgAlpha)
                views.setTextViewText(R.id.widget_checklist_title, headerTitle)

                views.setTextViewText(R.id.widget_checklist_rank, "$rank · ${snapshot.todoXp} XP")
                views.setTextColor(R.id.widget_checklist_rank, accentColorInt)
                views.setViewVisibility(
                    R.id.widget_checklist_rank,
                    if (snapshot.showRankBadge && !snapshot.zenMode) View.VISIBLE else View.GONE
                )

                if (pending.isEmpty()) {
                    views.setViewVisibility(R.id.widget_checklist_empty, View.VISIBLE)
                    rowIds.forEach { views.setViewVisibility(it, View.GONE) }
                } else {
                    views.setViewVisibility(R.id.widget_checklist_empty, View.GONE)
                    rowIds.forEachIndexed { idx, viewId ->
                        val item = pending.getOrNull(idx)
                        if (item != null) {
                            views.setViewVisibility(viewId, View.VISIBLE)
                            views.setTextViewText(viewId, "○  ${item.title}")
                            val completeIntent = Intent(context, VeeryaChecklistWidgetProvider::class.java).apply {
                                action = ACTION_COMPLETE_CHECKLIST_TASK
                                putExtra(EXTRA_TASK_ID, item.id)
                            }
                            val pi = PendingIntent.getBroadcast(
                                context,
                                5100 + idx,
                                completeIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            views.setOnClickPendingIntent(viewId, pi)
                        } else {
                            views.setViewVisibility(viewId, View.GONE)
                        }
                    }
                }

                val footerText = when {
                    pending.isEmpty() -> "Cleared · +25 XP per task"
                    pending.size > 3 -> "+${pending.size - 3} more · ${if (snapshot.todoRemindersEnabled) "2h alerts" else "Tap to done"}"
                    snapshot.todoRemindersEnabled -> "Tap to done · 2h alerts"
                    else -> "Tap any task to earn +25 XP"
                }
                views.setTextViewText(R.id.widget_checklist_footer, footerText)

                views.setInt(R.id.widget_checklist_open_btn, "setBackgroundResource", accentPillRes)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setColorStateList(
                        R.id.widget_checklist_open_btn,
                        "setBackgroundTintList",
                        ColorStateList.valueOf(accentColorInt)
                    )
                }
                views.setTextColor(R.id.widget_checklist_open_btn, accentOnColorInt)
                views.setViewVisibility(
                    R.id.widget_checklist_open_btn,
                    if (snapshot.showQuickActions) View.VISIBLE else View.GONE
                )

                views.setOnClickPendingIntent(R.id.widget_checklist_root, openHomeIntent)
                views.setOnClickPendingIntent(R.id.widget_checklist_open_btn, openHomeIntent)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
