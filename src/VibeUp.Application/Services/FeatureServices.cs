using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Common.Models;
using VibeUp.Application.Extensions;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using FluentValidation;
using Mapster;
using Microsoft.EntityFrameworkCore;
using System.Security.Cryptography;
using System.Text.Json;

namespace VibeUp.Application.Services;

public sealed class EventService : ServiceBase, IEventService
{
    private readonly IRepository<Event> _events;
    private readonly IRepository<Category> _categories;
    private readonly IRepository<EventParticipant> _participants;
    private readonly IRepository<EventWaitlistEntry> _waitlistEntries;
    private readonly IRepository<EventInvitation> _invitations;
    private readonly IRepository<EventSportDetail> _sportDetails;
    private readonly IRepository<Notification> _notifications;
    private readonly IRepository<Venue> _venues;
    private readonly IRepository<User> _users;
    private readonly IRepository<UserBlock> _blocks;
    private readonly IRepository<UserFollow> _follows;
    private readonly IRepository<Club> _clubs;
    private readonly IRepository<ClubMember> _clubMembers;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IChatAutomationService _chatAutomationService;
    private readonly INotificationSender _notificationSender;
    private readonly IFileStorageService _fileStorageService;
    private readonly IGamificationEventHandler _gamificationEventHandler;
    private readonly IEntitlementService _entitlementService;
    private readonly IEventBoostService _eventBoostService;
    private readonly IRepository<PremiumPurchase> _premiumPurchases;
    private readonly IValidator<CreateEventRequest> _createValidator;
    private readonly IValidator<UpdateEventRequest> _updateValidator;
    private readonly IMotorRideService _motorRideService;
    private readonly IFootActivityService _footActivityService;

    public EventService(IRepository<Event> events, IRepository<Category> categories, IRepository<EventParticipant> participants, IRepository<EventWaitlistEntry> waitlistEntries, IRepository<EventInvitation> invitations,
        IRepository<EventSportDetail> sportDetails, IRepository<Notification> notifications, IRepository<Venue> venues,
        IRepository<User> users, IRepository<UserBlock> blocks, IRepository<UserFollow> follows, IRepository<Club> clubs, IRepository<ClubMember> clubMembers, IUnitOfWork unitOfWork, ICurrentUserService currentUserService, IDateTimeProvider dateTimeProvider,
        IChatAutomationService chatAutomationService, INotificationSender notificationSender, IFileStorageService fileStorageService,
        IGamificationEventHandler gamificationEventHandler, IEntitlementService entitlementService, IEventBoostService eventBoostService,
        IRepository<PremiumPurchase> premiumPurchases,
        IValidator<CreateEventRequest> createValidator, IValidator<UpdateEventRequest> updateValidator,
        IMotorRideService motorRideService, IFootActivityService footActivityService)
    {
        _events = events;
        _categories = categories;
        _participants = participants;
        _waitlistEntries = waitlistEntries;
        _invitations = invitations;
        _sportDetails = sportDetails;
        _notifications = notifications;
        _venues = venues;
        _users = users;
        _blocks = blocks;
        _follows = follows;
        _clubs = clubs;
        _clubMembers = clubMembers;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
        _chatAutomationService = chatAutomationService;
        _notificationSender = notificationSender;
        _fileStorageService = fileStorageService;
        _gamificationEventHandler = gamificationEventHandler;
        _entitlementService = entitlementService;
        _eventBoostService = eventBoostService;
        _premiumPurchases = premiumPurchases;
        _createValidator = createValidator;
        _updateValidator = updateValidator;
        _motorRideService = motorRideService;
        _footActivityService = footActivityService;
    }

    public async Task<PagedResult<EventListItemResponse>> GetEventsAsync(EventQueryRequest request, CancellationToken cancellationToken = default)
    {
        var userId = _currentUserService.UserId;
        var query = _events.Query()
            .AsNoTracking()
            .Include(x => x.Category)
            .Include(x => x.OrganizerUser)
            .Include(x => x.Participants)
            .Include(x => x.WaitlistEntries)
            .Where(x => x.Status == EventStatus.Published);

        if (userId.HasValue)
        {
            var blockedIds = BlockedUserIds(userId.Value);
            query = query.Where(x => !blockedIds.Contains(x.OrganizerUserId));
        }

        if (request.CategoryId.HasValue) query = query.Where(x => x.CategoryId == request.CategoryId.Value);
        if (!string.IsNullOrWhiteSpace(request.City)) query = query.Where(x => x.City == request.City);
        if (!string.IsNullOrWhiteSpace(request.District)) query = query.Where(x => x.District == request.District);
        if (request.DateFrom.HasValue) query = query.Where(x => x.StartDate >= request.DateFrom.Value);
        if (request.DateTo.HasValue) query = query.Where(x => x.EndDate <= request.DateTo.Value);
        if (request.OnlyAvailable == true) query = query.Where(x => x.CurrentParticipants < x.MaxParticipants);
        if (!string.IsNullOrWhiteSpace(request.Search)) query = query.Where(x => x.Title.Contains(request.Search) || x.Description.Contains(request.Search));
        if (!string.IsNullOrWhiteSpace(request.Level))
        {
            var level = EnumParser.ParseOrThrow<EventLevel>(request.Level, "Level");
            query = query.Where(x => x.Level == level);
        }

        var hasDistanceFilter = request.Latitude.HasValue && request.Longitude.HasValue;
        List<EventListItemResponse> items;
        int totalCount;

        if (hasDistanceFilter)
        {
            var radiusKm = request.RadiusKm.GetValueOrDefault(25m);
            var latitude = request.Latitude!.Value;
            var longitude = request.Longitude!.Value;
            var latitudeDelta = radiusKm / 111m;
            var longitudeDelta = radiusKm / (decimal)(111d * Math.Cos((double)latitude * Math.PI / 180d));

            var candidates = await query
                .Where(x => x.Latitude >= latitude - latitudeDelta && x.Latitude <= latitude + latitudeDelta &&
                            x.Longitude >= longitude - longitudeDelta && x.Longitude <= longitude + longitudeDelta)
                .OrderBy(x => x.StartDate)
                .Take(250)
                .Select(x => new EventListItemResponse
                {
                    Id = x.Id,
                    ClubId = x.ClubId,
                    ClubName = x.Club != null ? x.Club.Name : null,
                    RecurrenceGroupId = x.RecurrenceGroupId,
                    RecurrenceIndex = x.RecurrenceIndex,
                    Title = x.Title,
                    CategoryName = x.Category.Name,
                    CategoryIconName = x.Category.IconName,
                    OrganizerName = x.OrganizerUser.FullName,
                    OrganizerRating = x.OrganizerUser.Rating,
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
                    RemainingParticipantCount = x.MaxParticipants - x.CurrentParticipants,
                    PricePerPerson = x.PricePerPerson,
                    RequiresApproval = x.RequiresApproval,
                    Level = x.Level.ToString(),
                    Status = x.Status.ToString(),
                    IsJoinedByCurrentUser = userId.HasValue && x.Participants.Any(p => p.UserId == userId && p.Status != EventParticipantStatus.Rejected && p.Status != EventParticipantStatus.Cancelled),
                    WaitlistCount = x.WaitlistEntries.Count(w => w.IsActive),
                    IsInWaitlistByCurrentUser = userId.HasValue && x.WaitlistEntries.Any(w => w.UserId == userId && w.IsActive),
                    DistanceKm = CalculateDistanceKm(latitude, longitude, x.Latitude, x.Longitude)
                })
                .ToListAsync(cancellationToken);

            var filtered = candidates
                .Where(x => !x.DistanceKm.HasValue || x.DistanceKm.Value <= radiusKm)
                .ToList();
            filtered = request.SortByDistance == true
                ? filtered.OrderBy(x => x.DistanceKm ?? decimal.MaxValue).ThenBy(x => x.StartDate).ToList()
                : filtered.OrderBy(x => x.StartDate).ToList();

            totalCount = filtered.Count;
            items = filtered.Skip((request.Page - 1) * request.PageSize).Take(request.PageSize).ToList();
        }
        else
        {
            totalCount = await query.CountAsync(cancellationToken);
            items = await query
                .OrderBy(x => x.StartDate)
                .Skip((request.Page - 1) * request.PageSize)
                .Take(request.PageSize)
                .Select(x => new EventListItemResponse
                {
                    Id = x.Id,
                    ClubId = x.ClubId,
                    ClubName = x.Club != null ? x.Club.Name : null,
                    RecurrenceGroupId = x.RecurrenceGroupId,
                    RecurrenceIndex = x.RecurrenceIndex,
                    Title = x.Title,
                    CategoryName = x.Category.Name,
                    CategoryIconName = x.Category.IconName,
                    OrganizerName = x.OrganizerUser.FullName,
                    OrganizerRating = x.OrganizerUser.Rating,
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
                    RemainingParticipantCount = x.MaxParticipants - x.CurrentParticipants,
                    PricePerPerson = x.PricePerPerson,
                    RequiresApproval = x.RequiresApproval,
                    Level = x.Level.ToString(),
                    Status = x.Status.ToString(),
                    IsJoinedByCurrentUser = userId.HasValue && x.Participants.Any(p => p.UserId == userId && p.Status != EventParticipantStatus.Rejected && p.Status != EventParticipantStatus.Cancelled),
                    WaitlistCount = x.WaitlistEntries.Count(w => w.IsActive),
                    IsInWaitlistByCurrentUser = userId.HasValue && x.WaitlistEntries.Any(w => w.UserId == userId && w.IsActive)
                })
                .ToListAsync(cancellationToken);
        }

        await ApplyEventBoostMetadataAsync(items, cancellationToken);
        items = items.OrderByDescending(x => x.IsBoosted).ThenBy(x => x.StartDate).ToList();

        return new PagedResult<EventListItemResponse> { Items = items, Page = request.Page, PageSize = request.PageSize, TotalCount = totalCount };
    }

