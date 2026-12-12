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

            VeeryaNotificationManager.ACTION_CHARYA_REMINDER -> {
                val habitId = intent.getStringExtra(VeeryaNotificationManager.EXTRA_HABIT_ID).orEmpty()
                val title = intent.getStringExtra(VeeryaNotificationManager.EXTRA_HABIT_TITLE) ?: "Charya Focus"
                val focusMinutes = intent.getIntExtra(VeeryaNotificationManager.EXTRA_HABIT_FOCUS_MINUTES, 30)
                val activeDay = intent.getIntExtra(VeeryaNotificationManager.EXTRA_HABIT_ACTIVE_DAY, 1)
                if (habitId.isNotBlank()) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val activeUid = VeeryaWidgetStore.readActiveUserId(appCtx)
                            val doneToday = VeeryaRepository(appCtx, activeUid).isHabitCompletedToday(habitId)
                            if (!doneToday) {
                                VeeryaNotificationManager.showCharyaReminder(
                                    context = appCtx,
                                    habitId = habitId,
                                    title = title,
                                    focusMinutes = focusMinutes,
                                    activeDay = activeDay
                                )
                            }
                        } catch (_: Exception) {
                            // Keep receiver resilient in background
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            VeeryaNotificationManager.ACTION_SUPPLEMENT_REMINDER -> {
                val supplementId = intent.getStringExtra(VeeryaNotificationManager.EXTRA_SUPPLEMENT_ID).orEmpty()
                val name = intent.getStringExtra(VeeryaNotificationManager.EXTRA_SUPPLEMENT_NAME) ?: "Supplement"
                val dosage = intent.getStringExtra(VeeryaNotificationManager.EXTRA_SUPPLEMENT_DOSAGE) ?: "1 serving"
                if (supplementId.isNotBlank()) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val activeUid = VeeryaWidgetStore.readActiveUserId(appCtx)
                            val takenToday = VeeryaRepository(appCtx, activeUid).isSupplementTakenToday(supplementId)
                            if (!takenToday) {
                                VeeryaNotificationManager.showSupplementReminder(
                                    context = appCtx,
                                    supplementId = supplementId,
                                    name = name,
                                    dosageLabel = dosage
                                )
                            }
                        } catch (_: Exception) {
                            // Keep receiver resilient in background
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            VeeryaNotificationManager.ACTION_QUICK_TAKE_SUPPLEMENT -> {
                val supplementId = intent.getStringExtra(VeeryaNotificationManager.EXTRA_SUPPLEMENT_ID).orEmpty()
                val notifId = intent.getIntExtra(VeeryaNotificationManager.EXTRA_NOTIFICATION_ID, 2600)
                if (supplementId.isNotBlank()) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val activeUid = VeeryaWidgetStore.readActiveUserId(appCtx)
                            val waterDelta = VeeryaRepository(appCtx, activeUid)
                                .markSupplementTakenInBackground(supplementId)
                            if (waterDelta > 0.0) {
                                VeeryaWidgetStore.incrementWaterFromWidget(appCtx, deltaLiters = waterDelta)
                            }
                            NotificationManagerCompat.from(appCtx).cancel(notifId)
                        } catch (_: Exception) {
                            // Keep receiver resilient in background
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }
}
