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

    private val _editingMessage = MutableStateFlow<ChatMessage?>(null)
    val editingMessage: StateFlow<ChatMessage?> = _editingMessage.asStateFlow()

    private val _replyingToMessage = MutableStateFlow<ChatMessage?>(null)
    val replyingToMessage: StateFlow<ChatMessage?> = _replyingToMessage.asStateFlow()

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

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _pinnedMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val pinnedMessages: StateFlow<List<ChatMessage>> = _pinnedMessages.asStateFlow()

    private val _hasMoreMessages = MutableStateFlow(false)
    val hasMoreMessages: StateFlow<Boolean> = _hasMoreMessages.asStateFlow()

    private var currentPage = 1
    private val pageSize = 30
    private var activeRoomId: String? = null
    private var searchJob: Job? = null

    // SignalR subscription jobs
    private var messagesJob: Job? = null
    private var updatedMessagesJob: Job? = null
    private var deletedJob: Job? = null
    private var typingJob: Job? = null
    private var readJob: Job? = null
    private var pinnedJob: Job? = null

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
            when (val result = chatRepository.getMessages(chatRoomId, currentPage, pageSize, _searchQuery.value)) {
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
                    if (paged.items.isNotEmpty() && _searchQuery.value.isBlank()) {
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

    fun loadPinnedMessages() {
        val roomId = activeRoomId ?: return
        viewModelScope.launch {
            when (val result = chatRepository.getPinnedMessages(roomId)) {
                is NetworkResult.Success -> {
                    _pinnedMessages.value = result.data
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Sabitlenen mesajlar yüklenemedi."
                }
                NetworkResult.Loading -> {}
            }
        }
    }

    fun onSearchQueryChanged(value: String) {
        _searchQuery.value = value
        val roomId = activeRoomId ?: return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(250)
            loadMessages(roomId, reset = true)
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        activeRoomId?.let { loadMessages(it, reset = true) }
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
            val replyToMessageId = _replyingToMessage.value?.id
            when (val result = if (_editingMessage.value != null) {
                chatRepository.updateMessage(roomId, _editingMessage.value!!.id, textToSend)
            } else {
                chatRepository.sendMessage(roomId, textToSend, replyToMessageId)
            }) {
                is NetworkResult.Success -> {
                    if (_editingMessage.value != null) {
                        onUpdatedSignalRMessage(result.data)
                    } else {
                        onNewSignalRMessage(result.data)
                    }
                    _messageText.value = ""
                    _editingMessage.value = null
                    _replyingToMessage.value = null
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

    fun sendImageMessage(
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ) {
        val roomId = activeRoomId ?: return
        _isSending.value = true
        _messageTextError.value = null

        viewModelScope.launch {
            stopTyping()
            val replyToMessageId = _replyingToMessage.value?.id
            when (val result = chatRepository.sendImageMessage(
                chatRoomId = roomId,
                bytes = bytes,
                fileName = fileName,
                mimeType = mimeType,
                text = _messageText.value.trim().ifBlank { null },
                replyToMessageId = replyToMessageId
            )) {
                is NetworkResult.Success -> {
                    onNewSignalRMessage(result.data)
                    _messageText.value = ""
                    _replyingToMessage.value = null
                    _editingMessage.value = null
                    _isSending.value = false
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Görsel gönderilemedi."
                    _isSending.value = false
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun createAnnouncement(text: String, pinToTop: Boolean) {
        val roomId = activeRoomId ?: return
        if (text.isBlank()) {
            _errorMessage.value = "Duyuru boş olamaz."
            return
        }

        _isSending.value = true
        viewModelScope.launch {
            when (val result = chatRepository.createAnnouncement(roomId, text.trim(), pinToTop)) {
                is NetworkResult.Success -> {
                    onNewSignalRMessage(result.data)
                    _isSending.value = false
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Duyuru gönderilemedi."
                    _isSending.value = false
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun pinMessage(messageId: String) {
        val roomId = activeRoomId ?: return
        viewModelScope.launch {
            when (val result = chatRepository.pinMessage(roomId, messageId)) {
                is NetworkResult.Success -> {
                    _chatRoom.value = _chatRoom.value?.copy(pinnedMessage = result.data)
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Mesaj sabitlenemedi."
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun unpinMessage() {
        val roomId = activeRoomId ?: return
        viewModelScope.launch {
            when (val result = chatRepository.unpinMessage(roomId)) {
                is NetworkResult.Success -> {
                    _chatRoom.value = _chatRoom.value?.copy(pinnedMessage = null)
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Sabit mesaj kaldırılamadı."
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun startEditing(message: ChatMessage) {
        if (!message.isMine || message.isDeleted || message.type.lowercase() != "text") {
            return
        }
        _replyingToMessage.value = null
        _editingMessage.value = message
        _messageText.value = message.text
        _messageTextError.value = null
    }

    fun cancelEditing() {
        _editingMessage.value = null
        _messageText.value = ""
        _messageTextError.value = null
    }

    fun startReplying(message: ChatMessage) {
        if (message.isDeleted) return
        _editingMessage.value = null
        _replyingToMessage.value = message
    }

    fun cancelReplying() {
        _replyingToMessage.value = null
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
            when (chatRepository.markAsRead(chatRoomId, lastReadMessageId)) {
                is NetworkResult.Success -> {
                    _chatRoom.value = _chatRoom.value?.copy(
                        unreadCount = 0,
                        currentUserLastReadMessageId = lastReadMessageId
                    )
                }
                else -> Unit
            }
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
        updatedMessagesJob?.cancel()
        deletedJob?.cancel()
        typingJob?.cancel()
        readJob?.cancel()
        pinnedJob?.cancel()

        // 1. Live Messages
        messagesJob = viewModelScope.launch {
            signalRChatClient.observeMessages().collect { liveMsg ->
                if (liveMsg.chatRoomId == chatRoomId) {
                    onNewSignalRMessage(liveMsg)
                    markAsRead(chatRoomId, liveMsg.id)
                }
            }
        }

        updatedMessagesJob = viewModelScope.launch {
            signalRChatClient.observeUpdatedMessages().collect { updatedMsg ->
                if (updatedMsg.chatRoomId == chatRoomId) {
                    onUpdatedSignalRMessage(updatedMsg)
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

        readJob = viewModelScope.launch {
            signalRChatClient.observeChatRead().collect { event ->
                if (event.chatRoomId == chatRoomId) {
                    val lastReadIndex = _messages.value.indexOfFirst { it.id == event.lastReadMessageId }
                    if (lastReadIndex >= 0) {
                        _messages.value = _messages.value.mapIndexed { index, message ->
                            if (message.isMine && !message.isDeleted && index <= lastReadIndex) {
                                message.copy(
                                    isSeenByOthers = true,
                                    readByCount = if (message.readByCount == 0) 1 else message.readByCount
                                )
                            } else {
                                message
                            }
                        }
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

        pinnedJob = viewModelScope.launch {
            signalRChatClient.observePinnedMessageChanged().collect { event ->
                if (event.chatRoomId == chatRoomId) {
                    _chatRoom.value = _chatRoom.value?.copy(pinnedMessage = event.message)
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

    fun onUpdatedSignalRMessage(message: ChatMessage) {
        _messages.value = _messages.value.map { existing ->
            if (existing.id == message.id) message else existing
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
        updatedMessagesJob?.cancel()
        deletedJob?.cancel()
        typingJob?.cancel()
        readJob?.cancel()
        pinnedJob?.cancel()
        typingThrottleJob?.cancel()
        searchJob?.cancel()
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
