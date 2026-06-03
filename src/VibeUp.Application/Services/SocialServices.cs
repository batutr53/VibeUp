using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Common.Models;
using VibeUp.Application.Extensions;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public sealed class SocialGraphService : ISocialGraphService
{
    private readonly IRepository<UserFollow> _follows;
    private readonly IRepository<UserBlock> _blocks;
    private readonly IRepository<User> _users;

    public SocialGraphService(IRepository<UserFollow> follows, IRepository<UserBlock> blocks, IRepository<User> users)
    {
        _follows = follows;
        _blocks = blocks;
        _users = users;
    }

    public Task<bool> IsBlockedEitherWayAsync(Guid userId, Guid otherUserId, CancellationToken cancellationToken = default)
        => _blocks.Query().AsNoTracking().AnyAsync(x =>
            (x.BlockerUserId == userId && x.BlockedUserId == otherUserId) ||
            (x.BlockerUserId == otherUserId && x.BlockedUserId == userId), cancellationToken);

    public Task<bool> IsFollowingAsync(Guid followerUserId, Guid followingUserId, CancellationToken cancellationToken = default)
        => _follows.Query().AsNoTracking().AnyAsync(x =>
            x.FollowerUserId == followerUserId &&
            x.FollowingUserId == followingUserId &&
            x.Status == FollowStatus.Accepted, cancellationToken);

    public async Task<bool> IsFriendAsync(Guid userId, Guid otherUserId, CancellationToken cancellationToken = default)
        => await IsFollowingAsync(userId, otherUserId, cancellationToken) &&
           await IsFollowingAsync(otherUserId, userId, cancellationToken);

    public async Task<bool> CanViewAsync(Guid? viewerUserId, Guid ownerUserId, string visibility, CancellationToken cancellationToken = default)
    {
        if (viewerUserId == ownerUserId)
        {
            return true;
        }

        var parsed = EnumParser.ParseOrDefault(visibility, SocialVisibility.Public);
        return parsed switch
        {
            SocialVisibility.Public => true,
            SocialVisibility.Followers => viewerUserId.HasValue && await IsFollowingAsync(viewerUserId.Value, ownerUserId, cancellationToken),
            SocialVisibility.Friends => viewerUserId.HasValue && await IsFriendAsync(viewerUserId.Value, ownerUserId, cancellationToken),
            _ => false
        };
    }

    public async Task<bool> CanMessageAsync(Guid senderUserId, Guid recipientUserId, CancellationToken cancellationToken = default)
    {
        if (senderUserId == recipientUserId || await IsBlockedEitherWayAsync(senderUserId, recipientUserId, cancellationToken))
        {
            return false;
        }

        var recipient = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == recipientUserId && x.IsActive, cancellationToken);
        if (recipient is null)
        {
            return false;
        }

        return recipient.MessagePermission switch
        {
            MessagePermission.Everyone => true,
            MessagePermission.Followers => await IsFollowingAsync(senderUserId, recipientUserId, cancellationToken),
            MessagePermission.Friends => await IsFriendAsync(senderUserId, recipientUserId, cancellationToken),
            _ => false
        };
    }

    public async Task<string> GetRelationshipStatusAsync(Guid currentUserId, Guid targetUserId, CancellationToken cancellationToken = default)
    {
        if (await _blocks.Query().AsNoTracking().AnyAsync(x => x.BlockerUserId == currentUserId && x.BlockedUserId == targetUserId, cancellationToken))
        {
            return "BlockedByMe";
        }

        if (await _blocks.Query().AsNoTracking().AnyAsync(x => x.BlockerUserId == targetUserId && x.BlockedUserId == currentUserId, cancellationToken))
        {
            return "BlockedMe";
        }

        var outgoing = await _follows.Query().AsNoTracking()
            .FirstOrDefaultAsync(x => x.FollowerUserId == currentUserId && x.FollowingUserId == targetUserId, cancellationToken);
        var incoming = await _follows.Query().AsNoTracking()
            .FirstOrDefaultAsync(x => x.FollowerUserId == targetUserId && x.FollowingUserId == currentUserId, cancellationToken);

        if (outgoing?.Status == FollowStatus.Pending)
        {
            return "RequestedByMe";
        }

        if (incoming?.Status == FollowStatus.Pending)
        {
            return "RequestedMe";
        }

        var outgoingAccepted = outgoing?.Status == FollowStatus.Accepted;
        var incomingAccepted = incoming?.Status == FollowStatus.Accepted;

        if (outgoingAccepted && incomingAccepted)
        {
            return "Friends";
        }

        if (outgoingAccepted)
        {
            return "Following";
        }

        if (incomingAccepted)
        {
            return "FollowedBy";
        }

        return "None";
    }
}

public sealed class SocialService : ServiceBase, ISocialService
{
    private readonly IRepository<User> _users;
    private readonly IRepository<UserFollow> _follows;
    private readonly IRepository<UserBlock> _blocks;
    private readonly IRepository<Post> _posts;
    private readonly IRepository<PostMedia> _postMedia;
    private readonly IRepository<PostLike> _postLikes;
    private readonly IRepository<PostSave> _postSaves;
    private readonly IRepository<PostShare> _postShares;
    private readonly IRepository<PostComment> _postComments;
    private readonly IRepository<Story> _stories;
    private readonly IRepository<StoryView> _storyViews;
    private readonly IRepository<StoryReaction> _storyReactions;
    private readonly IRepository<Club> _clubs;
    private readonly IRepository<ClubFollow> _clubFollows;
    private readonly IRepository<ClubFavorite> _clubFavorites;
    private readonly IRepository<ClubMember> _clubMembers;
    private readonly IRepository<ClubJoinRequest> _clubJoinRequests;
    private readonly IRepository<ClubPoll> _clubPolls;
    private readonly IRepository<ClubPollOption> _clubPollOptions;
    private readonly IRepository<ClubPollVote> _clubPollVotes;
    private readonly IRepository<Event> _events;
    private readonly IRepository<EventParticipant> _eventParticipants;
    private readonly IRepository<EventWaitlistEntry> _eventWaitlistEntries;
    private readonly IRepository<ChatRoom> _chatRooms;
    private readonly IRepository<ChatMember> _chatMembers;
    private readonly IRepository<Notification> _notifications;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly ISocialGraphService _socialGraph;
    private readonly IPrivacyService _privacyService;
    private readonly IChatService _chatService;
    private readonly INotificationSender _notificationSender;
    private readonly IGamificationEventHandler _gamificationEventHandler;
    private readonly IStoryService _storyService;
    private readonly IEntitlementService _entitlementService;

    public SocialService(
        IRepository<User> users,
        IRepository<UserFollow> follows,
        IRepository<UserBlock> blocks,
        IRepository<Post> posts,
        IRepository<PostMedia> postMedia,
        IRepository<PostLike> postLikes,
        IRepository<PostSave> postSaves,
        IRepository<PostShare> postShares,
        IRepository<PostComment> postComments,
        IRepository<Story> stories,
        IRepository<StoryView> storyViews,
        IRepository<StoryReaction> storyReactions,
        IRepository<Club> clubs,
        IRepository<ClubFollow> clubFollows,
        IRepository<ClubFavorite> clubFavorites,
        IRepository<ClubMember> clubMembers,
        IRepository<ClubJoinRequest> clubJoinRequests,
        IRepository<ClubPoll> clubPolls,
        IRepository<ClubPollOption> clubPollOptions,
        IRepository<ClubPollVote> clubPollVotes,
        IRepository<Event> events,
        IRepository<EventParticipant> eventParticipants,
        IRepository<EventWaitlistEntry> eventWaitlistEntries,
        IRepository<ChatRoom> chatRooms,
        IRepository<ChatMember> chatMembers,
        IRepository<Notification> notifications,
        IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService,
        IDateTimeProvider dateTimeProvider,
        ISocialGraphService socialGraph,
        IPrivacyService privacyService,
        IChatService chatService,
        INotificationSender notificationSender,
        IGamificationEventHandler gamificationEventHandler,
        IStoryService storyService,
        IEntitlementService entitlementService)
    {
        _users = users;
        _follows = follows;
        _blocks = blocks;
        _posts = posts;
        _postMedia = postMedia;
        _postLikes = postLikes;
        _postSaves = postSaves;
        _postShares = postShares;
        _postComments = postComments;
        _stories = stories;
        _storyViews = storyViews;
        _storyReactions = storyReactions;
        _clubs = clubs;
        _clubFollows = clubFollows;
        _clubFavorites = clubFavorites;
        _clubMembers = clubMembers;
        _clubJoinRequests = clubJoinRequests;
        _clubPolls = clubPolls;
        _clubPollOptions = clubPollOptions;
        _clubPollVotes = clubPollVotes;
        _events = events;
        _eventParticipants = eventParticipants;
        _eventWaitlistEntries = eventWaitlistEntries;
        _chatRooms = chatRooms;
        _chatMembers = chatMembers;
        _notifications = notifications;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
        _socialGraph = socialGraph;
        _privacyService = privacyService;
        _chatService = chatService;
        _notificationSender = notificationSender;
        _gamificationEventHandler = gamificationEventHandler;
        _storyService = storyService;
        _entitlementService = entitlementService;
    }

    public async Task<RelationshipResponse> FollowAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        if (currentUserId == userId)
        {
            throw new BusinessException("Kendinizi takip edemezsiniz.");
        }

        var target = await GetActiveUserAsync(userId, cancellationToken);
        if (await _socialGraph.IsBlockedEitherWayAsync(currentUserId, userId, cancellationToken))
        {
            throw new ForbiddenException("Bu kullanici ile etkilesime izin verilmiyor.");
        }

        var existing = await _follows.Query().FirstOrDefaultAsync(x => x.FollowerUserId == currentUserId && x.FollowingUserId == userId, cancellationToken);
        var status = target.ProfileVisibility == SocialVisibility.Public ? FollowStatus.Accepted : FollowStatus.Pending;
        if (existing is null)
        {
            await _follows.AddAsync(new UserFollow
            {
                FollowerUserId = currentUserId,
                FollowingUserId = userId,
                Status = status,
                RequestedAt = _dateTimeProvider.UtcNow,
                RespondedAt = status == FollowStatus.Accepted ? _dateTimeProvider.UtcNow : null
            }, cancellationToken);
        }
        else
        {
            existing.Status = status;
            existing.RequestedAt = _dateTimeProvider.UtcNow;
            existing.RespondedAt = status == FollowStatus.Accepted ? _dateTimeProvider.UtcNow : null;
        }

