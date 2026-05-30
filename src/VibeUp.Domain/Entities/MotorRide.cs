using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class EventMotorRideDetail : AuditableEntity
{
    public Guid EventId { get; set; }
    public int MaxRiders { get; set; }
    public int MaxTotalPeople { get; set; }
    public int MaxPillionPerBike { get; set; } = 1;
    public int MinGroupSizeToStart { get; set; } = 2;
    public int? MinEngineCc { get; set; }
    public int? MaxEngineCc { get; set; }
    public string AllowedBikeTypesJson { get; set; } = "[]";
    public string PaceLevel { get; set; } = "Relaxed";
    public string FormationRule { get; set; } = "SingleFile";
    public bool RequireFullLicense { get; set; } = true;
    public bool RequireHelmetIntercom { get; set; }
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
    public MotorRideSessionStatus SessionStatus { get; set; } = MotorRideSessionStatus.Scheduled;
    public DateTime? SessionStartedAt { get; set; }
    public DateTime? SessionCompletedAt { get; set; }

    public Event Event { get; set; } = null!;
    public ICollection<EventMotorRideRestStop> RestStops { get; set; } = new List<EventMotorRideRestStop>();
}

public sealed class EventMotorRideRestStop : AuditableEntity
{
    public Guid MotorRideDetailId { get; set; }
    public int OrderIndex { get; set; }
    public string Name { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public int GeofenceRadiusMeters { get; set; } = 150;
    public int? PlannedArrivalOffsetMinutes { get; set; }
    public int MinStopDurationMinutes { get; set; } = 15;
    public string? FacilitiesJson { get; set; }

    public EventMotorRideDetail MotorRideDetail { get; set; } = null!;
}

public sealed class EventMotorRideParticipantProfile : AuditableEntity
{
    public Guid EventParticipantId { get; set; }
    public string MotorcycleBrand { get; set; } = string.Empty;
    public string MotorcycleModel { get; set; } = string.Empty;
    public int EngineCc { get; set; }
    public string BikeType { get; set; } = string.Empty;
    public int PillionCount { get; set; }
    public string? PillionNames { get; set; }
    public int ExperienceYears { get; set; }
    public bool HasIntercom { get; set; }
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

public sealed class EventMotorRideLocationPing : BaseEntity
{
    public Guid EventId { get; set; }
    public Guid UserId { get; set; }
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public decimal? SpeedKmh { get; set; }
    public decimal? AccuracyMeters { get; set; }
    public DateTime RecordedAt { get; set; }
}

public sealed class EventMotorRideGeofenceEvent : BaseEntity
{
    public Guid EventId { get; set; }
    public Guid UserId { get; set; }
    public Guid? RestStopId { get; set; }
    public string EventType { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public DateTime OccurredAt { get; set; }
}

public sealed class UserRideBond : AuditableEntity
{
    public Guid EventId { get; set; }
    public Guid UserAId { get; set; }
    public Guid UserBId { get; set; }
    public int BondScore { get; set; }
    public DateTime CompletedAt { get; set; }

    public Event Event { get; set; } = null!;
    public User UserA { get; set; } = null!;
    public User UserB { get; set; } = null!;
}
