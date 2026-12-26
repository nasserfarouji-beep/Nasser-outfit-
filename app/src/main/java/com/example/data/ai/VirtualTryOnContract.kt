package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.local.WardrobeItemEntity
import com.example.data.model.FitPreference

data class GarmentBitmapInput(
    val item: WardrobeItemEntity,
    val bitmap: Bitmap
)

sealed interface ConnectionTestResult {
    data class Success(val message: String, val latencyMs: Long) : ConnectionTestResult
    data class InvalidKey(val message: String) : ConnectionTestResult
    data class NetworkError(val message: String) : ConnectionTestResult
    data class DemoActive(val message: String) : ConnectionTestResult
}

class TryOnApiException(
    val httpCode: Int? = null,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

class FirebaseNotConfiguredException(
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

/**
 * Clean plug-and-play contract for all Virtual Try-On providers:
 * - [FirebaseAiTryOnService] (keyless Firebase AI Logic)
 * - [AiTryOnApiService] (FASHN, fal.ai, Replicate, or any custom REST endpoint)
 * - [DemoModeTryOnService] (zero-crash preview simulation fallback when no key is set)
 */
interface VirtualTryOnEngine {
    val providerName: String
    val isDemoMode: Boolean

    suspend fun generateVirtualTryOn(
        basePhotoBitmap: Bitmap,
        garments: List<GarmentBitmapInput>,
        fitPreference: FitPreference
    ): Bitmap

    suspend fun testConnection(): ConnectionTestResult
}
