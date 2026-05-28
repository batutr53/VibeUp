package com.example.data.api

import com.example.domain.model.Event
import com.example.domain.model.Club
import com.example.domain.model.AppNotification
import com.example.domain.model.Complaint
import com.example.domain.model.EventParticipantSummary
import com.example.domain.model.EventInvitation
import com.example.domain.model.FollowRequest
import com.example.domain.model.PostComment
import com.example.domain.model.PostLikeUser
import com.example.domain.model.Reservation
import com.example.domain.model.SportDetails
import com.example.domain.model.SocialPost
import com.example.domain.model.SocialPostMedia
import com.example.domain.model.Story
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
        @Query("sortByDistance") sortByDistance: Boolean? = null
    ): ApiResponse<PagedResponseDto<VenueListItemResponseDto>>

    @GET("api/venues/{id}")
    suspend fun getVenueById(@Path("id") id: String): ApiResponse<VenueDetailResponseDto>

    @POST("api/venues")
    suspend fun createVenue(@Body request: CreateVenueRequestDto): ApiResponse<VenueDetailResponseDto>

    @Multipart
    @POST("api/venues/{id}/ownership-proof")
    suspend fun uploadVenueOwnershipProof(
        @Path("id") id: String,
        @Part file: MultipartBody.Part
    ): ApiResponse<VenueDetailResponseDto>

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

    @POST("api/reservations/{id}/confirm-fake-payment")
    suspend fun confirmFakePayment(@Path("id") id: String): ApiResponse<ReservationResponseDto>

    @GET("api/profile/me")
    suspend fun getProfile(): ApiResponse<UserResponseDto>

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

    @GET("api/social/feed")
    suspend fun getSocialFeed(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("scope") scope: String = "network"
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

    @POST("api/social/follow-requests/{requestId}/accept")
    suspend fun acceptFollowRequest(@Path("requestId") requestId: String): ApiResponse<RelationshipResponseDto>

    @POST("api/social/follow-requests/{requestId}/reject")
    suspend fun rejectFollowRequest(@Path("requestId") requestId: String): ApiResponse<RelationshipResponseDto>

    @GET("api/social/clubs")
    suspend fun getClubs(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 30
    ): ApiResponse<PagedResponseDto<ClubResponseDto>>

    @POST("api/social/clubs")
    suspend fun createClub(@Body request: CreateClubRequestDto): ApiResponse<ClubResponseDto>

    @POST("api/social/clubs/{clubId}/follow")
    suspend fun followClub(@Path("clubId") clubId: String): ApiResponse<ClubResponseDto>

    @DELETE("api/social/clubs/{clubId}/follow")
    suspend fun unfollowClub(@Path("clubId") clubId: String): ApiResponse<ClubResponseDto>

    @POST("api/social/clubs/{clubId}/join-request")
    suspend fun requestClubMembership(@Path("clubId") clubId: String, @Body request: CreateClubJoinRequestDto): ApiResponse<ClubResponseDto>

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
        @Query("pageSize") pageSize: Int = 30
    ): ApiResponse<PagedResponseDto<NotificationResponseDto>>

    @POST("api/notifications/{id}/mark-as-read")
    suspend fun markNotificationAsRead(@Path("id") id: String): ApiResponse<Any?>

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

    @POST("api/venue-owner/slots/{slotId}/availability")
    suspend fun setVenueOwnerSlotAvailability(
        @Path("slotId") slotId: String,
        @Body request: SetVenueSlotAvailabilityRequestDto
    ): ApiResponse<List<VenueSlotResponseDto>>
}

data class ApiResponse<T>(
    val success: Boolean,
    val message: String?,
    val data: T?,
    val errors: List<String>? = null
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
    val messagePermission: String
)

data class CreateEventRequestDto(
    val categoryId: String,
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
    val sportDetails: CreateEventSportDetailsRequestDto?
)

data class CreateEventSportDetailsRequestDto(
    val matchType: String,
    val missingPlayerCount: Int,
    val skillLevel: String,
    val venueId: String? = null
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

data class SetVenueSlotAvailabilityRequestDto(
    val isAvailable: Boolean
)

data class CreateEventInvitationRequestDto(
    val invitedUserId: String,
    val message: String? = null
)

data class CreateReviewRequestDto(
    val reviewedUserId: String?,
    val venueId: String?,
    val eventId: String?,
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
    val isRead: Boolean,
    val createdAt: String
)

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
    val relationshipStatus: String? = null,
    val canViewFullProfile: Boolean? = null,
    val canMessage: Boolean? = null,
    val isBlockedByCurrentUser: Boolean? = null,
    val hasBlockedCurrentUser: Boolean? = null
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
    val distanceKm: Double?
)

data class EventDetailResponseDto(
    val id: String,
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
    val participants: List<EventParticipantResponseDto>,
    val waitlistCount: Int,
    val isInWaitlistByCurrentUser: Boolean,
    val distanceKm: Double?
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
    val joinedAt: String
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
    val ownershipProofUrl: String? = null,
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
    val rating: Double?,
    val pricePerHour: Double?,
    val availableSlots: List<VenueSlotResponseDto>,
    val distanceKm: Double?,
    val approvalStatus: String? = null,
    val isVerified: Boolean = false,
    val hasOwnershipProof: Boolean = false,
    val ownershipProofUrl: String? = null,
    val ownershipProofFileName: String? = null,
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
    val paymentStatus: String
)

