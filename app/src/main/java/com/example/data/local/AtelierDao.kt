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
}
