package com.example.domain

import com.example.data.CustomRecipeStore
import com.example.data.FoodLog
import com.example.data.NutritionGoal
import com.example.data.SavedMealRecipe
import com.example.data.WellnessLog
import com.example.data.WorkoutLog
import com.example.data.core.ExerciseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VeeryaV102UpgradeTest {

    @Test
    fun customPlanCodec_roundTripsStructuredJsonSpecs() {
        val specs = listOf(
            CustomPlanExerciseSpec(
                exerciseId = "bench_press",
                name = "Barbell Bench Press",
                primaryMuscleKey = "MID_CHEST",
                sets = 4,
                minReps = 6,
                maxReps = 8,
                restSeconds = 120
            ),
            CustomPlanExerciseSpec(
                exerciseId = "pull_up",
                name = "Pull-Up",
                primaryMuscleKey = "LATS",
                sets = 3,
                minReps = 8,
                maxReps = 12,
                restSeconds = 90
            )
        )
        val encoded = CustomPlanCodec.encode(specs)
        val decoded = CustomPlanCodec.decode(encoded)
        assertEquals(2, decoded.size)
        assertEquals("Barbell Bench Press", decoded[0].name)
        assertEquals(4, decoded[0].sets)
        assertEquals(120, decoded[0].restSeconds)
        assertEquals("pull_up", decoded[1].exerciseId)
    }

    @Test
    fun customPlanCodec_decodesLegacyCommaSeparatedIds() {
        val catalog = listOf(
            ExerciseEntity(
                id = "ex_pushup",
                name = "Push-Up",
                filterGroup = "Chest",
                primaryMuscle = "MID_CHEST",
                defaultSets = 3,
                minReps = 10,
                maxReps = 15,
                restSeconds = 60
            )
        )
        val decoded = CustomPlanCodec.decode("ex_pushup,unknown_id", fallbackCatalog = catalog)
        assertEquals(1, decoded.size)
        assertEquals("Push-Up", decoded[0].name)
        assertEquals(3, decoded[0].sets)
        assertEquals(60, decoded[0].restSeconds)
    }

    @Test
    fun customRecipeStore_encodeDecodeAndSortNewestFirst() {
        val recipes = listOf(
            SavedMealRecipe("r1", "Oats Bowl", 420, 28, 52, 10, createdAtEpochMs = 100L),
            SavedMealRecipe("r2", "Chicken Rice", 610, 48, 65, 14, createdAtEpochMs = 200L)
        )
        val json = CustomRecipeStore.encodeRecipes(recipes)
        val decoded = CustomRecipeStore.decodeRecipes(json)
        assertEquals(2, decoded.size)
        assertEquals("r2", decoded[0].id)
        assertEquals("Chicken Rice", decoded[0].name)
        assertTrue(CustomRecipeStore.decodeRecipes("not-json").isEmpty())
    }

    @Test
    fun copyYesterdayMeals_prefersActiveSlotThenFallsBackToAllYesterday() {
        val logs = listOf(
            FoodLog("1", "2026-12-19", "Eggs", 180, 14, 1, 12, mealType = "Breakfast"),
            FoodLog("2", "2026-12-19", "Dal Rice", 520, 18, 88, 9, mealType = "Lunch"),
            FoodLog("3", "2026-12-20", "Coffee", 40, 2, 4, 2, mealType = "Breakfast")
        )
        val matchedLunch = CustomRecipeStore.resolveCopyYesterdayMeals(logs, "2026-12-19", "Lunch")
        assertTrue(matchedLunch.matchedActiveMealOnly)
        assertEquals(1, matchedLunch.logs.size)
        assertEquals("Dal Rice", matchedLunch.logs[0].name)

        val fallbackDinner = CustomRecipeStore.resolveCopyYesterdayMeals(logs, "2026-12-19", "Dinner")
        assertFalse(fallbackDinner.matchedActiveMealOnly)
        assertEquals(2, fallbackDinner.logs.size)

        val emptyDay = CustomRecipeStore.resolveCopyYesterdayMeals(logs, "2026-12-18", "Lunch")
        assertTrue(emptyDay.logs.isEmpty())
    }

    @Test
    fun unifiedReadinessHelper_prefersHealthConnectSleepAndHrvOverride() {
        val wellness = WellnessLog(
            date = "2026-12-20",
            sleepHours = 7.8,
            waterGlasses = 8,
            mood = "Great",
            sleepSource = "Health Connect",
            hrvRmssdMs = 76.0,
            morningEnergy = 1 // low manual check-in should be overridden by HRV signal
        )
        val input = UnifiedReadinessHelper.buildInput(
            todayWellness = wellness,
            latestWellness = wellness,
            workouts = listOf(
                WorkoutLog("w1", "2026-12-19", "Bench Press", sets = 4, reps = 8, weight = 80.0),
                WorkoutLog("w2", "2026-12-12", "Squat", sets = 4, reps = 8, weight = 100.0),
                WorkoutLog("w3", "2026-12-05", "Deadlift", sets = 4, reps = 8, weight = 120.0),
                WorkoutLog("w4", "2026-11-28", "OHP", sets = 4, reps = 8, weight = 60.0)
            ),
            todayFoodLogs = listOf(FoodLog("f1", "2026-12-20", "Meals", 1900, 140, 190, 55)),
            nutritionGoal = NutritionGoal("Cut", 2000, 150, 200, 60),
            sleepTargetHours = 8.0,
            referenceDateKey = "2026-12-20"
        )
        assertTrue(UnifiedReadinessHelper.isHealthConnectBacked(wellness))
        assertEquals(7.8, input.healthConnectSleepOverride ?: 0.0, 0.01)
        assertNull(input.sleepHours)
        assertNotNull(input.healthConnectHrvReadinessOverride)
        assertTrue((input.healthConnectHrvReadinessOverride ?: 0.0) > 75.0)
        val result = RecoveryCalculator.calculateDailyReadiness(input)
        assertEquals(4, result.availableSignals)
        assertTrue("Expected score >= 75, got ${result.score}", result.score >= 75)
    }
}
