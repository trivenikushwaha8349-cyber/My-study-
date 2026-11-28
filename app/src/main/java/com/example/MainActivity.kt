package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.firebase.configureAppCheck
import com.example.ui.StudyMissionRoot
import com.example.ui.theme.StudyMissionTheme
import com.example.util.AppPreferences
import com.example.util.ThemeMode
import com.example.util.ThemePreferences
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val prefsStore = remember(applicationContext) { ThemePreferences(applicationContext) }
            val prefs by prefsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferences())
            val scope = rememberCoroutineScope()

            val darkTheme = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            StudyMissionTheme(darkTheme = darkTheme) {
                StudyMissionRoot(
                    preferences = prefs,
                    onChangeThemeMode = { mode ->
                        scope.launch { prefsStore.setThemeMode(mode) }
                    },
                    onUpdateReminder = { enabled, hour, minute ->
                        scope.launch { prefsStore.setReminderSettings(enabled, hour, minute) }
                    }
                )
            }
        }
    }
}
