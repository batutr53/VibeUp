using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Authorize(Roles = "Admin")]
[Route("api/admin")]
public sealed class AdminController : BaseApiController
{
    private readonly IAdminService _adminService;
    private readonly ICategoryService _categoryService;

    public AdminController(IAdminService adminService, ICategoryService categoryService)
    {
        _adminService = adminService;
        _categoryService = categoryService;
    }

    [HttpGet("users")]
    public async Task<ActionResult<ApiResponse<PagedResponse<UserResponse>>>> Users([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetUsersAsync(page, pageSize, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("events")]
    public async Task<ActionResult<ApiResponse<PagedResponse<EventListItemResponse>>>> Events([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetEventsAsync(page, pageSize, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("venues")]
    public async Task<ActionResult<ApiResponse<PagedResponse<VenueListItemResponse>>>> Venues(
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        [FromQuery] string? status = null,
        CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetVenuesAsync(page, pageSize, status, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpGet("reservations")]
    public async Task<ActionResult<ApiResponse<PagedResponse<ReservationResponse>>>> Reservations([FromQuery] int page = 1, [FromQuery] int pageSize = 20, CancellationToken cancellationToken = default)
        => OkResponse((await _adminService.GetReservationsAsync(page, pageSize, cancellationToken)).ToResponse(), "Liste getirildi");

    [HttpPost("venues/{id:guid}/approve")]
    public async Task<ActionResult<ApiResponse<object?>>> ApproveVenue(Guid id, CancellationToken cancellationToken)
    {
        await _adminService.ApproveVenueAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Mekan onaylandi");
    }

    [HttpPost("venues/{id:guid}/reject")]
    public async Task<ActionResult<ApiResponse<object?>>> RejectVenue(Guid id, [FromBody] RejectVenueRequest request, CancellationToken cancellationToken)
    {
        await _adminService.RejectVenueAsync(id, request, cancellationToken);
        return OkResponse<object?>(null, "Mekan reddedildi");
    }

    [HttpPost("users/{id:guid}/block")]
    public async Task<ActionResult<ApiResponse<object?>>> BlockUser(Guid id, CancellationToken cancellationToken)
    {
        await _adminService.BlockUserAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Kullanici bloklandi");
    }

    [HttpGet("categories")]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<AdminCategoryResponse>>>> Categories(CancellationToken cancellationToken)
        => OkResponse(await _categoryService.GetAllForAdminAsync(cancellationToken), "Kategoriler getirildi");

    [HttpPost("categories")]
    public async Task<ActionResult<ApiResponse<AdminCategoryResponse>>> CreateCategory([FromBody] CreateCategoryRequest request, CancellationToken cancellationToken)
        => OkResponse(await _categoryService.CreateAsync(request, cancellationToken), "Kategori olusturuldu");

    [HttpPut("categories/{id:guid}")]
    public async Task<ActionResult<ApiResponse<AdminCategoryResponse>>> UpdateCategory(Guid id, [FromBody] UpdateCategoryRequest request, CancellationToken cancellationToken)
        => OkResponse(await _categoryService.UpdateAsync(id, request, cancellationToken), "Kategori guncellendi");

    [HttpPost("categories/{id:guid}/deactivate")]
    public async Task<ActionResult<ApiResponse<object?>>> DeactivateCategory(Guid id, CancellationToken cancellationToken)
    {
        await _categoryService.DeactivateAsync(id, cancellationToken);
        return OkResponse<object?>(null, "Kategori pasiflestirildi");
    }
}
