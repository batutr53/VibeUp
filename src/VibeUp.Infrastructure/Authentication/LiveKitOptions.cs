namespace VibeUp.Infrastructure.Authentication;

public sealed class LiveKitOptions
{
    public const string SectionName = "LiveKit";

    public string ApiKey { get; set; } = string.Empty;
    public string ApiSecret { get; set; } = string.Empty;
    public string ServerUrl { get; set; } = string.Empty;
}
