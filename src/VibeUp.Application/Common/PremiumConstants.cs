namespace VibeUp.Application.Common;

public static class PremiumPlanCodes
{
    public const string Free = "free";
    public const string Plus = "plus";
    public const string OrganizerPro = "organizer_pro";
    public const string ClubPro = "club_pro";
    public const string Enterprise = "enterprise";
}

public static class PremiumFeatureCodes
{
    public const string ProfileVisitors = "profile.visitors";
    public const string ProfileBoost = "profile.boost";
    public const string ProfileTheme = "profile.theme";
    public const string ProfileBadgeShowcase = "profile.badge_showcase";
    public const string DiscoveryAdvancedFilters = "discovery.advanced_filters";
    public const string NotificationFavoriteAlerts = "notification.favorite_alerts";

    public const string EventCreate = "event.create";
    public const string EventCreateMonthlyLimit = "event.create.monthly_limit";
    public const string EventMaxParticipants = "event.max_participants";
    public const string EventQrCheckin = "event.qr_checkin";
    public const string EventWaitlist = "event.waitlist";
    public const string EventApprovalRequired = "event.approval_required";
    public const string EventBulkInvite = "event.bulk_invite";
    public const string EventBulkInviteMonthlyLimit = "event.bulk_invite.monthly_limit";
    public const string EventBulkAnnouncement = "event.bulk_announcement";
    public const string EventBulkAnnouncementMonthlyLimit = "event.bulk_announcement.monthly_limit";
    public const string EventAdvancedStats = "event.advanced_stats";
    public const string EventNoShowAnalysis = "event.no_show_analysis";
    public const string EventParticipantExport = "event.participant_export";
    public const string EventPostEventReport = "event.post_event_report";
    public const string EventBoost = "event.boost";
    public const string EventPublicSharePage = "event.public_share_page";
    public const string EventMapRoute = "event.map_route";

    public const string ClubCreate = "club.create";
    public const string ClubMaxMembers = "club.max_members";
    public const string ClubRoles = "club.roles";
    public const string ClubAnalytics = "club.analytics";
    public const string ClubVerifiedBadge = "club.verified_badge";
    public const string ClubCustomSlug = "club.custom_slug";
    public const string ClubBulkAnnouncement = "club.bulk_announcement";
    public const string ClubPolls = "club.polls";
    public const string ClubAlbum = "club.album";
    public const string ClubBoost = "club.boost";

    public const string AiEventAssistant = "ai.event_assistant";
    public const string AiAnnouncementWriter = "ai.announcement_writer";
    public const string AiRecommendations = "ai.recommendations";
    public const string AiModeration = "ai.moderation";
    public const string AiMonthlyCredits = "ai.monthly_credits";

    public const string StoryMonthlyLimit = "story.monthly_limit";
    public const string PostMonthlyLimit = "post.monthly_limit";
    public const string MediaStorageLimit = "media.storage_limit";
    public const string ChatAdvancedControls = "chat.advanced_controls";
}

public static class PremiumErrorCodes
{
    public const string FeatureRequiresPremium = "FEATURE_REQUIRES_PREMIUM";
    public const string UsageLimitExceeded = "USAGE_LIMIT_EXCEEDED";
}
