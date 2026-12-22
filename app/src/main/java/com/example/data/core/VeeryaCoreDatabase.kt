package com.example.data.core

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Entity(
    tableName = "local_food_items",
    indices = [Index(value = ["name"]), Index(value = ["category"])]
)
data class LocalFoodItem(
    @PrimaryKey val id: String,
    val name: String,
    val aliasesLower: String = "",
    val category: String = "General",
    val calories: Int = 0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val servingSize: String = "1",
    val servingUnit: String = "serving",
    val gramsPerServing: Double = 100.0,
    val isCustom: Boolean = false
)

@Entity(
    tableName = "core_exercises",
    indices = [Index(value = ["filterGroup"]), Index(value = ["primaryMuscle"])]
)
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val filterGroup: String,
    val primaryMuscle: String,
    val secondaryMusclesCsv: String = "",
    val isCompound: Boolean = false,
    val metValue: Double = 4.5,
    val equipment: String = "Bodyweight",
    val defaultSets: Int = 3,
    val minReps: Int = 8,
    val maxReps: Int = 12,
    val defaultWeightKg: Double = 0.0,
    val restSeconds: Int = 90,
    val formCuesJoined: String = "",
    val variationsJoined: String = "",
    val isCustom: Boolean = false,
    val timesPerformed: Int = 0,
    val lastPerformedEpochMs: Long = 0L
)

@Entity(
    tableName = "cardio_sessions",
    indices = [Index(value = ["dateKey"])]
)
data class CardioSessionEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val modality: String,
    val intensity: String = "MODERATE",
    val durationMinutes: Int,
    val speedKmh: Double = 0.0,
    val inclinePercent: Double = 0.0,
    val distanceKm: Double = 0.0,
    val isActiveCaloriesMode: Boolean = true,
    val caloriesBurned: Int = 0,
    val machineCalorieOverride: Int? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_workout_plans")
