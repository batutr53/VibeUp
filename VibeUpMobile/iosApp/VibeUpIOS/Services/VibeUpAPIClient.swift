import Foundation
import VibeUpShared

struct VibeUpAPIEnvironment: Equatable {
    var baseURL: URL
    var apiPrefix: String

    static let development = VibeUpAPIEnvironment(
        baseURL: URL(string: "http://localhost:5023")!,
        apiPrefix: "api"
    )

    private var catalog: VibeUpApiCatalog {
        VibeUpApiCatalog(baseUrl: baseURL.absoluteString, apiPrefix: apiPrefix)
    }

    var healthURL: URL {
        URL(string: catalog.healthchecksUrl())!
    }

    var categoriesURL: URL {
        url(for: catalog.categories())
    }

    var loginURL: URL {
        url(for: catalog.login())
    }

    var refreshTokenURL: URL {
        url(for: catalog.refreshToken())
    }

    var meURL: URL {
        url(for: catalog.me())
    }

    var eventsURL: URL {
        url(for: catalog.events())
    }

    var venuesURL: URL {
        url(for: catalog.venues())
    }

    var teamsURL: URL {
        url(for: catalog.teams())
    }

    var premiumSummaryURL: URL {
        url(for: catalog.premiumSummary())
    }

    var createEventURL: URL {
        url(for: catalog.createEvent())
    }

    var createVenueURL: URL {
        url(for: catalog.createVenue())
    }

    var createTeamURL: URL {
        url(for: catalog.createTeam())
    }

    var createReservationURL: URL {
        url(for: catalog.createReservation())
    }

    var ownerReservationsURL: URL {
        url(for: catalog.venueOwnerReservations(venueId: nil, status: nil, date: nil, onlyUpcoming: true))
    }

    var adminVenuesURL: URL {
        url(for: catalog.adminVenues(status: "PendingReview"))
    }

    func venueDetailURL(venueId: String) -> URL {
        url(for: catalog.venueById(venueId: venueId))
    }

    var myReservationsURL: URL {
        url(for: catalog.myReservations())
    }


    private func url(for descriptor: SharedApiEndpointDescriptor) -> URL {
        URL(string: descriptor.url)!
    }
}

struct VibeUpRemoteStatus: Equatable {
    var health: String = "Kontrol ediliyor"
    var categoryCount: Int = 0
    var eventCount: Int = 0
    var venueCount: Int = 0
    var lastUpdated: Date?
    var errorMessage: String?

    var isHealthy: Bool {
        health.localizedCaseInsensitiveContains("healthy")
    }
}

final class VibeUpAPIClient {
    private let environment: VibeUpAPIEnvironment
    private let session: URLSession
    private let decoder: JSONDecoder
    private let encoder: JSONEncoder

    init(environment: VibeUpAPIEnvironment = .development, session: URLSession = .shared) {
        self.environment = environment
        self.session = session
        decoder = JSONDecoder()
        encoder = JSONEncoder()
    }

    func loadStatus() async -> VibeUpRemoteStatus {
        do {
            async let health = fetchHealth()
            async let categories = fetchCollectionCount(url: environment.categoriesURL)
            async let events = fetchCollectionCount(url: environment.eventsURL)
            async let venues = fetchCollectionCount(url: environment.venuesURL)

            return VibeUpRemoteStatus(
                health: try await health,
                categoryCount: try await categories,
                eventCount: try await events,
                venueCount: try await venues,
                lastUpdated: Date(),
                errorMessage: nil
            )
        } catch {
            return VibeUpRemoteStatus(
                health: "Baglanti hatasi",
                lastUpdated: Date(),
                errorMessage: error.localizedDescription
            )
        }
    }

    func login(emailOrPhone: String, password: String) async throws -> VibeUpAuthSession {
        let request = VibeUpLoginRequestDTO(emailOrPhone: emailOrPhone, password: password)
        let response: VibeUpAuthResponseDTO = try await send(
            url: environment.loginURL,
            method: "POST",
            body: request,
            accessToken: nil
        )
        return response.toSession()
    }

