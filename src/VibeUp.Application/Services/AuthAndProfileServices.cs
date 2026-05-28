using VibeUp.Application.Abstractions;
using VibeUp.Application.Common.Models;
using VibeUp.Application.Common.Exceptions;
using VibeUp.Application.Extensions;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using FluentValidation;
using Mapster;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public sealed class AuthService : ServiceBase, IAuthService
{ 
    private readonly IRepository<User> _users;
    private readonly IRepository<RefreshToken> _refreshTokens;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IPasswordHasher _passwordHasher;
    private readonly IJwtTokenService _jwtTokenService;
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly ICurrentUserService _currentUserService;
    private readonly IValidator<RegisterRequest> _registerValidator;
    private readonly IValidator<LoginRequest> _loginValidator;
    private readonly IValidator<RefreshTokenRequest> _refreshValidator;

    public AuthService(
        IRepository<User> users,
        IRepository<RefreshToken> refreshTokens,
        IUnitOfWork unitOfWork,
        IPasswordHasher passwordHasher,
        IJwtTokenService jwtTokenService,
        IDateTimeProvider dateTimeProvider,
        ICurrentUserService currentUserService,
        IValidator<RegisterRequest> registerValidator,
        IValidator<LoginRequest> loginValidator,
        IValidator<RefreshTokenRequest> refreshValidator)
    {
        _users = users;
        _refreshTokens = refreshTokens;
        _unitOfWork = unitOfWork;
        _passwordHasher = passwordHasher;
        _jwtTokenService = jwtTokenService;
        _dateTimeProvider = dateTimeProvider;
        _currentUserService = currentUserService;
        _registerValidator = registerValidator;
        _loginValidator = loginValidator;
        _refreshValidator = refreshValidator;
    }

    public async Task<AuthResponse> RegisterAsync(RegisterRequest request, CancellationToken cancellationToken = default)
    {
        await ValidateAsync(_registerValidator, request, cancellationToken);

        if (await _users.Query().AnyAsync(x => x.Email == request.Email, cancellationToken))
        {
            throw new BusinessException("Email zaten kayitli.");
        }

        if (await _users.Query().AnyAsync(x => x.Phone == request.Phone, cancellationToken))
        {
            throw new BusinessException("Telefon zaten kayitli.");
        }

        var user = new User
        {
            FullName = request.FullName,
            Email = request.Email.Trim().ToLowerInvariant(),
            Phone = request.Phone.Trim(),
            PasswordHash = _passwordHasher.Hash(request.Password),
            Role = Domain.Enums.UserRole.User,
            IsActive = true
        };

        await _users.AddAsync(user, cancellationToken);
        await _unitOfWork.SaveChangesAsync(cancellationToken);

        return await CreateAuthResponseAsync(user, cancellationToken);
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

        return SocialMapping.ToUserResponse(user);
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

        return new AuthResponse
        {
            AccessToken = tokenPair.AccessToken,
            RefreshToken = refreshToken.Token,
            ExpiresAt = tokenPair.ExpiresAt,
            User = SocialMapping.ToUserResponse(user)
        };
    }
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
    private readonly IDateTimeProvider _dateTimeProvider;
    private readonly IValidator<UpdateProfileRequest> _validator;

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
        IDateTimeProvider dateTimeProvider,
        IValidator<UpdateProfileRequest> validator)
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
        _dateTimeProvider = dateTimeProvider;
        _validator = validator;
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
        user.ShowPastEvents = request.ShowPastEvents;
        user.ShowActiveEvents = request.ShowActiveEvents;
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

        return new PagedResult<UserResponse>
        {
            Items = items,
            Page = page,
            PageSize = pageSize,
            TotalCount = totalCount
        };
    }

    private async Task<UserResponse> BuildUserResponseAsync(User user, Guid? viewerUserId, CancellationToken cancellationToken)
    {
        var isOwnProfile = viewerUserId == user.Id;
        var isBlockedByCurrentUser = viewerUserId.HasValue && await _blocks.Query()
            .AsNoTracking()
            .AnyAsync(x => x.BlockerUserId == viewerUserId.Value && x.BlockedUserId == user.Id, cancellationToken);
        var hasBlockedCurrentUser = viewerUserId.HasValue && await _blocks.Query()
            .AsNoTracking()
            .AnyAsync(x => x.BlockerUserId == user.Id && x.BlockedUserId == viewerUserId.Value, cancellationToken);
        var relationship = viewerUserId.HasValue && !isOwnProfile
            ? await _socialGraphService.GetRelationshipStatusAsync(viewerUserId.Value, user.Id, cancellationToken)
            : "Self";
        var canView = isOwnProfile || (!isBlockedByCurrentUser && !hasBlockedCurrentUser &&
            await _socialGraphService.CanViewAsync(viewerUserId, user.Id, user.ProfileVisibility.ToString(), cancellationToken));
        var canMessage = viewerUserId.HasValue && !isOwnProfile &&
            await _socialGraphService.CanMessageAsync(viewerUserId.Value, user.Id, cancellationToken);

        var followerCount = await _follows.Query().AsNoTracking().CountAsync(x => x.FollowingUserId == user.Id && x.Status == Domain.Enums.FollowStatus.Accepted, cancellationToken);
        var followingCount = await _follows.Query().AsNoTracking().CountAsync(x => x.FollowerUserId == user.Id && x.Status == Domain.Enums.FollowStatus.Accepted, cancellationToken);
        var friendCount = await _follows.Query().AsNoTracking().CountAsync(x =>
            x.FollowerUserId == user.Id &&
            x.Status == Domain.Enums.FollowStatus.Accepted &&
            _follows.Query().Any(y => y.FollowerUserId == x.FollowingUserId && y.FollowingUserId == user.Id && y.Status == Domain.Enums.FollowStatus.Accepted), cancellationToken);
        var postCount = await _posts.Query().AsNoTracking().CountAsync(x => x.AuthorUserId == user.Id, cancellationToken);
        var storyCount = await _stories.Query().AsNoTracking().CountAsync(x => x.AuthorUserId == user.Id && x.ExpiresAt > _dateTimeProvider.UtcNow, cancellationToken);

        return SocialMapping.ToUserResponse(user, followerCount, followingCount, friendCount, postCount, storyCount, relationship, canView, canMessage, isBlockedByCurrentUser, hasBlockedCurrentUser);
    }
}

public sealed class CategoryService : ICategoryService
{
    private readonly IRepository<Category> _categories;
    public CategoryService(IRepository<Category> categories)
    {
        _categories = categories;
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
}
