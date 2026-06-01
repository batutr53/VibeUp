using VibeUp.Domain.Common;

namespace VibeUp.Domain.Entities;

public sealed class ChatVoiceSession : AuditableEntity
{
    public Guid ChatRoomId { get; set; }
    public Guid StartedByUserId { get; set; }
    public DateTime StartedAt { get; set; }
    public DateTime? EndedAt { get; set; }
    public bool IsActive { get; set; } = true;
    public int MaxParticipants { get; set; }

    public ChatRoom ChatRoom { get; set; } = null!;
    public User StartedByUser { get; set; } = null!;
    public ICollection<ChatVoiceParticipant> Participants { get; set; } = new List<ChatVoiceParticipant>();
}

public sealed class ChatVoiceParticipant : AuditableEntity
{
    public Guid ChatVoiceSessionId { get; set; }
    public Guid UserId { get; set; }
    public DateTime JoinedAt { get; set; }
    public DateTime? LeftAt { get; set; }

    public ChatVoiceSession Session { get; set; } = null!;
    public User User { get; set; } = null!;
}
