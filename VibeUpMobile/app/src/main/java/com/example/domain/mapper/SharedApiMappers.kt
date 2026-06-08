package com.example.domain.mapper

import com.aistudio.vibeup.shared.SharedCreateEventRequest
import com.aistudio.vibeup.shared.SharedCreateEventSportDetailsRequest
import com.aistudio.vibeup.shared.SharedCreateReservationRequest
import com.aistudio.vibeup.shared.SharedCreateVenueRequest
import com.aistudio.vibeup.shared.SharedEventFilter
import com.aistudio.vibeup.shared.SharedPagingRequest
import com.aistudio.vibeup.shared.SharedVenueFilter
import com.aistudio.vibeup.shared.SharedVenueOwnerReservationFilter
import com.example.domain.model.Event
import com.example.domain.model.SportDetails
import com.example.domain.model.Venue

fun Event.toSharedCreateEventRequest(categoryId: String): SharedCreateEventRequest = SharedCreateEventRequest(
    categoryId = categoryId,
    clubId = clubId,
    title = title,
    description = description,
    city = city,
    district = district,
    locationName = locationName,
    latitude = latitude,
    longitude = longitude,
    startDate = startDate,
    endDate = endDate,
    maxParticipants = maxParticipants,
    pricePerPerson = pricePerPerson,
    requiresApproval = requiresApproval,
    level = level,
    repeatWeeks = repeatWeeks,
    sportDetails = sportDetails?.toSharedCreateEventSportDetailsRequest()
)

fun SportDetails.toSharedCreateEventSportDetailsRequest(): SharedCreateEventSportDetailsRequest =
    SharedCreateEventSportDetailsRequest(
        matchType = matchType,
        missingPlayerCount = missingPlayerCount,
        skillLevel = skillLevel,
        venueId = venueId
    )

fun Venue.toSharedCreateVenueRequest(): SharedCreateVenueRequest = SharedCreateVenueRequest(
    name = name,
    type = type,
    description = description,
    city = city,
    district = district,
    address = address,
    latitude = latitude,
    longitude = longitude,
    imageUrl = imageUrl.ifBlank { null },
    galleryImageUrls = galleryImageUrls,
    amenities = amenities,
    rules = rules,
    pricePerHour = pricePerHour
)

fun createSharedReservationRequest(
    venueId: String,
    slotId: String,
    eventId: String? = null
): SharedCreateReservationRequest = SharedCreateReservationRequest(
    venueId = venueId,
    slotId = slotId,
    eventId = eventId
)

fun sharedEventFilter(
    page: Int? = null,
    pageSize: Int? = null,
    categoryId: String? = null,
    city: String? = null,
    district: String? = null,
    dateFrom: String? = null,
    dateTo: String? = null,
    onlyAvailable: Boolean? = null,
    search: String? = null,
    level: String? = null,
    latitude: Double? = null,
    longitude: Double? = null,
    radiusKm: Double? = null,
    sortByDistance: Boolean? = null
): SharedEventFilter = SharedEventFilter(
    paging = SharedPagingRequest(page = page, pageSize = pageSize),
    categoryId = categoryId,
    city = city,
    district = district,
    dateFrom = dateFrom,
    dateTo = dateTo,
    onlyAvailable = onlyAvailable,
    search = search,
    level = level,
    latitude = latitude,
    longitude = longitude,
    radiusKm = radiusKm,
    sortByDistance = sortByDistance
)

fun sharedVenueFilter(
    page: Int? = null,
    pageSize: Int? = null,
    city: String? = null,
    district: String? = null,
    type: String? = null,
    search: String? = null,
    latitude: Double? = null,
    longitude: Double? = null,
    radiusKm: Double? = null,
    onlyAvailableToday: Boolean? = null,
    sortByDistance: Boolean? = null
): SharedVenueFilter = SharedVenueFilter(
    paging = SharedPagingRequest(page = page, pageSize = pageSize),
    city = city,
    district = district,
    type = type,
    search = search,
    latitude = latitude,
    longitude = longitude,
    radiusKm = radiusKm,
    onlyAvailableToday = onlyAvailableToday,
    sortByDistance = sortByDistance
)

fun sharedVenueOwnerReservationFilter(
    venueId: String? = null,
    status: String? = null,
    date: String? = null,
    onlyUpcoming: Boolean? = null
): SharedVenueOwnerReservationFilter = SharedVenueOwnerReservationFilter(
    venueId = venueId,
    status = status,
    date = date,
    onlyUpcoming = onlyUpcoming
)
