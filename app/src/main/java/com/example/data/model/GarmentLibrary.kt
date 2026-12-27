package com.example.data.model

import com.example.data.local.WardrobeItemEntity
import com.example.ui.i18n.AppLanguage

enum class GarmentZone(
    val id: String,
    val layerOrder: Int,
    val allowsMultiple: Boolean,
    val labelFr: String,
    val labelEn: String,
    val labelAr: String
) {
    HEAD("head", 110, false, "Tête", "Head", "الرأس"),
    FACE("face", 112, true, "Visage", "Face", "الوجه"),
    EARS("ears", 111, false, "Oreilles", "Ears", "الأذنان"),
    NECK("neck", 95, true, "Cou", "Neck", "العنق"),
    SHOULDERS_BACK("shoulders_back", 92, true, "Épaules & dos", "Shoulders & Back", "الأكتاف والظهر"),
    TOPS("tops", 40, false, "Hauts", "Tops", "العلوي"),
    KNITS("knits", 50, false, "Pulls", "Sweaters", "الكنزات"),
    OUTERWEAR("outerwear", 70, false, "Vestes & manteaux", "Jackets & Coats", "السترات والمعاطف"),
    OUTFITS("outfits", 60, false, "Tenues", "Full Outfits", "الأطقم"),
    MOROCCAN("moroccan", 62, false, "Collection marocaine", "Moroccan Collection", "المجموعة المغربية"),
    WRISTS_HANDS("wrists_hands", 100, true, "Mains & poignets", "Hands & Wrists", "المعصمان واليدان"),
    WAIST("waist", 85, true, "Taille", "Waist", "الخصر"),
    BOTTOMS("bottoms", 30, false, "Bas", "Bottoms", "السفلي"),
    LEGS("legs", 15, false, "Jambes", "Legs", "الساقان"),
    FEET("feet", 20, false, "Pieds", "Shoes", "القدمان"),
    BAGS("bags", 105, false, "Sacs", "Bags", "الحقائب"),
    MISC("misc", 115, true, "Divers", "Misc", "متنوع"),
    SWIMWEAR("swimwear", 28, false, "Bain (adultes)", "Swimwear (adults)", "ملابس السباحة");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> labelFr
        AppLanguage.AR -> labelAr
        AppLanguage.EN -> labelEn
    }
}

enum class GarmentPattern(
    val id: String,
    val labelFr: String,
    val labelEn: String,
    val labelAr: String
) {
    SOLID("solid", "Uni", "Solid", "سادة"),
    STRIPES("stripes", "Rayures", "Stripes", "مخطط"),
    PLAID("plaid", "Carreaux", "Plaid", "مربعات"),
    POLKA("polka", "Pois", "Polka Dots", "منقط"),
    FLORAL("floral", "Fleuri", "Floral", "زهور"),
    CAMO("camo", "Camouflage", "Camo", "تمويه"),
    ZELLIGE("zellige", "Zellige", "Zellige", "زليج"),
    SFIFA("sfifa", "Broderie sfifa", "Sfifa Embroidery", "تطريز سفيفة");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> labelFr
        AppLanguage.AR -> labelAr
        AppLanguage.EN -> labelEn
    }

    companion object {
        fun fromId(id: String?): GarmentPattern =
            entries.firstOrNull { it.id == id } ?: SOLID
    }
}

enum class GarmentMaterial(
    val id: String,
    val roughness: Float,
    val sheen: Float,
    val labelFr: String,
    val labelEn: String,
    val labelAr: String
) {
    COTTON("cotton", 0.85f, 0.08f, "Coton", "Cotton", "قطن"),
    DENIM("denim", 0.90f, 0.05f, "Denim", "Denim", "دينم"),
    LINEN("linen", 0.88f, 0.10f, "Lin", "Linen", "كتان"),
    WOOL("wool", 0.94f, 0.06f, "Laine", "Wool", "صوف"),
    LEATHER("leather", 0.38f, 0.55f, "Cuir", "Leather", "جلد"),
    SATIN("satin", 0.25f, 0.80f, "Satin", "Satin", "ساتان"),
    VELVET("velvet", 0.78f, 0.35f, "Velours", "Velvet", "مخمل"),
    NYLON("nylon", 0.42f, 0.45f, "Nylon", "Nylon", "نايلون");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> labelFr
        AppLanguage.AR -> labelAr
        AppLanguage.EN -> labelEn
    }

    companion object {
        fun fromId(id: String?): GarmentMaterial =
            entries.firstOrNull { it.id == id } ?: COTTON
    }
}

data class SwatchColor(val hex: String, val nameFr: String, val nameEn: String, val nameAr: String)

data class GarmentCatalogItem(
    val id: String,
    val zone: GarmentZone,
    val meshType: String,
    val labelFr: String,
    val labelEn: String,
    val labelAr: String,
    val defaultColorHex: String,
    val defaultPattern: GarmentPattern = GarmentPattern.SOLID,
    val defaultMaterial: GarmentMaterial = GarmentMaterial.COTTON,
    val adultsOnly: Boolean = false
) {
    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> labelFr
        AppLanguage.AR -> labelAr
        AppLanguage.EN -> labelEn
    }
}

data class EquippedGarment(
    val catalogId: String,
    val zone: GarmentZone,
    val meshType: String,
    val label: String,
    val colorHex: String,
    val pattern: GarmentPattern = GarmentPattern.SOLID,
    val material: GarmentMaterial = GarmentMaterial.COTTON,
    val wardrobeItemId: Long? = null,
    val textureDataUrl: String = ""
)

