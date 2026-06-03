using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace VibeUp.Persistence.Migrations
{
    /// <inheritdoc />
    public partial class AddReservationProviderDiagnostics : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<string>(
                name: "FailureReason",
                table: "PaymentTransactions",
                type: "character varying(1000)",
                maxLength: 1000,
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "ProviderResponseJson",
                table: "PaymentTransactions",
                type: "jsonb",
                nullable: true);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropColumn(
                name: "FailureReason",
                table: "PaymentTransactions");

            migrationBuilder.DropColumn(
                name: "ProviderResponseJson",
                table: "PaymentTransactions");
        }
    }
}
