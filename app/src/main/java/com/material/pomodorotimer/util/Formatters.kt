package com.material.pomodorotimer.util

import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToLong

fun formatClock(totalSeconds: Long): String {
    val sec = totalSeconds.coerceAtLeast(0)
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

fun formatDurationMinutes(totalMin: Long): String {
    val m = totalMin.coerceAtLeast(0)
    val h = m / 60
    val r = m % 60
    return when {
        h <= 0 -> "$r 分钟"
        r > 0 -> "$h 小时 $r 分"
        else -> "$h 小时"
    }
}

fun formatTotalMinutes(totalMin: Double): String =
    formatDurationMinutes(totalMin.coerceAtLeast(0.0).roundToLong())

fun formatDateCN(date: LocalDate): String =
    "${date.year}年${date.monthValue}月${date.dayOfMonth}日"

fun formatDateDot(date: LocalDate): String =
    String.format(Locale.US, "%04d.%02d.%02d", date.year, date.monthValue, date.dayOfMonth)

fun formatMD(date: LocalDate): String = "${date.monthValue}/${date.dayOfMonth}"

fun weekdayCN(date: LocalDate): String = when (date.dayOfWeek.value) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    else -> "周日"
}

fun hexColor(argb: Int): String = String.format(Locale.US, "#%06X", 0xFFFFFF and argb)

fun formatDayDelta(diff: Long): String = when {
    diff > 0 -> "$diff 天后"
    diff < 0 -> "${-diff} 天前"
    else -> "今天"
}
