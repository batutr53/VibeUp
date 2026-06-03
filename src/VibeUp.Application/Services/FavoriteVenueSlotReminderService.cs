using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Abstractions;
using VibeUp.Application.Common;
using VibeUp.Domain.Entities;

namespace VibeUp.Application.Services;

public sealed class FavoriteVenueSlotReminderService : IFavoriteVenueSlotReminderService
{
    private readonly IRepository<VenueFavorite> _favorites;
    private readonly IRepository<VenueSlot> _slots;
    private readonly IRepository<Notification> _notifications;
    private readonly INotificationSender _sender;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IDateTimeProvider _clock;

    public FavoriteVenueSlotReminderService(IRepository<VenueFavorite> favorites, IRepository<VenueSlot> slots, IRepository<Notification> notifications, INotificationSender sender, IUnitOfWork unitOfWork, IDateTimeProvider clock)
    {
        _favorites=favorites;_slots=slots;_notifications=notifications;_sender=sender;_unitOfWork=unitOfWork;_clock=clock;
    }

    public async Task<int> SendAvailableSlotNotificationsAsync(CancellationToken cancellationToken=default)
    {
        var now=_clock.UtcNow;var until=now.AddHours(24);var count=0;
        var availableVenueIds=await _slots.Query().AsNoTracking().Where(x=>x.StartTime>now&&x.StartTime<=until&&x.IsAvailable&&!x.IsReserved).Select(x=>x.VenueId).Distinct().ToListAsync(cancellationToken);
        var favorites=await _favorites.Query().AsNoTracking().Where(x=>availableVenueIds.Contains(x.VenueId)).Select(x=>new{x.UserId,x.VenueId,x.Venue.Name}).ToListAsync(cancellationToken);
        foreach(var favorite in favorites)
        {
            var marker=$"\"venueId\":\"{favorite.VenueId}\"";
            if(await _notifications.Query().AsNoTracking().AnyAsync(x=>x.UserId==favorite.UserId&&x.Type=="FavoriteVenueSlotAvailable"&&x.CreatedAt>=now.AddHours(-24)&&x.DataJson!=null&&x.DataJson.Contains(marker),cancellationToken))continue;
            var data=new Dictionary<string,string>{{"venueId",favorite.VenueId.ToString()}};
            var title="Favori sahanda bos saat var";var body=$"{favorite.Name} icin onumuzdeki 24 saatte rezervasyon yapabilecegin bir saat acildi.";
            await _notifications.AddAsync(new(){UserId=favorite.UserId,Title=title,Body=body,Type="FavoriteVenueSlotAvailable",DataJson=NotificationData.Serialize(data)},cancellationToken);
            await _sender.SendAsync(favorite.UserId,title,body,"FavoriteVenueSlotAvailable",data,cancellationToken);count++;
        }
        await _unitOfWork.SaveChangesAsync(cancellationToken);return count;
    }
}