object GarmentLibrary {
    val COLORS_24: List<SwatchColor> = listOf(
        SwatchColor("#141418", "Noir", "Black", "أسود"),
        SwatchColor("#2E3138", "Anthracite", "Charcoal", "فحمي"),
        SwatchColor("#7F858F", "Gris", "Grey", "رمادي"),
        SwatchColor("#F4F3EF", "Blanc", "White", "أبيض"),
        SwatchColor("#EFE6D2", "Ivoire", "Ivory", "عاجي"),
        SwatchColor("#D6C2A3", "Beige", "Beige", "بيج"),
        SwatchColor("#C19A6B", "Camel", "Camel", "جملي"),
        SwatchColor("#6E472B", "Marron", "Brown", "بني"),
        SwatchColor("#16233E", "Marine", "Navy", "كحلي"),
        SwatchColor("#1E4C8F", "Bleu roi", "Royal Blue", "أزرق ملكي"),
        SwatchColor("#4B6BA4", "Majorelle", "Majorelle", "ماجوريل"),
        SwatchColor("#7FAAD6", "Bleu ciel", "Sky Blue", "سماوي"),
        SwatchColor("#0C6B52", "Émeraude", "Emerald", "زمردي"),
        SwatchColor("#2E5339", "Forêt", "Forest", "أخضر غامق"),
        SwatchColor("#6B7048", "Kaki", "Olive", "زيتي"),
        SwatchColor("#A8C3B4", "Sauge", "Sage", "مريمي"),
        SwatchColor("#6E1D2A", "Bordeaux", "Burgundy", "عنابي"),
        SwatchColor("#B82630", "Rouge", "Red", "أحمر"),
        SwatchColor("#C86446", "Terracotta", "Terracotta", "تيراكوتا"),
        SwatchColor("#D48A9E", "Rose poudré", "Dusty Rose", "وردي"),
        SwatchColor("#D4AF37", "Or", "Gold", "ذهبي"),
        SwatchColor("#D8A628", "Moutarde", "Mustard", "خردلي"),
        SwatchColor("#5B3F6E", "Prune", "Plum", "أرجواني"),
        SwatchColor("#35B8A6", "Turquoise", "Turquoise", "فيروزي")
    )

    private fun g(
        id: String,
        zone: GarmentZone,
        mesh: String,
        fr: String,
        en: String,
        ar: String,
        hex: String,
        pattern: GarmentPattern = GarmentPattern.SOLID,
        material: GarmentMaterial = GarmentMaterial.COTTON,
        adultsOnly: Boolean = false
    ) = GarmentCatalogItem(id, zone, mesh, fr, en, ar, hex, pattern, material, adultsOnly)

