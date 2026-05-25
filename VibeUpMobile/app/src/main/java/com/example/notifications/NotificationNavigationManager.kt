package com.example.notifications

import android.content.Intent
import com.example.presentation.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationNavigationTarget(
    val route: String,
    val sourceType: String? = null
)

object NotificationNavigationManager {
    private const val EXTRA_TYPE = "type"
    private const val EXTRA_CHAT_ROOM_ID = "chatRoomId"
    private const val EXTRA_EVENT_ID = "eventId"
    private const val EXTRA_RESERVATION_ID = "reservationId"

    private val _pendingTarget = MutableStateFlow<NotificationNavigationTarget?>(null)
    val pendingTarget: StateFlow<NotificationNavigationTarget?> = _pendingTarget.asStateFlow()

    fun handleIntent(intent: Intent?) {
        if (intent == null) return

        val extras = intent.extras ?: return
        val type = extras.getString(EXTRA_TYPE)
        val chatRoomId = extras.getString(EXTRA_CHAT_ROOM_ID)
        val eventId = extras.getString(EXTRA_EVENT_ID)
        val reservationId = extras.getString(EXTRA_RESERVATION_ID)

        _pendingTarget.value = when {
            !chatRoomId.isNullOrBlank() -> NotificationNavigationTarget(
                route = Screen.ChatDetail.createRoute(chatRoomId),
                sourceType = type
            )

            !eventId.isNullOrBlank() -> NotificationNavigationTarget(
                route = Screen.EventDetail.createRoute(eventId),
                sourceType = type
            )

            !reservationId.isNullOrBlank() -> NotificationNavigationTarget(
                route = Screen.Profile.route,
                sourceType = type
            )

            type.equals("ChatMessage", ignoreCase = true) ||
                type.equals("ChatModeration", ignoreCase = true) -> NotificationNavigationTarget(
                route = Screen.Chats.route,
                sourceType = type
            )

            else -> null
        }
    }

    fun clear() {
        _pendingTarget.value = null
    }
}
