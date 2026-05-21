using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Design;

namespace VibeUp.Persistence;

public sealed class DesignTimeDbContextFactory : IDesignTimeDbContextFactory<VibeUpDbContext>
{
    public VibeUpDbContext CreateDbContext(string[] args)
    {
        var optionsBuilder = new DbContextOptionsBuilder<VibeUpDbContext>();
        optionsBuilder.UseNpgsql("Host=localhost;Port=5432;Database=vibeupdb;Username=postgres;Password=postgres");
        return new VibeUpDbContext(optionsBuilder.Options);
    }
}
