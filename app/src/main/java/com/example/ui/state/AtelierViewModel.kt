package com.example.ui.state

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.ApiConfigSnapshot
import com.example.data.ai.ConnectionTestResult
import com.example.data.ai.FirebaseInitStatus
import com.example.data.ai.FirebaseNotConfiguredException
import com.example.data.ai.TryOnApiException
import com.example.data.ai.TryOnProvider
import com.example.data.local.BasePhotoEntity
import com.example.data.local.OutfitPresetEntity
import com.example.data.local.SavedLookEntity
import com.example.data.local.WardrobeItemEntity
import com.example.data.model.ActiveOutfitSelection
import com.example.data.model.ConnectionTestUiState
import com.example.data.model.FitPreference
import com.example.data.model.StyleNoteUiState
import com.example.data.model.StyleTag
import com.example.data.model.TryOnUiState
import com.example.data.model.UserPreferences
import com.example.data.model.WardrobeCategory
import com.example.data.network.NetworkMonitor
import com.example.data.repository.AtelierRepository
import com.example.data.web.BulkImportMatcher
import com.example.data.web.BulkImportUiState
import com.example.data.web.DownloadedWebImage
import com.example.data.web.WebCatalogItem
import com.example.data.web.WebImageImportException
import com.example.data.web.WebImageImporter
import com.example.data.web.WebSearchConfig
import com.example.data.web.WebSearchProvider
import com.example.ui.components.UrlPreviewUiState
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class AtelierViewModel(
    private val repository: AtelierRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    val basePhotos: StateFlow<List<BasePhotoEntity>> = repository.basePhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val wardrobeItems: StateFlow<List<WardrobeItemEntity>> = repository.wardrobeItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedLooks: StateFlow<List<SavedLookEntity>> = repository.savedLooks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val presets: StateFlow<List<OutfitPresetEntity>> = repository.presets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val preferences: StateFlow<UserPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val firebaseStatus: StateFlow<FirebaseInitStatus> = repository.firebaseStatus

    val apiConfig: StateFlow<ApiConfigSnapshot> = combine(
        repository.apiConfigSnapshot,
        repository.firebaseStatus
    ) { config, fbStatus ->
        val fbReady = fbStatus.isInitialized
        val resolvedSource = when {
            config.provider == TryOnProvider.FIREBASE_AI && !fbReady -> "Firebase Not Configured (Demo Fallback)"
            config.provider == TryOnProvider.FIREBASE_AI && fbReady -> "App Check (Keyless)"
            else -> config.keySourceLabel
        }
        config.copy(
            firebaseAvailable = fbReady,
            keySourceLabel = resolvedSource
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), repository.apiConfigSnapshot.value)

    private val _connectionTestState = MutableStateFlow<ConnectionTestUiState>(ConnectionTestUiState.Idle)
    val connectionTestState: StateFlow<ConnectionTestUiState> = _connectionTestState.asStateFlow()

    private val _liveGeminiModels = MutableStateFlow<List<String>>(emptyList())
    val liveGeminiModels: StateFlow<List<String>> = _liveGeminiModels.asStateFlow()

    private val _isLoadingLiveModels = MutableStateFlow(false)
    val isLoadingLiveModels: StateFlow<Boolean> = _isLoadingLiveModels.asStateFlow()

    private val _liveModelsError = MutableStateFlow<String?>(null)
    val liveModelsError: StateFlow<String?> = _liveModelsError.asStateFlow()

    val activeBasePhoto: StateFlow<BasePhotoEntity?> = combine(
        basePhotos,
        preferences
    ) { photos, prefs ->
        photos.firstOrNull { it.id == prefs.activeBasePhotoId } ?: photos.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _selectedOutfit = MutableStateFlow(ActiveOutfitSelection())
    val selectedOutfit: StateFlow<ActiveOutfitSelection> = _selectedOutfit.asStateFlow()

    private val _selectedCategory = MutableStateFlow(WardrobeCategory.ALL)
    val selectedCategory: StateFlow<WardrobeCategory> = _selectedCategory.asStateFlow()

    private val _selectedStyleTag = MutableStateFlow(StyleTag.ALL)
    val selectedStyleTag: StateFlow<StyleTag> = _selectedStyleTag.asStateFlow()

    private val _wardrobeSearch = MutableStateFlow("")
    val wardrobeSearch: StateFlow<String> = _wardrobeSearch.asStateFlow()

    private val _tryOnState = MutableStateFlow<TryOnUiState>(TryOnUiState.Idle)
    val tryOnState: StateFlow<TryOnUiState> = _tryOnState.asStateFlow()

    private val _styleNoteState = MutableStateFlow<StyleNoteUiState>(StyleNoteUiState.Idle)
    val styleNoteState: StateFlow<StyleNoteUiState> = _styleNoteState.asStateFlow()

    private val _storageBytes = MutableStateFlow(0L)
    val storageBytes: StateFlow<Long> = _storageBytes.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _tryOnErrorEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val tryOnErrorEvents: SharedFlow<String> = _tryOnErrorEvents.asSharedFlow()

    // Import from Internet state
    val webSearchConfig: StateFlow<WebSearchConfig> = repository.webSearchConfig

    private val _urlPreviewState = MutableStateFlow<UrlPreviewUiState>(UrlPreviewUiState.Idle)
    val urlPreviewState: StateFlow<UrlPreviewUiState> = _urlPreviewState.asStateFlow()

    private val _webSearchResults = MutableStateFlow<List<WebCatalogItem>>(WebImageImporter.CURATED_FALLBACK_ITEMS)
    val webSearchResults: StateFlow<List<WebCatalogItem>> = _webSearchResults.asStateFlow()

    private val _isSearchingWeb = MutableStateFlow(false)
    val isSearchingWeb: StateFlow<Boolean> = _isSearchingWeb.asStateFlow()

    private val _webSearchIsFallback = MutableStateFlow(true)
    val webSearchIsFallback: StateFlow<Boolean> = _webSearchIsFallback.asStateFlow()

    private val _webSearchProviderLabel = MutableStateFlow("Curated Catalog")
    val webSearchProviderLabel: StateFlow<String> = _webSearchProviderLabel.asStateFlow()

    private val _webSearchNotice = MutableStateFlow<String?>(null)
    val webSearchNotice: StateFlow<String?> = _webSearchNotice.asStateFlow()

    private val _downloadingWebItemId = MutableStateFlow<String?>(null)
    val downloadingWebItemId: StateFlow<String?> = _downloadingWebItemId.asStateFlow()

    private val _bulkImportState = MutableStateFlow<BulkImportUiState>(BulkImportUiState.Idle)
    val bulkImportState: StateFlow<BulkImportUiState> = _bulkImportState.asStateFlow()

    private var bulkImportJob: Job? = null

    private var hasInitializedSelection = false

    init {
        viewModelScope.launch {
            runCatching { repository.seedStarterAssetsIfEmpty() }
                .onFailure { Log.e(TAG, "Failed seeding starter assets", it) }
            refreshStorageSize()
        }
        // Automatically select the first starter outfit on first load so the studio feels alive.
        viewModelScope.launch {
            wardrobeItems.collect { items ->
                if (!hasInitializedSelection && items.isNotEmpty()) {
                    hasInitializedSelection = true
                    val top = items.firstOrNull { WardrobeCategory.fromId(it.category) == WardrobeCategory.TOPS }
                    val bottom = items.firstOrNull { WardrobeCategory.fromId(it.category) == WardrobeCategory.BOTTOMS }
                    val shoes = items.firstOrNull { WardrobeCategory.fromId(it.category) == WardrobeCategory.SHOES }
                    _selectedOutfit.value = ActiveOutfitSelection(
                        top = top,
                        bottom = bottom,
                        shoes = shoes
                    )
                } else {
                    // Clean up references if an item was deleted.
                    val validIds = items.map { it.id }.toSet()
                    val current = _selectedOutfit.value
                    _selectedOutfit.value = current.copy(
                        top = current.top?.takeIf { it.id in validIds },
                        bottom = current.bottom?.takeIf { it.id in validIds },
                        outfit = current.outfit?.takeIf { it.id in validIds },
                        shoes = current.shoes?.takeIf { it.id in validIds },
                        accessories = current.accessories.filter { it.id in validIds }
                    )
                }
            }
        }
    }

    fun selectCategory(category: WardrobeCategory) {
        _selectedCategory.value = category
    }

    fun selectStyleTag(styleTag: StyleTag) {
        _selectedStyleTag.value = styleTag
    }

    fun updateWardrobeSearch(query: String) {
        _wardrobeSearch.value = query
    }

    fun selectBasePhoto(photo: BasePhotoEntity) {
        viewModelScope.launch {
            repository.setActiveBasePhotoId(photo.id)
            // Keep existing try-on idle when switching person so Before/After stays accurate
            if (_tryOnState.value is TryOnUiState.Success) {
                _tryOnState.value = TryOnUiState.Idle
            }
        }
    }

    fun toggleWardrobeItem(item: WardrobeItemEntity) {
        val current = _selectedOutfit.value
        val updated = when (WardrobeCategory.fromId(item.category)) {
            WardrobeCategory.TOPS -> current.copy(
                top = if (current.top?.id == item.id) null else item,
                outfit = null
            )
            WardrobeCategory.BOTTOMS -> current.copy(
                bottom = if (current.bottom?.id == item.id) null else item,
                outfit = null
            )
            WardrobeCategory.OUTFITS -> current.copy(
                outfit = if (current.outfit?.id == item.id) null else item,
                top = null,
                bottom = null
            )
            WardrobeCategory.SHOES -> current.copy(
                shoes = if (current.shoes?.id == item.id) null else item
            )
            WardrobeCategory.ACCESSORIES -> {
                val exists = current.accessories.any { it.id == item.id }
                val next = if (exists) {
                    current.accessories.filterNot { it.id == item.id }
                } else {
                    current.accessories + item
                }
                current.copy(accessories = next)
            }
            WardrobeCategory.ALL -> current
        }
        _selectedOutfit.value = updated
        _styleNoteState.value = StyleNoteUiState.Idle
    }

    fun removeSelectedItem(item: WardrobeItemEntity) {
        val current = _selectedOutfit.value
        _selectedOutfit.value = current.copy(
            top = current.top?.takeUnless { it.id == item.id },
            bottom = current.bottom?.takeUnless { it.id == item.id },
            outfit = current.outfit?.takeUnless { it.id == item.id },
            shoes = current.shoes?.takeUnless { it.id == item.id },
            accessories = current.accessories.filterNot { it.id == item.id }
        )
        _styleNoteState.value = StyleNoteUiState.Idle
    }

    fun clearOutfitSlot(category: WardrobeCategory) {
        val current = _selectedOutfit.value
        _selectedOutfit.value = when (category) {
            WardrobeCategory.TOPS -> current.copy(top = null)
            WardrobeCategory.BOTTOMS -> current.copy(bottom = null)
            WardrobeCategory.OUTFITS -> current.copy(outfit = null)
            WardrobeCategory.SHOES -> current.copy(shoes = null)
            WardrobeCategory.ACCESSORIES -> current.copy(accessories = emptyList())
            WardrobeCategory.ALL -> ActiveOutfitSelection()
        }
        _styleNoteState.value = StyleNoteUiState.Idle
    }

    fun randomizeOutfit(styleTag: StyleTag = _selectedStyleTag.value) {
        val allItems = wardrobeItems.value
        if (allItems.isEmpty()) {
            emitMessage("Add items to your Wardrobe first.")
            return
        }
        val filteredPool = if (styleTag == StyleTag.ALL) {
            allItems
        } else {
            allItems.filter { StyleTag.fromId(it.styleTag) == styleTag }
        }
        val usedFallback = styleTag != StyleTag.ALL && filteredPool.isEmpty()
        val items = if (filteredPool.isNotEmpty()) filteredPool else allItems

        val tops = items.filter { WardrobeCategory.fromId(it.category) == WardrobeCategory.TOPS }
        val bottoms = items.filter { WardrobeCategory.fromId(it.category) == WardrobeCategory.BOTTOMS }
        val outfits = items.filter { WardrobeCategory.fromId(it.category) == WardrobeCategory.OUTFITS }
        val shoes = items.filter { WardrobeCategory.fromId(it.category) == WardrobeCategory.SHOES }
        val accessories = items.filter { WardrobeCategory.fromId(it.category) == WardrobeCategory.ACCESSORIES }

        val pickFullOutfit = outfits.isNotEmpty() && (tops.isEmpty() && bottoms.isEmpty() || kotlin.random.Random.nextInt(3) == 0)

        _selectedOutfit.value = if (pickFullOutfit) {
            ActiveOutfitSelection(
                outfit = outfits.randomOrNull(),
                shoes = shoes.randomOrNull(),
                accessories = if (accessories.isNotEmpty() && kotlin.random.Random.nextBoolean()) {
                    listOf(accessories.random())
                } else {
                    emptyList()
                }
            )
        } else {
            ActiveOutfitSelection(
                top = tops.randomOrNull(),
                bottom = bottoms.randomOrNull(),
                shoes = shoes.randomOrNull(),
                accessories = if (accessories.isNotEmpty() && kotlin.random.Random.nextBoolean()) {
                    listOf(accessories.random())
                } else {
                    emptyList()
                }
            )
        }
        _styleNoteState.value = StyleNoteUiState.Idle
        emitMessage(
            when {
                usedFallback -> "No ${styleTag.label} pieces yet — randomized from All Styles."
                styleTag != StyleTag.ALL -> "Randomized ${styleTag.label} outfit."
                else -> "Fresh outfit combo selected."
            }
        )
    }

    fun clearTryOnResult() {
        _tryOnState.value = TryOnUiState.Idle
    }

    fun generateTryOn() {
        val base = activeBasePhoto.value
        if (base == null) {
            emitMessage("Add or choose a base photo first.")
            return
        }
        val outfit = _selectedOutfit.value
        if (outfit.isEmpty) {
            emitMessage("Select at least one wardrobe piece to try on.")
            return
        }
        val currentConfig = apiConfig.value
        val willRunDemo = repository.isCurrentlyDemoFallback() || currentConfig.isUsingDemoFallback
        if (!willRunDemo && !networkMonitor.checkCurrentlyOnline()) {
            _tryOnState.value = TryOnUiState.Error(
                message = "You're offline. Reconnect for live AI try-on, or switch to Demo Preview.",
                isOffline = true
            )
            emitMessage("No internet connection.")
            return
        }

        val currentPrefs = preferences.value
        val activeProvider = currentConfig.provider.displayName
        val isFirebaseFallback = currentConfig.isFirebaseMissingFallback
        viewModelScope.launch {
            val loadingText = when {
                isFirebaseFallback -> "Firebase unavailable — building Demo Preview…"
                willRunDemo -> "Building Demo Preview (${outfit.count} piece(s))…"
                else -> "Compressing & sending base photo + ${outfit.count} item(s) to $activeProvider…"
            }
            _tryOnState.value = TryOnUiState.Loading(loadingText)
            try {
                val runResult = repository.runVirtualTryOn(
                    basePhoto = base,
                    items = outfit.selectedItems,
                    fitPreference = currentPrefs.fitPreference,
                    forceDemoMode = isFirebaseFallback
                )
                val currentNote = (_styleNoteState.value as? StyleNoteUiState.Ready)?.note
                _tryOnState.value = TryOnUiState.Success(
                    basePhoto = base,
                    resultBitmap = runResult.bitmap,
                    resultTempPath = runResult.tempFilePath,
                    outfitItems = outfit.selectedItems,
                    styleNote = currentNote,
                    isDemoPreview = runResult.isDemoMode,
                    providerLabel = runResult.providerName
                )
                when {
                    isFirebaseFallback -> emitMessage(
                        "Firebase AI isn't configured — showing Demo Preview. Switch engine or add a REST key in Settings."
                    )
                    runResult.isDemoMode -> emitMessage(
                        "Demo Preview ready — add a REST API key in Settings for live rendering."
                    )
                    currentConfig.provider == TryOnProvider.FIREBASE_AI && firebaseStatus.value.isInitialized ->
                        requestStyleNote(
                            outfit.selectedItems,
                            currentPrefs.fitPreference,
                            silent = true
                        )
                }
            } catch (e: FirebaseNotConfiguredException) {
                Log.w(TAG, "Firebase not configured; falling back smoothly to Demo Preview", e)
                previewInDemoMode(
                    customNotice = "Firebase AI isn't configured — showing Demo Preview. Switch engine or add a REST key in Settings."
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Try-on generation timed out", e)
                val msg = "Virtual try-on timed out after 60s. Please retry with fewer pieces or a stronger connection."
                _tryOnState.value = TryOnUiState.Error(msg)
                _tryOnErrorEvents.tryEmit(msg)
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Try-on quota exceeded", e)
                val msg = "AI generation quota reached (HTTP 429). Please try again shortly."
                _tryOnState.value = TryOnUiState.Error(msg)
                _tryOnErrorEvents.tryEmit(msg)
            } catch (e: TryOnApiException) {
                Log.e(TAG, "REST try-on failed (HTTP ${e.httpCode})", e)
                val msg = e.message.ifBlank { "REST try-on failed. Please retry." }
                _tryOnState.value = TryOnUiState.Error(msg)
                _tryOnErrorEvents.tryEmit(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Try-on generation failed", e)
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Virtual try-on failed. Please try again."
                _tryOnState.value = TryOnUiState.Error(msg)
                _tryOnErrorEvents.tryEmit(msg)
            }
        }
    }

    /**
     * One-tap local preview simulation that leaves the user's saved provider & API key untouched.
     */
    fun previewInDemoMode(customNotice: String? = null) {
        val base = activeBasePhoto.value ?: run {
            emitMessage("Add or choose a base photo first.")
            return
        }
        val outfit = _selectedOutfit.value
        if (outfit.isEmpty) {
            emitMessage("Select at least one wardrobe piece to preview.")
            return
        }
        val currentPrefs = preferences.value
        viewModelScope.launch {
            _tryOnState.value = TryOnUiState.Loading("Building Demo Preview (${outfit.count} piece(s))…")
            try {
                val runResult = repository.runVirtualTryOn(
                    basePhoto = base,
                    items = outfit.selectedItems,
                    fitPreference = currentPrefs.fitPreference,
                    forceDemoMode = true
                )
                _tryOnState.value = TryOnUiState.Success(
                    basePhoto = base,
                    resultBitmap = runResult.bitmap,
                    resultTempPath = runResult.tempFilePath,
                    outfitItems = outfit.selectedItems,
                    styleNote = (_styleNoteState.value as? StyleNoteUiState.Ready)?.note,
                    isDemoPreview = true,
                    providerLabel = runResult.providerName
                )
                emitMessage(customNotice ?: "Local Demo Preview ready.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Demo preview failed", e)
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not render Demo Preview."
                _tryOnState.value = TryOnUiState.Error(msg)
                _tryOnErrorEvents.tryEmit(msg)
            }
        }
    }

    fun switchTryOnProvider(provider: TryOnProvider) {
        repository.selectProvider(provider)
        _connectionTestState.value = ConnectionTestUiState.Idle
        if (_tryOnState.value is TryOnUiState.Error) {
            _tryOnState.value = TryOnUiState.Idle
        }
        val message = when {
            provider == TryOnProvider.FIREBASE_AI && !firebaseStatus.value.isInitialized ->
                "Firebase AI selected (not configured in this build — Demo Preview fallback active)."
            provider == TryOnProvider.DEMO_MODE ->
                "Switched to Demo Preview mode."
            provider.requiresApiKey && !apiConfig.value.hasValidRestKey ->
                "Switched to ${provider.displayName}. Paste your API key in Settings."
            else ->
                "Switched to ${provider.displayName}."
        }
        emitMessage(message)
    }

    fun switchToRestProvider() {
        switchTryOnProvider(repository.getLastConfiguredRestProvider())
    }

    fun saveApiSettings(
        provider: TryOnProvider,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ) {
        repository.saveApiSettings(provider, apiKey, baseUrl, modelId)
        _connectionTestState.value = ConnectionTestUiState.Idle
        if (_tryOnState.value is TryOnUiState.Error) {
            _tryOnState.value = TryOnUiState.Idle
        }
        emitMessage(
            when {
                provider == TryOnProvider.FIREBASE_AI && !firebaseStatus.value.isInitialized ->
                    "Saved. Firebase config missing — Demo Preview fallback remains active."
                provider.requiresApiKey && apiKey.isBlank() ->
                    "Saved. No key entered — Demo Mode fallback active."
                provider == TryOnProvider.DEMO_MODE ->
                    "Demo Mode active."
                else ->
                    "API settings saved securely."
            }
        )
    }

    fun loadProviderConfig(provider: TryOnProvider): ApiConfigSnapshot =
        repository.loadProviderConfig(provider)

    fun clearApiKey(provider: TryOnProvider? = null) {
        repository.clearApiKey(provider)
        _connectionTestState.value = ConnectionTestUiState.Idle
        _liveGeminiModels.value = emptyList()
        _liveModelsError.value = null
        emitMessage("Saved API key removed.")
    }

    fun fetchLiveGeminiModels(apiKey: String, baseUrl: String) {
        if (!networkMonitor.checkCurrentlyOnline()) {
            _liveModelsError.value = "You are offline. Reconnect to load live models."
            return
        }
        viewModelScope.launch {
            _isLoadingLiveModels.value = true
            _liveModelsError.value = null
            repository.fetchLiveGeminiModels(apiKey, baseUrl)
                .onSuccess { models ->
                    _liveGeminiModels.value = models
                    emitMessage("Loaded ${models.size} live Gemini models.")
                }
                .onFailure { err ->
                    val msg = err.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not fetch live models from Gemini."
                    _liveModelsError.value = msg
                }
            _isLoadingLiveModels.value = false
        }
    }

    fun testApiConnection(
        provider: TryOnProvider,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ) {
        if (provider != TryOnProvider.DEMO_MODE && !networkMonitor.checkCurrentlyOnline()) {
            _connectionTestState.value = ConnectionTestUiState.Error("You are offline. Reconnect to test connection.")
            return
        }
        viewModelScope.launch {
            _connectionTestState.value = ConnectionTestUiState.Testing
            val result = repository.testConnection(provider, apiKey, baseUrl, modelId)
            _connectionTestState.value = when (result) {
                is ConnectionTestResult.Success -> ConnectionTestUiState.Success(result.message, result.latencyMs)
                is ConnectionTestResult.InvalidKey -> ConnectionTestUiState.Error(result.message)
                is ConnectionTestResult.NetworkError -> ConnectionTestUiState.Error(result.message)
                is ConnectionTestResult.DemoActive -> ConnectionTestUiState.Warning(result.message)
            }
        }
    }

    fun saveAndTestApiSettings(
        provider: TryOnProvider,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ) {
        saveApiSettings(provider, apiKey, baseUrl, modelId)
        testApiConnection(provider, apiKey, baseUrl, modelId)
        if (provider == TryOnProvider.GEMINI_API && apiKey.trim().isNotBlank() && networkMonitor.checkCurrentlyOnline()) {
            fetchLiveGeminiModels(apiKey, baseUrl)
        }
    }

    fun requestStyleNote(
        items: List<WardrobeItemEntity> = _selectedOutfit.value.selectedItems,
        fitPreference: FitPreference = preferences.value.fitPreference,
        silent: Boolean = false
    ) {
        if (items.isEmpty()) {
            if (!silent) emitMessage("Select pieces first to get styling notes.")
            return
        }
        if (!firebaseStatus.value.isInitialized) {
            if (!silent) {
                _styleNoteState.value = StyleNoteUiState.Error(
                    "Style Notes need Firebase AI configuration (google-services.json)."
                )
            }
            return
        }
        if (!networkMonitor.checkCurrentlyOnline()) {
            if (!silent) emitMessage("Reconnect to get AI style notes.")
            return
        }

        viewModelScope.launch {
            _styleNoteState.value = StyleNoteUiState.Loading
            try {
                val note = repository.generateStyleNote(items, fitPreference)
                _styleNoteState.value = StyleNoteUiState.Ready(note)
                val tryOn = _tryOnState.value
                if (tryOn is TryOnUiState.Success) {
                    _tryOnState.value = tryOn.copy(styleNote = note)
                }
            } catch (e: FirebaseNotConfiguredException) {
                if (!silent) {
                    _styleNoteState.value = StyleNoteUiState.Error(
                        "Style Notes need Firebase AI configuration."
                    )
                } else {
                    _styleNoteState.value = StyleNoteUiState.Idle
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Style note timed out", e)
                _styleNoteState.value = StyleNoteUiState.Error("Stylist request timed out.")
            } catch (e: Exception) {
                Log.e(TAG, "Style note failed", e)
                _styleNoteState.value = StyleNoteUiState.Error(
                    e.localizedMessage ?: "Could not generate styling notes."
                )
            }
        }
    }

    fun saveCurrentLook() {
        val current = _tryOnState.value as? TryOnUiState.Success ?: return
        if (current.savedLookId != null) {
            emitMessage("Already saved in your Looks gallery.")
            return
        }
        viewModelScope.launch {
            runCatching {
                val id = repository.saveLook(
                    title = current.styleNote?.title ?: "Nasser Look",
                    resultBitmap = current.resultBitmap,
                    basePhotoFilePath = current.basePhoto.filePath,
                    items = current.outfitItems,
                    styleNote = current.styleNote,
                    includeWatermark = preferences.value.includeWatermark
                )
                _tryOnState.value = current.copy(savedLookId = id)
                refreshStorageSize()
                emitMessage("Saved to your Looks gallery.")
            }.onFailure {
                Log.e(TAG, "Failed saving look", it)
                emitMessage("Could not save look locally.")
            }
        }
    }

    fun exportLookToGallery(filePath: String, title: String) {
        viewModelScope.launch {
            val uri = repository.exportToGallery(filePath, title)
            if (uri != null) {
                emitMessage("Saved to Pictures/NasserOutfit in your Gallery.")
            } else {
                emitMessage("Could not export image to Gallery.")
            }
        }
    }

    fun buildShareIntent(filePath: String, title: String): Intent? {
        return repository.buildShareIntent(filePath, title)
    }

    fun saveCurrentPreset(name: String) {
        val current = _selectedOutfit.value
        if (current.isEmpty) {
            emitMessage("Select at least one piece to save a preset.")
            return
        }
        val resolvedName = name.trim().ifBlank { "Saved Outfit" }
        viewModelScope.launch {
            runCatching {
                repository.savePreset(
                    name = resolvedName,
                    topId = current.top?.id,
                    bottomOrOutfitId = current.outfit?.id ?: current.bottom?.id,
                    shoesId = current.shoes?.id,
                    accessoryIds = current.accessories.map { it.id }
                )
                emitMessage("Preset \"$resolvedName\" saved.")
            }.onFailure {
                Log.e(TAG, "Failed saving preset", it)
                emitMessage("Could not save preset.")
            }
        }
    }

    fun applyPreset(preset: OutfitPresetEntity) {
        val itemsById = wardrobeItems.value.associateBy { it.id }
        val accessoryIds = preset.accessoryIdsCsv
            .split(",")
            .mapNotNull { it.trim().toLongOrNull() }
        val lowerItem = preset.bottomOrOutfitId?.let { itemsById[it] }
        val isFullOutfit = lowerItem != null &&
            WardrobeCategory.fromId(lowerItem.category) == WardrobeCategory.OUTFITS
        val selection = ActiveOutfitSelection(
            top = preset.topId?.let { itemsById[it] },
            bottom = if (isFullOutfit) null else lowerItem,
            outfit = if (isFullOutfit) lowerItem else null,
            shoes = preset.shoesId?.let { itemsById[it] },
            accessories = accessoryIds.mapNotNull { itemsById[it] }
        )
        if (selection.isEmpty) {
            emitMessage("Pieces from \"${preset.name}\" are no longer in your Wardrobe.")
            return
        }
        _selectedOutfit.value = selection
        _styleNoteState.value = StyleNoteUiState.Idle
        emitMessage("Applied preset: ${preset.name}")
    }

    fun deletePreset(preset: OutfitPresetEntity) {
        viewModelScope.launch {
            repository.deletePreset(preset)
            emitMessage("Preset removed.")
        }
    }

    fun deleteSavedLook(look: SavedLookEntity) {
        viewModelScope.launch {
            repository.deleteSavedLook(look)
            refreshStorageSize()
            emitMessage("Look deleted.")
        }
    }

    fun addBasePhotoFromUri(uri: Uri, label: String) {
        viewModelScope.launch {
            runCatching {
                val saved = repository.addBasePhotoFromUri(uri, label, preferences.value)
                refreshStorageSize()
                emitMessage("Photo saved (${formatKb(saved.fileSizeBytes)}).")
            }.onFailure {
                Log.e(TAG, "Failed saving base photo from URI", it)
                emitMessage("Could not import photo.")
            }
        }
    }

    fun addBasePhotoFromFile(file: File, label: String) {
        viewModelScope.launch {
            runCatching {
                val saved = repository.addBasePhotoFromFile(file, label, preferences.value)
                refreshStorageSize()
                emitMessage("Photo captured (${formatKb(saved.fileSizeBytes)}).")
            }.onFailure {
                Log.e(TAG, "Failed saving captured base photo", it)
                emitMessage("Could not save captured photo.")
            }
        }
    }

    fun deleteBasePhoto(photo: BasePhotoEntity) {
        viewModelScope.launch {
            repository.deleteBasePhoto(photo)
            refreshStorageSize()
            emitMessage("Photo deleted.")
        }
    }

    fun renameBasePhoto(photo: BasePhotoEntity, newLabel: String) {
        val clean = newLabel.trim().ifBlank { return }
        viewModelScope.launch {
            repository.renameBasePhoto(photo.id, clean)
            emitMessage("Photo renamed to \"$clean\".")
        }
    }

    fun addWardrobeItemFromUri(
        uri: Uri,
        name: String,
        category: WardrobeCategory,
        subType: String,
        styleTag: StyleTag,
        colorTag: String,
        brandTag: String,
        notes: String
    ) {
        viewModelScope.launch {
            runCatching {
                val saved = repository.addWardrobeItemFromUri(
                    uri, name, category, subType, styleTag, colorTag, brandTag, notes, preferences.value
                )
                refreshStorageSize()
                emitMessage("Added to ${category.label} (${formatKb(saved.fileSizeBytes)}).")
            }.onFailure {
                Log.e(TAG, "Failed adding wardrobe item from URI", it)
                emitMessage("Could not save wardrobe item.")
            }
        }
    }

    fun addWardrobeItemFromFile(
        file: File,
        name: String,
        category: WardrobeCategory,
        subType: String,
        styleTag: StyleTag,
        colorTag: String,
        brandTag: String,
        notes: String
    ) {
        viewModelScope.launch {
            runCatching {
                val saved = repository.addWardrobeItemFromFile(
                    file, name, category, subType, styleTag, colorTag, brandTag, notes, preferences.value
                )
                refreshStorageSize()
                emitMessage("Added to ${category.label} (${formatKb(saved.fileSizeBytes)}).")
            }.onFailure {
                Log.e(TAG, "Failed adding wardrobe item from camera", it)
                emitMessage("Could not save wardrobe item.")
            }
        }
    }

    fun deleteWardrobeItem(item: WardrobeItemEntity) {
        viewModelScope.launch {
            repository.deleteWardrobeItem(item)
            refreshStorageSize()
            emitMessage("Removed from wardrobe.")
        }
    }

    fun loadWebUrlPreview(rawUrl: String) {
        if (!networkMonitor.checkCurrentlyOnline()) {
            val msg = "You're offline. Reconnect to download images from the internet."
            _urlPreviewState.value = UrlPreviewUiState.Error(msg)
            emitMessage(msg)
            return
        }
        viewModelScope.launch {
            _urlPreviewState.value = UrlPreviewUiState.Loading
            try {
                val downloaded = repository.downloadWebImage(rawUrl)
                _urlPreviewState.value = UrlPreviewUiState.Ready(downloaded)
            } catch (e: WebImageImportException) {
                _urlPreviewState.value = UrlPreviewUiState.Error(e.message)
                emitMessage(e.message)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error downloading web image", e)
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not download image from that URL."
                _urlPreviewState.value = UrlPreviewUiState.Error(msg)
                emitMessage(msg)
            }
        }
    }

    fun clearUrlPreview() {
        _urlPreviewState.value = UrlPreviewUiState.Idle
    }

    fun searchOnlineItems(query: String) {
        viewModelScope.launch {
            _isSearchingWeb.value = true
            try {
                val response = repository.searchOnlineItems(
                    query = query,
                    isOnline = networkMonitor.checkCurrentlyOnline()
                )
                _webSearchResults.value = response.items
                _webSearchIsFallback.value = response.isFallback
                _webSearchProviderLabel.value = response.providerLabel
                _webSearchNotice.value = response.notice
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Web search failed", e)
                _webSearchResults.value = WebImageImporter.CURATED_FALLBACK_ITEMS
                _webSearchIsFallback.value = true
                _webSearchProviderLabel.value = "Curated Catalog"
                _webSearchNotice.value = "Search unavailable — showing curated samples."
            } finally {
                _isSearchingWeb.value = false
            }
        }
    }

    fun saveWebSearchSettings(provider: WebSearchProvider, apiKey: String, baseUrl: String) {
        repository.saveWebSearchSettings(provider, apiKey, baseUrl)
        emitMessage(
            if (apiKey.isBlank()) "Using built-in curated catalog."
            else "Search API key saved securely for ${provider.displayName}."
        )
        searchOnlineItems("")
    }

    fun clearWebSearchKey() {
        repository.clearWebSearchKey()
        emitMessage("Search API key cleared — using curated samples.")
        searchOnlineItems("")
    }

    fun downloadCatalogItemForImport(
        item: WebCatalogItem,
        onReady: (DownloadedWebImage?) -> Unit
    ) {
        if (item.localDrawableRes != null) {
            onReady(null)
            return
        }
        if (!networkMonitor.checkCurrentlyOnline()) {
            emitMessage("Offline — reconnect to download this online image.")
            return
        }
        viewModelScope.launch {
            _downloadingWebItemId.value = item.id
            try {
                val downloaded = repository.downloadWebImage(item.imageUrl)
                onReady(downloaded)
            } catch (e: WebImageImportException) {
                emitMessage(e.message)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed downloading catalog item", e)
                emitMessage("Could not download that image. Please try another item.")
            } finally {
                _downloadingWebItemId.value = null
            }
        }
    }

    fun addWardrobeItemFromBitmap(
        bitmap: android.graphics.Bitmap,
        name: String,
        category: WardrobeCategory,
        subType: String,
        styleTag: StyleTag,
        colorTag: String,
        brandTag: String,
        notes: String
    ) {
        viewModelScope.launch {
            runCatching {
                val saved = repository.addWardrobeItemFromBitmap(
                    bitmap, name, category, subType, styleTag, colorTag, brandTag, notes, preferences.value
                )
                refreshStorageSize()
                emitMessage("Imported to ${category.label} (${formatKb(saved.fileSizeBytes)}) — saved offline.")
            }.onFailure {
                Log.e(TAG, "Failed saving imported web bitmap", it)
                emitMessage("Could not save imported image locally.")
            }.also {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    fun addWardrobeItemFromDrawable(
        drawableResId: Int,
        name: String,
        category: WardrobeCategory,
        subType: String,
        styleTag: StyleTag,
        colorTag: String,
        brandTag: String,
        notes: String
    ) {
        viewModelScope.launch {
            runCatching {
                val saved = repository.addWardrobeItemFromDrawable(
                    drawableResId, name, category, subType, styleTag, colorTag, brandTag, notes, preferences.value
                )
                refreshStorageSize()
                emitMessage("Imported to ${category.label} (${formatKb(saved.fileSizeBytes)}) — saved offline.")
            }.onFailure {
                Log.e(TAG, "Failed saving curated catalog drawable", it)
                emitMessage("Could not save catalog item locally.")
            }
        }
    }

    /**
     * Downloads and saves a batch of online or curated catalog items with controlled concurrency (max 2),
     * skipping duplicates already in the Wardrobe and continuing gracefully if individual items fail.
     */
    fun startBulkImport(
        items: List<WebCatalogItem>,
        sectionLabel: String,
        fallbackCategory: WardrobeCategory = WardrobeCategory.TOPS,
        fallbackStyleTag: StyleTag = StyleTag.CASUAL
    ) {
        if (items.isEmpty()) {
            emitMessage("No items available to import in $sectionLabel.")
            return
        }
        if (bulkImportJob?.isActive == true) {
            emitMessage("A batch import is already running.")
            return
        }

        val hasRemoteItems = items.any { it.localDrawableRes == null && it.imageUrl.isNotBlank() }
        if (hasRemoteItems && !networkMonitor.checkCurrentlyOnline()) {
            val msg = "You're offline. Reconnect to download remote items."
            emitMessage(msg)
            if (items.none { it.localDrawableRes != null }) return
        }

        val prefsSnapshot = preferences.value
        val existingKeys = BulkImportMatcher.buildExistingSourceKeys(wardrobeItems.value)
        val total = items.size

        bulkImportJob = viewModelScope.launch {
            val stateMutex = Mutex()
            val seenKeys = existingKeys.toMutableSet()
            val semaphore = Semaphore(permits = 2)

            var completed = 0
            var imported = 0
            var skipped = 0
            var failed = 0
            var cancelled = false

            _bulkImportState.value = BulkImportUiState.Running(
                sectionLabel = sectionLabel,
                total = total,
                completed = 0,
                imported = 0,
                skipped = 0,
                failed = 0,
                currentItemTitle = items.first().title
            )

            try {
                supervisorScope {
                    items.map { item ->
                        async {
                            semaphore.withPermit {
                                val resolvedCat = BulkImportMatcher.resolveCategory(item, fallbackCategory)
                                val resolvedStyle = BulkImportMatcher.resolveStyleTag(item, fallbackStyleTag)
                                val duplicate = stateMutex.withLock {
                                    if (BulkImportMatcher.isDuplicate(item, seenKeys)) {
                                        true
                                    } else {
                                        seenKeys.add(BulkImportMatcher.sourceKeyFor(item))
                                        seenKeys.add(BulkImportMatcher.nameCategoryKey(item.title, resolvedCat.id))
                                        false
                                    }
                                }

                                if (duplicate) {
                                    stateMutex.withLock {
                                        skipped++
                                        completed++
                                        _bulkImportState.value = BulkImportUiState.Running(
                                            sectionLabel = sectionLabel,
                                            total = total,
                                            completed = completed,
                                            imported = imported,
                                            skipped = skipped,
                                            failed = failed,
                                            currentItemTitle = "Skipped: ${item.title}"
                                        )
                                    }
                                    return@withPermit
                                }

                                stateMutex.withLock {
                                    _bulkImportState.value = BulkImportUiState.Running(
                                        sectionLabel = sectionLabel,
                                        total = total,
                                        completed = completed,
                                        imported = imported,
                                        skipped = skipped,
                                        failed = failed,
                                        currentItemTitle = item.title
                                    )
                                }

                                val itemNotes = BulkImportMatcher.sourceTagForNotes(item)
                                val savedOk = try {
                                    if (item.localDrawableRes != null) {
                                        repository.addWardrobeItemFromDrawable(
                                            drawableResId = item.localDrawableRes,
                                            name = item.title,
                                            category = resolvedCat,
                                            subType = item.suggestedSubType,
                                            styleTag = resolvedStyle,
                                            colorTag = item.suggestedColor,
                                            brandTag = item.suggestedBrand,
                                            notes = itemNotes,
                                            prefs = prefsSnapshot
                                        )
                                    } else {
                                        val downloaded = repository.downloadWebImage(
                                            rawUrl = item.imageUrl,
                                            maxDimensionPx = WebImageImporter.MAX_IMPORT_DIMENSION_PX
                                        )
                                        try {
                                            repository.addWardrobeItemFromBitmap(
                                                bitmap = downloaded.bitmap,
                                                name = item.title,
                                                category = resolvedCat,
                                                subType = item.suggestedSubType,
                                                styleTag = resolvedStyle,
                                                colorTag = item.suggestedColor,
                                                brandTag = item.suggestedBrand,
                                                notes = itemNotes,
                                                prefs = prefsSnapshot
                                            )
                                        } finally {
                                            if (!downloaded.bitmap.isRecycled) {
                                                downloaded.bitmap.recycle()
                                            }
                                        }
                                    }
                                    true
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    Log.w(TAG, "Bulk import failed for '${item.title}'", e)
                                    false
                                }

                                stateMutex.withLock {
                                    if (savedOk) imported++ else failed++
                                    completed++
                                    _bulkImportState.value = BulkImportUiState.Running(
                                        sectionLabel = sectionLabel,
                                        total = total,
                                        completed = completed,
                                        imported = imported,
                                        skipped = skipped,
                                        failed = failed,
                                        currentItemTitle = item.title
                                    )
                                }
                            }
                        }
                    }.awaitAll()
                }
            } catch (e: CancellationException) {
                cancelled = true
                throw e
            } finally {
                val summary = BulkImportUiState.Finished(
                    sectionLabel = sectionLabel,
                    total = total,
                    imported = imported,
                    skipped = skipped,
                    failed = failed,
                    cancelled = cancelled
                )
                _bulkImportState.value = summary
                refreshStorageSize()
                emitMessage(summary.summaryMessage())
            }
        }
    }

    fun cancelBulkImport() {
        bulkImportJob?.cancel()
        bulkImportJob = null
    }

    fun dismissBulkImportSummary() {
        if (_bulkImportState.value is BulkImportUiState.Finished) {
            _bulkImportState.value = BulkImportUiState.Idle
        }
    }

    fun setMaxImageSize(sizePx: Int) {
        viewModelScope.launch { repository.setMaxImageSizePx(sizePx) }
    }

    fun setJpegQuality(quality: Int) {
        viewModelScope.launch { repository.setJpegQuality(quality) }
    }

    fun setFitPreference(fitPreference: FitPreference) {
        viewModelScope.launch { repository.setFitPreference(fitPreference) }
    }

    fun setIncludeWatermark(enabled: Boolean) {
        viewModelScope.launch { repository.setIncludeWatermark(enabled) }
    }

    fun clearTempCache() {
        viewModelScope.launch {
            val freed = repository.clearTempCache()
            refreshStorageSize()
            emitMessage("Cleared ${formatKb(freed)} temporary cache.")
        }
    }

    fun createCameraTempFile(): File = repository.createCameraTempFile()

    fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun refreshStorageSize() {
        viewModelScope.launch {
            _storageBytes.value = repository.getTotalStorageBytes()
        }
    }

    override fun onCleared() {
        networkMonitor.unregister()
        super.onCleared()
    }

    companion object {
        private const val TAG = "AtelierViewModel"

        fun formatKb(bytes: Long): String {
            return if (bytes >= 1_048_576L) {
                String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
            } else {
                "${(bytes / 1024L).coerceAtLeast(1)} KB"
            }
        }

        fun provideFactory(
            repository: AtelierRepository,
            networkMonitor: NetworkMonitor
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AtelierViewModel(repository, networkMonitor)
            }
        }
    }
}
