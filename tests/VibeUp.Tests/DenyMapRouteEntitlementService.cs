using VibeUp.Application.Abstractions;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Responses;

namespace VibeUp.Tests;

internal sealed class DenyMapRouteEntitlementService : IEntitlementService
{
    private readonly AllowAllEntitlementService _inner = new();

    public Task<bool> CanUseFeatureAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default)
        => _inner.CanUseFeatureAsync(userId, featureCode, cancellationToken);

    public Task<bool> CanUseClubFeatureAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default)
        => _inner.CanUseClubFeatureAsync(clubId, featureCode, cancellationToken);

    public Task<int?> GetFeatureLimitAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default)
        => _inner.GetFeatureLimitAsync(userId, featureCode, cancellationToken);

    public Task<int?> GetClubFeatureLimitAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default)
        => _inner.GetClubFeatureLimitAsync(clubId, featureCode, cancellationToken);

    public Task<Dictionary<string, object?>> GetEffectiveEntitlementsAsync(Guid userId, CancellationToken cancellationToken = default)
        => _inner.GetEffectiveEntitlementsAsync(userId, cancellationToken);

    public Task<Dictionary<string, object?>> GetEffectiveClubEntitlementsAsync(Guid clubId, CancellationToken cancellationToken = default)
        => _inner.GetEffectiveClubEntitlementsAsync(clubId, cancellationToken);

    public Task<bool> HasActivePlanAsync(Guid userId, string planCode, CancellationToken cancellationToken = default)
        => _inner.HasActivePlanAsync(userId, planCode, cancellationToken);

    public Task<bool> HasActiveClubPlanAsync(Guid clubId, string planCode, CancellationToken cancellationToken = default)
        => _inner.HasActiveClubPlanAsync(clubId, planCode, cancellationToken);

    public Task EnsureCanUseFeatureAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default)
        => _inner.EnsureCanUseFeatureAsync(userId, featureCode, cancellationToken);

    public Task EnsureCanUseClubFeatureAsync(Guid clubId, string featureCode, CancellationToken cancellationToken = default)
        => _inner.EnsureCanUseClubFeatureAsync(clubId, featureCode, cancellationToken);

    public Task EnsureUsageAvailableAsync(Guid userId, string featureCode, int amount, Guid? clubId = null, CancellationToken cancellationToken = default)
        => _inner.EnsureUsageAvailableAsync(userId, featureCode, amount, clubId, cancellationToken);

    public Task ConsumeUsageAsync(Guid userId, string featureCode, int amount, Guid? clubId = null, CancellationToken cancellationToken = default)
        => _inner.ConsumeUsageAsync(userId, featureCode, amount, clubId, cancellationToken);

    public Task<PaywallResponse> GetPaywallInfoAsync(Guid userId, string featureCode, CancellationToken cancellationToken = default)
        => _inner.GetPaywallInfoAsync(userId, featureCode, cancellationToken);

    public Task<string> GetCurrentPlanCodeAsync(Guid userId, CancellationToken cancellationToken = default)
        => _inner.GetCurrentPlanCodeAsync(userId, cancellationToken);

    public Task<string> GetCurrentClubPlanCodeAsync(Guid clubId, CancellationToken cancellationToken = default)
        => _inner.GetCurrentClubPlanCodeAsync(clubId, cancellationToken);

    public Task<bool> CanCreateMapRouteEventAsync(Guid userId, CancellationToken cancellationToken = default)
        => Task.FromResult(false);

    public Task EnsureCanCreateMapRouteEventAsync(Guid userId, CancellationToken cancellationToken = default)
        => throw new PremiumException("FEATURE_REQUIRES_PREMIUM", "Harita ve rota premium'da", new PaywallResponse
        {
            FeatureCode = "event.map_route",
            Title = "Harita ve rota premium'da"
        });

    public Task<RouteEventAccessResponse> GetRouteEventAccessAsync(Guid userId, CancellationToken cancellationToken = default)
        => Task.FromResult(new RouteEventAccessResponse
        {
            CanCreateMapRoute = false,
            AccessSource = "none"
        });
}
