package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AtelierDao {
    // Base Photos
    @Query("SELECT * FROM base_photos ORDER BY createdAt DESC")
    fun observeBasePhotos(): Flow<List<BasePhotoEntity>>

    @Query("SELECT COUNT(*) FROM base_photos")
    suspend fun countBasePhotos(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBasePhoto(photo: BasePhotoEntity): Long

    @Delete
    suspend fun deleteBasePhoto(photo: BasePhotoEntity)

    @Query("UPDATE base_photos SET label = :newLabel WHERE id = :photoId")
    suspend fun renameBasePhoto(photoId: Long, newLabel: String)

    // Wardrobe Items
    @Query("SELECT * FROM wardrobe_items ORDER BY createdAt DESC")
    fun observeWardrobeItems(): Flow<List<WardrobeItemEntity>>

    @Query("SELECT COUNT(*) FROM wardrobe_items")
    suspend fun countWardrobeItems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWardrobeItem(item: WardrobeItemEntity): Long

    @Delete
    suspend fun deleteWardrobeItem(item: WardrobeItemEntity)

    @Query("UPDATE wardrobe_items SET isFavorite = :favorite WHERE id = :itemId")
    suspend fun setWardrobeFavorite(itemId: Long, favorite: Boolean)

    @Query("UPDATE wardrobe_items SET wearCount = wearCount + 1, lastWornAt = :wornAt WHERE id = :itemId")
    suspend fun incrementWearCount(itemId: Long, wornAt: Long)

    @Query("UPDATE wardrobe_items SET priceAmount = :price WHERE id = :itemId")
    suspend fun updateWardrobePrice(itemId: Long, price: Double)

    // Saved Looks
    @Query("SELECT * FROM saved_looks ORDER BY createdAt DESC")
    fun observeSavedLooks(): Flow<List<SavedLookEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedLook(look: SavedLookEntity): Long

    @Delete
    suspend fun deleteSavedLook(look: SavedLookEntity)

    // Outfit Presets
    @Query("SELECT * FROM outfit_presets ORDER BY createdAt DESC")
    fun observePresets(): Flow<List<OutfitPresetEntity>>

    @Query("SELECT COUNT(*) FROM outfit_presets")
    suspend fun countPresets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: OutfitPresetEntity): Long

    @Delete
    suspend fun deletePreset(preset: OutfitPresetEntity)

    // Planned Outfits (v2)
    @Query("SELECT * FROM planned_outfits ORDER BY dateIso DESC, createdAt DESC")
    fun observePlannedOutfits(): Flow<List<PlannedOutfitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlannedOutfit(plan: PlannedOutfitEntity): Long

    @Query("UPDATE planned_outfits SET worn = :worn WHERE id = :planId")
    suspend fun setPlanWorn(planId: Long, worn: Boolean)

    @Delete
    suspend fun deletePlannedOutfit(plan: PlannedOutfitEntity)

    // Wishlist (v2)
    @Query("SELECT * FROM wishlist_items ORDER BY purchased ASC, createdAt DESC")
    fun observeWishlist(): Flow<List<WishlistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlistItem(item: WishlistItemEntity): Long

    @Query("UPDATE wishlist_items SET purchased = :purchased WHERE id = :itemId")
    suspend fun setWishlistPurchased(itemId: Long, purchased: Boolean)

    @Delete
    suspend fun deleteWishlistItem(item: WishlistItemEntity)
}
