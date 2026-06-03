namespace VibeUp.Domain.Enums;

public enum UserRole
{
    User = 1,
    VenueOwner = 2,
    Admin = 3
}

public enum CategoryType
{
    Sport = 1,
    Social = 2,
    Entertainment = 3,
    Dating = 4,
    Other = 5,
    Motor = 6,
    FootActivity = 7
}

public enum FootActivityMode
{
    Walk = 1,
    Run = 2
}

public enum FootActivitySessionStatus
{
    Scheduled = 1,
    Briefing = 2,
    InProgress = 3,
    AtRestStop = 4,
    Completed = 5,
    Cancelled = 6
}

public enum MotorRideSessionStatus
{
    Scheduled = 1,
    Briefing = 2,
    InProgress = 3,
    AtRestStop = 4,
    Completed = 5,
    Cancelled = 6
}

public enum EventLevel
{
    Beginner = 1,
    Intermediate = 2,
    Advanced = 3,
    Competitive = 4,
    Social = 5
}

public enum EventStatus
{
    Draft = 1,
    Published = 2,
    Cancelled = 3,
    Completed = 4
}

public enum EventParticipantStatus
{
    Pending = 1,
    Approved = 2,
    Rejected = 3,
    Cancelled = 4
}

public enum TeamLevel
{
    Beginner = 1,
    Intermediate = 2,
    Advanced = 3,
    Competitive = 4
}

public enum TeamMemberRole
{
    Captain = 1,
    Player = 2
}

public enum JoinRequestStatus
{
    Pending = 1,
    Approved = 2,
    Rejected = 3,
    Cancelled = 4
}

public enum VenueType
{
    FootballField = 1,
    TennisCourt = 2,
    VolleyballCourt = 3,
    BasketballCourt = 4,
    TableTennis = 5,
    Cafe = 6,
    Cinema = 7,
    Other = 8
}

public enum VenueApprovalStatus
{
    Draft = 1,
    PendingReview = 2,
    Approved = 3,
    Rejected = 4,
    Suspended = 5
}

public enum ReservationStatus
{
    PendingPayment = 1,
    Confirmed = 2,
    Cancelled = 3,
    Completed = 4,
    NoShow = 5
}

public enum PaymentStatus
{
    Pending = 1,
    Paid = 2,
    Failed = 3,
    Refunded = 4,
    PartiallyRefunded = 5
}

public enum ComplaintStatus
{
    Open = 1,
    InReview = 2,
    Resolved = 3,
    Rejected = 4
}

public enum EventInvitationStatus
{
    Pending = 1,
    Accepted = 2,
    Declined = 3,
    Cancelled = 4,
    Expired = 5
}

public enum EventInviteType
{
    InAppUserInvite = 1,
    ExternalShareLink = 2,
    GroupInvite = 3,
    ClubInvite = 4
}

public enum ChatRoomType
{
    Event = 1,
    Team = 2,
    Reservation = 3,
    Direct = 4,
    Support = 5,
    Club = 6
}

public enum ChatMemberRole
{
    Owner = 1,
    Moderator = 2,
    Member = 3
}

public enum ChatMessageType
{
    Text = 1,
    System = 2,
    Announcement = 3,
    Image = 4,
    Location = 5,
    Video = 6,
    PostShare = 7,
    EventShare = 8,
    StoryReply = 9,
    File = 10
}

public enum SocialVisibility
{
    Public = 1,
    Followers = 2,
    Friends = 3,
    Private = 4,
    Custom = 5
}

public enum MessagePermission
{
    Everyone = 1,
    Followers = 2,
    Friends = 3,
    Nobody = 4
}

public enum FollowStatus
{
    Pending = 1,
    Accepted = 2,
    Rejected = 3
}

public enum SocialMediaType
{
    Text = 1,
    Image = 2,
    Video = 3
}

public enum StoryReactionType
{
    Like = 1,
    Love = 2,
    Laugh = 3,
    Wow = 4,
    Sad = 5
}

public enum ClubVisibility
{
    Public = 1,
    Private = 2
}

public enum ClubMemberRole
{
    Owner = 1,
    Moderator = 2,
    Member = 3
}

public enum ClubJoinRequestStatus
{
    Pending = 1,
    Approved = 2,
    Rejected = 3,
    Cancelled = 4
}

public enum BadgeCategory
{
    Participation = 1,
    CheckIn = 2,
    Organizer = 3,
    Social = 4,
    Profile = 5,
    Trust = 6,
    Club = 7,
    Activity = 8,
    Seasonal = 9
}

public enum BadgeRequirementType
{
    EventJoinedCount = 1,
    EventCreatedCount = 2,
    CheckInCount = 3,
    FollowerCount = 4,
    PostCount = 5,
    StoryCount = 6,
    ProfileCompleted = 7,
    PhoneVerified = 8,
    EmailVerified = 9,
    ClubJoinedCount = 10,
    ClubCreatedCount = 11,
    ActivityCategoryJoinedCount = 12,
    TrustedUserCriteria = 13
}

public enum GamificationSourceType
{
    Event = 1,
    CheckIn = 2,
    Post = 3,
    Story = 4,
    Follow = 5,
    Profile = 6,
    Club = 7,
    Review = 8,
    System = 9
}

public enum XpReason
{
    EventJoined = 1,
    EventCheckIn = 2,
    EventCreated = 3,
    PositiveReviewReceived = 4,
    PostCreated = 5,
    StoryCreated = 6,
    FirstFollower = 7,
    ProfileCompleted = 8,
    ClubJoined = 9,
    ClubCreated = 10
}

public enum ReportTargetType
{
    User = 1,
    Post = 2,
    Comment = 3,
    Message = 4,
    Club = 5,
    Event = 6,
    Venue = 7
}

public enum PlanType
{
    Free = 1,
    Plus = 2,
    OrganizerPro = 3,
    ClubPro = 4,
    Enterprise = 5
}

public enum SubscriptionStatus
{
    Trialing = 1,
    Active = 2,
    PastDue = 3,
    Cancelled = 4,
    Expired = 5,
    Suspended = 6
}

public enum PaymentProvider
{
    Manual = 1,
    Mock = 2,
    Stripe = 3,
    Iyzico = 4,
    PayTR = 5,
    AppStore = 6,
    GooglePlay = 7,
    TrPos = 8
}

public enum LimitPeriod
{
    None = 1,
    Daily = 2,
    Weekly = 3,
    Monthly = 4,
    Yearly = 5,
    Lifetime = 6
}

public enum UsagePeriod
{
    Daily = 1,
    Weekly = 2,
    Monthly = 3,
    Yearly = 4,
    Lifetime = 5
}

public enum FeatureOverrideTargetType
{
    User = 1,
    Club = 2
}

public enum PremiumPurchaseType
{
    EventBoost = 1,
    ProfileBoost = 2,
    ClubBoost = 3,
    AiCredits = 4,
    ExtraInvites = 5,
    ExtraParticipants = 6
}

public enum PremiumPurchaseTargetType
{
    Event = 1,
    User = 2,
    Club = 3
}

public enum PremiumPurchaseStatus
{
    Pending = 1,
    Paid = 2,
    Failed = 3,
    Refunded = 4,
    Cancelled = 5,
    Expired = 6
}

public enum PaymentTransactionType
{
    Subscription = 1,
    OneTimePurchase = 2,
    Refund = 3
}

public enum PaymentProviderTransactionStatus
{
    Pending = 1,
    Succeeded = 2,
    Failed = 3,
    Cancelled = 4
}
