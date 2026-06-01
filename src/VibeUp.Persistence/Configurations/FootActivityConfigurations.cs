using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using VibeUp.Domain.Entities;

namespace VibeUp.Persistence.Configurations;

public sealed class EventFootActivityDetailConfiguration : IEntityTypeConfiguration<EventFootActivityDetail>
{
    public void Configure(EntityTypeBuilder<EventFootActivityDetail> builder)
    {
        builder.Property(x => x.StartLabel).HasMaxLength(200).IsRequired();
        builder.Property(x => x.EndLabel).HasMaxLength(200).IsRequired();
        builder.Property(x => x.PaceLevel).HasMaxLength(50).IsRequired();
        builder.Property(x => x.RulesMarkdown).HasMaxLength(4000);
        builder.Property(x => x.RoutePolyline).HasMaxLength(8000);
        builder.Property(x => x.TotalDistanceKm).HasPrecision(10, 2);
        builder.Property(x => x.StartLatitude).HasPrecision(10, 6);
        builder.Property(x => x.StartLongitude).HasPrecision(10, 6);
        builder.Property(x => x.EndLatitude).HasPrecision(10, 6);
        builder.Property(x => x.EndLongitude).HasPrecision(10, 6);
        builder.HasOne(x => x.Event).WithOne(x => x.FootActivityDetail).HasForeignKey<EventFootActivityDetail>(x => x.EventId);
    }
}

public sealed class EventFootActivityRestStopConfiguration : IEntityTypeConfiguration<EventFootActivityRestStop>
{
    public void Configure(EntityTypeBuilder<EventFootActivityRestStop> builder)
    {
        builder.Property(x => x.Name).HasMaxLength(200).IsRequired();
        builder.Property(x => x.FacilitiesJson).HasMaxLength(1000);
        builder.Property(x => x.Latitude).HasPrecision(10, 6);
        builder.Property(x => x.Longitude).HasPrecision(10, 6);
        builder.HasIndex(x => new { x.FootActivityDetailId, x.OrderIndex }).IsUnique();
        builder.HasOne(x => x.FootActivityDetail).WithMany(x => x.RestStops).HasForeignKey(x => x.FootActivityDetailId);
    }
}

public sealed class EventFootActivityParticipantProfileConfiguration : IEntityTypeConfiguration<EventFootActivityParticipantProfile>
{
    public void Configure(EntityTypeBuilder<EventFootActivityParticipantProfile> builder)
    {
        builder.Property(x => x.FitnessLevel).HasMaxLength(50).IsRequired();
        builder.Property(x => x.PreferredPace).HasMaxLength(50).IsRequired();
        builder.Property(x => x.EmergencyContact).HasMaxLength(50);
        builder.Property(x => x.MedicalNotes).HasMaxLength(500);
        builder.Property(x => x.LastLatitude).HasPrecision(10, 6);
        builder.Property(x => x.LastLongitude).HasPrecision(10, 6);
        builder.HasIndex(x => x.EventParticipantId).IsUnique();
        builder.HasOne(x => x.EventParticipant).WithOne(x => x.FootActivityProfile).HasForeignKey<EventFootActivityParticipantProfile>(x => x.EventParticipantId);
    }
}

public sealed class EventFootActivityLocationPingConfiguration : IEntityTypeConfiguration<EventFootActivityLocationPing>
{
    public void Configure(EntityTypeBuilder<EventFootActivityLocationPing> builder)
    {
        builder.Property(x => x.Latitude).HasPrecision(10, 6);
        builder.Property(x => x.Longitude).HasPrecision(10, 6);
        builder.Property(x => x.SpeedKmh).HasPrecision(8, 2);
        builder.Property(x => x.AccuracyMeters).HasPrecision(8, 2);
        builder.HasIndex(x => new { x.EventId, x.UserId, x.RecordedAt });
    }
}

public sealed class EventFootActivityGeofenceEventConfiguration : IEntityTypeConfiguration<EventFootActivityGeofenceEvent>
{
    public void Configure(EntityTypeBuilder<EventFootActivityGeofenceEvent> builder)
    {
        builder.Property(x => x.EventType).HasMaxLength(50).IsRequired();
        builder.Property(x => x.Latitude).HasPrecision(10, 6);
        builder.Property(x => x.Longitude).HasPrecision(10, 6);
        builder.HasIndex(x => new { x.EventId, x.UserId, x.EventType, x.OccurredAt });
    }
}
