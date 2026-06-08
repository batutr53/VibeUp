package com.example.data.mapper

import com.aistudio.vibeup.shared.SharedCreateEventRequest
import com.aistudio.vibeup.shared.SharedCreateEventSportDetailsRequest
import com.aistudio.vibeup.shared.SharedCreateReservationRequest
import com.aistudio.vibeup.shared.SharedEventFilter
import com.aistudio.vibeup.shared.SharedPagingRequest
import com.aistudio.vibeup.shared.SharedVenueFilter
import org.junit.Assert.assertEquals
import org.junit.Test

class SharedApiDtoMappersTest {
    @Test
    fun sharedReservationRequestMapsToRetrofitDto() {
        val dto = SharedCreateReservationRequest(
            venueId = "venue-1",
            slotId = "slot-1",
            eventId = "event-1"
        ).toRetrofitDto()

        assertEquals("venue-1", dto.venueId)
        assertEquals("slot-1", dto.slotId)
        assertEquals("event-1", dto.eventId)
    }

    @Test
    fun sharedEventRequestMapsToRetrofitDto() {
        val dto = SharedCreateEventRequest(
            categoryId = "football",
            title = "Hali saha",
            description = "Aksam maci",
            city = "Istanbul",
            district = "Kadikoy",
            locationName = "Moda Arena",
            latitude = 41.0,
            longitude = 29.0,
            startDate = "2026-06-08T19:00:00",
            endDate = "2026-06-08T20:00:00",
            maxParticipants = 10,
            pricePerPerson = 150.0,
            requiresApproval = true,
            level = "Orta",
            sportDetails = SharedCreateEventSportDetailsRequest(
                matchType = "5v5",
                missingPlayerCount = 2,
                skillLevel = "Orta",
                venueId = "venue-1"
            )
        ).toRetrofitDto()

        assertEquals("football", dto.categoryId)
        assertEquals("Hali saha", dto.title)
        assertEquals("venue-1", dto.sportDetails?.venueId)
        assertEquals(null, dto.motorRideDetails)
        assertEquals(null, dto.footActivityDetails)
    }

    @Test
    fun sharedFiltersMapToRetrofitQueries() {
        val eventQuery = SharedEventFilter(
            paging = SharedPagingRequest(page = 2, pageSize = 20),
            city = "Istanbul",
            onlyAvailable = true
        ).toRetrofitQuery()
        val venueQuery = SharedVenueFilter(
            city = "Istanbul",
            onlyAvailableToday = true
        ).toRetrofitQuery()

        assertEquals(2, eventQuery.page)
        assertEquals(20, eventQuery.pageSize)
        assertEquals(true, eventQuery.onlyAvailable)
        assertEquals(true, venueQuery.hasAvailableSlot)
    }
}
