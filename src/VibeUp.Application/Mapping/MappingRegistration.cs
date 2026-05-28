using VibeUp.Contracts.Responses;
using VibeUp.Domain.Entities;
using VibeUp.Application.Services;
using Mapster;

namespace VibeUp.Application.Mapping;

public static class MappingRegistration
{
    public static void Register(TypeAdapterConfig config)
    {
        config.NewConfig<User, UserResponse>()
            .Map(dest => dest.Interests, src => SocialMapping.SplitInterests(src.Interests))
            .Map(dest => dest.Role, src => src.Role.ToString());
        config.NewConfig<Category, CategoryResponse>()
            .Map(dest => dest.Type, src => src.Type.ToString());
        config.NewConfig<Review, ReviewResponse>()
            .Map(dest => dest.ReviewerName, src => src.ReviewerUser.FullName);
        config.NewConfig<Complaint, ComplaintResponse>()
            .Map(dest => dest.Status, src => src.Status.ToString());
        config.NewConfig<Notification, NotificationResponse>();
    }
}
