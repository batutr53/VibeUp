using VibeUp.Application.Abstractions;
using VibeUp.Domain.Entities;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using Microsoft.AspNetCore.Hosting;

namespace VibeUp.Infrastructure.Services;

public sealed class DateTimeProvider : IDateTimeProvider
{
    public DateTime UtcNow => DateTime.UtcNow;
}

public sealed class LocalPlaceholderFileStorageService : IFileStorageService
{
    private readonly IWebHostEnvironment _environment;

    public LocalPlaceholderFileStorageService(IWebHostEnvironment environment)
    {
        _environment = environment;
    }

    public async Task<string?> SaveAsync(Stream stream, string fileName, string folder = "general", CancellationToken cancellationToken = default)
    {
        var uploadsRoot = Path.Combine(_environment.ContentRootPath, "uploads", folder);
        Directory.CreateDirectory(uploadsRoot);

        var safeExtension = Path.GetExtension(fileName);
        var finalName = $"{Guid.NewGuid():N}{safeExtension}";
        var fullPath = Path.Combine(uploadsRoot, finalName);

        await using var fileStream = File.Create(fullPath);
        await stream.CopyToAsync(fileStream, cancellationToken);
        return $"/uploads/{folder}/{finalName}";
    }
}

public sealed class NotificationSender : INotificationSender
{
    private readonly IRepository<DeviceToken> _deviceTokens;
    private readonly IHttpClientFactory _httpClientFactory;
    private readonly PushNotificationOptions _options;
    private readonly ILogger<NotificationSender> _logger;

    public NotificationSender(
        IRepository<DeviceToken> deviceTokens,
        IHttpClientFactory httpClientFactory,
        IOptions<PushNotificationOptions> options,
        ILogger<NotificationSender> logger)
    {
        _deviceTokens = deviceTokens;
        _httpClientFactory = httpClientFactory;
        _options = options.Value;
        _logger = logger;
    }

    public async Task SendAsync(Guid userId, string title, string body, string type, CancellationToken cancellationToken = default)
    {
        if (!_options.Enabled || string.IsNullOrWhiteSpace(_options.FirebaseServerKey))
        {
            return;
        }

        var tokens = await _deviceTokens.Query()
            .Where(x => x.UserId == userId && x.IsActive && !string.IsNullOrWhiteSpace(x.Token))
            .Select(x => x.Token)
            .Distinct()
            .ToListAsync(cancellationToken);

        var pushTokens = tokens
            .Where(x => !x.StartsWith("android-", StringComparison.OrdinalIgnoreCase))
            .ToList();

        if (pushTokens.Count == 0)
        {
            return;
        }

        var client = _httpClientFactory.CreateClient(nameof(NotificationSender));
        using var request = new HttpRequestMessage(HttpMethod.Post, _options.FirebaseApiUrl);
        request.Headers.Authorization = new AuthenticationHeaderValue("key", $"={_options.FirebaseServerKey}");
        request.Headers.TryAddWithoutValidation("Authorization", $"key={_options.FirebaseServerKey}");

        var payload = new
        {
            registration_ids = pushTokens,
            priority = "high",
            notification = new
            {
                title,
                body
            },
            data = new
            {
                type,
                clickAction = "OPEN_VIBEUP"
            }
        };

        request.Content = new StringContent(JsonSerializer.Serialize(payload), Encoding.UTF8, "application/json");

        try
        {
            using var response = await client.SendAsync(request, cancellationToken);
            if (!response.IsSuccessStatusCode)
            {
                var responseBody = await response.Content.ReadAsStringAsync(cancellationToken);
                _logger.LogWarning("Push notification failed for user {UserId}. StatusCode: {StatusCode}, Response: {Response}", userId, response.StatusCode, responseBody);
            }
        }
        catch (Exception ex)
        {
            _logger.LogWarning(ex, "Push notification send failed for user {UserId}", userId);
        }
    }
}

public sealed class PushNotificationOptions
{
    public const string SectionName = "PushNotifications";
    public bool Enabled { get; set; }
    public string FirebaseServerKey { get; set; } = string.Empty;
    public string FirebaseApiUrl { get; set; } = "https://fcm.googleapis.com/fcm/send";
}
