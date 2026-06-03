using FluentValidation;
using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Services;
using VibeUp.Application.Validators;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Common;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using VibeUp.Persistence;
using VibeUp.Persistence.Repositories;

namespace VibeUp.Tests;

internal static class TestInfrastructure
{
    internal static VibeUpDbContext CreateDbContext(MutableTestCurrentUserService currentUser, DateTime? utcNow = null)
    {
        var now = utcNow ?? new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        return new VibeUpDbContext(
            new DbContextOptionsBuilder<VibeUpDbContext>()
                .UseInMemoryDatabase(Guid.NewGuid().ToString("N"))
                .Options,
            currentUser,
            new TestDateTimeProvider(now));
    }

    internal static GenericRepository<T> Repo<T>(VibeUpDbContext dbContext) where T : BaseEntity
        => new(dbContext);

    internal static User SeedUser(VibeUpDbContext dbContext, string role = nameof(UserRole.User), string? email = null)
    {
        var user = new User
        {
            Id = Guid.NewGuid(),
            Email = email ?? $"{Guid.NewGuid():N}@vibeup.test",
            PasswordHash = "hash",
            FullName = "Test User",
            Role = Enum.Parse<UserRole>(role),
            CreatedAt = DateTime.UtcNow
        };
        dbContext.Users.Add(user);
        return user;
    }

    internal static Category SeedCategory(VibeUpDbContext dbContext)
    {
        var category = new Category
        {
            Id = Guid.NewGuid(),
            Name = "Futbol",
            Slug = "futbol",
            Type = CategoryType.Sport,
            IconName = "soccer",
            CreatedAt = DateTime.UtcNow
        };
        dbContext.Categories.Add(category);
        return category;
    }

    internal static Event SeedEvent(
        VibeUpDbContext dbContext,
        User organizer,
        Category category,
        bool requiresApproval = true,
        int maxParticipants = 20)
    {
        var evt = new Event
        {
            Id = Guid.NewGuid(),
            Title = "Test Event",
            Description = "Desc",
            OrganizerUserId = organizer.Id,
            CategoryId = category.Id,
            City = "Istanbul",
            District = "Kadikoy",
            LocationName = "Saha",
            Status = EventStatus.Published,
            RequiresApproval = requiresApproval,
            MaxParticipants = maxParticipants,
            CurrentParticipants = 0,
            StartDate = DateTime.UtcNow.AddDays(1),
            EndDate = DateTime.UtcNow.AddDays(1).AddHours(2),
            CreatedAt = DateTime.UtcNow
        };
        dbContext.Events.Add(evt);
        return evt;
    }

    internal static SubscriptionPlan SeedPlan(VibeUpDbContext dbContext, string code, decimal? monthlyPrice)
    {
        var plan = new SubscriptionPlan
        {
            Id = Guid.NewGuid(),
            Code = code,
            Name = code,
            PlanType = PlanType.OrganizerPro,
            PriceMonthly = monthlyPrice,
            PriceYearly = monthlyPrice * 10,
            Currency = "TRY",
            IsActive = true,
            IsPublic = true,
            SortOrder = 1,
            CreatedAt = DateTime.UtcNow
        };
        dbContext.SubscriptionPlans.Add(plan);
        return plan;
    }

    internal static EventService CreateEventService(
        VibeUpDbContext dbContext,
        MutableTestCurrentUserService currentUser,
        DateTime utcNow,
        IEntitlementService? entitlement = null)
    {
        var dateTimeProvider = new TestDateTimeProvider(utcNow);
        return new EventService(
            Repo<Event>(dbContext),
            Repo<Category>(dbContext),
            Repo<EventParticipant>(dbContext),
            Repo<EventWaitlistEntry>(dbContext),
            Repo<EventInvitation>(dbContext),
            Repo<EventSportDetail>(dbContext),
            Repo<Notification>(dbContext),
            Repo<Venue>(dbContext),
            Repo<User>(dbContext),
            Repo<UserBlock>(dbContext),
            Repo<UserFollow>(dbContext),
            Repo<Club>(dbContext),
            Repo<ClubMember>(dbContext),
            dbContext,
            currentUser,
            dateTimeProvider,
            new NoopChatAutomationService(),
            new NoopNotificationSender(),
            new NoopFileStorageService(),
            new NoopGamificationEventHandler(),
            entitlement ?? new AllowAllEntitlementService(),
            new NoopEventBoostService(),
            Repo<PremiumPurchase>(dbContext),
            new CreateEventRequestValidator(),
            new UpdateEventRequestValidator(),
            CreateMotorRideService(dbContext, currentUser, utcNow),
            CreateFootActivityService(dbContext, currentUser, utcNow));
    }

