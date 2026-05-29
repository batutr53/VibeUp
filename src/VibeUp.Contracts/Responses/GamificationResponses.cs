namespace VibeUp.Contracts.Responses;

public sealed class BadgeResponse
{
    public Guid Id { get; set; }
    public string Code { get; set; } = string.Empty;
    public string Name { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string Category { get; set; } = string.Empty;
    public string? IconUrl { get; set; }
    public string? Color { get; set; }
    public bool IsEarned { get; set; }
    public DateTime? EarnedAt { get; set; }
    public bool IsSeen { get; set; } = true;
    public bool IsSecret { get; set; }
}

public sealed class GamificationSummaryResponse
{
    public Guid UserId { get; set; }
    public int TotalXp { get; set; }
    public int Level { get; set; }
    public string LevelName { get; set; } = string.Empty;
    public int CurrentLevelMinXp { get; set; }
    public int? NextLevelXp { get; set; }
    public int ProgressToNextLevelPercent { get; set; }
    public int EarnedBadgeCount { get; set; }
    public int UnseenBadgeCount { get; set; }
    public IReadOnlyCollection<BadgeResponse> FeaturedBadges { get; set; } = Array.Empty<BadgeResponse>();
}
