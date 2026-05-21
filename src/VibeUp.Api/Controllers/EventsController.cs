using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Route("api/events")]
public sealed class EventsController : BaseApiController
{
    private readonly IEventService _eventService;

    public EventsController(IEventService eventService)
    {
        _eventService = eventService;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<PagedResponse<EventListItemResponse>>>> Get([FromQuery] EventQueryRequest request, CancellationToken cancellationToken)
        => OkResponse((await _eventService.GetEventsAsync(request, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("{id:guid}")]
    public async Task<ActionResult<ApiResponse<EventDetailResponse>>> GetById(Guid id, CancellationToken cancellationToken)
        => OkResponse(await _eventService.GetByIdAsync(id, cancellationToken), "Detay getirildi");

    [Authorize]
    [HttpPost]
    public async Task<ActionResult<ApiResponse<EventDetailResponse>>> Create([FromBody] CreateEventRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _eventService.CreateAsync(request, cancellationToken), "Etkinlik olusturuldu");

    [Authorize]
    [HttpPut("{id:guid}")]
    public async Task<ActionResult<ApiResponse<EventDetailResponse>>> Update(Guid id, [FromBody] UpdateEventRequest request, CancellationToken cancellationToken)
        => OkResponse(await _eventService.UpdateAsync(id, request, cancellationToken), "Etkinlik guncellendi");

    [Authorize]
    [HttpDelete("{id:guid}")]
    public async Task<ActionResult<ApiResponse<object?>>> Delete(Guid id, CancellationToken cancellationToken)
    {
        await _eventService.DeleteAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Etkinlik silindi");
    }

    [Authorize]
    [HttpPost("{id:guid}/join")]
    public async Task<ActionResult<ApiResponse<EventParticipantResponse>>> Join(Guid id, CancellationToken cancellationToken)
        => OkResponse(await _eventService.JoinAsync(id, cancellationToken), "Katilim islemi tamamlandi");

    [Authorize]
    [HttpPost("{id:guid}/cancel-join")]
    public async Task<ActionResult<ApiResponse<object?>>> CancelJoin(Guid id, CancellationToken cancellationToken)
    {
        await _eventService.CancelJoinAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Katilim iptal edildi");
    }

    [Authorize]
    [HttpPost("{id:guid}/approve-participant/{participantId:guid}")]
    public async Task<ActionResult<ApiResponse<EventParticipantResponse>>> Approve(Guid id, Guid participantId, CancellationToken cancellationToken)
        => OkResponse(await _eventService.ApproveParticipantAsync(id, participantId, cancellationToken), "Katilimci onaylandi");

    [Authorize]
    [HttpPost("{id:guid}/reject-participant/{participantId:guid}")]
    public async Task<ActionResult<ApiResponse<EventParticipantResponse>>> Reject(Guid id, Guid participantId, CancellationToken cancellationToken)
        => OkResponse(await _eventService.RejectParticipantAsync(id, participantId, cancellationToken), "Katilimci reddedildi");
}
