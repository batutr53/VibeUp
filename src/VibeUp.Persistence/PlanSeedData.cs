using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Persistence;

internal static class PlanSeedData
{
    public static async Task SeedAsync(VibeUpDbContext db, CancellationToken cancellationToken = default)
    {
        var now = DateTime.UtcNow;
        foreach (var definition in Definitions)
        {
            var plan = await db.SubscriptionPlans.Include(x => x.Features).FirstOrDefaultAsync(x => x.Code == definition.Code, cancellationToken);
            if (plan is null)
            {
                plan = new SubscriptionPlan
                {
                    Code = definition.Code,
                    Name = definition.Name,
                    Description = definition.Description,
                    PlanType = definition.PlanType,
                    PriceMonthly = definition.PriceMonthly,
                    PriceYearly = definition.PriceYearly,
                    Currency = "TRY",
                    IsActive = true,
                    IsPublic = definition.IsPublic,
                    SortOrder = definition.SortOrder,
                    CreatedAt = now
                };
                await db.SubscriptionPlans.AddAsync(plan, cancellationToken);
                await db.SaveChangesAsync(cancellationToken);
            }
            else
            {
                plan.Name = definition.Name;
                plan.Description = definition.Description;
                plan.PlanType = definition.PlanType;
                plan.PriceMonthly = definition.PriceMonthly;
                plan.PriceYearly = definition.PriceYearly;
                plan.IsPublic = definition.IsPublic;
                plan.SortOrder = definition.SortOrder;
                plan.IsActive = true;
                plan.UpdatedAt = now;
            }

            foreach (var feature in definition.Features)
            {
                var existing = plan.Features.FirstOrDefault(x => x.FeatureCode == feature.FeatureCode);
                if (existing is null)
                {
                    await db.PlanFeatures.AddAsync(new PlanFeature
                    {
                        PlanId = plan.Id,
                        FeatureCode = feature.FeatureCode,
                        IsEnabled = feature.IsEnabled,
                        LimitValue = feature.LimitValue,
                        LimitPeriod = feature.LimitPeriod,
                        CreatedAt = now
                    }, cancellationToken);
                }
                else
                {
                    existing.IsEnabled = feature.IsEnabled;
                    existing.LimitValue = feature.LimitValue;
                    existing.LimitPeriod = feature.LimitPeriod;
                    existing.UpdatedAt = now;
                }
            }
        }

        await db.SaveChangesAsync(cancellationToken);
    }

    private static readonly IReadOnlyCollection<PlanDefinition> Definitions =
    [
        FreePlan(),
        PlusPlan(),
        OrganizerProPlan(),
        ClubProPlan(),
        EnterprisePlan()
    ];

    private static PlanDefinition FreePlan() => new(
        "free", "Free", "Temel VibeUp deneyimi.", PlanType.Free, null, null, false, 0,
        Feature(PremiumFeatureCodes.EventCreate, true),
        Feature(PremiumFeatureCodes.EventCreateMonthlyLimit, true, 3, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.EventMaxParticipants, true, 20),
        Feature(PremiumFeatureCodes.EventQrCheckin, false),
        Feature(PremiumFeatureCodes.EventWaitlist, false),
        Feature(PremiumFeatureCodes.EventApprovalRequired, true),
        Feature(PremiumFeatureCodes.EventBulkInvite, false),
        Feature(PremiumFeatureCodes.EventBulkInviteMonthlyLimit, true, 20, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.EventBulkAnnouncement, false),
        Feature(PremiumFeatureCodes.EventBulkAnnouncementMonthlyLimit, true, 3, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.EventAdvancedStats, false),
        Feature(PremiumFeatureCodes.EventNoShowAnalysis, false),
        Feature(PremiumFeatureCodes.EventParticipantExport, false),
        Feature(PremiumFeatureCodes.EventPostEventReport, false),
        Feature(PremiumFeatureCodes.EventBoost, false),
        Feature(PremiumFeatureCodes.EventMapRoute, false),
        Feature(PremiumFeatureCodes.ClubCreate, false),
        Feature(PremiumFeatureCodes.ClubMaxMembers, true, 50),
        Feature(PremiumFeatureCodes.ClubRoles, false),
        Feature(PremiumFeatureCodes.ClubAnalytics, false),
        Feature(PremiumFeatureCodes.AiEventAssistant, false),
        Feature(PremiumFeatureCodes.AiMonthlyCredits, true, 0, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.StoryMonthlyLimit, true, 20, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.PostMonthlyLimit, true, 30, LimitPeriod.Monthly)
    );

