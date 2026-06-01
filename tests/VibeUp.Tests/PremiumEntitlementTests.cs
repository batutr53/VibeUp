using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class PremiumEntitlementTests
{
    [Fact]
    public async Task ClubCreate_FreeUser_RequiresPremium()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var userId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(userId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);
        var free = TestInfrastructure.SeedPlan(dbContext, PremiumPlanCodes.Free, null);
        dbContext.PlanFeatures.Add(Feature(free.Id, PremiumFeatureCodes.ClubCreate, false));
        await dbContext.SaveChangesAsync();

        var entitlement = TestInfrastructure.CreateEntitlementService(dbContext, utcNow);

        Assert.False(await entitlement.CanUseFeatureAsync(userId, PremiumFeatureCodes.ClubCreate));
        await Assert.ThrowsAsync<PremiumException>(() => entitlement.EnsureCanUseFeatureAsync(userId, PremiumFeatureCodes.ClubCreate));
    }

    [Fact]
    public async Task ClubCreate_PremiumUser_AllowsCreate()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var userId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(userId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);
        var free = TestInfrastructure.SeedPlan(dbContext, PremiumPlanCodes.Free, null);
        var premium = TestInfrastructure.SeedPlan(dbContext, PremiumPlanCodes.Plus, 199m);
        dbContext.PlanFeatures.AddRange(
            Feature(free.Id, PremiumFeatureCodes.ClubCreate, false),
            Feature(premium.Id, PremiumFeatureCodes.ClubCreate, true));

        var subscriptionService = new RecordingSubscriptionService
        {
            ActiveUserSubscription = new UserSubscription
            {
                Id = Guid.NewGuid(),
                UserId = userId,
                PlanId = premium.Id,
                Plan = premium,
                Status = SubscriptionStatus.Active,
                StartedAt = utcNow,
                CreatedAt = utcNow
            }
        };
        await dbContext.SaveChangesAsync();

        var entitlement = TestInfrastructure.CreateEntitlementService(dbContext, utcNow, subscriptionService);

        Assert.True(await entitlement.CanUseFeatureAsync(userId, PremiumFeatureCodes.ClubCreate));
        await entitlement.EnsureCanUseFeatureAsync(userId, PremiumFeatureCodes.ClubCreate);
    }

    [Fact]
    public async Task ClubEntitlements_InheritOwnerPremiumPlan()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var ownerId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(ownerId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);
        var free = TestInfrastructure.SeedPlan(dbContext, PremiumPlanCodes.Free, null);
        var premium = TestInfrastructure.SeedPlan(dbContext, PremiumPlanCodes.Plus, 199m);
        dbContext.PlanFeatures.AddRange(
            Feature(free.Id, PremiumFeatureCodes.ClubBulkAnnouncement, false),
            Feature(premium.Id, PremiumFeatureCodes.ClubBulkAnnouncement, true, 100, LimitPeriod.Monthly));
        var club = new Club
        {
            Id = Guid.NewGuid(),
            OwnerUserId = ownerId,
            Name = "Premium Club",
            Slug = "premium-club",
            Visibility = ClubVisibility.Public,
            CreatedAt = utcNow
        };
        dbContext.Clubs.Add(club);

        var subscriptionService = new RecordingSubscriptionService
        {
            ActiveUserSubscription = new UserSubscription
            {
                Id = Guid.NewGuid(),
                UserId = ownerId,
                PlanId = premium.Id,
                Plan = premium,
                Status = SubscriptionStatus.Active,
                StartedAt = utcNow,
                CreatedAt = utcNow
            }
        };
        await dbContext.SaveChangesAsync();

        var entitlement = TestInfrastructure.CreateEntitlementService(dbContext, utcNow, subscriptionService);

        Assert.True(await entitlement.CanUseClubFeatureAsync(club.Id, PremiumFeatureCodes.ClubBulkAnnouncement));
        Assert.Equal(PremiumPlanCodes.Plus, await entitlement.GetCurrentClubPlanCodeAsync(club.Id));
    }

    private static PlanFeature Feature(Guid planId, string featureCode, bool isEnabled, int? limitValue = null, LimitPeriod limitPeriod = LimitPeriod.None)
        => new()
        {
            Id = Guid.NewGuid(),
            PlanId = planId,
            FeatureCode = featureCode,
            IsEnabled = isEnabled,
            LimitValue = limitValue,
            LimitPeriod = limitPeriod,
            CreatedAt = DateTime.UtcNow
        };
}
