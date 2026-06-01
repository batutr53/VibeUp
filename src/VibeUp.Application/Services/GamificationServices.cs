using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public sealed class GamificationService : IXpService, IBadgeService, IGamificationStatsService, IGamificationEventHandler
{
    private static readonly (int Level, string Name, int MinXp)[] Levels =
    [
        (1, "Yeni Uye", 0),
        (2, "Aktif Katilimci", 100),
        (3, "Sosyal Uye", 300),
        (4, "Organizator", 700),
        (5, "Topluluk Lideri", 1500),
        (6, "VibeUp Elcisi", 3000)
    ];

    private readonly IRepository<User> _users;
    private readonly IRepository<Event> _events;
    private readonly IRepository<EventParticipant> _eventParticipants;
    private readonly IRepository<Post> _posts;
    private readonly IRepository<Story> _stories;
    private readonly IRepository<UserFollow> _follows;
    private readonly IRepository<Club> _clubs;
    private readonly IRepository<ClubMember> _clubMembers;
    private readonly IRepository<Complaint> _complaints;
    private readonly IRepository<BadgeDefinition> _badgeDefinitions;
    private readonly IRepository<UserBadge> _userBadges;
    private readonly IRepository<UserGamificationStats> _stats;
    private readonly IRepository<UserXpTransaction> _xpTransactions;
    private readonly IRepository<Notification> _notifications;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly INotificationSender _notificationSender;

    public GamificationService(
        IRepository<User> users,
        IRepository<Event> events,
        IRepository<EventParticipant> eventParticipants,
        IRepository<Post> posts,
        IRepository<Story> stories,
        IRepository<UserFollow> follows,
        IRepository<Club> clubs,
        IRepository<ClubMember> clubMembers,
        IRepository<Complaint> complaints,
        IRepository<BadgeDefinition> badgeDefinitions,
        IRepository<UserBadge> userBadges,
        IRepository<UserGamificationStats> stats,
        IRepository<UserXpTransaction> xpTransactions,
        IRepository<Notification> notifications,
        IUnitOfWork unitOfWork,
        IDateTimeProvider dateTimeProvider,
        INotificationSender notificationSender)
    {
        _users = users;
        _events = events;
        _eventParticipants = eventParticipants;
        _posts = posts;
        _stories = stories;
        _follows = follows;
        _clubs = clubs;
        _clubMembers = clubMembers;
        _complaints = complaints;
        _badgeDefinitions = badgeDefinitions;
        _userBadges = userBadges;
        _stats = stats;
        _xpTransactions = xpTransactions;
        _notifications = notifications;
        _unitOfWork = unitOfWork;
        _dateTimeProvider = dateTimeProvider;
        _notificationSender = notificationSender;
    }

    public async Task AddXpAsync(Guid userId, int amount, string reason, string sourceType, Guid? sourceId, CancellationToken cancellationToken = default)
    {
        var parsedReason = ParseEnum<XpReason>(reason);
        var parsedSourceType = ParseEnum<GamificationSourceType>(sourceType);
        var effectiveSourceId = sourceId ?? userId;

        var exists = await _xpTransactions.Query().AnyAsync(x =>
            x.UserId == userId &&
            x.SourceType == parsedSourceType &&
            x.SourceId == effectiveSourceId &&
            x.Reason == parsedReason,
            cancellationToken);
        if (exists)
        {
            return;
        }

        var stats = await GetOrCreateStatsAsync(userId, cancellationToken);
        var oldLevel = stats.Level;
        stats.TotalXp += amount;
        ApplyLevel(stats);

        await _xpTransactions.AddAsync(new UserXpTransaction
        {
            UserId = userId,
            Amount = amount,
            Reason = parsedReason,
            SourceType = parsedSourceType,
            SourceId = effectiveSourceId,
            CreatedAt = _dateTimeProvider.UtcNow
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        if (stats.Level > oldLevel)
        {
            await NotifyAsync(userId, "Seviye atladin!", $"Artik \"{stats.LevelName}\" seviyesindesin.", "LevelUp", new Dictionary<string, string>
            {
                ["level"] = stats.Level.ToString(),
                ["levelName"] = stats.LevelName
            }, cancellationToken);
        }
    }

    public async Task<GamificationSummaryResponse> GetUserXpSummaryAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        await RecalculateStatsAsync(userId, cancellationToken);
        var stats = await GetOrCreateStatsAsync(userId, cancellationToken);
        var level = GetLevelInfo(stats.TotalXp);
        var featured = await GetFeaturedBadgesAsync(userId, cancellationToken);
        var earnedCount = await _userBadges.Query().CountAsync(x => x.UserId == userId, cancellationToken);
        var unseenCount = await _userBadges.Query().CountAsync(x => x.UserId == userId && !x.IsSeen, cancellationToken);

        return new GamificationSummaryResponse
        {
            UserId = userId,
            TotalXp = stats.TotalXp,
            Level = level.Level,
            LevelName = level.LevelName,
            CurrentLevelMinXp = level.CurrentLevelMinXp,
            NextLevelXp = level.NextLevelXp,
            ProgressToNextLevelPercent = level.ProgressToNextLevelPercent,
            EarnedBadgeCount = earnedCount,
            UnseenBadgeCount = unseenCount,
            FeaturedBadges = featured
        };
    }

    public async Task RecalculateUserLevelAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var stats = await GetOrCreateStatsAsync(userId, cancellationToken);
        ApplyLevel(stats);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public GamificationLevelInfo GetLevelInfo(int totalXp)
    {
        var current = Levels.Last(x => totalXp >= x.MinXp);
        var next = Levels.FirstOrDefault(x => x.MinXp > totalXp);
        var nextXp = next == default ? (int?)null : next.MinXp;
        var progress = nextXp is null
            ? 100
            : (int)Math.Clamp((totalXp - current.MinXp) * 100m / Math.Max(1, nextXp.Value - current.MinXp), 0, 100);
        return new GamificationLevelInfo(current.Level, current.Name, current.MinXp, nextXp, progress);
    }

    public async Task EvaluateUserBadgesAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        await RecalculateStatsAsync(userId, cancellationToken);
        var stats = await GetOrCreateStatsAsync(userId, cancellationToken);
        var user = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == userId, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");
        var activePenalty = await _complaints.Query().AnyAsync(x =>
            x.TargetUserId == userId &&
            (x.Status == ComplaintStatus.Open || x.Status == ComplaintStatus.InReview),
            cancellationToken);

        await AwardIfAsync(userId, "FirstEventJoined", stats.JoinedEventsCount >= 1, GamificationSourceType.Event, userId, cancellationToken);
        await AwardIfAsync(userId, "FiveEventsJoined", stats.JoinedEventsCount >= 5, GamificationSourceType.Event, userId, cancellationToken);
        await AwardIfAsync(userId, "TenEventsJoined", stats.JoinedEventsCount >= 10, GamificationSourceType.Event, userId, cancellationToken);
        await AwardIfAsync(userId, "FiftyEventsJoined", stats.JoinedEventsCount >= 50, GamificationSourceType.Event, userId, cancellationToken);
        await AwardIfAsync(userId, "FirstCheckIn", stats.CheckInCount >= 1, GamificationSourceType.CheckIn, userId, cancellationToken);
        await AwardIfAsync(userId, "TenCheckIns", stats.CheckInCount >= 10, GamificationSourceType.CheckIn, userId, cancellationToken);
        await AwardIfAsync(userId, "FirstEventCreated", stats.CreatedEventsCount >= 1, GamificationSourceType.Event, userId, cancellationToken);
        await AwardIfAsync(userId, "FiveEventsCreated", stats.CreatedEventsCount >= 5, GamificationSourceType.Event, userId, cancellationToken);
        await AwardIfAsync(userId, "PopularOrganizer", await OrganizerParticipantCountAsync(userId, cancellationToken) >= 100, GamificationSourceType.Event, userId, cancellationToken);
        await AwardIfAsync(userId, "FirstFollower", stats.FollowersCount >= 1, GamificationSourceType.Follow, userId, cancellationToken);
        await AwardIfAsync(userId, "HundredFollowers", stats.FollowersCount >= 100, GamificationSourceType.Follow, userId, cancellationToken);
        await AwardIfAsync(userId, "FirstPost", stats.PostCount >= 1, GamificationSourceType.Post, userId, cancellationToken);
        await AwardIfAsync(userId, "TenPosts", stats.PostCount >= 10, GamificationSourceType.Post, userId, cancellationToken);
        await AwardIfAsync(userId, "FirstStory", stats.StoryCount >= 1, GamificationSourceType.Story, userId, cancellationToken);
        await AwardIfAsync(userId, "ProfileCompleted", SocialMapping.CalculateProfileCompletion(user) >= 100, GamificationSourceType.Profile, userId, cancellationToken);
        await AwardIfAsync(userId, "ProfilePhotoAdded", !string.IsNullOrWhiteSpace(user.AvatarUrl), GamificationSourceType.Profile, userId, cancellationToken);
        await AwardIfAsync(userId, "PhoneVerified", user.IsPhoneVerified, GamificationSourceType.Profile, userId, cancellationToken);
        await AwardIfAsync(userId, "EmailVerified", user.IsEmailVerified, GamificationSourceType.Profile, userId, cancellationToken);
        await AwardIfAsync(userId, "TrustedUser", user.IsPhoneVerified && !string.IsNullOrWhiteSpace(user.AvatarUrl) && stats.JoinedEventsCount >= 3 && stats.CheckInCount >= 1 && !activePenalty, GamificationSourceType.System, userId, cancellationToken);
        await AwardIfAsync(userId, "FirstClubJoined", stats.ClubsJoinedCount >= 1, GamificationSourceType.Club, userId, cancellationToken);
        await AwardIfAsync(userId, "FirstClubCreated", stats.ClubsCreatedCount >= 1, GamificationSourceType.Club, userId, cancellationToken);
        await AwardIfAsync(userId, "CampingLover", await ActivityJoinedCountAsync(userId, ["kamp", "camp"], cancellationToken) >= 3, GamificationSourceType.Event, userId, cancellationToken);
        await AwardIfAsync(userId, "VolleyballLover", await ActivityJoinedCountAsync(userId, ["voleybol", "volleyball"], cancellationToken) >= 3, GamificationSourceType.Event, userId, cancellationToken);
        await AwardIfAsync(userId, "Runner", await ActivityJoinedCountAsync(userId, ["kosu", "koşu", "run"], cancellationToken) >= 3, GamificationSourceType.Event, userId, cancellationToken);
    }

    public async Task<bool> AwardBadgeAsync(Guid userId, string badgeCode, string sourceType, Guid? sourceId, CancellationToken cancellationToken = default)
    {
        var badge = await _badgeDefinitions.Query().FirstOrDefaultAsync(x => x.Code == badgeCode && x.IsActive, cancellationToken);
        if (badge is null)
        {
            return false;
        }

        var exists = await _userBadges.Query().AnyAsync(x => x.UserId == userId && x.BadgeDefinitionId == badge.Id, cancellationToken);
        if (exists)
        {
            return false;
        }

        var source = ParseEnum<GamificationSourceType>(sourceType);
        await _userBadges.AddAsync(new UserBadge
        {
            UserId = userId,
            BadgeDefinitionId = badge.Id,
            EarnedAt = _dateTimeProvider.UtcNow,
            SourceType = source,
            SourceId = sourceId,
            IsSeen = false
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        await NotifyAsync(userId, "Yeni rozet kazandin!", $"\"{badge.Name}\" rozetini kazandin.", "BadgeEarned", new Dictionary<string, string>
        {
            ["badgeCode"] = badge.Code,
            ["badgeId"] = badge.Id.ToString()
        }, cancellationToken);
        return true;
    }

    public async Task<IReadOnlyCollection<BadgeResponse>> GetUserBadgesAsync(Guid userId, bool includeUnearned, CancellationToken cancellationToken = default)
    {
        var earned = await _userBadges.Query()
            .AsNoTracking()
            .Include(x => x.BadgeDefinition)
            .Where(x => x.UserId == userId)
            .ToListAsync(cancellationToken);

        if (!includeUnearned)
        {
            return earned.OrderByDescending(x => x.EarnedAt).Select(MapEarnedBadge).ToList();
        }

        var earnedByBadgeId = earned.ToDictionary(x => x.BadgeDefinitionId);
        var definitions = await _badgeDefinitions.Query()
            .AsNoTracking()
            .Where(x => x.IsActive && (!x.IsSecret || earnedByBadgeId.Keys.Contains(x.Id)))
            .OrderBy(x => x.Category)
            .ThenBy(x => x.SortOrder)
            .ToListAsync(cancellationToken);

        return definitions.Select(definition =>
        {
            earnedByBadgeId.TryGetValue(definition.Id, out var userBadge);
            return MapBadge(definition, userBadge);
        }).ToList();
    }

    public async Task<IReadOnlyCollection<BadgeResponse>> GetAvailableBadgesAsync(CancellationToken cancellationToken = default)
    {
        var definitions = await _badgeDefinitions.Query()
            .AsNoTracking()
            .Where(x => x.IsActive && !x.IsSecret)
            .OrderBy(x => x.Category)
            .ThenBy(x => x.SortOrder)
            .ToListAsync(cancellationToken);
        return definitions.Select(x => MapBadge(x, null)).ToList();
    }

    public async Task MarkBadgeAsSeenAsync(Guid userId, Guid badgeId, CancellationToken cancellationToken = default)
    {
        var badge = await _userBadges.Query().FirstOrDefaultAsync(x => x.Id == badgeId && x.UserId == userId, cancellationToken)
            ?? throw new NotFoundException("Rozet bulunamadi.");
        badge.IsSeen = true;
        _userBadges.Update(badge);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task EnsureStatsCreatedAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        await GetOrCreateStatsAsync(userId, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task UpdateStatsForUserAsync(Guid userId, CancellationToken cancellationToken = default)
        => await RecalculateStatsAsync(userId, cancellationToken);

    public async Task RecalculateStatsAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var stats = await GetOrCreateStatsAsync(userId, cancellationToken);
        stats.JoinedEventsCount = await _eventParticipants.Query().CountAsync(x => x.UserId == userId && x.Status == EventParticipantStatus.Approved, cancellationToken);
        stats.CreatedEventsCount = await _events.Query().CountAsync(x => x.OrganizerUserId == userId, cancellationToken);
        stats.CheckInCount = await _xpTransactions.Query().CountAsync(x => x.UserId == userId && x.Reason == XpReason.EventCheckIn, cancellationToken);
        stats.PostCount = await _posts.Query().CountAsync(x => x.AuthorUserId == userId, cancellationToken);
        stats.StoryCount = await _stories.Query().CountAsync(x => x.AuthorUserId == userId, cancellationToken);
        stats.FollowersCount = await _follows.Query().CountAsync(x => x.FollowingUserId == userId && x.Status == FollowStatus.Accepted, cancellationToken);
        stats.ClubsJoinedCount = await _clubMembers.Query().CountAsync(x => x.UserId == userId, cancellationToken);
        stats.ClubsCreatedCount = await _clubs.Query().CountAsync(x => x.OwnerUserId == userId, cancellationToken);
        stats.LastCalculatedAt = _dateTimeProvider.UtcNow;
        ApplyLevel(stats);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<UserGamificationStats> GetUserStatsAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        await RecalculateStatsAsync(userId, cancellationToken);
        return await GetOrCreateStatsAsync(userId, cancellationToken);
    }

    public async Task OnEventJoinedAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default)
    {
        await AddXpAsync(userId, 20, nameof(XpReason.EventJoined), nameof(GamificationSourceType.Event), eventId, cancellationToken);
        await EvaluateUserBadgesAsync(userId, cancellationToken);
    }

    public async Task OnEventCreatedAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default)
    {
        await AddXpAsync(userId, 40, nameof(XpReason.EventCreated), nameof(GamificationSourceType.Event), eventId, cancellationToken);
        await EvaluateUserBadgesAsync(userId, cancellationToken);
    }

    public async Task OnEventCheckInAsync(Guid userId, Guid eventId, CancellationToken cancellationToken = default)
    {
        await AddXpAsync(userId, 30, nameof(XpReason.EventCheckIn), nameof(GamificationSourceType.CheckIn), eventId, cancellationToken);
        await EvaluateUserBadgesAsync(userId, cancellationToken);
    }

    public async Task OnPostCreatedAsync(Guid userId, Guid postId, CancellationToken cancellationToken = default)
    {
        await AddXpAsync(userId, 10, nameof(XpReason.PostCreated), nameof(GamificationSourceType.Post), postId, cancellationToken);
        await EvaluateUserBadgesAsync(userId, cancellationToken);
    }

    public async Task OnStoryCreatedAsync(Guid userId, Guid storyId, CancellationToken cancellationToken = default)
    {
        await AddXpAsync(userId, 5, nameof(XpReason.StoryCreated), nameof(GamificationSourceType.Story), storyId, cancellationToken);
        await EvaluateUserBadgesAsync(userId, cancellationToken);
    }

    public async Task OnUserFollowedAsync(Guid targetUserId, Guid followerUserId, CancellationToken cancellationToken = default)
    {
        await AddXpAsync(targetUserId, 10, nameof(XpReason.FirstFollower), nameof(GamificationSourceType.Follow), followerUserId, cancellationToken);
        await EvaluateUserBadgesAsync(targetUserId, cancellationToken);
    }

    public async Task OnProfileUpdatedAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var user = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == userId, cancellationToken);
        if (user is not null && SocialMapping.CalculateProfileCompletion(user) >= 100)
        {
            await AddXpAsync(userId, 50, nameof(XpReason.ProfileCompleted), nameof(GamificationSourceType.Profile), userId, cancellationToken);
        }
        await EvaluateUserBadgesAsync(userId, cancellationToken);
    }

    public async Task OnPhoneVerifiedAsync(Guid userId, CancellationToken cancellationToken = default)
        => await EvaluateUserBadgesAsync(userId, cancellationToken);

    public async Task OnEmailVerifiedAsync(Guid userId, CancellationToken cancellationToken = default)
        => await EvaluateUserBadgesAsync(userId, cancellationToken);

    public async Task OnClubJoinedAsync(Guid userId, Guid clubId, CancellationToken cancellationToken = default)
    {
        await AddXpAsync(userId, 15, nameof(XpReason.ClubJoined), nameof(GamificationSourceType.Club), clubId, cancellationToken);
        await EvaluateUserBadgesAsync(userId, cancellationToken);
    }

    public async Task OnClubCreatedAsync(Guid userId, Guid clubId, CancellationToken cancellationToken = default)
    {
        await AddXpAsync(userId, 40, nameof(XpReason.ClubCreated), nameof(GamificationSourceType.Club), clubId, cancellationToken);
        await EvaluateUserBadgesAsync(userId, cancellationToken);
    }

    public async Task OnMotorRideCompletedAsync(Guid userId, Guid eventId, decimal distanceKm, CancellationToken cancellationToken = default)
    {
        await AddXpAsync(userId, 80, nameof(XpReason.EventCheckIn), nameof(GamificationSourceType.Event), eventId, cancellationToken);
        await AwardBadgeAsync(userId, "FirstMotorRide", nameof(GamificationSourceType.Event), eventId, cancellationToken);
        if (distanceKm >= 100)
        {
            await AwardBadgeAsync(userId, "LongRide100Km", nameof(GamificationSourceType.Event), eventId, cancellationToken);
        }

        var completedRides = await _events.Query().AsNoTracking()
            .CountAsync(x => x.MotorRideDetail != null && x.MotorRideDetail.SessionStatus == MotorRideSessionStatus.Completed &&
                x.Participants.Any(p => p.UserId == userId && p.Status == EventParticipantStatus.Approved), cancellationToken);
        if (completedRides >= 10)
        {
            await AwardBadgeAsync(userId, "TenMotorRides", nameof(GamificationSourceType.Event), eventId, cancellationToken);
        }

        await EvaluateUserBadgesAsync(userId, cancellationToken);
    }

    public async Task OnFootActivityCompletedAsync(Guid userId, Guid eventId, decimal distanceKm, FootActivityMode mode, CancellationToken cancellationToken = default)
    {
        await AddXpAsync(userId, 60, nameof(XpReason.EventCheckIn), nameof(GamificationSourceType.Event), eventId, cancellationToken);
        if (mode == FootActivityMode.Walk)
        {
            await AwardBadgeAsync(userId, "FirstWalk", nameof(GamificationSourceType.Event), eventId, cancellationToken);
            var completedWalks = await _events.Query().AsNoTracking()
                .CountAsync(x => x.FootActivityDetail != null && x.FootActivityDetail.Mode == FootActivityMode.Walk &&
                    x.FootActivityDetail.SessionStatus == FootActivitySessionStatus.Completed &&
                    x.Participants.Any(p => p.UserId == userId && p.Status == EventParticipantStatus.Approved), cancellationToken);
            if (completedWalks >= 10)
            {
                await AwardBadgeAsync(userId, "TenWalks", nameof(GamificationSourceType.Event), eventId, cancellationToken);
            }
        }
        else
        {
            await AwardBadgeAsync(userId, "FirstRun", nameof(GamificationSourceType.Event), eventId, cancellationToken);
            var completedRuns = await _events.Query().AsNoTracking()
                .CountAsync(x => x.FootActivityDetail != null && x.FootActivityDetail.Mode == FootActivityMode.Run &&
                    x.FootActivityDetail.SessionStatus == FootActivitySessionStatus.Completed &&
                    x.Participants.Any(p => p.UserId == userId && p.Status == EventParticipantStatus.Approved), cancellationToken);
            if (completedRuns >= 10)
            {
                await AwardBadgeAsync(userId, "TenRuns", nameof(GamificationSourceType.Event), eventId, cancellationToken);
            }
        }

        await EvaluateUserBadgesAsync(userId, cancellationToken);
    }

    private async Task<UserGamificationStats> GetOrCreateStatsAsync(Guid userId, CancellationToken cancellationToken)
    {
        var stats = await _stats.Query().FirstOrDefaultAsync(x => x.UserId == userId, cancellationToken);
        if (stats is not null)
        {
            return stats;
        }

        stats = new UserGamificationStats
        {
            UserId = userId,
            Level = 1,
            LevelName = "Yeni Uye",
            LastCalculatedAt = _dateTimeProvider.UtcNow
        };
        await _stats.AddAsync(stats, cancellationToken);
        return stats;
    }

    private async Task AwardIfAsync(Guid userId, string code, bool condition, GamificationSourceType sourceType, Guid sourceId, CancellationToken cancellationToken)
    {
        if (condition)
        {
            await AwardBadgeAsync(userId, code, sourceType.ToString(), sourceId, cancellationToken);
        }
    }

    private async Task<int> OrganizerParticipantCountAsync(Guid userId, CancellationToken cancellationToken)
    {
        var eventIds = _events.Query().Where(x => x.OrganizerUserId == userId).Select(x => x.Id);
        return await _eventParticipants.Query().CountAsync(x => eventIds.Contains(x.EventId) && x.Status == EventParticipantStatus.Approved, cancellationToken);
    }

    private async Task<int> ActivityJoinedCountAsync(Guid userId, IReadOnlyCollection<string> keys, CancellationToken cancellationToken)
    {
        var joined = await _eventParticipants.Query()
            .AsNoTracking()
            .Include(x => x.Event)
            .ThenInclude(x => x.Category)
            .Where(x => x.UserId == userId && x.Status == EventParticipantStatus.Approved)
            .Select(x => new { x.Event.Category.Name, x.Event.Category.Slug })
            .ToListAsync(cancellationToken);

        return joined.Count(x => keys.Any(key =>
            x.Name.Contains(key, StringComparison.OrdinalIgnoreCase) ||
            x.Slug.Contains(key, StringComparison.OrdinalIgnoreCase)));
    }

    private async Task<IReadOnlyCollection<BadgeResponse>> GetFeaturedBadgesAsync(Guid userId, CancellationToken cancellationToken)
    {
        var badges = await _userBadges.Query()
            .AsNoTracking()
            .Include(x => x.BadgeDefinition)
            .Where(x => x.UserId == userId)
            .OrderByDescending(x => x.EarnedAt)
            .Take(5)
            .ToListAsync(cancellationToken);
        return badges.Select(MapEarnedBadge).ToList();
    }

    private void ApplyLevel(UserGamificationStats stats)
    {
        var info = GetLevelInfo(stats.TotalXp);
        stats.Level = info.Level;
        stats.LevelName = info.LevelName;
        stats.LastCalculatedAt = _dateTimeProvider.UtcNow;
    }

    private async Task NotifyAsync(Guid userId, string title, string body, string type, Dictionary<string, string> data, CancellationToken cancellationToken)
    {
        await _notifications.AddAsync(new Notification
        {
            UserId = userId,
            Title = title,
            Body = body,
            Type = type,
            DataJson = NotificationData.Serialize(data)
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(userId, title, body, type, data, cancellationToken);
    }

    private static BadgeResponse MapEarnedBadge(UserBadge badge)
        => MapBadge(badge.BadgeDefinition, badge);

    private static BadgeResponse MapBadge(BadgeDefinition definition, UserBadge? userBadge)
        => new()
        {
            Id = userBadge?.Id ?? definition.Id,
            Code = definition.Code,
            Name = definition.Name,
            Description = definition.Description,
            Category = definition.Category.ToString(),
            IconUrl = definition.IconUrl,
            Color = definition.Color,
            IsEarned = userBadge is not null,
            EarnedAt = userBadge?.EarnedAt,
            IsSeen = userBadge?.IsSeen ?? true,
            IsSecret = definition.IsSecret
        };

    private static TEnum ParseEnum<TEnum>(string value) where TEnum : struct, Enum
        => Enum.TryParse<TEnum>(value, ignoreCase: true, out var parsed)
            ? parsed
            : throw new BusinessException($"{typeof(TEnum).Name} gecersiz.");
}
