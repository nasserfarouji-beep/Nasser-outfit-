package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "base_photos")
data class BasePhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wardrobe_items")
data class WardrobeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val subType: String = "",
    val styleTag: String = "casual",
    val colorTag: String = "",
    val brandTag: String = "",
    val notes: String = "",
    val filePath: String,
    val fileSizeBytes: Long,
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val priceAmount: Double = 0.0,
    val wearCount: Int = 0,
    val lastWornAt: Long = 0L
)

@Entity(tableName = "saved_looks")
data class SavedLookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val resultFilePath: String,
    val basePhotoFilePath: String,
    val itemIdsCsv: String,
    val itemSummary: String,
    val occasion: String = "",
    val harmonyScore: Int = 0,
    val stylingNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "outfit_presets")
data class OutfitPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val topId: Long? = null,
    val bottomOrOutfitId: Long? = null,
    val shoesId: Long? = null,
    val accessoryIdsCsv: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "planned_outfits")
data class PlannedOutfitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val title: String,
    val itemSummary: String,
    val occasion: String = "",
    val worn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wishlist_items")
data class WishlistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val styleTag: String = "casual",
    val notes: String = "",
    val purchased: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
