using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using VibeUp.Application.Services;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;

namespace VibeUp.Api.Controllers;

[Authorize]
[Route("api/stories")]
public sealed class StoriesController : BaseApiController
{
    private readonly IStoryService _storyService;

    public StoriesController(IStoryService storyService)
    {
        _storyService = storyService;
    }

    [HttpPost]
    public async Task<ActionResult<ApiResponse<StoryResponse>>> Create([FromBody] CreateStoryRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _storyService.CreateStoryAsync(request, cancellationToken), "Hikaye olusturuldu");

    [HttpGet("feed")]
    public async Task<ActionResult<ApiResponse<StoryFeedResponse>>> Feed([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse(await _storyService.GetStoryFeedAsync(page, pageSize, cancellationToken), "Hikaye akisi getirildi");

    [HttpGet("me")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<StoryResponse>>>> MyStories(CancellationToken cancellationToken)
        => OkResponse(await _storyService.GetMyActiveStoriesAsync(cancellationToken), "Hikayelerim getirildi");

    [HttpGet("{storyId:guid}")]
    public async Task<ActionResult<ApiResponse<StoryResponse>>> Detail(Guid storyId, CancellationToken cancellationToken)
        => OkResponse(await _storyService.GetStoryByIdAsync(storyId, cancellationToken), "Hikaye getirildi");

    [HttpDelete("{storyId:guid}")]
    public async Task<ActionResult<ApiResponse<object>>> Delete(Guid storyId, CancellationToken cancellationToken)
    {
        await _storyService.DeleteStoryAsync(storyId, cancellationToken);
        return OkResponse<object>(null!, "Hikaye silindi");
    }

    [HttpPost("{storyId:guid}/view")]
    public async Task<ActionResult<ApiResponse<StoryResponse>>> View(Guid storyId, CancellationToken cancellationToken)
        => OkResponse(await _storyService.MarkStoryViewedAsync(storyId, cancellationToken), "Hikaye goruldu");

    [HttpGet("{storyId:guid}/views")]
    public async Task<ActionResult<ApiResponse<StoryViewersResponse>>> Viewers(Guid storyId, [FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse(await _storyService.GetStoryViewersAsync(storyId, page, pageSize, cancellationToken), "Goruntuleyenler getirildi");

    [HttpPost("{storyId:guid}/reaction")]
    public async Task<ActionResult<ApiResponse<StoryResponse>>> Reaction(Guid storyId, [FromBody] ReactStoryRequest request, CancellationToken cancellationToken)
        => OkResponse(await _storyService.ReactToStoryAsync(storyId, request, cancellationToken), "Tepki kaydedildi");

    [HttpPost("{storyId:guid}/reply")]
    public async Task<ActionResult<ApiResponse<StoryReplyResultResponse>>> Reply(Guid storyId, [FromBody] ReplyStoryRequest request, CancellationToken cancellationToken)
        => OkResponse(await _storyService.ReplyToStoryAsync(storyId, request, cancellationToken), "Hikaye cevabi gonderildi");
}

[Authorize]
[Route("api/users")]
public sealed class UserStoriesController : BaseApiController
{
    private readonly IStoryService _storyService;

    public UserStoriesController(IStoryService storyService)
    {
        _storyService = storyService;
    }

    [HttpGet("{userId:guid}/stories")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<StoryResponse>>>> UserStories(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _storyService.GetUserStoriesAsync(userId, cancellationToken), "Kullanici hikayeleri getirildi");
}
