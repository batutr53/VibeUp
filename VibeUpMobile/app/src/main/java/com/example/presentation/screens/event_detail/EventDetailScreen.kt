package com.example.presentation.screens.event_detail

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.VibeUpApp
import com.example.domain.model.Event
import com.example.domain.repository.NetworkResult
import com.example.presentation.components.CategoryIcon
import com.example.presentation.components.RatingBadge
import com.example.presentation.components.TrustScoreBadge
import com.example.presentation.components.getCategoryColor
import com.example.presentation.viewmodel.AppViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(
    viewModel: AppViewModel,
    eventId: String,
    onBackClick: () -> Unit,
    onNavigateToChat: (String) -> Unit,
    onShareEvent: (String) -> Unit = {},
    onReportEvent: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as VibeUpApp).container
    val currentUser by viewModel.currentUser.collectAsState()
    val joinStatus by viewModel.joinStatus.collectAsState()
    val inviteCandidates by viewModel.inviteCandidates.collectAsState()
    val isSearchingInviteCandidates by viewModel.isSearchingInviteCandidates.collectAsState()
    val inviteFeedback by viewModel.inviteFeedback.collectAsState()
    val isSendingInvite by viewModel.isSendingInvite.collectAsState()

    var chatRoomId by remember(eventId) { mutableStateOf<String?>(null) }
    var showInviteSheet by remember { mutableStateOf(false) }
    var inviteQuery by remember { mutableStateOf("") }
    var inviteMessage by remember { mutableStateOf("") }
    var selectedInviteUserId by remember { mutableStateOf<String?>(null) }
    var event by remember(eventId) { mutableStateOf<Event?>(null) }
    var isEventLoading by remember(eventId) { mutableStateOf(true) }
    var eventLoadError by remember(eventId) { mutableStateOf<String?>(null) }
    var isChatLoading by remember(eventId) { mutableStateOf(true) }

    LaunchedEffect(eventId, joinStatus) {
        isEventLoading = true
        eventLoadError = null
        event = try {
            viewModel.getEventDetail(eventId)
        } catch (error: Exception) {
            eventLoadError = error.message ?: "Etkinlik detayı alınamadı."
            null
        }
        isEventLoading = false
    }

    // Trigger toast when joining
    LaunchedEffect(joinStatus) {
        joinStatus?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearJoinStatus()
        }
    }

    LaunchedEffect(inviteFeedback) {
        inviteFeedback?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearInviteFeedback()
        }
    }

    LaunchedEffect(eventId, joinStatus) {
        isChatLoading = true
        chatRoomId = null
        when (val result = appContainer.chatRepository.getMyChats()) {
            is NetworkResult.Success -> {
                chatRoomId = result.data.firstOrNull { it.eventId == eventId }?.id
            }
            else -> Unit
        }
        isChatLoading = false
    }

    val eventDetail = event

    if (isEventLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (eventDetail == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(eventLoadError ?: "Etkinlik bulunamadı.", fontWeight = FontWeight.Bold)
        }
        return
    }

    val isUserPart = remember(event, currentUser) {
        currentUser?.let { user -> event?.participantIds?.contains(user.id) } ?: false
    }
    val isOrganizer = remember(eventDetail, currentUser) {
        currentUser?.id == eventDetail.organizerId
    }
    val isFull = remember(eventDetail) { eventDetail.currentParticipants >= eventDetail.maxParticipants }
    val isInWaitlist = remember(eventDetail) { eventDetail.isInWaitlistByCurrentUser }
    val availableInviteCandidates = remember(inviteCandidates, eventDetail) {
        inviteCandidates.filterNot { candidate ->
            candidate.id == eventDetail.organizerId || eventDetail.participantIds.contains(candidate.id)
        }
    }

    val themeColor = getCategoryColor(eventDetail.category)

    LaunchedEffect(showInviteSheet, inviteQuery) {
        if (!showInviteSheet) return@LaunchedEffect
        val normalized = inviteQuery.trim()
        if (normalized.length < 2) {
            viewModel.clearInviteCandidates()
            return@LaunchedEffect
        }

        delay(350)
        if (normalized == inviteQuery.trim()) {
            viewModel.searchInviteCandidates(normalized)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Etkinlik Detayı", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = { onReportEvent(eventId) }) {
                        Icon(Icons.Default.Flag, contentDescription = "Şikayet et")
                    }
                    IconButton(onClick = { onShareEvent(eventId) }) {
                        Icon(Icons.Default.IosShare, contentDescription = "Paylaş")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            // Persistent bottom button bar
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Katılım Bedeli",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Text(
                            text = if (eventDetail.pricePerPerson == 0.0) "Ücretsiz" else "${eventDetail.pricePerPerson.toInt()} ₺",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Button changes adaptively if user already joined
                    if (isOrganizer || isUserPart) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {},
                                enabled = false,
                                colors = ButtonDefaults.buttonColors(
                                    disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                    disabledContentColor = themeColor
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isOrganizer) "Organizatörsün" else "Katıldın", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { chatRoomId?.let(onNavigateToChat) },
                                enabled = chatRoomId != null && !isChatLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = themeColor,
                                    contentColor = Color.White,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(52.dp)
                            ) {
                                if (isChatLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.ChatBubble, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sohbet", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.End) {
                            if (isFull) {
                                Button(
                                    onClick = {
                                        if (isInWaitlist) {
                                            viewModel.requestLeaveEventWaitlist(eventDetail.id)
                                        } else {
                                            viewModel.requestJoinEventWaitlist(eventDetail.id)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isInWaitlist) MaterialTheme.colorScheme.secondaryContainer else themeColor,
                                        contentColor = if (isInWaitlist) MaterialTheme.colorScheme.onSecondaryContainer else Color.White
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .width(180.dp)
                                        .height(52.dp)
                                ) {
                                    Text(
                                        text = if (isInWaitlist) "Sıradan Çık" else "Sıraya Gir",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "${eventDetail.waitlistCount} kişi bekliyor",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    modifier = Modifier.padding(top = 6.dp, end = 6.dp)
                                )
                            } else {
                                Button(
                                    onClick = {
                                        viewModel.requestJoinEvent(eventDetail.id)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = themeColor,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                                .width(180.dp)
                                                .height(52.dp)
                                ) {
                                    Text(
                                        text = if (eventDetail.requiresApproval) "Katılım İsteği Gönder" else "Hemen Katıl",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
        ) {
            if (eventDetail.imageUrl.isNotBlank()) {
                coil.compose.AsyncImage(
                    model = eventDetail.imageUrl,
                    contentDescription = "Etkinlik görseli",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .background(themeColor.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(themeColor.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CategoryIcon(category = eventDetail.category, tint = themeColor, modifier = Modifier.size(36.dp))
                    }
                }
            }

            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = eventDetail.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 32.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                
                Spacer(modifier = Modifier.height(12.dp))

                // Location Badge and Level badge
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SuggestionChip(
                        onClick = {},
                        label = { Text(eventDetail.level) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            labelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                    SuggestionChip(
                        onClick = {},
                        label = { Text(if (eventDetail.requiresApproval) "Organizatör Onaylı" else "Doğrudan Katılım") }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Primary Details Card (Time, Place, Host info)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Date Slot
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(MaterialTheme.colorScheme.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Tarih ve Saat", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(eventDetail.startDate, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            }
                        }

                        // Address Location Slot
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(MaterialTheme.colorScheme.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Konum", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(eventDetail.locationName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text("${eventDetail.district}, ${eventDetail.city}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                        }

                        // Participants counts slot
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(MaterialTheme.colorScheme.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Katılımcılar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    Text(
                                        "${eventDetail.currentParticipants} / ${eventDetail.maxParticipants}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { eventDetail.currentParticipants.toFloat() / eventDetail.maxParticipants.toFloat() },
                                    color = themeColor,
                                    trackColor = themeColor.copy(alpha = 0.15f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                if (eventDetail.waitlistCount > 0) {
                                    Text(
                                        text = "Bekleme listesi: ${eventDetail.waitlistCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Description Title
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Açıklama",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = eventDetail.description,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )

                // 3. Football Section (SportDetails match) - Display extra visual layout
                if (eventDetail.category.lowercase() == "futbol" && eventDetail.sportDetails != null) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "Maç Bilgileri (Futbol)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Grid4x4, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Maç Türü", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(eventDetail.sportDetails.matchType, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.PersonSearch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Eksik Oyuncu", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text("${eventDetail.sportDetails.missingPlayerCount} Oyuncu", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.error)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Seviye", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(eventDetail.sportDetails.skillLevel, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                // 4. Organizer detailed details
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Organizatör",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = eventDetail.organizerName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RatingBadge(rating = eventDetail.organizerRating)
                                Spacer(modifier = Modifier.width(8.dp))
                                TrustScoreBadge(score = 98)
                            }
                        }
                        IconButton(onClick = { chatRoomId?.let(onNavigateToChat) }, enabled = chatRoomId != null) {
                            Icon(Icons.Default.Chat, contentDescription = "Mesaj Gönder", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                if (isOrganizer) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = themeColor.copy(alpha = 0.08f)
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Katılımcı Davet Et",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "İstediğin kullanıcıyı arayıp etkinliğe doğrudan davet gönderebilirsin.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        showInviteSheet = true
                                        inviteQuery = ""
                                        inviteMessage = ""
                                        selectedInviteUserId = null
                                        viewModel.clearInviteCandidates()
                                    },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = themeColor.copy(alpha = 0.16f),
                                        contentColor = themeColor
                                    )
                                ) {
                                    Icon(Icons.Default.PersonAddAlt1, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Davet Et", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 5. Active Participants Roster
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Mevcut Katılımcılar Roster'ı",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (eventDetail.participants.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Henüz katılımcı görünmüyor.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        eventDetail.participants.forEachIndexed { idx, participant ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = participant.fullName.take(1),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = participant.fullName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = participant.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                    )
                                }
                                if (participant.userId == eventDetail.organizerId || idx == 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)) {
                                        Text("Organizatör", modifier = Modifier.padding(4.dp), color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }

    if (showInviteSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showInviteSheet = false
                viewModel.clearInviteCandidates()
            },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Etkinliğe Davet Gönder",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = "Kullanıcı ara, seç ve istersen kısa bir not ekle.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
                )

                OutlinedTextField(
                    value = inviteQuery,
                    onValueChange = {
                        inviteQuery = it
                        selectedInviteUserId = null
                    },
                    label = { Text("İsim, e-posta veya telefon ara") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                )

                OutlinedTextField(
                    value = inviteMessage,
                    onValueChange = { inviteMessage = it.take(180) },
                    label = { Text("Davet notu (opsiyonel)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    minLines = 3,
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp)
                )

                Text(
                    text = "${inviteMessage.length}/180",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 6.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                when {
                    inviteQuery.trim().length < 2 -> {
                        InviteHintCard("Aramaya başlamak için en az 2 karakter yaz.")
                    }
                    isSearchingInviteCandidates -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    availableInviteCandidates.isEmpty() -> {
                        InviteHintCard("Davet edilebilecek eşleşen kullanıcı bulunamadı.")
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            availableInviteCandidates.take(8).forEach { user ->
                                val isSelected = selectedInviteUserId == user.id
                                Card(
                                    onClick = { selectedInviteUserId = user.id },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) {
                                            themeColor.copy(alpha = 0.12f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .background(themeColor.copy(alpha = 0.14f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = user.fullName.take(1),
                                                color = themeColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(user.fullName, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = user.email.ifBlank { user.phone },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = themeColor)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        val selectedUserId = selectedInviteUserId ?: return@Button
                        viewModel.sendEventInvitation(
                            eventId = eventDetail.id,
                            invitedUserId = selectedUserId,
                            message = inviteMessage
                        ) {
                            showInviteSheet = false
                            inviteQuery = ""
                            inviteMessage = ""
                            selectedInviteUserId = null
                            viewModel.clearInviteCandidates()
                        }
                    },
                    enabled = selectedInviteUserId != null && !isSendingInvite,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = themeColor,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    if (isSendingInvite) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    } else {
                        Icon(Icons.Default.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Daveti Gönder", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun InviteHintCard(text: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
