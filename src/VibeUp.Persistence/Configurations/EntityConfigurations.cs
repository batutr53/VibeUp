using VibeUp.Domain.Entities;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace VibeUp.Persistence.Configurations;

public sealed class UserConfiguration : IEntityTypeConfiguration<User>
{
    public void Configure(EntityTypeBuilder<User> builder)
    {
        builder.HasIndex(x => x.Email).IsUnique();
        builder.HasIndex(x => x.Phone).IsUnique();
        builder.HasIndex(x => x.Username).IsUnique();
        builder.Property(x => x.FullName).HasMaxLength(150).IsRequired();
        builder.Property(x => x.FirstName).HasMaxLength(80);
        builder.Property(x => x.LastName).HasMaxLength(80);
        builder.Property(x => x.Username).HasMaxLength(30);
        builder.Property(x => x.Email).HasMaxLength(200);
        builder.Property(x => x.Phone).HasMaxLength(20);
        builder.Property(x => x.PasswordHash).IsRequired();
        builder.Property(x => x.AvatarUrl).HasMaxLength(500);
        builder.Property(x => x.CoverImageUrl).HasMaxLength(500);
        builder.Property(x => x.Bio).HasMaxLength(500);
        builder.Property(x => x.City).HasMaxLength(100);
        builder.Property(x => x.District).HasMaxLength(100);
        builder.Property(x => x.Gender).HasMaxLength(40);
        builder.Property(x => x.Interests).HasMaxLength(1000);
        builder.Property(x => x.ActivityPreferences).HasMaxLength(1000);
        builder.Property(x => x.PurposePreferences).HasMaxLength(1000);
        builder.Property(x => x.SocialLinks).HasMaxLength(1000);
    }
}

public sealed class UserVerificationCodeConfiguration : IEntityTypeConfiguration<UserVerificationCode>
{
    public void Configure(EntityTypeBuilder<UserVerificationCode> builder)
    {
        builder.HasIndex(x => new { x.UserId, x.Channel, x.ConsumedAt });
        builder.Property(x => x.Channel).HasMaxLength(20).IsRequired();
        builder.Property(x => x.Target).HasMaxLength(200).IsRequired();
        builder.Property(x => x.CodeHash).HasMaxLength(128).IsRequired();
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Cascade);
    }
}

public sealed class RefreshTokenConfiguration : IEntityTypeConfiguration<RefreshToken>
{
    public void Configure(EntityTypeBuilder<RefreshToken> builder)
    {
        builder.HasIndex(x => x.Token).IsUnique();
        builder.Property(x => x.Token).HasMaxLength(300).IsRequired();
        builder.HasOne(x => x.User).WithMany(x => x.RefreshTokens).HasForeignKey(x => x.UserId);
    }
}

public sealed class CategoryConfiguration : IEntityTypeConfiguration<Category>
{
    public void Configure(EntityTypeBuilder<Category> builder)
    {
        builder.HasIndex(x => x.Slug).IsUnique();
        builder.Property(x => x.Name).HasMaxLength(100).IsRequired();
        builder.Property(x => x.Slug).HasMaxLength(100).IsRequired();
        builder.Property(x => x.IconName).HasMaxLength(100).IsRequired();
    }
}

public sealed class EventConfiguration : IEntityTypeConfiguration<Event>
{
    public void Configure(EntityTypeBuilder<Event> builder)
    {
        builder.Property(x => x.Title).HasMaxLength(200).IsRequired();
        builder.Property(x => x.City).HasMaxLength(100).IsRequired();
        builder.Property(x => x.District).HasMaxLength(100).IsRequired();
        builder.Property(x => x.LocationName).HasMaxLength(200).IsRequired();
        builder.Property(x => x.CoverImageUrl).HasMaxLength(500);
        builder.Property(x => x.PricePerPerson).HasPrecision(18, 2);
        builder.Property(x => x.Latitude).HasPrecision(10, 6);
        builder.Property(x => x.Longitude).HasPrecision(10, 6);
        builder.HasOne(x => x.OrganizerUser).WithMany().HasForeignKey(x => x.OrganizerUserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.Category).WithMany().HasForeignKey(x => x.CategoryId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.Club).WithMany().HasForeignKey(x => x.ClubId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.SportDetail).WithOne(x => x.Event).HasForeignKey<EventSportDetail>(x => x.EventId);
    }
}

public sealed class EventSportDetailConfiguration : IEntityTypeConfiguration<EventSportDetail>
{
    public void Configure(EntityTypeBuilder<EventSportDetail> builder)
    {
        builder.Property(x => x.MatchType).HasMaxLength(100).IsRequired();
        builder.Property(x => x.SkillLevel).HasMaxLength(100).IsRequired();
        builder.HasOne(x => x.Venue).WithMany().HasForeignKey(x => x.VenueId).OnDelete(DeleteBehavior.SetNull);
    }
}

