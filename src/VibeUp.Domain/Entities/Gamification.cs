using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class BadgeDefinition : AuditableEntity
{
    public string Code { get; set; } = string.Empty;
    public string Name { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public BadgeCategory Category { get; set; }
    public string? IconUrl { get; set; }
    public string? Color { get; set; }
    public BadgeRequirementType RequirementType { get; set; }
    public int RequirementValue { get; set; }
    public string? RequirementKey { get; set; }
    public bool IsActive { get; set; } = true;
    public bool IsSecret { get; set; }
    public int SortOrder { get; set; }
}

public sealed class UserBadge : AuditableEntity
{
    public Guid UserId { get; set; }
    public Guid BadgeDefinitionId { get; set; }
    public DateTime EarnedAt { get; set; }
    public GamificationSourceType SourceType { get; set; } = GamificationSourceType.System;
    public Guid? SourceId { get; set; }
    public bool IsSeen { get; set; }

    public User User { get; set; } = null!;
    public BadgeDefinition BadgeDefinition { get; set; } = null!;
}

public sealed class UserGamificationStats : AuditableEntity
{
    public Guid UserId { get; set; }
    public int TotalXp { get; set; }
    public int Level { get; set; } = 1;
    public string LevelName { get; set; } = "Yeni Uye";
    public int JoinedEventsCount { get; set; }
    public int CreatedEventsCount { get; set; }
    public int CheckInCount { get; set; }
    public int PostCount { get; set; }
    public int StoryCount { get; set; }
    public int FollowersCount { get; set; }
    public int ClubsJoinedCount { get; set; }
    public int ClubsCreatedCount { get; set; }
    public DateTime LastCalculatedAt { get; set; }

    public User User { get; set; } = null!;
}

public sealed class UserXpTransaction : BaseEntity
{
    public Guid UserId { get; set; }
    public int Amount { get; set; }
    public XpReason Reason { get; set; }
    public GamificationSourceType SourceType { get; set; }
    public Guid? SourceId { get; set; }
    public DateTime CreatedAt { get; set; }

    public User User { get; set; } = null!;
}
