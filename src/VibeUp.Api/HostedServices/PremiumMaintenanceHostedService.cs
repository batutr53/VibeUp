using VibeUp.Application.Abstractions;
using VibeUp.Application.Services;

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
                using var scope = _scopeFactory.CreateScope();
                var purchaseService = scope.ServiceProvider.GetRequiredService<IPremiumPurchaseService>();
                var storyService = scope.ServiceProvider.GetRequiredService<IStoryService>();
                var premiumNotifications = scope.ServiceProvider.GetRequiredService<IPremiumNotificationService>();

                await purchaseService.ExpireOldPurchasesAsync(stoppingToken);
                await premiumNotifications.NotifyExpiringBoostsAsync(stoppingToken);
                await storyService.ExpireOldStoriesAsync(stoppingToken);
            }
            catch (Exception ex) when (ex is not OperationCanceledException)
            {
                _logger.LogError(ex, "Premium maintenance job failed.");
            }

            await Task.Delay(TimeSpan.FromHours(1), stoppingToken);
        }
    }
}
