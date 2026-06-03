using VibeUp.Application.Abstractions;
using VibeUp.Application.Mapping;
using VibeUp.Application.Services;
using VibeUp.Application.Validators;
using FluentValidation;
using Mapster;
using Microsoft.Extensions.DependencyInjection;

namespace VibeUp.Application;

public static class DependencyInjection
{
    public static IServiceCollection AddApplication(this IServiceCollection services)
    {
        var config = TypeAdapterConfig.GlobalSettings;
        MappingRegistration.Register(config);
        services.AddSingleton(config);

        services.AddValidatorsFromAssemblyContaining<RegisterRequestValidator>();

        services.AddScoped<IAuthService, AuthService>();
        services.AddScoped<IProfileService, ProfileService>();
        services.AddScoped<IExperienceService, ExperienceService>();
        services.AddScoped<IAdminInsightsService, AdminInsightsService>();
        services.AddScoped<ICategoryService, CategoryService>();
        services.AddScoped<IEventService, EventService>();
        services.AddScoped<IEventReminderService, EventReminderService>();
        services.AddScoped<IFavoriteVenueSlotReminderService, FavoriteVenueSlotReminderService>();
        services.AddScoped<IMotorRideService, MotorRideService>();
        services.AddScoped<IFootActivityService, FootActivityService>();
        services.AddScoped<ITeamService, TeamService>();
        services.AddScoped<IVenueService, VenueService>();
        services.AddScoped<IReservationService, ReservationService>();
        services.AddScoped<IReviewService, ReviewService>();
        services.AddScoped<IComplaintService, ComplaintService>();
        services.AddScoped<INotificationService, NotificationService>();
        services.AddScoped<IAdminService, AdminService>();
        services.AddScoped<IVenueOwnerService, VenueOwnerService>();
        services.AddScoped<IChatService, ChatService>();
        services.AddScoped<IChatVoiceService, ChatVoiceService>();
        services.AddScoped<IChatAutomationService, ChatAutomationService>();
        services.AddScoped<ISocialGraphService, SocialGraphService>();
        services.AddScoped<IPrivacyService, PrivacyService>();
        services.AddScoped<IStoryPermissionService, StoryPermissionService>();
        services.AddScoped<IStoryService, StoryService>();
        services.AddScoped<ISocialService, SocialService>();
        services.AddScoped<ProfileDetailQueryService>();
        services.AddScoped<GamificationService>();
        services.AddScoped<IXpService>(sp => sp.GetRequiredService<GamificationService>());
        services.AddScoped<IBadgeService>(sp => sp.GetRequiredService<GamificationService>());
        services.AddScoped<IGamificationStatsService>(sp => sp.GetRequiredService<GamificationService>());
        services.AddScoped<IGamificationEventHandler>(sp => sp.GetRequiredService<GamificationService>());

        services.AddScoped<IPlanService, PlanService>();
        services.AddScoped<ISubscriptionService, SubscriptionService>();
        services.AddScoped<IUsageLimitService, UsageLimitService>();
        services.AddScoped<IEntitlementService, EntitlementService>();
        services.AddScoped<IPremiumPurchaseService, PremiumPurchaseService>();
        services.AddScoped<IEventBoostService, EventBoostService>();
        services.AddScoped<IPremiumFacadeService, PremiumFacadeService>();
        services.AddScoped<IAdminPremiumService, AdminPremiumService>();
        services.AddScoped<IEventOrganizerPremiumService, EventOrganizerPremiumService>();
        services.AddScoped<IPaymentProvider, MockPaymentProvider>();
        services.AddScoped<IPremiumNotificationService, PremiumNotificationService>();

        return services;
    }
}
