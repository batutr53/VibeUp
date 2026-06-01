using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Persistence;

internal static class BadgeSeedData
{
    public static IReadOnlyCollection<BadgeDefinition> Definitions { get; } =
    [
        Badge("FirstEventJoined", "Ilk Etkinligim", "Ilk etkinligine katildin.", BadgeCategory.Participation, BadgeRequirementType.EventJoinedCount, 1, "#3B82F6", 10),
        Badge("FiveEventsJoined", "Aktif Katilimci", "5 etkinlige katildin.", BadgeCategory.Participation, BadgeRequirementType.EventJoinedCount, 5, "#3B82F6", 20),
        Badge("TenEventsJoined", "Sosyal Gezgin", "10 etkinlige katildin.", BadgeCategory.Participation, BadgeRequirementType.EventJoinedCount, 10, "#6366F1", 30),
        Badge("FiftyEventsJoined", "VibeUp Mudavimi", "50 etkinlige katildin.", BadgeCategory.Participation, BadgeRequirementType.EventJoinedCount, 50, "#8B5CF6", 40),
        Badge("FirstCheckIn", "Gercek Katilimci", "Ilk etkinlik check-in islemini tamamladin.", BadgeCategory.CheckIn, BadgeRequirementType.CheckInCount, 1, "#22C55E", 50),
        Badge("TenCheckIns", "Guvenilir Katilimci", "10 etkinlikte check-in yaptin.", BadgeCategory.CheckIn, BadgeRequirementType.CheckInCount, 10, "#16A34A", 60),
        Badge("FirstEventCreated", "Ilk Organizasyon", "Ilk etkinligini olusturdun.", BadgeCategory.Organizer, BadgeRequirementType.EventCreatedCount, 1, "#F97316", 70),
        Badge("FiveEventsCreated", "Organizator", "5 etkinlik olusturdun.", BadgeCategory.Organizer, BadgeRequirementType.EventCreatedCount, 5, "#EA580C", 80),
        Badge("PopularOrganizer", "Populer Organizator", "Etkinliklerine toplam 100 katilimci ulasti.", BadgeCategory.Organizer, BadgeRequirementType.EventCreatedCount, 100, "#DC2626", 90),
        Badge("FirstFollower", "Ilk Takipcim", "Ilk takipcini kazandin.", BadgeCategory.Social, BadgeRequirementType.FollowerCount, 1, "#EC4899", 100),
        Badge("HundredFollowers", "Populer Profil", "100 takipciye ulastin.", BadgeCategory.Social, BadgeRequirementType.FollowerCount, 100, "#DB2777", 110),
        Badge("FirstPost", "Ilk Paylasim", "Ilk gonderini paylastin.", BadgeCategory.Social, BadgeRequirementType.PostCount, 1, "#06B6D4", 120),
        Badge("TenPosts", "Icerik Ureticisi", "10 gonderi paylastin.", BadgeCategory.Social, BadgeRequirementType.PostCount, 10, "#0891B2", 130),
        Badge("FirstStory", "Ilk Hikaye", "Ilk hikayeni paylastin.", BadgeCategory.Social, BadgeRequirementType.StoryCount, 1, "#A855F7", 140),
        Badge("ProfileCompleted", "Profil Tamamlandi", "Profil bilgilerini tamamladin.", BadgeCategory.Profile, BadgeRequirementType.ProfileCompleted, 100, "#14B8A6", 150),
        Badge("ProfilePhotoAdded", "Yuzunu Gosterdin", "Profil fotografini ekledin.", BadgeCategory.Profile, BadgeRequirementType.ProfileCompleted, 1, "#0D9488", 160),
        Badge("PhoneVerified", "Telefon Dogrulandi", "Telefon numarani dogruladin.", BadgeCategory.Trust, BadgeRequirementType.PhoneVerified, 1, "#22C55E", 170),
        Badge("EmailVerified", "E-posta Dogrulandi", "E-posta adresini dogruladin.", BadgeCategory.Trust, BadgeRequirementType.EmailVerified, 1, "#22C55E", 180),
        Badge("TrustedUser", "Guvenilir Uye", "Guvenilir kullanici kriterlerini tamamladin.", BadgeCategory.Trust, BadgeRequirementType.TrustedUserCriteria, 1, "#22C55E", 190),
        Badge("FirstClubJoined", "Topluluga Katildin", "Ilk kulubune katildin.", BadgeCategory.Club, BadgeRequirementType.ClubJoinedCount, 1, "#84CC16", 200),
        Badge("FirstClubCreated", "Topluluk Kurucusu", "Ilk kulubunu olusturdun.", BadgeCategory.Club, BadgeRequirementType.ClubCreatedCount, 1, "#65A30D", 210),
        Badge("CampingLover", "Kamp Sever", "3 kamp etkinligine katildin.", BadgeCategory.Activity, BadgeRequirementType.ActivityCategoryJoinedCount, 3, "#92400E", 220, "kamp"),
        Badge("VolleyballLover", "Voleybol Tutkunu", "3 voleybol etkinligine katildin.", BadgeCategory.Activity, BadgeRequirementType.ActivityCategoryJoinedCount, 3, "#2563EB", 230, "voleybol"),
        Badge("Runner", "Kosu Insani", "3 kosu etkinligine katildin.", BadgeCategory.Activity, BadgeRequirementType.ActivityCategoryJoinedCount, 3, "#F59E0B", 240, "kosu"),
        Badge("FirstMotorRide", "Ilk Motor Surusu", "Ilk motor surusunu tamamladin.", BadgeCategory.Activity, BadgeRequirementType.ActivityCategoryJoinedCount, 1, "#111827", 250, "motor"),
        Badge("TenMotorRides", "Yol Kaptani", "10 motor surusu tamamladin.", BadgeCategory.Activity, BadgeRequirementType.ActivityCategoryJoinedCount, 10, "#374151", 260, "motor"),
        Badge("LongRide100Km", "100km Surucusu", "Tek suruste 100 km ustu mesafe kat ettin.", BadgeCategory.Activity, BadgeRequirementType.ActivityCategoryJoinedCount, 100, "#DC2626", 270, "motor-distance"),
        Badge("RideBondBuilder", "Birlik Kurucusu", "Motor suruslerinde 3 birlik kazandin.", BadgeCategory.Social, BadgeRequirementType.ClubJoinedCount, 3, "#7C3AED", 280, "ride-bond"),
        Badge("FirstWalk", "Ilk Yuruyus", "Ilk yuruyus etkinligini tamamladin.", BadgeCategory.Activity, BadgeRequirementType.ActivityCategoryJoinedCount, 1, "#059669", 290, "yuruyus"),
        Badge("TenWalks", "Yuruyus Tutkunu", "10 yuruyus etkinligi tamamladin.", BadgeCategory.Activity, BadgeRequirementType.ActivityCategoryJoinedCount, 10, "#047857", 300, "yuruyus"),
        Badge("FirstRun", "Ilk Kosu", "Ilk kosu etkinligini tamamladin.", BadgeCategory.Activity, BadgeRequirementType.ActivityCategoryJoinedCount, 1, "#EA580C", 310, "kosu"),
        Badge("TenRuns", "Kosu Tutkunu", "10 kosu etkinligi tamamladin.", BadgeCategory.Activity, BadgeRequirementType.ActivityCategoryJoinedCount, 10, "#C2410C", 320, "kosu")
    ];

    private static BadgeDefinition Badge(
        string code,
        string name,
        string description,
        BadgeCategory category,
        BadgeRequirementType requirementType,
        int requirementValue,
        string color,
        int sortOrder,
        string? requirementKey = null)
        => new()
        {
            Code = code,
            Name = name,
            Description = description,
            Category = category,
            RequirementType = requirementType,
            RequirementValue = requirementValue,
            RequirementKey = requirementKey,
            Color = color,
            IsActive = true,
            IsSecret = false,
            SortOrder = sortOrder
        };
}
