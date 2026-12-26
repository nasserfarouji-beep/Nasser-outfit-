package com.example

import com.example.data.ai.AiTryOnApiService
import com.example.data.ai.ApiConfig
import com.example.data.ai.ApiConfigSnapshot
import com.example.data.ai.DemoModeTryOnService
import com.example.data.ai.TryOnProvider
import com.example.data.ai.TryOnServiceRouter
import com.example.data.ai.VirtualTryOnService
import com.example.data.local.WardrobeItemEntity
import com.example.data.model.ActiveOutfitSelection
import com.example.data.model.FitPreference
import com.example.data.model.GarmentTypeCatalog
import com.example.data.model.StyleTag
import com.example.data.model.WardrobeCategory
import com.example.ui.state.AtelierViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AtelierLogicTest {

    @Test
    fun `api config defaults to keyless Firebase AI when no overrides are set`() {
        val snapshot = ApiConfig.resolve(
            savedProvider = null,
            savedEncryptedKey = "",
            savedBaseUrl = "",
            savedModelId = ""
        )
        assertEquals(TryOnProvider.FIREBASE_AI, snapshot.provider)
        assertFalse(snapshot.isUsingDemoFallback)
        assertEquals("App Check (Keyless)", snapshot.keySourceLabel)
    }

    @Test
    fun `api config enables demo fallback when REST provider has blank or placeholder key`() {
        val blankKey = ApiConfig.resolve(
            savedProvider = TryOnProvider.FASHN,
            savedEncryptedKey = "",
            savedBaseUrl = "",
            savedModelId = ""
        )
        assertTrue(blankKey.isUsingDemoFallback)
        assertFalse(blankKey.hasValidRestKey)

        val placeholderKey = ApiConfig.resolve(
            savedProvider = TryOnProvider.REPLICATE,
            savedEncryptedKey = "MY_TRY_ON_API_KEY",
            savedBaseUrl = "",
            savedModelId = ""
        )
        assertTrue(placeholderKey.isUsingDemoFallback)
        assertFalse(placeholderKey.hasValidRestKey)
    }

    @Test
    fun `api config masks keys cleanly`() {
        val snapshotLong = ApiConfigSnapshot(
            provider = TryOnProvider.FASHN,
            apiKey = "fa_live_1234567890abcd",
            baseUrl = TryOnProvider.FASHN.defaultBaseUrl,
            modelId = TryOnProvider.FASHN.defaultModelId,
            keySourceLabel = "Saved in Encrypted Storage"
        )
        assertEquals("fa_l••••abcd", snapshotLong.maskedKey())

        val snapshotShort = snapshotLong.copy(apiKey = "1234")
        assertEquals("••••••••", snapshotShort.maskedKey())

        val snapshotEmpty = snapshotLong.copy(apiKey = "")
        assertEquals("Not set", snapshotEmpty.maskedKey())
    }

    @Test
    fun `router resolves correct engine for each provider state`() {
        val router = TryOnServiceRouter(firebaseService = VirtualTryOnService())

        val firebase = ApiConfig.resolve(TryOnProvider.FIREBASE_AI, "", "", "")
        assertTrue(router.resolve(firebase) is VirtualTryOnService)

        val demo = ApiConfig.resolve(TryOnProvider.DEMO_MODE, "", "", "")
        assertTrue(router.resolve(demo) is DemoModeTryOnService)

        val fashnWithoutKey = ApiConfig.resolve(TryOnProvider.FASHN, "", "", "")
        assertTrue(router.resolve(fashnWithoutKey) is DemoModeTryOnService)

        val fashnWithKey = ApiConfig.resolve(TryOnProvider.FASHN, "live-secret-key", "", "")
        assertTrue(router.resolve(fashnWithKey) is AiTryOnApiService)
    }

    @Test
    fun `endpoint url guard enforces https except localhost loopback`() {
        assertTrue(AiTryOnApiService.isAllowedEndpointUrl("https://api.fashn.ai/v1/run"))
        assertTrue(AiTryOnApiService.isAllowedEndpointUrl("https://fal.run/fal-ai/idm-vton"))
        assertTrue(AiTryOnApiService.isAllowedEndpointUrl("http://localhost:8080/tryon"))
        assertTrue(AiTryOnApiService.isAllowedEndpointUrl("http://127.0.0.1:8000/tryon"))
        assertTrue(AiTryOnApiService.isAllowedEndpointUrl("http://10.0.2.2:5000/tryon"))

        assertFalse(AiTryOnApiService.isAllowedEndpointUrl("http://api.fashn.ai/v1/run"))
        assertFalse(AiTryOnApiService.isAllowedEndpointUrl("ftp://example.com/file"))
        assertFalse(AiTryOnApiService.isAllowedEndpointUrl("javascript:alert(1)"))
        assertFalse(AiTryOnApiService.isAllowedEndpointUrl(""))
    }

    @Test
    fun `http error mapping returns user friendly guidance`() {
        assertTrue(
            AiTryOnApiService.mapHttpErrorMessage("FASHN", 401, "").contains("Invalid or expired API key")
        )
        assertTrue(
            AiTryOnApiService.mapHttpErrorMessage("FASHN", 404, "").contains("endpoint not found")
        )
        assertTrue(
            AiTryOnApiService.mapHttpErrorMessage("fal.ai", 429, "").contains("Rate limit")
        )
        assertTrue(
            AiTryOnApiService.mapHttpErrorMessage("Replicate", 503, "").contains("server error")
        )
    }

    @Test
    fun `wardrobe categories map legacy alias and outfit selection counts accurately`() {
        assertEquals(WardrobeCategory.BOTTOMS, WardrobeCategory.fromId("bottoms_outfits"))
        assertEquals(WardrobeCategory.OUTFITS, WardrobeCategory.fromId("outfits"))

        val top = WardrobeItemEntity(id = 1, name = "Blazer", category = "tops", filePath = "/a", fileSizeBytes = 100)
        val shoes = WardrobeItemEntity(id = 2, name = "Sneakers", category = "shoes", filePath = "/b", fileSizeBytes = 100)
        val acc = WardrobeItemEntity(id = 3, name = "Watch", category = "accessories", filePath = "/c", fileSizeBytes = 100)

        val selection = ActiveOutfitSelection(top = top, shoes = shoes, accessories = listOf(acc))
        assertEquals(3, selection.count)
        assertFalse(selection.isEmpty)
        assertEquals("1,2,3", selection.itemIdsCsv())
        assertEquals(FitPreference.EDITORIAL, FitPreference.fromId("editorial"))
        assertEquals(FitPreference.TAILORED, FitPreference.fromId("unknown"))
    }

    @Test
    fun `formatKb formats bytes using US decimal separator`() {
        assertEquals("1 KB", AtelierViewModel.formatKb(512L))
        assertEquals("2 KB", AtelierViewModel.formatKb(2048L))
        assertEquals("1.5 MB", AtelierViewModel.formatKb((1.5 * 1_048_576).toLong()))
    }

    @Test
    fun `full outfits category, style tags, and garment catalogs match Nasser Outfit taxonomy`() {
        assertEquals("Full Outfits", WardrobeCategory.OUTFITS.label)
        assertEquals(9, StyleTag.entries.size)
        assertEquals(8, StyleTag.assignableStyles.size)
        assertFalse(StyleTag.assignableStyles.contains(StyleTag.ALL))
        assertEquals(StyleTag.STREETWEAR, StyleTag.fromId("streetwear"))
        assertEquals(StyleTag.TRADITIONAL, StyleTag.fromId("traditional_heritage"))
        assertEquals(StyleTag.CASUAL, StyleTag.fromId("nonexistent_style"))

        assertTrue(GarmentTypeCatalog.forCategory(WardrobeCategory.TOPS).contains("Hoodie"))
        assertTrue(GarmentTypeCatalog.forCategory(WardrobeCategory.TOPS).contains("Traditional Piece"))
        assertTrue(GarmentTypeCatalog.forCategory(WardrobeCategory.BOTTOMS).contains("Cargo Pants"))
        assertTrue(GarmentTypeCatalog.forCategory(WardrobeCategory.OUTFITS).contains("Traditional Set"))
        assertTrue(GarmentTypeCatalog.forCategory(WardrobeCategory.SHOES).contains("Chelsea Boots"))
        assertTrue(GarmentTypeCatalog.forCategory(WardrobeCategory.ACCESSORIES).contains("Crossbody / Shoulder Bag"))
    }
}
