using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class DeviceToken : AuditableEntity
{
    public Guid UserId { get; set; }
    public string Token { get; set; } = string.Empty;
    public string Platform { get; set; } = string.Empty;
    public string? DeviceName { get; set; }
    public bool IsActive { get; set; } = true;
    public DateTime? LastUsedAt { get; set; }

    public User User { get; set; } = null!;
}

public sealed class EventInvitation : AuditableEntity
{
    public Guid EventId { get; set; }
    public Guid? InvitedUserId { get; set; }
    public Guid InvitedByUserId { get; set; }
    public EventInviteType InviteType { get; set; } = EventInviteType.InAppUserInvite;
    public string? Message { get; set; }
    public EventInvitationStatus Status { get; set; } = EventInvitationStatus.Pending;
    public string? ShareToken { get; set; }
    public string? ShareUrl { get; set; }
    public DateTime? AcceptedAt { get; set; }
    public DateTime? DeclinedAt { get; set; }
    public DateTime? CancelledAt { get; set; }
    public DateTime? ExpiresAt { get; set; }
    public DateTime? RespondedAt { get; set; }

    public Event Event { get; set; } = null!;
    public User? InvitedUser { get; set; }
    public User InvitedByUser { get; set; } = null!;
}
