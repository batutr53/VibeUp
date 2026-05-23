using VibeUp.Application.Abstractions;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Common.Models;
using VibeUp.Contracts.Responses;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using FluentValidation;
using Mapster;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Logging;

namespace VibeUp.Application.Services;

public sealed class ReservationService : ServiceBase, IReservationService
{
    private readonly IRepository<Reservation> _reservations;
    private readonly IRepository<Venue> _venues;
    private readonly IRepository<VenueSlot> _slots;
    private readonly IRepository<PaymentTransaction> _payments;
    private readonly IRepository<Notification> _notifications;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly INotificationSender _notificationSender;
    private readonly IValidator<CreateReservationRequest> _validator;

    public ReservationService(IRepository<Reservation> reservations, IRepository<Venue> venues, IRepository<VenueSlot> slots,
        IRepository<PaymentTransaction> payments, IRepository<Notification> notifications, IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService, IDateTimeProvider dateTimeProvider, INotificationSender notificationSender, IValidator<CreateReservationRequest> validator)
    {
        _reservations = reservations;
        _venues = venues;
        _slots = slots;
        _payments = payments;
        _notifications = notifications;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
        _notificationSender = notificationSender;
        _validator = validator;
    }

    public async Task<PagedResult<ReservationResponse>> GetMyReservationsAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var query = BuildReservationQuery();
        if (!string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            query = query.Where(x => x.UserId == userId);
        }

        var total = await query.CountAsync(cancellationToken);
        var items = await query.OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .Select(MapReservation())
            .ToListAsync(cancellationToken);

        return new PagedResult<ReservationResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task<ReservationResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var query = BuildReservationQuery();
        if (!string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            query = query.Where(x => x.UserId == userId);
        }

        var item = await query.Where(x => x.Id == id).Select(MapReservation()).FirstOrDefaultAsync(cancellationToken)
            ?? throw new NotFoundException("Rezervasyon bulunamadi.");
        return item;
    }

    public async Task<ReservationResponse> CreateAsync(CreateReservationRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_validator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);

        if (!await _venues.Query().AnyAsync(x => x.Id == request.VenueId, cancellationToken))
        {
            throw new BusinessException("Mekan bulunamadi.");
        }

        var slot = await _slots.Query().FirstOrDefaultAsync(x => x.Id == request.SlotId && x.VenueId == request.VenueId, cancellationToken)
            ?? throw new NotFoundException("Slot bulunamadi.");

        if (!slot.IsAvailable || slot.IsReserved)
        {
            throw new BusinessException("Slot musait degil.");
        }

        if (await _reservations.Query().AnyAsync(x => x.SlotId == request.SlotId && x.Status != ReservationStatus.Cancelled, cancellationToken))
        {
            throw new BusinessException("Bu slot zaten rezerve edildi.");
        }

        var total = slot.Price;
        var deposit = Math.Round(total * 0.20m, 2);
        var reservation = new Reservation
        {
            VenueId = request.VenueId,
            SlotId = request.SlotId,
            UserId = userId,
            EventId = request.EventId,
            StartTime = slot.StartTime,
            EndTime = slot.EndTime,
            TotalAmount = total,
            DepositAmount = deposit,
            RemainingAmount = total - deposit,
            Status = ReservationStatus.PendingPayment,
            PaymentStatus = PaymentStatus.Pending
        };

        slot.IsReserved = true;
        slot.IsAvailable = false;
        _slots.Update(slot);
        await _reservations.AddAsync(reservation, cancellationToken);
        await _notifications.AddAsync(new Notification
        {
            UserId = userId,
            Title = "Rezervasyon olustu",
            Body = "Fake odeme onayi bekleniyor.",
            Type = "Reservation"
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(userId, "Rezervasyon olustu", "Fake odeme onayi bekleniyor.", "Reservation", cancellationToken);

        return await GetByIdAsync(reservation.Id, cancellationToken);
    }

    public async Task<ReservationResponse> CancelAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var reservation = await LoadReservationEntityAsync(id, cancellationToken);
        if (reservation.Status is not (ReservationStatus.PendingPayment or ReservationStatus.Confirmed))
        {
            throw new BusinessException("Bu rezervasyon iptal edilemez.");
        }

        reservation.Status = ReservationStatus.Cancelled;
        reservation.CancelledAt = _dateTimeProvider.UtcNow;
        reservation.Slot.IsReserved = false;
        reservation.Slot.IsAvailable = true;
        _reservations.Update(reservation);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await GetByIdAsync(id, cancellationToken);
    }

    public async Task<ReservationResponse> ConfirmFakePaymentAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var reservation = await LoadReservationEntityAsync(id, cancellationToken);
        reservation.PaymentStatus = PaymentStatus.Paid;
        reservation.Status = ReservationStatus.Confirmed;
        reservation.ConfirmedAt = _dateTimeProvider.UtcNow;
        _reservations.Update(reservation);

        await _payments.AddAsync(new PaymentTransaction
        {
            ReservationId = reservation.Id,
            UserId = reservation.UserId,
            Amount = reservation.DepositAmount,
            Status = PaymentStatus.Paid,
            Provider = "FakeProvider",
            ProviderTransactionId = Guid.NewGuid().ToString("N")
        }, cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notifications.AddAsync(new Notification
        {
            UserId = reservation.UserId,
            Title = "Odeme onaylandi",
            Body = $"{reservation.Venue.Name} rezervasyonunuz onaylandi.",
            Type = "Reservation"
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(reservation.UserId, "Odeme onaylandi", $"{reservation.Venue.Name} rezervasyonunuz onaylandi.", "Reservation", cancellationToken);
        return await GetByIdAsync(id, cancellationToken);
    }

    private IQueryable<Reservation> BuildReservationQuery() => _reservations.Query().AsNoTracking().Include(x => x.Venue);

    private static System.Linq.Expressions.Expression<Func<Reservation, ReservationResponse>> MapReservation() => x => new ReservationResponse
    {
        Id = x.Id,
        VenueId = x.VenueId,
        VenueName = x.Venue.Name,
        SlotId = x.SlotId,
        StartTime = x.StartTime,
        EndTime = x.EndTime,
        TotalAmount = x.TotalAmount,
        DepositAmount = x.DepositAmount,
        RemainingAmount = x.RemainingAmount,
        Status = x.Status.ToString(),
        PaymentStatus = x.PaymentStatus.ToString()
    };

    private async Task<Reservation> LoadReservationEntityAsync(Guid id, CancellationToken cancellationToken)
    {
        var userId = RequireUserId(_currentUserService);
        var reservation = await _reservations.Query().Include(x => x.Slot).Include(x => x.Venue).FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Rezervasyon bulunamadi.");

        if (!string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase) && reservation.UserId != userId)
        {
            throw new ForbiddenException("Bu rezervasyona erisemezsiniz.");
        }

        return reservation;
    }
}

