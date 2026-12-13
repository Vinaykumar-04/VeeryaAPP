package com.example.data

import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

data class DailyReadiness(
    val score: Int,
    val band: String, // Peak, Primed, Steady, Recover
    val guidance: String,
    val sleepScore: Int,
    val hydrationScore: Int,
    val recoveryScore: Int,
    val recentSessions48h: Int,
    val hrvScore: Int? = null,
    val rhrScore: Int? = null,
    val spo2Score: Int? = null,
    val sleepStageQualityPct: Int? = null,
    val morningCheckInScore: Int? = null,
    val signalCount: Int = 3,
    val maxSignals: Int = 6,
    val isBiometricBacked: Boolean = false
)

data class WorkoutSessionSummary(
    val dateKey: String,
    val formattedDate: String,
    val splitName: String,
    val discipline: String,
    val estimatedMinutes: Int,
    val totalSets: Int,
    val totalReps: Int,
    val totalVolumeKg: Double,
    val exercises: List<WorkoutLog>
)

data class BiometricTrendPoint(
    val dayLabel: String,
    val dateKey: String,
    val isToday: Boolean,
    val readinessScore: Int?,
    val sleepHours: Double?,
    val restingHrBpm: Int?,
    val hrvRmssdMs: Double?,
    val spo2Percent: Double?
)

data class ExerciseRecordInfo(
    val exerciseName: String,
    val normalizedKey: String,
    val discipline: String,
    val lastWeightKg: Double,
    val lastReps: Int,
    val lastSets: Int,
    val lastHoldSeconds: Int,
    val lastDate: String,
    val bestWeightKg: Double,
    val bestWeightReps: Int,
    val estimatedOneRepMaxKg: Double,
    val bestBodyweightReps: Int,
    val bestHoldSeconds: Int,
    val bestDate: String,
    val overloadNudge: String?
)

data class PrTrophyItem(
    val exerciseName: String,
    val discipline: String,
    val primaryMetric: String,
    val secondaryMetric: String,
    val achievedDate: String,
    val rankScore: Double
)

data class WeeklyDayHeat(
    val dayLabel: String, // Mon..Sun
    val dateKey: String,
    val isToday: Boolean,
    val trained: Boolean,
    val sessionCount: Int,
    val primaryMuscle: String
)

data class MuscleReadinessItem(
    val muscle: String,
    val sessionsThisWeek: Int,
    val status: String, // Fresh, Primed, Recovering, Trained Today
    val daysSinceTrained: Int?
)

data class WeeklyMuscleHeatMap(
    val days: List<WeeklyDayHeat>,
    val muscles: List<MuscleReadinessItem>,
    val trainedMusclesThisWeek: Set<String>
)

object TrainingIntelligence {

    val CANONICAL_MUSCLES = listOf("Chest", "Back", "Shoulders", "Arms", "Legs", "Core")

