using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace VibeUp.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddChatModerationReports : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<Guid>(
                name: "ChatMessageId",
                table: "Complaints",
                type: "uuid",
                nullable: true);

            migrationBuilder.AddColumn<Guid>(
                name: "ChatRoomId",
                table: "Complaints",
                type: "uuid",
                nullable: true);

            migrationBuilder.CreateIndex(
                name: "IX_Complaints_ChatMessageId",
                table: "Complaints",
                column: "ChatMessageId");

            migrationBuilder.CreateIndex(
                name: "IX_Complaints_ChatRoomId",
                table: "Complaints",
                column: "ChatRoomId");

            migrationBuilder.AddForeignKey(
                name: "FK_Complaints_ChatMessages_ChatMessageId",
                table: "Complaints",
                column: "ChatMessageId",
                principalTable: "ChatMessages",
                principalColumn: "Id",
                onDelete: ReferentialAction.SetNull);

            migrationBuilder.AddForeignKey(
                name: "FK_Complaints_ChatRooms_ChatRoomId",
                table: "Complaints",
                column: "ChatRoomId",
                principalTable: "ChatRooms",
                principalColumn: "Id",
                onDelete: ReferentialAction.SetNull);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_Complaints_ChatMessages_ChatMessageId",
                table: "Complaints");

            migrationBuilder.DropForeignKey(
                name: "FK_Complaints_ChatRooms_ChatRoomId",
                table: "Complaints");

            migrationBuilder.DropIndex(
                name: "IX_Complaints_ChatMessageId",
                table: "Complaints");

            migrationBuilder.DropIndex(
                name: "IX_Complaints_ChatRoomId",
                table: "Complaints");

            migrationBuilder.DropColumn(
                name: "ChatMessageId",
                table: "Complaints");

            migrationBuilder.DropColumn(
                name: "ChatRoomId",
                table: "Complaints");
        }
    }
}
