using VibeUp.Domain.Common;
using VibeUp.Domain.Enums;

namespace VibeUp.Domain.Entities;

public sealed class User : AuditableEntity
{
    public string FullName { get; set; } = string.Empty;
    public string FirstName { get; set; } = string.Empty;
    public string LastName { get; set; } = string.Empty;
    public string? Username { get; set; }
    public string Email { get; set; } = string.Empty;
    public string Phone { get; set; } = string.Empty;
    public string PasswordHash { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string? CoverImageUrl { get; set; }
    public string? Bio { get; set; }
    public DateOnly? BirthDate { get; set; }
    public string City { get; set; } = string.Empty;
    public string? District { get; set; }
    public string? Gender { get; set; }
    public string Interests { get; set; } = string.Empty;
    public string ActivityPreferences { get; set; } = string.Empty;
    public string PurposePreferences { get; set; } = string.Empty;
    public string SocialLinks { get; set; } = string.Empty;
    public UserRole Role { get; set; } = UserRole.User;
    public bool IsActive { get; set; } = true;
    public bool IsEmailVerified { get; set; }
    public bool IsPhoneVerified { get; set; }
    public bool IsOnboardingCompleted { get; set; }
    public DateTime? OnboardingCompletedAt { get; set; }
    public DateTime? TermsAcceptedAt { get; set; }
    public DateTime? KvkkAcceptedAt { get; set; }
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
    public SocialVisibility DefaultPostVisibility { get; set; } = SocialVisibility.Public;
    public SocialVisibility DefaultStoryVisibility { get; set; } = SocialVisibility.Public;
    public bool ShowMutualEvents { get; set; } = true;
    public bool ShowOnlineStatus { get; set; } = true;
    public bool ShowReadReceipts { get; set; } = true;

    public ICollection<RefreshToken> RefreshTokens { get; set; } = new List<RefreshToken>();
}

public sealed class UserVerificationCode : AuditableEntity
{
    public Guid UserId { get; set; }
    public string Channel { get; set; } = string.Empty;
    public string Target { get; set; } = string.Empty;
    public string CodeHash { get; set; } = string.Empty;
    public DateTime ExpiresAt { get; set; }
    public DateTime? ConsumedAt { get; set; }
    public DateTime LastSentAt { get; set; }
    public int ResendCount { get; set; }
    public int AttemptCount { get; set; }
    public DateTime? LockedUntil { get; set; }

    public User User { get; set; } = null!;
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
