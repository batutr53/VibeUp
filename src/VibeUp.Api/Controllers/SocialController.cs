using VibeUp.Application.Common.Models;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Api.Uploads;

namespace VibeUp.Api.Controllers;

[Authorize]
[Route("api/social")]
public sealed class SocialController : BaseApiController
{
    private readonly ISocialService _socialService;
    private readonly IFileStorageService _fileStorageService;

    public sealed class SocialMediaUploadForm
    {
        public IFormFile File { get; set; } = default!;
    }

    public SocialController(ISocialService socialService, IFileStorageService fileStorageService)
    {
        _socialService = socialService;
        _fileStorageService = fileStorageService;
    }

    [HttpPost("users/{userId:guid}/follow")]
    public async Task<ActionResult<ApiResponse<RelationshipResponse>>> Follow(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.FollowAsync(userId, cancellationToken), "Takip islemi tamamlandi");

    [HttpDelete("users/{userId:guid}/follow")]
    public async Task<ActionResult<ApiResponse<RelationshipResponse>>> Unfollow(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.UnfollowAsync(userId, cancellationToken), "Takip birakildi");

    [HttpDelete("followers/{userId:guid}")]
    public async Task<ActionResult<ApiResponse<RelationshipResponse>>> RemoveFollower(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.RemoveFollowerAsync(userId, cancellationToken), "Takipci kaldirildi");

