using VibeUp.Application.Abstractions;
using VibeUp.Domain.Common;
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
        var safeFolder = string.Join('/', folder
            .Split(['/', '\\'], StringSplitOptions.RemoveEmptyEntries)
            .Where(x => x != "." && x != ".." && x.All(ch => char.IsLetterOrDigit(ch) || ch is '-' or '_')));
        if (string.IsNullOrWhiteSpace(safeFolder))
        {
            throw new InvalidOperationException("Upload folder is invalid.");
        }

        var uploadsRoot = Path.Combine(_environment.ContentRootPath, "uploads", safeFolder);
        Directory.CreateDirectory(uploadsRoot);

        var safeExtension = contentType?.ToLowerInvariant() switch
        {
            "image/jpeg" => ".jpg",
            "image/png" => ".png",
            "image/webp" => ".webp",
            "image/gif" => ".gif",
            "video/mp4" => ".mp4",
            "video/webm" => ".webm",
            "application/pdf" => ".pdf",
            _ => throw new InvalidOperationException("Upload content type is invalid.")
        };
        var finalName = $"{Guid.NewGuid():N}{safeExtension}";
        var fullPath = Path.Combine(uploadsRoot, finalName);

        await using var fileStream = File.Create(fullPath);
        await stream.CopyToAsync(fileStream, cancellationToken);
        return $"/uploads/{safeFolder}/{finalName}";
    }
}

public sealed class VerificationCodeSender : IVerificationCodeSender
{
    private readonly VerificationCodeSenderOptions _options;
    private readonly ILogger<VerificationCodeSender> _logger;

    public VerificationCodeSender(IOptions<VerificationCodeSenderOptions> options, ILogger<VerificationCodeSender> logger)
    {
        _options = options.Value;
        _logger = logger;
    }

    public Task SendAsync(string channel, string target, string code, CancellationToken cancellationToken = default)
    {
        if (string.IsNullOrWhiteSpace(target))
        {
            _logger.LogWarning("Verification code target is empty for channel {Channel}", channel);
            return Task.CompletedTask;
        }

        if (!_options.Enabled)
        {
            _logger.LogInformation("Verification code generated for {Channel} target {Target}. Delivery disabled in configuration.", channel, MaskTarget(target));
            if (_options.LogCodeWhenDisabled)
            {
                _logger.LogWarning("Development verification code for {Target}: {Code}", MaskTarget(target), code);
            }
            return Task.CompletedTask;
        }

        // Provider integration point: SMTP/SMS clients should be wired here from configuration.
        _logger.LogInformation("Verification code delivery requested for {Channel} target {Target}", channel, MaskTarget(target));
        return Task.CompletedTask;
    }

    private static string MaskTarget(string target)
    {
        if (target.Length <= 4)
        {
            return "***";
        }

        return $"{target[..2]}***{target[^2..]}";
    }
}

public sealed class VerificationCodeSenderOptions
{
    public const string SectionName = "VerificationCodes";
    public bool Enabled { get; set; }
    public bool LogCodeWhenDisabled { get; set; } = true;
}

public sealed class NotificationSender : INotificationSender
{
    private static readonly string[] FirebaseScopes = ["https://www.googleapis.com/auth/firebase.messaging"];
    private readonly IRepository<DeviceToken> _deviceTokens;
      private readonly IRepository<NotificationPreference> _notificationPreferences;
      private readonly IRepository<NotificationTypeMute> _notificationTypeMutes;
    private readonly IHttpClientFactory _httpClientFactory;
    private readonly PushNotificationOptions _options;
    private readonly IWebHostEnvironment _environment;
    private readonly ILogger<NotificationSender> _logger;
    private GoogleCredential? _credential;
    private string? _projectId;
    private readonly SemaphoreSlim _credentialLock = new(1, 1);

    public NotificationSender(
          IRepository<DeviceToken> deviceTokens,
          IRepository<NotificationPreference> notificationPreferences,
          IRepository<NotificationTypeMute> notificationTypeMutes,
        IHttpClientFactory httpClientFactory,
        IOptions<PushNotificationOptions> options,
        IWebHostEnvironment environment,
        ILogger<NotificationSender> logger)
    {
        _deviceTokens = deviceTokens;
          _notificationPreferences = notificationPreferences;
          _notificationTypeMutes = notificationTypeMutes;
        _httpClientFactory = httpClientFactory;
        _options = options.Value;
        _environment = environment;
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
        if (!_options.Enabled)
        {
            return;
        }

        var preference = await _notificationPreferences.Query().AsNoTracking()
            .FirstOrDefaultAsync(x => x.UserId == userId, cancellationToken);
          if (!NotificationCategories.IsEnabled(preference, type))
          {
              return;
          }
          if (await _notificationTypeMutes.Query().AsNoTracking().AnyAsync(x => x.UserId == userId && x.Type == type, cancellationToken))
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

        string accessToken;
        string projectId;
        try
        {
            accessToken = await GetAccessTokenAsync(cancellationToken);
            projectId = await GetProjectIdAsync(cancellationToken);
        }
        catch (Exception ex)
        {
            _logger.LogWarning(ex, "Push notification credentials unavailable for user {UserId}", userId);
            return;
        }

        var client = _httpClientFactory.CreateClient(nameof(NotificationSender));

        try
        {
            foreach (var pushToken in pushTokens)
            {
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

                var serializedPayload = JsonSerializer.Serialize(payload);
                HttpResponseMessage? response = null;
                for (var attempt = 1; attempt <= Math.Max(1, _options.MaxAttempts); attempt++)
                {
                    response?.Dispose();
                    using var request = new HttpRequestMessage(HttpMethod.Post, $"{_options.FirebaseApiUrl.TrimEnd('/')}/v1/projects/{projectId}/messages:send");
                    request.Headers.Authorization = new System.Net.Http.Headers.AuthenticationHeaderValue("Bearer", accessToken);
                    request.Content = new StringContent(serializedPayload, Encoding.UTF8, "application/json");
                    response = await client.SendAsync(request, cancellationToken);
                    if (response.IsSuccessStatusCode) break;
                    var responseBody = await response.Content.ReadAsStringAsync(cancellationToken);
                    _logger.LogWarning("Push notification attempt {Attempt}/{MaxAttempts} failed for user {UserId}. StatusCode: {StatusCode}, Response: {Response}", attempt, _options.MaxAttempts, userId, response.StatusCode, responseBody);
                    if (IsPermanentTokenFailure(response.StatusCode, responseBody))
                    {
                        await DeactivateTokenAsync(pushToken);
                        break;
                    }
                    if (!IsTransientFailure(response.StatusCode))
                    {
                        break;
                    }
                    if (attempt < _options.MaxAttempts) await Task.Delay(TimeSpan.FromSeconds(Math.Max(1, _options.RetryDelaySeconds) * attempt), cancellationToken);
                }
                response?.Dispose();
            }
        }
        catch (Exception ex)
        {
            _logger.LogWarning(ex, "Push notification send failed for user {UserId}", userId);
        }
    }

