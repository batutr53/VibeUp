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
    public async Task<ActionResult<ApiResponse<PagedResponse<NotificationResponse>>>> My([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _notificationService.GetMineAsync(page, pageSize, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpPost("{id:guid}/mark-as-read")]
    public async Task<ActionResult<ApiResponse<object?>>> MarkAsRead(Guid id, CancellationToken cancellationToken)
    {
        await _notificationService.MarkAsReadAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Bildirim okundu olarak isaretlendi");
    }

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
