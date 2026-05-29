using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public sealed class PremiumPurchaseService : ServiceBase, IPremiumPurchaseService
{
    private readonly IRepository<PremiumPurchase> _purchases;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IDateTimeProvider _dateTimeProvider;

    public PremiumPurchaseService(IRepository<PremiumPurchase> purchases, IUnitOfWork unitOfWork, IDateTimeProvider dateTimeProvider)
    {
        _purchases = purchases;
        _unitOfWork = unitOfWork;
        _dateTimeProvider = dateTimeProvider;
    }

    public async Task<PremiumPurchaseResponse> CreatePurchaseAsync(Guid userId, PremiumPurchaseType purchaseType, PremiumPurchaseTargetType? targetType, Guid? targetId, decimal amount, CancellationToken cancellationToken = default)
    {
        var purchase = new PremiumPurchase
        {
            UserId = userId,
            PurchaseType = purchaseType,
            TargetType = targetType,
            TargetId = targetId,
            Status = PremiumPurchaseStatus.Pending,
            Amount = amount,
            Provider = PaymentProvider.Mock,
            CreatedAt = _dateTimeProvider.UtcNow
        };
        await _purchases.AddAsync(purchase, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return Map(purchase);
    }

    public async Task<PremiumPurchaseResponse> CompleteMockPurchaseAsync(Guid purchaseId, CancellationToken cancellationToken = default)
    {
        var purchase = await _purchases.GetByIdAsync(purchaseId, cancellationToken) ?? throw new NotFoundException("Satin alma bulunamadi.");
        purchase.Status = PremiumPurchaseStatus.Paid;
        purchase.ProviderPaymentId = $"mock_{Guid.NewGuid():N}";
        purchase.UpdatedAt = _dateTimeProvider.UtcNow;
        _purchases.Update(purchase);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return Map(purchase);
    }

    public async Task ActivatePurchaseAsync(Guid purchaseId, CancellationToken cancellationToken = default)
    {
        var purchase = await _purchases.GetByIdAsync(purchaseId, cancellationToken) ?? throw new NotFoundException("Satin alma bulunamadi.");
        if (purchase.Status != PremiumPurchaseStatus.Paid)
        {
            throw new BusinessException("Satin alma aktiflestirilemedi.");
        }
    }

    public async Task<IReadOnlyCollection<PremiumPurchaseResponse>> GetUserPurchasesAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var items = await _purchases.Query().AsNoTracking().Where(x => x.UserId == userId).OrderByDescending(x => x.CreatedAt).Take(50).ToListAsync(cancellationToken);
        return items.Select(Map).ToList();
    }

    public async Task<bool> IsTargetBoostedAsync(PremiumPurchaseTargetType targetType, Guid targetId, CancellationToken cancellationToken = default)
    {
        var now = _dateTimeProvider.UtcNow;
        return await _purchases.Query().AsNoTracking().AnyAsync(
            x => x.TargetType == targetType &&
                 x.TargetId == targetId &&
                 x.PurchaseType == PremiumPurchaseType.EventBoost &&
                 x.Status == PremiumPurchaseStatus.Paid &&
                 x.StartsAt <= now &&
                 (x.EndsAt == null || x.EndsAt > now),
            cancellationToken);
    }

    public async Task ExpireOldPurchasesAsync(CancellationToken cancellationToken = default)
    {
        var now = _dateTimeProvider.UtcNow;
        var expired = await _purchases.Query()
            .Where(x => x.Status == PremiumPurchaseStatus.Paid && x.EndsAt != null && x.EndsAt <= now)
            .ToListAsync(cancellationToken);
        foreach (var purchase in expired)
        {
            purchase.Status = PremiumPurchaseStatus.Expired;
            purchase.UpdatedAt = now;
            _purchases.Update(purchase);
        }

        if (expired.Count > 0) await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    private static PremiumPurchaseResponse Map(PremiumPurchase purchase) => new()
    {
        Id = purchase.Id,
        PurchaseType = purchase.PurchaseType.ToString(),
        Status = purchase.Status.ToString(),
        Amount = purchase.Amount,
        Currency = purchase.Currency,
        StartsAt = purchase.StartsAt,
        EndsAt = purchase.EndsAt
    };
}

public sealed class EventBoostService : ServiceBase, IEventBoostService
{
    private readonly IPremiumPurchaseService _purchaseService;
    private readonly IEntitlementService _entitlementService;
    private readonly IRepository<PremiumPurchase> _purchases;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IPremiumNotificationService _premiumNotifications;

    public EventBoostService(
        IPremiumPurchaseService purchaseService,
        IEntitlementService entitlementService,
        IRepository<PremiumPurchase> purchases,
        IUnitOfWork unitOfWork,
        IDateTimeProvider dateTimeProvider,
        IPremiumNotificationService premiumNotifications)
    {
        _purchaseService = purchaseService;
        _entitlementService = entitlementService;
        _purchases = purchases;
        _unitOfWork = unitOfWork;
        _dateTimeProvider = dateTimeProvider;
        _premiumNotifications = premiumNotifications;
    }

    public async Task<PremiumPurchaseResponse> BoostEventAsync(Guid userId, Guid eventId, string packageCode, CancellationToken cancellationToken = default)
    {
        await _entitlementService.EnsureCanUseFeatureAsync(userId, PremiumFeatureCodes.EventBoost, cancellationToken);
        var duration = packageCode.ToLowerInvariant() switch
        {
            "3d" => TimeSpan.FromDays(3),
            "7d" => TimeSpan.FromDays(7),
            _ => TimeSpan.FromDays(1)
        };
        var amount = packageCode.ToLowerInvariant() switch
        {
            "3d" => 149m,
            "7d" => 249m,
            _ => 79m
        };

        var purchase = await _purchaseService.CreatePurchaseAsync(userId, PremiumPurchaseType.EventBoost, PremiumPurchaseTargetType.Event, eventId, amount, cancellationToken);
        var entity = await _purchases.GetByIdAsync(purchase.Id, cancellationToken)!;
        entity!.StartsAt = _dateTimeProvider.UtcNow;
        entity.EndsAt = _dateTimeProvider.UtcNow.Add(duration);
        entity.Status = PremiumPurchaseStatus.Paid;
        entity.ProviderPaymentId = $"mock_boost_{Guid.NewGuid():N}";
        _purchases.Update(entity);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _premiumNotifications.NotifyEventBoostActivatedAsync(userId, eventId, entity.EndsAt, cancellationToken);
        return Map(entity);
    }

    public Task<bool> IsEventBoostedAsync(Guid eventId, CancellationToken cancellationToken = default)
        => _purchaseService.IsTargetBoostedAsync(PremiumPurchaseTargetType.Event, eventId, cancellationToken);

    public async Task<DateTime?> GetEventBoostEndsAtAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        var now = _dateTimeProvider.UtcNow;
        return await _purchases.Query().AsNoTracking()
            .Where(x => x.TargetType == PremiumPurchaseTargetType.Event && x.TargetId == eventId && x.PurchaseType == PremiumPurchaseType.EventBoost && x.Status == PremiumPurchaseStatus.Paid && x.EndsAt > now)
            .OrderByDescending(x => x.EndsAt)
            .Select(x => x.EndsAt)
            .FirstOrDefaultAsync(cancellationToken);
    }

    private static PremiumPurchaseResponse Map(PremiumPurchase purchase) => new()
    {
        Id = purchase.Id,
        PurchaseType = purchase.PurchaseType.ToString(),
        Status = purchase.Status.ToString(),
        Amount = purchase.Amount,
        Currency = purchase.Currency,
        StartsAt = purchase.StartsAt,
        EndsAt = purchase.EndsAt
    };
}

