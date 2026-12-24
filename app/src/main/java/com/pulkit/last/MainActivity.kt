package com.pulkit.last

import android.os.Bundle
import androidx.activity.viewModels
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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

class MainActivity : ComponentActivity() {
    private val home by viewModels<HomeViewModel> {
        viewModelFactory {
            initializer { HomeViewModel((application as LastApplication).container.activities) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var appearance by rememberSaveable { mutableStateOf(Appearance.System) }
            val dark = appearance.isDark(isSystemInDarkTheme())
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(0, 0) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            LASTTheme(dark) { LastApp(home, appearance) { appearance = it } }
        }
    }
}
