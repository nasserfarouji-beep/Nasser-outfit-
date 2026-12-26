package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiTryOnApiService
import com.example.data.ai.ApiConfig
import com.example.data.ai.ConnectionTestResult
import com.example.data.ai.DemoModeTryOnService
import com.example.data.ai.GarmentBitmapInput
import com.example.data.ai.TryOnProvider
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
}
