namespace VibeUp.Contracts.Responses;

public sealed class ProfilePermissionsResponse
{
    public bool CanViewProfile { get; set; }
    public bool CanViewPosts { get; set; }
    public bool CanViewStories { get; set; }
    public bool CanViewJoinedEvents { get; set; }
    public bool CanViewCreatedEvents { get; set; }
    public bool CanViewFollowers { get; set; }
    public bool CanViewFollowing { get; set; }
    public bool CanViewMutualFriends { get; set; }
    public bool CanViewBadges { get; set; }
    public bool CanMessage { get; set; }
    public bool CanFollow { get; set; }
    public bool CanBlock { get; set; }
    public bool CanReport { get; set; }
}

public sealed class ProfileStatsResponse
{
    public int FollowersCount { get; set; }
    public int FollowingCount { get; set; }
    public int FriendsCount { get; set; }
    public int PostsCount { get; set; }
    public int StoriesCount { get; set; }
    public int JoinedEventsCount { get; set; }
    public int CreatedEventsCount { get; set; }
    public int ClubsCount { get; set; }
    public int BadgesCount { get; set; }
    public int ActiveEventsCount { get; set; }
    public int PastEventsCount { get; set; }
}

public sealed class ProfileMutualSummaryResponse
{
    public int FriendsCount { get; set; }
    public int EventsCount { get; set; }
    public int ClubsCount { get; set; }
    public IReadOnlyCollection<UserMiniResponse> FriendsPreview { get; set; } = Array.Empty<UserMiniResponse>();
    public IReadOnlyCollection<EventListItemResponse> EventsPreview { get; set; } = Array.Empty<EventListItemResponse>();
    public IReadOnlyCollection<ClubResponse> ClubsPreview { get; set; } = Array.Empty<ClubResponse>();
}

public sealed class ProfilePreviewsResponse
{
    public IReadOnlyCollection<StoryResponse> ActiveStories { get; set; } = Array.Empty<StoryResponse>();
    public IReadOnlyCollection<PostResponse> RecentPosts { get; set; } = Array.Empty<PostResponse>();
    public IReadOnlyCollection<EventListItemResponse> UpcomingEvents { get; set; } = Array.Empty<EventListItemResponse>();
    public IReadOnlyCollection<EventListItemResponse> PastEvents { get; set; } = Array.Empty<EventListItemResponse>();
    public IReadOnlyCollection<EventListItemResponse> CreatedEvents { get; set; } = Array.Empty<EventListItemResponse>();
    public IReadOnlyCollection<ClubResponse> Clubs { get; set; } = Array.Empty<ClubResponse>();
    public IReadOnlyCollection<BadgeResponse> Badges { get; set; } = Array.Empty<BadgeResponse>();
}

public sealed class ProfileCompletionResponse
{
    public int CompletionPercent { get; set; }
    public IReadOnlyCollection<string> MissingFields { get; set; } = Array.Empty<string>();
    public string? NextSuggestion { get; set; }
}

public sealed class ProfileEventsSectionResponse
{
    public IReadOnlyCollection<EventListItemResponse> UpcomingJoined { get; set; } = Array.Empty<EventListItemResponse>();
    public IReadOnlyCollection<EventListItemResponse> PastJoined { get; set; } = Array.Empty<EventListItemResponse>();
    public IReadOnlyCollection<EventListItemResponse> Created { get; set; } = Array.Empty<EventListItemResponse>();
}

public sealed class ProfileDetailResponse
{
    public Guid UserId { get; set; }
    public string? Username { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? ProfileImageUrl { get; set; }
    public string? CoverImageUrl { get; set; }
    public string? Bio { get; set; }
    public string City { get; set; } = string.Empty;
    public string? District { get; set; }
    public string? Gender { get; set; }
    public DateOnly? BirthDate { get; set; }
    public int? Age { get; set; }
    public DateTime MemberSince { get; set; }
    public bool IsPrivate { get; set; }
    public bool CanViewProfile { get; set; }
    public string RelationshipStatus { get; set; } = "None";
    public bool IsFollowing { get; set; }
    public bool IsFollower { get; set; }
    public bool IsFriend { get; set; }
    public bool HasPendingFollowRequest { get; set; }
    public bool HasIncomingFollowRequest { get; set; }
    public bool IsBlockedByMe { get; set; }
    public bool HasBlockedMe { get; set; }
    public string? Message { get; set; }
    public string? ShareUrl { get; set; }
    public int TrustScore { get; set; }
    public string? TrustScoreLabel { get; set; }
    public IReadOnlyCollection<string> Interests { get; set; } = Array.Empty<string>();
    public IReadOnlyCollection<string> ActivityPreferences { get; set; } = Array.Empty<string>();
    public IReadOnlyDictionary<string, string> SocialLinks { get; set; } = new Dictionary<string, string>();
    public ProfilePermissionsResponse Permissions { get; set; } = new();
    public ProfileStatsResponse Stats { get; set; } = new();
    public GamificationSummaryResponse? Gamification { get; set; }
    public ProfileMutualSummaryResponse Mutual { get; set; } = new();
    public ProfilePreviewsResponse Previews { get; set; } = new();
    public ProfileCompletionResponse? ProfileCompletion { get; set; }
}
