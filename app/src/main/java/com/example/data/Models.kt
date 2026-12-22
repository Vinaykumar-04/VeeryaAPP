package com.example.data

import kotlinx.serialization.Serializable

enum class ModuleName(val label: String) {
    Home("Home"),
    Charya("Charya"),
    Train("Train"),
    Wellness("Wellness"),
    Grow("Grow"),
    Nutrition("Nutrition"),
    Insights("Insights"),
    Steps("Steps"),
    Settings("Settings")
}

@Serializable
data class HabitSchedule(
    val type: String = TYPE_DAILY,
    val target: Int? = null,
    val days: List<Int>? = null // 0 = Sunday .. 6 = Saturday
) {
    val isDaily: Boolean get() = type == TYPE_DAILY
    val isWeekly: Boolean get() = type == TYPE_WEEKLY
    val isSelectedDays: Boolean get() = type == TYPE_SELECTED_DAYS
    val safeTarget: Int get() = (target ?: 3).coerceIn(1, 7)
    val safeDays: List<Int> get() = days.orEmpty().filter { it in 0..6 }.distinct().sorted()

    companion object {
        const val TYPE_DAILY = "daily"
        const val TYPE_WEEKLY = "weekly"
        const val TYPE_SELECTED_DAYS = "selected-days"

        fun daily() = HabitSchedule(type = TYPE_DAILY)
        fun weekly(target: Int) = HabitSchedule(type = TYPE_WEEKLY, target = target.coerceIn(1, 7))
        fun selectedDays(days: List<Int>) = HabitSchedule(
            type = TYPE_SELECTED_DAYS,
            days = days.filter { it in 0..6 }.distinct().sorted()
        )
    }
}

@Serializable
data class CharyaChecklistItem(
    val id: String,
    val text: String,
    val isDone: Boolean = false
)

@Serializable
data class CharyaDayPlan(
    val dayNumber: Int,
    val items: List<CharyaChecklistItem> = emptyList(),
    val isCompleted: Boolean = false,
    val completedDateKey: String? = null
)

object CharyaStarterTemplates {
    data class TemplatePreset(
        val id: String,
        val label: String,
        val day1Tasks: List<String>,
        val nextDayTasks: List<String>
    )

    val PRESETS: List<TemplatePreset> = listOf(
        TemplatePreset(
            id = "ui_design",
            label = "UI/UX Design",
            day1Tasks = listOf(
                "Learn UI basics: hierarchy, spacing & typography",
                "Study UI/UX layout & color contrast rules",
                "Practice recreating 1 clean mobile screen"
            ),
            nextDayTasks = listOf(
                "Review yesterday's screen & tighten alignment",
                "Build reusable button & card components",
                "Design 1 interactive user flow from scratch"
            )
        ),
        TemplatePreset(
            id = "coding",
            label = "Coding & Study",
            day1Tasks = listOf(
                "Review core concepts & take concise notes",
                "Write code along with 1 focused tutorial",
                "Solve 2 small practice exercises solo"
            ),
            nextDayTasks = listOf(
                "Re-implement yesterday's concept from memory",
                "Build 1 mini feature or debug edge cases",
                "Summarize key takeaways in 3 bullet points"
            )
        ),
        TemplatePreset(
            id = "fitness",
            label = "Fitness & Mobility",
            day1Tasks = listOf(
                "5-minute joint mobility warm-up",
                "Complete main movement session with clean form",
                "5-minute cooldown stretch & hydration check"
            ),
            nextDayTasks = listOf(
                "Dynamic warm-up & posture check",
                "Progress reps, tempo, or load from Day 1",
                "Log recovery & mobility cooldown"
            )
        ),
        TemplatePreset(
            id = "reading",
            label = "Reading & Focus",
            day1Tasks = listOf(
                "Silence notifications & set focus timer",
                "Read 15 focused pages without distractions",
                "Write down 2 actionable takeaways"
            ),
            nextDayTasks = listOf(
                "Review yesterday's 2 takeaways",
                "Read the next chapter during focus block",
                "Apply 1 idea in today's routine"
            )
        ),
        TemplatePreset(
            id = "discipline",
            label = "Daily Discipline",
            day1Tasks = listOf(
                "Prepare workspace & remove distractions",
                "Complete 1 uninterrupted deep focus block",
                "Review progress & check off completion"
            ),
            nextDayTasks = listOf(
                "Lock in your focus environment early",
                "Push 10% deeper on today's key milestone",
                "Reflect & prepare tomorrow's checklist"
            )
        )
    )

    fun suggestFor(title: String, category: String, dayNumber: Int = 1): List<String> {
        val text = "${title.lowercase()} ${category.lowercase()}"
        val preset = when {
            text.contains("ui") || text.contains("ux") || text.contains("design") || text.contains("figma") ->
                PRESETS[0]
            text.contains("code") || text.contains("dev") || text.contains("python") || text.contains("kotlin") || text.contains("program") || text.contains("study") ->
                PRESETS[1]
            text.contains("fit") || text.contains("gym") || text.contains("run") || text.contains("workout") || text.contains("yoga") ->
                PRESETS[2]
            text.contains("read") || text.contains("book") || text.contains("learn") ->
                PRESETS[3]
            else -> PRESETS[4]
        }
        return if (dayNumber <= 1) preset.day1Tasks else preset.nextDayTasks
    }
}

