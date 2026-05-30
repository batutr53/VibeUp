using Microsoft.AspNetCore.SignalR;
using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Responses;
using VibeUp.Infrastructure.Hubs;

namespace VibeUp.Infrastructure.Services;

public sealed class MotorRideLiveNotifier : IMotorRideLiveNotifier
{
    private readonly IHubContext<MotorRideHub> _hubContext;

    public MotorRideLiveNotifier(IHubContext<MotorRideHub> hubContext)
    {
        _hubContext = hubContext;
    }

    public Task PublishLocationPingAsync(Guid eventId, MotorRideLiveParticipantResponse participant, CancellationToken cancellationToken = default)
        => _hubContext.Clients.Group(eventId.ToString()).SendAsync("LocationUpdated", participant, cancellationToken);

    public Task PublishSessionStatusAsync(Guid eventId, string sessionStatus, CancellationToken cancellationToken = default)
        => _hubContext.Clients.Group(eventId.ToString()).SendAsync("SessionStatusChanged", new { eventId, sessionStatus }, cancellationToken);
}
