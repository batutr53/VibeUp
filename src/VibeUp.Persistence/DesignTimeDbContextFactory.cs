using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Design;

namespace VibeUp.Persistence;

public sealed class DesignTimeDbContextFactory : IDesignTimeDbContextFactory<VibeUpDbContext>
{
    public VibeUpDbContext CreateDbContext(string[] args)
    {
        var optionsBuilder = new DbContextOptionsBuilder<VibeUpDbContext>();
        optionsBuilder.UseNpgsql("Host=31.42.127.25;Port=5432;Database=postgres;Username=postgres;Password=postgres");
        return new VibeUpDbContext(optionsBuilder.Options);
    }
}