    val ALL_ITEMS: List<GarmentCatalogItem> = listOf(
        // Tête (19)
        g("hd_baseball", GarmentZone.HEAD, "cap", "Casquette baseball", "Baseball Cap", "قبعة بيسبول", "#141418"),
        g("hd_trucker", GarmentZone.HEAD, "cap", "Casquette trucker", "Trucker Cap", "قبعة تراكر", "#16233E"),
        g("hd_snapback", GarmentZone.HEAD, "cap_flat", "Snapback", "Snapback", "سناب باك", "#2E3138"),
        g("hd_visor", GarmentZone.HEAD, "visor", "Visière", "Visor", "واقي شمس", "#F4F3EF"),
        g("hd_beanie", GarmentZone.HEAD, "beanie", "Bonnet", "Beanie", "قبعة صوفية", "#6E1D2A", material = GarmentMaterial.WOOL),
        g("hd_bucket", GarmentZone.HEAD, "bucket_hat", "Bob", "Bucket Hat", "قبعة دلو", "#D6C2A3"),
        g("hd_beret", GarmentZone.HEAD, "beret", "Béret", "Beret", "بيريه", "#6E1D2A", material = GarmentMaterial.WOOL),
        g("hd_fedora", GarmentZone.HEAD, "fedora", "Fedora", "Fedora", "فيدورا", "#6E472B", material = GarmentMaterial.WOOL),
        g("hd_panama", GarmentZone.HEAD, "fedora", "Panama", "Panama Hat", "بنما", "#EFE6D2", material = GarmentMaterial.LINEN),
        g("hd_straw", GarmentZone.HEAD, "sunhat", "Chapeau de paille", "Straw Hat", "قبعة قش", "#D6C2A3"),
        g("hd_bandana", GarmentZone.HEAD, "headband", "Bandana", "Bandana", "باندانا", "#B82630", pattern = GarmentPattern.POLKA),
        g("hd_hood", GarmentZone.HEAD, "hood", "Capuche", "Hood", "غطاء رأس", "#2E3138"),
        g("hd_turban", GarmentZone.HEAD, "turban", "Turban", "Turban", "عمامة", "#EFE6D2", material = GarmentMaterial.LINEN),
        g("hd_hijab", GarmentZone.HEAD, "hijab", "Foulard / Hijab", "Scarf / Hijab", "حجاب", "#D4A5A5", material = GarmentMaterial.SATIN),
        g("hd_tarbouche", GarmentZone.HEAD, "fez", "Tarbouche", "Tarbouche / Fez", "طربوش", "#B82630", material = GarmentMaterial.WOOL),
        g("hd_chachia", GarmentZone.HEAD, "chachia", "Chachia", "Chachia", "شاشية", "#6E1D2A", material = GarmentMaterial.WOOL),
        g("hd_headphones", GarmentZone.HEAD, "headphones", "Casque audio", "Headphones", "سماعات رأس", "#141418", material = GarmentMaterial.LEATHER),
        g("hd_headband", GarmentZone.HEAD, "headband", "Serre-tête", "Headband", "طوق شعر", "#D4AF37", material = GarmentMaterial.VELVET),
        g("hd_tiara", GarmentZone.HEAD, "tiara", "Diadème", "Tiara", "تاج صغير", "#D4AF37", material = GarmentMaterial.SATIN),

        // Visage (7)
        g("fc_aviator", GarmentZone.FACE, "sunglasses", "Lunettes aviateur", "Aviator Sunglasses", "نظارات أفياتور", "#D4AF37", material = GarmentMaterial.LEATHER),
        g("fc_wayfarer", GarmentZone.FACE, "sunglasses", "Lunettes wayfarer", "Wayfarer Sunglasses", "نظارات وايفارير", "#141418", material = GarmentMaterial.NYLON),
        g("fc_round", GarmentZone.FACE, "round_glasses", "Lunettes rondes", "Round Sunglasses", "نظارات دائرية", "#6E472B", material = GarmentMaterial.LEATHER),
        g("fc_sport", GarmentZone.FACE, "visor_glasses", "Lunettes sport", "Sport Sunglasses", "نظارات رياضية", "#141418", material = GarmentMaterial.NYLON),
        g("fc_cateye", GarmentZone.FACE, "sunglasses", "Lunettes œil-de-chat", "Cat-Eye Sunglasses", "نظارات عين القطة", "#6E1D2A", material = GarmentMaterial.SATIN),
        g("fc_optical", GarmentZone.FACE, "round_glasses", "Lunettes de vue", "Eyeglasses", "نظارات طبية", "#2E3138", material = GarmentMaterial.NYLON),
        g("fc_mask", GarmentZone.FACE, "face_mask", "Masque en tissu", "Fabric Mask", "كمامة قماش", "#141418"),

        // Oreilles (3)
        g("er_studs", GarmentZone.EARS, "ear_studs", "Puces d'oreilles", "Stud Earrings", "أقراط صغيرة", "#D4AF37", material = GarmentMaterial.SATIN),
        g("er_hoops", GarmentZone.EARS, "ear_hoops", "Créoles", "Hoop Earrings", "أقراط حلقية", "#D4AF37", material = GarmentMaterial.SATIN),
        g("er_drops", GarmentZone.EARS, "ear_drops", "Pendants", "Drop Earrings", "أقراط متدلية", "#D4AF37", material = GarmentMaterial.SATIN),

        // Cou (10)
        g("nk_thin", GarmentZone.NECK, "necklace", "Collier fin", "Fine Necklace", "عقد رفيع", "#D4AF37", material = GarmentMaterial.SATIN),
        g("nk_chain", GarmentZone.NECK, "chain", "Chaîne", "Chain Necklace", "سلسلة", "#D4AF37", material = GarmentMaterial.SATIN),
        g("nk_pendant", GarmentZone.NECK, "pendant", "Pendentif", "Pendant", "قلادة", "#D4AF37", material = GarmentMaterial.SATIN),
        g("nk_choker", GarmentZone.NECK, "choker", "Ras-de-cou", "Choker", "عقد ضيق", "#141418", material = GarmentMaterial.VELVET),
        g("nk_tie", GarmentZone.NECK, "tie", "Cravate", "Necktie", "ربطة عنق", "#16233E", material = GarmentMaterial.SATIN),
        g("nk_bowtie", GarmentZone.NECK, "bowtie", "Nœud papillon", "Bow Tie", "ربطة فراشة", "#6E1D2A", material = GarmentMaterial.SATIN),
        g("nk_scarf", GarmentZone.NECK, "scarf", "Écharpe", "Scarf", "وشاح", "#C19A6B", material = GarmentMaterial.WOOL),
        g("nk_silk_scarf", GarmentZone.NECK, "scarf", "Foulard en soie", "Silk Scarf", "وشاح حرير", "#1E4C8F", pattern = GarmentPattern.FLORAL, material = GarmentMaterial.SATIN),
        g("nk_cheche", GarmentZone.NECK, "cheche", "Chèche", "Cheche Wrap", "شال صحراوي", "#4B6BA4", material = GarmentMaterial.LINEN),
        g("nk_snood", GarmentZone.NECK, "snood", "Tour de cou", "Neck Warmer", "غطاء عنق", "#2E3138", material = GarmentMaterial.WOOL),

        // Épaules & dos (6)
        g("sb_cape", GarmentZone.SHOULDERS_BACK, "cape", "Cape", "Cape", "رداء", "#2E3138", material = GarmentMaterial.WOOL),
        g("sb_poncho", GarmentZone.SHOULDERS_BACK, "poncho", "Poncho", "Poncho", "بونشو", "#C86446", pattern = GarmentPattern.STRIPES, material = GarmentMaterial.WOOL),
        g("sb_shawl", GarmentZone.SHOULDERS_BACK, "shawl", "Châle", "Shawl", "شال", "#EFE6D2", material = GarmentMaterial.LINEN),
        g("sb_draped_jacket", GarmentZone.SHOULDERS_BACK, "cape", "Veste sur les épaules", "Draped Jacket", "سترة على الأكتاف", "#141418", material = GarmentMaterial.WOOL),
        g("sb_selham", GarmentZone.SHOULDERS_BACK, "selham", "Selham (burnous)", "Selham (Burnous)", "سلهام", "#EFE6D2", pattern = GarmentPattern.SFIFA, material = GarmentMaterial.WOOL),
        g("sb_backpack", GarmentZone.SHOULDERS_BACK, "backpack", "Sac à dos", "Backpack", "حقيبة ظهر", "#2E3138", material = GarmentMaterial.NYLON),

        // Hauts (10)
        g("tp_crew", GarmentZone.TOPS, "tshirt", "T-shirt col rond", "Crew T-Shirt", "تيشيرت دائري", "#F4F3EF"),
        g("tp_vneck", GarmentZone.TOPS, "tshirt_v", "T-shirt col V", "V-Neck T-Shirt", "تيشيرت V", "#141418"),
        g("tp_tank", GarmentZone.TOPS, "tank", "Débardeur", "Tank Top", "فانيلة", "#7F858F"),
        g("tp_polo", GarmentZone.TOPS, "polo", "Polo", "Polo Shirt", "بولو", "#16233E"),
        g("tp_shirt_classic", GarmentZone.TOPS, "shirt", "Chemise classique", "Classic Shirt", "قميص كلاسيكي", "#F4F3EF"),
        g("tp_shirt_over", GarmentZone.TOPS, "shirt_wide", "Chemise oversize", "Oversized Shirt", "قميص واسع", "#7FAAD6", pattern = GarmentPattern.STRIPES),
        g("tp_shirt_linen", GarmentZone.TOPS, "shirt", "Chemise en lin", "Linen Shirt", "قميص كتان", "#EFE6D2", material = GarmentMaterial.LINEN),
        g("tp_blouse", GarmentZone.TOPS, "blouse", "Chemisier", "Blouse", "بلوزة", "#D48A9E", material = GarmentMaterial.SATIN),
        g("tp_top", GarmentZone.TOPS, "crop_top", "Top", "Top", "توب", "#EFE6D2"),
        g("tp_jersey", GarmentZone.TOPS, "tshirt", "Maillot de sport", "Sports Jersey", "قميص رياضي", "#0C6B52", material = GarmentMaterial.NYLON),

        // Pulls (7)
        g("kn_crew", GarmentZone.KNITS, "sweater", "Pull col rond", "Crewneck Sweater", "كنزة دائرية", "#6B7048", material = GarmentMaterial.WOOL),
        g("kn_vneck", GarmentZone.KNITS, "sweater", "Pull col V", "V-Neck Sweater", "كنزة V", "#16233E", material = GarmentMaterial.WOOL),
        g("kn_turtle", GarmentZone.KNITS, "turtleneck", "Pull col roulé", "Turtleneck", "ياقة مدورة", "#141418", material = GarmentMaterial.WOOL),
        g("kn_sweat", GarmentZone.KNITS, "sweater", "Sweat", "Sweatshirt", "سويت شيرت", "#7F858F"),
        g("kn_hoodie", GarmentZone.KNITS, "hoodie", "Hoodie", "Hoodie", "هودي", "#141418"),
        g("kn_cardigan", GarmentZone.KNITS, "cardigan", "Cardigan", "Cardigan", "كارديغان", "#C19A6B", material = GarmentMaterial.WOOL),
        g("kn_vest", GarmentZone.KNITS, "vest", "Gilet", "Vest / Waistcoat", "صديري", "#2E3138", material = GarmentMaterial.WOOL),

        // Vestes et manteaux (9)
        g("ow_blazer", GarmentZone.OUTERWEAR, "blazer", "Blazer", "Blazer", "بليزر", "#C19A6B", material = GarmentMaterial.WOOL),
        g("ow_denim", GarmentZone.OUTERWEAR, "jacket", "Veste en jean", "Denim Jacket", "سترة جينز", "#4B6BA4", material = GarmentMaterial.DENIM),
        g("ow_leather", GarmentZone.OUTERWEAR, "jacket", "Veste en cuir", "Leather Jacket", "سترة جلد", "#141418", material = GarmentMaterial.LEATHER),
        g("ow_bomber", GarmentZone.OUTERWEAR, "bomber", "Bomber", "Bomber Jacket", "بومبر", "#2E5339", material = GarmentMaterial.NYLON),
        g("ow_windbreaker", GarmentZone.OUTERWEAR, "jacket", "Coupe-vent", "Windbreaker", "واقي رياح", "#1E4C8F", material = GarmentMaterial.NYLON),
        g("ow_puffer", GarmentZone.OUTERWEAR, "puffer", "Doudoune", "Puffer Jacket", "جاكيت منفوخ", "#141418", material = GarmentMaterial.NYLON),
        g("ow_trench", GarmentZone.OUTERWEAR, "trench", "Trench", "Trench Coat", "ترنش كوت", "#D6C2A3"),
        g("ow_wool_coat", GarmentZone.OUTERWEAR, "overcoat", "Manteau en laine", "Wool Coat", "معطف صوف", "#2E3138", material = GarmentMaterial.WOOL),
        g("ow_parka", GarmentZone.OUTERWEAR, "overcoat", "Parka", "Parka", "باركا", "#6B7048", material = GarmentMaterial.NYLON),

        // Tenues (9)
        g("of_dress_short", GarmentZone.OUTFITS, "dress_short", "Robe courte", "Short Dress", "فستان قصير", "#6E1D2A", material = GarmentMaterial.SATIN),
        g("of_dress_midi", GarmentZone.OUTFITS, "dress_midi", "Robe midi", "Midi Dress", "فستان ميدي", "#0C6B52", material = GarmentMaterial.SATIN),
        g("of_dress_long", GarmentZone.OUTFITS, "dress_long", "Robe longue", "Maxi Dress", "فستان طويل", "#16233E", material = GarmentMaterial.SATIN),
        g("of_dress_evening", GarmentZone.OUTFITS, "dress_long", "Robe de soirée", "Evening Gown", "فستان سهرة", "#141418", material = GarmentMaterial.VELVET),
        g("of_jumpsuit", GarmentZone.OUTFITS, "jumpsuit", "Combinaison", "Jumpsuit", "جمبسوت", "#2E3138", material = GarmentMaterial.LINEN),
        g("of_overalls", GarmentZone.OUTFITS, "jumpsuit", "Salopette", "Overalls", "سالوبيت", "#4B6BA4", material = GarmentMaterial.DENIM),
        g("of_suit", GarmentZone.OUTFITS, "suit", "Costume", "Full Suit", "بدلة كاملة", "#16233E", material = GarmentMaterial.WOOL),
        g("of_sport_set", GarmentZone.OUTFITS, "tracksuit", "Ensemble sport", "Tracksuit", "طقم رياضي", "#2E3138", material = GarmentMaterial.NYLON),
        g("of_street_set", GarmentZone.OUTFITS, "tracksuit", "Ensemble streetwear", "Streetwear Set", "طقم ستريت", "#141418"),

        // Collection marocaine (6)
        g("ma_djellaba_m", GarmentZone.MOROCCAN, "djellaba", "Djellaba homme", "Men's Djellaba", "جلابة رجالية", "#16233E", pattern = GarmentPattern.SFIFA, material = GarmentMaterial.WOOL),
        g("ma_djellaba_f", GarmentZone.MOROCCAN, "djellaba_f", "Djellaba femme", "Women's Djellaba", "جلابة نسائية", "#0C6B52", pattern = GarmentPattern.SFIFA, material = GarmentMaterial.LINEN),
        g("ma_caftan", GarmentZone.MOROCCAN, "caftan", "Caftan", "Caftan", "قفطان", "#6E1D2A", pattern = GarmentPattern.SFIFA, material = GarmentMaterial.VELVET),
        g("ma_takchita", GarmentZone.MOROCCAN, "takchita", "Takchita", "Takchita", "تكشيطة", "#D4AF37", pattern = GarmentPattern.ZELLIGE, material = GarmentMaterial.SATIN),
        g("ma_gandoura", GarmentZone.MOROCCAN, "gandoura", "Gandoura", "Gandoura", "قندورة", "#EFE6D2", pattern = GarmentPattern.SFIFA, material = GarmentMaterial.LINEN),
        g("ma_jabador", GarmentZone.MOROCCAN, "jabador", "Jabador", "Jabador", "جبادور", "#F4F3EF", pattern = GarmentPattern.SFIFA, material = GarmentMaterial.SATIN),

        // Mains & poignets (11)
        g("wh_watch_classic", GarmentZone.WRISTS_HANDS, "watch", "Montre classique", "Classic Watch", "ساعة كلاسيكية", "#D4AF37", material = GarmentMaterial.LEATHER),
        g("wh_watch_sport", GarmentZone.WRISTS_HANDS, "watch", "Montre sport", "Sport Watch", "ساعة رياضية", "#141418", material = GarmentMaterial.NYLON),
        g("wh_watch_smart", GarmentZone.WRISTS_HANDS, "watch", "Montre connectée", "Smartwatch", "ساعة ذكية", "#2E3138", material = GarmentMaterial.NYLON),
        g("wh_bracelet", GarmentZone.WRISTS_HANDS, "bracelet", "Bracelet", "Bracelet", "سوار", "#D4AF37", material = GarmentMaterial.SATIN),
        g("wh_cuff", GarmentZone.WRISTS_HANDS, "cuff", "Manchette", "Cuff Bracelet", "سوار عريض", "#D4AF37", material = GarmentMaterial.SATIN),
        g("wh_ring", GarmentZone.WRISTS_HANDS, "ring", "Bague", "Ring", "خاتم", "#D4AF37", material = GarmentMaterial.SATIN),
        g("wh_gloves_leather", GarmentZone.WRISTS_HANDS, "gloves", "Gants en cuir", "Leather Gloves", "قفازات جلد", "#6E472B", material = GarmentMaterial.LEATHER),
        g("wh_gloves_wool", GarmentZone.WRISTS_HANDS, "gloves", "Gants en laine", "Wool Gloves", "قفازات صوف", "#2E3138", material = GarmentMaterial.WOOL),
        g("wh_gloves_sport", GarmentZone.WRISTS_HANDS, "gloves", "Gants de sport", "Sport Gloves", "قفازات رياضية", "#141418", material = GarmentMaterial.NYLON),
        g("wh_mittens", GarmentZone.WRISTS_HANDS, "gloves", "Moufles", "Mittens", "قفازات شتوية", "#6E1D2A", material = GarmentMaterial.WOOL),
        g("wh_cane", GarmentZone.WRISTS_HANDS, "cane", "Canne", "Walking Cane", "عصا", "#6E472B", material = GarmentMaterial.LEATHER),

        // Taille (5)
        g("wa_belt_leather", GarmentZone.WAIST, "belt", "Ceinture cuir", "Leather Belt", "حزام جلد", "#6E472B", material = GarmentMaterial.LEATHER),
        g("wa_belt_wide", GarmentZone.WAIST, "belt_wide", "Ceinture large", "Wide Belt", "حزام عريض", "#141418", material = GarmentMaterial.LEATHER),
        g("wa_belt_chain", GarmentZone.WAIST, "belt_chain", "Ceinture chaîne", "Chain Belt", "حزام سلسلة", "#D4AF37", material = GarmentMaterial.SATIN),
        g("wa_fanny", GarmentZone.WAIST, "fanny_pack", "Banane", "Crossbody Waist Bag", "حقيبة خصر", "#141418", material = GarmentMaterial.NYLON),
        g("wa_suspenders", GarmentZone.WAIST, "suspenders", "Bretelles", "Suspenders", "حمالات", "#6E1D2A", material = GarmentMaterial.COTTON),

        // Bas (18)
        g("bt_jean_slim", GarmentZone.BOTTOMS, "pants_slim", "Jean slim", "Slim Jeans", "جينز ضيق", "#1E4C8F", material = GarmentMaterial.DENIM),
        g("bt_jean_straight", GarmentZone.BOTTOMS, "pants", "Jean droit", "Straight Jeans", "جينز مستقيم", "#4B6BA4", material = GarmentMaterial.DENIM),
        g("bt_jean_wide", GarmentZone.BOTTOMS, "pants_wide", "Jean large", "Wide Jeans", "جينز واسع", "#7FAAD6", material = GarmentMaterial.DENIM),
        g("bt_jean_mom", GarmentZone.BOTTOMS, "pants", "Jean mom", "Mom Jeans", "جينز مام", "#4B6BA4", material = GarmentMaterial.DENIM),
        g("bt_jean_boot", GarmentZone.BOTTOMS, "pants_wide", "Jean bootcut", "Bootcut Jeans", "جينز بوت كات", "#16233E", material = GarmentMaterial.DENIM),
        g("bt_chino", GarmentZone.BOTTOMS, "pants", "Chino", "Chinos", "تشينو", "#C19A6B"),
        g("bt_tailored", GarmentZone.BOTTOMS, "pants_wide", "Pantalon de tailleur", "Tailored Trousers", "سروال رسمي", "#2E3138", material = GarmentMaterial.WOOL),
        g("bt_cargo", GarmentZone.BOTTOMS, "pants_cargo", "Cargo", "Cargo Pants", "سروال كارغو", "#6B7048"),
        g("bt_jogger", GarmentZone.BOTTOMS, "pants_jogger", "Jogging", "Joggers", "سروال رياضي", "#2E3138"),
        g("bt_sarouel", GarmentZone.BOTTOMS, "sarouel", "Sarouel", "Sarouel", "سروال قندريسي", "#EFE6D2", material = GarmentMaterial.LINEN),
        g("bt_legging", GarmentZone.BOTTOMS, "pants_slim", "Legging", "Leggings", "ليغينغ", "#141418", material = GarmentMaterial.NYLON),
        g("bt_short", GarmentZone.BOTTOMS, "shorts", "Short", "Shorts", "شورت", "#D6C2A3"),
        g("bt_bermuda", GarmentZone.BOTTOMS, "bermuda", "Bermuda", "Bermuda Shorts", "برمودا", "#16233E"),
        g("bt_skirt_mini", GarmentZone.BOTTOMS, "skirt_mini", "Jupe mini", "Mini Skirt", "تنورة قصيرة", "#141418"),
        g("bt_skirt_midi", GarmentZone.BOTTOMS, "skirt_midi", "Jupe midi", "Midi Skirt", "تنورة ميدي", "#6E1D2A", material = GarmentMaterial.SATIN),
        g("bt_skirt_long", GarmentZone.BOTTOMS, "skirt_long", "Jupe longue", "Maxi Skirt", "تنورة طويلة", "#0C6B52"),
        g("bt_skirt_pleated", GarmentZone.BOTTOMS, "skirt_midi", "Jupe plissée", "Pleated Skirt", "تنورة مطوية", "#D4A5A5", pattern = GarmentPattern.STRIPES, material = GarmentMaterial.SATIN),
        g("bt_skirt_pencil", GarmentZone.BOTTOMS, "skirt_pencil", "Jupe crayon", "Pencil Skirt", "تنورة ضيقة", "#2E3138", material = GarmentMaterial.WOOL),

        // Jambes (5)
        g("lg_no_show", GarmentZone.LEGS, "socks_low", "Chaussettes invisibles", "No-Show Socks", "جوارب قصيرة", "#F4F3EF"),
        g("lg_crew", GarmentZone.LEGS, "socks_mid", "Chaussettes mi-mollet", "Crew Socks", "جوارب متوسطة", "#F4F3EF"),
        g("lg_knee", GarmentZone.LEGS, "socks_high", "Chaussettes hautes", "Knee-High Socks", "جوارب طويلة", "#16233E"),
        g("lg_tights", GarmentZone.LEGS, "tights", "Collants", "Tights", "كولون", "#141418", material = GarmentMaterial.NYLON),
        g("lg_gaiters", GarmentZone.LEGS, "socks_mid", "Guêtres", "Leg Warmers", "جوارب صوفية", "#6E472B", material = GarmentMaterial.WOOL),

        // Pieds (19)
        g("ft_sneakers_low", GarmentZone.FEET, "sneakers", "Baskets basses", "Low Sneakers", "حذاء رياضي منخفض", "#F4F3EF", material = GarmentMaterial.LEATHER),
        g("ft_sneakers_high", GarmentZone.FEET, "high_tops", "Baskets montantes", "High-Top Sneakers", "حذاء رياضي عالٍ", "#141418", material = GarmentMaterial.LEATHER),
        g("ft_running", GarmentZone.FEET, "sneakers", "Baskets running", "Running Shoes", "حذاء جري", "#35B8A6", material = GarmentMaterial.NYLON),
        g("ft_loafers", GarmentZone.FEET, "dress_shoes", "Mocassins", "Loafers", "موكاسان", "#6E472B", material = GarmentMaterial.LEATHER),
        g("ft_derbies", GarmentZone.FEET, "dress_shoes", "Derbies", "Derby Shoes", "حذاء رسمي ديربي", "#141418", material = GarmentMaterial.LEATHER),
        g("ft_oxfords", GarmentZone.FEET, "dress_shoes", "Richelieus", "Oxford Shoes", "حذاء أكسفورد", "#141418", material = GarmentMaterial.LEATHER),
        g("ft_sandals", GarmentZone.FEET, "sandals", "Sandales", "Sandals", "صندل", "#C19A6B", material = GarmentMaterial.LEATHER),
        g("ft_slides", GarmentZone.FEET, "sandals", "Claquettes", "Slides", "شبشب", "#141418", material = GarmentMaterial.NYLON),
        g("ft_flipflops", GarmentZone.FEET, "sandals", "Tongs", "Flip-Flops", "صندل صيفي", "#1E4C8F", material = GarmentMaterial.NYLON),
        g("ft_espadrilles", GarmentZone.FEET, "sneakers", "Espadrilles", "Espadrilles", "إسبادريل", "#EFE6D2", material = GarmentMaterial.LINEN),
        g("ft_balgha", GarmentZone.FEET, "balgha", "Balgha", "Balgha (Babouche)", "بلغة مغربية", "#D8A628", material = GarmentMaterial.LEATHER),
        g("ft_chelsea", GarmentZone.FEET, "boots_mid", "Bottines Chelsea", "Chelsea Boots", "بوت تشيلسي", "#6E472B", material = GarmentMaterial.LEATHER),
        g("ft_combat", GarmentZone.FEET, "boots_mid", "Bottes militaires", "Combat Boots", "بوت عسكري", "#141418", material = GarmentMaterial.LEATHER),
        g("ft_boots_high", GarmentZone.FEET, "boots_high", "Bottes hautes", "Knee Boots", "بوت طويل", "#141418", material = GarmentMaterial.LEATHER),
        g("ft_rain", GarmentZone.FEET, "boots_mid", "Bottes de pluie", "Rain Boots", "بوت مطر", "#2E5339", material = GarmentMaterial.NYLON),
        g("ft_pumps", GarmentZone.FEET, "heels", "Escarpins", "Pumps", "كعب كلاسيكي", "#141418", material = GarmentMaterial.LEATHER),
        g("ft_heels", GarmentZone.FEET, "heels", "Talons", "Heels", "كعب عالٍ", "#6E1D2A", material = GarmentMaterial.SATIN),
        g("ft_flats", GarmentZone.FEET, "balgha", "Ballerines", "Ballet Flats", "باليرينا", "#D4A5A5", material = GarmentMaterial.LEATHER),
        g("ft_cleats", GarmentZone.FEET, "sneakers", "Crampons", "Cleats", "حذاء كرة قدم", "#B82630", material = GarmentMaterial.NYLON),

        // Sacs (8)
        g("bg_crossbody", GarmentZone.BAGS, "bag_cross", "Bandoulière", "Crossbody Bag", "حقيبة كروس", "#141418", material = GarmentMaterial.LEATHER),
        g("bg_handbag", GarmentZone.BAGS, "bag_hand", "Sac à main", "Handbag", "حقيبة يد", "#6E1D2A", material = GarmentMaterial.LEATHER),
        g("bg_clutch", GarmentZone.BAGS, "bag_hand", "Pochette", "Clutch", "بوشيت", "#D4AF37", material = GarmentMaterial.SATIN),
        g("bg_briefcase", GarmentZone.BAGS, "bag_hand", "Mallette", "Briefcase", "حقيبة عمل", "#6E472B", material = GarmentMaterial.LEATHER),
        g("bg_tote", GarmentZone.BAGS, "bag_tote", "Tote", "Tote Bag", "حقيبة قماش", "#EFE6D2"),
        g("bg_shopper", GarmentZone.BAGS, "bag_tote", "Cabas", "Shopper Bag", "حقيبة تسوق", "#C19A6B", material = GarmentMaterial.LEATHER),
        g("bg_duffel", GarmentZone.BAGS, "bag_hand", "Sac de sport", "Gym Duffel", "حقيبة رياضية", "#2E3138", material = GarmentMaterial.NYLON),
        g("bg_carryon", GarmentZone.BAGS, "suitcase", "Valise cabine", "Carry-On Suitcase", "حقيبة سفر", "#16233E", material = GarmentMaterial.NYLON),

        // Divers (2)
        g("ms_umbrella", GarmentZone.MISC, "umbrella", "Parapluie", "Umbrella", "مظلة", "#16233E", material = GarmentMaterial.NYLON),
        g("ms_earbuds", GarmentZone.MISC, "earbuds", "Écouteurs", "Earbuds", "سماعات أذن", "#F4F3EF", material = GarmentMaterial.NYLON),

        // Bain — adultes uniquement (2)
        g("sw_shorts", GarmentZone.SWIMWEAR, "shorts", "Short de bain", "Swim Shorts", "شورت سباحة", "#35B8A6", material = GarmentMaterial.NYLON, adultsOnly = true),
        g("sw_onepiece", GarmentZone.SWIMWEAR, "swimsuit", "Maillot une pièce", "One-Piece Swimsuit", "ملابس سباحة", "#16233E", material = GarmentMaterial.NYLON, adultsOnly = true)
    )

