namespace VibeUp.Infrastructure.Authentication;

public sealed class ChatModuleOptions
{
    public const string SectionName = "Chat";

    public int CompletedEventChatReadOnlyAfterHours { get; set; } = 24;
}
