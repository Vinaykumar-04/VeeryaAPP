package com.example.domain

import kotlin.math.abs
import kotlin.math.roundToInt

data class WeightMilestoneEvent(
    val exerciseName: String,
    val weightKg: Double,
    val milestoneKg: Int?,
    val isAllTimePr: Boolean,
    val badgeLabel: String,
    val completionLine: String
)

/**
 * Lightweight PR & plate-milestone detector for non-warmup working sets.
 * Recognizes 60, 80, 100, 120, 140 kg milestones and new session/all-time PRs.
 */
object MilestoneDetector {

    val MILESTONE_WEIGHTS_KG = listOf(60, 80, 100, 120, 140)

    fun evaluateWorkingSet(
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        isWarmUp: Boolean,
        previousBestWeightKg: Double,
        weightUnit: String = "kg"
    ): WeightMilestoneEvent? {
        if (isWarmUp || reps <= 0 || weightKg <= 0.0) return null

        val hitMilestone = MILESTONE_WEIGHTS_KG
            .filter { weightKg >= it - 0.05 && previousBestWeightKg < it - 0.05 }
            .maxOrNull()

        val exactMilestone = MILESTONE_WEIGHTS_KG
            .firstOrNull { abs(weightKg - it) < 0.25 }

        val isPr = previousBestWeightKg > 0.0 && weightKg > previousBestWeightKg + 0.05

        val resolvedMilestone = hitMilestone ?: exactMilestone?.takeIf { previousBestWeightKg <= 0.0 }
        if (resolvedMilestone == null && !isPr) return null

        val displayWeight = if (weightUnit.equals("lbs", ignoreCase = true)) {
            "${(weightKg * 2.20462).roundToInt()} lbs"
        } else {
            val clean = if (weightKg % 1.0 == 0.0) weightKg.toInt().toString() else String.format("%.1f", weightKg)
            "$clean kg"
        }

        val badge = when {
            resolvedMilestone != null && isPr -> "${resolvedMilestone} KG · NEW PR"
            resolvedMilestone != null -> "${resolvedMilestone} KG MILESTONE"
            else -> "NEW PR · $displayWeight"
        }
        val line = when {
            resolvedMilestone != null -> "$exerciseName crossed ${resolvedMilestone} kg. Earned, not wished."
            else -> "New personal record on $exerciseName ($displayWeight)."
        }

        return WeightMilestoneEvent(
            exerciseName = exerciseName,
            weightKg = weightKg,
            milestoneKg = resolvedMilestone,
            isAllTimePr = isPr,
            badgeLabel = badge,
            completionLine = line
        )
    }
}
