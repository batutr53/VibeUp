using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Abstractions;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Common.Models;
using VibeUp.Application.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Application.Services;

public sealed class ExperienceService : ServiceBase, IExperienceService
{
    private readonly IRepository<User> _users;
    private readonly IRepository<Club> _clubs;
    private readonly IRepository<ClubFavorite> _clubFavorites;
    private readonly IRepository<ClubMember> _clubMembers;
    private readonly IRepository<VenueFavorite> _venueFavorites;
    private readonly IRepository<Event> _events;
    private readonly IRepository<EventParticipant> _participants;
    private readonly IRepository<Notification> _notifications;
    private readonly IRepository<TrustScoreAdjustment> _adjustments;
    private readonly IRepository<TrustScoreAppeal> _appeals;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUser;
    private readonly INotificationSender _notificationSender;

    public ExperienceService(IRepository<User> users, IRepository<Club> clubs, IRepository<ClubFavorite> clubFavorites,
        IRepository<ClubMember> clubMembers, IRepository<VenueFavorite> venueFavorites, IRepository<Event> events,
        IRepository<EventParticipant> participants, IRepository<Notification> notifications,
        IRepository<TrustScoreAdjustment> adjustments, IRepository<TrustScoreAppeal> appeals, IUnitOfWork unitOfWork,
        ICurrentUserService currentUser, INotificationSender notificationSender)
    {
        _users = users; _clubs = clubs; _clubFavorites = clubFavorites; _clubMembers = clubMembers;
        _venueFavorites = venueFavorites; _events = events; _participants = participants; _notifications = notifications; _adjustments = adjustments; _appeals = appeals;
        _unitOfWork = unitOfWork; _currentUser = currentUser; _notificationSender = notificationSender;
    }

