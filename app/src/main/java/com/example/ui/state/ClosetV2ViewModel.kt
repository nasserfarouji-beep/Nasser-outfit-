package com.example.ui.state

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AppV2Preferences
import com.example.data.local.AtelierDao
import com.example.data.local.ImageStorageManager
import com.example.data.local.PlannedOutfitEntity
import com.example.data.local.V2PreferencesDataStore
import com.example.data.local.WardrobeItemEntity
import com.example.data.local.WishlistItemEntity
import com.example.data.model.EquippedGarment
import com.example.data.model.GarmentCatalogItem
import com.example.data.model.GarmentHistoryState
import com.example.data.model.GarmentLibrary
import com.example.data.model.GarmentMaterial
import com.example.data.model.GarmentPattern
import com.example.data.model.GarmentZone
import com.example.data.model.MannequinConfig
import com.example.data.model.MannequinProfile
import com.example.data.model.WardrobeCategory
import com.example.data.network.OpenMeteoService
import com.example.data.network.SuitcaseGenerator
import com.example.data.network.WeatherSnapshot
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ClosetV2ViewModel(
    private val dao: AtelierDao,
    private val v2Prefs: V2PreferencesDataStore,
    private val imageStorage: ImageStorageManager,
    private val weatherService: OpenMeteoService = OpenMeteoService()
) : ViewModel() {

    val prefs: StateFlow<AppV2Preferences> = v2Prefs.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppV2Preferences())

    val plannedOutfits: StateFlow<List<PlannedOutfitEntity>> = dao.observePlannedOutfits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val wishlist: StateFlow<List<WishlistItemEntity>> = dao.observeWishlist()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _garmentHistory = MutableStateFlow(
        GarmentHistoryState(
            present = listOfNotNull(
                GarmentLibrary.findById("tp_crew")?.let { toEquipped(it, AppLanguage.FR) },
                GarmentLibrary.findById("ow_blazer")?.let { toEquipped(it, AppLanguage.FR) },
                GarmentLibrary.findById("bt_tailored")?.let { toEquipped(it, AppLanguage.FR) },
                GarmentLibrary.findById("ft_sneakers_low")?.let { toEquipped(it, AppLanguage.FR) }
            )
        )
    )
    val garmentHistory: StateFlow<GarmentHistoryState> = _garmentHistory.asStateFlow()

    private val _selectedGarmentZone = MutableStateFlow(GarmentZone.TOPS)
    val selectedGarmentZone: StateFlow<GarmentZone> = _selectedGarmentZone.asStateFlow()

    private val _activeEditGarmentId = MutableStateFlow<String?>(null)
    val activeEditGarmentId: StateFlow<String?> = _activeEditGarmentId.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherSnapshot?>(null)
    val weatherState: StateFlow<WeatherSnapshot?> = _weatherState.asStateFlow()

    private val _weatherLoading = MutableStateFlow(false)
    val weatherLoading: StateFlow<Boolean> = _weatherLoading.asStateFlow()

    private val _weatherError = MutableStateFlow<String?>(null)
    val weatherError: StateFlow<String?> = _weatherError.asStateFlow()

    private val _packingList = MutableStateFlow<List<SuitcaseGenerator.PackingEntry>>(emptyList())
    val packingList: StateFlow<List<SuitcaseGenerator.PackingEntry>> = _packingList.asStateFlow()

    private val _showOnboardingOverride = MutableStateFlow(false)
    val showOnboardingOverride: StateFlow<Boolean> = _showOnboardingOverride.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _pendingSnapshotPath = MutableStateFlow<String?>(null)
    val pendingSnapshotPath: StateFlow<String?> = _pendingSnapshotPath.asStateFlow()

    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { v2Prefs.setLanguage(lang) }
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { v2Prefs.setThemeMode(mode) }
    fun setAmoledBlack(enabled: Boolean) = viewModelScope.launch { v2Prefs.setAmoledBlack(enabled) }
    fun setUseMetricUnits(metric: Boolean) = viewModelScope.launch { v2Prefs.setUseMetricUnits(metric) }
    fun setFavoriteStyles(stylesCsv: String) = viewModelScope.launch { v2Prefs.setFavoriteStyles(stylesCsv) }
    fun setAiConsentGranted(granted: Boolean) = viewModelScope.launch { v2Prefs.setAiConsentGranted(granted) }
    fun setQuickBubblePosition(x: Float, y: Float) = viewModelScope.launch { v2Prefs.setQuickBubblePosition(x, y) }

    fun completeOnboarding() {
        _showOnboardingOverride.value = false
        viewModelScope.launch { v2Prefs.setOnboardingCompleted(true) }
    }

    fun replayOnboarding() {
        _showOnboardingOverride.value = true
    }

    fun updateMannequin(transform: (MannequinConfig) -> MannequinConfig) {
        val next = transform(prefs.value.mannequin)
        // Strip swimwear if switching to child profile (§7.1)
        if (next.profile.isChild) {
            val cleaned = _garmentHistory.value.present.filter { it.zone != GarmentZone.SWIMWEAR }
            if (cleaned.size != _garmentHistory.value.present.size) {
                _garmentHistory.value = _garmentHistory.value.push(cleaned)
            }
        }
        viewModelScope.launch { v2Prefs.saveMannequinConfig(next) }
    }

    fun selectGarmentZone(zone: GarmentZone) {
        _selectedGarmentZone.value = zone
    }

    fun equipCatalogItem(item: GarmentCatalogItem, lang: AppLanguage) {
        val profile = prefs.value.mannequin.profile
        if (item.adultsOnly && profile.isChild) return
        val equipped = toEquipped(item, lang)
        val next = GarmentLibrary.applyEquip(_garmentHistory.value.present, equipped)
        _garmentHistory.value = _garmentHistory.value.push(next)
        _activeEditGarmentId.value = equipped.catalogId
    }

    fun equipFromWardrobe(item: WardrobeItemEntity, lang: AppLanguage) {
        val equipped = GarmentLibrary.mapWardrobeItemTo3D(item, lang)
        val next = GarmentLibrary.applyEquip(_garmentHistory.value.present, equipped)
        _garmentHistory.value = _garmentHistory.value.push(next)
        _activeEditGarmentId.value = equipped.catalogId
    }

    fun removeEquipped(catalogId: String) {
        val next = _garmentHistory.value.present.filterNot { it.catalogId == catalogId }
        _garmentHistory.value = _garmentHistory.value.push(next)
        if (_activeEditGarmentId.value == catalogId) _activeEditGarmentId.value = next.lastOrNull()?.catalogId
    }

    fun selectActiveEditGarment(catalogId: String) {
        _activeEditGarmentId.value = catalogId
    }

    fun updateActiveGarmentStyle(
        colorHex: String? = null,
        pattern: GarmentPattern? = null,
        material: GarmentMaterial? = null
    ) {
        val targetId = _activeEditGarmentId.value ?: _garmentHistory.value.present.lastOrNull()?.catalogId ?: return
        val next = _garmentHistory.value.present.map { g ->
            if (g.catalogId == targetId) {
                g.copy(
                    colorHex = colorHex ?: g.colorHex,
                    pattern = pattern ?: g.pattern,
                    material = material ?: g.material
                )
            } else g
        }
        _garmentHistory.value = _garmentHistory.value.push(next)
    }

    fun undoGarment() {
        _garmentHistory.value = _garmentHistory.value.undo()
    }

    fun redoGarment() {
        _garmentHistory.value = _garmentHistory.value.redo()
    }

    fun randomize3DOutfit(lang: AppLanguage) {
        val profile = prefs.value.mannequin.profile
        val zones = listOf(GarmentZone.TOPS, GarmentZone.OUTERWEAR, GarmentZone.BOTTOMS, GarmentZone.FEET)
        var list = emptyList<EquippedGarment>()
        val useMoroccan = (0..4).random() == 0
        if (useMoroccan) {
            GarmentLibrary.forZone(GarmentZone.MOROCCAN, profile).randomOrNull()?.let {
                list = GarmentLibrary.applyEquip(list, toEquipped(it, lang))
            }
        } else {
            zones.forEach { z ->
                GarmentLibrary.forZone(z, profile).randomOrNull()?.let {
                    list = GarmentLibrary.applyEquip(list, toEquipped(it, lang))
                }
            }
        }
        GarmentLibrary.forZone(GarmentZone.FACE, profile).randomOrNull()?.let {
            if ((0..1).random() == 0) list = GarmentLibrary.applyEquip(list, toEquipped(it, lang))
        }
        _garmentHistory.value = _garmentHistory.value.push(list)
    }

    fun applyWeatherOutfit(lang: AppLanguage) {
        val ids = _weatherState.value?.suggestedZoneItems()
            ?: listOf("tp_crew", "ow_blazer", "bt_jean_straight", "ft_sneakers_low")
        var list = emptyList<EquippedGarment>()
        ids.forEach { id ->
            GarmentLibrary.findById(id)?.let { item ->
                list = GarmentLibrary.applyEquip(list, toEquipped(item, lang))
            }
        }
        _garmentHistory.value = _garmentHistory.value.push(list)
    }

    fun setBackgroundPhotoFromUri(context: Context, uri: Uri) = viewModelScope.launch {
        val dataUrl = withContext(Dispatchers.IO) {
            runCatching {
                val bmp = imageStorage.loadBitmapFromUriSafe(uri, 720) ?: return@runCatching ""
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 78, out)
                bmp.recycle()
                "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }.getOrDefault("")
        }
        if (dataUrl.isNotEmpty()) {
            updateMannequin {
                it.copy(
                    background = com.example.data.model.StudioBackground.PHOTO,
                    photoBgDataUrl = dataUrl
                )
            }
        }
    }

    fun handle3DSnapshot(bitmap: Bitmap, successMessage: String) = viewModelScope.launch {
        val saved = withContext(Dispatchers.IO) {
            runCatching {
                val savedLocal = imageStorage.saveGeneratedLookBitmap(bitmap, 92, includeWatermark = true)
                imageStorage.exportToGallery(savedLocal.filePath, "Nasser3D_${System.currentTimeMillis()}")
                _pendingSnapshotPath.value = savedLocal.filePath
                savedLocal.filePath
            }.getOrNull()
        }
        if (saved != null) _toastEvents.tryEmit(successMessage)
    }

    // Wardrobe v2 helpers
    fun toggleFavorite(item: WardrobeItemEntity) = viewModelScope.launch {
        dao.setWardrobeFavorite(item.id, !item.isFavorite)
    }

    fun markWornToday(item: WardrobeItemEntity) = viewModelScope.launch {
        dao.incrementWearCount(item.id, System.currentTimeMillis())
        _toastEvents.tryEmit("+1 ${item.name}")
    }

    fun updateItemPrice(itemId: Long, price: Double) = viewModelScope.launch {
        dao.updateWardrobePrice(itemId, price.coerceAtLeast(0.0))
    }

    // Planning & Weather
    fun refreshWeather(city: String) {
        val clean = city.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            v2Prefs.setWeatherCity(clean)
            _weatherLoading.value = true
            _weatherError.value = null
            weatherService.fetchWeatherForCity(clean)
                .onSuccess { _weatherState.value = it }
                .onFailure { _weatherError.value = it.message ?: "Network error" }
            _weatherLoading.value = false
        }
    }

    fun addPlannedOutfit(dateIso: String, title: String, itemSummary: String, occasion: String = "") =
        viewModelScope.launch {
            if (title.isBlank()) return@launch
            dao.insertPlannedOutfit(
                PlannedOutfitEntity(
                    dateIso = dateIso,
                    title = title.trim(),
                    itemSummary = itemSummary.trim(),
                    occasion = occasion.trim()
                )
            )
        }

    fun togglePlanWorn(plan: PlannedOutfitEntity) = viewModelScope.launch {
        dao.setPlanWorn(plan.id, !plan.worn)
    }

    fun deletePlannedOutfit(plan: PlannedOutfitEntity) = viewModelScope.launch {
        dao.deletePlannedOutfit(plan)
    }

    // Suitcase
    fun buildSuitcase(destination: String, days: Int, lang: AppLanguage) {
        _packingList.value = SuitcaseGenerator.generate(destination, days, _weatherState.value, lang)
    }

    fun togglePackingEntry(index: Int) {
        _packingList.value = _packingList.value.mapIndexed { i, entry ->
            if (i == index) entry.copy(checked = !entry.checked) else entry
        }
    }

    fun addCustomPackingEntry(title: String) {
        if (title.isBlank()) return
        _packingList.value = _packingList.value + SuitcaseGenerator.PackingEntry(title.trim(), "Perso")
    }

    // Wishlist
    fun addWishlistItem(name: String, category: WardrobeCategory, notes: String = "") = viewModelScope.launch {
        if (name.isBlank()) return@launch
        dao.insertWishlistItem(
            WishlistItemEntity(name = name.trim(), category = category.id, notes = notes.trim())
        )
    }

    fun toggleWishlistPurchased(item: WishlistItemEntity) = viewModelScope.launch {
        dao.setWishlistPurchased(item.id, !item.purchased)
    }

    fun deleteWishlistItem(item: WishlistItemEntity) = viewModelScope.launch {
        dao.deleteWishlistItem(item)
    }

    // Local JSON Backup
    fun exportJsonBackup(
        context: Context,
        wardrobe: List<WardrobeItemEntity>,
        msg: String
    ) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val root = JSONObject().apply {
                    put("app", "Nasser Outfit")
                    put("version", "2.0")
                    put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))
                    put("language", prefs.value.language.code)
                    put("theme", prefs.value.themeMode.id)
                    put("wardrobeCount", wardrobe.size)
                    put("items", JSONArray().apply {
                        wardrobe.forEach { item ->
                            put(
                                JSONObject().apply {
                                    put("name", item.name)
                                    put("category", item.category)
                                    put("styleTag", item.styleTag)
                                    put("colorTag", item.colorTag)
                                    put("price", item.priceAmount)
                                    put("wearCount", item.wearCount)
                                    put("favorite", item.isFavorite)
                                }
                            )
                        }
                    })
                }
                val file = File(context.filesDir, "nasser_outfit_backup_v2.json")
                file.writeText(root.toString(2))
                true
            }.getOrDefault(false)
        }
        if (ok) _toastEvents.tryEmit(msg)
    }

    private fun toEquipped(item: GarmentCatalogItem, lang: AppLanguage): EquippedGarment =
        EquippedGarment(
            catalogId = item.id,
            zone = item.zone,
            meshType = item.meshType,
            label = item.label(lang),
            colorHex = item.defaultColorHex,
            pattern = item.defaultPattern,
            material = item.defaultMaterial
        )

    companion object {
        fun provideFactory(
            dao: AtelierDao,
            v2Prefs: V2PreferencesDataStore,
            imageStorage: ImageStorageManager
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ClosetV2ViewModel(dao, v2Prefs, imageStorage)
            }
        }
    }
}
