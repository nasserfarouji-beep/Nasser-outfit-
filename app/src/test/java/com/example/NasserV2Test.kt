package com.example

import com.example.data.model.EquippedGarment
import com.example.data.model.GarmentHistoryState
import com.example.data.model.GarmentLibrary
import com.example.data.model.GarmentMaterial
import com.example.data.model.GarmentPattern
import com.example.data.model.GarmentZone
import com.example.data.model.MannequinProfile
import com.example.data.network.SuitcaseGenerator
import com.example.data.network.WeatherSnapshot
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.resolveColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NasserV2Test {

    @Test
    fun `garment library exceeds 130 types, includes Moroccan collection, and hides swimwear for child profiles`() {
        assertTrue(
            "Expected >130 catalog items, got ${GarmentLibrary.TOTAL_COUNT}",
            GarmentLibrary.TOTAL_COUNT >= 130
        )
        assertTrue(GarmentLibrary.forZone(GarmentZone.MOROCCAN, MannequinProfile.MAN).size >= 6)
        assertTrue(GarmentLibrary.availableZones(MannequinProfile.BOY).none { it == GarmentZone.SWIMWEAR })
        assertTrue(GarmentLibrary.availableZones(MannequinProfile.GIRL).none { it == GarmentZone.SWIMWEAR })
        assertTrue(GarmentLibrary.availableZones(MannequinProfile.WOMAN).contains(GarmentZone.SWIMWEAR))
        assertEquals(24, GarmentLibrary.COLORS_24.size)
        assertEquals(8, GarmentPattern.entries.size)
        assertEquals(8, GarmentMaterial.entries.size)
        assertTrue(GarmentLibrary.ALL_ITEMS.none { it.labelFr.contains("lingerie", ignoreCase = true) })
    }

    @Test
    fun `layering rules enforce dress and djellaba replacement plus multi-select accessories`() {
        val top = GarmentLibrary.findById("tp_crew")!!
        val bottom = GarmentLibrary.findById("bt_chino")!!
        val djellaba = GarmentLibrary.findById("ma_djellaba_m")!!
        val watch = GarmentLibrary.findById("wh_watch_classic")!!
        val ring = GarmentLibrary.findById("wh_ring")!!

        fun eq(g: com.example.data.model.GarmentCatalogItem) = EquippedGarment(
            catalogId = g.id, zone = g.zone, meshType = g.meshType,
            label = g.labelFr, colorHex = g.defaultColorHex
        )

        var list = GarmentLibrary.applyEquip(emptyList(), eq(top))
        list = GarmentLibrary.applyEquip(list, eq(bottom))
        assertEquals(2, list.size)

        // Equipping djellaba replaces top & bottom
        list = GarmentLibrary.applyEquip(list, eq(djellaba))
        assertEquals(listOf("ma_djellaba_m"), list.map { it.catalogId })

        // Multiple wrist accessories stack
        list = GarmentLibrary.applyEquip(list, eq(watch))
        list = GarmentLibrary.applyEquip(list, eq(ring))
        assertTrue(list.any { it.catalogId == "wh_watch_classic" })
        assertTrue(list.any { it.catalogId == "wh_ring" })

        // Equipping a top replaces djellaba
        list = GarmentLibrary.applyEquip(list, eq(top))
        assertFalse(list.any { it.catalogId == "ma_djellaba_m" })
        assertTrue(list.any { it.catalogId == "tp_crew" })
    }

    @Test
    fun `undo redo history restores equipped garments cleanly`() {
        val item1 = EquippedGarment("a", GarmentZone.TOPS, "tshirt", "T-shirt", "#141418")
        val item2 = EquippedGarment("b", GarmentZone.FEET, "sneakers", "Baskets", "#F4F3EF")
        val h0 = GarmentHistoryState()
        val h1 = h0.push(listOf(item1))
        val h2 = h1.push(listOf(item1, item2))
        assertTrue(h2.canUndo)
        assertEquals(listOf(item1), h2.undo().present)
        assertEquals(listOf(item1, item2), h2.undo().redo().present)
    }

    @Test
    fun `localization supports FR, AR RTL, and EN without empty labels`() {
        assertFalse(AppLanguage.FR.isRtl)
        assertTrue(AppLanguage.AR.isRtl)
        assertFalse(AppLanguage.EN.isRtl)
        assertEquals("Garde-robe", stringsFor(AppLanguage.FR).navWardrobe)
        assertEquals("خزانة الملابس", stringsFor(AppLanguage.AR).wardrobeTitle)
        assertEquals("Wardrobe", stringsFor(AppLanguage.EN).wardrobeTitle)
    }

    @Test
    fun `all 7 themes plus system and AMOLED black resolve cleanly`() {
        AppThemeMode.entries.forEach { mode ->
            val light = resolveColorScheme(mode, amoledBlack = false, systemIsDark = false, dynamicScheme = null)
            val dark = resolveColorScheme(mode, amoledBlack = true, systemIsDark = true, dynamicScheme = null)
            assertTrue(light.primary != light.background)
            assertTrue(dark.primary != dark.background)
        }
        val amoled = resolveColorScheme(AppThemeMode.OBSIDIENNE, amoledBlack = true, systemIsDark = true, dynamicScheme = null)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), amoled.background)
    }

    @Test
    fun `weather advice and suitcase generator adapt to temperature and rain`() {
        val rainy = WeatherSnapshot("London", 11.0, 61, 18.0, true)
        assertTrue(rainy.isRainy)
        assertTrue(rainy.suggestedZoneItems().contains("ms_umbrella"))
        val pack = SuitcaseGenerator.generate("London", 5, rainy, AppLanguage.FR)
        assertTrue(pack.any { it.title.contains("Parapluie", ignoreCase = true) })

        val hot = WeatherSnapshot("Marrakech", 32.0, 0, 6.0, true)
        assertTrue(hot.isHot)
        assertEquals("32°C", hot.formatTemp(true))
        assertEquals("89°F", hot.formatTemp(false))
    }

    @Test
    fun `all 6 mannequin profiles match specification ratios`() {
        assertEquals(6, MannequinProfile.entries.size)
        assertEquals(178, MannequinProfile.MAN.baseHeightCm)
        assertEquals(165, MannequinProfile.WOMAN.baseHeightCm)
        assertTrue(MannequinProfile.BOY.isChild)
        assertTrue(MannequinProfile.GIRL.isChild)
        assertTrue(MannequinProfile.SENIOR_MAN.isSenior)
        assertTrue(MannequinProfile.SENIOR_WOMAN.isSenior)
        assertTrue(MannequinProfile.SENIOR_MAN.spineBendDeg > 0f)
    }
}
