using VibeUp.Application.Abstractions;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Persistence;

public sealed class AppDbInitializer : IAppDbInitializer
{
    private readonly VibeUpDbContext _dbContext;
    private readonly IPasswordHasher _passwordHasher;
    private readonly IDateTimeProvider _dateTimeProvider;

    public AppDbInitializer(VibeUpDbContext dbContext, IPasswordHasher passwordHasher, IDateTimeProvider dateTimeProvider)
    {
        _dbContext = dbContext;
        _passwordHasher = passwordHasher;
        _dateTimeProvider = dateTimeProvider;
    }

    public async Task InitializeAsync(CancellationToken cancellationToken = default)
    {
        await _dbContext.Database.MigrateAsync(cancellationToken);
        await SeedBadgeDefinitionsAsync(cancellationToken);
        await EnsureMotorCategoryAsync(cancellationToken);
        await EnsureFootCategoriesAsync(cancellationToken);
        await EnsureCategoryIconsAsync(cancellationToken);
        await PlanSeedData.SeedAsync(_dbContext, cancellationToken);

        if (await _dbContext.Users.AnyAsync(cancellationToken))
        {
            return;
        }

        var now = _dateTimeProvider.UtcNow;

        var adminUser = new User
        {
            FullName = "VibeUp Admin",
            Email = "admin@vibeup.local",
            Phone = "+905000000001",
            PasswordHash = _passwordHasher.Hash("Password123!"),
            Role = UserRole.Admin,
            IsActive = true
        };

        var normalUser = new User
        {
            FullName = "Batuhan Turk",
            Email = "batuhan@example.com",
            Phone = "+905555555555",
            PasswordHash = _passwordHasher.Hash("Password123!"),
            Role = UserRole.User,
            IsActive = true
        };

        var venueOwner = new User
        {
            FullName = "VibeUp Venue Owner",
            Email = "owner@vibeup.local",
            Phone = "+905000000002",
            PasswordHash = _passwordHasher.Hash("Password123!"),
            Role = UserRole.VenueOwner,
            IsActive = true
        };

        var categories = new List<Category>
        {
            CreateCategory("Futbol", "futbol", CategoryType.Sport, "sports_soccer", 1),
            CreateCategory("Voleybol", "voleybol", CategoryType.Sport, "sports_volleyball", 2),
            CreateCategory("Basketbol", "basketbol", CategoryType.Sport, "sports_basketball", 3),
            CreateCategory("Tenis", "tenis", CategoryType.Sport, "sports_tennis", 4),
            CreateCategory("Masa tenisi", "masa-tenisi", CategoryType.Sport, "table_restaurant", 5),
            CreateCategory("Kahve", "kahve", CategoryType.Social, "local_cafe", 6),
            CreateCategory("Sinema", "sinema", CategoryType.Entertainment, "movie", 7),
            CreateCategory("Date", "date", CategoryType.Dating, "favorite", 8),
            CreateCategory("Yuruyus", "yuruyus", CategoryType.Social, "directions_walk", 9),
            CreateCategory("Motor Surusu", "motor-surus", CategoryType.Motor, "two_wheeler", 10)
        };

        await _dbContext.Users.AddRangeAsync(new[] { adminUser, normalUser, venueOwner }, cancellationToken);
        await _dbContext.Categories.AddRangeAsync(categories, cancellationToken);
        await _dbContext.SaveChangesAsync(cancellationToken);

        var venues = new List<Venue>
        {
            CreateVenue(venueOwner.Id, "Arena Hali Saha", VenueType.FootballField, "Istanbul", "Kadikoy", "Moda Cad. 1", 41.000001m, 29.000001m, 1200),
            CreateVenue(venueOwner.Id, "Kort Plus", VenueType.TennisCourt, "Istanbul", "Besiktas", "Levent Cad. 5", 41.000002m, 29.000002m, 900),
            CreateVenue(venueOwner.Id, "File Voleybol", VenueType.VolleyballCourt, "Istanbul", "Atasehir", "Atasehir 12", 41.000003m, 29.000003m, 850),
            CreateVenue(venueOwner.Id, "Potada Basket", VenueType.BasketballCourt, "Istanbul", "Uskudar", "Acibadem 8", 41.000004m, 29.000004m, 950),
            CreateVenue(venueOwner.Id, "Cafe Route", VenueType.Cafe, "Istanbul", "Kadikoy", "Bahariye 20", 41.000005m, 29.000005m, 500)
        };

        await _dbContext.Venues.AddRangeAsync(venues, cancellationToken);
        await _dbContext.SaveChangesAsync(cancellationToken);

        var slots = new List<VenueSlot>();
        foreach (var venue in venues)
        {
            for (var i = 1; i <= 5; i++)
            {
                slots.Add(new VenueSlot
                {
                    VenueId = venue.Id,
                    StartTime = now.Date.AddDays(1).AddHours(8 + i * 2),
                    EndTime = now.Date.AddDays(1).AddHours(10 + i * 2),
                    Price = venue.PricePerHour,
                    IsAvailable = true
                });
            }
        }

        await _dbContext.VenueSlots.AddRangeAsync(slots, cancellationToken);
        await _dbContext.SaveChangesAsync(cancellationToken);

        var events = CreateEvents(categories, normalUser, venueOwner, venues, now);
        await _dbContext.Events.AddRangeAsync(events, cancellationToken);
        await _dbContext.SaveChangesAsync(cancellationToken);

        var sportDetails = events.Take(5).Select((evt, index) => new EventSportDetail
        {
            EventId = evt.Id,
            MatchType = index % 2 == 0 ? "5v5" : "Casual",
            MissingPlayerCount = 2 + index,
            SkillLevel = evt.Level.ToString(),
            VenueId = venues[index % venues.Count].Id
        }).ToList();

        await _dbContext.EventSportDetails.AddRangeAsync(sportDetails, cancellationToken);

        var participants = events.Take(3).Select(evt => new EventParticipant
        {
            EventId = evt.Id,
            UserId = venueOwner.Id,
            Status = EventParticipantStatus.Approved,
            JoinedAt = now,
            ApprovedAt = now
        }).ToList();
        await _dbContext.EventParticipants.AddRangeAsync(participants, cancellationToken);

        var teams = new List<Team>
        {
            CreateTeam(normalUser, "Moda FC", "Futbol", TeamLevel.Intermediate, "Kadikoy", "Moda", 12, "Kaleci, Defans"),
            CreateTeam(normalUser, "Volley Vibe", "Voleybol", TeamLevel.Beginner, "Besiktas", "Levent", 10, "Pasor"),
            CreateTeam(venueOwner, "Street Hoops", "Basketbol", TeamLevel.Advanced, "Atasehir", "Atasehir", 8, "Guard"),
            CreateTeam(venueOwner, "Weekend Tennis", "Tenis", TeamLevel.Intermediate, "Uskudar", "Acibadem", 6, "Partner")
        };
        await _dbContext.Teams.AddRangeAsync(teams, cancellationToken);
        await _dbContext.SaveChangesAsync(cancellationToken);

        var members = teams.Select(team => new TeamMember
        {
            TeamId = team.Id,
            UserId = team.CaptainUserId,
            Role = TeamMemberRole.Captain,
            JoinedAt = now
        }).ToList();
        await _dbContext.TeamMembers.AddRangeAsync(members, cancellationToken);

        var extraTeamMembers = new List<TeamMember>
        {
            new() { TeamId = teams[0].Id, UserId = venueOwner.Id, Role = TeamMemberRole.Player, JoinedAt = now },
            new() { TeamId = teams[2].Id, UserId = normalUser.Id, Role = TeamMemberRole.Player, JoinedAt = now }
        };
        teams[0].PlayerCount += 1;
        teams[2].PlayerCount += 1;
        await _dbContext.TeamMembers.AddRangeAsync(extraTeamMembers, cancellationToken);

        var reservation1 = CreateReservation(venues[0], slots[0], normalUser, events[0], now);
        var reservation2 = CreateReservation(venues[1], slots[5], venueOwner, null, now);
        slots[0].IsReserved = true;
        slots[0].IsAvailable = false;
        slots[5].IsReserved = true;
        slots[5].IsAvailable = false;
        await _dbContext.Reservations.AddRangeAsync(new[] { reservation1, reservation2 }, cancellationToken);

        var notifications = new List<Notification>
        {
            new() { UserId = normalUser.Id, Title = "Hos geldin", Body = "Ilk etkinligini olustur.", Type = "Welcome" },
            new() { UserId = venueOwner.Id, Title = "Rezervasyon alindi", Body = "Yeni rezervasyon bekliyor.", Type = "Reservation" }
        };
        await _dbContext.Notifications.AddRangeAsync(notifications, cancellationToken);

        var eventChatRooms = events.Select(evt => new ChatRoom
        {
            Type = ChatRoomType.Event,
            Title = evt.Title,
            EventId = evt.Id,
            CreatedByUserId = evt.OrganizerUserId,
            IsActive = true,
            IsReadOnly = false
        }).ToList();
        var teamChatRooms = teams.Select(team => new ChatRoom
        {
            Type = ChatRoomType.Team,
            Title = team.Name,
            TeamId = team.Id,
            CreatedByUserId = team.CaptainUserId,
            IsActive = true,
            IsReadOnly = false
        }).ToList();

        await _dbContext.ChatRooms.AddRangeAsync(eventChatRooms, cancellationToken);
        await _dbContext.ChatRooms.AddRangeAsync(teamChatRooms, cancellationToken);
        await _dbContext.SaveChangesAsync(cancellationToken);

        var eventChatMembers = new List<ChatMember>();
        foreach (var room in eventChatRooms)
        {
            var evt = events.First(x => x.Id == room.EventId);
            eventChatMembers.Add(new ChatMember
            {
                ChatRoomId = room.Id,
                UserId = evt.OrganizerUserId,
                Role = ChatMemberRole.Owner,
                JoinedAt = now,
                CanSendMessage = true
            });
        }

        foreach (var participant in participants)
        {
            var room = eventChatRooms.First(x => x.EventId == participant.EventId);
            eventChatMembers.Add(new ChatMember
            {
                ChatRoomId = room.Id,
                UserId = participant.UserId,
                Role = ChatMemberRole.Member,
                JoinedAt = participant.JoinedAt,
                CanSendMessage = true
            });
        }

        var teamChatMembers = new List<ChatMember>();
        foreach (var room in teamChatRooms)
        {
            var team = teams.First(x => x.Id == room.TeamId);
            teamChatMembers.Add(new ChatMember
            {
                ChatRoomId = room.Id,
                UserId = team.CaptainUserId,
                Role = ChatMemberRole.Owner,
                JoinedAt = now,
                CanSendMessage = true
            });
        }

        foreach (var member in extraTeamMembers)
        {
            var room = teamChatRooms.First(x => x.TeamId == member.TeamId);
            teamChatMembers.Add(new ChatMember
            {
                ChatRoomId = room.Id,
                UserId = member.UserId,
                Role = ChatMemberRole.Member,
                JoinedAt = member.JoinedAt,
                CanSendMessage = true
            });
        }

        eventChatMembers = eventChatMembers
            .GroupBy(x => new { x.ChatRoomId, x.UserId })
            .Select(x => x.OrderBy(member => member.Role == ChatMemberRole.Owner ? 0 : 1).First())
            .ToList();
        teamChatMembers = teamChatMembers
            .GroupBy(x => new { x.ChatRoomId, x.UserId })
            .Select(x => x.OrderBy(member => member.Role == ChatMemberRole.Owner ? 0 : 1).First())
            .ToList();

        await _dbContext.ChatMembers.AddRangeAsync(eventChatMembers, cancellationToken);
        await _dbContext.ChatMembers.AddRangeAsync(teamChatMembers, cancellationToken);
        await _dbContext.SaveChangesAsync(cancellationToken);

        var chatMessages = new List<ChatMessage>();
        foreach (var room in eventChatRooms.Take(3))
        {
            var evt = events.First(x => x.Id == room.EventId);
            chatMessages.Add(new ChatMessage
            {
                ChatRoomId = room.Id,
                Type = ChatMessageType.System,
                Text = "Etkinlik sohbet grubu oluşturuldu.",
                CreatedAt = now.AddMinutes(-30)
            });
            chatMessages.Add(new ChatMessage
            {
                ChatRoomId = room.Id,
                SenderUserId = evt.OrganizerUserId,
                Type = ChatMessageType.Text,
                Text = $"{evt.Title} için herkes hazır mı?",
                CreatedAt = now.AddMinutes(-20)
            });
            var joinedUserId = participants.FirstOrDefault(x => x.EventId == evt.Id)?.UserId;
            if (joinedUserId.HasValue)
            {
                chatMessages.Add(new ChatMessage
                {
                    ChatRoomId = room.Id,
                    SenderUserId = joinedUserId.Value,
                    Type = ChatMessageType.Text,
                    Text = "Ben hazırım, görüşürüz.",
                    CreatedAt = now.AddMinutes(-10)
                });
            }
        }

        foreach (var room in teamChatRooms.Take(2))
        {
            var team = teams.First(x => x.Id == room.TeamId);
            chatMessages.Add(new ChatMessage
            {
                ChatRoomId = room.Id,
                Type = ChatMessageType.System,
                Text = "Takım sohbet grubu oluşturuldu.",
                CreatedAt = now.AddMinutes(-25)
            });
            chatMessages.Add(new ChatMessage
            {
                ChatRoomId = room.Id,
                SenderUserId = team.CaptainUserId,
                Type = ChatMessageType.Text,
                Text = $"{team.Name} için idman planını burada konuşalım.",
                CreatedAt = now.AddMinutes(-15)
            });
        }

        await _dbContext.ChatMessages.AddRangeAsync(chatMessages, cancellationToken);
        await _dbContext.SaveChangesAsync(cancellationToken);

        foreach (var room in eventChatRooms.Concat(teamChatRooms))
        {
            var lastMessage = await _dbContext.ChatMessages
                .Where(x => x.ChatRoomId == room.Id)
                .OrderByDescending(x => x.CreatedAt)
                .FirstOrDefaultAsync(cancellationToken);

            if (lastMessage is null)
            {
                continue;
            }

            room.LastMessageText = lastMessage.Text;
            room.LastMessageAt = lastMessage.CreatedAt;
        }

        await _dbContext.SaveChangesAsync(cancellationToken);
    }

