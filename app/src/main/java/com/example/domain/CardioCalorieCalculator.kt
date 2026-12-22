package com.example.domain

import kotlin.math.roundToInt

enum class CardioModality(val label: String) {
    TREADMILL("Treadmill"),
    WALK("Walk"),
    ROWING("Rowing"),
    CYCLING("Cycling"),
    JUMP_ROPE("Jump Rope")
}

enum class CardioIntensity(val label: String) {
    EASY("Easy"),
    MODERATE("Moderate"),
    VIGOROUS("Vigorous")
}

data class CardioEstimateResult(
    val totalCalories: Int,
    val activeCalories: Int,
    val displayedCalories: Int,
    val metValue: Double,
    val vo2MlKgMin: Double,
    val isOverrideApplied: Boolean
)

/**
 * Single-source-of-truth deterministic ACSM + MET calorie expenditure engine.
 * - Treadmill Walk (< 7.0 km/h): VO2 = 0.1*v + 1.8*v*g + 3.5
 * - Treadmill Run (>= 7.0 km/h): VO2 = 0.2*v + 0.9*v*g + 3.5
 *   where v = speed in m/min (speedKmh * 1000 / 60), g = fractional grade (incline% / 100)
 * - Strength / non-treadmill: MET * bodyWeightKg * (minutes / 60.0)
 * - Active mode subtracts 1.0 resting MET: (MET - 1.0).coerceAtLeast(0.5)
 */
object CardioCalorieCalculator {

    const val DEFAULT_BODY_WEIGHT_KG = 70.0
    private const val TREADMILL_RUN_THRESHOLD_KMH = 7.0

    fun metForNonTreadmill(modality: CardioModality, intensity: CardioIntensity): Double = when (modality) {
        CardioModality.WALK -> when (intensity) {
            CardioIntensity.EASY -> 3.0
            CardioIntensity.MODERATE -> 3.8
            CardioIntensity.VIGOROUS -> 4.3
        }
        CardioModality.ROWING -> when (intensity) {
            CardioIntensity.EASY -> 5.5
            CardioIntensity.MODERATE -> 7.0
            CardioIntensity.VIGOROUS -> 8.5
        }
        CardioModality.CYCLING -> when (intensity) {
            CardioIntensity.EASY -> 5.0
            CardioIntensity.MODERATE -> 6.8
            CardioIntensity.VIGOROUS -> 8.5
        }
        CardioModality.JUMP_ROPE -> when (intensity) {
            CardioIntensity.EASY -> 8.0
            CardioIntensity.MODERATE -> 9.5
            CardioIntensity.VIGOROUS -> 11.0
        }
        CardioModality.TREADMILL -> when (intensity) {
            CardioIntensity.EASY -> 4.3
            CardioIntensity.MODERATE -> 8.3
            CardioIntensity.VIGOROUS -> 10.5
        }
    }

    fun calculateTreadmill(
        speedKmh: Double,
        inclinePercent: Double,
        durationMinutes: Double,
        bodyWeightKg: Double = DEFAULT_BODY_WEIGHT_KG,
        activeOnly: Boolean = false,
        machineOverrideKcal: Int? = null
    ): CardioEstimateResult {
        val safeWeight = if (bodyWeightKg.isFinite() && bodyWeightKg > 20.0) bodyWeightKg else DEFAULT_BODY_WEIGHT_KG
        val safeMinutes = durationMinutes.coerceAtLeast(0.0)
        val safeSpeedKmh = speedKmh.coerceIn(1.0, 28.0)
        val grade = inclinePercent.coerceIn(0.0, 25.0) / 100.0
        val speedMMin = (safeSpeedKmh * 1000.0) / 60.0

        val vo2 = if (safeSpeedKmh < TREADMILL_RUN_THRESHOLD_KMH) {
            (0.1 * speedMMin) + (1.8 * speedMMin * grade) + 3.5
        } else {
            (0.2 * speedMMin) + (0.9 * speedMMin * grade) + 3.5
        }
        val met = (vo2 / 3.5).coerceAtLeast(1.0)
        val activeMet = (met - 1.0).coerceAtLeast(0.5)

        val totalKcal = (met * safeWeight * (safeMinutes / 60.0)).roundToInt().coerceAtLeast(0)
        val activeKcal = (activeMet * safeWeight * (safeMinutes / 60.0)).roundToInt().coerceAtLeast(0)
        val hasOverride = machineOverrideKcal != null && machineOverrideKcal > 0
        val displayed = if (hasOverride) machineOverrideKcal!! else if (activeOnly) activeKcal else totalKcal

        return CardioEstimateResult(
            totalCalories = totalKcal,
            activeCalories = activeKcal,
            displayedCalories = displayed,
            metValue = (met * 100.0).roundToInt() / 100.0,
            vo2MlKgMin = (vo2 * 100.0).roundToInt() / 100.0,
            isOverrideApplied = hasOverride
        )
    }

    fun calculateNonTreadmill(
        modality: CardioModality,
        intensity: CardioIntensity,
        durationMinutes: Double,
        bodyWeightKg: Double = DEFAULT_BODY_WEIGHT_KG,
        activeOnly: Boolean = false,
        machineOverrideKcal: Int? = null
    ): CardioEstimateResult {
        val safeWeight = if (bodyWeightKg.isFinite() && bodyWeightKg > 20.0) bodyWeightKg else DEFAULT_BODY_WEIGHT_KG
        val safeMinutes = durationMinutes.coerceAtLeast(0.0)
        val met = metForNonTreadmill(modality, intensity)
        val activeMet = (met - 1.0).coerceAtLeast(0.5)

        val totalKcal = (met * safeWeight * (safeMinutes / 60.0)).roundToInt().coerceAtLeast(0)
        val activeKcal = (activeMet * safeWeight * (safeMinutes / 60.0)).roundToInt().coerceAtLeast(0)
        val hasOverride = machineOverrideKcal != null && machineOverrideKcal > 0
        val displayed = if (hasOverride) machineOverrideKcal!! else if (activeOnly) activeKcal else totalKcal

        return CardioEstimateResult(
            totalCalories = totalKcal,
            activeCalories = activeKcal,
            displayedCalories = displayed,
            metValue = met,
            vo2MlKgMin = (met * 3.5 * 100.0).roundToInt() / 100.0,
            isOverrideApplied = hasOverride
        )
    }

    fun calculateStrengthCalories(
        averageMet: Double,
        activeMinutes: Double,
        bodyWeightKg: Double = DEFAULT_BODY_WEIGHT_KG
    ): Int {
        val safeWeight = if (bodyWeightKg.isFinite() && bodyWeightKg > 20.0) bodyWeightKg else DEFAULT_BODY_WEIGHT_KG
        val safeMet = averageMet.coerceIn(2.5, 10.0)
        val safeMinutes = activeMinutes.coerceAtLeast(0.0)
        return (safeMet * safeWeight * (safeMinutes / 60.0)).roundToInt().coerceAtLeast(0)
    }
}
