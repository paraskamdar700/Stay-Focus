package com.regainfree.app.data

import java.util.Calendar
import java.util.UUID

enum class TimerMode(val label: String) {
    COUNTDOWN("Timer"),
    STOPWATCH("Stopwatch"),
    POMODORO("Pomodoro")
}

enum class TimerPhase {
    FOCUS,
    BREAK
}

data class TimerState(
    val mode: TimerMode = TimerMode.COUNTDOWN,
    val phase: TimerPhase = TimerPhase.FOCUS,
    val isRunning: Boolean = false,
    val isStrictMode: Boolean = true,
    val remainingSeconds: Int = 60 * 60,
    val elapsedSeconds: Int = 0,
    val totalSeconds: Int = 60 * 60,
    val endEpochMillis: Long = 0L,
    val startEpochMillis: Long = 0L,
    val pomodoroWorkMinutes: Int = 25,
    val pomodoroBreakMinutes: Int = 5,
    val countdownMinutes: Int = 60,
    val breakCount: Int = 3
)

data class FocusSchedule(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Study Schedule",
    val startMinuteOfDay: Int = 19 * 60, // 07:00 PM
    val endMinuteOfDay: Int = 21 * 60,   // 09:00 PM
    val daysOfWeek: Set<Int> = setOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY
    ),
    val strictMode: Boolean = true,
    val alarmReminder: Boolean = false,
    val breakMinutes: Int = 5,
    val breakCount: Int = 4,
    val enabled: Boolean = true
) {
    fun isActiveAt(calendar: Calendar = Calendar.getInstance()): Boolean {
        if (!enabled || daysOfWeek.isEmpty()) return false
        val currentMinute = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val today = calendar.get(Calendar.DAY_OF_WEEK)

        return if (startMinuteOfDay <= endMinuteOfDay) {
            today in daysOfWeek && currentMinute in startMinuteOfDay until endMinuteOfDay
        } else {
            val yesterday = if (today == Calendar.SUNDAY) Calendar.SATURDAY else today - 1
            (today in daysOfWeek && currentMinute >= startMinuteOfDay) ||
                (yesterday in daysOfWeek && currentMinute < endMinuteOfDay)
        }
    }

    fun formatTimeRange(): String {
        return "${formatMinute12h(startMinuteOfDay)} - ${formatMinute12h(endMinuteOfDay)}"
    }

    companion object {
        fun formatMinute12h(minuteOfDay: Int): String {
            val h24 = (minuteOfDay / 60) % 24
            val m = minuteOfDay % 60
            val amPm = if (h24 < 12) "AM" else "PM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            return String.format("%02d:%02d %s", h12, m, amPm)
        }
    }
}

data class FocusStats(
    val todayDateKey: String = "",
    val todayFocusMinutes: Int = 0,
    val todaySessionsCompleted: Int = 0,
    val currentStreakDays: Int = 0,
    val lastFocusDateKey: String = "",
    val totalFocusMinutes: Int = 0,
    val dailyFocusGoalMinutes: Int = 8 * 60
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val todayUsageMinutes: Int = 0
)

data class RegainState(
    val blockedPackages: Set<String> = emptySet(),
    val dailyLimitsMinutes: Map<String, Int> = emptyMap(),
    val blockedWebsites: Set<String> = emptySet(),
    val blockYouTubeShorts: Boolean = true,
    val blockInstagramReels: Boolean = true,
    val blockFacebookReels: Boolean = false,
    val blockSplitScreen: Boolean = true,
    val blockFloatingWindow: Boolean = true,
    val schedules: List<FocusSchedule> = emptyList(),
    val timerState: TimerState = TimerState(),
    val stats: FocusStats = FocusStats()
)
