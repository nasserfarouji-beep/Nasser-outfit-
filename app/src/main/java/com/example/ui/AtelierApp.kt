package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import android.graphics.Bitmap
import com.example.data.model.CaptureTarget
import com.example.data.model.FramingMode
import com.example.data.model.StyleTag
import com.example.data.model.WardrobeCategory
import com.example.data.web.BulkImportMatcher
import com.example.data.web.WebImageImporter
import com.example.ui.components.AddBasePhotoSheet
import com.example.ui.components.AddWardrobeItemSheet
import com.example.ui.components.CameraCaptureModal
import com.example.ui.components.CameraPermissionDeniedDialog
import com.example.ui.components.ImportFromInternetSheet
import com.example.ui.components.PhotoSourceBottomSheet
import com.example.ui.screens.SavedLooksScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TryOnStudioScreen
import com.example.ui.screens.WardrobeScreen
import com.example.ui.state.AtelierViewModel
import java.io.File

private enum class AtelierRoute(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    STUDIO("studio", "Studio", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    WARDROBE("wardrobe", "Wardrobe", Icons.Filled.Checkroom, Icons.Outlined.Checkroom),
    SAVED("saved", "Saved", Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

private data class PendingMedia(
    val target: CaptureTarget,
    val category: WardrobeCategory,
    val uri: Uri? = null,
    val file: File? = null,
    val bitmap: Bitmap? = null,
    val drawableRes: Int? = null,
    val initialName: String = "",
    val initialSubType: String = "",
    val initialStyleTag: StyleTag = StyleTag.CASUAL,
    val initialColor: String = "",
    val initialBrand: String = "",
    val sourceNotes: String = "",
    val sourceHint: String? = null
)

@Composable
fun AtelierApp(viewModel: AtelierViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AtelierRoute.STUDIO.route
    val snackbarHostState = remember { SnackbarHostState() }

    val basePhotos by viewModel.basePhotos.collectAsStateWithLifecycle()
    val activeBasePhoto by viewModel.activeBasePhoto.collectAsStateWithLifecycle()
    val wardrobeItems by viewModel.wardrobeItems.collectAsStateWithLifecycle()
    val selectedOutfit by viewModel.selectedOutfit.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedStyleTag by viewModel.selectedStyleTag.collectAsStateWithLifecycle()
    val wardrobeSearch by viewModel.wardrobeSearch.collectAsStateWithLifecycle()
    val savedLooks by viewModel.savedLooks.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val tryOnState by viewModel.tryOnState.collectAsStateWithLifecycle()
    val styleNoteState by viewModel.styleNoteState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val storageBytes by viewModel.storageBytes.collectAsStateWithLifecycle()
    val apiConfig by viewModel.apiConfig.collectAsStateWithLifecycle()
    val firebaseStatus by viewModel.firebaseStatus.collectAsStateWithLifecycle()
    val connectionTestState by viewModel.connectionTestState.collectAsStateWithLifecycle()
    val webSearchConfig by viewModel.webSearchConfig.collectAsStateWithLifecycle()
    val urlPreviewState by viewModel.urlPreviewState.collectAsStateWithLifecycle()
    val webSearchResults by viewModel.webSearchResults.collectAsStateWithLifecycle()
    val isSearchingWeb by viewModel.isSearchingWeb.collectAsStateWithLifecycle()
    val webSearchIsFallback by viewModel.webSearchIsFallback.collectAsStateWithLifecycle()
    val webSearchProviderLabel by viewModel.webSearchProviderLabel.collectAsStateWithLifecycle()
    val webSearchNotice by viewModel.webSearchNotice.collectAsStateWithLifecycle()
    val downloadingWebItemId by viewModel.downloadingWebItemId.collectAsStateWithLifecycle()
    val bulkImportState by viewModel.bulkImportState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }
    LaunchedEffect(Unit) {
        viewModel.tryOnErrorEvents.collect { errorMessage ->
            val result = snackbarHostState.showSnackbar(
                message = errorMessage,
                actionLabel = "Retry",
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.generateTryOn()
            }
        }
    }

    // Source picker & camera states
    var sourceSheetTarget by remember { mutableStateOf<Pair<CaptureTarget, WardrobeCategory>?>(null) }
    var activeCameraSession by remember { mutableStateOf<Pair<CaptureTarget, WardrobeCategory>?>(null) }
    var showCameraDeniedDialog by remember { mutableStateOf(false) }
    var pendingCaptureRequest by remember { mutableStateOf<Pair<CaptureTarget, WardrobeCategory>?>(null) }
    var pendingMedia by remember { mutableStateOf<PendingMedia?>(null) }
    var importInternetCategory by remember { mutableStateOf<WardrobeCategory?>(null) }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    var activePickerRequest by remember { mutableStateOf<Pair<CaptureTarget, WardrobeCategory>?>(null) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val req = activePickerRequest
        activePickerRequest = null
        if (uri != null && req != null) {
            pendingMedia = PendingMedia(
                target = req.first,
                category = req.second,
                uri = uri
            )
        }
    }

    // CAMERA runtime permission launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val req = pendingCaptureRequest
        pendingCaptureRequest = null
        if (granted && req != null) {
            activeCameraSession = req
        } else {
            showCameraDeniedDialog = true
        }
    }

    fun launchCameraFlow(target: CaptureTarget, category: WardrobeCategory) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            activeCameraSession = target to category
        } else {
            pendingCaptureRequest = target to category
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGalleryPicker(target: CaptureTarget, category: WardrobeCategory) {
        activePickerRequest = target to category
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun shareImage(filePath: String, title: String) {
        val intent = viewModel.buildShareIntent(filePath, title)
        if (intent != null) {
            runCatching {
                context.startActivity(Intent.createChooser(intent, "Share Look"))
            }.onFailure {
                viewModel.emitMessage("Could not open Share Sheet.")
            }
        } else {
            viewModel.emitMessage("Image file unavailable for sharing.")
        }
    }

    fun navigateTo(route: AtelierRoute) {
        navController.navigate(route.route) {
            popUpTo(AtelierRoute.STUDIO.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpandedScreen = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isExpandedScreen) {
                    Column(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline,
                            thickness = 0.6.dp
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            AtelierRoute.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        navigateTo(dest)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpandedScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        AtelierRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AtelierRoute.STUDIO.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                    ) {
                        composable(AtelierRoute.STUDIO.route) {
                            TryOnStudioScreen(
                                basePhotos = basePhotos,
                                activeBasePhoto = activeBasePhoto,
                                wardrobeItems = wardrobeItems,
                                selectedOutfit = selectedOutfit,
                                selectedStyleTag = selectedStyleTag,
                                presets = presets,
                                tryOnState = tryOnState,
                                styleNoteState = styleNoteState,
                                isOnline = isOnline,
                                activeEngineLabel = when {
                                    apiConfig.isFirebaseMissingFallback -> "DEMO FALLBACK"
                                    apiConfig.isUsingDemoFallback -> "DEMO MODE"
                                    else -> apiConfig.provider.displayName.uppercase()
                                },
                                apiConfig = apiConfig,
                                firebaseStatus = firebaseStatus,
                                onSelectBasePhoto = viewModel::selectBasePhoto,
                                onSelectStyleTag = viewModel::selectStyleTag,
                                onSwitchProvider = viewModel::switchTryOnProvider,
                                onSwitchToRestProvider = viewModel::switchToRestProvider,
                                onOpenApiSettings = { navigateTo(AtelierRoute.SETTINGS) },
                                onAddBasePhotoClick = {
                                    sourceSheetTarget = CaptureTarget.BASE_PHOTO to WardrobeCategory.ALL
                                },
                                onAddWardrobeItemClick = { category ->
                                    sourceSheetTarget = CaptureTarget.WARDROBE_ITEM to category
                                },
                                onToggleItem = viewModel::toggleWardrobeItem,
                                onRemoveSelectedItem = viewModel::removeSelectedItem,
                                onClearSlot = viewModel::clearOutfitSlot,
                                onRandomize = { viewModel.randomizeOutfit() },
                                onGenerateTryOn = viewModel::generateTryOn,
                                onPreviewDemo = viewModel::previewInDemoMode,
                                onResetTryOn = viewModel::clearTryOnResult,
                                onRequestStyleNote = { viewModel.requestStyleNote() },
                                onSaveLook = viewModel::saveCurrentLook,
                                onExportLook = viewModel::exportLookToGallery,
                                onShareLook = ::shareImage,
                                onSavePreset = viewModel::saveCurrentPreset,
                                onApplyPreset = viewModel::applyPreset
                            )
                        }

                        composable(AtelierRoute.WARDROBE.route) {
                            val combinedCatalogPool = remember(webSearchResults) {
                                (webSearchResults + WebImageImporter.CURATED_FALLBACK_ITEMS)
                                    .distinctBy { BulkImportMatcher.sourceKeyFor(it) }
                            }
                            WardrobeScreen(
                                items = wardrobeItems,
                                selectedCategory = selectedCategory,
                                selectedStyleTag = selectedStyleTag,
                                searchQuery = wardrobeSearch,
                                selectedOutfit = selectedOutfit,
                                availableCatalogItems = combinedCatalogPool,
                                bulkImportState = bulkImportState,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectStyleTag = viewModel::selectStyleTag,
                                onSearchChange = viewModel::updateWardrobeSearch,
                                onAddItemClick = { category ->
                                    sourceSheetTarget = CaptureTarget.WARDROBE_ITEM to category
                                },
                                onDownloadAllSection = { batch, label, cat, style ->
                                    viewModel.startBulkImport(
                                        items = batch,
                                        sectionLabel = label,
                                        fallbackCategory = cat,
                                        fallbackStyleTag = style
                                    )
                                },
                                onCancelBulkImport = viewModel::cancelBulkImport,
                                onDismissBulkSummary = viewModel::dismissBulkImportSummary,
                                onToggleItemForTryOn = { item ->
                                    viewModel.toggleWardrobeItem(item)
                                },
                                onDeleteItem = viewModel::deleteWardrobeItem
                            )
                        }

                        composable(AtelierRoute.SAVED.route) {
                            SavedLooksScreen(
                                savedLooks = savedLooks,
                                presets = presets,
                                wardrobeItems = wardrobeItems,
                                onExportLook = viewModel::exportLookToGallery,
                                onShareLook = ::shareImage,
                                onDeleteLook = viewModel::deleteSavedLook,
                                onApplyPreset = viewModel::applyPreset,
                                onDeletePreset = viewModel::deletePreset,
                                onNavigateToStudio = { navigateTo(AtelierRoute.STUDIO) }
                            )
                        }

                        composable(AtelierRoute.SETTINGS.route) {
                            SettingsScreen(
                                basePhotos = basePhotos,
                                activeBasePhoto = activeBasePhoto,
                                preferences = preferences,
                                apiConfig = apiConfig,
                                firebaseStatus = firebaseStatus,
                                connectionTestState = connectionTestState,
                                storageBytes = storageBytes,
                                isOnline = isOnline,
                                onAddBasePhoto = {
                                    sourceSheetTarget = CaptureTarget.BASE_PHOTO to WardrobeCategory.ALL
                                },
                                onSelectBasePhoto = viewModel::selectBasePhoto,
                                onRenameBasePhoto = viewModel::renameBasePhoto,
                                onDeleteBasePhoto = viewModel::deleteBasePhoto,
                                onSelectFitPreference = viewModel::setFitPreference,
                                onSelectMaxResolution = viewModel::setMaxImageSize,
                                onSelectJpegQuality = viewModel::setJpegQuality,
                                onToggleWatermark = viewModel::setIncludeWatermark,
                                onSaveApiSettings = viewModel::saveApiSettings,
                                onClearApiKey = viewModel::clearApiKey,
                                onTestApiConnection = viewModel::testApiConnection,
                                onClearCache = viewModel::clearTempCache
                            )
                        }
                    }
                }
            }
        }
    }

    // Source Picker Bottom Sheet (Camera vs Zero-Permission Photo Picker vs Import from Internet)
    sourceSheetTarget?.let { (target, category) ->
        PhotoSourceBottomSheet(
            title = if (target == CaptureTarget.BASE_PHOTO) {
                "Add Base Photo"
            } else {
                "Add ${category.shortLabel}"
            },
            subtitle = if (target == CaptureTarget.BASE_PHOTO) {
                "Use a well-lit full-body or upper-body photo facing the camera."
            } else {
                "Capture a piece, pick from Gallery, or import directly from the web."
            },
            onTakePhoto = { launchCameraFlow(target, category) },
            onPickGallery = { launchGalleryPicker(target, category) },
            onImportFromInternet = if (target == CaptureTarget.WARDROBE_ITEM) {
                {
                    viewModel.clearUrlPreview()
                    importInternetCategory = category
                }
            } else {
                null
            },
            onDismiss = { sourceSheetTarget = null }
        )
    }

    // Import from Internet Bottom Sheet (Paste URL + Search Online Items)
    importInternetCategory?.let { defaultCat ->
        ImportFromInternetSheet(
            urlPreviewState = urlPreviewState,
            searchResults = webSearchResults,
            isSearching = isSearchingWeb,
            isSearchFallback = webSearchIsFallback,
            searchProviderLabel = webSearchProviderLabel,
            searchNotice = webSearchNotice,
            searchConfig = webSearchConfig,
            downloadingItemId = downloadingWebItemId,
            isOnline = isOnline,
            bulkImportState = bulkImportState,
            onLoadUrlPreview = viewModel::loadWebUrlPreview,
            onClearUrlPreview = viewModel::clearUrlPreview,
            onConfirmUrlImport = { downloaded ->
                importInternetCategory = null
                viewModel.clearUrlPreview()
                pendingMedia = PendingMedia(
                    target = CaptureTarget.WARDROBE_ITEM,
                    category = defaultCat,
                    bitmap = downloaded.bitmap,
                    sourceNotes = "source:${downloaded.sourceUrl.trim().lowercase()}",
                    sourceHint = "Downloaded from web — resized to max 1024px & saved offline."
                )
            },
            onSearchQuery = viewModel::searchOnlineItems,
            onSelectSearchItem = { item ->
                viewModel.downloadCatalogItemForImport(item) { downloaded ->
                    importInternetCategory = null
                    pendingMedia = PendingMedia(
                        target = CaptureTarget.WARDROBE_ITEM,
                        category = item.suggestedCategory,
                        bitmap = downloaded?.bitmap,
                        drawableRes = item.localDrawableRes,
                        initialName = item.title,
                        initialSubType = item.suggestedSubType,
                        initialStyleTag = item.suggestedStyleTag,
                        initialColor = item.suggestedColor,
                        initialBrand = item.suggestedBrand,
                        sourceNotes = BulkImportMatcher.sourceTagForNotes(item),
                        sourceHint = "Imported from ${item.sourceLabel} — saved offline inside your Closet."
                    )
                }
            },
            onImportAllResults = { batch, label ->
                viewModel.startBulkImport(
                    items = batch,
                    sectionLabel = label,
                    fallbackCategory = defaultCat,
                    fallbackStyleTag = selectedStyleTag
                )
            },
            onCancelBulkImport = viewModel::cancelBulkImport,
            onDismissBulkSummary = viewModel::dismissBulkImportSummary,
            onSaveSearchApiConfig = viewModel::saveWebSearchSettings,
            onClearSearchApiKey = viewModel::clearWebSearchKey,
            onDismiss = {
                importInternetCategory = null
                viewModel.clearUrlPreview()
            }
        )
    }

    // Camera Permission Denied Fallback Dialog
    if (showCameraDeniedDialog) {
        CameraPermissionDeniedDialog(
            onOpenSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            },
            onUseGallery = {
                launchGalleryPicker(CaptureTarget.BASE_PHOTO, WardrobeCategory.ALL)
            },
            onDismiss = { showCameraDeniedDialog = false }
        )
    }

    // Full-screen Native CameraX Capture Overlay
    activeCameraSession?.let { (target, category) ->
        CameraCaptureModal(
            initialFramingMode = if (target == CaptureTarget.BASE_PHOTO) {
                FramingMode.FULL_BODY
            } else {
                FramingMode.GARMENT
            },
            createTempFile = viewModel::createCameraTempFile,
            onPhotoAccepted = { file ->
                activeCameraSession = null
                pendingMedia = PendingMedia(
                    target = target,
                    category = category,
                    file = file
                )
            },
            onDismiss = { activeCameraSession = null },
            onCameraError = { msg ->
                activeCameraSession = null
                viewModel.emitMessage(msg)
            }
        )
    }

    // Tag & Save Media Sheets
    pendingMedia?.let { media ->
        when (media.target) {
            CaptureTarget.BASE_PHOTO -> {
                AddBasePhotoSheet(
                    previewUri = media.uri,
                    previewFile = media.file,
                    onConfirm = { label ->
                        when {
                            media.file != null -> viewModel.addBasePhotoFromFile(media.file, label)
                            media.uri != null -> viewModel.addBasePhotoFromUri(media.uri, label)
                        }
                        pendingMedia = null
                    },
                    onDismiss = {
                        media.file?.delete()
                        pendingMedia = null
                    }
                )
            }

            CaptureTarget.WARDROBE_ITEM -> {
                AddWardrobeItemSheet(
                    previewUri = media.uri,
                    previewFile = media.file,
                    previewBitmap = media.bitmap,
                    previewDrawableRes = media.drawableRes,
                    initialCategory = media.category,
                    initialName = media.initialName,
                    initialSubType = media.initialSubType,
                    initialStyleTag = media.initialStyleTag,
                    initialColor = media.initialColor,
                    initialBrand = media.initialBrand,
                    sourceHint = media.sourceHint,
                    onConfirm = { name, category, subType, styleTag, color, brand, notes ->
                        val mergedNotes = listOf(notes.trim(), media.sourceNotes.trim())
                            .filter { it.isNotBlank() }
                            .joinToString(" | ")
                        when {
                            media.bitmap != null -> viewModel.addWardrobeItemFromBitmap(
                                media.bitmap, name, category, subType, styleTag, color, brand, mergedNotes
                            )
                            media.drawableRes != null -> viewModel.addWardrobeItemFromDrawable(
                                media.drawableRes, name, category, subType, styleTag, color, brand, mergedNotes
                            )
                            media.file != null -> viewModel.addWardrobeItemFromFile(
                                media.file, name, category, subType, styleTag, color, brand, mergedNotes
                            )
                            media.uri != null -> viewModel.addWardrobeItemFromUri(
                                media.uri, name, category, subType, styleTag, color, brand, mergedNotes
                            )
                        }
                        pendingMedia = null
                    },
                    onDismiss = {
                        media.file?.delete()
                        media.bitmap?.takeUnless { it.isRecycled }?.recycle()
                        pendingMedia = null
                    }
                )
            }
        }
    }
}
