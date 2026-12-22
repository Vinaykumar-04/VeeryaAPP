package com.example.domain

import com.example.data.DateUtils
import com.example.data.FoodLog
import com.example.data.NutritionGoal
import com.example.data.WellnessLog
import com.example.data.WorkoutLog
import java.util.Calendar
import kotlin.math.max

/**
 * Bridges live WellnessLog (including Health Connect sleep & HRV), WorkoutLog load ratio,
 * and NutritionGoal fuel ratios into RecoveryCalculator.DailyReadinessInput.
 */
object UnifiedReadinessHelper {

    fun buildInput(
        todayWellness: WellnessLog?,
        latestWellness: WellnessLog?,
        workouts: List<WorkoutLog>,
        todayFoodLogs: List<FoodLog>,
        nutritionGoal: NutritionGoal?,
        sleepTargetHours: Double,
        referenceDateKey: String = DateUtils.localDateKey()
    ): DailyReadinessInput {
        val wellness = todayWellness ?: latestWellness
        val isHealthConnectSleep = wellness?.sleepSource?.contains("health", ignoreCase = true) == true
        val rawSleep = wellness?.sleepHours?.takeIf { it > 0.0 }
        val healthConnectSleep = if (isHealthConnectSleep) rawSleep else null
        val fallbackSleep = if (!isHealthConnectSleep) rawSleep else null

        // Convert HRV RMSSD (ms) into a conservative 0..100 readiness signal when synced
        val hrvReadinessOverride = wellness?.hrvRmssdMs
            ?.takeIf { it in 10.0..200.0 }
            ?.let { rmssd ->
                (((rmssd - 20.0) / 70.0) * 100.0).coerceIn(25.0, 100.0)
            }

        val checkInScore = wellness?.let { w ->
            val parts = mutableListOf<Double>()
            w.morningEnergy?.let { e -> parts += ((e - 1) / 2.0) * 100.0 }
            w.muscleSoreness?.let { s -> parts += ((3 - s) / 2.0) * 100.0 }
            w.stressLevel?.let { st -> parts += ((3 - st) / 2.0) * 100.0 }
            if (parts.isNotEmpty()) parts.average() else null
        }

        // Compute 7-day acute load vs 28-day weekly-averaged chronic load from logged sets/reps
        val refCal = DateUtils.parseDateKey(referenceDateKey) ?: DateUtils.todayCalendar()
        var acute7 = 0.0
        var chronic28 = 0.0
        workouts.forEach { log ->
            val daysAgo = DateUtils.daysAgo(log.date, refCal) ?: return@forEach
            if (daysAgo !in 0..27) return@forEach
            val sessionLoad = max(1.0, (log.sets.coerceAtLeast(1) * log.reps.coerceAtLeast(1)).toDouble()) +
                (log.durationMinutes * 0.5)
            chronic28 += sessionLoad
            if (daysAgo in 0..6) {
                acute7 += sessionLoad
            }
        }
        val chronicWeeklyAvg = if (chronic28 > 0.0) chronic28 / 4.0 else null
        val acuteForCalc = if (chronicWeeklyAvg != null && acute7 > 0.0) acute7 else null

        val proteinTarget = (nutritionGoal?.targetProtein ?: 0).takeIf { it > 0 }
        val calorieTarget = (nutritionGoal?.targetCalories ?: 0).takeIf { it > 0 }
        val proteinRatio = proteinTarget?.let { target ->
            val eaten = todayFoodLogs.sumOf { it.protein }
            if (eaten > 0) eaten.toDouble() / target.toDouble() else null
        }
        val calorieRatio = calorieTarget?.let { target ->
            val eaten = todayFoodLogs.sumOf { it.calories }
            if (eaten > 0) eaten.toDouble() / target.toDouble() else null
        }

        return DailyReadinessInput(
            sleepHours = fallbackSleep,
            sleepTargetHours = sleepTargetHours.coerceIn(5.0, 10.0),
            acuteLoad7d = acuteForCalc,
            chronicLoad28d = chronicWeeklyAvg,
            proteinRatio = proteinRatio,
            calorieRatio = calorieRatio,
            morningCheckInScore = checkInScore,
            healthConnectSleepOverride = healthConnectSleep,
            healthConnectHrvReadinessOverride = hrvReadinessOverride
        )
    }

    fun isHealthConnectBacked(wellness: WellnessLog?): Boolean {
        if (wellness == null) return false
        return wellness.sleepSource.contains("health", ignoreCase = true) ||
            wellness.vitalsSource.contains("health", ignoreCase = true) ||
            wellness.hrvRmssdMs != null
    }
}
