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

data class SetMilestoneCelebration(
    val milestoneKg: Int? = null,
    val isPr: Boolean = false,
    val isAllTimePr: Boolean = false,
    val exerciseName: String,
    val badgeLabel: String,
    val detailLine: String
)

data class MuscleReadinessSnapshot(
    val muscle: AnatomicalMuscle,
    val freshnessPercent: Int,
    val fatigue: Float,
    val recoveryHoursRemaining: Int,
    val weeklyWorkingSets: Int,
    val weeklyTargetSets: Int = 16,
    val trainedToday: Boolean = false,
    val primaryToday: Boolean = false,
    val involvementPercent: Int = 0
) {
    /**
     * Normalized 0f..1f anatomical heat intensity:
     * - 0.00f..0.18f = Fresh / Available tomorrow (Green)
     * - 0.19f..0.78f = Secondary synergist involvement or recovering stage (Red <-> Green gradient)
     * - 0.79f..1.00f = Primary muscle trained today / high load (Red)
     */
    val heatIntensity: Float
        get() = when {
            primaryToday -> (0.86f + (involvementPercent / 100f) * 0.14f).coerceIn(0.86f, 1f)
            trainedToday -> (involvementPercent / 100f).coerceIn(0.30f, 0.76f)
            else -> fatigue.coerceIn(0f, 1f)
        }

    val readinessTier: String
        get() = when {
            primaryToday -> "Trained Today · Primary ($involvementPercent%)"
            trainedToday -> "Secondary Today · $involvementPercent% Load"
            freshnessPercent >= 80 -> "Available Tomorrow"
            freshnessPercent >= 45 -> "Recovering · $freshnessPercent%"
            else -> "Fatigued · Recovering"
        }
}

/**
 * Pure domain engine powering:
 * - Normalized kg <-> 0.5-rounded lbs conversions (1 kg = 2.20462 lbs)
 * - Strict 3-6 working set bounds & Set 1 Warm-Up (W) exclusion from 1RM PR & progression math
 * - Smart progression increments (2.5kg/5lbs compounds, 1.25kg/2.5lbs isolations)
 * - Estimated 1RM & real-time NEW PR detection
 * - Double-progression auto-target calculator
 * - Activity-level calibrated 48-72h anatomical fatigue, weekly sets (X / 16) & recovery-aware Auto-Split
 */
object ProgressionEngine {

    const val KG_TO_LBS = 2.20462
    const val MIN_WORKING_SETS = 3
    const val MIN_SECONDARY_SETS = 2
    const val MAX_WORKING_SETS = 6
    const val WEEKLY_TARGET_SETS = 16
    const val MIN_SETS_LOCK_MESSAGE = "Min 3 working sets for stimulus"
    const val MIN_SECONDARY_SETS_LOCK_MESSAGE = "Min 2 working sets for lighter muscle"

    fun clampSetCount(sets: Int): Int = sets.coerceIn(MIN_WORKING_SETS, MAX_WORKING_SETS)

    fun minSetsForRole(isPrimaryMuscle: Boolean): Int =
        if (isPrimaryMuscle) MIN_WORKING_SETS else MIN_SECONDARY_SETS

    fun clampSetCountForRole(sets: Int, isPrimaryMuscle: Boolean): Int =
        sets.coerceIn(minSetsForRole(isPrimaryMuscle), MAX_WORKING_SETS)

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

    val NOTABLE_WEIGHT_MILESTONES_KG = listOf(140, 120, 100, 80, 60)

    fun isNewPersonalRecord(
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        history: List<WorkoutLog>,
        sessionPriorBest1RmKg: Double = 0.0,
        isWarmUp: Boolean = false
    ): Boolean {
        if (isWarmUp || weightKg <= 0.0 || reps <= 0) return false
        val current1Rm = estimatedOneRepMaxKg(weightKg, reps)
        val historical = historicalBestOneRepMaxKg(exerciseName, history)
        val baseline = maxOf(historical, sessionPriorBest1RmKg)
        if (baseline <= 0.0) return false
        return current1Rm > baseline + 0.15
    }

    /**
     * Detects when a non-warmup working set hits or clears a notable weight milestone
     * (60kg, 80kg, 100kg, 120kg, 140kg) with tolerance for kg <-> lbs conversion rounding.
     */
    fun detectWeightMilestoneKg(
        weightKg: Double,
        isWarmUp: Boolean = false,
        priorBestWeightKg: Double = 0.0
    ): Int? {
        if (isWarmUp || !weightKg.isFinite() || weightKg <= 0.0) return null
        val exactHit = NOTABLE_WEIGHT_MILESTONES_KG.firstOrNull { milestone ->
            kotlin.math.abs(weightKg - milestone.toDouble()) <= 0.30
        }
        if (exactHit != null) return exactHit
        return NOTABLE_WEIGHT_MILESTONES_KG.firstOrNull { milestone ->
            val threshold = milestone.toDouble() - 0.15
            weightKg >= threshold && priorBestWeightKg < threshold
        }
    }

