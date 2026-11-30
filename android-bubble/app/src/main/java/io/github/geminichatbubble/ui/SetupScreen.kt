package io.github.geminichatbubble.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.geminichatbubble.R
import io.github.geminichatbubble.bubble.BubbleService
import io.github.geminichatbubble.data.ApiKeyStore
import io.github.geminichatbubble.data.ErrorMessages
import io.github.geminichatbubble.data.GeminiClient
import io.github.geminichatbubble.data.SettingsStore
import kotlinx.coroutines.launch

@Composable
fun SetupScreen(
    snackbarHostState: SnackbarHostState,
    overlayGranted: Boolean,
    notifGranted: Boolean,
    apiKeyStore: ApiKeyStore,
    settingsStore: SettingsStore,
    geminiClient: GeminiClient,
    onRequestOverlay: () -> Unit,
    onRequestNotifications: () -> Unit,
    onStartBubble: () -> Unit,
    onStopBubble: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val bubbleRunning by BubbleService.running.collectAsState()

    var apiKeyInput by remember { mutableStateOf(apiKeyStore.getApiKey().orEmpty()) }
    var keySaved by remember { mutableStateOf(apiKeyStore.hasApiKey()) }
    var showKey by remember { mutableStateOf(false) }
    var modelInput by remember { mutableStateOf(settingsStore.model) }
    var verifyMessage by remember { mutableStateOf<String?>(null) }
    var verifyIsSuccess by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HeroHeader()

            if (!overlayGranted) {
                OverlayPermissionGuide(onRequestOverlay = onRequestOverlay)
            }

            ChecklistCard(
                overlayGranted = overlayGranted,
                notifGranted = notifGranted,
                keySaved = keySaved,
                onRequestNotifications = onRequestNotifications
            )

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.api_key_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = {
                            val uri = Uri.parse("https://aistudio.google.com/apikey")
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        }) {
                            Text(stringResource(R.string.get_api_key_link))
                        }
                    }

                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = {
                            apiKeyInput = it
                            verifyMessage = null
                        },
                        label = { Text(stringResource(R.string.api_key_label)) },
                        singleLine = true,
                        visualTransformation = if (showKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            TextButton(onClick = { showKey = !showKey }) {
                                Text(
                                    text = stringResource(
                                        if (showKey) R.string.hide_key else R.string.show_key
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val trimmed = apiKeyInput.trim()
                                val normalizedModel = GeminiClient.normalizeModelName(modelInput)
                                modelInput = normalizedModel
                                apiKeyStore.saveApiKey(trimmed)
                                keySaved = apiKeyStore.hasApiKey()
                                settingsStore.model = normalizedModel
                                verifyMessage = resources.getString(
                                    if (keySaved) R.string.key_saved_status else R.string.key_cleared_status
                                )
                                verifyIsSuccess = keySaved
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.save_key_button))
                        }

                        OutlinedButton(
                            enabled = !isVerifying && apiKeyInput.isNotBlank(),
                            onClick = {
                                val trimmedKey = apiKeyInput.trim()
                                val normalizedModel = GeminiClient.normalizeModelName(modelInput)
                                modelInput = normalizedModel
                                isVerifying = true
                                verifyMessage = resources.getString(R.string.verifying_key)
                                verifyIsSuccess = true
                                scope.launch {
                                    val result = geminiClient.verify(
                                        apiKey = trimmedKey,
                                        model = normalizedModel
                                    )
                                    isVerifying = false
                                    result.onSuccess { verifiedModel ->
                                        apiKeyStore.saveApiKey(trimmedKey)
                                        keySaved = apiKeyStore.hasApiKey()
                                        settingsStore.model = verifiedModel
                                        verifyIsSuccess = true
                                        verifyMessage = resources.getString(
                                            R.string.key_verify_ok,
                                            verifiedModel
                                        )
                                    }.onFailure { err ->
                                        verifyIsSuccess = false
                                        verifyMessage = ErrorMessages.friendlyError(context, err)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.verify_key_button))
                        }

                        OutlinedButton(
                            enabled = keySaved || apiKeyInput.isNotBlank(),
                            onClick = {
                                apiKeyStore.clearApiKey()
                                apiKeyInput = ""
                                keySaved = false
                                verifyIsSuccess = false
                                verifyMessage = resources.getString(R.string.key_cleared_status)
                            }
                        ) {
                            Text(stringResource(R.string.delete_key_button))
                        }
                    }

                    if (!verifyMessage.isNullOrBlank()) {
                        Text(
                            text = verifyMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorResource(
                                if (verifyIsSuccess) R.color.success else R.color.error
                            )
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.model_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        value = modelInput,
                        onValueChange = {
                            modelInput = it
                            settingsStore.model = it
                        },
                        label = { Text(stringResource(R.string.model_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GeminiClient.PRESET_MODELS.forEach { preset ->
                            FilterChip(
                                selected = modelInput.trim() == preset,
                                onClick = {
                                    modelInput = preset
                                    settingsStore.model = preset
                                },
                                label = { Text(preset) }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    enabled = overlayGranted && keySaved && !bubbleRunning,
                    onClick = onStartBubble,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(stringResource(R.string.start_bubble_button))
                }

                OutlinedButton(
                    enabled = bubbleRunning,
                    onClick = onStopBubble,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(stringResource(R.string.stop_bubble_button))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HeroHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF7B61FF), Color(0xFF4F8BFF))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_bubble),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.setup_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OverlayPermissionGuide(onRequestOverlay: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.overlay_guide_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.overlay_guide_why),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = stringResource(R.string.overlay_guide_steps),
                style = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = onRequestOverlay,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.grant_overlay_button))
            }
            Text(
                text = stringResource(R.string.overlay_guide_oem_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChecklistCard(
    overlayGranted: Boolean,
    notifGranted: Boolean,
    keySaved: Boolean,
    onRequestNotifications: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatusRow(
                label = stringResource(R.string.checklist_overlay),
                done = overlayGranted
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        StatusRow(
                            label = stringResource(R.string.checklist_notifications),
                            done = notifGranted
                        )
                    }
                    if (!notifGranted) {
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(onClick = onRequestNotifications) {
                            Text(stringResource(R.string.grant_notifications_short))
                        }
                    }
                }
            }
            StatusRow(
                label = stringResource(R.string.checklist_api_key),
                done = keySaved
            )
        }
    }
}

@Composable
private fun StatusRow(label: String, done: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (done) {
                colorResource(R.color.success).copy(alpha = 0.16f)
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
            }
        ) {
            Text(
                text = if (done) "✓" else "•",
                color = if (done) {
                    colorResource(R.color.success)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
