package com.example.presentation.screens.social

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.User
import com.example.presentation.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    viewModel: AppViewModel,
    userId: String,
    onBackClick: () -> Unit,
    onOpenChat: (String) -> Unit = {},
    onReportUser: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var user by remember(userId) { mutableStateOf<User?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    fun reload() {
        isLoading = true
    }

    LaunchedEffect(userId, isLoading) {
        if (!isLoading) return@LaunchedEffect
        viewModel.getUserProfile(userId).fold(
            onSuccess = {
                user = it
                error = null
                isLoading = false
            },
            onFailure = {
                error = it.message ?: "Profil alınamadı."
                isLoading = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(user?.fullName ?: "Profil", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri") } },
                actions = {
                    IconButton(onClick = { onReportUser(userId) }) {
                        Icon(Icons.Default.Flag, contentDescription = "Şikayet et")
                    }
                }
            )
        }
    ) { padding ->
        when {
            isLoading -> Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Box(Modifier.padding(padding).fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(10.dp))
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }
            user != null -> PublicProfileContent(
                modifier = Modifier.padding(padding),
                user = user!!,
                onFollow = {
                    viewModel.followUser(userId) { result ->
                        result.fold(
                            onSuccess = {
                                Toast.makeText(context, "İlişki durumu güncellendi.", Toast.LENGTH_SHORT).show()
                                reload()
                            },
                            onFailure = { Toast.makeText(context, it.message ?: "İşlem başarısız.", Toast.LENGTH_SHORT).show() }
                        )
                    }
                },
                onUnfollow = {
                    viewModel.unfollowUser(userId) { result ->
                        result.fold(
                            onSuccess = {
                                Toast.makeText(context, "Takip bırakıldı.", Toast.LENGTH_SHORT).show()
                                reload()
                            },
                            onFailure = { Toast.makeText(context, it.message ?: "İşlem başarısız.", Toast.LENGTH_SHORT).show() }
                        )
                    }
                },
                onBlock = {
                    viewModel.blockUser(userId) { result ->
                        result.fold(
                            onSuccess = {
                                Toast.makeText(context, "Kullanıcı engellendi.", Toast.LENGTH_SHORT).show()
                                reload()
                            },
                            onFailure = { Toast.makeText(context, it.message ?: "Engellenemedi.", Toast.LENGTH_SHORT).show() }
                        )
                    }
                },
                onMessage = {
                    viewModel.openDirectChat(userId) { result ->
                        result.fold(
                            onSuccess = { onOpenChat(it.id) },
                            onFailure = { Toast.makeText(context, it.message ?: "Sohbet açılamadı.", Toast.LENGTH_SHORT).show() }
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun PublicProfileContent(
    modifier: Modifier,
    user: User,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onBlock: () -> Unit,
    onMessage: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(MaterialTheme.colorScheme.surface)
        ) {
            if (user.coverImageUrl.isNotBlank() && user.canViewFullProfile) {
                AsyncImage(
                    model = user.coverImageUrl,
                    contentDescription = user.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AsyncImage(
                    model = user.avatarUrl,
                    contentDescription = user.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(92.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(Modifier.height(12.dp))
                Text(user.fullName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text(user.relationshipStatus, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }

        if (user.isBlockedByCurrentUser || user.hasBlockedCurrentUser) {
            RestrictedProfileMessage("Engel ilişkisi nedeniyle bu profil içeriği gösterilmiyor.")
            return
        }

        if (!user.canViewFullProfile) {
            RestrictedProfileMessage("Bu profil gizli. İçerikleri görmek için ilişki durumunuzun uygun olması gerekiyor.")
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileMetric("Takipçi", user.followerCount.toString(), Modifier.weight(1f))
            ProfileMetric("Takip", user.followingCount.toString(), Modifier.weight(1f))
            ProfileMetric("Arkadaş", user.friendCount.toString(), Modifier.weight(1f))
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val status = user.relationshipStatus
            when (status) {
                "Friend" -> {
                    Button(onClick = onUnfollow, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Arkadaşsınız") }
                }
                "Following" -> {
                    Button(onClick = onUnfollow, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Takibi bırak") }
                }
                "Requested" -> {
                    FilledTonalButton(onClick = {}, enabled = false, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("İstek gönderildi") }
                }
                else -> {
                    Button(onClick = onFollow, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Takip et") }
                }
            }
            FilledTonalButton(
                onClick = onMessage,
                enabled = user.canMessage,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mesaj")
            }
            IconButton(
                onClick = onBlock,
                modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(14.dp))
            ) {
                Icon(Icons.Default.Block, contentDescription = "Engelle", tint = MaterialTheme.colorScheme.error)
            }
        }

        if (user.canViewFullProfile) {
            Spacer(Modifier.height(18.dp))
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Hakkında", fontWeight = FontWeight.ExtraBold)
                    Text(user.bio.ifBlank { "Henüz bio eklenmemiş." }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (user.interests.isNotEmpty()) {
                        Text(
                            user.interests.joinToString(" • "),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun ProfileMetric(title: String, value: String, modifier: Modifier) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = modifier) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RestrictedProfileMessage(text: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth().padding(20.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(10.dp))
            Text(text, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
        }
    }
}
