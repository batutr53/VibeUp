package com.aistudio.vibeup.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedApiCoreTest {
    @Test
    fun environmentResolvesEndpointWithSortedEncodedQuery() {
        val environment = SharedApiEnvironment(baseUrl = "https://api.vibeup.test/")
        val endpoint = VibeUpApiEndpoints.events(
            SharedEventFilter(
                paging = SharedPagingRequest(page = 2, pageSize = 30),
                city = "Istanbul",
                district = "Kadikoy Moda",
                onlyAvailable = true
            )
        )

        val url = environment.resolve(endpoint)

        assertEquals(SharedHttpMethod.GET, endpoint.method)
        assertTrue(url.startsWith("https://api.vibeup.test/api/events?"))
        assertTrue(url.contains("city=Istanbul"))
        assertTrue(url.contains("district=Kadikoy%20Moda"))
        assertTrue(url.contains("onlyAvailable=true"))
        assertTrue(url.contains("page=2"))
        assertTrue(url.contains("pageSize=30"))
    }

    @Test
    fun reservationEndpointKeepsPostMethodAndApiPrefix() {
        val environment = SharedApiEnvironment(baseUrl = "http://localhost:5023", apiPrefix = "api")
        val endpoint = VibeUpApiEndpoints.createReservation()

        assertEquals(SharedHttpMethod.POST, endpoint.method)
        assertEquals("http://localhost:5023/api/reservations", environment.resolve(endpoint))
    }

    @Test
    fun ownerReservationFilterOmitsNullValues() {
        val endpoint = VibeUpApiEndpoints.venueOwnerReservations(
            SharedVenueOwnerReservationFilter(
                venueId = "venue-1",
                onlyUpcoming = true
            )
        )

        assertEquals("?onlyUpcoming=true&venueId=venue-1", endpoint.queryString)
    }

    @Test
    fun queryEncodingUsesUtf8BytesForTurkishCharacters() {
        val endpoint = VibeUpApiEndpoints.events(
            SharedEventFilter(
                city = "İstanbul",
                district = "Ataşehir Moda"
            )
        )

        assertTrue(endpoint.queryString.contains("city=%C4%B0stanbul"))
        assertTrue(endpoint.queryString.contains("district=Ata%C5%9Fehir%20Moda"))
    }

    @Test
    fun apiCatalogExposesSharedUrlsForMobileClients() {
        val catalog = VibeUpApiCatalog(baseUrl = "http://localhost:5023/")

        val categories = catalog.categories()
        val login = catalog.login()
        val createTeam = catalog.createTeam()
        val createVenue = catalog.createVenue()
        val venueDetail = catalog.venueById("venue-42")
        val myReservations = catalog.myReservations()
        val events = catalog.eventsFiltered(
            search = "hali saha",
            city = "İstanbul",
            district = "Ataşehir",
            page = 1,
            pageSize = 20
        )
        val reservations = catalog.venueOwnerReservations(
            venueId = "venue-1",
            status = "Confirmed",
            date = null,
            onlyUpcoming = true
        )

        assertEquals("http://localhost:5023/healthchecks", catalog.healthchecksUrl())
        assertEquals("GET", categories.method)
        assertEquals("http://localhost:5023/api/categories", categories.url)
        assertEquals("POST", login.method)
        assertEquals("http://localhost:5023/api/auth/login", login.url)
        assertEquals("POST", createTeam.method)
        assertEquals("http://localhost:5023/api/teams", createTeam.url)
        assertEquals("POST", createVenue.method)
        assertEquals("http://localhost:5023/api/venues", createVenue.url)
        assertEquals("GET", venueDetail.method)
        assertEquals("http://localhost:5023/api/venues/venue-42", venueDetail.url)
        assertEquals("GET", myReservations.method)
        assertEquals("http://localhost:5023/api/reservations/my", myReservations.url)
        assertTrue(events.url.startsWith("http://localhost:5023/api/events?"))
        assertTrue(events.url.contains("search=hali%20saha"))
        assertTrue(events.url.contains("city=%C4%B0stanbul"))
        assertTrue(events.url.contains("district=Ata%C5%9Fehir"))
        assertEquals("GET", reservations.method)
        assertTrue(reservations.url.contains("onlyUpcoming=true"))
        assertTrue(reservations.url.contains("status=Confirmed"))
    }
}
