import SwiftUI

struct VibeUpRootView: View {
    @StateObject private var viewModel = VibeUpAppViewModel()

    var body: some View {
        TabView {
            VibeUpHomeScreen(viewModel: viewModel)
                .tabItem { Label("Ana", systemImage: "house") }

            VibeUpDiscoverScreen(viewModel: viewModel)
                .tabItem { Label("Kesfet", systemImage: "safari") }

            VibeUpCreateHubScreen(viewModel: viewModel)
                .tabItem { Label("Olustur", systemImage: "plus.circle") }

            VibeUpVenuesScreen(viewModel: viewModel)
                .tabItem { Label("Saha", systemImage: "map") }

            VibeUpProfileScreen(viewModel: viewModel)
                .tabItem { Label("Profil", systemImage: "person.crop.circle") }
        }
        .tint(.blue)
        .task {
            viewModel.bootstrap()
        }
    }
}

private struct VibeUpHomeScreen: View {
    @ObservedObject var viewModel: VibeUpAppViewModel

    private let grid = [
        GridItem(.flexible(), spacing: 12),
        GridItem(.flexible(), spacing: 12)
    ]

    var body: some View {
        VibeUpScreen(
            title: "Gunaydin, VibeUp",
            subtitle: "Bugun yeni insanlar, sahalar ve takimlar kesfet"
        ) {
            HStack {
                VibeUpStatusPill(
                    text: viewModel.remoteStatus.health,
                    tone: viewModel.remoteStatus.isHealthy ? .green : .orange,
                    symbol: viewModel.remoteStatus.isHealthy ? "checkmark.seal" : "exclamationmark.triangle"
                )

                Spacer()

                Button {
                    viewModel.refreshRemoteStatus()
                    viewModel.refreshContent()
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .buttonStyle(.bordered)
            }

            if viewModel.isContentLoading {
                ProgressView("API verileri yukleniyor")
                    .frame(maxWidth: .infinity, alignment: .leading)
            }

            if let message = viewModel.contentMessage {
                Text(message)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }

            if let error = viewModel.remoteStatus.errorMessage {
                Text(error)
                    .font(.footnote)
                    .foregroundStyle(.orange)
            }

            LazyVGrid(columns: grid, spacing: 12) {
                VibeUpMetricCard(
                    title: "Etkinlik",
                    value: "\(max(viewModel.remoteStatus.eventCount, viewModel.events.count))",
                    detail: "Kesif ve olusturma akisi",
                    symbol: "calendar",
                    tone: .blue
                )

                VibeUpMetricCard(
                    title: "Mekan",
                    value: "\(max(viewModel.remoteStatus.venueCount, viewModel.venues.count))",
                    detail: "Saha ve rezervasyon",
                    symbol: "building.2",
                    tone: .green
                )
            }

            if let premiumMetric = viewModel.metric(named: "Premium") {
                VibeUpReadinessCard(metric: premiumMetric, symbol: "star", tone: .pink)
            }

            VibeUpSectionHeader(title: "One cikanlar", actionTitle: "Tumunu gor")
            ForEach(viewModel.featuredEvents.prefix(2)) { event in
                VibeUpEventCard(event: event)
            }

            VibeUpSectionHeader(title: "Rezervasyon operasyon")
            ForEach(viewModel.operations.prefix(2)) { operation in
                VibeUpOperationCard(operation: operation)
            }
        }
    }
}

private struct VibeUpDiscoverScreen: View {
    @ObservedObject var viewModel: VibeUpAppViewModel
    @State private var search = ""
    @State private var selectedCategory = "Hepsi"

    private var categories: [String] {
        ["Hepsi"] + viewModel.categoryOptions.map(\.name)
    }

    private var filteredEvents: [VibeUpEventItem] {
        viewModel.events.filter { event in
            let matchesSearch = search.isEmpty ||
                event.title.localizedCaseInsensitiveContains(search) ||
                event.district.localizedCaseInsensitiveContains(search)
            let matchesCategory = selectedCategory == "Hepsi" || event.category == selectedCategory
            return matchesSearch && matchesCategory
        }
    }

    var body: some View {
        VibeUpScreen(
            title: "Sosyalles & Kesfet",
            subtitle: "Liste, kategori ve yakinlik odakli etkinlik arama"
        ) {
            HStack(spacing: 10) {
                Image(systemName: "magnifyingglass")
                    .foregroundStyle(.secondary)
                TextField("Etkinlik, saha veya ilce ara", text: $search)
                    .textInputAutocapitalization(.never)
            }
            .padding(14)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))

            Picker("Kategori", selection: $selectedCategory) {
                ForEach(categories, id: \.self) { category in
                    Text(category).tag(category)
                }
            }
            .pickerStyle(.segmented)

