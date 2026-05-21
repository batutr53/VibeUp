using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Authorize]
[Route("api/complaints")]
public sealed class ComplaintsController : BaseApiController
{
    private readonly IComplaintService _complaintService;

    public ComplaintsController(IComplaintService complaintService)
    {
        _complaintService = complaintService;
    }

    [HttpPost]
    public async Task<ActionResult<ApiResponse<ComplaintResponse>>> Create([FromBody] CreateComplaintRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _complaintService.CreateAsync(request, cancellationToken), "Sikayet olusturuldu");
}
