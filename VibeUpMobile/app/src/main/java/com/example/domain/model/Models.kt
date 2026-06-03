package com.example.domain.model

data class User(
    val id: String,
    val fullName: String,
    val firstName: String = "",
    val lastName: String = "",
    val username: String = "",
    val email: String,
    val phone: String,
    val avatarUrl: String,
    val coverImageUrl: String = "",
    val bio: String = "",
    val birthDate: String = "",
    val city: String = "",
    val district: String = "",
    val gender: String = "",
    val interests: List<String> = emptyList(),
    val activityPreferences: List<String> = emptyList(),
    val purposePreferences: List<String> = emptyList(),
    val socialLinks: Map<String, String> = emptyMap(),
    val isEmailVerified: Boolean = false,
    val isPhoneVerified: Boolean = false,
    val isOnboardingCompleted: Boolean = true,
    val profileCompletionPercent: Int = 100,
    val trustScore: Int, // e.g., 98/100
    val rating: Double,  // e.g., 4.9
    val joinedEventCount: Int,
    val createdEventCount: Int,
    val followerCount: Int = 0,
    val followingCount: Int = 0,
    val friendCount: Int = 0,
    val postCount: Int = 0,
    val storyCount: Int = 0,
    val role: String = "User",
    val profileVisibility: String = "Public",
    val joinedEventsVisibility: String = "Public",
    val createdEventsVisibility: String = "Public",
    val showPastEvents: Boolean = true,
    val showActiveEvents: Boolean = true,
    val messagePermission: String = "Everyone",
    val defaultPostVisibility: String = "Public",
    val defaultStoryVisibility: String = "Public",
    val showMutualEvents: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val showReadReceipts: Boolean = true,
    val relationshipStatus: String = "None",
    val canViewFullProfile: Boolean = true,
    val canViewProfile: Boolean = true,
    val canViewPosts: Boolean = true,
    val canViewStories: Boolean = true,
    val canViewJoinedEvents: Boolean = true,
    val canViewCreatedEvents: Boolean = true,
    val canMessage: Boolean = false,
    val canSendMessage: Boolean = false,
    val isPrivate: Boolean = false,
    val isBlocked: Boolean = false,
    val isBlockedByCurrentUser: Boolean = false,
    val hasBlockedCurrentUser: Boolean = false,
    val mutualFriendsCount: Int = 0,
    val hasActiveStory: Boolean = false,
    val hasUnviewedStory: Boolean = false,
    val activeStoryCount: Int = 0,
    val gamification: GamificationSummary? = null
)

data class ProfilePermissions(
    val canViewProfile: Boolean = true,
    val canViewPosts: Boolean = true,
    val canViewStories: Boolean = true,
    val canViewJoinedEvents: Boolean = true,
    val canViewCreatedEvents: Boolean = true,
    val canViewFollowers: Boolean = true,
    val canViewFollowing: Boolean = true,
    val canViewMutualFriends: Boolean = false,
    val canViewBadges: Boolean = true,
    val canMessage: Boolean = false,
    val canFollow: Boolean = true,
    val canBlock: Boolean = true,
    val canReport: Boolean = true
)

data class ProfileStats(
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val friendsCount: Int = 0,
    val postsCount: Int = 0,
    val storiesCount: Int = 0,
    val joinedEventsCount: Int = 0,
    val createdEventsCount: Int = 0,
    val clubsCount: Int = 0,
    val badgesCount: Int = 0,
    val activeEventsCount: Int = 0,
    val pastEventsCount: Int = 0
)

data class ProfileMutualSummary(
    val friendsCount: Int = 0,
    val eventsCount: Int = 0,
    val clubsCount: Int = 0,
    val friendsPreview: List<ProfileUserMini> = emptyList()
)

data class ProfileUserMini(
    val id: String,
    val username: String = "",
    val fullName: String,
    val profileImageUrl: String? = null
)

data class ProfileCompletionInfo(
    val completionPercent: Int,
    val missingFields: List<String> = emptyList(),
    val nextSuggestion: String? = null
)

