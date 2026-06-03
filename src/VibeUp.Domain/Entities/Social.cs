using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class UserFollow : AuditableEntity
{
    public Guid FollowerUserId { get; set; }
    public Guid FollowingUserId { get; set; }
    public FollowStatus Status { get; set; } = FollowStatus.Accepted;
    public DateTime RequestedAt { get; set; }
    public DateTime? RespondedAt { get; set; }

    public User FollowerUser { get; set; } = null!;
    public User FollowingUser { get; set; } = null!;
}

public sealed class UserBlock : AuditableEntity
{
    public Guid BlockerUserId { get; set; }
    public Guid BlockedUserId { get; set; }
    public string? Reason { get; set; }

    public User BlockerUser { get; set; } = null!;
    public User BlockedUser { get; set; } = null!;
}

public sealed class Post : AuditableEntity
{
    public Guid AuthorUserId { get; set; }
    public Guid? EventId { get; set; }
    public Guid? ClubId { get; set; }
    public string Text { get; set; } = string.Empty;
    public SocialVisibility Visibility { get; set; } = SocialVisibility.Public;
    public int LikeCount { get; set; }
    public int CommentCount { get; set; }
    public int ShareCount { get; set; }
    public int SaveCount { get; set; }

    public User AuthorUser { get; set; } = null!;
    public Event? Event { get; set; }
    public Club? Club { get; set; }
    public ICollection<PostMedia> Media { get; set; } = new List<PostMedia>();
    public ICollection<PostComment> Comments { get; set; } = new List<PostComment>();
}

public sealed class PostMedia : AuditableEntity
{
    public Guid PostId { get; set; }
    public SocialMediaType Type { get; set; }
    public string Url { get; set; } = string.Empty;
    public string? ThumbnailUrl { get; set; }
    public int DisplayOrder { get; set; }

    public Post Post { get; set; } = null!;
}

public sealed class PostLike : AuditableEntity
{
    public Guid PostId { get; set; }
    public Guid UserId { get; set; }

    public Post Post { get; set; } = null!;
    public User User { get; set; } = null!;
}

public sealed class PostSave : AuditableEntity
{
    public Guid PostId { get; set; }
    public Guid UserId { get; set; }

    public Post Post { get; set; } = null!;
    public User User { get; set; } = null!;
}

public sealed class PostShare : AuditableEntity
{
    public Guid PostId { get; set; }
    public Guid UserId { get; set; }
    public Guid? TargetChatRoomId { get; set; }

    public Post Post { get; set; } = null!;
    public User User { get; set; } = null!;
    public ChatRoom? TargetChatRoom { get; set; }
}

public sealed class PostComment : AuditableEntity
{
    public Guid PostId { get; set; }
    public Guid UserId { get; set; }
    public Guid? ParentCommentId { get; set; }
    public string Text { get; set; } = string.Empty;

    public Post Post { get; set; } = null!;
    public User User { get; set; } = null!;
    public PostComment? ParentComment { get; set; }
    public ICollection<PostComment> Replies { get; set; } = new List<PostComment>();
}

public sealed class Story : AuditableEntity
{
    public Guid AuthorUserId { get; set; }
    public SocialMediaType Type { get; set; }
    public string Text { get; set; } = string.Empty;
    public string? Caption { get; set; }
    public string? MediaUrl { get; set; }
    public string? ThumbnailUrl { get; set; }
    public string? BackgroundColor { get; set; }
    public string? TextColor { get; set; }
    public string? FontStyle { get; set; }
    public SocialVisibility Visibility { get; set; } = SocialVisibility.Public;
    public int? DurationSeconds { get; set; }
    public DateTime ExpiresAt { get; set; }
    public bool IsActive { get; set; } = true;

    public User AuthorUser { get; set; } = null!;
    public ICollection<StoryCustomViewer> CustomViewers { get; set; } = new List<StoryCustomViewer>();
}

public sealed class StoryCustomViewer : AuditableEntity
{
    public Guid StoryId { get; set; }
    public Guid ViewerUserId { get; set; }

    public Story Story { get; set; } = null!;
    public User ViewerUser { get; set; } = null!;
}

