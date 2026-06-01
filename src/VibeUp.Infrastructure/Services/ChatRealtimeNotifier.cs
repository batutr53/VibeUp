using Microsoft.AspNetCore.SignalR;
using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Responses;
using VibeUp.Infrastructure.Hubs;

namespace VibeUp.Infrastructure.Services;

public sealed class ChatRealtimeNotifier : IChatRealtimeNotifier
{
    private readonly IHubContext<ChatHub> _hubContext;

    public ChatRealtimeNotifier(IHubContext<ChatHub> hubContext)
    {
        _hubContext = hubContext;
    }

    public Task PublishMessageAsync(Guid chatRoomId, ChatMessageResponse message, CancellationToken cancellationToken = default)
        => _hubContext.Clients.Group(chatRoomId.ToString()).SendAsync("ReceiveMessage", new ChatSignalRMessagePayload
        {
            ChatRoomId = chatRoomId,
            Message = message
        }, cancellationToken);

    public Task PublishMessageUpdatedAsync(Guid chatRoomId, ChatMessageResponse message, CancellationToken cancellationToken = default)
        => _hubContext.Clients.Group(chatRoomId.ToString()).SendAsync("MessageUpdated", new ChatSignalRMessagePayload
        {
            ChatRoomId = chatRoomId,
            Message = message
        }, cancellationToken);

    public Task PublishMessageDeletedAsync(Guid chatRoomId, Guid messageId, DateTime deletedAt, CancellationToken cancellationToken = default)
        => _hubContext.Clients.Group(chatRoomId.ToString()).SendAsync("MessageDeleted", new MessageDeletedSignalRPayload
        {
            ChatRoomId = chatRoomId,
            MessageId = messageId,
            DeletedAt = deletedAt
        }, cancellationToken);

    public Task PublishChatReadAsync(Guid chatRoomId, Guid userId, Guid lastReadMessageId, CancellationToken cancellationToken = default)
        => _hubContext.Clients.Group(chatRoomId.ToString()).SendAsync("ChatRead", new ChatReadSignalRPayload
        {
            ChatRoomId = chatRoomId,
            UserId = userId,
            LastReadMessageId = lastReadMessageId
        }, cancellationToken);

    public Task PublishPinnedMessageChangedAsync(Guid chatRoomId, ChatMessageResponse? message, CancellationToken cancellationToken = default)
        => _hubContext.Clients.Group(chatRoomId.ToString()).SendAsync("PinnedMessageChanged", new ChatPinnedMessageChangedPayload
        {
            ChatRoomId = chatRoomId,
            PinnedMessage = message
        }, cancellationToken);

    public Task PublishVoiceSessionChangedAsync(Guid chatRoomId, ChatVoiceStatusResponse status, CancellationToken cancellationToken = default)
        => _hubContext.Clients.Group(chatRoomId.ToString()).SendAsync("VoiceSessionChanged", new VoiceSessionChangedSignalRPayload
        {
            ChatRoomId = chatRoomId,
            Status = status
        }, cancellationToken);
}
