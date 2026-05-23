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

public enum ReservationStatus
{
    PendingPayment = 1,
    Confirmed = 2,
    Cancelled = 3,
    Completed = 4
}

public enum PaymentStatus
{
    Pending = 1,
    Paid = 2,
    Failed = 3,
    Refunded = 4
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
    Support = 5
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
    Location = 5
}
