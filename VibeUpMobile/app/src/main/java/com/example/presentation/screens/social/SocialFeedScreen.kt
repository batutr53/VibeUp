package com.example.presentation.screens.social

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.domain.model.Story
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.isCompactWidth
import com.example.ui.theme.responsiveHorizontalPadding
import kotlinx.coroutines.launch

private data class FeedScopeOption(val key: String, val label: String, val description: String)

private val feedScopes = listOf(
    FeedScopeOption("everyone", "Herkes", "Görünür tüm paylaşımlar"),
    FeedScopeOption("friends", "Arkadaşlarım", "Karşılıklı takipler")
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SocialFeedScreen(
    viewModel: AppViewModel,
    onPostClick: (String) -> Unit,
    onStoryClick: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onSharePost: (String) -> Unit,
    onCreatePost: () -> Unit,
    onCreateStory: () -> Unit
) {
    val context = LocalContext.current
    val stories by viewModel.stories.collectAsState()
    val storyFeedGroups by viewModel.storyFeedGroups.collectAsState()
    var selectedScope by remember { mutableStateOf(feedScopes.first()) }
    var posts by remember(selectedScope.key) { mutableStateOf<List<SocialPost>>(emptyList()) }
    var page by remember(selectedScope.key) { mutableIntStateOf(1) }
    var hasNextPage by remember(selectedScope.key) { mutableStateOf(true) }
    var isLoading by remember(selectedScope.key) { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var error by remember(selectedScope.key) { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val compact = isCompactWidth()
    val horizontalPadding = responsiveHorizontalPadding()

    fun load(reset: Boolean) {
        scope.launch {
            if (reset) {
                page = 1
                hasNextPage = true
                isRefreshing = true
            } else if (!hasNextPage || isLoading) {
                return@launch
            }
            isLoading = true
            val targetPage = if (reset) 1 else page + 1
            viewModel.getSocialFeed(selectedScope.key, targetPage, 12).fold(
                onSuccess = { loaded ->
                    posts = if (reset) loaded else (posts + loaded).distinctBy { it.id }
                    page = targetPage
                    hasNextPage = loaded.size >= 12
                    error = null
                },
                onFailure = { error = it.message ?: "Akış yüklenemedi." }
            )
            isLoading = false
            isRefreshing = false
        }
    }

    LaunchedEffect(selectedScope.key) {
        load(reset = true)
        viewModel.refreshSocial()
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= listState.layoutInfo.totalItemsCount - 4
        }
    }
    LaunchedEffect(shouldLoadMore, selectedScope.key, hasNextPage, isLoading) {
        if (shouldLoadMore && hasNextPage && !isLoading) load(reset = false)
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = horizontalPadding, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Sosyal Akış", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(selectedScope.description, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!compact) {
                        FeedActionButtons(onCreateStory = onCreateStory, onCreatePost = onCreatePost)
                    }
                }
                if (compact) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FeedActionButtons(onCreateStory = onCreateStory, onCreatePost = onCreatePost)
                    }
                }
                Spacer(Modifier.height(12.dp))
                FeedScopeTabs(selected = selectedScope, onSelected = { selectedScope = it })
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { load(reset = true) },
            modifier = Modifier.padding(padding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GroupedStoryBar(
                        groups = storyFeedGroups,
                        isLoading = isLoading && storyFeedGroups.isEmpty(),
                        onCreateStory = onCreateStory,
                        onGroupClick = { group ->
                            viewModel.setActiveStoryGroup(group)
                            group.stories.firstOrNull()?.id?.let(onStoryClick)
                        },
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                when {
                    error != null && posts.isEmpty() -> item {
                        SocialFeedEmptyState(
                            title = "Akış alınamadı",
                            description = error.orEmpty(),
                            action = "Tekrar dene",
                            onAction = { load(reset = true) }
                        )
                    }
                    posts.isEmpty() && isLoading -> items(4) {
                        SocialFeedSkeleton()
                    }
                    posts.isEmpty() -> item {
                        SocialFeedEmptyState(
                            title = if (selectedScope.key == "friends") "Arkadaşlarından gönderi yok" else "Henüz görünür gönderi yok",
                            description = "Paylaşım yapıldığında burada listelenecek.",
                            action = "İlk gönderiyi paylaş",
                            onAction = onCreatePost
                        )
                    }
                    else -> items(posts, key = { it.id }) { post ->
                        SocialFeedPostCard(
                            post = post,
                            onPostClick = { onPostClick(post.id) },
                            onAuthorClick = { onAuthorClick(post.authorUserId) },
                            onLike = {
                                posts = posts.map {
                                    if (it.id == post.id) it.copy(
                                        isLikedByCurrentUser = !it.isLikedByCurrentUser,
                                        likeCount = it.likeCount + if (it.isLikedByCurrentUser) -1 else 1
                                    ) else it
                                }
                                viewModel.togglePostLike(post)
                            },
                            onSave = {
                                val nextSaved = !post.isSavedByCurrentUser
                                posts = posts.map {
                                    if (it.id == post.id) it.copy(
                                        isSavedByCurrentUser = nextSaved,
                                        saveCount = (it.saveCount + if (nextSaved) 1 else -1).coerceAtLeast(0)
                                    ) else it
                                }
                                viewModel.togglePostSave(post) { result ->
                                    result.onFailure { Toast.makeText(context, it.message ?: "Kaydedilemedi.", Toast.LENGTH_SHORT).show() }
                                }
                            },
                            onShare = { onSharePost(post.id) }
                        )
                    }
                }

                if (isLoading && posts.isNotEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedActionButtons(
    onCreateStory: () -> Unit,
    onCreatePost: () -> Unit
) {
    FilledTonalButton(onClick = onCreateStory, shape = RoundedCornerShape(14.dp)) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text("Hikaye", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Spacer(Modifier.width(8.dp))
    Button(onClick = onCreatePost, shape = RoundedCornerShape(14.dp)) {
        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text("Post", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun FeedScopeTabs(selected: FeedScopeOption, onSelected: (FeedScopeOption) -> Unit) {
    val compact = isCompactWidth()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        feedScopes.forEach { option ->
            val isSelected = option.key == selected.key
            Surface(
                onClick = { onSelected(option) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f),
                contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                shadowElevation = if (isSelected) 2.dp else 0.dp,
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (option.key == "friends") Icons.Default.Groups else Icons.Default.DynamicFeed, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (compact && option.key == "friends") "Arkadaş" else option.label,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StoryRail(stories: List<Story>, onStoryClick: (String) -> Unit, modifier: Modifier = Modifier) {
    val horizontalPadding = responsiveHorizontalPadding()
    Column(modifier = modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = horizontalPadding), verticalAlignment = Alignment.CenterVertically) {
            Text("Hikayeler", fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Text("${stories.size} aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(10.dp))
        if (stories.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding)
            ) {
                Text("Şu anda aktif hikaye yok.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyRow(contentPadding = PaddingValues(horizontal = horizontalPadding), horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                items(stories, key = { it.id }) { story ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(76.dp).clickable { onStoryClick(story.id) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)), CircleShape)
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = story.authorAvatarUrl ?: story.mediaUrl,
                                contentDescription = story.authorFullName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(story.authorFullName.substringBefore(" "), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialFeedPostCard(
    post: SocialPost,
    onPostClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                AsyncImage(
                    model = post.authorAvatarUrl,
                    contentDescription = post.authorFullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).clickable { onAuthorClick() }
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).clickable { onAuthorClick() }) {
                    Text(post.authorFullName, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${post.createdAt} • ${visibilityLabel(post.visibility)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Send, contentDescription = "Paylaş")
                }
            }

            if (post.media.isNotEmpty()) {
                SocialMediaCarousel(
                    media = post.media,
                    modifier = Modifier.fillMaxWidth().clickable { onPostClick() }
                )
            }

            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onLike) {
                        Icon(
                            if (post.isLikedByCurrentUser) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Beğen",
                            tint = if (post.isLikedByCurrentUser) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onPostClick) {
                        Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Yorumlar")
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "Sohbette paylaş")
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onSave) {
                        Icon(
                            if (post.isSavedByCurrentUser) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Kaydet",
                            tint = if (post.isSavedByCurrentUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Text("${post.likeCount} beğeni", fontWeight = FontWeight.ExtraBold)
                if (post.text.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = post.text,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { onPostClick() }
                    )
                }
                if (post.eventTitle != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(post.eventTitle, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    "${post.commentCount} yorumu gör",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable { onPostClick() }
                )
            }
        }
    }
}

@Composable
private fun SocialFeedSkeleton() {
    Card(
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape))
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.width(140.dp).height(12.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(999.dp)))
                    Box(Modifier.width(90.dp).height(10.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(999.dp)))
                }
            }
            Box(Modifier.fillMaxWidth().height(250.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp)))
        }
    }
}

@Composable
private fun SocialFeedEmptyState(title: String, description: String, action: String, onAction: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().padding(18.dp)
    ) {
        Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, fontWeight = FontWeight.ExtraBold)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(14.dp))
            OutlinedButton(onClick = onAction, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)) {
                Text(action, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun visibilityLabel(value: String): String = when (value.lowercase()) {
    "public" -> "Herkes"
    "followers" -> "Takipçiler"
    "friends" -> "Arkadaşlar"
    "private" -> "Sadece ben"
    else -> value
}
