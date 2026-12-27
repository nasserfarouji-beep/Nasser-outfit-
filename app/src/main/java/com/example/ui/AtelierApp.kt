package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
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
import com.example.ui.components.FloatingPillNavBar
import com.example.ui.components.ImportFromInternetSheet
import com.example.ui.components.PhotoSourceBottomSheet
import com.example.ui.components.QuickActionFanOverlay
import com.example.ui.components.V2NavTab
import com.example.ui.i18n.LocalStrings
import com.example.ui.screens.Dressing3DScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlanningWeatherScreen
import com.example.ui.screens.SavedLooksScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TryOnStudioScreen
import com.example.ui.screens.WardrobeScreen
import com.example.ui.state.AtelierViewModel
import com.example.ui.state.ClosetV2ViewModel
import java.io.File

private const val ROUTE_AI_STUDIO = "studio"
private const val ROUTE_SETTINGS = "settings"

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtelierApp(
    viewModel: AtelierViewModel,
    v2ViewModel: ClosetV2ViewModel? = null
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: V2NavTab.DRESSING.route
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
    val liveGeminiModels by viewModel.liveGeminiModels.collectAsStateWithLifecycle()
    val isLoadingLiveModels by viewModel.isLoadingLiveModels.collectAsStateWithLifecycle()
    val liveModelsError by viewModel.liveModelsError.collectAsStateWithLifecycle()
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
        viewModel.snackbarEvents.collect { message -> snackbarHostState.showSnackbar(message) }
    }
    LaunchedEffect(Unit) {
        viewModel.tryOnErrorEvents.collect { errorMessage ->
            val result = snackbarHostState.showSnackbar(
                message = errorMessage,
                actionLabel = s.actionRetry,
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.generateTryOn()
        }
    }
    if (v2ViewModel != null) {
        LaunchedEffect(v2ViewModel) {
            v2ViewModel.toastEvents.collect { msg -> snackbarHostState.showSnackbar(msg) }
        }
    }

    // Source picker & camera states
    var sourceSheetTarget by remember { mutableStateOf<Pair<CaptureTarget, WardrobeCategory>?>(null) }
    var activeCameraSession by remember { mutableStateOf<Pair<CaptureTarget, WardrobeCategory>?>(null) }
    var showCameraDeniedDialog by remember { mutableStateOf(false) }
    var pendingCaptureRequest by remember { mutableStateOf<Pair<CaptureTarget, WardrobeCategory>?>(null) }
    var pendingMedia by remember { mutableStateOf<PendingMedia?>(null) }
    var importInternetCategory by remember { mutableStateOf<WardrobeCategory?>(null) }
    var isFanOpen by remember { mutableStateOf(false) }

    val activePickerRequest = remember { mutableStateOf<Pair<CaptureTarget, WardrobeCategory>?>(null) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val req = activePickerRequest.value
        activePickerRequest.value = null
        if (uri != null && req != null) {
            pendingMedia = PendingMedia(target = req.first, category = req.second, uri = uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val req = pendingCaptureRequest
        pendingCaptureRequest = null
        if (granted && req != null) activeCameraSession = req else showCameraDeniedDialog = true
    }

    fun launchCameraFlow(target: CaptureTarget, category: WardrobeCategory) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) activeCameraSession = target to category
        else {
            pendingCaptureRequest = target to category
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGalleryPicker(target: CaptureTarget, category: WardrobeCategory) {
        activePickerRequest.value = target to category
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun shareImage(filePath: String, title: String) {
        val intent = viewModel.buildShareIntent(filePath, title)
        if (intent != null) {
            runCatching { context.startActivity(Intent.createChooser(intent, s.actionShare)) }
                .onFailure { viewModel.emitMessage(s.actionShare) }
        }
    }

    fun navigateToRoute(route: String) {
        navController.navigate(route) {
            popUpTo(V2NavTab.DRESSING.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Show 9-step interactive onboarding on first launch or when replayed from Settings/More
    val v2PrefsState = v2ViewModel?.prefs?.collectAsStateWithLifecycle()
    val replayOnboarding = v2ViewModel?.showOnboardingOverride?.collectAsStateWithLifecycle()
    if (v2ViewModel != null && v2PrefsState != null && replayOnboarding != null) {
        val v2p = v2PrefsState.value
        if (!v2p.onboardingCompleted || replayOnboarding.value) {
            OnboardingScreen(
                language = v2p.language,
                themeMode = v2p.themeMode,
                mannequin = v2p.mannequin,
                favoriteStylesCsv = v2p.favoriteStylesCsv,
                weatherCity = v2p.weatherCity,
                onSelectLanguage = v2ViewModel::setLanguage,
                onSelectTheme = v2ViewModel::setThemeMode,
                onUpdateMannequin = v2ViewModel::updateMannequin,
                onSaveFavoriteStyles = v2ViewModel::setFavoriteStyles,
                onSaveWeatherCity = v2ViewModel::refreshWeather,
                onFinish = v2ViewModel::completeOnboarding
            )
            return
        }
    }

    val showFloatingPill = currentRoute in V2NavTab.entries.map { it.route }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpandedScreen = maxWidth >= 600.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (showFloatingPill && !isExpandedScreen) 78.dp else 0.dp)
                    )
                },
                topBar = {
                    if (currentRoute == ROUTE_AI_STUDIO || currentRoute == ROUTE_SETTINGS) {
                        TopAppBar(
                            title = {
                                Text(if (currentRoute == ROUTE_SETTINGS) s.settingsTitle else s.aiStudioPhotoTitle)
                            },
                            navigationIcon = {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.actionBack)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpandedScreen && showFloatingPill) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.statusBarsPadding()
                        ) {
                            V2NavTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = when (tab) {
                                    V2NavTab.DRESSING -> s.navDressing
                                    V2NavTab.WARDROBE -> s.navWardrobe
                                    V2NavTab.LOOKS -> s.navLooks
                                    V2NavTab.PLANNING -> s.navPlanning
                                    V2NavTab.MORE -> s.navMore
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToRoute(tab.route) },
                                    icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, label) },
                                    label = { Text(label) }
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
                            startDestination = if (v2ViewModel != null) V2NavTab.DRESSING.route else ROUTE_AI_STUDIO,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        ) {
                            composable(V2NavTab.DRESSING.route) {
                                if (v2ViewModel != null) {
                                    val v2p by v2ViewModel.prefs.collectAsStateWithLifecycle()
                                    val history by v2ViewModel.garmentHistory.collectAsStateWithLifecycle()
                                    val zone by v2ViewModel.selectedGarmentZone.collectAsStateWithLifecycle()
                                    val activeEdit by v2ViewModel.activeEditGarmentId.collectAsStateWithLifecycle()

                                    Dressing3DScreen(
                                        config = v2p.mannequin,
                                        garmentHistory = history,
                                        selectedZone = zone,
                                        activeEditGarmentId = activeEdit,
                                        wardrobeItems = wardrobeItems,
                                        quickBubbleX = v2p.quickBubbleXFraction,
                                        quickBubbleY = v2p.quickBubbleYFraction,
                                        aiConsentGranted = v2p.aiConsentGranted,
                                        onBubblePositionChange = v2ViewModel::setQuickBubblePosition,
                                        onUpdateMannequin = v2ViewModel::updateMannequin,
                                        onSelectZone = v2ViewModel::selectGarmentZone,
                                        onEquipCatalog = { item -> v2ViewModel.equipCatalogItem(item, v2p.language) },
                                        onEquipFromWardrobe = { item -> v2ViewModel.equipFromWardrobe(item, v2p.language) },
                                        onRemoveEquipped = v2ViewModel::removeEquipped,
                                        onSelectEditGarment = v2ViewModel::selectActiveEditGarment,
                                        onUpdateGarmentStyle = v2ViewModel::updateActiveGarmentStyle,
                                        onUndo = v2ViewModel::undoGarment,
                                        onRedo = v2ViewModel::redoGarment,
                                        onRandomize = { v2ViewModel.randomize3DOutfit(v2p.language) },
                                        onSetBackgroundPhoto = { uri -> v2ViewModel.setBackgroundPhotoFromUri(context, uri) },
                                        onSnapshot = { bmp -> v2ViewModel.handle3DSnapshot(bmp, s.captureSaved) },
                                        onOpenAiPhotoTryOn = { navigateToRoute(ROUTE_AI_STUDIO) },
                                        onGrantAiConsent = { v2ViewModel.setAiConsentGranted(true) }
                                    )
                                }
                            }

                            composable(V2NavTab.WARDROBE.route) {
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
                                        viewModel.startBulkImport(batch, label, cat, style)
                                    },
                                    onCancelBulkImport = viewModel::cancelBulkImport,
                                    onDismissBulkSummary = viewModel::dismissBulkImportSummary,
                                    onToggleItemForTryOn = { item ->
                                        viewModel.toggleWardrobeItem(item)
                                        v2ViewModel?.equipFromWardrobe(item, s.language)
                                    },
                                    onDeleteItem = viewModel::deleteWardrobeItem
                                )
                            }

                            composable(V2NavTab.LOOKS.route) {
                                SavedLooksScreen(
                                    savedLooks = savedLooks,
                                    presets = presets,
                                    wardrobeItems = wardrobeItems,
                                    onExportLook = viewModel::exportLookToGallery,
                                    onShareLook = ::shareImage,
                                    onDeleteLook = viewModel::deleteSavedLook,
                                    onApplyPreset = viewModel::applyPreset,
                                    onDeletePreset = viewModel::deletePreset,
                                    onNavigateToStudio = { navigateToRoute(ROUTE_AI_STUDIO) }
                                )
                            }

                            composable(V2NavTab.PLANNING.route) {
                                if (v2ViewModel != null) {
                                    val v2p by v2ViewModel.prefs.collectAsStateWithLifecycle()
                                    val weather by v2ViewModel.weatherState.collectAsStateWithLifecycle()
                                    val wxLoading by v2ViewModel.weatherLoading.collectAsStateWithLifecycle()
                                    val wxError by v2ViewModel.weatherError.collectAsStateWithLifecycle()
                                    val plans by v2ViewModel.plannedOutfits.collectAsStateWithLifecycle()

                                    PlanningWeatherScreen(
                                        cityDefault = v2p.weatherCity,
                                        useMetric = v2p.useMetricUnits,
                                        weather = weather,
                                        weatherLoading = wxLoading,
                                        weatherError = wxError,
                                        plannedOutfits = plans,
                                        onRefreshWeather = v2ViewModel::refreshWeather,
                                        onApplyWeatherTo3D = {
                                            v2ViewModel.applyWeatherOutfit(v2p.language)
                                            navigateToRoute(V2NavTab.DRESSING.route)
                                        },
                                        onAddPlan = v2ViewModel::addPlannedOutfit,
                                        onToggleWorn = v2ViewModel::togglePlanWorn,
                                        onDeletePlan = v2ViewModel::deletePlannedOutfit
                                    )
                                }
                            }

                            composable(V2NavTab.MORE.route) {
                                if (v2ViewModel != null) {
                                    val v2p by v2ViewModel.prefs.collectAsStateWithLifecycle()
                                    val wishlist by v2ViewModel.wishlist.collectAsStateWithLifecycle()
                                    val packing by v2ViewModel.packingList.collectAsStateWithLifecycle()

                                    MoreHubScreen(
                                        v2Prefs = v2p,
                                        wardrobeItems = wardrobeItems,
                                        wishlist = wishlist,
                                        packingList = packing,
                                        apiConfig = apiConfig,
                                        firebaseStatus = firebaseStatus,
                                        onSelectLanguage = v2ViewModel::setLanguage,
                                        onSelectTheme = v2ViewModel::setThemeMode,
                                        onToggleAmoled = v2ViewModel::setAmoledBlack,
                                        onToggleUnits = v2ViewModel::setUseMetricUnits,
                                        onBuildSuitcase = { dest, days -> v2ViewModel.buildSuitcase(dest, days, v2p.language) },
                                        onTogglePacking = v2ViewModel::togglePackingEntry,
                                        onAddPackingItem = v2ViewModel::addCustomPackingEntry,
                                        onAddWishlist = v2ViewModel::addWishlistItem,
                                        onToggleWishlist = v2ViewModel::toggleWishlistPurchased,
                                        onDeleteWishlist = v2ViewModel::deleteWishlistItem,
                                        onReplayOnboarding = v2ViewModel::replayOnboarding,
                                        onOpenAiPhotoStudio = { navigateToRoute(ROUTE_AI_STUDIO) },
                                        onOpenSettings = { navigateToRoute(ROUTE_SETTINGS) },
                                        onClearCache = viewModel::clearTempCache,
                                        onExportBackup = { v2ViewModel.exportJsonBackup(context, wardrobeItems, s.backupSaved) }
                                    )
                                }
                            }

                            composable(ROUTE_AI_STUDIO) {
                                BackHandler { navController.popBackStack() }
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
                                    onOpenApiSettings = { navigateToRoute(ROUTE_SETTINGS) },
                                    onAddBasePhotoClick = { sourceSheetTarget = CaptureTarget.BASE_PHOTO to WardrobeCategory.ALL },
                                    onAddWardrobeItemClick = { category -> sourceSheetTarget = CaptureTarget.WARDROBE_ITEM to category },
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

                            composable(ROUTE_SETTINGS) {
                                BackHandler { navController.popBackStack() }
                                SettingsScreen(
                                    basePhotos = basePhotos,
                                    activeBasePhoto = activeBasePhoto,
                                    preferences = preferences,
                                    apiConfig = apiConfig,
                                    firebaseStatus = firebaseStatus,
                                    connectionTestState = connectionTestState,
                                    liveGeminiModels = liveGeminiModels,
                                    isLoadingLiveModels = isLoadingLiveModels,
                                    liveModelsError = liveModelsError,
                                    loadProviderConfig = viewModel::loadProviderConfig,
                                    storageBytes = storageBytes,
                                    isOnline = isOnline,
                                    onAddBasePhoto = { sourceSheetTarget = CaptureTarget.BASE_PHOTO to WardrobeCategory.ALL },
                                    onSelectBasePhoto = viewModel::selectBasePhoto,
                                    onRenameBasePhoto = viewModel::renameBasePhoto,
                                    onDeleteBasePhoto = viewModel::deleteBasePhoto,
                                    onSelectFitPreference = viewModel::setFitPreference,
                                    onSelectMaxResolution = viewModel::setMaxImageSize,
                                    onSelectJpegQuality = viewModel::setJpegQuality,
                                    onToggleWatermark = viewModel::setIncludeWatermark,
                                    onSaveApiSettings = viewModel::saveApiSettings,
                                    onSaveAndTestApiSettings = viewModel::saveAndTestApiSettings,
                                    onClearApiKey = { provider -> viewModel.clearApiKey(provider) },
                                    onTestApiConnection = viewModel::testApiConnection,
                                    onFetchLiveGeminiModels = viewModel::fetchLiveGeminiModels,
                                    onClearCache = viewModel::clearTempCache
                                )
                            }
                        }
                    }
                }
            }

            // Fan-out Quick Actions Overlay
            QuickActionFanOverlay(
                isOpen = isFanOpen,
                onDismiss = { isFanOpen = false },
                onAddPiece = { sourceSheetTarget = CaptureTarget.WARDROBE_ITEM to WardrobeCategory.TOPS },
                onBasePhoto = { sourceSheetTarget = CaptureTarget.BASE_PHOTO to WardrobeCategory.ALL },
                onImportWeb = { importInternetCategory = WardrobeCategory.TOPS },
                onBulkImport = { navigateToRoute(V2NavTab.WARDROBE.route) },
                onRandomOutfit = {
                    if (v2ViewModel != null) v2ViewModel.randomize3DOutfit(s.language)
                    else viewModel.randomizeOutfit()
                    navigateToRoute(V2NavTab.DRESSING.route)
                },
                onCapture3D = { navigateToRoute(V2NavTab.DRESSING.route) }
            )

            // Floating Pill Navigation Bar (hidden on secondary full screens & expanded rail mode)
            if (!isExpandedScreen && showFloatingPill) {
                FloatingPillNavBar(
                    currentRoute = currentRoute,
                    visible = true,
                    isFanOpen = isFanOpen,
                    onSelectTab = { tab ->
                        isFanOpen = false
                        navigateToRoute(tab.route)
                    },
                    onToggleFan = { isFanOpen = !isFanOpen },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    // Source Picker Bottom Sheet
    sourceSheetTarget?.let { (target, category) ->
        PhotoSourceBottomSheet(
            title = if (target == CaptureTarget.BASE_PHOTO) s.fabBasePhoto else s.addPieceTitle,
            subtitle = if (target == CaptureTarget.BASE_PHOTO) s.aiConsentBody else s.emptyWardrobeBody,
            onTakePhoto = { launchCameraFlow(target, category) },
            onPickGallery = { launchGalleryPicker(target, category) },
            onImportFromInternet = if (target == CaptureTarget.WARDROBE_ITEM) {
                {
                    viewModel.clearUrlPreview()
                    importInternetCategory = category
                }
            } else null,
            onDismiss = { sourceSheetTarget = null }
        )
    }

    // Import from Internet Bottom Sheet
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
                    sourceHint = s.fabImportWeb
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
                        sourceHint = item.sourceLabel
                    )
                }
            },
            onImportAllResults = { batch, label ->
                viewModel.startBulkImport(batch, label, defaultCat, selectedStyleTag)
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

    if (showCameraDeniedDialog) {
        CameraPermissionDeniedDialog(
            onOpenSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            },
            onUseGallery = { launchGalleryPicker(CaptureTarget.BASE_PHOTO, WardrobeCategory.ALL) },
            onDismiss = { showCameraDeniedDialog = false }
        )
    }

    activeCameraSession?.let { (target, category) ->
        CameraCaptureModal(
            initialFramingMode = if (target == CaptureTarget.BASE_PHOTO) FramingMode.FULL_BODY else FramingMode.GARMENT,
            createTempFile = viewModel::createCameraTempFile,
            onPhotoAccepted = { file ->
                activeCameraSession = null
                pendingMedia = PendingMedia(target = target, category = category, file = file)
            },
            onDismiss = { activeCameraSession = null },
            onCameraError = { msg ->
                activeCameraSession = null
                viewModel.emitMessage(msg)
            }
        )
    }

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
                            media.bitmap != null -> viewModel.addWardrobeItemFromBitmap(media.bitmap, name, category, subType, styleTag, color, brand, mergedNotes)
                            media.drawableRes != null -> viewModel.addWardrobeItemFromDrawable(media.drawableRes, name, category, subType, styleTag, color, brand, mergedNotes)
                            media.file != null -> viewModel.addWardrobeItemFromFile(media.file, name, category, subType, styleTag, color, brand, mergedNotes)
                            media.uri != null -> viewModel.addWardrobeItemFromUri(media.uri, name, category, subType, styleTag, color, brand, mergedNotes)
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
