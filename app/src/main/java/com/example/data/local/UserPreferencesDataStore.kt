package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.FitPreference
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.atelierDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "atelier_preferences"
)

class UserPreferencesDataStore(private val context: Context) {
    private object Keys {
        val ACTIVE_BASE_PHOTO_ID = longPreferencesKey("active_base_photo_id")
        val MAX_IMAGE_SIZE_PX = intPreferencesKey("max_image_size_px")
        val JPEG_QUALITY = intPreferencesKey("jpeg_quality")
        val FIT_PREFERENCE = stringPreferencesKey("fit_preference")
        val INCLUDE_WATERMARK = booleanPreferencesKey("include_watermark")
    }

    val preferences: Flow<UserPreferences> = context.atelierDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                activeBasePhotoId = prefs[Keys.ACTIVE_BASE_PHOTO_ID] ?: -1L,
                maxImageSizePx = (prefs[Keys.MAX_IMAGE_SIZE_PX] ?: 1024).coerceIn(640, 1440),
                jpegQuality = (prefs[Keys.JPEG_QUALITY] ?: 84).coerceIn(60, 95),
                fitPreference = FitPreference.fromId(
                    prefs[Keys.FIT_PREFERENCE] ?: FitPreference.TAILORED.id
                ),
                includeWatermark = prefs[Keys.INCLUDE_WATERMARK] ?: true
            )
        }

    suspend fun setActiveBasePhotoId(photoId: Long) {
        context.atelierDataStore.edit { it[Keys.ACTIVE_BASE_PHOTO_ID] = photoId }
    }

    suspend fun setMaxImageSizePx(sizePx: Int) {
        context.atelierDataStore.edit { it[Keys.MAX_IMAGE_SIZE_PX] = sizePx.coerceIn(640, 1440) }
    }

    suspend fun setJpegQuality(quality: Int) {
        context.atelierDataStore.edit { it[Keys.JPEG_QUALITY] = quality.coerceIn(60, 95) }
    }

    suspend fun setFitPreference(fitPreference: FitPreference) {
        context.atelierDataStore.edit { it[Keys.FIT_PREFERENCE] = fitPreference.id }
    }

    suspend fun setIncludeWatermark(enabled: Boolean) {
        context.atelierDataStore.edit { it[Keys.INCLUDE_WATERMARK] = enabled }
    }
}
