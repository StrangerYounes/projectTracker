package com.unes.projecttracker

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unes.projecttracker.data.preferences.ThemeMode
import com.unes.projecttracker.ui.navigation.AppNavigation
import com.unes.projecttracker.ui.theme.ProjectTrackerTheme

class MainActivity : ComponentActivity() {

    /** Bumped each time the "Add expense" launcher shortcut is used. */
    private val addExpenseRequests = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        val container = (application as ProjectTrackerApp).container
        setContent {
            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Keep system bar icons readable when the in-app theme differs from the system one.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { darkTheme }
                )
                onDispose {}
            }
            ProjectTrackerTheme(themeMode = settings.themeMode, dynamicColor = settings.dynamicColor) {
                AppNavigation(container = container, addExpenseRequest = addExpenseRequests.intValue)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == ACTION_ADD_EXPENSE) addExpenseRequests.intValue++
    }

    companion object {
        // Same scrims androidx.activity uses for 3-button navigation.
        private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
        const val ACTION_ADD_EXPENSE = "com.unes.projecttracker.action.ADD_EXPENSE"
    }
}
