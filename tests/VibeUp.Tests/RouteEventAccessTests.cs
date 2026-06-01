using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class RouteEventAccessTests
{
    [Fact]
    public async Task GetRouteEventAccess_ClubMember_AllowsMapRoute()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var userId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(userId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var user = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        user.Id = userId;
        TestInfrastructure.SeedPlan(dbContext, "free", null);
        var club = new Club
        {
            Id = Guid.NewGuid(),
            OwnerUserId = Guid.NewGuid(),
            Name = "Test Club",
            Slug = "test-club",
            Visibility = ClubVisibility.Public,
            CreatedAt = utcNow
        };
        dbContext.Clubs.Add(club);
        dbContext.ClubMembers.Add(new ClubMember
        {
            Id = Guid.NewGuid(),
            ClubId = club.Id,
            UserId = userId,
            Role = ClubMemberRole.Member,
            JoinedAt = utcNow,
            CreatedAt = utcNow
        });
        await dbContext.SaveChangesAsync();

        var entitlement = TestInfrastructure.CreateEntitlementService(dbContext, utcNow);
        var access = await entitlement.GetRouteEventAccessAsync(userId);

        Assert.True(access.CanCreateMapRoute);
        Assert.True(access.IsClubMember);
        Assert.Equal("club_member", access.AccessSource);
    }

    [Fact]
    public async Task CreateEvent_WithMotorDetails_WithoutAccess_ThrowsPremiumException()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var userId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(userId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var user = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        user.Id = userId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        await dbContext.SaveChangesAsync();

        var eventService = TestInfrastructure.CreateEventService(
            dbContext,
            currentUser,
            utcNow,
            entitlement: new DenyMapRouteEntitlementService());

        await Assert.ThrowsAsync<PremiumException>(() => eventService.CreateAsync(new CreateEventRequest
        {
            CategoryId = category.Id,
            Title = "Test Ride",
            Description = "Desc",
            City = "Istanbul",
            District = "Kadikoy",
            LocationName = "Start",
            Latitude = 41m,
            Longitude = 29m,
            StartDate = utcNow.AddDays(1),
            EndDate = utcNow.AddDays(1).AddHours(2),
            MaxParticipants = 10,
            PricePerPerson = 0,
            RequiresApproval = false,
            Level = nameof(EventLevel.Intermediate),
            MotorRideDetails = TestInfrastructure.SampleMotorRideDetailRequest()
        }));
    }

    [Fact]
    public async Task PlusRoutePlan_InheritsFreeEventCreateEntitlements()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var userId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(userId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var user = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        user.Id = userId;
        var free = TestInfrastructure.SeedPlan(dbContext, PremiumPlanCodes.Free, null);
        var plus = TestInfrastructure.SeedPlan(dbContext, PremiumPlanCodes.Plus, 99m);

        dbContext.PlanFeatures.AddRange(
            Feature(free.Id, PremiumFeatureCodes.EventCreate, true),
            Feature(free.Id, PremiumFeatureCodes.EventCreateMonthlyLimit, true, 3, LimitPeriod.Monthly),
            Feature(free.Id, PremiumFeatureCodes.EventMaxParticipants, true, 20),
            Feature(free.Id, PremiumFeatureCodes.EventMapRoute, false),
            Feature(plus.Id, PremiumFeatureCodes.EventMapRoute, true));

        var subscription = new UserSubscription
        {
            Id = Guid.NewGuid(),
            UserId = userId,
            PlanId = plus.Id,
            Plan = plus,
            Status = SubscriptionStatus.Active,
            StartedAt = utcNow,
            CreatedAt = utcNow
        };
        var subscriptionService = new RecordingSubscriptionService { ActiveUserSubscription = subscription };
        await dbContext.SaveChangesAsync();

        var entitlement = TestInfrastructure.CreateEntitlementService(dbContext, utcNow, subscriptionService);

        await entitlement.EnsureCanUseFeatureAsync(userId, PremiumFeatureCodes.EventCreate);
        await entitlement.EnsureUsageAvailableAsync(userId, PremiumFeatureCodes.EventCreateMonthlyLimit, 1);
        await entitlement.EnsureCanCreateMapRouteEventAsync(userId);

        Assert.True(await entitlement.CanUseFeatureAsync(userId, PremiumFeatureCodes.EventCreate));
        Assert.True(await entitlement.CanCreateMapRouteEventAsync(userId));
        Assert.Equal(20, await entitlement.GetFeatureLimitAsync(userId, PremiumFeatureCodes.EventMaxParticipants));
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