    internal static EntitlementService CreateEntitlementService(VibeUpDbContext dbContext, DateTime utcNow)
        => CreateEntitlementService(dbContext, utcNow, null);

    internal static EntitlementService CreateEntitlementService(
        VibeUpDbContext dbContext,
        DateTime utcNow,
        ISubscriptionService? subscriptionService)
    {
        var dateTimeProvider = new TestDateTimeProvider(utcNow);
        return new EntitlementService(
            Repo<SubscriptionPlan>(dbContext),
            Repo<PlanFeature>(dbContext),
            Repo<FeatureOverride>(dbContext),
            Repo<Club>(dbContext),
            Repo<ClubMember>(dbContext),
            subscriptionService ?? new RecordingSubscriptionService(),
            new PlanService(Repo<SubscriptionPlan>(dbContext), Repo<PlanFeature>(dbContext)),
            new NoopUsageLimitService(),
            dateTimeProvider,
            new NoopPremiumNotificationService(),
            new TestPremiumOptions());
    }

    internal static EventOrganizerPremiumService CreateOrganizerPremiumService(
        VibeUpDbContext dbContext,
        MutableTestCurrentUserService currentUser,
        DateTime utcNow)
    {
        var dateTimeProvider = new TestDateTimeProvider(utcNow);
        return new EventOrganizerPremiumService(
            Repo<Event>(dbContext),
            Repo<EventParticipant>(dbContext),
            new AllowAllEntitlementService(),
            new NoopUsageLimitService(),
            new NoopEventBoostService(),
            currentUser,
            new NoopGamificationEventHandler(),
            dateTimeProvider,
            dbContext);
    }

    internal static ComplaintService CreateComplaintService(VibeUpDbContext dbContext, MutableTestCurrentUserService currentUser)
        => new(
            Repo<Complaint>(dbContext),
            dbContext,
            currentUser,
            Repo<Notification>(dbContext),
            Repo<AdminAuditLog>(dbContext),
            new NoopNotificationSender(),
            new CreateComplaintRequestValidator());

    internal static PremiumFacadeService CreatePremiumFacadeService(
        VibeUpDbContext dbContext,
        MutableTestCurrentUserService currentUser,
        RecordingSubscriptionService subscriptionService,
        DateTime utcNow)
    {
        var dateTimeProvider = new TestDateTimeProvider(utcNow);
        return new PremiumFacadeService(
            currentUser,
            subscriptionService,
            new PlanService(Repo<SubscriptionPlan>(dbContext), Repo<PlanFeature>(dbContext)),
            Repo<SubscriptionPlan>(dbContext),
            Repo<User>(dbContext),
            Repo<PaymentProviderTransaction>(dbContext),
            new MockPaymentProvider(),
            new NoopTrPosService(),
            new AllowAllEntitlementService(),
            new NoopUsageLimitService(),
            new NoopPremiumPurchaseService(),
            dbContext,
            dateTimeProvider,
            new TestPremiumOptions());
    }