    val TOTAL_COUNT: Int get() = ALL_ITEMS.size

    fun forZone(zone: GarmentZone, profile: MannequinProfile): List<GarmentCatalogItem> =
        ALL_ITEMS.filter { it.zone == zone && (!it.adultsOnly || !profile.isChild) }

    fun availableZones(profile: MannequinProfile): List<GarmentZone> =
        GarmentZone.entries.filter { z -> !profile.isChild || z != GarmentZone.SWIMWEAR }

    fun findById(id: String): GarmentCatalogItem? = ALL_ITEMS.firstOrNull { it.id == id }

    /**
     * Layering rules (§7.3):
     * - One-piece outfits / Moroccan robes replace tops, knits, bottoms, and swimwear.
     * - Adding a top, knit, or bottom clears full one-piece outfit/robe layers.
     * - Multi-select zones allow stacking multiple accessories together.
     */
    fun applyEquip(
        current: List<EquippedGarment>,
        item: EquippedGarment
    ): List<EquippedGarment> {
        val next = current.toMutableList()
        when (item.zone) {
            GarmentZone.OUTFITS, GarmentZone.MOROCCAN -> {
                next.removeAll {
                    it.zone == GarmentZone.OUTFITS ||
                        it.zone == GarmentZone.MOROCCAN ||
                        it.zone == GarmentZone.TOPS ||
                        it.zone == GarmentZone.KNITS ||
                        it.zone == GarmentZone.BOTTOMS ||
                        it.zone == GarmentZone.SWIMWEAR
                }
                next.add(item)
            }
            GarmentZone.TOPS, GarmentZone.KNITS, GarmentZone.BOTTOMS -> {
                next.removeAll {
                    it.zone == GarmentZone.OUTFITS ||
                        it.zone == GarmentZone.MOROCCAN ||
                        it.zone == GarmentZone.SWIMWEAR ||
                        it.zone == item.zone
                }
                next.add(item)
            }
            GarmentZone.SWIMWEAR -> {
                next.removeAll {
                    it.zone != GarmentZone.HEAD &&
                        it.zone != GarmentZone.FACE &&
                        it.zone != GarmentZone.FEET &&
                        it.zone != GarmentZone.WRISTS_HANDS &&
                        it.zone != GarmentZone.MISC
                }
                next.add(item)
            }
            else -> {
                if (item.zone.allowsMultiple) {
                    val existingIdx = next.indexOfFirst { it.catalogId == item.catalogId }
                    if (existingIdx >= 0) next.removeAt(existingIdx) else next.add(item)
                } else {
                    next.removeAll { it.zone == item.zone }
                    next.add(item)
                }
            }
        }
        return next.sortedBy { it.zone.layerOrder }
    }