data class EventInvitationResponseDto(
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
    val text: String,
    val mediaUrl: String? = null,
    val thumbnailUrl: String? = null,
    val visibility: String = "Public"
)

data class ReactStoryRequestDto(
    val type: String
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
    val type: String,
    val text: String,
    val mediaUrl: String?,
    val thumbnailUrl: String?,
    val visibility: String,
    val viewCount: Int,
    val reactionCount: Int,
    val isViewedByCurrentUser: Boolean,
    val createdAt: String,
    val expiresAt: String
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
    val isMember: Boolean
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
    relationshipStatus = relationshipStatus ?: "None",
    canViewFullProfile = canViewFullProfile ?: true,
    canMessage = canMessage ?: false,
    isBlockedByCurrentUser = isBlockedByCurrentUser ?: false,
    hasBlockedCurrentUser = hasBlockedCurrentUser ?: false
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

fun EventListItemResponseDto.toDomain() = Event(
    id = id,
    title = title,
    description = "",
    category = categoryName.toUiCategoryName(),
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
    imageUrl = ApiConfig.resolveMediaUrl(coverImageUrl)
)

fun EventDetailResponseDto.toDomain() = Event(
    id = id,
    title = title,
    description = description,
    category = category.name.toUiCategoryName(),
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
    participants = participants.map { it.toDomain() },
    participantIds = participants.map { it.userId },
    waitlistCount = waitlistCount,
    isInWaitlistByCurrentUser = isInWaitlistByCurrentUser,
    distanceKm = distanceKm,
    imageUrl = ApiConfig.resolveMediaUrl(coverImageUrl)
)

fun EventParticipantResponseDto.toDomain() = EventParticipantSummary(
    userId = userId,
    fullName = fullName,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl),
    status = status,
    joinedAt = joinedAt.toDisplayDateTime()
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
    hasAvailableSlotToday = hasAvailableSlotToday,
    availableSlots = emptyList(),
    distanceKm = distanceKm,
    approvalStatus = approvalStatus?.toUiVenueApprovalStatus().orEmpty(),
    isVerified = isVerified,
    hasOwnershipProof = hasOwnershipProof,
    ownershipProofUrl = ApiConfig.resolveNullableMediaUrl(ownershipProofUrl),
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
    hasAvailableSlotToday = availableSlots.any { it.isAvailable && !it.isReserved },
    availableSlots = availableSlots.map { it.toDomain() },
    distanceKm = distanceKm,
    approvalStatus = approvalStatus?.toUiVenueApprovalStatus().orEmpty(),
    isVerified = isVerified,
    hasOwnershipProof = hasOwnershipProof,
    ownershipProofUrl = ApiConfig.resolveNullableMediaUrl(ownershipProofUrl),
    ownershipProofFileName = ownershipProofFileName,
    verificationNote = verificationNote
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
    paymentStatus = paymentStatus.toUiPaymentStatus()
)

fun Event.toCreateRequest(categoryId: String) = CreateEventRequestDto(
    categoryId = categoryId,
    title = title,
    description = description,
    city = city,
    district = district,
    locationName = locationName,
    latitude = 0.0,
    longitude = 0.0,
    startDate = startDate.toApiIsoDateTime(),
    endDate = endDate.toApiIsoDateTime(),
    maxParticipants = maxParticipants,
    pricePerPerson = pricePerPerson,
    requiresApproval = requiresApproval,
    level = level.toBackendEventLevel(),
    sportDetails = sportDetails?.toCreateRequest()
)

fun SportDetails.toCreateRequest() = CreateEventSportDetailsRequestDto(
    matchType = matchType,
    missingPlayerCount = missingPlayerCount,
    skillLevel = skillLevel.toBackendEventLevel(),
    venueId = venueId
)

fun EventInvitationResponseDto.toDomain() = EventInvitation(
    id = id,
    eventId = eventId,
    eventTitle = eventTitle,
    invitedUserId = invitedUserId,
    invitedUserName = invitedUserName,
    invitedByUserId = invitedByUserId,
    invitedByUserName = invitedByUserName,
    message = message,
    status = status,
    createdAt = createdAt.toDisplayDateTime()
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
    authorAvatarUrl = ApiConfig.resolveNullableMediaUrl(authorAvatarUrl),
    type = type,
    text = text,
    mediaUrl = ApiConfig.resolveNullableMediaUrl(mediaUrl),
    thumbnailUrl = ApiConfig.resolveNullableMediaUrl(thumbnailUrl),
    viewCount = viewCount,
    reactionCount = reactionCount,
    isViewedByCurrentUser = isViewedByCurrentUser,
    createdAt = createdAt.toDisplayDateTime(),
    expiresAt = expiresAt.toDisplayDateTime()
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
    isMember = isMember
)

fun NotificationResponseDto.toDomain() = AppNotification(
    id = id,
    title = title,
    body = body,
    type = type,
    isRead = isRead,
    createdAt = createdAt.toDisplayDateTime()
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
