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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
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
import com.example.domain.model.Club
import com.example.presentation.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClubsScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit,
    onClubClick: (String) -> Unit
) {
    val context = LocalContext.current
    val clubs by viewModel.clubs.collectAsState()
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
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.size(8.dp))
                    IconButton(
                        onClick = { showCreate = !showCreate },
                        modifier = Modifier.background(MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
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
                        onCreate = { name, description ->
                            viewModel.createClub(name, description) { result ->
                                result.fold(
                                    onSuccess = {
                                        showCreate = false
                                        viewModel.refreshClubs()
                                        Toast.makeText(context, "Kulüp oluşturuldu.", Toast.LENGTH_SHORT).show()
                                    },
                                    onFailure = {
                                        Toast.makeText(context, it.message ?: "Kulüp oluşturulamadı.", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    )
                }
            }
            if (clubs.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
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
    val currentUser by viewModel.currentUser.collectAsState()
    val clubs by viewModel.clubs.collectAsState()
    val club = clubs.firstOrNull { it.id == clubId }
    var clubPremiumPlan by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (club == null) viewModel.refreshClubs()
    }

    LaunchedEffect(club?.id, currentUser?.id) {
        val currentClub = club ?: return@LaunchedEffect
        val userId = currentUser?.id
        if (userId != null && currentClub.ownerUserId == userId) {
            viewModel.loadClubPremiumSummary(currentClub.id) { result ->
                result.onSuccess { clubPremiumPlan = it.currentPlan?.name ?: "Ücretsiz" }
            }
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
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            Box(Modifier.fillMaxWidth().height(210.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
                AsyncImage(
                    model = club.coverImageUrl,
                    contentDescription = club.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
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

            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(club.description.ifBlank { "Kulüp açıklaması henüz eklenmemiş." })
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            viewModel.toggleClubFollow(club) { result ->
                                result.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (club.isFollowedByCurrentUser) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                            contentColor = if (club.isFollowedByCurrentUser) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(if (club.isFollowedByCurrentUser) "Takibi bırak" else "Takip et")
                    }
                    FilledTonalButton(
                        onClick = {
                            viewModel.requestClubMembership(club.id) { result ->
                                result.fold(
                                    onSuccess = { Toast.makeText(context, "Üyelik işlemi gönderildi.", Toast.LENGTH_SHORT).show() },
                                    onFailure = { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    ) {
                        Text(if (club.isMember) "Üyesin" else "Üye ol")
                    }
                }
                club.chatRoomId?.let { chatRoomId ->
                    Button(
                        onClick = { onOpenChat(chatRoomId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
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
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (clubPremiumPlan != null) "Kulüp Premium • $clubPremiumPlan" else "Kulüp Premium Planları"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateClubCard(onCreate: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Yeni kulüp", fontWeight = FontWeight.ExtraBold)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ad") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Açıklama") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name.trim(), description.trim()) },
                shape = RoundedCornerShape(14.dp),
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
private fun ClubListCard(club: Club, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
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
