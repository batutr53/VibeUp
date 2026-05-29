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
        var fromEnv = Environment.GetEnvironmentVariable("ConnectionStrings__DefaultConnection");
        if (!string.IsNullOrWhiteSpace(fromEnv))
        {
            return fromEnv;
        }

        var apiRoot = Path.GetFullPath(Path.Combine(Directory.GetCurrentDirectory(), "..", "VibeUp.Api"));
        if (Directory.Exists(apiRoot))
        {
            var configuration = new ConfigurationBuilder()
                .SetBasePath(apiRoot)
                .AddJsonFile("appsettings.json", optional: true)
                .AddJsonFile("appsettings.Development.json", optional: true)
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
