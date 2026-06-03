using VibeUp.Domain.Entities;

using VibeUp.Contracts.Responses;

namespace VibeUp.Application.Abstractions;

public interface IDateTimeProvider
{
    DateTime UtcNow { get; }
}

public interface IPasswordHasher
{
    string Hash(string password);
    bool Verify(string password, string passwordHash);
}

public interface IJwtTokenService
{
    (string AccessToken, DateTime ExpiresAt) GenerateAccessToken(User user);
    string GenerateRefreshToken();
}

public interface IFileStorageService
{
    Task<string?> SaveAsync(Stream stream, string fileName, string folder = "general", string? contentType = null, CancellationToken cancellationToken = default);
}

public interface IVerificationCodeSender
{
    Task SendAsync(string channel, string target, string code, CancellationToken cancellationToken = default);
}

public interface INotificationSender
{
    Task SendAsync(
        Guid userId,
        string title,
        string body,
        string type,
        IDictionary<string, string>? data = null,
        CancellationToken cancellationToken = default);
}

public sealed record TrPosStartPayment(
    string OrderId, decimal Amount, string ReturnUrl, string UserIp, string UserName,
    string UserEmail, string UserPhone, string CardHolder, string CardNumber,
    string ExpMonth, string ExpYear, string Cv2, int Installment);

public sealed record TrPosCallbackResult(
    string OrderId, string? TransactionNumber, string ResultCode, string? ResultDetail,
    decimal Amount, bool IsHashValid, string RawResponseJson);

public sealed record TrPosProviderResult(bool IsSuccess, string? TransactionNumber, string? FailureReason, string RawResponseJson);

public interface ITrPosService
{
    bool IsEnabled { get; }
    string? ConfiguredReturnUrl { get; }
    Task<string> StartPaymentAsync(TrPosStartPayment payment, CancellationToken cancellationToken = default);
    TrPosCallbackResult ParseAndVerifyCallback(IReadOnlyDictionary<string, string> values);
    Task<TrPosProviderResult> InquiryAsync(string orderId, CancellationToken cancellationToken = default);
    Task<TrPosProviderResult> RefundAsync(string transactionNumber, string orderId, decimal amount, string userIp, CancellationToken cancellationToken = default);
}

public interface IChatRealtimeNotifier
{
    Task PublishMessageAsync(Guid chatRoomId, ChatMessageResponse message, CancellationToken cancellationToken = default);
    Task PublishMessageUpdatedAsync(Guid chatRoomId, ChatMessageResponse message, CancellationToken cancellationToken = default);
    Task PublishMessageDeletedAsync(Guid chatRoomId, Guid messageId, DateTime deletedAt, CancellationToken cancellationToken = default);
    Task PublishChatReadAsync(Guid chatRoomId, Guid userId, Guid lastReadMessageId, CancellationToken cancellationToken = default);
    Task PublishPinnedMessageChangedAsync(Guid chatRoomId, ChatMessageResponse? message, CancellationToken cancellationToken = default);
    Task PublishVoiceSessionChangedAsync(Guid chatRoomId, ChatVoiceStatusResponse status, CancellationToken cancellationToken = default);
}

public interface ILiveKitTokenService
{
    string GenerateToken(string identity, string name, string roomName, bool canPublish, TimeSpan? ttl = null);
    string GetServerUrl();
}

public interface IMotorRideLiveNotifier
{
    Task PublishLocationPingAsync(Guid eventId, MotorRideLiveParticipantResponse participant, CancellationToken cancellationToken = default);
    Task PublishSessionStatusAsync(Guid eventId, string sessionStatus, CancellationToken cancellationToken = default);
}

public interface IFootActivityLiveNotifier
{
    Task PublishLocationPingAsync(Guid eventId, FootActivityLiveParticipantResponse participant, CancellationToken cancellationToken = default);
    Task PublishSessionStatusAsync(Guid eventId, string sessionStatus, CancellationToken cancellationToken = default);
}
