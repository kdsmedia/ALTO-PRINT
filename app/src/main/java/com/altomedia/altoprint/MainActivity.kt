package com.altomedia.altoprint

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.data.settings.AppSettings
import com.altomedia.altoprint.data.settings.ThemeMode
import com.altomedia.altoprint.ui.components.AppBackground
import com.altomedia.altoprint.ui.navigation.AltoprintNavHost
import com.altomedia.altoprint.ui.theme.AltoprintTheme

class MainActivity : ComponentActivity() {
    override fun onStart() {
        super.onStart()
        (application as AltoprintApp).container.updateManager.onForeground()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as AltoprintApp).container
        setContent {
            val settings by container.settings.settings
                .collectAsStateWithLifecycle(initialValue = AppSettings())
            val dark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            AltoprintTheme(darkTheme = dark) {
                AppBackground {
                    AltoprintNavHost()
                }
            }
        }
    }
}
