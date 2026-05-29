package com.example.presentation.screens.social

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.VibeUpApp
import com.example.domain.model.ChatRoom
import com.example.domain.model.User
import com.example.domain.repository.NetworkResult
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareToChatScreen(
    targetType: String,
    targetId: String,
    onBackClick: () -> Unit,
    onShared: (String) -> Unit
) {
    val context = LocalContext.current
    val container = (context.applicationContext as VibeUpApp).container
    val chatRepository = container.chatRepository
    val appRepository = container.appRepository
    var chats by remember { mutableStateOf<List<ChatRoom>>(emptyList()) }
    var users by remember { mutableStateOf<List<User>>(emptyList()) }
    var note by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("chats") }
    var selectedChatId by remember { mutableStateOf<String?>(null) }
    var selectedUserId by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isUserLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(Unit) {
        when (val result = chatRepository.getMyChats()) {
            is NetworkResult.Success -> {
                chats = result.data.filter { it.isActive && !it.isReadOnly }
                isLoading = false
            }
            is NetworkResult.Error -> {
                error = result.message
                isLoading = false
            }
            NetworkResult.Loading -> isLoading = true
        }
    }

    LaunchedEffect(query, selectedMode) {
        if (selectedMode != "people") return@LaunchedEffect
        if (query.length < 2) {
            users = emptyList()
            return@LaunchedEffect
        }
        isUserLoading = true
        appRepository.searchUsers(query, pageSize = 20).fold(
            onSuccess = { users = it },
            onFailure = { Toast.makeText(context, it.message ?: "Kullanıcılar aranamadı.", Toast.LENGTH_SHORT).show() }
        )
        isUserLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (targetType == "event") "Etkinliği Paylaş" else "Gönderiyi Paylaş") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("İstersen kısa bir not ekle...") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                maxLines = 3
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ShareModeChip("chats", "Sohbetler", selectedMode) { selectedMode = it }
                ShareModeChip("people", "Kişiler", selectedMode) { selectedMode = it }
            }

            if (selectedMode == "people") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.PersonSearch, contentDescription = null) },
                    placeholder = { Text("Kullanıcı ara...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )
            }

            when {
                isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                }
                selectedMode == "chats" && chats.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Paylaşabileceğin aktif sohbet bulunamadı.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                selectedMode == "chats" -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(chats, key = { it.id }) { chat ->
                        val isSending = selectedChatId == chat.id
                        ChatShareRow(
                            chat = chat,
                            isSending = isSending,
                            onClick = {
                                if (selectedChatId != null) return@ChatShareRow
                                selectedChatId = chat.id
                            }
                        )
                        if (isSending) {
                            LaunchedEffect(chat.id) {
                                val shareResult = if (targetType == "event") {
                                    chatRepository.shareEvent(chat.id, targetId, note.trim())
                                } else {
                                    chatRepository.sharePost(chat.id, targetId, note.trim())
                                }
                                when (shareResult) {
                                    is NetworkResult.Success -> {
                                        Toast.makeText(context, "Sohbete paylaşıldı.", Toast.LENGTH_SHORT).show()
                                        onShared(chat.id)
                                    }
                                    is NetworkResult.Error -> {
                                        selectedChatId = null
                                        Toast.makeText(context, shareResult.message, Toast.LENGTH_SHORT).show()
                                    }
                                    NetworkResult.Loading -> Unit
                                }
                            }
                        }
                    }
                }
                selectedMode == "people" -> when {
                    query.length < 2 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Paylaşmak istediğin kişiyi aramak için en az 2 harf yaz.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    isUserLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    users.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Kullanıcı bulunamadı.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(users, key = { it.id }) { user ->
                            val isSending = selectedUserId == user.id
                            UserShareRow(user = user, isSending = isSending) {
                                if (selectedUserId != null) return@UserShareRow
                                selectedUserId = user.id
                                scope.launch {
                                    appRepository.getOrCreateDirectChat(user.id).fold(
                                        onSuccess = { chat ->
                                            val shareResult = if (targetType == "event") {
                                                chatRepository.shareEvent(chat.id, targetId, note.trim())
                                            } else {
                                                chatRepository.sharePost(chat.id, targetId, note.trim())
                                            }
                                            when (shareResult) {
                                                is NetworkResult.Success -> {
                                                    Toast.makeText(context, "Kişiye paylaşıldı.", Toast.LENGTH_SHORT).show()
                                                    onShared(chat.id)
                                                }
                                                is NetworkResult.Error -> {
                                                    selectedUserId = null
                                                    Toast.makeText(context, shareResult.message, Toast.LENGTH_SHORT).show()
                                                }
                                                NetworkResult.Loading -> Unit
                                            }
                                        },
                                        onFailure = {
                                            selectedUserId = null
                                            Toast.makeText(context, it.message ?: "Sohbet açılamadı.", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.ShareModeChip(value: String, label: String, selected: String, onSelected: (String) -> Unit) {
    val isSelected = value == selected
    Surface(
        onClick = { onSelected(value) },
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f),
        contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.height(42.dp).weight(1f)
    ) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ChatShareRow(chat: ChatRoom, isSending: Boolean, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isSending) { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ChatBubble, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(chat.title, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    chat.lastMessageText ?: "Henüz mesaj yok",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSending) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.Send, contentDescription = "Paylaş", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun UserShareRow(user: User, isSending: Boolean, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isSending) { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(user.fullName.take(1).uppercase(), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(user.fullName, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    buildString {
                        append("${user.followerCount} takipçi")
                        if (user.mutualFriendsCount > 0) append(" • ${user.mutualFriendsCount} ortak")
                        append(" • ${relationshipLabelForShare(user.relationshipStatus)}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSending) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                FilledTonalButton(onClick = onClick, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Send, contentDescription = "Paylaş", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("Paylaş")
                }
            }
        }
    }
}

private fun relationshipLabelForShare(value: String): String = when (value) {
    "Friends", "Friend" -> "Arkadaş"
    "Following" -> "Takip ediyorsun"
    "FollowedBy", "Follower" -> "Seni takip ediyor"
    "RequestedByMe", "Requested" -> "İstek gönderildi"
    "RequestedMe" -> "Sana istek gönderdi"
    else -> "Kullanıcı"
}
