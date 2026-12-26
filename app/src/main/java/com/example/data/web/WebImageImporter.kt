package com.example.data.web

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.BuildConfig
import com.example.R
import com.example.data.model.StyleTag
import com.example.data.model.WardrobeCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

enum class WebSearchProvider(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val hint: String
) {
    PEXELS(
        id = "pexels",
        displayName = "Pexels",
        defaultBaseUrl = "https://api.pexels.com/v1/search",
        hint = "Free Pexels API key (Authorization header)"
    ),
    UNSPLASH(
        id = "unsplash",
        displayName = "Unsplash",
        defaultBaseUrl = "https://api.unsplash.com/search/photos",
        hint = "Unsplash Access Key (Client-ID header)"
    ),
    CUSTOM_JSON(
        id = "custom_json",
        displayName = "Custom JSON",
        defaultBaseUrl = "https://your-search-api.example.com/search",
        hint = "Returns { results: [{ title, image_url, source }] }"
    );

    companion object {
        fun fromId(id: String?): WebSearchProvider =
            entries.firstOrNull { it.id == id } ?: PEXELS
    }
}

data class WebSearchConfig(
    val provider: WebSearchProvider = WebSearchProvider.PEXELS,
    val apiKey: String = "",
    val baseUrl: String = WebSearchProvider.PEXELS.defaultBaseUrl
) {
    val hasValidApiKey: Boolean
        get() = apiKey.isNotBlank() && !apiKey.startsWith("MY_")

    fun maskedKey(): String = when {
        apiKey.isBlank() -> "Not set"
        apiKey.length <= 8 -> "••••••••"
        else -> "${apiKey.take(4)}••••${apiKey.takeLast(4)}"
    }

    companion object {
        private fun sanitize(raw: String): String {
            val trimmed = raw.trim().removeSurrounding("\"")
            return if (trimmed.isBlank() || trimmed.startsWith("MY_")) "" else trimmed
        }

        fun resolve(
            savedProvider: WebSearchProvider?,
            savedEncryptedKey: String,
            savedBaseUrl: String
        ): WebSearchConfig {
            val envKey = sanitize(runCatching { BuildConfig.WEB_SEARCH_API_KEY }.getOrDefault(""))
            val envUrl = sanitize(runCatching { BuildConfig.WEB_SEARCH_BASE_URL }.getOrDefault(""))
            val effectiveKey = savedEncryptedKey.ifBlank { envKey }
            val effectiveUrl = savedBaseUrl.ifBlank { envUrl }
            val provider = savedProvider ?: when {
                effectiveUrl.contains("unsplash", ignoreCase = true) -> WebSearchProvider.UNSPLASH
                effectiveUrl.isNotBlank() && !effectiveUrl.contains("pexels", ignoreCase = true) -> WebSearchProvider.CUSTOM_JSON
                else -> WebSearchProvider.PEXELS
            }
            return WebSearchConfig(
                provider = provider,
                apiKey = effectiveKey,
                baseUrl = effectiveUrl.ifBlank { provider.defaultBaseUrl }
            )
        }
    }
}

data class WebCatalogItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String = "",
    val localDrawableRes: Int? = null,
    val sourceLabel: String,
    val suggestedCategory: WardrobeCategory,
    val suggestedSubType: String,
    val suggestedStyleTag: StyleTag,
    val suggestedColor: String = "",
    val suggestedBrand: String = ""
)

data class WebSearchResponse(
    val items: List<WebCatalogItem>,
    val isFallback: Boolean,
    val providerLabel: String,
    val notice: String? = null
)

data class DownloadedWebImage(
    val bitmap: Bitmap,
    val sourceUrl: String,
    val originalBytes: Int,
    val contentType: String
)

sealed interface UrlValidationResult {
    data class Valid(val normalizedUrl: String) : UrlValidationResult
    data class Invalid(val reason: String) : UrlValidationResult
}

