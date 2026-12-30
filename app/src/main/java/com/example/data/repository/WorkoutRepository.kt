package com.example.data.repository

import android.database.sqlite.SQLiteException
import com.example.data.local.CustomExerciseEntity
import com.example.data.local.CustomRoutineEntity
import com.example.data.local.ExerciseLogEntity
import com.example.data.local.WorkoutDao
import com.example.data.local.WorkoutSessionEntity
import com.example.data.model.BarExerciseProgress
import com.example.data.model.CustomRoutineModel
import com.example.data.model.ExerciseLogDraft
import com.example.data.model.RoutineType
import com.example.data.model.WorkoutSessionModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkoutRepository(private val dao: WorkoutDao) {

    val sessions: Flow<List<WorkoutSessionModel>> = dao.observeSessionsWithLogs()
        .map { list -> list.map { it.toDomain() } }

    val customRoutines: Flow<List<CustomRoutineModel>> = dao.observeCustomRoutines()
        .map { list -> list.map { it.toDomain() } }

    suspend fun saveSession(
        routineType: RoutineType,
        customRoutineLabel: String?,
        dateTimestamp: Long,
        totalDurationSec: Int,
        completed: Boolean,
        rpeScore: Int,
        notes: String,
        logs: List<ExerciseLogDraft>
    ): Result<Long> = try {
        val coercedRpe = rpeScore.coerceIn(1, 10)
        val routineIdKey = if (routineType == RoutineType.CUSTOM && !customRoutineLabel.isNullOrBlank()) {
            "custom_${customRoutineLabel.hashCode()}"
        } else {
            routineType.id
        }
        val sessionEntity = WorkoutSessionEntity(
            routineType = routineIdKey,
            routineLabel = customRoutineLabel?.takeIf { it.isNotBlank() },
            dateTimestamp = dateTimestamp,
            totalDurationSec = totalDurationSec.coerceAtLeast(0),
            completed = completed,
            rpeScore = coercedRpe,
            notes = notes.trim()
        )
        val logEntities = logs.map { draft ->
            ExerciseLogEntity(
                sessionId = 0,
                exerciseId = draft.exerciseId,
                exerciseName = draft.exerciseName,
                variantUsed = draft.variantUsed.name,
                repsCompleted = draft.repsCompleted,
                durationSec = draft.durationSec,
                weightKg = draft.weightKg,
                machineResistance = draft.machineResistance?.takeIf { it.isNotBlank() },
                isBarMovement = draft.isBarMovement,
                isIsometric = draft.isIsometric
            )
        }
        val id = dao.insertSessionWithLogs(sessionEntity, logEntities)
        Result.success(id)
    } catch (ce: CancellationException) {
        throw ce
    } catch (se: SQLiteException) {
        Result.failure(IllegalStateException("Error de base de datos local al guardar: ${se.localizedMessage ?: "sin detalle"}", se))
    } catch (ise: IllegalStateException) {
        Result.failure(ise)
    }

    suspend fun deleteSession(sessionId: Long): Result<Unit> = try {
        val deleted = dao.deleteSessionById(sessionId)
        if (deleted > 0) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("La sesión #$sessionId ya no existe en el registro local."))
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (se: SQLiteException) {
        Result.failure(IllegalStateException("No se pudo eliminar la sesión: ${se.localizedMessage ?: "error SQLite"}", se))
    }

    suspend fun saveCustomRoutine(routine: CustomRoutineModel): Result<Long> = try {
        if (routine.name.isBlank()) {
            return Result.failure(IllegalArgumentException("El nombre de la rutina no puede estar vacío."))
        }
        if (routine.exercises.isEmpty()) {
            return Result.failure(IllegalArgumentException("Agrega al menos un ejercicio."))
        }
        routine.exercises.forEachIndexed { idx, ex ->
            if (ex.name.isBlank()) {
                return Result.failure(IllegalArgumentException("El ejercicio #${idx + 1} necesita un nombre."))
            }
            if (!ex.isRepBased && ex.workSec <= 0) {
                return Result.failure(IllegalArgumentException("El tiempo de trabajo de '${ex.name}' debe ser mayor a 0s."))
            }
            if (ex.isRepBased && ex.targetReps <= 0) {
                return Result.failure(IllegalArgumentException("Las repeticiones de '${ex.name}' deben ser mayores a 0."))
            }
            if (ex.restSec < 0 || ex.rounds <= 0) {
                return Result.failure(IllegalArgumentException("Revisa rondas y descanso en '${ex.name}'."))
            }
        }
        val routineEntity = CustomRoutineEntity(
            id = routine.id,
            name = routine.name.trim(),
            description = routine.description.trim(),
            createdAt = if (routine.id > 0L) routine.createdAt else System.currentTimeMillis()
        )
        val exerciseEntities = routine.exercises.mapIndexed { idx, ex ->
            CustomExerciseEntity(
                routineId = routine.id,
                orderIndex = idx,
                name = ex.name.trim(),
                workSec = ex.workSec.coerceAtLeast(1),
                restSec = ex.restSec.coerceAtLeast(0),
                rounds = ex.rounds.coerceAtLeast(1),
                isRepBased = ex.isRepBased,
                targetReps = ex.targetReps.coerceAtLeast(1)
            )
        }
        val savedId = dao.saveCustomRoutineWithExercises(routineEntity, exerciseEntities)
        Result.success(savedId)
    } catch (ce: CancellationException) {
        throw ce
    } catch (se: SQLiteException) {
        Result.failure(IllegalStateException("Error SQLite al guardar rutina personalizada: ${se.localizedMessage ?: "sin detalle"}", se))
    }

    suspend fun deleteCustomRoutine(routineId: Long): Result<Unit> = try {
        val count = dao.deleteCustomRoutineById(routineId)
        if (count > 0) Result.success(Unit)
        else Result.failure(IllegalStateException("La rutina personalizada ya no existe."))
    } catch (ce: CancellationException) {
        throw ce
    } catch (se: SQLiteException) {
        Result.failure(IllegalStateException("Error al eliminar rutina: ${se.localizedMessage ?: "SQLite"}", se))
    }

    fun computeBarAndIsometricProgress(sessions: List<WorkoutSessionModel>): List<BarExerciseProgress> {
        val grouped = linkedMapOf<String, MutableList<Pair<Long, ExerciseLogDraft>>>()
        sessions.forEach { session ->
            session.logs
                .filter { it.isBarMovement || it.isIsometric }
                .forEach { log ->
                    grouped.getOrPut(log.exerciseId) { mutableListOf() }
                        .add(session.dateTimestamp to log)
                }
        }
        return grouped.entries.map { (exerciseId, entries) ->
            val sorted = entries.sortedByDescending { it.first }
            val latest = sorted.first()
            BarExerciseProgress(
                exerciseId = exerciseId,
                exerciseName = latest.second.exerciseName,
                sessionsCount = entries.size,
                bestReps = entries.mapNotNull { it.second.repsCompleted }.maxOrNull(),
                bestDurationSec = entries.mapNotNull { it.second.durationSec }.maxOrNull(),
                latestVariant = latest.second.variantUsed,
                latestTimestamp = latest.first
            )
        }.sortedByDescending { it.latestTimestamp }
    }
}
