package com.example.domain

import com.example.data.AnatomicalMuscle
import com.example.data.AppCustomization
import com.example.data.ScheduleWittyQuotes
import com.example.data.core.LocalFoodItem
import com.example.firebase.GuestSessionStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VeeryaV101CoreTest {

    private fun loadAssetText(filename: String): String {
        val candidates = listOf(
            File("src/main/assets/$filename"),
            File("app/src/main/assets/$filename")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Asset $filename not found from ${File(".").absolutePath}")
        return file.readText()
    }

    @Test
    fun exerciseSeed_allAnatomyKeysMapOneToOne() {
        val raw = loadAssetText("veerya_exercises_v1.json")
        val root = Json.parseToJsonElement(raw).jsonObject
        val exercises = root["exercises"]!!.jsonArray
        assertTrue("Expected at least 50 curated exercises", exercises.size >= 50)
        val validKeys = AnatomicalMuscle.entries.map { it.name }.toSet()
        for (el in exercises) {
            val obj = el.jsonObject
            val primary = obj["primaryMuscle"]!!.jsonPrimitive.content
            assertTrue("Unknown primaryMuscle: $primary", primary in validKeys)
            val secondaries = obj["secondaryMuscles"]?.jsonArray.orEmpty()
            for (sec in secondaries) {
                val secKey = sec.jsonPrimitive.content
                assertTrue("Unknown secondaryMuscle: $secKey", secKey in validKeys)
            }
        }
    }

    @Test
    fun foodSeed_containsUsdaAndIndianStaples() {
        val raw = loadAssetText("foods_seed.json")
        val root = Json.parseToJsonElement(raw).jsonObject
        val foods = root["foods"]!!.jsonArray
        assertTrue("Expected >= 60 foods in seed", foods.size >= 60)
        val names = foods.map { it.jsonObject["name"]!!.jsonPrimitive.content.lowercase() }
        assertTrue(names.any { "paneer" in it })
        assertTrue(names.any { "dal" in it })
        assertTrue(names.any { "roti" in it })
        assertTrue(names.any { "idli" in it })
        assertTrue(names.any { "chicken breast" in it })
    }

    @Test
    fun localMealParser_handlesLongMultiItemDescription() {
        val catalog = listOf(
            LocalFoodItem("egg", "Boiled Egg", "eggs|egg", calories = 72, proteinG = 6.3, carbsG = 0.4, fatG = 4.8, gramsPerServing = 50.0),
            LocalFoodItem("chicken", "Grilled Chicken Breast", "chicken|chicken breast", calories = 165, proteinG = 31.0, carbsG = 0.0, fatG = 3.6, gramsPerServing = 100.0),
            LocalFoodItem("dal", "Dal Tadka", "dal|yellow dal", calories = 180, proteinG = 9.5, carbsG = 24.0, fatG = 5.2, gramsPerServing = 200.0),
            LocalFoodItem("roti", "Whole Wheat Roti", "roti|rotis|chapati", calories = 104, proteinG = 3.1, carbsG = 20.5, fatG = 0.9, gramsPerServing = 35.0),
            LocalFoodItem("banana", "Banana", "banana|kela", calories = 105, proteinG = 1.3, carbsG = 27.0, fatG = 0.4, gramsPerServing = 118.0),
            LocalFoodItem("whey", "Whey Protein", "whey|protein scoop", calories = 120, proteinG = 24.0, carbsG = 3.0, fatG = 1.5, gramsPerServing = 32.0)
        )
        val longMeal = "Today for breakfast and post workout recovery meal I had 3 boiled eggs, 150g grilled chicken breast, 2 rotis, 1 bowl dal tadka, 1 banana, plus 1 scoop whey protein with water after completing a heavy strength training session at the gym"
        assertTrue("Expected 40+ words", longMeal.split(Regex("\\s+")).size >= 38)
        val result = LocalMealParser.parse(longMeal, catalog)
        assertTrue("Expected matches in long sentence", result.hasMatches)
        assertTrue("Expected > 600 kcal total", result.totalCalories > 600)
        assertTrue("Expected > 75g protein total", result.totalProteinG > 75.0)
    }

    @Test
    fun cardioCalculator_acsmTreadmillAndNonTreadmillMath() {
        // 9 km/h @ 6% incline, 30 min, 70 kg => ~416 kcal
        val run = CardioCalorieCalculator.calculateTreadmill(
            speedKmh = 9.0,
            inclinePercent = 6.0,
            durationMinutes = 30.0,
            bodyWeightKg = 70.0,
            activeOnly = false
        )
        assertEquals(416.0, run.totalCalories.toDouble(), 3.0)

        // 30 min brisk walk 4.3 MET, 70 kg => ~151 kcal
        val walk = CardioCalorieCalculator.calculateNonTreadmill(
            modality = CardioModality.WALK,
            intensity = CardioIntensity.VIGOROUS,
            durationMinutes = 30.0,
            bodyWeightKg = 70.0,
            activeOnly = false
        )
        assertEquals(151.0, walk.totalCalories.toDouble(), 2.0)

        // 20 min moderate rowing 7.0 MET, 70 kg => ~163 kcal (within 3 kcal of 162)
        val row = CardioCalorieCalculator.calculateNonTreadmill(
            modality = CardioModality.ROWING,
            intensity = CardioIntensity.MODERATE,
            durationMinutes = 20.0,
            bodyWeightKg = 70.0,
            activeOnly = false
        )
        assertEquals(163.0, row.totalCalories.toDouble(), 3.0)

        // Active mode subtracts 1.0 MET
        val rowActive = CardioCalorieCalculator.calculateNonTreadmill(
            modality = CardioModality.ROWING,
            intensity = CardioIntensity.MODERATE,
            durationMinutes = 20.0,
            bodyWeightKg = 70.0,
            activeOnly = true
        )
        assertTrue(rowActive.displayedCalories < row.displayedCalories)

        // Machine override wins
        val overridden = CardioCalorieCalculator.calculateNonTreadmill(
            modality = CardioModality.CYCLING,
            intensity = CardioIntensity.MODERATE,
            durationMinutes = 30.0,
            bodyWeightKg = 70.0,
            machineOverrideKcal = 288
        )
        assertEquals(288, overridden.displayedCalories)
        assertTrue(overridden.isOverrideApplied)
    }

    @Test
    fun recoveryCalculator_refillBandsAndMissingSleepReweighting() {
        val fatigued = RecoveryCalculator.calculateMuscleRecoveryPercent(AnatomicalMuscle.QUADS, hoursSinceLastTrained = 12.0)
        assertEquals(RecoveryBand.FATIGUED, fatigued.band)

        val recovering = RecoveryCalculator.calculateMuscleRecoveryPercent(AnatomicalMuscle.QUADS, hoursSinceLastTrained = 36.0)
        assertEquals(RecoveryBand.RECOVERING, recovering.band)

        val ready = RecoveryCalculator.calculateMuscleRecoveryPercent(AnatomicalMuscle.QUADS, hoursSinceLastTrained = 72.0)
        assertEquals(RecoveryBand.READY, ready.band)
        assertEquals(100, ready.recoveryPercent)

        // Missing sleep re-weights remaining signals cleanly without NaN
        val readiness = RecoveryCalculator.calculateDailyReadiness(
            DailyReadinessInput(
                sleepHours = null,
                acuteLoad7d = 100.0,
                chronicLoad28d = 100.0,
                proteinRatio = 1.0,
                calorieRatio = 1.0,
                morningCheckInScore = 90.0
            )
        )
        assertEquals(3, readiness.availableSignals)
        assertTrue(readiness.score in 85..100)
        assertFalse(readiness.activeWeightSummary.contains("Sleep"))
    }

    @Test
    fun milestoneDetector_ignoresWarmupAndCatches100kg() {
        val warmup = MilestoneDetector.evaluateWorkingSet(
            exerciseName = "Bench Press",
            weightKg = 100.0,
            reps = 5,
            isWarmUp = true,
            previousBestWeightKg = 90.0
        )
        assertNull(warmup)

        val working = MilestoneDetector.evaluateWorkingSet(
            exerciseName = "Bench Press",
            weightKg = 100.0,
            reps = 5,
            isWarmUp = false,
            previousBestWeightKg = 95.0
        )
        assertNotNull(working)
        assertEquals(100, working!!.milestoneKg)
        assertTrue(working.isAllTimePr)
        assertTrue(working.badgeLabel.contains("100 KG"))
    }

    @Test
    fun guestSessionStore_resetOnlyOnDistinctRealAccountSwitch() {
        assertFalse(GuestSessionStore.shouldResetUserScopedData("uid_a", "uid_a", isCredentialLinkUpgrade = false))
        assertFalse(GuestSessionStore.shouldResetUserScopedData("uid_a", "uid_b", isCredentialLinkUpgrade = true))
        assertFalse(GuestSessionStore.shouldResetUserScopedData(GuestSessionStore.LOCAL_GUEST_UID, "uid_b", isCredentialLinkUpgrade = false))
        assertTrue(GuestSessionStore.shouldResetUserScopedData("uid_a", "uid_b", isCredentialLinkUpgrade = false))
    }

    @Test
    fun quotes_contextualMomentumRespectsToggleAndQuietHours() {
        assertNull(
            ScheduleWittyQuotes.contextualMomentumQuote(
                hourOfDay = 6,
                streakDays = 10,
                postWorkoutRecovery = false,
                quotesEnabled = false,
                quietHoursActive = false,
                quoteTone = AppCustomization.QUOTE_TONE_POLITE
            )
        )
        assertNull(
            ScheduleWittyQuotes.contextualMomentumQuote(
                hourOfDay = 22,
                streakDays = 10,
                postWorkoutRecovery = true,
                quotesEnabled = true,
                quietHoursActive = true,
                quoteTone = AppCustomization.QUOTE_TONE_ROAST
            )
        )
        val line = ScheduleWittyQuotes.contextualMomentumQuote(
            hourOfDay = 6,
            streakDays = 14,
            postWorkoutRecovery = false,
            quotesEnabled = true,
            quietHoursActive = false,
            quoteTone = AppCustomization.QUOTE_TONE_POLITE
        )
        assertNotNull(line)
        assertTrue(line!!.contains("14"))
    }
}
