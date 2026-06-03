package com.example.domain.repository

import com.example.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AppRepository {
    // Session / Auth
    val currentUserState: StateFlow<User?>
    suspend fun hasActiveSession(): Boolean
    suspend fun getRememberMeSettings(): Pair<Boolean, String?>
    suspend fun login(emailOrPhone: String, password: String, rememberMe: Boolean = true): Result<User>
    suspend fun register(firstName: String, lastName: String, email: String, phone: String, password: String, confirmPassword: String, acceptTerms: Boolean): Result<User>
    suspend fun verifyCode(emailOrPhone: String, code: String): Result<User>
    suspend fun resendCode(emailOrPhone: String): Result<Unit>
    suspend fun checkUsername(username: String): Result<Boolean>
    suspend fun updateBasicProfile(username: String, birthDate: String, city: String, district: String?, avatarUrl: String? = null, bio: String? = null): Result<User>
    suspend fun updateOnboardingInterests(interests: List<String>, activityPreferences: List<String> = emptyList()): Result<User>
    suspend fun updateOnboardingPreferences(purposes: List<String>): Result<User>
    suspend fun completeOnboarding(completed: Boolean = true): Result<Unit>
    suspend fun logout(): Result<Unit>
    suspend fun updateProfile(user: User): Result<Unit>
    suspend fun updateAvatar(byteArray: ByteArray, fileName: String): Result<User>
    suspend fun updateCover(byteArray: ByteArray, fileName: String): Result<User>
    suspend fun updatePrivacy(user: User): Result<User>
    suspend fun registerDevice(): Result<Unit>
    suspend fun unregisterDevice(): Result<Unit>

    // Events
    val eventsState: StateFlow<List<Event>>
    val categoriesState: StateFlow<List<EventCategory>>
    suspend fun getEventById(eventId: String): Event?
    suspend fun createEvent(event: Event, motorRideDetail: CreateMotorRideDetail? = null, footActivityDetail: CreateFootActivityDetail? = null): Result<Event>
    suspend fun updateEventCover(eventId: String, byteArray: ByteArray, fileName: String): Result<Event>
    suspend fun joinEvent(eventId: String, userId: String): Result<Event>
    suspend fun approveEventParticipant(eventId: String, participantId: String): Result<Event>
    suspend fun rejectEventParticipant(eventId: String, participantId: String): Result<Event>
    suspend fun performEventQrCheckIn(eventId: String, participantUserId: String): Result<Event>
    suspend fun joinEventWaitlist(eventId: String): Result<Event>
    suspend fun generateEventAiContent(eventId: String, prompt: String, mode: String = "announcement"): Result<String>
    suspend fun leaveEventWaitlist(eventId: String): Result<Event>
    suspend fun searchUsers(query: String, page: Int = 1, pageSize: Int = 20): Result<List<User>>
    suspend fun getUserById(userId: String): Result<User>
    suspend fun getMyProfileDetail(): Result<ProfileDetail>
    suspend fun getProfileDetail(userId: String): Result<ProfileDetail>
    suspend fun getProfileDetailByUsername(username: String): Result<ProfileDetail>
    suspend fun getProfileEvents(userId: String): Result<ProfileEventsSection>
    suspend fun getProfileClubs(userId: String, page: Int = 1, pageSize: Int = 20): Result<List<Club>>
    suspend fun getProfileBadges(userId: String): Result<List<Badge>>
    suspend fun getProfileCompletion(): Result<ProfileCompletionInfo>
    suspend fun deleteAvatar(): Result<User>
    suspend fun deleteCover(): Result<User>
    suspend fun getMyInvitations(): Result<List<EventInvitation>>
    suspend fun getOutgoingInvitations(): Result<List<EventInvitation>>
    suspend fun acceptInvitation(invitationId: String): Result<EventInvitation>
    suspend fun declineInvitation(invitationId: String): Result<EventInvitation>
    suspend fun cancelInvitation(invitationId: String): Result<EventInvitation>
    suspend fun inviteToEvent(eventId: String, invitedUserId: String, message: String?): Result<EventInvitation>
    suspend fun inviteUsersToEvent(eventId: String, userIds: List<String>, message: String?): Result<List<EventInvitation>>
    suspend fun createEventShareLink(eventId: String, message: String? = null): Result<EventShareLink>
    suspend fun getEventAdvancedStats(eventId: String): Result<EventAdvancedStats>

    // Social
    val socialFeedState: StateFlow<List<SocialPost>>
    val socialFeedLoadingState: StateFlow<Boolean>
    val socialFeedHasNextPageState: StateFlow<Boolean>
    val storiesState: StateFlow<List<Story>>
    val storyFeedGroupsState: StateFlow<List<StoryFeedGroup>>
    val activeStoryGroupState: StateFlow<StoryFeedGroup?>
    val clubsState: StateFlow<List<Club>>
    val notificationsState: StateFlow<List<AppNotification>>
    val notificationSummaryState: StateFlow<NotificationSummary>
    val notificationPreferencesState: StateFlow<NotificationPreferences>
    val hasMoreNotificationsState: StateFlow<Boolean>
    suspend fun refreshSocial(): Result<Unit>
    suspend fun loadMoreSocialFeed(): Result<Unit>
    suspend fun getSocialFeed(scope: String, page: Int = 1, pageSize: Int = 20, sort: String = "personalized", category: String? = null, city: String? = null): Result<List<SocialPost>>
    suspend fun getUserPosts(userId: String, page: Int = 1, pageSize: Int = 30): Result<List<SocialPost>>
    suspend fun getPostById(postId: String): Result<SocialPost>
    suspend fun getPostComments(postId: String): Result<List<PostComment>>
    suspend fun getPostLikes(postId: String): Result<List<PostLikeUser>>
    suspend fun commentPost(postId: String, text: String, parentCommentId: String? = null): Result<PostComment>
    suspend fun deletePostComment(postId: String, commentId: String): Result<Unit>
    suspend fun getStoryById(storyId: String): Result<Story>
    suspend fun viewStory(storyId: String): Result<Story>
    suspend fun reactStory(storyId: String, type: String): Result<Story>
    suspend fun replyStory(storyId: String, text: String): Result<Unit>
    suspend fun deleteStory(storyId: String): Result<Unit>
    suspend fun getStoryViewers(storyId: String): Result<List<StoryViewerItem>>
    suspend fun getUserStories(userId: String): Result<List<Story>>
    fun setActiveStoryGroup(group: StoryFeedGroup?)
    suspend fun getFollowRequests(): Result<List<FollowRequest>>
    suspend fun getFollowers(userId: String): Result<List<SocialConnection>>
    suspend fun getFollowing(userId: String): Result<List<SocialConnection>>
    suspend fun acceptFollowRequest(requestId: String): Result<Unit>
    suspend fun rejectFollowRequest(requestId: String): Result<Unit>
    suspend fun getBlockedUsers(): Result<List<User>>
    suspend fun refreshClubs(): Result<Unit>
    suspend fun getClubById(clubId: String): Result<Club>
    suspend fun createClub(name: String, description: String, visibility: String = "Public"): Result<Club>
    suspend fun followClub(clubId: String, followed: Boolean): Result<Club>
    suspend fun setClubFavorite(clubId: String, favorite: Boolean): Result<Club>
    suspend fun getFavorites(): Result<Favorites>
    suspend fun getTrustScore(): Result<TrustScoreSummary>
    suspend fun createTrustScoreAppeal(reason: String): Result<TrustScoreAppeal>
    suspend fun getClubCalendar(clubId: String, year: Int, month: Int): Result<List<ClubCalendarEvent>>
    suspend fun updateClubEventSeries(clubId: String, recurrenceGroupId: String, title: String): Result<List<ClubCalendarEvent>>
    suspend fun cancelClubEventSeries(clubId: String, recurrenceGroupId: String): Result<Unit>
    suspend fun requestClubMembership(clubId: String, message: String? = null): Result<Club>
    suspend fun getClubJoinRequests(clubId: String): Result<List<ClubJoinRequest>>
    suspend fun approveClubJoinRequest(clubId: String, requestId: String): Result<Club>
    suspend fun rejectClubJoinRequest(clubId: String, requestId: String): Result<Club>
    suspend fun updateClubMemberRole(clubId: String, userId: String, role: String, canManageMembers: Boolean? = null, canManageEvents: Boolean? = null, canSendAnnouncements: Boolean? = null, canViewAnalytics: Boolean? = null): Result<Club>
    suspend fun removeClubMember(clubId: String, userId: String): Result<Club>
    suspend fun sendClubEventReminder(clubId: String, eventId: String, message: String? = null): Result<Int>
    suspend fun getConnectionSuggestions(): Result<List<ConnectionSuggestion>>
    suspend fun getPostEventConnections(): Result<List<ConnectionSuggestion>>
    suspend fun createClubPoll(clubId: String, question: String, options: List<String>): Result<ClubPoll>
    suspend fun voteClubPoll(clubId: String, pollId: String, optionId: String): Result<ClubPoll>
    suspend fun addClubAlbumItem(clubId: String, media: SocialMediaUpload, caption: String): Result<ClubAlbumItem>
    suspend fun refreshNotifications(category: String? = null, unreadOnly: Boolean? = null): Result<Unit>
    suspend fun loadMoreNotifications(): Result<Unit>
    suspend fun refreshNotificationSummary(): Result<Unit>
    suspend fun markNotificationAsRead(notificationId: String): Result<Unit>
    suspend fun markAllNotificationsAsRead(category: String? = null): Result<Unit>
    suspend fun deleteNotification(notificationId: String): Result<Unit>
    suspend fun deleteAllNotifications(category: String? = null): Result<Unit>
    suspend fun refreshNotificationPreferences(): Result<Unit>
    suspend fun updateNotificationPreferences(preferences: NotificationPreferences): Result<Unit>
    suspend fun updateNotificationTypeMute(type: String, isMuted: Boolean): Result<Unit>
    suspend fun createComplaint(targetType: String, targetId: String, reason: String, description: String): Result<Complaint>
    suspend fun uploadSocialMedia(byteArray: ByteArray, fileName: String, contentType: String): Result<SocialMediaUpload>
    suspend fun createPost(text: String, visibility: String = "Public", media: List<SocialMediaUpload> = emptyList()): Result<SocialPost>
    suspend fun updatePost(postId: String, text: String, visibility: String): Result<SocialPost>
    suspend fun deletePost(postId: String): Result<Unit>
    suspend fun createStory(text: String, visibility: String = "Public", media: SocialMediaUpload? = null): Result<Story>
    suspend fun likePost(postId: String, liked: Boolean): Result<SocialPost>
    suspend fun savePost(postId: String, saved: Boolean): Result<SocialPost>
    suspend fun followUser(userId: String): Result<Unit>
    suspend fun unfollowUser(userId: String): Result<Unit>
    suspend fun cancelFollowRequest(userId: String): Result<Unit>
    suspend fun blockUser(userId: String, reason: String? = null): Result<Unit>
    suspend fun unblockUser(userId: String): Result<Unit>
    suspend fun getOrCreateDirectChat(userId: String): Result<ChatRoomDetail>
    suspend fun getMyBadges(): Result<List<Badge>>
    suspend fun getMyGamificationSummary(): Result<GamificationSummary>
    suspend fun markBadgeSeen(badgeId: String): Result<Unit>

    // Teams
    val teamsState: StateFlow<List<Team>>
    suspend fun getTeamById(teamId: String): Team?
    suspend fun createTeam(team: Team): Result<Team>
    suspend fun joinTeam(teamId: String, userId: String): Result<Team>
    suspend fun challengeTeam(teamId: String, text: String): Result<Unit>

    // Venues & Reservations
    val venuesState: StateFlow<List<Venue>>
    val reservationsState: StateFlow<List<Reservation>>
    suspend fun getVenueById(venueId: String): Venue?
    suspend fun setVenueFavorite(venueId: String, favorite: Boolean): Result<Venue>
    suspend fun getVenueAvailability(venueId: String, date: String): Result<List<VenueSlot>>
    suspend fun createVenue(venue: Venue, proofBytes: ByteArray?, proofFileName: String?, proofDocumentType: String? = null, proofExpiresAt: String? = null): Result<Venue>
    suspend fun uploadVenueOwnershipProof(venueId: String, proofBytes: ByteArray, proofFileName: String, documentType: String? = null, expiresAt: String? = null): Result<Venue>
    suspend fun downloadVenueOwnershipProof(venueId: String): Result<ByteArray>
    suspend fun getAdminVenues(status: String? = null): Result<List<Venue>>
    suspend fun approveAdminVenue(venueId: String): Result<Unit>
    suspend fun rejectAdminVenue(venueId: String, reason: String): Result<Unit>
    suspend fun createReservation(
        venueId: String,
        slotId: String,
        eventId: String? = null
    ): Result<Reservation>
    suspend fun getReservationDetail(reservationId: String): Result<ReservationDetail>
    suspend fun cancelReservation(reservationId: String): Result<Reservation>
    suspend fun getVenueOwnerDashboard(): Result<VenueOwnerDashboard>
    suspend fun getVenueOwnerReservations(
        venueId: String? = null,
        status: String? = null,
        date: String? = null,
        onlyUpcoming: Boolean? = null
    ): Result<List<VenueOwnerReservationOperation>>
    suspend fun getVenueOwnerCalendar(year: Int, month: Int): Result<List<VenueOwnerCalendarDay>>
    suspend fun getVenueOwnerSlots(venueId: String, date: String? = null): Result<List<VenueSlot>>
    suspend fun createVenueOwnerSlot(venueId: String, startTimeIso: String, endTimeIso: String, price: Double): Result<List<VenueSlot>>
    suspend fun createVenueOwnerSlotSchedule(venueId: String, date: String, opensAt: String, closesAt: String, price: Double, weekendMultiplier: Double = 1.0, eveningMultiplier: Double = 1.0, eveningStartsAt: String? = null): Result<List<VenueSlot>>
    suspend fun copyVenueOwnerSlotSchedule(venueId: String, sourceWeekStart: String, targetWeekStart: String): Result<List<VenueSlot>>
    suspend fun setVenueOwnerSlotAvailability(slotId: String, isAvailable: Boolean): Result<List<VenueSlot>>
    suspend fun cancelVenueOwnerReservation(reservationId: String, reason: String?): Result<Reservation>
    suspend fun collectVenueOwnerRemainingPayment(reservationId: String): Result<Reservation>
    suspend fun completeVenueOwnerReservation(reservationId: String): Result<Reservation>
    suspend fun markVenueOwnerReservationNoShow(reservationId: String, note: String?): Result<Reservation>
    suspend fun manualRefundVenueOwnerReservation(reservationId: String, amount: Double, reason: String?): Result<Reservation>
    suspend fun checkInVenueOwnerReservation(reservationId: String, entryCode: String): Result<Reservation>
    suspend fun refreshNearby(latitude: Double, longitude: Double, radiusKm: Double = 20.0): Result<Unit>

    suspend fun refresh(): Result<Unit>

    // Reviews
    suspend fun getVenueReviews(venueId: String): NetworkResult<List<Review>>
    suspend fun createReview(reviewedUserId: String?, venueId: String?, eventId: String?, reservationId: String? = null, rating: Int, comment: String): NetworkResult<Review>

    suspend fun getPremiumSummary(): Result<PremiumSummary>
    suspend fun getRouteEventAccess(): Result<RouteEventAccess>
    suspend fun getClubPremiumSummary(clubId: String): Result<com.example.domain.model.ClubPremiumSummary>
    suspend fun mockSubscribe(planCode: String): Result<Unit>
    suspend fun startTrPosPremiumPayment(planCode:String,billingPeriod:String,cardHolder:String,cardNumber:String,expMonth:String,expYear:String,cv2:String):Result<String>
    suspend fun getEventOrganizerPremium(eventId: String): Result<EventOrganizerPremiumCapabilities>
    val lastPaywall: PaywallInfo?

    // Motor ride
    suspend fun getMotorRideDetail(eventId: String): Result<MotorRideDetail>
    suspend fun joinMotorRideProfile(eventId: String, request: JoinMotorRideRequest): Result<MotorRideParticipantProfile>
    suspend fun startMotorRideBriefing(eventId: String): Result<Unit>
    suspend fun startMotorRide(eventId: String): Result<Unit>
    suspend fun completeMotorRide(eventId: String, force: Boolean = false): Result<Unit>
    suspend fun sendMotorRideLocationPing(eventId: String, latitude: Double, longitude: Double, speedKmh: Double?, accuracyMeters: Double?): Result<Unit>
    suspend fun sendMotorRideGeofenceEvent(eventId: String, eventType: String, restStopId: String?, latitude: Double, longitude: Double): Result<Unit>
    suspend fun getMotorRideLiveStatus(eventId: String): Result<LiveStatus>
    suspend fun getMotorRideCompletionSummary(eventId: String): Result<CompletionSummary>

    // Foot activity (walk/run)
    suspend fun getFootActivityDetail(eventId: String): Result<FootActivityDetail>
    suspend fun joinFootActivityProfile(eventId: String, request: JoinFootActivityRequest): Result<FootActivityParticipantProfile>
    suspend fun startFootActivityBriefing(eventId: String): Result<Unit>
    suspend fun startFootActivity(eventId: String): Result<Unit>
    suspend fun completeFootActivity(eventId: String, force: Boolean = false): Result<Unit>
    suspend fun sendFootActivityLocationPing(eventId: String, latitude: Double, longitude: Double, speedKmh: Double?, accuracyMeters: Double?): Result<Unit>
    suspend fun sendFootActivityGeofenceEvent(eventId: String, eventType: String, restStopId: String?, latitude: Double, longitude: Double): Result<Unit>
    suspend fun getFootActivityLiveStatus(eventId: String): Result<FootActivityLiveStatus>
    suspend fun getFootActivityCompletionSummary(eventId: String): Result<CompletionSummary>
}