public sealed class PremiumFacadeService : ServiceBase, IPremiumFacadeService
{
    private readonly ICurrentUserService _currentUserService;
    private readonly ISubscriptionService _subscriptionService;
    private readonly IPlanService _planService;
    private readonly IEntitlementService _entitlementService;
    private readonly IUsageLimitService _usageLimitService;
    private readonly IPremiumPurchaseService _purchaseService;
    private readonly IPremiumOptions _options;

    public PremiumFacadeService(
        ICurrentUserService currentUserService,
        ISubscriptionService subscriptionService,
        IPlanService planService,
        IEntitlementService entitlementService,
        IUsageLimitService usageLimitService,
        IPremiumPurchaseService purchaseService,
        IPremiumOptions options)
    {
        _currentUserService = currentUserService;
        _subscriptionService = subscriptionService;
        _planService = planService;
        _entitlementService = entitlementService;
        _usageLimitService = usageLimitService;
        _purchaseService = purchaseService;
        _options = options;
    }

    public async Task<PremiumSummaryResponse> GetMyPremiumSummaryAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var currentPlan = await _subscriptionService.GetUserSubscriptionSummaryAsync(userId, cancellationToken);
        var availablePlans = await _planService.GetPublicPlansAsync(cancellationToken);
        var usage = await BuildUsageSummaryAsync(userId, cancellationToken);
        var entitlements = await _entitlementService.GetEffectiveEntitlementsAsync(userId, cancellationToken);
        return new PremiumSummaryResponse
        {
            CurrentPlan = currentPlan,
            AvailablePlans = availablePlans,
            Usage = usage,
            Entitlements = entitlements
        };
    }

    public async Task<ClubPremiumSummaryResponse> GetClubPremiumSummaryAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        var currentPlan = await _subscriptionService.GetClubSubscriptionSummaryAsync(clubId, cancellationToken);
        var entitlements = await _entitlementService.GetEffectiveClubEntitlementsAsync(clubId, cancellationToken);
        return new ClubPremiumSummaryResponse
        {
            ClubId = clubId,
            CurrentPlan = currentPlan,
            Entitlements = entitlements,
            Usage = Array.Empty<UsageCounterResponse>()
        };
    }

    public async Task MockSubscribeAsync(string planCode, CancellationToken cancellationToken = default)
    {
        EnsureMockAllowed();
        var userId = RequireUserId(_currentUserService);
        await _subscriptionService.AssignManualSubscriptionAsync(userId, planCode, null, null, cancellationToken);
    }

    public async Task MockClubSubscribeAsync(Guid clubId, string planCode, CancellationToken cancellationToken = default)
    {
        EnsureMockAllowed();
        RequireUserId(_currentUserService);
        await _subscriptionService.AssignManualClubSubscriptionAsync(clubId, planCode, null, null, cancellationToken);
    }

    public async Task<PremiumPurchaseResponse> MockPurchaseAsync(MockPurchaseRequest request, CancellationToken cancellationToken = default)
    {
        EnsureMockAllowed();
        var userId = RequireUserId(_currentUserService);
        var purchaseType = Enum.Parse<PremiumPurchaseType>(request.PurchaseType, true);
        PremiumPurchaseTargetType? targetType = request.TargetType is null ? null : Enum.Parse<PremiumPurchaseTargetType>(request.TargetType, true);
        var purchase = await _purchaseService.CreatePurchaseAsync(userId, purchaseType, targetType, request.TargetId, 79m, cancellationToken);
        return await _purchaseService.CompleteMockPurchaseAsync(purchase.Id, cancellationToken);
    }

    private async Task<IReadOnlyCollection<UsageCounterResponse>> BuildUsageSummaryAsync(Guid userId, CancellationToken cancellationToken)
    {
        var tracked = new[]
        {
            PremiumFeatureCodes.EventCreateMonthlyLimit,
            PremiumFeatureCodes.EventBulkInviteMonthlyLimit,
            PremiumFeatureCodes.EventBulkAnnouncementMonthlyLimit,
            PremiumFeatureCodes.AiMonthlyCredits
        };

        var results = new List<UsageCounterResponse>();
        foreach (var feature in tracked)
        {
            var limit = await _entitlementService.GetFeatureLimitAsync(userId, feature, cancellationToken);
            results.Add(await _usageLimitService.GetCurrentUsageAsync(userId, feature, limit, null, cancellationToken));
        }

        return results;
    }

    private void EnsureMockAllowed()
    {
        if (!_options.AllowMockPayments)
        {
            throw new ForbiddenException("Mock odeme bu ortamda kapali.");
        }
    }
}

