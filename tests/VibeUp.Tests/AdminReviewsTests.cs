using Microsoft.EntityFrameworkCore;
using VibeUp.Application.Services;
using VibeUp.Application.Validators;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class AdminReviewsTests
{
    [Fact]
    public async Task GetReviewsAsync_ReturnsVenueReviewWithRelatedNames()
    {
        var adminId = Guid.NewGuid();
        var reviewerId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(adminId, nameof(UserRole.Admin));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser);

        var reviewer = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        reviewer.Id = reviewerId;
        reviewer.FullName = "Reviewer User";

        var owner = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.VenueOwner));
        await dbContext.SaveChangesAsync();

        var venue = new Venue
        {
            Id = Guid.NewGuid(),
            OwnerUserId = owner.Id,
            Name = "Test Venue",
            Type = VenueType.FootballField,
            Description = "Test venue",
            City = "Istanbul",
            District = "Kadikoy",
            Address = "Address",
            Latitude = 41,
            Longitude = 29,
            PricePerHour = 1000,
            IsActive = true,
            ApprovalStatus = VenueApprovalStatus.Approved,
            CreatedAt = DateTime.UtcNow
        };
        dbContext.Venues.Add(venue);

        dbContext.Reviews.Add(new Review
        {
            Id = Guid.NewGuid(),
            ReviewerUserId = reviewerId,
            VenueId = venue.Id,
            Rating = 5,
            Comment = "Great venue",
            CreatedAt = DateTime.UtcNow
        });
        await dbContext.SaveChangesAsync();

        var adminService = CreateAdminService(dbContext, currentUser);
        var result = await adminService.GetReviewsAsync(1, 10);

        Assert.Equal(1, result.TotalCount);
        var item = Assert.Single(result.Items);
        Assert.Equal("Reviewer User", item.ReviewerName);
        Assert.Equal("Test Venue", item.VenueName);
        Assert.Equal("Great venue", item.Comment);
    }

    [Fact]
    public async Task GetPostCommentsForAdminAsync_ReturnsCommentsWithPostPreview()
    {
        var adminId = Guid.NewGuid();
        var authorId = Guid.NewGuid();
        var commenterId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(adminId, nameof(UserRole.Admin));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser);

        var author = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        author.Id = authorId;
        author.FullName = "Post Author";

        var commenter = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        commenter.Id = commenterId;
        commenter.FullName = "Commenter User";
        await dbContext.SaveChangesAsync();

        var post = new Post
        {
            Id = Guid.NewGuid(),
            AuthorUserId = authorId,
            Text = "Hello from the post",
            Visibility = SocialVisibility.Public,
            CreatedAt = DateTime.UtcNow
        };
        dbContext.Posts.Add(post);
        dbContext.PostComments.Add(new PostComment
        {
            Id = Guid.NewGuid(),
            PostId = post.Id,
            UserId = commenterId,
            Text = "Nice post!",
            CreatedAt = DateTime.UtcNow
        });
        await dbContext.SaveChangesAsync();

        var adminService = CreateAdminService(dbContext, currentUser);
        var result = await adminService.GetPostCommentsForAdminAsync(1, 10);

        Assert.Equal(1, result.TotalCount);
        var item = Assert.Single(result.Items);
        Assert.Equal("Commenter User", item.FullName);
        Assert.Equal("Nice post!", item.Text);
        Assert.Equal("Post Author", item.PostAuthorName);
        Assert.Contains("Hello from the post", item.PostTextPreview);
    }

    [Fact]
    public async Task ApproveVenueAsync_PromotesRegularOwnerToVenueOwner()
    {
        var adminId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(adminId, nameof(UserRole.Admin));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser);
        var admin = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.Admin));
        admin.Id = adminId;
        var owner = TestInfrastructure.SeedUser(dbContext);
        var venue = new Venue
        {
            Id = Guid.NewGuid(),
            OwnerUserId = owner.Id,
            Name = "Pending Arena",
            Type = VenueType.FootballField,
            Description = "Pending venue ownership verification.",
            City = "Istanbul",
            District = "Kadikoy",
            Address = "Test Address",
            Latitude = 41,
            Longitude = 29,
            PricePerHour = 1000,
            ApprovalStatus = VenueApprovalStatus.PendingReview,
            OwnershipProofUrl = "/uploads/venue-proofs/proof.pdf",
            OwnershipProofFileName = "proof.pdf"
        };
        dbContext.Venues.Add(venue);
        await dbContext.SaveChangesAsync();

        await CreateAdminService(dbContext, currentUser).ApproveVenueAsync(venue.Id);

        Assert.Equal(UserRole.VenueOwner, (await dbContext.Users.FindAsync(owner.Id))!.Role);
        Assert.Equal(VenueApprovalStatus.Approved, (await dbContext.Venues.FindAsync(venue.Id))!.ApprovalStatus);
    }

    private static AdminService CreateAdminService(VibeUp.Persistence.VibeUpDbContext dbContext, MutableTestCurrentUserService currentUser)
    {
        return new AdminService(
            TestInfrastructure.Repo<User>(dbContext),
            TestInfrastructure.Repo<Event>(dbContext),
            TestInfrastructure.Repo<Venue>(dbContext),
            TestInfrastructure.Repo<Reservation>(dbContext),
            TestInfrastructure.Repo<EventParticipant>(dbContext),
            TestInfrastructure.Repo<VenueSlot>(dbContext),
            TestInfrastructure.Repo<Notification>(dbContext),
            TestInfrastructure.Repo<Post>(dbContext),
            TestInfrastructure.Repo<PostComment>(dbContext),
            TestInfrastructure.Repo<ChatMessage>(dbContext),
            TestInfrastructure.Repo<Club>(dbContext),
            TestInfrastructure.Repo<Review>(dbContext),
            TestInfrastructure.Repo<AdminAuditLog>(dbContext),
            new UnitOfWork(dbContext),
            currentUser,
            new NoopNotificationSender(),
            new RejectVenueRequestValidator(),
            TestInfrastructure.CreateMotorRideService(dbContext, currentUser, DateTime.UtcNow),
            TestInfrastructure.CreateFootActivityService(dbContext, currentUser, DateTime.UtcNow));
    }

    private sealed class UnitOfWork(VibeUp.Persistence.VibeUpDbContext dbContext) : VibeUp.Application.Abstractions.IUnitOfWork
    {
        public Task<int> SaveChangesAsync(CancellationToken cancellationToken = default)
            => dbContext.SaveChangesAsync(cancellationToken);
    }
}
