using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Responses;
using VibeUp.Contracts.Requests;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Authorize]
[Route("api/reservations")]
public sealed class ReservationsController : BaseApiController
{
    private readonly IReservationService _reservationService;

    public ReservationsController(IReservationService reservationService)
    {
        _reservationService = reservationService;
    }

    [HttpGet("my")]
    public async Task<ActionResult<ApiResponse<PagedResponse<ReservationResponse>>>> My([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _reservationService.GetMyReservationsAsync(page, pageSize, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("{id:guid}")]
    public async Task<ActionResult<ApiResponse<ReservationDetailResponse>>> GetById(Guid id, CancellationToken cancellationToken)
        => OkResponse(await _reservationService.GetByIdAsync(id, cancellationToken), "Detay getirildi");

    [HttpPost]
    public async Task<ActionResult<ApiResponse<ReservationResponse>>> Create([FromBody] CreateReservationRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _reservationService.CreateAsync(request, cancellationToken), "Rezervasyon olusturuldu");

    [HttpPost("{id:guid}/cancel")]
    public async Task<ActionResult<ApiResponse<ReservationResponse>>> Cancel(Guid id, CancellationToken cancellationToken)
        => OkResponse(await _reservationService.CancelAsync(id, cancellationToken), "Rezervasyon iptal edildi");

    [HttpPost("{id:guid}/confirm-fake-payment")]
    public async Task<ActionResult<ApiResponse<ReservationResponse>>> ConfirmFakePayment(Guid id, CancellationToken cancellationToken)
        => OkResponse(await _reservationService.ConfirmFakePaymentAsync(id, cancellationToken), "Fake odeme onaylandi");

}
