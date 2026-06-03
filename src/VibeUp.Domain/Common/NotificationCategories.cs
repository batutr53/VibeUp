namespace VibeUp.Domain.Common;

using VibeUp.Domain.Entities;

public static class NotificationCategories
{
    public const string All = "All";
    public const string Social = "Social";
    public const string Chat = "Chat";
    public const string Event = "Event";
    public const string Reservation = "Reservation";
    public const string System = "System";

    public static string FromType(string? type)
    {
        var normalized = type?.Trim().ToLowerInvariant() ?? string.Empty;
        if (normalized.Contains("chat") || normalized.Contains("message") || normalized.Contains("storyreply"))
        {
            return Chat;
        }
        if (normalized.Contains("reservation") || normalized.Contains("refund") || normalized.Contains("payment"))
        {
            return Reservation;
        }
        if (normalized.Contains("event") || normalized.Contains("ride") || normalized.Contains("footactivity") || normalized.Contains("invite"))
        {
            return Event;
        }
        if (normalized.Contains("follow") || normalized.Contains("club") || normalized.Contains("post") || normalized.Contains("story"))
        {
            return Social;
        }
        return System;
    }

    public static bool IsEnabled(NotificationPreference? preference, string? type)
    {
        if (preference is null) return true;
        var normalized = type?.Trim().ToLowerInvariant() ?? string.Empty;
        if (normalized.Contains("premium")) return preference.PremiumEnabled;
        if (normalized == "eventreminder") return preference.EventEnabled && preference.EventReminderEnabled;
        if (normalized == "clubannouncement") return preference.SocialEnabled && preference.ClubAnnouncementEnabled;
        if (normalized.Contains("reservation") || normalized.Contains("venue")) return preference.ReservationEnabled && preference.VenueReservationEnabled;
        return FromType(type) switch
        {
            Social => preference.SocialEnabled,
            Chat => preference.ChatEnabled,
            Event => preference.EventEnabled,
            Reservation => preference.ReservationEnabled,
            _ => preference.SystemEnabled
        };
    }
}
