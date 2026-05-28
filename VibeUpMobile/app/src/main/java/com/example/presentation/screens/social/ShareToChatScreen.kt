package com.example.presentation.screens.social

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.example.domain.repository.NetworkResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareToChatScreen(
    targetType: String,
    targetId: String,
    onBackClick: () -> Unit,
    onShared: (String) -> Unit
) {
    val context = LocalContext.current
    val chatRepository = (context.applicationContext as VibeUpApp).container.chatRepository
    var chats by remember { mutableStateOf<List<ChatRoom>>(emptyList()) }
    var note by remember { mutableStateOf("") }
    var selectedChatId by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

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

            when {
                isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                }
                chats.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Paylaşabileceğin aktif sohbet bulunamadı.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            }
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
