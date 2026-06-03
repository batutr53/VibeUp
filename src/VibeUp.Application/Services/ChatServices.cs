using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Common.Models;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using FluentValidation;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public sealed class ChatService : ServiceBase, IChatService
{
    private readonly IRepository<ChatRoom> _chatRooms;
    private readonly IRepository<ChatMember> _chatMembers;
    private readonly IRepository<ChatMessage> _chatMessages;
    private readonly IRepository<User> _users;
    private readonly IRepository<Post> _posts;
    private readonly IRepository<Event> _events;
    private readonly IRepository<ClubMember> _clubMembers;
    private readonly IRepository<Story> _stories;
    private readonly IRepository<Complaint> _complaints;
    private readonly IRepository<Notification> _notifications;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IChatRealtimeNotifier _chatRealtimeNotifier;
    private readonly IFileStorageService _fileStorageService;
    private readonly INotificationSender _notificationSender;
    private readonly ISocialGraphService _socialGraphService;
    private readonly IValidator<SendChatMessageRequest> _sendValidator;
    private readonly IValidator<SendChatAttachmentRequest> _attachmentValidator;
    private readonly IValidator<CreateChatAnnouncementRequest> _announcementValidator;
    private readonly IValidator<UpdateChatMessageRequest> _updateValidator;
    private readonly IValidator<ModerateChatMemberRequest> _moderationValidator;
    private readonly IValidator<CreateChatReportRequest> _reportValidator;
    private readonly IValidator<MarkChatAsReadRequest> _readValidator;
    private readonly IValidator<ChatMessagesQuery> _messagesQueryValidator;
    private readonly IEntitlementService _entitlementService;

    public ChatService(
        IRepository<ChatRoom> chatRooms,
        IRepository<ChatMember> chatMembers,
        IRepository<ChatMessage> chatMessages,
        IRepository<User> users,
        IRepository<Post> posts,
        IRepository<Event> events,
        IRepository<ClubMember> clubMembers,
        IRepository<Story> stories,
        IRepository<Complaint> complaints,
        IRepository<Notification> notifications,
        IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService,
        IDateTimeProvider dateTimeProvider,
        IChatRealtimeNotifier chatRealtimeNotifier,
        IFileStorageService fileStorageService,
        INotificationSender notificationSender,
        ISocialGraphService socialGraphService,
        IValidator<SendChatMessageRequest> sendValidator,
        IValidator<SendChatAttachmentRequest> attachmentValidator,
        IValidator<CreateChatAnnouncementRequest> announcementValidator,
        IValidator<UpdateChatMessageRequest> updateValidator,
        IValidator<ModerateChatMemberRequest> moderationValidator,
        IValidator<CreateChatReportRequest> reportValidator,
        IValidator<MarkChatAsReadRequest> readValidator,
        IValidator<ChatMessagesQuery> messagesQueryValidator,
        IEntitlementService entitlementService)
    {
        _chatRooms = chatRooms;
        _chatMembers = chatMembers;
        _chatMessages = chatMessages;
        _users = users;
        _posts = posts;
        _events = events;
        _clubMembers = clubMembers;
        _stories = stories;
        _complaints = complaints;
        _notifications = notifications;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
        _chatRealtimeNotifier = chatRealtimeNotifier;
        _fileStorageService = fileStorageService;
        _notificationSender = notificationSender;
        _socialGraphService = socialGraphService;
        _sendValidator = sendValidator;
        _attachmentValidator = attachmentValidator;
        _announcementValidator = announcementValidator;
        _updateValidator = updateValidator;
        _moderationValidator = moderationValidator;
        _reportValidator = reportValidator;
        _readValidator = readValidator;
        _messagesQueryValidator = messagesQueryValidator;
        _entitlementService = entitlementService;
    }

    public async Task<ApiResponse<IReadOnlyCollection<ChatRoomListItemResponse>>> GetMyChatsAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        await EnsureApprovedEventChatMembershipsAsync(userId, cancellationToken);

        var query = _chatMembers.Query()
            .AsNoTracking()
            .Include(x => x.ChatRoom)
            .Where(x => x.UserId == userId && x.LeftAt == null && x.ChatRoom.IsActive && !x.IsArchived);

        var items = await query
            .OrderByDescending(x => x.ChatRoom.LastMessageAt ?? x.ChatRoom.CreatedAt)
            .Select(x => new
            {
                Member = x,
                LastReadAt = x.LastReadMessageId == null
                    ? (DateTime?)null
                    : _chatMessages.Query().Where(m => m.Id == x.LastReadMessageId).Select(m => (DateTime?)m.CreatedAt).FirstOrDefault(),
                UnreadCount = _chatMessages.Query().Count(m =>
                    m.ChatRoomId == x.ChatRoomId &&
                    !m.IsDeleted &&
                    m.SenderUserId != userId &&
                    (m.Type == ChatMessageType.Text || m.Type == ChatMessageType.Announcement || m.Type == ChatMessageType.Image || m.Type == ChatMessageType.Video || m.Type == ChatMessageType.File || m.Type == ChatMessageType.PostShare || m.Type == ChatMessageType.EventShare || m.Type == ChatMessageType.StoryReply || (x.LastReadMessageId == null && m.Type == ChatMessageType.System)) &&
                    m.CreatedAt >= x.JoinedAt &&
                    (x.LastReadMessageId == null || m.CreatedAt > _chatMessages.Query().Where(lm => lm.Id == x.LastReadMessageId).Select(lm => lm.CreatedAt).FirstOrDefault()))
            })
            .ToListAsync(cancellationToken);

        var response = items.Select(x => new ChatRoomListItemResponse
            {
                Id = x.Member.ChatRoomId,
                Type = x.Member.ChatRoom.Type.ToString(),
                Title = x.Member.ChatRoom.Title,
                EventId = x.Member.ChatRoom.EventId,
                TeamId = x.Member.ChatRoom.TeamId,
                ReservationId = x.Member.ChatRoom.ReservationId,
                DirectUserOneId = x.Member.ChatRoom.DirectUserOneId,
                DirectUserTwoId = x.Member.ChatRoom.DirectUserTwoId,
                ClubId = x.Member.ChatRoom.ClubId,
                LastMessageText = x.Member.ChatRoom.LastMessageText,
                LastMessageAt = x.Member.ChatRoom.LastMessageAt,
                UnreadCount = x.UnreadCount,
                IsMuted = x.Member.IsMuted,
                IsArchived = x.Member.IsArchived,
                IsReadOnly = x.Member.ChatRoom.IsReadOnly,
                IsActive = x.Member.ChatRoom.IsActive
            }).ToList();

        return ApiResponse<IReadOnlyCollection<ChatRoomListItemResponse>>.Ok(response, "Sohbetler listelendi");
    }

    public async Task<ApiResponse<ChatRoomDetailResponse>> GetChatRoomDetailAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var room = await LoadAccessibleRoomQuery(userId)
            .Include(x => x.Members).ThenInclude(x => x.User)
            .Include(x => x.PinnedMessage).ThenInclude(x => x!.SenderUser)
            .Include(x => x.PinnedMessage).ThenInclude(x => x!.ReplyToMessage)
            .FirstOrDefaultAsync(x => x.Id == chatRoomId, cancellationToken)
            ?? throw new NotFoundException("Sohbet odasi bulunamadi.");

        var currentMember = room.Members.FirstOrDefault(x => x.UserId == userId);
        var canManage = string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase) ||
                        currentMember?.Role is ChatMemberRole.Owner or ChatMemberRole.Moderator;
        var canSend = string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase) ||
                      (currentMember is not null && currentMember.LeftAt == null && currentMember.CanSendMessage && room.IsActive && !room.IsReadOnly);
        var unreadCount = await CalculateUnreadCountAsync(room.Id, userId, currentMember, cancellationToken);

        var response = new ChatRoomDetailResponse
        {
            Id = room.Id,
            Type = room.Type.ToString(),
            Title = room.Title,
            EventId = room.EventId,
            TeamId = room.TeamId,
            ReservationId = room.ReservationId,
            DirectUserOneId = room.DirectUserOneId,
            DirectUserTwoId = room.DirectUserTwoId,
            ClubId = room.ClubId,
            IsActive = room.IsActive,
            IsReadOnly = room.IsReadOnly,
            CanSendMessage = canSend,
            CanManageRoom = canManage,
            CurrentUserRole = string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase)
                ? nameof(UserRole.Admin)
                : currentMember?.Role.ToString(),
            UnreadCount = unreadCount,
            CurrentUserLastReadMessageId = currentMember?.LastReadMessageId,
            LastMessageText = room.LastMessageText,
            LastMessageAt = room.LastMessageAt,
            PinnedMessage = room.PinnedMessage is null ? null : MapMessage(room.PinnedMessage, userId, new[] { room.PinnedMessage }),
            Members = room.Members.OrderBy(x => x.JoinedAt).Select(x => MapMember(x, userId, currentMember, canManage)).ToList()
        };

        return ApiResponse<ChatRoomDetailResponse>.Ok(response, "Sohbet detayi getirildi");
    }

    public async Task<ApiResponse<PagedResponse<ChatMessageResponse>>> GetMessagesAsync(Guid chatRoomId, ChatMessagesQuery query, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_messagesQueryValidator, query, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        await EnsureRoomAccessAsync(chatRoomId, userId, cancellationToken);

        var messagesQuery = _chatMessages.Query()
            .AsNoTracking()
            .Include(x => x.SenderUser)
            .Include(x => x.ReplyToMessage)
            .Where(x => x.ChatRoomId == chatRoomId);

        if (query.BeforeMessageId.HasValue)
        {
            var beforeMessage = await _chatMessages.Query().AsNoTracking()
                .FirstOrDefaultAsync(x => x.Id == query.BeforeMessageId.Value, cancellationToken);
            if (beforeMessage is not null)
            {
                messagesQuery = messagesQuery.Where(x => x.CreatedAt < beforeMessage.CreatedAt);
            }
        }

        if (query.BeforeDate.HasValue)
        {
            messagesQuery = messagesQuery.Where(x => x.CreatedAt < query.BeforeDate.Value);
        }

        if (!string.IsNullOrWhiteSpace(query.Search))
        {
            var search = query.Search.Trim();
            messagesQuery = messagesQuery.Where(x =>
                x.Text.Contains(search) ||
                (x.SenderUser != null && x.SenderUser.FullName.Contains(search)));
        }

        var totalCount = await messagesQuery.CountAsync(cancellationToken);
        var rawItems = await messagesQuery.OrderByDescending(x => x.CreatedAt)
            .Skip((query.Page - 1) * query.PageSize)
            .Take(query.PageSize)
            .ToListAsync(cancellationToken);

        var items = rawItems
            .OrderBy(x => x.CreatedAt)
            .Select(x => MapMessage(x, userId, rawItems))
            .ToList();

        var paged = new PagedResult<ChatMessageResponse>
        {
            Items = items,
            Page = query.Page,
            PageSize = query.PageSize,
            TotalCount = totalCount
        }.ToResponse();

        return ApiResponse<PagedResponse<ChatMessageResponse>>.Ok(paged, "Mesajlar listelendi");
    }

    public async Task<ApiResponse<ChatMessageResponse>> SendMessageAsync(Guid chatRoomId, SendChatMessageRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_sendValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);

        var user = await GetActiveUserAsync(userId, cancellationToken);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        await EnsureCanSendAsync(room, userId, cancellationToken);
        await EnsureReplyMessageExistsAsync(chatRoomId, request.ReplyToMessageId, cancellationToken);

        var created = await CreateAndLoadMessageAsync(
            room,
            userId,
            ChatMessageType.Text,
            request.Text.Trim(),
            null,
            request.ReplyToMessageId,
            cancellationToken);
        var response = MapMessage(created, userId, new[] { created });

        await NotifyMembersForUserMessageAsync(room, user, created.Type, created.Text, cancellationToken);
        await _chatRealtimeNotifier.PublishMessageAsync(chatRoomId, response, cancellationToken);

        return ApiResponse<ChatMessageResponse>.Ok(response, "Mesaj gönderildi");
    }

    public async Task<ApiResponse<ChatMessageResponse>> SendAttachmentAsync(Guid chatRoomId, Stream stream, string fileName, string contentType, SendChatAttachmentRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_attachmentValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var user = await GetActiveUserAsync(userId, cancellationToken);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        await EnsureCanSendAsync(room, userId, cancellationToken);
        await EnsureReplyMessageExistsAsync(chatRoomId, request.ReplyToMessageId, cancellationToken);

        if (string.IsNullOrWhiteSpace(contentType))
        {
            throw new BusinessException("Dosya turu belirlenemedi.");
        }

        var isImage = contentType.StartsWith("image/", StringComparison.OrdinalIgnoreCase);
        var attachmentUrl = await _fileStorageService.SaveAsync(stream, fileName, "chat", contentType, cancellationToken)
            ?? throw new BusinessException("Dosya kaydedilemedi.");

        var caption = string.IsNullOrWhiteSpace(request.Text) ? (isImage ? "Gorsel paylasildi." : fileName) : request.Text.Trim();
        var created = await CreateAndLoadMessageAsync(
            room,
            userId,
            isImage ? ChatMessageType.Image : ChatMessageType.File,
            caption,
            attachmentUrl,
            request.ReplyToMessageId,
            cancellationToken,
            roomLastMessageText: string.IsNullOrWhiteSpace(request.Text) ? (isImage ? "Gorsel paylasildi." : $"Dosya: {fileName}") : caption);
        var response = MapMessage(created, userId, new[] { created });

        await NotifyMembersForUserMessageAsync(room, user, created.Type, created.Text, cancellationToken);
        await _chatRealtimeNotifier.PublishMessageAsync(chatRoomId, response, cancellationToken);
        return ApiResponse<ChatMessageResponse>.Ok(response, isImage ? "Gorsel gonderildi" : "Dosya gonderildi");
    }

    public async Task<ApiResponse<ChatMessageResponse>> CreateAnnouncementAsync(Guid chatRoomId, CreateChatAnnouncementRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_announcementValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var user = await GetActiveUserAsync(userId, cancellationToken);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        await EnsureCanManageRoomAsync(room, userId, cancellationToken);
        if (room.ClubId.HasValue)
        {
            var clubMember = await _clubMembers.Query().AsNoTracking()
                .FirstOrDefaultAsync(x => x.ClubId == room.ClubId.Value && x.UserId == userId, cancellationToken);
            if (clubMember is null || (clubMember.Role != ClubMemberRole.Owner && !clubMember.CanSendAnnouncements))
            {
                throw new ForbiddenException("Bu kulup icin duyuru gonderme yetkiniz yok.");
            }
        }

        if (!room.IsActive)
        {
            throw new BusinessException("Kapali sohbette duyuru paylasilamaz.");
        }

        await EnsureAnnouncementEntitlementAsync(room, userId, cancellationToken);

        var created = await CreateAndLoadMessageAsync(
            room,
            userId,
            ChatMessageType.Announcement,
            request.Text.Trim(),
            null,
            null,
            cancellationToken,
            roomLastMessageText: $"Duyuru: {request.Text.Trim()}");

        if (request.PinToTop)
        {
            await SetPinnedMessageAsync(room, created, userId, cancellationToken);
            created.IsPinned = true;
        }

        var response = MapMessage(created, userId, new[] { created });

        await NotifyMembersForUserMessageAsync(room, user, created.Type, created.Text, cancellationToken);
        await _chatRealtimeNotifier.PublishMessageAsync(chatRoomId, response, cancellationToken);
        await ConsumeAnnouncementUsageAsync(room, userId, cancellationToken);
        return ApiResponse<ChatMessageResponse>.Ok(response, "Duyuru paylasildi");
    }

    public async Task<ApiResponse<ChatMessageResponse>> UpdateMessageAsync(Guid chatRoomId, Guid messageId, UpdateChatMessageRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_updateValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);

        var message = await _chatMessages.Query()
            .Include(x => x.SenderUser)
            .FirstOrDefaultAsync(x => x.Id == messageId && x.ChatRoomId == chatRoomId, cancellationToken)
            ?? throw new NotFoundException("Mesaj bulunamadi.");

        if (message.IsDeleted)
        {
            throw new BusinessException("Silinmis mesaj duzenlenemez.");
        }

        if (message.Type != ChatMessageType.Text)
        {
            throw new ForbiddenException("Bu mesaj tipi duzenlenemez.");
        }

        if (message.SenderUserId != userId)
        {
            throw new ForbiddenException("Sadece kendi mesajinizi duzenleyebilirsiniz.");
        }

        var room = await _chatRooms.Query()
            .FirstOrDefaultAsync(x => x.Id == chatRoomId, cancellationToken)
            ?? throw new NotFoundException("Sohbet odasi bulunamadi.");

        message.Text = request.Text.Trim();
        message.EditedAt = _dateTimeProvider.UtcNow;

        var latestMessageId = await _chatMessages.Query()
            .Where(x => x.ChatRoomId == chatRoomId)
            .OrderByDescending(x => x.CreatedAt)
            .Select(x => x.Id)
            .FirstOrDefaultAsync(cancellationToken);

        if (latestMessageId == message.Id)
        {
            room.LastMessageText = message.Text;
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var response = MapMessage(message, userId, new[] { message });
        await _chatRealtimeNotifier.PublishMessageUpdatedAsync(chatRoomId, response, cancellationToken);
        return ApiResponse<ChatMessageResponse>.Ok(response, "Mesaj güncellendi");
    }

    public async Task<ApiResponse<ChatMessageResponse?>> PinMessageAsync(Guid chatRoomId, Guid messageId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        await EnsureCanManageRoomAsync(room, userId, cancellationToken);

        var message = await _chatMessages.Query()
            .Include(x => x.SenderUser)
            .Include(x => x.ReplyToMessage)
            .FirstOrDefaultAsync(x => x.Id == messageId && x.ChatRoomId == chatRoomId, cancellationToken)
            ?? throw new NotFoundException("Sabitlenecek mesaj bulunamadi.");

        if (message.IsDeleted)
        {
            throw new BusinessException("Silinmis mesaj sabitlenemez.");
        }

        if (message.Type == ChatMessageType.System)
        {
            throw new BusinessException("Sistem mesaji sabitlenemez.");
        }

        await SetPinnedMessageAsync(room, message, userId, cancellationToken);
        var response = MapMessage(message, userId, new[] { message });
        return ApiResponse<ChatMessageResponse?>.Ok(response, "Mesaj sabitlendi");
    }

    public async Task<ApiResponse<object?>> UnpinMessageAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        await EnsureCanManageRoomAsync(room, userId, cancellationToken);

        if (room.PinnedMessageId is null)
        {
            return ApiResponse<object?>.Ok(null, "Sabit mesaj zaten yok");
        }

        var message = await _chatMessages.GetByIdAsync(room.PinnedMessageId.Value, cancellationToken);
        if (message != null)
        {
            message.IsPinned = false;
        }

        room.PinnedMessageId = null;
        room.PinnedByUserId = null;
        room.PinnedAt = null;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _chatRealtimeNotifier.PublishPinnedMessageChangedAsync(chatRoomId, null, cancellationToken);
        return ApiResponse<object?>.Ok(null, "Sabit mesaj kaldirildi");
    }

    public async Task<ApiResponse<IReadOnlyCollection<ChatMessageResponse>>> GetPinnedMessagesAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        await EnsureRoomAccessAsync(chatRoomId, userId, cancellationToken);

        var messages = await _chatMessages.Query()
            .AsNoTracking()
            .Include(x => x.SenderUser)
            .Include(x => x.ReplyToMessage)
            .Where(x => x.ChatRoomId == chatRoomId && x.IsPinned && !x.IsDeleted)
            .OrderByDescending(x => x.CreatedAt)
            .ToListAsync(cancellationToken);

        var response = messages.Select(x => MapMessage(x, userId, messages)).ToList();
        return ApiResponse<IReadOnlyCollection<ChatMessageResponse>>.Ok(response, "Sabitlenmiş mesajlar listelendi");
    }

    public async Task<ApiResponse<ChatMemberResponse>> RestrictMemberAsync(Guid chatRoomId, Guid memberId, ModerateChatMemberRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_moderationValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        var actor = await EnsureCanModerateMemberAsync(room, userId, memberId, allowModeratorRoleChange: false, cancellationToken);
        var target = actor.TargetMember;

        if (!target.CanSendMessage && target.LeftAt is null)
        {
            return ApiResponse<ChatMemberResponse>.Ok(MapMember(target, userId, actor.ActorMember, true), "Kullanıcının mesaj yetkisi zaten kapalı");
        }

        target.CanSendMessage = false;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await CreateSystemMessageAsync(chatRoomId, BuildModerationMessage(target.User.FullName, "mesaj gönderme yetkisi kapatıldı", actor.ActorUser.FullName, request.Reason), cancellationToken);
        await CreateModerationNotificationAsync(target.UserId, room.Id, room.Title, "Bu sohbette mesaj gönderme yetkiniz geçici olarak kapatıldı.", cancellationToken);
        return ApiResponse<ChatMemberResponse>.Ok(MapMember(target, userId, actor.ActorMember, true), "Kullanıcının mesaj yetkisi kapatıldı");
    }

    public async Task<ApiResponse<ChatMemberResponse>> AllowMemberAsync(Guid chatRoomId, Guid memberId, ModerateChatMemberRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_moderationValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        var actor = await EnsureCanModerateMemberAsync(room, userId, memberId, allowModeratorRoleChange: false, cancellationToken);
        var target = actor.TargetMember;

        if (target.LeftAt is not null)
        {
            throw new BusinessException("Gruptan ayrılmış kullanıcı tekrar etkinlik/takım akışıyla eklenmelidir.");
        }

        target.CanSendMessage = true;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await CreateSystemMessageAsync(chatRoomId, BuildModerationMessage(target.User.FullName, "yeniden mesaj gönderebilir", actor.ActorUser.FullName, request.Reason), cancellationToken);
        await CreateModerationNotificationAsync(target.UserId, room.Id, room.Title, "Bu sohbette mesaj gönderme yetkiniz tekrar açıldı.", cancellationToken);
        return ApiResponse<ChatMemberResponse>.Ok(MapMember(target, userId, actor.ActorMember, true), "Kullanıcının mesaj yetkisi açıldı");
    }

    public async Task<ApiResponse<ChatMemberResponse>> RemoveMemberAsync(Guid chatRoomId, Guid memberId, ModerateChatMemberRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_moderationValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        var actor = await EnsureCanModerateMemberAsync(room, userId, memberId, allowModeratorRoleChange: false, cancellationToken);
        var target = actor.TargetMember;

        if (target.LeftAt is not null)
        {
            return ApiResponse<ChatMemberResponse>.Ok(MapMember(target, userId, actor.ActorMember, true), "Kullanıcı zaten gruptan ayrılmış");
        }

        target.LeftAt = _dateTimeProvider.UtcNow;
        target.CanSendMessage = false;
        target.IsMuted = true;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await CreateSystemMessageAsync(chatRoomId, BuildModerationMessage(target.User.FullName, "gruptan çıkarıldı", actor.ActorUser.FullName, request.Reason), cancellationToken);
        await CreateModerationNotificationAsync(target.UserId, room.Id, room.Title, "Bu sohbet grubundan çıkarıldınız.", cancellationToken);
        return ApiResponse<ChatMemberResponse>.Ok(MapMember(target, userId, actor.ActorMember, true), "Kullanıcı gruptan çıkarıldı");
    }

    public async Task<ApiResponse<ChatMemberResponse>> PromoteModeratorAsync(Guid chatRoomId, Guid memberId, ModerateChatMemberRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_moderationValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        var actor = await EnsureCanPromoteOrDemoteAsync(room, userId, memberId, cancellationToken);
        var target = actor.TargetMember;

        if (target.LeftAt is not null)
        {
            throw new BusinessException("Gruptan ayrılmış kullanıcı moderatör yapılamaz.");
        }

        if (target.Role == ChatMemberRole.Moderator)
        {
            return ApiResponse<ChatMemberResponse>.Ok(MapMember(target, userId, actor.ActorMember, true), "Kullanıcı zaten moderatör");
        }

        target.Role = ChatMemberRole.Moderator;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await CreateSystemMessageAsync(chatRoomId, BuildModerationMessage(target.User.FullName, "moderatör yapıldı", actor.ActorUser.FullName, request.Reason), cancellationToken);
        await CreateModerationNotificationAsync(target.UserId, room.Id, room.Title, "Bu sohbette moderatör olarak yetkilendirildiniz.", cancellationToken);
        return ApiResponse<ChatMemberResponse>.Ok(MapMember(target, userId, actor.ActorMember, true), "Kullanıcı moderatör yapıldı");
    }

    public async Task<ApiResponse<ChatMemberResponse>> DemoteModeratorAsync(Guid chatRoomId, Guid memberId, ModerateChatMemberRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_moderationValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        var actor = await EnsureCanPromoteOrDemoteAsync(room, userId, memberId, cancellationToken);
        var target = actor.TargetMember;

        if (target.Role == ChatMemberRole.Owner)
        {
            throw new ForbiddenException("Owner rolü moderatör akışıyla değiştirilemez.");
        }

        if (target.Role != ChatMemberRole.Moderator)
        {
            return ApiResponse<ChatMemberResponse>.Ok(MapMember(target, userId, actor.ActorMember, true), "Kullanıcı zaten moderatör değil");
        }

        target.Role = ChatMemberRole.Member;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await CreateSystemMessageAsync(chatRoomId, BuildModerationMessage(target.User.FullName, "moderatörlükten çıkarıldı", actor.ActorUser.FullName, request.Reason), cancellationToken);
        await CreateModerationNotificationAsync(target.UserId, room.Id, room.Title, "Bu sohbette moderatör yetkiniz kaldırıldı.", cancellationToken);
        return ApiResponse<ChatMemberResponse>.Ok(MapMember(target, userId, actor.ActorMember, true), "Kullanıcının moderatör yetkisi kaldırıldı");
    }

    public async Task<ApiResponse<ChatModerationReportResponse>> CreateReportAsync(Guid chatRoomId, CreateChatReportRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_reportValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        await EnsureRoomAccessAsync(chatRoomId, userId, cancellationToken);

        ChatMessage? message = null;
        if (request.MessageId.HasValue)
        {
            message = await _chatMessages.Query()
                .Include(x => x.SenderUser)
                .FirstOrDefaultAsync(x => x.Id == request.MessageId.Value && x.ChatRoomId == chatRoomId, cancellationToken)
                ?? throw new NotFoundException("Raporlanacak mesaj bulunamadi.");
        }

        Guid? reportedUserId = request.TargetUserId ?? message?.SenderUserId;
        User? reportedUser = null;
        if (reportedUserId.HasValue)
        {
            reportedUser = await _users.GetByIdAsync(reportedUserId.Value, cancellationToken);
        }

        if (message?.SenderUserId == userId || reportedUserId == userId)
        {
            throw new BusinessException("Kendi mesajınızı veya kendinizi raporlayamazsınız.");
        }

        var complaint = new Complaint
        {
            ReporterUserId = userId,
            TargetUserId = reportedUserId,
            ChatRoomId = chatRoomId,
            ChatMessageId = request.MessageId,
            Reason = request.Reason.Trim(),
            Description = request.Description.Trim(),
            Status = ComplaintStatus.Open
        };

        await _complaints.AddAsync(complaint, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var response = new ChatModerationReportResponse
        {
            Id = complaint.Id,
            ChatRoomId = chatRoomId,
            ChatMessageId = complaint.ChatMessageId,
            ReportedUserId = complaint.TargetUserId,
            ReportedUserName = reportedUser?.FullName ?? message?.SenderUser?.FullName,
            Reason = complaint.Reason,
            Description = complaint.Description,
            Status = complaint.Status.ToString(),
            CreatedAt = complaint.CreatedAt
        };

        return ApiResponse<ChatModerationReportResponse>.Ok(response, "Rapor oluşturuldu");
    }

    public async Task<ApiResponse<object?>> MarkAsReadAsync(Guid chatRoomId, MarkChatAsReadRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_readValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var member = await _chatMembers.Query()
            .FirstOrDefaultAsync(x => x.ChatRoomId == chatRoomId && x.UserId == userId, cancellationToken)
            ?? throw new ForbiddenException("Bu sohbete erisiminiz yok.");

        if (!await _chatMessages.Query().AnyAsync(x => x.Id == request.LastReadMessageId && x.ChatRoomId == chatRoomId, cancellationToken))
        {
            throw new BusinessException("Okunacak mesaj bulunamadi.");
        }

        member.LastReadMessageId = request.LastReadMessageId;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _chatRealtimeNotifier.PublishChatReadAsync(chatRoomId, userId, request.LastReadMessageId, cancellationToken);

        return ApiResponse<object?>.Ok(null, "Sohbet okundu olarak işaretlendi");
    }

    public async Task<ApiResponse<object?>> MuteAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var member = await GetRequiredMemberAsync(chatRoomId, cancellationToken);
        member.IsMuted = true;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return ApiResponse<object?>.Ok(null, "Sohbet sessize alindi");
    }

    public async Task<ApiResponse<object?>> UnmuteAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var member = await GetRequiredMemberAsync(chatRoomId, cancellationToken);
        member.IsMuted = false;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return ApiResponse<object?>.Ok(null, "Sohbet sessizden cikarildi");
    }

    public async Task<ApiResponse<object?>> DeleteMessageAsync(Guid chatRoomId, Guid messageId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var member = await _chatMembers.Query()
            .AsNoTracking()
            .FirstOrDefaultAsync(x => x.ChatRoomId == chatRoomId && x.UserId == userId, cancellationToken);

        var message = await _chatMessages.Query()
            .FirstOrDefaultAsync(x => x.Id == messageId && x.ChatRoomId == chatRoomId, cancellationToken)
            ?? throw new NotFoundException("Mesaj bulunamadi.");

        if (message.IsDeleted)
        {
            throw new BusinessException("Mesaj zaten silinmis.");
        }

        var isAdmin = string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase);
        var canModerate = member?.Role is ChatMemberRole.Owner or ChatMemberRole.Moderator;
        var isOwnerMessage = message.SenderUserId == userId;

        if (message.Type == ChatMessageType.System && !isAdmin && !canModerate)
        {
            throw new ForbiddenException("Sistem mesaji silinemez.");
        }

        if (!isAdmin && !canModerate && !isOwnerMessage)
        {
            throw new ForbiddenException("Bu mesaji silemezsiniz.");
        }

        message.IsDeleted = true;
        message.DeletedAt = _dateTimeProvider.UtcNow;
        message.Text = "Bu mesaj silindi.";

        var room = await _chatRooms.Query()
            .FirstOrDefaultAsync(x => x.Id == chatRoomId, cancellationToken);
        var clearedPinnedMessage = room is not null && room.PinnedMessageId == messageId;
        if (clearedPinnedMessage)
        {
            room!.PinnedMessageId = null;
            room.PinnedByUserId = null;
            room.PinnedAt = null;
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _chatRealtimeNotifier.PublishMessageDeletedAsync(chatRoomId, messageId, message.DeletedAt.Value, cancellationToken);
        if (clearedPinnedMessage)
        {
            await _chatRealtimeNotifier.PublishPinnedMessageChangedAsync(chatRoomId, null, cancellationToken);
        }

        return ApiResponse<object?>.Ok(null, "Mesaj silindi");
    }

    public async Task<ApiResponse<ChatRoomDetailResponse>> GetOrCreateDirectChatAsync(Guid targetUserId, CancellationToken cancellationToken = default)
    {
        var currentUserId = RequireUserId(_currentUserService);
        if (currentUserId == targetUserId)
        {
            throw new BusinessException("Kendinizle ozel sohbet baslatamazsiniz.");
        }

        var target = await GetActiveUserAsync(targetUserId, cancellationToken);
        var current = await GetActiveUserAsync(currentUserId, cancellationToken);
        if (!await _socialGraphService.CanMessageAsync(currentUserId, targetUserId, cancellationToken))
        {
            throw new ForbiddenException("Bu kullaniciya mesaj gonderemezsiniz.");
        }

        var one = currentUserId.CompareTo(targetUserId) < 0 ? currentUserId : targetUserId;
        var two = currentUserId.CompareTo(targetUserId) < 0 ? targetUserId : currentUserId;
        var room = await _chatRooms.Query()
            .Include(x => x.Members)
            .FirstOrDefaultAsync(x => x.Type == ChatRoomType.Direct && x.DirectUserOneId == one && x.DirectUserTwoId == two, cancellationToken);

        if (room is null)
        {
            room = new ChatRoom
            {
                Type = ChatRoomType.Direct,
                Title = $"{current.FullName}, {target.FullName}",
                DirectUserOneId = one,
                DirectUserTwoId = two,
                CreatedByUserId = currentUserId,
                IsActive = true
            };
            await _chatRooms.AddAsync(room, cancellationToken);
            await _chatMembers.AddAsync(new ChatMember { ChatRoomId = room.Id, UserId = currentUserId, Role = ChatMemberRole.Member, JoinedAt = _dateTimeProvider.UtcNow }, cancellationToken);
            await _chatMembers.AddAsync(new ChatMember { ChatRoomId = room.Id, UserId = targetUserId, Role = ChatMemberRole.Member, JoinedAt = _dateTimeProvider.UtcNow }, cancellationToken);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }
        else
        {
            foreach (var member in room.Members.Where(x => x.LeftAt.HasValue || x.IsArchived))
            {
                member.LeftAt = null;
                member.CanSendMessage = true;
                member.IsArchived = false;
            }
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }

        return await GetChatRoomDetailAsync(room.Id, cancellationToken);
    }

    public async Task<ApiResponse<object?>> ArchiveAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var member = await GetRequiredMemberAsync(chatRoomId, cancellationToken);
        member.IsArchived = true;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return ApiResponse<object?>.Ok(null, "Sohbet arsivlendi");
    }

    public async Task<ApiResponse<object?>> UnarchiveAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var member = await GetRequiredMemberAsync(chatRoomId, cancellationToken);
        member.IsArchived = false;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return ApiResponse<object?>.Ok(null, "Sohbet arsivden cikarildi");
    }

    public async Task<ApiResponse<ChatMessageResponse>> SharePostAsync(Guid chatRoomId, Guid postId, string? text, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        await EnsureCanSendAsync(room, userId, cancellationToken);
        if (!await _posts.Query().AsNoTracking().AnyAsync(x => x.Id == postId, cancellationToken))
        {
            throw new NotFoundException("Gonderi bulunamadi.");
        }
        var message = await CreateAndLoadMessageAsync(room, userId, ChatMessageType.PostShare, string.IsNullOrWhiteSpace(text) ? "Gonderi paylasildi." : text.Trim(), null, null, cancellationToken, "Gonderi paylasildi.", sharedPostId: postId);
        var response = MapMessage(message, userId, new[] { message });
        await _chatRealtimeNotifier.PublishMessageAsync(chatRoomId, response, cancellationToken);
        return ApiResponse<ChatMessageResponse>.Ok(response, "Gonderi paylasildi");
    }

    public async Task<ApiResponse<ChatMessageResponse>> ShareEventAsync(Guid chatRoomId, Guid eventId, string? text, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        await EnsureCanSendAsync(room, userId, cancellationToken);
        if (!await _events.Query().AsNoTracking().AnyAsync(x => x.Id == eventId, cancellationToken))
        {
            throw new NotFoundException("Etkinlik bulunamadi.");
        }
        var message = await CreateAndLoadMessageAsync(room, userId, ChatMessageType.EventShare, string.IsNullOrWhiteSpace(text) ? "Etkinlik paylasildi." : text.Trim(), null, null, cancellationToken, "Etkinlik paylasildi.", sharedEventId: eventId);
        var response = MapMessage(message, userId, new[] { message });
        await _chatRealtimeNotifier.PublishMessageAsync(chatRoomId, response, cancellationToken);
        return ApiResponse<ChatMessageResponse>.Ok(response, "Etkinlik paylasildi");
    }

    public async Task<ApiResponse<ChatMessageResponse>> SendStoryReplyAsync(Guid chatRoomId, Guid storyId, string text, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        await EnsureCanSendAsync(room, userId, cancellationToken);
        if (!await _stories.Query().AsNoTracking().AnyAsync(x => x.Id == storyId, cancellationToken))
        {
            throw new NotFoundException("Hikaye bulunamadi.");
        }

        if (string.IsNullOrWhiteSpace(text))
        {
            throw new BusinessException("Hikaye cevabi bos olamaz.");
        }

        var message = await CreateAndLoadMessageAsync(room, userId, ChatMessageType.StoryReply, text.Trim(), null, null, cancellationToken, "Hikayeye yanit", sharedStoryId: storyId);
        var response = MapMessage(message, userId, new[] { message });
        await _chatRealtimeNotifier.PublishMessageAsync(chatRoomId, response, cancellationToken);
        return ApiResponse<ChatMessageResponse>.Ok(response, "Hikaye cevabi gonderildi");
    }

    private async Task<User> GetActiveUserAsync(Guid userId, CancellationToken cancellationToken)
    {
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        if (!user.IsActive)
        {
            throw new ForbiddenException("Pasif kullanici mesaj gonderemez.");
        }

        return user;
    }

    private async Task<ChatRoom> GetRequiredRoomAsync(Guid chatRoomId, CancellationToken cancellationToken)
        => await _chatRooms.Query().FirstOrDefaultAsync(x => x.Id == chatRoomId, cancellationToken)
           ?? throw new NotFoundException("Sohbet odasi bulunamadi.");

    private async Task EnsureCanSendAsync(ChatRoom room, Guid userId, CancellationToken cancellationToken)
    {
        if (string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            if (!room.IsActive)
            {
                throw new BusinessException("Bu sohbet mesaj gondermeye kapali.");
            }

            return;
        }

        var member = await _chatMembers.Query()
            .FirstOrDefaultAsync(x => x.ChatRoomId == room.Id && x.UserId == userId, cancellationToken)
            ?? throw new ForbiddenException("Bu sohbete erisiminiz yok.");

        if (member.LeftAt.HasValue || !member.CanSendMessage)
        {
            throw new ForbiddenException("Bu sohbette mesaj gonderemezsiniz.");
        }

        if (!room.IsActive || room.IsReadOnly)
        {
            throw new BusinessException("Bu sohbet mesaj gondermeye kapali.");
        }

        if (room.Type == ChatRoomType.Direct)
        {
            var otherUserId = room.DirectUserOneId == userId ? room.DirectUserTwoId : room.DirectUserOneId;
            if (!otherUserId.HasValue || !await _socialGraphService.CanMessageAsync(userId, otherUserId.Value, cancellationToken))
            {
                throw new ForbiddenException("Bu kullaniciya mesaj gonderemezsiniz.");
            }
        }
    }

    private async Task EnsureCanManageRoomAsync(ChatRoom room, Guid userId, CancellationToken cancellationToken)
    {
        if (string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            return;
        }

        var member = await _chatMembers.Query()
            .AsNoTracking()
            .FirstOrDefaultAsync(x => x.ChatRoomId == room.Id && x.UserId == userId && x.LeftAt == null, cancellationToken)
            ?? throw new ForbiddenException("Bu sohbete erisiminiz yok.");

        if (member.Role is not ChatMemberRole.Owner and not ChatMemberRole.Moderator)
        {
            throw new ForbiddenException("Bu islem icin yetkiniz yok.");
        }
    }

    private async Task<(ChatMember? ActorMember, User ActorUser, ChatMember TargetMember)> EnsureCanModerateMemberAsync(
        ChatRoom room,
        Guid userId,
        Guid targetMemberId,
        bool allowModeratorRoleChange,
        CancellationToken cancellationToken)
    {
        var actorUser = await GetActiveUserAsync(userId, cancellationToken);
        var targetMember = await _chatMembers.Query()
            .Include(x => x.User)
            .FirstOrDefaultAsync(x => x.ChatRoomId == room.Id && x.Id == targetMemberId, cancellationToken)
            ?? throw new NotFoundException("Üye bulunamadi.");

        if (targetMember.UserId == userId)
        {
            throw new BusinessException("Kendi üyeliğiniz üzerinde bu moderasyon işlemi yapılamaz.");
        }

        if (string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            return (null, actorUser, targetMember);
        }

        var actorMember = await _chatMembers.Query()
            .Include(x => x.User)
            .FirstOrDefaultAsync(x => x.ChatRoomId == room.Id && x.UserId == userId && x.LeftAt == null, cancellationToken)
            ?? throw new ForbiddenException("Bu sohbete erisiminiz yok.");

        if (actorMember.Role is not ChatMemberRole.Owner and not ChatMemberRole.Moderator)
        {
            throw new ForbiddenException("Bu işlem için moderasyon yetkisi gerekiyor.");
        }

        if (actorMember.Role == ChatMemberRole.Moderator &&
            (targetMember.Role is ChatMemberRole.Owner or ChatMemberRole.Moderator || allowModeratorRoleChange))
        {
            throw new ForbiddenException("Moderatörler sadece normal üyeleri yönetebilir.");
        }

        if (actorMember.Role == ChatMemberRole.Owner && allowModeratorRoleChange && targetMember.Role == ChatMemberRole.Owner)
        {
            throw new ForbiddenException("Owner rolü bu akıştan değiştirilemez.");
        }

        return (actorMember, actorUser, targetMember);
    }

    private Task<(ChatMember? ActorMember, User ActorUser, ChatMember TargetMember)> EnsureCanPromoteOrDemoteAsync(
        ChatRoom room,
        Guid userId,
        Guid targetMemberId,
        CancellationToken cancellationToken)
        => EnsureCanModerateMemberAsync(room, userId, targetMemberId, allowModeratorRoleChange: true, cancellationToken);

    private async Task EnsureReplyMessageExistsAsync(Guid chatRoomId, Guid? replyToMessageId, CancellationToken cancellationToken)
    {
        if (!replyToMessageId.HasValue)
        {
            return;
        }

        var exists = await _chatMessages.Query()
            .AnyAsync(x => x.Id == replyToMessageId.Value && x.ChatRoomId == chatRoomId, cancellationToken);
        if (!exists)
        {
            throw new BusinessException("Yanitanacak mesaj bulunamadi.");
        }
    }

    private async Task<ChatMessage> CreateAndLoadMessageAsync(
        ChatRoom room,
        Guid? senderUserId,
        ChatMessageType type,
        string text,
        string? attachmentUrl,
        Guid? replyToMessageId,
        CancellationToken cancellationToken,
        string? roomLastMessageText = null,
        Guid? sharedPostId = null,
        Guid? sharedEventId = null,
        Guid? sharedStoryId = null)
    {
        var message = new ChatMessage
        {
            ChatRoomId = room.Id,
            SenderUserId = senderUserId,
            Type = type,
            Text = text,
            AttachmentUrl = attachmentUrl,
            ReplyToMessageId = replyToMessageId,
            SharedPostId = sharedPostId,
            SharedEventId = sharedEventId,
            SharedStoryId = sharedStoryId,
            CreatedAt = _dateTimeProvider.UtcNow
        };

        await _chatMessages.AddAsync(message, cancellationToken);
        room.LastMessageText = roomLastMessageText ?? text;
        room.LastMessageAt = message.CreatedAt;
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        return await _chatMessages.Query().AsNoTracking()
            .Include(x => x.SenderUser)
            .Include(x => x.ReplyToMessage)
            .FirstAsync(x => x.Id == message.Id, cancellationToken);
    }

    private async Task SetPinnedMessageAsync(ChatRoom room, ChatMessage message, Guid pinnedByUserId, CancellationToken cancellationToken)
    {
        var trackedMessage = await GetTrackedChatMessageAsync(message.Id, cancellationToken)
            ?? throw new NotFoundException("Mesaj bulunamadi.");

        if (room.PinnedMessageId.HasValue && room.PinnedMessageId != trackedMessage.Id)
        {
            var currentPinned = await GetTrackedChatMessageAsync(room.PinnedMessageId.Value, cancellationToken, throwIfNotFound: false);
            if (currentPinned is not null)
            {
                currentPinned.IsPinned = false;
            }
        }

        room.PinnedMessageId = message.Id;
        room.PinnedByUserId = pinnedByUserId;
        room.PinnedAt = _dateTimeProvider.UtcNow;
        trackedMessage.IsPinned = true;

        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var response = MapMessage(trackedMessage, RequireUserId(_currentUserService), new[] { trackedMessage });
        await _chatRealtimeNotifier.PublishPinnedMessageChangedAsync(room.Id, response, cancellationToken);
    }

    private async Task CreateSystemMessageAsync(Guid chatRoomId, string text, CancellationToken cancellationToken)
    {
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        var message = new ChatMessage
        {
            ChatRoomId = chatRoomId,
            SenderUserId = null,
            Type = ChatMessageType.System,
            Text = text,
            CreatedAt = _dateTimeProvider.UtcNow
        };

        await _chatMessages.AddAsync(message, cancellationToken);
        room.LastMessageText = text;
        room.LastMessageAt = message.CreatedAt;
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    private async Task<ChatMessage?> GetTrackedChatMessageAsync(Guid messageId, CancellationToken cancellationToken, bool throwIfNotFound = true)
    {
        var loaded = await _chatMessages.Query()
            .Include(x => x.SenderUser)
            .Include(x => x.ReplyToMessage)
            .FirstOrDefaultAsync(x => x.Id == messageId, cancellationToken);

        if (loaded is null && throwIfNotFound)
        {
            throw new NotFoundException("Mesaj bulunamadi.");
        }

        return loaded;
    }

    private async Task NotifyMembersForUserMessageAsync(ChatRoom room, User sender, ChatMessageType messageType, string messageText, CancellationToken cancellationToken)
    {
        if (messageType == ChatMessageType.System)
        {
            return;
        }

        var basePreview = messageType == ChatMessageType.Image
            ? "Gorsel paylasildi."
            : messageText;
        var preview = basePreview.Length <= 80 ? basePreview : basePreview[..80];
        var notificationType = messageType == ChatMessageType.Announcement && room.ClubId.HasValue
            ? "ClubAnnouncement"
            : messageType == ChatMessageType.Announcement && room.EventId.HasValue
                ? "EventAnnouncement"
                : "ChatMessage";
        var members = await _chatMembers.Query()
            .Where(x => x.ChatRoomId == room.Id && x.LeftAt == null && !x.IsMuted && x.UserId != sender.Id)
            .ToListAsync(cancellationToken);

        if (members.Count == 0)
        {
            return;
        }

        foreach (var member in members)
        {
            await _notifications.AddAsync(new Notification
            {
                UserId = member.UserId,
                Title = room.Title,
                Body = $"{sender.FullName}: {preview}",
                Type = notificationType,
                DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["chatRoomId"] = room.Id.ToString() })
            }, cancellationToken);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        foreach (var member in members)
        {
            await _notificationSender.SendAsync(
                member.UserId,
                room.Title,
                $"{sender.FullName}: {preview}",
                notificationType,
                new Dictionary<string, string>
                {
                    ["chatRoomId"] = room.Id.ToString()
                },
                cancellationToken);
        }
    }

    private async Task EnsureRoomAccessAsync(Guid chatRoomId, Guid userId, CancellationToken cancellationToken)
    {
        if (string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            if (!await _chatRooms.Query().AnyAsync(x => x.Id == chatRoomId, cancellationToken))
            {
                throw new NotFoundException("Sohbet odasi bulunamadi.");
            }

            return;
        }

        var hasAccess = await _chatMembers.Query().AnyAsync(x => x.ChatRoomId == chatRoomId && x.UserId == userId, cancellationToken);
        if (!hasAccess)
        {
            throw new ForbiddenException("Bu sohbete erisiminiz yok.");
        }
    }

    private IQueryable<ChatRoom> LoadAccessibleRoomQuery(Guid userId)
    {
        if (string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            return _chatRooms.Query().AsNoTracking();
        }

        return _chatRooms.Query()
            .AsNoTracking()
            .Where(x => x.Members.Any(m => m.UserId == userId));
    }

    private async Task<ChatMember> GetRequiredMemberAsync(Guid chatRoomId, CancellationToken cancellationToken)
    {
        var userId = RequireUserId(_currentUserService);
        return await _chatMembers.Query()
            .FirstOrDefaultAsync(x => x.ChatRoomId == chatRoomId && x.UserId == userId, cancellationToken)
            ?? throw new ForbiddenException("Bu sohbete erisiminiz yok.");
    }

    private ChatMemberResponse MapMember(ChatMember member, Guid currentUserId, ChatMember? currentMember, bool currentUserCanManageRoom) => new()
    {
        Id = member.Id,
        UserId = member.UserId,
        FullName = member.User.FullName,
        AvatarUrl = member.User.AvatarUrl,
        Role = member.Role.ToString(),
        JoinedAt = member.JoinedAt,
        LeftAt = member.LeftAt,
        CanSendMessage = member.CanSendMessage,
        IsCurrentUser = member.UserId == currentUserId,
        IsActiveMember = member.LeftAt is null,
        CanBeModeratedByCurrentUser =
            currentUserCanManageRoom &&
            member.UserId != currentUserId &&
            (
                string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase) ||
                currentMember?.Role == ChatMemberRole.Owner ||
                (currentMember?.Role == ChatMemberRole.Moderator && member.Role == ChatMemberRole.Member)
            )
    };

    private static string BuildModerationMessage(string targetFullName, string action, string actorFullName, string? reason)
    {
        var reasonSuffix = string.IsNullOrWhiteSpace(reason) ? string.Empty : $" Sebep: {reason.Trim()}";
        return $"{targetFullName} {action}. İşlemi yapan: {actorFullName}.{reasonSuffix}";
    }

    private async Task CreateModerationNotificationAsync(Guid userId, Guid chatRoomId, string title, string body, CancellationToken cancellationToken)
    {
        await _notifications.AddAsync(new Notification
        {
            UserId = userId,
            Title = title,
            Body = body,
            Type = "ChatModeration",
            DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["chatRoomId"] = chatRoomId.ToString() })
        }, cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            userId,
            title,
            body,
            "ChatModeration",
            new Dictionary<string, string>
            {
                ["chatRoomId"] = chatRoomId.ToString()
            },
            cancellationToken);
    }

    private ChatMessageResponse MapMessage(ChatMessage message, Guid currentUserId, IEnumerable<ChatMessage> contextMessages)
    {
        var readers = _chatMembers.Query()
            .AsNoTracking()
            .Include(x => x.User)
            .Where(member =>
                member.ChatRoomId == message.ChatRoomId &&
                member.UserId != message.SenderUserId &&
                member.LastReadMessage != null &&
                member.LastReadMessage.CreatedAt >= message.CreatedAt)
            .Select(x => x.User.FullName)
            .ToList();
        var sharedPost = message.SharedPostId.HasValue
            ? _posts.Query().AsNoTracking()
                .Include(x => x.AuthorUser)
                .Include(x => x.Media)
                .FirstOrDefault(x => x.Id == message.SharedPostId.Value)
            : null;
        var sharedEvent = message.SharedEventId.HasValue
            ? _events.Query().AsNoTracking().FirstOrDefault(x => x.Id == message.SharedEventId.Value)
            : null;
        var sharedStory = message.SharedStoryId.HasValue
            ? _stories.Query().AsNoTracking()
                .Include(x => x.AuthorUser)
                .FirstOrDefault(x => x.Id == message.SharedStoryId.Value)
            : null;

        return new ChatMessageResponse
        {
            Id = message.Id,
            ChatRoomId = message.ChatRoomId,
            SenderUserId = message.SenderUserId,
            SenderFullName = message.SenderUser?.FullName,
            SenderAvatarUrl = message.SenderUser?.AvatarUrl,
            Type = message.Type.ToString(),
            Text = message.IsDeleted ? "Bu mesaj silindi." : message.Text,
            AttachmentUrl = message.AttachmentUrl,
            ReplyToMessageId = message.ReplyToMessageId,
            ReplyToMessagePreview = message.ReplyToMessage is null
                ? null
                : (message.ReplyToMessage.IsDeleted ? "Bu mesaj silindi." : TrimPreview(message.ReplyToMessage.Text)),
            SharedPostId = message.SharedPostId,
            SharedPostAuthorName = sharedPost?.AuthorUser.FullName,
            SharedPostText = sharedPost is null ? null : TrimPreview(sharedPost.Text),
            SharedPostMediaUrl = sharedPost?.Media.OrderBy(x => x.DisplayOrder).FirstOrDefault()?.Url,
            SharedEventId = message.SharedEventId,
            SharedEventTitle = sharedEvent?.Title,
            SharedEventLocation = sharedEvent is null ? null : $"{sharedEvent.City}, {sharedEvent.District}",
            SharedEventStartDate = sharedEvent?.StartDate,
            SharedStoryId = message.SharedStoryId,
            SharedStoryAuthorName = sharedStory?.AuthorUser.FullName,
            SharedStoryText = sharedStory is null ? null : TrimPreview(sharedStory.Text),
            SharedStoryMediaUrl = sharedStory?.MediaUrl,
            IsMine = message.SenderUserId == currentUserId,
            IsDeleted = message.IsDeleted,
            IsEdited = message.EditedAt.HasValue,
            EditedAt = message.EditedAt,
            ReadByCount = readers.Count,
            IsSeenByOthers = readers.Count > 0,
            ReadByUserNames = readers,
            CreatedAt = message.CreatedAt
        };
    }

    private static string TrimPreview(string text)
        => text.Length <= 80 ? text : $"{text[..80]}...";

    private async Task EnsureApprovedEventChatMembershipsAsync(Guid userId, CancellationToken cancellationToken)
    {
        var events = await _events.Query()
            .AsNoTracking()
            .Include(x => x.Participants)
            .Where(x =>
                x.Status != EventStatus.Cancelled &&
                x.Status != EventStatus.Completed &&
                (x.OrganizerUserId == userId ||
                 x.Participants.Any(p => p.UserId == userId && p.Status == EventParticipantStatus.Approved)))
            .Select(x => new { x.Id, x.Title, x.OrganizerUserId })
            .ToListAsync(cancellationToken);

        foreach (var evt in events)
        {
            var room = await _chatRooms.Query()
                .Include(x => x.Members)
                .FirstOrDefaultAsync(x => x.EventId == evt.Id, cancellationToken);

            if (room is null)
            {
                room = new ChatRoom
                {
                    Type = ChatRoomType.Event,
                    Title = evt.Title,
                    EventId = evt.Id,
                    CreatedByUserId = evt.OrganizerUserId,
                    IsActive = true,
                    IsReadOnly = false
                };

                await _chatRooms.AddAsync(room, cancellationToken);
                await _chatMembers.AddAsync(new ChatMember
                {
                    ChatRoomId = room.Id,
                    UserId = evt.OrganizerUserId,
                    Role = ChatMemberRole.Owner,
                    JoinedAt = _dateTimeProvider.UtcNow,
                    CanSendMessage = true
                }, cancellationToken);
                await _unitOfWork.SaveChangesAsync(cancellationToken);
                await CreateSystemMessageAsync(room.Id, "Etkinlik sohbet grubu oluşturuldu.", cancellationToken);

                room = await _chatRooms.Query()
                    .Include(x => x.Members)
                    .FirstAsync(x => x.Id == room.Id, cancellationToken);
            }

            var member = room.Members.FirstOrDefault(x => x.UserId == userId);
            if (member is null)
            {
                await _chatMembers.AddAsync(new ChatMember
                {
                    ChatRoomId = room.Id,
                    UserId = userId,
                    Role = evt.OrganizerUserId == userId ? ChatMemberRole.Owner : ChatMemberRole.Member,
                    JoinedAt = _dateTimeProvider.UtcNow,
                    CanSendMessage = true
                }, cancellationToken);
                await _unitOfWork.SaveChangesAsync(cancellationToken);
            }
            else if (member.LeftAt is not null)
            {
                member.LeftAt = null;
                member.CanSendMessage = true;
                member.IsMuted = false;
                _chatMembers.Update(member);
                await _unitOfWork.SaveChangesAsync(cancellationToken);
            }
        }
    }

    private async Task<int> CalculateUnreadCountAsync(Guid chatRoomId, Guid userId, ChatMember? member, CancellationToken cancellationToken)
    {
        if (member is null)
        {
            return 0;
        }

        var lastReadCreatedAt = member.LastReadMessageId == null
            ? null
            : await _chatMessages.Query()
                .AsNoTracking()
                .Where(m => m.Id == member.LastReadMessageId)
                .Select(m => (DateTime?)m.CreatedAt)
                .FirstOrDefaultAsync(cancellationToken);

        return await _chatMessages.Query().AsNoTracking().CountAsync(m =>
            m.ChatRoomId == chatRoomId &&
            !m.IsDeleted &&
            m.SenderUserId != userId &&
            (m.Type == ChatMessageType.Text || m.Type == ChatMessageType.Announcement || m.Type == ChatMessageType.Image || m.Type == ChatMessageType.Video || m.Type == ChatMessageType.File || m.Type == ChatMessageType.PostShare || m.Type == ChatMessageType.EventShare || m.Type == ChatMessageType.StoryReply || (member.LastReadMessageId == null && m.Type == ChatMessageType.System)) &&
            m.CreatedAt >= member.JoinedAt &&
            (lastReadCreatedAt == null || m.CreatedAt > lastReadCreatedAt.Value), cancellationToken);
    }

    private async Task EnsureAnnouncementEntitlementAsync(ChatRoom room, Guid userId, CancellationToken cancellationToken)
    {
        if (room.EventId.HasValue)
        {
            await _entitlementService.EnsureCanUseFeatureAsync(userId, PremiumFeatureCodes.EventBulkAnnouncement, cancellationToken);
            await _entitlementService.EnsureUsageAvailableAsync(userId, PremiumFeatureCodes.EventBulkAnnouncementMonthlyLimit, 1, null, cancellationToken);
            return;
        }

        if (room.ClubId.HasValue)
        {
            await _entitlementService.EnsureCanUseClubFeatureAsync(room.ClubId.Value, PremiumFeatureCodes.ClubBulkAnnouncement, cancellationToken);
            await _entitlementService.EnsureUsageAvailableAsync(userId, PremiumFeatureCodes.ClubBulkAnnouncement, 1, room.ClubId, cancellationToken);
        }
    }

    private async Task ConsumeAnnouncementUsageAsync(ChatRoom room, Guid userId, CancellationToken cancellationToken)
    {
        if (room.EventId.HasValue)
        {
            await _entitlementService.ConsumeUsageAsync(userId, PremiumFeatureCodes.EventBulkAnnouncementMonthlyLimit, 1, null, cancellationToken);
            return;
        }

        if (room.ClubId.HasValue)
        {
            await _entitlementService.ConsumeUsageAsync(userId, PremiumFeatureCodes.ClubBulkAnnouncement, 1, room.ClubId, cancellationToken);
        }
    }
}

