using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class ChatVoiceFlowTests
{
    [Fact]
    public async Task GetVoiceStatus_NonMotorChat_IsNotMotorRideChat()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var userId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(userId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var user = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        user.Id = userId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, user, category);
        var room = TestInfrastructure.SeedEventChatRoom(dbContext, evt, userId, utcNow);
        await dbContext.SaveChangesAsync();

        var service = TestInfrastructure.CreateChatVoiceService(dbContext, currentUser, utcNow);
        var response = await service.GetVoiceStatusAsync(room.Id);

        Assert.True(response.Success);
        Assert.NotNull(response.Data);
        Assert.False(response.Data!.IsMotorRideChat);
        Assert.False(response.Data.CanStart);
        Assert.False(response.Data.CanJoin);
    }

    [Fact]
    public async Task StartVoiceSession_NonEntitledUser_ThrowsPremiumException()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var userId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(userId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var user = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        user.Id = userId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, user, category);
        var room = await TestInfrastructure.SeedMotorRideChatRoomAsync(dbContext, currentUser, evt, utcNow);

        var service = TestInfrastructure.CreateChatVoiceService(
            dbContext,
            currentUser,
            utcNow,
            entitlement: new DenyMapRouteEntitlementService());

        await Assert.ThrowsAsync<PremiumException>(() => service.StartVoiceSessionAsync(room.Id));
    }

    [Fact]
    public async Task StartVoiceSession_EntitledUser_CreatesActiveSession()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var userId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(userId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var user = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        user.Id = userId;
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, user, category, maxParticipants: 8);
        var room = await TestInfrastructure.SeedMotorRideChatRoomAsync(dbContext, currentUser, evt, utcNow);

        var service = TestInfrastructure.CreateChatVoiceService(dbContext, currentUser, utcNow);
        var response = await service.StartVoiceSessionAsync(room.Id);

        Assert.True(response.Success);
        Assert.NotNull(response.Data);
        Assert.True(response.Data!.IsMotorRideChat);
        Assert.True(response.Data.IsActive);
        Assert.Equal(8, response.Data.MaxParticipants);
        Assert.Equal(user.FullName, response.Data.StartedByName);
        Assert.Equal($"motor-voice-{room.Id}", response.Data.LiveKitRoomName);

        var session = await dbContext.ChatVoiceSessions.SingleAsync(x => x.ChatRoomId == room.Id && x.IsActive);
        Assert.Equal(userId, session.StartedByUserId);
    }

    [Fact]
    public async Task JoinVoiceSession_CapacityEnforced()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var organizerId = Guid.NewGuid();
        var participantIds = Enumerable.Range(0, 2).Select(_ => Guid.NewGuid()).ToArray();
        var currentUser = new MutableTestCurrentUserService(organizerId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);

        var organizer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        organizer.Id = organizerId;
        var participants = participantIds
            .Select(id =>
            {
                var user = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
                user.Id = id;
                return user;
            })
            .ToArray();
        var category = TestInfrastructure.SeedCategory(dbContext);
        var evt = TestInfrastructure.SeedEvent(dbContext, organizer, category, maxParticipants: 2);
        var room = await TestInfrastructure.SeedMotorRideChatRoomAsync(dbContext, currentUser, evt, utcNow);

        foreach (var participant in participants)
        {
            dbContext.ChatMembers.Add(new ChatMember
            {
                Id = Guid.NewGuid(),
                ChatRoomId = room.Id,
                UserId = participant.Id,
                Role = ChatMemberRole.Member,
                JoinedAt = utcNow,
                CanSendMessage = true,
                CreatedAt = utcNow
            });
            dbContext.EventParticipants.Add(new EventParticipant
            {
                Id = Guid.NewGuid(),
                EventId = evt.Id,
                UserId = participant.Id,
                Status = EventParticipantStatus.Approved,
                JoinedAt = utcNow,
                ApprovedAt = utcNow,
                CreatedAt = utcNow
            });
        }
        await dbContext.SaveChangesAsync();

        var service = TestInfrastructure.CreateChatVoiceService(dbContext, currentUser, utcNow);
        await service.StartVoiceSessionAsync(room.Id);

        currentUser.SetUser(participants[0].Id, nameof(UserRole.User));
        var firstJoin = await service.JoinVoiceSessionAsync(room.Id, enableMic: false);
        Assert.True(firstJoin.Success);

        currentUser.SetUser(participants[1].Id, nameof(UserRole.User));
        var secondJoin = await service.JoinVoiceSessionAsync(room.Id, enableMic: false);
        Assert.True(secondJoin.Success);

        var extraUser = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        dbContext.ChatMembers.Add(new ChatMember
        {
            Id = Guid.NewGuid(),
            ChatRoomId = room.Id,
            UserId = extraUser.Id,
            Role = ChatMemberRole.Member,
            JoinedAt = utcNow,
            CanSendMessage = true,
            CreatedAt = utcNow
        });
        dbContext.EventParticipants.Add(new EventParticipant
        {
            Id = Guid.NewGuid(),
            EventId = evt.Id,
            UserId = extraUser.Id,
            Status = EventParticipantStatus.Approved,
            JoinedAt = utcNow,
            ApprovedAt = utcNow,
            CreatedAt = utcNow
        });
        await dbContext.SaveChangesAsync();

        currentUser.SetUser(extraUser.Id, nameof(UserRole.User));
        await Assert.ThrowsAsync<ValidationException>(() => service.JoinVoiceSessionAsync(room.Id, enableMic: false));
    }
}
