namespace VibeUp.Contracts.Requests;

public sealed class CreateReviewRequest
{
    public Guid? ReviewedUserId { get; set; }
    public Guid? VenueId { get; set; }
    public Guid? EventId { get; set; }
    public Guid? ReservationId { get; set; }
    public int Rating { get; set; }
    public string Comment { get; set; } = string.Empty;
}

public sealed class CreateComplaintRequest
{
    public Guid? TargetUserId { get; set; }
    public Guid? EventId { get; set; }
    public Guid? VenueId { get; set; }
    public Guid? PostId { get; set; }
    public Guid? PostCommentId { get; set; }
    public Guid? ClubId { get; set; }
    public Guid? ChatRoomId { get; set; }
    public Guid? ChatMessageId { get; set; }
    public string TargetType { get; set; } = "User";
    public string Reason { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
}

public sealed class UpdateComplaintStatusRequest
{
    public string Status { get; set; } = "InReview";
    public string? Note { get; set; }
}

public sealed class AdminModerationActionRequest
{
    public string? Reason { get; set; }
}

public sealed class UpdateNotificationPreferencesRequest
{
    public bool SocialEnabled { get; set; } = true;
    public bool ChatEnabled { get; set; } = true;
    public bool EventEnabled { get; set; } = true;
    public bool ReservationEnabled { get; set; } = true;
    public bool SystemEnabled { get; set; } = true;
    public bool PremiumEnabled { get; set; } = true;
    public bool EventReminderEnabled { get; set; } = true;
    public bool ClubAnnouncementEnabled { get; set; } = true;
    public bool VenueReservationEnabled { get; set; } = true;
}

public sealed class UpdateNotificationTypeMuteRequest
{
    public bool IsMuted { get; set; }
}