public sealed class ReviewService : ServiceBase, IReviewService
{
    private readonly IRepository<Review> _reviews;
    private readonly IRepository<User> _users;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IValidator<CreateReviewRequest> _validator;

    public ReviewService(IRepository<Review> reviews, IRepository<User> users, IUnitOfWork unitOfWork, ICurrentUserService currentUserService, IValidator<CreateReviewRequest> validator)
    {
        _reviews = reviews;
        _users = users;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _validator = validator;
    }

    public async Task<ReviewResponse> CreateAsync(CreateReviewRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_validator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        if (request.ReviewedUserId == userId)
        {
            throw new BusinessException("Kendinize yorum yapamazsiniz.");
        }

        var review = new Review
        {
            ReviewerUserId = userId,
            ReviewedUserId = request.ReviewedUserId,
            VenueId = request.VenueId,
            EventId = request.EventId,
            Rating = request.Rating,
            Comment = request.Comment
        };

        await _reviews.AddAsync(review, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var created = await _reviews.Query().AsNoTracking().Include(x => x.ReviewerUser)
            .FirstAsync(x => x.Id == review.Id, cancellationToken);
        return created.Adapt<ReviewResponse>();
    }

    public async Task<IReadOnlyCollection<ReviewResponse>> GetUserReviewsAsync(Guid userId, CancellationToken cancellationToken = default)
        => (await _reviews.Query().AsNoTracking().Include(x => x.ReviewerUser)
            .Where(x => x.ReviewedUserId == userId)
            .OrderByDescending(x => x.CreatedAt)
            .ToListAsync(cancellationToken)).Adapt<IReadOnlyCollection<ReviewResponse>>();

    public async Task<IReadOnlyCollection<ReviewResponse>> GetVenueReviewsAsync(Guid venueId, CancellationToken cancellationToken = default)
        => (await _reviews.Query().AsNoTracking().Include(x => x.ReviewerUser)
            .Where(x => x.VenueId == venueId)
            .OrderByDescending(x => x.CreatedAt)
            .ToListAsync(cancellationToken)).Adapt<IReadOnlyCollection<ReviewResponse>>();
}

public sealed class ComplaintService : ServiceBase, IComplaintService
{
    private readonly IRepository<Complaint> _complaints;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IValidator<CreateComplaintRequest> _validator;

