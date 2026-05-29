using System.Net;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Contracts.Common;

namespace VibeUp.Api.Middlewares;

public sealed class GlobalExceptionMiddleware
{
    private readonly RequestDelegate _next;
    private readonly ILogger<GlobalExceptionMiddleware> _logger;
    private readonly IHostEnvironment _environment;

    public GlobalExceptionMiddleware(RequestDelegate next, ILogger<GlobalExceptionMiddleware> logger, IHostEnvironment environment)
    {
        _next = next;
        _logger = logger;
        _environment = environment;
    }

    public async Task InvokeAsync(HttpContext context)
    {
        try
        {
            await _next(context);
        }
        catch (Exception exception)
        {
            _logger.LogError(exception, "Unhandled exception");
            await WriteResponseAsync(context, exception);
        }
    }

    private Task WriteResponseAsync(HttpContext context, Exception exception)
    {
        var (statusCode, message, errors) = exception switch
        {
            ValidationException ex => (HttpStatusCode.BadRequest, "Validasyon hatasi", ex.Errors),
            BusinessException ex => (HttpStatusCode.BadRequest, ex.Message, Array.Empty<string>()),
            UnauthorizedException ex => (HttpStatusCode.Unauthorized, ex.Message, Array.Empty<string>()),
            ForbiddenException ex => (HttpStatusCode.Forbidden, ex.Message, Array.Empty<string>()),
            PremiumException ex => (HttpStatusCode.Forbidden, ex.Message, Array.Empty<string>()),
            NotFoundException ex => (HttpStatusCode.NotFound, ex.Message, Array.Empty<string>()),
            _ => (HttpStatusCode.InternalServerError, "Sunucu hatasi", _environment.IsDevelopment() ? new[] { exception.Message } : Array.Empty<string>())
        };

        context.Response.StatusCode = (int)statusCode;
        context.Response.ContentType = "application/json";
        if (exception is PremiumException premiumEx)
        {
            return context.Response.WriteAsJsonAsync(ApiResponse<object?>.Fail(premiumEx.Message, errors, premiumEx.ErrorCode, premiumEx.Paywall));
        }

        return context.Response.WriteAsJsonAsync(ApiResponse<object?>.Fail(message, errors));
    }
}
