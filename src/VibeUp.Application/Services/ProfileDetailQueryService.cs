using VibeUp.Application.Abstractions;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Common.Models;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public sealed class ProfileDetailQueryService
{
    private static readonly HashSet<string> ReservedUsernames = new(StringComparer.OrdinalIgnoreCase)
    {
        "admin", "support", "help", "api", "system", "root", "moderator", "vibeup", "official", "null", "undefined"
    };

    private readonly IRepository<User> _users;
    private readonly IRepository<UserFollow> _follows;
    private readonly IRepository<UserBlock> _blocks;
    private readonly IRepository<Post> _posts;
    private readonly IRepository<Story> _stories;
    private readonly IRepository<Event> _events;
    private readonly IRepository<EventParticipant> _eventParticipants;
    private readonly IRepository<Club> _clubs;
    private readonly IRepository<ClubMember> _clubMembers;
    private readonly IRepository<ClubFollow> _clubFollows;
    private readonly ISocialGraphService _socialGraph;
    private readonly IXpService _xpService;
    private readonly IBadgeService _badgeService;
    private readonly ISocialService _socialService;
    private readonly IDateTimeProvider _dateTimeProvider;

    public ProfileDetailQueryService(
        IRepository<User> users,
        IRepository<UserFollow> follows,
        IRepository<UserBlock> blocks,
        IRepository<Post> posts,
        IRepository<Story> stories,
        IRepository<Event> events,
        IRepository<EventParticipant> eventParticipants,
        IRepository<Club> clubs,
        IRepository<ClubMember> clubMembers,
        IRepository<ClubFollow> clubFollows,
        ISocialGraphService socialGraph,
        IXpService xpService,
        IBadgeService badgeService,
        ISocialService socialService,
        IDateTimeProvider dateTimeProvider)
    {
        _users = users;
        _follows = follows;
        _blocks = blocks;
        _posts = posts;
        _stories = stories;
        _events = events;
        _eventParticipants = eventParticipants;
        _clubs = clubs;
        _clubMembers = clubMembers;
        _clubFollows = clubFollows;
        _socialGraph = socialGraph;
        _xpService = xpService;
        _badgeService = badgeService;
        _socialService = socialService;
        _dateTimeProvider = dateTimeProvider;
    }

    public static bool IsReservedUsername(string username) => ReservedUsernames.Contains(username.Trim());

    public async Task<ProfileDetailResponse> BuildAsync(User user, Guid? viewerUserId, CancellationToken cancellationToken)
    {
        var context = await BuildContextAsync(user, viewerUserId, cancellationToken);
        if (!context.CanViewProfile && !context.IsOwnProfile)
        {
            return BuildLimitedProfile(user, context);
        }

        var stats = await BuildStatsAsync(user, context, cancellationToken);
        var response = new ProfileDetailResponse
        {
            UserId = user.Id,
            Username = user.Username,
            FullName = user.FullName,
            ProfileImageUrl = user.AvatarUrl,
            CoverImageUrl = user.CoverImageUrl,
            Bio = user.Bio,
            City = user.City,
            District = user.District,
            Gender = user.Gender,
            BirthDate = user.BirthDate,
            Age = CalculateAge(user.BirthDate),
            MemberSince = user.CreatedAt,
            IsPrivate = user.ProfileVisibility == SocialVisibility.Private,
            CanViewProfile = true,
            RelationshipStatus = context.RelationshipStatus,
            IsFollowing = context.IsFollowing,
            IsFollower = context.IsFollower,
            IsFriend = context.IsFriend,
            HasPendingFollowRequest = context.HasPendingFollowRequest,
            HasIncomingFollowRequest = context.HasIncomingFollowRequest,
            IsBlockedByMe = context.IsBlockedByMe,
            HasBlockedMe = context.HasBlockedMe,
            ShareUrl = BuildShareUrl(user.Username),
            TrustScore = user.TrustScore,
            TrustScoreLabel = GetTrustScoreLabel(user.TrustScore),
            Interests = SocialMapping.SplitInterests(user.Interests),
            ActivityPreferences = SocialMapping.SplitInterests(user.ActivityPreferences),
            SocialLinks = SocialMapping.SplitSocialLinks(user.SocialLinks),
            Permissions = context.Permissions,
            Stats = stats,
            ProfileCompletion = context.IsOwnProfile ? SocialMapping.BuildProfileCompletionResponse(user) : null
        };

        if (context.Permissions.CanViewBadges || context.IsOwnProfile)
        {
            response.Gamification = await _xpService.GetUserXpSummaryAsync(user.Id, cancellationToken);
        }

        if (viewerUserId.HasValue && !context.IsOwnProfile && context.Permissions.CanViewMutualFriends)
        {
            response.Mutual = await BuildMutualAsync(viewerUserId.Value, user.Id, cancellationToken);
        }

        response.Previews = await BuildPreviewsAsync(user, viewerUserId, context, cancellationToken);
        return response;
    }

    public async Task<ProfileMutualSummaryResponse> BuildMutualAsync(Guid viewerUserId, Guid targetUserId, CancellationToken cancellationToken)
    {
        var myFriends = await GetFriendIdsAsync(viewerUserId, cancellationToken);
        var theirFriends = await GetFriendIdsAsync(targetUserId, cancellationToken);
        var mutualFriendIds = myFriends.Intersect(theirFriends).Take(12).ToList();

        var friendsPreview = mutualFriendIds.Count == 0
            ? []
            : await _users.Query().AsNoTracking()
                .Where(x => mutualFriendIds.Contains(x.Id))
                .Select(x => new UserMiniResponse
                {
                    Id = x.Id,
                    Username = x.Username,
                    FullName = x.FullName,
                    ProfileImageUrl = x.AvatarUrl
                })
                .ToListAsync(cancellationToken);

        var myEventIds = await _eventParticipants.Query().AsNoTracking()
            .Where(x => x.UserId == viewerUserId && x.Status == EventParticipantStatus.Approved)
            .Select(x => x.EventId)
            .ToListAsync(cancellationToken);
        var mutualEventIds = await _eventParticipants.Query().AsNoTracking()
            .Where(x => x.UserId == targetUserId && x.Status == EventParticipantStatus.Approved && myEventIds.Contains(x.EventId))
            .Select(x => x.EventId)
            .Take(6)
            .ToListAsync(cancellationToken);
        var eventsPreview = await LoadEventListItemsAsync(mutualEventIds, cancellationToken);

        var myClubIds = await GetClubIdsForUserAsync(viewerUserId, cancellationToken);
        var mutualClubIds = await _clubMembers.Query().AsNoTracking()
            .Where(x => x.UserId == targetUserId && myClubIds.Contains(x.ClubId))
            .Select(x => x.ClubId)
            .Take(6)
            .ToListAsync(cancellationToken);
        var clubsPreview = await LoadClubResponsesAsync(mutualClubIds, viewerUserId, cancellationToken);

        return new ProfileMutualSummaryResponse
        {
            FriendsCount = myFriends.Intersect(theirFriends).Count(),
            EventsCount = mutualEventIds.Count,
            ClubsCount = mutualClubIds.Count,
            FriendsPreview = friendsPreview,
            EventsPreview = eventsPreview,
            ClubsPreview = clubsPreview
        };
    }

    public async Task<IReadOnlyDictionary<Guid, int>> CountMutualFriendsAsync(
        Guid viewerUserId,
        IReadOnlyCollection<Guid> targetUserIds,
        CancellationToken cancellationToken)
    {
        if (targetUserIds.Count == 0)
        {
            return new Dictionary<Guid, int>();
        }

        var myFriends = (await GetFriendIdsAsync(viewerUserId, cancellationToken)).ToHashSet();
        if (myFriends.Count == 0)
        {
            return targetUserIds.ToDictionary(x => x, _ => 0);
        }

        var result = new Dictionary<Guid, int>(targetUserIds.Count);
        foreach (var targetUserId in targetUserIds)
        {
            var theirFriends = await GetFriendIdsAsync(targetUserId, cancellationToken);
            result[targetUserId] = theirFriends.Count(myFriends.Contains);
        }

        return result;
    }

    public async Task<ProfileEventsSectionResponse> BuildEventsSectionAsync(User user, Guid? viewerUserId, CancellationToken cancellationToken)
    {
        var context = await BuildContextAsync(user, viewerUserId, cancellationToken);
        if (!context.CanViewProfile && !context.IsOwnProfile)
        {
            throw new ForbiddenException("Bu profilin etkinliklerini goremezsiniz.");
        }

        var now = _dateTimeProvider.UtcNow;
        var joinedQuery = _eventParticipants.Query().AsNoTracking()
            .Where(x => x.UserId == user.Id && x.Status == EventParticipantStatus.Approved)
            .Select(x => x.EventId);

        var canViewJoined = context.IsOwnProfile || await CanViewSectionAsync(viewerUserId, user, user.JoinedEventsVisibility, cancellationToken);
        var canViewCreated = context.IsOwnProfile || await CanViewSectionAsync(viewerUserId, user, user.CreatedEventsVisibility, cancellationToken);

        IReadOnlyCollection<EventListItemResponse> upcoming = [];
        IReadOnlyCollection<EventListItemResponse> past = [];
        IReadOnlyCollection<EventListItemResponse> created = [];

        if (canViewJoined && (context.IsOwnProfile || user.ShowActiveEvents))
        {
            var upcomingIds = await _events.Query().AsNoTracking()
                .Where(x => joinedQuery.Contains(x.Id) && x.StartDate >= now && x.Status == EventStatus.Published)
                .OrderBy(x => x.StartDate)
                .Select(x => x.Id)
                .Take(12)
                .ToListAsync(cancellationToken);
            upcoming = await LoadEventListItemsAsync(upcomingIds, cancellationToken);
        }

        if (canViewJoined && (context.IsOwnProfile || user.ShowPastEvents))
        {
            var pastIds = await _events.Query().AsNoTracking()
                .Where(x => joinedQuery.Contains(x.Id) && x.StartDate < now)
                .OrderByDescending(x => x.StartDate)
                .Select(x => x.Id)
                .Take(12)
                .ToListAsync(cancellationToken);
            past = await LoadEventListItemsAsync(pastIds, cancellationToken);
        }

        if (canViewCreated)
        {
            var createdIds = await _events.Query().AsNoTracking()
                .Where(x => x.OrganizerUserId == user.Id && x.Status != EventStatus.Draft)
                .OrderByDescending(x => x.StartDate)
                .Select(x => x.Id)
                .Take(12)
                .ToListAsync(cancellationToken);
            created = await LoadEventListItemsAsync(createdIds, cancellationToken);
        }

        return new ProfileEventsSectionResponse
        {
            UpcomingJoined = upcoming,
            PastJoined = past,
            Created = created
        };
    }

    public async Task<PagedResult<ClubResponse>> BuildClubsAsync(User user, Guid? viewerUserId, int page, int pageSize, CancellationToken cancellationToken)
    {
        var context = await BuildContextAsync(user, viewerUserId, cancellationToken);
        if (!context.CanViewProfile && !context.IsOwnProfile)
        {
            throw new ForbiddenException("Bu profilin kuluplerini goremezsiniz.");
        }

        var clubIds = await GetClubIdsForUserAsync(user.Id, cancellationToken);
        var total = clubIds.Count;
        var pageIds = clubIds.Skip((page - 1) * pageSize).Take(pageSize).ToList();
        var items = await LoadClubResponsesAsync(pageIds, viewerUserId, cancellationToken);
        return new PagedResult<ClubResponse>
        {
            Items = items,
            Page = page,
            PageSize = pageSize,
            TotalCount = total
        };
    }

    private async Task<ProfileContext> BuildContextAsync(User user, Guid? viewerUserId, CancellationToken cancellationToken)
    {
        var isOwnProfile = viewerUserId == user.Id;
        var isBlockedByMe = viewerUserId.HasValue && await _blocks.Query().AsNoTracking()
            .AnyAsync(x => x.BlockerUserId == viewerUserId.Value && x.BlockedUserId == user.Id, cancellationToken);
        var hasBlockedMe = viewerUserId.HasValue && await _blocks.Query().AsNoTracking()
            .AnyAsync(x => x.BlockerUserId == user.Id && x.BlockedUserId == viewerUserId.Value, cancellationToken);

        var isFollowing = viewerUserId.HasValue && await _socialGraph.IsFollowingAsync(viewerUserId.Value, user.Id, cancellationToken);
        var isFollower = viewerUserId.HasValue && await _socialGraph.IsFollowingAsync(user.Id, viewerUserId.Value, cancellationToken);
        var isFriend = viewerUserId.HasValue && await _socialGraph.IsFriendAsync(viewerUserId.Value, user.Id, cancellationToken);

        var hasPendingFollowRequest = viewerUserId.HasValue && await _follows.Query().AsNoTracking()
            .AnyAsync(x => x.FollowerUserId == viewerUserId.Value && x.FollowingUserId == user.Id && x.Status == FollowStatus.Pending, cancellationToken);
        var hasIncomingFollowRequest = viewerUserId.HasValue && await _follows.Query().AsNoTracking()
            .AnyAsync(x => x.FollowerUserId == user.Id && x.FollowingUserId == viewerUserId.Value && x.Status == FollowStatus.Pending, cancellationToken);

        var relationshipStatus = ResolveRelationshipStatus(isOwnProfile, isBlockedByMe, hasBlockedMe, isFriend, isFollowing, isFollower, hasPendingFollowRequest, hasIncomingFollowRequest);

        var canViewProfile = isOwnProfile || (!isBlockedByMe && !hasBlockedMe &&
            await _socialGraph.CanViewAsync(viewerUserId, user.Id, user.ProfileVisibility.ToString(), cancellationToken));

        var canMessage = viewerUserId.HasValue && !isOwnProfile && !isBlockedByMe && !hasBlockedMe &&
            await _socialGraph.CanMessageAsync(viewerUserId.Value, user.Id, cancellationToken);

        var canViewJoinedEvents = isOwnProfile || (canViewProfile && await CanViewSectionAsync(viewerUserId, user, user.JoinedEventsVisibility, cancellationToken));
        var canViewCreatedEvents = isOwnProfile || (canViewProfile && await CanViewSectionAsync(viewerUserId, user, user.CreatedEventsVisibility, cancellationToken));

        var permissions = new ProfilePermissionsResponse
        {
            CanViewProfile = canViewProfile,
            CanViewPosts = canViewProfile,
            CanViewStories = canViewProfile,
            CanViewJoinedEvents = canViewJoinedEvents,
            CanViewCreatedEvents = canViewCreatedEvents,
            CanViewFollowers = canViewProfile,
            CanViewFollowing = canViewProfile,
            CanViewMutualFriends = canViewProfile && viewerUserId.HasValue && !isOwnProfile,
            CanViewBadges = canViewProfile,
            CanMessage = canMessage,
            CanFollow = !isOwnProfile && !isBlockedByMe && !hasBlockedMe && !isFollowing && !hasPendingFollowRequest && relationshipStatus is not "BlockedByMe" and not "BlockedMe",
            CanBlock = !isOwnProfile && !isBlockedByMe,
            CanReport = !isOwnProfile && !hasBlockedMe
        };

        return new ProfileContext(
            isOwnProfile,
            isBlockedByMe,
            hasBlockedMe,
            isFollowing,
            isFollower,
            isFriend,
            hasPendingFollowRequest,
            hasIncomingFollowRequest,
            relationshipStatus,
            canViewProfile,
            permissions);
    }

    private static string ResolveRelationshipStatus(
        bool isOwnProfile,
        bool isBlockedByMe,
        bool hasBlockedMe,
        bool isFriend,
        bool isFollowing,
        bool isFollower,
        bool hasPendingFollowRequest,
        bool hasIncomingFollowRequest)
    {
        if (isOwnProfile) return "Self";
        if (isBlockedByMe) return "BlockedByMe";
        if (hasBlockedMe) return "BlockedMe";
        if (hasPendingFollowRequest) return "RequestedByMe";
        if (hasIncomingFollowRequest) return "RequestedMe";
        if (isFriend) return "Friends";
        if (isFollowing && isFollower) return "Friends";
        if (isFollowing) return "Following";
        if (isFollower) return "FollowedBy";
        return "None";
    }

    private async Task<bool> CanViewSectionAsync(Guid? viewerUserId, User owner, SocialVisibility visibility, CancellationToken cancellationToken)
        => await _socialGraph.CanViewAsync(viewerUserId, owner.Id, visibility.ToString(), cancellationToken);

    private static ProfileDetailResponse BuildLimitedProfile(User user, ProfileContext context)
        => new()
        {
            UserId = user.Id,
            Username = user.Username,
            FullName = user.FullName,
            ProfileImageUrl = user.AvatarUrl,
            IsPrivate = user.ProfileVisibility == SocialVisibility.Private,
            CanViewProfile = false,
            RelationshipStatus = context.RelationshipStatus,
            IsBlockedByMe = context.IsBlockedByMe,
            HasBlockedMe = context.HasBlockedMe,
            HasIncomingFollowRequest = context.HasIncomingFollowRequest,
            Message = context.HasBlockedMe ? "Bu profile erisemezsiniz." : "Bu profil gizli.",
            Permissions = new ProfilePermissionsResponse
            {
                CanViewProfile = false,
                CanFollow = context.Permissions.CanFollow,
                CanMessage = false
            }
        };

    private async Task<ProfileStatsResponse> BuildStatsAsync(User user, ProfileContext context, CancellationToken cancellationToken)
    {
        var followerCount = await _follows.Query().AsNoTracking().CountAsync(x => x.FollowingUserId == user.Id && x.Status == FollowStatus.Accepted, cancellationToken);
        var followingCount = await _follows.Query().AsNoTracking().CountAsync(x => x.FollowerUserId == user.Id && x.Status == FollowStatus.Accepted, cancellationToken);
        var friendCount = await _follows.Query().AsNoTracking().CountAsync(x =>
            x.FollowerUserId == user.Id && x.Status == FollowStatus.Accepted &&
            _follows.Query().Any(y => y.FollowerUserId == x.FollowingUserId && y.FollowingUserId == user.Id && y.Status == FollowStatus.Accepted), cancellationToken);

        var now = _dateTimeProvider.UtcNow;
        var postCount = await _posts.Query().AsNoTracking().CountAsync(x => x.AuthorUserId == user.Id, cancellationToken);
        var storyCount = await _stories.Query().AsNoTracking().CountAsync(x => x.AuthorUserId == user.Id && x.ExpiresAt > now, cancellationToken);
        var clubIds = await GetClubIdsForUserAsync(user.Id, cancellationToken);
        var badges = await _badgeService.GetUserBadgesAsync(user.Id, includeUnearned: false, cancellationToken);
        var joinedIds = _eventParticipants.Query().AsNoTracking()
            .Where(x => x.UserId == user.Id && x.Status == EventParticipantStatus.Approved)
            .Select(x => x.EventId);
        var activeEventsCount = await _events.Query().AsNoTracking()
            .CountAsync(x => joinedIds.Contains(x.Id) && x.StartDate >= now && x.Status == EventStatus.Published, cancellationToken);
        var pastEventsCount = await _events.Query().AsNoTracking()
            .CountAsync(x => joinedIds.Contains(x.Id) && x.StartDate < now, cancellationToken);

        return new ProfileStatsResponse
        {
            FollowersCount = followerCount,
            FollowingCount = followingCount,
            FriendsCount = friendCount,
            PostsCount = context.CanViewProfile || context.IsOwnProfile ? postCount : 0,
            StoriesCount = context.CanViewProfile || context.IsOwnProfile ? storyCount : 0,
            JoinedEventsCount = user.JoinedEventCount,
            CreatedEventsCount = user.CreatedEventCount,
            ClubsCount = clubIds.Count,
            BadgesCount = badges.Count(x => x.IsEarned),
            ActiveEventsCount = activeEventsCount,
            PastEventsCount = pastEventsCount
        };
    }

    private async Task<ProfilePreviewsResponse> BuildPreviewsAsync(User user, Guid? viewerUserId, ProfileContext context, CancellationToken cancellationToken)
    {
        var previews = new ProfilePreviewsResponse();
        if (!context.CanViewProfile && !context.IsOwnProfile)
        {
            return previews;
        }

        if (context.Permissions.CanViewStories)
        {
            var now = _dateTimeProvider.UtcNow;
            previews.ActiveStories = await _stories.Query().AsNoTracking()
                .Where(x => x.AuthorUserId == user.Id && x.ExpiresAt > now)
                .OrderByDescending(x => x.CreatedAt)
                .Take(6)
                .Select(x => new StoryResponse
                {
                    Id = x.Id,
                    AuthorUserId = x.AuthorUserId,
                    Type = x.Type.ToString(),
                    Text = x.Text ?? string.Empty,
                    MediaUrl = x.MediaUrl,
                    ThumbnailUrl = x.ThumbnailUrl,
                    CreatedAt = x.CreatedAt,
                    ExpiresAt = x.ExpiresAt
                })
                .ToListAsync(cancellationToken);
        }

        if (context.Permissions.CanViewPosts)
        {
            var postsResult = await _socialService.GetUserPostsAsync(user.Id, 1, 6, cancellationToken);
            previews.RecentPosts = postsResult.Items;
        }

        if (context.Permissions.CanViewJoinedEvents)
        {
            var section = await BuildEventsSectionAsync(user, viewerUserId, cancellationToken);
            previews.UpcomingEvents = section.UpcomingJoined;
            previews.PastEvents = section.PastJoined;
        }

        if (context.Permissions.CanViewCreatedEvents)
        {
            var section = await BuildEventsSectionAsync(user, viewerUserId, cancellationToken);
            previews.CreatedEvents = section.Created;
        }

        if (context.CanViewProfile || context.IsOwnProfile)
        {
            var clubPage = await BuildClubsAsync(user, viewerUserId, 1, 6, cancellationToken);
            previews.Clubs = clubPage.Items;
        }

        if (context.Permissions.CanViewBadges)
        {
            previews.Badges = (await _badgeService.GetUserBadgesAsync(user.Id, includeUnearned: false, cancellationToken))
                .Where(x => x.IsEarned)
                .Take(6)
                .ToList();
        }

        return previews;
    }

    private async Task<List<Guid>> GetFriendIdsAsync(Guid userId, CancellationToken cancellationToken)
    {
        var following = _follows.Query().AsNoTracking()
            .Where(x => x.FollowerUserId == userId && x.Status == FollowStatus.Accepted)
            .Select(x => x.FollowingUserId);
        return await _follows.Query().AsNoTracking()
            .Where(x => x.FollowingUserId == userId && x.Status == FollowStatus.Accepted && following.Contains(x.FollowerUserId))
            .Select(x => x.FollowerUserId)
            .ToListAsync(cancellationToken);
    }

    private async Task<List<Guid>> GetClubIdsForUserAsync(Guid userId, CancellationToken cancellationToken)
    {
        var memberClubIds = await _clubMembers.Query().AsNoTracking()
            .Where(x => x.UserId == userId)
            .Select(x => x.ClubId)
            .ToListAsync(cancellationToken);
        var followClubIds = await _clubFollows.Query().AsNoTracking()
            .Where(x => x.UserId == userId)
            .Select(x => x.ClubId)
            .ToListAsync(cancellationToken);
        return memberClubIds.Concat(followClubIds).Distinct().ToList();
    }

    private async Task<IReadOnlyCollection<EventListItemResponse>> LoadEventListItemsAsync(IReadOnlyCollection<Guid> eventIds, CancellationToken cancellationToken)
    {
        if (eventIds.Count == 0) return [];
        var events = await _events.Query().AsNoTracking()
            .Include(x => x.Category)
            .Include(x => x.OrganizerUser)
            .Where(x => eventIds.Contains(x.Id))
            .ToListAsync(cancellationToken);
        return events
            .OrderBy(x => eventIds.ToList().IndexOf(x.Id))
            .Select(x => new EventListItemResponse
            {
                Id = x.Id,
                Title = x.Title,
                CategoryName = x.Category.Name,
                CategoryIconName = x.Category.IconName,
                OrganizerName = x.OrganizerUser.FullName,
                CoverImageUrl = x.CoverImageUrl,
                City = x.City,
                District = x.District,
                LocationName = x.LocationName,
                Latitude = x.Latitude,
                Longitude = x.Longitude,
                StartDate = x.StartDate,
                EndDate = x.EndDate,
                MaxParticipants = x.MaxParticipants,
                CurrentParticipants = x.CurrentParticipants,
                RemainingParticipantCount = Math.Max(0, x.MaxParticipants - x.CurrentParticipants),
                PricePerPerson = x.PricePerPerson,
                RequiresApproval = x.RequiresApproval,
                Level = x.Level.ToString(),
                Status = x.Status.ToString()
            })
            .ToList();
    }

    private async Task<IReadOnlyCollection<ClubResponse>> LoadClubResponsesAsync(IReadOnlyCollection<Guid> clubIds, Guid? viewerUserId, CancellationToken cancellationToken)
    {
        if (clubIds.Count == 0) return [];
        var clubs = await _clubs.Query().AsNoTracking()
            .Where(x => clubIds.Contains(x.Id))
            .ToListAsync(cancellationToken);
        var result = new List<ClubResponse>();
        foreach (var club in clubs.OrderBy(x => clubIds.ToList().IndexOf(x.Id)))
        {
            var memberCount = await _clubMembers.Query().AsNoTracking().CountAsync(x => x.ClubId == club.Id, cancellationToken);
            var followerCount = await _clubFollows.Query().AsNoTracking().CountAsync(x => x.ClubId == club.Id, cancellationToken);
            var isMember = viewerUserId.HasValue && await _clubMembers.Query().AsNoTracking()
                .AnyAsync(x => x.ClubId == club.Id && x.UserId == viewerUserId.Value, cancellationToken);
            var isFollowed = viewerUserId.HasValue && await _clubFollows.Query().AsNoTracking()
                .AnyAsync(x => x.ClubId == club.Id && x.UserId == viewerUserId.Value, cancellationToken);
            result.Add(new ClubResponse
            {
                Id = club.Id,
                OwnerUserId = club.OwnerUserId,
                Name = club.Name,
                Slug = club.Slug,
                Description = club.Description,
                AvatarUrl = club.AvatarUrl,
                CoverImageUrl = club.CoverImageUrl,
                Visibility = club.Visibility.ToString(),
                FollowerCount = followerCount,
                MemberCount = memberCount,
                ChatRoomId = club.ChatRoomId,
                IsFollowedByCurrentUser = isFollowed,
                IsMember = isMember
            });
        }
        return result;
    }

    private static int? CalculateAge(DateOnly? birthDate)
    {
        if (!birthDate.HasValue) return null;
        var today = DateOnly.FromDateTime(DateTime.UtcNow);
        var age = today.Year - birthDate.Value.Year;
        if (birthDate.Value > today.AddYears(-age)) age--;
        return age;
    }

    private static string? GetTrustScoreLabel(int score) => score switch
    {
        >= 90 => "Guvenilir",
        >= 75 => "Iyi",
        >= 60 => "Orta",
        _ => "Yeni"
    };

    private static string? BuildShareUrl(string? username)
        => string.IsNullOrWhiteSpace(username) ? null : $"https://vibeup.app/u/{Uri.EscapeDataString(username)}";

    private sealed record ProfileContext(
        bool IsOwnProfile,
        bool IsBlockedByMe,
        bool HasBlockedMe,
        bool IsFollowing,
        bool IsFollower,
        bool IsFriend,
        bool HasPendingFollowRequest,
        bool HasIncomingFollowRequest,
        string RelationshipStatus,
        bool CanViewProfile,
        ProfilePermissionsResponse Permissions);
}
