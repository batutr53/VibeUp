using VibeUp.Contracts.Common;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
public abstract class BaseApiController : ControllerBase
{
    protected ActionResult<ApiResponse<T>> OkResponse<T>(T data, string message) => Ok(ApiResponse<T>.Ok(data, message));
    protected ActionResult<ApiResponse<T>> CreatedResponse<T>(T data, string message) => StatusCode(StatusCodes.Status201Created, ApiResponse<T>.Ok(data, message));
}
