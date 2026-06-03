using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Common.Models;
using VibeUp.Application.Extensions;
using VibeUp.Contracts.Responses;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Common;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using FluentValidation;
using Mapster;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Logging;
using System.Runtime.InteropServices;

namespace VibeUp.Application.Services;

public sealed class ReservationService : ServiceBase, IReservationService
{
    private readonly IRepository<Reservation> _reservations;
    private readonly IRepository<Event> _events;
    private readonly IRepository<Venue> _venues;
    private readonly IRepository<VenueSlot> _slots;
    private readonly IRepository<PaymentTransaction> _payments;
    private readonly IRepository<ReservationHistory> _reservationHistories;
    private readonly IRepository<Notification> _notifications;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly INotificationSender _notificationSender;
    private readonly IValidator<CreateReservationRequest> _validator;

    public ReservationService(IRepository<Reservation> reservations, IRepository<Event> events, IRepository<Venue> venues, IRepository<VenueSlot> slots,
        IRepository<PaymentTransaction> payments, IRepository<ReservationHistory> reservationHistories, IRepository<Notification> notifications, IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService, IDateTimeProvider dateTimeProvider, INotificationSender notificationSender, IValidator<CreateReservationRequest> validator)
    {
        _reservations = reservations;
        _events = events;
        _venues = venues;
        _slots = slots;
        _payments = payments;
        _reservationHistories = reservationHistories;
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

    public async Task<ReservationDetailResponse> GetByIdAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var reservation = await _reservations.Query()
            .AsNoTracking()
            .Include(x => x.Venue)
            .Include(x => x.PaymentTransactions)
            .Include(x => x.History)
            .FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Rezervasyon bulunamadi.");
        var isAdmin = string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase);
        var isCustomer = reservation.UserId == userId;
        var isVenueOwner = reservation.Venue.OwnerUserId == userId;
        if (!isAdmin && !isCustomer && !isVenueOwner)
        {
            throw new ForbiddenException("Bu rezervasyona erisemezsiniz.");
        }
        var refundable = reservation.PaymentTransactions.Any(x => x.Status is PaymentStatus.Paid or PaymentStatus.PartiallyRefunded);
        return new ReservationDetailResponse
        {
            Id = reservation.Id,
            VenueId = reservation.VenueId,
            VenueName = reservation.Venue.Name,
            SlotId = reservation.SlotId,
            EventId = reservation.EventId,
            StartTime = reservation.StartTime,
            EndTime = reservation.EndTime,
            TotalAmount = reservation.TotalAmount,
            DepositAmount = reservation.DepositAmount,
            RemainingAmount = reservation.RemainingAmount,
            Status = reservation.Status.ToString(),
            PaymentStatus = reservation.PaymentStatus.ToString(),
            EntryCode = reservation.EntryCode,
            CheckInQrPayload = BuildCheckInQrPayload(reservation),
            CheckedInAt = reservation.CheckedInAt,
            IsCustomer = isCustomer,
            IsVenueOwner = isVenueOwner,
            CanCancel = reservation.Status is ReservationStatus.PendingPayment or ReservationStatus.Confirmed,
            CanCollectRemainingPayment = isVenueOwner && reservation.Status == ReservationStatus.Confirmed && reservation.RemainingAmount > 0 && refundable,
            CanComplete = isVenueOwner && reservation.Status == ReservationStatus.Confirmed && reservation.RemainingAmount <= 0 && refundable,
            CanMarkNoShow = isVenueOwner && reservation.Status == ReservationStatus.Confirmed && reservation.StartTime <= _dateTimeProvider.UtcNow,
            CanManualRefund = isVenueOwner && refundable,
            CanCheckIn = isVenueOwner && reservation.Status == ReservationStatus.Confirmed && !reservation.CheckedInAt.HasValue,
            CanReview = isCustomer && reservation.Status == ReservationStatus.Completed,
            Payments = reservation.PaymentTransactions.OrderByDescending(x => x.CreatedAt).Select(x => new ReservationPaymentResponse
            {
                Id = x.Id, Amount = x.Amount, Status = x.Status.ToString(), Provider = x.Provider, CreatedAt = x.CreatedAt
            }).ToList(),
            History = reservation.History.OrderByDescending(x => x.CreatedAt).Select(x => new ReservationHistoryResponse
            {
                Id = x.Id, ReservationId = x.ReservationId, UserId = x.UserId, OperationType = x.OperationType,
                Note = x.Note, PreviousStatus = x.PreviousStatus, NewStatus = x.NewStatus, CreatedAt = x.CreatedAt
            }).ToList()
        };
    }

    public async Task<ReservationResponse> CreateAsync(CreateReservationRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_validator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);

        if (!await _venues.Query().AnyAsync(x => x.Id == request.VenueId && x.IsActive && x.ApprovalStatus == VenueApprovalStatus.Approved, cancellationToken))
        {
            throw new BusinessException("Mekan bulunamadi.");
        }

        var slot = await _slots.Query()
            .Include(x => x.Venue)
            .FirstOrDefaultAsync(x => x.Id == request.SlotId && x.VenueId == request.VenueId, cancellationToken)
            ?? throw new NotFoundException("Slot bulunamadi.");

        if (!slot.IsAvailable || slot.IsReserved)
        {
            throw new BusinessException("Slot musait degil.");
        }

        if (await _reservations.Query().AnyAsync(x => x.SlotId == request.SlotId && x.Status != ReservationStatus.Cancelled, cancellationToken))
        {
            throw new BusinessException("Bu slot zaten rezerve edildi.");
        }

        Event? linkedEvent = null;
        if (request.EventId.HasValue)
        {
            linkedEvent = await _events.Query()
                .Include(x => x.SportDetail)
                .FirstOrDefaultAsync(x => x.Id == request.EventId.Value, cancellationToken)
                ?? throw new NotFoundException("Etkinlik bulunamadi.");

            if (linkedEvent.OrganizerUserId != userId && !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
            {
                throw new ForbiddenException("Bu etkinlik icin rezervasyon yapamazsiniz.");
            }

            if (linkedEvent.Status is EventStatus.Cancelled or EventStatus.Completed)
            {
                throw new BusinessException("Kapali etkinlik icin rezervasyon yapilamaz.");
            }

            if (linkedEvent.StartDate < slot.StartTime || linkedEvent.EndDate > slot.EndTime)
            {
                throw new BusinessException("Etkinlik saati secilen slot araliginda olmali.");
            }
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
            PaymentStatus = PaymentStatus.Pending,
            EntryCode = CreateEntryCode()
        };

        slot.IsReserved = true;
        slot.IsAvailable = false;
        if (linkedEvent?.SportDetail is not null)
        {
            linkedEvent.SportDetail.VenueId = request.VenueId;
            linkedEvent.LocationName = slot.Venue?.Name ?? linkedEvent.LocationName;
            linkedEvent.City = slot.Venue?.City ?? linkedEvent.City;
            linkedEvent.District = slot.Venue?.District ?? linkedEvent.District;
            linkedEvent.Latitude = slot.Venue?.Latitude ?? linkedEvent.Latitude;
            linkedEvent.Longitude = slot.Venue?.Longitude ?? linkedEvent.Longitude;
            _events.Update(linkedEvent);
        }
        _slots.Update(slot);
        await _reservations.AddAsync(reservation, cancellationToken);
        await _notifications.AddAsync(new Notification
        {
            UserId = userId,
            Title = "Rezervasyon olustu",
            Body = "Fake odeme onayi bekleniyor.",
            Type = "Reservation",
            DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["reservationId"] = reservation.Id.ToString() })
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            userId,
            "Rezervasyon olustu",
            "Fake odeme onayi bekleniyor.",
            "Reservation",
            new Dictionary<string, string>
            {
                ["reservationId"] = reservation.Id.ToString()
            },
            cancellationToken);

        return await GetByIdAsync(reservation.Id, cancellationToken);
    }

    public async Task<ReservationResponse> CancelAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var reservation = await LoadReservationEntityAsync(id, cancellationToken);
        if (reservation.Status is not (ReservationStatus.PendingPayment or ReservationStatus.Confirmed))
        {
            throw new BusinessException("Bu rezervasyon iptal edilemez.");
        }

        var previousStatus = reservation.Status.ToString();
        reservation.Status = ReservationStatus.Cancelled;
        reservation.CancelledAt = _dateTimeProvider.UtcNow;
        reservation.Slot.IsReserved = false;
        reservation.Slot.IsAvailable = true;
        _reservations.Update(reservation);
        await AddReservationHistoryAsync(reservation.Id, reservation.UserId, "CancelledByCustomer", "Reservation cancelled by customer.", previousStatus, reservation.Status.ToString(), cancellationToken);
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
            ProviderTransactionId = Guid.NewGuid().ToString("N"),
            ProviderResponseJson = """{"success":true,"environment":"sandbox","operation":"deposit-payment"}"""
        }, cancellationToken);
        await AddReservationHistoryAsync(reservation.Id, reservation.UserId, "DepositPaid", "Deposit payment confirmed.", ReservationStatus.PendingPayment.ToString(), reservation.Status.ToString(), cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notifications.AddAsync(new Notification
        {
            UserId = reservation.UserId,
            Title = "Odeme onaylandi",
            Body = $"{reservation.Venue.Name} rezervasyonunuz onaylandi.",
            Type = "Reservation",
            DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["reservationId"] = reservation.Id.ToString() })
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            reservation.UserId,
            "Odeme onaylandi",
            $"{reservation.Venue.Name} rezervasyonunuz onaylandi.",
            "Reservation",
            new Dictionary<string, string>
            {
                ["reservationId"] = reservation.Id.ToString()
            },
            cancellationToken);
        return await GetByIdAsync(id, cancellationToken);
    }

    private IQueryable<Reservation> BuildReservationQuery() => _reservations.Query().AsNoTracking().Include(x => x.Venue);

    private static System.Linq.Expressions.Expression<Func<Reservation, ReservationResponse>> MapReservation() => x => new ReservationResponse
    {
        Id = x.Id,
        VenueId = x.VenueId,
        VenueName = x.Venue.Name,
        SlotId = x.SlotId,
        EventId = x.EventId,
        StartTime = x.StartTime,
        EndTime = x.EndTime,
        TotalAmount = x.TotalAmount,
        DepositAmount = x.DepositAmount,
        RemainingAmount = x.RemainingAmount,
        Status = x.Status.ToString(),
        PaymentStatus = x.PaymentStatus.ToString(),
        EntryCode = x.EntryCode,
        CheckInQrPayload = "vibeup://reservation-check-in/" + x.Id + "?code=" + x.EntryCode,
        CheckedInAt = x.CheckedInAt
    };

    private static string CreateEntryCode() => Guid.NewGuid().ToString("N")[..6].ToUpperInvariant();

    private static string BuildCheckInQrPayload(Reservation reservation)
        => $"vibeup://reservation-check-in/{reservation.Id}?code={reservation.EntryCode}";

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

    private Task AddReservationHistoryAsync(Guid reservationId, Guid? userId, string operationType, string note, string? previousStatus, string? newStatus, CancellationToken cancellationToken)
        => _reservationHistories.AddAsync(new ReservationHistory
        {
            ReservationId = reservationId,
            UserId = userId,
            OperationType = operationType,
            Note = note,
            PreviousStatus = previousStatus,
            NewStatus = newStatus
        }, cancellationToken);
}

public sealed class ReviewService : ServiceBase, IReviewService
{
    private readonly IRepository<Review> _reviews;
    private readonly IRepository<User> _users;
    private readonly IRepository<Venue> _venues;
    private readonly IRepository<Reservation> _reservations;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IValidator<CreateReviewRequest> _validator;