    /**
     * Maps a real photographed WardrobeItemEntity onto the closest 3D catalog garment + color.
     */
    fun mapWardrobeItemTo3D(item: WardrobeItemEntity, lang: AppLanguage): EquippedGarment {
        val text = "${item.name} ${item.subType} ${item.notes}".lowercase()
        val matched = when {
            "djellaba" in text -> findById("ma_djellaba_m")
            "caftan" in text -> findById("ma_caftan")
            "takchita" in text -> findById("ma_takchita")
            "gandoura" in text -> findById("ma_gandoura")
            "jabador" in text -> findById("ma_jabador")
            "balgha" in text || "babouche" in text -> findById("ft_balgha")
            "selham" in text || "burnous" in text -> findById("sb_selham")
            "hoodie" in text -> findById("kn_hoodie")
            "sweat" in text -> findById("kn_sweat")
            "blazer" in text -> findById("ow_blazer")
            "trench" in text -> findById("ow_trench")
            "bomber" in text -> findById("ow_bomber")
            "puffer" in text || "doudoune" in text -> findById("ow_puffer")
            "leather" in text && ("jacket" in text || "veste" in text) -> findById("ow_leather")
            "jacket" in text || "veste" in text -> findById("ow_denim")
            "coat" in text || "manteau" in text -> findById("ow_wool_coat")
            "cargo" in text -> findById("bt_cargo")
            "jean" in text -> findById("bt_jean_straight")
            "chino" in text -> findById("bt_chino")
            "short" in text -> findById("bt_short")
            "skirt" in text || "jupe" in text -> findById("bt_skirt_midi")
            "trouser" in text || "pantalon" in text -> findById("bt_tailored")
            "dress" in text || "robe" in text -> findById("of_dress_midi")
            "suit" in text || "costume" in text -> findById("of_suit")
            "boot" in text || "bottine" in text -> findById("ft_chelsea")
            "sneaker" in text || "basket" in text -> findById("ft_sneakers_low")
            "loafer" in text || "mocassin" in text -> findById("ft_loafers")
            "heel" in text || "talon" in text -> findById("ft_heels")
            "sandal" in text -> findById("ft_sandals")
            "sunglass" in text || "lunette" in text -> findById("fc_aviator")
            "watch" in text || "montre" in text -> findById("wh_watch_classic")
            "cap" in text || "casquette" in text -> findById("hd_baseball")
            "beanie" in text || "bonnet" in text -> findById("hd_beanie")
            "scarf" in text || "écharpe" in text || "foulard" in text -> findById("nk_scarf")
            "bag" in text || "sac" in text -> findById("bg_crossbody")
            else -> when (WardrobeCategory.fromId(item.category)) {
                WardrobeCategory.TOPS -> findById("tp_crew")
                WardrobeCategory.BOTTOMS -> findById("bt_tailored")
                WardrobeCategory.OUTFITS -> findById("of_suit")
                WardrobeCategory.SHOES -> findById("ft_sneakers_low")
                WardrobeCategory.ACCESSORIES -> findById("fc_aviator")
                WardrobeCategory.ALL -> findById("tp_crew")
            }
        } ?: ALL_ITEMS.first()

        val colorHex = resolveColorHex(item.colorTag, matched.defaultColorHex)
        return EquippedGarment(
            catalogId = "wardrobe_${item.id}",
            zone = matched.zone,
            meshType = matched.meshType,
            label = item.name.ifBlank { matched.label(lang) },
            colorHex = colorHex,
            pattern = matched.defaultPattern,
            material = matched.defaultMaterial,
            wardrobeItemId = item.id
        )
    }

