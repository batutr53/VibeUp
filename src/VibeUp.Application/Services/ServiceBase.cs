using VibeUp.Application.Abstractions;
using VibeUp.Application.Common.Exceptions;
using FluentValidation;
using FluentValidation.Results;

namespace VibeUp.Application.Services;

public abstract class ServiceBase
{
    protected static async Task ValidateAsync<T>(IValidator<T> validator, T instance, CancellationToken cancellationToken)
    {
        ValidationResult result = await validator.ValidateAsync(instance, cancellationToken);
        if (!result.IsValid)
        {
            throw new VibeUp.Application.Common.Exceptions.ValidationException(result.Errors.Select(x => x.ErrorMessage));
        }
    }

    protected static Guid RequireUserId(ICurrentUserService currentUserService)
    {
        if (!currentUserService.IsAuthenticated || currentUserService.UserId is null)
        {
            throw new UnauthorizedException("Yetkilendirme gerekli.");
        }

        return currentUserService.UserId.Value;
    }

    protected static void RequireRole(ICurrentUserService currentUserService, params string[] roles)
    {
        if (!currentUserService.IsAuthenticated)
        {
            throw new UnauthorizedException("Yetkilendirme gerekli.");
        }

        if (currentUserService.Role is null || !roles.Contains(currentUserService.Role, StringComparer.OrdinalIgnoreCase))
        {
            throw new ForbiddenException("Bu islem icin yetkiniz yok.");
        }
    }
}
