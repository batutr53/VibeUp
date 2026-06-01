using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Services;
using VibeUp.Application.Validators;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class AdminMotorRideTests
{
    [Fact]
    public async Task GetMotorRideStats_CountsSessionStatuses()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var adminId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(adminId, nameof(UserRole.Admin));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);
        var organizer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category);
        await dbContext.SaveChangesAsync();

        var motorService = TestInfrastructure.CreateMotorRideService(dbContext, currentUser, utcNow);
        currentUser.SetUser(organizer.Id, nameof(UserRole.User));
        await motorService.CreateDetailAsync(evt.Id, TestInfrastructure.SampleMotorRideDetailRequest());

        currentUser.SetUser(adminId, nameof(UserRole.Admin));
        var adminService = CreateAdminService(dbContext, currentUser);
        var stats = await adminService.GetMotorRideStatsAsync();

        Assert.Equal(1, stats.TotalMotorEvents);
        Assert.Equal(0, stats.ActiveRides);
        Assert.Equal(1, stats.ScheduledRides);
    }

    [Fact]
    public async Task AdminCancelMotorRide_SetsCancelledStatus()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var adminId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(adminId, nameof(UserRole.Admin));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);
        var organizer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category);
        await dbContext.SaveChangesAsync();

        var motorService = TestInfrastructure.CreateMotorRideService(dbContext, currentUser, utcNow);
        currentUser.SetUser(organizer.Id, nameof(UserRole.User));
        await motorService.CreateDetailAsync(evt.Id, TestInfrastructure.SampleMotorRideDetailRequest());

        currentUser.SetUser(adminId, nameof(UserRole.Admin));
        var adminService = CreateAdminService(dbContext, currentUser);
        await adminService.AdminCancelMotorRideAsync(evt.Id);

        var detail = await motorService.GetDetailAsync(evt.Id);
        Assert.Equal(MotorRideSessionStatus.Cancelled.ToString(), detail.SessionStatus);
    }

    [Fact]
    public async Task GetMotorRides_FiltersActiveSessions()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var adminId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(adminId, nameof(UserRole.Admin));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);
        var organizer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category);
        await dbContext.SaveChangesAsync();

        var motorService = TestInfrastructure.CreateMotorRideService(dbContext, currentUser, utcNow);
        currentUser.SetUser(organizer.Id, nameof(UserRole.User));
        await motorService.CreateDetailAsync(evt.Id, TestInfrastructure.SampleMotorRideDetailRequest(minGroupSizeToStart: 1));
        await motorService.StartBriefingAsync(evt.Id);

        currentUser.SetUser(adminId, nameof(UserRole.Admin));
        var adminService = CreateAdminService(dbContext, currentUser);
        var active = await adminService.GetMotorRidesAsync(1, 20, "Active");
        var scheduled = await adminService.GetMotorRidesAsync(1, 20, "Scheduled");

        Assert.Equal(1, active.TotalCount);
        Assert.Equal(0, scheduled.TotalCount);
    }

    private static AdminService CreateAdminService(VibeUp.Persistence.VibeUpDbContext dbContext, MutableTestCurrentUserService currentUser)
        => new(
            TestInfrastructure.Repo<VibeUp.Domain.Entities.User>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.Event>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.Venue>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.Reservation>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.EventParticipant>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.VenueSlot>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.Notification>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.Post>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.PostComment>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.ChatMessage>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.Club>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.Review>(dbContext),
            TestInfrastructure.Repo<VibeUp.Domain.Entities.AdminAuditLog>(dbContext),
            new AdminReviewsTestsUnitOfWork(dbContext),
            currentUser,
            new NoopNotificationSender(),
            new RejectVenueRequestValidator(),
            TestInfrastructure.CreateMotorRideService(dbContext, currentUser, DateTime.UtcNow),
            TestInfrastructure.CreateFootActivityService(dbContext, currentUser, DateTime.UtcNow));

    private sealed class AdminReviewsTestsUnitOfWork(VibeUp.Persistence.VibeUpDbContext dbContext) : VibeUp.Application.Abstractions.IUnitOfWork
    {
        public Task<int> SaveChangesAsync(CancellationToken cancellationToken = default)
            => dbContext.SaveChangesAsync(cancellationToken);
    }
}
