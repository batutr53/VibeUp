namespace VibeUp.Contracts.Responses;

public class ReservationResponse
{
    public Guid Id { get; set; }
    public Guid VenueId { get; set; }
    public string VenueName { get; set; } = string.Empty;
    public Guid SlotId { get; set; }
    public Guid? EventId { get; set; }
    public DateTime StartTime { get; set; }
    public DateTime EndTime { get; set; }
    public decimal TotalAmount { get; set; }
    public decimal DepositAmount { get; set; }
    public decimal RemainingAmount { get; set; }
    public string Status { get; set; } = string.Empty;
    public string PaymentStatus { get; set; } = string.Empty;
    public string? EntryCode { get; set; }
    public string? CheckInQrPayload { get; set; }
    public DateTime? CheckedInAt { get; set; }
}

public sealed class ReservationDetailResponse : ReservationResponse
{
    public bool IsCustomer { get; set; }
    public bool IsVenueOwner { get; set; }
    public bool CanCancel { get; set; }
    public bool CanCollectRemainingPayment { get; set; }
    public bool CanComplete { get; set; }
    public bool CanMarkNoShow { get; set; }
    public bool CanManualRefund { get; set; }
    public bool CanCheckIn { get; set; }
    public bool CanReview { get; set; }
    public IReadOnlyCollection<ReservationPaymentResponse> Payments { get; set; } = Array.Empty<ReservationPaymentResponse>();
    public IReadOnlyCollection<ReservationHistoryResponse> History { get; set; } = Array.Empty<ReservationHistoryResponse>();
}

public sealed class ReservationPaymentResponse
{
    public Guid Id { get; set; }
    public decimal Amount { get; set; }
    public string Status { get; set; } = string.Empty;
    public string Provider { get; set; } = string.Empty;
    public DateTime CreatedAt { get; set; }
}