public sealed class EventParticipantConfiguration : IEntityTypeConfiguration<EventParticipant>
{
    public void Configure(EntityTypeBuilder<EventParticipant> builder)
    {
        builder.HasIndex(x => new { x.EventId, x.UserId }).IsUnique();
        builder.HasOne(x => x.Event).WithMany(x => x.Participants).HasForeignKey(x => x.EventId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class EventWaitlistEntryConfiguration : IEntityTypeConfiguration<EventWaitlistEntry>
{
    public void Configure(EntityTypeBuilder<EventWaitlistEntry> builder)
    {
        builder.HasIndex(x => new { x.EventId, x.UserId }).IsUnique();
        builder.HasIndex(x => new { x.EventId, x.Position }).IsUnique();
        builder.HasOne(x => x.Event).WithMany(x => x.WaitlistEntries).HasForeignKey(x => x.EventId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class TeamConfiguration : IEntityTypeConfiguration<Team>
{
    public void Configure(EntityTypeBuilder<Team> builder)
    {
        builder.Property(x => x.Name).HasMaxLength(150).IsRequired();
        builder.Property(x => x.SportType).HasMaxLength(100).IsRequired();
        builder.Property(x => x.City).HasMaxLength(100).IsRequired();
        builder.Property(x => x.District).HasMaxLength(100).IsRequired();
        builder.HasOne(x => x.CaptainUser).WithMany().HasForeignKey(x => x.CaptainUserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class TeamMemberConfiguration : IEntityTypeConfiguration<TeamMember>
{
    public void Configure(EntityTypeBuilder<TeamMember> builder)
    {
        builder.HasIndex(x => new { x.TeamId, x.UserId }).IsUnique();
        builder.HasOne(x => x.Team).WithMany(x => x.Members).HasForeignKey(x => x.TeamId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class TeamJoinRequestConfiguration : IEntityTypeConfiguration<TeamJoinRequest>
{
    public void Configure(EntityTypeBuilder<TeamJoinRequest> builder)
    {
        builder.HasOne(x => x.Team).WithMany(x => x.JoinRequests).HasForeignKey(x => x.TeamId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class VenueConfiguration : IEntityTypeConfiguration<Venue>
{
    public void Configure(EntityTypeBuilder<Venue> builder)
    {
        builder.Property(x => x.Name).HasMaxLength(200).IsRequired();
        builder.Property(x => x.Description).HasMaxLength(1000).IsRequired();
        builder.Property(x => x.City).HasMaxLength(100).IsRequired();
        builder.Property(x => x.District).HasMaxLength(100).IsRequired();
        builder.Property(x => x.Address).HasMaxLength(300).IsRequired();
        builder.Property(x => x.ImageUrl).HasMaxLength(500);
        builder.Property(x => x.GalleryImageUrls).HasMaxLength(4000);
        builder.Property(x => x.Amenities).HasMaxLength(2000);
        builder.Property(x => x.Rules).HasMaxLength(4000);
        builder.Property(x => x.OwnershipProofUrl).HasMaxLength(500);
        builder.Property(x => x.OwnershipProofFileName).HasMaxLength(250);
        builder.Property(x => x.OwnershipProofDocumentType).HasMaxLength(100);
        builder.Property(x => x.VerificationNote).HasMaxLength(1000);
        builder.Property(x => x.PricePerHour).HasPrecision(18, 2);
        builder.Property(x => x.Latitude).HasPrecision(10, 6);
        builder.Property(x => x.Longitude).HasPrecision(10, 6);
        builder.HasIndex(x => x.ApprovalStatus);
        builder.HasIndex(x => new { x.OwnerUserId, x.ApprovalStatus });
        builder.HasOne(x => x.OwnerUser).WithMany().HasForeignKey(x => x.OwnerUserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.ApprovedByUser).WithMany().HasForeignKey(x => x.ApprovedByUserId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.RejectedByUser).WithMany().HasForeignKey(x => x.RejectedByUserId).OnDelete(DeleteBehavior.SetNull);
    }
}

public sealed class VenueSlotConfiguration : IEntityTypeConfiguration<VenueSlot>
{
    public void Configure(EntityTypeBuilder<VenueSlot> builder)
    {
        builder.Property(x => x.Price).HasPrecision(18, 2);
        builder.HasOne(x => x.Venue).WithMany(x => x.Slots).HasForeignKey(x => x.VenueId);
    }
}

public sealed class ReservationConfiguration : IEntityTypeConfiguration<Reservation>
{
    public void Configure(EntityTypeBuilder<Reservation> builder)
    {
        builder.Property(x => x.TotalAmount).HasPrecision(18, 2);
        builder.Property(x => x.DepositAmount).HasPrecision(18, 2);
        builder.Property(x => x.RemainingAmount).HasPrecision(18, 2);
        builder.Property(x => x.EntryCode).HasMaxLength(12).IsRequired();
        builder.HasIndex(x => x.EntryCode);
        builder.HasOne(x => x.Venue).WithMany().HasForeignKey(x => x.VenueId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.Slot).WithMany().HasForeignKey(x => x.SlotId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.Event).WithMany().HasForeignKey(x => x.EventId).OnDelete(DeleteBehavior.SetNull);
    }
}

public sealed class PaymentTransactionConfiguration : IEntityTypeConfiguration<PaymentTransaction>
{
    public void Configure(EntityTypeBuilder<PaymentTransaction> builder)
    {
        builder.Property(x => x.Amount).HasPrecision(18, 2);
        builder.Property(x => x.ProviderResponseJson).HasColumnType("jsonb");
        builder.Property(x => x.FailureReason).HasMaxLength(1000);
        builder.Property(x => x.ProviderOrderId).HasMaxLength(100);
        builder.HasIndex(x => x.ProviderOrderId);
        builder.HasOne(x => x.Reservation).WithMany(x => x.PaymentTransactions).HasForeignKey(x => x.ReservationId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class ReviewConfiguration : IEntityTypeConfiguration<Review>
{
    public void Configure(EntityTypeBuilder<Review> builder)
    {
        builder.Property(x => x.Comment).HasMaxLength(1000).IsRequired();
        builder.HasOne(x => x.ReviewerUser).WithMany().HasForeignKey(x => x.ReviewerUserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.ReviewedUser).WithMany().HasForeignKey(x => x.ReviewedUserId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Venue).WithMany().HasForeignKey(x => x.VenueId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Event).WithMany().HasForeignKey(x => x.EventId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Reservation).WithMany().HasForeignKey(x => x.ReservationId).OnDelete(DeleteBehavior.SetNull);
        builder.HasIndex(x => new { x.ReservationId, x.ReviewerUserId }).IsUnique();
    }
}

public sealed class ComplaintConfiguration : IEntityTypeConfiguration<Complaint>
{
    public void Configure(EntityTypeBuilder<Complaint> builder)
    {
        builder.Property(x => x.Reason).HasMaxLength(250).IsRequired();
        builder.Property(x => x.Description).HasMaxLength(1000).IsRequired();
        builder.HasIndex(x => x.ChatRoomId);
        builder.HasIndex(x => x.ChatMessageId);
        builder.HasIndex(x => x.PostId);
        builder.HasIndex(x => x.PostCommentId);
        builder.HasIndex(x => x.ClubId);
        builder.HasOne(x => x.ReporterUser).WithMany().HasForeignKey(x => x.ReporterUserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.TargetUser).WithMany().HasForeignKey(x => x.TargetUserId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Event).WithMany().HasForeignKey(x => x.EventId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Venue).WithMany().HasForeignKey(x => x.VenueId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Post).WithMany().HasForeignKey(x => x.PostId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.PostComment).WithMany().HasForeignKey(x => x.PostCommentId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Club).WithMany().HasForeignKey(x => x.ClubId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.ChatRoom).WithMany().HasForeignKey(x => x.ChatRoomId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.ChatMessage).WithMany().HasForeignKey(x => x.ChatMessageId).OnDelete(DeleteBehavior.SetNull);
    }
}

public sealed class AdminAuditLogConfiguration : IEntityTypeConfiguration<AdminAuditLog>
{
    public void Configure(EntityTypeBuilder<AdminAuditLog> builder)
    {
        builder.Property(x => x.Action).HasMaxLength(100).IsRequired();
        builder.Property(x => x.TargetType).HasMaxLength(100).IsRequired();
        builder.Property(x => x.Summary).HasMaxLength(500).IsRequired();
        builder.Property(x => x.Reason).HasMaxLength(1000);
        builder.Property(x => x.MetadataJson).HasColumnType("jsonb");
        builder.HasIndex(x => x.AdminUserId);
        builder.HasIndex(x => new { x.TargetType, x.TargetId });
        builder.HasIndex(x => x.CreatedAt);
        builder.HasOne(x => x.AdminUser).WithMany().HasForeignKey(x => x.AdminUserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class NotificationConfiguration : IEntityTypeConfiguration<Notification>
{
    public void Configure(EntityTypeBuilder<Notification> builder)
    {
        builder.Property(x => x.Title).HasMaxLength(200).IsRequired();
        builder.Property(x => x.Body).HasMaxLength(1000).IsRequired();
        builder.Property(x => x.Type).HasMaxLength(100).IsRequired();
        builder.Property(x => x.DataJson).HasColumnType("jsonb");
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class DeviceTokenConfiguration : IEntityTypeConfiguration<DeviceToken>
{
    public void Configure(EntityTypeBuilder<DeviceToken> builder)
    {
        builder.Property(x => x.Token).HasMaxLength(500).IsRequired();
        builder.Property(x => x.Platform).HasMaxLength(50).IsRequired();
        builder.Property(x => x.DeviceName).HasMaxLength(200);
        builder.HasIndex(x => x.Token).IsUnique();
        builder.HasIndex(x => new { x.UserId, x.Platform });
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class VenueFavoriteConfiguration : IEntityTypeConfiguration<VenueFavorite>
{
    public void Configure(EntityTypeBuilder<VenueFavorite> builder)
    {
        builder.HasIndex(x => new { x.VenueId, x.UserId }).IsUnique();
        builder.HasOne(x => x.Venue).WithMany().HasForeignKey(x => x.VenueId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Cascade);
    }
}

public sealed class TrustScoreAdjustmentConfiguration : IEntityTypeConfiguration<TrustScoreAdjustment>
{
    public void Configure(EntityTypeBuilder<TrustScoreAdjustment> builder)
    {
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Cascade);
    }
}

public sealed class TrustScoreAppealConfiguration : IEntityTypeConfiguration<TrustScoreAppeal>
{
    public void Configure(EntityTypeBuilder<TrustScoreAppeal> builder)
    {
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Cascade);
        builder.HasOne(x => x.ReviewedByUser).WithMany().HasForeignKey(x => x.ReviewedByUserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class ClubFavoriteConfiguration : IEntityTypeConfiguration<ClubFavorite>
{
    public void Configure(EntityTypeBuilder<ClubFavorite> builder)
    {
        builder.HasIndex(x => new { x.ClubId, x.UserId }).IsUnique();
        builder.HasOne(x => x.Club).WithMany().HasForeignKey(x => x.ClubId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Cascade);
    }
}

public sealed class NotificationPreferenceConfiguration : IEntityTypeConfiguration<NotificationPreference>
{
    public void Configure(EntityTypeBuilder<NotificationPreference> builder)
    {
        builder.HasIndex(x => x.UserId).IsUnique();
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Cascade);
    }
}

public sealed class NotificationTypeMuteConfiguration : IEntityTypeConfiguration<NotificationTypeMute>
{
    public void Configure(EntityTypeBuilder<NotificationTypeMute> builder)
    {
        builder.Property(x => x.Type).HasMaxLength(100).IsRequired();
        builder.HasIndex(x => new { x.UserId, x.Type }).IsUnique();
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Cascade);
    }
}

public sealed class EventInvitationConfiguration : IEntityTypeConfiguration<EventInvitation>
{
    public void Configure(EntityTypeBuilder<EventInvitation> builder)
    {
        builder.Property(x => x.Message).HasMaxLength(500);
        builder.Property(x => x.ShareToken).HasMaxLength(160);
        builder.Property(x => x.ShareUrl).HasMaxLength(600);
        builder.HasIndex(x => x.EventId);
        builder.HasIndex(x => x.InvitedByUserId);
        builder.HasIndex(x => x.InvitedUserId);
        builder.HasIndex(x => x.Status);
        builder.HasIndex(x => x.ShareToken).IsUnique();
        builder.HasIndex(x => new { x.EventId, x.InvitedByUserId, x.InvitedUserId })
            .IsUnique()
            .HasFilter("\"InvitedUserId\" IS NOT NULL");
        builder.HasOne(x => x.Event).WithMany().HasForeignKey(x => x.EventId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.InvitedUser).WithMany().HasForeignKey(x => x.InvitedUserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.InvitedByUser).WithMany().HasForeignKey(x => x.InvitedByUserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class ChatRoomConfiguration : IEntityTypeConfiguration<ChatRoom>
{
    public void Configure(EntityTypeBuilder<ChatRoom> builder)
    {
        builder.Property(x => x.Title).HasMaxLength(200).IsRequired();
        builder.Property(x => x.LastMessageText).HasMaxLength(1000);
        builder.HasIndex(x => x.EventId).IsUnique();
        builder.HasIndex(x => x.TeamId).IsUnique();
        builder.HasIndex(x => x.ReservationId);
        builder.HasIndex(x => new { x.Type, x.DirectUserOneId, x.DirectUserTwoId }).IsUnique().HasFilter("\"Type\" = 4 AND \"DirectUserOneId\" IS NOT NULL AND \"DirectUserTwoId\" IS NOT NULL");
        builder.HasIndex(x => x.ClubId).IsUnique();
        builder.HasIndex(x => x.LastMessageAt);
        builder.HasIndex(x => x.Type);
        builder.HasIndex(x => x.PinnedMessageId);
        builder.HasOne(x => x.Event).WithMany().HasForeignKey(x => x.EventId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Team).WithMany().HasForeignKey(x => x.TeamId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Reservation).WithMany().HasForeignKey(x => x.ReservationId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.DirectUserOne).WithMany().HasForeignKey(x => x.DirectUserOneId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.DirectUserTwo).WithMany().HasForeignKey(x => x.DirectUserTwoId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Club).WithMany().HasForeignKey(x => x.ClubId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.CreatedByUser).WithMany().HasForeignKey(x => x.CreatedByUserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.PinnedByUser).WithMany().HasForeignKey(x => x.PinnedByUserId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.PinnedMessage).WithMany().HasForeignKey(x => x.PinnedMessageId).OnDelete(DeleteBehavior.SetNull);
    }
}

public sealed class ChatMemberConfiguration : IEntityTypeConfiguration<ChatMember>
{
    public void Configure(EntityTypeBuilder<ChatMember> builder)
    {
        builder.HasIndex(x => new { x.ChatRoomId, x.UserId }).IsUnique();
        builder.HasIndex(x => x.UserId);
        builder.HasIndex(x => x.ChatRoomId);
        builder.HasOne(x => x.ChatRoom).WithMany(x => x.Members).HasForeignKey(x => x.ChatRoomId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.LastReadMessage).WithMany().HasForeignKey(x => x.LastReadMessageId).OnDelete(DeleteBehavior.SetNull);
    }
}

public sealed class ChatMessageConfiguration : IEntityTypeConfiguration<ChatMessage>
{
    public void Configure(EntityTypeBuilder<ChatMessage> builder)
    {
        builder.Property(x => x.Text).HasMaxLength(1000).IsRequired();
        builder.Property(x => x.AttachmentUrl).HasMaxLength(500);
        builder.HasIndex(x => new { x.ChatRoomId, x.CreatedAt });
        builder.HasIndex(x => x.EditedAt);
        builder.HasIndex(x => x.SenderUserId);
        builder.HasIndex(x => x.ReplyToMessageId);
        builder.HasIndex(x => x.SharedPostId);
        builder.HasIndex(x => x.SharedEventId);
        builder.HasIndex(x => x.SharedStoryId);
        builder.HasOne(x => x.ChatRoom).WithMany(x => x.Messages).HasForeignKey(x => x.ChatRoomId);
        builder.HasOne(x => x.SenderUser).WithMany().HasForeignKey(x => x.SenderUserId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.ReplyToMessage).WithMany(x => x.Replies).HasForeignKey(x => x.ReplyToMessageId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.SharedPost).WithMany().HasForeignKey(x => x.SharedPostId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.SharedEvent).WithMany().HasForeignKey(x => x.SharedEventId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.SharedStory).WithMany().HasForeignKey(x => x.SharedStoryId).OnDelete(DeleteBehavior.SetNull);
    }
}

public sealed class UserFollowConfiguration : IEntityTypeConfiguration<UserFollow>
{
    public void Configure(EntityTypeBuilder<UserFollow> builder)
    {
        builder.HasIndex(x => new { x.FollowerUserId, x.FollowingUserId }).IsUnique();
        builder.HasOne(x => x.FollowerUser).WithMany().HasForeignKey(x => x.FollowerUserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.FollowingUser).WithMany().HasForeignKey(x => x.FollowingUserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class UserBlockConfiguration : IEntityTypeConfiguration<UserBlock>
{
    public void Configure(EntityTypeBuilder<UserBlock> builder)
    {
        builder.Property(x => x.Reason).HasMaxLength(250);
        builder.HasIndex(x => new { x.BlockerUserId, x.BlockedUserId }).IsUnique();
        builder.HasOne(x => x.BlockerUser).WithMany().HasForeignKey(x => x.BlockerUserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.BlockedUser).WithMany().HasForeignKey(x => x.BlockedUserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class PostConfiguration : IEntityTypeConfiguration<Post>
{
    public void Configure(EntityTypeBuilder<Post> builder)
    {
        builder.Property(x => x.Text).HasMaxLength(3000);
        builder.HasIndex(x => new { x.AuthorUserId, x.CreatedAt });
        builder.HasIndex(x => x.EventId);
        builder.HasIndex(x => x.ClubId);
        builder.HasOne(x => x.AuthorUser).WithMany().HasForeignKey(x => x.AuthorUserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.Event).WithMany().HasForeignKey(x => x.EventId).OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Club).WithMany().HasForeignKey(x => x.ClubId).OnDelete(DeleteBehavior.SetNull);
    }
}

public sealed class PostMediaConfiguration : IEntityTypeConfiguration<PostMedia>
{
    public void Configure(EntityTypeBuilder<PostMedia> builder)
    {
        builder.Property(x => x.Url).HasMaxLength(500).IsRequired();
        builder.Property(x => x.ThumbnailUrl).HasMaxLength(500);
        builder.HasIndex(x => new { x.PostId, x.DisplayOrder });
        builder.HasOne(x => x.Post).WithMany(x => x.Media).HasForeignKey(x => x.PostId);
    }
}

public sealed class PostLikeConfiguration : IEntityTypeConfiguration<PostLike>
{
    public void Configure(EntityTypeBuilder<PostLike> builder)
    {
        builder.HasIndex(x => new { x.PostId, x.UserId }).IsUnique();
        builder.HasOne(x => x.Post).WithMany().HasForeignKey(x => x.PostId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class PostSaveConfiguration : IEntityTypeConfiguration<PostSave>
{
    public void Configure(EntityTypeBuilder<PostSave> builder)
    {
        builder.HasIndex(x => new { x.PostId, x.UserId }).IsUnique();
        builder.HasOne(x => x.Post).WithMany().HasForeignKey(x => x.PostId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class PostShareConfiguration : IEntityTypeConfiguration<PostShare>
{
    public void Configure(EntityTypeBuilder<PostShare> builder)
    {
        builder.HasIndex(x => new { x.PostId, x.UserId, x.CreatedAt });
        builder.HasOne(x => x.Post).WithMany().HasForeignKey(x => x.PostId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.TargetChatRoom).WithMany().HasForeignKey(x => x.TargetChatRoomId).OnDelete(DeleteBehavior.SetNull);
    }
}

public sealed class PostCommentConfiguration : IEntityTypeConfiguration<PostComment>
{
    public void Configure(EntityTypeBuilder<PostComment> builder)
    {
        builder.Property(x => x.Text).HasMaxLength(1000).IsRequired();
        builder.HasIndex(x => new { x.PostId, x.CreatedAt });
        builder.HasOne(x => x.Post).WithMany(x => x.Comments).HasForeignKey(x => x.PostId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.ParentComment).WithMany(x => x.Replies).HasForeignKey(x => x.ParentCommentId).OnDelete(DeleteBehavior.SetNull);
    }
}

public sealed class StoryConfiguration : IEntityTypeConfiguration<Story>
{
    public void Configure(EntityTypeBuilder<Story> builder)
    {
        builder.Property(x => x.Text).HasMaxLength(500);
        builder.Property(x => x.Caption).HasMaxLength(250);
        builder.Property(x => x.MediaUrl).HasMaxLength(500);
        builder.Property(x => x.ThumbnailUrl).HasMaxLength(500);
        builder.Property(x => x.BackgroundColor).HasMaxLength(16);
        builder.Property(x => x.TextColor).HasMaxLength(16);
        builder.Property(x => x.FontStyle).HasMaxLength(32);
        builder.HasIndex(x => new { x.AuthorUserId, x.CreatedAt });
        builder.HasIndex(x => new { x.AuthorUserId, x.ExpiresAt });
        builder.HasIndex(x => new { x.ExpiresAt, x.IsActive, x.IsDeleted });
        builder.HasOne(x => x.AuthorUser).WithMany().HasForeignKey(x => x.AuthorUserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class StoryViewConfiguration : IEntityTypeConfiguration<StoryView>
{
    public void Configure(EntityTypeBuilder<StoryView> builder)
    {
        builder.HasIndex(x => new { x.StoryId, x.ViewerUserId }).IsUnique();
        builder.HasOne(x => x.Story).WithMany().HasForeignKey(x => x.StoryId);
        builder.HasOne(x => x.ViewerUser).WithMany().HasForeignKey(x => x.ViewerUserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class StoryReactionConfiguration : IEntityTypeConfiguration<StoryReaction>
{
    public void Configure(EntityTypeBuilder<StoryReaction> builder)
    {
        builder.Property(x => x.ReactionEmoji).HasMaxLength(16);
        builder.HasIndex(x => new { x.StoryId, x.UserId }).IsUnique();
        builder.HasOne(x => x.Story).WithMany().HasForeignKey(x => x.StoryId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class StoryReplyConfiguration : IEntityTypeConfiguration<StoryReply>
{
    public void Configure(EntityTypeBuilder<StoryReply> builder)
    {
        builder.Property(x => x.Message).HasMaxLength(600).IsRequired();
        builder.HasIndex(x => new { x.StoryId, x.SenderUserId });
        builder.HasOne(x => x.Story).WithMany().HasForeignKey(x => x.StoryId).OnDelete(DeleteBehavior.Cascade);
        builder.HasOne(x => x.SenderUser).WithMany().HasForeignKey(x => x.SenderUserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.OwnerUser).WithMany().HasForeignKey(x => x.OwnerUserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class StoryCustomViewerConfiguration : IEntityTypeConfiguration<StoryCustomViewer>
{
    public void Configure(EntityTypeBuilder<StoryCustomViewer> builder)
    {
        builder.HasIndex(x => new { x.StoryId, x.ViewerUserId }).IsUnique();
        builder.HasOne(x => x.Story).WithMany(x => x.CustomViewers).HasForeignKey(x => x.StoryId).OnDelete(DeleteBehavior.Cascade);
        builder.HasOne(x => x.ViewerUser).WithMany().HasForeignKey(x => x.ViewerUserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class ClubConfiguration : IEntityTypeConfiguration<Club>
{
    public void Configure(EntityTypeBuilder<Club> builder)
    {
        builder.Property(x => x.Name).HasMaxLength(150).IsRequired();
        builder.Property(x => x.Slug).HasMaxLength(180).IsRequired();
        builder.Property(x => x.Description).HasMaxLength(1000);
        builder.Property(x => x.AvatarUrl).HasMaxLength(500);
        builder.Property(x => x.CoverImageUrl).HasMaxLength(500);
        builder.HasIndex(x => x.Slug).IsUnique();
        builder.HasOne(x => x.OwnerUser).WithMany().HasForeignKey(x => x.OwnerUserId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.ChatRoom).WithMany().HasForeignKey(x => x.ChatRoomId).OnDelete(DeleteBehavior.SetNull);
    }
}

public sealed class ClubFollowConfiguration : IEntityTypeConfiguration<ClubFollow>
{
    public void Configure(EntityTypeBuilder<ClubFollow> builder)
    {
        builder.HasIndex(x => new { x.ClubId, x.UserId }).IsUnique();
        builder.HasOne(x => x.Club).WithMany().HasForeignKey(x => x.ClubId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class ClubMemberConfiguration : IEntityTypeConfiguration<ClubMember>
{
    public void Configure(EntityTypeBuilder<ClubMember> builder)
    {
        builder.HasIndex(x => new { x.ClubId, x.UserId }).IsUnique();
        builder.HasOne(x => x.Club).WithMany().HasForeignKey(x => x.ClubId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class ClubJoinRequestConfiguration : IEntityTypeConfiguration<ClubJoinRequest>
{
    public void Configure(EntityTypeBuilder<ClubJoinRequest> builder)
    {
        builder.Property(x => x.Message).HasMaxLength(500);
        builder.HasIndex(x => new { x.ClubId, x.UserId, x.Status });
        builder.HasOne(x => x.Club).WithMany().HasForeignKey(x => x.ClubId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class ClubPollConfiguration : IEntityTypeConfiguration<ClubPoll>
{
    public void Configure(EntityTypeBuilder<ClubPoll> builder)
    {
        builder.Property(x => x.Question).HasMaxLength(500).IsRequired();
        builder.HasIndex(x => new { x.ClubId, x.CreatedAt });
        builder.HasOne(x => x.Club).WithMany().HasForeignKey(x => x.ClubId);
        builder.HasOne(x => x.CreatorUser).WithMany().HasForeignKey(x => x.CreatorUserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class ClubPollOptionConfiguration : IEntityTypeConfiguration<ClubPollOption>
{
    public void Configure(EntityTypeBuilder<ClubPollOption> builder)
    {
        builder.Property(x => x.Text).HasMaxLength(250).IsRequired();
        builder.HasIndex(x => new { x.ClubPollId, x.DisplayOrder }).IsUnique();
        builder.HasOne(x => x.ClubPoll).WithMany(x => x.Options).HasForeignKey(x => x.ClubPollId);
    }
}

public sealed class ClubPollVoteConfiguration : IEntityTypeConfiguration<ClubPollVote>
{
    public void Configure(EntityTypeBuilder<ClubPollVote> builder)
    {
        builder.HasIndex(x => new { x.ClubPollId, x.UserId }).IsUnique();
        builder.HasOne(x => x.ClubPoll).WithMany().HasForeignKey(x => x.ClubPollId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.ClubPollOption).WithMany(x => x.Votes).HasForeignKey(x => x.ClubPollOptionId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId).OnDelete(DeleteBehavior.Restrict);
    }
}

public sealed class EventMotorRideDetailConfiguration : IEntityTypeConfiguration<EventMotorRideDetail>
{
    public void Configure(EntityTypeBuilder<EventMotorRideDetail> builder)
    {
        builder.Property(x => x.StartLabel).HasMaxLength(200).IsRequired();
        builder.Property(x => x.EndLabel).HasMaxLength(200).IsRequired();
        builder.Property(x => x.PaceLevel).HasMaxLength(50).IsRequired();
        builder.Property(x => x.FormationRule).HasMaxLength(50).IsRequired();
        builder.Property(x => x.AllowedBikeTypesJson).HasMaxLength(2000);
        builder.Property(x => x.RulesMarkdown).HasMaxLength(4000);
        builder.Property(x => x.RoutePolyline).HasMaxLength(8000);
        builder.Property(x => x.TotalDistanceKm).HasPrecision(10, 2);
        builder.Property(x => x.StartLatitude).HasPrecision(10, 6);
        builder.Property(x => x.StartLongitude).HasPrecision(10, 6);
        builder.Property(x => x.EndLatitude).HasPrecision(10, 6);
        builder.Property(x => x.EndLongitude).HasPrecision(10, 6);
        builder.HasOne(x => x.Event).WithOne(x => x.MotorRideDetail).HasForeignKey<EventMotorRideDetail>(x => x.EventId);
    }
}

public sealed class EventMotorRideRestStopConfiguration : IEntityTypeConfiguration<EventMotorRideRestStop>
{
    public void Configure(EntityTypeBuilder<EventMotorRideRestStop> builder)
    {
        builder.Property(x => x.Name).HasMaxLength(200).IsRequired();
        builder.Property(x => x.FacilitiesJson).HasMaxLength(1000);
        builder.Property(x => x.Latitude).HasPrecision(10, 6);
        builder.Property(x => x.Longitude).HasPrecision(10, 6);
        builder.HasIndex(x => new { x.MotorRideDetailId, x.OrderIndex }).IsUnique();
        builder.HasOne(x => x.MotorRideDetail).WithMany(x => x.RestStops).HasForeignKey(x => x.MotorRideDetailId);
    }
}

public sealed class EventMotorRideParticipantProfileConfiguration : IEntityTypeConfiguration<EventMotorRideParticipantProfile>
{
    public void Configure(EntityTypeBuilder<EventMotorRideParticipantProfile> builder)
    {
        builder.Property(x => x.MotorcycleBrand).HasMaxLength(100).IsRequired();
        builder.Property(x => x.MotorcycleModel).HasMaxLength(100).IsRequired();
        builder.Property(x => x.BikeType).HasMaxLength(50).IsRequired();
        builder.Property(x => x.PillionNames).HasMaxLength(200);
        builder.Property(x => x.EmergencyContact).HasMaxLength(50);
        builder.Property(x => x.MedicalNotes).HasMaxLength(500);
        builder.Property(x => x.LastLatitude).HasPrecision(10, 6);
        builder.Property(x => x.LastLongitude).HasPrecision(10, 6);
        builder.HasIndex(x => x.EventParticipantId).IsUnique();
        builder.HasOne(x => x.EventParticipant).WithOne(x => x.MotorRideProfile).HasForeignKey<EventMotorRideParticipantProfile>(x => x.EventParticipantId);
    }
}

public sealed class EventMotorRideLocationPingConfiguration : IEntityTypeConfiguration<EventMotorRideLocationPing>
{
    public void Configure(EntityTypeBuilder<EventMotorRideLocationPing> builder)
    {
        builder.Property(x => x.Latitude).HasPrecision(10, 6);
        builder.Property(x => x.Longitude).HasPrecision(10, 6);
        builder.Property(x => x.SpeedKmh).HasPrecision(8, 2);
        builder.Property(x => x.AccuracyMeters).HasPrecision(8, 2);
        builder.HasIndex(x => new { x.EventId, x.UserId, x.RecordedAt });
    }
}

public sealed class EventMotorRideGeofenceEventConfiguration : IEntityTypeConfiguration<EventMotorRideGeofenceEvent>
{
    public void Configure(EntityTypeBuilder<EventMotorRideGeofenceEvent> builder)
    {
        builder.Property(x => x.EventType).HasMaxLength(50).IsRequired();
        builder.Property(x => x.Latitude).HasPrecision(10, 6);
        builder.Property(x => x.Longitude).HasPrecision(10, 6);
        builder.HasIndex(x => new { x.EventId, x.UserId, x.EventType, x.OccurredAt });
    }
}

public sealed class UserRideBondConfiguration : IEntityTypeConfiguration<UserRideBond>
{
    public void Configure(EntityTypeBuilder<UserRideBond> builder)
    {
        builder.HasIndex(x => new { x.EventId, x.UserAId, x.UserBId }).IsUnique();
        builder.HasOne(x => x.Event).WithMany().HasForeignKey(x => x.EventId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.UserA).WithMany().HasForeignKey(x => x.UserAId).OnDelete(DeleteBehavior.Restrict);
        builder.HasOne(x => x.UserB).WithMany().HasForeignKey(x => x.UserBId).OnDelete(DeleteBehavior.Restrict);
    }
}
