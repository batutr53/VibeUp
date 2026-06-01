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
    ): ApiResponse<Any?>

    @GET("api/chats/{chatRoomId}/pinned-messages")
    suspend fun getPinnedMessages(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<List<ChatMessageDto>>

    @POST("api/chats/{chatRoomId}/members/{memberId}/restrict-sending")
    suspend fun restrictMember(
        @Path("chatRoomId") chatRoomId: String,
        @Path("memberId") memberId: String,
        @Body request: ModerateChatMemberRequestDto
    ): ApiResponse<ChatMemberDto>

    @POST("api/chats/{chatRoomId}/members/{memberId}/allow-sending")
    suspend fun allowMember(
        @Path("chatRoomId") chatRoomId: String,
        @Path("memberId") memberId: String,
        @Body request: ModerateChatMemberRequestDto
    ): ApiResponse<ChatMemberDto>

    @POST("api/chats/{chatRoomId}/members/{memberId}/remove")
    suspend fun removeMember(
        @Path("chatRoomId") chatRoomId: String,
        @Path("memberId") memberId: String,
        @Body request: ModerateChatMemberRequestDto
    ): ApiResponse<ChatMemberDto>

    @POST("api/chats/{chatRoomId}/members/{memberId}/promote-moderator")
    suspend fun promoteModerator(
        @Path("chatRoomId") chatRoomId: String,
        @Path("memberId") memberId: String,
        @Body request: ModerateChatMemberRequestDto
    ): ApiResponse<ChatMemberDto>

    @POST("api/chats/{chatRoomId}/members/{memberId}/demote-moderator")
    suspend fun demoteModerator(
        @Path("chatRoomId") chatRoomId: String,
        @Path("memberId") memberId: String,
        @Body request: ModerateChatMemberRequestDto
    ): ApiResponse<ChatMemberDto>

    @POST("api/chats/{chatRoomId}/reports")
    suspend fun createReport(
        @Path("chatRoomId") chatRoomId: String,
        @Body request: CreateChatReportRequestDto
    ): ApiResponse<ChatModerationReportDto>

    @POST("api/chats/{chatRoomId}/mark-as-read")
    suspend fun markAsRead(
        @Path("chatRoomId") chatRoomId: String,
        @Body request: MarkChatAsReadRequestDto
    ): ApiResponse<Any?>

    @POST("api/chats/{chatRoomId}/mute")
    suspend fun mute(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<Any?>

    @POST("api/chats/{chatRoomId}/unmute")
    suspend fun unmute(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<Any?>

    @POST("api/chats/{chatRoomId}/share-post/{postId}")
    suspend fun sharePost(
        @Path("chatRoomId") chatRoomId: String,
        @Path("postId") postId: String,
        @Body request: ShareToChatRequestDto
    ): ApiResponse<ChatMessageDto>

    @POST("api/chats/{chatRoomId}/share-event/{eventId}")
    suspend fun shareEvent(
        @Path("chatRoomId") chatRoomId: String,
        @Path("eventId") eventId: String,
        @Body request: ShareToChatRequestDto
    ): ApiResponse<ChatMessageDto>

    @DELETE("api/chats/{chatRoomId}/messages/{messageId}")
    suspend fun deleteMessage(
        @Path("chatRoomId") chatRoomId: String,
        @Path("messageId") messageId: String
    ): ApiResponse<Any?>

    @GET("api/chats/{chatRoomId}/voice")
    suspend fun getVoiceStatus(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<ChatVoiceStatusResponseDto>

    @POST("api/chats/{chatRoomId}/voice/start")
    suspend fun startVoiceSession(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<ChatVoiceStatusResponseDto>

    @POST("api/chats/{chatRoomId}/voice/join")
    suspend fun joinVoiceSession(
        @Path("chatRoomId") chatRoomId: String,
        @Query("enableMic") enableMic: Boolean = false
    ): ApiResponse<ChatVoiceJoinResponseDto>

    @POST("api/chats/{chatRoomId}/voice/leave")
    suspend fun leaveVoiceSession(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<ChatVoiceStatusResponseDto>

    @POST("api/chats/{chatRoomId}/voice/end")
    suspend fun endVoiceSession(
        @Path("chatRoomId") chatRoomId: String
    ): ApiResponse<ChatVoiceStatusResponseDto>
}

data class ChatRoomListItemDto(
    val id: String,
    val type: String,
    val title: String,
    val eventId: String? = null,
    val teamId: String? = null,
    val reservationId: String? = null,
    val lastMessageText: String? = null,
    val lastMessageAt: String? = null,
    val unreadCount: Int,
    val isMuted: Boolean,
    val isReadOnly: Boolean,
    val isActive: Boolean
)

data class ChatRoomDetailDto(
    val id: String,
    val type: String,
    val title: String,
    val eventId: String? = null,
    val teamId: String? = null,
    val reservationId: String? = null,
    val isActive: Boolean,
    val isReadOnly: Boolean,
    val canSendMessage: Boolean,
    val canManageRoom: Boolean,
    val currentUserRole: String? = null,
    val members: List<ChatMemberDto>? = null,
    val lastMessageText: String? = null,
    val lastMessageAt: String? = null,
    val unreadCount: Int,
    val currentUserLastReadMessageId: String? = null,
    val pinnedMessage: ChatMessageDto? = null
)

data class ChatMemberDto(
    val id: String,
    val userId: String,
    val fullName: String,
    val avatarUrl: String? = null,
    val role: String,
    val joinedAt: String,
    val leftAt: String? = null,
    val canSendMessage: Boolean,
    val isCurrentUser: Boolean,
    val isActiveMember: Boolean,
    val canBeModeratedByCurrentUser: Boolean
)

data class ChatMessageDto(
    val id: String,
    val chatRoomId: String,
    val senderUserId: String? = null,
    val senderFullName: String? = null,
    val senderAvatarUrl: String? = null,
    val type: String,
    val text: String,
    val attachmentUrl: String? = null,
    val replyToMessageId: String? = null,
    val sharedPostId: String? = null,
    val sharedPostAuthorName: String? = null,
    val sharedPostText: String? = null,
    val sharedPostMediaUrl: String? = null,
    val sharedEventId: String? = null,
    val sharedEventTitle: String? = null,
    val sharedEventLocation: String? = null,
    val sharedEventStartDate: String? = null,
    val sharedStoryId: String? = null,
    val sharedStoryAuthorName: String? = null,
    val sharedStoryText: String? = null,
    val sharedStoryMediaUrl: String? = null,
    val isMine: Boolean,
    val isDeleted: Boolean,
    val isPinned: Boolean = false,
    val isEdited: Boolean,
    val editedAt: String? = null,
    val replyToMessagePreview: String? = null,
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

data class ShareToChatRequestDto(
    val text: String? = null
)

data class ModerateChatMemberRequestDto(
    val reason: String? = null
)

data class CreateChatAnnouncementRequestDto(
    val text: String,
    val pinToTop: Boolean
)

data class CreateChatReportRequestDto(
    val messageId: String? = null,
    val targetUserId: String? = null,
    val reason: String,
    val description: String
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

data class ChatOnlineUsersSignalRPayloadDto(
    val chatRoomId: String,
    val userIds: List<String>
)

data class UserPresenceSignalRPayloadDto(
    val chatRoomId: String,
    val userId: String,
    val isOnline: Boolean
)

data class ChatModerationReportDto(
    val id: String,
    val chatRoomId: String,
    val chatMessageId: String? = null,
    val reportedUserId: String? = null,
    val reportedUserName: String? = null,
    val reason: String,
    val description: String,
    val status: String,
    val createdAt: String
)

data class ChatVoiceStatusResponseDto(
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

data class ChatVoiceJoinResponseDto(
    val token: String,
    val serverUrl: String,
    val liveKitRoomName: String,
    val canPublish: Boolean,
    val status: ChatVoiceStatusResponseDto
)

data class VoiceSessionChangedSignalRPayloadDto(
    val chatRoomId: String,
    val status: ChatVoiceStatusResponseDto
)
