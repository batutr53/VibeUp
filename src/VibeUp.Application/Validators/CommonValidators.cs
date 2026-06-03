using VibeUp.Contracts.Requests;
using FluentValidation;

namespace VibeUp.Application.Validators;

public sealed class RegisterRequestValidator : AbstractValidator<RegisterRequest>
{
    public RegisterRequestValidator()
    {
        RuleFor(x => x.FirstName).NotEmpty().WithMessage("Ad bos olamaz.").MaximumLength(80)
            .When(x => !string.IsNullOrWhiteSpace(x.FirstName) || !string.IsNullOrWhiteSpace(x.LastName));
        RuleFor(x => x.LastName).NotEmpty().WithMessage("Soyad bos olamaz.").MaximumLength(80)
            .When(x => !string.IsNullOrWhiteSpace(x.FirstName) || !string.IsNullOrWhiteSpace(x.LastName));
        RuleFor(x => x.FullName).NotEmpty().WithMessage("Ad soyad bos olamaz.").MaximumLength(150)
            .When(x => string.IsNullOrWhiteSpace(x.FirstName) && string.IsNullOrWhiteSpace(x.LastName));
        RuleFor(x => x.Email).NotEmpty().WithMessage("E-posta zorunludur.").EmailAddress()
            .WithMessage("Gecerli bir e-posta adresi girin.");
        RuleFor(x => x.Phone).Matches(@"^\+?[0-9\s]{10,20}$").When(x => !string.IsNullOrWhiteSpace(x.Phone))
            .WithMessage("Gecerli bir telefon numarasi girin.");
        RuleFor(x => x.Password).NotEmpty().MinimumLength(8);
        RuleFor(x => x.ConfirmPassword).Equal(x => x.Password).When(x => !string.IsNullOrWhiteSpace(x.ConfirmPassword))
            .WithMessage("Sifre tekrari eslesmiyor.");
        RuleFor(x => x.AcceptTerms).Equal(true).WithMessage("Kullanim sartlarini onaylamalisiniz.");
        RuleFor(x => x.AcceptKvkk).Equal(true).WithMessage("KVKK onayini vermelisiniz.");
    }
}

public sealed class LoginRequestValidator : AbstractValidator<LoginRequest>
{
    public LoginRequestValidator()
    {
        RuleFor(x => x.EmailOrPhone).NotEmpty();
        RuleFor(x => x.Password).NotEmpty();
    }
}

public sealed class RefreshTokenRequestValidator : AbstractValidator<RefreshTokenRequest>
{
    public RefreshTokenRequestValidator()
    {
        RuleFor(x => x.RefreshToken).NotEmpty();
    }
}

public sealed class UpdateProfileRequestValidator : AbstractValidator<UpdateProfileRequest>
{
    public UpdateProfileRequestValidator()
    {
        RuleFor(x => x.FullName).NotEmpty();
        RuleFor(x => x.Phone).NotEmpty();
    }
}

public sealed class UpdateBasicProfileRequestValidator : AbstractValidator<UpdateBasicProfileRequest>
{
    public UpdateBasicProfileRequestValidator()
    {
        RuleFor(x => x.Username)
            .NotEmpty().WithMessage("Kullanici adi zorunludur.")
            .MinimumLength(3).MaximumLength(20)
            .Matches(@"^[A-Za-z0-9._]+$").WithMessage("Kullanici adi sadece harf, rakam, nokta ve alt cizgi icerebilir.");
        RuleFor(x => x.BirthDate)
            .NotNull().WithMessage("Dogum tarihi zorunludur.")
            .Must(x => x.HasValue && x.Value <= DateOnly.FromDateTime(DateTime.UtcNow.AddYears(-13)) && x.Value >= DateOnly.FromDateTime(DateTime.UtcNow.AddYears(-100)))
            .WithMessage("Dogum tarihi gecerli olmali ve kullanici en az 13 yasinda olmalidir.");
        RuleFor(x => x.City).NotEmpty().WithMessage("Sehir zorunludur.").MaximumLength(100);
        RuleFor(x => x.District).MaximumLength(100);
        RuleFor(x => x.Bio).MaximumLength(500);
        RuleFor(x => x.Gender).MaximumLength(40);
    }
}

public sealed class CreateEventSportDetailsRequestValidator : AbstractValidator<CreateEventSportDetailsRequest>
{
    public CreateEventSportDetailsRequestValidator()
    {
        RuleFor(x => x.MatchType).NotEmpty();
        RuleFor(x => x.MissingPlayerCount).GreaterThanOrEqualTo(0);
        RuleFor(x => x.SkillLevel).NotEmpty();
    }
}