data class ProfileDetail(
    val userId: String,
    val username: String = "",
    val fullName: String,
    val profileImageUrl: String = "",
    val coverImageUrl: String = "",
    val bio: String = "",
    val city: String = "",
    val district: String = "",
    val gender: String = "",
    val memberSince: String = "",
    val age: Int? = null,
    val isPrivate: Boolean = false,
    val canViewProfile: Boolean = true,
    val relationshipStatus: String = "None",
    val isFollowing: Boolean = false,
    val isFollower: Boolean = false,
    val isFriend: Boolean = false,
    val hasPendingFollowRequest: Boolean = false,
    val hasIncomingFollowRequest: Boolean = false,
    val isBlockedByCurrentUser: Boolean = false,
    val hasBlockedCurrentUser: Boolean = false,
    val message: String? = null,
    val shareUrl: String? = null,
    val trustScore: Int = 0,
    val trustScoreLabel: String? = null,
    val interests: List<String> = emptyList(),
    val activityPreferences: List<String> = emptyList(),
    val socialLinks: Map<String, String> = emptyMap(),
    val permissions: ProfilePermissions = ProfilePermissions(),
    val stats: ProfileStats = ProfileStats(),
    val gamification: GamificationSummary? = null,
    val mutual: ProfileMutualSummary = ProfileMutualSummary(),
    val profileCompletion: ProfileCompletionInfo? = null
) {
    fun toUser(): User = User(
        id = userId,
        fullName = fullName,
        username = username,
        email = "",
        phone = "",
        avatarUrl = profileImageUrl,
        coverImageUrl = coverImageUrl,
        bio = bio,
        city = city,
        district = district,
        gender = gender,
        interests = interests,
        activityPreferences = activityPreferences,
        socialLinks = socialLinks,
        trustScore = trustScore,
        rating = 0.0,
        joinedEventCount = stats.joinedEventsCount,
        createdEventCount = stats.createdEventsCount,
        followerCount = stats.followersCount,
        followingCount = stats.followingCount,
        friendCount = stats.friendsCount,
        postCount = stats.postsCount,
        storyCount = stats.storiesCount,
        relationshipStatus = relationshipStatus,
        canViewFullProfile = canViewProfile,
        canMessage = permissions.canMessage,
        isBlockedByCurrentUser = isBlockedByCurrentUser,
        hasBlockedCurrentUser = hasBlockedCurrentUser,
        gamification = gamification
    )
}

data class ProfileEventsSection(
    val upcomingJoined: List<Event> = emptyList(),
    val pastJoined: List<Event> = emptyList(),
    val created: List<Event> = emptyList()
)

data class Badge(
    val id: String,
    val code: String,
    val name: String,
    val description: String,
    val category: String,
    val iconUrl: String? = null,
    val color: String? = null,
    val isEarned: Boolean = false,
    val earnedAt: String? = null,
    val isSeen: Boolean = true,
    val isSecret: Boolean = false
)

data class GamificationSummary(
    val userId: String,
    val totalXp: Int,
    val level: Int,
    val levelName: String,
    val currentLevelMinXp: Int,
    val nextLevelXp: Int?,
    val progressToNextLevelPercent: Int,
    val earnedBadgeCount: Int,
    val unseenBadgeCount: Int,
    val featuredBadges: List<Badge> = emptyList()
)

data class SocialPostMedia(
    val id: String,
    val type: String,
    val url: String,
    val thumbnailUrl: String? = null
)

data class SocialMediaUpload(
    val url: String,
    val type: String,
    val thumbnailUrl: String? = null,
    val contentType: String
)

data class SocialPost(
    val id: String,
    val authorUserId: String,
    val authorFullName: String,
    val authorAvatarUrl: String? = null,
    val eventId: String? = null,
    val eventTitle: String? = null,
    val clubId: String? = null,
    val clubName: String? = null,
    val text: String,
    val visibility: String,
    val likeCount: Int,
    val commentCount: Int,
    val shareCount: Int,
    val saveCount: Int,
    val isLikedByCurrentUser: Boolean,
    val isSavedByCurrentUser: Boolean,
    val media: List<SocialPostMedia> = emptyList(),
    val createdAt: String
)

data class PostComment(
    val id: String,
    val postId: String,
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val text: String,
    val parentCommentId: String? = null,
    val createdAt: String
)

data class PostLikeUser(
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val relationshipStatus: String = "None",
    val likedAt: String
)

