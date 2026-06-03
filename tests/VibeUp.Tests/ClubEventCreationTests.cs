using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class ClubEventCreationTests
{
    [Fact]
    public async Task CreateAsync_ForClub_AllowsModeratorAndRejectsUnrelatedUser()
    {
        var utcNow = DateTime.UtcNow;
        var moderatorId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(moderatorId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);
        var owner = TestInfrastructure.SeedUser(dbContext);
        var moderator = TestInfrastructure.SeedUser(dbContext);
        moderator.Id = moderatorId;
        var unrelated = TestInfrastructure.SeedUser(dbContext);
        var category = TestInfrastructure.SeedCategory(dbContext);
        var club = new Club { OwnerUserId = owner.Id, Name = "Event Club", Slug = "event-club", MemberCount = 2 };
        dbContext.Clubs.Add(club);
        dbContext.ClubMembers.Add(new ClubMember { ClubId = club.Id, UserId = moderatorId, Role = ClubMemberRole.Moderator, CanManageEvents = true, JoinedAt = utcNow });
        await dbContext.SaveChangesAsync();

        var service = TestInfrastructure.CreateEventService(dbContext, currentUser, utcNow);
        var created = await service.CreateAsync(Request(category.Id, club.Id));
        Assert.Equal(club.Id, created.ClubId);
        Assert.Equal(club.Name, created.ClubName);

        currentUser.SetUser(unrelated.Id, nameof(UserRole.User));
        await Assert.ThrowsAsync<ForbiddenException>(() => service.CreateAsync(Request(category.Id, club.Id)));
    }

    [Fact]
    public async Task CreateAsync_WithRepeatWeeks_CreatesWeeklyClubCalendarSeries()
    {
        var utcNow = new DateTime(2026, 6, 2, 8, 0, 0, DateTimeKind.Utc);
        var ownerId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(ownerId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);
        var owner = TestInfrastructure.SeedUser(dbContext);
        owner.Id = ownerId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var club = new Club { OwnerUserId = ownerId, Name = "Recurring Club", Slug = "recurring-club", MemberCount = 1 };
        dbContext.Clubs.Add(club);
        await dbContext.SaveChangesAsync();

        var request = Request(category.Id, club.Id);
        request.RepeatWeeks = 4;
        await TestInfrastructure.CreateEventService(dbContext, currentUser, utcNow).CreateAsync(request);

        var events = dbContext.Events.OrderBy(x => x.StartDate).ToList();
        Assert.Equal(5, events.Count);
        Assert.All(events, x => Assert.NotNull(x.RecurrenceGroupId));
        Assert.Equal(new[] { 0, 1, 2, 3, 4 }, events.Select(x => x.RecurrenceIndex));
        Assert.Equal(7, (events[1].StartDate - events[0].StartDate).TotalDays);
    }

    private static CreateEventRequest Request(Guid categoryId, Guid clubId) => new()
    {
        CategoryId = categoryId,
        ClubId = clubId,
        Title = "Club Event",
        Description = "Club linked event regression test.",
        City = "Istanbul",
        District = "Kadikoy",
        LocationName = "Club Venue",
        StartDate = DateTime.UtcNow.AddDays(2),
        EndDate = DateTime.UtcNow.AddDays(2).AddHours(1),
        MaxParticipants = 10,
        PricePerPerson = 0,
        RequiresApproval = false,
        Level = nameof(EventLevel.Social)
    };
}
