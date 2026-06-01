using System.Security.Claims;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.SignalR;
using Microsoft.EntityFrameworkCore;
using VibeUp.Persistence;

namespace VibeUp.Infrastructure.Hubs;

[Authorize]
public sealed class FootActivityHub : Hub
{
    private readonly VibeUpDbContext _dbContext;

    public FootActivityHub(VibeUpDbContext dbContext)
    {
        _dbContext = dbContext;
    }

    public async Task JoinSession(Guid eventId)
    {
        var userId = GetCurrentUserId();
        var canJoin = await _dbContext.EventFootActivityDetails.AsNoTracking()
            .AnyAsync(x => x.EventId == eventId, Context.ConnectionAborted);
        if (!canJoin)
        {
            throw new HubException("Yuruyus/kosu etkinligi bulunamadi.");
        }

        var isOrganizer = await _dbContext.Events.AsNoTracking()
            .AnyAsync(x => x.Id == eventId && x.OrganizerUserId == userId, Context.ConnectionAborted);
        var isAdmin = string.Equals(Context.User?.FindFirstValue(ClaimTypes.Role), nameof(Domain.Enums.UserRole.Admin), StringComparison.OrdinalIgnoreCase);
        var isParticipant = await _dbContext.EventParticipants.AsNoTracking()
            .AnyAsync(x => x.EventId == eventId && x.UserId == userId && x.Status == Domain.Enums.EventParticipantStatus.Approved, Context.ConnectionAborted);

        if (!isOrganizer && !isAdmin && !isParticipant)
        {
            throw new HubException("Bu etkinlige baglanamazsiniz.");
        }

        await Groups.AddToGroupAsync(Context.ConnectionId, eventId.ToString(), Context.ConnectionAborted);
    }

    public Task LeaveSession(Guid eventId)
        => Groups.RemoveFromGroupAsync(Context.ConnectionId, eventId.ToString(), Context.ConnectionAborted);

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

