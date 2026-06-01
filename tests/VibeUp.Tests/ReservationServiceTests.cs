using FluentValidation;
using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Abstractions;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Services;
using VibeUp.Application.Validators;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using VibeUp.Persistence;
using VibeUp.Persistence.Repositories;

namespace VibeUp.Tests;

public sealed class ReservationServiceTests
{
    [Fact]
    public async Task CreateAsync_WithUnapprovedVenue_RejectsReservation()
    {
        var fixture = await ReservationFixture.CreateAsync(VenueApprovalStatus.PendingReview);

        var exception = await Assert.ThrowsAsync<BusinessException>(() => fixture.Service.CreateAsync(new CreateReservationRequest
        {
            VenueId = fixture.Venue.Id,
            SlotId = fixture.Slot.Id
        }));

        Assert.Contains("Mekan bulunamadi", exception.Message);
    }

    [Fact]
    public async Task CreateAsync_WithEventOwnedByAnotherUser_RejectsReservation()
    {
        var fixture = await ReservationFixture.CreateAsync(VenueApprovalStatus.Approved, eventOrganizerId: Guid.NewGuid());

        await Assert.ThrowsAsync<ForbiddenException>(() => fixture.Service.CreateAsync(new CreateReservationRequest
        {
            VenueId = fixture.Venue.Id,
            SlotId = fixture.Slot.Id,
            EventId = fixture.Event.Id
        }));
    }

    [Fact]
    public async Task CreateAsync_WhenEventIsOutsideSlot_RejectsReservation()
    {
        var fixture = await ReservationFixture.CreateAsync(VenueApprovalStatus.Approved, eventStartsAfterSlot: true);

        var exception = await Assert.ThrowsAsync<BusinessException>(() => fixture.Service.CreateAsync(new CreateReservationRequest
        {
            VenueId = fixture.Venue.Id,
            SlotId = fixture.Slot.Id,
            EventId = fixture.Event.Id
        }));

        Assert.Contains("Etkinlik saati", exception.Message);
    }

    [Fact]
    public async Task CreateAsync_WithMatchingEventAndSlot_ReservesSlotAndReturnsEventId()
    {
        var fixture = await ReservationFixture.CreateAsync(VenueApprovalStatus.Approved);

        var response = await fixture.Service.CreateAsync(new CreateReservationRequest
        {
            VenueId = fixture.Venue.Id,
            SlotId = fixture.Slot.Id,
            EventId = fixture.Event.Id
        });

        var slot = await fixture.DbContext.VenueSlots.SingleAsync(x => x.Id == fixture.Slot.Id);
        var sportDetail = await fixture.DbContext.EventSportDetails.SingleAsync(x => x.EventId == fixture.Event.Id);

        Assert.Equal(fixture.Event.Id, response.EventId);
        Assert.False(slot.IsAvailable);
        Assert.True(slot.IsReserved);
        Assert.Equal(fixture.Venue.Id, sportDetail.VenueId);
    }

    private sealed class ReservationFixture
    {
        private ReservationFixture(
            VibeUpDbContext dbContext,
            ReservationService service,
            Venue venue,
            VenueSlot slot,
            Event evt)
        {
            DbContext = dbContext;
            Service = service;
            Venue = venue;
            Slot = slot;
            Event = evt;
        }

        public VibeUpDbContext DbContext { get; }
        public ReservationService Service { get; }
        public Venue Venue { get; }
        public VenueSlot Slot { get; }
        public Event Event { get; }

