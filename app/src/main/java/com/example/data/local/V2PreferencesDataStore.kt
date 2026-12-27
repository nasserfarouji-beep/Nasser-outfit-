package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BodyBuild
import com.example.data.model.HairColor
import com.example.data.model.HairStyle
import com.example.data.model.MannequinConfig
import com.example.data.model.MannequinPose
import com.example.data.model.MannequinProfile
import com.example.data.model.SkinTone
import com.example.data.model.StudioBackground
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.v2DataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nasser_outfit_v2_prefs"
)

data class AppV2Preferences(
    val language: AppLanguage = AppLanguage.FR,
    val themeMode: AppThemeMode = AppThemeMode.OBSIDIENNE,
    val amoledBlack: Boolean = false,
    val useMetricUnits: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val favoriteStylesCsv: String = "casual,streetwear",
    val weatherCity: String = "Casablanca",
    val aiConsentGranted: Boolean = false,
    val quickBubbleXFraction: Float = 0.86f,
    val quickBubbleYFraction: Float = 0.56f,
    val mannequin: MannequinConfig = MannequinConfig()
)

class V2PreferencesDataStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val USE_METRIC = booleanPreferencesKey("use_metric")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val FAV_STYLES = stringPreferencesKey("favorite_styles")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val AI_CONSENT = booleanPreferencesKey("ai_consent")
        val BUBBLE_X = floatPreferencesKey("bubble_x")
        val BUBBLE_Y = floatPreferencesKey("bubble_y")
        val M_PROFILE = stringPreferencesKey("m_profile")
        val M_SKIN = stringPreferencesKey("m_skin")
        val M_HAIR = stringPreferencesKey("m_hair")
        val M_HAIR_COLOR = stringPreferencesKey("m_hair_color")
        val M_BUILD = stringPreferencesKey("m_build")
        val M_HEIGHT = floatPreferencesKey("m_height")
        val M_POSE = stringPreferencesKey("m_pose")
        val M_BREATHING = booleanPreferencesKey("m_breathing")
        val M_BG = stringPreferencesKey("m_bg")
        val M_CUSTOM_BG = stringPreferencesKey("m_custom_bg")
    }

    val preferences: Flow<AppV2Preferences> = context.v2DataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { p ->
            val profile = MannequinProfile.fromId(p[Keys.M_PROFILE])
            val defaultHair = if (profile.isFemale) HairStyle.F_WAVY.id else HairStyle.M_SHORT.id
            AppV2Preferences(
                language = AppLanguage.fromCode(p[Keys.LANGUAGE]),
                themeMode = AppThemeMode.fromId(p[Keys.THEME_MODE]),
                amoledBlack = p[Keys.AMOLED_BLACK] ?: false,
                useMetricUnits = p[Keys.USE_METRIC] ?: true,
                onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
                favoriteStylesCsv = p[Keys.FAV_STYLES] ?: "casual,streetwear",
                weatherCity = p[Keys.WEATHER_CITY] ?: "Casablanca",
                aiConsentGranted = p[Keys.AI_CONSENT] ?: false,
                quickBubbleXFraction = (p[Keys.BUBBLE_X] ?: 0.86f).coerceIn(0.05f, 0.92f),
                quickBubbleYFraction = (p[Keys.BUBBLE_Y] ?: 0.56f).coerceIn(0.12f, 0.82f),
                mannequin = MannequinConfig(
                    profile = profile,
                    skinTone = SkinTone.fromId(p[Keys.M_SKIN]),
                    hairStyleId = p[Keys.M_HAIR] ?: defaultHair,
                    hairColor = HairColor.fromId(p[Keys.M_HAIR_COLOR]),
                    bodyBuild = BodyBuild.fromId(p[Keys.M_BUILD]),
                    heightScale = (p[Keys.M_HEIGHT] ?: 1.0f).coerceIn(0.90f, 1.10f),
                    pose = MannequinPose.fromId(p[Keys.M_POSE]),
                    breathingEnabled = p[Keys.M_BREATHING] ?: true,
                    background = StudioBackground.fromId(p[Keys.M_BG]),
                    customBgHex = p[Keys.M_CUSTOM_BG] ?: "#1B2432"
                )
            )
        }

    suspend fun setLanguage(lang: AppLanguage) {
        context.v2DataStore.edit { it[Keys.LANGUAGE] = lang.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.v2DataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.v2DataStore.edit { it[Keys.AMOLED_BLACK] = enabled }
    }

    suspend fun setUseMetricUnits(metric: Boolean) {
        context.v2DataStore.edit { it[Keys.USE_METRIC] = metric }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.v2DataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setFavoriteStyles(csv: String) {
        context.v2DataStore.edit { it[Keys.FAV_STYLES] = csv }
    }

    suspend fun setWeatherCity(city: String) {
        context.v2DataStore.edit { it[Keys.WEATHER_CITY] = city.trim() }
    }

    suspend fun setAiConsentGranted(granted: Boolean) {
        context.v2DataStore.edit { it[Keys.AI_CONSENT] = granted }
    }

    suspend fun setQuickBubblePosition(xFraction: Float, yFraction: Float) {
        context.v2DataStore.edit {
            it[Keys.BUBBLE_X] = xFraction.coerceIn(0.05f, 0.92f)
            it[Keys.BUBBLE_Y] = yFraction.coerceIn(0.12f, 0.82f)
        }
    }

    suspend fun saveMannequinConfig(config: MannequinConfig) {
        context.v2DataStore.edit {
            it[Keys.M_PROFILE] = config.profile.id
            it[Keys.M_SKIN] = config.skinTone.id
            it[Keys.M_HAIR] = config.hairStyleId
            it[Keys.M_HAIR_COLOR] = config.hairColor.id
            it[Keys.M_BUILD] = config.bodyBuild.id
            it[Keys.M_HEIGHT] = config.heightScale.coerceIn(0.90f, 1.10f)
            it[Keys.M_POSE] = config.pose.id
            it[Keys.M_BREATHING] = config.breathingEnabled
            it[Keys.M_BG] = config.background.id
            it[Keys.M_CUSTOM_BG] = config.customBgHex
        }
    }
}
