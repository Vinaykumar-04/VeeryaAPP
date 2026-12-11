package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.VeeryaRepository
import com.example.widget.VeeryaWidgetStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class VeeryaAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        val snapshot = VeeryaWidgetStore.readSnapshot(appCtx)

        when (intent.action) {
            VeeryaNotificationManager.ACTION_QUICK_LOG_WATER_250ML -> {
                val pendingResult = goAsync()
                val notifId = intent.getIntExtra(
                    VeeryaNotificationManager.EXTRA_NOTIFICATION_ID,
                    VeeryaNotificationManager.NOTIFICATION_ID_PLANNER
                )
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        VeeryaWidgetStore.incrementWaterFromWidget(appCtx, deltaLiters = 0.25)
                        val activeUid = VeeryaWidgetStore.readActiveUserId(appCtx)
                        VeeryaRepository(appCtx, activeUid).applyBackgroundQuickLog(waterDeltaLiters = 0.25)
                        NotificationManagerCompat.from(appCtx).cancel(notifId)
                    } catch (_: Exception) {
                        // Prevent background receiver coroutine crashes
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            VeeryaNotificationManager.ACTION_QUICK_LOG_STEPS_500 -> {
                val pendingResult = goAsync()
                val notifId = intent.getIntExtra(
                    VeeryaNotificationManager.EXTRA_NOTIFICATION_ID,
                    VeeryaNotificationManager.NOTIFICATION_ID_PLANNER
                )
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        VeeryaWidgetStore.incrementStepsFromWidget(appCtx, delta = 500)
                        val activeUid = VeeryaWidgetStore.readActiveUserId(appCtx)
                        VeeryaRepository(appCtx, activeUid).applyBackgroundQuickLog(stepsDelta = 500)
                        NotificationManagerCompat.from(appCtx).cancel(notifId)
                    } catch (_: Exception) {
                        // Prevent background receiver coroutine crashes
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            VeeryaNotificationManager.ACTION_THREE_HOUR_PLANNER -> {
                val hour = intent.getIntExtra(
                    VeeryaNotificationManager.EXTRA_CHECKPOINT_HOUR,
                    Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                )
                VeeryaNotificationManager.showThreeHourPlannerCheckIn(
                    context = appCtx,
                    checkpointHour = hour,
                    currentSteps = snapshot.steps,
                    stepTarget = snapshot.stepTarget,
                    caloriesLogged = snapshot.calories,
                    calorieTarget = snapshot.calorieTarget
                )
            }

            VeeryaNotificationManager.ACTION_FOOD_REMINDER -> {
                VeeryaNotificationManager.showFoodReminder(
                    context = appCtx,
                    caloriesLogged = snapshot.calories,
                    calorieTarget = snapshot.calorieTarget
                )
            }

            VeeryaNotificationManager.ACTION_STEP_REMINDER -> {
                VeeryaNotificationManager.showStepReminder(
                    context = appCtx,
                    currentSteps = snapshot.steps,
                    stepTarget = snapshot.stepTarget
                )
            }

            VeeryaNotificationManager.ACTION_TWO_HOUR_TODO_REMINDER -> {
                val (enabled, pendingTitles) = VeeryaNotificationManager.readPendingTodoSnapshot(appCtx)
                if (enabled && pendingTitles.isNotEmpty()) {
                    VeeryaNotificationManager.showTwoHourTodoReminder(
                        context = appCtx,
                        pendingTitles = pendingTitles
                    )
                } else {
                    VeeryaNotificationManager.cancelTwoHourTodoReminders(appCtx)
                }
            }
        }
    }
}
