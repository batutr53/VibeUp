using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Responses;

namespace VibeUp.Api.Controllers;

[Authorize(Roles = "VenueOwner,Admin")]
[Route("api/venue-owner")]
public sealed class VenueOwnerController : BaseApiController
{
    private readonly IVenueOwnerService _venueOwnerService;

    public VenueOwnerController(IVenueOwnerService venueOwnerService)
    {
        _venueOwnerService = venueOwnerService;
    }

    [HttpGet("dashboard")]
    public async Task<ActionResult<ApiResponse<VenueOwnerDashboardResponse>>> Dashboard(CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.GetDashboardAsync(cancellationToken), "Venue owner paneli getirildi");
}
