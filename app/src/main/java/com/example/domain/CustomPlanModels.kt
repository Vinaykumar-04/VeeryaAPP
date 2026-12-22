package com.example.domain

import com.example.data.core.ExerciseEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Structured exercise prescription stored inside CustomWorkoutPlanEntity.exerciseIdsCsv
 * so VeeryaCoreDatabase stays strictly at version = 1 with zero schema migration.
 */
@Serializable
data class CustomPlanExerciseSpec(
    val exerciseId: String,
    val name: String,
    val primaryMuscleKey: String,
    val sets: Int = 3,
    val minReps: Int = 8,
    val maxReps: Int = 12,
    val restSeconds: Int = 90
)

object CustomPlanCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(specs: List<CustomPlanExerciseSpec>): String {
        if (specs.isEmpty()) return ""
        return json.encodeToString(specs)
    }

    /**
     * Decodes structured JSON exercise specs or gracefully falls back to
     * legacy comma-separated exercise IDs.
     */
    fun decode(
        raw: String,
        fallbackCatalog: List<ExerciseEntity> = emptyList()
    ): List<CustomPlanExerciseSpec> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.startsWith("[")) {
            return runCatching { json.decodeFromString<List<CustomPlanExerciseSpec>>(trimmed) }
                .getOrDefault(emptyList())
        }
        val byId = fallbackCatalog.associateBy { it.id }
        return trimmed.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { id ->
                byId[id]?.let { ex ->
                    CustomPlanExerciseSpec(
                        exerciseId = ex.id,
                        name = ex.name,
                        primaryMuscleKey = ex.primaryMuscle,
                        sets = ex.defaultSets.coerceIn(1, 10),
                        minReps = ex.minReps.coerceIn(1, 50),
                        maxReps = ex.maxReps.coerceIn(ex.minReps.coerceIn(1, 50), 60),
                        restSeconds = ex.restSeconds.coerceIn(30, 300)
                    )
                }
            }
    }
}
