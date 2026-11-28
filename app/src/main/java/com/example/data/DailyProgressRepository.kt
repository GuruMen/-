package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DailyProgressEntry
import com.example.model.DailyProgressSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Context.dailyProgressDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dykhanie_daily_progress",
)

/**
 * Local Jetpack DataStore repository tracking daily and lifetime breathwork progress:
 * total duration (seconds), completed session counts, completed breath cycles,
 * consecutive practice streak, 7-day breakdown, and customizable daily goal.
 */
class DailyProgressRepository(
    private val dataStore: DataStore<Preferences>,
    private val currentTimeMillisProvider: () -> Long = { System.currentTimeMillis() },
) {
    constructor(context: Context) : this(context.applicationContext.dailyProgressDataStore)

    private object Keys {
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val TOTAL_ALL_TIME_SECONDS = intPreferencesKey("total_all_time_seconds")
        val TOTAL_ALL_TIME_SESSIONS = intPreferencesKey("total_all_time_sessions")

        fun dailySecondsKey(dateKey: String) = intPreferencesKey("daily_sec_$dateKey")
        fun dailySessionsKey(dateKey: String) = intPreferencesKey("daily_sessions_$dateKey")
        fun dailyCyclesKey(dateKey: String) = intPreferencesKey("daily_cycles_$dateKey")
    }

    val progressFlow: Flow<DailyProgressSummary> = dataStore.data
        .catch { e ->
            if (e is IOException) {
                emit(emptyPreferences())
            } else {
                throw e
            }
        }
        .map { prefs -> buildSummary(prefs) }

    /**
     * Logs breathwork duration, cycles, and optionally increments the completed session count
     * for the given calendar day (defaults to today).
     */
    suspend fun recordBreathworkProgress(
        durationSeconds: Int,
        cyclesCompleted: Int = 0,
        countAsCompletedSession: Boolean = false,
        dateKey: String = todayDateKey(),
    ) {
        val safeDuration = durationSeconds.coerceAtLeast(0)
        val safeCycles = cyclesCompleted.coerceAtLeast(0)
        if (safeDuration == 0 && safeCycles == 0 && !countAsCompletedSession) return

        dataStore.edit { prefs ->
            val secKey = Keys.dailySecondsKey(dateKey)
            val sessKey = Keys.dailySessionsKey(dateKey)
            val cycKey = Keys.dailyCyclesKey(dateKey)

            prefs[secKey] = (prefs[secKey] ?: 0) + safeDuration
            prefs[cycKey] = (prefs[cycKey] ?: 0) + safeCycles
            prefs[Keys.TOTAL_ALL_TIME_SECONDS] = (prefs[Keys.TOTAL_ALL_TIME_SECONDS] ?: 0) + safeDuration

            if (countAsCompletedSession) {
                prefs[sessKey] = (prefs[sessKey] ?: 0) + 1
                prefs[Keys.TOTAL_ALL_TIME_SESSIONS] = (prefs[Keys.TOTAL_ALL_TIME_SESSIONS] ?: 0) + 1
            }
        }
    }

    suspend fun setDailyGoalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 180)
        dataStore.edit { prefs ->
            prefs[Keys.DAILY_GOAL_MINUTES] = clamped
        }
    }

    fun todayDateKey(): String = formatDateKey(currentTimeMillisProvider())

    private fun buildSummary(prefs: Preferences): DailyProgressSummary {
        val nowMillis = currentTimeMillisProvider()
        val todayKey = formatDateKey(nowMillis)
        val goalMin = (prefs[Keys.DAILY_GOAL_MINUTES] ?: DEFAULT_GOAL_MINUTES).coerceIn(1, 180)

        val todaySeconds = prefs[Keys.dailySecondsKey(todayKey)] ?: 0
        val todaySessions = prefs[Keys.dailySessionsKey(todayKey)] ?: 0
        val todayCycles = prefs[Keys.dailyCyclesKey(todayKey)] ?: 0

        val last7Days = buildLast7Days(prefs, nowMillis)
        val streak = calculateStreak(prefs, nowMillis)

        return DailyProgressSummary(
            todayDateKey = todayKey,
            todaySeconds = todaySeconds,
            todaySessions = todaySessions,
            todayCycles = todayCycles,
            dailyGoalMinutes = goalMin,
            currentStreakDays = streak,
            totalAllTimeSeconds = prefs[Keys.TOTAL_ALL_TIME_SECONDS] ?: todaySeconds,
            totalAllTimeSessions = prefs[Keys.TOTAL_ALL_TIME_SESSIONS] ?: todaySessions,
            last7Days = last7Days,
        )
    }

    private fun buildLast7Days(prefs: Preferences, nowMillis: Long): List<DailyProgressEntry> {
        val ruLocale = Locale("ru")
        val dayFmt = SimpleDateFormat("EE", ruLocale)
        val cal = Calendar.getInstance()
        val entries = mutableListOf<DailyProgressEntry>()

        for (offset in 6 downTo 0) {
            cal.timeInMillis = nowMillis
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val date = cal.time
            val key = formatDateKey(date.time)
            val shortLabel = dayFmt.format(date)
                .replace(".", "")
                .replaceFirstChar { it.uppercase(ruLocale) }
            entries.add(
                DailyProgressEntry(
                    dateKey = key,
                    dayShortLabel = shortLabel,
                    totalSeconds = prefs[Keys.dailySecondsKey(key)] ?: 0,
                    sessionsCount = prefs[Keys.dailySessionsKey(key)] ?: 0,
                    isToday = offset == 0,
                )
            )
        }
        return entries
    }

    private fun calculateStreak(prefs: Preferences, nowMillis: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis

        // If today has no logged practice yet, check if yesterday keeps an active streak alive
        val todayKey = formatDateKey(cal.timeInMillis)
        val practicedToday = (prefs[Keys.dailySecondsKey(todayKey)] ?: 0) > 0
        if (!practicedToday) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        var streak = 0
        // Scan backwards up to 365 consecutive days
        for (i in 0 until 365) {
            val key = formatDateKey(cal.timeInMillis)
            val sec = prefs[Keys.dailySecondsKey(key)] ?: 0
            if (sec > 0) {
                streak += 1
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    private fun formatDateKey(timeMillis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(timeMillis))
    }

    companion object {
        const val DEFAULT_GOAL_MINUTES = 10
    }
}
