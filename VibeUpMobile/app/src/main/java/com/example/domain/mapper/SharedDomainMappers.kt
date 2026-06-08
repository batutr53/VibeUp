package com.example.domain.mapper

import com.aistudio.vibeup.shared.SharedCurrentPremiumPlan
import com.aistudio.vibeup.shared.SharedEvent
import com.aistudio.vibeup.shared.SharedEventCategory
import com.aistudio.vibeup.shared.SharedOwnerReservationOperation
import com.aistudio.vibeup.shared.SharedPremiumPlan
import com.aistudio.vibeup.shared.SharedPremiumSummary
import com.aistudio.vibeup.shared.SharedPremiumUsageItem
import com.aistudio.vibeup.shared.SharedReservation
import com.aistudio.vibeup.shared.SharedReservationDetail
import com.aistudio.vibeup.shared.SharedReservationHistory
import com.aistudio.vibeup.shared.SharedReservationPayment
import com.aistudio.vibeup.shared.SharedTeamDetail
import com.aistudio.vibeup.shared.SharedTeamMember
import com.aistudio.vibeup.shared.SharedVenueDetail
import com.aistudio.vibeup.shared.SharedVenueSlot
import com.example.domain.model.CurrentPremiumPlan
import com.example.domain.model.Event
import com.example.domain.model.EventCategory
import com.example.domain.model.PremiumPlan
import com.example.domain.model.PremiumSummary
import com.example.domain.model.PremiumUsageItem
import com.example.domain.model.Reservation
import com.example.domain.model.ReservationDetail
import com.example.domain.model.ReservationHistory
import com.example.domain.model.ReservationPayment
import com.example.domain.model.Team
import com.example.domain.model.TeamMemberSummary
import com.example.domain.model.Venue
import com.example.domain.model.VenueOwnerReservationOperation
import com.example.domain.model.VenueSlot

fun EventCategory.toSharedModel(): SharedEventCategory = SharedEventCategory(
    id = id,
    name = name,
    slug = slug,
    type = type,
    iconName = iconName
)

fun Event.toSharedModel(): SharedEvent = SharedEvent(
    id = id,
    title = title,
    description = description,
    category = category,
    categoryIconName = categoryIconName,
    city = city,
    district = district,
    locationName = locationName,
    startDate = startDate,
    endDate = endDate,
    organizerUserId = organizerId,
    organizerName = organizerName,
    currentParticipants = currentParticipants,
    maxParticipants = maxParticipants,
    pricePerPerson = pricePerPerson,
    level = level,
    requiresApproval = requiresApproval,
    status = status,
    imageUrl = imageUrl,
    isInWaitlistByCurrentUser = isInWaitlistByCurrentUser,
    distanceKm = distanceKm,
    isBoosted = isBoosted,
    boostEndsAt = boostEndsAt
)

fun TeamMemberSummary.toSharedModel(): SharedTeamMember = SharedTeamMember(
    userId = userId,
    fullName = fullName,
    avatarUrl = avatarUrl,
    role = role,
    joinedAt = joinedAt
)

fun Team.toSharedModel(): SharedTeamDetail = SharedTeamDetail(
    id = id,
    name = name,
    sportType = sportType,
    city = city,
    district = district,
    captainName = captainName,
    playerCount = playerCount,
    maxPlayerCount = maxPlayerCount,
    level = level,
    openPositions = openPositions,
    logoUrl = logoUrl,
    description = description,
    weeklyMatchDay = weeklyMatchDay,
    isRecruiting = isRecruiting,
    members = members.map { it.toSharedModel() },
    memberIds = memberIds
)

fun VenueSlot.toSharedModel(): SharedVenueSlot = SharedVenueSlot(
    id = id,
    startTime = startTime,
    endTime = endTime,
    isAvailable = isAvailable,
    price = price,
    isReserved = isReserved,
    date = date,
    startTimeIso = startTimeIso,
    endTimeIso = endTimeIso
)

