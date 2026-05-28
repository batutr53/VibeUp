using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class ChatRoom : AuditableEntity
{
    public ChatRoomType Type { get; set; }
    public string Title { get; set; } = string.Empty;
    public Guid? EventId { get; set; }
    public Guid? TeamId { get; set; }
    public Guid? ReservationId { get; set; }
    public Guid? DirectUserOneId { get; set; }
    public Guid? DirectUserTwoId { get; set; }
    public Guid? ClubId { get; set; }
    public bool IsActive { get; set; } = true;
    public bool IsReadOnly { get; set; }
    public string? LastMessageText { get; set; }
    public DateTime? LastMessageAt { get; set; }
    public Guid? PinnedMessageId { get; set; }
    public Guid? PinnedByUserId { get; set; }
    public DateTime? PinnedAt { get; set; }

    public Event? Event { get; set; }
    public Team? Team { get; set; }
    public Reservation? Reservation { get; set; }
    public User? DirectUserOne { get; set; }
    public User? DirectUserTwo { get; set; }
    public Club? Club { get; set; }
    public User CreatedByUser { get; set; } = null!;
    public User? PinnedByUser { get; set; }
    public ChatMessage? PinnedMessage { get; set; }
    public ICollection<ChatMember> Members { get; set; } = new List<ChatMember>();
    public ICollection<ChatMessage> Messages { get; set; } = new List<ChatMessage>();
}

public sealed class ChatMember : AuditableEntity
{
    public Guid ChatRoomId { get; set; }
    public Guid UserId { get; set; }
    public ChatMemberRole Role { get; set; } = ChatMemberRole.Member;
    public DateTime JoinedAt { get; set; }
    public DateTime? LeftAt { get; set; }
    public bool IsMuted { get; set; }
    public bool IsArchived { get; set; }
    public bool CanSendMessage { get; set; } = true;
    public Guid? LastReadMessageId { get; set; }

    public ChatRoom ChatRoom { get; set; } = null!;
    public User User { get; set; } = null!;
    public ChatMessage? LastReadMessage { get; set; }
}

public sealed class ChatMessage : BaseEntity
{
    public Guid ChatRoomId { get; set; }
    public Guid? SenderUserId { get; set; }
    public ChatMessageType Type { get; set; } = ChatMessageType.Text;
    public string Text { get; set; } = string.Empty;
    public string? AttachmentUrl { get; set; }
    public Guid? ReplyToMessageId { get; set; }
    public Guid? SharedPostId { get; set; }
    public Guid? SharedEventId { get; set; }
    public Guid? SharedStoryId { get; set; }
    public bool IsDeleted { get; set; }
    public bool IsPinned { get; set; }
    public DateTime? DeletedAt { get; set; }
    public DateTime? EditedAt { get; set; }
    public DateTime CreatedAt { get; set; }

    public ChatRoom ChatRoom { get; set; } = null!;
    public User? SenderUser { get; set; }
    public ChatMessage? ReplyToMessage { get; set; }
    public Post? SharedPost { get; set; }
    public Event? SharedEvent { get; set; }
    public Story? SharedStory { get; set; }
    public ICollection<ChatMessage> Replies { get; set; } = new List<ChatMessage>();
}
