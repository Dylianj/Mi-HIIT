package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.data.model.CustomExerciseModel
import com.example.data.model.CustomRoutineModel
import com.example.data.model.ExerciseLogDraft
import com.example.data.model.RoutineType
import com.example.data.model.VariantLevel
import com.example.data.model.WorkoutSessionModel

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineType: String,
    val routineLabel: String? = null,
    val dateTimestamp: Long,
    val totalDurationSec: Int,
    val completed: Boolean,
    val rpeScore: Int,
    val notes: String
)

@Entity(
    tableName = "exercise_logs",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"]), Index(value = ["exerciseId"])]
)
data class ExerciseLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: String,
    val exerciseName: String,
    val variantUsed: String,
    val repsCompleted: Int?,
    val durationSec: Int?,
    val weightKg: Double?,
    val machineResistance: String?,
    val isBarMovement: Boolean,
    val isIsometric: Boolean
)

data class SessionWithLogs(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val logs: List<ExerciseLogEntity>
) {
    fun toDomain(): WorkoutSessionModel = WorkoutSessionModel(
        id = session.id,
        routineType = RoutineType.fromId(session.routineType),
        customRoutineLabel = session.routineLabel,
        dateTimestamp = session.dateTimestamp,
        totalDurationSec = session.totalDurationSec,
        completed = session.completed,
        rpeScore = session.rpeScore,
        notes = session.notes,
        logs = logs.map {
            ExerciseLogDraft(
                id = it.id,
                exerciseId = it.exerciseId,
                exerciseName = it.exerciseName,
                variantUsed = VariantLevel.entries.firstOrNull { v -> v.name == it.variantUsed }
                    ?: VariantLevel.BASE,
                repsCompleted = it.repsCompleted,
                durationSec = it.durationSec,
                weightKg = it.weightKg,
                machineResistance = it.machineResistance,
                isBarMovement = it.isBarMovement,
                isIsometric = it.isIsometric
            )
        }
    )
}

@Entity(tableName = "custom_routines")
data class CustomRoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val createdAt: Long
)

@Entity(
    tableName = "custom_exercises",
    foreignKeys = [
        ForeignKey(
            entity = CustomRoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["routineId"])]
)
data class CustomExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val orderIndex: Int,
    val name: String,
    val workSec: Int,
    val restSec: Int,
    val rounds: Int,
    val isRepBased: Boolean,
    val targetReps: Int
)

data class CustomRoutineWithExercises(
    @Embedded val routine: CustomRoutineEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "routineId"
    )
    val exercises: List<CustomExerciseEntity>
) {
    fun toDomain(): CustomRoutineModel = CustomRoutineModel(
        id = routine.id,
        name = routine.name,
        description = routine.description,
        createdAt = routine.createdAt,
        exercises = exercises.sortedBy { it.orderIndex }.map {
            CustomExerciseModel(
                id = it.id,
                routineId = it.routineId,
                orderIndex = it.orderIndex,
                name = it.name,
                workSec = it.workSec,
                restSec = it.restSec,
                rounds = it.rounds,
                isRepBased = it.isRepBased,
                targetReps = it.targetReps
            )
        }
    )
}
