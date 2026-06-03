using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Application.Abstractions;

public interface IPremiumOptions
{
    bool AllowMockPayments { get; }
    bool TestPremiumAccessEnabled { get; }
}

public interface IPlanService
{
    Task<IReadOnlyCollection<SubscriptionPlanResponse>> GetPlansAsync(CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<SubscriptionPlanResponse>> GetPublicPlansAsync(CancellationToken cancellationToken = default);
    Task<SubscriptionPlanResponse> GetPlanByCodeAsync(string planCode, CancellationToken cancellationToken = default);
    Task SeedDefaultPlansAsync(CancellationToken cancellationToken = default);
}

public interface ISubscriptionService
{
    Task<UserSubscription?> GetActiveUserSubscriptionAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<ClubSubscription?> GetActiveClubSubscriptionAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<CurrentSubscriptionResponse> GetUserSubscriptionSummaryAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<CurrentSubscriptionResponse?> GetClubSubscriptionSummaryAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task AssignManualSubscriptionAsync(Guid userId, string planCode, DateTime? startsAt, DateTime? endsAt, CancellationToken cancellationToken = default);
    Task AssignManualClubSubscriptionAsync(Guid clubId, string planCode, DateTime? startsAt, DateTime? endsAt, CancellationToken cancellationToken = default);
    Task CancelSubscriptionAsync(Guid userId, CancellationToken cancellationToken = default);
    Task CancelClubSubscriptionAsync(Guid clubId, CancellationToken cancellationToken = default);
    bool IsSubscriptionActive(UserSubscription subscription);
    bool IsSubscriptionActive(ClubSubscription subscription);
}

public interface IUsageLimitService
{
    Task<UsageCounterResponse> GetCurrentUsageAsync(Guid userId, string featureCode, int? limit = null, Guid? clubId = null, CancellationToken cancellationToken = default);
    Task<bool> CanConsumeAsync(Guid userId, string featureCode, int amount, int? limit = null, Guid? clubId = null, CancellationToken cancellationToken = default);
    Task IncrementUsageAsync(Guid userId, string featureCode, int amount, int? limit = null, Guid? clubId = null, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<UsageCounterResponse>> GetUsageSummaryAsync(Guid userId, CancellationToken cancellationToken = default);
    (DateTime PeriodStart, DateTime PeriodEnd) GetPeriodRange(UsagePeriod period, DateTime utcNow);
}

public interface IEntitlementService
{
    Task<bool> CanUseFeatureAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default);
    Task<bool> CanUseClubFeatureAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default);
    Task<int?> GetFeatureLimitAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default);
    Task<int?> GetClubFeatureLimitAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default);
    Task<Dictionary<string, object?>> GetEffectiveEntitlementsAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<Dictionary<string, object?>> GetEffectiveClubEntitlementsAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<bool> HasActivePlanAsync(Guid userId, string planCode, CancellationToken cancellationToken = default);
    Task<bool> HasActiveClubPlanAsync(Guid clubId, string planCode, CancellationToken cancellationToken = default);
    Task EnsureCanUseFeatureAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default);
    Task EnsureCanUseClubFeatureAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default);
    Task EnsureUsageAvailableAsync(Guid userId, string featureCode, int amount, Guid? clubId = null, CancellationToken cancellationToken = default);
    Task ConsumeUsageAsync(Guid userId, string featureCode, int amount, Guid? clubId = null, CancellationToken cancellationToken = default);
    Task<PaywallResponse> GetPaywallInfoAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default);
    Task<string> GetCurrentPlanCodeAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<string> GetCurrentClubPlanCodeAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<bool> CanCreateMapRouteEventAsync(Guid userId, CancellationToken cancellationToken = default);
    Task EnsureCanCreateMapRouteEventAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<RouteEventAccessResponse> GetRouteEventAccessAsync(Guid userId, CancellationToken cancellationToken = default);
}

