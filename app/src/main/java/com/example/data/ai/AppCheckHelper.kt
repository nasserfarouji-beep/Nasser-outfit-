package com.example.data.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

data class FirebaseInitStatus(
    val isInitialized: Boolean = false,
    val projectId: String = "",
    val reason: String = "Firebase has not been initialized yet."
)

object FirebaseRuntimeState {
    private val _status = MutableStateFlow(FirebaseInitStatus())
    val status: StateFlow<FirebaseInitStatus> = _status.asStateFlow()

    fun markInitialized(projectId: String) {
        _status.value = FirebaseInitStatus(
            isInitialized = true,
            projectId = projectId,
            reason = ""
        )
    }

    fun markUnavailable(reason: String) {
        _status.value = FirebaseInitStatus(
            isInitialized = false,
            projectId = "",
            reason = reason
        )
    }
}

/**
 * Safely ensures the default [FirebaseApp] is initialized on startup using compiled
 * `google-services.json` resources without throwing if the config is absent in a build.
 */
fun ensureFirebaseInitialized(context: Context): Boolean {
    val appContext = context.applicationContext ?: context
    return try {
        val existing = FirebaseApp.getApps(appContext).firstOrNull()
        if (existing != null) {
            FirebaseRuntimeState.markInitialized(existing.options.projectId.orEmpty())
            return true
        }

        val defaultApp = FirebaseApp.initializeApp(appContext)
            ?: buildFirebaseOptionsFromResources(appContext)?.let { options ->
                FirebaseApp.initializeApp(appContext, options)
            }

        if (defaultApp != null) {
            FirebaseRuntimeState.markInitialized(defaultApp.options.projectId.orEmpty())
            Log.d(TAG, "Default FirebaseApp initialized for project '${defaultApp.options.projectId}'.")
            true
        } else {
            val message = "Firebase config (google-services.json) is missing in this build. Use a REST API key or Demo Preview."
            FirebaseRuntimeState.markUnavailable(message)
            Log.w(TAG, message)
            false
        }
    } catch (e: Exception) {
        val message = "Firebase initialization failed: ${e.localizedMessage ?: "unknown error"}"
        FirebaseRuntimeState.markUnavailable(message)
        Log.e(TAG, message, e)
        false
    }
}

private fun buildFirebaseOptionsFromResources(context: Context): FirebaseOptions? {
    fun readString(name: String): String {
        val resId = context.resources.getIdentifier(name, "string", context.packageName)
        return if (resId != 0) context.getString(resId).trim() else ""
    }

    val appId = readString("google_app_id")
    val apiKey = readString("google_api_key")
    val projectId = readString("project_id")
    if (appId.isBlank() || apiKey.isBlank() || projectId.isBlank()) {
        return null
    }

    val builder = FirebaseOptions.Builder()
        .setApplicationId(appId)
        .setApiKey(apiKey)
        .setProjectId(projectId)

    readString("gcm_defaultSenderId").takeIf { it.isNotBlank() }?.let { builder.setGcmSenderId(it) }
    readString("google_storage_bucket").takeIf { it.isNotBlank() }?.let { builder.setStorageBucket(it) }
    readString("firebase_database_url").takeIf { it.isNotBlank() }?.let { builder.setDatabaseUrl(it) }
    return builder.build()
}

fun configureAppCheck(context: Context, intent: Intent?) {
    val appContext = context.applicationContext ?: context
    try {
        if (!ensureFirebaseInitialized(appContext)) {
            Log.w(TAG, "Skipping App Check setup because FirebaseApp is not configured.")
            return
        }

        val firebaseApp = FirebaseApp.getApps(appContext).firstOrNull() ?: return

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = firebaseApp.persistenceKey
                val prefs = appContext.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Must use commit() synchronously so the debug token is persisted
                // before DebugAppCheckProviderFactory initializes.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in launch Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = appContext.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                appContext.packageName
            )
            if (resId != 0) {
                val siteKey = appContext.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

