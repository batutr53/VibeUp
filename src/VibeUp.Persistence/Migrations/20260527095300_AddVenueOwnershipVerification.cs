using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace VibeUp.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddVenueOwnershipVerification : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropIndex(
                name: "IX_Venues_OwnerUserId",
                table: "Venues");

            migrationBuilder.AlterColumn<string>(
                name: "ImageUrl",
                table: "Venues",
                type: "character varying(500)",
                maxLength: 500,
                nullable: true,
                oldClrType: typeof(string),
                oldType: "text",
                oldNullable: true);

            migrationBuilder.AddColumn<int>(
                name: "ApprovalStatus",
                table: "Venues",
                type: "integer",
                nullable: false,
                defaultValue: 1);

            migrationBuilder.AddColumn<DateTime>(
                name: "ApprovedAt",
                table: "Venues",
                type: "timestamp with time zone",
                nullable: true);

            migrationBuilder.AddColumn<Guid>(
                name: "ApprovedByUserId",
                table: "Venues",
                type: "uuid",
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "OwnershipProofFileName",
                table: "Venues",
                type: "character varying(250)",
                maxLength: 250,
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "OwnershipProofUrl",
                table: "Venues",
                type: "character varying(500)",
                maxLength: 500,
                nullable: true);

            migrationBuilder.AddColumn<DateTime>(
                name: "RejectedAt",
                table: "Venues",
                type: "timestamp with time zone",
                nullable: true);

            migrationBuilder.AddColumn<Guid>(
                name: "RejectedByUserId",
                table: "Venues",
                type: "uuid",
                nullable: true);

            migrationBuilder.AddColumn<DateTime>(
                name: "SubmittedForReviewAt",
                table: "Venues",
                type: "timestamp with time zone",
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "VerificationNote",
                table: "Venues",
                type: "character varying(1000)",
                maxLength: 1000,
                nullable: true);

            migrationBuilder.Sql("""
                UPDATE "Venues"
                SET "ApprovalStatus" = 3,
                    "SubmittedForReviewAt" = COALESCE("SubmittedForReviewAt", "CreatedAt"),
                    "ApprovedAt" = COALESCE("ApprovedAt", "CreatedAt"),
                    "OwnershipProofUrl" = COALESCE("OwnershipProofUrl", 'legacy://approved-before-proof-requirement'),
                    "OwnershipProofFileName" = COALESCE("OwnershipProofFileName", 'legacy-approved')
                WHERE "IsActive" = TRUE;
                """);

            migrationBuilder.CreateIndex(
                name: "IX_Venues_ApprovalStatus",
                table: "Venues",
                column: "ApprovalStatus");

            migrationBuilder.CreateIndex(
                name: "IX_Venues_ApprovedByUserId",
                table: "Venues",
                column: "ApprovedByUserId");

            migrationBuilder.CreateIndex(
                name: "IX_Venues_OwnerUserId_ApprovalStatus",
                table: "Venues",
                columns: new[] { "OwnerUserId", "ApprovalStatus" });

            migrationBuilder.CreateIndex(
                name: "IX_Venues_RejectedByUserId",
                table: "Venues",
                column: "RejectedByUserId");

            migrationBuilder.AddForeignKey(
                name: "FK_Venues_Users_ApprovedByUserId",
                table: "Venues",
                column: "ApprovedByUserId",
                principalTable: "Users",
                principalColumn: "Id",
                onDelete: ReferentialAction.SetNull);

            migrationBuilder.AddForeignKey(
                name: "FK_Venues_Users_RejectedByUserId",
                table: "Venues",
                column: "RejectedByUserId",
                principalTable: "Users",
                principalColumn: "Id",
                onDelete: ReferentialAction.SetNull);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_Venues_Users_ApprovedByUserId",
                table: "Venues");

            migrationBuilder.DropForeignKey(
                name: "FK_Venues_Users_RejectedByUserId",
                table: "Venues");

            migrationBuilder.DropIndex(
                name: "IX_Venues_ApprovalStatus",
                table: "Venues");

            migrationBuilder.DropIndex(
                name: "IX_Venues_ApprovedByUserId",
                table: "Venues");

            migrationBuilder.DropIndex(
                name: "IX_Venues_OwnerUserId_ApprovalStatus",
                table: "Venues");

            migrationBuilder.DropIndex(
                name: "IX_Venues_RejectedByUserId",
                table: "Venues");

            migrationBuilder.DropColumn(
                name: "ApprovalStatus",
                table: "Venues");

            migrationBuilder.DropColumn(
                name: "ApprovedAt",
                table: "Venues");

            migrationBuilder.DropColumn(
                name: "ApprovedByUserId",
                table: "Venues");

            migrationBuilder.DropColumn(
                name: "OwnershipProofFileName",
                table: "Venues");

            migrationBuilder.DropColumn(
                name: "OwnershipProofUrl",
                table: "Venues");

            migrationBuilder.DropColumn(
                name: "RejectedAt",
                table: "Venues");

            migrationBuilder.DropColumn(
                name: "RejectedByUserId",
                table: "Venues");

            migrationBuilder.DropColumn(
                name: "SubmittedForReviewAt",
                table: "Venues");

            migrationBuilder.DropColumn(
                name: "VerificationNote",
                table: "Venues");

            migrationBuilder.AlterColumn<string>(
                name: "ImageUrl",
                table: "Venues",
                type: "text",
                nullable: true,
                oldClrType: typeof(string),
                oldType: "character varying(500)",
                oldMaxLength: 500,
                oldNullable: true);

            migrationBuilder.CreateIndex(
                name: "IX_Venues_OwnerUserId",
                table: "Venues",
                column: "OwnerUserId");
        }
    }
}
