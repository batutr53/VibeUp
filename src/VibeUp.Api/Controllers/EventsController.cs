using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using VibeUp.Api.Uploads;

namespace VibeUp.Api.Controllers;

[Route("api/events")]
public sealed class EventsController : BaseApiController
{
    public sealed class EventCoverUploadForm
    {
        public IFormFile File { get; set; } = default!;
    }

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
    [HttpGet("route-access")]
    public async Task<ActionResult<ApiResponse<RouteEventAccessResponse>>> RouteAccess(CancellationToken cancellationToken)
        => OkResponse(await _eventService.GetRouteEventAccessAsync(cancellationToken), "Rota etkinligi erisimi getirildi");

    [Authorize]
    [HttpPost]
    public async Task<ActionResult<ApiResponse<EventDetailResponse>>> Create([FromBody] CreateEventRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _eventService.CreateAsync(request, cancellationToken), "Etkinlik olusturuldu");

    [Authorize]
    [HttpPut("{id:guid}")]
    public async Task<ActionResult<ApiResponse<EventDetailResponse>>> Update(Guid id, [FromBody] UpdateEventRequest request, CancellationToken cancellationToken)
        => OkResponse(await _eventService.UpdateAsync(id, request, cancellationToken), "Etkinlik guncellendi");

    [Authorize]
    [HttpPost("{id:guid}/cover")]
    [Consumes("multipart/form-data")]
    public async Task<ActionResult<ApiResponse<EventDetailResponse>>> UploadCover(Guid id, [FromForm] EventCoverUploadForm request, CancellationToken cancellationToken)
    {
        var file = request.File;
        var error = await UploadValidation.ValidateAsync(file, 10 * 1024 * 1024, UploadValidation.ImageContentTypes, cancellationToken);
        if (error is not null)
        {
            return BadRequest(ApiResponse<EventDetailResponse>.Fail(error));
        }

        await using var stream = file.OpenReadStream();
        return OkResponse(await _eventService.UpdateCoverAsync(id, stream, file.FileName, file.ContentType, cancellationToken), "Etkinlik gorseli guncellendi");
    }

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
    [HttpPost("{id:guid}/waitlist")]
    public async Task<ActionResult<ApiResponse<object?>>> JoinWaitlist(Guid id, CancellationToken cancellationToken)
    {
        await _eventService.JoinWaitlistAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Bekleme listesine eklendiniz");
    }

    [Authorize]
    [HttpDelete("{id:guid}/waitlist")]
    public async Task<ActionResult<ApiResponse<object?>>> LeaveWaitlist(Guid id, CancellationToken cancellationToken)
    {
        await _eventService.LeaveWaitlistAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Bekleme listesinden ayrildiniz");
    }

    [Authorize]
    [HttpPost("{id:guid}/invite")]
    public async Task<ActionResult<ApiResponse<EventInvitationResponse>>> Invite(Guid id, [FromBody] CreateEventInvitationRequest request, CancellationToken cancellationToken)
        => OkResponse(await _eventService.InviteAsync(id, request, cancellationToken), "Davet gonderildi");

    [Authorize]
    [HttpPost("{id:guid}/invites/users")]
    public async Task<ActionResult<ApiResponse<EventInviteBulkResponse>>> InviteUsers(Guid id, [FromBody] CreateEventInvitesRequest request, CancellationToken cancellationToken)
        => OkResponse(await _eventService.InviteUsersAsync(id, request, cancellationToken), "Davetler gonderildi");

    [Authorize]
    [HttpPost("{id:guid}/invites/share-link")]
    public async Task<ActionResult<ApiResponse<EventShareLinkResponse>>> ShareLink(Guid id, [FromBody] CreateEventShareLinkRequest request, CancellationToken cancellationToken)
        => OkResponse(await _eventService.CreateShareLinkAsync(id, request, cancellationToken), "Paylasim linki olusturuldu");

    [Authorize]
    [HttpGet("invitations/my")]
    public async Task<ActionResult<ApiResponse<PagedResponse<EventInvitationResponse>>>> MyInvitations([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _eventService.GetMyInvitationsAsync(page, pageSize, cancellationToken)).ToResponse(), "Davetler getirildi");