        public static async Task<ReservationFixture> CreateAsync(
            VenueApprovalStatus venueStatus,
            Guid? eventOrganizerId = null,
            bool eventStartsAfterSlot = false)
        {
            var userId = Guid.NewGuid();
            var now = new DateTime(2026, 6, 1, 9, 0, 0, DateTimeKind.Utc);
            var currentUser = new TestCurrentUserService(userId, nameof(UserRole.User));
            var dateTimeProvider = new TestDateTimeProvider(now);
            var dbContext = new VibeUpDbContext(
                new DbContextOptionsBuilder<VibeUpDbContext>()
                    .UseInMemoryDatabase(Guid.NewGuid().ToString("N"))
                    .Options,
                currentUser,
                dateTimeProvider);

            var owner = new User
            {
                Id = Guid.NewGuid(),
                FullName = "Venue Owner",
                Email = $"{Guid.NewGuid():N}@owner.test",
                Phone = "5000000000",
                PasswordHash = "hash",
                Role = UserRole.VenueOwner
            };
            var user = new User
            {
                Id = userId,
                FullName = "Organizer",
                Email = $"{Guid.NewGuid():N}@user.test",
                Phone = "5000000001",
                PasswordHash = "hash",
                Role = UserRole.User
            };
            var venue = new Venue
            {
                Id = Guid.NewGuid(),
                OwnerUserId = owner.Id,
                Name = "Arena Test",
                Type = VenueType.FootballField,
                Description = "Approved test venue for reservation checks.",
                City = "Istanbul",
                District = "Kadikoy",
                Address = "Test Address",
                Latitude = 41,
                Longitude = 29,
                PricePerHour = 1000,
                IsActive = venueStatus == VenueApprovalStatus.Approved,
                ApprovalStatus = venueStatus
            };
            var slot = new VenueSlot
            {
                Id = Guid.NewGuid(),
                VenueId = venue.Id,
                Venue = venue,
                StartTime = now.AddDays(1),
                EndTime = now.AddDays(1).AddHours(1),
                Price = 1000,
                IsAvailable = true,
                IsReserved = false
            };
            var evt = new Event
            {
                Id = Guid.NewGuid(),
                OrganizerUserId = eventOrganizerId ?? userId,
                CategoryId = Guid.NewGuid(),
                Title = "Test Match",
                Description = "Reservation-linked event",
                City = "Istanbul",
                District = "Kadikoy",
                LocationName = "Arena Test",
                StartDate = eventStartsAfterSlot ? slot.EndTime.AddMinutes(5) : slot.StartTime.AddMinutes(5),
                EndDate = eventStartsAfterSlot ? slot.EndTime.AddMinutes(55) : slot.EndTime.AddMinutes(-5),
                MaxParticipants = 10,
                CurrentParticipants = 1,
                PricePerPerson = 100,
                RequiresApproval = false,
                Level = EventLevel.Intermediate,
                Status = EventStatus.Published
            };
            var sportDetail = new EventSportDetail
            {
                Id = Guid.NewGuid(),
                EventId = evt.Id,
                Event = evt,
                MatchType = "7v7",
                MissingPlayerCount = 3,
                SkillLevel = "Intermediate"
            };
            evt.SportDetail = sportDetail;

            dbContext.Users.AddRange(owner, user);
            dbContext.Venues.Add(venue);
            dbContext.VenueSlots.Add(slot);
            dbContext.Events.Add(evt);
            dbContext.EventSportDetails.Add(sportDetail);
            await dbContext.SaveChangesAsync();

            var service = new ReservationService(
                new GenericRepository<Reservation>(dbContext),
                new GenericRepository<Event>(dbContext),
                new GenericRepository<Venue>(dbContext),
                new GenericRepository<VenueSlot>(dbContext),
                new GenericRepository<PaymentTransaction>(dbContext),
                new GenericRepository<ReservationHistory>(dbContext),
                new GenericRepository<Notification>(dbContext),
                dbContext,
                currentUser,
                dateTimeProvider,
                new NoopNotificationSender(),
                new CreateReservationRequestValidator());

            return new ReservationFixture(dbContext, service, venue, slot, evt);
        }
    }

    private sealed class TestCurrentUserService(Guid userId, string role) : ICurrentUserService
    {
        public Guid? UserId { get; } = userId;
        public string? Email => "test@vibeup.local";
        public string? Role { get; } = role;
        public bool IsAuthenticated => true;
    }

    private sealed class TestDateTimeProvider(DateTime utcNow) : IDateTimeProvider
    {
        public DateTime UtcNow { get; } = utcNow;
    }

    private sealed class NoopNotificationSender : INotificationSender
    {
        public Task SendAsync(
            Guid userId,
            string title,
            string body,
            string type,
            IDictionary<string, string>? data = null,
            CancellationToken cancellationToken = default)
            => Task.CompletedTask;
    }
}
