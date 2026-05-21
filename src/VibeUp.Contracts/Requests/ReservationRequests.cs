namespace VibeUp.Contracts.Requests;

public sealed class CreateReservationRequest
{
    public Guid VenueId { get; set; }
    public Guid SlotId { get; set; }
    public Guid? EventId { get; set; }
}
