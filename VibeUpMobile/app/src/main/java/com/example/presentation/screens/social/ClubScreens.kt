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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.VibeUpApp
import com.example.domain.model.Club
import com.example.domain.model.ClubJoinRequest
import com.example.domain.model.ClubMember
import com.example.domain.model.ClubPremiumSummary
import com.example.domain.repository.NetworkResult
import com.example.presentation.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClubsScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit,
    onClubClick: (String) -> Unit,
    onOpenPremium: () -> Unit = {}
) {
    val context = LocalContext.current
    val clubs by viewModel.clubs.collectAsState()
    val lastPaywall by viewModel.lastPaywall.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.refreshClubs()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kulüpler") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                isRefreshing = true
                                viewModel.refreshClubs()
                                delay(800)
                                isRefreshing = false
                            }
                        },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.size(8.dp))
                    IconButton(
                        onClick = { showCreate = !showCreate },
                        modifier = Modifier.background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Kulüp oluştur", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    viewModel.refreshClubs()
                    delay(800)
                    isRefreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showCreate) {
                item {
                    CreateClubCard(
                        onCreate = { name, description, visibility ->
                            viewModel.createClub(name, description, visibility) { result ->
                                result.fold(
                                    onSuccess = {
                                        showCreate = false
                                        viewModel.refreshClubs()
                                        Toast.makeText(context, "Kulüp oluşturuldu.", Toast.LENGTH_SHORT).show()
                                    },
                                    onFailure = {
                                        if (lastPaywall != null) {
                                            Toast.makeText(context, "Kulup olusturmak icin Premium gerekli.", Toast.LENGTH_SHORT).show()
                                            onOpenPremium()
                                        } else {
                                            Toast.makeText(context, it.message ?: "Kulup olusturulamadi.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    )
                }
            }
            if (clubs.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text("Henüz kulüp yok. İlk kulübü oluştur.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(clubs, key = { it.id }) { club ->
                    ClubListCard(club = club, onClick = { onClubClick(club.id) })
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClubProfileScreen(
    viewModel: AppViewModel,
    clubId: String,
    onBackClick: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenPremium: () -> Unit = {},
    onReportClub: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as VibeUpApp).container
    val scope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()
    val clubs by viewModel.clubs.collectAsState()
    val club = clubs.firstOrNull { it.id == clubId }
    var clubPremiumSummary by remember { mutableStateOf<ClubPremiumSummary?>(null) }
    var pendingRequests by remember { mutableStateOf<List<ClubJoinRequest>>(emptyList()) }
    var busyRequestId by remember { mutableStateOf<String?>(null) }
    var showJoinRequestDialog by remember { mutableStateOf(false) }
    var announcementText by remember(clubId) { mutableStateOf("") }
    var isSendingAnnouncement by remember(clubId) { mutableStateOf(false) }

    LaunchedEffect(clubId) {
        viewModel.loadClubDetail(clubId) { result ->
            result.onFailure { Toast.makeText(context, it.message ?: "Kulüp detayı alınamadı.", Toast.LENGTH_SHORT).show() }
        }
    }

    LaunchedEffect(club?.id, currentUser?.id) {
        val currentClub = club ?: return@LaunchedEffect
        val userId = currentUser?.id
        if (userId != null && currentClub.ownerUserId == userId) {
            viewModel.loadClubPremiumSummary(currentClub.id) { result ->
                result.onSuccess { clubPremiumSummary = it }
            }
        }
    }

    LaunchedEffect(club?.id, club?.canManageMembers, club?.pendingJoinRequests) {
        val currentClub = club ?: return@LaunchedEffect
        if (currentClub.canManageMembers) {
            pendingRequests = currentClub.pendingJoinRequests
            viewModel.loadClubJoinRequests(currentClub.id) { result ->
                result.onSuccess { pendingRequests = it }
            }
        } else {
            pendingRequests = emptyList()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(club?.name ?: "Kulüp") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = { onReportClub(clubId) }) {
                        Icon(Icons.Default.Flag, contentDescription = "Şikayet et")
                    }
                }
            )
        }
    ) { padding ->
        if (club == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Kulüp yükleniyor...")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
        ) {
            Box(Modifier.fillMaxWidth().height(210.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
                AsyncImage(
                    model = club.coverImageUrl,
                    contentDescription = club.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    AsyncImage(
                        model = club.avatarUrl,
                        contentDescription = club.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(club.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Text("${club.followerCount} takipçi • ${club.memberCount} üye • ${club.visibility}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(club.description.ifBlank { "Kulüp açıklaması henüz eklenmemiş." })
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            viewModel.toggleClubFollow(club) { result ->
                                result.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (club.isFollowedByCurrentUser) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                            contentColor = if (club.isFollowedByCurrentUser) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(if (club.isFollowedByCurrentUser) "Takibi bırak" else "Takip et")
                    }
                    FilledTonalButton(
                        onClick = {
                            if (club.visibility.equals("Private", ignoreCase = true)) {
                                showJoinRequestDialog = true
                            } else {
                                viewModel.requestClubMembership(club.id) { result ->
                                    result.fold(
                                        onSuccess = {
                                            viewModel.loadClubDetail(club.id)
                                            Toast.makeText(
                                                context,
                                                if (it.isMember) "Kulübe katıldın." else "Üyelik isteğin gönderildi.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        onFailure = { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                                    )
                                }
                            }
                        },
                        enabled = !club.isMember && !club.hasPendingJoinRequest,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    ) {
                        Text(
                            when {
                                club.isMember -> "Üyesin"
                                club.hasPendingJoinRequest -> "İstek bekliyor"
                                club.visibility.equals("Private", ignoreCase = true) -> "Üyelik iste"
                                else -> "Üye ol"
                            }
                        )
                    }
                }
                club.chatRoomId?.let { chatRoomId ->
                    Button(
                        onClick = { onOpenChat(chatRoomId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Kulüp Sohbeti")
                    }
                }
                if (currentUser?.id == club.ownerUserId) {
                    OutlinedButton(
                        onClick = onOpenPremium,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (clubPremiumSummary != null) "Kulüp Premium • ${clubPremiumSummary?.currentPlan?.name ?: "Ücretsiz"}" else "Kulüp Premium Planları"
                        )
                    }
                    ClubProToolsCard(
                        premiumSummary = clubPremiumSummary,
                        chatRoomId = club.chatRoomId,
                        announcementText = announcementText,
                        isSendingAnnouncement = isSendingAnnouncement,
                        onAnnouncementTextChange = { announcementText = it.take(1000) },
                        onOpenPremium = onOpenPremium,
                        onSendAnnouncement = {
                            val chatRoomId = club.chatRoomId
                            val text = announcementText.trim()
                            if (chatRoomId != null && text.isNotBlank()) {
                                isSendingAnnouncement = true
                                scope.launch {
                                    when (val result = appContainer.chatRepository.createAnnouncement(chatRoomId, text, true)) {
                                        is NetworkResult.Success -> {
                                            announcementText = ""
                                            Toast.makeText(context, "Kulüp duyurusu gönderildi.", Toast.LENGTH_SHORT).show()
                                        }
                                        is NetworkResult.Error -> Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                                        NetworkResult.Loading -> Unit
                                    }
                                    isSendingAnnouncement = false
                                }
                            }
                        }
                    )
                }
                if (club.canManageMembers) {
                    ClubManagementCard(
                        pendingRequests = pendingRequests,
                        busyRequestId = busyRequestId,
                        onApprove = { request ->
                            busyRequestId = request.id
                            viewModel.approveClubJoinRequest(club.id, request.id) { result ->
                                busyRequestId = null
                                result.fold(
                                    onSuccess = { updated ->
                                        pendingRequests = updated.pendingJoinRequests
                                        viewModel.loadClubDetail(club.id)
                                        Toast.makeText(context, "Üyelik isteği onaylandı.", Toast.LENGTH_SHORT).show()
                                    },
                                    onFailure = { Toast.makeText(context, it.message ?: "Onaylanamadı.", Toast.LENGTH_SHORT).show() }
                                )
                            }
                        },
                        onReject = { request ->
                            busyRequestId = request.id
                            viewModel.rejectClubJoinRequest(club.id, request.id) { result ->
                                busyRequestId = null
                                result.fold(
                                    onSuccess = { updated ->
                                        pendingRequests = updated.pendingJoinRequests
                                        viewModel.loadClubDetail(club.id)
                                        Toast.makeText(context, "Üyelik isteği reddedildi.", Toast.LENGTH_SHORT).show()
                                    },
                                    onFailure = { Toast.makeText(context, it.message ?: "Reddedilemedi.", Toast.LENGTH_SHORT).show() }
                                )
                            }
                        }
                    )
                }
                ClubMembersCard(members = club.members, memberCount = club.memberCount)
            }
        }

        if (showJoinRequestDialog) {
            JoinClubRequestDialog(
                clubName = club.name,
                onDismiss = { showJoinRequestDialog = false },
                onSubmit = { message ->
                    showJoinRequestDialog = false
                    viewModel.requestClubMembership(club.id, message) { result ->
                        result.fold(
                            onSuccess = {
                                viewModel.loadClubDetail(club.id)
                                Toast.makeText(context, "Üyelik isteğin gönderildi.", Toast.LENGTH_SHORT).show()
                            },
                            onFailure = { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun CreateClubCard(onCreate: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Yeni kulüp", fontWeight = FontWeight.ExtraBold)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ad") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Açıklama") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = { isPrivate = false },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (!isPrivate) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text("Herkese açık")
                }
                FilledTonalButton(
                    onClick = { isPrivate = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isPrivate) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text("Özel")
                }
            }
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name.trim(), description.trim(), if (isPrivate) "Private" else "Public") },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Oluştur")
            }
        }
    }
}

@Composable
private fun JoinClubRequestDialog(
    clubName: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var message by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$clubName üyelik isteği") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kulüp yöneticilerine kısa bir tanıtım mesajı gönderebilirsin.")
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(240) },
                    label = { Text("Mesaj") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(message.trim()) }) {
                Text("İstek gönder")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        }
    )
}

@Composable
private fun ClubListCard(club: Club, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = club.avatarUrl,
                contentDescription = club.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
            )
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(club.name, fontWeight = FontWeight.ExtraBold)
                Text(club.description, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${club.followerCount} takipçi • ${club.memberCount} üye", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ClubProToolsCard(
    premiumSummary: ClubPremiumSummary?,
    chatRoomId: String?,
    announcementText: String,
    isSendingAnnouncement: Boolean,
    onAnnouncementTextChange: (String) -> Unit,
    onOpenPremium: () -> Unit,
    onSendAnnouncement: () -> Unit
) {
    val canBulkAnnouncement = clubEntitlementEnabled(premiumSummary, "club.bulk_announcement")
    val canPolls = clubEntitlementEnabled(premiumSummary, "club.polls")
    val canAlbum = clubEntitlementEnabled(premiumSummary, "club.album")

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.size(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Club Pro Araçları", fontWeight = FontWeight.ExtraBold)
                    Text(
                        premiumSummary?.currentPlan?.name ?: "Ücretsiz plan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ClubFeaturePill("Duyuru", canBulkAnnouncement, Modifier.weight(1f))
                ClubFeaturePill("Anket", canPolls, Modifier.weight(1f))
                ClubFeaturePill("Albüm", canAlbum, Modifier.weight(1f))
            }

            OutlinedTextField(
                value = announcementText,
                onValueChange = onAnnouncementTextChange,
                enabled = canBulkAnnouncement && chatRoomId != null && !isSendingAnnouncement,
                label = { Text("Kulüp duyurusu") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = if (canBulkAnnouncement) onSendAnnouncement else onOpenPremium,
                enabled = (canBulkAnnouncement && chatRoomId != null && announcementText.isNotBlank() && !isSendingAnnouncement) || !canBulkAnnouncement,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(if (canBulkAnnouncement) Icons.Default.Chat else Icons.Default.Star, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(if (canBulkAnnouncement) "Sabit Duyuru Gönder" else "Club Pro'ya Geç")
            }
        }
    }
}

@Composable
private fun ClubFeaturePill(label: String, enabled: Boolean, modifier: Modifier = Modifier) {
    val color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (enabled) Icons.Default.Check else Icons.Default.Close,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.size(6.dp))
            Text(label, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}

private fun clubEntitlementEnabled(summary: ClubPremiumSummary?, code: String): Boolean {
    val value = summary?.entitlements?.get(code) ?: return false
    return value == true || value.toString().equals("true", ignoreCase = true)
}

@Composable
private fun ClubManagementCard(
    pendingRequests: List<ClubJoinRequest>,
    busyRequestId: String?,
    onApprove: (ClubJoinRequest) -> Unit,
    onReject: (ClubJoinRequest) -> Unit
) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Üyelik yönetimi", fontWeight = FontWeight.ExtraBold)
            if (pendingRequests.isEmpty()) {
                Text("Bekleyen üyelik isteği yok.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                pendingRequests.forEach { request ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AsyncImage(
                            model = request.avatarUrl,
                            contentDescription = request.fullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(request.fullName, fontWeight = FontWeight.Bold)
                            request.message?.takeIf { it.isNotBlank() }?.let {
                                Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(request.requestedAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(enabled = busyRequestId != request.id, onClick = { onApprove(request) }) {
                            Icon(Icons.Default.Check, contentDescription = "Onayla", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(enabled = busyRequestId != request.id, onClick = { onReject(request) }) {
                            Icon(Icons.Default.Close, contentDescription = "Reddet", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClubMembersCard(members: List<ClubMember>, memberCount: Int) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Üyeler ($memberCount)", fontWeight = FontWeight.ExtraBold)
            if (members.isEmpty()) {
                Text("Üye listesi henüz yüklenmedi.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                members.take(12).forEach { member ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AsyncImage(
                            model = member.avatarUrl,
                            contentDescription = member.fullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(member.fullName, fontWeight = FontWeight.Bold)
                            Text(member.role, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (members.size > 12) {
                    Text("+${members.size - 12} üye daha", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