public sealed class AdminPremiumService : ServiceBase, IAdminPremiumService
{
    private readonly ISubscriptionService _subscriptionService;
    private readonly IRepository<FeatureOverride> _overrides;
    private readonly IRepository<UserSubscription> _userSubscriptions;
    private readonly IRepository<PremiumPurchase> _purchases;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;

    public AdminPremiumService(
        ISubscriptionService subscriptionService,
        IRepository<FeatureOverride> overrides,
        IRepository<UserSubscription> userSubscriptions,
        IRepository<PremiumPurchase> purchases,
        IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService,
        IDateTimeProvider dateTimeProvider)
    {
        _subscriptionService = subscriptionService;
        _overrides = overrides;
        _userSubscriptions = userSubscriptions;
        _purchases = purchases;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
    }

    public async Task AssignUserSubscriptionAsync(Guid userId, AdminAssignSubscriptionRequest request, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        await _subscriptionService.AssignManualSubscriptionAsync(userId, request.PlanCode, request.StartsAt, request.EndsAt, cancellationToken);
    }

    public async Task AssignClubSubscriptionAsync(Guid clubId, AdminAssignClubSubscriptionRequest request, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        await _subscriptionService.AssignManualClubSubscriptionAsync(clubId, request.PlanCode, request.StartsAt, request.EndsAt, cancellationToken);
    }

