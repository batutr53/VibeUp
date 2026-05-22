using VibeUp.Application.Abstractions;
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

namespace VibeUp.Application.Services;

public sealed class EventService : ServiceBase, IEventService
{
    private readonly IRepository<Event> _events;
    private readonly IRepository<Category> _categories;
    private readonly IRepository<EventParticipant> _participants;
    private readonly IRepository<EventSportDetail> _sportDetails;
    private readonly IRepository<Notification> _notifications;
    private readonly IRepository<Venue> _venues;
    private readonly IRepository<User> _users;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IChatAutomationService _chatAutomationService;
    private readonly IValidator<CreateEventRequest> _createValidator;
    private readonly IValidator<UpdateEventRequest> _updateValidator;

    public EventService(IRepository<Event> events, IRepository<Category> categories, IRepository<EventParticipant> participants,
        IRepository<EventSportDetail> sportDetails, IRepository<Notification> notifications, IRepository<Venue> venues,
        IRepository<User> users, IUnitOfWork unitOfWork, ICurrentUserService currentUserService, IDateTimeProvider dateTimeProvider,
        IChatAutomationService chatAutomationService, IValidator<CreateEventRequest> createValidator, IValidator<UpdateEventRequest> updateValidator)
    {
        _events = events;
        _categories = categories;
        _participants = participants;
        _sportDetails = sportDetails;
        _notifications = notifications;
        _venues = venues;
        _users = users;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
        _chatAutomationService = chatAutomationService;
        _createValidator = createValidator;
        _updateValidator = updateValidator;
    }

    public async Task<PagedResult<EventListItemResponse>> GetEventsAsync(EventQueryRequest request, CancellationToken cancellationToken = default)
    {
        var userId = _currentUserService.UserId;
        var query = _events.Query()
            .AsNoTracking()
            .Include(x => x.Category)
            .Include(x => x.OrganizerUser)
            .Include(x => x.Participants)
            .Where(x => x.Status == EventStatus.Published);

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

        var totalCount = await query.CountAsync(cancellationToken);
        var items = await query
            .OrderBy(x => x.StartDate)
            .Skip((request.Page - 1) * request.PageSize)
            .Take(request.PageSize)
            .Select(x => new EventListItemResponse
            {
                Id = x.Id,
                Title = x.Title,
                CategoryName = x.Category.Name,
                CategoryIconName = x.Category.IconName,
                OrganizerName = x.OrganizerUser.FullName,
                OrganizerRating = x.OrganizerUser.Rating,
                City = x.City,
                District = x.District,
                LocationName = x.LocationName,
                StartDate = x.StartDate,
                EndDate = x.EndDate,
                MaxParticipants = x.MaxParticipants,
                CurrentParticipants = x.CurrentParticipants,
                RemainingParticipantCount = x.MaxParticipants - x.CurrentParticipants,
                PricePerPerson = x.PricePerPerson,
                RequiresApproval = x.RequiresApproval,
                Level = x.Level.ToString(),
                Status = x.Status.ToString(),
                IsJoinedByCurrentUser = userId.HasValue && x.Participants.Any(p => p.UserId == userId && p.Status != EventParticipantStatus.Rejected && p.Status != EventParticipantStatus.Cancelled)
            })
            .ToListAsync(cancellationToken);

        return new PagedResult<EventListItemResponse> { Items = items, Page = request.Page, PageSize = request.PageSize, TotalCount = totalCount };
    }

