package com.example.presentation.screens.social

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.domain.model.PostComment
import com.example.domain.model.PostLikeUser
import com.example.domain.model.SocialPost
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.responsiveMediaHeight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    viewModel: AppViewModel,
    postId: String,
    onBackClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onSharePost: (String) -> Unit = {},
    onReportPost: (String) -> Unit = {},
    onReportComment: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    var post by remember { mutableStateOf<SocialPost?>(null) }
    var comments by remember { mutableStateOf<List<PostComment>>(emptyList()) }
    var likes by remember { mutableStateOf<List<PostLikeUser>>(emptyList()) }
    var commentText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<PostComment?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var likesLoading by remember { mutableStateOf(false) }
    var showLikes by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun load() {
        isLoading = true
        error = null
    }

    LaunchedEffect(postId) {
        load()
        viewModel.getPostById(postId).fold(
            onSuccess = { post = it },
            onFailure = { error = it.message ?: "Gönderi alınamadı." }
        )
        viewModel.getPostComments(postId).fold(
            onSuccess = { comments = it },
            onFailure = { if (error == null) error = it.message ?: "Yorumlar alınamadı." }
        )
        isLoading = false
    }

    LaunchedEffect(showLikes, postId) {
        if (!showLikes) return@LaunchedEffect
        likesLoading = true
        viewModel.getPostLikes(postId).fold(
            onSuccess = { likes = it },
            onFailure = { Toast.makeText(context, it.message ?: "Beğeniler alınamadı.", Toast.LENGTH_SHORT).show() }
        )
        likesLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gönderi") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (post?.authorUserId == currentUser?.id) {
                        IconButton(onClick = {
                            editText = post?.text.orEmpty()
                            showEditDialog = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Gönderiyi düzenle")
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Gönderiyi sil")
                        }
                    }
                    IconButton(onClick = { onReportPost(postId) }) {
                        Icon(Icons.Default.Flag, contentDescription = "Şikayet et")
                    }
                    IconButton(onClick = { onSharePost(postId) }) {
                        Icon(Icons.Default.Share, contentDescription = "Paylaş")
                    }
                }
            )
        }
    ) { padding ->
        when {
            isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
            }
            post != null -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PostBody(
                        post = post!!,
                        onLikeClick = {
                            viewModel.togglePostLike(post!!)
                            post = post!!.copy(
                                isLikedByCurrentUser = !post!!.isLikedByCurrentUser,
                                likeCount = post!!.likeCount + if (post!!.isLikedByCurrentUser) -1 else 1
                            )
                        },
                        onEventClick = { post!!.eventId?.let(onEventClick) },
                        onAuthorClick = { onAuthorClick(post!!.authorUserId) },
                        onShareClick = { onSharePost(post!!.id) },
                        onLikesClick = { showLikes = true }
                    )
                }
                item {
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Yorum ekle", fontWeight = FontWeight.ExtraBold)
                            replyingTo?.let { target ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${target.fullName} kullanıcısına yanıt", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                        TextButton(onClick = { replyingTo = null }) { Text("Vazgeç") }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = commentText,
                                onValueChange = { if (it.length <= 800) commentText = it },
                                placeholder = { Text("Fikrini yaz...") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                minLines = 2,
                                maxLines = 5
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${commentText.length}/800",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    enabled = commentText.isNotBlank(),
                                    shape = RoundedCornerShape(8.dp),
                                    onClick = {
                                        val text = commentText.trim()
                                        if (text.isBlank()) return@Button
                                        viewModel.commentPost(postId, text, replyingTo?.id) { result ->
                                            result.fold(
                                                onSuccess = {
                                                comments = comments + it
                                                commentText = ""
                                                replyingTo = null
                                                post = post?.copy(commentCount = (post?.commentCount ?: 0) + 1)
                                            },
                                            onFailure = { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                                            )
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = "Gönder", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gönder")
                                }
                            }
                        }
                    }
                }
                item {
                    Text("Yorumlar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                if (comments.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "İlk yorumu sen yaz.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    items(comments.filter { it.parentCommentId == null }, key = { it.id }) { comment ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CommentRow(
                                comment = comment,
                                onReply = { replyingTo = comment },
                                onReport = { onReportComment(comment.id) },
                                canDelete = comment.userId == currentUser?.id,
                                onDelete = {
                                    viewModel.deletePostComment(postId, comment.id) { result ->
                                        result.fold(
                                            onSuccess = {
                                                val removedCount = 1 + comments.count { it.parentCommentId == comment.id }
                                                comments = comments.filterNot { it.id == comment.id || it.parentCommentId == comment.id }
                                                post = post?.copy(commentCount = (post?.commentCount ?: removedCount).minus(removedCount).coerceAtLeast(0))
                                            },
                                            onFailure = { Toast.makeText(context, it.message ?: "Yorum silinemedi.", Toast.LENGTH_SHORT).show() }
                                        )
                                    }
                                }
                            )
                            comments.filter { it.parentCommentId == comment.id }.forEach { reply ->
                                CommentRow(
                                    comment = reply,
                                    onReply = { replyingTo = comment },
                                    onReport = { onReportComment(reply.id) },
                                    canDelete = reply.userId == currentUser?.id,
                                    onDelete = {
                                        viewModel.deletePostComment(postId, reply.id) { result ->
                                            result.fold(
                                                onSuccess = {
                                                    comments = comments.filterNot { it.id == reply.id }
                                                    post = post?.copy(commentCount = (post?.commentCount ?: 1).minus(1).coerceAtLeast(0))
                                                },
                                                onFailure = { Toast.makeText(context, it.message ?: "Yanıt silinemedi.", Toast.LENGTH_SHORT).show() }
                                            )
                                        }
                                    },
                                    modifier = Modifier.padding(start = 38.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLikes) {
        LikesBottomSheet(
            likes = likes,
            isLoading = likesLoading,
            onDismiss = { showLikes = false },
            onUserClick = {
                showLikes = false
                onAuthorClick(it)
            }
        )
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Gönderiyi düzenle") },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { if (it.length <= 3000) editText = it },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Vazgeç") } },
            confirmButton = {
                Button(onClick = {
                    val current = post ?: return@Button
                    viewModel.updatePost(current.id, editText.trim(), current.visibility) { result ->
                        result.fold(
                            onSuccess = {
                                post = it
                                showEditDialog = false
                            },
                            onFailure = { Toast.makeText(context, it.message ?: "Gönderi güncellenemedi.", Toast.LENGTH_SHORT).show() }
                        )
                    }
                }) { Text("Kaydet") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Gönderiyi sil") },
            text = { Text("Bu gönderi kalıcı olarak akıştan kaldırılacak.") },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Vazgeç") } },
            confirmButton = {
                Button(onClick = {
                    viewModel.deletePost(postId) { result ->
                        result.fold(
                            onSuccess = { onBackClick() },
                            onFailure = { Toast.makeText(context, it.message ?: "Gönderi silinemedi.", Toast.LENGTH_SHORT).show() }
                        )
                    }
                }) { Text("Sil") }
            }
        )
    }
}

@Composable
private fun PostBody(
    post: SocialPost,
    onLikeClick: () -> Unit,
    onEventClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onShareClick: () -> Unit,
    onLikesClick: () -> Unit
) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = post.authorAvatarUrl,
                    contentDescription = post.authorFullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(post.authorFullName, fontWeight = FontWeight.ExtraBold)
                    Text(post.createdAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = onAuthorClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                ) { Text("Profil") }
            }
            if (post.text.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(post.text, style = MaterialTheme.typography.bodyLarge)
            }
            post.media.firstOrNull()?.let {
                Spacer(Modifier.height(12.dp))
                SocialMediaCarousel(
                    media = post.media,
                    height = 320.dp,
                    enableVideoPlayback = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            post.eventTitle?.let {
                Spacer(Modifier.height(12.dp))
                Surface(onClick = onEventClick, shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(it, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SocialActionButton(
                    selected = post.isLikedByCurrentUser,
                    onClick = onLikeClick,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(if (post.isLikedByCurrentUser) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Beğen")
                    Spacer(Modifier.width(4.dp))
                    Text(post.likeCount.toString())
                }
                SocialActionButton(onClick = {}, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(post.commentCount.toString())
                }
                SocialActionButton(onClick = onShareClick, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Share, contentDescription = "Paylaş")
                    Spacer(Modifier.width(4.dp))
                    Text(post.shareCount.toString())
                }
            }
            if (post.likeCount > 0) {
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = onLikesClick) {
                    Text("${post.likeCount} beğeni · Beğenenleri gör", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LikesBottomSheet(
    likes: List<PostLikeUser>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onUserClick: (String) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
            Text("Beğenenler", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(12.dp))
            when {
                isLoading -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                likes.isEmpty() -> Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                    Text("Henüz beğeni yok.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = responsiveMediaHeight() + 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(likes, key = { it.userId }) { like ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = like.avatarUrl,
                                contentDescription = like.fullName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(like.fullName, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(likeRelationshipLabel(like.relationshipStatus), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { onUserClick(like.userId) }, shape = RoundedCornerShape(12.dp)) {
                                Text("Profil")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

private fun likeRelationshipLabel(value: String): String = when (value) {
    "Self" -> "Sen"
    "Friend" -> "Arkadaş"
    "Following" -> "Takip ediyorsun"
    "Follower" -> "Seni takip ediyor"
    else -> "VibeUp kullanıcısı"
}

@Composable
private fun SocialActionButton(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.height(44.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
private fun CommentRow(
    comment: PostComment,
    onReply: () -> Unit,
    onReport: () -> Unit,
    canDelete: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(verticalAlignment = Alignment.Top, modifier = modifier.fillMaxWidth()) {
        AsyncImage(
            model = comment.avatarUrl,
            contentDescription = comment.fullName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(comment.fullName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(comment.text, style = MaterialTheme.typography.bodyMedium)
            Text(comment.createdAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onReply) { Text("Yanıtla") }
        }
        IconButton(onClick = onReport, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Default.Flag,
                contentDescription = "Yorumu şikayet et",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (canDelete) {
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Yorumu sil", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
