package com.example.domain.location

/**
 * Static il / ilçe catalog for profile and registration pickers.
 * Partial dataset: all İstanbul districts plus major cities used in VibeUp seed data and common metros.
 */
object TurkeyLocations {

    private val districtsByProvince: Map<String, List<String>> = linkedMapOf(
        "İstanbul" to listOf(
            "Adalar", "Arnavutköy", "Ataşehir", "Avcılar", "Bağcılar", "Bahçelievler", "Bakırköy",
            "Başakşehir", "Bayrampaşa", "Beşiktaş", "Beykoz", "Beylikdüzü", "Büyükçekmece", "Çatalca",
            "Çekmeköy", "Esenler", "Esenyurt", "Eyüpsultan", "Fatih", "Gaziosmanpaşa", "Güngören",
            "Kadıköy", "Kağıthane", "Kartal", "Küçükçekmece", "Maltepe", "Pendik", "Sancaktepe",
            "Sarıyer", "Silivri", "Sultanbeyli", "Sultangazi", "Şile", "Şişli", "Tuzla", "Ümraniye",
            "Üsküdar", "Zeytinburnu"
        ),
        "Ankara" to listOf(
            "Altındağ", "Ayaş", "Bala", "Beypazarı", "Çamlıdere", "Çankaya", "Çubuk", "Elmadağ",
            "Etimesgut", "Evren", "Gölbaşı", "Güdül", "Haymana", "Kahramankazan", "Kalecik", "Keçiören",
            "Kızılcahamam", "Mamak", "Nallıhan", "Polatlı", "Pursaklar", "Sincan", "Şereflikoçhisar",
            "Yenimahalle"
        ),
        "İzmir" to listOf(
            "Aliağa", "Balçova", "Bayındır", "Bayraklı", "Bergama", "Beydağ", "Bornova", "Buca",
            "Çeşme", "Çiğli", "Dikili", "Foça", "Gaziemir", "Güzelbahçe", "Karabağlar", "Karaburun",
            "Karşıyaka", "Kemalpaşa", "Kınık", "Kiraz", "Konak", "Menderes", "Menemen", "Narlıdere",
            "Ödemiş", "Seferihisar", "Selçuk", "Tire", "Torbalı", "Urla"
        ),
        "Bursa" to listOf(
            "Büyükorhan", "Gemlik", "Gürsu", "Harmancık", "İnegöl", "İznik", "Karacabey", "Keles",
            "Kestel", "Mudanya", "Mustafakemalpaşa", "Nilüfer", "Orhaneli", "Orhangazi", "Osmangazi",
            "Yenişehir", "Yıldırım"
        ),
        "Antalya" to listOf(
            "Akseki", "Aksu", "Alanya", "Demre", "Döşemealtı", "Elmalı", "Finike", "Gazipaşa",
            "Gündoğmuş", "İbradı", "Kaş", "Kemer", "Kepez", "Konyaaltı", "Korkuteli", "Kumluca",
            "Manavgat", "Muratpaşa", "Serik"
        ),
        "Adana" to listOf(
            "Aladağ", "Ceyhan", "Çukurova", "Feke", "İmamoğlu", "Karaisalı", "Karataş", "Kozan",
            "Pozantı", "Saimbeyli", "Sarıçam", "Seyhan", "Tufanbeyli", "Yumurtalık", "Yüreğir"
        ),
        "Gaziantep" to listOf(
            "Araban", "İslahiye", "Karkamış", "Nizip", "Nurdağı", "Oğuzeli", "Şahinbey", "Şehitkamil", "Yavuzeli"
        ),
        "Kocaeli" to listOf(
            "Başiskele", "Çayırova", "Darıca", "Derince", "Dilovası", "Gebze", "Gölcük", "İzmit",
            "Kandıra", "Karamürsel", "Kartepe", "Körfez"
        ),
        "Konya" to listOf(
            "Ahırlı", "Akören", "Akşehir", "Altınekin", "Beyşehir", "Bozkır", "Cihanbeyli", "Çeltik",
            "Derbent", "Derebucak", "Doğanhisar", "Emirgazi", "Ereğli", "Güneysinir", "Hadim", "Halkapınar",
            "Hüyük", "Ilgın", "Kadınhanı", "Karapınar", "Karatay", "Kulu", "Meram", "Sarayönü",
            "Selçuklu", "Seydişehir", "Taşkent", "Tuzlukçu", "Yalıhüyük", "Yunak"
        ),
        "Mersin" to listOf(
            "Akdeniz", "Anamur", "Aydıncık", "Bozyazı", "Çamlıyayla", "Erdemli", "Gülnar", "Mezitli",
            "Mut", "Silifke", "Tarsus", "Toroslar", "Yenişehir"
        )
    )

    val provinces: List<String> = districtsByProvince.keys.sorted()

    fun districtsFor(province: String): List<String> {
        val key = resolveProvince(province) ?: return emptyList()
        return districtsByProvince[key].orEmpty()
    }

    fun resolveProvince(value: String): String? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        provinces.find { it.equals(trimmed, ignoreCase = true) }?.let { return it }
        return provinceAliases[trimmed.lowercase()]
    }

    fun resolveDistrict(province: String, value: String): String? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        val resolvedProvince = resolveProvince(province) ?: return null
        val districts = districtsFor(resolvedProvince)
        districts.find { it.equals(trimmed, ignoreCase = true) }?.let { return it }
        return districtAliases[resolvedProvince to trimmed.lowercase()]
    }

    fun normalizeProvinceAndDistrict(province: String, district: String): Pair<String, String> {
        val resolvedProvince = resolveProvince(province).orEmpty()
        val resolvedDistrict = if (resolvedProvince.isNotEmpty()) {
            resolveDistrict(resolvedProvince, district).orEmpty()
        } else {
            ""
        }
        return resolvedProvince to resolvedDistrict
    }

    fun onProvinceSelected(newProvince: String, currentDistrict: String): Pair<String, String> {
        val districts = districtsFor(newProvince)
        val keptDistrict = resolveDistrict(newProvince, currentDistrict)
            ?.takeIf { it in districts }
            .orEmpty()
        return newProvince to keptDistrict
    }

    private val provinceAliases: Map<String, String> = mapOf(
        "istanbul" to "İstanbul",
        "i̇stanbul" to "İstanbul",
        "ankara" to "Ankara",
        "izmir" to "İzmir",
        "i̇zmir" to "İzmir",
        "bursa" to "Bursa",
        "antalya" to "Antalya",
        "adana" to "Adana",
        "gaziantep" to "Gaziantep",
        "kocaeli" to "Kocaeli",
        "konya" to "Konya",
        "mersin" to "Mersin",
        "icel" to "Mersin"
    )

    private val districtAliases: Map<Pair<String, String>, String> = buildMap {
        fun alias(province: String, vararg pairs: Pair<String, String>) {
            pairs.forEach { (key, value) -> put(province to key, value) }
        }
        alias(
            "İstanbul",
            "kadikoy" to "Kadıköy",
            "besiktas" to "Beşiktaş",
            "atasehir" to "Ataşehir",
            "uskudar" to "Üsküdar",
            "sisli" to "Şişli",
            "bakirkoy" to "Bakırköy",
            "umraniye" to "Ümraniye"
        )
    }
}
