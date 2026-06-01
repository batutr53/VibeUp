using System.Text.Json;
using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public sealed class FootActivityService : ServiceBase, IFootActivityService
{
    private const int RouteDeviationMeters = 350;
    private static readonly JsonSerializerOptions JsonOptions = new() { PropertyNamingPolicy = JsonNamingPolicy.CamelCase };

    private readonly IRepository<Event> _events;
    private readonly IRepository<EventParticipant> _participants;
    private readonly IRepository<EventFootActivityDetail> _details;
    private readonly IRepository<EventFootActivityRestStop> _restStops;
    private readonly IRepository<EventFootActivityParticipantProfile> _profiles;
    private readonly IRepository<EventFootActivityLocationPing> _pings;
    private readonly IRepository<EventFootActivityGeofenceEvent> _geofenceEvents;
    private readonly IRepository<UserRideBond> _bonds;
    private readonly IRepository<User> _users;
    private readonly IRepository<ChatRoom> _chatRooms;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IChatAutomationService _chatAutomation;
    private readonly INotificationSender _notificationSender;
    private readonly IGamificationEventHandler _gamification;
    private readonly IBadgeService _badgeService;
    private readonly IFootActivityLiveNotifier _liveNotifier;

    public FootActivityService(
        IRepository<Event> events,
        IRepository<EventParticipant> participants,
        IRepository<EventFootActivityDetail> details,
        IRepository<EventFootActivityRestStop> restStops,
        IRepository<EventFootActivityParticipantProfile> profiles,
        IRepository<EventFootActivityLocationPing> pings,
        IRepository<EventFootActivityGeofenceEvent> geofenceEvents,
        IRepository<UserRideBond> bonds,
        IRepository<User> users,
        IRepository<ChatRoom> chatRooms,
        IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService,
        IDateTimeProvider dateTimeProvider,
        IChatAutomationService chatAutomation,
        INotificationSender notificationSender,
        IGamificationEventHandler gamification,
        IBadgeService badgeService,
        IFootActivityLiveNotifier liveNotifier)
    {
        _events = events;
        _participants = participants;
        _details = details;
        _restStops = restStops;
        _profiles = profiles;
        _pings = pings;
        _geofenceEvents = geofenceEvents;
        _bonds = bonds;
        _users = users;
        _chatRooms = chatRooms;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
        _chatAutomation = chatAutomation;
        _notificationSender = notificationSender;
        _gamification = gamification;
        _badgeService = badgeService;
        _liveNotifier = liveNotifier;
    }

    public async Task CreateDetailAsync(Guid eventId, CreateFootActivityDetailRequest request, CancellationToken cancellationToken = default)
    {
        if (await _details.Query().AnyAsync(x => x.EventId == eventId, cancellationToken))
        {
            throw new BusinessException("Yuruyus/kosu etkinligi detayi zaten mevcut.");
        }

        ValidateDetailRequest(request);

        var detail = new EventFootActivityDetail
        {
            EventId = eventId,
            Mode = Enum.TryParse<FootActivityMode>(request.Mode, true, out var mode) ? mode : FootActivityMode.Walk,
            MaxParticipants = request.MaxParticipants,
            MinGroupSizeToStart = request.MinGroupSizeToStart,
            PaceLevel = request.PaceLevel,
            SafetyBriefingRequired = request.SafetyBriefingRequired,
            RulesMarkdown = request.RulesMarkdown,
            StartLatitude = request.StartLatitude,
            StartLongitude = request.StartLongitude,
            StartLabel = request.StartLabel,
            EndLatitude = request.EndLatitude,
            EndLongitude = request.EndLongitude,
            EndLabel = request.EndLabel,
            RoutePolyline = request.RoutePolyline,
            TotalDistanceKm = request.TotalDistanceKm,
            EstimatedDurationMinutes = request.EstimatedDurationMinutes
        };

        await _details.AddAsync(detail, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        foreach (var stop in request.RestStops.OrderBy(x => x.OrderIndex))
        {
            await _restStops.AddAsync(new EventFootActivityRestStop
            {
                FootActivityDetailId = detail.Id,
                OrderIndex = stop.OrderIndex,
                Name = stop.Name,
                Latitude = stop.Latitude,
                Longitude = stop.Longitude,
                GeofenceRadiusMeters = stop.GeofenceRadiusMeters,
                PlannedArrivalOffsetMinutes = stop.PlannedArrivalOffsetMinutes,
                MinStopDurationMinutes = stop.MinStopDurationMinutes,
                FacilitiesJson = stop.Facilities is null ? null : JsonSerializer.Serialize(stop.Facilities, JsonOptions)
            }, cancellationToken);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<FootActivityDetailResponse> GetDetailAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        var detail = await LoadDetailAsync(eventId, cancellationToken);
        return MapDetail(detail);
    }

    public async Task<FootActivityParticipantProfileResponse> JoinWithProfileAsync(Guid eventId, JoinFootActivityRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.Query().AsNoTracking().Include(x => x.FootActivityDetail).FirstOrDefaultAsync(x => x.Id == eventId, cancellationToken)
            ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (evt.FootActivityDetail is null)
        {
            throw new BusinessException("Bu etkinlik Yuruyus/kosu etkinligi degil.");
        }

        ValidateJoinProfile(evt.FootActivityDetail, request);

        var participant = await GetOrCreateOrganizerParticipantAsync(evt, userId, cancellationToken);
        if (participant is null)
        {
            throw new BusinessException("Once etkinlige katilmaniz gerekiyor.");
        }

        if (await _profiles.Query().AnyAsync(x => x.EventParticipantId == participant.Id, cancellationToken))
        {
            throw new BusinessException("Yuruyus/kosu etkinligi profiliniz zaten kayitli.");
        }

        var profile = new EventFootActivityParticipantProfile
        {
            EventParticipantId = participant.Id,
            FitnessLevel = request.FitnessLevel.Trim(),
            PreferredPace = request.PreferredPace.Trim(),
            EmergencyContact = request.EmergencyContact,
            MedicalNotes = request.MedicalNotes,
            GearConfirmed = request.GearConfirmed,
            BriefingAcknowledged = request.BriefingAcknowledged
        };

        await _profiles.AddAsync(profile, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        return MapProfile(profile, participant, user);
    }

    private async Task<EventParticipant?> GetOrCreateOrganizerParticipantAsync(Event evt, Guid userId, CancellationToken cancellationToken)
    {
        var participant = await _participants.Query()
            .FirstOrDefaultAsync(x => x.EventId == evt.Id && x.UserId == userId && x.Status != EventParticipantStatus.Cancelled, cancellationToken);
        if (participant is not null || evt.OrganizerUserId != userId)
        {
            return participant;
        }

        participant = new EventParticipant
        {
            EventId = evt.Id,
            UserId = userId,
            Status = EventParticipantStatus.Approved,
            JoinedAt = _dateTimeProvider.UtcNow,
            ApprovedAt = _dateTimeProvider.UtcNow
        };
        await _participants.AddAsync(participant, cancellationToken);
        return participant;
    }

    public async Task StartBriefingAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        var (detail, evt) = await RequireOrganizerDetailAsync(eventId, cancellationToken);
        if (detail.SessionStatus is not FootActivitySessionStatus.Scheduled)
        {
            throw new BusinessException("Etkinlik bu durumda baslatilamaz.");
        }

        detail.SessionStatus = FootActivitySessionStatus.Briefing;
        _details.Update(detail);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await PostEventChatAsync(eventId, "Etkinlik brifingi basladi. Guvenlik kurallarini okuyup onaylayin.", cancellationToken);
    }

    public async Task StartActivityAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        var (detail, evt) = await RequireOrganizerDetailAsync(eventId, cancellationToken);
        var approvedCount = await CountApprovedRidersAsync(eventId, cancellationToken);
        if (approvedCount < detail.MinGroupSizeToStart)
        {
            throw new BusinessException($"Etkinlik icin en az {detail.MinGroupSizeToStart} onayli katilimci gerekli.");
        }

        detail.SessionStatus = FootActivitySessionStatus.InProgress;
        detail.SessionStartedAt = _dateTimeProvider.UtcNow;
        _details.Update(detail);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        await PostEventChatAsync(eventId, "Yuruyus/kosu etkinligi basladi. Guvenli Etkinlikler!", cancellationToken);
        await NotifyApprovedRidersAsync(eventId, evt.Title, "Yuruyus/kosu etkinligi basladi", "FootActivityStarted", cancellationToken);
        await _liveNotifier.PublishSessionStatusAsync(eventId, detail.SessionStatus.ToString(), cancellationToken);
    }

    public async Task RecordLocationPingAsync(Guid eventId, FootActivityLocationPingRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var detail = await RequireActiveRideAsync(eventId, cancellationToken);
        var profile = await RequireProfileAsync(eventId, userId, cancellationToken);

        var recordedAt = request.RecordedAt?.ToUniversalTime() ?? _dateTimeProvider.UtcNow;
        await _pings.AddAsync(new EventFootActivityLocationPing
        {
            EventId = eventId,
            UserId = userId,
            Latitude = request.Latitude,
            Longitude = request.Longitude,
            SpeedKmh = request.SpeedKmh,
            AccuracyMeters = request.AccuracyMeters,
            RecordedAt = recordedAt
        }, cancellationToken);

        profile.LastLatitude = request.Latitude;
        profile.LastLongitude = request.Longitude;
        profile.LastLocationAt = recordedAt;
        _profiles.Update(profile);

        await CheckRouteDeviationAsync(eventId, userId, detail, request.Latitude, request.Longitude, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var user = await _users.GetByIdAsync(userId, cancellationToken);
        if (user is not null)
        {
            await _liveNotifier.PublishLocationPingAsync(eventId, new FootActivityLiveParticipantResponse
            {
                UserId = userId,
                FullName = user.FullName,
                AvatarUrl = user.AvatarUrl,
                Latitude = profile.LastLatitude,
                Longitude = profile.LastLongitude,
                LastLocationAt = profile.LastLocationAt,
                CurrentRestStopId = profile.CurrentRestStopId,
                HasReachedEnd = profile.HasReachedEnd,
                FitnessLevel = profile.FitnessLevel
            }, cancellationToken);
        }
    }

    public async Task RecordGeofenceEventAsync(Guid eventId, FootActivityGeofenceEventRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var detail = await RequireActiveRideAsync(eventId, cancellationToken);
        var profile = await RequireProfileAsync(eventId, userId, cancellationToken);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        var occurredAt = request.OccurredAt?.ToUniversalTime() ?? _dateTimeProvider.UtcNow;

        await _geofenceEvents.AddAsync(new EventFootActivityGeofenceEvent
        {
            EventId = eventId,
            UserId = userId,
            RestStopId = request.RestStopId,
            EventType = request.EventType,
            Latitude = request.Latitude,
            Longitude = request.Longitude,
            OccurredAt = occurredAt
        }, cancellationToken);

        switch (request.EventType)
        {
            case "RestStopEnter":
                profile.CurrentRestStopId = request.RestStopId;
                detail.SessionStatus = FootActivitySessionStatus.AtRestStop;
                var stopName = request.RestStopId.HasValue
                    ? await _restStops.Query().AsNoTracking().Where(x => x.Id == request.RestStopId.Value).Select(x => x.Name).FirstOrDefaultAsync(cancellationToken) ?? "Mola bolgesi"
                    : "Mola bolgesi";
                await _notificationSender.SendAsync(userId, "Mola bolgesindesiniz", $"{stopName} mol bolgesine girdiniz.", "FootActivityRestStop", new Dictionary<string, string> { ["eventId"] = eventId.ToString(), ["restStopId"] = request.RestStopId?.ToString() ?? "" }, cancellationToken);
                await PostEventChatAsync(eventId, $"{user.FullName} mola bolgesinde ({stopName}).", cancellationToken);
                break;
            case "RestStopExit":
                profile.CurrentRestStopId = null;
                detail.SessionStatus = FootActivitySessionStatus.InProgress;
                var exitStopName = request.RestStopId.HasValue
                    ? await _restStops.Query().AsNoTracking().Where(x => x.Id == request.RestStopId.Value).Select(x => x.Name).FirstOrDefaultAsync(cancellationToken) ?? "Mola bolgesi"
                    : "Mola bolgesi";
                await _notificationSender.SendAsync(userId, "Mola bolgesinden ayrildiniz", $"{exitStopName} mola bolgesinden ayrildiniz.", "FootActivityRestStop", new Dictionary<string, string> { ["eventId"] = eventId.ToString(), ["restStopId"] = request.RestStopId?.ToString() ?? "" }, cancellationToken);
                break;
            case "EndReached":
                profile.HasReachedEnd = true;
                profile.CurrentRestStopId = null;
                await _notificationSender.SendAsync(userId, "Bitis noktasina ulastiniz", "Tebrikler! Etkinlik rotasini tamamladiniz.", "FootActivityEndReached", new Dictionary<string, string> { ["eventId"] = eventId.ToString() }, cancellationToken);
                await PostEventChatAsync(eventId, $"{user.FullName} bitis noktasina ulasti.", cancellationToken);
                break;
        }

        _profiles.Update(profile);
        _details.Update(detail);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        if (request.EventType == "EndReached")
        {
            await TryCompleteRideAsync(eventId, detail, cancellationToken, forceComplete: false);
        }
    }

    public async Task CompleteActivityAsync(Guid eventId, bool force = false, CancellationToken cancellationToken = default)
    {
        var (detail, _) = await RequireOrganizerDetailAsync(eventId, cancellationToken);
        if (detail.SessionStatus == FootActivitySessionStatus.Completed)
        {
            throw new BusinessException("Etkinlik zaten tamamlandi.");
        }

        if (detail.SessionStatus is not (FootActivitySessionStatus.InProgress or FootActivitySessionStatus.AtRestStop))
        {
            throw new BusinessException("Etkinlik henuz baslamadi.");
        }

        var approved = await LoadApprovedProfilesAsync(eventId, cancellationToken);
        if (approved.Count == 0)
        {
            throw new BusinessException("Onayli motor katilimcisu bulunamadi.");
        }

        if (!force && approved.Any(x => !x.profile.HasReachedEnd))
        {
            throw new BusinessException("Tum onayli katilimciler bitis noktasina ulasmadan Etkinlik tamamlanamaz.");
        }

        await TryCompleteRideAsync(eventId, detail, cancellationToken, forceComplete: force);
    }

    public async Task<FootActivityLiveStatusResponse> GetLiveStatusAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        var detail = await LoadDetailAsync(eventId, cancellationToken);
        var approvedProfiles = await LoadApprovedProfilesAsync(eventId, cancellationToken);
        var restStopNames = detail.RestStops.ToDictionary(x => x.Id, x => x.Name);

        return new FootActivityLiveStatusResponse
        {
            EventId = eventId,
            SessionStatus = detail.SessionStatus.ToString(),
            SessionStartedAt = detail.SessionStartedAt,
            ApprovedParticipantCount = approvedProfiles.Count,
            AtRestStopCount = approvedProfiles.Count(x => x.profile.CurrentRestStopId.HasValue),
            CompletedCount = approvedProfiles.Count(x => x.profile.HasReachedEnd),
            Detail = MapDetail(detail),
            Participants = approvedProfiles.Select(x => new FootActivityLiveParticipantResponse
            {
                UserId = x.user.Id,
                FullName = x.user.FullName,
                AvatarUrl = x.user.AvatarUrl,
                Latitude = x.profile.LastLatitude,
                Longitude = x.profile.LastLongitude,
                LastLocationAt = x.profile.LastLocationAt,
                CurrentRestStopId = x.profile.CurrentRestStopId,
                CurrentRestStopName = x.profile.CurrentRestStopId.HasValue && restStopNames.TryGetValue(x.profile.CurrentRestStopId.Value, out var name) ? name : null,
                HasReachedEnd = x.profile.HasReachedEnd,
                FitnessLevel = x.profile.FitnessLevel
            }).ToList()
        };
    }

    public async Task CancelActivityAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        var (detail, evt) = await RequireOrganizerDetailAsync(eventId, cancellationToken);
        if (detail.SessionStatus == FootActivitySessionStatus.Completed)
        {
            throw new BusinessException("Tamamlanan Etkinlik iptal edilemez.");
        }

        if (detail.SessionStatus == FootActivitySessionStatus.Cancelled)
        {
            return;
        }

        detail.SessionStatus = FootActivitySessionStatus.Cancelled;
        _details.Update(detail);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        await NotifyApprovedRidersAsync(eventId, evt.Title, "Yuruyus/kosu etkinligi iptal edildi", "FootActivityCancelled", cancellationToken);
        await PostEventChatAsync(eventId, "Yuruyus/kosu etkinligi organizator/admin tarafindan iptal edildi.", cancellationToken);
    }

    public async Task<IReadOnlyCollection<FootActivityParticipantProfileResponse>> GetParticipantProfilesAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        _ = await LoadDetailAsync(eventId, cancellationToken);
        var profiles = await _profiles.Query().AsNoTracking()
            .Include(x => x.EventParticipant)
            .ThenInclude(x => x.User)
            .Where(x => x.EventParticipant.EventId == eventId)
            .OrderBy(x => x.EventParticipant.JoinedAt)
            .ToListAsync(cancellationToken);

        return profiles
            .Select(x => MapProfile(x, x.EventParticipant, x.EventParticipant.User))
            .ToList();
    }

    public async Task<IReadOnlyCollection<FootActivityLocationPingResponse>> GetLocationPingsAsync(Guid eventId, Guid? userId = null, int limit = 500, CancellationToken cancellationToken = default)
    {
        _ = await LoadDetailAsync(eventId, cancellationToken);
        var cappedLimit = Math.Clamp(limit, 1, 2000);
        var query = _pings.Query().AsNoTracking()
            .Where(x => x.EventId == eventId);
        if (userId.HasValue)
        {
            query = query.Where(x => x.UserId == userId.Value);
        }

        var pings = await query.OrderByDescending(x => x.RecordedAt).Take(cappedLimit).ToListAsync(cancellationToken);
        var userIds = pings.Select(x => x.UserId).Distinct().ToList();
        var users = userIds.Count == 0
            ? new Dictionary<Guid, User>()
            : await _users.Query().AsNoTracking().Where(x => userIds.Contains(x.Id)).ToDictionaryAsync(x => x.Id, cancellationToken);

        return pings.Select(x =>
        {
            users.TryGetValue(x.UserId, out var user);
            return new FootActivityLocationPingResponse
            {
                Id = x.Id,
                UserId = x.UserId,
                FullName = user?.FullName ?? "katilimci",
                Latitude = x.Latitude,
                Longitude = x.Longitude,
                SpeedKmh = x.SpeedKmh,
                AccuracyMeters = x.AccuracyMeters,
                RecordedAt = x.RecordedAt
            };
        }).ToList();
    }

    public async Task<IReadOnlyCollection<FootActivityGeofenceEventResponse>> GetGeofenceEventsAsync(Guid eventId, Guid? userId = null, CancellationToken cancellationToken = default)
    {
        var detail = await LoadDetailAsync(eventId, cancellationToken);
        var restStopNames = detail.RestStops.ToDictionary(x => x.Id, x => x.Name);
        var query = _geofenceEvents.Query().AsNoTracking()
            .Where(x => x.EventId == eventId);
        if (userId.HasValue)
        {
            query = query.Where(x => x.UserId == userId.Value);
        }

        var events = await query.OrderByDescending(x => x.OccurredAt).Take(500).ToListAsync(cancellationToken);
        var userIds = events.Select(x => x.UserId).Distinct().ToList();
        var users = userIds.Count == 0
            ? new Dictionary<Guid, User>()
            : await _users.Query().AsNoTracking().Where(x => userIds.Contains(x.Id)).ToDictionaryAsync(x => x.Id, cancellationToken);

        return events.Select(x =>
        {
            users.TryGetValue(x.UserId, out var user);
            return new FootActivityGeofenceEventResponse
            {
                Id = x.Id,
                UserId = x.UserId,
                FullName = user?.FullName ?? "katilimci",
                RestStopId = x.RestStopId,
                RestStopName = x.RestStopId.HasValue && restStopNames.TryGetValue(x.RestStopId.Value, out var stopName) ? stopName : null,
                EventType = x.EventType,
                Latitude = x.Latitude,
                Longitude = x.Longitude,
                OccurredAt = x.OccurredAt
            };
        }).ToList();
    }

    public async Task<FootActivityCompletionSummaryResponse> GetCompletionSummaryAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == eventId, cancellationToken)
            ?? throw new NotFoundException("Etkinlik bulunamadi.");
        var detail = await LoadDetailAsync(eventId, cancellationToken);
        if (detail.SessionStatus != FootActivitySessionStatus.Completed)
        {
            throw new BusinessException("Etkinlik henuz tamamlanmadi.");
        }

        var profile = await RequireProfileAsync(eventId, userId, cancellationToken);
        if (!profile.HasReachedEnd)
        {
            throw new BusinessException("Bitis noktasina ulasmadan ozet alinamaz.");
        }

        var bonds = await _bonds.Query().AsNoTracking()
            .Where(x => x.EventId == eventId && (x.UserAId == userId || x.UserBId == userId))
            .ToListAsync(cancellationToken);

        var partnerIds = bonds.Select(x => x.UserAId == userId ? x.UserBId : x.UserAId).Distinct().ToList();
        var partners = partnerIds.Count == 0
            ? new Dictionary<Guid, User>()
            : await _users.Query().AsNoTracking().Where(x => partnerIds.Contains(x.Id)).ToDictionaryAsync(x => x.Id, cancellationToken);

        var durationMinutes = detail.SessionStartedAt.HasValue && detail.SessionCompletedAt.HasValue
            ? (int)Math.Max(1, (detail.SessionCompletedAt.Value - detail.SessionStartedAt.Value).TotalMinutes)
            : detail.EstimatedDurationMinutes;

        return new FootActivityCompletionSummaryResponse
        {
            EventId = eventId,
            EventTitle = evt.Title,
            Mode = detail.Mode.ToString(),
            TotalDistanceKm = detail.TotalDistanceKm,
            DurationMinutes = durationMinutes,
            EarnedBadgeCodes = await GetRecentFootBadgesAsync(userId, cancellationToken),
            NewBonds = bonds.Select(b =>
            {
                var partnerId = b.UserAId == userId ? b.UserBId : b.UserAId;
                partners.TryGetValue(partnerId, out var partner);
                return new UserRideBondResponse
                {
                    Id = b.Id,
                    EventId = b.EventId,
                    PartnerUserId = partnerId,
                    PartnerFullName = partner?.FullName ?? "katilimci",
                    PartnerAvatarUrl = partner?.AvatarUrl,
                    BondScore = b.BondScore,
                    CompletedAt = b.CompletedAt
                };
            }).ToList(),
            TotalXpEarned = 80
        };
    }

    public FootActivityDetailResponse? TryMapDetail(Event evt)
        => evt.FootActivityDetail is null ? null : MapDetail(evt.FootActivityDetail);

    private async Task TryCompleteRideAsync(Guid eventId, EventFootActivityDetail detail, CancellationToken cancellationToken, bool forceComplete = false)
    {
        var approved = await LoadApprovedProfilesAsync(eventId, cancellationToken);
        if (approved.Count == 0)
        {
            return;
        }

        if (!forceComplete && approved.Any(x => !x.profile.HasReachedEnd))
        {
            return;
        }

        detail.SessionStatus = FootActivitySessionStatus.Completed;
        detail.SessionCompletedAt = _dateTimeProvider.UtcNow;
        _details.Update(detail);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        await CreateBondsAsync(eventId, approved, cancellationToken);
        foreach (var entry in approved)
        {
            await _gamification.OnFootActivityCompletedAsync(entry.user.Id, eventId, detail.TotalDistanceKm, detail.Mode, cancellationToken);
        }

        await PostEventChatAsync(eventId, "Yuruyus/kosu etkinligi tamamlandi! Yeni rozetler ve birlikler profilinize eklendi.", cancellationToken);
        await NotifyApprovedRidersAsync(eventId, (await _events.GetByIdAsync(eventId, cancellationToken))?.Title ?? "Yuruyus/kosu etkinligi", "Etkinlik tamamlandi", "FootActivityCompleted", cancellationToken);
    }

    private async Task CreateBondsAsync(Guid eventId, IReadOnlyList<(EventFootActivityParticipantProfile profile, EventParticipant participant, User user)> approved, CancellationToken cancellationToken)
    {
        var restEvents = await _geofenceEvents.Query().AsNoTracking()
            .Where(x => x.EventId == eventId && x.EventType == "RestStopEnter")
            .ToListAsync(cancellationToken);

        for (var i = 0; i < approved.Count; i++)
        {
            for (var j = i + 1; j < approved.Count; j++)
            {
                var a = approved[i].user.Id;
                var b = approved[j].user.Id;
                var userAId = a.CompareTo(b) < 0 ? a : b;
                var userBId = a.CompareTo(b) < 0 ? b : a;
                if (await _bonds.Query().AnyAsync(x => x.EventId == eventId && x.UserAId == userAId && x.UserBId == userBId, cancellationToken))
                {
                    continue;
                }

                var sharedRestStops = restEvents
                    .Where(x => (x.UserId == a || x.UserId == b) && x.RestStopId.HasValue)
                    .GroupBy(x => x.RestStopId!.Value)
                    .Count(g => g.Any(x => x.UserId == a) && g.Any(x => x.UserId == b));

                var bondScore = 30 + sharedRestStops * 20;
                await _bonds.AddAsync(new UserRideBond
                {
                    EventId = eventId,
                    UserAId = userAId,
                    UserBId = userBId,
                    BondScore = Math.Min(100, bondScore),
                    CompletedAt = _dateTimeProvider.UtcNow
                }, cancellationToken);
            }
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    private async Task CheckRouteDeviationAsync(Guid eventId, Guid userId, EventFootActivityDetail detail, decimal lat, decimal lng, CancellationToken cancellationToken)
    {
        var onRoute = !string.IsNullOrWhiteSpace(detail.RoutePolyline)
            ? GooglePolylineHelper.MinDistanceToPolylineMeters(lat, lng, detail.RoutePolyline) < RouteDeviationMeters
            : IsNearStraightRoute(lat, lng, detail);

        if (onRoute)
        {
            return;
        }

        var recent = await _geofenceEvents.Query().AsNoTracking()
            .Where(x => x.EventId == eventId && x.UserId == userId && x.EventType == "RouteDeviation")
            .OrderByDescending(x => x.OccurredAt)
            .FirstOrDefaultAsync(cancellationToken);
        if (recent is not null && recent.OccurredAt > _dateTimeProvider.UtcNow.AddMinutes(-10))
        {
            return;
        }

        await _geofenceEvents.AddAsync(new EventFootActivityGeofenceEvent
        {
            EventId = eventId,
            UserId = userId,
            EventType = "RouteDeviation",
            Latitude = lat,
            Longitude = lng,
            OccurredAt = _dateTimeProvider.UtcNow
        }, cancellationToken);

        await _notificationSender.SendAsync(userId, "Rota sapmasi", "Ana rotadan uzaklasiyorsunuz. Haritayi kontrol edin.", "FootActivityDeviation", new Dictionary<string, string> { ["eventId"] = eventId.ToString() }, cancellationToken);
    }

    private async Task<List<string>> GetRecentFootBadgesAsync(Guid userId, CancellationToken cancellationToken)
    {
        var badges = await _badgeService.GetUserBadgesAsync(userId, includeUnearned: false, cancellationToken);
        return badges.Where(x => x.Code.StartsWith("Walk", StringComparison.OrdinalIgnoreCase) ||
                                 x.Code.StartsWith("Run", StringComparison.OrdinalIgnoreCase) ||
                                 x.Code.StartsWith("Foot", StringComparison.OrdinalIgnoreCase)).Select(x => x.Code).ToList();
    }

    private async Task NotifyApprovedRidersAsync(Guid eventId, string title, string body, string type, CancellationToken cancellationToken)
    {
        var userIds = await _participants.Query().AsNoTracking()
            .Where(x => x.EventId == eventId && x.Status == EventParticipantStatus.Approved)
            .Select(x => x.UserId)
            .ToListAsync(cancellationToken);
        foreach (var riderId in userIds)
        {
            await _notificationSender.SendAsync(riderId, title, body, type, new Dictionary<string, string> { ["eventId"] = eventId.ToString() }, cancellationToken);
        }
    }

    private async Task PostEventChatAsync(Guid eventId, string message, CancellationToken cancellationToken)
    {
        var room = await _chatRooms.Query().AsNoTracking().FirstOrDefaultAsync(x => x.EventId == eventId, cancellationToken);
        if (room is null)
        {
            return;
        }

        await _chatAutomation.CreateSystemMessageAsync(room.Id, message, cancellationToken);
    }

    private async Task<EventFootActivityDetail> LoadDetailAsync(Guid eventId, CancellationToken cancellationToken)
        => await _details.Query().AsNoTracking().Include(x => x.RestStops.OrderBy(s => s.OrderIndex))
            .FirstOrDefaultAsync(x => x.EventId == eventId, cancellationToken)
            ?? throw new NotFoundException("Yuruyus/kosu etkinligi detayi bulunamadi.");

    private async Task<(EventFootActivityDetail detail, Event evt)> RequireOrganizerDetailAsync(Guid eventId, CancellationToken cancellationToken)
    {
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.Query().FirstOrDefaultAsync(x => x.Id == eventId, cancellationToken)
            ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (evt.OrganizerUserId != userId && !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Bu islem icin organizator yetkisi gerekli.");
        }

        var detail = await _details.Query().Include(x => x.RestStops).FirstOrDefaultAsync(x => x.EventId == eventId, cancellationToken)
            ?? throw new NotFoundException("Yuruyus/kosu etkinligi detayi bulunamadi.");
        return (detail, evt);
    }

    private async Task<EventFootActivityDetail> RequireActiveRideAsync(Guid eventId, CancellationToken cancellationToken)
    {
        var detail = await _details.Query().FirstOrDefaultAsync(x => x.EventId == eventId, cancellationToken)
            ?? throw new NotFoundException("Yuruyus/kosu etkinligi detayi bulunamadi.");
        if (detail.SessionStatus is not (FootActivitySessionStatus.InProgress or FootActivitySessionStatus.AtRestStop))
        {
            throw new BusinessException("Canli Etkinlik aktif degil.");
        }

        return detail;
    }

    private async Task<EventFootActivityParticipantProfile> RequireProfileAsync(Guid eventId, Guid userId, CancellationToken cancellationToken)
    {
        var profile = await _profiles.Query()
            .Include(x => x.EventParticipant)
            .FirstOrDefaultAsync(x => x.EventParticipant.EventId == eventId && x.EventParticipant.UserId == userId && x.EventParticipant.Status == EventParticipantStatus.Approved, cancellationToken);
        return profile ?? throw new BusinessException("Onayli Yuruyus/kosu etkinligi profiliniz bulunamadi.");
    }

    private async Task<int> CountApprovedRidersAsync(Guid eventId, CancellationToken cancellationToken)
        => await _profiles.Query().CountAsync(x => x.EventParticipant.EventId == eventId && x.EventParticipant.Status == EventParticipantStatus.Approved, cancellationToken);

    private async Task<List<(EventFootActivityParticipantProfile profile, EventParticipant participant, User user)>> LoadApprovedProfilesAsync(Guid eventId, CancellationToken cancellationToken)
    {
        var rows = await _profiles.Query().AsNoTracking()
            .Include(x => x.EventParticipant).ThenInclude(x => x.User)
            .Where(x => x.EventParticipant.EventId == eventId && x.EventParticipant.Status == EventParticipantStatus.Approved)
            .ToListAsync(cancellationToken);
        return rows.Select(x => (x, x.EventParticipant, x.EventParticipant.User)).ToList();
    }

    private static void ValidateDetailRequest(CreateFootActivityDetailRequest request)
    {
        if (request.MaxParticipants <= 0)
        {
            throw new BusinessException("Kapasite degerleri gecersiz.");
        }

        if (string.IsNullOrWhiteSpace(request.StartLabel) || string.IsNullOrWhiteSpace(request.EndLabel))
        {
            throw new BusinessException("Baslangic ve bitis noktalari zorunlu.");
        }
    }

    private static void ValidateJoinProfile(EventFootActivityDetail detail, JoinFootActivityRequest request)
    {
        if (!request.GearConfirmed)
        {
            throw new BusinessException("Guvenlik ekipmani onayi zorunlu.");
        }

        if (detail.SafetyBriefingRequired && !request.BriefingAcknowledged)
        {
            throw new BusinessException("Guvenlik brifingi onayi zorunlu.");
        }
    }

    private static FootActivityDetailResponse MapDetail(EventFootActivityDetail detail)
    {
        return new FootActivityDetailResponse
        {
            Id = detail.Id,
            EventId = detail.EventId,
            Mode = detail.Mode.ToString(),
            MaxParticipants = detail.MaxParticipants,
            MinGroupSizeToStart = detail.MinGroupSizeToStart,
            PaceLevel = detail.PaceLevel,
            SafetyBriefingRequired = detail.SafetyBriefingRequired,
            RulesMarkdown = detail.RulesMarkdown,
            StartLatitude = detail.StartLatitude,
            StartLongitude = detail.StartLongitude,
            StartLabel = detail.StartLabel,
            EndLatitude = detail.EndLatitude,
            EndLongitude = detail.EndLongitude,
            EndLabel = detail.EndLabel,
            RoutePolyline = detail.RoutePolyline,
            TotalDistanceKm = detail.TotalDistanceKm,
            EstimatedDurationMinutes = detail.EstimatedDurationMinutes,
            SessionStatus = detail.SessionStatus.ToString(),
            SessionStartedAt = detail.SessionStartedAt,
            SessionCompletedAt = detail.SessionCompletedAt,
            RestStops = detail.RestStops.OrderBy(x => x.OrderIndex).Select(x => new FootActivityRestStopResponse
            {
                Id = x.Id,
                OrderIndex = x.OrderIndex,
                Name = x.Name,
                Latitude = x.Latitude,
                Longitude = x.Longitude,
                GeofenceRadiusMeters = x.GeofenceRadiusMeters,
                PlannedArrivalOffsetMinutes = x.PlannedArrivalOffsetMinutes,
                MinStopDurationMinutes = x.MinStopDurationMinutes,
                Facilities = string.IsNullOrWhiteSpace(x.FacilitiesJson)
                    ? (IReadOnlyCollection<string>)Array.Empty<string>()
                    : (JsonSerializer.Deserialize<List<string>>(x.FacilitiesJson, JsonOptions) ?? new List<string>())
            }).ToList()
        };
    }

    private static FootActivityParticipantProfileResponse MapProfile(EventFootActivityParticipantProfile profile, EventParticipant participant, User user)
        => new()
        {
            Id = profile.Id,
            ParticipantId = participant.Id,
            UserId = user.Id,
            FullName = user.FullName,
            FitnessLevel = profile.FitnessLevel,
            PreferredPace = profile.PreferredPace,
            EmergencyContact = profile.EmergencyContact,
            MedicalNotes = profile.MedicalNotes,
            GearConfirmed = profile.GearConfirmed,
            BriefingAcknowledged = profile.BriefingAcknowledged,
            LastLatitude = profile.LastLatitude,
            LastLongitude = profile.LastLongitude,
            LastLocationAt = profile.LastLocationAt,
            CurrentRestStopId = profile.CurrentRestStopId,
            HasReachedEnd = profile.HasReachedEnd
        };

    private static bool IsNearStraightRoute(decimal lat, decimal lng, EventFootActivityDetail detail)
    {
        var distanceToEnd = HaversineMeters(lat, lng, detail.EndLatitude, detail.EndLongitude);
        var distanceToStart = HaversineMeters(lat, lng, detail.StartLatitude, detail.StartLongitude);
        var routeSpan = HaversineMeters(detail.StartLatitude, detail.StartLongitude, detail.EndLatitude, detail.EndLongitude);
        var midDistance = Math.Abs((distanceToStart + distanceToEnd) - routeSpan);
        return midDistance < RouteDeviationMeters;
    }

    private static double HaversineMeters(decimal lat1, decimal lng1, decimal lat2, decimal lng2)
    {
        const double R = 6371000;
        static double Rad(decimal deg) => (double)deg * Math.PI / 180;
        var dLat = Rad(lat2 - lat1);
        var dLng = Rad(lng2 - lng1);
        var a = Math.Sin(dLat / 2) * Math.Sin(dLat / 2) +
                Math.Cos(Rad(lat1)) * Math.Cos(Rad(lat2)) * Math.Sin(dLng / 2) * Math.Sin(dLng / 2);
        return R * 2 * Math.Atan2(Math.Sqrt(a), Math.Sqrt(1 - a));
    }
}

