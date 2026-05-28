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
}

public sealed class BlockUserRequest
{
    public string? Reason { get; set; }
}
