package com.example.presentation.screens.chat

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.ChatMember
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatRoom
import com.example.domain.model.PendingChatAttachmentUpload
import java.text.SimpleDateFormat
import java.util.*

// 1. Chat Avatar component with fallbacks to initials
@Composable
fun ChatAvatar(
    imageUrl: String?,
    name: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "$name Avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val initials = name.split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.take(1).uppercase() }

            Text(
                text = initials.ifBlank { "?" },
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.35f).toInt().sp
            )
        }
    }
}

// 2. Chat Type Badge (Event / Team)
@Composable
fun ChatRoomTypeBadge(
    type: String, // "Event", "Team"
    modifier: Modifier = Modifier
) {
    val containerColor = if (type.lowercase() == "team") {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val textColor = if (type.lowercase() == "team") {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val text = if (type.lowercase() == "team") "Takım" else "Etkinlik"
    val icon = if (type.lowercase() == "team") Icons.Default.Shield else Icons.Default.SportsVolleyball

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = text,
                color = textColor,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// 3. Simple Unread Badge
@Composable
fun UnreadBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.error, CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            color = MaterialTheme.colorScheme.onError,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

// 4. Chat Room List Item
@Composable
fun ChatRoomListItem(
    room: ChatRoom,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedTime = remember(room.lastMessageAt) {
        room.lastMessageAt?.let { formatTime(it) } ?: ""
    }

    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_room_item_${room.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            ChatAvatar(
                imageUrl = if (room.type.lowercase() == "team") null else null, // Fallbacks look cleaner in mock
                name = room.title
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (room.unreadCount > 0) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    
                    Spacer(modifier = Modifier.width(4.dp))
                    
                    if (room.isMuted) {
                        Icon(
                            imageVector = Icons.Default.VolumeOff,
                            contentDescription = "Sessiz",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (room.isReadOnly) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ChatRoomTypeBadge(type = room.type)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = room.lastMessageText ?: "Sohbet odası kuruldu.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (room.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (room.unreadCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (room.unreadCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (room.unreadCount > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    UnreadBadge(count = room.unreadCount)
                }
            }
        }
    }
}

// 5. Message Bubble supporting Text, Systems, Announcements, and long-press deletes
@Composable
fun MessageBubble(
    message: ChatMessage,
    onDeleteClick: () -> Unit,
    onEditClick: () -> Unit,
    onReplyClick: () -> Unit,
    onPinClick: () -> Unit,
    onReportClick: (ChatMessage) -> Unit,
    onAttachmentClick: (String) -> Unit,
    onReadInfoClick: (ChatMessage) -> Unit,
    canPinMessage: Boolean,
    searchQuery: String = "",
    modifier: Modifier = Modifier
) {
    when (message.type.lowercase()) {
        "system" -> {
            SystemMessageBubble(text = message.text, modifier = modifier)
        }
        "announcement" -> {
            AnnouncementMessageCard(text = message.text, senderName = message.senderFullName, modifier = modifier)
        }
        else -> {
            NormalMessageBubble(
                message = message,
                onDeleteClick = onDeleteClick,
                onEditClick = onEditClick,
                onReplyClick = onReplyClick,
                onPinClick = onPinClick,
                onReportClick = onReportClick,
                onAttachmentClick = onAttachmentClick,
                onReadInfoClick = onReadInfoClick,
                canPinMessage = canPinMessage,
                searchQuery = searchQuery,
                modifier = modifier
            )
        }
    }
}

@Composable
fun NormalMessageBubble(
    message: ChatMessage,
    onDeleteClick: () -> Unit,
    onEditClick: () -> Unit,
    onReplyClick: () -> Unit,
    onPinClick: () -> Unit,
    onReportClick: (ChatMessage) -> Unit,
    onAttachmentClick: (String) -> Unit,
    onReadInfoClick: (ChatMessage) -> Unit,
    canPinMessage: Boolean,
    searchQuery: String = "",
    modifier: Modifier = Modifier
) {
    val bubbleColor = if (message.isMine) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    val textColor = if (message.isMine) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val formattedTime = remember(message.createdAt) {
        formatMessageTime(message.createdAt)
    }

    var showDeleteMenu by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = if (message.isMine) Arrangement.End else Arrangement.Start
    ) {
        if (!message.isMine) {
            ChatAvatar(imageUrl = message.senderAvatarUrl, name = message.senderFullName, size = 36.dp)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box {
            Column(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (message.isMine) 16.dp else 2.dp,
                            bottomEnd = if (message.isMine) 2.dp else 16.dp
                        )
                    )
                    .background(bubbleColor)
                    .clickable(enabled = message.isMine && !message.isDeleted) {
                        showDeleteMenu = true
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (!message.isMine) {
                    Text(
                        text = message.senderFullName,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                if (message.isDeleted) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = null,
                            tint = textColor.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = message.text, // "Bu mesaj silindi."
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor.copy(alpha = 0.5f),
                            fontWeight = FontWeight.Light
                        )
                    }
                } else {
                    if (!message.replyToMessagePreview.isNullOrBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(textColor.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Yanıtlanan mesaj",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = textColor.copy(alpha = 0.75f)
                            )
                            Text(
                                text = message.replyToMessagePreview,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor.copy(alpha = 0.75f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    HighlightedMessageText(
                        text = message.text,
                        query = searchQuery,
                        color = textColor
                    )
                    extractFirstUrl(message.text)?.let { url ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            onClick = { uriHandler.openUri(url) },
                            shape = RoundedCornerShape(8.dp),
                            color = textColor.copy(alpha = 0.08f)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(url, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    SharedContentCard(message = message, textColor = textColor)
                    if (!message.attachmentUrl.isNullOrBlank() && message.type.lowercase() == "image") {
                        Spacer(modifier = Modifier.height(8.dp))
                        AsyncImage(
                            model = message.attachmentUrl,
                            contentDescription = "Görsel mesaj",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onAttachmentClick(message.attachmentUrl) }
                        )
                    }
                    if (!message.attachmentUrl.isNullOrBlank() && message.type.lowercase() == "file") {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            onClick = { onAttachmentClick(message.attachmentUrl) },
                            shape = RoundedCornerShape(8.dp),
                            color = textColor.copy(alpha = 0.08f)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AttachFile, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(message.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Icon(Icons.Default.OpenInNew, contentDescription = "Dosyayı aç")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append(formattedTime)
                            if (message.isEdited) {
                                append(" • düzenlendi")
                            }
                            if (message.isMine) {
                                append(if (message.isSeenByOthers) " • görüldü" else " • teslim edildi")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = textColor.copy(alpha = 0.6f)
                    )
                    if (message.isMine && message.readByCount > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${message.readByCount} okudu",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = textColor.copy(alpha = 0.55f),
                            modifier = Modifier.clickable { onReadInfoClick(message) }
                        )
                    }
                }
            }

            // Dropdown Menu to delete mine message
            DropdownMenu(
                expanded = showDeleteMenu,
                onDismissRequest = { showDeleteMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Mesajı Düzenle") },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    enabled = message.isMine && !message.isDeleted && message.type.lowercase() == "text",
                    onClick = {
                        showDeleteMenu = false
                        onEditClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Yanıtla") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Reply, contentDescription = null) },
                    enabled = !message.isDeleted,
                    onClick = {
                        showDeleteMenu = false
                        onReplyClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Sabit Mesaj Yap") },
                    leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                    enabled = canPinMessage && !message.isDeleted && message.type.lowercase() != "system",
                    onClick = {
                        showDeleteMenu = false
                        onPinClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Mesajı Raporla") },
                    leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                    enabled = !message.isMine && !message.isDeleted,
                    onClick = {
                        showDeleteMenu = false
                        onReportClick(message)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Mesajı Sil") },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                    onClick = {
                        showDeleteMenu = false
                        onDeleteClick()
                    }
                )
            }
        }
    }
}

@Composable
private fun SharedContentCard(message: ChatMessage, textColor: Color) {
    when (message.type.lowercase()) {
        "postshare" -> {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(8.dp), color = textColor.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!message.sharedPostMediaUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = message.sharedPostMediaUrl,
                            contentDescription = "Paylaşılan gönderi",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Icon(Icons.Default.Article, contentDescription = null, tint = textColor.copy(alpha = 0.78f))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gönderi", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = textColor.copy(alpha = 0.72f))
                        Text(message.sharedPostAuthorName ?: "VibeUp", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = textColor)
                        Text(message.sharedPostText ?: "Paylaşılan gönderi", style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.78f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        "eventshare" -> {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(8.dp), color = textColor.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Event, contentDescription = null, tint = textColor.copy(alpha = 0.82f))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Etkinlik", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = textColor.copy(alpha = 0.72f))
                        Text(message.sharedEventTitle ?: "Paylaşılan etkinlik", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(message.sharedEventLocation, message.sharedEventStartDate).joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        "storyreply" -> {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(8.dp), color = textColor.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!message.sharedStoryMediaUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = message.sharedStoryMediaUrl,
                            contentDescription = "Hikaye",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Icon(Icons.Default.AutoStories, contentDescription = null, tint = textColor.copy(alpha = 0.82f))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hikaye cevabı", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = textColor.copy(alpha = 0.72f))
                        Text(message.sharedStoryAuthorName ?: "Hikaye", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = textColor)
                        Text(message.sharedStoryText ?: "Hikayeye verilen cevap", style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.78f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

// 6. System Message Bubble Grey Capsule
@Composable
fun SystemMessageBubble(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}

// 7. Announcement Message Card
@Composable
fun AnnouncementMessageCard(
    text: String,
    senderName: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
            contentColor = MaterialTheme.colorScheme.primary
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = "Duyuru",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Duyuru — $senderName",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 20.sp
            )
        }
    }
}

// 8. Chat Input Bar
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSendClick: () -> Unit,
    editingMessage: ChatMessage? = null,
    onCancelEdit: () -> Unit = {},
    replyingToMessage: ChatMessage? = null,
    onCancelReply: () -> Unit = {},
    maxLength: Int = 1000,
    isReadOnly: Boolean = false,
    canSendMessage: Boolean = true,
    canManageRoom: Boolean = false,
    isSending: Boolean = false,
    errorText: String? = null,
    pendingUploads: List<PendingChatAttachmentUpload> = emptyList(),
    onRetryUpload: (String) -> Unit = {},
    onRemoveUpload: (String) -> Unit = {},
    onAttachClick: () -> Unit = {},
    onAnnouncementClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val showCounter = value.length >= 900
    val isDisabled = isReadOnly || !canSendMessage

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .imePadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(8.dp)
    ) {
        if (editingMessage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Mesaj düzenleniyor",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onCancelEdit) {
                    Text("Vazgeç")
                }
            }
        }

        if (replyingToMessage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Yanıtlanıyor",
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = replyingToMessage.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onCancelReply) {
                    Text("Kaldır")
                }
            }
        }

        errorText?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
            )
        }

        if (pendingUploads.isNotEmpty()) {
            PendingUploadsSection(
                uploads = pendingUploads,
                onRetryUpload = onRetryUpload,
                onRemoveUpload = onRemoveUpload,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onAttachClick,
                enabled = !isDisabled && !isSending,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                )
            ) {
                Icon(Icons.Default.Image, contentDescription = "Görsel Ekle")
            }

            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    val ph = when {
                        isReadOnly -> "Bu sohbet kapalı."
                        !canSendMessage -> "Bu sohbete mesaj gönderemezsin."
                        editingMessage != null -> "Mesajını güncelle..."
                        else -> "Mesaj yazın..."
                    }
                    Text(text = ph)
                },
                enabled = !isDisabled && !isSending,
                maxLines = 4,
                textStyle = MaterialTheme.typography.bodyMedium,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                ),
                shape = RoundedCornerShape(8.dp),
                trailingIcon = {
                    if (showCounter) {
                        Text(
                            text = "${value.length}/$maxLength",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (value.length > maxLength) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_text")
            )

            Spacer(modifier = Modifier.width(8.dp))

            if (canManageRoom) {
                IconButton(
                    onClick = onAnnouncementClick,
                    enabled = !isSending,
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(Icons.Default.Campaign, contentDescription = "Duyuru Gönder")
                }

                Spacer(modifier = Modifier.width(4.dp))
            }

            IconButton(
                onClick = onSendClick,
                enabled = !isDisabled && value.isNotBlank() && !isSending && value.length <= maxLength,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_button")
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Gönder"
                    )
                }
            }
        }
    }
}

@Composable
fun PendingUploadsSection(
    uploads: List<PendingChatAttachmentUpload>,
    onRetryUpload: (String) -> Unit,
    onRemoveUpload: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        uploads.forEach { upload ->
            val context = LocalContext.current
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (upload.isFailed) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AsyncImage(
                            model = coil.request.ImageRequest.Builder(context)
                                .data(upload.bytes)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Yüklenen görsel önizlemesi",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = upload.fileName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (upload.isFailed) "Yükleme başarısız oldu" else "Görsel yükleniyor",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (upload.isFailed && !upload.failureMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = upload.failureMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (!upload.isFailed) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${(upload.progress * 100).toInt()}% tamamlandı",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (upload.isFailed) {
                            TextButton(onClick = { onRetryUpload(upload.id) }) {
                                Text("Tekrar Dene")
                            }
                        }
                        IconButton(onClick = { onRemoveUpload(upload.id) }) {
                            Icon(Icons.Default.Close, contentDescription = "Kaldır")
                        }
                    }

                    if (!upload.caption.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = upload.caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!upload.isFailed) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { upload.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PinnedMessageBanner(
    message: ChatMessage,
    subtitle: String,
    canManageRoom: Boolean,
    onClick: () -> Unit,
    onUnpinClick: () -> Unit,
    onArchiveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.PushPin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            IconButton(onClick = onArchiveClick) {
                Icon(
                    imageVector = Icons.Default.FormatListBulleted,
                    contentDescription = "Arşiv",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }

            if (canManageRoom) {
                IconButton(onClick = onUnpinClick) {
                    Icon(Icons.Default.Close, contentDescription = "Sabitlemeyi kaldır")
                }
            }
        }
    }
}

@Composable
fun UnreadMessagesSeparator(
    unreadCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
        )
        Text(
            text = if (unreadCount > 0) "$unreadCount okunmamış mesaj" else "Okunmamış mesajlar",
            modifier = Modifier.padding(horizontal = 10.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
        )
    }
}

@Composable
fun SearchResultsSummaryCard(
    query: String,
    resultCount: Int,
    activeIndex: Int,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "\"$query\" için arama",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (resultCount == 0) "Sonuç bulunamadı" else "${activeIndex + 1} / $resultCount sonuç",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (resultCount > 1) {
                Row {
                    IconButton(onClick = onPreviousClick) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Önceki sonuç")
                    }
                    IconButton(onClick = onNextClick) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Sonraki sonuç")
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightedMessageText(
    text: String,
    query: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val highlightColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)
    val annotated = remember(text, query, color, highlightColor) {
        if (query.isBlank()) {
            buildAnnotatedString { append(text) }
        } else {
            val lowerText = text.lowercase()
            val lowerQuery = query.lowercase()
            val start = lowerText.indexOf(lowerQuery)
            if (start < 0) {
                buildAnnotatedString { append(text) }
            } else {
                buildAnnotatedString {
                    append(text.substring(0, start))
                    withStyle(
                        SpanStyle(
                            background = highlightColor,
                            color = color,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append(text.substring(start, start + query.length))
                    }
                    append(text.substring(start + query.length))
                }
            }
        }
    }

    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        modifier = modifier
    )
}

private fun extractFirstUrl(text: String): String? =
    Regex("""https?://[^\s]+""", RegexOption.IGNORE_CASE).find(text)?.value

// 9. Floating Typing Indicator
@Composable
fun TypingIndicator(
    typingUsers: List<String>,
    modifier: Modifier = Modifier
) {
    if (typingUsers.isEmpty()) return

    val infiniteTransition = rememberInfiniteTransition(label = "dots")
    val dotAlpha1 by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 800
                0.2f at 0
                1f at 200
                0.2f at 400
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "dot1"
    )
    val dotAlpha2 by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 800
                0.2f at 150
                1f at 350
                0.2f at 550
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "dot2"
    )
    val dotAlpha3 by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 800
                0.2f at 300
                1f at 500
                0.2f at 700
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "dot3"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            val text = when {
                typingUsers.size == 1 -> "${typingUsers.first()} yazıyor"
                typingUsers.size == 2 -> "${typingUsers[0]} ve ${typingUsers[1]} yazıyor"
                else -> "${typingUsers.size} kişi yazıyor"
            }

            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.width(6.dp))
            
            Row(modifier = Modifier.offset(y = (-1).dp)) {
                Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = dotAlpha1), CircleShape))
                Spacer(Modifier.width(2.dp))
                Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = dotAlpha2), CircleShape))
                Spacer(Modifier.width(2.dp))
                Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = dotAlpha3), CircleShape))
            }
        }
    }
}

