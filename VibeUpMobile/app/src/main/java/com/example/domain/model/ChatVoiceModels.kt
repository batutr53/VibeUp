package com.example.domain.model

data class ChatVoiceStatus(
    val isMotorRideChat: Boolean = false,
    val canStart: Boolean = false,
    val canJoin: Boolean = false,
    val canEnd: Boolean = false,
    val isActive: Boolean = false,
    val isCurrentUserInVoice: Boolean = false,
    val activeParticipantCount: Int = 0,
    val maxParticipants: Int = 0,
    val serverUrl: String? = null,
    val liveKitRoomName: String? = null,
    val sessionId: String? = null,
    val startedByUserId: String? = null,
    val startedByName: String? = null,
    val startedAt: String? = null
)

data class ChatVoiceJoinResult(
    val token: String,
    val serverUrl: String,
    val liveKitRoomName: String,
    val canPublish: Boolean,
    val status: ChatVoiceStatus
)
