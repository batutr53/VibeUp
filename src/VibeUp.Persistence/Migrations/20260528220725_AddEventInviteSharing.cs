using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace VibeUp.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddEventInviteSharing : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropIndex(
                name: "IX_EventInvitations_EventId_InvitedUserId_Status",
                table: "EventInvitations");

            migrationBuilder.AlterColumn<Guid>(
                name: "InvitedUserId",
                table: "EventInvitations",
                type: "uuid",
                nullable: true,
                oldClrType: typeof(Guid),
                oldType: "uuid");

            migrationBuilder.AddColumn<DateTime>(
                name: "AcceptedAt",
                table: "EventInvitations",
                type: "timestamp with time zone",
                nullable: true);

            migrationBuilder.AddColumn<DateTime>(
                name: "CancelledAt",
                table: "EventInvitations",
                type: "timestamp with time zone",
                nullable: true);

            migrationBuilder.AddColumn<DateTime>(
                name: "DeclinedAt",
                table: "EventInvitations",
                type: "timestamp with time zone",
                nullable: true);

            migrationBuilder.AddColumn<DateTime>(
                name: "ExpiresAt",
                table: "EventInvitations",
                type: "timestamp with time zone",
                nullable: true);

            migrationBuilder.AddColumn<int>(
                name: "InviteType",
                table: "EventInvitations",
                type: "integer",
                nullable: false,
                defaultValue: 0);

            migrationBuilder.AddColumn<string>(
                name: "ShareToken",
                table: "EventInvitations",
                type: "character varying(160)",
                maxLength: 160,
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "ShareUrl",
                table: "EventInvitations",
                type: "character varying(600)",
                maxLength: 600,
                nullable: true);

            migrationBuilder.CreateIndex(
                name: "IX_EventInvitations_EventId",
                table: "EventInvitations",
                column: "EventId");

            migrationBuilder.CreateIndex(
                name: "IX_EventInvitations_EventId_InvitedByUserId_InvitedUserId",
                table: "EventInvitations",
                columns: new[] { "EventId", "InvitedByUserId", "InvitedUserId" },
                unique: true,
                filter: "\"InvitedUserId\" IS NOT NULL");

            migrationBuilder.CreateIndex(
                name: "IX_EventInvitations_ShareToken",
                table: "EventInvitations",
                column: "ShareToken",
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_EventInvitations_Status",
                table: "EventInvitations",
                column: "Status");
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropIndex(
                name: "IX_EventInvitations_EventId",
                table: "EventInvitations");

            migrationBuilder.DropIndex(
                name: "IX_EventInvitations_EventId_InvitedByUserId_InvitedUserId",
                table: "EventInvitations");

            migrationBuilder.DropIndex(
                name: "IX_EventInvitations_ShareToken",
                table: "EventInvitations");

            migrationBuilder.DropIndex(
                name: "IX_EventInvitations_Status",
                table: "EventInvitations");

            migrationBuilder.DropColumn(
                name: "AcceptedAt",
                table: "EventInvitations");

            migrationBuilder.DropColumn(
                name: "CancelledAt",
                table: "EventInvitations");

            migrationBuilder.DropColumn(
                name: "DeclinedAt",
                table: "EventInvitations");

            migrationBuilder.DropColumn(
                name: "ExpiresAt",
                table: "EventInvitations");

            migrationBuilder.DropColumn(
                name: "InviteType",
                table: "EventInvitations");

            migrationBuilder.DropColumn(
                name: "ShareToken",
                table: "EventInvitations");

            migrationBuilder.DropColumn(
                name: "ShareUrl",
                table: "EventInvitations");

            migrationBuilder.AlterColumn<Guid>(
                name: "InvitedUserId",
                table: "EventInvitations",
                type: "uuid",
                nullable: false,
                defaultValue: new Guid("00000000-0000-0000-0000-000000000000"),
                oldClrType: typeof(Guid),
                oldType: "uuid",
                oldNullable: true);

            migrationBuilder.CreateIndex(
                name: "IX_EventInvitations_EventId_InvitedUserId_Status",
                table: "EventInvitations",
                columns: new[] { "EventId", "InvitedUserId", "Status" });
        }
    }
}
