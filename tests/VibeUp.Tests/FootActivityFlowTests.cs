using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class FootActivityFlowTests
{
    [Fact]
    public async Task CreateFootDetail_PersistsRestStopsAndRoute()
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

        var service = TestInfrastructure.CreateFootActivityService(dbContext, currentUser, utcNow);
        await service.CreateDetailAsync(evt.Id, TestInfrastructure.SampleFootActivityDetailRequest());

        var detail = await service.GetDetailAsync(evt.Id);
        Assert.Equal(evt.Id, detail.EventId);
        Assert.Equal(8m, detail.TotalDistanceKm);
        Assert.Equal("Walk", detail.Mode);
        Assert.Single(detail.RestStops);
        Assert.Equal("Dinlenme 1", detail.RestStops.First().Name);
        Assert.Equal(FootActivitySessionStatus.Scheduled.ToString(), detail.SessionStatus);
    }

    [Fact]
    public async Task JoinProfile_RequiresApprovedParticipant()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var organizerId = Guid.NewGuid();
        var participantId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(participantId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var organizer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        organizer.Id = organizerId;
        var participant = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        participant.Id = participantId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category);
        await dbContext.SaveChangesAsync();

        var service = TestInfrastructure.CreateFootActivityService(dbContext, currentUser, utcNow);
        currentUser.SetUser(organizerId, nameof(UserRole.User));
        await service.CreateDetailAsync(evt.Id, TestInfrastructure.SampleFootActivityDetailRequest());

        currentUser.SetUser(participantId, nameof(UserRole.User));
        dbContext.EventParticipants.Add(new EventParticipant
        {
            Id = Guid.NewGuid(),
            EventId = evt.Id,
            UserId = participantId,
            Status = EventParticipantStatus.Approved,
            JoinedAt = utcNow,
            ApprovedAt = utcNow,
            CreatedAt = utcNow
        });
        await dbContext.SaveChangesAsync();

        var profile = await service.JoinWithProfileAsync(evt.Id, TestInfrastructure.SampleJoinFootActivityRequest());
        Assert.Equal(participantId, profile.UserId);
        Assert.Equal("Intermediate", profile.FitnessLevel);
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

        var service = TestInfrastructure.CreateFootActivityService(dbContext, currentUser, utcNow);
        await service.CreateDetailAsync(evt.Id, TestInfrastructure.SampleFootActivityDetailRequest());

        var profile = await service.JoinWithProfileAsync(evt.Id, TestInfrastructure.SampleJoinFootActivityRequest());

        Assert.Equal(organizerId, profile.UserId);
        Assert.Contains(dbContext.EventParticipants, x =>
            x.EventId == evt.Id &&
            x.UserId == organizerId &&
            x.Status == EventParticipantStatus.Approved);
    }

    [Fact]
    public async Task StartActivity_RequiresMinimumApprovedParticipants()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveFootActivityFixtureAsync(utcNow, participantCount: 1, minGroupSizeToStart: 1);

        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartActivityAsync(fixture.EventId);

        var detail = await DbContextDetailAsync(fixture.DbContext, fixture.EventId);
        Assert.Equal(FootActivitySessionStatus.InProgress, detail.SessionStatus);
        Assert.NotNull(detail.SessionStartedAt);
    }

    [Fact]
    public async Task GeofenceEndReached_CompletesActivityWhenAllParticipantsFinish()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var gamification = new RecordingGamificationEventHandler();
        var fixture = await SeedActiveFootActivityFixtureAsync(utcNow, participantCount: 2, minGroupSizeToStart: 2, gamification);

        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartActivityAsync(fixture.EventId);

        foreach (var participantId in fixture.ParticipantIds)
        {
            fixture.CurrentUser.SetUser(participantId, nameof(UserRole.User));
            await fixture.Service.RecordGeofenceEventAsync(fixture.EventId, new FootActivityGeofenceEventRequest
            {
                EventType = "EndReached",
                Latitude = 41.1m,
                Longitude = 29.1m
            });
        }

        var detail = await DbContextDetailAsync(fixture.DbContext, fixture.EventId);
        Assert.Equal(FootActivitySessionStatus.Completed, detail.SessionStatus);
        Assert.NotNull(detail.SessionCompletedAt);
        Assert.Equal(2, gamification.FootActivityCompletions.Count);
        Assert.Equal(1, await fixture.DbContext.UserRideBonds.CountAsync(x => x.EventId == fixture.EventId));
    }

    [Fact]
    public async Task OrganizerForceComplete_CompletesWithoutAllParticipantsReachingEnd()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var gamification = new RecordingGamificationEventHandler();
        var fixture = await SeedActiveFootActivityFixtureAsync(utcNow, participantCount: 2, minGroupSizeToStart: 2, gamification);

        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartActivityAsync(fixture.EventId);

        fixture.CurrentUser.SetUser(fixture.ParticipantIds[0], nameof(UserRole.User));
        await fixture.Service.RecordGeofenceEventAsync(fixture.EventId, new FootActivityGeofenceEventRequest
        {
            EventType = "EndReached",
            Latitude = 41.1m,
            Longitude = 29.1m
        });

        var partialDetail = await DbContextDetailAsync(fixture.DbContext, fixture.EventId);
        Assert.Equal(FootActivitySessionStatus.InProgress, partialDetail.SessionStatus);

        fixture.CurrentUser.SetUser(fixture.OrganizerId, nameof(UserRole.User));
        await fixture.Service.CompleteActivityAsync(fixture.EventId, force: true);

        var detail = await DbContextDetailAsync(fixture.DbContext, fixture.EventId);
        Assert.Equal(FootActivitySessionStatus.Completed, detail.SessionStatus);
        Assert.Equal(2, gamification.FootActivityCompletions.Count);
    }

    [Fact]
    public async Task CompleteActivity_WithoutForce_ThrowsWhenNotAllParticipantsFinished()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveFootActivityFixtureAsync(utcNow, participantCount: 2, minGroupSizeToStart: 2);

        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartActivityAsync(fixture.EventId);

        fixture.CurrentUser.SetUser(fixture.OrganizerId, nameof(UserRole.User));
        await Assert.ThrowsAsync<BusinessException>(() => fixture.Service.CompleteActivityAsync(fixture.EventId));
    }

    [Fact]
    public async Task StartBriefing_MovesSessionToBriefing()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveFootActivityFixtureAsync(utcNow, participantCount: 1, minGroupSizeToStart: 1);
        await fixture.Service.StartBriefingAsync(fixture.EventId);
        var detail = await fixture.Service.GetDetailAsync(fixture.EventId);
        Assert.Equal(FootActivitySessionStatus.Briefing.ToString(), detail.SessionStatus);
    }

    [Fact]
    public async Task CancelActivity_SetsCancelledStatus()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveFootActivityFixtureAsync(utcNow, participantCount: 1, minGroupSizeToStart: 1);
        await fixture.Service.CancelActivityAsync(fixture.EventId);
        var detail = await fixture.Service.GetDetailAsync(fixture.EventId);
        Assert.Equal(FootActivitySessionStatus.Cancelled.ToString(), detail.SessionStatus);
    }

    [Fact]
    public async Task RecordLocationPing_StoresPingAndUpdatesProfile()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveFootActivityFixtureAsync(utcNow, participantCount: 1, minGroupSizeToStart: 1);
        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartActivityAsync(fixture.EventId);

        fixture.CurrentUser.SetUser(fixture.ParticipantIds[0], nameof(UserRole.User));
        await fixture.Service.RecordLocationPingAsync(fixture.EventId, new FootActivityLocationPingRequest
        {
            Latitude = 41.05m,
            Longitude = 29.05m,
            SpeedKmh = 6m
        });

        var pings = await fixture.Service.GetLocationPingsAsync(fixture.EventId);
        Assert.Single(pings);
        Assert.Equal(fixture.ParticipantIds[0], pings.First().UserId);
    }

    [Fact]
    public async Task GetGeofenceEvents_ReturnsRecordedEvents()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var fixture = await SeedActiveFootActivityFixtureAsync(utcNow, participantCount: 1, minGroupSizeToStart: 1);
        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartActivityAsync(fixture.EventId);

        var detail = await fixture.Service.GetDetailAsync(fixture.EventId);
        var stopId = detail.RestStops.First().Id;
        fixture.CurrentUser.SetUser(fixture.ParticipantIds[0], nameof(UserRole.User));
        await fixture.Service.RecordGeofenceEventAsync(fixture.EventId, new FootActivityGeofenceEventRequest
        {
            EventType = "RestStopEnter",
            RestStopId = stopId,
            Latitude = detail.RestStops.First().Latitude,
            Longitude = detail.RestStops.First().Longitude
        });

        var events = await fixture.Service.GetGeofenceEventsAsync(fixture.EventId);
        Assert.Contains(events, x => x.EventType == "RestStopEnter");
    }

    [Fact]
    public async Task RunMode_CompletesWithGamification()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var gamification = new RecordingGamificationEventHandler();
        var fixture = await SeedActiveFootActivityFixtureAsync(
            utcNow,
            participantCount: 1,
            minGroupSizeToStart: 1,
            gamification,
            FootActivityMode.Run);

        await fixture.Service.StartBriefingAsync(fixture.EventId);
        await fixture.Service.StartActivityAsync(fixture.EventId);

        fixture.CurrentUser.SetUser(fixture.ParticipantIds[0], nameof(UserRole.User));
        await fixture.Service.RecordGeofenceEventAsync(fixture.EventId, new FootActivityGeofenceEventRequest
        {
            EventType = "EndReached",
            Latitude = 41.1m,
            Longitude = 29.1m
        });

        Assert.Single(gamification.FootActivityCompletions);
        Assert.Equal(FootActivityMode.Run, gamification.FootActivityCompletions[0].Mode);
    }

    private static async Task<EventFootActivityDetail> DbContextDetailAsync(VibeUp.Persistence.VibeUpDbContext dbContext, Guid eventId)
        => await dbContext.EventFootActivityDetails.SingleAsync(x => x.EventId == eventId);

    private static async Task<FootActivityFixture> SeedActiveFootActivityFixtureAsync(
        DateTime utcNow,
        int participantCount,
        int minGroupSizeToStart,
        RecordingGamificationEventHandler? gamification = null,
        FootActivityMode mode = FootActivityMode.Walk)
    {
        var organizerId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(organizerId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var organizer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        organizer.Id = organizerId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category);
        var participantIds = new List<Guid>();

        for (var i = 0; i < participantCount; i++)
        {
            var participantId = Guid.NewGuid();
            var participant = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
            participant.Id = participantId;
            participantIds.Add(participantId);

            var eventParticipant = new EventParticipant
            {
                Id = Guid.NewGuid(),
                EventId = evt.Id,
                UserId = participantId,
                Status = EventParticipantStatus.Approved,
                JoinedAt = utcNow,
                ApprovedAt = utcNow,
                CreatedAt = utcNow
            };
            dbContext.EventParticipants.Add(eventParticipant);
            dbContext.EventFootActivityParticipantProfiles.Add(new EventFootActivityParticipantProfile
            {
                Id = Guid.NewGuid(),
                EventParticipantId = eventParticipant.Id,
                FitnessLevel = "Intermediate",
                PreferredPace = "Moderate",
                GearConfirmed = true,
                BriefingAcknowledged = true,
                CreatedAt = utcNow
            });
        }

        evt.CurrentParticipants = participantCount;
        await dbContext.SaveChangesAsync();

        var service = TestInfrastructure.CreateFootActivityService(dbContext, currentUser, utcNow, gamification);
        await service.CreateDetailAsync(evt.Id, TestInfrastructure.SampleFootActivityDetailRequest(mode, minGroupSizeToStart));

        return new FootActivityFixture(dbContext, currentUser, service, evt.Id, organizerId, participantIds);
    }

    private sealed record FootActivityFixture(
        VibeUp.Persistence.VibeUpDbContext DbContext,
        MutableTestCurrentUserService CurrentUser,
        Application.Services.FootActivityService Service,
        Guid EventId,
        Guid OrganizerId,
        IReadOnlyList<Guid> ParticipantIds);
}
