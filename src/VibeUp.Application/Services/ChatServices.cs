using VibeUp.Application.Abstractions;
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
    private readonly IRepository<Notification> _notifications;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IChatRealtimeNotifier _chatRealtimeNotifier;
    private readonly IFileStorageService _fileStorageService;
    private readonly INotificationSender _notificationSender;
    private readonly IValidator<SendChatMessageRequest> _sendValidator;
    private readonly IValidator<SendChatAttachmentRequest> _attachmentValidator;
    private readonly IValidator<CreateChatAnnouncementRequest> _announcementValidator;
    private readonly IValidator<UpdateChatMessageRequest> _updateValidator;
    private readonly IValidator<MarkChatAsReadRequest> _readValidator;
    private readonly IValidator<ChatMessagesQuery> _messagesQueryValidator;

    public ChatService(
        IRepository<ChatRoom> chatRooms,
        IRepository<ChatMember> chatMembers,
        IRepository<ChatMessage> chatMessages,
        IRepository<User> users,
        IRepository<Notification> notifications,
        IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService,
        IDateTimeProvider dateTimeProvider,
        IChatRealtimeNotifier chatRealtimeNotifier,
        IFileStorageService fileStorageService,
        INotificationSender notificationSender,
        IValidator<SendChatMessageRequest> sendValidator,
        IValidator<SendChatAttachmentRequest> attachmentValidator,
        IValidator<CreateChatAnnouncementRequest> announcementValidator,
        IValidator<UpdateChatMessageRequest> updateValidator,
        IValidator<MarkChatAsReadRequest> readValidator,
        IValidator<ChatMessagesQuery> messagesQueryValidator)
    {
        _chatRooms = chatRooms;
        _chatMembers = chatMembers;
        _chatMessages = chatMessages;
        _users = users;
        _notifications = notifications;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
        _chatRealtimeNotifier = chatRealtimeNotifier;
        _fileStorageService = fileStorageService;
        _notificationSender = notificationSender;
        _sendValidator = sendValidator;
        _attachmentValidator = attachmentValidator;
        _announcementValidator = announcementValidator;
        _updateValidator = updateValidator;
        _readValidator = readValidator;
        _messagesQueryValidator = messagesQueryValidator;
    }

    public async Task<ApiResponse<IReadOnlyCollection<ChatRoomListItemResponse>>> GetMyChatsAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);

        var query = _chatMembers.Query()
            .AsNoTracking()
            .Include(x => x.ChatRoom)
            .Where(x => x.UserId == userId && x.LeftAt == null && x.ChatRoom.IsActive);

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
                    (m.Type == ChatMessageType.Text || m.Type == ChatMessageType.Announcement || m.Type == ChatMessageType.Image || (x.LastReadMessageId == null && m.Type == ChatMessageType.System)) &&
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
            LastMessageText = x.Member.ChatRoom.LastMessageText,
            LastMessageAt = x.Member.ChatRoom.LastMessageAt,
            UnreadCount = x.UnreadCount,
            IsMuted = x.Member.IsMuted,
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
            Members = room.Members.OrderBy(x => x.JoinedAt).Select(MapMember).ToList()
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

        if (string.IsNullOrWhiteSpace(contentType) || !contentType.StartsWith("image/", StringComparison.OrdinalIgnoreCase))
        {
            throw new BusinessException("Sadece gorsel dosyalar yuklenebilir.");
        }

        var attachmentUrl = await _fileStorageService.SaveAsync(stream, fileName, "chat", cancellationToken)
            ?? throw new BusinessException("Dosya kaydedilemedi.");

        var caption = string.IsNullOrWhiteSpace(request.Text) ? "Gorsel paylasildi." : request.Text.Trim();
        var created = await CreateAndLoadMessageAsync(
            room,
            userId,
            ChatMessageType.Image,
            caption,
            attachmentUrl,
            request.ReplyToMessageId,
            cancellationToken,
            roomLastMessageText: string.IsNullOrWhiteSpace(request.Text) ? "Gorsel paylasildi." : $"Gorsel: {caption}");
        var response = MapMessage(created, userId, new[] { created });

        await NotifyMembersForUserMessageAsync(room, user, created.Type, created.Text, cancellationToken);
        await _chatRealtimeNotifier.PublishMessageAsync(chatRoomId, response, cancellationToken);
        return ApiResponse<ChatMessageResponse>.Ok(response, "Gorsel gonderildi");
    }

    public async Task<ApiResponse<ChatMessageResponse>> CreateAnnouncementAsync(Guid chatRoomId, CreateChatAnnouncementRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_announcementValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var user = await GetActiveUserAsync(userId, cancellationToken);
        var room = await GetRequiredRoomAsync(chatRoomId, cancellationToken);
        await EnsureCanManageRoomAsync(room, userId, cancellationToken);

        if (!room.IsActive)
        {
            throw new BusinessException("Kapali sohbette duyuru paylasilamaz.");
        }

        var created = await CreateAndLoadMessageAsync(
            room,
            userId,
            ChatMessageType.Announcement,
            request.Text.Trim(),
            null,
            null,
            cancellationToken,
            roomLastMessageText: $"Duyuru: {request.Text.Trim()}");
        var response = MapMessage(created, userId, new[] { created });

        if (request.PinToTop)
        {
            await SetPinnedMessageAsync(room, created, userId, cancellationToken);
        }

        await NotifyMembersForUserMessageAsync(room, user, created.Type, created.Text, cancellationToken);
        await _chatRealtimeNotifier.PublishMessageAsync(chatRoomId, response, cancellationToken);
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
        _chatMessages.Update(message);

        var latestMessageId = await _chatMessages.Query()
            .Where(x => x.ChatRoomId == chatRoomId)
            .OrderByDescending(x => x.CreatedAt)
            .Select(x => x.Id)
            .FirstOrDefaultAsync(cancellationToken);

        if (latestMessageId == message.Id)
        {
            room.LastMessageText = message.Text;
            _chatRooms.Update(room);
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
            _chatMessages.Update(message);
        }

        room.PinnedMessageId = null;
        room.PinnedByUserId = null;
        room.PinnedAt = null;
        _chatRooms.Update(room);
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
        _chatMembers.Update(member);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _chatRealtimeNotifier.PublishChatReadAsync(chatRoomId, userId, request.LastReadMessageId, cancellationToken);

        return ApiResponse<object?>.Ok(null, "Sohbet okundu olarak işaretlendi");
    }

    public async Task<ApiResponse<object?>> MuteAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var member = await GetRequiredMemberAsync(chatRoomId, cancellationToken);
        member.IsMuted = true;
        _chatMembers.Update(member);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return ApiResponse<object?>.Ok(null, "Sohbet sessize alindi");
    }

    public async Task<ApiResponse<object?>> UnmuteAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var member = await GetRequiredMemberAsync(chatRoomId, cancellationToken);
        member.IsMuted = false;
        _chatMembers.Update(member);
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
        _chatMessages.Update(message);

        var room = await _chatRooms.Query()
            .FirstOrDefaultAsync(x => x.Id == chatRoomId, cancellationToken);
        var clearedPinnedMessage = room is not null && room.PinnedMessageId == messageId;
        if (clearedPinnedMessage)
        {
            room!.PinnedMessageId = null;
            room.PinnedByUserId = null;
            room.PinnedAt = null;
            _chatRooms.Update(room);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _chatRealtimeNotifier.PublishMessageDeletedAsync(chatRoomId, messageId, message.DeletedAt.Value, cancellationToken);
        if (clearedPinnedMessage)
        {
            await _chatRealtimeNotifier.PublishPinnedMessageChangedAsync(chatRoomId, null, cancellationToken);
        }

        return ApiResponse<object?>.Ok(null, "Mesaj silindi");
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
        string? roomLastMessageText = null)
    {
        var message = new ChatMessage
        {
            ChatRoomId = room.Id,
            SenderUserId = senderUserId,
            Type = type,
            Text = text,
            AttachmentUrl = attachmentUrl,
            ReplyToMessageId = replyToMessageId,
            CreatedAt = _dateTimeProvider.UtcNow
        };

        await _chatMessages.AddAsync(message, cancellationToken);
        room.LastMessageText = roomLastMessageText ?? text;
        room.LastMessageAt = message.CreatedAt;
        _chatRooms.Update(room);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        return await _chatMessages.Query().AsNoTracking()
            .Include(x => x.SenderUser)
            .Include(x => x.ReplyToMessage)
            .FirstAsync(x => x.Id == message.Id, cancellationToken);
    }

    private async Task SetPinnedMessageAsync(ChatRoom room, ChatMessage message, Guid pinnedByUserId, CancellationToken cancellationToken)
    {
        room.PinnedMessageId = message.Id;
        room.PinnedByUserId = pinnedByUserId;
        room.PinnedAt = _dateTimeProvider.UtcNow;
        message.IsPinned = true;

        _chatRooms.Update(room);
        _chatMessages.Update(message);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var response = MapMessage(message, RequireUserId(_currentUserService), new[] { message });
        await _chatRealtimeNotifier.PublishPinnedMessageChangedAsync(room.Id, response, cancellationToken);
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
                Type = "ChatMessage"
            }, cancellationToken);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        foreach (var member in members)
        {
            await _notificationSender.SendAsync(member.UserId, room.Title, $"{sender.FullName}: {preview}", "ChatMessage", cancellationToken);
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

    private static ChatMemberResponse MapMember(ChatMember member) => new()
    {
        Id = member.Id,
        UserId = member.UserId,
        FullName = member.User.FullName,
        AvatarUrl = member.User.AvatarUrl,
        Role = member.Role.ToString(),
        JoinedAt = member.JoinedAt,
        LeftAt = member.LeftAt,
        CanSendMessage = member.CanSendMessage
    };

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
            (m.Type == ChatMessageType.Text || m.Type == ChatMessageType.Announcement || m.Type == ChatMessageType.Image || (member.LastReadMessageId == null && m.Type == ChatMessageType.System)) &&
            m.CreatedAt >= member.JoinedAt &&
            (lastReadCreatedAt == null || m.CreatedAt > lastReadCreatedAt.Value), cancellationToken);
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
        var room = await _chatRooms.Query().FirstOrDefaultAsync(x => x.EventId == eventId, cancellationToken)
            ?? throw new NotFoundException("Etkinlik sohbet odasi bulunamadi.");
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
