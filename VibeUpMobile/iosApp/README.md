# VibeUp iOS

This is the SwiftUI shell for the iOS version of VibeUp.

The app is intentionally thin. Product rules stay in `shared`, while this shell renders the decisions returned by `VibeUpShared.framework`.

## Open on macOS

1. Install Xcode.
2. Open `iosApp/VibeUpIOS.xcodeproj`.
3. Select the `VibeUpIOS` scheme.
4. Pick an iOS simulator.
5. Build and run.

The Xcode project has a pre-build script that runs:

```bash
./gradlew :shared:embedAndSignAppleFrameworkForXcode
```

That script builds and embeds `VibeUpShared.framework` for the selected simulator or device.

## Manual framework checks

From `VibeUpMobile` on macOS:

```bash
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
./gradlew :shared:linkReleaseFrameworkIosArm64
```

Expected framework name:

```text
VibeUpShared.framework
```

## CI build

The repository includes `.github/workflows/mobile-ios-ci.yml`.

That workflow runs on `macos-15` and checks:

- shared Kotlin Android host tests
- Kotlin/Native framework embedding through the Xcode pre-build phase
- SwiftUI app compilation for iOS Simulator with code signing disabled

It is a compile and integration gate, not a TestFlight archive. Release `.ipa` export still needs Apple Developer signing credentials on a Mac or hosted macOS runner.

## Current app surface

`VibeUpIOS/ContentView.swift` now starts the SwiftUI tab shell:

- Ana
- Kesfet
- Olustur
- Saha
- Profil

Takim/eslesme kartlari Kesfet icinde yer alir, boylece iPhone'da tab bar `More` sekmesine dusmez.

The shell consumes `VibeUpReadinessKit.shared.demoSnapshot()` through `VibeUpAppViewModel`, so Swift can render the shared Kotlin decisions for:

- premium access
- reservation operation actions
- admin inbox priority
- venue quality score

It also includes a small `VibeUpAPIClient` for development bootstrap checks:

- `GET /healthchecks`
- `GET /api/categories`
- `GET /api/events`
- `GET /api/venues`
- `GET /api/teams`
- `GET /api/venues/{id}`
- `GET /api/reservations/my`
- `GET /api/venue-owner/reservations`
- `GET /api/admin/venues`
- `POST /api/auth/login`
- `POST /api/auth/refresh-token`
- `GET /api/auth/me`
- `GET /api/premium/me`
- `POST /api/events`
- `POST /api/venues`
- `POST /api/teams`
- `POST /api/reservations`

Endpoint URLs come from the shared Kotlin `VibeUpApiCatalog`, so Android and iOS can keep the same API paths and query encoding rules.

For iOS Simulator on the same Mac as the API, the default base URL is:

```text
http://localhost:5023
```

For a physical iPhone or a backend running on another machine, update `VibeUpAPIEnvironment.development` to the LAN host before running.

The current iOS client can:

- show local seed data while the API is unavailable
- fetch real category, event, venue, and team lists when the API is reachable
- log in with `auth/login`
- persist the auth session in Keychain
- call authenticated `premium/me`
- create events with real category IDs and `POST /api/events`
- create venues with `POST /api/venues`
- create teams with `POST /api/teams`
- create reservations with the first available venue slot and `POST /api/reservations`
- merge user reservations, venue-owner operations, and admin venue approvals into the operation center
- keep API URL generation in shared Kotlin

Next iOS implementation step: run the Swift/Xcode build on macOS, then replace the automatic first-slot reservation shortcut with a native slot picker.

## Release readiness

The Profile tab renders `VibeUpReleaseReadinessKit.shared.mobileSnapshot()` for the current two-platform checklist:

- Android build and UI smoke
- iOS SwiftUI shell
- macOS/Xcode simulator verification
- shared business rules
- backend tests
- release signing and production credentials

## API migration target

The shared module now exposes platform-neutral API contracts:

- `SharedEventRepository`
- `SharedVenueRepository`
- `SharedReservationRepository`
- `SharedPremiumRepository`

The iOS app should receive Swift adapters backed by a Kotlin/Native transport, then render shared models and shared policy decisions. Avoid duplicating premium, reservation, venue quality, or admin inbox rules in Swift.
