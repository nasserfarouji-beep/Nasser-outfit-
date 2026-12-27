package com.example.data.network

import com.example.data.model.GarmentLibrary
import com.example.data.model.GarmentZone
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class WeatherSnapshot(
    val city: String,
    val tempC: Double,
    val weatherCode: Int,
    val windKmh: Double,
    val isDay: Boolean,
    val fetchedAtMillis: Long = System.currentTimeMillis()
) {
    fun formatTemp(useMetric: Boolean): String = if (useMetric) {
        "${tempC.toInt()}°C"
    } else {
        "${((tempC * 9 / 5) + 32).toInt()}°F"
    }

    fun conditionLabel(lang: AppLanguage): String = when (weatherCode) {
        0 -> when (lang) { AppLanguage.FR -> "Ciel dégagé"; AppLanguage.AR -> "صافٍ"; AppLanguage.EN -> "Clear sky" }
        1, 2 -> when (lang) { AppLanguage.FR -> "Peu nuageux"; AppLanguage.AR -> "غائم جزئياً"; AppLanguage.EN -> "Partly cloudy" }
        3 -> when (lang) { AppLanguage.FR -> "Couvert"; AppLanguage.AR -> "غائم"; AppLanguage.EN -> "Overcast" }
        45, 48 -> when (lang) { AppLanguage.FR -> "Brouillard"; AppLanguage.AR -> "ضباب"; AppLanguage.EN -> "Foggy" }
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> when (lang) { AppLanguage.FR -> "Pluie"; AppLanguage.AR -> "ممطر"; AppLanguage.EN -> "Rainy" }
        71, 73, 75, 77 -> when (lang) { AppLanguage.FR -> "Neige"; AppLanguage.AR -> "ثلج"; AppLanguage.EN -> "Snowy" }
        95, 96, 99 -> when (lang) { AppLanguage.FR -> "Orage"; AppLanguage.AR -> "عاصف"; AppLanguage.EN -> "Thunderstorm" }
        else -> when (lang) { AppLanguage.FR -> "Variable"; AppLanguage.AR -> "متقلب"; AppLanguage.EN -> "Variable" }
    }

    val isRainy: Boolean get() = weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99)
    val isCold: Boolean get() = tempC < 14.0
    val isMild: Boolean get() = tempC in 14.0..23.0
    val isHot: Boolean get() = tempC > 23.0

    fun recommendationText(lang: AppLanguage): String = when {
        isRainy -> when (lang) {
            AppLanguage.FR -> "Pluie prévue : privilégiez trench ou coupe-vent, bottines et parapluie."
            AppLanguage.AR -> "مطر متوقع: اختر معطف مطر وحذاء عالٍ ومظلة."
            AppLanguage.EN -> "Rain ahead: reach for a trench or windbreaker, boots, and an umbrella."
        }
        isCold -> when (lang) {
            AppLanguage.FR -> "Frais : superposez col roulé ou hoodie, manteau en laine, écharpe et bottines."
            AppLanguage.AR -> "جو بارد: ارتدِ كنزة دافئة ومعطف صوف ووشاح."
            AppLanguage.EN -> "Chilly: layer a turtleneck or hoodie under a wool coat with a scarf."
        }
        isHot -> when (lang) {
            AppLanguage.FR -> "Chaud : chemise en lin ou t-shirt respirant, chino/short, lunettes et espadrilles."
            AppLanguage.AR -> "جو حار: قميص كتان أو تيشيرت خفيف مع نظارات شمسية وصندل."
            AppLanguage.EN -> "Warm: breathable linen shirt or tee, light bottoms, sunglasses, and low shoes."
        }
        else -> when (lang) {
            AppLanguage.FR -> "Température idéale : blazer léger ou veste en jean sur t-shirt avec baskets."
            AppLanguage.AR -> "جو معتدل: بليزر خفيف أو سترة جينز مع حذاء رياضي."
            AppLanguage.EN -> "Mild weather: light blazer or denim jacket over a crisp tee with sneakers."
        }
    }

    fun suggestedZoneItems(): List<String> = when {
        isRainy -> listOf("ow_trench", "kn_crew", "bt_tailored", "ft_chelsea", "ms_umbrella")
        isCold -> listOf("kn_turtle", "ow_wool_coat", "nk_scarf", "bt_tailored", "ft_chelsea")
        isHot -> listOf("tp_shirt_linen", "bt_chino", "ft_sneakers_low", "fc_aviator")
        else -> listOf("tp_crew", "ow_blazer", "bt_jean_straight", "ft_sneakers_low", "wh_watch_classic")
    }.filter { GarmentLibrary.findById(it) != null }
}

