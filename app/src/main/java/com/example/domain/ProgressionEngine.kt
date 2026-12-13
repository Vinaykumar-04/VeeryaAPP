package com.example.domain

import com.example.data.AnatomicalMuscle
import com.example.data.CuratedExercise
import com.example.data.DateUtils
import com.example.data.TrainCatalog36
import com.example.data.TrainMuscleFilter
import com.example.data.WorkoutLog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.round
import kotlin.math.roundToInt

data class AutoSplitRecommendation(
    val splitType: String, // Push, Pull, Legs, Upper, Lower
    val title: String,
    val subtitle: String,
    val recoveredMuscles: List<AnatomicalMuscle>,
    val exercises: List<CuratedExercise>,
    val estimatedMinutes: Int
)

data class ProgressionTarget(
    val chipLabel: String,
    val suggestedWeightKg: Double,
    val suggestedReps: Int,
    val isWeightBump: Boolean
)

/**
 * Pure domain engine powering:
 * - Normalized kg <-> 0.5-rounded lbs conversions (1 kg = 2.20462 lbs)
 * - Smart progression increments (2.5kg/5lbs compounds, 1.25kg/2.5lbs isolations)
 * - Estimated 1RM & real-time NEW PR detection
 * - Double-progression auto-target calculator
 * - 48-72h anatomical fatigue & recovery-aware Auto-Split generator
 */
object ProgressionEngine {

    const val KG_TO_LBS = 2.20462

    fun kgToDisplayWeight(weightKg: Double, unit: String): Double {
        if (!weightKg.isFinite() || weightKg <= 0.0) return 0.0
        return if (unit.equals("lbs", ignoreCase = true)) {
            round(weightKg * KG_TO_LBS * 2.0) / 2.0
        } else {
            round(weightKg * 4.0) / 4.0
        }
    }

    fun displayWeightToKg(displayWeight: Double, unit: String): Double {
        if (!displayWeight.isFinite() || displayWeight <= 0.0) return 0.0
        return if (unit.equals("lbs", ignoreCase = true)) {
            round((displayWeight / KG_TO_LBS) * 100.0) / 100.0
        } else {
            round(displayWeight * 100.0) / 100.0
        }
    }

    fun formatWeight(weightKg: Double, unit: String): String {
        val v = kgToDisplayWeight(weightKg, unit)
        if (v <= 0.0) return "BW"
        val text = if (v % 1.0 == 0.0) "${v.toInt()}" else String.format(Locale.US, "%.1f", v)
        return "$text ${unit.lowercase(Locale.US)}"
    }

    fun formatWeightNumber(weightKg: Double, unit: String): String {
        val v = kgToDisplayWeight(weightKg, unit)
        if (v <= 0.0) return "0"
        return if (v % 1.0 == 0.0) "${v.toInt()}" else String.format(Locale.US, "%.1f", v)
    }

    fun progressionStepDisplay(isCompound: Boolean, unit: String): Double {
        val isLbs = unit.equals("lbs", ignoreCase = true)
        return when {
            isCompound && isLbs -> 5.0
            isCompound -> 2.5
            isLbs -> 2.5
            else -> 1.25
        }
    }

    fun progressionStepKg(isCompound: Boolean, unit: String): Double {
        return displayWeightToKg(progressionStepDisplay(isCompound, unit), unit)
    }

    /** Epley Estimated 1RM: Weight * (1 + Reps / 30). */
    fun estimatedOneRepMaxKg(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        return weightKg * (1.0 + reps.toDouble() / 30.0)
    }

    fun historicalBestOneRepMaxKg(exerciseName: String, history: List<WorkoutLog>): Double {
        val norm = exerciseName.trim().lowercase(Locale.US)
        return history
            .filter { it.exercise.trim().lowercase(Locale.US) == norm && it.weight > 0.0 && it.reps > 0 }
            .maxOfOrNull { estimatedOneRepMaxKg(it.weight, it.reps) }
            ?: 0.0
    }

