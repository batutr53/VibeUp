using VibeUp.Contracts.Common;

namespace VibeUp.Contracts.Requests;

public sealed class EventQueryRequest : PagedRequest
{
    public Guid? CategoryId { get; set; }
    public string? City { get; set; }
    public string? District { get; set; }
    public DateTime? DateFrom { get; set; }
    public DateTime? DateTo { get; set; }
    public bool? OnlyAvailable { get; set; }
    public string? Search { get; set; }
    public string? Level { get; set; }
    public decimal? Latitude { get; set; }
    public decimal? Longitude { get; set; }
    public decimal? RadiusKm { get; set; }
    public bool? SortByDistance { get; set; }
}

public sealed class CreateEventRequest
{
    public Guid CategoryId { get; set; }
    public Guid? ClubId { get; set; }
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
    public decimal PricePerPerson { get; set; }
    public bool RequiresApproval { get; set; }
    public int RepeatWeeks { get; set; }
    public string Level { get; set; } = string.Empty;
    public CreateEventSportDetailsRequest? SportDetails { get; set; }
    public CreateMotorRideDetailRequest? MotorRideDetails { get; set; }
    public CreateFootActivityDetailRequest? FootActivityDetails { get; set; }
}

public sealed class CreateEventSportDetailsRequest
{
    public string MatchType { get; set; } = string.Empty;
    public int MissingPlayerCount { get; set; }
    public string SkillLevel { get; set; } = string.Empty;
    public Guid? VenueId { get; set; }
}

public sealed class UpdateEventRequest
{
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
    public decimal PricePerPerson { get; set; }
    public bool RequiresApproval { get; set; }
    public string Level { get; set; } = string.Empty;
}
