package com.example.train

import com.example.data.AnatomicalMuscle
import com.example.data.WorkoutLog
import com.example.ui.train.ShareCardVisualOption
import com.example.ui.train.ShareDailyRingsSnapshot
import com.example.ui.train.TrainShareCardData
import com.example.viewmodel.SessionCompleteReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainShareCardDataTest {

    @Test
    fun dailyRingsSnapshotComputesClampedAveragePercent() {
        val rings = ShareDailyRingsSnapshot(
            charyaProgress = 1.0f,
            trainProgress = 1.0f,
            fuelProgress = 0.5f,
            stepsProgress = 0.5f
        )
        assertEquals(75, rings.averagePercent)

        val overClamped = ShareDailyRingsSnapshot(
            charyaProgress = 1.5f,
            trainProgress = 2.0f,
            fuelProgress = 1.2f,
            stepsProgress = 1.1f
        )
        assertEquals(100, overClamped.averagePercent)
    }

    @Test
    fun shareCardDataPreservesAiCalorieAndDailyRingTelemetry() {
        val report = SessionCompleteReport(
            sessionId = "s_1",
            title = "Upper Hypertrophy",
            splitType = "Upper / Lower",
            durationMinutes = 52,
            totalWorkingSets = 16,
            totalWarmUpSets = 2,
            totalVolumeKg = 4800.0,
            prCount = 1,
            prExerciseNames = listOf("Barbell Bench Press"),
            estimatedCaloriesBurned = 340,
            workedMuscles = listOf(AnatomicalMuscle.MID_CHEST, AnatomicalMuscle.LATS),
            isAiCalorieEstimate = true,
            aiCalorieBreakdown = "Compound upper-body work at 75kg."
        )
        val rings = ShareDailyRingsSnapshot(charyaProgress = 0.8f, trainProgress = 1f, fuelProgress = 0.7f, stepsProgress = 0.9f)
        val card = TrainShareCardData.fromSessionReport(
            report = report,
            weightUnit = "kg",
            streakDays = 42,
            todaySteps = 8900,
            stepGoal = 10000,
            proteinGrams = 165,
            foodCaloriesToday = 2350,
            dailyRings = rings
        )

        assertEquals(340, card.caloriesBurned)
        assertEquals(52, card.durationMinutes)
        assertEquals(42, card.streakDays)
        assertEquals(8900, card.todaySteps)
        assertEquals(165, card.proteinGrams)
        assertEquals(2350, card.foodCaloriesToday)
        assertTrue(card.isAiCalorieEstimate)
        assertFalse(card.isManualCalorieOverride)
        assertEquals(85, card.dailyRings?.averagePercent)
    }

    @Test
    fun workoutDayFallbackSupportsOverrideCaloriesAndDefaultHeatmapVisual() {
        val logs = listOf(
            WorkoutLog(
                id = "w1",
                date = "2026-12-14",
                exercise = "Barbell Bench Press",
                sets = 4,
                reps = 8,
                weight = 80.0,
                durationMinutes = 25,
                caloriesBurned = 180
            )
        )
        val card = TrainShareCardData.fromWorkoutDay(
            dateKey = "2026-12-14",
            logs = logs,
            weightUnit = "kg",
            streakDays = 7,
            overrideCaloriesBurned = 245,
            todaySteps = 6400,
            isAiCalorieEstimate = true
        )

        assertEquals(245, card.caloriesBurned)
        assertEquals(25, card.durationMinutes)
        assertEquals(6400, card.todaySteps)
        assertTrue(card.isAiCalorieEstimate)
        assertEquals(ShareCardVisualOption.HEATMAP, ShareCardVisualOption.entries.first())
    }
}