public sealed class CreateEventRequestValidator : AbstractValidator<CreateEventRequest>
{
    public CreateEventRequestValidator()
    {
        RuleFor(x => x.CategoryId).NotEmpty();
        RuleFor(x => x.Title).NotEmpty();
        RuleFor(x => x.StartDate).Must(x => x > DateTime.UtcNow);
        RuleFor(x => x.EndDate).GreaterThan(x => x.StartDate);
        RuleFor(x => x.MaxParticipants).GreaterThanOrEqualTo(2);
        RuleFor(x => x.PricePerPerson).GreaterThanOrEqualTo(0);
        RuleFor(x => x.Level).NotEmpty();
        When(x => x.SportDetails is not null, () => RuleFor(x => x.SportDetails!).SetValidator(new CreateEventSportDetailsRequestValidator()));
    }
}

public sealed class UpdateEventRequestValidator : AbstractValidator<UpdateEventRequest>
{
    public UpdateEventRequestValidator()
    {
        RuleFor(x => x.Title).NotEmpty();
        RuleFor(x => x.StartDate).Must(x => x > DateTime.UtcNow);
        RuleFor(x => x.EndDate).GreaterThan(x => x.StartDate);
        RuleFor(x => x.MaxParticipants).GreaterThanOrEqualTo(2);
        RuleFor(x => x.PricePerPerson).GreaterThanOrEqualTo(0);
        RuleFor(x => x.Level).NotEmpty();
    }
}

public sealed class CreateTeamRequestValidator : AbstractValidator<CreateTeamRequest>
{
    public CreateTeamRequestValidator()
    {
        RuleFor(x => x.Name).NotEmpty();
        RuleFor(x => x.SportType).NotEmpty();
        RuleFor(x => x.Level).NotEmpty();
        RuleFor(x => x.MaxPlayerCount).GreaterThanOrEqualTo(1);
    }
}

public sealed class CreateTeamJoinRequestValidator : AbstractValidator<CreateTeamJoinRequest>
{
    public CreateTeamJoinRequestValidator()
    {
        RuleFor(x => x.Message).MaximumLength(500);
        RuleFor(x => x.PreferredPosition).MaximumLength(100);
    }
}

public sealed class CreateVenueRequestValidator : AbstractValidator<CreateVenueRequest>
{
    public CreateVenueRequestValidator()
    {
        RuleFor(x => x.Name).NotEmpty();
        RuleFor(x => x.Type).NotEmpty();
        RuleFor(x => x.City).NotEmpty();
        RuleFor(x => x.District).NotEmpty();
        RuleFor(x => x.Address).NotEmpty();
        RuleFor(x => x.Description).NotEmpty().MinimumLength(20).MaximumLength(1000);
        RuleFor(x => x.Latitude).InclusiveBetween(-90, 90);
        RuleFor(x => x.Longitude).InclusiveBetween(-180, 180);
        RuleFor(x => x.PricePerHour).GreaterThan(0);
        RuleFor(x => x.ImageUrl).MaximumLength(500);
        RuleForEach(x => x.GalleryImageUrls).MaximumLength(500);
        RuleForEach(x => x.Amenities).NotEmpty().MaximumLength(100);
        RuleForEach(x => x.Rules).NotEmpty().MaximumLength(500);
    }
}

public sealed class RejectVenueRequestValidator : AbstractValidator<RejectVenueRequest>
{
    public RejectVenueRequestValidator()
    {
        RuleFor(x => x.Reason).NotEmpty().MaximumLength(1000);
    }
}

public sealed class CreateVenueSlotRequestValidator : AbstractValidator<CreateVenueSlotRequest>
{
    public CreateVenueSlotRequestValidator()
    {
        RuleFor(x => x.StartTime).Must(x => x > DateTime.UtcNow);
        RuleFor(x => x.EndTime).GreaterThan(x => x.StartTime);
        RuleFor(x => x.Price).GreaterThanOrEqualTo(0);
    }
}

public sealed class CreateReservationRequestValidator : AbstractValidator<CreateReservationRequest>
{
    public CreateReservationRequestValidator()
    {
        RuleFor(x => x.VenueId).NotEmpty();
        RuleFor(x => x.SlotId).NotEmpty();
    }
}

public sealed class CreateReviewRequestValidator : AbstractValidator<CreateReviewRequest>
{
    public CreateReviewRequestValidator()
    {
        RuleFor(x => x.Rating).InclusiveBetween(1, 5);
        RuleFor(x => x.Comment).NotEmpty().MaximumLength(1000);
        RuleFor(x => x).Must(x => x.ReviewedUserId.HasValue || x.VenueId.HasValue || x.EventId.HasValue)
            .WithMessage("En az bir hedef secilmelidir.");
    }
}

