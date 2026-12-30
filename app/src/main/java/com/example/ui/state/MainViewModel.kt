package com.example.ui.state

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AudioPreferences
import com.example.data.model.BarBlockMode
import com.example.data.model.BarExerciseProgress
import com.example.data.model.CustomRoutineModel
import com.example.data.model.ExerciseLogDraft
import com.example.data.model.RoutineCatalog
import com.example.data.model.RoutineType
import com.example.data.model.TtsVoiceOption
import com.example.data.model.VariantLevel
import com.example.data.model.WorkoutSessionModel
import com.example.data.repository.WorkoutRepository
import com.example.service.AppUpdateManager
import com.example.service.AudioHapticEngine
import com.example.service.TimerSnapshot
import com.example.service.UpdateUiState
import com.example.service.WorkoutTimerEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
    ROUTINES,
    HISTORY,
    CALENDAR
}

sealed interface AppScreen {
    data object MainTabs : AppScreen
    data class RoutineDetail(val routineType: RoutineType) : AppScreen
    data class CustomRoutineDetail(val routineId: Long) : AppScreen
    data class CustomRoutineEditor(val editingRoutine: CustomRoutineModel?) : AppScreen
    data object ActiveTimer : AppScreen
    data object RpeLog : AppScreen
}

data class PendingRpeSession(
    val routineType: RoutineType,
    val customRoutineLabel: String? = null,
    val startedAtTimestamp: Long,
    val totalDurationSec: Int,
    val completed: Boolean,
    val logs: List<ExerciseLogDraft>,
    val rpeScore: Int = 8,
    val notes: String = "",
    val isSaving: Boolean = false
) {
    val displayTitle: String
        get() = customRoutineLabel?.takeIf { it.isNotBlank() } ?: routineType.title
}

data class HistoryUiState(
    val isLoading: Boolean = true,
    val sessions: List<WorkoutSessionModel> = emptyList(),
    val barProgress: List<BarExerciseProgress> = emptyList(),
    val errorMessage: String? = null
)

data class AppUiState(
    val currentTab: MainTab = MainTab.ROUTINES,
    val currentScreen: AppScreen = AppScreen.MainTabs,
    val variants: Map<String, VariantLevel> = RoutineCatalog.defaultVariants(),
    val barBlockMode: BarBlockMode = BarBlockMode.REPS_AUTO_REST,
    val machineResistance: String = "",
    val customRoutines: List<CustomRoutineModel> = emptyList(),
    val pendingRpe: PendingRpeSession? = null,
    val history: HistoryUiState = HistoryUiState(),
    val transientError: String? = null,
    val transientMessage: String? = null,
    val isSavingCustomRoutine: Boolean = false,
    val customEditorError: String? = null,
    val timer: TimerSnapshot = TimerSnapshot(),
    val audioPreferences: AudioPreferences = AudioPreferences(),
    val availableSpanishVoices: List<TtsVoiceOption> = emptyList(),
    val suggestGoogleVoiceUpdate: Boolean = false,
    val audioFocusLost: Boolean = false,
    val audioWarning: String? = null,
    val update: UpdateUiState = UpdateUiState()
)

