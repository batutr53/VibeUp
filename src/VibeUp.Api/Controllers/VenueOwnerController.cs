using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;

namespace VibeUp.Api.Controllers;

[Authorize]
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

    [HttpGet("reservations")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<PagedResponse<VenueOwnerReservationListItemResponse>>>> Reservations(
        [FromQuery] VenueOwnerReservationQueryRequest request,
        CancellationToken cancellationToken)
        => OkResponse((await _venueOwnerService.GetReservationsAsync(request, cancellationToken)).ToResponse(), "Mekan rezervasyonlari listelendi");

    [HttpPost("reservations/{reservationId:guid}/cancel")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<ReservationResponse>>> CancelReservation(
        Guid reservationId,
        [FromBody] CancelVenueOwnerReservationRequest request,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.CancelReservationAsync(reservationId, request, cancellationToken), "Rezervasyon mekan sahibi tarafindan iptal edildi");

    [HttpPost("reservations/{reservationId:guid}/collect-remaining-payment")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<ReservationResponse>>> CollectRemainingPayment(
        Guid reservationId,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.CollectRemainingPaymentAsync(reservationId, cancellationToken), "Kalan odeme tahsil edildi");

    [HttpPost("reservations/{reservationId:guid}/complete")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<ReservationResponse>>> CompleteReservation(
        Guid reservationId,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.CompleteReservationAsync(reservationId, cancellationToken), "Rezervasyon tamamlandi");

    [HttpPost("reservations/{reservationId:guid}/no-show")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<ReservationResponse>>> MarkNoShow(
        Guid reservationId,
        [FromBody] MarkVenueOwnerReservationNoShowRequest request,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.MarkNoShowAsync(reservationId, request, cancellationToken), "Rezervasyon no-show olarak islendi");

    [HttpPost("reservations/{reservationId:guid}/manual-refund")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<ReservationResponse>>> ManualRefund(
        Guid reservationId,
        [FromBody] ManualRefundVenueOwnerReservationRequest request,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.ManualRefundAsync(reservationId, request, cancellationToken), "Manuel iade kayda gecirildi");

    [HttpPost("reservations/{reservationId:guid}/check-in")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<ReservationResponse>>> CheckIn(
        Guid reservationId,
        [FromBody] CheckInVenueOwnerReservationRequest request,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.CheckInAsync(reservationId, request, cancellationToken), "Rezervasyon girisi dogrulandi");

    [HttpGet("reservations/{reservationId:guid}/history")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ReservationHistoryResponse>>>> ReservationHistory(
        Guid reservationId,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.GetReservationHistoryAsync(reservationId, cancellationToken), "Rezervasyon operasyon gecmisi getirildi");

    [HttpGet("calendar")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<VenueOwnerCalendarDayResponse>>>> Calendar(
        [FromQuery] VenueOwnerCalendarQueryRequest request,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.GetCalendarAsync(request, cancellationToken), "Mekan takvim ozeti getirildi");

    [HttpGet("venues/{venueId:guid}/slots")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<VenueSlotResponse>>>> Slots(
        Guid venueId,
        [FromQuery] VenueAvailabilityQueryRequest request,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.GetSlotsAsync(venueId, request, cancellationToken), "Mekan slotlari getirildi");

    [HttpPost("venues/{venueId:guid}/slots")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<VenueSlotResponse>>>> CreateSlot(
        Guid venueId,
        [FromBody] CreateVenueSlotRequest request,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.CreateSlotAsync(venueId, request, cancellationToken), "Mekan slotu olusturuldu");

    [HttpPost("venues/{venueId:guid}/slot-schedule")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<VenueSlotResponse>>>> CreateSlotSchedule(
        Guid venueId,
        [FromBody] CreateVenueSlotScheduleRequest request,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.CreateSlotScheduleAsync(venueId, request, cancellationToken), "Calisma saatlerinden mekan slotlari olusturuldu");

    [HttpPost("venues/{venueId:guid}/slot-schedule/copy")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<VenueSlotResponse>>>> CopySlotSchedule(
        Guid venueId,
        [FromBody] CopyVenueSlotScheduleRequest request,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.CopySlotScheduleAsync(venueId, request, cancellationToken), "Haftalik slot takvimi kopyalandi");

    [HttpPost("slots/{slotId:guid}/availability")]
    [Authorize(Roles = "VenueOwner,Admin")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<VenueSlotResponse>>>> SetSlotAvailability(
        Guid slotId,
        [FromBody] SetVenueSlotAvailabilityRequest request,
        CancellationToken cancellationToken)
        => OkResponse(await _venueOwnerService.SetSlotAvailabilityAsync(slotId, request, cancellationToken), "Slot durumu guncellendi");
}
