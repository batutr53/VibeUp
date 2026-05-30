namespace VibeUp.Contracts.Responses;

public sealed class AdminMotorRideStatsResponse
{
    public int TotalMotorEvents { get; set; }
    public int ActiveRides { get; set; }
    public int ScheduledRides { get; set; }
    public int CompletedRides { get; set; }
    public int CancelledRides { get; set; }
}
