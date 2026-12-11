package com.example.data

import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt

object DomainLogic {

    fun isScheduledToday(
        schedule: HabitSchedule,
        dayOfWeekJs: Int,
        includeWeekly: Boolean = false
    ): Boolean {
        return when (schedule.type) {
            HabitSchedule.TYPE_DAILY -> true
            HabitSchedule.TYPE_SELECTED_DAYS -> schedule.safeDays.contains(dayOfWeekJs)
            HabitSchedule.TYPE_WEEKLY -> includeWeekly
            else -> true
        }
    }

    fun getWeeklyCount(habit: Habit, today: Calendar = DateUtils.todayCalendar()): Int {
        if (!habit.schedule.isWeekly) return 0
        val startKey = DateUtils.localDateKey(DateUtils.startOfWeekMonday(today))
        val endKey = DateUtils.localDateKey(today)
        return habit.completions.filter { it >= startKey && it <= endKey }.toSet().size
    }

    fun getDailyStreak(habit: Habit, today: Calendar = DateUtils.todayCalendar()): Int {
        val completed = habit.completions.toSet()
        val schedule = habit.schedule
        var cursor = today.clone() as Calendar
        var streak = 0

        val todayScheduled = isScheduledToday(schedule, DateUtils.dayOfWeekJs(today), includeWeekly = false)
        if (todayScheduled && !completed.contains(DateUtils.localDateKey(today))) {
            cursor = DateUtils.addDays(cursor, -1)
        }

        for (i in 0 until 366) {
            val scheduled = isScheduledToday(schedule, DateUtils.dayOfWeekJs(cursor), includeWeekly = false)
            if (scheduled) {
                if (completed.contains(DateUtils.localDateKey(cursor))) {
                    streak++
                } else {
                    break
                }
            }
            cursor = DateUtils.addDays(cursor, -1)
        }
        return streak
    }

    fun getWeeklyStreak(habit: Habit, today: Calendar = DateUtils.todayCalendar()): Int {
        if (!habit.schedule.isWeekly) return 0
        val target = habit.schedule.safeTarget
        val completed = habit.completions.toSet()
        var weekStart = DateUtils.startOfWeekMonday(today)
        var streak = 0

        fun countWeek(start: Calendar): Int {
            val end = DateUtils.addDays(start, 6)
            val startKey = DateUtils.localDateKey(start)
            val endKey = DateUtils.localDateKey(end)
            return completed.count { it >= startKey && it <= endKey }
        }

        if (countWeek(weekStart) >= target) {
            streak++
        }
        weekStart = DateUtils.addDays(weekStart, -7)

        for (i in 0 until 52) {
            if (countWeek(weekStart) >= target) {
                streak++
                weekStart = DateUtils.addDays(weekStart, -7)
            } else {
                break
            }
        }
        return streak
    }

    fun getScheduleLabel(habit: Habit): String {
        return when (habit.schedule.type) {
            HabitSchedule.TYPE_DAILY -> "Every day"
            HabitSchedule.TYPE_WEEKLY -> "${habit.schedule.safeTarget} times per week"
            HabitSchedule.TYPE_SELECTED_DAYS -> {
                val labels = habit.schedule.safeDays.mapNotNull { AppConstants.WEEKDAYS.getOrNull(it) }
                if (labels.isEmpty()) "No days selected" else labels.joinToString(" · ")
            }
            else -> "Every day"
        }
    }

    fun calculateNutritionTargets(
        plan: String,
        bodyWeightKg: Double,
        bodyFatPct: Double?,
        gender: String = "",
        ageYears: Int = 0,
        heightCm: Double = 0.0
    ): NutritionGoal {
        val safeWeight = bodyWeightKg.coerceIn(30.0, 250.0)
        val lbm = if (bodyFatPct != null && bodyFatPct > 0.0) {
            safeWeight * (1.0 - bodyFatPct.coerceIn(3.0, 60.0) / 100.0)
        } else {
            val defaultLeanRatio = if (gender.equals("Female", ignoreCase = true)) 0.74 else 0.80
            safeWeight * defaultLeanRatio
        }
        val bmr = if (bodyFatPct == null && ageYears in 13..100 && heightCm in 100.0..250.0) {
            val genderOffset = when {
                gender.equals("Male", ignoreCase = true) -> 5.0
                gender.equals("Female", ignoreCase = true) -> -161.0
                else -> -78.0
            }
            (10.0 * safeWeight + 6.25 * heightCm - 5.0 * ageYears + genderOffset).coerceAtLeast(1100.0)
        } else {
            370.0 + 21.6 * lbm
        }
        val tdee = (bmr * 1.45).roundToInt()

        val targetCalories: Int
        val proteinMultiplier: Double
        val fatMultiplier: Double

        when (plan) {
            "Cut" -> {
                targetCalories = (tdee * 0.85).roundToInt()
                proteinMultiplier = 2.4
                fatMultiplier = 0.7
            }
            "Bulk" -> {
                targetCalories = (tdee * 1.1).roundToInt()
                proteinMultiplier = 2.0
                fatMultiplier = 0.9
            }
            "Fat Loss" -> {
                targetCalories = (tdee * 0.75).roundToInt()
                proteinMultiplier = 2.8
                fatMultiplier = 0.6
            }
            else -> {
                targetCalories = tdee
                proteinMultiplier = 2.0
                fatMultiplier = 0.8
            }
        }

        val targetProtein = (lbm * proteinMultiplier).roundToInt()
        val targetFats = (safeWeight * fatMultiplier).roundToInt()
        val remainingCals = max(0, targetCalories - targetProtein * 4 - targetFats * 9)
        val targetCarbs = (remainingCals / 4.0).roundToInt()

        return NutritionGoal(
            plan = if (plan in AppConstants.NUTRITION_PLANS) plan else "Maintenance",
            targetCalories = targetCalories,
            targetProtein = targetProtein,
            targetCarbs = targetCarbs,
            targetFats = targetFats
        )
    }

    fun calculateOverallStreak(
        habits: List<Habit>,
        workouts: List<WorkoutLog>,
        wellnessLogs: List<WellnessLog>,
        goals: List<LearningGoal>,
        stepLog: StepLog,
        today: Calendar = DateUtils.todayCalendar()
    ): Int {
        val todayKey = DateUtils.localDateKey(today)
        val allDates = buildSet {
            workouts.forEach { add(it.date) }
            wellnessLogs.forEach { add(it.date) }
            habits.forEach { h -> h.completions.forEach { add(it) } }
            if (goals.any { it.completed }) add(todayKey)
            if (stepLog.steps > 0) add(stepLog.date)
        }

        var streak = 0
        var cursor = today.clone() as Calendar
        for (i in 0 until 365) {
            val key = DateUtils.localDateKey(cursor)
            if (allDates.contains(key)) {
                streak++
                cursor = DateUtils.addDays(cursor, -1)
            } else {
                break
            }
        }
        return streak
    }
}