class WebImageImportException(
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

/**
 * Handles safe HTTPS image downloading, strict URL validation, image decoding/resizing
 * (max 1024px to prevent OOM), configurable online item search (Pexels / Unsplash / Custom JSON),
 * and an always-available curated sample catalog fallback.
 */
class WebImageImporter(
    private val client: OkHttpClient = defaultClient
) {
    suspend fun downloadImage(
        rawUrl: String,
        maxDimensionPx: Int = MAX_IMPORT_DIMENSION_PX
    ): DownloadedWebImage = withContext(Dispatchers.IO) {
        val validation = validateImageUrl(rawUrl)
        if (validation is UrlValidationResult.Invalid) {
            throw WebImageImportException(validation.reason)
        }
        val safeUrl = (validation as UrlValidationResult.Valid).normalizedUrl

        val request = Request.Builder()
            .url(safeUrl)
            .addHeader("User-Agent", USER_AGENT)
            .addHeader("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.9,*/*;q=0.5")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                // Re-verify final URL after redirects so redirects cannot target private/local hosts.
                val finalUrl = response.request.url.toString()
                val finalValidation = validateImageUrl(finalUrl)
                if (finalValidation is UrlValidationResult.Invalid) {
                    throw WebImageImportException("Blocked redirect to unsafe URL: ${finalValidation.reason}")
                }

                if (!response.isSuccessful) {
                    throw WebImageImportException(mapHttpError(response.code))
                }

                val body = response.body ?: throw WebImageImportException("Server returned an empty image response.")
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.isNotBlank() &&
                    !contentType.startsWith("image/") &&
                    !contentType.contains("octet-stream")
                ) {
                    throw WebImageImportException(
                        "That link does not point to an image (received ${contentType.substringBefore(';')}). Paste a direct .jpg, .png, or .webp URL."
                    )
                }

                val declaredLength = body.contentLength()
                if (declaredLength > MAX_DOWNLOAD_BYTES) {
                    throw WebImageImportException("Image is too large (${declaredLength / (1024 * 1024)} MB). Max allowed size is 15 MB.")
                }

                val bytes = readBytesWithLimit(body.byteStream(), MAX_DOWNLOAD_BYTES)
                if (bytes.isEmpty()) {
                    throw WebImageImportException("Downloaded image file was empty.")
                }

                val bitmap = decodeSafely(bytes, maxDimensionPx.coerceIn(256, MAX_IMPORT_DIMENSION_PX))
                    ?: throw WebImageImportException(
                        "Could not decode image format. Use a valid JPG, PNG, or WebP direct image link."
                    )

                DownloadedWebImage(
                    bitmap = bitmap,
                    sourceUrl = finalUrl,
                    originalBytes = bytes.size,
                    contentType = contentType.substringBefore(';').ifBlank { "image/jpeg" }
                )
            }
        } catch (e: WebImageImportException) {
            throw e
        } catch (e: UnknownHostException) {
            throw WebImageImportException("Could not reach that website. Check the URL and your internet connection.", e)
        } catch (e: SocketTimeoutException) {
            throw WebImageImportException("Image download timed out. Please retry or try a faster image link.", e)
        } catch (e: IOException) {
            throw WebImageImportException(
                "Network error while downloading image: ${e.localizedMessage ?: "connection failed"}.",
                e
            )
        }
    }

    suspend fun searchOnlineItems(
        query: String,
        config: WebSearchConfig,
        isOnline: Boolean
    ): WebSearchResponse = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val fallback = filterCuratedCatalog(cleanQuery)

        if (!config.hasValidApiKey) {
            return@withContext WebSearchResponse(
                items = fallback,
                isFallback = true,
                providerLabel = "Curated Catalog",
                notice = null
            )
        }
        if (!isOnline) {
            return@withContext WebSearchResponse(
                items = fallback,
                isFallback = true,
                providerLabel = "Offline Catalog",
                notice = "Offline — showing curated wardrobe samples."
            )
        }
        val endpointValidation = validateImageUrl(config.baseUrl)
        if (endpointValidation is UrlValidationResult.Invalid) {
            return@withContext WebSearchResponse(
                items = fallback,
                isFallback = true,
                providerLabel = "Curated Catalog",
                notice = "Invalid search API URL — showing curated samples."
            )
        }

        val searchQuery = cleanQuery.ifBlank { "minimalist fashion outfit" }
        val encodedQuery = java.net.URLEncoder.encode(searchQuery, Charsets.UTF_8.name())

        val requestUrl = when (config.provider) {
            WebSearchProvider.PEXELS -> "${config.baseUrl.trimEnd('/')}?query=$encodedQuery&per_page=16"
            WebSearchProvider.UNSPLASH -> "${config.baseUrl.trimEnd('/')}?query=$encodedQuery&per_page=16"
            WebSearchProvider.CUSTOM_JSON -> {
                val sep = if (config.baseUrl.contains("?")) "&" else "?"
                "${config.baseUrl.trim()}${sep}q=$encodedQuery"
            }
        }

        val requestBuilder = Request.Builder()
            .url(requestUrl)
            .addHeader("User-Agent", USER_AGENT)
            .addHeader("Accept", "application/json")
            .get()

        when (config.provider) {
            WebSearchProvider.PEXELS -> requestBuilder.addHeader("Authorization", config.apiKey)
            WebSearchProvider.UNSPLASH -> requestBuilder.addHeader("Authorization", "Client-ID ${config.apiKey}")
            WebSearchProvider.CUSTOM_JSON -> requestBuilder.addHeader("Authorization", "Bearer ${config.apiKey}")
        }

        return@withContext try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@use WebSearchResponse(
                        items = fallback,
                        isFallback = true,
                        providerLabel = config.provider.displayName,
                        notice = "${config.provider.displayName} returned HTTP ${response.code} — showing curated samples."
                    )
                }
                val parsed = parseSearchResults(config.provider, body, searchQuery)
                if (parsed.isEmpty()) {
                    WebSearchResponse(
                        items = fallback,
                        isFallback = true,
                        providerLabel = config.provider.displayName,
                        notice = "No live matches for \"$searchQuery\" — showing curated samples."
                    )
                } else {
                    WebSearchResponse(
                        items = parsed,
                        isFallback = false,
                        providerLabel = config.provider.displayName,
                        notice = null
                    )
                }
            }
        } catch (e: SocketTimeoutException) {
            WebSearchResponse(
                items = fallback,
                isFallback = true,
                providerLabel = config.provider.displayName,
                notice = "Search timed out — showing curated samples."
            )
        } catch (e: Exception) {
            WebSearchResponse(
                items = fallback,
                isFallback = true,
                providerLabel = config.provider.displayName,
                notice = "Could not reach ${config.provider.displayName} — showing curated samples."
            )
        }
    }

    internal fun parseSearchResults(
        provider: WebSearchProvider,
        body: String,
        query: String
    ): List<WebCatalogItem> {
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val inferredCategory = inferCategory(query)
        val inferredStyle = inferStyle(query)

        return when (provider) {
            WebSearchProvider.PEXELS -> {
                val photos = json.optJSONArray("photos") ?: return emptyList()
                buildList {
                    for (i in 0 until photos.length()) {
                        val obj = photos.optJSONObject(i) ?: continue
                        val src = obj.optJSONObject("src") ?: continue
                        val imgUrl = src.optString("large").ifBlank { src.optString("medium") }
                        if (validateImageUrl(imgUrl) !is UrlValidationResult.Valid) continue
                        val title = obj.optString("alt").ifBlank { query.replaceFirstChar { it.uppercase() } }
                        add(
                            WebCatalogItem(
                                id = "pexels_${obj.optLong("id", i.toLong())}",
                                title = title.take(48),
                                subtitle = obj.optString("photographer").ifBlank { "Pexels Photo" },
                                imageUrl = imgUrl,
                                sourceLabel = "Pexels",
                                suggestedCategory = inferCategory("$title $query").takeUnless { it == WardrobeCategory.ALL }
                                    ?: inferredCategory,
                                suggestedSubType = "",
                                suggestedStyleTag = inferStyle("$title $query")
                            )
                        )
                    }
                }
            }

            WebSearchProvider.UNSPLASH -> {
                val results = json.optJSONArray("results") ?: return emptyList()
                buildList {
                    for (i in 0 until results.length()) {
                        val obj = results.optJSONObject(i) ?: continue
                        val urls = obj.optJSONObject("urls") ?: continue
                        val imgUrl = urls.optString("regular").ifBlank { urls.optString("small") }
                        if (validateImageUrl(imgUrl) !is UrlValidationResult.Valid) continue
                        val title = obj.optString("alt_description")
                            .ifBlank { obj.optString("description") }
                            .ifBlank { query }
                            .replaceFirstChar { it.uppercase() }
                        val author = obj.optJSONObject("user")?.optString("name").orEmpty()
                        add(
                            WebCatalogItem(
                                id = "unsplash_${obj.optString("id", i.toString())}",
                                title = title.take(48),
                                subtitle = author.ifBlank { "Unsplash Photo" },
                                imageUrl = imgUrl,
                                sourceLabel = "Unsplash",
                                suggestedCategory = inferCategory("$title $query").takeUnless { it == WardrobeCategory.ALL }
                                    ?: inferredCategory,
                                suggestedSubType = "",
                                suggestedStyleTag = inferStyle("$title $query")
                            )
                        )
                    }
                }
            }

            WebSearchProvider.CUSTOM_JSON -> {
                val array: JSONArray = json.optJSONArray("results")
                    ?: json.optJSONArray("items")
                    ?: json.optJSONArray("photos")
                    ?: return emptyList()
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val imgUrl = obj.optString("image_url").ifBlank {
                            obj.optString("imageUrl").ifBlank { obj.optString("url") }
                        }
                        if (validateImageUrl(imgUrl) !is UrlValidationResult.Valid) continue
                        val title = obj.optString("title").ifBlank {
                            obj.optString("name").ifBlank { "Web Item ${i + 1}" }
                        }
                        val catId = obj.optString("category")
                        val category = if (catId.isNotBlank()) {
                            WardrobeCategory.fromId(catId).takeUnless { it == WardrobeCategory.ALL }
                                ?: inferCategory("$title $query")
                        } else {
                            inferCategory("$title $query")
                        }
                        val styleId = obj.optString("style").ifBlank { obj.optString("style_tag") }
                        val styleTag = if (styleId.isNotBlank()) {
                            StyleTag.fromId(styleId)
                        } else {
                            inferredStyle
                        }
                        add(
                            WebCatalogItem(
                                id = "custom_${obj.optString("id", i.toString())}",
                                title = title.take(48),
                                subtitle = obj.optString("subtitle").ifBlank { obj.optString("source").ifBlank { "Web Catalog" } },
                                imageUrl = imgUrl,
                                sourceLabel = obj.optString("source").ifBlank { "Web" },
                                suggestedCategory = category,
                                suggestedSubType = obj.optString("sub_type"),
                                suggestedStyleTag = if (styleTag == StyleTag.ALL) StyleTag.CASUAL else styleTag,
                                suggestedColor = obj.optString("color"),
                                suggestedBrand = obj.optString("brand")
                            )
                        )
                    }
                }
            }
        }
    }

    internal fun filterCuratedCatalog(query: String): List<WebCatalogItem> {
        val clean = query.trim()
        if (clean.isBlank() || clean.equals("all", ignoreCase = true)) {
            return CURATED_FALLBACK_ITEMS
        }
        val tokens = clean.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        val matches = CURATED_FALLBACK_ITEMS.filter { item ->
            val haystack = listOf(
                item.title,
                item.subtitle,
                item.suggestedCategory.label,
                item.suggestedSubType,
                item.suggestedStyleTag.label,
                item.suggestedColor,
                item.suggestedBrand
            ).joinToString(" ").lowercase()
            tokens.all { token -> haystack.contains(token) }
        }
        if (matches.isNotEmpty()) return matches
        // Partial OR match before returning full catalog so search always feels responsive.
        val partial = CURATED_FALLBACK_ITEMS.filter { item ->
            val haystack = "${item.title} ${item.suggestedSubType} ${item.suggestedCategory.label} ${item.suggestedStyleTag.label} ${item.suggestedColor}".lowercase()
            tokens.any { token -> haystack.contains(token) }
        }
        return partial.ifEmpty { CURATED_FALLBACK_ITEMS }
    }

    private fun readBytesWithLimit(stream: java.io.InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw WebImageImportException("Image exceeded the 15 MB download safety limit.")
            }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    internal fun decodeSafely(bytes: ByteArray, maxDimensionPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while ((bounds.outWidth / sampleSize) > maxDimensionPx * 2 ||
            (bounds.outHeight / sampleSize) > maxDimensionPx * 2
        ) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val largest = max(decoded.width, decoded.height)
        if (largest <= maxDimensionPx) return decoded
        val scale = maxDimensionPx.toFloat() / largest.toFloat()
        val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun mapHttpError(code: Int): String = when (code) {
        401, 403 -> "Access denied (HTTP $code). This site may block direct hotlinking or require login."
        404 -> "Image not found (HTTP 404). Check the URL and try another link."
        429 -> "Too many requests (HTTP 429). Wait a moment and retry."
        in 500..599 -> "Remote server error (HTTP $code). Try again later or use another image."
        else -> "Could not download image (HTTP $code)."
    }

    companion object {
        const val MAX_IMPORT_DIMENSION_PX = 1024
        private const val MAX_DOWNLOAD_BYTES = 15 * 1024 * 1024
        private const val USER_AGENT = "NasserOutfit-Android/1.0"

        val QUICK_SEARCH_CHIPS = listOf(
            "Black Hoodie",
            "White Sneakers",
            "Sunglasses",
            "Jacket",
            "Watch",
            "Streetwear Outfit"
        )

        private val defaultClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(15L, TimeUnit.SECONDS)
                .readTimeout(25L, TimeUnit.SECONDS)
                .writeTimeout(15L, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }

        internal fun validateImageUrl(rawUrl: String): UrlValidationResult {
            val trimmed = rawUrl.trim()
            if (trimmed.isBlank()) {
                return UrlValidationResult.Invalid("Paste a direct https:// image URL (JPG, PNG, or WebP).")
            }
            val parsed = trimmed.toHttpUrlOrNull()
                ?: return UrlValidationResult.Invalid("Invalid URL format. Make sure it starts with https://")
            if (parsed.scheme != "https") {
                return UrlValidationResult.Invalid("Only secure https:// image URLs are allowed.")
            }
            val host = parsed.host.lowercase()
            if (isBlockedHost(host)) {
                return UrlValidationResult.Invalid("Local or private network URLs are not permitted.")
            }
            return UrlValidationResult.Valid(parsed.toString())
        }

        private fun isBlockedHost(host: String): Boolean {
            if (host == "localhost" || host == "127.0.0.1" || host == "0.0.0.0" ||
                host == "::1" || host == "10.0.2.2" || host.endsWith(".local")
            ) {
                return true
            }
            // Block literal private / loopback / link-local IPv4 ranges without performing DNS lookups on main thread
            val ipv4Match = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$").matchEntire(host)
            if (ipv4Match != null) {
                val (a, b, _, _) = ipv4Match.destructured
                val oct1 = a.toIntOrNull() ?: return true
                val oct2 = b.toIntOrNull() ?: return true
                if (oct1 == 10 || oct1 == 127 || oct1 == 0) return true
                if (oct1 == 169 && oct2 == 254) return true
                if (oct1 == 192 && oct2 == 168) return true
                if (oct1 == 172 && oct2 in 16..31) return true
            }
            // Also guard bracketed IPv6 loopback/link-local addresses
            if (host.startsWith("[") && host.endsWith("]")) {
                val raw = host.removeSurrounding("[", "]")
                val addr = runCatching { InetAddress.getByName(raw) }.getOrNull() ?: return true
                if (addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress || addr.isAnyLocalAddress) {
                    return true
                }
            }
            return false
        }

        internal fun inferCategory(text: String): WardrobeCategory {
            val lower = text.lowercase()
            return when {
                listOf("sneaker", "shoe", "boot", "loafer", "heel", "sandal", "trainer").any { it in lower } ->
                    WardrobeCategory.SHOES
                listOf("sunglass", "glass", "watch", "bag", "belt", "hat", "cap", "jewelry", "scarf", "necklace", "ring").any { it in lower } ->
                    WardrobeCategory.ACCESSORIES
                listOf("outfit", "suit", "dress", "jumpsuit", "set", "tracksuit", "co-ord", "ensemble").any { it in lower } ->
                    WardrobeCategory.OUTFITS
                listOf("pant", "trouser", "jean", "short", "skirt", "cargo", "jogger", "chino").any { it in lower } ->
                    WardrobeCategory.BOTTOMS
                else -> WardrobeCategory.TOPS
            }
        }

        internal fun inferStyle(text: String): StyleTag {
            val lower = text.lowercase()
            return when {
                listOf("street", "hoodie", "cargo", "oversized", "skate").any { it in lower } -> StyleTag.STREETWEAR
                listOf("suit", "blazer", "formal", "loafer", "dress shirt", "trouser", "watch").any { it in lower } -> StyleTag.SMART_FORMAL
                listOf("sport", "runner", "athletic", "gym", "track", "jogger").any { it in lower } -> StyleTag.SPORTY
                listOf("vintage", "retro", "aviator", "leather jacket", "denim", "moto").any { it in lower } -> StyleTag.VINTAGE
                listOf("night", "club", "urban", "noir", "evening").any { it in lower } -> StyleTag.URBAN_NIGHT
                listOf("traditional", "heritage", "kaftan", "djellaba", "abaya", "thobe").any { it in lower } -> StyleTag.TRADITIONAL
                listOf("minimal", "ivory", "monochrome", "clean", "capsule").any { it in lower } -> StyleTag.MINIMALIST
                else -> StyleTag.CASUAL
            }
        }

        val CURATED_FALLBACK_ITEMS: List<WebCatalogItem> = listOf(
            WebCatalogItem(
                id = "curated_hoodie",
                title = "Black Heavyweight Hoodie",
                subtitle = "Boxy fleece · Drop shoulder",
                localDrawableRes = R.drawable.ic_catalog_hoodie,
                sourceLabel = "Curated",
                suggestedCategory = WardrobeCategory.TOPS,
                suggestedSubType = "Hoodie",
                suggestedStyleTag = StyleTag.STREETWEAR,
                suggestedColor = "Obsidian Black",
                suggestedBrand = "Nasser Edit"
            ),
            WebCatalogItem(
                id = "curated_sneakers",
                title = "White Leather Sneakers",
                subtitle = "Low-top minimalist grain",
                localDrawableRes = R.drawable.img_sample_sneakers_1798247080036,
                sourceLabel = "Curated",
                suggestedCategory = WardrobeCategory.SHOES,
                suggestedSubType = "Sneakers",
                suggestedStyleTag = StyleTag.MINIMALIST,
                suggestedColor = "Ivory White",
                suggestedBrand = "Nasser Edit"
            ),
            WebCatalogItem(
                id = "curated_sunglasses",
                title = "Gold Aviator Sunglasses",
                subtitle = "Smoked UV400 lens",
                localDrawableRes = R.drawable.ic_catalog_sunglasses,
                sourceLabel = "Curated",
                suggestedCategory = WardrobeCategory.ACCESSORIES,
                suggestedSubType = "Sunglasses",
                suggestedStyleTag = StyleTag.VINTAGE,
                suggestedColor = "Champagne Gold",
                suggestedBrand = "Nasser Edit"
            ),
            WebCatalogItem(
                id = "curated_jacket",
                title = "Black Leather Moto Jacket",
                subtitle = "Asymmetric gold zip · Belted",
                localDrawableRes = R.drawable.ic_catalog_jacket,
                sourceLabel = "Curated",
                suggestedCategory = WardrobeCategory.TOPS,
                suggestedSubType = "Jacket",
                suggestedStyleTag = StyleTag.URBAN_NIGHT,
                suggestedColor = "Noir Black",
                suggestedBrand = "Nasser Edit"
            ),
            WebCatalogItem(
                id = "curated_watch",
                title = "Chronograph Gold Watch",
                subtitle = "Obsidian dial · Leather strap",
                localDrawableRes = R.drawable.ic_catalog_watch,
                sourceLabel = "Curated",
                suggestedCategory = WardrobeCategory.ACCESSORIES,
                suggestedSubType = "Watch",
                suggestedStyleTag = StyleTag.SMART_FORMAL,
                suggestedColor = "Gold / Black",
                suggestedBrand = "Nasser Edit"
            ),
            WebCatalogItem(
                id = "curated_streetwear_outfit",
                title = "Urban Streetwear Outfit",
                subtitle = "Relaxed tee & cargo set",
                localDrawableRes = R.drawable.ic_catalog_streetwear,
                sourceLabel = "Curated",
                suggestedCategory = WardrobeCategory.OUTFITS,
                suggestedSubType = "Streetwear Set",
                suggestedStyleTag = StyleTag.STREETWEAR,
                suggestedColor = "Charcoal / Gold",
                suggestedBrand = "Nasser Edit"
            ),
            WebCatalogItem(
                id = "curated_blazer",
                title = "Camel Cashmere Blazer",
                subtitle = "Double-breasted wool blend",
                localDrawableRes = R.drawable.img_sample_blazer_1798247079373,
                sourceLabel = "Curated",
                suggestedCategory = WardrobeCategory.TOPS,
                suggestedSubType = "Blazer",
                suggestedStyleTag = StyleTag.SMART_FORMAL,
                suggestedColor = "Camel",
                suggestedBrand = "Nasser Edit"
            ),
            WebCatalogItem(
                id = "curated_trousers",
                title = "Pleated Wide Trousers",
                subtitle = "High-waisted tailored drape",
                localDrawableRes = R.drawable.img_sample_trousers_1798247079226,
                sourceLabel = "Curated",
                suggestedCategory = WardrobeCategory.BOTTOMS,
                suggestedSubType = "Trousers",
                suggestedStyleTag = StyleTag.MINIMALIST,
                suggestedColor = "Obsidian",
                suggestedBrand = "Nasser Edit"
            ),
            WebCatalogItem(
                id = "curated_cargo",
                title = "Olive Cargo Pants",
                subtitle = "Relaxed utility flap pockets",
                localDrawableRes = R.drawable.ic_catalog_cargo,
                sourceLabel = "Curated",
                suggestedCategory = WardrobeCategory.BOTTOMS,
                suggestedSubType = "Cargo Pants",
                suggestedStyleTag = StyleTag.STREETWEAR,
                suggestedColor = "Olive",
                suggestedBrand = "Nasser Edit"
            ),
            WebCatalogItem(
                id = "curated_bag",
                title = "Leather Crossbody Bag",
                subtitle = "Structured flap · Gold clasp",
                localDrawableRes = R.drawable.ic_catalog_bag,
                sourceLabel = "Curated",
                suggestedCategory = WardrobeCategory.ACCESSORIES,
                suggestedSubType = "Crossbody / Shoulder Bag",
                suggestedStyleTag = StyleTag.CASUAL,
                suggestedColor = "Obsidian",
                suggestedBrand = "Nasser Edit"
            )
        )
    }
}
