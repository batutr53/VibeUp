using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

internal sealed record ResolvedFeature(bool IsEnabled, int? LimitValue, LimitPeriod LimitPeriod);

public sealed class PlanService : ServiceBase, IPlanService
{
    private readonly IRepository<SubscriptionPlan> _plans;
    private readonly IRepository<PlanFeature> _features;

    public PlanService(IRepository<SubscriptionPlan> plans, IRepository<PlanFeature> features)
    {
        _plans = plans;
        _features = features;
    }

    public async Task<IReadOnlyCollection<SubscriptionPlanResponse>> GetPlansAsync(CancellationToken cancellationToken = default)
    {
        var items = await _plans.Query().AsNoTracking().Where(x => x.IsActive).OrderBy(x => x.SortOrder).ToListAsync(cancellationToken);
        return await MapPlansAsync(items, cancellationToken);
    }

    public async Task<IReadOnlyCollection<SubscriptionPlanResponse>> GetPublicPlansAsync(CancellationToken cancellationToken = default)
    {
        var items = await _plans.Query().AsNoTracking().Where(x => x.IsActive && x.IsPublic).OrderBy(x => x.SortOrder).ToListAsync(cancellationToken);
        return await MapPlansAsync(items, cancellationToken);
    }

    public async Task<SubscriptionPlanResponse> GetPlanByCodeAsync(string planCode, CancellationToken cancellationToken = default)
    {
        var plan = await _plans.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Code == planCode && x.IsActive, cancellationToken)
            ?? throw new NotFoundException("Plan bulunamadi.");
        return (await MapPlansAsync(new[] { plan }, cancellationToken)).First();
    }

    public Task SeedDefaultPlansAsync(CancellationToken cancellationToken = default) => Task.CompletedTask;

    private async Task<IReadOnlyCollection<SubscriptionPlanResponse>> MapPlansAsync(IReadOnlyCollection<SubscriptionPlan> plans, CancellationToken cancellationToken)
    {
        var planIds = plans.Select(x => x.Id).ToList();
        var features = await _features.Query().AsNoTracking().Where(x => planIds.Contains(x.PlanId)).ToListAsync(cancellationToken);
        return plans.Select(plan =>
        {
            var planFeatures = features.Where(x => x.PlanId == plan.Id).ToList();
            return new SubscriptionPlanResponse
            {
                Code = plan.Code,
                Name = plan.Name,
                Description = plan.Description,
                PlanType = plan.PlanType.ToString(),
                PriceMonthly = plan.PriceMonthly,
                PriceYearly = plan.PriceYearly,
                Currency = plan.Currency,
                IsPublic = plan.IsPublic,
                HighlightedFeatures = GetHighlights(plan.Code),
                Features = planFeatures.Select(x => new PlanFeatureResponse
                {
                    FeatureCode = x.FeatureCode,
                    IsEnabled = x.IsEnabled,
                    LimitValue = x.LimitValue,
                    LimitPeriod = x.LimitPeriod.ToString()
                }).ToList()
            };
        }).ToList();
    }

    private static IReadOnlyCollection<string> GetHighlights(string code) => code switch
    {
        PremiumPlanCodes.OrganizerPro => new[] { "100 etkinlik/ay", "QR check-in", "Gelismis istatistikler", "250 katilimci" },
        PremiumPlanCodes.ClubPro => new[] { "1000 uye", "Admin rolleri", "Kulup analitigi", "Dogrulanmis rozet" },
        PremiumPlanCodes.Plus => new[] { "Kulup olusturma", "Harita ve rota", "QR check-in", "AI asistan", "1000 kulup uyesi" },
        _ => Array.Empty<string>()
    };
}

public sealed class SubscriptionService : ServiceBase, ISubscriptionService
{
    private readonly IRepository<UserSubscription> _userSubscriptions;
    private readonly IRepository<ClubSubscription> _clubSubscriptions;
    private readonly IRepository<SubscriptionPlan> _plans;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IPremiumNotificationService _premiumNotifications;
    private readonly IRepository<Club> _clubs;

