using VibeUp.Application.Abstractions;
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
        bool hasBlockedCurrentUser = false,
        ProfilePermissionsSnapshot? permissions = null)
    {
        var canViewProfile = permissions?.CanViewProfile ?? canViewFullProfile;
        var canViewPosts = permissions?.CanViewPosts ?? canViewProfile;
        var canViewStories = permissions?.CanViewStories ?? canViewProfile;
        var canViewJoinedEvents = permissions?.CanViewJoinedEvents ?? canViewProfile;
        var canViewCreatedEvents = permissions?.CanViewCreatedEvents ?? canViewProfile;
        var canSendMessage = permissions?.CanSendMessage ?? canMessage;

        return new()
        {
            Id = user.Id,
            FullName = user.FullName,
            FirstName = user.FirstName,
            LastName = user.LastName,
            Username = user.Username,
            Email = canViewProfile ? user.Email : string.Empty,
            Phone = canViewProfile ? user.Phone : string.Empty,
            AvatarUrl = user.AvatarUrl,
            CoverImageUrl = canViewProfile ? user.CoverImageUrl : null,
            Bio = canViewProfile ? user.Bio : null,
            BirthDate = canViewProfile ? user.BirthDate : null,
            City = canViewProfile ? user.City : string.Empty,
            District = canViewProfile ? user.District : null,
            Gender = canViewProfile ? user.Gender : null,
            Interests = canViewProfile ? SplitInterests(user.Interests) : Array.Empty<string>(),
            ActivityPreferences = canViewProfile ? SplitInterests(user.ActivityPreferences) : Array.Empty<string>(),
            PurposePreferences = canViewProfile ? SplitInterests(user.PurposePreferences) : Array.Empty<string>(),
            SocialLinks = canViewProfile ? SplitSocialLinks(user.SocialLinks) : new Dictionary<string, string>(),
            IsEmailVerified = user.IsEmailVerified,
            IsPhoneVerified = user.IsPhoneVerified,
            IsOnboardingCompleted = user.IsOnboardingCompleted,
            ProfileCompletionPercent = CalculateProfileCompletion(user),
            TrustScore = user.TrustScore,
            Rating = user.Rating,
            JoinedEventCount = canViewJoinedEvents ? user.JoinedEventCount : 0,
            CreatedEventCount = canViewCreatedEvents ? user.CreatedEventCount : 0,
            FollowerCount = followerCount,
            FollowingCount = followingCount,
            FriendCount = friendCount,
            PostCount = canViewPosts ? postCount : 0,
            StoryCount = canViewStories ? storyCount : 0,
            Role = user.Role.ToString(),
            ProfileVisibility = user.ProfileVisibility.ToString(),
            JoinedEventsVisibility = user.JoinedEventsVisibility.ToString(),
            CreatedEventsVisibility = user.CreatedEventsVisibility.ToString(),
            ShowPastEvents = user.ShowPastEvents,
            ShowActiveEvents = user.ShowActiveEvents,
            MessagePermission = user.MessagePermission.ToString(),
            DefaultPostVisibility = user.DefaultPostVisibility.ToString(),
            DefaultStoryVisibility = user.DefaultStoryVisibility.ToString(),
            ShowMutualEvents = user.ShowMutualEvents,
            ShowOnlineStatus = user.ShowOnlineStatus,
            ShowReadReceipts = user.ShowReadReceipts,
            RelationshipStatus = relationshipStatus,
            CanViewFullProfile = canViewProfile,
            CanViewProfile = canViewProfile,
            CanViewPosts = canViewPosts,
            CanViewStories = canViewStories,
            CanViewJoinedEvents = canViewJoinedEvents,
            CanViewCreatedEvents = canViewCreatedEvents,
            CanMessage = canSendMessage,
            CanSendMessage = canSendMessage,
            IsPrivate = permissions?.IsPrivate ?? user.ProfileVisibility != Domain.Enums.SocialVisibility.Public,
            IsBlocked = permissions?.IsBlockedByMe == true || permissions?.HasBlockedMe == true || isBlockedByCurrentUser || hasBlockedCurrentUser,
            IsBlockedByCurrentUser = permissions?.IsBlockedByMe ?? isBlockedByCurrentUser,
            HasBlockedCurrentUser = permissions?.HasBlockedMe ?? hasBlockedCurrentUser
        };
    }

    public static IReadOnlyCollection<string> SplitInterests(string interests)
        => interests.Split('|', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries);

    public static string JoinInterests(IEnumerable<string> interests)
        => string.Join('|', interests.Select(x => x.Trim()).Where(x => !string.IsNullOrWhiteSpace(x)).Distinct(StringComparer.OrdinalIgnoreCase).Take(30));

    public static IReadOnlyDictionary<string, string> SplitSocialLinks(string socialLinks)
        => socialLinks
            .Split('|', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries)
            .Select(x => x.Split('=', 2, StringSplitOptions.TrimEntries))
            .Where(x => x.Length == 2 && !string.IsNullOrWhiteSpace(x[0]) && !string.IsNullOrWhiteSpace(x[1]))
            .ToDictionary(x => x[0], x => x[1], StringComparer.OrdinalIgnoreCase);

    public static string JoinSocialLinks(IReadOnlyDictionary<string, string> socialLinks)
        => string.Join('|', socialLinks
            .Where(x => !string.IsNullOrWhiteSpace(x.Key) && !string.IsNullOrWhiteSpace(x.Value))
            .Take(10)
            .Select(x => $"{x.Key.Trim()}={x.Value.Trim()}"));

    public static int CalculateProfileCompletion(User user)
    {
        var score = 0;
        if (!string.IsNullOrWhiteSpace(user.AvatarUrl)) score += 20;
        if (!string.IsNullOrWhiteSpace(user.CoverImageUrl)) score += 10;
        if (!string.IsNullOrWhiteSpace(user.Bio)) score += 15;
        if (!string.IsNullOrWhiteSpace(user.City)) score += 15;
        if (!string.IsNullOrWhiteSpace(user.District)) score += 10;
        if (SplitInterests(user.Interests).Count >= 3) score += 15;
        if (SplitInterests(user.ActivityPreferences).Count >= 2) score += 10;
        if (SplitSocialLinks(user.SocialLinks).Count >= 1) score += 5;
        return Math.Min(100, score);
    }

    public static ProfileCompletionResponse BuildProfileCompletionResponse(User user)
    {
        var missing = GetMissingProfileFields(user);
        return new ProfileCompletionResponse
        {
            CompletionPercent = CalculateProfileCompletion(user),
            MissingFields = missing,
            NextSuggestion = missing.Count > 0 ? $"{missing.First()} ekleyerek profilini guclendirebilirsin." : null
        };
    }

    public static IReadOnlyCollection<string> GetMissingProfileFields(User user)
    {
        var missing = new List<string>();
        if (string.IsNullOrWhiteSpace(user.AvatarUrl)) missing.Add("ProfileImage");
        if (string.IsNullOrWhiteSpace(user.CoverImageUrl)) missing.Add("CoverImage");
        if (string.IsNullOrWhiteSpace(user.Bio)) missing.Add("Bio");
        if (string.IsNullOrWhiteSpace(user.City)) missing.Add("City");
        if (string.IsNullOrWhiteSpace(user.District)) missing.Add("District");
        if (SplitInterests(user.Interests).Count < 3) missing.Add("Interests");
        if (SplitInterests(user.ActivityPreferences).Count < 2) missing.Add("ActivityPreferences");
        if (SplitSocialLinks(user.SocialLinks).Count < 1) missing.Add("SocialLinks");
        if (string.IsNullOrWhiteSpace(user.Username)) missing.Add("Username");
        return missing;
    }
}
