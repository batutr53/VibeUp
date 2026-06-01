using System.Text.Json;

namespace VibeUp.Application.Common;

public static class NotificationData
{
    public static string? Serialize(IDictionary<string, string>? data)
        => data is null || data.Count == 0 ? null : JsonSerializer.Serialize(data);

    public static IReadOnlyDictionary<string, string> Deserialize(string? json)
    {
        if (string.IsNullOrWhiteSpace(json))
        {
            return new Dictionary<string, string>();
        }

        try
        {
            return JsonSerializer.Deserialize<Dictionary<string, string>>(json)
                ?? new Dictionary<string, string>();
        }
        catch (JsonException)
        {
            return new Dictionary<string, string>();
        }
    }
}
