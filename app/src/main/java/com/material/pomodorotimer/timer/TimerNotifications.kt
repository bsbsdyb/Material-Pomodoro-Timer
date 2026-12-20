package com.material.pomodorotimer.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.material.pomodorotimer.MainActivity
import com.material.pomodorotimer.R
import com.material.pomodorotimer.data.AppSettings
import com.material.pomodorotimer.util.formatClock
import kotlin.math.ceil

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ONGOING = "timer_ongoing"
        const val CHANNEL_DONE = "timer_done"
        const val ONGOING_ID = 2001
        const val COMPLETION_ID = 2002
    }

    init {
        createChannels()
    }

    fun createChannels() {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val ongoing = NotificationChannel(
            CHANNEL_ONGOING,
            "计时进行中",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "显示正在运行的倒计时、番茄钟或正计时"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val done = NotificationChannel(
            CHANNEL_DONE,
            "计时完成提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "倒计时结束、番茄钟专注完成或休息结束"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(ongoing)
        nm.createNotificationChannel(done)
    }

    private fun contentIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, TimerActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildRestoringNotification(): Notification =
        NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_focus)
            .setContentTitle("计时进行中")
            .setContentText("正在恢复计时状态…")
            .setContentIntent(contentIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()

    fun buildOngoingNotification(timer: TimerState, settings: AppSettings): Notification {
        val paused = timer.status == TimerStatus.PAUSED
        val title: String
        val text: String
        when (timer.mode) {
            FocusMode.COUNTDOWN -> {
                title = if (paused) "倒计时 · 已暂停" else "倒计时"
                val sec = ceil(timer.remainingMs / 1000.0).toLong().coerceAtLeast(0)
                text = "剩余 ${formatClock(sec)}"
            }
            FocusMode.POMODORO -> {
                val name = phaseLabel(timer.phase)
                title = if (paused) "$name · 已暂停" else name
                val sec = ceil(timer.remainingMs / 1000.0).toLong().coerceAtLeast(0)
                text = if (timer.phase == PomodoroPhase.FOCUS) {
                    val idx = (timer.cycleDone + 1).coerceAtMost(settings.pomodoroInterval)
                    "第 $idx / ${settings.pomodoroInterval} 个番茄 · 剩余 ${formatClock(sec)}"
                } else {
                    "剩余 ${formatClock(sec)}"
                }
            }
            FocusMode.STOPWATCH -> {
                title = if (paused) "正计时 · 已暂停" else "正计时"
                text = "已计时 ${formatClock(timer.elapsedMs / 1000)}"
            }
        }
        val endLabel = if (timer.mode == FocusMode.POMODORO && timer.phase != PomodoroPhase.FOCUS) "跳过" else "结束"
        val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_focus)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (timer.status == TimerStatus.RUNNING) {
            builder.addAction(R.drawable.ic_pause, "暂停", actionIntent(TimerActions.ACTION_PAUSE, 11))
        } else if (timer.status == TimerStatus.PAUSED) {
            builder.addAction(R.drawable.ic_play, "继续", actionIntent(TimerActions.ACTION_RESUME, 12))
        }
        builder.addAction(R.drawable.ic_stop, endLabel, actionIntent(TimerActions.ACTION_END, 13))
        return builder.build()
    }

    fun notifyOngoing(timer: TimerState, settings: AppSettings) {
        if (timer.status != TimerStatus.RUNNING && timer.status != TimerStatus.PAUSED) return
        runCatching {
            NotificationManagerCompat.from(context).notify(ONGOING_ID, buildOngoingNotification(timer, settings))
        }
    }

    fun notifyCompletion(title: String, message: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_check)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(contentIntent())
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(COMPLETION_ID, notification)
        }
    }

    fun cancelCompletion() {
        runCatching { NotificationManagerCompat.from(context).cancel(COMPLETION_ID) }
    }
}

object TimerActions {
    const val ACTION_PAUSE = "com.material.pomodorotimer.action.PAUSE"
    const val ACTION_RESUME = "com.material.pomodorotimer.action.RESUME"
    const val ACTION_END = "com.material.pomodorotimer.action.END"
}
