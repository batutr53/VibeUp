using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class EventFootActivityDetail : AuditableEntity
{
    public Guid EventId { get; set; }
    public FootActivityMode Mode { get; set; } = FootActivityMode.Walk;
    public int MaxParticipants { get; set; }
    public int MinGroupSizeToStart { get; set; } = 2;
    public string PaceLevel { get; set; } = "Moderate";
    public bool SafetyBriefingRequired { get; set; } = true;
    public string RulesMarkdown { get; set; } = string.Empty;
    public decimal StartLatitude { get; set; }
    public decimal StartLongitude { get; set; }
    public string StartLabel { get; set; } = string.Empty;
    public decimal EndLatitude { get; set; }
    public decimal EndLongitude { get; set; }
    public string EndLabel { get; set; } = string.Empty;
    public string? RoutePolyline { get; set; }
    public decimal TotalDistanceKm { get; set; }
    public int EstimatedDurationMinutes { get; set; }
    public FootActivitySessionStatus SessionStatus { get; set; } = FootActivitySessionStatus.Scheduled;
    public DateTime? SessionStartedAt { get; set; }
    public DateTime? SessionCompletedAt { get; set; }

    public Event Event { get; set; } = null!;
    public ICollection<EventFootActivityRestStop> RestStops { get; set; } = new List<EventFootActivityRestStop>();
}

public sealed class EventFootActivityRestStop : AuditableEntity
{
    public Guid FootActivityDetailId { get; set; }
    public int OrderIndex { get; set; }
    public string Name { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public int GeofenceRadiusMeters { get; set; } = 80;
    public int? PlannedArrivalOffsetMinutes { get; set; }
    public int MinStopDurationMinutes { get; set; } = 10;
    public string? FacilitiesJson { get; set; }

    public EventFootActivityDetail FootActivityDetail { get; set; } = null!;
}

public sealed class EventFootActivityParticipantProfile : AuditableEntity
{
    public Guid EventParticipantId { get; set; }
    public string FitnessLevel { get; set; } = "Intermediate";
    public string PreferredPace { get; set; } = "Moderate";
    public string? EmergencyContact { get; set; }
    public string? MedicalNotes { get; set; }
    public bool GearConfirmed { get; set; }
    public bool BriefingAcknowledged { get; set; }
    public decimal? LastLatitude { get; set; }
    public decimal? LastLongitude { get; set; }
    public DateTime? LastLocationAt { get; set; }
    public Guid? CurrentRestStopId { get; set; }
    public bool HasReachedEnd { get; set; }

    public EventParticipant EventParticipant { get; set; } = null!;
}

public sealed class EventFootActivityLocationPing : BaseEntity
{
    public Guid EventId { get; set; }
    public Guid UserId { get; set; }
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public decimal? SpeedKmh { get; set; }
    public decimal? AccuracyMeters { get; set; }
    public DateTime RecordedAt { get; set; }
}

public sealed class EventFootActivityGeofenceEvent : BaseEntity
{
    public Guid EventId { get; set; }
    public Guid UserId { get; set; }
    public Guid? RestStopId { get; set; }
    public string EventType { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public DateTime OccurredAt { get; set; }
}
