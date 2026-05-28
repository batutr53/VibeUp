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
            FirstName = user.FirstName,
            LastName = user.LastName,
            Username = user.Username,
            Email = canViewFullProfile ? user.Email : string.Empty,
            Phone = canViewFullProfile ? user.Phone : string.Empty,
            AvatarUrl = user.AvatarUrl,
            CoverImageUrl = canViewFullProfile ? user.CoverImageUrl : null,
            Bio = canViewFullProfile ? user.Bio : null,
            BirthDate = canViewFullProfile ? user.BirthDate : null,
            City = canViewFullProfile ? user.City : string.Empty,
            District = canViewFullProfile ? user.District : null,
            Gender = canViewFullProfile ? user.Gender : null,
            Interests = canViewFullProfile ? SplitInterests(user.Interests) : Array.Empty<string>(),
            ActivityPreferences = canViewFullProfile ? SplitInterests(user.ActivityPreferences) : Array.Empty<string>(),
            PurposePreferences = canViewFullProfile ? SplitInterests(user.PurposePreferences) : Array.Empty<string>(),
            SocialLinks = canViewFullProfile ? SplitSocialLinks(user.SocialLinks) : new Dictionary<string, string>(),
            IsEmailVerified = user.IsEmailVerified,
            IsPhoneVerified = user.IsPhoneVerified,
            IsOnboardingCompleted = user.IsOnboardingCompleted,
            ProfileCompletionPercent = CalculateProfileCompletion(user),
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
        var completed = 0;
        var total = 10;
        if (!string.IsNullOrWhiteSpace(user.FirstName) || !string.IsNullOrWhiteSpace(user.FullName)) completed++;
        if (!string.IsNullOrWhiteSpace(user.LastName) || user.FullName.Trim().Contains(' ')) completed++;
        if (!string.IsNullOrWhiteSpace(user.Email) || !string.IsNullOrWhiteSpace(user.Phone)) completed++;
        if (!string.IsNullOrWhiteSpace(user.Username)) completed++;
        if (user.BirthDate.HasValue) completed++;
        if (!string.IsNullOrWhiteSpace(user.City)) completed++;
        if (!string.IsNullOrWhiteSpace(user.AvatarUrl)) completed++;
        if (!string.IsNullOrWhiteSpace(user.Bio)) completed++;
        if (!string.IsNullOrWhiteSpace(user.Interests)) completed++;
        if (!string.IsNullOrWhiteSpace(user.PurposePreferences)) completed++;
        return completed * 100 / total;
    }

    public static IReadOnlyCollection<string> GetMissingProfileFields(User user)
    {
        var missing = new List<string>();
        if (string.IsNullOrWhiteSpace(user.FirstName) && string.IsNullOrWhiteSpace(user.FullName)) missing.Add("Ad");
        if (string.IsNullOrWhiteSpace(user.LastName) && !user.FullName.Trim().Contains(' ')) missing.Add("Soyad");
        if (string.IsNullOrWhiteSpace(user.Username)) missing.Add("Kullanici adi");
        if (!user.BirthDate.HasValue) missing.Add("Dogum tarihi");
        if (string.IsNullOrWhiteSpace(user.City)) missing.Add("Sehir");
        if (string.IsNullOrWhiteSpace(user.AvatarUrl)) missing.Add("Profil fotografi");
        if (string.IsNullOrWhiteSpace(user.Bio)) missing.Add("Bio");
        if (string.IsNullOrWhiteSpace(user.Interests)) missing.Add("Ilgi alanlari");
        if (string.IsNullOrWhiteSpace(user.PurposePreferences)) missing.Add("VibeUp hedefi");
        return missing;
    }
}
