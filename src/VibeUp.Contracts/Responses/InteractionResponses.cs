namespace VibeUp.Contracts.Responses;

public sealed class ReviewResponse
{
    public Guid Id { get; set; }
    public Guid ReviewerUserId { get; set; }
    public string ReviewerName { get; set; } = string.Empty;
    public int Rating { get; set; }
    public string Comment { get; set; } = string.Empty;
    public DateTime CreatedAt { get; set; }
}

public sealed class AdminReviewResponse
{
    public Guid Id { get; set; }
    public Guid ReviewerUserId { get; set; }
    public string ReviewerName { get; set; } = string.Empty;
    public Guid? ReviewedUserId { get; set; }
    public string? ReviewedUserName { get; set; }
    public Guid? VenueId { get; set; }
    public string? VenueName { get; set; }
    public Guid? EventId { get; set; }
    public string? EventTitle { get; set; }
    public int Rating { get; set; }
    public string Comment { get; set; } = string.Empty;
    public DateTime CreatedAt { get; set; }
}

public sealed class ComplaintResponse
{
    public Guid Id { get; set; }
    public Guid ReporterUserId { get; set; }
    public string ReporterFullName { get; set; } = string.Empty;
    public string? ReporterAvatarUrl { get; set; }
    public string TargetType { get; set; } = string.Empty;
    public Guid? TargetUserId { get; set; }
    public Guid? EventId { get; set; }
    public Guid? VenueId { get; set; }
    public Guid? PostId { get; set; }
    public Guid? PostCommentId { get; set; }
    public Guid? ClubId { get; set; }
    public Guid? ChatRoomId { get; set; }
    public Guid? ChatMessageId { get; set; }
    public string Reason { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string Status { get; set; } = string.Empty;
    public string TargetSummary { get; set; } = string.Empty;
    public DateTime CreatedAt { get; set; }
    public DateTime? UpdatedAt { get; set; }
}

public sealed class AdminAuditLogResponse
{
    public Guid Id { get; set; }
    public Guid AdminUserId { get; set; }
    public string AdminFullName { get; set; } = string.Empty;
    public string Action { get; set; } = string.Empty;
    public string TargetType { get; set; } = string.Empty;
    public Guid? TargetId { get; set; }
    public string Summary { get; set; } = string.Empty;
    public string? Reason { get; set; }
    public string? MetadataJson { get; set; }
    public DateTime CreatedAt { get; set; }
}

public sealed class NotificationResponse
{
    public Guid Id { get; set; }
    public string Title { get; set; } = string.Empty;
    public string Body { get; set; } = string.Empty;
    public string Type { get; set; } = string.Empty;
    public bool IsRead { get; set; }
    public DateTime CreatedAt { get; set; }
}
