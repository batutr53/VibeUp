using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Application.Services;

public sealed class EventReminderService : IEventReminderService
{
    private readonly IRepository<Event> _events;
    private readonly IRepository<EventParticipant> _participants;
    private readonly IRepository<Notification> _notifications;
    private readonly IUnitOfWork _unitOfWork;
    private readonly INotificationSender _notificationSender;
    private readonly IDateTimeProvider _dateTimeProvider;

    public EventReminderService(
        IRepository<Event> events,
        IRepository<EventParticipant> participants,
        IRepository<Notification> notifications,
        IUnitOfWork unitOfWork,
        INotificationSender notificationSender,
        IDateTimeProvider dateTimeProvider)
    {
        _events = events;
        _participants = participants;
        _notifications = notifications;
        _unitOfWork = unitOfWork;
        _notificationSender = notificationSender;
        _dateTimeProvider = dateTimeProvider;
    }

    public async Task<int> SendDueRemindersAsync(CancellationToken cancellationToken = default)
    {
        var now = _dateTimeProvider.UtcNow;
        var events = await _events.Query()
            .Where(x => x.Status == EventStatus.Published && x.StartDate > now && x.StartDate <= now.AddHours(24))
            .ToListAsync(cancellationToken);
        var sentCount = 0;
        foreach (var evt in events)
        {
            var hours = evt.StartDate <= now.AddHours(2) ? 2 : 24;
            if ((hours == 2 && evt.Reminder2HoursSentAt.HasValue) || (hours == 24 && evt.Reminder24HoursSentAt.HasValue))
            {
                continue;
            }
            var userIds = await _participants.Query().AsNoTracking()
                .Where(x => x.EventId == evt.Id && x.Status == EventParticipantStatus.Approved)
                .Select(x => x.UserId)
                .Distinct()
                .ToListAsync(cancellationToken);
            var title = hours == 2 ? "Etkinlik 2 saat sonra" : "Etkinlik yarin";
            var body = $"{evt.Title} etkinligi {hours} saat icinde basliyor.";
            foreach (var userId in userIds)
            {
                var data = new Dictionary<string, string> { ["eventId"] = evt.Id.ToString() };
                await _notifications.AddAsync(new Notification { UserId = userId, Title = title, Body = body, Type = "EventReminder", DataJson = NotificationData.Serialize(data) }, cancellationToken);
                await _notificationSender.SendAsync(userId, title, body, "EventReminder", data, cancellationToken);
                sentCount++;
            }
            if (hours == 2) evt.Reminder2HoursSentAt = now;
            else evt.Reminder24HoursSentAt = now;
            _events.Update(evt);
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return sentCount;
    }
}
