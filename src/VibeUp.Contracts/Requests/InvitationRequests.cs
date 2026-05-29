namespace VibeUp.Contracts.Requests;

public sealed class CreateEventInvitationRequest
{
    public Guid InvitedUserId { get; set; }
    public string? Message { get; set; }
}

public sealed class CreateEventInvitesRequest
{
    public IReadOnlyCollection<Guid> UserIds { get; set; } = Array.Empty<Guid>();
    public string? Message { get; set; }
}

public sealed class CreateEventShareLinkRequest
{
    public string? Message { get; set; }
}