    public ReviewService(
        IRepository<Review> reviews, 
        IRepository<User> users, 
        IRepository<Venue> venues,
        IRepository<Reservation> reservations,
        IUnitOfWork unitOfWork, 
        ICurrentUserService currentUserService, 
        IValidator<CreateReviewRequest> validator)
    {
        _reviews = reviews;
        _users = users;
        _venues = venues;
        _reservations = reservations;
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

        if (request.VenueId.HasValue)
        {
            if (!request.ReservationId.HasValue)
            {
                throw new BusinessException("Mekan degerlendirmesi icin tamamlanmis rezervasyon secilmelidir.");
            }

            var hasCompletedReservation = await _reservations.Query().AnyAsync(x =>
                x.Id == request.ReservationId.Value &&
                x.UserId == userId &&
                x.VenueId == request.VenueId.Value &&
                x.Status == ReservationStatus.Completed, cancellationToken);
            if (!hasCompletedReservation)
            {
                throw new BusinessException("Yalnizca tamamlanmis kendi rezervasyonunuz icin mekan degerlendirmesi yapabilirsiniz.");
            }
            if (await _reviews.Query().AnyAsync(x => x.ReservationId == request.ReservationId.Value && x.ReviewerUserId == userId, cancellationToken))
            {
                throw new BusinessException("Bu rezervasyon icin daha once degerlendirme yaptiniz.");
            }
        }

        var review = new Review
        {
            ReviewerUserId = userId,
            ReviewedUserId = request.ReviewedUserId,
            VenueId = request.VenueId,
            EventId = request.EventId,
            ReservationId = request.ReservationId,
            Rating = request.Rating,
            Comment = request.Comment
        };

        await _reviews.AddAsync(review, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        if (request.VenueId.HasValue)
        {
            var venue = await _venues.GetByIdAsync(request.VenueId.Value, cancellationToken);
            if (venue != null)
            {
                var average = await _reviews.Query()
                    .Where(x => x.VenueId == request.VenueId.Value)
                    .AverageAsync(x => x.Rating, cancellationToken);
                venue.Rating = (decimal)average;
                _venues.Update(venue);
            }
        }

        if (request.ReviewedUserId.HasValue)
        {
            var user = await _users.GetByIdAsync(request.ReviewedUserId.Value, cancellationToken);
            if (user != null)
            {
                var average = await _reviews.Query()
                    .Where(x => x.ReviewedUserId == request.ReviewedUserId.Value)
                    .AverageAsync(x => x.Rating, cancellationToken);
                user.Rating = (decimal)average;
                _users.Update(user);
            }
        }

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
    private readonly IRepository<Notification> _notifications;
    private readonly IRepository<AdminAuditLog> _auditLogs;
    private readonly INotificationSender _notificationSender;
    private readonly IValidator<CreateComplaintRequest> _validator;

    public ComplaintService(
        IRepository<Complaint> complaints,
        IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService,
        IRepository<Notification> notifications,
        IRepository<AdminAuditLog> auditLogs,
        INotificationSender notificationSender,
        IValidator<CreateComplaintRequest> validator)
    {
        _complaints = complaints;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _notifications = notifications;
        _auditLogs = auditLogs;
        _notificationSender = notificationSender;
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
            PostId = request.PostId,
            PostCommentId = request.PostCommentId,
            ClubId = request.ClubId,
            ChatRoomId = request.ChatRoomId,
            ChatMessageId = request.ChatMessageId,
            TargetType = EnumParser.ParseOrDefault(request.TargetType, ReportTargetType.User),
            Reason = request.Reason,
            Description = request.Description,
            Status = ComplaintStatus.Open
        };

        await _complaints.AddAsync(complaint, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await MapComplaintAsync(complaint.Id, cancellationToken);
    }

    public async Task<PagedResult<ComplaintResponse>> GetForAdminAsync(int page, int pageSize, string? status = null, string? targetType = null, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var query = _complaints.Query().AsNoTracking();
        if (!string.IsNullOrWhiteSpace(status) && Enum.TryParse<ComplaintStatus>(status, true, out var parsedStatus))
        {
            query = query.Where(x => x.Status == parsedStatus);
        }
        if (!string.IsNullOrWhiteSpace(targetType) && Enum.TryParse<ReportTargetType>(targetType, true, out var parsedTargetType))
        {
            query = query.Where(x => x.TargetType == parsedTargetType);
        }

        var total = await query.CountAsync(cancellationToken);
        var ids = await query
            .OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .Select(x => x.Id)
            .ToListAsync(cancellationToken);

        var items = new List<ComplaintResponse>();
        foreach (var id in ids)
        {
            items.Add(await MapComplaintAsync(id, cancellationToken));
        }

        return new PagedResult<ComplaintResponse>
        {
            Items = items,
            Page = page,
            PageSize = pageSize,
            TotalCount = total
        };
    }

    public async Task<ComplaintResponse> GetByIdForAdminAsync(Guid id, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        return await MapComplaintAsync(id, cancellationToken);
    }

    public async Task<ComplaintResponse> UpdateStatusForAdminAsync(Guid id, UpdateComplaintStatusRequest request, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var complaint = await _complaints.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Sikayet bulunamadi.");
        var previousStatus = complaint.Status.ToString();
        complaint.Status = EnumParser.ParseOrThrow<ComplaintStatus>(request.Status, "Status");
        complaint.UpdatedAt = DateTime.UtcNow;
        _complaints.Update(complaint);
        await _auditLogs.AddAsync(new AdminAuditLog
        {
            AdminUserId = RequireUserId(_currentUserService),
            Action = "ComplaintStatusUpdated",
            TargetType = "Complaint",
            TargetId = complaint.Id,
            Summary = $"Sikayet durumu {previousStatus} -> {complaint.Status} olarak guncellendi.",
            Reason = string.IsNullOrWhiteSpace(request.Note) ? null : request.Note.Trim()
        }, cancellationToken);

        if (complaint.Status is ComplaintStatus.Resolved or ComplaintStatus.Rejected)
        {
            var title = complaint.Status == ComplaintStatus.Resolved ? "Sikayetin incelendi" : "Sikayetin kapatildi";
            var body = string.IsNullOrWhiteSpace(request.Note)
                ? "Moderasyon ekibi sikayetini degerlendirdi."
                : request.Note.Trim();
            await _notifications.AddAsync(new Notification { UserId = complaint.ReporterUserId, Title = title, Body = body, Type = "ComplaintUpdated" }, cancellationToken);
            await _notificationSender.SendAsync(complaint.ReporterUserId, title, body, "ComplaintUpdated", new Dictionary<string, string> { ["complaintId"] = complaint.Id.ToString() }, cancellationToken);
        }

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await MapComplaintAsync(id, cancellationToken);
    }

    private async Task<ComplaintResponse> MapComplaintAsync(Guid id, CancellationToken cancellationToken)
    {
        var complaint = await _complaints.Query()
            .AsNoTracking()
            .Include(x => x.ReporterUser)
            .Include(x => x.TargetUser)
            .Include(x => x.Event)
            .Include(x => x.Venue)
            .Include(x => x.Post)
            .Include(x => x.PostComment)
            .Include(x => x.Club)
            .Include(x => x.ChatRoom)
            .Include(x => x.ChatMessage)
            .FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Sikayet bulunamadi.");

        return new ComplaintResponse
        {
            Id = complaint.Id,
            ReporterUserId = complaint.ReporterUserId,
            ReporterFullName = complaint.ReporterUser.FullName,
            ReporterAvatarUrl = complaint.ReporterUser.AvatarUrl,
            TargetType = complaint.TargetType.ToString(),
            TargetUserId = complaint.TargetUserId,
            EventId = complaint.EventId,
            VenueId = complaint.VenueId,
            PostId = complaint.PostId,
            PostCommentId = complaint.PostCommentId,
            ClubId = complaint.ClubId,
            ChatRoomId = complaint.ChatRoomId,
            ChatMessageId = complaint.ChatMessageId,
            Reason = complaint.Reason,
            Description = complaint.Description,
            Status = complaint.Status.ToString(),
            TargetSummary = BuildTargetSummary(complaint),
            CreatedAt = complaint.CreatedAt,
            UpdatedAt = complaint.UpdatedAt
        };
    }

    private static string BuildTargetSummary(Complaint complaint)
        => complaint.TargetType switch
        {
            ReportTargetType.User => complaint.TargetUser?.FullName ?? complaint.TargetUserId?.ToString() ?? "Kullanici",
            ReportTargetType.Post => Shorten(complaint.Post?.Text) ?? complaint.PostId?.ToString() ?? "Gonderi",
            ReportTargetType.Comment => Shorten(complaint.PostComment?.Text) ?? complaint.PostCommentId?.ToString() ?? "Yorum",
            ReportTargetType.Message => Shorten(complaint.ChatMessage?.Text) ?? complaint.ChatMessageId?.ToString() ?? "Mesaj",
            ReportTargetType.Club => complaint.Club?.Name ?? complaint.ClubId?.ToString() ?? "Kulup",
            ReportTargetType.Event => complaint.Event?.Title ?? complaint.EventId?.ToString() ?? "Etkinlik",
            ReportTargetType.Venue => complaint.Venue?.Name ?? complaint.VenueId?.ToString() ?? "Mekan",
            _ => "Hedef"
        };

    private static string? Shorten(string? value)
    {
        if (string.IsNullOrWhiteSpace(value))
        {
            return null;
        }

        var trimmed = value.Trim();
        return trimmed.Length <= 80 ? trimmed : $"{trimmed[..77]}...";
    }
}

public sealed class NotificationService : ServiceBase, INotificationService
{
    private readonly IRepository<Notification> _notifications;
    private readonly IRepository<NotificationPreference> _preferences;
    private readonly IRepository<NotificationTypeMute> _typeMutes;
    private readonly IRepository<DeviceToken> _deviceTokens;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IDateTimeProvider _dateTimeProvider;
    public NotificationService(IRepository<Notification> notifications, IRepository<NotificationPreference> preferences, IRepository<NotificationTypeMute> typeMutes, IRepository<DeviceToken> deviceTokens, IUnitOfWork unitOfWork, ICurrentUserService currentUserService, IDateTimeProvider dateTimeProvider)
    {
        _notifications = notifications;
        _preferences = preferences;
        _typeMutes = typeMutes;
        _deviceTokens = deviceTokens;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
    }

    public async Task<PagedResult<NotificationResponse>> GetMineAsync(int page, int pageSize, string? category = null, bool? unreadOnly = null, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        await CleanupOldNotificationsAsync(userId, cancellationToken);
        var query = _notifications.Query().AsNoTracking().Where(x => x.UserId == userId);
        if (!string.IsNullOrWhiteSpace(category) && !category.Equals(NotificationCategories.All, StringComparison.OrdinalIgnoreCase))
        {
            query = ApplyCategoryFilter(query, category);
        }
        if (unreadOnly == true)
        {
            query = query.Where(x => !x.IsRead);
        }
        var total = await query.CountAsync(cancellationToken);
        var items = await query.OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .ToListAsync(cancellationToken);

        return new PagedResult<NotificationResponse>
        {
            Items = items.Select(ToResponse).ToList(),
            Page = page,
            PageSize = pageSize,
            TotalCount = total
        };
    }

    public async Task<NotificationSummaryResponse> GetSummaryAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var unreadTypes = await _notifications.Query().AsNoTracking()
            .Where(x => x.UserId == userId && !x.IsRead)
            .Select(x => x.Type)
            .ToListAsync(cancellationToken);
        return new NotificationSummaryResponse
        {
            UnreadCount = unreadTypes.Count,
            UnreadByCategory = unreadTypes
                .GroupBy(NotificationCategories.FromType)
                .ToDictionary(x => x.Key, x => x.Count())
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

    public async Task MarkAllAsReadAsync(string? category = null, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var query = _notifications.Query().Where(x => x.UserId == userId && !x.IsRead);
        if (!string.IsNullOrWhiteSpace(category) && !category.Equals(NotificationCategories.All, StringComparison.OrdinalIgnoreCase))
        {
            query = ApplyCategoryFilter(query, category);
        }
        var notifications = await query.ToListAsync(cancellationToken);
        foreach (var notification in notifications)
        {
            notification.IsRead = true;
            _notifications.Update(notification);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task DeleteAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var notification = await _notifications.Query().FirstOrDefaultAsync(x => x.Id == id && x.UserId == userId, cancellationToken)
            ?? throw new NotFoundException("Bildirim bulunamadi.");
        _notifications.Delete(notification);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task DeleteAllAsync(string? category = null, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var query = _notifications.Query().Where(x => x.UserId == userId);
        if (!string.IsNullOrWhiteSpace(category) && !category.Equals(NotificationCategories.All, StringComparison.OrdinalIgnoreCase))
        {
            query = ApplyCategoryFilter(query, category);
        }
        var notifications = await query.ToListAsync(cancellationToken);
        foreach (var notification in notifications)
        {
            _notifications.Delete(notification);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<NotificationPreferencesResponse> GetPreferencesAsync(CancellationToken cancellationToken = default)
        => await ToResponseAsync(await GetOrCreatePreferencesAsync(cancellationToken), cancellationToken);

    public async Task<NotificationPreferencesResponse> UpdatePreferencesAsync(UpdateNotificationPreferencesRequest request, CancellationToken cancellationToken = default)
    {
        var preference = await GetOrCreatePreferencesAsync(cancellationToken);
        preference.SocialEnabled = request.SocialEnabled;
        preference.ChatEnabled = request.ChatEnabled;
        preference.EventEnabled = request.EventEnabled;
        preference.ReservationEnabled = request.ReservationEnabled;
        preference.SystemEnabled = request.SystemEnabled;
        preference.PremiumEnabled = request.PremiumEnabled;
        preference.EventReminderEnabled = request.EventReminderEnabled;
        preference.ClubAnnouncementEnabled = request.ClubAnnouncementEnabled;
        preference.VenueReservationEnabled = request.VenueReservationEnabled;
        _preferences.Update(preference);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await ToResponseAsync(preference, cancellationToken);
    }

    public async Task<NotificationPreferencesResponse> UpdateTypeMuteAsync(string type, bool isMuted, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var normalizedType = type.Trim();
        if (string.IsNullOrWhiteSpace(normalizedType) || normalizedType.Length > 100)
        {
            throw new BusinessException("Gecersiz bildirim tipi.");
        }
        var existing = await _typeMutes.Query().FirstOrDefaultAsync(x => x.UserId == userId && x.Type == normalizedType, cancellationToken);
        if (isMuted && existing is null)
        {
            await _typeMutes.AddAsync(new NotificationTypeMute { UserId = userId, Type = normalizedType }, cancellationToken);
        }
        else if (!isMuted && existing is not null)
        {
            _typeMutes.Delete(existing);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await ToResponseAsync(await GetOrCreatePreferencesAsync(cancellationToken), cancellationToken);
    }

    private async Task<NotificationPreference> GetOrCreatePreferencesAsync(CancellationToken cancellationToken)
    {
        var userId = RequireUserId(_currentUserService);
        var preference = await _preferences.Query().FirstOrDefaultAsync(x => x.UserId == userId, cancellationToken);
        if (preference is not null) return preference;
        preference = new NotificationPreference { UserId = userId };
        await _preferences.AddAsync(preference, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return preference;
    }

    private static NotificationResponse ToResponse(Notification notification) => new()
    {
        Id = notification.Id,
        Title = notification.Title,
        Body = notification.Body,
        Type = notification.Type,
        Category = NotificationCategories.FromType(notification.Type),
        Data = NotificationData.Deserialize(notification.DataJson),
        IsRead = notification.IsRead,
        CreatedAt = notification.CreatedAt
    };

    private async Task<NotificationPreferencesResponse> ToResponseAsync(NotificationPreference preference, CancellationToken cancellationToken) => new()
    {
        SocialEnabled = preference.SocialEnabled,
        ChatEnabled = preference.ChatEnabled,
        EventEnabled = preference.EventEnabled,
        ReservationEnabled = preference.ReservationEnabled,
        SystemEnabled = preference.SystemEnabled,
        PremiumEnabled = preference.PremiumEnabled,
        EventReminderEnabled = preference.EventReminderEnabled,
        ClubAnnouncementEnabled = preference.ClubAnnouncementEnabled,
        VenueReservationEnabled = preference.VenueReservationEnabled,
        MutedTypes = await _typeMutes.Query().AsNoTracking()
            .Where(x => x.UserId == preference.UserId)
            .OrderBy(x => x.Type)
            .Select(x => x.Type)
            .ToListAsync(cancellationToken)
    };

    private async Task CleanupOldNotificationsAsync(Guid userId, CancellationToken cancellationToken)
    {
        var cutoff = _dateTimeProvider.UtcNow.AddDays(-90);
        var expired = await _notifications.Query()
            .Where(x => x.UserId == userId && x.CreatedAt < cutoff)
            .ToListAsync(cancellationToken);
        if (expired.Count == 0) return;
        foreach (var notification in expired)
        {
            _notifications.Delete(notification);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    private static string[] NotificationTypesForCategory(string category) =>
        KnownNotificationTypes.Where(x => NotificationCategories.FromType(x).Equals(category, StringComparison.OrdinalIgnoreCase)).ToArray();

    private static IQueryable<Notification> ApplyCategoryFilter(IQueryable<Notification> query, string category)
    {
        if (category.Equals(NotificationCategories.System, StringComparison.OrdinalIgnoreCase))
        {
            var nonSystemTypes = KnownNotificationTypes.Where(x => NotificationCategories.FromType(x) != NotificationCategories.System).ToArray();
            return query.Where(x => !nonSystemTypes.Contains(x.Type));
        }
        var types = NotificationTypesForCategory(category);
        return query.Where(x => types.Contains(x.Type));
    }

    private static readonly string[] KnownNotificationTypes =
    [
        "FollowRequest", "ClubJoinRequest", "ClubNewEvent", "PostLiked", "PostCommented", "StoryReaction",
        "StoryReply", "NewPrivateMessage", "ChatMessage", "ChatModeration",
        "EventInvitation", "EventReminder", "MotorRideStarted", "MotorRideDeviation", "MotorRideRestStop", "MotorRideEndReached",
        "FootActivityStarted", "FootActivityDeviation", "FootActivityRestStop", "FootActivityEndReached",
        "ReservationCreated", "ReservationConfirmed", "ReservationCancelled", "ReservationNoShow", "ReservationRefunded",
        "ComplaintUpdated", "BadgeEarned", "SubscriptionActivated", "SubscriptionCancelled", "BoostExpiring"
    ];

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
    private readonly IRepository<ReservationHistory> _reservationHistories;
    private readonly IRepository<PaymentTransaction> _payments;
    private readonly IRepository<Notification> _notifications;
    private readonly IRepository<User> _users;
    private readonly IRepository<TrustScoreAdjustment> _trustScoreAdjustments;
    private readonly ICurrentUserService _currentUserService;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly INotificationSender _notificationSender;
    private readonly IValidator<CreateVenueSlotRequest> _slotValidator;

    public VenueOwnerService(
        IRepository<Venue> venues,
        IRepository<VenueSlot> slots,
        IRepository<Reservation> reservations,
        IRepository<ReservationHistory> reservationHistories,
        IRepository<PaymentTransaction> payments,
        IRepository<Notification> notifications,
        IRepository<User> users,
        IRepository<TrustScoreAdjustment> trustScoreAdjustments,
        ICurrentUserService currentUserService,
        IUnitOfWork unitOfWork,
        IDateTimeProvider dateTimeProvider,
        INotificationSender notificationSender,
        IValidator<CreateVenueSlotRequest> slotValidator)
    {
        _venues = venues;
        _slots = slots;
        _reservations = reservations;
        _reservationHistories = reservationHistories;
        _payments = payments;
        _notifications = notifications;
        _users = users;
        _trustScoreAdjustments = trustScoreAdjustments;
        _currentUserService = currentUserService;
        _unitOfWork = unitOfWork;
        _dateTimeProvider = dateTimeProvider;
        _notificationSender = notificationSender;
        _slotValidator = slotValidator;
    }

    public async Task<VenueOwnerDashboardResponse> GetDashboardAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);

        var ownedVenueIds = await _venues.Query()
            .AsNoTracking()
            .Where(x => x.OwnerUserId == userId)
            .Select(x => x.Id)
            .ToListAsync(cancellationToken);

        var now = DateTime.UtcNow;
        var today = now.Date;
        var monthStart = new DateTime(today.Year, today.Month, 1);
        var trendStart = today.AddDays(-6);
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

        var totalSlots = venues.SelectMany(x => x.Slots).Count();
        var reservedSlots = venues.SelectMany(x => x.Slots).Count(x => x.IsReserved);
        var averageOccupancyRate = totalSlots == 0
            ? 0
            : Math.Round((decimal)reservedSlots / totalSlots * 100m, 1);

        var revenueTrend = Enumerable.Range(0, 7)
            .Select(offset =>
            {
                var day = trendStart.AddDays(offset);
                return new VenueOwnerRevenuePointResponse
                {
                    Label = day.ToString("dd MMM"),
                    Revenue = reservations
                        .Where(x => x.StartTime.Date == day && x.PaymentStatus == PaymentStatus.Paid)
                        .Sum(x => x.TotalAmount)
                };
            })
            .ToList();

        var statusBreakdown = reservations
            .GroupBy(x => x.Status)
            .Select(group => new VenueOwnerStatusBreakdownResponse
            {
                Status = group.Key.ToString(),
                Count = group.Count()
            })
            .OrderByDescending(x => x.Count)
            .ToList();

        var topVenue = reservations
            .Where(x => x.PaymentStatus == PaymentStatus.Paid)
            .GroupBy(x => new { x.VenueId, x.Venue.Name })
            .Select(group => new VenueOwnerTopVenueResponse
            {
                VenueId = group.Key.VenueId,
                VenueName = group.Key.Name,
                Revenue = group.Sum(x => x.TotalAmount),
                ReservationCount = group.Count()
            })
            .OrderByDescending(x => x.Revenue)
            .ThenByDescending(x => x.ReservationCount)
            .FirstOrDefault();

        return new VenueOwnerDashboardResponse
        {
            VenueCount = venues.Count,
            ActiveSlotCount = venues.SelectMany(x => x.Slots).Count(x => x.IsAvailable),
            TodayReservationCount = reservations.Count(x => x.StartTime.Date == today),
            UpcomingReservationCount = reservations.Count(x => x.StartTime >= now && (x.Status == ReservationStatus.PendingPayment || x.Status == ReservationStatus.Confirmed)),
            ConfirmedReservationCount = reservations.Count(x => x.Status == ReservationStatus.Confirmed),
            PendingPaymentCount = reservations.Count(x => x.Status == ReservationStatus.PendingPayment),
            CancelledReservationCount = reservations.Count(x => x.Status == ReservationStatus.Cancelled),
            MonthlyRevenueEstimate = reservations
                .Where(x => x.CreatedAt >= monthStart && x.PaymentStatus == PaymentStatus.Paid)
                .Sum(x => x.TotalAmount),
            AverageOccupancyRate = averageOccupancyRate,
            TopVenue = topVenue,
            RevenueTrend = revenueTrend,
            StatusBreakdown = statusBreakdown,
            Venues = venues.Select(x => new VenueOwnerVenueResponse
            {
                Id = x.Id,
                Name = x.Name,
                Type = x.Type.ToString(),
                IsActive = x.IsActive,
                TotalSlots = x.Slots.Count,
                ReservedSlots = x.Slots.Count(s => s.IsReserved),
                PricePerHour = x.PricePerHour,
                OccupancyRate = x.Slots.Count == 0 ? 0 : Math.Round((decimal)x.Slots.Count(s => s.IsReserved) / x.Slots.Count * 100m, 1),
                UpcomingReservationCount = reservations.Count(r => r.VenueId == x.Id && r.StartTime >= now && (r.Status == ReservationStatus.PendingPayment || r.Status == ReservationStatus.Confirmed)),
                TodayRevenue = reservations
                    .Where(r => r.VenueId == x.Id && r.StartTime.Date == today && r.PaymentStatus == PaymentStatus.Paid)
                    .Sum(r => r.TotalAmount),
                ApprovalStatus = x.ApprovalStatus.ToString(),
                IsVerified = x.ApprovalStatus == VenueApprovalStatus.Approved,
                HasOwnershipProof = !string.IsNullOrWhiteSpace(x.OwnershipProofUrl),
                OwnershipProofDocumentType = x.OwnershipProofDocumentType,
                OwnershipProofExpiresAt = x.OwnershipProofExpiresAt,
                VerificationNote = x.VerificationNote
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

    public async Task<PagedResult<VenueOwnerReservationListItemResponse>> GetReservationsAsync(VenueOwnerReservationQueryRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var ownedVenueIds = await GetOwnedVenueIdsAsync(userId, cancellationToken);
        var now = DateTime.UtcNow;
        var query = _reservations.Query()
            .AsNoTracking()
            .Include(x => x.Venue)
            .Include(x => x.User)
            .Where(x => ownedVenueIds.Contains(x.VenueId));

        if (request.VenueId.HasValue)
        {
            query = query.Where(x => x.VenueId == request.VenueId.Value);
        }

        if (!string.IsNullOrWhiteSpace(request.Status) && Enum.TryParse<ReservationStatus>(request.Status, true, out var status))
        {
            query = query.Where(x => x.Status == status);
        }

        if (request.Date.HasValue)
        {
            var date = request.Date.Value.Date;
            query = query.Where(x => x.StartTime.Date == date);
        }

        if (request.OnlyUpcoming == true)
        {
            query = query.Where(x => x.StartTime >= now);
        }

        var totalCount = await query.CountAsync(cancellationToken);
        var reservations = await query
            .Include(x => x.PaymentTransactions)
            .Include(x => x.History)
            .OrderBy(x => x.StartTime)
            .Skip((request.Page - 1) * request.PageSize)
            .Take(request.PageSize)
            .ToListAsync(cancellationToken);

        var items = reservations.Select(x => BuildVenueOwnerReservationListItem(x, now)).ToList();

        return new PagedResult<VenueOwnerReservationListItemResponse>
        {
            Items = items,
            Page = request.Page,
            PageSize = request.PageSize,
            TotalCount = totalCount
        };
    }

    public async Task<ReservationResponse> CancelReservationAsync(Guid reservationId, CancelVenueOwnerReservationRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var reservation = await _reservations.Query()
            .Include(x => x.Slot)
            .Include(x => x.Venue)
            .Include(x => x.PaymentTransactions)
            .FirstOrDefaultAsync(x => x.Id == reservationId, cancellationToken)
            ?? throw new NotFoundException("Rezervasyon bulunamadi.");

        if (reservation.Venue.OwnerUserId != userId)
        {
            throw new ForbiddenException("Bu rezervasyon icin yetkiniz yok.");
        }

        if (reservation.Status is not (ReservationStatus.PendingPayment or ReservationStatus.Confirmed))
        {
            throw new BusinessException("Bu rezervasyon artik iptal edilemez.");
        }

        var previousStatus = reservation.Status.ToString();
        reservation.Status = ReservationStatus.Cancelled;
        reservation.CancelledAt = _dateTimeProvider.UtcNow;
        reservation.Slot.IsReserved = false;
        reservation.Slot.IsAvailable = true;

        var refundAmount = 0m;
        if (reservation.PaymentStatus == PaymentStatus.Paid)
        {
            refundAmount = reservation.DepositAmount;
            reservation.PaymentStatus = PaymentStatus.Refunded;
            await _payments.AddAsync(new PaymentTransaction
            {
                ReservationId = reservation.Id,
                UserId = reservation.UserId,
                Amount = refundAmount,
                Status = PaymentStatus.Refunded,
                Provider = "Manual",
                ProviderTransactionId = $"manual-refund-{Guid.NewGuid():N}",
                ProviderResponseJson = """{"success":true,"environment":"manual","operation":"owner-cancellation-refund"}"""
            }, cancellationToken);
        }

        _reservations.Update(reservation);
        await AddReservationHistoryAsync(
            reservation.Id,
            userId,
            "CancelledByOwner",
            string.IsNullOrWhiteSpace(request.Reason) ? "Owner cancelled reservation." : request.Reason.Trim(),
            previousStatus,
            reservation.Status.ToString(),
            cancellationToken);

        var note = string.IsNullOrWhiteSpace(request.Reason)
            ? "Mekan sahibi rezervasyonunuzu operasyonel sebeple iptal etti."
            : $"Mekan sahibi rezervasyonunuzu iptal etti. Not: {request.Reason.Trim()}";

        await _notifications.AddAsync(new Notification
        {
            UserId = reservation.UserId,
            Title = "Rezervasyon iptal edildi",
            Body = refundAmount > 0
                ? $"{reservation.Venue.Name} rezervasyonunuz iptal edildi. {refundAmount:0.##} ₺ iade kayda gecirildi."
                : $"{reservation.Venue.Name} rezervasyonunuz iptal edildi. Slot tekrar musait hale getirildi.",
            Type = "ReservationCancelled",
            DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["reservationId"] = reservation.Id.ToString() })
        }, cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            reservation.UserId,
            "Rezervasyon iptal edildi",
            refundAmount > 0
                ? $"{reservation.Venue.Name} rezervasyonunuz iptal edildi. {refundAmount:0.##} ₺ iade kayda gecirildi."
                : note,
            "ReservationCancelled",
            new Dictionary<string, string>
            {
                ["reservationId"] = reservation.Id.ToString()
            },
            cancellationToken);

        return new ReservationResponse
        {
            Id = reservation.Id,
            VenueId = reservation.VenueId,
            VenueName = reservation.Venue.Name,
            SlotId = reservation.SlotId,
            StartTime = reservation.StartTime,
            EndTime = reservation.EndTime,
            TotalAmount = reservation.TotalAmount,
            DepositAmount = reservation.DepositAmount,
            RemainingAmount = reservation.RemainingAmount,
            Status = reservation.Status.ToString(),
            PaymentStatus = reservation.PaymentStatus.ToString()
        };
    }

    public async Task<ReservationResponse> CollectRemainingPaymentAsync(Guid reservationId, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var reservation = await _reservations.Query()
            .Include(x => x.Venue)
            .FirstOrDefaultAsync(x => x.Id == reservationId, cancellationToken)
            ?? throw new NotFoundException("Rezervasyon bulunamadi.");

        if (reservation.Venue.OwnerUserId != userId)
        {
            throw new ForbiddenException("Bu rezervasyon icin yetkiniz yok.");
        }

        if (reservation.Status != ReservationStatus.Confirmed)
        {
            throw new BusinessException("Sadece onayli rezervasyonlarda kalan odeme tahsil edilebilir.");
        }

        if (reservation.PaymentStatus != PaymentStatus.Paid)
        {
            throw new BusinessException("Kapora tahsil edilmeden kalan odeme islenemez.");
        }

        if (reservation.RemainingAmount <= 0)
        {
            throw new BusinessException("Bu rezervasyon icin tahsil edilecek kalan odeme yok.");
        }

        var collectedAmount = reservation.RemainingAmount;
        reservation.RemainingAmount = 0;
        _reservations.Update(reservation);
        await AddReservationHistoryAsync(
            reservation.Id,
            userId,
            "RemainingPaymentCollected",
            $"Remaining payment collected: {collectedAmount:0.##}",
            reservation.Status.ToString(),
            reservation.Status.ToString(),
            cancellationToken);

        await _payments.AddAsync(new PaymentTransaction
        {
            ReservationId = reservation.Id,
            UserId = reservation.UserId,
            Amount = collectedAmount,
            Status = PaymentStatus.Paid,
            Provider = "Manual",
            ProviderTransactionId = $"manual-remaining-{Guid.NewGuid():N}",
            ProviderResponseJson = """{"success":true,"environment":"manual","operation":"remaining-payment"}"""
        }, cancellationToken);

        await _notifications.AddAsync(new Notification
        {
            UserId = reservation.UserId,
            Title = "Kalan odeme tahsil edildi",
            Body = $"{reservation.Venue.Name} rezervasyonunuz icin {collectedAmount:0.##} ₺ kalan odeme kayda gecirildi.",
            Type = "ReservationPayment",
            DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["reservationId"] = reservation.Id.ToString() })
        }, cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            reservation.UserId,
            "Kalan odeme tahsil edildi",
            $"{reservation.Venue.Name} rezervasyonunuz icin {collectedAmount:0.##} ₺ kalan odeme kayda gecirildi.",
            "ReservationPayment",
            new Dictionary<string, string>
            {
                ["reservationId"] = reservation.Id.ToString()
            },
            cancellationToken);

        return await BuildReservationResponseAsync(reservation.Id, cancellationToken);
    }

    public async Task<ReservationResponse> CompleteReservationAsync(Guid reservationId, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var reservation = await _reservations.Query()
            .Include(x => x.Venue)
            .FirstOrDefaultAsync(x => x.Id == reservationId, cancellationToken)
            ?? throw new NotFoundException("Rezervasyon bulunamadi.");

        if (reservation.Venue.OwnerUserId != userId)
        {
            throw new ForbiddenException("Bu rezervasyon icin yetkiniz yok.");
        }

        if (reservation.Status != ReservationStatus.Confirmed)
        {
            throw new BusinessException("Sadece onayli rezervasyonlar tamamlanabilir.");
        }

        if (reservation.PaymentStatus != PaymentStatus.Paid || reservation.RemainingAmount > 0)
        {
            throw new BusinessException("Rezervasyon tamamlanmadan once tum odeme tahsil edilmelidir.");
        }

        var previousStatus = reservation.Status.ToString();
        reservation.Status = ReservationStatus.Completed;
        _reservations.Update(reservation);
        await AddReservationHistoryAsync(
            reservation.Id,
            userId,
            "Completed",
            "Reservation completed by venue owner.",
            previousStatus,
            reservation.Status.ToString(),
            cancellationToken);

        await _notifications.AddAsync(new Notification
        {
            UserId = reservation.UserId,
            Title = "Rezervasyon tamamlandi",
            Body = $"{reservation.Venue.Name} rezervasyonunuz basariyla tamamlandi.",
            Type = "ReservationCompleted",
            DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["reservationId"] = reservation.Id.ToString() })
        }, cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            reservation.UserId,
            "Rezervasyon tamamlandi",
            $"{reservation.Venue.Name} rezervasyonunuz basariyla tamamlandi.",
            "ReservationCompleted",
            new Dictionary<string, string>
            {
                ["reservationId"] = reservation.Id.ToString()
            },
            cancellationToken);

        return await BuildReservationResponseAsync(reservation.Id, cancellationToken);
    }

    public async Task<ReservationResponse> MarkNoShowAsync(Guid reservationId, MarkVenueOwnerReservationNoShowRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var reservation = await _reservations.Query()
            .Include(x => x.Slot)
            .Include(x => x.Venue)
            .FirstOrDefaultAsync(x => x.Id == reservationId, cancellationToken)
            ?? throw new NotFoundException("Rezervasyon bulunamadi.");

        if (reservation.Venue.OwnerUserId != userId)
        {
            throw new ForbiddenException("Bu rezervasyon icin yetkiniz yok.");
        }

        if (reservation.Status != ReservationStatus.Confirmed)
        {
            throw new BusinessException("Sadece onayli rezervasyonlar no-show olarak islenebilir.");
        }

        if (reservation.StartTime > _dateTimeProvider.UtcNow)
        {
            throw new BusinessException("Rezervasyon baslamadan no-show kaydi acilamaz.");
        }

        var previousStatus = reservation.Status.ToString();
        reservation.Status = ReservationStatus.NoShow;
        reservation.Slot.IsReserved = false;
        reservation.Slot.IsAvailable = true;
        _reservations.Update(reservation);
        var customer = await _users.GetByIdAsync(reservation.UserId, cancellationToken);
        if (customer is not null)
        {
            customer.TrustScore = Math.Max(0, customer.TrustScore - 8);
            _users.Update(customer);
            await _trustScoreAdjustments.AddAsync(new TrustScoreAdjustment { UserId = customer.Id, Delta = -8, ScoreAfter = customer.TrustScore, Reason = "Rezervasyon no-show kaydi", SourceType = "Reservation", SourceId = reservation.Id }, cancellationToken);
        }

        await AddReservationHistoryAsync(
            reservation.Id,
            userId,
            "NoShow",
            string.IsNullOrWhiteSpace(request.Note) ? "Customer did not arrive." : request.Note.Trim(),
            previousStatus,
            reservation.Status.ToString(),
            cancellationToken);

        await _notifications.AddAsync(new Notification
        {
            UserId = reservation.UserId,
            Title = "Rezervasyon no-show islendi",
            Body = $"{reservation.Venue.Name} rezervasyonunuz icin gelmedi kaydi acildi.",
            Type = "ReservationNoShow",
            DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["reservationId"] = reservation.Id.ToString() })
        }, cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            reservation.UserId,
            "Rezervasyon no-show islendi",
            $"{reservation.Venue.Name} rezervasyonunuz icin gelmedi kaydi acildi.",
            "ReservationNoShow",
            new Dictionary<string, string> { ["reservationId"] = reservation.Id.ToString() },
            cancellationToken);

        return await BuildReservationResponseAsync(reservation.Id, cancellationToken);
    }

    public async Task<ReservationResponse> ManualRefundAsync(Guid reservationId, ManualRefundVenueOwnerReservationRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var reservation = await _reservations.Query()
            .Include(x => x.Venue)
            .Include(x => x.PaymentTransactions)
            .FirstOrDefaultAsync(x => x.Id == reservationId, cancellationToken)
            ?? throw new NotFoundException("Rezervasyon bulunamadi.");

        if (reservation.Venue.OwnerUserId != userId)
        {
            throw new ForbiddenException("Bu rezervasyon icin yetkiniz yok.");
        }

        if (request.Amount <= 0)
        {
            throw new BusinessException("Iade tutari sifirdan buyuk olmalidir.");
        }

        if (reservation.PaymentStatus is not (PaymentStatus.Paid or PaymentStatus.PartiallyRefunded))
        {
            throw new BusinessException("Iade icin odemesi alinmis rezervasyon gerekir.");
        }

        var refundedAmount = reservation.PaymentTransactions
            .Where(x => x.Status is PaymentStatus.Refunded or PaymentStatus.PartiallyRefunded)
            .Sum(x => x.Amount);
        var refundableAmount = reservation.DepositAmount - refundedAmount;

        if (request.Amount > refundableAmount)
        {
            throw new BusinessException($"Iade tutari kalan iade edilebilir tutari asamaz: {refundableAmount:0.##}");
        }

        var newRefundedAmount = refundedAmount + request.Amount;
        reservation.PaymentStatus = newRefundedAmount >= reservation.DepositAmount
            ? PaymentStatus.Refunded
            : PaymentStatus.PartiallyRefunded;
        _reservations.Update(reservation);

        await _payments.AddAsync(new PaymentTransaction
        {
            ReservationId = reservation.Id,
            UserId = reservation.UserId,
            Amount = request.Amount,
            Status = reservation.PaymentStatus,
            Provider = "Manual",
            ProviderTransactionId = $"manual-refund-{Guid.NewGuid():N}",
            ProviderResponseJson = """{"success":true,"environment":"manual","operation":"manual-refund"}"""
        }, cancellationToken);

        await AddReservationHistoryAsync(
            reservation.Id,
            userId,
            "ManualRefund",
            string.IsNullOrWhiteSpace(request.Reason)
                ? $"Manual refund recorded: {request.Amount:0.##}"
                : $"Manual refund recorded: {request.Amount:0.##}. Reason: {request.Reason.Trim()}",
            reservation.Status.ToString(),
            reservation.Status.ToString(),
            cancellationToken);

        await _notifications.AddAsync(new Notification
        {
            UserId = reservation.UserId,
            Title = "Iade kayda gecirildi",
            Body = $"{reservation.Venue.Name} rezervasyonunuz icin {request.Amount:0.##} TL iade kayda gecirildi.",
            Type = "ReservationRefund",
            DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["reservationId"] = reservation.Id.ToString() })
        }, cancellationToken);

        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            reservation.UserId,
            "Iade kayda gecirildi",
            $"{reservation.Venue.Name} rezervasyonunuz icin {request.Amount:0.##} TL iade kayda gecirildi.",
            "ReservationRefund",
            new Dictionary<string, string> { ["reservationId"] = reservation.Id.ToString() },
            cancellationToken);

        return await BuildReservationResponseAsync(reservation.Id, cancellationToken);
    }

    public async Task<ReservationResponse> CheckInAsync(Guid reservationId, CheckInVenueOwnerReservationRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var reservation = await _reservations.Query()
            .Include(x => x.Venue)
            .FirstOrDefaultAsync(x => x.Id == reservationId, cancellationToken)
            ?? throw new NotFoundException("Rezervasyon bulunamadi.");

        if (reservation.Venue.OwnerUserId != userId)
        {
            throw new ForbiddenException("Bu rezervasyon icin yetkiniz yok.");
        }
        if (reservation.Status != ReservationStatus.Confirmed)
        {
            throw new BusinessException("Sadece onayli rezervasyonlarda giris dogrulanabilir.");
        }
        if (reservation.CheckedInAt.HasValue)
        {
            throw new BusinessException("Bu rezervasyonun girisi daha once dogrulandi.");
        }
        if (!string.Equals(reservation.EntryCode, request.EntryCode?.Trim(), StringComparison.OrdinalIgnoreCase))
        {
            throw new BusinessException("Rezervasyon giris kodu gecersiz.");
        }

        reservation.CheckedInAt = _dateTimeProvider.UtcNow;
        _reservations.Update(reservation);
        await AddReservationHistoryAsync(reservation.Id, userId, "CheckedIn", "Reservation entry code verified.", reservation.Status.ToString(), reservation.Status.ToString(), cancellationToken);
        await _notifications.AddAsync(new Notification
        {
            UserId = reservation.UserId,
            Title = "Saha girisi dogrulandi",
            Body = $"{reservation.Venue.Name} rezervasyonunuz icin giris dogrulandi.",
            Type = "ReservationCheckedIn",
            DataJson = NotificationData.Serialize(new Dictionary<string, string> { ["reservationId"] = reservation.Id.ToString() })
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await BuildReservationResponseAsync(reservation.Id, cancellationToken);
    }

    public async Task<IReadOnlyCollection<ReservationHistoryResponse>> GetReservationHistoryAsync(Guid reservationId, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var reservation = await _reservations.Query()
            .AsNoTracking()
            .Include(x => x.Venue)
            .FirstOrDefaultAsync(x => x.Id == reservationId, cancellationToken)
            ?? throw new NotFoundException("Rezervasyon bulunamadi.");

        if (reservation.Venue.OwnerUserId != userId)
        {
            throw new ForbiddenException("Bu rezervasyon icin yetkiniz yok.");
        }

        return await _reservationHistories.Query()
            .AsNoTracking()
            .Where(x => x.ReservationId == reservationId)
            .OrderByDescending(x => x.CreatedAt)
            .Select(x => new ReservationHistoryResponse
            {
                Id = x.Id,
                ReservationId = x.ReservationId,
                UserId = x.UserId,
                OperationType = x.OperationType,
                Note = x.Note,
                PreviousStatus = x.PreviousStatus,
                NewStatus = x.NewStatus,
                CreatedAt = x.CreatedAt
            })
            .ToListAsync(cancellationToken);
    }

    public async Task<IReadOnlyCollection<VenueOwnerCalendarDayResponse>> GetCalendarAsync(VenueOwnerCalendarQueryRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var ownedVenueIds = await GetOwnedVenueIdsAsync(userId, cancellationToken);
        var start = new DateTime(request.Year, request.Month, 1, 0, 0, 0, DateTimeKind.Utc);
        var end = start.AddMonths(1);

        var reservations = await _reservations.Query()
            .AsNoTracking()
            .Where(x => ownedVenueIds.Contains(x.VenueId) && x.StartTime >= start && x.StartTime < end)
            .ToListAsync(cancellationToken);

        return reservations
            .GroupBy(x => x.StartTime.Date)
            .OrderBy(x => x.Key)
            .Select(group => new VenueOwnerCalendarDayResponse
            {
                Date = group.Key,
                ReservationCount = group.Count(),
                ConfirmedCount = group.Count(x => x.Status == ReservationStatus.Confirmed),
                PendingPaymentCount = group.Count(x => x.Status == ReservationStatus.PendingPayment),
                Revenue = group.Where(x => x.PaymentStatus == PaymentStatus.Paid).Sum(x => x.TotalAmount)
            })
            .ToList();
    }

    public async Task<IReadOnlyCollection<VenueSlotResponse>> GetSlotsAsync(Guid venueId, VenueAvailabilityQueryRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var venue = await _venues.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == venueId && x.OwnerUserId == userId, cancellationToken)
            ?? throw new NotFoundException("Mekan bulunamadi.");

        var (startUtc, endUtc) = BuildVenueLocalDayRange(request.Date ?? DateTime.UtcNow);
        return await _slots.Query()
            .AsNoTracking()
            .Where(x => x.VenueId == venue.Id && x.StartTime >= startUtc && x.StartTime < endUtc)
            .OrderBy(x => x.StartTime)
            .Select(x => new VenueSlotResponse
            {
                Id = x.Id,
                StartTime = x.StartTime,
                EndTime = x.EndTime,
                Price = x.Price,
                IsAvailable = x.IsAvailable,
                IsReserved = x.IsReserved
            })
            .ToListAsync(cancellationToken);
    }

    public async Task<IReadOnlyCollection<VenueSlotResponse>> CreateSlotAsync(Guid venueId, CreateVenueSlotRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_slotValidator, request, cancellationToken);
        var userId = RequireVenueOwnerAccess();
        var venue = await _venues.GetByIdAsync(venueId, cancellationToken) ?? throw new NotFoundException("Mekan bulunamadi.");
        if (venue.OwnerUserId != userId)
        {
            throw new ForbiddenException("Bu mekan icin yetkiniz yok.");
        }
        if (!venue.IsActive || venue.ApprovalStatus != VenueApprovalStatus.Approved)
        {
            throw new BusinessException("Bu mekan onaylanmadan slot olusturulamaz.");
        }

        var startUtc = request.StartTime.ToUniversalTime();
        var endUtc = request.EndTime.ToUniversalTime();
        var hasConflict = await _slots.Query().AnyAsync(x =>
            x.VenueId == venueId &&
            startUtc < x.EndTime &&
            endUtc > x.StartTime, cancellationToken);
        if (hasConflict)
        {
            throw new BusinessException("Bu zaman araliginda cakisan slot var.");
        }

        await _slots.AddAsync(new VenueSlot
        {
            VenueId = venueId,
            StartTime = startUtc,
            EndTime = endUtc,
            Price = request.Price,
            IsAvailable = true,
            IsReserved = false
        }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await GetSlotsAsync(venueId, new VenueAvailabilityQueryRequest { Date = startUtc }, cancellationToken);
    }

    public async Task<IReadOnlyCollection<VenueSlotResponse>> CreateSlotScheduleAsync(Guid venueId, CreateVenueSlotScheduleRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var venue = await _venues.GetByIdAsync(venueId, cancellationToken) ?? throw new NotFoundException("Mekan bulunamadi.");
        if (venue.OwnerUserId != userId)
        {
            throw new ForbiddenException("Bu mekan icin yetkiniz yok.");
        }
        if (!venue.IsActive || venue.ApprovalStatus != VenueApprovalStatus.Approved)
        {
            throw new BusinessException("Bu mekan onaylanmadan slot olusturulamaz.");
        }

        var startDate = request.StartDate.Date;
        var endDate = request.EndDate.Date;
        if (endDate < startDate || endDate > startDate.AddDays(31))
        {
            throw new BusinessException("Slot takvimi en fazla 32 gunluk bir aralik icin olusturulabilir.");
        }
        if (request.OpensAt >= request.ClosesAt)
        {
            throw new BusinessException("Kapanis saati acilis saatinden sonra olmalidir.");
        }
        if (request.SlotMinutes is < 15 or > 240 || request.Price <= 0)
        {
            throw new BusinessException("Slot suresi 15-240 dakika arasinda ve fiyat sifirdan buyuk olmalidir.");
        }
        if (request.WeekendMultiplier < 1m || request.EveningMultiplier < 1m)
        {
            throw new BusinessException("Fiyat carpanlari 1 veya daha buyuk olmalidir.");
        }

        var selectedDays = request.DaysOfWeek.Count == 0
            ? Enum.GetValues<DayOfWeek>().ToHashSet()
            : request.DaysOfWeek.ToHashSet();
        var timeZone = ResolveVenueTimeZone();
        var rangeStartUtc = TimeZoneInfo.ConvertTimeToUtc(DateTime.SpecifyKind(startDate, DateTimeKind.Unspecified), timeZone);
        var rangeEndUtc = TimeZoneInfo.ConvertTimeToUtc(DateTime.SpecifyKind(endDate.AddDays(1), DateTimeKind.Unspecified), timeZone);
        var existingSlots = await _slots.Query()
            .AsNoTracking()
            .Where(x => x.VenueId == venueId && x.StartTime < rangeEndUtc && x.EndTime > rangeStartUtc)
            .Select(x => new { x.StartTime, x.EndTime })
            .ToListAsync(cancellationToken);

        var newSlots = new List<VenueSlot>();
        for (var date = startDate; date <= endDate; date = date.AddDays(1))
        {
            if (!selectedDays.Contains(date.DayOfWeek))
            {
                continue;
            }

            var localCursor = DateTime.SpecifyKind(date.Add(request.OpensAt), DateTimeKind.Unspecified);
            var localClose = DateTime.SpecifyKind(date.Add(request.ClosesAt), DateTimeKind.Unspecified);
            while (localCursor.AddMinutes(request.SlotMinutes) <= localClose)
            {
                var startUtc = TimeZoneInfo.ConvertTimeToUtc(localCursor, timeZone);
                var endUtc = TimeZoneInfo.ConvertTimeToUtc(localCursor.AddMinutes(request.SlotMinutes), timeZone);
                var hasConflict = existingSlots.Any(x => startUtc < x.EndTime && endUtc > x.StartTime) ||
                                  newSlots.Any(x => startUtc < x.EndTime && endUtc > x.StartTime);
                if (!hasConflict)
                {
                    var multiplier = 1m;
                    if (date.DayOfWeek is DayOfWeek.Saturday or DayOfWeek.Sunday)
                    {
                        multiplier *= request.WeekendMultiplier;
                    }
                    if (request.EveningStartsAt.HasValue && localCursor.TimeOfDay >= request.EveningStartsAt.Value)
                    {
                        multiplier *= request.EveningMultiplier;
                    }
                    newSlots.Add(new VenueSlot
                    {
                        VenueId = venueId,
                        StartTime = startUtc,
                        EndTime = endUtc,
                        Price = decimal.Round(request.Price * multiplier, 2),
                        IsAvailable = true,
                        IsReserved = false
                    });
                }

                localCursor = localCursor.AddMinutes(request.SlotMinutes);
            }
        }

        foreach (var slot in newSlots)
        {
            await _slots.AddAsync(slot, cancellationToken);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await GetSlotsAsync(venueId, new VenueAvailabilityQueryRequest { Date = startDate }, cancellationToken);
    }

    public async Task<IReadOnlyCollection<VenueSlotResponse>> CopySlotScheduleAsync(Guid venueId, CopyVenueSlotScheduleRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var venue = await _venues.GetByIdAsync(venueId, cancellationToken) ?? throw new NotFoundException("Mekan bulunamadi.");
        if (venue.OwnerUserId != userId)
        {
            throw new ForbiddenException("Bu mekan icin yetkiniz yok.");
        }
        if (!venue.IsActive || venue.ApprovalStatus != VenueApprovalStatus.Approved)
        {
            throw new BusinessException("Bu mekan onaylanmadan slot kopyalanamaz.");
        }

        var sourceWeek = StartOfWeek(request.SourceWeekStart.Date);
        var targetWeek = StartOfWeek(request.TargetWeekStart.Date);
        if (sourceWeek == targetWeek)
        {
            throw new BusinessException("Kaynak ve hedef hafta farkli olmalidir.");
        }

        var timeZone = ResolveVenueTimeZone();
        DateTime ToUtc(DateTime local) => TimeZoneInfo.ConvertTimeToUtc(DateTime.SpecifyKind(local, DateTimeKind.Unspecified), timeZone);
        var sourceStartUtc = ToUtc(sourceWeek);
        var sourceEndUtc = ToUtc(sourceWeek.AddDays(7));
        var targetStartUtc = ToUtc(targetWeek);
        var targetEndUtc = ToUtc(targetWeek.AddDays(7));
        var sourceSlots = await _slots.Query().AsNoTracking()
            .Where(x => x.VenueId == venueId && x.StartTime >= sourceStartUtc && x.StartTime < sourceEndUtc && !x.IsReserved)
            .OrderBy(x => x.StartTime)
            .ToListAsync(cancellationToken);
        if (sourceSlots.Count == 0)
        {
            throw new BusinessException("Kaynak haftada kopyalanabilir slot bulunamadi.");
        }

        var existing = await _slots.Query().AsNoTracking()
            .Where(x => x.VenueId == venueId && x.StartTime < targetEndUtc && x.EndTime > targetStartUtc)
            .Select(x => new { x.StartTime, x.EndTime })
            .ToListAsync(cancellationToken);
        var copied = new List<VenueSlot>();
        foreach (var source in sourceSlots)
        {
            var sourceLocalStart = TimeZoneInfo.ConvertTimeFromUtc(source.StartTime, timeZone);
            var sourceLocalEnd = TimeZoneInfo.ConvertTimeFromUtc(source.EndTime, timeZone);
            var dayOffset = (sourceLocalStart.Date - sourceWeek).Days;
            var startUtc = ToUtc(targetWeek.AddDays(dayOffset).Add(sourceLocalStart.TimeOfDay));
            var endUtc = ToUtc(targetWeek.AddDays(dayOffset).Add(sourceLocalEnd.TimeOfDay));
            if (existing.Any(x => startUtc < x.EndTime && endUtc > x.StartTime) ||
                copied.Any(x => startUtc < x.EndTime && endUtc > x.StartTime))
            {
                continue;
            }
            copied.Add(new VenueSlot
            {
                VenueId = venueId,
                StartTime = startUtc,
                EndTime = endUtc,
                Price = source.Price,
                IsAvailable = source.IsAvailable,
                IsReserved = false
            });
        }

        foreach (var slot in copied)
        {
            await _slots.AddAsync(slot, cancellationToken);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return copied.Select(x => new VenueSlotResponse
        {
            Id = x.Id,
            StartTime = x.StartTime,
            EndTime = x.EndTime,
            Price = x.Price,
            IsAvailable = x.IsAvailable,
            IsReserved = x.IsReserved
        }).ToList();
    }

    public async Task<IReadOnlyCollection<VenueSlotResponse>> SetSlotAvailabilityAsync(Guid slotId, SetVenueSlotAvailabilityRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireVenueOwnerAccess();
        var slot = await _slots.Query().Include(x => x.Venue).FirstOrDefaultAsync(x => x.Id == slotId, cancellationToken)
            ?? throw new NotFoundException("Slot bulunamadi.");
        if (slot.Venue.OwnerUserId != userId)
        {
            throw new ForbiddenException("Bu slot icin yetkiniz yok.");
        }
        if (slot.IsReserved)
        {
            throw new BusinessException("Rezerve edilmis slotun durumu degistirilemez.");
        }

        slot.IsAvailable = request.IsAvailable;
        _slots.Update(slot);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await GetSlotsAsync(slot.VenueId, new VenueAvailabilityQueryRequest { Date = slot.StartTime }, cancellationToken);
    }

    private Guid RequireVenueOwnerAccess()
    {
        var userId = RequireUserId(_currentUserService);
        if (!string.Equals(_currentUserService.Role, nameof(UserRole.VenueOwner), StringComparison.OrdinalIgnoreCase) &&
            !string.Equals(_currentUserService.Role, nameof(UserRole.Admin), StringComparison.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Venue owner paneline erisiminiz yok.");
        }

        return userId;
    }

    private static (DateTime StartUtc, DateTime EndUtc) BuildVenueLocalDayRange(DateTime source)
    {
        var timeZone = ResolveVenueTimeZone();
        var localDate = source.Kind == DateTimeKind.Utc
            ? TimeZoneInfo.ConvertTimeFromUtc(source, timeZone).Date
            : source.Date;

        var localStart = DateTime.SpecifyKind(localDate, DateTimeKind.Unspecified);
        var localEnd = localStart.AddDays(1);

        return (
            TimeZoneInfo.ConvertTimeToUtc(localStart, timeZone),
            TimeZoneInfo.ConvertTimeToUtc(localEnd, timeZone));
    }

    private static TimeZoneInfo ResolveVenueTimeZone()
    {
        var timeZoneId = RuntimeInformation.IsOSPlatform(OSPlatform.Windows)
            ? "Turkey Standard Time"
            : "Europe/Istanbul";

        return TimeZoneInfo.FindSystemTimeZoneById(timeZoneId);
    }

    private static DateTime StartOfWeek(DateTime date)
    {
        var offset = ((int)date.DayOfWeek + 6) % 7;
        return date.AddDays(-offset).Date;
    }

    private async Task<List<Guid>> GetOwnedVenueIdsAsync(Guid userId, CancellationToken cancellationToken)
        => await _venues.Query()
            .AsNoTracking()
            .Where(x => x.OwnerUserId == userId)
            .Select(x => x.Id)
            .ToListAsync(cancellationToken);

    private async Task AddReservationHistoryAsync(
        Guid reservationId,
        Guid? userId,
        string operationType,
        string note,
        string? previousStatus,
        string? newStatus,
        CancellationToken cancellationToken)
        => await _reservationHistories.AddAsync(new ReservationHistory
        {
            ReservationId = reservationId,
            UserId = userId,
            OperationType = operationType,
            Note = note,
            PreviousStatus = previousStatus,
            NewStatus = newStatus
        }, cancellationToken);

    private static VenueOwnerReservationListItemResponse BuildVenueOwnerReservationListItem(Reservation reservation, DateTime now)
    {
        var refundedAmount = reservation.PaymentTransactions
            .Where(x => x.Status is PaymentStatus.Refunded or PaymentStatus.PartiallyRefunded)
            .Sum(x => x.Amount);
        var latestHistory = reservation.History.OrderByDescending(x => x.CreatedAt).FirstOrDefault();
        var canManualRefund = reservation.PaymentStatus is PaymentStatus.Paid or PaymentStatus.PartiallyRefunded
            && reservation.DepositAmount - refundedAmount > 0;

        return new VenueOwnerReservationListItemResponse
        {
            Id = reservation.Id,
            VenueId = reservation.VenueId,
            VenueName = reservation.Venue.Name,
            CustomerUserId = reservation.UserId,
            CustomerFullName = reservation.User.FullName,
            StartTime = reservation.StartTime,
            EndTime = reservation.EndTime,
            TotalAmount = reservation.TotalAmount,
            DepositAmount = reservation.DepositAmount,
            RemainingAmount = reservation.RemainingAmount,
            Status = reservation.Status.ToString(),
            PaymentStatus = reservation.PaymentStatus.ToString(),
            IsToday = reservation.StartTime.Date == DateTime.UtcNow.Date,
            IsUpcoming = reservation.StartTime >= now,
            CanCancel = reservation.Status is ReservationStatus.PendingPayment or ReservationStatus.Confirmed,
            CanCollectRemainingPayment = reservation.Status == ReservationStatus.Confirmed && reservation.RemainingAmount > 0 && reservation.PaymentStatus is (PaymentStatus.Paid or PaymentStatus.PartiallyRefunded),
            CanComplete = reservation.Status == ReservationStatus.Confirmed && reservation.RemainingAmount <= 0 && reservation.PaymentStatus is (PaymentStatus.Paid or PaymentStatus.PartiallyRefunded),
            CanMarkNoShow = reservation.Status == ReservationStatus.Confirmed && reservation.StartTime <= now,
            CanManualRefund = canManualRefund,
            IsFullyPaid = reservation.RemainingAmount <= 0 && reservation.PaymentStatus is (PaymentStatus.Paid or PaymentStatus.PartiallyRefunded),
            RefundAmount = canManualRefund ? reservation.DepositAmount - refundedAmount : 0,
            RefundedAmount = refundedAmount,
            OperationHint = BuildOperationHint(reservation),
            LatestOperationType = latestHistory?.OperationType,
            LatestOperationAt = latestHistory?.CreatedAt,
            History = reservation.History
                .OrderByDescending(x => x.CreatedAt)
                .Take(5)
                .Select(MapReservationHistory)
                .ToList()
        };
    }

    private static string BuildOperationHint(Reservation reservation)
        => reservation.Status switch
        {
            ReservationStatus.Cancelled => "Bu rezervasyon daha once iptal edildi.",
            ReservationStatus.Completed => "Rezervasyon operasyonel olarak tamamlandi.",
            ReservationStatus.NoShow => "Musteri gelmedi olarak islendi. Gerekirse manuel iade kaydi acilabilir.",
            _ when reservation.RemainingAmount > 0 && reservation.PaymentStatus is (PaymentStatus.Paid or PaymentStatus.PartiallyRefunded) => $"Kalan {reservation.RemainingAmount:0.##} TL tahsil edilince rezervasyon tamamlanabilir.",
            _ when reservation.PaymentStatus is (PaymentStatus.Paid or PaymentStatus.PartiallyRefunded) => "Iptal edilirse kapora iadesi kayda gecilir ve slot tekrar acilir.",
            _ => "Iptal edilirse slot tekrar acilir. Henuz odeme alinmadi."
        };

    private static ReservationHistoryResponse MapReservationHistory(ReservationHistory history)
        => new()
        {
            Id = history.Id,
            ReservationId = history.ReservationId,
            UserId = history.UserId,
            OperationType = history.OperationType,
            Note = history.Note,
            PreviousStatus = history.PreviousStatus,
            NewStatus = history.NewStatus,
            CreatedAt = history.CreatedAt
        };

    private async Task<ReservationResponse> BuildReservationResponseAsync(Guid reservationId, CancellationToken cancellationToken)
        => await _reservations.Query()
            .AsNoTracking()
            .Include(x => x.Venue)
            .Where(x => x.Id == reservationId)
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
                PaymentStatus = x.PaymentStatus.ToString(),
                EntryCode = x.EntryCode,
                CheckInQrPayload = "vibeup://reservation-check-in/" + x.Id + "?code=" + x.EntryCode,
                CheckedInAt = x.CheckedInAt
            })
            .FirstAsync(cancellationToken);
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
    private readonly IRepository<Notification> _notifications;
    private readonly IRepository<Post> _posts;
    private readonly IRepository<PostComment> _postComments;
    private readonly IRepository<ChatMessage> _chatMessages;
    private readonly IRepository<Club> _clubs;
    private readonly IRepository<Review> _reviews;
    private readonly IRepository<AdminAuditLog> _auditLogs;
    private readonly INotificationSender _notificationSender;
    private readonly IValidator<RejectVenueRequest> _rejectVenueValidator;
    private readonly IMotorRideService _motorRideService;
    private readonly IFootActivityService _footActivityService;

    public AdminService(
        IRepository<User> users,
        IRepository<Event> events,
        IRepository<Venue> venues,
        IRepository<Reservation> reservations,
        IRepository<EventParticipant> participants,
        IRepository<VenueSlot> slots,
        IRepository<Notification> notifications,
        IRepository<Post> posts,
        IRepository<PostComment> postComments,
        IRepository<ChatMessage> chatMessages,
        IRepository<Club> clubs,
        IRepository<Review> reviews,
        IRepository<AdminAuditLog> auditLogs,
        IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService,
        INotificationSender notificationSender,
        IValidator<RejectVenueRequest> rejectVenueValidator,
        IMotorRideService motorRideService,
        IFootActivityService footActivityService)
    {
        _users = users;
        _events = events;
        _venues = venues;
        _reservations = reservations;
        _participants = participants;
        _slots = slots;
        _notifications = notifications;
        _posts = posts;
        _postComments = postComments;
        _chatMessages = chatMessages;
        _clubs = clubs;
        _reviews = reviews;
        _auditLogs = auditLogs;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _notificationSender = notificationSender;
        _rejectVenueValidator = rejectVenueValidator;
        _motorRideService = motorRideService;
        _footActivityService = footActivityService;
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
        var query = _events.Query().AsNoTracking()
            .Include(x => x.Category)
            .Include(x => x.OrganizerUser)
            .Include(x => x.MotorRideDetail!)
                .ThenInclude(x => x.RestStops)
            .Include(x => x.FootActivityDetail!)
                .ThenInclude(x => x.RestStops);
        var total = await query.CountAsync(cancellationToken);
        var events = await query.OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .ToListAsync(cancellationToken);
        var items = events.Select(x => new EventListItemResponse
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
            IsJoinedByCurrentUser = false,
            MotorRideDetails = _motorRideService.TryMapDetail(x),
            FootActivityDetails = _footActivityService.TryMapDetail(x)
        }).ToList();
        return new PagedResult<EventListItemResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task<PagedResult<VenueListItemResponse>> GetVenuesAsync(int page, int pageSize, string? status = null, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        IQueryable<Venue> query = _venues.Query().AsNoTracking().Include(x => x.Slots);
        if (!string.IsNullOrWhiteSpace(status) && Enum.TryParse<VenueApprovalStatus>(status, true, out var approvalStatus))
        {
            query = query.Where(x => x.ApprovalStatus == approvalStatus);
        }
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
                HasAvailableSlotToday = x.Slots.Any(s => s.StartTime.Date == today && s.IsAvailable && !s.IsReserved),
                ApprovalStatus = x.ApprovalStatus.ToString(),
                IsVerified = x.ApprovalStatus == VenueApprovalStatus.Approved,
                HasOwnershipProof = !string.IsNullOrWhiteSpace(x.OwnershipProofUrl),
                OwnershipProofUrl = !string.IsNullOrWhiteSpace(x.OwnershipProofUrl)
                    ? $"/api/venues/{x.Id}/ownership-proof"
                    : null,
                OwnershipProofDocumentType = x.OwnershipProofDocumentType,
                OwnershipProofExpiresAt = x.OwnershipProofExpiresAt,
                VerificationNote = x.VerificationNote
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

    public async Task<PagedResult<AdminAuditLogResponse>> GetAuditLogsAsync(int page, int pageSize, string? action = null, string? targetType = null, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        IQueryable<AdminAuditLog> query = _auditLogs.Query().AsNoTracking().Include(x => x.AdminUser);
        if (!string.IsNullOrWhiteSpace(action))
        {
            query = query.Where(x => x.Action == action);
        }
        if (!string.IsNullOrWhiteSpace(targetType))
        {
            query = query.Where(x => x.TargetType == targetType);
        }

        var total = await query.CountAsync(cancellationToken);
        var items = await query.OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .Select(x => new AdminAuditLogResponse
            {
                Id = x.Id,
                AdminUserId = x.AdminUserId,
                AdminFullName = x.AdminUser.FullName,
                Action = x.Action,
                TargetType = x.TargetType,
                TargetId = x.TargetId,
                Summary = x.Summary,
                Reason = x.Reason,
                MetadataJson = x.MetadataJson,
                CreatedAt = x.CreatedAt
            })
            .ToListAsync(cancellationToken);

        return new PagedResult<AdminAuditLogResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task ApproveVenueAsync(Guid id, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var adminUserId = RequireUserId(_currentUserService);
        var venue = await _venues.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Mekan bulunamadi.");
        if (string.IsNullOrWhiteSpace(venue.OwnershipProofUrl))
        {
            throw new BusinessException("Kanit dokumani olmadan mekan onaylanamaz.");
        }
        venue.ApprovalStatus = VenueApprovalStatus.Approved;
        venue.IsActive = true;
        venue.ApprovedAt = DateTime.UtcNow;
        venue.ApprovedByUserId = adminUserId;
        venue.RejectedAt = null;
        venue.RejectedByUserId = null;
        venue.VerificationNote = null;
        _venues.Update(venue);
        var owner = await _users.GetByIdAsync(venue.OwnerUserId, cancellationToken)
            ?? throw new NotFoundException("Mekan sahibi bulunamadi.");
        if (owner.Role == UserRole.User)
        {
            owner.Role = UserRole.VenueOwner;
            _users.Update(owner);
        }
        await _notifications.AddAsync(new Notification
        {
            UserId = venue.OwnerUserId,
            Title = "Mekan onaylandi",
            Body = $"{venue.Name} artik yayinda. Slot acip rezervasyon alabilirsiniz.",
            Type = "VenueApproved"
        }, cancellationToken);
        await AddAuditLogAsync("VenueApproved", "Venue", venue.Id, $"{venue.Name} onaylandi.", null, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            venue.OwnerUserId,
            "Mekan onaylandi",
            $"{venue.Name} artik yayinda. Slot acip rezervasyon alabilirsiniz.",
            "VenueApproved",
            new Dictionary<string, string> { ["venueId"] = venue.Id.ToString() },
            cancellationToken);
    }

    public async Task RejectVenueAsync(Guid id, RejectVenueRequest request, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        await ValidateAsync(_rejectVenueValidator, request, cancellationToken);
        var adminUserId = RequireUserId(_currentUserService);
        var venue = await _venues.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Mekan bulunamadi.");
        venue.ApprovalStatus = VenueApprovalStatus.Rejected;
        venue.IsActive = false;
        venue.RejectedAt = DateTime.UtcNow;
        venue.RejectedByUserId = adminUserId;
        venue.ApprovedAt = null;
        venue.ApprovedByUserId = null;
        venue.VerificationNote = request.Reason.Trim();
        _venues.Update(venue);
        await _notifications.AddAsync(new Notification
        {
            UserId = venue.OwnerUserId,
            Title = "Mekan onayi reddedildi",
            Body = $"{venue.Name} icin ek kanit gerekiyor. Not: {venue.VerificationNote}",
            Type = "VenueRejected"
        }, cancellationToken);
        await AddAuditLogAsync("VenueRejected", "Venue", venue.Id, $"{venue.Name} reddedildi.", request.Reason, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(
            venue.OwnerUserId,
            "Mekan onayi reddedildi",
            $"{venue.Name} icin ek kanit gerekiyor. Not: {venue.VerificationNote}",
            "VenueRejected",
            new Dictionary<string, string> { ["venueId"] = venue.Id.ToString() },
            cancellationToken);
    }

    public async Task BlockUserAsync(Guid id, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var user = await _users.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        user.IsActive = false;
        _users.Update(user);
        await AddAuditLogAsync("UserBlocked", "User", user.Id, $"{user.FullName} bloklandi.", null, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task RemovePostAsync(Guid id, AdminModerationActionRequest request, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var post = await _posts.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Gonderi bulunamadi.");
        post.IsDeleted = true;
        post.DeletedAt = DateTime.UtcNow;
        post.UpdatedAt = DateTime.UtcNow;
        _posts.Update(post);
        await AddAuditLogAsync("PostRemoved", "Post", post.Id, "Gonderi kaldirildi.", request.Reason, cancellationToken);
        await NotifyModerationAsync(post.AuthorUserId, "Gonderin kaldirildi", request.Reason, "PostRemoved", new Dictionary<string, string> { ["postId"] = post.Id.ToString() }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task RemovePostCommentAsync(Guid id, AdminModerationActionRequest request, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var comment = await _postComments.Query().Include(x => x.Post).FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Yorum bulunamadi.");
        comment.IsDeleted = true;
        comment.DeletedAt = DateTime.UtcNow;
        comment.UpdatedAt = DateTime.UtcNow;
        if (comment.Post is not null)
        {
            comment.Post.CommentCount = Math.Max(0, comment.Post.CommentCount - 1);
            _posts.Update(comment.Post);
        }
        _postComments.Update(comment);
        await AddAuditLogAsync("CommentRemoved", "Comment", comment.Id, "Yorum kaldirildi.", request.Reason, cancellationToken);
        await NotifyModerationAsync(comment.UserId, "Yorumun kaldirildi", request.Reason, "CommentRemoved", new Dictionary<string, string> { ["commentId"] = comment.Id.ToString() }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task RemoveChatMessageAsync(Guid id, AdminModerationActionRequest request, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var message = await _chatMessages.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Mesaj bulunamadi.");
        message.IsDeleted = true;
        message.DeletedAt = DateTime.UtcNow;
        message.Text = "Bu mesaj moderasyon tarafindan kaldirildi.";
        _chatMessages.Update(message);
        await AddAuditLogAsync("MessageRemoved", "Message", message.Id, "Mesaj kaldirildi.", request.Reason, cancellationToken);
        if (message.SenderUserId.HasValue)
        {
            await NotifyModerationAsync(message.SenderUserId.Value, "Mesajin kaldirildi", request.Reason, "MessageRemoved", new Dictionary<string, string> { ["chatRoomId"] = message.ChatRoomId.ToString() }, cancellationToken);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task SuspendClubAsync(Guid id, AdminModerationActionRequest request, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var club = await _clubs.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Kulup bulunamadi.");
        club.IsDeleted = true;
        club.DeletedAt = DateTime.UtcNow;
        club.UpdatedAt = DateTime.UtcNow;
        _clubs.Update(club);
        await AddAuditLogAsync("ClubSuspended", "Club", club.Id, $"{club.Name} kapatildi.", request.Reason, cancellationToken);
        await NotifyModerationAsync(club.OwnerUserId, "Kulubun kapatildi", request.Reason, "ClubSuspended", new Dictionary<string, string> { ["clubId"] = club.Id.ToString() }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<PagedResult<AdminReviewResponse>> GetReviewsAsync(int page, int pageSize, string? targetType = null, Guid? targetId = null, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var query = _reviews.Query().AsNoTracking().Where(x => !x.IsDeleted);

        if (targetId.HasValue)
        {
            query = targetType?.ToLowerInvariant() switch
            {
                "venue" => query.Where(x => x.VenueId == targetId.Value),
                "user" => query.Where(x => x.ReviewedUserId == targetId.Value),
                _ => query.Where(x => x.VenueId == targetId.Value || x.ReviewedUserId == targetId.Value)
            };
        }

        var total = await query.CountAsync(cancellationToken);
        var rows = await query
            .OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .Select(x => new
            {
                x.Id,
                x.ReviewerUserId,
                x.ReviewedUserId,
                x.VenueId,
                x.EventId,
                x.Rating,
                x.Comment,
                x.CreatedAt
            })
            .ToListAsync(cancellationToken);

        if (rows.Count == 0)
        {
            return new PagedResult<AdminReviewResponse> { Items = Array.Empty<AdminReviewResponse>(), Page = page, PageSize = pageSize, TotalCount = total };
        }

        var userIds = rows.Select(x => x.ReviewerUserId)
            .Concat(rows.Where(x => x.ReviewedUserId.HasValue).Select(x => x.ReviewedUserId!.Value))
            .Distinct()
            .ToList();
        var venueIds = rows.Where(x => x.VenueId.HasValue).Select(x => x.VenueId!.Value).Distinct().ToList();
        var eventIds = rows.Where(x => x.EventId.HasValue).Select(x => x.EventId!.Value).Distinct().ToList();

        var userNames = await _users.Query().AsNoTracking()
            .Where(u => userIds.Contains(u.Id))
            .ToDictionaryAsync(u => u.Id, u => u.FullName, cancellationToken);
        var venueNames = venueIds.Count == 0
            ? new Dictionary<Guid, string>()
            : await _venues.Query().AsNoTracking()
                .Where(v => venueIds.Contains(v.Id))
                .ToDictionaryAsync(v => v.Id, v => v.Name, cancellationToken);
        var eventTitles = eventIds.Count == 0
            ? new Dictionary<Guid, string>()
            : await _events.Query().AsNoTracking()
                .Where(e => eventIds.Contains(e.Id))
                .ToDictionaryAsync(e => e.Id, e => e.Title, cancellationToken);

        var items = rows.Select(row => new AdminReviewResponse
        {
            Id = row.Id,
            ReviewerUserId = row.ReviewerUserId,
            ReviewerName = userNames.GetValueOrDefault(row.ReviewerUserId, "Bilinmeyen"),
            ReviewedUserId = row.ReviewedUserId,
            ReviewedUserName = row.ReviewedUserId.HasValue ? userNames.GetValueOrDefault(row.ReviewedUserId.Value) : null,
            VenueId = row.VenueId,
            VenueName = row.VenueId.HasValue ? venueNames.GetValueOrDefault(row.VenueId.Value) : null,
            EventId = row.EventId,
            EventTitle = row.EventId.HasValue ? eventTitles.GetValueOrDefault(row.EventId.Value) : null,
            Rating = row.Rating,
            Comment = row.Comment,
            CreatedAt = row.CreatedAt
        }).ToList();

        return new PagedResult<AdminReviewResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task<PagedResult<AdminPostCommentResponse>> GetPostCommentsForAdminAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var query = _postComments.Query().AsNoTracking().Where(x => !x.IsDeleted);

        var total = await query.CountAsync(cancellationToken);
        var rows = await query
            .OrderByDescending(x => x.CreatedAt)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .Select(x => new
            {
                x.Id,
                x.PostId,
                x.UserId,
                x.Text,
                x.ParentCommentId,
                x.CreatedAt
            })
            .ToListAsync(cancellationToken);

        if (rows.Count == 0)
        {
            return new PagedResult<AdminPostCommentResponse> { Items = Array.Empty<AdminPostCommentResponse>(), Page = page, PageSize = pageSize, TotalCount = total };
        }

        var userIds = rows.Select(x => x.UserId).Distinct().ToList();
        var postIds = rows.Select(x => x.PostId).Distinct().ToList();

        var userNames = await _users.Query().AsNoTracking()
            .Where(u => userIds.Contains(u.Id))
            .ToDictionaryAsync(u => u.Id, u => u.FullName, cancellationToken);
        var posts = await _posts.Query().AsNoTracking()
            .Where(p => postIds.Contains(p.Id))
            .Select(p => new { p.Id, p.Text, p.AuthorUserId })
            .ToListAsync(cancellationToken);
        var postMap = posts.ToDictionary(p => p.Id);
        var authorIds = posts.Select(p => p.AuthorUserId).Distinct().ToList();
        var authorNames = authorIds.Count == 0
            ? new Dictionary<Guid, string>()
            : await _users.Query().AsNoTracking()
                .Where(u => authorIds.Contains(u.Id))
                .ToDictionaryAsync(u => u.Id, u => u.FullName, cancellationToken);

        var items = rows.Select(row =>
        {
            postMap.TryGetValue(row.PostId, out var post);
            return new AdminPostCommentResponse
            {
                Id = row.Id,
                PostId = row.PostId,
                UserId = row.UserId,
                FullName = userNames.GetValueOrDefault(row.UserId, "Bilinmeyen"),
                Text = row.Text,
                ParentCommentId = row.ParentCommentId,
                CreatedAt = row.CreatedAt,
                PostAuthorName = post is null ? null : authorNames.GetValueOrDefault(post.AuthorUserId),
                PostTextPreview = post?.Text is { Length: > 0 } text
                    ? (text.Length > 120 ? text[..120] + "…" : text)
                    : null
            };
        }).ToList();

        return new PagedResult<AdminPostCommentResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task RemoveReviewAsync(Guid id, AdminModerationActionRequest request, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var review = await _reviews.Query().Include(x => x.Venue).Include(x => x.ReviewedUser)
            .FirstOrDefaultAsync(x => x.Id == id, cancellationToken)
            ?? throw new NotFoundException("Yorum bulunamadi.");

        review.IsDeleted = true;
        review.DeletedAt = DateTime.UtcNow;
        review.UpdatedAt = DateTime.UtcNow;
        _reviews.Update(review);

        if (review.VenueId.HasValue)
        {
            var venue = review.Venue ?? await _venues.GetByIdAsync(review.VenueId.Value, cancellationToken);
            if (venue is not null)
            {
                var average = await _reviews.Query()
                    .Where(x => x.VenueId == review.VenueId && !x.IsDeleted)
                    .Select(x => (decimal?)x.Rating)
                    .AverageAsync(cancellationToken);
                venue.Rating = average ?? 0;
                _venues.Update(venue);
            }
        }

        if (review.ReviewedUserId.HasValue)
        {
            var user = review.ReviewedUser ?? await _users.GetByIdAsync(review.ReviewedUserId.Value, cancellationToken);
            if (user is not null)
            {
                var average = await _reviews.Query()
                    .Where(x => x.ReviewedUserId == review.ReviewedUserId && !x.IsDeleted)
                    .Select(x => (decimal?)x.Rating)
                    .AverageAsync(cancellationToken);
                user.Rating = average ?? 0;
                _users.Update(user);
            }
        }

        await AddAuditLogAsync("ReviewRemoved", "Review", review.Id, "Degerlendirme kaldirildi.", request.Reason, cancellationToken);
        await NotifyModerationAsync(review.ReviewerUserId, "Degerlendirmen kaldirildi", request.Reason, "ReviewRemoved", new Dictionary<string, string> { ["reviewId"] = review.Id.ToString() }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<AdminMotorRideStatsResponse> GetMotorRideStatsAsync(CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var statuses = await _events.Query().AsNoTracking()
            .Where(x => x.MotorRideDetail != null)
            .Select(x => x.MotorRideDetail!.SessionStatus)
            .ToListAsync(cancellationToken);

        return new AdminMotorRideStatsResponse
        {
            TotalMotorEvents = statuses.Count,
            ActiveRides = statuses.Count(x => x is MotorRideSessionStatus.InProgress or MotorRideSessionStatus.AtRestStop or MotorRideSessionStatus.Briefing),
            ScheduledRides = statuses.Count(x => x == MotorRideSessionStatus.Scheduled),
            CompletedRides = statuses.Count(x => x == MotorRideSessionStatus.Completed),
            CancelledRides = statuses.Count(x => x == MotorRideSessionStatus.Cancelled)
        };
    }

    public async Task<PagedResult<EventListItemResponse>> GetMotorRidesAsync(int page, int pageSize, string? sessionStatus = null, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var query = _events.Query().AsNoTracking()
            .Include(x => x.Category)
            .Include(x => x.OrganizerUser)
            .Include(x => x.MotorRideDetail!)
                .ThenInclude(x => x.RestStops)
            .Where(x => x.MotorRideDetail != null);

        if (!string.IsNullOrWhiteSpace(sessionStatus))
        {
            if (string.Equals(sessionStatus, "Active", StringComparison.OrdinalIgnoreCase))
            {
                query = query.Where(x =>
                    x.MotorRideDetail!.SessionStatus == MotorRideSessionStatus.Briefing ||
                    x.MotorRideDetail!.SessionStatus == MotorRideSessionStatus.InProgress ||
                    x.MotorRideDetail!.SessionStatus == MotorRideSessionStatus.AtRestStop);
            }
            else if (Enum.TryParse<MotorRideSessionStatus>(sessionStatus, true, out var parsedStatus))
            {
                query = query.Where(x => x.MotorRideDetail!.SessionStatus == parsedStatus);
            }
        }

        var total = await query.CountAsync(cancellationToken);
        var events = await query.OrderByDescending(x => x.StartDate)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .ToListAsync(cancellationToken);

        var items = events.Select(x => new EventListItemResponse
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
            IsJoinedByCurrentUser = false,
            MotorRideDetails = _motorRideService.TryMapDetail(x)
        }).ToList();

        return new PagedResult<EventListItemResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task AdminCompleteMotorRideAsync(Guid eventId, bool force, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        await _motorRideService.CompleteRideAsync(eventId, force, cancellationToken);
        await AddAuditLogAsync(
            "MotorRideCompleted",
            "Event",
            eventId,
            force ? "Motor surusu admin tarafindan zorla tamamlandi." : "Motor surusu admin tarafindan tamamlandi.",
            null,
            cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task AdminCancelMotorRideAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        await _motorRideService.CancelRideAsync(eventId, cancellationToken);
        await AddAuditLogAsync("MotorRideCancelled", "Event", eventId, "Motor surusu admin tarafindan iptal edildi.", null, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<AdminFootActivityStatsResponse> GetFootActivityStatsAsync(CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var details = await _events.Query().AsNoTracking()
            .Where(x => x.FootActivityDetail != null)
            .Select(x => new { x.FootActivityDetail!.SessionStatus, x.FootActivityDetail.Mode })
            .ToListAsync(cancellationToken);

        return new AdminFootActivityStatsResponse
        {
            TotalFootEvents = details.Count,
            ActiveSessions = details.Count(x => x.SessionStatus is FootActivitySessionStatus.InProgress or FootActivitySessionStatus.AtRestStop or FootActivitySessionStatus.Briefing),
            ScheduledSessions = details.Count(x => x.SessionStatus == FootActivitySessionStatus.Scheduled),
            CompletedSessions = details.Count(x => x.SessionStatus == FootActivitySessionStatus.Completed),
            CancelledSessions = details.Count(x => x.SessionStatus == FootActivitySessionStatus.Cancelled),
            WalkEvents = details.Count(x => x.Mode == FootActivityMode.Walk),
            RunEvents = details.Count(x => x.Mode == FootActivityMode.Run)
        };
    }

    public async Task<PagedResult<EventListItemResponse>> GetFootActivitiesAsync(int page, int pageSize, string? sessionStatus = null, string? mode = null, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        var query = _events.Query().AsNoTracking()
            .Include(x => x.Category)
            .Include(x => x.OrganizerUser)
            .Include(x => x.FootActivityDetail!)
                .ThenInclude(x => x.RestStops)
            .Where(x => x.FootActivityDetail != null);

        if (!string.IsNullOrWhiteSpace(sessionStatus))
        {
            if (string.Equals(sessionStatus, "Active", StringComparison.OrdinalIgnoreCase))
            {
                query = query.Where(x =>
                    x.FootActivityDetail!.SessionStatus == FootActivitySessionStatus.Briefing ||
                    x.FootActivityDetail!.SessionStatus == FootActivitySessionStatus.InProgress ||
                    x.FootActivityDetail!.SessionStatus == FootActivitySessionStatus.AtRestStop);
            }
            else if (Enum.TryParse<FootActivitySessionStatus>(sessionStatus, true, out var parsedStatus))
            {
                query = query.Where(x => x.FootActivityDetail!.SessionStatus == parsedStatus);
            }
        }

        if (!string.IsNullOrWhiteSpace(mode) && Enum.TryParse<FootActivityMode>(mode, true, out var parsedMode))
        {
            query = query.Where(x => x.FootActivityDetail!.Mode == parsedMode);
        }

        var total = await query.CountAsync(cancellationToken);
        var events = await query.OrderByDescending(x => x.StartDate)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .ToListAsync(cancellationToken);

        var items = events.Select(x => new EventListItemResponse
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
            IsJoinedByCurrentUser = false,
            FootActivityDetails = _footActivityService.TryMapDetail(x)
        }).ToList();

        return new PagedResult<EventListItemResponse> { Items = items, Page = page, PageSize = pageSize, TotalCount = total };
    }

    public async Task AdminCompleteFootActivityAsync(Guid eventId, bool force, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        await _footActivityService.CompleteActivityAsync(eventId, force, cancellationToken);
        await AddAuditLogAsync(
            "FootActivityCompleted",
            "Event",
            eventId,
            force ? "Yuruyus/kosu etkinligi admin tarafindan zorla tamamlandi." : "Yuruyus/kosu etkinligi admin tarafindan tamamlandi.",
            null,
            cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task AdminCancelFootActivityAsync(Guid eventId, CancellationToken cancellationToken = default)
    {
        RequireRole(_currentUserService, nameof(UserRole.Admin));
        await _footActivityService.CancelActivityAsync(eventId, cancellationToken);
        await AddAuditLogAsync("FootActivityCancelled", "Event", eventId, "Yuruyus/kosu etkinligi admin tarafindan iptal edildi.", null, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    private async Task NotifyModerationAsync(Guid userId, string title, string? reason, string type, IDictionary<string, string> data, CancellationToken cancellationToken)
    {
        var body = string.IsNullOrWhiteSpace(reason)
            ? "Icerik moderasyon kurallari nedeniyle kaldirildi."
            : $"Icerik moderasyon kurallari nedeniyle kaldirildi. Gerekce: {reason.Trim()}";
        await _notifications.AddAsync(new Notification { UserId = userId, Title = title, Body = body, Type = type, DataJson = NotificationData.Serialize(data) }, cancellationToken);
        await _notificationSender.SendAsync(userId, title, body, type, data, cancellationToken);
    }

    private async Task AddAuditLogAsync(string action, string targetType, Guid? targetId, string summary, string? reason, CancellationToken cancellationToken)
        => await _auditLogs.AddAsync(new AdminAuditLog
        {
            AdminUserId = RequireUserId(_currentUserService),
            Action = action,
            TargetType = targetType,
            TargetId = targetId,
            Summary = summary,
            Reason = string.IsNullOrWhiteSpace(reason) ? null : reason.Trim()
        }, cancellationToken);
}
