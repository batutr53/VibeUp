import Foundation

struct VibeUpAPIResponse<T: Decodable>: Decodable {
    let success: Bool
    let message: String?
    let data: T?
    let errors: [String]?
    let errorCode: String?

    var failureMessage: String {
        if let message, !message.isEmpty {
            return message
        }
        if let errors, !errors.isEmpty {
            return errors.joined(separator: "\n")
        }
        if let errorCode, !errorCode.isEmpty {
            return errorCode
        }
        return "Islem tamamlanamadi"
    }
}

struct VibeUpPagedResponse<T: Decodable>: Decodable {
    let items: [T]
    let page: Int?
    let pageSize: Int?
    let totalCount: Int?
    let totalPages: Int?
}

struct VibeUpLoginRequestDTO: Encodable {
    let emailOrPhone: String
    let password: String
}

struct VibeUpRefreshTokenRequestDTO: Encodable {
    let refreshToken: String
}

struct VibeUpCreateEventRequestDTO: Encodable {
    let categoryId: String
    let clubId: String?
    let title: String
    let description: String
    let city: String
    let district: String
    let locationName: String
    let latitude: Double
    let longitude: Double
    let startDate: String
    let endDate: String
    let maxParticipants: Int
    let pricePerPerson: Double
    let requiresApproval: Bool
    let level: String
    let repeatWeeks: Int
    let sportDetails: VibeUpCreateEventSportDetailsRequestDTO?
}

struct VibeUpCreateEventSportDetailsRequestDTO: Encodable {
    let matchType: String
    let missingPlayerCount: Int
    let skillLevel: String
    let venueId: String?
}

struct VibeUpCreateVenueRequestDTO: Encodable {
    let name: String
    let type: String
    let description: String
    let city: String
    let district: String
    let address: String
    let latitude: Double
    let longitude: Double
    let imageUrl: String?
    let galleryImageUrls: [String]
    let amenities: [String]
    let rules: [String]
    let pricePerHour: Double
}

struct VibeUpCreateTeamRequestDTO: Encodable {
    let name: String
    let description: String
    let logoUrl: String?
    let sportType: String
    let city: String
    let district: String
    let level: String
    let maxPlayerCount: Int
    let openPositions: String
}

struct VibeUpCreateReservationRequestDTO: Encodable {
    let venueId: String
    let slotId: String
    let eventId: String?
}

struct VibeUpAuthResponseDTO: Decodable {
    let accessToken: String
    let refreshToken: String
    let expiresAt: String
    let user: VibeUpUserDTO
    let requiresVerification: Bool?
    let verificationChannel: String?
}

struct VibeUpUserDTO: Decodable {
    let id: String
    let fullName: String
    let username: String?
    let email: String
    let phone: String?
    let avatarUrl: String?
    let city: String?
    let district: String?
    let profileCompletionPercent: Int?
    let trustScore: Int?
    let rating: Double?
    let friendCount: Int?
    let postCount: Int?
    let role: String?
}

struct VibeUpCategoryDTO: Decodable {
    let id: String
    let name: String
    let slug: String
    let type: String
    let iconName: String
}

struct VibeUpEventDTO: Decodable {
    let id: String
    let title: String
    let categoryName: String
    let categoryIconName: String?
    let organizerName: String
    let city: String
    let district: String
    let locationName: String
    let startDate: String
    let pricePerPerson: Double
    let remainingParticipantCount: Int?
    let maxParticipants: Int
    let currentParticipants: Int
    let isBoosted: Bool?
}

struct VibeUpVenueDTO: Decodable {
    let id: String
    let name: String
    let type: String
    let city: String
    let district: String
    let rating: Double?
    let pricePerHour: Double?
    let hasAvailableSlotToday: Bool?
    let approvalStatus: String?
    let isVerified: Bool?
    let hasOwnershipProof: Bool?
}

struct VibeUpVenueDetailDTO: Decodable {
    let id: String
    let name: String
    let type: String
    let city: String
    let district: String
    let rating: Double?
    let pricePerHour: Double?
    let availableSlots: [VibeUpVenueSlotDTO]
    let approvalStatus: String?
    let isVerified: Bool?
    let hasOwnershipProof: Bool?
}

