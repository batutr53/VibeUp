using VibeUp.Contracts.Common;

namespace VibeUp.Application.Common.Models;

public sealed class PagedResult<T>
{
    public IReadOnlyCollection<T> Items { get; init; } = Array.Empty<T>();
    public int Page { get; init; }
    public int PageSize { get; init; }
    public int TotalCount { get; init; }
    public int TotalPages => (int)Math.Ceiling(TotalCount / (double)PageSize);
    public bool HasNextPage => Page < TotalPages;
    public bool HasPreviousPage => Page > 1;

    public PagedResponse<T> ToResponse() => new()
    {
        Items = Items,
        Page = Page,
        PageSize = PageSize,
        TotalCount = TotalCount,
        TotalPages = TotalPages,
        HasNextPage = HasNextPage,
        HasPreviousPage = HasPreviousPage
    };
}
