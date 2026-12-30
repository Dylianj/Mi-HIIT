package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.PulsoApplication
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class WorkoutTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as PulsoApplication
        val engine = app.timerEngine

        when (intent?.action) {
            ACTION_PAUSE -> engine.pause()
            ACTION_RESUME -> engine.resume()
            ACTION_STOP -> {
                engine.finishEarlyToRpe()
                stopSelfAndForeground()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                val notification = buildNotification(engine.state.value)
                startInForeground(notification)
                observeTimerState(engine)
            }
        }
        return START_STICKY
    }

    private fun observeTimerState(engine: WorkoutTimerEngine) {
        if (observerJob?.isActive == true) return
        observerJob = serviceScope.launch {
            engine.state
                .map { snapshot ->
                    NotificationRenderKey(
                        isActive = snapshot.isActive,
                        isCompleted = snapshot.isCompleted,
                        isPaused = snapshot.isPaused,
                        phaseLabel = snapshot.displayPhase.displayLabel,
                        exerciseName = snapshot.currentStep?.exerciseName.orEmpty(),
                        remainingSec = ((snapshot.stepRemainingMs + 999L) / 1000L).toInt(),
                        isRepBased = snapshot.currentStep?.isRepBased == true
                    )
                }
                .distinctUntilChanged()
                .collect { key ->
                    if (!key.isActive && !key.isCompleted) {
                        stopSelfAndForeground()
                        return@collect
                    }
                    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    manager.notify(NOTIFICATION_ID, buildNotification(engine.state.value))
                    if (key.isCompleted) {
                        stopSelfAndForeground()
                    }
                }
        }
    }

    private fun startInForeground(notification: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun buildNotification(snapshot: TimerSnapshot): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleActionIntent = Intent(this, WorkoutTimerService::class.java).apply {
            action = if (snapshot.isPaused) ACTION_RESUME else ACTION_PAUSE
        }
        val togglePending = PendingIntent.getService(
            this,
            101,
            toggleActionIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, WorkoutTimerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val step = snapshot.currentStep
        val timeText = when {
            snapshot.isCompleted -> "Completado"
            step?.isRepBased == true -> step.targetRepsHint ?: "Reps"
            else -> formatMmSs(((snapshot.stepRemainingMs + 999L) / 1000L).toInt())
        }
        val title = "${snapshot.displayPhase.displayLabel} · $timeText"
        val body = step?.exerciseName ?: snapshot.routineType.title

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_pulso)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(contentPending)
            .setOngoing(snapshot.isActive && !snapshot.isCompleted)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                0,
                if (snapshot.isPaused) getString(R.string.timer_notification_resume)
                else getString(R.string.timer_notification_pause),
                togglePending
            )
            .addAction(0, getString(R.string.timer_notification_stop), stopPending)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.timer_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.timer_notification_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pulso_hiit:timer_wakelock").apply {
            setReferenceCounted(false)
            acquire(60 * 60 * 1000L) // Max 60 min safety cap
        }
    }

    private fun stopSelfAndForeground() {
        observerJob?.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        observerJob?.cancel()
        serviceScope.cancel()
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
        wakeLock = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private data class NotificationRenderKey(
        val isActive: Boolean,
        val isCompleted: Boolean,
        val isPaused: Boolean,
        val phaseLabel: String,
        val exerciseName: String,
        val remainingSec: Int,
        val isRepBased: Boolean
    )

    companion object {
        const val CHANNEL_ID = "pulso_timer_channel"
        const val NOTIFICATION_ID = 4041
        const val ACTION_START = "com.example.action.TIMER_START"
        const val ACTION_PAUSE = "com.example.action.TIMER_PAUSE"
        const val ACTION_RESUME = "com.example.action.TIMER_RESUME"
        const val ACTION_STOP = "com.example.action.TIMER_STOP"

        fun start(context: Context) {
            val intent = Intent(context, WorkoutTimerService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WorkoutTimerService::class.java))
        }

        private fun formatMmSs(totalSec: Int): String {
            val safe = totalSec.coerceAtLeast(0)
            val m = safe / 60
            val s = safe % 60
            return "%02d:%02d".format(m, s)
        }
    }
}
