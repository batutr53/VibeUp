namespace VibeUp.Contracts.Requests;

public sealed class CreateMotorRideRestStopRequest
{
    public int OrderIndex { get; set; }
    public string Name { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public int GeofenceRadiusMeters { get; set; } = 150;
    public int? PlannedArrivalOffsetMinutes { get; set; }
    public int MinStopDurationMinutes { get; set; } = 15;
    public IReadOnlyCollection<string>? Facilities { get; set; }
}

public sealed class CreateMotorRideDetailRequest
{
    public int MaxRiders { get; set; }
    public int MaxTotalPeople { get; set; }
    public int MaxPillionPerBike { get; set; } = 1;
    public int MinGroupSizeToStart { get; set; } = 2;
    public int? MinEngineCc { get; set; }
    public int? MaxEngineCc { get; set; }
    public IReadOnlyCollection<string> AllowedBikeTypes { get; set; } = Array.Empty<string>();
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
    public IReadOnlyCollection<CreateMotorRideRestStopRequest> RestStops { get; set; } = Array.Empty<CreateMotorRideRestStopRequest>();
}

public sealed class JoinMotorRideRequest
{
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
}

public sealed class MotorRideLocationPingRequest
{
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public decimal? SpeedKmh { get; set; }
    public decimal? AccuracyMeters { get; set; }
    public DateTime? RecordedAt { get; set; }
}

public sealed class MotorRideGeofenceEventRequest
{
    public string EventType { get; set; } = string.Empty;
    public Guid? RestStopId { get; set; }
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public DateTime? OccurredAt { get; set; }
}

public sealed class CompleteMotorRideRequest
{
    public bool Force { get; set; }
}
