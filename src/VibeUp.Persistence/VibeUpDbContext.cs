using VibeUp.Application.Abstractions;
using VibeUp.Domain.Common;
using VibeUp.Domain.Entities;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Persistence;

public sealed class VibeUpDbContext : DbContext, IUnitOfWork
{
    private readonly ICurrentUserService? _currentUserService;
    private readonly IDateTimeProvider? _dateTimeProvider;

    public VibeUpDbContext(
        DbContextOptions<VibeUpDbContext> options,
        ICurrentUserService? currentUserService = null,
        IDateTimeProvider? dateTimeProvider = null) : base(options)
    {
        _currentUserService = currentUserService;
        _dateTimeProvider = dateTimeProvider;
    }

    public DbSet<User> Users => Set<User>();
    public DbSet<RefreshToken> RefreshTokens => Set<RefreshToken>();
    public DbSet<UserVerificationCode> UserVerificationCodes => Set<UserVerificationCode>();
    public DbSet<Category> Categories => Set<Category>();
    public DbSet<Event> Events => Set<Event>();
    public DbSet<EventSportDetail> EventSportDetails => Set<EventSportDetail>();
    public DbSet<EventParticipant> EventParticipants => Set<EventParticipant>();
    public DbSet<EventWaitlistEntry> EventWaitlistEntries => Set<EventWaitlistEntry>();
    public DbSet<Team> Teams => Set<Team>();
    public DbSet<TeamMember> TeamMembers => Set<TeamMember>();
    public DbSet<TeamJoinRequest> TeamJoinRequests => Set<TeamJoinRequest>();
    public DbSet<Venue> Venues => Set<Venue>();
    public DbSet<VenueSlot> VenueSlots => Set<VenueSlot>();
    public DbSet<VenueFavorite> VenueFavorites => Set<VenueFavorite>();
    public DbSet<Reservation> Reservations => Set<Reservation>();
    public DbSet<ReservationHistory> ReservationHistories => Set<ReservationHistory>();
    public DbSet<PaymentTransaction> PaymentTransactions => Set<PaymentTransaction>();
    public DbSet<Review> Reviews => Set<Review>();
    public DbSet<Complaint> Complaints => Set<Complaint>();
    public DbSet<AdminAuditLog> AdminAuditLogs => Set<AdminAuditLog>();
    public DbSet<TrustScoreAdjustment> TrustScoreAdjustments => Set<TrustScoreAdjustment>();
    public DbSet<TrustScoreAppeal> TrustScoreAppeals => Set<TrustScoreAppeal>();
    public DbSet<Notification> Notifications => Set<Notification>();
    public DbSet<NotificationPreference> NotificationPreferences => Set<NotificationPreference>();
    public DbSet<NotificationTypeMute> NotificationTypeMutes => Set<NotificationTypeMute>();
    public DbSet<DeviceToken> DeviceTokens => Set<DeviceToken>();
    public DbSet<EventInvitation> EventInvitations => Set<EventInvitation>();
    public DbSet<ChatRoom> ChatRooms => Set<ChatRoom>();
    public DbSet<ChatMember> ChatMembers => Set<ChatMember>();
    public DbSet<ChatMessage> ChatMessages => Set<ChatMessage>();
    public DbSet<ChatVoiceSession> ChatVoiceSessions => Set<ChatVoiceSession>();
    public DbSet<ChatVoiceParticipant> ChatVoiceParticipants => Set<ChatVoiceParticipant>();
    public DbSet<UserFollow> UserFollows => Set<UserFollow>();
    public DbSet<UserBlock> UserBlocks => Set<UserBlock>();
    public DbSet<Post> Posts => Set<Post>();
    public DbSet<PostMedia> PostMedia => Set<PostMedia>();
    public DbSet<PostLike> PostLikes => Set<PostLike>();
    public DbSet<PostSave> PostSaves => Set<PostSave>();
    public DbSet<PostShare> PostShares => Set<PostShare>();
    public DbSet<PostComment> PostComments => Set<PostComment>();
    public DbSet<Story> Stories => Set<Story>();
    public DbSet<StoryView> StoryViews => Set<StoryView>();
    public DbSet<StoryReaction> StoryReactions => Set<StoryReaction>();
    public DbSet<StoryReply> StoryReplies => Set<StoryReply>();
    public DbSet<StoryCustomViewer> StoryCustomViewers => Set<StoryCustomViewer>();
    public DbSet<Club> Clubs => Set<Club>();
    public DbSet<ClubFollow> ClubFollows => Set<ClubFollow>();
    public DbSet<ClubFavorite> ClubFavorites => Set<ClubFavorite>();
    public DbSet<ClubMember> ClubMembers => Set<ClubMember>();
    public DbSet<ClubJoinRequest> ClubJoinRequests => Set<ClubJoinRequest>();
    public DbSet<ClubPoll> ClubPolls => Set<ClubPoll>();
    public DbSet<ClubPollOption> ClubPollOptions => Set<ClubPollOption>();
    public DbSet<ClubPollVote> ClubPollVotes => Set<ClubPollVote>();
    public DbSet<BadgeDefinition> BadgeDefinitions => Set<BadgeDefinition>();
    public DbSet<UserBadge> UserBadges => Set<UserBadge>();
    public DbSet<UserGamificationStats> UserGamificationStats => Set<UserGamificationStats>();
    public DbSet<UserXpTransaction> UserXpTransactions => Set<UserXpTransaction>();
    public DbSet<SubscriptionPlan> SubscriptionPlans => Set<SubscriptionPlan>();
    public DbSet<PlanFeature> PlanFeatures => Set<PlanFeature>();
    public DbSet<UserSubscription> UserSubscriptions => Set<UserSubscription>();
    public DbSet<ClubSubscription> ClubSubscriptions => Set<ClubSubscription>();
    public DbSet<FeatureOverride> FeatureOverrides => Set<FeatureOverride>();
    public DbSet<UsageCounter> UsageCounters => Set<UsageCounter>();
    public DbSet<PremiumPurchase> PremiumPurchases => Set<PremiumPurchase>();
    public DbSet<PaymentProviderTransaction> PaymentProviderTransactions => Set<PaymentProviderTransaction>();
    public DbSet<EventMotorRideDetail> EventMotorRideDetails => Set<EventMotorRideDetail>();
    public DbSet<EventMotorRideRestStop> EventMotorRideRestStops => Set<EventMotorRideRestStop>();
    public DbSet<EventMotorRideParticipantProfile> EventMotorRideParticipantProfiles => Set<EventMotorRideParticipantProfile>();
    public DbSet<EventMotorRideLocationPing> EventMotorRideLocationPings => Set<EventMotorRideLocationPing>();
    public DbSet<EventMotorRideGeofenceEvent> EventMotorRideGeofenceEvents => Set<EventMotorRideGeofenceEvent>();
    public DbSet<UserRideBond> UserRideBonds => Set<UserRideBond>();
    public DbSet<EventFootActivityDetail> EventFootActivityDetails => Set<EventFootActivityDetail>();
    public DbSet<EventFootActivityRestStop> EventFootActivityRestStops => Set<EventFootActivityRestStop>();
    public DbSet<EventFootActivityParticipantProfile> EventFootActivityParticipantProfiles => Set<EventFootActivityParticipantProfile>();
    public DbSet<EventFootActivityLocationPing> EventFootActivityLocationPings => Set<EventFootActivityLocationPing>();
    public DbSet<EventFootActivityGeofenceEvent> EventFootActivityGeofenceEvents => Set<EventFootActivityGeofenceEvent>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        modelBuilder.ApplyConfigurationsFromAssembly(typeof(VibeUpDbContext).Assembly);
        ApplySoftDeleteFilters(modelBuilder);
        base.OnModelCreating(modelBuilder);
    }

    public override Task<int> SaveChangesAsync(CancellationToken cancellationToken = default)
    {
        ApplyAuditFields();
        return base.SaveChangesAsync(cancellationToken);
    }

    private void ApplyAuditFields()
    {
        var utcNow = _dateTimeProvider?.UtcNow ?? DateTime.UtcNow;
        var currentUserId = _currentUserService?.UserId;

        foreach (var entry in ChangeTracker.Entries<AuditableEntity>())
        {
            if (entry.State == EntityState.Added)
            {
                entry.Entity.CreatedAt = utcNow;
                entry.Entity.CreatedByUserId ??= currentUserId;
                continue;
            }

            if (entry.State == EntityState.Modified)
            {
                entry.Entity.UpdatedAt = utcNow;
                entry.Entity.UpdatedByUserId = currentUserId;
                continue;
            }

            if (entry.State == EntityState.Deleted)
            {
                entry.State = EntityState.Modified;
                entry.Entity.IsDeleted = true;
                entry.Entity.DeletedAt = utcNow;
                entry.Entity.UpdatedAt = utcNow;
                entry.Entity.UpdatedByUserId = currentUserId;
            }
        }
    }

    private static void ApplySoftDeleteFilters(ModelBuilder modelBuilder)
    {
        modelBuilder.Entity<User>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<UserVerificationCode>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<Category>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<Event>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<EventSportDetail>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<EventParticipant>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<EventWaitlistEntry>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<Team>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<TeamMember>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<TeamJoinRequest>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<Venue>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<VenueSlot>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<VenueFavorite>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<Reservation>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<ReservationHistory>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<PaymentTransaction>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<Review>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<Complaint>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<TrustScoreAdjustment>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<TrustScoreAppeal>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<Notification>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<NotificationPreference>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<NotificationTypeMute>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<DeviceToken>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<EventInvitation>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<ChatRoom>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<ChatMember>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<UserFollow>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<UserBlock>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<Post>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<PostMedia>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<PostLike>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<PostSave>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<PostShare>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<PostComment>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<Story>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<StoryView>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<StoryReaction>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<StoryReply>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<StoryCustomViewer>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<Club>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<ClubFollow>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<ClubFavorite>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<ClubMember>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<ClubJoinRequest>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<ClubPoll>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<ClubPollOption>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<ClubPollVote>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<AdminAuditLog>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<BadgeDefinition>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<UserBadge>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<UserGamificationStats>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<EventMotorRideDetail>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<EventMotorRideRestStop>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<EventMotorRideParticipantProfile>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<EventFootActivityDetail>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<EventFootActivityRestStop>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<EventFootActivityParticipantProfile>().HasQueryFilter(x => !x.IsDeleted);
        modelBuilder.Entity<UserRideBond>().HasQueryFilter(x => !x.IsDeleted);
    }
}