data class Story(
    val id: String,
    val authorUserId: String,
    val authorFullName: String,
    val authorAvatarUrl: String? = null,
    val authorUsername: String? = null,
    val type: String,
    val text: String,
    val textContent: String = "",
    val caption: String? = null,
    val mediaUrl: String? = null,
    val thumbnailUrl: String? = null,
    val backgroundColor: String? = null,
    val textColor: String? = null,
    val fontStyle: String? = null,
    val visibility: String = "Everyone",
    val viewCount: Int,
    val reactionCount: Int,
    val isViewedByCurrentUser: Boolean,
    val canView: Boolean = true,
    val canReply: Boolean = false,
    val canReact: Boolean = false,
    val canDelete: Boolean = false,
    val createdAt: String,
    val expiresAt: String
)

data class StoryFeedGroup(
    val userId: String,
    val username: String,
    val fullName: String,
    val profileImageUrl: String?,
    val hasUnviewedStory: Boolean,
    val storyCount: Int,
    val stories: List<Story>
)

data class StoryViewerItem(
    val userId: String,
    val fullName: String,
    val username: String?,
    val profileImageUrl: String?,
    val viewedAt: String,
    val reaction: String?
)

data class FollowRequest(
    val id: String,
    val followerUserId: String,
    val followerFullName: String,
    val followerAvatarUrl: String? = null,
    val followingUserId: String,
    val status: String,
    val requestedAt: String
)

data class Club(
    val id: String,
    val ownerUserId: String,
    val name: String,
    val slug: String,
    val description: String,
    val avatarUrl: String? = null,
    val coverImageUrl: String? = null,
    val visibility: String,
    val followerCount: Int,
    val memberCount: Int,
    val chatRoomId: String? = null,
    val isFollowedByCurrentUser: Boolean,
    val isFavoriteByCurrentUser: Boolean = false,
    val isMember: Boolean,
    val hasPendingJoinRequest: Boolean = false,
    val canManageMembers: Boolean = false,
    val canManageEvents: Boolean = false,
    val canSendAnnouncements: Boolean = false,
    val canViewAnalytics: Boolean = false,
    val currentUserMembershipRole: String? = null,
    val operationalStats: ClubOperationalStats? = null,
    val upcomingEvents: List<ClubCalendarEvent> = emptyList(),
    val members: List<ClubMember> = emptyList(),
    val pendingJoinRequests: List<ClubJoinRequest> = emptyList(),
    val polls: List<ClubPoll> = emptyList(),
    val albumPreview: List<ClubAlbumItem> = emptyList()
)

data class ClubPoll(
    val id: String,
    val question: String,
    val closesAt: String? = null,
    val isClosed: Boolean = false,
    val totalVoteCount: Int = 0,
    val selectedOptionId: String? = null,
    val options: List<ClubPollOption> = emptyList()
)

data class ClubPollOption(val id: String, val text: String, val voteCount: Int = 0)

data class ClubAlbumItem(
    val postId: String,
    val mediaId: String,
    val url: String,
    val thumbnailUrl: String? = null,
    val caption: String = "",
    val createdAt: String = ""
)

data class ConnectionSuggestion(
    val userId: String,
    val fullName: String,
    val username: String? = null,
    val avatarUrl: String? = null,
    val mutualFriendCount: Int = 0,
    val sharedEventCount: Int = 0,
    val reason: String = ""
)

data class ClubMember(
    val userId: String,
    val fullName: String,
    val username: String? = null,
    val avatarUrl: String? = null,
    val role: String,
    val canManageMembers: Boolean = false,
    val canManageEvents: Boolean = false,
    val canSendAnnouncements: Boolean = false,
    val canViewAnalytics: Boolean = false,
    val joinedAt: String
)

data class ClubCalendarEvent(
    val id: String,
    val title: String,
    val startDate: String,
    val endDate: String,
    val currentParticipants: Int,
    val maxParticipants: Int,
    val recurrenceGroupId: String? = null,
    val recurrenceIndex: Int = 0
)

data class Favorites(val clubs: List<Club> = emptyList(), val venues: List<Venue> = emptyList())
data class TrustScoreAdjustment(val id: String, val delta: Int, val scoreAfter: Int, val reason: String, val sourceType: String, val createdAt: String)
data class TrustScoreAppeal(val id: String, val reason: String, val status: String, val adminNote: String? = null, val createdAt: String)
data class TrustScoreSummary(val score: Int, val label: String, val adjustments: List<TrustScoreAdjustment> = emptyList(), val appeals: List<TrustScoreAppeal> = emptyList())

