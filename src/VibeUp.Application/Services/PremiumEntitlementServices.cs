using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public sealed class UsageLimitService : ServiceBase, IUsageLimitService
{
    private readonly IRepository<UsageCounter> _usageCounters;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IDateTimeProvider _dateTimeProvider;

    public UsageLimitService(
        IRepository<UsageCounter> usageCounters,
        IUnitOfWork unitOfWork,
        IDateTimeProvider dateTimeProvider)
    {
        _usageCounters = usageCounters;
        _unitOfWork = unitOfWork;
        _dateTimeProvider = dateTimeProvider;
    }

    public async Task<UsageCounterResponse> GetCurrentUsageAsync(Guid userId, string featureCode, int? limit = null, Guid? clubId = null, CancellationToken cancellationToken = default)
    {
        var period = UsagePeriod.Monthly;
        var (start, _) = GetPeriodRange(period, _dateTimeProvider.UtcNow);
        var used = await GetUsedAmountAsync(userId, clubId, featureCode, period, start, cancellationToken);
        return BuildUsageResponse(featureCode, used, limit, period);
    }

    public async Task<bool> CanConsumeAsync(Guid userId, string featureCode, int amount, int? limit = null, Guid? clubId = null, CancellationToken cancellationToken = default)
    {
        if (!limit.HasValue) return true;
        var period = UsagePeriod.Monthly;
        var (start, _) = GetPeriodRange(period, _dateTimeProvider.UtcNow);
        var used = await GetUsedAmountAsync(userId, clubId, featureCode, period, start, cancellationToken);
        return used + amount <= limit.Value;
    }

    public async Task IncrementUsageAsync(Guid userId, string featureCode, int amount, int? limit = null, Guid? clubId = null, CancellationToken cancellationToken = default)
    {
        var period = UsagePeriod.Monthly;
        var (start, end) = GetPeriodRange(period, _dateTimeProvider.UtcNow);
        var counter = await _usageCounters.Query().FirstOrDefaultAsync(
            x => x.UserId == userId && x.ClubId == clubId && x.FeatureCode == featureCode && x.Period == period && x.PeriodStart == start,
            cancellationToken);

        if (counter is null)
        {
            counter = new UsageCounter
            {
                UserId = userId,
                ClubId = clubId,
                FeatureCode = featureCode,
                Period = period,
                PeriodStart = start,
                PeriodEnd = end,
                UsedAmount = amount,
                LimitValue = limit,
                CreatedAt = _dateTimeProvider.UtcNow
            };
            await _usageCounters.AddAsync(counter, cancellationToken);
        }
        else
        {
            counter.UsedAmount += amount;
            counter.LimitValue = limit;
            counter.UpdatedAt = _dateTimeProvider.UtcNow;
            _usageCounters.Update(counter);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<IReadOnlyCollection<UsageCounterResponse>> GetUsageSummaryAsync(Guid userId, CancellationToken cancellationToken = default)
        => Array.Empty<UsageCounterResponse>();

    public (DateTime PeriodStart, DateTime PeriodEnd) GetPeriodRange(UsagePeriod period, DateTime utcNow) => period switch
    {
        UsagePeriod.Daily => (utcNow.Date, utcNow.Date.AddDays(1)),
        UsagePeriod.Weekly => (utcNow.Date.AddDays(-(int)utcNow.DayOfWeek), utcNow.Date.AddDays(7 - (int)utcNow.DayOfWeek)),
        UsagePeriod.Monthly => (new DateTime(utcNow.Year, utcNow.Month, 1, 0, 0, 0, DateTimeKind.Utc), new DateTime(utcNow.Year, utcNow.Month, 1, 0, 0, 0, DateTimeKind.Utc).AddMonths(1)),
        UsagePeriod.Yearly => (new DateTime(utcNow.Year, 1, 1, 0, 0, 0, DateTimeKind.Utc), new DateTime(utcNow.Year + 1, 1, 1, 0, 0, 0, DateTimeKind.Utc)),
        _ => (DateTime.MinValue, DateTime.MaxValue)
    };

    private async Task<int> GetUsedAmountAsync(Guid userId, Guid? clubId, string featureCode, UsagePeriod period, DateTime periodStart, CancellationToken cancellationToken)
    {
        var counter = await _usageCounters.Query().AsNoTracking().FirstOrDefaultAsync(
            x => x.UserId == userId && x.ClubId == clubId && x.FeatureCode == featureCode && x.Period == period && x.PeriodStart == periodStart,
            cancellationToken);
        return counter?.UsedAmount ?? 0;
    }

    private static UsageCounterResponse BuildUsageResponse(string featureCode, int used, int? limit, UsagePeriod period) => new()
    {
        FeatureCode = featureCode,
        Used = used,
        Limit = limit,
        Period = period.ToString(),
        Remaining = limit.HasValue ? Math.Max(limit.Value - used, 0) : null
    };
}

public sealed class EntitlementService : ServiceBase, IEntitlementService
{
    private readonly IRepository<SubscriptionPlan> _plans;
    private readonly IRepository<PlanFeature> _planFeatures;
    private readonly IRepository<FeatureOverride> _overrides;
    private readonly IRepository<Club> _clubs;
    private readonly IRepository<ClubMember> _clubMembers;
    private readonly ISubscriptionService _subscriptionService;
    private readonly IPlanService _planService;
    private readonly IUsageLimitService _usageLimitService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IPremiumNotificationService _premiumNotifications;
    private readonly IPremiumOptions _premiumOptions;

    public EntitlementService(
        IRepository<SubscriptionPlan> plans,
        IRepository<PlanFeature> planFeatures,
        IRepository<FeatureOverride> overrides,
        IRepository<Club> clubs,
        IRepository<ClubMember> clubMembers,
        ISubscriptionService subscriptionService,
        IPlanService planService,
        IUsageLimitService usageLimitService,
        IDateTimeProvider dateTimeProvider,
        IPremiumNotificationService premiumNotifications,
        IPremiumOptions premiumOptions)
    {
        _plans = plans;
        _planFeatures = planFeatures;
        _overrides = overrides;
        _clubs = clubs;
        _clubMembers = clubMembers;
        _subscriptionService = subscriptionService;
        _planService = planService;
        _usageLimitService = usageLimitService;
        _dateTimeProvider = dateTimeProvider;
        _premiumNotifications = premiumNotifications;
        _premiumOptions = premiumOptions;
    }

    public async Task<bool> CanUseFeatureAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default)
    {
        var feature = await ResolveUserFeatureAsync(userId, featureCode, cancellationToken);
        if (!feature.IsEnabled) return false;
        if (feature.LimitValue == 0) return false;
        if (IsUsageTrackedFeature(featureCode) && feature.LimitPeriod == LimitPeriod.Monthly)
        {
            return await _usageLimitService.CanConsumeAsync(userId, featureCode, 1, feature.LimitValue, null, cancellationToken);
        }

        return true;
    }

    public async Task<bool> CanUseClubFeatureAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default)
    {
        var feature = await ResolveClubFeatureAsync(clubId, featureCode, cancellationToken);
        if (!feature.IsEnabled) return false;
        if (feature.LimitValue == 0) return false;
        return true;
    }

    public async Task<int?> GetFeatureLimitAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default)
    {
        var feature = await ResolveUserFeatureAsync(userId, featureCode, cancellationToken);
        return feature.LimitValue;
    }

    public async Task<int?> GetClubFeatureLimitAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default)
    {
        var feature = await ResolveClubFeatureAsync(clubId, featureCode, cancellationToken);
        return feature.LimitValue;
    }

    public async Task<Dictionary<string, object?>> GetEffectiveEntitlementsAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var codes = new[]
        {
            PremiumFeatureCodes.EventQrCheckin,
            PremiumFeatureCodes.EventWaitlist,
            PremiumFeatureCodes.EventAdvancedStats,
            PremiumFeatureCodes.EventParticipantExport,
            PremiumFeatureCodes.EventBulkInvite,
            PremiumFeatureCodes.EventBoost,
            PremiumFeatureCodes.AiEventAssistant,
            PremiumFeatureCodes.EventMaxParticipants,
            PremiumFeatureCodes.EventMapRoute,
            PremiumFeatureCodes.ClubCreate,
            PremiumFeatureCodes.ClubMaxMembers,
            PremiumFeatureCodes.ClubRoles,
            PremiumFeatureCodes.ClubAnalytics,
            PremiumFeatureCodes.ClubVerifiedBadge,
            PremiumFeatureCodes.ClubPolls,
            PremiumFeatureCodes.ClubAlbum,
            PremiumFeatureCodes.ClubBoost,
            PremiumFeatureCodes.PostMonthlyLimit,
            PremiumFeatureCodes.StoryMonthlyLimit
        };

        var dict = new Dictionary<string, object?>();
        foreach (var code in codes)
        {
            var feature = await ResolveUserFeatureAsync(userId, code, cancellationToken);
            dict[code] = feature.LimitValue.HasValue ? feature.LimitValue : feature.IsEnabled;
        }

        dict[PremiumFeatureCodes.EventMapRoute] = await CanCreateMapRouteEventAsync(userId, cancellationToken);

        return dict;
    }

    public async Task<Dictionary<string, object?>> GetEffectiveClubEntitlementsAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        var codes = new[]
        {
            PremiumFeatureCodes.ClubMaxMembers,
            PremiumFeatureCodes.ClubRoles,
            PremiumFeatureCodes.ClubAnalytics,
            PremiumFeatureCodes.ClubVerifiedBadge,
            PremiumFeatureCodes.ClubPolls,
            PremiumFeatureCodes.ClubAlbum,
            PremiumFeatureCodes.ClubBoost
        };

        var dict = new Dictionary<string, object?>();
        foreach (var code in codes)
        {
            var feature = await ResolveClubFeatureAsync(clubId, code, cancellationToken);
            dict[code] = feature.LimitValue.HasValue ? feature.LimitValue : feature.IsEnabled;
        }

        return dict;
    }

    public Task<bool> HasActivePlanAsync(Guid userId, string planCode, CancellationToken cancellationToken = default)
        => GetCurrentPlanCodeAsync(userId, cancellationToken).ContinueWith(t => string.Equals(t.Result, planCode, StringComparison.OrdinalIgnoreCase), cancellationToken);

    public Task<bool> HasActiveClubPlanAsync(Guid clubId, string planCode, CancellationToken cancellationToken = default)
        => GetCurrentClubPlanCodeAsync(clubId, cancellationToken).ContinueWith(t => string.Equals(t.Result, planCode, StringComparison.OrdinalIgnoreCase), cancellationToken);

    public async Task EnsureCanUseFeatureAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default)
    {
        if (await CanUseFeatureAsync(userId, featureCode, cancellationToken)) return;
        var paywall = await GetPaywallInfoAsync(userId, featureCode, cancellationToken);
        throw new PremiumException(PremiumErrorCodes.FeatureRequiresPremium, paywall.Title, paywall);
    }

    public async Task EnsureCanUseClubFeatureAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default)
    {
        if (await CanUseClubFeatureAsync(clubId, featureCode, cancellationToken)) return;
        throw new PremiumException(PremiumErrorCodes.FeatureRequiresPremium, "Bu ozellik kulup premium plani gerektirir.", new PaywallResponse
        {
            FeatureCode = featureCode,
            RequiredPlan = PremiumPlanCodes.Plus,
            CurrentPlan = await GetCurrentClubPlanCodeAsync(clubId, cancellationToken),
            Title = "VibeUp Premium gerekli",
            Description = "Kulup premium ozelliklerine erismek icin tek VibeUp Premium planina gec.",
            CtaText = "Premium'a gec"
        });
    }

    public async Task EnsureUsageAvailableAsync(Guid userId, string featureCode, int amount, Guid? clubId = null, CancellationToken cancellationToken = default)
    {
        var limit = clubId.HasValue
            ? await GetClubFeatureLimitAsync(clubId.Value, featureCode, cancellationToken)
            : await GetFeatureLimitAsync(userId, featureCode, cancellationToken);
        if (await _usageLimitService.CanConsumeAsync(userId, featureCode, amount, limit, clubId, cancellationToken)) return;
        var usage = await _usageLimitService.GetCurrentUsageAsync(userId, featureCode, limit, clubId, cancellationToken);
        var paywall = await GetPaywallInfoAsync(userId, featureCode, cancellationToken);
        paywall.Used = usage.Used;
        paywall.Limit = usage.Limit;
        paywall.Period = usage.Period;
        paywall.Title = "Kullanim limiti doldu";
        paywall.Description = "Bu ozellik icin mevcut plan limitine ulastin.";
        paywall.CtaText = "Plani yukselt";
        throw new PremiumException(PremiumErrorCodes.UsageLimitExceeded, paywall.Title, paywall);
    }

    public async Task ConsumeUsageAsync(Guid userId, string featureCode, int amount, Guid? clubId = null, CancellationToken cancellationToken = default)
    {
        var limit = clubId.HasValue
            ? await GetClubFeatureLimitAsync(clubId.Value, featureCode, cancellationToken)
            : await GetFeatureLimitAsync(userId, featureCode, cancellationToken);
        await _usageLimitService.IncrementUsageAsync(userId, featureCode, amount, limit, clubId, cancellationToken);

        if (!limit.HasValue || limit.Value <= 0) return;
        var usage = await _usageLimitService.GetCurrentUsageAsync(userId, featureCode, limit, clubId, cancellationToken);
        if (usage.Used >= limit.Value)
        {
            await _premiumNotifications.NotifyUsageLimitExceededAsync(userId, featureCode, usage.Used, limit.Value, cancellationToken);
        }
        else
        {
            await _premiumNotifications.NotifyUsageLimitWarningAsync(userId, featureCode, usage.Used, limit.Value, cancellationToken);
        }
    }

    public async Task<bool> CanCreateMapRouteEventAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        if (_premiumOptions.TestPremiumAccessEnabled)
        {
            return true;
        }

        if (await CanUseFeatureAsync(userId, PremiumFeatureCodes.EventMapRoute, cancellationToken))
        {
            return true;
        }

        if (await _clubs.Query().AsNoTracking().AnyAsync(x => x.OwnerUserId == userId, cancellationToken))
        {
            return true;
        }

        return await _clubMembers.Query().AsNoTracking().AnyAsync(x => x.UserId == userId, cancellationToken);
    }

    public async Task EnsureCanCreateMapRouteEventAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        if (await CanCreateMapRouteEventAsync(userId, cancellationToken))
        {
            return;
        }

        var paywall = await GetPaywallInfoAsync(userId, PremiumFeatureCodes.EventMapRoute, cancellationToken);
        throw new PremiumException(PremiumErrorCodes.FeatureRequiresPremium, paywall.Title, paywall);
    }

    public async Task<RouteEventAccessResponse> GetRouteEventAccessAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        if (_premiumOptions.TestPremiumAccessEnabled)
        {
            return new RouteEventAccessResponse
            {
                CanCreateMapRoute = true,
                HasPremiumAccess = true,
                IsClubOwner = false,
                IsClubMember = false,
                AccessSource = "test_premium"
            };
        }

        var hasPremium = await CanUseFeatureAsync(userId, PremiumFeatureCodes.EventMapRoute, cancellationToken);
        var isClubOwner = await _clubs.Query().AsNoTracking().AnyAsync(x => x.OwnerUserId == userId, cancellationToken);
        var isClubMember = await _clubMembers.Query().AsNoTracking().AnyAsync(x => x.UserId == userId, cancellationToken);
        var canCreate = hasPremium || isClubOwner || isClubMember;
        var accessSource = hasPremium ? "premium" : isClubOwner ? "club_owner" : isClubMember ? "club_member" : "none";

        return new RouteEventAccessResponse
        {
            CanCreateMapRoute = canCreate,
            HasPremiumAccess = hasPremium,
            IsClubOwner = isClubOwner,
            IsClubMember = isClubMember,
            AccessSource = accessSource,
            Paywall = canCreate ? null : await GetPaywallInfoAsync(userId, PremiumFeatureCodes.EventMapRoute, cancellationToken)
        };
    }

    public async Task<PaywallResponse> GetPaywallInfoAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default)
    {
        var currentPlan = await GetCurrentPlanCodeAsync(userId, cancellationToken);
        var requiredPlan = GetRequiredPlanForFeature(featureCode);
        var publicPlans = await _planService.GetPublicPlansAsync(cancellationToken);
        return new PaywallResponse
        {
            FeatureCode = featureCode,
            RequiredPlan = requiredPlan,
            CurrentPlan = currentPlan,
            Title = GetPaywallTitle(featureCode),
            Description = GetPaywallDescription(featureCode),
            CtaText = "Premium'a gec",
            Plans = publicPlans.Select(x => new PaywallPlanOptionResponse
            {
                Code = x.Code,
                Name = x.Name,
                PriceMonthly = x.PriceMonthly,
                PriceYearly = x.PriceYearly,
                Currency = x.Currency
            }).ToList()
        };
    }

    public async Task<string> GetCurrentPlanCodeAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        if (_premiumOptions.TestPremiumAccessEnabled)
        {
            return PremiumPlanCodes.Plus;
        }

        var sub = await _subscriptionService.GetActiveUserSubscriptionAsync(userId, cancellationToken);
        return sub?.Plan.Code ?? PremiumPlanCodes.Free;
    }

    public async Task<string> GetCurrentClubPlanCodeAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        if (_premiumOptions.TestPremiumAccessEnabled)
        {
            return PremiumPlanCodes.Plus;
        }

        var sub = await _subscriptionService.GetActiveClubSubscriptionAsync(clubId, cancellationToken);
        if (sub is not null)
        {
            return sub.Plan.Code;
        }

        var ownerUserId = await _clubs.Query().AsNoTracking()
            .Where(x => x.Id == clubId)
            .Select(x => (Guid?)x.OwnerUserId)
            .FirstOrDefaultAsync(cancellationToken);
        if (!ownerUserId.HasValue)
        {
            return PremiumPlanCodes.Free;
        }

        var ownerSub = await _subscriptionService.GetActiveUserSubscriptionAsync(ownerUserId.Value, cancellationToken);
        return ownerSub?.Plan.Code ?? PremiumPlanCodes.Free;
    }

    private async Task<ResolvedFeature> ResolveUserFeatureAsync(Guid userId, string featureCode, CancellationToken cancellationToken)
    {
        if (_premiumOptions.TestPremiumAccessEnabled)
        {
            return ResolveTestPremiumFeature(featureCode);
        }

        var sub = await _subscriptionService.GetActiveUserSubscriptionAsync(userId, cancellationToken);
        var freePlanId = await GetFreePlanIdAsync(cancellationToken);
        var planId = sub?.PlanId ?? freePlanId;
        return await ResolveFeatureAsync(planId, FeatureOverrideTargetType.User, userId, featureCode, cancellationToken, planId == freePlanId ? null : freePlanId);
    }

    private async Task<ResolvedFeature> ResolveClubFeatureAsync(Guid clubId, string featureCode, CancellationToken cancellationToken)
    {
        if (_premiumOptions.TestPremiumAccessEnabled)
        {
            return ResolveTestPremiumFeature(featureCode);
        }

        var sub = await _subscriptionService.GetActiveClubSubscriptionAsync(clubId, cancellationToken);
        if (sub is null)
        {
            var ownerUserId = await _clubs.Query().AsNoTracking()
                .Where(x => x.Id == clubId)
                .Select(x => (Guid?)x.OwnerUserId)
                .FirstOrDefaultAsync(cancellationToken);
            if (ownerUserId.HasValue)
            {
                var ownerSub = await _subscriptionService.GetActiveUserSubscriptionAsync(ownerUserId.Value, cancellationToken);
                if (ownerSub is not null)
                {
                    sub = new ClubSubscription { ClubId = clubId, PlanId = ownerSub.PlanId, Plan = ownerSub.Plan };
                }
            }
        }

        var freePlanId = await GetFreePlanIdAsync(cancellationToken);
        var planId = sub?.PlanId ?? freePlanId;
        return await ResolveFeatureAsync(planId, FeatureOverrideTargetType.Club, clubId, featureCode, cancellationToken, planId == freePlanId ? null : freePlanId);
    }

    private async Task<ResolvedFeature> ResolveFeatureAsync(Guid planId, FeatureOverrideTargetType targetType, Guid targetId, string featureCode, CancellationToken cancellationToken, Guid? fallbackPlanId = null)
    {
        var planFeature = await _planFeatures.Query().AsNoTracking()
            .FirstOrDefaultAsync(x => x.PlanId == planId && x.FeatureCode == featureCode, cancellationToken);

        if (planFeature is null && fallbackPlanId.HasValue)
        {
            planFeature = await _planFeatures.Query().AsNoTracking()
                .FirstOrDefaultAsync(x => x.PlanId == fallbackPlanId.Value && x.FeatureCode == featureCode, cancellationToken);
        }

        var resolved = planFeature is null
            ? new ResolvedFeature(false, null, LimitPeriod.None)
            : new ResolvedFeature(planFeature.IsEnabled, planFeature.LimitValue, planFeature.LimitPeriod);

        var now = _dateTimeProvider.UtcNow;
        var featureOverride = await _overrides.Query().AsNoTracking()
            .Where(x => x.TargetType == targetType && x.TargetId == targetId && x.FeatureCode == featureCode)
            .OrderByDescending(x => x.CreatedAt)
            .FirstOrDefaultAsync(cancellationToken);

        if (featureOverride is not null &&
            (!featureOverride.StartsAt.HasValue || featureOverride.StartsAt <= now) &&
            (!featureOverride.EndsAt.HasValue || featureOverride.EndsAt > now))
        {
            if (featureOverride.IsEnabled.HasValue) resolved = resolved with { IsEnabled = featureOverride.IsEnabled.Value };
            if (featureOverride.LimitValue.HasValue) resolved = resolved with { LimitValue = featureOverride.LimitValue };
            if (featureOverride.LimitPeriod.HasValue) resolved = resolved with { LimitPeriod = featureOverride.LimitPeriod.Value };
        }

        return resolved;
    }

    private async Task<Guid> GetFreePlanIdAsync(CancellationToken cancellationToken)
        => (await _plans.Query().AsNoTracking().FirstAsync(x => x.Code == PremiumPlanCodes.Free, cancellationToken)).Id;

    private static bool IsUsageTrackedFeature(string featureCode) =>
        featureCode.EndsWith(".monthly_limit", StringComparison.OrdinalIgnoreCase) ||
        featureCode == PremiumFeatureCodes.AiMonthlyCredits;

    private static ResolvedFeature ResolveTestPremiumFeature(string featureCode)
    {
        var limitPeriod = IsUsageTrackedFeature(featureCode) ? LimitPeriod.Monthly : LimitPeriod.None;
        var limit = featureCode switch
        {
            PremiumFeatureCodes.EventCreateMonthlyLimit => 1000,
            PremiumFeatureCodes.EventBulkInviteMonthlyLimit => 1000,
            PremiumFeatureCodes.EventBulkAnnouncementMonthlyLimit => 1000,
            PremiumFeatureCodes.EventMaxParticipants => 1000,
            PremiumFeatureCodes.ClubMaxMembers => 1000,
            PremiumFeatureCodes.AiMonthlyCredits => 1000,
            PremiumFeatureCodes.PostMonthlyLimit => 1000,
            PremiumFeatureCodes.StoryMonthlyLimit => 1000,
            _ => (int?)null
        };
        return new ResolvedFeature(true, limit, limitPeriod);
    }

    private static string? GetRequiredPlanForFeature(string featureCode)
    {
        return PremiumPlanCodes.Plus;
    }

    private static string GetPaywallTitle(string featureCode) => featureCode switch
    {
        PremiumFeatureCodes.EventQrCheckin => "QR check-in Premium'da",
        PremiumFeatureCodes.EventWaitlist => "Waitlist Premium'da",
        PremiumFeatureCodes.EventAdvancedStats => "Gelismis istatistikler Premium'da",
        PremiumFeatureCodes.EventParticipantExport => "Katilimci export Premium'da",
        PremiumFeatureCodes.EventCreateMonthlyLimit => "Aylik etkinlik limiti doldu",
        PremiumFeatureCodes.EventMaxParticipants => "Katilimci kapasitesi limiti",
        PremiumFeatureCodes.EventMapRoute => "Harita ve rota etkinligi premium'da",
        PremiumFeatureCodes.ClubCreate => "Kulup olusturma Premium'da",
        PremiumFeatureCodes.AiEventAssistant => "AI asistan Premium'da",
        PremiumFeatureCodes.PostMonthlyLimit => "Aylik gonderi limiti doldu",
        PremiumFeatureCodes.StoryMonthlyLimit => "Aylik hikaye limiti doldu",
        _ => "Premium ozellik gerekli"
    };

    private static string GetPaywallDescription(string featureCode) => featureCode switch
    {
        PremiumFeatureCodes.EventQrCheckin => "Katilimcilarini hizlica dogrula, check-in oranlarini takip et ve etkinligini daha profesyonel yonet.",
        PremiumFeatureCodes.EventCreateMonthlyLimit => "Bu ayki ucretsiz etkinlik olusturma limitine ulastin. VibeUp Premium ile daha fazla etkinlik olusturabilirsin.",
        PremiumFeatureCodes.EventMaxParticipants => "VibeUp Premium ile daha yuksek katilimci kapasitesi acilir.",
        PremiumFeatureCodes.EventMapRoute => "Baslangic-bitis rotasi, dinlenme noktalari, canli takip ve grup surus/yuruyus ozellikleri VibeUp Premium ile acilir.",
        PremiumFeatureCodes.ClubCreate => "Kulup olusturma sadece VibeUp Premium uyelerine aciktir.",
        _ => "Bu ozellige erismek icin premium plana gecmen gerekiyor."
    };
}
