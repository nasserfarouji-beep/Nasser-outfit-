package com.example.data.model

import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings

enum class MannequinProfile(
    val id: String,
    val baseHeightCm: Int,
    val headRatio: Float,
    val shoulderCm: Int,
    val hipCm: Int,
    val spineBendDeg: Float,
    val waistPinch: Float,
    val isFemale: Boolean,
    val isChild: Boolean,
    val isSenior: Boolean
) {
    MAN(
        id = "man",
        baseHeightCm = 178,
        headRatio = 7.5f,
        shoulderCm = 45,
        hipCm = 34,
        spineBendDeg = 0f,
        waistPinch = 0.88f,
        isFemale = false,
        isChild = false,
        isSenior = false
    ),
    WOMAN(
        id = "woman",
        baseHeightCm = 165,
        headRatio = 7.5f,
        shoulderCm = 38,
        hipCm = 37,
        spineBendDeg = 0f,
        waistPinch = 0.72f,
        isFemale = true,
        isChild = false,
        isSenior = false
    ),
    BOY(
        id = "boy",
        baseHeightCm = 128,
        headRatio = 6.0f,
        shoulderCm = 28,
        hipCm = 23,
        spineBendDeg = 0f,
        waistPinch = 0.94f,
        isFemale = false,
        isChild = true,
        isSenior = false
    ),
    GIRL(
        id = "girl",
        baseHeightCm = 127,
        headRatio = 6.0f,
        shoulderCm = 27,
        hipCm = 23,
        spineBendDeg = 0f,
        waistPinch = 0.91f,
        isFemale = true,
        isChild = true,
        isSenior = false
    ),
    SENIOR_MAN(
        id = "senior_man",
        baseHeightCm = 172,
        headRatio = 7.25f,
        shoulderCm = 43,
        hipCm = 35,
        spineBendDeg = 8.5f,
        waistPinch = 0.95f,
        isFemale = false,
        isChild = false,
        isSenior = true
    ),
    SENIOR_WOMAN(
        id = "senior_woman",
        baseHeightCm = 160,
        headRatio = 7.25f,
        shoulderCm = 37,
        hipCm = 38,
        spineBendDeg = 8.0f,
        waistPinch = 0.86f,
        isFemale = true,
        isChild = false,
        isSenior = true
    );

    fun label(s: AppStrings): String = when (this) {
        MAN -> s.profileMan
        WOMAN -> s.profileWoman
        BOY -> s.profileBoy
        GIRL -> s.profileGirl
        SENIOR_MAN -> s.profileSeniorMan
        SENIOR_WOMAN -> s.profileSeniorWoman
    }

    companion object {
        fun fromId(id: String?): MannequinProfile =
            entries.firstOrNull { it.id == id } ?: MAN
    }
}

enum class SkinTone(val id: String, val hex: String, val labelFr: String, val labelEn: String, val labelAr: String) {
    PORCELAIN("porcelain", "#F7DFCF", "Porcelaine", "Porcelain", "فاتح جداً"),
    IVORY("ivory", "#F0CEB3", "Ivoire", "Ivory", "عاجي"),
    LIGHT_BEIGE("light_beige", "#E4BA97", "Beige clair", "Light Beige", "بيج فاتح"),
    WARM_SAND("warm_sand", "#D4A076", "Sable doré", "Warm Sand", "رملي دافئ"),
    OLIVE("olive", "#BE865A", "Mat / Olive", "Olive", "قمحي"),
    CARAMEL("caramel", "#9E6841", "Caramel", "Caramel", "كراميل"),
    CHESTNUT("chestnut", "#74482B", "Châtain profond", "Chestnut", "بني داكن"),
    EBONY("ebony", "#492B18", "Ébène", "Ebony", "أسمر عميق");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> labelFr
        AppLanguage.AR -> labelAr
        AppLanguage.EN -> labelEn
    }

    companion object {
        fun fromId(id: String?): SkinTone =
            entries.firstOrNull { it.id == id } ?: WARM_SAND
    }
}

enum class HairStyle(
    val id: String,
    val forFemale: Boolean,
    val labelFr: String,
    val labelEn: String,
    val labelAr: String
) {
    // Masculine (6)
    M_SHORT("m_short", false, "Court classique", "Classic Short", "قصير كلاسيكي"),
    M_FADE("m_fade", false, "Dégradé", "Fade", "تدريج"),
    M_CURLY("m_curly", false, "Bouclé", "Curly", "مجعد"),
    M_LONG("m_long", false, "Mi-long", "Medium Long", "متوسط"),
    M_BUZZ("m_buzz", false, "Rasé", "Buzz Cut", "محلوق"),
    M_AFRO("m_afro", false, "Afro court", "Short Afro", "أفرو قصير"),
    // Feminine (6)
    F_BOB("f_bob", true, "Carré", "Bob", "بوب قصير"),
    F_LONG_STRAIGHT("f_long_straight", true, "Long lisse", "Long Straight", "طويل أملس"),
    F_WAVY("f_wavy", true, "Ondulé", "Wavy", "متموج"),
    F_BUN("f_bun", true, "Chignon", "High Bun", "كعكة"),
    F_PONYTAIL("f_ponytail", true, "Queue de cheval", "Ponytail", "ذيل حصان"),
    F_CURLY_VOL("f_curly_vol", true, "Bouclé volume", "Voluminous Curls", "مجعد كثيف");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> labelFr
        AppLanguage.AR -> labelAr
        AppLanguage.EN -> labelEn
    }

    companion object {
        fun forProfile(profile: MannequinProfile): List<HairStyle> =
            entries.filter { it.forFemale == profile.isFemale }

        fun fromId(id: String?, profile: MannequinProfile): HairStyle =
            entries.firstOrNull { it.id == id } ?: if (profile.isFemale) F_WAVY else M_SHORT
    }
}

