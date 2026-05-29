namespace VibeUp.Contracts.Responses;

public sealed class EventInvitationResponse
{
    public Guid Id { get; set; }
    public Guid EventId { get; set; }
    public string EventTitle { get; set; } = string.Empty;
    public string? EventCoverImageUrl { get; set; }
    public DateTime EventStartsAt { get; set; }
    public string EventCity { get; set; } = string.Empty;
    public string EventDistrict { get; set; } = string.Empty;
    public Guid? InvitedUserId { get; set; }
    public string? InvitedUserName { get; set; }
    public string? InvitedUserAvatarUrl { get; set; }
    public Guid InvitedByUserId { get; set; }
    public string InvitedByUserName { get; set; } = string.Empty;
    public string? InvitedByUsername { get; set; }
    public string? InvitedByAvatarUrl { get; set; }
    public string InviteType { get; set; } = string.Empty;
    public string? Message { get; set; }
    public string Status { get; set; } = string.Empty;
    public string? ShareUrl { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime? ExpiresAt { get; set; }
}

public sealed class EventInviteBulkResponse
{
    public IReadOnlyCollection<EventInvitationResponse> Items { get; set; } = Array.Empty<EventInvitationResponse>();
    public IReadOnlyCollection<string> SkippedUserIds { get; set; } = Array.Empty<string>();
}

public sealed class EventShareLinkResponse
{
    public string ShareUrl { get; set; } = string.Empty;
    public string DeepLink { get; set; } = string.Empty;
    public string ShareText { get; set; } = string.Empty;
    public Guid EventId { get; set; }
    public string ShareToken { get; set; } = string.Empty;
}

public sealed class EventFriendGoingResponse
{
    public int FriendsCount { get; set; }
    public IReadOnlyCollection<UserMiniResponse> Friends { get; set; } = Array.Empty<UserMiniResponse>();
}

public sealed class UserMiniResponse
{
    public Guid Id { get; set; }
    public string? Username { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? ProfileImageUrl { get; set; }
}

public sealed class EventInviteStatsResponse
{
    public int PendingCount { get; set; }
    public int AcceptedCount { get; set; }
}
