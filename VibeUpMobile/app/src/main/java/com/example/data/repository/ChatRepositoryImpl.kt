package com.example.data.repository

import com.example.data.api.*
import com.example.data.mapper.*
import com.example.data.preference.SessionManager
import com.example.domain.model.*
import com.example.domain.repository.ChatRepository
import com.example.domain.repository.NetworkResult
import com.example.domain.repository.PagedResult
import kotlinx.coroutines.flow.firstOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID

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
        pageSize: Int,
        search: String?
    ): NetworkResult<PagedResult<ChatMessage>> {
        return try {
            val apiResponse = chatApi.getMessages(
                chatRoomId = chatRoomId,
                page = page,
                pageSize = pageSize,
                search = search?.takeIf { it.isNotBlank() }
            )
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

    override suspend fun sendImageMessage(
        chatRoomId: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        text: String?,
        replyToMessageId: String?
    ): NetworkResult<ChatMessage> {
        return try {
            val myId = getCurrentUserId()
            val tempFile = File.createTempFile("chat-upload-${UUID.randomUUID()}", fileName.substringAfterLast('.', "jpg").let { ".$it" })
            try {
                tempFile.writeBytes(bytes)
                val fileBody = tempFile.asRequestBody(mimeType.toMediaTypeOrNull())
                val filePart = MultipartBody.Part.createFormData("file", fileName, fileBody)
                val textPart = text?.takeIf { it.isNotBlank() }?.toRequestBody("text/plain".toMediaTypeOrNull())
                val replyPart = replyToMessageId?.toRequestBody("text/plain".toMediaTypeOrNull())

                val apiResponse = chatApi.sendAttachment(chatRoomId, filePart, textPart, replyPart)
                if (apiResponse.success && apiResponse.data != null) {
                    NetworkResult.Success(apiResponse.data.toDomain(myId))
                } else {
                    NetworkResult.Error(apiResponse.message ?: "Görsel gönderilemedi.", apiResponse.errors ?: emptyList())
                }
            } finally {
                tempFile.delete()
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun createAnnouncement(chatRoomId: String, text: String, pinToTop: Boolean): NetworkResult<ChatMessage> {
        return try {
            val myId = getCurrentUserId()
            val apiResponse = chatApi.createAnnouncement(chatRoomId, CreateChatAnnouncementRequestDto(text, pinToTop))
            if (apiResponse.success && apiResponse.data != null) {
                NetworkResult.Success(apiResponse.data.toDomain(myId))
            } else {
                NetworkResult.Error(apiResponse.message ?: "Duyuru gönderilemedi.", apiResponse.errors ?: emptyList())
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

    override suspend fun pinMessage(chatRoomId: String, messageId: String): NetworkResult<ChatMessage?> {
        return try {
            val myId = getCurrentUserId()
            val response = chatApi.pinMessage(chatRoomId, messageId)
            if (response.success) {
                NetworkResult.Success(response.data?.toDomain(myId))
            } else {
                NetworkResult.Error(response.message ?: "Mesaj sabitlenemedi.", response.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun unpinMessage(chatRoomId: String): NetworkResult<Unit> {
        return try {
            val response = chatApi.unpinMessage(chatRoomId)
            if (response.success) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.message ?: "Sabit mesaj kaldırılamadı.", response.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun getPinnedMessages(chatRoomId: String): NetworkResult<List<ChatMessage>> {
        return try {
            val myId = getCurrentUserId()
            val response = chatApi.getPinnedMessages(chatRoomId)
            if (response.success && response.data != null) {
                NetworkResult.Success(response.data.map { it.toDomain(myId) })
            } else {
                NetworkResult.Error(response.message ?: "Sabitlenen mesajlar alınamadı.", response.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun restrictMember(chatRoomId: String, memberId: String, reason: String?): NetworkResult<ChatMember> {
        return moderateMember { chatApi.restrictMember(chatRoomId, memberId, ModerateChatMemberRequestDto(reason)) }
    }

    override suspend fun allowMember(chatRoomId: String, memberId: String, reason: String?): NetworkResult<ChatMember> {
        return moderateMember { chatApi.allowMember(chatRoomId, memberId, ModerateChatMemberRequestDto(reason)) }
    }

    override suspend fun removeMember(chatRoomId: String, memberId: String, reason: String?): NetworkResult<ChatMember> {
        return moderateMember { chatApi.removeMember(chatRoomId, memberId, ModerateChatMemberRequestDto(reason)) }
    }

    override suspend fun promoteModerator(chatRoomId: String, memberId: String, reason: String?): NetworkResult<ChatMember> {
        return moderateMember { chatApi.promoteModerator(chatRoomId, memberId, ModerateChatMemberRequestDto(reason)) }
    }

    override suspend fun demoteModerator(chatRoomId: String, memberId: String, reason: String?): NetworkResult<ChatMember> {
        return moderateMember { chatApi.demoteModerator(chatRoomId, memberId, ModerateChatMemberRequestDto(reason)) }
    }

    override suspend fun createReport(
        chatRoomId: String,
        messageId: String?,
        targetUserId: String?,
        reason: String,
        description: String
    ): NetworkResult<ChatModerationReport> {
        return try {
            val response = chatApi.createReport(
                chatRoomId,
                CreateChatReportRequestDto(
                    messageId = messageId,
                    targetUserId = targetUserId,
                    reason = reason,
                    description = description
                )
            )
            if (response.success && response.data != null) {
                NetworkResult.Success(response.data.toDomain())
            } else {
                NetworkResult.Error(response.message ?: "Rapor gönderilemedi.", response.errors ?: emptyList())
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
                NetworkResult.Error(response.message ?: "Okundu bilgisi güncellenemedi.", response.errors ?: emptyList())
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

    override suspend fun sharePost(chatRoomId: String, postId: String, text: String?): NetworkResult<ChatMessage> {
        return shareContent(defaultError = "Gönderi paylaşılamadı.") {
            chatApi.sharePost(chatRoomId, postId, ShareToChatRequestDto(text?.takeIf { it.isNotBlank() }))
        }
    }

    override suspend fun shareEvent(chatRoomId: String, eventId: String, text: String?): NetworkResult<ChatMessage> {
        return shareContent(defaultError = "Etkinlik paylaşılamadı.") {
            chatApi.shareEvent(chatRoomId, eventId, ShareToChatRequestDto(text?.takeIf { it.isNotBlank() }))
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

    override suspend fun getVoiceStatus(chatRoomId: String): NetworkResult<ChatVoiceStatus> {
        return voiceCall(defaultError = "Sesli sohbet durumu alınamadı.") {
            chatApi.getVoiceStatus(chatRoomId)
        }
    }

    override suspend fun startVoiceSession(chatRoomId: String): NetworkResult<ChatVoiceStatus> {
        return voiceCall(defaultError = "Sesli sohbet başlatılamadı.") {
            chatApi.startVoiceSession(chatRoomId)
        }
    }

    override suspend fun joinVoiceSession(chatRoomId: String, enableMic: Boolean): NetworkResult<ChatVoiceJoinResult> {
        return try {
            val response = chatApi.joinVoiceSession(chatRoomId, enableMic)
            if (response.success && response.data != null) {
                NetworkResult.Success(response.data.toDomain())
            } else {
                NetworkResult.Error(response.message ?: "Sesli sohbete katılınamadı.", response.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    override suspend fun leaveVoiceSession(chatRoomId: String): NetworkResult<ChatVoiceStatus> {
        return voiceCall(defaultError = "Sesli sohbetten ayrılınamadı.") {
            chatApi.leaveVoiceSession(chatRoomId)
        }
    }

    override suspend fun endVoiceSession(chatRoomId: String): NetworkResult<ChatVoiceStatus> {
        return voiceCall(defaultError = "Sesli sohbet sonlandırılamadı.") {
            chatApi.endVoiceSession(chatRoomId)
        }
    }

    private suspend fun voiceCall(
        defaultError: String,
        call: suspend () -> ApiResponse<ChatVoiceStatusResponseDto>
    ): NetworkResult<ChatVoiceStatus> {
        return try {
            val response = call()
            if (response.success && response.data != null) {
                NetworkResult.Success(response.data.toDomain())
            } else {
                NetworkResult.Error(response.message ?: defaultError, response.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    private suspend fun shareContent(defaultError: String, call: suspend () -> ApiResponse<ChatMessageDto>): NetworkResult<ChatMessage> {
        return try {
            val myId = getCurrentUserId()
            val response = call()
            if (response.success && response.data != null) {
                NetworkResult.Success(response.data.toDomain(myId))
            } else {
                NetworkResult.Error(response.message ?: defaultError, response.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }

    private suspend fun moderateMember(call: suspend () -> ApiResponse<ChatMemberDto>): NetworkResult<ChatMember> {
        return try {
            val response = call()
            if (response.success && response.data != null) {
                NetworkResult.Success(response.data.toDomain())
            } else {
                NetworkResult.Error(response.message ?: "Üye moderasyon işlemi başarısız oldu.", response.errors ?: emptyList())
            }
        } catch (e: Exception) {
            NetworkResult.Error(ApiCallHandler.parseException(e))
        }
    }
}
