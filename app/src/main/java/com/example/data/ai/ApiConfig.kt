package com.example.data.ai

import com.example.BuildConfig

enum class TryOnProvider(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModelId: String,
    val requiresApiKey: Boolean,
    val description: String
) {
    FIREBASE_AI(
        id = "firebase_ai",
        displayName = "Firebase AI",
        defaultBaseUrl = "firebase://ai-logic",
        defaultModelId = "gemini-nano-banana-2.1",
        requiresApiKey = false,
        description = "Optional keyless Gemini editing (requires google-services.json & App Check)."
    ),
    FASHN(
        id = "fashn",
        displayName = "FASHN",
        defaultBaseUrl = "https://api.fashn.ai/v1/run",
        defaultModelId = "tryon-v1.6",
        requiresApiKey = true,
        description = "FASHN Virtual Try-On REST endpoint (Bearer token)."
    ),
    FAL_AI(
        id = "fal_ai",
        displayName = "fal.ai",
        defaultBaseUrl = "https://fal.run/fal-ai/idm-vton",
        defaultModelId = "idm-vton",
        requiresApiKey = true,
        description = "fal.ai IDM-VTON REST endpoint (Key authorization)."
    ),
    REPLICATE(
        id = "replicate",
        displayName = "Replicate",
        defaultBaseUrl = "https://api.replicate.com/v1/predictions",
        defaultModelId = "cuuupid/idm-vton",
        requiresApiKey = true,
        description = "Replicate predictions endpoint (Bearer token)."
    ),
    CUSTOM_REST(
        id = "custom_rest",
        displayName = "Custom REST",
        defaultBaseUrl = "https://your-api.example.com/v1/try-on",
        defaultModelId = "default",
        requiresApiKey = true,
        description = "Any JSON/base64 virtual try-on proxy or REST endpoint."
    ),
    DEMO_MODE(
        id = "demo_mode",
        displayName = "Demo Mode",
        defaultBaseUrl = "local://demo-preview",
        defaultModelId = "preview-simulator",
        requiresApiKey = false,
        description = "Local preview overlay to test slider, save, and share flows."
    );

    companion object {
        fun fromId(id: String?): TryOnProvider =
            entries.firstOrNull { it.id == id } ?: FASHN
    }
}

data class ApiConfigSnapshot(
    val provider: TryOnProvider,
    val apiKey: String,
    val baseUrl: String,
    val modelId: String,
    val keySourceLabel: String,
    val firebaseAvailable: Boolean = true
) {
    val hasValidRestKey: Boolean
        get() = apiKey.isNotBlank() && !apiKey.startsWith("MY_")

    val isFirebaseMissingFallback: Boolean
        get() = provider == TryOnProvider.FIREBASE_AI && !firebaseAvailable

    val isUsingDemoFallback: Boolean
        get() = provider == TryOnProvider.DEMO_MODE ||
            (provider.requiresApiKey && !hasValidRestKey) ||
            isFirebaseMissingFallback

    fun maskedKey(): String = when {
        apiKey.isBlank() -> "Not set"
        apiKey.length <= 8 -> "••••••••"
        else -> "${apiKey.take(4)}••••${apiKey.takeLast(4)}"
    }
}

/**
 * Single centralized configuration source for AI Virtual Try-On providers.
 * Reads optional build-time defaults from BuildConfig (.env via Secrets Gradle Plugin)
 * and overlays any user-saved overrides encrypted in Android Keystore.
 */
object ApiConfig {
    const val CONNECT_TIMEOUT_SECONDS = 60L
    const val READ_TIMEOUT_SECONDS = 60L
    const val WRITE_TIMEOUT_SECONDS = 60L
    const val MAX_PAYLOAD_IMAGE_PX = 1024
    const val PAYLOAD_JPEG_QUALITY = 85

    private fun sanitizeEnvValue(raw: String): String {
        val trimmed = raw.trim().removeSurrounding("\"")
        return if (trimmed.isBlank() || trimmed.startsWith("MY_")) "" else trimmed
    }

    val buildConfigApiKey: String
        get() = sanitizeEnvValue(runCatching { BuildConfig.TRY_ON_API_KEY }.getOrDefault(""))

    val buildConfigBaseUrl: String
        get() = sanitizeEnvValue(runCatching { BuildConfig.TRY_ON_BASE_URL }.getOrDefault(""))

    val buildConfigModelId: String
        get() = sanitizeEnvValue(runCatching { BuildConfig.TRY_ON_MODEL_ID }.getOrDefault(""))

    fun resolve(
        savedProvider: TryOnProvider?,
        savedEncryptedKey: String,
        savedBaseUrl: String,
        savedModelId: String,
        firebaseAvailable: Boolean = true
    ): ApiConfigSnapshot {
        val provider = savedProvider ?: when {
            buildConfigApiKey.isNotBlank() && buildConfigBaseUrl.contains("fashn", true) -> TryOnProvider.FASHN
            buildConfigApiKey.isNotBlank() && buildConfigBaseUrl.contains("fal.", true) -> TryOnProvider.FAL_AI
            buildConfigApiKey.isNotBlank() && buildConfigBaseUrl.contains("replicate", true) -> TryOnProvider.REPLICATE
            buildConfigApiKey.isNotBlank() && buildConfigBaseUrl.isNotBlank() -> TryOnProvider.CUSTOM_REST
            else -> TryOnProvider.FASHN
        }

        val resolvedKey = savedEncryptedKey.ifBlank { buildConfigApiKey }
        val keySource = when {
            savedEncryptedKey.isNotBlank() -> "Saved in Encrypted Storage"
            buildConfigApiKey.isNotBlank() -> "BuildConfig (.env)"
            provider == TryOnProvider.FIREBASE_AI && firebaseAvailable -> "App Check (Keyless)"
            provider == TryOnProvider.FIREBASE_AI -> "Firebase Not Configured (Demo Fallback)"
            else -> "Not configured (Demo Fallback)"
        }

        val resolvedUrl = savedBaseUrl.ifBlank {
            buildConfigBaseUrl.ifBlank { provider.defaultBaseUrl }
        }
        val resolvedModel = savedModelId.ifBlank {
            buildConfigModelId.ifBlank { provider.defaultModelId }
        }

        return ApiConfigSnapshot(
            provider = provider,
            apiKey = resolvedKey,
            baseUrl = resolvedUrl,
            modelId = resolvedModel,
            keySourceLabel = keySource,
            firebaseAvailable = firebaseAvailable
        )
    }
}