        await NotifyAsync(
            userId,
            status == FollowStatus.Accepted ? "Yeni takipci" : "Takip istegi",
            status == FollowStatus.Accepted ? "Sizi takip etmeye basladi." : "Size takip istegi gonderdi.",
            status == FollowStatus.Accepted ? "NewFollower" : "FollowRequest",
            new Dictionary<string, string>
            {
                ["userId"] = currentUserId.ToString(),
                ["followRequestId"] = existing?.Id.ToString() ?? string.Empty
            },
            cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        if (status == FollowStatus.Accepted)
        {
            await _gamificationEventHandler.OnUserFollowedAsync(userId, currentUserId, cancellationToken);
        }
        return await BuildRelationshipAsync(currentUserId, userId, cancellationToken);
    }

    public async Task<RelationshipResponse> UnfollowAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var existing = await _follows.Query().FirstOrDefaultAsync(x => x.FollowerUserId == currentUserId && x.FollowingUserId == userId, cancellationToken);
        if (existing is not null)
        {
            _follows.Delete(existing);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }
        return await BuildRelationshipAsync(currentUserId, userId, cancellationToken);
    }

    public async Task<RelationshipResponse> RemoveFollowerAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var existing = await _follows.Query().FirstOrDefaultAsync(x => x.FollowerUserId == userId && x.FollowingUserId == currentUserId, cancellationToken);
        if (existing is not null)
        {
            _follows.Delete(existing);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }
        return await BuildRelationshipAsync(currentUserId, userId, cancellationToken);
    }

    public async Task<RelationshipResponse> AcceptFollowRequestAsync(Guid requestId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var request = await _follows.Query().FirstOrDefaultAsync(x => x.Id == requestId && x.FollowingUserId == currentUserId, cancellationToken)
            ?? throw new NotFoundException("Takip istegi bulunamadi.");
        request.Status = FollowStatus.Accepted;
        request.RespondedAt = _dateTimeProvider.UtcNow;
        await NotifyAsync(
            request.FollowerUserId,
            "Takip istegi kabul edildi",
            "Takip isteginiz kabul edildi.",
            "FollowAccepted",
            new Dictionary<string, string> { ["userId"] = currentUserId.ToString() },
            cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _gamificationEventHandler.OnUserFollowedAsync(currentUserId, request.FollowerUserId, cancellationToken);
        return await BuildRelationshipAsync(currentUserId, request.FollowerUserId, cancellationToken);
    }

    public async Task<RelationshipResponse> RejectFollowRequestAsync(Guid requestId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var request = await _follows.Query().FirstOrDefaultAsync(x => x.Id == requestId && x.FollowingUserId == currentUserId, cancellationToken)
            ?? throw new NotFoundException("Takip istegi bulunamadi.");
        request.Status = FollowStatus.Rejected;
        request.RespondedAt = _dateTimeProvider.UtcNow;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await BuildRelationshipAsync(currentUserId, request.FollowerUserId, cancellationToken);
    }

    public async Task<IReadOnlyCollection<FollowRequestResponse>> GetPendingFollowRequestsAsync(CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        return await _follows.Query().AsNoTracking()
            .Include(x => x.FollowerUser)
            .Include(x => x.FollowingUser)
            .Where(x => x.FollowingUserId == currentUserId && x.Status == FollowStatus.Pending)
            .OrderByDescending(x => x.RequestedAt)
            .Select(x => new FollowRequestResponse
            {
                Id = x.Id,
                FollowerUserId = x.FollowerUserId,
                FollowerFullName = x.FollowerUser.FullName,
                FollowerAvatarUrl = x.FollowerUser.AvatarUrl,
                FollowingUserId = x.FollowingUserId,
                FollowingFullName = x.FollowingUser.FullName,
                FollowingAvatarUrl = x.FollowingUser.AvatarUrl,
                Status = x.Status.ToString(),
                RequestedAt = x.RequestedAt
            })
            .ToListAsync(cancellationToken);
    }

    public async Task<IReadOnlyCollection<FollowRequestResponse>> GetSentFollowRequestsAsync(CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        return await _follows.Query().AsNoTracking()
            .Include(x => x.FollowerUser)
            .Include(x => x.FollowingUser)
            .Where(x => x.FollowerUserId == currentUserId && x.Status == FollowStatus.Pending)
            .OrderByDescending(x => x.RequestedAt)
            .Select(x => new FollowRequestResponse
            {
                Id = x.Id,
                FollowerUserId = x.FollowerUserId,
                FollowerFullName = x.FollowerUser.FullName,
                FollowerAvatarUrl = x.FollowerUser.AvatarUrl,
                FollowingUserId = x.FollowingUserId,
                FollowingFullName = x.FollowingUser.FullName,
                FollowingAvatarUrl = x.FollowingUser.AvatarUrl,
                Status = x.Status.ToString(),
                RequestedAt = x.RequestedAt
            })
            .ToListAsync(cancellationToken);
    }

    public async Task<RelationshipResponse> CancelFollowRequestAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var pending = await _follows.Query()
            .FirstOrDefaultAsync(x => x.FollowerUserId == currentUserId && x.FollowingUserId == userId && x.Status == FollowStatus.Pending, cancellationToken)
            ?? throw new NotFoundException("Bekleyen takip istegi bulunamadi.");

        _follows.Delete(pending);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await BuildRelationshipAsync(currentUserId, userId, cancellationToken);
    }

    public async Task<PagedResult<SocialConnectionResponse>> GetFollowersAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var currentUserId = _currentUserService.UserId;
        var owner = await GetActiveUserAsync(userId, cancellationToken);
        var permissions = await _privacyService.GetProfilePermissionsAsync(currentUserId, owner, cancellationToken);
        if (!permissions.CanViewProfile && currentUserId != userId)
        {
            throw new ForbiddenException("Bu profilin takipcilerine erisiminiz yok.");
        }

        var query = _follows.Query().AsNoTracking()
            .Include(x => x.FollowerUser)
            .Where(x => x.FollowingUserId == userId && x.Status == FollowStatus.Accepted)
            .OrderByDescending(x => x.RespondedAt ?? x.RequestedAt);

        var totalCount = await query.CountAsync(cancellationToken);
        var follows = await query.Skip((page - 1) * pageSize).Take(pageSize).ToListAsync(cancellationToken);
        return new PagedResult<SocialConnectionResponse>
        {
            Items = await MapConnectionsAsync(follows.Select(x => (x.FollowerUserId, x.FollowerUser)).ToList(), currentUserId, cancellationToken),
            Page = page,
            PageSize = pageSize,
            TotalCount = totalCount
        };
    }

    public async Task<PagedResult<SocialConnectionResponse>> GetFollowingAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var currentUserId = _currentUserService.UserId;
        var owner = await GetActiveUserAsync(userId, cancellationToken);
        var permissions = await _privacyService.GetProfilePermissionsAsync(currentUserId, owner, cancellationToken);
        if (!permissions.CanViewProfile && currentUserId != userId)
        {
            throw new ForbiddenException("Bu profilin takip ettiklerine erisiminiz yok.");
        }

        var query = _follows.Query().AsNoTracking()
            .Include(x => x.FollowingUser)
            .Where(x => x.FollowerUserId == userId && x.Status == FollowStatus.Accepted)
            .OrderByDescending(x => x.RespondedAt ?? x.RequestedAt);

        var totalCount = await query.CountAsync(cancellationToken);
        var follows = await query.Skip((page - 1) * pageSize).Take(pageSize).ToListAsync(cancellationToken);
        return new PagedResult<SocialConnectionResponse>
        {
            Items = await MapConnectionsAsync(follows.Select(x => (x.FollowingUserId, x.FollowingUser)).ToList(), currentUserId, cancellationToken),
            Page = page,
            PageSize = pageSize,
            TotalCount = totalCount
        };
    }

    public async Task<IReadOnlyCollection<ConnectionSuggestionResponse>> GetConnectionSuggestionsAsync(int limit = 12, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var safeLimit = Math.Clamp(limit, 1, 30);
        var follows = await _follows.Query().AsNoTracking()
            .Where(x => x.Status == FollowStatus.Accepted)
            .Select(x => new { x.FollowerUserId, x.FollowingUserId })
            .ToListAsync(cancellationToken);
        var myFollowing = follows.Where(x => x.FollowerUserId == currentUserId).Select(x => x.FollowingUserId).ToHashSet();
        var myFriends = myFollowing.Where(id => follows.Any(x => x.FollowerUserId == id && x.FollowingUserId == currentUserId)).ToHashSet();
        var blocked = (await BlockedIds(currentUserId).ToListAsync(cancellationToken)).ToHashSet();
        var myEventIds = await _eventParticipants.Query().AsNoTracking()
            .Where(x => x.UserId == currentUserId && x.Status == EventParticipantStatus.Approved)
            .Select(x => x.EventId)
            .ToListAsync(cancellationToken);
        var sharedEventCounts = await _eventParticipants.Query().AsNoTracking()
            .Where(x => x.UserId != currentUserId && x.Status == EventParticipantStatus.Approved && myEventIds.Contains(x.EventId))
            .GroupBy(x => x.UserId)
            .Select(x => new { UserId = x.Key, Count = x.Select(p => p.EventId).Distinct().Count() })
            .ToDictionaryAsync(x => x.UserId, x => x.Count, cancellationToken);
        var candidates = await _users.Query().AsNoTracking()
            .Where(x => x.IsActive && x.Id != currentUserId && !myFollowing.Contains(x.Id) && !blocked.Contains(x.Id))
            .Take(150)
            .ToListAsync(cancellationToken);

        return candidates
            .Select(user =>
            {
                var theirFollowing = follows.Where(x => x.FollowerUserId == user.Id).Select(x => x.FollowingUserId).ToHashSet();
                var theirFriends = theirFollowing.Where(id => follows.Any(x => x.FollowerUserId == id && x.FollowingUserId == user.Id));
                var mutual = theirFriends.Count(myFriends.Contains);
                var sharedEvents = sharedEventCounts.GetValueOrDefault(user.Id);
                var reason = mutual > 0
                    ? $"{mutual} ortak arkadas"
                    : sharedEvents > 0
                        ? $"{sharedEvents} ortak etkinlik"
                        : "VibeUp toplulugundan yeni baglanti";
                return new { User = user, Mutual = mutual, SharedEvents = sharedEvents, Reason = reason };
            })
            .OrderByDescending(x => x.Mutual * 4 + x.SharedEvents * 3)
            .ThenByDescending(x => x.User.Rating)
            .ThenBy(x => x.User.FullName)
            .Take(safeLimit)
            .Select(x => new ConnectionSuggestionResponse
            {
                UserId = x.User.Id,
                FullName = x.User.FullName,
                Username = x.User.Username,
                AvatarUrl = x.User.AvatarUrl,
                MutualFriendCount = x.Mutual,
                SharedEventCount = x.SharedEvents,
                Reason = x.Reason
            })
            .ToList();
    }

    public async Task<IReadOnlyCollection<ConnectionSuggestionResponse>> GetPostEventConnectionsAsync(Guid? eventId = null, int limit = 12, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var safeLimit = Math.Clamp(limit, 1, 30);
        var completedEventIds = _events.Query().AsNoTracking()
            .Where(x => x.Status == EventStatus.Completed || x.EndDate <= _dateTimeProvider.UtcNow)
            .Select(x => x.Id);
        var myCompletedEvents = _eventParticipants.Query().AsNoTracking()
            .Where(x => x.UserId == currentUserId && x.Status == EventParticipantStatus.Approved && completedEventIds.Contains(x.EventId));
        if (eventId.HasValue)
        {
            myCompletedEvents = myCompletedEvents.Where(x => x.EventId == eventId.Value);
        }
        var myEventIds = await myCompletedEvents.Select(x => x.EventId).ToListAsync(cancellationToken);
        if (myEventIds.Count == 0) return Array.Empty<ConnectionSuggestionResponse>();
        var blockedIds = BlockedIds(currentUserId);
        var existingFollowingIds = _follows.Query().Where(x => x.FollowerUserId == currentUserId && x.Status == FollowStatus.Accepted).Select(x => x.FollowingUserId);
        return await _eventParticipants.Query().AsNoTracking()
            .Where(x => x.UserId != currentUserId &&
                        x.Status == EventParticipantStatus.Approved &&
                        myEventIds.Contains(x.EventId) &&
                        !blockedIds.Contains(x.UserId) &&
                        !existingFollowingIds.Contains(x.UserId))
            .GroupBy(x => new { x.UserId, x.User.FullName, x.User.Username, x.User.AvatarUrl })
            .Select(x => new ConnectionSuggestionResponse
            {
                UserId = x.Key.UserId,
                FullName = x.Key.FullName,
                Username = x.Key.Username,
                AvatarUrl = x.Key.AvatarUrl,
                SharedEventCount = x.Select(p => p.EventId).Distinct().Count(),
                Reason = x.Select(p => p.EventId).Distinct().Count() + " tamamlanan ortak etkinlik"
            })
            .OrderByDescending(x => x.SharedEventCount)
            .ThenBy(x => x.FullName)
            .Take(safeLimit)
            .ToListAsync(cancellationToken);
    }

    public async Task<RelationshipResponse> BlockAsync(Guid userId, BlockUserRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        if (currentUserId == userId)
        {
            throw new BusinessException("Kendinizi engelleyemezsiniz.");
        }

        await GetActiveUserAsync(userId, cancellationToken);
        if (!await _blocks.Query().AnyAsync(x => x.BlockerUserId == currentUserId && x.BlockedUserId == userId, cancellationToken))
        {
            await _blocks.AddAsync(new UserBlock { BlockerUserId = currentUserId, BlockedUserId = userId, Reason = request.Reason }, cancellationToken);
        }

        var follows = await _follows.Query()
            .Where(x => (x.FollowerUserId == currentUserId && x.FollowingUserId == userId) || (x.FollowerUserId == userId && x.FollowingUserId == currentUserId))
            .ToListAsync(cancellationToken);
        foreach (var follow in follows)
        {
            _follows.Delete(follow);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await BuildRelationshipAsync(currentUserId, userId, cancellationToken);
    }

    public async Task<RelationshipResponse> UnblockAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var existing = await _blocks.Query().FirstOrDefaultAsync(x => x.BlockerUserId == currentUserId && x.BlockedUserId == userId, cancellationToken);
        if (existing is not null)
        {
            _blocks.Delete(existing);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }
        return await BuildRelationshipAsync(currentUserId, userId, cancellationToken);
    }

    public async Task<IReadOnlyCollection<UserResponse>> GetBlockedUsersAsync(CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var users = await _blocks.Query().AsNoTracking()
            .Include(x => x.BlockedUser)
            .Where(x => x.BlockerUserId == currentUserId)
            .Select(x => x.BlockedUser)
            .ToListAsync(cancellationToken);
        return users.Select(x => SocialMapping.ToUserResponse(
            x,
            relationshipStatus: "BlockedByMe",
            isBlockedByCurrentUser: true,
            permissions: ProfilePermissionsSnapshot.Blocked(blockedByMe: true, blockedMe: false))).ToList();
    }

    public async Task<PagedResult<PostResponse>> GetFeedAsync(int page, int pageSize, string scope = "network", string sort = "personalized", string? category = null, string? city = null, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var currentUser = await _users.Query().AsNoTracking().FirstAsync(x => x.Id == currentUserId, cancellationToken);
        var interestNames = currentUser.Interests
            .Split(new[] { ',', '|', ';' }, StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries)
            .ToList();
        var profileCity = currentUser.City.Trim().ToLower();
        var isAdmin = string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase);
        var followingIds = _follows.Query()
            .Where(x => x.FollowerUserId == currentUserId && x.Status == FollowStatus.Accepted)
            .Select(x => x.FollowingUserId);
        var friendIds = _follows.Query()
            .Where(x => x.FollowerUserId == currentUserId && x.Status == FollowStatus.Accepted &&
                _follows.Query().Any(r => r.FollowerUserId == x.FollowingUserId && r.FollowingUserId == currentUserId && r.Status == FollowStatus.Accepted))
            .Select(x => x.FollowingUserId);
        var blockedIds = BlockedIds(currentUserId);
        var joinedEventIds = _chatMembers.Query()
            .Where(x => x.UserId == currentUserId && x.LeftAt == null && x.ChatRoom.EventId.HasValue)
            .Select(x => x.ChatRoom.EventId!.Value);
        var clubIds = _clubFollows.Query().Where(x => x.UserId == currentUserId).Select(x => x.ClubId);

        var query = _posts.Query().AsNoTracking()
            .Include(x => x.AuthorUser)
            .Include(x => x.Event).ThenInclude(x => x!.Category)
            .Include(x => x.Club)
            .Include(x => x.Media)
            .Where(x => !blockedIds.Contains(x.AuthorUserId));

        query = scope.ToLowerInvariant() switch
        {
            "everyone" or "all" => query,
            "public" => query.Where(x => x.Visibility == SocialVisibility.Public),
            "friends" => query.Where(x => x.AuthorUserId == currentUserId || friendIds.Contains(x.AuthorUserId)),
            _ => query.Where(x => x.AuthorUserId == currentUserId || followingIds.Contains(x.AuthorUserId) || (x.ClubId.HasValue && clubIds.Contains(x.ClubId.Value)) || (x.EventId.HasValue && joinedEventIds.Contains(x.EventId.Value)))
        };

        if (!string.IsNullOrWhiteSpace(category))
        {
            query = query.Where(x => x.Event != null && x.Event.Category.Name == category);
        }
        if (!string.IsNullOrWhiteSpace(city))
        {
            var normalizedCity = city.Trim().ToLower();
            query = query.Where(x => x.Event != null && x.Event.LocationName.ToLower().Contains(normalizedCity));
        }

        var personalized = query.OrderByDescending(x =>
                (x.AuthorUserId == currentUserId ? 1000 : 0) +
                (followingIds.Contains(x.AuthorUserId) ? 120 : 0) +
                (friendIds.Contains(x.AuthorUserId) ? 100 : 0) +
                (x.ClubId.HasValue && clubIds.Contains(x.ClubId.Value) ? 60 : 0) +
                (x.EventId.HasValue && joinedEventIds.Contains(x.EventId.Value) ? 70 : 0) +
                (x.Event != null && interestNames.Contains(x.Event.Category.Name) ? 80 : 0) +
                (x.Event != null && profileCity != string.Empty && x.Event.LocationName.ToLower().Contains(profileCity) ? 40 : 0) +
                (x.LikeCount * 2) + (x.CommentCount * 3) + (x.ShareCount * 4) + x.SaveCount)
            .ThenByDescending(x => x.CreatedAt);
        var ordered = sort.ToLowerInvariant() switch
        {
            "new" or "latest" => query.OrderByDescending(x => x.CreatedAt),
            "popular" => query.OrderByDescending(x => (x.LikeCount * 2) + (x.CommentCount * 3) + (x.ShareCount * 4) + x.SaveCount).ThenByDescending(x => x.CreatedAt),
            _ => personalized
        };
        var raw = await ordered
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .ToListAsync(cancellationToken);

        var visible = new List<PostResponse>();
        foreach (var post in raw)
        {
            if ((isAdmin && (scope.Equals("all", StringComparison.OrdinalIgnoreCase) || scope.Equals("everyone", StringComparison.OrdinalIgnoreCase)))
                || await CanViewPostAsync(currentUserId, post, cancellationToken))
            {
                visible.Add(await MapPostAsync(post, currentUserId, cancellationToken));
            }
        }

        return new PagedResult<PostResponse> { Items = visible, Page = page, PageSize = pageSize, TotalCount = await query.CountAsync(cancellationToken) };
    }

    public async Task<PagedResult<PostResponse>> GetUserPostsAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var currentUserId = _currentUserService.UserId;
        var owner = await GetActiveUserAsync(userId, cancellationToken);
        var permissions = await _privacyService.GetProfilePermissionsAsync(currentUserId, owner, cancellationToken);
        if (!permissions.CanViewPosts && currentUserId != userId)
        {
            throw new ForbiddenException("Bu kullanicinin gonderilerine erisiminiz yok.");
        }

        var query = _posts.Query().AsNoTracking()
            .Include(x => x.AuthorUser)
            .Include(x => x.Event)
            .Include(x => x.Club)
            .Include(x => x.Media)
            .Where(x => x.AuthorUserId == userId)
            .OrderByDescending(x => x.CreatedAt);

        var raw = await query.Skip((page - 1) * pageSize).Take(pageSize).ToListAsync(cancellationToken);
        var items = new List<PostResponse>();
        foreach (var post in raw)
        {
            if (await CanViewPostAsync(currentUserId, post, cancellationToken))
            {
                items.Add(await MapPostAsync(post, currentUserId, cancellationToken));
            }
        }

        return new PagedResult<PostResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = await query.CountAsync(cancellationToken) };
    }

    public async Task<PostResponse> GetPostByIdAsync(Guid postId, CancellationToken cancellationToken = default)
    {
        var currentUserId = _currentUserService.UserId;
        var post = await LoadPostAsync(postId, cancellationToken);
        await EnsureCanViewPostAsync(currentUserId, post, cancellationToken);
        return await MapPostAsync(post, currentUserId, cancellationToken);
    }

    public async Task<PagedResult<PostCommentResponse>> GetPostCommentsAsync(Guid postId, int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var currentUserId = _currentUserService.UserId;
        var post = await LoadPostAsync(postId, cancellationToken);
        await EnsureCanViewPostAsync(currentUserId, post, cancellationToken);

        var query = _postComments.Query().AsNoTracking()
            .Include(x => x.User)
            .Where(x => x.PostId == postId)
            .OrderBy(x => x.CreatedAt);

        var comments = await query.Skip((page - 1) * pageSize).Take(pageSize).ToListAsync(cancellationToken);
        var items = comments.Select(comment => new PostCommentResponse
        {
            Id = comment.Id,
            PostId = comment.PostId,
            UserId = comment.UserId,
            FullName = comment.User.FullName,
            AvatarUrl = comment.User.AvatarUrl,
            Text = comment.Text,
            ParentCommentId = comment.ParentCommentId,
            CreatedAt = comment.CreatedAt
        }).ToList();

        return new PagedResult<PostCommentResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = await query.CountAsync(cancellationToken) };
    }

    public async Task<PagedResult<PostLikeUserResponse>> GetPostLikesAsync(Guid postId, int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var post = await LoadPostAsync(postId, cancellationToken);
        await EnsureCanViewPostAsync(currentUserId, post, cancellationToken);
        var blockedIds = BlockedIds(currentUserId);

        var query = _postLikes.Query().AsNoTracking()
            .Include(x => x.User)
            .Where(x => x.PostId == postId && !blockedIds.Contains(x.UserId))
            .OrderByDescending(x => x.CreatedAt);

        var likes = await query.Skip((page - 1) * pageSize).Take(pageSize).ToListAsync(cancellationToken);
        var items = new List<PostLikeUserResponse>();
        foreach (var like in likes)
        {
            items.Add(new PostLikeUserResponse
            {
                UserId = like.UserId,
                FullName = like.User.FullName,
                AvatarUrl = like.User.AvatarUrl,
                RelationshipStatus = like.UserId == currentUserId ? "Self" : await _socialGraph.GetRelationshipStatusAsync(currentUserId, like.UserId, cancellationToken),
                LikedAt = like.CreatedAt
            });
        }

        return new PagedResult<PostLikeUserResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = await query.CountAsync(cancellationToken) };
    }

    public async Task<PostResponse> CreatePostAsync(CreatePostRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        await _entitlementService.EnsureUsageAvailableAsync(currentUserId, PremiumFeatureCodes.PostMonthlyLimit, 1, null, cancellationToken);
        if (string.IsNullOrWhiteSpace(request.Text) && request.Media.Count == 0 && request.EventId is null)
        {
            throw new BusinessException("Gonderi icin metin, medya veya etkinlik baglantisi gereklidir.");
        }

        var post = new Post
        {
            AuthorUserId = currentUserId,
            Text = request.Text.Trim(),
            Visibility = EnumParser.ParseOrDefault(request.Visibility, SocialVisibility.Public),
            EventId = request.EventId,
            ClubId = request.ClubId
        };
        await _posts.AddAsync(post, cancellationToken);
        var order = 0;
        foreach (var media in request.Media.Take(10))
        {
            await _postMedia.AddAsync(new PostMedia
            {
                PostId = post.Id,
                Type = EnumParser.ParseOrDefault(media.Type, SocialMediaType.Image),
                Url = media.Url,
                ThumbnailUrl = media.ThumbnailUrl,
                DisplayOrder = order++
            }, cancellationToken);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _entitlementService.ConsumeUsageAsync(currentUserId, PremiumFeatureCodes.PostMonthlyLimit, 1, null, cancellationToken);
        await _gamificationEventHandler.OnPostCreatedAsync(currentUserId, post.Id, cancellationToken);
        return await MapPostAsync(await LoadPostAsync(post.Id, cancellationToken), currentUserId, cancellationToken);
    }

    public async Task<PostResponse> UpdatePostAsync(Guid postId, UpdatePostRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var post = await LoadPostAsync(postId, cancellationToken);
        if (post.AuthorUserId != currentUserId)
        {
            throw new ForbiddenException("Yalnizca kendi gonderinizi duzenleyebilirsiniz.");
        }
        if (string.IsNullOrWhiteSpace(request.Text) && post.Media.Count == 0 && post.EventId is null)
        {
            throw new BusinessException("Gonderi icin metin, medya veya etkinlik baglantisi gereklidir.");
        }

        post.Text = request.Text.Trim();
        post.Visibility = EnumParser.ParseOrDefault(request.Visibility, post.Visibility);
        _posts.Update(post);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await MapPostAsync(post, currentUserId, cancellationToken);
    }

    public async Task DeletePostAsync(Guid postId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var post = await LoadPostAsync(postId, cancellationToken);
        if (post.AuthorUserId != currentUserId)
        {
            throw new ForbiddenException("Yalnizca kendi gonderinizi silebilirsiniz.");
        }

        _posts.Delete(post);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public Task<PostResponse> LikePostAsync(Guid postId, CancellationToken cancellationToken = default)
        => TogglePostMarkerAsync(postId, true, "like", cancellationToken);

    public Task<PostResponse> UnlikePostAsync(Guid postId, CancellationToken cancellationToken = default)
        => TogglePostMarkerAsync(postId, false, "like", cancellationToken);

    public async Task<PostCommentResponse> CommentPostAsync(Guid postId, CreatePostCommentRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var post = await LoadPostAsync(postId, cancellationToken);
        await EnsureCanViewPostAsync(currentUserId, post, cancellationToken);
        if (string.IsNullOrWhiteSpace(request.Text))
        {
            throw new BusinessException("Yorum bos olamaz.");
        }
        if (request.ParentCommentId.HasValue &&
            !await _postComments.Query().AnyAsync(x => x.Id == request.ParentCommentId.Value && x.PostId == postId, cancellationToken))
        {
            throw new BusinessException("Yanit verilen yorum bu gonderiye ait degil.");
        }

        var parentComment = request.ParentCommentId.HasValue
            ? await _postComments.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == request.ParentCommentId.Value, cancellationToken)
            : null;
        var comment = new PostComment { PostId = postId, UserId = currentUserId, ParentCommentId = request.ParentCommentId, Text = request.Text.Trim() };
        await _postComments.AddAsync(comment, cancellationToken);
        post.CommentCount++;
        await NotifyAsync(
            post.AuthorUserId,
            "Gonderine yorum geldi",
            request.Text.Trim(),
            "PostCommented",
            new Dictionary<string, string> { ["postId"] = postId.ToString() },
            cancellationToken);
        if (parentComment is not null && parentComment.UserId != currentUserId && parentComment.UserId != post.AuthorUserId)
        {
            await NotifyAsync(
                parentComment.UserId,
                "Yorumuna yanit geldi",
                request.Text.Trim(),
                "PostCommentReplied",
                new Dictionary<string, string> { ["postId"] = postId.ToString(), ["commentId"] = comment.Id.ToString() },
                cancellationToken);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await MapCommentAsync(comment.Id, cancellationToken);
    }

    public async Task DeletePostCommentAsync(Guid postId, Guid commentId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var comment = await _postComments.Query().Include(x => x.Post).FirstOrDefaultAsync(x => x.Id == commentId && x.PostId == postId, cancellationToken)
            ?? throw new NotFoundException("Yorum bulunamadi.");
        if (comment.UserId != currentUserId)
        {
            throw new ForbiddenException("Yalnizca kendi yorumunuzu silebilirsiniz.");
        }

        var replies = await _postComments.Query().Where(x => x.ParentCommentId == comment.Id).ToListAsync(cancellationToken);
        foreach (var reply in replies)
        {
            _postComments.Delete(reply);
        }
        _postComments.Delete(comment);
        comment.Post.CommentCount = Math.Max(0, comment.Post.CommentCount - 1 - replies.Count);
        _posts.Update(comment.Post);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public Task<PostResponse> SavePostAsync(Guid postId, CancellationToken cancellationToken = default)
        => TogglePostMarkerAsync(postId, true, "save", cancellationToken);

    public Task<PostResponse> UnsavePostAsync(Guid postId, CancellationToken cancellationToken = default)
        => TogglePostMarkerAsync(postId, false, "save", cancellationToken);

    public async Task<PostResponse> SharePostAsync(Guid postId, SharePostRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var post = await LoadPostAsync(postId, cancellationToken);
        await EnsureCanViewPostAsync(currentUserId, post, cancellationToken);
        await _postShares.AddAsync(new PostShare { PostId = postId, UserId = currentUserId, TargetChatRoomId = request.TargetChatRoomId }, cancellationToken);
        post.ShareCount++;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await MapPostAsync(post, currentUserId, cancellationToken);
    }

    public Task<IReadOnlyCollection<StoryResponse>> GetStoriesAsync(CancellationToken cancellationToken = default)
        => _storyService.GetStoriesAsync(cancellationToken);

    public Task<StoryResponse> GetStoryByIdAsync(Guid storyId, CancellationToken cancellationToken = default)
        => _storyService.GetStoryByIdAsync(storyId, cancellationToken);

    public Task<StoryResponse> CreateStoryAsync(CreateStoryRequest request, CancellationToken cancellationToken = default)
        => _storyService.CreateStoryAsync(request, cancellationToken);

    public Task<StoryResponse> ViewStoryAsync(Guid storyId, CancellationToken cancellationToken = default)
        => _storyService.MarkStoryViewedAsync(storyId, cancellationToken);

    public Task<StoryResponse> ReactStoryAsync(Guid storyId, ReactStoryRequest request, CancellationToken cancellationToken = default)
        => _storyService.ReactToStoryAsync(storyId, request, cancellationToken);

    public Task<ChatRoomDetailResponse> ReplyStoryAsync(Guid storyId, ReplyStoryRequest request, CancellationToken cancellationToken = default)
        => _storyService.ReplyStoryAsync(storyId, request, cancellationToken);

    public async Task<PagedResult<ClubResponse>> GetClubsAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var currentUserId = _currentUserService.UserId;
        var query = _clubs.Query().AsNoTracking().OrderBy(x => x.Name);
        var clubs = await query.Skip((page - 1) * pageSize).Take(pageSize).ToListAsync(cancellationToken);
        var items = new List<ClubResponse>();
        foreach (var club in clubs)
        {
            items.Add(await MapClubAsync(club, currentUserId, cancellationToken));
        }
        return new PagedResult<ClubResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = await query.CountAsync(cancellationToken) };
    }

    public async Task<ClubResponse> GetClubByIdAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        var club = await GetClubAsync(clubId, cancellationToken);
        return await MapClubAsync(club, _currentUserService.UserId, cancellationToken);
    }

    public async Task<ClubResponse> CreateClubAsync(CreateClubRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        await _entitlementService.EnsureCanUseFeatureAsync(currentUserId, PremiumFeatureCodes.ClubCreate, cancellationToken);
        if (string.IsNullOrWhiteSpace(request.Name))
        {
            throw new BusinessException("Kulup adi zorunludur.");
        }
        var slug = BuildSlug(request.Name);
        if (await _clubs.Query().AnyAsync(x => x.Slug == slug, cancellationToken))
        {
            slug = $"{slug}-{Guid.NewGuid():N}"[..Math.Min(slug.Length + 9, 180)];
        }
        var club = new Club
        {
            OwnerUserId = currentUserId,
            Name = request.Name.Trim(),
            Slug = slug,
            Description = request.Description.Trim(),
            AvatarUrl = request.AvatarUrl,
            CoverImageUrl = request.CoverImageUrl,
            Visibility = EnumParser.ParseOrDefault(request.Visibility, ClubVisibility.Public),
            MemberCount = 1
        };
        await _clubs.AddAsync(club, cancellationToken);
        await _clubMembers.AddAsync(new ClubMember
        {
            ClubId = club.Id,
            UserId = currentUserId,
            Role = ClubMemberRole.Owner,
            CanManageMembers = true,
            CanManageEvents = true,
            CanSendAnnouncements = true,
            CanViewAnalytics = true,
            JoinedAt = _dateTimeProvider.UtcNow
        }, cancellationToken);
        ChatRoom? room = null;
        if (request.CreateChatRoom)
        {
            room = new ChatRoom
            {
                Type = ChatRoomType.Club,
                Title = club.Name,
                ClubId = club.Id,
                CreatedByUserId = currentUserId,
                IsActive = true
            };
            await _chatRooms.AddAsync(room, cancellationToken);
            await _chatMembers.AddAsync(new ChatMember { ChatRoomId = room.Id, UserId = currentUserId, Role = ChatMemberRole.Owner, JoinedAt = _dateTimeProvider.UtcNow }, cancellationToken);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        if (room is not null)
        {
            club.ChatRoomId = room.Id;
            _clubs.Update(club);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }
        await _gamificationEventHandler.OnClubCreatedAsync(currentUserId, club.Id, cancellationToken);
        return await MapClubAsync(club, currentUserId, cancellationToken);
    }

    public async Task<ClubResponse> FollowClubAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        if (!await _clubFollows.Query().AnyAsync(x => x.ClubId == clubId && x.UserId == currentUserId, cancellationToken))
        {
            await _clubFollows.AddAsync(new ClubFollow { ClubId = clubId, UserId = currentUserId }, cancellationToken);
            club.FollowerCount++;
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }
        return await MapClubAsync(club, currentUserId, cancellationToken);
    }

    public async Task<ClubResponse> UnfollowClubAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        var existing = await _clubFollows.Query().FirstOrDefaultAsync(x => x.ClubId == clubId && x.UserId == currentUserId, cancellationToken);
        if (existing is not null)
        {
            _clubFollows.Delete(existing);
            club.FollowerCount = Math.Max(0, club.FollowerCount - 1);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }
        return await MapClubAsync(club, currentUserId, cancellationToken);
    }

    public async Task<ClubResponse> RequestClubMembershipAsync(Guid clubId, CreateClubJoinRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        if (await _clubMembers.Query().AnyAsync(x => x.ClubId == club.Id && x.UserId == currentUserId, cancellationToken))
        {
            return await MapClubAsync(club, currentUserId, cancellationToken);
        }

        var joinedNow = false;
        if (club.Visibility == ClubVisibility.Public)
        {
            joinedNow = true;
            await AddClubMemberAsync(club, currentUserId, cancellationToken);
        }
        else if (!await _clubJoinRequests.Query().AnyAsync(x => x.ClubId == clubId && x.UserId == currentUserId && x.Status == ClubJoinRequestStatus.Pending, cancellationToken))
        {
            await _clubJoinRequests.AddAsync(new ClubJoinRequest { ClubId = clubId, UserId = currentUserId, Message = request.Message, Status = ClubJoinRequestStatus.Pending }, cancellationToken);
            await NotifyAsync(
                club.OwnerUserId,
                "Kulup uyelik istegi",
                $"{club.Name} icin yeni uyelik istegi var.",
                "ClubJoinRequest",
                new Dictionary<string, string> { ["clubId"] = club.Id.ToString() },
                cancellationToken);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        if (joinedNow)
        {
            await _gamificationEventHandler.OnClubJoinedAsync(currentUserId, club.Id, cancellationToken);
        }
        return await MapClubAsync(club, currentUserId, cancellationToken);
    }

    public async Task<IReadOnlyCollection<ClubJoinRequestResponse>> GetClubJoinRequestsAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        await EnsureCanManageClubAsync(club, currentUserId, cancellationToken);

        return await _clubJoinRequests.Query()
            .AsNoTracking()
            .Include(x => x.User)
            .Where(x => x.ClubId == clubId && x.Status == ClubJoinRequestStatus.Pending)
            .OrderBy(x => x.CreatedAt)
            .Select(x => new ClubJoinRequestResponse
            {
                Id = x.Id,
                ClubId = x.ClubId,
                UserId = x.UserId,
                FullName = x.User.FullName,
                Username = x.User.Username,
                AvatarUrl = x.User.AvatarUrl,
                Message = x.Message,
                Status = x.Status.ToString(),
                RequestedAt = x.CreatedAt,
                RespondedAt = x.RespondedAt
            })
            .ToListAsync(cancellationToken);
    }

    public async Task<ClubResponse> ApproveClubJoinRequestAsync(Guid clubId, Guid requestId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        await EnsureCanManageClubAsync(club, currentUserId, cancellationToken);

        var request = await _clubJoinRequests.Query()
            .FirstOrDefaultAsync(x => x.Id == requestId && x.ClubId == clubId && x.Status == ClubJoinRequestStatus.Pending, cancellationToken)
            ?? throw new NotFoundException("Uyelik istegi bulunamadi.");

        request.Status = ClubJoinRequestStatus.Approved;
        request.RespondedAt = _dateTimeProvider.UtcNow;
        await AddClubMemberAsync(club, request.UserId, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _gamificationEventHandler.OnClubJoinedAsync(request.UserId, club.Id, cancellationToken);
        await NotifyAsync(
            request.UserId,
            "Kulup uyeligin onaylandi",
            $"{club.Name} kulubune uyeligin onaylandi.",
            "ClubJoinApproved",
            new Dictionary<string, string> { ["clubId"] = club.Id.ToString() },
            cancellationToken);

        return await MapClubAsync(club, currentUserId, cancellationToken);
    }

    public async Task<ClubResponse> RejectClubJoinRequestAsync(Guid clubId, Guid requestId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        await EnsureCanManageClubAsync(club, currentUserId, cancellationToken);

        var request = await _clubJoinRequests.Query()
            .FirstOrDefaultAsync(x => x.Id == requestId && x.ClubId == clubId && x.Status == ClubJoinRequestStatus.Pending, cancellationToken)
            ?? throw new NotFoundException("Uyelik istegi bulunamadi.");

        request.Status = ClubJoinRequestStatus.Rejected;
        request.RespondedAt = _dateTimeProvider.UtcNow;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await NotifyAsync(
            request.UserId,
            "Kulup uyelik istegin reddedildi",
            $"{club.Name} kulubu uyelik istegini reddetti.",
            "ClubJoinRejected",
            new Dictionary<string, string> { ["clubId"] = club.Id.ToString() },
            cancellationToken);

        return await MapClubAsync(club, currentUserId, cancellationToken);
    }

    public async Task<ClubResponse> SetClubFavoriteAsync(Guid clubId, bool isFavorite, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        var existing = await _clubFavorites.Query().FirstOrDefaultAsync(x => x.ClubId == clubId && x.UserId == currentUserId, cancellationToken);
        if (isFavorite && existing is null)
        {
            await _clubFavorites.AddAsync(new ClubFavorite { ClubId = clubId, UserId = currentUserId }, cancellationToken);
        }
        else if (!isFavorite && existing is not null)
        {
            _clubFavorites.Delete(existing);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await MapClubAsync(club, currentUserId, cancellationToken);
    }

    public async Task<ClubResponse> UpdateClubMemberRoleAsync(Guid clubId, Guid userId, UpdateClubMemberRoleRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        if (club.OwnerUserId != currentUserId)
        {
            throw new ForbiddenException("Kulup rollerini yalnizca kulup sahibi degistirebilir.");
        }
        if (userId == club.OwnerUserId)
        {
            throw new BusinessException("Kulup sahibinin rolu degistirilemez.");
        }
        if (!Enum.TryParse<ClubMemberRole>(request.Role, true, out var role) || role == ClubMemberRole.Owner)
        {
            throw new BusinessException("Uye rolu Member veya Moderator olmalidir.");
        }

        var member = await _clubMembers.Query().FirstOrDefaultAsync(x => x.ClubId == clubId && x.UserId == userId, cancellationToken)
            ?? throw new NotFoundException("Kulup uyesi bulunamadi.");
        member.Role = role;
        var moderatorDefaults = role == ClubMemberRole.Moderator;
        member.CanManageMembers = request.CanManageMembers ?? moderatorDefaults;
        member.CanManageEvents = request.CanManageEvents ?? moderatorDefaults;
        member.CanSendAnnouncements = request.CanSendAnnouncements ?? moderatorDefaults;
        member.CanViewAnalytics = request.CanViewAnalytics ?? moderatorDefaults;
        _clubMembers.Update(member);

        if (club.ChatRoomId.HasValue)
        {
            var chatMember = await _chatMembers.Query().FirstOrDefaultAsync(x => x.ChatRoomId == club.ChatRoomId.Value && x.UserId == userId, cancellationToken);
            if (chatMember is not null)
            {
                chatMember.Role = role == ClubMemberRole.Moderator ? ChatMemberRole.Moderator : ChatMemberRole.Member;
                _chatMembers.Update(chatMember);
            }
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await NotifyAsync(
            userId,
            "Kulup rolun guncellendi",
            $"{club.Name} kulubundeki rolun {role} olarak guncellendi.",
            "ClubMemberRoleUpdated",
            new Dictionary<string, string> { ["clubId"] = club.Id.ToString(), ["role"] = role.ToString() },
            cancellationToken);
        return await MapClubAsync(club, currentUserId, cancellationToken);
    }

    public async Task<ClubEventReminderResponse> SendClubEventReminderAsync(Guid clubId, Guid eventId, SendClubEventReminderRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        await EnsureClubPermissionAsync(club, currentUserId, x => x.CanManageEvents, "Bu kulup icin etkinlik yonetimi yetkiniz yok.", cancellationToken);

        var evt = await _events.Query().AsNoTracking()
            .FirstOrDefaultAsync(x => x.Id == eventId && x.ClubId == clubId, cancellationToken)
            ?? throw new NotFoundException("Kulube ait etkinlik bulunamadi.");
        if (evt.Status is EventStatus.Cancelled or EventStatus.Completed)
        {
            throw new BusinessException("Tamamlanmis veya iptal edilmis etkinlik icin hatirlatma gonderilemez.");
        }

        var participantIds = await _eventParticipants.Query().AsNoTracking()
            .Where(x => x.EventId == eventId && x.Status == EventParticipantStatus.Approved)
            .Select(x => x.UserId)
            .Distinct()
            .ToListAsync(cancellationToken);
        var body = string.IsNullOrWhiteSpace(request.Message)
            ? $"{evt.Title} etkinligi yaklasiyor. Detaylari kontrol etmeyi unutmayin."
            : request.Message.Trim();
        foreach (var participantId in participantIds)
        {
            await NotifyAsync(
                participantId,
                $"{club.Name} etkinlik hatirlatmasi",
                body,
                "EventReminder",
                new Dictionary<string, string> { ["clubId"] = club.Id.ToString(), ["eventId"] = evt.Id.ToString() },
                cancellationToken);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return new ClubEventReminderResponse { ClubId = clubId, EventId = eventId, NotifiedParticipantCount = participantIds.Count };
    }

    public async Task<IReadOnlyCollection<ClubPollResponse>> GetClubPollsAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        await GetClubAsync(clubId, cancellationToken);
        var currentUserId = _currentUserService.UserId;
        var polls = await _clubPolls.Query().AsNoTracking()
            .Include(x => x.Options)
            .ThenInclude(x => x.Votes)
            .Where(x => x.ClubId == clubId)
            .OrderByDescending(x => x.CreatedAt)
            .Take(12)
            .ToListAsync(cancellationToken);
        return polls.Select(x => MapClubPoll(x, currentUserId)).ToList();
    }

    public async Task<ClubPollResponse> CreateClubPollAsync(Guid clubId, CreateClubPollRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        await EnsureClubPermissionAsync(club, userId, x => x.CanManageEvents, "Bu kulup icin anket olusturma yetkiniz yok.", cancellationToken);
        await _entitlementService.EnsureCanUseClubFeatureAsync(clubId, PremiumFeatureCodes.ClubPolls, cancellationToken);
        var options = request.Options.Select(x => x.Trim()).Where(x => x.Length > 0).Distinct(StringComparer.OrdinalIgnoreCase).ToList();
        if (string.IsNullOrWhiteSpace(request.Question) || request.Question.Trim().Length > 500 || options.Count is < 2 or > 6 || options.Any(x => x.Length > 250))
        {
            throw new BusinessException("Anket sorusu ve 2-6 arasinda gecerli secenek gerekli.");
        }
        if (request.ClosesAt.HasValue && request.ClosesAt.Value <= _dateTimeProvider.UtcNow)
        {
            throw new BusinessException("Anket kapanis zamani gelecekte olmalidir.");
        }
        var poll = new ClubPoll { ClubId = clubId, CreatorUserId = userId, Question = request.Question.Trim(), ClosesAt = request.ClosesAt?.ToUniversalTime() };
        await _clubPolls.AddAsync(poll, cancellationToken);
        for (var index = 0; index < options.Count; index++)
        {
            await _clubPollOptions.AddAsync(new ClubPollOption { ClubPollId = poll.Id, Text = options[index], DisplayOrder = index }, cancellationToken);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return (await GetClubPollsAsync(clubId, cancellationToken)).First(x => x.Id == poll.Id);
    }

    public async Task<ClubPollResponse> VoteClubPollAsync(Guid clubId, Guid pollId, VoteClubPollRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        await EnsureClubMemberAsync(clubId, userId, cancellationToken);
        var poll = await _clubPolls.Query().Include(x => x.Options).ThenInclude(x => x.Votes)
            .FirstOrDefaultAsync(x => x.Id == pollId && x.ClubId == clubId, cancellationToken)
            ?? throw new NotFoundException("Anket bulunamadi.");
        if (poll.ClosesAt.HasValue && poll.ClosesAt <= _dateTimeProvider.UtcNow) throw new BusinessException("Anket kapandi.");
        if (!poll.Options.Any(x => x.Id == request.OptionId)) throw new BusinessException("Anket secenegi bulunamadi.");
        var existing = await _clubPollVotes.Query().FirstOrDefaultAsync(x => x.ClubPollId == poll.Id && x.UserId == userId, cancellationToken);
        if (existing is null)
        {
            await _clubPollVotes.AddAsync(new ClubPollVote { ClubPollId = poll.Id, ClubPollOptionId = request.OptionId, UserId = userId }, cancellationToken);
        }
        else
        {
            existing.ClubPollOptionId = request.OptionId;
            _clubPollVotes.Update(existing);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return (await GetClubPollsAsync(clubId, cancellationToken)).First(x => x.Id == poll.Id);
    }

    public async Task<IReadOnlyCollection<ClubAlbumItemResponse>> GetClubAlbumAsync(Guid clubId, CancellationToken cancellationToken = default)
    {
        await GetClubAsync(clubId, cancellationToken);
        return await _postMedia.Query().AsNoTracking()
            .Where(x => x.Post.ClubId == clubId && x.Type == SocialMediaType.Image)
            .OrderByDescending(x => x.CreatedAt)
            .Take(36)
            .Select(x => new ClubAlbumItemResponse { PostId = x.PostId, MediaId = x.Id, Url = x.Url, ThumbnailUrl = x.ThumbnailUrl, Caption = x.Post.Text, CreatedAt = x.CreatedAt })
            .ToListAsync(cancellationToken);
    }

    public async Task<ClubAlbumItemResponse> AddClubAlbumItemAsync(Guid clubId, CreateClubAlbumItemRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        await EnsureClubPermissionAsync(club, userId, x => x.CanSendAnnouncements, "Bu kulup icin album yonetme yetkiniz yok.", cancellationToken);
        await _entitlementService.EnsureCanUseClubFeatureAsync(clubId, PremiumFeatureCodes.ClubAlbum, cancellationToken);
        if (!Uri.TryCreate(request.Url, UriKind.RelativeOrAbsolute, out _) || string.IsNullOrWhiteSpace(request.Url) || request.Url.Length > 500)
        {
            throw new BusinessException("Gecerli bir album gorseli gerekli.");
        }
        var caption = request.Caption?.Trim() ?? string.Empty;
        if (caption.Length > 1000) throw new BusinessException("Album aciklamasi en fazla 1000 karakter olabilir.");
        var post = new Post { AuthorUserId = userId, ClubId = clubId, Text = caption, Visibility = SocialVisibility.Public };
        await _posts.AddAsync(post, cancellationToken);
        var media = new PostMedia { PostId = post.Id, Type = SocialMediaType.Image, Url = request.Url.Trim(), ThumbnailUrl = request.ThumbnailUrl?.Trim(), DisplayOrder = 0 };
        await _postMedia.AddAsync(media, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _gamificationEventHandler.OnPostCreatedAsync(userId, post.Id, cancellationToken);
        return new ClubAlbumItemResponse { PostId = post.Id, MediaId = media.Id, Url = media.Url, ThumbnailUrl = media.ThumbnailUrl, Caption = post.Text, CreatedAt = media.CreatedAt };
    }

    public async Task<ClubResponse> RemoveClubMemberAsync(Guid clubId, Guid userId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var club = await GetClubAsync(clubId, cancellationToken);
        await EnsureCanManageClubAsync(club, currentUserId, cancellationToken);
        if (userId == club.OwnerUserId)
        {
            throw new BusinessException("Kulup sahibi uyelikten cikarilamaz.");
        }

        var member = await _clubMembers.Query().FirstOrDefaultAsync(x => x.ClubId == clubId && x.UserId == userId, cancellationToken)
            ?? throw new NotFoundException("Kulup uyesi bulunamadi.");
        if (member.Role == ClubMemberRole.Moderator && club.OwnerUserId != currentUserId)
        {
            throw new ForbiddenException("Moderatoru yalnizca kulup sahibi uyelikten cikarabilir.");
        }

        _clubMembers.Delete(member);
        club.MemberCount = Math.Max(1, club.MemberCount - 1);
        if (club.ChatRoomId.HasValue)
        {
            var chatMember = await _chatMembers.Query().FirstOrDefaultAsync(x => x.ChatRoomId == club.ChatRoomId.Value && x.UserId == userId, cancellationToken);
            if (chatMember is not null)
            {
                _chatMembers.Delete(chatMember);
            }
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await NotifyAsync(
            userId,
            "Kulup uyeligin sonlandirildi",
            $"{club.Name} kulubundeki uyeligin sonlandirildi.",
            "ClubMemberRemoved",
            new Dictionary<string, string> { ["clubId"] = club.Id.ToString() },
            cancellationToken);
        return await MapClubAsync(club, currentUserId, cancellationToken);
    }

    private async Task AddClubMemberAsync(Club club, Guid userId, CancellationToken cancellationToken)
    {
        if (await _clubMembers.Query().AnyAsync(x => x.ClubId == club.Id && x.UserId == userId, cancellationToken))
        {
            return;
        }

        var maxMembers = await _entitlementService.GetClubFeatureLimitAsync(club.Id, PremiumFeatureCodes.ClubMaxMembers, cancellationToken) ?? 50;
        if (club.MemberCount >= maxMembers)
        {
            var paywall = await _entitlementService.GetPaywallInfoAsync(club.OwnerUserId, PremiumFeatureCodes.ClubMaxMembers, cancellationToken);
            throw new PremiumException(PremiumErrorCodes.UsageLimitExceeded, paywall.Title, paywall);
        }

        await _clubMembers.AddAsync(new ClubMember { ClubId = club.Id, UserId = userId, Role = ClubMemberRole.Member, JoinedAt = _dateTimeProvider.UtcNow }, cancellationToken);
        club.MemberCount++;
        if (club.ChatRoomId.HasValue)
        {
            await _chatMembers.AddAsync(new ChatMember { ChatRoomId = club.ChatRoomId.Value, UserId = userId, Role = ChatMemberRole.Member, JoinedAt = _dateTimeProvider.UtcNow }, cancellationToken);
        }
    }

    private async Task EnsureCanManageClubAsync(Club club, Guid userId, CancellationToken cancellationToken)
    {
        if (club.OwnerUserId == userId)
        {
            return;
        }

        await EnsureClubPermissionAsync(club, userId, x => x.CanManageMembers, "Bu kulup icin uyelik yonetimi yetkiniz yok.", cancellationToken);
    }

    private async Task EnsureClubMemberAsync(Guid clubId, Guid userId, CancellationToken cancellationToken)
    {
        var club = await GetClubAsync(clubId, cancellationToken);
        if (club.OwnerUserId == userId) return;
        if (!await _clubMembers.Query().AnyAsync(x => x.ClubId == clubId && x.UserId == userId, cancellationToken))
        {
            throw new ForbiddenException("Bu islem icin kulup uyesi olmalisiniz.");
        }
    }

    private async Task EnsureClubPermissionAsync(Club club, Guid userId, Func<ClubMember, bool> permission, string error, CancellationToken cancellationToken)
    {
        if (club.OwnerUserId == userId)
        {
            return;
        }

        var member = await _clubMembers.Query().AsNoTracking()
            .FirstOrDefaultAsync(x => x.ClubId == club.Id && x.UserId == userId, cancellationToken);
        if (member is null || member.Role != ClubMemberRole.Moderator || !permission(member))
        {
            throw new ForbiddenException(error);
        }
    }

    private async Task<PostResponse> TogglePostMarkerAsync(Guid postId, bool enabled, string kind, CancellationToken cancellationToken)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var post = await LoadPostAsync(postId, cancellationToken);
        await EnsureCanViewPostAsync(currentUserId, post, cancellationToken);
        if (kind == "like")
        {
            var existing = await _postLikes.Query().FirstOrDefaultAsync(x => x.PostId == postId && x.UserId == currentUserId, cancellationToken);
            if (enabled && existing is null)
            {
                await _postLikes.AddAsync(new PostLike { PostId = postId, UserId = currentUserId }, cancellationToken);
                post.LikeCount++;
                await NotifyAsync(
                    post.AuthorUserId,
                    "Gonderin begenildi",
                    "Bir kullanici gonderini begendi.",
                    "PostLiked",
                    new Dictionary<string, string> { ["postId"] = postId.ToString() },
                    cancellationToken);
            }
            else if (!enabled && existing is not null)
            {
                _postLikes.Delete(existing);
                post.LikeCount = Math.Max(0, post.LikeCount - 1);
            }
        }
        else
        {
            var existing = await _postSaves.Query().FirstOrDefaultAsync(x => x.PostId == postId && x.UserId == currentUserId, cancellationToken);
            if (enabled && existing is null)
            {
                await _postSaves.AddAsync(new PostSave { PostId = postId, UserId = currentUserId }, cancellationToken);
                post.SaveCount++;
            }
            else if (!enabled && existing is not null)
            {
                _postSaves.Delete(existing);
                post.SaveCount = Math.Max(0, post.SaveCount - 1);
            }
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await MapPostAsync(post, currentUserId, cancellationToken);
    }

    private async Task<User> GetActiveUserAsync(Guid userId, CancellationToken cancellationToken)
        => await _users.Query().FirstOrDefaultAsync(x => x.Id == userId && x.IsActive, cancellationToken)
           ?? throw new NotFoundException("Kullanici bulunamadi.");

    private async Task<Post> LoadPostAsync(Guid postId, CancellationToken cancellationToken)
        => await _posts.Query()
               .Include(x => x.AuthorUser)
               .Include(x => x.Event)
               .Include(x => x.Club)
               .Include(x => x.Media)
               .FirstOrDefaultAsync(x => x.Id == postId, cancellationToken)
           ?? throw new NotFoundException("Gonderi bulunamadi.");

    private async Task<Club> GetClubAsync(Guid clubId, CancellationToken cancellationToken)
        => await _clubs.Query().FirstOrDefaultAsync(x => x.Id == clubId, cancellationToken)
           ?? throw new NotFoundException("Kulup bulunamadi.");

    private IQueryable<Guid> BlockedIds(Guid userId)
        => _blocks.Query().Where(x => x.BlockerUserId == userId).Select(x => x.BlockedUserId)
            .Union(_blocks.Query().Where(x => x.BlockedUserId == userId).Select(x => x.BlockerUserId));

    private async Task EnsureCanViewPostAsync(Guid? viewerUserId, Post post, CancellationToken cancellationToken)
    {
        if (!await CanViewPostAsync(viewerUserId, post, cancellationToken))
        {
            throw new ForbiddenException("Bu gonderiye erisiminiz yok.");
        }
    }

    private async Task<bool> CanViewPostAsync(Guid? viewerUserId, Post post, CancellationToken cancellationToken)
        => await _privacyService.CanViewPostAsync(viewerUserId, post.AuthorUserId, post.Visibility, cancellationToken);

    private async Task<IReadOnlyCollection<SocialConnectionResponse>> MapConnectionsAsync(
        IReadOnlyList<(Guid UserId, User User)> users,
        Guid? currentUserId,
        CancellationToken cancellationToken)
    {
        var results = new List<SocialConnectionResponse>(users.Count);
        foreach (var (userId, user) in users)
        {
            var relationship = currentUserId.HasValue
                ? await _socialGraph.GetRelationshipStatusAsync(currentUserId.Value, userId, cancellationToken)
                : "None";
            var canMessage = currentUserId.HasValue &&
                await _socialGraph.CanMessageAsync(currentUserId.Value, userId, cancellationToken);
            results.Add(new SocialConnectionResponse
            {
                UserId = userId,
                FullName = user.FullName,
                Username = user.Username,
                AvatarUrl = user.AvatarUrl,
                RelationshipStatus = relationship,
                CanMessage = canMessage
            });
        }

        return results;
    }

    private async Task<RelationshipResponse> BuildRelationshipAsync(Guid currentUserId, Guid targetUserId, CancellationToken cancellationToken)
        => new()
        {
            UserId = targetUserId,
            Status = await _socialGraph.GetRelationshipStatusAsync(currentUserId, targetUserId, cancellationToken),
            CanMessage = await _socialGraph.CanMessageAsync(currentUserId, targetUserId, cancellationToken),
            IsBlockedByCurrentUser = await _blocks.Query().AnyAsync(x => x.BlockerUserId == currentUserId && x.BlockedUserId == targetUserId, cancellationToken),
            HasBlockedCurrentUser = await _blocks.Query().AnyAsync(x => x.BlockerUserId == targetUserId && x.BlockedUserId == currentUserId, cancellationToken)
        };

    private async Task<PostResponse> MapPostAsync(Post post, Guid? currentUserId, CancellationToken cancellationToken)
        => new()
        {
            Id = post.Id,
            AuthorUserId = post.AuthorUserId,
            AuthorFullName = post.AuthorUser.FullName,
            AuthorAvatarUrl = post.AuthorUser.AvatarUrl,
            EventId = post.EventId,
            EventTitle = post.Event?.Title,
            ClubId = post.ClubId,
            ClubName = post.Club?.Name,
            Text = post.Text,
            Visibility = post.Visibility.ToString(),
            LikeCount = post.LikeCount,
            CommentCount = post.CommentCount,
            ShareCount = post.ShareCount,
            SaveCount = post.SaveCount,
            IsLikedByCurrentUser = currentUserId.HasValue && await _postLikes.Query().AnyAsync(x => x.PostId == post.Id && x.UserId == currentUserId.Value, cancellationToken),
            IsSavedByCurrentUser = currentUserId.HasValue && await _postSaves.Query().AnyAsync(x => x.PostId == post.Id && x.UserId == currentUserId.Value, cancellationToken),
            Media = post.Media.OrderBy(x => x.DisplayOrder).Select(x => new PostMediaResponse { Id = x.Id, Type = x.Type.ToString(), Url = x.Url, ThumbnailUrl = x.ThumbnailUrl, DisplayOrder = x.DisplayOrder }).ToList(),
            CreatedAt = post.CreatedAt
        };

    private async Task<PostCommentResponse> MapCommentAsync(Guid commentId, CancellationToken cancellationToken)
    {
        var comment = await _postComments.Query().AsNoTracking().Include(x => x.User).FirstAsync(x => x.Id == commentId, cancellationToken);
        return new PostCommentResponse
        {
            Id = comment.Id,
            PostId = comment.PostId,
            UserId = comment.UserId,
            FullName = comment.User.FullName,
            AvatarUrl = comment.User.AvatarUrl,
            Text = comment.Text,
            ParentCommentId = comment.ParentCommentId,
            CreatedAt = comment.CreatedAt
        };
    }

    private async Task<ClubResponse> MapClubAsync(Club club, Guid? currentUserId, CancellationToken cancellationToken)
    {
        var members = await _clubMembers.Query()
            .AsNoTracking()
            .Include(x => x.User)
            .Where(x => x.ClubId == club.Id)
            .OrderBy(x => x.Role)
            .ThenBy(x => x.JoinedAt)
            .Select(x => new ClubMemberResponse
            {
                UserId = x.UserId,
                FullName = x.User.FullName,
                Username = x.User.Username,
                AvatarUrl = x.User.AvatarUrl,
                Role = x.Role.ToString(),
                CanManageMembers = x.CanManageMembers,
                CanManageEvents = x.CanManageEvents,
                CanSendAnnouncements = x.CanSendAnnouncements,
                CanViewAnalytics = x.CanViewAnalytics,
                JoinedAt = x.JoinedAt
            })
            .ToListAsync(cancellationToken);

        var isFollowed = currentUserId.HasValue && await _clubFollows.Query().AnyAsync(x => x.ClubId == club.Id && x.UserId == currentUserId.Value, cancellationToken);
        var isFavorite = currentUserId.HasValue && await _clubFavorites.Query().AnyAsync(x => x.ClubId == club.Id && x.UserId == currentUserId.Value, cancellationToken);
        var currentMembership = currentUserId.HasValue
            ? await _clubMembers.Query().AsNoTracking().FirstOrDefaultAsync(x => x.ClubId == club.Id && x.UserId == currentUserId.Value, cancellationToken)
            : null;
        var hasPendingJoinRequest = currentUserId.HasValue && await _clubJoinRequests.Query().AnyAsync(x =>
            x.ClubId == club.Id &&
            x.UserId == currentUserId.Value &&
            x.Status == ClubJoinRequestStatus.Pending, cancellationToken);
        var isOwner = currentUserId.HasValue && club.OwnerUserId == currentUserId.Value;
        var canManageMembers = isOwner || currentMembership is { Role: ClubMemberRole.Moderator, CanManageMembers: true };
        var canManageEvents = isOwner || currentMembership is { Role: ClubMemberRole.Moderator, CanManageEvents: true };
        var canSendAnnouncements = isOwner || currentMembership is { Role: ClubMemberRole.Moderator, CanSendAnnouncements: true };
        var canViewAnalytics = isOwner || currentMembership is { Role: ClubMemberRole.Moderator, CanViewAnalytics: true };

        ClubOperationalStatsResponse? operationalStats = null;
        if (canViewAnalytics)
        {
            var eventIds = await _events.Query().AsNoTracking()
                .Where(x => x.ClubId == club.Id)
                .Select(x => x.Id)
                .ToListAsync(cancellationToken);
            operationalStats = new ClubOperationalStatsResponse
            {
                PendingJoinRequestCount = await _clubJoinRequests.Query().CountAsync(x => x.ClubId == club.Id && x.Status == ClubJoinRequestStatus.Pending, cancellationToken),
                ModeratorCount = members.Count(x => x.Role == ClubMemberRole.Moderator.ToString()),
                NewMemberCountLast30Days = await _clubMembers.Query().CountAsync(x => x.ClubId == club.Id && x.JoinedAt >= _dateTimeProvider.UtcNow.AddDays(-30), cancellationToken),
                EventCount = eventIds.Count,
                UpcomingEventCount = await _events.Query().CountAsync(x => x.ClubId == club.Id && x.Status == EventStatus.Published && x.StartDate >= _dateTimeProvider.UtcNow, cancellationToken),
                TotalApprovedParticipantCount = await _eventParticipants.Query().CountAsync(x => eventIds.Contains(x.EventId) && x.Status == EventParticipantStatus.Approved, cancellationToken),
                ActiveWaitlistCount = await _eventWaitlistEntries.Query().CountAsync(x => eventIds.Contains(x.EventId) && x.IsActive, cancellationToken),
                CheckedInParticipantCount = await _eventParticipants.Query().CountAsync(x => eventIds.Contains(x.EventId) && x.CheckedInAt.HasValue, cancellationToken)
            };
        }

        List<ClubJoinRequestResponse> pendingJoinRequests = canManageMembers
            ? await _clubJoinRequests.Query()
                .AsNoTracking()
                .Include(x => x.User)
                .Where(x => x.ClubId == club.Id && x.Status == ClubJoinRequestStatus.Pending)
                .OrderBy(x => x.CreatedAt)
                .Select(x => new ClubJoinRequestResponse
                {
                    Id = x.Id,
                    ClubId = x.ClubId,
                    UserId = x.UserId,
                    FullName = x.User.FullName,
                    Username = x.User.Username,
                    AvatarUrl = x.User.AvatarUrl,
                    Message = x.Message,
                    Status = x.Status.ToString(),
                    RequestedAt = x.CreatedAt,
                    RespondedAt = x.RespondedAt
                })
                .ToListAsync(cancellationToken)
            : new List<ClubJoinRequestResponse>();
        var upcomingEvents = await _events.Query().AsNoTracking()
            .Where(x => x.ClubId == club.Id && x.Status == EventStatus.Published && x.StartDate >= _dateTimeProvider.UtcNow)
            .OrderBy(x => x.StartDate)
            .Take(12)
            .Select(x => new ClubCalendarEventResponse
            {
                Id = x.Id,
                Title = x.Title,
                StartDate = x.StartDate,
                EndDate = x.EndDate,
                CurrentParticipants = x.CurrentParticipants,
                MaxParticipants = x.MaxParticipants,
                RecurrenceGroupId = x.RecurrenceGroupId,
                RecurrenceIndex = x.RecurrenceIndex
            })
            .ToListAsync(cancellationToken);
        var polls = await GetClubPollsAsync(club.Id, cancellationToken);
        var albumPreview = (await GetClubAlbumAsync(club.Id, cancellationToken)).Take(6).ToList();

        return new ClubResponse
        {
            Id = club.Id,
            OwnerUserId = club.OwnerUserId,
            Name = club.Name,
            Slug = club.Slug,
            Description = club.Description,
            AvatarUrl = club.AvatarUrl,
            CoverImageUrl = club.CoverImageUrl,
            Visibility = club.Visibility.ToString(),
            FollowerCount = club.FollowerCount,
            MemberCount = club.MemberCount,
            ChatRoomId = club.ChatRoomId,
            IsFollowedByCurrentUser = isFollowed,
            IsFavoriteByCurrentUser = isFavorite,
            IsMember = currentMembership is not null || currentUserId == club.OwnerUserId,
            HasPendingJoinRequest = hasPendingJoinRequest,
            CanManageMembers = canManageMembers,
            CanManageEvents = canManageEvents,
            CanSendAnnouncements = canSendAnnouncements,
            CanViewAnalytics = canViewAnalytics,
            CurrentUserMembershipRole = currentMembership?.Role.ToString() ?? (currentUserId == club.OwnerUserId ? ClubMemberRole.Owner.ToString() : null),
            OperationalStats = operationalStats,
            UpcomingEvents = upcomingEvents,
            Members = members,
            PendingJoinRequests = pendingJoinRequests,
            Polls = polls,
            AlbumPreview = albumPreview
        };
    }

    private ClubPollResponse MapClubPoll(ClubPoll poll, Guid? currentUserId)
    {
        var votes = poll.Options.SelectMany(x => x.Votes).ToList();
        return new ClubPollResponse
        {
            Id = poll.Id,
            Question = poll.Question,
            ClosesAt = poll.ClosesAt,
            IsClosed = poll.ClosesAt.HasValue && poll.ClosesAt <= _dateTimeProvider.UtcNow,
            TotalVoteCount = votes.Count,
            SelectedOptionId = currentUserId.HasValue ? votes.FirstOrDefault(x => x.UserId == currentUserId.Value)?.ClubPollOptionId : null,
            Options = poll.Options.OrderBy(x => x.DisplayOrder).Select(x => new ClubPollOptionResponse { Id = x.Id, Text = x.Text, VoteCount = x.Votes.Count }).ToList()
        };
    }

    private async Task NotifyAsync(Guid userId, string title, string body, string type, IDictionary<string, string>? data, CancellationToken cancellationToken)
    {
        if (_currentUserService.UserId == userId)
        {
            return;
        }
        await _notifications.AddAsync(new Notification { UserId = userId, Title = title, Body = body, Type = type, DataJson = NotificationData.Serialize(data) }, cancellationToken);
        await _notificationSender.SendAsync(userId, title, body, type, data, cancellationToken);
    }

    private static string BuildSlug(string value)
    {
        var chars = value.Trim().ToLowerInvariant().Select(ch => char.IsLetterOrDigit(ch) ? ch : '-').ToArray();
        return new string(chars).Trim('-');
    }
}