fun Venue.toSharedModel(): SharedVenueDetail = SharedVenueDetail(
    id = id,
    name = name,
    type = type,
    description = description,
    city = city,
    district = district,
    address = address,
    latitude = latitude,
    longitude = longitude,
    imageUrl = imageUrl,
    rating = rating,
    pricePerHour = pricePerHour,
    isFavoriteByCurrentUser = isFavoriteByCurrentUser,
    hasAvailableSlotToday = hasAvailableSlotToday,
    availableSlots = availableSlots.map { it.toSharedModel() },
    distanceKm = distanceKm,
    approvalStatus = approvalStatus,
    isVerified = isVerified,
    hasOwnershipProof = hasOwnershipProof,
    ownershipProofUrl = ownershipProofUrl,
    ownershipProofFileName = ownershipProofFileName,
    ownershipProofDocumentType = ownershipProofDocumentType,
    ownershipProofExpiresAt = ownershipProofExpiresAt,
    verificationNote = verificationNote,
    galleryImageUrls = galleryImageUrls,
    amenities = amenities,
    rules = rules
)

fun Reservation.toSharedModel(): SharedReservation = SharedReservation(
    id = id,
    venueId = venueId,
    venueName = venueName,
    eventId = eventId,
    userId = userId,
    startTime = startTime,
    endTime = endTime,
    date = date,
    totalAmount = totalAmount,
    depositAmount = depositAmount,
    status = status,
    paymentStatus = paymentStatus,
    entryCode = entryCode,
    checkInQrPayload = checkInQrPayload,
    checkedInAt = checkedInAt
)

fun ReservationPayment.toSharedModel(): SharedReservationPayment = SharedReservationPayment(
    id = id,
    amount = amount,
    status = status,
    provider = provider,
    createdAt = createdAt
)

fun ReservationHistory.toSharedModel(): SharedReservationHistory = SharedReservationHistory(
    id = id,
    reservationId = reservationId,
    userId = userId,
    operationType = operationType,
    note = note,
    previousStatus = previousStatus,
    newStatus = newStatus,
    createdAt = createdAt
)

fun ReservationDetail.toSharedModel(): SharedReservationDetail = SharedReservationDetail(
    reservation = reservation.toSharedModel(),
    remainingAmount = remainingAmount,
    isCustomer = isCustomer,
    isVenueOwner = isVenueOwner,
    canCancel = canCancel,
    canCollectRemainingPayment = canCollectRemainingPayment,
    canComplete = canComplete,
    canMarkNoShow = canMarkNoShow,
    canManualRefund = canManualRefund,
    canCheckIn = canCheckIn,
    canReview = canReview,
    payments = payments.map { it.toSharedModel() },
    history = history.map { it.toSharedModel() }
)

fun VenueOwnerReservationOperation.toSharedModel(): SharedOwnerReservationOperation = SharedOwnerReservationOperation(
    id = id,
    venueId = venueId,
    venueName = venueName,
    customerUserId = customerUserId,
    customerFullName = customerFullName,
    startTime = startTime,
    endTime = endTime,
    totalAmount = totalAmount,
    depositAmount = depositAmount,
    remainingAmount = remainingAmount,
    status = status,
    paymentStatus = paymentStatus,
    isToday = isToday,
    isUpcoming = isUpcoming,
    canCancel = canCancel,
    canCollectRemainingPayment = canCollectRemainingPayment,
    canComplete = canComplete,
    canMarkNoShow = canMarkNoShow,
    canManualRefund = canManualRefund,
    isFullyPaid = isFullyPaid,
    refundAmount = refundAmount,
    refundedAmount = refundedAmount,
    operationHint = operationHint,
    latestOperationType = latestOperationType,
    latestOperationAt = latestOperationAt,
    history = history.map { it.toSharedModel() }
)

fun PremiumPlan.toSharedModel(): SharedPremiumPlan = SharedPremiumPlan(
    code = code,
    name = name,
    description = description,
    priceMonthly = priceMonthly,
    priceYearly = priceYearly,
    currency = currency,
    highlightedFeatures = highlightedFeatures
)

fun PremiumUsageItem.toSharedModel(): SharedPremiumUsageItem = SharedPremiumUsageItem(
    featureCode = featureCode,
    used = used,
    limit = limit,
    period = period,
    remaining = remaining
)

fun CurrentPremiumPlan.toSharedModel(): SharedCurrentPremiumPlan = SharedCurrentPremiumPlan(
    code = code,
    name = name,
    status = status,
    startedAt = startedAt,
    endsAt = endsAt
)

fun PremiumSummary.toSharedModel(): SharedPremiumSummary = SharedPremiumSummary(
    currentPlan = currentPlan.toSharedModel(),
    availablePlans = availablePlans.map { it.toSharedModel() },
    usage = usage.map { it.toSharedModel() },
    entitlements = entitlements.mapValues { (_, value) -> value?.toString() }
)
