using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace VibeUp.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddClubOperationsAndModeratorPermissions : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<bool>(
                name: "CanManageEvents",
                table: "ClubMembers",
                type: "boolean",
                nullable: false,
                defaultValue: false);

            migrationBuilder.AddColumn<bool>(
                name: "CanManageMembers",
                table: "ClubMembers",
                type: "boolean",
                nullable: false,
                defaultValue: false);

            migrationBuilder.AddColumn<bool>(
                name: "CanSendAnnouncements",
                table: "ClubMembers",
                type: "boolean",
                nullable: false,
                defaultValue: false);

            migrationBuilder.AddColumn<bool>(
                name: "CanViewAnalytics",
                table: "ClubMembers",
                type: "boolean",
                nullable: false,
                defaultValue: false);

            migrationBuilder.Sql("""
                UPDATE "ClubMembers"
                SET "CanManageEvents" = TRUE,
                    "CanManageMembers" = TRUE,
                    "CanSendAnnouncements" = TRUE,
                    "CanViewAnalytics" = TRUE
                WHERE "Role" IN (1, 2);
                """);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropColumn(
                name: "CanManageEvents",
                table: "ClubMembers");

            migrationBuilder.DropColumn(
                name: "CanManageMembers",
                table: "ClubMembers");

            migrationBuilder.DropColumn(
                name: "CanSendAnnouncements",
                table: "ClubMembers");

            migrationBuilder.DropColumn(
                name: "CanViewAnalytics",
                table: "ClubMembers");
        }
    }
}
