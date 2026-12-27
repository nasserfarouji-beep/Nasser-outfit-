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
    fun `api config defaults to REST with demo fallback when no overrides are set`() {
        val snapshot = ApiConfig.resolve(
            savedProvider = null,
            savedEncryptedKey = "",
            savedBaseUrl = "",
            savedModelId = ""
        )
        assertEquals(TryOnProvider.FASHN, snapshot.provider)
        assertTrue(snapshot.isUsingDemoFallback)
        assertFalse(snapshot.isFirebaseMissingFallback)
        assertEquals("Not configured (Demo Fallback)", snapshot.keySourceLabel)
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

    @Test
    fun `missing firebase config routes cleanly to demo fallback without breaking REST mode`() {
        val router = TryOnServiceRouter(firebaseService = VirtualTryOnService())

        val firebaseMissing = ApiConfig.resolve(
            savedProvider = TryOnProvider.FIREBASE_AI,
            savedEncryptedKey = "",
            savedBaseUrl = "",
            savedModelId = "",
            firebaseAvailable = false
        )
        assertTrue(firebaseMissing.isFirebaseMissingFallback)
        assertTrue(firebaseMissing.isUsingDemoFallback)
        assertTrue(router.resolve(firebaseMissing) is DemoModeTryOnService)

        val restWithKey = ApiConfig.resolve(
            savedProvider = TryOnProvider.FASHN,
            savedEncryptedKey = "live-rest-key",
            savedBaseUrl = "",
            savedModelId = "",
            firebaseAvailable = false
        )
        assertFalse(restWithKey.isFirebaseMissingFallback)
        assertFalse(restWithKey.isUsingDemoFallback)
        assertTrue(router.resolve(restWithKey) is AiTryOnApiService)
    }

    @Test
    fun `web image url validation enforces public https and blocks unsafe hosts`() {
        val valid = com.example.data.web.WebImageImporter.validateImageUrl("https://images.example.com/jacket.jpg")
        assertTrue(valid is com.example.data.web.UrlValidationResult.Valid)

        listOf(
            "",
            "not-a-url",
            "http://images.example.com/jacket.jpg",
            "file:///sdcard/photo.jpg",
            "javascript:alert(1)",
            "https://localhost/a.png",
            "https://127.0.0.1/a.png",
            "https://10.0.2.2/a.png",
            "https://192.168.1.5/a.png",
            "https://169.254.169.254/latest/meta-data",
            "https://172.16.0.10/img.webp"
        ).forEach { badUrl ->
            assertTrue(
                "Expected URL to be blocked: $badUrl",
                com.example.data.web.WebImageImporter.validateImageUrl(badUrl) is com.example.data.web.UrlValidationResult.Invalid
            )
        }
    }

    @Test
    fun `web catalog filtering and category style inference cover all quick chips`() {
        val importer = com.example.data.web.WebImageImporter()

        assertTrue(importer.filterCuratedCatalog("Black Hoodie").any { it.title.contains("Hoodie", ignoreCase = true) })
        assertTrue(importer.filterCuratedCatalog("White Sneakers").any { it.title.contains("Sneakers", ignoreCase = true) })
        assertTrue(importer.filterCuratedCatalog("Sunglasses").any { it.title.contains("Sunglasses", ignoreCase = true) })
        assertTrue(importer.filterCuratedCatalog("Jacket").any { it.title.contains("Jacket", ignoreCase = true) })
        assertTrue(importer.filterCuratedCatalog("Watch").any { it.title.contains("Watch", ignoreCase = true) })
        assertTrue(importer.filterCuratedCatalog("Streetwear Outfit").any { it.suggestedCategory == WardrobeCategory.OUTFITS })

        assertEquals(WardrobeCategory.SHOES, com.example.data.web.WebImageImporter.inferCategory("white running sneakers"))
        assertEquals(WardrobeCategory.ACCESSORIES, com.example.data.web.WebImageImporter.inferCategory("gold chronograph watch"))
        assertEquals(WardrobeCategory.OUTFITS, com.example.data.web.WebImageImporter.inferCategory("streetwear outfit set"))
        assertEquals(StyleTag.STREETWEAR, com.example.data.web.WebImageImporter.inferStyle("oversized black hoodie"))
    }

    @Test
    fun `bulk import matcher detects duplicates by url, catalog id, and name-category`() {
        val urlItem = com.example.data.web.WebCatalogItem(
            id = "web_1",
            title = "Black Bomber",
            subtitle = "Web",
            imageUrl = "https://cdn.example.com/Bomber.JPG",
            sourceLabel = "Web",
            suggestedCategory = WardrobeCategory.TOPS,
            suggestedSubType = "Jacket",
            suggestedStyleTag = StyleTag.STREETWEAR
        )
        val existing = listOf(
            WardrobeItemEntity(
                id = 10L,
                name = "Saved Jacket",
                category = "tops",
                notes = "Favorite piece | source:https://cdn.example.com/bomber.jpg",
                filePath = "/tmp/j.jpg",
                fileSizeBytes = 100L
            ),
            WardrobeItemEntity(
                id = 11L,
                name = "White Leather Sneakers",
                category = "shoes",
                filePath = "/tmp/s.jpg",
                fileSizeBytes = 100L
            )
        )
        val keys = com.example.data.web.BulkImportMatcher.buildExistingSourceKeys(existing)
        assertTrue(com.example.data.web.BulkImportMatcher.isDuplicate(urlItem, keys))

        val sameNameItem = urlItem.copy(
            id = "web_2",
            title = "white leather sneakers",
            imageUrl = "https://cdn.example.com/other.jpg",
            suggestedCategory = WardrobeCategory.SHOES
        )
        assertTrue(com.example.data.web.BulkImportMatcher.isDuplicate(sameNameItem, keys))

        val brandNew = urlItem.copy(
            id = "web_3",
            title = "Navy Trench Coat",
            imageUrl = "https://cdn.example.com/trench.jpg"
        )
        assertFalse(com.example.data.web.BulkImportMatcher.isDuplicate(brandNew, keys))

        val taggedNotes = com.example.data.web.BulkImportMatcher.sourceTagForNotes(brandNew, "Warm cotton")
        assertEquals("Warm cotton | source:https://cdn.example.com/trench.jpg", taggedNotes)
        assertEquals(taggedNotes, com.example.data.web.BulkImportMatcher.sourceTagForNotes(brandNew, taggedNotes))
    }

    @Test
    fun `bulk import matcher filters wardrobe sections and formats summary messages`() {
        val pool = com.example.data.web.WebImageImporter.CURATED_FALLBACK_ITEMS
        assertTrue(
            com.example.data.web.BulkImportMatcher.filterForWardrobeSection(
                pool, WardrobeCategory.ALL, StyleTag.ALL
            ).isEmpty()
        )
        val topsOnly = com.example.data.web.BulkImportMatcher.filterForWardrobeSection(
            pool, WardrobeCategory.TOPS, StyleTag.ALL
        )
        assertTrue(topsOnly.isNotEmpty() && topsOnly.all { it.suggestedCategory == WardrobeCategory.TOPS })

        val streetwearOnly = com.example.data.web.BulkImportMatcher.filterForWardrobeSection(
            pool, WardrobeCategory.ALL, StyleTag.STREETWEAR
        )
        assertTrue(streetwearOnly.isNotEmpty() && streetwearOnly.all { it.suggestedStyleTag == StyleTag.STREETWEAR })

        val untagged = pool.first().copy(
            suggestedCategory = WardrobeCategory.ALL,
            suggestedStyleTag = StyleTag.ALL
        )
        assertEquals(
            WardrobeCategory.SHOES,
            com.example.data.web.BulkImportMatcher.resolveCategory(untagged, WardrobeCategory.SHOES)
        )
        assertEquals(
            StyleTag.VINTAGE,
            com.example.data.web.BulkImportMatcher.resolveStyleTag(untagged, StyleTag.VINTAGE)
        )

        val finished = com.example.data.web.BulkImportUiState.Finished(
            sectionLabel = "Tops",
            total = 12,
            imported = 8,
            skipped = 2,
            failed = 2,
            cancelled = false
        )
        assertEquals("Imported 8 of 12 items; 2 skipped (already saved); 2 failed", finished.summaryMessage())

        val cancelled = finished.copy(imported = 4, skipped = 0, failed = 0, cancelled = true)
        assertEquals("Cancelled — imported 4 of 12 items", cancelled.summaryMessage())
    }

    @Test
    fun `bulk selection state supports multi-select, select all, empty lists, pruning, and clean exit`() {
        val pool = com.example.data.web.WebImageImporter.CURATED_FALLBACK_ITEMS.take(3)
        val keys = pool.map { com.example.data.web.BulkImportMatcher.sourceKeyFor(it) }

        val initial = com.example.data.web.BulkSelectionState()
        assertFalse(initial.isSelectionMode)
        assertEquals(0, initial.selectedCount)
        assertFalse(initial.isAllSelected(keys))
        assertFalse(initial.isAllSelected(emptyList()))

        // Long-press enters selection mode with the pressed item checked
        val entered = initial.enterWith(keys[0])
        assertTrue(entered.isSelectionMode)
        assertEquals(1, entered.selectedCount)
        assertEquals(listOf(pool[0]), entered.filterSelected(pool))

        // Tapping toggles check on/off safely (including rapid double toggle)
        val toggledOn = entered.toggleItem(keys[2])
        assertEquals(2, toggledOn.selectedCount)
        val toggledOff = toggledOn.toggleItem(keys[2])
        assertEquals(1, toggledOff.selectedCount)
        assertEquals(setOf(keys[0]), toggledOff.selectedKeys)

        // Select All / Deselect All toggle
        val allSelected = toggledOff.toggleSelectAll(keys)
        assertTrue(allSelected.isSelectionMode)
        assertTrue(allSelected.isAllSelected(keys))
        assertEquals(3, allSelected.selectedCount)
        assertEquals(pool, allSelected.filterSelected(pool))

        val deselected = allSelected.toggleSelectAll(keys)
        assertTrue(deselected.isSelectionMode)
        assertEquals(0, deselected.selectedCount)
        assertFalse(deselected.isAllSelected(keys))

        // Filter change prunes stale keys without crashing
        val pruned = allSelected.pruneTo(listOf(keys[1]))
        assertEquals(setOf(keys[1]), pruned.selectedKeys)
        assertTrue(pruned.isAllSelected(listOf(keys[1])))

        // Empty list safety
        assertEquals(com.example.data.web.BulkSelectionState(), allSelected.pruneTo(emptyList()))
        assertEquals(com.example.data.web.BulkSelectionState(), entered.selectAll(emptyList()))
        assertEquals(com.example.data.web.BulkSelectionState(), entered.toggleSelectAll(emptyList()))

        // Toggle mode off and explicit exit clear state completely
        assertEquals(com.example.data.web.BulkSelectionState(), entered.toggleSelectionMode())
        assertTrue(initial.toggleSelectionMode().isSelectionMode)
        assertEquals(com.example.data.web.BulkSelectionState(), allSelected.exit())
    }

    @Test
    fun `gemini direct REST helpers resolve URLs and expose catalog presets`() {
        assertTrue(AiTryOnApiService.isGeminiRestUrl("https://generativelanguage.googleapis.com/v1beta/models"))
        assertFalse(AiTryOnApiService.isGeminiRestUrl("https://api.fashn.ai/v1/run"))

        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent",
            AiTryOnApiService.resolveGeminiGenerateUrl(
                "https://generativelanguage.googleapis.com/v1beta/models",
                "gemini-2.5-flash-image"
            )
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/custom-img:generateContent",
            AiTryOnApiService.resolveGeminiGenerateUrl(
                "https://generativelanguage.googleapis.com/v1beta/models/custom-img:generateContent",
                "ignored"
            )
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models",
            AiTryOnApiService.resolveGeminiModelsListUrl(
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent"
            )
        )
        assertTrue(com.example.data.ai.AiModelCatalog.presets.any { it.provider == TryOnProvider.GEMINI_API })
        assertTrue(com.example.data.ai.AiModelCatalog.presets.all { it.modelId.isNotBlank() && it.displayName.isNotBlank() })
    }
}
