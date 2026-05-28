package com.example.presentation.screens.social

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.PostComment
import com.example.domain.model.SocialPost
import com.example.presentation.viewmodel.AppViewModel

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
    var post by remember { mutableStateOf<SocialPost?>(null) }
    var comments by remember { mutableStateOf<List<PostComment>>(emptyList()) }
    var commentText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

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
                        onShareClick = { onSharePost(post!!.id) }
                    )
                }
                item {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Yorum yaz...") },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val text = commentText.trim()
                                    if (text.isBlank()) return@IconButton
                                    viewModel.commentPost(postId, text) { result ->
                                        result.fold(
                                            onSuccess = {
                                                comments = comments + it
                                                commentText = ""
                                                post = post?.copy(commentCount = (post?.commentCount ?: 0) + 1)
                                            },
                                            onFailure = { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                                        )
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Send, contentDescription = "Gönder")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
                item {
                    Text("Yorumlar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                if (comments.isEmpty()) {
                    item {
                        Text("İlk yorumu sen yaz.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(comments, key = { it.id }) { comment ->
                        CommentRow(
                            comment = comment,
                            onReport = { onReportComment(comment.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostBody(
    post: SocialPost,
    onLikeClick: () -> Unit,
    onEventClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onShareClick: () -> Unit
) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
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
                TextButton(onClick = onAuthorClick) { Text("Profil") }
            }
            if (post.text.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(post.text)
            }
            post.media.firstOrNull()?.let {
                Spacer(Modifier.height(12.dp))
                AsyncImage(
                    model = it.url,
                    contentDescription = post.text,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            post.eventTitle?.let {
                Spacer(Modifier.height(12.dp))
                Surface(onClick = onEventClick, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(it, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onLikeClick) {
                    Icon(if (post.isLikedByCurrentUser) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Beğen")
                    Spacer(Modifier.width(4.dp))
                    Text(post.likeCount.toString())
                }
                TextButton(onClick = {}) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(post.commentCount.toString())
                }
                TextButton(onClick = onShareClick) {
                    Icon(Icons.Default.Share, contentDescription = "Paylaş")
                    Spacer(Modifier.width(4.dp))
                    Text(post.shareCount.toString())
                }
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: PostComment,
    onReport: () -> Unit
) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        AsyncImage(
            model = comment.avatarUrl,
            contentDescription = comment.fullName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(comment.fullName, fontWeight = FontWeight.Bold)
            Text(comment.text)
            Text(comment.createdAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onReport, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Default.Flag,
                contentDescription = "Yorumu şikayet et",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
