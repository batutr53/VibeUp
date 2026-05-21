using VibeUp.Contracts.Common;

namespace VibeUp.Contracts.Requests;

public sealed class TeamQueryRequest : PagedRequest
{
    public string? SportType { get; set; }
    public string? City { get; set; }
    public string? District { get; set; }
    public string? Level { get; set; }
    public bool? IsRecruiting { get; set; }
    public string? Search { get; set; }
}

public sealed class CreateTeamRequest
{
    public string Name { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string? LogoUrl { get; set; }
    public string SportType { get; set; } = string.Empty;
    public string City { get; set; } = string.Empty;
    public string District { get; set; } = string.Empty;
    public string Level { get; set; } = string.Empty;
    public int MaxPlayerCount { get; set; }
    public string OpenPositions { get; set; } = string.Empty;
}

public sealed class CreateTeamJoinRequest
{
    public string Message { get; set; } = string.Empty;
    public string PreferredPosition { get; set; } = string.Empty;
}
