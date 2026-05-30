using VibeUp.Application.Abstractions;
using VibeUp.Application.Common.Models;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Extensions;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using FluentValidation;
using Mapster;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Hosting;
using System.Security.Cryptography;
using System.Text;

namespace VibeUp.Application.Services;

public sealed class AuthService : ServiceBase, IAuthService
{ 
    private readonly IRepository<User> _users;
    private readonly IRepository<RefreshToken> _refreshTokens;
    private readonly IRepository<UserVerificationCode> _verificationCodes;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IPasswordHasher _passwordHasher;
    private readonly IJwtTokenService _jwtTokenService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IVerificationCodeSender _verificationCodeSender;
    private readonly ICurrentUserService _currentUserService;
    private readonly IXpService _xpService;
    private readonly IGamificationEventHandler _gamificationEventHandler;
    private readonly IHostEnvironment _hostEnvironment;
    private readonly IValidator<RegisterRequest> _registerValidator;
    private readonly IValidator<LoginRequest> _loginValidator;
    private readonly IValidator<RefreshTokenRequest> _refreshValidator;

    public AuthService(
        IRepository<User> users,
        IRepository<RefreshToken> refreshTokens,
        IRepository<UserVerificationCode> verificationCodes,
        IUnitOfWork unitOfWork,
        IPasswordHasher passwordHasher,
        IJwtTokenService jwtTokenService,
        IDateTimeProvider dateTimeProvider,
        IVerificationCodeSender verificationCodeSender,
        ICurrentUserService currentUserService,
        IXpService xpService,
        IGamificationEventHandler gamificationEventHandler,
        IHostEnvironment hostEnvironment,
        IValidator<RegisterRequest> registerValidator,
        IValidator<LoginRequest> loginValidator,
        IValidator<RefreshTokenRequest> refreshValidator)
    {
        _users = users;
        _refreshTokens = refreshTokens;
        _verificationCodes = verificationCodes;
        _unitOfWork = unitOfWork;
        _passwordHasher = passwordHasher;
        _jwtTokenService = jwtTokenService;
        _dateTimeProvider = dateTimeProvider;
        _verificationCodeSender = verificationCodeSender;
        _currentUserService = currentUserService;
        _xpService = xpService;
        _gamificationEventHandler = gamificationEventHandler;
        _hostEnvironment = hostEnvironment;
        _registerValidator = registerValidator;
        _loginValidator = loginValidator;
        _refreshValidator = refreshValidator;
    }

    public async Task<AuthResponse> RegisterAsync(RegisterRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_registerValidator, request, cancellationToken);

        var email = request.Email.Trim().ToLowerInvariant();
        var phone = NormalizePhone(request.Phone);
        var firstName = request.FirstName.Trim();
        var lastName = request.LastName.Trim();
        var fullName = !string.IsNullOrWhiteSpace(firstName) || !string.IsNullOrWhiteSpace(lastName)
            ? $"{firstName} {lastName}".Trim()
            : request.FullName.Trim();

        if (!string.IsNullOrWhiteSpace(email) && await _users.Query().AnyAsync(x => x.Email == email, cancellationToken))
        {
            throw new BusinessException("Email zaten kayitli.");
        }

        if (!string.IsNullOrWhiteSpace(phone) && await _users.Query().AnyAsync(x => x.Phone == phone, cancellationToken))
        {
            throw new BusinessException("Telefon zaten kayitli.");
        }

        var user = new User
        {
            FullName = fullName,
            FirstName = firstName,
            LastName = lastName,
            Email = email,
            Phone = phone,
            PasswordHash = _passwordHasher.Hash(request.Password),
            Role = Domain.Enums.UserRole.User,
            IsActive = false,
            TermsAcceptedAt = _dateTimeProvider.UtcNow,
            KvkkAcceptedAt = _dateTimeProvider.UtcNow
        };

        if (string.IsNullOrWhiteSpace(email))
        {
            throw new BusinessException("Kayit icin e-posta zorunludur.");
        }

        await _users.AddAsync(user, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        const string channel = "Email";
        await CreateVerificationCodeAsync(user, channel, cancellationToken);

        var response = await CreateAuthResponseAsync(user, cancellationToken);
        response.RequiresVerification = true;
        response.VerificationChannel = channel;
        return response;
    }

