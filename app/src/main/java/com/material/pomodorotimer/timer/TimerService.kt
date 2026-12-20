package com.material.pomodorotimer.timer

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.material.pomodorotimer.PomodoroApp

class TimerService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as PomodoroApp
        val controller = app.controller
        val notification = controller.ongoingNotification()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, NotificationHelper.ONGOING_ID, notification, type)
        }
        if (intent?.action == ACTION_STOP) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    companion object {
        const val ACTION_START = "com.material.pomodorotimer.action.START_TIMER"
        const val ACTION_STOP = "com.material.pomodorotimer.action.STOP_TIMER"
    }
}

class TimerActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as PomodoroApp
        val controller = app.controller
        when (intent.action) {
            TimerActions.ACTION_PAUSE -> controller.pause()
            TimerActions.ACTION_RESUME -> controller.resume()
            TimerActions.ACTION_END -> controller.secondaryAction()
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as PomodoroApp
        app.controller.handleAlarm { pending.finish() }
    }
}