    public ComplaintService(IRepository<Complaint> complaints, IUnitOfWork unitOfWork, ICurrentUserService currentUserService, IValidator<CreateComplaintRequest> validator)
    {
        _complaints = complaints;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _validator = validator;
    }

    public async Task<ComplaintResponse> CreateAsync(CreateComplaintRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_validator, request, cancellationToken);
        var complaint = new Complaint
        {
            ReporterUserId = RequireUserId(_currentUserService),
            TargetUserId = request.TargetUserId,
            EventId = request.EventId,
            VenueId = request.VenueId,
            Reason = request.Reason,
            Description = request.Description,
            Status = ComplaintStatus.Open
        };

        await _complaints.AddAsync(complaint, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return complaint.Adapt<ComplaintResponse>();
    }
}

public sealed class NotificationService : ServiceBase, INotificationService
{
    private readonly IRepository<Notification> _notifications;
    private readonly IRepository<DeviceToken> _deviceTokens;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    public NotificationService(IRepository<Notification> notifications, IRepository<DeviceToken> deviceTokens, IUnitOfWork unitOfWork, ICurrentUserService currentUserService)
    {
        _notifications = notifications;
        _deviceTokens = deviceTokens;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
    }

    public async Task<PagedResult<NotificationResponse>> GetMineAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var query = _notifications.Query().AsNoTracking().Where(x => x.UserId == userId);
        var total = await query.CountAsync(cancellationToken);
        var items = await query.OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .ToListAsync(cancellationToken);

        return new PagedResult<NotificationResponse>
        {
            Items = items.Adapt<IReadOnlyCollection<NotificationResponse>>(),
            Page = page,
            PageSize = pageSize,
            TotalCount = total
        };
    }

    public async Task MarkAsReadAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var notification = await _notifications.Query().FirstOrDefaultAsync(x => x.Id == id && x.UserId == userId, cancellationToken)
            ?? throw new NotFoundException("Bildirim bulunamadi.");
        notification.IsRead = true;
        _notifications.Update(notification);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task RegisterDeviceTokenAsync(RegisterDeviceTokenRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var existing = await _deviceTokens.Query().FirstOrDefaultAsync(x => x.Token == request.Token, cancellationToken);
        if (existing is null)
        {
            await _deviceTokens.AddAsync(new DeviceToken
            {
                UserId = userId,
                Token = request.Token,
                Platform = request.Platform,
                DeviceName = request.DeviceName,
                IsActive = true,
                LastUsedAt = DateTime.UtcNow
            }, cancellationToken);
        }
        else
        {
            existing.UserId = userId;
            existing.Platform = request.Platform;
            existing.DeviceName = request.DeviceName;
            existing.IsActive = true;
            existing.LastUsedAt = DateTime.UtcNow;
            _deviceTokens.Update(existing);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task RemoveDeviceTokenAsync(RemoveDeviceTokenRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var token = await _deviceTokens.Query().FirstOrDefaultAsync(x => x.Token == request.Token && x.UserId == userId, cancellationToken)
            ?? throw new NotFoundException("Cihaz tokeni bulunamadi.");
        token.IsActive = false;
        _deviceTokens.Update(token);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }
}

public sealed class VenueOwnerService : ServiceBase, IVenueOwnerService
{
    private readonly IRepository<Venue> _venues;
    private readonly IRepository<VenueSlot> _slots;
    private readonly IRepository<Reservation> _reservations;
    private readonly ICurrentUserService _currentUserService;

    public VenueOwnerService(IRepository<Venue> venues, IRepository<VenueSlot> slots, IRepository<Reservation> reservations, ICurrentUserService currentUserService)
    {
        _venues = venues;
        _slots = slots;
        _reservations = reservations;
        _currentUserService = currentUserService;
    }

    public async Task<VenueOwnerDashboardResponse> GetDashboardAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        if (!string.Equals(_currentUserService.Role, nameof(UserRole.VenueOwner), StringComparison.OrdinalIgnoreCase) &&
            !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Venue owner paneline erisiminiz yok.");
        }

        var ownedVenueIds = await _venues.Query()
            .AsNoTracking()
            .Where(x => x.OwnerUserId == userId)
            .Select(x => x.Id)
            .ToListAsync(cancellationToken);

        var today = DateTime.UtcNow.Date;
        var monthStart = new DateTime(today.Year, today.Month, 1);
        var reservations = await _reservations.Query()
            .AsNoTracking()
            .Include(x => x.Venue)
            .Where(x => ownedVenueIds.Contains(x.VenueId))
            .OrderByDescending(x => x.CreatedAt)
            .ToListAsync(cancellationToken);

        var venues = await _venues.Query()
            .AsNoTracking()
            .Include(x => x.Slots)
            .Where(x => x.OwnerUserId == userId)
            .ToListAsync(cancellationToken);

        return new VenueOwnerDashboardResponse
        {
            VenueCount = venues.Count,
            ActiveSlotCount = venues.SelectMany(x => x.Slots).Count(x => x.IsAvailable),
            TodayReservationCount = reservations.Count(x => x.StartTime.Date == today),
            MonthlyRevenueEstimate = reservations
                .Where(x => x.CreatedAt >= monthStart && x.PaymentStatus == PaymentStatus.Paid)
                .Sum(x => x.TotalAmount),
            Venues = venues.Select(x => new VenueOwnerVenueResponse
            {
                Id = x.Id,
                Name = x.Name,
                Type = x.Type.ToString(),
                IsActive = x.IsActive,
                TotalSlots = x.Slots.Count,
                ReservedSlots = x.Slots.Count(s => s.IsReserved),
                PricePerHour = x.PricePerHour
            }).ToList(),
            RecentReservations = reservations.Take(8).Select(x => new VenueOwnerReservationResponse
            {
                Id = x.Id,
                VenueId = x.VenueId,
                VenueName = x.Venue.Name,
                StartTime = x.StartTime,
                EndTime = x.EndTime,
                TotalAmount = x.TotalAmount,
                Status = x.Status.ToString(),
                PaymentStatus = x.PaymentStatus.ToString()
            }).ToList()
        };
    }
}

public sealed class AdminService : ServiceBase, IAdminService
{
    private readonly IRepository<User> _users;
    private readonly IRepository<Event> _events;
    private readonly IRepository<Venue> _venues;
    private readonly IRepository<Reservation> _reservations;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IRepository<EventParticipant> _participants;
    private readonly IRepository<VenueSlot> _slots;

