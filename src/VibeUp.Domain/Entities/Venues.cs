using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class Venue : AuditableEntity
{
    public Guid OwnerUserId { get; set; }
    public string Name { get; set; } = string.Empty;
    public VenueType Type { get; set; }
    public string Description { get; set; } = string.Empty;
    public string City { get; set; } = string.Empty;
    public string District { get; set; } = string.Empty;
    public string Address { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public string? ImageUrl { get; set; }
    public string GalleryImageUrls { get; set; } = string.Empty;
    public string Amenities { get; set; } = string.Empty;
    public string Rules { get; set; } = string.Empty;
    public decimal Rating { get; set; }
    public decimal PricePerHour { get; set; }
    public bool IsActive { get; set; }
    public VenueApprovalStatus ApprovalStatus { get; set; } = VenueApprovalStatus.Draft;
    public string? OwnershipProofUrl { get; set; }
    public string? OwnershipProofFileName { get; set; }
    public string? OwnershipProofDocumentType { get; set; }
    public DateTime? OwnershipProofExpiresAt { get; set; }
    public string? VerificationNote { get; set; }
    public DateTime? SubmittedForReviewAt { get; set; }
    public DateTime? ApprovedAt { get; set; }
    public Guid? ApprovedByUserId { get; set; }
    public DateTime? RejectedAt { get; set; }
    public Guid? RejectedByUserId { get; set; }

    public User OwnerUser { get; set; } = null!;
    public User? ApprovedByUser { get; set; }
    public User? RejectedByUser { get; set; }
    public ICollection<VenueSlot> Slots { get; set; } = new List<VenueSlot>();
}

public sealed class VenueSlot : AuditableEntity
{
    public Guid VenueId { get; set; }
    public DateTime StartTime { get; set; }
    public DateTime EndTime { get; set; }
    public decimal Price { get; set; }
    public bool IsAvailable { get; set; } = true;
    public bool IsReserved { get; set; }

    public Venue Venue { get; set; } = null!;
}

public sealed class VenueFavorite : AuditableEntity
{
    public Guid VenueId { get; set; }
    public Guid UserId { get; set; }

    public Venue Venue { get; set; } = null!;
    public User User { get; set; } = null!;
}

public sealed class Reservation : AuditableEntity
{
    public Guid VenueId { get; set; }
    public Guid SlotId { get; set; }
    public Guid UserId { get; set; }
    public Guid? EventId { get; set; }
    public DateTime StartTime { get; set; }
    public DateTime EndTime { get; set; }
    public decimal TotalAmount { get; set; }
    public decimal DepositAmount { get; set; }
    public decimal RemainingAmount { get; set; }
    public ReservationStatus Status { get; set; }
    public PaymentStatus PaymentStatus { get; set; }
    public DateTime? CancelledAt { get; set; }
    public DateTime? ConfirmedAt { get; set; }
    public string EntryCode { get; set; } = string.Empty;
    public DateTime? CheckedInAt { get; set; }

    public Venue Venue { get; set; } = null!;
    public VenueSlot Slot { get; set; } = null!;
    public User User { get; set; } = null!;
    public Event? Event { get; set; }
    public ICollection<PaymentTransaction> PaymentTransactions { get; set; } = new List<PaymentTransaction>();
    public ICollection<ReservationHistory> History { get; set; } = new List<ReservationHistory>();
}

public sealed class ReservationHistory : AuditableEntity
{
    public Guid ReservationId { get; set; }
    public Guid? UserId { get; set; }
    public string OperationType { get; set; } = string.Empty;
    public string Note { get; set; } = string.Empty;
    public string? PreviousStatus { get; set; }
    public string? NewStatus { get; set; }

    public Reservation Reservation { get; set; } = null!;
    public User? User { get; set; }
}

public sealed class PaymentTransaction : AuditableEntity
{
    public Guid ReservationId { get; set; }
    public Guid UserId { get; set; }
    public decimal Amount { get; set; }
    public PaymentStatus Status { get; set; }
    public string Provider { get; set; } = string.Empty;
    public string? ProviderTransactionId { get; set; }
    public string? ProviderOrderId { get; set; }
    public string? ProviderResponseJson { get; set; }
    public string? FailureReason { get; set; }

    public Reservation Reservation { get; set; } = null!;
    public User User { get; set; } = null!;
}
