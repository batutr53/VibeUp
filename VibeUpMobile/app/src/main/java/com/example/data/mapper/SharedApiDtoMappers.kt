package com.example.data.mapper

import com.aistudio.vibeup.shared.SharedCreateEventRequest
import com.aistudio.vibeup.shared.SharedCreateEventSportDetailsRequest
import com.aistudio.vibeup.shared.SharedCreateReservationRequest
import com.aistudio.vibeup.shared.SharedCreateVenueRequest
import com.aistudio.vibeup.shared.SharedEventFilter
import com.aistudio.vibeup.shared.SharedVenueFilter
import com.aistudio.vibeup.shared.SharedVenueOwnerReservationFilter
import com.example.data.api.CreateEventRequestDto
import com.example.data.api.CreateEventSportDetailsRequestDto
import com.example.data.api.CreateReservationRequestDto
import com.example.data.api.CreateVenueRequestDto

data class RetrofitEventQuery(
    val page: Int? = null,
    val pageSize: Int? = null,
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
)

data class RetrofitVenueQuery(
    val page: Int? = null,
    val pageSize: Int? = null,
    val type: String? = null,
    val city: String? = null,
    val district: String? = null,
    val hasAvailableSlot: Boolean? = null,
    val search: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusKm: Double? = null,
    val sortByDistance: Boolean? = null
)

data class RetrofitVenueOwnerReservationQuery(
    val venueId: String? = null,
    val status: String? = null,
    val date: String? = null,
    val onlyUpcoming: Boolean? = null
)

fun SharedEventFilter.toRetrofitQuery(): RetrofitEventQuery = RetrofitEventQuery(
    page = paging.page,
    pageSize = paging.pageSize,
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

fun SharedVenueFilter.toRetrofitQuery(): RetrofitVenueQuery = RetrofitVenueQuery(
    page = paging.page,
    pageSize = paging.pageSize,
    type = type,
    city = city,
    district = district,
    hasAvailableSlot = onlyAvailableToday,
    search = search,
    latitude = latitude,
    longitude = longitude,
    radiusKm = radiusKm,
    sortByDistance = sortByDistance
)

fun SharedVenueOwnerReservationFilter.toRetrofitQuery(): RetrofitVenueOwnerReservationQuery =
    RetrofitVenueOwnerReservationQuery(
        venueId = venueId,
        status = status,
        date = date,
        onlyUpcoming = onlyUpcoming
    )

fun SharedCreateReservationRequest.toRetrofitDto(): CreateReservationRequestDto =
    CreateReservationRequestDto(
        venueId = venueId,
        slotId = slotId,
        eventId = eventId
    )

fun SharedCreateEventRequest.toRetrofitDto(): CreateEventRequestDto = CreateEventRequestDto(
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
    sportDetails = sportDetails?.toRetrofitDto(),
    motorRideDetails = null,
    footActivityDetails = null
)

fun SharedCreateEventSportDetailsRequest.toRetrofitDto(): CreateEventSportDetailsRequestDto =
    CreateEventSportDetailsRequestDto(
        matchType = matchType,
        missingPlayerCount = missingPlayerCount,
        skillLevel = skillLevel,
        venueId = venueId
    )

fun SharedCreateVenueRequest.toRetrofitDto(): CreateVenueRequestDto = CreateVenueRequestDto(
    name = name,
    type = type,
    description = description,
    city = city,
    district = district,
    address = address,
    latitude = latitude,
    longitude = longitude,
    imageUrl = imageUrl,
    galleryImageUrls = galleryImageUrls,
    amenities = amenities,
    rules = rules,
    pricePerHour = pricePerHour
)
