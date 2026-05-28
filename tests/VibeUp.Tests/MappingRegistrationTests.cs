using Mapster;
using VibeUp.Application.Mapping;
using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class MappingRegistrationTests
{
    [Fact]
    public void UserToUserResponse_MapsPipeSeparatedInterestsToCollection()
    {
        var config = new TypeAdapterConfig();
        MappingRegistration.Register(config);

        var user = new User
        {
            Id = Guid.NewGuid(),
            FullName = "Test User",
            Email = "test@vibeup.local",
            Phone = "+905000000000",
            PasswordHash = "hash",
            Role = UserRole.User,
            Interests = "Futbol|Kahve|Sinema"
        };

        var response = user.Adapt<UserResponse>(config);

        Assert.Equal(new[] { "Futbol", "Kahve", "Sinema" }, response.Interests);
        Assert.Equal("User", response.Role);
    }
}
