package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.data.model.FitPreference
import com.example.data.model.StyleTag
import com.example.data.model.WardrobeCategory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Plug-and-play OkHttp REST client implementing [VirtualTryOnEngine] for third-party
 * Virtual Try-On APIs (FASHN, fal.ai, Replicate, or any custom JSON/base64 endpoint).
 *
 * Features:
 * - Shared OkHttpClient connection pool for efficient socket/thread reuse
 * - Automatic image resize (<= 1024px) & JPEG compression before upload
 * - HTTPS enforcement (loopback allowed only for local development)
 * - Bounded async job polling for FASHN (`/v1/status/{id}`) & Replicate (`urls.get` / `/v1/predictions/{id}`)
 * - Safe image download size cap & downsampling to avoid OOM crashes
 */
class AiTryOnApiService(
    private val config: ApiConfigSnapshot
) : VirtualTryOnEngine {

    override val providerName: String get() = config.provider.displayName
    override val isDemoMode: Boolean get() = false

    private val client: OkHttpClient = sharedBaseClient.newBuilder()
        .connectTimeout(ApiConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(ApiConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(ApiConfig.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    private val testClient: OkHttpClient = sharedBaseClient.newBuilder()
        .connectTimeout(TEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    override suspend fun generateVirtualTryOn(
        basePhotoBitmap: Bitmap,
        garments: List<GarmentBitmapInput>,
        fitPreference: FitPreference
    ): Bitmap = withContext(Dispatchers.IO) {
        if (!config.hasValidRestKey) {
            throw TryOnApiException(
                httpCode = 401,
                message = "No API key configured for $providerName. Add one in Settings → API Settings."
            )
        }
        val endpoint = config.baseUrl.trim()
        if (!isAllowedEndpointUrl(endpoint)) {
            throw TryOnApiException(
                message = "Invalid API endpoint URL. Use a valid https:// URL in Settings → API Settings."
            )
        }
        if (garments.isEmpty()) {
            throw TryOnApiException(message = "Select at least one garment item first.")
        }

        // Custom REST endpoints receive the base photo plus ALL selected garments in one request.
        if (config.provider == TryOnProvider.CUSTOM_REST) {
            val modelB64 = bitmapToDataUri(basePhotoBitmap)
            val primaryGarmentB64 = bitmapToDataUri(garments.first().bitmap)
            val payloadJson = buildPayloadForProvider(
                modelDataUri = modelB64,
                garmentDataUri = primaryGarmentB64,
                garments = garments,
                fitPreference = fitPreference
            )
            return@withContext executeTryOnRequest(endpoint, payloadJson)
        }

        // Single-garment REST providers (FASHN, fal.ai, Replicate): compose every selected item sequentially
        // so tops, bottoms, shoes, and accessories are all sent as <=1024px JPEG base64 images.
        var workingBitmap = basePhotoBitmap
        var ownsWorkingBitmap = false
        try {
            garments.forEach { garment ->
                currentCoroutineContext().ensureActive()
                val modelB64 = bitmapToDataUri(workingBitmap)
                val garmentB64 = bitmapToDataUri(garment.bitmap)
                val payloadJson = buildPayloadForProvider(
                    modelDataUri = modelB64,
                    garmentDataUri = garmentB64,
                    garments = listOf(garment),
                    fitPreference = fitPreference
                )
                val nextBitmap = executeTryOnRequest(endpoint, payloadJson)
                if (ownsWorkingBitmap && workingBitmap !== nextBitmap && !workingBitmap.isRecycled) {
                    workingBitmap.recycle()
                }
                workingBitmap = nextBitmap
                ownsWorkingBitmap = true
            }
            workingBitmap
        } catch (e: Exception) {
            if (ownsWorkingBitmap && !workingBitmap.isRecycled) {
                workingBitmap.recycle()
            }
            throw e
        }
    }

    private suspend fun executeTryOnRequest(endpoint: String, payloadJson: JSONObject): Bitmap {
        val requestBuilder = Request.Builder()
            .url(endpoint)
            .applyAuthHeader(config)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .post(payloadJson.toString().toRequestBody(JSON_MEDIA_TYPE))

        if (config.provider == TryOnProvider.REPLICATE) {
            requestBuilder.addHeader("Prefer", "wait=60")
        }

        val responseBody = executeWithErrorHandling(client, requestBuilder.build())
        return resolveBitmapOrPollAsync(responseBody)
    }

    override suspend fun testConnection(): ConnectionTestResult = withContext(Dispatchers.IO) {
        if (!config.hasValidRestKey) {
            return@withContext ConnectionTestResult.InvalidKey(
                "Please enter a valid API key before testing."
            )
        }
        val endpoint = config.baseUrl.trim()
        if (!isAllowedEndpointUrl(endpoint)) {
            return@withContext ConnectionTestResult.NetworkError(
                "Endpoint URL must use https:// (or localhost for local testing)."
            )
        }

        val probeUrl = when (config.provider) {
            TryOnProvider.FASHN -> "https://api.fashn.ai/v1/credits"
            TryOnProvider.REPLICATE -> "https://api.replicate.com/v1/account"
            else -> endpoint
        }

        val startMs = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url(probeUrl)
                .applyAuthHeader(config)
                .addHeader("Accept", "application/json")
                .get()
                .build()

            testClient.newCall(request).execute().use { response ->
                val elapsed = System.currentTimeMillis() - startMs
                when (response.code) {
                    in 200..299 -> ConnectionTestResult.Success(
                        message = "Connected to ${config.provider.displayName}",
                        latencyMs = elapsed
                    )
                    401, 403 -> ConnectionTestResult.InvalidKey(
                        "Invalid or unauthorized API key (HTTP ${response.code})."
                    )
                    405 -> ConnectionTestResult.Success(
                        message = "Host reachable (POST-only endpoint)",
                        latencyMs = elapsed
                    )
                    404 -> ConnectionTestResult.NetworkError(
                        "Endpoint not found (HTTP 404). Verify URL and model ID."
                    )
                    429 -> ConnectionTestResult.NetworkError(
                        "Rate limited (HTTP 429). Key appears valid; retry shortly."
                    )
                    in 500..599 -> ConnectionTestResult.NetworkError(
                        "Provider server error (HTTP ${response.code}). Try again later."
                    )
                    else -> ConnectionTestResult.NetworkError(
                        "Unexpected response (HTTP ${response.code}). Check endpoint URL."
                    )
                }
            }
        } catch (e: UnknownHostException) {
            ConnectionTestResult.NetworkError("Cannot reach server. Check internet connection or endpoint URL.")
        } catch (e: SocketTimeoutException) {
            ConnectionTestResult.NetworkError("Connection timed out after ${TEST_TIMEOUT_SECONDS}s.")
        } catch (e: IOException) {
            Log.e(TAG, "Connection test IO error", e)
            ConnectionTestResult.NetworkError(e.localizedMessage ?: "Network error while contacting provider.")
        } catch (e: Exception) {
            Log.e(TAG, "Connection test error", e)
            ConnectionTestResult.NetworkError(e.localizedMessage ?: "Could not verify endpoint.")
        }
    }

    internal fun buildInstructionPrompt(
        garments: List<GarmentBitmapInput>,
        fitPreference: FitPreference
    ): String {
        val itemDescriptions = garments.joinToString("; ") { g ->
            val categoryLabel = WardrobeCategory.fromId(g.item.category).shortLabel
            val style = StyleTag.fromId(g.item.styleTag).label
            val type = g.item.subType.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            val color = g.item.colorTag.takeIf { it.isNotBlank() }?.let { ", color: $it" }.orEmpty()
            "$categoryLabel: ${g.item.name}$type [$style$color]"
        }
        return "Virtual try-on edit. Preserve the person's exact face, facial features, hair, skin tone, body proportions, pose, hands, camera framing, and original background lighting. Replace ONLY the selected items with the provided garment reference images: $itemDescriptions. Fit guidance: ${fitPreference.promptHint}. Output one crisp, photorealistic editorial image with natural fabric drape, seams, and consistent shadows."
    }

    internal fun buildPayloadForProvider(
        modelDataUri: String,
        garmentDataUri: String,
        garments: List<GarmentBitmapInput>,
        fitPreference: FitPreference
    ): JSONObject {
        val garmentCategory = mapCategoryHint(garments.first().item.category)
        val instructionPrompt = buildInstructionPrompt(garments, fitPreference)

        return when (config.provider) {
            TryOnProvider.FASHN -> JSONObject().apply {
                put("model_name", config.modelId.ifBlank { "tryon-v1.6" })
                put("inputs", JSONObject().apply {
                    put("model_image", modelDataUri)
                    put("garment_image", garmentDataUri)
                    put("category", garmentCategory)
                })
            }

            TryOnProvider.FAL_AI -> JSONObject().apply {
                put("human_image_url", modelDataUri)
                put("garment_image_url", garmentDataUri)
                put("description", instructionPrompt)
            }

            TryOnProvider.REPLICATE -> JSONObject().apply {
                put("version", config.modelId.ifBlank { "cuuupid/idm-vton" })
                put("input", JSONObject().apply {
                    put("human_img", modelDataUri)
                    put("garm_img", garmentDataUri)
                    put("garment_des", instructionPrompt)
                    put("category", garmentCategory)
                })
            }

            else -> JSONObject().apply {
                put("model", config.modelId)
                put("prompt", instructionPrompt)
                put("instruction", instructionPrompt)
                put("person_image", modelDataUri)
                put("garment_image", garmentDataUri)
                put("fit_preference", fitPreference.id)
                put("garments", JSONArray().apply {
                    garments.forEach { g ->
                        put(JSONObject().apply {
                            put("name", g.item.name)
                            put("category", mapCategoryHint(g.item.category))
                            put("sub_type", g.item.subType)
                            put("style_tag", g.item.styleTag)
                            put("color_tag", g.item.colorTag)
                            put("image", bitmapToDataUri(g.bitmap))
                        })
                    }
                })
            }
        }
    }

    private suspend fun resolveBitmapOrPollAsync(bodyString: String): Bitmap {
        val json = runCatching { JSONObject(bodyString) }
            .getOrElse {
                throw TryOnApiException(message = "Invalid JSON response returned by $providerName.")
            }

        extractDirectBitmap(json)?.let { return it }

        // Surface explicit provider error payload if present
        val errorMsg = json.optString("error").ifBlank {
            json.optJSONObject("error")?.optString("message").orEmpty()
        }.ifBlank {
            json.optString("detail")
        }
        if (errorMsg.isNotBlank()) {
            throw TryOnApiException(message = "$providerName error: $errorMsg")
        }

        // Handle async queued jobs for FASHN & Replicate (or custom endpoints returning status URLs)
        val pollUrl = resolvePollUrl(json)
        if (pollUrl != null) {
            return pollAsyncJob(pollUrl)
        }

        val statusId = json.optString("id")
        if (statusId.isNotBlank()) {
            throw TryOnApiException(
                message = "$providerName queued async job ($statusId) without a pollable status URL."
            )
        }

        throw TryOnApiException(
            message = "No image field found in $providerName response. Expected image_base64, b64_json, image.url, or output[0]."
        )
    }

    internal fun extractDirectBitmap(json: JSONObject): Bitmap? {
        // 1. Check direct & nested base64 fields (standard REST, OpenAI-style, and Gemini REST proxy formats)
        val base64Candidate = listOf(
            json.optString("image_base64"),
            json.optString("output_base64"),
            json.optString("output_image"),
            json.optString("result"),
            json.optString("b64_json"),
            json.optString("data").takeUnless { it.startsWith("{") || it.startsWith("[") }.orEmpty(),
            json.optString("image").takeUnless { it.startsWith("{") || it.startsWith("http") }.orEmpty(),
            json.optJSONArray("images")?.optJSONObject(0)?.optString("b64_json").orEmpty(),
            extractGeminiInlineBase64(json)
        ).firstOrNull { candidate ->
            candidate.isNotBlank() &&
                !candidate.startsWith("http://") &&
                !candidate.startsWith("https://") &&
                candidate != "null"
        }.orEmpty()

        if (base64Candidate.isNotBlank()) {
            val cleanB64 = base64Candidate.substringAfter("base64,", base64Candidate).trim()
            val bytes = runCatching { Base64.decode(cleanB64, Base64.DEFAULT) }.getOrNull()
                ?: throw TryOnApiException(message = "Malformed base64 image returned by $providerName.")
            return decodeSafeBitmap(bytes)
                ?: throw TryOnApiException(message = "Could not decode image returned by $providerName.")
        }

        // 2. Check common URL fields across FASHN, fal.ai, Replicate & custom endpoints
        val imageString = json.optString("image")
        val outputString = json.optString("output")
        val urlCandidate = json.optJSONObject("image")?.optString("url").orEmpty()
            .ifBlank { if (imageString.startsWith("http")) imageString else "" }
            .ifBlank { json.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty() }
            .ifBlank { json.optJSONArray("output")?.optString(0).orEmpty() }
            .ifBlank { if (outputString.startsWith("http")) outputString else "" }
            .ifBlank { json.optString("output_url") }
            .ifBlank { json.optString("url") }

        if (urlCandidate.isNotBlank()) {
            if (!isAllowedEndpointUrl(urlCandidate)) {
                throw TryOnApiException(message = "Blocked insecure or invalid image URL from $providerName.")
            }
            return downloadBitmapFromUrl(urlCandidate)
        }
        return null
    }

    private fun extractGeminiInlineBase64(json: JSONObject): String {
        val candidates = json.optJSONArray("candidates") ?: return ""
        for (c in 0 until candidates.length()) {
            val parts = candidates.optJSONObject(c)
                ?.optJSONObject("content")
                ?.optJSONArray("parts") ?: continue
            for (p in 0 until parts.length()) {
                val part = parts.optJSONObject(p) ?: continue
                val inlineData = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                val data = inlineData?.optString("data").orEmpty()
                if (data.isNotBlank()) return data
            }
        }
        return ""
    }

    internal fun resolvePollUrl(json: JSONObject): String? {
        val urlsGet = json.optJSONObject("urls")?.optString("get").orEmpty()
        if (isAllowedEndpointUrl(urlsGet)) return urlsGet

        val statusUrl = json.optString("status_url")
        if (isAllowedEndpointUrl(statusUrl)) return statusUrl

        val id = json.optString("id")
        if (id.isBlank()) return null

        return when (config.provider) {
            TryOnProvider.FASHN -> "https://api.fashn.ai/v1/status/$id"
            TryOnProvider.REPLICATE -> "https://api.replicate.com/v1/predictions/$id"
            else -> null
        }
    }

    private suspend fun pollAsyncJob(pollUrl: String): Bitmap {
        val deadlineMs = System.currentTimeMillis() + ASYNC_POLL_TIMEOUT_MS
        while (System.currentTimeMillis() < deadlineMs) {
            currentCoroutineContext().ensureActive()
            delay(ASYNC_POLL_INTERVAL_MS)

            val pollRequest = Request.Builder()
                .url(pollUrl)
                .applyAuthHeader(config)
                .addHeader("Accept", "application/json")
                .get()
                .build()

            val body = executeWithErrorHandling(client, pollRequest)
            val statusJson = runCatching { JSONObject(body) }
                .getOrElse { throw TryOnApiException(message = "Invalid status JSON from $providerName.") }

            val status = statusJson.optString("status").lowercase()
            when (status) {
                "completed", "succeeded", "success" -> {
                    extractDirectBitmap(statusJson)?.let { return it }
                    throw TryOnApiException(message = "$providerName finished without returning an output image.")
                }
                "failed", "error", "canceled", "cancelled" -> {
                    val detail = statusJson.optString("error").ifBlank {
                        statusJson.optString("detail")
                    }.ifBlank { "status=$status" }
                    throw TryOnApiException(message = "$providerName generation failed: $detail")
                }
                "starting", "processing", "queued", "in_queue", "in_progress", "" -> {
                    // Check if provider already returned output image without explicit completed status
                    extractDirectBitmap(statusJson)?.let { return it }
                }
                else -> {
                    Log.d(TAG, "Async poll status from $providerName: $status")
                }
            }
        }
        throw TryOnApiException(
            message = "$providerName generation timed out while waiting for async result. Please retry."
        )
    }

    private fun executeWithErrorHandling(httpClient: OkHttpClient, request: Request): String {
        try {
            httpClient.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    return bodyString
                }
                throw TryOnApiException(
                    httpCode = response.code,
                    message = mapHttpErrorMessage(providerName, response.code, bodyString)
                )
            }
        } catch (e: TryOnApiException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownHostException) {
            throw TryOnApiException(
                message = "Could not reach $providerName. Check your internet connection and endpoint URL.",
                cause = e
            )
        } catch (e: SocketTimeoutException) {
            throw TryOnApiException(
                message = "$providerName timed out after ${ApiConfig.READ_TIMEOUT_SECONDS} seconds. Please retry.",
                cause = e
            )
        } catch (e: IOException) {
            throw TryOnApiException(
                message = "Network error communicating with $providerName: ${e.localizedMessage ?: "connection lost"}.",
                cause = e
            )
        }
    }

    private fun downloadBitmapFromUrl(url: String): Bitmap {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw TryOnApiException(
                    httpCode = resp.code,
                    message = "Generated image download failed (HTTP ${resp.code})."
                )
            }
            val contentLength = resp.body?.contentLength() ?: -1L
            if (contentLength > MAX_DOWNLOAD_IMAGE_BYTES) {
                throw TryOnApiException(message = "Returned image exceeds 20 MB safety limit.")
            }
            val bytes = resp.body?.bytes()
                ?: throw TryOnApiException(message = "Generated image stream was empty.")
            if (bytes.size > MAX_DOWNLOAD_IMAGE_BYTES) {
                throw TryOnApiException(message = "Returned image exceeds 20 MB safety limit.")
            }
            return decodeSafeBitmap(bytes)
                ?: throw TryOnApiException(message = "Could not decode downloaded result image.")
        }
    }

    private fun decodeSafeBitmap(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (max(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_OUTPUT_BITMAP_PX) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun Request.Builder.applyAuthHeader(cfg: ApiConfigSnapshot): Request.Builder {
        return when (cfg.provider) {
            TryOnProvider.FAL_AI -> addHeader("Authorization", "Key ${cfg.apiKey}")
            else -> addHeader("Authorization", "Bearer ${cfg.apiKey}")
        }
    }

    private fun bitmapToDataUri(source: Bitmap): String {
        val largest = max(source.width, source.height)
        val bitmapToEncode = if (largest > ApiConfig.MAX_PAYLOAD_IMAGE_PX) {
            val scale = ApiConfig.MAX_PAYLOAD_IMAGE_PX.toFloat() / largest.toFloat()
            val w = (source.width * scale).roundToInt().coerceAtLeast(1)
            val h = (source.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(source, w, h, true)
        } else {
            source
        }

        val out = ByteArrayOutputStream()
        bitmapToEncode.compress(Bitmap.CompressFormat.JPEG, ApiConfig.PAYLOAD_JPEG_QUALITY, out)
        if (bitmapToEncode !== source) bitmapToEncode.recycle()
        val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$encoded"
    }

    private fun mapCategoryHint(categoryId: String): String = when (WardrobeCategory.fromId(categoryId)) {
        WardrobeCategory.TOPS -> "tops"
        WardrobeCategory.BOTTOMS -> "bottoms"
        WardrobeCategory.OUTFITS -> "one-pieces"
        WardrobeCategory.SHOES -> "shoes"
        WardrobeCategory.ACCESSORIES -> "accessories"
        WardrobeCategory.ALL -> "auto"
    }

    companion object {
        private const val TAG = "AiTryOnApiService"
        private const val TEST_TIMEOUT_SECONDS = 15L
        private const val ASYNC_POLL_TIMEOUT_MS = 90_000L
        private const val ASYNC_POLL_INTERVAL_MS = 2_000L
        private const val MAX_DOWNLOAD_IMAGE_BYTES = 20 * 1024 * 1024
        private const val MAX_OUTPUT_BITMAP_PX = 2048
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val sharedBaseClient: OkHttpClient by lazy {
            OkHttpClient.Builder().build()
        }

        internal fun isAllowedEndpointUrl(rawUrl: String): Boolean {
            val parsed = rawUrl.trim().toHttpUrlOrNull() ?: return false
            if (parsed.scheme == "https") return true
            if (parsed.scheme == "http") {
                val host = parsed.host.lowercase()
                return host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
            }
            return false
        }

        internal fun mapHttpErrorMessage(
            providerName: String,
            httpCode: Int,
            bodyString: String
        ): String = when (httpCode) {
            401, 403 -> "Invalid or expired API key (HTTP $httpCode). Verify your key in Settings → API Settings."
            404 -> "$providerName endpoint not found (HTTP 404). Check endpoint URL and model ID."
            429 -> "Rate limit reached (HTTP 429). Wait a moment and tap Retry."
            in 500..504 -> "$providerName server error (HTTP $httpCode). Please try again shortly."
            else -> {
                val serverDetail = runCatching {
                    val obj = JSONObject(bodyString)
                    obj.optString("error").ifBlank { obj.optString("detail") }
                }.getOrDefault("")
                if (serverDetail.isNotBlank()) {
                    "Request failed (HTTP $httpCode): $serverDetail"
                } else {
                    "Request failed with HTTP $httpCode. Check endpoint URL and payload format."
                }
            }
        }
    }
}