    private async Task DeactivateTokenAsync(string token)
    {
        await _deviceTokens.Query()
            .Where(x => x.Token == token && x.IsActive)
            .ExecuteUpdateAsync(setters => setters.SetProperty(x => x.IsActive, false), CancellationToken.None);
        _logger.LogInformation("Inactive push token removed from delivery rotation");
    }

    private static bool IsPermanentTokenFailure(System.Net.HttpStatusCode statusCode, string responseBody)
        => statusCode is System.Net.HttpStatusCode.BadRequest or System.Net.HttpStatusCode.NotFound
            || responseBody.Contains("\"UNREGISTERED\"", StringComparison.OrdinalIgnoreCase)
            || responseBody.Contains("\"INVALID_ARGUMENT\"", StringComparison.OrdinalIgnoreCase);

    private static bool IsTransientFailure(System.Net.HttpStatusCode statusCode)
        => statusCode is System.Net.HttpStatusCode.RequestTimeout
            or System.Net.HttpStatusCode.TooManyRequests
            or System.Net.HttpStatusCode.InternalServerError
            or System.Net.HttpStatusCode.BadGateway
            or System.Net.HttpStatusCode.ServiceUnavailable
            or System.Net.HttpStatusCode.GatewayTimeout;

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

            if (!TryResolveServiceAccountPath(out var path))
            {
                throw new FileNotFoundException("Firebase service account json bulunamadi.", _options.ServiceAccountJsonPath);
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

            if (!TryResolveServiceAccountPath(out var path))
            {
                throw new FileNotFoundException("Firebase service account json bulunamadi.", _options.ServiceAccountJsonPath);
            }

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

    private bool TryResolveServiceAccountPath(out string resolvedPath)
    {
        foreach (var candidate in EnumerateServiceAccountCandidates())
        {
            if (File.Exists(candidate))
            {
                resolvedPath = candidate;
                return true;
            }
        }

        resolvedPath = string.Empty;
        return false;
    }

    private IEnumerable<string> EnumerateServiceAccountCandidates()
    {
        var seen = new HashSet<string>(StringComparer.OrdinalIgnoreCase);

        foreach (var candidate in new[]
        {
            _options.ServiceAccountJsonPath,
            "secrets/vibeup-f9620-6e48c1ce1f26.json",
            "secrets/firebase-admin.json"
        })
        {
            if (TryAddResolvedCandidate(candidate, seen, out var resolved))
            {
                yield return resolved;
            }
        }

        var mobileRoot = Path.GetFullPath(Path.Combine(_environment.ContentRootPath, "..", "..", "VibeUpMobile"));
        foreach (var candidate in new[]
        {
            Path.Combine(mobileRoot, "firebase-admin.json"),
            Path.Combine(mobileRoot, "app", "firebase-admin.json"),
            Path.Combine(mobileRoot, "app", "vibeup-f9620-6e48c1ce1f26.json")
        })
        {
            if (seen.Add(candidate))
            {
                yield return candidate;
            }
        }
    }

    private bool TryAddResolvedCandidate(string? path, HashSet<string> seen, out string resolved)
    {
        resolved = string.Empty;
        if (string.IsNullOrWhiteSpace(path))
        {
            return false;
        }

        resolved = Path.IsPathRooted(path)
            ? path
            : Path.Combine(_environment.ContentRootPath, path);

        return seen.Add(resolved);
    }
}

public sealed class PushNotificationOptions
{
    public const string SectionName = "PushNotifications";
    public bool Enabled { get; set; }
    public string ProjectId { get; set; } = string.Empty;
    public string ServiceAccountJsonPath { get; set; } = string.Empty;
    public string FirebaseApiUrl { get; set; } = "https://fcm.googleapis.com";
    public int MaxAttempts { get; set; } = 3;
    public int RetryDelaySeconds { get; set; } = 5;
}
