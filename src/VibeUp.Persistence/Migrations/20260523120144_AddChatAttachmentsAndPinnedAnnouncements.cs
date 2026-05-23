using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace VibeUp.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddChatAttachmentsAndPinnedAnnouncements : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<DateTime>(
                name: "PinnedAt",
                table: "ChatRooms",
                type: "timestamp with time zone",
                nullable: true);

            migrationBuilder.AddColumn<Guid>(
                name: "PinnedByUserId",
                table: "ChatRooms",
                type: "uuid",
                nullable: true);

            migrationBuilder.AddColumn<Guid>(
                name: "PinnedMessageId",
                table: "ChatRooms",
                type: "uuid",
                nullable: true);

            migrationBuilder.CreateIndex(
                name: "IX_ChatRooms_PinnedByUserId",
                table: "ChatRooms",
                column: "PinnedByUserId");

            migrationBuilder.CreateIndex(
                name: "IX_ChatRooms_PinnedMessageId",
                table: "ChatRooms",
                column: "PinnedMessageId");

            migrationBuilder.AddForeignKey(
                name: "FK_ChatRooms_ChatMessages_PinnedMessageId",
                table: "ChatRooms",
                column: "PinnedMessageId",
                principalTable: "ChatMessages",
                principalColumn: "Id",
                onDelete: ReferentialAction.SetNull);

            migrationBuilder.AddForeignKey(
                name: "FK_ChatRooms_Users_PinnedByUserId",
                table: "ChatRooms",
                column: "PinnedByUserId",
                principalTable: "Users",
                principalColumn: "Id",
                onDelete: ReferentialAction.SetNull);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_ChatRooms_ChatMessages_PinnedMessageId",
                table: "ChatRooms");

            migrationBuilder.DropForeignKey(
                name: "FK_ChatRooms_Users_PinnedByUserId",
                table: "ChatRooms");

            migrationBuilder.DropIndex(
                name: "IX_ChatRooms_PinnedByUserId",
                table: "ChatRooms");

            migrationBuilder.DropIndex(
                name: "IX_ChatRooms_PinnedMessageId",
                table: "ChatRooms");

            migrationBuilder.DropColumn(
                name: "PinnedAt",
                table: "ChatRooms");

            migrationBuilder.DropColumn(
                name: "PinnedByUserId",
                table: "ChatRooms");

            migrationBuilder.DropColumn(
                name: "PinnedMessageId",
                table: "ChatRooms");
        }
    }
}
