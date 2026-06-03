using VibeUp.Contracts.Common;

namespace VibeUp.Contracts.Requests;

public sealed class VenueQueryRequest : PagedRequest
{
    public string? Type { get; set; }
    public string? City { get; set; }
    public string? District { get; set; }
    public decimal? MinPrice { get; set; }
    public decimal? MaxPrice { get; set; }
    public bool? HasAvailableSlot { get; set; }
    public string? Search { get; set; }
    public decimal? Latitude { get; set; }
    public decimal? Longitude { get; set; }
    public decimal? RadiusKm { get; set; }
    public bool? SortByDistance { get; set; }
    public DateTime? SlotDate { get; set; }
    public TimeSpan? SlotStartTime { get; set; }
    public TimeSpan? SlotEndTime { get; set; }
}

public sealed class VenueAvailabilityQueryRequest
{
    public DateTime? Date { get; set; }
}

public sealed class CreateVenueRequest
{
    public string Name { get; set; } = string.Empty;
    public string Type { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string City { get; set; } = string.Empty;
    public string District { get; set; } = string.Empty;
    public string Address { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public string? ImageUrl { get; set; }
    public IReadOnlyCollection<string> GalleryImageUrls { get; set; } = Array.Empty<string>();
    public IReadOnlyCollection<string> Amenities { get; set; } = Array.Empty<string>();
    public IReadOnlyCollection<string> Rules { get; set; } = Array.Empty<string>();
    public decimal PricePerHour { get; set; }
}

public sealed class RejectVenueRequest
{
    public string Reason { get; set; } = string.Empty;
}

public sealed class CreateVenueSlotRequest
{
    public DateTime StartTime { get; set; }
    public DateTime EndTime { get; set; }
    public decimal Price { get; set; }
}

public sealed class CreateVenueSlotScheduleRequest
{
    public DateTime StartDate { get; set; }
    public DateTime EndDate { get; set; }
    public TimeSpan OpensAt { get; set; }
    public TimeSpan ClosesAt { get; set; }
    public int SlotMinutes { get; set; } = 60;
    public decimal Price { get; set; }
    public decimal WeekendMultiplier { get; set; } = 1m;
    public decimal EveningMultiplier { get; set; } = 1m;
    public TimeSpan? EveningStartsAt { get; set; }
    public IReadOnlyCollection<DayOfWeek> DaysOfWeek { get; set; } = Array.Empty<DayOfWeek>();
}

public sealed class VenueOwnerReservationQueryRequest : PagedRequest
{
    public Guid? VenueId { get; set; }
    public string? Status { get; set; }
    public DateTime? Date { get; set; }
    public bool? OnlyUpcoming { get; set; }
}

public sealed class VenueOwnerCalendarQueryRequest
{
    public int Year { get; set; }
    public int Month { get; set; }
}

public sealed class SetVenueSlotAvailabilityRequest
{
    public bool IsAvailable { get; set; }
}

public sealed class CopyVenueSlotScheduleRequest
{
    public DateTime SourceWeekStart { get; set; }
    public DateTime TargetWeekStart { get; set; }
}

public sealed class CancelVenueOwnerReservationRequest
{
    public string? Reason { get; set; }
}

public sealed class MarkVenueOwnerReservationNoShowRequest
{
    public string? Note { get; set; }
}

public sealed class ManualRefundVenueOwnerReservationRequest
{
    public decimal Amount { get; set; }
    public string? Reason { get; set; }
}

public sealed class CheckInVenueOwnerReservationRequest
{
    public string EntryCode { get; set; } = string.Empty;
}
