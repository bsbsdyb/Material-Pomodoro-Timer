package com.material.pomodorotimer.timer

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.material.pomodorotimer.data.AppSettings
import com.material.pomodorotimer.data.CountdownEventDao
import com.material.pomodorotimer.data.CountdownEventEntity
import com.material.pomodorotimer.data.FocusSessionDao
import com.material.pomodorotimer.data.FocusSessionEntity
import com.material.pomodorotimer.data.SettingsStore
import com.material.pomodorotimer.data.TimerSnapshot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

class TimerController(
    private val app: Application,
    private val store: SettingsStore,
    private val sessionDao: FocusSessionDao,
    private val eventDao: CountdownEventDao,
    private val soundPlayer: SoundPlayer,
    private val notifications: NotificationHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val ready = CompletableDeferred<Unit>()
    private var tickerJob: Job? = null
    private var endAtElapsed: Long = 0L
    private var startAtElapsed: Long = 0L
    private var lastNotifiedSecond: Long = -1L

    init {
        scope.launch {
            val loaded = store.load()
            val settings = loaded.settings
            val restored = restoreTimer(loaded.snapshot, settings)
            _state.update { it.copy(initialized = true, settings = settings, timer = restored) }
            ready.complete(Unit)

            launch { sessionDao.observeAll().collect { list -> _state.update { it.copy(sessions = list) } } }
            launch { eventDao.observeAll().collect { list -> _state.update { it.copy(events = list) } } }

            if (restored.status == TimerStatus.RUNNING) {
                when (restored.mode) {
                    FocusMode.STOPWATCH -> {
                        startAtElapsed = SystemClock.elapsedRealtime() - restored.elapsedMs
                        beginRunningSideEffects()
                    }
                    else -> {
                        if (restored.remainingMs <= 0L) {
                            completeCurrentLocked()
                        } else {
                            endAtElapsed = SystemClock.elapsedRealtime() + restored.remainingMs
                            beginRunningSideEffects()
                        }
                    }
                }
            } else {
                stopTimerService()
            }
        }
    }

    private fun act(block: () -> Unit) {
        scope.launch {
            ready.await()
            block()
        }
    }

    private fun restoreTimer(snap: TimerSnapshot?, s: AppSettings): TimerState {
        if (snap == null) {
            return TimerState(
                mode = FocusMode.COUNTDOWN,
                status = TimerStatus.IDLE,
                remainingMs = s.countdownMin * 60_000L
            )
        }
        val mode = runCatching { FocusMode.valueOf(snap.mode) }.getOrDefault(FocusMode.COUNTDOWN)
        val status = runCatching { TimerStatus.valueOf(snap.status) }.getOrDefault(TimerStatus.IDLE)
        val phase = runCatching { PomodoroPhase.valueOf(snap.phase) }.getOrDefault(PomodoroPhase.FOCUS)
        val cycle = snap.cycleDone.coerceIn(0, s.pomodoroInterval)

        return when (mode) {
            FocusMode.COUNTDOWN -> {
                val total = s.countdownMin * 60_000L
                when (status) {
                    TimerStatus.RUNNING -> {
                        val rem = max(0L, snap.endAtEpochMs - System.currentTimeMillis())
                        TimerState(mode = mode, status = TimerStatus.RUNNING, remainingMs = rem, endAtEpochMs = snap.endAtEpochMs)
                    }
                    TimerStatus.PAUSED -> TimerState(mode = mode, status = TimerStatus.PAUSED, remainingMs = snap.remainingMs.coerceIn(0L, total))
                    TimerStatus.COMPLETED -> TimerState(mode = mode, status = TimerStatus.COMPLETED, remainingMs = 0L)
                    TimerStatus.IDLE -> TimerState(mode = mode, status = TimerStatus.IDLE, remainingMs = total)
                }
            }
            FocusMode.POMODORO -> {
                val total = phaseMinutes(phase, s) * 60_000L
                when (status) {
                    TimerStatus.RUNNING -> {
                        val rem = max(0L, snap.endAtEpochMs - System.currentTimeMillis())
                        TimerState(
                            mode = mode, status = TimerStatus.RUNNING, phase = phase,
                            remainingMs = rem, cycleDone = cycle, endAtEpochMs = snap.endAtEpochMs
                        )
                    }
                    TimerStatus.PAUSED -> TimerState(
                        mode = mode, status = TimerStatus.PAUSED, phase = phase,
                        remainingMs = snap.remainingMs.coerceIn(0L, total), cycleDone = cycle
                    )
                    else -> TimerState(
                        mode = mode, status = TimerStatus.IDLE, phase = phase,
                        remainingMs = total, cycleDone = cycle
                    )
                }
            }
            FocusMode.STOPWATCH -> {
                if (status == TimerStatus.RUNNING || status == TimerStatus.PAUSED) {
                    TimerState(mode = mode, status = status, elapsedMs = max(0L, snap.elapsedMs), remainingMs = 0L)
                } else {
                    TimerState(mode = mode, status = TimerStatus.IDLE, elapsedMs = 0L, remainingMs = 0L)
                }
            }
        }
    }

    /* ---------------- Focus timer actions ---------------- */

    fun selectMode(mode: FocusMode) = act {
        val current = _state.value.timer
        if (current.isActive) return@act
        if (current.mode == mode && current.status != TimerStatus.COMPLETED) return@act
        val s = _state.value.settings
        val next = when (mode) {
            FocusMode.COUNTDOWN -> TimerState(mode = mode, status = TimerStatus.IDLE, remainingMs = s.countdownMin * 60_000L)
            FocusMode.POMODORO -> TimerState(mode = mode, status = TimerStatus.IDLE, phase = PomodoroPhase.FOCUS, remainingMs = s.pomodoroFocus * 60_000L, cycleDone = 0)
            FocusMode.STOPWATCH -> TimerState(mode = mode, status = TimerStatus.IDLE, remainingMs = 0L, elapsedMs = 0L)
        }
        _state.update { it.copy(timer = next, completion = null) }
        notifications.cancelCompletion()
        persistSnapshot()
    }

    fun togglePrimary() = act {
        val t = _state.value.timer
        when (t.status) {
            TimerStatus.RUNNING -> pauseLocked()
            TimerStatus.PAUSED -> resumeLocked()
            else -> startCurrentLocked()
        }
    }

    fun pause() = act { pauseLocked() }

    fun resume() = act { resumeLocked() }

    fun dismissCompletion() = act {
        _state.update { it.copy(completion = null) }
        notifications.cancelCompletion()
    }

    fun startFromCompletion() = act {
        val t = _state.value.timer
        _state.update { it.copy(completion = null) }
        notifications.cancelCompletion()
        if (t.status == TimerStatus.COMPLETED) {
            val s = _state.value.settings
            _state.update { it.copy(timer = it.timer.copy(status = TimerStatus.IDLE, remainingMs = s.countdownMin * 60_000L, endAtEpochMs = 0L)) }
        }
        if (!_state.value.timer.isActive) startCurrentLocked()
    }

    private fun startCurrentLocked() {
        val snapshot = _state.value
        val s = snapshot.settings
        var t = snapshot.timer
        if (t.status == TimerStatus.COMPLETED) {
            t = t.copy(status = TimerStatus.IDLE, remainingMs = s.countdownMin * 60_000L)
        }
        if (t.status == TimerStatus.IDLE) {
            t = when (t.mode) {
                FocusMode.COUNTDOWN -> t.copy(remainingMs = s.countdownMin * 60_000L)
                FocusMode.POMODORO -> t.copy(remainingMs = phaseMinutes(t.phase, s) * 60_000L)
                FocusMode.STOPWATCH -> t.copy(elapsedMs = 0L)
            }
        }
        val nowMono = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        t = if (t.mode == FocusMode.STOPWATCH) {
            startAtElapsed = nowMono - t.elapsedMs
            t.copy(status = TimerStatus.RUNNING)
        } else {
            endAtElapsed = nowMono + t.remainingMs
            t.copy(status = TimerStatus.RUNNING, endAtEpochMs = nowWall + t.remainingMs)
        }
        _state.update { it.copy(timer = t, completion = null) }
        notifications.cancelCompletion()
        if (t.mode != FocusMode.STOPWATCH) scheduleAlarm(t.endAtEpochMs)
        lastNotifiedSecond = -1L
        startTicker()
        startTimerService()
        notifications.notifyOngoing(t, s)
        persistSnapshot()
    }

    private fun pauseLocked() {
        val t = _state.value.timer
        if (t.status != TimerStatus.RUNNING) return
        val nowMono = SystemClock.elapsedRealtime()
        val next = if (t.mode == FocusMode.STOPWATCH) {
            t.copy(status = TimerStatus.PAUSED, elapsedMs = max(0L, nowMono - startAtElapsed))
        } else {
            t.copy(status = TimerStatus.PAUSED, remainingMs = max(0L, endAtElapsed - nowMono), endAtEpochMs = 0L)
        }
        _state.update { it.copy(timer = next) }
        stopTicker()
        cancelAlarm()
        stopTimerService()
        persistSnapshot()
    }

    private fun resumeLocked() {
        val t = _state.value.timer
        if (t.status != TimerStatus.PAUSED) return
        val nowMono = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val next = if (t.mode == FocusMode.STOPWATCH) {
            startAtElapsed = nowMono - t.elapsedMs
            t.copy(status = TimerStatus.RUNNING)
        } else {
            val end = nowWall + t.remainingMs
            endAtElapsed = nowMono + t.remainingMs
            scheduleAlarm(end)
            t.copy(status = TimerStatus.RUNNING, endAtEpochMs = end)
        }
        _state.update { it.copy(timer = next) }
        lastNotifiedSecond = -1L
        startTicker()
        startTimerService()
        notifications.notifyOngoing(next, _state.value.settings)
        persistSnapshot()
    }

    fun secondaryAction() = act { secondaryActionLocked() }

    private fun secondaryActionLocked() {
        val snapshot = _state.value
        val s = snapshot.settings
        val t = snapshot.timer
        val nowMono = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()

        when (t.mode) {
            FocusMode.COUNTDOWN -> {
                if (t.status != TimerStatus.RUNNING && t.status != TimerStatus.PAUSED) return
                val remaining = if (t.status == TimerStatus.RUNNING) max(0L, endAtElapsed - nowMono) else t.remainingMs
                val elapsedMs = max(0L, s.countdownMin * 60_000L - remaining)
                val next = t.copy(status = TimerStatus.IDLE, remainingMs = s.countdownMin * 60_000L, endAtEpochMs = 0L)
                _state.update { it.copy(timer = next) }
                stopTicker(); cancelAlarm(); stopTimerService()
                if (elapsedMs >= 60_000L) {
                    recordSessionLocked("COUNTDOWN", elapsedMs / 1000L, nowWall - elapsedMs, nowWall, false)
                    _messages.tryEmit("已结束并记录 ${(elapsedMs / 60_000.0).roundToInt().coerceAtLeast(1)} 分钟")
                } else {
                    _messages.tryEmit("不足 1 分钟，本次不计入统计")
                }
                persistSnapshot()
            }
            FocusMode.POMODORO -> {
                if (t.phase == PomodoroPhase.FOCUS) {
                    if (t.status != TimerStatus.RUNNING && t.status != TimerStatus.PAUSED) return
                    val remaining = if (t.status == TimerStatus.RUNNING) max(0L, endAtElapsed - nowMono) else t.remainingMs
                    val elapsedMs = max(0L, s.pomodoroFocus * 60_000L - remaining)
                    val next = t.copy(status = TimerStatus.IDLE, phase = PomodoroPhase.FOCUS, remainingMs = s.pomodoroFocus * 60_000L, endAtEpochMs = 0L)
                    _state.update { it.copy(timer = next) }
                    stopTicker(); cancelAlarm(); stopTimerService()
                    if (elapsedMs >= 60_000L) {
                        recordSessionLocked("POMODORO", elapsedMs / 1000L, nowWall - elapsedMs, nowWall, false)
                        _messages.tryEmit("已结束并记录 ${(elapsedMs / 60_000.0).roundToInt().coerceAtLeast(1)} 分钟")
                    } else {
                        _messages.tryEmit("不足 1 分钟，本次不计入统计")
                    }
                    persistSnapshot()
                } else {
                    val cycle = if (t.phase == PomodoroPhase.LONG_BREAK) 0 else t.cycleDone
                    val next = t.copy(
                        status = TimerStatus.IDLE, phase = PomodoroPhase.FOCUS,
                        remainingMs = s.pomodoroFocus * 60_000L, cycleDone = cycle, endAtEpochMs = 0L
                    )
                    _state.update { it.copy(timer = next) }
                    stopTicker(); cancelAlarm(); stopTimerService()
                    persistSnapshot()
                    _messages.tryEmit("已跳过休息")
                }
            }
            FocusMode.STOPWATCH -> {
                if (t.status != TimerStatus.RUNNING && t.status != TimerStatus.PAUSED) return
                val elapsedMs = if (t.status == TimerStatus.RUNNING) max(0L, nowMono - startAtElapsed) else t.elapsedMs
                val next = t.copy(status = TimerStatus.IDLE, elapsedMs = 0L)
                _state.update { it.copy(timer = next) }
                stopTicker(); stopTimerService()
                if (elapsedMs >= 60_000L) {
                    recordSessionLocked("STOPWATCH", elapsedMs / 1000L, nowWall - elapsedMs, nowWall, false)
                    _messages.tryEmit("已结束并记录 ${(elapsedMs / 60_000.0).roundToInt().coerceAtLeast(1)} 分钟")
                } else {
                    _messages.tryEmit("不足 1 分钟，本次不计入统计")
                }
                persistSnapshot()
            }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                delay(100L)
                val t = _state.value.timer
                if (t.status != TimerStatus.RUNNING) break
                when (t.mode) {
                    FocusMode.STOPWATCH -> {
                        val elapsed = max(0L, SystemClock.elapsedRealtime() - startAtElapsed)
                        _state.update { it.copy(timer = it.timer.copy(elapsedMs = elapsed)) }
                        maybeUpdateNotification()
                    }
                    else -> {
                        val rem = max(0L, endAtElapsed - SystemClock.elapsedRealtime())
                        if (rem <= 0L) {
                            completeCurrentLocked()
                            break
                        }
                        _state.update { it.copy(timer = it.timer.copy(remainingMs = rem)) }
                        maybeUpdateNotification()
                    }
                }
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun maybeUpdateNotification() {
        val snapshot = _state.value
        val t = snapshot.timer
        if (t.status != TimerStatus.RUNNING && t.status != TimerStatus.PAUSED) return
        val second = if (t.mode == FocusMode.STOPWATCH) t.elapsedMs / 1000L else ceil(t.remainingMs / 1000.0).toLong()
        if (second != lastNotifiedSecond) {
            lastNotifiedSecond = second
            notifications.notifyOngoing(t, snapshot.settings)
        }
    }

    private fun beginRunningSideEffects() {
        val snapshot = _state.value
        val t = snapshot.timer
        if (t.mode != FocusMode.STOPWATCH) scheduleAlarm(t.endAtEpochMs)
        lastNotifiedSecond = -1L
        startTicker()
        startTimerService()
        notifications.notifyOngoing(t, snapshot.settings)
    }

    private fun completeCurrentLocked() {
        val snapshot = _state.value
        val s = snapshot.settings
        val t = snapshot.timer
        if (t.status != TimerStatus.RUNNING) return

        stopTicker()
        cancelAlarm()
        stopTimerService()
        val now = System.currentTimeMillis()

        when (t.mode) {
            FocusMode.COUNTDOWN -> {
                val durationMs = s.countdownMin * 60_000L
                val next = t.copy(status = TimerStatus.COMPLETED, remainingMs = 0L, endAtEpochMs = 0L)
                _state.update { it.copy(timer = next) }
                recordSessionLocked("COUNTDOWN", durationMs / 1000L, now - durationMs, now, true)
                if (s.soundCountdown) playReminderLocked()
                val message = "你已完成 ${s.countdownMin} 分钟专注，本次时长已计入统计。"
                val event = CompletionEvent(
                    type = CompletionType.COUNTDOWN_DONE,
                    title = "倒计时结束",
                    message = message,
                    primaryLabel = "再来一次",
                    dismissLabel = "好的"
                )
                _state.update { it.copy(completion = event) }
                notifications.notifyCompletion(event.title, message)
                persistSnapshot()
            }
            FocusMode.POMODORO -> {
                if (t.phase == PomodoroPhase.FOCUS) {
                    val done = t.cycleDone + 1
                    val isLong = done >= s.pomodoroInterval
                    val nextPhase = if (isLong) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
                    val nextMin = phaseMinutes(nextPhase, s)
                    val next = t.copy(
                        status = TimerStatus.IDLE, phase = nextPhase,
                        remainingMs = nextMin * 60_000L, cycleDone = done, endAtEpochMs = 0L
                    )
                    _state.update { it.copy(timer = next) }
                    val durationMs = s.pomodoroFocus * 60_000L
                    recordSessionLocked("POMODORO", durationMs / 1000L, now - durationMs, now, true)
                    if (s.soundPomodoro) playReminderLocked()
                    val message = "已完成第 $done 个番茄。接下来是${if (isLong) "长休息" else "短休息"} $nextMin 分钟。"
                    val event = CompletionEvent(
                        type = CompletionType.POMODORO_FOCUS_DONE,
                        title = "专注完成",
                        message = message,
                        primaryLabel = "开始休息",
                        dismissLabel = "稍后"
                    )
                    _state.update { it.copy(completion = event) }
                    notifications.notifyCompletion(event.title, message)
                    persistSnapshot()
                } else {
                    val wasLong = t.phase == PomodoroPhase.LONG_BREAK
                    val cycle = if (wasLong) 0 else t.cycleDone
                    val next = t.copy(
                        status = TimerStatus.IDLE, phase = PomodoroPhase.FOCUS,
                        remainingMs = s.pomodoroFocus * 60_000L, cycleDone = cycle, endAtEpochMs = 0L
                    )
                    _state.update { it.copy(timer = next) }
                    if (s.soundPomodoro) playReminderLocked()
                    val message = "准备好开始下一个番茄了吗？"
                    val event = CompletionEvent(
                        type = CompletionType.BREAK_DONE,
                        title = "休息结束",
                        message = message,
                        primaryLabel = "开始专注",
                        dismissLabel = "稍后"
                    )
                    _state.update { it.copy(completion = event) }
                    notifications.notifyCompletion(event.title, message)
                    persistSnapshot()
                }
            }
            FocusMode.STOPWATCH -> Unit
        }
    }

    fun handleAlarm(onDone: () -> Unit) {
        scope.launch {
            try {
                ready.await()
                val t = _state.value.timer
                if (t.status == TimerStatus.RUNNING && t.mode != FocusMode.STOPWATCH) {
                    val rem = max(0L, endAtElapsed - SystemClock.elapsedRealtime())
                    if (rem <= 0L) {
                        completeCurrentLocked()
                    } else {
                        endAtElapsed = SystemClock.elapsedRealtime() + rem
                        scheduleAlarm(System.currentTimeMillis() + rem)
                        startTicker()
                    }
                }
            } finally {
                onDone()
            }
        }
    }

    private fun recordSessionLocked(mode: String, durationSec: Long, startedAt: Long, endedAt: Long, completed: Boolean) {
        if (durationSec < 60L) return
        scope.launch {
            sessionDao.insert(
                FocusSessionEntity(
                    mode = mode, startedAt = startedAt, endedAt = endedAt,
                    durationSec = durationSec, completed = completed
                )
            )
        }
    }

    private fun playReminderLocked() {
        val s = _state.value.settings
        val ok = soundPlayer.play(s.soundKind, s.soundUri)
        if (!ok && s.soundKind == "custom") {
            soundPlayer.play("crisp", null)
            _messages.tryEmit("自定义音频不可用，已使用清脆铃")
        }
    }

    /* ---------------- Foreground service & alarms ---------------- */

    fun ongoingNotification(): android.app.Notification {
        val snapshot = _state.value
        return if (snapshot.initialized && snapshot.timer.isActive) {
            notifications.buildOngoingNotification(snapshot.timer, snapshot.settings)
        } else {
            notifications.buildRestoringNotification()
        }
    }

    private fun startTimerService() {
        runCatching {
            val intent = Intent(app, TimerService::class.java).setAction(TimerService.ACTION_START)
            ContextCompat.startForegroundService(app, intent)
        }
    }

    private fun stopTimerService() {
        runCatching { app.stopService(Intent(app, TimerService::class.java)) }
    }

    private fun scheduleAlarm(triggerAtWallMs: Long) {
        if (triggerAtWallMs <= 0L) return
        val am = app.getSystemService(AlarmManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) return
        val pi = PendingIntent.getBroadcast(
            app,
            3001,
            Intent(app, AlarmReceiver::class.java).setAction("com.material.pomodorotimer.action.ALARM"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtWallMs, pi) }
    }

    private fun cancelAlarm() {
        val am = app.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            app,
            3001,
            Intent(app, AlarmReceiver::class.java).setAction("com.material.pomodorotimer.action.ALARM"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { am.cancel(pi) }
    }

    private fun persistSnapshot() {
        val t = _state.value.timer
        val snap = TimerSnapshot(
            mode = t.mode.name,
            status = t.status.name,
            phase = t.phase.name,
            remainingMs = t.remainingMs,
            elapsedMs = t.elapsedMs,
            endAtEpochMs = t.endAtEpochMs,
            cycleDone = t.cycleDone
        )
        scope.launch { store.saveSnapshot(snap) }
    }

    /* ---------------- Settings ---------------- */

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value.settings)
        _state.update { it.copy(settings = next) }
        scope.launch { store.saveSettings(next) }
    }

    fun setSoundCountdown(enabled: Boolean) = act { updateSettings { it.copy(soundCountdown = enabled) } }

    fun setSoundPomodoro(enabled: Boolean) = act { updateSettings { it.copy(soundPomodoro = enabled) } }

    fun setSound(kind: String, uri: String?, name: String) = act {
        updateSettings { it.copy(soundKind = kind, soundUri = uri, soundName = name) }
    }

    fun setThemeSeed(seed: Long) = act { updateSettings { it.copy(themeSeed = seed and 0xFFFFFFFFL) } }

    fun updateCountdownMinutes(minutes: Int) = act {
        val m = minutes.coerceIn(1, 23 * 60 + 59)
        updateSettings { it.copy(countdownMin = m) }
        val t = _state.value.timer
        if (t.mode == FocusMode.COUNTDOWN && !t.isActive) {
            _state.update { it.copy(timer = it.timer.copy(status = TimerStatus.IDLE, remainingMs = m * 60_000L, endAtEpochMs = 0L)) }
            persistSnapshot()
        }
    }

    fun updatePomodoroConfig(focus: Int, short: Int, long: Int, interval: Int) = act {
        val f = focus.coerceIn(1, 120)
        val sh = short.coerceIn(1, 60)
        val lo = long.coerceIn(1, 120)
        val itv = interval.coerceIn(2, 8)
        updateSettings { it.copy(pomodoroFocus = f, pomodoroShort = sh, pomodoroLong = lo, pomodoroInterval = itv) }
        val t = _state.value.timer
        if (t.mode == FocusMode.POMODORO && !t.isActive) {
            val next = if (t.phase == PomodoroPhase.FOCUS) {
                t.copy(
                    status = TimerStatus.IDLE, remainingMs = f * 60_000L,
                    cycleDone = if (t.cycleDone >= itv) 0 else t.cycleDone, endAtEpochMs = 0L
                )
            } else {
                t.copy(remainingMs = phaseMinutes(t.phase, _state.value.settings) * 60_000L, cycleDone = t.cycleDone.coerceAtMost(itv), endAtEpochMs = 0L)
            }
            _state.update { it.copy(timer = next) }
            persistSnapshot()
        }
    }

    fun calibrateTotalMinutes(newTotal: Long) {
        scope.launch {
            ready.await()
            val recorded = sessionDao.getAll().sumOf { it.durationSec } / 60.0
            updateSettings { it.copy(totalOffsetMin = newTotal.toDouble() - recorded) }
        }
    }

    fun previewSound(kind: String, uri: String?): Boolean = soundPlayer.play(kind, uri)

    /* ---------------- Countdown days ---------------- */

    fun addEvent(title: String, note: String, epochDay: Long) {
        scope.launch {
            ready.await()
            val now = System.currentTimeMillis()
            eventDao.insert(
                CountdownEventEntity(
                    title = title, targetEpochDay = epochDay, note = note,
                    createdAt = now, updatedAt = now
                )
            )
        }
    }

    fun updateEvent(event: CountdownEventEntity, title: String, note: String, epochDay: Long) {
        scope.launch {
            ready.await()
            eventDao.update(
                event.copy(
                    title = title, targetEpochDay = epochDay, note = note,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteEvent(event: CountdownEventEntity) {
        scope.launch {
            ready.await()
            eventDao.delete(event)
        }
    }
}
