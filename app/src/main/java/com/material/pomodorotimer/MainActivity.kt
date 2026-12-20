package com.material.pomodorotimer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.material.pomodorotimer.theme.PomodoroTheme
import com.material.pomodorotimer.ui.AppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val controller = (application as PomodoroApp).controller
        setContent {
            val state by controller.state.collectAsStateWithLifecycle()
            val darkTheme = isSystemInDarkTheme()
            PomodoroTheme(
                darkTheme = darkTheme,
                seedArgb = state.settings.themeSeed.toInt()
            ) {
                AppRoot(
                    controller = controller,
                    state = state,
                    darkTheme = darkTheme
                )
            }
        }
    }
}
