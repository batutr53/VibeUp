using Microsoft.AspNetCore.SignalR;
using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Responses;
using VibeUp.Infrastructure.Hubs;

namespace VibeUp.Infrastructure.Services;

public sealed class FootActivityLiveNotifier : IFootActivityLiveNotifier
{
    private readonly IHubContext<FootActivityHub> _hubContext;

    public FootActivityLiveNotifier(IHubContext<FootActivityHub> hubContext)
    {
        _hubContext = hubContext;
    }

    public Task PublishLocationPingAsync(Guid eventId, FootActivityLiveParticipantResponse participant, CancellationToken cancellationToken = default)
        => _hubContext.Clients.Group(eventId.ToString()).SendAsync("LocationUpdated", participant, cancellationToken);

    public Task PublishSessionStatusAsync(Guid eventId, string sessionStatus, CancellationToken cancellationToken = default)
        => _hubContext.Clients.Group(eventId.ToString()).SendAsync("SessionStatusChanged", new { eventId, sessionStatus }, cancellationToken);
}

