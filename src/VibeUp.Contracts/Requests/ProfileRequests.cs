namespace VibeUp.Contracts.Requests;

public sealed class UpdateProfileRequest
{
    public string FullName { get; set; } = string.Empty;
    public string Phone { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string? CoverImageUrl { get; set; }
    public string? Bio { get; set; }
    public IReadOnlyCollection<string> Interests { get; set; } = Array.Empty<string>();
    public string ProfileVisibility { get; set; } = "Public";
    public string JoinedEventsVisibility { get; set; } = "Public";
    public string CreatedEventsVisibility { get; set; } = "Public";
    public bool ShowPastEvents { get; set; } = true;
    public bool ShowActiveEvents { get; set; } = true;
    public string MessagePermission { get; set; } = "Everyone";
}

public sealed class UpdatePrivacySettingsRequest
{
    public string ProfileVisibility { get; set; } = "Public";
    public string JoinedEventsVisibility { get; set; } = "Public";
    public string CreatedEventsVisibility { get; set; } = "Public";
    public bool ShowPastEvents { get; set; } = true;
    public bool ShowActiveEvents { get; set; } = true;
    public string MessagePermission { get; set; } = "Everyone";
    public string DefaultPostVisibility { get; set; } = "Public";
    public string DefaultStoryVisibility { get; set; } = "Public";
    public bool ShowMutualEvents { get; set; } = true;
    public bool ShowOnlineStatus { get; set; } = true;
    public bool ShowReadReceipts { get; set; } = true;
}

public sealed class UpdateBasicProfileRequest
{
    public string Username { get; set; } = string.Empty;
    public DateOnly? BirthDate { get; set; }
    public string City { get; set; } = string.Empty;
    public string? District { get; set; }
    public string? AvatarUrl { get; set; }
    public string? Bio { get; set; }
    public string? Gender { get; set; }
    public string? CoverImageUrl { get; set; }
}

public sealed class UpdateInterestsRequest
{
    public IReadOnlyCollection<string> Interests { get; set; } = Array.Empty<string>();
    public IReadOnlyCollection<string> ActivityPreferences { get; set; } = Array.Empty<string>();
}

public sealed class UpdatePreferencesRequest
{
    public IReadOnlyCollection<string> PurposePreferences { get; set; } = Array.Empty<string>();
    public IReadOnlyDictionary<string, string> SocialLinks { get; set; } = new Dictionary<string, string>();
}

public sealed class OnboardingCompleteRequest
{
    public bool Completed { get; set; } = true;
}

public sealed class BlockUserRequest
{
    public string? Reason { get; set; }
}
