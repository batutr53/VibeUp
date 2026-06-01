namespace VibeUp.Contracts.Responses;

public sealed class AdminFootActivityStatsResponse
{
    public int TotalFootEvents { get; set; }
    public int ActiveSessions { get; set; }
    public int ScheduledSessions { get; set; }
    public int CompletedSessions { get; set; }
    public int CancelledSessions { get; set; }
    public int WalkEvents { get; set; }
    public int RunEvents { get; set; }
}