    /**
     * Evaluates a completed working set for notable weight milestones or session/all-time PRs.
     * Warm-up sets (isWarmUp = true) always return null.
     */
    fun detectSetMilestoneCelebration(
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        history: List<WorkoutLog>,
        sessionPriorBest1RmKg: Double = 0.0,
        sessionPriorBestWeightKg: Double = 0.0,
        isWarmUp: Boolean = false,
        weightUnit: String = "kg"
    ): SetMilestoneCelebration? {
        if (isWarmUp || reps <= 0) return null
        val norm = exerciseName.trim().lowercase(Locale.US)
        val historical1Rm = historicalBestOneRepMaxKg(exerciseName, history)
        val historicalMaxWeight = history
            .filter { it.exercise.trim().lowercase(Locale.US) == norm && it.weight > 0.0 }
            .maxOfOrNull { it.weight }
            ?: 0.0
        val current1Rm = estimatedOneRepMaxKg(weightKg, reps)
        val isPr = isNewPersonalRecord(
            exerciseName = exerciseName,
            weightKg = weightKg,
            reps = reps,
            history = history,
            sessionPriorBest1RmKg = sessionPriorBest1RmKg,
            isWarmUp = false
        )
        val isAllTimePr = isPr && historical1Rm > 0.0 && current1Rm > historical1Rm + 0.15
        val milestoneKg = detectWeightMilestoneKg(
            weightKg = weightKg,
            isWarmUp = false,
            priorBestWeightKg = maxOf(historicalMaxWeight, sessionPriorBestWeightKg)
        )
        if (milestoneKg == null && !isPr) return null

        val prLabel = if (isAllTimePr) "ALL-TIME PR" else "SESSION PR"
        val badgeLabel = when {
            milestoneKg != null && isPr -> "${milestoneKg} KG · $prLabel"
            milestoneKg != null -> "${milestoneKg} KG MILESTONE"
            else -> prLabel
        }
        val wtText = if (weightKg > 0.0) formatWeight(weightKg, weightUnit) else "BW"
        val detailLine = when {
            milestoneKg != null && isPr -> "$exerciseName · $wtText × $reps"
            milestoneKg != null -> "$exerciseName · ${milestoneKg} kg club"
            else -> "$exerciseName · $wtText × $reps"
        }
        return SetMilestoneCelebration(
            milestoneKg = milestoneKg,
            isPr = isPr,
            isAllTimePr = isAllTimePr,
            exerciseName = exerciseName,
            badgeLabel = badgeLabel,
            detailLine = detailLine
        )
    }

    /**
     * Produces an optional theme-accented milestone pill label and a sharp, earned
     * congratulatory line for [SessionCompleteScreen].
     */
    fun buildSessionCongratulatorySummary(
        prCount: Int,
        prExerciseNames: List<String>,
        milestoneWeightsKg: List<Int>,
        totalWorkingSets: Int,
        totalVolumeKg: Double
    ): Pair<String?, String> {
        val peakMilestone = milestoneWeightsKg.maxOrNull()
        val pillLabel = when {
            peakMilestone != null && prCount > 0 ->
                "${peakMilestone} KG MILESTONE · $prCount ${if (prCount == 1) "PR" else "PRs"}"
            peakMilestone != null -> "${peakMilestone} KG CLUB"
            prCount > 0 -> "$prCount NEW ${if (prCount == 1) "PR" else "PRs"}"
            else -> null
        }
        val firstPr = prExerciseNames.firstOrNull()?.take(28)
        val earnedLine = when {
            peakMilestone != null && peakMilestone >= 140 && prCount > 0 ->
                "${peakMilestone} kg+ working iron and $prCount ${if (prCount == 1) "PR" else "PRs"}. Serious strength receipts."
            peakMilestone != null && prCount > 0 ->
                "${peakMilestone} kg cleared${firstPr?.let { " with a $it PR" } ?: ""}. Earned every gram."
            peakMilestone != null ->
                "${peakMilestone} kg working set logged cleanly. Heavy iron, zero shortcuts."
            prCount >= 2 ->
                "$prCount new PRs locked in today. Progressive overload is doing its job."
            prCount == 1 ->
                "New PR on ${firstPr ?: "today's lift"}. Quiet execution beats loud plans."
            totalWorkingSets >= 10 && totalVolumeKg > 0.0 ->
                "$totalWorkingSets working sets banked cleanly. Consistency compounds fastest."
            totalWorkingSets > 0 ->
                "Clean stimulus logged — feed recovery and come back sharper."
            else ->
                "Session logged. Every rep in the ledger counts."
        }
        return pillLabel to earnedLine
    }

