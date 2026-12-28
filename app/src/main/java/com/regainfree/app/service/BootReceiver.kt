package com.regainfree.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.regainfree.app.data.FocusRepository
import com.regainfree.app.data.TimerMode

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) return

        val repo = FocusRepository.get(context)
        val timer = repo.currentState().timerState
        val now = System.currentTimeMillis()

        if (timer.isRunning) {
            if (timer.mode == TimerMode.STOPWATCH || timer.endEpochMillis > now) {
                FocusTimerService.start(context)
            } else {
                // Timer expired while device was off
                repo.updateTimerState {
                    it.copy(
                        isRunning = false,
                        remainingSeconds = it.totalSeconds,
                        endEpochMillis = 0L
                    )
                }
            }
        }
    }
}
