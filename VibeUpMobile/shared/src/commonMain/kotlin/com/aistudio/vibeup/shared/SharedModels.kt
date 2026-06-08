package com.aistudio.vibeup.shared

data class SharedEventCategory(
    val id: String,
    val name: String,
    val slug: String,
    val type: String,
    val iconName: String
)

data class SharedEvent(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val categoryIconName: String? = null,
    val city: String,
    val district: String,
    val locationName: String,
    val startDate: String,
    val endDate: String? = null,
    val organizerUserId: String? = null,
    val organizerName: String,
    val currentParticipants: Int,
    val maxParticipants: Int,
    val pricePerPerson: Double,
    val level: String,
    val requiresApproval: Boolean,
    val status: String,
    val imageUrl: String = "",
    val isJoinedByCurrentUser: Boolean = false,
    val isFavoriteByCurrentUser: Boolean = false,
    val isInWaitlistByCurrentUser: Boolean = false,
    val distanceKm: Double? = null,
    val isBoosted: Boolean = false,
    val boostEndsAt: String? = null
)

data class SharedTeamMember(
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val role: String,
    val joinedAt: String
)

data class SharedTeamDetail(
    val id: String,
    val name: String,
    val sportType: String,
    val city: String,
    val district: String,
    val captainName: String,
    val playerCount: Int,
    val maxPlayerCount: Int,
    val level: String,
    val openPositions: List<String>,
    val logoUrl: String,
    val description: String = "",
    val weeklyMatchDay: String = "",
    val isRecruiting: Boolean = true,
    val members: List<SharedTeamMember> = emptyList(),
    val memberIds: List<String> = emptyList()
)

data class SharedVenueSlot(
    val id: String,
    val startTime: String,
    val endTime: String,
    val isAvailable: Boolean,
    val price: Double,
    val isReserved: Boolean = false,
    val date: String = "",
    val startTimeIso: String = startTime,
    val endTimeIso: String = endTime
)

data class SharedVenueDetail(
    val id: String,
    val name: String,
    val type: String,
    val description: String,
    val city: String,
    val district: String,
    val address: String,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val imageUrl: String,
    val rating: Double,
    val pricePerHour: Double,
    val isFavoriteByCurrentUser: Boolean = false,
    val hasAvailableSlotToday: Boolean = false,
    val availableSlots: List<SharedVenueSlot>,
    val distanceKm: Double? = null,
    val approvalStatus: String = "",
    val isVerified: Boolean = false,
    val hasOwnershipProof: Boolean = false,
    val ownershipProofUrl: String? = null,
    val ownershipProofFileName: String? = null,
    val ownershipProofDocumentType: String? = null,
    val ownershipProofExpiresAt: String? = null,
    val verificationNote: String? = null,
    val galleryImageUrls: List<String> = emptyList(),
    val amenities: List<String> = emptyList(),
    val rules: List<String> = emptyList()
)

data class SharedReservation(
    val id: String,
    val venueId: String,
    val venueName: String,
    val eventId: String? = null,
    val userId: String,
    val startTime: String,
    val endTime: String,
    val date: String,
    val totalAmount: Double,
    val depositAmount: Double,
    val status: String,
    val paymentStatus: String,
    val entryCode: String? = null,
    val checkInQrPayload: String? = null,
    val checkedInAt: String? = null
)

data class SharedReservationPayment(
    val id: String,
    val amount: Double,
    val status: String,
    val provider: String,
    val createdAt: String
)

data class SharedReservationHistory(
    val id: String,
    val reservationId: String,
    val userId: String?,
    val operationType: String,
    val note: String,
    val previousStatus: String?,
    val newStatus: String?,
    val createdAt: String
)

data class SharedReservationDetail(
    val reservation: SharedReservation,
    val remainingAmount: Double,
    val isCustomer: Boolean,
    val isVenueOwner: Boolean,
    val canCancel: Boolean,
    val canCollectRemainingPayment: Boolean,
    val canComplete: Boolean,
    val canMarkNoShow: Boolean,
    val canManualRefund: Boolean,
    val canCheckIn: Boolean,
    val canReview: Boolean,
    val payments: List<SharedReservationPayment> = emptyList(),
    val history: List<SharedReservationHistory> = emptyList()
)

data class SharedOwnerReservationOperation(
    val id: String,
    val venueId: String,
    val venueName: String,
    val customerUserId: String,
    val customerFullName: String,
    val startTime: String,
    val endTime: String,
    val totalAmount: Double,
    val depositAmount: Double,
    val remainingAmount: Double,
    val status: String,
    val paymentStatus: String,
    val isToday: Boolean,
    val isUpcoming: Boolean,
    val canCancel: Boolean,
    val canCollectRemainingPayment: Boolean,
    val canComplete: Boolean,
    val canMarkNoShow: Boolean,
    val canManualRefund: Boolean,
    val isFullyPaid: Boolean,
    val refundAmount: Double,
    val refundedAmount: Double,
    val operationHint: String,
    val latestOperationType: String? = null,
    val latestOperationAt: String? = null,
    val history: List<SharedReservationHistory> = emptyList()
)

data class SharedPremiumPlan(
    val code: String,
    val name: String,
    val description: String? = null,
    val priceMonthly: Double? = null,
    val priceYearly: Double? = null,
    val currency: String = "TRY",
    val highlightedFeatures: List<String> = emptyList()
)

data class SharedPremiumUsageItem(
    val featureCode: String,
    val used: Int,
    val limit: Int?,
    val period: String,
    val remaining: Int?
)

data class SharedCurrentPremiumPlan(
    val code: String,
    val name: String,
    val status: String,
    val startedAt: String,
    val endsAt: String? = null
)

data class SharedPremiumSummary(
    val currentPlan: SharedCurrentPremiumPlan,
    val availablePlans: List<SharedPremiumPlan>,
    val usage: List<SharedPremiumUsageItem>,
    val entitlements: Map<String, String?> = emptyMap()
)