    func refreshSession(refreshToken: String) async throws -> VibeUpAuthSession {
        let request = VibeUpRefreshTokenRequestDTO(refreshToken: refreshToken)
        let response: VibeUpAuthResponseDTO = try await send(
            url: environment.refreshTokenURL,
            method: "POST",
            body: request,
            accessToken: nil
        )
        return response.toSession()
    }

    func loadMe(accessToken: String) async throws -> VibeUpUserDTO {
        try await send(
            url: environment.meURL,
            method: "GET",
            accessToken: accessToken
        )
    }

    func loadCategories() async throws -> [VibeUpCategoryItem] {
        let categories: [VibeUpCategoryDTO] = try await send(
            url: environment.categoriesURL,
            method: "GET",
            accessToken: nil
        )
        return categories.map { $0.toCategoryItem() }
    }

    func loadEvents(accessToken: String?) async throws -> [VibeUpEventItem] {
        let page: VibeUpPagedResponse<VibeUpEventDTO> = try await send(
            url: environment.eventsURL,
            method: "GET",
            accessToken: accessToken
        )
        return page.items.map { $0.toEventItem() }
    }

    func loadVenues(accessToken: String?) async throws -> [VibeUpVenueItem] {
        let page: VibeUpPagedResponse<VibeUpVenueDTO> = try await send(
            url: environment.venuesURL,
            method: "GET",
            accessToken: accessToken
        )
        return page.items.enumerated().map { index, venue in venue.toVenueItem(index: index) }
    }

    func loadVenueDetail(venueId: String, accessToken: String?) async throws -> VibeUpVenueDetailDTO {
        try await send(
            url: environment.venueDetailURL(venueId: venueId),
            method: "GET",
            accessToken: accessToken
        )
    }

    func loadTeams(accessToken: String?) async throws -> [VibeUpTeamItem] {
        let page: VibeUpPagedResponse<VibeUpTeamDTO> = try await send(
            url: environment.teamsURL,
            method: "GET",
            accessToken: accessToken
        )
        return page.items.map { $0.toTeamItem() }
    }

    func loadPremiumValues(accessToken: String) async throws -> [VibeUpPremiumValue] {
        let summary: VibeUpPremiumSummaryDTO = try await send(
            url: environment.premiumSummaryURL,
            method: "GET",
            accessToken: accessToken
        )
        return summary.toPremiumValues()
    }

    func loadOperationCenter(accessToken: String) async -> [VibeUpOperationItem] {
        var items: [VibeUpOperationItem] = []

        if let ownerPage: VibeUpPagedResponse<VibeUpOwnerReservationOperationDTO> = try? await send(
            url: environment.ownerReservationsURL,
            method: "GET",
            accessToken: accessToken
        ) {
            items.append(contentsOf: ownerPage.items.map { $0.toOperationItem() })
        }

        if let adminPage: VibeUpPagedResponse<VibeUpVenueDTO> = try? await send(
            url: environment.adminVenuesURL,
            method: "GET",
            accessToken: accessToken
        ) {
            items.append(contentsOf: adminPage.items.map { venue in
                VibeUpOperationItem(
                    id: "admin-\(venue.id)",
                    title: venue.name,
                    subtitle: "\(venue.district), \(venue.city)",
                    status: venue.approvalStatus ?? "Onay bekliyor",
                    action: (venue.hasOwnershipProof ?? false) ? "Onay incele" : "Kanit iste",
                    tone: (venue.hasOwnershipProof ?? false) ? .orange : .pink
                )
            })
        }

        if let myPage: VibeUpPagedResponse<VibeUpReservationDTO> = try? await send(
            url: environment.myReservationsURL,
            method: "GET",
            accessToken: accessToken
        ) {
            items.append(contentsOf: myPage.items.map { $0.toOperationItem() })
        }

        return items
    }

    func createEvent(draft: VibeUpCreateDraft, categoryId: String, accessToken: String) async throws -> VibeUpEventItem {
        let response: VibeUpEventDTO = try await send(
            url: environment.createEventURL,
            method: "POST",
            body: draft.toCreateEventRequest(categoryId: categoryId),
            accessToken: accessToken
        )
        return response.toEventItem()
    }

