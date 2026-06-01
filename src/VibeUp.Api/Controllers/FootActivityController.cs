using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Route("api/events/{eventId:guid}/foot-activity")]
public sealed class FootActivityController : BaseApiController
{
    private readonly IFootActivityService _footActivityService;

    public FootActivityController(IFootActivityService footActivityService)
    {
        _footActivityService = footActivityService;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<FootActivityDetailResponse>>> Get(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _footActivityService.GetDetailAsync(eventId, cancellationToken), "Yuruyus/kosu detayi getirildi");

    [Authorize]
    [HttpPost("join-profile")]
    public async Task<ActionResult<ApiResponse<FootActivityParticipantProfileResponse>>> JoinProfile(Guid eventId, [FromBody] JoinFootActivityRequest request, CancellationToken cancellationToken)
        => OkResponse(await _footActivityService.JoinWithProfileAsync(eventId, request, cancellationToken), "Katilim profili kaydedildi");

    [Authorize]
    [HttpPost("briefing/start")]
    public async Task<ActionResult<ApiResponse<object?>>> StartBriefing(Guid eventId, CancellationToken cancellationToken)
    {
        await _footActivityService.StartBriefingAsync(eventId, cancellationToken);
        return OkResponse<object?>(null, "Brifing baslatildi");
    }

    [Authorize]
    [HttpPost("start")]
    public async Task<ActionResult<ApiResponse<object?>>> Start(Guid eventId, CancellationToken cancellationToken)
    {
        await _footActivityService.StartActivityAsync(eventId, cancellationToken);
        return OkResponse<object?>(null, "Etkinlik baslatildi");
    }

    [Authorize]
    [HttpPost("location")]
    public async Task<ActionResult<ApiResponse<object?>>> LocationPing(Guid eventId, [FromBody] FootActivityLocationPingRequest request, CancellationToken cancellationToken)
    {
        await _footActivityService.RecordLocationPingAsync(eventId, request, cancellationToken);
        return OkResponse<object?>(null, "Konum kaydedildi");
    }

    [Authorize]
    [HttpPost("geofence")]
    public async Task<ActionResult<ApiResponse<object?>>> GeofenceEvent(Guid eventId, [FromBody] FootActivityGeofenceEventRequest request, CancellationToken cancellationToken)
    {
        await _footActivityService.RecordGeofenceEventAsync(eventId, request, cancellationToken);
        return OkResponse<object?>(null, "Geofence olayi kaydedildi");
    }

    [Authorize]
    [HttpGet("live")]
    public async Task<ActionResult<ApiResponse<FootActivityLiveStatusResponse>>> Live(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _footActivityService.GetLiveStatusAsync(eventId, cancellationToken), "Canli durum getirildi");

    [Authorize]
    [HttpGet("completion-summary")]
    public async Task<ActionResult<ApiResponse<FootActivityCompletionSummaryResponse>>> CompletionSummary(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _footActivityService.GetCompletionSummaryAsync(eventId, cancellationToken), "Tamamlanma ozeti getirildi");

    [Authorize]
    [HttpPost("complete")]
    public async Task<ActionResult<ApiResponse<object?>>> Complete(Guid eventId, [FromBody] CompleteFootActivityRequest? request, CancellationToken cancellationToken)
    {
        await _footActivityService.CompleteActivityAsync(eventId, request?.Force ?? false, cancellationToken);
        return OkResponse<object?>(null, "Etkinlik tamamlandi");
    }
}
