namespace VibeUp.Contracts.Requests;

public sealed class CreateFootActivityRestStopRequest
{
    public int OrderIndex { get; set; }
    public string Name { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public int GeofenceRadiusMeters { get; set; } = 80;
    public int? PlannedArrivalOffsetMinutes { get; set; }
    public int MinStopDurationMinutes { get; set; } = 10;
    public IReadOnlyCollection<string>? Facilities { get; set; }
}

public sealed class CreateFootActivityDetailRequest
{
    public string Mode { get; set; } = "Walk";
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
    public IReadOnlyCollection<CreateFootActivityRestStopRequest> RestStops { get; set; } = Array.Empty<CreateFootActivityRestStopRequest>();
}

public sealed class JoinFootActivityRequest
{
    public string FitnessLevel { get; set; } = "Intermediate";
    public string PreferredPace { get; set; } = "Moderate";
    public string? EmergencyContact { get; set; }
    public string? MedicalNotes { get; set; }
    public bool GearConfirmed { get; set; }
    public bool BriefingAcknowledged { get; set; }
}

public sealed class FootActivityLocationPingRequest
{
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public decimal? SpeedKmh { get; set; }
    public decimal? AccuracyMeters { get; set; }
    public DateTime? RecordedAt { get; set; }
}

public sealed class FootActivityGeofenceEventRequest
{
    public string EventType { get; set; } = string.Empty;
    public Guid? RestStopId { get; set; }
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public DateTime? OccurredAt { get; set; }
}

public sealed class CompleteFootActivityRequest
{
    public bool Force { get; set; }
}
