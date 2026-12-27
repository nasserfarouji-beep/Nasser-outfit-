package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiTryOnApiService
import com.example.data.ai.ApiConfig
import com.example.data.ai.ConnectionTestResult
import com.example.data.ai.DemoModeTryOnService
import com.example.data.ai.FirebaseRuntimeState
import com.example.data.ai.GarmentBitmapInput
import com.example.data.ai.TryOnProvider
import com.example.data.ai.VirtualTryOnService
import com.example.data.ai.ensureFirebaseInitialized
import com.example.data.local.AtelierDatabase
import com.example.data.local.BasePhotoEntity
import com.example.data.local.ImageStorageManager
import com.example.data.local.OutfitPresetEntity
import com.example.data.local.WardrobeItemEntity
import com.example.data.model.FitPreference
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Nasser Outfit", appName)
    }

    @Test
    fun `demo mode service renders preview bitmap and reports demo status`() = runTest {
        val demo = DemoModeTryOnService()
        val status = demo.testConnection()
        assertTrue(status is ConnectionTestResult.DemoActive)

        val base = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888)
        val garment = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888)
        val item = WardrobeItemEntity(
            id = 1L,
            name = "Silk Shirt",
            category = "tops",
            filePath = "/tmp/fake.jpg",
            fileSizeBytes = 1024L
        )
        val output = demo.generateVirtualTryOn(
            basePhotoBitmap = base,
            garments = listOf(GarmentBitmapInput(item, garment)),
            fitPreference = FitPreference.TAILORED
        )
        assertNotNull(output)
        assertTrue(output.width >= 720)
        assertTrue(output.height >= 960)
        base.recycle()
        garment.recycle()
        output.recycle()
    }

    @Test
    fun `async poll url resolves cleanly for FASHN and Replicate`() {
        val fashnService = AiTryOnApiService(ApiConfig.resolve(TryOnProvider.FASHN, "secret", "", ""))
        val fashnJson = JSONObject().put("id", "job_123")
        assertEquals("https://api.fashn.ai/v1/status/job_123", fashnService.resolvePollUrl(fashnJson))

        val repService = AiTryOnApiService(ApiConfig.resolve(TryOnProvider.REPLICATE, "secret", "", ""))
        val repJson = JSONObject()
            .put("id", "pred_456")
            .put("urls", JSONObject().put("get", "https://api.replicate.com/v1/predictions/pred_456"))
        assertEquals(
            "https://api.replicate.com/v1/predictions/pred_456",
            repService.resolvePollUrl(repJson)
        )
    }

    @Test
    fun `room database inserts and reads wardrobe items and presets`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AtelierDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.atelierDao()
            val photoId = dao.insertBasePhoto(
                BasePhotoEntity(label = "Studio", filePath = "/tmp/p.jpg", fileSizeBytes = 5000L)
            )
            val topId = dao.insertWardrobeItem(
                WardrobeItemEntity(
                    name = "Cashmere Coat",
                    category = "tops",
                    subType = "Coat",
                    styleTag = "minimalist",
                    filePath = "/tmp/coat.jpg",
                    fileSizeBytes = 8000L
                )
            )
            dao.insertPreset(
                OutfitPresetEntity(name = "Winter Edit", topId = topId)
            )
            dao.renameBasePhoto(photoId, "Paris Daylight")

            assertTrue(photoId > 0)
            assertEquals("Paris Daylight", dao.observeBasePhotos().first().first().label)
            val savedItem = dao.observeWardrobeItems().first().first()
            assertEquals("Cashmere Coat", savedItem.name)
            assertEquals("Coat", savedItem.subType)
            assertEquals("minimalist", savedItem.styleTag)
            assertEquals("Winter Edit", dao.observePresets().first().first().name)
        } finally {
            db.close()
        }
    }

    @Test
    fun `brand watermark helper produces same-dimension bitmap copy`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ImageStorageManager(context)
        val source = Bitmap.createBitmap(480, 640, Bitmap.Config.ARGB_8888)
        val watermarked = manager.applyBrandWatermark(source, "NASSER OUTFIT")
        assertEquals(source.width, watermarked.width)
        assertEquals(source.height, watermarked.height)
        assertTrue(watermarked !== source)
        source.recycle()
        watermarked.recycle()
    }

    @Test
    fun `firebase startup init helper runs without throwing and uninitialized service returns demo warning`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val initialized = ensureFirebaseInitialized(context)
        assertEquals(initialized, FirebaseRuntimeState.status.value.isInitialized)

        val previousStatus = FirebaseRuntimeState.status.value
        try {
            FirebaseRuntimeState.markUnavailable("Missing config for test")
            val service = VirtualTryOnService(appContext = null)
            val result = service.testConnection()
            assertTrue(result is ConnectionTestResult.DemoActive)
        } finally {
            if (previousStatus.isInitialized) {
                FirebaseRuntimeState.markInitialized(previousStatus.projectId)
            } else {
                FirebaseRuntimeState.markUnavailable(previousStatus.reason)
            }
        }
    }

    @Test
    fun `custom rest payload includes base photo, instruction prompt, and all selected garments`() {
        val service = AiTryOnApiService(
            ApiConfig.resolve(TryOnProvider.CUSTOM_REST, "secret-key", "https://example.com/tryon", "vton-pro")
        )
        val bmpTop = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val bmpBottom = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val bmpShoes = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        try {
            val inputs = listOf(
                GarmentBitmapInput(
                    WardrobeItemEntity(1L, "Silk Shirt", "tops", "Shirt", "minimalist", "Ivory", "", "", "/t.jpg", 10L),
                    bmpTop
                ),
                GarmentBitmapInput(
                    WardrobeItemEntity(2L, "Wool Trousers", "bottoms", "Trousers", "smart_formal", "Charcoal", "", "", "/b.jpg", 10L),
                    bmpBottom
                ),
                GarmentBitmapInput(
                    WardrobeItemEntity(3L, "Leather Loafers", "shoes", "Loafers", "classic", "Black", "", "", "/s.jpg", 10L),
                    bmpShoes
                )
            )
            val prompt = service.buildInstructionPrompt(inputs, FitPreference.TAILORED)
            assertTrue(prompt.contains("exact face"))
            assertTrue(prompt.contains("pose"))
            assertTrue(prompt.contains("lighting"))
            assertTrue(prompt.contains("Silk Shirt"))
            assertTrue(prompt.contains("Wool Trousers"))
            assertTrue(prompt.contains("Leather Loafers"))

            val payload = service.buildPayloadForProvider(
                modelDataUri = "data:image/jpeg;base64,MODEL",
                garmentDataUri = "data:image/jpeg;base64,FIRST",
                garments = inputs,
                fitPreference = FitPreference.TAILORED
            )
            assertEquals("data:image/jpeg;base64,MODEL", payload.getString("person_image"))
            assertEquals(prompt, payload.getString("prompt"))
            assertEquals(prompt, payload.getString("instruction"))
            assertEquals(3, payload.getJSONArray("garments").length())
            assertTrue(payload.getJSONArray("garments").getJSONObject(2).getString("image").startsWith("data:image/jpeg;base64,"))
        } finally {
            bmpTop.recycle()
            bmpBottom.recycle()
            bmpShoes.recycle()
        }
    }

    @Test
    fun `extractDirectBitmap parses image_base64, b64_json, and Gemini inlineData formats`() {
        val service = AiTryOnApiService(
            ApiConfig.resolve(TryOnProvider.CUSTOM_REST, "secret-key", "https://example.com/tryon", "vton-pro")
        )
        val source = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        val out = java.io.ByteArrayOutputStream()
        source.compress(Bitmap.CompressFormat.PNG, 100, out)
        val b64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
        source.recycle()

        val directJson = JSONObject().put("image_base64", "data:image/png;base64,$b64")
        val decodedDirect = service.extractDirectBitmap(directJson)
        assertNotNull(decodedDirect)
        assertTrue(decodedDirect!!.isMutable)
        decodedDirect.recycle()

        val openAiJson = JSONObject().put("b64_json", b64)
        val decodedOpenAi = service.extractDirectBitmap(openAiJson)
        assertNotNull(decodedOpenAi)
        decodedOpenAi!!.recycle()

        val geminiJson = JSONObject().put(
            "candidates",
            org.json.JSONArray().put(
                JSONObject().put(
                    "content",
                    JSONObject().put(
                        "parts",
                        org.json.JSONArray().put(
                            JSONObject().put(
                                "inlineData",
                                JSONObject().put("mimeType", "image/png").put("data", b64)
                            )
                        )
                    )
                )
            )
        )
        val decodedGemini = service.extractDirectBitmap(geminiJson)
        assertNotNull(decodedGemini)
        decodedGemini!!.recycle()
    }

    @Test
    fun `demo mode renders up to 5 garments without crashing`() = runTest {
        val demo = DemoModeTryOnService()
        val base = Bitmap.createBitmap(360, 480, Bitmap.Config.ARGB_8888)
        val pieceBmp = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888)
        try {
            val categories = listOf("tops", "bottoms", "shoes", "accessories", "accessories")
            val garments = categories.mapIndexed { idx, cat ->
                GarmentBitmapInput(
                    WardrobeItemEntity(
                        id = idx + 1L,
                        name = "Item $idx",
                        category = cat,
                        filePath = "/tmp/i$idx.jpg",
                        fileSizeBytes = 100L
                    ),
                    pieceBmp
                )
            }
            val result = demo.generateVirtualTryOn(base, garments, FitPreference.RELAXED)
            assertTrue(result.width >= 720)
            assertTrue(result.height >= 960)
            result.recycle()
        } finally {
            base.recycle()
            pieceBmp.recycle()
        }
    }

    @Test
    fun `web search parser extracts Pexels, Unsplash, and Custom JSON items safely`() {
        val importer = com.example.data.web.WebImageImporter()

        val pexelsJson = """
            {"photos":[{"id":42,"alt":"Black streetwear hoodie","photographer":"Alex","src":{"large":"https://images.pexels.com/photos/42/hoodie.jpg"}}]}
        """.trimIndent()
        val pexelsItems = importer.parseSearchResults(com.example.data.web.WebSearchProvider.PEXELS, pexelsJson, "black hoodie")
        assertEquals(1, pexelsItems.size)
        assertEquals("https://images.pexels.com/photos/42/hoodie.jpg", pexelsItems.first().imageUrl)

        val unsplashJson = """
            {"results":[{"id":"u1","alt_description":"white leather sneakers","user":{"name":"Sam"},"urls":{"regular":"https://images.unsplash.com/photo-1.jpg"}}]}
        """.trimIndent()
        val unsplashItems = importer.parseSearchResults(com.example.data.web.WebSearchProvider.UNSPLASH, unsplashJson, "sneakers")
        assertEquals(1, unsplashItems.size)
        assertEquals("https://images.unsplash.com/photo-1.jpg", unsplashItems.first().imageUrl)

        val customJson = """
            {"results":[{"id":"c1","title":"Gold Watch","image_url":"https://cdn.example.com/watch.png","category":"accessories","style":"smart_formal"},{"id":"bad","title":"Unsafe","image_url":"http://127.0.0.1/local.png"}]}
        """.trimIndent()
        val customItems = importer.parseSearchResults(com.example.data.web.WebSearchProvider.CUSTOM_JSON, customJson, "watch")
        assertEquals(1, customItems.size)
        assertEquals(com.example.data.model.WardrobeCategory.ACCESSORIES, customItems.first().suggestedCategory)
    }

    @Test
    fun `storage saves both raster and vector curated drawables offline within 1024px`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ImageStorageManager(context)

        val raster = manager.saveCompressedFromDrawableAny(
            drawableResId = R.drawable.img_sample_sneakers_1798247080036,
            isWardrobeItem = true,
            maxDimensionPx = 1024,
            jpegQuality = 85
        )
        assertTrue(java.io.File(raster.filePath).exists())
        assertTrue(raster.width <= 1024 && raster.height <= 1024)

        val vector = manager.saveCompressedFromDrawableAny(
            drawableResId = R.drawable.ic_catalog_hoodie,
            isWardrobeItem = true,
            maxDimensionPx = 1024,
            jpegQuality = 85
        )
        assertTrue(java.io.File(vector.filePath).exists())
        assertTrue(vector.width <= 1024 && vector.height <= 1024)
        assertTrue(vector.fileSizeBytes > 0L)
    }

    @Test
    fun `gemini live model parser prioritizes image models and nested error JSON extracts cleanly`() {
        val modelsJson = """
            {"models":[
              {"name":"models/gemini-2.5-pro","supportedGenerationMethods":["generateContent"]},
              {"name":"models/gemini-2.5-flash-image","supportedGenerationMethods":["generateContent"]},
              {"name":"models/gemini-2.0-flash","supportedGenerationMethods":["generateContent"]},
              {"name":"models/text-embedding-004","supportedGenerationMethods":["embedContent"]}
            ]}
        """.trimIndent()
        val parsed = AiTryOnApiService.parseGeminiModelIds(modelsJson)
        assertEquals(3, parsed.size)
        assertEquals("gemini-2.5-flash-image", parsed.first())

        val rawError = """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key."}}"""
        val msg = AiTryOnApiService.mapHttpErrorMessage("Gemini API", 400, rawError)
        assertTrue(msg.contains("API key not valid"))
        assertTrue(!msg.contains("{\"code\""))
    }
}
