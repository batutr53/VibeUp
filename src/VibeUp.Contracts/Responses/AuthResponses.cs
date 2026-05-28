namespace VibeUp.Contracts.Responses;

public sealed class UserResponse
{
    public Guid Id { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public string Phone { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string? CoverImageUrl { get; set; }
    public string? Bio { get; set; }
    public IReadOnlyCollection<string> Interests { get; set; } = Array.Empty<string>();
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
}

public sealed class AuthResponse
{
    public string AccessToken { get; set; } = string.Empty;
    public string RefreshToken { get; set; } = string.Empty;
    public DateTime ExpiresAt { get; set; }
    public UserResponse User { get; set; } = new();
}
