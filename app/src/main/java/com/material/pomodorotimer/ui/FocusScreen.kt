package com.material.pomodorotimer.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material.pomodorotimer.R
import com.material.pomodorotimer.data.AppSettings
import com.material.pomodorotimer.theme.M3Motion
import com.material.pomodorotimer.timer.AppState
import com.material.pomodorotimer.timer.FocusMode
import com.material.pomodorotimer.timer.PomodoroPhase
import com.material.pomodorotimer.timer.TimerController
import com.material.pomodorotimer.timer.TimerStatus
import com.material.pomodorotimer.timer.phaseLabel
import com.material.pomodorotimer.timer.phaseMinutes
import com.material.pomodorotimer.util.formatClock
import kotlin.math.ceil
import kotlin.math.min

private fun soundDisplayName(s: AppSettings): String {
    if (s.soundKind == "custom") {
        return if (s.soundName.isNotBlank()) "本机音频 · ${s.soundName}" else "本机音频（未选择）"
    }
    return when (s.soundKind) {
        "wood" -> "木质敲击"
        "chime" -> "柔和钟声"
        else -> "清脆铃"
    }
}

@Composable
fun FocusScreen(
    state: AppState,
    controller: TimerController,
    onOpenCountdownSheet: () -> Unit,
    onOpenPomodoroSheet: () -> Unit,
    onRequestNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timer = state.timer
    val s = state.settings
    val colors = MaterialTheme.colorScheme
    val mode = timer.mode

    val totalMs = when (mode) {
        FocusMode.COUNTDOWN -> s.countdownMin * 60_000L
        FocusMode.POMODORO -> phaseMinutes(timer.phase, s) * 60_000L
        FocusMode.STOPWATCH -> 0L
    }
    val displaySec: Long = when (mode) {
        FocusMode.COUNTDOWN -> when (timer.status) {
            TimerStatus.IDLE -> s.countdownMin * 60L
            TimerStatus.COMPLETED -> 0L
            else -> ceil(timer.remainingMs / 1000.0).toLong()
        }
        FocusMode.POMODORO -> if (timer.status == TimerStatus.IDLE) {
            phaseMinutes(timer.phase, s) * 60L
        } else {
            ceil(timer.remainingMs / 1000.0).toLong()
        }
        FocusMode.STOPWATCH -> timer.elapsedMs / 1000L
    }
    val progress: Float = when (mode) {
        FocusMode.COUNTDOWN -> when (timer.status) {
            TimerStatus.IDLE -> 1f
            TimerStatus.COMPLETED -> 0f
            else -> if (totalMs > 0L) (timer.remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
        }
        FocusMode.POMODORO -> if (timer.status == TimerStatus.IDLE) {
            1f
        } else {
            if (totalMs > 0L) (timer.remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
        }
        FocusMode.STOPWATCH -> if (timer.status == TimerStatus.IDLE) 0f else ((timer.elapsedMs % 60_000L).toFloat() / 60_000f)
    }
    val timeText = formatClock(displaySec.coerceAtLeast(0L))
    val soundName = soundDisplayName(s)

    val statusText: String
    val helperText: String
    val primaryLabel: String
    var secondaryLabel: String? = null
    var secondaryAction: (() -> Unit)? = null

    when (mode) {
        FocusMode.COUNTDOWN -> {
            statusText = when (timer.status) {
                TimerStatus.IDLE -> "准备开始"
                TimerStatus.RUNNING -> "专注中"
                TimerStatus.PAUSED -> "已暂停"
                TimerStatus.COMPLETED -> "已完成"
            }
            helperText = when {
                timer.status == TimerStatus.COMPLETED -> "本次专注已计入统计"
                s.soundCountdown -> "结束后播放：$soundName"
                else -> "提醒音已关闭"
            }
            primaryLabel = when (timer.status) {
                TimerStatus.IDLE -> "开始"
                TimerStatus.RUNNING -> "暂停"
                TimerStatus.PAUSED -> "继续"
                TimerStatus.COMPLETED -> "再来一次"
            }
            if (timer.status == TimerStatus.IDLE || timer.status == TimerStatus.COMPLETED) {
                secondaryLabel = "调整时长"
                secondaryAction = onOpenCountdownSheet
            } else {
                secondaryLabel = "结束"
                secondaryAction = { controller.secondaryAction() }
            }
        }
        FocusMode.POMODORO -> {
            val soundHelper = if (s.soundPomodoro) "阶段结束播放：$soundName" else "提醒音已关闭"
            if (timer.phase == PomodoroPhase.FOCUS) {
                val idx = min(timer.cycleDone + 1, s.pomodoroInterval)
                statusText = when (timer.status) {
                    TimerStatus.IDLE -> "专注 · 第 $idx / ${s.pomodoroInterval} 个番茄"
                    TimerStatus.RUNNING -> "专注中 · 第 $idx / ${s.pomodoroInterval} 个番茄"
                    else -> "已暂停"
                }
                helperText = if (timer.status == TimerStatus.IDLE) "每 ${s.pomodoroInterval} 个番茄长休 · $soundHelper" else soundHelper
                primaryLabel = when (timer.status) {
                    TimerStatus.IDLE -> "开始专注"
                    TimerStatus.RUNNING -> "暂停"
                    else -> "继续"
                }
                if (timer.status == TimerStatus.IDLE) {
                    secondaryLabel = "调整时长"
                    secondaryAction = onOpenPomodoroSheet
                } else {
                    secondaryLabel = "结束"
                    secondaryAction = { controller.secondaryAction() }
                }
            } else {
                val phaseName = phaseLabel(timer.phase)
                statusText = when (timer.status) {
                    TimerStatus.IDLE -> "$phaseName · ${phaseMinutes(timer.phase, s)} 分钟"
                    TimerStatus.RUNNING -> "${phaseName}中"
                    else -> "已暂停"
                }
                helperText = soundHelper
                primaryLabel = when (timer.status) {
                    TimerStatus.IDLE -> "开始$phaseName"
                    TimerStatus.RUNNING -> "暂停"
                    else -> "继续"
                }
                secondaryLabel = "跳过休息"
                secondaryAction = { controller.secondaryAction() }
            }
        }
        FocusMode.STOPWATCH -> {
            statusText = when (timer.status) {
                TimerStatus.IDLE -> "自由计时 · 不限时"
                TimerStatus.RUNNING -> "计时中"
                else -> "已暂停"
            }
            helperText = "从 00:00 开始，满 1 分钟可结束并计入统计"
            primaryLabel = when (timer.status) {
                TimerStatus.IDLE -> "开始计时"
                TimerStatus.RUNNING -> "暂停"
                else -> "继续"
            }
            if (timer.status != TimerStatus.IDLE) {
                secondaryLabel = "结束并记录"
                secondaryAction = { controller.secondaryAction() }
            }
        }
    }

    val primaryIcon = if (timer.status == TimerStatus.RUNNING) R.drawable.ic_pause else R.drawable.ic_play
    val ringProgressAnimation = if (mode == FocusMode.STOPWATCH) tween(110, easing = LinearEasing) else M3Motion.effectsDefault

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ModeSegmentedControl(
                selected = mode,
                enabled = !timer.isActive,
                onSelect = controller::selectMode,
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val ringSize = minOf(224.dp, maxWidth)
                    DynamicTimerRing(
                        progress = progress,
                        status = timer.status,
                        progressAnimation = ringProgressAnimation,
                        ringSize = ringSize
                    ) {
                        Text(
                            text = timeText,
                            color = colors.onSurface,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = if (timeText.length > 5) 40.sp else 56.sp,
                                lineHeight = if (timeText.length > 5) 46.sp else 60.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                if (mode == FocusMode.POMODORO) {
                    Spacer(Modifier.height(12.dp))
                    CycleDots(
                        done = timer.cycleDone,
                        interval = s.pomodoroInterval,
                        currentIndex = if (timer.phase == PomodoroPhase.FOCUS) timer.cycleDone else -1
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = helperText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (timer.status == TimerStatus.IDLE || timer.status == TimerStatus.COMPLETED) {
                            onRequestNotification()
                        }
                        controller.togglePrimary()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = CircleShape
                ) {
                    Icon(
                        painter = painterResource(primaryIcon),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(primaryLabel, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                val secLabel = secondaryLabel
                val secAction = secondaryAction
                if (secLabel != null && secAction != null) {
                    FilledTonalButton(
                        onClick = secAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape
                    ) {
                        Text(secLabel, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Spacer(Modifier.height(48.dp))
                }
            }
        }
    }
}

@Composable
private fun CycleDots(done: Int, interval: Int, currentIndex: Int) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .height(12.dp)
            .semantics { contentDescription = "已完成 $done / $interval 个番茄" },
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(interval) { i ->
            val isDone = i < done
            val isCurrent = i == currentIndex && !isDone
            val bg = if (isDone) colors.primary else colors.surface
            val borderColor = when {
                isDone -> colors.primary
                isCurrent -> colors.primary
                else -> colors.outline
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .border(BorderStroke(1.5.dp, borderColor), CircleShape)
            )
        }
    }
}
