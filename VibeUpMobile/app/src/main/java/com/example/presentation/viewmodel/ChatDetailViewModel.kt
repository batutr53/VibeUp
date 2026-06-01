package com.example.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.di.AppContainer
import com.example.domain.model.ChatMember
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatVoiceStatus
import com.example.presentation.screens.chat.MotorVoiceChatManager
import com.example.domain.model.ChatRoomDetail
import com.example.domain.model.PendingChatAttachmentUpload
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
import java.util.UUID

class ChatDetailViewModel(
    private val chatRepository: ChatRepository,
    private val signalRChatClient: SignalRChatClient,
    private val sessionManager: SessionManager,
    private val motorVoiceChatManager: MotorVoiceChatManager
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

    private val _onlineUserIds = MutableStateFlow<Set<String>>(emptySet())
    val onlineUserIds: StateFlow<Set<String>> = _onlineUserIds.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _pinnedMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val pinnedMessages: StateFlow<List<ChatMessage>> = _pinnedMessages.asStateFlow()

    private val _pendingUploads = MutableStateFlow<List<PendingChatAttachmentUpload>>(emptyList())
    val pendingUploads: StateFlow<List<PendingChatAttachmentUpload>> = _pendingUploads.asStateFlow()

    private val _hasMoreMessages = MutableStateFlow(false)
    val hasMoreMessages: StateFlow<Boolean> = _hasMoreMessages.asStateFlow()

    private val _unreadSeparatorMessageId = MutableStateFlow<String?>(null)
    val unreadSeparatorMessageId: StateFlow<String?> = _unreadSeparatorMessageId.asStateFlow()

    private val _activeSearchResultIndex = MutableStateFlow(0)
    val activeSearchResultIndex: StateFlow<Int> = _activeSearchResultIndex.asStateFlow()

    private val _voiceStatus = MutableStateFlow<ChatVoiceStatus?>(null)
    val voiceStatus: StateFlow<ChatVoiceStatus?> = _voiceStatus.asStateFlow()

    private val _isInVoice = MutableStateFlow(false)
    val isInVoice: StateFlow<Boolean> = _isInVoice.asStateFlow()

    private val _isMicEnabled = MutableStateFlow(false)
    val isMicEnabled: StateFlow<Boolean> = _isMicEnabled.asStateFlow()

    private val _isSpeakerMuted = MutableStateFlow(false)
    val isSpeakerMuted: StateFlow<Boolean> = _isSpeakerMuted.asStateFlow()

    private val _isVoiceLoading = MutableStateFlow(false)
    val isVoiceLoading: StateFlow<Boolean> = _isVoiceLoading.asStateFlow()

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
    private var voiceJob: Job? = null
    private var onlineUsersJob: Job? = null
    private var presenceJob: Job? = null

    // Typing emission throttle job
    private var typingThrottleJob: Job? = null
    private var isUserCurrentlyTyping = false
    private val uploadJobs = mutableMapOf<String, Job>()

    fun initRoom(chatRoomId: String) {
        activeRoomId = chatRoomId
        _unreadSeparatorMessageId.value = null
        loadChatRoom(chatRoomId)
        loadMessages(chatRoomId, reset = true)
        loadVoiceStatus(chatRoomId)
        connectSignalR(chatRoomId)
    }

    fun loadVoiceStatus(chatRoomId: String = activeRoomId.orEmpty()) {
        if (chatRoomId.isBlank()) return
        viewModelScope.launch {
            when (val result = chatRepository.getVoiceStatus(chatRoomId)) {
                is NetworkResult.Success -> _voiceStatus.value = result.data
                is NetworkResult.Error -> _errorMessage.value = result.message ?: "Sesli sohbet durumu alınamadı."
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun startVoiceSession() {
        val roomId = activeRoomId ?: return
        _isVoiceLoading.value = true
        viewModelScope.launch {
            when (val result = chatRepository.startVoiceSession(roomId)) {
                is NetworkResult.Success -> {
                    _voiceStatus.value = result.data
                    joinVoiceSession(enableMic = true)
                }
                is NetworkResult.Error -> _errorMessage.value = result.message ?: "Sesli sohbet başlatılamadı."
                NetworkResult.Loading -> Unit
            }
            _isVoiceLoading.value = false
        }
    }

    fun joinVoiceSession(enableMic: Boolean) {
        val roomId = activeRoomId ?: return
        _isVoiceLoading.value = true
        viewModelScope.launch {
            when (val result = chatRepository.joinVoiceSession(roomId, enableMic)) {
                is NetworkResult.Success -> {
                    _voiceStatus.value = result.data.status
                    try {
                        motorVoiceChatManager.connect(
                            serverUrl = result.data.serverUrl,
                            token = result.data.token,
                            enableMic = enableMic
                        )
                        _isInVoice.value = true
                        _isMicEnabled.value = enableMic
                        _isSpeakerMuted.value = false
                    } catch (e: Exception) {
                        _errorMessage.value = "Sesli bağlantı kurulamadı."
                        chatRepository.leaveVoiceSession(roomId)
                    }
                }
                is NetworkResult.Error -> _errorMessage.value = result.message ?: "Sesli sohbete katılınamadı."
                NetworkResult.Loading -> Unit
            }
            _isVoiceLoading.value = false
        }
    }

    fun leaveVoiceSession() {
        val roomId = activeRoomId ?: return
        viewModelScope.launch {
            motorVoiceChatManager.disconnect()
            _isInVoice.value = false
            _isMicEnabled.value = false
            _isSpeakerMuted.value = false
            when (val result = chatRepository.leaveVoiceSession(roomId)) {
                is NetworkResult.Success -> _voiceStatus.value = result.data
                is NetworkResult.Error -> _errorMessage.value = result.message ?: "Sesli sohbetten ayrılınamadı."
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun endVoiceSession() {
        val roomId = activeRoomId ?: return
        viewModelScope.launch {
            motorVoiceChatManager.disconnect()
            _isInVoice.value = false
            _isMicEnabled.value = false
            _isSpeakerMuted.value = false
            when (val result = chatRepository.endVoiceSession(roomId)) {
                is NetworkResult.Success -> _voiceStatus.value = result.data
                is NetworkResult.Error -> _errorMessage.value = result.message ?: "Sesli sohbet sonlandırılamadı."
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun toggleMicrophone() {
        val next = !_isMicEnabled.value
        viewModelScope.launch {
            motorVoiceChatManager.setMicrophoneEnabled(next)
            _isMicEnabled.value = next
        }
    }

    fun toggleSpeakerMuted() {
        val next = !_isSpeakerMuted.value
        motorVoiceChatManager.setSpeakerMuted(next)
        _isSpeakerMuted.value = next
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
                        captureUnreadSeparator(paged.items)
                    } else {
                        _messages.value = paged.items + _messages.value
                        captureUnreadSeparator(_messages.value)
                    }
                    _activeSearchResultIndex.value = if (_searchQuery.value.isNotBlank() && paged.items.isNotEmpty()) 0 else 0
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
        _activeSearchResultIndex.value = 0
        activeRoomId?.let { loadMessages(it, reset = true) }
    }

    private fun captureUnreadSeparator(loadedMessages: List<ChatMessage>) {
        if (_searchQuery.value.isNotBlank() || _unreadSeparatorMessageId.value != null || loadedMessages.isEmpty()) {
            return
        }

        val room = _chatRoom.value
        val lastReadId = room?.currentUserLastReadMessageId
        val anchorMessage = if (!lastReadId.isNullOrBlank()) {
            val lastReadIndex = loadedMessages.indexOfFirst { it.id == lastReadId }
            loadedMessages.getOrNull(lastReadIndex + 1)
        } else {
            val unreadCount = room?.unreadCount ?: 0
            if (unreadCount <= 0) {
                null
            } else {
                loadedMessages.getOrNull((loadedMessages.size - unreadCount).coerceIn(0, loadedMessages.lastIndex))
            }
        }

        _unreadSeparatorMessageId.value = anchorMessage?.id
    }

    fun goToNextSearchResult() {
        if (_messages.value.isEmpty()) return
        _activeSearchResultIndex.value = (_activeSearchResultIndex.value + 1) % _messages.value.size
    }

    fun goToPreviousSearchResult() {
        if (_messages.value.isEmpty()) return
        _activeSearchResultIndex.value =
            if (_activeSearchResultIndex.value == 0) _messages.value.lastIndex else _activeSearchResultIndex.value - 1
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

    fun queueImageUpload(
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ) {
        val roomId = activeRoomId ?: return
        _messageTextError.value = null
        stopTyping()

        val upload = PendingChatAttachmentUpload(
            id = UUID.randomUUID().toString(),
            fileName = fileName,
            mimeType = mimeType,
            bytes = bytes,
            caption = _messageText.value.trim().ifBlank { null },
            replyToMessageId = _replyingToMessage.value?.id
        )
        _pendingUploads.value = _pendingUploads.value + upload
        _messageText.value = ""
        _replyingToMessage.value = null
        _editingMessage.value = null
        startAttachmentUpload(roomId, upload)
    }

    fun retryPendingUpload(uploadId: String) {
        val roomId = activeRoomId ?: return
        val upload = _pendingUploads.value.firstOrNull { it.id == uploadId } ?: return
        startAttachmentUpload(roomId, upload.copy(progress = 0f, isFailed = false, failureMessage = null))
    }

    fun removePendingUpload(uploadId: String) {
        uploadJobs.remove(uploadId)?.cancel()
        _pendingUploads.value = _pendingUploads.value.filterNot { it.id == uploadId }
    }

    private fun startAttachmentUpload(roomId: String, upload: PendingChatAttachmentUpload) {
        viewModelScope.launch {
            uploadJobs[upload.id]?.cancel()
            uploadJobs[upload.id] = launch {
                while (true) {
                    delay(180)
                    val current = _pendingUploads.value.firstOrNull { it.id == upload.id } ?: break
                    if (current.isFailed || current.progress >= 0.9f) break
                    updatePendingUpload(upload.id) { it.copy(progress = (it.progress + 0.12f).coerceAtMost(0.9f)) }
                }
            }

            updatePendingUpload(upload.id) { upload.copy(progress = 0.08f, isFailed = false, failureMessage = null) }
            when (val result = chatRepository.sendImageMessage(
                chatRoomId = roomId,
                bytes = upload.bytes,
                fileName = upload.fileName,
                mimeType = upload.mimeType,
                text = upload.caption,
                replyToMessageId = upload.replyToMessageId
            )) {
                is NetworkResult.Success -> {
                    uploadJobs.remove(upload.id)?.cancel()
                    updatePendingUpload(upload.id) { it.copy(progress = 1f, isFailed = false, failureMessage = null) }
                    onNewSignalRMessage(result.data)
                    delay(250)
                    removePendingUpload(upload.id)
                }
                is NetworkResult.Error -> {
                    val failureMessage = result.message ?: "Görsel gönderilemedi."
                    _errorMessage.value = failureMessage
                    uploadJobs.remove(upload.id)?.cancel()
                    updatePendingUpload(upload.id) { it.copy(isFailed = true, progress = 0f, failureMessage = failureMessage) }
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    private fun updatePendingUpload(uploadId: String, transform: (PendingChatAttachmentUpload) -> PendingChatAttachmentUpload) {
        _pendingUploads.value = _pendingUploads.value.map { upload ->
            if (upload.id == uploadId) transform(upload) else upload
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

    fun restrictMember(memberId: String, reason: String?) = moderateMember(memberId, reason) {
        roomId, targetMemberId, moderationReason -> chatRepository.restrictMember(roomId, targetMemberId, moderationReason)
    }

    fun allowMember(memberId: String, reason: String?) = moderateMember(memberId, reason) {
        roomId, targetMemberId, moderationReason -> chatRepository.allowMember(roomId, targetMemberId, moderationReason)
    }

    fun removeMember(memberId: String, reason: String?) = moderateMember(memberId, reason) {
        roomId, targetMemberId, moderationReason -> chatRepository.removeMember(roomId, targetMemberId, moderationReason)
    }

    fun promoteModerator(memberId: String, reason: String?) = moderateMember(memberId, reason) {
        roomId, targetMemberId, moderationReason -> chatRepository.promoteModerator(roomId, targetMemberId, moderationReason)
    }

    fun demoteModerator(memberId: String, reason: String?) = moderateMember(memberId, reason) {
        roomId, targetMemberId, moderationReason -> chatRepository.demoteModerator(roomId, targetMemberId, moderationReason)
    }

    fun reportMessage(message: ChatMessage, reason: String, description: String) {
        val roomId = activeRoomId ?: return
        viewModelScope.launch {
            when (val result = chatRepository.createReport(roomId, message.id, message.senderUserId, reason, description)) {
                is NetworkResult.Success -> {
                    _errorMessage.value = "Mesaj raporlandı."
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Mesaj raporlanamadı."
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

    private fun moderateMember(
        memberId: String,
        reason: String?,
        action: suspend (roomId: String, memberId: String, reason: String?) -> NetworkResult<ChatMember>
    ) {
        val roomId = activeRoomId ?: return
        viewModelScope.launch {
            when (val result = action(roomId, memberId, reason?.takeIf { it.isNotBlank() })) {
                is NetworkResult.Success -> {
                    val updatedMember = result.data
                    _chatRoom.value = _chatRoom.value?.copy(
                        members = _chatRoom.value?.members.orEmpty().map {
                            if (it.id == updatedMember.id) updatedMember else it
                        }
                    )
                    loadChatRoom(roomId)
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Moderasyon işlemi başarısız oldu."
                }
                NetworkResult.Loading -> Unit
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
            signalRChatClient.connect(token, userId, chatRoomId)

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
        voiceJob?.cancel()
        onlineUsersJob?.cancel()
        presenceJob?.cancel()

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

        onlineUsersJob = viewModelScope.launch {
            signalRChatClient.observeOnlineUsers().collect { event ->
                if (event.chatRoomId == chatRoomId) {
                    _onlineUserIds.value = event.userIds
                }
            }
        }

        presenceJob = viewModelScope.launch {
            signalRChatClient.observePresence().collect { event ->
                if (event.chatRoomId == chatRoomId) {
                    _onlineUserIds.value = if (event.isOnline) {
                        _onlineUserIds.value + event.userId
                    } else {
                        _onlineUserIds.value - event.userId
                    }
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

        voiceJob = viewModelScope.launch {
            signalRChatClient.observeVoiceSessionChanged().collect { event ->
                if (event.chatRoomId == chatRoomId) {
                    _voiceStatus.value = event.status
                    if (!event.status.isActive && _isInVoice.value) {
                        motorVoiceChatManager.disconnect()
                        _isInVoice.value = false
                        _isMicEnabled.value = false
                        _isSpeakerMuted.value = false
                    }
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
            if (_isInVoice.value) {
                viewModelScope.launch {
                    motorVoiceChatManager.disconnect()
                    chatRepository.leaveVoiceSession(roomId)
                }
            }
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
        voiceJob?.cancel()
        onlineUsersJob?.cancel()
        presenceJob?.cancel()
        _onlineUserIds.value = emptySet()
        typingThrottleJob?.cancel()
        searchJob?.cancel()
        uploadJobs.values.forEach { it.cancel() }
        uploadJobs.clear()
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
                        sessionManager = container.sessionManager,
                        motorVoiceChatManager = container.motorVoiceChatManager
                    ) as T
                }
            }
    }
}
