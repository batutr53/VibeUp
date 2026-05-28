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
        services.AddScoped<ICategoryService, CategoryService>();
        services.AddScoped<IEventService, EventService>();
        services.AddScoped<ITeamService, TeamService>();
        services.AddScoped<IVenueService, VenueService>();
        services.AddScoped<IReservationService, ReservationService>();
        services.AddScoped<IReviewService, ReviewService>();
        services.AddScoped<IComplaintService, ComplaintService>();
        services.AddScoped<INotificationService, NotificationService>();
        services.AddScoped<IAdminService, AdminService>();
        services.AddScoped<IVenueOwnerService, VenueOwnerService>();
        services.AddScoped<IChatService, ChatService>();
        services.AddScoped<IChatAutomationService, ChatAutomationService>();
        services.AddScoped<ISocialGraphService, SocialGraphService>();
        services.AddScoped<ISocialService, SocialService>();

        return services;
    }
}
