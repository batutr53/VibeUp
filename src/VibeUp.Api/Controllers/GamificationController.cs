using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Responses;

namespace VibeUp.Api.Controllers;

[Authorize]
public sealed class GamificationController : BaseApiController
{
    private readonly IBadgeService _badgeService;
    private readonly IXpService _xpService;
    private readonly ICurrentUserService _currentUserService;

    public GamificationController(IBadgeService badgeService, IXpService xpService, ICurrentUserService currentUserService)
    {
        _badgeService = badgeService;
        _xpService = xpService;
        _currentUserService = currentUserService;
    }

    [HttpGet("api/gamification/badges")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<BadgeResponse>>>> Badges(CancellationToken cancellationToken)
        => OkResponse(await _badgeService.GetAvailableBadgesAsync(cancellationToken), "Rozetler getirildi");

    [HttpGet("api/users/{userId:guid}/badges")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<BadgeResponse>>>> UserBadges(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _badgeService.GetUserBadgesAsync(userId, includeUnearned: true, cancellationToken), "Kullanici rozetleri getirildi");

    [HttpGet("api/users/me/badges")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<BadgeResponse>>>> MyBadges(CancellationToken cancellationToken)
    {
        var userId = RequireCurrentUserId();
        return OkResponse(await _badgeService.GetUserBadgesAsync(userId, includeUnearned: true, cancellationToken), "Rozetlerim getirildi");
    }

    [HttpPost("api/users/me/badges/{badgeId:guid}/seen")]
    public async Task<ActionResult<ApiResponse<bool>>> MarkBadgeSeen(Guid badgeId, CancellationToken cancellationToken)
    {
        await _badgeService.MarkBadgeAsSeenAsync(RequireCurrentUserId(), badgeId, cancellationToken);
        return OkResponse(true, "Rozet goruldu isaretlendi");
    }

    [HttpGet("api/users/{userId:guid}/gamification-summary")]
    public async Task<ActionResult<ApiResponse<GamificationSummaryResponse>>> UserSummary(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _xpService.GetUserXpSummaryAsync(userId, cancellationToken), "Gamification ozeti getirildi");

    [HttpGet("api/users/me/gamification-summary")]
    public async Task<ActionResult<ApiResponse<GamificationSummaryResponse>>> MySummary(CancellationToken cancellationToken)
        => OkResponse(await _xpService.GetUserXpSummaryAsync(RequireCurrentUserId(), cancellationToken), "Gamification ozetim getirildi");

    private Guid RequireCurrentUserId()
        => _currentUserService.UserId ?? throw new UnauthorizedAccessException("Oturum gerekli.");
}
