using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class SubscriptionPlan : AuditableEntity
{
    public string Code { get; set; } = string.Empty;
    public string Name { get; set; } = string.Empty;
    public string? Description { get; set; }
    public PlanType PlanType { get; set; }
    public decimal? PriceMonthly { get; set; }
    public decimal? PriceYearly { get; set; }
    public string Currency { get; set; } = "TRY";
    public bool IsActive { get; set; } = true;
    public bool IsPublic { get; set; }
    public int SortOrder { get; set; }

    public ICollection<PlanFeature> Features { get; set; } = new List<PlanFeature>();
}

public sealed class PlanFeature : AuditableEntity
{
    public Guid PlanId { get; set; }
    public string FeatureCode { get; set; } = string.Empty;
    public bool IsEnabled { get; set; }
    public int? LimitValue { get; set; }
    public LimitPeriod LimitPeriod { get; set; } = LimitPeriod.None;
    public string? MetadataJson { get; set; }

    public SubscriptionPlan Plan { get; set; } = null!;
}

public sealed class UserSubscription : AuditableEntity
{
    public Guid UserId { get; set; }
    public Guid PlanId { get; set; }
    public SubscriptionStatus Status { get; set; } = SubscriptionStatus.Active;
    public DateTime StartedAt { get; set; }
    public DateTime? EndsAt { get; set; }
    public DateTime? TrialEndsAt { get; set; }
    public DateTime? CancelledAt { get; set; }
    public PaymentProvider Provider { get; set; } = PaymentProvider.Manual;
    public string? ProviderSubscriptionId { get; set; }
    public string? ProviderCustomerId { get; set; }
    public bool AutoRenew { get; set; }
    public string? MetadataJson { get; set; }

    public User User { get; set; } = null!;
    public SubscriptionPlan Plan { get; set; } = null!;
}

public sealed class ClubSubscription : AuditableEntity
{
    public Guid ClubId { get; set; }
    public Guid PlanId { get; set; }
    public SubscriptionStatus Status { get; set; } = SubscriptionStatus.Active;
    public DateTime StartedAt { get; set; }
    public DateTime? EndsAt { get; set; }
    public DateTime? TrialEndsAt { get; set; }
    public DateTime? CancelledAt { get; set; }
    public PaymentProvider Provider { get; set; } = PaymentProvider.Manual;
    public string? ProviderSubscriptionId { get; set; }
    public bool AutoRenew { get; set; }
    public string? MetadataJson { get; set; }

    public Club Club { get; set; } = null!;
    public SubscriptionPlan Plan { get; set; } = null!;
}

public sealed class FeatureOverride : AuditableEntity
{
    public FeatureOverrideTargetType TargetType { get; set; }
    public Guid TargetId { get; set; }
    public string FeatureCode { get; set; } = string.Empty;
    public bool? IsEnabled { get; set; }
    public int? LimitValue { get; set; }
    public LimitPeriod? LimitPeriod { get; set; }
    public DateTime? StartsAt { get; set; }
    public DateTime? EndsAt { get; set; }
    public string? Reason { get; set; }
    public Guid? CreatedByUserId { get; set; }
}

public sealed class UsageCounter : AuditableEntity
{
    public Guid? UserId { get; set; }
    public Guid? ClubId { get; set; }
    public string FeatureCode { get; set; } = string.Empty;
    public UsagePeriod Period { get; set; }
    public DateTime PeriodStart { get; set; }
    public DateTime PeriodEnd { get; set; }
    public int UsedAmount { get; set; }
    public int? LimitValue { get; set; }
}

public sealed class PremiumPurchase : AuditableEntity
{
    public Guid UserId { get; set; }
    public PremiumPurchaseType PurchaseType { get; set; }
    public PremiumPurchaseTargetType? TargetType { get; set; }
    public Guid? TargetId { get; set; }
    public PremiumPurchaseStatus Status { get; set; } = PremiumPurchaseStatus.Pending;
    public decimal Amount { get; set; }
    public string Currency { get; set; } = "TRY";
    public PaymentProvider Provider { get; set; } = PaymentProvider.Mock;
    public string? ProviderPaymentId { get; set; }
    public DateTime? StartsAt { get; set; }
    public DateTime? EndsAt { get; set; }
    public string? MetadataJson { get; set; }

    public User User { get; set; } = null!;
}

public sealed class PaymentProviderTransaction : AuditableEntity
{
    public Guid? UserId { get; set; }
    public PaymentProvider Provider { get; set; }
    public PaymentTransactionType TransactionType { get; set; }
    public string? ProviderTransactionId { get; set; }
    public decimal Amount { get; set; }
    public string Currency { get; set; } = "TRY";
    public PaymentProviderTransactionStatus Status { get; set; }
    public string? RawRequestJson { get; set; }
    public string? RawResponseJson { get; set; }
}
