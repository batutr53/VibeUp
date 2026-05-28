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
    Other = 5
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
    Cancelled = 4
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
    StoryReply = 9
}

public enum SocialVisibility
{
    Public = 1,
    Followers = 2,
    Friends = 3,
    Private = 4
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
