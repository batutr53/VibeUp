using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Services;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using VibeUp.Persistence;

namespace VibeUp.Tests;

public sealed class SocialClubCreationTests
{
    [Fact]
    public async Task CreateClubAsync_WithChatRoom_PersistsRelationalGraphWithoutCircularDependency()
    {
        var ownerId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(ownerId, nameof(UserRole.User));
        await using var connection = new SqliteConnection("Filename=:memory:");
        await connection.OpenAsync();
        await using var dbContext = new VibeUpDbContext(
            new DbContextOptionsBuilder<VibeUpDbContext>()
                .UseSqlite(connection)
                .Options,
            currentUser,
            new TestDateTimeProvider(DateTime.UtcNow));
        await dbContext.Database.EnsureCreatedAsync();

        var owner = TestInfrastructure.SeedUser(dbContext);
        owner.Id = ownerId;
        await dbContext.SaveChangesAsync();

        var service = CreateService(dbContext, currentUser);
        var response = await service.CreateClubAsync(new CreateClubRequest
        {
            Name = "Relational Club",
            Description = "Club creation regression test.",
            CreateChatRoom = true
        });

        var club = await dbContext.Clubs.SingleAsync(x => x.Id == response.Id);
        var room = await dbContext.ChatRooms.SingleAsync(x => x.ClubId == club.Id);
        var member = await dbContext.ClubMembers.SingleAsync(x => x.ClubId == club.Id && x.UserId == ownerId);
        var chatMember = await dbContext.ChatMembers.SingleAsync(x => x.ChatRoomId == room.Id && x.UserId == ownerId);

        Assert.Equal(room.Id, club.ChatRoomId);
        Assert.Equal(room.Id, response.ChatRoomId);
        Assert.Equal(ClubMemberRole.Owner, member.Role);
        Assert.Equal(ChatMemberRole.Owner, chatMember.Role);

        var poll = await service.CreateClubPollAsync(club.Id, new CreateClubPollRequest { Question = "Hangi gun bulusalim?", Options = ["Cumartesi", "Pazar"] });
        var firstVote = await service.VoteClubPollAsync(club.Id, poll.Id, new VoteClubPollRequest { OptionId = poll.Options.First().Id });
        var changedVote = await service.VoteClubPollAsync(club.Id, poll.Id, new VoteClubPollRequest { OptionId = poll.Options.Last().Id });

        Assert.Equal(1, firstVote.TotalVoteCount);
        Assert.Equal(1, changedVote.TotalVoteCount);
        Assert.Equal(poll.Options.Last().Id, changedVote.SelectedOptionId);
        Assert.Single(dbContext.ClubPollVotes);
    }

