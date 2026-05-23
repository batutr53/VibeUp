package com.example.data.repository

import com.example.data.api.*
import com.example.data.mapper.*
import com.example.data.preference.SessionManager
import com.example.domain.model.*
import com.example.domain.repository.ChatRepository
import com.example.domain.repository.NetworkResult
import com.example.domain.repository.PagedResult
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.*

class ChatRepositoryImpl(
    private val chatApi: ChatApi,
    private val sessionManager: SessionManager
) : ChatRepository {

    private suspend fun getCurrentUserId(): String {
        return sessionManager.userFlow.firstOrNull()?.id ?: "current_user_id"
    }

    override suspend fun getMyChats(): NetworkResult<List<ChatRoom>> {
        return try {
            val apiResponse = chatApi.getMyChats()
            if (apiResponse.success && apiResponse.data != null) {
                val rooms = apiResponse.data.map { it.toDomain() }
                NetworkResult.Success(rooms)
            } else {
                NetworkResult.Error(apiResponse.message ?: "Sohbetler alınamadı.", apiResponse.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun getChatRoomDetail(chatRoomId: String): NetworkResult<ChatRoomDetail> {
        return try {
            val apiResponse = chatApi.getChatRoomDetail(chatRoomId)
            if (apiResponse.success && apiResponse.data != null) {
                NetworkResult.Success(apiResponse.data.toDomain())
            } else {
                NetworkResult.Error(apiResponse.message ?: "Sohbet odası detayı alınamadı.", apiResponse.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun getMessages(
        chatRoomId: String,
        page: Int,
        pageSize: Int
    ): NetworkResult<PagedResult<ChatMessage>> {
        return try {
            val apiResponse = chatApi.getMessages(chatRoomId, page, pageSize)
            if (apiResponse.success && apiResponse.data != null) {
                val myId = getCurrentUserId()
                val mappedItems = apiResponse.data.items.map { it.toDomain(myId) }
                NetworkResult.Success(
                    PagedResult(
                        items = mappedItems,
                        page = apiResponse.data.page,
                        pageSize = apiResponse.data.pageSize,
                        totalCount = apiResponse.data.totalCount,
                        totalPages = apiResponse.data.totalPages,
                        hasNextPage = apiResponse.data.hasNextPage
                    )
                )
            } else {
                NetworkResult.Error(apiResponse.message ?: "Mesajlar alınamadı.", apiResponse.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun sendMessage(
        chatRoomId: String,
        text: String,
        replyToMessageId: String?
    ): NetworkResult<ChatMessage> {
        return try {
            val myId = getCurrentUserId()
            val apiResponse = chatApi.sendMessage(chatRoomId, SendChatMessageRequestDto(text, replyToMessageId))
            if (apiResponse.success && apiResponse.data != null) {
                val sentMsg = apiResponse.data.toDomain(myId)
                NetworkResult.Success(sentMsg)
            } else {
                NetworkResult.Error(apiResponse.message ?: "Mesaj gönderilemedi.", apiResponse.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun updateMessage(
        chatRoomId: String,
        messageId: String,
        text: String
    ): NetworkResult<ChatMessage> {
        return try {
            val myId = getCurrentUserId()
            val apiResponse = chatApi.updateMessage(chatRoomId, messageId, UpdateChatMessageRequestDto(text))
            if (apiResponse.success && apiResponse.data != null) {
                NetworkResult.Success(apiResponse.data.toDomain(myId))
            } else {
                NetworkResult.Error(apiResponse.message ?: "Mesaj güncellenemedi.", apiResponse.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun markAsRead(
        chatRoomId: String,
        lastReadMessageId: String
    ): NetworkResult<Unit> {
        return try {
            val response = chatApi.markAsRead(chatRoomId, MarkChatAsReadRequestDto(lastReadMessageId))
            if (response.success) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.message ?: "Okundu olarak işaretlenemedi.", response.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun mute(chatRoomId: String): NetworkResult<Unit> {
        return try {
            val response = chatApi.mute(chatRoomId)
            if (response.success) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.message ?: "Sessize alma başarısız oldu.", response.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun unmute(chatRoomId: String): NetworkResult<Unit> {
        return try {
            val response = chatApi.unmute(chatRoomId)
            if (response.success) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.message ?: "Sesi açma başarısız oldu.", response.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun deleteMessage(chatRoomId: String, messageId: String): NetworkResult<Unit> {
        return try {
            val response = chatApi.deleteMessage(chatRoomId, messageId)
            if (response.success) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.message ?: "Mesaj silinemedi.", response.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }
}
