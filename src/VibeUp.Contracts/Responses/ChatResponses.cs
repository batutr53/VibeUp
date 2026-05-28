namespace VibeUp.Contracts.Responses;

public sealed class ChatRoomListItemResponse
{
    public Guid Id { get; set; }
    public string Type { get; set; } = string.Empty;
    public string Title { get; set; } = string.Empty;
    public Guid? EventId { get; set; }
    public Guid? TeamId { get; set; }
    public Guid? ReservationId { get; set; }
    public Guid? DirectUserOneId { get; set; }
    public Guid? DirectUserTwoId { get; set; }
    public Guid? ClubId { get; set; }
    public string? LastMessageText { get; set; }
    public DateTime? LastMessageAt { get; set; }
    public int UnreadCount { get; set; }
    public bool IsMuted { get; set; }
    public bool IsArchived { get; set; }
    public bool IsReadOnly { get; set; }
    public bool IsActive { get; set; }
}

public sealed class ChatRoomDetailResponse
{
    public Guid Id { get; set; }
    public string Type { get; set; } = string.Empty;
    public string Title { get; set; } = string.Empty;
    public Guid? EventId { get; set; }
    public Guid? TeamId { get; set; }
    public Guid? ReservationId { get; set; }
    public Guid? DirectUserOneId { get; set; }
    public Guid? DirectUserTwoId { get; set; }
    public Guid? ClubId { get; set; }
    public bool IsActive { get; set; }
    public bool IsReadOnly { get; set; }
    public bool CanSendMessage { get; set; }
    public bool CanManageRoom { get; set; }
    public string? CurrentUserRole { get; set; }
    public int UnreadCount { get; set; }
    public Guid? CurrentUserLastReadMessageId { get; set; }
    public IReadOnlyCollection<ChatMemberResponse> Members { get; set; } = Array.Empty<ChatMemberResponse>();
    public string? LastMessageText { get; set; }
    public DateTime? LastMessageAt { get; set; }
    public ChatMessageResponse? PinnedMessage { get; set; }
}

public sealed class ChatMemberResponse
{
    public Guid Id { get; set; }
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string Role { get; set; } = string.Empty;
    public DateTime JoinedAt { get; set; }
    public DateTime? LeftAt { get; set; }
    public bool CanSendMessage { get; set; }
    public bool IsCurrentUser { get; set; }
    public bool IsActiveMember { get; set; }
    public bool CanBeModeratedByCurrentUser { get; set; }
}

public sealed class ChatMessageResponse
{
    public Guid Id { get; set; }
    public Guid ChatRoomId { get; set; }
    public Guid? SenderUserId { get; set; }
    public string? SenderFullName { get; set; }
    public string? SenderAvatarUrl { get; set; }
    public string Type { get; set; } = string.Empty;
    public string Text { get; set; } = string.Empty;
    public string? AttachmentUrl { get; set; }
    public Guid? ReplyToMessageId { get; set; }
    public string? ReplyToMessagePreview { get; set; }
    public Guid? SharedPostId { get; set; }
    public string? SharedPostAuthorName { get; set; }
    public string? SharedPostText { get; set; }
    public string? SharedPostMediaUrl { get; set; }
    public Guid? SharedEventId { get; set; }
    public string? SharedEventTitle { get; set; }
    public string? SharedEventLocation { get; set; }
    public DateTime? SharedEventStartDate { get; set; }
    public Guid? SharedStoryId { get; set; }
    public string? SharedStoryAuthorName { get; set; }
    public string? SharedStoryText { get; set; }
    public string? SharedStoryMediaUrl { get; set; }
    public bool IsMine { get; set; }
    public bool IsDeleted { get; set; }
    public bool IsEdited { get; set; }
    public DateTime? EditedAt { get; set; }
    public int ReadByCount { get; set; }
    public bool IsSeenByOthers { get; set; }
    public IReadOnlyCollection<string> ReadByUserNames { get; set; } = Array.Empty<string>();
    public DateTime CreatedAt { get; set; }
}

public sealed class ChatModerationReportResponse
{
    public Guid Id { get; set; }
    public Guid ChatRoomId { get; set; }
    public Guid? ChatMessageId { get; set; }
    public Guid? ReportedUserId { get; set; }
    public string? ReportedUserName { get; set; }
    public string Reason { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string Status { get; set; } = string.Empty;
    public DateTime CreatedAt { get; set; }
}
