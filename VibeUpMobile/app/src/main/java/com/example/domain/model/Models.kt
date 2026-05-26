package com.example.domain.model

data class User(
    val id: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val avatarUrl: String,
    val trustScore: Int, // e.g., 98/100
    val rating: Double,  // e.g., 4.9
    val joinedEventCount: Int,
    val createdEventCount: Int,
    val role: String = "User"
)

data class SportDetails(
    val matchType: String, // e.g., "5v5", "6v6", "7v7", "8v8"
    val missingPlayerCount: Int,
    val skillLevel: String, // "Başlangıç", "Orta", "İyi", "Rekabetçi"
    val venueId: String? = null
)

data class EventParticipantSummary(
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val status: String,
    val joinedAt: String
)

data class Event(
    val id: String,
    val title: String,
    val description: String,
    val category: String, // "Futbol", "Voleybol", "Tenis", "Masa Tenisi", "Sinema", "Kahve", "Date", "Yürüyüş"
    val organizerId: String,
    val organizerName: String,
    val organizerRating: Double,
    val city: String,
    val district: String,
    val locationName: String,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val startDate: String, // e.g., "2026-05-22 19:30"
    val endDate: String,
    val maxParticipants: Int,
    val currentParticipants: Int,
    val pricePerPerson: Double,
    val requiresApproval: Boolean,
    val level: String, // e.g., "Her Seviye", "Orta", "İleri"
    val status: String, // "Açık", "Dolu", "İptal"
    val sportDetails: SportDetails? = null,
    val participants: List<EventParticipantSummary> = emptyList(),
    val participantIds: List<String> = emptyList(), // User tracking
    val waitlistCount: Int = 0,
    val isInWaitlistByCurrentUser: Boolean = false,
    val distanceKm: Double? = null,
    val imageUrl: String = ""
)

data class TeamMemberSummary(
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val role: String,
    val joinedAt: String
)

data class Team(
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
    val members: List<TeamMemberSummary> = emptyList(),
    val memberIds: List<String> = emptyList()
)

data class VenueSlot(
    val id: String,
    val startTime: String, // "18:00"
    val endTime: String,   // "19:00"
    val isAvailable: Boolean,
    val price: Double,
    val isReserved: Boolean = false
)

data class Venue(
    val id: String,
    val name: String,
    val type: String, // "Halı Saha", "Tenis Kortu", "Spor Salonu", "Sosyal Mekan"
    val description: String,
    val city: String,
    val district: String,
    val address: String,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val imageUrl: String,
    val rating: Double,
    val pricePerHour: Double,
    val hasAvailableSlotToday: Boolean = false,
    val availableSlots: List<VenueSlot>,
    val distanceKm: Double? = null
)

data class Reservation(
    val id: String,
    val venueId: String,
    val venueName: String,
    val eventId: String? = null,
    val userId: String,
    val startTime: String,
    val endTime: String,
    val date: String, // e.g., "2026-05-22"
    val totalAmount: Double,
    val depositAmount: Double,
    val status: String, // "Onaylandı", "Tamamlandı", "İptal"
    val paymentStatus: String // "Kapora Ödendi", "Tamamı Ödendi"
)

data class ChatRoom(
    val id: String,
    val type: String, // "Event", "Team"
    val title: String,
    val eventId: String? = null,
    val teamId: String? = null,
    val reservationId: String? = null,
    val lastMessageText: String? = null,
    val lastMessageAt: String? = null,
    val unreadCount: Int = 0,
    val isMuted: Boolean = false,
    val isReadOnly: Boolean = false,
    val isActive: Boolean = true
)

data class ChatRoomDetail(
    val id: String,
    val type: String,
    val title: String,
    val eventId: String? = null,
    val teamId: String? = null,
    val reservationId: String? = null,
    val isActive: Boolean = true,
    val isReadOnly: Boolean = false,
    val canSendMessage: Boolean = true,
    val canManageRoom: Boolean = false,
    val currentUserRole: String? = null,
    val members: List<ChatMember> = emptyList(),
    val lastMessageText: String? = null,
    val lastMessageAt: String? = null,
    val unreadCount: Int = 0,
    val currentUserLastReadMessageId: String? = null,
    val pinnedMessage: ChatMessage? = null
)

