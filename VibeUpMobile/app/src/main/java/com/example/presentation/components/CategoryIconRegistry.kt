package com.example.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Event
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.Normalizer
import java.util.Locale

private val categoryIconByKey: Map<String, ImageVector> = mapOf(
    // Spor
    "sports_soccer" to Icons.Default.SportsSoccer,
    "sports_volleyball" to Icons.Default.SportsVolleyball,
    "sports_basketball" to Icons.Default.SportsBasketball,
    "sports_tennis" to Icons.Default.SportsTennis,
    "sports_handball" to Icons.Default.SportsHandball,
    "sports_martial_arts" to Icons.Default.SportsMartialArts,
    "sports_mma" to Icons.Default.SportsMma,
    "sports_golf" to Icons.Default.SportsGolf,
    "sports_cricket" to Icons.Default.SportsCricket,
    "sports_hockey" to Icons.Default.SportsHockey,
    "sports_football" to Icons.Default.SportsFootball,
    "sports_baseball" to Icons.Default.SportsBaseball,
    "sports_rugby" to Icons.Default.SportsRugby,
    "sports_gymnastics" to Icons.Default.SportsGymnastics,
    "sports_kabaddi" to Icons.Default.SportsKabaddi,
    "table_restaurant" to Icons.Default.TableRestaurant,
    "sports_esports" to Icons.Default.SportsEsports,
    "sports_motorsports" to Icons.Default.SportsMotorsports,
    "two_wheeler" to Icons.Default.TwoWheeler,
    "casino" to Icons.Default.Casino,

    // Fitness & açık hava
    "fitness_center" to Icons.Default.FitnessCenter,
    "pool" to Icons.Default.Pool,
    "directions_run" to Icons.Default.DirectionsRun,
    "directions_walk" to Icons.Default.DirectionsWalk,
    "directions_bike" to Icons.Default.DirectionsBike,
    "hiking" to Icons.Default.Hiking,
    "skating" to Icons.Default.DownhillSkiing,
    "snowboarding" to Icons.Default.Snowboarding,
    "surfing" to Icons.Default.Surfing,
    "kayaking" to Icons.Default.Kayaking,
    "scuba_diving" to Icons.Default.ScubaDiving,
    "self_improvement" to Icons.Default.SelfImprovement,

    // Sosyal
    "favorite" to Icons.Default.Favorite,
    "groups" to Icons.Default.Groups,
    "diversity_3" to Icons.Default.Diversity3,
    "celebration" to Icons.Default.Celebration,
    "cake" to Icons.Default.Cake,
    "local_florist" to Icons.Default.LocalFlorist,
    "volunteer_activism" to Icons.Default.VolunteerActivism,
    "wc" to Icons.Default.Wc,

    // Yeme-içme
    "local_cafe" to Icons.Default.LocalCafe,
    "restaurant" to Icons.Default.Restaurant,
    "local_bar" to Icons.Default.LocalBar,
    "nightlife" to Icons.Default.Nightlife,
    "wine_bar" to Icons.Default.WineBar,
    "bakery_dining" to Icons.Default.BakeryDining,
    "ramen_dining" to Icons.Default.RamenDining,
    "icecream" to Icons.Default.Icecream,
    "brunch_dining" to Icons.Default.BrunchDining,

    // Eğlence
    "movie" to Icons.Default.Movie,
    "theater_comedy" to Icons.Default.TheaterComedy,
    "music_note" to Icons.Default.MusicNote,
    "festival" to Icons.Default.Festival,
    "museum" to Icons.Default.Museum,
    "palette" to Icons.Default.Palette,
    "camera_alt" to Icons.Default.CameraAlt,
    "photo_camera" to Icons.Default.PhotoCamera,
    "mic" to Icons.Default.Mic,
    "queue_music" to Icons.Default.QueueMusic,
    "piano" to Icons.Default.Piano,
    "auto_awesome" to Icons.Default.AutoAwesome,

    // Doğa & gezi
    "park" to Icons.Default.Park,
    "forest" to Icons.Default.Forest,
    "terrain" to Icons.Default.Terrain,
    "landscape" to Icons.Default.Landscape,
    "beach_access" to Icons.Default.BeachAccess,
    "pets" to Icons.Default.Pets,
    "travel_explore" to Icons.Default.TravelExplore,
    "flight" to Icons.Default.Flight,
    "train" to Icons.Default.Train,
    "directions_car" to Icons.Default.DirectionsCar,
    "sailing" to Icons.Default.Sailing,
    "anchor" to Icons.Default.Anchor,

    // Eğitim & iş
    "school" to Icons.Default.School,
    "menu_book" to Icons.Default.MenuBook,
    "science" to Icons.Default.Science,
    "psychology" to Icons.Default.Psychology,
    "lightbulb" to Icons.Default.Lightbulb,
    "work" to Icons.Default.Work,
    "business_center" to Icons.Default.BusinessCenter,

    // Alışveriş
    "shopping_bag" to Icons.Default.ShoppingBag,
    "store" to Icons.Default.Store,
    "storefront" to Icons.Default.Storefront,
    "local_mall" to Icons.Default.LocalMall,

    // Sağlık
    "health_and_safety" to Icons.Default.HealthAndSafety,
    "spa" to Icons.Default.Spa,
    "medical_services" to Icons.Default.MedicalServices,
    "healing" to Icons.Default.Healing,

    // Keşif filtreleri
    "apps" to Icons.Default.Apps,
    "today" to Icons.Default.Today,
    "weekend" to Icons.Default.Weekend,
    "money_off" to Icons.Default.MoneyOff,

    // Genel
    "event" to Icons.Outlined.Event,
    "stars" to Icons.Default.Star
)

