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
    public string Status { get; set; } = string.Empty;
    public DateTime RequestedAt { get; set; }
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

public sealed class StoryResponse
{
    public Guid Id { get; set; }
    public Guid AuthorUserId { get; set; }
    public string AuthorFullName { get; set; } = string.Empty;
    public string? AuthorAvatarUrl { get; set; }
    public string Type { get; set; } = string.Empty;
    public string Text { get; set; } = string.Empty;
    public string? MediaUrl { get; set; }
    public string? ThumbnailUrl { get; set; }
    public string Visibility { get; set; } = string.Empty;
    public int ViewCount { get; set; }
    public int ReactionCount { get; set; }
    public bool IsViewedByCurrentUser { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime ExpiresAt { get; set; }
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
    public bool IsMember { get; set; }
}