data class ClubOperationalStats(
    val pendingJoinRequestCount: Int = 0,
    val moderatorCount: Int = 0,
    val newMemberCountLast30Days: Int = 0,
    val eventCount: Int = 0,
    val upcomingEventCount: Int = 0,
    val totalApprovedParticipantCount: Int = 0,
    val activeWaitlistCount: Int = 0,
    val checkedInParticipantCount: Int = 0
)

data class ClubJoinRequest(
    val id: String,
    val clubId: String,
    val userId: String,
    val fullName: String,
    val username: String? = null,
    val avatarUrl: String? = null,
    val message: String? = null,
    val status: String,
    val requestedAt: String,
    val respondedAt: String? = null
)

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val category: String,
    val data: Map<String, String> = emptyMap(),
    val isRead: Boolean,
    val createdAt: String
)

data class SocialConnection(
    val userId: String,
    val fullName: String,
    val username: String? = null,
    val avatarUrl: String? = null,
    val relationshipStatus: String = "None",
    val canMessage: Boolean = false
)

data class NotificationSummary(
    val unreadCount: Int = 0,
    val unreadByCategory: Map<String, Int> = emptyMap()
)

data class NotificationPreferences(
    val socialEnabled: Boolean = true,
    val chatEnabled: Boolean = true,
    val eventEnabled: Boolean = true,
    val reservationEnabled: Boolean = true,
    val systemEnabled: Boolean = true,
    val premiumEnabled: Boolean = true,
    val eventReminderEnabled: Boolean = true,
    val clubAnnouncementEnabled: Boolean = true,
    val venueReservationEnabled: Boolean = true,
    val mutedTypes: List<String> = emptyList()
)

data class Complaint(
    val id: String,
    val targetType: String,
    val targetUserId: String? = null,
    val eventId: String? = null,
    val venueId: String? = null,
    val postId: String? = null,
    val postCommentId: String? = null,
    val clubId: String? = null,
    val chatRoomId: String? = null,
    val chatMessageId: String? = null,
    val reason: String,
    val description: String,
    val status: String,
    val createdAt: String
)

data class SportDetails(
    val matchType: String, // e.g., "5v5", "6v6", "7v7", "8v8"
    val missingPlayerCount: Int,
    val skillLevel: String, // "Başlangıç", "Orta", "İyi", "Rekabetçi"
    val venueId: String? = null
)

data class RestStop(
    val id: String = "",
    val orderIndex: Int,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val geofenceRadiusMeters: Int = 150,
    val plannedArrivalOffsetMinutes: Int? = null,
    val minStopDurationMinutes: Int = 15,
    val facilities: List<String> = emptyList()
)

data class MotorRideDetail(
    val id: String = "",
    val eventId: String = "",
    val maxRiders: Int,
    val maxTotalPeople: Int,
    val maxPillionPerBike: Int = 1,
    val minGroupSizeToStart: Int = 2,
    val minEngineCc: Int? = null,
    val maxEngineCc: Int? = null,
    val allowedBikeTypes: List<String> = emptyList(),
    val paceLevel: String = "Relaxed",
    val formationRule: String = "SingleFile",
    val requireFullLicense: Boolean = true,
    val requireHelmetIntercom: Boolean = false,
    val safetyBriefingRequired: Boolean = true,
    val rulesMarkdown: String = "",
    val startLatitude: Double,
    val startLongitude: Double,
    val startLabel: String = "",
    val endLatitude: Double,
    val endLongitude: Double,
    val endLabel: String = "",
    val routePolyline: String? = null,
    val totalDistanceKm: Double,
    val estimatedDurationMinutes: Int,
    val sessionStatus: String = "Scheduled",
    val sessionStartedAt: String? = null,
    val sessionCompletedAt: String? = null,
    val restStops: List<RestStop> = emptyList()
)

data class CreateMotorRideDetail(
    val maxRiders: Int,
    val maxTotalPeople: Int,
    val maxPillionPerBike: Int = 1,
    val minGroupSizeToStart: Int = 2,
    val minEngineCc: Int? = null,
    val maxEngineCc: Int? = null,
    val allowedBikeTypes: List<String> = emptyList(),
    val paceLevel: String = "Relaxed",
    val formationRule: String = "SingleFile",
    val requireFullLicense: Boolean = true,
    val requireHelmetIntercom: Boolean = false,
    val safetyBriefingRequired: Boolean = true,
    val rulesMarkdown: String = "",
    val startLatitude: Double,
    val startLongitude: Double,
    val startLabel: String = "",
    val endLatitude: Double,
    val endLongitude: Double,
    val endLabel: String = "",
    val routePolyline: String? = null,
    val totalDistanceKm: Double,
    val estimatedDurationMinutes: Int,
    val restStops: List<RestStop> = emptyList()
)

