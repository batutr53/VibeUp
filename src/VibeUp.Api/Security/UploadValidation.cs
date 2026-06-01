using Microsoft.AspNetCore.Http;

namespace VibeUp.Api.Uploads;

public static class UploadValidation
{
    public static readonly string[] ImageContentTypes =
    [
        "image/jpeg",
        "image/png",
        "image/webp",
        "image/gif"
    ];

    public static readonly string[] SocialMediaContentTypes =
    [
        .. ImageContentTypes,
        "video/mp4",
        "video/webm"
    ];

    public static readonly string[] ChatAttachmentContentTypes =
    [
        .. ImageContentTypes,
        "application/pdf"
    ];

    public static readonly string[] OwnershipProofContentTypes =
    [
        "image/jpeg",
        "image/png",
        "application/pdf"
    ];

    public static async Task<string?> ValidateAsync(
        IFormFile? file,
        long maxBytes,
        IReadOnlyCollection<string> allowedContentTypes,
        CancellationToken cancellationToken = default)
    {
        if (file is null || file.Length <= 0)
        {
            return "Gecerli bir dosya secilmelidir.";
        }

        if (file.Length > maxBytes)
        {
            return $"Dosya boyutu {FormatMegabytes(maxBytes)} MB sinirini asamaz.";
        }

        var contentType = NormalizeContentType(file.ContentType);
        if (!allowedContentTypes.Contains(contentType, StringComparer.OrdinalIgnoreCase))
        {
            return "Dosya turu desteklenmiyor.";
        }

        if (!HasAllowedExtension(file.FileName, contentType))
        {
            return "Dosya uzantisi ile dosya turu uyusmuyor.";
        }

        await using var stream = file.OpenReadStream();
        if (!await HasExpectedSignatureAsync(stream, contentType, cancellationToken))
        {
            return "Dosya icerigi ile dosya turu uyusmuyor.";
        }

        return null;
    }

    public static string NormalizeContentType(string? contentType)
        => contentType?.Split(';', 2)[0].Trim().ToLowerInvariant() ?? string.Empty;

    private static string FormatMegabytes(long bytes) => (bytes / (1024 * 1024)).ToString();

    private static bool HasAllowedExtension(string fileName, string contentType)
    {
        var extension = Path.GetExtension(fileName).ToLowerInvariant();
        return contentType switch
        {
            "image/jpeg" => extension is ".jpg" or ".jpeg",
            "image/png" => extension == ".png",
            "image/webp" => extension == ".webp",
            "image/gif" => extension == ".gif",
            "video/mp4" => extension == ".mp4",
            "video/webm" => extension == ".webm",
            "application/pdf" => extension == ".pdf",
            _ => false
        };
    }

    private static async Task<bool> HasExpectedSignatureAsync(Stream stream, string contentType, CancellationToken cancellationToken)
    {
        var header = new byte[16];
        var bytesRead = await stream.ReadAsync(header.AsMemory(0, header.Length), cancellationToken);
        if (bytesRead < 4)
        {
            return false;
        }

        return contentType switch
        {
            "image/jpeg" => header[0] == 0xff && header[1] == 0xd8 && header[2] == 0xff,
            "image/png" => Matches(header, bytesRead, [0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
            "image/gif" => MatchesAscii(header, bytesRead, "GIF87a") || MatchesAscii(header, bytesRead, "GIF89a"),
            "image/webp" => MatchesAscii(header, bytesRead, "RIFF") && MatchesAscii(header, bytesRead, "WEBP", 8),
            "video/mp4" => MatchesAscii(header, bytesRead, "ftyp", 4),
            "video/webm" => Matches(header, bytesRead, [0x1a, 0x45, 0xdf, 0xa3]),
            "application/pdf" => MatchesAscii(header, bytesRead, "%PDF-"),
            _ => false
        };
    }

    private static bool Matches(byte[] header, int bytesRead, byte[] expected, int offset = 0)
        => bytesRead >= offset + expected.Length
           && header.AsSpan(offset, expected.Length).SequenceEqual(expected);

    private static bool MatchesAscii(byte[] header, int bytesRead, string expected, int offset = 0)
        => Matches(header, bytesRead, System.Text.Encoding.ASCII.GetBytes(expected), offset);
}
