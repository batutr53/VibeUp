using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace VibeUp.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddStorySystemEnhancements : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<string>(
                name: "ReactionEmoji",
                table: "StoryReactions",
                type: "character varying(16)",
                maxLength: 16,
                nullable: true);

            migrationBuilder.AlterColumn<string>(
                name: "Text",
                table: "Stories",
                type: "character varying(500)",
                maxLength: 500,
                nullable: false,
                oldClrType: typeof(string),
                oldType: "character varying(1000)",
                oldMaxLength: 1000);

            migrationBuilder.AddColumn<string>(
                name: "BackgroundColor",
                table: "Stories",
                type: "character varying(16)",
                maxLength: 16,
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "Caption",
                table: "Stories",
                type: "character varying(250)",
                maxLength: 250,
                nullable: true);

            migrationBuilder.AddColumn<int>(
                name: "DurationSeconds",
                table: "Stories",
                type: "integer",
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "FontStyle",
                table: "Stories",
                type: "character varying(32)",
                maxLength: 32,
                nullable: true);

            migrationBuilder.AddColumn<bool>(
                name: "IsActive",
                table: "Stories",
                type: "boolean",
                nullable: false,
                defaultValue: false);

            migrationBuilder.AddColumn<string>(
                name: "TextColor",
                table: "Stories",
                type: "character varying(16)",
                maxLength: 16,
                nullable: true);

            migrationBuilder.CreateTable(
                name: "StoryCustomViewers",
                columns: table => new
                {
                    Id = table.Column<Guid>(type: "uuid", nullable: false),
                    StoryId = table.Column<Guid>(type: "uuid", nullable: false),
                    ViewerUserId = table.Column<Guid>(type: "uuid", nullable: false),
                    CreatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: false),
                    UpdatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    DeletedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    CreatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    UpdatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    IsDeleted = table.Column<bool>(type: "boolean", nullable: false)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_StoryCustomViewers", x => x.Id);
                    table.ForeignKey(
                        name: "FK_StoryCustomViewers_Stories_StoryId",
                        column: x => x.StoryId,
                        principalTable: "Stories",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                    table.ForeignKey(
                        name: "FK_StoryCustomViewers_Users_ViewerUserId",
                        column: x => x.ViewerUserId,
                        principalTable: "Users",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Restrict);
                });

            migrationBuilder.CreateTable(
                name: "StoryReplies",
                columns: table => new
                {
                    Id = table.Column<Guid>(type: "uuid", nullable: false),
                    StoryId = table.Column<Guid>(type: "uuid", nullable: false),
                    SenderUserId = table.Column<Guid>(type: "uuid", nullable: false),
                    OwnerUserId = table.Column<Guid>(type: "uuid", nullable: false),
                    Message = table.Column<string>(type: "character varying(600)", maxLength: 600, nullable: false),
                    ChatRoomId = table.Column<Guid>(type: "uuid", nullable: true),
                    ChatMessageId = table.Column<Guid>(type: "uuid", nullable: true),
                    CreatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: false),
                    UpdatedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    DeletedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    CreatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    UpdatedByUserId = table.Column<Guid>(type: "uuid", nullable: true),
                    IsDeleted = table.Column<bool>(type: "boolean", nullable: false)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_StoryReplies", x => x.Id);
                    table.ForeignKey(
                        name: "FK_StoryReplies_Stories_StoryId",
                        column: x => x.StoryId,
                        principalTable: "Stories",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                    table.ForeignKey(
                        name: "FK_StoryReplies_Users_OwnerUserId",
                        column: x => x.OwnerUserId,
                        principalTable: "Users",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Restrict);
                    table.ForeignKey(
                        name: "FK_StoryReplies_Users_SenderUserId",
                        column: x => x.SenderUserId,
                        principalTable: "Users",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Restrict);
                });

            migrationBuilder.CreateIndex(
                name: "IX_Stories_AuthorUserId_CreatedAt",
                table: "Stories",
                columns: new[] { "AuthorUserId", "CreatedAt" });

            migrationBuilder.CreateIndex(
                name: "IX_Stories_ExpiresAt_IsActive_IsDeleted",
                table: "Stories",
                columns: new[] { "ExpiresAt", "IsActive", "IsDeleted" });

            migrationBuilder.CreateIndex(
                name: "IX_StoryCustomViewers_StoryId_ViewerUserId",
                table: "StoryCustomViewers",
                columns: new[] { "StoryId", "ViewerUserId" },
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_StoryCustomViewers_ViewerUserId",
                table: "StoryCustomViewers",
                column: "ViewerUserId");

            migrationBuilder.CreateIndex(
                name: "IX_StoryReplies_OwnerUserId",
                table: "StoryReplies",
                column: "OwnerUserId");

            migrationBuilder.CreateIndex(
                name: "IX_StoryReplies_SenderUserId",
                table: "StoryReplies",
                column: "SenderUserId");

            migrationBuilder.CreateIndex(
                name: "IX_StoryReplies_StoryId_SenderUserId",
                table: "StoryReplies",
                columns: new[] { "StoryId", "SenderUserId" });
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropTable(
                name: "StoryCustomViewers");

            migrationBuilder.DropTable(
                name: "StoryReplies");

            migrationBuilder.DropIndex(
                name: "IX_Stories_AuthorUserId_CreatedAt",
                table: "Stories");

            migrationBuilder.DropIndex(
                name: "IX_Stories_ExpiresAt_IsActive_IsDeleted",
                table: "Stories");

            migrationBuilder.DropColumn(
                name: "ReactionEmoji",
                table: "StoryReactions");

            migrationBuilder.DropColumn(
                name: "BackgroundColor",
                table: "Stories");

            migrationBuilder.DropColumn(
                name: "Caption",
                table: "Stories");

            migrationBuilder.DropColumn(
                name: "DurationSeconds",
                table: "Stories");

            migrationBuilder.DropColumn(
                name: "FontStyle",
                table: "Stories");

            migrationBuilder.DropColumn(
                name: "IsActive",
                table: "Stories");

            migrationBuilder.DropColumn(
                name: "TextColor",
                table: "Stories");

            migrationBuilder.AlterColumn<string>(
                name: "Text",
                table: "Stories",
                type: "character varying(1000)",
                maxLength: 1000,
                nullable: false,
                oldClrType: typeof(string),
                oldType: "character varying(500)",
                oldMaxLength: 500);
        }
    }
}
