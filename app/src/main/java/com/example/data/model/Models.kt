package com.example.data.model

import android.graphics.Bitmap
import com.example.data.local.BasePhotoEntity
import com.example.data.local.WardrobeItemEntity

enum class WardrobeCategory(
    val id: String,
    val label: String,
    val shortLabel: String,
    val isMultiSelect: Boolean = false
) {
    ALL("all", "All", "All"),
    TOPS("tops", "Tops", "Top"),
    BOTTOMS("bottoms", "Bottoms", "Bottom"),
    OUTFITS("outfits", "Full Outfits", "Outfit"),
    SHOES("shoes", "Shoes", "Shoes"),
    ACCESSORIES("accessories", "Accessories", "Accessory", isMultiSelect = true);

    companion object {
        fun fromId(id: String): WardrobeCategory = when (id) {
            "bottoms_outfits" -> BOTTOMS
            else -> entries.firstOrNull { it.id == id } ?: TOPS
        }

        val assignableCategories: List<WardrobeCategory> = listOf(
            TOPS,
            BOTTOMS,
            OUTFITS,
            SHOES,
            ACCESSORIES
        )
    }
}

enum class StyleTag(val id: String, val label: String) {
    ALL("all_styles", "All Styles"),
    STREETWEAR("streetwear", "Streetwear"),
    CASUAL("casual", "Casual"),
    SMART_FORMAL("smart_formal", "Smart / Formal"),
    SPORTY("sporty_athleisure", "Sporty / Athleisure"),
    VINTAGE("vintage_retro", "Vintage / Retro"),
    MINIMALIST("minimalist", "Minimalist"),
    URBAN_NIGHT("urban_night", "Urban / Night"),
    TRADITIONAL("traditional_heritage", "Traditional / Heritage");

    companion object {
        fun fromId(id: String?): StyleTag =
            entries.firstOrNull { it.id == id } ?: CASUAL

        val assignableStyles: List<StyleTag> = entries.filter { it != ALL }
    }
}

object GarmentTypeCatalog {
    val tops = listOf(
        "T-Shirt",
        "Hoodie",
        "Sweatshirt",
        "Jacket",
        "Coat",
        "Blazer",
        "Shirt",
        "Sweater",
        "Cardigan",
        "Tank Top",
        "Jersey",
        "Traditional Piece"
    )

    val bottoms = listOf(
        "Jeans",
        "Cargo Pants",
        "Trousers",
        "Chinos",
        "Shorts",
        "Skirt"
    )

    val fullOutfits = listOf(
        "Dress",
        "Suit",
        "Streetwear Set",
        "Lounge / Sport Set",
        "Traditional Set"
    )

    val shoes = listOf(
        "Sneakers",
        "Running / Athletic",
        "Chelsea Boots",
        "Combat Boots",
        "Dress Boots",
        "Loafers",
        "Dress Shoes",
        "Sandals",
        "Slides",
        "Heels / Flats"
    )

    val accessories = listOf(
        "Sunglasses",
        "Eyeglasses",
        "Cap",
        "Beanie",
        "Bucket Hat",
        "Watch",
        "Necklace",
        "Chain",
        "Ring",
        "Bracelet",
        "Belt",
        "Backpack",
        "Crossbody / Shoulder Bag",
        "Tote Bag",
        "Scarf"
    )

    fun forCategory(category: WardrobeCategory): List<String> = when (category) {
        WardrobeCategory.TOPS -> tops
        WardrobeCategory.BOTTOMS -> bottoms
        WardrobeCategory.OUTFITS -> fullOutfits
        WardrobeCategory.SHOES -> shoes
        WardrobeCategory.ACCESSORIES -> accessories
        WardrobeCategory.ALL -> tops + bottoms + fullOutfits + shoes + accessories
    }
}

enum class FitPreference(val id: String, val label: String, val promptHint: String) {
    TAILORED("tailored", "Tailored", "Crisp tailored drape respecting exact shoulders, waist, and hemline."),
    RELAXED("relaxed", "Relaxed", "Effortless relaxed silhouette with natural drape and casual layering."),
    EDITORIAL("editorial", "Editorial", "High-fashion magazine styling with refined lighting and sharp silhouette balance.");

    companion object {
        fun fromId(id: String): FitPreference =
            entries.firstOrNull { it.id == id } ?: TAILORED
    }
}

enum class FramingMode(val label: String, val hint: String) {
    FULL_BODY("Full Body", "Keep head to shoes inside the frame"),
    UPPER_BODY("Upper Body", "Align shoulders along the upper guide"),
    GARMENT("Item Shot", "Center the garment on a clean flat surface")
}

data class UserPreferences(
    val activeBasePhotoId: Long = -1L,
    val maxImageSizePx: Int = 1024,
    val jpegQuality: Int = 84,
    val fitPreference: FitPreference = FitPreference.TAILORED,
    val includeWatermark: Boolean = true
)

data class OutfitStyleNote(
    val title: String,
    val occasion: String,
    val harmonyScore: Int,
    val stylingNote: String
)

data class ActiveOutfitSelection(
    val top: WardrobeItemEntity? = null,
    val bottom: WardrobeItemEntity? = null,
    val outfit: WardrobeItemEntity? = null,
    val shoes: WardrobeItemEntity? = null,
    val accessories: List<WardrobeItemEntity> = emptyList()
) {
    val selectedItems: List<WardrobeItemEntity>
        get() = buildList {
            outfit?.let { add(it) }
            top?.let { add(it) }
            bottom?.let { add(it) }
            shoes?.let { add(it) }
            addAll(accessories)
        }

    val isEmpty: Boolean get() = selectedItems.isEmpty()

    val count: Int get() = selectedItems.size

    fun itemIdsCsv(): String = selectedItems.joinToString(",") { it.id.toString() }

    fun summaryLabel(): String {
        val parts = selectedItems.map { it.name }
        return if (parts.isEmpty()) "No pieces selected" else parts.joinToString(" · ")
    }
}

sealed interface TryOnUiState {
    data object Idle : TryOnUiState
    data class Loading(val stepMessage: String) : TryOnUiState
    data class Success(
        val basePhoto: BasePhotoEntity,
        val resultBitmap: Bitmap,
        val resultTempPath: String,
        val outfitItems: List<WardrobeItemEntity>,
        val styleNote: OutfitStyleNote? = null,
        val savedLookId: Long? = null,
        val isDemoPreview: Boolean = false,
        val providerLabel: String = ""
    ) : TryOnUiState
    data class Error(val message: String, val isOffline: Boolean = false) : TryOnUiState
}

sealed interface ConnectionTestUiState {
    data object Idle : ConnectionTestUiState
    data object Testing : ConnectionTestUiState
    data class Success(val message: String, val latencyMs: Long) : ConnectionTestUiState
    data class Warning(val message: String) : ConnectionTestUiState
    data class Error(val message: String) : ConnectionTestUiState
}

sealed interface StyleNoteUiState {
    data object Idle : StyleNoteUiState
    data object Loading : StyleNoteUiState
    data class Ready(val note: OutfitStyleNote) : StyleNoteUiState
    data class Error(val message: String) : StyleNoteUiState
}

enum class CaptureTarget {
    BASE_PHOTO,
    WARDROBE_ITEM
}