data class JoinMotorRideRequest(
    val motorcycleBrand: String,
    val motorcycleModel: String,
    val engineCc: Int,
    val bikeType: String,
    val pillionCount: Int = 0,
    val pillionNames: String? = null,
    val experienceYears: Int = 0,
    val hasIntercom: Boolean = false,
    val emergencyContact: String? = null,
    val medicalNotes: String? = null,
    val gearConfirmed: Boolean = false,
    val briefingAcknowledged: Boolean = false
)

data class MotorRideParticipantProfile(
    val id: String,
    val participantId: String,
    val userId: String,
    val fullName: String,
    val motorcycleBrand: String,
    val motorcycleModel: String,
    val engineCc: Int,
    val bikeType: String,
    val pillionCount: Int,
    val pillionNames: String? = null,
    val experienceYears: Int = 0,
    val hasIntercom: Boolean = false,
    val gearConfirmed: Boolean = false,
    val briefingAcknowledged: Boolean = false,
    val lastLatitude: Double? = null,
    val lastLongitude: Double? = null,
    val lastLocationAt: String? = null,
    val currentRestStopId: String? = null,
    val hasReachedEnd: Boolean = false
)

data class MotorRideLiveParticipant(
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val lastLocationAt: String? = null,
    val currentRestStopId: String? = null,
    val currentRestStopName: String? = null,
    val hasReachedEnd: Boolean = false,
    val engineCc: Int = 0,
    val bikeType: String = ""
)

data class LiveStatus(
    val eventId: String,
    val sessionStatus: String,
    val sessionStartedAt: String? = null,
    val approvedRiderCount: Int = 0,
    val atRestStopCount: Int = 0,
    val completedCount: Int = 0,
    val detail: MotorRideDetail,
    val participants: List<MotorRideLiveParticipant> = emptyList()
)

data class UserRideBond(
    val id: String,
    val eventId: String,
    val partnerUserId: String,
    val partnerFullName: String,
    val partnerAvatarUrl: String? = null,
    val bondScore: Int,
    val completedAt: String
)

data class CompletionSummary(
    val eventId: String,
    val eventTitle: String,
    val totalDistanceKm: Double,
    val durationMinutes: Int,
    val earnedBadgeCodes: List<String> = emptyList(),
    val newBonds: List<UserRideBond> = emptyList(),
    val totalXpEarned: Int = 0,
    val mode: String? = null
)

data class FootActivityDetail(
    val id: String = "",
    val eventId: String = "",
    val mode: String = "Walk",
    val maxParticipants: Int,
    val minGroupSizeToStart: Int = 2,
    val paceLevel: String = "Moderate",
    val safetyBriefingRequired: Boolean = true,
    val rulesMarkdown: String = "",
    val startLatitude: Double,
    val startLongitude: Double,
    val startLabel: String = "",
    val endLatitude: Double,
    val endLongitude: Double,
    val endLabel: String = "",
    val routePolyline: String? = null,
    val totalDistanceKm: Double,
    val estimatedDurationMinutes: Int,
    val sessionStatus: String = "Scheduled",
    val sessionStartedAt: String? = null,
    val sessionCompletedAt: String? = null,
    val restStops: List<RestStop> = emptyList()
)

data class CreateFootActivityDetail(
    val mode: String = "Walk",
    val maxParticipants: Int,
    val minGroupSizeToStart: Int = 2,
    val paceLevel: String = "Moderate",
    val safetyBriefingRequired: Boolean = true,
    val rulesMarkdown: String = "",
    val startLatitude: Double,
    val startLongitude: Double,
    val startLabel: String = "",
    val endLatitude: Double,
    val endLongitude: Double,
    val endLabel: String = "",
    val routePolyline: String? = null,
    val totalDistanceKm: Double,
    val estimatedDurationMinutes: Int,
    val restStops: List<RestStop> = emptyList()
)

