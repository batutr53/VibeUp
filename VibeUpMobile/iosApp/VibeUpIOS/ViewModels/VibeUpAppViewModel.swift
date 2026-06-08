import Foundation
import VibeUpShared

@MainActor
final class VibeUpAppViewModel: ObservableObject {
    @Published private(set) var remoteStatus = VibeUpRemoteStatus()
    @Published private(set) var categories: [VibeUpCategoryItem] = []
    @Published private(set) var events = VibeUpSeedData.events
    @Published private(set) var venues = VibeUpSeedData.venues
    @Published private(set) var teams = VibeUpSeedData.teams
    @Published private(set) var operations = VibeUpSeedData.operations
    @Published private(set) var premiumValues = VibeUpSeedData.premiumValues
    @Published var draft = VibeUpCreateDraft()
    @Published private(set) var savedDrafts: [VibeUpCreateDraft] = []
    @Published private(set) var session: VibeUpAuthSession?
    @Published private(set) var isAuthLoading = false
    @Published private(set) var isContentLoading = false
    @Published private(set) var isCreateSubmitting = false
    @Published private(set) var authError: String?
    @Published private(set) var contentMessage: String?
    @Published private(set) var createMessage: String?

    let readiness: SharedReadinessSnapshot
    let releaseReadiness: SharedPlatformReadinessSnapshot
    private let apiClient: VibeUpAPIClient
    private let keychain: VibeUpKeychainStore

    init(apiClient: VibeUpAPIClient = VibeUpAPIClient(), keychain: VibeUpKeychainStore = VibeUpKeychainStore()) {
        self.apiClient = apiClient
        self.keychain = keychain
        readiness = VibeUpReadinessKit.shared.demoSnapshot()
        releaseReadiness = VibeUpReleaseReadinessKit.shared.mobileSnapshot()
    }

    func bootstrap() {
        restoreSession()
        refreshRemoteStatus()
        refreshContent()
    }

    func restoreSession() {
        guard session == nil, let stored = keychain.loadSession() else {
            return
        }
        session = stored
        contentMessage = "Oturum Keychain'den yuklendi"
        Task {
            await refreshAuthenticatedContent(accessToken: stored.accessToken)
        }
    }

    func refreshRemoteStatus() {
        Task {
            remoteStatus = await apiClient.loadStatus()
        }
    }

    func refreshContent() {
        Task {
            isContentLoading = true
            defer { isContentLoading = false }

            do {
                let token = session?.accessToken
                async let remoteCategories = apiClient.loadCategories()
                async let remoteEvents = apiClient.loadEvents(accessToken: token)
                async let remoteVenues = apiClient.loadVenues(accessToken: token)
                async let remoteTeams = apiClient.loadTeams(accessToken: token)

                let loadedCategories = try await remoteCategories
                let loadedEvents = try await remoteEvents
                let loadedVenues = try await remoteVenues
                let loadedTeams = try await remoteTeams

                if !loadedCategories.isEmpty {
                    categories = loadedCategories
                    if !loadedCategories.contains(where: { $0.name == draft.category }) {
                        draft.category = loadedCategories[0].name
                    }
                }
                if !loadedEvents.isEmpty {
                    events = loadedEvents
                }
                if !loadedVenues.isEmpty {
                    venues = loadedVenues
                }
                if !loadedTeams.isEmpty {
                    teams = loadedTeams
                }
                contentMessage = "API verisi guncel"
            } catch {
                contentMessage = "Yerel demo verisi gosteriliyor: \(error.localizedDescription)"
            }
        }
    }

    func login(emailOrPhone: String, password: String) {
        Task {
            isAuthLoading = true
            authError = nil
            defer { isAuthLoading = false }

            do {
                let nextSession = try await apiClient.login(emailOrPhone: emailOrPhone, password: password)
                session = nextSession
                try keychain.saveSession(nextSession)
                contentMessage = "Giris yapildi"
                await refreshAuthenticatedContent(accessToken: nextSession.accessToken)
            } catch {
                authError = error.localizedDescription
            }
        }
    }

    func logout() {
        session = nil
        authError = nil
        keychain.clearSession()
        premiumValues = VibeUpSeedData.premiumValues
        contentMessage = "Cikis yapildi"
    }

    private func refreshAuthenticatedContent(accessToken: String) async {
        do {
            async let remoteEvents = apiClient.loadEvents(accessToken: accessToken)
            async let remoteVenues = apiClient.loadVenues(accessToken: accessToken)
            async let remoteTeams = apiClient.loadTeams(accessToken: accessToken)
            async let remotePremium = apiClient.loadPremiumValues(accessToken: accessToken)
            async let remoteOperations = apiClient.loadOperationCenter(accessToken: accessToken)

            let loadedEvents = try await remoteEvents
            let loadedVenues = try await remoteVenues
            let loadedTeams = try await remoteTeams
            let loadedPremium = try await remotePremium
            let loadedOperations = await remoteOperations

            if !loadedEvents.isEmpty {
                events = loadedEvents
            }
            if !loadedVenues.isEmpty {
                venues = loadedVenues
            }
            if !loadedTeams.isEmpty {
                teams = loadedTeams
            }
            if !loadedPremium.isEmpty {
                premiumValues = loadedPremium
            }
            if !loadedOperations.isEmpty {
                operations = loadedOperations
            }
            contentMessage = "Hesap verileri guncel"
        } catch {
            contentMessage = "Giris tamam, bazi veriler demo: \(error.localizedDescription)"
        }
    }

