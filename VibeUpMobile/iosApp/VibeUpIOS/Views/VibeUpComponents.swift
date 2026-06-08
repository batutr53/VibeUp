import SwiftUI
import VibeUpShared

struct VibeUpScreen<Content: View>: View {
    let title: String
    let subtitle: String
    let content: Content

    init(title: String, subtitle: String, @ViewBuilder content: () -> Content) {
        self.title = title
        self.subtitle = subtitle
        self.content = content()
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(title)
                            .font(.largeTitle.weight(.bold))
                            .foregroundStyle(.primary)
                            .lineLimit(2)

                        Text(subtitle)
                            .font(.body)
                            .foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    content
                }
                .padding(20)
            }
            .background(Color(.systemGroupedBackground))
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
        }
    }
}

struct VibeUpSectionHeader: View {
    let title: String
    var actionTitle: String?

    var body: some View {
        HStack {
            Text(title)
                .font(.title3.weight(.bold))
            Spacer()
            if let actionTitle {
                Text(actionTitle)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.blue)
            }
        }
    }
}

struct VibeUpStatusPill: View {
    let text: String
    let tone: VibeUpTone
    var symbol: String?

    var body: some View {
        HStack(spacing: 6) {
            if let symbol {
                Image(systemName: symbol)
            }
            Text(text)
        }
        .font(.caption.weight(.bold))
        .padding(.horizontal, 10)
        .padding(.vertical, 7)
        .background(tone.color.opacity(0.14), in: Capsule())
        .foregroundStyle(tone.color)
    }
}

struct VibeUpMetricCard: View {
    let title: String
    let value: String
    let detail: String
    let symbol: String
    let tone: VibeUpTone

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Image(systemName: symbol)
                    .font(.title3.weight(.semibold))
                    .foregroundStyle(tone.color)
                    .frame(width: 34, height: 34)
                    .background(tone.color.opacity(0.12), in: RoundedRectangle(cornerRadius: 8))

                Spacer()

                Text(value)
                    .font(.title3.weight(.bold))
                    .foregroundStyle(.primary)
            }

            VStack(alignment: .leading, spacing: 4) {
                Text(title)
                    .font(.headline.weight(.semibold))
                Text(detail)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .lineLimit(2)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
    }
}

struct VibeUpReadinessCard: View {
    let metric: SharedReadinessMetric
    let symbol: String
    let tone: VibeUpTone

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .top) {
                Label(metric.title, systemImage: symbol)
                    .font(.headline.weight(.semibold))
                    .foregroundStyle(.primary)

                Spacer()

                VibeUpStatusPill(text: metric.status, tone: tone)
            }

            Text(metric.value)
                .font(.title3.weight(.bold))
                .foregroundStyle(.primary)

            Text(metric.detail)
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .lineLimit(2)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
    }
}

struct VibeUpEventCard: View {
    let event: VibeUpEventItem

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(alignment: .top) {
                Label(event.category, systemImage: event.symbol)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.primary)

                Spacer()

                Text(event.price)
                    .font(.headline.weight(.bold))
            }

            Text(event.title)
                .font(.title3.weight(.bold))
                .lineLimit(2)

            Divider()

            HStack(alignment: .bottom) {
                VStack(alignment: .leading, spacing: 6) {
                    Label(event.startsAt, systemImage: "calendar")
                    Label("\(event.district), \(event.city)", systemImage: "location")
                }
                .font(.subheadline)
                .foregroundStyle(.secondary)

                Spacer()

                VStack(alignment: .trailing, spacing: 4) {
                    Text("\(event.remainingSlots) kontenjan")
                        .font(.subheadline.weight(.bold))
                        .foregroundStyle(event.remainingSlots <= 4 ? .orange : .blue)
                    Text(event.organizer)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
        }
        .padding(16)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
    }
}

struct VibeUpVenueCard: View {
    let venue: VibeUpVenueItem

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                VStack(alignment: .leading, spacing: 4) {
                    Text(venue.name)
                        .font(.headline.weight(.bold))
                    Text("\(venue.type) - \(venue.district)")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }

                Spacer()

