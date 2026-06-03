namespace VibeUp.Contracts.Requests;

public sealed class CreatePostRequest
{
    public string Text { get; set; } = string.Empty;
    public string Visibility { get; set; } = "Public";
    public Guid? EventId { get; set; }
    public Guid? ClubId { get; set; }
    public IReadOnlyCollection<CreatePostMediaRequest> Media { get; set; } = Array.Empty<CreatePostMediaRequest>();
}

public sealed class CreatePostMediaRequest
{
    public string Type { get; set; } = "Image";
    public string Url { get; set; } = string.Empty;
    public string? ThumbnailUrl { get; set; }
}

public sealed class UpdatePostRequest
{
    public string Text { get; set; } = string.Empty;
    public string Visibility { get; set; } = "Public";
}

public sealed class CreatePostCommentRequest
{
    public string Text { get; set; } = string.Empty;
    public Guid? ParentCommentId { get; set; }
}

public sealed class SharePostRequest
{
    public Guid? TargetChatRoomId { get; set; }
}

public sealed class CreateStoryRequest
{
    public string Type { get; set; } = "Text";
    public string Text { get; set; } = string.Empty;
    public string? TextContent { get; set; }
    public string? Caption { get; set; }
    public string? MediaUrl { get; set; }
    public string? ThumbnailUrl { get; set; }
    public string? BackgroundColor { get; set; }
    public string? TextColor { get; set; }
    public string? FontStyle { get; set; }
    public int? DurationSeconds { get; set; }
    public string Visibility { get; set; } = "Everyone";
    public IReadOnlyCollection<Guid> CustomViewerUserIds { get; set; } = Array.Empty<Guid>();
}

public sealed class ReactStoryRequest
{
    public string Type { get; set; } = "Like";
    public string? ReactionType { get; set; }
}

public sealed class ReplyStoryRequest
{
    public string Text { get; set; } = string.Empty;
}

public sealed class CreateDirectChatRequest
{
    public Guid UserId { get; set; }
}

public sealed class CreateClubRequest
{
    public string Name { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string? CoverImageUrl { get; set; }
    public string Visibility { get; set; } = "Public";
    public bool CreateChatRoom { get; set; } = true;
}

public sealed class CreateClubJoinRequest
{
    public string? Message { get; set; }
}

public sealed class UpdateClubMemberRoleRequest
{
    public string Role { get; set; } = string.Empty;
    public bool? CanManageMembers { get; set; }
    public bool? CanManageEvents { get; set; }
    public bool? CanSendAnnouncements { get; set; }
    public bool? CanViewAnalytics { get; set; }
}

public sealed class SendClubEventReminderRequest
{
    public string? Message { get; set; }
}

public sealed class CreateClubPollRequest
{
    public string Question { get; set; } = string.Empty;
    public IReadOnlyCollection<string> Options { get; set; } = Array.Empty<string>();
    public DateTime? ClosesAt { get; set; }
}

public sealed class VoteClubPollRequest
{
    public Guid OptionId { get; set; }
}

public sealed class CreateClubAlbumItemRequest
{
    public string Url { get; set; } = string.Empty;
    public string? ThumbnailUrl { get; set; }
    public string? Caption { get; set; }
}
