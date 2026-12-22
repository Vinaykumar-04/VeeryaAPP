package com.example.domain

import com.example.data.AnatomicalMuscle
import kotlin.math.roundToInt

enum class RecoveryBand(val label: String) {
    READY("Ready"),
    RECOVERING("Recovering"),
    FATIGUED("Fatigued")
}

data class MuscleRecoverySnapshot(
    val muscle: AnatomicalMuscle,
    val recoveryPercent: Int,
    val band: RecoveryBand,
    val hoursSinceLastTrained: Double?,
    val requiredRecoveryHours: Double
)

data class DailyReadinessInput(
    val sleepHours: Double? = null,
    val sleepTargetHours: Double = 8.0,
    val acuteLoad7d: Double? = null,
    val chronicLoad28d: Double? = null,
    val proteinRatio: Double? = null,
    val calorieRatio: Double? = null,
    val morningCheckInScore: Double? = null,
    val healthConnectSleepOverride: Double? = null,
    val healthConnectHrvReadinessOverride: Double? = null
)

data class DailyReadinessResult(
    val score: Int,
    val band: RecoveryBand,
    val availableSignals: Int,
    val activeWeightSummary: String,
    val suggestion: String
)

/**
 * Pure offline muscle refill and daily readiness calculator.
 * - Small muscles: 36–48h recovery window; large muscles: 48–72h recovery window.
 * - Primary stimulus weighted 1.0x, secondary weighted 0.45x.
 * - Daily Readiness weights: Sleep 35%, Acute vs Chronic Load 30%, Fuel/Protein 20%, Check-In 15%.
 *   Automatically re-weights across whichever signals are present.
 */
object RecoveryCalculator {

    private const val PRIMARY_WEIGHT = 1.0
    private const val SECONDARY_WEIGHT = 0.45

    private val LARGE_MUSCLES = setOf(
        AnatomicalMuscle.QUADS,
        AnatomicalMuscle.HAMSTRINGS,
        AnatomicalMuscle.GLUTES,
        AnatomicalMuscle.LATS,
        AnatomicalMuscle.MID_CHEST,
        AnatomicalMuscle.UPPER_CHEST
    )

    fun bandFor(percent: Int): RecoveryBand = when {
        percent >= 80 -> RecoveryBand.READY
        percent >= 40 -> RecoveryBand.RECOVERING
        else -> RecoveryBand.FATIGUED
    }

    fun baseRecoveryHours(muscle: AnatomicalMuscle): Double =
        if (muscle in LARGE_MUSCLES) 60.0 else 42.0

    fun calculateMuscleRecoveryPercent(
        muscle: AnatomicalMuscle,
        hoursSinceLastTrained: Double?,
        effectiveLoadFactor: Double = PRIMARY_WEIGHT
    ): MuscleRecoverySnapshot {
        val baseHours = baseRecoveryHours(muscle)
        val requiredHours = (baseHours * effectiveLoadFactor.coerceIn(0.4, 1.2))
            .let { if (muscle in LARGE_MUSCLES) it.coerceIn(48.0, 72.0) else it.coerceIn(36.0, 48.0) }

        val pct = if (hoursSinceLastTrained == null || hoursSinceLastTrained < 0.0) {
            100
        } else {
            ((hoursSinceLastTrained / requiredHours) * 100.0).roundToInt().coerceIn(0, 100)
        }
        return MuscleRecoverySnapshot(
            muscle = muscle,
            recoveryPercent = pct,
            band = bandFor(pct),
            hoursSinceLastTrained = hoursSinceLastTrained,
            requiredRecoveryHours = requiredHours
        )
    }