public sealed class CreateComplaintRequestValidator : AbstractValidator<CreateComplaintRequest>
{
    public CreateComplaintRequestValidator()
    {
        RuleFor(x => x.Reason).NotEmpty();
        RuleFor(x => x.Description).NotEmpty();
        RuleFor(x => x)
            .Must(x => x.TargetUserId.HasValue || x.EventId.HasValue || x.VenueId.HasValue || x.PostId.HasValue || x.PostCommentId.HasValue || x.ClubId.HasValue || x.ChatRoomId.HasValue || x.ChatMessageId.HasValue)
            .WithMessage("Sikayet icin en az bir hedef secilmelidir.");
    }
}

public sealed class SendChatMessageRequestValidator : AbstractValidator<SendChatMessageRequest>
{
    public SendChatMessageRequestValidator()
    {
        RuleFor(x => x.Text)
            .NotEmpty()
            .Must(x => !string.IsNullOrWhiteSpace(x))
            .MaximumLength(1000);
    }
}

public sealed class SendChatAttachmentRequestValidator : AbstractValidator<SendChatAttachmentRequest>
{
    public SendChatAttachmentRequestValidator()
    {
        RuleFor(x => x.Text)
            .MaximumLength(1000);
    }
}

public sealed class CreateChatAnnouncementRequestValidator : AbstractValidator<CreateChatAnnouncementRequest>
{
    public CreateChatAnnouncementRequestValidator()
    {
        RuleFor(x => x.Text)
            .NotEmpty()
            .Must(x => !string.IsNullOrWhiteSpace(x))
            .MaximumLength(1000);
    }
}

public sealed class MarkChatAsReadRequestValidator : AbstractValidator<MarkChatAsReadRequest>
{
    public MarkChatAsReadRequestValidator()
    {
        RuleFor(x => x.LastReadMessageId).NotEmpty();
    }
}

public sealed class UpdateChatMessageRequestValidator : AbstractValidator<UpdateChatMessageRequest>
{
    public UpdateChatMessageRequestValidator()
    {
        RuleFor(x => x.Text)
            .NotEmpty()
            .Must(x => !string.IsNullOrWhiteSpace(x))
            .MaximumLength(1000);
    }
}

public sealed class ModerateChatMemberRequestValidator : AbstractValidator<ModerateChatMemberRequest>
{
    public ModerateChatMemberRequestValidator()
    {
        RuleFor(x => x.Reason)
            .MaximumLength(250);
    }
}

public sealed class CreateChatReportRequestValidator : AbstractValidator<CreateChatReportRequest>
{
    public CreateChatReportRequestValidator()
    {
        RuleFor(x => x.Reason)
            .NotEmpty()
            .MaximumLength(250);
        RuleFor(x => x.Description)
            .NotEmpty()
            .Must(x => !string.IsNullOrWhiteSpace(x))
            .MaximumLength(1000);
        RuleFor(x => x)
            .Must(x => x.MessageId.HasValue || x.TargetUserId.HasValue)
            .WithMessage("Rapor icin bir mesaj veya kullanici secilmelidir.");
    }
}

public sealed class ChatMessagesQueryValidator : AbstractValidator<ChatMessagesQuery>
{
    public ChatMessagesQueryValidator()
    {
        RuleFor(x => x.Page).GreaterThanOrEqualTo(1);
        RuleFor(x => x.PageSize).GreaterThanOrEqualTo(1).LessThanOrEqualTo(100);
        RuleFor(x => x.Search).MaximumLength(100);
    }
}

public sealed class CreateCategoryRequestValidator : AbstractValidator<CreateCategoryRequest>
{
    public CreateCategoryRequestValidator()
    {
        RuleFor(x => x.Name).NotEmpty().WithMessage("Kategori adi zorunludur.").MaximumLength(100);
        RuleFor(x => x.Slug).MaximumLength(100).When(x => !string.IsNullOrWhiteSpace(x.Slug));
        RuleFor(x => x.Type).NotEmpty().WithMessage("Kategori tipi zorunludur.");
        RuleFor(x => x.IconName).NotEmpty().WithMessage("Ikon adi zorunludur.").MaximumLength(80);
        RuleFor(x => x.DisplayOrder).GreaterThanOrEqualTo(0).When(x => x.DisplayOrder.HasValue);
    }
}

public sealed class UpdateCategoryRequestValidator : AbstractValidator<UpdateCategoryRequest>
{
    public UpdateCategoryRequestValidator()
    {
        RuleFor(x => x.Name).MaximumLength(100).When(x => !string.IsNullOrWhiteSpace(x.Name));
        RuleFor(x => x.Slug).MaximumLength(100).When(x => !string.IsNullOrWhiteSpace(x.Slug));
        RuleFor(x => x.IconName).MaximumLength(80).When(x => !string.IsNullOrWhiteSpace(x.IconName));
        RuleFor(x => x.DisplayOrder).GreaterThanOrEqualTo(0).When(x => x.DisplayOrder.HasValue);
    }
}