    public async Task<EventDetailResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var evt = await LoadEventDetailQuery().FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (_currentUserService.UserId.HasValue &&
            await IsBlockedEitherWayAsync(_currentUserService.UserId.Value, evt.OrganizerUserId, cancellationToken))
        {
            throw new NotFoundException("Etkinlik bulunamadi.");
        }
        var response = MapEventDetail(evt);
        response.IsBoosted = await _eventBoostService.IsEventBoostedAsync(id, cancellationToken);
        response.BoostEndsAt = await _eventBoostService.GetEventBoostEndsAtAsync(id, cancellationToken);
        await EnrichInviteContextAsync(evt, response, cancellationToken);
        return response;
    }

    public async Task<EventDetailResponse> CreateAsync(CreateEventRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_createValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);

        await _entitlementService.EnsureCanUseFeatureAsync(userId, PremiumFeatureCodes.EventCreate, cancellationToken);
        await _entitlementService.EnsureUsageAvailableAsync(userId, PremiumFeatureCodes.EventCreateMonthlyLimit, 1, null, cancellationToken);

        var maxParticipantsLimit = await _entitlementService.GetFeatureLimitAsync(userId, PremiumFeatureCodes.EventMaxParticipants, cancellationToken) ?? 20;
        if (request.MaxParticipants > maxParticipantsLimit)
        {
            var paywall = await _entitlementService.GetPaywallInfoAsync(userId, PremiumFeatureCodes.EventMaxParticipants, cancellationToken);
            throw new PremiumException(PremiumErrorCodes.FeatureRequiresPremium, paywall.Title, paywall);
        }

        if (!await _categories.Query().AnyAsync(x => x.Id == request.CategoryId && x.IsActive, cancellationToken))
        {
            throw new BusinessException("Kategori bulunamadi.");
        }
        if (request.ClubId.HasValue)
        {
            var canCreateForClub = await _clubs.Query().AnyAsync(x => x.Id == request.ClubId.Value && x.OwnerUserId == userId, cancellationToken) ||
                await _clubMembers.Query().AnyAsync(x =>
                    x.ClubId == request.ClubId.Value &&
                    x.UserId == userId &&
                    (x.Role == ClubMemberRole.Owner || (x.Role == ClubMemberRole.Moderator && x.CanManageEvents)), cancellationToken);
            if (!canCreateForClub)
            {
                throw new ForbiddenException("Bu kulup icin etkinlik olusturma yetkiniz yok.");
            }
        }
        if (request.RepeatWeeks is < 0 or > 12)
        {
            throw new BusinessException("Tekrar eden etkinlik en fazla 12 hafta icin olusturulabilir.");
        }
        if (request.RepeatWeeks > 0 && (request.MotorRideDetails is not null || request.FootActivityDetails is not null))
        {
            throw new BusinessException("Rota etkinlikleri tekrar serisi olarak olusturulamaz.");
        }
        var recurrenceGroupId = request.RepeatWeeks > 0 ? Guid.NewGuid() : (Guid?)null;

        var evt = new Event
        {
            OrganizerUserId = userId,
            CategoryId = request.CategoryId,
            ClubId = request.ClubId,
            RecurrenceGroupId = recurrenceGroupId,
            Title = request.Title,
            Description = request.Description,
            City = request.City,
            District = request.District,
            LocationName = request.LocationName,
            Latitude = request.Latitude,
            Longitude = request.Longitude,
            StartDate = request.StartDate.ToUniversalTime(),
            EndDate = request.EndDate.ToUniversalTime(),
            MaxParticipants = request.MaxParticipants,
            CurrentParticipants = 1,
            PricePerPerson = request.PricePerPerson,
            RequiresApproval = request.RequiresApproval,
            Level = EnumParser.ParseOrThrow<EventLevel>(request.Level, "Level"),
            Status = EventStatus.Published
        };

        await _events.AddAsync(evt, cancellationToken);
        await _participants.AddAsync(new EventParticipant
        {
            EventId = evt.Id,
            UserId = userId,
            Status = EventParticipantStatus.Approved,
            JoinedAt = _dateTimeProvider.UtcNow,
            ApprovedAt = _dateTimeProvider.UtcNow
        }, cancellationToken);
        if (request.SportDetails is not null)
        {
            if (request.SportDetails.VenueId.HasValue && !await _venues.Query().AnyAsync(x => x.Id == request.SportDetails.VenueId.Value, cancellationToken))
            {
                throw new BusinessException("Saha bulunamadi.");
            }

            await _sportDetails.AddAsync(new EventSportDetail
            {
                EventId = evt.Id,
                MatchType = request.SportDetails.MatchType,
                MissingPlayerCount = request.SportDetails.MissingPlayerCount,
                SkillLevel = request.SportDetails.SkillLevel,
                VenueId = request.SportDetails.VenueId
            }, cancellationToken);
        }

        if (request.MotorRideDetails is not null || request.FootActivityDetails is not null)
        {
            await _entitlementService.EnsureCanCreateMapRouteEventAsync(userId, cancellationToken);
        }

        if (request.MotorRideDetails is not null)
        {
            await _motorRideService.CreateDetailAsync(evt.Id, request.MotorRideDetails, cancellationToken);
        }

        if (request.FootActivityDetails is not null)
        {
            await _footActivityService.CreateDetailAsync(evt.Id, request.FootActivityDetails, cancellationToken);
        }

        var organizer = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        organizer.CreatedEventCount += 1;
        _users.Update(organizer);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        var recurringEvents = new List<Event>();
        for (var recurrenceIndex = 1; recurrenceIndex <= request.RepeatWeeks; recurrenceIndex++)
        {
            var recurringEvent = new Event
            {
                OrganizerUserId = userId,
                CategoryId = request.CategoryId,
                ClubId = request.ClubId,
                RecurrenceGroupId = recurrenceGroupId,
                RecurrenceIndex = recurrenceIndex,
                Title = request.Title,
                Description = request.Description,
                City = request.City,
                District = request.District,
                LocationName = request.LocationName,
                Latitude = request.Latitude,
                Longitude = request.Longitude,
                StartDate = request.StartDate.ToUniversalTime().AddDays(7 * recurrenceIndex),
                EndDate = request.EndDate.ToUniversalTime().AddDays(7 * recurrenceIndex),
                MaxParticipants = request.MaxParticipants,
                CurrentParticipants = 1,
                PricePerPerson = request.PricePerPerson,
                RequiresApproval = request.RequiresApproval,
                Level = EnumParser.ParseOrThrow<EventLevel>(request.Level, "Level"),
                Status = EventStatus.Published
            };
            await _events.AddAsync(recurringEvent, cancellationToken);
            await _participants.AddAsync(new EventParticipant
            {
                EventId = recurringEvent.Id,
                UserId = userId,
                Status = EventParticipantStatus.Approved,
                JoinedAt = _dateTimeProvider.UtcNow,
                ApprovedAt = _dateTimeProvider.UtcNow
            }, cancellationToken);
            if (request.SportDetails is not null)
            {
                await _sportDetails.AddAsync(new EventSportDetail
                {
                    EventId = recurringEvent.Id,
                    MatchType = request.SportDetails.MatchType,
                    MissingPlayerCount = request.SportDetails.MissingPlayerCount,
                    SkillLevel = request.SportDetails.SkillLevel,
                    VenueId = request.SportDetails.VenueId
                }, cancellationToken);
            }
            recurringEvents.Add(recurringEvent);
        }
        if (recurringEvents.Count > 0)
        {
            organizer.CreatedEventCount += recurringEvents.Count;
            _users.Update(organizer);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
            foreach (var recurringEvent in recurringEvents)
            {
                await _chatAutomationService.CreateEventChatRoomAsync(recurringEvent.Id, userId, recurringEvent.Title, cancellationToken);
            }
        }
        await _entitlementService.ConsumeUsageAsync(userId, PremiumFeatureCodes.EventCreateMonthlyLimit, 1, null, cancellationToken);
        await _chatAutomationService.CreateEventChatRoomAsync(evt.Id, userId, evt.Title, cancellationToken);
        await _gamificationEventHandler.OnEventCreatedAsync(userId, evt.Id, cancellationToken);
        return await GetByIdAsync(evt.Id, cancellationToken);
    }

    public async Task<RouteEventAccessResponse> GetRouteEventAccessAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        return await _entitlementService.GetRouteEventAccessAsync(userId, cancellationToken);
    }

    public async Task<EventDetailResponse> UpdateAsync(Guid id, UpdateEventRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_updateValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (evt.OrganizerUserId != userId && !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Bu etkinligi guncelleyemezsiniz.");
        }

        var maxParticipantsLimit = await _entitlementService.GetFeatureLimitAsync(userId, PremiumFeatureCodes.EventMaxParticipants, cancellationToken) ?? 20;
        if (request.MaxParticipants > maxParticipantsLimit)
        {
            var paywall = await _entitlementService.GetPaywallInfoAsync(userId, PremiumFeatureCodes.EventMaxParticipants, cancellationToken);
            throw new PremiumException(PremiumErrorCodes.FeatureRequiresPremium, paywall.Title, paywall);
        }

        evt.Title = request.Title;
        evt.Description = request.Description;
        evt.City = request.City;
        evt.District = request.District;
        evt.LocationName = request.LocationName;
        evt.Latitude = request.Latitude;
        evt.Longitude = request.Longitude;
        evt.StartDate = request.StartDate.ToUniversalTime();
        evt.EndDate = request.EndDate.ToUniversalTime();
        evt.MaxParticipants = request.MaxParticipants;
        evt.PricePerPerson = request.PricePerPerson;
        evt.RequiresApproval = request.RequiresApproval;
        evt.Level = EnumParser.ParseOrThrow<EventLevel>(request.Level, "Level");
        _events.Update(evt);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await GetByIdAsync(id, cancellationToken);
    }

    public async Task<EventDetailResponse> UpdateCoverAsync(Guid id, Stream stream, string fileName, string contentType, CancellationToken cancellationToken = default)
    {
        if (string.IsNullOrWhiteSpace(contentType) || !contentType.StartsWith("image/", StringComparison.OrdinalIgnoreCase))
        {
            throw new BusinessException("Sadece gorsel dosyalar yuklenebilir.");
        }

        var userId = RequireUserId(_currentUserService);
        var evt = await _events.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (evt.OrganizerUserId != userId && !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Bu etkinlik gorselini guncelleyemezsiniz.");
        }

        var coverImageUrl = await _fileStorageService.SaveAsync(stream, fileName, "events", contentType, cancellationToken)
            ?? throw new BusinessException("Dosya kaydedilemedi.");

        evt.CoverImageUrl = coverImageUrl;
        _events.Update(evt);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        return await GetByIdAsync(id, cancellationToken);
    }

    public async Task DeleteAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (evt.OrganizerUserId != userId && !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Bu etkinligi silemezsiniz.");
        }

        _events.Delete(evt);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _chatAutomationService.SetEventChatReadOnlyAsync(id, "Etkinlik iptal edildi. Sohbet kapatıldı.", cancellationToken);
    }

    public async Task<EventParticipantResponse> JoinAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Etkinlik bulunamadi.");

        if (evt.OrganizerUserId == userId) throw new BusinessException("Organizator kendi etkinligine katilamaz.");
        if (await IsBlockedEitherWayAsync(userId, evt.OrganizerUserId, cancellationToken)) throw new ForbiddenException("Bu etkinlikle etkilesime izin verilmiyor.");
        if (evt.Status is EventStatus.Cancelled or EventStatus.Completed) throw new BusinessException("Bu etkinlige katilim kapali.");
        if (evt.CurrentParticipants >= evt.MaxParticipants) throw new BusinessException("Etkinlik dolu. Bekleme listesine katilabilirsiniz.");
        if (await _participants.Query().AnyAsync(x => x.EventId == id && x.UserId == userId && x.Status != EventParticipantStatus.Cancelled, cancellationToken))
        {
            throw new BusinessException("Bu etkinlige zaten katildiniz.");
        }

        var status = evt.RequiresApproval ? EventParticipantStatus.Pending : EventParticipantStatus.Approved;
        var participant = new EventParticipant
        {
            EventId = id,
            UserId = userId,
            Status = status,
            JoinedAt = _dateTimeProvider.UtcNow,
            ApprovedAt = status == EventParticipantStatus.Approved ? _dateTimeProvider.UtcNow : null
        };

        await _participants.AddAsync(participant, cancellationToken);
        if (status == EventParticipantStatus.Approved)
        {
            var loadedEvent = await _events.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Etkinlik bulunamadi.");
            loadedEvent.CurrentParticipants += 1;
            _events.Update(loadedEvent);
        }

        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        user.JoinedEventCount += status == EventParticipantStatus.Approved ? 1 : 0;
        _users.Update(user);

        await _notifications.AddAsync(new Notification
        {
            UserId = evt.OrganizerUserId,
            Title = "Yeni katilim",
            Body = $"{user.FullName} etkinlige katilim gonderdi.",
            Type = "EventJoin",
            DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["eventId"] = evt.Id.ToString() })
        }, cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            evt.OrganizerUserId,
            "Yeni katilim",
            $"{user.FullName} etkinlige katilim gonderdi.",
            "EventJoin",
            new Dictionary<string, string>
            {
                ["eventId"] = evt.Id.ToString()
            },
            cancellationToken);
        if (status == EventParticipantStatus.Approved)
        {
            await _chatAutomationService.AddUserToEventChatAsync(id, userId, cancellationToken);
            await _gamificationEventHandler.OnEventJoinedAsync(userId, id, cancellationToken);
        }

        var refreshed = await _participants.Query().AsNoTracking().Include(x => x.User).FirstAsync(x => x.Id == participant.Id, cancellationToken);
        return MapParticipant(refreshed);
    }

    public async Task CancelJoinAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var participant = await _participants.Query().FirstOrDefaultAsync(x => x.EventId == id && x.UserId == userId, cancellationToken)
            ?? throw new NotFoundException("Katilim bulunamadi.");
        var cancelEvent = await _events.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (await IsBlockedEitherWayAsync(userId, cancelEvent.OrganizerUserId, cancellationToken)) throw new ForbiddenException("Bu etkinlikle etkilesime izin verilmiyor.");

        if (participant.Status == EventParticipantStatus.Cancelled)
        {
            return;
        }

        var evt = await _events.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (participant.Status == EventParticipantStatus.Approved && evt.CurrentParticipants > 0)
        {
            evt.CurrentParticipants -= 1;
            _events.Update(evt);
        }

        participant.Status = EventParticipantStatus.Cancelled;
        _participants.Update(participant);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _chatAutomationService.RemoveUserFromEventChatAsync(id, userId, cancellationToken);
        await PromoteWaitlistEntryIfPossibleAsync(id, cancellationToken);
    }

    public async Task JoinWaitlistAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Etkinlik bulunamadi.");

        if (evt.OrganizerUserId == userId) throw new BusinessException("Organizator bekleme listesine giremez.");
        if (evt.Status is EventStatus.Cancelled or EventStatus.Completed) throw new BusinessException("Bu etkinlige katilim kapali.");
        if (evt.CurrentParticipants < evt.MaxParticipants) throw new BusinessException("Etkinlikte yer var, dogrudan katilabilirsiniz.");
        if (await _participants.Query().AnyAsync(x => x.EventId == id && x.UserId == userId && x.Status != EventParticipantStatus.Cancelled && x.Status != EventParticipantStatus.Rejected, cancellationToken))
        {
            throw new BusinessException("Bu etkinlikte zaten aktif katiliminiz var.");
        }

        var existingEntry = await _waitlistEntries.Query()
            .FirstOrDefaultAsync(x => x.EventId == id && x.UserId == userId, cancellationToken);
        if (existingEntry is not null)
        {
            if (existingEntry.IsActive)
            {
                throw new BusinessException("Zaten bekleme listesindesiniz.");
            }

            existingEntry.IsActive = true;
            existingEntry.RemovedAt = null;
            existingEntry.PromotedAt = null;
            existingEntry.Position = await GetNextWaitlistPositionAsync(id, cancellationToken);
            _waitlistEntries.Update(existingEntry);
        }
        else
        {
            await _waitlistEntries.AddAsync(new EventWaitlistEntry
            {
                EventId = id,
                UserId = userId,
                Position = await GetNextWaitlistPositionAsync(id, cancellationToken),
                IsActive = true,
                JoinedAt = _dateTimeProvider.UtcNow
            }, cancellationToken);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<EventInvitationResponse> InviteAsync(Guid id, CreateEventInvitationRequest request, CancellationToken cancellationToken = default)
    {
        var result = await InviteUsersAsync(id, new CreateEventInvitesRequest
        {
            UserIds = new[] { request.InvitedUserId },
            Message = request.Message
        }, cancellationToken);
        return result.Items.FirstOrDefault() ?? throw new BusinessException("Davet gonderilemedi.");
    }

    public async Task<EventInviteBulkResponse> InviteUsersAsync(Guid id, CreateEventInvitesRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Etkinlik bulunamadi.");
        await EnsureCanInviteOrShareAsync(evt, userId, cancellationToken);
        await EnsureInviteRateLimitAsync(userId, request.UserIds.Count, cancellationToken);

        var inviter = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        var invitedUserIds = request.UserIds.Where(x => x != Guid.Empty).Distinct().Take(50).ToList();
        if (invitedUserIds.Count == 0)
        {
            throw new BusinessException("Davet edilecek kullanici secin.");
        }

        if (invitedUserIds.Count > 1)
        {
            await _entitlementService.EnsureCanUseFeatureAsync(userId, PremiumFeatureCodes.EventBulkInvite, cancellationToken);
        }

        await _entitlementService.EnsureUsageAvailableAsync(userId, PremiumFeatureCodes.EventBulkInviteMonthlyLimit, invitedUserIds.Count, null, cancellationToken);

        var created = new List<EventInvitationResponse>();
        var skipped = new List<string>();
        foreach (var invitedUserId in invitedUserIds)
        {
            if (invitedUserId == userId || await IsBlockedEitherWayAsync(userId, invitedUserId, cancellationToken))
            {
                skipped.Add(invitedUserId.ToString());
                continue;
            }

            if (!await _users.Query().AnyAsync(x => x.Id == invitedUserId && x.IsActive, cancellationToken) ||
                await _participants.Query().AnyAsync(x => x.EventId == id && x.UserId == invitedUserId && x.Status != EventParticipantStatus.Cancelled && x.Status != EventParticipantStatus.Rejected, cancellationToken) ||
                await _invitations.Query().AnyAsync(x => x.EventId == id && x.InvitedByUserId == userId && x.InvitedUserId == invitedUserId && x.Status != EventInvitationStatus.Cancelled, cancellationToken))
            {
                skipped.Add(invitedUserId.ToString());
                continue;
            }

            var invitation = new EventInvitation
            {
                EventId = id,
                InvitedUserId = invitedUserId,
                InvitedByUserId = userId,
                InviteType = invitedUserIds.Count > 1 ? EventInviteType.GroupInvite : EventInviteType.InAppUserInvite,
                Message = request.Message,
                Status = EventInvitationStatus.Pending,
                ExpiresAt = _dateTimeProvider.UtcNow.AddDays(7)
            };

            await _invitations.AddAsync(invitation, cancellationToken);
            await _notifications.AddAsync(new Notification
            {
                UserId = invitedUserId,
                Title = "Etkinlik daveti aldin",
                Body = $"{inviter.FullName} seni \"{evt.Title}\" etkinligine davet etti.",
                Type = "EventInviteReceived",
                DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["eventId"] = evt.Id.ToString(), ["inviteId"] = invitation.Id.ToString() })
            }, cancellationToken);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
            await _notificationSender.SendAsync(
                invitedUserId,
                "Etkinlik daveti aldin",
                $"{inviter.FullName} seni \"{evt.Title}\" etkinligine davet etti.",
                "EventInviteReceived",
                new Dictionary<string, string> { ["eventId"] = evt.Id.ToString(), ["inviteId"] = invitation.Id.ToString() },
                cancellationToken);

            created.Add(await GetInvitationResponseAsync(invitation.Id, cancellationToken));
        }

        await _entitlementService.ConsumeUsageAsync(userId, PremiumFeatureCodes.EventBulkInviteMonthlyLimit, created.Count, null, cancellationToken);
        return new EventInviteBulkResponse { Items = created, SkippedUserIds = skipped };
    }

    public async Task<PagedResult<EventInvitationResponse>> GetMyInvitationsAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        await MarkExpiredInvitesAsync(cancellationToken);
        var query = _invitations.Query()
            .AsNoTracking()
            .Include(x => x.Event)
            .Include(x => x.InvitedUser)
            .Include(x => x.InvitedByUser)
            .Where(x => x.InvitedUserId == userId)
            .OrderByDescending(x => x.CreatedAt);

        var total = await query.CountAsync(cancellationToken);
        var items = await query.Skip((page - 1) * pageSize).Take(pageSize)
            .Select(MapInvitation())
            .ToListAsync(cancellationToken);

        return new PagedResult<EventInvitationResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task<PagedResult<EventInvitationResponse>> GetOutgoingInvitationsAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        await MarkExpiredInvitesAsync(cancellationToken);
        var query = _invitations.Query()
            .AsNoTracking()
            .Include(x => x.Event)
            .Include(x => x.InvitedUser)
            .Include(x => x.InvitedByUser)
            .Where(x => x.InvitedByUserId == userId)
            .OrderByDescending(x => x.CreatedAt);

        var total = await query.CountAsync(cancellationToken);
        var items = await query.Skip((page - 1) * pageSize).Take(pageSize).Select(MapInvitation()).ToListAsync(cancellationToken);
        return new PagedResult<EventInvitationResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task<PagedResult<EventInvitationResponse>> GetEventInvitationsAsync(Guid id, int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (evt.OrganizerUserId != userId && !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Bu etkinligin davetlerini goruntuleyemezsiniz.");
        }
        await MarkExpiredInvitesAsync(cancellationToken);
        var query = _invitations.Query()
            .AsNoTracking()
            .Include(x => x.Event)
            .Include(x => x.InvitedUser)
            .Include(x => x.InvitedByUser)
            .Where(x => x.EventId == id)
            .OrderByDescending(x => x.CreatedAt);
        var total = await query.CountAsync(cancellationToken);
        var items = await query.Skip((page - 1) * pageSize).Take(pageSize).Select(MapInvitation()).ToListAsync(cancellationToken);
        return new PagedResult<EventInvitationResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task<EventInvitationResponse> AcceptInvitationAsync(Guid invitationId, CancellationToken cancellationToken = default)
        => await RespondInvitationAsync(invitationId, true, cancellationToken);

    public async Task<EventInvitationResponse> DeclineInvitationAsync(Guid invitationId, CancellationToken cancellationToken = default)
        => await RespondInvitationAsync(invitationId, false, cancellationToken);

    public async Task<EventInvitationResponse> CancelInvitationAsync(Guid invitationId, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var invitation = await _invitations.Query()
            .Include(x => x.Event)
            .Include(x => x.InvitedUser)
            .Include(x => x.InvitedByUser)
            .FirstOrDefaultAsync(x => x.Id == invitationId && x.InvitedByUserId == userId, cancellationToken)
            ?? throw new NotFoundException("Davet bulunamadi.");
        if (invitation.Status != EventInvitationStatus.Pending)
        {
            throw new BusinessException("Sadece bekleyen davet iptal edilebilir.");
        }
        invitation.Status = EventInvitationStatus.Cancelled;
        invitation.CancelledAt = _dateTimeProvider.UtcNow;
        _invitations.Update(invitation);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        if (invitation.InvitedUserId.HasValue)
        {
            await NotifyInviteAsync(invitation.InvitedUserId.Value, "Davet iptal edildi", $"{invitation.Event.Title} daveti iptal edildi.", "EventInviteCancelled", invitation, cancellationToken);
        }
        return await GetInvitationResponseAsync(invitation.Id, cancellationToken);
    }

    public async Task<EventShareLinkResponse> CreateShareLinkAsync(Guid id, CreateEventShareLinkRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Etkinlik bulunamadi.");
        await EnsureCanInviteOrShareAsync(evt, userId, cancellationToken);
        var oneMinuteAgo = _dateTimeProvider.UtcNow.AddMinutes(-1);
        if (await _invitations.Query().CountAsync(x => x.InvitedByUserId == userId && x.InviteType == EventInviteType.ExternalShareLink && x.CreatedAt >= oneMinuteAgo, cancellationToken) >= 10)
        {
            throw new BusinessException("Cok fazla paylasim linki olusturdunuz. Lutfen biraz bekleyin.");
        }

        var token = GenerateShareToken();
        var shareUrl = GeneratePublicEventUrl(evt, token);
        var invitation = new EventInvitation
        {
            EventId = id,
            InvitedByUserId = userId,
            InviteType = EventInviteType.ExternalShareLink,
            Status = EventInvitationStatus.Pending,
            Message = request.Message,
            ShareToken = token,
            ShareUrl = shareUrl,
            ExpiresAt = _dateTimeProvider.UtcNow.AddDays(14)
        };
        await _invitations.AddAsync(invitation, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        return new EventShareLinkResponse
        {
            EventId = id,
            ShareToken = token,
            ShareUrl = shareUrl,
            DeepLink = $"vibeup://events/{id}?invite={Uri.EscapeDataString(token)}",
            ShareText = $"VibeUp'ta {evt.Title} etkinligine goz at! {shareUrl}"
        };
    }

    public async Task<EventDetailResponse> ResolveShareTokenAsync(string token, CancellationToken cancellationToken = default)
    {
        var invite = await _invitations.Query()
            .AsNoTracking()
            .FirstOrDefaultAsync(x => x.ShareToken == token, cancellationToken)
            ?? throw new NotFoundException("Paylasim linki bulunamadi.");
        if (invite.ExpiresAt.HasValue && invite.ExpiresAt.Value < _dateTimeProvider.UtcNow)
        {
            throw new BusinessException("Paylasim linkinin suresi doldu.");
        }
        return await GetByIdAsync(invite.EventId, cancellationToken);
    }

    public async Task<EventFriendGoingResponse> GetFriendsGoingToEventAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var friends = await GetFriendsGoingUsersAsync(id, userId, cancellationToken);
        return new EventFriendGoingResponse
        {
            FriendsCount = friends.Count,
            Friends = friends
        };
    }

    public async Task LeaveWaitlistAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var entry = await _waitlistEntries.Query()
            .FirstOrDefaultAsync(x => x.EventId == id && x.UserId == userId && x.IsActive, cancellationToken)
            ?? throw new NotFoundException("Bekleme listesi kaydi bulunamadi.");

        entry.IsActive = false;
        entry.RemovedAt = _dateTimeProvider.UtcNow;
        _waitlistEntries.Update(entry);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public Task<EventParticipantResponse> ApproveParticipantAsync(Guid id, Guid participantId, CancellationToken cancellationToken = default)
        => ChangeParticipantStatusAsync(id, participantId, true, cancellationToken);

    public Task<EventParticipantResponse> RejectParticipantAsync(Guid id, Guid participantId, CancellationToken cancellationToken = default)
        => ChangeParticipantStatusAsync(id, participantId, false, cancellationToken);

    private async Task<EventParticipantResponse> ChangeParticipantStatusAsync(Guid id, Guid participantId, bool approve, CancellationToken cancellationToken)
    {
        var userId = RequireUserId(_currentUserService);
        var evt = await _events.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (evt.OrganizerUserId != userId && !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Bu etkinlik icin islem yetkiniz yok.");
        }

        var participant = await _participants.Query().Include(x => x.User).FirstOrDefaultAsync(x => x.Id == participantId && x.EventId == id, cancellationToken)
            ?? throw new NotFoundException("Katilimci bulunamadi.");

        if (approve)
        {
            if (evt.CurrentParticipants >= evt.MaxParticipants)
            {
                throw new BusinessException("Kontenjan dolu.");
            }

            participant.Status = EventParticipantStatus.Approved;
            participant.ApprovedAt = _dateTimeProvider.UtcNow;
            evt.CurrentParticipants += 1;
            _events.Update(evt);
        }
        else
        {
            participant.Status = EventParticipantStatus.Rejected;
            participant.RejectedAt = _dateTimeProvider.UtcNow;
        }

        _participants.Update(participant);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        if (approve)
        {
            await _chatAutomationService.AddUserToEventChatAsync(id, participant.UserId, cancellationToken);
        }
        return MapParticipant(participant);
    }

    private IQueryable<Event> LoadEventDetailQuery() => _events.Query()
        .AsNoTracking()
        .Include(x => x.Category)
        .Include(x => x.Club)
        .Include(x => x.OrganizerUser)
        .Include(x => x.SportDetail).ThenInclude(x => x!.Venue)
        .Include(x => x.MotorRideDetail!).ThenInclude(x => x.RestStops)
        .Include(x => x.Participants).ThenInclude(x => x.User)
        .Include(x => x.WaitlistEntries);

    private static EventParticipantResponse MapParticipant(EventParticipant participant) => new()
    {
        Id = participant.Id,
        UserId = participant.UserId,
        FullName = participant.User.FullName,
        AvatarUrl = participant.User.AvatarUrl,
        Status = participant.Status.ToString(),
    JoinedAt = participant.JoinedAt,
    CheckedInAt = participant.CheckedInAt,
    IsCheckedIn = participant.CheckedInAt.HasValue
    };

    private EventDetailResponse MapEventDetail(Event evt) => new()
    {
        Id = evt.Id,
        ClubId = evt.ClubId,
        ClubName = evt.Club?.Name,
        RecurrenceGroupId = evt.RecurrenceGroupId,
        RecurrenceIndex = evt.RecurrenceIndex,
        Title = evt.Title,
        Description = evt.Description,
        Category = evt.Category.Adapt<CategoryResponse>(),
        Organizer = SocialMapping.ToUserResponse(evt.OrganizerUser),
        CoverImageUrl = evt.CoverImageUrl,
        City = evt.City,
        District = evt.District,
        LocationName = evt.LocationName,
        Latitude = evt.Latitude,
        Longitude = evt.Longitude,
        StartDate = evt.StartDate,
        EndDate = evt.EndDate,
        MaxParticipants = evt.MaxParticipants,
        CurrentParticipants = evt.CurrentParticipants,
        PricePerPerson = evt.PricePerPerson,
        RequiresApproval = evt.RequiresApproval,
        Level = evt.Level.ToString(),
        Status = evt.Status.ToString(),
        WaitlistCount = evt.WaitlistEntries.Count(x => x.IsActive),
        IsInWaitlistByCurrentUser = _currentUserService.UserId.HasValue && evt.WaitlistEntries.Any(x => x.UserId == _currentUserService.UserId && x.IsActive),
        SportDetails = evt.SportDetail is null ? null : new SportDetailsResponse
        {
            MatchType = evt.SportDetail.MatchType,
            MissingPlayerCount = evt.SportDetail.MissingPlayerCount,
            SkillLevel = evt.SportDetail.SkillLevel,
            VenueId = evt.SportDetail.VenueId,
            VenueName = evt.SportDetail.Venue?.Name
        },
        MotorRideDetails = _motorRideService.TryMapDetail(evt),
        FootActivityDetails = _footActivityService.TryMapDetail(evt),
        Participants = evt.Participants.Select(MapParticipant).ToList()
    };

    private async Task<int> GetNextWaitlistPositionAsync(Guid eventId, CancellationToken cancellationToken)
        => (await _waitlistEntries.Query()
            .Where(x => x.EventId == eventId && x.IsActive)
            .Select(x => (int?)x.Position)
            .MaxAsync(cancellationToken) ?? 0) + 1;

    private async Task PromoteWaitlistEntryIfPossibleAsync(Guid eventId, CancellationToken cancellationToken)
    {
        var evt = await _events.GetByIdAsync(eventId, cancellationToken) ?? throw new NotFoundException("Etkinlik bulunamadi.");
        if (evt.CurrentParticipants >= evt.MaxParticipants || evt.Status is EventStatus.Cancelled or EventStatus.Completed)
        {
            return;
        }

        var nextEntry = await _waitlistEntries.Query()
            .Where(x => x.EventId == eventId && x.IsActive)
            .OrderBy(x => x.Position)
            .ThenBy(x => x.JoinedAt)
            .FirstOrDefaultAsync(cancellationToken);

        if (nextEntry is null)
        {
            return;
        }

        nextEntry.IsActive = false;
        nextEntry.PromotedAt = _dateTimeProvider.UtcNow;
        nextEntry.RemovedAt = _dateTimeProvider.UtcNow;
        _waitlistEntries.Update(nextEntry);

        var promotedStatus = evt.RequiresApproval ? EventParticipantStatus.Pending : EventParticipantStatus.Approved;
        var promotedParticipant = new EventParticipant
        {
            EventId = eventId,
            UserId = nextEntry.UserId,
            Status = promotedStatus,
            JoinedAt = _dateTimeProvider.UtcNow,
            ApprovedAt = promotedStatus == EventParticipantStatus.Approved ? _dateTimeProvider.UtcNow : null
        };

        await _participants.AddAsync(promotedParticipant, cancellationToken);

        var promotedUser = await _users.GetByIdAsync(nextEntry.UserId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        if (promotedStatus == EventParticipantStatus.Approved)
        {
            evt.CurrentParticipants += 1;
            promotedUser.JoinedEventCount += 1;
            _events.Update(evt);
            _users.Update(promotedUser);
        }

        await _notifications.AddAsync(new Notification
        {
            UserId = promotedUser.Id,
            Title = evt.RequiresApproval ? "Bekleme listesi sirasi geldi" : "Bekleme listesinden etkinlige alindiniz",
            Body = evt.RequiresApproval
                ? $"{evt.Title} etkinligi icin katilim isteginiz olusturuldu."
                : $"{evt.Title} etkinliginde yer acildi ve katiliminiz onaylandi.",
            Type = "EventWaitlist",
            DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["eventId"] = evt.Id.ToString() })
        }, cancellationToken);

        if (evt.RequiresApproval)
        {
            await _notifications.AddAsync(new Notification
            {
                UserId = evt.OrganizerUserId,
                Title = "Bekleme listesinden yeni katilim istegi",
                Body = $"{promotedUser.FullName} bekleme listesinden katilim istegi gonderdi.",
                Type = "EventWaitlist",
                DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["eventId"] = evt.Id.ToString() })
            }, cancellationToken);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            promotedUser.Id,
            evt.RequiresApproval ? "Bekleme listesi sirasi geldi" : "Bekleme listesinden etkinlige alindiniz",
            evt.RequiresApproval
                ? $"{evt.Title} etkinligi icin katilim isteginiz olusturuldu."
                : $"{evt.Title} etkinliginde yer acildi ve katiliminiz onaylandi.",
            "EventWaitlist",
            new Dictionary<string, string>
            {
                ["eventId"] = evt.Id.ToString()
            },
            cancellationToken);
        if (evt.RequiresApproval)
        {
            await _notificationSender.SendAsync(
                evt.OrganizerUserId,
                "Bekleme listesinden yeni katilim istegi",
                $"{promotedUser.FullName} bekleme listesinden katilim istegi gonderdi.",
                "EventWaitlist",
                new Dictionary<string, string>
                {
                    ["eventId"] = evt.Id.ToString()
                },
                cancellationToken);
        }

        if (promotedStatus == EventParticipantStatus.Approved)
        {
            await _chatAutomationService.AddUserToEventChatAsync(eventId, promotedUser.Id, cancellationToken);
        }
    }

    private async Task<EventInvitationResponse> RespondInvitationAsync(Guid invitationId, bool accept, CancellationToken cancellationToken)
    {
        var userId = RequireUserId(_currentUserService);
        var invitation = await _invitations.Query()
            .Include(x => x.Event)
            .Include(x => x.InvitedUser)
            .Include(x => x.InvitedByUser)
            .FirstOrDefaultAsync(x => x.Id == invitationId && x.InvitedUserId == userId, cancellationToken)
            ?? throw new NotFoundException("Davet bulunamadi.");

        if (invitation.Status != EventInvitationStatus.Pending)
        {
            throw new BusinessException("Bu davet zaten yanitlandi.");
        }
        if (invitation.ExpiresAt.HasValue && invitation.ExpiresAt.Value < _dateTimeProvider.UtcNow)
        {
            invitation.Status = EventInvitationStatus.Expired;
            _invitations.Update(invitation);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
            throw new BusinessException("Davetin suresi doldu.");
        }
        if (invitation.Event.Status is EventStatus.Cancelled or EventStatus.Completed || invitation.Event.StartDate <= _dateTimeProvider.UtcNow)
        {
            throw new BusinessException("Bu etkinlik icin davet yanitlanamaz.");
        }
        if (await IsBlockedEitherWayAsync(userId, invitation.InvitedByUserId, cancellationToken))
        {
            throw new ForbiddenException("Bu davet icin islem yapamazsiniz.");
        }

        if (accept)
        {
            var existingParticipant = await _participants.Query().FirstOrDefaultAsync(x =>
                x.EventId == invitation.EventId &&
                x.UserId == userId &&
                x.Status != EventParticipantStatus.Cancelled &&
                x.Status != EventParticipantStatus.Rejected,
                cancellationToken);
            if (existingParticipant is null)
            {
                if (invitation.Event.CurrentParticipants >= invitation.Event.MaxParticipants)
                {
                    if (!await _waitlistEntries.Query().AnyAsync(x => x.EventId == invitation.EventId && x.UserId == userId && x.IsActive, cancellationToken))
                    {
                        await _waitlistEntries.AddAsync(new EventWaitlistEntry
                        {
                            EventId = invitation.EventId,
                            UserId = userId,
                            Position = await GetNextWaitlistPositionAsync(invitation.EventId, cancellationToken),
                            IsActive = true,
                            JoinedAt = _dateTimeProvider.UtcNow
                        }, cancellationToken);
                    }
                }
                else
                {
                    var status = invitation.Event.RequiresApproval ? EventParticipantStatus.Pending : EventParticipantStatus.Approved;
                    await _participants.AddAsync(new EventParticipant
                    {
                        EventId = invitation.EventId,
                        UserId = userId,
                        Status = status,
                        JoinedAt = _dateTimeProvider.UtcNow,
                        ApprovedAt = status == EventParticipantStatus.Approved ? _dateTimeProvider.UtcNow : null
                    }, cancellationToken);
                    if (status == EventParticipantStatus.Approved)
                    {
                        invitation.Event.CurrentParticipants += 1;
                        _events.Update(invitation.Event);
                        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
                        user.JoinedEventCount += 1;
                        _users.Update(user);
                    }
                }
            }
        }

        invitation.Status = accept ? EventInvitationStatus.Accepted : EventInvitationStatus.Declined;
        invitation.RespondedAt = _dateTimeProvider.UtcNow;
        invitation.AcceptedAt = accept ? _dateTimeProvider.UtcNow : invitation.AcceptedAt;
        invitation.DeclinedAt = accept ? invitation.DeclinedAt : _dateTimeProvider.UtcNow;
        _invitations.Update(invitation);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await NotifyInviteAsync(
            invitation.InvitedByUserId,
            accept ? "Davetin kabul edildi" : "Davetin reddedildi",
            $"{invitation.InvitedUser?.FullName ?? "Kullanici"} \"{invitation.Event.Title}\" etkinlik davetini {(accept ? "kabul etti" : "reddetti")}.",
            accept ? "EventInviteAccepted" : "EventInviteDeclined",
            invitation,
            cancellationToken);
        if (accept)
        {
            await _chatAutomationService.AddUserToEventChatAsync(invitation.EventId, userId, cancellationToken);
            await _gamificationEventHandler.OnEventJoinedAsync(userId, invitation.EventId, cancellationToken);
        }

        return await GetInvitationResponseAsync(invitation.Id, cancellationToken);
    }

    private async Task<EventInvitationResponse> GetInvitationResponseAsync(Guid invitationId, CancellationToken cancellationToken)
        => await _invitations.Query()
            .AsNoTracking()
            .Include(x => x.Event)
            .Include(x => x.InvitedUser)
            .Include(x => x.InvitedByUser)
            .Where(x => x.Id == invitationId)
            .Select(MapInvitation())
            .FirstAsync(cancellationToken);

    private async Task EnrichInviteContextAsync(Event evt, EventDetailResponse response, CancellationToken cancellationToken)
    {
        if (!_currentUserService.UserId.HasValue)
        {
            response.CanShare = evt.Status == EventStatus.Published && evt.StartDate > _dateTimeProvider.UtcNow;
            return;
        }

        var userId = _currentUserService.UserId.Value;
        response.FriendsGoing = new EventFriendGoingResponse
        {
            Friends = await GetFriendsGoingUsersAsync(evt.Id, userId, cancellationToken)
        };
        response.FriendsGoing.FriendsCount = response.FriendsGoing.Friends.Count;
        response.CanShare = evt.Status == EventStatus.Published && evt.StartDate > _dateTimeProvider.UtcNow && !await IsBlockedEitherWayAsync(userId, evt.OrganizerUserId, cancellationToken);
        response.CanInviteFriends = response.CanShare;
        response.MyInviteStatus = await _invitations.Query()
            .AsNoTracking()
            .Where(x => x.EventId == evt.Id && x.InvitedUserId == userId)
            .OrderByDescending(x => x.CreatedAt)
            .Select(x => x.Status.ToString())
            .FirstOrDefaultAsync(cancellationToken);

        if (evt.OrganizerUserId == userId || string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            response.InviteStats = new EventInviteStatsResponse
            {
                PendingCount = await _invitations.Query().CountAsync(x => x.EventId == evt.Id && x.Status == EventInvitationStatus.Pending, cancellationToken),
                AcceptedCount = await _invitations.Query().CountAsync(x => x.EventId == evt.Id && x.Status == EventInvitationStatus.Accepted, cancellationToken)
            };
        }
    }

    private async Task<List<UserMiniResponse>> GetFriendsGoingUsersAsync(Guid eventId, Guid userId, CancellationToken cancellationToken)
    {
        var followingIds = _follows.Query()
            .Where(x => x.FollowerUserId == userId && x.Status == FollowStatus.Accepted)
            .Select(x => x.FollowingUserId);
        var followerIds = _follows.Query()
            .Where(x => x.FollowingUserId == userId && x.Status == FollowStatus.Accepted)
            .Select(x => x.FollowerUserId);

        return await _participants.Query()
            .AsNoTracking()
            .Include(x => x.User)
            .Where(x => x.EventId == eventId &&
                        x.Status == EventParticipantStatus.Approved &&
                        followingIds.Contains(x.UserId) &&
                        followerIds.Contains(x.UserId))
            .OrderBy(x => x.User.FullName)
            .Take(12)
            .Select(x => new UserMiniResponse
            {
                Id = x.UserId,
                Username = x.User.Username,
                FullName = x.User.FullName,
                ProfileImageUrl = x.User.AvatarUrl
            })
            .ToListAsync(cancellationToken);
    }

    private async Task EnsureCanInviteOrShareAsync(Event evt, Guid userId, CancellationToken cancellationToken)
    {
        if (evt.Status is EventStatus.Cancelled or EventStatus.Completed || evt.StartDate <= _dateTimeProvider.UtcNow)
        {
            throw new BusinessException("Kapali veya gecmis etkinlik icin davet gonderilemez.");
        }
        if (await IsBlockedEitherWayAsync(userId, evt.OrganizerUserId, cancellationToken))
        {
            throw new ForbiddenException("Bu etkinlikle etkilesime izin verilmiyor.");
        }
    }

    private async Task EnsureInviteRateLimitAsync(Guid userId, int requestedCount, CancellationToken cancellationToken)
    {
        var oneMinuteAgo = _dateTimeProvider.UtcNow.AddMinutes(-1);
        var oneHourAgo = _dateTimeProvider.UtcNow.AddHours(-1);
        var minuteCount = await _invitations.Query().CountAsync(x => x.InvitedByUserId == userId && x.InvitedUserId != null && x.CreatedAt >= oneMinuteAgo, cancellationToken);
        var hourCount = await _invitations.Query().CountAsync(x => x.InvitedByUserId == userId && x.InvitedUserId != null && x.CreatedAt >= oneHourAgo, cancellationToken);
        if (minuteCount + requestedCount > 20 || hourCount + requestedCount > 100)
        {
            throw new BusinessException("Cok fazla davet gonderdiniz. Lutfen biraz bekleyin.");
        }
    }

    private async Task MarkExpiredInvitesAsync(CancellationToken cancellationToken)
    {
        var now = _dateTimeProvider.UtcNow;
        var expired = await _invitations.Query()
            .Where(x => x.Status == EventInvitationStatus.Pending && x.ExpiresAt != null && x.ExpiresAt < now)
            .ToListAsync(cancellationToken);
        if (expired.Count == 0)
        {
            return;
        }
        foreach (var invite in expired)
        {
            invite.Status = EventInvitationStatus.Expired;
            _invitations.Update(invite);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    private async Task NotifyInviteAsync(Guid userId, string title, string body, string type, EventInvitation invitation, CancellationToken cancellationToken)
    {
        var data = new Dictionary<string, string>
        {
            ["eventId"] = invitation.EventId.ToString(),
            ["inviteId"] = invitation.Id.ToString()
        };
        await _notifications.AddAsync(new Notification { UserId = userId, Title = title, Body = body, Type = type, DataJson = NotificationData.Serialize(data) }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(userId, title, body, type, data, cancellationToken);
    }

    private static string GenerateShareToken()
    {
        var bytes = RandomNumberGenerator.GetBytes(32);
        return Convert.ToBase64String(bytes).Replace("+", "-").Replace("/", "_").TrimEnd('=');
    }

    private static string GeneratePublicEventUrl(Event evt, string token)
    {
        var slug = $"{evt.City}-{evt.Title}".ToLowerInvariant()
            .Replace(" ", "-")
            .Replace("ı", "i")
            .Replace("ğ", "g")
            .Replace("ü", "u")
            .Replace("ş", "s")
            .Replace("ö", "o")
            .Replace("ç", "c");
        return $"https://vibeup.app/events/{Uri.EscapeDataString(slug)}?eventId={evt.Id}&invite={Uri.EscapeDataString(token)}";
    }

    private static System.Linq.Expressions.Expression<Func<EventInvitation, EventInvitationResponse>> MapInvitation() => x => new EventInvitationResponse
    {
        Id = x.Id,
        EventId = x.EventId,
        EventTitle = x.Event.Title,
        EventCoverImageUrl = x.Event.CoverImageUrl,
        EventStartsAt = x.Event.StartDate,
        EventCity = x.Event.City,
        EventDistrict = x.Event.District,
        InvitedUserId = x.InvitedUserId,
        InvitedUserName = x.InvitedUser == null ? null : x.InvitedUser.FullName,
        InvitedUserAvatarUrl = x.InvitedUser == null ? null : x.InvitedUser.AvatarUrl,
        InvitedByUserId = x.InvitedByUserId,
        InvitedByFullName = x.InvitedByUser.FullName,
        InvitedByUsername = x.InvitedByUser.Username,
        InvitedByAvatarUrl = x.InvitedByUser.AvatarUrl,
        InviteType = x.InviteType.ToString(),
        Message = x.Message,
        Status = x.Status.ToString(),
        ShareUrl = x.ShareUrl,
        CreatedAt = x.CreatedAt,
        ExpiresAt = x.ExpiresAt
    };

    private static decimal CalculateDistanceKm(decimal originLatitude, decimal originLongitude, decimal targetLatitude, decimal targetLongitude)
    {
        const double earthRadiusKm = 6371d;
        var dLat = ToRadians((double)(targetLatitude - originLatitude));
        var dLon = ToRadians((double)(targetLongitude - originLongitude));
        var lat1 = ToRadians((double)originLatitude);
        var lat2 = ToRadians((double)targetLatitude);
        var a = Math.Sin(dLat / 2d) * Math.Sin(dLat / 2d) +
                Math.Cos(lat1) * Math.Cos(lat2) *
                Math.Sin(dLon / 2d) * Math.Sin(dLon / 2d);
        var c = 2d * Math.Atan2(Math.Sqrt(a), Math.Sqrt(1d - a));
        return Math.Round((decimal)(earthRadiusKm * c), 1);
    }

    private IQueryable<Guid> BlockedUserIds(Guid userId)
        => _blocks.Query().Where(x => x.BlockerUserId == userId).Select(x => x.BlockedUserId)
            .Union(_blocks.Query().Where(x => x.BlockedUserId == userId).Select(x => x.BlockerUserId));

    private Task<bool> IsBlockedEitherWayAsync(Guid userId, Guid otherUserId, CancellationToken cancellationToken)
        => _blocks.Query().AnyAsync(x =>
            (x.BlockerUserId == userId && x.BlockedUserId == otherUserId) ||
            (x.BlockerUserId == otherUserId && x.BlockedUserId == userId), cancellationToken);

    private static double ToRadians(double angle) => angle * Math.PI / 180d;

    private async Task ApplyEventBoostMetadataAsync(IReadOnlyCollection<EventListItemResponse> items, CancellationToken cancellationToken)
    {
        if (items.Count == 0) return;

        var now = _dateTimeProvider.UtcNow;
        var ids = items.Select(x => x.Id).ToList();
        var boosts = await _premiumPurchases.Query().AsNoTracking()
            .Where(x => x.TargetType == PremiumPurchaseTargetType.Event &&
                        x.TargetId != null &&
                        ids.Contains(x.TargetId.Value) &&
                        x.PurchaseType == PremiumPurchaseType.EventBoost &&
                        x.Status == PremiumPurchaseStatus.Paid &&
                        x.StartsAt <= now &&
                        (x.EndsAt == null || x.EndsAt > now))
            .Select(x => new { EventId = x.TargetId!.Value, x.EndsAt })
            .ToListAsync(cancellationToken);

        var boostMap = boosts
            .GroupBy(x => x.EventId)
            .ToDictionary(g => g.Key, g => g.Max(x => x.EndsAt));

        foreach (var item in items)
        {
            if (!boostMap.TryGetValue(item.Id, out var endsAt)) continue;
            item.IsBoosted = true;
            item.BoostEndsAt = endsAt;
        }
    }
}

public sealed class TeamService : ServiceBase, ITeamService
{
    private readonly IRepository<Team> _teams;
    private readonly IRepository<TeamMember> _members;
    private readonly IRepository<TeamJoinRequest> _requests;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IChatAutomationService _chatAutomationService;
    private readonly IValidator<CreateTeamRequest> _createValidator;
    private readonly IValidator<CreateTeamJoinRequest> _joinValidator;

    public TeamService(IRepository<Team> teams, IRepository<TeamMember> members, IRepository<TeamJoinRequest> requests, IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService, IChatAutomationService chatAutomationService, IValidator<CreateTeamRequest> createValidator, IValidator<CreateTeamJoinRequest> joinValidator)
    {
        _teams = teams;
        _members = members;
        _requests = requests;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _chatAutomationService = chatAutomationService;
        _createValidator = createValidator;
        _joinValidator = joinValidator;
    }

    public async Task<PagedResult<TeamListItemResponse>> GetTeamsAsync(TeamQueryRequest request, CancellationToken cancellationToken = default)
    {
        var query = _teams.Query().AsNoTracking().Include(x => x.CaptainUser).Where(x => x.IsRecruiting || true);
        if (!string.IsNullOrWhiteSpace(request.SportType)) query = query.Where(x => x.SportType == request.SportType);
        if (!string.IsNullOrWhiteSpace(request.City)) query = query.Where(x => x.City == request.City);
        if (!string.IsNullOrWhiteSpace(request.District)) query = query.Where(x => x.District == request.District);
        if (!string.IsNullOrWhiteSpace(request.Search)) query = query.Where(x => x.Name.Contains(request.Search));
        if (request.IsRecruiting.HasValue) query = query.Where(x => x.IsRecruiting == request.IsRecruiting.Value);
        if (!string.IsNullOrWhiteSpace(request.Level))
        {
            var level = EnumParser.ParseOrThrow<TeamLevel>(request.Level, "Level");
            query = query.Where(x => x.Level == level);
        }

        var total = await query.CountAsync(cancellationToken);
        var items = await query.OrderByDescending(x => x.CreatedAt)
            .Skip((request.Page - 1) * request.PageSize)
            .Take(request.PageSize)
            .Select(x => new TeamListItemResponse
            {
                Id = x.Id,
                Name = x.Name,
                SportType = x.SportType,
                City = x.City,
                District = x.District,
                CaptainName = x.CaptainUser.FullName,
                PlayerCount = x.PlayerCount,
                MaxPlayerCount = x.MaxPlayerCount,
                Level = x.Level.ToString(),
                OpenPositions = x.OpenPositions,
                LogoUrl = x.LogoUrl,
                IsRecruiting = x.IsRecruiting
            }).ToListAsync(cancellationToken);

        return new PagedResult<TeamListItemResponse> { Items = items, Page = request.Page, PageSize = request.PageSize, TotalCount = total };
    }

    public async Task<TeamDetailResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var team = await _teams.Query().AsNoTracking()
            .Include(x => x.CaptainUser)
            .Include(x => x.Members).ThenInclude(x => x.User)
            .FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Takim bulunamadi.");

        return new TeamDetailResponse
        {
            Id = team.Id,
            Name = team.Name,
            Description = team.Description,
            LogoUrl = team.LogoUrl,
            SportType = team.SportType,
            City = team.City,
            District = team.District,
            CaptainName = team.CaptainUser.FullName,
            PlayerCount = team.PlayerCount,
            MaxPlayerCount = team.MaxPlayerCount,
            Level = team.Level.ToString(),
            OpenPositions = team.OpenPositions,
            Members = team.Members.Select(x => new TeamMemberResponse
            {
                UserId = x.UserId,
                FullName = x.User.FullName,
                AvatarUrl = x.User.AvatarUrl,
                Role = x.Role.ToString(),
                JoinedAt = x.JoinedAt
            }).ToList(),
            IsRecruiting = team.IsRecruiting
        };
    }

    public async Task<TeamDetailResponse> CreateAsync(CreateTeamRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_createValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);

        var team = new Team
        {
            CaptainUserId = userId,
            Name = request.Name,
            Description = request.Description,
            LogoUrl = request.LogoUrl,
            SportType = request.SportType,
            City = request.City,
            District = request.District,
            Level = EnumParser.ParseOrThrow<TeamLevel>(request.Level, "Level"),
            PlayerCount = 1,
            MaxPlayerCount = request.MaxPlayerCount,
            IsRecruiting = true,
            OpenPositions = request.OpenPositions
        };

        await _teams.AddAsync(team, cancellationToken);
        await _members.AddAsync(new TeamMember
        {
            TeamId = team.Id,
            UserId = userId,
            Role = TeamMemberRole.Captain,
            JoinedAt = DateTime.UtcNow
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _chatAutomationService.CreateTeamChatRoomAsync(team.Id, userId, team.Name, cancellationToken);
        return await GetByIdAsync(team.Id, cancellationToken);
    }

    public async Task JoinRequestAsync(Guid id, CreateTeamJoinRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_joinValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var team = await _teams.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Takim bulunamadi.");

        if (await _members.Query().AnyAsync(x => x.TeamId == id && x.UserId == userId, cancellationToken))
        {
            throw new BusinessException("Bu takimin zaten uyesisiniz.");
        }

        if (await _requests.Query().AnyAsync(x => x.TeamId == id && x.UserId == userId && x.Status == JoinRequestStatus.Pending, cancellationToken))
        {
            throw new BusinessException("Bekleyen basvurunuz var.");
        }

        await _requests.AddAsync(new TeamJoinRequest
        {
            TeamId = id,
            UserId = userId,
            Message = request.Message,
            PreferredPosition = request.PreferredPosition,
            Status = JoinRequestStatus.Pending
        }, cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task ApproveMemberAsync(Guid id, Guid requestId, CancellationToken cancellationToken = default)
    {
        await ChangeJoinRequestStatusAsync(id, requestId, true, cancellationToken);
    }

    public async Task RejectMemberAsync(Guid id, Guid requestId, CancellationToken cancellationToken = default)
    {
        await ChangeJoinRequestStatusAsync(id, requestId, false, cancellationToken);
    }

    private async Task ChangeJoinRequestStatusAsync(Guid teamId, Guid requestId, bool approve, CancellationToken cancellationToken)
    {
        var userId = RequireUserId(_currentUserService);
        var team = await _teams.GetByIdAsync(teamId, cancellationToken) ?? throw new NotFoundException("Takim bulunamadi.");
        if (team.CaptainUserId != userId && !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Bu takim icin yetkiniz yok.");
        }

        var request = await _requests.GetByIdAsync(requestId, cancellationToken) ?? throw new NotFoundException("Basvuru bulunamadi.");
        if (request.TeamId != teamId) throw new BusinessException("Basvuru bu takima ait degil.");

        if (approve)
        {
            if (team.PlayerCount >= team.MaxPlayerCount)
            {
                throw new BusinessException("Takim dolu.");
            }

            request.Status = JoinRequestStatus.Approved;
            team.PlayerCount += 1;
            await _members.AddAsync(new TeamMember
            {
                TeamId = team.Id,
                UserId = request.UserId,
                Role = TeamMemberRole.Player,
                JoinedAt = DateTime.UtcNow
            }, cancellationToken);
            _teams.Update(team);
        }
        else
        {
            request.Status = JoinRequestStatus.Rejected;
        }

        request.RespondedAt = DateTime.UtcNow;
        _requests.Update(request);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        if (approve)
        {
            await _chatAutomationService.AddUserToTeamChatAsync(teamId, request.UserId, cancellationToken);
        }
    }
}

public sealed class VenueService : ServiceBase, IVenueService
{
    private readonly IRepository<Venue> _venues;
    private readonly IRepository<VenueSlot> _slots;
    private readonly IRepository<VenueFavorite> _favorites;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IFileStorageService _fileStorageService;
    private readonly IValidator<CreateVenueRequest> _venueValidator;
    private readonly IValidator<CreateVenueSlotRequest> _slotValidator;

    public VenueService(IRepository<Venue> venues, IRepository<VenueSlot> slots, IRepository<VenueFavorite> favorites, IUnitOfWork unitOfWork, ICurrentUserService currentUserService,
        IFileStorageService fileStorageService, IValidator<CreateVenueRequest> venueValidator, IValidator<CreateVenueSlotRequest> slotValidator)
    {
        _venues = venues;
        _slots = slots;
        _favorites = favorites;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _fileStorageService = fileStorageService;
        _venueValidator = venueValidator;
        _slotValidator = slotValidator;
    }

    public async Task<PagedResult<VenueListItemResponse>> GetVenuesAsync(VenueQueryRequest request, CancellationToken cancellationToken = default)
    {
        var query = _venues.Query()
            .AsNoTracking()
            .Include(x => x.Slots)
            .Where(x => x.IsActive && x.ApprovalStatus == VenueApprovalStatus.Approved);
        if (!string.IsNullOrWhiteSpace(request.Type))
        {
            var type = EnumParser.ParseOrThrow<VenueType>(request.Type, "Type");
            query = query.Where(x => x.Type == type);
        }
        if (!string.IsNullOrWhiteSpace(request.City)) query = query.Where(x => x.City == request.City);
        if (!string.IsNullOrWhiteSpace(request.District)) query = query.Where(x => x.District == request.District);
        if (request.MinPrice.HasValue) query = query.Where(x => x.PricePerHour >= request.MinPrice.Value);
        if (request.MaxPrice.HasValue) query = query.Where(x => x.PricePerHour <= request.MaxPrice.Value);
        if (!string.IsNullOrWhiteSpace(request.Search)) query = query.Where(x => x.Name.Contains(request.Search) || x.Address.Contains(request.Search));
        if (request.HasAvailableSlot == true) query = query.Where(x => x.Slots.Any(s => s.IsAvailable && !s.IsReserved));
        if (request.SlotDate.HasValue)
        {
            var slotDate = request.SlotDate.Value.Date;
            var slotStart = DateTime.SpecifyKind(slotDate.Add(request.SlotStartTime ?? TimeSpan.Zero), DateTimeKind.Utc);
            var slotEnd = DateTime.SpecifyKind(slotDate.Add(request.SlotEndTime ?? TimeSpan.FromDays(1)), DateTimeKind.Utc);
            query = query.Where(x => x.Slots.Any(s =>
                s.StartTime >= slotStart &&
                s.EndTime <= slotEnd &&
                s.IsAvailable &&
                !s.IsReserved));
        }

        var today = DateTime.UtcNow.Date;
        List<VenueListItemResponse> items;
        int total;
        if (request.Latitude.HasValue && request.Longitude.HasValue)
        {
            var radiusKm = request.RadiusKm.GetValueOrDefault(25m);
            var latitude = request.Latitude.Value;
            var longitude = request.Longitude.Value;
            var latitudeDelta = radiusKm / 111m;
            var longitudeDelta = radiusKm / (decimal)(111d * Math.Cos((double)latitude * Math.PI / 180d));

            var candidates = await query
                .Where(x => x.Latitude >= latitude - latitudeDelta && x.Latitude <= latitude + latitudeDelta &&
                            x.Longitude >= longitude - longitudeDelta && x.Longitude <= longitude + longitudeDelta)
                .Take(250)
                .Select(x => new VenueListItemResponse
                {
                    Id = x.Id,
                    Name = x.Name,
                    Type = x.Type.ToString(),
                    City = x.City,
                    District = x.District,
                    Address = x.Address,
                    Latitude = x.Latitude,
                    Longitude = x.Longitude,
                    ImageUrl = x.ImageUrl,
                    Rating = x.Rating,
                    PricePerHour = x.PricePerHour,
                    HasAvailableSlotToday = x.Slots.Any(s => s.StartTime.Date == today && s.IsAvailable && !s.IsReserved),
                    DistanceKm = CalculateDistanceKm(latitude, longitude, x.Latitude, x.Longitude),
                    ApprovalStatus = x.ApprovalStatus.ToString(),
                    IsVerified = x.ApprovalStatus == VenueApprovalStatus.Approved,
                    HasOwnershipProof = false
                }).ToListAsync(cancellationToken);

            var filtered = candidates
                .Where(x => !x.DistanceKm.HasValue || x.DistanceKm.Value <= radiusKm)
                .ToList();
            filtered = request.SortByDistance == true
                ? filtered.OrderBy(x => x.DistanceKm ?? decimal.MaxValue).ThenBy(x => x.Name).ToList()
                : filtered.OrderBy(x => x.Name).ToList();
            total = filtered.Count;
            items = filtered.Skip((request.Page - 1) * request.PageSize).Take(request.PageSize).ToList();
        }
        else
        {
            total = await query.CountAsync(cancellationToken);
            items = await query.OrderBy(x => x.Name)
                .Skip((request.Page - 1) * request.PageSize)
                .Take(request.PageSize)
                .Select(x => new VenueListItemResponse
                {
                    Id = x.Id,
                    Name = x.Name,
                    Type = x.Type.ToString(),
                    City = x.City,
                    District = x.District,
                    Address = x.Address,
                    Latitude = x.Latitude,
                    Longitude = x.Longitude,
                    ImageUrl = x.ImageUrl,
                    Rating = x.Rating,
                    PricePerHour = x.PricePerHour,
                    HasAvailableSlotToday = x.Slots.Any(s => s.StartTime.Date == today && s.IsAvailable && !s.IsReserved),
                    ApprovalStatus = x.ApprovalStatus.ToString(),
                    IsVerified = x.ApprovalStatus == VenueApprovalStatus.Approved,
                    HasOwnershipProof = false
                }).ToListAsync(cancellationToken);
        }

        if (_currentUserService.UserId.HasValue)
        {
            var favoriteIds = await _favorites.Query().AsNoTracking()
                .Where(x => x.UserId == _currentUserService.UserId.Value && items.Select(i => i.Id).Contains(x.VenueId))
                .Select(x => x.VenueId)
                .ToListAsync(cancellationToken);
            foreach (var item in items)
            {
                item.IsFavoriteByCurrentUser = favoriteIds.Contains(item.Id);
            }
        }

        return new PagedResult<VenueListItemResponse> { Items = items, Page = request.Page, PageSize = request.PageSize, TotalCount = total };
    }

    public async Task<VenueDetailResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var venue = await _venues.Query().AsNoTracking().Include(x => x.Slots).FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Mekan bulunamadi.");
        var isOwner = _currentUserService.UserId.HasValue && venue.OwnerUserId == _currentUserService.UserId.Value;
        var isAdmin = string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase);
        if (!isOwner && !isAdmin && (!venue.IsActive || venue.ApprovalStatus != VenueApprovalStatus.Approved))
        {
            throw new NotFoundException("Mekan bulunamadi.");
        }

        var response = new VenueDetailResponse
        {
            Id = venue.Id,
            Name = venue.Name,
            Type = venue.Type.ToString(),
            Description = venue.Description,
            City = venue.City,
            District = venue.District,
            Address = venue.Address,
            Latitude = venue.Latitude,
            Longitude = venue.Longitude,
            ImageUrl = venue.ImageUrl,
            GalleryImageUrls = DeserializeList(venue.GalleryImageUrls),
            Amenities = DeserializeList(venue.Amenities),
            Rules = DeserializeList(venue.Rules),
            Rating = venue.Rating,
            PricePerHour = venue.PricePerHour,
            AvailableSlots = venue.ApprovalStatus == VenueApprovalStatus.Approved
                ? venue.Slots.Where(x => x.IsAvailable).OrderBy(x => x.StartTime).Select(MapSlot).ToList()
                : Array.Empty<VenueSlotResponse>(),
            ApprovalStatus = venue.ApprovalStatus.ToString(),
            IsVerified = venue.ApprovalStatus == VenueApprovalStatus.Approved,
            HasOwnershipProof = (isOwner || isAdmin) && !string.IsNullOrWhiteSpace(venue.OwnershipProofUrl),
            OwnershipProofUrl = (isOwner || isAdmin) && !string.IsNullOrWhiteSpace(venue.OwnershipProofUrl)
                ? BuildOwnershipProofDownloadUrl(venue.Id)
                : null,
            OwnershipProofFileName = isOwner || isAdmin ? venue.OwnershipProofFileName : null,
            OwnershipProofDocumentType = isOwner || isAdmin ? venue.OwnershipProofDocumentType : null,
            OwnershipProofExpiresAt = isOwner || isAdmin ? venue.OwnershipProofExpiresAt : null,
            VerificationNote = isOwner || isAdmin ? venue.VerificationNote : null,
            SubmittedForReviewAt = isOwner || isAdmin ? venue.SubmittedForReviewAt : null,
            ApprovedAt = isOwner || isAdmin ? venue.ApprovedAt : null,
            RejectedAt = isOwner || isAdmin ? venue.RejectedAt : null
        };
        response.IsFavoriteByCurrentUser = _currentUserService.UserId.HasValue &&
            await _favorites.Query().AnyAsync(x => x.VenueId == venue.Id && x.UserId == _currentUserService.UserId.Value, cancellationToken);
        return response;
    }

    public async Task<VenueDetailResponse> SetFavoriteAsync(Guid id, bool isFavorite, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        _ = await GetByIdAsync(id, cancellationToken);
        var existing = await _favorites.Query().FirstOrDefaultAsync(x => x.VenueId == id && x.UserId == userId, cancellationToken);
        if (isFavorite && existing is null)
        {
            await _favorites.AddAsync(new VenueFavorite { VenueId = id, UserId = userId }, cancellationToken);
        }
        else if (!isFavorite && existing is not null)
        {
            _favorites.Delete(existing);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await GetByIdAsync(id, cancellationToken);
    }

    public async Task<VenueDetailResponse> CreateAsync(CreateVenueRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_venueValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);

        var venue = new Venue
        {
            OwnerUserId = userId,
            Name = request.Name,
            Type = EnumParser.ParseOrThrow<VenueType>(request.Type, "Type"),
            Description = request.Description,
            City = request.City,
            District = request.District,
            Address = request.Address,
            Latitude = request.Latitude,
            Longitude = request.Longitude,
            ImageUrl = request.ImageUrl,
            GalleryImageUrls = SerializeList(request.GalleryImageUrls),
            Amenities = SerializeList(request.Amenities),
            Rules = SerializeList(request.Rules),
            PricePerHour = request.PricePerHour,
            ApprovalStatus = VenueApprovalStatus.Draft,
            IsActive = false
        };

        await _venues.AddAsync(venue, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await GetByIdAsync(venue.Id, cancellationToken);
    }

    public async Task<VenueDetailResponse> UpdateAsync(Guid id, CreateVenueRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_venueValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var venue = await _venues.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Mekan bulunamadi.");

        if (venue.OwnerUserId != userId && !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Bu mekani guncelleyemezsiniz.");
        }

        venue.Name = request.Name;
        venue.Type = EnumParser.ParseOrThrow<VenueType>(request.Type, "Type");
        venue.Description = request.Description;
        venue.City = request.City;
        venue.District = request.District;
        venue.Address = request.Address;
        venue.Latitude = request.Latitude;
        venue.Longitude = request.Longitude;
        venue.ImageUrl = request.ImageUrl;
        venue.GalleryImageUrls = SerializeList(request.GalleryImageUrls);
        venue.Amenities = SerializeList(request.Amenities);
        venue.Rules = SerializeList(request.Rules);
        venue.PricePerHour = request.PricePerHour;
        if (!string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            venue.ApprovalStatus = string.IsNullOrWhiteSpace(venue.OwnershipProofUrl) ? VenueApprovalStatus.Draft : VenueApprovalStatus.PendingReview;
            venue.SubmittedForReviewAt = string.IsNullOrWhiteSpace(venue.OwnershipProofUrl) ? null : DateTime.UtcNow;
            venue.IsActive = false;
        }
        _venues.Update(venue);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await GetByIdAsync(id, cancellationToken);
    }

    public async Task<(string StorageUrl, string FileName)> GetOwnershipProofAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var venue = await _venues.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Mekan bulunamadi.");
        var isAdmin = string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase);
        if (venue.OwnerUserId != userId && !isAdmin)
        {
            throw new ForbiddenException("Bu mekanin kanit belgesini goremezsiniz.");
        }

        if (string.IsNullOrWhiteSpace(venue.OwnershipProofUrl))
        {
            throw new NotFoundException("Mekan kanit belgesi bulunamadi.");
        }

        return (venue.OwnershipProofUrl, venue.OwnershipProofFileName ?? "ownership-proof");
    }

    public async Task<VenueDetailResponse> UploadOwnershipProofAsync(Guid id, Stream stream, string fileName, string contentType, string? documentType = null, DateTime? expiresAt = null, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var venue = await _venues.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Mekan bulunamadi.");
        var isAdmin = string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase);
        if (venue.OwnerUserId != userId && !isAdmin)
        {
            throw new ForbiddenException("Bu mekan icin kanit yukleyemezsiniz.");
        }

        if (!IsAllowedProofContentType(contentType))
        {
            throw new BusinessException("Kanıt dosyasi jpg, png veya pdf olmalidir.");
        }

        var proofUrl = await _fileStorageService.SaveAsync(stream, fileName, "venue-proofs", contentType, cancellationToken)
            ?? throw new BusinessException("Kanıt dosyasi yuklenemedi.");
        venue.OwnershipProofUrl = proofUrl;
        venue.OwnershipProofFileName = fileName;
        venue.OwnershipProofDocumentType = string.IsNullOrWhiteSpace(documentType) ? "OwnershipProof" : documentType.Trim();
        venue.OwnershipProofExpiresAt = expiresAt?.ToUniversalTime();
        venue.ApprovalStatus = VenueApprovalStatus.PendingReview;
        venue.SubmittedForReviewAt = DateTime.UtcNow;
        venue.ApprovedAt = null;
        venue.ApprovedByUserId = null;
        venue.RejectedAt = null;
        venue.RejectedByUserId = null;
        venue.VerificationNote = null;
        venue.IsActive = false;
        _venues.Update(venue);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await GetByIdAsync(id, cancellationToken);
    }

    public async Task<IReadOnlyCollection<VenueSlotResponse>> GetAvailabilityAsync(Guid id, VenueAvailabilityQueryRequest request, CancellationToken cancellationToken = default)
    {
        if (!await _venues.Query().AnyAsync(x => x.Id == id && x.IsActive && x.ApprovalStatus == VenueApprovalStatus.Approved, cancellationToken))
        {
            throw new NotFoundException("Mekan bulunamadi.");
        }

        var date = request.Date?.Date ?? DateTime.UtcNow.Date;
        return await _slots.Query().AsNoTracking()
            .Where(x => x.VenueId == id && x.StartTime.Date == date)
            .OrderBy(x => x.StartTime)
            .Select(x => MapSlot(x))
            .ToListAsync(cancellationToken);
    }

    public async Task<IReadOnlyCollection<VenueSlotResponse>> CreateSlotAsync(Guid id, CreateVenueSlotRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_slotValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var venue = await _venues.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Mekan bulunamadi.");
        if (!venue.IsActive || venue.ApprovalStatus != VenueApprovalStatus.Approved)
        {
            throw new BusinessException("Bu mekan onaylanmadan slot olusturulamaz.");
        }
        if (venue.OwnerUserId != userId && !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Bu mekan icin yetkiniz yok.");
        }

        var hasConflict = await _slots.Query().AnyAsync(x =>
            x.VenueId == id &&
            request.StartTime < x.EndTime &&
            request.EndTime > x.StartTime, cancellationToken);
        if (hasConflict)
        {
            throw new BusinessException("Bu zaman araliginda cakisan slot var.");
        }

        await _slots.AddAsync(new VenueSlot
        {
            VenueId = id,
            StartTime = request.StartTime.ToUniversalTime(),
            EndTime = request.EndTime.ToUniversalTime(),
            Price = request.Price,
            IsAvailable = true,
            IsReserved = false
        }, cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await GetAvailabilityAsync(id, new VenueAvailabilityQueryRequest { Date = request.StartTime }, cancellationToken);
    }

    private static VenueSlotResponse MapSlot(VenueSlot slot) => new()
    {
        Id = slot.Id,
        StartTime = slot.StartTime,
        EndTime = slot.EndTime,
        Price = slot.Price,
        IsAvailable = slot.IsAvailable,
        IsReserved = slot.IsReserved
    };

    private static bool IsAllowedProofContentType(string contentType)
        => contentType.Equals("image/jpeg", StringComparison.OrdinalIgnoreCase)
           || contentType.Equals("image/png", StringComparison.OrdinalIgnoreCase)
           || contentType.Equals("application/pdf", StringComparison.OrdinalIgnoreCase);

    private static string BuildOwnershipProofDownloadUrl(Guid venueId)
        => $"/api/venues/{venueId}/ownership-proof";

    private static string SerializeList(IReadOnlyCollection<string> values)
        => JsonSerializer.Serialize(values.Where(x => !string.IsNullOrWhiteSpace(x)).Select(x => x.Trim()).Distinct().ToArray());

    private static IReadOnlyCollection<string> DeserializeList(string? value)
        => string.IsNullOrWhiteSpace(value)
            ? Array.Empty<string>()
            : JsonSerializer.Deserialize<string[]>(value) ?? Array.Empty<string>();

    private static decimal CalculateDistanceKm(decimal originLatitude, decimal originLongitude, decimal destinationLatitude, decimal destinationLongitude)
    {
        const double earthRadiusKm = 6371d;
        var lat1 = ToRadians((double)originLatitude);
        var lon1 = ToRadians((double)originLongitude);
        var lat2 = ToRadians((double)destinationLatitude);
        var lon2 = ToRadians((double)destinationLongitude);

        var dLat = lat2 - lat1;
        var dLon = lon2 - lon1;
        var a = Math.Sin(dLat / 2d) * Math.Sin(dLat / 2d) +
                Math.Cos(lat1) * Math.Cos(lat2) *
                Math.Sin(dLon / 2d) * Math.Sin(dLon / 2d);
        var c = 2d * Math.Atan2(Math.Sqrt(a), Math.Sqrt(1d - a));
        return Math.Round((decimal)(earthRadiusKm * c), 1);
    }

    private static double ToRadians(double angle) => angle * Math.PI / 180d;
}
