namespace VibeUp.Contracts.Requests;

public sealed class MockSubscribeRequest
{
    public string PlanCode { get; set; } = string.Empty;
}

public sealed class MockClubSubscribeRequest
{
    public Guid ClubId { get; set; }
    public string PlanCode { get; set; } = string.Empty;
}

public sealed class MockPurchaseRequest
{
    public string PurchaseType { get; set; } = string.Empty;
    public string? TargetType { get; set; }
    public Guid? TargetId { get; set; }
    public string? PackageCode { get; set; }
}

public sealed class CreatePremiumCheckoutRequest
{
    public string PlanCode { get; set; } = string.Empty;
    public Guid? ClubId { get; set; }
    public string BillingPeriod { get; set; } = "Monthly";
}

public sealed class StartTrPosPremiumPaymentRequest
{
    public string PlanCode { get; set; } = string.Empty;
    public string BillingPeriod { get; set; } = "Monthly";
    public string CardHolder { get; set; } = string.Empty;
    public string CardNumber { get; set; } = string.Empty;
    public string ExpMonth { get; set; } = string.Empty;
    public string ExpYear { get; set; } = string.Empty;
    public string Cv2 { get; set; } = string.Empty;
    public int Installment { get; set; }
}

public sealed class CompletePremiumCheckoutRequest
{
    public string ProviderPaymentId { get; set; } = string.Empty;
}

public sealed class AdminAssignSubscriptionRequest
{
    public string PlanCode { get; set; } = string.Empty;
    public DateTime? StartsAt { get; set; }
    public DateTime? EndsAt { get; set; }
}

public sealed class AdminAssignClubSubscriptionRequest
{
    public string PlanCode { get; set; } = string.Empty;
    public DateTime? StartsAt { get; set; }
    public DateTime? EndsAt { get; set; }
}

public sealed class CreateFeatureOverrideRequest
{
    public string TargetType { get; set; } = string.Empty;
    public Guid TargetId { get; set; }
    public string FeatureCode { get; set; } = string.Empty;
    public bool? IsEnabled { get; set; }
    public int? LimitValue { get; set; }
    public string? LimitPeriod { get; set; }
    public DateTime? StartsAt { get; set; }
    public DateTime? EndsAt { get; set; }
    public string? Reason { get; set; }
}

public sealed class AiEventAssistantRequest
{
    public string Prompt { get; set; } = string.Empty;
    public string Mode { get; set; } = "description";
}

public sealed class BoostEventRequest
{
    public string PackageCode { get; set; } = "1d";
}