    internal static MotorRideService CreateMotorRideService(
        VibeUpDbContext dbContext,
        MutableTestCurrentUserService currentUser,
        DateTime utcNow,
        IGamificationEventHandler? gamification = null)
    {
        var dateTimeProvider = new TestDateTimeProvider(utcNow);
        return new MotorRideService(
            Repo<Event>(dbContext),
            Repo<EventParticipant>(dbContext),
            Repo<EventMotorRideDetail>(dbContext),
            Repo<EventMotorRideRestStop>(dbContext),
            Repo<EventMotorRideParticipantProfile>(dbContext),
            Repo<EventMotorRideLocationPing>(dbContext),
            Repo<EventMotorRideGeofenceEvent>(dbContext),
            Repo<UserRideBond>(dbContext),
            Repo<User>(dbContext),
            Repo<ChatRoom>(dbContext),
            dbContext,
            currentUser,
            dateTimeProvider,
            new NoopChatAutomationService(),
            new NoopNotificationSender(),
            gamification ?? new NoopGamificationEventHandler(),
            new NoopBadgeService(),
            new NoopMotorRideLiveNotifier());
    }

    internal static FootActivityService CreateFootActivityService(
        VibeUpDbContext dbContext,
        MutableTestCurrentUserService currentUser,
        DateTime utcNow,
        IGamificationEventHandler? gamification = null)
    {
        var dateTimeProvider = new TestDateTimeProvider(utcNow);
        return new FootActivityService(
            Repo<Event>(dbContext),
            Repo<EventParticipant>(dbContext),
            Repo<EventFootActivityDetail>(dbContext),
            Repo<EventFootActivityRestStop>(dbContext),
            Repo<EventFootActivityParticipantProfile>(dbContext),
            Repo<EventFootActivityLocationPing>(dbContext),
            Repo<EventFootActivityGeofenceEvent>(dbContext),
            Repo<UserRideBond>(dbContext),
            Repo<User>(dbContext),
            Repo<ChatRoom>(dbContext),
            dbContext,
            currentUser,
            dateTimeProvider,
            new NoopChatAutomationService(),
            new NoopNotificationSender(),
            gamification ?? new NoopGamificationEventHandler(),
            new NoopBadgeService(),
            new NoopFootActivityLiveNotifier());
    }

    internal static CreateFootActivityDetailRequest SampleFootActivityDetailRequest(FootActivityMode mode = FootActivityMode.Walk, int minGroupSizeToStart = 1)
        => new()
        {
            Mode = mode.ToString(),
            MaxParticipants = 20,
            MinGroupSizeToStart = minGroupSizeToStart,
            PaceLevel = "Moderate",
            SafetyBriefingRequired = true,
            RulesMarkdown = "Grup halinde kalin, susuz kalmayin.",
            StartLatitude = 41.0m,
            StartLongitude = 29.0m,
            StartLabel = "Baslangic",
            EndLatitude = 41.1m,
            EndLongitude = 29.1m,
            EndLabel = "Bitis",
            TotalDistanceKm = 8m,
            EstimatedDurationMinutes = 90,
            RestStops = new[]
            {
                new CreateFootActivityRestStopRequest
                {
                    OrderIndex = 1,
                    Name = "Dinlenme 1",
                    Latitude = 41.05m,
                    Longitude = 29.05m
                }
            }
        };

    internal static JoinFootActivityRequest SampleJoinFootActivityRequest()
        => new()
        {
            FitnessLevel = "Intermediate",
            PreferredPace = "Moderate",
            GearConfirmed = true,
            BriefingAcknowledged = true
        };

    internal static CreateMotorRideDetailRequest SampleMotorRideDetailRequest(int minGroupSizeToStart = 1)
        => new()
        {
            MaxRiders = 10,
            MaxTotalPeople = 15,
            MaxPillionPerBike = 1,
            MinGroupSizeToStart = minGroupSizeToStart,
            AllowedBikeTypes = new[] { "Sport", "Touring" },
            PaceLevel = "Relaxed",
            FormationRule = "SingleFile",
            SafetyBriefingRequired = true,
            RulesMarkdown = "Guvenlik kurallari",
            StartLatitude = 41.0m,
            StartLongitude = 29.0m,
            StartLabel = "Baslangic",
            EndLatitude = 41.1m,
            EndLongitude = 29.1m,
            EndLabel = "Bitis",
            TotalDistanceKm = 50m,
            EstimatedDurationMinutes = 120,
            RestStops = new[]
            {
                new CreateMotorRideRestStopRequest
                {
                    OrderIndex = 1,
                    Name = "Mola 1",
                    Latitude = 41.05m,
                    Longitude = 29.05m
                }
            }
        };

