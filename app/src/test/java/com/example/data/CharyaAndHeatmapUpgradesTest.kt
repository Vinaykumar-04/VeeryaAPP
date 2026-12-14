package com.example.data

import com.example.domain.ProgressionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CharyaAndHeatmapUpgradesTest {

    @Test
    fun `charya strict daily timeline blocks completing day 2 on same calendar day as day 1`() {
        val today = "2026-12-14"
        val tomorrow = "2026-12-15"

        val freshHabit = Habit(
            id = "h1",
            title = "Morning Meditation",
            targetDays = 21,
            currentUnlockedDay = 1
        )
        assertEquals(1, freshHabit.effectiveUnlockedDay(today))
        assertTrue(freshHabit.canCompleteDay(1, today))
        assertFalse(freshHabit.canCompleteDay(2, today))
        assertFalse(freshHabit.isDayLockedUntilTomorrow(2, today))

        // After completing Day 1 today
        val afterDay1 = freshHabit.copy(
            completions = listOf(today),
            currentUnlockedDay = 1,
            dayPlans = listOf(
                CharyaDayPlan(
                    dayNumber = 1,
                    isCompleted = true,
                    completedDateKey = today
                )
            )
        )
        assertTrue(afterDay1.hasCompletedAnyDayToday(today))
        assertEquals(1, afterDay1.effectiveUnlockedDay(today))
        assertFalse("Day 2 must NOT be completable on the same day as Day 1", afterDay1.canCompleteDay(2, today))
        assertTrue("Day 2 must be flagged locked until tomorrow on the same day", afterDay1.isDayLockedUntilTomorrow(2, today))

        // Next calendar day unlocks Day 2 automatically
        assertFalse(afterDay1.hasCompletedAnyDayToday(tomorrow))
        assertEquals(2, afterDay1.effectiveUnlockedDay(tomorrow))
        assertTrue("Day 2 must unlock and be completable tomorrow", afterDay1.canCompleteDay(2, tomorrow))
        assertFalse("Day 2 must not be locked tomorrow", afterDay1.isDayLockedUntilTomorrow(2, tomorrow))
        assertFalse("Day 3 must still be blocked tomorrow before Day 2 completes", afterDay1.canCompleteDay(3, tomorrow))
    }

    @Test
    fun `muscle readiness heatmap separates today primary red, secondary gradient, and fresh tomorrow green`() {
        val todayKey = DateUtils.localDateKey()
        val workouts = listOf(
            WorkoutLog(
                id = "w1",
                date = todayKey,
                exercise = "Flat Barbell Bench Press",
                sets = 4,
                reps = 8,
                weight = 80.0
            )
        )

        val snapshots = ProgressionEngine.computeMuscleReadinessSnapshots(
            workouts = workouts,
            activityLevelKey = "moderately_active"
        )

        val midChest = snapshots.getValue(AnatomicalMuscle.MID_CHEST)
        val triceps = snapshots.getValue(AnatomicalMuscle.TRICEPS)
        val quads = snapshots.getValue(AnatomicalMuscle.QUADS)

        // Primary muscle worked today -> Red zone
        assertTrue("Primary muscle worked today should be marked trainedToday", midChest.trainedToday)
        assertTrue("Primary muscle worked today should be marked primaryToday", midChest.primaryToday)
        assertTrue("Primary muscle heatIntensity should be in red range (>= 0.85f), was ${midChest.heatIntensity}", midChest.heatIntensity >= 0.85f)

        // Secondary synergist worked today -> Red-Green intermediate gradient
        assertTrue("Secondary muscle worked today should be marked trainedToday", triceps.trainedToday)
        assertFalse("Secondary muscle should not be marked primaryToday", triceps.primaryToday)
        assertTrue(
            "Secondary muscle heatIntensity should sit in intermediate gradient (0.30..0.78), was ${triceps.heatIntensity}",
            triceps.heatIntensity in 0.30f..0.78f
        )

        // Untouched muscle -> Green zone (ready for tomorrow)
        assertFalse("Untouched muscle should not be trainedToday", quads.trainedToday)
        assertTrue("Untouched muscle heatIntensity should be in green range (<= 0.18f), was ${quads.heatIntensity}", quads.heatIntensity <= 0.18f)
    }
}
