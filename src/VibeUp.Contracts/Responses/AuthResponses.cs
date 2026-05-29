namespace VibeUp.Contracts.Responses;

public sealed class UserResponse
{
    public Guid Id { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string FirstName { get; set; } = string.Empty;
    public string LastName { get; set; } = string.Empty;
    public string? Username { get; set; }
    public string Email { get; set; } = string.Empty;
    public string Phone { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string? CoverImageUrl { get; set; }
    public string? Bio { get; set; }
    public DateOnly? BirthDate { get; set; }
    public string City { get; set; } = string.Empty;
    public string? District { get; set; }
    public string? Gender { get; set; }
    public IReadOnlyCollection<string> Interests { get; set; } = Array.Empty<string>();
    public IReadOnlyCollection<string> ActivityPreferences { get; set; } = Array.Empty<string>();
    public IReadOnlyCollection<string> PurposePreferences { get; set; } = Array.Empty<string>();
    public IReadOnlyDictionary<string, string> SocialLinks { get; set; } = new Dictionary<string, string>();
    public bool IsEmailVerified { get; set; }
    public bool IsPhoneVerified { get; set; }
    public bool IsOnboardingCompleted { get; set; }
    public int ProfileCompletionPercent { get; set; }
    public int TrustScore { get; set; }
    public decimal Rating { get; set; }
    public int JoinedEventCount { get; set; }
    public int CreatedEventCount { get; set; }
    public int FollowerCount { get; set; }
    public int FollowingCount { get; set; }
    public int FriendCount { get; set; }
    public int PostCount { get; set; }
    public int StoryCount { get; set; }
    public string Role { get; set; } = string.Empty;
    public string ProfileVisibility { get; set; } = "Public";
    public string JoinedEventsVisibility { get; set; } = "Public";
    public string CreatedEventsVisibility { get; set; } = "Public";
    public bool ShowPastEvents { get; set; } = true;
    public bool ShowActiveEvents { get; set; } = true;
    public string MessagePermission { get; set; } = "Everyone";
    public string RelationshipStatus { get; set; } = "None";
    public bool CanViewFullProfile { get; set; } = true;
    public bool CanMessage { get; set; } = false;
    public bool IsBlockedByCurrentUser { get; set; }
    public bool HasBlockedCurrentUser { get; set; }
    public int? MutualFriendsCount { get; set; }
    public int? MutualEventsCount { get; set; }
    public bool CanViewProfile { get; set; } = true;
    public bool CanViewPosts { get; set; } = true;
    public bool CanViewStories { get; set; } = true;
    public bool CanViewJoinedEvents { get; set; } = true;
    public bool CanViewCreatedEvents { get; set; } = true;
    public bool CanSendMessage { get; set; }
    public bool IsPrivate { get; set; }
    public bool IsBlocked { get; set; }
    public string DefaultPostVisibility { get; set; } = "Public";
    public string DefaultStoryVisibility { get; set; } = "Public";
    public bool ShowMutualEvents { get; set; } = true;
    public bool ShowOnlineStatus { get; set; } = true;
    public bool ShowReadReceipts { get; set; } = true;
    public bool HasActiveStory { get; set; }
    public bool HasUnviewedStory { get; set; }
    public int ActiveStoryCount { get; set; }
    public GamificationSummaryResponse? Gamification { get; set; }
}

public sealed class AuthResponse
{
    public string AccessToken { get; set; } = string.Empty;
    public string RefreshToken { get; set; } = string.Empty;
    public DateTime ExpiresAt { get; set; }
    public UserResponse User { get; set; } = new();
    public bool RequiresVerification { get; set; }
    public string VerificationChannel { get; set; } = string.Empty;
}

public sealed class CheckUsernameResponse
{
    public string Username { get; set; } = string.Empty;
    public bool IsAvailable { get; set; }
    public string? Message { get; set; }
}

public sealed class OnboardingStatusResponse
{
    public bool IsEmailVerified { get; set; }
    public bool IsPhoneVerified { get; set; }
    public bool IsOnboardingCompleted { get; set; }
    public int ProfileCompletionPercent { get; set; }
    public IReadOnlyCollection<string> MissingFields { get; set; } = Array.Empty<string>();
    public UserResponse User { get; set; } = new();
}
