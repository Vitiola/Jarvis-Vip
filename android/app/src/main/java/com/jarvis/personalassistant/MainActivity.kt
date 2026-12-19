package com.jarvis.personalassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jarvis.personalassistant.ui.JarvisAppShell
import com.jarvis.personalassistant.ui.theme.JarvisTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as JarvisApplication
        setContent {
            JarvisTheme {
                JarvisAppShell(
                    versionName = BuildConfig.VERSION_NAME,
                    registeredActions = app.actionRegistry.list(),
                    hasConfiguredProvider = !app.vault.getApiKey("gemini").isNullOrBlank()
                )
            }
        }
    }
}
