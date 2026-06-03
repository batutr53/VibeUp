package com.example.data.api

import com.example.domain.model.Event
import com.example.domain.model.EventAdvancedStats
import com.example.domain.model.EventCategory
import com.example.domain.model.Club
import com.example.domain.model.ClubJoinRequest
import com.example.domain.model.ClubMember
import com.example.domain.model.AppNotification
import com.example.domain.model.Badge
import com.example.domain.model.Complaint
import com.example.domain.model.EventParticipantSummary
import com.example.domain.model.EventInvitation
import com.example.domain.model.EventFriend
import com.example.domain.model.EventFriendsGoing
import com.example.domain.model.EventShareLink
import com.example.domain.model.FollowRequest
import com.example.domain.model.GamificationSummary
import com.example.domain.model.PostComment
import com.example.domain.model.PostLikeUser
import com.example.domain.model.ProfileCompletionInfo
import com.example.domain.model.ProfileDetail
import com.example.domain.model.ProfileEventsSection
import com.example.domain.model.ProfileMutualSummary
import com.example.domain.model.ProfilePermissions
import com.example.domain.model.ProfileStats
import com.example.domain.model.ProfileUserMini
import com.example.domain.model.Reservation
import com.example.domain.model.SportDetails
import com.example.domain.model.SocialPost
import com.example.domain.model.SocialPostMedia
import com.example.domain.model.SocialConnection
import com.example.domain.model.Story
import com.example.domain.model.StoryFeedGroup
import com.example.domain.model.StoryViewerItem
import com.example.domain.model.PaywallInfo
import com.example.domain.model.RouteEventAccess
import com.example.domain.model.PremiumPlan
import com.example.domain.model.PremiumSummary
import com.example.domain.model.PremiumUsageItem
import com.example.domain.model.CurrentPremiumPlan
import com.example.domain.model.EventOrganizerPremiumCapabilities
import com.example.domain.model.Team
import com.example.domain.model.TeamMemberSummary
import com.example.domain.model.User
import com.example.domain.model.Venue
import com.example.domain.model.VenueOwnerDashboard
import com.example.domain.model.VenueOwnerCalendarDay
import com.example.domain.model.VenueOwnerReservation
import com.example.domain.model.VenueOwnerVenue
import com.example.domain.model.VenueSlot
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import okhttp3.ResponseBody
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

