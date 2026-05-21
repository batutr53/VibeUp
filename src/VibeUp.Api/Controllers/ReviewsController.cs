using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Route("api/reviews")]
public sealed class ReviewsController : BaseApiController
{
    private readonly IReviewService _reviewService;

    public ReviewsController(IReviewService reviewService)
    {
        _reviewService = reviewService;
    }

    [Authorize]
    [HttpPost]
    public async Task<ActionResult<ApiResponse<ReviewResponse>>> Create([FromBody] CreateReviewRequest request, CancellationToken cancellationToken)
        => CreatedResponse(await _reviewService.CreateAsync(request, cancellationToken), "Yorum olusturuldu");

    [HttpGet("user/{userId:guid}")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ReviewResponse>>>> UserReviews(Guid userId, CancellationToken cancellationToken)
        => OkResponse(await _reviewService.GetUserReviewsAsync(userId, cancellationToken), "Liste getirildi");

    [HttpGet("venue/{venueId:guid}")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<ReviewResponse>>>> VenueReviews(Guid venueId, CancellationToken cancellationToken)
        => OkResponse(await _reviewService.GetVenueReviewsAsync(venueId, cancellationToken), "Liste getirildi");
}