    /**
     * Double-progression auto-target:
     * Queries the user's most recent log for this exact exercise. If they hit maxReps last time,
     * recommends a weight bump (+2.5kg/+5lbs compounds, +1.25kg/+2.5lbs isolations); otherwise +1 rep.
     * Warm-up sets are never used as progression inputs.
     */
    fun computeDoubleProgressionTarget(
        exercise: CuratedExercise,
        displayName: String,
        history: List<WorkoutLog>,
        unit: String,
        completedWorkingSets: List<com.example.data.ActiveSetLogDraft> = emptyList()
    ): ProgressionTarget {
        val latestWorkingSet = completedWorkingSets
            .filter { it.completed && !it.isWarmUp && it.reps > 0 }
            .maxByOrNull { it.weightKg * (1.0 + it.reps / 30.0) }

        val norm = displayName.trim().lowercase(Locale.US)
        val lastLog = history
            .filter { it.exercise.trim().lowercase(Locale.US) == norm }
            .maxByOrNull { it.date }

        val referenceWeight = latestWorkingSet?.weightKg ?: lastLog?.weight
        val referenceReps = latestWorkingSet?.reps ?: lastLog?.reps

        if (referenceWeight == null || referenceReps == null) {
            return ProgressionTarget(
                chipLabel = "BASE: ${exercise.repRangeLabel} REPS",
                suggestedWeightKg = exercise.defaultWeightKg,
                suggestedReps = exercise.minReps,
                isWeightBump = false
            )
        }

        val lastWeight = referenceWeight.coerceAtLeast(0.0)
        val lastReps = referenceReps.coerceAtLeast(1)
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

    fun activityRecoveryMultiplier(activityLevelKey: String): Float = when (activityLevelKey) {
        "desk_warrior" -> 0.92f
        "lightly_active" -> 1.00f
        "moderately_active" -> 1.06f
        "high_output" -> 1.12f
        else -> 1.00f
    }

    fun activityMetMultiplier(activityLevelKey: String): Double = when (activityLevelKey) {
        "desk_warrior" -> 1.00
        "lightly_active" -> 1.04
        "moderately_active" -> 1.08
        "high_output" -> 1.14
        else -> 1.00
    }

    /**
     * Computes 0f..1f fatigue across all 16 anatomical muscles over a 72-hour window,
     * calibrated by the user's Daily Activity Level.
     * 1.0 = trained today (fatigued), ~0.6 = trained yesterday, ~0.3 = 2 days ago, 0.0 = fully recovered.
     */
    fun compute72HourMuscleFatigue(
        workouts: List<WorkoutLog>,
        todayCal: Calendar = DateUtils.todayCalendar(),
        activityLevelKey: String = "moderately_active"
    ): Map<AnatomicalMuscle, Float> {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStart = (todayCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val recoverySpeed = activityRecoveryMultiplier(activityLevelKey)
        val fatigue = mutableMapOf<AnatomicalMuscle, Float>()
        workouts.forEach { log ->
            val logDateMs = runCatching { parser.parse(log.date)?.time }.getOrNull() ?: return@forEach
            val daysAgo = ((todayStart - logDateMs) / 86_400_000L).toInt()
            if (daysAgo !in 0..2) return@forEach

            val baseRecency = when (daysAgo) {
                0 -> 1.0f
                1 -> (0.62f / recoverySpeed).coerceIn(0.42f, 0.78f)
                else -> (0.30f / recoverySpeed).coerceIn(0.16f, 0.42f)
            }
            val matched = TrainCatalog36.findByName(log.exercise)
            if (matched != null) {
                val primaryBump = (0.35f + (log.sets.coerceAtLeast(1) * 0.14f)).coerceAtMost(1f) * baseRecency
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
     * Computes full 16-muscle readiness snapshots including Freshness %, Recovery Countdown (hours),
     * and rolling 7-day Weekly Working Sets (X / 16).
     */
    fun computeMuscleReadinessSnapshots(
        workouts: List<WorkoutLog>,
        todayCal: Calendar = DateUtils.todayCalendar(),
        activityLevelKey: String = "moderately_active"
    ): Map<AnatomicalMuscle, MuscleReadinessSnapshot> {
        val fatigueMap = compute72HourMuscleFatigue(workouts, todayCal, activityLevelKey)
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStart = (todayCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val weeklySets = mutableMapOf<AnatomicalMuscle, Double>()
        val primaryTodaySet = mutableSetOf<AnatomicalMuscle>()
        val trainedTodaySet = mutableSetOf<AnatomicalMuscle>()
        val todayInvolvement = mutableMapOf<AnatomicalMuscle, Float>()

        workouts.forEach { log ->
            val logDateMs = runCatching { parser.parse(log.date)?.time }.getOrNull() ?: return@forEach
            val daysAgo = ((todayStart - logDateMs) / 86_400_000L).toInt()
            if (daysAgo !in 0..6) return@forEach
            val matched = TrainCatalog36.findByName(log.exercise) ?: return@forEach
            val sets = log.sets.coerceAtLeast(1).toDouble()
            weeklySets[matched.primaryMuscle] = (weeklySets[matched.primaryMuscle] ?: 0.0) + sets
            matched.secondaryMuscles.forEach { sec ->
                weeklySets[sec] = (weeklySets[sec] ?: 0.0) + (sets * 0.5)
            }
            if (daysAgo == 0) {
                primaryTodaySet += matched.primaryMuscle
                trainedTodaySet += matched.primaryMuscle
                val primaryInv = (0.78f + (log.sets.coerceAtLeast(1) * 0.055f)).coerceIn(0.80f, 1.0f)
                todayInvolvement[matched.primaryMuscle] = maxOf(
                    todayInvolvement[matched.primaryMuscle] ?: 0f,
                    primaryInv
                )
                matched.secondaryMuscles.forEach { sec ->
                    trainedTodaySet += sec
                    val secInv = (0.30f + (log.sets.coerceAtLeast(1) * 0.07f)).coerceIn(0.35f, 0.68f)
                    todayInvolvement[sec] = maxOf(todayInvolvement[sec] ?: 0f, secInv)
                }
            }
        }

        return AnatomicalMuscle.entries.associateWith { muscle ->
            val f = (fatigueMap[muscle] ?: 0f).coerceIn(0f, 1f)
            val freshness = ((1f - f) * 100f).roundToInt().coerceIn(0, 100)
            val recoveryHours = if (f <= 0.05f) 0 else (f * 60f).roundToInt().coerceIn(6, 72)
            val isTrainedToday = muscle in trainedTodaySet
            val isPrimaryToday = muscle in primaryTodaySet
            val invPct = if (isTrainedToday) {
                ((todayInvolvement[muscle] ?: f) * 100f).roundToInt().coerceIn(1, 100)
            } else {
                (f * 100f).roundToInt().coerceIn(0, 100)
            }
            MuscleReadinessSnapshot(
                muscle = muscle,
                freshnessPercent = freshness,
                fatigue = f,
                recoveryHoursRemaining = recoveryHours,
                weeklyWorkingSets = (weeklySets[muscle] ?: 0.0).roundToInt().coerceAtLeast(0),
                weeklyTargetSets = WEEKLY_TARGET_SETS,
                trainedToday = isTrainedToday,
                primaryToday = isPrimaryToday,
                involvementPercent = invPct
            )
        }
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
        val statusWord = if (recoveryPct >= 80) "Ready" else if (recoveryPct >= 50) "Primed" else "Light"

        return AutoSplitRecommendation(
            splitType = chosen.first,
            title = "${chosen.first} Power & Hypertrophy",
            subtitle = "$recoveryPct% recovered · ${chosenExercises.size} movements · $statusWord",
            recoveredMuscles = chosen.second,
            exercises = chosenExercises,
            estimatedMinutes = (chosenExercises.size * 9).coerceIn(30, 65)
        )
    }
}

object MetCalorieCalculator {
    /** MET * ActivityMultiplier * BodyWeight(kg) * ActiveHours */
    fun calculateSessionCalories(
        averageMet: Double,
        bodyWeightKg: Double,
        durationMinutes: Int,
        activityLevelKey: String = "moderately_active"
    ): Int {
        val metBoost = ProgressionEngine.activityMetMultiplier(activityLevelKey)
        val safeMet = (averageMet * metBoost).coerceIn(3.0, 12.5)
        val safeWeight = bodyWeightKg.coerceIn(35.0, 200.0)
        val hours = (durationMinutes.coerceAtLeast(1)) / 60.0
        return (safeMet * safeWeight * hours).roundToInt().coerceAtLeast(15)
    }
}
