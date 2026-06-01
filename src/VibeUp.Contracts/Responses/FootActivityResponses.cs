namespace VibeUp.Contracts.Responses;

public sealed class FootActivityRestStopResponse
{
    public Guid Id { get; set; }
    public int OrderIndex { get; set; }
    public string Name { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public int GeofenceRadiusMeters { get; set; }
    public int? PlannedArrivalOffsetMinutes { get; set; }
    public int MinStopDurationMinutes { get; set; }
    public IReadOnlyCollection<string> Facilities { get; set; } = Array.Empty<string>();
}

public sealed class FootActivityDetailResponse
{
    public Guid Id { get; set; }
    public Guid EventId { get; set; }
    public string Mode { get; set; } = string.Empty;
    public int MaxParticipants { get; set; }
    public int MinGroupSizeToStart { get; set; }
    public string PaceLevel { get; set; } = string.Empty;
    public bool SafetyBriefingRequired { get; set; }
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
    public string SessionStatus { get; set; } = string.Empty;
    public DateTime? SessionStartedAt { get; set; }
    public DateTime? SessionCompletedAt { get; set; }
    public IReadOnlyCollection<FootActivityRestStopResponse> RestStops { get; set; } = Array.Empty<FootActivityRestStopResponse>();
}

public sealed class FootActivityParticipantProfileResponse
{
    public Guid Id { get; set; }
    public Guid ParticipantId { get; set; }
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string FitnessLevel { get; set; } = string.Empty;
    public string PreferredPace { get; set; } = string.Empty;
    public string? EmergencyContact { get; set; }
    public string? MedicalNotes { get; set; }
    public bool GearConfirmed { get; set; }
    public bool BriefingAcknowledged { get; set; }
    public decimal? LastLatitude { get; set; }
    public decimal? LastLongitude { get; set; }
    public DateTime? LastLocationAt { get; set; }
    public Guid? CurrentRestStopId { get; set; }
    public bool HasReachedEnd { get; set; }
}

public sealed class FootActivityLiveParticipantResponse
{
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public decimal? Latitude { get; set; }
    public decimal? Longitude { get; set; }
    public DateTime? LastLocationAt { get; set; }
    public Guid? CurrentRestStopId { get; set; }
    public string? CurrentRestStopName { get; set; }
    public bool HasReachedEnd { get; set; }
    public string FitnessLevel { get; set; } = string.Empty;
}

public sealed class FootActivityLiveStatusResponse
{
    public Guid EventId { get; set; }
    public string SessionStatus { get; set; } = string.Empty;
    public DateTime? SessionStartedAt { get; set; }
    public int ApprovedParticipantCount { get; set; }
    public int AtRestStopCount { get; set; }
    public int CompletedCount { get; set; }
    public FootActivityDetailResponse Detail { get; set; } = new();
    public IReadOnlyCollection<FootActivityLiveParticipantResponse> Participants { get; set; } = Array.Empty<FootActivityLiveParticipantResponse>();
}

public sealed class FootActivityCompletionSummaryResponse
{
    public Guid EventId { get; set; }
    public string EventTitle { get; set; } = string.Empty;
    public string Mode { get; set; } = string.Empty;
    public decimal TotalDistanceKm { get; set; }
    public int DurationMinutes { get; set; }
    public IReadOnlyCollection<string> EarnedBadgeCodes { get; set; } = Array.Empty<string>();
    public IReadOnlyCollection<UserRideBondResponse> NewBonds { get; set; } = Array.Empty<UserRideBondResponse>();
    public int TotalXpEarned { get; set; }
}

public sealed class FootActivityLocationPingResponse
{
    public Guid Id { get; set; }
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public decimal? SpeedKmh { get; set; }
    public decimal? AccuracyMeters { get; set; }
    public DateTime RecordedAt { get; set; }
}

public sealed class FootActivityGeofenceEventResponse
{
    public Guid Id { get; set; }
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public Guid? RestStopId { get; set; }
    public string? RestStopName { get; set; }
    public string EventType { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public DateTime OccurredAt { get; set; }
}
