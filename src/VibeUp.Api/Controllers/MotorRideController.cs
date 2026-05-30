using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Route("api/events/{eventId:guid}/motor-ride")]
public sealed class MotorRideController : BaseApiController
{
    private readonly IMotorRideService _motorRideService;

    public MotorRideController(IMotorRideService motorRideService)
    {
        _motorRideService = motorRideService;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<MotorRideDetailResponse>>> Get(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _motorRideService.GetDetailAsync(eventId, cancellationToken), "Motor surusu detayi getirildi");

    [Authorize]
    [HttpPost("join-profile")]
    public async Task<ActionResult<ApiResponse<MotorRideParticipantProfileResponse>>> JoinProfile(Guid eventId, [FromBody] JoinMotorRideRequest request, CancellationToken cancellationToken)
        => OkResponse(await _motorRideService.JoinWithProfileAsync(eventId, request, cancellationToken), "Motor profili kaydedildi");

    [Authorize]
    [HttpPost("briefing/start")]
    public async Task<ActionResult<ApiResponse<object?>>> StartBriefing(Guid eventId, CancellationToken cancellationToken)
    {
        await _motorRideService.StartBriefingAsync(eventId, cancellationToken);
        return OkResponse<object?>(null, "Brifing baslatildi");
    }

    [Authorize]
    [HttpPost("start")]
    public async Task<ActionResult<ApiResponse<object?>>> StartRide(Guid eventId, CancellationToken cancellationToken)
    {
        await _motorRideService.StartRideAsync(eventId, cancellationToken);
        return OkResponse<object?>(null, "Surus baslatildi");
    }

    [Authorize]
    [HttpPost("location")]
    public async Task<ActionResult<ApiResponse<object?>>> LocationPing(Guid eventId, [FromBody] MotorRideLocationPingRequest request, CancellationToken cancellationToken)
    {
        await _motorRideService.RecordLocationPingAsync(eventId, request, cancellationToken);
        return OkResponse<object?>(null, "Konum kaydedildi");
    }

    [Authorize]
    [HttpPost("geofence")]
    public async Task<ActionResult<ApiResponse<object?>>> GeofenceEvent(Guid eventId, [FromBody] MotorRideGeofenceEventRequest request, CancellationToken cancellationToken)
    {
        await _motorRideService.RecordGeofenceEventAsync(eventId, request, cancellationToken);
        return OkResponse<object?>(null, "Geofence olayi kaydedildi");
    }

    [Authorize]
    [HttpGet("live")]
    public async Task<ActionResult<ApiResponse<MotorRideLiveStatusResponse>>> Live(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _motorRideService.GetLiveStatusAsync(eventId, cancellationToken), "Canli durum getirildi");

    [Authorize]
    [HttpGet("completion-summary")]
    public async Task<ActionResult<ApiResponse<MotorRideCompletionSummaryResponse>>> CompletionSummary(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _motorRideService.GetCompletionSummaryAsync(eventId, cancellationToken), "Tamamlanma ozeti getirildi");

    [Authorize]
    [HttpPost("complete")]
    public async Task<ActionResult<ApiResponse<object?>>> Complete(Guid eventId, [FromBody] CompleteMotorRideRequest? request, CancellationToken cancellationToken)
    {
        await _motorRideService.CompleteRideAsync(eventId, request?.Force ?? false, cancellationToken);
        return OkResponse<object?>(null, "Surus tamamlandi");
    }
}
