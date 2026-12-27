package com.example.data.repository

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import com.example.data.ai.ApiConfig
import com.example.data.ai.ApiConfigSnapshot
import com.example.data.ai.ConnectionTestResult
import com.example.data.ai.FirebaseInitStatus
import com.example.data.ai.FirebaseRuntimeState
import com.example.data.ai.GarmentBitmapInput
import com.example.data.ai.TryOnProvider
import com.example.data.ai.TryOnServiceRouter
import com.example.data.ai.VirtualTryOnService
import com.example.data.local.AtelierDao
import com.example.data.local.BasePhotoEntity
import com.example.data.local.ImageStorageManager
import com.example.data.local.OutfitPresetEntity
import com.example.data.local.SavedImageResult
import com.example.data.local.SavedLookEntity
import com.example.data.local.SecureApiKeyStore
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.WardrobeItemEntity
import com.example.data.model.FitPreference
import com.example.data.model.OutfitStyleNote
import com.example.data.model.StyleTag
import com.example.data.model.UserPreferences
import com.example.data.model.WardrobeCategory
import com.example.data.web.DownloadedWebImage
import com.example.data.web.WebImageImporter
import com.example.data.web.WebSearchConfig
import com.example.data.web.WebSearchProvider
import com.example.data.web.WebSearchResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File

data class TryOnRunResult(
    val bitmap: Bitmap,
    val tempFilePath: String,
    val isDemoMode: Boolean,
    val providerName: String
)

