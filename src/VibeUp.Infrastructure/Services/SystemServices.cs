using VibeUp.Application.Abstractions;
using VibeUp.Domain.Entities;
using Google.Apis.Auth.OAuth2;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;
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

    public async Task<string?> SaveAsync(Stream stream, string fileName, string folder = "general", string? contentType = null, CancellationToken cancellationToken = default)
    {
        var uploadsRoot = Path.Combine(_environment.ContentRootPath, "uploads", folder);
        Directory.CreateDirectory(uploadsRoot);

        var safeExtension = Path.GetExtension(fileName);
        if (string.IsNullOrWhiteSpace(safeExtension))
        {
            safeExtension = contentType?.ToLowerInvariant() switch
            {
                "image/jpeg" => ".jpg",
                "image/jpg" => ".jpg",
                "image/png" => ".png",
                "image/webp" => ".webp",
                "image/gif" => ".gif",
                "application/pdf" => ".pdf",
                _ => string.Empty
            };
        }
        var finalName = $"{Guid.NewGuid():N}{safeExtension}";
        var fullPath = Path.Combine(uploadsRoot, finalName);

        await using var fileStream = File.Create(fullPath);
        await stream.CopyToAsync(fileStream, cancellationToken);
        return $"/uploads/{folder}/{finalName}";
    }
}

public sealed class NotificationSender : INotificationSender
{
    private static readonly string[] FirebaseScopes = ["https://www.googleapis.com/auth/firebase.messaging"];
    private readonly IRepository<DeviceToken> _deviceTokens;
    private readonly IHttpClientFactory _httpClientFactory;
    private readonly PushNotificationOptions _options;
    private readonly ILogger<NotificationSender> _logger;
    private GoogleCredential? _credential;
    private string? _projectId;
    private readonly SemaphoreSlim _credentialLock = new(1, 1);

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

    public async Task SendAsync(
        Guid userId,
        string title,
        string body,
        string type,
        IDictionary<string, string>? data = null,
        CancellationToken cancellationToken = default)
    {
        if (!_options.Enabled || string.IsNullOrWhiteSpace(_options.ServiceAccountJsonPath))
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

        var accessToken = await GetAccessTokenAsync(cancellationToken);
        var projectId = await GetProjectIdAsync(cancellationToken);
        var client = _httpClientFactory.CreateClient(nameof(NotificationSender));

        try
        {
            foreach (var pushToken in pushTokens)
            {
                using var request = new HttpRequestMessage(HttpMethod.Post, $"{_options.FirebaseApiUrl.TrimEnd('/')}/v1/projects/{projectId}/messages:send");
                request.Headers.Authorization = new System.Net.Http.Headers.AuthenticationHeaderValue("Bearer", accessToken);

                var payloadData = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase)
                {
                    ["type"] = type,
                    ["title"] = title,
                    ["body"] = body,
                    ["clickAction"] = "OPEN_VIBEUP"
                };

                if (data is not null)
                {
                    foreach (var item in data)
                    {
                        if (!string.IsNullOrWhiteSpace(item.Key) && !string.IsNullOrWhiteSpace(item.Value))
                        {
                            payloadData[item.Key] = item.Value;
                        }
                    }
                }

                var payload = new
                {
                    message = new
                    {
                        token = pushToken,
                        notification = new
                        {
                            title,
                            body
                        },
                        data = payloadData,
                        android = new
                        {
                            priority = "high",
                            notification = new
                            {
                                clickAction = "OPEN_VIBEUP"
                            }
                        }
                    }
                };

                request.Content = new StringContent(JsonSerializer.Serialize(payload), Encoding.UTF8, "application/json");
                using var response = await client.SendAsync(request, cancellationToken);
                if (!response.IsSuccessStatusCode)
                {
                    var responseBody = await response.Content.ReadAsStringAsync(cancellationToken);
                    _logger.LogWarning("Push notification failed for user {UserId}. StatusCode: {StatusCode}, Response: {Response}", userId, response.StatusCode, responseBody);
                }
            }
        }
        catch (Exception ex)
        {
            _logger.LogWarning(ex, "Push notification send failed for user {UserId}", userId);
        }
    }

    private async Task<string> GetAccessTokenAsync(CancellationToken cancellationToken)
    {
        var credential = await GetCredentialAsync(cancellationToken);
        return await credential.UnderlyingCredential.GetAccessTokenForRequestAsync(null, cancellationToken);
    }

    private async Task<GoogleCredential> GetCredentialAsync(CancellationToken cancellationToken)
    {
        if (_credential is not null)
        {
            return _credential;
        }

        await _credentialLock.WaitAsync(cancellationToken);
        try
        {
            if (_credential is not null)
            {
                return _credential;
            }

            var path = _options.ServiceAccountJsonPath;
            if (string.IsNullOrWhiteSpace(path) || !File.Exists(path))
            {
                throw new FileNotFoundException("Firebase service account json bulunamadi.", path);
            }

            await using var stream = File.OpenRead(path);
            var serviceAccountCredential = await CredentialFactory.FromStreamAsync<ServiceAccountCredential>(stream, cancellationToken);
            _credential = serviceAccountCredential.ToGoogleCredential().CreateScoped(FirebaseScopes);
            return _credential;
        }
        finally
        {
            _credentialLock.Release();
        }
    }

    private async Task<string> GetProjectIdAsync(CancellationToken cancellationToken)
    {
        if (!string.IsNullOrWhiteSpace(_projectId))
        {
            return _projectId;
        }

        await _credentialLock.WaitAsync(cancellationToken);
        try
        {
            if (!string.IsNullOrWhiteSpace(_projectId))
            {
                return _projectId;
            }

            if (!string.IsNullOrWhiteSpace(_options.ProjectId))
            {
                _projectId = _options.ProjectId.Trim();
                return _projectId;
            }

            var path = _options.ServiceAccountJsonPath;
            using var document = JsonDocument.Parse(await File.ReadAllTextAsync(path, cancellationToken));
            _projectId = document.RootElement.GetProperty("project_id").GetString()
                ?? throw new InvalidOperationException("Firebase project_id okunamadi.");
            return _projectId;
        }
        finally
        {
            _credentialLock.Release();
        }
    }
}

public sealed class PushNotificationOptions
{
    public const string SectionName = "PushNotifications";
    public bool Enabled { get; set; }
    public string ProjectId { get; set; } = string.Empty;
    public string ServiceAccountJsonPath { get; set; } = string.Empty;
    public string FirebaseApiUrl { get; set; } = "https://fcm.googleapis.com";
}
