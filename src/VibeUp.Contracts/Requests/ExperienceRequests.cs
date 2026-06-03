namespace VibeUp.Contracts.Requests;

public sealed class UpdateClubEventSeriesRequest
{
    public string Title { get; set; } = string.Empty;
}

public sealed class UpdateClubCalendarEventRequest
{
    public string Title { get; set; } = string.Empty;
    public DateTime StartDate { get; set; }
    public DateTime EndDate { get; set; }
}

public sealed class CreateTrustScoreAppealRequest
{
    public string Reason { get; set; } = string.Empty;
}

public sealed class AdminAdjustTrustScoreRequest
{
    public int Delta { get; set; }
    public string Reason { get; set; } = string.Empty;
}

public sealed class AdminResolveTrustScoreAppealRequest
{
    public string Status { get; set; } = string.Empty;
    public string? Note { get; set; }
}
