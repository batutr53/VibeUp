namespace VibeUp.Application.Abstractions;

public sealed class ProfilePermissionsSnapshot
{
    public bool CanViewProfile { get; init; }
    public bool CanViewPosts { get; init; }
    public bool CanViewStories { get; init; }
    public bool CanViewJoinedEvents { get; init; }
    public bool CanViewCreatedEvents { get; init; }
    public bool CanSendMessage { get; init; }
    public bool CanViewOnlineStatus { get; init; }
    public bool CanViewReadReceipt { get; init; }
    public bool IsPrivate { get; init; }
    public bool IsBlockedByMe { get; init; }
    public bool HasBlockedMe { get; init; }

    public static ProfilePermissionsSnapshot Blocked(bool blockedByMe, bool blockedMe) => new()
    {
        CanViewProfile = false,
        CanViewPosts = false,
        CanViewStories = false,
        CanViewJoinedEvents = false,
        CanViewCreatedEvents = false,
        CanSendMessage = false,
        CanViewOnlineStatus = false,
        CanViewReadReceipt = false,
        IsPrivate = true,
        IsBlockedByMe = blockedByMe,
        HasBlockedMe = blockedMe
    };
}
