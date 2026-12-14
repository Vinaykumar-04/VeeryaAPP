package com.example.ai

import android.util.Log
import com.example.BuildConfig
import com.example.data.NutritionGoal
import com.example.data.WorkoutLog
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val TAG = "VeeryaAiService"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

@Serializable
data class GeneratedExercise(
    val name: String,
    val sets: Int,
    val reps: Int,
    val suggestedWeightKg: Double = 0.0,
    val restSeconds: Int = 60,
    val notes: String = "",
    val holdSeconds: Int = 0
)

@Serializable
data class GeneratedWorkoutPlan(
    val planTitle: String,
    val focusSummary: String,
    val estimatedMinutes: Int,
    val exercises: List<GeneratedExercise>
)

@Serializable
data class GeneratedWeeklySplitPayload(
    val planSummary: String,
    val days: List<com.example.data.SplitDayPlan>
)

@Serializable
data class AiFoodEstimate(
    val foodName: String,
    val servingNote: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fats: Int,
    val breakdown: String = ""
)

@Serializable
data class AiWorkoutCalorieEstimate(
    val caloriesBurned: Int,
    val intensityLabel: String = "",
    val breakdown: String = ""
)

class VeeryaAiService {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
        coerceInputValues = true
    }

    private val workoutSchema = Schema.obj(
        properties = mapOf(
            "planTitle" to Schema.string(description = "Concise title for the generated workout session"),
            "focusSummary" to Schema.string(description = "Brief 1-2 sentence rationale including a quick warm-up cue"),
            "estimatedMinutes" to Schema.integer(description = "Total estimated session duration in minutes"),
            "exercises" to Schema.array(
                description = "Ordered list of 4 to 6 exercises for the session",
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Standard exercise name"),
                        "sets" to Schema.integer(description = "Recommended number of working sets (1-8)"),
                        "reps" to Schema.integer(description = "Recommended repetitions per set (1-50)"),
                        "suggestedWeightKg" to Schema.double(description = "Suggested load in kg, or 0 for bodyweight"),
                        "restSeconds" to Schema.integer(description = "Rest interval between sets in seconds"),
                        "notes" to Schema.string(description = "Short form cue or tempo note"),
                        "holdSeconds" to Schema.integer(description = "Hold duration in seconds for isometric calisthenics holds, or 0 for dynamic reps")
                    )
                )
            )
        )
    )

    private val weeklySplitSchema = Schema.obj(
        properties = mapOf(
            "planSummary" to Schema.string(description = "Concise 1-sentence summary of the personalized weekly split"),
            "days" to Schema.array(
                description = "Ordered training days matching the user's daysPerWeek",
                items = Schema.obj(
                    properties = mapOf(
                        "dayNumber" to Schema.integer(description = "1-based day index"),
                        "dayTitle" to Schema.string(description = "Short punchy split day title"),
                        "focusMuscles" to Schema.array(
                            description = "Targeted canonical muscle groups from Chest, Back, Shoulders, Arms, Legs, Core",
                            items = Schema.string()
                        ),
                        "estimatedMinutes" to Schema.integer(description = "Estimated session duration in minutes"),
                        "discipline" to Schema.string(description = "Calisthenics, Hypertrophy, or Strength Training"),
                        "exercises" to Schema.array(
                            description = "4 to 5 tailored exercises for this day",
                            items = Schema.obj(
                                properties = mapOf(
                                    "name" to Schema.string(description = "Exercise name"),
                                    "sets" to Schema.integer(description = "Working sets (2-6)"),
                                    "reps" to Schema.integer(description = "Reps per set (1-30)"),
                                    "holdSeconds" to Schema.integer(description = "Hold seconds for isometric skills, or 0"),
                                    "restSeconds" to Schema.integer(description = "Rest seconds between sets"),
                                    "cue" to Schema.string(description = "Short technique or tempo cue"),
                                    "swapOption" to Schema.string(description = "1-tap joint-safe or equipment-matched alternative exercise name")
                                )
                            )
                        )
                    )
                )
            )
        )
    )

    private val foodNutritionSchema = Schema.obj(
        properties = mapOf(
            "foodName" to Schema.string(description = "Clean standardized meal or food name"),
            "servingNote" to Schema.string(description = "Assumed serving size or portion weight"),
            "calories" to Schema.integer(description = "Estimated total kilocalories (kcal)"),
            "protein" to Schema.integer(description = "Estimated protein in grams"),
            "carbs" to Schema.integer(description = "Estimated total carbohydrates in grams"),
            "fats" to Schema.integer(description = "Estimated total fats in grams"),
            "breakdown" to Schema.string(description = "Concise 1-sentence ingredient and calorie breakdown")
        )
    )

    private val workoutCalorieSchema = Schema.obj(
        properties = mapOf(
            "caloriesBurned" to Schema.integer(description = "Realistic estimated total active kilocalories (kcal) burned during the session"),
            "intensityLabel" to Schema.string(description = "Short 1-2 word intensity label such as Moderate, High, or Peak"),
            "breakdown" to Schema.string(description = "Concise 1-sentence physiological basis considering exercises, volume, rest, and body weight")
        )
    )

    private val workoutSystemInstruction = content {
        text(
            "You are an expert strength, hypertrophy, and calisthenics coach for Veerya Charya. " +
                "Design safe, practical, progressive workouts tailored to the user's selected training mode (Calisthenics, Hypertrophy, or Strength Training), focus, equipment, fitness level, joint considerations, and recent workout history. " +
                "For Calisthenics, emphasize bodyweight skill progressions and set holdSeconds for isometric holds (0 for dynamic reps) and 0 for suggestedWeightKg. " +
                "For Strength Training, emphasize compound lifts with 3-6 reps and longer rests (120-180s). " +
                "For Hypertrophy, emphasize 8-15 reps with controlled tempo and 60-90s rests."
        )
    }

    private val nutritionSystemInstruction = content {
        text(
            "You are an expert registered sports dietitian and nutrition calculator for Veerya Charya. " +
                "Given a user's food or meal description (including international or home-cooked dishes), estimate realistic total calories (kcal), protein (g), carbs (g), and fats (g) using standard USDA/clinical nutrition reference values. " +
                "Make sure calories are consistent with macros (protein*4 + carbs*4 + fats*9). Return whole integers for calories and macros."
        )
    }

    private val workoutCalorieSystemInstruction = content {
        text(
            "You are an exercise physiologist and sports performance analyst for Veerya Charya. " +
                "Estimate realistic total active kilocalories (kcal) burned for a completed resistance, calisthenics, or HIIT workout session using the athlete's body weight, duration, exercise selection (compound vs isolation), working sets, total tonnage, and rest/conditioning profile. " +
                "Avoid exaggerated fitness-tracker inflation; stay grounded in peer-reviewed MET and energy-expenditure physiology. Return a whole integer for caloriesBurned."
        )
    }

    private fun workoutConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = workoutSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun weeklySplitConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = weeklySplitSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun nutritionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = foodNutritionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun workoutCalorieConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = workoutCalorieSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryWorkoutModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = workoutConfig(ThinkingLevel.LOW),
            systemInstruction = workoutSystemInstruction
        )
    }

    private val fallbackWorkoutModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = workoutConfig(ThinkingLevel.MINIMAL),
            systemInstruction = workoutSystemInstruction
        )
    }

    private val primarySplitModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = weeklySplitConfig(ThinkingLevel.LOW),
            systemInstruction = workoutSystemInstruction
        )
    }

    private val fallbackSplitModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = weeklySplitConfig(ThinkingLevel.MINIMAL),
            systemInstruction = workoutSystemInstruction
        )
    }

    private val primaryNutritionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = nutritionConfig(ThinkingLevel.LOW),
            systemInstruction = nutritionSystemInstruction
        )
    }

    private val fallbackNutritionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = nutritionConfig(ThinkingLevel.MINIMAL),
            systemInstruction = nutritionSystemInstruction
        )
    }

    private val primaryWorkoutCalorieModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = workoutCalorieConfig(ThinkingLevel.LOW),
            systemInstruction = workoutCalorieSystemInstruction
        )
    }

    private val fallbackWorkoutCalorieModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = workoutCalorieConfig(ThinkingLevel.MINIMAL),
            systemInstruction = workoutCalorieSystemInstruction
        )
    }