struct VibeUpVenueSlotDTO: Decodable {
    let id: String
    let startTime: String
    let endTime: String
    let price: Double
    let isAvailable: Bool
    let isReserved: Bool
}

struct VibeUpTeamDTO: Decodable {
    let id: String
    let name: String
    let sportType: String
    let city: String
    let district: String
    let playerCount: Int?
    let maxPlayerCount: Int?
    let level: String
    let openPositions: String
    let isRecruiting: Bool?
}

struct VibeUpReservationDTO: Decodable {
    let id: String
    let venueId: String
    let venueName: String
    let slotId: String
    let eventId: String?
    let startTime: String
    let endTime: String
    let totalAmount: Double
    let depositAmount: Double
    let remainingAmount: Double
    let status: String
    let paymentStatus: String
}

struct VibeUpOwnerReservationOperationDTO: Decodable {
    let id: String
    let venueId: String
    let venueName: String
    let customerFullName: String
    let startTime: String
    let endTime: String
    let totalAmount: Double
    let remainingAmount: Double
    let status: String
    let paymentStatus: String
    let canCancel: Bool
    let canCollectRemainingPayment: Bool
    let canComplete: Bool
    let canMarkNoShow: Bool
    let canManualRefund: Bool
    let operationHint: String
}

struct VibeUpPremiumSummaryDTO: Decodable {
    let currentPlan: VibeUpCurrentPremiumPlanDTO
    let availablePlans: [VibeUpPremiumPlanDTO]
    let usage: [VibeUpPremiumUsageDTO]
    let entitlements: [String: StringOrBoolValue]?
}

struct VibeUpPremiumPlanDTO: Decodable {
    let code: String
    let name: String
    let description: String?
    let priceMonthly: Double?
    let priceYearly: Double?
    let currency: String?
    let highlightedFeatures: [String]?
}

struct VibeUpCurrentPremiumPlanDTO: Decodable {
    let code: String
    let name: String
    let status: String
    let startedAt: String
    let endsAt: String?
}

struct VibeUpPremiumUsageDTO: Decodable {
    let featureCode: String
    let used: Int
    let limit: Int?
    let period: String
    let remaining: Int?
}

enum StringOrBoolValue: Decodable {
    case string(String)
    case bool(Bool)
    case int(Int)

    init(from decoder: Decoder) throws {
        let container = try decoder.singleValueContainer()
        if let bool = try? container.decode(Bool.self) {
            self = .bool(bool)
        } else if let int = try? container.decode(Int.self) {
            self = .int(int)
        } else {
            self = .string((try? container.decode(String.self)) ?? "")
        }
    }

    var stringValue: String {
        switch self {
        case .string(let value):
            return value
        case .bool(let value):
            return value ? "true" : "false"
        case .int(let value):
            return "\(value)"
        }
    }
}

extension VibeUpUserDTO {
    var displayName: String {
        fullName.isEmpty ? email : fullName
    }
}

extension VibeUpAuthResponseDTO {
    func toSession() -> VibeUpAuthSession {
        VibeUpAuthSession(
            accessToken: accessToken,
            refreshToken: refreshToken,
            expiresAt: expiresAt,
            userId: user.id,
            displayName: user.displayName,
            email: user.email,
            role: user.role ?? "User"
        )
    }
}

extension VibeUpCategoryDTO {
    func toCategoryItem() -> VibeUpCategoryItem {
        VibeUpCategoryItem(
            id: id,
            name: name,
            type: type,
            symbol: VibeUpEventDTO.symbol(for: name, iconName: iconName)
        )
    }
}

extension VibeUpEventDTO {
    func toEventItem() -> VibeUpEventItem {
        VibeUpEventItem(
            id: id,
            title: title,
            category: categoryName,
            symbol: Self.symbol(for: categoryName, iconName: categoryIconName),
            city: city,
            district: district,
            startsAt: startDate,
            price: pricePerPerson <= 0 ? "Ucretsiz" : "\(Int(pricePerPerson)) TL",
            remainingSlots: remainingParticipantCount ?? max(0, maxParticipants - currentParticipants),
            organizer: organizerName,
            isBoosted: isBoosted ?? false
        )
    }

