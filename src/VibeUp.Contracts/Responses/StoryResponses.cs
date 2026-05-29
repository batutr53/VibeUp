namespace VibeUp.Contracts.Responses;

public sealed class StoryUserSummaryResponse
{
    public Guid Id { get; set; }
    public string? Username { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? ProfileImageUrl { get; set; }
}

public sealed class StoryResponse
{
    public Guid Id { get; set; }
    public Guid AuthorUserId { get; set; }
    public string AuthorFullName { get; set; } = string.Empty;
    public string? AuthorAvatarUrl { get; set; }
    public string? AuthorUsername { get; set; }
    public StoryUserSummaryResponse? User { get; set; }
    public string Type { get; set; } = string.Empty;
    public string MediaType { get; set; } = string.Empty;
    public string Text { get; set; } = string.Empty;
    public string? TextContent { get; set; }
    public string? Caption { get; set; }
    public string? MediaUrl { get; set; }
    public string? ThumbnailUrl { get; set; }
    public string? BackgroundColor { get; set; }
    public string? TextColor { get; set; }
    public string? FontStyle { get; set; }
    public string Visibility { get; set; } = string.Empty;
    public int? DurationSeconds { get; set; }
    public int ViewCount { get; set; }
    public int ReactionCount { get; set; }
    public bool IsViewedByCurrentUser { get; set; }
    public bool CanView { get; set; } = true;
    public bool CanReply { get; set; }
    public bool CanReact { get; set; }
    public bool CanDelete { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime ExpiresAt { get; set; }
}

public sealed class StoryFeedItemResponse
{
    public StoryUserSummaryResponse User { get; set; } = new();
    public bool HasUnviewedStory { get; set; }
    public int StoryCount { get; set; }
    public DateTime LatestStoryAt { get; set; }
    public IReadOnlyCollection<StoryResponse> Stories { get; set; } = Array.Empty<StoryResponse>();
}

public sealed class StoryFeedResponse
{
    public IReadOnlyCollection<StoryFeedItemResponse> Items { get; set; } = Array.Empty<StoryFeedItemResponse>();
    public int Page { get; set; }
    public int PageSize { get; set; }
    public bool HasNext { get; set; }
}

public sealed class StoryViewerItemResponse
{
    public StoryUserSummaryResponse Viewer { get; set; } = new();
    public DateTime ViewedAt { get; set; }
    public string? Reaction { get; set; }
}

public sealed class StoryViewersResponse
{
    public IReadOnlyCollection<StoryViewerItemResponse> Items { get; set; } = Array.Empty<StoryViewerItemResponse>();
    public int ViewCount { get; set; }
    public int Page { get; set; }
    public int PageSize { get; set; }
    public bool HasNext { get; set; }
}

public sealed class StoryReplyResultResponse
{
    public Guid StoryId { get; set; }
    public Guid ChatId { get; set; }
    public Guid MessageId { get; set; }
    public DateTime CreatedAt { get; set; }
}

public sealed class UserStorySummaryResponse
{
    public bool HasActiveStory { get; set; }
    public bool HasUnviewedStory { get; set; }
    public int ActiveStoryCount { get; set; }
}
