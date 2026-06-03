using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Route("api/premium")]
public sealed class PremiumController : BaseApiController
{
    private readonly IPlanService _planService;
    private readonly IPremiumFacadeService _premiumFacade;
    private readonly IEntitlementService _entitlementService;
    private readonly ICurrentUserService _currentUserService;
    private readonly ITrPosService _trPosService;

    public PremiumController(
        IPlanService planService,
        IPremiumFacadeService premiumFacade,
        IEntitlementService entitlementService,
        ICurrentUserService currentUserService,
        ITrPosService trPosService)
    {
        _planService = planService;
        _premiumFacade = premiumFacade;
        _entitlementService = entitlementService;
        _currentUserService = currentUserService;
        _trPosService = trPosService;
    }

    [HttpGet("plans")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<SubscriptionPlanResponse>>>> Plans(CancellationToken cancellationToken)
        => OkResponse(await _planService.GetPublicPlansAsync(cancellationToken), "Planlar getirildi");

    [HttpGet("plans/{planCode}")]
    public async Task<ActionResult<ApiResponse<SubscriptionPlanResponse>>> PlanDetail(string planCode, CancellationToken cancellationToken)
        => OkResponse(await _planService.GetPlanByCodeAsync(planCode, cancellationToken), "Plan getirildi");

    [Authorize]
    [HttpGet("me")]
    public async Task<ActionResult<ApiResponse<PremiumSummaryResponse>>> Me(CancellationToken cancellationToken)
        => OkResponse(await _premiumFacade.GetMyPremiumSummaryAsync(cancellationToken), "Premium ozet getirildi");

    [Authorize]
    [HttpGet("me/features")]
    public async Task<ActionResult<ApiResponse<Dictionary<string, object?>>>> MyFeatures(CancellationToken cancellationToken)
    {
        var userId = _currentUserService.UserId!.Value;
        return OkResponse(await _entitlementService.GetEffectiveEntitlementsAsync(userId, cancellationToken), "Haklar getirildi");
    }

    [Authorize]
    [HttpGet("paywall")]
    public async Task<ActionResult<ApiResponse<PaywallResponse>>> Paywall([FromQuery] string featureCode, CancellationToken cancellationToken)
    {
        var userId = _currentUserService.UserId!.Value;
        return OkResponse(await _entitlementService.GetPaywallInfoAsync(userId, featureCode, cancellationToken), "Paywall getirildi");
    }

    [Authorize]
    [HttpPost("checkout")]
    public async Task<ActionResult<ApiResponse<PremiumCheckoutResponse>>> CreateCheckout([FromBody] CreatePremiumCheckoutRequest request, CancellationToken cancellationToken)
        => OkResponse(await _premiumFacade.CreateCheckoutAsync(request, cancellationToken), "Checkout oturumu olusturuldu");

    [Authorize]
    [HttpPost("checkout/complete")]
    public async Task<ActionResult<ApiResponse<PremiumCheckoutResponse>>> CompleteCheckout([FromBody] CompletePremiumCheckoutRequest request, CancellationToken cancellationToken)
        => OkResponse(await _premiumFacade.CompleteCheckoutAsync(request, cancellationToken), "Odeme tamamlandi");

    [Authorize]
    [HttpPost("trpos-payment")]
    public async Task<ActionResult<ApiResponse<TrPosPremiumPaymentSessionResponse>>> StartTrPosPayment([FromBody] StartTrPosPremiumPaymentRequest request, CancellationToken cancellationToken)
    {
        var returnUrl = _trPosService.ConfiguredReturnUrl ?? $"{Request.Scheme}://{Request.Host}/api/premium/trpos/callback";
        var userIp = HttpContext.Connection.RemoteIpAddress?.ToString() ?? "127.0.0.1";
        return OkResponse(await _premiumFacade.StartTrPosPaymentAsync(request, returnUrl, userIp, cancellationToken), "TRPOS 3D premium odeme sayfasi olusturuldu");
    }

    [AllowAnonymous]
    [HttpPost("trpos/callback")]
    public async Task<IActionResult> TrPosCallback(CancellationToken cancellationToken)
    {
        var form = await Request.ReadFormAsync(cancellationToken);
        var values = form.ToDictionary(x => x.Key, x => x.Value.ToString(), StringComparer.OrdinalIgnoreCase);
        var success = await _premiumFacade.CompleteTrPosPaymentAsync(values, cancellationToken);
        return Content($"<html><body><h2>{(success ? "Premium odemeniz basarili" : "Premium odemeniz tamamlanamadi")}</h2><p>VibeUp uygulamasina donebilirsiniz.</p></body></html>", "text/html");
    }

    [Authorize]
    [HttpPost("mock/subscribe")]
    public async Task<ActionResult<ApiResponse<object?>>> MockSubscribe([FromBody] MockSubscribeRequest request, CancellationToken cancellationToken)
    {
        await _premiumFacade.MockSubscribeAsync(request.PlanCode, cancellationToken);
        return OkResponse<object?>(null, "Mock abonelik aktiflestirildi");
    }

    [Authorize]
    [HttpPost("mock/club-subscribe")]
    public async Task<ActionResult<ApiResponse<object?>>> MockClubSubscribe([FromBody] MockClubSubscribeRequest request, CancellationToken cancellationToken)
    {
        await _premiumFacade.MockClubSubscribeAsync(request.ClubId, request.PlanCode, cancellationToken);
        return OkResponse<object?>(null, "Mock kulup aboneligi aktiflestirildi");
    }

    [Authorize]
    [HttpPost("mock/purchase")]
    public async Task<ActionResult<ApiResponse<PremiumPurchaseResponse>>> MockPurchase([FromBody] MockPurchaseRequest request, CancellationToken cancellationToken)
        => OkResponse(await _premiumFacade.MockPurchaseAsync(request, cancellationToken), "Mock satin alma tamamlandi");
}

[Authorize]
[Route("api/clubs")]
public sealed class ClubPremiumController : BaseApiController
{
    private readonly IPremiumFacadeService _premiumFacade;

