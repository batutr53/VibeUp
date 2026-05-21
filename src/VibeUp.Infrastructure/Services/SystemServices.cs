using VibeUp.Application.Abstractions;

namespace VibeUp.Infrastructure.Services;

public sealed class DateTimeProvider : IDateTimeProvider
{
    public DateTime UtcNow => DateTime.UtcNow;
}

public sealed class LocalPlaceholderFileStorageService : IFileStorageService
{
    public Task<string?> SaveAsync(Stream stream, string fileName, CancellationToken cancellationToken = default)
        => Task.FromResult<string?>($"/uploads/{fileName}");
}

public sealed class NotificationSender : INotificationSender
{
    public Task SendAsync(Guid userId, string title, string body, string type, CancellationToken cancellationToken = default)
        => Task.CompletedTask;
}