interface VibeUpApiService {

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequestDto): ApiResponse<AuthResponseDto>

    @POST("api/auth/verify-code")
    suspend fun verifyCode(@Body request: VerifyCodeRequestDto): ApiResponse<AuthResponseDto>

    @POST("api/auth/resend-code")
    suspend fun resendCode(@Body request: ResendCodeRequestDto): ApiResponse<Any?>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): ApiResponse<AuthResponseDto>

    @POST("api/auth/refresh-token")
    suspend fun refreshToken(@Body request: RefreshTokenRequestDto): ApiResponse<AuthResponseDto>

    @POST("api/auth/logout")
    suspend fun logout(@Body request: RefreshTokenRequestDto): ApiResponse<Any?>

    @GET("api/auth/me")
    suspend fun getCurrentUser(): ApiResponse<UserResponseDto>

    @GET("api/gamification/badges")
    suspend fun getAvailableBadges(): ApiResponse<List<BadgeResponseDto>>

    @GET("api/users/me/badges")
    suspend fun getMyBadges(): ApiResponse<List<BadgeResponseDto>>

    @POST("api/users/me/badges/{badgeId}/seen")
    suspend fun markBadgeSeen(@Path("badgeId") badgeId: String): ApiResponse<Boolean>

    @GET("api/users/me/gamification-summary")
    suspend fun getMyGamificationSummary(): ApiResponse<GamificationSummaryResponseDto>

    @GET("api/users/check-username")
    suspend fun checkUsername(@Query("username") username: String): ApiResponse<CheckUsernameResponseDto>

    @GET("api/users/me/onboarding")
    suspend fun getOnboarding(): ApiResponse<OnboardingStatusResponseDto>

    @PUT("api/users/me/profile/basic")
    suspend fun updateBasicProfile(@Body request: UpdateBasicProfileRequestDto): ApiResponse<UserResponseDto>

    @PUT("api/users/me/interests")
    suspend fun updateInterests(@Body request: UpdateInterestsRequestDto): ApiResponse<UserResponseDto>

    @PUT("api/users/me/preferences")
    suspend fun updatePreferences(@Body request: UpdatePreferencesRequestDto): ApiResponse<UserResponseDto>

    @PUT("api/users/me/onboarding/complete")
    suspend fun completeOnboarding(@Body request: OnboardingCompleteRequestDto): ApiResponse<OnboardingStatusResponseDto>

    @GET("api/categories")
    suspend fun getCategories(): ApiResponse<List<CategoryResponseDto>>

    @GET("api/events")
    suspend fun getEvents(
        @Query("page") page: Int? = null,
        @Query("pageSize") pageSize: Int? = null,
        @Query("categoryId") categoryId: String? = null,
        @Query("city") city: String? = null,
        @Query("district") district: String? = null,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null,
        @Query("onlyAvailable") onlyAvailable: Boolean? = null,
        @Query("search") search: String? = null,
        @Query("level") level: String? = null,
        @Query("latitude") latitude: Double? = null,
        @Query("longitude") longitude: Double? = null,
        @Query("radiusKm") radiusKm: Double? = null,
        @Query("sortByDistance") sortByDistance: Boolean? = null
    ): ApiResponse<PagedResponseDto<EventListItemResponseDto>>

    @GET("api/events/{id}")
    suspend fun getEventById(@Path("id") id: String): ApiResponse<EventDetailResponseDto>

    @GET("api/events/route-access")
    suspend fun getRouteEventAccess(): ApiResponse<RouteEventAccessResponseDto>

    @POST("api/events")
    suspend fun createEvent(@Body event: CreateEventRequestDto): ApiResponse<EventDetailResponseDto>

    @Multipart
    @POST("api/events/{id}/cover")
    suspend fun uploadEventCover(
        @Path("id") id: String,
        @Part file: MultipartBody.Part
    ): ApiResponse<EventDetailResponseDto>

    @POST("api/events/{id}/join")
    suspend fun joinEvent(@Path("id") id: String): ApiResponse<EventParticipantResponseDto>

    @POST("api/events/{id}/approve-participant/{participantId}")
    suspend fun approveEventParticipant(
        @Path("id") id: String,
        @Path("participantId") participantId: String
    ): ApiResponse<EventParticipantResponseDto>

    @POST("api/events/{id}/reject-participant/{participantId}")
    suspend fun rejectEventParticipant(
        @Path("id") id: String,
        @Path("participantId") participantId: String
    ): ApiResponse<EventParticipantResponseDto>

    @POST("api/events/{id}/cancel-join")
    suspend fun cancelJoinEvent(@Path("id") id: String): ApiResponse<Any?>

    @POST("api/events/{id}/waitlist")
    suspend fun joinEventWaitlist(@Path("id") id: String): ApiResponse<Any?>

    @DELETE("api/events/{id}/waitlist")
    suspend fun leaveEventWaitlist(@Path("id") id: String): ApiResponse<Any?>

    @GET("api/events/invitations/my")
    suspend fun getMyInvitations(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): ApiResponse<PagedResponseDto<EventInvitationResponseDto>>

    @POST("api/events/{id}/invite")
    suspend fun inviteToEvent(
        @Path("id") id: String,
        @Body request: CreateEventInvitationRequestDto
    ): ApiResponse<EventInvitationResponseDto>

    @POST("api/events/{id}/invites/users")
    suspend fun inviteUsersToEvent(
        @Path("id") id: String,
        @Body request: CreateEventInvitesRequestDto
    ): ApiResponse<EventInviteBulkResponseDto>

    @POST("api/events/{id}/invites/share-link")
    suspend fun createEventShareLink(
        @Path("id") id: String,
        @Body request: CreateEventShareLinkRequestDto
    ): ApiResponse<EventShareLinkResponseDto>

    @GET("api/profile/search")
    suspend fun searchUsers(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): ApiResponse<PagedResponseDto<UserResponseDto>>

    @POST("api/events/invitations/{invitationId}/accept")
    suspend fun acceptInvitation(@Path("invitationId") invitationId: String): ApiResponse<EventInvitationResponseDto>

    @POST("api/events/invitations/{invitationId}/decline")
    suspend fun declineInvitation(@Path("invitationId") invitationId: String): ApiResponse<EventInvitationResponseDto>

    @GET("api/events/invites/outgoing")
    suspend fun getOutgoingInvitations(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): ApiResponse<PagedResponseDto<EventInvitationResponseDto>>

    @POST("api/events/invites/{invitationId}/cancel")
    suspend fun cancelInvitation(@Path("invitationId") invitationId: String): ApiResponse<EventInvitationResponseDto>

    @GET("api/teams")
    suspend fun getTeams(
        @Query("page") page: Int? = null,
        @Query("pageSize") pageSize: Int? = null,
        @Query("sportType") sportType: String? = null,
        @Query("city") city: String? = null,
        @Query("district") district: String? = null,
        @Query("level") level: String? = null,
        @Query("isRecruiting") isRecruiting: Boolean? = null,
        @Query("search") search: String? = null
    ): ApiResponse<PagedResponseDto<TeamListItemResponseDto>>

    @GET("api/teams/{id}")
    suspend fun getTeamById(@Path("id") id: String): ApiResponse<TeamDetailResponseDto>

    @POST("api/teams")
    suspend fun createTeam(@Body team: CreateTeamRequestDto): ApiResponse<TeamDetailResponseDto>

    @POST("api/teams/{id}/join-request")
    suspend fun joinTeamRequest(
        @Path("id") id: String,
        @Body request: CreateTeamJoinRequestDto
    ): ApiResponse<Any?>

    @GET("api/venues")
    suspend fun getVenues(
        @Query("page") page: Int? = null,
        @Query("pageSize") pageSize: Int? = null,
        @Query("type") type: String? = null,
        @Query("city") city: String? = null,
        @Query("district") district: String? = null,
        @Query("minPrice") minPrice: Double? = null,
        @Query("maxPrice") maxPrice: Double? = null,
        @Query("hasAvailableSlot") hasAvailableSlot: Boolean? = null,
        @Query("search") search: String? = null,
        @Query("latitude") latitude: Double? = null,
        @Query("longitude") longitude: Double? = null,
        @Query("radiusKm") radiusKm: Double? = null,
        @Query("sortByDistance") sortByDistance: Boolean? = null,
        @Query("slotDate") slotDate: String? = null,
        @Query("slotStartTime") slotStartTime: String? = null,
        @Query("slotEndTime") slotEndTime: String? = null
    ): ApiResponse<PagedResponseDto<VenueListItemResponseDto>>

    @GET("api/venues/{id}")
    suspend fun getVenueById(@Path("id") id: String): ApiResponse<VenueDetailResponseDto>

    @PUT("api/venues/{id}/favorite")
    suspend fun setVenueFavorite(@Path("id") id: String, @Query("enabled") enabled: Boolean): ApiResponse<VenueDetailResponseDto>

    @POST("api/venues")
    suspend fun createVenue(@Body request: CreateVenueRequestDto): ApiResponse<VenueDetailResponseDto>

    @Multipart
    @POST("api/venues/{id}/ownership-proof")
    suspend fun uploadVenueOwnershipProof(
        @Path("id") id: String,
        @Query("documentType") documentType: String? = null,
        @Query("expiresAt") expiresAt: String? = null,
        @Part file: MultipartBody.Part
    ): ApiResponse<VenueDetailResponseDto>

    @GET("api/venues/{id}/ownership-proof")
    suspend fun downloadVenueOwnershipProof(@Path("id") id: String): ResponseBody

    @GET("api/venues/{id}/availability")
    suspend fun getVenueAvailability(
        @Path("id") id: String,
        @Query("date") date: String? = null
    ): ApiResponse<List<VenueSlotResponseDto>>

    @POST("api/reservations")
    suspend fun createReservation(@Body reservation: CreateReservationRequestDto): ApiResponse<ReservationResponseDto>

    @GET("api/reservations/my")
    suspend fun getMyReservations(
        @Query("page") page: Int? = null,
        @Query("pageSize") pageSize: Int? = null
    ): ApiResponse<PagedResponseDto<ReservationResponseDto>>

    @GET("api/reservations/{id}")
    suspend fun getReservationDetail(@Path("id") id: String): ApiResponse<ReservationDetailResponseDto>

    @POST("api/reservations/{id}/cancel")
    suspend fun cancelReservation(@Path("id") id: String): ApiResponse<ReservationResponseDto>

    @POST("api/reservations/{id}/confirm-fake-payment")
    suspend fun confirmFakePayment(@Path("id") id: String): ApiResponse<ReservationResponseDto>


    @GET("api/profile/me")
    suspend fun getProfile(): ApiResponse<UserResponseDto>

    @GET("api/profile/me/detail")
    suspend fun getMyProfileDetail(): ApiResponse<ProfileDetailResponseDto>

    @GET("api/profile/{userId}/detail")
    suspend fun getProfileDetailById(@Path("userId") userId: String): ApiResponse<ProfileDetailResponseDto>

    @GET("api/profile/username/{username}")
    suspend fun getProfileDetailByUsername(@Path("username") username: String): ApiResponse<ProfileDetailResponseDto>

    @GET("api/profile/{userId}/events")
    suspend fun getProfileEvents(@Path("userId") userId: String): ApiResponse<ProfileEventsSectionResponseDto>

    @GET("api/profile/{userId}/mutual")
    suspend fun getProfileMutual(@Path("userId") userId: String): ApiResponse<ProfileMutualSummaryResponseDto>

    @GET("api/profile/{userId}/clubs")
    suspend fun getProfileClubs(
        @Path("userId") userId: String,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): ApiResponse<PagedResponseDto<ClubResponseDto>>

    @GET("api/profile/{userId}/badges")
    suspend fun getProfileBadges(@Path("userId") userId: String): ApiResponse<List<BadgeResponseDto>>

    @GET("api/profile/me/completion")
    suspend fun getProfileCompletion(): ApiResponse<ProfileCompletionResponseDto>

    @DELETE("api/profile/avatar")
    suspend fun deleteAvatar(): ApiResponse<UserResponseDto>

    @DELETE("api/profile/cover")
    suspend fun deleteCover(): ApiResponse<UserResponseDto>

    @GET("api/profile/{userId}")
    suspend fun getProfileById(@Path("userId") userId: String): ApiResponse<UserResponseDto>

    @PUT("api/profile/me")
    suspend fun updateProfile(@Body user: UpdateProfileRequestDto): ApiResponse<UserResponseDto>

    @PUT("api/profile/privacy")
    suspend fun updatePrivacy(@Body request: UpdatePrivacySettingsRequestDto): ApiResponse<UserResponseDto>

    @Multipart
    @POST("api/profile/avatar")
    suspend fun uploadAvatar(
        @Part file: MultipartBody.Part
    ): ApiResponse<UserResponseDto>

    @Multipart
    @POST("api/profile/cover")
    suspend fun uploadCover(
        @Part file: MultipartBody.Part
    ): ApiResponse<UserResponseDto>

    @GET("api/social/feed")
    suspend fun getSocialFeed(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("scope") scope: String = "network",
        @Query("sort") sort: String = "personalized",
        @Query("category") category: String? = null,
        @Query("city") city: String? = null
    ): ApiResponse<PagedResponseDto<PostResponseDto>>

    @Multipart
    @POST("api/social/media")
    suspend fun uploadSocialMedia(
        @Part file: MultipartBody.Part
    ): ApiResponse<SocialMediaUploadResponseDto>

    @GET("api/social/users/{userId}/posts")
    suspend fun getUserPosts(
        @Path("userId") userId: String,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 30
    ): ApiResponse<PagedResponseDto<PostResponseDto>>

    @GET("api/stories/feed")
    suspend fun getStoryFeed(@Query("page") page: Int = 1, @Query("pageSize") pageSize: Int = 20): ApiResponse<StoryFeedResponseDto>

    @GET("api/stories/me")
    suspend fun getMyStories(): ApiResponse<List<StoryResponseDto>>

    @GET("api/users/{userId}/stories")
    suspend fun getUserStories(@Path("userId") userId: String): ApiResponse<List<StoryResponseDto>>

    @GET("api/stories/{storyId}")
    suspend fun getStoryByIdV2(@Path("storyId") storyId: String): ApiResponse<StoryResponseDto>

    @DELETE("api/stories/{storyId}")
    suspend fun deleteStory(@Path("storyId") storyId: String): ApiResponse<Any?>

    @GET("api/stories/{storyId}/views")
    suspend fun getStoryViewers(@Path("storyId") storyId: String, @Query("page") page: Int = 1, @Query("pageSize") pageSize: Int = 20): ApiResponse<StoryViewersResponseDto>

    @POST("api/stories")
    suspend fun createStoryV2(@Body request: CreateStoryRequestDto): ApiResponse<StoryResponseDto>

    @POST("api/stories/{storyId}/view")
    suspend fun viewStoryV2(@Path("storyId") storyId: String): ApiResponse<StoryResponseDto>

    @POST("api/stories/{storyId}/reaction")
    suspend fun reactStoryV2(@Path("storyId") storyId: String, @Body request: ReactStoryRequestDto): ApiResponse<StoryResponseDto>

    @POST("api/stories/{storyId}/reply")
    suspend fun replyStoryV2(@Path("storyId") storyId: String, @Body request: ReplyStoryRequestDto): ApiResponse<StoryReplyResultResponseDto>

    @GET("api/premium/plans")
    suspend fun getPremiumPlans(): ApiResponse<List<SubscriptionPlanResponseDto>>

    @GET("api/premium/me")
    suspend fun getPremiumSummary(): ApiResponse<PremiumSummaryResponseDto>

    @GET("api/premium/paywall")
    suspend fun getPaywall(@Query("featureCode") featureCode: String): ApiResponse<PaywallResponseDto>

    @POST("api/premium/mock/subscribe")
    suspend fun mockSubscribe(@Body request: MockSubscribeRequestDto): ApiResponse<Any?>

    @POST("api/premium/trpos-payment")
    suspend fun startTrPosPremiumPayment(@Body request: StartTrPosPremiumPaymentRequestDto): ApiResponse<TrPosPremiumPaymentSessionResponseDto>

    @GET("api/events/{eventId}/organizer/premium")
    suspend fun getEventOrganizerPremium(@Path("eventId") eventId: String): ApiResponse<EventOrganizerPremiumCapabilitiesResponseDto>

    @GET("api/premium/{eventId}/organizer/stats/advanced")
    suspend fun getEventAdvancedStats(@Path("eventId") eventId: String): ApiResponse<EventAdvancedStatsResponseDto>

    @POST("api/premium/{eventId}/check-in/{participantUserId}")
    suspend fun performEventQrCheckIn(
        @Path("eventId") eventId: String,
        @Path("participantUserId") participantUserId: String
    ): ApiResponse<EventCheckInResponseDto>

    @POST("api/premium/{eventId}/ai-assistant")
    suspend fun generateEventAiContent(
        @Path("eventId") eventId: String,
        @Body request: AiEventAssistantRequestDto
    ): ApiResponse<String>

    @GET("api/clubs/{clubId}/premium")
    suspend fun getClubPremiumSummary(@Path("clubId") clubId: String): ApiResponse<ClubPremiumSummaryResponseDto>

    @GET("api/social/stories")
    suspend fun getStories(): ApiResponse<List<StoryResponseDto>>

    @GET("api/social/stories/{storyId}")
    suspend fun getStoryById(@Path("storyId") storyId: String): ApiResponse<StoryResponseDto>

    @POST("api/social/stories")
    suspend fun createStory(@Body request: CreateStoryRequestDto): ApiResponse<StoryResponseDto>

    @POST("api/social/stories/{storyId}/view")
    suspend fun viewStory(@Path("storyId") storyId: String): ApiResponse<StoryResponseDto>

    @POST("api/social/stories/{storyId}/reaction")
    suspend fun reactStory(@Path("storyId") storyId: String, @Body request: ReactStoryRequestDto): ApiResponse<StoryResponseDto>

    @POST("api/social/stories/{storyId}/reply")
    suspend fun replyStory(@Path("storyId") storyId: String, @Body request: ReplyStoryRequestDto): ApiResponse<Any?>

    @POST("api/social/posts")
    suspend fun createPost(@Body request: CreatePostRequestDto): ApiResponse<PostResponseDto>

    @PUT("api/social/posts/{postId}")
    suspend fun updatePost(@Path("postId") postId: String, @Body request: UpdatePostRequestDto): ApiResponse<PostResponseDto>

    @DELETE("api/social/posts/{postId}")
    suspend fun deletePost(@Path("postId") postId: String): ApiResponse<Any?>

    @GET("api/social/posts/{postId}")
    suspend fun getPostById(@Path("postId") postId: String): ApiResponse<PostResponseDto>

    @GET("api/social/posts/{postId}/comments")
    suspend fun getPostComments(
        @Path("postId") postId: String,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 30
    ): ApiResponse<PagedResponseDto<PostCommentResponseDto>>

    @GET("api/social/posts/{postId}/likes")
    suspend fun getPostLikes(
        @Path("postId") postId: String,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 50
    ): ApiResponse<PagedResponseDto<PostLikeUserResponseDto>>

    @POST("api/social/posts/{postId}/comments")
    suspend fun commentPost(@Path("postId") postId: String, @Body request: CreatePostCommentRequestDto): ApiResponse<PostCommentResponseDto>

    @DELETE("api/social/posts/{postId}/comments/{commentId}")
    suspend fun deletePostComment(@Path("postId") postId: String, @Path("commentId") commentId: String): ApiResponse<Any?>

    @POST("api/social/posts/{postId}/like")
    suspend fun likePost(@Path("postId") postId: String): ApiResponse<PostResponseDto>

    @DELETE("api/social/posts/{postId}/like")
    suspend fun unlikePost(@Path("postId") postId: String): ApiResponse<PostResponseDto>

    @POST("api/social/posts/{postId}/save")
    suspend fun savePost(@Path("postId") postId: String): ApiResponse<PostResponseDto>

    @DELETE("api/social/posts/{postId}/save")
    suspend fun unsavePost(@Path("postId") postId: String): ApiResponse<PostResponseDto>

    @POST("api/social/users/{userId}/follow")
    suspend fun followUser(@Path("userId") userId: String): ApiResponse<RelationshipResponseDto>

    @DELETE("api/social/users/{userId}/follow")
    suspend fun unfollowUser(@Path("userId") userId: String): ApiResponse<RelationshipResponseDto>

    @POST("api/social/users/{userId}/block")
    suspend fun blockUser(@Path("userId") userId: String, @Body request: BlockUserRequestDto): ApiResponse<RelationshipResponseDto>

    @POST("api/chats/direct/{userId}")
    suspend fun getOrCreateDirectChat(@Path("userId") userId: String): ApiResponse<ChatRoomDetailDto>

    @DELETE("api/social/users/{userId}/block")
    suspend fun unblockUser(@Path("userId") userId: String): ApiResponse<RelationshipResponseDto>

    @GET("api/social/blocked-users")
    suspend fun getBlockedUsers(): ApiResponse<List<UserResponseDto>>

    @GET("api/social/follow-requests")
    suspend fun getFollowRequests(): ApiResponse<List<FollowRequestResponseDto>>

    @GET("api/social/follow-requests/sent")
    suspend fun getSentFollowRequests(): ApiResponse<List<FollowRequestResponseDto>>

    @DELETE("api/social/users/{userId}/follow-request")
    suspend fun cancelFollowRequest(@Path("userId") userId: String): ApiResponse<RelationshipResponseDto>

    @GET("api/social/users/{userId}/followers")
    suspend fun getFollowers(@Path("userId") userId: String, @Query("page") page: Int = 1, @Query("pageSize") pageSize: Int = 20): ApiResponse<PagedResponseDto<SocialConnectionResponseDto>>

    @GET("api/social/users/{userId}/following")
    suspend fun getFollowing(@Path("userId") userId: String, @Query("page") page: Int = 1, @Query("pageSize") pageSize: Int = 20): ApiResponse<PagedResponseDto<SocialConnectionResponseDto>>

    @POST("api/social/follow-requests/{requestId}/accept")
    suspend fun acceptFollowRequest(@Path("requestId") requestId: String): ApiResponse<RelationshipResponseDto>

    @POST("api/social/follow-requests/{requestId}/reject")
    suspend fun rejectFollowRequest(@Path("requestId") requestId: String): ApiResponse<RelationshipResponseDto>

    @GET("api/social/clubs")
    suspend fun getClubs(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 30
    ): ApiResponse<PagedResponseDto<ClubResponseDto>>

    @GET("api/social/clubs/{clubId}")
    suspend fun getClubById(@Path("clubId") clubId: String): ApiResponse<ClubResponseDto>

    @POST("api/social/clubs")
    suspend fun createClub(@Body request: CreateClubRequestDto): ApiResponse<ClubResponseDto>

    @POST("api/social/clubs/{clubId}/follow")
    suspend fun followClub(@Path("clubId") clubId: String): ApiResponse<ClubResponseDto>

    @DELETE("api/social/clubs/{clubId}/follow")
    suspend fun unfollowClub(@Path("clubId") clubId: String): ApiResponse<ClubResponseDto>

    @PUT("api/social/clubs/{clubId}/favorite")
    suspend fun setClubFavorite(@Path("clubId") clubId: String, @Query("enabled") enabled: Boolean): ApiResponse<ClubResponseDto>

    @GET("api/experience/favorites")
    suspend fun getFavorites(): ApiResponse<FavoritesResponseDto>

    @GET("api/experience/trust-score")
    suspend fun getTrustScore(): ApiResponse<TrustScoreSummaryResponseDto>

    @POST("api/experience/trust-score/appeals")
    suspend fun createTrustScoreAppeal(@Body request: CreateTrustScoreAppealRequestDto): ApiResponse<TrustScoreAppealResponseDto>

    @GET("api/experience/clubs/{clubId}/calendar")
    suspend fun getClubCalendar(@Path("clubId") clubId: String, @Query("year") year: Int, @Query("month") month: Int): ApiResponse<List<ClubCalendarEventResponseDto>>

    @PUT("api/experience/clubs/{clubId}/series/{recurrenceGroupId}")
    suspend fun updateClubEventSeries(@Path("clubId") clubId: String, @Path("recurrenceGroupId") recurrenceGroupId: String, @Body request: UpdateClubEventSeriesRequestDto): ApiResponse<List<ClubCalendarEventResponseDto>>

    @DELETE("api/experience/clubs/{clubId}/series/{recurrenceGroupId}")
    suspend fun cancelClubEventSeries(@Path("clubId") clubId: String, @Path("recurrenceGroupId") recurrenceGroupId: String): ApiResponse<Unit>

    @POST("api/social/clubs/{clubId}/join-request")
    suspend fun requestClubMembership(@Path("clubId") clubId: String, @Body request: CreateClubJoinRequestDto): ApiResponse<ClubResponseDto>

    @GET("api/social/clubs/{clubId}/join-requests")
    suspend fun getClubJoinRequests(@Path("clubId") clubId: String): ApiResponse<List<ClubJoinRequestResponseDto>>

    @POST("api/social/clubs/{clubId}/join-requests/{requestId}/approve")
    suspend fun approveClubJoinRequest(@Path("clubId") clubId: String, @Path("requestId") requestId: String): ApiResponse<ClubResponseDto>

    @POST("api/social/clubs/{clubId}/join-requests/{requestId}/reject")
    suspend fun rejectClubJoinRequest(@Path("clubId") clubId: String, @Path("requestId") requestId: String): ApiResponse<ClubResponseDto>

    @PUT("api/social/clubs/{clubId}/members/{userId}/role")
    suspend fun updateClubMemberRole(
        @Path("clubId") clubId: String,
        @Path("userId") userId: String,
        @Body request: UpdateClubMemberRoleRequestDto
    ): ApiResponse<ClubResponseDto>

    @DELETE("api/social/clubs/{clubId}/members/{userId}")
    suspend fun removeClubMember(@Path("clubId") clubId: String, @Path("userId") userId: String): ApiResponse<ClubResponseDto>

    @POST("api/social/clubs/{clubId}/events/{eventId}/reminder")
    suspend fun sendClubEventReminder(
        @Path("clubId") clubId: String,
        @Path("eventId") eventId: String,
        @Body request: SendClubEventReminderRequestDto
    ): ApiResponse<ClubEventReminderResponseDto>

    @GET("api/social/suggestions")
    suspend fun getConnectionSuggestions(): ApiResponse<List<ConnectionSuggestionResponseDto>>

    @GET("api/social/post-event-connections")
    suspend fun getPostEventConnections(): ApiResponse<List<ConnectionSuggestionResponseDto>>

    @POST("api/social/clubs/{clubId}/polls")
    suspend fun createClubPoll(@Path("clubId") clubId: String, @Body request: CreateClubPollRequestDto): ApiResponse<ClubPollResponseDto>

    @PUT("api/social/clubs/{clubId}/polls/{pollId}/vote")
    suspend fun voteClubPoll(@Path("clubId") clubId: String, @Path("pollId") pollId: String, @Body request: VoteClubPollRequestDto): ApiResponse<ClubPollResponseDto>

    @POST("api/social/clubs/{clubId}/album")
    suspend fun addClubAlbumItem(@Path("clubId") clubId: String, @Body request: CreateClubAlbumItemRequestDto): ApiResponse<ClubAlbumItemResponseDto>

    // Reviews
    @GET("api/reviews/venue/{venueId}")
    suspend fun getVenueReviews(@Path("venueId") venueId: String): ApiResponse<List<ReviewResponseDto>>

    @GET("api/reviews/user/{userId}")
    suspend fun getUserReviews(@Path("userId") userId: String): ApiResponse<List<ReviewResponseDto>>

    @POST("api/reviews")
    suspend fun createReview(@Body request: CreateReviewRequestDto): ApiResponse<ReviewResponseDto>

    @POST("api/notifications/device-token")
    suspend fun registerDeviceToken(@Body request: RegisterDeviceTokenRequestDto): ApiResponse<Any?>

    @DELETE("api/notifications/device-token")
    suspend fun removeDeviceToken(@Body request: RemoveDeviceTokenRequestDto): ApiResponse<Any?>

    @GET("api/notifications/my")
    suspend fun getMyNotifications(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 30,
        @Query("category") category: String? = null,
        @Query("unreadOnly") unreadOnly: Boolean? = null
    ): ApiResponse<PagedResponseDto<NotificationResponseDto>>

    @POST("api/notifications/{id}/mark-as-read")
    suspend fun markNotificationAsRead(@Path("id") id: String): ApiResponse<Any?>

    @POST("api/notifications/mark-all-as-read")
    suspend fun markAllNotificationsAsRead(@Query("category") category: String? = null): ApiResponse<Any?>

    @DELETE("api/notifications/{id}")
    suspend fun deleteNotification(@Path("id") id: String): ApiResponse<Any?>

    @DELETE("api/notifications")
    suspend fun deleteAllNotifications(@Query("category") category: String? = null): ApiResponse<Any?>

    @GET("api/notifications/summary")
    suspend fun getNotificationSummary(): ApiResponse<NotificationSummaryResponseDto>

    @GET("api/notifications/preferences")
    suspend fun getNotificationPreferences(): ApiResponse<NotificationPreferencesDto>

    @PUT("api/notifications/preferences")
    suspend fun updateNotificationPreferences(@Body request: NotificationPreferencesDto): ApiResponse<NotificationPreferencesDto>

    @PUT("api/notifications/muted-types/{type}")
    suspend fun updateNotificationTypeMute(@Path("type") type: String, @Body request: UpdateNotificationTypeMuteRequestDto): ApiResponse<NotificationPreferencesDto>

    @POST("api/complaints")
    suspend fun createComplaint(@Body request: CreateComplaintRequestDto): ApiResponse<ComplaintResponseDto>

    @GET("api/admin/venues")
    suspend fun getAdminVenues(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 50,
        @Query("status") status: String? = null
    ): ApiResponse<PagedResponseDto<VenueListItemResponseDto>>

    @POST("api/admin/venues/{id}/approve")
    suspend fun approveAdminVenue(@Path("id") id: String): ApiResponse<Any?>

    @POST("api/admin/venues/{id}/reject")
    suspend fun rejectAdminVenue(
        @Path("id") id: String,
        @Body request: RejectVenueRequestDto
    ): ApiResponse<Any?>

    @GET("api/venue-owner/dashboard")
    suspend fun getVenueOwnerDashboard(): ApiResponse<VenueOwnerDashboardResponseDto>

    @GET("api/venue-owner/reservations")
    suspend fun getVenueOwnerReservations(
        @Query("venueId") venueId: String? = null,
        @Query("status") status: String? = null,
        @Query("date") date: String? = null,
        @Query("onlyUpcoming") onlyUpcoming: Boolean? = null,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): ApiResponse<PagedResponseDto<VenueOwnerReservationOperationResponseDto>>

    @POST("api/venue-owner/reservations/{reservationId}/cancel")
    suspend fun cancelVenueOwnerReservation(
        @Path("reservationId") reservationId: String,
        @Body request: CancelVenueOwnerReservationRequestDto
    ): ApiResponse<ReservationResponseDto>

    @POST("api/venue-owner/reservations/{reservationId}/collect-remaining-payment")
    suspend fun collectVenueOwnerRemainingPayment(
        @Path("reservationId") reservationId: String
    ): ApiResponse<ReservationResponseDto>

    @POST("api/venue-owner/reservations/{reservationId}/complete")
    suspend fun completeVenueOwnerReservation(
        @Path("reservationId") reservationId: String
    ): ApiResponse<ReservationResponseDto>

    @POST("api/venue-owner/reservations/{reservationId}/no-show")
    suspend fun markVenueOwnerReservationNoShow(
        @Path("reservationId") reservationId: String,
        @Body request: MarkVenueOwnerReservationNoShowRequestDto
    ): ApiResponse<ReservationResponseDto>

    @POST("api/venue-owner/reservations/{reservationId}/manual-refund")
    suspend fun manualRefundVenueOwnerReservation(
        @Path("reservationId") reservationId: String,
        @Body request: ManualRefundVenueOwnerReservationRequestDto
    ): ApiResponse<ReservationResponseDto>

    @POST("api/venue-owner/reservations/{reservationId}/check-in")
    suspend fun checkInVenueOwnerReservation(
        @Path("reservationId") reservationId: String,
        @Body request: CheckInVenueOwnerReservationRequestDto
    ): ApiResponse<ReservationResponseDto>

    @GET("api/venue-owner/calendar")
    suspend fun getVenueOwnerCalendar(
        @Query("year") year: Int,
        @Query("month") month: Int
    ): ApiResponse<List<VenueOwnerCalendarDayResponseDto>>

    @GET("api/venue-owner/venues/{venueId}/slots")
    suspend fun getVenueOwnerSlots(
        @Path("venueId") venueId: String,
        @Query("date") date: String? = null
    ): ApiResponse<List<VenueSlotResponseDto>>

    @POST("api/venue-owner/venues/{venueId}/slots")
    suspend fun createVenueOwnerSlot(
        @Path("venueId") venueId: String,
        @Body request: CreateVenueSlotRequestDto
    ): ApiResponse<List<VenueSlotResponseDto>>

    @POST("api/venue-owner/venues/{venueId}/slot-schedule")
    suspend fun createVenueOwnerSlotSchedule(
        @Path("venueId") venueId: String,
        @Body request: CreateVenueSlotScheduleRequestDto
    ): ApiResponse<List<VenueSlotResponseDto>>

    @POST("api/venue-owner/venues/{venueId}/slot-schedule/copy")
    suspend fun copyVenueOwnerSlotSchedule(
        @Path("venueId") venueId: String,
        @Body request: CopyVenueSlotScheduleRequestDto
    ): ApiResponse<List<VenueSlotResponseDto>>

    @POST("api/venue-owner/slots/{slotId}/availability")
    suspend fun setVenueOwnerSlotAvailability(
        @Path("slotId") slotId: String,
        @Body request: SetVenueSlotAvailabilityRequestDto
    ): ApiResponse<List<VenueSlotResponseDto>>

    @GET("api/events/{eventId}/motor-ride")
    suspend fun getMotorRideDetail(@Path("eventId") eventId: String): ApiResponse<MotorRideDetailResponseDto>

    @POST("api/events/{eventId}/motor-ride/join-profile")
    suspend fun joinMotorRideProfile(
        @Path("eventId") eventId: String,
        @Body request: JoinMotorRideRequestDto
    ): ApiResponse<MotorRideParticipantProfileResponseDto>

    @POST("api/events/{eventId}/motor-ride/briefing/start")
    suspend fun startMotorRideBriefing(@Path("eventId") eventId: String): ApiResponse<Any?>

    @POST("api/events/{eventId}/motor-ride/start")
    suspend fun startMotorRide(@Path("eventId") eventId: String): ApiResponse<Any?>

    @POST("api/events/{eventId}/motor-ride/complete")
    suspend fun completeMotorRide(
        @Path("eventId") eventId: String,
        @Body request: CompleteMotorRideRequestDto
    ): ApiResponse<Any?>

    @POST("api/events/{eventId}/motor-ride/location")
    suspend fun sendMotorRideLocationPing(
        @Path("eventId") eventId: String,
        @Body request: MotorRideLocationPingRequestDto
    ): ApiResponse<Any?>

    @POST("api/events/{eventId}/motor-ride/geofence")
    suspend fun sendMotorRideGeofenceEvent(
        @Path("eventId") eventId: String,
        @Body request: MotorRideGeofenceEventRequestDto
    ): ApiResponse<Any?>

    @GET("api/events/{eventId}/motor-ride/live")
    suspend fun getMotorRideLiveStatus(@Path("eventId") eventId: String): ApiResponse<MotorRideLiveStatusResponseDto>

    @GET("api/events/{eventId}/motor-ride/completion-summary")
    suspend fun getMotorRideCompletionSummary(@Path("eventId") eventId: String): ApiResponse<MotorRideCompletionSummaryResponseDto>

    @GET("api/events/{eventId}/foot-activity")
    suspend fun getFootActivityDetail(@Path("eventId") eventId: String): ApiResponse<FootActivityDetailResponseDto>

    @POST("api/events/{eventId}/foot-activity/join-profile")
    suspend fun joinFootActivityProfile(
        @Path("eventId") eventId: String,
        @Body request: JoinFootActivityRequestDto
    ): ApiResponse<FootActivityParticipantProfileResponseDto>

    @POST("api/events/{eventId}/foot-activity/briefing/start")
    suspend fun startFootActivityBriefing(@Path("eventId") eventId: String): ApiResponse<Any?>

    @POST("api/events/{eventId}/foot-activity/start")
    suspend fun startFootActivity(@Path("eventId") eventId: String): ApiResponse<Any?>

    @POST("api/events/{eventId}/foot-activity/complete")
    suspend fun completeFootActivity(
        @Path("eventId") eventId: String,
        @Body request: CompleteFootActivityRequestDto
    ): ApiResponse<Any?>

    @POST("api/events/{eventId}/foot-activity/location")
    suspend fun sendFootActivityLocationPing(
        @Path("eventId") eventId: String,
        @Body request: FootActivityLocationPingRequestDto
    ): ApiResponse<Any?>

    @POST("api/events/{eventId}/foot-activity/geofence")
    suspend fun sendFootActivityGeofenceEvent(
        @Path("eventId") eventId: String,
        @Body request: FootActivityGeofenceEventRequestDto
    ): ApiResponse<Any?>

    @GET("api/events/{eventId}/foot-activity/live")
    suspend fun getFootActivityLiveStatus(@Path("eventId") eventId: String): ApiResponse<FootActivityLiveStatusResponseDto>

    @GET("api/events/{eventId}/foot-activity/completion-summary")
    suspend fun getFootActivityCompletionSummary(@Path("eventId") eventId: String): ApiResponse<FootActivityCompletionSummaryResponseDto>
}