@Serializable
data class Habit(
    val id: String,
    val title: String,
    val category: String = "Daily Discipline",
    val schedule: HabitSchedule = HabitSchedule.daily(),
    val completions: List<String> = emptyList(), // YYYY-MM-DD
    val windowMonths: Int = 4, // 4 = Last 4 months, 2 = Last 2 months, 1 = Current month
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val targetDays: Int = 30,
    val dailyFocusMinutes: Int = 30,
    val completionPlan: String = "",
    val currentUnlockedDay: Int = 1,
    val dayPlans: List<CharyaDayPlan> = emptyList()
) {
    val safeWindowMonths: Int
        get() = when (windowMonths) {
            1, 2, 4 -> windowMonths
            else -> 4
        }

    val safeTargetDays: Int
        get() = targetDays.coerceIn(1, 365)

    val safeDailyFocusMinutes: Int
        get() = dailyFocusMinutes.coerceIn(5, 240)

    val safeUnlockedDay: Int
        get() = currentUnlockedDay.coerceIn(1, safeTargetDays.coerceAtLeast(1))

    val windowSubtitle: String
        get() = when (safeWindowMonths) {
            1 -> "Current month"
            2 -> "Last 2 months"
            else -> "Last 4 months"
        }

    fun planForDay(dayNumber: Int): CharyaDayPlan {
        return dayPlans.firstOrNull { it.dayNumber == dayNumber }
            ?: CharyaDayPlan(dayNumber = dayNumber)
    }

    val completedBlueprintDaysCount: Int
        get() = dayPlans.count { it.isCompleted }

    val latestCompletedDayPlan: CharyaDayPlan?
        get() = dayPlans.filter { it.isCompleted }.maxByOrNull { it.dayNumber }

    fun hasCompletedAnyDayToday(todayKey: String = DateUtils.localDateKey()): Boolean {
        return dayPlans.any { it.isCompleted && it.completedDateKey == todayKey }
    }

    /**
     * Strict 1-day-per-calendar-day timeline:
     * Completing Day N today keeps the unlocked day capped at N until local midnight passes
     * (todayKey > completedDateKey), after which Day N+1 automatically unlocks.
     */
    fun effectiveUnlockedDay(todayKey: String = DateUtils.localDateKey()): Int {
        val latestCompleted = latestCompletedDayPlan
        if (latestCompleted != null) {
            val completedDate = latestCompleted.completedDateKey
            val completedOnOrAfterToday = completedDate != null && completedDate >= todayKey
            val computed = if (completedOnOrAfterToday) {
                latestCompleted.dayNumber
            } else {
                latestCompleted.dayNumber + 1
            }
            return computed.coerceIn(1, safeTargetDays)
        }
        return safeUnlockedDay.coerceIn(1, safeTargetDays)
    }

    /**
     * True when Day N+1 is tomorrow's preview day (Day N was already completed today).
     * Users may view and plan tasks for this day, but cannot check off or complete it until tomorrow.
     */
    fun isDayLockedUntilTomorrow(
        dayNumber: Int,
        todayKey: String = DateUtils.localDateKey()
    ): Boolean {
        val latest = latestCompletedDayPlan ?: return false
        val completedTodayOrFuture = latest.completedDateKey != null && latest.completedDateKey >= todayKey
        return completedTodayOrFuture &&
            dayNumber == latest.dayNumber + 1 &&
            dayNumber <= safeTargetDays
    }

    fun canCompleteDay(
        dayNumber: Int,
        todayKey: String = DateUtils.localDateKey()
    ): Boolean {
        if (dayNumber !in 1..safeTargetDays) return false
        if (planForDay(dayNumber).isCompleted) return false
        if (hasCompletedAnyDayToday(todayKey)) return false
        return dayNumber <= effectiveUnlockedDay(todayKey)
    }
}

object WorkoutConstraints {
    const val MIN_SETS_PER_EXERCISE = 1
    const val MAX_SETS_PER_EXERCISE = 5
    const val DEFAULT_RECOMMENDED_SETS = 3
    const val DEFAULT_BODY_WEIGHT_KG = 61.0
    const val MIN_BODY_WEIGHT_KG = 30.0
    const val MAX_BODY_WEIGHT_KG = 250.0
}

object WorkoutActivityCategory {
    const val STRENGTH = "Strength"
    const val CARDIO_HIIT = "Cardio / HIIT"
    const val SPORTS_CUSTOM = "Sports / Custom"

    val ALL = listOf(STRENGTH, CARDIO_HIIT, SPORTS_CUSTOM)

    fun metFor(category: String, discipline: String = ""): Double = when (category) {
        CARDIO_HIIT -> 8.5
        SPORTS_CUSTOM -> 6.5
        else -> when (discipline) {
            TrainingDiscipline.STRENGTH -> 6.0
            TrainingDiscipline.CALISTHENICS -> 5.8
            else -> 5.5
        }
    }
}

@Serializable
data class WorkoutLog(
    val id: String,
    val date: String,
    val exercise: String,
    val sets: Int,
    val reps: Int,
    val weight: Double = 0.0,
    val discipline: String = "",
    val holdSeconds: Int = 0,
    val durationMinutes: Int = 0,
    val activityCategory: String = WorkoutActivityCategory.STRENGTH,
    val caloriesBurned: Int = 0
)

data class WorkoutSessionSummaryData(
    val sessionTitle: String,
    val totalCaloriesBurned: Int,
    val totalDurationMinutes: Int,
    val totalSetsCompleted: Int,
    val totalVolumeKg: Double,
    val bodyWeightKgUsed: Double,
    val entries: List<WorkoutLog>
)

@Serializable
data class CustomExerciseItem(
    val id: String,
    val name: String,
    val discipline: String = TrainingDiscipline.HYPERTROPHY,
    val primaryMuscle: String = "Chest",
    val equipmentType: String = "Dumbbells",
    val defaultSets: Int = WorkoutConstraints.DEFAULT_RECOMMENDED_SETS,
    val defaultReps: Int = 10,
    val defaultWeightKg: Double = 0.0,
    val cues: List<String> = emptyList(),
    val mistakeToAvoid: String = ""
)

@Serializable
data class WellnessLog(
    val date: String,
    val sleepHours: Double,
    val waterGlasses: Int,
    val mood: String, // Great, Good, Neutral, Tired
    val notes: String = "",
    val waterLiters: Double? = null,
    val waterTargetLiters: Double = 3.0,
    val bedtimeMinutes: Int? = null,
    val wakeTimeMinutes: Int? = null,
    val sleepSource: String = "Manual",
    val heartRateBpm: Int? = null,
    val restingHeartRateBpm: Int? = null,
    val spo2Percent: Double? = null,
    val hrvRmssdMs: Double? = null,
    val respiratoryRateRpm: Double? = null,
    val deepSleepMinutes: Int? = null,
    val remSleepMinutes: Int? = null,
    val lightSleepMinutes: Int? = null,
    val vitalsSource: String = "",
    val vitalsSyncedAtEpochMs: Long = 0L,
    val morningEnergy: Int? = null, // 1=Low, 2=Steady, 3=High
    val muscleSoreness: Int? = null, // 1=Fresh, 2=Moderate, 3=Sore
    val stressLevel: Int? = null, // 1=Calm, 2=Normal, 3=High
    val vagalCheckCompletedDate: String = "",
    val vagalSessionsCount: Int = 0
) {
    val effectiveWaterLiters: Double
        get() = (waterLiters ?: (waterGlasses * 0.25)).coerceAtLeast(0.0)

    val effectiveWaterTargetLiters: Double
        get() = waterTargetLiters.coerceIn(0.5, 10.0)

    val hasMorningCheckIn: Boolean
        get() = morningEnergy != null || muscleSoreness != null || stressLevel != null

    val hasWatchBiometrics: Boolean
        get() = heartRateBpm != null ||
            restingHeartRateBpm != null ||
            spo2Percent != null ||
            hrvRmssdMs != null ||
            respiratoryRateRpm != null ||
            deepSleepMinutes != null ||
            remSleepMinutes != null
}

object TrainingDiscipline {
    const val CALISTHENICS = "Calisthenics"
    const val HYPERTROPHY = "Hypertrophy"
    const val STRENGTH = "Strength Training"
    const val HYBRID = "Hybrid"

