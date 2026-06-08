package com.aistudio.vibeup.shared

enum class SharedHttpMethod {
    GET,
    POST,
    PUT,
    DELETE
}

data class SharedApiEnvironment(
    val baseUrl: String,
    val apiPrefix: String = "api"
) {
    val normalizedBaseUrl: String = baseUrl.trim().trimEnd('/')

    fun resolve(endpoint: SharedApiEndpoint): String {
        val prefix = apiPrefix.trim('/')
        val path = endpoint.path.trim('/')
        val fullPath = listOf(prefix, path)
            .filter { it.isNotBlank() }
            .joinToString("/")
        return "$normalizedBaseUrl/$fullPath${endpoint.queryString}"
    }
}

data class SharedApiEndpoint(
    val method: SharedHttpMethod,
    val path: String,
    val query: Map<String, String> = emptyMap()
) {
    val queryString: String
        get() = SharedApiQuery.toQueryString(query)
}

data class SharedHttpRequest(
    val method: SharedHttpMethod,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null
)

data class SharedApiEndpointDescriptor(
    val method: String,
    val url: String
)

class VibeUpApiCatalog(
    baseUrl: String,
    apiPrefix: String = "api"
) {
    private val environment = SharedApiEnvironment(baseUrl = baseUrl, apiPrefix = apiPrefix)

    fun healthchecksUrl(): String = "${environment.normalizedBaseUrl}/healthchecks"

    fun categories(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.categories())

    fun login(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.login())

    fun refreshToken(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.refreshToken())

    fun me(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.me())

    fun events(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.events())

    fun eventsFiltered(
        search: String?,
        city: String?,
        district: String?,
        page: Int?,
        pageSize: Int?
    ): SharedApiEndpointDescriptor = descriptor(
        VibeUpApiEndpoints.events(
            SharedEventFilter(
                paging = SharedPagingRequest(page = page, pageSize = pageSize),
                search = search,
                city = city,
                district = district
            )
        )
    )

    fun teams(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.teams())

    fun createTeam(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.createTeam())

    fun venues(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.venues())

    fun venueById(venueId: String): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.venueById(venueId))

    fun venuesFiltered(
        search: String?,
        city: String?,
        district: String?,
        type: String?,
        page: Int?,
        pageSize: Int?
    ): SharedApiEndpointDescriptor = descriptor(
        VibeUpApiEndpoints.venues(
            SharedVenueFilter(
                paging = SharedPagingRequest(page = page, pageSize = pageSize),
                search = search,
                city = city,
                district = district,
                type = type
            )
        )
    )

    fun premiumSummary(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.premiumSummary())

    fun adminVenues(status: String?): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.adminVenues(status))

    fun venueOwnerReservations(
        venueId: String?,
        status: String?,
        date: String?,
        onlyUpcoming: Boolean?
    ): SharedApiEndpointDescriptor = descriptor(
        VibeUpApiEndpoints.venueOwnerReservations(
            SharedVenueOwnerReservationFilter(
                venueId = venueId,
                status = status,
                date = date,
                onlyUpcoming = onlyUpcoming
            )
        )
    )

    fun createEvent(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.createEvent())

    fun createVenue(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.createVenue())

    fun createReservation(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.createReservation())

    fun myReservations(): SharedApiEndpointDescriptor = descriptor(VibeUpApiEndpoints.myReservations())

    private fun descriptor(endpoint: SharedApiEndpoint): SharedApiEndpointDescriptor =
        SharedApiEndpointDescriptor(
            method = endpoint.method.name,
            url = environment.resolve(endpoint)
        )
}

data class SharedApiPage<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
    val totalPages: Int,
    val hasNextPage: Boolean,
    val hasPreviousPage: Boolean = false
)

sealed class SharedApiResult<out T> {
    data class Success<T>(val value: T) : SharedApiResult<T>()
    data class Failure(
        val message: String,
        val errorCode: String? = null,
        val errors: List<String> = emptyList()
    ) : SharedApiResult<Nothing>()

    val isSuccess: Boolean
        get() = this is Success<*>

    inline fun <R> map(transform: (T) -> R): SharedApiResult<R> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> this
    }
}

interface SharedHttpTransport {
    suspend fun send(request: SharedHttpRequest): SharedApiResult<String>
}

object SharedApiQuery {
    fun toQueryString(values: Map<String, String>): String {
        val entries = values
            .filterValues { it.isNotBlank() }
            .toSortedMap()
            .map { (key, value) -> "${encode(key)}=${encode(value)}" }
        return if (entries.isEmpty()) "" else entries.joinToString(separator = "&", prefix = "?")
    }

    fun encode(value: String): String = buildString {
        value.encodeToByteArray().forEach { rawByte ->
            val byte = rawByte.toInt() and 0xFF
            val char = byte.toChar()
            when {
                byte in 0x41..0x5A || byte in 0x61..0x7A || byte in 0x30..0x39 -> append(char)
                char == '-' || char == '_' || char == '.' || char == '~' -> append(char)
                char == ' ' -> append("%20")
                else -> append("%").append(byte.toString(16).uppercase().padStart(2, '0'))
            }
        }
    }
}

object VibeUpApiEndpoints {
    fun login(): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.POST,
        path = "auth/login"
    )

    fun refreshToken(): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.POST,
        path = "auth/refresh-token"
    )

    fun me(): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.GET,
        path = "auth/me"
    )

    fun categories(): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.GET,
        path = "categories"
    )

    fun events(filter: SharedEventFilter = SharedEventFilter()): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.GET,
        path = "events",
        query = filter.toQueryMap()
    )

    fun eventById(eventId: String): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.GET,
        path = "events/$eventId"
    )

    fun createEvent(): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.POST,
        path = "events"
    )

    fun teams(): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.GET,
        path = "teams"
    )

    fun createTeam(): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.POST,
        path = "teams"
    )

    fun venues(filter: SharedVenueFilter = SharedVenueFilter()): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.GET,
        path = "venues",
        query = filter.toQueryMap()
    )

    fun venueById(venueId: String): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.GET,
        path = "venues/$venueId"
    )

    fun createVenue(): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.POST,
        path = "venues"
    )

    fun createReservation(): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.POST,
        path = "reservations"
    )

    fun myReservations(): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.GET,
        path = "reservations/my"
    )

    fun reservationDetail(reservationId: String): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.GET,
        path = "reservations/$reservationId"
    )

    fun premiumSummary(): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.GET,
        path = "premium/me"
    )

    fun adminVenues(status: String? = null): SharedApiEndpoint = SharedApiEndpoint(
        method = SharedHttpMethod.GET,
        path = "admin/venues",
        query = mapOfNotNull("status" to status)
    )

    fun venueOwnerReservations(filter: SharedVenueOwnerReservationFilter = SharedVenueOwnerReservationFilter()): SharedApiEndpoint =
        SharedApiEndpoint(
            method = SharedHttpMethod.GET,
            path = "venue-owner/reservations",
            query = filter.toQueryMap()
        )

    private fun mapOfNotNull(vararg pairs: Pair<String, String?>): Map<String, String> =
        pairs.mapNotNull { (key, value) -> value?.let { key to it } }.toMap()
}
