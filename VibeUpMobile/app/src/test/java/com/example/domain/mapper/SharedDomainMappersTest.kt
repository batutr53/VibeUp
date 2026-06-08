package com.example.domain.mapper

import com.example.domain.model.PremiumPlan
import com.example.domain.model.Event
import com.example.domain.model.SportDetails
import com.example.domain.model.Team
import com.example.domain.model.Venue
import com.example.domain.model.VenueOwnerReservationOperation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedDomainMappersTest {
    @Test
    fun teamMapperKeepsMatchmakingFields() {
        val team = Team(
            id = "team-1",
            name = "Moda FC",
            sportType = "Futbol",
            city = "Istanbul",
            district = "Kadikoy",
            captainName = "Batuhan",
            playerCount = 7,
            maxPlayerCount = 10,
            level = "Orta",
            openPositions = listOf("Kaleci"),
            logoUrl = "logo.png"
        )

        val shared = team.toSharedModel()

        assertEquals(team.name, shared.name)
        assertEquals(team.openPositions, shared.openPositions)
        assertTrue(shared.isRecruiting)
    }

    @Test
    fun venueMapperKeepsProofAndSlotSignals() {
        val venue = Venue(
            id = "venue-1",
            name = "Arena",
            type = "Hali Saha",
            description = "Aciklama",
            city = "Istanbul",
            district = "Kadikoy",
            address = "Adres",
            imageUrl = "image.png",
            rating = 4.8,
            pricePerHour = 1200.0,
            availableSlots = emptyList(),
            isVerified = true,
            hasOwnershipProof = true
        )

        val shared = venue.toSharedModel()

        assertEquals(venue.name, shared.name)
        assertEquals(venue.isVerified, shared.isVerified)
        assertEquals(venue.hasOwnershipProof, shared.hasOwnershipProof)
    }

    @Test
    fun premiumPlanMapperKeepsPriceAndFeatures() {
        val plan = PremiumPlan(
            code = "plus",
            name = "Plus",
            priceMonthly = 99.0,
            highlightedFeatures = listOf("QR", "AI")
        )

        val shared = plan.toSharedModel()

        assertEquals("plus", shared.code)
        assertEquals(99.0, shared.priceMonthly)
        assertEquals(listOf("QR", "AI"), shared.highlightedFeatures)
    }

    @Test
    fun ownerReservationOperationMapperKeepsActionSignals() {
        val reservation = VenueOwnerReservationOperation(
            id = "reservation-1",
            venueId = "venue-1",
            venueName = "Arena",
            customerUserId = "user-1",
            customerFullName = "Batuhan",
            startTime = "19:00",
            endTime = "20:00",
            totalAmount = 1000.0,
            depositAmount = 300.0,
            remainingAmount = 700.0,
            status = "Onaylandi",
            paymentStatus = "Kapora Odendi",
            isToday = true,
            isUpcoming = true,
            canCancel = true,
            canCollectRemainingPayment = true,
            canComplete = false,
            canMarkNoShow = false,
            canManualRefund = true,
            isFullyPaid = false,
            refundAmount = 300.0,
            refundedAmount = 0.0,
            operationHint = "Kalan odeme bekliyor."
        )

        val shared = reservation.toSharedModel()

        assertEquals(reservation.id, shared.id)
        assertEquals(reservation.remainingAmount, shared.remainingAmount, 0.0)
        assertTrue(shared.canCollectRemainingPayment)
        assertTrue(shared.canManualRefund)
    }

    @Test
    fun eventCreateRequestMapperKeepsApiContractFields() {
        val event = Event(
            id = "event-1",
            title = "Hali saha",
            description = "Aksam maci",
            category = "Futbol",
            organizerId = "user-1",
            organizerName = "Batuhan",
            organizerRating = 4.7,
            city = "Istanbul",
            district = "Kadikoy",
            locationName = "Moda Arena",
            startDate = "2026-06-08T19:00:00",
            endDate = "2026-06-08T20:00:00",
            maxParticipants = 10,
            currentParticipants = 4,
            pricePerPerson = 150.0,
            requiresApproval = true,
            level = "Orta",
            status = "Acik",
            sportDetails = SportDetails(
                matchType = "5v5",
                missingPlayerCount = 2,
                skillLevel = "Orta",
                venueId = "venue-1"
            )
        )

        val shared = event.toSharedCreateEventRequest(categoryId = "football")

        assertEquals("football", shared.categoryId)
        assertEquals(event.title, shared.title)
        assertEquals(event.repeatWeeks, shared.repeatWeeks)
        assertEquals("venue-1", shared.sportDetails?.venueId)
    }

    @Test
    fun reservationRequestFactoryKeepsOptionalEventId() {
        val request = createSharedReservationRequest(
            venueId = "venue-1",
            slotId = "slot-1",
            eventId = "event-1"
        )

        assertEquals("venue-1", request.venueId)
        assertEquals("slot-1", request.slotId)
        assertEquals("event-1", request.eventId)
    }
}
