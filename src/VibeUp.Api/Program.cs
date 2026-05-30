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

if (string.IsNullOrWhiteSpace(builder.Configuration["Jwt:Secret"]))
{
    builder.Configuration["Jwt:Secret"] = Environment.GetEnvironmentVariable("VIBEUP_JWT_SECRET") ?? "super-secret-key-change-this-in-production-123456";
}

var firebaseServiceAccountPath = Environment.GetEnvironmentVariable("VIBEUP_FIREBASE_SERVICE_ACCOUNT_JSON");
if (!string.IsNullOrWhiteSpace(firebaseServiceAccountPath))
{
    builder.Configuration["PushNotifications:ServiceAccountJsonPath"] = firebaseServiceAccountPath;
}

builder.Host.AddInfrastructureLogging(builder.Configuration);

builder.Services.AddApplication();
builder.Services.AddSingleton<IPremiumOptions>(new PremiumOptions { AllowMockPayments = builder.Environment.IsDevelopment() });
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

builder.Services.AddHealthChecks();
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

    var secretsDirectory = Path.Combine(builder.Environment.ContentRootPath, "secrets");
    if (Directory.Exists(secretsDirectory))
    {
        candidatePaths.AddRange(Directory.EnumerateFiles(secretsDirectory, "*.json"));
    }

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

using (var scope = app.Services.CreateScope())
{
    var initializer = scope.ServiceProvider.GetRequiredService<IAppDbInitializer>();
    await initializer.InitializeAsync();
}

await app.RunAsync();
