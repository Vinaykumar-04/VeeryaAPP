package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class VeeryaRepository(context: Context, userId: String? = null) {
    private val appFilesDir = context.applicationContext.filesDir
    private val safeUid = userId?.replace(Regex("[^a-zA-Z0-9_-]"), "_")?.takeIf { it.isNotBlank() }
    private val storageFile = File(
        appFilesDir,
        if (safeUid != null) "veerya_charya_workspace_$safeUid.json" else "veerya_charya_workspace.json"
    )
    private val legacyStorageFile = File(appFilesDir, "veerya_charya_workspace.json")

    private val ioMutex = Mutex()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    suspend fun loadWorkspace(): PersistedWorkspace = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            loadWorkspaceLocked()
        }
    }

    private fun loadWorkspaceLocked(): PersistedWorkspace {
        val allowLegacyFallback = safeUid == null || safeUid == "local_guest"
        val targetFile = when {
            storageFile.exists() -> storageFile
            allowLegacyFallback && legacyStorageFile.exists() -> legacyStorageFile
            else -> return defaultWorkspace()
        }
        return try {
            val raw = targetFile.readText()
            val decoded = json.decodeFromString<PersistedWorkspace>(raw)
            normalizeWorkspace(decoded)
        } catch (_: Exception) {
            defaultWorkspace()
        }
    }

    suspend fun saveWorkspace(workspace: PersistedWorkspace) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            saveWorkspaceLocked(workspace)
        }
    }

    private fun saveWorkspaceLocked(workspace: PersistedWorkspace) {
        try {
            val tempFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tempFile.writeText(json.encodeToString(PersistedWorkspace.serializer(), workspace))
            if (!tempFile.renameTo(storageFile)) {
                storageFile.writeText(tempFile.readText())
                tempFile.delete()
            }
        } catch (_: Exception) {
            // Keep running safely if storage write encounters transient error
        }
    }

    fun exportBackupJson(workspace: PersistedWorkspace): String {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val payload = BackupPayload(
            theme = workspace.theme,
            customization = workspace.customization.sanitized(),
            selectedAppIconBackground = AppIconBackground.fromKey(workspace.selectedAppIconBackground).key,
            matchAppIconToTheme = workspace.matchAppIconToTheme,
            habits = workspace.habits,
            completedTasks = workspace.completedTasks,
            todoTasks = workspace.todoTasks,
            todoXp = workspace.todoXp,
            tapasyaUnlocked = workspace.tapasyaUnlocked,
            todoRemindersEnabled = workspace.todoRemindersEnabled,
            workouts = workspace.workouts,
            customExercises = workspace.customExercises,
            wellnessLogs = workspace.wellnessLogs,
            goals = workspace.goals,
            stepLog = workspace.stepLog,
            foodLogs = workspace.foodLogs,
            nutritionGoal = workspace.nutritionGoal,
            trainingProfile = workspace.trainingProfile,
            aacharyaWaitlist = workspace.aacharyaWaitlist,
            aacharyaWaitlistAtEpochMs = workspace.aacharyaWaitlistAtEpochMs,
            exportedAt = isoFormat.format(Date())
        )
        return json.encodeToString(BackupPayload.serializer(), payload)
    }

    fun parseBackupJson(
        rawJson: String,
        currentTheme: String,
        currentCustomization: AppCustomization = AppCustomization(),
        currentAppIconBackground: String = AppIconBackground.OBSIDIAN.key,
        currentMatchAppIconToTheme: Boolean = false
    ): Result<PersistedWorkspace> {
        return try {
            val payload = json.decodeFromString<BackupPayload>(rawJson)
            val resolvedTheme = when (payload.theme) {
                "light", "dark" -> payload.theme
                else -> currentTheme
            }
            val resolvedAppIcon = payload.selectedAppIconBackground
                ?.let { AppIconBackground.fromKey(it).key }
                ?: AppIconBackground.fromKey(currentAppIconBackground).key
            val normalized = normalizeWorkspace(
                PersistedWorkspace(
                    theme = resolvedTheme,
                    customization = (payload.customization ?: currentCustomization).sanitized(),
                    selectedAppIconBackground = resolvedAppIcon,
                    matchAppIconToTheme = payload.matchAppIconToTheme ?: currentMatchAppIconToTheme,
                    habits = payload.habits,
                    completedTasks = payload.completedTasks,
                    todoTasks = payload.todoTasks,
                    todoXp = payload.todoXp,
                    tapasyaUnlocked = payload.tapasyaUnlocked,
                    todoRemindersEnabled = payload.todoRemindersEnabled ?: true,
                    workouts = payload.workouts,
                    customExercises = payload.customExercises,
                    wellnessLogs = payload.wellnessLogs,
                    goals = payload.goals,
                    stepLog = payload.stepLog ?: StepLog(DateUtils.localDateKey(), 0, 10000),
                    foodLogs = payload.foodLogs,
                    nutritionGoal = payload.nutritionGoal,
                    trainingProfile = payload.trainingProfile ?: TrainingProfile(),
                    aacharyaWaitlist = payload.aacharyaWaitlist,
                    aacharyaWaitlistAtEpochMs = payload.aacharyaWaitlistAtEpochMs
                )
            )
            Result.success(normalized)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearAllStorage(
        currentTheme: String,
        currentCustomization: AppCustomization = AppCustomization(),
        currentProState: ProEntitlementState = ProEntitlementState(),
        currentAppIconBackground: String = AppIconBackground.OBSIDIAN.key,
        currentMatchAppIconToTheme: Boolean = false
    ): PersistedWorkspace {
        val empty = defaultWorkspace(
            theme = currentTheme,
            customization = currentCustomization,
            proState = currentProState,
            appIconBackground = currentAppIconBackground,
            matchAppIconToTheme = currentMatchAppIconToTheme
        )
        saveWorkspace(empty)
        return empty
    }

    /**
     * Thread-safe background update used by notification actions (+250ml Water, +500 Steps)
     * and home-screen widget buttons so logs persist to VeeryaRepository without opening the app.
     */
    suspend fun applyBackgroundQuickLog(
        waterDeltaLiters: Double = 0.0,
        stepsDelta: Int = 0
    ): PersistedWorkspace = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val current = loadWorkspaceLocked()
            val today = DateUtils.localDateKey()
            var updated = current

            if (stepsDelta > 0) {
                val existingSteps = if (updated.stepLog.date == today) updated.stepLog.steps else 0
                updated = updated.copy(
                    stepLog = updated.stepLog.copy(
                        date = today,
                        steps = (existingSteps + stepsDelta).coerceAtLeast(0)
                    )
                )
            }

            if (waterDeltaLiters > 0.0) {
                val existingLog = updated.wellnessLogs.firstOrNull { it.date == today }
                val inheritedWaterTarget = (existingLog?.effectiveWaterTargetLiters
                    ?: updated.customization.dailyWaterTargetLiters)
                    .coerceIn(0.5, 10.0)
                val nextLiters = (((existingLog?.effectiveWaterLiters ?: 0.0) + waterDeltaLiters)
                    .coerceIn(0.0, 12.0))
                val roundedLiters = kotlin.math.round(nextLiters * 100.0) / 100.0
                val nextGlasses = kotlin.math.round(roundedLiters / 0.25).toInt().coerceAtLeast(0)
                val updatedEntry = if (existingLog != null) {
                    existingLog.copy(
                        waterLiters = roundedLiters,
                        waterGlasses = nextGlasses,
                        waterTargetLiters = inheritedWaterTarget
                    )
                } else {
                    WellnessLog(
                        date = today,
                        sleepHours = updated.customization.sleepTargetHours,
                        waterGlasses = nextGlasses,
                        waterLiters = roundedLiters,
                        waterTargetLiters = inheritedWaterTarget,
                        mood = "Good"
                    )
                }
                val remaining = updated.wellnessLogs.filterNot { it.date == today }
                updated = updated.copy(
                    wellnessLogs = (listOf(updatedEntry) + remaining).sortedByDescending { it.date }
                )
            }

            saveWorkspaceLocked(updated)
            updated
        }
    }

    private fun defaultWorkspace(
        theme: String = "dark",
        customization: AppCustomization = AppCustomization(),
        proState: ProEntitlementState = ProEntitlementState(),
        appIconBackground: String = AppIconBackground.OBSIDIAN.key,
        matchAppIconToTheme: Boolean = false
    ): PersistedWorkspace {
        return PersistedWorkspace(
            theme = theme,
            customization = customization,
            selectedAppIconBackground = AppIconBackground.fromKey(appIconBackground).key,
            matchAppIconToTheme = matchAppIconToTheme,
            stepLog = StepLog(date = DateUtils.localDateKey(), steps = 0, target = 10000),
            proState = proState
        )
    }

    private fun normalizeWorkspace(workspace: PersistedWorkspace): PersistedWorkspace {
        val today = DateUtils.localDateKey()
        val normalizedTheme = if (workspace.theme == "light") "light" else "dark"
        val normalizedCustom = workspace.customization.sanitized()

        val normalizedHabits = workspace.habits.map { habit ->
            val validSchedule = when (habit.schedule.type) {
                HabitSchedule.TYPE_WEEKLY -> HabitSchedule.weekly(habit.schedule.safeTarget)
                HabitSchedule.TYPE_SELECTED_DAYS -> HabitSchedule.selectedDays(habit.schedule.safeDays)
                else -> HabitSchedule.daily()
            }
            Habit(
                id = habit.id.ifBlank { UUID.randomUUID().toString() },
                title = habit.title.ifBlank { "Untitled routine" },
                category = habit.category.ifBlank { "Other" },
                schedule = validSchedule,
                completions = habit.completions.filter { DateUtils.isValidDateKey(it) }.distinct().sorted()
            )
        }

        val targetSteps = if (workspace.stepLog.target > 0) workspace.stepLog.target else 10000
        val normalizedSteps = if (workspace.stepLog.date != today) {
            StepLog(date = today, steps = 0, target = targetSteps)
        } else {
            StepLog(date = today, steps = workspace.stepLog.steps.coerceAtLeast(0), target = targetSteps)
        }

        val normalizedFoods = workspace.foodLogs.map { item ->
            FoodLog(
                id = item.id.ifBlank { UUID.randomUUID().toString() },
                date = if (DateUtils.isValidDateKey(item.date)) item.date else today,
                name = item.name.ifBlank { "Unknown" },
                calories = item.calories.coerceAtLeast(0),
                protein = item.protein.coerceAtLeast(0),
                carbs = item.carbs.coerceAtLeast(0),
                fats = item.fats.coerceAtLeast(0),
                mealType = item.mealType.trim().ifBlank { "Snack" }
            )
        }

        val normalizedGoal = workspace.nutritionGoal?.let { goal ->
            if (goal.plan in AppConstants.NUTRITION_PLANS) {
                NutritionGoal(
                    plan = goal.plan,
                    targetCalories = goal.targetCalories.coerceAtLeast(0),
                    targetProtein = goal.targetProtein.coerceAtLeast(0),
                    targetCarbs = goal.targetCarbs.coerceAtLeast(0),
                    targetFats = goal.targetFats.coerceAtLeast(0)
                )
            } else null
        }

        val rawPro = workspace.proState
        val isSameDayQuota = rawPro.smartUsageDate == today
        val rawPlan = rawPro.effectivePlan
        val sanitizedPlan = if (
            rawPlan in ProEntitlementState.ALLOWED_TIERS &&
            rawPlan != ProEntitlementState.TIER_FOUNDER_LIFETIME
        ) {
            rawPlan
        } else {
            ProEntitlementState.TIER_FREE
        }
        val activeFromDisk = rawPro.isProActiveNow() && sanitizedPlan != ProEntitlementState.TIER_FREE
        val normalizedPro = ProEntitlementState(
            proActive = activeFromDisk,
            trialUsed = rawPro.trialUsed,
            proPlan = if (activeFromDisk) sanitizedPlan else ProEntitlementState.TIER_FREE,
            proTier = if (activeFromDisk) sanitizedPlan else ProEntitlementState.TIER_FREE,
            proProductId = if (activeFromDisk) rawPro.proProductId.take(80) else "",
            proExpiresAtEpochMs = if (activeFromDisk) rawPro.proExpiresAtEpochMs else null,
            postOnboardingPaywallShown = rawPro.postOnboardingPaywallShown,
            smartUsageDate = today,
            smartUsesCount = if (isSameDayQuota) rawPro.smartUsesCount.coerceAtLeast(0) else 0,
            rewardedBonusUses = if (isSameDayQuota) rawPro.rewardedBonusUses.coerceIn(0, 20) else 0
        )

        val normalizedTodos = workspace.todoTasks
            .filter { it.title.isNotBlank() }
            .map { task ->
                task.copy(
                    id = task.id.ifBlank { UUID.randomUUID().toString() },
                    title = task.title.trim().take(120),
                    note = task.note.trim().take(200),
                    xpAwarded = task.xpAwarded || task.completed
                )
            }

        val normalizedCustomExercises = workspace.customExercises
            .filter { it.name.isNotBlank() }
            .map { item ->
                item.copy(
                    id = item.id.ifBlank { UUID.randomUUID().toString() },
                    name = item.name.trim().take(60),
                    discipline = item.discipline.ifBlank { TrainingDiscipline.HYPERTROPHY },
                    primaryMuscle = item.primaryMuscle.ifBlank { "Chest" },
                    equipmentType = item.equipmentType.ifBlank { "Dumbbells" },
                    defaultSets = item.defaultSets.coerceIn(
                        WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                        WorkoutConstraints.MAX_SETS_PER_EXERCISE
                    ),
                    defaultReps = item.defaultReps.coerceIn(1, 100),
                    defaultWeightKg = item.defaultWeightKg.coerceIn(0.0, 500.0),
                    cues = item.cues.map { it.trim().take(120) }.filter { it.isNotBlank() }.take(3),
                    mistakeToAvoid = item.mistakeToAvoid.trim().take(140)
                )
            }

        val normalizedWorkouts = workspace.workouts.map { log ->
            log.copy(
                sets = if (log.sets <= 0) 0 else log.sets.coerceIn(
                    WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                    WorkoutConstraints.MAX_SETS_PER_EXERCISE
                ),
                reps = log.reps.coerceAtLeast(0),
                weight = if (log.weight.isFinite()) log.weight.coerceIn(0.0, 2000.0) else 0.0,
                durationMinutes = log.durationMinutes.coerceIn(0, 360),
                activityCategory = log.activityCategory.ifBlank { WorkoutActivityCategory.STRENGTH },
                caloriesBurned = log.caloriesBurned.coerceAtLeast(0)
            )
        }

        val normalizedTrainingProfile = workspace.trainingProfile.copy(
            weeklySplit = workspace.trainingProfile.weeklySplit.map { day ->
                day.copy(
                    exercises = day.exercises.map { ex ->
                        ex.copy(
                            sets = ex.sets.coerceIn(
                                WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                                WorkoutConstraints.MAX_SETS_PER_EXERCISE
                            )
                        )
                    }
                )
            }
        )

        return workspace.copy(
            theme = normalizedTheme,
            customization = normalizedCustom,
            selectedAppIconBackground = AppIconBackground.fromKey(workspace.selectedAppIconBackground).key,
            habits = normalizedHabits,
            todoTasks = normalizedTodos,
            todoXp = workspace.todoXp.coerceAtLeast(0),
            workouts = normalizedWorkouts,
            trainingProfile = normalizedTrainingProfile,
            customExercises = normalizedCustomExercises,
            stepLog = normalizedSteps,
            foodLogs = normalizedFoods,
            nutritionGoal = normalizedGoal,
            proState = normalizedPro
        )
    }
}