            VibeUpSectionHeader(title: "\(filteredEvents.count) etkinlik")
            ForEach(filteredEvents) { event in
                VibeUpEventCard(event: event)
            }

            VibeUpSectionHeader(title: "Yakin sahalar")
            ForEach(viewModel.bestVenues.prefix(2)) { venue in
                VibeUpVenueCard(venue: venue)
            }

            VibeUpSectionHeader(title: "Takim eslesme")
            ForEach(viewModel.strongestTeams.prefix(2)) { team in
                VibeUpTeamCard(team: team)
            }
        }
    }
}

private struct VibeUpCreateHubScreen: View {
    @ObservedObject var viewModel: VibeUpAppViewModel

    var body: some View {
        VibeUpScreen(
            title: "\(viewModel.draft.mode.rawValue) olustur",
            subtitle: "Etkinlik, mekan, takim ve rezervasyon taslaklari"
        ) {
            Picker("Tur", selection: $viewModel.draft.mode) {
                ForEach(VibeUpCreateMode.allCases) { mode in
                    Label(mode.rawValue, systemImage: mode.symbol).tag(mode)
                }
            }
            .pickerStyle(.segmented)
            .onChange(of: viewModel.draft.mode) { _, newMode in
                viewModel.resetDraft(mode: newMode)
            }

            VStack(alignment: .leading, spacing: 12) {
                TextField("Baslik", text: $viewModel.draft.title)
                    .textFieldStyle(.roundedBorder)

                Picker("Kategori", selection: $viewModel.draft.category) {
                    ForEach(viewModel.categoryOptions) { category in
                        Label(category.name, systemImage: category.symbol).tag(category.name)
                    }
                }
                .pickerStyle(.menu)

                HStack {
                    TextField("Sehir", text: $viewModel.draft.city)
                        .textFieldStyle(.roundedBorder)
                    TextField("Ilce", text: $viewModel.draft.district)
                        .textFieldStyle(.roundedBorder)
                }

                Stepper("Kapasite: \(viewModel.draft.capacity)", value: $viewModel.draft.capacity, in: 1...60)

                HStack {
                    Text("Ucret")
                    Spacer()
                    TextField("0", value: $viewModel.draft.price, format: .number)
                        .keyboardType(.decimalPad)
                        .multilineTextAlignment(.trailing)
                        .frame(maxWidth: 120)
                    Text("TL")
                        .foregroundStyle(.secondary)
                }

                Toggle("Katilim onayi", isOn: $viewModel.draft.requiresApproval)
                Toggle("Premium boost", isOn: $viewModel.draft.premiumBoost)
            }
            .padding(16)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))

            Button {
                viewModel.saveDraft()
            } label: {
                if viewModel.isCreateSubmitting {
                    ProgressView()
                        .frame(maxWidth: .infinity)
                } else {
                    Label(
                        viewModel.session == nil ? "\(viewModel.draft.mode.rawValue) taslagini kaydet" : "\(viewModel.draft.mode.rawValue) olustur",
                        systemImage: "checkmark.circle"
                    )
                    .frame(maxWidth: .infinity)
                }
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            .disabled(!viewModel.draft.isValid || viewModel.isCreateSubmitting)

            if let message = viewModel.createMessage {
                Text(message)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }

            if !viewModel.savedDrafts.isEmpty {
                VibeUpSectionHeader(title: "Taslaklar")
                ForEach(Array(viewModel.savedDrafts.enumerated()), id: \.offset) { _, draft in
                    HStack {
                        Image(systemName: draft.mode.symbol)
                            .foregroundStyle(.blue)
                        VStack(alignment: .leading) {
                            Text(draft.title)
                                .font(.headline.weight(.semibold))
                            Text("\(draft.category) - \(draft.district)")
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                        Spacer()
                        Text(draft.mode.rawValue)
                            .font(.caption.weight(.bold))
                            .foregroundStyle(.secondary)
                    }
                    .padding(14)
                    .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
                }
            }
        }
    }
}

private struct VibeUpTeamsScreen: View {
    @ObservedObject var viewModel: VibeUpAppViewModel

    var body: some View {
        VibeUpScreen(
            title: "Takim & Eslesme",
            subtitle: "Acik pozisyonlar ve uyum skoru"
        ) {
            if let metric = viewModel.metric(named: "Venue Quality") {
                VibeUpReadinessCard(metric: metric, symbol: "chart.line.uptrend.xyaxis", tone: .green)
            }

            ForEach(viewModel.strongestTeams) { team in
                VibeUpTeamCard(team: team)
            }
        }
    }
}

private struct VibeUpVenuesScreen: View {
    @ObservedObject var viewModel: VibeUpAppViewModel

