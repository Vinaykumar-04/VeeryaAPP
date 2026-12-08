package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.widget.VeeryaWidgetStore
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class RhythmCategory {
    HYDRATION,
    STEPS,
    MEAL
}

/**
 * Context-aware WorkManager periodic check-in worker (Every 3h or Every 4h).
 * - Strictly respects customizable Quiet Hours (default active window 08:00–21:00).
 * - Gently rotates across Hydration, Steps, and Meal logging.
 * - Smart Suppression: silently skips any category logged within the last 2 hours.
 */
class RhythmCheckInWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val config = VeeryaNotificationManager.readPersistedRhythmConfig(ctx)
        if (config.intervalHours <= 0) return Result.success()
        if (!VeeryaNotificationManager.hasNotificationPermission(ctx)) return Result.success()

        // Strictly enforce Quiet Hours (only post within active window startHour..endHour)
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (currentHour < config.activeStartHour || currentHour >= config.activeEndHour) {
            return Result.success()
        }

        val snapshot = VeeryaWidgetStore.readSnapshot(ctx)
        val rotation = listOf(RhythmCategory.HYDRATION, RhythmCategory.STEPS, RhythmCategory.MEAL)
        val startIndex = VeeryaNotificationManager.readRhythmRotationIndex(ctx) % rotation.size

        // Pick the next rotated category NOT logged within the last 2 hours
        var chosenCategory: RhythmCategory? = null
        var nextIndex = (startIndex + 1) % rotation.size
        for (offset in rotation.indices) {
            val idx = (startIndex + offset) % rotation.size
            val candidate = rotation[idx]
            val recentlyLogged = VeeryaWidgetStore.wasCategoryLoggedWithin(
                context = ctx,
                category = candidate.name,
                windowMs = TWO_HOURS_MS
            )
            if (!recentlyLogged) {
                chosenCategory = candidate
                nextIndex = (idx + 1) % rotation.size
                break
            }
        }

        // All 3 categories logged within the last 2h -> suppress silently
        if (chosenCategory == null) return Result.success()

        VeeryaNotificationManager.saveRhythmRotationIndex(ctx, nextIndex)
        VeeryaNotificationManager.showSmartRhythmCheckIn(
            context = ctx,
            category = chosenCategory,
            snapshot = snapshot
        )
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "veerya_rhythm_checkin_periodic"
        private const val TWO_HOURS_MS = 2L * 60L * 60L * 1000L

        fun schedule(context: Context, intervalHours: Int) {
            val wm = WorkManager.getInstance(context.applicationContext)
            val safeHours = when (intervalHours) {
                3, 4 -> intervalHours
                else -> 0
            }
            if (safeHours <= 0) {
                wm.cancelUniqueWork(UNIQUE_WORK_NAME)
                return
            }
            val request = PeriodicWorkRequestBuilder<RhythmCheckInWorker>(
                safeHours.toLong(),
                TimeUnit.HOURS,
                30L,
                TimeUnit.MINUTES
            ).build()
            wm.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
