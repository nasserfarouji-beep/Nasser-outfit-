package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.WardrobeItemEntity
import com.example.data.model.FitPreference
import com.example.data.model.OutfitStyleNote
import com.example.data.model.StyleTag
import com.example.data.model.WardrobeCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/**
 * Keyless Firebase AI Logic implementation of [VirtualTryOnEngine].
 * Uses `gemini-nano-banana-2.1` for virtual try-on editing and `gemini-4-hydrogen`
 * (with automatic `gemini-3.5-flash-lite` failover) for editorial styling notes.
 */
class VirtualTryOnService(
    private val appContext: Context? = null
) : VirtualTryOnEngine {

    override val providerName: String = "Firebase AI"
    override val isDemoMode: Boolean = false

    private fun ensureFirebaseReady() {
        val ready = if (appContext != null) {
            ensureFirebaseInitialized(appContext)
        } else {
            FirebaseRuntimeState.status.value.isInitialized
        }
        if (!ready) {
            val reason = FirebaseRuntimeState.status.value.reason.ifBlank {
                "Firebase AI isn't configured in this build. Use Demo Preview or add a REST API key in Settings."
            }
            throw FirebaseNotConfiguredException(reason)
        }
    }

    private fun wrapIfUninitialized(e: Exception): Exception {
        val msg = e.message.orEmpty()
        return if (e is IllegalStateException && msg.contains("Default FirebaseApp is not initialized", ignoreCase = true)) {
            FirebaseRuntimeState.markUnavailable(
                "Firebase config (google-services.json) is missing in this build. Use a REST API key or Demo Preview."
            )
            FirebaseNotConfiguredException(FirebaseRuntimeState.status.value.reason, e)
        } else {
            e
        }
    }

    private val tryOnImageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_TRY_ON_IMAGE,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val styleNoteSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short 2-4 word luxury editorial look name"),
            "occasion" to Schema.string(description = "Best occasion such as Smart Casual, Gallery Evening, or Studio Minimal"),
            "harmonyScore" to Schema.integer(description = "Color and silhouette cohesion score from 70 to 99"),
            "stylingNote" to Schema.string(description = "Concise 1-2 sentence stylist note with practical wearing advice")
        )
    )

    private fun styleConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = styleNoteSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStylistModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_PRIMARY_TEXT,
            generationConfig = styleConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStylistModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FALLBACK_TEXT,
            generationConfig = styleConfig(ThinkingLevel.MINIMAL)
        )
    }

    override suspend fun generateVirtualTryOn(
        basePhotoBitmap: Bitmap,
        garments: List<GarmentBitmapInput>,
        fitPreference: FitPreference
    ): Bitmap {
        val garmentSummaryLines = garments.mapIndexed { index, input ->
            val categoryLabel = WardrobeCategory.fromId(input.item.category).label
            val typeDetail = input.item.subType.takeIf { it.isNotBlank() }?.let { " / $it" }.orEmpty()
            val styleDetail = StyleTag.fromId(input.item.styleTag).label
            val colorDetail = input.item.colorTag.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            "Reference garment ${index + 1} [$categoryLabel$typeDetail, $styleDetail]: ${input.item.name}$colorDetail."
        }.joinToString("\n")

        val prompt = content {
            text(
                """
                Perform a photorealistic virtual try-on fashion edit.
                Image 1 is the base person photo. Keep the person's exact face, facial features, hair, skin tone, body proportions, height, pose, hands, expression, camera framing, and background lighting completely unchanged.
                Realistically dress the person in the following reference garment(s), keeping exact colors, fabric textures, seams, silhouettes, and natural folds and shadows that match the person's pose and scene lighting:
                $garmentSummaryLines
                Fit direction: ${fitPreference.promptHint}
                Output a single clean full-resolution photorealistic fashion photograph with no text, borders, watermarks, or split panels.
                """.trimIndent()
            )
            image(basePhotoBitmap)
            garments.forEach { garment ->
                image(garment.bitmap)
            }
        }

        ensureFirebaseReady()
        val response = try {
            withTimeout(TRY_ON_TIMEOUT_MS) {
                tryOnImageModel.generateContent(prompt)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw wrapIfUninitialized(e)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()

        return imagePart?.image
            ?: throw TryOnApiException(message = "No try-on image was returned by Firebase AI. Please try again.")
    }

    override suspend fun testConnection(): ConnectionTestResult {
        val startMs = System.currentTimeMillis()
        return try {
            ensureFirebaseReady()
            val response = withTimeout(15_000L) {
                fallbackStylistModel.generateContent("Return JSON with title='Connected', occasion='Test', harmonyScore=95, stylingNote='Ready'.")
            }
            val elapsed = System.currentTimeMillis() - startMs
            if (!response.text.isNullOrBlank()) {
                ConnectionTestResult.Success(
                    message = "Firebase AI Logic ready via App Check",
                    latencyMs = elapsed
                )
            } else {
                ConnectionTestResult.NetworkError("Firebase AI returned an empty test response.")
            }
        } catch (e: FirebaseNotConfiguredException) {
            ConnectionTestResult.DemoActive(e.message)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val wrapped = wrapIfUninitialized(e)
            if (wrapped is FirebaseNotConfiguredException) {
                return ConnectionTestResult.DemoActive(wrapped.message)
            }
            Log.e(TAG, "Firebase AI connection test failed", e)
            val msg = e.localizedMessage.orEmpty()
            if (msg.contains("403", ignoreCase = true) || msg.contains("app check", ignoreCase = true)) {
                ConnectionTestResult.InvalidKey("App Check rejected request (HTTP 403). Verify Firebase provisioning.")
            } else {
                ConnectionTestResult.NetworkError(msg.ifBlank { "Could not reach Firebase AI Logic." })
            }
        }
    }

    suspend fun generateStyleNote(
        items: List<WardrobeItemEntity>,
        fitPreference: FitPreference
    ): OutfitStyleNote {
        val description = items.joinToString("; ") { item ->
            val cat = WardrobeCategory.fromId(item.category).label
            val sub = item.subType.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            val style = StyleTag.fromId(item.styleTag).label
            val color = item.colorTag.takeIf { it.isNotBlank() }?.let { ", $it" }.orEmpty()
            "$cat$sub [$style]: ${item.name}$color"
        }
        val prompt = """
            You are a personal fashion stylist for Nasser Outfit. Review this outfit pairing and respond in JSON:
            Pieces: $description
            Desired fit: ${fitPreference.label} (${fitPreference.promptHint})
        """.trimIndent()

        ensureFirebaseReady()
        val jsonText = try {
            runWithFallback(primaryStylistModel, fallbackStylistModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw wrapIfUninitialized(e)
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Stylist returned an empty response.")
        }
        val obj = JSONObject(jsonText)
        return OutfitStyleNote(
            title = obj.optString("title", "Curated Look").trim().ifBlank { "Curated Look" },
            occasion = obj.optString("occasion", "Smart Casual").trim().ifBlank { "Smart Casual" },
            harmonyScore = obj.optInt("harmonyScore", 90).coerceIn(70, 99),
            stylingNote = obj.optString("stylingNote", "Balanced proportions and cohesive tones.").trim()
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TEXT_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary stylist model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary stylist model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TEXT_TIMEOUT_MS) { block(fallback) }
    }

    companion object {
        private const val TAG = "VirtualTryOnService"
        const val MODEL_TRY_ON_IMAGE = "gemini-nano-banana-2.1"
        const val MODEL_PRIMARY_TEXT = "gemini-4-hydrogen"
        const val MODEL_FALLBACK_TEXT = "gemini-3.5-flash-lite"

        private const val TRY_ON_TIMEOUT_MS = 60_000L
        private const val PRIMARY_TEXT_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TEXT_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
