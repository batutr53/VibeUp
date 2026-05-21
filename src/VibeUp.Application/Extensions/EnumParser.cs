using VibeUp.Application.Common.Exceptions;

namespace VibeUp.Application.Extensions;

public static class EnumParser
{
    public static T ParseOrThrow<T>(string value, string fieldName) where T : struct, Enum
    {
        if (Enum.TryParse<T>(value, true, out var result))
        {
            return result;
        }

        throw new BusinessException($"{fieldName} gecersiz.");
    }
}