enum class HairColor(val id: String, val hex: String, val labelFr: String, val labelEn: String, val labelAr: String) {
    BLACK("black", "#181619", "Noir", "Black", "أسود"),
    DARK_BROWN("dark_brown", "#3B281E", "Brun", "Dark Brown", "بني داكن"),
    CHESTNUT("chestnut", "#6E4326", "Châtain", "Chestnut", "كستنائي"),
    AUBURN("auburn", "#8C3B2B", "Roux", "Auburn", "نحاسي"),
    BLONDE("blonde", "#D4B16A", "Blond", "Blonde", "أشقر"),
    GREY("grey", "#9A9FA6", "Gris", "Grey", "رمادي"),
    SILVER("silver", "#D8DCE3", "Argent / Blanc", "Silver White", "فضي أبيض");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> labelFr
        AppLanguage.AR -> labelAr
        AppLanguage.EN -> labelEn
    }

    companion object {
        fun fromId(id: String?): HairColor =
            entries.firstOrNull { it.id == id } ?: DARK_BROWN
    }
}

enum class BodyBuild(
    val id: String,
    val widthScale: Float,
    val labelFr: String,
    val labelEn: String,
    val labelAr: String
) {
    SLIM("slim", 0.88f, "Mince", "Slim", "نحيف"),
    AVERAGE("average", 1.0f, "Équilibré", "Balanced", "متوازن"),
    ATHLETIC("athletic", 1.08f, "Athlétique", "Athletic", "رياضي"),
    CURVY("curvy", 1.16f, "Rondeurs", "Curvy / Broad", "عريض");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> labelFr
        AppLanguage.AR -> labelAr
        AppLanguage.EN -> labelEn
    }

    companion object {
        fun fromId(id: String?): BodyBuild =
            entries.firstOrNull { it.id == id } ?: AVERAGE
    }
}

enum class MannequinPose(val id: String) {
    STANDING("standing"),
    CONTRAPPOSTO("contrapposto"),
    ARMS_OUT("arms_out"),
    WALKING("walking");

    fun label(s: AppStrings): String = when (this) {
        STANDING -> s.poseStanding
        CONTRAPPOSTO -> s.poseContrapposto
        ARMS_OUT -> s.poseArmsOut
        WALKING -> s.poseWalking
    }

    companion object {
        fun fromId(id: String?): MannequinPose =
            entries.firstOrNull { it.id == id } ?: STANDING
    }
}

enum class StudioBackground(val id: String, val hexPreview: String) {
    STUDIO_DARK("studio_dark", "#14141A"),
    STUDIO_LIGHT("studio_light", "#F0F2F6"),
    THEME_GRADIENT("theme_gradient", "#2A2340"),
    RUNWAY("runway", "#1D1B22"),
    BOUTIQUE("boutique", "#E8DFD3"),
    DRESSING("dressing", "#D5C5B3"),
    RIAD("riad", "#165C4A"),
    CITY_STREET("street", "#394858"),
    GARDEN("garden", "#2E5E3E"),
    BEACH("beach", "#4CA5C9"),
    MOUNTAIN("mountain", "#4A647A"),
    NEON_NIGHT("neon", "#150D30"),
    CUSTOM_COLOR("custom", "#3B4252"),
    PHOTO("photo", "#2C2C34"),
    TRANSPARENT("transparent", "#888888");

    fun label(s: AppStrings): String = when (this) {
        STUDIO_DARK -> s.bgStudioDark
        STUDIO_LIGHT -> s.bgStudioLight
        THEME_GRADIENT -> s.bgGradient
        RUNWAY -> s.bgRunway
        BOUTIQUE -> s.bgBoutique
        DRESSING -> s.bgDressing
        RIAD -> s.bgRiad
        CITY_STREET -> s.bgStreet
        GARDEN -> s.bgGarden
        BEACH -> s.bgBeach
        MOUNTAIN -> s.bgMountain
        NEON_NIGHT -> s.bgNeon
        CUSTOM_COLOR -> s.bgCustom
        PHOTO -> s.bgPhoto
        TRANSPARENT -> s.bgTransparent
    }

    companion object {
        fun fromId(id: String?): StudioBackground =
            entries.firstOrNull { it.id == id } ?: STUDIO_DARK
    }
}

enum class CameraViewPreset(val id: String, val yawDeg: Float, val pitchDeg: Float, val zoom: Float) {
    FRONT("front", 0f, 6f, 1.0f),
    BACK("back", 180f, 6f, 1.0f),
    LEFT("left", -90f, 6f, 1.0f),
    RIGHT("right", 90f, 6f, 1.0f),
    TOP("top", 0f, 72f, 0.92f),
    RESET("reset", 14f, 8f, 1.0f)
}

data class MannequinConfig(
    val profile: MannequinProfile = MannequinProfile.MAN,
    val skinTone: SkinTone = SkinTone.WARM_SAND,
    val hairStyleId: String = HairStyle.M_SHORT.id,
    val hairColor: HairColor = HairColor.DARK_BROWN,
    val bodyBuild: BodyBuild = BodyBuild.AVERAGE,
    val heightScale: Float = 1.0f, // 0.90f .. 1.10f (±10%)
    val pose: MannequinPose = MannequinPose.STANDING,
    val breathingEnabled: Boolean = true,
    val background: StudioBackground = StudioBackground.STUDIO_DARK,
    val customBgHex: String = "#1B2432",
    val photoBgDataUrl: String = "",
    val customGlbLabel: String = ""
) {
    val effectiveHeightCm: Int
        get() = (profile.baseHeightCm * heightScale).toInt()

    val resolvedHairStyle: HairStyle
        get() = HairStyle.fromId(hairStyleId, profile)
}
