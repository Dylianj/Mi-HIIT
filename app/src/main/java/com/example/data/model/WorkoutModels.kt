package com.example.data.model

import androidx.annotation.DrawableRes

enum class RoutineType(
    val id: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val equipmentLabel: String,
    val totalPlannedSec: Int = 1800
) {
    MIXED_EQUIPMENT(
        id = "mixed_equipment",
        title = "HIIT Equipo Mixto",
        shortTitle = "Equipo Mixto",
        subtitle = "Fuerza funcional + 16 intervalos en máquina + finisher",
        equipmentLabel = "Kettlebell / Mancuerna / Máquina"
    ),
    BODYWEIGHT_HOME(
        id = "bodyweight_home",
        title = "HIIT En Casa Sin Equipo",
        shortTitle = "Casa Sin Equipo",
        subtitle = "Mismos tiempos exactos usando solo tu peso corporal",
        equipmentLabel = "Sin equipo"
    ),
    MULTIFUNCTION_BAR(
        id = "multifunction_bar",
        title = "Barra Multifuncional",
        shortTitle = "Barra Multi",
        subtitle = "1 único cambio físico: Posición 1 tirón → Posición 2 empuje/core",
        equipmentLabel = "Barra multifuncional"
    ),
    CUSTOM(
        id = "custom",
        title = "Rutina personalizada",
        shortTitle = "Personalizada",
        subtitle = "Bloques configurados por ti",
        equipmentLabel = "Personalizada",
        totalPlannedSec = 0
    );

    companion object {
        fun fromId(id: String): RoutineType =
            if (id.startsWith("custom_")) CUSTOM
            else entries.firstOrNull { it.id == id } ?: MIXED_EQUIPMENT
    }
}

enum class TimerPhase(val displayLabel: String, val shortLabel: String) {
    WARMUP("CALENTAMIENTO", "Calent."),
    WORK("INTENSO", "Intenso"),
    REST("DESCANSO", "Descanso"),
    ACTIVE_RECOVERY("RECUP. ACTIVA", "Recup."),
    BLOCK_TRANSITION("CAMBIO DE BARRA", "Transición"),
    COOLDOWN("CALMA", "Calma"),
    PAUSED("EN PAUSA", "Pausa"),
    COMPLETED("COMPLETADO", "Listo")
}

enum class VariantLevel(val label: String, val shortLabel: String) {
    REGRESSION("Regresión", "Reg."),
    BASE("Base", "Base"),
    PROGRESSION("Progresión", "Prog.")
}

enum class BarBlockMode(val label: String) {
    REPS_AUTO_REST("Reps + 60s desc."),
    HIIT_35_25("HIIT 35s / 25s")
}

data class VariantDescriptions(
    val regression: String,
    val base: String,
    val progression: String
) {
    fun textFor(level: VariantLevel): String = when (level) {
        VariantLevel.REGRESSION -> regression
        VariantLevel.BASE -> base
        VariantLevel.PROGRESSION -> progression
    }
}

data class ExerciseDefinition(
    val id: String,
    val name: String,
    val cue: String,
    val isIsometric: Boolean = false,
    val isBarMovement: Boolean = false,
    val targetRepsHint: String? = null,
    val variants: VariantDescriptions? = null
)

data class RoutineBlockSummary(
    val title: String,
    val durationLabel: String,
    val detail: String,
    val phase: TimerPhase
)

data class RoutineDefinition(
    val type: RoutineType,
    @DrawableRes val bannerRes: Int,
    val blockSummaries: List<RoutineBlockSummary>,
    val customizableExercises: List<ExerciseDefinition>,
    val supportsBarMode: Boolean = false,
    val supportsMachineResistance: Boolean = false
)

data class CustomExerciseModel(
    val id: Long = 0,
    val routineId: Long = 0,
    val orderIndex: Int = 0,
    val name: String,
    val workSec: Int = 35,
    val restSec: Int = 25,
    val rounds: Int = 2,
    val isRepBased: Boolean = false,
    val targetReps: Int = 10
) {
    val estimatedDurationSec: Int
        get() {
            val safeRounds = rounds.coerceAtLeast(1)
            val workPart = if (isRepBased) 30 else workSec.coerceAtLeast(1)
            return safeRounds * (workPart + restSec.coerceAtLeast(0))
        }
}

