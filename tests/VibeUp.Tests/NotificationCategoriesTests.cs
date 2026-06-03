using VibeUp.Domain.Common;
using VibeUp.Domain.Entities;

namespace VibeUp.Tests;

public sealed class NotificationCategoriesTests
{
    [Theory]
    [InlineData("FollowRequest", NotificationCategories.Social)]
    [InlineData("ChatMessage", NotificationCategories.Chat)]
    [InlineData("MotorRideStarted", NotificationCategories.Event)]
    [InlineData("ReservationRefunded", NotificationCategories.Reservation)]
    [InlineData("BadgeEarned", NotificationCategories.System)]
    public void FromType_ClassifiesKnownNotificationTypes(string type, string expected)
    {
        Assert.Equal(expected, NotificationCategories.FromType(type));
    }

    [Fact]
    public void IsEnabled_UsesCategoryPreference()
    {
        var preference = new NotificationPreference { ChatEnabled = false };

        Assert.False(NotificationCategories.IsEnabled(preference, "ChatMessage"));
        Assert.True(NotificationCategories.IsEnabled(preference, "EventReminder"));
    }

    [Fact]
    public void IsEnabled_UsesSpecificProductPreferences()
    {
        var preference = new NotificationPreference
        {
            PremiumEnabled = false,
            EventReminderEnabled = false,
            ClubAnnouncementEnabled = false,
            VenueReservationEnabled = false
        };

        Assert.False(NotificationCategories.IsEnabled(preference, "PremiumExpiring"));
        Assert.False(NotificationCategories.IsEnabled(preference, "EventReminder"));
        Assert.False(NotificationCategories.IsEnabled(preference, "ClubAnnouncement"));
        Assert.False(NotificationCategories.IsEnabled(preference, "ReservationConfirmed"));
        Assert.True(NotificationCategories.IsEnabled(preference, "ChatMessage"));
    }
}