class OpenMeteoService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()
) {
    /**
     * Fetches current weather for a city using the free, keyless Open-Meteo API
     * (attribution required: Open-Meteo, CC BY 4.0, non-commercial).
     */
    suspend fun fetchWeatherForCity(city: String): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        val trimmed = city.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("City name required"))
        }
        runCatching {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&format=json"
            val geoReq = Request.Builder().url(geoUrl).get().build()
            val geoJson = client.newCall(geoReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Geocoding HTTP ${resp.code}")
                JSONObject(resp.body?.string().orEmpty())
            }
            val results = geoJson.optJSONArray("results")
                ?: error("City not found")
            if (results.length() == 0) error("City not found")
            val first = results.getJSONObject(0)
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")
            val resolvedName = first.optString("name", trimmed)

            val wxUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code,wind_speed_10m,is_day"
            val wxReq = Request.Builder().url(wxUrl).get().build()
            val wxJson = client.newCall(wxReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Weather HTTP ${resp.code}")
                JSONObject(resp.body?.string().orEmpty())
            }
            val current = wxJson.getJSONObject("current")
            WeatherSnapshot(
                city = resolvedName,
                tempC = current.optDouble("temperature_2m", 20.0),
                weatherCode = current.optInt("weather_code", 0),
                windKmh = current.optDouble("wind_speed_10m", 0.0),
                isDay = current.optInt("is_day", 1) == 1
            )
        }
    }
}

object SuitcaseGenerator {
    data class PackingEntry(val title: String, val category: String, val checked: Boolean = false)

    fun generate(
        destination: String,
        days: Int,
        weather: WeatherSnapshot?,
        lang: AppLanguage
    ): List<PackingEntry> {
        val d = days.coerceIn(1, 30)
        val tops = ((d * 0.85).toInt() + 1).coerceAtLeast(2)
        val bottoms = ((d / 2) + 1).coerceIn(2, 6)
        val underwear = d + 1
        val shoes = if (d >= 5) 2 else 1
        val isCold = weather?.isCold == true || destination.lowercase().let { "alps" in it || "montreal" in it || "oslo" in it }
        val isHot = weather?.isHot == true || destination.lowercase().let { "marrakech" in it || "dubai" in it || "agadir" in it || "miami" in it }
        val isRainy = weather?.isRainy == true || destination.lowercase().let { "london" in it || "londres" in it }

        fun t(fr: String, en: String, ar: String) = when (lang) {
            AppLanguage.FR -> fr
            AppLanguage.AR -> ar
            AppLanguage.EN -> en
        }

        val list = mutableListOf(
            PackingEntry("$tops × ${t("Hauts / t-shirts", "Tops / tees", "قمصان / تيشيرت")}", GarmentZone.TOPS.label(lang)),
            PackingEntry("$bottoms × ${t("Pantalons / bas", "Bottoms", "سراويل")}", GarmentZone.BOTTOMS.label(lang)),
            PackingEntry("$underwear × ${t("Chaussettes & sous-vêtements", "Socks & essentials", "جوارب وأساسيات")}", GarmentZone.LEGS.label(lang)),
            PackingEntry("$shoes × ${t("Paires de chaussures", "Pairs of shoes", "أحذية")}", GarmentZone.FEET.label(lang)),
            PackingEntry(t("Pyjama / tenue détente", "Loungewear / sleepwear", "ملابس نوم"), GarmentZone.OUTFITS.label(lang)),
            PackingEntry(t("Trousse de toilette", "Toiletry bag", "حقيبة مستلزمات"), GarmentZone.MISC.label(lang)),
            PackingEntry(t("Chargeur & papiers", "Charger & travel docs", "شاحن ووثائق"), GarmentZone.MISC.label(lang))
        )
        if (isCold) {
            list.add(PackingEntry(t("Manteau chaud & écharpe", "Warm coat & scarf", "معطف دافئ ووشاح"), GarmentZone.OUTERWEAR.label(lang)))
            list.add(PackingEntry(t("Pull en laine", "Wool sweater", "كنزة صوف"), GarmentZone.KNITS.label(lang)))
        }
        if (isRainy) {
            list.add(PackingEntry(t("Trench / coupe-vent", "Trench / rain jacket", "معطف مطر"), GarmentZone.OUTERWEAR.label(lang)))
            list.add(PackingEntry(t("Parapluie compact", "Compact umbrella", "مظلة"), GarmentZone.MISC.label(lang)))
        }
        if (isHot) {
            list.add(PackingEntry(t("Lunettes de soleil", "Sunglasses", "نظارات شمسية"), GarmentZone.FACE.label(lang)))
            list.add(PackingEntry(t("Tenue de bain", "Swimwear", "ملابس سباحة"), GarmentZone.SWIMWEAR.label(lang)))
            list.add(PackingEntry(t("Chapeau / casquette", "Sun hat / cap", "قبعة شمس"), GarmentZone.HEAD.label(lang)))
        }
        if (d >= 4) {
            list.add(PackingEntry(t("1 tenue habillée / soirée", "1 smart / evening outfit", "طقم رسمي / سهرة"), GarmentZone.OUTFITS.label(lang)))
        }
        return list
    }
}
