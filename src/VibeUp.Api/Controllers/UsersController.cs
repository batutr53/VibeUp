using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Route("api/users")]
public sealed class UsersController : BaseApiController
{
    private readonly IProfileService _profileService;

    public UsersController(IProfileService profileService)
    {
        _profileService = profileService;
    }

    [HttpGet("check-username")]
    [AllowAnonymous]
    public async Task<ActionResult<ApiResponse<CheckUsernameResponse>>> CheckUsername([FromQuery] string username, CancellationToken cancellationToken)
        => OkResponse(await _profileService.CheckUsernameAsync(username, cancellationToken), "Kullanici adi kontrol edildi");

    [HttpGet("me/onboarding")]
    [Authorize]
    public async Task<ActionResult<ApiResponse<OnboardingStatusResponse>>> GetOnboarding(CancellationToken cancellationToken)
        => OkResponse(await _profileService.GetOnboardingAsync(cancellationToken), "Onboarding durumu getirildi");

    [HttpPut("me/profile/basic")]
    [Authorize]
    public async Task<ActionResult<ApiResponse<UserResponse>>> UpdateBasicProfile([FromBody] UpdateBasicProfileRequest request, CancellationToken cancellationToken)
        => OkResponse(await _profileService.UpdateBasicProfileAsync(request, cancellationToken), "Temel profil guncellendi");

    [HttpPut("me/interests")]
    [Authorize]
    public async Task<ActionResult<ApiResponse<UserResponse>>> UpdateInterests([FromBody] UpdateInterestsRequest request, CancellationToken cancellationToken)
        => OkResponse(await _profileService.UpdateInterestsAsync(request, cancellationToken), "Ilgi alanlari guncellendi");

    [HttpPut("me/preferences")]
    [Authorize]
    public async Task<ActionResult<ApiResponse<UserResponse>>> UpdatePreferences([FromBody] UpdatePreferencesRequest request, CancellationToken cancellationToken)
        => OkResponse(await _profileService.UpdatePreferencesAsync(request, cancellationToken), "Tercihler guncellendi");

    [HttpPut("me/onboarding/complete")]
    [Authorize]
    public async Task<ActionResult<ApiResponse<OnboardingStatusResponse>>> CompleteOnboarding([FromBody] OnboardingCompleteRequest request, CancellationToken cancellationToken)
        => OkResponse(await _profileService.CompleteOnboardingAsync(request, cancellationToken), "Onboarding tamamlandi");
}