    public async Task<AuthResponse> VerifyCodeAsync(VerifyCodeRequest request, CancellationToken cancellationToken = default)
    {
        var normalized = NormalizeLogin(request.EmailOrPhone);
        var user = await _users.Query()
            .FirstOrDefaultAsync(x => x.Email.ToLower() == normalized || x.Phone == NormalizePhone(request.EmailOrPhone), cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");

        var code = await _verificationCodes.Query()
            .Where(x => x.UserId == user.Id && x.ConsumedAt == null)
            .OrderByDescending(x => x.CreatedAt)
            .FirstOrDefaultAsync(cancellationToken)
            ?? throw new BusinessException("Dogrulama kodu bulunamadi. Yeni kod isteyin.");

        if (code.LockedUntil.HasValue && code.LockedUntil > _dateTimeProvider.UtcNow)
        {
            throw new ForbiddenException("Cok fazla hatali deneme yapildi. Biraz sonra tekrar deneyin.");
        }

        if (code.ExpiresAt <= _dateTimeProvider.UtcNow)
        {
            throw new BusinessException("Dogrulama kodunun suresi doldu. Yeni kod isteyin.");
        }

        var submittedCode = request.Code.Trim();
        var isValidCode = code.CodeHash == HashCodeForUser(user.Id, submittedCode)
            || (_hostEnvironment.IsDevelopment() && submittedCode == "123456");

        if (!isValidCode)
        {
            code.AttemptCount++;
            if (code.AttemptCount >= 5)
            {
                code.LockedUntil = _dateTimeProvider.UtcNow.AddMinutes(10);
            }

            _verificationCodes.Update(code);
            await _unitOfWork.SaveChangesAsync(cancellationToken);
            throw new BusinessException("Dogrulama kodu hatali.");
        }

        code.ConsumedAt = _dateTimeProvider.UtcNow;
        if (code.Channel == "Phone")
        {
            user.IsPhoneVerified = true;
        }
        else
        {
            user.IsEmailVerified = true;
        }

        user.IsActive = true;
        _verificationCodes.Update(code);
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        if (code.Channel == "Phone")
        {
            await _gamificationEventHandler.OnPhoneVerifiedAsync(user.Id, cancellationToken);
        }
        else
        {
            await _gamificationEventHandler.OnEmailVerifiedAsync(user.Id, cancellationToken);
        }
        return await CreateAuthResponseAsync(user, cancellationToken);
    }

    public async Task ResendCodeAsync(ResendCodeRequest request, CancellationToken cancellationToken = default)
    {
        var normalized = NormalizeLogin(request.EmailOrPhone);
        var phone = NormalizePhone(request.EmailOrPhone);
        var user = await _users.Query().FirstOrDefaultAsync(x => x.Email.ToLower() == normalized || x.Phone == phone, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");

        if (string.IsNullOrWhiteSpace(user.Email))
        {
            throw new BusinessException("E-posta dogrulama icin kayitli e-posta bulunamadi.");
        }

        const string channel = "Email";
        var last = await _verificationCodes.Query()
            .Where(x => x.UserId == user.Id && x.Channel == channel && x.ConsumedAt == null)
            .OrderByDescending(x => x.CreatedAt)
            .FirstOrDefaultAsync(cancellationToken);

        if (last is not null && last.LastSentAt > _dateTimeProvider.UtcNow.AddSeconds(-60))
        {
            throw new BusinessException("Yeni kod istemeden once 60 saniye bekleyin.");
        }

        await CreateVerificationCodeAsync(user, channel, cancellationToken, (last?.ResendCount ?? 0) + 1);
    }

    public async Task<AuthResponse> LoginAsync(LoginRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_loginValidator, request, cancellationToken);

        var normalized = request.EmailOrPhone.Trim().ToLowerInvariant();
        var user = await _users.Query()
            .AsNoTracking()
            .FirstOrDefaultAsync(x => x.Email.ToLower() == normalized || x.Phone == request.EmailOrPhone.Trim(), cancellationToken)
            ?? throw new UnauthorizedException("Kullanici bilgileri gecersiz.");

        if (!user.IsActive)
        {
            throw new ForbiddenException("Kullanici pasif durumda.");
        }

        if (!_passwordHasher.Verify(request.Password, user.PasswordHash))
        {
            throw new UnauthorizedException("Kullanici bilgileri gecersiz.");
        }

        return await CreateAuthResponseAsync(user, cancellationToken);
    }

    public async Task<AuthResponse> RefreshTokenAsync(RefreshTokenRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_refreshValidator, request, cancellationToken);

        var refreshToken = await _refreshTokens.Query()
            .Include(x => x.User)
            .FirstOrDefaultAsync(x => x.Token == request.RefreshToken, cancellationToken)
            ?? throw new UnauthorizedException("Refresh token gecersiz.");

        if (refreshToken.RevokedAt.HasValue || refreshToken.IsUsed || refreshToken.ExpiresAt <= _dateTimeProvider.UtcNow)
        {
            throw new UnauthorizedException("Refresh token kullanilamaz.");
        }

        refreshToken.IsUsed = true;
        _refreshTokens.Update(refreshToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        return await CreateAuthResponseAsync(refreshToken.User, cancellationToken);
    }

    public async Task LogoutAsync(RefreshTokenRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_refreshValidator, request, cancellationToken);

        var refreshToken = await _refreshTokens.Query()
            .FirstOrDefaultAsync(x => x.Token == request.RefreshToken, cancellationToken)
            ?? throw new NotFoundException("Refresh token bulunamadi.");

        refreshToken.RevokedAt = _dateTimeProvider.UtcNow;
        _refreshTokens.Update(refreshToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<UserResponse> GetMeAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var user = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == userId, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");

        var response = SocialMapping.ToUserResponse(user);
        response.Gamification = await _xpService.GetUserXpSummaryAsync(user.Id, cancellationToken);
        return response;
    }

    private async Task<AuthResponse> CreateAuthResponseAsync(User user, CancellationToken cancellationToken)
    {
        var tokenPair = _jwtTokenService.GenerateAccessToken(user);
        var refreshToken = new RefreshToken
        {
            UserId = user.Id,
            Token = _jwtTokenService.GenerateRefreshToken(),
            ExpiresAt = _dateTimeProvider.UtcNow.AddDays(14),
            CreatedAt = _dateTimeProvider.UtcNow
        };

        await _refreshTokens.AddAsync(refreshToken, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        var response = new AuthResponse
        {
            AccessToken = tokenPair.AccessToken,
            RefreshToken = refreshToken.Token,
            ExpiresAt = tokenPair.ExpiresAt,
            User = SocialMapping.ToUserResponse(user)
        };
        response.User.Gamification = await _xpService.GetUserXpSummaryAsync(user.Id, cancellationToken);
        return response;
    }

    private async Task CreateVerificationCodeAsync(User user, string channel, CancellationToken cancellationToken, int resendCount = 0)
    {
        var rawCode = GenerateCode();
        var target = channel == "Phone" ? user.Phone : user.Email;
        var code = new UserVerificationCode
        {
            UserId = user.Id,
            Channel = channel,
            Target = target,
            CodeHash = HashCodeForUser(user.Id, rawCode),
            ExpiresAt = _dateTimeProvider.UtcNow.AddMinutes(10),
            LastSentAt = _dateTimeProvider.UtcNow,
            ResendCount = resendCount
        };

        await _verificationCodes.AddAsync(code, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _verificationCodeSender.SendAsync(channel, target, rawCode, cancellationToken);
    }

    private string GenerateCode()
        => _hostEnvironment.IsDevelopment()
            ? "123456"
            : RandomNumberGenerator.GetInt32(0, 1_000_000).ToString("D6");

    private static string HashCodeForUser(Guid userId, string code)
    {
        var bytes = SHA256.HashData(Encoding.UTF8.GetBytes($"{userId:N}:{code}"));
        return Convert.ToHexString(bytes);
    }

    private static string NormalizeLogin(string value) => value.Trim().ToLowerInvariant();

    private static string NormalizePhone(string value)
        => new(value.Where(x => char.IsDigit(x) || x == '+').ToArray());
}

public sealed class ProfileService : ServiceBase, IProfileService
{
    private readonly IRepository<User> _users;
    private readonly IRepository<UserFollow> _follows;
    private readonly IRepository<UserBlock> _blocks;
    private readonly IRepository<Post> _posts;
    private readonly IRepository<Story> _stories;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ICurrentUserService _currentUserService;
    private readonly IFileStorageService _fileStorageService;
    private readonly ISocialGraphService _socialGraphService;
    private readonly IPrivacyService _privacyService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IXpService _xpService;
    private readonly IGamificationEventHandler _gamificationEventHandler;
    private readonly ProfileDetailQueryService _profileDetailQuery;
    private readonly ISocialService _socialService;
    private readonly IBadgeService _badgeService;
    private readonly IStoryService _storyService;
    private readonly IValidator<UpdateProfileRequest> _validator;
    private readonly IValidator<UpdateBasicProfileRequest> _basicProfileValidator;

    public ProfileService(
        IRepository<User> users,
        IRepository<UserFollow> follows,
        IRepository<UserBlock> blocks,
        IRepository<Post> posts,
        IRepository<Story> stories,
        IUnitOfWork unitOfWork,
        ICurrentUserService currentUserService,
        IFileStorageService fileStorageService,
        ISocialGraphService socialGraphService,
        IPrivacyService privacyService,
        IDateTimeProvider dateTimeProvider,
        IXpService xpService,
        IGamificationEventHandler gamificationEventHandler,
        ProfileDetailQueryService profileDetailQuery,
        ISocialService socialService,
        IBadgeService badgeService,
        IStoryService storyService,
        IValidator<UpdateProfileRequest> validator,
        IValidator<UpdateBasicProfileRequest> basicProfileValidator)
    {
        _users = users;
        _follows = follows;
        _blocks = blocks;
        _posts = posts;
        _stories = stories;
        _unitOfWork = unitOfWork;
        _currentUserService = currentUserService;
        _fileStorageService = fileStorageService;
        _socialGraphService = socialGraphService;
        _privacyService = privacyService;
        _dateTimeProvider = dateTimeProvider;
        _xpService = xpService;
        _gamificationEventHandler = gamificationEventHandler;
        _profileDetailQuery = profileDetailQuery;
        _socialService = socialService;
        _badgeService = badgeService;
        _storyService = storyService;
        _validator = validator;
        _basicProfileValidator = basicProfileValidator;
    }

    public async Task<UserResponse> GetMyProfileAsync(CancellationToken cancellationToken = default)
        => await GetByIdAsync(RequireUserId(_currentUserService), cancellationToken);

    public async Task<UserResponse> UpdateMyProfileAsync(UpdateProfileRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_validator, request, cancellationToken);

        var userId = RequireUserId(_currentUserService);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");

        if (await _users.Query().AnyAsync(x => x.Phone == request.Phone && x.Id != userId, cancellationToken))
        {
            throw new BusinessException("Telefon zaten kullanimda.");
        }

        user.FullName = request.FullName;
        user.Phone = request.Phone;
        user.AvatarUrl = request.AvatarUrl;
        user.CoverImageUrl = request.CoverImageUrl;
        user.Bio = request.Bio?.Trim();
        user.Interests = SocialMapping.JoinInterests(request.Interests);
        user.ProfileVisibility = EnumParser.ParseOrDefault(request.ProfileVisibility, Domain.Enums.SocialVisibility.Public);
        user.JoinedEventsVisibility = EnumParser.ParseOrDefault(request.JoinedEventsVisibility, Domain.Enums.SocialVisibility.Public);
        user.CreatedEventsVisibility = EnumParser.ParseOrDefault(request.CreatedEventsVisibility, Domain.Enums.SocialVisibility.Public);
        user.ShowPastEvents = request.ShowPastEvents;
        user.ShowActiveEvents = request.ShowActiveEvents;
        user.MessagePermission = EnumParser.ParseOrDefault(request.MessagePermission, Domain.Enums.MessagePermission.Everyone);
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        return await BuildUserResponseAsync(user, userId, cancellationToken);
    }

    public async Task<UserResponse> UpdateAvatarAsync(Stream stream, string fileName, string contentType, CancellationToken cancellationToken = default)
    {
        if (string.IsNullOrWhiteSpace(contentType) || !contentType.StartsWith("image/", StringComparison.OrdinalIgnoreCase))
        {
            throw new BusinessException("Sadece gorsel dosyalar yuklenebilir.");
        }

        var userId = RequireUserId(_currentUserService);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");

        var avatarUrl = await _fileStorageService.SaveAsync(stream, fileName, "profiles", contentType, cancellationToken)
            ?? throw new BusinessException("Dosya kaydedilemedi.");

        user.AvatarUrl = avatarUrl;
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        return await BuildUserResponseAsync(user, userId, cancellationToken);
    }

    public async Task<UserResponse> UpdateCoverAsync(Stream stream, string fileName, string contentType, CancellationToken cancellationToken = default)
    {
        if (string.IsNullOrWhiteSpace(contentType) || !contentType.StartsWith("image/", StringComparison.OrdinalIgnoreCase))
        {
            throw new BusinessException("Sadece gorsel dosyalar yuklenebilir.");
        }

        var userId = RequireUserId(_currentUserService);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");

        var coverUrl = await _fileStorageService.SaveAsync(stream, fileName, "profiles", contentType, cancellationToken)
            ?? throw new BusinessException("Dosya kaydedilemedi.");

        user.CoverImageUrl = coverUrl;
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        return await BuildUserResponseAsync(user, userId, cancellationToken);
    }

    public async Task<UserResponse> UpdatePrivacyAsync(UpdatePrivacySettingsRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");

        user.ProfileVisibility = EnumParser.ParseOrDefault(request.ProfileVisibility, Domain.Enums.SocialVisibility.Public);
        user.JoinedEventsVisibility = EnumParser.ParseOrDefault(request.JoinedEventsVisibility, Domain.Enums.SocialVisibility.Public);
        user.CreatedEventsVisibility = EnumParser.ParseOrDefault(request.CreatedEventsVisibility, Domain.Enums.SocialVisibility.Public);
        user.DefaultPostVisibility = EnumParser.ParseOrDefault(request.DefaultPostVisibility, Domain.Enums.SocialVisibility.Public);
        user.DefaultStoryVisibility = EnumParser.ParseOrDefault(request.DefaultStoryVisibility, Domain.Enums.SocialVisibility.Public);
        user.ShowPastEvents = request.ShowPastEvents;
        user.ShowActiveEvents = request.ShowActiveEvents;
        user.ShowMutualEvents = request.ShowMutualEvents;
        user.ShowOnlineStatus = request.ShowOnlineStatus;
        user.ShowReadReceipts = request.ShowReadReceipts;
        user.MessagePermission = EnumParser.ParseOrDefault(request.MessagePermission, Domain.Enums.MessagePermission.Everyone);
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        return await BuildUserResponseAsync(user, userId, cancellationToken);
    }

    public async Task<UserResponse> GetByIdAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var user = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == userId, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");

        return await BuildUserResponseAsync(user, _currentUserService.UserId, cancellationToken);
    }

    public async Task<PagedResult<UserResponse>> SearchAsync(string? query, int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var currentUserId = _currentUserService.UserId;
        var normalizedQuery = query?.Trim().ToLowerInvariant();

        var usersQuery = _users.Query()
            .AsNoTracking()
            .Where(x => x.IsActive && (currentUserId == null || x.Id != currentUserId.Value));

        if (!string.IsNullOrWhiteSpace(normalizedQuery))
        {
            usersQuery = usersQuery.Where(x =>
                x.FullName.ToLower().Contains(normalizedQuery) ||
                (x.Username != null && x.Username.ToLower().Contains(normalizedQuery)) ||
                x.Email.ToLower().Contains(normalizedQuery) ||
                x.Phone.Contains(query!.Trim()));
        }

        var totalCount = await usersQuery.CountAsync(cancellationToken);
        var users = await usersQuery
            .OrderBy(x => x.FullName)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .ToListAsync(cancellationToken);
        var items = new List<UserResponse>();
        foreach (var user in users)
        {
            items.Add(await BuildUserResponseAsync(user, currentUserId, cancellationToken));
        }

        if (currentUserId.HasValue && items.Count > 0)
        {
            var mutualCounts = await _profileDetailQuery.CountMutualFriendsAsync(
                currentUserId.Value,
                items.Select(x => x.Id).ToList(),
                cancellationToken);
            foreach (var item in items)
            {
                item.MutualFriendsCount = mutualCounts.GetValueOrDefault(item.Id);
            }
        }

        return new PagedResult<UserResponse>
        {
            Items = items,
            Page = page,
            PageSize = pageSize,
            TotalCount = totalCount
        };
    }

    public async Task<CheckUsernameResponse> CheckUsernameAsync(string username, CancellationToken cancellationToken = default)
    {
        var normalized = NormalizeUsername(username);
        if (!IsValidUsername(normalized) || ProfileDetailQueryService.IsReservedUsername(normalized))
        {
            return new CheckUsernameResponse
            {
                Username = normalized,
                IsAvailable = false,
                Message = ProfileDetailQueryService.IsReservedUsername(normalized)
                    ? "Bu kullanici adi rezerve edilmistir."
                    : "Kullanici adi 3-20 karakter olmali; sadece harf, rakam, nokta ve alt cizgi icerebilir."
            };
        }

        var exists = await _users.Query().AnyAsync(x => x.Username != null && x.Username.ToLower() == normalized, cancellationToken);
        return new CheckUsernameResponse
        {
            Username = normalized,
            IsAvailable = !exists,
            Message = exists ? "Bu kullanici adi alinmis." : "Kullanici adi uygun."
        };
    }

    public async Task<OnboardingStatusResponse> GetOnboardingAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var user = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == userId, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");

        return BuildOnboardingStatus(user);
    }

