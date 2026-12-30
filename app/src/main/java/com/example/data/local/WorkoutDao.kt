package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateTimestamp DESC")
    fun observeSessionsWithLogs(): Flow<List<SessionWithLogs>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<ExerciseLogEntity>)

    @Transaction
    suspend fun insertSessionWithLogs(
        session: WorkoutSessionEntity,
        logs: List<ExerciseLogEntity>
    ): Long {
        val sessionId = insertSession(session)
        if (logs.isNotEmpty()) {
            insertLogs(logs.map { it.copy(sessionId = sessionId) })
        }
        return sessionId
    }

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long): Int

    // Custom Routines
    @Transaction
    @Query("SELECT * FROM custom_routines ORDER BY createdAt DESC")
    fun observeCustomRoutines(): Flow<List<CustomRoutineWithExercises>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomRoutine(routine: CustomRoutineEntity): Long

    @Update
    suspend fun updateCustomRoutine(routine: CustomRoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomExercises(exercises: List<CustomExerciseEntity>)

    @Query("DELETE FROM custom_exercises WHERE routineId = :routineId")
    suspend fun deleteExercisesForRoutine(routineId: Long)

    @Query("DELETE FROM custom_routines WHERE id = :routineId")
    suspend fun deleteCustomRoutineById(routineId: Long): Int

    @Transaction
    suspend fun saveCustomRoutineWithExercises(
        routine: CustomRoutineEntity,
        exercises: List<CustomExerciseEntity>
    ): Long {
        val routineId = if (routine.id > 0L) {
            updateCustomRoutine(routine)
            deleteExercisesForRoutine(routine.id)
            routine.id
        } else {
            insertCustomRoutine(routine)
        }
        insertCustomExercises(
            exercises.mapIndexed { idx, ex ->
                ex.copy(id = 0, routineId = routineId, orderIndex = idx)
            }
        )
        return routineId
    }
}