data class ApiResponse<T>(
    val success: Boolean,
    val message: String?,
    val data: T?,
    val errors: List<String>? = null,
    val errorCode: String? = null,
    val paywall: PaywallResponseDto? = null
)

data class PagedResponseDto<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
    val totalPages: Int,
    val hasNextPage: Boolean,
    val hasPreviousPage: Boolean = false
)

data class RegisterRequestDto(
    val fullName: String,
    val firstName: String = "",
    val lastName: String = "",
    val email: String,
    val phone: String,
    val password: String,
    val confirmPassword: String = password,
    val acceptTerms: Boolean = true,
    val acceptKvkk: Boolean = true
)

data class VerifyCodeRequestDto(
    val emailOrPhone: String,
    val code: String
)

data class ResendCodeRequestDto(
    val emailOrPhone: String
)

data class LoginRequestDto(
    val emailOrPhone: String,
    val password: String
)

data class RefreshTokenRequestDto(
    val refreshToken: String
)

data class UpdateProfileRequestDto(
    val fullName: String,
    val phone: String,
    val avatarUrl: String?,
    val coverImageUrl: String? = null,
    val bio: String? = null,
    val interests: List<String> = emptyList(),
    val profileVisibility: String = "Public",
    val joinedEventsVisibility: String = "Public",
    val createdEventsVisibility: String = "Public",
    val showPastEvents: Boolean = true,
    val showActiveEvents: Boolean = true,
    val messagePermission: String = "Everyone"
)

data class UpdateBasicProfileRequestDto(
    val username: String,
    val birthDate: String,
    val city: String,
    val district: String?,
    val avatarUrl: String? = null,
    val bio: String? = null,
    val gender: String? = null,
    val coverImageUrl: String? = null
)

data class UpdateInterestsRequestDto(
    val interests: List<String>,
    val activityPreferences: List<String> = emptyList()
)

data class UpdatePreferencesRequestDto(
    val purposePreferences: List<String>,
    val socialLinks: Map<String, String> = emptyMap()
)

data class OnboardingCompleteRequestDto(
    val completed: Boolean = true
)

data class CheckUsernameResponseDto(
    val username: String,
    val isAvailable: Boolean,
    val message: String?
)

data class OnboardingStatusResponseDto(
    val isEmailVerified: Boolean,
    val isPhoneVerified: Boolean,
    val isOnboardingCompleted: Boolean,
    val profileCompletionPercent: Int,
    val missingFields: List<String>,
    val user: UserResponseDto
)

data class UpdatePrivacySettingsRequestDto(
    val profileVisibility: String,
    val joinedEventsVisibility: String,
    val createdEventsVisibility: String,
    val showPastEvents: Boolean,
    val showActiveEvents: Boolean,
    val messagePermission: String,
    val defaultPostVisibility: String = "Public",
    val defaultStoryVisibility: String = "Public",
    val showMutualEvents: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val showReadReceipts: Boolean = true
)

data class SocialConnectionResponseDto(
    val userId: String,
    val fullName: String,
    val username: String? = null,
    val avatarUrl: String? = null,
    val relationshipStatus: String = "None",
    val canMessage: Boolean = false
)

data class CreateEventRequestDto(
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
    val sportDetails: CreateEventSportDetailsRequestDto?,
    val motorRideDetails: CreateMotorRideDetailRequestDto? = null,
    val footActivityDetails: CreateFootActivityDetailRequestDto? = null
)

data class CreateEventSportDetailsRequestDto(
    val matchType: String,
    val missingPlayerCount: Int,
    val skillLevel: String,
    val venueId: String? = null
)

data class CreateMotorRideRestStopRequestDto(
    val orderIndex: Int,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val geofenceRadiusMeters: Int = 150,
    val plannedArrivalOffsetMinutes: Int? = null,
    val minStopDurationMinutes: Int = 15,
    val facilities: List<String>? = null
)

data class CreateMotorRideDetailRequestDto(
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
    val restStops: List<CreateMotorRideRestStopRequestDto> = emptyList()
)

