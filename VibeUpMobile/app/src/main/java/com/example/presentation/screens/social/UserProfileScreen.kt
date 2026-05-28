package com.example.presentation.screens.social

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.domain.model.SocialPost
import com.example.domain.model.User
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.isCompactWidth
import com.example.ui.theme.responsiveHeroHeight
import com.example.ui.theme.responsiveHorizontalPadding

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var posts by remember(userId) { mutableStateOf<List<SocialPost>>(emptyList()) }
    var selectedTab by remember(userId) { mutableStateOf("Gönderiler") }
    var error by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var postsLoading by remember { mutableStateOf(false) }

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
                if (it.canViewFullProfile && !it.isBlockedByCurrentUser && !it.hasBlockedCurrentUser) {
                    postsLoading = true
                    viewModel.getUserPosts(userId).fold(
                        onSuccess = { loadedPosts -> posts = loadedPosts },
                        onFailure = { posts = emptyList() }
                    )
                    postsLoading = false
                }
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
                posts = posts,
                selectedTab = selectedTab,
                postsLoading = postsLoading,
                onTabSelected = { selectedTab = it },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicProfileContent(
    modifier: Modifier,
    user: User,
    posts: List<SocialPost>,
    selectedTab: String,
    postsLoading: Boolean,
    onTabSelected: (String) -> Unit,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onBlock: () -> Unit,
    onMessage: () -> Unit
) {
    val compact = isCompactWidth()
    val horizontalPadding = responsiveHorizontalPadding()
    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(responsiveHeroHeight())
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
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontalPadding)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = user.avatarUrl,
                        contentDescription = user.fullName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (compact) 76.dp else 92.dp)
                            .border(
                                width = if (user.storyCount > 0) 3.dp else 0.dp,
                                brush = Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)),
                                shape = CircleShape
                            )
                            .padding(if (user.storyCount > 0) 4.dp else 0.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Spacer(Modifier.width(if (compact) 12.dp else 18.dp))
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                        ProfileStat("Gönderi", user.postCount.toString())
                        ProfileStat("Takipçi", user.followerCount.toString())
                        ProfileStat("Takip", user.followingCount.toString())
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(user.fullName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(relationshipLabel(user.relationshipStatus), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }

        if (user.isBlockedByCurrentUser || user.hasBlockedCurrentUser) {
            RestrictedProfileMessage("Engel ilişkisi nedeniyle bu profil içeriği gösterilmiyor.")
            return
        }

        if (!user.canViewFullProfile) {
            RestrictedProfileMessage("Bu profil gizli. İçerikleri görmek için ilişki durumunuzun uygun olması gerekiyor.")
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val status = user.relationshipStatus
            when (status) {
                "Friend" -> {
                    Button(onClick = onUnfollow, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(14.dp)) { Text("Arkadaşsınız", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                "Following" -> {
                    Button(
                        onClick = onUnfollow,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                    ) { Text("Takibi bırak", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                "Requested" -> {
                    FilledTonalButton(onClick = {}, enabled = false, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(14.dp)) { Text("İstek gönderildi", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                else -> {
                    Button(onClick = onFollow, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(14.dp)) { Text("Takip et", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
            FilledTonalButton(
                onClick = onMessage,
                enabled = user.canMessage,
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            ) {
                Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mesaj", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(
                onClick = onBlock,
                modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(14.dp))
            ) {
                Icon(Icons.Default.Block, contentDescription = "Engelle", tint = MaterialTheme.colorScheme.error)
            }
        }

        if (user.canViewFullProfile) {
            PublicProfileTabs(selected = selectedTab, onSelected = onTabSelected)
            if (selectedTab == "Gönderiler") {
                PublicProfilePosts(posts = posts, isLoading = postsLoading)
            } else if (selectedTab == "Hikayeler") {
                PublicProfileStories(user = user)
            } else {
                PublicProfileAbout(user = user)
            }
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun ProfileStat(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PublicProfileTabs(selected: String, onSelected: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        listOf("Gönderiler" to Icons.Default.GridOn, "Hikayeler" to Icons.Default.AutoStories, "Hakkında" to Icons.Default.Info).forEach { (label, icon) ->
            val isSelected = selected == label
            Surface(
                onClick = { onSelected(label) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(label, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PublicProfilePosts(posts: List<SocialPost>, isLoading: Boolean) {
    Spacer(Modifier.height(14.dp))
    when {
        isLoading -> Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        posts.isEmpty() -> RestrictedProfileMessage("Bu profilde henüz görünür gönderi yok.")
        else -> Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileMetric("Medya", posts.count { it.media.isNotEmpty() }.toString(), Modifier.weight(1f))
                ProfileMetric("Beğeni", posts.sumOf { it.likeCount }.toString(), Modifier.weight(1f))
                ProfileMetric("Yorum", posts.sumOf { it.commentCount }.toString(), Modifier.weight(1f))
            }
            ProfilePostGrid(posts = posts, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PublicProfileStories(user: User) {
    Spacer(Modifier.height(14.dp))
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(
                        Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)),
                        CircleShape
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = user.avatarUrl,
                    contentDescription = user.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${user.storyCount} aktif hikaye", fontWeight = FontWeight.ExtraBold)
                Text(
                    "Gizlilik kurallarına uygun görünür hikayeler burada öne çıkar.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PublicProfileAbout(user: User) {
    Spacer(Modifier.height(14.dp))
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
            Text("${user.friendCount} arkadaş • ${user.joinedEventCount} katılım • ${user.createdEventCount} etkinlik", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun relationshipLabel(value: String): String = when (value) {
    "Friend" -> "Arkadaşsınız"
    "Following" -> "Takip ediyorsun"
    "Requested" -> "İstek gönderildi"
    "Follower" -> "Seni takip ediyor"
    else -> "Profil"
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
