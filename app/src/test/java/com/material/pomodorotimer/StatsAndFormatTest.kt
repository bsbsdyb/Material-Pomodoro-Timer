package com.material.pomodorotimer

import com.material.pomodorotimer.data.FocusSessionEntity
import com.material.pomodorotimer.data.computeStats
import com.material.pomodorotimer.util.formatClock
import com.material.pomodorotimer.util.formatDurationMinutes
import com.material.pomodorotimer.util.formatTotalMinutes
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class StatsAndFormatTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    private val today: LocalDate = LocalDate.of(2026, 12, 20)

    private fun at(date: LocalDate, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(date, java.time.LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    private fun session(ended: Long, seconds: Long, mode: String = "COUNTDOWN") =
        FocusSessionEntity(mode = mode, startedAt = ended - seconds * 1000, endedAt = ended, durationSec = seconds, completed = true)

    @Test
    fun statsGroupByEndDateAndRoundToMinutes() {
        val sessions = listOf(
            session(at(today, 10), 1500),                 // today: 25 min
            session(at(today.minusDays(1), 23, 50), 600), // yesterday: 10 min
            session(at(today.minusDays(30), 12), 1200),   // outside 30-day window
            session(at(today, 0, 30), 90)                 // today 00:30, 1.5 min -> 2 min
        )
        val stats = computeStats(sessions, offsetMin = 0.0, today = today, zone = zone)
        assertEquals(30, stats.days.size)
        assertEquals(27, stats.days.last().minutes)
        assertEquals(10, stats.days[28].minutes)
        assertEquals(37, stats.sum30)
        assertEquals(2, stats.activeDays)
        // total: 1500 + 600 + 1200 + 90 = 3390s = 56.5 min -> rounds to 57
        assertEquals(57L, stats.totalFocusMinutes)
    }

    @Test
    fun calibrationChangesTotalButNotThirtyDayChart() {
        val sessions = listOf(session(at(today, 10), 1500), session(at(today.minusDays(2), 10), 900))
        val before = computeStats(sessions, offsetMin = 0.0, today = today, zone = zone)
        val recorded = sessions.sumOf { it.durationSec } / 60.0
        val offset = 100.0 - recorded
        val after = computeStats(sessions, offsetMin = offset, today = today, zone = zone)
        assertEquals(100L, after.totalFocusMinutes)
        assertEquals(before.days, after.days)
        assertEquals(before.sum30, after.sum30)
        assertEquals(before.activeDays, after.activeDays)
    }

    @Test
    fun negativeOffsetNeverDropsTotalBelowZero() {
        val sessions = listOf(session(at(today, 10), 600))
        val stats = computeStats(sessions, offsetMin = -1000.0, today = today, zone = zone)
        assertEquals(0L, stats.totalFocusMinutes)
        assertEquals(10, stats.sum30)
    }

    @Test
    fun formattersMatchPrototype() {
        assertEquals("00:00", formatClock(0))
        assertEquals("00:59", formatClock(59))
        assertEquals("25:00", formatClock(1500))
        assertEquals("1:00:00", formatClock(3600))
        assertEquals("25:01:01", formatClock(90061))
        assertEquals("25 分钟", formatDurationMinutes(25))
        assertEquals("1 小时 5 分", formatDurationMinutes(65))
        assertEquals("2 小时", formatDurationMinutes(120))
        assertEquals("0 分钟", formatTotalMinutes(-3.0))
        assertEquals("1 小时 1 分", formatTotalMinutes(60.6))
    }
}
