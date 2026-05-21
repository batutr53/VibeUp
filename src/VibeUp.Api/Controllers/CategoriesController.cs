using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Responses;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[Route("api/categories")]
public sealed class CategoriesController : BaseApiController
{
    private readonly ICategoryService _categoryService;

    public CategoriesController(ICategoryService categoryService)
    {
        _categoryService = categoryService;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<IReadOnlyCollection<CategoryResponse>>>> Get(CancellationToken cancellationToken)
        => OkResponse(await _categoryService.GetAllAsync(cancellationToken), "Liste getirildi");
}