    fun resolveColorHex(colorTag: String, fallback: String): String {
        val c = colorTag.trim().lowercase()
        if (c.isEmpty()) return fallback
        if (c.startsWith("#") && (c.length == 7 || c.length == 4)) return c
        return when {
            "black" in c || "noir" in c || "obsidian" in c -> "#141418"
            "white" in c || "blanc" in c || "ivory" in c || "ivoire" in c -> "#F4F3EF"
            "camel" in c || "tan" in c -> "#C19A6B"
            "beige" in c || "sand" in c || "cream" in c -> "#D6C2A3"
            "brown" in c || "marron" in c || "chocolate" in c -> "#6E472B"
            "navy" in c || "marine" in c -> "#16233E"
            "blue" in c || "bleu" in c || "denim" in c -> "#4B6BA4"
            "green" in c || "vert" in c || "emerald" in c -> "#0C6B52"
            "olive" in c || "kaki" in c || "khaki" in c -> "#6B7048"
            "sage" in c || "sauge" in c -> "#A8C3B4"
            "burgundy" in c || "bordeaux" in c -> "#6E1D2A"
            "red" in c || "rouge" in c -> "#B82630"
            "pink" in c || "rose" in c -> "#D48A9E"
            "gold" in c || "or" in c -> "#D4AF37"
            "yellow" in c || "jaune" in c || "mustard" in c -> "#D8A628"
            "purple" in c || "violet" in c || "plum" in c -> "#5B3F6E"
            "grey" in c || "gray" in c || "gris" in c || "silver" in c -> "#7F858F"
            "turquoise" in c || "teal" in c -> "#35B8A6"
            else -> fallback
        }
    }
}

/**
 * Pure immutable undo/redo stack for equipped 3D garments.
 */
data class GarmentHistoryState(
    val past: List<List<EquippedGarment>> = emptyList(),
    val present: List<EquippedGarment> = emptyList(),
    val future: List<List<EquippedGarment>> = emptyList()
) {
    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()

    fun push(next: List<EquippedGarment>, maxDepth: Int = 25): GarmentHistoryState {
        if (next == present) return this
        val newPast = (past + listOf(present)).takeLast(maxDepth)
        return GarmentHistoryState(past = newPast, present = next, future = emptyList())
    }

    fun undo(): GarmentHistoryState {
        if (past.isEmpty()) return this
        val prev = past.last()
        return GarmentHistoryState(
            past = past.dropLast(1),
            present = prev,
            future = listOf(present) + future
        )
    }

    fun redo(): GarmentHistoryState {
        if (future.isEmpty()) return this
        val next = future.first()
        return GarmentHistoryState(
            past = past + listOf(present),
            present = next,
            future = future.drop(1)
        )
    }
}
