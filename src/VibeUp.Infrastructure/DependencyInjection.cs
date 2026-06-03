using System.Text;
using VibeUp.Application.Abstractions;
using VibeUp.Infrastructure.Authentication;
using VibeUp.Infrastructure.CurrentUser;
using VibeUp.Infrastructure.Logging;
using VibeUp.Infrastructure.Security;
using VibeUp.Infrastructure.Services;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Hosting;
using Microsoft.IdentityModel.Protocols.OpenIdConnect;
using Microsoft.IdentityModel.Tokens;

namespace VibeUp.Infrastructure;

public static class DependencyInjection
{
    public static IServiceCollection AddInfrastructure(this IServiceCollection services, IConfiguration configuration)
    {
        var jwtSection = configuration.GetSection(JwtOptions.SectionName);
        services.Configure<JwtOptions>(jwtSection);
        services.Configure<ChatModuleOptions>(configuration.GetSection(ChatModuleOptions.SectionName));
        services.Configure<LiveKitOptions>(configuration.GetSection(LiveKitOptions.SectionName));
        services.Configure<PushNotificationOptions>(configuration.GetSection(PushNotificationOptions.SectionName));
        services.Configure<VerificationCodeSenderOptions>(configuration.GetSection(VerificationCodeSenderOptions.SectionName));
        services.Configure<TrPosOptions>(configuration.GetSection(TrPosOptions.SectionName));
        var jwtOptions = jwtSection.Get<JwtOptions>() ?? new JwtOptions();

        services.AddHttpContextAccessor();
        services.AddHttpClient(nameof(NotificationSender));
        services.AddHttpClient(nameof(TrPosService));
        services.AddScoped<ICurrentUserService, CurrentUserService>();
        services.AddScoped<IDateTimeProvider, DateTimeProvider>();
        services.AddScoped<IPasswordHasher, BcryptPasswordHasher>();
        services.AddScoped<IJwtTokenService, JwtTokenService>();
        services.AddScoped<IFileStorageService, LocalPlaceholderFileStorageService>();
        services.AddScoped<IVerificationCodeSender, VerificationCodeSender>();
        services.AddScoped<INotificationSender, NotificationSender>();
        services.AddScoped<ITrPosService, TrPosService>();
        services.AddScoped<IChatRealtimeNotifier, ChatRealtimeNotifier>();
        services.AddScoped<ILiveKitTokenService, LiveKitTokenService>();
        services.AddScoped<IMotorRideLiveNotifier, MotorRideLiveNotifier>();
        services.AddScoped<IFootActivityLiveNotifier, FootActivityLiveNotifier>();

        services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme)
            .AddJwtBearer(options =>
            {
                options.Events = new JwtBearerEvents
                {
                    OnMessageReceived = context =>
                    {
                        var accessToken = context.Request.Query["access_token"];
                        var path = context.HttpContext.Request.Path;
                        if (!string.IsNullOrWhiteSpace(accessToken) &&
                            (path.StartsWithSegments("/hubs/chat") || path.StartsWithSegments("/hubs/motor-ride") || path.StartsWithSegments("/hubs/foot-activity")))
                        {
                            context.Token = accessToken;
                        }

                        return Task.CompletedTask;
                    }
                };
                options.TokenValidationParameters = new TokenValidationParameters
                {
                    ValidateIssuer = true,
                    ValidateAudience = true,
                    ValidateLifetime = true,
                    ValidateIssuerSigningKey = true,
                    ValidIssuer = jwtOptions.Issuer,
                    ValidAudience = jwtOptions.Audience,
                    IssuerSigningKey = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(jwtOptions.Secret)),
                    ClockSkew = TimeSpan.Zero
                };
            });

        services.AddAuthorization();

        return services;
    }

    public static IHostBuilder AddInfrastructureLogging(this IHostBuilder hostBuilder, IConfiguration configuration)
        => hostBuilder.UseVibeUpSerilog(configuration);
}
