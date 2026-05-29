namespace VibeUp.Application.Common.Exceptions;

using VibeUp.Contracts.Responses;

public class ValidationException : Exception
{
    public ValidationException(IEnumerable<string> errors) : base("Validasyon hatasi")
    {
        Errors = errors.ToArray();
    }

    public IReadOnlyCollection<string> Errors { get; }
}

public class BusinessException : Exception
{
    public BusinessException(string message) : base(message)
    {
    }
}

public class NotFoundException : Exception
{
    public NotFoundException(string message) : base(message)
    {
    }
}

public class UnauthorizedException : Exception
{
    public UnauthorizedException(string message) : base(message)
    {
    }
}

public class ForbiddenException : Exception
{
    public ForbiddenException(string message) : base(message)
    {
    }
}

public class PremiumException : Exception
{
    public PremiumException(string errorCode, string message, PaywallResponse paywall) : base(message)
    {
        ErrorCode = errorCode;
        Paywall = paywall;
    }

    public string ErrorCode { get; }
    public PaywallResponse Paywall { get; }
}