    [Fact]
    public async Task ClubMemberManagement_UpdatesChatRoleAndRemovesMembership()
    {
        var ownerId = Guid.NewGuid();
        var memberId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(ownerId, nameof(UserRole.User));
        await using var connection = new SqliteConnection("Filename=:memory:");
        await connection.OpenAsync();
        await using var dbContext = new VibeUpDbContext(
            new DbContextOptionsBuilder<VibeUpDbContext>().UseSqlite(connection).Options,
            currentUser,
            new TestDateTimeProvider(DateTime.UtcNow));
        await dbContext.Database.EnsureCreatedAsync();

        var owner = TestInfrastructure.SeedUser(dbContext);
        owner.Id = ownerId;
        owner.Phone = "+905550000001";
        var member = TestInfrastructure.SeedUser(dbContext);
        member.Id = memberId;
        member.Phone = "+905550000002";
        await dbContext.SaveChangesAsync();

        var service = CreateService(dbContext, currentUser);
        var club = await service.CreateClubAsync(new CreateClubRequest { Name = "Managed Club", CreateChatRoom = true });
        await dbContext.ClubMembers.AddAsync(new ClubMember { ClubId = club.Id, UserId = memberId, Role = ClubMemberRole.Member, JoinedAt = DateTime.UtcNow });
        await dbContext.ChatMembers.AddAsync(new ChatMember { ChatRoomId = club.ChatRoomId!.Value, UserId = memberId, Role = ChatMemberRole.Member, JoinedAt = DateTime.UtcNow });
        var entity = await dbContext.Clubs.SingleAsync(x => x.Id == club.Id);
        entity.MemberCount++;
        await dbContext.SaveChangesAsync();

        await service.UpdateClubMemberRoleAsync(club.Id, memberId, new UpdateClubMemberRoleRequest { Role = nameof(ClubMemberRole.Moderator) });
        var promotedMember = await dbContext.ClubMembers.SingleAsync(x => x.UserId == memberId);
        Assert.Equal(ClubMemberRole.Moderator, promotedMember.Role);
        Assert.True(promotedMember.CanManageMembers);
        Assert.True(promotedMember.CanManageEvents);
        Assert.True(promotedMember.CanSendAnnouncements);
        Assert.True(promotedMember.CanViewAnalytics);
        Assert.Equal(ChatMemberRole.Moderator, (await dbContext.ChatMembers.SingleAsync(x => x.UserId == memberId)).Role);

        await service.RemoveClubMemberAsync(club.Id, memberId);
        Assert.False(await dbContext.ClubMembers.AnyAsync(x => x.UserId == memberId));
        Assert.False(await dbContext.ChatMembers.AnyAsync(x => x.UserId == memberId));
        Assert.Equal(1, (await dbContext.Clubs.SingleAsync(x => x.Id == club.Id)).MemberCount);
    }

    private static SocialService CreateService(VibeUpDbContext dbContext, MutableTestCurrentUserService currentUser)
    {
        var users = TestInfrastructure.Repo<User>(dbContext);
        var follows = TestInfrastructure.Repo<UserFollow>(dbContext);
        var blocks = TestInfrastructure.Repo<UserBlock>(dbContext);
        return new SocialService(
            users,
            follows,
            blocks,
            TestInfrastructure.Repo<Post>(dbContext),
            TestInfrastructure.Repo<PostMedia>(dbContext),
            TestInfrastructure.Repo<PostLike>(dbContext),
            TestInfrastructure.Repo<PostSave>(dbContext),
            TestInfrastructure.Repo<PostShare>(dbContext),
            TestInfrastructure.Repo<PostComment>(dbContext),
            TestInfrastructure.Repo<Story>(dbContext),
            TestInfrastructure.Repo<StoryView>(dbContext),
            TestInfrastructure.Repo<StoryReaction>(dbContext),
            TestInfrastructure.Repo<Club>(dbContext),
            TestInfrastructure.Repo<ClubFollow>(dbContext),
            TestInfrastructure.Repo<ClubFavorite>(dbContext),
            TestInfrastructure.Repo<ClubMember>(dbContext),
            TestInfrastructure.Repo<ClubJoinRequest>(dbContext),
            TestInfrastructure.Repo<ClubPoll>(dbContext),
            TestInfrastructure.Repo<ClubPollOption>(dbContext),
            TestInfrastructure.Repo<ClubPollVote>(dbContext),
            TestInfrastructure.Repo<Event>(dbContext),
            TestInfrastructure.Repo<EventParticipant>(dbContext),
            TestInfrastructure.Repo<EventWaitlistEntry>(dbContext),
            TestInfrastructure.Repo<ChatRoom>(dbContext),
            TestInfrastructure.Repo<ChatMember>(dbContext),
            TestInfrastructure.Repo<Notification>(dbContext),
            dbContext,
            currentUser,
            new TestDateTimeProvider(DateTime.UtcNow),
            new SocialGraphService(follows, blocks, users),
            null!,
            null!,
            new NoopNotificationSender(),
            new NoopGamificationEventHandler(),
            null!,
            new AllowAllEntitlementService());
    }
}
