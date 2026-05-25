package com.example.presentation.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.VibeUpApp
import com.example.domain.model.ChatMember
import com.example.presentation.viewmodel.ChatDetailViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomInfoScreen(
    chatRoomId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as VibeUpApp).container
    val viewModel: ChatDetailViewModel = viewModel(
        factory = ChatDetailViewModel.provideFactory(appContainer)
    )

    val chatRoom by viewModel.chatRoom.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    var isMutedState by remember { mutableStateOf(false) }
    var selectedMember by remember { mutableStateOf<ChatMember?>(null) }
    var moderationReason by remember { mutableStateOf("") }
    var selectedAction by remember { mutableStateOf<String?>(null) }

    // Load detail room and its mute state safely in suspend coroutines
    LaunchedEffect(chatRoomId) {
        viewModel.loadChatRoom(chatRoomId)
        val chatsRes = appContainer.chatRepository.getMyChats()
        if (chatsRes is com.example.domain.repository.NetworkResult.Success) {
            isMutedState = chatsRes.data.find { it.id == chatRoomId }?.isMuted == true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Grup Bilgisi", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("chat_room_info_screen")
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.surface)
        ) {
            if (chatRoom == null && isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                val room = chatRoom ?: return@Box

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    // Header Card
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        ) {
                            ChatAvatar(
                                imageUrl = null,
                                name = room.title,
                                size = 96.dp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = room.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            ChatRoomTypeBadge(type = room.type)
                        }
                    }

                    // Settings Section (Mute Toggle)
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        coroutineScope.launch {
                                            if (isMutedState) {
                                                appContainer.chatRepository.unmute(chatRoomId)
                                                isMutedState = false
                                            } else {
                                                appContainer.chatRepository.mute(chatRoomId)
                                                isMutedState = true
                                            }
                                        }
                                    }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isMutedState) Icons.Default.NotificationsOff else Icons.Default.Notifications,
                                    contentDescription = "Mute Icon",
                                    tint = if (isMutedState) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Bildirimleri Sessize Al",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isMutedState) "Bu grup sessize alındı." else "Bu gruptan gelen bildirimleri kapatabilirsiniz.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = isMutedState,
                                    onCheckedChange = { isMute ->
                                        coroutineScope.launch {
                                            if (isMute) {
                                                appContainer.chatRepository.mute(chatRoomId)
                                                isMutedState = true
                                            } else {
                                                appContainer.chatRepository.unmute(chatRoomId)
                                                isMutedState = false
                                            }
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.error,
                                        checkedTrackColor = MaterialTheme.colorScheme.errorContainer
                                    )
                                )
                            }
                        }
                    }

                    // Members Heading
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Grup Üyeleri (${room.members.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Members List
                    items(room.members, key = { it.id }) { member ->
                        var expanded by remember(member.id) { mutableStateOf(false) }
                        ListItem(
                            headlineContent = { Text(member.fullName, fontWeight = FontWeight.SemiBold) },
                            supportingContent = {
                                Column {
                                    Text(member.role, fontSize = 12.sp)
                                    if (!member.isActiveMember) {
                                        Text("Gruptan ayrıldı", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                    } else if (!member.canSendMessage) {
                                        Text("Mesaj yetkisi kapalı", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            },
                            leadingContent = {
                                ChatAvatar(
                                    imageUrl = member.avatarUrl,
                                    name = member.fullName,
                                    size = 40.dp
                                )
                            },
                            trailingContent = {
                                if (member.canBeModeratedByCurrentUser) {
                                    Box {
                                        IconButton(onClick = { expanded = true }) {
                                            Icon(Icons.Default.MoreVert, contentDescription = "Üye işlemleri")
                                        }
                                        DropdownMenu(
                                            expanded = expanded,
                                            onDismissRequest = { expanded = false }
                                        ) {
                                            if (member.isActiveMember) {
                                                if (member.canSendMessage) {
                                                    DropdownMenuItem(
                                                        text = { Text("Mesaj Yetkisini Kapat") },
                                                        leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                                                        onClick = {
                                                            expanded = false
                                                            selectedMember = member
                                                            selectedAction = "restrict"
                                                        }
                                                    )
                                                } else {
                                                    DropdownMenuItem(
                                                        text = { Text("Mesaj Yetkisini Aç") },
                                                        leadingIcon = { Icon(Icons.Default.RecordVoiceOver, contentDescription = null) },
                                                        onClick = {
                                                            expanded = false
                                                            selectedMember = member
                                                            selectedAction = "allow"
                                                        }
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    text = { Text("Gruptan Çıkar") },
                                                    leadingIcon = { Icon(Icons.Default.PersonRemove, contentDescription = null) },
                                                    onClick = {
                                                        expanded = false
                                                        selectedMember = member
                                                        selectedAction = "remove"
                                                    }
                                                )
                                            }
                                            if (room.currentUserRole == "Owner" || room.currentUserRole == "Admin") {
                                                if (member.role.equals("Member", true)) {
                                                    DropdownMenuItem(
                                                        text = { Text("Moderatör Yap") },
                                                        leadingIcon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                                                        onClick = {
                                                            expanded = false
                                                            selectedMember = member
                                                            selectedAction = "promote"
                                                        }
                                                    )
                                                } else if (member.role.equals("Moderator", true)) {
                                                    DropdownMenuItem(
                                                        text = { Text("Moderatörlüğü Kaldır") },
                                                        leadingIcon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                                                        onClick = {
                                                            expanded = false
                                                            selectedMember = member
                                                            selectedAction = "demote"
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                            modifier = Modifier.padding(start = 56.dp)
                        )
                    }
                }
            }
        }
    }

    if (selectedMember != null && selectedAction != null) {
        val member = selectedMember!!
        val action = selectedAction!!
        val title = when (action) {
            "restrict" -> "Mesaj Yetkisini Kapat"
            "allow" -> "Mesaj Yetkisini Aç"
            "remove" -> "Gruptan Çıkar"
            "promote" -> "Moderatör Yap"
            else -> "Moderatörlüğü Kaldır"
        }
        AlertDialog(
            onDismissRequest = {
                selectedMember = null
                selectedAction = null
                moderationReason = ""
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            when (action) {
                                "restrict" -> viewModel.restrictMember(member.id, moderationReason)
                                "allow" -> viewModel.allowMember(member.id, moderationReason)
                                "remove" -> viewModel.removeMember(member.id, moderationReason)
                                "promote" -> viewModel.promoteModerator(member.id, moderationReason)
                                "demote" -> viewModel.demoteModerator(member.id, moderationReason)
                            }
                            viewModel.loadChatRoom(chatRoomId)
                            selectedMember = null
                            selectedAction = null
                            moderationReason = ""
                        }
                    }
                ) {
                    Text("Uygula")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedMember = null
                        selectedAction = null
                        moderationReason = ""
                    }
                ) {
                    Text("Vazgeç")
                }
            },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${member.fullName} için bu işlem uygulanacak.")
                    OutlinedTextField(
                        value = moderationReason,
                        onValueChange = { moderationReason = it.take(250) },
                        label = { Text("Sebep (opsiyonel)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        )
    }
}
