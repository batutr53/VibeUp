package com.example.data.api

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import okhttp3.MultipartBody
import okhttp3.RequestBody

interface ChatApi {
    @GET("api/chats/my")
    suspend fun getMyChats(): ApiResponse<List<ChatRoomListItemDto>>

    @GET("api/chats/{chatRoomId}")
    suspend fun getChatRoomDetail(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<ChatRoomDetailDto>

    @GET("api/chats/{chatRoomId}/messages")
    suspend fun getMessages(
        @Path("chatRoomId") chatRoomId: String,
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int,
        @Query("search") search: String? = null,
        @Query("beforeMessageId") beforeMessageId: String? = null,
        @Query("beforeDate") beforeDate: String? = null
    ): ApiResponse<PagedResponseDto<ChatMessageDto>>

    @POST("api/chats/{chatRoomId}/messages")
    suspend fun sendMessage(
        @Path("chatRoomId") chatRoomId: String,
        @Body request: SendChatMessageRequestDto
    ): ApiResponse<ChatMessageDto>

    @Multipart
    @POST("api/chats/{chatRoomId}/attachments")
    suspend fun sendAttachment(
        @Path("chatRoomId") chatRoomId: String,
        @Part file: MultipartBody.Part,
        @Part("text") text: RequestBody?,
        @Part("replyToMessageId") replyToMessageId: RequestBody?
    ): ApiResponse<ChatMessageDto>

    @POST("api/chats/{chatRoomId}/announcements")
    suspend fun createAnnouncement(
        @Path("chatRoomId") chatRoomId: String,
        @Body request: CreateChatAnnouncementRequestDto
    ): ApiResponse<ChatMessageDto>

    @PUT("api/chats/{chatRoomId}/messages/{messageId}")
    suspend fun updateMessage(
        @Path("chatRoomId") chatRoomId: String,
        @Path("messageId") messageId: String,
        @Body request: UpdateChatMessageRequestDto
    ): ApiResponse<ChatMessageDto>

    @POST("api/chats/{chatRoomId}/pin-message/{messageId}")
    suspend fun pinMessage(
        @Path("chatRoomId") chatRoomId: String,
        @Path("messageId") messageId: String
    ): ApiResponse<ChatMessageDto?>

    @DELETE("api/chats/{chatRoomId}/pin-message")
    suspend fun unpinMessage(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<Unit?>

    @GET("api/chats/{chatRoomId}/pinned-messages")
    suspend fun getPinnedMessages(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<List<ChatMessageDto>>

    @POST("api/chats/{chatRoomId}/mark-as-read")
    suspend fun markAsRead(
        @Path("chatRoomId") chatRoomId: String,
        @Body request: MarkChatAsReadRequestDto
    ): ApiResponse<Unit?>

    @POST("api/chats/{chatRoomId}/mute")
    suspend fun mute(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<Unit?>

    @POST("api/chats/{chatRoomId}/unmute")
    suspend fun unmute(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<Unit?>

    @DELETE("api/chats/{chatRoomId}/messages/{messageId}")
    suspend fun deleteMessage(
        @Path("chatRoomId") chatRoomId: String,
        @Path("messageId") messageId: String
    ): ApiResponse<Unit?>
}

data class ChatRoomListItemDto(
    val id: String,
    val type: String,
    val title: String,
    val eventId: String?,
    val teamId: String?,
    val reservationId: String?,
    val lastMessageText: String?,
    val lastMessageAt: String?,
    val unreadCount: Int,
    val isMuted: Boolean,
    val isReadOnly: Boolean,
    val isActive: Boolean
)

data class ChatRoomDetailDto(
    val id: String,
    val type: String,
    val title: String,
    val eventId: String?,
    val teamId: String?,
    val reservationId: String?,
    val isActive: Boolean,
    val isReadOnly: Boolean,
    val canSendMessage: Boolean,
    val canManageRoom: Boolean,
    val currentUserRole: String?,
    val members: List<ChatMemberDto>?,
    val lastMessageText: String?,
    val lastMessageAt: String?,
    val unreadCount: Int,
    val currentUserLastReadMessageId: String?,
    val pinnedMessage: ChatMessageDto?
)

data class ChatMemberDto(
    val id: String,
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val role: String,
    val joinedAt: String,
    val leftAt: String?,
    val canSendMessage: Boolean
)

data class ChatMessageDto(
    val id: String,
    val chatRoomId: String,
    val senderUserId: String?,
    val senderFullName: String?,
    val senderAvatarUrl: String?,
    val type: String,
    val text: String,
    val attachmentUrl: String?,
    val replyToMessageId: String?,
    val isMine: Boolean,
    val isDeleted: Boolean,
    val isPinned: Boolean = false,
    val isEdited: Boolean,
    val editedAt: String?,
    val replyToMessagePreview: String?,
    val readByCount: Int,
    val isSeenByOthers: Boolean,
    val readByUserNames: List<String>? = null,
    val createdAt: String
)

data class SendChatMessageRequestDto(
    val text: String,
    val replyToMessageId: String? = null
)

data class UpdateChatMessageRequestDto(
    val text: String
)

data class CreateChatAnnouncementRequestDto(
    val text: String,
    val pinToTop: Boolean
)

data class MarkChatAsReadRequestDto(
    val lastReadMessageId: String
)

data class ChatSignalRMessagePayloadDto(
    val chatRoomId: String,
    val message: ChatMessageDto
)

data class MessageDeletedSignalRPayloadDto(
    val chatRoomId: String,
    val messageId: String,
    val deletedAt: String
)

data class ChatReadSignalRPayloadDto(
    val chatRoomId: String,
    val userId: String,
    val lastReadMessageId: String
)

data class PinnedMessageChangedSignalRPayloadDto(
    val chatRoomId: String,
    val pinnedMessage: ChatMessageDto?
)

data class UserTypingSignalRPayloadDto(
    val chatRoomId: String,
    val userId: String,
    val fullName: String
)
