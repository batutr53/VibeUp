using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using VibeUp.Domain.Entities;

namespace VibeUp.Persistence.Configurations;

public sealed class SubscriptionPlanConfiguration : IEntityTypeConfiguration<SubscriptionPlan>
{
    public void Configure(EntityTypeBuilder<SubscriptionPlan> builder)
    {
        builder.HasKey(x => x.Id);
        builder.HasIndex(x => x.Code).IsUnique();
        builder.Property(x => x.Code).HasMaxLength(64).IsRequired();
        builder.Property(x => x.Name).HasMaxLength(128).IsRequired();
        builder.Property(x => x.Currency).HasMaxLength(8).IsRequired();
    }
}

public sealed class PlanFeatureConfiguration : IEntityTypeConfiguration<PlanFeature>
{
    public void Configure(EntityTypeBuilder<PlanFeature> builder)
    {
        builder.HasKey(x => x.Id);
        builder.HasIndex(x => new { x.PlanId, x.FeatureCode }).IsUnique();
        builder.Property(x => x.FeatureCode).HasMaxLength(128).IsRequired();
        builder.HasOne(x => x.Plan).WithMany(x => x.Features).HasForeignKey(x => x.PlanId);
    }
}

public sealed class UserSubscriptionConfiguration : IEntityTypeConfiguration<UserSubscription>
{
    public void Configure(EntityTypeBuilder<UserSubscription> builder)
    {
        builder.HasKey(x => x.Id);
        builder.HasIndex(x => new { x.UserId, x.Status });
        builder.HasIndex(x => x.UserId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId);
        builder.HasOne(x => x.Plan).WithMany().HasForeignKey(x => x.PlanId);
    }
}

public sealed class ClubSubscriptionConfiguration : IEntityTypeConfiguration<ClubSubscription>
{
    public void Configure(EntityTypeBuilder<ClubSubscription> builder)
    {
        builder.HasKey(x => x.Id);
        builder.HasIndex(x => new { x.ClubId, x.Status });
        builder.HasOne(x => x.Club).WithMany().HasForeignKey(x => x.ClubId);
        builder.HasOne(x => x.Plan).WithMany().HasForeignKey(x => x.PlanId);
    }
}

public sealed class FeatureOverrideConfiguration : IEntityTypeConfiguration<FeatureOverride>
{
    public void Configure(EntityTypeBuilder<FeatureOverride> builder)
    {
        builder.HasKey(x => x.Id);
        builder.HasIndex(x => new { x.TargetType, x.TargetId, x.FeatureCode });
        builder.Property(x => x.FeatureCode).HasMaxLength(128).IsRequired();
    }
}

public sealed class UsageCounterConfiguration : IEntityTypeConfiguration<UsageCounter>
{
    public void Configure(EntityTypeBuilder<UsageCounter> builder)
    {
        builder.HasKey(x => x.Id);
        builder.HasIndex(x => new { x.UserId, x.ClubId, x.FeatureCode, x.Period, x.PeriodStart }).IsUnique();
        builder.Property(x => x.FeatureCode).HasMaxLength(128).IsRequired();
    }
}

public sealed class PremiumPurchaseConfiguration : IEntityTypeConfiguration<PremiumPurchase>
{
    public void Configure(EntityTypeBuilder<PremiumPurchase> builder)
    {
        builder.HasKey(x => x.Id);
        builder.HasIndex(x => new { x.UserId, x.Status });
        builder.HasIndex(x => new { x.TargetType, x.TargetId, x.Status });
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId);
    }
}

public sealed class PaymentProviderTransactionConfiguration : IEntityTypeConfiguration<PaymentProviderTransaction>
{
    public void Configure(EntityTypeBuilder<PaymentProviderTransaction> builder)
    {
        builder.HasKey(x => x.Id);
        builder.HasIndex(x => x.ProviderTransactionId);
    }
}