    public async Task CreateFeatureOverrideAsync(CreateFeatureOverrideRequest request, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var targetType = Enum.Parse<FeatureOverrideTargetType>(request.TargetType, true);
        LimitPeriod? period = request.LimitPeriod is null ? null : Enum.Parse<LimitPeriod>(request.LimitPeriod, true);
        await _overrides.AddAsync(new FeatureOverride
        {
            TargetType = targetType,
            TargetId = request.TargetId,
            FeatureCode = request.FeatureCode,
            IsEnabled = request.IsEnabled,
            LimitValue = request.LimitValue,
            LimitPeriod = period,
            StartsAt = request.StartsAt,
            EndsAt = request.EndsAt,
            Reason = request.Reason,
            CreatedByUserId = _currentUserService.UserId,
            CreatedAt = _dateTimeProvider.UtcNow
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<IReadOnlyCollection<CurrentSubscriptionResponse>> GetActiveSubscriptionsAsync(CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var now = _dateTimeProvider.UtcNow;
        var subs = await _userSubscriptions.Query().Include(x => x.Plan).AsNoTracking()
            .Where(x => x.Status == SubscriptionStatus.Active || x.Status == SubscriptionStatus.Trialing)
            .OrderByDescending(x => x.CreatedAt)
            .Take(100)
            .ToListAsync(cancellationToken);
        return subs.Where(x => !x.EndsAt.HasValue || x.EndsAt > now).Select(x => new CurrentSubscriptionResponse
        {
            Code = x.Plan.Code,
            Name = x.Plan.Name,
            Status = x.Status.ToString(),
            StartedAt = x.StartedAt,
            EndsAt = x.EndsAt
        }).ToList();
    }

    public async Task<IReadOnlyCollection<PremiumPurchaseResponse>> GetPurchasesAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var items = await _purchases.Query().AsNoTracking().OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize).Take(pageSize).ToListAsync(cancellationToken);
        return items.Select(x => new PremiumPurchaseResponse
        {
            Id = x.Id,
            PurchaseType = x.PurchaseType.ToString(),
            Status = x.Status.ToString(),
            Amount = x.Amount,
            Currency = x.Currency,
            StartsAt = x.StartsAt,
            EndsAt = x.EndsAt
        }).ToList();
    }
}

public sealed class EventOrganizerPremiumService : ServiceBase, IEventOrganizerPremiumService
{
    private readonly IRepository<Event> _events;
    private readonly IRepository<EventParticipant> _participants;
    private readonly IEntitlementService _entitlementService;
    private readonly IUsageLimitService _usageLimitService;
    private readonly IEventBoostService _eventBoostService;
    private readonly ICurrentUserService _currentUserService;
    private readonly IGamificationEventHandler _gamificationEventHandler;
    private readonly IDateTimeProvider _dateTimeProvider;

