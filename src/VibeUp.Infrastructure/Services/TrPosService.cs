using System.Globalization;
using System.Net.Http.Json;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using Microsoft.Extensions.Options;
using VibeUp.Application.Abstractions;

namespace VibeUp.Infrastructure.Services;

public sealed class TrPosOptions
{
    public const string SectionName = "TrPos";
    public bool Enabled { get; set; }
    public string BaseUrl { get; set; } = "https://vpostest.trpos.com/Payment/";
    public string ApiKey { get; set; } = string.Empty;
    public string PublicKey { get; set; } = string.Empty;
    public string SecretKey { get; set; } = string.Empty;
    public string ReturnUrl { get; set; } = string.Empty;
}

public sealed class TrPosService : ITrPosService
{
    private readonly IHttpClientFactory _clients;
    private readonly TrPosOptions _options;
    public bool IsEnabled => _options.Enabled && !string.IsNullOrWhiteSpace(_options.ApiKey) && !string.IsNullOrWhiteSpace(_options.PublicKey) && !string.IsNullOrWhiteSpace(_options.SecretKey);
    public string? ConfiguredReturnUrl => string.IsNullOrWhiteSpace(_options.ReturnUrl) ? null : _options.ReturnUrl;

    public TrPosService(IHttpClientFactory clients, IOptions<TrPosOptions> options)
    {
        _clients = clients;
        _options = options.Value;
    }

    public async Task<string> StartPaymentAsync(TrPosStartPayment payment, CancellationToken cancellationToken = default)
    {
        EnsureEnabled();
        var rnd = DateTime.UtcNow.Ticks.ToString(CultureInfo.InvariantCulture);
        var amount = FormatSaleAmount(payment.Amount);
        var values = new Dictionary<string, string>
        {
            ["PublicKey"] = _options.PublicKey, ["ApiKey"] = _options.ApiKey, ["Rnd"] = rnd,
            ["Hash"] = Hash($"{_options.ApiKey}{_options.PublicKey}{rnd}{payment.OrderId}{amount}1"),
            ["StoreType"] = "1", ["TxnType"] = "1", ["CardHolder"] = payment.CardHolder,
            ["CardNumber"] = payment.CardNumber, ["ExpMonth"] = payment.ExpMonth, ["ExpYear"] = payment.ExpYear,
            ["Cv2"] = payment.Cv2, ["Oid"] = payment.OrderId, ["Amount"] = amount,
            ["Installment"] = payment.Installment.ToString(CultureInfo.InvariantCulture), ["Currency"] = "1",
            ["ReturnUrl"] = payment.ReturnUrl, ["UserName"] = payment.UserName, ["UserIP"] = payment.UserIp,
            ["UserPhone"] = payment.UserPhone, ["UserEmail"] = payment.UserEmail,
            ["UserBasket"] = JsonSerializer.Serialize(new[] { new { Name = "VibeUp saha rezervasyon kaporasi", Price = payment.Amount, Quantity = 1 } })
        };
        using var response = await _clients.CreateClient(nameof(TrPosService)).PostAsync(Url("PaymentRequest"), new FormUrlEncodedContent(values), cancellationToken);
        var html = await response.Content.ReadAsStringAsync(cancellationToken);
        if (!response.IsSuccessStatusCode || string.IsNullOrWhiteSpace(html)) throw new InvalidOperationException($"TRPOS odeme sayfasi alinamadi: {(int)response.StatusCode}");
        return html;
    }

    public TrPosCallbackResult ParseAndVerifyCallback(IReadOnlyDictionary<string, string> values)
    {
        EnsureEnabled();
        string Get(string key) => values.TryGetValue(key, out var value) ? value : string.Empty;
        var oid = Get("Oid"); var resultCode = Get("ResultCode"); var amountText = Get("Amount");
        var expected = Hash($"{oid}{_options.PublicKey}{resultCode}{amountText}");
        var receivedHash = Get("Hash");
        var expectedBytes = Encoding.UTF8.GetBytes(expected); var receivedBytes = Encoding.UTF8.GetBytes(receivedHash);
        var valid = !string.IsNullOrWhiteSpace(receivedHash) && expectedBytes.Length == receivedBytes.Length && CryptographicOperations.FixedTimeEquals(expectedBytes, receivedBytes);
        var amount = decimal.TryParse(amountText.Replace(',', '.'), NumberStyles.Number, CultureInfo.InvariantCulture, out var parsed) ? parsed : 0m;
        var sanitized = values
            .Where(x => !SensitiveCallbackKeys.Contains(x.Key))
            .ToDictionary(x => x.Key, x => x.Value, StringComparer.OrdinalIgnoreCase);
        return new(oid, Get("TxnNo"), resultCode, Get("ResultDetail"), amount, valid, JsonSerializer.Serialize(sanitized));
    }