    func metric(named title: String) -> SharedReadinessMetric? {
        readiness.metrics.first { $0.title == title }
    }

    func saveDraft() {
        guard draft.isValid else { return }
        guard let token = session?.accessToken else {
            savedDrafts.insert(draft, at: 0)
            createMessage = "Giris yapmadan taslak olarak kaydedildi"
            draft = VibeUpCreateDraft(mode: draft.mode)
            return
        }

        let submittedDraft = draft
        Task {
            isCreateSubmitting = true
            createMessage = nil
            defer { isCreateSubmitting = false }

            do {
                switch submittedDraft.mode {
                case .event:
                    let categoryId = try await resolvedCategoryId(for: submittedDraft.category)
                    let created = try await apiClient.createEvent(draft: submittedDraft, categoryId: categoryId, accessToken: token)
                    events.insert(created, at: 0)
                    createMessage = "Etkinlik olusturuldu"
                case .venue:
                    let created = try await apiClient.createVenue(draft: submittedDraft, accessToken: token)
                    venues.insert(created, at: 0)
                    createMessage = "Mekan olusturuldu"
                case .team:
                    let created = try await apiClient.createTeam(draft: submittedDraft, accessToken: token)
                    teams.insert(created, at: 0)
                    createMessage = "Takim olusturuldu"
                case .reservation:
                    let operation = try await createReservationOperation(from: submittedDraft, accessToken: token)
                    operations.insert(operation, at: 0)
                    createMessage = "Rezervasyon olusturuldu"
                }
                draft = VibeUpCreateDraft(mode: submittedDraft.mode)
                refreshRemoteStatus()
            } catch {
                savedDrafts.insert(submittedDraft, at: 0)
                createMessage = "API kaydi basarisiz, taslak saklandi: \(error.localizedDescription)"
            }
        }
    }

    func resetDraft(mode: VibeUpCreateMode) {
        var nextDraft = VibeUpCreateDraft(mode: mode)
        if let firstCategory = categories.first {
            nextDraft.category = firstCategory.name
        }
        draft = nextDraft
    }

    var categoryOptions: [VibeUpCategoryItem] {
        if categories.isEmpty {
            return [
                VibeUpCategoryItem(id: "fallback-football", name: "Futbol", type: "Sport", symbol: "soccerball"),
                VibeUpCategoryItem(id: "fallback-volleyball", name: "Voleybol", type: "Sport", symbol: "figure.volleyball"),
                VibeUpCategoryItem(id: "fallback-basketball", name: "Basketbol", type: "Sport", symbol: "basketball")
            ]
        }
        return categories
    }

    private func resolvedCategoryId(for categoryName: String) async throws -> String {
        if categories.isEmpty {
            let loadedCategories = try await apiClient.loadCategories()
            categories = loadedCategories
        }

        guard let category = categories.first(where: { item in
            item.name.localizedCaseInsensitiveCompare(categoryName) == .orderedSame
        }) ?? categories.first else {
            throw VibeUpCreateError.noCategory
        }

        return category.id
    }

    private func createReservationOperation(from draft: VibeUpCreateDraft, accessToken: String) async throws -> VibeUpOperationItem {
        if venues.isEmpty {
            let loadedVenues = try await apiClient.loadVenues(accessToken: accessToken)
            venues = loadedVenues
        }

        let candidates = venues.filter { $0.availableSlots > 0 } + venues.filter { $0.availableSlots <= 0 }
        for venue in candidates {
            let detail = try await apiClient.loadVenueDetail(venueId: venue.id, accessToken: accessToken)
            if let slot = detail.firstReservableSlot {
                return try await apiClient.createReservation(
                    draft: draft,
                    venueId: detail.id,
                    slotId: slot.id,
                    accessToken: accessToken
                )
            }
        }
        throw VibeUpCreateError.noReservableSlot
    }

    var featuredEvents: [VibeUpEventItem] {
        events.sorted { lhs, rhs in
            if lhs.isBoosted != rhs.isBoosted {
                return lhs.isBoosted && !rhs.isBoosted
            }
            return lhs.remainingSlots < rhs.remainingSlots
        }
    }

    var bestVenues: [VibeUpVenueItem] {
        venues.sorted { $0.qualityScore > $1.qualityScore }
    }

    var strongestTeams: [VibeUpTeamItem] {
        teams.sorted { $0.matchScore > $1.matchScore }
    }
}

private enum VibeUpCreateError: LocalizedError {
    case noCategory
    case noReservableSlot

    var errorDescription: String? {
        switch self {
        case .noCategory:
            return "Etkinlik kategorisi API'den alinamadi"
        case .noReservableSlot:
            return "Uygun rezervasyon slotu bulunamadi"
        }
    }
}
