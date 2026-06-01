namespace VibeUp.Contracts.Responses;

public sealed class ChatVoiceStatusResponse
{
    public bool IsMotorRideChat { get; set; }
    public bool CanStart { get; set; }
    public bool CanJoin { get; set; }
    public bool CanEnd { get; set; }
    public bool IsActive { get; set; }
    public bool IsCurrentUserInVoice { get; set; }
    public int ActiveParticipantCount { get; set; }
    public int MaxParticipants { get; set; }
    public string? ServerUrl { get; set; }
    public string? LiveKitRoomName { get; set; }
    public Guid? SessionId { get; set; }
    public Guid? StartedByUserId { get; set; }
    public string? StartedByName { get; set; }
    public DateTime? StartedAt { get; set; }
}

public sealed class ChatVoiceJoinResponse
{
    public string Token { get; set; } = string.Empty;
    public string ServerUrl { get; set; } = string.Empty;
    public string LiveKitRoomName { get; set; } = string.Empty;
    public bool CanPublish { get; set; }
    public ChatVoiceStatusResponse Status { get; set; } = new();
}