    public async Task<TrPosProviderResult> InquiryAsync(string orderId, CancellationToken cancellationToken = default)
    {
        EnsureEnabled();
        return await PostJsonAsync("TransactionInquiry", new { merchantApiKey = _options.ApiKey, orderId }, cancellationToken);
    }

    public async Task<TrPosProviderResult> RefundAsync(string transactionNumber, string orderId, decimal amount, string userIp, CancellationToken cancellationToken = default)
    {
        EnsureEnabled();
        var rnd = DateTime.UtcNow.Ticks.ToString(CultureInfo.InvariantCulture); var amountText = amount.ToString(CultureInfo.InvariantCulture);
        return await PostJsonAsync("RefundRequest", new { publicKey = _options.PublicKey, apiKey = _options.ApiKey, rnd, hash = Hash($"{_options.ApiKey}{_options.PublicKey}{rnd}{orderId}{transactionNumber}{amountText}"), txnNo = transactionNumber, oid = orderId, amount, userIP = userIp, extInfo = "VibeUp reservation refund" }, cancellationToken);
    }

    private async Task<TrPosProviderResult> PostJsonAsync(string path, object payload, CancellationToken cancellationToken)
    {
        using var response = await _clients.CreateClient(nameof(TrPosService)).PostAsJsonAsync(Url(path), payload, cancellationToken);
        var raw = await response.Content.ReadAsStringAsync(cancellationToken);
        JsonDocument json;
        try { json = JsonDocument.Parse(string.IsNullOrWhiteSpace(raw) ? "{}" : raw); }
        catch (JsonException) { return new(false, null, "TRPOS gecersiz JSON yaniti dondu.", raw); }
        using (json)
        {
            var root = json.RootElement;
            var data = root.ValueKind == JsonValueKind.Object && root.TryGetProperty("data", out var lower) && lower.ValueKind == JsonValueKind.Object
                ? lower
                : root.ValueKind == JsonValueKind.Object && root.TryGetProperty("Data", out var upper) && upper.ValueKind == JsonValueKind.Object
                    ? upper
                    : root;
            string? ReadFrom(JsonElement source, string name)
                => source.ValueKind == JsonValueKind.Object && source.TryGetProperty(name, out var p)
                    ? p.ToString()
                    : source.ValueKind == JsonValueKind.Object && source.TryGetProperty(char.ToLowerInvariant(name[0]) + name[1..], out p)
                        ? p.ToString()
                        : null;
            string? Read(string name) => ReadFrom(data, name) ?? ReadFrom(root, name);
            var code = Read("ResultCode"); var detail = Read("ResultDetail") ?? Read("Message");
            return new(response.IsSuccessStatusCode && code == "0000", Read("RefundTxnNo") ?? Read("TxnNo"), detail, raw);
        }
    }

    private string Url(string path) => $"{_options.BaseUrl.TrimEnd('/')}/{path}";
    private string Hash(string value) => Convert.ToBase64String(new HMACSHA512(Encoding.UTF8.GetBytes(_options.SecretKey)).ComputeHash(Encoding.UTF8.GetBytes(value)));
    private static string FormatSaleAmount(decimal amount) => amount.ToString("0.00", CultureInfo.GetCultureInfo("tr-TR"));
    private void EnsureEnabled() { if (!IsEnabled) throw new InvalidOperationException("TRPOS yapilandirmasi eksik."); }
    private static readonly HashSet<string> SensitiveCallbackKeys = new(StringComparer.OrdinalIgnoreCase) { "Hash", "CardNumber", "Cv2", "ApiKey", "PublicKey" };
}
