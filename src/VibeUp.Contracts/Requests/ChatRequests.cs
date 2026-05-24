using VibeUp.Contracts.Common;

namespace VibeUp.Contracts.Requests;

public sealed class ChatMessagesQuery : PagedRequest
{
    public Guid? BeforeMessageId { get; set; }
    public DateTime? BeforeDate { get; set; }
    public string? Search { get; set; }
}

public sealed class SendChatMessageRequest
{
    public string Text { get; set; } = string.Empty;
    public Guid? ReplyToMessageId { get; set; }
}

public sealed class SendChatAttachmentRequest
{
    public string? Text { get; set; }
    public Guid? ReplyToMessageId { get; set; }
}

public sealed class CreateChatAnnouncementRequest
{
    public string Text { get; set; } = string.Empty;
    public bool PinToTop { get; set; }
}

public sealed class MarkChatAsReadRequest
{
    public Guid LastReadMessageId { get; set; }
}

public sealed class UpdateChatMessageRequest
{
    public string Text { get; set; } = string.Empty;
}