public interface IPremiumPurchaseService
{
    Task<PremiumPurchaseResponse> CreatePurchaseAsync(Guid userId, PremiumPurchaseType purchaseType, PremiumPurchaseTargetType? targetType, Guid? targetId, decimal amount, CancellationToken cancellationToken = default);
    Task<PremiumPurchaseResponse> CompleteMockPurchaseAsync(Guid purchaseId, CancellationToken cancellationToken = default);
    Task ActivatePurchaseAsync(Guid purchaseId, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<PremiumPurchaseResponse>> GetUserPurchasesAsync(Guid userId, CancellationToken cancellationToken = default);
    Task<bool> IsTargetBoostedAsync(PremiumPurchaseTargetType targetType, Guid targetId, CancellationToken cancellationToken = default);
    Task ExpireOldPurchasesAsync(CancellationToken cancellationToken = default);
}

public interface IEventBoostService
{
    Task<PremiumPurchaseResponse> BoostEventAsync(Guid userId, Guid eventId, string packageCode, CancellationToken cancellationToken = default);
    Task<bool> IsEventBoostedAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<DateTime?> GetEventBoostEndsAtAsync(Guid eventId, CancellationToken cancellationToken = default);
}

public interface IPremiumNotificationService
{
    Task NotifySubscriptionActivatedAsync(Guid userId, string planName, CancellationToken cancellationToken = default);
    Task NotifySubscriptionCancelledAsync(Guid userId, string planName, CancellationToken cancellationToken = default);
    Task NotifyUsageLimitWarningAsync(Guid userId, string featureCode, int used, int limit, CancellationToken cancellationToken = default);
    Task NotifyUsageLimitExceededAsync(Guid userId, string featureCode, int used, int limit, CancellationToken cancellationToken = default);
    Task NotifyEventBoostActivatedAsync(Guid userId, Guid eventId, DateTime? endsAt, CancellationToken cancellationToken = default);
    Task NotifyExpiringBoostsAsync(CancellationToken cancellationToken = default);
}

public interface IPaymentProvider
{
    Task<string> CreateCheckoutSessionAsync(Guid userId, string description, decimal amount, string currency, IDictionary<string, string> metadata, CancellationToken cancellationToken = default);
    Task<bool> VerifyPaymentAsync(string providerPaymentId, CancellationToken cancellationToken = default);
}

public interface IPremiumFacadeService
{
    Task<PremiumSummaryResponse> GetMyPremiumSummaryAsync(CancellationToken cancellationToken = default);
    Task<ClubPremiumSummaryResponse> GetClubPremiumSummaryAsync(Guid clubId, CancellationToken cancellationToken = default);
    Task<PremiumCheckoutResponse> CreateCheckoutAsync(CreatePremiumCheckoutRequest request, CancellationToken cancellationToken = default);
    Task<PremiumCheckoutResponse> CompleteCheckoutAsync(CompletePremiumCheckoutRequest request, CancellationToken cancellationToken = default);
    Task<TrPosPremiumPaymentSessionResponse> StartTrPosPaymentAsync(StartTrPosPremiumPaymentRequest request, string returnUrl, string userIp, CancellationToken cancellationToken = default);
    Task<bool> CompleteTrPosPaymentAsync(IReadOnlyDictionary<string, string> values, CancellationToken cancellationToken = default);
    Task MockSubscribeAsync(string planCode, CancellationToken cancellationToken = default);
    Task MockClubSubscribeAsync(Guid clubId, string planCode, CancellationToken cancellationToken = default);
    Task<PremiumPurchaseResponse> MockPurchaseAsync(MockPurchaseRequest request, CancellationToken cancellationToken = default);
}

public interface IAdminPremiumService
{
    Task AssignUserSubscriptionAsync(Guid userId, AdminAssignSubscriptionRequest request, CancellationToken cancellationToken = default);
    Task AssignClubSubscriptionAsync(Guid clubId, AdminAssignClubSubscriptionRequest request, CancellationToken cancellationToken = default);
    Task CreateFeatureOverrideAsync(CreateFeatureOverrideRequest request, CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<CurrentSubscriptionResponse>> GetActiveSubscriptionsAsync(CancellationToken cancellationToken = default);
    Task<IReadOnlyCollection<PremiumPurchaseResponse>> GetPurchasesAsync(int page, int pageSize, CancellationToken cancellationToken = default);
}

public interface IEventOrganizerPremiumService
{
    Task<EventOrganizerPremiumCapabilitiesResponse> GetCapabilitiesAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<object> GetAdvancedStatsAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<string> ExportParticipantsAsync(Guid eventId, CancellationToken cancellationToken = default);
    Task<string> GenerateAiContentAsync(Guid eventId, AiEventAssistantRequest request, CancellationToken cancellationToken = default);
    Task<object> PerformQrCheckInAsync(Guid eventId, Guid participantUserId, CancellationToken cancellationToken = default);
}
