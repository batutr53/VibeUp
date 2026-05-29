namespace VibeUp.Contracts.Requests;

public sealed class CreateCategoryRequest
{
    public string Name { get; set; } = string.Empty;
    public string? Slug { get; set; }
    public string Type { get; set; } = "Sport";
    public string IconName { get; set; } = string.Empty;
    public int? DisplayOrder { get; set; }
    public bool IsActive { get; set; } = true;
}

public sealed class UpdateCategoryRequest
{
    public string? Name { get; set; }
    public string? Slug { get; set; }
    public string? Type { get; set; }
    public string? IconName { get; set; }
    public int? DisplayOrder { get; set; }
    public bool? IsActive { get; set; }
}
