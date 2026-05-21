using VibeUp.Contracts.Common;
using Microsoft.AspNetCore.Mvc;

namespace VibeUp.Api.Controllers;

public sealed class HealthController : BaseApiController
{
    [HttpGet("/health")]
    public ActionResult<ApiResponse<object?>> Get()
        => OkResponse<object?>(new { status = "healthy", utcNow = DateTime.UtcNow }, "Servis ayakta");
}
