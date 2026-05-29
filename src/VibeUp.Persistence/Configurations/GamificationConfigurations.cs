using VibeUp.Domain.Entities;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace VibeUp.Persistence.Configurations;

public sealed class BadgeDefinitionConfiguration : IEntityTypeConfiguration<BadgeDefinition>
{
    public void Configure(EntityTypeBuilder<BadgeDefinition> builder)
    {
        builder.HasIndex(x => x.Code).IsUnique();
        builder.Property(x => x.Code).HasMaxLength(80).IsRequired();
        builder.Property(x => x.Name).HasMaxLength(120).IsRequired();
        builder.Property(x => x.Description).HasMaxLength(500).IsRequired();
        builder.Property(x => x.IconUrl).HasMaxLength(500);
        builder.Property(x => x.Color).HasMaxLength(32);
        builder.Property(x => x.RequirementKey).HasMaxLength(120);
        builder.HasIndex(x => new { x.Category, x.SortOrder });
    }
}

public sealed class UserBadgeConfiguration : IEntityTypeConfiguration<UserBadge>
{
    public void Configure(EntityTypeBuilder<UserBadge> builder)
    {
        builder.HasIndex(x => new { x.UserId, x.BadgeDefinitionId }).IsUnique();
        builder.HasIndex(x => new { x.UserId, x.IsSeen, x.EarnedAt });
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Cascade);
        builder.HasOne(x => x.BadgeDefinition).WithMany().HasForeignKey(x => x.BadgeDefinitionId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class UserGamificationStatsConfiguration : IEntityTypeConfiguration<UserGamificationStats>
{
    public void Configure(EntityTypeBuilder<UserGamificationStats> builder)
    {
        builder.HasIndex(x => x.UserId).IsUnique();
        builder.Property(x => x.LevelName).HasMaxLength(80).IsRequired();
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Cascade);
    }
}

public sealed class UserXpTransactionConfiguration : IEntityTypeConfiguration<UserXpTransaction>
{
    public void Configure(EntityTypeBuilder<UserXpTransaction> builder)
    {
        builder.HasIndex(x => new { x.UserId, x.SourceType, x.SourceId, x.Reason }).IsUnique();
        builder.HasIndex(x => new { x.UserId, x.CreatedAt });
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Cascade);
    }
}