    internal static JoinMotorRideRequest SampleJoinMotorRideRequest()
        => new()
        {
            MotorcycleBrand = "Honda",
            MotorcycleModel = "CBR",
            EngineCc = 600,
            BikeType = "Sport",
            PillionCount = 0,
            ExperienceYears = 3,
            GearConfirmed = true,
            BriefingAcknowledged = true
        };

    internal static ChatRoom SeedEventChatRoom(VibeUpDbContext dbContext, Event evt, Guid memberUserId, DateTime utcNow)
    {
        var room = new ChatRoom
        {
            Id = Guid.NewGuid(),
            Type = ChatRoomType.Event,
            Title = evt.Title,
            EventId = evt.Id,
            CreatedByUserId = evt.OrganizerUserId,
            IsActive = true,
            IsReadOnly = false,
            CreatedAt = utcNow
        };
        dbContext.ChatRooms.Add(room);
        dbContext.ChatMembers.Add(new ChatMember
        {
            Id = Guid.NewGuid(),
            ChatRoomId = room.Id,
            UserId = memberUserId,
            Role = ChatMemberRole.Owner,
            JoinedAt = utcNow,
            CanSendMessage = true,
            CreatedAt = utcNow
        });
        return room;
    }

    internal static async Task<ChatRoom> SeedMotorRideChatRoomAsync(
        VibeUpDbContext dbContext,
        MutableTestCurrentUserService currentUser,
        Event evt,
        DateTime utcNow)
    {
        var room = SeedEventChatRoom(dbContext, evt, evt.OrganizerUserId, utcNow);
        await CreateMotorRideService(dbContext, currentUser, utcNow).CreateDetailAsync(evt.Id, SampleMotorRideDetailRequest());
        return room;
    }

    internal static ChatVoiceService CreateChatVoiceService(
        VibeUpDbContext dbContext,
        MutableTestCurrentUserService currentUser,
        DateTime utcNow,
        IEntitlementService? entitlement = null,
        ILiveKitTokenService? liveKitTokenService = null,
        IChatRealtimeNotifier? chatRealtimeNotifier = null)
    {
        var dateTimeProvider = new TestDateTimeProvider(utcNow);
        return new ChatVoiceService(
            Repo<ChatRoom>(dbContext),
            Repo<ChatMember>(dbContext),
            Repo<ChatVoiceSession>(dbContext),
            Repo<ChatVoiceParticipant>(dbContext),
            Repo<Event>(dbContext),
            Repo<EventParticipant>(dbContext),
            Repo<User>(dbContext),
            dbContext,
            currentUser,
            dateTimeProvider,
            entitlement ?? new AllowAllEntitlementService(),
            liveKitTokenService ?? new FakeLiveKitTokenService(),
            new NoopChatAutomationService(),
            chatRealtimeNotifier ?? new NoopChatRealtimeNotifier());
    }
}

internal sealed class MutableTestCurrentUserService : ICurrentUserService
{
    public MutableTestCurrentUserService(Guid userId, string role)
    {
        UserId = userId;
        Role = role;
    }

    public Guid? UserId { get; set; }
    public string? Email => "test@vibeup.local";
    public string? Role { get; set; }
    public bool IsAuthenticated => UserId.HasValue;

    public void SetUser(Guid userId, string role)
    {
        UserId = userId;
        Role = role;
    }
}

internal sealed class TestDateTimeProvider(DateTime utcNow) : IDateTimeProvider
{
    public DateTime UtcNow { get; } = utcNow;
}

