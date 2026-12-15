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
            discoveredEasterEggs = EasterEggManager.sanitizeDiscoveredSeals(workspace.discoveredEasterEggs).sorted(),
            easterEggClaimed = workspace.easterEggClaimed,
            todoRemindersEnabled = workspace.todoRemindersEnabled,
            workouts = workspace.workouts,
            customExercises = workspace.customExercises,
            customSplits = workspace.customSplits,
            wellnessLogs = workspace.wellnessLogs,
            goals = workspace.goals,
            stepLog = workspace.stepLog,
            foodLogs = workspace.foodLogs,
            nutritionGoal = workspace.nutritionGoal,
            supplementStack = workspace.supplementStack,
            supplementStackCustomized = workspace.supplementStackCustomized,
            supplementLogs = workspace.supplementLogs,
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
                    discoveredEasterEggs = EasterEggManager.sanitizeDiscoveredSeals(payload.discoveredEasterEggs).sorted(),
                    easterEggClaimed = payload.easterEggClaimed,
                    todoRemindersEnabled = payload.todoRemindersEnabled ?: true,
                    workouts = payload.workouts,
                    customExercises = payload.customExercises,
                    customSplits = payload.customSplits,
                    wellnessLogs = payload.wellnessLogs,
                    goals = payload.goals,
                    stepLog = payload.stepLog ?: StepLog(DateUtils.localDateKey(), 0, 10000),
                    foodLogs = payload.foodLogs,
                    nutritionGoal = payload.nutritionGoal,
                    supplementStack = if (payload.supplementStack.isEmpty() && !payload.supplementStackCustomized) {
                        DefaultSupplements.defaults()
                    } else {
                        payload.supplementStack
                    },
                    supplementStackCustomized = payload.supplementStackCustomized,
                    supplementLogs = payload.supplementLogs,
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
        currentMatchAppIconToTheme: Boolean = false,
        currentEasterEggClaimed: Boolean = false,
        currentDiscoveredEasterEggs: List<Int> = emptyList()
    ): PersistedWorkspace {
        val empty = defaultWorkspace(
            theme = currentTheme,
            customization = currentCustomization,
            proState = currentProState,
            appIconBackground = currentAppIconBackground,
            matchAppIconToTheme = currentMatchAppIconToTheme,
            easterEggClaimed = currentEasterEggClaimed,
            discoveredEasterEggs = currentDiscoveredEasterEggs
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

    suspend fun isHabitCompletedToday(habitId: String): Boolean = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val current = loadWorkspaceLocked()
            val today = DateUtils.localDateKey()
            val habit = current.habits.firstOrNull { it.id == habitId } ?: return@withLock false
            today in habit.completions
        }
    }

    suspend fun isSupplementTakenToday(supplementId: String): Boolean = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val current = loadWorkspaceLocked()
            val today = DateUtils.localDateKey()
            current.supplementLogs.any { it.date == today && it.supplementId == supplementId }
        }
    }

    /**
     * Thread-safe background action used when the user taps "Mark Taken" on a supplement reminder notification.
     * Logs today's intake, applies optional Fuel macro/hydration auto-sync, and persists cleanly.
     */
    suspend fun markSupplementTakenInBackground(supplementId: String): Double = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val current = loadWorkspaceLocked()
            val today = DateUtils.localDateKey()
            val item = current.supplementStack.firstOrNull { it.id == supplementId } ?: return@withLock 0.0
            if (current.supplementLogs.any { it.date == today && it.supplementId == supplementId }) {
                return@withLock 0.0
            }

            val createdFoodLog = if (item.autoSyncMacros && (item.calories > 0 || item.proteinGrams > 0 || item.carbsGrams > 0 || item.fatsGrams > 0)) {
                FoodLog(
                    id = UUID.randomUUID().toString(),
                    date = today,
                    name = "${item.name} (${item.dosageLabel})",
                    calories = item.calories,
                    protein = item.proteinGrams,
                    carbs = item.carbsGrams,
                    fats = item.fatsGrams,
                    mealType = "Snack"
                )
            } else {
                null
            }
            val waterDelta = if (item.autoSyncMacros && item.hydrationLiters > 0.0) {
                item.hydrationLiters.coerceIn(0.0, 2.0)
            } else {
                0.0
            }
            val newLog = SupplementLog(
                id = UUID.randomUUID().toString(),
                date = today,
                supplementId = item.id,
                takenAtEpochMs = System.currentTimeMillis(),
                linkedFoodLogId = createdFoodLog?.id,
                linkedWaterDeltaLiters = waterDelta
            )

            var updated = current.copy(
                supplementLogs = listOf(newLog) + current.supplementLogs,
                foodLogs = if (createdFoodLog != null) listOf(createdFoodLog) + current.foodLogs else current.foodLogs
            )

            if (waterDelta > 0.0) {
                val existingLog = updated.wellnessLogs.firstOrNull { it.date == today }
                val inheritedWaterTarget = (existingLog?.effectiveWaterTargetLiters
                    ?: updated.customization.dailyWaterTargetLiters).coerceIn(0.5, 10.0)
                val nextLiters = (((existingLog?.effectiveWaterLiters ?: 0.0) + waterDelta).coerceIn(0.0, 12.0))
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
            waterDelta
        }
    }

    private fun defaultWorkspace(
        theme: String = "dark",
        customization: AppCustomization = AppCustomization(),
        proState: ProEntitlementState = ProEntitlementState(),
        appIconBackground: String = AppIconBackground.OBSIDIAN.key,
        matchAppIconToTheme: Boolean = false,
        easterEggClaimed: Boolean = false,
        discoveredEasterEggs: List<Int> = emptyList()
    ): PersistedWorkspace {
        return PersistedWorkspace(
            theme = theme,
            customization = customization,
            selectedAppIconBackground = AppIconBackground.fromKey(appIconBackground).key,
            matchAppIconToTheme = matchAppIconToTheme,
            discoveredEasterEggs = EasterEggManager.sanitizeDiscoveredSeals(discoveredEasterEggs).sorted(),
            easterEggClaimed = easterEggClaimed,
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
            val safeTarget = habit.targetDays.coerceIn(1, 365)
            val cleanedPlans = habit.dayPlans
                .filter { it.dayNumber in 1..safeTarget }
                .distinctBy { it.dayNumber }
                .sortedBy { it.dayNumber }
                .map { plan ->
                    plan.copy(
                        items = plan.items
                            .filter { it.text.isNotBlank() }
                            .map { item ->
                                item.copy(
                                    id = item.id.ifBlank { UUID.randomUUID().toString() },
                                    text = item.text.trim().take(120)
                                )
                            }
                            .take(20),
                        completedDateKey = plan.completedDateKey?.takeIf { DateUtils.isValidDateKey(it) }
                    )
                }
            Habit(
                id = habit.id.ifBlank { UUID.randomUUID().toString() },
                title = habit.title.ifBlank { "Untitled routine" },
                category = habit.category.ifBlank { "Daily Discipline" },
                schedule = validSchedule,
                completions = habit.completions.filter { DateUtils.isValidDateKey(it) }.distinct().sorted(),
                windowMonths = habit.safeWindowMonths,
                reminderEnabled = habit.reminderEnabled,
                reminderHour = habit.reminderHour.coerceIn(0, 23),
                reminderMinute = habit.reminderMinute.coerceIn(0, 59),
                targetDays = safeTarget,
                dailyFocusMinutes = habit.dailyFocusMinutes.coerceIn(5, 240),
                completionPlan = habit.completionPlan.trim().take(240),
                currentUnlockedDay = habit.currentUnlockedDay.coerceIn(1, safeTarget),
                dayPlans = cleanedPlans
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
            proWelcomeShown = rawPro.proWelcomeShown || activeFromDisk,
            smartUsageDate = today,
            smartUsesCount = if (isSameDayQuota) rawPro.smartUsesCount.coerceAtLeast(0) else 0,
            rewardedBonusUses = if (isSameDayQuota) rawPro.rewardedBonusUses.coerceIn(0, 20) else 0,
            foodEstimateUsesCount = rawPro.foodEstimateUsesCount.coerceAtLeast(0)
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

        val normalizedSupplements = if (workspace.supplementStack.isEmpty() && !workspace.supplementStackCustomized) {
            DefaultSupplements.defaults()
        } else {
            workspace.supplementStack
                .filter { it.name.isNotBlank() }
                .map { item ->
                    item.copy(
                        id = item.id.ifBlank { UUID.randomUUID().toString() },
                        name = item.name.trim().take(60),
                        dosageLabel = item.dosageLabel.trim().ifBlank { "1 serving" }.take(50),
                        category = item.category.ifBlank { SupplementCategory.CUSTOM },
                        timing = item.timing.ifBlank { SupplementTiming.ANYTIME },
                        calories = item.calories.coerceIn(0, 3000),
                        proteinGrams = item.proteinGrams.coerceIn(0, 200),
                        carbsGrams = item.carbsGrams.coerceIn(0, 400),
                        fatsGrams = item.fatsGrams.coerceIn(0, 200),
                        hydrationLiters = if (item.hydrationLiters.isFinite()) item.hydrationLiters.coerceIn(0.0, 3.0) else 0.0,
                        reminderEnabled = item.reminderEnabled,
                        reminderHour = item.reminderHour.coerceIn(0, 23),
                        reminderMinute = item.reminderMinute.coerceIn(0, 59)
                    )
                }
        }
        val normalizedSupplementLogs = workspace.supplementLogs
            .filter { DateUtils.isValidDateKey(it.date) && it.supplementId.isNotBlank() }
            .distinctBy { "${it.date}_${it.supplementId}" }
            .sortedByDescending { it.takenAtEpochMs }
            .take(365)

        val normalizedCustomSplits = workspace.customSplits
            .filter { it.name.isNotBlank() && it.exercises.isNotEmpty() }
            .map { split ->
                split.copy(
                    id = split.id.ifBlank { UUID.randomUUID().toString() },
                    name = split.name.trim().take(48),
                    focusLabel = split.focusLabel.trim().ifBlank { "Custom" }.take(24),
                    exercises = split.exercises.map { ex ->
                        ex.copy(
                            sets = ex.sets.coerceIn(1, 8),
                            minReps = ex.minReps.coerceIn(1, 50),
                            maxReps = ex.maxReps.coerceIn(ex.minReps.coerceIn(1, 50), 60),
                            restSeconds = ex.restSeconds.coerceIn(15, 300)
                        )
                    }.take(12)
                )
            }
            .take(30)

        return workspace.copy(
            theme = normalizedTheme,
            customization = normalizedCustom,
            selectedAppIconBackground = AppIconBackground.fromKey(workspace.selectedAppIconBackground).key,
            discoveredEasterEggs = EasterEggManager.sanitizeDiscoveredSeals(workspace.discoveredEasterEggs).sorted(),
            easterEggClaimed = workspace.easterEggClaimed,
            habits = normalizedHabits,
            todoTasks = normalizedTodos,
            todoXp = workspace.todoXp.coerceAtLeast(0),
            workouts = normalizedWorkouts,
            trainingProfile = normalizedTrainingProfile,
            customExercises = normalizedCustomExercises,
            customSplits = normalizedCustomSplits,
            activeSessionDraft = workspace.activeSessionDraft,
            stepLog = normalizedSteps,
            foodLogs = normalizedFoods,
            nutritionGoal = normalizedGoal,
            supplementStack = normalizedSupplements,
            supplementStackCustomized = workspace.supplementStackCustomized,
            supplementLogs = normalizedSupplementLogs,
            proState = normalizedPro
        )
    }
}
