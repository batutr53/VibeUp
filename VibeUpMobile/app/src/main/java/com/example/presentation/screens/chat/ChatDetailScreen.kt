package com.example.presentation.screens.chat

import android.Manifest
import android.net.Uri
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.VibeUpApp
import com.example.presentation.viewmodel.ChatDetailViewModel
import com.example.ui.theme.responsiveMediaHeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun ChatDetailScreen(
    chatRoomId: String,
    onBackClick: () -> Unit,
    onNavigateToInfo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val appContainer = (context.applicationContext as VibeUpApp).container
    val viewModel: ChatDetailViewModel = viewModel(
        factory = ChatDetailViewModel.provideFactory(appContainer)
    )

    val chatRoom by viewModel.chatRoom.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val messageText by viewModel.messageText.collectAsState()
    val messageTextError by viewModel.messageTextError.collectAsState()
    val editingMessage by viewModel.editingMessage.collectAsState()
    val replyingToMessage by viewModel.replyingToMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSending by viewModel.isSending.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val typingUsers by viewModel.typingUsers.collectAsState()
    val onlineUserIds by viewModel.onlineUserIds.collectAsState()
    val pinnedMessages by viewModel.pinnedMessages.collectAsState()
    val pendingUploads by viewModel.pendingUploads.collectAsState()
    val hasMoreMessages by viewModel.hasMoreMessages.collectAsState()
    val unreadSeparatorMessageId by viewModel.unreadSeparatorMessageId.collectAsState()
    val canSendMessage by viewModel.canSendMessage.collectAsState()
    val isReadOnly by viewModel.isReadOnly.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val activeSearchResultIndex by viewModel.activeSearchResultIndex.collectAsState()
    val voiceStatus by viewModel.voiceStatus.collectAsState()
    val isInVoice by viewModel.isInVoice.collectAsState()
    val isMicEnabled by viewModel.isMicEnabled.collectAsState()
    val isSpeakerMuted by viewModel.isSpeakerMuted.collectAsState()
    val isVoiceLoading by viewModel.isVoiceLoading.collectAsState()
    val micPermissionState = rememberPermissionState(Manifest.permission.RECORD_AUDIO)
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var announcementText by remember { mutableStateOf("") }
    var pinAnnouncement by remember { mutableStateOf(true) }
    var searchMode by remember { mutableStateOf(false) }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }
    var showPinnedArchive by remember { mutableStateOf(false) }
    var showMediaGallery by remember { mutableStateOf(false) }
    var readInfoMessage by remember { mutableStateOf<com.example.domain.model.ChatMessage?>(null) }
    var reportMessage by remember { mutableStateOf<com.example.domain.model.ChatMessage?>(null) }
    var reportReason by remember { mutableStateOf("") }
    var reportDescription by remember { mutableStateOf("") }
    var pinnedFilter by remember { mutableStateOf("All") }
    var pinnedSearch by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val filteredPinnedMessages = remember(pinnedMessages, pinnedFilter, pinnedSearch) {
        pinnedMessages.filter { message ->
            val matchesFilter = when (pinnedFilter) {
                "Announcement" -> message.type.equals("Announcement", ignoreCase = true)
                "Image" -> message.type.equals("Image", ignoreCase = true)
                else -> true
            }
            val matchesSearch = pinnedSearch.isBlank() ||
                message.text.contains(pinnedSearch, ignoreCase = true) ||
                message.senderFullName.contains(pinnedSearch, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }
    val unreadSeparatorIndex = remember(messages, unreadSeparatorMessageId, searchQuery) {
        if (searchQuery.isBlank() && !unreadSeparatorMessageId.isNullOrBlank()) {
            messages.indexOfFirst { it.id == unreadSeparatorMessageId }
        } else {
            -1
        }
    }
    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val contentResolver = context.contentResolver
            val bytes = withContext(Dispatchers.IO) {
                contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } ?: return@launch
            val mimeType = contentResolver.getType(uri) ?: "image/jpeg"
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "chat-image.jpg"
            viewModel.queueImageUpload(bytes, fileName, mimeType)
        }
    }

    // 1. Initialize room connection
    DisposableEffect(chatRoomId) {
        viewModel.initRoom(chatRoomId)
        onDispose {
            viewModel.disconnectSignalR()
        }
    }

    // 2. Automatic Scroll to Bottom when sending/receiving new messages
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            scope.launch {
                lazyListState.animateScrollToItem(messages.size - 1)
            }
        }
    }

    LaunchedEffect(searchQuery, activeSearchResultIndex, messages.size) {
        if (searchQuery.isNotBlank() && messages.isNotEmpty() && activeSearchResultIndex in messages.indices) {
            lazyListState.animateScrollToItem(activeSearchResultIndex)
        }
    }

    // 3. Infinite scroll pagination listener (Top of list)
    val firstVisibleIndex = remember { derivedStateOf { lazyListState.firstVisibleItemIndex } }
    LaunchedEffect(firstVisibleIndex.value) {
        if (firstVisibleIndex.value == 0 && hasMoreMessages && !isLoading && messages.isNotEmpty()) {
            viewModel.loadMoreMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (searchMode) {
                        TextField(
                            value = searchQuery,
                            onValueChange = viewModel::onSearchQueryChanged,
                            singleLine = true,
                            placeholder = { Text("Mesajlarda ara") },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                                unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Column {
                            Text(
                                text = chatRoom?.title ?: "Yükleniyor...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val statusText = when {
                                    chatRoom?.isActive == false -> "Sohbet arşivlendi"
                                    onlineUserIds.isNotEmpty() -> "${onlineUserIds.size} çevrimiçi"
                                    else -> "Aktif"
                                }
                                val typeText = if (chatRoom?.type?.lowercase() == "team") "Takım Grubu" else "Etkinlik Grubu"
                                Text(
                                    text = "$typeText • $statusText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showMediaGallery = true }) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Medya galerisi")
                    }
                    IconButton(onClick = {
                        searchMode = !searchMode
                        if (!searchMode) {
                            viewModel.clearSearch()
                        }
                    }) {
                        Icon(
                            imageVector = if (searchMode) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = if (searchMode) "Aramayı kapat" else "Mesaj ara",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { onNavigateToInfo(chatRoomId) }) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Grup Bilgisi",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            Column {
                if (voiceStatus?.isMotorRideChat == true) {
                    MotorVoiceChatBar(
                        status = voiceStatus,
                        isInVoice = isInVoice,
                        isMicEnabled = isMicEnabled,
                        isSpeakerMuted = isSpeakerMuted,
                        isLoading = isVoiceLoading,
                        onStartClick = {
                            if (micPermissionState.status.isGranted) {
                                viewModel.startVoiceSession()
                            } else {
                                micPermissionState.launchPermissionRequest()
                            }
                        },
                        onJoinClick = { enableMic ->
                            if (!enableMic || micPermissionState.status.isGranted) {
                                viewModel.joinVoiceSession(enableMic = enableMic)
                            } else {
                                micPermissionState.launchPermissionRequest()
                            }
                        },
                        onLeaveClick = { viewModel.leaveVoiceSession() },
                        onEndClick = { viewModel.endVoiceSession() },
                        onToggleMic = { viewModel.toggleMicrophone() },
                        onToggleSpeaker = { viewModel.toggleSpeakerMuted() }
                    )
                }
                ChatInputBar(
                value = messageText,
                onValueChange = { viewModel.onMessageTextChanged(it) },
                onSendClick = { viewModel.sendMessage() },
                editingMessage = editingMessage,
                onCancelEdit = { viewModel.cancelEditing() },
                replyingToMessage = replyingToMessage,
                onCancelReply = { viewModel.cancelReplying() },
                isReadOnly = isReadOnly,
                canSendMessage = canSendMessage,
                canManageRoom = chatRoom?.canManageRoom == true,
                isSending = isSending,
                errorText = messageTextError,
                pendingUploads = pendingUploads,
                onRetryUpload = viewModel::retryPendingUpload,
                onRemoveUpload = viewModel::removePendingUpload,
                onAttachClick = { attachmentPicker.launch("*/*") },
                onAnnouncementClick = { showAnnouncementDialog = true },
                modifier = Modifier.testTag("chat_input_container")
            )
            }
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("chat_detail_screen")
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                chatRoom?.pinnedMessage?.let { pinnedMessage ->
                    PinnedMessageBanner(
                        message = pinnedMessage,
                        subtitle = if (pinnedMessage.type.lowercase() == "announcement") "Sabit duyuru" else "Sabit mesaj",
                        canManageRoom = chatRoom?.canManageRoom == true,
                        onClick = {
                            val index = messages.indexOfFirst { it.id == pinnedMessage.id }
                            if (index >= 0) {
                                scope.launch { lazyListState.animateScrollToItem(index) }
                            }
                        },
                        onUnpinClick = { viewModel.unpinMessage() },
                        onArchiveClick = {
                            viewModel.loadPinnedMessages()
                            showPinnedArchive = true
                        }
                    )
                }

                if (searchQuery.isNotBlank()) {
                    SearchResultsSummaryCard(
                        query = searchQuery,
                        resultCount = messages.size,
                        activeIndex = activeSearchResultIndex.coerceAtMost((messages.size - 1).coerceAtLeast(0)),
                        onPreviousClick = viewModel::goToPreviousSearchResult,
                        onNextClick = viewModel::goToNextSearchResult
                    )
                }

                // Top Loading Indicator for older pages
                if (isLoading && messages.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }

                // Messages list
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(messages, key = { _, msg -> msg.id }) { index, message ->
                        
                        // Smart Separation by Date
                        var showDateSeparator = false
                        var dateString = ""
                        if (index == 0) {
                            showDateSeparator = true
                            dateString = formatSeparatorDate(message.createdAt)
                        } else {
                            val prevMessage = messages[index - 1]
                            val curDate = message.createdAt.substringBefore("T")
                            val prevDate = prevMessage.createdAt.substringBefore("T")
                            if (curDate != prevDate) {
                                showDateSeparator = true
                                dateString = formatSeparatorDate(message.createdAt)
                            }
                        }

                        if (showDateSeparator) {
                            ChatDateSeparator(dateText = dateString)
                        }

                        if (index == unreadSeparatorIndex && unreadSeparatorIndex >= 0) {
                            UnreadMessagesSeparator(unreadCount = chatRoom?.unreadCount ?: 0)
                        }

                        MessageBubble(
                            message = message,
                            onDeleteClick = { viewModel.deleteMessage(message.id) },
                            onEditClick = { viewModel.startEditing(message) },
                            onReplyClick = { viewModel.startReplying(message) },
                            onPinClick = { viewModel.pinMessage(message.id) },
                            onReportClick = { reportMessage = it },
                            onAttachmentClick = {
                                if (message.type.equals("Image", ignoreCase = true)) previewImageUrl = it
                                else uriHandler.openUri(it)
                            },
                            onReadInfoClick = { readInfoMessage = it },
                            canPinMessage = chatRoom?.canManageRoom == true,
                            searchQuery = searchQuery
                        )
                    }
                }

                if (searchQuery.isNotBlank() && messages.isEmpty() && !isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Bu arama için mesaj bulunamadı.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Live animated typing overlay
                TypingIndicator(typingUsers = typingUsers)
            }

            // Central Loading state for clean splash loading
            if (isLoading && messages.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            // Error Toast Message or Box
            errorMessage?.let {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp)
                ) {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }

    if (showAnnouncementDialog) {
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createAnnouncement(announcementText, pinToTop = pinAnnouncement)
                        announcementText = ""
                        pinAnnouncement = true
                        showAnnouncementDialog = false
                    }
                ) {
                    Text("Duyuru Gönder")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        announcementText = ""
                        pinAnnouncement = true
                        showAnnouncementDialog = false
                    }
                ) {
                    Text("Vazgeç")
                }
            },
            title = { Text("Duyuru Oluştur") },
            text = {
                Column {
                    OutlinedTextField(
                        value = announcementText,
                        onValueChange = { announcementText = it.take(1000) },
                        placeholder = { Text("Takım veya etkinlik için önemli duyuru...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = pinAnnouncement, onCheckedChange = { pinAnnouncement = it })
                        Text("Üstte sabit kalsın")
                    }
                }
            }
        )
    }

    previewImageUrl?.let { imageUrl ->
        Dialog(onDismissRequest = { previewImageUrl = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    androidx.compose.foundation.Image(
                        painter = coil.compose.rememberAsyncImagePainter(model = imageUrl),
                        contentDescription = "Tam ekran görsel",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(responsiveMediaHeight() + 96.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { previewImageUrl = null },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Kapat")
                    }
                }
            }
        }
    }

    if (showMediaGallery) {
        val galleryMessages = messages.filter { it.type.equals("Image", ignoreCase = true) && !it.attachmentUrl.isNullOrBlank() }
        Dialog(onDismissRequest = { showMediaGallery = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("Sohbet Medyası", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    if (galleryMessages.isEmpty()) {
                        Text("Bu sohbette henüz görsel paylaşılmadı.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = responsiveMediaHeight() + 120.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(galleryMessages, key = { it.id }) { message ->
                                coil.compose.AsyncImage(
                                    model = message.attachmentUrl,
                                    contentDescription = "Sohbet görseli",
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clickable {
                                            previewImageUrl = message.attachmentUrl
                                            showMediaGallery = false
                                        }
                                )
                            }
                        }
                    }
                    TextButton(onClick = { showMediaGallery = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Kapat")
                    }
                }
            }
        }
    }

    readInfoMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { readInfoMessage = null },
            confirmButton = {
                TextButton(onClick = { readInfoMessage = null }) {
                    Text("Tamam")
                }
            },
            title = { Text("Okunma durumu") },
            text = {
                Column {
                    Text(
                        text = if (message.readByCount > 0) {
                            "Bu mesaj en az ${message.readByCount} katılımcı tarafından okundu."
                        } else {
                            "Bu mesaj henüz başkaları tarafından okunmadı."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (message.isSeenByOthers) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AssistChip(
                            onClick = {},
                            label = { Text("${message.readByCount} kişi okudu") }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (message.readByUserNames.isNotEmpty()) {
                            Text(
                                text = "Okuyanlar:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            message.readByUserNames.forEach { name ->
                                Text(
                                    text = "• $name",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        } else {
                            Text(
                                text = "Görüldü bilgisi gerçek zamanlı güncellenir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        )
    }

    reportMessage?.let { message ->
        AlertDialog(
            onDismissRequest = {
                reportMessage = null
                reportReason = ""
                reportDescription = ""
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.reportMessage(message, reportReason, reportDescription)
                        reportMessage = null
                        reportReason = ""
                        reportDescription = ""
                    },
                    enabled = reportReason.isNotBlank() && reportDescription.isNotBlank()
                ) {
                    Text("Raporla")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        reportMessage = null
                        reportReason = ""
                        reportDescription = ""
                    }
                ) {
                    Text("Vazgeç")
                }
            },
            title = { Text("Mesajı Raporla") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "\"${message.text.take(80)}\" mesajını raporlayacaksın.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it.take(250) },
                        label = { Text("Sebep") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reportDescription,
                        onValueChange = { reportDescription = it.take(1000) },
                        label = { Text("Açıklama") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        )
    }

    if (showPinnedArchive) {
        ModalBottomSheet(
            onDismissRequest = { showPinnedArchive = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    text = "Sabitlenen Mesajlar",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Duyurulari, görselleri ve önemli mesajlari tek yerden takip et.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = pinnedSearch,
                    onValueChange = { pinnedSearch = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Sabit mesajlarda ara") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "All" to "Tümü",
                        "Announcement" to "Duyuru",
                        "Image" to "Görsel"
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = pinnedFilter == value,
                            onClick = { pinnedFilter = value },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                if (filteredPinnedMessages.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (pinnedMessages.isEmpty()) "Sabitlenmiş mesaj bulunamadı."
                            else "Bu filtre için sabit mesaj bulunamadı."
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(filteredPinnedMessages, key = { it.id }) { msg ->
                            Surface(
                                onClick = {
                                    showPinnedArchive = false
                                    val msgIndex = messages.indexOfFirst { it.id == msg.id }
                                    if (msgIndex >= 0) {
                                        scope.launch { lazyListState.animateScrollToItem(msgIndex) }
                                    }
                                },
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = msg.senderFullName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        AssistChip(
                                            onClick = {},
                                            label = {
                                                Text(
                                                    when {
                                                        msg.type.equals("Announcement", true) -> "Duyuru"
                                                        msg.type.equals("Image", true) -> "Görsel"
                                                        else -> "Mesaj"
                                                    }
                                                )
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!msg.attachmentUrl.isNullOrBlank() && msg.type.equals("Image", true)) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        coil.compose.AsyncImage(
                                            model = msg.attachmentUrl,
                                            contentDescription = "Sabit görsel",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${formatSeparatorDate(msg.createdAt)} • ${msg.senderFullName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { showPinnedArchive = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Kapat")
                }
            }
        }
    }
}

@Composable
private fun MotorVoiceChatBar(
    status: com.example.domain.model.ChatVoiceStatus?,
    isInVoice: Boolean,
    isMicEnabled: Boolean,
    isSpeakerMuted: Boolean,
    isLoading: Boolean,
    onStartClick: () -> Unit,
    onJoinClick: (enableMic: Boolean) -> Unit,
    onLeaveClick: () -> Unit,
    onEndClick: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleSpeaker: () -> Unit
) {
    if (status == null) return

    Surface(
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Motor Sürüşü Sesli Sohbet",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when {
                            isInVoice -> "Bağlı • ${status.activeParticipantCount}/${status.maxParticipants} kişi"
                            status.isActive -> "Aktif • ${status.startedByName ?: "Bir kullanıcı"} başlattı"
                            else -> "Henüz başlatılmadı"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }

            if (isInVoice) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(onClick = onToggleMic, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (isMicEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isMicEnabled) "Konuş" else "Dinle")
                    }
                    FilledTonalButton(onClick = onToggleSpeaker, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (isSpeakerMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSpeakerMuted) "Sessiz" else "Ses")
                    }
                    OutlinedButton(onClick = onLeaveClick) {
                        Icon(Icons.Default.CallEnd, contentDescription = null)
                    }
                    if (status.canEnd) {
                        Button(onClick = onEndClick) {
                            Text("Bitir")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (status.canStart && !status.isActive) {
                        Button(
                            onClick = onStartClick,
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sesli sohbet başlat")
                        }
                    }
                    if (status.canJoin && status.isActive) {
                        OutlinedButton(
                            onClick = { onJoinClick(false) },
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Dinle")
                        }
                        Button(
                            onClick = { onJoinClick(true) },
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Katıl")
                        }
                    }
                }
            }
        }
    }
}