    static func symbol(for category: String, iconName: String?) -> String {
        let normalized = "\(iconName ?? "") \(category)".lowercased()
        if normalized.contains("volley") { return "figure.volleyball" }
        if normalized.contains("basket") { return "basketball" }
        if normalized.contains("tennis") || normalized.contains("tenis") { return "tennisball" }
        if normalized.contains("cafe") || normalized.contains("kahve") { return "cup.and.saucer" }
        return "soccerball"
    }
}

extension VibeUpVenueDTO {
    func toVenueItem(index: Int = 0) -> VibeUpVenueItem {
        let verified = isVerified ?? false
        let proof = hasOwnershipProof ?? false
        let score = min(100, 52 + (verified ? 18 : 0) + (proof ? 14 : 0) + Int((rating ?? 0) * 4))
        return VibeUpVenueItem(
            id: id,
            name: name,
            type: type,
            district: district,
            city: city,
            rating: String(format: "%.1f", rating ?? 0),
            price: "\(Int(pricePerHour ?? 0)) TL/saat",
            qualityScore: score,
            availableSlots: (hasAvailableSlotToday ?? false) ? max(1, 6 - index) : 0,
            isVerified: verified || approvalStatus?.localizedCaseInsensitiveContains("approved") == true
        )
    }
}

extension VibeUpVenueDetailDTO {
    func toVenueItem() -> VibeUpVenueItem {
        let verified = isVerified ?? false
        let proof = hasOwnershipProof ?? false
        let score = min(100, 52 + (verified ? 18 : 0) + (proof ? 14 : 0) + Int((rating ?? 0) * 4))
        return VibeUpVenueItem(
            id: id,
            name: name,
            type: type,
            district: district,
            city: city,
            rating: String(format: "%.1f", rating ?? 0),
            price: "\(Int(pricePerHour ?? 0)) TL/saat",
            qualityScore: score,
            availableSlots: availableSlots.filter { $0.isAvailable && !$0.isReserved }.count,
            isVerified: verified || approvalStatus?.localizedCaseInsensitiveContains("approved") == true
        )
    }

    var firstReservableSlot: VibeUpVenueSlotItem? {
        availableSlots.first { $0.isAvailable && !$0.isReserved }?.toVenueSlotItem()
    }
}

extension VibeUpVenueSlotDTO {
    func toVenueSlotItem() -> VibeUpVenueSlotItem {
        VibeUpVenueSlotItem(
            id: id,
            startTime: startTime,
            endTime: endTime,
            price: price,
            isAvailable: isAvailable,
            isReserved: isReserved
        )
    }
}

extension VibeUpTeamDTO {
    func toTeamItem() -> VibeUpTeamItem {
        let positions = openPositions
            .split(separator: ",")
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
        let maxCount = max(1, maxPlayerCount ?? 1)
        let count = playerCount ?? 0
        let recruitingBoost = (isRecruiting ?? false) ? 18 : 0
        let matchScore = min(99, 54 + recruitingBoost + max(0, maxCount - count) * 4)

        return VibeUpTeamItem(
            id: id,
            name: name,
            sport: sportType,
            district: district,
            level: level,
            openPositions: positions.isEmpty ? ["Oyuncu"] : positions,
            matchScore: matchScore
        )
    }
}

extension VibeUpReservationDTO {
    func toOperationItem() -> VibeUpOperationItem {
        VibeUpOperationItem(
            id: id,
            title: venueName,
            subtitle: "\(startTime) - \(endTime)",
            status: status,
            action: remainingAmount > 0 ? "Odeme takibi" : "Giris kodu hazir",
            tone: paymentStatus.localizedCaseInsensitiveContains("paid") ? .green : .orange
        )
    }
}

extension VibeUpOwnerReservationOperationDTO {
    func toOperationItem() -> VibeUpOperationItem {
        let action: String
        let tone: VibeUpTone
        if canCollectRemainingPayment {
            action = "Kalan odeme al"
            tone = .green
        } else if canComplete {
            action = "Tamamla"
            tone = .blue
        } else if canManualRefund {
            action = "Iade kontrol"
            tone = .pink
        } else if canCancel || canMarkNoShow {
            action = "Operasyon kontrol"
            tone = .orange
        } else {
            action = operationHint.isEmpty ? "Detay gor" : operationHint
            tone = .gray
        }

        return VibeUpOperationItem(
            id: id,
            title: venueName,
            subtitle: "\(customerFullName) - \(startTime)",
            status: "\(status) / \(paymentStatus)",
            action: action,
            tone: tone
        )
    }
}

