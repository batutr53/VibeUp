using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class MotorRideFlowTests
{
    [Fact]
    public async Task CreateMotorDetail_PersistsRestStopsAndRoute()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var organizerId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(organizerId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var organizer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        organizer.Id = organizerId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category);
        await dbContext.SaveChangesAsync();

        var service = TestInfrastructure.CreateMotorRideService(dbContext, currentUser, utcNow);
        await service.CreateDetailAsync(evt.Id, TestInfrastructure.SampleMotorRideDetailRequest());

        var detail = await service.GetDetailAsync(evt.Id);
        Assert.Equal(evt.Id, detail.EventId);
        Assert.Equal(50m, detail.TotalDistanceKm);
        Assert.Single(detail.RestStops);
        Assert.Equal("Mola 1", detail.RestStops.First().Name);
        Assert.Equal(MotorRideSessionStatus.Scheduled.ToString(), detail.SessionStatus);
    }

    [Fact]
    public async Task JoinProfile_RequiresApprovedParticipant()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var organizerId = Guid.NewGuid();
        var riderId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(riderId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var organizer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        organizer.Id = organizerId;
        var rider = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        rider.Id = riderId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category);
        await dbContext.SaveChangesAsync();

        var service = TestInfrastructure.CreateMotorRideService(dbContext, currentUser, utcNow);
        currentUser.SetUser(organizerId, nameof(UserRole.User));
        await service.CreateDetailAsync(evt.Id, TestInfrastructure.SampleMotorRideDetailRequest());

        currentUser.SetUser(riderId, nameof(UserRole.User));
        dbContext.EventParticipants.Add(new EventParticipant
        {
            Id = Guid.NewGuid(),
            EventId = evt.Id,
            UserId = riderId,
            Status = EventParticipantStatus.Approved,
            JoinedAt = utcNow,
            ApprovedAt = utcNow,
            CreatedAt = utcNow
        });
        await dbContext.SaveChangesAsync();

        var profile = await service.JoinWithProfileAsync(evt.Id, TestInfrastructure.SampleJoinMotorRideRequest());
        Assert.Equal(riderId, profile.UserId);
        Assert.Equal("Honda", profile.MotorcycleBrand);
    }

    [Fact]
    public async Task JoinProfile_CreatesMissingOrganizerParticipantForExistingEvent()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var organizerId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(organizerId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var organizer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        organizer.Id = organizerId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category);
        await dbContext.SaveChangesAsync();

        var service = TestInfrastructure.CreateMotorRideService(dbContext, currentUser, utcNow);
        await service.CreateDetailAsync(evt.Id, TestInfrastructure.SampleMotorRideDetailRequest());

        var profile = await service.JoinWithProfileAsync(evt.Id, TestInfrastructure.SampleJoinMotorRideRequest());

        Assert.Equal(organizerId, profile.UserId);
        Assert.Contains(dbContext.EventParticipants, x =>
            x.EventId == evt.Id &&
            x.UserId == organizerId &&
            x.Status == EventParticipantStatus.Approved);
    }

    [Fact]
    public async Task StartRide_RequiresMinimumApprovedRiders()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveMotorRideFixtureAsync(utcNow, riderCount: 1, minGroupSizeToStart: 1);

        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartRideAsync(fixture.EventId);

        var detail = await dbContextDetailAsync(fixture.DbContext, fixture.EventId);
        Assert.Equal(MotorRideSessionStatus.InProgress, detail.SessionStatus);
        Assert.NotNull(detail.SessionStartedAt);
    }

    [Fact]
    public async Task GeofenceEndReached_CompletesRideWhenAllRidersFinish()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var gamification = new RecordingGamificationEventHandler();
        var fixture = await SeedActiveMotorRideFixtureAsync(utcNow, riderCount: 2, minGroupSizeToStart: 2, gamification);

        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartRideAsync(fixture.EventId);

        foreach (var riderId in fixture.RiderIds)
        {
            fixture.CurrentUser.SetUser(riderId, nameof(UserRole.User));
            await fixture.Service.RecordGeofenceEventAsync(fixture.EventId, new MotorRideGeofenceEventRequest
            {
                EventType = "EndReached",
                Latitude = 41.1m,
                Longitude = 29.1m
            });
        }

        var detail = await dbContextDetailAsync(fixture.DbContext, fixture.EventId);
        Assert.Equal(MotorRideSessionStatus.Completed, detail.SessionStatus);
        Assert.NotNull(detail.SessionCompletedAt);
        Assert.Equal(2, gamification.MotorRideCompletions.Count);
        Assert.Equal(1, await fixture.DbContext.UserRideBonds.CountAsync(x => x.EventId == fixture.EventId));
    }

    [Fact]
    public async Task OrganizerForceComplete_CompletesWithoutAllRidersReachingEnd()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var gamification = new RecordingGamificationEventHandler();
        var fixture = await SeedActiveMotorRideFixtureAsync(utcNow, riderCount: 2, minGroupSizeToStart: 2, gamification);

        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartRideAsync(fixture.EventId);

        fixture.CurrentUser.SetUser(fixture.RiderIds[0], nameof(UserRole.User));
        await fixture.Service.RecordGeofenceEventAsync(fixture.EventId, new MotorRideGeofenceEventRequest
        {
            EventType = "EndReached",
            Latitude = 41.1m,
            Longitude = 29.1m
        });

        var partialDetail = await dbContextDetailAsync(fixture.DbContext, fixture.EventId);
        Assert.Equal(MotorRideSessionStatus.InProgress, partialDetail.SessionStatus);

        fixture.CurrentUser.SetUser(fixture.OrganizerId, nameof(UserRole.User));
        await fixture.Service.CompleteRideAsync(fixture.EventId, force: true);

        var detail = await dbContextDetailAsync(fixture.DbContext, fixture.EventId);
        Assert.Equal(MotorRideSessionStatus.Completed, detail.SessionStatus);
        Assert.Equal(2, gamification.MotorRideCompletions.Count);
    }

    [Fact]
    public async Task CompleteRide_WithoutForce_ThrowsWhenNotAllRidersFinished()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveMotorRideFixtureAsync(utcNow, riderCount: 2, minGroupSizeToStart: 2);

        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartRideAsync(fixture.EventId);

        fixture.CurrentUser.SetUser(fixture.OrganizerId, nameof(UserRole.User));
        await Assert.ThrowsAsync<BusinessException>(() => fixture.Service.CompleteRideAsync(fixture.EventId));
    }

    [Fact]
    public async Task StartBriefing_MovesSessionToBriefing()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveMotorRideFixtureAsync(utcNow, riderCount: 1, minGroupSizeToStart: 1);
        await fixture.Service.StartBriefingAsync(fixture.EventId);
        var detail = await fixture.Service.GetDetailAsync(fixture.EventId);
        Assert.Equal(MotorRideSessionStatus.Briefing.ToString(), detail.SessionStatus);
    }

    [Fact]
    public async Task CancelRide_SetsCancelledStatus()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveMotorRideFixtureAsync(utcNow, riderCount: 1, minGroupSizeToStart: 1);
        await fixture.Service.CancelRideAsync(fixture.EventId);
        var detail = await fixture.Service.GetDetailAsync(fixture.EventId);
        Assert.Equal(MotorRideSessionStatus.Cancelled.ToString(), detail.SessionStatus);
    }

    [Fact]
    public async Task RecordLocationPing_StoresPingAndUpdatesProfile()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveMotorRideFixtureAsync(utcNow, riderCount: 1, minGroupSizeToStart: 1);
        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartRideAsync(fixture.EventId);

        fixture.CurrentUser.SetUser(fixture.RiderIds[0], nameof(UserRole.User));
        await fixture.Service.RecordLocationPingAsync(fixture.EventId, new MotorRideLocationPingRequest
        {
            Latitude = 41.05m,
            Longitude = 29.05m,
            SpeedKmh = 60m
        });

        var pings = await fixture.Service.GetLocationPingsAsync(fixture.EventId);
        Assert.Single(pings);
        Assert.Equal(fixture.RiderIds[0], pings.First().UserId);
    }

    [Fact]
    public async Task GetGeofenceEvents_ReturnsRecordedEvents()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveMotorRideFixtureAsync(utcNow, riderCount: 1, minGroupSizeToStart: 1);
        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartRideAsync(fixture.EventId);

        var detail = await fixture.Service.GetDetailAsync(fixture.EventId);
        var stopId = detail.RestStops.First().Id;
        fixture.CurrentUser.SetUser(fixture.RiderIds[0], nameof(UserRole.User));
        await fixture.Service.RecordGeofenceEventAsync(fixture.EventId, new MotorRideGeofenceEventRequest
        {
            EventType = "RestStopEnter",
            RestStopId = stopId,
            Latitude = detail.RestStops.First().Latitude,
            Longitude = detail.RestStops.First().Longitude
        });

        var events = await fixture.Service.GetGeofenceEventsAsync(fixture.EventId);
        Assert.Contains(events, x => x.EventType == "RestStopEnter");
    }

    private static async Task<EventMotorRideDetail> dbContextDetailAsync(VibeUp.Persistence.VibeUpDbContext dbContext, Guid eventId)
        => await dbContext.EventMotorRideDetails.SingleAsync(x => x.EventId == eventId);

    private static async Task<MotorRideFixture> SeedActiveMotorRideFixtureAsync(
        DateTime utcNow,
        int riderCount,
        int minGroupSizeToStart,
        RecordingGamificationEventHandler? gamification = null)
    {
        var organizerId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(organizerId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var organizer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        organizer.Id = organizerId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category);
        var riderIds = new List<Guid>();

        for (var i = 0; i < riderCount; i++)
        {
            var riderId = Guid.NewGuid();
            var rider = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
            rider.Id = riderId;
            riderIds.Add(riderId);

            var participant = new EventParticipant
            {
                Id = Guid.NewGuid(),
                EventId = evt.Id,
                UserId = riderId,
                Status = EventParticipantStatus.Approved,
                JoinedAt = utcNow,
                ApprovedAt = utcNow,
                CreatedAt = utcNow
            };
            dbContext.EventParticipants.Add(participant);
            dbContext.EventMotorRideParticipantProfiles.Add(new EventMotorRideParticipantProfile
            {
                Id = Guid.NewGuid(),
                EventParticipantId = participant.Id,
                MotorcycleBrand = "Honda",
                MotorcycleModel = "CBR",
                EngineCc = 600,
                BikeType = "Sport",
                GearConfirmed = true,
                BriefingAcknowledged = true,
                CreatedAt = utcNow
            });
        }

        evt.CurrentParticipants = riderCount;
        await dbContext.SaveChangesAsync();

        var service = TestInfrastructure.CreateMotorRideService(dbContext, currentUser, utcNow, gamification);
        await service.CreateDetailAsync(evt.Id, TestInfrastructure.SampleMotorRideDetailRequest(minGroupSizeToStart));

        return new MotorRideFixture(dbContext, currentUser, service, evt.Id, organizerId, riderIds);
    }

    private sealed record MotorRideFixture(
        VibeUp.Persistence.VibeUpDbContext DbContext,
        MutableTestCurrentUserService CurrentUser,
        Application.Services.MotorRideService Service,
        Guid EventId,
        Guid OrganizerId,
        IReadOnlyList<Guid> RiderIds);
}
