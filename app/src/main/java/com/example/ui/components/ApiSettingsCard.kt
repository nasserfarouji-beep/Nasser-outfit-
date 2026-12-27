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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiModelCatalog
import com.example.data.ai.AiModelPreset
import com.example.data.ai.ApiConfigSnapshot
import com.example.data.ai.TryOnProvider
import com.example.data.model.ConnectionTestUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApiSettingsCard(
    apiConfig: ApiConfigSnapshot,
    connectionTestState: ConnectionTestUiState,
    liveGeminiModels: List<String> = emptyList(),
    isLoadingLiveModels: Boolean = false,
    liveModelsError: String? = null,
    loadProviderConfig: (TryOnProvider) -> ApiConfigSnapshot = { apiConfig },
    onSaveSettings: (provider: TryOnProvider, apiKey: String, baseUrl: String, modelId: String) -> Unit,
    onSaveAndTest: (provider: TryOnProvider, apiKey: String, baseUrl: String, modelId: String) -> Unit = onSaveSettings,
    onClearKey: (provider: TryOnProvider) -> Unit,
    onTestConnection: (provider: TryOnProvider, apiKey: String, baseUrl: String, modelId: String) -> Unit,
    onFetchLiveModels: (apiKey: String, baseUrl: String) -> Unit = { _, _ -> }
) {
    val haptic = LocalHapticFeedback.current
    var selectedProvider by remember(apiConfig.provider) { mutableStateOf(apiConfig.provider) }
    var apiKeyInput by remember(apiConfig.provider, apiConfig.apiKey) { mutableStateOf(apiConfig.apiKey) }
    var baseUrlInput by remember(apiConfig.provider, apiConfig.baseUrl) { mutableStateOf(apiConfig.baseUrl) }
    var modelIdInput by remember(apiConfig.provider, apiConfig.modelId) { mutableStateOf(apiConfig.modelId) }
    var showKeyPlain by remember { mutableStateOf(false) }

    val selectedProviderSaved = remember(selectedProvider, apiConfig) {
        if (selectedProvider == apiConfig.provider) apiConfig else loadProviderConfig(selectedProvider)
    }
    val hasUnsavedChanges = selectedProvider != apiConfig.provider ||
        apiKeyInput.trim() != selectedProviderSaved.apiKey.trim() ||
        baseUrlInput.trim() != selectedProviderSaved.baseUrl.trim() ||
        modelIdInput.trim() != selectedProviderSaved.modelId.trim()

    fun selectProviderWithSavedCreds(provider: TryOnProvider) {
        val saved = if (provider == apiConfig.provider) apiConfig else loadProviderConfig(provider)
        selectedProvider = provider
        apiKeyInput = saved.apiKey
        baseUrlInput = saved.baseUrl.ifBlank { provider.defaultBaseUrl }
        modelIdInput = saved.modelId.ifBlank { provider.defaultModelId }
        showKeyPlain = false
    }

    fun applyModelPreset(preset: AiModelPreset) {
        val saved = if (preset.provider == selectedProvider) {
            ApiConfigSnapshot(
                provider = selectedProvider,
                apiKey = apiKeyInput,
                baseUrl = baseUrlInput,
                modelId = modelIdInput,
                keySourceLabel = selectedProviderSaved.keySourceLabel,
                firebaseAvailable = apiConfig.firebaseAvailable
            )
        } else {
            loadProviderConfig(preset.provider)
        }
        selectedProvider = preset.provider
        apiKeyInput = saved.apiKey
        baseUrlInput = preset.resolvedEndpoint
        modelIdInput = preset.modelId
        showKeyPlain = false
    }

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
                        text = "API & Models",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val pillText = when {
                    hasUnsavedChanges -> "UNSAVED"
                    apiConfig.isUsingDemoFallback -> "DEMO FALLBACK"
                    apiConfig.provider == TryOnProvider.FIREBASE_AI -> "KEYLESS"
                    apiConfig.provider == TryOnProvider.GEMINI_API -> "GEMINI LIVE"
                    else -> "ENCRYPTED"
                }
                Surface(
                    color = when {
                        hasUnsavedChanges -> MaterialTheme.colorScheme.primaryContainer
                        apiConfig.isUsingDemoFallback -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = pillText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (apiConfig.isUsingDemoFallback && !hasUnsavedChanges) {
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
                text = "Tap any model below to auto-fill its endpoint, paste your API key (AES-256 encrypted locally), then tap Save & Test.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 1. All supported / free / open-weights models catalog
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "All Available Models (${AiModelCatalog.presets.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("api_models_catalog_row")
            ) {
                items(AiModelCatalog.presets, key = { it.id }) { preset ->
                    val isSelected = selectedProvider == preset.provider &&
                        modelIdInput.trim().equals(preset.modelId, ignoreCase = true)
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            applyModelPreset(preset)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        ),
                        modifier = Modifier
                            .width(196.dp)
                            .testTag("model_preset_${preset.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = preset.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = preset.modelId,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(10.dp))

            // 2. Provider selector chips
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
                            selectProviderWithSavedCreds(provider)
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
                    "Firebase config (google-services.json) is missing in this build — switch to Gemini API or another REST key above, or use Demo Mode."
                } else {
                    selectedProvider.description
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
            )

            if (selectedProvider.requiresApiKey) {
                if (selectedProvider.apiKeyHelpUrl.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Get your API key at: ${selectedProvider.apiKeyHelpUrl}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("${selectedProvider.displayName} API Key") },
                    placeholder = {
                        Text(
                            if (selectedProvider == TryOnProvider.GEMINI_API) {
                                "Paste AIza… key (works directly, no proxy)"
                            } else {
                                "Paste API key (stored encrypted locally)"
                            }
                        )
                    },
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
                    placeholder = { Text(selectedProvider.defaultBaseUrl) },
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

                // Live Gemini models fetcher — shows every model returned by Google for the user's key
                if (selectedProvider == TryOnProvider.GEMINI_API) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (liveGeminiModels.isEmpty()) {
                                "Live models from your key"
                            } else {
                                "Live models (${liveGeminiModels.size})"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { onFetchLiveModels(apiKeyInput, baseUrlInput) },
                            enabled = !isLoadingLiveModels && apiKeyInput.trim().isNotBlank(),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("api_fetch_live_models_button")
                        ) {
                            if (isLoadingLiveModels) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Loading…")
                            } else {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Load Live Models")
                            }
                        }
                    }

                    liveModelsError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (liveGeminiModels.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(liveGeminiModels, key = { it }) { liveModel ->
                                val selected = modelIdInput.trim() == liveModel
                                FilterChip(
                                    selected = selected,
                                    onClick = { modelIdInput = liveModel },
                                    label = { Text(liveModel, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                }

                if (selectedProviderSaved.apiKey.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Saved: ${selectedProviderSaved.maskedKey()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                apiKeyInput = ""
                                onClearKey(selectedProvider)
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("api_clear_key_button")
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
                        onSaveAndTest(selectedProvider, apiKeyInput, baseUrlInput, modelIdInput)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .testTag("api_save_settings_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save & Test", style = MaterialTheme.typography.labelLarge)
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
