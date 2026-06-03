using VibeUp.Contracts.Common;
using VibeUp.Application.Common.Models;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Application.Abstractions;

public interface IAuthService
{
    Task<AuthResponse> RegisterAsync(RegisterRequest request, CancellationToken cancellationToken = default);
    Task<AuthResponse> VerifyCodeAsync(VerifyCodeRequest request, CancellationToken cancellationToken = default);
    Task ResendCodeAsync(ResendCodeRequest request, CancellationToken cancellationToken = default);
    Task<AuthResponse> LoginAsync(LoginRequest request, CancellationToken cancellationToken = default);
    Task<AuthResponse> RefreshTokenAsync(RefreshTokenRequest request, CancellationToken cancellationToken = default);
    Task LogoutAsync(RefreshTokenRequest request, CancellationToken cancellationToken = default);
    Task<UserResponse> GetMeAsync(CancellationToken cancellationToken = default);
}

public interface IProfileService
{
    Task<UserResponse> GetMyProfileAsync(CancellationToken cancellationToken = default);
    Task<UserResponse> UpdateMyProfileAsync(UpdateProfileRequest request, CancellationToken cancellationToken = default);
    Task<UserResponse> UpdateAvatarAsync(Stream stream, string fileName, string contentType, CancellationToken cancellationToken = default);
    Task<UserResponse> UpdateCoverAsync(Stream stream, string fileName, string contentType, CancellationToken cancellationToken = default);
    Task<UserResponse> UpdatePrivacyAsync(UpdatePrivacySettingsRequest request, CancellationToken cancellationToken = default);
    Task<UserResponse> GetByIdAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<PagedResult<UserResponse>> SearchAsync(string? query, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<CheckUsernameResponse> CheckUsernameAsync(string username, CancellationToken cancellationToken = default);
    Task<OnboardingStatusResponse> GetOnboardingAsync(CancellationToken cancellationToken = default);
    Task<UserResponse> UpdateBasicProfileAsync(UpdateBasicProfileRequest request, CancellationToken cancellationToken = default);
    Task<UserResponse> UpdateInterestsAsync(UpdateInterestsRequest request, CancellationToken cancellationToken = default);
    Task<UserResponse> UpdatePreferencesAsync(UpdatePreferencesRequest request, CancellationToken cancellationToken = default);
    Task<OnboardingStatusResponse> CompleteOnboardingAsync(OnboardingCompleteRequest request, CancellationToken cancellationToken = default);
    Task<ProfileDetailResponse> GetMyProfileDetailAsync(CancellationToken cancellationToken = default);
    Task<ProfileDetailResponse> GetProfileDetailAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<ProfileDetailResponse> GetProfileDetailByUsernameAsync(string username, CancellationToken cancellationToken = default);
    Task<ProfileMutualSummaryResponse> GetProfileMutualAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<PagedResult<PostResponse>> GetProfilePostsAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<ProfileEventsSectionResponse> GetProfileEventsAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<PagedResult<ClubResponse>> GetProfileClubsAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<BadgeResponse>> GetProfileBadgesAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<ProfileCompletionResponse> GetProfileCompletionAsync(CancellationToken cancellationToken = default);
    Task<UserResponse> RemoveAvatarAsync(CancellationToken cancellationToken = default);
    Task<UserResponse> RemoveCoverAsync(CancellationToken cancellationToken = default);
}

public interface IExperienceService
{
    Task<FavoritesResponse> GetFavoritesAsync(CancellationToken cancellationToken = default);
    Task<TrustScoreSummaryResponse> GetTrustScoreAsync(CancellationToken cancellationToken = default);
    Task<TrustScoreAppealResponse> CreateTrustScoreAppealAsync(CreateTrustScoreAppealRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<ClubCalendarEventResponse>> GetClubCalendarAsync(Guid clubId, int year, int month, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<ClubCalendarEventResponse>> UpdateClubEventSeriesAsync(Guid clubId, Guid recurrenceGroupId, UpdateClubEventSeriesRequest request, CancellationToken cancellationToken = default);
    Task CancelClubEventSeriesAsync(Guid clubId, Guid recurrenceGroupId, CancellationToken cancellationToken = default);
    Task<ClubCalendarEventResponse> UpdateClubCalendarEventAsync(Guid clubId, Guid eventId, UpdateClubCalendarEventRequest request, CancellationToken cancellationToken = default);
    Task CancelClubCalendarEventAsync(Guid clubId, Guid eventId, CancellationToken cancellationToken = default);
}

public interface IAdminInsightsService
{
    Task<PagedResult<AdminPaymentTransactionResponse>> GetPaymentTransactionsAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<AdminPaymentDetailResponse> GetPaymentTransactionAsync(Guid id, CancellationToken cancellationToken = default);
    Task<AdminPaymentDetailResponse> RefreshPaymentTransactionAsync(Guid id, CancellationToken cancellationToken = default);
    Task<PagedResult<TrustScoreAppealResponse>> GetTrustScoreAppealsAsync(int page, int pageSize, string? status, CancellationToken cancellationToken = default);
    Task<TrustScoreAppealResponse> ResolveTrustScoreAppealAsync(Guid id, AdminResolveTrustScoreAppealRequest request, CancellationToken cancellationToken = default);
    Task<TrustScoreSummaryResponse> AdjustTrustScoreAsync(Guid userId, AdminAdjustTrustScoreRequest request, CancellationToken cancellationToken = default);
}

public interface ICategoryService
{
    Task<IReadOnlyCollection<CategoryResponse>> GetAllAsync(CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<AdminCategoryResponse>> GetAllForAdminAsync(CancellationToken cancellationToken = default);
    Task<AdminCategoryResponse> CreateAsync(CreateCategoryRequest request, CancellationToken cancellationToken = default);
    Task<AdminCategoryResponse> UpdateAsync(Guid id, UpdateCategoryRequest request, CancellationToken cancellationToken = default);
    Task DeactivateAsync(Guid id, CancellationToken cancellationToken = default);
}

public interface IEventService
{
    Task<PagedResult<EventListItemResponse>> GetEventsAsync(EventQueryRequest request, CancellationToken cancellationToken = default);
    Task<EventDetailResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default);
    Task<EventDetailResponse> CreateAsync(CreateEventRequest request, CancellationToken cancellationToken = default);
    Task<EventDetailResponse> UpdateAsync(Guid id, UpdateEventRequest request, CancellationToken cancellationToken = default);
    Task<EventDetailResponse> UpdateCoverAsync(Guid id, Stream stream, string fileName, string contentType, CancellationToken cancellationToken = default);
    Task DeleteAsync(Guid id, CancellationToken cancellationToken = default);
    Task<EventParticipantResponse> JoinAsync(Guid id, CancellationToken cancellationToken = default);
    Task CancelJoinAsync(Guid id, CancellationToken cancellationToken = default);
    Task JoinWaitlistAsync(Guid id, CancellationToken cancellationToken = default);
    Task LeaveWaitlistAsync(Guid id, CancellationToken cancellationToken = default);
    Task<EventInvitationResponse> InviteAsync(Guid id, CreateEventInvitationRequest request, CancellationToken cancellationToken = default);
    Task<EventInviteBulkResponse> InviteUsersAsync(Guid id, CreateEventInvitesRequest request, CancellationToken cancellationToken = default);
    Task<PagedResult<EventInvitationResponse>> GetMyInvitationsAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PagedResult<EventInvitationResponse>> GetOutgoingInvitationsAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PagedResult<EventInvitationResponse>> GetEventInvitationsAsync(Guid id, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<EventInvitationResponse> AcceptInvitationAsync(Guid invitationId, CancellationToken cancellationToken = default);
    Task<EventInvitationResponse> DeclineInvitationAsync(Guid invitationId, CancellationToken cancellationToken = default);
    Task<EventInvitationResponse> CancelInvitationAsync(Guid invitationId, CancellationToken cancellationToken = default);
    Task<EventShareLinkResponse> CreateShareLinkAsync(Guid id, CreateEventShareLinkRequest request, CancellationToken cancellationToken = default);
    Task<EventDetailResponse> ResolveShareTokenAsync(string token, CancellationToken cancellationToken = default);
    Task<EventFriendGoingResponse> GetFriendsGoingToEventAsync(Guid id, CancellationToken cancellationToken = default);
    Task<EventParticipantResponse> ApproveParticipantAsync(Guid id, Guid participantId, CancellationToken cancellationToken = default);
    Task<EventParticipantResponse> RejectParticipantAsync(Guid id, Guid participantId, CancellationToken cancellationToken = default);
    Task<RouteEventAccessResponse> GetRouteEventAccessAsync(CancellationToken cancellationToken = default);
}

public interface ITeamService
{
    Task<PagedResult<TeamListItemResponse>> GetTeamsAsync(TeamQueryRequest request, CancellationToken cancellationToken = default);
    Task<TeamDetailResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default);
    Task<TeamDetailResponse> CreateAsync(CreateTeamRequest request, CancellationToken cancellationToken = default);
    Task JoinRequestAsync(Guid id, CreateTeamJoinRequest request, CancellationToken cancellationToken = default);
    Task ApproveMemberAsync(Guid id, Guid requestId, CancellationToken cancellationToken = default);
    Task RejectMemberAsync(Guid id, Guid requestId, CancellationToken cancellationToken = default);
}

public interface IVenueService
{
    Task<PagedResult<VenueListItemResponse>> GetVenuesAsync(VenueQueryRequest request, CancellationToken cancellationToken = default);
    Task<VenueDetailResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default);
    Task<VenueDetailResponse> CreateAsync(CreateVenueRequest request, CancellationToken cancellationToken = default);
    Task<VenueDetailResponse> UpdateAsync(Guid id, CreateVenueRequest request, CancellationToken cancellationToken = default);
    Task<VenueDetailResponse> UploadOwnershipProofAsync(Guid id, Stream stream, string fileName, string contentType, string? documentType = null, DateTime? expiresAt = null, CancellationToken cancellationToken = default);
    Task<(string StorageUrl, string FileName)> GetOwnershipProofAsync(Guid id, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueSlotResponse>> GetAvailabilityAsync(Guid id, VenueAvailabilityQueryRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueSlotResponse>> CreateSlotAsync(Guid id, CreateVenueSlotRequest request, CancellationToken cancellationToken = default);
    Task<VenueDetailResponse> SetFavoriteAsync(Guid id, bool isFavorite, CancellationToken cancellationToken = default);
}

public interface IReservationService
{
    Task<PagedResult<ReservationResponse>> GetMyReservationsAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<ReservationDetailResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default);
    Task<ReservationResponse> CreateAsync(CreateReservationRequest request, CancellationToken cancellationToken = default);
    Task<ReservationResponse> CancelAsync(Guid id, CancellationToken cancellationToken = default);
    Task<ReservationResponse> ConfirmFakePaymentAsync(Guid id, CancellationToken cancellationToken = default);
}

public interface IReviewService
{
    Task<ReviewResponse> CreateAsync(CreateReviewRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<ReviewResponse>> GetUserReviewsAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<ReviewResponse>> GetVenueReviewsAsync(Guid venueId, CancellationToken cancellationToken = default);
}

public interface IComplaintService
{
    Task<ComplaintResponse> CreateAsync(CreateComplaintRequest request, CancellationToken cancellationToken = default);
    Task<PagedResult<ComplaintResponse>> GetForAdminAsync(int page, int pageSize, string? status = null, string? targetType = null, CancellationToken cancellationToken = default);
    Task<ComplaintResponse> GetByIdForAdminAsync(Guid id, CancellationToken cancellationToken = default);
    Task<ComplaintResponse> UpdateStatusForAdminAsync(Guid id, UpdateComplaintStatusRequest request, CancellationToken cancellationToken = default);
}

public interface INotificationService
{
    Task<PagedResult<NotificationResponse>> GetMineAsync(int page, int pageSize, string? category = null, bool? unreadOnly = null, CancellationToken cancellationToken = default);
    Task<NotificationSummaryResponse> GetSummaryAsync(CancellationToken cancellationToken = default);
      Task MarkAsReadAsync(Guid id, CancellationToken cancellationToken = default);
      Task MarkAllAsReadAsync(string? category = null, CancellationToken cancellationToken = default);
      Task DeleteAsync(Guid id, CancellationToken cancellationToken = default);
      Task DeleteAllAsync(string? category = null, CancellationToken cancellationToken = default);
      Task<NotificationPreferencesResponse> GetPreferencesAsync(CancellationToken cancellationToken = default);
      Task<NotificationPreferencesResponse> UpdatePreferencesAsync(UpdateNotificationPreferencesRequest request, CancellationToken cancellationToken = default);
      Task<NotificationPreferencesResponse> UpdateTypeMuteAsync(string type, bool isMuted, CancellationToken cancellationToken = default);
    Task RegisterDeviceTokenAsync(RegisterDeviceTokenRequest request, CancellationToken cancellationToken = default);
    Task RemoveDeviceTokenAsync(RemoveDeviceTokenRequest request, CancellationToken cancellationToken = default);
}

public interface IXpService
{
    Task AddXpAsync(Guid userId, int amount, string reason, string sourceType, Guid? sourceId, CancellationToken cancellationToken = default);
    Task<GamificationSummaryResponse> GetUserXpSummaryAsync(Guid userId, CancellationToken cancellationToken = default);
    Task RecalculateUserLevelAsync(Guid userId, CancellationToken cancellationToken = default);
    GamificationLevelInfo GetLevelInfo(int totalXp);
}

public interface IBadgeService
{
    Task EvaluateUserBadgesAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<bool> AwardBadgeAsync(Guid userId, string badgeCode, string sourceType, Guid? sourceId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<BadgeResponse>> GetUserBadgesAsync(Guid userId, bool includeUnearned, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<BadgeResponse>> GetAvailableBadgesAsync(CancellationToken cancellationToken = default);
    Task MarkBadgeAsSeenAsync(Guid userId, Guid badgeId, CancellationToken cancellationToken = default);
}

public interface IGamificationStatsService
{
    Task EnsureStatsCreatedAsync(Guid userId, CancellationToken cancellationToken = default);
    Task UpdateStatsForUserAsync(Guid userId, CancellationToken cancellationToken = default);
    Task RecalculateStatsAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<UserGamificationStats> GetUserStatsAsync(Guid userId, CancellationToken cancellationToken = default);
}

public interface IGamificationEventHandler
{
    Task OnEventJoinedAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default);
    Task OnEventCreatedAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default);
    Task OnEventCheckInAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default);
    Task OnPostCreatedAsync(Guid userId, Guid postId, CancellationToken cancellationToken = default);
    Task OnStoryCreatedAsync(Guid userId, Guid storyId, CancellationToken cancellationToken = default);
    Task OnUserFollowedAsync(Guid targetUserId, Guid followerUserId, CancellationToken cancellationToken = default);
    Task OnProfileUpdatedAsync(Guid userId, CancellationToken cancellationToken = default);
    Task OnPhoneVerifiedAsync(Guid userId, CancellationToken cancellationToken = default);
    Task OnEmailVerifiedAsync(Guid userId, CancellationToken cancellationToken = default);
    Task OnClubJoinedAsync(Guid userId, Guid clubId, CancellationToken cancellationToken = default);
    Task OnClubCreatedAsync(Guid userId, Guid clubId, CancellationToken cancellationToken = default);
    Task OnMotorRideCompletedAsync(Guid userId, Guid eventId, decimal distanceKm, CancellationToken cancellationToken = default);
    Task OnFootActivityCompletedAsync(Guid userId, Guid eventId, decimal distanceKm, FootActivityMode mode, CancellationToken cancellationToken = default);
}

public interface IMotorRideService
{
    Task CreateDetailAsync(Guid eventId, CreateMotorRideDetailRequest request, CancellationToken cancellationToken = default);
    Task<MotorRideDetailResponse> GetDetailAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<MotorRideParticipantProfileResponse> JoinWithProfileAsync(Guid eventId, JoinMotorRideRequest request, CancellationToken cancellationToken = default);
    Task StartBriefingAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task StartRideAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task RecordLocationPingAsync(Guid eventId, MotorRideLocationPingRequest request, CancellationToken cancellationToken = default);
    Task RecordGeofenceEventAsync(Guid eventId, MotorRideGeofenceEventRequest request, CancellationToken cancellationToken = default);
    Task<MotorRideLiveStatusResponse> GetLiveStatusAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<MotorRideCompletionSummaryResponse> GetCompletionSummaryAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task CompleteRideAsync(Guid eventId, bool force = false, CancellationToken cancellationToken = default);
    Task CancelRideAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<MotorRideParticipantProfileResponse>> GetParticipantProfilesAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<MotorRideLocationPingResponse>> GetLocationPingsAsync(Guid eventId, Guid? userId = null, int limit = 500, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<MotorRideGeofenceEventResponse>> GetGeofenceEventsAsync(Guid eventId, Guid? userId = null, CancellationToken cancellationToken = default);
    MotorRideDetailResponse? TryMapDetail(Event evt);
}

public interface IFootActivityService
{
    Task CreateDetailAsync(Guid eventId, CreateFootActivityDetailRequest request, CancellationToken cancellationToken = default);
    Task<FootActivityDetailResponse> GetDetailAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<FootActivityParticipantProfileResponse> JoinWithProfileAsync(Guid eventId, JoinFootActivityRequest request, CancellationToken cancellationToken = default);
    Task StartBriefingAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task StartActivityAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task RecordLocationPingAsync(Guid eventId, FootActivityLocationPingRequest request, CancellationToken cancellationToken = default);
    Task RecordGeofenceEventAsync(Guid eventId, FootActivityGeofenceEventRequest request, CancellationToken cancellationToken = default);
    Task<FootActivityLiveStatusResponse> GetLiveStatusAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<FootActivityCompletionSummaryResponse> GetCompletionSummaryAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task CompleteActivityAsync(Guid eventId, bool force = false, CancellationToken cancellationToken = default);
    Task CancelActivityAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<FootActivityParticipantProfileResponse>> GetParticipantProfilesAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<FootActivityLocationPingResponse>> GetLocationPingsAsync(Guid eventId, Guid? userId = null, int limit = 500, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<FootActivityGeofenceEventResponse>> GetGeofenceEventsAsync(Guid eventId, Guid? userId = null, CancellationToken cancellationToken = default);
    FootActivityDetailResponse? TryMapDetail(Event evt);
}

public sealed record GamificationLevelInfo(int Level, string LevelName, int CurrentLevelMinXp, int? NextLevelXp, int ProgressToNextLevelPercent);

public interface IAdminService
{
    Task<PagedResult<UserResponse>> GetUsersAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PagedResult<EventListItemResponse>> GetEventsAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PagedResult<VenueListItemResponse>> GetVenuesAsync(int page, int pageSize, string? status = null, CancellationToken cancellationToken = default);
    Task<PagedResult<ReservationResponse>> GetReservationsAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PagedResult<AdminAuditLogResponse>> GetAuditLogsAsync(int page, int pageSize, string? action = null, string? targetType = null, CancellationToken cancellationToken = default);
    Task ApproveVenueAsync(Guid id, CancellationToken cancellationToken = default);
    Task RejectVenueAsync(Guid id, RejectVenueRequest request, CancellationToken cancellationToken = default);
    Task BlockUserAsync(Guid id, CancellationToken cancellationToken = default);
    Task RemovePostAsync(Guid id, AdminModerationActionRequest request, CancellationToken cancellationToken = default);
    Task RemovePostCommentAsync(Guid id, AdminModerationActionRequest request, CancellationToken cancellationToken = default);
    Task RemoveChatMessageAsync(Guid id, AdminModerationActionRequest request, CancellationToken cancellationToken = default);
    Task SuspendClubAsync(Guid id, AdminModerationActionRequest request, CancellationToken cancellationToken = default);
    Task<PagedResult<AdminReviewResponse>> GetReviewsAsync(int page, int pageSize, string? targetType = null, Guid? targetId = null, CancellationToken cancellationToken = default);
    Task RemoveReviewAsync(Guid id, AdminModerationActionRequest request, CancellationToken cancellationToken = default);
    Task<PagedResult<AdminPostCommentResponse>> GetPostCommentsForAdminAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<AdminMotorRideStatsResponse> GetMotorRideStatsAsync(CancellationToken cancellationToken = default);
    Task<PagedResult<EventListItemResponse>> GetMotorRidesAsync(int page, int pageSize, string? sessionStatus = null, CancellationToken cancellationToken = default);
    Task AdminCompleteMotorRideAsync(Guid eventId, bool force, CancellationToken cancellationToken = default);
    Task AdminCancelMotorRideAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<AdminFootActivityStatsResponse> GetFootActivityStatsAsync(CancellationToken cancellationToken = default);
    Task<PagedResult<EventListItemResponse>> GetFootActivitiesAsync(int page, int pageSize, string? sessionStatus = null, string? mode = null, CancellationToken cancellationToken = default);
    Task AdminCompleteFootActivityAsync(Guid eventId, bool force, CancellationToken cancellationToken = default);
    Task AdminCancelFootActivityAsync(Guid eventId, CancellationToken cancellationToken = default);
}

public interface IChatService
{
    Task<ApiResponse<IReadOnlyCollection<ChatRoomListItemResponse>>> GetMyChatsAsync(CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatRoomDetailResponse>> GetChatRoomDetailAsync(Guid chatRoomId, CancellationToken cancellationToken = default);
    Task<ApiResponse<PagedResponse<ChatMessageResponse>>> GetMessagesAsync(Guid chatRoomId, ChatMessagesQuery query, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMessageResponse>> SendMessageAsync(Guid chatRoomId, SendChatMessageRequest request, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMessageResponse>> SendAttachmentAsync(Guid chatRoomId, Stream stream, string fileName, string contentType, SendChatAttachmentRequest request, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMessageResponse>> CreateAnnouncementAsync(Guid chatRoomId, CreateChatAnnouncementRequest request, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMessageResponse>> UpdateMessageAsync(Guid chatRoomId, Guid messageId, UpdateChatMessageRequest request, CancellationToken cancellationToken = default);
    Task<ApiResponse<object?>> MarkAsReadAsync(Guid chatRoomId, MarkChatAsReadRequest request, CancellationToken cancellationToken = default);
    Task<ApiResponse<object?>> MuteAsync(Guid chatRoomId, CancellationToken cancellationToken = default);
    Task<ApiResponse<object?>> UnmuteAsync(Guid chatRoomId, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMessageResponse?>> PinMessageAsync(Guid chatRoomId, Guid messageId, CancellationToken cancellationToken = default);
    Task<ApiResponse<object?>> UnpinMessageAsync(Guid chatRoomId, CancellationToken cancellationToken = default);
    Task<ApiResponse<IReadOnlyCollection<ChatMessageResponse>>> GetPinnedMessagesAsync(Guid chatRoomId, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMemberResponse>> RestrictMemberAsync(Guid chatRoomId, Guid memberId, ModerateChatMemberRequest request, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMemberResponse>> AllowMemberAsync(Guid chatRoomId, Guid memberId, ModerateChatMemberRequest request, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMemberResponse>> RemoveMemberAsync(Guid chatRoomId, Guid memberId, ModerateChatMemberRequest request, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMemberResponse>> PromoteModeratorAsync(Guid chatRoomId, Guid memberId, ModerateChatMemberRequest request, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMemberResponse>> DemoteModeratorAsync(Guid chatRoomId, Guid memberId, ModerateChatMemberRequest request, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatModerationReportResponse>> CreateReportAsync(Guid chatRoomId, CreateChatReportRequest request, CancellationToken cancellationToken = default);
    Task<ApiResponse<object?>> DeleteMessageAsync(Guid chatRoomId, Guid messageId, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatRoomDetailResponse>> GetOrCreateDirectChatAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<ApiResponse<object?>> ArchiveAsync(Guid chatRoomId, CancellationToken cancellationToken = default);
    Task<ApiResponse<object?>> UnarchiveAsync(Guid chatRoomId, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMessageResponse>> SharePostAsync(Guid chatRoomId, Guid postId, string? text, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMessageResponse>> ShareEventAsync(Guid chatRoomId, Guid eventId, string? text, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatMessageResponse>> SendStoryReplyAsync(Guid chatRoomId, Guid storyId, string text, CancellationToken cancellationToken = default);
}

public interface IChatVoiceService
{
    Task<ApiResponse<ChatVoiceStatusResponse>> GetVoiceStatusAsync(Guid chatRoomId, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatVoiceStatusResponse>> StartVoiceSessionAsync(Guid chatRoomId, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatVoiceJoinResponse>> JoinVoiceSessionAsync(Guid chatRoomId, bool enableMic, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatVoiceStatusResponse>> LeaveVoiceSessionAsync(Guid chatRoomId, CancellationToken cancellationToken = default);
    Task<ApiResponse<ChatVoiceStatusResponse>> EndVoiceSessionAsync(Guid chatRoomId, CancellationToken cancellationToken = default);
}

public interface IChatAutomationService
{
    Task CreateEventChatRoomAsync(Guid eventId, Guid organizerUserId, string eventTitle, CancellationToken cancellationToken = default);
    Task AddUserToEventChatAsync(Guid eventId, Guid userId, CancellationToken cancellationToken = default);
    Task RemoveUserFromEventChatAsync(Guid eventId, Guid userId, CancellationToken cancellationToken = default);
    Task SetEventChatReadOnlyAsync(Guid eventId, string reason, CancellationToken cancellationToken = default);
    Task CreateTeamChatRoomAsync(Guid teamId, Guid captainUserId, string teamName, CancellationToken cancellationToken = default);
    Task AddUserToTeamChatAsync(Guid teamId, Guid userId, CancellationToken cancellationToken = default);
    Task RemoveUserFromTeamChatAsync(Guid teamId, Guid userId, CancellationToken cancellationToken = default);
    Task CreateSystemMessageAsync(Guid chatRoomId, string text, CancellationToken cancellationToken = default);
}

public interface IVenueOwnerService
{
    Task<VenueOwnerDashboardResponse> GetDashboardAsync(CancellationToken cancellationToken = default);
    Task<PagedResult<VenueOwnerReservationListItemResponse>> GetReservationsAsync(VenueOwnerReservationQueryRequest request, CancellationToken cancellationToken = default);
    Task<ReservationResponse> CancelReservationAsync(Guid reservationId, CancelVenueOwnerReservationRequest request, CancellationToken cancellationToken = default);
    Task<ReservationResponse> CollectRemainingPaymentAsync(Guid reservationId, CancellationToken cancellationToken = default);
    Task<ReservationResponse> CompleteReservationAsync(Guid reservationId, CancellationToken cancellationToken = default);
    Task<ReservationResponse> MarkNoShowAsync(Guid reservationId, MarkVenueOwnerReservationNoShowRequest request, CancellationToken cancellationToken = default);
    Task<ReservationResponse> ManualRefundAsync(Guid reservationId, ManualRefundVenueOwnerReservationRequest request, CancellationToken cancellationToken = default);
    Task<ReservationResponse> CheckInAsync(Guid reservationId, CheckInVenueOwnerReservationRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<ReservationHistoryResponse>> GetReservationHistoryAsync(Guid reservationId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueOwnerCalendarDayResponse>> GetCalendarAsync(VenueOwnerCalendarQueryRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueSlotResponse>> GetSlotsAsync(Guid venueId, VenueAvailabilityQueryRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueSlotResponse>> CreateSlotAsync(Guid venueId, CreateVenueSlotRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueSlotResponse>> CreateSlotScheduleAsync(Guid venueId, CreateVenueSlotScheduleRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueSlotResponse>> CopySlotScheduleAsync(Guid venueId, CopyVenueSlotScheduleRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueSlotResponse>> SetSlotAvailabilityAsync(Guid slotId, SetVenueSlotAvailabilityRequest request, CancellationToken cancellationToken = default);
}

public interface ISocialGraphService
{
    Task<bool> IsBlockedEitherWayAsync(Guid userId, Guid otherUserId, CancellationToken cancellationToken = default);
    Task<bool> IsFollowingAsync(Guid followerUserId, Guid followingUserId, CancellationToken cancellationToken = default);
    Task<bool> IsFriendAsync(Guid userId, Guid otherUserId, CancellationToken cancellationToken = default);
    Task<bool> CanViewAsync(Guid? viewerUserId, Guid ownerUserId, string visibility, CancellationToken cancellationToken = default);
    Task<bool> CanMessageAsync(Guid senderUserId, Guid recipientUserId, CancellationToken cancellationToken = default);
    Task<string> GetRelationshipStatusAsync(Guid currentUserId, Guid targetUserId, CancellationToken cancellationToken = default);
}

public interface IPrivacyService
{
    Task<ProfilePermissionsSnapshot> GetProfilePermissionsAsync(Guid? viewerUserId, User owner, CancellationToken cancellationToken = default);
    Task<bool> CanViewPostAsync(Guid? viewerUserId, Guid authorUserId, SocialVisibility postVisibility, CancellationToken cancellationToken = default);
    Task<bool> CanViewStoryAsync(Guid? viewerUserId, Guid authorUserId, SocialVisibility storyVisibility, CancellationToken cancellationToken = default);
}

public interface ISocialService
{
    Task<RelationshipResponse> FollowAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<RelationshipResponse> UnfollowAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<RelationshipResponse> RemoveFollowerAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<RelationshipResponse> AcceptFollowRequestAsync(Guid requestId, CancellationToken cancellationToken = default);
    Task<RelationshipResponse> RejectFollowRequestAsync(Guid requestId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<FollowRequestResponse>> GetPendingFollowRequestsAsync(CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<FollowRequestResponse>> GetSentFollowRequestsAsync(CancellationToken cancellationToken = default);
    Task<RelationshipResponse> CancelFollowRequestAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<PagedResult<SocialConnectionResponse>> GetFollowersAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PagedResult<SocialConnectionResponse>> GetFollowingAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<ConnectionSuggestionResponse>> GetConnectionSuggestionsAsync(int limit = 12, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<ConnectionSuggestionResponse>> GetPostEventConnectionsAsync(Guid? eventId = null, int limit = 12, CancellationToken cancellationToken = default);
    Task<RelationshipResponse> BlockAsync(Guid userId, BlockUserRequest request, CancellationToken cancellationToken = default);
    Task<RelationshipResponse> UnblockAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<UserResponse>> GetBlockedUsersAsync(CancellationToken cancellationToken = default);
    Task<PagedResult<PostResponse>> GetFeedAsync(int page, int pageSize, string scope = "network", string sort = "personalized", string? category = null, string? city = null, CancellationToken cancellationToken = default);
    Task<PagedResult<PostResponse>> GetUserPostsAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PostResponse> GetPostByIdAsync(Guid postId, CancellationToken cancellationToken = default);
    Task<PagedResult<PostCommentResponse>> GetPostCommentsAsync(Guid postId, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PagedResult<PostLikeUserResponse>> GetPostLikesAsync(Guid postId, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PostResponse> CreatePostAsync(CreatePostRequest request, CancellationToken cancellationToken = default);
    Task<PostResponse> UpdatePostAsync(Guid postId, UpdatePostRequest request, CancellationToken cancellationToken = default);
    Task DeletePostAsync(Guid postId, CancellationToken cancellationToken = default);
    Task<PostResponse> LikePostAsync(Guid postId, CancellationToken cancellationToken = default);
    Task<PostResponse> UnlikePostAsync(Guid postId, CancellationToken cancellationToken = default);
    Task<PostCommentResponse> CommentPostAsync(Guid postId, CreatePostCommentRequest request, CancellationToken cancellationToken = default);
    Task DeletePostCommentAsync(Guid postId, Guid commentId, CancellationToken cancellationToken = default);
    Task<PostResponse> SavePostAsync(Guid postId, CancellationToken cancellationToken = default);
    Task<PostResponse> UnsavePostAsync(Guid postId, CancellationToken cancellationToken = default);
    Task<PostResponse> SharePostAsync(Guid postId, SharePostRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<StoryResponse>> GetStoriesAsync(CancellationToken cancellationToken = default);
    Task<StoryResponse> GetStoryByIdAsync(Guid storyId, CancellationToken cancellationToken = default);
    Task<StoryResponse> CreateStoryAsync(CreateStoryRequest request, CancellationToken cancellationToken = default);
    Task<StoryResponse> ViewStoryAsync(Guid storyId, CancellationToken cancellationToken = default);
    Task<StoryResponse> ReactStoryAsync(Guid storyId, ReactStoryRequest request, CancellationToken cancellationToken = default);
    Task<ChatRoomDetailResponse> ReplyStoryAsync(Guid storyId, ReplyStoryRequest request, CancellationToken cancellationToken = default);
    Task<PagedResult<ClubResponse>> GetClubsAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<ClubResponse> GetClubByIdAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<ClubResponse> CreateClubAsync(CreateClubRequest request, CancellationToken cancellationToken = default);
    Task<ClubResponse> FollowClubAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<ClubResponse> UnfollowClubAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<ClubResponse> RequestClubMembershipAsync(Guid clubId, CreateClubJoinRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<ClubJoinRequestResponse>> GetClubJoinRequestsAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<ClubResponse> ApproveClubJoinRequestAsync(Guid clubId, Guid requestId, CancellationToken cancellationToken = default);
    Task<ClubResponse> RejectClubJoinRequestAsync(Guid clubId, Guid requestId, CancellationToken cancellationToken = default);
    Task<ClubResponse> UpdateClubMemberRoleAsync(Guid clubId, Guid userId, UpdateClubMemberRoleRequest request, CancellationToken cancellationToken = default);
    Task<ClubResponse> RemoveClubMemberAsync(Guid clubId, Guid userId, CancellationToken cancellationToken = default);
    Task<ClubEventReminderResponse> SendClubEventReminderAsync(Guid clubId, Guid eventId, SendClubEventReminderRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<ClubPollResponse>> GetClubPollsAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<ClubPollResponse> CreateClubPollAsync(Guid clubId, CreateClubPollRequest request, CancellationToken cancellationToken = default);
    Task<ClubPollResponse> VoteClubPollAsync(Guid clubId, Guid pollId, VoteClubPollRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<ClubAlbumItemResponse>> GetClubAlbumAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<ClubAlbumItemResponse> AddClubAlbumItemAsync(Guid clubId, CreateClubAlbumItemRequest request, CancellationToken cancellationToken = default);
    Task<ClubResponse> SetClubFavoriteAsync(Guid clubId, bool isFavorite, CancellationToken cancellationToken = default);
}

public interface IEventReminderService
{
    Task<int> SendDueRemindersAsync(CancellationToken cancellationToken = default);
}

public interface IFavoriteVenueSlotReminderService
{
    Task<int> SendAvailableSlotNotificationsAsync(CancellationToken cancellationToken = default);
}