data class CustomWorkoutPlanEntity(
    @PrimaryKey val id: String,
    val name: String,
    val splitType: String,
    val focusMusclesCsv: String = "",
    val exerciseIdsCsv: String = "",
    val notes: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Dao
interface VeeryaCoreDao {
    // ── Foods ──
    @Query("SELECT COUNT(*) FROM local_food_items")
    suspend fun foodCount(): Int

    @Query("SELECT * FROM local_food_items ORDER BY name ASC")
    fun observeAllFoods(): Flow<List<LocalFoodItem>>

    @Query("SELECT * FROM local_food_items ORDER BY name ASC")
    suspend fun getAllFoods(): List<LocalFoodItem>

    @Query(
        "SELECT * FROM local_food_items WHERE " +
            "LOWER(name) LIKE '%' || LOWER(:query) || '%' OR " +
            "LOWER(aliasesLower) LIKE '%' || LOWER(:query) || '%' " +
            "ORDER BY name ASC LIMIT 40"
    )
    fun searchFoods(query: String): Flow<List<LocalFoodItem>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFoodsIgnore(items: List<LocalFoodItem>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFood(item: LocalFoodItem)

    // ── Exercises ──
    @Query("SELECT COUNT(*) FROM core_exercises WHERE isCustom = 0")
    suspend fun seededExerciseCount(): Int

    @Query("SELECT * FROM core_exercises ORDER BY isCustom DESC, name ASC")
    fun observeAllExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM core_exercises WHERE primaryMuscle = :muscleKey ORDER BY name ASC")
    fun observeExercisesByMuscle(muscleKey: String): Flow<List<ExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExercisesIgnore(items: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercise(item: ExerciseEntity)

    @Query(
        "UPDATE core_exercises SET timesPerformed = timesPerformed + 1, " +
            "lastPerformedEpochMs = :epochMs WHERE id = :exerciseId"
    )
    suspend fun recordExercisePerformed(exerciseId: String, epochMs: Long)

    // ── Cardio ──
    @Query("SELECT * FROM cardio_sessions ORDER BY createdAtEpochMs DESC")
    fun observeAllCardioSessions(): Flow<List<CardioSessionEntity>>

    @Query("SELECT * FROM cardio_sessions WHERE dateKey = :dateKey ORDER BY createdAtEpochMs DESC")
    fun observeCardioForDate(dateKey: String): Flow<List<CardioSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCardioSession(session: CardioSessionEntity)

    @Query("DELETE FROM cardio_sessions WHERE id = :sessionId")
    suspend fun deleteCardioSession(sessionId: String)

    @Query("DELETE FROM cardio_sessions")
    suspend fun clearAllCardioSessions()

    // ── Custom Plans ──
    @Query("SELECT * FROM custom_workout_plans ORDER BY updatedAtEpochMs DESC")
    fun observeCustomPlans(): Flow<List<CustomWorkoutPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomPlan(plan: CustomWorkoutPlanEntity)

    @Query("DELETE FROM custom_workout_plans WHERE id = :planId")
    suspend fun deleteCustomPlan(planId: String)

    @Query("DELETE FROM custom_workout_plans")
    suspend fun clearAllCustomPlans()
}

@Database(
    entities = [
        LocalFoodItem::class,
        ExerciseEntity::class,
        CardioSessionEntity::class,
        CustomWorkoutPlanEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VeeryaCoreDatabase : RoomDatabase() {
    abstract fun coreDao(): VeeryaCoreDao

    companion object {
        @Volatile
        private var INSTANCE: VeeryaCoreDatabase? = null

        fun getInstance(context: Context): VeeryaCoreDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VeeryaCoreDatabase::class.java,
                    "veerya_core.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

@Serializable
private data class ExerciseSeedEnvelope(
    val schemaVersion: Int = 1,
    val exercises: List<ExerciseSeedDto> = emptyList()
)

@Serializable
private data class ExerciseSeedDto(
    val id: String,
    val name: String,
    val filterGroup: String,
    val primaryMuscle: String,
    val secondaryMuscles: List<String> = emptyList(),
    val isCompound: Boolean = false,
    val metValue: Double = 4.5,
    val equipment: String = "Bodyweight",
    val defaultSets: Int = 3,
    val minReps: Int = 8,
    val maxReps: Int = 12,
    val defaultWeightKg: Double = 0.0,
    val restSeconds: Int = 90,
    val formCues: List<String> = emptyList(),
    val variations: List<String> = emptyList()
)

@Serializable
private data class FoodSeedEnvelope(
    val schemaVersion: Int = 1,
    val foods: List<FoodSeedDto> = emptyList()
)

@Serializable
private data class FoodSeedDto(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val category: String = "General",
    val calories: Int = 0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val servingSize: String = "1",
    val servingUnit: String = "serving",
    val gramsPerServing: Double = 100.0
)

class VeeryaCoreRepository(
    private val dao: VeeryaCoreDao,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    val allFoods: Flow<List<LocalFoodItem>> = dao.observeAllFoods()
    val allExercises: Flow<List<ExerciseEntity>> = dao.observeAllExercises()
    val allCardioSessions: Flow<List<CardioSessionEntity>> = dao.observeAllCardioSessions()
    val customPlans: Flow<List<CustomWorkoutPlanEntity>> = dao.observeCustomPlans()

    fun searchFoods(query: String): Flow<List<LocalFoodItem>> = dao.searchFoods(query)
    fun observeCardioForDate(dateKey: String): Flow<List<CardioSessionEntity>> = dao.observeCardioForDate(dateKey)
    suspend fun getAllFoodsSnapshot(): List<LocalFoodItem> = dao.getAllFoods()

    suspend fun ensureSeededFromAssets(context: Context) = withContext(Dispatchers.IO) {
        if (dao.foodCount() == 0) {
            runCatching {
                val raw = context.assets.open("foods_seed.json").bufferedReader().use { it.readText() }
                val envelope = json.decodeFromString<FoodSeedEnvelope>(raw)
                val entities = envelope.foods.map { dto ->
                    LocalFoodItem(
                        id = dto.id,
                        name = dto.name,
                        aliasesLower = dto.aliases.joinToString("|") { it.lowercase().trim() },
                        category = dto.category,
                        calories = dto.calories,
                        proteinG = dto.proteinG,
                        carbsG = dto.carbsG,
                        fatG = dto.fatG,
                        fiberG = dto.fiberG,
                        servingSize = dto.servingSize,
                        servingUnit = dto.servingUnit,
                        gramsPerServing = dto.gramsPerServing,
                        isCustom = false
                    )
                }
                if (entities.isNotEmpty()) dao.insertFoodsIgnore(entities)
            }
        }
        if (dao.seededExerciseCount() == 0) {
            runCatching {
                val raw = context.assets.open("veerya_exercises_v1.json").bufferedReader().use { it.readText() }
                val envelope = json.decodeFromString<ExerciseSeedEnvelope>(raw)
                val entities = envelope.exercises.map { dto ->
                    ExerciseEntity(
                        id = dto.id,
                        name = dto.name,
                        filterGroup = dto.filterGroup,
                        primaryMuscle = dto.primaryMuscle,
                        secondaryMusclesCsv = dto.secondaryMuscles.joinToString(","),
                        isCompound = dto.isCompound,
                        metValue = dto.metValue,
                        equipment = dto.equipment,
                        defaultSets = dto.defaultSets,
                        minReps = dto.minReps,
                        maxReps = dto.maxReps,
                        defaultWeightKg = dto.defaultWeightKg,
                        restSeconds = dto.restSeconds,
                        formCuesJoined = dto.formCues.joinToString("||"),
                        variationsJoined = dto.variations.joinToString("||"),
                        isCustom = false
                    )
                }
                // IGNORE preserves any existing isCustom = true records and user history counters
                if (entities.isNotEmpty()) dao.insertExercisesIgnore(entities)
            }
        }
    }

    suspend fun upsertFood(item: LocalFoodItem) = dao.upsertFood(item)
    suspend fun upsertExercise(item: ExerciseEntity) = dao.upsertExercise(item)
    suspend fun recordExercisePerformed(exerciseId: String, epochMs: Long = System.currentTimeMillis()) =
        dao.recordExercisePerformed(exerciseId, epochMs)
    suspend fun upsertCardioSession(session: CardioSessionEntity) = dao.upsertCardioSession(session)
    suspend fun deleteCardioSession(sessionId: String) = dao.deleteCardioSession(sessionId)
    suspend fun upsertCustomPlan(plan: CustomWorkoutPlanEntity) = dao.upsertCustomPlan(plan)
    suspend fun deleteCustomPlan(planId: String) = dao.deleteCustomPlan(planId)

    suspend fun clearUserScopedRecords() {
        dao.clearAllCardioSessions()
        dao.clearAllCustomPlans()
    }
}
