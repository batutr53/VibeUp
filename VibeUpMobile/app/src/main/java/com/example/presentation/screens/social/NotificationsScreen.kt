package com.example.presentation.screens.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppNotification
import com.example.domain.model.NotificationPreferences
import com.example.notifications.NotificationNavigationManager
import com.example.presentation.viewmodel.AppViewModel

private val notificationCategories = listOf(
    "All" to "Tümü",
    "Social" to "Sosyal",
    "Chat" to "Sohbet",
    "Event" to "Etkinlik",
    "Reservation" to "Rezervasyon",
    "System" to "Sistem"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit,
    onOpenFollowRequests: () -> Unit = {},
    onOpenChats: () -> Unit = {},
    onOpenClubs: () -> Unit = {},
    onOpenEvents: () -> Unit = {},
    onOpenReservations: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    val notifications by viewModel.notifications.collectAsState()
    val summary by viewModel.notificationSummary.collectAsState()
    val preferences by viewModel.notificationPreferences.collectAsState()
    val hasMoreNotifications by viewModel.hasMoreNotifications.collectAsState()
    var selectedCategory by remember { mutableStateOf("All") }
    var unreadOnly by remember { mutableStateOf(false) }
    var showPreferences by remember { mutableStateOf(false) }
    val groupedNotifications = remember(notifications) { notifications.groupForDisplay() }

    LaunchedEffect(selectedCategory, unreadOnly) {
        viewModel.refreshNotifications(selectedCategory.takeUnless { it == "All" }, unreadOnly.takeIf { it })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bildirimler (${summary.unreadCount})") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    TextButton(onClick = { showPreferences = !showPreferences }) { Text("Ayarlar") }
                    TextButton(onClick = { viewModel.markAllNotificationsAsRead(selectedCategory.takeUnless { it == "All" }) }) { Text("Tümünü oku") }
                    TextButton(onClick = { viewModel.deleteAllNotifications(selectedCategory.takeUnless { it == "All" }) }) { Text("Temizle") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                notificationCategories.forEach { (value, label) ->
                    val unread = if (value == "All") summary.unreadCount else summary.unreadByCategory[value] ?: 0
                    FilterChip(selected = selectedCategory == value, onClick = { selectedCategory = value }, label = { Text(if (unread > 0) "$label ($unread)" else label) })
                }
                FilterChip(selected = unreadOnly, onClick = { unreadOnly = !unreadOnly }, label = { Text("Okunmamış") })
            }
            if (showPreferences) {
                NotificationPreferencePanel(preferences) { viewModel.updateNotificationPreferences(it) }
            }
            if (notifications.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Bu filtrede bildirim bulunmuyor.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(groupedNotifications, key = { it.notification.id }) { group ->
                        val item = group.notification
                        NotificationRow(
                            notification = item,
                            groupCount = group.ids.size,
                            isTypeMuted = preferences.mutedTypes.any { it.equals(item.type, ignoreCase = true) },
                            onDelete = { viewModel.deleteNotificationGroup(group.ids) },
                            onToggleTypeMute = { isMuted -> viewModel.updateNotificationTypeMute(item.type, isMuted) }
                        ) {
                            if (!item.isRead) viewModel.markNotificationAsRead(item.id)
                            NotificationNavigationManager.targetFor(item.type, item.data)?.route?.let {
                                onNavigate(it)
                                return@NotificationRow
                            }
                            when (item.type.lowercase()) {
                                "followrequest" -> onOpenFollowRequests()
                                "storyreply", "newprivatemessage", "chatmessage", "chatmoderation" -> onOpenChats()
                                "clubjoinrequest", "clubnewevent" -> onOpenClubs()
                                "reservationcreated", "reservationconfirmed", "reservationcancelled", "reservationnoshow", "reservationrefunded" -> onOpenReservations()
                                "eventinvitation", "eventreminder", "motorridestarted", "motorridedeviation", "footactivitystarted", "footactivitydeviation" -> onOpenEvents()
                            }
                        }
                    }
                    if (hasMoreNotifications) {
                        item {
                            TextButton(onClick = { viewModel.loadMoreNotifications() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Daha fazla yukle")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPreferencePanel(preferences: NotificationPreferences, onUpdate: (NotificationPreferences) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Kategori bazlı sessize alma", fontWeight = FontWeight.Bold)
            PreferenceToggle("Sosyal", preferences.socialEnabled) { onUpdate(preferences.copy(socialEnabled = it)) }
            PreferenceToggle("Sohbet", preferences.chatEnabled) { onUpdate(preferences.copy(chatEnabled = it)) }
            PreferenceToggle("Etkinlik", preferences.eventEnabled) { onUpdate(preferences.copy(eventEnabled = it)) }
            PreferenceToggle("Rezervasyon", preferences.reservationEnabled) { onUpdate(preferences.copy(reservationEnabled = it)) }
            PreferenceToggle("Sistem", preferences.systemEnabled) { onUpdate(preferences.copy(systemEnabled = it)) }
            Text("Özel bildirimler", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            PreferenceToggle("Premium bitiş uyarısı", preferences.premiumEnabled) { onUpdate(preferences.copy(premiumEnabled = it)) }
            PreferenceToggle("Etkinlik hatırlatmaları", preferences.eventReminderEnabled) { onUpdate(preferences.copy(eventReminderEnabled = it)) }
            PreferenceToggle("Kulüp duyuruları", preferences.clubAnnouncementEnabled) { onUpdate(preferences.copy(clubAnnouncementEnabled = it)) }
            PreferenceToggle("Saha rezervasyonları", preferences.venueReservationEnabled) { onUpdate(preferences.copy(venueReservationEnabled = it)) }
        }
    }
}

@Composable
private fun PreferenceToggle(label: String, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Switch(checked = enabled, onCheckedChange = onChange)
    }
}

@Composable
private fun NotificationRow(
    notification: AppNotification,
    groupCount: Int,
    isTypeMuted: Boolean,
    onDelete: () -> Unit,
    onToggleTypeMute: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = if (notification.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(if (notification.isRead) Icons.Default.Notifications else Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (groupCount > 1) "${notification.title} ($groupCount)" else notification.title, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(notification.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${notification.category} • ${notification.createdAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Bildirim islemleri")
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(if (isTypeMuted) "Bu turu bildirimlere ac" else "Bu turu sessize al") },
                        leadingIcon = { Icon(Icons.Default.NotificationsOff, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onToggleTypeMute(!isTypeMuted)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Bildirimi sil") },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

private data class NotificationDisplayGroup(val notification: AppNotification, val ids: List<String>)

private fun List<AppNotification>.groupForDisplay(): List<NotificationDisplayGroup> =
    groupBy { notification ->
        val target = notification.data["postId"]
            ?: notification.data["commentId"]
            ?: notification.data["storyId"]
            ?: notification.data["userId"]
            ?: notification.data["eventId"]
            ?: notification.data["reservationId"]
            ?: notification.id
        "${notification.type.lowercase()}|$target"
    }.values.map { items -> NotificationDisplayGroup(items.first(), items.map { it.id }) }
