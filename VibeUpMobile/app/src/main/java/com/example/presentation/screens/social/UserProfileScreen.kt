package com.example.presentation.screens.social

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.rememberCoroutineScope
import coil.compose.AsyncImage
import com.example.domain.model.Badge
import com.example.domain.model.Club
import com.example.domain.model.Event
import com.example.domain.model.ProfileDetail
import com.example.domain.model.ProfileEventsSection
import com.example.domain.model.ProfileMutualSummary
import com.example.domain.model.SocialPost
import com.example.domain.model.StoryFeedGroup
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.isCompactWidth
import com.example.ui.theme.responsiveHeroHeight
import com.example.ui.theme.responsiveHorizontalPadding
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UserProfileScreen(
    viewModel: AppViewModel,
    userId: String,
    onBackClick: () -> Unit,
    onOpenChat: (String) -> Unit = {},
    onReportUser: (String) -> Unit = {},
    onStoryClick: (String) -> Unit = {},
    onOpenConnections: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storyFeedGroups by viewModel.storyFeedGroups.collectAsState()
    var profile by remember(userId) { mutableStateOf<ProfileDetail?>(null) }
    var posts by remember(userId) { mutableStateOf<List<SocialPost>>(emptyList()) }
    var eventsSection by remember(userId) { mutableStateOf<ProfileEventsSection?>(null) }
    var clubs by remember(userId) { mutableStateOf<List<Club>>(emptyList()) }
    var badges by remember(userId) { mutableStateOf<List<Badge>>(emptyList()) }
    var selectedTab by remember(userId) { mutableStateOf("Gönderiler") }
    var error by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var postsLoading by remember { mutableStateOf(false) }
    var eventsLoading by remember { mutableStateOf(false) }
    var clubsLoading by remember { mutableStateOf(false) }
    var badgesLoading by remember { mutableStateOf(false) }

    fun reload() {
        isLoading = true
        eventsSection = null
        clubs = emptyList()
        badges = emptyList()
    }

    LaunchedEffect(userId, isLoading) {
        if (!isLoading) return@LaunchedEffect
        viewModel.getProfileDetail(userId).fold(
            onSuccess = {
                profile = it
                error = null
                isLoading = false
                if (it.permissions.canViewPosts && !it.isBlockedByCurrentUser && !it.hasBlockedCurrentUser) {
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

    LaunchedEffect(userId, selectedTab, profile?.userId) {
        val current = profile ?: return@LaunchedEffect
        when (selectedTab) {
            "Etkinlikler" -> if (eventsSection == null && current.permissions.canViewJoinedEvents && !eventsLoading) {
                eventsLoading = true
                viewModel.getProfileEvents(userId).fold(
                    onSuccess = { eventsSection = it },
                    onFailure = { eventsSection = ProfileEventsSection() }
                )
                eventsLoading = false
            }
            "Kulüpler" -> if (clubs.isEmpty() && !clubsLoading) {
                clubsLoading = true
                viewModel.getProfileClubs(userId).fold(
                    onSuccess = { clubs = it },
                    onFailure = { clubs = emptyList() }
                )
                clubsLoading = false
            }
            "Rozetler" -> if (badges.isEmpty() && current.permissions.canViewBadges && !badgesLoading) {
                badgesLoading = true
                viewModel.getProfileBadges(userId).fold(
                    onSuccess = { badges = it },
                    onFailure = { badges = emptyList() }
                )
                badgesLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(profile?.fullName ?: "Profil", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (!profile?.shareUrl.isNullOrBlank()) {
                        IconButton(onClick = {
                            val shareUrl = profile?.shareUrl.orEmpty()
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareUrl)
                            }
                            context.startActivity(Intent.createChooser(intent, "Profili paylaş"))
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Paylaş")
                        }
                    }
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
            error != null -> Box(Modifier.padding(padding).fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(10.dp))
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }
            profile != null -> PublicProfileContent(
                modifier = Modifier.padding(padding),
                profile = profile!!,
                posts = posts,
                eventsSection = eventsSection,
                clubs = clubs,
                badges = badges,
                selectedTab = selectedTab,
                postsLoading = postsLoading,
                eventsLoading = eventsLoading,
                clubsLoading = clubsLoading,
                badgesLoading = badgesLoading,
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
                onCancelFollowRequest = {
                    viewModel.cancelFollowRequest(userId) { result ->
                        result.fold(
                            onSuccess = {
                                Toast.makeText(context, "Takip isteği iptal edildi.", Toast.LENGTH_SHORT).show()
                                reload()
                            },
                            onFailure = { Toast.makeText(context, it.message ?: "İşlem başarısız.", Toast.LENGTH_SHORT).show() }
                        )
                    }
                },
                onAcceptFollowRequest = {
                    scope.launch {
                        viewModel.getFollowRequests().fold(
                            onSuccess = { requests ->
                                val request = requests.firstOrNull { it.followerUserId == userId }
                                if (request == null) {
                                    Toast.makeText(context, "Takip isteği bulunamadı.", Toast.LENGTH_SHORT).show()
                                    return@launch
                                }
                                viewModel.acceptFollowRequest(request.id) { result ->
                                    result.fold(
                                        onSuccess = {
                                            Toast.makeText(context, "Takip isteği kabul edildi.", Toast.LENGTH_SHORT).show()
                                            reload()
                                        },
                                        onFailure = { Toast.makeText(context, it.message ?: "İşlem başarısız.", Toast.LENGTH_SHORT).show() }
                                    )
                                }
                            },
                            onFailure = { Toast.makeText(context, it.message ?: "İstekler alınamadı.", Toast.LENGTH_SHORT).show() }
                        )
                    }
                },
                onRejectFollowRequest = {
                    scope.launch {
                        viewModel.getFollowRequests().fold(
                            onSuccess = { requests ->
                                val request = requests.firstOrNull { it.followerUserId == userId }
                                if (request == null) {
                                    Toast.makeText(context, "Takip isteği bulunamadı.", Toast.LENGTH_SHORT).show()
                                    return@launch
                                }
                                viewModel.rejectFollowRequest(request.id) { result ->
                                    result.fold(
                                        onSuccess = {
                                            Toast.makeText(context, "Takip isteği reddedildi.", Toast.LENGTH_SHORT).show()
                                            reload()
                                        },
                                        onFailure = { Toast.makeText(context, it.message ?: "İşlem başarısız.", Toast.LENGTH_SHORT).show() }
                                    )
                                }
                            },
                            onFailure = { Toast.makeText(context, it.message ?: "İstekler alınamadı.", Toast.LENGTH_SHORT).show() }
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
                },
                feedStoryGroup = storyFeedGroups.find { it.userId == userId },
                onStoryClick = { storyId -> onStoryClick(storyId) },
                onOpenStories = {
                    scope.launch {
                        viewModel.openUserStories(userId).fold(
                            onSuccess = { storyId -> storyId?.let(onStoryClick) },
                            onFailure = { Toast.makeText(context, it.message ?: "Hikayeler açılamadı.", Toast.LENGTH_SHORT).show() }
                        )
                    }
                },
                onOpenConnections = { mode -> onOpenConnections(userId, mode) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicProfileContent(
    modifier: Modifier,
    profile: ProfileDetail,
    posts: List<SocialPost>,
    eventsSection: ProfileEventsSection?,
    clubs: List<Club>,
    badges: List<Badge>,
    selectedTab: String,
    postsLoading: Boolean,
    eventsLoading: Boolean,
    clubsLoading: Boolean,
    badgesLoading: Boolean,
    onTabSelected: (String) -> Unit,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onCancelFollowRequest: () -> Unit,
    onAcceptFollowRequest: () -> Unit,
    onRejectFollowRequest: () -> Unit,
    onBlock: () -> Unit,
    onMessage: () -> Unit,
    feedStoryGroup: StoryFeedGroup? = null,
    onStoryClick: (String) -> Unit = {},
    onOpenStories: () -> Unit = {},
    onOpenConnections: (String) -> Unit = {}
) {
    val compact = isCompactWidth()
    val horizontalPadding = responsiveHorizontalPadding()
    val stats = profile.stats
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
            if (profile.coverImageUrl.isNotBlank() && profile.canViewProfile) {
                AsyncImage(
                    model = profile.coverImageUrl,
                    contentDescription = profile.fullName,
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
                    val hasActiveStory = stats.storiesCount > 0
                    val hasUnviewedStory = feedStoryGroup?.hasUnviewedStory ?: false
                    StoryAvatarRing(
                        imageUrl = profile.profileImageUrl,
                        hasActiveStory = hasActiveStory,
                        hasUnviewedStory = hasUnviewedStory,
                        size = if (compact) 76.dp else 92.dp,
                        contentDescription = profile.fullName,
                        onClick = if (profile.permissions.canViewStories && hasActiveStory) onOpenStories else null
                    )
                    Spacer(Modifier.width(if (compact) 12.dp else 18.dp))
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                        ProfileStat("Gönderi", stats.postsCount.toString())
                        ProfileStat("Takipçi", stats.followersCount.toString()) { onOpenConnections("followers") }
                        ProfileStat("Takip", stats.followingCount.toString()) { onOpenConnections("following") }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(profile.fullName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (profile.username.isNotBlank()) {
                    Text("@${profile.username}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(relationshipLabel(profile.relationshipStatus), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }

        if (profile.isBlockedByCurrentUser || profile.hasBlockedCurrentUser) {
            RestrictedProfileMessage("Engel ilişkisi nedeniyle bu profil içeriği gösterilmiyor.")
            return
        }

        if (!profile.canViewProfile) {
            RestrictedProfileMessage(profile.message ?: "Bu profil gizli. İçerikleri görmek için ilişki durumunuzun uygun olması gerekiyor.")
            ProfileActionButtons(
                profile = profile,
                horizontalPadding = horizontalPadding,
                onFollow = onFollow,
                onUnfollow = onUnfollow,
                onCancelFollowRequest = onCancelFollowRequest,
                onAcceptFollowRequest = onAcceptFollowRequest,
                onRejectFollowRequest = onRejectFollowRequest,
                onBlock = onBlock,
                onMessage = onMessage
            )
            return
        }

        if (profile.permissions.canViewMutualFriends && profile.mutual.friendsCount > 0) {
            MutualFriendsBanner(mutual = profile.mutual, modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 12.dp))
        }

        ProfileActionButtons(
            profile = profile,
            horizontalPadding = horizontalPadding,
            onFollow = onFollow,
            onUnfollow = onUnfollow,
            onCancelFollowRequest = onCancelFollowRequest,
            onAcceptFollowRequest = onAcceptFollowRequest,
            onRejectFollowRequest = onRejectFollowRequest,
            onBlock = onBlock,
            onMessage = onMessage
        )

        PublicProfileTabs(selected = selectedTab, onSelected = onTabSelected)
        when (selectedTab) {
            "Gönderiler" -> {
                if (profile.permissions.canViewPosts) {
                    PublicProfilePosts(posts = posts, isLoading = postsLoading)
                } else {
                    RestrictedProfileMessage("Gönderiler gizli.")
                }
            }
            "Hikayeler" -> {
                if (profile.permissions.canViewStories) {
                    PublicProfileStories(profile = profile)
                } else {
                    RestrictedProfileMessage("Hikayeler gizli.")
                }
            }
            "Etkinlikler" -> {
                if (profile.permissions.canViewJoinedEvents || profile.permissions.canViewCreatedEvents) {
                    PublicProfileEvents(section = eventsSection, isLoading = eventsLoading)
                } else {
                    RestrictedProfileMessage("Etkinlikler gizli.")
                }
            }
            "Kulüpler" -> PublicProfileClubs(clubs = clubs, isLoading = clubsLoading)
            "Rozetler" -> {
                if (profile.permissions.canViewBadges) {
                    PublicProfileBadges(badges = badges, isLoading = badgesLoading)
                } else {
                    RestrictedProfileMessage("Rozetler gizli.")
                }
            }
            else -> PublicProfileAbout(profile = profile)
        }
        Spacer(Modifier.height(96.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileActionButtons(
    profile: ProfileDetail,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onCancelFollowRequest: () -> Unit,
    onAcceptFollowRequest: () -> Unit,
    onRejectFollowRequest: () -> Unit,
    onBlock: () -> Unit,
    onMessage: () -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val status = normalizeRelationshipStatus(profile.relationshipStatus)
        when (status) {
            "Friends", "Friend" -> {
                Button(onClick = onUnfollow, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(8.dp)) {
                    Text("Arkadaşsınız", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            "Following" -> {
                Button(
                    onClick = onUnfollow,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                ) { Text("Takibi bırak", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            "RequestedByMe", "Requested" -> {
                FilledTonalButton(onClick = onCancelFollowRequest, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(8.dp)) {
                    Text("İsteği iptal et", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            "RequestedMe" -> {
                Button(onClick = onAcceptFollowRequest, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(8.dp)) {
                    Text("Kabul et", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(onClick = onRejectFollowRequest, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(8.dp)) {
                    Text("Reddet", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            "BlockedByMe", "Blocked" -> {
                FilledTonalButton(onClick = {}, enabled = false, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(8.dp)) {
                    Text("Engelledin", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            "BlockedMe" -> {
                FilledTonalButton(onClick = {}, enabled = false, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(8.dp)) {
                    Text("Profil kısıtlı", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            else -> {
                if (profile.permissions.canFollow) {
                    Button(onClick = onFollow, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(8.dp)) {
                        Text(if (status == "FollowedBy" || status == "Follower") "Geri takip et" else "Takip et", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        FilledTonalButton(
            onClick = onMessage,
            enabled = profile.permissions.canMessage,
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            )
        ) {
            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Mesaj", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (profile.permissions.canBlock) {
            IconButton(
                onClick = onBlock,
                modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(8.dp))
            ) {
                Icon(Icons.Default.Block, contentDescription = "Engelle", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun MutualFriendsBanner(mutual: ProfileMutualSummary, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                mutual.friendsPreview.take(3).forEach { friend ->
                    AsyncImage(
                        model = friend.profileImageUrl,
                        contentDescription = friend.fullName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${mutual.friendsCount} ortak arkadaş", fontWeight = FontWeight.Bold)
                if (mutual.eventsCount > 0 || mutual.clubsCount > 0) {
                    Text(
                        buildString {
                            if (mutual.eventsCount > 0) append("${mutual.eventsCount} ortak etkinlik")
                            if (mutual.eventsCount > 0 && mutual.clubsCount > 0) append(" • ")
                            if (mutual.clubsCount > 0) append("${mutual.clubsCount} ortak kulüp")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStat(title: String, value: String, onClick: (() -> Unit)? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PublicProfileTabs(selected: String, onSelected: (String) -> Unit) {
    val tabs = listOf(
        "Gönderiler" to Icons.Default.GridOn,
        "Etkinlikler" to Icons.Default.CalendarMonth,
        "Kulüpler" to Icons.Default.Groups,
        "Rozetler" to Icons.Default.EmojiEvents,
        "Hikayeler" to Icons.Default.AutoStories,
        "Hakkında" to Icons.Default.Info
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEach { (label, icon) ->
            val isSelected = selected == label
            Surface(
                onClick = { onSelected(label) },
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.height(44.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(label, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PublicProfilePosts(posts: List<SocialPost>, isLoading: Boolean) {
    Spacer(Modifier.height(14.dp))
    when {
        isLoading -> Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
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
private fun PublicProfileStories(profile: ProfileDetail) {
    Spacer(Modifier.height(14.dp))
    Card(
        shape = RoundedCornerShape(8.dp),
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
                    model = profile.profileImageUrl,
                    contentDescription = profile.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${profile.stats.storiesCount} aktif hikaye", fontWeight = FontWeight.ExtraBold)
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
private fun PublicProfileEvents(section: ProfileEventsSection?, isLoading: Boolean) {
    Spacer(Modifier.height(14.dp))
    when {
        isLoading -> Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        section == null -> RestrictedProfileMessage("Etkinlikler yüklenemedi.")
        section.upcomingJoined.isEmpty() && section.pastJoined.isEmpty() && section.created.isEmpty() ->
            RestrictedProfileMessage("Görünür etkinlik bulunmuyor.")
        else -> Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (section.created.isNotEmpty()) {
                Text("Oluşturduğu", fontWeight = FontWeight.ExtraBold)
                section.created.forEach { PublicProfileEventRow(it) }
            }
            if (section.upcomingJoined.isNotEmpty()) {
                Text("Yaklaşan", fontWeight = FontWeight.ExtraBold)
                section.upcomingJoined.forEach { PublicProfileEventRow(it) }
            }
            if (section.pastJoined.isNotEmpty()) {
                Text("Geçmiş", fontWeight = FontWeight.ExtraBold)
                section.pastJoined.take(5).forEach { PublicProfileEventRow(it) }
            }
        }
    }
}

@Composable
private fun PublicProfileEventRow(event: Event) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(event.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${event.district}, ${event.city} • ${event.startDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PublicProfileClubs(clubs: List<Club>, isLoading: Boolean) {
    Spacer(Modifier.height(14.dp))
    when {
        isLoading -> Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        clubs.isEmpty() -> RestrictedProfileMessage("Görünür kulüp bulunmuyor.")
        else -> Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            clubs.forEach { club ->
                Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = club.avatarUrl,
                            contentDescription = club.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(club.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${club.memberCount} üye", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicProfileBadges(badges: List<Badge>, isLoading: Boolean) {
    Spacer(Modifier.height(14.dp))
    when {
        isLoading -> Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        badges.isEmpty() -> RestrictedProfileMessage("Henüz kazanılmış rozet yok.")
        else -> Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            badges.filter { it.isEarned }.forEach { badge ->
                Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(badge.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(badge.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicProfileAbout(profile: ProfileDetail) {
    Spacer(Modifier.height(14.dp))
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Hakkında", fontWeight = FontWeight.ExtraBold)
            Text(profile.bio.ifBlank { "Henüz bio eklenmemiş." }, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (profile.city.isNotBlank()) {
                Text("${profile.city}${if (profile.district.isNotBlank()) " / ${profile.district}" else ""}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (profile.interests.isNotEmpty()) {
                Text(
                    profile.interests.joinToString(" • "),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                "${profile.stats.friendsCount} arkadaş • ${profile.stats.joinedEventsCount} katılım • ${profile.stats.createdEventsCount} etkinlik",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (profile.trustScoreLabel != null) {
                Text("Güven: ${profile.trustScoreLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

private fun normalizeRelationshipStatus(value: String): String = when (value) {
    "Friend" -> "Friends"
    "Requested" -> "RequestedByMe"
    "Follower" -> "FollowedBy"
    "Blocked" -> "BlockedByMe"
    "BlockedByUser" -> "BlockedMe"
    else -> value
}

private fun relationshipLabel(value: String): String = when (normalizeRelationshipStatus(value)) {
    "Friends" -> "Arkadaşsınız"
    "Following" -> "Takip ediyorsun"
    "RequestedByMe" -> "İstek gönderildi"
    "RequestedMe" -> "Sana istek gönderdi"
    "FollowedBy" -> "Seni takip ediyor"
    "BlockedByMe" -> "Engelledin"
    "BlockedMe" -> "Seni engelledi"
    else -> if (value == "Self") "Profilin" else "Profil"
}

@Composable
private fun ProfileMetric(title: String, value: String, modifier: Modifier) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = modifier) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RestrictedProfileMessage(text: String) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth().padding(16.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(10.dp))
            Text(text, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
        }
    }
}
