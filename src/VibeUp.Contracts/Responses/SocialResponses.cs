namespace VibeUp.Contracts.Responses;

public sealed class RelationshipResponse
{
    public Guid UserId { get; set; }
    public string Status { get; set; } = "None";
    public bool CanMessage { get; set; }
    public bool IsBlockedByCurrentUser { get; set; }
    public bool HasBlockedCurrentUser { get; set; }
}

public sealed class FollowRequestResponse
{
    public Guid Id { get; set; }
    public Guid FollowerUserId { get; set; }
    public string FollowerFullName { get; set; } = string.Empty;
    public string? FollowerAvatarUrl { get; set; }
    public Guid FollowingUserId { get; set; }
    public string FollowingFullName { get; set; } = string.Empty;
    public string? FollowingAvatarUrl { get; set; }
    public string Status { get; set; } = string.Empty;
    public DateTime RequestedAt { get; set; }
}

public sealed class SocialConnectionResponse
{
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? Username { get; set; }
    public string? AvatarUrl { get; set; }
    public string RelationshipStatus { get; set; } = "None";
    public bool CanMessage { get; set; }
}

public sealed class ConnectionSuggestionResponse
{
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? Username { get; set; }
    public string? AvatarUrl { get; set; }
    public int MutualFriendCount { get; set; }
    public int SharedEventCount { get; set; }
    public string Reason { get; set; } = string.Empty;
}

public sealed class PostMediaResponse
{
    public Guid Id { get; set; }
    public string Type { get; set; } = string.Empty;
    public string Url { get; set; } = string.Empty;
    public string? ThumbnailUrl { get; set; }
    public int DisplayOrder { get; set; }
}

public sealed class SocialMediaUploadResponse
{
    public string Url { get; set; } = string.Empty;
    public string Type { get; set; } = "Image";
    public string? ThumbnailUrl { get; set; }
    public string ContentType { get; set; } = string.Empty;
}

public sealed class PostCommentResponse
{
    public Guid Id { get; set; }
    public Guid PostId { get; set; }
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string Text { get; set; } = string.Empty;
    public Guid? ParentCommentId { get; set; }
    public DateTime CreatedAt { get; set; }
}

public sealed class AdminPostCommentResponse
{
    public Guid Id { get; set; }
    public Guid PostId { get; set; }
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string Text { get; set; } = string.Empty;
    public Guid? ParentCommentId { get; set; }
    public DateTime CreatedAt { get; set; }
    public string? PostAuthorName { get; set; }
    public string? PostTextPreview { get; set; }
}

public sealed class PostLikeUserResponse
{
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string RelationshipStatus { get; set; } = "None";
    public DateTime LikedAt { get; set; }
}

public sealed class PostResponse
{
    public Guid Id { get; set; }
    public Guid AuthorUserId { get; set; }
    public string AuthorFullName { get; set; } = string.Empty;
    public string? AuthorAvatarUrl { get; set; }
    public Guid? EventId { get; set; }
    public string? EventTitle { get; set; }
    public Guid? ClubId { get; set; }
    public string? ClubName { get; set; }
    public string Text { get; set; } = string.Empty;
    public string Visibility { get; set; } = string.Empty;
    public int LikeCount { get; set; }
    public int CommentCount { get; set; }
    public int ShareCount { get; set; }
    public int SaveCount { get; set; }
    public bool IsLikedByCurrentUser { get; set; }
    public bool IsSavedByCurrentUser { get; set; }
    public IReadOnlyCollection<PostMediaResponse> Media { get; set; } = Array.Empty<PostMediaResponse>();
    public DateTime CreatedAt { get; set; }
}

