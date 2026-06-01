using Microsoft.Extensions.Options;
using VibeUp.Infrastructure.Authentication;
using VibeUp.Infrastructure.Services;

namespace VibeUp.Tests;

public sealed class LiveKitTokenServiceTests
{
    [Fact]
    public void GetServerUrl_ValidWssUrl_ReturnsTrimmedValue()
    {
        var service = CreateService("  wss://example.livekit.cloud  ");

        Assert.Equal("wss://example.livekit.cloud", service.GetServerUrl());
    }

    [Theory]
    [InlineData("")]
    [InlineData("https://example.livekit.cloud")]
    [InlineData("example.livekit.cloud")]
    public void GetServerUrl_InvalidUrl_Throws(string serverUrl)
    {
        var service = CreateService(serverUrl);

        Assert.Throws<InvalidOperationException>(() => service.GetServerUrl());
    }

    private static LiveKitTokenService CreateService(string serverUrl)
        => new(Options.Create(new LiveKitOptions
        {
            ApiKey = "API-example",
            ApiSecret = "secret-value-with-at-least-thirty-two-characters",
            ServerUrl = serverUrl
        }));
}