    public EventOrganizerPremiumService(
        IRepository<Event> events,
        IRepository<EventParticipant> participants,
        IEntitlementService entitlementService,
        IUsageLimitService usageLimitService,
        IEventBoostService eventBoostService,
        ICurrentUserService currentUserService,
        IGamificationEventHandler gamificationEventHandler,
        IDateTimeProvider dateTimeProvider)
    {
        _events = events;
        _participants = participants;
        _entitlementService = entitlementService;
        _usageLimitService = usageLimitService;
        _eventBoostService = eventBoostService;
        _currentUserService = currentUserService;
        _gamificationEventHandler = gamificationEventHandler;
        _dateTimeProvider = dateTimeProvider;
    }

    public async Task<EventOrganizerPremiumCapabilitiesResponse> GetCapabilitiesAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.GetByIdAsync(eventId, cancellationToken) ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (evt.OrganizerUserId != userId) throw new ForbiddenException("Bu etkinlik icin yetkiniz yok.");

        var planCode = await _entitlementService.GetCurrentPlanCodeAsync(userId, cancellationToken);
        var createLimit = await _entitlementService.GetFeatureLimitAsync(userId, PremiumFeatureCodes.EventCreateMonthlyLimit, cancellationToken);
        var createUsage = await _usageLimitService.GetCurrentUsageAsync(userId, PremiumFeatureCodes.EventCreateMonthlyLimit, createLimit, null, cancellationToken);
        var maxParticipants = await _entitlementService.GetFeatureLimitAsync(userId, PremiumFeatureCodes.EventMaxParticipants, cancellationToken) ?? 20;
        var isBoosted = await _eventBoostService.IsEventBoostedAsync(eventId, cancellationToken);
        var boostEndsAt = await _eventBoostService.GetEventBoostEndsAtAsync(eventId, cancellationToken);

        return new EventOrganizerPremiumCapabilitiesResponse
        {
            QrCheckIn = await _entitlementService.CanUseFeatureAsync(userId, PremiumFeatureCodes.EventQrCheckin, cancellationToken),
            WaitlistManagement = await _entitlementService.CanUseFeatureAsync(userId, PremiumFeatureCodes.EventWaitlist, cancellationToken),
            AdvancedStats = await _entitlementService.CanUseFeatureAsync(userId, PremiumFeatureCodes.EventAdvancedStats, cancellationToken),
            ParticipantExport = await _entitlementService.CanUseFeatureAsync(userId, PremiumFeatureCodes.EventParticipantExport, cancellationToken),
            NoShowAnalysis = await _entitlementService.CanUseFeatureAsync(userId, PremiumFeatureCodes.EventNoShowAnalysis, cancellationToken),
            BulkInvite = await _entitlementService.CanUseFeatureAsync(userId, PremiumFeatureCodes.EventBulkInvite, cancellationToken),
            BulkAnnouncement = await _entitlementService.CanUseFeatureAsync(userId, PremiumFeatureCodes.EventBulkAnnouncement, cancellationToken),
            AiEventAssistant = await _entitlementService.CanUseFeatureAsync(userId, PremiumFeatureCodes.AiEventAssistant, cancellationToken),
            EventBoost = await _entitlementService.CanUseFeatureAsync(userId, PremiumFeatureCodes.EventBoost, cancellationToken),
            MaxParticipantsLimit = maxParticipants,
            MonthlyEventCreateLimit = createLimit ?? 0,
            MonthlyEventCreateUsed = createUsage.Used,
            IsBoosted = isBoosted,
            BoostEndsAt = boostEndsAt,
            CurrentPlanCode = planCode
        };
    }

    public async Task<object> GetAdvancedStatsAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        await EnsureOrganizerAsync(eventId, userId, cancellationToken);
        await _entitlementService.EnsureCanUseFeatureAsync(userId, PremiumFeatureCodes.EventAdvancedStats, cancellationToken);

