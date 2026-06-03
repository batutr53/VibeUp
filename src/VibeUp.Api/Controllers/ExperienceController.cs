using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;

namespace VibeUp.Api.Controllers;

[Authorize]
[Route("api/experience")]
public sealed class ExperienceController : BaseApiController
{
    private readonly IExperienceService _service;
    public ExperienceController(IExperienceService service) => _service = service;

    [HttpGet("favorites")]
    public async Task<ActionResult<ApiResponse<FavoritesResponse>>> Favorites(CancellationToken ct)
        => OkResponse(await _service.GetFavoritesAsync(ct), "Favoriler getirildi");

    [HttpGet("trust-score")]
    public async Task<ActionResult<ApiResponse<TrustScoreSummaryResponse>>> TrustScore(CancellationToken ct)
        => OkResponse(await _service.GetTrustScoreAsync(ct), "Guven puani getirildi");

    [HttpPost("trust-score/appeals")]
    public async Task<ActionResult<ApiResponse<TrustScoreAppealResponse>>> Appeal([FromBody] CreateTrustScoreAppealRequest request, CancellationToken ct)
        => CreatedResponse(await _service.CreateTrustScoreAppealAsync(request, ct), "Itiraz olusturuldu");

    [AllowAnonymous]
    [HttpGet("clubs/{clubId:guid}/calendar")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ClubCalendarEventResponse>>>> ClubCalendar(Guid clubId, [FromQuery] int year, [FromQuery] int month, CancellationToken ct)
        => OkResponse(await _service.GetClubCalendarAsync(clubId, year, month, ct), "Kulup takvimi getirildi");

    [HttpPut("clubs/{clubId:guid}/series/{recurrenceGroupId:guid}")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ClubCalendarEventResponse>>>> UpdateSeries(Guid clubId, Guid recurrenceGroupId, [FromBody] UpdateClubEventSeriesRequest request, CancellationToken ct)
        => OkResponse(await _service.UpdateClubEventSeriesAsync(clubId, recurrenceGroupId, request, ct), "Etkinlik serisi guncellendi");

    [HttpDelete("clubs/{clubId:guid}/series/{recurrenceGroupId:guid}")]
    public async Task<ActionResult<ApiResponse<object?>>> CancelSeries(Guid clubId, Guid recurrenceGroupId, CancellationToken ct)
    {
        await _service.CancelClubEventSeriesAsync(clubId, recurrenceGroupId, ct);
        return OkResponse<object?>(null, "Etkinlik serisi iptal edildi");
    }

    [HttpPut("clubs/{clubId:guid}/calendar/{eventId:guid}")]
    public async Task<ActionResult<ApiResponse<ClubCalendarEventResponse>>> UpdateEvent(Guid clubId, Guid eventId, [FromBody] UpdateClubCalendarEventRequest request, CancellationToken ct)
        => OkResponse(await _service.UpdateClubCalendarEventAsync(clubId, eventId, request, ct), "Etkinlik guncellendi");

    [HttpDelete("clubs/{clubId:guid}/calendar/{eventId:guid}")]
    public async Task<ActionResult<ApiResponse<object?>>> CancelEvent(Guid clubId, Guid eventId, CancellationToken ct)
    {
        await _service.CancelClubCalendarEventAsync(clubId, eventId, ct);
        return OkResponse<object?>(null, "Etkinlik iptal edildi");
    }
}