    private static PlanDefinition PlusPlan() => new(
        "plus", "VibeUp Premium", "Tum premium ozellikleri tek planda.", PlanType.Plus, 199m, 1990m, true, 10,
        Feature(PremiumFeatureCodes.ProfileVisitors, true),
        Feature(PremiumFeatureCodes.ProfileTheme, true),
        Feature(PremiumFeatureCodes.ProfileBadgeShowcase, true),
        Feature(PremiumFeatureCodes.DiscoveryAdvancedFilters, true),
        Feature(PremiumFeatureCodes.NotificationFavoriteAlerts, true),
        Feature(PremiumFeatureCodes.ProfileBoost, true),
        Feature(PremiumFeatureCodes.AiRecommendations, true),
        Feature(PremiumFeatureCodes.EventCreate, true),
        Feature(PremiumFeatureCodes.EventCreateMonthlyLimit, true, 100, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.EventMaxParticipants, true, 500),
        Feature(PremiumFeatureCodes.EventQrCheckin, true),
        Feature(PremiumFeatureCodes.EventWaitlist, true),
        Feature(PremiumFeatureCodes.EventApprovalRequired, true),
        Feature(PremiumFeatureCodes.EventBulkInvite, true),
        Feature(PremiumFeatureCodes.EventBulkInviteMonthlyLimit, true, 1000, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.EventBulkAnnouncement, true),
        Feature(PremiumFeatureCodes.EventBulkAnnouncementMonthlyLimit, true, 100, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.EventAdvancedStats, true),
        Feature(PremiumFeatureCodes.EventNoShowAnalysis, true),
        Feature(PremiumFeatureCodes.EventParticipantExport, true),
        Feature(PremiumFeatureCodes.EventPostEventReport, true),
        Feature(PremiumFeatureCodes.EventBoost, true),
        Feature(PremiumFeatureCodes.EventMapRoute, true),
        Feature(PremiumFeatureCodes.ClubCreate, true),
        Feature(PremiumFeatureCodes.ClubMaxMembers, true, 1000),
        Feature(PremiumFeatureCodes.ClubRoles, true),
        Feature(PremiumFeatureCodes.ClubAnalytics, true),
        Feature(PremiumFeatureCodes.ClubVerifiedBadge, true),
        Feature(PremiumFeatureCodes.ClubCustomSlug, true),
        Feature(PremiumFeatureCodes.ClubBulkAnnouncement, true, 100, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.ClubPolls, true),
        Feature(PremiumFeatureCodes.ClubAlbum, true),
        Feature(PremiumFeatureCodes.ClubBoost, true),
        Feature(PremiumFeatureCodes.AiEventAssistant, true),
        Feature(PremiumFeatureCodes.AiMonthlyCredits, true, 100, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.StoryMonthlyLimit, true, 100, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.PostMonthlyLimit, true, 200, LimitPeriod.Monthly)
    );

    private static PlanDefinition OrganizerProPlan() => new(
        "organizer_pro", "Organizer Pro", "Eski etkinlik premium plani.", PlanType.OrganizerPro, 299m, 2990m, false, 20,
        Feature(PremiumFeatureCodes.EventCreate, true),
        Feature(PremiumFeatureCodes.EventCreateMonthlyLimit, true, 100, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.EventMaxParticipants, true, 250),
        Feature(PremiumFeatureCodes.EventQrCheckin, true),
        Feature(PremiumFeatureCodes.EventWaitlist, true),
        Feature(PremiumFeatureCodes.EventApprovalRequired, true),
        Feature(PremiumFeatureCodes.EventBulkInvite, true),
        Feature(PremiumFeatureCodes.EventBulkInviteMonthlyLimit, true, 1000, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.EventBulkAnnouncement, true),
        Feature(PremiumFeatureCodes.EventBulkAnnouncementMonthlyLimit, true, 100, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.EventAdvancedStats, true),
        Feature(PremiumFeatureCodes.EventNoShowAnalysis, true),
        Feature(PremiumFeatureCodes.EventParticipantExport, true),
        Feature(PremiumFeatureCodes.EventPostEventReport, true),
        Feature(PremiumFeatureCodes.EventBoost, true),
        Feature(PremiumFeatureCodes.EventMapRoute, true),
        Feature(PremiumFeatureCodes.AiEventAssistant, true),
        Feature(PremiumFeatureCodes.AiMonthlyCredits, true, 50, LimitPeriod.Monthly)
    );

