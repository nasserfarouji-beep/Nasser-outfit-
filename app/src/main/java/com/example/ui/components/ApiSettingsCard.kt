package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.ai.ApiConfigSnapshot
import com.example.data.ai.TryOnProvider
import com.example.data.model.ConnectionTestUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApiSettingsCard(
    apiConfig: ApiConfigSnapshot,
    connectionTestState: ConnectionTestUiState,
    onSaveSettings: (provider: TryOnProvider, apiKey: String, baseUrl: String, modelId: String) -> Unit,
    onClearKey: () -> Unit,
    onTestConnection: (provider: TryOnProvider, apiKey: String, baseUrl: String, modelId: String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedProvider by remember(apiConfig.provider) { mutableStateOf(apiConfig.provider) }
    var apiKeyInput by remember(apiConfig.apiKey) { mutableStateOf(apiConfig.apiKey) }
    var baseUrlInput by remember(apiConfig.baseUrl, apiConfig.provider) { mutableStateOf(apiConfig.baseUrl) }
    var modelIdInput by remember(apiConfig.modelId, apiConfig.provider) { mutableStateOf(apiConfig.modelId) }
    var showKeyPlain by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "API Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Active engine status pill
                val pillText = when {
                    apiConfig.isFirebaseMissingFallback -> "DEMO FALLBACK"
                    apiConfig.isUsingDemoFallback -> "DEMO FALLBACK"
                    apiConfig.provider == TryOnProvider.FIREBASE_AI -> "KEYLESS"
                    else -> "ENCRYPTED"
                }
                Surface(
                    color = if (apiConfig.isUsingDemoFallback) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = pillText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (apiConfig.isUsingDemoFallback) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Keys are encrypted with Android Keystore (AES-256-GCM). Leaving a REST key blank automatically enables Demo Mode.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TryOnProvider.entries.forEach { provider ->
                    val selected = provider == selectedProvider
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedProvider = provider
                            baseUrlInput = provider.defaultBaseUrl
                            modelIdInput = provider.defaultModelId
                            apiKeyInput = if (provider == apiConfig.provider) apiConfig.apiKey else ""
                            showKeyPlain = false
                        },
                        label = { Text(provider.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("api_provider_${provider.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (selectedProvider == TryOnProvider.FIREBASE_AI && !apiConfig.firebaseAvailable) {
                    "Firebase config (google-services.json) is missing in this build — Demo Preview fallback will be used automatically until configured."
                } else {
                    selectedProvider.description
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
            )

            if (selectedProvider.requiresApiKey) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("${selectedProvider.displayName} API Key") },
                    placeholder = { Text("Paste key (stored encrypted locally)") },
                    singleLine = true,
                    visualTransformation = if (showKeyPlain) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { showKeyPlain = !showKeyPlain },
                            modifier = Modifier.testTag("api_toggle_key_visibility")
                        ) {
                            Icon(
                                imageVector = if (showKeyPlain) {
                                    Icons.Filled.VisibilityOff
                                } else {
                                    Icons.Filled.Visibility
                                },
                                contentDescription = if (showKeyPlain) "Hide API key" else "Show API key"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_key_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = baseUrlInput,
                    onValueChange = { baseUrlInput = it },
                    label = { Text("Endpoint URL") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_base_url_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = modelIdInput,
                    onValueChange = { modelIdInput = it },
                    label = { Text("Model / Version ID") },
                    placeholder = { Text(selectedProvider.defaultModelId) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_model_id_input")
                )

                if (apiConfig.apiKey.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Source: ${apiConfig.keySourceLabel} (${apiConfig.maskedKey()})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                apiKeyInput = ""
                                onClearKey()
                            },
                            modifier = Modifier.testTag("api_clear_key_button")
                        ) {
                            Text("Clear Key", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTestConnection(selectedProvider, apiKeyInput, baseUrlInput, modelIdInput)
                    },
                    enabled = connectionTestState !is ConnectionTestUiState.Testing,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("api_test_connection_button")
                ) {
                    if (connectionTestState is ConnectionTestUiState.Testing) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Testing…", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            Icons.Filled.NetworkCheck,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSaveSettings(selectedProvider, apiKeyInput, baseUrlInput, modelIdInput)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("api_save_settings_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Settings", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Connection Test Status Banner
            when (connectionTestState) {
                is ConnectionTestUiState.Success -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    StatusBanner(
                        icon = Icons.Filled.CheckCircle,
                        text = "${connectionTestState.message} · ${connectionTestState.latencyMs}ms",
                        tint = MaterialTheme.colorScheme.tertiary,
                        bg = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
                is ConnectionTestUiState.Warning -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    StatusBanner(
                        icon = Icons.Filled.WarningAmber,
                        text = connectionTestState.message,
                        tint = MaterialTheme.colorScheme.primary,
                        bg = MaterialTheme.colorScheme.primaryContainer
                    )
                }
                is ConnectionTestUiState.Error -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    StatusBanner(
                        icon = Icons.Filled.ErrorOutline,
                        text = connectionTestState.message,
                        tint = MaterialTheme.colorScheme.error,
                        bg = MaterialTheme.colorScheme.errorContainer
                    )
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun StatusBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("api_connection_status_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = tint
            )
        }
    }
}