public sealed class StoryReply : AuditableEntity
{
    public Guid StoryId { get; set; }
    public Guid SenderUserId { get; set; }
    public Guid OwnerUserId { get; set; }
    public string Message { get; set; } = string.Empty;
    public Guid? ChatRoomId { get; set; }
    public Guid? ChatMessageId { get; set; }

    public Story Story { get; set; } = null!;
    public User SenderUser { get; set; } = null!;
    public User OwnerUser { get; set; } = null!;
}

public sealed class StoryView : AuditableEntity
{
    public Guid StoryId { get; set; }
    public Guid ViewerUserId { get; set; }
    public DateTime ViewedAt { get; set; }

    public Story Story { get; set; } = null!;
    public User ViewerUser { get; set; } = null!;
}

public sealed class StoryReaction : AuditableEntity
{
    public Guid StoryId { get; set; }
    public Guid UserId { get; set; }
    public StoryReactionType Type { get; set; }
    public string? ReactionEmoji { get; set; }

    public Story Story { get; set; } = null!;
    public User User { get; set; } = null!;
}

public sealed class Club : AuditableEntity
{
    public Guid OwnerUserId { get; set; }
    public string Name { get; set; } = string.Empty;
    public string Slug { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string? CoverImageUrl { get; set; }
    public ClubVisibility Visibility { get; set; } = ClubVisibility.Public;
    public int FollowerCount { get; set; }
    public int MemberCount { get; set; }
    public Guid? ChatRoomId { get; set; }

    public User OwnerUser { get; set; } = null!;
    public ChatRoom? ChatRoom { get; set; }
}

public sealed class ClubFollow : AuditableEntity
{
    public Guid ClubId { get; set; }
    public Guid UserId { get; set; }

    public Club Club { get; set; } = null!;
    public User User { get; set; } = null!;
}

public sealed class ClubFavorite : AuditableEntity
{
    public Guid ClubId { get; set; }
    public Guid UserId { get; set; }

    public Club Club { get; set; } = null!;
    public User User { get; set; } = null!;
}

public sealed class ClubMember : AuditableEntity
{
    public Guid ClubId { get; set; }
    public Guid UserId { get; set; }
    public ClubMemberRole Role { get; set; } = ClubMemberRole.Member;
    public bool CanManageMembers { get; set; }
    public bool CanManageEvents { get; set; }
    public bool CanSendAnnouncements { get; set; }
    public bool CanViewAnalytics { get; set; }
    public DateTime JoinedAt { get; set; }

    public Club Club { get; set; } = null!;
    public User User { get; set; } = null!;
}

public sealed class ClubJoinRequest : AuditableEntity
{
    public Guid ClubId { get; set; }
    public Guid UserId { get; set; }
    public string? Message { get; set; }
    public ClubJoinRequestStatus Status { get; set; } = ClubJoinRequestStatus.Pending;
    public DateTime? RespondedAt { get; set; }

    public Club Club { get; set; } = null!;
    public User User { get; set; } = null!;
}

public sealed class ClubPoll : AuditableEntity
{
    public Guid ClubId { get; set; }
    public Guid CreatorUserId { get; set; }
    public string Question { get; set; } = string.Empty;
    public DateTime? ClosesAt { get; set; }

    public Club Club { get; set; } = null!;
    public User CreatorUser { get; set; } = null!;
    public ICollection<ClubPollOption> Options { get; set; } = new List<ClubPollOption>();
}

public sealed class ClubPollOption : AuditableEntity
{
    public Guid ClubPollId { get; set; }
    public string Text { get; set; } = string.Empty;
    public int DisplayOrder { get; set; }

    public ClubPoll ClubPoll { get; set; } = null!;
    public ICollection<ClubPollVote> Votes { get; set; } = new List<ClubPollVote>();
}

public sealed class ClubPollVote : AuditableEntity
{
    public Guid ClubPollId { get; set; }
    public Guid ClubPollOptionId { get; set; }
    public Guid UserId { get; set; }

    public ClubPoll ClubPoll { get; set; } = null!;
    public ClubPollOption ClubPollOption { get; set; } = null!;
    public User User { get; set; } = null!;
}
