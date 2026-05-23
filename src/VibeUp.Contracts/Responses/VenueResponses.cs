namespace VibeUp.Contracts.Responses;

public sealed class VenueSlotResponse
{
    public Guid Id { get; set; }
    public DateTime StartTime { get; set; }
    public DateTime EndTime { get; set; }
    public decimal Price { get; set; }
    public bool IsAvailable { get; set; }
    public bool IsReserved { get; set; }
}

public sealed class VenueListItemResponse
{
    public Guid Id { get; set; }
    public string Name { get; set; } = string.Empty;
    public string Type { get; set; } = string.Empty;
    public string City { get; set; } = string.Empty;
    public string District { get; set; } = string.Empty;
    public string Address { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public string? ImageUrl { get; set; }
    public decimal Rating { get; set; }
    public decimal PricePerHour { get; set; }
    public bool HasAvailableSlotToday { get; set; }
    public decimal? DistanceKm { get; set; }
}

public sealed class VenueDetailResponse
{
    public Guid Id { get; set; }
    public string Name { get; set; } = string.Empty;
    public string Type { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string City { get; set; } = string.Empty;
    public string District { get; set; } = string.Empty;
    public string Address { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public string? ImageUrl { get; set; }
    public decimal Rating { get; set; }
    public decimal PricePerHour { get; set; }
    public IReadOnlyCollection<VenueSlotResponse> AvailableSlots { get; set; } = Array.Empty<VenueSlotResponse>();
    public decimal? DistanceKm { get; set; }
}