data class JoinFootActivityRequest(
    val fitnessLevel: String,
    val preferredPace: String,
    val emergencyContact: String? = null,
    val medicalNotes: String? = null,
    val gearConfirmed: Boolean = false,
    val briefingAcknowledged: Boolean = false
)

data class FootActivityParticipantProfile(
    val id: String,
    val participantId: String,
    val userId: String,
    val fullName: String,
    val fitnessLevel: String,
    val preferredPace: String,
    val emergencyContact: String? = null,
    val medicalNotes: String? = null,
    val gearConfirmed: Boolean = false,
    val briefingAcknowledged: Boolean = false,
    val lastLatitude: Double? = null,
    val lastLongitude: Double? = null,
    val lastLocationAt: String? = null,
    val currentRestStopId: String? = null,
    val hasReachedEnd: Boolean = false
)

data class FootActivityLiveParticipant(
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val lastLocationAt: String? = null,
    val currentRestStopId: String? = null,
    val currentRestStopName: String? = null,
    val hasReachedEnd: Boolean = false,
    val fitnessLevel: String = ""
)

data class FootActivityLiveStatus(
    val eventId: String,
    val sessionStatus: String,
    val sessionStartedAt: String? = null,
    val approvedParticipantCount: Int = 0,
    val atRestStopCount: Int = 0,
    val completedCount: Int = 0,
    val detail: FootActivityDetail,
    val participants: List<FootActivityLiveParticipant> = emptyList()
)

data class EventCategory(
    val id: String,
    val name: String,
    val slug: String,
    val type: String,
    val iconName: String
)

data class EventParticipantSummary(
    val id: String = "",
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val status: String,
    val joinedAt: String,
    val checkedInAt: String? = null,
    val isCheckedIn: Boolean = false
)

data class Event(
    val id: String,
    val clubId: String? = null,
    val clubName: String? = null,
    val recurrenceGroupId: String? = null,
    val recurrenceIndex: Int = 0,
    val repeatWeeks: Int = 0,
    val title: String,
    val description: String,
    val category: String, // "Futbol", "Voleybol", "Tenis", "Masa Tenisi", "Sinema", "Kahve", "Date", "Yürüyüş"
    val categoryIconName: String = "",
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
    val motorRideDetail: MotorRideDetail? = null,
    val footActivityDetail: FootActivityDetail? = null,
    val participants: List<EventParticipantSummary> = emptyList(),
    val participantIds: List<String> = emptyList(), // User tracking
    val waitlistCount: Int = 0,
    val isInWaitlistByCurrentUser: Boolean = false,
    val distanceKm: Double? = null,
    val friendsGoing: EventFriendsGoing = EventFriendsGoing(),
    val canInviteFriends: Boolean = false,
    val canShare: Boolean = false,
    val myInviteStatus: String? = null,
    val imageUrl: String = "",
    val isBoosted: Boolean = false,
    val boostEndsAt: String? = null
)

data class EventFriend(
    val id: String,
    val username: String = "",
    val fullName: String,
    val profileImageUrl: String? = null
)

data class EventFriendsGoing(
    val friendsCount: Int = 0,
    val friends: List<EventFriend> = emptyList()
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
    val isReserved: Boolean = false,
    val date: String = "",
    val startTimeIso: String = startTime,
    val endTimeIso: String = endTime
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
    val isFavoriteByCurrentUser: Boolean = false,
    val hasAvailableSlotToday: Boolean = false,
    val availableSlots: List<VenueSlot>,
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
    val paymentStatus: String, // "Kapora Ödendi", "Tamamı Ödendi"
    val entryCode: String? = null,
    val checkInQrPayload: String? = null,
    val checkedInAt: String? = null
)

data class ReservationDetail(
    val reservation: Reservation,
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
    val payments: List<ReservationPayment> = emptyList(),
    val history: List<ReservationHistory> = emptyList()
)