    fun formatMinutesOfDay(minutes: Int, use24Hour: Boolean = false): String {
        val safe = ((minutes % 1440) + 1440) % 1440
        val hour24 = safe / 60
        val min = safe % 60
        if (use24Hour) {
            return String.format(Locale.US, "%02d:%02d", hour24, min)
        }
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, min, amPm)
    }

    fun formatHydration(liters: Double, unit: String): String {
        return if (unit == "oz") {
            val oz = (liters * 33.814).roundToInt()
            "$oz oz"
        } else {
            String.format(Locale.US, "%.2fL", liters)
        }
    }

    fun calculateSleepHours(bedtimeMinutes: Int, wakeMinutes: Int): Double {
        val bed = ((bedtimeMinutes % 1440) + 1440) % 1440
        val wake = ((wakeMinutes % 1440) + 1440) % 1440
        val diff = if (wake > bed) wake - bed else (1440 - bed) + wake
        val clamped = diff.coerceIn(30, 18 * 60)
        return ((clamped / 60.0) * 10.0).roundToInt() / 10.0
    }

    private fun dateKeyOffset(daysOffset: Int): String {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysOffset)
        }
        return DateUtils.localDateKey(cal)
    }

    /**
     * Realistic adaptive 6-factor biometric Wellness & Readiness scorer:
     * - Sleep Duration & Deep/REM Stages (30%)
     * - HRV RMSSD Recovery (25%)
     * - Resting Heart Rate vs. Personal Baseline (15%)
     * - SpO2 Blood Oxygenation (10%)
     * - Hydration & Mood (10%)
     * - 48h Training Load Balance (10%)
     * Missing watch signals automatically redistribute weight proportionally.
     */
    fun computeDailyReadiness(
        todayWellness: WellnessLog?,
        workouts: List<WorkoutLog>,
        sleepTargetHours: Double = 8.0,
        restingHrBaselineBpm: Int = 62,
        referenceDateKey: String = DateUtils.localDateKey()
    ): DailyReadiness {
        val safeSleepTarget = sleepTargetHours.coerceIn(5.0, 11.0)
        val sleepHours = todayWellness?.sleepHours ?: 0.0
        val waterLiters = todayWellness?.effectiveWaterLiters ?: 0.0
        val waterTarget = todayWellness?.effectiveWaterTargetLiters ?: 3.0

        val deepMin = todayWellness?.deepSleepMinutes
        val remMin = todayWellness?.remSleepMinutes
        val lightMin = todayWellness?.lightSleepMinutes
        val totalStageMin = (deepMin ?: 0) + (remMin ?: 0) + (lightMin ?: 0)
        val restorativePct = if (totalStageMin >= 60 && (deepMin != null || remMin != null)) {
            (((deepMin ?: 0) + (remMin ?: 0)).toDouble() / totalStageMin.toDouble() * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
        } else null

        val sleepDurationScore = if (todayWellness == null) {
            58
        } else {
            ((sleepHours / safeSleepTarget).coerceIn(0.0, 1.06) * 100.0).roundToInt().coerceIn(0, 100)
        }
        val sleepScore = if (restorativePct != null) {
            // Ideal restorative (Deep + REM) ratio is ~38-45% of total sleep
            val stageScore = ((restorativePct / 42.0).coerceIn(0.25, 1.08) * 100.0).roundToInt().coerceIn(0, 100)
            (sleepDurationScore * 0.72 + stageScore * 0.28).roundToInt().coerceIn(0, 100)
        } else {
            sleepDurationScore
        }

        val hydrationBase = ((waterLiters / waterTarget).coerceIn(0.0, 1.0) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
        val moodDelta = when (todayWellness?.mood) {
            "Great" -> 8
            "Good" -> 3
            "Tired" -> -12
            else -> 0
        }
        val hydrationScore = (hydrationBase + moodDelta).coerceIn(10, 100)

        // HRV RMSSD score (typical athletic range 20..110ms)
        val hrvScore = todayWellness?.hrvRmssdMs?.let { rmssd ->
            when {
                rmssd >= 75.0 -> 96
                rmssd >= 55.0 -> (80.0 + ((rmssd - 55.0) / 20.0) * 16.0).roundToInt()
                rmssd >= 35.0 -> (58.0 + ((rmssd - 35.0) / 20.0) * 22.0).roundToInt()
                rmssd >= 20.0 -> (34.0 + ((rmssd - 20.0) / 15.0) * 24.0).roundToInt()
                else -> 28
            }.coerceIn(20, 100)
        }

        // Resting HR score relative to personal baseline (lower than baseline = strong recovery; higher = strain)
        val rhrScore = todayWellness?.restingHeartRateBpm?.let { rhr ->
            val delta = rhr - restingHrBaselineBpm.coerceIn(40, 95)
            when {
                delta <= -4 -> 98
                delta <= 0 -> (90 - delta * 2)
                delta <= 5 -> (90 - delta * 4)
                delta <= 12 -> (70 - (delta - 5) * 4)
                else -> 36
            }.coerceIn(25, 100)
        }

        // SpO2 Blood Oxygenation score (97-100 optimal; <95 notable recovery dip)
        val spo2Score = todayWellness?.spo2Percent?.let { spo2 ->
            when {
                spo2 >= 98.0 -> 100
                spo2 >= 96.5 -> 92
                spo2 >= 95.0 -> 82
                spo2 >= 93.0 -> 64
                else -> 40
            }
        }

        val refCal = DateUtils.parseDateKey(referenceDateKey) ?: DateUtils.todayCalendar()
        val day0 = DateUtils.localDateKey(refCal)
        val day1 = DateUtils.localDateKey(DateUtils.addDays(refCal, -1))
        val day2 = DateUtils.localDateKey(DateUtils.addDays(refCal, -2))
        val recentSet = setOf(day0, day1, day2)
        val recentDates = workouts.filter { it.date in recentSet }.map { it.date }.distinct()
        val recentSessions48h = workouts.count { it.date == day0 || it.date == day1 }

        val recoveryScore = when {
            recentDates.size >= 3 && recentSessions48h >= 8 -> 62
            recentDates.size >= 3 -> 74
            recentDates.size == 2 -> 86
            recentDates.size == 1 -> 94
            else -> 98
        }

        // Morning Recovery Check-In score (Phone-only or smartwatch: Energy 1..3, Soreness 1..3, Stress 1..3)
        val morningCheckInScore: Int? = todayWellness?.takeIf { it.hasMorningCheckIn }?.let { w ->
            val parts = mutableListOf<Int>()
            w.morningEnergy?.let { e ->
                parts.add(when (e.coerceIn(1, 3)) { 3 -> 96; 2 -> 74; else -> 44 })
            }
            w.muscleSoreness?.let { s ->
                // 1=Fresh (high readiness), 2=Moderate, 3=Sore (lower readiness)
                parts.add(when (s.coerceIn(1, 3)) { 1 -> 95; 2 -> 72; else -> 42 })
            }
            w.stressLevel?.let { st ->
                // 1=Calm (high readiness), 2=Normal, 3=High stress (lower readiness)
                parts.add(when (st.coerceIn(1, 3)) { 1 -> 96; 2 -> 74; else -> 40 })
            }
            if (parts.isEmpty()) null else parts.average().roundToInt().coerceIn(25, 100)
        }

        // Adaptive weighted blend: redistribute weights across available signals
        val weightedTerms = mutableListOf<Pair<Int, Double>>()
        weightedTerms.add(sleepScore to 0.30)
        if (hrvScore != null) weightedTerms.add(hrvScore to 0.25)
        if (rhrScore != null) weightedTerms.add(rhrScore to 0.15)
        if (spo2Score != null) weightedTerms.add(spo2Score to 0.10)
        if (morningCheckInScore != null) weightedTerms.add(morningCheckInScore to 0.20)
        weightedTerms.add(hydrationScore to 0.10)
        weightedTerms.add(recoveryScore to 0.10)

        val totalWeight = weightedTerms.sumOf { it.second }.coerceAtLeast(0.01)
        val rawScore = (weightedTerms.sumOf { it.first * it.second } / totalWeight)
            .roundToInt()
            .coerceIn(15, 100)

        val biometricSignals = listOfNotNull(hrvScore, rhrScore, spo2Score).size
        val checkInBonus = if (morningCheckInScore != null) 1 else 0
        val signalCount = (if (todayWellness != null) 3 else 1) + biometricSignals + checkInBonus
        val isBiometricBacked = biometricSignals > 0 || restorativePct != null ||
            (todayWellness?.heartRateBpm != null) || morningCheckInScore != null

        val (band, guidance) = when {
            rawScore >= 84 -> "Peak" to "Heavy lifts & PRs"
            rawScore >= 68 -> "Primed" to "Train on plan"
            rawScore >= 52 -> "Steady" to "Moderate volume"
            else -> "Recover" to "Rest & mobility"
        }

        return DailyReadiness(
            score = rawScore,
            band = band,
            guidance = guidance,
            sleepScore = sleepScore,
            hydrationScore = hydrationScore,
            recoveryScore = recoveryScore,
            recentSessions48h = recentSessions48h,
            hrvScore = hrvScore,
            rhrScore = rhrScore,
            spo2Score = spo2Score,
            sleepStageQualityPct = restorativePct,
            morningCheckInScore = morningCheckInScore,
            signalCount = signalCount.coerceIn(1, 7),
            maxSignals = 7,
            isBiometricBacked = isBiometricBacked
        )
    }

    fun buildSevenDayBiometricTrends(
        logs: List<WellnessLog>,
        workouts: List<WorkoutLog>,
        sleepTargetHours: Double = 8.0,
        restingHrBaselineBpm: Int = 62
    ): List<BiometricTrendPoint> {
        val byDate = logs.associateBy { it.date }
        val todayCal = DateUtils.todayCalendar()
        val todayKey = DateUtils.localDateKey(todayCal)
        val dayLabels = listOf("S", "M", "T", "W", "T", "F", "S")

        return (-6..0).map { offset ->
            val cal = DateUtils.addDays(todayCal, offset)
            val key = DateUtils.localDateKey(cal)
            val log = byDate[key]
            val readiness = log?.let {
                computeDailyReadiness(
                    todayWellness = it,
                    workouts = workouts,
                    sleepTargetHours = sleepTargetHours,
                    restingHrBaselineBpm = restingHrBaselineBpm,
                    referenceDateKey = key
                ).score
            }
            BiometricTrendPoint(
                dayLabel = dayLabels[DateUtils.dayOfWeekJs(cal).coerceIn(0, 6)],
                dateKey = key,
                isToday = key == todayKey,
                readinessScore = readiness,
                sleepHours = log?.sleepHours,
                restingHrBpm = log?.restingHeartRateBpm,
                hrvRmssdMs = log?.hrvRmssdMs,
                spo2Percent = log?.spo2Percent
            )
        }
    }

    fun normalizeExerciseKey(name: String): String {
        return name.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), " ").trim()
    }

    fun inferMuscleGroup(exerciseName: String): String {
        val lower = exerciseName.lowercase(Locale.US)
        return when {
            listOf("bench", "chest", "push-up", "pushup", "push up", "dip", "fly", "pec", "incline press").any { it in lower } -> "Chest"
            listOf("pull-up", "pullup", "pull up", "chin-up", "row", "lat", "deadlift", "back", "muscle-up", "front lever", "pulldown", "face pull").any { it in lower } -> "Back"
            listOf("shoulder", "ohp", "overhead", "handstand", "pike", "lateral raise", "delt", "military", "arnold").any { it in lower } -> "Shoulders"
            listOf("curl", "tricep", "bicep", "skull", "hammer", "pushdown", "preacher", "extension").any { it in lower } -> "Arms"
            listOf("squat", "lunge", "leg", "rdl", "calf", "glute", "pistol", "bulgarian", "hip thrust", "hamstring").any { it in lower } -> "Legs"
            listOf("plank", "l-sit", "crunch", "core", "ab", "hollow", "leg raise", "dragon flag", "russian twist").any { it in lower } -> "Core"
            else -> "Full Body"
        }
    }

    fun inferDiscipline(log: WorkoutLog): String {
        if (log.discipline in TrainingDiscipline.MODES) return log.discipline
        val lower = log.exercise.lowercase(Locale.US)
        val caliKeywords = listOf(
            "push-up", "pushup", "pull-up", "pullup", "chin-up", "dip", "handstand",
            "muscle-up", "l-sit", "plank", "hollow", "pistol", "pike", "archer",
            "front lever", "human flag", "calisthenics", "inverted row", "bodyweight"
        )
        return when {
            log.holdSeconds > 0 || (log.weight <= 0.0 && caliKeywords.any { it in lower }) -> TrainingDiscipline.CALISTHENICS
            log.weight > 0.0 && log.reps in 1..6 -> TrainingDiscipline.STRENGTH
            log.weight > 0.0 -> TrainingDiscipline.HYPERTROPHY
            else -> TrainingDiscipline.CALISTHENICS
        }
    }

    fun epleyOneRepMax(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return ((weightKg * (1.0 + reps / 30.0)) * 10.0).roundToInt() / 10.0
    }

    fun buildExerciseRecordIndex(workouts: List<WorkoutLog>): Map<String, ExerciseRecordInfo> {
        if (workouts.isEmpty()) return emptyMap()
        val grouped = workouts.groupBy { normalizeExerciseKey(it.exercise) }
        val result = mutableMapOf<String, ExerciseRecordInfo>()

        for ((key, logs) in grouped) {
            if (key.isBlank()) continue
            val sortedLatest = logs.sortedByDescending { it.date }
            val latest = sortedLatest.first()
            val discipline = inferDiscipline(latest)

            val bestWeightLog = logs.maxByOrNull { it.weight }
            val bestWeight = bestWeightLog?.weight ?: 0.0
            val bestWeightReps = bestWeightLog?.reps ?: 0

            val bestE1rmLog = logs.maxByOrNull { epleyOneRepMax(it.weight, it.reps) }
            val bestE1rm = bestE1rmLog?.let { epleyOneRepMax(it.weight, it.reps) } ?: 0.0

            val bestBwRepsLog = logs.maxByOrNull { it.reps }
            val bestBwReps = bestBwRepsLog?.reps ?: 0

            val bestHoldLog = logs.maxByOrNull { it.holdSeconds }
            val bestHold = bestHoldLog?.holdSeconds ?: 0

            val bestDate = when {
                bestWeight > 0.0 -> bestE1rmLog?.date ?: latest.date
                bestHold > 0 -> bestHoldLog?.date ?: latest.date
                else -> bestBwRepsLog?.date ?: latest.date
            }

            val overloadNudge = when {
                latest.holdSeconds >= 30 -> "+5s hold ready"
                latest.weight > 0.0 && latest.reps >= 10 -> "+2.5 kg ready"
                latest.weight > 0.0 && latest.reps >= 5 && discipline == TrainingDiscipline.STRENGTH -> "+2.5 kg ready"
                latest.weight <= 0.0 && latest.reps >= 12 -> "+2 reps or harder progression"
                else -> null
            }

            result[key] = ExerciseRecordInfo(
                exerciseName = latest.exercise,
                normalizedKey = key,
                discipline = discipline,
                lastWeightKg = latest.weight,
                lastReps = latest.reps,
                lastSets = latest.sets,
                lastHoldSeconds = latest.holdSeconds,
                lastDate = latest.date,
                bestWeightKg = bestWeight,
                bestWeightReps = bestWeightReps,
                estimatedOneRepMaxKg = bestE1rm,
                bestBodyweightReps = bestBwReps,
                bestHoldSeconds = bestHold,
                bestDate = bestDate,
                overloadNudge = overloadNudge
            )
        }
        return result
    }

    fun isNewPr(
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        holdSeconds: Int,
        index: Map<String, ExerciseRecordInfo>
    ): Boolean {
        val existing = index[normalizeExerciseKey(exerciseName)] ?: return false
        return when {
            holdSeconds > 0 -> holdSeconds > existing.bestHoldSeconds
            weightKg > 0.0 -> {
                val candidate1Rm = epleyOneRepMax(weightKg, reps)
                weightKg > existing.bestWeightKg || candidate1Rm > existing.estimatedOneRepMaxKg
            }
            else -> reps > existing.bestBodyweightReps
        }
    }

    fun buildTrophyWall(workouts: List<WorkoutLog>, weightUnit: String = "kg"): List<PrTrophyItem> {
        val index = buildExerciseRecordIndex(workouts)
        val factor = if (weightUnit == "lbs") 2.20462 else 1.0
        val unitLabel = if (weightUnit == "lbs") "lb" else "kg"

        return index.values.map { rec ->
            when {
                rec.bestHoldSeconds > 0 -> PrTrophyItem(
                    exerciseName = rec.exerciseName,
                    discipline = TrainingDiscipline.CALISTHENICS,
                    primaryMetric = "${rec.bestHoldSeconds}s hold",
                    secondaryMetric = "Bodyweight skill PR",
                    achievedDate = rec.bestDate,
                    rankScore = rec.bestHoldSeconds.toDouble()
                )
                rec.bestWeightKg > 0.0 -> {
                    val topWeight = (rec.bestWeightKg * factor).roundToInt()
                    val e1rm = (rec.estimatedOneRepMaxKg * factor).roundToInt()
                    PrTrophyItem(
                        exerciseName = rec.exerciseName,
                        discipline = rec.discipline,
                        primaryMetric = "$topWeight $unitLabel × ${rec.bestWeightReps}",
                        secondaryMetric = "Est. 1RM $e1rm $unitLabel",
                        achievedDate = rec.bestDate,
                        rankScore = rec.estimatedOneRepMaxKg
                    )
                }
                else -> PrTrophyItem(
                    exerciseName = rec.exerciseName,
                    discipline = TrainingDiscipline.CALISTHENICS,
                    primaryMetric = "${rec.bestBodyweightReps} reps",
                    secondaryMetric = "Max bodyweight set",
                    achievedDate = rec.bestDate,
                    rankScore = rec.bestBodyweightReps.toDouble() * 2.0
                )
            }
        }.sortedByDescending { it.rankScore }
    }

    fun buildWeeklyMuscleHeatMap(workouts: List<WorkoutLog>): WeeklyMuscleHeatMap {
        val today = DateUtils.localDateKey()
        val cal = Calendar.getInstance()
        val dow = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun, 2=Mon .. 7=Sat
        val offsetFromMonday = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY

        val weekDays = (0..6).map { idx ->
            val dateKey = dateKeyOffset(idx - offsetFromMonday)
            val dayLogs = workouts.filter { it.date == dateKey }
            val topMuscle = dayLogs
                .map { inferMuscleGroup(it.exercise) }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                ?: "Rest"
            WeeklyDayHeat(
                dayLabel = AppConstants.MON_FIRST_WEEKDAYS[idx],
                dateKey = dateKey,
                isToday = dateKey == today,
                trained = dayLogs.isNotEmpty(),
                sessionCount = dayLogs.size,
                primaryMuscle = topMuscle
            )
        }

        val weekDateSet = weekDays.map { it.dateKey }.toSet()
        val weekLogs = workouts.filter { it.date in weekDateSet }
        val trainedMusclesThisWeek = weekLogs.map { inferMuscleGroup(it.exercise) }.toSet()

        val last7Map: Map<String, Int> = (0..6).associate { daysAgo ->
            dateKeyOffset(-daysAgo) to daysAgo
        }

        val muscles = CANONICAL_MUSCLES.map { muscle ->
            val sessionsThisWeek = weekLogs.count { inferMuscleGroup(it.exercise) == muscle }
            val mostRecentDaysAgo = workouts
                .filter { inferMuscleGroup(it.exercise) == muscle && it.date in last7Map }
                .minOfOrNull { last7Map[it.date] ?: 7 }

            val status = when (mostRecentDaysAgo) {
                0 -> "Trained Today"
                1 -> "Recovering"
                2 -> "Primed"
                else -> "Fresh"
            }

            MuscleReadinessItem(
                muscle = muscle,
                sessionsThisWeek = sessionsThisWeek,
                status = status,
                daysSinceTrained = mostRecentDaysAgo
            )
        }

        return WeeklyMuscleHeatMap(
            days = weekDays,
            muscles = muscles,
            trainedMusclesThisWeek = trainedMusclesThisWeek
        )
    }

    fun nextScheduledSplitDay(profile: TrainingProfile, todayKey: String = DateUtils.localDateKey()): SplitDayPlan? {
        if (profile.weeklySplit.isEmpty()) return null
        val index = profile.displayedSplitDayIndex(todayKey)
        return profile.weeklySplit.getOrNull(index) ?: profile.weeklySplit.firstOrNull()
    }

    fun upcomingBonusSplitDay(profile: TrainingProfile): SplitDayPlan? {
        if (profile.weeklySplit.isEmpty()) return null
        val index = profile.nextUpcomingSplitDayIndex()
        return profile.weeklySplit.getOrNull(index) ?: profile.weeklySplit.firstOrNull()
    }

    fun groupWorkoutsIntoSessions(
        workouts: List<WorkoutLog>,
        trainingProfile: TrainingProfile
    ): List<WorkoutSessionSummary> {
        if (workouts.isEmpty()) return emptyList()
        val todayKey = DateUtils.localDateKey()
        val yesterdayKey = DateUtils.localDateKey(DateUtils.addDays(DateUtils.todayCalendar(), -1))
        val parser = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val displayFmt = java.text.SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)

        return workouts
            .groupBy { it.date }
            .entries
            .sortedByDescending { it.key }
            .map { (dateKey, dayLogs) ->
                val totalSets = dayLogs.sumOf { it.sets.coerceAtLeast(1) }
                val totalReps = dayLogs.sumOf { it.sets.coerceAtLeast(1) * it.reps.coerceAtLeast(1) }
                val totalVolumeKg = dayLogs.sumOf { it.sets.coerceAtLeast(1) * it.reps.coerceAtLeast(1) * it.weight.coerceAtLeast(0.0) }
                val dominantDiscipline = dayLogs
                    .map { inferDiscipline(it) }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key
                    ?: trainingProfile.discipline

                val dayExerciseKeys = dayLogs.map { normalizeExerciseKey(it.exercise) }.toSet()
                val matchedSplitTitle = trainingProfile.weeklySplit
                    .maxByOrNull { splitDay ->
                        splitDay.exercises.count { ex -> normalizeExerciseKey(ex.name) in dayExerciseKeys }
                    }
                    ?.takeIf { splitDay ->
                        splitDay.exercises.count { ex -> normalizeExerciseKey(ex.name) in dayExerciseKeys } >= 2
                    }
                    ?.dayTitle

                val muscleCounts = dayLogs
                    .map { inferMuscleGroup(it.exercise) }
                    .groupingBy { it }
                    .eachCount()
                val topMuscles = muscleCounts.entries
                    .sortedByDescending { it.value }
                    .map { it.key }
                    .filter { it != "Full Body" }
                    .take(2)

                val inferredSplit = when {
                    matchedSplitTitle != null -> matchedSplitTitle
                    topMuscles.isEmpty() -> "$dominantDiscipline Session"
                    topMuscles.contains("Chest") && (topMuscles.contains("Shoulders") || topMuscles.contains("Arms")) -> "Push Session"
                    topMuscles.contains("Back") && topMuscles.contains("Arms") -> "Pull Session"
                    topMuscles.contains("Legs") && topMuscles.contains("Core") -> "Legs & Core"
                    topMuscles.size == 1 -> "${topMuscles.first()} Focus"
                    else -> topMuscles.joinToString(" & ")
                }

                val perSetMinutes = when (dominantDiscipline) {
                    TrainingDiscipline.STRENGTH -> 3.0
                    TrainingDiscipline.CALISTHENICS -> 2.3
                    else -> 2.4
                }
                val estMinutes = (totalSets * perSetMinutes + dayLogs.size * 1.5).roundToInt().coerceIn(8, 120)

                val formattedDate = when (dateKey) {
                    todayKey -> "Today"
                    yesterdayKey -> "Yesterday"
                    else -> runCatching {
                        parser.parse(dateKey)?.let { displayFmt.format(it) }
                    }.getOrNull() ?: dateKey
                }

                WorkoutSessionSummary(
                    dateKey = dateKey,
                    formattedDate = formattedDate,
                    splitName = inferredSplit,
                    discipline = dominantDiscipline,
                    estimatedMinutes = estMinutes,
                    totalSets = totalSets,
                    totalReps = totalReps,
                    totalVolumeKg = totalVolumeKg,
                    exercises = dayLogs
                )
            }
    }

    fun buildDeterministicWeeklySplit(profile: TrainingProfile): TrainingProfile {
        val discipline = profile.discipline
        val daysCount = profile.daysPerWeek.coerceIn(3, 6)
        val minutes = profile.sessionLengthMinutes.coerceIn(30, 90)
        val variationsTarget = profile.variationsPerSession.coerceIn(3, 8)
        val kneeSafe = profile.jointSensitivity.equals("Knees", ignoreCase = true)
        val shoulderSafe = profile.jointSensitivity.contains("Shoulder", ignoreCase = true)
        val backSafe = profile.jointSensitivity.contains("Back", ignoreCase = true)
        val bodyweightOnly = profile.equipment.contains("Bodyweight", ignoreCase = true) ||
            discipline == TrainingDiscipline.CALISTHENICS

        val restBase = when (discipline) {
            TrainingDiscipline.STRENGTH -> 150
            TrainingDiscipline.CALISTHENICS -> 90
            else -> 75
        }
        val setsBase = when (profile.experienceLevel) {
            "Beginner" -> 3
            "Advanced" -> 4
            else -> if (minutes >= 60) 4 else 3
        }

        fun ex(name: String, sets: Int = setsBase, reps: Int = 10, hold: Int = 0, rest: Int = restBase, cue: String, swap: String) =
            SplitExerciseItem(
                name = name,
                sets = sets.coerceIn(WorkoutConstraints.MIN_SETS_PER_EXERCISE, WorkoutConstraints.MAX_SETS_PER_EXERCISE),
                reps = reps,
                holdSeconds = hold,
                restSeconds = rest,
                cue = cue,
                swapOption = swap
            )

        val dayTemplates: List<SplitDayPlan> = when {
            discipline == TrainingDiscipline.CALISTHENICS -> listOf(
                SplitDayPlan(
                    dayNumber = 1,
                    dayTitle = "Push Skills & Pressing",
                    focusMuscles = listOf("Chest", "Shoulders", "Arms"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.CALISTHENICS,
                    exercises = listOf(
                        ex(if (shoulderSafe) "Pseudo-Planche Push-Up" else "Pike Push-Up", setsBase, 8, 0, 90, "Lean forward, lock elbows at top", "Incline Push-Up"),
                        ex("Parallel Bar Dips", setsBase, 10, 0, 90, "Control 2s descent, full lockout", "Bench Tricep Dip"),
                        ex("Archer Push-Up", setsBase, 8, 0, 75, "Keep assisting arm straight", "Diamond Push-Up"),
                        ex("Decline Push-Up", setsBase, 12, 0, 75, "Feet elevated for upper chest load", "Push-Up"),
                        ex("Bodyweight Tricep Extension", 3, 12, 0, 60, "Keep upper arms fixed", "Diamond Push-Up"),
                        ex("Hollow Body Hold", 3, 1, 35, 60, "Press lower back firmly into floor", "Forearm Plank"),
                        ex("Plank Shoulder Taps", 3, 16, 0, 60, "Keep hips square and braced", "Side Plank Hold"),
                        ex("Chest Dip", 3, 10, 0, 75, "25° forward lean for lower pecs", "Parallel Bar Dips")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 2,
                    dayTitle = "Pull Skills & Back Control",
                    focusMuscles = listOf("Back", "Arms", "Core"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.CALISTHENICS,
                    exercises = listOf(
                        ex("Strict Pull-Up", setsBase, 8, 0, 120, "Chest to bar, zero kipping", "Underhand Chin-Up"),
                        ex("Australian Inverted Row", setsBase, 12, 0, 75, "Squeeze shoulder blades at peak", "Neutral-Grip Pull-Up"),
                        ex("Wide-Grip Pull-Up", setsBase, 6, 0, 105, "Pull elbows down toward ribs", "Strict Pull-Up"),
                        ex("Underhand Chin-Up", setsBase, 8, 0, 90, "Full hang to chin over bar", "Neutral-Grip Pull-Up"),
                        ex("L-Sit Tuck Hold", 3, 1, 25, 75, "Depress shoulders, drive hips up", "Hanging Leg Raise"),
                        ex("Hanging Leg Raise", 3, 12, 0, 60, "Zero swing on lowering phase", "Dragon Flag Tuck"),
                        ex("Explosive Pull-Up", 3, 5, 0, 120, "Accelerate toward lower chest", "Strict Pull-Up"),
                        ex("Forearm Plank", 3, 1, 45, 45, "Brace core and breathe smoothly", "Hollow Body Hold")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 3,
                    dayTitle = "Lower Power & Core Stability",
                    focusMuscles = listOf("Legs", "Core"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.CALISTHENICS,
                    exercises = listOf(
                        ex(if (kneeSafe) "Reverse Lunge" else "Assisted Pistol Squat", setsBase, 8, 0, 90, "Slow eccentric, steady knee track", "Bulgarian Split Squat"),
                        ex("Nordic Hamstring Curl", setsBase, 6, 0, 120, "Resist gravity smoothly down", "Romanian Deadlift"),
                        ex("Bulgarian Split Squat", setsBase, 10, 0, 75, "Drive cleanly through front heel", "Walking Lunges"),
                        ex("Jump Squat", 3, 12, 0, 75, "Explode upward and land soft", "Sumo Squat"),
                        ex("Single-Leg Calf Raise", 4, 15, 0, 45, "Pause 1s at peak contraction", "Standing Calf Raise"),
                        ex("Dragon Flag Tuck", 3, 8, 0, 90, "Keep ribcage tucked throughout", "Hanging Leg Raise"),
                        ex("Weighted Step-Up", 3, 12, 0, 60, "Drive through elevated heel", "Reverse Lunge"),
                        ex("Side Plank Hold", 3, 1, 40, 45, "Stack hips cleanly in line", "Hollow Body Hold")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 4,
                    dayTitle = "Handstand & Full-Body Flow",
                    focusMuscles = listOf("Shoulders", "Core", "Back"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.CALISTHENICS,
                    exercises = listOf(
                        ex(if (shoulderSafe) "Incline Push-Up" else "Pike Push-Up", 4, 8, 0, 90, "Push tall through shoulders", "Pseudo-Planche Push-Up"),
                        ex("Explosive Pull-Up", setsBase, 5, 0, 120, "Pull fast toward lower chest", "Strict Pull-Up"),
                        ex("Diamond Push-Up", setsBase, 12, 0, 75, "Elbows close to torso", "Push-Up"),
                        ex("Australian Inverted Row", setsBase, 12, 0, 75, "Pause chest at bar for 1s", "Neutral-Grip Pull-Up"),
                        ex("L-Sit Tuck Hold", 3, 1, 25, 60, "Push shoulders down strong", "Hollow Body Hold"),
                        ex("Plank Shoulder Taps", 3, 16, 0, 60, "Zero hip sway per tap", "Forearm Plank"),
                        ex("Bulgarian Split Squat", 3, 10, 0, 75, "Controlled tempo each leg", "Reverse Lunge"),
                        ex("Hanging Leg Raise", 3, 12, 0, 60, "Curl pelvis smoothly up", "Dragon Flag Tuck")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 5,
                    dayTitle = "Upper Endurance & Dips",
                    focusMuscles = listOf("Chest", "Back", "Arms"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.CALISTHENICS,
                    exercises = listOf(
                        ex("Decline Push-Up", setsBase, 15, 0, 75, "3-1-1 controlled tempo", "Push-Up"),
                        ex("Wide-Grip Pull-Up", setsBase, 8, 0, 105, "Lead with elbows down", "Neutral-Grip Pull-Up"),
                        ex("Parallel Bar Dips", setsBase, 10, 0, 90, "Smooth 90° depth and lockout", "Chest Dip"),
                        ex("Bodyweight Tricep Extension", 3, 12, 0, 60, "Keep upper arms fixed", "Bench Tricep Dip"),
                        ex("Underhand Chin-Up", 3, 8, 0, 90, "Squeeze biceps at top", "Strict Pull-Up"),
                        ex("Hanging Leg Raise", 3, 12, 0, 60, "Zero swing on lowering phase", "Hollow Body Hold"),
                        ex("Archer Push-Up", 3, 8, 0, 75, "Control shift side to side", "Diamond Push-Up"),
                        ex("Forearm Plank", 3, 1, 45, 45, "Full-body brace throughout", "Side Plank Hold")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 6,
                    dayTitle = "Athletic Conditioning & Core",
                    focusMuscles = listOf("Legs", "Core", "Shoulders"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.CALISTHENICS,
                    exercises = listOf(
                        ex(if (kneeSafe) "Reverse Lunge" else "Bulgarian Split Squat", setsBase, 10, 0, 75, "Upright torso, drive through heel", "Weighted Step-Up"),
                        ex("Jump Squat", 3, 12, 0, 75, "Explosive hip extension", "Sumo Squat"),
                        ex("Plank Shoulder Taps", 3, 16, 0, 60, "Keep hips completely level", "Forearm Plank"),
                        ex("Side Plank Hold", 3, 1, 40, 45, "Stack hips and ribs cleanly", "Hollow Body Hold"),
                        ex("Push-Up", 3, 18, 0, 60, "Smooth rhythmic cadence", "Incline Push-Up"),
                        ex("Australian Inverted Row", 3, 14, 0, 60, "Crisp scapular squeeze", "Strict Pull-Up"),
                        ex("Single-Leg Calf Raise", 3, 16, 0, 45, "Full range ankle drive", "Standing Calf Raise"),
                        ex("Hollow Body Hold", 3, 1, 35, 45, "Press lower back flat", "L-Sit Tuck Hold")
                    )
                )
            )

            discipline == TrainingDiscipline.STRENGTH -> listOf(
                SplitDayPlan(
                    dayNumber = 1,
                    dayTitle = "Heavy Lower — Squat Focus",
                    focusMuscles = listOf("Legs", "Core"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.STRENGTH,
                    exercises = listOf(
                        ex(if (kneeSafe) "Trap Bar Deadlift" else "Barbell Back Squat", 4, 5, 0, 180, "Brace 360° before descending", "Goblet Squat"),
                        ex(if (backSafe) "Barbell Hip Thrust" else "Romanian Deadlift", 3, 6, 0, 150, "Hinge hips back, neutral spine", "Barbell Hip Thrust"),
                        ex("Bulgarian Split Squat", 3, 8, 0, 120, "Drive knee steady over midfoot", "Walking Lunges"),
                        ex("Front Squat", 3, 5, 0, 150, "High elbows and upright torso", "Pause Squat"),
                        ex("Lying Leg Curl", 3, 10, 0, 75, "Controlled eccentric stretch", "Nordic Hamstring Curl"),
                        ex("Weighted Plank", 3, 1, 45, 75, "Squeeze glutes and brace hard", "Ab Wheel Rollout"),
                        ex("Standing Calf Raise", 4, 12, 0, 60, "Pause 1s at peak contraction", "Single-Leg Calf Raise"),
                        ex("Hanging Leg Raise", 3, 10, 0, 75, "Slow controlled lowering", "Cable Crunch")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 2,
                    dayTitle = "Heavy Upper — Press Focus",
                    focusMuscles = listOf("Chest", "Shoulders", "Arms"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.STRENGTH,
                    exercises = listOf(
                        ex(if (shoulderSafe) "Floor Barbell Press" else "Barbell Bench Press", 4, 5, 0, 180, "Retract scapulae, leg drive on press", "Flat Dumbbell Press"),
                        ex("Weighted Pull-Up", 4, 5, 0, 150, "Full hang to sternum", "Lat Pulldown"),
                        ex(if (shoulderSafe) "Landmine Press" else "Standing Overhead Press", 3, 5, 0, 150, "Tight glutes, press straight overhead", "Seated Dumbbell Shoulder Press"),
                        ex("Close-Grip Bench Press", 3, 6, 0, 120, "Tuck elbows 45 degrees", "Weighted Dips"),
                        ex("Barbell Bent-Over Row", 4, 6, 0, 120, "Crisp pull to lower ribs", "Chest-Supported Row"),
                        ex("Face Pull", 3, 15, 0, 60, "External rotation at finish", "Bent-Over Rear Delt Fly"),
                        ex("Skull Crusher", 3, 10, 0, 75, "Controlled lower behind head", "Rope Tricep Pushdown"),
                        ex("Barbell Bicep Curl", 3, 8, 0, 90, "Zero momentum at shoulders", "Hammer Curl")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 3,
                    dayTitle = "Heavy Posterior — Hinge Focus",
                    focusMuscles = listOf("Back", "Legs", "Core"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.STRENGTH,
                    exercises = listOf(
                        ex(if (backSafe) "Barbell Hip Thrust" else "Conventional Deadlift", 4, 4, 0, 180, "Pull slack out of bar before lift", "Romanian Deadlift"),
                        ex("Pendlay Strict Row", 4, 6, 0, 150, "Explosive pull from floor", "Chest-Supported Row"),
                        ex("Front Squat", 3, 5, 0, 150, "High elbows, upright torso", "Goblet Squat"),
                        ex("Sumo Deadlift", 3, 5, 0, 150, "Wide stance, upright chest", "Trap Bar Deadlift"),
                        ex("Single-Arm Dumbbell Row", 3, 8, 0, 90, "Full lat stretch at bottom", "Seated Cable Row"),
                        ex("Nordic Hamstring Curl", 3, 6, 0, 120, "Control descent smoothly", "Lying Leg Curl"),
                        ex("Ab Wheel Rollout", 3, 10, 0, 75, "Keep ribs tucked throughout", "Weighted Plank"),
                        ex("Hanging Leg Raise", 3, 12, 0, 75, "Zero swing at bottom", "Cable Crunch")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 4,
                    dayTitle = "Upper Strength Accessories",
                    focusMuscles = listOf("Chest", "Back", "Arms"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.STRENGTH,
                    exercises = listOf(
                        ex("Incline Dumbbell Press", 4, 6, 0, 120, "Controlled lower, crisp drive", "Barbell Bench Press"),
                        ex("Chest-Supported Row", 4, 8, 0, 120, "Pause 1s at peak squeeze", "Single-Arm Dumbbell Row"),
                        ex("Weighted Dips", 3, 6, 0, 120, "Slight forward torso lean", "Rope Tricep Pushdown"),
                        ex("Barbell Bicep Curl", 3, 8, 0, 90, "Zero momentum at shoulders", "Hammer Curl"),
                        ex("Push Press", 3, 5, 0, 150, "Crisp dip and lockout", "Standing Overhead Press"),
                        ex("Close-Grip Lat Pulldown", 3, 8, 0, 90, "Pull V-bar to sternum", "Wide-Grip Pull-Up"),
                        ex("Dumbbell Lateral Raise", 3, 12, 0, 60, "Sweep smoothly outward", "Cable Lateral Raise"),
                        ex("Overhead Tricep Extension", 3, 10, 0, 75, "Full long-head stretch", "Skull Crusher")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 5,
                    dayTitle = "Power Speed & Weak Points",
                    focusMuscles = listOf("Legs", "Shoulders", "Back"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.STRENGTH,
                    exercises = listOf(
                        ex("Pause Squat", 4, 4, 0, 150, "2-second dead pause in hole", "Barbell Back Squat"),
                        ex("Floor Barbell Press", 4, 5, 0, 150, "Explosive drive off floor", "Flat Dumbbell Press"),
                        ex("Face Pull", 3, 15, 0, 60, "External rotation at finish", "Bent-Over Rear Delt Fly"),
                        ex("Hanging Leg Raise", 3, 10, 0, 75, "Slow controlled lowering", "Cable Crunch"),
                        ex("Romanian Deadlift", 3, 8, 0, 120, "Deep hamstring stretch", "Barbell Hip Thrust"),
                        ex("Neutral-Grip Pull-Up", 3, 8, 0, 105, "Strict dead hang start", "Lat Pulldown"),
                        ex("Arnold Dumbbell Press", 3, 8, 0, 90, "Smooth rotational arc", "Seated Dumbbell Shoulder Press"),
                        ex("Weighted Plank", 3, 1, 45, 60, "Brace core 360°", "Forearm Plank")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 6,
                    dayTitle = "Grip, Core & Conditioning",
                    focusMuscles = listOf("Core", "Back", "Arms"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.STRENGTH,
                    exercises = listOf(
                        ex("Underhand Chin-Up", 4, 6, 0, 120, "Strict dead hang start", "Lat Pulldown"),
                        ex("Hammer Curl", 3, 10, 0, 75, "Neutral wrist alignment", "EZ-Bar Bicep Curl"),
                        ex("Trap Bar Deadlift", 4, 6, 0, 150, "Explosive leg drive off floor", "Romanian Deadlift"),
                        ex("Close-Grip Bench Press", 3, 8, 0, 120, "Controlled lockout", "Weighted Dips"),
                        ex("Ab Wheel Rollout", 3, 10, 0, 75, "Strict posterior tilt", "Weighted Plank"),
                        ex("Side Plank Hold", 3, 1, 40, 60, "Resist lateral sag", "Forearm Plank"),
                        ex("Seated Cable Row", 3, 10, 0, 90, "Pause 1s at sternum", "Chest-Supported Row"),
                        ex("Standing Calf Raise", 4, 15, 0, 45, "Full range stretch", "Single-Leg Calf Raise")
                    )
                )
            )

            else -> listOf( // Hypertrophy & Hybrid
                SplitDayPlan(
                    dayNumber = 1,
                    dayTitle = "Push — Chest, Shoulders & Triceps",
                    focusMuscles = listOf("Chest", "Shoulders", "Arms"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.HYPERTROPHY,
                    exercises = listOf(
                        ex(if (bodyweightOnly) "Decline Push-Up" else "Incline Dumbbell Press", setsBase, 10, 0, 90, "Deep stretch at bottom, 2s eccentric", "Barbell Bench Press"),
                        ex(if (shoulderSafe) "Floor Barbell Press" else "Flat Dumbbell Press", setsBase, 10, 0, 90, "Drive elbows cleanly together", "Cable Chest Fly"),
                        ex("Dumbbell Lateral Raise", 4, 15, 0, 60, "Sweep smoothly outward", "Cable Lateral Raise"),
                        ex("Overhead Tricep Extension", 3, 12, 0, 60, "Full long-head stretch", "Rope Tricep Pushdown"),
                        ex("Cable Chest Fly", 3, 12, 0, 60, "Squeeze inner chest 1s", "Chest Dip"),
                        ex("Seated Dumbbell Shoulder Press", 3, 10, 0, 90, "Smooth vertical arc", "Arnold Dumbbell Press"),
                        ex("Rope Tricep Pushdown", 3, 12, 0, 60, "Flare rope out at lockout", "Skull Crusher"),
                        ex("Chest Dip", 3, 10, 0, 75, "25° forward lean", "Parallel Bar Dips")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 2,
                    dayTitle = "Pull — Back & Biceps",
                    focusMuscles = listOf("Back", "Arms"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.HYPERTROPHY,
                    exercises = listOf(
                        ex(if (bodyweightOnly) "Strict Pull-Up" else "Lat Pulldown", setsBase, 10, 0, 90, "Drive elbows into ribs", "Wide-Grip Pull-Up"),
                        ex(if (backSafe) "Chest-Supported Row" else "Seated Cable Row", setsBase, 12, 0, 90, "Full scapular protraction & squeeze", "Single-Arm Dumbbell Row"),
                        ex("Face Pull", 3, 15, 0, 60, "Pull to forehead level", "Bent-Over Rear Delt Fly"),
                        ex("Incline Dumbbell Curl", 3, 12, 0, 60, "Keep elbows pinned back", "Hammer Curl"),
                        ex("Single-Arm Dumbbell Row", 3, 10, 0, 75, "Pull toward hip for lats", "Barbell Bent-Over Row"),
                        ex("Straight-Arm Pulldown", 3, 12, 0, 60, "Locked arms, pure lat sweep", "Close-Grip Lat Pulldown"),
                        ex("Hammer Curl", 3, 12, 0, 60, "Controlled 3s lowering", "EZ-Bar Bicep Curl"),
                        ex("Bent-Over Rear Delt Fly", 3, 15, 0, 45, "Open wide for rear delts", "Face Pull")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 3,
                    dayTitle = "Legs & Core Sculpt",
                    focusMuscles = listOf("Legs", "Core"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.HYPERTROPHY,
                    exercises = listOf(
                        ex(if (kneeSafe) "Romanian Deadlift" else "Barbell Back Squat", setsBase, 10, 0, 120, "Controlled depth, explosive stand", "Goblet Squat"),
                        ex("Romanian Deadlift", setsBase, 10, 0, 105, "Stretch hamstrings with soft knees", "Lying Leg Curl"),
                        ex("Walking Lunges", 3, 12, 0, 90, "Long stride, upright chest", "Bulgarian Split Squat"),
                        ex("Lying Leg Curl", 3, 12, 0, 75, "Press hips into pad", "Nordic Hamstring Curl"),
                        ex("Standing Calf Raise", 4, 15, 0, 45, "Pause 1s at peak", "Single-Leg Calf Raise"),
                        ex("Hanging Leg Raise", 3, 15, 0, 60, "Curl pelvis at top", "Cable Crunch"),
                        ex("Barbell Hip Thrust", 3, 12, 0, 90, "1s glute squeeze at top", "Sumo Squat"),
                        ex("Cable Crunch", 3, 15, 0, 60, "Flex spine cleanly", "Forearm Plank")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 4,
                    dayTitle = "Upper Hypertrophy Density",
                    focusMuscles = listOf("Chest", "Back", "Shoulders"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.HYPERTROPHY,
                    exercises = listOf(
                        ex("Cable Chest Fly", setsBase, 12, 0, 75, "Squeeze inner chest for 1s", "Incline Dumbbell Press"),
                        ex("Single-Arm Dumbbell Row", setsBase, 10, 0, 75, "Pull hip-ward for lat bias", "Chest-Supported Row"),
                        ex("Seated Dumbbell Shoulder Press", 3, 10, 0, 90, "Smooth arc without shrugging", "Arnold Dumbbell Press"),
                        ex("Hammer Curl", 3, 12, 0, 60, "Slow 3s lowering phase", "Dumbbell Bicep Curl"),
                        ex("Close-Grip Lat Pulldown", 3, 10, 0, 75, "V-bar to sternum", "Lat Pulldown"),
                        ex("Cable Lateral Raise", 4, 15, 0, 45, "Constant side-delt tension", "Dumbbell Lateral Raise"),
                        ex("Rope Tricep Pushdown", 3, 12, 0, 60, "Lockout clean at bottom", "Overhead Tricep Extension"),
                        ex("Face Pull", 3, 15, 0, 60, "External rotation finish", "Bent-Over Rear Delt Fly")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 5,
                    dayTitle = "Arms, Delts & Core Polish",
                    focusMuscles = listOf("Arms", "Shoulders", "Core"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.HYPERTROPHY,
                    exercises = listOf(
                        ex("Cable Lateral Raise", 4, 15, 0, 45, "Constant side-delt tension", "Dumbbell Lateral Raise"),
                        ex("EZ-Bar Bicep Curl", 3, 12, 0, 60, "Full extension at bottom", "Incline Dumbbell Curl"),
                        ex("Rope Tricep Pushdown", 3, 12, 0, 60, "Flare rope out at bottom", "Skull Crusher"),
                        ex("Cable Crunch", 3, 15, 0, 60, "Flex spine cleanly", "Forearm Plank"),
                        ex("Arnold Dumbbell Press", 3, 10, 0, 75, "Full front-to-side delt arc", "Seated Dumbbell Shoulder Press"),
                        ex("Hammer Curl", 3, 12, 0, 60, "Neutral wrist brachialis focus", "Dumbbell Bicep Curl"),
                        ex("Overhead Tricep Extension", 3, 12, 0, 60, "Deep overhead stretch", "Bodyweight Tricep Extension"),
                        ex("Hanging Leg Raise", 3, 12, 0, 60, "Zero momentum swing", "Hollow Body Hold")
                    )
                ),
                SplitDayPlan(
                    dayNumber = 6,
                    dayTitle = "Lower Posterior & Glutes",
                    focusMuscles = listOf("Legs", "Core"),
                    estimatedMinutes = minutes,
                    discipline = TrainingDiscipline.HYPERTROPHY,
                    exercises = listOf(
                        ex("Barbell Hip Thrust", setsBase, 10, 0, 90, "Pause 1s at full hip extension", "Romanian Deadlift"),
                        ex("Bulgarian Split Squat", 3, 10, 0, 90, "Slight forward lean for glutes", "Weighted Step-Up"),
                        ex("Romanian Deadlift", 3, 10, 0, 90, "Deep hamstring stretch", "Lying Leg Curl"),
                        ex("Standing Calf Raise", 4, 15, 0, 45, "Full stretch at bottom", "Single-Leg Calf Raise"),
                        ex("Sumo Squat", 3, 12, 0, 90, "Wide stance glute & adductor drive", "Goblet Squat"),
                        ex("Forearm Plank", 3, 1, 45, 60, "Brace core and breathe smoothly", "Hollow Body Hold"),
                        ex("Reverse Lunge", 3, 12, 0, 75, "Knee-friendly controlled reps", "Walking Lunges"),
                        ex("Side Plank Hold", 3, 1, 40, 45, "Stack hips cleanly", "Cable Crunch")
                    )
                )
            )
        }

        val selectedDays = dayTemplates.take(daysCount).map { day ->
            day.copy(exercises = day.exercises.take(variationsTarget))
        }
        val summary = "${profile.preferredSplit} · ${daysCount}d/wk · ${variationsTarget} variations · $discipline"
        return profile.copy(
            onboardingCompleted = true,
            variationsPerSession = variationsTarget,
            planSummary = summary,
            weeklySplit = selectedDays
        )
    }

    fun estimateWorkoutDurationMinutes(
        sets: Int,
        holdSeconds: Int = 0,
        explicitDurationMinutes: Int = 0,
        activityCategory: String = WorkoutActivityCategory.STRENGTH
    ): Int {
        if (explicitDurationMinutes > 0) return explicitDurationMinutes.coerceIn(1, 360)
        val safeSets = sets.coerceIn(WorkoutConstraints.MIN_SETS_PER_EXERCISE, WorkoutConstraints.MAX_SETS_PER_EXERCISE)
        return when {
            holdSeconds > 0 -> (((holdSeconds + 60) * safeSets) / 60.0).roundToInt().coerceAtLeast(3)
            activityCategory == WorkoutActivityCategory.CARDIO_HIIT -> (safeSets * 4).coerceAtLeast(10)
            activityCategory == WorkoutActivityCategory.SPORTS_CUSTOM -> (safeSets * 5).coerceAtLeast(15)
            else -> (safeSets * 3).coerceAtLeast(3)
        }
    }

    /**
     * Transparent MET-based calorie burn equation:
     * Calories = EffectiveMET × BodyWeight(kg) × Duration(hours)
     * Dynamically adjusted by completed set volume and activity intensity.
     */
    fun calculateWorkoutCaloriesBurned(
        bodyWeightKg: Double,
        durationMinutes: Int,
        sets: Int,
        activityCategory: String = WorkoutActivityCategory.STRENGTH,
        discipline: String = TrainingDiscipline.HYPERTROPHY
    ): Int {
        val safeWeight = if (bodyWeightKg.isFinite()) {
            bodyWeightKg.coerceIn(WorkoutConstraints.MIN_BODY_WEIGHT_KG, WorkoutConstraints.MAX_BODY_WEIGHT_KG)
        } else {
            WorkoutConstraints.DEFAULT_BODY_WEIGHT_KG
        }
        val effectiveDurationMin = estimateWorkoutDurationMinutes(
            sets = sets.coerceAtLeast(1),
            explicitDurationMinutes = durationMinutes,
            activityCategory = activityCategory
        )
        val baseMet = WorkoutActivityCategory.metFor(activityCategory, discipline)
        val clampedSets = sets.coerceIn(0, WorkoutConstraints.MAX_SETS_PER_EXERCISE)
        val intensityFactor = when (activityCategory) {
            WorkoutActivityCategory.STRENGTH -> 1.0 + ((clampedSets - 3).coerceAtLeast(0) * 0.05)
            else -> if (effectiveDurationMin >= 30) 1.05 else 1.0
        }
        val durationHours = effectiveDurationMin / 60.0
        return (baseMet * intensityFactor * safeWeight * durationHours).roundToInt().coerceAtLeast(1)
    }

    fun effectiveCaloriesForLog(log: WorkoutLog, bodyWeightKg: Double): Int {
        if (log.caloriesBurned > 0) return log.caloriesBurned
        val inferredCategory = log.activityCategory.ifBlank { WorkoutActivityCategory.STRENGTH }
        val duration = estimateWorkoutDurationMinutes(
            sets = log.sets.coerceAtLeast(1),
            holdSeconds = log.holdSeconds,
            explicitDurationMinutes = log.durationMinutes,
            activityCategory = inferredCategory
        )
        return calculateWorkoutCaloriesBurned(
            bodyWeightKg = bodyWeightKg,
            durationMinutes = duration,
            sets = log.sets,
            activityCategory = inferredCategory,
            discipline = log.discipline
        )
    }

    fun buildSessionSummary(
        sessionTitle: String,
        entries: List<WorkoutLog>,
        bodyWeightKg: Double
    ): WorkoutSessionSummaryData {
        val safeWeight = if (bodyWeightKg.isFinite()) {
            bodyWeightKg.coerceIn(WorkoutConstraints.MIN_BODY_WEIGHT_KG, WorkoutConstraints.MAX_BODY_WEIGHT_KG)
        } else {
            WorkoutConstraints.DEFAULT_BODY_WEIGHT_KG
        }
        val totalCalories = entries.sumOf { effectiveCaloriesForLog(it, safeWeight) }
        val totalDuration = entries.sumOf { log ->
            estimateWorkoutDurationMinutes(
                sets = log.sets.coerceAtLeast(1),
                holdSeconds = log.holdSeconds,
                explicitDurationMinutes = log.durationMinutes,
                activityCategory = log.activityCategory.ifBlank { WorkoutActivityCategory.STRENGTH }
            )
        }
        val totalSets = entries.sumOf { it.sets.coerceIn(0, WorkoutConstraints.MAX_SETS_PER_EXERCISE) }
        val totalVolume = entries.sumOf { log ->
            if (log.weight > 0.0 && log.sets > 0 && log.reps > 0) {
                log.weight * log.sets * log.reps
            } else {
                0.0
            }
        }
        return WorkoutSessionSummaryData(
            sessionTitle = sessionTitle.ifBlank { "Training Session" },
            totalCaloriesBurned = totalCalories,
            totalDurationMinutes = totalDuration,
            totalSetsCompleted = totalSets,
            totalVolumeKg = totalVolume,
            bodyWeightKgUsed = safeWeight,
            entries = entries
        )
    }
}
