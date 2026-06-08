# VibeUp Shared

This Kotlin Multiplatform module is the first iOS-ready layer for VibeUp.

It should contain code that can run on Android and iOS without platform APIs:

- domain models that are not Android-specific
- validation and formatting rules
- scoring/business logic
- repository contracts and API DTOs after they are made platform-neutral

Keep Android-only integrations in `app` until they receive platform adapters:

- Android activity/navigation shell
- Firebase Messaging
- Google Maps Android
- CameraX and ML Kit
- tracking services and notifications
- Hilt/Room Android infrastructure

Recommended migration order:

1. Move pure validation and scoring logic to `shared`.
2. Move domain models and repository interfaces.
3. Add Ktor or another multiplatform API client.
4. Add platform adapters for maps, notifications, camera, and live tracking.
5. Add an `iosApp` Xcode shell on macOS and consume the shared framework.

## Current shared API

The module now owns the platform-neutral rules that Android and iOS should both use:

- `VibeUpFormValidator`: title, description, participant count, and price validation.
- `MatchmakingScorer`: team matching and recruiting score.
- `VenueQualityScorer`: venue readiness score and missing signals.
- `AdminVenueReviewScorer` and `AdminInboxPolicy`: admin approval risk, priority, and next action.
- `PremiumAccessPolicy`: premium entitlement and usage-limit decisions.
- `ReservationOperationsPolicy`: customer, venue owner, and operation-center action decisions.
- `SharedApiEnvironment` and `VibeUpApiEndpoints`: platform-neutral endpoint and query construction.
- `SharedEventRepository`, `SharedVenueRepository`, `SharedReservationRepository`, `SharedPremiumRepository`: shared data contracts for Android and iOS adapters.

Android consumes these APIs through mapper extensions in `app/src/main/java/com/example/domain/mapper/SharedDomainMappers.kt`.
Android API request contracts are bridged through `app/src/main/java/com/example/domain/mapper/SharedApiMappers.kt` and `app/src/main/java/com/example/data/mapper/SharedApiDtoMappers.kt`.

## Android verification

From `VibeUpMobile`:

```powershell
.\gradlew.bat :shared:testAndroidHostTest --console=plain
.\gradlew.bat :app:compileDebugKotlin --console=plain
```

## iOS framework build

Run these on macOS with Xcode installed. Windows will disable Kotlin/Native iOS targets, which is expected.

```bash
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
./gradlew :shared:linkReleaseFrameworkIosArm64
```

The framework base name is `VibeUpShared`.

Typical generated locations:

```text
shared/build/bin/iosSimulatorArm64/debugFramework/VibeUpShared.framework
shared/build/bin/iosArm64/releaseFramework/VibeUpShared.framework
```

Add the generated framework to an Xcode iOS shell app, then import it from Swift:

```swift
import VibeUpShared

let titleResult = VibeUpFormValidator.shared.title(value: "Hali saha")
let decision = PremiumAccessPolicy.shared.decide(
    summary: premiumSummary,
    featureCode: "event.qr_checkin"
)
```

Keep Swift UI screens thin: map API responses into shared models, ask shared policies for decisions, and render buttons/cards from those decisions.

## Shared API migration

The first API migration layer is now in common Kotlin:

```kotlin
val environment = SharedApiEnvironment("https://api.vibeup.app")
val endpoint = VibeUpApiEndpoints.events(
    SharedEventFilter(city = "Istanbul", onlyAvailable = true)
)
val url = environment.resolve(endpoint)
```

Next implementation step is to add a Ktor-backed `SharedHttpTransport` implementation per platform:

- Android: Ktor CIO/OkHttp engine or an adapter over existing Retrofit while migration continues.
- iOS: Ktor Darwin engine.

Repository implementations should depend on the shared contracts, not directly on Android-only Retrofit interfaces.

## iOS shell app

The repository now includes a SwiftUI shell at:

```text
iosApp/VibeUpIOS.xcodeproj
```

Open it on macOS. The project runs `:shared:embedAndSignAppleFrameworkForXcode` before Swift compilation and renders `VibeUpReadinessKit.demoSnapshot()` to prove Swift can consume the shared Kotlin rules.