    public async Task<UserResponse> UpdateBasicProfileAsync(UpdateBasicProfileRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_basicProfileValidator, request, cancellationToken);
        var userId = RequireUserId(_currentUserService);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        var username = NormalizeUsername(request.Username);

        if (await _users.Query().AnyAsync(x => x.Id != userId && x.Username != null && x.Username.ToLower() == username, cancellationToken))
        {
            throw new BusinessException("Bu kullanici adi alinmis.");
        }
        if (ProfileDetailQueryService.IsReservedUsername(username))
        {
            throw new BusinessException("Bu kullanici adi kullanilamaz.");
        }

        user.Username = username;
        user.BirthDate = request.BirthDate;
        user.City = request.City.Trim();
        user.District = request.District?.Trim();
        if (request.AvatarUrl is not null)
        {
            user.AvatarUrl = request.AvatarUrl.Trim();
        }
        user.Bio = request.Bio?.Trim();
        user.Gender = request.Gender?.Trim();
        if (request.CoverImageUrl is not null)
        {
            user.CoverImageUrl = request.CoverImageUrl.Trim();
        }
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _gamificationEventHandler.OnProfileUpdatedAsync(userId, cancellationToken);
        return await BuildUserResponseAsync(user, userId, cancellationToken);
    }

    public async Task<UserResponse> UpdateInterestsAsync(UpdateInterestsRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        user.Interests = SocialMapping.JoinInterests(request.Interests);
        user.ActivityPreferences = SocialMapping.JoinInterests(request.ActivityPreferences);
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _gamificationEventHandler.OnProfileUpdatedAsync(userId, cancellationToken);
        return await BuildUserResponseAsync(user, userId, cancellationToken);
    }

    public async Task<UserResponse> UpdatePreferencesAsync(UpdatePreferencesRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        user.PurposePreferences = SocialMapping.JoinInterests(request.PurposePreferences);
        user.SocialLinks = SocialMapping.JoinSocialLinks(request.SocialLinks);
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _gamificationEventHandler.OnProfileUpdatedAsync(userId, cancellationToken);
        return await BuildUserResponseAsync(user, userId, cancellationToken);
    }

    public async Task<OnboardingStatusResponse> CompleteOnboardingAsync(OnboardingCompleteRequest request, CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        user.IsOnboardingCompleted = request.Completed;
        user.OnboardingCompletedAt = request.Completed ? _dateTimeProvider.UtcNow : null;
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        await _gamificationEventHandler.OnProfileUpdatedAsync(userId, cancellationToken);
        return BuildOnboardingStatus(user);
    }

    private async Task<UserResponse> BuildUserResponseAsync(User user, Guid? viewerUserId, CancellationToken cancellationToken)
    {
        var isOwnProfile = viewerUserId == user.Id;
        var permissions = await _privacyService.GetProfilePermissionsAsync(viewerUserId, user, cancellationToken);
        var relationship = viewerUserId.HasValue && !isOwnProfile
            ? await _socialGraphService.GetRelationshipStatusAsync(viewerUserId.Value, user.Id, cancellationToken)
            : "Self";

        var followerCount = await _follows.Query().AsNoTracking().CountAsync(x => x.FollowingUserId == user.Id && x.Status == Domain.Enums.FollowStatus.Accepted, cancellationToken);
        var followingCount = await _follows.Query().AsNoTracking().CountAsync(x => x.FollowerUserId == user.Id && x.Status == Domain.Enums.FollowStatus.Accepted, cancellationToken);
        var friendCount = await _follows.Query().AsNoTracking().CountAsync(x =>
            x.FollowerUserId == user.Id &&
            x.Status == Domain.Enums.FollowStatus.Accepted &&
            _follows.Query().Any(y => y.FollowerUserId == x.FollowingUserId && y.FollowingUserId == user.Id && y.Status == Domain.Enums.FollowStatus.Accepted), cancellationToken);
        var postCount = await _posts.Query().AsNoTracking().CountAsync(x => x.AuthorUserId == user.Id, cancellationToken);
        var storyCount = await _stories.Query().AsNoTracking().CountAsync(x => x.AuthorUserId == user.Id && x.ExpiresAt > _dateTimeProvider.UtcNow, cancellationToken);

        var response = SocialMapping.ToUserResponse(
            user,
            followerCount,
            followingCount,
            friendCount,
            postCount,
            storyCount,
            relationship,
            permissions: permissions);

        if (permissions.CanViewProfile || isOwnProfile)
        {
            response.Gamification = await _xpService.GetUserXpSummaryAsync(user.Id, cancellationToken);
        }

        var storySummary = await _storyService.GetStorySummaryForViewerAsync(viewerUserId, user.Id, cancellationToken);
        response.HasActiveStory = storySummary.HasActiveStory;
        response.HasUnviewedStory = storySummary.HasUnviewedStory;
        response.ActiveStoryCount = storySummary.ActiveStoryCount;

        return response;
    }

    private static string NormalizeUsername(string username) => username.Trim().ToLowerInvariant();

    private static bool IsValidUsername(string username)
        => username.Length is >= 3 and <= 20 && username.All(x => char.IsLetterOrDigit(x) || x == '.' || x == '_');

    private static OnboardingStatusResponse BuildOnboardingStatus(User user)
        => new()
        {
            IsEmailVerified = user.IsEmailVerified,
            IsPhoneVerified = user.IsPhoneVerified,
            IsOnboardingCompleted = user.IsOnboardingCompleted,
            ProfileCompletionPercent = SocialMapping.CalculateProfileCompletion(user),
            MissingFields = SocialMapping.GetMissingProfileFields(user),
            User = SocialMapping.ToUserResponse(user)
        };

    public async Task<ProfileDetailResponse> GetMyProfileDetailAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var user = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == userId, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");
        return await _profileDetailQuery.BuildAsync(user, userId, cancellationToken);
    }

    public async Task<ProfileDetailResponse> GetProfileDetailAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var user = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == userId && x.IsActive, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");
        return await _profileDetailQuery.BuildAsync(user, _currentUserService.UserId, cancellationToken);
    }

    public async Task<ProfileDetailResponse> GetProfileDetailByUsernameAsync(string username, CancellationToken cancellationToken = default)
    {
        var normalized = NormalizeUsername(username);
        var user = await _users.Query().AsNoTracking()
            .FirstOrDefaultAsync(x => x.Username != null && x.Username.ToLower() == normalized && x.IsActive, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");
        return await _profileDetailQuery.BuildAsync(user, _currentUserService.UserId, cancellationToken);
    }

    public async Task<ProfileMutualSummaryResponse> GetProfileMutualAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var viewerUserId = RequireUserId(_currentUserService);
        _ = await _users.Query().AsNoTracking().AnyAsync(x => x.Id == userId && x.IsActive, cancellationToken)
            ? true : throw new NotFoundException("Kullanici bulunamadi.");
        return await _profileDetailQuery.BuildMutualAsync(viewerUserId, userId, cancellationToken);
    }

    public async Task<PagedResult<PostResponse>> GetProfilePostsAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default)
        => await _socialService.GetUserPostsAsync(userId, page, pageSize, cancellationToken);

    public async Task<ProfileEventsSectionResponse> GetProfileEventsAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var user = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == userId && x.IsActive, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");
        return await _profileDetailQuery.BuildEventsSectionAsync(user, _currentUserService.UserId, cancellationToken);
    }

    public async Task<PagedResult<ClubResponse>> GetProfileClubsAsync(Guid userId, int page, int pageSize, CancellationToken cancellationToken = default)
    {
        var user = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == userId && x.IsActive, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");
        return await _profileDetailQuery.BuildClubsAsync(user, _currentUserService.UserId, page, pageSize, cancellationToken);
    }

    public async Task<IReadOnlyCollection<BadgeResponse>> GetProfileBadgesAsync(Guid userId, CancellationToken cancellationToken = default)
    {
        var user = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == userId && x.IsActive, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");
        var detail = await _profileDetailQuery.BuildAsync(user, _currentUserService.UserId, cancellationToken);
        if (!detail.Permissions.CanViewBadges && detail.RelationshipStatus != "Self")
        {
            throw new ForbiddenException("Bu profilin rozetlerini goremezsiniz.");
        }
        return await _badgeService.GetUserBadgesAsync(userId, includeUnearned: detail.RelationshipStatus == "Self", cancellationToken);
    }

    public Task<ProfileCompletionResponse> GetProfileCompletionAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        return GetProfileCompletionForUserAsync(userId, cancellationToken);
    }

    public async Task<UserResponse> RemoveAvatarAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        user.AvatarUrl = null;
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await BuildUserResponseAsync(user, userId, cancellationToken);
    }

    public async Task<UserResponse> RemoveCoverAsync(CancellationToken cancellationToken = default)
    {
        var userId = RequireUserId(_currentUserService);
        var user = await _users.GetByIdAsync(userId, cancellationToken) ?? throw new NotFoundException("Kullanici bulunamadi.");
        user.CoverImageUrl = null;
        _users.Update(user);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return await BuildUserResponseAsync(user, userId, cancellationToken);
    }

    private async Task<ProfileCompletionResponse> GetProfileCompletionForUserAsync(Guid userId, CancellationToken cancellationToken)
    {
        var user = await _users.Query().AsNoTracking().FirstOrDefaultAsync(x => x.Id == userId, cancellationToken)
            ?? throw new NotFoundException("Kullanici bulunamadi.");
        return SocialMapping.BuildProfileCompletionResponse(user);
    }
}

