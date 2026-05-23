namespace VibeUp.Contracts.Requests;

public sealed class RegisterDeviceTokenRequest
{
    public string Token { get; set; } = string.Empty;
    public string Platform { get; set; } = string.Empty;
    public string? DeviceName { get; set; }
}

public sealed class RemoveDeviceTokenRequest
{
    public string Token { get; set; } = string.Empty;
}
