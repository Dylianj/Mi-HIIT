package com.example

import android.app.Application
import com.example.data.local.AudioPreferencesRepository
import com.example.data.local.PulsoDatabase
import com.example.data.local.UpdatePreferencesRepository
import com.example.data.repository.WorkoutRepository
import com.example.service.AppUpdateManager
import com.example.service.AudioHapticEngine
import com.example.service.WorkoutTimerEngine

class PulsoApplication : Application() {

    lateinit var database: PulsoDatabase
        private set

    lateinit var repository: WorkoutRepository
        private set

    lateinit var audioPreferencesRepository: AudioPreferencesRepository
        private set

    lateinit var updatePreferencesRepository: UpdatePreferencesRepository
        private set

    lateinit var audioHapticEngine: AudioHapticEngine
        private set

    lateinit var timerEngine: WorkoutTimerEngine
        private set

    lateinit var appUpdateManager: AppUpdateManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = PulsoDatabase.getInstance(this)
        repository = WorkoutRepository(database.workoutDao())
        audioPreferencesRepository = AudioPreferencesRepository(this)
        updatePreferencesRepository = UpdatePreferencesRepository(this)
        audioHapticEngine = AudioHapticEngine(this, audioPreferencesRepository)
        timerEngine = WorkoutTimerEngine(audioHapticEngine)
        appUpdateManager = AppUpdateManager(this, updatePreferencesRepository)
    }

    override fun onTerminate() {
        timerEngine.release()
        audioHapticEngine.release()
        super.onTerminate()
    }
}
