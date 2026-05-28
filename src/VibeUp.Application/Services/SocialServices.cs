using VibeUp.Application.Abstractions;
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
            return "Blocked";
        }

        if (await _blocks.Query().AsNoTracking().AnyAsync(x => x.BlockerUserId == targetUserId && x.BlockedUserId == currentUserId, cancellationToken))
        {
            return "BlockedByUser";
        }

        var outgoing = await _follows.Query().AsNoTracking()
            .FirstOrDefaultAsync(x => x.FollowerUserId == currentUserId && x.FollowingUserId == targetUserId, cancellationToken);
        var incomingAccepted = await IsFollowingAsync(targetUserId, currentUserId, cancellationToken);

        if (outgoing?.Status == FollowStatus.Pending)
        {
            return "Requested";
        }

        if (outgoing?.Status == FollowStatus.Accepted && incomingAccepted)
        {
            return "Friend";
        }

        if (outgoing?.Status == FollowStatus.Accepted)
        {
            return "Following";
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
    private readonly IRepository<ClubMember> _clubMembers;
    private readonly IRepository<ClubJoinRequest> _clubJoinRequests;
    private readonly IRepository<ChatRoom> _chatRooms;
    private readonly IRepository<ChatMember> _chatMembers;
    private readonly IRepository<Notification> _notifications;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly ISocialGraphService _socialGraph;
    private readonly IChatService _chatService;
    private readonly INotificationSender _notificationSender;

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
        IRepository<ClubMember> clubMembers,
        IRepository<ClubJoinRequest> clubJoinRequests,
        IRepository<ChatRoom> chatRooms,
        IRepository<ChatMember> chatMembers,
        IRepository<Notification> notifications,
        IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService,
        IDateTimeProvider dateTimeProvider,
        ISocialGraphService socialGraph,
        IChatService chatService,
        INotificationSender notificationSender)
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
        _clubMembers = clubMembers;
        _clubJoinRequests = clubJoinRequests;
        _chatRooms = chatRooms;
        _chatMembers = chatMembers;
        _notifications = notifications;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
        _socialGraph = socialGraph;
        _chatService = chatService;
        _notificationSender = notificationSender;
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
            .Where(x => x.FollowingUserId == currentUserId && x.Status == FollowStatus.Pending)
            .OrderByDescending(x => x.RequestedAt)
            .Select(x => new FollowRequestResponse
            {
                Id = x.Id,
                FollowerUserId = x.FollowerUserId,
                FollowerFullName = x.FollowerUser.FullName,
                FollowerAvatarUrl = x.FollowerUser.AvatarUrl,
                FollowingUserId = x.FollowingUserId,
                Status = x.Status.ToString(),
                RequestedAt = x.RequestedAt
            })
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
        return users.Select(x => SocialMapping.ToUserResponse(x, relationshipStatus: "Blocked", isBlockedByCurrentUser: true)).ToList();
    }

    public async Task<PagedResult<PostResponse>> GetFeedAsync(int page, int pageSize, string scope = "network", CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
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
            .Include(x => x.Event)
            .Include(x => x.Club)
            .Include(x => x.Media)
            .Where(x => !blockedIds.Contains(x.AuthorUserId));

        query = scope.ToLowerInvariant() switch
        {
            "everyone" or "all" => query,
            "friends" => query.Where(x => x.AuthorUserId == currentUserId || friendIds.Contains(x.AuthorUserId)),
            _ => query.Where(x => x.AuthorUserId == currentUserId || followingIds.Contains(x.AuthorUserId) || (x.ClubId.HasValue && clubIds.Contains(x.ClubId.Value)) || (x.EventId.HasValue && joinedEventIds.Contains(x.EventId.Value)))
        };

        var raw = await query.OrderByDescending(x =>
                followingIds.Contains(x.AuthorUserId) && _follows.Query().Any(f => f.FollowerUserId == x.AuthorUserId && f.FollowingUserId == currentUserId && f.Status == FollowStatus.Accepted)
                    ? x.CreatedAt.AddHours(12)
                    : x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .ToListAsync(cancellationToken);

        var visible = new List<PostResponse>();
        foreach (var post in raw)
        {
            if (await CanViewPostAsync(currentUserId, post, cancellationToken))
            {
                visible.Add(await MapPostAsync(post, currentUserId, cancellationToken));
            }
        }

        return new PagedResult<PostResponse> { Items = visible, Page = page, PageSize = pageSize, TotalCount = await query.CountAsync(cancellationToken) };
    }

    public async Task<PagedResult<PostResponse>> GetUserPostsAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var currentUserId = _currentUserService.UserId;
        await GetActiveUserAsync(userId, cancellationToken);
        if (currentUserId.HasValue && await _socialGraph.IsBlockedEitherWayAsync(currentUserId.Value, userId, cancellationToken))
        {
            throw new ForbiddenException("Bu profile erisemezsiniz.");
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
        return await MapPostAsync(await LoadPostAsync(post.Id, cancellationToken), currentUserId, cancellationToken);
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
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await MapCommentAsync(comment.Id, cancellationToken);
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

    public async Task<IReadOnlyCollection<StoryResponse>> GetStoriesAsync(CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var blockedIds = BlockedIds(currentUserId);
        var stories = await _stories.Query().AsNoTracking()
            .Include(x => x.AuthorUser)
            .Where(x => x.ExpiresAt > _dateTimeProvider.UtcNow && !blockedIds.Contains(x.AuthorUserId))
            .OrderByDescending(x => x.CreatedAt)
            .Take(100)
            .ToListAsync(cancellationToken);

        var response = new List<StoryResponse>();
        foreach (var story in stories)
        {
            if (await _socialGraph.CanViewAsync(currentUserId, story.AuthorUserId, story.Visibility.ToString(), cancellationToken))
            {
                response.Add(await MapStoryAsync(story, currentUserId, cancellationToken));
            }
        }
        return response;
    }

    public async Task<StoryResponse> GetStoryByIdAsync(Guid storyId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var story = await LoadStoryAsync(storyId, cancellationToken);
        await EnsureCanViewStoryAsync(currentUserId, story, cancellationToken);
        return await MapStoryAsync(story, currentUserId, cancellationToken);
    }

    public async Task<StoryResponse> CreateStoryAsync(CreateStoryRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var type = EnumParser.ParseOrDefault(request.Type, SocialMediaType.Text);
        if (type != SocialMediaType.Text && string.IsNullOrWhiteSpace(request.MediaUrl))
        {
            throw new BusinessException("Medya hikayesi icin medya url gereklidir.");
        }

        var story = new Story
        {
            AuthorUserId = currentUserId,
            Type = type,
            Text = request.Text.Trim(),
            MediaUrl = request.MediaUrl,
            ThumbnailUrl = request.ThumbnailUrl,
            Visibility = EnumParser.ParseOrDefault(request.Visibility, SocialVisibility.Public),
            ExpiresAt = _dateTimeProvider.UtcNow.AddHours(24)
        };
        await _stories.AddAsync(story, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await MapStoryAsync(await LoadStoryAsync(story.Id, cancellationToken), currentUserId, cancellationToken);
    }

    public async Task<StoryResponse> ViewStoryAsync(Guid storyId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var story = await LoadStoryAsync(storyId, cancellationToken);
        await EnsureCanViewStoryAsync(currentUserId, story, cancellationToken);
        if (!await _storyViews.Query().AnyAsync(x => x.StoryId == storyId && x.ViewerUserId == currentUserId, cancellationToken))
        {
            await _storyViews.AddAsync(new StoryView { StoryId = storyId, ViewerUserId = currentUserId, ViewedAt = _dateTimeProvider.UtcNow }, cancellationToken);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }
        return await MapStoryAsync(story, currentUserId, cancellationToken);
    }

    public async Task<StoryResponse> ReactStoryAsync(Guid storyId, ReactStoryRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var story = await LoadStoryAsync(storyId, cancellationToken);
        await EnsureCanViewStoryAsync(currentUserId, story, cancellationToken);
        var type = EnumParser.ParseOrDefault(request.Type, StoryReactionType.Like);
        var reaction = await _storyReactions.Query().FirstOrDefaultAsync(x => x.StoryId == storyId && x.UserId == currentUserId, cancellationToken);
        if (reaction is null)
        {
            await _storyReactions.AddAsync(new StoryReaction { StoryId = storyId, UserId = currentUserId, Type = type }, cancellationToken);
        }
        else
        {
            reaction.Type = type;
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await MapStoryAsync(story, currentUserId, cancellationToken);
    }

    public async Task<ChatRoomDetailResponse> ReplyStoryAsync(Guid storyId, ReplyStoryRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var story = await LoadStoryAsync(storyId, cancellationToken);
        await EnsureCanViewStoryAsync(currentUserId, story, cancellationToken);
        var room = await _chatService.GetOrCreateDirectChatAsync(story.AuthorUserId, cancellationToken);
        if (room.Data is null)
        {
            throw new BusinessException("Ozel sohbet acilamadi.");
        }
        await _chatService.SendStoryReplyAsync(room.Data.Id, storyId, request.Text.Trim(), cancellationToken);
        await NotifyAsync(
            story.AuthorUserId,
            "Hikayene cevap geldi",
            request.Text.Trim(),
            "StoryReply",
            new Dictionary<string, string>
            {
                ["storyId"] = storyId.ToString(),
                ["chatRoomId"] = room.Data.Id.ToString()
            },
            cancellationToken);
        return room.Data;
    }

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

    public async Task<ClubResponse> CreateClubAsync(CreateClubRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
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
        await _clubMembers.AddAsync(new ClubMember { ClubId = club.Id, UserId = currentUserId, Role = ClubMemberRole.Owner, JoinedAt = _dateTimeProvider.UtcNow }, cancellationToken);
        if (request.CreateChatRoom)
        {
            var room = new ChatRoom
            {
                Type = ChatRoomType.Club,
                Title = club.Name,
                ClubId = club.Id,
                CreatedByUserId = currentUserId,
                IsActive = true
            };
            await _chatRooms.AddAsync(room, cancellationToken);
            await _chatMembers.AddAsync(new ChatMember { ChatRoomId = room.Id, UserId = currentUserId, Role = ChatMemberRole.Owner, JoinedAt = _dateTimeProvider.UtcNow }, cancellationToken);
            club.ChatRoomId = room.Id;
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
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
        if (club.Visibility == ClubVisibility.Public)
        {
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
        return await MapClubAsync(club, currentUserId, cancellationToken);
    }

    private async Task AddClubMemberAsync(Club club, Guid userId, CancellationToken cancellationToken)
    {
        if (await _clubMembers.Query().AnyAsync(x => x.ClubId == club.Id && x.UserId == userId, cancellationToken))
        {
            return;
        }
        await _clubMembers.AddAsync(new ClubMember { ClubId = club.Id, UserId = userId, Role = ClubMemberRole.Member, JoinedAt = _dateTimeProvider.UtcNow }, cancellationToken);
        club.MemberCount++;
        if (club.ChatRoomId.HasValue)
        {
            await _chatMembers.AddAsync(new ChatMember { ChatRoomId = club.ChatRoomId.Value, UserId = userId, Role = ChatMemberRole.Member, JoinedAt = _dateTimeProvider.UtcNow }, cancellationToken);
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

    private async Task<Story> LoadStoryAsync(Guid storyId, CancellationToken cancellationToken)
        => await _stories.Query().Include(x => x.AuthorUser).FirstOrDefaultAsync(x => x.Id == storyId, cancellationToken)
           ?? throw new NotFoundException("Hikaye bulunamadi.");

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
    {
        if (viewerUserId == post.AuthorUserId)
        {
            return true;
        }

        if (viewerUserId.HasValue && await _socialGraph.IsBlockedEitherWayAsync(viewerUserId.Value, post.AuthorUserId, cancellationToken))
        {
            return false;
        }

        return await _socialGraph.CanViewAsync(viewerUserId, post.AuthorUserId, post.Visibility.ToString(), cancellationToken);
    }

    private async Task EnsureCanViewStoryAsync(Guid viewerUserId, Story story, CancellationToken cancellationToken)
    {
        if (story.ExpiresAt <= _dateTimeProvider.UtcNow ||
            await _socialGraph.IsBlockedEitherWayAsync(viewerUserId, story.AuthorUserId, cancellationToken) ||
            !await _socialGraph.CanViewAsync(viewerUserId, story.AuthorUserId, story.Visibility.ToString(), cancellationToken))
        {
            throw new ForbiddenException("Bu hikayeye erisiminiz yok.");
        }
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

    private async Task<StoryResponse> MapStoryAsync(Story story, Guid? currentUserId, CancellationToken cancellationToken)
        => new()
        {
            Id = story.Id,
            AuthorUserId = story.AuthorUserId,
            AuthorFullName = story.AuthorUser.FullName,
            AuthorAvatarUrl = story.AuthorUser.AvatarUrl,
            Type = story.Type.ToString(),
            Text = story.Text,
            MediaUrl = story.MediaUrl,
            ThumbnailUrl = story.ThumbnailUrl,
            Visibility = story.Visibility.ToString(),
            ViewCount = await _storyViews.Query().CountAsync(x => x.StoryId == story.Id, cancellationToken),
            ReactionCount = await _storyReactions.Query().CountAsync(x => x.StoryId == story.Id, cancellationToken),
            IsViewedByCurrentUser = currentUserId.HasValue && await _storyViews.Query().AnyAsync(x => x.StoryId == story.Id && x.ViewerUserId == currentUserId.Value, cancellationToken),
            CreatedAt = story.CreatedAt,
            ExpiresAt = story.ExpiresAt
        };

    private async Task<ClubResponse> MapClubAsync(Club club, Guid? currentUserId, CancellationToken cancellationToken)
        => new()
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
            IsFollowedByCurrentUser = currentUserId.HasValue && await _clubFollows.Query().AnyAsync(x => x.ClubId == club.Id && x.UserId == currentUserId.Value, cancellationToken),
            IsMember = currentUserId.HasValue && await _clubMembers.Query().AnyAsync(x => x.ClubId == club.Id && x.UserId == currentUserId.Value, cancellationToken)
        };

    private async Task NotifyAsync(Guid userId, string title, string body, string type, IDictionary<string, string>? data, CancellationToken cancellationToken)
    {
        if (_currentUserService.UserId == userId)
        {
            return;
        }
        await _notifications.AddAsync(new Notification { UserId = userId, Title = title, Body = body, Type = type }, cancellationToken);
        await _notificationSender.SendAsync(userId, title, body, type, data, cancellationToken);
    }

    private static string BuildSlug(string value)
    {
        var chars = value.Trim().ToLowerInvariant().Select(ch => char.IsLetterOrDigit(ch) ? ch : '-').ToArray();
        return new string(chars).Trim('-');
    }
}