public sealed class CategoryService : ServiceBase, ICategoryService
{
    private readonly IRepository<Category> _categories;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IValidator<CreateCategoryRequest> _createValidator;
    private readonly IValidator<UpdateCategoryRequest> _updateValidator;

    public CategoryService(
        IRepository<Category> categories,
        IUnitOfWork unitOfWork,
        IDateTimeProvider dateTimeProvider,
        IValidator<CreateCategoryRequest> createValidator,
        IValidator<UpdateCategoryRequest> updateValidator)
    {
        _categories = categories;
        _unitOfWork = unitOfWork;
        _dateTimeProvider = dateTimeProvider;
        _createValidator = createValidator;
        _updateValidator = updateValidator;
    }

    public async Task<IReadOnlyCollection<CategoryResponse>> GetAllAsync(CancellationToken cancellationToken = default)
    {
        var items = await _categories.Query()
            .AsNoTracking()
            .Where(x => x.IsActive)
            .OrderBy(x => x.DisplayOrder)
            .ToListAsync(cancellationToken);

        return items.Adapt<IReadOnlyCollection<CategoryResponse>>();
    }

    public async Task<IReadOnlyCollection<AdminCategoryResponse>> GetAllForAdminAsync(CancellationToken cancellationToken = default)
    {
        var items = await _categories.Query()
            .AsNoTracking()
            .OrderBy(x => x.DisplayOrder)
            .ThenBy(x => x.Name)
            .ToListAsync(cancellationToken);

        return items.Adapt<IReadOnlyCollection<AdminCategoryResponse>>();
    }

