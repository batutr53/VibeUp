namespace VibeUp.Contracts.Responses;

public sealed class EventListItemResponse
{
    public Guid Id { get; set; }
    public Guid? ClubId { get; set; }
    public string? ClubName { get; set; }
    public Guid? RecurrenceGroupId { get; set; }
    public int RecurrenceIndex { get; set; }
    public string Title { get; set; } = string.Empty;
    public string CategoryName { get; set; } = string.Empty;
    public string CategoryIconName { get; set; } = string.Empty;
    public string OrganizerName { get; set; } = string.Empty;
    public decimal OrganizerRating { get; set; }
    public string? CoverImageUrl { get; set; }
    public string City { get; set; } = string.Empty;
    public string District { get; set; } = string.Empty;
    public string LocationName { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public DateTime StartDate { get; set; }
    public DateTime EndDate { get; set; }
    public int MaxParticipants { get; set; }
    public int CurrentParticipants { get; set; }
    public int RemainingParticipantCount { get; set; }
    public decimal PricePerPerson { get; set; }
    public bool RequiresApproval { get; set; }
    public string Level { get; set; } = string.Empty;
    public string Status { get; set; } = string.Empty;
    public bool IsJoinedByCurrentUser { get; set; }
    public int WaitlistCount { get; set; }
    public bool IsInWaitlistByCurrentUser { get; set; }
    public decimal? DistanceKm { get; set; }
    public EventFriendGoingResponse FriendsGoing { get; set; } = new();
    public bool CanInviteFriends { get; set; }
    public bool CanShare { get; set; }
    public string? MyInviteStatus { get; set; }
    public EventInviteStatsResponse? InviteStats { get; set; }
    public bool IsBoosted { get; set; }
    public DateTime? BoostEndsAt { get; set; }
    public MotorRideDetailResponse? MotorRideDetails { get; set; }
    public FootActivityDetailResponse? FootActivityDetails { get; set; }
}

public sealed class EventDetailResponse
{
    public Guid Id { get; set; }
    public Guid? ClubId { get; set; }
    public string? ClubName { get; set; }
    public Guid? RecurrenceGroupId { get; set; }
    public int RecurrenceIndex { get; set; }
    public string Title { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public CategoryResponse Category { get; set; } = new();
    public UserResponse Organizer { get; set; } = new();
    public string? CoverImageUrl { get; set; }
    public string City { get; set; } = string.Empty;
    public string District { get; set; } = string.Empty;
    public string LocationName { get; set; } = string.Empty;
    public decimal Latitude { get; set; }
    public decimal Longitude { get; set; }
    public DateTime StartDate { get; set; }
    public DateTime EndDate { get; set; }
    public int MaxParticipants { get; set; }
    public int CurrentParticipants { get; set; }
    public decimal PricePerPerson { get; set; }
    public bool RequiresApproval { get; set; }
    public string Level { get; set; } = string.Empty;
    public string Status { get; set; } = string.Empty;
    public SportDetailsResponse? SportDetails { get; set; }
    public MotorRideDetailResponse? MotorRideDetails { get; set; }
    public FootActivityDetailResponse? FootActivityDetails { get; set; }
    public IReadOnlyCollection<EventParticipantResponse> Participants { get; set; } = Array.Empty<EventParticipantResponse>();
    public int WaitlistCount { get; set; }
    public bool IsInWaitlistByCurrentUser { get; set; }
    public decimal? DistanceKm { get; set; }
    public EventFriendGoingResponse FriendsGoing { get; set; } = new();
    public bool CanInviteFriends { get; set; }
    public bool CanShare { get; set; }
    public string? MyInviteStatus { get; set; }
    public EventInviteStatsResponse? InviteStats { get; set; }
    public bool IsBoosted { get; set; }
    public DateTime? BoostEndsAt { get; set; }
}

public sealed class SportDetailsResponse
{
    public string MatchType { get; set; } = string.Empty;
    public int MissingPlayerCount { get; set; }
    public string SkillLevel { get; set; } = string.Empty;
    public Guid? VenueId { get; set; }
    public string? VenueName { get; set; }
}

public sealed class EventParticipantResponse
{
    public Guid Id { get; set; }
    public Guid UserId { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string? AvatarUrl { get; set; }
    public string Status { get; set; } = string.Empty;
    public DateTime JoinedAt { get; set; }
    public DateTime? CheckedInAt { get; set; }
    public bool IsCheckedIn { get; set; }
}

public sealed class RouteEventAccessResponse
{
    public bool CanCreateMapRoute { get; set; }
    public bool HasPremiumAccess { get; set; }
    public bool IsClubOwner { get; set; }
    public bool IsClubMember { get; set; }
    public string AccessSource { get; set; } = "none";
    public PaywallResponse? Paywall { get; set; }
}
