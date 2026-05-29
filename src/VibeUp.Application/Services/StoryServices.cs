using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Extensions;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public interface IStoryPermissionService
{
    Task<bool> CanViewStoryAsync(Guid? viewerUserId, Story story, CancellationToken cancellationToken = default);
    Task<bool> CanCreateStoryAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<bool> CanDeleteStoryAsync(Guid userId, Story story, CancellationToken cancellationToken = default);
    Task<bool> CanViewStoryViewersAsync(Guid userId, Story story, CancellationToken cancellationToken = default);
    Task<bool> CanReactToStoryAsync(Guid userId, Story story, CancellationToken cancellationToken = default);
    Task<bool> CanReplyToStoryAsync(Guid userId, Story story, CancellationToken cancellationToken = default);
}

public interface IStoryService
{
    Task<StoryResponse> CreateStoryAsync(CreateStoryRequest request, CancellationToken cancellationToken = default);
    Task DeleteStoryAsync(Guid storyId, CancellationToken cancellationToken = default);
    Task<StoryResponse> GetStoryByIdAsync(Guid storyId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<StoryResponse>> GetUserStoriesAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<StoryFeedResponse> GetStoryFeedAsync(int page, int pageSize, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<StoryResponse>> GetStoriesAsync(CancellationToken cancellationToken = default);
    Task<StoryResponse> MarkStoryViewedAsync(Guid storyId, CancellationToken cancellationToken = default);
    Task<StoryResponse> ReactToStoryAsync(Guid storyId, ReactStoryRequest request, CancellationToken cancellationToken = default);
    Task<StoryReplyResultResponse> ReplyToStoryAsync(Guid storyId, ReplyStoryRequest request, CancellationToken cancellationToken = default);
    Task<ChatRoomDetailResponse> ReplyStoryAsync(Guid storyId, ReplyStoryRequest request, CancellationToken cancellationToken = default);
    Task<StoryViewersResponse> GetStoryViewersAsync(Guid storyId, int page, int pageSize, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<StoryResponse>> GetMyActiveStoriesAsync(CancellationToken cancellationToken = default);
    Task<UserStorySummaryResponse> GetStorySummaryForViewerAsync(Guid? viewerUserId, Guid targetUserId, CancellationToken cancellationToken = default);
    Task<int> ExpireOldStoriesAsync(CancellationToken cancellationToken = default);
}

public sealed class StoryPermissionService : IStoryPermissionService
{
    private readonly ISocialGraphService _socialGraph;
    private readonly IRepository<UserBlock> _blocks;
    private readonly IRepository<User> _users;
    private readonly IRepository<StoryCustomViewer> _customViewers;
    private readonly IDateTimeProvider _dateTimeProvider;

    public StoryPermissionService(
        ISocialGraphService socialGraph,
        IRepository<UserBlock> blocks,
        IRepository<User> users,
        IRepository<StoryCustomViewer> customViewers,
        IDateTimeProvider dateTimeProvider)
    {
        _socialGraph = socialGraph;
        _blocks = blocks;
        _users = users;
        _customViewers = customViewers;
        _dateTimeProvider = dateTimeProvider;
    }

    public async Task<bool> CanViewStoryAsync(Guid? viewerUserId, Story story, CancellationToken cancellationToken = default)
    {
        if (!story.IsActive || story.IsDeleted || story.ExpiresAt <= _dateTimeProvider.UtcNow)
        {
            return viewerUserId == story.AuthorUserId;
        }

        if (viewerUserId == story.AuthorUserId)
        {
            return true;
        }

        if (!viewerUserId.HasValue)
        {
            return story.Visibility == SocialVisibility.Public;
        }

        if (await _socialGraph.IsBlockedEitherWayAsync(viewerUserId.Value, story.AuthorUserId, cancellationToken))
        {
            return false;
        }

        var authorActive = await _users.Query().AsNoTracking()
            .AnyAsync(x => x.Id == story.AuthorUserId && x.IsActive, cancellationToken);
        if (!authorActive)
        {
            return false;
        }

        return story.Visibility switch
        {
            SocialVisibility.Public => true,
            SocialVisibility.Followers => await _socialGraph.IsFollowingAsync(viewerUserId.Value, story.AuthorUserId, cancellationToken),
            SocialVisibility.Friends => await _socialGraph.IsFriendAsync(viewerUserId.Value, story.AuthorUserId, cancellationToken),
            SocialVisibility.Private => false,
            SocialVisibility.Custom => viewerUserId == story.AuthorUserId || await _customViewers.Query().AsNoTracking()
                .AnyAsync(x => x.StoryId == story.Id && x.ViewerUserId == viewerUserId.Value, cancellationToken),
            _ => false
        };
    }

    public async Task<bool> CanCreateStoryAsync(Guid userId, CancellationToken cancellationToken = default)
        => await _users.Query().AsNoTracking().AnyAsync(x => x.Id == userId && x.IsActive, cancellationToken);

    public Task<bool> CanDeleteStoryAsync(Guid userId, Story story, CancellationToken cancellationToken = default)
        => Task.FromResult(userId == story.AuthorUserId);

    public Task<bool> CanViewStoryViewersAsync(Guid userId, Story story, CancellationToken cancellationToken = default)
        => Task.FromResult(userId == story.AuthorUserId);

    public async Task<bool> CanReactToStoryAsync(Guid userId, Story story, CancellationToken cancellationToken = default)
    {
        if (userId == story.AuthorUserId || !story.IsActive || story.ExpiresAt <= _dateTimeProvider.UtcNow)
        {
            return false;
        }

        return await CanViewStoryAsync(userId, story, cancellationToken);
    }

    public async Task<bool> CanReplyToStoryAsync(Guid userId, Story story, CancellationToken cancellationToken = default)
    {
        if (userId == story.AuthorUserId || !story.IsActive || story.ExpiresAt <= _dateTimeProvider.UtcNow)
        {
            return false;
        }

        if (!await CanViewStoryAsync(userId, story, cancellationToken))
        {
            return false;
        }

        return await _socialGraph.CanMessageAsync(userId, story.AuthorUserId, cancellationToken);
    }
}

public sealed class StoryService : ServiceBase, IStoryService
{
    private const int MaxStoriesPerHour = 20;
    private const int MaxTextLength = 500;
    private const int MaxCaptionLength = 250;
    private const int MaxReplyLength = 600;

    private readonly IRepository<User> _users;
    private readonly IRepository<UserFollow> _follows;
    private readonly IRepository<UserBlock> _blocks;
    private readonly IRepository<Story> _stories;
    private readonly IRepository<StoryView> _storyViews;
    private readonly IRepository<StoryReaction> _storyReactions;
    private readonly IRepository<StoryReply> _storyReplies;
    private readonly IRepository<StoryCustomViewer> _customViewers;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly ISocialGraphService _socialGraph;
    private readonly IStoryPermissionService _storyPermissions;
    private readonly IChatService _chatService;
    private readonly INotificationSender _notificationSender;
    private readonly IGamificationEventHandler _gamificationEventHandler;
    private readonly IEntitlementService _entitlementService;

    public StoryService(
        IRepository<User> users,
        IRepository<UserFollow> follows,
        IRepository<UserBlock> blocks,
        IRepository<Story> stories,
        IRepository<StoryView> storyViews,
        IRepository<StoryReaction> storyReactions,
        IRepository<StoryReply> storyReplies,
        IRepository<StoryCustomViewer> customViewers,
        IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService,
        IDateTimeProvider dateTimeProvider,
        ISocialGraphService socialGraph,
        IStoryPermissionService storyPermissions,
        IChatService chatService,
        INotificationSender notificationSender,
        IGamificationEventHandler gamificationEventHandler,
        IEntitlementService entitlementService)
    {
        _users = users;
        _follows = follows;
        _blocks = blocks;
        _stories = stories;
        _storyViews = storyViews;
        _storyReactions = storyReactions;
        _storyReplies = storyReplies;
        _customViewers = customViewers;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
        _socialGraph = socialGraph;
        _storyPermissions = storyPermissions;
        _chatService = chatService;
        _notificationSender = notificationSender;
        _gamificationEventHandler = gamificationEventHandler;
        _entitlementService = entitlementService;
    }

    public async Task<StoryResponse> CreateStoryAsync(CreateStoryRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        if (!await _storyPermissions.CanCreateStoryAsync(currentUserId, cancellationToken))
        {
            throw new ForbiddenException("Hikaye olusturma yetkiniz yok.");
        }

        await _entitlementService.EnsureUsageAvailableAsync(currentUserId, PremiumFeatureCodes.StoryMonthlyLimit, 1, null, cancellationToken);

        var oneHourAgo = _dateTimeProvider.UtcNow.AddHours(-1);
        var recentCount = await _stories.Query().CountAsync(x => x.AuthorUserId == currentUserId && x.CreatedAt >= oneHourAgo, cancellationToken);
        if (recentCount >= MaxStoriesPerHour)
        {
            throw new BusinessException("Saatlik hikaye paylasim limitine ulastiniz.");
        }

        var type = EnumParser.ParseOrDefault(request.Type, SocialMediaType.Text);
        var textContent = (request.TextContent ?? request.Text).Trim();
        var caption = request.Caption?.Trim();
        if (caption?.Length > MaxCaptionLength)
        {
            throw new BusinessException($"Caption en fazla {MaxCaptionLength} karakter olabilir.");
        }

        if (textContent.Length > MaxTextLength)
        {
            throw new BusinessException($"Metin en fazla {MaxTextLength} karakter olabilir.");
        }

        switch (type)
        {
            case SocialMediaType.Image or SocialMediaType.Video when string.IsNullOrWhiteSpace(request.MediaUrl):
                throw new BusinessException("Medya hikayesi icin medya url gereklidir.");
            case SocialMediaType.Text when string.IsNullOrWhiteSpace(textContent):
                throw new BusinessException("Metin hikayesi icin icerik zorunludur.");
        }

        if (type == SocialMediaType.Text && string.IsNullOrWhiteSpace(request.BackgroundColor) && string.IsNullOrWhiteSpace(textContent))
        {
            throw new BusinessException("Bos hikaye olusturulamaz.");
        }

        var user = await _users.GetByIdAsync(currentUserId, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");
        var visibility = ParseStoryVisibility(request.Visibility, user.DefaultStoryVisibility);

        var story = new Story
        {
            AuthorUserId = currentUserId,
            Type = type,
            Text = textContent,
            Caption = caption,
            MediaUrl = request.MediaUrl,
            ThumbnailUrl = request.ThumbnailUrl,
            BackgroundColor = request.BackgroundColor ?? (type == SocialMediaType.Text ? "#111827" : null),
            TextColor = request.TextColor ?? (type == SocialMediaType.Text ? "#FFFFFF" : null),
            FontStyle = request.FontStyle,
            DurationSeconds = request.DurationSeconds,
            Visibility = visibility,
            ExpiresAt = _dateTimeProvider.UtcNow.AddHours(24),
            IsActive = true
        };
        await _stories.AddAsync(story, cancellationToken);

        if (visibility == SocialVisibility.Custom && request.CustomViewerUserIds.Count > 0)
        {
            foreach (var viewerId in request.CustomViewerUserIds.Distinct().Where(x => x != currentUserId))
            {
                await _customViewers.AddAsync(new StoryCustomViewer { StoryId = story.Id, ViewerUserId = viewerId }, cancellationToken);
            }
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _entitlementService.ConsumeUsageAsync(currentUserId, PremiumFeatureCodes.StoryMonthlyLimit, 1, null, cancellationToken);
        await _gamificationEventHandler.OnStoryCreatedAsync(currentUserId, story.Id, cancellationToken);
        return await MapStoryAsync(await LoadStoryAsync(story.Id, cancellationToken), currentUserId, cancellationToken);
    }

    public async Task DeleteStoryAsync(Guid storyId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var story = await LoadStoryAsync(storyId, cancellationToken);
        if (!await _storyPermissions.CanDeleteStoryAsync(currentUserId, story, cancellationToken))
        {
            throw new ForbiddenException("Bu hikayeyi silemezsiniz.");
        }

        story.IsDeleted = true;
        story.IsActive = false;
        story.DeletedAt = _dateTimeProvider.UtcNow;
        _stories.Update(story);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<StoryResponse> GetStoryByIdAsync(Guid storyId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var story = await LoadStoryAsync(storyId, cancellationToken);
        await EnsureCanViewStoryAsync(currentUserId, story, cancellationToken);
        return await MapStoryAsync(story, currentUserId, cancellationToken);
    }

    public async Task<IReadOnlyCollection<StoryResponse>> GetUserStoriesAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var stories = await ActiveStoriesQuery()
            .Where(x => x.AuthorUserId == userId)
            .OrderBy(x => x.CreatedAt)
            .ToListAsync(cancellationToken);

        var response = new List<StoryResponse>();
        foreach (var story in stories)
        {
            if (await _storyPermissions.CanViewStoryAsync(currentUserId, story, cancellationToken))
            {
                response.Add(await MapStoryAsync(story, currentUserId, cancellationToken));
            }
        }

        return response;
    }

    public async Task<StoryFeedResponse> GetStoryFeedAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var blockedIds = BlockedIds(currentUserId);
        var followingIds = await _follows.Query().AsNoTracking()
            .Where(x => x.FollowerUserId == currentUserId && x.Status == FollowStatus.Accepted)
            .Select(x => x.FollowingUserId)
            .ToListAsync(cancellationToken);

        var friendIds = new List<Guid>();
        foreach (var followingId in followingIds)
        {
            if (await _socialGraph.IsFriendAsync(currentUserId, followingId, cancellationToken))
            {
                friendIds.Add(followingId);
            }
        }

        var priorityUserIds = followingIds
            .OrderByDescending(x => friendIds.Contains(x))
            .ThenBy(x => x)
            .ToList();

        var stories = await ActiveStoriesQuery()
            .Where(x => !blockedIds.Contains(x.AuthorUserId) &&
                (x.AuthorUserId == currentUserId || priorityUserIds.Contains(x.AuthorUserId)))
            .OrderByDescending(x => x.CreatedAt)
            .ToListAsync(cancellationToken);

        var visibleStories = new List<Story>();
        foreach (var story in stories)
        {
            if (await _storyPermissions.CanViewStoryAsync(currentUserId, story, cancellationToken))
            {
                visibleStories.Add(story);
            }
        }

        var grouped = visibleStories
            .GroupBy(x => x.AuthorUserId)
            .Select(g => new
            {
                UserId = g.Key,
                Stories = g.OrderBy(x => x.CreatedAt).ToList(),
                Latest = g.Max(x => x.CreatedAt)
            })
            .OrderByDescending(x => x.UserId == currentUserId)
            .ThenByDescending(x => friendIds.Contains(x.UserId))
            .ThenByDescending(x => x.Latest)
            .ToList();

        var pagedGroups = grouped.Skip((page - 1) * pageSize).Take(pageSize).ToList();
        var items = new List<StoryFeedItemResponse>();
        foreach (var group in pagedGroups)
        {
            var author = group.Stories[0].AuthorUser;
            var mappedStories = new List<StoryResponse>();
            foreach (var story in group.Stories)
            {
                mappedStories.Add(await MapStoryAsync(story, currentUserId, cancellationToken));
            }

            items.Add(new StoryFeedItemResponse
            {
                User = MapUserSummary(author),
                HasUnviewedStory = mappedStories.Any(x => !x.IsViewedByCurrentUser),
                StoryCount = mappedStories.Count,
                LatestStoryAt = group.Latest,
                Stories = mappedStories
            });
        }

        return new StoryFeedResponse
        {
            Items = items,
            Page = page,
            PageSize = pageSize,
            HasNext = grouped.Count > page * pageSize
        };
    }

    public async Task<IReadOnlyCollection<StoryResponse>> GetStoriesAsync(CancellationToken cancellationToken = default)
    {
        var feed = await GetStoryFeedAsync(1, 100, cancellationToken);
        return feed.Items.SelectMany(x => x.Stories).ToList();
    }

    public async Task<StoryResponse> MarkStoryViewedAsync(Guid storyId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var story = await LoadStoryAsync(storyId, cancellationToken);
        await EnsureCanViewStoryAsync(currentUserId, story, cancellationToken);

        if (currentUserId != story.AuthorUserId &&
            !await _storyViews.Query().AnyAsync(x => x.StoryId == storyId && x.ViewerUserId == currentUserId, cancellationToken))
        {
            await _storyViews.AddAsync(new StoryView
            {
                StoryId = storyId,
                ViewerUserId = currentUserId,
                ViewedAt = _dateTimeProvider.UtcNow
            }, cancellationToken);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }

        return await MapStoryAsync(story, currentUserId, cancellationToken);
    }

    public async Task<StoryResponse> ReactToStoryAsync(Guid storyId, ReactStoryRequest request, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var story = await LoadStoryAsync(storyId, cancellationToken);
        if (!await _storyPermissions.CanReactToStoryAsync(currentUserId, story, cancellationToken))
        {
            throw new ForbiddenException("Bu hikayeye tepki veremezsiniz.");
        }

        var (type, emoji) = ParseReaction(request.ReactionType ?? request.Type);
        var reaction = await _storyReactions.Query().FirstOrDefaultAsync(x => x.StoryId == storyId && x.UserId == currentUserId, cancellationToken);
        if (reaction is null)
        {
            await _storyReactions.AddAsync(new StoryReaction
            {
                StoryId = storyId,
                UserId = currentUserId,
                Type = type,
                ReactionEmoji = emoji
            }, cancellationToken);
        }
        else
        {
            reaction.Type = type;
            reaction.ReactionEmoji = emoji;
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var sender = await _users.Query().AsNoTracking().FirstAsync(x => x.Id == currentUserId, cancellationToken);
        await NotifyAsync(
            story.AuthorUserId,
            "Hikayene tepki verdi",
            $"{sender.FullName} hikayene {emoji ?? type.ToString()} ile tepki verdi.",
            "StoryReactionReceived",
            new Dictionary<string, string>
            {
                ["storyId"] = storyId.ToString(),
                ["senderUserId"] = currentUserId.ToString()
            },
            cancellationToken);

        return await MapStoryAsync(story, currentUserId, cancellationToken);
    }

    public async Task<StoryReplyResultResponse> ReplyToStoryAsync(Guid storyId, ReplyStoryRequest request, CancellationToken cancellationToken = default)
    {
        var message = request.Text.Trim();
        if (string.IsNullOrWhiteSpace(message))
        {
            throw new BusinessException("Cevap metni zorunludur.");
        }

        if (message.Length > MaxReplyLength)
        {
            throw new BusinessException($"Cevap en fazla {MaxReplyLength} karakter olabilir.");
        }

        var currentUserId = RequireUserId(_currentUserService);
        var story = await LoadStoryAsync(storyId, cancellationToken);
        if (!await _storyPermissions.CanReplyToStoryAsync(currentUserId, story, cancellationToken))
        {
            throw new ForbiddenException("Bu hikayeye cevap yazamazsiniz.");
        }

        var room = await _chatService.GetOrCreateDirectChatAsync(story.AuthorUserId, cancellationToken);
        if (room.Data is null)
        {
            throw new BusinessException("Ozel sohbet acilamadi.");
        }

        var chatMessage = await _chatService.SendStoryReplyAsync(room.Data.Id, storyId, message, cancellationToken);
        var reply = new StoryReply
        {
            StoryId = storyId,
            SenderUserId = currentUserId,
            OwnerUserId = story.AuthorUserId,
            Message = message,
            ChatRoomId = room.Data.Id,
            ChatMessageId = chatMessage.Data?.Id
        };
        await _storyReplies.AddAsync(reply, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var sender = await _users.Query().AsNoTracking().FirstAsync(x => x.Id == currentUserId, cancellationToken);
        await NotifyAsync(
            story.AuthorUserId,
            "Hikayene cevap geldi",
            $"{sender.FullName} hikayene cevap verdi.",
            "StoryReplyReceived",
            new Dictionary<string, string>
            {
                ["storyId"] = storyId.ToString(),
                ["senderUserId"] = currentUserId.ToString(),
                ["chatId"] = room.Data.Id.ToString()
            },
            cancellationToken);

        return new StoryReplyResultResponse
        {
            StoryId = storyId,
            ChatId = room.Data.Id,
            MessageId = chatMessage.Data?.Id ?? Guid.Empty,
            CreatedAt = reply.CreatedAt
        };
    }

    public async Task<ChatRoomDetailResponse> ReplyStoryAsync(Guid storyId, ReplyStoryRequest request, CancellationToken cancellationToken = default)
    {
        var result = await ReplyToStoryAsync(storyId, request, cancellationToken);
        var room = await _chatService.GetOrCreateDirectChatAsync(
            (await LoadStoryAsync(storyId, cancellationToken)).AuthorUserId,
            cancellationToken);
        return room.Data ?? throw new BusinessException("Sohbet bulunamadi.");
    }

    public async Task<StoryViewersResponse> GetStoryViewersAsync(Guid storyId, int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        var story = await LoadStoryAsync(storyId, cancellationToken);
        if (!await _storyPermissions.CanViewStoryViewersAsync(currentUserId, story, cancellationToken))
        {
            throw new ForbiddenException("Goruntuleyen listesine erisiminiz yok.");
        }

        var query = _storyViews.Query().AsNoTracking()
            .Include(x => x.ViewerUser)
            .Where(x => x.StoryId == storyId)
            .OrderByDescending(x => x.ViewedAt);

        var total = await query.CountAsync(cancellationToken);
        var views = await query.Skip((page - 1) * pageSize).Take(pageSize).ToListAsync(cancellationToken);
        var reactions = await _storyReactions.Query().AsNoTracking()
            .Where(x => x.StoryId == storyId)
            .ToDictionaryAsync(x => x.UserId, x => x.ReactionEmoji ?? x.Type.ToString(), cancellationToken);

        var items = views.Select(x => new StoryViewerItemResponse
        {
            Viewer = MapUserSummary(x.ViewerUser),
            ViewedAt = x.ViewedAt,
            Reaction = reactions.GetValueOrDefault(x.ViewerUserId)
        }).ToList();

        return new StoryViewersResponse
        {
            Items = items,
            ViewCount = total,
            Page = page,
            PageSize = pageSize,
            HasNext = total > page * pageSize
        };
    }

    public async Task<IReadOnlyCollection<StoryResponse>> GetMyActiveStoriesAsync(CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        return await GetUserStoriesAsync(currentUserId, cancellationToken);
    }

    public async Task<UserStorySummaryResponse> GetStorySummaryForViewerAsync(Guid? viewerUserId, Guid targetUserId, CancellationToken cancellationToken = default)
    {
        var stories = await ActiveStoriesQuery()
            .Where(x => x.AuthorUserId == targetUserId)
            .OrderBy(x => x.CreatedAt)
            .ToListAsync(cancellationToken);

        var visible = new List<Story>();
        foreach (var story in stories)
        {
            if (await _storyPermissions.CanViewStoryAsync(viewerUserId, story, cancellationToken))
            {
                visible.Add(story);
            }
        }

        if (visible.Count == 0)
        {
            return new UserStorySummaryResponse();
        }

        var viewedStoryIds = viewerUserId.HasValue
            ? await _storyViews.Query().AsNoTracking()
                .Where(x => x.ViewerUserId == viewerUserId.Value && visible.Select(s => s.Id).Contains(x.StoryId))
                .Select(x => x.StoryId)
                .ToListAsync(cancellationToken)
            : [];

        var hasUnviewed = viewerUserId.HasValue && visible.Any(story =>
            story.AuthorUserId != viewerUserId.Value && !viewedStoryIds.Contains(story.Id));

        return new UserStorySummaryResponse
        {
            HasActiveStory = true,
            HasUnviewedStory = hasUnviewed,
            ActiveStoryCount = visible.Count
        };
    }

    public async Task<int> ExpireOldStoriesAsync(CancellationToken cancellationToken = default)
    {
        var now = _dateTimeProvider.UtcNow;
        var expired = await _stories.Query()
            .Where(x => x.IsActive && x.ExpiresAt <= now)
            .Take(500)
            .ToListAsync(cancellationToken);

        foreach (var story in expired)
        {
            story.IsActive = false;
            story.UpdatedAt = now;
        }

        if (expired.Count > 0)
        {
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }

        return expired.Count;
    }

    private IQueryable<Story> ActiveStoriesQuery()
        => _stories.Query().AsNoTracking()
            .Include(x => x.AuthorUser)
            .Where(x => x.IsActive && x.ExpiresAt > _dateTimeProvider.UtcNow);

    private async Task EnsureCanViewStoryAsync(Guid viewerUserId, Story story, CancellationToken cancellationToken)
    {
        if (!await _storyPermissions.CanViewStoryAsync(viewerUserId, story, cancellationToken))
        {
            throw new ForbiddenException("Bu hikayeye erisiminiz yok.");
        }
    }

    private async Task<Story> LoadStoryAsync(Guid storyId, CancellationToken cancellationToken)
        => await _stories.Query().Include(x => x.AuthorUser).FirstOrDefaultAsync(x => x.Id == storyId, cancellationToken)
           ?? throw new NotFoundException("Hikaye bulunamadi.");

    private IQueryable<Guid> BlockedIds(Guid userId)
        => _blocks.Query().Where(x => x.BlockerUserId == userId).Select(x => x.BlockedUserId)
            .Union(_blocks.Query().Where(x => x.BlockedUserId == userId).Select(x => x.BlockerUserId));

    private async Task<StoryResponse> MapStoryAsync(Story story, Guid? currentUserId, CancellationToken cancellationToken)
    {
        var canView = currentUserId.HasValue && await _storyPermissions.CanViewStoryAsync(currentUserId, story, cancellationToken);
        var isOwner = currentUserId == story.AuthorUserId;
        var canReact = currentUserId.HasValue && await _storyPermissions.CanReactToStoryAsync(currentUserId.Value, story, cancellationToken);
        var canReply = currentUserId.HasValue && await _storyPermissions.CanReplyToStoryAsync(currentUserId.Value, story, cancellationToken);
        var viewCount = await _storyViews.Query().CountAsync(x => x.StoryId == story.Id && x.ViewerUserId != story.AuthorUserId, cancellationToken);

        return new StoryResponse
        {
            Id = story.Id,
            AuthorUserId = story.AuthorUserId,
            AuthorFullName = story.AuthorUser.FullName,
            AuthorAvatarUrl = story.AuthorUser.AvatarUrl,
            AuthorUsername = story.AuthorUser.Username,
            User = MapUserSummary(story.AuthorUser),
            Type = story.Type.ToString(),
            MediaType = story.Type.ToString(),
            Text = story.Text,
            TextContent = story.Text,
            Caption = story.Caption,
            MediaUrl = story.MediaUrl,
            ThumbnailUrl = story.ThumbnailUrl,
            BackgroundColor = story.BackgroundColor,
            TextColor = story.TextColor,
            FontStyle = story.FontStyle,
            Visibility = ToStoryVisibilityLabel(story.Visibility),
            DurationSeconds = story.DurationSeconds,
            ViewCount = viewCount,
            ReactionCount = await _storyReactions.Query().CountAsync(x => x.StoryId == story.Id, cancellationToken),
            IsViewedByCurrentUser = currentUserId.HasValue && await _storyViews.Query()
                .AnyAsync(x => x.StoryId == story.Id && x.ViewerUserId == currentUserId.Value, cancellationToken),
            CanView = canView,
            CanReply = canReply,
            CanReact = canReact,
            CanDelete = isOwner,
            CreatedAt = story.CreatedAt,
            ExpiresAt = story.ExpiresAt
        };
    }

    private static StoryUserSummaryResponse MapUserSummary(User user)
        => new()
        {
            Id = user.Id,
            Username = user.Username,
            FullName = user.FullName,
            ProfileImageUrl = user.AvatarUrl
        };

    private static SocialVisibility ParseStoryVisibility(string? value, SocialVisibility userDefault)
    {
        if (string.IsNullOrWhiteSpace(value))
        {
            return userDefault;
        }

        return value.Trim() switch
        {
            "Everyone" or "Public" => SocialVisibility.Public,
            "Followers" => SocialVisibility.Followers,
            "Friends" => SocialVisibility.Friends,
            "OnlyMe" or "Private" => SocialVisibility.Private,
            "Custom" => SocialVisibility.Custom,
            _ => EnumParser.ParseOrDefault(value, userDefault)
        };
    }

    public static string ToStoryVisibilityLabel(SocialVisibility visibility)
        => visibility switch
        {
            SocialVisibility.Public => "Everyone",
            SocialVisibility.Followers => "Followers",
            SocialVisibility.Friends => "Friends",
            SocialVisibility.Private => "OnlyMe",
            SocialVisibility.Custom => "Custom",
            _ => "Everyone"
        };

    private static (StoryReactionType type, string? emoji) ParseReaction(string value)
        => value switch
        {
            "❤️" or "Love" => (StoryReactionType.Love, "❤️"),
            "😂" or "Laugh" => (StoryReactionType.Laugh, "😂"),
            "🔥" or "Fire" => (StoryReactionType.Wow, "🔥"),
            "👏" or "Clap" => (StoryReactionType.Wow, "👏"),
            "😮" or "Wow" => (StoryReactionType.Wow, "😮"),
            "😢" or "Sad" => (StoryReactionType.Sad, "😢"),
            "👍" or "Like" => (StoryReactionType.Like, "👍"),
            _ => Enum.TryParse<StoryReactionType>(value, true, out var parsed) ? (parsed, null) : (StoryReactionType.Like, value)
        };

    private async Task NotifyAsync(
        Guid userId,
        string title,
        string body,
        string type,
        Dictionary<string, string> data,
        CancellationToken cancellationToken)
    {
        try
        {
            await _notificationSender.SendAsync(userId, title, body, type, data, cancellationToken);
        }
        catch
        {
            // Notification failure should not break story actions.
        }
    }
}
