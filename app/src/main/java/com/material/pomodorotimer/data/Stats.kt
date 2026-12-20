package com.material.pomodorotimer.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class DayFocus(
    val date: LocalDate,
    val minutes: Int
)

data class StatsSummary(
    val days: List<DayFocus>,
    val totalFocusMinutes: Long,
    val sum30: Int,
    val activeDays: Int,
    val avg30: Double
)

/**
 * Pure statistics calculation. All display values are derived from stored sessions:
 * - total focus = all recorded focus time + calibration offset (clamped at 0)
 * - 30-day chart = sessions grouped by local end date, summed in seconds then rounded to minutes
 */
fun computeStats(
    sessions: List<FocusSessionEntity>,
    offsetMin: Double,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault()
): StatsSummary {
    val recordedMinutes = sessions.sumOf { it.durationSec } / 60.0
    val totalFocusMinutes = max(0.0, recordedMinutes + offsetMin).roundToLong()

    val secondsByDate = HashMap<LocalDate, Long>()
    for (s in sessions) {
        val date = Instant.ofEpochMilli(s.endedAt).atZone(zone).toLocalDate()
        secondsByDate[date] = (secondsByDate[date] ?: 0L) + s.durationSec
    }

    val days = (0..29).map { index ->
        val date = today.minusDays((29 - index).toLong())
        val seconds = secondsByDate[date] ?: 0L
        DayFocus(date = date, minutes = (seconds / 60.0).roundToInt())
    }
    val sum30 = days.sumOf { it.minutes }
    val activeDays = days.count { it.minutes > 0 }
    return StatsSummary(
        days = days,
        totalFocusMinutes = totalFocusMinutes,
        sum30 = sum30,
        activeDays = activeDays,
        avg30 = sum30 / 30.0
    )
}

fun recordedMinutes(sessions: List<FocusSessionEntity>): Double =
    sessions.sumOf { it.durationSec } / 60.0