    fun isNewPersonalRecord(
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        history: List<WorkoutLog>,
        sessionPriorBest1RmKg: Double = 0.0
    ): Boolean {
        if (weightKg <= 0.0 || reps <= 0) return false
        val current1Rm = estimatedOneRepMaxKg(weightKg, reps)
        val historical = historicalBestOneRepMaxKg(exerciseName, history)
        val baseline = maxOf(historical, sessionPriorBest1RmKg)
        if (baseline <= 0.0) return false
        return current1Rm > baseline + 0.15
    }

    /**
     * Double-progression auto-target:
     * Queries the user's most recent log for this exact exercise. If they hit maxReps last time,
     * recommends a weight bump (+2.5kg/+5lbs compounds, +1.25kg/+2.5lbs isolations); otherwise +1 rep.
     */
    fun computeDoubleProgressionTarget(
        exercise: CuratedExercise,
        displayName: String,
        history: List<WorkoutLog>,
        unit: String
    ): ProgressionTarget {
        val norm = displayName.trim().lowercase(Locale.US)
        val lastLog = history
            .filter { it.exercise.trim().lowercase(Locale.US) == norm }
            .maxByOrNull { it.date }

        if (lastLog == null) {
            return ProgressionTarget(
                chipLabel = "BASE: ${exercise.repRangeLabel} REPS",
                suggestedWeightKg = exercise.defaultWeightKg,
                suggestedReps = exercise.minReps,
                isWeightBump = false
            )
        }

        val lastWeight = lastLog.weight.coerceAtLeast(0.0)
        val lastReps = lastLog.reps.coerceAtLeast(1)
        val unitUpper = unit.uppercase(Locale.US)

        return if (lastReps >= exercise.maxReps && lastWeight > 0.0) {
            val bumpDisplay = progressionStepDisplay(exercise.isCompound, unit)
            val bumpKg = displayWeightToKg(bumpDisplay, unit)
            val bumpStr = if (bumpDisplay % 1.0 == 0.0) "${bumpDisplay.toInt()}" else String.format(Locale.US, "%.2f", bumpDisplay).trimEnd('0').trimEnd('.')
            ProgressionTarget(
                chipLabel = "TARGET: +$bumpStr $unitUpper",
                suggestedWeightKg = lastWeight + bumpKg,
                suggestedReps = exercise.minReps,
                isWeightBump = true
            )
        } else {
            ProgressionTarget(
                chipLabel = "TARGET: +1 REP",
                suggestedWeightKg = lastWeight.takeIf { it > 0.0 } ?: exercise.defaultWeightKg,
                suggestedReps = (lastReps + 1).coerceAtMost(exercise.maxReps),
                isWeightBump = false
            )
        }
    }

