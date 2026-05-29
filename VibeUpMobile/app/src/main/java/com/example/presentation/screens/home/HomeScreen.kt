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
import com.example.domain.model.EventCategory
import com.example.domain.model.User
import com.example.domain.model.Venue
import com.example.presentation.components.*
import com.example.presentation.screens.social.GroupedStoryBar
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.isCompactWidth
import com.example.ui.theme.responsiveHorizontalPadding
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
    onCreateStory: () -> Unit = {},
    onClubClick: (String) -> Unit = {},
    onClubsClick: () -> Unit = {},
    onCompleteProfileClick: () -> Unit = {},
    onOpenPremium: () -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val events by viewModel.events.collectAsState()
    val venues by viewModel.venues.collectAsState()
    val teams by viewModel.teams.collectAsState()
    val clubs by viewModel.clubs.collectAsState()
    val storyFeedGroups by viewModel.storyFeedGroups.collectAsState()
    val apiCategories by viewModel.categories.collectAsState()

    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val compact = isCompactWidth()
    val horizontalPadding = responsiveHorizontalPadding()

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

    val categories = remember(apiCategories) {
        if (apiCategories.isNotEmpty()) {
            apiCategories
        } else {
            listOf(
                EventCategory("", "Futbol", "futbol", "Sport", "sports_soccer"),
                EventCategory("", "Voleybol", "voleybol", "Sport", "sports_volleyball"),
                EventCategory("", "Basketbol", "basketbol", "Sport", "sports_basketball"),
                EventCategory("", "Tenis", "tenis", "Sport", "sports_tennis"),
                EventCategory("", "Masa Tenisi", "masa-tenisi", "Sport", "sports_kabaddi"),
                EventCategory("", "Sinema", "sinema", "Entertainment", "movie"),
                EventCategory("", "Kahve", "kahve", "Social", "local_cafe"),
                EventCategory("", "Date", "date", "Dating", "favorite"),
                EventCategory("", "Yürüyüş", "yuruyus", "Sport", "directions_walk")
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshClubs()
        viewModel.refreshSocial()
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
                .padding(horizontal = horizontalPadding, vertical = if (compact) 14.dp else 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Merhaba $userName 👋",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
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
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                .navigationBarsPadding()
                .verticalScroll(scrollState)
        ) {
            // 2. Bold Subtitle & Premium Search Bar
            Column(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                currentUser?.let { user ->
                    if (!user.isOnboardingCompleted || user.profileCompletionPercent < 100) {
                        ProfileCompletionBanner(user = user, onClick = onCompleteProfileClick)
                        Spacer(modifier = Modifier.height(18.dp))
                    }
                }
                PremiumHomeBanner(onClick = onOpenPremium)
                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Bugün ne yapmak istersiniz?",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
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

            GroupedStoryBar(
                groups = storyFeedGroups,
                isLoading = isRefreshing && storyFeedGroups.isEmpty(),
                onCreateStory = onCreateStory,
                onGroupClick = { group ->
                    viewModel.setActiveStoryGroup(group)
                    group.stories.firstOrNull()?.id?.let(onStoryClick)
                },
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (clubs.isNotEmpty()) {
                Column {
                    com.example.presentation.components.SectionHeader(
                        title = "Kulüpler",
                        actionText = "Tümünü Gör",
                        onActionClick = onClubsClick
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = horizontalPadding),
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
                    contentPadding = PaddingValues(horizontal = horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp)
                ) {
                    items(categories, key = { "${it.id}-${it.slug}-${it.name}" }) { category ->
                        val bgColor = getCategoryColor(category.name)
                        val onColor = getCategoryOnColor(category.name)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { onCategoryClick(category.name) }
                                .width(if (compact) 72.dp else 82.dp)
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 52.dp else 60.dp)
                                    .background(bgColor, RoundedCornerShape(18.dp))
                                    .padding(if (compact) 12.dp else 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CategoryIcon(
                                    category = category.name,
                                    iconName = category.iconName,
                                    tint = onColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = category.name,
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
                        contentPadding = PaddingValues(horizontal = horizontalPadding),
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
                    Box(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                        com.example.presentation.components.EmptyState(
                            message = "Bugün için müsait saha kaydı bulunmuyor."
                        )
                    }
                } else {
                    Column(modifier = Modifier.padding(horizontal = horizontalPadding)) {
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
                    Box(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                        com.example.presentation.components.EmptyState(
                            message = "Bu bölgede kayıtlı aktif spor kulübü yok."
                        )
                    }
                } else {
                    Column(modifier = Modifier.padding(horizontal = horizontalPadding)) {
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
                    .padding(horizontal = horizontalPadding)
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
private fun PremiumHomeBanner(onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Premium planlar", fontWeight = FontWeight.ExtraBold)
                Text(
                    "Daha fazla katılımcı, boost ve organizatör araçları",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.78f)
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
private fun ProfileCompletionBanner(user: User, onClick: () -> Unit) {
    val progress = (user.profileCompletionPercent.coerceIn(0, 100)) / 100f
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Profilini tamamla", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        "Daha iyi etkinlik ve arkadaş önerileri için birkaç bilgi eksik.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    )
                }
                Text("${user.profileCompletionPercent.coerceIn(0, 100)}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(100.dp))
            )
        }
    }
}

@Composable
private fun HomeClubCard(club: Club, onClick: () -> Unit) {
    val compact = isCompactWidth()
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .width(if (compact) 176.dp else 210.dp)
            .clickable { onClick() }
    ) {
        Column(Modifier.padding(if (compact) 12.dp else 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = club.avatarUrl,
                    contentDescription = club.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (compact) 38.dp else 44.dp)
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
