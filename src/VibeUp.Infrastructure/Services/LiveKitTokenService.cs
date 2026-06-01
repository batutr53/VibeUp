using System.Text;
using Livekit.Server.Sdk.Dotnet;
using Microsoft.Extensions.Options;
using VibeUp.Application.Abstractions;
using VibeUp.Infrastructure.Authentication;

namespace VibeUp.Infrastructure.Services;

public sealed class LiveKitTokenService : ILiveKitTokenService
{
    private const int MinSecretBytes = 32;
    private readonly LiveKitOptions _options;

    public LiveKitTokenService(IOptions<LiveKitOptions> options)
    {
        _options = options.Value;
    }

    public string GenerateToken(string identity, string name, string roomName, bool canPublish, TimeSpan? ttl = null)
    {
        var apiKey = _options.ApiKey?.Trim() ?? string.Empty;
        var apiSecret = _options.ApiSecret?.Trim() ?? string.Empty;
        ValidateServerUrl();
        if (string.IsNullOrWhiteSpace(apiKey) || string.IsNullOrWhiteSpace(apiSecret))
        {
            throw new InvalidOperationException(
                "LiveKit yapilandirilmamis. src/VibeUp.Api/secrets/livekit.json dosyasina cloud.livekit.io API Key ve API Secret ekleyin.");
        }

        if (Encoding.UTF8.GetByteCount(apiSecret) < MinSecretBytes)
        {
            throw new InvalidOperationException(
                "LiveKit API Secret gecersiz (en az 32 karakter gerekli). LiveKit Cloud > Settings > Keys bolumunden API Secret degerini eksiksiz kopyalayin.");
        }

        var token = new AccessToken(apiKey, apiSecret)
            .WithIdentity(identity)
            .WithName(name)
            .WithGrants(new VideoGrants
            {
                RoomJoin = true,
                Room = roomName,
                CanPublish = canPublish,
                CanSubscribe = true
            });

        if (ttl.HasValue)
        {
            token = token.WithTtl(ttl.Value);
        }

        return token.ToJwt();
    }

    public string GetServerUrl()
    {
        ValidateServerUrl();
        return _options.ServerUrl.Trim();
    }

    private void ValidateServerUrl()
    {
        var serverUrl = _options.ServerUrl?.Trim() ?? string.Empty;
        if (!Uri.TryCreate(serverUrl, UriKind.Absolute, out var uri)
            || uri.Scheme is not ("ws" or "wss"))
        {
            throw new InvalidOperationException(
                "LiveKit ServerUrl gecersiz. wss:// ile baslayan LiveKit Cloud adresini eksiksiz girin.");
        }
    }
}