data class ReservationPayment(
    val id: String,
    val amount: Double,
    val status: String,
    val provider: String,
    val createdAt: String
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
    val sharedPostId: String? = null,
    val sharedPostAuthorName: String? = null,
    val sharedPostText: String? = null,
    val sharedPostMediaUrl: String? = null,
    val sharedEventId: String? = null,
    val sharedEventTitle: String? = null,
    val sharedEventLocation: String? = null,
    val sharedEventStartDate: String? = null,
    val sharedStoryId: String? = null,
    val sharedStoryAuthorName: String? = null,
    val sharedStoryText: String? = null,
    val sharedStoryMediaUrl: String? = null,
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
    val eventCoverImageUrl: String? = null,
    val eventStartsAt: String = "",
    val eventCity: String = "",
    val eventDistrict: String = "",
    val invitedUserId: String? = null,
    val invitedUserName: String? = null,
    val invitedUserAvatarUrl: String? = null,
    val invitedByUserId: String,
    val invitedByUserName: String,
    val invitedByUsername: String = "",
    val invitedByAvatarUrl: String? = null,
    val inviteType: String = "InAppUserInvite",
    val message: String?,
    val status: String,
    val shareUrl: String? = null,
    val createdAt: String,
    val expiresAt: String? = null
)

data class EventShareLink(
    val shareUrl: String,
    val deepLink: String,
    val shareText: String,
    val eventId: String,
    val shareToken: String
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
    val todayRevenue: Double,
    val approvalStatus: String = "",
    val isVerified: Boolean = false,
    val hasOwnershipProof: Boolean = false,
    val ownershipProofDocumentType: String? = null,
    val ownershipProofExpiresAt: String? = null,
    val verificationNote: String? = null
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
    val canMarkNoShow: Boolean,
    val canManualRefund: Boolean,
    val isFullyPaid: Boolean,
    val refundAmount: Double,
    val refundedAmount: Double,
    val operationHint: String,
    val latestOperationType: String? = null,
    val latestOperationAt: String? = null,
    val history: List<ReservationHistory> = emptyList()
)

data class ReservationHistory(
    val id: String,
    val reservationId: String,
    val userId: String?,
    val operationType: String,
    val note: String,
    val previousStatus: String?,
    val newStatus: String?,
    val createdAt: String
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

data class PremiumPlan(
    val code: String,
    val name: String,
    val description: String? = null,
    val priceMonthly: Double? = null,
    val priceYearly: Double? = null,
    val currency: String = "TRY",
    val highlightedFeatures: List<String> = emptyList()
)

data class PremiumUsageItem(
    val featureCode: String,
    val used: Int,
    val limit: Int?,
    val period: String,
    val remaining: Int?
)

data class CurrentPremiumPlan(
    val code: String,
    val name: String,
    val status: String,
    val startedAt: String,
    val endsAt: String? = null
)

data class PremiumSummary(
    val currentPlan: CurrentPremiumPlan,
    val availablePlans: List<PremiumPlan>,
    val usage: List<PremiumUsageItem>,
    val entitlements: Map<String, Any?> = emptyMap()
)

data class ClubPremiumSummary(
    val clubId: String,
    val currentPlan: CurrentPremiumPlan?,
    val usage: List<PremiumUsageItem>,
    val entitlements: Map<String, Any?> = emptyMap()
)

data class PaywallInfo(
    val featureCode: String,
    val requiredPlan: String?,
    val currentPlan: String,
    val title: String,
    val description: String,
    val ctaText: String,
    val used: Int? = null,
    val limit: Int? = null,
    val period: String? = null
)

data class RouteEventAccess(
    val canCreateMapRoute: Boolean = false,
    val hasPremiumAccess: Boolean = false,
    val isClubOwner: Boolean = false,
    val isClubMember: Boolean = false,
    val accessSource: String = "none",
    val paywall: PaywallInfo? = null
)

data class EventOrganizerPremiumCapabilities(
    val qrCheckIn: Boolean = false,
    val waitlistManagement: Boolean = false,
    val advancedStats: Boolean = false,
    val participantExport: Boolean = false,
    val noShowAnalysis: Boolean = false,
    val bulkInvite: Boolean = false,
    val bulkAnnouncement: Boolean = false,
    val aiEventAssistant: Boolean = false,
    val eventBoost: Boolean = false,
    val maxParticipantsLimit: Int = 20,
    val monthlyEventCreateLimit: Int = 0,
    val monthlyEventCreateUsed: Int = 0,
    val isBoosted: Boolean = false,
    val boostEndsAt: String? = null,
    val currentPlanCode: String = "free"
)

data class EventAdvancedStats(
    val totalParticipants: Int = 0,
    val approved: Int = 0,
    val pending: Int = 0,
    val rejected: Int = 0,
    val cancelled: Int = 0,
    val checkedIn: Int = 0,
    val noShow: Int = 0,
    val approvalRate: Double = 0.0,
    val checkInRate: Double = 0.0
)