public sealed class ChatAutomationService : IChatAutomationService
{
    private readonly IRepository<ChatRoom> _chatRooms;
    private readonly IRepository<ChatMember> _chatMembers;
    private readonly IRepository<ChatMessage> _chatMessages;
    private readonly IRepository<Event> _events;
    private readonly IRepository<Team> _teams;
    private readonly IRepository<User> _users;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IDateTimeProvider _dateTimeProvider;

    public ChatAutomationService(
        IRepository<ChatRoom> chatRooms,
        IRepository<ChatMember> chatMembers,
        IRepository<ChatMessage> chatMessages,
        IRepository<Event> events,
        IRepository<Team> teams,
        IRepository<User> users,
        IUnitOfWork unitOfWork,
        IDateTimeProvider dateTimeProvider)
    {
        _chatRooms = chatRooms;
        _chatMembers = chatMembers;
        _chatMessages = chatMessages;
        _events = events;
        _teams = teams;
        _users = users;
        _unitOfWork = unitOfWork;
        _dateTimeProvider = dateTimeProvider;
    }

    public async Task CreateEventChatRoomAsync(Guid eventId, Guid organizerUserId, string eventTitle, CancellationToken cancellationToken = default)
    {
        if (await _chatRooms.Query().AnyAsync(x => x.EventId == eventId, cancellationToken))
        {
            return;
        }

        var room = new ChatRoom
        {
            Type = ChatRoomType.Event,
            Title = eventTitle,
            EventId = eventId,
            CreatedByUserId = organizerUserId,
            IsActive = true,
            IsReadOnly = false
        };

        await _chatRooms.AddAsync(room, cancellationToken);
        await _chatMembers.AddAsync(new ChatMember
        {
            ChatRoomId = room.Id,
            UserId = organizerUserId,
            Role = ChatMemberRole.Owner,
            JoinedAt = _dateTimeProvider.UtcNow,
            CanSendMessage = true
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await CreateSystemMessageAsync(room.Id, "Etkinlik sohbet grubu oluşturuldu.", cancellationToken);
    }

    public async Task AddUserToEventChatAsync(Guid eventId, Guid userId, CancellationToken cancellationToken = default)
    {
        var room = await _chatRooms.Query().FirstOrDefaultAsync(x => x.EventId == eventId, cancellationToken);
        if (room is null)
        {
            var evt = await _events.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == eventId, cancellationToken)
                ?? throw new NotFoundException("Etkinlik bulunamadi.");
            await CreateEventChatRoomAsync(evt.Id, evt.OrganizerUserId, evt.Title, cancellationToken);
            room = await _chatRooms.Query().FirstOrDefaultAsync(x => x.EventId == eventId, cancellationToken)
                ?? throw new NotFoundException("Etkinlik sohbet odasi bulunamadi.");
        }

        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        await AddOrReactivateMemberAsync(room.Id, userId, ChatMemberRole.Member, cancellationToken);
        await CreateSystemMessageAsync(room.Id, $"{user.FullName} etkinliğe katıldı.", cancellationToken);
    }

    public async Task RemoveUserFromEventChatAsync(Guid eventId, Guid userId, CancellationToken cancellationToken = default)
    {
        var room = await _chatRooms.Query().FirstOrDefaultAsync(x => x.EventId == eventId, cancellationToken)
            ?? throw new NotFoundException("Etkinlik sohbet odasi bulunamadi.");
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        await MarkMemberLeftAsync(room.Id, userId, cancellationToken);
        await CreateSystemMessageAsync(room.Id, $"{user.FullName} etkinlikten ayrıldı.", cancellationToken);
    }

    public async Task SetEventChatReadOnlyAsync(Guid eventId, string reason, CancellationToken cancellationToken = default)
    {
        var room = await _chatRooms.Query().FirstOrDefaultAsync(x => x.EventId == eventId, cancellationToken)
            ?? throw new NotFoundException("Etkinlik sohbet odasi bulunamadi.");
        room.IsReadOnly = true;
        _chatRooms.Update(room);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await CreateSystemMessageAsync(room.Id, reason, cancellationToken);
    }

    public async Task CreateTeamChatRoomAsync(Guid teamId, Guid captainUserId, string teamName, CancellationToken cancellationToken = default)
    {
        if (await _chatRooms.Query().AnyAsync(x => x.TeamId == teamId, cancellationToken))
        {
            return;
        }

        var room = new ChatRoom
        {
            Type = ChatRoomType.Team,
            Title = teamName,
            TeamId = teamId,
            CreatedByUserId = captainUserId,
            IsActive = true,
            IsReadOnly = false
        };

        await _chatRooms.AddAsync(room, cancellationToken);
        await _chatMembers.AddAsync(new ChatMember
        {
            ChatRoomId = room.Id,
            UserId = captainUserId,
            Role = ChatMemberRole.Owner,
            JoinedAt = _dateTimeProvider.UtcNow,
            CanSendMessage = true
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await CreateSystemMessageAsync(room.Id, "Takım sohbet grubu oluşturuldu.", cancellationToken);
    }

    public async Task AddUserToTeamChatAsync(Guid teamId, Guid userId, CancellationToken cancellationToken = default)
    {
        var room = await _chatRooms.Query().FirstOrDefaultAsync(x => x.TeamId == teamId, cancellationToken)
            ?? throw new NotFoundException("Takim sohbet odasi bulunamadi.");
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        await AddOrReactivateMemberAsync(room.Id, userId, ChatMemberRole.Member, cancellationToken);
        await CreateSystemMessageAsync(room.Id, $"{user.FullName} takıma katıldı.", cancellationToken);
    }

    public async Task RemoveUserFromTeamChatAsync(Guid teamId, Guid userId, CancellationToken cancellationToken = default)
    {
        var room = await _chatRooms.Query().FirstOrDefaultAsync(x => x.TeamId == teamId, cancellationToken)
            ?? throw new NotFoundException("Takim sohbet odasi bulunamadi.");
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        await MarkMemberLeftAsync(room.Id, userId, cancellationToken);
        await CreateSystemMessageAsync(room.Id, $"{user.FullName} takımdan ayrıldı.", cancellationToken);
    }

    public async Task CreateSystemMessageAsync(Guid chatRoomId, string text, CancellationToken cancellationToken = default)
    {
        var room = await _chatRooms.GetByIdAsync(chatRoomId, cancellationToken) ?? throw new NotFoundException("Sohbet odasi bulunamadi.");
        var message = new ChatMessage
        {
            ChatRoomId = chatRoomId,
            SenderUserId = null,
            Type = ChatMessageType.System,
            Text = text,
            CreatedAt = _dateTimeProvider.UtcNow
        };

        await _chatMessages.AddAsync(message, cancellationToken);
        room.LastMessageText = text;
        room.LastMessageAt = message.CreatedAt;
        _chatRooms.Update(room);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    private async Task EnsureApprovedEventChatMembershipsAsync(Guid userId, CancellationToken cancellationToken)
    {
        var events = await _events.Query()
            .AsNoTracking()
            .Include(x => x.Participants)
            .Where(x =>
                x.Status != EventStatus.Cancelled &&
                x.Status != EventStatus.Completed &&
                (x.OrganizerUserId == userId ||
                 x.Participants.Any(p => p.UserId == userId && p.Status == EventParticipantStatus.Approved)))
            .Select(x => new { x.Id, x.Title, x.OrganizerUserId })
            .ToListAsync(cancellationToken);

        foreach (var evt in events)
        {
            var room = await _chatRooms.Query()
                .Include(x => x.Members)
                .FirstOrDefaultAsync(x => x.EventId == evt.Id, cancellationToken);

            if (room is null)
            {
                await CreateEventChatRoomAsync(evt.Id, evt.OrganizerUserId, evt.Title, cancellationToken);
                room = await _chatRooms.Query()
                    .Include(x => x.Members)
                    .FirstAsync(x => x.EventId == evt.Id, cancellationToken);
            }

            if (room.Members.All(x => x.UserId != userId || x.LeftAt != null))
            {
                await AddOrReactivateMemberAsync(
                    room.Id,
                    userId,
                    evt.OrganizerUserId == userId ? ChatMemberRole.Owner : ChatMemberRole.Member,
                    cancellationToken);
            }
        }
    }

    private async Task AddOrReactivateMemberAsync(Guid chatRoomId, Guid userId, ChatMemberRole role, CancellationToken cancellationToken)
    {
        var member = await _chatMembers.Query()
            .FirstOrDefaultAsync(x => x.ChatRoomId == chatRoomId && x.UserId == userId, cancellationToken);

        if (member is null)
        {
            await _chatMembers.AddAsync(new ChatMember
            {
                ChatRoomId = chatRoomId,
                UserId = userId,
                Role = role,
                JoinedAt = _dateTimeProvider.UtcNow,
                CanSendMessage = true,
                IsMuted = false
            }, cancellationToken);
        }
        else
        {
            member.LeftAt = null;
            member.CanSendMessage = true;
            member.IsMuted = false;
            if (member.Role == ChatMemberRole.Member)
            {
                member.Role = role;
            }
            _chatMembers.Update(member);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    private async Task MarkMemberLeftAsync(Guid chatRoomId, Guid userId, CancellationToken cancellationToken)
    {
        var member = await _chatMembers.Query()
            .FirstOrDefaultAsync(x => x.ChatRoomId == chatRoomId && x.UserId == userId, cancellationToken);
        if (member is null)
        {
            return;
        }

        member.LeftAt = _dateTimeProvider.UtcNow;
        member.CanSendMessage = false;
        member.IsMuted = true;
        _chatMembers.Update(member);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }
}