    val MODES = listOf(CALISTHENICS, HYPERTROPHY, STRENGTH)
    val ALL_OPTIONS = listOf(CALISTHENICS, HYPERTROPHY, STRENGTH, HYBRID)
}

@Serializable
data class SplitExerciseItem(
    val name: String,
    val sets: Int,
    val reps: Int,
    val holdSeconds: Int = 0,
    val restSeconds: Int = 90,
    val cue: String = "",
    val swapOption: String = ""
)

@Serializable
data class SplitDayPlan(
    val dayNumber: Int,
    val dayTitle: String,
    val focusMuscles: List<String> = emptyList(),
    val estimatedMinutes: Int = 45,
    val discipline: String = TrainingDiscipline.HYPERTROPHY,
    val exercises: List<SplitExerciseItem> = emptyList()
)

@Serializable
data class TrainingProfile(
    val onboardingCompleted: Boolean = false,
    val discipline: String = TrainingDiscipline.HYPERTROPHY,
    val preferredSplit: String = "Push / Pull / Legs",
    val daysPerWeek: Int = 4,
    val primaryGoal: String = "Muscle Hypertrophy",
    val experienceLevel: String = "Intermediate",
    val equipment: String = "Full Gym",
    val sessionLengthMinutes: Int = 45,
    val variationsPerSession: Int = 5,
    val priorityFocus: String = "Balanced",
    val jointSensitivity: String = "None",
    val progressionStyle: String = "Add Weight Steadily",
    val planSummary: String = "",
    val weeklySplit: List<SplitDayPlan> = emptyList(),
    val lastCompletedSplitDay: Int = 0,
    val lastCompletedSplitDate: String = "",
    val completedSplitDayIndexToday: Int = -1,
    val bonusUnlockedDate: String = ""
) {
    fun isTodaySplitCompleted(todayKey: String = DateUtils.localDateKey()): Boolean {
        return weeklySplit.isNotEmpty() &&
            lastCompletedSplitDate == todayKey &&
            bonusUnlockedDate != todayKey
    }

    fun displayedSplitDayIndex(todayKey: String = DateUtils.localDateKey()): Int {
        if (weeklySplit.isEmpty()) return 0
        if (isTodaySplitCompleted(todayKey) && completedSplitDayIndexToday in weeklySplit.indices) {
            return completedSplitDayIndexToday
        }
        return lastCompletedSplitDay.coerceAtLeast(0) % weeklySplit.size
    }

    fun nextUpcomingSplitDayIndex(): Int {
        if (weeklySplit.isEmpty()) return 0
        return lastCompletedSplitDay.coerceAtLeast(0) % weeklySplit.size
    }
}

@Serializable
data class LearningGoal(
    val id: String,
    val title: String,
    val category: String,
    val progress: Int = 0,
    val completed: Boolean = false
)

@Serializable
data class StepLog(
    val date: String,
    val steps: Int = 0,
    val target: Int = 10000
)

@Serializable
data class FoodLog(
    val id: String,
    val date: String,
    val name: String,
    val calories: Int,
    val protein: Int = 0,
    val carbs: Int = 0,
    val fats: Int = 0,
    val mealType: String = "Snack" // Breakfast, Lunch, Dinner, Snack
)

@Serializable
data class NutritionGoal(
    val plan: String, // Cut, Bulk, Fat Loss, Maintenance
    val targetCalories: Int,
    val targetProtein: Int,
    val targetCarbs: Int,
    val targetFats: Int
)

@Serializable
data class CustomThemeSlot(
    val slotIndex: Int,
    val name: String,
    val isSaved: Boolean = false,
    val darkTheme: Boolean = true,
    val accentHex: String = "#E50914",
    val glassFrost: Float = 0.0f,
    val cornerStyle: String = AppCustomization.CORNER_BALANCED,
    val textScaleKey: String = AppCustomization.TEXT_SCALE_STANDARD,
    val zenMode: Boolean = false
) {
    fun sanitized(expectedIndex: Int): CustomThemeSlot = copy(
        slotIndex = expectedIndex,
        name = name.trim().take(20).ifBlank { "Slot $expectedIndex" },
        accentHex = AppCustomization.normalizeHexOrDefault(accentHex),
        glassFrost = glassFrost.coerceIn(0f, 1f),
        cornerStyle = if (cornerStyle in AppCustomization.ALLOWED_CORNERS) cornerStyle else AppCustomization.CORNER_BALANCED,
        textScaleKey = if (textScaleKey in AppCustomization.ALLOWED_TEXT_SCALES) textScaleKey else AppCustomization.TEXT_SCALE_STANDARD
    )
}

@Serializable
data class BodyWeightEntry(
    val dateKey: String,
    val weightKg: Double
)

