package com.example.notifications

import android.content.Intent
import android.net.Uri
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
    private const val EXTRA_POST_ID = "postId"
    private const val EXTRA_STORY_ID = "storyId"
    private const val EXTRA_CLUB_ID = "clubId"
    private const val EXTRA_USER_ID = "userId"
    private const val EXTRA_FOLLOW_REQUEST_ID = "followRequestId"

    private val _pendingTarget = MutableStateFlow<NotificationNavigationTarget?>(null)
    val pendingTarget: StateFlow<NotificationNavigationTarget?> = _pendingTarget.asStateFlow()

    fun handleIntent(intent: Intent?) {
        if (intent == null) return

        intent.data?.let { uri ->
            parseDeepLink(uri)?.let { target ->
                _pendingTarget.value = target
                return
            }
        }

        val extras = intent.extras ?: return
        val type = extras.getString(EXTRA_TYPE)
        val data = listOf(
            EXTRA_CHAT_ROOM_ID,
            EXTRA_EVENT_ID,
            EXTRA_RESERVATION_ID,
            EXTRA_POST_ID,
            EXTRA_STORY_ID,
            EXTRA_CLUB_ID,
            EXTRA_USER_ID,
            EXTRA_FOLLOW_REQUEST_ID
        ).mapNotNull { key -> extras.getString(key)?.let { key to it } }.toMap()

        _pendingTarget.value = targetFor(type, data)
    }

    fun targetFor(type: String?, data: Map<String, String>): NotificationNavigationTarget? {
        val chatRoomId = data[EXTRA_CHAT_ROOM_ID]
        val eventId = data[EXTRA_EVENT_ID]
        val reservationId = data[EXTRA_RESERVATION_ID]
        val postId = data[EXTRA_POST_ID]
        val storyId = data[EXTRA_STORY_ID]
        val clubId = data[EXTRA_CLUB_ID]
        val userId = data[EXTRA_USER_ID]
        val followRequestId = data[EXTRA_FOLLOW_REQUEST_ID]

        return when {
            !chatRoomId.isNullOrBlank() -> NotificationNavigationTarget(
                route = Screen.ChatDetail.createRoute(chatRoomId),
                sourceType = type
            )

            !postId.isNullOrBlank() -> NotificationNavigationTarget(
                route = Screen.PostDetail.createRoute(postId),
                sourceType = type
            )

            !storyId.isNullOrBlank() -> NotificationNavigationTarget(
                route = Screen.StoryViewer.createRoute(storyId),
                sourceType = type
            )

            !followRequestId.isNullOrBlank() ||
                type.equals("FollowRequest", ignoreCase = true) -> NotificationNavigationTarget(
                route = Screen.FollowRequests.route,
                sourceType = type
            )

            !clubId.isNullOrBlank() -> NotificationNavigationTarget(
                route = Screen.ClubProfile.createRoute(clubId),
                sourceType = type
            )

            !userId.isNullOrBlank() -> NotificationNavigationTarget(
                route = Screen.UserProfile.createRoute(userId),
                sourceType = type
            )

            !eventId.isNullOrBlank() && isMotorRideLiveType(type) -> NotificationNavigationTarget(
                route = Screen.MotorRideLive.createRoute(eventId),
                sourceType = type
            )

            !eventId.isNullOrBlank() && isFootActivityLiveType(type) -> NotificationNavigationTarget(
                route = Screen.FootActivityLive.createRoute(eventId),
                sourceType = type
            )

            !eventId.isNullOrBlank() -> NotificationNavigationTarget(
                route = Screen.EventDetail.createRoute(eventId),
                sourceType = type
            )

            !reservationId.isNullOrBlank() -> NotificationNavigationTarget(
                route = Screen.ReservationDetail.createRoute(reservationId),
                sourceType = type
            )

            type.equals("ChatMessage", ignoreCase = true) ||
                type.equals("ChatModeration", ignoreCase = true) -> NotificationNavigationTarget(
                route = Screen.Chats.route,
                sourceType = type
            )

            type.equals("ClubJoinRequest", ignoreCase = true) -> NotificationNavigationTarget(
                route = Screen.Clubs.route,
                sourceType = type
            )

            else -> null
        }
    }

    fun clear() {
        _pendingTarget.value = null
    }

    private fun isMotorRideLiveType(type: String?): Boolean {
        return when (type?.lowercase()) {
            "motorridestarted",
            "motorridedeviation",
            "motorridereststop",
            "motorrideendreached" -> true
            else -> false
        }
    }

    private fun isFootActivityLiveType(type: String?): Boolean {
        return when (type?.lowercase()) {
            "footactivitystarted",
            "footactivitydeviation",
            "footactivityreststop",
            "footactivityendreached" -> true
            else -> false
        }
    }

    private fun parseDeepLink(uri: Uri): NotificationNavigationTarget? {
        val segments = uri.pathSegments.filter { it.isNotBlank() }
        return when {
            uri.scheme.equals("vibeup", ignoreCase = true) && uri.host.equals("events", ignoreCase = true) -> {
                val eventId = segments.firstOrNull() ?: return null
                NotificationNavigationTarget(Screen.EventDetail.createRoute(eventId), "deep_link")
            }
            uri.scheme.equals("vibeup", ignoreCase = true) &&
                (uri.host.equals("user", ignoreCase = true) || uri.host.equals("u", ignoreCase = true)) -> {
                val username = segments.firstOrNull()?.trim().orEmpty()
                if (username.isBlank()) null
                else NotificationNavigationTarget(Screen.UserProfileByUsername.createRoute(username), "deep_link")
            }
            uri.scheme.equals("https", ignoreCase = true) &&
                uri.host.equals("vibeup.app", ignoreCase = true) &&
                segments.firstOrNull()?.equals("u", ignoreCase = true) == true &&
                segments.size >= 2 -> {
                NotificationNavigationTarget(Screen.UserProfileByUsername.createRoute(segments[1]), "deep_link")
            }
            else -> null
        }
    }
}
