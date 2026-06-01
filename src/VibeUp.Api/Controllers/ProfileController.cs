using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using VibeUp.Api.Uploads;

namespace VibeUp.Api.Controllers;

[Authorize]
[Route("api/profile")]
public sealed class ProfileController : BaseApiController
{
    public sealed class ProfileImageUploadForm
    {
        public IFormFile File { get; set; } = default!;
    }

    private readonly IProfileService _profileService;

    public ProfileController(IProfileService profileService)
    {
        _profileService = profileService;
    }

    [HttpGet("me")]
    public async Task<ActionResult<ApiResponse<UserResponse>>> GetMe(CancellationToken cancellationToken)
        => OkResponse(await _profileService.GetMyProfileAsync(cancellationToken), "Profil getirildi");

    [HttpGet("me/detail")]
    public async Task<ActionResult<ApiResponse<ProfileDetailResponse>>> GetMyDetail(CancellationToken cancellationToken)
        => OkResponse(await _profileService.GetMyProfileDetailAsync(cancellationToken), "Profil detayi getirildi");

    [HttpGet("me/completion")]
    public async Task<ActionResult<ApiResponse<ProfileCompletionResponse>>> GetMyCompletion(CancellationToken cancellationToken)
        => OkResponse(await _profileService.GetProfileCompletionAsync(cancellationToken), "Profil tamamlama durumu getirildi");

    [HttpPut("me")]
    public async Task<ActionResult<ApiResponse<UserResponse>>> UpdateMe([FromBody] UpdateProfileRequest request, CancellationToken cancellationToken)
        => OkResponse(await _profileService.UpdateMyProfileAsync(request, cancellationToken), "Profil guncellendi");

    [HttpPost("avatar")]
    [Consumes("multipart/form-data")]
    public async Task<ActionResult<ApiResponse<UserResponse>>> UpdateAvatar([FromForm] ProfileImageUploadForm request, CancellationToken cancellationToken)
    {
        var file = request.File;
        var error = await UploadValidation.ValidateAsync(file, 10 * 1024 * 1024, UploadValidation.ImageContentTypes, cancellationToken);
        if (error is not null)
        {
            return BadRequest(ApiResponse<UserResponse>.Fail(error));
        }
        using var stream = file.OpenReadStream();
        return OkResponse(await _profileService.UpdateAvatarAsync(stream, file.FileName, file.ContentType, cancellationToken), "Profil fotografi guncellendi");
    }

    [HttpDelete("avatar")]
    public async Task<ActionResult<ApiResponse<UserResponse>>> RemoveAvatar(CancellationToken cancellationToken)
        => OkResponse(await _profileService.RemoveAvatarAsync(cancellationToken), "Profil fotografi kaldirildi");

    [HttpPost("cover")]
    [Consumes("multipart/form-data")]
    public async Task<ActionResult<ApiResponse<UserResponse>>> UpdateCover([FromForm] ProfileImageUploadForm request, CancellationToken cancellationToken)
    {
        var file = request.File;
        var error = await UploadValidation.ValidateAsync(file, 10 * 1024 * 1024, UploadValidation.ImageContentTypes, cancellationToken);
        if (error is not null)
        {
            return BadRequest(ApiResponse<UserResponse>.Fail(error));
        }
        using var stream = file.OpenReadStream();
        return OkResponse(await _profileService.UpdateCoverAsync(stream, file.FileName, file.ContentType, cancellationToken), "Kapak fotografi guncellendi");
    }

    [HttpDelete("cover")]
    public async Task<ActionResult<ApiResponse<UserResponse>>> RemoveCover(CancellationToken cancellationToken)
        => OkResponse(await _profileService.RemoveCoverAsync(cancellationToken), "Kapak fotografi kaldirildi");

    [HttpPut("privacy")]
    public async Task<ActionResult<ApiResponse<UserResponse>>> UpdatePrivacy([FromBody] UpdatePrivacySettingsRequest request, CancellationToken cancellationToken)
        => OkResponse(await _profileService.UpdatePrivacyAsync(request, cancellationToken), "Gizlilik ayarlari guncellendi");

    [HttpGet("username/{username}")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<ProfileDetailResponse>>> GetByUsername(string username, CancellationToken cancellationToken)
        => OkResponse(await _profileService.GetProfileDetailByUsernameAsync(username, cancellationToken), "Profil getirildi");

    [HttpGet("{userId:guid}")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<UserResponse>>> GetById(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _profileService.GetByIdAsync(userId, cancellationToken), "Profil getirildi");

    [HttpGet("{userId:guid}/detail")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<ProfileDetailResponse>>> GetDetailById(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _profileService.GetProfileDetailAsync(userId, cancellationToken), "Profil detayi getirildi");

    [HttpGet("{userId:guid}/mutual")]
    public async Task<ActionResult<ApiResponse<ProfileMutualSummaryResponse>>> GetMutual(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _profileService.GetProfileMutualAsync(userId, cancellationToken), "Ortak baglantilar getirildi");

    [HttpGet("{userId:guid}/posts")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<PagedResponse<PostResponse>>>> GetPosts(
        Guid userId,
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        CancellationToken cancellationToken = default)
        => OkResponse((await _profileService.GetProfilePostsAsync(userId, page, pageSize, cancellationToken)).ToResponse(), "Profil gonderileri getirildi");

    [HttpGet("{userId:guid}/events")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<ProfileEventsSectionResponse>>> GetEvents(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _profileService.GetProfileEventsAsync(userId, cancellationToken), "Profil etkinlikleri getirildi");

    [HttpGet("{userId:guid}/clubs")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<PagedResponse<ClubResponse>>>> GetClubs(
        Guid userId,
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        CancellationToken cancellationToken = default)
        => OkResponse((await _profileService.GetProfileClubsAsync(userId, page, pageSize, cancellationToken)).ToResponse(), "Profil kulup listesi getirildi");

    [HttpGet("{userId:guid}/badges")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<BadgeResponse>>>> GetBadges(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _profileService.GetProfileBadgesAsync(userId, cancellationToken), "Profil rozetleri getirildi");

    [HttpGet("search")]
    public async Task<ActionResult<ApiResponse<PagedResponse<UserResponse>>>> Search(
        [FromQuery] string? query,
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        CancellationToken cancellationToken = default)
        => OkResponse((await _profileService.SearchAsync(query, page, pageSize, cancellationToken)).ToResponse(), "Kullanicilar listelendi");
}