    /**
     * Combines primary (1.0x) and secondary (0.45x) exposures taking the lowest remaining readiness.
     */
    fun calculateMuscleFromExposures(
        muscle: AnatomicalMuscle,
        exposures: List<Pair<Double, Boolean>>
    ): MuscleRecoverySnapshot {
        if (exposures.isEmpty()) {
            return calculateMuscleRecoveryPercent(muscle, hoursSinceLastTrained = null)
        }
        return exposures.minByOrNull { (hours, isPrimary) ->
            calculateMuscleRecoveryPercent(
                muscle = muscle,
                hoursSinceLastTrained = hours,
                effectiveLoadFactor = if (isPrimary) PRIMARY_WEIGHT else SECONDARY_WEIGHT
            ).recoveryPercent
        }!!.let { (hours, isPrimary) ->
            calculateMuscleRecoveryPercent(
                muscle = muscle,
                hoursSinceLastTrained = hours,
                effectiveLoadFactor = if (isPrimary) PRIMARY_WEIGHT else SECONDARY_WEIGHT
            )
        }
    }

    fun calculateDailyReadiness(input: DailyReadinessInput): DailyReadinessResult {
        val effectiveSleep = input.healthConnectSleepOverride ?: input.sleepHours
        val components = mutableListOf<Triple<String, Double, Double>>() // label, weight, 0..100 score

        if (effectiveSleep != null && effectiveSleep > 0.0) {
            val target = input.sleepTargetHours.coerceIn(5.0, 10.0)
            val sleepScore = ((effectiveSleep / target) * 100.0).coerceIn(0.0, 100.0)
            components += Triple("Sleep", 0.35, sleepScore)
        }

        if (input.acuteLoad7d != null && input.chronicLoad28d != null && input.chronicLoad28d > 0.0) {
            val ratio = input.acuteLoad7d / input.chronicLoad28d
            val loadScore = when {
                ratio in 0.8..1.2 -> 95.0
                ratio < 0.8 -> (75.0 + ratio * 25.0).coerceIn(50.0, 95.0)
                ratio <= 1.5 -> (95.0 - ((ratio - 1.2) / 0.3) * 35.0).coerceIn(50.0, 95.0)
                else -> (60.0 - ((ratio - 1.5) * 40.0)).coerceIn(20.0, 60.0)
            }
            components += Triple("Load", 0.30, loadScore)
        }

        if (input.proteinRatio != null || input.calorieRatio != null) {
            val p = (input.proteinRatio ?: input.calorieRatio ?: 0.0).coerceIn(0.0, 1.2)
            val c = (input.calorieRatio ?: input.proteinRatio ?: 0.0).coerceIn(0.0, 1.2)
            val fuelScore = (((p.coerceAtMost(1.0) * 0.65) + (if (c <= 1.1) c.coerceAtMost(1.0) else (2.1 - c).coerceIn(0.4, 1.0)) * 0.35) * 100.0)
                .coerceIn(0.0, 100.0)
            components += Triple("Fuel", 0.20, fuelScore)
        }

        val checkIn = input.healthConnectHrvReadinessOverride ?: input.morningCheckInScore
        if (checkIn != null) {
            components += Triple("Check-In", 0.15, checkIn.coerceIn(0.0, 100.0))
        }

        if (components.isEmpty()) {
            return DailyReadinessResult(
                score = 75,
                band = RecoveryBand.RECOVERING,
                availableSignals = 0,
                activeWeightSummary = "Baseline (no check-in data yet)",
                suggestion = "Log sleep or a morning check-in for personalized readiness."
            )
        }

        val totalWeight = components.sumOf { it.second }.coerceAtLeast(0.0001)
        val weightedScore = components.sumOf { (it.second / totalWeight) * it.third }.roundToInt().coerceIn(0, 100)
        val band = bandFor(weightedScore)
        val summary = components.joinToString(" · ") { (label, w, _) ->
            "$label ${((w / totalWeight) * 100.0).roundToInt()}%"
        }
        val suggestion = when (band) {
            RecoveryBand.READY -> "Green light for heavy compound work or a PR push."
            RecoveryBand.RECOVERING -> "Train with crisp form; prioritize protein and hydration."
            RecoveryBand.FATIGUED -> "Dial back volume or opt for mobility and Zone 2 walk."
        }
        return DailyReadinessResult(
            score = weightedScore,
            band = band,
            availableSignals = components.size,
            activeWeightSummary = summary,
            suggestion = suggestion
        )
    }
}
