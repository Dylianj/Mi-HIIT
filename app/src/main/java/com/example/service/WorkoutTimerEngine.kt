package com.example.service

import android.os.SystemClock
import com.example.data.model.BarBlockMode
import com.example.data.model.CustomRoutineModel
import com.example.data.model.ExerciseLogDraft
import com.example.data.model.RoutineCatalog
import com.example.data.model.RoutineType
import com.example.data.model.TimerPhase
import com.example.data.model.TimerStep
import com.example.data.model.VariantLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TimerSnapshot(
    val isActive: Boolean = false,
    val routineType: RoutineType = RoutineType.MIXED_EQUIPMENT,
    val customRoutineLabel: String? = null,
    val barMode: BarBlockMode = BarBlockMode.REPS_AUTO_REST,
    val machineResistance: String = "",
    val steps: List<TimerStep> = emptyList(),
    val currentStepIndex: Int = 0,
    val displayPhase: TimerPhase = TimerPhase.WARMUP,
    val underlyingPhase: TimerPhase = TimerPhase.WARMUP,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false,
    val stepRemainingMs: Long = 0L,
    val stepElapsedMs: Long = 0L,
    val totalElapsedMs: Long = 0L,
    val plannedTotalSec: Int = 1800,
    val variants: Map<String, VariantLevel> = RoutineCatalog.defaultVariants(),
    val completedLogs: List<ExerciseLogDraft> = emptyList(),
    val pendingRepsInput: Int = 6,
    val pendingWeightKgInput: String = "",
    val hardwareAlertAcknowledged: Boolean = false,
    val startedAtTimestamp: Long = 0L
) {
    val displayRoutineTitle: String
        get() = customRoutineLabel?.takeIf { it.isNotBlank() } ?: routineType.shortTitle

    val currentStep: TimerStep?
        get() = steps.getOrNull(currentStepIndex)

    val nextStep: TimerStep?
        get() = steps.getOrNull(currentStepIndex + 1)

    val stepProgressFraction: Float
        get() {
            val step = currentStep ?: return 0f
            if (step.isRepBased || step.durationSec <= 0) return 0f
            val totalMs = step.durationSec * 1000L
            return ((totalMs - stepRemainingMs).toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
        }

    val overallProgressFraction: Float
        get() {
            if (steps.isEmpty()) return 0f
            return (currentStepIndex.toFloat() / steps.size.toFloat()).coerceIn(0f, 1f)
        }
}

class WorkoutTimerEngine(
    private val audioHapticEngine: AudioHapticEngine
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null

    private val _state = MutableStateFlow(TimerSnapshot())
    val state: StateFlow<TimerSnapshot> = _state.asStateFlow()

    private var stepStartRealtimeMs: Long = 0L
    private var stepAccumulatedPausedMs: Long = 0L
    private var totalActiveBeforeCurrentStepMs: Long = 0L
    private var lastPauseRealtimeMs: Long = 0L
    private var lastCountdownSecEmitted: Int = -1

    fun startRoutine(
        routineType: RoutineType,
        variants: Map<String, VariantLevel>,
        barMode: BarBlockMode,
        machineResistance: String
    ) {
        val steps = RoutineCatalog.buildSteps(routineType, variants, barMode, machineResistance)
        startWithSteps(
            routineType = routineType,
            customRoutineLabel = null,
            steps = steps,
            variants = variants,
            barMode = barMode,
            machineResistance = machineResistance
        )
    }

    fun startCustomRoutine(
        routine: CustomRoutineModel,
        variants: Map<String, VariantLevel>
    ) {
        val steps = routine.toTimerSteps()
        if (steps.isEmpty()) return
        startWithSteps(
            routineType = RoutineType.CUSTOM,
            customRoutineLabel = routine.name,
            steps = steps,
            variants = variants,
            barMode = BarBlockMode.REPS_AUTO_REST,
            machineResistance = ""
        )
    }

    private fun startWithSteps(
        routineType: RoutineType,
        customRoutineLabel: String?,
        steps: List<TimerStep>,
        variants: Map<String, VariantLevel>,
        barMode: BarBlockMode,
        machineResistance: String
    ) {
        stopTickLoop()
        val firstStep = steps.firstOrNull() ?: return

        val now = SystemClock.elapsedRealtime()
        stepStartRealtimeMs = now
        stepAccumulatedPausedMs = 0L
        totalActiveBeforeCurrentStepMs = 0L
        lastPauseRealtimeMs = 0L
        lastCountdownSecEmitted = -1

        val plannedTotal = steps.sumOf { it.durationSec }.takeIf { it > 0 } ?: 1800
        _state.value = TimerSnapshot(
            isActive = true,
            routineType = routineType,
            customRoutineLabel = customRoutineLabel,
            barMode = barMode,
            machineResistance = machineResistance.trim(),
            steps = steps,
            currentStepIndex = 0,
            displayPhase = firstStep.phase,
            underlyingPhase = firstStep.phase,
            isPaused = false,
            isCompleted = false,
            stepRemainingMs = firstStep.durationSec * 1000L,
            stepElapsedMs = 0L,
            totalElapsedMs = 0L,
            plannedTotalSec = plannedTotal,
            variants = variants,
            completedLogs = emptyList(),
            pendingRepsInput = defaultRepsFor(firstStep),
            pendingWeightKgInput = "",
            hardwareAlertAcknowledged = false,
            startedAtTimestamp = System.currentTimeMillis()
        )
        emitStepStartCue(firstStep)
        startTickLoop()
    }

    fun pause() {
        val current = _state.value
        if (!current.isActive || current.isPaused || current.isCompleted) return
        lastPauseRealtimeMs = SystemClock.elapsedRealtime()
        stopTickLoop()
        _state.update { it.copy(isPaused = true, displayPhase = TimerPhase.PAUSED) }
    }

    fun resume() {
        val current = _state.value
        if (!current.isActive || !current.isPaused || current.isCompleted) return
        val now = SystemClock.elapsedRealtime()
        if (lastPauseRealtimeMs > 0L) {
            stepAccumulatedPausedMs += (now - lastPauseRealtimeMs).coerceAtLeast(0L)
            lastPauseRealtimeMs = 0L
        }
        _state.update { it.copy(isPaused = false, displayPhase = it.underlyingPhase) }
        startTickLoop()
    }

    fun togglePauseResume() {
        if (_state.value.isPaused) resume() else pause()
    }

    fun updatePendingReps(reps: Int) {
        _state.update { it.copy(pendingRepsInput = reps.coerceIn(0, 200)) }
    }

    fun updatePendingWeightKg(weightText: String) {
        _state.update { it.copy(pendingWeightKgInput = weightText) }
    }

    fun acknowledgeHardwareAlert() {
        _state.update { it.copy(hardwareAlertAcknowledged = true) }
    }

    fun completeRepBasedStep() {
        val current = _state.value
        val step = current.currentStep ?: return
        if (!current.isActive || current.isCompleted) return
        recordLogForStep(step, repsOverride = current.pendingRepsInput, actualDurationSec = (current.stepElapsedMs / 1000L).toInt())
        advanceToStep(current.currentStepIndex + 1, recordCurrent = false)
    }

    fun skipNext() {
        val current = _state.value
        if (!current.isActive || current.isCompleted) return
        advanceToStep(current.currentStepIndex + 1, recordCurrent = false)
    }

    fun skipPrevious() {
        val current = _state.value
        if (!current.isActive || current.currentStepIndex <= 0) return
        advanceToStep(current.currentStepIndex - 1, recordCurrent = false)
    }

    fun finishEarlyToRpe(): TimerSnapshot {
        stopTickLoop()
        audioHapticEngine.abandonAudioFocus()
        val snapshot = _state.value.copy(isActive = false, isPaused = true)
        _state.value = snapshot
        return snapshot
    }

    fun resetSession() {
        stopTickLoop()
        audioHapticEngine.abandonAudioFocus()
        _state.value = TimerSnapshot()
    }

    private fun startTickLoop() {
        stopTickLoop()
        tickJob = scope.launch {
            while (isActive) {
                tick()
                delay(100L)
            }
        }
    }

    private fun stopTickLoop() {
        tickJob?.cancel()
        tickJob = null
    }

    private fun tick() {
        val current = _state.value
        if (!current.isActive || current.isPaused || current.isCompleted) return
        val step = current.currentStep ?: return

        val now = SystemClock.elapsedRealtime()
        val elapsedInStepMs = (now - stepStartRealtimeMs - stepAccumulatedPausedMs).coerceAtLeast(0L)
        val totalElapsedMs = totalActiveBeforeCurrentStepMs + elapsedInStepMs

        if (step.isRepBased) {
            _state.update {
                it.copy(
                    stepElapsedMs = elapsedInStepMs,
                    totalElapsedMs = totalElapsedMs,
                    stepRemainingMs = 0L
                )
            }
            return
        }

        val durationMs = step.durationSec * 1000L
        val remainingMs = (durationMs - elapsedInStepMs).coerceAtLeast(0L)
        val remainingSecCeil = if (remainingMs == 0L) 0 else ((remainingMs + 999L) / 1000L).toInt()

        if (remainingSecCeil in 1..3 && remainingSecCeil != lastCountdownSecEmitted) {
            lastCountdownSecEmitted = remainingSecCeil
            audioHapticEngine.playCue(CueType.COUNTDOWN_TICK, remainingSecCeil.toString())
        }

        if (remainingMs <= 0L) {
            advanceToStep(current.currentStepIndex + 1, recordCurrent = true)
        } else {
            _state.update {
                it.copy(
                    stepElapsedMs = elapsedInStepMs,
                    stepRemainingMs = remainingMs,
                    totalElapsedMs = totalElapsedMs
                )
            }
        }
    }

    private fun advanceToStep(nextIndex: Int, recordCurrent: Boolean) {
        val current = _state.value
        val previousStep = current.currentStep
        if (recordCurrent && previousStep != null) {
            val actualSec = if (previousStep.durationSec > 0) previousStep.durationSec else (current.stepElapsedMs / 1000L).toInt()
            recordLogForStep(previousStep, repsOverride = null, actualDurationSec = actualSec)
        }

        val now = SystemClock.elapsedRealtime()
        val stepActiveMs = if (current.isPaused && lastPauseRealtimeMs > 0L) {
            (lastPauseRealtimeMs - stepStartRealtimeMs - stepAccumulatedPausedMs).coerceAtLeast(0L)
        } else {
            (now - stepStartRealtimeMs - stepAccumulatedPausedMs).coerceAtLeast(0L)
        }
        totalActiveBeforeCurrentStepMs += stepActiveMs
        stepStartRealtimeMs = now
        stepAccumulatedPausedMs = 0L
        lastPauseRealtimeMs = if (current.isPaused) now else 0L
        lastCountdownSecEmitted = -1

        if (nextIndex >= current.steps.size) {
            stopTickLoop()
            _state.update {
                it.copy(
                    isCompleted = true,
                    isPaused = false,
                    isActive = false,
                    displayPhase = TimerPhase.COMPLETED,
                    underlyingPhase = TimerPhase.COMPLETED,
                    stepRemainingMs = 0L,
                    totalElapsedMs = totalActiveBeforeCurrentStepMs
                )
            }
            audioHapticEngine.playCue(CueType.WORKOUT_COMPLETED, "Entrenamiento completado. Excelente trabajo.")
            return
        }

        val nextStep = current.steps[nextIndex]
        _state.update {
            it.copy(
                currentStepIndex = nextIndex,
                displayPhase = if (it.isPaused) TimerPhase.PAUSED else nextStep.phase,
                underlyingPhase = nextStep.phase,
                stepRemainingMs = nextStep.durationSec * 1000L,
                stepElapsedMs = 0L,
                totalElapsedMs = totalActiveBeforeCurrentStepMs,
                pendingRepsInput = defaultRepsFor(nextStep),
                hardwareAlertAcknowledged = false
            )
        }
        if (!current.isPaused) {
            emitStepStartCue(nextStep)
        }
    }

    private fun recordLogForStep(
        step: TimerStep,
        repsOverride: Int?,
        actualDurationSec: Int
    ) {
        if (!step.recordLogOnComplete) return
        val current = _state.value
        val variant = current.variants[step.exerciseId] ?: VariantLevel.BASE
        val parsedWeight = current.pendingWeightKgInput.replace(',', '.').toDoubleOrNull()
        val entry = ExerciseLogDraft(
            exerciseId = step.exerciseId,
            exerciseName = step.exerciseName,
            variantUsed = variant,
            repsCompleted = repsOverride,
            durationSec = if (repsOverride == null) actualDurationSec.coerceAtLeast(1) else actualDurationSec.takeIf { it > 0 },
            weightKg = parsedWeight,
            machineResistance = if (step.isMachineInterval) current.machineResistance.takeIf { it.isNotBlank() } else null,
            isBarMovement = step.isBarMovement,
            isIsometric = step.isIsometric
        )
        _state.update { it.copy(completedLogs = it.completedLogs + entry) }
    }

    private fun emitStepStartCue(step: TimerStep) {
        val cue = when {
            step.isHardwareSwap -> CueType.HARDWARE_SWAP
            step.phase == TimerPhase.WORK -> CueType.WORK_START
            step.phase == TimerPhase.REST -> CueType.REST_START
            step.phase == TimerPhase.ACTIVE_RECOVERY -> CueType.ACTIVE_RECOVERY_START
            step.phase == TimerPhase.WARMUP -> CueType.WARMUP_START
            step.phase == TimerPhase.COOLDOWN -> CueType.COOLDOWN_START
            step.phase == TimerPhase.BLOCK_TRANSITION -> CueType.REST_START
            else -> CueType.WORK_START
        }
        val speech = when {
            step.isHardwareSwap -> "Cambio de barra. Voltea la barra a posición dos, verifica anclajes e hidrátate."
            step.durationSec > 0 && step.phase == TimerPhase.WORK -> "${step.exerciseName}, ${step.durationSec}s"
            else -> step.exerciseName
        }
        audioHapticEngine.playCue(cue, speech)
    }

    private fun defaultRepsFor(step: TimerStep): Int = when (step.exerciseId) {
        "pull_ups_neutral" -> 6
        "pull_ups_pronated" -> 4
        "bar_dips" -> 8
        "knee_raises" -> 12
        else -> step.targetRepsHint?.filter { it.isDigit() }?.toIntOrNull() ?: 8
    }

    fun release() {
        stopTickLoop()
        scope.cancel()
    }
}
