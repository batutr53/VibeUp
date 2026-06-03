namespace VibeUp.Contracts.Responses;

public sealed class FavoritesResponse
{
    public IReadOnlyCollection<ClubResponse> Clubs { get; set; } = Array.Empty<ClubResponse>();
    public IReadOnlyCollection<VenueListItemResponse> Venues { get; set; } = Array.Empty<VenueListItemResponse>();
}

public sealed class TrustScoreAdjustmentResponse
{
    public Guid Id { get; set; }
    public int Delta { get; set; }
    public int ScoreAfter { get; set; }
    public string Reason { get; set; } = string.Empty;
    public string SourceType { get; set; } = string.Empty;
    public Guid? SourceId { get; set; }
    public DateTime CreatedAt { get; set; }
}

public sealed class TrustScoreAppealResponse
{
    public Guid Id { get; set; }
    public Guid UserId { get; set; }
    public string UserFullName { get; set; } = string.Empty;
    public string Reason { get; set; } = string.Empty;
    public string Status { get; set; } = string.Empty;
    public string? AdminNote { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime? ReviewedAt { get; set; }
}

public sealed class TrustScoreSummaryResponse
{
    public int Score { get; set; }
    public string Label { get; set; } = string.Empty;
    public string SanctionLevel { get; set; } = string.Empty;
    public int RepeatedNoShowCount { get; set; }
    public IReadOnlyCollection<TrustScoreAdjustmentResponse> Adjustments { get; set; } = Array.Empty<TrustScoreAdjustmentResponse>();
    public IReadOnlyCollection<TrustScoreAppealResponse> Appeals { get; set; } = Array.Empty<TrustScoreAppealResponse>();
}

public sealed class AdminPaymentReservationHistoryResponse
{
    public string OperationType { get; set; } = string.Empty;
    public string Note { get; set; } = string.Empty;
    public string? PreviousStatus { get; set; }
    public string? NewStatus { get; set; }
    public DateTime CreatedAt { get; set; }
}

public sealed class AdminPaymentDetailResponse
{
    public AdminPaymentTransactionResponse Transaction { get; set; } = new();
    public string ReservationStatus { get; set; } = string.Empty;
    public string PaymentStatus { get; set; } = string.Empty;
    public decimal TotalAmount { get; set; }
    public decimal RefundedAmount { get; set; }
    public IReadOnlyCollection<AdminPaymentTransactionResponse> RelatedTransactions { get; set; } = Array.Empty<AdminPaymentTransactionResponse>();
    public IReadOnlyCollection<AdminPaymentReservationHistoryResponse> ReservationHistory { get; set; } = Array.Empty<AdminPaymentReservationHistoryResponse>();
}

public sealed class AdminPaymentTransactionResponse
{
    public Guid Id { get; set; }
    public Guid ReservationId { get; set; }
    public string VenueName { get; set; } = string.Empty;
    public string UserFullName { get; set; } = string.Empty;
    public decimal Amount { get; set; }
    public string Status { get; set; } = string.Empty;
    public string Provider { get; set; } = string.Empty;
    public string? ProviderTransactionId { get; set; }
    public string? ProviderOrderId { get; set; }
    public string? ProviderResponseJson { get; set; }
    public string? FailureReason { get; set; }
    public DateTime CreatedAt { get; set; }
}
