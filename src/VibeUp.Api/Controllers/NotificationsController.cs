using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Authorize]
[Route("api/notifications")]
public sealed class NotificationsController : BaseApiController
{
    private readonly INotificationService _notificationService;

    public NotificationsController(INotificationService notificationService)
    {
        _notificationService = notificationService;
    }

    [HttpGet("my")]
    public async Task<ActionResult<ApiResponse<PagedResponse<NotificationResponse>>>> My([FromQuery] int page = 1, [FromQuery] int pageSize = 20, [FromQuery] string? category = null, [FromQuery] bool? unreadOnly = null, CancellationToken cancellationToken = default)
        => OkResponse((await _notificationService.GetMineAsync(page, pageSize, category, unreadOnly, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("summary")]
    public async Task<ActionResult<ApiResponse<NotificationSummaryResponse>>> Summary(CancellationToken cancellationToken)
        => OkResponse(await _notificationService.GetSummaryAsync(cancellationToken), "Bildirim ozeti getirildi");

    [HttpPost("{id:guid}/mark-as-read")]
    public async Task<ActionResult<ApiResponse<object?>>> MarkAsRead(Guid id, CancellationToken cancellationToken)
    {
        await _notificationService.MarkAsReadAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Bildirim okundu olarak isaretlendi");
    }

    [HttpPost("mark-all-as-read")]
    public async Task<ActionResult<ApiResponse<object?>>> MarkAllAsRead([FromQuery] string? category, CancellationToken cancellationToken)
    {
        await _notificationService.MarkAllAsReadAsync(category, cancellationToken);
        return OkResponse<object?>(null, "Bildirimler okundu olarak isaretlendi");
    }

    [HttpDelete("{id:guid}")]
    public async Task<ActionResult<ApiResponse<object?>>> Delete(Guid id, CancellationToken cancellationToken)
    {
        await _notificationService.DeleteAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Bildirim silindi");
    }

    [HttpDelete]
    public async Task<ActionResult<ApiResponse<object?>>> DeleteAll([FromQuery] string? category, CancellationToken cancellationToken)
    {
        await _notificationService.DeleteAllAsync(category, cancellationToken);
        return OkResponse<object?>(null, "Bildirimler silindi");
    }

    [HttpGet("preferences")]
    public async Task<ActionResult<ApiResponse<NotificationPreferencesResponse>>> Preferences(CancellationToken cancellationToken)
        => OkResponse(await _notificationService.GetPreferencesAsync(cancellationToken), "Bildirim tercihleri getirildi");

    [HttpPut("preferences")]
    public async Task<ActionResult<ApiResponse<NotificationPreferencesResponse>>> UpdatePreferences([FromBody] UpdateNotificationPreferencesRequest request, CancellationToken cancellationToken)
        => OkResponse(await _notificationService.UpdatePreferencesAsync(request, cancellationToken), "Bildirim tercihleri guncellendi");

    [HttpPut("muted-types/{type}")]
    public async Task<ActionResult<ApiResponse<NotificationPreferencesResponse>>> UpdateTypeMute(string type, [FromBody] UpdateNotificationTypeMuteRequest request, CancellationToken cancellationToken)
        => OkResponse(await _notificationService.UpdateTypeMuteAsync(type, request.IsMuted, cancellationToken), "Bildirim tipi tercihi guncellendi");

    [HttpPost("device-token")]
    public async Task<ActionResult<ApiResponse<object?>>> RegisterDeviceToken([FromBody] RegisterDeviceTokenRequest request, CancellationToken cancellationToken)
    {
        await _notificationService.RegisterDeviceTokenAsync(request, cancellationToken);
        return OkResponse<object?>(null, "Cihaz tokeni kaydedildi");
    }

    [HttpDelete("device-token")]
    public async Task<ActionResult<ApiResponse<object?>>> RemoveDeviceToken([FromBody] RemoveDeviceTokenRequest request, CancellationToken cancellationToken)
    {
        await _notificationService.RemoveDeviceTokenAsync(request, cancellationToken);
        return OkResponse<object?>(null, "Cihaz tokeni kaldirildi");
    }
}
