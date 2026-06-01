package com.example.presentation.screens.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.StoryFeedGroup
import com.example.presentation.components.AppSectionTitle
import com.example.ui.theme.SocialOrange
import com.example.ui.theme.SocialPink
import com.example.ui.theme.SocialPurple
import com.example.ui.theme.responsiveHorizontalPadding

@Composable
fun GroupedStoryBar(
    groups: List<StoryFeedGroup>,
    isLoading: Boolean,
    onCreateStory: () -> Unit,
    onGroupClick: (StoryFeedGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    val horizontalPadding = responsiveHorizontalPadding()
    Column(modifier = modifier) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppSectionTitle(text = "Hikayeler", modifier = Modifier.weight(1f))
            Text("${groups.sumOf { it.storyCount }} aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(10.dp))
        when {
            isLoading && groups.isEmpty() -> StoryBarSkeleton(horizontalPadding)
            groups.isEmpty() -> Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding)
            ) {
                Text("Şu anda aktif hikaye yok.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyRow(
                contentPadding = PaddingValues(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                item(key = "add_story") { StoryAddCard(onClick = onCreateStory) }
                items(groups, key = { it.userId }) { group ->
                    StoryGroupCard(group = group, onClick = { onGroupClick(group) })
                }
            }
        }
    }
}

@Composable
private fun StoryAddCard(onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp).clickable(onClick = onClick)) {
        Box(
            modifier = Modifier.size(68.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "Hikaye ekle", tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(6.dp))
        Text("Hikayen", style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun StoryGroupCard(group: StoryFeedGroup, onClick: () -> Unit) {
    val ringColors = if (group.hasUnviewedStory) {
        listOf(SocialOrange, SocialPink, SocialPurple)
    } else {
        listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp).clickable(onClick = onClick)) {
        Box(
            modifier = Modifier.size(68.dp).background(Brush.linearGradient(ringColors), CircleShape).padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = group.profileImageUrl ?: group.stories.firstOrNull()?.thumbnailUrl ?: group.stories.firstOrNull()?.mediaUrl,
                contentDescription = group.fullName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().clip(CircleShape).background(MaterialTheme.colorScheme.surface)
            )
            if (group.storyCount > 1) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.BottomEnd).size(20.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${group.storyCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(group.fullName.substringBefore(" "), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StoryBarSkeleton(horizontalPadding: androidx.compose.ui.unit.Dp) {
    LazyRow(contentPadding = PaddingValues(horizontal = horizontalPadding), horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        items(5) {
            Box(modifier = Modifier.size(68.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)))
        }
    }
}

@Composable
fun StoryAvatarRing(
    imageUrl: String?,
    hasActiveStory: Boolean,
    hasUnviewedStory: Boolean,
    size: androidx.compose.ui.unit.Dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val ringColors = if (hasUnviewedStory) {
        listOf(SocialOrange, SocialPink, SocialPurple)
    } else if (hasActiveStory) {
        listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    } else {
        emptyList()
    }
    val avatarModifier = modifier
        .size(size)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    if (hasActiveStory && ringColors.isNotEmpty()) {
        Box(
            modifier = avatarModifier.background(Brush.linearGradient(ringColors), CircleShape).padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    } else {
        AsyncImage(
            model = imageUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = avatarModifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
        )
    }
}
