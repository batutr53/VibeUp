using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Authorize(Roles = "Admin")]
[Route("api/admin")]
public sealed class AdminController : BaseApiController
{
    private readonly IAdminService _adminService;
    private readonly ICategoryService _categoryService;
    private readonly IComplaintService _complaintService;
    private readonly IMotorRideService _motorRideService;
    private readonly IFootActivityService _footActivityService;

    public AdminController(
        IAdminService adminService,
        ICategoryService categoryService,
        IComplaintService complaintService,
        IMotorRideService motorRideService,
        IFootActivityService footActivityService)
    {
        _adminService = adminService;
        _categoryService = categoryService;
        _complaintService = complaintService;
        _motorRideService = motorRideService;
        _footActivityService = footActivityService;
    }

    [HttpGet("users")]
    public async Task<ActionResult<ApiResponse<PagedResponse<UserResponse>>>> Users([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetUsersAsync(page, pageSize, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("events")]
    public async Task<ActionResult<ApiResponse<PagedResponse<EventListItemResponse>>>> Events([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetEventsAsync(page, pageSize, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("venues")]
    public async Task<ActionResult<ApiResponse<PagedResponse<VenueListItemResponse>>>> Venues(
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        [FromQuery] string? status = null,
        CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetVenuesAsync(page, pageSize, status, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("reservations")]
    public async Task<ActionResult<ApiResponse<PagedResponse<ReservationResponse>>>> Reservations([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetReservationsAsync(page, pageSize, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("audit-logs")]
    public async Task<ActionResult<ApiResponse<PagedResponse<AdminAuditLogResponse>>>> AuditLogs(
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        [FromQuery] string? action = null,
        [FromQuery] string? targetType = null,
        CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetAuditLogsAsync(page, pageSize, action, targetType, cancellationToken)).ToResponse(), "Audit kayitlari getirildi");

    [HttpPost("venues/{id:guid}/approve")]
    public async Task<ActionResult<ApiResponse<object?>>> ApproveVenue(Guid id, CancellationToken cancellationToken)
    {
        await _adminService.ApproveVenueAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Mekan onaylandi");
    }

    [HttpPost("venues/{id:guid}/reject")]
    public async Task<ActionResult<ApiResponse<object?>>> RejectVenue(Guid id, [FromBody] RejectVenueRequest request, CancellationToken cancellationToken)
    {
        await _adminService.RejectVenueAsync(id, request, cancellationToken);
        return OkResponse<object?>(null, "Mekan reddedildi");
    }

    [HttpPost("users/{id:guid}/block")]
    public async Task<ActionResult<ApiResponse<object?>>> BlockUser(Guid id, CancellationToken cancellationToken)
    {
        await _adminService.BlockUserAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Kullanici bloklandi");
    }

    [HttpGet("complaints")]
    public async Task<ActionResult<ApiResponse<PagedResponse<ComplaintResponse>>>> Complaints(
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        [FromQuery] string? status = null,
        [FromQuery] string? targetType = null,
        CancellationToken cancellationToken = default)
        => OkResponse((await _complaintService.GetForAdminAsync(page, pageSize, status, targetType, cancellationToken)).ToResponse(), "Sikayetler getirildi");

    [HttpGet("complaints/{id:guid}")]
    public async Task<ActionResult<ApiResponse<ComplaintResponse>>> ComplaintDetail(Guid id, CancellationToken cancellationToken)
        => OkResponse(await _complaintService.GetByIdForAdminAsync(id, cancellationToken), "Sikayet getirildi");

    [HttpPost("complaints/{id:guid}/status")]
    public async Task<ActionResult<ApiResponse<ComplaintResponse>>> UpdateComplaintStatus(Guid id, [FromBody] UpdateComplaintStatusRequest request, CancellationToken cancellationToken)
        => OkResponse(await _complaintService.UpdateStatusForAdminAsync(id, request, cancellationToken), "Sikayet durumu guncellendi");

    [HttpPost("posts/{id:guid}/remove")]
    public async Task<ActionResult<ApiResponse<object?>>> RemovePost(Guid id, [FromBody] AdminModerationActionRequest request, CancellationToken cancellationToken)
    {
        await _adminService.RemovePostAsync(id, request, cancellationToken);
        return OkResponse<object?>(null, "Gonderi kaldirildi");
    }

    [HttpPost("comments/{id:guid}/remove")]
    public async Task<ActionResult<ApiResponse<object?>>> RemovePostComment(Guid id, [FromBody] AdminModerationActionRequest request, CancellationToken cancellationToken)
    {
        await _adminService.RemovePostCommentAsync(id, request, cancellationToken);
        return OkResponse<object?>(null, "Yorum kaldirildi");
    }

    [HttpPost("messages/{id:guid}/remove")]
    public async Task<ActionResult<ApiResponse<object?>>> RemoveChatMessage(Guid id, [FromBody] AdminModerationActionRequest request, CancellationToken cancellationToken)
    {
        await _adminService.RemoveChatMessageAsync(id, request, cancellationToken);
        return OkResponse<object?>(null, "Mesaj kaldirildi");
    }

    [HttpPost("clubs/{id:guid}/suspend")]
    public async Task<ActionResult<ApiResponse<object?>>> SuspendClub(Guid id, [FromBody] AdminModerationActionRequest request, CancellationToken cancellationToken)
    {
        await _adminService.SuspendClubAsync(id, request, cancellationToken);
        return OkResponse<object?>(null, "Kulup kapatildi");
    }

    [HttpGet("reviews")]
    public async Task<ActionResult<ApiResponse<PagedResponse<AdminReviewResponse>>>> Reviews(
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        [FromQuery] string? targetType = null,
        [FromQuery] Guid? targetId = null,
        CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetReviewsAsync(page, pageSize, targetType, targetId, cancellationToken)).ToResponse(), "Yorumlar getirildi");

    [HttpGet("post-comments")]
    public async Task<ActionResult<ApiResponse<PagedResponse<AdminPostCommentResponse>>>> PostComments(
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetPostCommentsForAdminAsync(page, pageSize, cancellationToken)).ToResponse(), "Post yorumlari getirildi");

    [HttpPost("reviews/{id:guid}/remove")]
    public async Task<ActionResult<ApiResponse<object?>>> RemoveReview(Guid id, [FromBody] AdminModerationActionRequest request, CancellationToken cancellationToken)
    {
        await _adminService.RemoveReviewAsync(id, request, cancellationToken);
        return OkResponse<object?>(null, "Yorum kaldirildi");
    }

    [HttpGet("categories")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<AdminCategoryResponse>>>> Categories(CancellationToken cancellationToken)
        => OkResponse(await _categoryService.GetAllForAdminAsync(cancellationToken), "Kategoriler getirildi");

    [HttpPost("categories")]
    public async Task<ActionResult<ApiResponse<AdminCategoryResponse>>> CreateCategory([FromBody] CreateCategoryRequest request, CancellationToken cancellationToken)
        => OkResponse(await _categoryService.CreateAsync(request, cancellationToken), "Kategori olusturuldu");

    [HttpPut("categories/{id:guid}")]
    public async Task<ActionResult<ApiResponse<AdminCategoryResponse>>> UpdateCategory(Guid id, [FromBody] UpdateCategoryRequest request, CancellationToken cancellationToken)
        => OkResponse(await _categoryService.UpdateAsync(id, request, cancellationToken), "Kategori guncellendi");

    [HttpPost("categories/{id:guid}/deactivate")]
    public async Task<ActionResult<ApiResponse<object?>>> DeactivateCategory(Guid id, CancellationToken cancellationToken)
    {
        await _categoryService.DeactivateAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Kategori pasiflestirildi");
    }

    [HttpGet("motor-rides/stats")]
    public async Task<ActionResult<ApiResponse<AdminMotorRideStatsResponse>>> MotorRideStats(CancellationToken cancellationToken)
        => OkResponse(await _adminService.GetMotorRideStatsAsync(cancellationToken), "Motor surusu istatistikleri getirildi");

    [HttpGet("motor-rides")]
    public async Task<ActionResult<ApiResponse<PagedResponse<EventListItemResponse>>>> MotorRides(
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        [FromQuery] string? sessionStatus = null,
        CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetMotorRidesAsync(page, pageSize, sessionStatus, cancellationToken)).ToResponse(), "Motor suruleri getirildi");

    [HttpGet("motor-rides/{eventId:guid}/live")]
    public async Task<ActionResult<ApiResponse<MotorRideLiveStatusResponse>>> MotorRideLive(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _motorRideService.GetLiveStatusAsync(eventId, cancellationToken), "Canli motor durumu getirildi");

    [HttpGet("motor-rides/{eventId:guid}/participants")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<MotorRideParticipantProfileResponse>>>> MotorRideParticipants(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _motorRideService.GetParticipantProfilesAsync(eventId, cancellationToken), "Motor katilimci profilleri getirildi");

    [HttpGet("motor-rides/{eventId:guid}/location-pings")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<MotorRideLocationPingResponse>>>> MotorRideLocationPings(
        Guid eventId,
        [FromQuery] Guid? userId = null,
        [FromQuery] int limit = 500,
        CancellationToken cancellationToken = default)
        => OkResponse(await _motorRideService.GetLocationPingsAsync(eventId, userId, limit, cancellationToken), "Konum gecmisi getirildi");

    [HttpGet("motor-rides/{eventId:guid}/geofence-events")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<MotorRideGeofenceEventResponse>>>> MotorRideGeofenceEvents(
        Guid eventId,
        [FromQuery] Guid? userId = null,
        CancellationToken cancellationToken = default)
        => OkResponse(await _motorRideService.GetGeofenceEventsAsync(eventId, userId, cancellationToken), "Geofence olaylari getirildi");

    [HttpPost("motor-rides/{eventId:guid}/complete")]
    public async Task<ActionResult<ApiResponse<object?>>> CompleteMotorRide(Guid eventId, [FromBody] CompleteMotorRideRequest? request, CancellationToken cancellationToken)
    {
        await _adminService.AdminCompleteMotorRideAsync(eventId, request?.Force ?? false, cancellationToken);
        return OkResponse<object?>(null, "Motor surusu tamamlandi");
    }

    [HttpPost("motor-rides/{eventId:guid}/cancel")]
    public async Task<ActionResult<ApiResponse<object?>>> CancelMotorRide(Guid eventId, CancellationToken cancellationToken)
    {
        await _adminService.AdminCancelMotorRideAsync(eventId, cancellationToken);
        return OkResponse<object?>(null, "Motor surusu iptal edildi");
    }

    [HttpGet("foot-activities/stats")]
    public async Task<ActionResult<ApiResponse<AdminFootActivityStatsResponse>>> FootActivityStats(CancellationToken cancellationToken)
        => OkResponse(await _adminService.GetFootActivityStatsAsync(cancellationToken), "Yuruyus/kosu istatistikleri getirildi");

    [HttpGet("foot-activities")]
    public async Task<ActionResult<ApiResponse<PagedResponse<EventListItemResponse>>>> FootActivities(
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        [FromQuery] string? sessionStatus = null,
        [FromQuery] string? mode = null,
        CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetFootActivitiesAsync(page, pageSize, sessionStatus, mode, cancellationToken)).ToResponse(), "Yuruyus/kosu etkinlikleri getirildi");

    [HttpGet("foot-activities/{eventId:guid}/live")]
    public async Task<ActionResult<ApiResponse<FootActivityLiveStatusResponse>>> FootActivityLive(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _footActivityService.GetLiveStatusAsync(eventId, cancellationToken), "Canli yuruyus/kosu durumu getirildi");

    [HttpGet("foot-activities/{eventId:guid}/participants")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<FootActivityParticipantProfileResponse>>>> FootActivityParticipants(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _footActivityService.GetParticipantProfilesAsync(eventId, cancellationToken), "Katilimci profilleri getirildi");

    [HttpGet("foot-activities/{eventId:guid}/location-pings")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<FootActivityLocationPingResponse>>>> FootActivityLocationPings(
        Guid eventId,
        [FromQuery] Guid? userId = null,
        [FromQuery] int limit = 500,
        CancellationToken cancellationToken = default)
        => OkResponse(await _footActivityService.GetLocationPingsAsync(eventId, userId, limit, cancellationToken), "Konum gecmisi getirildi");

    [HttpGet("foot-activities/{eventId:guid}/geofence-events")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<FootActivityGeofenceEventResponse>>>> FootActivityGeofenceEvents(
        Guid eventId,
        [FromQuery] Guid? userId = null,
        CancellationToken cancellationToken = default)
        => OkResponse(await _footActivityService.GetGeofenceEventsAsync(eventId, userId, cancellationToken), "Geofence olaylari getirildi");

    [HttpPost("foot-activities/{eventId:guid}/complete")]
    public async Task<ActionResult<ApiResponse<object?>>> CompleteFootActivity(Guid eventId, [FromBody] CompleteFootActivityRequest? request, CancellationToken cancellationToken)
    {
        await _adminService.AdminCompleteFootActivityAsync(eventId, request?.Force ?? false, cancellationToken);
        return OkResponse<object?>(null, "Yuruyus/kosu etkinligi tamamlandi");
    }

    [HttpPost("foot-activities/{eventId:guid}/cancel")]
    public async Task<ActionResult<ApiResponse<object?>>> CancelFootActivity(Guid eventId, CancellationToken cancellationToken)
    {
        await _adminService.AdminCancelFootActivityAsync(eventId, cancellationToken);
        return OkResponse<object?>(null, "Yuruyus/kosu etkinligi iptal edildi");
    }
}
