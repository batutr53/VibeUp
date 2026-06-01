package com.example.notifications

import android.content.Intent
import com.example.presentation.navigation.Screen
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationNavigationManagerTest {

    @After
    fun tearDown() {
        NotificationNavigationManager.clear()
    }

    @Test
    fun footActivityStarted_opensLiveScreen() {
        NotificationNavigationManager.handleIntent(
            Intent()
                .putExtra("type", "FootActivityStarted")
                .putExtra("eventId", "foot-event")
        )

        assertEquals(
            Screen.FootActivityLive.createRoute("foot-event"),
            NotificationNavigationManager.pendingTarget.value?.route
        )
    }

    @Test
    fun motorRideStarted_opensLiveScreen() {
        NotificationNavigationManager.handleIntent(
            Intent()
                .putExtra("type", "MotorRideStarted")
                .putExtra("eventId", "motor-event")
        )

        assertEquals(
            Screen.MotorRideLive.createRoute("motor-event"),
            NotificationNavigationManager.pendingTarget.value?.route
        )
    }

    @Test
    fun footActivityDeviation_opensLiveScreen() {
        NotificationNavigationManager.handleIntent(
            Intent()
                .putExtra("type", "FootActivityDeviation")
                .putExtra("eventId", "foot-event")
        )

        assertEquals(
            Screen.FootActivityLive.createRoute("foot-event"),
            NotificationNavigationManager.pendingTarget.value?.route
        )
    }

    @Test
    fun followRequest_withUserId_opensRequestList() {
        NotificationNavigationManager.handleIntent(
            Intent()
                .putExtra("type", "FollowRequest")
                .putExtra("userId", "requesting-user")
        )

        assertEquals(
            Screen.FollowRequests.route,
            NotificationNavigationManager.pendingTarget.value?.route
        )
    }

    @Test
    fun storedChatNotification_opensChatDetail() {
        val target = NotificationNavigationManager.targetFor(
            "ChatMessage",
            mapOf("chatRoomId" to "chat-room")
        )

        assertEquals(Screen.ChatDetail.createRoute("chat-room"), target?.route)
    }

    @Test
    fun reservationNotification_opensReservationDetail() {
        val target = NotificationNavigationManager.targetFor(
            "ReservationConfirmed",
            mapOf("reservationId" to "reservation-id")
        )

        assertEquals(Screen.ReservationDetail.createRoute("reservation-id"), target?.route)
    }
}
