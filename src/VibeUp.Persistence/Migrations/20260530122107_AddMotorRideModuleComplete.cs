using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace VibeUp.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddMotorRideModuleComplete : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.CreateTable(
                name: "EventMotorRideDetails",
                columns: table => new
                {
                    Id = table.Column<Guid>(type: "uuid", nullable: false),
                    EventId = table.Column<Guid>(type: "uuid", nullable: false),
                    MaxRiders = table.Column<int>(type: "integer", nullable: false),
                    MaxTotalPeople = table.Column<int>(type: "integer", nullable: false),
                    MaxPillionPerBike = table.Column<int>(type: "integer", nullable: false),
                    MinGroupSizeToStart = table.Column<int>(type: "integer", nullable: false),
                    MinEngineCc = table.Column<int>(type: "integer", nullable: true),
                    MaxEngineCc = table.Column<int>(type: "integer", nullable: true),
                    AllowedBikeTypesJson = table.Column<string>(type: "character varying(2000)", maxLength: 2000, nullable: false),
                    PaceLevel = table.Column<string>(type: "character varying(50)", maxLength: 50, nullable: false),
                    FormationRule = table.Column<string>(type: "character varying(50)", maxLength: 50, nullable: false),
                    RequireFullLicense = table.Column<bool>(type: "boolean", nullable: false),
                    RequireHelmetIntercom = table.Column<bool>(type: "boolean", nullable: false),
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
                    table.PrimaryKey("PK_EventMotorRideDetails", x => x.Id);
                    table.ForeignKey(
                        name: "FK_EventMotorRideDetails_Events_EventId",
                        column: x => x.EventId,
                        principalTable: "Events",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "EventMotorRideGeofenceEvents",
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
                    table.PrimaryKey("PK_EventMotorRideGeofenceEvents", x => x.Id);
                });

            migrationBuilder.CreateTable(
                name: "EventMotorRideLocationPings",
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
                    table.PrimaryKey("PK_EventMotorRideLocationPings", x => x.Id);
                });

            migrationBuilder.CreateTable(
                name: "EventMotorRideParticipantProfiles",
                columns: table => new
                {
                    Id = table.Column<Guid>(type: "uuid", nullable: false),
                    EventParticipantId = table.Column<Guid>(type: "uuid", nullable: false),
                    MotorcycleBrand = table.Column<string>(type: "character varying(100)", maxLength: 100, nullable: false),
                    MotorcycleModel = table.Column<string>(type: "character varying(100)", maxLength: 100, nullable: false),
                    EngineCc = table.Column<int>(type: "integer", nullable: false),
                    BikeType = table.Column<string>(type: "character varying(50)", maxLength: 50, nullable: false),
                    PillionCount = table.Column<int>(type: "integer", nullable: false),
                    PillionNames = table.Column<string>(type: "character varying(200)", maxLength: 200, nullable: true),
                    ExperienceYears = table.Column<int>(type: "integer", nullable: false),
                    HasIntercom = table.Column<bool>(type: "boolean", nullable: false),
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
                    table.PrimaryKey("PK_EventMotorRideParticipantProfiles", x => x.Id);
                    table.ForeignKey(
                        name: "FK_EventMotorRideParticipantProfiles_EventParticipants_EventPa~",
                        column: x => x.EventParticipantId,
                        principalTable: "EventParticipants",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "UserRideBonds",
                columns: table => new
                {
                    Id = table.Column<Guid>(type: "uuid", nullable: false),
                    EventId = table.Column<Guid>(type: "uuid", nullable: false),
                    UserAId = table.Column<Guid>(type: "uuid", nullable: false),
                    UserBId = table.Column<Guid>(type: "uuid", nullable: false),
                    BondScore = table.Column<int>(type: "integer", nullable: false),
                    CompletedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: false),
                    CreatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: false),
                    UpdatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    DeletedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    CreatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    UpdatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    IsDeleted = table.Column<bool>(type: "boolean", nullable: false)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_UserRideBonds", x => x.Id);
                    table.ForeignKey(
                        name: "FK_UserRideBonds_Events_EventId",
                        column: x => x.EventId,
                        principalTable: "Events",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Restrict);
                    table.ForeignKey(
                        name: "FK_UserRideBonds_Users_UserAId",
                        column: x => x.UserAId,
                        principalTable: "Users",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Restrict);
                    table.ForeignKey(
                        name: "FK_UserRideBonds_Users_UserBId",
                        column: x => x.UserBId,
                        principalTable: "Users",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Restrict);
                });

            migrationBuilder.CreateTable(
                name: "EventMotorRideRestStops",
                columns: table => new
                {
                    Id = table.Column<Guid>(type: "uuid", nullable: false),
                    MotorRideDetailId = table.Column<Guid>(type: "uuid", nullable: false),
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
                    table.PrimaryKey("PK_EventMotorRideRestStops", x => x.Id);
                    table.ForeignKey(
                        name: "FK_EventMotorRideRestStops_EventMotorRideDetails_MotorRideDeta~",
                        column: x => x.MotorRideDetailId,
                        principalTable: "EventMotorRideDetails",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateIndex(
                name: "IX_EventMotorRideDetails_EventId",
                table: "EventMotorRideDetails",
                column: "EventId",
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_EventMotorRideGeofenceEvents_EventId_UserId_EventType_Occur~",
                table: "EventMotorRideGeofenceEvents",
                columns: new[] { "EventId", "UserId", "EventType", "OccurredAt" });

            migrationBuilder.CreateIndex(
                name: "IX_EventMotorRideLocationPings_EventId_UserId_RecordedAt",
                table: "EventMotorRideLocationPings",
                columns: new[] { "EventId", "UserId", "RecordedAt" });

            migrationBuilder.CreateIndex(
                name: "IX_EventMotorRideParticipantProfiles_EventParticipantId",
                table: "EventMotorRideParticipantProfiles",
                column: "EventParticipantId",
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_EventMotorRideRestStops_MotorRideDetailId_OrderIndex",
                table: "EventMotorRideRestStops",
                columns: new[] { "MotorRideDetailId", "OrderIndex" },
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_UserRideBonds_EventId_UserAId_UserBId",
                table: "UserRideBonds",
                columns: new[] { "EventId", "UserAId", "UserBId" },
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_UserRideBonds_UserAId",
                table: "UserRideBonds",
                column: "UserAId");

            migrationBuilder.CreateIndex(
                name: "IX_UserRideBonds_UserBId",
                table: "UserRideBonds",
                column: "UserBId");
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropTable(
                name: "EventMotorRideGeofenceEvents");

            migrationBuilder.DropTable(
                name: "EventMotorRideLocationPings");

            migrationBuilder.DropTable(
                name: "EventMotorRideParticipantProfiles");

            migrationBuilder.DropTable(
                name: "EventMotorRideRestStops");

            migrationBuilder.DropTable(
                name: "UserRideBonds");

            migrationBuilder.DropTable(
                name: "EventMotorRideDetails");
        }
    }
}
