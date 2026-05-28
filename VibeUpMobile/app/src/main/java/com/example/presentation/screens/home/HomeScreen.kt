package com.example.presentation.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.Club
import com.example.domain.model.Event
import com.example.domain.model.SocialPost
import com.example.domain.model.Story
import com.example.domain.model.Venue
import com.example.presentation.components.*
import com.example.presentation.viewmodel.AppViewModel
import java.util.Calendar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    onCategoryClick: (String) -> Unit,
    onEventClick: (String) -> Unit,
    onTeamClick: (String) -> Unit,
    onVenueClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onTeamsClick: () -> Unit,
    onVenuesClick: () -> Unit,
    onCreateEventClick: () -> Unit,
    onUserClick: (String) -> Unit = {},
    onPostClick: (String) -> Unit = {},
    onStoryClick: (String) -> Unit = {},
    onClubClick: (String) -> Unit = {},
    onClubsClick: () -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val events by viewModel.events.collectAsState()
    val venues by viewModel.venues.collectAsState()
    val teams by viewModel.teams.collectAsState()
    val socialFeed by viewModel.socialFeed.collectAsState()
    val socialFeedLoading by viewModel.socialFeedLoading.collectAsState()
    val socialFeedHasNextPage by viewModel.socialFeedHasNextPage.collectAsState()
    val stories by viewModel.stories.collectAsState()
    val clubs by viewModel.clubs.collectAsState()

    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val userName = currentUser?.fullName?.split(" ")?.firstOrNull() ?: "Batuhan"
    val nearbyEvents = remember(events) {
        events.sortedWith(
            compareBy<Event> { it.distanceKm ?: Double.MAX_VALUE }
                .thenBy { it.startDate }
        )
    }
    val nearbyVenues = remember(venues) {
        venues.sortedWith(
            compareBy<Venue> { it.distanceKm ?: Double.MAX_VALUE }
                .thenBy { it.name }
        )
    }
    val greetingTime = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 6..11 -> "Günaydın"
        in 12..17 -> "Tünaydın"
        in 18..22 -> "İyi Akşamlar"
        else -> "İyi Geceler"
    }

    val categories = listOf(
        Pair("Futbol", Icons.Default.SportsSoccer),
        Pair("Voleybol", Icons.Default.SportsVolleyball),
        Pair("Basketbol", Icons.Default.SportsBasketball),
        Pair("Tenis", Icons.Default.SportsTennis),
        Pair("Masa Tenisi", Icons.Default.SportsKabaddi),
        Pair("Sinema", Icons.Default.Movie),
        Pair("Kahve", Icons.Default.Coffee),
        Pair("Date", Icons.Default.Favorite),
        Pair("Yürüyüş", Icons.Default.DirectionsWalk)
    )

    LaunchedEffect(Unit) {
        viewModel.refreshSocial()
        viewModel.refreshClubs()
    }

    LaunchedEffect(scrollState, socialFeedHasNextPage, socialFeedLoading) {
        snapshotFlow { scrollState.value to scrollState.maxValue }
            .collect { (value, maxValue) ->
                if (maxValue > 0 &&
                    value >= maxValue - 900 &&
                    socialFeedHasNextPage &&
                    !socialFeedLoading
                ) {
                    viewModel.loadMoreSocialFeed()
                }
            }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            scope.launch {
                isRefreshing = true
                viewModel.refreshAll()
                kotlinx.coroutines.delay(800)
                isRefreshing = false
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
        // High fidelity greeting banner with background gradients & refreshing feedback
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Merhaba $userName 👋",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                        if (isRefreshing) {
                            Spacer(modifier = Modifier.width(8.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = "Bugün yeni insanlar ve etkinlikler keşfet!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
                
                // Pull-to-refresh tap interaction
                IconButton(
                    onClick = {
                        scope.launch {
                            isRefreshing = true
                            viewModel.refreshAll()
                            kotlinx.coroutines.delay(800)
                            isRefreshing = false
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Yenile",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
        ) {
            if (stories.isNotEmpty()) {
                StoryStrip(stories = stories, onStoryClick = onStoryClick)
                Spacer(modifier = Modifier.height(20.dp))
            }

            if (socialFeed.isNotEmpty()) {
                Column {
                    com.example.presentation.components.SectionHeader(title = "Sosyal Akış")
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        socialFeed.forEach { post ->
                            SocialPostCard(
                                post = post,
                                onLikeClick = { viewModel.togglePostLike(post) },
                                onEventClick = { post.eventId?.let(onEventClick) },
                                onAuthorClick = { onUserClick(post.authorUserId) },
                                onPostClick = { onPostClick(post.id) }
                            )
                        }
                        if (socialFeedLoading) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }

            // 2. Bold Subtitle & Premium Search Bar
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Text(
                    text = "Bugün ne yapmak istersiniz?",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(12.dp))
                
                Box(modifier = Modifier.clickable { onSearchClick() }) {
                    com.example.presentation.components.AppSearchBar(
                        query = "",
                        onQueryChange = {},
                        placeholder = "Etkinlik, saha veya takım ara...",
                        onClearClick = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSearchClick() },
                        onSearchAction = { onSearchClick() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (clubs.isNotEmpty()) {
                Column {
                    com.example.presentation.components.SectionHeader(
                        title = "Kulüpler",
                        actionText = "Tümünü Gör",
                        onActionClick = onClubsClick
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(clubs.take(8), key = { it.id }) { club ->
                            HomeClubCard(club = club, onClick = { onClubClick(club.id) })
                        }
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }

            // 3. Centralized Category Shortcut grid
            Column {
                com.example.presentation.components.SectionHeader(
                    title = "Kategoriler"
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(categories) { category ->
                        val bgColor = getCategoryColor(category.first)
                        val onColor = getCategoryOnColor(category.first)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { onCategoryClick(category.first) }
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .background(bgColor, RoundedCornerShape(18.dp))
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = category.second,
                                    contentDescription = category.first,
                                    tint = onColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = category.first,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 4. Nearby Events Horizontal carousel
            Column {
                com.example.presentation.components.SectionHeader(
                    title = "Yakındaki Etkinlikler",
                    actionText = "Filtrele",
                    onActionClick = { onSearchClick() }
                )
                
                if (events.isEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                        com.example.presentation.components.EmptyState(
                            message = "Henüz yakınlarda açık bir etkinlik planlanmamış."
                        )
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(nearbyEvents.take(5)) { event ->
                            StaggeredReveal {
                                com.example.presentation.components.EventCard(
                                    event = event,
                                    onClick = { onEventClick(event.id) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 5. Today's Available Venues (Bugün Müsait Sahalar)
            Column {
                com.example.presentation.components.SectionHeader(
                    title = "Bugün Müsait Sahalar",
                    actionText = "Tümünü Gör",
                    onActionClick = onVenuesClick
                )
                
                val availableVenues = nearbyVenues.filter { it.hasAvailableSlotToday || it.availableSlots.any { slot -> slot.isAvailable } }.take(3)
                if (availableVenues.isEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                        com.example.presentation.components.EmptyState(
                            message = "Bugün için müsait saha kaydı bulunmuyor."
                        )
                    }
                } else {
                    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                        availableVenues.forEach { venue ->
                            StaggeredReveal {
                                com.example.presentation.components.VenueRow(
                                    venue = venue,
                                    onClick = { onVenueClick(venue.id) }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 6. Popular Teams section (Popüler Kulüpler & Takımlar)
            Column {
                com.example.presentation.components.SectionHeader(
                    title = "Popüler Kulüpler",
                    actionText = "Tümünü Gör",
                    onActionClick = onTeamsClick
                )
                
                if (teams.isEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                        com.example.presentation.components.EmptyState(
                            message = "Bu bölgede kayıtlı aktif spor kulübü yok."
                        )
                    }
                } else {
                    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                        teams.take(2).forEach { team ->
                            StaggeredReveal {
                                com.example.presentation.components.TeamCard(
                                    team = team,
                                    onClick = { onTeamClick(team.id) }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FilledTonalButton(
                onClick = onCreateEventClick,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(54.dp)
            ) {
                Icon(Icons.Default.AddCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Yeni Etkinlik Oluştur", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
}

@Composable
private fun HomeClubCard(club: Club, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .width(210.dp)
            .clickable { onClick() }
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = club.avatarUrl,
                    contentDescription = club.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(club.name, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${club.followerCount} takipçi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(club.description.ifBlank { "Yeni kulüp" }, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StoryStrip(stories: List<Story>, onStoryClick: (String) -> Unit) {
    Column {
        com.example.presentation.components.SectionHeader(title = "Hikayeler")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(stories) { story ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(76.dp)
                        .clickable { onStoryClick(story.id) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .background(
                                Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                                ),
                                CircleShape
                            )
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = story.authorAvatarUrl ?: story.mediaUrl,
                            contentDescription = story.authorFullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        story.authorFullName.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SocialPostCard(
    post: SocialPost,
    onLikeClick: () -> Unit,
    onEventClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onPostClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPostClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onAuthorClick() }) {
                AsyncImage(
                    model = post.authorAvatarUrl,
                    contentDescription = post.authorFullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(post.authorFullName, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "${post.createdAt} • ${post.visibility}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (post.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(post.text, style = MaterialTheme.typography.bodyMedium)
            }
            val firstMedia = post.media.firstOrNull()
            if (firstMedia != null) {
                Spacer(modifier = Modifier.height(12.dp))
                AsyncImage(
                    model = firstMedia.url,
                    contentDescription = post.text,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            if (post.eventTitle != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    onClick = onEventClick,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(post.eventTitle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onLikeClick) {
                    Icon(
                        if (post.isLikedByCurrentUser) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Beğen",
                        tint = if (post.isLikedByCurrentUser) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(post.likeCount.toString())
                }
                TextButton(onClick = onPostClick) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Yorum")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(post.commentCount.toString())
                }
                TextButton(onClick = {}) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = "Kaydet")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(post.saveCount.toString())
                }
            }
        }
    }
}
