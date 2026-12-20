package com.material.pomodorotimer.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "pomodoro_prefs")

data class AppSettings(
    val soundCountdown: Boolean = true,
    val soundPomodoro: Boolean = true,
    val soundKind: String = "crisp",
    val soundUri: String? = null,
    val soundName: String = "",
    val themeSeed: Long = 0xFFB5472E,
    val countdownMin: Int = 25,
    val pomodoroFocus: Int = 25,
    val pomodoroShort: Int = 5,
    val pomodoroLong: Int = 15,
    val pomodoroInterval: Int = 4,
    val totalOffsetMin: Double = 0.0
)

data class TimerSnapshot(
    val mode: String = "COUNTDOWN",
    val status: String = "IDLE",
    val phase: String = "FOCUS",
    val remainingMs: Long = 25 * 60_000L,
    val elapsedMs: Long = 0L,
    val endAtEpochMs: Long = 0L,
    val cycleDone: Int = 0
)

data class LoadedPrefs(
    val settings: AppSettings,
    val snapshot: TimerSnapshot?
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val SOUND_COUNTDOWN = booleanPreferencesKey("sound_countdown")
        val SOUND_POMODORO = booleanPreferencesKey("sound_pomodoro")
        val SOUND_KIND = stringPreferencesKey("sound_kind")
        val SOUND_URI = stringPreferencesKey("sound_uri")
        val SOUND_NAME = stringPreferencesKey("sound_name")
        val THEME_SEED = longPreferencesKey("theme_seed")
        val COUNTDOWN_MIN = intPreferencesKey("countdown_min")
        val POMODORO_FOCUS = intPreferencesKey("pomodoro_focus")
        val POMODORO_SHORT = intPreferencesKey("pomodoro_short")
        val POMODORO_LONG = intPreferencesKey("pomodoro_long")
        val POMODORO_INTERVAL = intPreferencesKey("pomodoro_interval")
        val TOTAL_OFFSET = doublePreferencesKey("total_offset_min")
        val SNAPSHOT = stringPreferencesKey("timer_snapshot")
    }

    suspend fun load(): LoadedPrefs {
        val p = context.dataStore.data.first()
        val settings = AppSettings(
            soundCountdown = p[Keys.SOUND_COUNTDOWN] ?: true,
            soundPomodoro = p[Keys.SOUND_POMODORO] ?: true,
            soundKind = p[Keys.SOUND_KIND] ?: "crisp",
            soundUri = p[Keys.SOUND_URI],
            soundName = p[Keys.SOUND_NAME] ?: "",
            themeSeed = p[Keys.THEME_SEED] ?: 0xFFB5472E,
            countdownMin = (p[Keys.COUNTDOWN_MIN] ?: 25).coerceIn(1, 23 * 60 + 59),
            pomodoroFocus = (p[Keys.POMODORO_FOCUS] ?: 25).coerceIn(1, 120),
            pomodoroShort = (p[Keys.POMODORO_SHORT] ?: 5).coerceIn(1, 60),
            pomodoroLong = (p[Keys.POMODORO_LONG] ?: 15).coerceIn(1, 120),
            pomodoroInterval = (p[Keys.POMODORO_INTERVAL] ?: 4).coerceIn(2, 8),
            totalOffsetMin = p[Keys.TOTAL_OFFSET] ?: 0.0
        )
        val snapshot = p[Keys.SNAPSHOT]?.let { runCatching { parseSnapshot(it) }.getOrNull() }
        return LoadedPrefs(settings, snapshot)
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.dataStore.edit { p ->
            p[Keys.SOUND_COUNTDOWN] = settings.soundCountdown
            p[Keys.SOUND_POMODORO] = settings.soundPomodoro
            p[Keys.SOUND_KIND] = settings.soundKind
            if (settings.soundUri == null) p.remove(Keys.SOUND_URI) else p[Keys.SOUND_URI] = settings.soundUri
            p[Keys.SOUND_NAME] = settings.soundName
            p[Keys.THEME_SEED] = settings.themeSeed
            p[Keys.COUNTDOWN_MIN] = settings.countdownMin
            p[Keys.POMODORO_FOCUS] = settings.pomodoroFocus
            p[Keys.POMODORO_SHORT] = settings.pomodoroShort
            p[Keys.POMODORO_LONG] = settings.pomodoroLong
            p[Keys.POMODORO_INTERVAL] = settings.pomodoroInterval
            p[Keys.TOTAL_OFFSET] = settings.totalOffsetMin
        }
    }

    suspend fun saveSnapshot(snapshot: TimerSnapshot?) {
        context.dataStore.edit { p ->
            if (snapshot == null) p.remove(Keys.SNAPSHOT) else p[Keys.SNAPSHOT] = snapshotToJson(snapshot).toString()
        }
    }

    private fun snapshotToJson(s: TimerSnapshot): JSONObject = JSONObject().apply {
        put("mode", s.mode)
        put("status", s.status)
        put("phase", s.phase)
        put("remainingMs", s.remainingMs)
        put("elapsedMs", s.elapsedMs)
        put("endAtEpochMs", s.endAtEpochMs)
        put("cycleDone", s.cycleDone)
    }

    private fun parseSnapshot(raw: String): TimerSnapshot {
        val o = JSONObject(raw)
        return TimerSnapshot(
            mode = o.optString("mode", "COUNTDOWN"),
            status = o.optString("status", "IDLE"),
            phase = o.optString("phase", "FOCUS"),
            remainingMs = o.optLong("remainingMs", 25 * 60_000L),
            elapsedMs = o.optLong("elapsedMs", 0L),
            endAtEpochMs = o.optLong("endAtEpochMs", 0L),
            cycleDone = o.optInt("cycleDone", 0)
        )
    }
}
