using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Route("api/teams")]
public sealed class TeamsController : BaseApiController
{
    private readonly ITeamService _teamService;

    public TeamsController(ITeamService teamService)
    {
        _teamService = teamService;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<PagedResponse<TeamListItemResponse>>>> Get([FromQuery] TeamQueryRequest request, CancellationToken cancellationToken)
        => OkResponse((await _teamService.GetTeamsAsync(request, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("{id:guid}")]
    public async Task<ActionResult<ApiResponse<TeamDetailResponse>>> GetById(Guid id, CancellationToken cancellationToken)
        => OkResponse(await _teamService.GetByIdAsync(id, cancellationToken), "Detay getirildi");

    [Authorize]
    [HttpPost]
    public async Task<ActionResult<ApiResponse<TeamDetailResponse>>> Create([FromBody] CreateTeamRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _teamService.CreateAsync(request, cancellationToken), "Takim olusturuldu");

    [Authorize]
    [HttpPost("{id:guid}/join-request")]
    public async Task<ActionResult<ApiResponse<object?>>> JoinRequest(Guid id, [FromBody] CreateTeamJoinRequest request, CancellationToken cancellationToken)
    {
        await _teamService.JoinRequestAsync(id, request, cancellationToken);
        return OkResponse<object?>(null, "Basvuru gonderildi");
    }

    [Authorize]
    [HttpPost("{id:guid}/approve-member/{requestId:guid}")]
    public async Task<ActionResult<ApiResponse<object?>>> Approve(Guid id, Guid requestId, CancellationToken cancellationToken)
    {
        await _teamService.ApproveMemberAsync(id, requestId, cancellationToken);
        return OkResponse<object?>(null, "Uye onaylandi");
    }

    [Authorize]
    [HttpPost("{id:guid}/reject-member/{requestId:guid}")]
    public async Task<ActionResult<ApiResponse<object?>>> Reject(Guid id, Guid requestId, CancellationToken cancellationToken)
    {
        await _teamService.RejectMemberAsync(id, requestId, cancellationToken);
        return OkResponse<object?>(null, "Uye reddedildi");
    }
}
