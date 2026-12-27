package com.example.data.ai

import com.example.BuildConfig

enum class TryOnProvider(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModelId: String,
    val requiresApiKey: Boolean,
    val description: String,
    val apiKeyHelpUrl: String = ""
) {
    GEMINI_API(
        id = "gemini_api",
        displayName = "Gemini API",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta/models",
        defaultModelId = "gemini-2.5-flash-image",
        requiresApiKey = true,
        description = "Direct Google Gemini REST API — no proxy needed. Paste your AI Studio key, pick a model, and tap Save & Test.",
        apiKeyHelpUrl = "aistudio.google.com/apikey"
    ),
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
        description = "FASHN Virtual Try-On REST endpoint (Bearer token).",
        apiKeyHelpUrl = "fashn.ai"
    ),
    FAL_AI(
        id = "fal_ai",
        displayName = "fal.ai",
        defaultBaseUrl = "https://fal.run/fal-ai/idm-vton",
        defaultModelId = "idm-vton",
        requiresApiKey = true,
        description = "fal.ai IDM-VTON / CatVTON REST endpoint (Key authorization).",
        apiKeyHelpUrl = "fal.ai/dashboard/keys"
    ),
    REPLICATE(
        id = "replicate",
        displayName = "Replicate",
        defaultBaseUrl = "https://api.replicate.com/v1/predictions",
        defaultModelId = "cuuupid/idm-vton",
        requiresApiKey = true,
        description = "Replicate predictions endpoint (Bearer token).",
        apiKeyHelpUrl = "replicate.com/account/api-tokens"
    ),
    CUSTOM_REST(
        id = "custom_rest",
        displayName = "Custom REST",
        defaultBaseUrl = "https://your-api.example.com/v1/try-on",
        defaultModelId = "default",
        requiresApiKey = true,
        description = "Any JSON/base64 virtual try-on proxy. Google Gemini URLs are also auto-detected."
    ),
    DEMO_MODE(
        id = "demo_mode",
        displayName = "Demo Mode",
        defaultBaseUrl = "local://demo-preview",
        defaultModelId = "preview-simulator",
        requiresApiKey = false,
        description = "Local offline preview to test slider, save, and share flows with zero API key."
    );

    companion object {
        fun fromId(id: String?): TryOnProvider =
            entries.firstOrNull { it.id == id } ?: FASHN
    }
}

/**
 * Curated catalog entry shown in Settings → API Settings so users can discover
 * every supported model name and select Provider + Endpoint + Model ID in one tap.
 */
data class AiModelPreset(
    val id: String,
    val displayName: String,
    val modelId: String,
    val provider: TryOnProvider,
    val badge: String,
    val subtitle: String,
    val endpointOverride: String? = null
) {
    val resolvedEndpoint: String
        get() = endpointOverride ?: provider.defaultBaseUrl
}

object AiModelCatalog {
    val presets: List<AiModelPreset> = listOf(
        AiModelPreset(
            id = "gemini_25_flash_image",
            displayName = "Gemini 2.5 Flash Image",
            modelId = "gemini-2.5-flash-image",
            provider = TryOnProvider.GEMINI_API,
            badge = "NO PROXY",
            subtitle = "Nano Banana · Direct try-on & edit (AI Studio key)"
        ),
        AiModelPreset(
            id = "gemini_20_flash_exp_img",
            displayName = "Gemini 2.0 Flash Image",
            modelId = "gemini-2.0-flash-exp-image-generation",
            provider = TryOnProvider.GEMINI_API,
            badge = "NO PROXY",
            subtitle = "Experimental multimodal image generation"
        ),
        AiModelPreset(
            id = "gemini_31_flash_image",
            displayName = "Gemini 3.1 Flash Image",
            modelId = "gemini-3.1-flash-image-preview",
            provider = TryOnProvider.GEMINI_API,
            badge = "PREVIEW",
            subtitle = "Preview Gemini 3.1 Flash image editing"
        ),
        AiModelPreset(
            id = "firebase_nano_banana",
            displayName = "Nano Banana 2.1",
            modelId = "gemini-nano-banana-2.1",
            provider = TryOnProvider.FIREBASE_AI,
            badge = "KEYLESS",
            subtitle = "Firebase AI Logic via App Check"
        ),
        AiModelPreset(
            id = "fashn_tryon_16",
            displayName = "FASHN Try-On v1.6",
            modelId = "tryon-v1.6",
            provider = TryOnProvider.FASHN,
            badge = "TRY-ON",
            subtitle = "Dedicated fashion try-on API (starter credits)"
        ),
        AiModelPreset(
            id = "fal_idm_vton",
            displayName = "IDM-VTON (fal.ai)",
            modelId = "fal-ai/idm-vton",
            provider = TryOnProvider.FAL_AI,
            badge = "OPEN MODEL",
            subtitle = "Open-weights virtual try-on via fal.ai",
            endpointOverride = "https://fal.run/fal-ai/idm-vton"
        ),
        AiModelPreset(
            id = "fal_cat_vton",
            displayName = "CatVTON (fal.ai)",
            modelId = "fal-ai/cat-vton",
            provider = TryOnProvider.FAL_AI,
            badge = "OPEN MODEL",
            subtitle = "Fast lightweight garment transfer via fal.ai",
            endpointOverride = "https://fal.run/fal-ai/cat-vton"
        ),
        AiModelPreset(
            id = "fal_fashn_15",
            displayName = "FASHN v1.5 (fal.ai)",
            modelId = "fal-ai/fashn/tryon/v1.5",
            provider = TryOnProvider.FAL_AI,
            badge = "TRY-ON",
            subtitle = "FASHN try-on hosted on fal.ai",
            endpointOverride = "https://fal.run/fal-ai/fashn/tryon/v1.5"
        ),
        AiModelPreset(
            id = "rep_idm_vton",
            displayName = "IDM-VTON (Replicate)",
            modelId = "cuuupid/idm-vton",
            provider = TryOnProvider.REPLICATE,
            badge = "OPEN MODEL",
            subtitle = "Popular virtual try-on model on Replicate"
        ),
        AiModelPreset(
            id = "rep_oot_diffusion",
            displayName = "OOTDiffusion (Replicate)",
            modelId = "viktorfa/oot_diffusion",
            provider = TryOnProvider.REPLICATE,
            badge = "OPEN MODEL",
            subtitle = "Garment diffusion try-on on Replicate"
        ),
        AiModelPreset(
            id = "rep_nano_banana",
            displayName = "Nano Banana (Replicate)",
            modelId = "google/nano-banana",
            provider = TryOnProvider.REPLICATE,
            badge = "IMAGE EDIT",
            subtitle = "Hosted Gemini image editing on Replicate"
        ),
        AiModelPreset(
            id = "custom_proxy_default",
            displayName = "Custom JSON Proxy",
            modelId = "default",
            provider = TryOnProvider.CUSTOM_REST,
            badge = "PROXY",
            subtitle = "Cloudflare Worker / FastAPI / your endpoint"
        ),
        AiModelPreset(
            id = "demo_offline",
            displayName = "Offline Demo Preview",
            modelId = "preview-simulator",
            provider = TryOnProvider.DEMO_MODE,
            badge = "FREE OFFLINE",
            subtitle = "Zero key needed · works without internet"
        )
    )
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
            buildConfigApiKey.isNotBlank() && buildConfigBaseUrl.contains("generativelanguage.googleapis.com", true) -> TryOnProvider.GEMINI_API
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