    public ClubPremiumController(IPremiumFacadeService premiumFacade)
    {
        _premiumFacade = premiumFacade;
    }

    [HttpGet("{clubId:guid}/premium")]
    public async Task<ActionResult<ApiResponse<ClubPremiumSummaryResponse>>> ClubPremium(Guid clubId, CancellationToken cancellationToken)
        => OkResponse(await _premiumFacade.GetClubPremiumSummaryAsync(clubId, cancellationToken), "Kulup premium ozet getirildi");
}

[Authorize]
[Route("api/events")]
public sealed class EventOrganizerPremiumController : BaseApiController
{
    private readonly IEventOrganizerPremiumService _organizerPremium;
    private readonly IEventBoostService _eventBoostService;
    private readonly ICurrentUserService _currentUserService;

    public EventOrganizerPremiumController(
        IEventOrganizerPremiumService organizerPremium,
        IEventBoostService eventBoostService,
        ICurrentUserService currentUserService)
    {
        _organizerPremium = organizerPremium;
        _eventBoostService = eventBoostService;
        _currentUserService = currentUserService;
    }

    [HttpGet("{eventId:guid}/organizer/premium")]
    public async Task<ActionResult<ApiResponse<EventOrganizerPremiumCapabilitiesResponse>>> Capabilities(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _organizerPremium.GetCapabilitiesAsync(eventId, cancellationToken), "Organizator premium yetenekleri getirildi");

    [HttpGet("{eventId:guid}/organizer/stats/advanced")]
    public async Task<ActionResult<ApiResponse<object>>> AdvancedStats(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _organizerPremium.GetAdvancedStatsAsync(eventId, cancellationToken), "Gelismis istatistikler getirildi");

    [HttpGet("{eventId:guid}/participants/export")]
    public async Task<ActionResult<ApiResponse<string>>> ExportParticipants(Guid eventId, CancellationToken cancellationToken)
        => OkResponse(await _organizerPremium.ExportParticipantsAsync(eventId, cancellationToken), "Katilimci export hazir");

    [HttpPost("{eventId:guid}/ai-assistant")]
    public async Task<ActionResult<ApiResponse<string>>> AiAssistant(Guid eventId, [FromBody] AiEventAssistantRequest request, CancellationToken cancellationToken)
        => OkResponse(await _organizerPremium.GenerateAiContentAsync(eventId, request, cancellationToken), "AI icerik uretildi");

    [HttpPost("{eventId:guid}/check-in/{participantUserId:guid}")]
    public async Task<ActionResult<ApiResponse<object>>> QrCheckIn(Guid eventId, Guid participantUserId, CancellationToken cancellationToken)
        => OkResponse(await _organizerPremium.PerformQrCheckInAsync(eventId, participantUserId, cancellationToken), "Check-in tamamlandi");

    [HttpPost("{eventId:guid}/boost")]
    public async Task<ActionResult<ApiResponse<PremiumPurchaseResponse>>> Boost(Guid eventId, [FromBody] BoostEventRequest request, CancellationToken cancellationToken)
        => OkResponse(await _eventBoostService.BoostEventAsync(_currentUserService.UserId!.Value, eventId, request.PackageCode, cancellationToken), "Etkinlik one cikarildi");
}

[Authorize(Roles = "Admin")]
[Route("api/admin/premium")]
public sealed class AdminPremiumController : BaseApiController
{
    private readonly IAdminPremiumService _adminPremium;

    public AdminPremiumController(IAdminPremiumService adminPremium)
    {
        _adminPremium = adminPremium;
    }

    [HttpPost("users/{userId:guid}/subscription")]
    public async Task<ActionResult<ApiResponse<object?>>> AssignUserSubscription(Guid userId, [FromBody] AdminAssignSubscriptionRequest request, CancellationToken cancellationToken)
    {
        await _adminPremium.AssignUserSubscriptionAsync(userId, request, cancellationToken);
        return OkResponse<object?>(null, "Kullanici aboneligi atandi");
    }

    [HttpPost("clubs/{clubId:guid}/subscription")]
    public async Task<ActionResult<ApiResponse<object?>>> AssignClubSubscription(Guid clubId, [FromBody] AdminAssignClubSubscriptionRequest request, CancellationToken cancellationToken)
    {
        await _adminPremium.AssignClubSubscriptionAsync(clubId, request, cancellationToken);
        return OkResponse<object?>(null, "Kulup aboneligi atandi");
    }

    [HttpPost("feature-overrides")]
    public async Task<ActionResult<ApiResponse<object?>>> CreateFeatureOverride([FromBody] CreateFeatureOverrideRequest request, CancellationToken cancellationToken)
    {
        await _adminPremium.CreateFeatureOverrideAsync(request, cancellationToken);
        return OkResponse<object?>(null, "Feature override olusturuldu");
    }

    [HttpGet("subscriptions")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<CurrentSubscriptionResponse>>>> Subscriptions(CancellationToken cancellationToken)
        => OkResponse(await _adminPremium.GetActiveSubscriptionsAsync(cancellationToken), "Abonelikler getirildi");

    [HttpGet("purchases")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<PremiumPurchaseResponse>>>> Purchases([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse(await _adminPremium.GetPurchasesAsync(page, pageSize, cancellationToken), "Satin almalar getirildi");
}
