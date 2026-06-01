using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public sealed class PremiumNotificationService : ServiceBase, IPremiumNotificationService
{
    private readonly IRepository<Notification> _notifications;
    private readonly IRepository<PremiumPurchase> _purchases;
    private readonly IRepository<Event> _events;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly INotificationSender _notificationSender;

    public PremiumNotificationService(
        IRepository<Notification> notifications,
        IRepository<PremiumPurchase> purchases,
        IRepository<Event> events,
        IUnitOfWork unitOfWork,
        IDateTimeProvider dateTimeProvider,
        INotificationSender notificationSender)
    {
        _notifications = notifications;
        _purchases = purchases;
        _events = events;
        _unitOfWork = unitOfWork;
        _dateTimeProvider = dateTimeProvider;
        _notificationSender = notificationSender;
    }

    public async Task NotifySubscriptionActivatedAsync(Guid userId, string planName, CancellationToken cancellationToken = default)
        => await SendAsync(userId, "Premium abonelik aktif", $"{planName} planin aktif edildi.", "SubscriptionActivated", null, cancellationToken);

    public async Task NotifySubscriptionCancelledAsync(Guid userId, string planName, CancellationToken cancellationToken = default)
        => await SendAsync(userId, "Premium abonelik iptal edildi", $"{planName} aboneligin iptal edildi.", "SubscriptionCancelled", null, cancellationToken);

    public async Task NotifyUsageLimitWarningAsync(Guid userId, string featureCode, int used, int limit, CancellationToken cancellationToken = default)
    {
        if (limit <= 0 || used < (int)Math.Ceiling(limit * 0.8)) return;
        await SendAsync(userId, "Kullanim limitine yaklastin", $"{DescribeFeature(featureCode)}: {used}/{limit}", "UsageLimitWarning",
            new Dictionary<string, string> { ["featureCode"] = featureCode, ["used"] = used.ToString(), ["limit"] = limit.ToString() }, cancellationToken);
    }

    public async Task NotifyUsageLimitExceededAsync(Guid userId, string featureCode, int used, int limit, CancellationToken cancellationToken = default)
        => await SendAsync(userId, "Kullanim limiti doldu", $"{DescribeFeature(featureCode)} limitine ulastin ({used}/{limit}).", "UsageLimitExceeded",
            new Dictionary<string, string> { ["featureCode"] = featureCode }, cancellationToken);

    public async Task NotifyEventBoostActivatedAsync(Guid userId, Guid eventId, DateTime? endsAt, CancellationToken cancellationToken = default)
    {
        var endsText = endsAt.HasValue ? endsAt.Value.ToString("dd.MM.yyyy HH:mm") : "belirsiz";
        await SendAsync(userId, "Etkinlik one cikarildi", $"Etkinligin one cikarma suresi {endsText} tarihine kadar aktif.", "EventBoostActivated",
            new Dictionary<string, string> { ["eventId"] = eventId.ToString() }, cancellationToken);
    }

    public async Task NotifyExpiringBoostsAsync(CancellationToken cancellationToken = default)
    {
        var now = _dateTimeProvider.UtcNow;
        var windowEnd = now.AddHours(24);
        var expiring = await _purchases.Query().AsNoTracking()
            .Where(x => x.PurchaseType == PremiumPurchaseType.EventBoost &&
                        x.Status == PremiumPurchaseStatus.Paid &&
                        x.EndsAt != null &&
                        x.EndsAt > now &&
                        x.EndsAt <= windowEnd &&
                        x.TargetId != null)
            .ToListAsync(cancellationToken);

        foreach (var purchase in expiring)
        {
            var evt = await _events.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == purchase.TargetId, cancellationToken);
            if (evt is null) continue;

            await SendAsync(evt.OrganizerUserId, "One cikarma bitiyor", $"{evt.Title} etkinliginin one cikarmasi yakinda sona erecek.", "EventBoostExpiring",
                new Dictionary<string, string> { ["eventId"] = evt.Id.ToString(), ["purchaseId"] = purchase.Id.ToString() }, cancellationToken);
        }
    }

    private async Task SendAsync(Guid userId, string title, string body, string type, IDictionary<string, string>? data, CancellationToken cancellationToken)
    {
        var alreadySent = await _notifications.Query().AsNoTracking()
            .AnyAsync(x => x.UserId == userId && x.Type == type && x.Title == title && x.CreatedAt >= _dateTimeProvider.UtcNow.AddHours(-6), cancellationToken);
        if (alreadySent) return;

        await _notifications.AddAsync(new Notification { UserId = userId, Title = title, Body = body, Type = type, DataJson = NotificationData.Serialize(data) }, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _notificationSender.SendAsync(userId, title, body, type, data, cancellationToken);
    }

    private static string DescribeFeature(string featureCode) => featureCode switch
    {
        PremiumFeatureCodes.EventCreateMonthlyLimit => "Aylik etkinlik olusturma",
        PremiumFeatureCodes.EventBulkInviteMonthlyLimit => "Toplu davet",
        PremiumFeatureCodes.EventBulkAnnouncementMonthlyLimit => "Toplu duyuru",
        PremiumFeatureCodes.PostMonthlyLimit => "Aylik gonderi",
        PremiumFeatureCodes.StoryMonthlyLimit => "Aylik hikaye",
        PremiumFeatureCodes.AiMonthlyCredits => "AI kredi",
        _ => featureCode
    };
}