    public async Task<FavoritesResponse> GetFavoritesAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUser);
        var clubs = await _clubFavorites.Query().AsNoTracking().Where(x => x.UserId == userId)
            .Select(x => new ClubResponse { Id = x.Club.Id, OwnerUserId = x.Club.OwnerUserId, Name = x.Club.Name, Slug = x.Club.Slug,
                Description = x.Club.Description, AvatarUrl = x.Club.AvatarUrl, CoverImageUrl = x.Club.CoverImageUrl,
                Visibility = x.Club.Visibility.ToString(), FollowerCount = x.Club.FollowerCount, MemberCount = x.Club.MemberCount,
                IsFavoriteByCurrentUser = true }).ToListAsync(cancellationToken);
        var venues = await _venueFavorites.Query().AsNoTracking().Where(x => x.UserId == userId)
            .Select(x => new VenueListItemResponse { Id = x.Venue.Id, Name = x.Venue.Name, Type = x.Venue.Type.ToString(),
                City = x.Venue.City, District = x.Venue.District, Address = x.Venue.Address, Latitude = x.Venue.Latitude,
                Longitude = x.Venue.Longitude, ImageUrl = x.Venue.ImageUrl, Rating = x.Venue.Rating, PricePerHour = x.Venue.PricePerHour,
                IsVerified = x.Venue.ApprovalStatus == VenueApprovalStatus.Approved, IsFavoriteByCurrentUser = true }).ToListAsync(cancellationToken);
        return new FavoritesResponse { Clubs = clubs, Venues = venues };
    }

    public async Task<TrustScoreSummaryResponse> GetTrustScoreAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUser);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        var noShows = await _adjustments.Query().AsNoTracking().CountAsync(x => x.UserId == userId && x.SourceType == "Reservation" && x.Delta < 0, cancellationToken);
        return new TrustScoreSummaryResponse { Score = user.TrustScore, Label = Label(user.TrustScore), SanctionLevel = SanctionLevel(noShows), RepeatedNoShowCount = noShows,
            Adjustments = await _adjustments.Query().AsNoTracking().Where(x => x.UserId == userId).OrderByDescending(x => x.CreatedAt)
                .Take(30).Select(x => new TrustScoreAdjustmentResponse { Id = x.Id, Delta = x.Delta, ScoreAfter = x.ScoreAfter, Reason = x.Reason, SourceType = x.SourceType, SourceId = x.SourceId, CreatedAt = x.CreatedAt }).ToListAsync(cancellationToken),
            Appeals = await _appeals.Query().AsNoTracking().Where(x => x.UserId == userId).OrderByDescending(x => x.CreatedAt)
                .Select(x => new TrustScoreAppealResponse { Id = x.Id, UserId = x.UserId, UserFullName = user.FullName, Reason = x.Reason, Status = x.Status, AdminNote = x.AdminNote, CreatedAt = x.CreatedAt, ReviewedAt = x.ReviewedAt }).ToListAsync(cancellationToken) };
    }

    public async Task<TrustScoreAppealResponse> CreateTrustScoreAppealAsync(CreateTrustScoreAppealRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUser);
        if (string.IsNullOrWhiteSpace(request.Reason) || request.Reason.Trim().Length < 10) throw new BusinessException("Itiraz aciklamasi en az 10 karakter olmali.");
        if (await _appeals.Query().AnyAsync(x => x.UserId == userId && x.Status == "Open", cancellationToken)) throw new BusinessException("Zaten acik bir guven puani itirazin var.");
        var appeal = new TrustScoreAppeal { UserId = userId, Reason = request.Reason.Trim() };
        await _appeals.AddAsync(appeal, cancellationToken); await _unitOfWork.SaveChangesAsync(cancellationToken);
        var user = await _users.GetByIdAsync(userId, cancellationToken);
        return new TrustScoreAppealResponse { Id = appeal.Id, UserId = userId, UserFullName = user?.FullName ?? "", Reason = appeal.Reason, Status = appeal.Status, CreatedAt = appeal.CreatedAt };
    }

    public async Task<IReadOnlyCollection<ClubCalendarEventResponse>> GetClubCalendarAsync(Guid clubId, int year, int month, CancellationToken cancellationToken = default)
    {
        var start = new DateTime(year, month, 1, 0, 0, 0, DateTimeKind.Utc); var end = start.AddMonths(1);
        return await _events.Query().AsNoTracking().Where(x => x.ClubId == clubId && x.StartDate >= start && x.StartDate < end)
            .OrderBy(x => x.StartDate).Select(x => MapCalendar(x)).ToListAsync(cancellationToken);
    }

    public async Task<IReadOnlyCollection<ClubCalendarEventResponse>> UpdateClubEventSeriesAsync(Guid clubId, Guid recurrenceGroupId, UpdateClubEventSeriesRequest request, CancellationToken cancellationToken = default)
    {
        await RequireClubManagerAsync(clubId, cancellationToken);
        if (string.IsNullOrWhiteSpace(request.Title)) throw new BusinessException("Etkinlik basligi bos olamaz.");
        var events = await _events.Query().Where(x => x.ClubId == clubId && x.RecurrenceGroupId == recurrenceGroupId && x.StartDate > DateTime.UtcNow).ToListAsync(cancellationToken);
        foreach (var evt in events) { evt.Title = request.Title.Trim(); _events.Update(evt); }
        await NotifyParticipantsAsync(events, "Etkinlik serisi guncellendi", $"{request.Title.Trim()} serisinin takvim bilgileri guncellendi.", cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken); return events.Select(MapCalendar).ToList();
    }

    public async Task CancelClubEventSeriesAsync(Guid clubId, Guid recurrenceGroupId, CancellationToken cancellationToken = default)
    {
        await RequireClubManagerAsync(clubId, cancellationToken);
        var events = await _events.Query().Where(x => x.ClubId == clubId && x.RecurrenceGroupId == recurrenceGroupId && x.StartDate > DateTime.UtcNow).ToListAsync(cancellationToken);
        foreach (var evt in events) { evt.Status = EventStatus.Cancelled; _events.Update(evt); }
        await NotifyParticipantsAsync(events, "Etkinlik serisi iptal edildi", "Katildigin etkinlik serisinin ileri tarihli oturumlari iptal edildi.", cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<ClubCalendarEventResponse> UpdateClubCalendarEventAsync(Guid clubId, Guid eventId, UpdateClubCalendarEventRequest request, CancellationToken cancellationToken = default)
    {
        await RequireClubManagerAsync(clubId, cancellationToken);
        if (string.IsNullOrWhiteSpace(request.Title) || request.EndDate <= request.StartDate) throw new BusinessException("Gecerli etkinlik basligi ve zaman araligi gerekli.");
        var evt = await _events.Query().FirstOrDefaultAsync(x => x.Id == eventId && x.ClubId == clubId, cancellationToken) ?? throw new NotFoundException("Etkinlik bulunamadi.");
        evt.Title = request.Title.Trim(); evt.StartDate = request.StartDate.ToUniversalTime(); evt.EndDate = request.EndDate.ToUniversalTime(); _events.Update(evt);
        await NotifyParticipantsAsync([evt], "Etkinlik guncellendi", $"{evt.Title} icin takvim bilgileri guncellendi.", cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken); return MapCalendar(evt);
    }

    public async Task CancelClubCalendarEventAsync(Guid clubId, Guid eventId, CancellationToken cancellationToken = default)
    {
        await RequireClubManagerAsync(clubId, cancellationToken);
        var evt = await _events.Query().FirstOrDefaultAsync(x => x.Id == eventId && x.ClubId == clubId, cancellationToken) ?? throw new NotFoundException("Etkinlik bulunamadi.");
        evt.Status = EventStatus.Cancelled; _events.Update(evt);
        await NotifyParticipantsAsync([evt], "Etkinlik iptal edildi", $"{evt.Title} etkinligi iptal edildi.", cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    private async Task NotifyParticipantsAsync(IEnumerable<Event> events, string title, string body, CancellationToken cancellationToken)
    {
        foreach (var evt in events)
        {
            var userIds = await _participants.Query().AsNoTracking().Where(x => x.EventId == evt.Id && x.Status == EventParticipantStatus.Approved).Select(x => x.UserId).Distinct().ToListAsync(cancellationToken);
            foreach (var userId in userIds)
            {
                var data = new Dictionary<string, string> { ["eventId"] = evt.Id.ToString() };
                await _notifications.AddAsync(new Notification { UserId = userId, Title = title, Body = body, Type = "EventCalendarChanged", DataJson = NotificationData.Serialize(data) }, cancellationToken);
                await _notificationSender.SendAsync(userId, title, body, "EventCalendarChanged", data, cancellationToken);
            }
        }
    }

    private async Task RequireClubManagerAsync(Guid clubId, CancellationToken cancellationToken)
    {
        var userId = RequireUserId(_currentUser); var club = await _clubs.GetByIdAsync(clubId, cancellationToken) ?? throw new NotFoundException("Kulup bulunamadi.");
        if (club.OwnerUserId != userId && !await _clubMembers.Query().AnyAsync(x => x.ClubId == clubId && x.UserId == userId && x.CanManageEvents, cancellationToken)) throw new ForbiddenException("Kulup takvimini yonetme yetkin yok.");
    }
    private static ClubCalendarEventResponse MapCalendar(Event x) => new() { Id = x.Id, Title = x.Title, StartDate = x.StartDate, EndDate = x.EndDate, CurrentParticipants = x.CurrentParticipants, MaxParticipants = x.MaxParticipants, RecurrenceGroupId = x.RecurrenceGroupId, RecurrenceIndex = x.RecurrenceIndex };
    private static string Label(int score) => score >= 90 ? "Cok guvenilir" : score >= 70 ? "Guvenilir" : score >= 50 ? "Dikkatli" : "Riskli";
    private static string SanctionLevel(int noShows) => noShows >= 5 ? "Yuksek" : noShows >= 3 ? "Orta" : noShows >= 1 ? "Uyari" : "Yok";
}

public sealed class AdminInsightsService : ServiceBase, IAdminInsightsService
{
    private readonly IRepository<PaymentTransaction> _payments; private readonly IRepository<TrustScoreAppeal> _appeals;
    private readonly IRepository<TrustScoreAdjustment> _adjustments; private readonly IRepository<User> _users;
    private readonly IRepository<AdminAuditLog> _logs; private readonly IUnitOfWork _unitOfWork; private readonly ICurrentUserService _currentUser; private readonly ITrPosService _trPos;
    public AdminInsightsService(IRepository<PaymentTransaction> payments, IRepository<TrustScoreAppeal> appeals, IRepository<TrustScoreAdjustment> adjustments, IRepository<User> users, IRepository<AdminAuditLog> logs, IUnitOfWork unitOfWork, ICurrentUserService currentUser,ITrPosService trPos)
    { _payments = payments; _appeals = appeals; _adjustments = adjustments; _users = users; _logs = logs; _unitOfWork = unitOfWork; _currentUser = currentUser;_trPos=trPos; }
    public async Task<PagedResult<AdminPaymentTransactionResponse>> GetPaymentTransactionsAsync(int page, int pageSize, CancellationToken cancellationToken = default)
    { RequireRole(_currentUser, nameof(UserRole.Admin)); var q = _payments.Query().AsNoTracking(); var total = await q.CountAsync(cancellationToken); var items = await q.OrderByDescending(x => x.CreatedAt).Skip((page-1)*pageSize).Take(pageSize).Select(x => new AdminPaymentTransactionResponse { Id=x.Id, ReservationId=x.ReservationId, VenueName=x.Reservation.Venue.Name, UserFullName=x.User.FullName, Amount=x.Amount, Status=x.Status.ToString(), Provider=x.Provider, ProviderTransactionId=x.ProviderTransactionId, ProviderOrderId=x.ProviderOrderId, ProviderResponseJson=x.ProviderResponseJson, FailureReason=x.FailureReason, CreatedAt=x.CreatedAt }).ToListAsync(cancellationToken); return new() { Items=items, Page=page, PageSize=pageSize, TotalCount=total }; }
    public async Task<AdminPaymentDetailResponse> GetPaymentTransactionAsync(Guid id,CancellationToken cancellationToken=default)
    { RequireRole(_currentUser,nameof(UserRole.Admin));var p=await _payments.Query().Include(x=>x.User).Include(x=>x.Reservation).ThenInclude(x=>x.Venue).Include(x=>x.Reservation).ThenInclude(x=>x.History).Include(x=>x.Reservation).ThenInclude(x=>x.PaymentTransactions).FirstOrDefaultAsync(x=>x.Id==id,cancellationToken)??throw new NotFoundException("Odeme bulunamadi.");AdminPaymentTransactionResponse Map(PaymentTransaction x)=>new(){Id=x.Id,ReservationId=x.ReservationId,VenueName=p.Reservation.Venue.Name,UserFullName=p.User.FullName,Amount=x.Amount,Status=x.Status.ToString(),Provider=x.Provider,ProviderTransactionId=x.ProviderTransactionId,ProviderOrderId=x.ProviderOrderId,ProviderResponseJson=x.ProviderResponseJson,FailureReason=x.FailureReason,CreatedAt=x.CreatedAt};return new(){Transaction=Map(p),ReservationStatus=p.Reservation.Status.ToString(),PaymentStatus=p.Reservation.PaymentStatus.ToString(),TotalAmount=p.Reservation.TotalAmount,RefundedAmount=p.Reservation.PaymentTransactions.Where(x=>x.Status==PaymentStatus.Refunded).Sum(x=>x.Amount),RelatedTransactions=p.Reservation.PaymentTransactions.OrderByDescending(x=>x.CreatedAt).Select(Map).ToList(),ReservationHistory=p.Reservation.History.OrderByDescending(x=>x.CreatedAt).Select(x=>new AdminPaymentReservationHistoryResponse{OperationType=x.OperationType,Note=x.Note,PreviousStatus=x.PreviousStatus,NewStatus=x.NewStatus,CreatedAt=x.CreatedAt}).ToList()}; }
    public async Task<AdminPaymentDetailResponse> RefreshPaymentTransactionAsync(Guid id,CancellationToken cancellationToken=default)
    {RequireRole(_currentUser,nameof(UserRole.Admin));var p=await _payments.GetByIdAsync(id,cancellationToken)??throw new NotFoundException("Odeme bulunamadi.");if(p.Provider!="TRPOS"||string.IsNullOrWhiteSpace(p.ProviderOrderId))throw new BusinessException("Bu hareket TRPOS sorgulamasini desteklemiyor.");var result=await _trPos.InquiryAsync(p.ProviderOrderId,cancellationToken);p.ProviderResponseJson=result.RawResponseJson;p.FailureReason=result.IsSuccess?null:result.FailureReason;p.ProviderTransactionId??=result.TransactionNumber;_payments.Update(p);await _unitOfWork.SaveChangesAsync(cancellationToken);return await GetPaymentTransactionAsync(id,cancellationToken);}
    public async Task<PagedResult<TrustScoreAppealResponse>> GetTrustScoreAppealsAsync(int page,int pageSize,string? status,CancellationToken cancellationToken=default)
    { RequireRole(_currentUser,nameof(UserRole.Admin)); var q=_appeals.Query().AsNoTracking(); if(!string.IsNullOrWhiteSpace(status))q=q.Where(x=>x.Status==status); var total=await q.CountAsync(cancellationToken); var items=await q.OrderByDescending(x=>x.CreatedAt).Skip((page-1)*pageSize).Take(pageSize).Select(x=>new TrustScoreAppealResponse{Id=x.Id,UserId=x.UserId,UserFullName=x.User.FullName,Reason=x.Reason,Status=x.Status,AdminNote=x.AdminNote,CreatedAt=x.CreatedAt,ReviewedAt=x.ReviewedAt}).ToListAsync(cancellationToken); return new(){Items=items,Page=page,PageSize=pageSize,TotalCount=total};}
    public async Task<TrustScoreAppealResponse> ResolveTrustScoreAppealAsync(Guid id,AdminResolveTrustScoreAppealRequest request,CancellationToken cancellationToken=default)
    { RequireRole(_currentUser,nameof(UserRole.Admin)); var a=await _appeals.Query().Include(x=>x.User).FirstOrDefaultAsync(x=>x.Id==id,cancellationToken)??throw new NotFoundException("Itiraz bulunamadi.");if(a.Status!="Open")throw new BusinessException("Itiraz daha once sonuclandirildi.");a.Status=request.Status.Trim();a.AdminNote=request.Note?.Trim();a.ReviewedByUserId=RequireUserId(_currentUser);a.ReviewedAt=DateTime.UtcNow;_appeals.Update(a);if(a.Status=="Approved"){var delta=Math.Min(8,100-a.User.TrustScore);a.User.TrustScore+=delta;_users.Update(a.User);await _adjustments.AddAsync(new(){UserId=a.UserId,Delta=delta,ScoreAfter=a.User.TrustScore,Reason="Onaylanan no-show itirazi telafisi",SourceType="TrustScoreAppeal",SourceId=a.Id},cancellationToken);}await Log("TrustAppealResolved","TrustScoreAppeal",a.Id,$"{a.User.FullName} itirazi {a.Status} olarak kapatildi.",request.Note,cancellationToken);await _unitOfWork.SaveChangesAsync(cancellationToken);return new(){Id=a.Id,UserId=a.UserId,UserFullName=a.User.FullName,Reason=a.Reason,Status=a.Status,AdminNote=a.AdminNote,CreatedAt=a.CreatedAt,ReviewedAt=a.ReviewedAt};}
    public async Task<TrustScoreSummaryResponse> AdjustTrustScoreAsync(Guid userId,AdminAdjustTrustScoreRequest request,CancellationToken cancellationToken=default)
    { RequireRole(_currentUser,nameof(UserRole.Admin)); if(request.Delta is < -100 or > 100||string.IsNullOrWhiteSpace(request.Reason))throw new BusinessException("Gecerli puan farki ve gerekce gerekli.");var u=await _users.GetByIdAsync(userId,cancellationToken)??throw new NotFoundException("Kullanici bulunamadi.");u.TrustScore=Math.Clamp(u.TrustScore+request.Delta,0,100);_users.Update(u);await _adjustments.AddAsync(new(){UserId=userId,Delta=request.Delta,ScoreAfter=u.TrustScore,Reason=request.Reason.Trim(),SourceType="Admin"},cancellationToken);await Log("TrustScoreAdjusted","User",userId,$"{u.FullName} guven puani {request.Delta:+#;-#;0} degisti.",request.Reason,cancellationToken);await _unitOfWork.SaveChangesAsync(cancellationToken);return new(){Score=u.TrustScore,Label=u.TrustScore>=70?"Guvenilir":"Riskli"};}
    private Task Log(string action,string targetType,Guid id,string summary,string? reason,CancellationToken ct)=>_logs.AddAsync(new(){AdminUserId=RequireUserId(_currentUser),Action=action,TargetType=targetType,TargetId=id,Summary=summary,Reason=reason},ct);
}
