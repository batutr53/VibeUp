using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Api.Uploads;

namespace VibeUp.Api.Controllers;

[Authorize]
[Route("api/chats")]
public sealed class ChatsController : BaseApiController
{
    public sealed class SendChatAttachmentForm
    {
        public IFormFile File { get; set; } = default!;
        public string? Text { get; set; }
        public Guid? ReplyToMessageId { get; set; }
    }

    public sealed class ShareToChatRequest
    {
        public string? Text { get; set; }
    }

    private readonly IChatService _chatService;
    private readonly IChatVoiceService _chatVoiceService;

    public ChatsController(IChatService chatService, IChatVoiceService chatVoiceService)
    {
        _chatService = chatService;
        _chatVoiceService = chatVoiceService;
    }

    [HttpGet("my")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ChatRoomListItemResponse>>>> My(CancellationToken cancellationToken)
        => Ok(await _chatService.GetMyChatsAsync(cancellationToken));

    [HttpGet("{chatRoomId:guid}")]
    public async Task<ActionResult<ApiResponse<ChatRoomDetailResponse>>> Detail(Guid chatRoomId, CancellationToken cancellationToken)
        => Ok(await _chatService.GetChatRoomDetailAsync(chatRoomId, cancellationToken));

    [HttpPost("direct/{userId:guid}")]
    public async Task<ActionResult<ApiResponse<ChatRoomDetailResponse>>> Direct(Guid userId, CancellationToken cancellationToken)
        => Ok(await _chatService.GetOrCreateDirectChatAsync(userId, cancellationToken));

    [HttpGet("{chatRoomId:guid}/messages")]
    public async Task<ActionResult<ApiResponse<PagedResponse<ChatMessageResponse>>>> Messages(Guid chatRoomId, [FromQuery] ChatMessagesQuery query, CancellationToken cancellationToken)
        => Ok(await _chatService.GetMessagesAsync(chatRoomId, query, cancellationToken));

    [HttpPost("{chatRoomId:guid}/messages")]
    public async Task<ActionResult<ApiResponse<ChatMessageResponse>>> SendMessage(Guid chatRoomId, [FromBody] SendChatMessageRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.SendMessageAsync(chatRoomId, request, cancellationToken));

    [HttpPost("{chatRoomId:guid}/attachments")]
    [Consumes("multipart/form-data")]
    public async Task<ActionResult<ApiResponse<ChatMessageResponse>>> SendAttachment(
        Guid chatRoomId,
        [FromForm] SendChatAttachmentForm request,
        CancellationToken cancellationToken)
    {
        var file = request.File;
        var error = await UploadValidation.ValidateAsync(file, 10 * 1024 * 1024, UploadValidation.ChatAttachmentContentTypes, cancellationToken);
        if (error is not null)
        {
            return BadRequest(ApiResponse<ChatMessageResponse>.Fail(error));
        }

        await using var stream = file.OpenReadStream();
        return Ok(await _chatService.SendAttachmentAsync(
            chatRoomId,
            stream,
            file.FileName,
            file.ContentType,
            new SendChatAttachmentRequest
            {
                Text = request.Text,
                ReplyToMessageId = request.ReplyToMessageId
            },
            cancellationToken));
    }

    [HttpPost("{chatRoomId:guid}/announcements")]
    public async Task<ActionResult<ApiResponse<ChatMessageResponse>>> CreateAnnouncement(Guid chatRoomId, [FromBody] CreateChatAnnouncementRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.CreateAnnouncementAsync(chatRoomId, request, cancellationToken));

    [HttpPut("{chatRoomId:guid}/messages/{messageId:guid}")]
    public async Task<ActionResult<ApiResponse<ChatMessageResponse>>> UpdateMessage(Guid chatRoomId, Guid messageId, [FromBody] UpdateChatMessageRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.UpdateMessageAsync(chatRoomId, messageId, request, cancellationToken));

    [HttpPost("{chatRoomId:guid}/pin-message/{messageId:guid}")]
    public async Task<ActionResult<ApiResponse<ChatMessageResponse?>>> PinMessage(Guid chatRoomId, Guid messageId, CancellationToken cancellationToken)
        => Ok(await _chatService.PinMessageAsync(chatRoomId, messageId, cancellationToken));

    [HttpDelete("{chatRoomId:guid}/pin-message")]
    public async Task<ActionResult<ApiResponse<object?>>> UnpinMessage(Guid chatRoomId, CancellationToken cancellationToken)
        => Ok(await _chatService.UnpinMessageAsync(chatRoomId, cancellationToken));

    [HttpGet("{chatRoomId:guid}/pinned-messages")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ChatMessageResponse>>>> PinnedMessages(Guid chatRoomId, CancellationToken cancellationToken)
        => Ok(await _chatService.GetPinnedMessagesAsync(chatRoomId, cancellationToken));

    [HttpPost("{chatRoomId:guid}/members/{memberId:guid}/restrict-sending")]
    public async Task<ActionResult<ApiResponse<ChatMemberResponse>>> RestrictMember(Guid chatRoomId, Guid memberId, [FromBody] ModerateChatMemberRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.RestrictMemberAsync(chatRoomId, memberId, request, cancellationToken));

    [HttpPost("{chatRoomId:guid}/members/{memberId:guid}/allow-sending")]
    public async Task<ActionResult<ApiResponse<ChatMemberResponse>>> AllowMember(Guid chatRoomId, Guid memberId, [FromBody] ModerateChatMemberRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.AllowMemberAsync(chatRoomId, memberId, request, cancellationToken));

    [HttpPost("{chatRoomId:guid}/members/{memberId:guid}/remove")]
    public async Task<ActionResult<ApiResponse<ChatMemberResponse>>> RemoveMember(Guid chatRoomId, Guid memberId, [FromBody] ModerateChatMemberRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.RemoveMemberAsync(chatRoomId, memberId, request, cancellationToken));

    [HttpPost("{chatRoomId:guid}/members/{memberId:guid}/promote-moderator")]
    public async Task<ActionResult<ApiResponse<ChatMemberResponse>>> PromoteModerator(Guid chatRoomId, Guid memberId, [FromBody] ModerateChatMemberRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.PromoteModeratorAsync(chatRoomId, memberId, request, cancellationToken));

    [HttpPost("{chatRoomId:guid}/members/{memberId:guid}/demote-moderator")]
    public async Task<ActionResult<ApiResponse<ChatMemberResponse>>> DemoteModerator(Guid chatRoomId, Guid memberId, [FromBody] ModerateChatMemberRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.DemoteModeratorAsync(chatRoomId, memberId, request, cancellationToken));

    [HttpPost("{chatRoomId:guid}/reports")]
    public async Task<ActionResult<ApiResponse<ChatModerationReportResponse>>> CreateReport(Guid chatRoomId, [FromBody] CreateChatReportRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.CreateReportAsync(chatRoomId, request, cancellationToken));

    [HttpPost("{chatRoomId:guid}/mark-as-read")]
    public async Task<ActionResult<ApiResponse<object?>>> MarkAsRead(Guid chatRoomId, [FromBody] MarkChatAsReadRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.MarkAsReadAsync(chatRoomId, request, cancellationToken));

    [HttpPost("{chatRoomId:guid}/mute")]
    public async Task<ActionResult<ApiResponse<object?>>> Mute(Guid chatRoomId, CancellationToken cancellationToken)
        => Ok(await _chatService.MuteAsync(chatRoomId, cancellationToken));

    [HttpPost("{chatRoomId:guid}/unmute")]
    public async Task<ActionResult<ApiResponse<object?>>> Unmute(Guid chatRoomId, CancellationToken cancellationToken)
        => Ok(await _chatService.UnmuteAsync(chatRoomId, cancellationToken));

    [HttpPost("{chatRoomId:guid}/archive")]
    public async Task<ActionResult<ApiResponse<object?>>> Archive(Guid chatRoomId, CancellationToken cancellationToken)
        => Ok(await _chatService.ArchiveAsync(chatRoomId, cancellationToken));

    [HttpPost("{chatRoomId:guid}/unarchive")]
    public async Task<ActionResult<ApiResponse<object?>>> Unarchive(Guid chatRoomId, CancellationToken cancellationToken)
        => Ok(await _chatService.UnarchiveAsync(chatRoomId, cancellationToken));

    [HttpPost("{chatRoomId:guid}/share-post/{postId:guid}")]
    public async Task<ActionResult<ApiResponse<ChatMessageResponse>>> SharePost(Guid chatRoomId, Guid postId, [FromBody] ShareToChatRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.SharePostAsync(chatRoomId, postId, request.Text, cancellationToken));

    [HttpPost("{chatRoomId:guid}/share-event/{eventId:guid}")]
    public async Task<ActionResult<ApiResponse<ChatMessageResponse>>> ShareEvent(Guid chatRoomId, Guid eventId, [FromBody] ShareToChatRequest request, CancellationToken cancellationToken)
        => Ok(await _chatService.ShareEventAsync(chatRoomId, eventId, request.Text, cancellationToken));

    [HttpDelete("{chatRoomId:guid}/messages/{messageId:guid}")]
    public async Task<ActionResult<ApiResponse<object?>>> DeleteMessage(Guid chatRoomId, Guid messageId, CancellationToken cancellationToken)
        => Ok(await _chatService.DeleteMessageAsync(chatRoomId, messageId, cancellationToken));

    [HttpGet("{chatRoomId:guid}/voice")]
    public async Task<ActionResult<ApiResponse<ChatVoiceStatusResponse>>> VoiceStatus(Guid chatRoomId, CancellationToken cancellationToken)
        => Ok(await _chatVoiceService.GetVoiceStatusAsync(chatRoomId, cancellationToken));

    [HttpPost("{chatRoomId:guid}/voice/start")]
    public async Task<ActionResult<ApiResponse<ChatVoiceStatusResponse>>> StartVoice(Guid chatRoomId, CancellationToken cancellationToken)
        => Ok(await _chatVoiceService.StartVoiceSessionAsync(chatRoomId, cancellationToken));

    [HttpPost("{chatRoomId:guid}/voice/join")]
    public async Task<ActionResult<ApiResponse<ChatVoiceJoinResponse>>> JoinVoice(
        Guid chatRoomId,
        [FromQuery] bool enableMic = false,
        CancellationToken cancellationToken = default)
        => Ok(await _chatVoiceService.JoinVoiceSessionAsync(chatRoomId, enableMic, cancellationToken));

    [HttpPost("{chatRoomId:guid}/voice/leave")]
    public async Task<ActionResult<ApiResponse<ChatVoiceStatusResponse>>> LeaveVoice(Guid chatRoomId, CancellationToken cancellationToken)
        => Ok(await _chatVoiceService.LeaveVoiceSessionAsync(chatRoomId, cancellationToken));

    [HttpPost("{chatRoomId:guid}/voice/end")]
    public async Task<ActionResult<ApiResponse<ChatVoiceStatusResponse>>> EndVoice(Guid chatRoomId, CancellationToken cancellationToken)
        => Ok(await _chatVoiceService.EndVoiceSessionAsync(chatRoomId, cancellationToken));
}
