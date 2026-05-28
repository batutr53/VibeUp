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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.Story
import com.example.presentation.viewmodel.AppViewModel

@Composable
fun StoryViewerScreen(
    viewModel: AppViewModel,
    storyId: String,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var story by remember { mutableStateOf<Story?>(null) }
    var reply by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var isReplying by remember { mutableStateOf(false) }

    LaunchedEffect(storyId) {
        viewModel.getStoryById(storyId).fold(
            onSuccess = { story = it },
            onFailure = { error = it.message ?: "Hikaye alınamadı." }
        )
        viewModel.viewStory(storyId) { result ->
            result.onSuccess { story = it }
        }
        isLoading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when {
            isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
            error != null -> Text(error.orEmpty(), color = Color.White, modifier = Modifier.align(Alignment.Center))
            story != null -> {
                val current = story!!
                StoryMediaSurface(story = current, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.70f), Color.Transparent, Color.Black.copy(alpha = 0.86f))))
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(18.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { 0.72f },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(999.dp))
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = current.authorAvatarUrl,
                            contentDescription = current.authorFullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))
                        )
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(current.authorFullName, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            Text("${current.viewCount} görüntülenme • ${current.reactionCount} tepki", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = "Kapat", tint = Color.White)
                        }
                    }
                }
                if (current.text.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = if (current.mediaUrl.isNullOrBlank()) 0.18f else 0.34f),
                        contentColor = Color.White,
                        modifier = Modifier
                            .align(if (current.mediaUrl.isNullOrBlank()) Alignment.Center else Alignment.BottomStart)
                            .padding(
                                start = 22.dp,
                                end = 22.dp,
                                bottom = if (current.mediaUrl.isNullOrBlank()) 0.dp else 144.dp
                            )
                    ) {
                        Text(
                            text = current.text,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReactionButton("Like", Icons.Default.Favorite) {
                            viewModel.reactStory(storyId, "Like") { it.onSuccess { story = it } }
                        }
                        ReactionButton("Wow", Icons.Default.Mood) {
                            viewModel.reactStory(storyId, "Wow") { it.onSuccess { story = it } }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = reply,
                                onValueChange = { if (it.length <= 600) reply = it },
                                placeholder = { Text("Cevap yaz...", color = Color.White.copy(alpha = 0.65f)) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(18.dp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = {
                                    sendStoryReply(reply, storyId, viewModel, context, onStart = { isReplying = true }, onFinish = { ok ->
                                        isReplying = false
                                        if (ok) reply = ""
                                    })
                                })
                            )
                            Spacer(Modifier.size(8.dp))
                            Button(
                                enabled = reply.isNotBlank() && !isReplying,
                                onClick = {
                                    sendStoryReply(reply, storyId, viewModel, context, onStart = { isReplying = true }, onFinish = { ok ->
                                        isReplying = false
                                        if (ok) reply = ""
                                    })
                                },
                                shape = RoundedCornerShape(16.dp),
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
                Toast.makeText(context, "Cevap özel sohbete gönderildi.", Toast.LENGTH_SHORT).show()
                onFinish(true)
            },
            onFailure = {
                Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show()
                onFinish(false)
            }
        )
    }
}

@Composable
private fun ReactionButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.16f)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = Color.White)
            Spacer(Modifier.size(6.dp))
            Text(label, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
