package com.example.domain.location

import android.content.Context
import org.json.JSONObject
import java.util.Locale

/**
 * Il / ilce catalog loaded from assets/turkey_locations.json (81 provinces, all districts).
 */
object TurkeyLocations {

    private var districtsByProvince: Map<String, List<String>> = emptyMap()
    private var provinceAliasesMap: Map<String, String> = emptyMap()
    private var districtAliasesMap: Map<Pair<String, String>, String> = emptyMap()

    val provinces: List<String>
        get() = districtsByProvince.keys.sorted()

    fun initialize(context: Context) {
        if (districtsByProvince.isNotEmpty()) return
        context.assets.open("turkey_locations.json").bufferedReader().use { reader ->
            loadFromJson(reader.readText())
        }
    }

    fun initializeFromJson(json: String) {
        loadFromJson(json)
    }

    private fun loadFromJson(json: String) {
        val root = JSONObject(json)
        val loaded = linkedMapOf<String, List<String>>()
        root.keys().forEach { provinceName ->
            val districtsArray = root.getJSONArray(provinceName)
            val districts = buildList {
                for (index in 0 until districtsArray.length()) {
                    add(districtsArray.getString(index))
                }
            }.sorted()
            loaded[provinceName] = districts
        }
        districtsByProvince = loaded
        provinceAliasesMap = buildProvinceAliases(loaded.keys)
        districtAliasesMap = buildDistrictAliases(loaded)
    }

    fun districtsFor(province: String): List<String> {
        val key = resolveProvince(province) ?: return emptyList()
        return districtsByProvince[key].orEmpty()
    }

    fun resolveProvince(value: String): String? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        provinces.find { it.equals(trimmed, ignoreCase = true) }?.let { return it }
        return provinceAliasesMap[trimmed.lowercase(Locale("tr", "TR"))]
    }

    fun resolveDistrict(province: String, value: String): String? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        val resolvedProvince = resolveProvince(province) ?: return null
        val districts = districtsFor(resolvedProvince)
        districts.find { it.equals(trimmed, ignoreCase = true) }?.let { return it }
        return districtAliasesMap[resolvedProvince to trimmed.lowercase(Locale("tr", "TR"))]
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

    private fun buildProvinceAliases(provinceNames: Set<String>): Map<String, String> {
        val aliases = mutableMapOf<String, String>()
        provinceNames.forEach { name ->
            aliases[name.lowercase(Locale("tr", "TR"))] = name
            aliases[name.replace('İ', 'I').replace('ı', 'i').lowercase(Locale.ROOT)] = name
            when (name) {
                "İstanbul" -> {
                    aliases["istanbul"] = name
                    aliases["i̇stanbul"] = name
                }
                "İzmir" -> {
                    aliases["izmir"] = name
                    aliases["i̇zmir"] = name
                }
                "Mersin" -> aliases["icel"] = name
            }
        }
        return aliases
    }

    private fun buildDistrictAliases(loaded: Map<String, List<String>>): Map<Pair<String, String>, String> {
        val aliases = mutableMapOf<Pair<String, String>, String>()
        fun alias(province: String, vararg pairs: Pair<String, String>) {
            pairs.forEach { (key, value) -> aliases[province to key] = value }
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
        loaded.forEach { (province, districts) ->
            districts.forEach { district ->
                val asciiKey = district
                    .replace('İ', 'I').replace('ı', 'i')
                    .replace('Ö', 'O').replace('ö', 'o')
                    .replace('Ü', 'U').replace('ü', 'u')
                    .replace('Ş', 'S').replace('ş', 's')
                    .replace('Ç', 'C').replace('ç', 'c')
                    .replace('Ğ', 'G').replace('ğ', 'g')
                    .lowercase(Locale.ROOT)
                if (asciiKey != district.lowercase(Locale("tr", "TR"))) {
                    aliases[province to asciiKey] = district
                }
            }
        }
        return aliases
    }
}
