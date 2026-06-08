package com.aistudio.vibeup.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedReadinessKitTest {
    @Test
    fun demoSnapshotContainsCrossPlatformDecisionMetrics() {
        val snapshot = VibeUpReadinessKit.demoSnapshot()

        assertEquals("VibeUp Shared Ready", snapshot.title)
        assertTrue(snapshot.metrics.size >= 4)
        assertTrue(snapshot.metrics.any { it.title == "Premium" && it.status == "ready" })
        assertTrue(snapshot.metrics.any { it.title == "Reservation" })
        assertTrue(snapshot.metrics.any { it.title == "Admin Inbox" })
        assertTrue(snapshot.metrics.any { it.title == "Venue Quality" })
    }
}
