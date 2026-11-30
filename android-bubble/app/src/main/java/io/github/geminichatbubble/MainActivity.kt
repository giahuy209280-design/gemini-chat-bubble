package io.github.geminichatbubble

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.ContextCompat
import io.github.geminichatbubble.bubble.BubbleService
import io.github.geminichatbubble.data.ApiKeyStore
import io.github.geminichatbubble.data.GeminiClient
import io.github.geminichatbubble.data.SettingsStore
import io.github.geminichatbubble.ui.SetupScreen
import io.github.geminichatbubble.ui.theme.GeminiChatBubbleTheme
import kotlinx.coroutines.launch

/**
 * In-app onboarding and settings activity built with Jetpack Compose.
 * The floating overlay itself runs in [BubbleService] using classic Views/XML.
 */
class MainActivity : ComponentActivity() {

    private val overlayGrantedState = mutableStateOf(false)
    private val notifGrantedState = mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refreshPermissions()

        val apiKeyStore = ApiKeyStore(applicationContext)
        val settingsStore = SettingsStore(applicationContext)
        val geminiClient = GeminiClient()

        setContent {
            GeminiChatBubbleTheme {
                val overlayGranted by overlayGrantedState
                val notifGranted by notifGrantedState
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()

                val overlayLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    val wasGranted = overlayGrantedState.value
                    refreshPermissions()
                    if (!wasGranted && overlayGrantedState.value) {
                        scope.launch {
                            snackbarHostState.showSnackbar(getString(R.string.overlay_granted))
                        }
                    }
                }

                val notifLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    refreshPermissions()
                }

                LaunchedEffect(overlayGranted) {
                    // Keep state synchronized when returning from Settings via task switcher.
                }

                SetupScreen(
                    snackbarHostState = snackbarHostState,
                    overlayGranted = overlayGranted,
                    notifGranted = notifGranted,
                    apiKeyStore = apiKeyStore,
                    settingsStore = settingsStore,
                    geminiClient = geminiClient,
                    onRequestOverlay = {
                        val packageIntent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                        try {
                            overlayLauncher.launch(packageIntent)
                        } catch (_: ActivityNotFoundException) {
                            overlayLauncher.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                        }
                    },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onStartBubble = {
                        BubbleService.start(this)
                        scope.launch {
                            snackbarHostState.showSnackbar(getString(R.string.bubble_started))
                        }
                    },
                    onStopBubble = {
                        BubbleService.stop(this)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
    }

    private fun refreshPermissions() {
        overlayGrantedState.value = Settings.canDrawOverlays(this)
        notifGrantedState.value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
