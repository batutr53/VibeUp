package com.aistudio.vibeup.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VibeUpSharedTest {
    @Test
    fun matchmakingRewardsSameSportAndLocation() {
        val mine = SharedTeam(
            id = "mine",
            name = "Moda 7",
            sportType = "Futbol",
            city = "Istanbul",
            district = "Kadikoy",
            level = "Orta",
            playerCount = 7,
            maxPlayerCount = 10
        )
        val candidate = SharedTeam(
            id = "candidate",
            name = "Rota FC",
            sportType = "Futbol",
            city = "Istanbul",
            district = "Kadikoy",
            level = "Orta",
            playerCount = 8,
            maxPlayerCount = 10
        )

        assertEquals(100, MatchmakingScorer.score(mine, candidate))
    }

    @Test
    fun venueQualityReportsMissingSignals() {
        val venue = SharedVenue(
            id = "venue",
            name = "Yeni Saha",
            isVerified = false,
            hasOwnershipProof = false,
            totalSlots = 0,
            reservedSlots = 0,
            pricePerHour = 0.0,
            occupancyRate = 0.0,
            upcomingReservationCount = 0
        )

        val quality = VenueQualityScorer.score(venue)

        assertEquals("Riskli", quality.label)
        assertTrue(quality.missingSignals.contains("Sahiplik kaniti"))
    }

    @Test
    fun validatorsRejectShortTitleAndAcceptGoodDescription() {
        assertFalse(VibeUpFormValidator.title("A").isValid)
        assertTrue(VibeUpFormValidator.description("Arkadaslarla aksam hali saha etkinligi").isValid)
    }

    @Test
    fun priceValidatorAcceptsFormattedTurkishPrice() {
        assertTrue(VibeUpFormValidator.price("1.250,50 TL").isValid)
        assertFalse(VibeUpFormValidator.price("-1").isValid)
    }

    @Test
    fun adminReviewScorerFlagsMissingProof() {
        val review = SharedAdminVenueReview(
            hasOwnershipProof = false,
            address = "Kadikoy",
            latitude = 41.0,
            longitude = 29.0,
            description = "Eksiksiz saha aciklamasi burada yer alir.",
            pricePerHour = 1000.0
        )

        assertEquals("Yuksek risk: kanit eksik", AdminVenueReviewScorer.riskLabel(review))
    }
}
