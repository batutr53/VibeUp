package com.aistudio.vibeup.shared

data class SharedPagingRequest(
    val page: Int? = null,
    val pageSize: Int? = null
)

data class SharedEventFilter(
    val paging: SharedPagingRequest = SharedPagingRequest(),
    val categoryId: String? = null,
    val city: String? = null,
    val district: String? = null,
    val dateFrom: String? = null,
    val dateTo: String? = null,
    val onlyAvailable: Boolean? = null,
    val search: String? = null,
    val level: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusKm: Double? = null,
    val sortByDistance: Boolean? = null
) {
    fun toQueryMap(): Map<String, String> = buildMap {
        putNumber("page", paging.page)
        putNumber("pageSize", paging.pageSize)
        putOptional("categoryId", categoryId)
        putOptional("city", city)
        putOptional("district", district)
        putOptional("dateFrom", dateFrom)
        putOptional("dateTo", dateTo)
        putBoolean("onlyAvailable", onlyAvailable)
        putOptional("search", search)
        putOptional("level", level)
        putNumber("latitude", latitude)
        putNumber("longitude", longitude)
        putNumber("radiusKm", radiusKm)
        putBoolean("sortByDistance", sortByDistance)
    }
}

data class SharedVenueFilter(
    val paging: SharedPagingRequest = SharedPagingRequest(),
    val city: String? = null,
    val district: String? = null,
    val type: String? = null,
    val search: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusKm: Double? = null,
    val onlyAvailableToday: Boolean? = null,
    val sortByDistance: Boolean? = null
) {
    fun toQueryMap(): Map<String, String> = buildMap {
        putNumber("page", paging.page)
        putNumber("pageSize", paging.pageSize)
        putOptional("city", city)
        putOptional("district", district)
        putOptional("type", type)
        putOptional("search", search)
        putNumber("latitude", latitude)
        putNumber("longitude", longitude)
        putNumber("radiusKm", radiusKm)
        putBoolean("onlyAvailableToday", onlyAvailableToday)
        putBoolean("sortByDistance", sortByDistance)
    }
}

data class SharedVenueOwnerReservationFilter(
    val venueId: String? = null,
    val status: String? = null,
    val date: String? = null,
    val onlyUpcoming: Boolean? = null
) {
    fun toQueryMap(): Map<String, String> = buildMap {
        putOptional("venueId", venueId)
        putOptional("status", status)
        putOptional("date", date)
        putBoolean("onlyUpcoming", onlyUpcoming)
    }
}

data class SharedCreateReservationRequest(
    val venueId: String,
    val slotId: String,
    val eventId: String? = null
)

data class SharedCreateEventSportDetailsRequest(
    val matchType: String,
    val missingPlayerCount: Int,
    val skillLevel: String,
    val venueId: String? = null
)

data class SharedCreateEventRequest(
    val categoryId: String,
    val clubId: String? = null,
    val title: String,
    val description: String,
    val city: String,
    val district: String,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val startDate: String,
    val endDate: String,
    val maxParticipants: Int,
    val pricePerPerson: Double,
    val requiresApproval: Boolean,
    val level: String,
    val repeatWeeks: Int = 0,
    val sportDetails: SharedCreateEventSportDetailsRequest? = null
)

data class SharedCreateVenueRequest(
    val name: String,
    val type: String,
    val description: String,
    val city: String,
    val district: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String? = null,
    val galleryImageUrls: List<String> = emptyList(),
    val amenities: List<String> = emptyList(),
    val rules: List<String> = emptyList(),
    val pricePerHour: Double
)

interface SharedEventRepository {
    suspend fun getEvents(filter: SharedEventFilter = SharedEventFilter()): SharedApiResult<SharedApiPage<SharedEvent>>
    suspend fun getEventById(eventId: String): SharedApiResult<SharedEvent>
    suspend fun createEvent(request: SharedCreateEventRequest): SharedApiResult<SharedEvent>
}

interface SharedVenueRepository {
    suspend fun getVenues(filter: SharedVenueFilter = SharedVenueFilter()): SharedApiResult<SharedApiPage<SharedVenueDetail>>
    suspend fun getVenueById(venueId: String): SharedApiResult<SharedVenueDetail>
    suspend fun createVenue(request: SharedCreateVenueRequest): SharedApiResult<SharedVenueDetail>
}

interface SharedReservationRepository {
    suspend fun createReservation(request: SharedCreateReservationRequest): SharedApiResult<SharedReservation>
    suspend fun getReservationDetail(reservationId: String): SharedApiResult<SharedReservationDetail>
    suspend fun getVenueOwnerReservations(filter: SharedVenueOwnerReservationFilter = SharedVenueOwnerReservationFilter()): SharedApiResult<List<SharedOwnerReservationOperation>>
}

interface SharedPremiumRepository {
    suspend fun getPremiumSummary(): SharedApiResult<SharedPremiumSummary>
}

private fun MutableMap<String, String>.putOptional(key: String, value: String?) {
    if (!value.isNullOrBlank()) put(key, value)
}

private fun MutableMap<String, String>.putBoolean(key: String, value: Boolean?) {
    if (value != null) put(key, value.toString())
}

private fun MutableMap<String, String>.putNumber(key: String, value: Number?) {
    if (value != null) put(key, value.toString())
}
