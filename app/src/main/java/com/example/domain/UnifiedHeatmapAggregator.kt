package com.example.domain

import com.example.data.DateUtils
import com.example.data.DomainLogic
import com.example.data.FoodLog
import com.example.data.Habit
import com.example.data.NutritionGoal
import com.example.data.TrainingProfile
import com.example.data.WorkoutLog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Unified 3-in-1 daily discipline snapshot across Train + Fuel + Charya.
 */
data class DailyDisciplineDay(
    val dateKey: String,
    val displayDate: String,
    val isToday: Boolean,
    val isRestDay: Boolean,
    val trainDone: Boolean,
    val fuelDone: Boolean,
    val charyaDone: Boolean,
    val workoutSets: Int,
    val caloriesBurnedLabel: String,
    val proteinGrams: Int,
    val proteinTargetGrams: Int,
    val caloriesConsumed: Int,
    val calorieTarget: Int,
    val habitsDone: Int,
    val habitsScheduled: Int,
    /** 0f = empty, ~0.30f = 1 pillar, ~0.65f = 2 pillars, 1.0f = 100% full discipline glow. */
    val completionFraction: Float
) {
    val isFullGlow: Boolean get() = completionFraction >= 0.99f
    val pillarsCompletedCount: Int get() = listOf(trainDone, fuelDone, charyaDone).count { it }
    val completionPercent: Int get() = (completionFraction * 100f).toInt().coerceIn(0, 100)
}

/**
 * Aggregates Train + Fuel + Charya into a single 4-month (119-day = 17 weeks x 7 days)
 * Unified Discipline Heatmap using Rest-Day Smart Weighting:
 * - On Training Days: Train + Fuel + Charya = 100% full theme glow (33.3% each).
 * - On Rest Days: Fuel + Charya = 100% full theme glow (50% each); training on a rest day still counts as a bonus!
 * - Fuel Hit Rule: Protein >= 80% of target OR calories within 80%-115% of daily calorie goal.
 */
object UnifiedHeatmapAggregator {

    fun buildFourMonthGrid(
        workouts: List<WorkoutLog>,
        foodLogs: List<FoodLog>,
        nutritionGoal: NutritionGoal?,
        habits: List<Habit>,
        trainingProfile: TrainingProfile,
        todayCal: Calendar = DateUtils.todayCalendar(),
        daysCount: Int = 119 // 17 weeks x 7 days (~4 months)
    ): List<DailyDisciplineDay> {
        val todayKey = DateUtils.localDateKey(todayCal)
        val displayFmt = SimpleDateFormat("EEE, MMM d", Locale.US)

        val workoutsByDate = workouts.groupBy { it.date }
        val foodByDate = foodLogs.groupBy { it.date }

        val proteinTarget = (nutritionGoal?.targetProtein ?: 150).coerceAtLeast(40)
        val calorieTarget = (nutritionGoal?.targetCalories ?: 2200).coerceAtLeast(1000)

        // Determine scheduled rest days from trainingProfile.daysPerWeek (e.g. 4 days/wk -> Wed & Sun rest)
        val daysPerWeek = trainingProfile.daysPerWeek.coerceIn(2, 7)
        val restDaysJs: Set<Int> = when (daysPerWeek) {
            7 -> emptySet()
            6 -> setOf(0) // Sun
            5 -> setOf(0, 4) // Sun, Thu
            4 -> setOf(0, 3, 6) // Sun, Wed, Sat
            3 -> setOf(0, 2, 4, 6) // Sun, Tue, Thu, Sat
            else -> setOf(0, 2, 3, 5, 6)
        }

        return ((daysCount - 1) downTo 0).map { daysAgo ->
            val cal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val key = DateUtils.localDateKey(cal)
            val dowJs = DateUtils.dayOfWeekJs(cal)

            val dayWorkouts = workoutsByDate[key].orEmpty()
            val trainDone = dayWorkouts.isNotEmpty()
            val workoutSets = dayWorkouts.sumOf { it.sets.coerceAtLeast(1) }

            val dayFoods = foodByDate[key].orEmpty()
            val proteinGrams = dayFoods.sumOf { it.protein }
            val caloriesConsumed = dayFoods.sumOf { it.calories }
            val proteinHit = proteinGrams >= (proteinTarget * 0.80).toInt()
            val calorieWindowHit = caloriesConsumed in (calorieTarget * 0.80).toInt()..(calorieTarget * 1.15).toInt()
            val fuelDone = dayFoods.isNotEmpty() && (proteinHit || calorieWindowHit)

            val scheduledHabits = habits.filter {
                DomainLogic.isScheduledToday(it.schedule, dowJs, includeWeekly = false)
            }
            val habitsDone = if (scheduledHabits.isNotEmpty()) {
                scheduledHabits.count { key in it.completions }
            } else {
                habits.count { key in it.completions }
            }
            val habitsScheduled = scheduledHabits.size.coerceAtLeast(if (habitsDone > 0) habitsDone else habits.size)
            val charyaDone = if (scheduledHabits.isNotEmpty()) {
                habitsDone >= scheduledHabits.size
            } else {
                habitsDone > 0
            }

            // Smart rest-day weighting: if scheduled rest day and no workout logged, Fuel + Charya = 100%
            val isRestDay = (dowJs in restDaysJs) && !trainDone
            val completionFraction = if (isRestDay) {
                val hits = listOf(fuelDone, charyaDone).count { it }
                when (hits) {
                    2 -> 1.0f
                    1 -> 0.50f
                    else -> 0f
                }
            } else {
                val hits = listOf(trainDone, fuelDone, charyaDone).count { it }
                when (hits) {
                    3 -> 1.0f
                    2 -> 0.66f
                    1 -> 0.33f
                    else -> 0f
                }
            }

            DailyDisciplineDay(
                dateKey = key,
                displayDate = displayFmt.format(cal.time),
                isToday = key == todayKey,
                isRestDay = isRestDay,
                trainDone = trainDone,
                fuelDone = fuelDone,
                charyaDone = charyaDone,
                workoutSets = workoutSets,
                caloriesBurnedLabel = if (trainDone) "${dayWorkouts.sumOf { it.caloriesBurned }.coerceAtLeast(workoutSets * 18)} kcal" else "—",
                proteinGrams = proteinGrams,
                proteinTargetGrams = proteinTarget,
                caloriesConsumed = caloriesConsumed,
                calorieTarget = calorieTarget,
                habitsDone = habitsDone,
                habitsScheduled = habitsScheduled,
                completionFraction = completionFraction
            )
        }
    }

    /** Extracts the last 28 days normalized 0f..1f for the 4-row mini heatmap on VeeryaStoryShareScreen. */
    fun last28DayIntensityLevels(days: List<DailyDisciplineDay>): List<Float> {
        val slice = days.takeLast(28).map { it.completionFraction }
        return if (slice.size >= 28) slice else List(28 - slice.size) { 0f } + slice
    }

    /** Current consecutive days where at least 1 pillar was completed (or full 100% streak). */
    fun activeDisciplineStreak(days: List<DailyDisciplineDay>): Int {
        if (days.isEmpty()) return 0
        var streak = 0
        val reversed = days.asReversed()
        // Allow today to still be in progress without breaking yesterday's streak
        val startIdx = if (reversed.first().completionFraction <= 0f) 1 else 0
        for (i in startIdx until reversed.size) {
            if (reversed[i].completionFraction > 0f) streak++ else break
        }
        return streak
    }
}
