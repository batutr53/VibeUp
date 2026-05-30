namespace VibeUp.Contracts.Responses;

public sealed class MotorRideRestStopResponse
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

public sealed class MotorRideDetailResponse
{
    public Guid Id { get; set; }
    public Guid EventId { get; set; }
    public int MaxRiders { get; set; }
    public int MaxTotalPeople { get; set; }
    public int MaxPillionPerBike { get; set; }
    public int MinGroupSizeToStart { get; set; }
    public int? MinEngineCc { get; set; }
    public int? MaxEngineCc { get; set; }
    public IReadOnlyCollection<string> AllowedBikeTypes { get; set; } = Array.Empty<string>();
    public string PaceLevel { get; set; } = string.Empty;
    public string FormationRule { get; set; } = string.Empty;
    public bool RequireFullLicense { get; set; }
    public bool RequireHelmetIntercom { get; set; }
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
    public IReadOnlyCollection<MotorRideRestStopResponse> RestStops { get; set; } = Array.Empty<MotorRideRestStopResponse>();
}

public sealed class MotorRideParticipantProfileResponse
{
    public Guid Id { get; set; }
    public Guid ParticipantId { get; set; }
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string MotorcycleBrand { get; set; } = string.Empty;
    public string MotorcycleModel { get; set; } = string.Empty;
    public int EngineCc { get; set; }
    public string BikeType { get; set; } = string.Empty;
    public int PillionCount { get; set; }
    public string? PillionNames { get; set; }
    public int ExperienceYears { get; set; }
    public bool HasIntercom { get; set; }
    public bool GearConfirmed { get; set; }
    public bool BriefingAcknowledged { get; set; }
    public decimal? LastLatitude { get; set; }
    public decimal? LastLongitude { get; set; }
    public DateTime? LastLocationAt { get; set; }
    public Guid? CurrentRestStopId { get; set; }
    public bool HasReachedEnd { get; set; }
}

public sealed class MotorRideLiveParticipantResponse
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
    public int EngineCc { get; set; }
    public string BikeType { get; set; } = string.Empty;
}

public sealed class MotorRideLiveStatusResponse
{
    public Guid EventId { get; set; }
    public string SessionStatus { get; set; } = string.Empty;
    public DateTime? SessionStartedAt { get; set; }
    public int ApprovedRiderCount { get; set; }
    public int AtRestStopCount { get; set; }
    public int CompletedCount { get; set; }
    public MotorRideDetailResponse Detail { get; set; } = new();
    public IReadOnlyCollection<MotorRideLiveParticipantResponse> Participants { get; set; } = Array.Empty<MotorRideLiveParticipantResponse>();
}

public sealed class MotorRideCompletionSummaryResponse
{
    public Guid EventId { get; set; }
    public string EventTitle { get; set; } = string.Empty;
    public decimal TotalDistanceKm { get; set; }
    public int DurationMinutes { get; set; }
    public IReadOnlyCollection<string> EarnedBadgeCodes { get; set; } = Array.Empty<string>();
    public IReadOnlyCollection<UserRideBondResponse> NewBonds { get; set; } = Array.Empty<UserRideBondResponse>();
    public int TotalXpEarned { get; set; }
}

public sealed class UserRideBondResponse
{
    public Guid Id { get; set; }
    public Guid EventId { get; set; }
    public Guid PartnerUserId { get; set; }
    public string PartnerFullName { get; set; } = string.Empty;
    public string? PartnerAvatarUrl { get; set; }
    public int BondScore { get; set; }
    public DateTime CompletedAt { get; set; }
}
