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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelProvider
import androidx.compose.material3.*
import androidx.compose.foundation.layout.fillMaxSize
import com.pulkit.last.backup.Session
import com.pulkit.last.backup.BackupManager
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

internal class SessionModels : ViewModel() {
    private val models = ViewModelStore()
    private var current: Session? = null

    fun home(session: Session, backups: BackupManager): HomeViewModel {
        if (current !== session) {
            models.clear()
            current = session
        }
        return ViewModelProvider.create(models, viewModelFactory {
            initializer { HomeViewModel(backups.activities(session), backups.preferences(session)) }
        })[HomeViewModel::class.java]
    }

    override fun onCleared() = models.clear()
}

class MainActivity : ComponentActivity() {
    private val models by viewModels<SessionModels>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val backups = (application as LastApplication).container.backups
        setContent {
            val state by backups.state.collectAsStateWithLifecycle()
            val session = state.session
            if (session == null) {
                androidx.activity.compose.BackHandler {}
                LASTTheme {
                    if (state.error) AlertDialog(onDismissRequest = {},
                        title = { Text("Recovery required") },
                        text = { Text("Could not verify local data. Check available storage and retry. Do not clear app data.") },
                        confirmButton = { TextButton(backups::start) { Text("Retry") } })
                    else androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier.fillMaxSize(),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        androidx.compose.foundation.layout.Column(
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurface)
                            Text("Checking and restoring local data…")
                        }
                    }
                }
            } else key(session) {
                val home = remember(session) { models.home(session, backups) }
                val prefs by home.settings.collectAsStateWithLifecycle()
                prefs?.let { current ->
                    val dark = current.theme.isDark(isSystemInDarkTheme())
                    LaunchedEffect(dark) {
                        val bars = SystemBarStyle.auto(0, 0) { dark }
                        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                    }
                    CompositionLocalProvider(LocalHapticFeedback provides current.feedback(LocalHapticFeedback.current)) {
                        LASTTheme(dark) {
                            LastApp(home, backups)
                            state.message?.let { message ->
                                AlertDialog(onDismissRequest = backups::acknowledge,
                                    text = { Text(message) },
                                    confirmButton = { TextButton(backups::acknowledge) { Text("OK") } })
                            }
                        }
                    }
                }
            }
        }
    }
}