data class JoinMotorRideRequestDto(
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

data class MotorRideLocationPingRequestDto(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Double? = null,
    val accuracyMeters: Double? = null,
    val recordedAt: String? = null
)

data class MotorRideGeofenceEventRequestDto(
    val eventType: String,
    val restStopId: String? = null,
    val latitude: Double,
    val longitude: Double,
    val occurredAt: String? = null
)

data class CompleteMotorRideRequestDto(
    val force: Boolean = false
)

data class CreateFootActivityRestStopRequestDto(
    val orderIndex: Int,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val geofenceRadiusMeters: Int = 80,
    val plannedArrivalOffsetMinutes: Int? = null,
    val minStopDurationMinutes: Int = 10,
    val facilities: List<String>? = null
)

data class CreateFootActivityDetailRequestDto(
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
    val restStops: List<CreateFootActivityRestStopRequestDto> = emptyList()
)

data class JoinFootActivityRequestDto(
    val fitnessLevel: String,
    val preferredPace: String,
    val emergencyContact: String? = null,
    val medicalNotes: String? = null,
    val gearConfirmed: Boolean = false,
    val briefingAcknowledged: Boolean = false
)

data class FootActivityLocationPingRequestDto(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Double? = null,
    val accuracyMeters: Double? = null,
    val recordedAt: String? = null
)

data class FootActivityGeofenceEventRequestDto(
    val eventType: String,
    val restStopId: String? = null,
    val latitude: Double,
    val longitude: Double,
    val occurredAt: String? = null
)

data class CompleteFootActivityRequestDto(
    val force: Boolean = false
)

data class FootActivityRestStopResponseDto(
    val id: String,
    val orderIndex: Int,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val geofenceRadiusMeters: Int,
    val plannedArrivalOffsetMinutes: Int? = null,
    val minStopDurationMinutes: Int,
    val facilities: List<String> = emptyList()
)

data class FootActivityDetailResponseDto(
    val id: String,
    val eventId: String,
    val mode: String,
    val maxParticipants: Int,
    val minGroupSizeToStart: Int,
    val paceLevel: String,
    val safetyBriefingRequired: Boolean,
    val rulesMarkdown: String,
    val startLatitude: Double,
    val startLongitude: Double,
    val startLabel: String,
    val endLatitude: Double,
    val endLongitude: Double,
    val endLabel: String,
    val routePolyline: String? = null,
    val totalDistanceKm: Double,
    val estimatedDurationMinutes: Int,
    val sessionStatus: String,
    val sessionStartedAt: String? = null,
    val sessionCompletedAt: String? = null,
    val restStops: List<FootActivityRestStopResponseDto> = emptyList()
)

data class FootActivityParticipantProfileResponseDto(
    val id: String,
    val participantId: String,
    val userId: String,
    val fullName: String,
    val fitnessLevel: String,
    val preferredPace: String,
    val emergencyContact: String? = null,
    val medicalNotes: String? = null,
    val gearConfirmed: Boolean,
    val briefingAcknowledged: Boolean,
    val lastLatitude: Double? = null,
    val lastLongitude: Double? = null,
    val lastLocationAt: String? = null,
    val currentRestStopId: String? = null,
    val hasReachedEnd: Boolean
)

data class FootActivityLiveParticipantResponseDto(
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val lastLocationAt: String? = null,
    val currentRestStopId: String? = null,
    val currentRestStopName: String? = null,
    val hasReachedEnd: Boolean,
    val fitnessLevel: String
)

data class FootActivityLiveStatusResponseDto(
    val eventId: String,
    val sessionStatus: String,
    val sessionStartedAt: String? = null,
    val approvedParticipantCount: Int,
    val atRestStopCount: Int,
    val completedCount: Int,
    val detail: FootActivityDetailResponseDto,
    val participants: List<FootActivityLiveParticipantResponseDto> = emptyList()
)

data class FootActivityCompletionSummaryResponseDto(
    val eventId: String,
    val eventTitle: String,
    val mode: String,
    val totalDistanceKm: Double,
    val durationMinutes: Int,
    val earnedBadgeCodes: List<String> = emptyList(),
    val newBonds: List<UserRideBondResponseDto> = emptyList(),
    val totalXpEarned: Int = 0
)

data class MotorRideRestStopResponseDto(
    val id: String,
    val orderIndex: Int,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val geofenceRadiusMeters: Int,
    val plannedArrivalOffsetMinutes: Int? = null,
    val minStopDurationMinutes: Int,
    val facilities: List<String> = emptyList()
)

data class MotorRideDetailResponseDto(
    val id: String,
    val eventId: String,
    val maxRiders: Int,
    val maxTotalPeople: Int,
    val maxPillionPerBike: Int,
    val minGroupSizeToStart: Int,
    val minEngineCc: Int? = null,
    val maxEngineCc: Int? = null,
    val allowedBikeTypes: List<String> = emptyList(),
    val paceLevel: String = "",
    val formationRule: String = "",
    val requireFullLicense: Boolean = false,
    val requireHelmetIntercom: Boolean = false,
    val safetyBriefingRequired: Boolean = false,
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
    val sessionStatus: String = "",
    val sessionStartedAt: String? = null,
    val sessionCompletedAt: String? = null,
    val restStops: List<MotorRideRestStopResponseDto> = emptyList()
)

data class MotorRideParticipantProfileResponseDto(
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

data class MotorRideLiveParticipantResponseDto(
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

data class MotorRideLiveStatusResponseDto(
    val eventId: String,
    val sessionStatus: String,
    val sessionStartedAt: String? = null,
    val approvedRiderCount: Int = 0,
    val atRestStopCount: Int = 0,
    val completedCount: Int = 0,
    val detail: MotorRideDetailResponseDto,
    val participants: List<MotorRideLiveParticipantResponseDto> = emptyList()
)

data class UserRideBondResponseDto(
    val id: String,
    val eventId: String,
    val partnerUserId: String,
    val partnerFullName: String,
    val partnerAvatarUrl: String? = null,
    val bondScore: Int,
    val completedAt: String
)

data class MotorRideCompletionSummaryResponseDto(
    val eventId: String,
    val eventTitle: String,
    val totalDistanceKm: Double,
    val durationMinutes: Int,
    val earnedBadgeCodes: List<String> = emptyList(),
    val newBonds: List<UserRideBondResponseDto> = emptyList(),
    val totalXpEarned: Int = 0
)

data class CreateTeamRequestDto(
    val name: String,
    val description: String,
    val logoUrl: String?,
    val sportType: String,
    val city: String,
    val district: String,
    val level: String,
    val maxPlayerCount: Int,
    val openPositions: String
)

data class CreateTeamJoinRequestDto(
    val message: String,
    val preferredPosition: String
)

data class CreateReservationRequestDto(
    val venueId: String,
    val slotId: String,
    val eventId: String? = null
)

data class CreateVenueSlotRequestDto(
    val startTime: String,
    val endTime: String,
    val price: Double
)


data class CreateVenueSlotScheduleRequestDto(
    val startDate: String,
    val endDate: String,
    val opensAt: String,
    val closesAt: String,
    val slotMinutes: Int,
    val price: Double,
    val daysOfWeek: List<Int> = emptyList(),
    val weekendMultiplier: Double = 1.0,
    val eveningMultiplier: Double = 1.0,
    val eveningStartsAt: String? = null
)

data class CopyVenueSlotScheduleRequestDto(val sourceWeekStart: String, val targetWeekStart: String)

data class SetVenueSlotAvailabilityRequestDto(
    val isAvailable: Boolean
)

data class CreateEventInvitationRequestDto(
    val invitedUserId: String,
    val message: String? = null
)

data class CreateEventInvitesRequestDto(
    val userIds: List<String>,
    val message: String? = null
)

data class CreateEventShareLinkRequestDto(
    val message: String? = null
)

data class CreateReviewRequestDto(
    val reviewedUserId: String?,
    val venueId: String?,
    val eventId: String?,
    val reservationId: String?,
    val rating: Int,
    val comment: String
)

data class RegisterDeviceTokenRequestDto(
    val token: String,
    val platform: String,
    val deviceName: String
)

data class RemoveDeviceTokenRequestDto(
    val token: String
)

data class NotificationResponseDto(
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val category: String,
    val data: Map<String, String> = emptyMap(),
    val isRead: Boolean,
    val createdAt: String
)

data class NotificationSummaryResponseDto(
    val unreadCount: Int,
    val unreadByCategory: Map<String, Int> = emptyMap()
)

data class NotificationPreferencesDto(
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

data class UpdateNotificationTypeMuteRequestDto(val isMuted: Boolean)

data class CreateComplaintRequestDto(
    val targetUserId: String? = null,
    val eventId: String? = null,
    val venueId: String? = null,
    val postId: String? = null,
    val postCommentId: String? = null,
    val clubId: String? = null,
    val chatRoomId: String? = null,
    val chatMessageId: String? = null,
    val targetType: String,
    val reason: String,
    val description: String
)

data class ComplaintResponseDto(
    val id: String,
    val targetType: String,
    val targetUserId: String?,
    val eventId: String?,
    val venueId: String?,
    val postId: String?,
    val postCommentId: String?,
    val clubId: String?,
    val chatRoomId: String?,
    val chatMessageId: String?,
    val reason: String,
    val description: String,
    val status: String,
    val createdAt: String
)

data class ReviewResponseDto(
    val id: String,
    val reviewerUserId: String,
    val reviewedUserId: String?,
    val venueId: String?,
    val eventId: String?,
    val rating: Int,
    val comment: String,
    val reviewerUser: UserSummaryDto,
    val createdAt: String
)

data class UserSummaryDto(
    val id: String,
    val fullName: String,
    val avatarUrl: String?
)

data class UserResponseDto(
    val id: String,
    val fullName: String,
    val firstName: String? = null,
    val lastName: String? = null,
    val username: String? = null,
    val email: String,
    val phone: String,
    val avatarUrl: String?,
    val coverImageUrl: String? = null,
    val bio: String? = null,
    val birthDate: String? = null,
    val city: String? = null,
    val district: String? = null,
    val gender: String? = null,
    val interests: List<String>? = null,
    val activityPreferences: List<String>? = null,
    val purposePreferences: List<String>? = null,
    val socialLinks: Map<String, String>? = null,
    val isEmailVerified: Boolean? = null,
    val isPhoneVerified: Boolean? = null,
    val isOnboardingCompleted: Boolean? = null,
    val profileCompletionPercent: Int? = null,
    val trustScore: Int?,
    val rating: Double?,
    val joinedEventCount: Int?,
    val createdEventCount: Int?,
    val followerCount: Int? = null,
    val followingCount: Int? = null,
    val friendCount: Int? = null,
    val postCount: Int? = null,
    val storyCount: Int? = null,
    val role: String?,
    val profileVisibility: String? = null,
    val joinedEventsVisibility: String? = null,
    val createdEventsVisibility: String? = null,
    val showPastEvents: Boolean? = null,
    val showActiveEvents: Boolean? = null,
    val messagePermission: String? = null,
    val defaultPostVisibility: String? = null,
    val defaultStoryVisibility: String? = null,
    val showMutualEvents: Boolean? = null,
    val showOnlineStatus: Boolean? = null,
    val showReadReceipts: Boolean? = null,
    val relationshipStatus: String? = null,
    val canViewFullProfile: Boolean? = null,
    val canViewProfile: Boolean? = null,
    val canViewPosts: Boolean? = null,
    val canViewStories: Boolean? = null,
    val canViewJoinedEvents: Boolean? = null,
    val canViewCreatedEvents: Boolean? = null,
    val canMessage: Boolean? = null,
    val canSendMessage: Boolean? = null,
    val isPrivate: Boolean? = null,
    val isBlocked: Boolean? = null,
    val isBlockedByCurrentUser: Boolean? = null,
    val hasBlockedCurrentUser: Boolean? = null,
    val mutualFriendsCount: Int? = null,
    val hasActiveStory: Boolean? = null,
    val hasUnviewedStory: Boolean? = null,
    val activeStoryCount: Int? = null,
    val gamification: GamificationSummaryResponseDto? = null
)

data class ProfilePermissionsResponseDto(
    val canViewProfile: Boolean? = null,
    val canViewPosts: Boolean? = null,
    val canViewStories: Boolean? = null,
    val canViewJoinedEvents: Boolean? = null,
    val canViewCreatedEvents: Boolean? = null,
    val canViewFollowers: Boolean? = null,
    val canViewFollowing: Boolean? = null,
    val canViewMutualFriends: Boolean? = null,
    val canViewBadges: Boolean? = null,
    val canMessage: Boolean? = null,
    val canFollow: Boolean? = null,
    val canBlock: Boolean? = null,
    val canReport: Boolean? = null
)

data class ProfileStatsResponseDto(
    val followersCount: Int? = null,
    val followingCount: Int? = null,
    val friendsCount: Int? = null,
    val postsCount: Int? = null,
    val storiesCount: Int? = null,
    val joinedEventsCount: Int? = null,
    val createdEventsCount: Int? = null,
    val clubsCount: Int? = null,
    val badgesCount: Int? = null,
    val activeEventsCount: Int? = null,
    val pastEventsCount: Int? = null
)

data class ProfileMutualSummaryResponseDto(
    val friendsCount: Int? = null,
    val eventsCount: Int? = null,
    val clubsCount: Int? = null,
    val friendsPreview: List<UserMiniResponseDto>? = null
)

data class ProfileCompletionResponseDto(
    val completionPercent: Int,
    val missingFields: List<String>? = null,
    val nextSuggestion: String? = null
)

data class ProfileDetailResponseDto(
    val userId: String,
    val username: String? = null,
    val fullName: String,
    val profileImageUrl: String? = null,
    val coverImageUrl: String? = null,
    val bio: String? = null,
    val city: String? = null,
    val district: String? = null,
    val gender: String? = null,
    val birthDate: String? = null,
    val age: Int? = null,
    val memberSince: String? = null,
    val isPrivate: Boolean? = null,
    val canViewProfile: Boolean? = null,
    val relationshipStatus: String? = null,
    val isFollowing: Boolean? = null,
    val isFollower: Boolean? = null,
    val isFriend: Boolean? = null,
    val hasPendingFollowRequest: Boolean? = null,
    val hasIncomingFollowRequest: Boolean? = null,
    val isBlockedByMe: Boolean? = null,
    val hasBlockedMe: Boolean? = null,
    val message: String? = null,
    val shareUrl: String? = null,
    val trustScore: Int? = null,
    val trustScoreLabel: String? = null,
    val interests: List<String>? = null,
    val activityPreferences: List<String>? = null,
    val socialLinks: Map<String, String>? = null,
    val permissions: ProfilePermissionsResponseDto? = null,
    val stats: ProfileStatsResponseDto? = null,
    val gamification: GamificationSummaryResponseDto? = null,
    val mutual: ProfileMutualSummaryResponseDto? = null,
    val profileCompletion: ProfileCompletionResponseDto? = null
)

data class ProfileEventsSectionResponseDto(
    val upcomingJoined: List<EventListItemResponseDto>? = null,
    val pastJoined: List<EventListItemResponseDto>? = null,
    val created: List<EventListItemResponseDto>? = null
)

data class BadgeResponseDto(
    val id: String,
    val code: String,
    val name: String,
    val description: String,
    val category: String,
    val iconUrl: String? = null,
    val color: String? = null,
    val isEarned: Boolean? = null,
    val earnedAt: String? = null,
    val isSeen: Boolean? = null,
    val isSecret: Boolean? = null
)

data class GamificationSummaryResponseDto(
    val userId: String,
    val totalXp: Int,
    val level: Int,
    val levelName: String,
    val currentLevelMinXp: Int,
    val nextLevelXp: Int? = null,
    val progressToNextLevelPercent: Int,
    val earnedBadgeCount: Int,
    val unseenBadgeCount: Int,
    val featuredBadges: List<BadgeResponseDto>? = null
)

data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: String,
    val user: UserResponseDto,
    val requiresVerification: Boolean? = null,
    val verificationChannel: String? = null
)

data class CategoryResponseDto(
    val id: String,
    val name: String,
    val slug: String,
    val type: String,
    val iconName: String
)

data class EventListItemResponseDto(
    val id: String,
    val clubId: String? = null,
    val clubName: String? = null,
    val title: String,
    val categoryName: String,
    val categoryIconName: String,
    val organizerName: String,
    val organizerRating: Double?,
    val coverImageUrl: String?,
    val city: String,
    val district: String,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val startDate: String,
    val endDate: String,
    val maxParticipants: Int,
    val currentParticipants: Int,
    val remainingParticipantCount: Int,
    val pricePerPerson: Double,
    val requiresApproval: Boolean,
    val level: String,
    val status: String,
    val isJoinedByCurrentUser: Boolean,
    val waitlistCount: Int,
    val isInWaitlistByCurrentUser: Boolean,
    val distanceKm: Double?,
    val recurrenceGroupId: String? = null,
    val recurrenceIndex: Int = 0,
    val isBoosted: Boolean = false,
    val boostEndsAt: String? = null
)

data class EventDetailResponseDto(
    val id: String,
    val clubId: String? = null,
    val clubName: String? = null,
    val title: String,
    val description: String,
    val category: CategoryResponseDto,
    val organizer: UserResponseDto,
    val coverImageUrl: String?,
    val city: String,
    val district: String,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val startDate: String,
    val endDate: String,
    val maxParticipants: Int,
    val currentParticipants: Int,
    val pricePerPerson: Double,
    val requiresApproval: Boolean,
    val level: String,
    val status: String,
    val sportDetails: SportDetailsResponseDto?,
    val motorRideDetails: MotorRideDetailResponseDto? = null,
    val footActivityDetails: FootActivityDetailResponseDto? = null,
    val participants: List<EventParticipantResponseDto>,
    val waitlistCount: Int,
    val isInWaitlistByCurrentUser: Boolean,
    val distanceKm: Double?,
    val friendsGoing: EventFriendGoingResponseDto? = null,
    val canInviteFriends: Boolean? = null,
    val canShare: Boolean? = null,
    val myInviteStatus: String? = null,
    val recurrenceGroupId: String? = null,
    val recurrenceIndex: Int = 0
)

data class SportDetailsResponseDto(
    val matchType: String,
    val missingPlayerCount: Int,
    val skillLevel: String,
    val venueId: String?,
    val venueName: String?
)

data class EventParticipantResponseDto(
    val id: String,
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val status: String,
    val joinedAt: String,
    val checkedInAt: String? = null,
    val isCheckedIn: Boolean = false
)

data class EventCheckInResponseDto(
    val participantUserId: String,
    val eventId: String,
    val checkedInAt: String,
    val alreadyCheckedIn: Boolean = false
)

data class AiEventAssistantRequestDto(
    val prompt: String,
    val mode: String = "announcement"
)

data class TeamMemberResponseDto(
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val role: String,
    val joinedAt: String
)

data class TeamListItemResponseDto(
    val id: String,
    val name: String,
    val sportType: String,
    val city: String,
    val district: String,
    val captainName: String,
    val playerCount: Int,
    val maxPlayerCount: Int,
    val level: String,
    val openPositions: String,
    val logoUrl: String?,
    val isRecruiting: Boolean
)

data class TeamDetailResponseDto(
    val id: String,
    val name: String,
    val description: String,
    val logoUrl: String?,
    val sportType: String,
    val city: String,
    val district: String,
    val captainName: String,
    val playerCount: Int,
    val maxPlayerCount: Int,
    val level: String,
    val openPositions: String,
    val members: List<TeamMemberResponseDto>,
    val isRecruiting: Boolean
)

data class VenueSlotResponseDto(
    val id: String,
    val startTime: String,
    val endTime: String,
    val price: Double,
    val isAvailable: Boolean,
    val isReserved: Boolean
)

data class VenueListItemResponseDto(
    val id: String,
    val name: String,
    val type: String,
    val city: String,
    val district: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String?,
    val rating: Double?,
    val pricePerHour: Double?,
    val hasAvailableSlotToday: Boolean,
    val distanceKm: Double?,
    val approvalStatus: String? = null,
    val isVerified: Boolean = false,
    val hasOwnershipProof: Boolean = false,
    val isFavoriteByCurrentUser: Boolean = false,
    val ownershipProofUrl: String? = null,
    val ownershipProofDocumentType: String? = null,
    val ownershipProofExpiresAt: String? = null,
    val verificationNote: String? = null
)

data class VenueDetailResponseDto(
    val id: String,
    val name: String,
    val type: String,
    val description: String,
    val city: String,
    val district: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String?,
    val galleryImageUrls: List<String> = emptyList(),
    val amenities: List<String> = emptyList(),
    val rules: List<String> = emptyList(),
    val rating: Double?,
    val pricePerHour: Double?,
    val availableSlots: List<VenueSlotResponseDto>,
    val distanceKm: Double?,
    val approvalStatus: String? = null,
    val isVerified: Boolean = false,
    val hasOwnershipProof: Boolean = false,
    val isFavoriteByCurrentUser: Boolean = false,
    val ownershipProofUrl: String? = null,
    val ownershipProofFileName: String? = null,
    val ownershipProofDocumentType: String? = null,
    val ownershipProofExpiresAt: String? = null,
    val verificationNote: String? = null,
    val submittedForReviewAt: String? = null,
    val approvedAt: String? = null,
    val rejectedAt: String? = null
)

data class CreateVenueRequestDto(
    val name: String,
    val type: String,
    val description: String,
    val city: String,
    val district: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String?,
    val galleryImageUrls: List<String> = emptyList(),
    val amenities: List<String> = emptyList(),
    val rules: List<String> = emptyList(),
    val pricePerHour: Double
)

data class RejectVenueRequestDto(
    val reason: String
)

data class ReservationResponseDto(
    val id: String,
    val venueId: String,
    val venueName: String,
    val slotId: String,
    val eventId: String? = null,
    val startTime: String,
    val endTime: String,
    val totalAmount: Double,
    val depositAmount: Double,
    val remainingAmount: Double,
    val status: String,
    val paymentStatus: String,
    val entryCode: String? = null,
    val checkInQrPayload: String? = null,
    val checkedInAt: String? = null
)

data class ReservationDetailResponseDto(
    val id: String,
    val venueId: String,
    val venueName: String,
    val slotId: String,
    val eventId: String? = null,
    val startTime: String,
    val endTime: String,
    val totalAmount: Double,
    val depositAmount: Double,
    val remainingAmount: Double,
    val status: String,
    val paymentStatus: String,
    val isCustomer: Boolean,
    val isVenueOwner: Boolean,
    val canCancel: Boolean,
    val canCollectRemainingPayment: Boolean,
    val canComplete: Boolean,
    val canMarkNoShow: Boolean,
    val canManualRefund: Boolean,
    val canCheckIn: Boolean = false,
    val canReview: Boolean = false,
    val payments: List<ReservationPaymentResponseDto> = emptyList(),
    val history: List<ReservationHistoryResponseDto> = emptyList()
)

data class ReservationPaymentResponseDto(
    val id: String,
    val amount: Double,
    val status: String,
    val provider: String,
    val createdAt: String
)

data class EventInvitationResponseDto(
    val id: String,
    val eventId: String,
    val eventTitle: String,
    val eventCoverImageUrl: String? = null,
    val eventStartsAt: String? = null,
    val eventCity: String? = null,
    val eventDistrict: String? = null,
    val invitedUserId: String? = null,
    val invitedUserName: String? = null,
    val invitedUserAvatarUrl: String? = null,
    val invitedByUserId: String,
    val invitedByFullName: String,
    val invitedByUsername: String? = null,
    val invitedByAvatarUrl: String? = null,
    val inviteType: String? = null,
    val message: String?,
    val status: String,
    val shareUrl: String? = null,
    val createdAt: String,
    val expiresAt: String? = null
)

data class EventInviteBulkResponseDto(
    val items: List<EventInvitationResponseDto>? = null,
    val skippedUserIds: List<String>? = null
)

data class EventShareLinkResponseDto(
    val shareUrl: String,
    val deepLink: String,
    val shareText: String,
    val eventId: String,
    val shareToken: String
)

data class UserMiniResponseDto(
    val id: String,
    val username: String? = null,
    val fullName: String,
    val profileImageUrl: String? = null
)

data class EventFriendGoingResponseDto(
    val friendsCount: Int? = null,
    val friends: List<UserMiniResponseDto>? = null
)

data class VenueOwnerDashboardResponseDto(
    val venueCount: Int,
    val activeSlotCount: Int,
    val todayReservationCount: Int,
    val upcomingReservationCount: Int,
    val confirmedReservationCount: Int,
    val pendingPaymentCount: Int,
    val cancelledReservationCount: Int,
    val monthlyRevenueEstimate: Double,
    val averageOccupancyRate: Double,
    val topVenue: VenueOwnerTopVenueResponseDto?,
    val revenueTrend: List<VenueOwnerRevenuePointResponseDto>,
    val statusBreakdown: List<VenueOwnerStatusBreakdownResponseDto>,
    val venues: List<VenueOwnerVenueResponseDto>,
    val recentReservations: List<VenueOwnerReservationResponseDto>
)

data class VenueOwnerVenueResponseDto(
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
    val approvalStatus: String? = null,
    val isVerified: Boolean = false,
    val hasOwnershipProof: Boolean = false,
    val ownershipProofDocumentType: String? = null,
    val ownershipProofExpiresAt: String? = null,
    val verificationNote: String? = null
)

data class VenueOwnerReservationResponseDto(
    val id: String,
    val venueId: String,
    val venueName: String,
    val startTime: String,
    val endTime: String,
    val totalAmount: Double,
    val status: String,
    val paymentStatus: String
)

data class VenueOwnerRevenuePointResponseDto(
    val label: String,
    val revenue: Double
)

data class VenueOwnerStatusBreakdownResponseDto(
    val status: String,
    val count: Int
)

data class VenueOwnerTopVenueResponseDto(
    val venueId: String,
    val venueName: String,
    val revenue: Double,
    val reservationCount: Int
)

data class VenueOwnerReservationOperationResponseDto(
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
    val latestOperationType: String?,
    val latestOperationAt: String?,
    val history: List<ReservationHistoryResponseDto> = emptyList()
)

data class CancelVenueOwnerReservationRequestDto(
    val reason: String?
)

data class MarkVenueOwnerReservationNoShowRequestDto(
    val note: String?
)

data class ManualRefundVenueOwnerReservationRequestDto(
    val amount: Double,
    val reason: String?
)

data class ReservationHistoryResponseDto(
    val id: String,
    val reservationId: String,
    val userId: String?,
    val operationType: String,
    val note: String,
    val previousStatus: String?,
    val newStatus: String?,
    val createdAt: String
)

data class VenueOwnerCalendarDayResponseDto(
    val date: String,
    val reservationCount: Int,
    val confirmedCount: Int,
    val pendingPaymentCount: Int,
    val revenue: Double
)

data class RelationshipResponseDto(
    val userId: String,
    val status: String,
    val canMessage: Boolean,
    val isBlockedByCurrentUser: Boolean,
    val hasBlockedCurrentUser: Boolean
)

data class FollowRequestResponseDto(
    val id: String,
    val followerUserId: String,
    val followerFullName: String,
    val followerAvatarUrl: String?,
    val followingUserId: String,
    val status: String,
    val requestedAt: String
)

data class BlockUserRequestDto(
    val reason: String? = null
)

data class CreatePostRequestDto(
    val text: String,
    val visibility: String = "Public",
    val eventId: String? = null,
    val clubId: String? = null,
    val media: List<CreatePostMediaRequestDto> = emptyList()
)

data class CreatePostMediaRequestDto(
    val type: String,
    val url: String,
    val thumbnailUrl: String? = null
)

data class SocialMediaUploadResponseDto(
    val url: String,
    val type: String,
    val thumbnailUrl: String? = null,
    val contentType: String
)

data class CreatePostCommentRequestDto(
    val text: String,
    val parentCommentId: String? = null
)

data class CreateStoryRequestDto(
    val type: String = "Text",
    val text: String = "",
    val textContent: String? = null,
    val caption: String? = null,
    val mediaUrl: String? = null,
    val thumbnailUrl: String? = null,
    val backgroundColor: String? = null,
    val textColor: String? = null,
    val fontStyle: String? = null,
    val visibility: String = "Everyone"
)

data class ReactStoryRequestDto(
    val type: String = "Like",
    val reactionType: String? = null
)

data class ReplyStoryRequestDto(
    val text: String
)

data class CreateClubRequestDto(
    val name: String,
    val description: String,
    val avatarUrl: String? = null,
    val coverImageUrl: String? = null,
    val visibility: String = "Public",
    val createChatRoom: Boolean = true
)

data class CreateClubJoinRequestDto(
    val message: String? = null
)

data class PostMediaResponseDto(
    val id: String,
    val type: String,
    val url: String,
    val thumbnailUrl: String?,
    val displayOrder: Int
)

data class PostCommentResponseDto(
    val id: String,
    val postId: String,
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val text: String,
    val parentCommentId: String?,
    val createdAt: String
)

data class PostResponseDto(
    val id: String,
    val authorUserId: String,
    val authorFullName: String,
    val authorAvatarUrl: String?,
    val eventId: String?,
    val eventTitle: String?,
    val clubId: String?,
    val clubName: String?,
    val text: String,
    val visibility: String,
    val likeCount: Int,
    val commentCount: Int,
    val shareCount: Int,
    val saveCount: Int,
    val isLikedByCurrentUser: Boolean,
    val isSavedByCurrentUser: Boolean,
    val media: List<PostMediaResponseDto>,
    val createdAt: String
)

data class PostLikeUserResponseDto(
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val relationshipStatus: String,
    val likedAt: String
)

data class StoryResponseDto(
    val id: String,
    val authorUserId: String,
    val authorFullName: String,
    val authorAvatarUrl: String?,
    val authorUsername: String? = null,
    val type: String,
    val text: String,
    val textContent: String? = null,
    val caption: String? = null,
    val mediaUrl: String?,
    val thumbnailUrl: String?,
    val backgroundColor: String? = null,
    val textColor: String? = null,
    val fontStyle: String? = null,
    val visibility: String,
    val viewCount: Int,
    val reactionCount: Int,
    val isViewedByCurrentUser: Boolean,
    val canView: Boolean? = null,
    val canReply: Boolean? = null,
    val canReact: Boolean? = null,
    val canDelete: Boolean? = null,
    val createdAt: String,
    val expiresAt: String,
    val user: StoryUserSummaryResponseDto? = null
)

data class StoryUserSummaryResponseDto(
    val id: String,
    val username: String? = null,
    val fullName: String,
    val profileImageUrl: String? = null
)

data class StoryFeedItemResponseDto(
    val user: StoryUserSummaryResponseDto,
    val hasUnviewedStory: Boolean,
    val storyCount: Int,
    val latestStoryAt: String,
    val stories: List<StoryResponseDto>
)

data class StoryFeedResponseDto(
    val items: List<StoryFeedItemResponseDto>,
    val page: Int,
    val pageSize: Int,
    val hasNext: Boolean
)

data class StoryViewerItemResponseDto(
    val viewer: StoryUserSummaryResponseDto,
    val viewedAt: String,
    val reaction: String? = null
)

data class StoryViewersResponseDto(
    val items: List<StoryViewerItemResponseDto>,
    val viewCount: Int,
    val page: Int,
    val pageSize: Int,
    val hasNext: Boolean
)

data class StoryReplyResultResponseDto(
    val storyId: String,
    val chatId: String,
    val messageId: String,
    val createdAt: String
)

data class SubscriptionPlanResponseDto(
    val code: String,
    val name: String,
    val description: String? = null,
    val priceMonthly: Double? = null,
    val priceYearly: Double? = null,
    val currency: String = "TRY",
    val highlightedFeatures: List<String>? = null
)

data class CurrentSubscriptionResponseDto(
    val code: String,
    val name: String,
    val status: String,
    val startedAt: String,
    val endsAt: String? = null
)

data class UsageCounterResponseDto(
    val featureCode: String,
    val used: Int,
    val limit: Int? = null,
    val period: String,
    val remaining: Int? = null
)

data class PremiumSummaryResponseDto(
    val currentPlan: CurrentSubscriptionResponseDto,
    val availablePlans: List<SubscriptionPlanResponseDto>,
    val usage: List<UsageCounterResponseDto>,
    @field:EntitlementsJson val entitlements: EntitlementsMap? = null
)

data class ClubPremiumSummaryResponseDto(
    val clubId: String,
    val currentPlan: CurrentSubscriptionResponseDto? = null,
    val usage: List<UsageCounterResponseDto> = emptyList(),
    @field:EntitlementsJson val entitlements: EntitlementsMap? = null
)

data class PaywallResponseDto(
    val featureCode: String,
    val requiredPlan: String? = null,
    val currentPlan: String,
    val title: String,
    val description: String,
    val ctaText: String,
    val used: Int? = null,
    val limit: Int? = null,
    val period: String? = null
)

data class RouteEventAccessResponseDto(
    val canCreateMapRoute: Boolean,
    val hasPremiumAccess: Boolean,
    val isClubOwner: Boolean,
    val isClubMember: Boolean,
    val accessSource: String,
    val paywall: PaywallResponseDto? = null
)

data class MockSubscribeRequestDto(val planCode: String)
data class StartTrPosPremiumPaymentRequestDto(val planCode:String,val billingPeriod:String="Monthly",val cardHolder:String,val cardNumber:String,val expMonth:String,val expYear:String,val cv2:String,val installment:Int=0)
data class TrPosPremiumPaymentSessionResponseDto(val orderId:String,val htmlContent:String)

data class EventOrganizerPremiumCapabilitiesResponseDto(
    val qrCheckIn: Boolean,
    val waitlistManagement: Boolean,
    val advancedStats: Boolean,
    val participantExport: Boolean,
    val noShowAnalysis: Boolean,
    val bulkInvite: Boolean,
    val bulkAnnouncement: Boolean,
    val aiEventAssistant: Boolean,
    val eventBoost: Boolean,
    val maxParticipantsLimit: Int,
    val monthlyEventCreateLimit: Int,
    val monthlyEventCreateUsed: Int,
    val isBoosted: Boolean,
    val boostEndsAt: String? = null,
    val currentPlanCode: String
)

data class EventAdvancedStatsResponseDto(
    val totalParticipants: Int,
    val approved: Int,
    val pending: Int,
    val rejected: Int,
    val cancelled: Int,
    val checkedIn: Int,
    val noShow: Int,
    val approvalRate: Double,
    val checkInRate: Double
)

data class ClubResponseDto(
    val id: String,
    val ownerUserId: String,
    val name: String,
    val slug: String,
    val description: String,
    val avatarUrl: String?,
    val coverImageUrl: String?,
    val visibility: String,
    val followerCount: Int,
    val memberCount: Int,
    val chatRoomId: String?,
    val isFollowedByCurrentUser: Boolean,
    val isFavoriteByCurrentUser: Boolean = false,
    val isMember: Boolean,
    val hasPendingJoinRequest: Boolean = false,
    val canManageMembers: Boolean = false,
    val canManageEvents: Boolean = false,
    val canSendAnnouncements: Boolean = false,
    val canViewAnalytics: Boolean = false,
    val currentUserMembershipRole: String? = null,
    val operationalStats: ClubOperationalStatsResponseDto? = null,
    val upcomingEvents: List<ClubCalendarEventResponseDto> = emptyList(),
    val members: List<ClubMemberResponseDto> = emptyList(),
    val pendingJoinRequests: List<ClubJoinRequestResponseDto> = emptyList(),
    val polls: List<ClubPollResponseDto> = emptyList(),
    val albumPreview: List<ClubAlbumItemResponseDto> = emptyList()
)

data class ClubPollResponseDto(
    val id: String,
    val question: String,
    val closesAt: String? = null,
    val isClosed: Boolean = false,
    val totalVoteCount: Int = 0,
    val selectedOptionId: String? = null,
    val options: List<ClubPollOptionResponseDto> = emptyList()
)

data class ClubPollOptionResponseDto(val id: String, val text: String, val voteCount: Int = 0)
data class CreateClubPollRequestDto(val question: String, val options: List<String>)
data class VoteClubPollRequestDto(val optionId: String)
data class ClubAlbumItemResponseDto(val postId: String, val mediaId: String, val url: String, val thumbnailUrl: String? = null, val caption: String = "", val createdAt: String = "")
data class CreateClubAlbumItemRequestDto(val url: String, val thumbnailUrl: String? = null, val caption: String? = null)
data class ConnectionSuggestionResponseDto(val userId: String, val fullName: String, val username: String? = null, val avatarUrl: String? = null, val mutualFriendCount: Int = 0, val sharedEventCount: Int = 0, val reason: String = "")

data class ClubMemberResponseDto(
    val userId: String,
    val fullName: String,
    val username: String?,
    val avatarUrl: String?,
    val role: String,
    val canManageMembers: Boolean = false,
    val canManageEvents: Boolean = false,
    val canSendAnnouncements: Boolean = false,
    val canViewAnalytics: Boolean = false,
    val joinedAt: String
)

data class ClubCalendarEventResponseDto(
    val id: String,
    val title: String,
    val startDate: String,
    val endDate: String,
    val currentParticipants: Int,
    val maxParticipants: Int,
    val recurrenceGroupId: String? = null,
    val recurrenceIndex: Int = 0
)

data class FavoritesResponseDto(val clubs: List<ClubResponseDto> = emptyList(), val venues: List<VenueListItemResponseDto> = emptyList())
data class TrustScoreAdjustmentResponseDto(val id: String, val delta: Int, val scoreAfter: Int, val reason: String, val sourceType: String, val createdAt: String)
data class TrustScoreAppealResponseDto(val id: String, val reason: String, val status: String, val adminNote: String? = null, val createdAt: String)
data class TrustScoreSummaryResponseDto(val score: Int, val label: String, val adjustments: List<TrustScoreAdjustmentResponseDto> = emptyList(), val appeals: List<TrustScoreAppealResponseDto> = emptyList())
data class CreateTrustScoreAppealRequestDto(val reason: String)
data class UpdateClubEventSeriesRequestDto(val title: String)

data class ClubOperationalStatsResponseDto(
    val pendingJoinRequestCount: Int,
    val moderatorCount: Int,
    val newMemberCountLast30Days: Int,
    val eventCount: Int,
    val upcomingEventCount: Int,
    val totalApprovedParticipantCount: Int,
    val activeWaitlistCount: Int,
    val checkedInParticipantCount: Int
)

data class ClubJoinRequestResponseDto(
    val id: String,
    val clubId: String,
    val userId: String,
    val fullName: String,
    val username: String?,
    val avatarUrl: String?,
    val message: String?,
    val status: String,
    val requestedAt: String,
    val respondedAt: String?
)

data class CheckInVenueOwnerReservationRequestDto(
    val entryCode: String
)

data class UpdateClubMemberRoleRequestDto(
    val role: String,
    val canManageMembers: Boolean? = null,
    val canManageEvents: Boolean? = null,
    val canSendAnnouncements: Boolean? = null,
    val canViewAnalytics: Boolean? = null
)

data class SendClubEventReminderRequestDto(val message: String? = null)

data class ClubEventReminderResponseDto(
    val clubId: String,
    val eventId: String,
    val notifiedParticipantCount: Int
)

fun UserResponseDto.toDomain() = User(
    id = id,
    fullName = fullName,
    firstName = firstName.orEmpty(),
    lastName = lastName.orEmpty(),
    username = username.orEmpty(),
    email = email,
    phone = phone,
    avatarUrl = ApiConfig.resolveMediaUrl(avatarUrl),
    coverImageUrl = ApiConfig.resolveMediaUrl(coverImageUrl),
    bio = bio.orEmpty(),
    birthDate = birthDate.orEmpty(),
    city = city.orEmpty(),
    district = district.orEmpty(),
    gender = gender.orEmpty(),
    interests = interests.orEmpty(),
    activityPreferences = activityPreferences.orEmpty(),
    purposePreferences = purposePreferences.orEmpty(),
    socialLinks = socialLinks.orEmpty(),
    isEmailVerified = isEmailVerified ?: false,
    isPhoneVerified = isPhoneVerified ?: false,
    isOnboardingCompleted = isOnboardingCompleted ?: true,
    profileCompletionPercent = profileCompletionPercent ?: 100,
    trustScore = trustScore ?: 80,
    rating = rating ?: 0.0,
    joinedEventCount = joinedEventCount ?: 0,
    createdEventCount = createdEventCount ?: 0,
    followerCount = followerCount ?: 0,
    followingCount = followingCount ?: 0,
    friendCount = friendCount ?: 0,
    postCount = postCount ?: 0,
    storyCount = storyCount ?: 0,
    role = role ?: "User",
    profileVisibility = profileVisibility ?: "Public",
    joinedEventsVisibility = joinedEventsVisibility ?: "Public",
    createdEventsVisibility = createdEventsVisibility ?: "Public",
    showPastEvents = showPastEvents ?: true,
    showActiveEvents = showActiveEvents ?: true,
    messagePermission = messagePermission ?: "Everyone",
    defaultPostVisibility = defaultPostVisibility ?: "Public",
    defaultStoryVisibility = defaultStoryVisibility ?: "Public",
    showMutualEvents = showMutualEvents ?: true,
    showOnlineStatus = showOnlineStatus ?: true,
    showReadReceipts = showReadReceipts ?: true,
    relationshipStatus = relationshipStatus ?: "None",
    canViewFullProfile = canViewFullProfile ?: true,
    canViewProfile = canViewProfile ?: canViewFullProfile ?: true,
    canViewPosts = canViewPosts ?: true,
    canViewStories = canViewStories ?: true,
    canViewJoinedEvents = canViewJoinedEvents ?: true,
    canViewCreatedEvents = canViewCreatedEvents ?: true,
    canMessage = canMessage ?: canSendMessage ?: false,
    canSendMessage = canSendMessage ?: canMessage ?: false,
    isPrivate = isPrivate ?: false,
    isBlocked = isBlocked ?: false,
    isBlockedByCurrentUser = isBlockedByCurrentUser ?: false,
    hasBlockedCurrentUser = hasBlockedCurrentUser ?: false,
    mutualFriendsCount = mutualFriendsCount ?: 0,
    hasActiveStory = hasActiveStory ?: false,
    hasUnviewedStory = hasUnviewedStory ?: false,
    activeStoryCount = activeStoryCount ?: 0,
    gamification = gamification?.toDomain()
)

fun BadgeResponseDto.toDomain() = Badge(
    id = id,
    code = code,
    name = name,
    description = description,
    category = category,
    iconUrl = iconUrl,
    color = color,
    isEarned = isEarned ?: false,
    earnedAt = earnedAt,
    isSeen = isSeen ?: true,
    isSecret = isSecret ?: false
)

fun ProfilePermissionsResponseDto.toDomain() = ProfilePermissions(
    canViewProfile = canViewProfile ?: true,
    canViewPosts = canViewPosts ?: true,
    canViewStories = canViewStories ?: true,
    canViewJoinedEvents = canViewJoinedEvents ?: true,
    canViewCreatedEvents = canViewCreatedEvents ?: true,
    canViewFollowers = canViewFollowers ?: true,
    canViewFollowing = canViewFollowing ?: true,
    canViewMutualFriends = canViewMutualFriends ?: false,
    canViewBadges = canViewBadges ?: true,
    canMessage = canMessage ?: false,
    canFollow = canFollow ?: true,
    canBlock = canBlock ?: true,
    canReport = canReport ?: true
)

fun ProfileStatsResponseDto.toDomain() = ProfileStats(
    followersCount = followersCount ?: 0,
    followingCount = followingCount ?: 0,
    friendsCount = friendsCount ?: 0,
    postsCount = postsCount ?: 0,
    storiesCount = storiesCount ?: 0,
    joinedEventsCount = joinedEventsCount ?: 0,
    createdEventsCount = createdEventsCount ?: 0,
    clubsCount = clubsCount ?: 0,
    badgesCount = badgesCount ?: 0,
    activeEventsCount = activeEventsCount ?: 0,
    pastEventsCount = pastEventsCount ?: 0
)

fun UserMiniResponseDto.toProfileUserMini() = ProfileUserMini(
    id = id,
    username = username.orEmpty(),
    fullName = fullName,
    profileImageUrl = ApiConfig.resolveMediaUrl(profileImageUrl)
)

fun ProfileMutualSummaryResponseDto.toDomain() = ProfileMutualSummary(
    friendsCount = friendsCount ?: 0,
    eventsCount = eventsCount ?: 0,
    clubsCount = clubsCount ?: 0,
    friendsPreview = friendsPreview.orEmpty().map { it.toProfileUserMini() }
)

fun ProfileCompletionResponseDto.toDomain() = ProfileCompletionInfo(
    completionPercent = completionPercent,
    missingFields = missingFields.orEmpty(),
    nextSuggestion = nextSuggestion
)

fun ProfileDetailResponseDto.toDomain() = ProfileDetail(
    userId = userId,
    username = username.orEmpty(),
    fullName = fullName,
    profileImageUrl = ApiConfig.resolveMediaUrl(profileImageUrl),
    coverImageUrl = ApiConfig.resolveMediaUrl(coverImageUrl),
    bio = bio.orEmpty(),
    city = city.orEmpty(),
    district = district.orEmpty(),
    gender = gender.orEmpty(),
    memberSince = memberSince.orEmpty(),
    age = age,
    isPrivate = isPrivate ?: false,
    canViewProfile = canViewProfile ?: true,
    relationshipStatus = relationshipStatus ?: "None",
    isFollowing = isFollowing ?: false,
    isFollower = isFollower ?: false,
    isFriend = isFriend ?: false,
    hasPendingFollowRequest = hasPendingFollowRequest ?: false,
    hasIncomingFollowRequest = hasIncomingFollowRequest ?: false,
    isBlockedByCurrentUser = isBlockedByMe ?: false,
    hasBlockedCurrentUser = hasBlockedMe ?: false,
    message = message,
    shareUrl = shareUrl,
    trustScore = trustScore ?: 0,
    trustScoreLabel = trustScoreLabel,
    interests = interests.orEmpty(),
    activityPreferences = activityPreferences.orEmpty(),
    socialLinks = socialLinks.orEmpty(),
    permissions = permissions?.toDomain() ?: ProfilePermissions(),
    stats = stats?.toDomain() ?: ProfileStats(),
    gamification = gamification?.toDomain(),
    mutual = mutual?.toDomain() ?: ProfileMutualSummary(),
    profileCompletion = profileCompletion?.toDomain()
)

fun ProfileEventsSectionResponseDto.toDomain() = ProfileEventsSection(
    upcomingJoined = upcomingJoined.orEmpty().map { it.toDomain() },
    pastJoined = pastJoined.orEmpty().map { it.toDomain() },
    created = created.orEmpty().map { it.toDomain() }
)

fun GamificationSummaryResponseDto.toDomain() = GamificationSummary(
    userId = userId,
    totalXp = totalXp,
    level = level,
    levelName = levelName,
    currentLevelMinXp = currentLevelMinXp,
    nextLevelXp = nextLevelXp,
    progressToNextLevelPercent = progressToNextLevelPercent,
    earnedBadgeCount = earnedBadgeCount,
    unseenBadgeCount = unseenBadgeCount,
    featuredBadges = featuredBadges.orEmpty().map { it.toDomain() }
)

fun User.toUpdateProfileRequest() = UpdateProfileRequestDto(
    fullName = fullName,
    phone = phone,
    avatarUrl = avatarUrl,
    coverImageUrl = coverImageUrl.ifBlank { null },
    bio = bio.ifBlank { null },
    interests = interests,
    profileVisibility = profileVisibility,
    joinedEventsVisibility = joinedEventsVisibility,
    createdEventsVisibility = createdEventsVisibility,
    showPastEvents = showPastEvents,
    showActiveEvents = showActiveEvents,
    messagePermission = messagePermission
)

fun CategoryResponseDto.toDomain() = EventCategory(
    id = id,
    name = name.toUiCategoryName(),
    slug = slug,
    type = type,
    iconName = iconName
)

fun EventListItemResponseDto.toDomain() = Event(
    id = id,
    clubId = clubId,
    clubName = clubName,
    recurrenceGroupId = recurrenceGroupId,
    recurrenceIndex = recurrenceIndex,
    title = title,
    description = "",
    category = categoryName.toUiCategoryName(),
    categoryIconName = categoryIconName,
    organizerId = "",
    organizerName = organizerName,
    organizerRating = organizerRating ?: 0.0,
    city = city,
    district = district,
    locationName = locationName,
    latitude = latitude,
    longitude = longitude,
    startDate = startDate.toDisplayDateTime(),
    endDate = endDate.toDisplayDateTime(),
    maxParticipants = maxParticipants,
    currentParticipants = currentParticipants,
    pricePerPerson = pricePerPerson,
    requiresApproval = requiresApproval,
    level = level.toUiEventLevel(),
    status = status.toUiEventStatus(),
    sportDetails = null,
    participants = emptyList(),
    participantIds = emptyList(),
    waitlistCount = waitlistCount,
    isInWaitlistByCurrentUser = isInWaitlistByCurrentUser,
    distanceKm = distanceKm,
    imageUrl = ApiConfig.resolveMediaUrl(coverImageUrl),
    isBoosted = isBoosted,
    boostEndsAt = boostEndsAt?.toDisplayDateTime()
)

fun EventDetailResponseDto.toDomain() = Event(
    id = id,
    clubId = clubId,
    clubName = clubName,
    recurrenceGroupId = recurrenceGroupId,
    recurrenceIndex = recurrenceIndex,
    title = title,
    description = description,
    category = category.name.toUiCategoryName(),
    categoryIconName = category.iconName,
    organizerId = organizer.id,
    organizerName = organizer.fullName,
    organizerRating = organizer.rating ?: 0.0,
    city = city,
    district = district,
    locationName = locationName,
    latitude = latitude,
    longitude = longitude,
    startDate = startDate.toDisplayDateTime(),
    endDate = endDate.toDisplayDateTime(),
    maxParticipants = maxParticipants,
    currentParticipants = currentParticipants,
    pricePerPerson = pricePerPerson,
    requiresApproval = requiresApproval,
    level = level.toUiEventLevel(),
    status = status.toUiEventStatus(),
    sportDetails = sportDetails?.toDomain(),
    motorRideDetail = motorRideDetails?.toDomain(),
    footActivityDetail = footActivityDetails?.toDomain(),
    participants = participants.map { it.toDomain() },
    participantIds = participants
        .filter { it.status.equals("Approved", ignoreCase = true) }
        .map { it.userId },
    waitlistCount = waitlistCount,
    isInWaitlistByCurrentUser = isInWaitlistByCurrentUser,
    distanceKm = distanceKm,
    friendsGoing = friendsGoing?.toDomain() ?: EventFriendsGoing(),
    canInviteFriends = canInviteFriends ?: false,
    canShare = canShare ?: false,
    myInviteStatus = myInviteStatus,
    imageUrl = ApiConfig.resolveMediaUrl(coverImageUrl)
)

fun EventParticipantResponseDto.toDomain() = EventParticipantSummary(
    id = id,
    userId = userId,
    fullName = fullName,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl),
    status = status,
    joinedAt = joinedAt.toDisplayDateTime(),
    checkedInAt = checkedInAt?.toDisplayDateTime(),
    isCheckedIn = isCheckedIn
)

fun SportDetailsResponseDto.toDomain() = SportDetails(
    matchType = matchType,
    missingPlayerCount = missingPlayerCount,
    skillLevel = skillLevel.toUiEventLevel(),
    venueId = venueId
)

fun TeamListItemResponseDto.toDomain() = Team(
    id = id,
    name = name,
    sportType = sportType.toUiCategoryName(),
    city = city,
    district = district,
    captainName = captainName,
    playerCount = playerCount,
    maxPlayerCount = maxPlayerCount,
    level = level.toUiTeamLevel(),
    openPositions = openPositions.toOpenPositionsList(),
    logoUrl = ApiConfig.resolveMediaUrl(logoUrl),
    description = "",
    isRecruiting = isRecruiting,
    members = emptyList(),
    memberIds = emptyList()
)

fun TeamDetailResponseDto.toDomain() = Team(
    id = id,
    name = name,
    sportType = sportType.toUiCategoryName(),
    city = city,
    district = district,
    captainName = captainName,
    playerCount = playerCount,
    maxPlayerCount = maxPlayerCount,
    level = level.toUiTeamLevel(),
    openPositions = openPositions.toOpenPositionsList(),
    logoUrl = ApiConfig.resolveMediaUrl(logoUrl),
    description = description,
    isRecruiting = isRecruiting,
    members = members.map { it.toDomain() },
    memberIds = members.map { it.userId }
)

fun TeamMemberResponseDto.toDomain() = TeamMemberSummary(
    userId = userId,
    fullName = fullName,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl),
    role = role,
    joinedAt = joinedAt.toDisplayDateTime()
)

fun Team.toCreateRequest() = CreateTeamRequestDto(
    name = name,
    description = description,
    logoUrl = logoUrl.ifBlank { null },
    sportType = sportType.toBackendSportType(),
    city = city,
    district = district,
    level = level.toBackendTeamLevel(),
    maxPlayerCount = maxPlayerCount,
    openPositions = openPositions.joinToString(", ")
)

fun VenueListItemResponseDto.toDomain() = Venue(
    id = id,
    name = name,
    type = type.toUiVenueType(),
    description = "",
    city = city,
    district = district,
    address = address,
    latitude = latitude,
    longitude = longitude,
    imageUrl = ApiConfig.resolveMediaUrl(imageUrl),
    rating = rating ?: 0.0,
    pricePerHour = pricePerHour ?: 0.0,
    isFavoriteByCurrentUser = isFavoriteByCurrentUser,
    hasAvailableSlotToday = hasAvailableSlotToday,
    availableSlots = emptyList(),
    distanceKm = distanceKm,
    approvalStatus = approvalStatus?.toUiVenueApprovalStatus().orEmpty(),
    isVerified = isVerified,
    hasOwnershipProof = hasOwnershipProof,
    ownershipProofUrl = ApiConfig.resolveNullableMediaUrl(ownershipProofUrl),
    ownershipProofDocumentType = ownershipProofDocumentType,
    ownershipProofExpiresAt = ownershipProofExpiresAt?.toDisplayDateTime(),
    verificationNote = verificationNote
)

fun VenueDetailResponseDto.toDomain() = Venue(
    id = id,
    name = name,
    type = type.toUiVenueType(),
    description = description,
    city = city,
    district = district,
    address = address,
    latitude = latitude,
    longitude = longitude,
    imageUrl = ApiConfig.resolveMediaUrl(imageUrl),
    rating = rating ?: 0.0,
    pricePerHour = pricePerHour ?: 0.0,
    isFavoriteByCurrentUser = isFavoriteByCurrentUser,
    hasAvailableSlotToday = availableSlots.any { it.isAvailable && !it.isReserved },
    availableSlots = availableSlots.map { it.toDomain() },
    distanceKm = distanceKm,
    approvalStatus = approvalStatus?.toUiVenueApprovalStatus().orEmpty(),
    isVerified = isVerified,
    hasOwnershipProof = hasOwnershipProof,
    ownershipProofUrl = ApiConfig.resolveNullableMediaUrl(ownershipProofUrl),
    ownershipProofFileName = ownershipProofFileName,
    ownershipProofDocumentType = ownershipProofDocumentType,
    ownershipProofExpiresAt = ownershipProofExpiresAt?.toDisplayDateTime(),
    verificationNote = verificationNote,
    galleryImageUrls = galleryImageUrls.map(ApiConfig::resolveMediaUrl),
    amenities = amenities,
    rules = rules
)

fun Venue.toCreateVenueRequestDto() = CreateVenueRequestDto(
    name = name,
    type = type.toBackendVenueType(),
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

fun VenueSlotResponseDto.toDomain() = VenueSlot(
    id = id,
    startTime = startTime.toDisplayTime(),
    endTime = endTime.toDisplayTime(),
    isAvailable = isAvailable && !isReserved,
    price = price,
    isReserved = isReserved,
    date = startTime.toDisplayDate(),
    startTimeIso = startTime,
    endTimeIso = endTime
)

fun ReservationResponseDto.toDomain(userId: String = "") = Reservation(
    id = id,
    venueId = venueId,
    venueName = venueName,
    eventId = eventId,
    userId = userId,
    startTime = startTime.toDisplayTime(),
    endTime = endTime.toDisplayTime(),
    date = startTime.toDisplayDate(),
    totalAmount = totalAmount,
    depositAmount = depositAmount,
    status = status.toUiReservationStatus(),
    paymentStatus = paymentStatus.toUiPaymentStatus(),
    entryCode = entryCode,
    checkInQrPayload = checkInQrPayload,
    checkedInAt = checkedInAt?.toDisplayDateTime()
)

data class UpdatePostRequestDto(
    val text: String,
    val visibility: String
)

fun ReservationDetailResponseDto.toDomain(userId: String = "") = com.example.domain.model.ReservationDetail(
    reservation = ReservationResponseDto(id, venueId, venueName, slotId, eventId, startTime, endTime, totalAmount, depositAmount, remainingAmount, status, paymentStatus).toDomain(userId),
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
    payments = payments.map { com.example.domain.model.ReservationPayment(it.id, it.amount, it.status.toUiPaymentStatus(), it.provider, it.createdAt.toDisplayDateTime()) },
    history = history.map { it.toDomain() }
)

fun Event.toCreateRequest(
    categoryId: String,
    motorRideDetails: CreateMotorRideDetailRequestDto? = null,
    footActivityDetails: CreateFootActivityDetailRequestDto? = null
) = CreateEventRequestDto(
    categoryId = categoryId,
    clubId = clubId,
    title = title,
    description = description,
    city = city,
    district = district,
    locationName = locationName,
    latitude = latitude,
    longitude = longitude,
    startDate = startDate.toApiIsoDateTime(),
    endDate = endDate.toApiIsoDateTime(),
    maxParticipants = maxParticipants,
    pricePerPerson = pricePerPerson,
    requiresApproval = requiresApproval,
    level = level.toBackendEventLevel(),
    repeatWeeks = repeatWeeks,
    sportDetails = sportDetails?.toCreateRequest(),
    motorRideDetails = motorRideDetails,
    footActivityDetails = footActivityDetails
)

fun SportDetails.toCreateRequest() = CreateEventSportDetailsRequestDto(
    matchType = matchType,
    missingPlayerCount = missingPlayerCount,
    skillLevel = skillLevel.toBackendEventLevel(),
    venueId = venueId
)

fun com.example.domain.model.CreateMotorRideDetail.toCreateRequest() = CreateMotorRideDetailRequestDto(
    maxRiders = maxRiders,
    maxTotalPeople = maxTotalPeople,
    maxPillionPerBike = maxPillionPerBike,
    minGroupSizeToStart = minGroupSizeToStart,
    minEngineCc = minEngineCc,
    maxEngineCc = maxEngineCc,
    allowedBikeTypes = allowedBikeTypes,
    paceLevel = paceLevel,
    formationRule = formationRule,
    requireFullLicense = requireFullLicense,
    requireHelmetIntercom = requireHelmetIntercom,
    safetyBriefingRequired = safetyBriefingRequired,
    rulesMarkdown = rulesMarkdown,
    startLatitude = startLatitude,
    startLongitude = startLongitude,
    startLabel = startLabel,
    endLatitude = endLatitude,
    endLongitude = endLongitude,
    endLabel = endLabel,
    routePolyline = routePolyline,
    totalDistanceKm = totalDistanceKm,
    estimatedDurationMinutes = estimatedDurationMinutes,
    restStops = restStops.map {
        CreateMotorRideRestStopRequestDto(
            orderIndex = it.orderIndex,
            name = it.name,
            latitude = it.latitude,
            longitude = it.longitude,
            geofenceRadiusMeters = it.geofenceRadiusMeters,
            plannedArrivalOffsetMinutes = it.plannedArrivalOffsetMinutes,
            minStopDurationMinutes = it.minStopDurationMinutes,
            facilities = it.facilities.ifEmpty { null }
        )
    }
)

fun com.example.domain.model.JoinMotorRideRequest.toDto() = JoinMotorRideRequestDto(
    motorcycleBrand = motorcycleBrand,
    motorcycleModel = motorcycleModel,
    engineCc = engineCc,
    bikeType = bikeType,
    pillionCount = pillionCount,
    pillionNames = pillionNames,
    experienceYears = experienceYears,
    hasIntercom = hasIntercom,
    emergencyContact = emergencyContact,
    medicalNotes = medicalNotes,
    gearConfirmed = gearConfirmed,
    briefingAcknowledged = briefingAcknowledged
)

fun MotorRideRestStopResponseDto.toDomain() = com.example.domain.model.RestStop(
    id = id,
    orderIndex = orderIndex,
    name = name,
    latitude = latitude.toDouble(),
    longitude = longitude.toDouble(),
    geofenceRadiusMeters = geofenceRadiusMeters,
    plannedArrivalOffsetMinutes = plannedArrivalOffsetMinutes,
    minStopDurationMinutes = minStopDurationMinutes,
    facilities = facilities
)

fun MotorRideDetailResponseDto.toDomain() = com.example.domain.model.MotorRideDetail(
    id = id,
    eventId = eventId,
    maxRiders = maxRiders,
    maxTotalPeople = maxTotalPeople,
    maxPillionPerBike = maxPillionPerBike,
    minGroupSizeToStart = minGroupSizeToStart,
    minEngineCc = minEngineCc,
    maxEngineCc = maxEngineCc,
    allowedBikeTypes = allowedBikeTypes,
    paceLevel = paceLevel,
    formationRule = formationRule,
    requireFullLicense = requireFullLicense,
    requireHelmetIntercom = requireHelmetIntercom,
    safetyBriefingRequired = safetyBriefingRequired,
    rulesMarkdown = rulesMarkdown,
    startLatitude = startLatitude.toDouble(),
    startLongitude = startLongitude.toDouble(),
    startLabel = startLabel,
    endLatitude = endLatitude.toDouble(),
    endLongitude = endLongitude.toDouble(),
    endLabel = endLabel,
    routePolyline = routePolyline,
    totalDistanceKm = totalDistanceKm.toDouble(),
    estimatedDurationMinutes = estimatedDurationMinutes,
    sessionStatus = sessionStatus,
    sessionStartedAt = sessionStartedAt?.toDisplayDateTime(),
    sessionCompletedAt = sessionCompletedAt?.toDisplayDateTime(),
    restStops = restStops.map { it.toDomain() }
)

fun MotorRideParticipantProfileResponseDto.toDomain() = com.example.domain.model.MotorRideParticipantProfile(
    id = id,
    participantId = participantId,
    userId = userId,
    fullName = fullName,
    motorcycleBrand = motorcycleBrand,
    motorcycleModel = motorcycleModel,
    engineCc = engineCc,
    bikeType = bikeType,
    pillionCount = pillionCount,
    pillionNames = pillionNames,
    experienceYears = experienceYears,
    hasIntercom = hasIntercom,
    gearConfirmed = gearConfirmed,
    briefingAcknowledged = briefingAcknowledged,
    lastLatitude = lastLatitude?.toDouble(),
    lastLongitude = lastLongitude?.toDouble(),
    lastLocationAt = lastLocationAt?.toDisplayDateTime(),
    currentRestStopId = currentRestStopId,
    hasReachedEnd = hasReachedEnd
)

fun MotorRideLiveParticipantResponseDto.toDomain() = com.example.domain.model.MotorRideLiveParticipant(
    userId = userId,
    fullName = fullName,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl),
    latitude = latitude?.toDouble(),
    longitude = longitude?.toDouble(),
    lastLocationAt = lastLocationAt?.toDisplayDateTime(),
    currentRestStopId = currentRestStopId,
    currentRestStopName = currentRestStopName,
    hasReachedEnd = hasReachedEnd,
    engineCc = engineCc,
    bikeType = bikeType
)

fun MotorRideLiveStatusResponseDto.toDomain() = com.example.domain.model.LiveStatus(
    eventId = eventId,
    sessionStatus = sessionStatus,
    sessionStartedAt = sessionStartedAt?.toDisplayDateTime(),
    approvedRiderCount = approvedRiderCount,
    atRestStopCount = atRestStopCount,
    completedCount = completedCount,
    detail = detail.toDomain(),
    participants = participants.map { it.toDomain() }
)

fun UserRideBondResponseDto.toDomain() = com.example.domain.model.UserRideBond(
    id = id,
    eventId = eventId,
    partnerUserId = partnerUserId,
    partnerFullName = partnerFullName,
    partnerAvatarUrl = ApiConfig.resolveNullableMediaUrl(partnerAvatarUrl),
    bondScore = bondScore,
    completedAt = completedAt.toDisplayDateTime()
)

fun MotorRideCompletionSummaryResponseDto.toDomain() = com.example.domain.model.CompletionSummary(
    eventId = eventId,
    eventTitle = eventTitle,
    totalDistanceKm = totalDistanceKm.toDouble(),
    durationMinutes = durationMinutes,
    earnedBadgeCodes = earnedBadgeCodes,
    newBonds = newBonds.map { it.toDomain() },
    totalXpEarned = totalXpEarned
)

fun com.example.domain.model.CreateFootActivityDetail.toCreateRequest() = CreateFootActivityDetailRequestDto(
    mode = mode,
    maxParticipants = maxParticipants,
    minGroupSizeToStart = minGroupSizeToStart,
    paceLevel = paceLevel,
    safetyBriefingRequired = safetyBriefingRequired,
    rulesMarkdown = rulesMarkdown,
    startLatitude = startLatitude,
    startLongitude = startLongitude,
    startLabel = startLabel,
    endLatitude = endLatitude,
    endLongitude = endLongitude,
    endLabel = endLabel,
    routePolyline = routePolyline,
    totalDistanceKm = totalDistanceKm,
    estimatedDurationMinutes = estimatedDurationMinutes,
    restStops = restStops.map {
        CreateFootActivityRestStopRequestDto(
            orderIndex = it.orderIndex,
            name = it.name,
            latitude = it.latitude,
            longitude = it.longitude,
            geofenceRadiusMeters = it.geofenceRadiusMeters,
            plannedArrivalOffsetMinutes = it.plannedArrivalOffsetMinutes,
            minStopDurationMinutes = it.minStopDurationMinutes,
            facilities = it.facilities.ifEmpty { null }
        )
    }
)

fun com.example.domain.model.JoinFootActivityRequest.toDto() = JoinFootActivityRequestDto(
    fitnessLevel = fitnessLevel,
    preferredPace = preferredPace,
    emergencyContact = emergencyContact,
    medicalNotes = medicalNotes,
    gearConfirmed = gearConfirmed,
    briefingAcknowledged = briefingAcknowledged
)

fun FootActivityRestStopResponseDto.toDomain() = com.example.domain.model.RestStop(
    id = id,
    orderIndex = orderIndex,
    name = name,
    latitude = latitude.toDouble(),
    longitude = longitude.toDouble(),
    geofenceRadiusMeters = geofenceRadiusMeters,
    plannedArrivalOffsetMinutes = plannedArrivalOffsetMinutes,
    minStopDurationMinutes = minStopDurationMinutes,
    facilities = facilities
)

fun FootActivityDetailResponseDto.toDomain() = com.example.domain.model.FootActivityDetail(
    id = id,
    eventId = eventId,
    mode = mode,
    maxParticipants = maxParticipants,
    minGroupSizeToStart = minGroupSizeToStart,
    paceLevel = paceLevel,
    safetyBriefingRequired = safetyBriefingRequired,
    rulesMarkdown = rulesMarkdown,
    startLatitude = startLatitude.toDouble(),
    startLongitude = startLongitude.toDouble(),
    startLabel = startLabel,
    endLatitude = endLatitude.toDouble(),
    endLongitude = endLongitude.toDouble(),
    endLabel = endLabel,
    routePolyline = routePolyline,
    totalDistanceKm = totalDistanceKm.toDouble(),
    estimatedDurationMinutes = estimatedDurationMinutes,
    sessionStatus = sessionStatus,
    sessionStartedAt = sessionStartedAt?.toDisplayDateTime(),
    sessionCompletedAt = sessionCompletedAt?.toDisplayDateTime(),
    restStops = restStops.map { it.toDomain() }
)

fun FootActivityParticipantProfileResponseDto.toDomain() = com.example.domain.model.FootActivityParticipantProfile(
    id = id,
    participantId = participantId,
    userId = userId,
    fullName = fullName,
    fitnessLevel = fitnessLevel,
    preferredPace = preferredPace,
    emergencyContact = emergencyContact,
    medicalNotes = medicalNotes,
    gearConfirmed = gearConfirmed,
    briefingAcknowledged = briefingAcknowledged,
    lastLatitude = lastLatitude?.toDouble(),
    lastLongitude = lastLongitude?.toDouble(),
    lastLocationAt = lastLocationAt?.toDisplayDateTime(),
    currentRestStopId = currentRestStopId,
    hasReachedEnd = hasReachedEnd
)

fun FootActivityLiveParticipantResponseDto.toDomain() = com.example.domain.model.FootActivityLiveParticipant(
    userId = userId,
    fullName = fullName,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl),
    latitude = latitude?.toDouble(),
    longitude = longitude?.toDouble(),
    lastLocationAt = lastLocationAt?.toDisplayDateTime(),
    currentRestStopId = currentRestStopId,
    currentRestStopName = currentRestStopName,
    hasReachedEnd = hasReachedEnd,
    fitnessLevel = fitnessLevel
)

