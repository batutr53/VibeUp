package com.example.presentation.screens.profile

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.Club
import com.example.domain.model.Event
import com.example.domain.model.EventInvitation
import com.example.domain.model.GamificationSummary
import com.example.domain.model.ProfileCompletionInfo
import com.example.domain.model.SocialPost
import com.example.domain.model.User
import com.example.domain.model.VenueOwnerDashboard
import com.example.presentation.components.AppScreenTitle
import com.example.presentation.components.AppSectionTitle
import com.example.presentation.components.AppCardTitle
import com.example.presentation.components.AppAdaptiveFieldRow
import com.example.presentation.components.AppBirthDateField
import com.example.presentation.components.AppProvinceDistrictSelectRow
import com.example.presentation.components.AppOutlinedField
import com.example.presentation.components.AppSheetFormColumn
import com.example.presentation.components.RatingBadge
import com.example.presentation.components.TrustScoreBadge
import com.example.presentation.screens.social.ProfilePostGrid
import com.example.presentation.screens.social.SocialMediaCarousel
import com.example.presentation.screens.social.StoryAvatarRing
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.isCompactWidth
import com.example.ui.theme.responsiveHeroHeight
import com.example.ui.theme.responsiveHorizontalPadding
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: AppViewModel,
    onLogoutSuccess: () -> Unit,
    onOpenVenueOwnerDashboard: () -> Unit,
    onOpenAdminVenueReview: () -> Unit = {},
    onCreatePost: () -> Unit = {},
    onCreateStory: () -> Unit = {},
    onOpenPrivacySettings: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenFollowRequests: () -> Unit = {},
    onOpenBlockedUsers: () -> Unit = {},
    onOpenBadges: () -> Unit = {},
    onOpenPremium: () -> Unit = {},
    onOpenProfileEdit: () -> Unit = {},
    onOpenReservationDetail: (String) -> Unit = {},
    onOpenConnections: (String, String) -> Unit = { _, _ -> },
    onStoryClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()
    val events by viewModel.events.collectAsState()
    val clubs by viewModel.clubs.collectAsState()
    val reservations by viewModel.reservations.collectAsState()
    val invitations by viewModel.eventInvitations.collectAsState()
    val dashboard by viewModel.venueOwnerDashboard.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    val notificationSummary by viewModel.notificationSummary.collectAsState()
    val gamificationSummary by viewModel.gamificationSummary.collectAsState()
    val profileFeedback by viewModel.profileFeedback.collectAsState()
    var isRefreshing by remember { mutableStateOf(false) }
    var selectedProfileTab by remember { mutableStateOf("Gönderiler") }
    var profilePosts by remember { mutableStateOf<List<SocialPost>>(emptyList()) }
    var profilePostsLoading by remember { mutableStateOf(false) }
    var profilePostsError by remember { mutableStateOf<String?>(null) }
    var showProfileCompletionSheet by remember { mutableStateOf(false) }
    var profileCompletion by remember { mutableStateOf<ProfileCompletionInfo?>(null) }
    val compact = isCompactWidth()
    val horizontalPadding = responsiveHorizontalPadding()

    val user = currentUser ?: return

    LaunchedEffect(Unit) {
        viewModel.refreshProfileFeatures()
    }

    LaunchedEffect(user.id) {
        viewModel.getProfileCompletion().fold(
            onSuccess = { profileCompletion = it },
            onFailure = { profileCompletion = null }
        )
        profilePostsLoading = true
        viewModel.getUserPosts(user.id).fold(
            onSuccess = {
                profilePosts = it
                profilePostsError = null
            },
            onFailure = {
                profilePostsError = it.message ?: "Gönderiler alınamadı."
            }
        )
        profilePostsLoading = false
    }

    LaunchedEffect(profileFeedback) {
        if (!profileFeedback.isNullOrBlank()) {
            Toast.makeText(context, profileFeedback, Toast.LENGTH_SHORT).show()
            viewModel.clearProfileFeedback()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.clearProfileFeedback()
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            scope.launch {
                isRefreshing = true
                viewModel.refreshAll()
                delay(800)
                isRefreshing = false
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
        ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(responsiveHeroHeight())
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding()
        ) {
            if (user.coverImageUrl.isNotBlank()) {
                AsyncImage(
                    model = user.coverImageUrl,
                    contentDescription = "Kapak fotoğrafı",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.scrim.copy(alpha = 0.12f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileIconAction(
                    icon = Icons.Default.Edit,
                    contentDescription = "Profili düzenle",
                    onClick = onOpenProfileEdit
                )
                ProfileIconAction(
                    icon = Icons.Default.PrivacyTip,
                    contentDescription = "Gizlilik",
                    onClick = onOpenPrivacySettings
                )
                ProfileIconAction(
                    icon = Icons.Default.Refresh,
                    contentDescription = "Yenile",
                    onClick = {
                        scope.launch {
                            isRefreshing = true
                            viewModel.refreshAll()
                            delay(800)
                            isRefreshing = false
                        }
                    }
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = if (compact) 14.dp else 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StoryAvatarRing(
                        imageUrl = user.avatarUrl,
                        hasActiveStory = user.hasActiveStory || user.activeStoryCount > 0 || user.storyCount > 0,
                        hasUnviewedStory = user.hasUnviewedStory,
                        size = if (compact) 76.dp else 96.dp,
                        contentDescription = user.fullName,
                        onClick = {
                            if (user.hasActiveStory || user.activeStoryCount > 0 || user.storyCount > 0) {
                                scope.launch {
                                    viewModel.openUserStories(user.id).fold(
                                        onSuccess = { storyId -> storyId?.let(onStoryClick) },
                                        onFailure = {
                                            Toast.makeText(context, it.message ?: "Hikayeler açılamadı.", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            } else {
                                onCreateStory()
                            }
                        },
                        modifier = Modifier.border(4.dp, MaterialTheme.colorScheme.background, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(if (compact) 12.dp else 18.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ProfileStat(title = "Gönderi", value = user.postCount.toString())
                        ProfileStat(title = "Takipçi", value = user.followerCount.toString(), onClick = { onOpenConnections(user.id, "followers") })
                        ProfileStat(title = "Takip", value = user.followingCount.toString(), onClick = { onOpenConnections(user.id, "following") })
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                AppScreenTitle(
                    text = user.fullName,
                    maxLines = 1
                )
                Text(
                    text = "${user.email} • ${profileVisibilityLabel(user.profileVisibility)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (user.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = user.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (user.interests.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        user.interests.take(5).joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RatingBadge(rating = user.rating)
                    TrustScoreBadge(score = user.trustScore)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "${user.friendCount} arkadaş",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GamificationProfileCard(
                summary = gamificationSummary ?: user.gamification,
                onOpenBadges = onOpenBadges
            )
            PremiumProfileCard(onOpenPremium = onOpenPremium)
        }

        Spacer(modifier = Modifier.height(18.dp))
        if (!user.isOnboardingCompleted || (profileCompletion?.completionPercent ?: user.profileCompletionPercent) < 100) {
            ProfileCompletionCard(user = user, completion = profileCompletion, onClick = { showProfileCompletionSheet = true })
            Spacer(modifier = Modifier.height(14.dp))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onCreatePost,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gönderi")
            }
            FilledTonalButton(
                onClick = onCreateStory,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Hikaye")
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        ProfileTabBar(
            selected = selectedProfileTab,
            onSelected = { selectedProfileTab = it }
        )
        ProfileTabContent(
            selected = selectedProfileTab,
            user = user,
            posts = profilePosts,
            postsLoading = profilePostsLoading,
            postsError = profilePostsError,
            joinedEvents = events.filter { it.participantIds.contains(user.id) || it.participants.any { participant -> participant.userId == user.id } },
            createdEvents = events.filter { it.organizerId == user.id },
            clubs = clubs.filter { it.ownerUserId == user.id || it.isMember || it.isFollowedByCurrentUser },
            onCreatePost = onCreatePost,
            onCreateStory = onCreateStory,
            onOpenPrivacySettings = onOpenPrivacySettings
        )

        if (invitations.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            SectionTitle("Etkinlik Davetleri")
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                invitations.take(5).forEach { invitation ->
                    InvitationCard(
                        invitation = invitation,
                        onAccept = { viewModel.acceptInvitation(invitation.id) },
                        onDecline = { viewModel.declineInvitation(invitation.id) }
                    )
                }
            }
        }

        if (dashboard != null) {
            Spacer(modifier = Modifier.height(24.dp))
            SectionTitle(if (user.role == "VenueOwner" || user.role == "Admin") "Mekan Sahibi Paneli" else "Mekan Başvurusu")
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (user.role == "VenueOwner" || user.role == "Admin") "Operasyon merkezi" else "Mekanını ekle", fontWeight = FontWeight.ExtraBold)
                            Text(
                                if (user.role == "VenueOwner" || user.role == "Admin") {
                                    "Doluluk, gelir ve rezervasyon takibini tam ekranda yönet."
                                } else {
                                    "Saha veya işletme bilgilerini gir, kanıt belgeni yükle ve incelemeye gönder."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onOpenVenueOwnerDashboard,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (user.role == "VenueOwner" || user.role == "Admin") "Detaylı Paneli Aç" else "Başvuru Oluştur", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            VenueOwnerDashboardSection(dashboard = dashboard!!)
        }

        if (user.role == "Admin") {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Admin doğrulama merkezi", fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Kanıt yükleyen sahaları incele, onayla veya gerekçeli reddet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onOpenAdminVenueReview, modifier = Modifier.fillMaxWidth()) {
                        Text("Saha Onaylarını Aç", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (reservations.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            SectionTitle("Rezervasyonlarım")
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                reservations.take(6).forEach { res ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenReservationDetail(res.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.venueName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${res.date} • ${res.startTime} - ${res.endTime}", fontSize = 11.sp, color = Color.Gray)
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primary, contentColor = Color.White) {
                                Text(res.status, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        SectionTitle("Hesap Ayarları")
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column {
                SettingsToggleRow(
                    icon = Icons.Default.Notifications,
                    title = "Bildirim Al",
                    checked = notificationsEnabled,
                    onCheckedChange = { viewModel.setNotificationsEnabled(it) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                SettingsActionRow(
                    icon = Icons.Default.Notifications,
                    title = if (notificationSummary.unreadCount > 0) "Bildirim Merkezi (${notificationSummary.unreadCount})" else "Bildirim Merkezi",
                    onClick = onOpenNotifications
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                SettingsActionRow(
                    icon = Icons.Default.Star,
                    title = "Premium & Planlar",
                    onClick = onOpenPremium
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                SettingsActionRow(
                    icon = Icons.Default.EmojiEvents,
                    title = "Seviye & Rozetler",
                    onClick = onOpenBadges
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                SettingsActionRow(
                    icon = Icons.Default.PrivacyTip,
                    title = "Gizlilik Ayarları",
                    onClick = onOpenPrivacySettings
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                SettingsToggleRow(
                    icon = Icons.Default.GpsFixed,
                    title = "Yakınındakileri Göster",
                    checked = true,
                    onCheckedChange = {
                        Toast.makeText(context, "Yakındaki keşif akışı backend tarafında hazır; cihaz konumu entegrasyonu sonraki aşamada genişletilebilir.", Toast.LENGTH_SHORT).show()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                SettingsActionRow(
                    icon = Icons.Default.PersonAdd,
                    title = "Takip İstekleri",
                    onClick = onOpenFollowRequests
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                SettingsActionRow(
                    icon = Icons.Default.Block,
                    title = "Engellenen Kullanıcılar",
                    onClick = onOpenBlockedUsers
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = {
                viewModel.logoutUser {
                    onLogoutSuccess()
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.error
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(52.dp)
        ) {
            Icon(Icons.Default.ExitToApp, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Çıkış Yap", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(110.dp))
        }
    }

    if (showProfileCompletionSheet) {
        ProfileCompletionSheet(
            user = user,
            viewModel = viewModel,
            onDismiss = { showProfileCompletionSheet = false }
        )
    }
}

@Composable
private fun ProfileCompletionCard(user: User, completion: ProfileCompletionInfo? = null, onClick: () -> Unit) {
    val percent = (completion?.completionPercent ?: user.profileCompletionPercent).coerceIn(0, 100)
    val progress = percent / 100f
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.QueryStats, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Profil tamamlama", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        completion?.nextSuggestion ?: "Fotoğraf, bio ve ilgi alanları profilini daha güvenilir gösterir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("$percent%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(100.dp))
            )
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Eksikleri tamamla")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ProfileCompletionSheet(
    user: User,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var username by remember(user.id) { mutableStateOf(user.username) }
    var birthDate by remember(user.id) { mutableStateOf(user.birthDate) }
    var city by remember(user.id) {
        mutableStateOf(com.example.domain.location.TurkeyLocations.normalizeProvinceAndDistrict(user.city, user.district).first)
    }
    var district by remember(user.id) {
        mutableStateOf(com.example.domain.location.TurkeyLocations.normalizeProvinceAndDistrict(user.city, user.district).second)
    }
    var bio by remember(user.id) { mutableStateOf(user.bio) }
    var avatarUrl by remember(user.id) { mutableStateOf(user.avatarUrl) }
    val selectedInterests = remember(user.id) { mutableStateListOf<String>().also { it.addAll(user.interests) } }
    val selectedPurposes = remember(user.id) { mutableStateListOf<String>().also { it.addAll(user.purposePreferences) } }
    var avatarUploading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var usernameAvailable by remember { mutableStateOf<Boolean?>(null) }
    var usernameChecking by remember { mutableStateOf(false) }
    val interests = listOf("Futbol", "Basketbol", "Voleybol", "Tenis", "Koşu", "Bisiklet", "Kamp", "SUP board", "Yüzme", "Doğa yürüyüşü", "Fitness", "Yoga", "Kahve buluşmaları", "Konser", "Festival", "Networking")
    val purposes = listOf("Etkinliklere katılmak istiyorum", "Yeni arkadaşlar edinmek istiyorum", "Spor grupları bulmak istiyorum", "Kamp/doğa aktiviteleri bulmak istiyorum", "Kendi etkinliğimi oluşturmak istiyorum", "Kulüp/topluluk takip etmek istiyorum")
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            avatarUploading = true
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                avatarUploading = false
                error = "Görsel okunamadı."
                return@launch
            }
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "profile-avatar.jpg"
            viewModel.uploadOnboardingAvatar(bytes, fileName) { result ->
                avatarUploading = false
                result.fold(
                    onSuccess = {
                        avatarUrl = it.avatarUrl
                        error = null
                    },
                    onFailure = { error = it.message ?: "Profil fotoğrafı yüklenemedi." }
                )
            }
        }
    }

    LaunchedEffect(username, user.username) {
        usernameAvailable = null
        if (!Regex("^[A-Za-z0-9._]{3,20}$").matches(username)) return@LaunchedEffect
        if (username.equals(user.username, ignoreCase = true)) {
            usernameAvailable = true
            return@LaunchedEffect
        }
        usernameChecking = true
        delay(450)
        viewModel.checkUsername(username) { result ->
            usernameChecking = false
            usernameAvailable = result.getOrNull()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        AppSheetFormColumn {
            Text("Profilini tamamla", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                "Profil fotoğrafı, kullanıcı adı, şehir, bio ve ilgi alanlarını buradan tamamlayabilirsin.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = "Profil fotoğrafı",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                )
                FilledTonalButton(onClick = { avatarPicker.launch("image/*") }, enabled = !avatarUploading, modifier = Modifier.weight(1f)) {
                    if (avatarUploading) {
                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (avatarUrl.isBlank()) "Fotoğraf yükle" else "Fotoğrafı değiştir",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            AppOutlinedField(
                value = username,
                onValueChange = { username = it; error = null },
                label = "Kullanıcı adı",
                errorText = if (usernameAvailable == false) "Bu kullanıcı adı alınmış." else null,
                supportingText = when {
                    usernameChecking -> "Kontrol ediliyor..."
                    usernameAvailable == true && !username.equals(user.username, ignoreCase = true) -> "Kullanıcı adı uygun."
                    else -> null
                },
                valueFormatter = com.example.domain.validation.UsernameInputFormatter::format,
                significantChar = com.example.domain.validation.UsernameInputFormatter::isSignificant
            )
            AppBirthDateField(
                value = birthDate,
                onValueChange = { birthDate = it; error = null },
                label = "Doğum tarihi",
                placeholder = "1995-06-30"
            )
            AppProvinceDistrictSelectRow(
                province = city,
                onProvinceChange = { city = it; error = null },
                district = district,
                onDistrictChange = { district = it },
                provinceLabel = "İl",
                provinceError = if (error == "Şehir zorunlu.") error else null
            )
            AppOutlinedField(
                value = bio,
                onValueChange = { bio = it },
                label = "Bio",
                singleLine = false,
                minLines = 3,
                maxLines = 6,
                maxLength = 500
            )
            Text("İlgi alanları", fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                interests.forEach { item ->
                    FilterChip(
                        selected = item in selectedInterests,
                        onClick = { if (item in selectedInterests) selectedInterests.remove(item) else selectedInterests.add(item) },
                        label = { Text(item, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
            Text("VibeUp hedefin", fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                purposes.forEach { item ->
                    FilterChip(
                        selected = item in selectedPurposes,
                        onClick = { if (item in selectedPurposes) selectedPurposes.remove(item) else selectedPurposes.add(item) },
                        label = { Text(item, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
            if (!error.isNullOrBlank()) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f), enabled = !saving) { Text("Vazgeç", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Button(
                    onClick = {
                        val birthValidation = com.example.domain.validation.BirthDateValidator.validate(birthDate)
                        error = when {
                            !Regex("^[A-Za-z0-9._]{3,20}$").matches(username) -> "Kullanıcı adı 3-20 karakter olmalı."
                            usernameAvailable == false -> "Bu kullanıcı adı kullanılamaz."
                            !birthValidation.isValid -> birthValidation.errorMessage
                            city.isBlank() -> "Şehir zorunlu."
                            selectedInterests.size < 3 -> "En az 3 ilgi alanı seçmen önerilir."
                            selectedPurposes.isEmpty() -> "En az 1 VibeUp hedefi seçmelisin."
                            else -> null
                        }
                        if (error != null) return@Button
                        saving = true
                        viewModel.saveProfileCompletion(username, com.example.domain.validation.BirthDateInputFormatter.format(birthDate), city, district.ifBlank { null }, bio, selectedInterests.toList(), selectedPurposes.toList(), avatarUrl.ifBlank { null }) { result ->
                            saving = false
                            result.fold(
                                onSuccess = { onDismiss() },
                                onFailure = { error = it.message ?: "Profil kaydedilemedi." }
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !saving,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (saving) {
                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Kaydet")
                }
            }
        }
    }
}

@Composable
private fun ProfileIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(44.dp)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), RoundedCornerShape(8.dp))
    ) {
        Icon(icon, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ProfileStat(title: String, value: String, onClick: (() -> Unit)? = null) {
    val compact = isCompactWidth()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Text(
            text = value,
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PremiumProfileCard(onOpenPremium: () -> Unit) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpenPremium
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary) {
                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.padding(8.dp).size(18.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Premium & Planlar",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Planını gör, kullanım limitlerini takip et",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun GamificationProfileCard(
    summary: GamificationSummary?,
    onOpenBadges: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpenBadges
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.padding(8.dp).size(18.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (summary != null) "Seviye ${summary.level} • ${summary.levelName}" else "Seviye & rozetler",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (summary != null) {
                            "${summary.totalXp} XP • ${summary.earnedBadgeCount} rozet"
                        } else {
                            "İlerlemeni ve rozetlerini görüntüle"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null)
            }
            if (summary != null) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { summary.progressToNextLevelPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
            if (summary != null && summary.featuredBadges.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    summary.featuredBadges.take(3).forEach { badge ->
                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.primary) {
                            Text(
                                text = badge.name,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileTabBar(
    selected: String,
    onSelected: (String) -> Unit
) {
    val tabs = listOf(
        "Gönderiler" to Icons.Default.GridOn,
        "Etkinlikler" to Icons.Default.CalendarMonth,
        "Kulüpler" to Icons.Default.Groups,
        "Hakkında" to Icons.Default.Info
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsiveHorizontalPadding()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEach { (label, icon) ->
            val isSelected = selected == label
            Surface(
                onClick = { onSelected(label) },
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                tonalElevation = if (isSelected) 2.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ProfileTabContent(
    selected: String,
    user: User,
    posts: List<SocialPost>,
    postsLoading: Boolean,
    postsError: String?,
    joinedEvents: List<Event>,
    createdEvents: List<Event>,
    clubs: List<Club>,
    onCreatePost: () -> Unit,
    onCreateStory: () -> Unit,
    onOpenPrivacySettings: () -> Unit
) {
    Spacer(modifier = Modifier.height(14.dp))
    when (selected) {
        "Gönderiler" -> ProfilePostsSection(
            posts = posts,
            isLoading = postsLoading,
            error = postsError,
            onCreatePost = onCreatePost
        )
        "Etkinlikler" -> ProfileEventSummaryCard(user = user, joinedEvents = joinedEvents, createdEvents = createdEvents)
        "Kulüpler" -> ProfileClubsSection(clubs = clubs, onCreateStory = onCreateStory)
        else -> ProfileAboutCard(user = user, onOpenPrivacySettings = onOpenPrivacySettings)
    }
}

@Composable
private fun ProfilePostsSection(
    posts: List<SocialPost>,
    isLoading: Boolean,
    error: String?,
    onCreatePost: () -> Unit
) {
    when {
        isLoading -> ProfileLoadingCard("Gönderiler yükleniyor...")
        error != null && posts.isEmpty() -> ProfileEmptyFeatureCard(
            icon = Icons.Default.GridOn,
            title = "Gönderiler alınamadı",
            description = error,
            actionText = "Gönderi Paylaş",
            onAction = onCreatePost
        )
        posts.isEmpty() -> ProfileEmptyFeatureCard(
            icon = Icons.Default.GridOn,
            title = "Henüz gönderi yok",
            description = "Profil akışında fotoğraf, video, metin ve etkinlik bağlantılı gönderiler burada listelenecek.",
            actionText = "Gönderi Paylaş",
            onAction = onCreatePost
        )
        else -> Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfilePostMetric("Medya", posts.count { it.media.isNotEmpty() }.toString(), Modifier.weight(1f))
                ProfilePostMetric("Beğeni", posts.sumOf { it.likeCount }.toString(), Modifier.weight(1f))
                ProfilePostMetric("Yorum", posts.sumOf { it.commentCount }.toString(), Modifier.weight(1f))
            }
            ProfilePostGrid(posts = posts, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ProfilePostMetric(title: String, value: String, modifier: Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProfilePostPreviewCard(post: SocialPost) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = post.authorAvatarUrl,
                    contentDescription = post.authorFullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(post.authorFullName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${post.createdAt} • ${profileVisibilityLabel(post.visibility)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (post.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(post.text, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            val media = post.media.firstOrNull()
            if (media != null) {
                Spacer(modifier = Modifier.height(10.dp))
                SocialMediaCarousel(
                    media = post.media,
                    height = 190.dp,
                    compact = true,
                    modifier = Modifier
                        .fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("${post.likeCount} beğeni", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("${post.commentCount} yorum", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${post.saveCount} kayıt", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ProfileLoadingCard(text: String) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(text, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProfileEmptyFeatureCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    actionText: String,
    onAction: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(12.dp))
            AppSectionTitle(text = title)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                description,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(8.dp), modifier = Modifier.height(44.dp)) {
                Text(actionText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ProfileEventSummaryCard(user: User, joinedEvents: List<Event>, createdEvents: List<Event>) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppSectionTitle(text = "Etkinlik görünürlüğü")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Katılım", user.joinedEventCount.toString(), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                MetricCard("Oluşturdu", user.createdEventCount.toString(), MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
            }
            PrivacyInfoRow(Icons.Default.CalendarMonth, "Katıldığı etkinlikler", profileVisibilityLabel(user.joinedEventsVisibility))
            PrivacyInfoRow(Icons.Default.Campaign, "Oluşturduğu etkinlikler", profileVisibilityLabel(user.createdEventsVisibility))
            PrivacyInfoRow(Icons.Default.Lock, "Geçmiş/Aktif ayarı", buildString {
                append(if (user.showPastEvents) "Geçmiş açık" else "Geçmiş gizli")
                append(" • ")
                append(if (user.showActiveEvents) "Aktif açık" else "Aktif gizli")
            })
            if (createdEvents.isNotEmpty()) {
                AppSectionTitle(text = "Oluşturdukların")
                createdEvents.take(4).forEach { event ->
                    ProfileEventRow(event = event)
                }
            }
            if (joinedEvents.isNotEmpty()) {
                AppSectionTitle(text = "Katıldıkların")
                joinedEvents.take(4).forEach { event ->
                    ProfileEventRow(event = event)
                }
            }
        }
    }
}

@Composable
private fun ProfileEventRow(event: Event) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(event.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${event.district}, ${event.city} • ${event.startDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(event.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ProfileClubsSection(clubs: List<Club>, onCreateStory: () -> Unit) {
    if (clubs.isEmpty()) {
        ProfileEmptyFeatureCard(
            icon = Icons.Default.Groups,
            title = "Kulüp vitrini",
            description = "Takip ettiğin kulüpler, üye olduğun gruplar ve kulüp etkinlikleri burada görünecek.",
            actionText = "Hikaye Paylaş",
            onAction = onCreateStory
        )
        return
    }

    Column(
        modifier = Modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        clubs.forEach { club ->
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = club.avatarUrl,
                        contentDescription = club.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        AppCardTitle(text = club.name, maxLines = 1)
                        Text(club.description.ifBlank { club.visibility }, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${club.followerCount} takipçi • ${club.memberCount} üye", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileAboutCard(user: User, onOpenPrivacySettings: () -> Unit) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppSectionTitle(text = "Hakkında")
            Text(
                user.bio.ifBlank { "Bio eklenmemiş. Profilini daha canlı göstermek için kısa bir açıklama ekleyebilirsin." },
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (user.interests.isNotEmpty()) {
                Text(user.interests.joinToString(" • "), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
            PrivacyInfoRow(Icons.Default.PrivacyTip, "Profil", profileVisibilityLabel(user.profileVisibility))
            PrivacyInfoRow(Icons.Default.Notifications, "Mesaj izni", messagePermissionLabel(user.messagePermission))
            Button(
                onClick = onOpenPrivacySettings,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("Gizlilik Ayarlarını Düzenle", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PrivacyInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(title, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun profileVisibilityLabel(value: String): String = when (value.lowercase()) {
    "public" -> "Herkes"
    "followers" -> "Takipçiler"
    "friends" -> "Arkadaşlar"
    "private", "onlyme" -> "Sadece ben"
    else -> value
}

private fun messagePermissionLabel(value: String): String = when (value.lowercase()) {
    "everyone" -> "Herkes"
    "followers" -> "Takipçiler"
    "friends" -> "Arkadaşlar"
    "none" -> "Kapalı"
    else -> value
}

@Composable
private fun MetricCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = accent)
            Text(text = title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(start = responsiveHorizontalPadding(), end = responsiveHorizontalPadding(), bottom = 12.dp),
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun InvitationCard(
    invitation: EventInvitation,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(invitation.eventTitle, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "${invitation.invitedByUserName} davet etti • ${invitation.createdAt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = invitation.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (!invitation.message.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = invitation.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
            }
            if (invitation.status.equals("Pending", ignoreCase = true)) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onAccept, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp)) {
                        Text("Katıl")
                    }
                    Button(
                        onClick = onDecline,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Reddet")
                    }
                }
            }
        }
    }
}

@Composable
private fun VenueOwnerDashboardSection(dashboard: VenueOwnerDashboard) {
    Column(
        modifier = Modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("Mekan", dashboard.venueCount.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            MetricCard("Aktif Slot", dashboard.activeSlotCount.toString(), MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("Bugünkü Rezervasyon", dashboard.todayReservationCount.toString(), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
            MetricCard("Aylık Tahmini Gelir", "${dashboard.monthlyRevenueEstimate.toInt()} ₺", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }

        dashboard.venues.take(3).forEach { venue ->
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(venue.name, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${venue.type} • ${venue.reservedSlots}/${venue.totalSlots} dolu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${venue.pricePerHour.toInt()} ₺",
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (dashboard.recentReservations.isNotEmpty()) {
            Text(
                text = "Son Rezervasyonlar",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            dashboard.recentReservations.take(4).forEach { reservation ->
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.QueryStats, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(reservation.venueName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${reservation.startTime} - ${reservation.endTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${reservation.totalAmount.toInt()} ₺", fontWeight = FontWeight.ExtraBold)
                            Text(
                                reservation.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(14.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(14.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium)
        }
        Text("Aç", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    }
}