    [Authorize]
    [HttpGet("invites/incoming")]
    public async Task<ActionResult<ApiResponse<PagedResponse<EventInvitationResponse>>>> IncomingInvites([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _eventService.GetMyInvitationsAsync(page, pageSize, cancellationToken)).ToResponse(), "Gelen davetler getirildi");

    [Authorize]
    [HttpGet("invites/outgoing")]
    public async Task<ActionResult<ApiResponse<PagedResponse<EventInvitationResponse>>>> OutgoingInvites([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _eventService.GetOutgoingInvitationsAsync(page, pageSize, cancellationToken)).ToResponse(), "Gonderilen davetler getirildi");

    [Authorize]
    [HttpGet("{id:guid}/invites")]
    public async Task<ActionResult<ApiResponse<PagedResponse<EventInvitationResponse>>>> EventInvites(Guid id, [FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _eventService.GetEventInvitationsAsync(id, page, pageSize, cancellationToken)).ToResponse(), "Etkinlik davetleri getirildi");

    [Authorize]
    [HttpGet("{id:guid}/friends-going")]
    public async Task<ActionResult<ApiResponse<EventFriendGoingResponse>>> FriendsGoing(Guid id, CancellationToken cancellationToken)
        => OkResponse(await _eventService.GetFriendsGoingToEventAsync(id, cancellationToken), "Arkadas katilimlari getirildi");

    [HttpGet("share/{token}")]
    public async Task<ActionResult<ApiResponse<EventDetailResponse>>> ResolveShare(string token, CancellationToken cancellationToken)
        => OkResponse(await _eventService.ResolveShareTokenAsync(token, cancellationToken), "Paylasim linki cozuldu");

    [Authorize]
    [HttpPost("invitations/{invitationId:guid}/accept")]
    public async Task<ActionResult<ApiResponse<EventInvitationResponse>>> AcceptInvitation(Guid invitationId, CancellationToken cancellationToken)
        => OkResponse(await _eventService.AcceptInvitationAsync(invitationId, cancellationToken), "Davet kabul edildi");

    [Authorize]
    [HttpPost("invitations/{invitationId:guid}/decline")]
    public async Task<ActionResult<ApiResponse<EventInvitationResponse>>> DeclineInvitation(Guid invitationId, CancellationToken cancellationToken)
        => OkResponse(await _eventService.DeclineInvitationAsync(invitationId, cancellationToken), "Davet reddedildi");

    [Authorize]
    [HttpPost("invites/{invitationId:guid}/accept")]
    public async Task<ActionResult<ApiResponse<EventInvitationResponse>>> AcceptInvite(Guid invitationId, CancellationToken cancellationToken)
        => OkResponse(await _eventService.AcceptInvitationAsync(invitationId, cancellationToken), "Davet kabul edildi");

    [Authorize]
    [HttpPost("invites/{invitationId:guid}/decline")]
    public async Task<ActionResult<ApiResponse<EventInvitationResponse>>> DeclineInvite(Guid invitationId, CancellationToken cancellationToken)
        => OkResponse(await _eventService.DeclineInvitationAsync(invitationId, cancellationToken), "Davet reddedildi");

    [Authorize]
    [HttpPost("invites/{invitationId:guid}/cancel")]
    public async Task<ActionResult<ApiResponse<EventInvitationResponse>>> CancelInvite(Guid invitationId, CancellationToken cancellationToken)
        => OkResponse(await _eventService.CancelInvitationAsync(invitationId, cancellationToken), "Davet iptal edildi");

    [Authorize]
    [HttpPost("{id:guid}/approve-participant/{participantId:guid}")]
    public async Task<ActionResult<ApiResponse<EventParticipantResponse>>> Approve(Guid id, Guid participantId, CancellationToken cancellationToken)
        => OkResponse(await _eventService.ApproveParticipantAsync(id, participantId, cancellationToken), "Katilimci onaylandi");

    [Authorize]
    [HttpPost("{id:guid}/reject-participant/{participantId:guid}")]
    public async Task<ActionResult<ApiResponse<EventParticipantResponse>>> Reject(Guid id, Guid participantId, CancellationToken cancellationToken)
        => OkResponse(await _eventService.RejectParticipantAsync(id, participantId, cancellationToken), "Katilimci reddedildi");
}
