using System.Security.Claims;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.SignalR;
using Microsoft.EntityFrameworkCore;
using VibeUp.Persistence;

namespace VibeUp.Infrastructure.Hubs;

[Authorize]
public sealed class MotorRideHub : Hub
{
    private readonly VibeUpDbContext _dbContext;

    public MotorRideHub(VibeUpDbContext dbContext)
    {
        _dbContext = dbContext;
    }

    public async Task JoinRide(Guid eventId)
    {
        var userId = GetCurrentUserId();
        var canJoin = await _dbContext.EventMotorRideDetails.AsNoTracking()
            .AnyAsync(x => x.EventId == eventId, Context.ConnectionAborted);
        if (!canJoin)
        {
            throw new HubException("Motor surusu bulunamadi.");
        }

        var isOrganizer = await _dbContext.Events.AsNoTracking()
            .AnyAsync(x => x.Id == eventId && x.OrganizerUserId == userId, Context.ConnectionAborted);
        var isAdmin = string.Equals(Context.User?.FindFirstValue(ClaimTypes.Role), nameof(Domain.Enums.UserRole.Admin), StringComparison.OrdinalIgnoreCase);
        var isParticipant = await _dbContext.EventParticipants.AsNoTracking()
            .AnyAsync(x => x.EventId == eventId && x.UserId == userId && x.Status == Domain.Enums.EventParticipantStatus.Approved, Context.ConnectionAborted);

        if (!isOrganizer && !isAdmin && !isParticipant)
        {
            throw new HubException("Bu suruse baglanamazsiniz.");
        }

        await Groups.AddToGroupAsync(Context.ConnectionId, eventId.ToString(), Context.ConnectionAborted);
    }

    public Task LeaveRide(Guid eventId)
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