        var participants = await _participants.Query().AsNoTracking().Where(x => x.EventId == eventId).ToListAsync(cancellationToken);
        return new
        {
            totalParticipants = participants.Count,
            approved = participants.Count(x => x.Status == EventParticipantStatus.Approved),
            pending = participants.Count(x => x.Status == EventParticipantStatus.Pending),
            rejected = participants.Count(x => x.Status == EventParticipantStatus.Rejected),
            cancelled = participants.Count(x => x.Status == EventParticipantStatus.Cancelled),
            approvalRate = participants.Count == 0 ? 0 : Math.Round(participants.Count(x => x.Status == EventParticipantStatus.Approved) * 100.0 / participants.Count, 1)
        };
    }

    public async Task<string> ExportParticipantsAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        await EnsureOrganizerAsync(eventId, userId, cancellationToken);
        await _entitlementService.EnsureCanUseFeatureAsync(userId, PremiumFeatureCodes.EventParticipantExport, cancellationToken);

        var rows = await _participants.Query().AsNoTracking().Include(x => x.User).Where(x => x.EventId == eventId).ToListAsync(cancellationToken);
        return string.Join('\n', rows.Select(x => $"{x.User.FullName},{x.User.Email},{x.Status},{x.JoinedAt:O}"));
    }

    public async Task<string> GenerateAiContentAsync(Guid eventId, AiEventAssistantRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        await EnsureOrganizerAsync(eventId, userId, cancellationToken);
        await _entitlementService.EnsureCanUseFeatureAsync(userId, PremiumFeatureCodes.AiEventAssistant, cancellationToken);
        await _entitlementService.EnsureUsageAvailableAsync(userId, PremiumFeatureCodes.AiMonthlyCredits, 1, null, cancellationToken);
        await _entitlementService.ConsumeUsageAsync(userId, PremiumFeatureCodes.AiMonthlyCredits, 1, null, cancellationToken);

        var evt = await _events.GetByIdAsync(eventId, cancellationToken)!;
        return request.Mode.ToLowerInvariant() switch
        {
            "announcement" => $"Duyuru: {evt!.Title} etkinligimiz yaklasiyor! {request.Prompt}".Trim(),
            _ => $"{evt!.Title} icin harika bir etkinlik deneyimi seni bekliyor. {request.Prompt}".Trim()
        };
    }

    public async Task<object> PerformQrCheckInAsync(Guid eventId, Guid participantUserId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        await EnsureOrganizerAsync(eventId, userId, cancellationToken);
        await _entitlementService.EnsureCanUseFeatureAsync(userId, PremiumFeatureCodes.EventQrCheckin, cancellationToken);

        var participant = await _participants.Query().FirstOrDefaultAsync(x => x.EventId == eventId && x.UserId == participantUserId, cancellationToken)
            ?? throw new NotFoundException("Katilimci bulunamadi.");
        await _gamificationEventHandler.OnEventCheckInAsync(participantUserId, eventId, cancellationToken);
        return new { participantUserId, eventId, checkedInAt = _dateTimeProvider.UtcNow };
    }

    private async Task EnsureOrganizerAsync(Guid eventId, Guid userId, CancellationToken cancellationToken)
    {
        var evt = await _events.GetByIdAsync(eventId, cancellationToken) ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (evt.OrganizerUserId != userId) throw new ForbiddenException("Bu etkinlik icin yetkiniz yok.");
    }
}

public sealed class PremiumOptions : IPremiumOptions
{
    public bool AllowMockPayments { get; init; }
}

public sealed class MockPaymentProvider : IPaymentProvider
{
    public Task<string> CreateCheckoutSessionAsync(Guid userId, string planCode, CancellationToken cancellationToken = default)
        => Task.FromResult($"mock_session_{userId:N}_{planCode}");

    public Task<bool> VerifyPaymentAsync(string providerPaymentId, CancellationToken cancellationToken = default)
        => Task.FromResult(providerPaymentId.StartsWith("mock_", StringComparison.OrdinalIgnoreCase));
}
