using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;

namespace VibeUp.Application.Services;

internal static class SocialMapping
{
    public static UserResponse ToUserResponse(
        User user,
        int followerCount = 0,
        int followingCount = 0,
        int friendCount = 0,
        int postCount = 0,
        int storyCount = 0,
        string relationshipStatus = "None",
        bool canViewFullProfile = true,
        bool canMessage = false,
        bool isBlockedByCurrentUser = false,
        bool hasBlockedCurrentUser = false)
        => new()
        {
            Id = user.Id,
            FullName = user.FullName,
            Email = canViewFullProfile ? user.Email : string.Empty,
            Phone = canViewFullProfile ? user.Phone : string.Empty,
            AvatarUrl = user.AvatarUrl,
            CoverImageUrl = canViewFullProfile ? user.CoverImageUrl : null,
            Bio = canViewFullProfile ? user.Bio : null,
            Interests = canViewFullProfile ? SplitInterests(user.Interests) : Array.Empty<string>(),
            TrustScore = user.TrustScore,
            Rating = user.Rating,
            JoinedEventCount = canViewFullProfile ? user.JoinedEventCount : 0,
            CreatedEventCount = canViewFullProfile ? user.CreatedEventCount : 0,
            FollowerCount = followerCount,
            FollowingCount = followingCount,
            FriendCount = friendCount,
            PostCount = canViewFullProfile ? postCount : 0,
            StoryCount = canViewFullProfile ? storyCount : 0,
            Role = user.Role.ToString(),
            ProfileVisibility = user.ProfileVisibility.ToString(),
            JoinedEventsVisibility = user.JoinedEventsVisibility.ToString(),
            CreatedEventsVisibility = user.CreatedEventsVisibility.ToString(),
            ShowPastEvents = user.ShowPastEvents,
            ShowActiveEvents = user.ShowActiveEvents,
            MessagePermission = user.MessagePermission.ToString(),
            RelationshipStatus = relationshipStatus,
            CanViewFullProfile = canViewFullProfile,
            CanMessage = canMessage,
            IsBlockedByCurrentUser = isBlockedByCurrentUser,
            HasBlockedCurrentUser = hasBlockedCurrentUser
        };

    public static IReadOnlyCollection<string> SplitInterests(string interests)
        => interests.Split('|', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries);

    public static string JoinInterests(IEnumerable<string> interests)
        => string.Join('|', interests.Select(x => x.Trim()).Where(x => !string.IsNullOrWhiteSpace(x)).Distinct(StringComparer.OrdinalIgnoreCase).Take(30));
}
