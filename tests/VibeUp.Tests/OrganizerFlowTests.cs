using Microsoft.EntityFrameworkCore;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class OrganizerFlowTests
{
    [Fact]
    public async Task JoinApproveAndQrCheckIn_UpdatesParticipantAndAdvancedStats()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var organizer = Guid.NewGuid();
        var participant = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(participant, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var organizerUser = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        organizerUser.Id = organizer;
        var participantUser = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        participantUser.Id = participant;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizerUser, category, requiresApproval: true);
        await dbContext.SaveChangesAsync();

        var eventService = TestInfrastructure.CreateEventService(dbContext, currentUser, utcNow);
        var organizerPremium = TestInfrastructure.CreateOrganizerPremiumService(dbContext, currentUser, utcNow);

        var joinResponse = await eventService.JoinAsync(evt.Id);
        Assert.Equal(EventParticipantStatus.Pending.ToString(), joinResponse.Status);

        currentUser.SetUser(organizer, nameof(UserRole.User));
        var approved = await eventService.ApproveParticipantAsync(evt.Id, joinResponse.Id);
        Assert.Equal(EventParticipantStatus.Approved.ToString(), approved.Status);

        var checkInResult = await organizerPremium.PerformQrCheckInAsync(evt.Id, participant);
        Assert.NotNull(checkInResult);

        var participantRow = await dbContext.EventParticipants.SingleAsync(x => x.EventId == evt.Id && x.UserId == participant);
        Assert.NotNull(participantRow.CheckedInAt);

        var stats = await organizerPremium.GetAdvancedStatsAsync(evt.Id);
        var statsJson = System.Text.Json.JsonSerializer.Serialize(stats);
        Assert.Contains("\"checkedIn\":1", statsJson);
        Assert.Contains("\"checkInRate\":100", statsJson);
    }

    [Fact]
    public async Task QrCheckIn_IsIdempotent()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var organizerId = Guid.NewGuid();
        var participantId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(organizerId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var organizer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        organizer.Id = organizerId;
        var participant = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        participant.Id = participantId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category, requiresApproval: false);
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
        evt.CurrentParticipants = 1;
        await dbContext.SaveChangesAsync();

        var organizerPremium = TestInfrastructure.CreateOrganizerPremiumService(dbContext, currentUser, utcNow);
        await organizerPremium.PerformQrCheckInAsync(evt.Id, participantId);
        await organizerPremium.PerformQrCheckInAsync(evt.Id, participantId);

        var rows = await dbContext.EventParticipants.Where(x => x.EventId == evt.Id && x.UserId == participantId).ToListAsync();
        Assert.Single(rows);
        Assert.NotNull(rows[0].CheckedInAt);
    }
}