fun FootActivityLiveStatusResponseDto.toDomain() = com.example.domain.model.FootActivityLiveStatus(
    eventId = eventId,
    sessionStatus = sessionStatus,
    sessionStartedAt = sessionStartedAt?.toDisplayDateTime(),
    approvedParticipantCount = approvedParticipantCount,
    atRestStopCount = atRestStopCount,
    completedCount = completedCount,
    detail = detail.toDomain(),
    participants = participants.map { it.toDomain() }
)

fun FootActivityCompletionSummaryResponseDto.toDomain() = com.example.domain.model.CompletionSummary(
    eventId = eventId,
    eventTitle = eventTitle,
    totalDistanceKm = totalDistanceKm.toDouble(),
    durationMinutes = durationMinutes,
    earnedBadgeCodes = earnedBadgeCodes,
    newBonds = newBonds.map { it.toDomain() },
    totalXpEarned = totalXpEarned,
    mode = mode
)

fun EventInvitationResponseDto.toDomain() = EventInvitation(
    id = id,
    eventId = eventId,
    eventTitle = eventTitle,
    eventCoverImageUrl = ApiConfig.resolveNullableMediaUrl(eventCoverImageUrl),
    eventStartsAt = eventStartsAt?.toDisplayDateTime().orEmpty(),
    eventCity = eventCity.orEmpty(),
    eventDistrict = eventDistrict.orEmpty(),
    invitedUserId = invitedUserId,
    invitedUserName = invitedUserName,
    invitedUserAvatarUrl = ApiConfig.resolveNullableMediaUrl(invitedUserAvatarUrl),
    invitedByUserId = invitedByUserId,
    invitedByUserName = invitedByFullName,
    invitedByUsername = invitedByUsername.orEmpty(),
    invitedByAvatarUrl = ApiConfig.resolveNullableMediaUrl(invitedByAvatarUrl),
    inviteType = inviteType ?: "InAppUserInvite",
    message = message,
    status = status,
    shareUrl = shareUrl,
    createdAt = createdAt.toDisplayDateTime(),
    expiresAt = expiresAt?.toDisplayDateTime()
)