    private async Task EnsureMotorCategoryAsync(CancellationToken cancellationToken)
    {
        if (await _dbContext.Categories.AnyAsync(x => x.Slug == "motor-surus", cancellationToken))
        {
            return;
        }

        await _dbContext.Categories.AddAsync(CreateCategory("Motor Surusu", "motor-surus", CategoryType.Motor, "two_wheeler", 10), cancellationToken);
        await _dbContext.SaveChangesAsync(cancellationToken);
    }

    private async Task EnsureFootCategoriesAsync(CancellationToken cancellationToken)
    {
        if (!await _dbContext.Categories.AnyAsync(x => x.Slug == "yuruyus", cancellationToken))
        {
            await _dbContext.Categories.AddAsync(CreateCategory("Yuruyus", "yuruyus", CategoryType.FootActivity, "directions_walk", 11), cancellationToken);
        }

        if (!await _dbContext.Categories.AnyAsync(x => x.Slug == "kosu", cancellationToken))
        {
            await _dbContext.Categories.AddAsync(CreateCategory("Kosu", "kosu", CategoryType.FootActivity, "directions_run", 12), cancellationToken);
        }

        await _dbContext.SaveChangesAsync(cancellationToken);
    }

    private async Task EnsureCategoryIconsAsync(CancellationToken cancellationToken)
    {
        var iconBySlug = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase)
        {
            ["masa-tenisi"] = "table_restaurant",
            ["motor-surus"] = "two_wheeler",
            ["yuruyus"] = "directions_walk",
            ["kosu"] = "directions_run"
        };

