using VibeUp.Application.Services;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class EventReminderTests
{
    [Fact]
    public async Task SendDueRemindersAsync_SendsOnceForApprovedParticipant()
    {
        var utcNow = new DateTime(2026, 6, 2, 8, 0, 0, DateTimeKind.Utc);
        var currentUser = new MutableTestCurrentUserService(Guid.NewGuid(), nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);
        var organizer = TestInfrastructure.SeedUser(dbContext);
        var participant = TestInfrastructure.SeedUser(dbContext);
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category);
        evt.StartDate = utcNow.AddHours(23);
        dbContext.EventParticipants.Add(new EventParticipant
        {
            EventId = evt.Id,
            UserId = participant.Id,
            Status = EventParticipantStatus.Approved,
            JoinedAt = utcNow
        });
        await dbContext.SaveChangesAsync();
        var service = new EventReminderService(
            TestInfrastructure.Repo<Event>(dbContext),
            TestInfrastructure.Repo<EventParticipant>(dbContext),
            TestInfrastructure.Repo<Notification>(dbContext),
            dbContext,
            new NoopNotificationSender(),
            new TestDateTimeProvider(utcNow));

        Assert.Equal(1, await service.SendDueRemindersAsync());
        Assert.Equal(0, await service.SendDueRemindersAsync());
        Assert.Single(dbContext.Notifications);
        Assert.NotNull(dbContext.Events.Single().Reminder24HoursSentAt);
    }
}
