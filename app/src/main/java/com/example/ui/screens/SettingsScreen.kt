package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.ai.ApiConfigSnapshot
import com.example.data.ai.FirebaseInitStatus
import com.example.data.ai.TryOnProvider
import com.example.data.ai.VirtualTryOnService
import com.example.data.local.BasePhotoEntity
import com.example.data.model.ConnectionTestUiState
import com.example.data.model.FitPreference
import com.example.data.model.UserPreferences
import com.example.ui.components.ApiSettingsCard
import com.example.ui.state.AtelierViewModel
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    basePhotos: List<BasePhotoEntity>,
    activeBasePhoto: BasePhotoEntity?,
    preferences: UserPreferences,
    apiConfig: ApiConfigSnapshot,
    firebaseStatus: FirebaseInitStatus = FirebaseInitStatus(isInitialized = true),
    connectionTestState: ConnectionTestUiState,
    liveGeminiModels: List<String> = emptyList(),
    isLoadingLiveModels: Boolean = false,
    liveModelsError: String? = null,
    loadProviderConfig: (TryOnProvider) -> ApiConfigSnapshot = { apiConfig },
    storageBytes: Long,
    isOnline: Boolean,
    onAddBasePhoto: () -> Unit,
    onSelectBasePhoto: (BasePhotoEntity) -> Unit,
    onRenameBasePhoto: (BasePhotoEntity, String) -> Unit,
    onDeleteBasePhoto: (BasePhotoEntity) -> Unit,
    onSelectFitPreference: (FitPreference) -> Unit,
    onSelectMaxResolution: (Int) -> Unit,
    onSelectJpegQuality: (Int) -> Unit,
    onToggleWatermark: (Boolean) -> Unit,
    onSaveApiSettings: (TryOnProvider, String, String, String) -> Unit,
    onSaveAndTestApiSettings: (TryOnProvider, String, String, String) -> Unit = onSaveApiSettings,
    onClearApiKey: (TryOnProvider) -> Unit,
    onTestApiConnection: (TryOnProvider, String, String, String) -> Unit,
    onFetchLiveGeminiModels: (String, String) -> Unit = { _, _ -> },
    onClearCache: () -> Unit
) {
    var renamingPhoto by remember { mutableStateOf<BasePhotoEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Photos, fit preferences & image optimization",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Base Photos Manager
        item {
            SectionCard(title = "Saved Base Photos") {
                Text(
                    text = "Stored locally on your device. Tap to set active for Virtual Try-On.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Surface(
                            onClick = onAddBasePhoto,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .width(104.dp)
                                .aspectRatio(0.76f)
                                .testTag("settings_add_base_photo")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Filled.AddAPhoto,
                                    contentDescription = "Add base photo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Add Photo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    items(basePhotos, key = { it.id }) { photo ->
                        val isActive = photo.id == activeBasePhoto?.id
                        Column(
                            modifier = Modifier
                                .width(104.dp)
                                .clickable { onSelectBasePhoto(photo) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.76f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        width = if (isActive) 2.dp else 1.dp,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        shape = RoundedCornerShape(16.dp)
                                    )
                            ) {
                                AsyncImage(
                                    model = File(photo.filePath),
                                    contentDescription = photo.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Active",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteBasePhoto(photo) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .testTag("settings_delete_photo_${photo.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.65f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete photo",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { renamingPhoto = photo },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .testTag("settings_rename_photo_${photo.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.65f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Rename ${photo.label}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = photo.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = AtelierViewModel.formatKb(photo.fileSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Default Fit Guidance
        item {
            SectionCard(title = "Default Fit & Drape Style") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FitPreference.entries.forEach { fit ->
                        val selected = fit == preferences.fitPreference
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFitPreference(fit) },
                            label = { Text(fit.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_fit_${fit.id}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = preferences.fitPreference.promptHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Compression & Performance
        item {
            SectionCard(title = "Image Optimization (OOM Guard)") {
                Text(
                    text = "Max saved image dimension",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(768, 1024, 1280).forEach { size ->
                        val selected = preferences.maxImageSizePx == size
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectMaxResolution(size) },
                            label = { Text("${size}px") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_res_$size")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "JPEG compression quality",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${preferences.jpegQuality}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = preferences.jpegQuality.toFloat(),
                    onValueChange = { onSelectJpegQuality(it.roundToInt()) },
                    valueRange = 60f..95f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("settings_quality_slider")
                )
            }
        }

        // Plug-and-Play API Settings (Encrypted Keystore + Test Connection)
        item {
            ApiSettingsCard(
                apiConfig = apiConfig,
                connectionTestState = connectionTestState,
                liveGeminiModels = liveGeminiModels,
                isLoadingLiveModels = isLoadingLiveModels,
                liveModelsError = liveModelsError,
                loadProviderConfig = loadProviderConfig,
                onSaveSettings = onSaveApiSettings,
                onSaveAndTest = onSaveAndTestApiSettings,
                onClearKey = onClearApiKey,
                onTestConnection = onTestApiConnection,
                onFetchLiveModels = onFetchLiveGeminiModels
            )
        }

        // AI Engine & Status (dynamically reflects active provider)
        item {
            SectionCard(title = "Engine Status") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = if (isOnline) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = when {
                            apiConfig.isFirebaseMissingFallback -> "Demo Fallback · Firebase config missing"
                            apiConfig.isUsingDemoFallback -> "Demo Mode · Works offline locally"
                            isOnline -> "Connected · Ready for ${apiConfig.provider.displayName}"
                            else -> "Offline · Local wardrobe & Demo Preview available"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = when {
                            apiConfig.isUsingDemoFallback -> MaterialTheme.colorScheme.primary
                            isOnline -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.error
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val headline = when {
                            apiConfig.isFirebaseMissingFallback ->
                                "Active engine: Demo Preview fallback (Firebase config missing in this build)."
                            apiConfig.isUsingDemoFallback ->
                                "Active engine: Demo Mode simulation (${apiConfig.provider.displayName} has no API key configured)."
                            apiConfig.provider == TryOnProvider.FIREBASE_AI ->
                                "Active engine: Firebase AI Logic & App Check — project ${firebaseStatus.projectId.ifBlank { "ready" }}."
                            else ->
                                "Active engine: ${apiConfig.provider.displayName} REST (${apiConfig.keySourceLabel})."
                        }
                        val detail = when {
                            apiConfig.isFirebaseMissingFallback ->
                                "Switch to a direct REST API key above or stay in Demo Preview. Include app/google-services.json when building for Firebase AI."
                            apiConfig.isUsingDemoFallback ->
                                "Add a REST API key above or switch to Firebase AI for live photorealistic rendering."
                            apiConfig.provider == TryOnProvider.FIREBASE_AI ->
                                "Try-on model: ${VirtualTryOnService.MODEL_TRY_ON_IMAGE}\nStyling critique: ${VirtualTryOnService.MODEL_PRIMARY_TEXT} (fallback ${VirtualTryOnService.MODEL_FALLBACK_TEXT})"
                            else ->
                                "Endpoint: ${apiConfig.baseUrl}\nModel: ${apiConfig.modelId}"
                        }
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "App version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }

        // Appearance & Branding
        item {
            SectionCard(title = "Branding & Export") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Nasser Outfit watermark",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Add a subtle gold-bordered Nasser Outfit tag on newly saved looks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.includeWatermark,
                        onCheckedChange = onToggleWatermark,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("settings_watermark_switch")
                    )
                }
            }
        }

        // Storage & Privacy
        item {
            SectionCard(title = "Local Storage & Privacy") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Wardrobe & looks on device",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = AtelierViewModel.formatKb(storageBytes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedButton(
                        onClick = onClearCache,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_clear_cache_button")
                    ) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear Cache")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Filled.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Uses the zero-permission Android Photo Picker for gallery selection and scoped MediaStore for exporting looks. No broad storage permissions requested.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    renamingPhoto?.let { photo ->
        var newLabel by remember(photo.id) { mutableStateOf(photo.label) }
        AlertDialog(
            onDismissRequest = { renamingPhoto = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Rename Base Photo", style = MaterialTheme.typography.headlineSmall) },
            text = {
                OutlinedTextField(
                    value = newLabel,
                    onValueChange = { newLabel = it },
                    label = { Text("Photo label") },
                    placeholder = { Text("e.g., Studio Full Body") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_photo_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newLabel.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameBasePhoto(photo, trimmed)
                        }
                        renamingPhoto = null
                    },
                    enabled = newLabel.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_rename_photo_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingPhoto = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
