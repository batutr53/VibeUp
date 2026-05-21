using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class Team : AuditableEntity
{
    public Guid CaptainUserId { get; set; }
    public string Name { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string? LogoUrl { get; set; }
    public string SportType { get; set; } = string.Empty;
    public string City { get; set; } = string.Empty;
    public string District { get; set; } = string.Empty;
    public TeamLevel Level { get; set; }
    public int PlayerCount { get; set; }
    public int MaxPlayerCount { get; set; }
    public bool IsRecruiting { get; set; } = true;
    public string OpenPositions { get; set; } = string.Empty;

    public User CaptainUser { get; set; } = null!;
    public ICollection<TeamMember> Members { get; set; } = new List<TeamMember>();
    public ICollection<TeamJoinRequest> JoinRequests { get; set; } = new List<TeamJoinRequest>();
}

public sealed class TeamMember : AuditableEntity
{
    public Guid TeamId { get; set; }
    public Guid UserId { get; set; }
    public TeamMemberRole Role { get; set; }
    public DateTime JoinedAt { get; set; }

    public Team Team { get; set; } = null!;
    public User User { get; set; } = null!;
}

public sealed class TeamJoinRequest : AuditableEntity
{
    public Guid TeamId { get; set; }
    public Guid UserId { get; set; }
    public string Message { get; set; } = string.Empty;
    public string PreferredPosition { get; set; } = string.Empty;
    public JoinRequestStatus Status { get; set; }
    public DateTime RespondedAt { get; set; }

    public Team Team { get; set; } = null!;
    public User User { get; set; } = null!;
}