    public async Task<AdminCategoryResponse> CreateAsync(CreateCategoryRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_createValidator, request, cancellationToken);

        var type = ParseCategoryType(request.Type);
        var slug = NormalizeSlug(string.IsNullOrWhiteSpace(request.Slug) ? request.Name : request.Slug);
        await EnsureSlugAvailableAsync(slug, null, cancellationToken);

        var maxOrder = await _categories.Query().MaxAsync(x => (int?)x.DisplayOrder, cancellationToken) ?? 0;
        var category = new Category
        {
            Name = request.Name.Trim(),
            Slug = slug,
            Type = type,
            IconName = request.IconName.Trim(),
            DisplayOrder = request.DisplayOrder ?? maxOrder + 1,
            IsActive = request.IsActive,
            CreatedAt = _dateTimeProvider.UtcNow
        };

        await _categories.AddAsync(category, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return category.Adapt<AdminCategoryResponse>();
    }

    public async Task<AdminCategoryResponse> UpdateAsync(Guid id, UpdateCategoryRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_updateValidator, request, cancellationToken);

        var category = await _categories.GetByIdAsync(id, cancellationToken)
            ?? throw new NotFoundException("Kategori bulunamadi.");

        if (!string.IsNullOrWhiteSpace(request.Name))
        {
            category.Name = request.Name.Trim();
        }