    private static PlanDefinition ClubProPlan() => new(
        "club_pro", "Club Pro", "Eski kulup premium plani.", PlanType.ClubPro, 399m, 3990m, false, 30,
        Feature(PremiumFeatureCodes.ClubCreate, true),
        Feature(PremiumFeatureCodes.ClubMaxMembers, true, 1000),
        Feature(PremiumFeatureCodes.ClubRoles, true),
        Feature(PremiumFeatureCodes.ClubAnalytics, true),
        Feature(PremiumFeatureCodes.ClubVerifiedBadge, true),
        Feature(PremiumFeatureCodes.ClubCustomSlug, true),
        Feature(PremiumFeatureCodes.ClubBulkAnnouncement, true, 100, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.ClubPolls, true),
        Feature(PremiumFeatureCodes.ClubAlbum, true),
        Feature(PremiumFeatureCodes.ClubBoost, true),
        Feature(PremiumFeatureCodes.EventCreateMonthlyLimit, true, 100, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.EventMaxParticipants, true, 500),
        Feature(PremiumFeatureCodes.EventMapRoute, true)
    );

    private static PlanDefinition EnterprisePlan() => new(
        "enterprise", "Enterprise", "Buyuk organizasyonlar icin.", PlanType.Enterprise, null, null, false, 40,
        Feature(PremiumFeatureCodes.EventCreate, true),
        Feature(PremiumFeatureCodes.EventCreateMonthlyLimit, true, null),
        Feature(PremiumFeatureCodes.EventMaxParticipants, true, null),
        Feature(PremiumFeatureCodes.EventQrCheckin, true),
        Feature(PremiumFeatureCodes.EventWaitlist, true),
        Feature(PremiumFeatureCodes.EventAdvancedStats, true),
        Feature(PremiumFeatureCodes.EventParticipantExport, true),
        Feature(PremiumFeatureCodes.ClubMaxMembers, true, null),
        Feature(PremiumFeatureCodes.ClubRoles, true),
        Feature(PremiumFeatureCodes.AiMonthlyCredits, true, null, LimitPeriod.Monthly),
        Feature(PremiumFeatureCodes.EventMapRoute, true)
    );

    private static FeatureSeed Feature(string code, bool enabled, int? limit = null, LimitPeriod period = LimitPeriod.None)
        => new(code, enabled, limit, period);

    private sealed record PlanDefinition(
        string Code,
        string Name,
        string Description,
        PlanType PlanType,
        decimal? PriceMonthly,
        decimal? PriceYearly,
        bool IsPublic,
        int SortOrder,
        params FeatureSeed[] Features);

    private sealed record FeatureSeed(string FeatureCode, bool IsEnabled, int? LimitValue, LimitPeriod LimitPeriod);
}

internal static class PremiumFeatureCodes
{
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
    public const string ProfileVisitors = "profile.visitors";
    public const string ProfileTheme = "profile.theme";
    public const string ProfileBadgeShowcase = "profile.badge_showcase";
    public const string DiscoveryAdvancedFilters = "discovery.advanced_filters";
    public const string NotificationFavoriteAlerts = "notification.favorite_alerts";
    public const string ProfileBoost = "profile.boost";
    public const string AiRecommendations = "ai.recommendations";
    public const string AiEventAssistant = "ai.event_assistant";
    public const string AiMonthlyCredits = "ai.monthly_credits";
    public const string StoryMonthlyLimit = "story.monthly_limit";
    public const string PostMonthlyLimit = "post.monthly_limit";
}
