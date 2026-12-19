package com.jarvis.personalassistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import com.jarvis.personalassistant.ui.JarvisAppShell
import com.jarvis.personalassistant.ui.theme.JarvisTheme

class MainActivity : ComponentActivity() {
    private val sharedTextState = mutableStateOf<String?>(null)
    private val permissionTick = mutableStateOf(0)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionTick.value += 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureSharedText(intent)

        val app = application as JarvisApplication
        setContent {
            JarvisTheme {
                JarvisAppShell(
                    app = app,
                    versionName = BuildConfig.VERSION_NAME,
                    applicationId = BuildConfig.APPLICATION_ID,
                    githubRepo = BuildConfig.GITHUB_RELEASE_REPO,
                    sharedText = sharedTextState.value,
                    onConsumeSharedText = { sharedTextState.value = null },
                    permissionTick = permissionTick.value,
                    onRequestPermission = { permission -> requestPermissionsIfNeeded(arrayOf(permission)) },
                    onRequestCorePermissions = { requestCorePermissions() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        permissionTick.value += 1
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureSharedText(intent)
    }

    private fun captureSharedText(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.take(MAX_SHARED_TEXT_CHARS)
            if (!shared.isNullOrBlank()) {
                sharedTextState.value = shared
            }
        }
    }

    companion object {
        private const val MAX_SHARED_TEXT_CHARS = 4_000
    }

    private fun requestPermissionsIfNeeded(permissions: Array<String>) {
        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        } else {
            permissionTick.value += 1
        }
    }

    private fun requestCorePermissions() {
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        requestPermissionsIfNeeded(perms.toTypedArray())
    }
}
