using System.Security.Claims;
using System.Collections.Concurrent;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.SignalR;
using Microsoft.EntityFrameworkCore;
using VibeUp.Persistence;
using VibeUp.Contracts.Responses;

namespace VibeUp.Infrastructure.Hubs;

[Authorize]
public sealed class ChatHub : Hub
{
    private const string JoinedRoomsKey = "JoinedChatRooms";
    private static readonly ConcurrentDictionary<(Guid ChatRoomId, Guid UserId), ConcurrentDictionary<string, byte>> OnlineConnections = new();
    private readonly VibeUpDbContext _dbContext;

    public ChatHub(VibeUpDbContext dbContext)
    {
        _dbContext = dbContext;
    }

    public async Task JoinRoom(Guid chatRoomId)
    {
        var userId = GetCurrentUserId();
        var canJoin = await _dbContext.ChatMembers
            .AsNoTracking()
            .AnyAsync(x => x.ChatRoomId == chatRoomId && x.UserId == userId && x.LeftAt == null, Context.ConnectionAborted);

        if (!canJoin)
        {
            throw new HubException("Bu sohbete baglanamazsiniz.");
        }

        await Groups.AddToGroupAsync(Context.ConnectionId, chatRoomId.ToString(), Context.ConnectionAborted);
        GetJoinedRooms().Add(chatRoomId);

        var becameOnline = TrackConnection(chatRoomId, userId);
        await Clients.Caller.SendAsync("OnlineUsers", new ChatOnlineUsersSignalRPayload
        {
            ChatRoomId = chatRoomId,
            UserIds = GetOnlineUserIds(chatRoomId).Where(x => x != userId).ToArray()
        }, Context.ConnectionAborted);

        if (becameOnline)
        {
            await Clients.OthersInGroup(chatRoomId.ToString()).SendAsync("UserPresenceChanged", new UserPresenceSignalRPayload
            {
                ChatRoomId = chatRoomId,
                UserId = userId,
                IsOnline = true
            }, Context.ConnectionAborted);
        }
    }

    public async Task LeaveRoom(Guid chatRoomId)
    {
        var userId = GetCurrentUserId();
        GetJoinedRooms().Remove(chatRoomId);
        if (TrackDisconnection(chatRoomId, userId))
        {
            await Clients.OthersInGroup(chatRoomId.ToString()).SendAsync("UserPresenceChanged", new UserPresenceSignalRPayload
            {
                ChatRoomId = chatRoomId,
                UserId = userId,
                IsOnline = false
            }, Context.ConnectionAborted);
        }

        await Groups.RemoveFromGroupAsync(Context.ConnectionId, chatRoomId.ToString(), Context.ConnectionAborted);
    }

    public override async Task OnDisconnectedAsync(Exception? exception)
    {
        var value = Context.User?.FindFirstValue(ClaimTypes.NameIdentifier);
        if (Guid.TryParse(value, out var userId))
        {
            foreach (var chatRoomId in GetJoinedRooms())
            {
                if (TrackDisconnection(chatRoomId, userId))
                {
                    await Clients.OthersInGroup(chatRoomId.ToString()).SendAsync("UserPresenceChanged", new UserPresenceSignalRPayload
                    {
                        ChatRoomId = chatRoomId,
                        UserId = userId,
                        IsOnline = false
                    });
                }
            }
        }

        await base.OnDisconnectedAsync(exception);
    }

    public async Task SendTyping(Guid chatRoomId)
    {
        var payload = await CreateTypingPayloadAsync(chatRoomId);
        await Clients.OthersInGroup(chatRoomId.ToString()).SendAsync("UserTyping", payload, Context.ConnectionAborted);
    }

    public async Task StopTyping(Guid chatRoomId)
    {
        var payload = await CreateTypingPayloadAsync(chatRoomId);
        await Clients.OthersInGroup(chatRoomId.ToString()).SendAsync("UserStoppedTyping", payload, Context.ConnectionAborted);
    }

    private async Task<UserTypingSignalRPayload> CreateTypingPayloadAsync(Guid chatRoomId)
    {
        var userId = GetCurrentUserId();
        var member = await _dbContext.ChatMembers
            .AsNoTracking()
            .Include(x => x.User)
            .FirstOrDefaultAsync(x => x.ChatRoomId == chatRoomId && x.UserId == userId && x.LeftAt == null, Context.ConnectionAborted);

        if (member is null)
        {
            throw new HubException("Bu sohbete bagli degilsiniz.");
        }

        return new UserTypingSignalRPayload
        {
            ChatRoomId = chatRoomId,
            UserId = userId,
            FullName = member.User.FullName
        };
    }

    private Guid GetCurrentUserId()
    {
        var value = Context.User?.FindFirstValue(ClaimTypes.NameIdentifier);
        if (!Guid.TryParse(value, out var userId))
        {
            throw new HubException("Yetkisiz.");
        }

        return userId;
    }

    private HashSet<Guid> GetJoinedRooms()
    {
        if (Context.Items.TryGetValue(JoinedRoomsKey, out var value) && value is HashSet<Guid> joinedRooms)
        {
            return joinedRooms;
        }

        joinedRooms = [];
        Context.Items[JoinedRoomsKey] = joinedRooms;
        return joinedRooms;
    }

    private bool TrackConnection(Guid chatRoomId, Guid userId)
    {
        var connections = OnlineConnections.GetOrAdd((chatRoomId, userId), _ => new ConcurrentDictionary<string, byte>());
        connections[Context.ConnectionId] = 0;
        return connections.Count == 1;
    }

    private bool TrackDisconnection(Guid chatRoomId, Guid userId)
    {
        if (!OnlineConnections.TryGetValue((chatRoomId, userId), out var connections))
        {
            return false;
        }

        connections.TryRemove(Context.ConnectionId, out _);
        return connections.IsEmpty && OnlineConnections.TryRemove((chatRoomId, userId), out _);
    }

    private static IReadOnlyCollection<Guid> GetOnlineUserIds(Guid chatRoomId) =>
        OnlineConnections.Keys
            .Where(x => x.ChatRoomId == chatRoomId)
            .Select(x => x.UserId)
            .ToArray();
}
