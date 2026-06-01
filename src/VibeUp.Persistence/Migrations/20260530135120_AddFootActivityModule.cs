using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace VibeUp.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddFootActivityModule : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.CreateTable(
                name: "EventFootActivityDetails",
                columns: table => new
                {
                    Id = table.Column<Guid>(type: "uuid", nullable: false),
                    EventId = table.Column<Guid>(type: "uuid", nullable: false),
                    Mode = table.Column<int>(type: "integer", nullable: false),
                    MaxParticipants = table.Column<int>(type: "integer", nullable: false),
                    MinGroupSizeToStart = table.Column<int>(type: "integer", nullable: false),
                    PaceLevel = table.Column<string>(type: "character varying(50)", maxLength: 50, nullable: false),
                    SafetyBriefingRequired = table.Column<bool>(type: "boolean", nullable: false),
                    RulesMarkdown = table.Column<string>(type: "character varying(4000)", maxLength: 4000, nullable: false),
                    StartLatitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: false),
                    StartLongitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: false),
                    StartLabel = table.Column<string>(type: "character varying(200)", maxLength: 200, nullable: false),
                    EndLatitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: false),
                    EndLongitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: false),
                    EndLabel = table.Column<string>(type: "character varying(200)", maxLength: 200, nullable: false),
                    RoutePolyline = table.Column<string>(type: "character varying(8000)", maxLength: 8000, nullable: true),
                    TotalDistanceKm = table.Column<decimal>(type: "numeric(10,2)", precision: 10, scale: 2, nullable: false),
                    EstimatedDurationMinutes = table.Column<int>(type: "integer", nullable: false),
                    SessionStatus = table.Column<int>(type: "integer", nullable: false),
                    SessionStartedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    SessionCompletedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    CreatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: false),
                    UpdatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    DeletedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    CreatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    UpdatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    IsDeleted = table.Column<bool>(type: "boolean", nullable: false)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_EventFootActivityDetails", x => x.Id);
                    table.ForeignKey(
                        name: "FK_EventFootActivityDetails_Events_EventId",
                        column: x => x.EventId,
                        principalTable: "Events",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "EventFootActivityGeofenceEvents",
                columns: table => new
                {
                    Id = table.Column<Guid>(type: "uuid", nullable: false),
                    EventId = table.Column<Guid>(type: "uuid", nullable: false),
                    UserId = table.Column<Guid>(type: "uuid", nullable: false),
                    RestStopId = table.Column<Guid>(type: "uuid", nullable: true),
                    EventType = table.Column<string>(type: "character varying(50)", maxLength: 50, nullable: false),
                    Latitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: false),
                    Longitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: false),
                    OccurredAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: false)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_EventFootActivityGeofenceEvents", x => x.Id);
                });

            migrationBuilder.CreateTable(
                name: "EventFootActivityLocationPings",
                columns: table => new
                {
                    Id = table.Column<Guid>(type: "uuid", nullable: false),
                    EventId = table.Column<Guid>(type: "uuid", nullable: false),
                    UserId = table.Column<Guid>(type: "uuid", nullable: false),
                    Latitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: false),
                    Longitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: false),
                    SpeedKmh = table.Column<decimal>(type: "numeric(8,2)", precision: 8, scale: 2, nullable: true),
                    AccuracyMeters = table.Column<decimal>(type: "numeric(8,2)", precision: 8, scale: 2, nullable: true),
                    RecordedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: false)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_EventFootActivityLocationPings", x => x.Id);
                });

            migrationBuilder.CreateTable(
                name: "EventFootActivityParticipantProfiles",
                columns: table => new
                {
                    Id = table.Column<Guid>(type: "uuid", nullable: false),
                    EventParticipantId = table.Column<Guid>(type: "uuid", nullable: false),
                    FitnessLevel = table.Column<string>(type: "character varying(50)", maxLength: 50, nullable: false),
                    PreferredPace = table.Column<string>(type: "character varying(50)", maxLength: 50, nullable: false),
                    EmergencyContact = table.Column<string>(type: "character varying(50)", maxLength: 50, nullable: true),
                    MedicalNotes = table.Column<string>(type: "character varying(500)", maxLength: 500, nullable: true),
                    GearConfirmed = table.Column<bool>(type: "boolean", nullable: false),
                    BriefingAcknowledged = table.Column<bool>(type: "boolean", nullable: false),
                    LastLatitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: true),
                    LastLongitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: true),
                    LastLocationAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    CurrentRestStopId = table.Column<Guid>(type: "uuid", nullable: true),
                    HasReachedEnd = table.Column<bool>(type: "boolean", nullable: false),
                    CreatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: false),
                    UpdatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    DeletedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    CreatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    UpdatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    IsDeleted = table.Column<bool>(type: "boolean", nullable: false)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_EventFootActivityParticipantProfiles", x => x.Id);
                    table.ForeignKey(
                        name: "FK_EventFootActivityParticipantProfiles_EventParticipants_Even~",
                        column: x => x.EventParticipantId,
                        principalTable: "EventParticipants",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "EventFootActivityRestStops",
                columns: table => new
                {
                    Id = table.Column<Guid>(type: "uuid", nullable: false),
                    FootActivityDetailId = table.Column<Guid>(type: "uuid", nullable: false),
                    OrderIndex = table.Column<int>(type: "integer", nullable: false),
                    Name = table.Column<string>(type: "character varying(200)", maxLength: 200, nullable: false),
                    Latitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: false),
                    Longitude = table.Column<decimal>(type: "numeric(10,6)", precision: 10, scale: 6, nullable: false),
                    GeofenceRadiusMeters = table.Column<int>(type: "integer", nullable: false),
                    PlannedArrivalOffsetMinutes = table.Column<int>(type: "integer", nullable: true),
                    MinStopDurationMinutes = table.Column<int>(type: "integer", nullable: false),
                    FacilitiesJson = table.Column<string>(type: "character varying(1000)", maxLength: 1000, nullable: true),
                    CreatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: false),
                    UpdatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    DeletedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    CreatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    UpdatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    IsDeleted = table.Column<bool>(type: "boolean", nullable: false)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_EventFootActivityRestStops", x => x.Id);
                    table.ForeignKey(
                        name: "FK_EventFootActivityRestStops_EventFootActivityDetails_FootAct~",
                        column: x => x.FootActivityDetailId,
                        principalTable: "EventFootActivityDetails",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateIndex(
                name: "IX_EventFootActivityDetails_EventId",
                table: "EventFootActivityDetails",
                column: "EventId",
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_EventFootActivityGeofenceEvents_EventId_UserId_EventType_Oc~",
                table: "EventFootActivityGeofenceEvents",
                columns: new[] { "EventId", "UserId", "EventType", "OccurredAt" });

            migrationBuilder.CreateIndex(
                name: "IX_EventFootActivityLocationPings_EventId_UserId_RecordedAt",
                table: "EventFootActivityLocationPings",
                columns: new[] { "EventId", "UserId", "RecordedAt" });

            migrationBuilder.CreateIndex(
                name: "IX_EventFootActivityParticipantProfiles_EventParticipantId",
                table: "EventFootActivityParticipantProfiles",
                column: "EventParticipantId",
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_EventFootActivityRestStops_FootActivityDetailId_OrderIndex",
                table: "EventFootActivityRestStops",
                columns: new[] { "FootActivityDetailId", "OrderIndex" },
                unique: true);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropTable(
                name: "EventFootActivityGeofenceEvents");

            migrationBuilder.DropTable(
                name: "EventFootActivityLocationPings");

            migrationBuilder.DropTable(
                name: "EventFootActivityParticipantProfiles");

            migrationBuilder.DropTable(
                name: "EventFootActivityRestStops");

            migrationBuilder.DropTable(
                name: "EventFootActivityDetails");
        }
    }
}
