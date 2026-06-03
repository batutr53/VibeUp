package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Flat social palette: neutral surfaces, blue actions and restrained accents.
 */

// ── Light ──────────────────────────────────────────────────────────────────
val PrimaryLight = Color(0xFF0095F6)            // Social blue - main actions
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFEAF6FF)
val OnPrimaryContainerLight = Color(0xFF0067A8)

val SecondaryLight = Color(0xFF737373)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFF2F3F5)
val OnSecondaryContainerLight = Color(0xFF3A3A3A)

val TertiaryLight = Color(0xFFE1306C)           // Social pink - limited highlights
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFFDECF2)
val OnTertiaryContainerLight = Color(0xFFA0194A)

val BackgroundLight = Color(0xFFFAFAFA)
val OnBackgroundLight = Color(0xFF262626)
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF262626)

val SurfaceVariantLight = Color(0xFFF2F3F5)
val OnSurfaceVariantLight = Color(0xFF737373)
val OutlineLight = Color(0xFFDBDBDB)
val OutlineVariantLight = Color(0xFFEEEEEE)

val ErrorLight = Color(0xFFDC2626)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFDECEC)
val OnErrorContainerLight = Color(0xFFC62828)

val PremiumGoldLight = Color(0xFFD99100)
val PremiumGoldContainerLight = Color(0xFFFFF7E0)

val SocialPink = Color(0xFFE1306C)
val SocialPurple = Color(0xFFC13584)
val SocialOrange = Color(0xFFF77737)

object StatusPalette {
    data class Tone(val background: Color, val foreground: Color)

    val successLight = Tone(Color(0xFFE9F8EF), Color(0xFF168342))
    val warningLight = Tone(Color(0xFFFFF5E3), Color(0xFF9A6100))
    val errorLight = Tone(Color(0xFFFDECEC), Color(0xFFC62828))
    val infoLight = Tone(Color(0xFFEAF6FF), Color(0xFF0067A8))

    val successDark = Tone(Color(0xFF143522), Color(0xFF78D99A))
    val warningDark = Tone(Color(0xFF402E08), Color(0xFFFFC65B))
    val errorDark = Tone(Color(0xFF481919), Color(0xFFFF8A8A))
    val infoDark = Tone(Color(0xFF063D5F), Color(0xFF8CD0FF))
}

// ── Dark ───────────────────────────────────────────────────────────────────
val PrimaryDark = Color(0xFF4CB5F9)
val OnPrimaryDark = Color(0xFF002F4F)
val PrimaryContainerDark = Color(0xFF063D5F)
val OnPrimaryContainerDark = Color(0xFFC7E9FF)

val SecondaryDark = Color(0xFFA8A8A8)
val OnSecondaryDark = Color(0xFF262626)
val SecondaryContainerDark = Color(0xFF262626)
val OnSecondaryContainerDark = Color(0xFFDADADA)

val TertiaryDark = Color(0xFFFF6B9A)
val OnTertiaryDark = Color(0xFF520020)
val TertiaryContainerDark = Color(0xFF641733)
val OnTertiaryContainerDark = Color(0xFFFFD9E4)

val BackgroundDark = Color(0xFF000000)
val OnBackgroundDark = Color(0xFFF5F5F5)
val SurfaceDark = Color(0xFF121212)
val OnSurfaceDark = Color(0xFFF5F5F5)

val SurfaceVariantDark = Color(0xFF262626)
val OnSurfaceVariantDark = Color(0xFFA8A8A8)
val OutlineDark = Color(0xFF363636)
val OutlineVariantDark = Color(0xFF262626)

val ErrorDark = Color(0xFFEF4444)
val OnErrorDark = Color(0xFF18181B)
val ErrorContainerDark = Color(0xFF481919)
val OnErrorContainerDark = Color(0xFFFFD6D6)

val PremiumGoldDark = Color(0xFFFFC44D)
val PremiumGoldContainerDark = Color(0xFF493500)

// ── Category chips - quiet surfaces, motor gets a warm tint ────────────────
object CategoryPalette {
    data class Tone(val chipBackground: Color, val chipForeground: Color)

    fun light(name: String): Tone = when (name.lowercase().trim()) {
        "motor sürüşü", "motor surusu" -> Tone(Color(0xFFFFF3EC), Color(0xFFB5430C))
        else -> Tone(Color(0xFFF2F3F5), Color(0xFF4A4A4A))
    }

    fun dark(name: String): Tone = when (name.lowercase().trim()) {
        "motor sürüşü", "motor surusu" -> Tone(Color(0xFF4B210F), Color(0xFFFFB48A))
        else -> Tone(Color(0xFF262626), Color(0xFFDADADA))
    }
}
