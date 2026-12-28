package com.regainfree.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FocusRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("regain_free_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<RegainState> = _state.asStateFlow()

    fun currentState(): RegainState = _state.value

    fun isAppBlockingActive(now: Calendar = Calendar.getInstance()): Boolean {
        val s = _state.value
        val timerBlocking = s.timerState.isRunning && s.timerState.phase == TimerPhase.FOCUS
        val scheduleBlocking = s.schedules.any { it.isActiveAt(now) }
        return timerBlocking || scheduleBlocking
    }

    fun activeSchedule(now: Calendar = Calendar.getInstance()): FocusSchedule? {
        return _state.value.schedules.firstOrNull { it.isActiveAt(now) }
    }

    fun isStrictProtectionActive(now: Calendar = Calendar.getInstance()): Boolean {
        val s = _state.value
        val strictTimer = s.timerState.isRunning && s.timerState.isStrictMode
        val strictSchedule = s.schedules.any { it.strictMode && it.isActiveAt(now) }
        return strictTimer || strictSchedule
    }

    fun canModifySchedule(scheduleId: String, now: Calendar = Calendar.getInstance()): Boolean {
        val schedule = _state.value.schedules.firstOrNull { it.id == scheduleId } ?: return true
        return !(schedule.strictMode && schedule.isActiveAt(now))
    }

    fun toggleBlockedPackage(packageName: String) {
        updateState { current ->
            val updated = current.blockedPackages.toMutableSet()
            if (!updated.add(packageName)) {
                if (isStrictProtectionActive()) return@updateState current
                updated.remove(packageName)
            }
            current.copy(blockedPackages = updated)
        }
    }

    fun setDailyLimit(packageName: String, minutes: Int, todayUsageMinutes: Int = 0) {
        updateState { current ->
            val currentLimit = current.dailyLimitsMinutes[packageName] ?: 0
            val limitReachedToday = currentLimit > 0 && todayUsageMinutes >= currentLimit
            if ((isStrictProtectionActive() || limitReachedToday) &&
                currentLimit > 0 &&
                (minutes == 0 || minutes > currentLimit)
            ) {
                return@updateState current
            }
            val updated = current.dailyLimitsMinutes.toMutableMap()
            if (minutes <= 0) updated.remove(packageName) else updated[packageName] = minutes
            current.copy(dailyLimitsMinutes = updated)
        }
    }

    fun addBlockedWebsite(domain: String) {
        val clean = domain.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore("/")
        if (clean.isBlank()) return
        updateState { it.copy(blockedWebsites = it.blockedWebsites + clean) }
    }

    fun removeBlockedWebsite(domain: String) {
        if (isStrictProtectionActive()) return
        updateState { it.copy(blockedWebsites = it.blockedWebsites - domain) }
    }

    fun setBlockYouTubeShorts(enabled: Boolean) {
        if (!enabled && isStrictProtectionActive()) return
        updateState { it.copy(blockYouTubeShorts = enabled) }
    }

    fun setBlockInstagramReels(enabled: Boolean) {
        if (!enabled && isStrictProtectionActive()) return
        updateState { it.copy(blockInstagramReels = enabled) }
    }

    fun setBlockFacebookReels(enabled: Boolean) {
        if (!enabled && isStrictProtectionActive()) return
        updateState { it.copy(blockFacebookReels = enabled) }
    }

    fun setBlockSplitScreen(enabled: Boolean) {
        if (!enabled && isStrictProtectionActive()) return
        updateState { it.copy(blockSplitScreen = enabled) }
    }

    fun setBlockFloatingWindow(enabled: Boolean) {
        if (!enabled && isStrictProtectionActive()) return
        updateState { it.copy(blockFloatingWindow = enabled) }
    }

    fun setDailyFocusGoalMinutes(minutes: Int) {
        updateState { current ->
            current.copy(stats = current.stats.copy(dailyFocusGoalMinutes = minutes.coerceIn(30, 16 * 60)))
        }
    }

    fun upsertSchedule(schedule: FocusSchedule) {
        if (!canModifySchedule(schedule.id)) return
        updateState { current ->
            val list = current.schedules.toMutableList()
            val idx = list.indexOfFirst { it.id == schedule.id }
            if (idx >= 0) list[idx] = schedule else list.add(schedule)
            current.copy(schedules = list)
        }
    }

    fun deleteSchedule(scheduleId: String) {
        if (!canModifySchedule(scheduleId)) return
        updateState { current ->
            current.copy(schedules = current.schedules.filterNot { it.id == scheduleId })
        }
    }

    fun updateTimerState(transform: (TimerState) -> TimerState) {
        updateState { current ->
            current.copy(timerState = transform(current.timerState))
        }
    }

    fun recordCompletedFocusMinutes(minutes: Int, sessionCompleted: Boolean) {
        if (minutes <= 0 && !sessionCompleted) return
        val today = dateKey(Date())
        val yesterday = dateKey(Date(System.currentTimeMillis() - 86_400_000L))
        updateState { current ->
            val prev = current.stats
            val sameDay = prev.todayDateKey == today
            val newTodayMinutes = (if (sameDay) prev.todayFocusMinutes else 0) + minutes
            val newTodaySessions = (if (sameDay) prev.todaySessionsCompleted else 0) + if (sessionCompleted) 1 else 0
            val newStreak = when {
                prev.lastFocusDateKey == today -> maxOf(1, prev.currentStreakDays)
                prev.lastFocusDateKey == yesterday -> prev.currentStreakDays + 1
                else -> 1
            }
            current.copy(
                stats = prev.copy(
                    todayDateKey = today,
                    todayFocusMinutes = newTodayMinutes,
                    todaySessionsCompleted = newTodaySessions,
                    currentStreakDays = newStreak,
                    lastFocusDateKey = today,
                    totalFocusMinutes = prev.totalFocusMinutes + minutes
                )
            )
        }
    }

    private inline fun updateState(transform: (RegainState) -> RegainState) {
        val next = transform(_state.value)
        _state.value = next
        saveState(next)
    }

    private fun saveState(state: RegainState) {
        val root = JSONObject().apply {
            put("blockedPackages", JSONArray(state.blockedPackages.toList()))
            put("dailyLimits", JSONObject().apply {
                state.dailyLimitsMinutes.forEach { (k, v) -> put(k, v) }
            })
            put("blockedWebsites", JSONArray(state.blockedWebsites.toList()))
            put("blockYouTubeShorts", state.blockYouTubeShorts)
            put("blockInstagramReels", state.blockInstagramReels)
            put("blockFacebookReels", state.blockFacebookReels)
            put("blockSplitScreen", state.blockSplitScreen)
            put("blockFloatingWindow", state.blockFloatingWindow)
            put("schedules", JSONArray().apply {
                state.schedules.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("start", s.startMinuteOfDay)
                        put("end", s.endMinuteOfDay)
                        put("days", JSONArray(s.daysOfWeek.toList()))
                        put("strict", s.strictMode)
                        put("alarmReminder", s.alarmReminder)
                        put("breakMinutes", s.breakMinutes)
                        put("breakCount", s.breakCount)
                        put("enabled", s.enabled)
                    })
                }
            })
            put("timer", JSONObject().apply {
                val t = state.timerState
                put("mode", t.mode.name)
                put("phase", t.phase.name)
                put("isRunning", t.isRunning)
                put("isStrictMode", t.isStrictMode)
                put("remainingSeconds", t.remainingSeconds)
                put("elapsedSeconds", t.elapsedSeconds)
                put("totalSeconds", t.totalSeconds)
                put("endEpochMillis", t.endEpochMillis)
                put("startEpochMillis", t.startEpochMillis)
                put("pomodoroWorkMinutes", t.pomodoroWorkMinutes)
                put("pomodoroBreakMinutes", t.pomodoroBreakMinutes)
                put("countdownMinutes", t.countdownMinutes)
                put("breakCount", t.breakCount)
            })
            put("stats", JSONObject().apply {
                val st = state.stats
                put("todayDateKey", st.todayDateKey)
                put("todayFocusMinutes", st.todayFocusMinutes)
                put("todaySessionsCompleted", st.todaySessionsCompleted)
                put("currentStreakDays", st.currentStreakDays)
                put("lastFocusDateKey", st.lastFocusDateKey)
                put("totalFocusMinutes", st.totalFocusMinutes)
                put("dailyFocusGoalMinutes", st.dailyFocusGoalMinutes)
            })
        }
        prefs.edit().putString(KEY_STATE_JSON, root.toString()).apply()
    }

    private fun loadState(): RegainState {
        val raw = prefs.getString(KEY_STATE_JSON, null) ?: return RegainState(
            stats = FocusStats(todayDateKey = dateKey(Date()))
        )
        return try {
            val root = JSONObject(raw)
            val blocked = mutableSetOf<String>()
            root.optJSONArray("blockedPackages")?.let { arr ->
                for (i in 0 until arr.length()) blocked.add(arr.getString(i))
            }
            val limits = mutableMapOf<String, Int>()
            root.optJSONObject("dailyLimits")?.let { obj ->
                obj.keys().forEach { k -> limits[k] = obj.optInt(k, 0) }
            }
            val websites = mutableSetOf<String>()
            root.optJSONArray("blockedWebsites")?.let { arr ->
                for (i in 0 until arr.length()) websites.add(arr.getString(i))
            }
            val schedules = mutableListOf<FocusSchedule>()
            root.optJSONArray("schedules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val days = mutableSetOf<Int>()
                    o.optJSONArray("days")?.let { dArr ->
                        for (j in 0 until dArr.length()) days.add(dArr.getInt(j))
                    }
                    schedules.add(
                        FocusSchedule(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            startMinuteOfDay = o.getInt("start"),
                            endMinuteOfDay = o.getInt("end"),
                            daysOfWeek = days,
                            strictMode = o.optBoolean("strict", true),
                            alarmReminder = o.optBoolean("alarmReminder", false),
                            breakMinutes = o.optInt("breakMinutes", 5),
                            breakCount = o.optInt("breakCount", 4),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
            val tObj = root.optJSONObject("timer")
            val timer = if (tObj != null) {
                TimerState(
                    mode = runCatching { TimerMode.valueOf(tObj.optString("mode")) }.getOrDefault(TimerMode.COUNTDOWN),
                    phase = runCatching { TimerPhase.valueOf(tObj.optString("phase")) }.getOrDefault(TimerPhase.FOCUS),
                    isRunning = tObj.optBoolean("isRunning", false),
                    isStrictMode = tObj.optBoolean("isStrictMode", true),
                    remainingSeconds = tObj.optInt("remainingSeconds", 60 * 60),
                    elapsedSeconds = tObj.optInt("elapsedSeconds", 0),
                    totalSeconds = tObj.optInt("totalSeconds", 60 * 60),
                    endEpochMillis = tObj.optLong("endEpochMillis", 0L),
                    startEpochMillis = tObj.optLong("startEpochMillis", 0L),
                    pomodoroWorkMinutes = tObj.optInt("pomodoroWorkMinutes", 25),
                    pomodoroBreakMinutes = tObj.optInt("pomodoroBreakMinutes", 5),
                    countdownMinutes = tObj.optInt("countdownMinutes", 60),
                    breakCount = tObj.optInt("breakCount", 3)
                )
            } else TimerState()

            val sObj = root.optJSONObject("stats")
            val today = dateKey(Date())
            val stats = if (sObj != null) {
                val savedToday = sObj.optString("todayDateKey", today)
                val sameDay = savedToday == today
                FocusStats(
                    todayDateKey = today,
                    todayFocusMinutes = if (sameDay) sObj.optInt("todayFocusMinutes", 0) else 0,
                    todaySessionsCompleted = if (sameDay) sObj.optInt("todaySessionsCompleted", 0) else 0,
                    currentStreakDays = sObj.optInt("currentStreakDays", 0),
                    lastFocusDateKey = sObj.optString("lastFocusDateKey", ""),
                    totalFocusMinutes = sObj.optInt("totalFocusMinutes", 0),
                    dailyFocusGoalMinutes = sObj.optInt("dailyFocusGoalMinutes", 8 * 60)
                )
            } else FocusStats(todayDateKey = today)

            RegainState(
                blockedPackages = blocked,
                dailyLimitsMinutes = limits,
                blockedWebsites = websites,
                blockYouTubeShorts = root.optBoolean("blockYouTubeShorts", true),
                blockInstagramReels = root.optBoolean("blockInstagramReels", true),
                blockFacebookReels = root.optBoolean("blockFacebookReels", false),
                blockSplitScreen = root.optBoolean("blockSplitScreen", true),
                blockFloatingWindow = root.optBoolean("blockFloatingWindow", true),
                schedules = schedules,
                timerState = timer,
                stats = stats
            )
        } catch (_: Exception) {
            RegainState(stats = FocusStats(todayDateKey = dateKey(Date())))
        }
    }

    private fun dateKey(date: Date): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
    }

    companion object {
        private const val KEY_STATE_JSON = "regain_state_v1"

        @Volatile
        private var instance: FocusRepository? = null

        fun get(context: Context): FocusRepository {
            return instance ?: synchronized(this) {
                instance ?: FocusRepository(context).also { instance = it }
            }
        }
    }
}
