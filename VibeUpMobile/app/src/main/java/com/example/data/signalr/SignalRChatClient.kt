package com.example.data.signalr

import android.util.Log
import com.example.data.api.ApiConfig
import com.example.data.api.ChatSignalRMessagePayloadDto
import com.example.data.api.ChatReadSignalRPayloadDto
import com.example.data.api.ChatOnlineUsersSignalRPayloadDto
import com.example.data.api.MessageDeletedSignalRPayloadDto
import com.example.data.api.PinnedMessageChangedSignalRPayloadDto
import com.example.data.api.UserTypingSignalRPayloadDto
import com.example.data.api.UserPresenceSignalRPayloadDto
import com.example.data.api.VoiceSessionChangedSignalRPayloadDto
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatVoiceStatus
import com.example.data.mapper.toDomain
import com.microsoft.signalr.HubConnection
import com.microsoft.signalr.HubConnectionBuilder
import com.microsoft.signalr.HubConnectionState
import com.microsoft.signalr.TransportEnum
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

data class MessageDeletedEvent(val chatRoomId: String, val messageId: String)
data class TypingEvent(val chatRoomId: String, val userId: String, val fullName: String, val isTyping: Boolean)
data class PinnedMessageChangedEvent(val chatRoomId: String, val message: ChatMessage?)
data class ChatReadEvent(val chatRoomId: String, val userId: String, val lastReadMessageId: String)
data class VoiceSessionChangedEvent(val chatRoomId: String, val status: ChatVoiceStatus)
data class OnlineUsersEvent(val chatRoomId: String, val userIds: Set<String>)
data class PresenceEvent(val chatRoomId: String, val userId: String, val isOnline: Boolean)