@Serializable
data class AppCustomization(
    val accentKey: String = ACCENT_CRIMSON,
    val customAccentHex: String = "#E50914",
    val themePresetKey: String = PRESET_CRIMSON_WARRIOR,
    val customThemeSlots: List<CustomThemeSlot> = defaultCustomThemeSlots(),
    val zenMode: Boolean = false,
    val glassStyle: String = GLASS_LIQUID,
    val glassRefraction: Float = 0.50f,
    val glassDepth: Float = 0.20f,
    val glassDispersion: Float = 0.19f,
    val glassFrost: Float = 0.0f,
    val ambientGlowEnabled: Boolean = true,
    val minimalTextMode: Boolean = true,
    val textScaleKey: String = TEXT_SCALE_STANDARD,
    val cornerStyle: String = CORNER_BALANCED,
    val compactDensity: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val hapticLevel: String = HAPTIC_CRISP,
    val soundsEnabled: Boolean = true,
    val customHomeTitle: String = "",
    val customHomeMotto: String = "",
    val homeCardOrder: List<String> = DEFAULT_HOME_CARD_ORDER,
    val weightUnit: String = "kg",
    val bodyWeightKg: Double = WorkoutConstraints.DEFAULT_BODY_WEIGHT_KG,
    val targetWeightKg: Double = 0.0,
    val weightHistory: List<BodyWeightEntry> = emptyList(),
    val gender: String = "",
    val ageYears: Int = 0,
    val heightCm: Double = 0.0,
    val hydrationUnit: String = "L",
    val dailyWaterTargetLiters: Double = 3.0,
    val use24HourClock: Boolean = false,
    val defaultWaterPourMl: Int = 250,
    val sleepTargetHours: Double = 8.0,
    val restingHrBaselineBpm: Int = 62,
    val autoSyncWatchVitals: Boolean = true,
    val hiddenHomeCards: List<String> = emptyList(),
    val profilePhotoPath: String = "",
    val firstLoginWelcomeCompleted: Boolean = false,
    val everyThreeHourAlertsEnabled: Boolean = true,
    val rhythmIntervalHours: Int = 3, // 0 = Off, 3 = Every 3h, 4 = Every 4h
    val quietHoursStartHour: Int = 8, // Active rhythm window start (24h, default 08:00)
    val quietHoursEndHour: Int = 21, // Active rhythm window end (24h, default 21:00)
    val foodRemindersEnabled: Boolean = false,
    val stepAlertsEnabled: Boolean = false,
    val foodReminderHour: Int = 13,
    val stepReminderHour: Int = 19,
    val stepMilestoneAlertDate: String = "",
    val widgetSurfaceStyle: String = WIDGET_SURFACE_GLASS,
    val widgetAccentKey: String = WIDGET_ACCENT_MATCH_APP,
    val widgetCustomHex: String = "#E50914",
    val widgetOpacity: Float = 0.94f,
    val widgetCustomLabel: String = "",
    val widgetTopPriority: String = WIDGET_PRIORITY_HYDRATION,
    val widgetShowMacros: Boolean = true,
    val widgetShowQuickActions: Boolean = true,
    val widgetShowProgressBar: Boolean = true,
    val widgetShowRankBadge: Boolean = true,
    val brandLogoTintKey: String = LOGO_TINT_THEME,
    val brandLogoFrameStyle: String = LOGO_FRAME_PURE,
    val brandLogoScale: Float = 1.0f,
    val brandLogoGlowEnabled: Boolean = true,
    val quotesEnabled: Boolean = true,
    val quoteTone: String = QUOTE_TONE_FRIENDLY,
    val humorLevel: String = HUMOR_LEVEL_FRIENDLY,
    val quoteRoastEnabled: Boolean = false
) {
    fun isHomeCardVisible(cardKey: String): Boolean = cardKey !in hiddenHomeCards

    val hasBodyMetrics: Boolean
        get() = gender in ALLOWED_GENDERS && ageYears in 13..100 && heightCm in 100.0..250.0

    fun orderedHomeCards(): List<String> {
        val valid = homeCardOrder.filter { it in DEFAULT_HOME_CARD_ORDER }.distinct()
        val missing = DEFAULT_HOME_CARD_ORDER.filter { it !in valid }
        return valid + missing
    }

    fun effectiveHapticLevel(): String = when {
        hapticLevel in ALLOWED_HAPTIC_LEVELS -> hapticLevel
        !hapticsEnabled -> HAPTIC_OFF
        else -> HAPTIC_CRISP
    }

    fun sanitized(): AppCustomization {
        val resolvedHaptic = when {
            hapticLevel in ALLOWED_HAPTIC_LEVELS -> hapticLevel
            !hapticsEnabled -> HAPTIC_OFF
            else -> HAPTIC_CRISP
        }
        val normalizedSlots = (1..3).map { index ->
            val existing = customThemeSlots.firstOrNull { it.slotIndex == index }
                ?: customThemeSlots.getOrNull(index - 1)
            (existing ?: CustomThemeSlot(slotIndex = index, name = "Slot $index")).sanitized(index)
        }
        return copy(
            accentKey = if (accentKey in ALLOWED_ACCENTS) accentKey else ACCENT_CRIMSON,
            customAccentHex = normalizeHexOrDefault(customAccentHex),
            themePresetKey = if (themePresetKey in ALLOWED_PRESETS) themePresetKey else PRESET_CUSTOM,
            customThemeSlots = normalizedSlots,
            glassStyle = if (glassStyle in ALLOWED_GLASS) glassStyle else GLASS_LIQUID,
            glassRefraction = glassRefraction.coerceIn(0f, 1f),
            glassDepth = glassDepth.coerceIn(0f, 1f),
            glassDispersion = glassDispersion.coerceIn(0f, 0.40f),
            glassFrost = glassFrost.coerceIn(0f, 1f),
            textScaleKey = if (textScaleKey in ALLOWED_TEXT_SCALES) textScaleKey else TEXT_SCALE_STANDARD,
            cornerStyle = if (cornerStyle in ALLOWED_CORNERS) cornerStyle else CORNER_BALANCED,
            hapticLevel = resolvedHaptic,
            hapticsEnabled = resolvedHaptic != HAPTIC_OFF,
            customHomeTitle = customHomeTitle.trim().take(40),
            customHomeMotto = customHomeMotto.trim().take(64),
            homeCardOrder = orderedHomeCards(),
            weightUnit = if (weightUnit in ALLOWED_WEIGHT_UNITS) weightUnit else "kg",
            bodyWeightKg = if (bodyWeightKg.isFinite()) {
                bodyWeightKg.coerceIn(WorkoutConstraints.MIN_BODY_WEIGHT_KG, WorkoutConstraints.MAX_BODY_WEIGHT_KG)
            } else {
                WorkoutConstraints.DEFAULT_BODY_WEIGHT_KG
            },
            targetWeightKg = if (targetWeightKg.isFinite() && targetWeightKg in WorkoutConstraints.MIN_BODY_WEIGHT_KG..WorkoutConstraints.MAX_BODY_WEIGHT_KG) {
                kotlin.math.round(targetWeightKg * 10.0) / 10.0
            } else {
                0.0
            },
            weightHistory = weightHistory
                .filter {
                    it.dateKey.isNotBlank() &&
                        it.weightKg.isFinite() &&
                        it.weightKg in WorkoutConstraints.MIN_BODY_WEIGHT_KG..WorkoutConstraints.MAX_BODY_WEIGHT_KG
                }
                .associateBy { it.dateKey }
                .values
                .sortedBy { it.dateKey }
                .takeLast(120)
                .map { it.copy(weightKg = kotlin.math.round(it.weightKg * 10.0) / 10.0) },
            gender = if (gender in ALLOWED_GENDERS) gender else "",
            ageYears = if (ageYears in 13..100) ageYears else 0,
            heightCm = if (heightCm.isFinite() && heightCm in 100.0..250.0) {
                kotlin.math.round(heightCm * 10.0) / 10.0
            } else {
                0.0
            },
            hydrationUnit = if (hydrationUnit in ALLOWED_HYDRATION_UNITS) hydrationUnit else "L",
            dailyWaterTargetLiters = if (dailyWaterTargetLiters.isFinite()) {
                kotlin.math.round(dailyWaterTargetLiters.coerceIn(0.5, 10.0) * 10.0) / 10.0
            } else {
                3.0
            },
            defaultWaterPourMl = defaultWaterPourMl.coerceIn(100, 1000),
            sleepTargetHours = sleepTargetHours.coerceIn(5.0, 11.0),
            restingHrBaselineBpm = restingHrBaselineBpm.coerceIn(40, 95),
            hiddenHomeCards = hiddenHomeCards.filter { it in ALL_HOME_CARDS }.distinct(),
            foodReminderHour = foodReminderHour.coerceIn(6, 22),
            stepReminderHour = stepReminderHour.coerceIn(6, 22),
            rhythmIntervalHours = when {
                rhythmIntervalHours in ALLOWED_RHYTHM_INTERVALS -> rhythmIntervalHours
                everyThreeHourAlertsEnabled -> 3
                else -> 0
            },
            everyThreeHourAlertsEnabled = (if (rhythmIntervalHours in ALLOWED_RHYTHM_INTERVALS) rhythmIntervalHours else if (everyThreeHourAlertsEnabled) 3 else 0) > 0,
            quietHoursStartHour = quietHoursStartHour.coerceIn(5, 14),
            quietHoursEndHour = quietHoursEndHour.coerceIn(16, 23).coerceAtLeast(quietHoursStartHour.coerceIn(5, 14) + 2),
            widgetSurfaceStyle = if (widgetSurfaceStyle in ALLOWED_WIDGET_SURFACES) {
                widgetSurfaceStyle
            } else {
                WIDGET_SURFACE_GLASS
            },
            widgetAccentKey = if (widgetAccentKey in ALLOWED_WIDGET_ACCENTS) {
                widgetAccentKey
            } else {
                WIDGET_ACCENT_MATCH_APP
            },
            widgetCustomHex = normalizeHexOrDefault(widgetCustomHex),
            widgetOpacity = widgetOpacity.coerceIn(0.45f, 1.0f),
            widgetCustomLabel = widgetCustomLabel.trim().take(16),
            widgetTopPriority = if (widgetTopPriority in ALLOWED_WIDGET_PRIORITIES) {
                widgetTopPriority
            } else {
                WIDGET_PRIORITY_HYDRATION
            },
            brandLogoTintKey = if (brandLogoTintKey in ALLOWED_LOGO_TINTS) {
                brandLogoTintKey
            } else {
                LOGO_TINT_THEME
            },
            brandLogoFrameStyle = if (brandLogoFrameStyle in ALLOWED_LOGO_FRAMES) {
                brandLogoFrameStyle
            } else {
                LOGO_FRAME_PURE
            },
            brandLogoScale = if (brandLogoScale.isFinite()) {
                brandLogoScale.coerceIn(0.80f, 1.25f)
            } else {
                1.0f
            },
            quoteTone = if (quoteTone in ALLOWED_QUOTE_TONES) quoteTone else QUOTE_TONE_FRIENDLY,
            humorLevel = normalizeHumorLevel(humorLevel, quoteTone)
        )
    }

    companion object {
        const val ACCENT_CRIMSON = "crimson"
        const val ACCENT_AMBER = "amber"
        const val ACCENT_CYAN = "cyan"
        const val ACCENT_EMERALD = "emerald"
        const val ACCENT_PLATINUM = "platinum"
        const val ACCENT_CUSTOM = "custom"

        const val GLASS_MINIMAL = "minimal"
        const val GLASS_LIQUID = "liquid"
        const val GLASS_CRYSTAL = "crystal"

        const val CORNER_BRUTAL = "brutal"
        const val CORNER_BALANCED = "balanced"
        const val CORNER_FLUID = "fluid"

        const val TEXT_SCALE_COMPACT = "compact"
        const val TEXT_SCALE_STANDARD = "standard"
        const val TEXT_SCALE_EDITORIAL = "editorial"

        const val HOME_CARD_READINESS = "readiness"
        const val HOME_CARD_STEPS = "steps"
        const val HOME_CARD_FUEL = "fuel"
        const val HOME_CARD_RECOVERY = "recovery"
        const val HOME_CARD_CHARYA = "charya"
        const val HOME_CARD_TRAIN = "train"

        const val PRESET_OBSIDIAN_VOID = "obsidian_void"
        const val PRESET_CRIMSON_WARRIOR = "crimson_warrior"
        const val PRESET_MONOCHROME_PAPER = "monochrome_paper"
        const val PRESET_CYBER_EMERALD = "cyber_emerald"
        const val PRESET_CUSTOM = "custom"

        const val HAPTIC_CRISP = "crisp"
        const val HAPTIC_SUBTLE = "subtle"
        const val HAPTIC_OFF = "off"

        const val WIDGET_SURFACE_GLASS = "glass"
        const val WIDGET_SURFACE_OBSIDIAN = "obsidian"
        const val WIDGET_SURFACE_CRIMSON = "crimson_rim"
        const val WIDGET_SURFACE_MINIMAL = "minimal_clear"

        const val WIDGET_ACCENT_MATCH_APP = "match_app"

        const val WIDGET_PRIORITY_HYDRATION = "hydration"
        const val WIDGET_PRIORITY_STEPS = "steps"
        const val WIDGET_PRIORITY_FUEL = "fuel"

        const val LOGO_TINT_CRIMSON = "crimson"
        const val LOGO_TINT_THEME = "theme"
        const val LOGO_TINT_PLATINUM = "platinum"
        const val LOGO_TINT_GOLD = "gold"
        const val LOGO_TINT_EMERALD = "emerald"

        const val LOGO_FRAME_PURE = "pure"
        const val LOGO_FRAME_MEDALLION = "medallion"
        const val LOGO_FRAME_BADGE = "badge"

        val ALLOWED_LOGO_TINTS = listOf(
            LOGO_TINT_CRIMSON, LOGO_TINT_THEME, LOGO_TINT_PLATINUM, LOGO_TINT_GOLD, LOGO_TINT_EMERALD
        )
        val ALLOWED_LOGO_FRAMES = listOf(
            LOGO_FRAME_PURE, LOGO_FRAME_MEDALLION, LOGO_FRAME_BADGE
        )

        val ALLOWED_RHYTHM_INTERVALS = listOf(0, 3, 4)
        val ALLOWED_WIDGET_PRIORITIES = listOf(
            WIDGET_PRIORITY_HYDRATION, WIDGET_PRIORITY_STEPS, WIDGET_PRIORITY_FUEL
        )

        val ALLOWED_ACCENTS = listOf(
            ACCENT_CRIMSON, ACCENT_AMBER, ACCENT_CYAN, ACCENT_EMERALD, ACCENT_PLATINUM, ACCENT_CUSTOM
        )
        val ALLOWED_PRESETS = listOf(
            PRESET_OBSIDIAN_VOID, PRESET_CRIMSON_WARRIOR, PRESET_MONOCHROME_PAPER, PRESET_CYBER_EMERALD, PRESET_CUSTOM
        )
        val ALLOWED_HAPTIC_LEVELS = listOf(HAPTIC_CRISP, HAPTIC_SUBTLE, HAPTIC_OFF)
        val ALLOWED_WIDGET_ACCENTS = listOf(
            WIDGET_ACCENT_MATCH_APP, ACCENT_CRIMSON, ACCENT_AMBER, ACCENT_CYAN, ACCENT_EMERALD, ACCENT_PLATINUM, ACCENT_CUSTOM
        )
        val ALLOWED_GLASS = listOf(GLASS_MINIMAL, GLASS_LIQUID, GLASS_CRYSTAL)
        val ALLOWED_CORNERS = listOf(CORNER_BRUTAL, CORNER_BALANCED, CORNER_FLUID)
        val ALLOWED_TEXT_SCALES = listOf(TEXT_SCALE_COMPACT, TEXT_SCALE_STANDARD, TEXT_SCALE_EDITORIAL)
        val ALLOWED_WEIGHT_UNITS = listOf("kg", "lbs")
        val ALLOWED_GENDERS = listOf("Male", "Female", "Other")
        val ALLOWED_HYDRATION_UNITS = listOf("L", "oz")
        val DEFAULT_HOME_CARD_ORDER = listOf(
            HOME_CARD_READINESS, HOME_CARD_STEPS, HOME_CARD_FUEL, HOME_CARD_RECOVERY, HOME_CARD_CHARYA
        )
        val ALL_HOME_CARDS = listOf(
            HOME_CARD_READINESS, HOME_CARD_STEPS, HOME_CARD_FUEL, HOME_CARD_RECOVERY, HOME_CARD_CHARYA, HOME_CARD_TRAIN
        )
        val ALLOWED_WIDGET_SURFACES = listOf(
            WIDGET_SURFACE_GLASS, WIDGET_SURFACE_OBSIDIAN, WIDGET_SURFACE_CRIMSON, WIDGET_SURFACE_MINIMAL
        )

        const val QUOTE_TONE_GURU = "guru"
        const val QUOTE_TONE_PROFESSIONAL = "professional"
        const val QUOTE_TONE_POLITE = "polite"
        const val QUOTE_TONE_FRIENDLY = "friendly"
        const val QUOTE_TONE_WITTY = "witty"
        const val QUOTE_TONE_PERSONAL = "personal"
        const val QUOTE_TONE_ROAST = "roast"

        const val HUMOR_LEVEL_POLITE = "polite"
        const val HUMOR_LEVEL_FRIENDLY = "friendly"
        const val HUMOR_LEVEL_COMPLETE_ROAST = "complete_roast"

        // Legacy tier keys kept for backward compatibility with older backups and tests
        const val HUMOR_LEVEL_BASIC = "basic"
        const val HUMOR_LEVEL_BALANCED = "balanced"
        const val HUMOR_LEVEL_ADVANCED = "advanced"

        val ALLOWED_QUOTE_TONES = listOf(
            QUOTE_TONE_GURU,
            QUOTE_TONE_PROFESSIONAL,
            QUOTE_TONE_POLITE,
            QUOTE_TONE_FRIENDLY,
            QUOTE_TONE_WITTY,
            QUOTE_TONE_PERSONAL,
            QUOTE_TONE_ROAST
        )

        val ALLOWED_HUMOR_LEVELS = listOf(
            HUMOR_LEVEL_POLITE,
            HUMOR_LEVEL_FRIENDLY,
            HUMOR_LEVEL_COMPLETE_ROAST
        )

        fun normalizeHumorLevel(raw: String, legacyTone: String = ""): String = when (raw.trim().lowercase()) {
            HUMOR_LEVEL_POLITE, HUMOR_LEVEL_BASIC -> HUMOR_LEVEL_POLITE
            HUMOR_LEVEL_COMPLETE_ROAST, HUMOR_LEVEL_ADVANCED, QUOTE_TONE_ROAST -> HUMOR_LEVEL_COMPLETE_ROAST
            HUMOR_LEVEL_FRIENDLY -> HUMOR_LEVEL_FRIENDLY
            HUMOR_LEVEL_BALANCED -> if (legacyTone == QUOTE_TONE_ROAST) HUMOR_LEVEL_COMPLETE_ROAST else HUMOR_LEVEL_FRIENDLY
            else -> if (legacyTone == QUOTE_TONE_ROAST) HUMOR_LEVEL_COMPLETE_ROAST else HUMOR_LEVEL_FRIENDLY
        }

        fun defaultCustomThemeSlots(): List<CustomThemeSlot> = listOf(
            CustomThemeSlot(slotIndex = 1, name = "Slot 1"),
            CustomThemeSlot(slotIndex = 2, name = "Slot 2"),
            CustomThemeSlot(slotIndex = 3, name = "Slot 3")
        )

        private val HEX_REGEX = Regex("^#?[0-9A-Fa-f]{6}$")

        fun normalizeHexOrNull(raw: String?): String? {
            val cleaned = raw?.trim().orEmpty()
            if (!HEX_REGEX.matches(cleaned)) return null
            val digits = cleaned.removePrefix("#").uppercase()
            return "#$digits"
        }

        fun normalizeHexOrDefault(raw: String?): String {
            return normalizeHexOrNull(raw) ?: "#E50914"
        }
    }
}

