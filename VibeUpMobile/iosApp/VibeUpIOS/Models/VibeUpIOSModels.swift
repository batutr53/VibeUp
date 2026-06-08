import Foundation
import SwiftUI

enum VibeUpCreateMode: String, CaseIterable, Identifiable {
    case event = "Etkinlik"
    case venue = "Mekan"
    case team = "Takim"
    case reservation = "Rezervasyon"

    var id: String { rawValue }

    var symbol: String {
        switch self {
        case .event: return "calendar.badge.plus"
        case .venue: return "building.2"
        case .team: return "person.3"
        case .reservation: return "creditcard"
        }
    }
}

struct VibeUpEventItem: Identifiable, Hashable {
    let id: String
    let title: String
    let category: String
    let symbol: String
    let city: String
    let district: String
    let startsAt: String
    let price: String
    let remainingSlots: Int
    let organizer: String
    let isBoosted: Bool
}

struct VibeUpCategoryItem: Identifiable, Hashable {
    let id: String
    let name: String
    let type: String
    let symbol: String
}

struct VibeUpVenueItem: Identifiable, Hashable {
    let id: String
    let name: String
    let type: String
    let district: String
    let city: String
    let rating: String
    let price: String
    let qualityScore: Int
    let availableSlots: Int
    let isVerified: Bool
}

struct VibeUpTeamItem: Identifiable, Hashable {
    let id: String
    let name: String
    let sport: String
    let district: String
    let level: String
    let openPositions: [String]
    let matchScore: Int
}

struct VibeUpOperationItem: Identifiable, Hashable {
    let id: String
    let title: String
    let subtitle: String
    let status: String
    let action: String
    let tone: VibeUpTone
}

struct VibeUpVenueSlotItem: Identifiable, Hashable {
    let id: String
    let startTime: String
    let endTime: String
    let price: Double
    let isAvailable: Bool
    let isReserved: Bool
}

struct VibeUpPremiumValue: Identifiable, Hashable {
    let id: String
    let title: String
    let detail: String
    let symbol: String
    let unlocked: Bool
}

struct VibeUpAuthSession: Codable, Equatable {
    let accessToken: String
    let refreshToken: String
    let expiresAt: String
    let userId: String
    let displayName: String
    let email: String
    let role: String

    var bearerToken: String {
        "Bearer \(accessToken)"
    }
}

struct VibeUpCreateDraft: Equatable {
    var mode: VibeUpCreateMode = .event
    var title: String = ""
    var category: String = "Futbol"
    var city: String = "Istanbul"
    var district: String = "Kadikoy"
    var capacity: Int = 8
    var price: Double = 250
    var requiresApproval: Bool = true
    var premiumBoost: Bool = true

    var isValid: Bool {
        !title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
            !city.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
            !district.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
            capacity > 0 &&
            price >= 0
    }
}

enum VibeUpTone: String, Hashable {
    case blue
    case green
    case orange
    case pink
    case gray

    var color: Color {
        switch self {
        case .blue: return .blue
        case .green: return .green
        case .orange: return .orange
        case .pink: return .pink
        case .gray: return .gray
        }
    }
}

enum VibeUpSeedData {
    static let events: [VibeUpEventItem] = [
        VibeUpEventItem(
            id: "event-1",
            title: "Aksam Hali Saha",
            category: "Futbol",
            symbol: "soccerball",
            city: "Istanbul",
            district: "Kadikoy",
            startsAt: "29.06.2026 19:00",
            price: "250 TL",
            remainingSlots: 8,
            organizer: "Batuhan Turk",
            isBoosted: true
        ),
        VibeUpEventItem(
            id: "event-2",
            title: "Sabah Voleybol",
            category: "Voleybol",
            symbol: "figure.volleyball",
            city: "Istanbul",
            district: "Besiktas",
            startsAt: "30.06.2026 09:00",
            price: "150 TL",
            remainingSlots: 9,
            organizer: "VibeUp",
            isBoosted: false
        ),
        VibeUpEventItem(
            id: "event-3",
            title: "3x3 Basket",
            category: "Basketbol",
            symbol: "basketball",
            city: "Istanbul",
            district: "Uskudar",
            startsAt: "01.07.2026 20:30",
            price: "180 TL",
            remainingSlots: 4,
            organizer: "Moda Crew",
            isBoosted: false
        )
    ]

    static let venues: [VibeUpVenueItem] = [
        VibeUpVenueItem(id: "venue-1", name: "Moda Arena", type: "Hali Saha", district: "Kadikoy", city: "Istanbul", rating: "4.8", price: "1200 TL/saat", qualityScore: 92, availableSlots: 6, isVerified: true),
        VibeUpVenueItem(id: "venue-2", name: "Besiktas Spor Park", type: "Voleybol", district: "Besiktas", city: "Istanbul", rating: "4.6", price: "900 TL/saat", qualityScore: 84, availableSlots: 3, isVerified: true),
        VibeUpVenueItem(id: "venue-3", name: "Uskudar Court", type: "Basketbol", district: "Uskudar", city: "Istanbul", rating: "4.4", price: "700 TL/saat", qualityScore: 76, availableSlots: 2, isVerified: false)
    ]

    static let teams: [VibeUpTeamItem] = [
        VibeUpTeamItem(id: "team-1", name: "Moda United", sport: "Futbol", district: "Kadikoy", level: "Orta", openPositions: ["Kaleci", "Stoper"], matchScore: 91),
        VibeUpTeamItem(id: "team-2", name: "Spike Club", sport: "Voleybol", district: "Besiktas", level: "Ileri", openPositions: ["Pasor"], matchScore: 86),
        VibeUpTeamItem(id: "team-3", name: "Street Five", sport: "Basketbol", district: "Uskudar", level: "Baslangic", openPositions: ["Guard", "Pivot"], matchScore: 78)
    ]

    static let operations: [VibeUpOperationItem] = [
        VibeUpOperationItem(id: "op-1", title: "Moda Arena", subtitle: "Bugun 19:00 - 20:00", status: "Kapora odendi", action: "Kalan odeme al", tone: .green),
        VibeUpOperationItem(id: "op-2", title: "Besiktas Spor Park", subtitle: "Yarin 21:00 - 22:00", status: "Onay bekliyor", action: "Onayla", tone: .orange),
        VibeUpOperationItem(id: "op-3", title: "Uskudar Court", subtitle: "Iade talebi", status: "Inceleme", action: "Iade kontrol", tone: .pink)
    ]

    static let premiumValues: [VibeUpPremiumValue] = [
        VibeUpPremiumValue(id: "premium-map", title: "Haritali etkinlik", detail: "Rota ve yakinlik gorunumu", symbol: "map", unlocked: true),
        VibeUpPremiumValue(id: "premium-qr", title: "QR check-in", detail: "Rezervasyon giris kontrolu", symbol: "qrcode.viewfinder", unlocked: true),
        VibeUpPremiumValue(id: "premium-ai", title: "AI asistan", detail: "Etkinlik metni ve oneriler", symbol: "sparkles", unlocked: true),
        VibeUpPremiumValue(id: "premium-invite", title: "Toplu davet", detail: "Kulup ve takipci davetleri", symbol: "person.2.badge.plus", unlocked: true)
    ]
}