    /**
     * Computes 0f..1f fatigue across all 16 anatomical muscles over a 72-hour window.
     * 1.0 = trained today (fatigued), ~0.6 = trained yesterday, ~0.3 = 2 days ago, 0.0 = fully recovered.
     */
    fun compute72HourMuscleFatigue(
        workouts: List<WorkoutLog>,
        todayCal: Calendar = DateUtils.todayCalendar()
    ): Map<AnatomicalMuscle, Float> {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStart = (todayCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val fatigue = mutableMapOf<AnatomicalMuscle, Float>()
        workouts.forEach { log ->
            val logDateMs = runCatching { parser.parse(log.date)?.time }.getOrNull() ?: return@forEach
            val daysAgo = ((todayStart - logDateMs) / 86_400_000L).toInt()
            if (daysAgo !in 0..2) return@forEach

            val recencyDecay = when (daysAgo) {
                0 -> 1.0f
                1 -> 0.62f
                else -> 0.30f
            }
            val matched = TrainCatalog36.findByName(log.exercise)
            if (matched != null) {
                val primaryBump = (0.35f + (log.sets.coerceAtLeast(1) * 0.14f)).coerceAtMost(1f) * recencyDecay
                fatigue[matched.primaryMuscle] = maxOf(fatigue[matched.primaryMuscle] ?: 0f, primaryBump)
                matched.secondaryMuscles.forEach { sec ->
                    val secBump = primaryBump * 0.45f
                    fatigue[sec] = maxOf(fatigue[sec] ?: 0f, secBump)
                }
            }
        }
        return fatigue
    }

    /**
     * Generates a smart Push / Pull / Legs / Upper / Lower recommendation prioritizing
     * the most recovered muscle groups from the 48-72h anatomy fatigue map.
     */
    fun generateRecoveryAwareAutoSplit(
        workouts: List<WorkoutLog>,
        fatigueMap: Map<AnatomicalMuscle, Float> = compute72HourMuscleFatigue(workouts)
    ): AutoSplitRecommendation {
        val pushMuscles = listOf(
            AnatomicalMuscle.MID_CHEST, AnatomicalMuscle.UPPER_CHEST,
            AnatomicalMuscle.FRONT_DELT, AnatomicalMuscle.SIDE_DELT, AnatomicalMuscle.TRICEPS
        )
        val pullMuscles = listOf(
            AnatomicalMuscle.LATS, AnatomicalMuscle.TRAPS,
            AnatomicalMuscle.REAR_DELT, AnatomicalMuscle.BICEPS, AnatomicalMuscle.FOREARMS
        )
        val legsMuscles = listOf(
            AnatomicalMuscle.QUADS, AnatomicalMuscle.HAMSTRINGS,
            AnatomicalMuscle.GLUTES, AnatomicalMuscle.CALVES, AnatomicalMuscle.ABS
        )
        val upperMuscles = listOf(
            AnatomicalMuscle.MID_CHEST, AnatomicalMuscle.LATS,
            AnatomicalMuscle.SIDE_DELT, AnatomicalMuscle.BICEPS, AnatomicalMuscle.TRICEPS
        )
        val lowerMuscles = listOf(
            AnatomicalMuscle.QUADS, AnatomicalMuscle.HAMSTRINGS,
            AnatomicalMuscle.GLUTES, AnatomicalMuscle.ABS, AnatomicalMuscle.OBLIQUES
        )

        fun avgFatigue(muscles: List<AnatomicalMuscle>): Float =
            muscles.map { fatigueMap[it] ?: 0f }.average().toFloat()

        val candidates = listOf(
            Triple("Push", pushMuscles, listOf(
                "chest_barbell_bench", "chest_incline_db_press", "sh_seated_db_press",
                "sh_lateral_raise", "arms_tricep_pushdown"
            )),
            Triple("Pull", pullMuscles, listOf(
                "back_weighted_pullup", "back_barbell_row", "back_seated_cable_row",
                "sh_face_pull", "arms_ez_bar_curl"
            )),
            Triple("Legs", legsMuscles, listOf(
                "legs_barbell_squat", "legs_romanian_deadlift", "legs_bulgarian_split_squat",
                "legs_seated_leg_curl", "legs_standing_calf_raise"
            )),
            Triple("Upper", upperMuscles, listOf(
                "chest_incline_db_press", "back_lat_pulldown", "sh_overhead_press",
                "arms_ez_bar_curl", "arms_overhead_tricep_ext"
            )),
            Triple("Lower", lowerMuscles, listOf(
                "legs_barbell_squat", "legs_hip_thrust", "legs_seated_leg_curl",
                "core_hanging_leg_raise", "core_cable_woodchop"
            ))
        )

        val chosen = candidates.minByOrNull { avgFatigue(it.second) } ?: candidates.first()
        val chosenExercises = chosen.third.mapNotNull { TrainCatalog36.byId(it) }
        val recoveryPct = ((1f - avgFatigue(chosen.second)) * 100f).roundToInt().coerceIn(0, 100)

        return AutoSplitRecommendation(
            splitType = chosen.first,
            title = "${chosen.first} Power & Hypertrophy",
            subtitle = "$recoveryPct% recovered · ${chosenExercises.size} movements · Auto-matched to readiness",
            recoveredMuscles = chosen.second,
            exercises = chosenExercises,
            estimatedMinutes = (chosenExercises.size * 9).coerceIn(30, 65)
        )
    }
}

object MetCalorieCalculator {
    /** MET * BodyWeight(kg) * ActiveHours */
    fun calculateSessionCalories(
        averageMet: Double,
        bodyWeightKg: Double,
        durationMinutes: Int
    ): Int {
        val safeMet = averageMet.coerceIn(3.0, 11.0)
        val safeWeight = bodyWeightKg.coerceIn(35.0, 200.0)
        val hours = (durationMinutes.coerceAtLeast(1)) / 60.0
        return (safeMet * safeWeight * hours).roundToInt().coerceAtLeast(15)
    }
}