@Serializable
data class ProEntitlementState(
    val proActive: Boolean = false,
    val trialUsed: Boolean = false,
    val proPlan: String = TIER_FREE,
    val proTier: String = TIER_FREE,
    val proProductId: String = "",
    val proExpiresAtEpochMs: Long? = null,
    val postOnboardingPaywallShown: Boolean = false,
    val proWelcomeShown: Boolean = false,
    val smartUsageDate: String = DateUtils.localDateKey(),
    val smartUsesCount: Int = 0,
    val rewardedBonusUses: Int = 0,
    val foodEstimateUsesCount: Int = 0
) {
    val effectivePlan: String
        get() = proPlan.ifBlank { proTier }.ifBlank { TIER_FREE }

    fun isProActiveNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!proActive) return false
        if (
            effectivePlan == TIER_LIFETIME ||
            proTier == TIER_LIFETIME ||
            effectivePlan == TIER_FOUNDER_LIFETIME ||
            proTier == TIER_FOUNDER_LIFETIME
        ) {
            return true
        }
        val expires = proExpiresAtEpochMs
            ?: return effectivePlan != TIER_TRIAL_7D && effectivePlan != TIER_PRO_REWARD_15D
        return expires > nowMs
    }

    fun isTrialActiveNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        return isProActiveNow(nowMs) && effectivePlan == TIER_TRIAL_7D
    }

    fun trialDaysRemaining(nowMs: Long = System.currentTimeMillis()): Int {
        if (!isTrialActiveNow(nowMs)) return 0
        val expires = proExpiresAtEpochMs ?: return 0
        val remainingMs = (expires - nowMs).coerceAtLeast(0L)
        if (remainingMs == 0L) return 0
        return kotlin.math.ceil(remainingMs.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceIn(1, 7)
    }

    fun rewardDaysRemaining(nowMs: Long = System.currentTimeMillis()): Int {
        if (!isProActiveNow(nowMs) || effectivePlan != TIER_PRO_REWARD_15D) return 0
        val expires = proExpiresAtEpochMs ?: return 0
        val remainingMs = (expires - nowMs).coerceAtLeast(0L)
        if (remainingMs == 0L) return 0
        return kotlin.math.ceil(remainingMs.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceAtLeast(1)
    }

    val isProEffective: Boolean
        get() = isProActiveNow()

    fun remainingSmartUsesFor(todayDateKey: String): Int {
        if (isProEffective) return Int.MAX_VALUE
        val used = if (smartUsageDate == todayDateKey) smartUsesCount.coerceAtLeast(0) else 0
        val bonus = if (smartUsageDate == todayDateKey) rewardedBonusUses.coerceAtLeast(0) else 0
        return (FREE_DAILY_SMART_LIMIT + bonus - used).coerceAtLeast(0)
    }

    fun dailyAllowanceTotalFor(todayDateKey: String): Int {
        val bonus = if (smartUsageDate == todayDateKey) rewardedBonusUses.coerceAtLeast(0) else 0
        return FREE_DAILY_SMART_LIMIT + bonus
    }

    fun remainingFoodEstimates(): Int {
        if (isProEffective) return Int.MAX_VALUE
        return (FREE_FOOD_ESTIMATE_LIMIT - foodEstimateUsesCount.coerceAtLeast(0)).coerceAtLeast(0)
    }

    fun displayTierLabel(): String = when {
        isProActiveNow() && effectivePlan == TIER_FOUNDER_LIFETIME -> "FOUNDER · LIFETIME"
        isTrialActiveNow() -> {
            val days = trialDaysRemaining()
            "PRO TRIAL · ${days}D LEFT"
        }
        isProActiveNow() && effectivePlan == TIER_PRO_REWARD_15D -> {
            val days = rewardDaysRemaining()
            "PRO PASS · ${days}D LEFT"
        }
        isProActiveNow() && effectivePlan == TIER_LIFETIME -> "PRO · LIFETIME"
        isProActiveNow() && effectivePlan == TIER_ANNUAL -> "PRO · ANNUAL"
        isProActiveNow() && effectivePlan == TIER_MONTHLY -> "PRO · MONTHLY"
        else -> "FREE PLAN"
    }

    companion object {
        const val TIER_FREE = "free"
        const val TIER_TRIAL_7D = "trial_7d"
        const val TIER_PRO_REWARD_15D = "pro_reward_15d"
        const val TIER_MONTHLY = "monthly"
        const val TIER_ANNUAL = "annual"
        const val TIER_LIFETIME = "lifetime"
        const val TIER_FOUNDER_LIFETIME = "founder_lifetime"
        const val FREE_DAILY_SMART_LIMIT = 3
        const val FREE_FOOD_ESTIMATE_LIMIT = 5
        val ALLOWED_TIERS = listOf(
            TIER_FREE,
            TIER_TRIAL_7D,
            TIER_PRO_REWARD_15D,
            TIER_MONTHLY,
            TIER_ANNUAL,
            TIER_LIFETIME,
            TIER_FOUNDER_LIFETIME
        )
    }
}

@Serializable
data class TodoTask(
    val id: String,
    val title: String,
    val note: String = "",
    val completed: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val completedAtEpochMs: Long? = null,
    val xpAwarded: Boolean = false
)

object WarriorRewardRank {
    const val XP_PER_TASK = 25
    const val XP_CLEAR_ALL_BONUS = 50
    const val XP_VAGAL_PULSE_CHECK = 15
    const val XP_TAPASYA_BONUS = 50

    fun rankForXp(xp: Int): String = when {
        xp >= 1000 -> "Veera"
        xp >= 600 -> "Arjuna"
        xp >= 350 -> "Maharathi"
        xp >= 175 -> "Yoddha"
        xp >= 50 -> "Sadhaka"
        else -> "Seeker"
    }

    fun nextThreshold(xp: Int): Int? = when {
        xp < 50 -> 50
        xp < 175 -> 175
        xp < 350 -> 350
        xp < 600 -> 600
        xp < 1000 -> 1000
        else -> null
    }
}

@Serializable
data class SupplementItem(
    val id: String,
    val name: String,
    val dosageLabel: String = "1 serving",
    val category: String = SupplementCategory.CUSTOM,
    val timing: String = SupplementTiming.ANYTIME,
    val calories: Int = 0,
    val proteinGrams: Int = 0,
    val carbsGrams: Int = 0,
    val fatsGrams: Int = 0,
    val hydrationLiters: Double = 0.0,
    val autoSyncMacros: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0
)

@Serializable
data class SupplementLog(
    val id: String,
    val date: String,
    val supplementId: String,
    val takenAtEpochMs: Long = System.currentTimeMillis(),
    val linkedFoodLogId: String? = null,
    val linkedWaterDeltaLiters: Double = 0.0
)

object SupplementCategory {
    const val PROTEIN = "Protein"
    const val CREATINE = "Creatine"
    const val ELECTROLYTES = "Electrolytes"
    const val PRE_WORKOUT = "Pre-Workout"
    const val VITAMIN = "Vitamin"
    const val CUSTOM = "Custom"

    val ALL = listOf(PROTEIN, CREATINE, ELECTROLYTES, PRE_WORKOUT, VITAMIN, CUSTOM)
}

object SupplementTiming {
    const val MORNING = "Morning"
    const val PRE_WORKOUT = "Pre-Workout"
    const val INTRA_WORKOUT = "Intra-Workout"
    const val POST_WORKOUT = "Post-Workout"
    const val EVENING = "Evening"
    const val ANYTIME = "Anytime"

    val ALL = listOf(MORNING, PRE_WORKOUT, INTRA_WORKOUT, POST_WORKOUT, EVENING, ANYTIME)
}

object DefaultSupplements {
    fun defaults(): List<SupplementItem> = listOf(
        SupplementItem(
            id = "supp_whey",
            name = "Whey Protein",
            dosageLabel = "1 scoop · 24g protein",
            category = SupplementCategory.PROTEIN,
            timing = SupplementTiming.POST_WORKOUT,
            calories = 120,
            proteinGrams = 24,
            carbsGrams = 3,
            fatsGrams = 1,
            autoSyncMacros = true,
            reminderEnabled = false,
            reminderHour = 19,
            reminderMinute = 0
        ),
        SupplementItem(
            id = "supp_creatine",
            name = "Creatine Monohydrate",
            dosageLabel = "5g · Daily saturation",
            category = SupplementCategory.CREATINE,
            timing = SupplementTiming.ANYTIME,
            reminderEnabled = false,
            reminderHour = 9,
            reminderMinute = 0
        ),
        SupplementItem(
            id = "supp_electrolytes",
            name = "Electrolytes",
            dosageLabel = "1 packet · +0.5L hydration",
            category = SupplementCategory.ELECTROLYTES,
            timing = SupplementTiming.PRE_WORKOUT,
            hydrationLiters = 0.5,
            autoSyncMacros = true,
            reminderEnabled = false,
            reminderHour = 17,
            reminderMinute = 0
        )
    )
}

@Serializable
data class CustomSplitExercise(
    val exerciseId: String,
    val name: String,
    val primaryMuscleKey: String,
    val sets: Int = 4,
    val minReps: Int = 8,
    val maxReps: Int = 12,
    val restSeconds: Int = 90
)

@Serializable
data class CustomWorkoutSplit(
    val id: String,
    val name: String,
    val focusLabel: String = "Custom",
    val exercises: List<CustomSplitExercise> = emptyList(),
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class ActiveSetLogDraft(
    val setNumber: Int,
    val weightKg: Double = 0.0,
    val reps: Int = 8,
    val completed: Boolean = false,
    val isPr: Boolean = false,
    val estimated1RmKg: Double = 0.0,
    val isWarmUp: Boolean = false,
    val milestoneKg: Int? = null
)

@Serializable
data class ActiveSessionExerciseDraft(
    val slotId: String,
    val baseExerciseId: String,
    val displayName: String,
    val primaryMuscleKey: String,
    val secondaryMuscleKeys: List<String> = emptyList(),
    val isCompound: Boolean = true,
    val isPrimaryMuscle: Boolean = true,
    val metValue: Double = 5.5,
    val minReps: Int = 6,
    val maxReps: Int = 10,
    val restSeconds: Int = 90,
    val sets: List<ActiveSetLogDraft> = emptyList()
)

@Serializable
data class ActiveSessionDraft(
    val sessionId: String,
    val title: String,
    val splitType: String = "Auto",
    val startedAtEpochMs: Long = System.currentTimeMillis(),
    val restEndEpochMs: Long = 0L,
    val restDurationSec: Int = 90,
    val exercises: List<ActiveSessionExerciseDraft> = emptyList(),
    val goalKey: String = "mass_building",
    val activityLevelKey: String = "moderately_active",
    val isHiitMode: Boolean = false,
    val hiitWorkSeconds: Int = 40,
    val hiitRestSeconds: Int = 20,
    val programId: String = ""
) {
    val totalCompletedSets: Int get() = exercises.sumOf { ex -> ex.sets.count { it.completed } }
    val totalWorkingCompletedSets: Int get() = exercises.sumOf { ex -> ex.sets.count { it.completed && !it.isWarmUp } }
    val totalPrCount: Int get() = exercises.sumOf { ex -> ex.sets.count { it.completed && !it.isWarmUp && it.isPr } }
    fun remainingRestSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        if (restEndEpochMs <= nowMs) return 0
        return kotlin.math.ceil((restEndEpochMs - nowMs) / 1000.0).toInt().coerceAtLeast(1)
    }
}

@Serializable
data class PersistedWorkspace(
    val theme: String = "dark",
    val customization: AppCustomization = AppCustomization(),
    val selectedAppIconBackground: String = AppIconBackground.OBSIDIAN.key,
    val matchAppIconToTheme: Boolean = false,
    val habits: List<Habit> = emptyList(),
    val completedTasks: List<String> = emptyList(),
    val todoTasks: List<TodoTask> = emptyList(),
    val todoXp: Int = 0,
    val tapasyaUnlocked: Boolean = false,
    val discoveredEasterEggs: List<Int> = emptyList(),
    val easterEggClaimed: Boolean = false,
    val lastChecklistClearBonusDate: String = "",
    val todoRemindersEnabled: Boolean = true,
    val workouts: List<WorkoutLog> = emptyList(),
    val customExercises: List<CustomExerciseItem> = emptyList(),
    val customSplits: List<CustomWorkoutSplit> = emptyList(),
    val activeSessionDraft: ActiveSessionDraft? = null,
    val wellnessLogs: List<WellnessLog> = emptyList(),
    val goals: List<LearningGoal> = emptyList(),
    val stepLog: StepLog = StepLog(date = DateUtils.localDateKey(), steps = 0, target = 10000),
    val foodLogs: List<FoodLog> = emptyList(),
    val nutritionGoal: NutritionGoal? = null,
    val supplementStack: List<SupplementItem> = DefaultSupplements.defaults(),
    val supplementStackCustomized: Boolean = false,
    val supplementLogs: List<SupplementLog> = emptyList(),
    val trainingProfile: TrainingProfile = TrainingProfile(),
    val proState: ProEntitlementState = ProEntitlementState(),
    val aacharyaWaitlist: Boolean = false,
    val aacharyaWaitlistAtEpochMs: Long? = null
)

@Serializable
data class BackupPayload(
    val theme: String? = null,
    val customization: AppCustomization? = null,
    val selectedAppIconBackground: String? = null,
    val matchAppIconToTheme: Boolean? = null,
    val habits: List<Habit> = emptyList(),
    val completedTasks: List<String> = emptyList(),
    val todoTasks: List<TodoTask> = emptyList(),
    val todoXp: Int = 0,
    val tapasyaUnlocked: Boolean = false,
    val discoveredEasterEggs: List<Int> = emptyList(),
    val easterEggClaimed: Boolean = false,
    val todoRemindersEnabled: Boolean? = null,
    val workouts: List<WorkoutLog> = emptyList(),
    val customExercises: List<CustomExerciseItem> = emptyList(),
    val customSplits: List<CustomWorkoutSplit> = emptyList(),
    val wellnessLogs: List<WellnessLog> = emptyList(),
    val goals: List<LearningGoal> = emptyList(),
    val stepLog: StepLog? = null,
    val foodLogs: List<FoodLog> = emptyList(),
    val nutritionGoal: NutritionGoal? = null,
    val supplementStack: List<SupplementItem> = emptyList(),
    val supplementStackCustomized: Boolean = false,
    val supplementLogs: List<SupplementLog> = emptyList(),
    val trainingProfile: TrainingProfile? = null,
    val aacharyaWaitlist: Boolean = false,
    val aacharyaWaitlistAtEpochMs: Long? = null,
    val exportedAt: String = ""
)

object AppConstants {
    val WEEKDAYS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val MON_FIRST_WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val HABIT_CATEGORIES = listOf("Daily Discipline", "Fitness", "Wellness", "Learning", "Other")
    val GOAL_CATEGORIES = listOf("Personal Growth", "Fitness", "Mental Health", "Skills", "Nutrition", "Other")
    val MOOD_OPTIONS = listOf("Great", "Good", "Neutral", "Tired")
    val MEAL_TYPES = listOf("Breakfast", "Lunch", "Snack", "Dinner")
    val CUSTOM_MEAL_SUGGESTIONS = listOf("Pre-Workout", "Post-Workout", "Brunch", "Late Night")
    val NUTRITION_PLANS = listOf("Cut", "Bulk", "Fat Loss", "Maintenance")
}
