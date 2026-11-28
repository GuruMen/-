package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.data.DailyProgressRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class DailyProgressRepositoryTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    private fun createRepo(
        scope: TestScope,
        nowMillis: Long,
        fileName: String = "test_progress.preferences_pb",
    ): DailyProgressRepository {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { File(tmpFolder.root, fileName) },
        )
        return DailyProgressRepository(
            dataStore = dataStore,
            currentTimeMillisProvider = { nowMillis },
        )
    }

    @Test
    fun recordsAndAccumulatesDailyBreathworkDurationAndSessions() = runTest(UnconfinedTestDispatcher()) {
        val fixedNow = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 28, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val repo = createRepo(this, fixedNow)

        repo.recordBreathworkProgress(
            durationSeconds = 180,
            cyclesCompleted = 18,
            countAsCompletedSession = true,
        )
        repo.recordBreathworkProgress(
            durationSeconds = 120,
            cyclesCompleted = 12,
            countAsCompletedSession = true,
        )

        val summary = repo.progressFlow.first()
        assertEquals("2026-11-28", summary.todayDateKey)
        assertEquals(300, summary.todaySeconds)
        assertEquals(2, summary.todaySessions)
        assertEquals(30, summary.todayCycles)
        assertEquals(300, summary.totalAllTimeSeconds)
        assertEquals(2, summary.totalAllTimeSessions)
        assertEquals(1, summary.currentStreakDays)
        assertEquals(7, summary.last7Days.size)
        assertEquals(300, summary.last7Days.last().totalSeconds)
    }

    @Test
    fun calculatesMultiDayStreakAndCustomGoal() = runTest(UnconfinedTestDispatcher()) {
        val fixedNow = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 28, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val repo = createRepo(this, fixedNow, "test_streak.preferences_pb")

        repo.recordBreathworkProgress(durationSeconds = 240, countAsCompletedSession = true, dateKey = "2026-11-26")
        repo.recordBreathworkProgress(durationSeconds = 300, countAsCompletedSession = true, dateKey = "2026-11-27")
        repo.recordBreathworkProgress(durationSeconds = 600, countAsCompletedSession = true, dateKey = "2026-11-28")
        repo.setDailyGoalMinutes(15)

        val summary = repo.progressFlow.first()
        assertEquals(3, summary.currentStreakDays)
        assertEquals(15, summary.dailyGoalMinutes)
        assertEquals(600, summary.todaySeconds)
        assertEquals(1140, summary.totalAllTimeSeconds)
        assertEquals(3, summary.totalAllTimeSessions)
    }
}
