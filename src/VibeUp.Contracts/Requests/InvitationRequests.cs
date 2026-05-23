namespace VibeUp.Contracts.Requests;

public sealed class CreateEventInvitationRequest
{
    public Guid InvitedUserId { get; set; }
    public string? Message { get; set; }
}
