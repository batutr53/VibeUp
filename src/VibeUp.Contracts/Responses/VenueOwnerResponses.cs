namespace VibeUp.Contracts.Responses;

public sealed class VenueOwnerDashboardResponse
{
    public int VenueCount { get; set; }
    public int ActiveSlotCount { get; set; }
    public int TodayReservationCount { get; set; }
    public int UpcomingReservationCount { get; set; }
    public int ConfirmedReservationCount { get; set; }
    public int PendingPaymentCount { get; set; }
    public int CancelledReservationCount { get; set; }
    public decimal MonthlyRevenueEstimate { get; set; }
    public decimal AverageOccupancyRate { get; set; }
    public VenueOwnerTopVenueResponse? TopVenue { get; set; }
    public IReadOnlyCollection<VenueOwnerRevenuePointResponse> RevenueTrend { get; set; } = Array.Empty<VenueOwnerRevenuePointResponse>();
    public IReadOnlyCollection<VenueOwnerStatusBreakdownResponse> StatusBreakdown { get; set; } = Array.Empty<VenueOwnerStatusBreakdownResponse>();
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
    public decimal OccupancyRate { get; set; }
    public int UpcomingReservationCount { get; set; }
    public decimal TodayRevenue { get; set; }
    public string ApprovalStatus { get; set; } = string.Empty;
    public bool IsVerified { get; set; }
    public bool HasOwnershipProof { get; set; }
    public string? OwnershipProofDocumentType { get; set; }
    public DateTime? OwnershipProofExpiresAt { get; set; }
    public string? VerificationNote { get; set; }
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

public sealed class VenueOwnerRevenuePointResponse
{
    public string Label { get; set; } = string.Empty;
    public decimal Revenue { get; set; }
}

public sealed class VenueOwnerStatusBreakdownResponse
{
    public string Status { get; set; } = string.Empty;
    public int Count { get; set; }
}

public sealed class VenueOwnerTopVenueResponse
{
    public Guid VenueId { get; set; }
    public string VenueName { get; set; } = string.Empty;
    public decimal Revenue { get; set; }
    public int ReservationCount { get; set; }
}

public sealed class VenueOwnerReservationListItemResponse
{
    public Guid Id { get; set; }
    public Guid VenueId { get; set; }
    public string VenueName { get; set; } = string.Empty;
    public Guid CustomerUserId { get; set; }
    public string CustomerFullName { get; set; } = string.Empty;
    public DateTime StartTime { get; set; }
    public DateTime EndTime { get; set; }
    public decimal TotalAmount { get; set; }
    public decimal DepositAmount { get; set; }
    public decimal RemainingAmount { get; set; }
    public string Status { get; set; } = string.Empty;
    public string PaymentStatus { get; set; } = string.Empty;
    public bool IsToday { get; set; }
    public bool IsUpcoming { get; set; }
    public bool CanCancel { get; set; }
    public bool CanCollectRemainingPayment { get; set; }
    public bool CanComplete { get; set; }
    public bool CanMarkNoShow { get; set; }
    public bool CanManualRefund { get; set; }
    public bool IsFullyPaid { get; set; }
    public decimal RefundAmount { get; set; }
    public decimal RefundedAmount { get; set; }
    public string OperationHint { get; set; } = string.Empty;
    public string? LatestOperationType { get; set; }
    public DateTime? LatestOperationAt { get; set; }
    public IReadOnlyCollection<ReservationHistoryResponse> History { get; set; } = Array.Empty<ReservationHistoryResponse>();
}

public sealed class ReservationHistoryResponse
{
    public Guid Id { get; set; }
    public Guid ReservationId { get; set; }
    public Guid? UserId { get; set; }
    public string OperationType { get; set; } = string.Empty;
    public string Note { get; set; } = string.Empty;
    public string? PreviousStatus { get; set; }
    public string? NewStatus { get; set; }
    public DateTime CreatedAt { get; set; }
}

public sealed class VenueOwnerCalendarDayResponse
{
    public DateTime Date { get; set; }
    public int ReservationCount { get; set; }
    public int ConfirmedCount { get; set; }
    public int PendingPaymentCount { get; set; }
    public decimal Revenue { get; set; }
}
