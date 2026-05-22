using System.Security.Claims;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.SignalR;
using Microsoft.EntityFrameworkCore;
using VibeUp.Persistence;
using VibeUp.Contracts.Responses;

namespace VibeUp.Infrastructure.Hubs;

[Authorize]
public sealed class ChatHub : Hub
{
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
    }

    public async Task LeaveRoom(Guid chatRoomId)
    {
        await Groups.RemoveFromGroupAsync(Context.ConnectionId, chatRoomId.ToString(), Context.ConnectionAborted);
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
}
