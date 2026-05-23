namespace VibeUp.Contracts.Responses;

public sealed class VenueOwnerDashboardResponse
{
    public int VenueCount { get; set; }
    public int ActiveSlotCount { get; set; }
    public int TodayReservationCount { get; set; }
    public decimal MonthlyRevenueEstimate { get; set; }
    public IReadOnlyCollection<VenueOwnerVenueResponse> Venues { get; set; } = Array.Empty<VenueOwnerVenueResponse>();
    public IReadOnlyCollection<VenueOwnerReservationResponse> RecentReservations { get; set; } = Array.Empty<VenueOwnerReservationResponse>();
}

public sealed class VenueOwnerVenueResponse
{
    public Guid Id { get; set; }
    public string Name { get; set; } = string.Empty;
    public string Type { get; set; } = string.Empty;
    public bool IsActive { get; set; }
    public int TotalSlots { get; set; }
    public int ReservedSlots { get; set; }
    public decimal PricePerHour { get; set; }
}

public sealed class VenueOwnerReservationResponse
{
    public Guid Id { get; set; }
    public Guid VenueId { get; set; }
    public string VenueName { get; set; } = string.Empty;
    public DateTime StartTime { get; set; }
    public DateTime EndTime { get; set; }
    public decimal TotalAmount { get; set; }
    public string Status { get; set; } = string.Empty;
    public string PaymentStatus { get; set; } = string.Empty;
}
