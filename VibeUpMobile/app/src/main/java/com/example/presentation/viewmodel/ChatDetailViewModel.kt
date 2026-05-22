package com.example.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.di.AppContainer
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatRoomDetail
import com.example.domain.repository.ChatRepository
import com.example.domain.repository.NetworkResult
import com.example.data.signalr.SignalRChatClient
import com.example.data.preference.SessionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class ChatDetailViewModel(
    private val chatRepository: ChatRepository,
    private val signalRChatClient: SignalRChatClient,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _chatRoom = MutableStateFlow<ChatRoomDetail?>(null)
    val chatRoom: StateFlow<ChatRoomDetail?> = _chatRoom.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _messageText = MutableStateFlow("")
    val messageText: StateFlow<String> = _messageText.asStateFlow()

    private val _messageTextError = MutableStateFlow<String?>(null)
    val messageTextError: StateFlow<String?> = _messageTextError.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _canSendMessage = MutableStateFlow(true)
    val canSendMessage: StateFlow<Boolean> = _canSendMessage.asStateFlow()

    private val _isReadOnly = MutableStateFlow(false)
    val isReadOnly: StateFlow<Boolean> = _isReadOnly.asStateFlow()

    private val _typingUsers = MutableStateFlow<List<String>>(emptyList())
    val typingUsers: StateFlow<List<String>> = _typingUsers.asStateFlow()

    private val _hasMoreMessages = MutableStateFlow(false)
    val hasMoreMessages: StateFlow<Boolean> = _hasMoreMessages.asStateFlow()

    private var currentPage = 1
    private val pageSize = 30
    private var activeRoomId: String? = null

    // SignalR subscription jobs
    private var messagesJob: Job? = null
    private var deletedJob: Job? = null
    private var typingJob: Job? = null

    // Typing emission throttle job
    private var typingThrottleJob: Job? = null
    private var isUserCurrentlyTyping = false

    fun initRoom(chatRoomId: String) {
        activeRoomId = chatRoomId
        loadChatRoom(chatRoomId)
        loadMessages(chatRoomId, reset = true)
        connectSignalR(chatRoomId)
    }

    fun loadChatRoom(chatRoomId: String) {
        viewModelScope.launch {
            when (val result = chatRepository.getChatRoomDetail(chatRoomId)) {
                is NetworkResult.Success -> {
                    val detail = result.data
                    _chatRoom.value = detail
                    _isReadOnly.value = detail.isReadOnly
                    _canSendMessage.value = detail.canSendMessage && !detail.isReadOnly
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Sohbet detayları alınamadı."
                }
                NetworkResult.Loading -> {}
            }
        }
    }

    fun loadMessages(chatRoomId: String, reset: Boolean = false) {
        if (reset) {
            currentPage = 1
            _isLoading.value = true
        }

        viewModelScope.launch {
            when (val result = chatRepository.getMessages(chatRoomId, currentPage, pageSize)) {
                is NetworkResult.Success -> {
                    val paged = result.data
                    if (reset) {
                        _messages.value = paged.items
                    } else {
                        _messages.value = paged.items + _messages.value
                    }
                    _hasMoreMessages.value = paged.hasNextPage
                    _isLoading.value = false

                    // Success mark view as read
                    if (paged.items.isNotEmpty()) {
                        markAsRead(chatRoomId, paged.items.last().id)
                    }
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Mesaj geçmişi yüklenemedi."
                    _isLoading.value = false
                }
                NetworkResult.Loading -> {}
            }
        }
    }

    fun loadMoreMessages() {
        val roomId = activeRoomId ?: return
        if (_isLoading.value || !_hasMoreMessages.value) return

        currentPage++
        loadMessages(roomId)
    }

    fun onMessageTextChanged(value: String) {
        if (value.length > 1000) return // Strict hard cap
        _messageText.value = value
        
        // Character counter and validation cleanup on change
        _messageTextError.value = null

        // SignalR user typing broadcast
        triggerTypingEvent()
    }

    private fun triggerTypingEvent() {
        val roomId = activeRoomId ?: return
        if (!isUserCurrentlyTyping && _messageText.value.isNotBlank()) {
            isUserCurrentlyTyping = true
            viewModelScope.launch {
                signalRChatClient.sendTyping(roomId)
            }
        }

        // Cancel existing delay reset typing
        typingThrottleJob?.cancel()
        typingThrottleJob = viewModelScope.launch {
            delay(3000)
            stopTyping()
        }
    }

    private fun stopTyping() {
        val roomId = activeRoomId ?: return
        if (isUserCurrentlyTyping) {
            isUserCurrentlyTyping = false
            viewModelScope.launch {
                signalRChatClient.stopTyping(roomId)
            }
        }
    }

    fun sendMessage() {
        val roomId = activeRoomId ?: return
        val textToSend = _messageText.value.trim()

        // Validations
        if (textToSend.isEmpty()) {
            _messageTextError.value = "Mesaj boş olamaz."
            return
        }
        if (textToSend.length > 1000) {
            _messageTextError.value = "Mesaj en fazla 1000 karakter olabilir."
            return
        }

        _isSending.value = true
        _messageTextError.value = null

        viewModelScope.launch {
            stopTyping()
            when (val result = chatRepository.sendMessage(roomId, textToSend, null)) {
                is NetworkResult.Success -> {
                    // Update main dynamic stream
                    onNewSignalRMessage(result.data)
                    _messageText.value = "" // Clear Input
                    _isSending.value = false
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Mesaj gönderilemedi."
                    _isSending.value = false
                }
                NetworkResult.Loading -> {}
            }
        }
    }

    fun deleteMessage(messageId: String) {
        val roomId = activeRoomId ?: return
        viewModelScope.launch {
            when (chatRepository.deleteMessage(roomId, messageId)) {
                is NetworkResult.Success -> {
                    // Locally set message as deleted
                    _messages.value = _messages.value.map {
                        if (it.id == messageId) it.copy(isDeleted = true, text = "Bu mesaj silindi.") else it
                    }
                }
                else -> {}
            }
        }
    }

    private fun markAsRead(chatRoomId: String, lastReadMessageId: String) {
        viewModelScope.launch {
            chatRepository.markAsRead(chatRoomId, lastReadMessageId)
        }
    }

    // SignalR Connect
    private fun connectSignalR(chatRoomId: String) {
        viewModelScope.launch {
            val token = sessionManager.getAccessToken() ?: ""
            val userId = sessionManager.userFlow.firstOrNull()?.id.orEmpty()
            signalRChatClient.connect(token, userId)
            signalRChatClient.joinRoom(chatRoomId)

            // Setup bindings
            observeLiveStreams(chatRoomId)
        }
    }

    private fun observeLiveStreams(chatRoomId: String) {
        // Cancel existing listeners
        messagesJob?.cancel()
        deletedJob?.cancel()
        typingJob?.cancel()

        // 1. Live Messages
        messagesJob = viewModelScope.launch {
            signalRChatClient.observeMessages().collect { liveMsg ->
                if (liveMsg.chatRoomId == chatRoomId) {
                    onNewSignalRMessage(liveMsg)
                    markAsRead(chatRoomId, liveMsg.id)
                }
            }
        }

        // 2. Message Deleted Events
        deletedJob = viewModelScope.launch {
            signalRChatClient.observeMessageDeleted().collect { deleteEvt ->
                if (deleteEvt.chatRoomId == chatRoomId) {
                    _messages.value = _messages.value.map {
                        if (it.id == deleteEvt.messageId) it.copy(isDeleted = true, text = "Bu mesaj silindi.") else it
                    }
                }
            }
        }

        // 3. User Typing Events
        typingJob = viewModelScope.launch {
            signalRChatClient.observeTyping().collect { typingEvt ->
                if (typingEvt.chatRoomId == chatRoomId) {
                    val currentList = _typingUsers.value.toMutableList()
                    if (typingEvt.isTyping) {
                        if (!currentList.contains(typingEvt.fullName)) {
                            currentList.add(typingEvt.fullName)
                        }
                    } else {
                        currentList.remove(typingEvt.fullName)
                    }
                    _typingUsers.value = currentList
                }
            }
        }
    }

    fun onNewSignalRMessage(message: ChatMessage) {
        // Prevent duplicate append
        if (_messages.value.none { it.id == message.id }) {
            _messages.value = _messages.value + message
        }
    }

    fun disconnectSignalR() {
        val roomId = activeRoomId
        if (roomId != null) {
            signalRChatClient.leaveRoom(roomId)
        }
        signalRChatClient.disconnect()

        // Clear scopes
        messagesJob?.cancel()
        deletedJob?.cancel()
        typingJob?.cancel()
        typingThrottleJob?.cancel()
    }

    override fun onCleared() {
        disconnectSignalR()
        super.onCleared()
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ChatDetailViewModel(
                        chatRepository = container.chatRepository,
                        signalRChatClient = container.signalRChatClient,
                        sessionManager = container.sessionManager
                    ) as T
                }
            }
    }
}
