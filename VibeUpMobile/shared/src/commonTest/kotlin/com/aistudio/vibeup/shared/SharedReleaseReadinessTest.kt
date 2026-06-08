package com.aistudio.vibeup.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedReleaseReadinessTest {
    @Test
    fun mobileSnapshotSeparatesReadyAndBlockedPlatformChecks() {
        val snapshot = VibeUpReleaseReadinessKit.mobileSnapshot()

        assertTrue(snapshot.totalCount >= 7)
        assertTrue(snapshot.totalReadyCount >= 5)
        assertEquals(2, snapshot.androidReadyCount)
        assertEquals(1, snapshot.iosReadyCount)
        assertEquals(1, snapshot.sharedReadyCount)
        assertEquals(1, snapshot.backendReadyCount)
        assertTrue(snapshot.checks.any { it.id == "ios-xcode-build" && it.status == "needs-mac" })
        assertTrue(snapshot.checks.any { it.id == "release-signing" && it.status == "pending" })
    }
}