// 10. Date Separator (Bugün, Dün, ve Diğer Tarihler)
@Composable
fun ChatDateSeparator(
    dateText: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
    }
}

// Helpers for datetime formatting
private fun formatTime(isoString: String): String {
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.parse(isoString) ?: return ""

        val today = Calendar.getInstance()
        val calendar = Calendar.getInstance().apply { time = date }

        if (today.get(Calendar.YEAR) == calendar.get(Calendar.YEAR) &&
            today.get(Calendar.DAY_OF_YEAR) == calendar.get(Calendar.DAY_OF_YEAR)
        ) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
        } else {
            SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(date)
        }
    } catch (e: Exception) {
        isoString.take(16).replace("T", " ")
    }
}

private fun formatMessageTime(isoString: String): String {
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.parse(isoString) ?: return ""
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
    } catch (e: Exception) {
        ""
    }
}

fun formatSeparatorDate(isoString: String): String {
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.parse(isoString) ?: return ""

        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DATE, -1) }
        val calendar = Calendar.getInstance().apply { time = date }

        when {
            today.get(Calendar.YEAR) == calendar.get(Calendar.YEAR) &&
                    today.get(Calendar.DAY_OF_YEAR) == calendar.get(Calendar.DAY_OF_YEAR) -> "Bugün"

            yesterday.get(Calendar.YEAR) == calendar.get(Calendar.YEAR) &&
                    yesterday.get(Calendar.DAY_OF_YEAR) == calendar.get(Calendar.DAY_OF_YEAR) -> "Dün"

            else -> SimpleDateFormat("d MMMM yyyy", Locale("tr", "TR")).format(date)
        }
    } catch (e: Exception) {
        "Daha Eski"
    }
}
