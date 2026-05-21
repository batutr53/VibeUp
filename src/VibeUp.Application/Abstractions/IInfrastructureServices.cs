using VibeUp.Domain.Entities;

namespace VibeUp.Application.Abstractions;

public interface IDateTimeProvider
{
    DateTime UtcNow { get; }
}

public interface IPasswordHasher
{
    string Hash(string password);
    bool Verify(string password, string passwordHash);
}

public interface IJwtTokenService
{
    (string AccessToken, DateTime ExpiresAt) GenerateAccessToken(User user);
    string GenerateRefreshToken();
}

public interface IFileStorageService
{
    Task<string?> SaveAsync(Stream stream, string fileName, CancellationToken cancellationToken = default);
}

public interface INotificationSender
{
    Task SendAsync(Guid userId, string title, string body, string type, CancellationToken cancellationToken = default);
}
