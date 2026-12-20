package com.material.pomodorotimer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material.pomodorotimer.R
import com.material.pomodorotimer.data.DayFocus
import com.material.pomodorotimer.data.FocusSessionEntity
import com.material.pomodorotimer.data.StatsSummary
import com.material.pomodorotimer.data.computeStats
import com.material.pomodorotimer.util.formatDateCN
import com.material.pomodorotimer.util.formatDurationMinutes
import com.material.pomodorotimer.util.formatMD
import java.time.LocalDate
import java.util.Locale

@Composable
fun StatsScreen(
    sessions: List<FocusSessionEntity>,
    offsetMin: Double,
    onGoFocus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = remember(sessions, offsetMin) { computeStats(sessions, offsetMin) }
    val colors = MaterialTheme.colorScheme
    val today = summary.days.last().date
    var selectedEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedDate: LocalDate = selectedEpochDay
        ?.let { LocalDate.ofEpochDay(it) }
        ?.takeIf { date -> summary.days.any { it.date == date } }
        ?: today
    val selectedDay = summary.days.first { it.date == selectedDate }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp)
    ) {
        // Total focus hero
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainer
        ) {
            Column(modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 16.dp)) {
                Text(
                    "总专注时长",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                val totalText = formatDurationMinutes(summary.totalFocusMinutes)
                Text(
                    text = totalText,
                    color = colors.onSurface,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = when {
                            totalText.length > 12 -> 24.sp
                            totalText.length > 9 -> 27.sp
                            else -> 30.sp
                        },
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp,
                        fontFeatureSettings = "tnum"
                    )
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    "历史累计 · 可在设置中校准",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        if (sessions.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_chart),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("还没有专注记录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "完成一次专注后，这里会出现最近 30 天的每日时长。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    FilledTonalButton(onClick = onGoFocus, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                        Text("去专注", fontWeight = FontWeight.Bold)
                    }
                }
            }
            return@Column
        }

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text("最近 30 天", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("单位：分钟", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainerLow
        ) {
            Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 10.dp)) {
                Text(
                    text = buildString {
                        if (selectedDay.date == today) append("今天 · ")
                        append("${selectedDay.date.monthValue}月${selectedDay.date.dayOfMonth}日 · ${selectedDay.minutes} 分钟")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface,
                    modifier = Modifier.padding(start = 2.dp, bottom = 10.dp)
                )
                FocusBarChart(
                    days = summary.days,
                    today = today,
                    selectedDate = selectedDate,
                    onSelect = { selectedEpochDay = it.toEpochDay() }
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetricCell(
                    label = "30 天累计",
                    value = String.format(Locale.US, "%.1f", summary.sum30 / 60.0),
                    unit = "小时",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(36.dp)
                        .background(colors.outlineVariant)
                )
                MetricCell(
                    label = "专注天数",
                    value = summary.activeDays.toString(),
                    unit = "天",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(36.dp)
                        .background(colors.outlineVariant)
                )
                MetricCell(
                    label = "30 天日均",
                    value = String.format(Locale.US, "%.1f", summary.avg30),
                    unit = "分钟",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FocusBarChart(
    days: List<DayFocus>,
    today: LocalDate,
    selectedDate: LocalDate,
    onSelect: (LocalDate) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val maxMinutes = maxOf(60, days.maxOfOrNull { it.minutes } ?: 0)
    val chartHeight = 132.dp

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            days.forEach { day ->
                val isSelected = day.date == selectedDate
                val isToday = day.date == today
                val zero = day.minutes <= 0
                val fraction = if (zero) 0f else (day.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.05f, 1f)
                val barHeight = if (zero) 2.dp else (chartHeight.value * fraction).dp
                val barColor = when {
                    isSelected -> colors.primary
                    zero -> colors.outlineVariant
                    else -> colors.secondary
                }
                val label = buildString {
                    append(formatDateCN(day.date))
                    if (isToday) append("，今天")
                    append("，${day.minutes} 分钟")
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .clickable { onSelect(day.date) }
                        .semantics {
                            contentDescription = label
                            selected = isSelected
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barHeight)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(barColor)
                    )
                }
            }
        }
        HorizontalDivider(color = colors.outlineVariant)
        // Today marker row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            days.forEach { day ->
                Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (day.date == today) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(colors.primary)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 1.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(0, 7, 14, 22).forEach { index ->
                Text(
                    text = formatMD(days[index].date),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant
                )
            }
            Text(
                text = "今天",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.primary
            )
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = colors.onSurface, letterSpacing = (-0.2).sp)
            Spacer(Modifier.width(2.dp))
            Text(unit, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
        }
    }
}