data class ChatMember(
    val id: String,
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val role: String,
    val joinedAt: String,
    val leftAt: String? = null,
    val canSendMessage: Boolean = true,
    val isCurrentUser: Boolean = false,
    val isActiveMember: Boolean = true,
    val canBeModeratedByCurrentUser: Boolean = false
)

data class ChatMessage(
    val id: String,
    val chatRoomId: String,
    val senderUserId: String?,
    val senderFullName: String,
    val senderAvatarUrl: String? = null,
    val type: String, // "Text", "System", "Announcement"
    val text: String,
    val attachmentUrl: String? = null,
    val replyToMessageId: String? = null,
    val replyToMessagePreview: String? = null,
    val isMine: Boolean = false,
    val isDeleted: Boolean = false,
    val isPinned: Boolean = false,
    val isEdited: Boolean = false,
    val editedAt: String? = null,
    val readByCount: Int = 0,
    val isSeenByOthers: Boolean = false,
    val readByUserNames: List<String> = emptyList(),
    val createdAt: String
)

data class PendingChatAttachmentUpload(
    val id: String,
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
    val caption: String? = null,
    val replyToMessageId: String? = null,
    val progress: Float = 0f,
    val isFailed: Boolean = false,
    val failureMessage: String? = null
)

data class ChatModerationReport(
    val id: String,
    val chatRoomId: String,
    val chatMessageId: String? = null,
    val reportedUserId: String? = null,
    val reportedUserName: String? = null,
    val reason: String,
    val description: String,
    val status: String,
    val createdAt: String
)

data class EventInvitation(
    val id: String,
    val eventId: String,
    val eventTitle: String,
    val invitedUserId: String,
    val invitedUserName: String,
    val invitedByUserId: String,
    val invitedByUserName: String,
    val message: String?,
    val status: String,
    val createdAt: String
)

data class VenueOwnerDashboard(
    val venueCount: Int,
    val activeSlotCount: Int,
    val todayReservationCount: Int,
    val upcomingReservationCount: Int,
    val confirmedReservationCount: Int,
    val pendingPaymentCount: Int,
    val cancelledReservationCount: Int,
    val monthlyRevenueEstimate: Double,
    val averageOccupancyRate: Double,
    val topVenue: VenueOwnerTopVenue? = null,
    val revenueTrend: List<VenueOwnerRevenuePoint> = emptyList(),
    val statusBreakdown: List<VenueOwnerStatusBreakdown> = emptyList(),
    val venues: List<VenueOwnerVenue> = emptyList(),
    val recentReservations: List<VenueOwnerReservation> = emptyList()
)

data class VenueOwnerVenue(
    val id: String,
    val name: String,
    val type: String,
    val isActive: Boolean,
    val totalSlots: Int,
    val reservedSlots: Int,
    val pricePerHour: Double,
    val occupancyRate: Double,
    val upcomingReservationCount: Int,
    val todayRevenue: Double
)

data class VenueOwnerReservation(
    val id: String,
    val venueId: String,
    val venueName: String,
    val startTime: String,
    val endTime: String,
    val totalAmount: Double,
    val status: String,
    val paymentStatus: String
)

data class VenueOwnerRevenuePoint(
    val label: String,
    val revenue: Double
)

data class VenueOwnerStatusBreakdown(
    val status: String,
    val count: Int
)

data class VenueOwnerTopVenue(
    val venueId: String,
    val venueName: String,
    val revenue: Double,
    val reservationCount: Int
)

data class VenueOwnerReservationOperation(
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
    val isFullyPaid: Boolean,
    val refundAmount: Double,
    val operationHint: String
)

data class VenueOwnerCalendarDay(
    val date: String,
    val reservationCount: Int,
    val confirmedCount: Int,
    val pendingPaymentCount: Int,
    val revenue: Double
)

data class Review(
    val id: String,
    val reviewerUserId: String,
    val reviewedUserId: String?,
    val venueId: String?,
    val eventId: String?,
    val rating: Int,
    val comment: String,
    val reviewerUser: UserSummary,
    val createdAt: String
)

data class UserSummary(
    val id: String,
    val fullName: String,
    val avatarUrl: String?
)