class SignalRChatClient(
    private val hubUrl: String = ApiConfig.CHAT_HUB_URL
) {
    private var hubConnection: HubConnection? = null
    private var currentUserId: String = ""
    private var activeRoomId: String? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _messages = MutableSharedFlow<ChatMessage>(extraBufferCapacity = 100)
    private val _updatedMessages = MutableSharedFlow<ChatMessage>(extraBufferCapacity = 100)
    private val _messageDeleted = MutableSharedFlow<MessageDeletedEvent>(extraBufferCapacity = 10)
    private val _chatRead = MutableSharedFlow<ChatReadEvent>(extraBufferCapacity = 10)
    private val _typingEvents = MutableSharedFlow<TypingEvent>(extraBufferCapacity = 20)
    private val _pinnedMessageChanged = MutableSharedFlow<PinnedMessageChangedEvent>(extraBufferCapacity = 10)
    private val _voiceSessionChanged = MutableSharedFlow<VoiceSessionChangedEvent>(extraBufferCapacity = 10)
    private val _onlineUsers = MutableSharedFlow<OnlineUsersEvent>(extraBufferCapacity = 10)
    private val _presenceEvents = MutableSharedFlow<PresenceEvent>(extraBufferCapacity = 20)

    fun observeMessages(): Flow<ChatMessage> = _messages.asSharedFlow()
    fun observeUpdatedMessages(): Flow<ChatMessage> = _updatedMessages.asSharedFlow()
    fun observeMessageDeleted(): Flow<MessageDeletedEvent> = _messageDeleted.asSharedFlow()
    fun observeChatRead(): Flow<ChatReadEvent> = _chatRead.asSharedFlow()
    fun observeTyping(): Flow<TypingEvent> = _typingEvents.asSharedFlow()
    fun observePinnedMessageChanged(): Flow<PinnedMessageChangedEvent> = _pinnedMessageChanged.asSharedFlow()
    fun observeVoiceSessionChanged(): Flow<VoiceSessionChangedEvent> = _voiceSessionChanged.asSharedFlow()
    fun observeOnlineUsers(): Flow<OnlineUsersEvent> = _onlineUsers.asSharedFlow()
    fun observePresence(): Flow<PresenceEvent> = _presenceEvents.asSharedFlow()

    fun connect(accessToken: String, userId: String, chatRoomId: String) {
        val existingConnection = hubConnection
        if (existingConnection != null &&
            currentUserId == userId &&
            existingConnection.getConnectionState() == HubConnectionState.CONNECTED
        ) {
            if (activeRoomId != chatRoomId) {
                activeRoomId?.let { leaveRoomInternal(it, existingConnection) }
                joinRoomInternal(chatRoomId, existingConnection)
                activeRoomId = chatRoomId
            }
            return
        }

        disconnect()
        currentUserId = userId
        activeRoomId = chatRoomId

        try {
            hubConnection = HubConnectionBuilder.create(hubUrl)
                .withTransport(TransportEnum.WEBSOCKETS)
                .shouldSkipNegotiate(true)
                .withAccessTokenProvider(Single.just(accessToken))
                .withKeepAliveInterval(15_000)
                .withServerTimeout(30_000)
                .build()

            // Setup listeners
            hubConnection?.on("ReceiveMessage", { payload ->
                scope.launch {
                    try {
                        _messages.emit(payload.toDomain(currentUserId))
                    } catch (e: Exception) {
                        Log.e("SignalRChatClient", "Error emitting message", e)
                    }
                }
            }, ChatSignalRMessagePayloadDto::class.java)

            hubConnection?.on("MessageUpdated", { payload ->
                scope.launch {
                    try {
                        _updatedMessages.emit(payload.toDomain(currentUserId))
                    } catch (e: Exception) {
                        Log.e("SignalRChatClient", "Error emitting updated message", e)
                    }
                }
            }, ChatSignalRMessagePayloadDto::class.java)

            hubConnection?.on("MessageDeleted", { payload ->
                scope.launch {
                    _messageDeleted.emit(MessageDeletedEvent(payload.chatRoomId, payload.messageId))
                }
            }, MessageDeletedSignalRPayloadDto::class.java)

            hubConnection?.on("ChatRead", { payload ->
                scope.launch {
                    _chatRead.emit(
                        ChatReadEvent(
                            chatRoomId = payload.chatRoomId,
                            userId = payload.userId,
                            lastReadMessageId = payload.lastReadMessageId
                        )
                    )
                }
            }, ChatReadSignalRPayloadDto::class.java)

            hubConnection?.on("PinnedMessageChanged", { payload ->
                scope.launch {
                    _pinnedMessageChanged.emit(
                        PinnedMessageChangedEvent(
                            chatRoomId = payload.chatRoomId,
                            message = payload.pinnedMessage?.toDomain(currentUserId)
                        )
                    )
                }
            }, PinnedMessageChangedSignalRPayloadDto::class.java)

            hubConnection?.on("VoiceSessionChanged", { payload ->
                scope.launch {
                    _voiceSessionChanged.emit(
                        VoiceSessionChangedEvent(
                            chatRoomId = payload.chatRoomId,
                            status = payload.status.toDomain()
                        )
                    )
                }
            }, VoiceSessionChangedSignalRPayloadDto::class.java)

            hubConnection?.on("UserTyping", { payload ->
                scope.launch {
                    _typingEvents.emit(TypingEvent(payload.chatRoomId, payload.userId, payload.fullName, isTyping = true))
                }
            }, UserTypingSignalRPayloadDto::class.java)

            hubConnection?.on("UserStoppedTyping", { payload ->
                scope.launch {
                    _typingEvents.emit(TypingEvent(payload.chatRoomId, payload.userId, payload.fullName, isTyping = false))
                }
            }, UserTypingSignalRPayloadDto::class.java)

            hubConnection?.on("OnlineUsers", { payload ->
                scope.launch {
                    _onlineUsers.emit(OnlineUsersEvent(payload.chatRoomId, payload.userIds.toSet()))
                }
            }, ChatOnlineUsersSignalRPayloadDto::class.java)

            hubConnection?.on("UserPresenceChanged", { payload ->
                scope.launch {
                    _presenceEvents.emit(PresenceEvent(payload.chatRoomId, payload.userId, payload.isOnline))
                }
            }, UserPresenceSignalRPayloadDto::class.java)

            hubConnection?.onClosed { error ->
                if (error != null) {
                    Log.e("SignalRChatClient", "SignalR closed with error", error)
                } else {
                    Log.d("SignalRChatClient", "SignalR closed gracefully.")
                }
                activeRoomId = null
            }

            hubConnection?.start()?.subscribe({
                Log.d("SignalRChatClient", "SignalR Chat Hub Connected successfully.")
                activeRoomId?.let { joinRoomInternal(it, hubConnection) }
            }, { error ->
                Log.e("SignalRChatClient", "SignalR Connection failed", error)
            })

        } catch (e: Exception) {
            Log.e("SignalRChatClient", "SignalR build connection exception", e)
        }
    }

    fun disconnect() {
        try {
            hubConnection?.stop()
        } catch (e: Exception) {
            Log.e("SignalRChatClient", "SignalR disconnect exception", e)
        } finally {
            hubConnection = null
            currentUserId = ""
            activeRoomId = null
        }
    }

    fun joinRoom(chatRoomId: String) {
        val conn = hubConnection ?: return
        if (conn.getConnectionState() != HubConnectionState.CONNECTED) {
            activeRoomId = chatRoomId
            Log.d("SignalRChatClient", "JoinRoom postponed until connection is ready for room=$chatRoomId")
            return
        }

        activeRoomId = chatRoomId
        joinRoomInternal(chatRoomId, conn)
    }

    fun leaveRoom(chatRoomId: String) {
        val conn = hubConnection ?: return
        leaveRoomInternal(chatRoomId, conn)
        if (activeRoomId == chatRoomId) {
            activeRoomId = null
        }
    }

    private fun joinRoomInternal(chatRoomId: String, connection: HubConnection?) {
        val conn = connection ?: return
        try {
            conn.send("JoinRoom", chatRoomId)
            Log.d("SignalRChatClient", "Joined room $chatRoomId")
        } catch (e: Exception) {
            Log.e("SignalRChatClient", "JoinRoom send error", e)
        }
    }

    private fun leaveRoomInternal(chatRoomId: String, connection: HubConnection?) {
        val conn = connection ?: return
        try {
            conn.send("LeaveRoom", chatRoomId)
            Log.d("SignalRChatClient", "Left room $chatRoomId")
        } catch (e: Exception) {
            Log.e("SignalRChatClient", "LeaveRoom send error", e)
        }
    }

    fun sendTyping(chatRoomId: String) {
        val conn = hubConnection ?: return
        try {
            conn.send("SendTyping", chatRoomId)
        } catch (e: Exception) {
            Log.e("SignalRChatClient", "SendTyping send error", e)
        }
    }

    fun stopTyping(chatRoomId: String) {
        val conn = hubConnection ?: return
        try {
            conn.send("StopTyping", chatRoomId)
        } catch (e: Exception) {
            Log.e("SignalRChatClient", "StopTyping send error", e)
        }
    }
}