class MainViewModel(
    private val repository: WorkoutRepository,
    private val timerEngine: WorkoutTimerEngine,
    private val audioHapticEngine: AudioHapticEngine,
    private val appUpdateManager: AppUpdateManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AppUiState(
            timer = timerEngine.state.value,
            audioPreferences = audioHapticEngine.preferences.value,
            availableSpanishVoices = audioHapticEngine.availableSpanishVoices.value,
            suggestGoogleVoiceUpdate = audioHapticEngine.suggestGoogleVoiceUpdate.value,
            audioFocusLost = audioHapticEngine.audioFocusLost.value,
            audioWarning = audioHapticEngine.audioWarning.value,
            update = appUpdateManager.uiState.value
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var historyJob: Job? = null
    private var customRoutinesJob: Job? = null

    init {
        observeSessions()
        observeCustomRoutines()
        observeTimer()
        observeAudio()
        observeUpdates()
        viewModelScope.launch {
            appUpdateManager.checkForUpdates(manual = false)
        }
    }

    private fun observeSessions() {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            repository.sessions
                .catch { throwable ->
                    val detail = when (throwable) {
                        is SQLiteException -> "Error leyendo base de datos local: ${throwable.localizedMessage ?: "SQLite"}"
                        else -> "No se pudo cargar el historial: ${throwable.localizedMessage ?: "error desconocido"}"
                    }
                    _uiState.update {
                        it.copy(history = it.history.copy(isLoading = false, errorMessage = detail))
                    }
                }
                .collect { sessions ->
                    val barProgress = repository.computeBarAndIsometricProgress(sessions)
                    _uiState.update {
                        it.copy(
                            history = it.history.copy(
                                isLoading = false,
                                sessions = sessions,
                                barProgress = barProgress,
                                errorMessage = null
                            )
                        )
                    }
                }
        }
    }

    private fun observeCustomRoutines() {
        customRoutinesJob?.cancel()
        customRoutinesJob = viewModelScope.launch {
            repository.customRoutines
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            transientError = "No se pudieron cargar tus rutinas: ${throwable.localizedMessage ?: "error SQLite"}"
                        )
                    }
                }
                .collect { routines ->
                    _uiState.update { it.copy(customRoutines = routines) }
                }
        }
    }

    private fun observeTimer() {
        viewModelScope.launch {
            timerEngine.state.collect { snapshot ->
                _uiState.update { current ->
                    val shouldOpenRpe = snapshot.isCompleted &&
                        current.currentScreen == AppScreen.ActiveTimer &&
                        current.pendingRpe == null
                    val pending = if (shouldOpenRpe) {
                        PendingRpeSession(
                            routineType = snapshot.routineType,
                            customRoutineLabel = snapshot.customRoutineLabel,
                            startedAtTimestamp = snapshot.startedAtTimestamp.takeIf { it > 0L }
                                ?: System.currentTimeMillis(),
                            totalDurationSec = (snapshot.totalElapsedMs / 1000L).toInt().coerceAtLeast(1),
                            completed = true,
                            logs = snapshot.completedLogs
                        )
                    } else {
                        current.pendingRpe
                    }
                    current.copy(
                        timer = snapshot,
                        pendingRpe = pending,
                        currentScreen = if (shouldOpenRpe) AppScreen.RpeLog else current.currentScreen
                    )
                }
            }
        }
    }

    private fun observeAudio() {
        viewModelScope.launch {
            audioHapticEngine.preferences.collect { prefs ->
                _uiState.update { it.copy(audioPreferences = prefs) }
            }
        }
        viewModelScope.launch {
            audioHapticEngine.availableSpanishVoices.collect { voices ->
                _uiState.update { it.copy(availableSpanishVoices = voices) }
            }
        }
        viewModelScope.launch {
            audioHapticEngine.suggestGoogleVoiceUpdate.collect { suggest ->
                _uiState.update { it.copy(suggestGoogleVoiceUpdate = suggest) }
            }
        }
        viewModelScope.launch {
            audioHapticEngine.audioFocusLost.collect { lost ->
                _uiState.update { it.copy(audioFocusLost = lost) }
            }
        }
        viewModelScope.launch {
            audioHapticEngine.audioWarning.collect { warning ->
                _uiState.update { it.copy(audioWarning = warning) }
            }
        }
    }

    private fun observeUpdates() {
        viewModelScope.launch {
            appUpdateManager.uiState.collect { updateState ->
                _uiState.update { current ->
                    val feedback = updateState.manualFeedbackMessage
                    if (!feedback.isNullOrBlank()) {
                        appUpdateManager.clearFeedback()
                        current.copy(update = updateState.copy(manualFeedbackMessage = null), transientMessage = feedback)
                    } else {
                        current.copy(update = updateState)
                    }
                }
            }
        }
    }

    fun checkUpdatesManually() {
        viewModelScope.launch {
            appUpdateManager.checkForUpdates(manual = true)
        }
    }

    fun downloadAndInstallUpdate() {
        viewModelScope.launch {
            appUpdateManager.downloadAndInstallRelease()
        }
    }

    fun snoozeUpdate() {
        viewModelScope.launch {
            appUpdateManager.snoozeUpdate()
        }
    }

    fun ignoreCurrentUpdate() {
        viewModelScope.launch {
            appUpdateManager.ignoreCurrentRelease()
        }
    }

    fun dismissUpdateDialog() {
        appUpdateManager.dismissDialog()
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(currentTab = tab, currentScreen = AppScreen.MainTabs) }
    }

    fun openRoutineDetail(routineType: RoutineType) {
        _uiState.update { it.copy(currentScreen = AppScreen.RoutineDetail(routineType)) }
    }

    fun openCustomRoutineDetail(routineId: Long) {
        _uiState.update { it.copy(currentScreen = AppScreen.CustomRoutineDetail(routineId)) }
    }

    fun openCustomRoutineEditor(editing: CustomRoutineModel? = null) {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.CustomRoutineEditor(editing),
                customEditorError = null
            )
        }
    }

    fun navigateBack() {
        _uiState.update { current ->
            when (current.currentScreen) {
                is AppScreen.RoutineDetail,
                is AppScreen.CustomRoutineDetail,
                is AppScreen.CustomRoutineEditor,
                is AppScreen.ActiveTimer -> current.copy(
                    currentScreen = AppScreen.MainTabs,
                    customEditorError = null
                )
                is AppScreen.RpeLog -> current.copy(
                    currentScreen = AppScreen.MainTabs,
                    pendingRpe = null
                )
                AppScreen.MainTabs -> current
            }
        }
    }

    fun resumeActiveTimerScreen() {
        if (_uiState.value.timer.isActive) {
            _uiState.update { it.copy(currentScreen = AppScreen.ActiveTimer) }
        }
    }

    fun selectVariant(exerciseId: String, level: VariantLevel) {
        _uiState.update { it.copy(variants = it.variants + (exerciseId to level)) }
    }

    fun selectBarBlockMode(mode: BarBlockMode) {
        _uiState.update { it.copy(barBlockMode = mode) }
    }

    fun updateMachineResistance(value: String) {
        _uiState.update { it.copy(machineResistance = value.take(36)) }
    }

    fun updateAudioPreferences(transform: (AudioPreferences) -> AudioPreferences) {
        val updated = transform(audioHapticEngine.preferences.value)
        audioHapticEngine.updatePreferences(updated)
    }

    fun testTtsVoice() {
        audioHapticEngine.speakTestSample()
    }

    fun dismissAudioWarning() {
        audioHapticEngine.clearWarning()
    }

    fun requestAudioResume() {
        audioHapticEngine.requestAudioFocusForCue()
    }

    fun startRoutine(routineType: RoutineType) {
        val state = _uiState.value
        timerEngine.startRoutine(
            routineType = routineType,
            variants = state.variants,
            barMode = state.barBlockMode,
            machineResistance = state.machineResistance
        )
        _uiState.update {
            it.copy(
                pendingRpe = null,
                currentScreen = AppScreen.ActiveTimer,
                transientError = null
            )
        }
    }

    fun startCustomRoutine(routine: CustomRoutineModel) {
        if (routine.exercises.isEmpty()) {
            _uiState.update { it.copy(transientError = "Esta rutina no tiene ejercicios configurados.") }
            return
        }
        timerEngine.startCustomRoutine(
            routine = routine,
            variants = _uiState.value.variants
        )
        _uiState.update {
            it.copy(
                pendingRpe = null,
                currentScreen = AppScreen.ActiveTimer,
                transientError = null
            )
        }
    }

    fun saveCustomRoutine(routine: CustomRoutineModel) {
        if (_uiState.value.isSavingCustomRoutine) return
        _uiState.update { it.copy(isSavingCustomRoutine = true, customEditorError = null) }
        viewModelScope.launch {
            val result = repository.saveCustomRoutine(routine)
            result.fold(
                onSuccess = { savedId ->
                    _uiState.update {
                        it.copy(
                            isSavingCustomRoutine = false,
                            customEditorError = null,
                            currentScreen = AppScreen.CustomRoutineDetail(savedId),
                            transientMessage = "Rutina «${routine.name.trim()}» guardada."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSavingCustomRoutine = false,
                            customEditorError = error.localizedMessage ?: "No se pudo guardar la rutina."
                        )
                    }
                }
            )
        }
    }

    fun deleteCustomRoutine(routineId: Long) {
        viewModelScope.launch {
            val result = repository.deleteCustomRoutine(routineId)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            currentScreen = AppScreen.MainTabs,
                            currentTab = MainTab.ROUTINES,
                            transientMessage = "Rutina eliminada."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(transientError = error.localizedMessage ?: "No se pudo eliminar la rutina.")
                    }
                }
            )
        }
    }

    fun togglePauseResume() = timerEngine.togglePauseResume()
    fun skipNext() = timerEngine.skipNext()
    fun skipPrevious() = timerEngine.skipPrevious()
    fun completeRepBasedStep() = timerEngine.completeRepBasedStep()
    fun updatePendingReps(reps: Int) = timerEngine.updatePendingReps(reps)
    fun updatePendingWeightKg(text: String) = timerEngine.updatePendingWeightKg(text)
    fun acknowledgeHardwareAlert() = timerEngine.acknowledgeHardwareAlert()

    fun finishEarlyToRpe() {
        val snapshot = timerEngine.finishEarlyToRpe()
        val pending = PendingRpeSession(
            routineType = snapshot.routineType,
            customRoutineLabel = snapshot.customRoutineLabel,
            startedAtTimestamp = snapshot.startedAtTimestamp.takeIf { it > 0L } ?: System.currentTimeMillis(),
            totalDurationSec = (snapshot.totalElapsedMs / 1000L).toInt().coerceAtLeast(1),
            completed = false,
            logs = snapshot.completedLogs
        )
        _uiState.update {
            it.copy(
                pendingRpe = pending,
                currentScreen = AppScreen.RpeLog
            )
        }
    }

    fun discardActiveOrPendingSession() {
        timerEngine.resetSession()
        _uiState.update {
            it.copy(
                pendingRpe = null,
                currentScreen = AppScreen.MainTabs
            )
        }
    }

    fun updateRpeScore(score: Int) {
        _uiState.update { state ->
            state.copy(pendingRpe = state.pendingRpe?.copy(rpeScore = score.coerceIn(1, 10)))
        }
    }

    fun updateRpeNotes(notes: String) {
        _uiState.update { state ->
            state.copy(pendingRpe = state.pendingRpe?.copy(notes = notes.take(400)))
        }
    }

    fun savePendingRpeSession() {
        val pending = _uiState.value.pendingRpe ?: return
        if (pending.isSaving) return
        _uiState.update { it.copy(pendingRpe = pending.copy(isSaving = true), transientError = null) }

        viewModelScope.launch {
            val result = repository.saveSession(
                routineType = pending.routineType,
                customRoutineLabel = pending.customRoutineLabel,
                dateTimestamp = pending.startedAtTimestamp,
                totalDurationSec = pending.totalDurationSec,
                completed = pending.completed,
                rpeScore = pending.rpeScore,
                notes = pending.notes,
                logs = pending.logs
            )
            result.fold(
                onSuccess = {
                    timerEngine.resetSession()
                    _uiState.update {
                        it.copy(
                            pendingRpe = null,
                            currentScreen = AppScreen.MainTabs,
                            currentTab = MainTab.HISTORY,
                            transientMessage = "Sesión guardada (RPE ${pending.rpeScore}/10)."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            pendingRpe = it.pendingRpe?.copy(isSaving = false),
                            transientError = error.localizedMessage ?: "No se pudo guardar la sesión."
                        )
                    }
                }
            )
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            val result = repository.deleteSession(sessionId)
            result.onFailure { error ->
                _uiState.update {
                    it.copy(transientError = error.localizedMessage ?: "Error al eliminar sesión.")
                }
            }
        }
    }

    fun retryLoadHistory() {
        _uiState.update { it.copy(history = it.history.copy(isLoading = true, errorMessage = null)) }
        observeSessions()
    }

    fun clearTransientAlerts() {
        _uiState.update { it.copy(transientError = null, transientMessage = null) }
    }

    class Factory(
        private val repository: WorkoutRepository,
        private val timerEngine: WorkoutTimerEngine,
        private val audioHapticEngine: AudioHapticEngine,
        private val appUpdateManager: AppUpdateManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(MainViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return MainViewModel(repository, timerEngine, audioHapticEngine, appUpdateManager) as T
        }
    }
}
