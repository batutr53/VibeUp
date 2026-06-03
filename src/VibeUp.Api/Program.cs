using System.Text.Json.Serialization;
using VibeUp.Api.Extensions;
using VibeUp.Api.HostedServices;
using VibeUp.Api.Middlewares;
using VibeUp.Application;
using VibeUp.Application.Abstractions;
using VibeUp.Application.Services;
using VibeUp.Infrastructure;
using VibeUp.Infrastructure.Authentication;
using VibeUp.Infrastructure.Hubs;
using VibeUp.Persistence;
using FluentValidation.AspNetCore;
using Microsoft.AspNetCore.Http.Json;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.FileProviders;
using Serilog;

var builder = WebApplication.CreateBuilder(args);

if (builder.Environment.IsDevelopment())
{
    builder.Configuration.AddJsonFile(
        Path.Combine("secrets", "development.local.json"),
        optional: true,
        reloadOnChange: true);
}

var connectionString = Environment.GetEnvironmentVariable("VIBEUP_CONNECTION_STRING");
if (!string.IsNullOrWhiteSpace(connectionString))
{
    builder.Configuration["ConnectionStrings:DefaultConnection"] = connectionString;
}

var liveKitSecretsPath = Path.Combine(builder.Environment.ContentRootPath, "secrets", "livekit.json");
if (!File.Exists(liveKitSecretsPath) && builder.Environment.IsDevelopment())
{
    var examplePath = Path.Combine(builder.Environment.ContentRootPath, "secrets", "livekit.json.example");
    if (File.Exists(examplePath))
    {
        liveKitSecretsPath = examplePath;
    }
}

if (File.Exists(liveKitSecretsPath))
{
    builder.Configuration.AddJsonFile(liveKitSecretsPath, optional: true, reloadOnChange: true);
}

var liveKitApiKey = Environment.GetEnvironmentVariable("LIVEKIT_API_KEY");
var liveKitApiSecret = Environment.GetEnvironmentVariable("LIVEKIT_API_SECRET");
var liveKitServerUrl = Environment.GetEnvironmentVariable("LIVEKIT_SERVER_URL");
if (!string.IsNullOrWhiteSpace(liveKitApiKey))
{
    builder.Configuration["LiveKit:ApiKey"] = liveKitApiKey;
}
if (!string.IsNullOrWhiteSpace(liveKitApiSecret))
{
    builder.Configuration["LiveKit:ApiSecret"] = liveKitApiSecret;
}
if (!string.IsNullOrWhiteSpace(liveKitServerUrl))
{
    builder.Configuration["LiveKit:ServerUrl"] = liveKitServerUrl;
}

var jwtSecret = Environment.GetEnvironmentVariable("VIBEUP_JWT_SECRET");
if (!string.IsNullOrWhiteSpace(jwtSecret))
{
    builder.Configuration["Jwt:Secret"] = jwtSecret;
}
else if (string.IsNullOrWhiteSpace(builder.Configuration["Jwt:Secret"]))
{
    if (!builder.Environment.IsDevelopment())
    {
        throw new InvalidOperationException("VIBEUP_JWT_SECRET production ortaminda zorunludur.");
    }

    builder.Configuration["Jwt:Secret"] = "development-only-secret-change-before-production";
}

var firebaseServiceAccountPath = Environment.GetEnvironmentVariable("VIBEUP_FIREBASE_SERVICE_ACCOUNT_JSON");
if (!string.IsNullOrWhiteSpace(firebaseServiceAccountPath))
{
    builder.Configuration["PushNotifications:ServiceAccountJsonPath"] = firebaseServiceAccountPath;
}

foreach (var item in new Dictionary<string, string?>
{
    ["TrPos:ApiKey"] = Environment.GetEnvironmentVariable("VIBEUP_TRPOS_API_KEY"),
    ["TrPos:PublicKey"] = Environment.GetEnvironmentVariable("VIBEUP_TRPOS_PUBLIC_KEY"),
    ["TrPos:SecretKey"] = Environment.GetEnvironmentVariable("VIBEUP_TRPOS_SECRET_KEY"),
    ["TrPos:BaseUrl"] = Environment.GetEnvironmentVariable("VIBEUP_TRPOS_BASE_URL"),
    ["TrPos:ReturnUrl"] = Environment.GetEnvironmentVariable("VIBEUP_TRPOS_RETURN_URL")
})
{
    if (!string.IsNullOrWhiteSpace(item.Value)) builder.Configuration[item.Key] = item.Value;
}

builder.Host.AddInfrastructureLogging(builder.Configuration);

