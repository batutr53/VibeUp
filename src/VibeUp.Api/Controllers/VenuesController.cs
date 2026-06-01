using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using VibeUp.Api.Uploads;

namespace VibeUp.Api.Controllers;

[Route("api/venues")]
public sealed class VenuesController : BaseApiController
{
    private readonly IVenueService _venueService;

    public VenuesController(IVenueService venueService)
    {
        _venueService = venueService;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<PagedResponse<VenueListItemResponse>>>> Get([FromQuery] VenueQueryRequest request, CancellationToken cancellationToken)
        => OkResponse((await _venueService.GetVenuesAsync(request, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("{id:guid}")]
    public async Task<ActionResult<ApiResponse<VenueDetailResponse>>> GetById(Guid id, CancellationToken cancellationToken)
        => OkResponse(await _venueService.GetByIdAsync(id, cancellationToken), "Detay getirildi");

    [Authorize]
    [HttpPost]
    public async Task<ActionResult<ApiResponse<VenueDetailResponse>>> Create([FromBody] CreateVenueRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _venueService.CreateAsync(request, cancellationToken), "Mekan olusturuldu");

    [Authorize]
    [HttpPut("{id:guid}")]
    public async Task<ActionResult<ApiResponse<VenueDetailResponse>>> Update(Guid id, [FromBody] CreateVenueRequest request, CancellationToken cancellationToken)
        => OkResponse(await _venueService.UpdateAsync(id, request, cancellationToken), "Mekan guncellendi");

    [Authorize]
    [HttpPost("{id:guid}/ownership-proof")]
    public async Task<ActionResult<ApiResponse<VenueDetailResponse>>> UploadOwnershipProof(Guid id, IFormFile file, CancellationToken cancellationToken)
    {
        var error = await UploadValidation.ValidateAsync(file, 10 * 1024 * 1024, UploadValidation.OwnershipProofContentTypes, cancellationToken);
        if (error is not null)
        {
            return BadRequest(ApiResponse<VenueDetailResponse>.Fail(error));
        }
        await using var stream = file.OpenReadStream();
        return OkResponse(await _venueService.UploadOwnershipProofAsync(id, stream, file.FileName, file.ContentType, cancellationToken), "Mekan sahiplik kaniti yuklendi");
    }

    [HttpGet("{id:guid}/availability")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<VenueSlotResponse>>>> Availability(Guid id, [FromQuery] VenueAvailabilityQueryRequest request, CancellationToken cancellationToken)
        => OkResponse(await _venueService.GetAvailabilityAsync(id, request, cancellationToken), "Liste getirildi");

    [Authorize]
    [HttpPost("{id:guid}/slots")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<VenueSlotResponse>>>> CreateSlot(Guid id, [FromBody] CreateVenueSlotRequest request, CancellationToken cancellationToken)
        => OkResponse(await _venueService.CreateSlotAsync(id, request, cancellationToken), "Slot olusturuldu");
}