public sealed class ClubResponse
{
    public Guid Id { get; set; }
    public Guid OwnerUserId { get; set; }
    public string Name { get; set; } = string.Empty;
    public string Slug { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string? CoverImageUrl { get; set; }
    public string Visibility { get; set; } = string.Empty;
    public int FollowerCount { get; set; }
    public int MemberCount { get; set; }
    public Guid? ChatRoomId { get; set; }
    public bool IsFollowedByCurrentUser { get; set; }
    public bool IsFavoriteByCurrentUser { get; set; }
    public bool IsMember { get; set; }
    public bool HasPendingJoinRequest { get; set; }
    public bool CanManageMembers { get; set; }
    public bool CanManageEvents { get; set; }
    public bool CanSendAnnouncements { get; set; }
    public bool CanViewAnalytics { get; set; }
    public string? CurrentUserMembershipRole { get; set; }
    public ClubOperationalStatsResponse? OperationalStats { get; set; }
    public IReadOnlyCollection<ClubCalendarEventResponse> UpcomingEvents { get; set; } = Array.Empty<ClubCalendarEventResponse>();
    public IReadOnlyCollection<ClubMemberResponse> Members { get; set; } = Array.Empty<ClubMemberResponse>();
    public IReadOnlyCollection<ClubJoinRequestResponse> PendingJoinRequests { get; set; } = Array.Empty<ClubJoinRequestResponse>();
    public IReadOnlyCollection<ClubPollResponse> Polls { get; set; } = Array.Empty<ClubPollResponse>();
    public IReadOnlyCollection<ClubAlbumItemResponse> AlbumPreview { get; set; } = Array.Empty<ClubAlbumItemResponse>();
}

public sealed class ClubPollResponse
{
    public Guid Id { get; set; }
    public string Question { get; set; } = string.Empty;
    public DateTime? ClosesAt { get; set; }
    public bool IsClosed { get; set; }
    public int TotalVoteCount { get; set; }
    public Guid? SelectedOptionId { get; set; }
    public IReadOnlyCollection<ClubPollOptionResponse> Options { get; set; } = Array.Empty<ClubPollOptionResponse>();
}

public sealed class ClubPollOptionResponse
{
    public Guid Id { get; set; }
    public string Text { get; set; } = string.Empty;
    public int VoteCount { get; set; }
}

public sealed class ClubAlbumItemResponse
{
    public Guid PostId { get; set; }
    public Guid MediaId { get; set; }
    public string Url { get; set; } = string.Empty;
    public string? ThumbnailUrl { get; set; }
    public string Caption { get; set; } = string.Empty;
    public DateTime CreatedAt { get; set; }
}

public sealed class ClubMemberResponse
{
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? Username { get; set; }
    public string? AvatarUrl { get; set; }
    public string Role { get; set; } = string.Empty;
    public bool CanManageMembers { get; set; }
    public bool CanManageEvents { get; set; }
    public bool CanSendAnnouncements { get; set; }
    public bool CanViewAnalytics { get; set; }
    public DateTime JoinedAt { get; set; }
}

public sealed class ClubCalendarEventResponse
{
    public Guid Id { get; set; }
    public string Title { get; set; } = string.Empty;
    public DateTime StartDate { get; set; }
    public DateTime EndDate { get; set; }
    public int CurrentParticipants { get; set; }
    public int MaxParticipants { get; set; }
    public Guid? RecurrenceGroupId { get; set; }
    public int RecurrenceIndex { get; set; }
}

public sealed class ClubOperationalStatsResponse
{
    public int PendingJoinRequestCount { get; set; }
    public int ModeratorCount { get; set; }
    public int NewMemberCountLast30Days { get; set; }
    public int EventCount { get; set; }
    public int UpcomingEventCount { get; set; }
    public int TotalApprovedParticipantCount { get; set; }
    public int ActiveWaitlistCount { get; set; }
    public int CheckedInParticipantCount { get; set; }
}

public sealed class ClubEventReminderResponse
{
    public Guid ClubId { get; set; }
    public Guid EventId { get; set; }
    public int NotifiedParticipantCount { get; set; }
}

public sealed class ClubJoinRequestResponse
{
    public Guid Id { get; set; }
    public Guid ClubId { get; set; }
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? Username { get; set; }
    public string? AvatarUrl { get; set; }
    public string? Message { get; set; }
    public string Status { get; set; } = string.Empty;
    public DateTime RequestedAt { get; set; }
    public DateTime? RespondedAt { get; set; }
}
