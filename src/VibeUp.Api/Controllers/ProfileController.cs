using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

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

    [HttpPut("me")]
    public async Task<ActionResult<ApiResponse<UserResponse>>> UpdateMe([FromBody] UpdateProfileRequest request, CancellationToken cancellationToken)
        => OkResponse(await _profileService.UpdateMyProfileAsync(request, cancellationToken), "Profil guncellendi");

    [HttpPost("avatar")]
    [Consumes("multipart/form-data")]
    public async Task<ActionResult<ApiResponse<UserResponse>>> UpdateAvatar([FromForm] ProfileImageUploadForm request, CancellationToken cancellationToken)
    {
        var file = request.File;
        using var stream = file.OpenReadStream();
        return OkResponse(await _profileService.UpdateAvatarAsync(stream, file.FileName, file.ContentType, cancellationToken), "Profil fotografi guncellendi");
    }

    [HttpPost("cover")]
    [Consumes("multipart/form-data")]
    public async Task<ActionResult<ApiResponse<UserResponse>>> UpdateCover([FromForm] ProfileImageUploadForm request, CancellationToken cancellationToken)
    {
        var file = request.File;
        using var stream = file.OpenReadStream();
        return OkResponse(await _profileService.UpdateCoverAsync(stream, file.FileName, file.ContentType, cancellationToken), "Kapak fotografi guncellendi");
    }

    [HttpPut("privacy")]
    public async Task<ActionResult<ApiResponse<UserResponse>>> UpdatePrivacy([FromBody] UpdatePrivacySettingsRequest request, CancellationToken cancellationToken)
        => OkResponse(await _profileService.UpdatePrivacyAsync(request, cancellationToken), "Gizlilik ayarlari guncellendi");

    [HttpGet("{userId:guid}")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<UserResponse>>> GetById(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _profileService.GetByIdAsync(userId, cancellationToken), "Profil getirildi");

    [HttpGet("search")]
    public async Task<ActionResult<ApiResponse<PagedResponse<UserResponse>>>> Search(
        [FromQuery] string? query,
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        CancellationToken cancellationToken = default)
        => OkResponse((await _profileService.SearchAsync(query, page, pageSize, cancellationToken)).ToResponse(), "Kullanicilar listelendi");
}
