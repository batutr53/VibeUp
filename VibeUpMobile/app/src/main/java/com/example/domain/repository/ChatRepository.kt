package com.example.domain.repository

import com.example.domain.model.*

sealed class NetworkResult<out T> {
    data class Success<out T>(val data: T) : NetworkResult<T>()
    data class Error(
        val message: String,
        val errors: List<String> = emptyList(),
        val code: Int? = null
    ) : NetworkResult<Nothing>()
    data object Loading : NetworkResult<Nothing>()
}

data class PagedResult<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
    val totalPages: Int,
    val hasNextPage: Boolean
)

interface ChatRepository {
    suspend fun getMyChats(): NetworkResult<List<ChatRoom>>
    suspend fun getChatRoomDetail(chatRoomId: String): NetworkResult<ChatRoomDetail>
    suspend fun getMessages(
        chatRoomId: String,
        page: Int,
        pageSize: Int,
        search: String? = null
    ): NetworkResult<PagedResult<ChatMessage>>
    suspend fun sendMessage(chatRoomId: String, text: String, replyToMessageId: String?): NetworkResult<ChatMessage>
    suspend fun sendImageMessage(
        chatRoomId: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        text: String?,
        replyToMessageId: String?
    ): NetworkResult<ChatMessage>
    suspend fun createAnnouncement(chatRoomId: String, text: String, pinToTop: Boolean): NetworkResult<ChatMessage>
    suspend fun updateMessage(chatRoomId: String, messageId: String, text: String): NetworkResult<ChatMessage>
    suspend fun pinMessage(chatRoomId: String, messageId: String): NetworkResult<ChatMessage?>
    suspend fun unpinMessage(chatRoomId: String): NetworkResult<Unit>
    suspend fun getPinnedMessages(chatRoomId: String): NetworkResult<List<ChatMessage>>
    suspend fun restrictMember(chatRoomId: String, memberId: String, reason: String?): NetworkResult<ChatMember>
    suspend fun allowMember(chatRoomId: String, memberId: String, reason: String?): NetworkResult<ChatMember>
    suspend fun removeMember(chatRoomId: String, memberId: String, reason: String?): NetworkResult<ChatMember>
    suspend fun promoteModerator(chatRoomId: String, memberId: String, reason: String?): NetworkResult<ChatMember>
    suspend fun demoteModerator(chatRoomId: String, memberId: String, reason: String?): NetworkResult<ChatMember>
    suspend fun createReport(chatRoomId: String, messageId: String?, targetUserId: String?, reason: String, description: String): NetworkResult<ChatModerationReport>
    suspend fun markAsRead(chatRoomId: String, lastReadMessageId: String): NetworkResult<Unit>
    suspend fun mute(chatRoomId: String): NetworkResult<Unit>
    suspend fun unmute(chatRoomId: String): NetworkResult<Unit>
    suspend fun sharePost(chatRoomId: String, postId: String, text: String?): NetworkResult<ChatMessage>
    suspend fun shareEvent(chatRoomId: String, eventId: String, text: String?): NetworkResult<ChatMessage>
    suspend fun deleteMessage(chatRoomId: String, messageId: String): NetworkResult<Unit>
    suspend fun getVoiceStatus(chatRoomId: String): NetworkResult<ChatVoiceStatus>
    suspend fun startVoiceSession(chatRoomId: String): NetworkResult<ChatVoiceStatus>
    suspend fun joinVoiceSession(chatRoomId: String, enableMic: Boolean): NetworkResult<ChatVoiceJoinResult>
    suspend fun leaveVoiceSession(chatRoomId: String): NetworkResult<ChatVoiceStatus>
    suspend fun endVoiceSession(chatRoomId: String): NetworkResult<ChatVoiceStatus>
}