internal sealed class NoopNotificationSender : INotificationSender
{
    public Task SendAsync(
        Guid userId,
        string title,
        string body,
        string type,
        IDictionary<string, string>? data = null,
        CancellationToken cancellationToken = default)
        => Task.CompletedTask;
}

internal sealed class NoopMotorRideLiveNotifier : IMotorRideLiveNotifier
{
    public Task PublishLocationPingAsync(Guid eventId, MotorRideLiveParticipantResponse participant, CancellationToken cancellationToken = default)
        => Task.CompletedTask;

    public Task PublishSessionStatusAsync(Guid eventId, string sessionStatus, CancellationToken cancellationToken = default)
        => Task.CompletedTask;
}

internal sealed class NoopFootActivityLiveNotifier : IFootActivityLiveNotifier
{
    public Task PublishLocationPingAsync(Guid eventId, FootActivityLiveParticipantResponse participant, CancellationToken cancellationToken = default)
        => Task.CompletedTask;

    public Task PublishSessionStatusAsync(Guid eventId, string sessionStatus, CancellationToken cancellationToken = default)
        => Task.CompletedTask;
}

internal sealed class NoopChatAutomationService : IChatAutomationService
{
    public Task CreateEventChatRoomAsync(Guid eventId, Guid organizerUserId, string eventTitle, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task AddUserToEventChatAsync(Guid eventId, Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task RemoveUserFromEventChatAsync(Guid eventId, Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task SetEventChatReadOnlyAsync(Guid eventId, string reason, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task CreateTeamChatRoomAsync(Guid teamId, Guid captainUserId, string teamName, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task AddUserToTeamChatAsync(Guid teamId, Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task RemoveUserFromTeamChatAsync(Guid teamId, Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task CreateSystemMessageAsync(Guid chatRoomId, string text, CancellationToken cancellationToken = default) => Task.CompletedTask;
}

internal sealed class NoopChatRealtimeNotifier : IChatRealtimeNotifier
{
    public Task PublishMessageAsync(Guid chatRoomId, ChatMessageResponse message, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task PublishMessageUpdatedAsync(Guid chatRoomId, ChatMessageResponse message, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task PublishMessageDeletedAsync(Guid chatRoomId, Guid messageId, DateTime deletedAt, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task PublishChatReadAsync(Guid chatRoomId, Guid userId, Guid lastReadMessageId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task PublishPinnedMessageChangedAsync(Guid chatRoomId, ChatMessageResponse? message, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task PublishVoiceSessionChangedAsync(Guid chatRoomId, ChatVoiceStatusResponse status, CancellationToken cancellationToken = default) => Task.CompletedTask;
}

internal sealed class FakeLiveKitTokenService : ILiveKitTokenService
{
    public string GenerateToken(string identity, string name, string roomName, bool canPublish, TimeSpan? ttl = null)
        => $"test-token:{identity}:{roomName}:{canPublish}";

    public string GetServerUrl() => "wss://test.livekit.cloud";
}

internal sealed class NoopFileStorageService : IFileStorageService
{
    public Task<string?> SaveAsync(Stream stream, string fileName, string folder = "general", string? contentType = null, CancellationToken cancellationToken = default)
        => Task.FromResult<string?>($"https://files.test/{folder}/{fileName}");
}

internal sealed class NoopBadgeService : IBadgeService
{
    public Task EvaluateUserBadgesAsync(Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task<bool> AwardBadgeAsync(Guid userId, string badgeCode, string sourceType, Guid? sourceId, CancellationToken cancellationToken = default) => Task.FromResult(false);
    public Task<IReadOnlyCollection<BadgeResponse>> GetUserBadgesAsync(Guid userId, bool includeUnearned, CancellationToken cancellationToken = default)
        => Task.FromResult<IReadOnlyCollection<BadgeResponse>>(Array.Empty<BadgeResponse>());
    public Task<IReadOnlyCollection<BadgeResponse>> GetAvailableBadgesAsync(CancellationToken cancellationToken = default)
        => Task.FromResult<IReadOnlyCollection<BadgeResponse>>(Array.Empty<BadgeResponse>());
    public Task MarkBadgeAsSeenAsync(Guid userId, Guid badgeId, CancellationToken cancellationToken = default) => Task.CompletedTask;
}

internal sealed class NoopGamificationEventHandler : IGamificationEventHandler
{
    public Task OnEventJoinedAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnEventCreatedAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnEventCheckInAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnPostCreatedAsync(Guid userId, Guid postId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnStoryCreatedAsync(Guid userId, Guid storyId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnUserFollowedAsync(Guid targetUserId, Guid followerUserId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnProfileUpdatedAsync(Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnPhoneVerifiedAsync(Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnEmailVerifiedAsync(Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnClubJoinedAsync(Guid userId, Guid clubId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnClubCreatedAsync(Guid userId, Guid clubId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnMotorRideCompletedAsync(Guid userId, Guid eventId, decimal distanceKm, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnFootActivityCompletedAsync(Guid userId, Guid eventId, decimal distanceKm, FootActivityMode mode, CancellationToken cancellationToken = default) => Task.CompletedTask;
}

internal sealed class RecordingGamificationEventHandler : IGamificationEventHandler
{
    public List<(Guid UserId, Guid EventId, decimal DistanceKm)> MotorRideCompletions { get; } = new();
    public List<(Guid UserId, Guid EventId, decimal DistanceKm, FootActivityMode Mode)> FootActivityCompletions { get; } = new();

    public Task OnEventJoinedAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnEventCreatedAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnEventCheckInAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnPostCreatedAsync(Guid userId, Guid postId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnStoryCreatedAsync(Guid userId, Guid storyId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnUserFollowedAsync(Guid targetUserId, Guid followerUserId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnProfileUpdatedAsync(Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnPhoneVerifiedAsync(Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnEmailVerifiedAsync(Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnClubJoinedAsync(Guid userId, Guid clubId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task OnClubCreatedAsync(Guid userId, Guid clubId, CancellationToken cancellationToken = default) => Task.CompletedTask;

    public Task OnMotorRideCompletedAsync(Guid userId, Guid eventId, decimal distanceKm, CancellationToken cancellationToken = default)
    {
        MotorRideCompletions.Add((userId, eventId, distanceKm));
        return Task.CompletedTask;
    }

    public Task OnFootActivityCompletedAsync(Guid userId, Guid eventId, decimal distanceKm, FootActivityMode mode, CancellationToken cancellationToken = default)
    {
        FootActivityCompletions.Add((userId, eventId, distanceKm, mode));
        return Task.CompletedTask;
    }
}

internal sealed class NoopPremiumNotificationService : IPremiumNotificationService
{
    public Task NotifySubscriptionActivatedAsync(Guid userId, string planName, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task NotifySubscriptionCancelledAsync(Guid userId, string planName, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task NotifyUsageLimitWarningAsync(Guid userId, string featureCode, int used, int limit, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task NotifyUsageLimitExceededAsync(Guid userId, string featureCode, int used, int limit, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task NotifyEventBoostActivatedAsync(Guid userId, Guid eventId, DateTime? endsAt, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task NotifyExpiringBoostsAsync(CancellationToken cancellationToken = default) => Task.CompletedTask;
}

internal sealed class AllowAllEntitlementService : IEntitlementService
{
    public Task<bool> CanUseFeatureAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default) => Task.FromResult(true);
    public Task<bool> CanUseClubFeatureAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default) => Task.FromResult(true);
    public Task<int?> GetFeatureLimitAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default) => Task.FromResult<int?>(100);
    public Task<int?> GetClubFeatureLimitAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default) => Task.FromResult<int?>(100);
    public Task<Dictionary<string, object?>> GetEffectiveEntitlementsAsync(Guid userId, CancellationToken cancellationToken = default) => Task.FromResult(new Dictionary<string, object?>());
    public Task<Dictionary<string, object?>> GetEffectiveClubEntitlementsAsync(Guid clubId, CancellationToken cancellationToken = default) => Task.FromResult(new Dictionary<string, object?>());
    public Task<bool> HasActivePlanAsync(Guid userId, string planCode, CancellationToken cancellationToken = default) => Task.FromResult(true);
    public Task<bool> HasActiveClubPlanAsync(Guid clubId, string planCode, CancellationToken cancellationToken = default) => Task.FromResult(true);
    public Task EnsureCanUseFeatureAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task EnsureCanUseClubFeatureAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task EnsureUsageAvailableAsync(Guid userId, string featureCode, int amount, Guid? clubId = null, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task ConsumeUsageAsync(Guid userId, string featureCode, int amount, Guid? clubId = null, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task<PaywallResponse> GetPaywallInfoAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default)
        => Task.FromResult(new PaywallResponse { FeatureCode = featureCode, RequiredPlan = "organizer_pro" });
    public Task<string> GetCurrentPlanCodeAsync(Guid userId, CancellationToken cancellationToken = default) => Task.FromResult("organizer_pro");
    public Task<string> GetCurrentClubPlanCodeAsync(Guid clubId, CancellationToken cancellationToken = default) => Task.FromResult("club_pro");
    public Task<bool> CanCreateMapRouteEventAsync(Guid userId, CancellationToken cancellationToken = default) => Task.FromResult(true);
    public Task EnsureCanCreateMapRouteEventAsync(Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task<RouteEventAccessResponse> GetRouteEventAccessAsync(Guid userId, CancellationToken cancellationToken = default)
        => Task.FromResult(new RouteEventAccessResponse
        {
            CanCreateMapRoute = true,
            HasPremiumAccess = true,
            AccessSource = "premium"
        });
}

internal sealed class NoopUsageLimitService : IUsageLimitService
{
    public Task<UsageCounterResponse> GetCurrentUsageAsync(Guid userId, string featureCode, int? limit = null, Guid? clubId = null, CancellationToken cancellationToken = default)
        => Task.FromResult(new UsageCounterResponse { FeatureCode = featureCode, Used = 0, Limit = limit ?? 0 });

    public Task<bool> CanConsumeAsync(Guid userId, string featureCode, int amount, int? limit = null, Guid? clubId = null, CancellationToken cancellationToken = default)
        => Task.FromResult(true);

    public Task IncrementUsageAsync(Guid userId, string featureCode, int amount, int? limit = null, Guid? clubId = null, CancellationToken cancellationToken = default)
        => Task.CompletedTask;

    public Task<IReadOnlyCollection<UsageCounterResponse>> GetUsageSummaryAsync(Guid userId, CancellationToken cancellationToken = default)
        => Task.FromResult<IReadOnlyCollection<UsageCounterResponse>>(Array.Empty<UsageCounterResponse>());

    public (DateTime PeriodStart, DateTime PeriodEnd) GetPeriodRange(UsagePeriod period, DateTime utcNow)
        => (utcNow.AddDays(-30), utcNow);
}

internal sealed class NoopEventBoostService : IEventBoostService
{
    public Task<PremiumPurchaseResponse> BoostEventAsync(Guid userId, Guid eventId, string packageCode, CancellationToken cancellationToken = default)
        => Task.FromResult(new PremiumPurchaseResponse());

    public Task<bool> IsEventBoostedAsync(Guid eventId, CancellationToken cancellationToken = default) => Task.FromResult(false);
    public Task<DateTime?> GetEventBoostEndsAtAsync(Guid eventId, CancellationToken cancellationToken = default) => Task.FromResult<DateTime?>(null);
}

internal sealed class NoopPremiumPurchaseService : IPremiumPurchaseService
{
    public Task<PremiumPurchaseResponse> CreatePurchaseAsync(Guid userId, PremiumPurchaseType purchaseType, PremiumPurchaseTargetType? targetType, Guid? targetId, decimal amount, CancellationToken cancellationToken = default)
        => Task.FromResult(new PremiumPurchaseResponse());

    public Task<PremiumPurchaseResponse> CompleteMockPurchaseAsync(Guid purchaseId, CancellationToken cancellationToken = default)
        => Task.FromResult(new PremiumPurchaseResponse());

    public Task ActivatePurchaseAsync(Guid purchaseId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task<IReadOnlyCollection<PremiumPurchaseResponse>> GetUserPurchasesAsync(Guid userId, CancellationToken cancellationToken = default)
        => Task.FromResult<IReadOnlyCollection<PremiumPurchaseResponse>>(Array.Empty<PremiumPurchaseResponse>());
    public Task<bool> IsTargetBoostedAsync(PremiumPurchaseTargetType targetType, Guid targetId, CancellationToken cancellationToken = default) => Task.FromResult(false);
    public Task ExpireOldPurchasesAsync(CancellationToken cancellationToken = default) => Task.CompletedTask;
}

internal sealed class TestPremiumOptions : IPremiumOptions
{
    public bool AllowMockPayments => true;
    public bool TestPremiumAccessEnabled => false;
}

internal sealed class NoopTrPosService : ITrPosService
{
    public bool IsEnabled => false;
    public string? ConfiguredReturnUrl => null;
    public Task<string> StartPaymentAsync(TrPosStartPayment payment, CancellationToken cancellationToken = default) => throw new NotSupportedException();
    public TrPosCallbackResult ParseAndVerifyCallback(IReadOnlyDictionary<string, string> values) => throw new NotSupportedException();
    public Task<TrPosProviderResult> InquiryAsync(string orderId, CancellationToken cancellationToken = default) => throw new NotSupportedException();
    public Task<TrPosProviderResult> RefundAsync(string transactionNumber, string orderId, decimal amount, string userIp, CancellationToken cancellationToken = default) => throw new NotSupportedException();
}

internal sealed class RecordingSubscriptionService : ISubscriptionService
{
    public List<(Guid UserId, string PlanCode)> AssignedUserPlans { get; } = new();
    public UserSubscription? ActiveUserSubscription { get; set; }
    public ClubSubscription? ActiveClubSubscription { get; set; }

    public Task<UserSubscription?> GetActiveUserSubscriptionAsync(Guid userId, CancellationToken cancellationToken = default)
        => Task.FromResult(ActiveUserSubscription?.UserId == userId ? ActiveUserSubscription : null);

    public Task<ClubSubscription?> GetActiveClubSubscriptionAsync(Guid clubId, CancellationToken cancellationToken = default)
        => Task.FromResult(ActiveClubSubscription?.ClubId == clubId ? ActiveClubSubscription : null);

    public Task AssignManualSubscriptionAsync(Guid userId, string planCode, DateTime? startsAt, DateTime? endsAt, CancellationToken cancellationToken = default)
    {
        AssignedUserPlans.Add((userId, planCode));
        return Task.CompletedTask;
    }

    public Task AssignManualClubSubscriptionAsync(Guid clubId, string planCode, DateTime? startsAt, DateTime? endsAt, CancellationToken cancellationToken = default)
        => Task.CompletedTask;

    public Task CancelSubscriptionAsync(Guid userId, CancellationToken cancellationToken = default) => Task.CompletedTask;
    public Task CancelClubSubscriptionAsync(Guid clubId, CancellationToken cancellationToken = default) => Task.CompletedTask;

    public bool IsSubscriptionActive(UserSubscription subscription) => subscription.Status == SubscriptionStatus.Active;
    public bool IsSubscriptionActive(ClubSubscription subscription) => subscription.Status == SubscriptionStatus.Active;

    public Task<CurrentSubscriptionResponse?> GetClubSubscriptionSummaryAsync(Guid clubId, CancellationToken cancellationToken = default)
        => Task.FromResult<CurrentSubscriptionResponse?>(null);

    public Task<CurrentSubscriptionResponse> GetUserSubscriptionSummaryAsync(Guid userId, CancellationToken cancellationToken = default)
        => Task.FromResult(new CurrentSubscriptionResponse { Code = "free", Name = "Free", Status = SubscriptionStatus.Active.ToString(), StartedAt = DateTime.UtcNow });
}