builder.Services.AddApplication();
builder.Services.AddSingleton<IPremiumOptions>(new PremiumOptions
{
    AllowMockPayments = builder.Environment.IsDevelopment(),
    TestPremiumAccessEnabled = builder.Environment.IsDevelopment() && builder.Configuration.GetValue<bool>("Premium:TestAccessEnabled")
});
builder.Services.AddInfrastructure(builder.Configuration);
builder.Services.AddPersistence(builder.Configuration);
builder.Services.AddFluentValidationAutoValidation();
builder.Services.AddCors(options =>
{
    options.AddPolicy("MobileClients", policy =>
    {
        policy.AllowAnyHeader().AllowAnyMethod().AllowCredentials().SetIsOriginAllowed(_ => true);
    });
});

builder.Services.Configure<JsonOptions>(options =>
{
    options.SerializerOptions.DefaultIgnoreCondition = JsonIgnoreCondition.WhenWritingNull;
    options.SerializerOptions.Converters.Add(new JsonStringEnumConverter());
    options.SerializerOptions.PropertyNamingPolicy = System.Text.Json.JsonNamingPolicy.CamelCase;
});

builder.Services.AddControllers().AddJsonOptions(options =>
{
    options.JsonSerializerOptions.DefaultIgnoreCondition = JsonIgnoreCondition.WhenWritingNull;
    options.JsonSerializerOptions.Converters.Add(new JsonStringEnumConverter());
    options.JsonSerializerOptions.PropertyNamingPolicy = System.Text.Json.JsonNamingPolicy.CamelCase;
});
builder.Services.AddSignalR();

builder.Services.AddHealthChecks()
    .AddCheck<VibeUp.Api.Health.DatabaseHealthCheck>("database");
builder.Services.AddVibeUpSwagger();
builder.Services.AddHostedService<PremiumMaintenanceHostedService>();
builder.Services.Configure<JwtOptions>(builder.Configuration.GetSection(JwtOptions.SectionName));

builder.Services.AddRateLimiter(_ => { });

var app = builder.Build();

var pushEnabled = builder.Configuration.GetValue<bool>("PushNotifications:Enabled");
var pushJsonPath = builder.Configuration["PushNotifications:ServiceAccountJsonPath"];
if (pushEnabled && !string.IsNullOrWhiteSpace(pushJsonPath))
{
    var candidatePaths = new List<string>();
    if (Path.IsPathRooted(pushJsonPath))
    {
        candidatePaths.Add(pushJsonPath);
    }
    else
    {
        candidatePaths.Add(Path.Combine(builder.Environment.ContentRootPath, pushJsonPath));
    }

    candidatePaths.Add(Path.Combine(builder.Environment.ContentRootPath, "secrets", "vibeup-f9620-6e48c1ce1f26.json"));
    candidatePaths.Add(Path.Combine(builder.Environment.ContentRootPath, "secrets", "firebase-admin.json"));

    var resolvedPushJsonPath = candidatePaths.FirstOrDefault(File.Exists);
    if (resolvedPushJsonPath is null)
    {
        Log.Warning(
            "Firebase service account json bulunamadi. Push bildirimleri gonderilemez. Beklenen konum: {Path}",
            Path.Combine(builder.Environment.ContentRootPath, "secrets", "vibeup-f9620-6e48c1ce1f26.json"));
    }
    else if (!string.Equals(resolvedPushJsonPath, candidatePaths[0], StringComparison.OrdinalIgnoreCase))
    {
        builder.Configuration["PushNotifications:ServiceAccountJsonPath"] = resolvedPushJsonPath;
        Log.Information("Firebase service account json bulundu: {Path}", resolvedPushJsonPath);
    }
}

app.UseSerilogRequestLogging();
app.UseMiddleware<RequestResponseLoggingMiddleware>();
app.UseMiddleware<GlobalExceptionMiddleware>();
app.UseCors("MobileClients");
var uploadsRoot = Path.Combine(app.Environment.ContentRootPath, "uploads");
Directory.CreateDirectory(uploadsRoot);
app.Use(async (context, next) =>
{
    if (context.Request.Path.StartsWithSegments("/uploads/venue-proofs"))
    {
        context.Response.StatusCode = StatusCodes.Status404NotFound;
        return;
    }

    await next();
});
app.UseStaticFiles(new StaticFileOptions
{
    FileProvider = new PhysicalFileProvider(uploadsRoot),
    RequestPath = "/uploads",
    ServeUnknownFileTypes = true,
    DefaultContentType = "application/octet-stream"
});

if (app.Environment.IsDevelopment())
{
    app.UseSwagger();
    app.UseSwaggerUI();
}
else
{
    app.UseSwagger();
    app.UseSwaggerUI();
}

app.MapGet("/", () => Results.Redirect("/swagger"));

app.UseAuthentication();
app.UseAuthorization();
app.MapHealthChecks("/healthchecks");
app.MapControllers();
app.MapHub<ChatHub>("/hubs/chat");
app.MapHub<MotorRideHub>("/hubs/motor-ride");
app.MapHub<FootActivityHub>("/hubs/foot-activity");

using (var scope = app.Services.CreateScope())
{
    var initializer = scope.ServiceProvider.GetRequiredService<IAppDbInitializer>();
    await initializer.InitializeAsync();
}

await app.RunAsync();
