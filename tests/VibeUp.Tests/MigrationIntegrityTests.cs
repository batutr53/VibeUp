namespace VibeUp.Tests;

public sealed class MigrationIntegrityTests
{
    [Fact]
    public void PendingMigrations_ExistWithDesignerMetadata()
    {
        var migrationsDir = Path.GetFullPath(Path.Combine(AppContext.BaseDirectory, "..", "..", "..", "..", "..", "src", "VibeUp.Persistence", "Migrations"));
        Assert.True(Directory.Exists(migrationsDir), $"Migrations directory not found: {migrationsDir}");

        Assert.True(File.Exists(Path.Combine(migrationsDir, "20260530012300_AddAdminAuditLogs.cs")));
        Assert.True(File.Exists(Path.Combine(migrationsDir, "20260530014500_AddEventParticipantCheckIn.cs")));
        Assert.True(File.Exists(Path.Combine(migrationsDir, "20260530012300_AddAdminAuditLogs.Designer.cs")));
        Assert.True(File.Exists(Path.Combine(migrationsDir, "20260530014500_AddEventParticipantCheckIn.Designer.cs")));

        var snapshot = File.ReadAllText(Path.Combine(migrationsDir, "VibeUpDbContextModelSnapshot.cs"));
        Assert.Contains("AdminAuditLog", snapshot);
        Assert.Contains("CheckedInAt", snapshot);
        Assert.Contains("AdminAuditLogs", snapshot);
    }
}
