package com.material.pomodorotimer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material.pomodorotimer.R
import com.material.pomodorotimer.data.AppSettings
import com.material.pomodorotimer.data.computeStats
import com.material.pomodorotimer.data.recordedMinutes
import com.material.pomodorotimer.theme.M3Color
import com.material.pomodorotimer.theme.THEME_PRESETS
import com.material.pomodorotimer.theme.ThemePreset
import com.material.pomodorotimer.timer.AppState
import com.material.pomodorotimer.util.formatDurationMinutes
import com.material.pomodorotimer.util.formatTotalMinutes
import com.material.pomodorotimer.util.hexColor
import kotlin.math.max

private fun settingsSoundName(s: AppSettings): String {
    if (s.soundKind == "custom") {
        return if (s.soundName.isNotBlank()) "本机音频 · ${s.soundName}" else "本机音频（未选择）"
    }
    return when (s.soundKind) {
        "wood" -> "木质敲击"
        "chime" -> "柔和钟声"
        else -> "清脆铃"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: AppState,
    onToggleCountdownSound: (Boolean) -> Unit,
    onTogglePomodoroSound: (Boolean) -> Unit,
    onOpenSoundSheet: () -> Unit,
    onSelectTheme: (Long) -> Unit,
    onOpenColorPicker: () -> Unit,
    onOpenAdjustTotal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    val colors = MaterialTheme.colorScheme
    val totalText = remember(state.sessions, s.totalOffsetMin) {
        val total = max(0.0, recordedMinutes(state.sessions) + s.totalOffsetMin)
        formatTotalMinutes(total)
    }
    val customPreset = M3Color.presetForSeed(s.themeSeed)
    val isCustom = customPreset == null
    val currentPresetName = customPreset?.name ?: "自定义"

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 24.dp)
    ) {
        SectionLabel("声音提醒", modifier = Modifier.padding(top = 4.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainerLow
        ) {
            Column {
                SwitchRow(
                    iconRes = R.drawable.ic_volume,
                    title = "倒计时提醒",
                    subtitle = "倒计时结束时播放声音",
                    checked = s.soundCountdown,
                    onCheckedChange = onToggleCountdownSound
                )
                HorizontalDivider(modifier = Modifier.padding(start = 44.dp), color = colors.outlineVariant)
                SwitchRow(
                    iconRes = R.drawable.ic_focus,
                    title = "番茄钟提醒",
                    subtitle = "阶段结束时播放声音",
                    checked = s.soundPomodoro,
                    onCheckedChange = onTogglePomodoroSound
                )
                HorizontalDivider(modifier = Modifier.padding(start = 44.dp), color = colors.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClick = onOpenSoundSheet)
                        .heightIn(min = 58.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_music),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("提醒声音", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                        Text(
                            settingsSoundName(s),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        SectionLabel("外观")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainerLow
        ) {
            Column(modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 12.dp)) {
                Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text("主题色", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                    Text(
                        "$currentPresetName · 深色模式跟随系统",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(modifier = Modifier.fillMaxWidth()) {
                    THEME_PRESETS.forEach { preset ->
                        ThemeSwatch(
                            preset = preset,
                            selected = (preset.seed and 0xFFFFFFFFL) == (s.themeSeed and 0xFFFFFFFFL),
                            onClick = { onSelectTheme(preset.seed) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = onOpenColorPicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = if (isCustom) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.primaryContainer,
                            contentColor = colors.onPrimaryContainer
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    }
                ) {
                    Icon(painterResource(R.drawable.ic_palette), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isCustom) "自定义 · ${hexColor(s.themeSeed.toInt())}" else "自定义任意颜色",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isCustom) {
                        Spacer(Modifier.width(6.dp))
                        Icon(painterResource(R.drawable.ic_check), contentDescription = "当前使用自定义颜色", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        SectionLabel("数据")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenAdjustTotal)
                    .heightIn(min = 58.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_history),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("调整总专注时长", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                    Text(
                        "当前累计 $totalText",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_chevron),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Text(
            "仅校准历史累计总时长，不改动最近 30 天记录。",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp)
        )

        Text(
            "Material-Pomodoro-Timer 1.0.0 · Material 3",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp, bottom = 6.dp)
        )
    }
}

@Composable
private fun SwitchRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 58.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                checkedBorderColor = colors.primary,
                uncheckedThumbColor = colors.outline,
                uncheckedTrackColor = colors.surfaceContainerHighest,
                uncheckedBorderColor = colors.outline
            )
        )
    }
}

@Composable
private fun ThemeSwatch(
    preset: ThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = preset.name },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .border(2.dp, if (selected) colors.onSurface else Color.Transparent, CircleShape)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(preset.seed.toInt())),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = "已选择${preset.name}",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
