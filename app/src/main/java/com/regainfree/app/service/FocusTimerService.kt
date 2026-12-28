package com.regainfree.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.regainfree.app.MainActivity
import com.regainfree.app.data.FocusRepository
import com.regainfree.app.data.TimerMode
import com.regainfree.app.data.TimerPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null
    private lateinit var repo: FocusRepository

    override fun onCreate() {
        super.onCreate()
        repo = FocusRepository.get(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                val t = repo.currentState().timerState
                if (!t.isStrictMode) {
                    stopTimerCleanly()
                }
                return START_NOT_STICKY
            }
        }

        startForeground(NOTIFICATION_ID, buildNotification("Focus session active"))
        startTicking()
        return START_NOT_STICKY
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (isActive) {
                val t = repo.currentState().timerState
                if (!t.isRunning) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                val now = System.currentTimeMillis()
                if (t.mode == TimerMode.STOPWATCH) {
                    val elapsed = ((now - t.startEpochMillis) / 1000L).toInt().coerceAtLeast(0)
                    repo.updateTimerState { it.copy(elapsedSeconds = elapsed) }
                    updateNotification("Stopwatch: ${formatSeconds(elapsed)}")
                } else {
                    val rem = ((t.endEpochMillis - now) / 1000L).toInt().coerceAtLeast(0)
                    if (rem <= 0) {
                        val shouldContinue = handleTimerFinished()
                        if (!shouldContinue) {
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                            break
                        }
                    } else {
                        repo.updateTimerState { it.copy(remainingSeconds = rem) }
                        val phaseLabel = if (t.phase == TimerPhase.FOCUS) "Focus" else "Break"
                        val strictTag = if (t.isStrictMode) " (Strict)" else ""
                        updateNotification("$phaseLabel$strictTag: ${formatSeconds(rem)}")
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun handleTimerFinished(): Boolean {
        val t = repo.currentState().timerState
        if (t.mode == TimerMode.POMODORO) {
            if (t.phase == TimerPhase.FOCUS) {
                repo.recordCompletedFocusMinutes(t.pomodoroWorkMinutes, sessionCompleted = true)
                val breakSec = t.pomodoroBreakMinutes * 60
                val now = System.currentTimeMillis()
                repo.updateTimerState {
                    it.copy(
                        phase = TimerPhase.BREAK,
                        remainingSeconds = breakSec,
                        totalSeconds = breakSec,
                        endEpochMillis = now + breakSec * 1000L
                    )
                }
                updateNotification("Break: ${formatSeconds(breakSec)}")
                return true
            } else {
                val workSec = t.pomodoroWorkMinutes * 60
                repo.updateTimerState {
                    it.copy(
                        phase = TimerPhase.FOCUS,
                        isRunning = false,
                        remainingSeconds = workSec,
                        totalSeconds = workSec,
                        endEpochMillis = 0L
                    )
                }
                return false
            }
        } else {
            // Countdown finished
            repo.recordCompletedFocusMinutes(t.countdownMinutes, sessionCompleted = true)
            val totalSec = t.countdownMinutes * 60
            repo.updateTimerState {
                it.copy(
                    isRunning = false,
                    remainingSeconds = totalSec,
                    totalSeconds = totalSec,
                    endEpochMillis = 0L
                )
            }
            return false
        }
    }

    private fun stopTimerCleanly() {
        val t = repo.currentState().timerState
        if (t.mode == TimerMode.STOPWATCH && t.elapsedSeconds >= 60) {
            repo.recordCompletedFocusMinutes(t.elapsedSeconds / 60, sessionCompleted = true)
        }
        repo.updateTimerState {
            it.copy(
                isRunning = false,
                elapsedSeconds = 0,
                remainingSeconds = it.totalSeconds,
                endEpochMillis = 0L
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification(text: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(text))
    }

    private fun buildNotification(contentText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("StayFocused")
            .setContentText(contentText)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus Timer",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    private fun formatSeconds(totalSec: Int): String {
        val m = totalSec / 60
        val s = totalSec % 60
        return String.format("%02d:%02d", m, s)
    }

    override fun onDestroy() {
        tickJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "regain_focus_timer_channel"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.regainfree.app.ACTION_STOP_TIMER"

        fun start(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