                VibeUpStatusPill(
                    text: venue.isVerified ? "Onayli" : "Incelemede",
                    tone: venue.isVerified ? .green : .orange,
                    symbol: venue.isVerified ? "checkmark.seal" : "clock"
                )
            }

            HStack(spacing: 12) {
                VibeUpMiniStat(title: "Kalite", value: "\(venue.qualityScore)")
                VibeUpMiniStat(title: "Puan", value: venue.rating)
                VibeUpMiniStat(title: "Slot", value: "\(venue.availableSlots)")
            }

            HStack {
                Label(venue.price, systemImage: "banknote")
                    .font(.subheadline.weight(.semibold))
                Spacer()
                Text("Rezervasyon")
                    .font(.subheadline.weight(.bold))
                    .foregroundStyle(.blue)
            }
        }
        .padding(16)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
    }
}

struct VibeUpTeamCard: View {
    let team: VibeUpTeamItem

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                VStack(alignment: .leading, spacing: 4) {
                    Text(team.name)
                        .font(.headline.weight(.bold))
                    Text("\(team.sport) - \(team.district)")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                Spacer()
                VibeUpStatusPill(text: "%\(team.matchScore)", tone: .blue, symbol: "scope")
            }

            HStack {
                VibeUpStatusPill(text: team.level, tone: .gray)
                ForEach(team.openPositions, id: \.self) { position in
                    VibeUpStatusPill(text: position, tone: .orange)
                }
            }
        }
        .padding(16)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
    }
}

struct VibeUpOperationCard: View {
    let operation: VibeUpOperationItem

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: "calendar.badge.clock")
                .font(.title3.weight(.semibold))
                .foregroundStyle(operation.tone.color)
                .frame(width: 42, height: 42)
                .background(operation.tone.color.opacity(0.12), in: RoundedRectangle(cornerRadius: 8))

            VStack(alignment: .leading, spacing: 4) {
                Text(operation.title)
                    .font(.headline.weight(.semibold))
                Text(operation.subtitle)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                Text(operation.status)
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(operation.tone.color)
            }

            Spacer()

            Text(operation.action)
                .font(.subheadline.weight(.bold))
                .foregroundStyle(.blue)
                .multilineTextAlignment(.trailing)
        }
        .padding(16)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
    }
}

struct VibeUpPremiumRow: View {
    let value: VibeUpPremiumValue

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: value.symbol)
                .font(.headline.weight(.semibold))
                .foregroundStyle(value.unlocked ? .green : .secondary)
                .frame(width: 38, height: 38)
                .background((value.unlocked ? Color.green : Color.gray).opacity(0.12), in: RoundedRectangle(cornerRadius: 8))

            VStack(alignment: .leading, spacing: 4) {
                Text(value.title)
                    .font(.headline.weight(.semibold))
                Text(value.detail)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }

            Spacer()

            Image(systemName: value.unlocked ? "checkmark.circle.fill" : "lock.fill")
                .foregroundStyle(value.unlocked ? .green : .secondary)
        }
        .padding(14)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
    }
}

struct VibeUpReleaseCheckCard: View {
    let check: SharedPlatformReadinessCheck

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: symbol)
                .font(.headline.weight(.semibold))
                .foregroundStyle(tone.color)
                .frame(width: 38, height: 38)
                .background(tone.color.opacity(0.12), in: RoundedRectangle(cornerRadius: 8))

            VStack(alignment: .leading, spacing: 5) {
                HStack {
                    Text(check.platform)
                        .font(.caption.weight(.bold))
                        .foregroundStyle(tone.color)
                    Text("P\(check.priority)")
                        .font(.caption.weight(.bold))
                        .foregroundStyle(.secondary)
                }

                Text(check.title)
                    .font(.headline.weight(.semibold))
                    .foregroundStyle(.primary)

                Text(check.detail)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .lineLimit(3)
            }

            Spacer()

            VibeUpStatusPill(text: check.status, tone: tone)
        }
        .padding(14)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
    }

    private var tone: VibeUpTone {
        switch check.status {
        case "ready":
            return .green
        case "needs-mac":
            return .orange
        case "pending":
            return .pink
        default:
            return .gray
        }
    }

    private var symbol: String {
        switch check.platform {
        case "Android":
            return "apps.iphone"
        case "iOS":
            return "iphone"
        case "Shared":
            return "square.stack.3d.up"
        case "Backend":
            return "server.rack"
        default:
            return "checklist"
        }
    }
}

private struct VibeUpMiniStat: View {
    let title: String
    let value: String

    var body: some View {
        VStack(spacing: 4) {
            Text(value)
                .font(.headline.weight(.bold))
            Text(title)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 10)
        .background(Color(.tertiarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 8))
    }
}
