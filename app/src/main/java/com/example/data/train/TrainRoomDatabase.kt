package com.example.data.train

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "train_programs")
data class TrainProgramEntity(
    @PrimaryKey val id: String,
    val name: String,
    val goalKey: String,
    val splitKey: String,
    val activityLevelKey: String,
    val daysPerWeek: Int,
    val equipmentKey: String,
    val sessionMinutes: Int,
    val trainingAgeKey: String,
    val priorityFocusKey: String,
    val jointGuardrailsKey: String,
    val warmupRestStyleKey: String,
    val isActive: Boolean = false,
    val isHiitMode: Boolean = false,
    val hiitWorkSeconds: Int = 40,
    val hiitRestSeconds: Int = 20,
    val exercisesJson: String = "[]",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "train_sessions")
data class TrainSessionEntity(
    @PrimaryKey val sessionId: String,
    val programId: String,
    val title: String,
    val splitType: String,
    val goalKey: String,
    val activityLevelKey: String,
    val isHiitMode: Boolean = false,
    val startedAtEpochMs: Long = System.currentTimeMillis(),
    val completedAtEpochMs: Long = 0L,
    val durationSeconds: Int = 0,
    val status: String = STATUS_IN_PROGRESS,
    val totalVolumeKg: Double = 0.0,
    val totalWorkingSets: Int = 0,
    val prCount: Int = 0,
    val estimatedCalories: Int = 0,
    val draftJson: String = ""
) {
    companion object {
        const val STATUS_IN_PROGRESS = "IN_PROGRESS"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_DISCARDED = "DISCARDED"
    }
}

@Entity(tableName = "train_sets")
data class TrainSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: String,
    val exerciseSlotId: String,
    val baseExerciseId: String,
    val displayName: String,
    val primaryMuscleKey: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val isWarmUp: Boolean = false,
    val completed: Boolean = false,
    val isPr: Boolean = false,
    val estimated1RmKg: Double = 0.0,
    val completedAtEpochMs: Long = 0L
)

@Dao
interface TrainDao {
    @Query("SELECT * FROM train_programs ORDER BY isActive DESC, updatedAtEpochMs DESC")
    fun observePrograms(): Flow<List<TrainProgramEntity>>

    @Query("SELECT * FROM train_programs WHERE isActive = 1 LIMIT 1")
    fun observeActiveProgram(): Flow<TrainProgramEntity?>

    @Query("UPDATE train_programs SET isActive = 0")
    suspend fun deactivateAllPrograms()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgram(program: TrainProgramEntity)

    @Query("DELETE FROM train_programs WHERE id = :programId")
    suspend fun deleteProgram(programId: String)

    @Query("SELECT * FROM train_sessions WHERE status = 'IN_PROGRESS' ORDER BY startedAtEpochMs DESC LIMIT 1")
    fun observeInProgressSession(): Flow<TrainSessionEntity?>

    @Query("SELECT * FROM train_sessions WHERE status = 'COMPLETED' ORDER BY completedAtEpochMs DESC")
    fun observeCompletedSessions(): Flow<List<TrainSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: TrainSessionEntity)

    @Query("UPDATE train_sessions SET estimatedCalories = :calories WHERE sessionId = :sessionId")
    suspend fun updateSessionCalories(sessionId: String, calories: Int)

    @Query("DELETE FROM train_sessions WHERE sessionId = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("SELECT * FROM train_sets WHERE sessionId = :sessionId ORDER BY exerciseSlotId ASC, setNumber ASC")
    fun observeSetsForSession(sessionId: String): Flow<List<TrainSetEntity>>

    @Query("DELETE FROM train_sets WHERE sessionId = :sessionId")
    suspend fun deleteSetsForSession(sessionId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<TrainSetEntity>)
}

@Database(
    entities = [
        TrainProgramEntity::class,
        TrainSessionEntity::class,
        TrainSetEntity::class
    ],
    version = TrainDatabase.SCHEMA_VERSION,
    exportSchema = false
)
abstract class TrainDatabase : RoomDatabase() {
    abstract fun trainDao(): TrainDao

    companion object {
        const val SCHEMA_VERSION = 1

        @Volatile
        private var INSTANCE: TrainDatabase? = null

        fun getInstance(context: Context): TrainDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrainDatabase::class.java,
                    "veerya_train.db"
                ).build()
                    .also { INSTANCE = it }
            }
        }
    }
}

/**
 * Repository boundary abstracting Room DAO operations from TrainViewModel and Composables.
 */
class TrainRoomRepository(private val dao: TrainDao) {

    val programs: Flow<List<TrainProgramEntity>> = dao.observePrograms()
    val activeProgram: Flow<TrainProgramEntity?> = dao.observeActiveProgram()
    val inProgressSession: Flow<TrainSessionEntity?> = dao.observeInProgressSession()
    val completedSessions: Flow<List<TrainSessionEntity>> = dao.observeCompletedSessions()

    suspend fun saveAndActivateProgram(program: TrainProgramEntity) {
        dao.deactivateAllPrograms()
        dao.upsertProgram(program.copy(isActive = true, updatedAtEpochMs = System.currentTimeMillis()))
    }

    suspend fun upsertProgram(program: TrainProgramEntity) {
        dao.upsertProgram(program.copy(updatedAtEpochMs = System.currentTimeMillis()))
    }

    suspend fun deleteProgram(programId: String) {
        dao.deleteProgram(programId)
    }

    suspend fun upsertSession(session: TrainSessionEntity, sets: List<TrainSetEntity>) {
        dao.upsertSession(session)
        dao.deleteSetsForSession(session.sessionId)
        if (sets.isNotEmpty()) {
            dao.insertSets(sets)
        }
    }

    suspend fun updateSessionCalories(sessionId: String, calories: Int) {
        dao.updateSessionCalories(sessionId, calories)
    }

    suspend fun discardSession(sessionId: String) {
        dao.deleteSetsForSession(sessionId)
        dao.deleteSession(sessionId)
    }
}
