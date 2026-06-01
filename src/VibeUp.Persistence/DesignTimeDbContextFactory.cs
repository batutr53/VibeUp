using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Design;
using Microsoft.Extensions.Configuration;

namespace VibeUp.Persistence;

public sealed class DesignTimeDbContextFactory : IDesignTimeDbContextFactory<VibeUpDbContext>
{
    public VibeUpDbContext CreateDbContext(string[] args)
    {
        var optionsBuilder = new DbContextOptionsBuilder<VibeUpDbContext>();
        var connectionString = ResolveConnectionString();
        optionsBuilder.UseNpgsql(connectionString);
        return new VibeUpDbContext(optionsBuilder.Options);
    }

    private static string ResolveConnectionString()
    {
        var fromEnv = Environment.GetEnvironmentVariable("VIBEUP_CONNECTION_STRING")
            ?? Environment.GetEnvironmentVariable("ConnectionStrings__DefaultConnection");
        if (!string.IsNullOrWhiteSpace(fromEnv))
        {
            return fromEnv;
        }

        var currentDirectory = Directory.GetCurrentDirectory();
        var apiRoot = new[]
        {
            Path.Combine(currentDirectory, "src", "VibeUp.Api"),
            Path.Combine(currentDirectory, "..", "VibeUp.Api")
        }
        .Select(Path.GetFullPath)
        .FirstOrDefault(Directory.Exists);

        if (apiRoot is not null)
        {
            var configuration = new ConfigurationBuilder()
                .SetBasePath(apiRoot)
                .AddJsonFile("appsettings.json", optional: true)
                .AddJsonFile("appsettings.Development.json", optional: true)
                .AddJsonFile(Path.Combine("secrets", "development.local.json"), optional: true)
                .AddEnvironmentVariables()
                .Build();
            var fromConfig = configuration.GetConnectionString("DefaultConnection");
            if (!string.IsNullOrWhiteSpace(fromConfig))
            {
                return fromConfig;
            }
        }

        return "Host=localhost;Port=5432;Database=vibeup;Username=postgres;Password=postgres";
    }
}
