using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class Review : AuditableEntity
{
    public Guid ReviewerUserId { get; set; }
    public Guid? ReviewedUserId { get; set; }
    public Guid? VenueId { get; set; }
    public Guid? EventId { get; set; }
    public int Rating { get; set; }
    public string Comment { get; set; } = string.Empty;

    public User ReviewerUser { get; set; } = null!;
    public User? ReviewedUser { get; set; }
    public Venue? Venue { get; set; }
    public Event? Event { get; set; }
}

public sealed class Complaint : AuditableEntity
{
    public Guid ReporterUserId { get; set; }
    public Guid? TargetUserId { get; set; }
    public Guid? EventId { get; set; }
    public Guid? VenueId { get; set; }
    public Guid? PostId { get; set; }
    public Guid? PostCommentId { get; set; }
    public Guid? ClubId { get; set; }
    public Guid? ChatRoomId { get; set; }
    public Guid? ChatMessageId { get; set; }
    public ReportTargetType TargetType { get; set; } = ReportTargetType.User;
    public string Reason { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public ComplaintStatus Status { get; set; } = ComplaintStatus.Open;

    public User ReporterUser { get; set; } = null!;
    public User? TargetUser { get; set; }
    public Event? Event { get; set; }
    public Venue? Venue { get; set; }
    public Post? Post { get; set; }
    public PostComment? PostComment { get; set; }
    public Club? Club { get; set; }
    public ChatRoom? ChatRoom { get; set; }
    public ChatMessage? ChatMessage { get; set; }
}

public sealed class AdminAuditLog : AuditableEntity
{
    public Guid AdminUserId { get; set; }
    public string Action { get; set; } = string.Empty;
    public string TargetType { get; set; } = string.Empty;
    public Guid? TargetId { get; set; }
    public string Summary { get; set; } = string.Empty;
    public string? Reason { get; set; }
    public string? MetadataJson { get; set; }

    public User AdminUser { get; set; } = null!;
}

public sealed class Notification : AuditableEntity
{
    public Guid UserId { get; set; }
    public string Title { get; set; } = string.Empty;
    public string Body { get; set; } = string.Empty;
    public string Type { get; set; } = string.Empty;
    public string? DataJson { get; set; }
    public bool IsRead { get; set; }

    public User User { get; set; } = null!;
}

public sealed class NotificationPreference : AuditableEntity
{
    public Guid UserId { get; set; }
    public bool SocialEnabled { get; set; } = true;
    public bool ChatEnabled { get; set; } = true;
    public bool EventEnabled { get; set; } = true;
    public bool ReservationEnabled { get; set; } = true;
    public bool SystemEnabled { get; set; } = true;

    public User User { get; set; } = null!;
}

public sealed class NotificationTypeMute : AuditableEntity
{
    public Guid UserId { get; set; }
    public string Type { get; set; } = string.Empty;

    public User User { get; set; } = null!;
}
