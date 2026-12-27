package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ai.ApiConfig
import com.example.data.ai.ApiConfigSnapshot
import com.example.data.ai.FirebaseInitStatus
import com.example.data.ai.TryOnProvider
import com.example.data.local.BasePhotoEntity
import com.example.data.local.OutfitPresetEntity
import com.example.data.local.WardrobeItemEntity
import com.example.data.model.ActiveOutfitSelection
import com.example.data.model.StyleNoteUiState
import com.example.data.model.StyleTag
import com.example.data.model.TryOnUiState
import com.example.data.model.WardrobeCategory
import com.example.ui.components.BeforeAfterSlider
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.TryOnShimmerOverlay
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TryOnStudioScreen(
    basePhotos: List<BasePhotoEntity>,
    activeBasePhoto: BasePhotoEntity?,
    wardrobeItems: List<WardrobeItemEntity>,
    selectedOutfit: ActiveOutfitSelection,
    selectedStyleTag: StyleTag = StyleTag.ALL,
    presets: List<OutfitPresetEntity>,
    tryOnState: TryOnUiState,
    styleNoteState: StyleNoteUiState,
    isOnline: Boolean,
    activeEngineLabel: String = "",
    apiConfig: ApiConfigSnapshot = ApiConfig.resolve(null, "", "", ""),
    firebaseStatus: FirebaseInitStatus = FirebaseInitStatus(isInitialized = true),
    onSelectBasePhoto: (BasePhotoEntity) -> Unit,
    onSelectStyleTag: (StyleTag) -> Unit = {},
    onSwitchProvider: (TryOnProvider) -> Unit = {},
    onSwitchToRestProvider: () -> Unit = {},
    onOpenApiSettings: () -> Unit = {},
    onAddBasePhotoClick: () -> Unit,
    onAddWardrobeItemClick: (WardrobeCategory) -> Unit,
    onToggleItem: (WardrobeItemEntity) -> Unit,
    onRemoveSelectedItem: (WardrobeItemEntity) -> Unit,
    onClearSlot: (WardrobeCategory) -> Unit,
    onRandomize: () -> Unit,
    onGenerateTryOn: () -> Unit,
    onPreviewDemo: () -> Unit = {},
    onResetTryOn: () -> Unit,
    onRequestStyleNote: () -> Unit,
    onSaveLook: () -> Unit,
    onExportLook: (filePath: String, title: String) -> Unit,
    onShareLook: (filePath: String, title: String) -> Unit,
    onSavePreset: (String) -> Unit,
    onApplyPreset: (OutfitPresetEntity) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var pickingCategory by remember { mutableStateOf<WardrobeCategory?>(null) }
    var showPhotoSwitcher by remember { mutableStateOf(false) }
    var showEngineSwitcher by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var firebaseNoticeDismissed by remember { mutableStateOf(false) }

    val isGenerating = tryOnState is TryOnUiState.Loading
    val ctaScale by animateFloatAsState(
        targetValue = if (isGenerating) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "generate_pill_scale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Non-blocking status notices above the preview canvas (never obstructs the portrait)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(visible = !isOnline) {
                    OfflineStatusBanner()
                }

                AnimatedVisibility(
                    visible = apiConfig.isFirebaseMissingFallback && !firebaseNoticeDismissed && tryOnState !is TryOnUiState.Error
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_firebase_notice_banner")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Demo Preview Fallback Active",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { firebaseNoticeDismissed = true },
                                    modifier = Modifier.testTag("studio_dismiss_firebase_notice")
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Dismiss notice",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Firebase AI isn't configured in this build. You can preview looks locally or switch to a REST API key.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = { showEngineSwitcher = true },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("studio_notice_switch_engine")
                                ) {
                                    Text("Switch Engine", color = MaterialTheme.colorScheme.primary)
                                }
                                TextButton(
                                    onClick = onOpenApiSettings,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("studio_notice_open_settings")
                                ) {
                                    Text("API Settings", color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = tryOnState is TryOnUiState.Error) {
                    val errorState = tryOnState as? TryOnUiState.Error
                    if (errorState != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_non_blocking_error_banner")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (errorState.isOffline) "Connection Needed" else "Try-On Error",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = onResetTryOn,
                                        modifier = Modifier.testTag("studio_dismiss_error_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Dismiss error",
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = errorState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.92f)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onGenerateTryOn()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("studio_retry_button")
                                    ) {
                                        Text("Retry")
                                    }
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPreviewDemo()
                                        },
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("studio_demo_preview_fallback_button")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        ) {
                                            Text(
                                                text = "Demo Preview",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = onOpenApiSettings,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("studio_error_api_settings_button")
                                    ) {
                                        Text("Settings", color = MaterialTheme.colorScheme.onErrorContainer)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-bleed vertical preview canvas with floating glassmorphic controls
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .aspectRatio(3f / 4.25f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            ) {
                when {
                    activeBasePhoto == null -> {
                        EditorialEmptyState(
                            icon = Icons.Filled.AddAPhoto,
                            title = "Add Your Base Photo",
                            subtitle = "Capture a full-body photo or pick one from your Gallery to start trying on looks.",
                            actionLabel = "Add Photo",
                            onAction = onAddBasePhotoClick,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    tryOnState is TryOnUiState.Success -> {
                        BeforeAfterSlider(
                            beforeFilePath = tryOnState.basePhoto.filePath,
                            afterBitmap = tryOnState.resultBitmap,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (tryOnState.isDemoPreview) {
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showEngineSwitcher = true
                                },
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 74.dp)
                                    .height(48.dp)
                                    .testTag("studio_demo_badge_switch_engine")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Text(
                                        text = "DEMO MODE PREVIEW",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Icon(
                                        Icons.Filled.ExpandMore,
                                        contentDescription = "Switch Try-On engine",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        AsyncImage(
                            model = File(activeBasePhoto.filePath),
                            contentDescription = activeBasePhoto.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Subtle top & bottom gradient scrims for crisp glass control legibility
                if (activeBasePhoto != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.52f), Color.Transparent)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                )
                            )
                    )
                }

                // Floating top glassmorphic bar: Brand / Photo Switcher + Quick Save / Share / Reset
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showPhotoSwitcher = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = GlassSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("studio_photo_switcher")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 6.dp, end = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (activeBasePhoto != null) {
                                AsyncImage(
                                    model = File(activeBasePhoto.filePath),
                                    contentDescription = activeBasePhoto.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.AddAPhoto,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "NASSER OUTFIT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = activeBasePhoto?.label ?: "Add Photo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Right quick Save / Share / Reset glass pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (tryOnState is TryOnUiState.Success) {
                            val title = tryOnState.styleNote?.title ?: "Nasser Outfit Look"
                            GlassIconCircle(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSaveLook()
                                },
                                contentDescription = "Save look",
                                testTag = "studio_save_look_button",
                                tint = if (tryOnState.savedLookId != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                                icon = if (tryOnState.savedLookId != null) {
                                    Icons.Filled.Bookmark
                                } else {
                                    Icons.Filled.BookmarkBorder
                                }
                            )
                            GlassIconCircle(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onExportLook(tryOnState.resultTempPath, title)
                                },
                                contentDescription = "Download to Gallery",
                                testTag = "studio_export_gallery_button",
                                icon = Icons.Filled.Download
                            )
                            GlassIconCircle(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onShareLook(tryOnState.resultTempPath, title)
                                },
                                contentDescription = "Share look",
                                testTag = "studio_share_look_button",
                                icon = Icons.Filled.Share
                            )
                        } else if (activeBasePhoto != null) {
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showEngineSwitcher = true
                                },
                                color = GlassSurface,
                                border = BorderStroke(1.dp, GlassBorder),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("studio_engine_switcher_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(start = 14.dp, end = 10.dp)
                                ) {
                                    Text(
                                        text = activeEngineLabel.ifBlank {
                                            if (activeBasePhoto.isSample) "SAMPLE" else "BASE"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        Icons.Filled.ExpandMore,
                                        contentDescription = "Switch Try-On engine",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Shimmer Skeleton Loading Overlay
                if (tryOnState is TryOnUiState.Loading) {
                    TryOnShimmerOverlay(
                        statusMessage = tryOnState.stepMessage,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Floating bottom action pill row: Randomize + "Generate Look" CTA + Reset
                if (activeBasePhoto != null && tryOnState !is TryOnUiState.Loading) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Randomize glass pill
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRandomize()
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = GlassSurface,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("studio_randomize_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Shuffle,
                                    contentDescription = "Randomize outfit",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Randomize",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }

                        // Primary floating "Generate Look" Champagne Gold pill
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onGenerateTryOn()
                            },
                            enabled = !selectedOutfit.isEmpty,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = GlassSurface,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .scale(ctaScale)
                                .testTag("studio_generate_try_on_button")
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (tryOnState is TryOnUiState.Success) {
                                    "Regenerate"
                                } else {
                                    "Generate Look"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }

                        if (tryOnState is TryOnUiState.Success) {
                            GlassIconCircle(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onResetTryOn()
                                },
                                contentDescription = "Reset to original photo",
                                testTag = "studio_reset_result_button",
                                icon = Icons.Filled.Refresh
                            )
                        }
                    }
                }
            }
        }

        // Compact horizontal scrollable selected-items strip with "X" remove buttons
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedOutfit.isEmpty) {
                            "Build Your Look"
                        } else {
                            "Selected Pieces (${selectedOutfit.count})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selectedOutfit.count >= 2) {
                            TextButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onClearSlot(WardrobeCategory.ALL)
                                },
                                modifier = Modifier.testTag("studio_clear_all_button")
                            ) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = { showSavePresetDialog = true },
                            enabled = !selectedOutfit.isEmpty,
                            modifier = Modifier.testTag("studio_save_preset_button")
                        ) {
                            Icon(
                                Icons.Outlined.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save Preset", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Active selected items with clean "X" removal control
                    items(selectedOutfit.selectedItems, key = { "sel_${it.id}" }) { item ->
                        SelectedPieceChip(
                            item = item,
                            onTap = {
                                pickingCategory = WardrobeCategory.fromId(item.category)
                            },
                            onRemove = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRemoveSelectedItem(item)
                            }
                        )
                    }

                    // Compact "+" slot pills for quick adding across categories
                    val slotOrder = listOf(
                        WardrobeCategory.TOPS,
                        WardrobeCategory.BOTTOMS,
                        WardrobeCategory.OUTFITS,
                        WardrobeCategory.SHOES,
                        WardrobeCategory.ACCESSORIES
                    )
                    items(slotOrder, key = { "slot_${it.id}" }) { category ->
                        val isFilled = when (category) {
                            WardrobeCategory.TOPS -> selectedOutfit.top != null
                            WardrobeCategory.BOTTOMS -> selectedOutfit.bottom != null
                            WardrobeCategory.OUTFITS -> selectedOutfit.outfit != null
                            WardrobeCategory.SHOES -> selectedOutfit.shoes != null
                            WardrobeCategory.ACCESSORIES -> false // Always allow adding more accessories
                            WardrobeCategory.ALL -> false
                        }
                        if (!isFilled) {
                            AddSlotChip(
                                category = category,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    pickingCategory = category
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Compact style filter strip for style-aware picking & Randomize
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(StyleTag.entries, key = { "studio_style_${it.id}" }) { tag ->
                        val selected = tag == selectedStyleTag
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectStyleTag(tag)
                            },
                            label = {
                                Text(
                                    text = tag.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outline,
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_style_chip_${tag.id}")
                        )
                    }
                }
            }
        }

        // AI Stylist Note Card
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                StyleNoteCard(
                    styleNoteState = styleNoteState,
                    enabled = !selectedOutfit.isEmpty,
                    onRequestNote = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRequestStyleNote()
                    }
                )
            }
        }

        // Quick Presets Strip
        if (presets.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = "Quick Presets",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(presets, key = { it.id }) { preset ->
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onApplyPreset(preset)
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("studio_preset_${preset.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Checkroom,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Category Outfit Picker Sheet
    pickingCategory?.let { category ->
        val allCategoryItems = wardrobeItems.filter {
            WardrobeCategory.fromId(it.category) == category
        }
        val matchingStyleItems = if (selectedStyleTag == StyleTag.ALL) {
            allCategoryItems
        } else {
            allCategoryItems.filter { StyleTag.fromId(it.styleTag) == selectedStyleTag }
        }
        val showingFallback = selectedStyleTag != StyleTag.ALL && matchingStyleItems.isEmpty() && allCategoryItems.isNotEmpty()
        val categoryItems = if (showingFallback) allCategoryItems else matchingStyleItems
        val activeIds = selectedOutfit.selectedItems.map { it.id }.toSet()

        ModalBottomSheet(
            onDismissRequest = { pickingCategory = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(category.label, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = when {
                                showingFallback -> "No ${selectedStyleTag.label} pieces here — showing all ${category.label.lowercase()}"
                                selectedStyleTag != StyleTag.ALL -> "${selectedStyleTag.label} · ${if (category.isMultiSelect) "select one or more" else "tap to wear or swap"}"
                                category.isMultiSelect -> "Select one or more pieces"
                                else -> "Tap to wear or swap"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        if (allCategoryItems.any { it.id in activeIds }) {
                            TextButton(onClick = { onClearSlot(category) }) {
                                Text("Clear")
                            }
                        }
                        TextButton(
                            onClick = {
                                val target = category
                                pickingCategory = null
                                onAddWardrobeItemClick(target)
                            }
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (categoryItems.isEmpty()) {
                    EditorialEmptyState(
                        icon = Icons.Filled.Checkroom,
                        title = "No ${category.label} Yet",
                        subtitle = "Add a photo from Camera or Gallery to populate ${category.label.lowercase()}.",
                        actionLabel = "Add ${category.shortLabel}",
                        onAction = {
                            val target = category
                            pickingCategory = null
                            onAddWardrobeItemClick(target)
                        }
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.height(300.dp)
                    ) {
                        items(categoryItems, key = { it.id }) { item ->
                            val isSelected = item.id in activeIds
                            val styleLabel = StyleTag.fromId(item.styleTag).label
                            val metaLine = if (item.subType.isNotBlank()) item.subType else styleLabel
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleItem(item)
                                        if (!category.isMultiSelect) pickingCategory = null
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.82f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    AsyncImage(
                                        model = File(item.filePath),
                                        contentDescription = item.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Base Photo Switcher Sheet
    if (showPhotoSwitcher) {
        ModalBottomSheet(
            onDismissRequest = { showPhotoSwitcher = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Switch Base Photo", style = MaterialTheme.typography.headlineSmall)
                    TextButton(
                        onClick = {
                            showPhotoSwitcher = false
                            onAddBasePhotoClick()
                        }
                    ) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add New")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(basePhotos, key = { it.id }) { photo ->
                        val active = photo.id == activeBasePhoto?.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(104.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectBasePhoto(photo)
                                    showPhotoSwitcher = false
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.76f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        width = if (active) 2.dp else 1.dp,
                                        color = if (active) {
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
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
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
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = photo.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // Save Preset Dialog
    if (showSavePresetDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Save Outfit Preset", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column {
                    Text(
                        text = selectedOutfit.summaryLabel(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = presetName,
                        onValueChange = { presetName = it },
                        label = { Text("Preset name") },
                        placeholder = { Text("e.g., Evening Minimal") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePreset(presetName.ifBlank { "Saved Outfit" })
                        showSavePresetDialog = false
                    },
                    modifier = Modifier.testTag("confirm_save_preset_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 3-Mode Try-On Engine Switcher Sheet (Firebase AI / REST API Key / Demo Preview)
    if (showEngineSwitcher) {
        ModalBottomSheet(
            onDismissRequest = { showEngineSwitcher = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Try-On Engine",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Switch modes anytime without losing your saved API key or wardrobe.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                EngineOptionCard(
                    icon = Icons.Filled.AutoAwesome,
                    title = "Firebase AI",
                    subtitle = if (firebaseStatus.isInitialized) {
                        "Keyless Gemini via App Check · Project ${firebaseStatus.projectId.ifBlank { "ready" }}"
                    } else {
                        "Config missing in this build (falls back cleanly to Demo Preview)"
                    },
                    selected = apiConfig.provider == TryOnProvider.FIREBASE_AI,
                    badge = if (firebaseStatus.isInitialized) "READY" else "FALLBACK",
                    testTag = "engine_option_firebase_ai",
                    onClick = {
                        onSwitchProvider(TryOnProvider.FIREBASE_AI)
                        showEngineSwitcher = false
                    }
                )

                EngineOptionCard(
                    icon = Icons.Filled.Key,
                    title = "Google Gemini API (Direct)",
                    subtitle = if (apiConfig.provider == TryOnProvider.GEMINI_API && apiConfig.hasValidRestKey) {
                        "Model: ${apiConfig.modelId} · Encrypted key (${apiConfig.maskedKey()})"
                    } else {
                        "Paste your AI Studio key directly — no proxy needed"
                    },
                    selected = apiConfig.provider == TryOnProvider.GEMINI_API,
                    badge = "NO PROXY",
                    testTag = "engine_option_gemini_api",
                    onClick = {
                        showEngineSwitcher = false
                        onSwitchProvider(TryOnProvider.GEMINI_API)
                        if (apiConfig.provider != TryOnProvider.GEMINI_API || !apiConfig.hasValidRestKey) {
                            onOpenApiSettings()
                        }
                    }
                )

                EngineOptionCard(
                    icon = Icons.Filled.Key,
                    title = "Other REST / Proxy API",
                    subtitle = if (apiConfig.hasValidRestKey && apiConfig.provider != TryOnProvider.GEMINI_API) {
                        "${if (apiConfig.provider.requiresApiKey) apiConfig.provider.displayName else "Saved provider"} · Encrypted key (${apiConfig.maskedKey()})"
                    } else {
                        "FASHN, fal.ai, Replicate, or custom JSON/base64 proxy"
                    },
                    selected = apiConfig.provider.requiresApiKey && apiConfig.provider != TryOnProvider.GEMINI_API,
                    badge = if (apiConfig.hasValidRestKey && apiConfig.provider != TryOnProvider.GEMINI_API) "ENCRYPTED" else "SETUP",
                    testTag = "engine_option_rest_api",
                    onClick = {
                        showEngineSwitcher = false
                        if (apiConfig.hasValidRestKey && apiConfig.provider != TryOnProvider.GEMINI_API) {
                            onSwitchToRestProvider()
                        } else {
                            onSwitchToRestProvider()
                            onOpenApiSettings()
                        }
                    }
                )

                EngineOptionCard(
                    icon = Icons.Filled.PlayCircleOutline,
                    title = "Demo Preview Mode",
                    subtitle = "Instant offline preview simulation — no Firebase or API key required",
                    selected = apiConfig.provider == TryOnProvider.DEMO_MODE,
                    badge = "OFFLINE",
                    testTag = "engine_option_demo_mode",
                    onClick = {
                        onSwitchProvider(TryOnProvider.DEMO_MODE)
                        showEngineSwitcher = false
                    }
                )

                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = {
                        showEngineSwitcher = false
                        onOpenApiSettings()
                    },
                    modifier = Modifier
                        .align(Alignment.End)
                        .height(48.dp)
                        .testTag("engine_sheet_open_settings")
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Configure API Settings")
                }
            }
        }
    }
}

@Composable
private fun EngineOptionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    badge: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = "Selected engine",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun GlassIconCircle(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = Color.White
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = GlassSurface,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SelectedPieceChip(
    item: WardrobeItemEntity,
    onTap: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        modifier = Modifier
            .height(58.dp)
            .clickable(onClick = onTap)
            .testTag("selected_chip_${item.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp, end = 2.dp)
        ) {
            AsyncImage(
                model = File(item.filePath),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.padding(end = 2.dp)) {
                Text(
                    text = WardrobeCategory.fromId(item.category).shortLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(84.dp)
                )
            }
            // Dedicated 48dp touch-target "X" remove button
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_chip_${item.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove ${item.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddSlotChip(
    category: WardrobeCategory,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .height(58.dp)
            .testTag("outfit_slot_${category.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add ${category.shortLabel}",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = category.shortLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StyleNoteCard(
    styleNoteState: StyleNoteUiState,
    enabled: Boolean,
    onRequestNote: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        when (styleNoteState) {
            is StyleNoteUiState.Ready -> {
                val note = styleNoteState.note
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI STYLIST NOTE · ${note.occasion.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${note.harmonyScore}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = note.stylingNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is StyleNoteUiState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Curating styling notes & color harmony…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is StyleNoteUiState.Error -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = styleNoteState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRequestNote) {
                        Text("Retry")
                    }
                }
            }

            is StyleNoteUiState.Idle -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = enabled, onClick = onRequestNote)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("studio_style_notes_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "AI Style Notes",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (enabled) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = "Get look name, occasion & color harmony score",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
