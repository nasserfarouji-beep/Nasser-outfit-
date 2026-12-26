package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.example.data.ai.ApiConfig
import com.example.data.ai.ApiConfigSnapshot
import com.example.data.ai.FirebaseRuntimeState
import com.example.data.ai.TryOnProvider
import com.example.data.web.WebSearchConfig
import com.example.data.web.WebSearchProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Zero-dependency encrypted preferences store backed by hardware-assisted Android Keystore
 * (AES-256-GCM) for securely persisting user-supplied Virtual Try-On API keys.
 */
class SecureApiKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _configSnapshot = MutableStateFlow(loadSnapshot())
    val configSnapshot: StateFlow<ApiConfigSnapshot> = _configSnapshot.asStateFlow()

    private val _webSearchConfig = MutableStateFlow(loadWebSearchConfig())
    val webSearchConfig: StateFlow<WebSearchConfig> = _webSearchConfig.asStateFlow()

    fun loadSnapshot(firebaseAvailable: Boolean = FirebaseRuntimeState.status.value.isInitialized): ApiConfigSnapshot {
        val providerId = prefs.getString(KEY_PROVIDER, null)
        val savedProvider = providerId?.let { TryOnProvider.fromId(it) }
        val decryptedKey = readDecryptedKey()
        val baseUrl = prefs.getString(KEY_BASE_URL, "").orEmpty()
        val modelId = prefs.getString(KEY_MODEL_ID, "").orEmpty()
        return ApiConfig.resolve(
            savedProvider = savedProvider,
            savedEncryptedKey = decryptedKey,
            savedBaseUrl = baseUrl,
            savedModelId = modelId,
            firebaseAvailable = firebaseAvailable
        )
    }

    /**
     * Switches the active Try-On engine without erasing any previously saved encrypted API key,
     * endpoint URL, or model ID so users can toggle cleanly between Firebase AI, REST API, and Demo Mode.
     */
    fun selectProvider(provider: TryOnProvider) {
        prefs.edit()
            .putString(KEY_PROVIDER, provider.id)
            .commit()
        _configSnapshot.value = loadSnapshot()
    }

    fun getLastConfiguredRestProvider(): TryOnProvider {
        val currentId = prefs.getString(KEY_PROVIDER, null)
        val current = currentId?.let { TryOnProvider.fromId(it) }
        if (current != null && current.requiresApiKey) return current
        val baseUrl = prefs.getString(KEY_BASE_URL, "").orEmpty()
        return when {
            baseUrl.contains("fal.", true) -> TryOnProvider.FAL_AI
            baseUrl.contains("replicate", true) -> TryOnProvider.REPLICATE
            baseUrl.contains("fashn", true) -> TryOnProvider.FASHN
            baseUrl.isNotBlank() && !baseUrl.startsWith("firebase://") && !baseUrl.startsWith("local://") -> TryOnProvider.CUSTOM_REST
            else -> TryOnProvider.FASHN
        }
    }

    fun saveSettings(
        provider: TryOnProvider,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ) {
        val editor = prefs.edit()
            .putString(KEY_PROVIDER, provider.id)

        // Only overwrite endpoint/key/model fields when configuring a key-requiring REST provider
        // so switching to Firebase AI or Demo Mode preserves saved REST credentials.
        if (provider.requiresApiKey) {
            editor
                .putString(KEY_BASE_URL, baseUrl.trim())
                .putString(KEY_MODEL_ID, modelId.trim())

            val trimmedKey = apiKey.trim()
            if (trimmedKey.isBlank()) {
                editor.remove(KEY_API_CIPHERTEXT).remove(KEY_API_IV)
            } else {
                val encrypted = encrypt(trimmedKey)
                if (encrypted != null) {
                    editor.putString(KEY_API_CIPHERTEXT, encrypted.first)
                        .putString(KEY_API_IV, encrypted.second)
                } else {
                    Log.e(TAG, "Encryption failed; refusing to store plaintext key.")
                }
            }
        }
        editor.commit()
        _configSnapshot.value = loadSnapshot()
    }

    fun clearApiKey() {
        prefs.edit()
            .remove(KEY_API_CIPHERTEXT)
            .remove(KEY_API_IV)
            .commit()
        _configSnapshot.value = loadSnapshot()
    }

    fun loadWebSearchConfig(): WebSearchConfig {
        val providerId = prefs.getString(KEY_WEB_SEARCH_PROVIDER, null)
        val savedProvider = providerId?.let { WebSearchProvider.fromId(it) }
        val decryptedKey = readDecryptedKeyFor(KEY_WEB_SEARCH_CIPHERTEXT, KEY_WEB_SEARCH_IV)
        val baseUrl = prefs.getString(KEY_WEB_SEARCH_BASE_URL, "").orEmpty()
        return WebSearchConfig.resolve(
            savedProvider = savedProvider,
            savedEncryptedKey = decryptedKey,
            savedBaseUrl = baseUrl
        )
    }

    fun saveWebSearchSettings(
        provider: WebSearchProvider,
        apiKey: String,
        baseUrl: String
    ) {
        val editor = prefs.edit()
            .putString(KEY_WEB_SEARCH_PROVIDER, provider.id)
            .putString(KEY_WEB_SEARCH_BASE_URL, baseUrl.trim())
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            editor.remove(KEY_WEB_SEARCH_CIPHERTEXT).remove(KEY_WEB_SEARCH_IV)
        } else {
            val encrypted = encrypt(trimmedKey)
            if (encrypted != null) {
                editor.putString(KEY_WEB_SEARCH_CIPHERTEXT, encrypted.first)
                    .putString(KEY_WEB_SEARCH_IV, encrypted.second)
            } else {
                Log.e(TAG, "Encryption failed; refusing to store plaintext search key.")
            }
        }
        editor.commit()
        _webSearchConfig.value = loadWebSearchConfig()
    }

    fun clearWebSearchKey() {
        prefs.edit()
            .remove(KEY_WEB_SEARCH_CIPHERTEXT)
            .remove(KEY_WEB_SEARCH_IV)
            .commit()
        _webSearchConfig.value = loadWebSearchConfig()
    }

    private fun readDecryptedKey(): String = readDecryptedKeyFor(KEY_API_CIPHERTEXT, KEY_API_IV)

    private fun readDecryptedKeyFor(cipherKey: String, ivKey: String): String {
        val ciphertextB64 = prefs.getString(cipherKey, null) ?: return ""
        val ivB64 = prefs.getString(ivKey, null) ?: return ""
        return runCatching {
            val ciphertext = Base64.decode(ciphertextB64, Base64.NO_WRAP)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.onFailure {
            Log.e(TAG, "Failed decrypting stored API key; clearing stale entry.", it)
            prefs.edit().remove(cipherKey).remove(ivKey).apply()
        }.getOrDefault("")
    }

    private fun encrypt(plaintext: String): Pair<String, String>? {
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encryptedBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(encryptedBytes, Base64.NO_WRAP) to
                Base64.encodeToString(iv, Base64.NO_WRAP)
        }.onFailure {
            Log.e(TAG, "Failed encrypting API key", it)
        }.getOrNull()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val TAG = "SecureApiKeyStore"
        private const val PREFS_NAME = "atelier_secure_api_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "atelier_tryon_api_master_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        private const val KEY_PROVIDER = "provider_id"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_MODEL_ID = "model_id"
        private const val KEY_API_CIPHERTEXT = "api_key_ciphertext"
        private const val KEY_API_IV = "api_key_iv"

        private const val KEY_WEB_SEARCH_PROVIDER = "web_search_provider_id"
        private const val KEY_WEB_SEARCH_BASE_URL = "web_search_base_url"
        private const val KEY_WEB_SEARCH_CIPHERTEXT = "web_search_api_ciphertext"
        private const val KEY_WEB_SEARCH_IV = "web_search_api_iv"
    }
}
