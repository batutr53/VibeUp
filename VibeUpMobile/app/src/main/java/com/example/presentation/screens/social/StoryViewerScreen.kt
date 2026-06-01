package com.example.presentation.screens.social

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.Story
import com.example.domain.model.StoryViewerItem
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.SocialPink
import kotlinx.coroutines.delay

private const val StoryDurationMillis = 5_000L
private val storyReactions = listOf(
    "\u2764\uFE0F",
    "\uD83D\uDE02",
    "\uD83D\uDD25",
    "\uD83D\uDC4F",
    "\uD83D\uDE2E",
    "\uD83D\uDE22",
    "\uD83D\uDC4D"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerScreen(
    viewModel: AppViewModel,
    storyId: String,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activeGroup by viewModel.activeStoryGroup.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    val storyIds = remember(activeGroup, storyId) {
        activeGroup?.stories?.map { it.id }?.takeIf { it.isNotEmpty() } ?: listOf(storyId)
    }
    var currentIndex by remember(storyIds) { mutableIntStateOf(storyIds.indexOf(storyId).coerceAtLeast(0)) }
    var story by remember { mutableStateOf<Story?>(null) }
    var reply by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var isReplying by remember { mutableStateOf(false) }
    var showReplyInput by remember { mutableStateOf(false) }
    var hasLikedCurrentStory by remember(currentIndex) { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var showViewers by remember { mutableStateOf(false) }
    var viewers by remember { mutableStateOf<List<StoryViewerItem>>(emptyList()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(currentIndex, storyIds) {
        val id = storyIds.getOrNull(currentIndex) ?: return@LaunchedEffect
        isLoading = true
        viewModel.getStoryById(id).fold(
            onSuccess = {
                story = it
                error = null
            },
            onFailure = { error = it.message ?: "Hikaye alınamadı." }
        )
        viewModel.viewStory(id) { result -> result.onSuccess { story = it } }
        isLoading = false
    }

    LaunchedEffect(currentIndex, storyIds, showReplyInput, showViewers) {
        progress = 0f
        if (showReplyInput || showViewers) return@LaunchedEffect

        val tickMillis = 50L
        while (progress < 1f) {
            delay(tickMillis)
            if (!showReplyInput && !showViewers) {
                progress = (progress + tickMillis.toFloat() / StoryDurationMillis).coerceAtMost(1f)
            }
        }

        if (currentIndex < storyIds.lastIndex) {
            currentIndex += 1
        } else {
            onClose()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        when {
            isLoading && story == null -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
            error != null && story == null -> Text(error.orEmpty(), color = Color.White, modifier = Modifier.align(Alignment.Center))
            story != null -> {
                val current = story!!
                StoryMediaSurface(story = current, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(0.7f), Color.Transparent, Color.Black.copy(0.86f)))))
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight().clickable {
                        if (currentIndex > 0) currentIndex -= 1 else onClose()
                    })
                    Box(Modifier.weight(1f).fillMaxHeight().clickable {
                        if (currentIndex < storyIds.lastIndex) currentIndex += 1 else onClose()
                    })
                }
                Column(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        storyIds.forEachIndexed { index, _ ->
                            LinearProgressIndicator(
                                progress = {
                                    when {
                                        index < currentIndex -> 1f
                                        index == currentIndex -> progress
                                        else -> 0f
                                    }
                                },
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = current.authorAvatarUrl,
                            contentDescription = current.authorFullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(current.authorFullName, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            Text("${current.viewCount} görüntülenme • ${current.reactionCount} tepki", color = Color.White.copy(0.72f), style = MaterialTheme.typography.labelSmall)
                        }
                        if (current.canDelete) {
                            IconButton(onClick = {
                                viewModel.deleteStory(current.id) { result ->
                                    result.fold(
                                        onSuccess = {
                                            Toast.makeText(context, "Hikaye silindi.", Toast.LENGTH_SHORT).show()
                                            onClose()
                                        },
                                        onFailure = { Toast.makeText(context, it.message ?: "Silinemedi.", Toast.LENGTH_SHORT).show() }
                                    )
                                }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Sil", tint = Color.White)
                            }
                        }
                        if (current.canDelete) {
                            IconButton(onClick = {
                                viewModel.getStoryViewers(current.id) { result ->
                                    result.fold(
                                        onSuccess = {
                                            viewers = it
                                            showViewers = true
                                        },
                                        onFailure = { Toast.makeText(context, it.message ?: "Liste alınamadı.", Toast.LENGTH_SHORT).show() }
                                    )
                                }
                            }) {
                                Icon(Icons.Default.Visibility, contentDescription = "Görüntüleyenler", tint = Color.White)
                            }
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = "Kapat", tint = Color.White)
                        }
                    }
                }
                Column(
                    Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (current.canReact) {
                            Surface(
                                onClick = {
                                    hasLikedCurrentStory = true
                                    viewModel.reactStory(current.id, "Love") { result ->
                                        result.fold(
                                            onSuccess = { story = it },
                                            onFailure = {
                                                hasLikedCurrentStory = false
                                                Toast.makeText(context, it.message ?: "Beğeni gönderilemedi.", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                contentColor = if (hasLikedCurrentStory) SocialPink else Color.White
                            ) {
                                Icon(
                                    imageVector = if (hasLikedCurrentStory) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Beğen",
                                    modifier = Modifier.padding(12.dp).size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                        }
                        if (current.canReply && current.authorUserId != currentUser?.id) {
                            Surface(
                                onClick = { showReplyInput = !showReplyInput },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChatBubbleOutline,
                                    contentDescription = "Yorum yaz",
                                    modifier = Modifier.padding(12.dp).size(24.dp)
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        storyReactions.forEach { emoji ->
                            Surface(
                                onClick = {
                                    if (current.canReact) {
                                        viewModel.reactStory(current.id, emoji) { it.onSuccess { story = it } }
                                    }
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Text(emoji, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                            }
                        }
                    }
                    if (showReplyInput && current.canReply && current.authorUserId != currentUser?.id) {
                        Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = reply,
                                    onValueChange = { if (it.length <= 600) reply = it },
                                    placeholder = { Text("Cevap yaz...", color = Color.White.copy(alpha = 0.65f)) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(onSend = {
                                        sendStoryReply(reply, current.id, viewModel, context, onStart = { isReplying = true }, onFinish = { ok ->
                                            isReplying = false
                                            if (ok) reply = ""
                                            if (ok) showReplyInput = false
                                        })
                                    })
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    enabled = reply.isNotBlank() && !isReplying,
                                    onClick = {
                                        sendStoryReply(reply, current.id, viewModel, context, onStart = { isReplying = true }, onFinish = { ok ->
                                            isReplying = false
                                            if (ok) reply = ""
                                            if (ok) showReplyInput = false
                                        })
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = "Gönder", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showViewers) {
        ModalBottomSheet(onDismissRequest = { showViewers = false }, sheetState = sheetState) {
            Column(Modifier.padding(16.dp)) {
                Text("Görüntüleyenler", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                if (viewers.isEmpty()) {
                    Text("Henüz görüntüleyen yok.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(viewers, key = { it.userId }) { viewer ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = viewer.profileImageUrl,
                                    contentDescription = viewer.fullName,
                                    modifier = Modifier.size(40.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(viewer.fullName, fontWeight = FontWeight.SemiBold)
                                    Text(viewer.viewedAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                viewer.reaction?.let { Text(it) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun sendStoryReply(
    reply: String,
    storyId: String,
    viewModel: AppViewModel,
    context: android.content.Context,
    onStart: () -> Unit,
    onFinish: (Boolean) -> Unit
) {
    val text = reply.trim()
    if (text.isBlank()) return
    onStart()
    viewModel.replyStory(storyId, text) { result ->
        result.fold(
            onSuccess = {
                Toast.makeText(context, "Cevap gönderildi.", Toast.LENGTH_SHORT).show()
                onFinish(true)
            },
            onFailure = {
                Toast.makeText(context, it.message ?: "Cevap gönderilemedi.", Toast.LENGTH_SHORT).show()
                onFinish(false)
            }
        )
    }
}