        if (!string.IsNullOrWhiteSpace(request.Slug))
        {
            var slug = NormalizeSlug(request.Slug);
            await EnsureSlugAvailableAsync(slug, id, cancellationToken);
            category.Slug = slug;
        }

        if (!string.IsNullOrWhiteSpace(request.Type))
        {
            category.Type = ParseCategoryType(request.Type);
        }

        if (!string.IsNullOrWhiteSpace(request.IconName))
        {
            category.IconName = request.IconName.Trim();
        }

        if (request.DisplayOrder.HasValue)
        {
            category.DisplayOrder = request.DisplayOrder.Value;
        }

        if (request.IsActive.HasValue)
        {
            category.IsActive = request.IsActive.Value;
        }

        category.UpdatedAt = _dateTimeProvider.UtcNow;
        _categories.Update(category);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
        return category.Adapt<AdminCategoryResponse>();
    }

    public async Task DeactivateAsync(Guid id, CancellationToken cancellationToken = default)
    {
        var category = await _categories.GetByIdAsync(id, cancellationToken)
            ?? throw new NotFoundException("Kategori bulunamadi.");

        category.IsActive = false;
        category.UpdatedAt = _dateTimeProvider.UtcNow;
        _categories.Update(category);
        await _unitOfWork.SaveChangesAsync(cancellationToken);
    }

    private async Task EnsureSlugAvailableAsync(string slug, Guid? excludeId, CancellationToken cancellationToken)
    {
        var exists = await _categories.Query()
            .AnyAsync(x => x.Slug == slug && (!excludeId.HasValue || x.Id != excludeId.Value), cancellationToken);
        if (exists)
        {
            throw new BusinessException("Bu slug zaten kullaniliyor.");
        }
    }

    private static CategoryType ParseCategoryType(string value)
    {
        if (!Enum.TryParse<CategoryType>(value, true, out var type))
        {
            throw new Common.Exceptions.ValidationException(["Gecersiz kategori tipi."]);
        }

        return type;
    }

    private static string NormalizeSlug(string value)
    {
        var normalized = value.Trim().ToLowerInvariant()
            .Replace('ı', 'i')
            .Replace('ğ', 'g')
            .Replace('ü', 'u')
            .Replace('ş', 's')
            .Replace('ö', 'o')
            .Replace('ç', 'c');

        var chars = normalized.Select(ch => char.IsLetterOrDigit(ch) ? ch : '-').ToArray();
        var slug = new string(chars).Trim('-');
        while (slug.Contains("--", StringComparison.Ordinal))
        {
            slug = slug.Replace("--", "-", StringComparison.Ordinal);
        }

        return string.IsNullOrWhiteSpace(slug)
            ? throw new Common.Exceptions.ValidationException(["Gecerli bir slug olusturulamadi."])
            : slug;
    }
}
