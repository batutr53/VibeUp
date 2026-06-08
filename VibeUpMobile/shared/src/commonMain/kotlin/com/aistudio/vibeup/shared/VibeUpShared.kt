package com.aistudio.vibeup.shared

data class ValidationResult(
    val isValid: Boolean,
    val message: String? = null
)

data class SharedTeam(
    val id: String,
    val name: String,
    val sportType: String,
    val city: String,
    val district: String,
    val level: String,
    val playerCount: Int,
    val maxPlayerCount: Int,
    val openPositions: List<String> = emptyList(),
    val isRecruiting: Boolean = true
)

data class SharedVenue(
    val id: String,
    val name: String,
    val isVerified: Boolean,
    val hasOwnershipProof: Boolean,
    val totalSlots: Int,
    val reservedSlots: Int,
    val pricePerHour: Double,
    val occupancyRate: Double,
    val upcomingReservationCount: Int
)

data class SharedAdminVenueReview(
    val hasOwnershipProof: Boolean,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val description: String,
    val pricePerHour: Double,
    val ownershipProofDocumentType: String? = null,
    val ownershipProofExpiresAt: String? = null
)

data class VenueQualityScore(
    val score: Int,
    val label: String,
    val missingSignals: List<String>,
    val strongSignals: List<String>
)

object VibeUpSharedInfo {
    const val moduleName: String = "VibeUp Shared"
    const val version: String = "0.1.0"
    val targetPlatforms: List<String> = listOf("Android", "iOS")
}

object VibeUpFormValidator {
    fun title(value: String, minimumLength: Int = 3, maximumLength: Int = 80): ValidationResult {
        val normalized = value.trim()
        return when {
            normalized.isEmpty() -> ValidationResult(false, "Baslik zorunludur.")
            normalized.length < minimumLength -> ValidationResult(false, "Baslik en az $minimumLength karakter olmali.")
            normalized.length > maximumLength -> ValidationResult(false, "Baslik en fazla $maximumLength karakter olmali.")
            else -> ValidationResult(true)
        }
    }

    fun description(value: String, minimumLength: Int = 10, maximumLength: Int = 500, required: Boolean = false): ValidationResult {
        val normalized = value.trim()
        return when {
            required && normalized.isEmpty() -> ValidationResult(false, "Aciklama zorunludur.")
            normalized.isNotEmpty() && normalized.length < minimumLength -> ValidationResult(false, "Lutfen en az $minimumLength karakterlik bir aciklama girin.")
            normalized.length > maximumLength -> ValidationResult(false, "Aciklama en fazla $maximumLength karakter olmali.")
            else -> ValidationResult(true)
        }
    }

    fun participantCount(value: String, minimum: Int = 2, maximum: Int = 100): ValidationResult {
        val count = value.trim().toIntOrNull()
        return when {
            value.trim().isEmpty() -> ValidationResult(false, "Kontenjan zorunludur.")
            count == null -> ValidationResult(false, "Sadece tam sayi giriniz.")
            count < minimum || count > maximum -> ValidationResult(false, "Kontenjan $minimum ile $maximum arasinda olmalidir.")
            else -> ValidationResult(true)
        }
    }

    fun price(value: String, maximum: Double = 100000.0): ValidationResult {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return ValidationResult(true)

        val normalized = trimmed
            .replace("TL", "", ignoreCase = true)
            .replace("₺", "")
            .replace(" ", "")
            .replace(".", "")
            .replace(',', '.')
        val price = normalized.toDoubleOrNull()
            ?: return ValidationResult(false, "Gecerli bir sayi degeri girin.")

        return when {
            price < 0.0 -> ValidationResult(false, "Ucret negatif olamaz.")
            price > maximum -> ValidationResult(false, "Maksimum ucret 100.000 TL olabilir.")
            else -> ValidationResult(true)
        }
    }
}

object MatchmakingScorer {
    fun score(myTeam: SharedTeam?, candidate: SharedTeam): Int {
        if (myTeam == null) {
            var joinScore = 35
            if (candidate.isRecruiting) joinScore += 30
            if (candidate.playerCount < candidate.maxPlayerCount) joinScore += 20
            if (candidate.openPositions.isNotEmpty()) joinScore += 15
            return joinScore.coerceIn(0, 100)
        }

        var score = 30
        if (myTeam.sportType.equals(candidate.sportType, ignoreCase = true)) score += 25
        if (myTeam.city.equals(candidate.city, ignoreCase = true)) score += 15
        if (myTeam.district.equals(candidate.district, ignoreCase = true)) score += 15
        if (myTeam.level.equals(candidate.level, ignoreCase = true)) score += 10
        if (candidate.isRecruiting || candidate.playerCount < candidate.maxPlayerCount) score += 10
        return score.coerceIn(0, 100)
    }
}

object VenueQualityScorer {
    fun score(venue: SharedVenue): VenueQualityScore {
        var score = 10
        val missing = mutableListOf<String>()
        val strong = mutableListOf<String>()

        if (venue.hasOwnershipProof) {
            score += 20
            strong += "Kanit hazir"
        } else {
            missing += "Sahiplik kaniti"
        }

        if (venue.isVerified) {
            score += 20
            strong += "Admin onayli"
        } else {
            missing += "Admin onayi"
        }

        if (venue.totalSlots > 0) {
            score += 15
            strong += "Slot takvimi"
        } else {
            missing += "Satisa acik slot"
        }

        if (venue.pricePerHour > 0) {
            score += 10
            strong += "Fiyat net"
        } else {
            missing += "Fiyat bilgisi"
        }

        if (venue.occupancyRate >= 35.0) {
            score += 15
            strong += "Saglikli doluluk"
        } else {
            missing += "Doluluk artirma"
        }

        if (venue.upcomingReservationCount > 0) {
            score += 10
            strong += "Yaklasan rezervasyon"
        } else {
            missing += "Ilk rezervasyon"
        }

        val finalScore = score.coerceIn(0, 100)
        val label = when {
            finalScore >= 85 -> "Guclu"
            finalScore >= 65 -> "Yayina hazir"
            finalScore >= 45 -> "Tamamlanmali"
            else -> "Riskli"
        }

        return VenueQualityScore(
            score = finalScore,
            label = label,
            missingSignals = missing.take(3),
            strongSignals = strong.take(3)
        )
    }
}

object AdminVenueReviewScorer {
    fun score(venue: SharedAdminVenueReview): Int {
        var score = 20
        if (venue.hasOwnershipProof) score += 30
        if (venue.address.isNotBlank()) score += 15
        if (venue.description.length >= 30) score += 10
        if (venue.pricePerHour > 0) score += 10
        if (!venue.ownershipProofDocumentType.isNullOrBlank()) score += 10
        if (!venue.ownershipProofExpiresAt.isNullOrBlank()) score += 5
        return score.coerceIn(0, 100)
    }

    fun riskLabel(venue: SharedAdminVenueReview): String = when {
        !venue.hasOwnershipProof -> "Yuksek risk: kanit eksik"
        venue.address.isBlank() || venue.latitude == 0.0 || venue.longitude == 0.0 -> "Konum kontrolu gerekli"
        venue.description.length < 30 -> "Aciklama zayif"
        venue.pricePerHour <= 0 -> "Fiyat bilgisi eksik"
        venue.ownershipProofDocumentType.isNullOrBlank() -> "Belge turu eksik"
        else -> "Onaya yakin"
    }
}
