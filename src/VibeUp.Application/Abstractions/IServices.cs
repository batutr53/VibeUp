using VibeUp.Contracts.Common;
using VibeUp.Application.Common.Models;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;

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
}

public interface ICategoryService
{
    Task<IReadOnlyCollection<CategoryResponse>> GetAllAsync(CancellationToken cancellationToken = default);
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
    Task<PagedResult<EventInvitationResponse>> GetMyInvitationsAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<EventInvitationResponse> AcceptInvitationAsync(Guid invitationId, CancellationToken cancellationToken = default);
    Task<EventInvitationResponse> DeclineInvitationAsync(Guid invitationId, CancellationToken cancellationToken = default);
    Task<EventParticipantResponse> ApproveParticipantAsync(Guid id, Guid participantId, CancellationToken cancellationToken = default);
    Task<EventParticipantResponse> RejectParticipantAsync(Guid id, Guid participantId, CancellationToken cancellationToken = default);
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
    Task<VenueDetailResponse> UploadOwnershipProofAsync(Guid id, Stream stream, string fileName, string contentType, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueSlotResponse>> GetAvailabilityAsync(Guid id, VenueAvailabilityQueryRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueSlotResponse>> CreateSlotAsync(Guid id, CreateVenueSlotRequest request, CancellationToken cancellationToken = default);
}

public interface IReservationService
{
    Task<PagedResult<ReservationResponse>> GetMyReservationsAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<ReservationResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default);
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
}

public interface INotificationService
{
    Task<PagedResult<NotificationResponse>> GetMineAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task MarkAsReadAsync(Guid id, CancellationToken cancellationToken = default);
    Task RegisterDeviceTokenAsync(RegisterDeviceTokenRequest request, CancellationToken cancellationToken = default);
    Task RemoveDeviceTokenAsync(RemoveDeviceTokenRequest request, CancellationToken cancellationToken = default);
}

public interface IAdminService
{
    Task<PagedResult<UserResponse>> GetUsersAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PagedResult<EventListItemResponse>> GetEventsAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PagedResult<VenueListItemResponse>> GetVenuesAsync(int page, int pageSize, string? status = null, CancellationToken cancellationToken = default);
    Task<PagedResult<ReservationResponse>> GetReservationsAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task ApproveVenueAsync(Guid id, CancellationToken cancellationToken = default);
    Task RejectVenueAsync(Guid id, RejectVenueRequest request, CancellationToken cancellationToken = default);
    Task BlockUserAsync(Guid id, CancellationToken cancellationToken = default);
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
    Task<IReadOnlyCollection<ReservationHistoryResponse>> GetReservationHistoryAsync(Guid reservationId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueOwnerCalendarDayResponse>> GetCalendarAsync(VenueOwnerCalendarQueryRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueSlotResponse>> GetSlotsAsync(Guid venueId, VenueAvailabilityQueryRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<VenueSlotResponse>> CreateSlotAsync(Guid venueId, CreateVenueSlotRequest request, CancellationToken cancellationToken = default);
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

public interface ISocialService
{
    Task<RelationshipResponse> FollowAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<RelationshipResponse> UnfollowAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<RelationshipResponse> RemoveFollowerAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<RelationshipResponse> AcceptFollowRequestAsync(Guid requestId, CancellationToken cancellationToken = default);
    Task<RelationshipResponse> RejectFollowRequestAsync(Guid requestId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<FollowRequestResponse>> GetPendingFollowRequestsAsync(CancellationToken cancellationToken = default);
    Task<RelationshipResponse> BlockAsync(Guid userId, BlockUserRequest request, CancellationToken cancellationToken = default);
    Task<RelationshipResponse> UnblockAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<UserResponse>> GetBlockedUsersAsync(CancellationToken cancellationToken = default);
    Task<PagedResult<PostResponse>> GetFeedAsync(int page, int pageSize, string scope = "network", CancellationToken cancellationToken = default);
    Task<PagedResult<PostResponse>> GetUserPostsAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PostResponse> GetPostByIdAsync(Guid postId, CancellationToken cancellationToken = default);
    Task<PagedResult<PostCommentResponse>> GetPostCommentsAsync(Guid postId, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PagedResult<PostLikeUserResponse>> GetPostLikesAsync(Guid postId, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<PostResponse> CreatePostAsync(CreatePostRequest request, CancellationToken cancellationToken = default);
    Task<PostResponse> LikePostAsync(Guid postId, CancellationToken cancellationToken = default);
    Task<PostResponse> UnlikePostAsync(Guid postId, CancellationToken cancellationToken = default);
    Task<PostCommentResponse> CommentPostAsync(Guid postId, CreatePostCommentRequest request, CancellationToken cancellationToken = default);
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
    Task<ClubResponse> CreateClubAsync(CreateClubRequest request, CancellationToken cancellationToken = default);
    Task<ClubResponse> FollowClubAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<ClubResponse> UnfollowClubAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<ClubResponse> RequestClubMembershipAsync(Guid clubId, CreateClubJoinRequest request, CancellationToken cancellationToken = default);
}