fun EventShareLinkResponseDto.toDomain() = EventShareLink(
    shareUrl = shareUrl,
    deepLink = deepLink,
    shareText = shareText,
    eventId = eventId,
    shareToken = shareToken
)

fun EventFriendGoingResponseDto.toDomain() = EventFriendsGoing(
    friendsCount = friendsCount ?: 0,
    friends = friends.orEmpty().map { it.toDomain() }
)

fun UserMiniResponseDto.toDomain() = EventFriend(
    id = id,
    username = username.orEmpty(),
    fullName = fullName,
    profileImageUrl = ApiConfig.resolveNullableMediaUrl(profileImageUrl)
)

fun VenueOwnerDashboardResponseDto.toDomain() = VenueOwnerDashboard(
    venueCount = venueCount,
    activeSlotCount = activeSlotCount,
    todayReservationCount = todayReservationCount,
    upcomingReservationCount = upcomingReservationCount,
    confirmedReservationCount = confirmedReservationCount,
    pendingPaymentCount = pendingPaymentCount,
    cancelledReservationCount = cancelledReservationCount,
    monthlyRevenueEstimate = monthlyRevenueEstimate,
    averageOccupancyRate = averageOccupancyRate,
    topVenue = topVenue?.toDomain(),
    revenueTrend = revenueTrend.map { it.toDomain() },
    statusBreakdown = statusBreakdown.map { it.toDomain() },
    venues = venues.map { it.toDomain() },
    recentReservations = recentReservations.map { it.toDomain() }
)