    public async Task<EventDetailResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var evt = await LoadEventDetailQuery().FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Etkinlik bulunamadi.");
        return MapEventDetail(evt);
    }

    public async Task<EventDetailResponse> CreateAsync(CreateEventRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_createValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);

        if (!await _categories.Query().AnyAsync(x => x.Id == request.CategoryId && x.IsActive, cancellationToken))
        {
            throw new BusinessException("Kategori bulunamadi.");
        }

        var evt = new Event
        {
            OrganizerUserId = userId,
            CategoryId = request.CategoryId,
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

        var organizer = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        organizer.CreatedEventCount += 1;
        _users.Update(organizer);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _chatAutomationService.CreateEventChatRoomAsync(evt.Id, userId, evt.Title, cancellationToken);
        return await GetByIdAsync(evt.Id, cancellationToken);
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
        if (evt.Status is EventStatus.Cancelled or EventStatus.Completed) throw new BusinessException("Bu etkinlige katilim kapali.");
        if (evt.CurrentParticipants >= evt.MaxParticipants) throw new BusinessException("Etkinlik dolu.");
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
            Type = "EventJoin"
        }, cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        if (status == EventParticipantStatus.Approved)
        {
            await _chatAutomationService.AddUserToEventChatAsync(id, userId, cancellationToken);
        }

        var refreshed = await _participants.Query().AsNoTracking().Include(x => x.User).FirstAsync(x => x.Id == participant.Id, cancellationToken);
        return MapParticipant(refreshed);
    }

    public async Task CancelJoinAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var participant = await _participants.Query().FirstOrDefaultAsync(x => x.EventId == id && x.UserId == userId, cancellationToken)
            ?? throw new NotFoundException("Katilim bulunamadi.");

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
        .Include(x => x.OrganizerUser)
        .Include(x => x.SportDetail).ThenInclude(x => x!.Venue)
        .Include(x => x.Participants).ThenInclude(x => x.User);

    private static EventParticipantResponse MapParticipant(EventParticipant participant) => new()
    {
        Id = participant.Id,
        UserId = participant.UserId,
        FullName = participant.User.FullName,
        AvatarUrl = participant.User.AvatarUrl,
        Status = participant.Status.ToString(),
        JoinedAt = participant.JoinedAt
    };

    private EventDetailResponse MapEventDetail(Event evt) => new()
    {
        Id = evt.Id,
        Title = evt.Title,
        Description = evt.Description,
        Category = evt.Category.Adapt<CategoryResponse>(),
        Organizer = evt.OrganizerUser.Adapt<UserResponse>(),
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
        SportDetails = evt.SportDetail is null ? null : new SportDetailsResponse
        {
            MatchType = evt.SportDetail.MatchType,
            MissingPlayerCount = evt.SportDetail.MissingPlayerCount,
            SkillLevel = evt.SportDetail.SkillLevel,
            VenueId = evt.SportDetail.VenueId,
            VenueName = evt.SportDetail.Venue?.Name
        },
        Participants = evt.Participants.Select(MapParticipant).ToList()
    };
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
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IValidator<CreateVenueRequest> _venueValidator;
    private readonly IValidator<CreateVenueSlotRequest> _slotValidator;

    public VenueService(IRepository<Venue> venues, IRepository<VenueSlot> slots, IUnitOfWork unitOfWork, ICurrentUserService currentUserService,
        IValidator<CreateVenueRequest> venueValidator, IValidator<CreateVenueSlotRequest> slotValidator)
    {
        _venues = venues;
        _slots = slots;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _venueValidator = venueValidator;
        _slotValidator = slotValidator;
    }

    public async Task<PagedResult<VenueListItemResponse>> GetVenuesAsync(VenueQueryRequest request, CancellationToken cancellationToken = default)
    {
        var query = _venues.Query().AsNoTracking().Include(x => x.Slots).Where(x => x.IsActive);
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

        var total = await query.CountAsync(cancellationToken);
        var today = DateTime.UtcNow.Date;
        var items = await query.OrderBy(x => x.Name)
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
                ImageUrl = x.ImageUrl,
                Rating = x.Rating,
                PricePerHour = x.PricePerHour,
                HasAvailableSlotToday = x.Slots.Any(s => s.StartTime.Date == today && s.IsAvailable && !s.IsReserved)
            }).ToListAsync(cancellationToken);

        return new PagedResult<VenueListItemResponse> { Items = items, Page = request.Page, PageSize = request.PageSize, TotalCount = total };
    }

    public async Task<VenueDetailResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var venue = await _venues.Query().AsNoTracking().Include(x => x.Slots).FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Mekan bulunamadi.");

        return new VenueDetailResponse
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
            Rating = venue.Rating,
            PricePerHour = venue.PricePerHour,
            AvailableSlots = venue.Slots.Where(x => x.IsAvailable).OrderBy(x => x.StartTime).Select(MapSlot).ToList()
        };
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
            PricePerHour = request.PricePerHour,
            IsActive = true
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
        venue.PricePerHour = request.PricePerHour;
        _venues.Update(venue);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await GetByIdAsync(id, cancellationToken);
    }

    public async Task<IReadOnlyCollection<VenueSlotResponse>> GetAvailabilityAsync(Guid id, VenueAvailabilityQueryRequest request, CancellationToken cancellationToken = default)
    {
        if (!await _venues.Query().AnyAsync(x => x.Id == id, cancellationToken))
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
}