extension VibeUpPremiumSummaryDTO {
    func toPremiumValues() -> [VibeUpPremiumValue] {
        let values = entitlements?.mapValues(\.stringValue) ?? [:]
        let activePaidPlan = currentPlan.status.localizedCaseInsensitiveContains("active") &&
            !currentPlan.code.localizedCaseInsensitiveContains("free")

        func unlocked(_ key: String) -> Bool {
            values[key]?.localizedCaseInsensitiveContains("true") == true || activePaidPlan
        }

        return [
            VibeUpPremiumValue(id: "premium-map", title: "Haritali etkinlik", detail: currentPlan.name, symbol: "map", unlocked: unlocked("event.map_route")),
            VibeUpPremiumValue(id: "premium-qr", title: "QR check-in", detail: currentPlan.status, symbol: "qrcode.viewfinder", unlocked: unlocked("event.qr_checkin")),
            VibeUpPremiumValue(id: "premium-ai", title: "AI asistan", detail: "Kredi ve metin onerileri", symbol: "sparkles", unlocked: unlocked("ai.event_assistant")),
            VibeUpPremiumValue(id: "premium-invite", title: "Toplu davet", detail: "Kullanim limitleri", symbol: "person.2.badge.plus", unlocked: unlocked("event.bulk_invite"))
        ]
    }
}

extension VibeUpCreateDraft {
    func toCreateEventRequest(categoryId: String) -> VibeUpCreateEventRequestDTO {
        VibeUpCreateEventRequestDTO(
            categoryId: categoryId,
            clubId: nil,
            title: title,
            description: "\(category) etkinligi",
            city: city,
            district: district,
            locationName: "\(district) VibeUp",
            latitude: 41.0082,
            longitude: 28.9784,
            startDate: Self.defaultStartDate(),
            endDate: Self.defaultEndDate(),
            maxParticipants: capacity,
            pricePerPerson: price,
            requiresApproval: requiresApproval,
            level: "Orta",
            repeatWeeks: 0,
            sportDetails: VibeUpCreateEventSportDetailsRequestDTO(
                matchType: "Friendly",
                missingPlayerCount: max(1, min(capacity, 5)),
                skillLevel: "Orta",
                venueId: nil
            )
        )
    }

    func toCreateVenueRequest() -> VibeUpCreateVenueRequestDTO {
        VibeUpCreateVenueRequestDTO(
            name: title,
            type: category,
            description: "\(district) icin VibeUp mekan kaydi",
            city: city,
            district: district,
            address: "\(district), \(city)",
            latitude: 41.0082,
            longitude: 28.9784,
            imageUrl: nil,
            galleryImageUrls: [],
            amenities: ["Soyunma odasi", "Otopark"],
            rules: ["Rezervasyon saatinden 10 dakika once gelin"],
            pricePerHour: price
        )
    }

    func toCreateTeamRequest() -> VibeUpCreateTeamRequestDTO {
        VibeUpCreateTeamRequestDTO(
            name: title,
            description: "\(district) bolgesinde \(category) takimi",
            logoUrl: nil,
            sportType: category,
            city: city,
            district: district,
            level: "Orta",
            maxPlayerCount: capacity,
            openPositions: "Oyuncu"
        )
    }

    func toCreateReservationRequest(venueId: String, slotId: String, eventId: String? = nil) -> VibeUpCreateReservationRequestDTO {
        VibeUpCreateReservationRequestDTO(
            venueId: venueId,
            slotId: slotId,
            eventId: eventId
        )
    }

    private static func defaultStartDate() -> String {
        let date = Calendar.current.date(byAdding: .day, value: 7, to: Date()) ?? Date()
        return isoFormatter.string(from: date)
    }

    private static func defaultEndDate() -> String {
        let start = Calendar.current.date(byAdding: .day, value: 7, to: Date()) ?? Date()
        let end = Calendar.current.date(byAdding: .hour, value: 1, to: start) ?? start
        return isoFormatter.string(from: end)
    }

    private static var isoFormatter: ISO8601DateFormatter {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime]
        return formatter
    }
}