fun VenueOwnerVenueResponseDto.toDomain() = VenueOwnerVenue(
    id = id,
    name = name,
    type = type.toUiVenueType(),
    isActive = isActive,
    totalSlots = totalSlots,
    reservedSlots = reservedSlots,
    pricePerHour = pricePerHour,
    occupancyRate = occupancyRate,
    upcomingReservationCount = upcomingReservationCount,
    todayRevenue = todayRevenue,
    approvalStatus = approvalStatus?.toUiVenueApprovalStatus().orEmpty(),
    isVerified = isVerified,
    hasOwnershipProof = hasOwnershipProof,
    ownershipProofDocumentType = ownershipProofDocumentType,
    ownershipProofExpiresAt = ownershipProofExpiresAt?.toDisplayDateTime(),
    verificationNote = verificationNote
)

fun VenueOwnerReservationResponseDto.toDomain() = VenueOwnerReservation(
    id = id,
    venueId = venueId,
    venueName = venueName,
    startTime = startTime.toDisplayTime(),
    endTime = endTime.toDisplayTime(),
    totalAmount = totalAmount,
    status = status.toUiReservationStatus(),
    paymentStatus = paymentStatus.toUiPaymentStatus()
)

fun VenueOwnerRevenuePointResponseDto.toDomain() = com.example.domain.model.VenueOwnerRevenuePoint(
    label = label,
    revenue = revenue
)

fun VenueOwnerStatusBreakdownResponseDto.toDomain() = com.example.domain.model.VenueOwnerStatusBreakdown(
    status = status.toUiReservationStatus(),
    count = count
)

fun VenueOwnerTopVenueResponseDto.toDomain() = com.example.domain.model.VenueOwnerTopVenue(
    venueId = venueId,
    venueName = venueName,
    revenue = revenue,
    reservationCount = reservationCount
)

fun VenueOwnerReservationOperationResponseDto.toDomain() = com.example.domain.model.VenueOwnerReservationOperation(
    id = id,
    venueId = venueId,
    venueName = venueName,
    customerUserId = customerUserId,
    customerFullName = customerFullName,
    startTime = startTime.toDisplayDateTime(),
    endTime = endTime.toDisplayDateTime(),
    totalAmount = totalAmount,
    depositAmount = depositAmount,
    remainingAmount = remainingAmount,
    status = status.toUiReservationStatus(),
    paymentStatus = paymentStatus.toUiPaymentStatus(),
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
    latestOperationType = latestOperationType?.toUiReservationOperationType(),
    latestOperationAt = latestOperationAt?.toDisplayDateTime(),
    history = history.map { it.toDomain() }
)

fun ReservationHistoryResponseDto.toDomain() = com.example.domain.model.ReservationHistory(
    id = id,
    reservationId = reservationId,
    userId = userId,
    operationType = operationType.toUiReservationOperationType(),
    note = note,
    previousStatus = previousStatus?.toUiReservationStatus(),
    newStatus = newStatus?.toUiReservationStatus(),
    createdAt = createdAt.toDisplayDateTime()
)

fun VenueOwnerCalendarDayResponseDto.toDomain() = com.example.domain.model.VenueOwnerCalendarDay(
    date = date.toDisplayDate(),
    reservationCount = reservationCount,
    confirmedCount = confirmedCount,
    pendingPaymentCount = pendingPaymentCount,
    revenue = revenue
)

fun PostMediaResponseDto.toDomain() = SocialPostMedia(
    id = id,
    type = type,
    url = ApiConfig.resolveMediaUrl(url),
    thumbnailUrl = ApiConfig.resolveNullableMediaUrl(thumbnailUrl)
)

fun PostResponseDto.toDomain() = SocialPost(
    id = id,
    authorUserId = authorUserId,
    authorFullName = authorFullName,
    authorAvatarUrl = ApiConfig.resolveNullableMediaUrl(authorAvatarUrl),
    eventId = eventId,
    eventTitle = eventTitle,
    clubId = clubId,
    clubName = clubName,
    text = text,
    visibility = visibility,
    likeCount = likeCount,
    commentCount = commentCount,
    shareCount = shareCount,
    saveCount = saveCount,
    isLikedByCurrentUser = isLikedByCurrentUser,
    isSavedByCurrentUser = isSavedByCurrentUser,
    media = media.sortedBy { it.displayOrder }.map { it.toDomain() },
    createdAt = createdAt.toDisplayDateTime()
)

fun StoryResponseDto.toDomain() = Story(
    id = id,
    authorUserId = authorUserId,
    authorFullName = authorFullName,
    authorAvatarUrl = ApiConfig.resolveNullableMediaUrl(authorAvatarUrl ?: user?.profileImageUrl),
    authorUsername = authorUsername ?: user?.username,
    type = type,
    text = text,
    textContent = textContent ?: text,
    caption = caption,
    mediaUrl = ApiConfig.resolveNullableMediaUrl(mediaUrl),
    thumbnailUrl = ApiConfig.resolveNullableMediaUrl(thumbnailUrl),
    backgroundColor = backgroundColor,
    textColor = textColor,
    fontStyle = fontStyle,
    visibility = visibility,
    viewCount = viewCount,
    reactionCount = reactionCount,
    isViewedByCurrentUser = isViewedByCurrentUser,
    canView = canView ?: true,
    canReply = canReply ?: false,
    canReact = canReact ?: false,
    canDelete = canDelete ?: false,
    createdAt = createdAt.toDisplayDateTime(),
    expiresAt = expiresAt.toDisplayDateTime()
)

