package com.example.presentation.screens.social

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.domain.model.SocialPost
import com.example.domain.model.SocialPostMedia
import com.example.domain.model.Story
import com.example.ui.theme.SocialOrange
import com.example.ui.theme.SocialPink
import com.example.ui.theme.SocialPurple
import com.example.ui.theme.responsiveMediaHeight

@Composable
fun SocialMediaCarousel(
    media: List<SocialPostMedia>,
    modifier: Modifier = Modifier,
    height: Dp? = null,
    compact: Boolean = false,
    enableVideoPlayback: Boolean = false
) {
    if (media.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { media.size })
    val resolvedHeight = height ?: responsiveMediaHeight()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(resolvedHeight)
            .clip(RoundedCornerShape(if (compact) 14.dp else 18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            SocialMediaFrame(
                media = media[page],
                compact = compact,
                enableVideoPlayback = enableVideoPlayback,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (media.size > 1) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.42f),
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Collections, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${pagerState.currentPage + 1}/${media.size}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                repeat(media.size.coerceAtMost(7)) { index ->
                    val active = index == pagerState.currentPage.coerceAtMost(6)
                    Box(
                        modifier = Modifier
                            .size(width = if (active) 18.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (active) 0.92f else 0.45f))
                    )
                }
            }
        }
    }
}

@Composable
fun SocialMediaFrame(
    media: SocialPostMedia,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    enableVideoPlayback: Boolean = false
) {
    val isVideo = media.isVideo()
    val context = LocalContext.current
    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        if (isVideo && enableVideoPlayback) {
            VideoPlayer(url = media.url, modifier = Modifier.fillMaxSize())
        } else {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(media.thumbnailUrl ?: media.url)
                    .crossfade(true)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isVideo && !enableVideoPlayback) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.38f))))
            )
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.42f),
                contentColor = Color.White,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = "Videoyu aç",
                    modifier = Modifier.padding(if (compact) 10.dp else 14.dp).size(if (compact) 24.dp else 32.dp)
                )
            }
            MediaTypeBadge(text = "Video", modifier = Modifier.align(Alignment.TopStart).padding(10.dp))
        }
    }
}

@Composable
fun StoryMediaSurface(story: Story, modifier: Modifier = Modifier) {
    val media = remember(story.id, story.type, story.mediaUrl, story.thumbnailUrl) {
        story.mediaUrl?.takeIf { it.isNotBlank() }?.let {
            SocialPostMedia(id = story.id, type = story.type, url = it, thumbnailUrl = story.thumbnailUrl)
        }
    }
    val textColor = parseComposeColor(story.textColor) ?: Color.White

    Box(modifier = modifier) {
        when {
            media == null -> Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        parseComposeColor(story.backgroundColor)?.let { Brush.linearGradient(listOf(it, it)) }
                            ?: Brush.linearGradient(
                                listOf(
                                    SocialOrange,
                                    SocialPink,
                                    SocialPurple
                                )
                            )
                    )
            )
            media.isVideo() -> SocialMediaFrame(media = media, enableVideoPlayback = true, modifier = Modifier.matchParentSize())
            else -> AsyncImage(
                model = media.url,
                contentDescription = story.textContent.ifBlank { story.text },
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        val displayText = story.textContent.ifBlank { story.text }
        if (displayText.isNotBlank() && (media == null || story.caption.isNullOrBlank().not())) {
            Text(
                text = if (media == null) displayText else story.caption.orEmpty(),
                color = textColor,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(if (media == null) Alignment.Center else Alignment.BottomStart).padding(16.dp)
            )
        }
    }
}

private fun parseComposeColor(value: String?): Color? {
    if (value.isNullOrBlank() || !value.startsWith("#")) return null
    return try {
        Color(android.graphics.Color.parseColor(value))
    } catch (_: IllegalArgumentException) {
        null
    }
}

@Composable
fun ProfilePostGrid(
    posts: List<SocialPost>,
    modifier: Modifier = Modifier,
    onPostClick: (String) -> Unit = {}
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        posts.chunked(3).forEach { rowPosts ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                rowPosts.forEach { post ->
                    ProfilePostGridTile(
                        post = post,
                        modifier = Modifier.weight(1f),
                        onPostClick = onPostClick
                    )
                }
                repeat(3 - rowPosts.size) {
                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                }
            }
        }
    }
}

@Composable
private fun ProfilePostGridTile(
    post: SocialPost,
    modifier: Modifier,
    onPostClick: (String) -> Unit
) {
    val firstMedia = post.media.firstOrNull()
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onPostClick(post.id) }
    ) {
        if (firstMedia != null) {
            SocialMediaFrame(media = firstMedia, compact = true, modifier = Modifier.fillMaxSize())
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer)))
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    post.text.ifBlank { "Gönderi" },
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        if (post.media.size > 1) {
            Icon(
                Icons.Default.Collections,
                contentDescription = "Çoklu medya",
                tint = Color.White,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(18.dp)
            )
        } else if (firstMedia?.isVideo() == true) {
            Icon(
                Icons.Default.Videocam,
                contentDescription = "Video",
                tint = Color.White,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(18.dp)
            )
        }
    }
}

@Composable
private fun VideoPlayer(url: String, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier.background(Color.Black),
        factory = { context ->
            VideoView(context).apply {
                setVideoURI(Uri.parse(url))
                setMediaController(MediaController(context).also { it.setAnchorView(this) })
                setOnPreparedListener {
                    it.isLooping = true
                    start()
                }
            }
        },
        update = { view ->
            val uri = Uri.parse(url)
            if (view.tag != uri) {
                view.tag = uri
                view.setVideoURI(uri)
                view.start()
            }
        }
    )
    DisposableEffect(url) {
        onDispose { }
    }
}

@Composable
private fun MediaTypeBadge(text: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.46f),
        contentColor = Color.White,
        modifier = modifier
    ) {
        Text(text, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

private fun SocialPostMedia.isVideo(): Boolean =
    type.equals("Video", ignoreCase = true) ||
        url.endsWith(".mp4", ignoreCase = true) ||
        url.endsWith(".mov", ignoreCase = true) ||
        url.endsWith(".webm", ignoreCase = true)
