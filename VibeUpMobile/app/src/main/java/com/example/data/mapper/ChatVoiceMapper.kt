package com.example.data.mapper

import com.example.data.api.ChatVoiceJoinResponseDto
import com.example.data.api.ChatVoiceStatusResponseDto
import com.example.domain.model.ChatVoiceJoinResult
import com.example.domain.model.ChatVoiceStatus

fun ChatVoiceStatusResponseDto.toDomain() = ChatVoiceStatus(
    isMotorRideChat = isMotorRideChat,
    canStart = canStart,
    canJoin = canJoin,
    canEnd = canEnd,
    isActive = isActive,
    isCurrentUserInVoice = isCurrentUserInVoice,
    activeParticipantCount = activeParticipantCount,
    maxParticipants = maxParticipants,
    serverUrl = serverUrl,
    liveKitRoomName = liveKitRoomName,
    sessionId = sessionId,
    startedByUserId = startedByUserId,
    startedByName = startedByName,
    startedAt = startedAt
)

fun ChatVoiceJoinResponseDto.toDomain() = ChatVoiceJoinResult(
    token = token,
    serverUrl = serverUrl,
    liveKitRoomName = liveKitRoomName,
    canPublish = canPublish,
    status = status.toDomain()
)