    var body: some View {
        VibeUpScreen(
            title: "Saha & Mekan",
            subtitle: "Kalite skoru, slot ve operasyon merkezi"
        ) {
            if let reservationMetric = viewModel.metric(named: "Reservation") {
                VibeUpReadinessCard(metric: reservationMetric, symbol: "creditcard", tone: .blue)
            }

            VibeUpSectionHeader(title: "Operasyon merkezi")
            ForEach(viewModel.operations) { operation in
                VibeUpOperationCard(operation: operation)
            }

            VibeUpSectionHeader(title: "Mekan kalite skoru")
            ForEach(viewModel.bestVenues) { venue in
                VibeUpVenueCard(venue: venue)
            }
        }
    }
}

private struct VibeUpProfileScreen: View {
    @ObservedObject var viewModel: VibeUpAppViewModel
    @State private var emailOrPhone = "owner@vibeup.local"
    @State private var password = "Password123!"

    var body: some View {
        VibeUpScreen(
            title: "Profil",
            subtitle: "Ayarlar, premium ve yonetim kutusu"
        ) {
            if let session = viewModel.session {
                HStack(spacing: 14) {
                    Image(systemName: "person.crop.circle.fill")
                        .font(.system(size: 64))
                        .foregroundStyle(.blue)

                    VStack(alignment: .leading, spacing: 6) {
                        Text(session.displayName)
                            .font(.title3.weight(.bold))
                        Text(session.email)
                            .foregroundStyle(.secondary)
                        HStack {
                            VibeUpStatusPill(text: session.role, tone: .green, symbol: "shield")
                            VibeUpStatusPill(text: "Premium", tone: .pink, symbol: "star")
                        }
                    }
                    Spacer()
                }
                .padding(16)
                .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))

                Button {
                    viewModel.logout()
                } label: {
                    Label("Cikis yap", systemImage: "rectangle.portrait.and.arrow.right")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
            } else {
                VStack(alignment: .leading, spacing: 12) {
                    Text("API hesabina giris")
                        .font(.headline.weight(.bold))

                    TextField("E-posta veya telefon", text: $emailOrPhone)
                        .textInputAutocapitalization(.never)
                        .textFieldStyle(.roundedBorder)

                    SecureField("Sifre", text: $password)
                        .textFieldStyle(.roundedBorder)

                    if let error = viewModel.authError {
                        Text(error)
                            .font(.footnote)
                            .foregroundStyle(.orange)
                    }

                    Button {
                        viewModel.login(emailOrPhone: emailOrPhone, password: password)
                    } label: {
                        if viewModel.isAuthLoading {
                            ProgressView()
                                .frame(maxWidth: .infinity)
                        } else {
                            Label("Giris yap", systemImage: "key")
                                .frame(maxWidth: .infinity)
                        }
                    }
                    .buttonStyle(.borderedProminent)
                    .controlSize(.large)
                    .disabled(viewModel.isAuthLoading || emailOrPhone.isEmpty || password.isEmpty)
                }
                .padding(16)
                .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
            }

            VibeUpSectionHeader(title: "Premium degeri")
            ForEach(viewModel.premiumValues) { value in
                VibeUpPremiumRow(value: value)
            }

            if let adminMetric = viewModel.metric(named: "Admin Inbox") {
                VibeUpReadinessCard(metric: adminMetric, symbol: "tray.full", tone: .orange)
            }

            VibeUpSectionHeader(title: "Platform hazirlik")
            VibeUpMetricCard(
                title: "Iki platform ilerleme",
                value: "\(viewModel.releaseReadiness.totalReadyCount)/\(viewModel.releaseReadiness.totalCount)",
                detail: "Android, iOS, shared, backend ve release kalemleri",
                symbol: "checklist",
                tone: .green
            )
            ForEach(viewModel.releaseReadiness.checks, id: \.id) { check in
                VibeUpReleaseCheckCard(check: check)
            }

            VibeUpSectionHeader(title: "Ayarlar")
            SettingsRow(title: "Hesap ve gizlilik", symbol: "lock.shield")
            SettingsRow(title: "Bildirimler", symbol: "bell.badge")
            SettingsRow(title: "Odeme ve faturalar", symbol: "creditcard")
            SettingsRow(title: "Mekan sahibi ayarlari", symbol: "building.2")
        }
    }
}

private struct SettingsRow: View {
    let title: String
    let symbol: String

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: symbol)
                .foregroundStyle(.blue)
                .frame(width: 30, height: 30)
            Text(title)
                .font(.headline.weight(.semibold))
            Spacer()
            Image(systemName: "chevron.right")
                .font(.caption.weight(.bold))
                .foregroundStyle(.secondary)
        }
        .padding(16)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
    }
}

#Preview {
    VibeUpRootView()
}