fun StoryFeedItemResponseDto.toDomain() = StoryFeedGroup(
    userId = user.id,
    username = user.username.orEmpty(),
    fullName = user.fullName,
    profileImageUrl = ApiConfig.resolveNullableMediaUrl(user.profileImageUrl),
    hasUnviewedStory = hasUnviewedStory,
    storyCount = storyCount,
    stories = stories.map { it.toDomain() }
)

fun StoryViewerItemResponseDto.toDomain() = StoryViewerItem(
    userId = viewer.id,
    fullName = viewer.fullName,
    username = viewer.username,
    profileImageUrl = ApiConfig.resolveNullableMediaUrl(viewer.profileImageUrl),
    viewedAt = viewedAt.toDisplayDateTime(),
    reaction = reaction
)

fun PremiumSummaryResponseDto.toDomain() = PremiumSummary(
    currentPlan = currentPlan.toDomain(),
    availablePlans = availablePlans.map { it.toDomain() },
    usage = usage.map { it.toDomain() },
    entitlements = entitlements.orEmpty()
)

fun ClubPremiumSummaryResponseDto.toDomain() = com.example.domain.model.ClubPremiumSummary(
    clubId = clubId,
    currentPlan = currentPlan?.toDomain(),
    usage = usage.map { it.toDomain() },
    entitlements = entitlements.orEmpty()
)

fun CurrentSubscriptionResponseDto.toDomain() = CurrentPremiumPlan(
    code = code,
    name = name,
    status = status,
    startedAt = startedAt,
    endsAt = endsAt
)

fun SubscriptionPlanResponseDto.toDomain() = PremiumPlan(
    code = code,
    name = name,
    description = description,
    priceMonthly = priceMonthly,
    priceYearly = priceYearly,
    currency = currency,
    highlightedFeatures = highlightedFeatures.orEmpty()
)

fun UsageCounterResponseDto.toDomain() = PremiumUsageItem(
    featureCode = featureCode,
    used = used,
    limit = limit,
    period = period,
    remaining = remaining
)

fun PaywallResponseDto.toDomain() = PaywallInfo(
    featureCode = featureCode,
    requiredPlan = requiredPlan,
    currentPlan = currentPlan,
    title = title,
    description = description,
    ctaText = ctaText,
    used = used,
    limit = limit,
    period = period
)

fun RouteEventAccessResponseDto.toDomain() = RouteEventAccess(
    canCreateMapRoute = canCreateMapRoute,
    hasPremiumAccess = hasPremiumAccess,
    isClubOwner = isClubOwner,
    isClubMember = isClubMember,
    accessSource = accessSource,
    paywall = paywall?.toDomain()
)

fun EventOrganizerPremiumCapabilitiesResponseDto.toDomain() = EventOrganizerPremiumCapabilities(
    qrCheckIn = qrCheckIn,
    waitlistManagement = waitlistManagement,
    advancedStats = advancedStats,
    participantExport = participantExport,
    noShowAnalysis = noShowAnalysis,
    bulkInvite = bulkInvite,
    bulkAnnouncement = bulkAnnouncement,
    aiEventAssistant = aiEventAssistant,
    eventBoost = eventBoost,
    maxParticipantsLimit = maxParticipantsLimit,
    monthlyEventCreateLimit = monthlyEventCreateLimit,
    monthlyEventCreateUsed = monthlyEventCreateUsed,
    isBoosted = isBoosted,
    boostEndsAt = boostEndsAt,
    currentPlanCode = currentPlanCode
)

fun EventAdvancedStatsResponseDto.toDomain() = EventAdvancedStats(
    totalParticipants = totalParticipants,
    approved = approved,
    pending = pending,
    rejected = rejected,
    cancelled = cancelled,
    checkedIn = checkedIn,
    noShow = noShow,
    approvalRate = approvalRate,
    checkInRate = checkInRate
)

fun PostCommentResponseDto.toDomain() = PostComment(
    id = id,
    postId = postId,
    userId = userId,
    fullName = fullName,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl),
    text = text,
    parentCommentId = parentCommentId,
    createdAt = createdAt.toDisplayDateTime()
)

fun PostLikeUserResponseDto.toDomain() = PostLikeUser(
    userId = userId,
    fullName = fullName,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl),
    relationshipStatus = relationshipStatus,
    likedAt = likedAt.toDisplayDateTime()
)

fun FollowRequestResponseDto.toDomain() = FollowRequest(
    id = id,
    followerUserId = followerUserId,
    followerFullName = followerFullName,
    followerAvatarUrl = ApiConfig.resolveNullableMediaUrl(followerAvatarUrl),
    followingUserId = followingUserId,
    status = status,
    requestedAt = requestedAt.toDisplayDateTime()
)

fun SocialConnectionResponseDto.toDomain() = SocialConnection(
    userId = userId,
    fullName = fullName,
    username = username,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl),
    relationshipStatus = relationshipStatus,
    canMessage = canMessage
)

fun ClubResponseDto.toDomain() = Club(
    id = id,
    ownerUserId = ownerUserId,
    name = name,
    slug = slug,
    description = description,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl),
    coverImageUrl = ApiConfig.resolveNullableMediaUrl(coverImageUrl),
    visibility = visibility,
    followerCount = followerCount,
    memberCount = memberCount,
    chatRoomId = chatRoomId,
    isFollowedByCurrentUser = isFollowedByCurrentUser,
    isFavoriteByCurrentUser = isFavoriteByCurrentUser,
    isMember = isMember,
    hasPendingJoinRequest = hasPendingJoinRequest,
    canManageMembers = canManageMembers,
    canManageEvents = canManageEvents,
    canSendAnnouncements = canSendAnnouncements,
    canViewAnalytics = canViewAnalytics,
    currentUserMembershipRole = currentUserMembershipRole,
    operationalStats = operationalStats?.let {
        com.example.domain.model.ClubOperationalStats(
            pendingJoinRequestCount = it.pendingJoinRequestCount,
            moderatorCount = it.moderatorCount,
            newMemberCountLast30Days = it.newMemberCountLast30Days,
            eventCount = it.eventCount,
            upcomingEventCount = it.upcomingEventCount,
            totalApprovedParticipantCount = it.totalApprovedParticipantCount,
            activeWaitlistCount = it.activeWaitlistCount,
            checkedInParticipantCount = it.checkedInParticipantCount
        )
    },
    upcomingEvents = upcomingEvents.map {
        com.example.domain.model.ClubCalendarEvent(
            id = it.id,
            title = it.title,
            startDate = it.startDate.toDisplayDateTime(),
            endDate = it.endDate.toDisplayDateTime(),
            currentParticipants = it.currentParticipants,
            maxParticipants = it.maxParticipants,
            recurrenceGroupId = it.recurrenceGroupId,
            recurrenceIndex = it.recurrenceIndex
        )
    },
    members = members.map { it.toDomain() },
    pendingJoinRequests = pendingJoinRequests.map { it.toDomain() },
    polls = polls.map { it.toDomain() },
    albumPreview = albumPreview.map { it.toDomain() }
)

fun ClubPollResponseDto.toDomain() = com.example.domain.model.ClubPoll(id, question, closesAt?.toDisplayDateTime(), isClosed, totalVoteCount, selectedOptionId, options.map { com.example.domain.model.ClubPollOption(it.id, it.text, it.voteCount) })
fun ClubAlbumItemResponseDto.toDomain() = com.example.domain.model.ClubAlbumItem(postId, mediaId, ApiConfig.resolveMediaUrl(url), ApiConfig.resolveNullableMediaUrl(thumbnailUrl), caption, createdAt.toDisplayDateTime())
fun ConnectionSuggestionResponseDto.toDomain() = com.example.domain.model.ConnectionSuggestion(userId, fullName, username, ApiConfig.resolveNullableMediaUrl(avatarUrl), mutualFriendCount, sharedEventCount, reason)

fun ClubMemberResponseDto.toDomain() = ClubMember(
    userId = userId,
    fullName = fullName,
    username = username,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl),
    role = role,
    canManageMembers = canManageMembers,
    canManageEvents = canManageEvents,
    canSendAnnouncements = canSendAnnouncements,
    canViewAnalytics = canViewAnalytics,
    joinedAt = joinedAt.toDisplayDateTime()
)

fun ClubJoinRequestResponseDto.toDomain() = ClubJoinRequest(
    id = id,
    clubId = clubId,
    userId = userId,
    fullName = fullName,
    username = username,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl),
    message = message,
    status = status,
    requestedAt = requestedAt.toDisplayDateTime(),
    respondedAt = respondedAt?.toDisplayDateTime()
)

fun ClubCalendarEventResponseDto.toDomain() = com.example.domain.model.ClubCalendarEvent(id, title, startDate.toDisplayDateTime(), endDate.toDisplayDateTime(), currentParticipants, maxParticipants, recurrenceGroupId, recurrenceIndex)
fun TrustScoreAdjustmentResponseDto.toDomain() = com.example.domain.model.TrustScoreAdjustment(id, delta, scoreAfter, reason, sourceType, createdAt.toDisplayDateTime())
fun TrustScoreAppealResponseDto.toDomain() = com.example.domain.model.TrustScoreAppeal(id, reason, status, adminNote, createdAt.toDisplayDateTime())
fun TrustScoreSummaryResponseDto.toDomain() = com.example.domain.model.TrustScoreSummary(score, label, adjustments.map { it.toDomain() }, appeals.map { it.toDomain() })

fun NotificationResponseDto.toDomain() = AppNotification(
    id = id,
    title = title,
    body = body,
    type = type,
    category = category,
    data = data,
    isRead = isRead,
    createdAt = createdAt.toDisplayDateTime()
)

fun NotificationSummaryResponseDto.toDomain() = com.example.domain.model.NotificationSummary(unreadCount, unreadByCategory)

fun NotificationPreferencesDto.toDomain() = com.example.domain.model.NotificationPreferences(
    socialEnabled, chatEnabled, eventEnabled, reservationEnabled, systemEnabled, premiumEnabled, eventReminderEnabled, clubAnnouncementEnabled, venueReservationEnabled, mutedTypes
)

fun com.example.domain.model.NotificationPreferences.toDto() = NotificationPreferencesDto(
    socialEnabled, chatEnabled, eventEnabled, reservationEnabled, systemEnabled, premiumEnabled, eventReminderEnabled, clubAnnouncementEnabled, venueReservationEnabled, mutedTypes
)

fun ComplaintResponseDto.toDomain() = Complaint(
    id = id,
    targetType = targetType,
    targetUserId = targetUserId,
    eventId = eventId,
    venueId = venueId,
    postId = postId,
    postCommentId = postCommentId,
    clubId = clubId,
    chatRoomId = chatRoomId,
    chatMessageId = chatMessageId,
    reason = reason,
    description = description,
    status = status,
    createdAt = createdAt.toDisplayDateTime()
)

private fun String.toApiIsoDateTime(): String {
    val inputPatterns = listOf("dd.MM.yyyy HH:mm", "yyyy-MM-dd HH:mm", "yyyy-MM-dd'T'HH:mm:ss'Z'")
    inputPatterns.forEach { pattern ->
        runCatching {
            val parser = SimpleDateFormat(pattern, Locale("tr", "TR"))
            parser.timeZone = if (pattern.endsWith("'Z'")) TimeZone.getTimeZone("UTC") else TimeZone.getDefault()
            val date = parser.parse(this)
            if (date != null) {
                val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                formatter.timeZone = TimeZone.getTimeZone("UTC")
                return formatter.format(date)
            }
        }
    }
    return this
}

private fun String.toDisplayDateTime(): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val date = parser.parse(this) ?: return this
        val formatter = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR"))
        formatter.timeZone = TimeZone.getDefault()
        formatter.format(date)
    }.getOrElse { this }
}

private fun String.toDisplayTime(): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val date = parser.parse(this) ?: return this
        val formatter = SimpleDateFormat("HH:mm", Locale("tr", "TR"))
        formatter.timeZone = TimeZone.getDefault()
        formatter.format(date)
    }.getOrElse {
        this.substringAfter('T', this).take(5)
    }
}

private fun String.toDisplayDate(): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val date = parser.parse(this) ?: return this
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        formatter.timeZone = TimeZone.getDefault()
        formatter.format(date)
    }.getOrElse {
        this.substringBefore('T', this)
    }
}

fun String.toNormalizedKey(): String = Normalizer.normalize(lowercase(Locale("tr", "TR")), Normalizer.Form.NFD)
    .replace("\\p{M}+".toRegex(), "")
    .replace("ı", "i")
    .replace("ş", "s")
    .replace("ğ", "g")
    .replace("ü", "u")
    .replace("ö", "o")
    .replace("ç", "c")
    .trim()

fun String.toUiCategoryName(): String = when (toNormalizedKey()) {
    "futbol" -> "Futbol"
    "voleybol" -> "Voleybol"
    "basketbol" -> "Basketbol"
    "tenis" -> "Tenis"
    "masa tenisi", "masa-tenisi", "masa tenisi eslesme" -> "Masa Tenisi"
    "kahve" -> "Kahve"
    "sinema" -> "Sinema"
    "date" -> "Date"
    "yuruyus" -> "Yürüyüş"
    "motor surusu", "motor-surus" -> "Motor Sürüşü"
    else -> this
}

fun String.toBackendEventLevel(): String = when (toNormalizedKey()) {
    "baslangic" -> "Beginner"
    "orta", "intermediate" -> "Intermediate"
    "iyi", "ileri", "advanced" -> "Advanced"
    "rekabetci", "competitive" -> "Competitive"
    "her seviye", "sosyal", "social" -> "Social"
    else -> this
}

fun String.toUiEventLevel(): String = when (toNormalizedKey()) {
    "beginner" -> "Başlangıç"
    "intermediate" -> "Orta"
    "advanced" -> "İyi"
    "competitive" -> "Rekabetçi"
    "social" -> "Her Seviye"
    else -> this
}

fun String.toBackendTeamLevel(): String = when (toNormalizedKey()) {
    "baslangic" -> "Beginner"
    "orta", "intermediate" -> "Intermediate"
    "iyi", "ileri", "advanced" -> "Advanced"
    "rekabetci", "competitive" -> "Competitive"
    else -> this
}

fun String.toUiTeamLevel(): String = when (toNormalizedKey()) {
    "beginner" -> "Başlangıç"
    "intermediate" -> "Orta"
    "advanced" -> "İyi"
    "competitive" -> "Rekabetçi"
    else -> this
}

fun String.toBackendSportType(): String = toUiCategoryName()

fun String.toUiEventStatus(): String = when (toNormalizedKey()) {
    "published" -> "Açık"
    "draft" -> "Taslak"
    "cancelled" -> "İptal"
    "completed" -> "Tamamlandı"
    "noshow" -> "No-show"
    else -> this
}

fun String.toUiReservationStatus(): String = when (toNormalizedKey()) {
    "pendingpayment" -> "Ödeme Bekliyor"
    "confirmed" -> "Onaylandı"
    "cancelled" -> "İptal"
    "completed" -> "Tamamlandı"
    "noshow" -> "No-show"
    else -> this
}

fun String.toUiPaymentStatus(): String = when (toNormalizedKey()) {
    "pending" -> "Bekliyor"
    "paid" -> "Ödendi"
    "failed" -> "Başarısız"
    "refunded" -> "İade Edildi"
    "partiallyrefunded" -> "Kismi Iade"
    else -> this
}

fun String.toUiReservationOperationType(): String = when (toNormalizedKey()) {
    "cancelledbyowner" -> "Owner iptal"
    "remainingpaymentcollected" -> "Kalan odeme"
    "completed" -> "Tamamlandi"
    "noshow" -> "No-show"
    "manualrefund" -> "Manuel iade"
    else -> this
}

fun String.toUiVenueType(): String = when (toNormalizedKey()) {
    "footballfield" -> "Halı Saha"
    "tenniscourt" -> "Tenis Kortu"
    "volleyballcourt" -> "Voleybol Sahası"
    "basketballcourt" -> "Basketbol Sahası"
    "tabletennis" -> "Masa Tenisi"
    "cafe" -> "Sosyal Mekan"
    "cinema" -> "Sinema"
    else -> this
}

fun String.toBackendVenueType(): String = when (toNormalizedKey()) {
    "hali saha", "halisaha", "futbol", "footballfield" -> "FootballField"
    "tenis kortu", "tenis", "tenniscourt" -> "TennisCourt"
    "voleybol sahasi", "voleybol", "volleyballcourt" -> "VolleyballCourt"
    "basketbol sahasi", "basketbol", "basketballcourt" -> "BasketballCourt"
    "masa tenisi", "tabletennis" -> "TableTennis"
    "sosyal mekan", "kafe", "cafe" -> "Cafe"
    "sinema", "cinema" -> "Cinema"
    else -> this
}

fun String.toUiVenueApprovalStatus(): String = when (toNormalizedKey()) {
    "draft" -> "Kanıt Bekliyor"
    "pendingreview" -> "Onay Bekliyor"
    "approved" -> "Onaylandı"
    "rejected" -> "Reddedildi"
    "suspended" -> "Askıda"
    else -> this
}

fun String.toOpenPositionsList(): List<String> =
    split(",", ";")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .ifEmpty { listOf("Tüm Pozisyonlar Açık") }
