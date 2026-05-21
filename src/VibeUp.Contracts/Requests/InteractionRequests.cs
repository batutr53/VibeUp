namespace VibeUp.Contracts.Requests;

public sealed class CreateReviewRequest
{
    public Guid? ReviewedUserId { get; set; }
    public Guid? VenueId { get; set; }
    public Guid? EventId { get; set; }
    public int Rating { get; set; }
    public string Comment { get; set; } = string.Empty;
}

public sealed class CreateComplaintRequest
{
    public Guid? TargetUserId { get; set; }
    public Guid? EventId { get; set; }
    public Guid? VenueId { get; set; }
    public string Reason { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
}
