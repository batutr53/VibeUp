using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Services;
using VibeUp.Application.Validators;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class VenueCheckInReviewTests
{
    [Fact]
    public async Task CheckInAsync_VerifiesEntryCodeAndWritesHistory()
    {
        var fixture = await CreateFixtureAsync();
        fixture.CurrentUser.SetUser(fixture.Owner.Id, nameof(UserRole.VenueOwner));
        var service = CreateOwnerService(fixture);

        await Assert.ThrowsAsync<BusinessException>(() => service.CheckInAsync(
            fixture.Reservation.Id,
            new CheckInVenueOwnerReservationRequest { EntryCode = "WRONG" }));

        await service.CheckInAsync(
            fixture.Reservation.Id,
            new CheckInVenueOwnerReservationRequest { EntryCode = fixture.Reservation.EntryCode.ToLowerInvariant() });

        var saved = await fixture.DbContext.Reservations.SingleAsync(x => x.Id == fixture.Reservation.Id);
        Assert.NotNull(saved.CheckedInAt);
        Assert.True(await fixture.DbContext.ReservationHistories.AnyAsync(x => x.ReservationId == saved.Id && x.OperationType == "CheckedIn"));
        Assert.Equal(80, (await fixture.DbContext.Users.SingleAsync(x => x.Id == fixture.Customer.Id)).TrustScore);
        Assert.Empty(fixture.DbContext.TrustScoreAdjustments);
    }

    [Fact]
    public async Task MarkNoShowAsync_DecreasesTrustScoreAndWritesAdjustment()
    {
        var fixture = await CreateFixtureAsync();
        fixture.CurrentUser.SetUser(fixture.Owner.Id, nameof(UserRole.VenueOwner));
        fixture.Reservation.StartTime = fixture.UtcNow.AddMinutes(-30);
        fixture.DbContext.Reservations.Update(fixture.Reservation);
        await fixture.DbContext.SaveChangesAsync();

        await CreateOwnerService(fixture).MarkNoShowAsync(fixture.Reservation.Id, new MarkVenueOwnerReservationNoShowRequest());

        Assert.Equal(72, (await fixture.DbContext.Users.SingleAsync(x => x.Id == fixture.Customer.Id)).TrustScore);
        var adjustment = await fixture.DbContext.TrustScoreAdjustments.SingleAsync();
        Assert.Equal(-8, adjustment.Delta);
        Assert.Equal(fixture.Reservation.Id, adjustment.SourceId);
    }

    [Fact]
    public async Task CreateReviewAsync_RequiresCompletedOwnedReservationAndRejectsDuplicate()
    {
        var fixture = await CreateFixtureAsync();
        fixture.CurrentUser.SetUser(fixture.Customer.Id, nameof(UserRole.User));
        var service = new ReviewService(
            TestInfrastructure.Repo<Review>(fixture.DbContext),
            TestInfrastructure.Repo<User>(fixture.DbContext),
            TestInfrastructure.Repo<Venue>(fixture.DbContext),
            TestInfrastructure.Repo<Reservation>(fixture.DbContext),
            fixture.DbContext,
            fixture.CurrentUser,
            new CreateReviewRequestValidator());
        var request = new CreateReviewRequest
        {
            VenueId = fixture.Venue.Id,
            ReservationId = fixture.Reservation.Id,
            Rating = 5,
            Comment = "Temiz, duzenli ve guzel bir saha."
        };

        await Assert.ThrowsAsync<BusinessException>(() => service.CreateAsync(request));

        fixture.Reservation.Status = ReservationStatus.Completed;
        fixture.DbContext.Reservations.Update(fixture.Reservation);
        await fixture.DbContext.SaveChangesAsync();
        await service.CreateAsync(request);

        await Assert.ThrowsAsync<BusinessException>(() => service.CreateAsync(request));
    }

    private static VenueOwnerService CreateOwnerService(Fixture fixture)
        => new(
            TestInfrastructure.Repo<Venue>(fixture.DbContext),
            TestInfrastructure.Repo<VenueSlot>(fixture.DbContext),
            TestInfrastructure.Repo<Reservation>(fixture.DbContext),
            TestInfrastructure.Repo<ReservationHistory>(fixture.DbContext),
            TestInfrastructure.Repo<PaymentTransaction>(fixture.DbContext),
            TestInfrastructure.Repo<Notification>(fixture.DbContext),
            TestInfrastructure.Repo<User>(fixture.DbContext),
            TestInfrastructure.Repo<TrustScoreAdjustment>(fixture.DbContext),
            fixture.CurrentUser,
            fixture.DbContext,
            new TestDateTimeProvider(fixture.UtcNow),
            new NoopNotificationSender(),
            new CreateVenueSlotRequestValidator());

    private static async Task<Fixture> CreateFixtureAsync()
    {
        var utcNow = new DateTime(2026, 6, 1, 12, 0, 0, DateTimeKind.Utc);
        var currentUser = new MutableTestCurrentUserService(Guid.NewGuid(), nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser, utcNow);
        var owner = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.VenueOwner));
        owner.FullName = "Venue Owner";
        var customer = TestInfrastructure.SeedUser(dbContext);
        customer.FullName = "Customer";
        var venue = new Venue
        {
            Id = Guid.NewGuid(),
            OwnerUserId = owner.Id,
            Name = "Check In Arena",
            Type = VenueType.FootballField,
            Description = "Reservation check in review test venue.",
            City = "Istanbul",
            District = "Kadikoy",
            Address = "Test address",
            Latitude = 41,
            Longitude = 29,
            PricePerHour = 1000,
            IsActive = true,
            ApprovalStatus = VenueApprovalStatus.Approved
        };
        var slot = new VenueSlot
        {
            Id = Guid.NewGuid(),
            VenueId = venue.Id,
            StartTime = utcNow.AddHours(1),
            EndTime = utcNow.AddHours(2),
            Price = 1000,
            IsReserved = true,
            IsAvailable = false
        };
        var reservation = new Reservation
        {
            Id = Guid.NewGuid(),
            VenueId = venue.Id,
            SlotId = slot.Id,
            UserId = customer.Id,
            StartTime = slot.StartTime,
            EndTime = slot.EndTime,
            TotalAmount = 1000,
            DepositAmount = 200,
            RemainingAmount = 800,
            Status = ReservationStatus.Confirmed,
            PaymentStatus = PaymentStatus.Paid,
            EntryCode = "ABC123"
        };
        dbContext.Venues.Add(venue);
        dbContext.VenueSlots.Add(slot);
        dbContext.Reservations.Add(reservation);
        await dbContext.SaveChangesAsync();
        return new Fixture(dbContext, currentUser, owner, customer, venue, reservation, utcNow);
    }

    private sealed record Fixture(
        VibeUp.Persistence.VibeUpDbContext DbContext,
        MutableTestCurrentUserService CurrentUser,
        User Owner,
        User Customer,
        Venue Venue,
        Reservation Reservation,
        DateTime UtcNow);
}
