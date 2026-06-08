package com.aistudio.vibeup.shared

data class SharedPlatformReadinessCheck(
    val id: String,
    val platform: String,
    val title: String,
    val detail: String,
    val status: String,
    val priority: Int
)

data class SharedPlatformReadinessSnapshot(
    val androidReadyCount: Int,
    val iosReadyCount: Int,
    val sharedReadyCount: Int,
    val backendReadyCount: Int,
    val checks: List<SharedPlatformReadinessCheck>
) {
    val totalReadyCount: Int
        get() = checks.count { it.status == "ready" }

    val totalCount: Int
        get() = checks.size
}

object VibeUpReleaseReadinessKit {
    fun mobileSnapshot(): SharedPlatformReadinessSnapshot {
        val checks = listOf(
            SharedPlatformReadinessCheck(
                id = "android-build",
                platform = "Android",
                title = "Debug build and emulator smoke",
                detail = "APK builds, installs, and opens against the local API.",
                status = "ready",
                priority = 1
            ),
            SharedPlatformReadinessCheck(
                id = "android-ui",
                platform = "Android",
                title = "Light and dark UI pass",
                detail = "Create flow, discover cards, premium cards, and core tabs are readable.",
                status = "ready",
                priority = 1
            ),
            SharedPlatformReadinessCheck(
                id = "ios-shell",
                platform = "iOS",
                title = "SwiftUI product shell",
                detail = "Home, discover, create, venues, and profile tabs are scaffolded.",
                status = "ready",
                priority = 1
            ),
            SharedPlatformReadinessCheck(
                id = "ios-xcode-build",
                platform = "iOS",
                title = "Xcode simulator build",
                detail = "Must be verified on macOS because Windows cannot build Kotlin/Native iOS targets.",
                status = "needs-mac",
                priority = 1
            ),
            SharedPlatformReadinessCheck(
                id = "shared-rules",
                platform = "Shared",
                title = "Business rules",
                detail = "Premium, reservation operations, admin inbox, venue quality, validation, and endpoint catalog live in KMP.",
                status = "ready",
                priority = 1
            ),
            SharedPlatformReadinessCheck(
                id = "backend-tests",
                platform = "Backend",
                title = "API and tests",
                detail = "Healthchecks and backend unit/integration tests are passing locally.",
                status = "ready",
                priority = 1
            ),
            SharedPlatformReadinessCheck(
                id = "release-signing",
                platform = "Release",
                title = "Store signing and production config",
                detail = "Android signed AAB, iOS signing, production HTTPS, Firebase, Maps, and payments still need release credentials.",
                status = "pending",
                priority = 2
            )
        )

        return SharedPlatformReadinessSnapshot(
            androidReadyCount = checks.count { it.platform == "Android" && it.status == "ready" },
            iosReadyCount = checks.count { it.platform == "iOS" && it.status == "ready" },
            sharedReadyCount = checks.count { it.platform == "Shared" && it.status == "ready" },
            backendReadyCount = checks.count { it.platform == "Backend" && it.status == "ready" },
            checks = checks
        )
    }
}
