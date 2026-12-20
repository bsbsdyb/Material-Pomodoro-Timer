package com.material.pomodorotimer.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.material.pomodorotimer.R
import com.material.pomodorotimer.data.CountdownEventEntity
import com.material.pomodorotimer.data.computeStats
import com.material.pomodorotimer.theme.M3Color
import com.material.pomodorotimer.timer.AppState
import com.material.pomodorotimer.timer.TimerController
import com.material.pomodorotimer.util.formatDurationMinutes
import com.material.pomodorotimer.util.hexColor
import kotlinx.coroutines.launch

enum class AppPage(val label: String, val iconRes: Int) {
    FOCUS("专注", R.drawable.ic_focus),
    DAYS("倒数日", R.drawable.ic_calendar),
    STATS("统计", R.drawable.ic_chart),
    SETTINGS("设置", R.drawable.ic_tune)
}

private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0) cursor.getString(index) else null
        } else null
    }
}.getOrNull()

@Composable
fun AppRoot(
    controller: TimerController,
    state: AppState,
    darkTheme: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var page by rememberSaveable { mutableStateOf(AppPage.FOCUS) }
    var showCountdownSheet by remember { mutableStateOf(false) }
    var showPomodoroSheet by remember { mutableStateOf(false) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showAdjustDialog by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var eventFormOpen by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CountdownEventEntity?>(null) }
    var deletingEvent by remember { mutableStateOf<CountdownEventEntity?>(null) }

    val showMessage: (String) -> Unit = { text ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(text)
        }
    }

    LaunchedEffect(controller) {
        controller.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val pickSoundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val name = queryDisplayName(context, uri) ?: "本机音频"
            controller.setSound("custom", uri.toString(), name)
            showMessage("已选择本机音频：$name")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BackHandler(enabled = page != AppPage.FOCUS) { page = AppPage.FOCUS }

    if (!state.initialized) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = colors.primary)
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        val railWidth = if (maxWidth >= 600.dp) 104.dp else 80.dp
        Row(modifier = Modifier.fillMaxSize()) {
            AppRail(
                selected = page,
                onSelect = { page = it },
                railWidth = railWidth,
                modifier = Modifier.fillMaxHeight()
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = page.label,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when (page) {
                                AppPage.FOCUS -> FocusScreen(
                                    state = state,
                                    controller = controller,
                                    onOpenCountdownSheet = { showCountdownSheet = true },
                                    onOpenPomodoroSheet = { showPomodoroSheet = true },
                                    onRequestNotification = requestNotificationPermission,
                                    modifier = Modifier.fillMaxSize()
                                )
                                AppPage.DAYS -> CountdownDaysScreen(
                                    events = state.events,
                                    onAdd = {
                                        editingEvent = null
                                        eventFormOpen = true
                                    },
                                    onEdit = {
                                        editingEvent = it
                                        eventFormOpen = true
                                    },
                                    onDelete = { deletingEvent = it },
                                    modifier = Modifier.fillMaxSize()
                                )
                                AppPage.STATS -> StatsScreen(
                                    sessions = state.sessions,
                                    offsetMin = state.settings.totalOffsetMin,
                                    onGoFocus = { page = AppPage.FOCUS },
                                    modifier = Modifier.fillMaxSize()
                                )
                                AppPage.SETTINGS -> SettingsScreen(
                                    state = state,
                                    onToggleCountdownSound = {
                                        controller.setSoundCountdown(it)
                                        showMessage(if (it) "已开启倒计时提醒" else "已关闭倒计时提醒")
                                    },
                                    onTogglePomodoroSound = {
                                        controller.setSoundPomodoro(it)
                                        showMessage(if (it) "已开启番茄钟提醒" else "已关闭番茄钟提醒")
                                    },
                                    onOpenSoundSheet = { showSoundSheet = true },
                                    onSelectTheme = { seed ->
                                        controller.setThemeSeed(seed)
                                        val preset = M3Color.presetForSeed(seed)
                                        showMessage("主题色已切换为「${preset?.name ?: hexColor(seed.toInt())}」")
                                    },
                                    onOpenColorPicker = { showColorPicker = true },
                                    onOpenAdjustTotal = { showAdjustDialog = true },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (page == AppPage.DAYS && state.events.isNotEmpty()) {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        editingEvent = null
                                        eventFormOpen = true
                                    },
                                    icon = {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_plus),
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    text = { Text("添加倒数日", fontWeight = FontWeight.Bold) },
                                    shape = RoundedCornerShape(16.dp),
                                    containerColor = colors.primaryContainer,
                                    contentColor = colors.onPrimaryContainer,
                                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp, pressedElevation = 4.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .navigationBarsPadding()
                                        .padding(end = 16.dp, bottom = 16.dp)
                                )
                            }

                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(start = 8.dp, end = 8.dp, bottom = 12.dp)
                            ) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    shape = RoundedCornerShape(10.dp),
                                    containerColor = colors.inverseSurface,
                                    contentColor = colors.inverseOnSurface,
                                    actionColor = colors.inversePrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val anyOverlayOpen = showCountdownSheet || showPomodoroSheet || showSoundSheet ||
        showAdjustDialog || showColorPicker || eventFormOpen || deletingEvent != null

    if (showCountdownSheet) {
        CountdownTimeSheet(
            currentMinutes = state.settings.countdownMin,
            onDismiss = { showCountdownSheet = false },
            onSave = { minutes ->
                controller.updateCountdownMinutes(minutes)
                showCountdownSheet = false
                showMessage("倒计时时长已设为 ${formatDurationMinutes(minutes.toLong())}")
            }
        )
    }
    if (showPomodoroSheet) {
        PomodoroSettingsSheet(
            focusMinutes = state.settings.pomodoroFocus,
            shortMinutes = state.settings.pomodoroShort,
            longMinutes = state.settings.pomodoroLong,
            interval = state.settings.pomodoroInterval,
            onDismiss = { showPomodoroSheet = false },
            onSave = { focus, short, long, interval ->
                controller.updatePomodoroConfig(focus, short, long, interval)
                showPomodoroSheet = false
                showMessage("番茄钟设置已保存")
            }
        )
    }
    if (showSoundSheet) {
        SoundPickerSheet(
            settings = state.settings,
            onDismiss = { showSoundSheet = false },
            onSelectBuiltIn = { kind ->
                controller.setSound(kind, state.settings.soundUri, state.settings.soundName)
            },
            onSelectCustom = {
                controller.setSound("custom", state.settings.soundUri, state.settings.soundName)
            },
            onPickCustom = { pickSoundLauncher.launch(arrayOf("audio/*")) },
            onPreview = { kind, uri ->
                val ok = controller.previewSound(kind, uri)
                if (!ok) showMessage("无法播放所选音频，请重新选择")
            }
        )
    }
    if (showAdjustDialog) {
        val total = computeStats(state.sessions, state.settings.totalOffsetMin).totalFocusMinutes
        AdjustTotalDialog(
            currentTotalMinutes = total,
            onDismiss = { showAdjustDialog = false },
            onSave = { newTotal ->
                controller.calibrateTotalMinutes(newTotal)
                showAdjustDialog = false
                showMessage("总专注时长已更新")
            }
        )
    }
    if (showColorPicker) {
        ColorPickerDialog(
            initialSeedArgb = state.settings.themeSeed.toInt(),
            darkTheme = darkTheme,
            onDismiss = { showColorPicker = false },
            onApply = { argb ->
                controller.setThemeSeed(argb.toLong() and 0xFFFFFFFFL)
                showColorPicker = false
                showMessage("主题色已更新为 ${hexColor(argb)}")
            }
        )
    }
    if (eventFormOpen) {
        EventFormSheet(
            event = editingEvent,
            onDismiss = {
                eventFormOpen = false
                editingEvent = null
            },
            onSave = { title, note, epochDay ->
                val editing = editingEvent
                if (editing == null) {
                    controller.addEvent(title, note, epochDay)
                    showMessage("已添加「$title」")
                } else {
                    controller.updateEvent(editing, title, note, epochDay)
                    showMessage("已更新「$title」")
                }
                eventFormOpen = false
                editingEvent = null
            }
        )
    }
    deletingEvent?.let { ev ->
        DeleteEventDialog(
            event = ev,
            onDismiss = { deletingEvent = null },
            onConfirm = {
                controller.deleteEvent(ev)
                deletingEvent = null
                showMessage("已删除「${ev.title}」")
            }
        )
    }
    val completion = state.completion
    if (completion != null && !anyOverlayOpen) {
        CompletionDialog(
            event = completion,
            onDismiss = { controller.dismissCompletion() },
            onPrimary = { controller.startFromCompletion() }
        )
    }
}

@Composable
private fun AppRail(
    selected: AppPage,
    onSelect: (AppPage) -> Unit,
    railWidth: Dp,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .width(railWidth)
            .background(colors.surfaceContainer)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppRailItem(AppPage.FOCUS, selected == AppPage.FOCUS) { onSelect(AppPage.FOCUS) }
                AppRailItem(AppPage.DAYS, selected == AppPage.DAYS) { onSelect(AppPage.DAYS) }
                AppRailItem(AppPage.STATS, selected == AppPage.STATS) { onSelect(AppPage.STATS) }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppRailItem(AppPage.SETTINGS, selected == AppPage.SETTINGS) { onSelect(AppPage.SETTINGS) }
            }
        }
    }
}

@Composable
private fun AppRailItem(page: AppPage, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                painter = painterResource(page.iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        },
        label = {
            Text(
                text = page.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1
            )
        },
        alwaysShowLabel = true,
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = colors.onSecondaryContainer,
            selectedTextColor = colors.onSurface,
            indicatorColor = colors.secondaryContainer,
            unselectedIconColor = colors.onSurfaceVariant,
            unselectedTextColor = colors.onSurfaceVariant
        )
    )
}
