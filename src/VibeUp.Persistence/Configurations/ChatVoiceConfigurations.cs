using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using VibeUp.Domain.Entities;

namespace VibeUp.Persistence.Configurations;

public sealed class ChatVoiceSessionConfiguration : IEntityTypeConfiguration<ChatVoiceSession>
{
    public void Configure(EntityTypeBuilder<ChatVoiceSession> builder)
    {
        builder.HasIndex(x => new { x.ChatRoomId, x.IsActive });
        builder.HasOne(x => x.ChatRoom).WithMany().HasForeignKey(x => x.ChatRoomId);
        builder.HasOne(x => x.StartedByUser).WithMany().HasForeignKey(x => x.StartedByUserId);
    }
}

public sealed class ChatVoiceParticipantConfiguration : IEntityTypeConfiguration<ChatVoiceParticipant>
{
    public void Configure(EntityTypeBuilder<ChatVoiceParticipant> builder)
    {
        builder.HasIndex(x => new { x.ChatVoiceSessionId, x.UserId, x.LeftAt });
        builder.HasOne(x => x.Session).WithMany(x => x.Participants).HasForeignKey(x => x.ChatVoiceSessionId);
        builder.HasOne(x => x.User).WithMany().HasForeignKey(x => x.UserId);
    }
}
