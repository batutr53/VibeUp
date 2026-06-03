using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Services;
using VibeUp.Application.Validators;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class VenueOwnershipFlowTests
{
    [Fact]
    public async Task CreateAsync_AlwaysStartsAsDraftWithoutOwnershipProof()
    {
        var fixture = await VenueFixture.CreateAsync();

        var response = await fixture.Service.CreateAsync(SampleCreateRequest());

        Assert.Equal(nameof(VenueApprovalStatus.Draft), response.ApprovalStatus);
        Assert.False(response.HasOwnershipProof);
        Assert.Null(response.OwnershipProofUrl);

        var venue = await fixture.DbContext.Venues.FindAsync(response.Id);
        Assert.NotNull(venue);
        Assert.Null(venue.OwnershipProofUrl);
        Assert.False(venue.IsActive);
    }

    [Fact]
    public async Task UploadOwnershipProofAsync_MovesDraftToPendingReview()
    {
        var fixture = await VenueFixture.CreateAsync();
        var created = await fixture.Service.CreateAsync(SampleCreateRequest());

        await using var stream = new MemoryStream("%PDF-1.4"u8.ToArray());
        var response = await fixture.Service.UploadOwnershipProofAsync(created.Id, stream, "proof.pdf", "application/pdf");

        Assert.Equal(nameof(VenueApprovalStatus.PendingReview), response.ApprovalStatus);
        Assert.True(response.HasOwnershipProof);
        Assert.Equal($"/api/venues/{created.Id}/ownership-proof", response.OwnershipProofUrl);
        Assert.False((await fixture.DbContext.Venues.FindAsync(created.Id))!.IsActive);
    }

    [Fact]
    public async Task GetByIdAsync_ForPublicViewer_HidesOwnershipVerificationMetadata()
    {
        var fixture = await VenueFixture.CreateAsync(VenueApprovalStatus.Approved, isActive: true, ownershipProofUrl: "/uploads/venue-proofs/proof.pdf");
        fixture.CurrentUser.SetUser(Guid.NewGuid(), nameof(UserRole.User));

        var response = await fixture.Service.GetByIdAsync(fixture.Venue!.Id);

        Assert.True(response.IsVerified);
        Assert.False(response.HasOwnershipProof);
        Assert.Null(response.OwnershipProofUrl);
        Assert.Null(response.OwnershipProofFileName);
        Assert.Null(response.VerificationNote);
        Assert.Null(response.SubmittedForReviewAt);
    }

    [Fact]
    public async Task GetOwnershipProofAsync_AllowsOwnerAndRejectsOtherUser()
    {
        var fixture = await VenueFixture.CreateAsync(VenueApprovalStatus.PendingReview, ownershipProofUrl: "/uploads/venue-proofs/proof.pdf");

        var proof = await fixture.Service.GetOwnershipProofAsync(fixture.Venue!.Id);
        Assert.Equal("/uploads/venue-proofs/proof.pdf", proof.StorageUrl);

        fixture.CurrentUser.SetUser(Guid.NewGuid(), nameof(UserRole.User));
        await Assert.ThrowsAsync<ForbiddenException>(() => fixture.Service.GetOwnershipProofAsync(fixture.Venue.Id));
    }

    [Fact]
    public async Task VenueOwnerDashboardAsync_AllowsRegularUserWithNoVenues()
    {
        var fixture = await VenueFixture.CreateAsync();

        var dashboard = await fixture.OwnerService.GetDashboardAsync();

        Assert.Equal(0, dashboard.VenueCount);
        Assert.Empty(dashboard.Venues);
    }

    [Fact]
    public async Task CreateSlotScheduleAsync_CreatesWorkingHourSlotsWithoutDuplicates()
    {
        var fixture = await VenueFixture.CreateAsync(VenueApprovalStatus.Approved, isActive: true);
        fixture.CurrentUser.SetUser(fixture.Venue!.OwnerUserId, nameof(UserRole.VenueOwner));
        var request = new CreateVenueSlotScheduleRequest
        {
            StartDate = new DateTime(2026, 6, 2),
            EndDate = new DateTime(2026, 6, 2),
            OpensAt = TimeSpan.FromHours(18),
            ClosesAt = TimeSpan.FromHours(21),
            SlotMinutes = 60,
            Price = 1000
        };

        var first = await fixture.OwnerService.CreateSlotScheduleAsync(fixture.Venue.Id, request);
        var second = await fixture.OwnerService.CreateSlotScheduleAsync(fixture.Venue.Id, request);

        Assert.Equal(3, first.Count);
        Assert.Equal(3, second.Count);
        Assert.Equal(3, fixture.DbContext.VenueSlots.Count());
    }

    [Fact]
    public async Task CreateSlotScheduleAsync_AppliesWeekendAndEveningMultipliers()
    {
        var fixture = await VenueFixture.CreateAsync(VenueApprovalStatus.Approved, isActive: true);
        fixture.CurrentUser.SetUser(fixture.Venue!.OwnerUserId, nameof(UserRole.VenueOwner));
        var slots = await fixture.OwnerService.CreateSlotScheduleAsync(fixture.Venue.Id, new CreateVenueSlotScheduleRequest
        {
            StartDate = new DateTime(2026, 6, 6),
            EndDate = new DateTime(2026, 6, 6),
            OpensAt = TimeSpan.FromHours(17),
            ClosesAt = TimeSpan.FromHours(19),
            SlotMinutes = 60,
            Price = 1000,
            WeekendMultiplier = 1.10m,
            EveningMultiplier = 1.25m,
            EveningStartsAt = TimeSpan.FromHours(18)
        });

        var orderedSlots = slots.OrderBy(x => x.StartTime).ToList();
        Assert.Equal(1100, orderedSlots[0].Price);
        Assert.Equal(1375, orderedSlots[1].Price);
    }

    [Fact]
    public async Task CopySlotScheduleAsync_CopiesAvailableSlotsToNextWeekWithoutDuplicates()
    {
        var fixture = await VenueFixture.CreateAsync(VenueApprovalStatus.Approved, isActive: true);
        fixture.CurrentUser.SetUser(fixture.Venue!.OwnerUserId, nameof(UserRole.VenueOwner));
        await fixture.OwnerService.CreateSlotScheduleAsync(fixture.Venue.Id, new CreateVenueSlotScheduleRequest
        {
            StartDate = new DateTime(2026, 6, 2),
            EndDate = new DateTime(2026, 6, 2),
            OpensAt = TimeSpan.FromHours(18),
            ClosesAt = TimeSpan.FromHours(21),
            SlotMinutes = 60,
            Price = 1000
        });

        var request = new CopyVenueSlotScheduleRequest { SourceWeekStart = new DateTime(2026, 6, 1), TargetWeekStart = new DateTime(2026, 6, 8) };
        var first = await fixture.OwnerService.CopySlotScheduleAsync(fixture.Venue.Id, request);
        var second = await fixture.OwnerService.CopySlotScheduleAsync(fixture.Venue.Id, request);

        Assert.Equal(3, first.Count);
        Assert.Empty(second);
        Assert.Equal(6, fixture.DbContext.VenueSlots.Count());
        Assert.All(first, slot => Assert.Equal(DayOfWeek.Tuesday, slot.StartTime.DayOfWeek));
    }

    private static CreateVenueRequest SampleCreateRequest() => new()
    {
        Name = "Test Arena",
        Type = nameof(VenueType.FootballField),
        Description = "Ownership verification test venue description.",
        City = "Istanbul",
        District = "Kadikoy",
        Address = "Test Sokak No 1",
        Latitude = 41,
        Longitude = 29,
        PricePerHour = 1000
    };

    private sealed class VenueFixture
    {
        private VenueFixture(
            VibeUp.Persistence.VibeUpDbContext dbContext,
            MutableTestCurrentUserService currentUser,
            VenueService service,
            VenueOwnerService ownerService,
            Venue? venue)
        {
            DbContext = dbContext;
            CurrentUser = currentUser;
            Service = service;
            OwnerService = ownerService;
            Venue = venue;
        }

        public VibeUp.Persistence.VibeUpDbContext DbContext { get; }
        public MutableTestCurrentUserService CurrentUser { get; }
        public VenueService Service { get; }
        public VenueOwnerService OwnerService { get; }
        public Venue? Venue { get; }

        public static async Task<VenueFixture> CreateAsync(
            VenueApprovalStatus? approvalStatus = null,
            bool isActive = false,
            string? ownershipProofUrl = null)
        {
            var ownerId = Guid.NewGuid();
            var currentUser = new MutableTestCurrentUserService(ownerId, nameof(UserRole.User));
            var dbContext = TestInfrastructure.CreateDbContext(currentUser);
            var owner = TestInfrastructure.SeedUser(dbContext);
            owner.Id = ownerId;

            Venue? venue = null;
            if (approvalStatus.HasValue)
            {
                venue = new Venue
                {
                    Id = Guid.NewGuid(),
                    OwnerUserId = ownerId,
                    Name = "Existing Arena",
                    Type = VenueType.FootballField,
                    Description = "Existing venue for verification tests.",
                    City = "Istanbul",
                    District = "Kadikoy",
                    Address = "Test Sokak No 2",
                    Latitude = 41,
                    Longitude = 29,
                    PricePerHour = 1000,
                    ApprovalStatus = approvalStatus.Value,
                    OwnershipProofUrl = ownershipProofUrl,
                    OwnershipProofFileName = ownershipProofUrl is null ? null : "proof.pdf",
                    VerificationNote = ownershipProofUrl is null ? null : "internal note",
                    SubmittedForReviewAt = ownershipProofUrl is null ? null : DateTime.UtcNow,
                    IsActive = isActive
                };
                dbContext.Venues.Add(venue);
            }

            await dbContext.SaveChangesAsync();
            var service = new VenueService(
                TestInfrastructure.Repo<Venue>(dbContext),
                TestInfrastructure.Repo<VenueSlot>(dbContext),
                TestInfrastructure.Repo<VenueFavorite>(dbContext),
                dbContext,
                currentUser,
                new NoopFileStorageService(),
                new CreateVenueRequestValidator(),
                new CreateVenueSlotRequestValidator());
            var ownerService = new VenueOwnerService(
                TestInfrastructure.Repo<Venue>(dbContext),
                TestInfrastructure.Repo<VenueSlot>(dbContext),
                TestInfrastructure.Repo<Reservation>(dbContext),
                TestInfrastructure.Repo<ReservationHistory>(dbContext),
                TestInfrastructure.Repo<PaymentTransaction>(dbContext),
                TestInfrastructure.Repo<Notification>(dbContext),
                TestInfrastructure.Repo<User>(dbContext),
                TestInfrastructure.Repo<TrustScoreAdjustment>(dbContext),
                currentUser,
                dbContext,
                new TestDateTimeProvider(DateTime.UtcNow),
                new NoopNotificationSender(),
                new CreateVenueSlotRequestValidator());

            return new VenueFixture(dbContext, currentUser, service, ownerService, venue);
        }
    }
}
