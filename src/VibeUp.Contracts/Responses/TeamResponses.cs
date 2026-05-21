namespace VibeUp.Contracts.Responses;

public sealed class TeamMemberResponse
{
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string Role { get; set; } = string.Empty;
    public DateTime JoinedAt { get; set; }
}

public sealed class TeamListItemResponse
{
    public Guid Id { get; set; }
    public string Name { get; set; } = string.Empty;
    public string SportType { get; set; } = string.Empty;
    public string City { get; set; } = string.Empty;
    public string District { get; set; } = string.Empty;
    public string CaptainName { get; set; } = string.Empty;
    public int PlayerCount { get; set; }
    public int MaxPlayerCount { get; set; }
    public string Level { get; set; } = string.Empty;
    public string OpenPositions { get; set; } = string.Empty;
    public string? LogoUrl { get; set; }
    public bool IsRecruiting { get; set; }
}

public sealed class TeamDetailResponse
{
    public Guid Id { get; set; }
    public string Name { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string? LogoUrl { get; set; }
    public string SportType { get; set; } = string.Empty;
    public string City { get; set; } = string.Empty;
    public string District { get; set; } = string.Empty;
    public string CaptainName { get; set; } = string.Empty;
    public int PlayerCount { get; set; }
    public int MaxPlayerCount { get; set; }
    public string Level { get; set; } = string.Empty;
    public string OpenPositions { get; set; } = string.Empty;
    public IReadOnlyCollection<TeamMemberResponse> Members { get; set; } = Array.Empty<TeamMemberResponse>();
    public bool IsRecruiting { get; set; }
}
