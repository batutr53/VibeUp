using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class User : AuditableEntity
{
    public string FullName { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public string Phone { get; set; } = string.Empty;
    public string PasswordHash { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string? CoverImageUrl { get; set; }
    public string? Bio { get; set; }
    public string Interests { get; set; } = string.Empty;
    public UserRole Role { get; set; } = UserRole.User;
    public bool IsActive { get; set; } = true;
    public int TrustScore { get; set; } = 80;
    public decimal Rating { get; set; }
    public int JoinedEventCount { get; set; }
    public int CreatedEventCount { get; set; }
    public SocialVisibility ProfileVisibility { get; set; } = SocialVisibility.Public;
    public SocialVisibility JoinedEventsVisibility { get; set; } = SocialVisibility.Public;
    public SocialVisibility CreatedEventsVisibility { get; set; } = SocialVisibility.Public;
    public bool ShowPastEvents { get; set; } = true;
    public bool ShowActiveEvents { get; set; } = true;
    public MessagePermission MessagePermission { get; set; } = MessagePermission.Everyone;

    public ICollection<RefreshToken> RefreshTokens { get; set; } = new List<RefreshToken>();
}

public sealed class RefreshToken : BaseEntity
{
    public Guid UserId { get; set; }
    public string Token { get; set; } = string.Empty;
    public DateTime ExpiresAt { get; set; }
    public DateTime? RevokedAt { get; set; }
    public DateTime CreatedAt { get; set; }
    public bool IsUsed { get; set; }

    public User User { get; set; } = null!;
}