    public AdminService(IRepository<User> users, IRepository<Event> events, IRepository<Venue> venues, IRepository<Reservation> reservations, IRepository<EventParticipant> participants, IRepository<VenueSlot> slots, IUnitOfWork unitOfWork, ICurrentUserService currentUserService)
    {
        _users = users;
        _events = events;
        _venues = venues;
        _reservations = reservations;
        _participants = participants;
        _slots = slots;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
    }

    public async Task<PagedResult<UserResponse>> GetUsersAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var query = _users.Query().AsNoTracking().OrderByDescending(x => x.CreatedAt);
        var total = await query.CountAsync(cancellationToken);
        var items = await query.Skip((page - 1) * pageSize).Take(pageSize).ToListAsync(cancellationToken);
        return new PagedResult<UserResponse> { Items = items.Adapt<IReadOnlyCollection<UserResponse>>(), Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task<PagedResult<EventListItemResponse>> GetEventsAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var query = _events.Query().AsNoTracking().Include(x => x.Category).Include(x => x.OrganizerUser);
        var total = await query.CountAsync(cancellationToken);
        var currentUserId = _currentUserService.UserId;
        var items = await query.OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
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
                IsJoinedByCurrentUser = false
            }).ToListAsync(cancellationToken);
        return new PagedResult<EventListItemResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task<PagedResult<VenueListItemResponse>> GetVenuesAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var query = _venues.Query().AsNoTracking().Include(x => x.Slots);
        var total = await query.CountAsync(cancellationToken);
        var today = DateTime.UtcNow.Date;
        var items = await query.OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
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
                HasAvailableSlotToday = x.Slots.Any(s => s.StartTime.Date == today && s.IsAvailable && !s.IsReserved)
            }).ToListAsync(cancellationToken);
        return new PagedResult<VenueListItemResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task<PagedResult<ReservationResponse>> GetReservationsAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var query = _reservations.Query().AsNoTracking().Include(x => x.Venue);
        var total = await query.CountAsync(cancellationToken);
        var items = await query.OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .Select(x => new ReservationResponse
            {
                Id = x.Id,
                VenueId = x.VenueId,
                VenueName = x.Venue.Name,
                SlotId = x.SlotId,
                StartTime = x.StartTime,
                EndTime = x.EndTime,
                TotalAmount = x.TotalAmount,
                DepositAmount = x.DepositAmount,
                RemainingAmount = x.RemainingAmount,
                Status = x.Status.ToString(),
                PaymentStatus = x.PaymentStatus.ToString()
            }).ToListAsync(cancellationToken);
        return new PagedResult<ReservationResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task ApproveVenueAsync(Guid id, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var venue = await _venues.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Mekan bulunamadi.");
        venue.IsActive = true;
        _venues.Update(venue);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task BlockUserAsync(Guid id, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var user = await _users.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        user.IsActive = false;
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }
}
