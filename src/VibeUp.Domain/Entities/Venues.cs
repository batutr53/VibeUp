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
    public decimal Rating { get; set; }
    public decimal PricePerHour { get; set; }
    public bool IsActive { get; set; } = true;

    public User OwnerUser { get; set; } = null!;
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

    public Venue Venue { get; set; } = null!;
    public VenueSlot Slot { get; set; } = null!;
    public User User { get; set; } = null!;
    public Event? Event { get; set; }
    public ICollection<PaymentTransaction> PaymentTransactions { get; set; } = new List<PaymentTransaction>();
}

public sealed class PaymentTransaction : AuditableEntity
{
    public Guid ReservationId { get; set; }
    public Guid UserId { get; set; }
    public decimal Amount { get; set; }
    public PaymentStatus Status { get; set; }
    public string Provider { get; set; } = string.Empty;
    public string? ProviderTransactionId { get; set; }

    public Reservation Reservation { get; set; } = null!;
    public User User { get; set; } = null!;
}
