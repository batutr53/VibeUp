namespace VibeUp.Contracts.Responses;

public sealed class PaywallPlanOptionResponse
{
    public string Code { get; set; } = string.Empty;
    public string Name { get; set; } = string.Empty;
    public decimal? PriceMonthly { get; set; }
    public decimal? PriceYearly { get; set; }
    public string Currency { get; set; } = "TRY";
}

public sealed class PaywallResponse
{
    public string FeatureCode { get; set; } = string.Empty;
    public string? RequiredPlan { get; set; }
    public string CurrentPlan { get; set; } = "free";
    public string Title { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string CtaText { get; set; } = string.Empty;
    public int? Used { get; set; }
    public int? Limit { get; set; }
    public string? Period { get; set; }
    public IReadOnlyCollection<PaywallPlanOptionResponse> Plans { get; set; } = Array.Empty<PaywallPlanOptionResponse>();
}

public sealed class PlanFeatureResponse
{
    public string FeatureCode { get; set; } = string.Empty;
    public bool IsEnabled { get; set; }
    public int? LimitValue { get; set; }
    public string LimitPeriod { get; set; } = "None";
}

public sealed class SubscriptionPlanResponse
{
    public string Code { get; set; } = string.Empty;
    public string Name { get; set; } = string.Empty;
    public string? Description { get; set; }
    public string PlanType { get; set; } = string.Empty;
    public decimal? PriceMonthly { get; set; }
    public decimal? PriceYearly { get; set; }
    public string Currency { get; set; } = "TRY";
    public bool IsPublic { get; set; }
    public IReadOnlyCollection<string> HighlightedFeatures { get; set; } = Array.Empty<string>();
    public IReadOnlyCollection<PlanFeatureResponse> Features { get; set; } = Array.Empty<PlanFeatureResponse>();
}

public sealed class CurrentSubscriptionResponse
{
    public string Code { get; set; } = string.Empty;
    public string Name { get; set; } = string.Empty;
    public string Status { get; set; } = string.Empty;
    public DateTime StartedAt { get; set; }
    public DateTime? EndsAt { get; set; }
}

public sealed class UsageCounterResponse
{
    public string FeatureCode { get; set; } = string.Empty;
    public int Used { get; set; }
    public int? Limit { get; set; }
    public string Period { get; set; } = string.Empty;
    public int? Remaining { get; set; }
}

public sealed class PremiumSummaryResponse
{
    public CurrentSubscriptionResponse CurrentPlan { get; set; } = new();
    public IReadOnlyCollection<SubscriptionPlanResponse> AvailablePlans { get; set; } = Array.Empty<SubscriptionPlanResponse>();
    public IReadOnlyCollection<UsageCounterResponse> Usage { get; set; } = Array.Empty<UsageCounterResponse>();
    public Dictionary<string, object?> Entitlements { get; set; } = new();
}

public sealed class PremiumCheckoutResponse
{
    public string Provider { get; set; } = string.Empty;
    public string ProviderPaymentId { get; set; } = string.Empty;
    public string CheckoutUrl { get; set; } = string.Empty;
    public decimal Amount { get; set; }
    public string Currency { get; set; } = "TRY";
    public string Status { get; set; } = string.Empty;
}

public sealed class TrPosPremiumPaymentSessionResponse
{
    public string OrderId { get; set; } = string.Empty;
    public string HtmlContent { get; set; } = string.Empty;
}

public sealed class CanUseFeatureResponse
{
    public string FeatureCode { get; set; } = string.Empty;
    public bool CanUse { get; set; }
    public string CurrentPlan { get; set; } = string.Empty;
    public string? RequiredPlan { get; set; }
    public string? Reason { get; set; }
}

public sealed class ClubPremiumSummaryResponse
{
    public Guid ClubId { get; set; }
    public CurrentSubscriptionResponse? CurrentPlan { get; set; }
    public IReadOnlyCollection<UsageCounterResponse> Usage { get; set; } = Array.Empty<UsageCounterResponse>();
    public Dictionary<string, object?> Entitlements { get; set; } = new();
}

public sealed class PremiumPurchaseResponse
{
    public Guid Id { get; set; }
    public string PurchaseType { get; set; } = string.Empty;
    public string Status { get; set; } = string.Empty;
    public decimal Amount { get; set; }
    public string Currency { get; set; } = "TRY";
    public DateTime? StartsAt { get; set; }
    public DateTime? EndsAt { get; set; }
}

public sealed class EventOrganizerPremiumCapabilitiesResponse
{
    public bool QrCheckIn { get; set; }
    public bool WaitlistManagement { get; set; }
    public bool AdvancedStats { get; set; }
    public bool ParticipantExport { get; set; }
    public bool NoShowAnalysis { get; set; }
    public bool BulkInvite { get; set; }
    public bool BulkAnnouncement { get; set; }
    public bool AiEventAssistant { get; set; }
    public bool EventBoost { get; set; }
    public int MaxParticipantsLimit { get; set; }
    public int MonthlyEventCreateLimit { get; set; }
    public int MonthlyEventCreateUsed { get; set; }
    public bool IsBoosted { get; set; }
    public DateTime? BoostEndsAt { get; set; }
    public string CurrentPlanCode { get; set; } = "free";
}
