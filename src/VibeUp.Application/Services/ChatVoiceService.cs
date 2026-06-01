using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public sealed class ChatVoiceService : ServiceBase, IChatVoiceService
{
    private readonly IRepository<ChatRoom> _chatRooms;
    private readonly IRepository<ChatMember> _chatMembers;
    private readonly IRepository<ChatVoiceSession> _voiceSessions;
    private readonly IRepository<ChatVoiceParticipant> _voiceParticipants;
    private readonly IRepository<Event> _events;
    private readonly IRepository<EventParticipant> _eventParticipants;
    private readonly IRepository<User> _users;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IEntitlementService _entitlementService;
    private readonly ILiveKitTokenService _liveKitTokenService;
    private readonly IChatAutomationService _chatAutomationService;
    private readonly IChatRealtimeNotifier _chatRealtimeNotifier;

    public ChatVoiceService(
        IRepository<ChatRoom> chatRooms,
        IRepository<ChatMember> chatMembers,
        IRepository<ChatVoiceSession> voiceSessions,
        IRepository<ChatVoiceParticipant> voiceParticipants,
        IRepository<Event> events,
        IRepository<EventParticipant> eventParticipants,
        IRepository<User> users,
        IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService,
        IDateTimeProvider dateTimeProvider,
        IEntitlementService entitlementService,
        ILiveKitTokenService liveKitTokenService,
        IChatAutomationService chatAutomationService,
        IChatRealtimeNotifier chatRealtimeNotifier)
    {
        _chatRooms = chatRooms;
        _chatMembers = chatMembers;
        _voiceSessions = voiceSessions;
        _voiceParticipants = voiceParticipants;
        _events = events;
        _eventParticipants = eventParticipants;
        _users = users;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
        _entitlementService = entitlementService;
        _liveKitTokenService = liveKitTokenService;
        _chatAutomationService = chatAutomationService;
        _chatRealtimeNotifier = chatRealtimeNotifier;
    }

    public async Task<ApiResponse<ChatVoiceStatusResponse>> GetVoiceStatusAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var context = await LoadMotorRideChatContextAsync(chatRoomId, userId, cancellationToken);
        var status = await BuildStatusAsync(context, userId, cancellationToken);
        return ApiResponse<ChatVoiceStatusResponse>.Ok(status, "Sesli sohbet durumu getirildi");
    }

    public async Task<ApiResponse<ChatVoiceStatusResponse>> StartVoiceSessionAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var context = await LoadMotorRideChatContextAsync(chatRoomId, userId, cancellationToken);

        if (!context.IsMotorRideChat)
        {
            throw new ForbiddenException("Sesli sohbet yalnizca motor surusu etkinlik sohbetlerinde kullanilabilir.");
        }

        await _entitlementService.EnsureCanCreateMapRouteEventAsync(userId, cancellationToken);
        await EnsureActiveChatMemberAsync(chatRoomId, userId, cancellationToken);
        await EnsureApprovedMotorRideParticipantAsync(context.Event!.Id, userId, context.Event.OrganizerUserId, cancellationToken);

        var activeSession = await GetActiveSessionAsync(chatRoomId, cancellationToken);
        if (activeSession is not null)
        {
            var existingStatus = await BuildStatusAsync(context, userId, cancellationToken);
            return ApiResponse<ChatVoiceStatusResponse>.Ok(existingStatus, "Aktif sesli sohbet zaten var");
        }

        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        var session = new ChatVoiceSession
        {
            ChatRoomId = chatRoomId,
            StartedByUserId = userId,
            StartedAt = _dateTimeProvider.UtcNow,
            IsActive = true,
            MaxParticipants = context.Event.MaxParticipants
        };

        await _voiceSessions.AddAsync(session, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        await _chatAutomationService.CreateSystemMessageAsync(
            chatRoomId,
            $"{user.FullName} sesli sohbeti baslatti.",
            cancellationToken);

        var status = await BuildStatusAsync(context, userId, cancellationToken, session);
        await _chatRealtimeNotifier.PublishVoiceSessionChangedAsync(chatRoomId, status, cancellationToken);
        return ApiResponse<ChatVoiceStatusResponse>.Ok(status, "Sesli sohbet baslatildi");
    }

    public async Task<ApiResponse<ChatVoiceJoinResponse>> JoinVoiceSessionAsync(
        Guid chatRoomId,
        bool enableMic,
        CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var context = await LoadMotorRideChatContextAsync(chatRoomId, userId, cancellationToken);

        if (!context.IsMotorRideChat)
        {
            throw new ForbiddenException("Sesli sohbet yalnizca motor surusu etkinlik sohbetlerinde kullanilabilir.");
        }

        await EnsureActiveChatMemberAsync(chatRoomId, userId, cancellationToken);
        await EnsureApprovedMotorRideParticipantAsync(context.Event!.Id, userId, context.Event.OrganizerUserId, cancellationToken);

        var session = await GetActiveSessionAsync(chatRoomId, cancellationToken)
            ?? throw new ValidationException(new[] { "Aktif sesli sohbet bulunamadi." });

        var activeCount = await CountActiveParticipantsAsync(session.Id, cancellationToken);
        var existingParticipant = await _voiceParticipants.Query()
            .FirstOrDefaultAsync(x => x.ChatVoiceSessionId == session.Id && x.UserId == userId && x.LeftAt == null, cancellationToken);

        if (existingParticipant is null && activeCount >= session.MaxParticipants)
        {
            throw new ValidationException(new[] { "Sesli sohbet kapasitesi dolu." });
        }

        if (existingParticipant is null)
        {
            await _voiceParticipants.AddAsync(new ChatVoiceParticipant
            {
                ChatVoiceSessionId = session.Id,
                UserId = userId,
                JoinedAt = _dateTimeProvider.UtcNow
            }, cancellationToken);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
        }

        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        var roomName = BuildLiveKitRoomName(chatRoomId);
        string token;
        try
        {
            // Token always allows publish so users can switch between listen/speak without rejoining.
            token = _liveKitTokenService.GenerateToken(userId.ToString(), user.FullName, roomName, canPublish: true, TimeSpan.FromHours(6));
        }
        catch (InvalidOperationException ex)
        {
            throw new ValidationException(new[] { ex.Message });
        }
        var status = await BuildStatusAsync(context, userId, cancellationToken, session);
        await _chatRealtimeNotifier.PublishVoiceSessionChangedAsync(chatRoomId, status, cancellationToken);

        return ApiResponse<ChatVoiceJoinResponse>.Ok(new ChatVoiceJoinResponse
        {
            Token = token,
            ServerUrl = _liveKitTokenService.GetServerUrl(),
            LiveKitRoomName = roomName,
            CanPublish = true,
            Status = status
        }, "Sesli sohbete katilim hazir");
    }

    public async Task<ApiResponse<ChatVoiceStatusResponse>> LeaveVoiceSessionAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var context = await LoadMotorRideChatContextAsync(chatRoomId, userId, cancellationToken);
        var session = await GetActiveSessionAsync(chatRoomId, cancellationToken);

        if (session is not null)
        {
            var participant = await _voiceParticipants.Query()
                .FirstOrDefaultAsync(x => x.ChatVoiceSessionId == session.Id && x.UserId == userId && x.LeftAt == null, cancellationToken);

            if (participant is not null)
            {
                participant.LeftAt = _dateTimeProvider.UtcNow;
                _voiceParticipants.Update(participant);
                await _unitOfWork.SaveChangesAsync(cancellationToken);
            }
        }

        var status = await BuildStatusAsync(context, userId, cancellationToken, session);
        if (session is not null)
        {
            await _chatRealtimeNotifier.PublishVoiceSessionChangedAsync(chatRoomId, status, cancellationToken);
        }

        return ApiResponse<ChatVoiceStatusResponse>.Ok(status, "Sesli sohbet durumu getirildi");
    }

    public async Task<ApiResponse<ChatVoiceStatusResponse>> EndVoiceSessionAsync(Guid chatRoomId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var context = await LoadMotorRideChatContextAsync(chatRoomId, userId, cancellationToken);
        var session = await GetActiveSessionAsync(chatRoomId, cancellationToken)
            ?? throw new ValidationException(new[] { "Aktif sesli sohbet bulunamadi." });

        var canEnd = session.StartedByUserId == userId || context.Event!.OrganizerUserId == userId;
        if (!canEnd)
        {
            throw new ForbiddenException("Sesli sohbeti yalnizca baslatan veya organizator sonlandirabilir.");
        }

        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        session.IsActive = false;
        session.EndedAt = _dateTimeProvider.UtcNow;
        _voiceSessions.Update(session);

        var activeParticipants = await _voiceParticipants.Query()
            .Where(x => x.ChatVoiceSessionId == session.Id && x.LeftAt == null)
            .ToListAsync(cancellationToken);

        foreach (var participant in activeParticipants)
        {
            participant.LeftAt = _dateTimeProvider.UtcNow;
            _voiceParticipants.Update(participant);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _chatAutomationService.CreateSystemMessageAsync(chatRoomId, $"{user.FullName} sesli sohbeti sonlandirdi.", cancellationToken);

        var status = await BuildStatusAsync(context, userId, cancellationToken);
        await _chatRealtimeNotifier.PublishVoiceSessionChangedAsync(chatRoomId, status, cancellationToken);
        return ApiResponse<ChatVoiceStatusResponse>.Ok(status, "Sesli sohbet durumu getirildi");
    }

    private async Task<ChatVoiceStatusResponse> BuildStatusAsync(
        MotorRideChatContext context,
        Guid userId,
        CancellationToken cancellationToken,
        ChatVoiceSession? sessionOverride = null)
    {
        var session = sessionOverride ?? await GetActiveSessionAsync(context.Room.Id, cancellationToken);
        var canStart = context.IsMotorRideChat &&
                         session is null &&
                         await _entitlementService.CanCreateMapRouteEventAsync(userId, cancellationToken);
        var isActiveMember = await IsActiveChatMemberAsync(context.Room.Id, userId, cancellationToken);
        var isApprovedParticipant = context.Event is not null &&
            await IsApprovedMotorRideParticipantAsync(context.Event.Id, userId, context.Event.OrganizerUserId, cancellationToken);
        var canJoin = context.IsMotorRideChat && session is not null && isActiveMember && isApprovedParticipant;
        var activeCount = session is null ? 0 : await CountActiveParticipantsAsync(session.Id, cancellationToken);
        var isInVoice = session is not null && await _voiceParticipants.Query()
            .AnyAsync(x => x.ChatVoiceSessionId == session.Id && x.UserId == userId && x.LeftAt == null, cancellationToken);
        var startedByName = session is null
            ? null
            : await _users.Query().AsNoTracking().Where(x => x.Id == session.StartedByUserId).Select(x => x.FullName).FirstOrDefaultAsync(cancellationToken);

        return new ChatVoiceStatusResponse
        {
            IsMotorRideChat = context.IsMotorRideChat,
            CanStart = canStart,
            CanJoin = canJoin,
            CanEnd = session is not null && (session.StartedByUserId == userId || context.Event?.OrganizerUserId == userId),
            IsActive = session is not null,
            IsCurrentUserInVoice = isInVoice,
            ActiveParticipantCount = activeCount,
            MaxParticipants = session?.MaxParticipants ?? context.Event?.MaxParticipants ?? 0,
            ServerUrl = context.IsMotorRideChat ? _liveKitTokenService.GetServerUrl() : null,
            LiveKitRoomName = context.IsMotorRideChat ? BuildLiveKitRoomName(context.Room.Id) : null,
            SessionId = session?.Id,
            StartedByUserId = session?.StartedByUserId,
            StartedByName = startedByName,
            StartedAt = session?.StartedAt
        };
    }

    private async Task<MotorRideChatContext> LoadMotorRideChatContextAsync(Guid chatRoomId, Guid userId, CancellationToken cancellationToken)
    {
        var room = await _chatRooms.Query()
            .AsNoTracking()
            .Include(x => x.Event)
            .FirstOrDefaultAsync(x => x.Id == chatRoomId, cancellationToken)
            ?? throw new NotFoundException("Sohbet odasi bulunamadi.");

        await EnsureActiveChatMemberAsync(chatRoomId, userId, cancellationToken);

        Event? evt = null;
        if (room.EventId.HasValue)
        {
            evt = await _events.Query()
                .AsNoTracking()
                .Include(x => x.MotorRideDetail)
                .FirstOrDefaultAsync(x => x.Id == room.EventId.Value, cancellationToken);
        }

        return new MotorRideChatContext(room, evt?.MotorRideDetail is not null ? evt : null);
    }

    private async Task EnsureActiveChatMemberAsync(Guid chatRoomId, Guid userId, CancellationToken cancellationToken)
    {
        if (!await IsActiveChatMemberAsync(chatRoomId, userId, cancellationToken))
        {
            throw new ForbiddenException("Bu sohbete erisiminiz yok.");
        }
    }

    private Task<bool> IsActiveChatMemberAsync(Guid chatRoomId, Guid userId, CancellationToken cancellationToken)
        => _chatMembers.Query().AsNoTracking()
            .AnyAsync(x => x.ChatRoomId == chatRoomId && x.UserId == userId && x.LeftAt == null, cancellationToken);

    private async Task EnsureApprovedMotorRideParticipantAsync(Guid eventId, Guid userId, Guid organizerUserId, CancellationToken cancellationToken)
    {
        if (!await IsApprovedMotorRideParticipantAsync(eventId, userId, organizerUserId, cancellationToken))
        {
            throw new ForbiddenException("Sesli sohbete yalnizca onayli motor surusu katilimcilari katilabilir.");
        }
    }

    private Task<bool> IsApprovedMotorRideParticipantAsync(Guid eventId, Guid userId, Guid organizerUserId, CancellationToken cancellationToken)
    {
        if (userId == organizerUserId)
        {
            return Task.FromResult(true);
        }

        return _eventParticipants.Query().AsNoTracking()
            .AnyAsync(x => x.EventId == eventId && x.UserId == userId && x.Status == EventParticipantStatus.Approved, cancellationToken);
    }

    private async Task<ChatVoiceSession?> GetActiveSessionAsync(Guid chatRoomId, CancellationToken cancellationToken)
        => await _voiceSessions.Query()
            .AsNoTracking()
            .Where(x => x.ChatRoomId == chatRoomId && x.IsActive)
            .OrderByDescending(x => x.StartedAt)
            .FirstOrDefaultAsync(cancellationToken);

    private Task<int> CountActiveParticipantsAsync(Guid sessionId, CancellationToken cancellationToken)
        => _voiceParticipants.Query().AsNoTracking()
            .CountAsync(x => x.ChatVoiceSessionId == sessionId && x.LeftAt == null, cancellationToken);

    private static string BuildLiveKitRoomName(Guid chatRoomId) => $"motor-voice-{chatRoomId}";

    private sealed record MotorRideChatContext(ChatRoom Room, Event? Event)
    {
        public bool IsMotorRideChat => Event?.MotorRideDetail is not null;
    }
}
