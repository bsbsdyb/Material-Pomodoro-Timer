package com.material.pomodorotimer

import android.app.Application
import com.material.pomodorotimer.data.AppDatabase
import com.material.pomodorotimer.data.SettingsStore
import com.material.pomodorotimer.timer.NotificationHelper
import com.material.pomodorotimer.timer.SoundPlayer
import com.material.pomodorotimer.timer.TimerController

class PomodoroApp : Application() {

    lateinit var controller: TimerController
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.create(this)
        val store = SettingsStore(this)
        val notifications = NotificationHelper(this)
        val soundPlayer = SoundPlayer(this)
        controller = TimerController(
            app = this,
            store = store,
            sessionDao = db.focusSessionDao(),
            eventDao = db.countdownEventDao(),
            soundPlayer = soundPlayer,
            notifications = notifications
        )
    }
}
