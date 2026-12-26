package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.example.data.ai.ApiConfig
import com.example.data.ai.ApiConfigSnapshot
import com.example.data.ai.TryOnProvider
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

    fun loadSnapshot(): ApiConfigSnapshot {
        val providerId = prefs.getString(KEY_PROVIDER, null)
        val savedProvider = providerId?.let { TryOnProvider.fromId(it) }
        val decryptedKey = readDecryptedKey()
        val baseUrl = prefs.getString(KEY_BASE_URL, "").orEmpty()
        val modelId = prefs.getString(KEY_MODEL_ID, "").orEmpty()
        return ApiConfig.resolve(
            savedProvider = savedProvider,
            savedEncryptedKey = decryptedKey,
            savedBaseUrl = baseUrl,
            savedModelId = modelId
        )
    }

    fun saveSettings(
        provider: TryOnProvider,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ) {
        val editor = prefs.edit()
            .putString(KEY_PROVIDER, provider.id)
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

    private fun readDecryptedKey(): String {
        val ciphertextB64 = prefs.getString(KEY_API_CIPHERTEXT, null) ?: return ""
        val ivB64 = prefs.getString(KEY_API_IV, null) ?: return ""
        return runCatching {
            val ciphertext = Base64.decode(ciphertextB64, Base64.NO_WRAP)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.onFailure {
            Log.e(TAG, "Failed decrypting stored API key; clearing stale entry.", it)
            prefs.edit().remove(KEY_API_CIPHERTEXT).remove(KEY_API_IV).apply()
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
    }
}