    [HttpGet("follow-requests")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<FollowRequestResponse>>>> FollowRequests(CancellationToken cancellationToken)
        => OkResponse(await _socialService.GetPendingFollowRequestsAsync(cancellationToken), "Takip istekleri getirildi");

    [HttpGet("follow-requests/sent")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<FollowRequestResponse>>>> SentFollowRequests(CancellationToken cancellationToken)
        => OkResponse(await _socialService.GetSentFollowRequestsAsync(cancellationToken), "Gonderilen takip istekleri getirildi");

    [HttpDelete("users/{userId:guid}/follow-request")]
    public async Task<ActionResult<ApiResponse<RelationshipResponse>>> CancelFollowRequest(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.CancelFollowRequestAsync(userId, cancellationToken), "Takip istegi iptal edildi");

    [HttpGet("users/{userId:guid}/followers")]
    public async Task<ActionResult<ApiResponse<PagedResult<SocialConnectionResponse>>>> Followers(Guid userId, [FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse(await _socialService.GetFollowersAsync(userId, page, pageSize, cancellationToken), "Takipciler getirildi");

    [HttpGet("users/{userId:guid}/following")]
    public async Task<ActionResult<ApiResponse<PagedResult<SocialConnectionResponse>>>> Following(Guid userId, [FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse(await _socialService.GetFollowingAsync(userId, page, pageSize, cancellationToken), "Takip edilenler getirildi");

    [HttpGet("suggestions")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ConnectionSuggestionResponse>>>> Suggestions([FromQuery] int limit = 12, CancellationToken cancellationToken = default)
        => OkResponse(await _socialService.GetConnectionSuggestionsAsync(limit, cancellationToken), "Baglanti onerileri getirildi");

    [HttpGet("post-event-connections")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ConnectionSuggestionResponse>>>> PostEventConnections([FromQuery] Guid? eventId = null, [FromQuery] int limit = 12, CancellationToken cancellationToken = default)
        => OkResponse(await _socialService.GetPostEventConnectionsAsync(eventId, limit, cancellationToken), "Etkinlik sonrasi baglantilar getirildi");

    [HttpPost("follow-requests/{requestId:guid}/accept")]
    public async Task<ActionResult<ApiResponse<RelationshipResponse>>> AcceptFollow(Guid requestId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.AcceptFollowRequestAsync(requestId, cancellationToken), "Takip istegi kabul edildi");

    [HttpPost("follow-requests/{requestId:guid}/reject")]
    public async Task<ActionResult<ApiResponse<RelationshipResponse>>> RejectFollow(Guid requestId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.RejectFollowRequestAsync(requestId, cancellationToken), "Takip istegi reddedildi");

    [HttpPost("users/{userId:guid}/block")]
    public async Task<ActionResult<ApiResponse<RelationshipResponse>>> Block(Guid userId, [FromBody] BlockUserRequest request, CancellationToken cancellationToken)
        => OkResponse(await _socialService.BlockAsync(userId, request, cancellationToken), "Kullanici engellendi");

    [HttpDelete("users/{userId:guid}/block")]
    public async Task<ActionResult<ApiResponse<RelationshipResponse>>> Unblock(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.UnblockAsync(userId, cancellationToken), "Engel kaldirildi");

    [HttpGet("blocked-users")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<UserResponse>>>> BlockedUsers(CancellationToken cancellationToken)
        => OkResponse(await _socialService.GetBlockedUsersAsync(cancellationToken), "Engellenen kullanicilar getirildi");

    [HttpGet("feed")]
    public async Task<ActionResult<ApiResponse<PagedResponse<PostResponse>>>> Feed([FromQuery] int page = 1, [FromQuery] int pageSize = 20, [FromQuery] string scope = "network", [FromQuery] string sort = "personalized", [FromQuery] string? category = null, [FromQuery] string? city = null, CancellationToken cancellationToken = default)
        => OkResponse((await _socialService.GetFeedAsync(page, pageSize, scope, sort, category, city, cancellationToken)).ToResponse(), "Feed getirildi");

    [HttpPost("media")]
    [Consumes("multipart/form-data")]
    public async Task<ActionResult<ApiResponse<SocialMediaUploadResponse>>> UploadMedia([FromForm] SocialMediaUploadForm request, CancellationToken cancellationToken)
    {
        var file = request.File;
        var contentType = UploadValidation.NormalizeContentType(file.ContentType);
        var isVideo = contentType.StartsWith("video/", StringComparison.Ordinal);
        var maxBytes = isVideo ? 50L * 1024 * 1024 : 10L * 1024 * 1024;
        var error = await UploadValidation.ValidateAsync(file, maxBytes, UploadValidation.SocialMediaContentTypes, cancellationToken);
        if (error is not null)
        {
            return BadRequest(ApiResponse<SocialMediaUploadResponse>.Fail(error));
        }

        await using var stream = file.OpenReadStream();
        var url = await _fileStorageService.SaveAsync(stream, file.FileName, isVideo ? "social/videos" : "social/images", contentType, cancellationToken);
        return OkResponse(new SocialMediaUploadResponse
        {
            Url = url ?? string.Empty,
            Type = isVideo ? "Video" : "Image",
            ContentType = contentType
        }, "Medya yuklendi");
    }

    [HttpGet("users/{userId:guid}/posts")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<PagedResponse<PostResponse>>>> UserPosts(Guid userId, [FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _socialService.GetUserPostsAsync(userId, page, pageSize, cancellationToken)).ToResponse(), "Gonderiler getirildi");

    [HttpGet("posts/{postId:guid}")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<PostResponse>>> PostDetail(Guid postId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.GetPostByIdAsync(postId, cancellationToken), "Gonderi getirildi");

    [HttpGet("posts/{postId:guid}/comments")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<PagedResponse<PostCommentResponse>>>> PostComments(Guid postId, [FromQuery] int page = 1, [FromQuery] int pageSize = 30, CancellationToken cancellationToken = default)
        => OkResponse((await _socialService.GetPostCommentsAsync(postId, page, pageSize, cancellationToken)).ToResponse(), "Yorumlar getirildi");

    [HttpGet("posts/{postId:guid}/likes")]
    public async Task<ActionResult<ApiResponse<PagedResponse<PostLikeUserResponse>>>> PostLikes(Guid postId, [FromQuery] int page = 1, [FromQuery] int pageSize = 50, CancellationToken cancellationToken = default)
        => OkResponse((await _socialService.GetPostLikesAsync(postId, page, pageSize, cancellationToken)).ToResponse(), "Begeniler getirildi");

    [HttpPost("posts")]
    public async Task<ActionResult<ApiResponse<PostResponse>>> CreatePost([FromBody] CreatePostRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _socialService.CreatePostAsync(request, cancellationToken), "Gonderi olusturuldu");

    [HttpPut("posts/{postId:guid}")]
    public async Task<ActionResult<ApiResponse<PostResponse>>> UpdatePost(Guid postId, [FromBody] UpdatePostRequest request, CancellationToken cancellationToken)
        => OkResponse(await _socialService.UpdatePostAsync(postId, request, cancellationToken), "Gonderi guncellendi");

    [HttpDelete("posts/{postId:guid}")]
    public async Task<ActionResult<ApiResponse<object?>>> DeletePost(Guid postId, CancellationToken cancellationToken)
    {
        await _socialService.DeletePostAsync(postId, cancellationToken);
        return OkResponse<object?>(null, "Gonderi silindi");
    }

    [HttpPost("posts/{postId:guid}/like")]
    public async Task<ActionResult<ApiResponse<PostResponse>>> LikePost(Guid postId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.LikePostAsync(postId, cancellationToken), "Gonderi begenildi");

    [HttpDelete("posts/{postId:guid}/like")]
    public async Task<ActionResult<ApiResponse<PostResponse>>> UnlikePost(Guid postId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.UnlikePostAsync(postId, cancellationToken), "Begeni kaldirildi");

    [HttpPost("posts/{postId:guid}/comments")]
    public async Task<ActionResult<ApiResponse<PostCommentResponse>>> CommentPost(Guid postId, [FromBody] CreatePostCommentRequest request, CancellationToken cancellationToken)
        => OkResponse(await _socialService.CommentPostAsync(postId, request, cancellationToken), "Yorum eklendi");

    [HttpDelete("posts/{postId:guid}/comments/{commentId:guid}")]
    public async Task<ActionResult<ApiResponse<object?>>> DeletePostComment(Guid postId, Guid commentId, CancellationToken cancellationToken)
    {
        await _socialService.DeletePostCommentAsync(postId, commentId, cancellationToken);
        return OkResponse<object?>(null, "Yorum silindi");
    }

    [HttpPost("posts/{postId:guid}/save")]
    public async Task<ActionResult<ApiResponse<PostResponse>>> SavePost(Guid postId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.SavePostAsync(postId, cancellationToken), "Gonderi kaydedildi");

    [HttpDelete("posts/{postId:guid}/save")]
    public async Task<ActionResult<ApiResponse<PostResponse>>> UnsavePost(Guid postId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.UnsavePostAsync(postId, cancellationToken), "Kayit kaldirildi");

    [HttpPost("posts/{postId:guid}/share")]
    public async Task<ActionResult<ApiResponse<PostResponse>>> SharePost(Guid postId, [FromBody] SharePostRequest request, CancellationToken cancellationToken)
        => OkResponse(await _socialService.SharePostAsync(postId, request, cancellationToken), "Gonderi paylasildi");

    [HttpGet("stories")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<StoryResponse>>>> Stories(CancellationToken cancellationToken)
        => OkResponse(await _socialService.GetStoriesAsync(cancellationToken), "Hikayeler getirildi");

    [HttpGet("stories/{storyId:guid}")]
    public async Task<ActionResult<ApiResponse<StoryResponse>>> StoryDetail(Guid storyId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.GetStoryByIdAsync(storyId, cancellationToken), "Hikaye getirildi");

    [HttpPost("stories")]
    public async Task<ActionResult<ApiResponse<StoryResponse>>> CreateStory([FromBody] CreateStoryRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _socialService.CreateStoryAsync(request, cancellationToken), "Hikaye olusturuldu");

    [HttpPost("stories/{storyId:guid}/view")]
    public async Task<ActionResult<ApiResponse<StoryResponse>>> ViewStory(Guid storyId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.ViewStoryAsync(storyId, cancellationToken), "Hikaye goruldu");

    [HttpPost("stories/{storyId:guid}/reaction")]
    public async Task<ActionResult<ApiResponse<StoryResponse>>> ReactStory(Guid storyId, [FromBody] ReactStoryRequest request, CancellationToken cancellationToken)
        => OkResponse(await _socialService.ReactStoryAsync(storyId, request, cancellationToken), "Hikaye reaction kaydedildi");

    [HttpPost("stories/{storyId:guid}/reply")]
    public async Task<ActionResult<ApiResponse<ChatRoomDetailResponse>>> ReplyStory(Guid storyId, [FromBody] ReplyStoryRequest request, CancellationToken cancellationToken)
        => OkResponse(await _socialService.ReplyStoryAsync(storyId, request, cancellationToken), "Hikaye cevabi gonderildi");

    [HttpGet("clubs")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<PagedResponse<ClubResponse>>>> Clubs([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _socialService.GetClubsAsync(page, pageSize, cancellationToken)).ToResponse(), "Kulupler getirildi");

    [HttpGet("clubs/{clubId:guid}")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<ClubResponse>>> ClubDetail(Guid clubId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.GetClubByIdAsync(clubId, cancellationToken), "Kulup getirildi");

    [HttpPost("clubs")]
    public async Task<ActionResult<ApiResponse<ClubResponse>>> CreateClub([FromBody] CreateClubRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _socialService.CreateClubAsync(request, cancellationToken), "Kulup olusturuldu");

    [HttpPost("clubs/{clubId:guid}/follow")]
    public async Task<ActionResult<ApiResponse<ClubResponse>>> FollowClub(Guid clubId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.FollowClubAsync(clubId, cancellationToken), "Kulup takip edildi");

    [HttpDelete("clubs/{clubId:guid}/follow")]
    public async Task<ActionResult<ApiResponse<ClubResponse>>> UnfollowClub(Guid clubId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.UnfollowClubAsync(clubId, cancellationToken), "Kulup takibi birakildi");

    [HttpPut("clubs/{clubId:guid}/favorite")]
    public async Task<ActionResult<ApiResponse<ClubResponse>>> FavoriteClub(Guid clubId, [FromQuery] bool enabled = true, CancellationToken cancellationToken = default)
        => OkResponse(await _socialService.SetClubFavoriteAsync(clubId, enabled, cancellationToken), enabled ? "Kulup favorilere eklendi" : "Kulup favorilerden cikarildi");

    [HttpPost("clubs/{clubId:guid}/join-request")]
    public async Task<ActionResult<ApiResponse<ClubResponse>>> JoinClub(Guid clubId, [FromBody] CreateClubJoinRequest request, CancellationToken cancellationToken)
        => OkResponse(await _socialService.RequestClubMembershipAsync(clubId, request, cancellationToken), "Kulup uyelik islemi tamamlandi");

    [HttpGet("clubs/{clubId:guid}/join-requests")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ClubJoinRequestResponse>>>> ClubJoinRequests(Guid clubId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.GetClubJoinRequestsAsync(clubId, cancellationToken), "Kulup uyelik istekleri getirildi");

    [HttpPost("clubs/{clubId:guid}/join-requests/{requestId:guid}/approve")]
    public async Task<ActionResult<ApiResponse<ClubResponse>>> ApproveClubJoinRequest(Guid clubId, Guid requestId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.ApproveClubJoinRequestAsync(clubId, requestId, cancellationToken), "Kulup uyelik istegi kabul edildi");

    [HttpPost("clubs/{clubId:guid}/join-requests/{requestId:guid}/reject")]
    public async Task<ActionResult<ApiResponse<ClubResponse>>> RejectClubJoinRequest(Guid clubId, Guid requestId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.RejectClubJoinRequestAsync(clubId, requestId, cancellationToken), "Kulup uyelik istegi reddedildi");

    [HttpPut("clubs/{clubId:guid}/members/{userId:guid}/role")]
    public async Task<ActionResult<ApiResponse<ClubResponse>>> UpdateClubMemberRole(Guid clubId, Guid userId, [FromBody] UpdateClubMemberRoleRequest request, CancellationToken cancellationToken)
        => OkResponse(await _socialService.UpdateClubMemberRoleAsync(clubId, userId, request, cancellationToken), "Kulup uye rolu guncellendi");

    [HttpDelete("clubs/{clubId:guid}/members/{userId:guid}")]
    public async Task<ActionResult<ApiResponse<ClubResponse>>> RemoveClubMember(Guid clubId, Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.RemoveClubMemberAsync(clubId, userId, cancellationToken), "Kulup uyesi cikarildi");

    [HttpPost("clubs/{clubId:guid}/events/{eventId:guid}/reminder")]
    public async Task<ActionResult<ApiResponse<ClubEventReminderResponse>>> SendClubEventReminder(Guid clubId, Guid eventId, [FromBody] SendClubEventReminderRequest request, CancellationToken cancellationToken)
        => OkResponse(await _socialService.SendClubEventReminderAsync(clubId, eventId, request, cancellationToken), "Etkinlik hatirlatmasi gonderildi");

    [HttpGet("clubs/{clubId:guid}/polls")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ClubPollResponse>>>> ClubPolls(Guid clubId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.GetClubPollsAsync(clubId, cancellationToken), "Kulup anketleri getirildi");

    [HttpPost("clubs/{clubId:guid}/polls")]
    public async Task<ActionResult<ApiResponse<ClubPollResponse>>> CreateClubPoll(Guid clubId, [FromBody] CreateClubPollRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _socialService.CreateClubPollAsync(clubId, request, cancellationToken), "Kulup anketi olusturuldu");

    [HttpPut("clubs/{clubId:guid}/polls/{pollId:guid}/vote")]
    public async Task<ActionResult<ApiResponse<ClubPollResponse>>> VoteClubPoll(Guid clubId, Guid pollId, [FromBody] VoteClubPollRequest request, CancellationToken cancellationToken)
        => OkResponse(await _socialService.VoteClubPollAsync(clubId, pollId, request, cancellationToken), "Anket oyunuz kaydedildi");

    [HttpGet("clubs/{clubId:guid}/album")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ClubAlbumItemResponse>>>> ClubAlbum(Guid clubId, CancellationToken cancellationToken)
        => OkResponse(await _socialService.GetClubAlbumAsync(clubId, cancellationToken), "Kulup albumu getirildi");

    [HttpPost("clubs/{clubId:guid}/album")]
    public async Task<ActionResult<ApiResponse<ClubAlbumItemResponse>>> AddClubAlbumItem(Guid clubId, [FromBody] CreateClubAlbumItemRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _socialService.AddClubAlbumItemAsync(clubId, request, cancellationToken), "Kulup albumune gorsel eklendi");
}