data class CustomRoutineModel(
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val exercises: List<CustomExerciseModel> = emptyList()
) {
    val totalEstimatedSec: Int
        get() = exercises.sumOf { it.estimatedDurationSec }

    val totalBlockCount: Int
        get() = exercises.size

    fun toBlockSummaries(): List<RoutineBlockSummary> = exercises.map { ex ->
        val modeDetail = if (ex.isRepBased) {
            "${ex.rounds} rondas · ${ex.targetReps} reps + ${ex.restSec}s desc."
        } else {
            "${ex.rounds} rondas · ${ex.workSec}s trabajo / ${ex.restSec}s desc."
        }
        val minLabel = formatBriefSec(ex.estimatedDurationSec)
        RoutineBlockSummary(
            title = ex.name,
            durationLabel = minLabel,
            detail = modeDetail,
            phase = TimerPhase.WORK
        )
    }

    fun toTimerSteps(): List<TimerStep> {
        val steps = mutableListOf<TimerStep>()
        fun add(step: TimerStep) {
            steps.add(step.copy(index = steps.size))
        }
        exercises.forEachIndexed { exIndex, ex ->
            val rounds = ex.rounds.coerceAtLeast(1)
            for (r in 1..rounds) {
                add(
                    TimerStep(
                        index = 0,
                        blockTitle = name,
                        exerciseId = "custom_${id}_ex_${exIndex}_${ex.id}",
                        exerciseName = ex.name,
                        instruction = if (ex.isRepBased) {
                            "Objetivo: ${ex.targetReps} reps. Pulsa «Listo» para iniciar ${ex.restSec}s de descanso."
                        } else {
                            "Mantén buena técnica durante ${ex.workSec}s."
                        },
                        phase = TimerPhase.WORK,
                        durationSec = if (ex.isRepBased) 0 else ex.workSec.coerceAtLeast(1),
                        isRepBased = ex.isRepBased,
                        targetRepsHint = if (ex.isRepBased) "${ex.targetReps} reps" else null,
                        progressBadge = "Ejercicio ${exIndex + 1}/${exercises.size} · Ronda $r/$rounds",
                        roundLabel = "Ronda $r/$rounds",
                        recordLogOnComplete = true
                    )
                )
                if (ex.restSec > 0) {
                    add(
                        TimerStep(
                            index = 0,
                            blockTitle = name,
                            exerciseId = "custom_${id}_rest_${exIndex}_$r",
                            exerciseName = "Descanso",
                            instruction = "Recupera el aliento antes de la siguiente serie.",
                            phase = TimerPhase.REST,
                            durationSec = ex.restSec,
                            progressBadge = "Descanso · Ronda $r/$rounds"
                        )
                    )
                }
            }
        }
        return steps
    }

    private fun formatBriefSec(totalSec: Int): String {
        val m = totalSec / 60
        val s = totalSec % 60
        return when {
            m == 0 -> "${s}s"
            s == 0 -> "$m min"
            else -> "%d:%02d".format(m, s)
        }
    }
}

data class TimerStep(
    val index: Int,
    val blockTitle: String,
    val exerciseId: String,
    val exerciseName: String,
    val instruction: String,
    val phase: TimerPhase,
    val durationSec: Int,
    val isRepBased: Boolean = false,
    val isHardwareSwap: Boolean = false,
    val isIsometric: Boolean = false,
    val isBarMovement: Boolean = false,
    val isMachineInterval: Boolean = false,
    val targetRepsHint: String? = null,
    val progressBadge: String,
    val roundLabel: String? = null,
    val intervalIndex: Int? = null,
    val intervalTotal: Int? = null,
    val recordLogOnComplete: Boolean = false
)

data class ExerciseLogDraft(
    val id: Long = 0,
    val exerciseId: String,
    val exerciseName: String,
    val variantUsed: VariantLevel,
    val repsCompleted: Int? = null,
    val durationSec: Int? = null,
    val weightKg: Double? = null,
    val machineResistance: String? = null,
    val isBarMovement: Boolean = false,
    val isIsometric: Boolean = false
)

data class WorkoutSessionModel(
    val id: Long,
    val routineType: RoutineType,
    val customRoutineLabel: String? = null,
    val dateTimestamp: Long,
    val totalDurationSec: Int,
    val completed: Boolean,
    val rpeScore: Int,
    val notes: String,
    val logs: List<ExerciseLogDraft>
) {
    val displayTitle: String
        get() = customRoutineLabel?.takeIf { it.isNotBlank() } ?: routineType.title

    val displayShortTitle: String
        get() = customRoutineLabel?.takeIf { it.isNotBlank() } ?: routineType.shortTitle
}

data class BarExerciseProgress(
    val exerciseId: String,
    val exerciseName: String,
    val sessionsCount: Int,
    val bestReps: Int?,
    val bestDurationSec: Int?,
    val latestVariant: VariantLevel,
    val latestTimestamp: Long
)

data class TtsVoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val qualityLabel: String,
    val isHighQuality: Boolean,
    val isOffline: Boolean
)

data class AudioPreferences(
    val beepsEnabled: Boolean = true,
    val ttsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val ttsVoiceName: String? = null,
    val ttsSpeechRate: Float = 0.95f
)
