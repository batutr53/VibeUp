namespace VibeUp.Contracts.Responses;

public sealed class ChatSignalRMessagePayload
{
    public Guid ChatRoomId { get; set; }
    public ChatMessageResponse Message { get; set; } = new();
}

public sealed class MessageDeletedSignalRPayload
{
    public Guid ChatRoomId { get; set; }
    public Guid MessageId { get; set; }
    public DateTime DeletedAt { get; set; }
}

public sealed class ChatReadSignalRPayload
{
    public Guid ChatRoomId { get; set; }
    public Guid UserId { get; set; }
    public Guid LastReadMessageId { get; set; }
}

public sealed class UserTypingSignalRPayload
{
    public Guid ChatRoomId { get; set; }
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
}

public sealed class ChatOnlineUsersSignalRPayload
{
    public Guid ChatRoomId { get; set; }
    public IReadOnlyCollection<Guid> UserIds { get; set; } = [];
}

public sealed class UserPresenceSignalRPayload
{
    public Guid ChatRoomId { get; set; }
    public Guid UserId { get; set; }
    public bool IsOnline { get; set; }
}

public sealed class ChatPinnedMessageChangedPayload
{
    public Guid ChatRoomId { get; set; }
    public ChatMessageResponse? PinnedMessage { get; set; }
}

public sealed class VoiceSessionChangedSignalRPayload
{
    public Guid ChatRoomId { get; set; }
    public ChatVoiceStatusResponse Status { get; set; } = new();
}