    public SubscriptionService(
        IRepository<UserSubscription> userSubscriptions,
        IRepository<ClubSubscription> clubSubscriptions,
        IRepository<SubscriptionPlan> plans,
        IRepository<Club> clubs,
        IUnitOfWork unitOfWork,
        IDateTimeProvider dateTimeProvider,
        IPremiumNotificationService premiumNotifications)
    {
        _userSubscriptions = userSubscriptions;
        _clubSubscriptions = clubSubscriptions;
        _plans = plans;
        _clubs = clubs;
        _unitOfWork = unitOfWork;
        _dateTimeProvider = dateTimeProvider;
        _premiumNotifications = premiumNotifications;
    }

    public async Task<UserSubscription?> GetActiveUserSubscriptionAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var now = _dateTimeProvider.UtcNow;
        var subs = await _userSubscriptions.Query().Include(x => x.Plan).Where(x => x.UserId == userId).ToListAsync(cancellationToken);
        return subs.FirstOrDefault(x => IsSubscriptionActive(x, now));
    }

    public async Task<ClubSubscription?> GetActiveClubSubscriptionAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        var now = _dateTimeProvider.UtcNow;
        var subs = await _clubSubscriptions.Query().Include(x => x.Plan).Where(x => x.ClubId == clubId).ToListAsync(cancellationToken);
        return subs.FirstOrDefault(x => IsSubscriptionActive(x, now));
    }

    public async Task<CurrentSubscriptionResponse> GetUserSubscriptionSummaryAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var sub = await GetActiveUserSubscriptionAsync(userId, cancellationToken);
        if (sub is null)
        {
            var free = await _plans.Query().AsNoTracking().FirstAsync(x => x.Code == PremiumPlanCodes.Free, cancellationToken);
            return new CurrentSubscriptionResponse { Code = free.Code, Name = free.Name, Status = SubscriptionStatus.Active.ToString(), StartedAt = _dateTimeProvider.UtcNow };
        }

        return MapUserSubscription(sub);
    }

    public async Task<CurrentSubscriptionResponse?> GetClubSubscriptionSummaryAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        var sub = await GetActiveClubSubscriptionAsync(clubId, cancellationToken);
        return sub is null ? null : MapClubSubscription(sub);
    }

    public async Task AssignManualSubscriptionAsync(Guid userId, string planCode, DateTime? startsAt, DateTime? endsAt, CancellationToken cancellationToken = default)
    {
        var plan = await _plans.Query().FirstOrDefaultAsync(x => x.Code == planCode && x.IsActive, cancellationToken)
            ?? throw new BusinessException("Plan bulunamadi.");
        var existing = await _userSubscriptions.Query().Where(x => x.UserId == userId).ToListAsync(cancellationToken);
        foreach (var item in existing.Where(x => IsSubscriptionActive(x, _dateTimeProvider.UtcNow)))
        {
            item.Status = SubscriptionStatus.Cancelled;
            item.CancelledAt = _dateTimeProvider.UtcNow;
            item.EndsAt ??= _dateTimeProvider.UtcNow;
            item.UpdatedAt = _dateTimeProvider.UtcNow;
            _userSubscriptions.Update(item);
        }

        await _userSubscriptions.AddAsync(new UserSubscription
        {
            UserId = userId,
            PlanId = plan.Id,
            Status = SubscriptionStatus.Active,
            StartedAt = startsAt ?? _dateTimeProvider.UtcNow,
            EndsAt = endsAt,
            Provider = PaymentProvider.Manual,
            AutoRenew = false,
            CreatedAt = _dateTimeProvider.UtcNow
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _premiumNotifications.NotifySubscriptionActivatedAsync(userId, plan.Name, cancellationToken);
    }

    public async Task AssignManualClubSubscriptionAsync(Guid clubId, string planCode, DateTime? startsAt, DateTime? endsAt, CancellationToken cancellationToken = default)
    {
        var plan = await _plans.Query().FirstOrDefaultAsync(x => x.Code == planCode && x.IsActive, cancellationToken)
            ?? throw new BusinessException("Plan bulunamadi.");
        var existing = await _clubSubscriptions.Query().Where(x => x.ClubId == clubId).ToListAsync(cancellationToken);
        foreach (var item in existing.Where(x => IsSubscriptionActive(x, _dateTimeProvider.UtcNow)))
        {
            item.Status = SubscriptionStatus.Cancelled;
            item.CancelledAt = _dateTimeProvider.UtcNow;
            item.EndsAt ??= _dateTimeProvider.UtcNow;
            item.UpdatedAt = _dateTimeProvider.UtcNow;
            _clubSubscriptions.Update(item);
        }

        await _clubSubscriptions.AddAsync(new ClubSubscription
        {
            ClubId = clubId,
            PlanId = plan.Id,
            Status = SubscriptionStatus.Active,
            StartedAt = startsAt ?? _dateTimeProvider.UtcNow,
            EndsAt = endsAt,
            Provider = PaymentProvider.Manual,
            AutoRenew = false,
            CreatedAt = _dateTimeProvider.UtcNow
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var club = await _clubs.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == clubId, cancellationToken);
        if (club is not null)
        {
            await _premiumNotifications.NotifySubscriptionActivatedAsync(club.OwnerUserId, plan.Name, cancellationToken);
        }
    }

    public async Task CancelSubscriptionAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var sub = await GetActiveUserSubscriptionAsync(userId, cancellationToken)
            ?? throw new BusinessException("Aktif abonelik bulunamadi.");
        var planName = sub.Plan.Name;
        sub.Status = SubscriptionStatus.Cancelled;
        sub.CancelledAt = _dateTimeProvider.UtcNow;
        sub.EndsAt ??= _dateTimeProvider.UtcNow;
        sub.UpdatedAt = _dateTimeProvider.UtcNow;
        _userSubscriptions.Update(sub);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _premiumNotifications.NotifySubscriptionCancelledAsync(userId, planName, cancellationToken);
    }

    public async Task CancelClubSubscriptionAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        var sub = await GetActiveClubSubscriptionAsync(clubId, cancellationToken)
            ?? throw new BusinessException("Aktif kulup aboneligi bulunamadi.");
        var planName = sub.Plan.Name;
        sub.Status = SubscriptionStatus.Cancelled;
        sub.CancelledAt = _dateTimeProvider.UtcNow;
        sub.EndsAt ??= _dateTimeProvider.UtcNow;
        sub.UpdatedAt = _dateTimeProvider.UtcNow;
        _clubSubscriptions.Update(sub);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var club = await _clubs.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == clubId, cancellationToken);
        if (club is not null)
        {
            await _premiumNotifications.NotifySubscriptionCancelledAsync(club.OwnerUserId, planName, cancellationToken);
        }
    }

    public bool IsSubscriptionActive(UserSubscription subscription) => IsSubscriptionActive(subscription, _dateTimeProvider.UtcNow);

    public bool IsSubscriptionActive(ClubSubscription subscription) => IsSubscriptionActive(subscription, _dateTimeProvider.UtcNow);

    private static bool IsSubscriptionActive(UserSubscription subscription, DateTime now)
    {
        if (subscription.Status is SubscriptionStatus.Suspended or SubscriptionStatus.Expired) return false;
        if (subscription.EndsAt.HasValue && subscription.EndsAt <= now) return false;
        return subscription.Status is SubscriptionStatus.Active or SubscriptionStatus.Trialing
            or SubscriptionStatus.PastDue
            or SubscriptionStatus.Cancelled;
    }

    private static bool IsSubscriptionActive(ClubSubscription subscription, DateTime now)
    {
        if (subscription.Status is SubscriptionStatus.Suspended or SubscriptionStatus.Expired) return false;
        if (subscription.EndsAt.HasValue && subscription.EndsAt <= now) return false;
        return subscription.Status is SubscriptionStatus.Active or SubscriptionStatus.Trialing
            or SubscriptionStatus.PastDue
            or SubscriptionStatus.Cancelled;
    }

    private static CurrentSubscriptionResponse MapUserSubscription(UserSubscription sub) => new()
    {
        Code = sub.Plan.Code,
        Name = sub.Plan.Name,
        Status = sub.Status.ToString(),
        StartedAt = sub.StartedAt,
        EndsAt = sub.EndsAt
    };

    private static CurrentSubscriptionResponse MapClubSubscription(ClubSubscription sub) => new()
    {
        Code = sub.Plan.Code,
        Name = sub.Plan.Name,
        Status = sub.Status.ToString(),
        StartedAt = sub.StartedAt,
        EndsAt = sub.EndsAt
    };
}