private val categoryNameToIconKey: Map<String, String> = mapOf(
    // Spor
    "futbol" to "sports_soccer",
    "voleybol" to "sports_volleyball",
    "basketbol" to "sports_basketball",
    "tenis" to "sports_tennis",
    "masa tenisi" to "table_restaurant",
    "masa-tenisi" to "table_restaurant",
    "hentbol" to "sports_handball",
    "golf" to "sports_golf",
    "yuzme" to "pool",
    "yüzme" to "pool",
    "fitness" to "fitness_center",
    "bisiklet" to "directions_bike",

    // Motor
    "motor" to "two_wheeler",
    "motor surusu" to "two_wheeler",
    "motor sürüşü" to "two_wheeler",
    "motor-surus" to "two_wheeler",
    "motosiklet" to "two_wheeler",

    // Yürüyüş / koşu
    "yuruyus" to "directions_walk",
    "yürüyüş" to "directions_walk",
    "kosu" to "directions_run",
    "koşu" to "directions_run",

    // Sosyal & eğlence
    "sinema" to "movie",
    "kahve" to "local_cafe",
    "date" to "favorite",
    "bulusma" to "favorite",
    "buluşma" to "favorite",
    "muzik" to "music_note",
    "müzik" to "music_note",
    "konser" to "queue_music",
    "tiyatro" to "theater_comedy",
    "festival" to "festival",
    "parti" to "auto_awesome",

    // Keşif filtreleri
    "hepsi" to "apps",
    "bugun" to "today",
    "bugün" to "today",
    "hafta sonu" to "weekend",
    "ucretsiz" to "money_off",
    "ücretsiz" to "money_off"
)

private fun normalizeCategoryKey(value: String): String {
    val lower = value.trim().lowercase(Locale.forLanguageTag("tr-TR"))
    val ascii = Normalizer.normalize(lower, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .replace('ı', 'i')
        .replace('ğ', 'g')
        .replace('ü', 'u')
        .replace('ş', 's')
        .replace('ö', 'o')
        .replace('ç', 'c')
    return ascii
        .replace('-', ' ')
        .replace('_', ' ')
        .replace("\\s+".toRegex(), " ")
}

private fun normalizeIconKey(value: String): String {
    val snake = value.trim()
        .replace(Regex("([a-z0-9])([A-Z])"), "$1_$2")
        .replace('-', '_')
        .replace(' ', '_')
        .lowercase(Locale.ROOT)
    return normalizeCategoryKey(snake).replace(' ', '_')
}

private fun iconForNormalizedName(normalizedName: String): ImageVector? {
    categoryNameToIconKey[normalizedName]?.let { key ->
        categoryIconByKey[key]?.let { return it }
    }

    categoryIconByKey[normalizedName.replace(' ', '_')]?.let { return it }

    when {
        normalizedName.contains("motor") -> return Icons.Default.TwoWheeler
        normalizedName.contains("masa tenisi") -> return Icons.Default.TableRestaurant
        normalizedName.contains("kosu") -> return Icons.Default.DirectionsRun
        normalizedName.contains("yuruyus") -> return Icons.Default.DirectionsWalk
        normalizedName.contains("futbol") -> return Icons.Default.SportsSoccer
        normalizedName.contains("voleybol") -> return Icons.Default.SportsVolleyball
        normalizedName.contains("basketbol") -> return Icons.Default.SportsBasketball
        normalizedName.contains("tenis") && !normalizedName.contains("masa") -> return Icons.Default.SportsTennis
        normalizedName.contains("sinema") -> return Icons.Default.Movie
        normalizedName.contains("kahve") -> return Icons.Default.LocalCafe
    }

    return null
}

fun resolveCategoryIcon(iconName: String?, categoryName: String? = null): ImageVector {
    val normalizedIcon = iconName?.let(::normalizeIconKey)?.takeIf { it.isNotBlank() }
    if (normalizedIcon != null) {
        categoryIconByKey[normalizedIcon]?.let { return it }
        iconForNormalizedName(normalizeCategoryKey(normalizedIcon))?.let { return it }
    }

    val normalizedName = categoryName?.let(::normalizeCategoryKey)?.takeIf { it.isNotBlank() }
    if (normalizedName != null) {
        iconForNormalizedName(normalizedName)?.let { return it }
    }

    return Icons.Outlined.Event
}