class AtelierRepository(
    private val dao: AtelierDao,
    private val preferencesDataStore: UserPreferencesDataStore,
    val imageStorage: ImageStorageManager,
    private val aiService: VirtualTryOnService,
    private val secureApiKeyStore: SecureApiKeyStore,
    private val tryOnRouter: TryOnServiceRouter = TryOnServiceRouter(aiService),
    private val webImageImporter: WebImageImporter = WebImageImporter()
) {
    val basePhotos: Flow<List<BasePhotoEntity>> = dao.observeBasePhotos()
    val wardrobeItems: Flow<List<WardrobeItemEntity>> = dao.observeWardrobeItems()
    val savedLooks: Flow<List<SavedLookEntity>> = dao.observeSavedLooks()
    val presets: Flow<List<OutfitPresetEntity>> = dao.observePresets()
    val preferences: Flow<UserPreferences> = preferencesDataStore.preferences
    val apiConfigSnapshot: StateFlow<ApiConfigSnapshot> = secureApiKeyStore.configSnapshot
    val webSearchConfig: StateFlow<WebSearchConfig> = secureApiKeyStore.webSearchConfig
    val firebaseStatus: StateFlow<FirebaseInitStatus> = FirebaseRuntimeState.status

    suspend fun seedStarterAssetsIfEmpty() = withContext(Dispatchers.IO) {
        val spec = ImageStorageManager.starterResources()
        var starterPhotoId = -1L

        if (dao.countBasePhotos() == 0) {
            val savedModel = imageStorage.saveDrawableAsLocalFile(
                drawableResId = spec.studioModelDrawable,
                isWardrobeItem = false,
                fileNamePrefix = "studio_model"
            )
            starterPhotoId = dao.insertBasePhoto(
                BasePhotoEntity(
                    label = "Studio Sample",
                    filePath = savedModel.filePath,
                    fileSizeBytes = savedModel.fileSizeBytes,
                    isSample = true
                )
            )
            preferencesDataStore.setActiveBasePhotoId(starterPhotoId)
        }

        if (dao.countWardrobeItems() == 0) {
            val blazer = imageStorage.saveDrawableAsLocalFile(
                drawableResId = spec.blazerDrawable,
                isWardrobeItem = true,
                fileNamePrefix = "starter_blazer"
            )
            val trousers = imageStorage.saveDrawableAsLocalFile(
                drawableResId = spec.trousersDrawable,
                isWardrobeItem = true,
                fileNamePrefix = "starter_trousers"
            )
            val sneakers = imageStorage.saveDrawableAsLocalFile(
                drawableResId = spec.sneakersDrawable,
                isWardrobeItem = true,
                fileNamePrefix = "starter_sneakers"
            )

            val topId = dao.insertWardrobeItem(
                WardrobeItemEntity(
                    name = "Camel Cashmere Blazer",
                    category = WardrobeCategory.TOPS.id,
                    subType = "Blazer",
                    styleTag = StyleTag.SMART_FORMAL.id,
                    colorTag = "Camel",
                    brandTag = "Nasser Edit",
                    notes = "Double-breasted structured wool blend",
                    filePath = blazer.filePath,
                    fileSizeBytes = blazer.fileSizeBytes,
                    isSample = true
                )
            )
            val bottomId = dao.insertWardrobeItem(
                WardrobeItemEntity(
                    name = "Pleated Wide Trousers",
                    category = WardrobeCategory.BOTTOMS.id,
                    subType = "Trousers",
                    styleTag = StyleTag.MINIMALIST.id,
                    colorTag = "Obsidian",
                    brandTag = "Nasser Edit",
                    notes = "High-waisted tailored drape",
                    filePath = trousers.filePath,
                    fileSizeBytes = trousers.fileSizeBytes,
                    isSample = true
                )
            )
            val shoesId = dao.insertWardrobeItem(
                WardrobeItemEntity(
                    name = "Ivory Leather Sneakers",
                    category = WardrobeCategory.SHOES.id,
                    subType = "Sneakers",
                    styleTag = StyleTag.CASUAL.id,
                    colorTag = "Ivory",
                    brandTag = "Nasser Edit",
                    notes = "Low-top minimalist grain leather",
                    filePath = sneakers.filePath,
                    fileSizeBytes = sneakers.fileSizeBytes,
                    isSample = true
                )
            )

            if (dao.countPresets() == 0) {
                dao.insertPreset(
                    OutfitPresetEntity(
                        name = "Gallery Smart Casual",
                        topId = topId,
                        bottomOrOutfitId = bottomId,
                        shoesId = shoesId,
                        accessoryIdsCsv = ""
                    )
                )
            }
        }
    }

    suspend fun addBasePhotoFromUri(
        uri: Uri,
        label: String,
        prefs: UserPreferences
    ): BasePhotoEntity {
        val resolvedLabel = label.trim().ifBlank { "My Photo" }
        val saved = imageStorage.saveCompressedFromUri(
            uri = uri,
            isWardrobeItem = false,
            maxDimensionPx = prefs.maxImageSizePx,
            jpegQuality = prefs.jpegQuality
        )
        val id = dao.insertBasePhoto(
            BasePhotoEntity(
                label = resolvedLabel,
                filePath = saved.filePath,
                fileSizeBytes = saved.fileSizeBytes
            )
        )
        preferencesDataStore.setActiveBasePhotoId(id)
        return BasePhotoEntity(id, resolvedLabel, saved.filePath, saved.fileSizeBytes)
    }

    suspend fun addBasePhotoFromFile(
        file: File,
        label: String,
        prefs: UserPreferences
    ): BasePhotoEntity {
        val resolvedLabel = label.trim().ifBlank { "Camera Photo" }
        val saved = imageStorage.saveCompressedFromFile(
            sourceFile = file,
            isWardrobeItem = false,
            maxDimensionPx = prefs.maxImageSizePx,
            jpegQuality = prefs.jpegQuality
        )
        val id = dao.insertBasePhoto(
            BasePhotoEntity(
                label = resolvedLabel,
                filePath = saved.filePath,
                fileSizeBytes = saved.fileSizeBytes
            )
        )
        preferencesDataStore.setActiveBasePhotoId(id)
        return BasePhotoEntity(id, resolvedLabel, saved.filePath, saved.fileSizeBytes)
    }

    suspend fun deleteBasePhoto(photo: BasePhotoEntity) {
        dao.deleteBasePhoto(photo)
        imageStorage.deleteFileQuietly(photo.filePath)
    }

    suspend fun renameBasePhoto(photoId: Long, newLabel: String) {
        val clean = newLabel.trim().ifBlank { "My Photo" }
        dao.renameBasePhoto(photoId, clean)
    }

    suspend fun addWardrobeItemFromUri(
        uri: Uri,
        name: String,
        category: WardrobeCategory,
        subType: String,
        styleTag: StyleTag,
        colorTag: String,
        brandTag: String,
        notes: String,
        prefs: UserPreferences
    ): SavedImageResult {
        val saved = imageStorage.saveCompressedFromUri(
            uri = uri,
            isWardrobeItem = true,
            maxDimensionPx = prefs.maxImageSizePx,
            jpegQuality = prefs.jpegQuality
        )
        dao.insertWardrobeItem(
            WardrobeItemEntity(
                name = name.trim().ifBlank { subType.ifBlank { category.shortLabel } },
                category = category.id,
                subType = subType.trim(),
                styleTag = if (styleTag == StyleTag.ALL) StyleTag.CASUAL.id else styleTag.id,
                colorTag = colorTag.trim(),
                brandTag = brandTag.trim(),
                notes = notes.trim(),
                filePath = saved.filePath,
                fileSizeBytes = saved.fileSizeBytes
            )
        )
        return saved
    }

    suspend fun addWardrobeItemFromFile(
        file: File,
        name: String,
        category: WardrobeCategory,
        subType: String,
        styleTag: StyleTag,
        colorTag: String,
        brandTag: String,
        notes: String,
        prefs: UserPreferences
    ): SavedImageResult {
        val saved = imageStorage.saveCompressedFromFile(
            sourceFile = file,
            isWardrobeItem = true,
            maxDimensionPx = prefs.maxImageSizePx,
            jpegQuality = prefs.jpegQuality
        )
        dao.insertWardrobeItem(
            WardrobeItemEntity(
                name = name.trim().ifBlank { subType.ifBlank { category.shortLabel } },
                category = category.id,
                subType = subType.trim(),
                styleTag = if (styleTag == StyleTag.ALL) StyleTag.CASUAL.id else styleTag.id,
                colorTag = colorTag.trim(),
                brandTag = brandTag.trim(),
                notes = notes.trim(),
                filePath = saved.filePath,
                fileSizeBytes = saved.fileSizeBytes
            )
        )
        return saved
    }

    suspend fun addWardrobeItemFromBitmap(
        bitmap: Bitmap,
        name: String,
        category: WardrobeCategory,
        subType: String,
        styleTag: StyleTag,
        colorTag: String,
        brandTag: String,
        notes: String,
        prefs: UserPreferences
    ): SavedImageResult {
        val safeMax = prefs.maxImageSizePx.coerceAtMost(WebImageImporter.MAX_IMPORT_DIMENSION_PX)
        val saved = imageStorage.saveCompressedFromBitmap(
            bitmap = bitmap,
            isWardrobeItem = true,
            maxDimensionPx = safeMax,
            jpegQuality = prefs.jpegQuality
        )
        dao.insertWardrobeItem(
            WardrobeItemEntity(
                name = name.trim().ifBlank { subType.ifBlank { category.shortLabel } },
                category = category.id,
                subType = subType.trim(),
                styleTag = if (styleTag == StyleTag.ALL) StyleTag.CASUAL.id else styleTag.id,
                colorTag = colorTag.trim(),
                brandTag = brandTag.trim(),
                notes = notes.trim(),
                filePath = saved.filePath,
                fileSizeBytes = saved.fileSizeBytes
            )
        )
        return saved
    }

    suspend fun addWardrobeItemFromDrawable(
        drawableResId: Int,
        name: String,
        category: WardrobeCategory,
        subType: String,
        styleTag: StyleTag,
        colorTag: String,
        brandTag: String,
        notes: String,
        prefs: UserPreferences
    ): SavedImageResult {
        val safeMax = prefs.maxImageSizePx.coerceAtMost(WebImageImporter.MAX_IMPORT_DIMENSION_PX)
        val saved = imageStorage.saveCompressedFromDrawableAny(
            drawableResId = drawableResId,
            isWardrobeItem = true,
            maxDimensionPx = safeMax,
            jpegQuality = prefs.jpegQuality
        )
        dao.insertWardrobeItem(
            WardrobeItemEntity(
                name = name.trim().ifBlank { subType.ifBlank { category.shortLabel } },
                category = category.id,
                subType = subType.trim(),
                styleTag = if (styleTag == StyleTag.ALL) StyleTag.CASUAL.id else styleTag.id,
                colorTag = colorTag.trim(),
                brandTag = brandTag.trim(),
                notes = notes.trim(),
                filePath = saved.filePath,
                fileSizeBytes = saved.fileSizeBytes
            )
        )
        return saved
    }

    suspend fun downloadWebImage(
        rawUrl: String,
        maxDimensionPx: Int = WebImageImporter.MAX_IMPORT_DIMENSION_PX
    ): DownloadedWebImage = webImageImporter.downloadImage(rawUrl, maxDimensionPx)

    suspend fun searchOnlineItems(
        query: String,
        isOnline: Boolean
    ): WebSearchResponse = webImageImporter.searchOnlineItems(
        query = query,
        config = secureApiKeyStore.loadWebSearchConfig(),
        isOnline = isOnline
    )

    fun saveWebSearchSettings(
        provider: WebSearchProvider,
        apiKey: String,
        baseUrl: String
    ) {
        secureApiKeyStore.saveWebSearchSettings(provider, apiKey, baseUrl)
    }

    fun clearWebSearchKey() {
        secureApiKeyStore.clearWebSearchKey()
    }

    suspend fun deleteWardrobeItem(item: WardrobeItemEntity) {
        dao.deleteWardrobeItem(item)
        imageStorage.deleteFileQuietly(item.filePath)
    }

    suspend fun runVirtualTryOn(
        basePhoto: BasePhotoEntity,
        items: List<WardrobeItemEntity>,
        fitPreference: FitPreference,
        forceDemoMode: Boolean = false
    ): TryOnRunResult {
        val activeConfig = secureApiKeyStore.loadSnapshot()
        val effectiveConfig = if (forceDemoMode) {
            activeConfig.copy(provider = TryOnProvider.DEMO_MODE)
        } else {
            activeConfig
        }
        val engine = tryOnRouter.resolve(effectiveConfig)

        val baseBitmap = imageStorage.loadCompressedBitmap(
            basePhoto.filePath,
            maxDimensionPx = ApiConfig.MAX_PAYLOAD_IMAGE_PX
        ) ?: throw IllegalStateException("Could not load base photo. Please select another photo.")

        val garmentInputs = mutableListOf<GarmentBitmapInput>()
        try {
            items.forEach { item ->
                val bmp = imageStorage.loadCompressedBitmap(
                    item.filePath,
                    maxDimensionPx = ApiConfig.MAX_PAYLOAD_IMAGE_PX
                )
                if (bmp != null) {
                    garmentInputs.add(GarmentBitmapInput(item, bmp))
                }
            }
            if (garmentInputs.isEmpty()) {
                throw IllegalStateException("Selected wardrobe images could not be loaded.")
            }

            val outputBitmap = engine.generateVirtualTryOn(
                basePhotoBitmap = baseBitmap,
                garments = garmentInputs,
                fitPreference = fitPreference
            )
            val savedTemp = imageStorage.saveTempTryOnBitmap(outputBitmap)
            return TryOnRunResult(
                bitmap = outputBitmap,
                tempFilePath = savedTemp.filePath,
                isDemoMode = engine.isDemoMode,
                providerName = engine.providerName
            )
        } finally {
            baseBitmap.recycle()
            garmentInputs.forEach { it.bitmap.recycle() }
        }
    }

    fun isCurrentlyDemoFallback(): Boolean {
        val config = secureApiKeyStore.loadSnapshot()
        return tryOnRouter.resolve(config).isDemoMode
    }

    suspend fun testConnection(
        provider: TryOnProvider,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ): ConnectionTestResult {
        val snapshot = ApiConfig.resolve(
            savedProvider = provider,
            savedEncryptedKey = apiKey.trim(),
            savedBaseUrl = baseUrl.trim(),
            savedModelId = modelId.trim(),
            firebaseAvailable = firebaseStatus.value.isInitialized
        )
        if (provider == TryOnProvider.FIREBASE_AI && !firebaseStatus.value.isInitialized) {
            return ConnectionTestResult.DemoActive(
                firebaseStatus.value.reason.ifBlank {
                    "Firebase AI isn't configured in this build. Use Demo Preview or a REST API key."
                }
            )
        }
        return tryOnRouter.resolve(snapshot).testConnection()
    }

    fun loadProviderConfig(provider: TryOnProvider): ApiConfigSnapshot =
        secureApiKeyStore.loadProviderSnapshot(provider, firebaseStatus.value.isInitialized)

    suspend fun fetchLiveGeminiModels(
        apiKey: String,
        baseUrl: String
    ): Result<List<String>> {
        val snapshot = ApiConfig.resolve(
            savedProvider = TryOnProvider.GEMINI_API,
            savedEncryptedKey = apiKey.trim(),
            savedBaseUrl = baseUrl.trim(),
            savedModelId = TryOnProvider.GEMINI_API.defaultModelId,
            firebaseAvailable = firebaseStatus.value.isInitialized
        )
        return com.example.data.ai.AiTryOnApiService(snapshot).fetchLiveGeminiModels()
    }

    fun selectProvider(provider: TryOnProvider) {
        secureApiKeyStore.selectProvider(provider)
    }

    fun getLastConfiguredRestProvider(): TryOnProvider =
        secureApiKeyStore.getLastConfiguredRestProvider()

    fun saveApiSettings(
        provider: TryOnProvider,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ) {
        secureApiKeyStore.saveSettings(provider, apiKey, baseUrl, modelId)
    }

    fun clearApiKey(provider: TryOnProvider? = null) {
        secureApiKeyStore.clearApiKey(provider)
    }

    suspend fun generateStyleNote(
        items: List<WardrobeItemEntity>,
        fitPreference: FitPreference
    ): OutfitStyleNote = aiService.generateStyleNote(items, fitPreference)

    suspend fun saveLook(
        title: String,
        resultBitmap: Bitmap,
        basePhotoFilePath: String,
        items: List<WardrobeItemEntity>,
        styleNote: OutfitStyleNote?,
        includeWatermark: Boolean = true
    ): Long {
        val saved = imageStorage.saveGeneratedLookBitmap(
            bitmap = resultBitmap,
            jpegQuality = 90,
            includeWatermark = includeWatermark
        )
        return dao.insertSavedLook(
            SavedLookEntity(
                title = title.ifBlank { styleNote?.title ?: "Nasser Look" },
                resultFilePath = saved.filePath,
                basePhotoFilePath = basePhotoFilePath,
                itemIdsCsv = items.joinToString(",") { it.id.toString() },
                itemSummary = items.joinToString(" · ") { it.name },
                occasion = styleNote?.occasion.orEmpty(),
                harmonyScore = styleNote?.harmonyScore ?: 0,
                stylingNote = styleNote?.stylingNote.orEmpty()
            )
        )
    }

    suspend fun deleteSavedLook(look: SavedLookEntity) {
        dao.deleteSavedLook(look)
        imageStorage.deleteFileQuietly(look.resultFilePath)
    }

    suspend fun savePreset(
        name: String,
        topId: Long?,
        bottomOrOutfitId: Long?,
        shoesId: Long?,
        accessoryIds: List<Long>
    ): Long {
        return dao.insertPreset(
            OutfitPresetEntity(
                name = name.trim().ifBlank { "Saved Outfit" },
                topId = topId,
                bottomOrOutfitId = bottomOrOutfitId,
                shoesId = shoesId,
                accessoryIdsCsv = accessoryIds.joinToString(",")
            )
        )
    }

    suspend fun deletePreset(preset: OutfitPresetEntity) {
        dao.deletePreset(preset)
    }

    suspend fun exportToGallery(filePath: String, title: String): Uri? =
        imageStorage.exportToGallery(filePath, title)

    fun buildShareIntent(filePath: String, title: String): Intent? =
        imageStorage.buildShareIntent(filePath, title)

    suspend fun setActiveBasePhotoId(photoId: Long) =
        preferencesDataStore.setActiveBasePhotoId(photoId)

    suspend fun setMaxImageSizePx(sizePx: Int) =
        preferencesDataStore.setMaxImageSizePx(sizePx)

    suspend fun setJpegQuality(quality: Int) =
        preferencesDataStore.setJpegQuality(quality)

    suspend fun setFitPreference(fitPreference: FitPreference) =
        preferencesDataStore.setFitPreference(fitPreference)

    suspend fun setIncludeWatermark(enabled: Boolean) =
        preferencesDataStore.setIncludeWatermark(enabled)

    suspend fun getTotalStorageBytes(): Long = imageStorage.calculateTotalStorageBytes()

    suspend fun clearTempCache(): Long = imageStorage.clearTempCache()

    fun createCameraTempFile(): File = imageStorage.createCameraTempFile()
}
