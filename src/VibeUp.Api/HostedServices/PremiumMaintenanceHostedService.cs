using VibeUp.Application.Abstractions;
using VibeUp.Application.Services;
using System.Diagnostics;

namespace VibeUp.Api.HostedServices;

public sealed class PremiumMaintenanceHostedService : BackgroundService
{
    private readonly IServiceScopeFactory _scopeFactory;
    private readonly ILogger<PremiumMaintenanceHostedService> _logger;

    public PremiumMaintenanceHostedService(IServiceScopeFactory scopeFactory, ILogger<PremiumMaintenanceHostedService> logger)
    {
        _scopeFactory = scopeFactory;
        _logger = logger;
    }

    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        while (!stoppingToken.IsCancellationRequested)
        {
            try
            {
                var stopwatch = Stopwatch.StartNew();
                using var scope = _scopeFactory.CreateScope();
                var purchaseService = scope.ServiceProvider.GetRequiredService<IPremiumPurchaseService>();
                var storyService = scope.ServiceProvider.GetRequiredService<IStoryService>();
                var premiumNotifications = scope.ServiceProvider.GetRequiredService<IPremiumNotificationService>();
                var eventReminders = scope.ServiceProvider.GetRequiredService<IEventReminderService>();
                var favoriteVenueSlots = scope.ServiceProvider.GetRequiredService<IFavoriteVenueSlotReminderService>();

                await purchaseService.ExpireOldPurchasesAsync(stoppingToken);
                await premiumNotifications.NotifyExpiringBoostsAsync(stoppingToken);
                await storyService.ExpireOldStoriesAsync(stoppingToken);
                var eventReminderCount = await eventReminders.SendDueRemindersAsync(stoppingToken);
                var favoriteSlotCount = await favoriteVenueSlots.SendAvailableSlotNotificationsAsync(stoppingToken);
                _logger.LogInformation("Hourly maintenance job completed in {ElapsedMs} ms. Event reminders: {EventReminderCount}, favorite venue slot notifications: {FavoriteSlotCount}.", stopwatch.ElapsedMilliseconds, eventReminderCount, favoriteSlotCount);
            }
            catch (Exception ex) when (ex is not OperationCanceledException)
            {
                _logger.LogError(ex, "Premium maintenance job failed.");
            }

            await Task.Delay(TimeSpan.FromHours(1), stoppingToken);
        }
    }
}
