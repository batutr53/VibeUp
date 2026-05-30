using Microsoft.EntityFrameworkCore;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class PremiumCheckoutFlowTests
{
    [Fact]
    public async Task CreateAndCompleteCheckout_AssignsSubscription()
    {
        var userId = Guid.NewGuid();
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var currentUser = new MutableTestCurrentUserService(userId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);
        var user = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        user.Id = userId;
        TestInfrastructure.SeedPlan(dbContext, "organizer_pro", 299m);
        await dbContext.SaveChangesAsync();

        var subscriptionService = new RecordingSubscriptionService();
        var premiumFacade = TestInfrastructure.CreatePremiumFacadeService(dbContext, currentUser, subscriptionService, utcNow);

        var checkout = await premiumFacade.CreateCheckoutAsync(new CreatePremiumCheckoutRequest
        {
            PlanCode = "organizer_pro",
            BillingPeriod = "Monthly"
        });

        Assert.Equal(PaymentProviderTransactionStatus.Pending.ToString(), checkout.Status);
        Assert.StartsWith("mock_", checkout.ProviderPaymentId, StringComparison.OrdinalIgnoreCase);

        var completed = await premiumFacade.CompleteCheckoutAsync(new CompletePremiumCheckoutRequest
        {
            ProviderPaymentId = checkout.ProviderPaymentId
        });

        Assert.Equal(PaymentProviderTransactionStatus.Succeeded.ToString(), completed.Status);
        Assert.Single(subscriptionService.AssignedUserPlans);
        Assert.Equal(userId, subscriptionService.AssignedUserPlans[0].UserId);
        Assert.Equal("organizer_pro", subscriptionService.AssignedUserPlans[0].PlanCode);

        var transaction = await dbContext.PaymentProviderTransactions.SingleAsync(x => x.ProviderTransactionId == checkout.ProviderPaymentId);
        Assert.Equal(PaymentProviderTransactionStatus.Succeeded, transaction.Status);
    }
}
