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
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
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

    val apiConfig: StateFlow<ApiConfigSnapshot> = repository.apiConfigSnapshot

    private val _connectionTestState = MutableStateFlow<ConnectionTestUiState>(ConnectionTestUiState.Idle)
    val connectionTestState: StateFlow<ConnectionTestUiState> = _connectionTestState.asStateFlow()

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
        val willRunDemo = repository.isCurrentlyDemoFallback()
        if (!willRunDemo && !networkMonitor.checkCurrentlyOnline()) {
            _tryOnState.value = TryOnUiState.Error(
                message = "You're offline. Reconnect for live AI try-on, or switch to Demo Mode in Settings to preview locally.",
                isOffline = true
            )
            emitMessage("No internet connection.")
            return
        }

        val currentPrefs = preferences.value
        val activeProvider = apiConfig.value.provider.displayName
        viewModelScope.launch {
            val loadingText = if (willRunDemo) {
                "Building Demo Preview (${outfit.count} piece(s))…"
            } else {
                "Fitting ${outfit.count} piece(s) via $activeProvider…"
            }
            _tryOnState.value = TryOnUiState.Loading(loadingText)
            try {
                val runResult = repository.runVirtualTryOn(
                    basePhoto = base,
                    items = outfit.selectedItems,
                    fitPreference = currentPrefs.fitPreference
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
                if (runResult.isDemoMode) {
                    emitMessage("Demo Preview ready — add an API key or use Firebase AI for live rendering.")
                } else {
                    requestStyleNote(outfit.selectedItems, currentPrefs.fitPreference, silent = true)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Try-on generation timed out", e)
                _tryOnState.value = TryOnUiState.Error(
                    "Virtual try-on timed out after 60s. Please retry with fewer pieces or a stronger connection."
                )
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Try-on quota exceeded", e)
                _tryOnState.value = TryOnUiState.Error(
                    "AI generation quota reached (HTTP 429). Please try again shortly."
                )
            } catch (e: TryOnApiException) {
                Log.e(TAG, "REST try-on failed (HTTP ${e.httpCode})", e)
                _tryOnState.value = TryOnUiState.Error(e.message)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Try-on generation failed", e)
                _tryOnState.value = TryOnUiState.Error(
                    e.localizedMessage ?: "Virtual try-on failed. Please try again."
                )
            }
        }
    }

    /**
     * One-tap local preview simulation that leaves the user's saved provider & API key untouched.
     */
    fun previewInDemoMode() {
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
                emitMessage("Local Demo Preview ready.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Demo preview failed", e)
                _tryOnState.value = TryOnUiState.Error(
                    e.localizedMessage ?: "Could not render Demo Preview."
                )
            }
        }
    }

    fun saveApiSettings(
        provider: TryOnProvider,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ) {
        repository.saveApiSettings(provider, apiKey, baseUrl, modelId)
        _connectionTestState.value = ConnectionTestUiState.Idle
        emitMessage(
            if (provider.requiresApiKey && apiKey.isBlank()) {
                "Saved. No key entered — Demo Mode fallback active."
            } else {
                "API settings saved securely."
            }
        )
    }

    fun clearApiKey() {
        repository.clearApiKey()
        _connectionTestState.value = ConnectionTestUiState.Idle
        emitMessage("Saved API key removed.")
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

    fun requestStyleNote(
        items: List<WardrobeItemEntity> = _selectedOutfit.value.selectedItems,
        fitPreference: FitPreference = preferences.value.fitPreference,
        silent: Boolean = false
    ) {
        if (items.isEmpty()) {
            if (!silent) emitMessage("Select pieces first to get styling notes.")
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
