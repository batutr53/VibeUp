namespace VibeUp.Contracts.Common;

public class ApiResponse<T>
{
    public bool Success { get; set; }
    public string Message { get; set; } = string.Empty;
    public T? Data { get; set; }
    public IReadOnlyCollection<string>? Errors { get; set; }

    public static ApiResponse<T> Ok(T data, string message) => new()
    {
        Success = true,
        Message = message,
        Data = data
    };

    public static ApiResponse<T> Fail(string message, IReadOnlyCollection<string>? errors = null) => new()
    {
        Success = false,
        Message = message,
        Errors = errors,
        Data = default
    };
}

public class PagedResponse<T>
{
    public IReadOnlyCollection<T> Items { get; set; } = Array.Empty<T>();
    public int Page { get; set; }
    public int PageSize { get; set; }
    public int TotalCount { get; set; }
    public int TotalPages { get; set; }
    public bool HasNextPage { get; set; }
    public bool HasPreviousPage { get; set; }
}

public sealed class ErrorResponse : ApiResponse<object?>
{
}