        var categories = await _dbContext.Categories.ToListAsync(cancellationToken);
        var changed = false;
        foreach (var category in categories)
        {
            if (iconBySlug.TryGetValue(category.Slug, out var icon) &&
                !string.Equals(category.IconName, icon, StringComparison.OrdinalIgnoreCase))
            {
                category.IconName = icon;
                changed = true;
            }
        }

        if (changed)
        {
            await _dbContext.SaveChangesAsync(cancellationToken);
        }
    }

    private static Category CreateCategory(string name, string slug, CategoryType type, string icon, int order) => new()
    {
        Name = name,
        Slug = slug,
        Type = type,
        IconName = icon,
        DisplayOrder = order,
        IsActive = true
    };

    private async Task SeedBadgeDefinitionsAsync(CancellationToken cancellationToken)
    {
        var existing = await _dbContext.BadgeDefinitions.IgnoreQueryFilters().ToDictionaryAsync(x => x.Code, cancellationToken);
        foreach (var seed in BadgeSeedData.Definitions)
        {
            if (existing.TryGetValue(seed.Code, out var badge))
            {
                badge.Name = seed.Name;
                badge.Description = seed.Description;
                badge.Category = seed.Category;
                badge.IconUrl = seed.IconUrl;
                badge.Color = seed.Color;
                badge.RequirementType = seed.RequirementType;
                badge.RequirementValue = seed.RequirementValue;
                badge.RequirementKey = seed.RequirementKey;
                badge.IsActive = seed.IsActive;
                badge.IsSecret = seed.IsSecret;
                badge.SortOrder = seed.SortOrder;
                badge.IsDeleted = false;
                continue;
            }

            await _dbContext.BadgeDefinitions.AddAsync(seed, cancellationToken);
        }

        await _dbContext.SaveChangesAsync(cancellationToken);
    }

    private static Venue CreateVenue(Guid ownerId, string name, VenueType type, string city, string district, string address, decimal lat, decimal lng, decimal price) => new()
    {
        OwnerUserId = ownerId,
        Name = name,
        Type = type,
        Description = $"{name} aciklamasi",
        City = city,
        District = district,
        Address = address,
        Latitude = lat,
        Longitude = lng,
        PricePerHour = price,
        ImageUrl = "https://images.example.com/venue.jpg",
        Rating = 4.5m,
        IsActive = true,
        ApprovalStatus = VenueApprovalStatus.Approved,
        OwnershipProofUrl = "seed://venue-proof",
        OwnershipProofFileName = "seed-proof.pdf",
        SubmittedForReviewAt = DateTime.UtcNow.AddDays(-10),
        ApprovedAt = DateTime.UtcNow.AddDays(-9)
    };

    private static Team CreateTeam(User captain, string name, string sportType, TeamLevel level, string city, string district, int maxPlayers, string positions) => new()
    {
        CaptainUserId = captain.Id,
        Name = name,
        Description = $"{name} aciklamasi",
        SportType = sportType,
        City = city,
        District = district,
        Level = level,
        PlayerCount = 1,
        MaxPlayerCount = maxPlayers,
        IsRecruiting = true,
        OpenPositions = positions,
        LogoUrl = "https://images.example.com/team.png"
    };

    private static List<Event> CreateEvents(IReadOnlyList<Category> categories, User organizer, User secondOrganizer, IReadOnlyList<Venue> venues, DateTime now)
    {
        var values = new List<(string Title, Category Category, string City, string District, string Location, EventLevel Level, decimal Price, User Organizer)>
        {
            ("Aksam Hali Saha", categories[0], "Istanbul", "Kadikoy", "Arena Hali Saha", EventLevel.Intermediate, 250, organizer),
            ("Sabah Voleybol", categories[1], "Istanbul", "Besiktas", "File Voleybol", EventLevel.Beginner, 150, organizer),
            ("3x3 Basket", categories[2], "Istanbul", "Uskudar", "Potada Basket", EventLevel.Advanced, 180, secondOrganizer),
            ("Ciftler Tenis", categories[3], "Istanbul", "Besiktas", "Kort Plus", EventLevel.Intermediate, 220, secondOrganizer),
            ("Masa Tenisi Eslesme", categories[4], "Istanbul", "Kadikoy", "Ping Hub", EventLevel.Social, 80, organizer),
            ("Kahve Bulusmasi", categories[5], "Istanbul", "Kadikoy", "Cafe Route", EventLevel.Social, 60, organizer),
            ("Sinema Gecesi", categories[6], "Istanbul", "Sisli", "City Cinema", EventLevel.Social, 120, secondOrganizer),
            ("Sahil Yuruyusu", categories[8], "Istanbul", "Bakirkoy", "Sahil Parkuru", EventLevel.Beginner, 0, organizer)
        };

        return values.Select((x, index) => new Event
        {
            OrganizerUserId = x.Organizer.Id,
            CategoryId = x.Category.Id,
            Title = x.Title,
            Description = $"{x.Title} etkinligi",
            City = x.City,
            District = x.District,
            LocationName = x.Location,
            Latitude = 41.01m + index / 1000m,
            Longitude = 29.01m + index / 1000m,
            StartDate = now.Date.AddDays(index + 1).AddHours(19),
            EndDate = now.Date.AddDays(index + 1).AddHours(21),
            MaxParticipants = 10 + index,
            CurrentParticipants = index < 3 ? 2 : 1,
            PricePerPerson = x.Price,
            RequiresApproval = index % 2 == 0,
            Level = x.Level,
            Status = EventStatus.Published
        }).ToList();
    }

    private static Reservation CreateReservation(Venue venue, VenueSlot slot, User user, Event? evt, DateTime now) => new()
    {
        VenueId = venue.Id,
        SlotId = slot.Id,
        UserId = user.Id,
        EventId = evt?.Id,
        StartTime = slot.StartTime,
        EndTime = slot.EndTime,
        TotalAmount = slot.Price,
        DepositAmount = Math.Round(slot.Price * 0.20m, 2),
        RemainingAmount = slot.Price - Math.Round(slot.Price * 0.20m, 2),
        Status = ReservationStatus.Confirmed,
        PaymentStatus = PaymentStatus.Paid,
        ConfirmedAt = now
    };
}
