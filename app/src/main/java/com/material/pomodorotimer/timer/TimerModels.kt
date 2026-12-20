package com.material.pomodorotimer.timer

import com.material.pomodorotimer.data.AppSettings
import com.material.pomodorotimer.data.CountdownEventEntity
import com.material.pomodorotimer.data.FocusSessionEntity

enum class FocusMode(val label: String) {
    COUNTDOWN("倒计时"),
    POMODORO("番茄钟"),
    STOPWATCH("正计时")
}

enum class TimerStatus { IDLE, RUNNING, PAUSED, COMPLETED }

enum class PomodoroPhase { FOCUS, SHORT_BREAK, LONG_BREAK }

enum class CompletionType { COUNTDOWN_DONE, POMODORO_FOCUS_DONE, BREAK_DONE }

data class TimerState(
    val mode: FocusMode = FocusMode.COUNTDOWN,
    val status: TimerStatus = TimerStatus.IDLE,
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val remainingMs: Long = 25 * 60_000L,
    val elapsedMs: Long = 0L,
    val cycleDone: Int = 0,
    val endAtEpochMs: Long = 0L
) {
    val isActive: Boolean get() = status == TimerStatus.RUNNING || status == TimerStatus.PAUSED
}

data class CompletionEvent(
    val id: Long = System.currentTimeMillis(),
    val type: CompletionType,
    val title: String,
    val message: String,
    val primaryLabel: String,
    val dismissLabel: String = "好的"
)

data class AppState(
    val initialized: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val timer: TimerState = TimerState(),
    val sessions: List<FocusSessionEntity> = emptyList(),
    val events: List<CountdownEventEntity> = emptyList(),
    val completion: CompletionEvent? = null
)

fun phaseMinutes(phase: PomodoroPhase, settings: AppSettings): Int = when (phase) {
    PomodoroPhase.FOCUS -> settings.pomodoroFocus
    PomodoroPhase.SHORT_BREAK -> settings.pomodoroShort
    PomodoroPhase.LONG_BREAK -> settings.pomodoroLong
}

fun phaseLabel(phase: PomodoroPhase): String = when (phase) {
    PomodoroPhase.FOCUS -> "专注"
    PomodoroPhase.SHORT_BREAK -> "短休息"
    PomodoroPhase.LONG_BREAK -> "长休息"
}
