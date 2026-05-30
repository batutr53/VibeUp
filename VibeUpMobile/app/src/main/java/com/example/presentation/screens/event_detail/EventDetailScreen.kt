package com.example.presentation.screens.event_detail

import android.content.Intent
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
import com.example.domain.model.EventAdvancedStats
import com.example.domain.model.EventOrganizerPremiumCapabilities
import com.example.domain.repository.NetworkResult
import com.example.presentation.components.CategoryIcon
import com.example.presentation.components.RatingBadge
import com.example.presentation.components.TrustScoreBadge
import com.example.presentation.components.getCategoryColor
import com.example.presentation.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(
    viewModel: AppViewModel,
    eventId: String,
    onBackClick: () -> Unit,
    onNavigateToChat: (String) -> Unit,
    onShareEvent: (String) -> Unit = {},
    onReportEvent: (String) -> Unit = {},
    onOpenPremium: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as VibeUpApp).container
    val scope = rememberCoroutineScope()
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
    var selectedInviteUserIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var event by remember(eventId) { mutableStateOf<Event?>(null) }
    var isEventLoading by remember(eventId) { mutableStateOf(true) }
    var eventLoadError by remember(eventId) { mutableStateOf<String?>(null) }
    var isChatLoading by remember(eventId) { mutableStateOf(true) }
    var organizerPremium by remember(eventId) { mutableStateOf<EventOrganizerPremiumCapabilities?>(null) }
    var announcementText by remember(eventId) { mutableStateOf("") }
    var pinAnnouncement by remember(eventId) { mutableStateOf(true) }
    var isSendingAnnouncement by remember(eventId) { mutableStateOf(false) }
    var showCheckInDialog by remember(eventId) { mutableStateOf(false) }
    var showQrScanner by remember(eventId) { mutableStateOf(false) }
    var checkInPayload by remember(eventId) { mutableStateOf("") }
    var advancedStats by remember(eventId) { mutableStateOf<EventAdvancedStats?>(null) }
    var aiPrompt by remember(eventId) { mutableStateOf("") }
    var aiResult by remember(eventId) { mutableStateOf<String?>(null) }
    var isGeneratingAi by remember(eventId) { mutableStateOf(false) }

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

    LaunchedEffect(eventId, isOrganizer) {
        if (isOrganizer) {
            viewModel.loadEventOrganizerPremium(eventId) { result ->
                result.onSuccess {
                    organizerPremium = it
                    if (it.advancedStats) {
                        viewModel.loadEventAdvancedStats(eventId) { statsResult ->
                            statsResult.onSuccess { stats -> advancedStats = stats }
                        }
                    }
                }
            }
        }
    }

    val isFull = remember(eventDetail) { eventDetail.currentParticipants >= eventDetail.maxParticipants }
    val isInWaitlist = remember(eventDetail) { eventDetail.isInWaitlistByCurrentUser }
    val availableInviteCandidates = remember(inviteCandidates, eventDetail) {
        inviteCandidates.filterNot { candidate ->
            candidate.id == eventDetail.organizerId || eventDetail.participantIds.contains(candidate.id)
        }
    }

    val themeColor = getCategoryColor(eventDetail.category)

    if (eventDetail.friendsGoing.friendsCount > 0) {
        LaunchedEffect(eventDetail.id, eventDetail.friendsGoing.friendsCount) {
            // Backend now sends friends-going context with event detail; no extra call is needed here.
        }
    }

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
                    IconButton(onClick = {
                        viewModel.createEventShareLink(eventId) { result ->
                            result.onSuccess { shareText ->
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Etkinliği paylaş"))
                            }.onFailure {
                                onShareEvent(eventId)
                            }
                        }
                    }) {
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
                        CategoryIcon(
                            category = eventDetail.category,
                            iconName = eventDetail.categoryIconName,
                            tint = themeColor,
                            modifier = Modifier.size(36.dp)
                        )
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
                    OrganizerPremiumPanel(
                        capabilities = organizerPremium,
                        onOpenPremium = onOpenPremium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OrganizerManagementPanel(
                        event = eventDetail,
                        announcementText = announcementText,
                        onAnnouncementTextChange = { announcementText = it.take(1000) },
                        pinAnnouncement = pinAnnouncement,
                        onPinAnnouncementChange = { pinAnnouncement = it },
                        isSendingAnnouncement = isSendingAnnouncement,
                        canSendAnnouncement = chatRoomId != null,
                        qrCheckInEnabled = organizerPremium?.qrCheckIn == true,
                        advancedStats = advancedStats,
                        advancedStatsEnabled = organizerPremium?.advancedStats == true,
                        noShowAnalysisEnabled = organizerPremium?.noShowAnalysis == true,
                        aiAssistantEnabled = organizerPremium?.aiEventAssistant == true,
                        aiPrompt = aiPrompt,
                        aiResult = aiResult,
                        isGeneratingAi = isGeneratingAi,
                        onAiPromptChange = { aiPrompt = it.take(400) },
                        onOpenPremium = onOpenPremium,
                        onApproveParticipant = { participantId ->
                            viewModel.approveEventParticipant(eventDetail.id, participantId) { result ->
                                result.onSuccess { event = it }
                            }
                        },
                        onRejectParticipant = { participantId ->
                            viewModel.rejectEventParticipant(eventDetail.id, participantId) { result ->
                                result.onSuccess { event = it }
                            }
                        },
                        onSendAnnouncement = {
                            val roomId = chatRoomId
                            val text = announcementText.trim()
                            if (roomId != null && text.isNotBlank()) {
                                isSendingAnnouncement = true
                                scope.launch {
                                    when (val result = appContainer.chatRepository.createAnnouncement(roomId, text, pinAnnouncement)) {
                                        is NetworkResult.Success -> {
                                            announcementText = ""
                                            Toast.makeText(context, "Duyuru gönderildi.", Toast.LENGTH_SHORT).show()
                                        }
                                        is NetworkResult.Error -> Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                                        NetworkResult.Loading -> Unit
                                    }
                                    isSendingAnnouncement = false
                                }
                            }
                        },
                        onCheckInParticipant = { participantUserId ->
                            viewModel.performEventQrCheckIn(eventDetail.id, participantUserId) { result ->
                                result.onSuccess {
                                    event = it
                                    viewModel.loadEventAdvancedStats(eventDetail.id) { statsResult ->
                                        statsResult.onSuccess { stats -> advancedStats = stats }
                                    }
                                }
                            }
                        },
                        onOpenQrScanner = {
                            showQrScanner = true
                        },
                        onOpenManualCheckIn = {
                            checkInPayload = ""
                            showCheckInDialog = true
                        },
                        onGenerateAi = {
                            val prompt = aiPrompt.trim()
                            if (prompt.isNotBlank()) {
                                isGeneratingAi = true
                                viewModel.generateEventAiContent(eventDetail.id, prompt, "announcement") { result ->
                                    result.fold(
                                        onSuccess = { generated ->
                                            aiResult = generated
                                            announcementText = generated
                                        },
                                        onFailure = { Toast.makeText(context, it.message ?: "AI içerik üretilemedi.", Toast.LENGTH_SHORT).show() }
                                    )
                                    isGeneratingAi = false
                                }
                            }
                        }
                    )
                }

                if (eventDetail.friendsGoing.friendsCount > 0) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = themeColor.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = themeColor)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${eventDetail.friendsGoing.friendsCount} arkadaşın bu etkinliğe katılıyor",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Beraber gitmek ister misiniz?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                                )
                            }
                            eventDetail.friendsGoing.friends.take(3).forEach {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(themeColor.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(it.fullName.take(1), fontWeight = FontWeight.Bold, color = themeColor)
                                }
                            }
                        }
                    }
                }

                if (eventDetail.canInviteFriends || isOrganizer) {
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
                                        selectedInviteUserIds = emptySet()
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
                                        text = if (participant.isCheckedIn) {
                                            "Check-in: ${participant.checkedInAt ?: "tamamlandı"}"
                                        } else {
                                            participant.status
                                        },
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

    if (showQrScanner) {
        EventQrScannerSheet(
            onDismiss = { showQrScanner = false },
            onPayloadScanned = { payload ->
                val participantUserId = parseCheckInUserId(payload)
                if (participantUserId.isNullOrBlank()) {
                    Toast.makeText(context, "Geçerli bir QR içeriği okunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.performEventQrCheckIn(eventDetail.id, participantUserId) { result ->
                        result.fold(
                            onSuccess = {
                                event = it
                                viewModel.loadEventAdvancedStats(eventDetail.id) { statsResult ->
                                    statsResult.onSuccess { stats -> advancedStats = stats }
                                }
                                showQrScanner = false
                            },
                            onFailure = {
                                Toast.makeText(context, it.message ?: "Check-in başarısız.", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        )
    }

    if (showCheckInDialog) {
        AlertDialog(
            onDismissRequest = { showCheckInDialog = false },
            title = { Text("QR Check-in") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("QR payload, kullanıcı ID veya VibeUp check-in linkini yapıştır.")
                    OutlinedTextField(
                        value = checkInPayload,
                        onValueChange = { checkInPayload = it.take(300) },
                        label = { Text("QR içeriği") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val participantUserId = parseCheckInUserId(checkInPayload)
                    if (participantUserId.isNullOrBlank()) {
                        Toast.makeText(context, "Geçerli bir QR içeriği gir.", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.performEventQrCheckIn(eventDetail.id, participantUserId) { result ->
                            result.onSuccess {
                                event = it
                                viewModel.loadEventAdvancedStats(eventDetail.id) { statsResult ->
                                    statsResult.onSuccess { stats -> advancedStats = stats }
                                }
                                showCheckInDialog = false
                                checkInPayload = ""
                            }
                        }
                    }
                }) {
                    Text("Check-in Yap")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCheckInDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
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
                                val isSelected = selectedInviteUserIds.contains(user.id)
                                Card(
                                    onClick = {
                                        selectedInviteUserIds = if (isSelected) {
                                            selectedInviteUserIds - user.id
                                        } else {
                                            selectedInviteUserIds + user.id
                                        }
                                    },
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
                                                text = buildString {
                                                    if (user.username.isNotBlank()) append("@${user.username} • ")
                                                    if (user.mutualFriendsCount > 0) append("${user.mutualFriendsCount} ortak • ")
                                                    append(inviteRelationshipLabel(user.relationshipStatus))
                                                },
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
                        val selectedUsers = selectedInviteUserIds.toList()
                        if (selectedUsers.isEmpty()) return@Button
                        viewModel.sendEventInvitations(
                            eventId = eventDetail.id,
                            userIds = selectedUsers,
                            message = inviteMessage
                        ) {
                            showInviteSheet = false
                            inviteQuery = ""
                            inviteMessage = ""
                            selectedInviteUserIds = emptySet()
                            viewModel.clearInviteCandidates()
                        }
                    },
                    enabled = selectedInviteUserIds.isNotEmpty() && !isSendingInvite,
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
                    Text(if (selectedInviteUserIds.size > 1) "${selectedInviteUserIds.size} Daveti Gönder" else "Daveti Gönder", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun OrganizerManagementPanel(
    event: Event,
    announcementText: String,
    onAnnouncementTextChange: (String) -> Unit,
    pinAnnouncement: Boolean,
    onPinAnnouncementChange: (Boolean) -> Unit,
    isSendingAnnouncement: Boolean,
    canSendAnnouncement: Boolean,
    qrCheckInEnabled: Boolean,
    advancedStats: EventAdvancedStats?,
    advancedStatsEnabled: Boolean,
    noShowAnalysisEnabled: Boolean,
    aiAssistantEnabled: Boolean,
    aiPrompt: String,
    aiResult: String?,
    isGeneratingAi: Boolean,
    onAiPromptChange: (String) -> Unit,
    onOpenPremium: () -> Unit,
    onApproveParticipant: (String) -> Unit,
    onRejectParticipant: (String) -> Unit,
    onSendAnnouncement: () -> Unit,
    onCheckInParticipant: (String) -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenManualCheckIn: () -> Unit,
    onGenerateAi: () -> Unit
) {
    val approvedParticipants = event.participants.filter { it.status.equals("Approved", ignoreCase = true) }
    val pendingParticipants = event.participants.filter { it.status.equals("Pending", ignoreCase = true) }
    val rejectedParticipants = event.participants.filter { it.status.equals("Rejected", ignoreCase = true) }
    val checkedInCount = approvedParticipants.count { it.isCheckedIn }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Organizer Pro Panel", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "${approvedParticipants.size} onaylı • $checkedInCount check-in • ${event.waitlistCount} sırada",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OrganizerMetricChip("Doluluk", "${event.currentParticipants}/${event.maxParticipants}", Modifier.weight(1f))
                OrganizerMetricChip("Bekleyen", pendingParticipants.size.toString(), Modifier.weight(1f))
                OrganizerMetricChip("Geldi", checkedInCount.toString(), Modifier.weight(1f))
            }

            Text("Gelişmiş İstatistikler", fontWeight = FontWeight.Bold)
            if (!advancedStatsEnabled) {
                Text(
                    text = "Doluluk, check-in oranı ve no-show analizi Organizer Pro ile açılır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onOpenPremium, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("İstatistikleri Aç")
                }
            } else {
                val stats = advancedStats ?: EventAdvancedStats(
                    totalParticipants = event.participants.size,
                    approved = approvedParticipants.size,
                    pending = pendingParticipants.size,
                    rejected = rejectedParticipants.size,
                    checkedIn = checkedInCount,
                    noShow = approvedParticipants.count { !it.isCheckedIn },
                    approvalRate = if (event.participants.isEmpty()) 0.0 else approvedParticipants.size * 100.0 / event.participants.size,
                    checkInRate = if (approvedParticipants.isEmpty()) 0.0 else checkedInCount * 100.0 / approvedParticipants.size
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrganizerProgressRow("Onay oranı", stats.approvalRate)
                    OrganizerProgressRow("Check-in oranı", stats.checkInRate)
                    if (noShowAnalysisEnabled) {
                        OrganizerMetricChip("No-show riski", stats.noShow.toString(), Modifier.fillMaxWidth())
                    }
                }
            }

            Text("QR Check-in", fontWeight = FontWeight.Bold)
            if (!qrCheckInEnabled) {
                Text(
                    text = "QR check-in Organizer Pro ile açılır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onOpenPremium, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Lock, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Organizer Pro'ya Geç")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onOpenQrScanner, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("QR Tara")
                    }
                    OutlinedButton(onClick = onOpenManualCheckIn, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                        Text("Kod Gir")
                    }
                }
                val nextParticipants = approvedParticipants.filterNot { it.isCheckedIn }.take(5)
                if (nextParticipants.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        nextParticipants.forEach { participant ->
                            CheckInParticipantRow(
                                participantName = participant.fullName,
                                qrPayload = buildCheckInPayload(event.id, participant.userId),
                                onCheckIn = { onCheckInParticipant(participant.userId) }
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (approvedParticipants.isEmpty()) "Henüz onaylı katılımcı yok." else "Tüm onaylı katılımcılar check-in yaptı.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text("Onay Bekleyen Katılımcılar", fontWeight = FontWeight.Bold)
            if (pendingParticipants.isEmpty()) {
                Text(
                    text = "Şu an onay bekleyen katılımcı yok.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pendingParticipants.forEach { participant ->
                        ParticipantApprovalRow(
                            name = participant.fullName,
                            joinedAt = participant.joinedAt,
                            onApprove = { onApproveParticipant(participant.id) },
                            onReject = { onRejectParticipant(participant.id) }
                        )
                    }
                }
            }

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Text("AI Etkinlik Asistanı", fontWeight = FontWeight.Bold)
            if (!aiAssistantEnabled) {
                Text(
                    text = "Duyuru ve açıklama taslaklarını AI ile üretmek için Organizer Pro gerekir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onOpenPremium, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Lock, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Asistanı Aç")
                }
            } else {
                OutlinedTextField(
                    value = aiPrompt,
                    onValueChange = onAiPromptChange,
                    enabled = !isGeneratingAi,
                    label = { Text("AI prompt") },
                    placeholder = { Text("Örn: Maç öncesi motivasyon duyurusu yaz") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = onGenerateAi,
                    enabled = aiPrompt.isNotBlank() && !isGeneratingAi,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (isGeneratingAi) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Default.Star, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Duyuru Taslağı Üret")
                }
                aiResult?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    )
                }
            }

            Text("Toplu Duyuru", fontWeight = FontWeight.Bold)
            Text(
                text = if (canSendAnnouncement) {
                    "Katılımcı sohbetine sabitlenebilir duyuru gönder."
                } else {
                    "Duyuru göndermek için etkinlik sohbetinin oluşması gerekiyor."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = announcementText,
                onValueChange = onAnnouncementTextChange,
                enabled = canSendAnnouncement && !isSendingAnnouncement,
                label = { Text("Duyuru metni") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = pinAnnouncement,
                    onCheckedChange = onPinAnnouncementChange,
                    enabled = canSendAnnouncement && !isSendingAnnouncement
                )
                Text("Sohbette sabitle", style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = onSendAnnouncement,
                enabled = canSendAnnouncement && announcementText.isNotBlank() && !isSendingAnnouncement,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isSendingAnnouncement) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Duyuruyu Gönder", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun OrganizerMetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun OrganizerProgressRow(label: String, percent: Double) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text("${percent.toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        LinearProgressIndicator(
            progress = { (percent / 100.0).coerceIn(0.0, 1.0).toFloat() },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun ParticipantApprovalRow(
    name: String,
    joinedAt: String,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(name.take(1), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, fontWeight = FontWeight.Bold)
            Text(joinedAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onReject) {
            Icon(Icons.Default.Close, contentDescription = "Reddet", tint = MaterialTheme.colorScheme.error)
        }
        IconButton(onClick = onApprove) {
            Icon(Icons.Default.CheckCircle, contentDescription = "Onayla", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun CheckInParticipantRow(
    participantName: String,
    qrPayload: String,
    onCheckIn: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(participantName, fontWeight = FontWeight.Bold)
                Text(
                    text = qrPayload,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(onClick = onCheckIn) {
                Text("Geldi")
            }
        }
    }
}

private fun buildCheckInPayload(eventId: String, participantUserId: String): String =
    "vibeup://event-checkin?eventId=$eventId&userId=$participantUserId"

private fun parseCheckInUserId(payload: String): String? {
    val normalized = payload.trim()
    if (normalized.isBlank()) return null

    val userIdFromQuery = Regex("""(?:userId|participantUserId)=([0-9a-fA-F-]{36})""")
        .find(normalized)
        ?.groupValues
        ?.getOrNull(1)
    if (!userIdFromQuery.isNullOrBlank()) return userIdFromQuery

    return Regex("""^[0-9a-fA-F-]{36}$""").takeIf { it.matches(normalized) }?.let { normalized }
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

private fun inviteRelationshipLabel(value: String): String = when (value) {
    "Friends", "Friend" -> "Arkadaş"
    "Following" -> "Takip ediyorsun"
    "FollowedBy", "Follower" -> "Seni takip ediyor"
    "RequestedByMe", "Requested" -> "İstek gönderildi"
    "RequestedMe" -> "Sana istek gönderdi"
    else -> "Kullanıcı"
}

@Composable
private fun OrganizerPremiumPanel(
    capabilities: EventOrganizerPremiumCapabilities?,
    onOpenPremium: () -> Unit
) {
    Text(
        text = "Organizatör Araçları",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(modifier = Modifier.height(10.dp))
    capabilities?.currentPlanCode?.let { planCode ->
        if (planCode != "free") {
            AssistChip(
                onClick = {},
                label = { Text(planCode.replace('_', ' ').uppercase()) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
    val features = listOf(
        Triple("QR Check-in", capabilities?.qrCheckIn == true, "Katılımcıları hızlı doğrula"),
        Triple("Bekleme Listesi", capabilities?.waitlistManagement == true, "Kapasite dolunca sıra yönet"),
        Triple("Gelişmiş İstatistikler", capabilities?.advancedStats == true, "Detaylı performans metrikleri"),
        Triple("Katılımcı Export", capabilities?.participantExport == true, "Listeyi dışa aktar"),
        Triple("No-show Analizi", capabilities?.noShowAnalysis == true, "Gelmeyen katılımcı analizi"),
        Triple("Toplu Davet", capabilities?.bulkInvite == true, "Birden fazla kişiye davet gönder"),
        Triple("AI Etkinlik Asistanı", capabilities?.aiEventAssistant == true, "Açıklama ve duyuru üret")
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        features.forEach { (title, enabled, description) ->
            OrganizerPremiumFeatureCard(
                title = title,
                description = description,
                enabled = enabled,
                onUpgrade = onOpenPremium
            )
        }
    }
}

@Composable
private fun OrganizerPremiumFeatureCard(
    title: String,
    description: String,
    enabled: Boolean,
    onUpgrade: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (enabled) Icons.Default.CheckCircle else Icons.Default.Lock,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!enabled) {
                TextButton(onClick = onUpgrade) {
                    Text("Yükselt")
                }
            }
        }
    }
}
