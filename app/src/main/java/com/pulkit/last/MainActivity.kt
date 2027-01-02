package com.pulkit.last

import android.os.Bundle
import androidx.activity.viewModels
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pulkit.last.ui.home.HomeViewModel
import com.pulkit.last.ui.LastApp
import com.pulkit.last.ui.theme.LASTTheme

internal enum class Appearance(val label: String) {
    System("System default"), Light("Light"), Dark("Dark");

    fun isDark(systemDark: Boolean) = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }
}

internal fun Settings.feedback(system: HapticFeedback) = if (haptics) system else SilentFeedback

private object SilentFeedback : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

class MainActivity : ComponentActivity() {
    private val home by viewModels<HomeViewModel> {
        viewModelFactory {
            initializer { (application as LastApplication).container.run { HomeViewModel(activities, settings) } }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by home.settings.collectAsStateWithLifecycle()
            val current = prefs ?: return@setContent
            val appearance = current.theme
            val dark = appearance.isDark(isSystemInDarkTheme())
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(0, 0) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            val feedback = current.feedback(LocalHapticFeedback.current)
            CompositionLocalProvider(LocalHapticFeedback provides feedback) {
                LASTTheme(dark) { LastApp(home) }
            }
        }
    }
}
