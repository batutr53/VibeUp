package com.example.data.mapper

import com.example.data.api.*
import com.example.domain.model.*

fun ChatRoomListItemDto.toDomain() = ChatRoom(
    id = id,
    type = type,
    title = title,
    eventId = eventId,
    teamId = teamId,
    reservationId = reservationId,
    lastMessageText = lastMessageText,
    lastMessageAt = lastMessageAt,
    unreadCount = unreadCount,
    isMuted = isMuted,
    isReadOnly = isReadOnly,
    isActive = isActive
)

fun ChatRoomDetailDto.toDomain() = ChatRoomDetail(
    id = id,
    type = type,
    title = title,
    eventId = eventId,
    teamId = teamId,
    reservationId = reservationId,
    isActive = isActive,
    isReadOnly = isReadOnly,
    canSendMessage = canSendMessage,
    canManageRoom = canManageRoom,
    currentUserRole = currentUserRole,
    members = members?.map { it.toDomain() } ?: emptyList(),
    lastMessageText = lastMessageText,
    lastMessageAt = lastMessageAt,
    unreadCount = unreadCount,
    currentUserLastReadMessageId = currentUserLastReadMessageId,
    pinnedMessage = pinnedMessage?.toDomain()
)

fun ChatMemberDto.toDomain() = ChatMember(
    id = id,
    userId = userId,
    fullName = fullName,
    avatarUrl = avatarUrl,
    role = role,
    joinedAt = joinedAt,
    leftAt = leftAt,
    canSendMessage = canSendMessage,
    isCurrentUser = isCurrentUser,
    isActiveMember = isActiveMember,
    canBeModeratedByCurrentUser = canBeModeratedByCurrentUser
)

fun ChatMessageDto.toDomain(currentUserId: String) = ChatMessage(
    id = id,
    chatRoomId = chatRoomId,
    senderUserId = senderUserId,
    senderFullName = senderFullName.orEmpty(),
    senderAvatarUrl = senderAvatarUrl,
    type = type,
    text = if (isDeleted) "Bu mesaj silindi." else text,
    attachmentUrl = attachmentUrl,
    replyToMessageId = replyToMessageId,
    replyToMessagePreview = replyToMessagePreview,
    isMine = isMine || (senderUserId == currentUserId),
    isDeleted = isDeleted,
    isPinned = isPinned,
    isEdited = isEdited,
    editedAt = editedAt,
    readByCount = readByCount,
    isSeenByOthers = isSeenByOthers,
    readByUserNames = readByUserNames ?: emptyList(),
    createdAt = createdAt
)

fun ChatMessageDto.toDomain() = ChatMessage(
    id = id,
    chatRoomId = chatRoomId,
    senderUserId = senderUserId,
    senderFullName = senderFullName.orEmpty(),
    senderAvatarUrl = senderAvatarUrl,
    type = type,
    text = if (isDeleted) "Bu mesaj silindi." else text,
    attachmentUrl = attachmentUrl,
    replyToMessageId = replyToMessageId,
    replyToMessagePreview = replyToMessagePreview,
    isMine = isMine,
    isDeleted = isDeleted,
    isPinned = isPinned,
    isEdited = isEdited,
    editedAt = editedAt,
    readByCount = readByCount,
    isSeenByOthers = isSeenByOthers,
    readByUserNames = readByUserNames ?: emptyList(),
    createdAt = createdAt
)

fun ChatSignalRMessagePayloadDto.toDomain(currentUserId: String) = ChatMessage(
    id = message.id,
    chatRoomId = chatRoomId,
    senderUserId = message.senderUserId,
    senderFullName = message.senderFullName.orEmpty(),
    senderAvatarUrl = message.senderAvatarUrl,
    type = message.type,
    text = if (message.isDeleted) "Bu mesaj silindi." else message.text,
    attachmentUrl = message.attachmentUrl,
    replyToMessageId = message.replyToMessageId,
    replyToMessagePreview = message.replyToMessagePreview,
    isMine = message.senderUserId == currentUserId,
    isDeleted = message.isDeleted,
    isPinned = message.isPinned,
    isEdited = message.isEdited,
    editedAt = message.editedAt,
    readByCount = message.readByCount,
    isSeenByOthers = message.isSeenByOthers,
    readByUserNames = message.readByUserNames ?: emptyList(),
    createdAt = message.createdAt
)

fun ChatModerationReportDto.toDomain() = ChatModerationReport(
    id = id,
    chatRoomId = chatRoomId,
    chatMessageId = chatMessageId,
    reportedUserId = reportedUserId,
    reportedUserName = reportedUserName,
    reason = reason,
    description = description,
    status = status,
    createdAt = createdAt
)
