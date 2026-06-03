using System.Diagnostics;
using System.Text;
using System.Text.Json;
using System.Text.Json.Nodes;

namespace VibeUp.Api.Middlewares;

public sealed class RequestResponseLoggingMiddleware
{
    private static readonly HashSet<string> SensitiveKeys = new(StringComparer.OrdinalIgnoreCase)
    {
        "password",
        "token",
        "refreshToken",
        "accessToken",
        "authorization",
        "apiKey",
        "apiSecret",
        "secret",
        "clientSecret",
        "connectionString",
        "email",
        "emailOrPhone",
        "phone",
        "fullName",
        "firstName",
        "lastName",
        "birthDate",
        "cardHolder",
        "cardNumber",
        "expMonth",
        "expYear",
        "cv2",
        "hash",
        "publicKey",
        "latitude",
        "longitude",
        "address"
    };

    private readonly RequestDelegate _next;
    private readonly ILogger<RequestResponseLoggingMiddleware> _logger;
    private readonly IConfiguration _configuration;

    public RequestResponseLoggingMiddleware(
        RequestDelegate next,
        ILogger<RequestResponseLoggingMiddleware> logger,
        IConfiguration configuration)
    {
        _next = next;
        _logger = logger;
        _configuration = configuration;
    }

    public async Task InvokeAsync(HttpContext context)
    {
        if (!_configuration.GetValue("RequestResponseLogging:Enabled", true))
        {
            await _next(context);
            return;
        }

        var correlationId = EnsureCorrelationId(context);
        var maxBodyLength = _configuration.GetValue("RequestResponseLogging:MaxBodyLength", 4096);

        context.Response.Headers["X-Correlation-Id"] = correlationId;

        var stopwatch = Stopwatch.StartNew();
        var requestBody = await ReadRequestBodyAsync(context, maxBodyLength);
        var requestHeaders = SanitizeHeaders(context.Request.Headers);

        await using var responseBodyStream = new MemoryStream();
        var originalResponseBody = context.Response.Body;
        context.Response.Body = responseBodyStream;

        try
        {
            await _next(context);
        }
        finally
        {
            stopwatch.Stop();

            var responseBody = await ReadResponseBodyAsync(context.Response, responseBodyStream, originalResponseBody, maxBodyLength);
            if (context.Request.Path.Value?.Contains("/trpos", StringComparison.OrdinalIgnoreCase) == true)
            {
                responseBody = "<sensitive TRPOS response body omitted>";
            }

            _logger.LogInformation(
                "HTTP {Method} {Path} responded {StatusCode} in {ElapsedMs} ms | CorrelationId: {CorrelationId} | RequestHeaders: {RequestHeaders} | RequestBody: {RequestBody} | ResponseBody: {ResponseBody}",
                context.Request.Method,
                context.Request.Path,
                context.Response.StatusCode,
                stopwatch.ElapsedMilliseconds,
                correlationId,
                requestHeaders,
                requestBody,
                responseBody);
        }
    }

    private static string EnsureCorrelationId(HttpContext context)
    {
        if (context.Request.Headers.TryGetValue("X-Correlation-Id", out var existingValue)
            && !string.IsNullOrWhiteSpace(existingValue))
        {
            return existingValue.ToString();
        }

        return Guid.NewGuid().ToString("N");
    }

    private static async Task<string> ReadRequestBodyAsync(HttpContext context, int maxBodyLength)
    {
        if (context.Request.Path.Value?.Contains("/trpos", StringComparison.OrdinalIgnoreCase) == true)
        {
            return "<sensitive TRPOS body omitted>";
        }
        if (context.Request.ContentLength is null or 0
            || context.Request.Body.CanSeek == false && context.Request.Body.CanRead == false
            || IsBinaryContentType(context.Request.ContentType))
        {
            return string.Empty;
        }

        context.Request.EnableBuffering();
        context.Request.Body.Position = 0;

        using var reader = new StreamReader(context.Request.Body, Encoding.UTF8, leaveOpen: true);
        var rawBody = await reader.ReadToEndAsync();
        context.Request.Body.Position = 0;

        return SanitizeBody(rawBody, maxBodyLength);
    }

    private static async Task<string> ReadResponseBodyAsync(HttpResponse response, MemoryStream responseBodyStream, Stream originalResponseBody, int maxBodyLength)
    {
        responseBodyStream.Position = 0;
        var rawBody = await new StreamReader(responseBodyStream).ReadToEndAsync();
        responseBodyStream.Position = 0;
        await responseBodyStream.CopyToAsync(originalResponseBody);
        response.Body = originalResponseBody;

        return IsBinaryContentType(response.ContentType)
            ? "<binary body omitted>"
            : SanitizeBody(rawBody, maxBodyLength);
    }

    private static Dictionary<string, string> SanitizeHeaders(IHeaderDictionary headers)
    {
        return headers.ToDictionary(
            pair => pair.Key,
            pair => SensitiveKeys.Contains(pair.Key) ? "***MASKED***" : pair.Value.ToString());
    }

    private static string SanitizeBody(string? rawBody, int maxBodyLength)
    {
        if (string.IsNullOrWhiteSpace(rawBody))
        {
            return string.Empty;
        }

        var sanitized = TrySanitizeJson(rawBody) ?? rawBody;
        return sanitized.Length <= maxBodyLength
            ? sanitized
            : $"{sanitized[..maxBodyLength]}...<truncated>";
    }

    private static bool IsBinaryContentType(string? contentType)
    {
        if (string.IsNullOrWhiteSpace(contentType))
        {
            return false;
        }

        return contentType.StartsWith("image/", StringComparison.OrdinalIgnoreCase)
            || contentType.StartsWith("video/", StringComparison.OrdinalIgnoreCase)
            || contentType.StartsWith("audio/", StringComparison.OrdinalIgnoreCase)
            || contentType.StartsWith("multipart/", StringComparison.OrdinalIgnoreCase)
            || contentType.StartsWith("application/octet-stream", StringComparison.OrdinalIgnoreCase);
    }

    private static string? TrySanitizeJson(string rawBody)
    {
        try
        {
            var node = JsonNode.Parse(rawBody);
            if (node is null)
            {
                return rawBody;
            }

            SanitizeJsonNode(node);
            return node.ToJsonString(new JsonSerializerOptions { WriteIndented = false });
        }
        catch
        {
            return null;
        }
    }

    private static void SanitizeJsonNode(JsonNode node)
    {
        switch (node)
        {
            case JsonObject jsonObject:
                foreach (var property in jsonObject.ToList())
                {
                    if (property.Key is not null && SensitiveKeys.Contains(property.Key))
                    {
                        jsonObject[property.Key] = "***MASKED***";
                        continue;
                    }

                    if (property.Value is not null)
                    {
                        SanitizeJsonNode(property.Value);
                    }
                }
                break;

            case JsonArray jsonArray:
                foreach (var item in jsonArray)
                {
                    if (item is not null)
                    {
                        SanitizeJsonNode(item);
                    }
                }
                break;
        }
    }
}
