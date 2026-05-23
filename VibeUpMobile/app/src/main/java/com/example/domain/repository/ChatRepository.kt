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
    suspend fun getMessages(chatRoomId: String, page: Int, pageSize: Int): NetworkResult<PagedResult<ChatMessage>>
    suspend fun sendMessage(chatRoomId: String, text: String, replyToMessageId: String?): NetworkResult<ChatMessage>
    suspend fun updateMessage(chatRoomId: String, messageId: String, text: String): NetworkResult<ChatMessage>
    suspend fun markAsRead(chatRoomId: String, lastReadMessageId: String): NetworkResult<Unit>
    suspend fun mute(chatRoomId: String): NetworkResult<Unit>
    suspend fun unmute(chatRoomId: String): NetworkResult<Unit>
    suspend fun deleteMessage(chatRoomId: String, messageId: String): NetworkResult<Unit>
}