    func createVenue(draft: VibeUpCreateDraft, accessToken: String) async throws -> VibeUpVenueItem {
        let response: VibeUpVenueDTO = try await send(
            url: environment.createVenueURL,
            method: "POST",
            body: draft.toCreateVenueRequest(),
            accessToken: accessToken
        )
        return response.toVenueItem()
    }

    func createTeam(draft: VibeUpCreateDraft, accessToken: String) async throws -> VibeUpTeamItem {
        let response: VibeUpTeamDTO = try await send(
            url: environment.createTeamURL,
            method: "POST",
            body: draft.toCreateTeamRequest(),
            accessToken: accessToken
        )
        return response.toTeamItem()
    }

    func createReservation(draft: VibeUpCreateDraft, venueId: String, slotId: String, accessToken: String) async throws -> VibeUpOperationItem {
        let response: VibeUpReservationDTO = try await send(
            url: environment.createReservationURL,
            method: "POST",
            body: draft.toCreateReservationRequest(venueId: venueId, slotId: slotId),
            accessToken: accessToken
        )
        return response.toOperationItem()
    }

    private func fetchHealth() async throws -> String {
        let (data, response) = try await session.data(from: environment.healthURL)
        try validate(response: response)
        return String(data: data, encoding: .utf8)?.trimmingCharacters(in: .whitespacesAndNewlines) ?? "Healthy"
    }

    private func fetchCollectionCount(url: URL) async throws -> Int {
        let (data, response) = try await session.data(from: url)
        try validate(response: response)

        if let rootArray = try? JSONDecoder().decode([VibeUpAnyDTO].self, from: data) {
            return rootArray.count
        }

        if let envelope = try? JSONDecoder().decode(VibeUpCollectionEnvelope.self, from: data) {
            if let dataCount = envelope.data?.count {
                return dataCount
            }
            if let itemsCount = envelope.items?.count {
                return itemsCount
            }
            if let pageItemsCount = envelope.dataPage?.items?.count {
                return pageItemsCount
            }
        }

        return 0
    }

    private func validate(response: URLResponse) throws {
        guard let http = response as? HTTPURLResponse else { return }
        guard (200..<300).contains(http.statusCode) else {
            throw VibeUpAPIError.httpStatus(http.statusCode)
        }
    }

    private func send<Response: Decodable>(
        url: URL,
        method: String,
        accessToken: String?
    ) async throws -> Response {
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Accept")

        if let accessToken, !accessToken.isEmpty {
            request.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        }

        return try await perform(request)
    }

    private func send<Response: Decodable, Body: Encodable>(
        url: URL,
        method: String,
        body: Body,
        accessToken: String?
    ) async throws -> Response {
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Accept")

        if let accessToken, !accessToken.isEmpty {
            request.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        }

        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try encoder.encode(body)

        return try await perform(request)
    }

    private func perform<Response: Decodable>(_ request: URLRequest) async throws -> Response {
        let (data, response) = try await session.data(for: request)
        try validate(response: response)

        let envelope = try decoder.decode(VibeUpAPIResponse<Response>.self, from: data)
        guard envelope.success, let value = envelope.data else {
            throw VibeUpAPIError.api(envelope.failureMessage)
        }
        return value
    }
}

private enum VibeUpAPIError: LocalizedError {
    case httpStatus(Int)
    case api(String)

    var errorDescription: String? {
        switch self {
        case .httpStatus(let statusCode):
            return "HTTP \(statusCode)"
        case .api(let message):
            return message
        }
    }
}

private struct VibeUpAnyDTO: Decodable {}

private struct VibeUpCollectionEnvelope: Decodable {
    let data: [VibeUpAnyDTO]?
    let items: [VibeUpAnyDTO]?
    let dataPage: VibeUpPageEnvelope?

    enum CodingKeys: String, CodingKey {
        case data
        case items
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        data = try? container.decode([VibeUpAnyDTO].self, forKey: .data)
        items = try? container.decode([VibeUpAnyDTO].self, forKey: .items)
        dataPage = try? container.decode(VibeUpPageEnvelope.self, forKey: .data)
    }
}

private struct VibeUpPageEnvelope: Decodable {
    let items: [VibeUpAnyDTO]?
}