private val TOKEN_FAILURE_PHRASES = listOf(
    "firebase token",
    "token invalid",
    "invalid token",
    "token expired",
    "expired token",
    "unauthenticated",
    "unauthorized",
    "app check",
    "appcheck",
    "401",
    "403"
)

private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun isInvalidOrExpiredTokenFailure(e: Exception): Boolean {
        if (e is FirebaseAuthException) return true
        val fullMessage = generateSequence<Throwable>(e) { it.cause }
            .mapNotNull { it.message?.lowercase() }
            .joinToString(" ")
        return TOKEN_FAILURE_PHRASES.any { phrase -> phrase in fullMessage }
    }

    /**
     * Ensures a valid Firebase Auth user exists (signing in anonymously if needed),
     * force-refreshes the Firebase ID token via [com.google.firebase.auth.FirebaseUser.getIdToken],
     * and refreshes App Check if a provider is installed.
     */
    private suspend fun ensureFreshFirebaseTokens(
        forceRefresh: Boolean = true,
        reauthenticateIfInvalid: Boolean = false
    ) {
        try {
            val auth = FirebaseAuth.getInstance()
            var user = auth.currentUser
            if (user == null) {
                user = auth.signInAnonymously().await().user
            }
            if (user != null) {
                try {
                    user.getIdToken(forceRefresh).await()
                } catch (tokenErr: Exception) {
                    if (tokenErr is CancellationException) throw tokenErr
                    if (reauthenticateIfInvalid || tokenErr is FirebaseAuthInvalidUserException) {
                        if (user.isAnonymous) {
                            runCatching { auth.signOut() }
                            auth.signInAnonymously().await().user?.getIdToken(true)?.await()
                        } else {
                            user.getIdToken(true).await()
                        }
                    } else {
                        Log.w(TAG, "ID token refresh warning", tokenErr)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to refresh Firebase Auth session before AI call", e)
        }

        // Safely refresh App Check token when an App Check provider is installed
        runCatching {
            FirebaseAppCheck.getInstance().getAppCheckToken(forceRefresh).await()
        }.onFailure { err ->
            if (err is CancellationException) throw err
        }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        ensureFreshFirebaseTokens(forceRefresh = true)
        var retriedAfterTokenRefresh = false

        suspend fun executePrimary(): T {
            return try {
                withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!retriedAfterTokenRefresh && isInvalidOrExpiredTokenFailure(e)) {
                    retriedAfterTokenRefresh = true
                    Log.w(TAG, "Token/auth rejection detected; force-refreshing Firebase token and retrying once", e)
                    ensureFreshFirebaseTokens(forceRefresh = true, reauthenticateIfInvalid = true)
                    withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
                } else {
                    throw e
                }
            }
        }

        try {
            return executePrimary()
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateWorkoutPlan(
        focus: String,
        equipment: String,
        level: String,
        customNotes: String,
        recentWorkouts: List<WorkoutLog>,
        discipline: String = com.example.data.TrainingDiscipline.HYPERTROPHY,
        variationsPerSession: Int = 5
    ): GeneratedWorkoutPlan {
        val targetVariations = variationsPerSession.coerceIn(3, 8)
        val recentSummary = if (recentWorkouts.isEmpty()) {
            "No prior workouts logged yet."
        } else {
            recentWorkouts.take(6).joinToString("; ") { w ->
                val weightPart = if (w.weight > 0.0) " @ ${w.weight}kg" else " bodyweight"
                "${w.date}: ${w.exercise} ${w.sets}x${w.reps}$weightPart"
            }
        }
        val catalogNames = com.example.data.WorkoutCatalog.canonicalVariationNames().joinToString(", ")

        val prompt = buildString {
            appendLine("Create a tailored $discipline workout session with EXACTLY $targetVariations distinct exercise variations.")
            appendLine("Training Mode: $discipline")
            appendLine("Target Focus: $focus")
            appendLine("Available Equipment: $equipment")
            appendLine("Experience Level: $level")
            appendLine("Variations Per Session: $targetVariations")
            appendLine("Prefer exact names from this Exercise Library so variations match 1:1: $catalogNames")
            if (customNotes.isNotBlank()) {
                appendLine("User Preferences / Constraints: ${customNotes.trim()}")
            }
            appendLine("Recent Logged History: $recentSummary")
        }

        val rawJson = runWithFallback(
            primary = primaryWorkoutModel,
            fallback = fallbackWorkoutModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Empty workout response.")
        }

        val parsed = json.decodeFromString<GeneratedWorkoutPlan>(rawJson)
        return parsed.copy(
            estimatedMinutes = parsed.estimatedMinutes.coerceIn(10, 120),
            exercises = parsed.exercises.take(targetVariations).map { ex ->
                val matched = com.example.data.WorkoutCatalog.resolveMatch(ex.name)
                val canonicalName = if (matched.exactMatch) matched.variation.fullName else ex.name.trim()
                ex.copy(
                    name = canonicalName.ifBlank { matched.variation.fullName },
                    sets = ex.sets.coerceIn(
                        com.example.data.WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                        com.example.data.WorkoutConstraints.MAX_SETS_PER_EXERCISE
                    ),
                    reps = ex.reps.coerceIn(1, 100),
                    suggestedWeightKg = ex.suggestedWeightKg.coerceAtLeast(0.0),
                    restSeconds = ex.restSeconds.coerceIn(15, 300),
                    holdSeconds = ex.holdSeconds.coerceIn(0, 180)
                )
            }
        )
    }

    suspend fun generatePersonalizedWeeklySplit(
        profile: com.example.data.TrainingProfile
    ): com.example.data.TrainingProfile {
        val targetVariations = profile.variationsPerSession.coerceIn(3, 8)
        val catalogNames = com.example.data.WorkoutCatalog.canonicalVariationNames().joinToString(", ")
        val prompt = buildString {
            appendLine("Build a personalized ${profile.daysPerWeek}-day weekly training split from the athlete's 11 onboarding answers:")
            appendLine("1. Training Discipline: ${profile.discipline}")
            appendLine("2. Preferred Split: ${profile.preferredSplit}")
            appendLine("3. Days Per Week: ${profile.daysPerWeek}")
            appendLine("4. Primary Goal: ${profile.primaryGoal}")
            appendLine("5. Experience Level: ${profile.experienceLevel}")
            appendLine("6. Available Equipment: ${profile.equipment}")
            appendLine("7. Target Session Length: ${profile.sessionLengthMinutes} minutes")
            appendLine("8. Variations Per Session: $targetVariations exercises per day")
            appendLine("9. Priority Muscle Focus: ${profile.priorityFocus}")
            appendLine("10. Joint & Recovery Sensitivity: ${profile.jointSensitivity}")
            appendLine("11. Progression Style: ${profile.progressionStyle}")
            appendLine("Prefer exact names from this Exercise Library so variations and workouts match 1:1: $catalogNames")
            appendLine("Return exactly ${profile.daysPerWeek} days with EXACTLY $targetVariations distinct exercise variations per day, tailored to ${profile.discipline}, with a realistic swapOption from the library for every exercise.")
        }

        val rawJson = runWithFallback(
            primary = primarySplitModel,
            fallback = fallbackSplitModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Empty split plan response.")
        }

        val payload = json.decodeFromString<GeneratedWeeklySplitPayload>(rawJson)
        if (payload.days.isEmpty()) {
            throw IllegalStateException("Generated split contained no days.")
        }

        val fallbackSplit = com.example.data.TrainingIntelligence.buildDeterministicWeeklySplit(profile)
        val cleanedDays = payload.days.take(profile.daysPerWeek.coerceIn(3, 6)).mapIndexed { idx, day ->
            val cleanedExercises = day.exercises.take(targetVariations).map { ex ->
                val matched = com.example.data.WorkoutCatalog.resolveMatch(ex.name)
                val canonicalName = if (matched.exactMatch) matched.variation.fullName else ex.name.trim()
                val swapMatched = com.example.data.WorkoutCatalog.resolveMatch(ex.swapOption)
                val canonicalSwap = if (swapMatched.exactMatch) swapMatched.variation.fullName else ex.swapOption.trim()
                ex.copy(
                    name = canonicalName.ifBlank { matched.variation.fullName },
                    sets = ex.sets.coerceIn(2, com.example.data.WorkoutConstraints.MAX_SETS_PER_EXERCISE),
                    reps = ex.reps.coerceIn(1, 35),
                    holdSeconds = ex.holdSeconds.coerceIn(0, 120),
                    restSeconds = ex.restSeconds.coerceIn(30, 240),
                    cue = ex.cue.trim(),
                    swapOption = canonicalSwap.ifBlank { matched.guide.variations.firstOrNull { it.fullName != canonicalName }?.fullName ?: "Push-Up" }
                )
            }
            // Pad from deterministic fallback if AI returned fewer than requested variationsPerSession
            val fallbackDayExercises = fallbackSplit.weeklySplit.getOrNull(idx)?.exercises.orEmpty()
            val finalExercises = if (cleanedExercises.size < targetVariations) {
                val existingLower = cleanedExercises.map { it.name.lowercase() }.toSet()
                val extras = fallbackDayExercises.filter { it.name.lowercase() !in existingLower }
                (cleanedExercises + extras).take(targetVariations)
            } else {
                cleanedExercises
            }
            day.copy(
                dayNumber = idx + 1,
                dayTitle = day.dayTitle.trim().ifBlank { "Day ${idx + 1}" },
                estimatedMinutes = day.estimatedMinutes.coerceIn(20, 110),
                discipline = if (day.discipline in com.example.data.TrainingDiscipline.MODES) {
                    day.discipline
                } else {
                    profile.discipline
                },
                exercises = finalExercises
            )
        }

        return profile.copy(
            onboardingCompleted = true,
            variationsPerSession = targetVariations,
            planSummary = payload.planSummary.trim().ifBlank {
                "${profile.preferredSplit} · ${cleanedDays.size}d/wk · $targetVariations variations · ${profile.discipline}"
            },
            weeklySplit = cleanedDays
        )
    }

    suspend fun estimateFoodNutrition(
        foodQuery: String,
        mealType: String,
        activeGoal: NutritionGoal?
    ): AiFoodEstimate {
        val prompt = buildString {
            appendLine("Calculate calories and macronutrients for the following $mealType entry:")
            appendLine("Food / Meal Description: ${foodQuery.trim()}")
            if (activeGoal != null) {
                appendLine("Context: User is on a ${activeGoal.plan} nutrition plan (${activeGoal.targetCalories} kcal/day target).")
            }
            appendLine("Return realistic portion-based calories, protein, carbs, and fats.")
        }

        val rawJson = runWithFallback(
            primary = primaryNutritionModel,
            fallback = fallbackNutritionModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty nutrition response.")
        }

        val parsed = json.decodeFromString<AiFoodEstimate>(rawJson)
        return parsed.copy(
            calories = parsed.calories.coerceAtLeast(0),
            protein = parsed.protein.coerceAtLeast(0),
            carbs = parsed.carbs.coerceAtLeast(0),
            fats = parsed.fats.coerceAtLeast(0)
        )
    }

    suspend fun estimateWorkoutCalories(
        sessionTitle: String,
        splitType: String,
        durationMinutes: Int,
        bodyWeightKg: Double,
        activityLevelKey: String,
        isHiitMode: Boolean,
        exerciseSummary: List<String>,
        totalWorkingSets: Int,
        totalVolumeKg: Double
    ): AiWorkoutCalorieEstimate {
        val safeMinutes = durationMinutes.coerceIn(1, 240)
        val safeWeightKg = bodyWeightKg.coerceIn(35.0, 200.0)
        val prompt = buildString {
            appendLine("Estimate realistic total active calories burned (kcal) for this completed workout:")
            appendLine("Session Title: $sessionTitle")
            appendLine("Split / Style: $splitType${if (isHiitMode) " (HIIT interval conditioning)" else ""}")
            appendLine("Duration: $safeMinutes minutes")
            appendLine("Athlete Body Weight: ${String.format(java.util.Locale.US, "%.1f", safeWeightKg)} kg")
            appendLine("Daily Activity Profile: $activityLevelKey")
            appendLine("Total Working Sets: $totalWorkingSets")
            appendLine("Total Lifted Volume: ${totalVolumeKg.toInt()} kg")
            if (exerciseSummary.isNotEmpty()) {
                appendLine("Completed Movements:")
                exerciseSummary.take(12).forEach { line ->
                    appendLine("- $line")
                }
            }
            appendLine("Return realistic caloriesBurned, intensityLabel, and a 1-sentence breakdown.")
        }

        val rawJson = runWithFallback(
            primary = primaryWorkoutCalorieModel,
            fallback = fallbackWorkoutCalorieModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty workout calorie response.")
        }

        val parsed = json.decodeFromString<AiWorkoutCalorieEstimate>(rawJson)
        return parsed.copy(
            caloriesBurned = parsed.caloriesBurned.coerceIn(15, 2500),
            intensityLabel = parsed.intensityLabel.trim().ifBlank { "Moderate" },
            breakdown = parsed.breakdown.trim()
        )
    }
}
