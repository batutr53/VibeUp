using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class Category : AuditableEntity
{
    public string Name { get; set; } = string.Empty;
    public string Slug { get; set; } = string.Empty;
    public CategoryType Type { get; set; }
    public string IconName { get; set; } = string.Empty;
    public int DisplayOrder { get; set; }
    public bool IsActive { get; set; } = true;
}

public sealed class Event : AuditableEntity
{
    public Guid OrganizerUserId { get; set; }
    public Guid CategoryId { get; set; }
    public Guid? ClubId { get; set; }
    public Guid? RecurrenceGroupId { get; set; }
    public int RecurrenceIndex { get; set; }
    public string Title { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string City { get; set; } = string.Empty;
    public string District { get; set; } = string.Empty;
    public string LocationName { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public DateTime StartDate { get; set; }
    public DateTime EndDate { get; set; }
    public int MaxParticipants { get; set; }
    public int CurrentParticipants { get; set; }
    public decimal PricePerPerson { get; set; }
    public bool RequiresApproval { get; set; }
    public EventLevel Level { get; set; }
    public EventStatus Status { get; set; } = EventStatus.Draft;
    public string? CoverImageUrl { get; set; }
    public DateTime? Reminder24HoursSentAt { get; set; }
    public DateTime? Reminder2HoursSentAt { get; set; }

    public User OrganizerUser { get; set; } = null!;
    public Category Category { get; set; } = null!;
    public Club? Club { get; set; }
    public EventSportDetail? SportDetail { get; set; }
    public EventMotorRideDetail? MotorRideDetail { get; set; }
    public EventFootActivityDetail? FootActivityDetail { get; set; }
    public ICollection<EventParticipant> Participants { get; set; } = new List<EventParticipant>();
    public ICollection<EventWaitlistEntry> WaitlistEntries { get; set; } = new List<EventWaitlistEntry>();
}

public sealed class EventSportDetail : AuditableEntity
{
    public Guid EventId { get; set; }
    public string MatchType { get; set; } = string.Empty;
    public int MissingPlayerCount { get; set; }
    public string SkillLevel { get; set; } = string.Empty;
    public Guid? VenueId { get; set; }

    public Event Event { get; set; } = null!;
    public Venue? Venue { get; set; }
}

public sealed class EventParticipant : AuditableEntity
{
    public Guid EventId { get; set; }
    public Guid UserId { get; set; }
    public EventParticipantStatus Status { get; set; }
    public DateTime JoinedAt { get; set; }
    public DateTime? ApprovedAt { get; set; }
    public DateTime? RejectedAt { get; set; }
    public DateTime? CheckedInAt { get; set; }

    public Event Event { get; set; } = null!;
    public User User { get; set; } = null!;
    public EventMotorRideParticipantProfile? MotorRideProfile { get; set; }
    public EventFootActivityParticipantProfile? FootActivityProfile { get; set; }
}

public sealed class EventWaitlistEntry : AuditableEntity
{
    public Guid EventId { get; set; }
    public Guid UserId { get; set; }
    public int Position { get; set; }
    public bool IsActive { get; set; } = true;
    public DateTime JoinedAt { get; set; }
    public DateTime? PromotedAt { get; set; }
    public DateTime? RemovedAt { get; set; }

    public Event Event { get; set; } = null!;
    public User User { get; set; } = null!;
}
